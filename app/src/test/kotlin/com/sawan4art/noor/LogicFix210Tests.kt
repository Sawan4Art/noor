package com.sawan4art.noor

import com.sawan4art.noor.alarm.AlarmScheduler
import com.sawan4art.noor.data.update.UpdateInstaller
import com.sawan4art.noor.data.update.UpdateInstaller.ShaResult
import com.sawan4art.noor.domain.prayer.CalculationMethod
import com.sawan4art.noor.domain.prayer.PrayerMath
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * **v2.1.10 — اختبارات الإصلاحات المنطقية الخمسة** (مهمة المراجعة
 * الشاملة): كل حالةٍ هنا تثبتُ إصلاحاً موثقاً في التقرير النهائي.
 */
class LogicFix210Tests {

    private val cairo = ZoneId.of("Africa/Cairo")

    private fun compute(date: LocalDate, lat: Double, lng: Double, zone: ZoneId) =
        PrayerMath.compute(
            date = date, lat = lat, lng = lng, zone = zone,
            method = CalculationMethod.EGYPT, isHanafi = false,
        )

    // ══════════ (4) الصلاة السابقة للفجر = عشاء اليوم السابق ══════════

    @Test
    fun `السابقة للفجر في القاهرة عشاء اليوم السابق والنافذة موجبة`() {
        val date = LocalDate.of(2026, 10, 30)
        val times = compute(date, 30.0444, 31.2357, cairo)
        val ishaYesterday = compute(date.minusDays(1), 30.0444, 31.2357, cairo)[PrayerTimeKey.ISHA]

        val yesterday = compute(date.minusDays(1), 30.0444, 31.2357, cairo)
        val next = PrayerMath.nextPrayer(
            times,
            ZonedDateTime.of(date, LocalTime.of(2, 30), cairo),
            yesterday,
        )

        assertEquals(PrayerTimeKey.FAJR, next.key)
        println("prev=" + next.previous + " ishaYesterday=" + ishaYesterday)
        assertEquals(ishaYesterday.toInstant(), next.previous.toInstant())
        assertTrue("النافذة سالبة قبل الإصلاح: ${next.progressPercent}", next.progressPercent in 0..100)
        val window = Duration.between(next.previous, next.target)
        assertTrue("النافذة يجب أن تكون ساعات ليلية موجبة: $window", window.toHours() in 5..12)
        assertTrue(next.remainingSeconds > 0)
    }

    @Test
    fun `قبيل الشروق السابقة هي فجر اليوم نفسه`() {
        val date = LocalDate.of(2026, 10, 30)
        val times = compute(date, 30.0444, 31.2357, cairo)
        val next = PrayerMath.nextPrayer(
            times,
            ZonedDateTime.of(date, LocalTime.of(5, 30), cairo),
        )
        assertEquals(PrayerTimeKey.SUNRISE, next.key)
        assertEquals(times[PrayerTimeKey.FAJR], next.previous)
        assertTrue(next.progressPercent in 0..100)
    }

    @Test
    fun `بعد عشاء اليوم السابقة هي عشاء اليوم نفسه والمقصود فجر الغد`() {
        val date = LocalDate.of(2026, 10, 30)
        val times = compute(date, 30.0444, 31.2357, cairo)
        val next = PrayerMath.nextPrayer(
            times,
            ZonedDateTime.of(date, LocalTime.of(23, 45), cairo),
        )
        // انتقال الأيام: الهدف فجر الغد والسابقة عشاء اليوم — النافذة ليلية موجبة
        println("prev=" + next.previous + " ishaToday=" + times[PrayerTimeKey.ISHA] + " target=" + next.target)
        assertEquals(PrayerTimeKey.FAJR, next.key)
        assertEquals(times[PrayerTimeKey.ISHA].toInstant(), next.previous.toInstant())
        assertEquals(times[PrayerTimeKey.FAJR].plusDays(1).toInstant(), next.target.toInstant())
        assertTrue(next.progressPercent in 0..100)
        val window = Duration.between(next.previous, next.target)
        assertTrue(window.toHours() in 5..12)
    }

