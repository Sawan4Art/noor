package com.sawan4art.noor.ui.tv

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * **v2.1.6 — مواصفات التصميمات القرآنية الستة المرسومة بالكود**
 * (بلاغ المالك: «إنشاء 6 تصميمات مستقلة … اختلاف حقيقي في الألوان
 * والأشكال والزخارف والخلفيات») — كل تصميمٍ [TvDesignSpec] يحدد هوية
 * شاشةٍ كاملة: ألوان الخلفية والرقعة والحدّ والنص ولون الزخرفة الذهبية،
 * ويبقى النص **بلونٍ واحدٍ ثابتٍ** بلا تمييزٍ ولا تلوينٍ بأي تصميم.
 *
 * الترتيب ومصدر الهوية من الصور المرجعية:
 * 0. مخطوط الرقّ — مكتبةٌ خشبيةٌ برقٍّ ورقيٍّ وفانوسٍ ومصحفٍ وريشة.
 * 1. ليلة الفانوس — سماءٌ بالقمر ومسجدٍ أبيضٍ وفوانيسٍ وشلالٍ وزهور.
 * 2. المخمل الملكي — ستائرٌ حمراء وإطارٌ أرابيسكٌ ذهبيٌ وفوانيس.
 * 3. المحراب الزمردي — إطارٌ ذهبيٌ كبيرٌ ومساحةٌ خضراءٌ داكنةٌ فخمة.
 * 4. المدّ النيلي — شريطٌ نيليٌّ بين ماندالاٍ ذهبيةٍ ومسجدٍ بخطٍّ ذهبي.
 * 5. سِدرَة الفجر — فجرٌ ذهبيٌّ ورديٌّ هادئٌ بشمسٍ ساطعةٍ وسحبٍ ناعمة.
 */
data class TvDesignSpec(
    val name: String,
    /** ألوان تدرج الخلفية من أعلى إلى أسفل */
    val skyTop: Long,
    val skyBottom: Long,
    /** لون رقعة الآيات وحدّها ولون النص الوحيد الثابت */
    val stageColor: Long,
    val stageBorder: Long,
    val textColor: Long,
    /** الذهبي المشترك للزخارف والإطارات */
    val gold: Long,
    /** لون توهج الفوانيس والإضاءة */
    val glow: Long,
    /** الرقعة فاتحة؟ — لضبط ظلال الزخارف فوقها */
    val lightStage: Boolean,
)

val TvDesigns = listOf(
    TvDesignSpec(
        "مخطوط الرقّ", skyTop = 0xFF3B2314, skyBottom = 0xFF1D1008,
        stageColor = 0xFFF3E4C2, stageBorder = 0xFFB98A4A,
        textColor = 0xFF5B3A1E, gold = 0xFFD9A85C, glow = 0xFFFFC97A,
        lightStage = true,
    ),
    TvDesignSpec(
        "ليلة الفانوس", skyTop = 0xFF0E1E45, skyBottom = 0xFF060B20,
        stageColor = 0xFFFDF6E4, stageBorder = 0xFFE3B34C,
        textColor = 0xFF4A3520, gold = 0xFFF0C36A, glow = 0xFFFFD98A,
        lightStage = true,
    ),
    TvDesignSpec(
        "المخمل الملكي", skyTop = 0xFF7A1220, skyBottom = 0xFF3A0710,
        stageColor = 0xFF8E1424, stageBorder = 0xFFE9C268,
        textColor = 0xFFF7E8CE, gold = 0xFFEDCB6E, glow = 0xFFFFDE9A,
        lightStage = false,
    ),
    TvDesignSpec(
        "المحراب الزمردي", skyTop = 0xFF0A2E1F, skyBottom = 0xFF04150D,
        stageColor = 0xFF0B3B27, stageBorder = 0xFFDDB356,
        textColor = 0xFFF3EFE2, gold = 0xFFE6C46A, glow = 0xFFFFE091,
        lightStage = false,
    ),
    TvDesignSpec(
        "المدّ النيلي", skyTop = 0xFF16294B, skyBottom = 0xFF0A1226,
        stageColor = 0xFF1B2440, stageBorder = 0xFFD9A85C,
        textColor = 0xFFF6EFE3, gold = 0xFFE3B563, glow = 0xFFFFD98A,
        lightStage = false,
    ),
    TvDesignSpec(
        "سِدرَة الفجر", skyTop = 0xFF35284A, skyBottom = 0xFFC98A5E,
        stageColor = 0xFFFFF7EA, stageBorder = 0xFFD9905A,
        textColor = 0xFF4A2E3F, gold = 0xFFE0A56C, glow = 0xFFFFE1A8,
        lightStage = true,
    ),
)

/**
 * **نظام تغيير أحجام العناصر** — كل الأبعاد والخطوط في التصميمات الستة
 * تُضرب بمعامل [scale] النسبي: الشاشة المرجعية 1280×720 (Full HD
 * landscape تقريباً)، فالهاتف الصغير يعطي أقل من ١ والتابلت أكبر و4K
 * يعطي ~٣ — فتبقى **نسب الزخارف والإطارات ثابتة** بلا تمديدٍ ولا
 * تشويه، وتُعاد مساحةُ الآيات ضبطها بقياسٍ فعليٍّ في كل حجم.
 */
@Composable
fun TvScaledStage(content: @Composable (scale: Float) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wDp = maxWidth
        val hDp = maxHeight
        val scale = remember(wDp, hDp, density) {
            val sw = wDp.value / 1280f
            val sh = hDp.value / 720f
            minOf(sw, sh).coerceIn(0.42f, 4f)
        }
        Box(Modifier.fillMaxSize()) { content(scale) }
        // _density محجوزة للاستخدام المستقبلي بقياساتٍ بالبكسل
        @Suppress("UNUSED_EXPRESSION") density
    }
}

/** حجم خطٍ نسبيٍّ بالsp — يتبع معامل التصميم في كل الشاشات */
internal fun scaledSp(base: Float, scale: Float) = (base * scale).sp

/** سماكةٌ نسبيةٌ بالdp للإطارات والزخارف */
internal fun scaledDp(base: Float, scale: Float) = (base * scale).dp
