package com.sawan4art.noor

import com.sawan4art.noor.domain.adhan.AdhanEventKind
import com.sawan4art.noor.domain.adhan.AdhanPlan
import com.sawan4art.noor.domain.adhan.AdhanPlanSettings
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * اختبارات منطق خطة الأذان — فاصل الإقامة **لكل صلاة على حدة** (خانة
 * كتابة)، والجمعة استثناء بأذانين، وعَلَم بداية الكتم بعد الإقامة
 * (توجيه المالك 2026-11-06).
 */
class AdhanPlanTest {

    private val zone: ZoneId = ZoneId.of("Africa/Cairo")

    /** أقرب جمعة قادمة على الساعة ١٢:٠٠ ظهراً */
    private fun nextFridayNoon(): ZonedDateTime {
        var date = LocalDate.now(zone)
        while (date.dayOfWeek != DayOfWeek.FRIDAY) date = date.plusDays(1)
        return ZonedDateTime.of(date, LocalTime.NOON, zone)
    }

    /** ثلاثاء قادم (يوم غير الجمعة مضمون) على الساعة ١٢:٠٠ */
    private fun nextTuesdayNoon(): ZonedDateTime {
        var date = LocalDate.now(zone)
        while (date.dayOfWeek != DayOfWeek.TUESDAY) date = date.plusDays(1)
        return ZonedDateTime.of(date, LocalTime.NOON, zone)
    }

    private val defaults = AdhanPlanSettings()

    @Test
    fun `الأذان المعطل يعطي بلا أحداث إطلاقا`() {
        val events = AdhanPlan.eventsForPrayer(
            PrayerTimeKey.FAJR, "الفجر", nextTuesdayNoon(),
            defaults.copy(adhanEnabled = false),
        )
        assertTrue(events.isEmpty())
    }

    @Test
    fun `الشروق بلا أذان - وقت شمس لا كران`() {
        val events = AdhanPlan.eventsForPrayer(
            PrayerTimeKey.SUNRISE, "الشروق", nextTuesdayNoon(), defaults,
        )
        assertTrue(events.isEmpty())
    }

