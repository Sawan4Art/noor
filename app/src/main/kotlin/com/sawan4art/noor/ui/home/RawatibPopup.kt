package com.sawan4art.noor.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sawan4art.noor.domain.prayer.PrayerMath
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import com.sawan4art.noor.domain.prayer.RawatibSunan
import java.time.LocalDate
import java.time.ZoneId

/**
 * المنبثق الصغير للسنن الرواتب المؤكدة — v1.93 (بلاغ المالك: «اعملها
 * شاشه منبثقه صغيره تخرج من ايوقنه اوقات الصلاه نفسها») — الضغطةُ خارجها
 * أو زرُّ الرجوع يُغلقها إلى الصفحة نفسها ولا يخرج من التطبيق.
 *
 * **v1.100 — بلاغ المالك: «خلي الشاشات المنبثقه الخاصه بالسنن الرواتب
 * تفتح في منتصف الشاشه كلها و شيل منها النقطه السائله الحيه و اكتفي
 * بداخلها بنص مختصر جدا يعرض السنن القبليه و البعديه فقط»** — تغيّران
 * جذريان:
 * ١. **Dialog حقيقي** بدل الطبقة المحسوبة: كان التموضع يُشتق من أبعاد
 *    النافذة (screenWidthDp/screenHeightDp) داخل صندوق الشاشة الرئيسية
 *    ففيُزاح المركزُ بمقدار المسافات العلوية وتمركز الرسم بين الحاويات —
 *    الآن `Dialog` بنافذةٍ ملءِ الشاشة تُبنيها النافذةُ نفسها في **منتصف
 *    الشاشة كلها مطلقاً** على كل جهازٍ وبكل حجمٍ وحالة شريطٍ وحالة مزلاج.
 * ٢. **نصٌّ مختصرٌ بلا نقطةٍ سائلة**: أُزيلت Canvasُ القطرة المتحركة
 *    وكل إطاراتها، فالبطاقة الآن عنوانُ الصلاة وتحته سطرا «قبلها» و
 *    «بعدها» فقط — أبسطُ وأهدأ وأوضحُ قراءةً، وحجمُها انكمش ليليق
 *    بالمحتوى المختصر.
 */
@Composable
fun RawatibPopup(
    key: PrayerTimeKey,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val scheme = MaterialTheme.colorScheme
    // v1.104 — سنن الرواتب لصلاة الجمعة: يومُ الظهر جمعةً تُعرض سننُها
    // (ركعتان قبلها وأربعٌ بعدها) لا سننُ الظهر العادية
    val today0 = remember { LocalDate.now(ZoneId.systemDefault()) }
    val isFriday = today0.dayOfWeek == java.time.DayOfWeek.FRIDAY
    val data = remember(key, isFriday) { RawatibSunan.forKey(key, isFriday) }
    val name = remember(key) {
        PrayerMath.displayName(key, LocalDate.now(ZoneId.systemDefault()))
    }

    // الانبثاق من المركز — ينمو بزهوٍّ ربيعيٍّ
    val grow = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        grow.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // الحجب الصلب خارج البطاقة — الضغطة تُغلق كما زر الرجوع
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.32f)),
                modifier = Modifier
                    .width(246.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* داخلها لا تُغلق */ },
                    )
                    .graphicsLayer {
                        val g = grow.value
                        scaleX = g
                        scaleY = g
                        alpha = g
                    },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    if (data.none) {
                        Text(
                            text = RawatibSunan.NONE_NOTE,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        data.before?.let {
                            RawatibLine("قبلها", it, scheme.primary)
                            Spacer(Modifier.height(8.dp))
                        }
                        data.after?.let { RawatibLine("بعدها", it, scheme.secondary) }
                    }
                }
            }
        }
    }
}

/** سطر السنة الواحدة — وسمُها «قبلها/بعدها» ونصُّها المؤكد */
@Composable
private fun RawatibLine(label: String, value: String, accent: Color) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.width(58.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
