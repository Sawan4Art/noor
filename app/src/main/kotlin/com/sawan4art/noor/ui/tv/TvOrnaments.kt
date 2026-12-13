package com.sawan4art.noor.ui.tv

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * **v2.1.6 — طبقة الزخارف والإطارات المعمارية** (فصلٌ مطلوبٌ بالبلاغ:
 * «رسم الزخارف والإطارات» ملفٌّ مستقل) — رقع الآيات بأشكالها المختلفة،
 * الفوانيس المرسومة، الستائر، الورود، وأرابيسك الزوايا — كلها
 * composable مستقلةٌ بأبعادٍ نسبيةٍ وألوانٍ من مواصفة التصميم، فكل
 * عنصرٍ قابلٌ للتعديل والتحريكٍ بمعزلٍ عن البقية.
 */

/** رقعة الآيات بأركانٍ مقوّسةٍ رباعية (مرجع «ليلة الفانوس») */
val ScallopedStageShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = minOf(w, h) * 0.16f
    moveTo(c, 0f)
    lineTo(w - c, 0f)
    quadraticTo(w - c * 0.25f, 0f, w - c * 0.25f, c * 0.25f)
    quadraticTo(w, c * 0.25f, w, c)
    lineTo(w, h - c)
    quadraticTo(w, h - c * 0.25f, w - c * 0.25f, h - c * 0.25f)
    quadraticTo(w - c * 0.25f, h, w - c, h)
    lineTo(c, h)
    quadraticTo(c * 0.25f, h, c * 0.25f, h - c * 0.25f)
    quadraticTo(0f, h - c * 0.25f, 0f, h - c)
    lineTo(0f, c)
    quadraticTo(0f, c * 0.25f, c * 0.25f, c * 0.25f)
    quadraticTo(c, 0f, c, 0f)
    close()
}

/** رقعة الآيات بأركانٍ مقلوبةٍ داخليةٍ (مرجع «المحراب الزمردي») */
val MihrabStageShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = minOf(w, h) * 0.22f
    moveTo(0f, 0f)
    lineTo(w * 0.5f - c, 0f)
    quadraticTo(w * 0.5f, 0f, w * 0.5f, c)
    quadraticTo(w * 0.5f, 0f, w * 0.5f + c, 0f)
    lineTo(w, 0f)
    lineTo(w, h * 0.5f - c)
    quadraticTo(w, h * 0.5f, w - c, h * 0.5f)
    quadraticTo(w, h * 0.5f, w, h * 0.5f + c)
    lineTo(w, h)
    lineTo(w * 0.5f + c, h)
    quadraticTo(w * 0.5f, h, w * 0.5f, h - c)
    quadraticTo(w * 0.5f, h, w * 0.5f - c, h)
    lineTo(0f, h)
    lineTo(0f, h * 0.5f + c)
    quadraticTo(0f, h * 0.5f, c, h * 0.5f)
    quadraticTo(0f, h * 0.5f, 0f, h * 0.5f - c)
    close()
}

/** رقعة ورق الرقّ بحوافٍ ناعمةٍ شبه دائرية (مرجع «مخطوط الرقّ») */
val ParchmentStageShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = minOf(w, h) * 0.13f
    moveTo(c * 1.6f, 0f)
    lineTo(w - c * 1.6f, 0f)
    quadraticTo(w - c * 0.4f, h * 0.02f, w - c * 0.9f, h * 0.10f)
    lineTo(w - c * 0.9f, h * 0.9f)
    quadraticTo(w - c * 0.4f, h * 0.98f, w - c * 1.6f, h)
    lineTo(c * 1.6f, h)
    quadraticTo(c * 0.4f, h * 0.98f, c * 0.9f, h * 0.9f)
    lineTo(c * 0.9f, h * 0.10f)
    quadraticTo(c * 0.4f, h * 0.02f, c * 1.6f, 0f)
    close()
}

