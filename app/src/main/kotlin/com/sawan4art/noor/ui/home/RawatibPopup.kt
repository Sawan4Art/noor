package com.sawan4art.noor.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import com.sawan4art.noor.domain.prayer.PrayerMath
import com.sawan4art.noor.domain.prayer.RawatibSunan
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * منبثق السنن الرواتب — v1.92 (بلاغ المالك: «تعرض السنن الرواتب التي
 * قبل او بعد تلك الصلاه و تعرضها في اطار منبثق مكون من نقطه كبيره
 * سائله حيه مثل باقي تصميم التطبيق») — نقطةٌ سائلةٌ كبيرةٌ حافةُها
 * تتموّج وتتنفس بجيوبٍ متناغمةٍ كقطرة التذكير ومزلاج المظهر نفسه،
 * وتضغطُ العتمةُ أو خارج النقطة فتُغلق. الصوت عند الضغط على البطاقة
 * (فقاعةُ الماء) يُشغَّل قبل الفتح في HomeScreen.
 */
@Composable
fun RawatibPopup(key: PrayerTimeKey, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val data = remember(key) { RawatibSunan.forKey(key) }
    val name = remember(key) { PrayerMath.displayName(key, LocalDate.now()) }
    val interaction = remember { MutableInteractionSource() }

    // زمنٌ حيٌّ لا يسكن — موجةُ الحافة السائلة تدور بلا توقفٍ كالسائل
    val phase by rememberInfiniteTransition(label = "liquid").animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing)),
        label = "phase",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(1f)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = { /* داخل النقطة — تُلتقط فلا تُغلق */ },
                ),
        ) {
            // النقطة السائلة — حافةٌ موجيةٌ بثلاث جيوبٍ متناغمة
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension / 2f * 0.97f
                val n = 96
                val path = Path()
                for (i in 0..n) {
                    val a = i * ((2.0 * PI / n).toFloat())
                    val w = 1f +
                        0.016f * sin(3 * a + phase) +
                        0.011f * sin(5 * a - phase * 1.4f) +
                        0.007f * sin(8 * a + phase * 0.6f)
                    val x = cx + r * w * cos(a)
                    val y = cy + r * w * sin(a)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(
                    path,
                    brush = Brush.verticalGradient(
                        listOf(scheme.primaryContainer, scheme.secondaryContainer),
                        startY = cy - r,
                        endY = cy + r,
                    ),
                )
                drawPath(
                    path,
                    color = scheme.outline.copy(alpha = 0.30f),
                    style = Stroke(width = 2.dp.toPx()),
                )
                // لمعةٌ علوية صغيرة توحي ببلورة الماء (لغة السائل نفسها)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(cx - r * 0.32f, cy - r * 0.42f),
                        radius = r * 0.55f,
                    ),
                    radius = r * 0.55f,
                    center = Offset(cx - r * 0.32f, cy - r * 0.42f),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 30.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "سنن الرواتب",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                )
                Spacer(Modifier.height(16.dp))
                RawatibLine("قبلها", data.before, scheme.primary)
                Spacer(Modifier.height(8.dp))
                RawatibLine("بعدها", data.after, scheme.secondary)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = RawatibSunan.FOOTER,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

/** سطر السنة الواحدة — وسمُها «قبلها/بعدها» ونصُّها بركعاتها وحكمها */
@Composable
private fun RawatibLine(label: String, value: String, accent: Color) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.width(64.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
