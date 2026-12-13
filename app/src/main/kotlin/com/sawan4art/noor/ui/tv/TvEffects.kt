package com.sawan4art.noor.ui.tv

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

/**
 * **v2.1.6 — طبقة المؤثرات المتحركة** (فصلٌ مطلوبٌ بالبلاغ: «المؤثرات
 * المتحركة» ملفٌّ مستقل) — حركاتٌ هادئةٌ مستمرةٌ لا تُشتت عن القرآن:
 * نجومٌ تومض بطورٍ مختلفٍ لكلٍّ منها، سحبٌ تنساب، فوانيسٌ يتذبذب
 * توهجها، مياهٌ تلمع، لمعانٌ ذهبيٌّ يمرُّ على الإطار، بتلاتٌ وغبارٌ
 * ضوئيٌّ يطفو، ونخيلٌ ونباتٌ يتمايل — كلٌّ منها متكررٌ سلسٌ بأداءٍ
 * خفيفٍ (ألفا وإزاحةٌ فقط).
 */

/** موجةٌ نابضةٌ ٠..١ متكررةٌ سلسة — قلب توهج الفوانيس والنجوم واللمعان */
@Composable
fun rememberPulse(periodMs: Int, phaseMs: Int = 0): Float {
    val t = rememberInfiniteTransition(label = "pulse")
    val v by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(periodMs, phaseMs, LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse-v",
    )
    return v
}

/** تمايلٌ حنونٌ -١..١ لنخيلٍ ونباتاتٍ وورودٍ */
@Composable
fun rememberSway(periodMs: Int = 5200): Float {
    val p = rememberPulse(periodMs)
    return sin(p * Math.PI * 2).toFloat()
}

/** نجومٌ تتلألأ — مواضعٌ ثابتةٌ بتأخيرٍ وطورٍ لكل نجمة */
@Composable
fun TwinklingStars(count: Int = 26, gold: Long, seed: Int = 7) {
    val pulse = rememberPulse(3000)
    Canvas(Modifier.fillMaxSize()) {
        val c = Color(gold)
        for (i in 0 until count) {
            // مواضع حتمية موزعة أعلى الشاشة (بلا عشوائيةٍ متغيرةٍ بين الإطارات)
            val fx = ((i * 173 + seed * 61) % 997) / 997f
            val fy = ((i * 89 + seed * 37) % 613) / 613f * 0.55f
            val starR = (((i * 31) % 17) / 17f + 0.35f) * size.width * 0.004f
            val phase = (i % 8) / 8f
            val tw = 0.35f + 0.65f * (sin((pulse + phase) * Math.PI * 2).toFloat().coerceIn(0f, 1f))
            val center = Offset(fx * size.width, fy * size.height)
            drawCircle(c.copy(alpha = 0.75f * tw), starR, center)
            // صليب لمعانٍ للنجوم الكبيرة
            if (starR > size.width * 0.0042f) {
                drawLine(
                    c.copy(alpha = 0.5f * tw),
                    Offset(center.x - starR * 2.4f, center.y),
                    Offset(center.x + starR * 2.4f, center.y),
                    starR * 0.5f,
                )
                drawLine(
                    c.copy(alpha = 0.5f * tw),
                    Offset(center.x, center.y - starR * 2.4f),
                    Offset(center.x, center.y + starR * 2.4f),
                    starR * 0.5f,
                )
            }
        }
    }
}

/** سحبٌ ناعمةٌ تنساب أفقيّاً ببطءٍ ثم تعود دورةً */
@Composable
fun DriftingClouds(count: Int = 4, speedMs: Int = 42000, tint: Long = 0xFF8FA6C9) {
    val p = rememberPulse(speedMs)
    Canvas(Modifier.fillMaxSize()) {
        val color = Color(tint)
        for (i in 0 until count) {
            val speedF = 0.5f + (i % 3) * 0.25f
            val cx = ((p * speedF + i * 0.27f) % 1.25f - 0.12f) * size.width
            val cy = size.height * (0.10f + 0.13f * (i % 3))
            val cw = size.width * (0.16f + 0.05f * (i % 4))
            val ch = cw * 0.32f
            drawCloud(color.copy(alpha = 0.16f), Offset(cx, cy), cw, ch)
        }
    }
}

/** سحابةٌ من ثلاث فقاعاتٍ بيضاويةٍ متراكبة */
private fun DrawScope.drawCloud(color: Color, center: Offset, w: Float, h: Float) {
    drawOval(color, topLeft = Offset(center.x - w / 2, center.y - h / 2), size = Size(w, h))
    drawOval(
        color,
        topLeft = Offset(center.x - w * 0.32f, center.y - h * 0.95f),
        size = Size(w * 0.55f, h * 0.95f),
    )
    drawOval(
        color,
        topLeft = Offset(center.x + w * 0.02f, center.y - h * 0.80f),
        size = Size(w * 0.48f, h * 0.82f),
    )
}