/** شريط الآيات المستطيل (مرجع «المدّ النيلي») */
val BandStageShape = GenericShape { size, _ ->
    val c = minOf(size.width, size.height) * 0.5f
    val r = androidx.compose.ui.geometry.CornerRadius(c)
    val p = Path()
    p.addRoundRect(
        androidx.compose.ui.geometry.RoundRect(
            0f, 0f, size.width, size.height,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(c * 0.35f, c * 0.35f),
        ),
    )
    p
}

/**
 * **الفانوس المرسوم** — قبةٌ وجسمٌ شبكيٌ وقاعدةٌ وعلبةٌ، يعلوه توهجٌ
 * نابضٌ يتحكم به [glow] (٠..١) القادم من طبقة المؤثرات.
 */
@Composable
fun TvLantern(
    design: TvDesignSpec,
    modifier: Modifier = Modifier,
    glow: Float,
    hanging: Boolean = true,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val gold = Color(design.gold)
        val metal = gold.copy(alpha = 0.9f)
        val glass = Color(design.glow).copy(alpha = 0.35f + glow * 0.30f)
        val halo = Color(design.glow)

        // هالة التوهج النابض حول الجسم
        drawCircle(halo.copy(alpha = 0.12f + glow * 0.22f), w * (0.62f + glow * 0.10f), Offset(cx, h * 0.52f))
        drawCircle(halo.copy(alpha = 0.10f + glow * 0.16f), w * 0.85f, Offset(cx, h * 0.52f))

        if (hanging) {
            // الحبل والحلقة
            drawLine(metal, Offset(cx, 0f), Offset(cx, h * 0.085f), w * 0.02f)
            drawCircle(metal, w * 0.05f, Offset(cx, h * 0.10f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.015f))
        }
        // القبة المخروطية
        val capTop = if (hanging) h * 0.12f else h * 0.05f
        val cap = Path().apply {
            moveTo(cx - w * 0.16f, capTop + h * 0.07f)
            lineTo(cx, capTop)
            lineTo(cx + w * 0.16f, capTop + h * 0.07f)
            close()
        }
        drawPath(cap, metal)
        drawCircle(gold.copy(alpha = 0.7f), w * 0.035f, Offset(cx, capTop + h * 0.075f))
        // جسم الفانوس: حلقاتٌ أفقيةٌ وزجاجٌ متوهج
        val bodyTop = capTop + h * 0.07f
        val bodyH = h * 0.52f
        val bodyW = w * 0.34f
        drawRoundRect(
            glass,
            topLeft = Offset(cx - bodyW / 2, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(bodyW * 0.16f),
        )
        // شعلةٌ داخليةٌ نابضة
        drawCircle(
            Color(0xFFFFF3C8).copy(alpha = 0.55f + glow * 0.40f),
            bodyW * (0.22f + glow * 0.05f),
            Offset(cx, bodyTop + bodyH * 0.45f),
        )
        drawCircle(
            Color(0xFFFFC96B).copy(alpha = 0.75f),
            bodyW * 0.10f,
            Offset(cx, bodyTop + bodyH * 0.48f),
        )
        // قوائم معدنية
        for (i in 0..3) {
            val t = i / 3f
            val xOff = bodyW / 2 * (0.35f + 0.65f * sin(Math.PI * t).toFloat())
            drawLine(
                metal,
                Offset(cx - xOff, bodyTop + h * 0.02f),
                Offset(cx - bodyW / 2 * 0.9f, bodyTop + bodyH),
                w * 0.012f,
            )
            drawLine(
                metal,
                Offset(cx + xOff, bodyTop + h * 0.02f),
                Offset(cx + bodyW / 2 * 0.9f, bodyTop + bodyH),
                w * 0.012f,
            )
        }
        // حلقات أفقية زخرفية
        for (i in 1..3) {
            val y = bodyTop + bodyH * i / 4f
            drawLine(metal.copy(alpha = 0.7f), Offset(cx - bodyW / 2, y), Offset(cx + bodyW / 2, y), w * 0.010f)
        }
        // قاعدة مخروطية وعلبة القطرات
        val baseTop = bodyTop + bodyH
        val base = Path().apply {
            moveTo(cx - bodyW * 0.5f, baseTop)
            lineTo(cx + bodyW * 0.5f, baseTop)
            lineTo(cx + bodyW * 0.30f, baseTop + h * 0.10f)
            lineTo(cx - bodyW * 0.30f, baseTop + h * 0.10f)
            close()
        }
        drawPath(base, metal)
        drawCircle(gold.copy(alpha = 0.85f), w * 0.045f, Offset(cx, baseTop + h * 0.115f))
    }
}

