package com.sawan4art.noor.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.R

/**
 * **v2.3.0 — الخط العثماني الموحّد للنص القرآني** (توجيه المالك:
 * «اعتمد على مصدر نص قرآني عثماني مشكّل وموثوق … استخدم خطًا عثمانيًا
 * متوافقًا مع النص مثل KFGQPC Uthmanic Script HAFS مع تفعيل خصائص
 * OpenType») — الخط المرفق هو kfgqpc_hafs_uthmanic_script نفسه، وبه
 * كل العلامات العثمانية الخاصة (الواو والياء الصغيرتان وعلامات الوقف
 * ورقم الآية) فنصُّ قاعدة المصحف الخام يُعرض بحروفٍ متصلةٍ وتشكيلٍ
 * في مواضعه **دون أي تحويل** — مصدر النص: قاعدة الطبعة المرفقة
 * (طبعة مجمع الملك فهد) فلا حرفاً مكتوباً يدوياً.
 *
 * خصائص OpenType مفعّلة كما في المواصفة: calt وliga وlocl وss01
 * وmark وmkmk — والخطين الأخيرين للتأشير وتأشير التأشير فوق بعض
 * فلا تتراكب الحركات، وما لا يحمله الخط يُهمَل بأمان.
 *
 * **النصوص غير القرآنية (أحاديث وأذكار وأثر) تبقى بخط النسخ العادي**
 * كما في بقية التطبيق — هذا الخط للآيات حصراً.
 */
object NoorUthmani {

    /** عائلة الخط العثماني المرفقة داخل التطبيق */
    val FAMILY: FontFamily = FontFamily(Font(R.font.uthmanic_hafs))

    /** خصائص OpenType المطلوبة من مواصفة المالك — تُفعَّل كلها معاً */
    const val FEATURES: String =
        "\"calt\" 1, \"liga\" 1, \"locl\" 1, \"ss01\" 1, \"mark\" 1, \"mkmk\" 1"

    /**
     * نمط الآية — ارتفاعُ السطر ١٫٩×حجم الخط افتراضياً (درس مسرح
     * التلفاز v2.1.6) فلا تُقص الحركاتُ ولا المدودُ أعلى الأسطر
     * أو أسفلها مهما كان المقاس.
     */
    fun style(sizeSp: Float, lineHeightFactor: Float = 1.9f): TextStyle = TextStyle(
        fontFamily = FAMILY,
        fontFeatureSettings = FEATURES,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * lineHeightFactor).sp,
    )
}
