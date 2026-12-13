package com.sawan4art.noor.ui.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * **v2.1.7 — جسر الآية الحية بين المصحف وعرض التلفاز** — العرض لم يعد
 * Dialog داخل نافذة المصحف بل **نشاطاً مستقلاً** ([TvDisplayActivity])
 * مقفلاً أفقياً، فتتنقل الحالة عبر هذا الحامل المفرد:
 *
 * - [stagedAyah]: الآية الافتتاحية (آية الكرسي من الإعدادات أو زر
 *   التلفاز بالمصحف) تُجهَّز قبل إطلاق النشاط فتفتح الشاشة بآيةٍ جاهزة.
 * - [ayah]: آية التلاوة الحية القادمة من مشغّل المصحف — تظهر في شاشة
 *   التلفاز لحظة وصولها وتتقدم مع الصوت دون أي وميض.
 * - [playing] و[hasRealPlayer]: حالة مشغّل التلاوة الفعلية وزر
 *   التشغيل/الإيقاف في قائمة العرض.
 */
object TvLiveAyah {

    /** آية الافتتاح المجهزة قبل فتح نشاط العرض */
    var stagedAyah: TvAyah? by mutableStateOf(null)

    /** آية التلاوة الحية — تتقدم مع مشغّل المصحف */
    var ayah: TvAyah? by mutableStateOf(null)

    /** هل التلاوة الفعلية تعمل الآن؟ */
    var playing: Boolean by mutableStateOf(false)

    /** هل يوجد مشغّل تلاوة فعلي خلف زر التشغيل؟ */
    var hasRealPlayer: Boolean by mutableStateOf(false)

    /**
     * قناة زر التشغيل/الإيقاف الحقيقي — يعينها مشغّل المصحف لحظة فتح
     * العرض فتصل ضغطة الزر من شاشة التلفاز إلى المشغّل نفسه.
     */
    var onPlayPause: (() -> Unit)? = null
}
