package com.sawan4art.noor.domain.calendar

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

/**
 * **تنبيهات التقويم** (توجيه المالك 2027-01-02 — البند ١-هـ): ضبطُ تنبيهٍ
 * ليومٍ معينٍ من التقويم بإحدى الطرق الثلاث — قبل الأذان بمدةٍ يحددها
 * المستخدم، أو بعد الأذان بمدةٍ يحددها، أو في وقتٍ محددٍ يختاره —
 * ومع التنبيه اسمٌ يضعه المستخدم ويظهر في الإشعار.
 *
 * منطقٌ نقيٌّ بلا أندرويد كما باقي ملفات domain: كل تنبيهٍ سجلٌّ مستقلٌّ
 * (معرّف + تاريخ + اسم + نوع + تفاصيله)، وموعدُ الدقّ الفعلي يُحسب
 * [triggerAt] من مواقيت صلوات ذلك اليوم كما تحسبها طبقة المواقيت
 * ([com.sawan4art.noor.domain.prayer.PrayerMath.compute]) — فالتنبيه
 * «قبل أذان الفجر بـ١٥ دقيقة» ليومٍ قادمٍ يدق على وقت فجر ذلك اليوم
 * الحقيقي بموقع المستخدم وطريقة حسابه، لا على رقمٍ مكتوبٍ يَهتِك.
 *
 * تُحفظ صفوفاً JSON في DataStore كما الخطب المحفوظة — لا قاعدةَ بياناتٍ
 * جديدةً ولا وزناً على الـAPK.
 */

/** أنواع تنبيه اليوم — الطرق الثلاث كما حددها المالك حرفياً */
enum class CalendarAlertKind(val label: String) {
    BEFORE_ADHAN("قبل الأذان"),
    AFTER_ADHAN("بعد الأذان"),
    EXACT_TIME("وقت محدد"),
}

/** تنبيه يومٍ من التقويم — سجلٌّ مستقلٌّ يحمل تاريخه واسمه ونوعه */
data class CalendarAlert(
    val id: String,
    /** تاريخ اليوم بالصيغة القياسية ISO «2027-01-05» */
    val dateIso: String,
    /** اسم التنبيه — يضعه المستخدم ويظهر في الإشعار */
    val label: String,
    val kind: CalendarAlertKind,
    /** الصلاة المرجعية لطريقتي قبل/بعد الأذان — اسم [PrayerTimeKey] */
    val prayer: String = "FAJR",
    /** الدقائق قبل الأذان أو بعده — مدةٌ يحددها المستخدم */
    val offsetMinutes: Int = 15,
    /** ساعة وقت «وقت محدد» (٠..٢٣) */
    val hour: Int = 8,
    /** الدقيقة في «وقت محدد» (٠..٥٩) */
    val minute: Int = 0,
) {
    val date: LocalDate get() = LocalDate.parse(dateIso)
}

object CalendarAlerts {

    /** معرّف جديد فريد لتنبيه */
    fun newId(): String = "ca-" + UUID.randomUUID().toString().substring(0, 8)

    /** أسماء الصلاة بالعربية — بالمفتاح نفسه لطبقة المواقيت */
    private val PRAYER_AR = mapOf(
        "FAJR" to "الفجر",
        "SUNRISE" to "الشروق",
        "DHUHR" to "الظهر",
        "ASR" to "العصر",
        "MAGHRIB" to "المغرب",
        "ISHA" to "العشاء",
    )

    /** اسم صلاة التنبيه بالعربية — المفتاح الغريب يعود بصلاة الفجر تحصيناً */
    fun prayerNameAr(key: String): String = PRAYER_AR[key] ?: "الفجر"

    // ===== القائمة الصافية — عملياتٌ نقيةٌ تُختبر بالوحدة =====