/** ستائرٌ حمراءٌ عُلويةٌ بطيّاتٍ وتدلٍّ ذهبيٍّ (مرجع «المخمل الملكي») */
@Composable
fun TvCurtains(design: TvDesignSpec) {
    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
        val w = size.width
        val h = size.height
        val red = Color(0xFF8E0E1E)
        val dark = Color(0xFF5A0812)
        val gold = Color(design.gold)
        fun curtain(x0: Float, x1: Float, flip: Boolean) {
            val p = Path().apply {
                moveTo(x0, 0f)
                lineTo(x1, 0f)
                // حافةٌ متموجةٌ بالطيّات
                val n = 5
                for (i in n downTo 0) {
                    val t = i / n.toFloat()
                    val x = x0 + (x1 - x0) * t
                    val dip = h * (0.28f + 0.16f * sin(Math.PI * t).toFloat())
                    lineTo(x, dip * if (flip) 1f else 1f)
                }
                close()
            }
            drawPath(p, red)
            // طيّاتٌ عموديةٌ أغمق
            for (i in 0..6) {
                val t = i / 6f
                val x = x0 + (x1 - x0) * t
                drawLine(
                    dark.copy(alpha = 0.55f),
                    Offset(x, 0f),
                    Offset(x, h * (0.30f + 0.14f * sin(Math.PI * t).toFloat())),
                    w * 0.006f,
                )
            }
        }
        curtain(0f, w * 0.16f, false)
        curtain(w * 0.84f, w, false)
        // حبل التدلية الذهبي العلوي
        drawLine(gold.copy(alpha = 0.8f), Offset(0f, h * 0.05f), Offset(w, h * 0.05f), 2.5f)
        // شرابة تدلٍّ ذهبية عند طرف كل ستارة
        fun tassel(x: Float) {
            drawLine(gold, Offset(x, h * 0.30f), Offset(x, h * 0.52f), w * 0.004f)
            drawCircle(gold, w * 0.008f, Offset(x, h * 0.32f))
            val p = Path().apply {
                moveTo(x - w * 0.012f, h * 0.52f)
                lineTo(x + w * 0.012f, h * 0.52f)
                lineTo(x + w * 0.008f, h * 0.78f)
                lineTo(x - w * 0.008f, h * 0.78f)
                close()
            }
            drawPath(p, gold.copy(alpha = 0.9f))
        }
        tassel(w * 0.16f)
        tassel(w * 0.84f)
    }
}

