package com.sawan4art.noor

import android.content.Context
import android.content.res.Configuration
import android.util.DisplayMetrics
import kotlin.math.roundToInt

/**
 * **الأصل المشترك لكل أنشطة التطبيق** — v1.87 بلاغ المالك: «تثبيت حجم
 * العرض وتثبيت حجم الخط وتعيين خط Cairo كخط افتراضي إجباري للتطبيق
 * بالكامل، بحيث لا يتأثر شكل التطبيق أو مقاسات الأيقونات والنصوص
 * نهائياً بتغيير حجم العرض أو حجم الخط أو نوع الخط في إعدادات الهاتف».
 *
 * عبر [attachBaseContext] قبل بناء أي موارد:
 * - **حجم العرض (DPI)** يُثبَّت على **المسرح الموحّد للرسم** [stageDpi] —
 *   v1.98 بلاغ المالك: «بردو مشكله حجم الايقونات في التطبيق في بعض
 *   الاجهزه تكون بشكل اصغر غير عندي على الجهاز … انا معايا جهاز تاني
 *   بجرب عليه و نفس المشكله ظهرت» — كثافةُ الجهاز الافتراضية
 *   (DENSITY_DEVICE_STABLE) التي كفّلها v1.87 تختلف هي نفسها من جهازٍ
 *   لآخر، فتختلف حصة كل dp من الشاشة ويختلف الشكل كله — الآن كثافةُ
 *   الرسم تُشتق من أقصر ضلعٍ بالبكسل على أساس عرض تصميمٍ موحّد
 *   [DESIGN_WIDTH_DP] فتُقسم الشاشة إلى العدد نفسه من الوحدات على كل
 *   جهازٍ وبأي إعداد «حجم العرض» — الشكل واحد مهما اختلف حجم شاشة
 *   الهاتف.
 * - **مقياس الخط** يُثبَّت على مقياس التطبيق المعتمد [NOOR_FONT_SCALE]
 *   (١٫٤ منذ alpha43 — قرار السلم الذهبي المعتمد: كل النصوص تُرى
 *   بحجمها المقرر لنظرٍ ضعيفٍ بلا مجهود) فمقياسُ خط الهاتف لا يضرب
 *   الشاشات المبنية بـXML ولا القديمة ولا الأنشطةُ الثانوية.
 * والـCompose مثبَّتٌ فوق ذلك على مستوى NoorApp بـLocalDensity
 * (APP_FONT_SCALE نفسه) وفوق MainActivity بكثافة المسرح الموحّد نفسها
 * المقروءة من موارد النشاط المثبتة هنا، فتطابق screenWidthDp الذي
 * يحسبه النظام بالكثافة نفسها — أي عنصرٍ يُحسب نسبةً من عرض الشاشة
 * يقع في موضعه الصحيح بالضبط على كل جهاز.
 */
open class BaseActivity : androidx.activity.ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.fontScale = NOOR_FONT_SCALE
        config.densityDpi = stageDpi(newBase.resources.displayMetrics)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    companion object {
        /** مقياس خط التطبيق الثابت — نفس قرار السلم الذهبي (alpha43) */
        internal const val NOOR_FONT_SCALE = 1.4f

        /**
         * **عرض التصميم الموحّد (v1.98)** — كل الأجهزة ترسم الواجهة كأن
         * عرض شاشتها هذا العدد بالضبط من وحدات dp: كثافة الرسم تُشتق
         * من أقصر ضلعٍ بالبكسل (العرض في الوضع العمودي) فحصة كل dp من
         * الشاشة واحدةٌ على كل الهواتف مهما اختلفت دقتها أو حجمها
         * الفيزيائي أو إعداد «حجم العرض» في إعدادات النظام — وضبط هذا
         * الرقم الواحد يضبط الزوم العالمي بلا مساسٍ بالتوحيد.
         */
        internal const val DESIGN_WIDTH_DP = 360f

        /** كثافة المسرح الموحّد من أقصر ضلعٍ بالبكسل — أرضية ١٦٠dpi للشاشات الشاذة */
        fun stageDpi(shortSidePx: Int): Int =
            (shortSidePx / DESIGN_WIDTH_DP * 160f).roundToInt().coerceAtLeast(160)

        /** كثافة المسرح من مقاييس الشاشة (أقصر ضلع) — قياسٌ صفريٌّ يرجع للثابت الجهازي */
        fun stageDpi(dm: DisplayMetrics): Int {
            val shortSide = minOf(dm.widthPixels, dm.heightPixels)
            return if (shortSide > 0) stageDpi(shortSide)
            else DisplayMetrics.DENSITY_DEVICE_STABLE
        }
    }
}