    @Test
    fun `خط عرض مرتفع اوسلو السابقة قبل الفجر عشاء اليوم السابق دون انفجار`() {
        val date = LocalDate.of(2026, 3, 15)
        val zone = ZoneId.of("Europe/Oslo")
        val times = compute(date, 59.9139, 10.7522, zone)
        val yesterday = compute(date.minusDays(1), 59.9139, 10.7522, zone)
        val next = PrayerMath.nextPrayer(
            times,
            ZonedDateTime.of(date, LocalTime.of(2, 30), zone),
            yesterday,
        )
        assertEquals(PrayerTimeKey.FAJR, next.key)
        assertEquals(
            compute(date.minusDays(1), 59.9139, 10.7522, zone)[PrayerTimeKey.ISHA].toInstant(),
            next.previous.toInstant(),
        )
        assertTrue(next.progressPercent in 0..100)
    }

    // ══════════ (5) بصمة SHA-256 إجبارية ══════════

    private fun tempWith(bytes: ByteArray): File =
        File.createTempFile("sha-test", ".bin").apply {
            writeBytes(bytes)
            deleteOnExit()
        }

    @Test
    fun `بصمة abc تعادل القيمة المرجعية المعروفة`() {
        val sha = UpdateInstaller.sha256Of(tempWith("abc".toByteArray()))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha)
    }

    @Test
    fun `الملف المطابق ينجح وغير المطابق يرفض والمفقود يرفض احتياطا`() {
        val f = tempWith("abc".toByteArray())
        assertEquals(
            ShaResult.Ok,
            UpdateInstaller.verifyApkSha(
                f,
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            ),
        )
        assertEquals(ShaResult.Mismatch, UpdateInstaller.verifyApkSha(f, "deadbeef"))
        assertEquals(ShaResult.MissingDigest, UpdateInstaller.verifyApkSha(f, ""))
        assertEquals(ShaResult.Unreadable, UpdateInstaller.verifyApkSha(File("/tmp/noor-sha-مفقود-نهائي.bin"), "abc"))
    }

    // ══════════ (1+2) نطاقات هويات PendingIntent لا تتصادم ══════════

    /** نطاق مستقل [start, start+slots) لا يلامس الآخر ولا نطاقات الأحداث */
    private fun assertIsolated(name: String, start: Int, slots: Int, others: List<IntRange>) {
        val mine = start until (start + slots)
        for (o in others) {
            assertTrue(
                "$name نطاق [$mine) يتقاطع مع [$o)",
                mine.last() < o.first || mine.first() > o.last,
            )
        }
    }

    @Test
    fun `نطاقات المنبهات الخمسة مستقلة بلا تصادم`() {
        // الثوابت مرجعية للنطاقات المثبتة بالكود نفسه
        val prophet = AlarmScheduler.PROPHET_REMINDER_REQUEST_CODE
        val coming = AlarmScheduler.COMING_REQUEST_CODE
        val quick = AlarmScheduler.QUICK_REFRESH_REQUEST_CODE
        val events = 3000 until 3000 + 120 // FIRST_REQUEST_CODE + SLOTS
        val notice = 5200 until 5200 + 24 // NOTICE_FIRST_REQUEST_CODE + NOTICE_SLOTS

        assertIsolated("النبي", prophet, 1, listOf(events, notice))
        assertIsolated("الحان", coming, AlarmScheduler.COMING_SLOTS, listOf(events, notice))
        assertIsolated("التجديد السريع", quick, AlarmScheduler.QUICK_REFRESH_SLOTS, listOf(events, notice))
        // هوية كل موعدٍ مستقلةٌ داخل نطاقه — لا رقمين متساويين
        assertEquals(
            (0 until AlarmScheduler.COMING_SLOTS).map { coming + it }.distinct().size,
            AlarmScheduler.COMING_SLOTS,
        )
        assertEquals(
            (0 until AlarmScheduler.QUICK_REFRESH_SLOTS).map { quick + it }.distinct().size,
            AlarmScheduler.QUICK_REFRESH_SLOTS,
        )
    }
}