/** ورودٌ حمراءٌ بأوراقٍ (مرجع «المخمل الملكي») — تتمايل لاحقاً بالتأثير */
@Composable
fun TvRoses(design: TvDesignSpec, modifier: Modifier, sway: Float) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val rose = Color(0xFFC41E3A)
        val roseDark = Color(0xFF8E1226)
        val leaf = Color(0xFF2E6B3A)
        fun rose(cx: Float, cy: Float, r: Float) {
            drawCircle(roseDark, r, Offset(cx, cy))
            drawCircle(rose, r * 0.82f, Offset(cx, cy))
            // بتلات لولبية
            for (i in 0 until 5) {
                val a = Math.PI * 2 * i / 5.0 + sway * 0.3
                drawCircle(
                    roseDark.copy(alpha = 0.55f),
                    r * 0.30f,
                    Offset(cx + (r * 0.42f * cos(a)).toFloat(), cy + (r * 0.42f * sin(a)).toFloat()),
                )
            }
            drawCircle(Color(0xFFE8556F), r * 0.30f, Offset(cx, cy))
        }
        fun leaf(x: Float, y: Float, r: Float, a: Double) {
            val p = Path().apply {
                moveTo(x, y)
                quadraticTo(
                    x + (r * cos(a - 0.6)).toFloat(), y + (r * sin(a - 0.6)).toFloat(),
                    x + (r * cos(a)).toFloat(), y + (r * sin(a)).toFloat(),
                )
                quadraticTo(
                    x + (r * cos(a + 0.6)).toFloat(), y + (r * sin(a + 0.6)).toFloat(),
                    x, y,
                )
                close()
            }
            drawPath(p, leaf)
        }
        // باقة يسار/يمين حسب الجانب
        rose(w * 0.30f, h * 0.52f, w * 0.16f)
        rose(w * 0.62f, h * 0.62f, w * 0.13f)
        rose(w * 0.16f, h * 0.74f, w * 0.10f)
        leaf(w * 0.42f, h * 0.60f, w * 0.14f, 0.4 + sway * 0.2)
        leaf(w * 0.50f, h * 0.72f, w * 0.12f, 2.6 + sway * 0.2)
        leaf(w * 0.24f, h * 0.82f, w * 0.10f, 1.6 + sway * 0.2)
    }
}

/** أرابيسك زوايا — دوائرٌ وبتلاتٌ ذهبيةٌ بأركان الشاشة */
@Composable
fun TvCornerArabesque(design: TvDesignSpec, corner: Int) {
    Canvas(Modifier.fillMaxSize()) {
        val s = minOf(size.width, size.height)
        val u = s * 0.16f
        val gold = Color(design.gold).copy(alpha = 0.65f)
        translate(
            when (corner) {
                0, 2 -> u * 0.6f
                else -> size.width - u * 1.6f
            },
            when (corner) {
                0, 1 -> u * 0.6f
                else -> size.height - u * 1.6f
            },
        ) {
            // قوسٌ ربع دائرة
            drawArc(
                gold, 0f, 90f, false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(u * 0.05f),
                topLeft = Offset(0f, 0f), size = Size(u, u),
            )
            drawArc(
                gold.copy(alpha = 0.5f), 0f, 90f, false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(u * 0.03f),
                topLeft = Offset(u * 0.18f, u * 0.18f), size = Size(u * 0.64f, u * 0.64f),
            )
            // ورقةٌ وبرعمٌ وسط القوس
            val leaf = Path().apply {
                moveTo(u * 0.5f, u * 0.5f)
                quadraticTo(u * 0.75f, u * 0.30f, u * 0.95f, u * 0.5f)
                quadraticTo(u * 0.75f, u * 0.70f, u * 0.5f, u * 0.5f)
                close()
            }
            drawPath(leaf, gold.copy(alpha = 0.55f))
            drawCircle(gold, u * 0.045f, Offset(u * 0.5f, u * 0.5f))
        }
    }
}

/** نهرٌ بشلالٍ ثابتٍ — اللمعان الحي فوقه في المؤثرات */
@Composable
fun TvWaterScene(design: TvDesignSpec, topFraction: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val topY = size.height * topFraction
        drawWaterBody(topY, Color(0xFF0A1B3C), Color(0xFF3C5E8F))
        // الشلال: صفٌ من الأعمدة البيضاء النازلة عند اليمين
        val wx = size.width * 0.86f
        for (i in 0 until 5) {
            val x = wx + i * size.width * 0.022f
            drawRect(
                Color(0xFFDDEBF5).copy(alpha = 0.5f),
                topLeft = Offset(x, topY - size.height * 0.045f),
                size = Size(size.width * 0.010f, size.height * 0.055f),
            )
        }
    }
}
