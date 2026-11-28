package com.sawan4art.noor

import android.content.Context
import android.content.res.Configuration
import android.util.DisplayMetrics

/**
 * **الأصل المشترك لكل أنشطة التطبيق** — v1.87 بلاغ المالك: «تثبيت حجم
 * العرض وتثبيت حجم الخط وتعيين خط Cairo كخط افتراضي إجباري للتطبيق
 * بالكامل، بحيث لا يتأثر شكل التطبيق أو مقاسات الأيقونات والنصوص
 * نهائياً بتغيير حجم العرض أو حجم الخط أو نوع الخط في إعدادات الهاتف».
 *
 * عبر [attachBaseContext] قبل بناء أي موارد:
 * - **حجم العرض (DPI)** يُثبَّت على الكثافة الافتراضية الثابتة للجهاز
 *   [DisplayMetrics.DENSITY_DEVICE_STABLE] — فتغييرُ «حجم العرض» من
 *   إعدادات النظام لا يغير مقاس أي عنصرٍ أو أيقونةٍ في التطبيق أبداً.
 * - **مقياس الخط** يُثبَّت على مقياس التطبيق المعتمد [NOOR_FONT_SCALE]
 *   (١٫٤ منذ alpha43 — قرار السلم الذهبي المعتمد: كل النصوص تُرى
 *   بحجمها المقرر لنظرٍ ضعيفٍ بلا مجهود) فمقياسُ خط الهاتف لا يضرب
 *   الشاشات المبنية بـXML ولا القديمة ولا الأنشطةُ الثانوية.
 * والـCompose مثبَّتٌ فوق ذلك على مستوى NoorApp بـLocalDensity
 * (APP_FONT_SCALE نفسه) وفوق MainActivity بكثافة الجهاز الثابتة.
 */
open class BaseActivity : androidx.activity.ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.fontScale = NOOR_FONT_SCALE
        config.densityDpi = DisplayMetrics.DENSITY_DEVICE_STABLE
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    companion object {
        /** مقياس خط التطبيق الثابت — نفس قرار السلم الذهبي (alpha43) */
        internal const val NOOR_FONT_SCALE = 1.4f

        /** الكثافة الثابتة المرسومة بها واجهة Compose — الجهاز الافتراضي */
        /** الكثافة الثابتة المرسومة بها واجهة Compose — الجهاز الافتراضي
         *  (DENSITY_DEVICE_STABLE قيمةُ جهازٍ لا ثابتُ ترجمةٍ فلا const) */
        val STABLE_DENSITY: Float = DisplayMetrics.DENSITY_DEVICE_STABLE / 160f
    }
}