    /** قائمة التنبيهات من نص JSON — النص الفاسد يعود بقائمةٍ فارغة تحصيناً */
    fun load(json: String?): List<CalendarAlert> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val kind = runCatching {
                    CalendarAlertKind.valueOf(o.optString("kind", "EXACT_TIME"))
                }.getOrDefault(CalendarAlertKind.EXACT_TIME)
                CalendarAlert(
                    id = o.optString("id").ifBlank { return@mapNotNull null },
                    dateIso = o.optString("date").ifBlank { return@mapNotNull null },
                    label = o.optString("label"),
                    kind = kind,
                    prayer = o.optString("prayer", "FAJR"),
                    offsetMinutes = o.optInt("offset", 15),
                    hour = o.optInt("hour", 8),
                    minute = o.optInt("minute", 0),
                )
            }
        }.getOrDefault(emptyList())
    }

    /** القائمة إلى صف JSON للتخزين */
    fun toJson(list: List<CalendarAlert>): String {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("date", a.dateIso)
                    .put("label", a.label)
                    .put("kind", a.kind.name)
                    .put("prayer", a.prayer)
                    .put("offset", a.offsetMinutes)
                    .put("hour", a.hour)
                    .put("minute", a.minute),
            )
        }
        return arr.toString()
    }

    /** إضافة تنبيهٍ أو تحديث صاحبه بالمعرّف — القائمة مرتبةٌ بالتاريخ ثم الوقت */
    fun upsert(list: List<CalendarAlert>, alert: CalendarAlert): List<CalendarAlert> {
        val others = list.filterNot { it.id == alert.id }
        return (others + alert).sortedWith(
            compareBy({ it.dateIso }, { it.hour }, { it.minute }, { it.offsetMinutes }),
        )
    }

    /** حذف تنبيهٍ بمعرّفه — المعرّف الغريب يعود بالقائمة كما هي تحصيناً */
    fun without(list: List<CalendarAlert>, id: String): List<CalendarAlert> =
        if (list.none { it.id == id }) list else list.filterNot { it.id == id }

    /** تنبيهات يومٍ معين */
    fun forDate(list: List<CalendarAlert>, dateIso: String): List<CalendarAlert> =
        list.filter { it.dateIso == dateIso }

    /**
     * وصف التنبيه بسطرٍ واحدٍ كما سيظهر في الشاشة والإشعار —
     * «قبل أذان الفجر بـ١٥ دقيقة» / «بعد أذان المغرب بـ٣٠ دقيقة» /
     * «في ٧:٣٠ صباحاً».
     */
    fun describe(alert: CalendarAlert): String = when (alert.kind) {
        CalendarAlertKind.BEFORE_ADHAN ->
            "قبل أذان ${prayerNameAr(alert.prayer)} بـ" +
                com.sawan4art.noor.util.Hijri.arabicDigits(alert.offsetMinutes.toString()) + " دقيقة"
        CalendarAlertKind.AFTER_ADHAN ->
            "بعد أذان ${prayerNameAr(alert.prayer)} بـ" +
                com.sawan4art.noor.util.Hijri.arabicDigits(alert.offsetMinutes.toString()) + " دقيقة"
        CalendarAlertKind.EXACT_TIME -> "في " + timeText(alert.hour, alert.minute)
    }

    /** نص الوقت ١٢ ساعةً بعلامة صباحاً/مساءً بالأرقام الهندية */
    fun timeText(hour: Int, minute: Int): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val marker = if (hour < 12) "صباحاً" else "مساءً"
        return com.sawan4art.noor.util.Hijri.arabicDigits(
            "%d:%02d %s".format(h12, minute, marker),
        )
    }

    /**
     * موعد الدقّ الفعلي للتنبيه من مواقيت صلوات يومه —
     * قبل/بعد الأذان يُحسب من وقت الصلاة المرجعية بمدة التنبيه،
     * و«وقت محدد» من الساعة والدقيقة المخزنتين. المواقيت الغائبة
     * (صلاةٌ لم تُحسب) تعود بقيمةٍ فارغةٍ فلا يُجدول التنبيه تحصيناً.
     */
    fun triggerAt(
        alert: CalendarAlert,
        prayerTimes: Map<String, ZonedDateTime>,
    ): ZonedDateTime? = when (alert.kind) {
        CalendarAlertKind.BEFORE_ADHAN ->
            prayerTimes[alert.prayer]?.minusMinutes(alert.offsetMinutes.toLong())
        CalendarAlertKind.AFTER_ADHAN ->
            prayerTimes[alert.prayer]?.plusMinutes(alert.offsetMinutes.toLong())
        CalendarAlertKind.EXACT_TIME -> prayerTimes["FAJR"]?.let {
            it.toLocalDate().atTime(alert.hour, alert.minute).atZone(it.zone)
        }
    }
}
