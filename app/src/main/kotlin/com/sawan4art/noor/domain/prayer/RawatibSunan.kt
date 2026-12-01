package com.sawan4art.noor.domain.prayer

/**
 * السنن الرواتب حول الصلوات الخمس — v1.92 (بلاغ المالك: أيقونات
 * المواقيت تفاعلية تعرض الرواتب التي قبل أو بعد كل صلاة في منبثقٍ
 * سائلٍ حي). المشهور المعتمد:
 * - الفجر: ركعتان قبلها — سنةٌ مؤكدة.
 * - الظهر: أربعٌ قبلها وركعتان بعدها — سنةٌ مؤكدة.
 * - العصر: أربعٌ قبلها وركعتان بعدها — غير مؤكدةٍ لمن يقتدي بهم.
 * - المغرب: ركعتان بعدها — سنةٌ مؤكدة.
 * - العشاء: ركعتان بعدها — سنةٌ مؤكدة ويُختم بالوتر.
 * والمؤكدُ منها اثنتا عشرة ركعة حول الصلوات الخمس.
 */
object RawatibSunan {

    /** سنةُ الصلاة الواحدة — نصُّ ما قبلها وما بعدها كما يُعرف */
    data class Rawatib(val before: String, val after: String)

    fun forKey(key: PrayerTimeKey): Rawatib = when (key) {
        PrayerTimeKey.FAJR -> Rawatib(
            before = "ركعتان — سنةٌ مؤكدة",
            after = "—",
        )
        PrayerTimeKey.DHUHR -> Rawatib(
            before = "أربع ركعات — سنةٌ مؤكدة",
            after = "ركعتان — سنةٌ مؤكدة",
        )
        PrayerTimeKey.ASR -> Rawatib(
            before = "أربع ركعات — غير مؤكدة",
            after = "ركعتان — غير مؤكدة",
        )
        PrayerTimeKey.MAGHRIB -> Rawatib(
            before = "—",
            after = "ركعتان — سنةٌ مؤكدة",
        )
        PrayerTimeKey.ISHA -> Rawatib(
            before = "—",
            after = "ركعتان — سنةٌ مؤكدة (ويُختم بالوتر)",
        )
        // الشروق ليس صلاةً — لا رواتب حوله
        PrayerTimeKey.SUNRISE -> Rawatib(before = "—", after = "—")
    }

    /** سطر التذييل — خلاصة المشهور */
    const val FOOTER = "الرواتب المؤكدة اثنتا عشرة ركعة حول الصلوات الخمس"
}