    @Test
    fun `الافتراضي - أذان واحد بلا إقامة وبلا كتم`() {
        val t = nextTuesdayNoon()
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.DHUHR, "الظهر", t, defaults)
        assertEquals(1, events.size)
        assertEquals(AdhanEventKind.ADHAN, events[0].kind)
        assertEquals(t, events[0].at)
        assertEquals("الظهر", events[0].name)
        assertEquals(false, events[0].startsMute)
    }

    @Test
    fun `فاصل كل صلاة مستقل - الفجر خمسة عشر والباقي عشرة افتراضيا`() {
        val t = nextTuesdayNoon()
        val settings = defaults.copy(iqamahEnabled = true)

        val fajr = AdhanPlan.eventsForPrayer(PrayerTimeKey.FAJR, "الفجر", t, settings)
        assertEquals(t.plusMinutes(15), fajr[1].at)

        for (key in listOf(
            PrayerTimeKey.DHUHR, PrayerTimeKey.ASR,
            PrayerTimeKey.MAGHRIB, PrayerTimeKey.ISHA,
        )) {
            val events = AdhanPlan.eventsForPrayer(key, "صلاة", t, settings)
            assertEquals(t.plusMinutes(10), events[1].at)
        }
    }

    @Test
    fun `تغيير فاصل صلاة لا يمس باقي الصلوات`() {
        val t = nextTuesdayNoon()
        val settings = defaults.copy(iqamahEnabled = true, gapAsrMinutes = 45)
        val asr = AdhanPlan.eventsForPrayer(PrayerTimeKey.ASR, "العصر", t, settings)
        assertEquals(t.plusMinutes(45), asr[1].at)
        val maghrib = AdhanPlan.eventsForPrayer(PrayerTimeKey.MAGHRIB, "المغرب", t, settings)
        assertEquals(t.plusMinutes(10), maghrib[1].at)
    }

    @Test
    fun `علم الكتم على الإقامة لا على الأذان`() {
        val t = nextTuesdayNoon()
        val settings = defaults.copy(iqamahEnabled = true, muteEnabled = true)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.MAGHRIB, "المغرب", t, settings)

        // حدثان فقط: أذان ثم إقامة — الاستعادة بمنبه MuteManager بعد المدة
        assertEquals(2, events.size)
        assertEquals(AdhanEventKind.ADHAN, events[0].kind)
        assertEquals(false, events[0].startsMute)
        assertEquals(AdhanEventKind.IQAMAH, events[1].kind)
        assertEquals(t.plusMinutes(10), events[1].at)
        assertEquals(true, events[1].startsMute)
    }

    @Test
    fun `بلا إقامة - الكتم يبدأ بعد الأذان مباشرة`() {
        val t = nextTuesdayNoon()
        val settings = defaults.copy(iqamahEnabled = false, muteEnabled = true)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.ASR, "العصر", t, settings)

        assertEquals(1, events.size)
        assertEquals(AdhanEventKind.ADHAN, events[0].kind)
        assertEquals(true, events[0].startsMute)
    }

    @Test
    fun `كتم معطل - لا علامة على أي حدث`() {
        val t = nextTuesdayNoon()
        val settings = defaults.copy(iqamahEnabled = true, muteEnabled = false)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.MAGHRIB, "المغرب", t, settings)
        assertEquals(false, events[0].startsMute)
        assertEquals(false, events[1].startsMute)
    }

    @Test
    fun `الجمعة الافتراضية - أذانان بينهما عشر ثم اقامة بعد ثلاثين`() {
        val friday = nextFridayNoon()
        val settings = defaults.copy(iqamahEnabled = true)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.DHUHR, "الجمعة", friday, settings)

        assertEquals(3, events.size)
        // الأذان الأول في وقته بلا اقامة محمولة
        assertEquals(AdhanEventKind.ADHAN, events[0].kind)
        assertEquals(friday, events[0].at)
        assertEquals(null, events[0].iqamahAt)
        // الأذان الثاني بعد ١٠ دقائق ويحمل موعد الإقامة بعد ٣٠ دقيقة منه
        assertEquals(AdhanEventKind.ADHAN, events[1].kind)
        assertEquals(friday.plusMinutes(10), events[1].at)
        assertTrue(events[1].carriesIqamah)
        assertEquals(friday.plusMinutes(40), events[1].iqamahAt)
        // الإقامة نفسها في موعدها
        assertEquals(AdhanEventKind.IQAMAH, events[2].kind)
        assertEquals(friday.plusMinutes(40), events[2].at)
    }

    @Test
    fun `الجمعة - فواصلها المستقلة لا تتأثر بفواصل الصلوات`() {
        val friday = nextFridayNoon()
        val settings = defaults.copy(
            iqamahEnabled = true,
            gapDhuhrMinutes = 99, // فاصل الظهر العادي — لا يمس الجمعة
            fridayAdhanGapMinutes = 20,
            fridayIqamahGapMinutes = 60,
        )
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.DHUHR, "الجمعة", friday, settings)
        assertEquals(friday.plusMinutes(20), events[1].at)
        assertEquals(friday.plusMinutes(80), events[2].at)
    }

    @Test
    fun `الجمعة بميزة الازدواج مطفأة - اذان واحد باقي النظام عادي`() {
        val friday = nextFridayNoon()
        val settings = defaults.copy(iqamahEnabled = true, fridayDouble = false)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.DHUHR, "الجمعة", friday, settings)

        assertEquals(2, events.size)
        assertEquals(AdhanEventKind.ADHAN, events[0].kind)
        assertEquals(friday, events[0].at)
        assertEquals(friday.plusMinutes(10), events[1].at) // إقامة المسار العادي
    }

    @Test
    fun `الجمعة بلا اقامة - الكتم مخصص بعد الأذان الأول بحسب بلاغ ١٨٢`() {
        val friday = nextFridayNoon()
        val settings = defaults.copy(iqamahEnabled = false, muteEnabled = true)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.DHUHR, "الجمعة", friday, settings)

        assertEquals(2, events.size)
        assertNull(events[1].iqamahAt)
        assertEquals(false, events[1].carriesIqamah)
        // v1.82 بلاغ المالك: «كل كتم الاصوات في يوم الجمعه يكون مخصص
        // بعد الاذان الاول» — العَلَم والمدة المخصصة على الأول وحده
        assertEquals(true, events[0].startsMute)
        assertEquals(
            com.sawan4art.noor.domain.adhan.AdhanGaps.DEFAULT_FRIDAY_MUTE_MINUTES,
            events[0].muteMinutes,
        )
        assertEquals(false, events[1].startsMute) // الثاني لا يعيد الكتم
    }

    @Test
    fun `الظهر يوم غير الجمعة يبقى باذان واحد حتى مع تفعيل ميزة الجمعة`() {
        val tuesday = nextTuesdayNoon()
        val settings = defaults.copy(iqamahEnabled = true)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.DHUHR, "الظهر", tuesday, settings)

        assertEquals(2, events.size)
        assertEquals(tuesday.plusMinutes(10), events[1].at)
    }

    // ===== v2.3.0 — التذكير بسنن الصلاة (اختياري، توجيه المالك) =====

    @Test
    fun `السنن القبلية بعد الأذان بدقيقة والبعدية بعد الإقامة بالمدة المحددة`() {
        val t = nextTuesdayNoon()
        val settings = defaults.copy(
            iqamahEnabled = true,
            sunanPreEnabled = true,
            sunanPostEnabled = true,
            sunanPostMinutes = 12,
        )
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.ASR, "العصر", t, settings)

        assertEquals(4, events.size)
        assertEquals(AdhanEventKind.ADHAN, events[0].kind)
        assertEquals(AdhanEventKind.IQAMAH, events[1].kind)
        // القبليّة: بعد الأذان بدقيقة واحدة
        assertEquals(AdhanEventKind.SUNAN_PRE, events[2].kind)
        assertEquals(t.plusMinutes(1), events[2].at)
        // البعدية: بعد الإقامة بمُدة المستخدم (١٢ دقيقة هنا)
        assertEquals(AdhanEventKind.SUNAN_POST, events[3].kind)
        assertEquals(t.plusMinutes(22), events[3].at)
    }

    @Test
    fun `السنن مطفاة افتراضيا فلا حدث إضافي أبدا`() {
        val t = nextTuesdayNoon()
        val settings = defaults.copy(iqamahEnabled = true)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.MAGHRIB, "المغرب", t, settings)
        assertEquals(2, events.size)
        val settings2 = defaults.copy(sunanPreEnabled = true) // القبليّة بلا إقامة
        val events2 = AdhanPlan.eventsForPrayer(PrayerTimeKey.MAGHRIB, "المغرب", t, settings2)
        // القبليّة وحدها: أذان + قبليّة
        assertEquals(2, events2.size)
        assertEquals(AdhanEventKind.SUNAN_PRE, events2[1].kind)
        assertEquals(t.plusMinutes(1), events2[1].at)
    }

    @Test
    fun `البعدية لا تظهر بلا إقامة والشروق لا سنن لها`() {
        val t = nextTuesdayNoon()
        val settings = defaults.copy(sunanPostEnabled = true, sunanPostMinutes = 10)
        val events = AdhanPlan.eventsForPrayer(PrayerTimeKey.ISHA, "العشاء", t, settings)
        // بلا إقامة: أذانٌ وحده — البعدية بعد الإقامة فلا وجود لها هنا
        assertEquals(1, events.size)

        val sunrise = AdhanPlan.eventsForPrayer(
            PrayerTimeKey.SUNRISE, "الشروق", t,
            defaults.copy(sunanPreEnabled = true, sunanPostEnabled = true),
        )
        assertTrue("الشروق ليست صلاة فلا أذان ولا سنن لها", sunrise.isEmpty())
    }
}