/** لمعانٌ ذهبيٌّ قطريٌّ يمسحُّ الشاشة كل دورةٍ بخفوتٍ */
@Composable
fun GoldSweep(design: TvDesignSpec, periodMs: Int = 6400) {
    val p = rememberPulse(periodMs)
    Canvas(Modifier.fillMaxSize()) {
        val x = (p * 1.6f - 0.3f) * size.width
        drawRect(
            Brush.linearGradient(
                listOf(
                    Color.Transparent,
                    Color(design.gold).copy(alpha = 0.10f),
                    Color(0xFFFFF6D8).copy(alpha = 0.16f),
                    Color(design.gold).copy(alpha = 0.10f),
                    Color.Transparent,
                ),
                start = Offset(x, 0f),
                end = Offset(x + size.width * 0.22f, size.height),
            ),
        )
    }
}

/** لمعةُ الماء — صفوفُ متواليةٍ تتوهج وتتحرك ببطءٍ على سطح النهر */
@Composable
fun WaterShimmer(design: TvDesignSpec, topFraction: Float) {
    val p = rememberPulse(5400)
    Canvas(Modifier.fillMaxSize()) {
        val topY = size.height * topFraction
        val rows = 7
        for (i in 0 until rows) {
            val fy = topY + (size.height - topY) * (i + 0.6f) / (rows + 0.4f)
            val width = size.width * (0.10f + 0.06f * (i % 3))
            val phase = (p + i * 0.16f) % 1f
            val cx = phase * size.width * 1.2f - width
            val alpha = 0.30f - i * 0.032f
            drawRoundRect(
                Color(design.glow).copy(alpha = alpha),
                topLeft = Offset(cx, fy),
                size = Size(width, 2.2f + i * 0.4f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f),
            )
        }
        // انعكاس القمر/المسجد: عمودٌ ذهبيٌ يتذبذب
        val mx = size.width * 0.62f
        drawRect(
            Brush.verticalGradient(
                listOf(Color(design.glow).copy(alpha = 0.16f), Color.Transparent),
                startY = topY,
            ),
            topLeft = Offset(mx - size.width * 0.03f, topY),
            size = Size(size.width * 0.06f, size.height - topY),
        )
    }
}

/** بتلاتٌ ورديةٌ تسقطٌ وتتمايل — خفيفةٌ وبطيئةٌ جداً */
@Composable
fun PetalDrift(count: Int = 10, color: Color, periodMs: Int = 16000) {
    val p = rememberPulse(periodMs)
    Canvas(Modifier.fillMaxSize()) {
        val c = color.copy(alpha = 0.5f)
        for (i in 0 until count) {
            val phase = (p + i * 0.13f) % 1f
            val y = phase * size.height
            val x = (((i * 197) % 977) / 977f) * size.width +
                sin((phase + i) * Math.PI * 3).toFloat() * size.width * 0.04f
            val r = size.width * 0.006f
            val rot = phase * 260f + i * 30f
            drawPetal(c, Offset(x, y), r, rot)
        }
    }
}

/** بتلةٌ واحدةٌ ممدودة — دورانٌ حول مركزها قبل الرسم */
private fun DrawScope.drawPetal(color: Color, center: Offset, r: Float, rotDeg: Float) {
    rotate(degrees = rotDeg, pivot = center) {
        val p = Path().apply {
            moveTo(center.x, center.y - r)
            cubicTo(
                center.x + r, center.y - r * 0.4f,
                center.x + r, center.y + r * 0.4f,
                center.x, center.y + r,
            )
            cubicTo(
                center.x - r, center.y + r * 0.4f,
                center.x - r, center.y - r * 0.4f,
                center.x, center.y - r,
            )
            close()
        }
        drawPath(p, color)
    }
}

/** غبارٌ ضوئيٌّ يطفو صعوداً بخفوتٍ — توهجٌ حيٌّ فوق الرقّ والمخمل */
@Composable
fun SparkleDust(count: Int = 14, color: Color, periodMs: Int = 12000) {
    val p = rememberPulse(periodMs)
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until count) {
            val phase = (p + i * 0.11f) % 1f
            val y = (1f - phase) * size.height
            val x = (((i * 271) % 907) / 907f) * size.width +
                sin((phase + i * 2) * Math.PI * 2).toFloat() * size.width * 0.02f
            val r = size.width * (0.0015f + 0.0018f * ((i % 4) / 4f))
            val alpha = (sin(phase * Math.PI).toFloat()) * 0.5f
            drawCircle(color.copy(alpha = alpha), r, Offset(x, y))
        }
    }
}

/** رماد الجمر فوق الزمرد — نقاطٌ نازلةٌ نادرةٌ بلونٍ ذهبيٍّ */
@Composable
fun EmberFall(design: TvDesignSpec, count: Int = 8) {
    val p = rememberPulse(14000)
    Canvas(Modifier.fillMaxSize()) {
        val c = Color(design.glow).copy(alpha = 0.45f)
        for (i in 0 until count) {
            val phase = (p + i * 0.17f) % 1f
            val y = phase * size.height
            val x = size.width * (((i * 149) % 883) / 883f) +
                sin((phase + i) * Math.PI * 2).toFloat() * size.width * 0.015f
            drawCircle(c, size.width * 0.0022f, Offset(x, y))
        }
    }
}
