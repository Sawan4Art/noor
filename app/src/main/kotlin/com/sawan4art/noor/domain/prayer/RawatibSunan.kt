package com.sawan4art.noor.domain.prayer

/**
 * السنن الرواتب **المؤكدة فقط** — v1.93 (بلاغ المالك: «تلغي السنن
 * الغير مؤكده زي العصر ملهوش سنه قبل او بعد يعني فقط تعرض السنن
 * المؤكده») — الفجر ركعتان قبلها، الظهر أربعٌ قبلها وركعتان بعدها،
 * المغرب ركعتان بعدها، العشاء ركعتان بعدها ويُختم بالوتر، والعصر
 * لا سنةَ مؤكدةَ له فليس له سطران بل جملة «لا سنة مؤكدة».
 *
 * **v1.104 — بلاغ المالك: «في يوم الجمعه و صلاه الجمعه اعرض سنن
 * الرواتب الخاصه ب صلاه الجمعه»** — ظهرُ الجمعة ليس ظهرَ أيام الأسبوع:
 * سننُها المؤكدة ركعتان قبلها وأربعٌ بعدها، فإذا كان اليوم جمعةً
 * أعيدت بطاقةُ الظهر/الجمعة سننَ الجمعة لا سننَ الظهر.
 */
object RawatibSunan {

    /** سنةُ الصلاة الواحدة — الفارغُ يعني لا سنة مؤكدة في هذا الجانب */
    data class Rawatib(val before: String?, val after: String?) {
        /** لا سنة مؤكدة حولها إطلاقاً */
        val none: Boolean get() = before == null && after == null
    }

    fun forKey(key: PrayerTimeKey, isFriday: Boolean = false): Rawatib = when {
        // **v1.104 — سنن الرواتب المؤكدة لصلاة الجمعة**: ركعتان قبلها
        // وأربعٌ بعدها (بلاغ المالك أعلاه) — تُعرض في بطاقة الجمعة نفسها
        key == PrayerTimeKey.DHUHR && isFriday -> Rawatib(
            before = "ركعتان قبل الجمعة — سنة مؤكدة",
            after = "أربع ركعات بعد الجمعة — سنة مؤكدة",
        )
        else -> when (key) {
            PrayerTimeKey.FAJR -> Rawatib(before = "ركعتان — سنة مؤكدة", after = null)
            PrayerTimeKey.DHUHR -> Rawatib(
                before = "أربع ركعات — سنة مؤكدة",
                after = "ركعتان — سنة مؤكدة",
            )
            PrayerTimeKey.ASR -> Rawatib(before = null, after = null)
            PrayerTimeKey.MAGHRIB -> Rawatib(before = null, after = "ركعتان — سنة مؤكدة")
            PrayerTimeKey.ISHA -> Rawatib(
                before = null,
                after = "ركعتان — سنة مؤكدة (ويُختم بالوتر)",
            )
            // الشروق ليس صلاة — لا رواتب حوله
            PrayerTimeKey.SUNRISE -> Rawatib(before = null, after = null)
        }
    }

    /** جملة الصلاة التي لا سنة مؤكدة حولها */
    const val NONE_NOTE = "لا سنة مؤكدة حولها على المشهور"
}
