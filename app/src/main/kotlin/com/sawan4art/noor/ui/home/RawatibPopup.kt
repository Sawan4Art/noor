package com.sawan4art.noor.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sawan4art.noor.domain.prayer.PrayerMath
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import com.sawan4art.noor.domain.prayer.RawatibSunan
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * المنبثق الصغير للسنن الرواتب المؤكدة — v1.93 (بلاغ المالك: «اعملها
 * شاشه منبثقه صغيره تخرج من ايوقنه اوقات الصلاه نفسها و كانها ولدت منها
 * بشكل جميل و شكل مربع و حواف دائريه»): بطاقةٌ صغيرةٌ مربعةٌ بحوافٍ
 * دائرية تنمو من نقطة ملامسة البطاقة التي ضُغطت (زهوٌّ ربيعيٌّ بـ
 * TransformOrigin عند حافة اللقاء)، وفي رأسها نقطةٌ سائلةٌ حيّةٌ
 * بلغة التطبيق نفسها — والضغطةُ خارجها أو زرُ الرجوع يُغلقها إلى
 * الصفحة نفسها ولا يخرج من التطبيق، والمؤكدةُ فقط تُعرض.
 */
@Composable
fun RawatibPopup(
    key: PrayerTimeKey,
    anchor: Rect,
    onDismiss: () -> Unit,
) {
    // زر الرجوع يغلق المنبثق ويرجع للصفحة التي قبلها — لا يخرج من التطبيق
    BackHandler(onBack = onDismiss)
    val scheme = MaterialTheme.colorScheme
    val data = remember(key) { RawatibSunan.forKey(key) }
    val name = remember(key) {
        PrayerMath.displayName(key, LocalDate.now(ZoneId.systemDefault()))
    }
    val density = LocalDensity.current
    // **v1.96 — بلاغ المالك: «بتظهر اعلى يمين الشاشه»** — مرساة البطاقة
    // إحداثياتُها في فضاء جذر النافذة والطبقةُ العائمة قد تكون منزاحةً
    // عنه بأجدادها؛ يُقاس مبدأ الطبقة نفسه ويُطرح فتكون الحسبة كلها في
    // الفضاء المحلي للطبقة فتولد المنبثقة من بطاقتها بالضبط
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }

    // الانبثاق من البطاقة — ينمو من نقطة الملامسة بزهوٍّ ربيعيٍّ
    val grow = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        grow.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
    }
    // نقطة السائل الصغيرة — زمنٌ حيٌّ لا يسكن
    val phase by rememberInfiniteTransition(label = "dot").animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(5200)),
        label = "phase",
    )

    val popupW = 246.dp
    val popupH = if (data.none) 178.dp else 228.dp
    val popupWPx = with(density) { popupW.toPx() }
    val popupHPx = with(density) { popupH.toPx() }
    val cfg = LocalConfiguration.current
    val screenWPx = with(density) { cfg.screenWidthDp.dp.toPx() }
    val screenHPx = with(density) { cfg.screenHeightDp.dp.toPx() }
    val pad = with(density) { 10.dp.toPx() }
    val gap = with(density) { 8.dp.toPx() }
    val ax = if (anchor.width > 0f) {
        anchor.center.x - overlayOrigin.x
    } else {
        screenWPx / 2f
    }
    val x = (ax - popupWPx / 2f).coerceIn(pad, (screenWPx - popupWPx - pad).coerceAtLeast(pad))
    val anchorTop = anchor.top - overlayOrigin.y
    val anchorBottom = anchor.bottom - overlayOrigin.y
    val above = anchor.top > 0f && anchorTop > popupHPx + gap * 2f
    val y = if (above) {
        anchorTop - popupHPx - gap
    } else {
        val below = anchorBottom + gap
        (if (below + popupHPx > screenHPx - pad) screenHPx - popupHPx - pad else below)
            .coerceAtLeast(pad)
    }
    // نقطة الولادة على حافة اللقاء — من البطاقة صعوداً أو نزولاً
    val pivotX = ((ax - x) / popupWPx).coerceIn(0.15f, 0.85f)
    val pivotY = if (above) 1f else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOrigin = it.positionInRoot() }
            .background(Color.Black.copy(alpha = 0.16f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = scheme.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                scheme.outline.copy(alpha = 0.32f),
            ),
            modifier = Modifier
                .absoluteOffset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .width(popupW)
                .height(popupH)
                .graphicsLayer {
                    val g = grow.value
                    scaleX = g
                    scaleY = g
                    alpha = g
                    transformOrigin = TransformOrigin(pivotX, pivotY)
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* داخلها لا تُغلق */ },
                ),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                // النقطة السائلة الحيّة — رأس البطاقة بلغة السائل
                Canvas(modifier = Modifier.size(30.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension / 2f * 0.8f
                    val n = 48
                    val path = Path()
                    for (i in 0..n) {
                        val a = i * ((2.0 * PI / n).toFloat())
                        val w = 1f +
                            0.10f * sin(3 * a + phase) +
                            0.06f * sin(5 * a - phase * 1.3f)
                        val px = cx + r * w * cos(a)
                        val py = cy + r * w * sin(a)
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    drawPath(
                        path,
                        brush = Brush.radialGradient(
                            listOf(scheme.primary, scheme.secondary),
                            center = Offset(cx, cy),
                            radius = r,
                        ),
                    )
                    drawPath(
                        path,
                        color = scheme.outline.copy(alpha = 0.35f),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
                Spacer(Modifier.height(8.dp))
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
