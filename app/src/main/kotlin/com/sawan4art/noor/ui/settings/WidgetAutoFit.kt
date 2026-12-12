package com.sawan4art.noor.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * **v2.1.4 — درع الإفيضان الأفقي لصفحات الويدجت** (بلاغ المالك: «إصلاح
 * تزحلق الواجهة لليمين وقطع النصوص من الشمال في صفحتي الإعدادات
 * والمعاينة … حذف الخط الطويل والرفيع الموجود على أقصى اليسار»):
 *
 * الجذر: النافذة تُرفع كثافتها لعرض تصميمٍ موحّد (٣٦٠dp) — وعلى أجهزةٍ
 * بإعداد «حجم عرضٍ» أكبر أو حاشياتٍ عريضة تصير النافذة الفعلية أضيق
 * بالـdp من العرض المصمَّم، فيفيض كلُّ المحتوى أفقياً: يزحف بدايةُ RTL
 * (يمين الشاشة) وتُقطع نهاياتُ النصوص من الشمال، ويظهر «الخط الطويل
 * الرفيع» وهو ذيلُ عنصرٍ مقصوصٍ على الحافة اليسرى.
 *
 * العلاج هنا: إن قِيس عرضُ الحاوية أضيق من العرض المصمَّم [designWidthDp]
 * فالمحتوى يُقاس على العرض المصمَّم كاملاً ثم **يُصغَّر بنسبةٍ واحدةٍ
 * حول أعلى المنتصف** فيظهر كله متزناً في منتصف الشاشة بلا تزحلقٍ ولا
 * قطعٍ ولا ذيول — وعند العرض الكافي يمرّ بلا أي مساسٍ إطلاقاً.
 */
@Composable
fun AutoFitBox(
    modifier: Modifier = Modifier,
    designWidthDp: Float = 360f,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val designPx = with(density) { designWidthDp.dp.toPx() }
        val actualPx = constraints.maxWidth.toFloat()
        if (actualPx < designPx - 0.5f) {
            val scale = actualPx / designPx
            Box(
                Modifier
                    .fillMaxWidth()
                    .fitScale(designPx, scale),
            ) { content() }
        } else {
            content()
        }
    }
}

/** قياسٌ على العرض المصمَّم ثم تصغيرُ الرسم بالنسبة الواحدة — فراغٌ
 *  مصغَّرٌ صادقٌ في التخطيط لا قصٌّ ولا فيضان */
private fun Modifier.fitScale(designPx: Float, scale: Float): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(
        Constraints(minWidth = designPx.roundToInt(), maxWidth = designPx.roundToInt()),
    )
    layout(placeable.width, (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(IntOffsetZero) {
            scaleX = scale
            scaleY = scale
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
        }
    }
}

private val IntOffsetZero = androidx.compose.ui.unit.IntOffset.Zero
