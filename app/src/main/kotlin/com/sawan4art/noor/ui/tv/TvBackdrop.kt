package com.sawan4art.noor.ui.tv

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * **v2.1.6 — طبقة الخلفيات المرسومة برمجياً** (فصلٌ معماريٌّ مطلوبٌ
 * بالبلاغ: «رسم الخلفيات» ملفٌّ مستقل) — تدرج السماء والمشاهد الثابتة
 * (مسجد، قمر، نخيل، أنماط مخملية وماندالا، شمس فجر) كلها مساراتٌ
 * مرسومةٌ بالكانفس بلا صورٍ جاهزة، وكلها بأبعادٍ نسبيةٍ فتتكيف مع
 * أي شاشةٍ من الهاتف إلى 4K بلا تشويه.
 */

/** تدرج سماء التصميم + طبقة مشهده — نقطة البداية لكل تصميم */
@Composable
fun TvBackdrop(design: TvDesignSpec) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(design.skyTop), Color(design.skyBottom)))),
    )
}

/** إطار سقفيّ منقوش — أقواسٌ ذهبيةٌ خفيفةٌ أعلى الخلفية (دخلة الزوايا) */
@Composable
fun TvBackdropFrame(design: TvDesignSpec, scale: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val gold = Color(design.gold).copy(alpha = 0.5f)
        val w = size.width
        val h = size.height
        val s = scale
        val stroke = 2.2f * s
        // قوسان علويان متداخلمان على الطرفين
        drawArc(
            color = gold, startAngle = 0f, sweepAngle = 90f, useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
            topLeft = Offset(-w * 0.16f, -w * 0.16f), size = Size(w * 0.32f, w * 0.32f),
        )
        drawArc(
            color = gold, startAngle = 90f, sweepAngle = 90f, useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
            topLeft = Offset(w * 0.84f, -w * 0.16f), size = Size(w * 0.32f, w * 0.32f),
        )
    }
}

/** نمط المخمل — معيناتٌ صغيرةٌ خافتةٌ متكررةٌ على خلفيةٍ حمراء */
fun DrawScope.drawDamaskPattern(color: Color, alpha: Float = 0.08f) {
    val w = size.width
    val h = size.height
    val stepX = w / 14f
    val stepY = h / 9f
    val paint = color.copy(alpha = alpha)
    var row = 0
    var y = stepY / 2
    while (y < h) {
        var x = if (row % 2 == 0) 0f else stepX / 2
        while (x < w) {
            val r = min(stepX, stepY) * 0.16f
            drawDiamond(paint, Offset(x, y), r)
            x += stepX
        }
        y += stepY
        row++
    }
}

/** معينٌ صغيرٌ ممتلئ */
private fun DrawScope.drawDiamond(color: Color, center: Offset, r: Float) {
    val p = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r, center.y)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r, center.y)
        close()
    }
    drawPath(p, color)
}

/** نمط النيلي الهندسي — نجمةٌ ثمانيةٌ خافتةٌ متكررة */
fun DrawScope.drawIndigoPattern(color: Color) {
    val w = size.width
    val h = size.height
    val step = w / 10f
    val paint = color.copy(alpha = 0.05f)
    var y = step / 2
    var row = 0
    while (y < h) {
        var x = if (row % 2 == 0) 0f else step / 2
        while (x < w) {
            drawStar8(paint, Offset(x, y), step * 0.30f)
            x += step
        }
        y += step
        row++
    }
}

/** نجمة ثمانية مفرغة (حدودٌ فقط) */
fun DrawScope.drawStar8(color: Color, center: Offset, r: Float, strokeWidth: Float = 2f) {
    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(strokeWidth)
    val pOuter = Path()
    val pInner = Path()
    for (i in 0 until 4) {
        val a = Math.PI / 4 * i
        val px = center.x + (r * cos(a)).toFloat()
        val py = center.y + (r * sin(a)).toFloat()
        if (i == 0) pOuter.moveTo(px, py) else pOuter.lineTo(px, py)
    }
    pOuter.close()
    val r2 = r * 0.42f
    for (i in 0 until 4) {
        val a = Math.PI / 4 * i + Math.PI / 8
        val px = center.x + (r2 * cos(a)).toFloat()
        val py = center.y + (r2 * sin(a)).toFloat()
        if (i == 0) pInner.moveTo(px, py) else pInner.lineTo(px, py)
    }
    pInner.close()
    drawPath(pOuter, color, style = stroke)
    drawPath(pInner, color, style = stroke)
}

/**
 * ظلّ مسجدٍ أفقيٌّ — قبابٌ ومآذنٌ مرسومةٌ بالمسار؛ [lit] يضيء
 * الحواف بلون ذهبيٍّ دافئٍ كالصور المرجعية.
 */
fun DrawScope.drawMasjidSilhouette(
    baseY: Float,
    width: Float,
    color: Color,
    litColor: Color?,
    scale: Float = 1f,
) {
    val cx = size.width / 2f
    val domeR = width * 0.11f * scale
    val bodyH = domeR * 1.15f

    fun domePath(centerX: Float, r: Float, topY: Float): Path = Path().apply {
        moveTo(centerX - r, topY + r * 0.85f)
        // قبةٌ بصليةٌ بمنحنيين
        cubicTo(centerX - r * 1.25f, topY + r * 0.1f, centerX - r * 0.55f, topY - r * 0.28f, centerX, topY - r * 0.75f)
        cubicTo(centerX + r * 0.55f, topY - r * 0.28f, centerX + r * 1.25f, topY + r * 0.1f, centerX + r, topY + r * 0.85f)
        close()
    }

    fun minaretPath(x: Float, w: Float, h: Float): Path = Path().apply {
        moveTo(x - w / 2, baseY)
        lineTo(x - w * 0.42f, baseY - h)
        lineTo(x - w * 0.18f, baseY - h - h * 0.06f)
        lineTo(x - w * 0.10f, baseY - h - h * 0.02f)
        lineTo(x - w * 0.10f, baseY)
        moveTo(x + w / 2, baseY)
        lineTo(x + w * 0.42f, baseY - h)
        lineTo(x + w * 0.18f, baseY - h - h * 0.06f)
        lineTo(x + w * 0.10f, baseY - h - h * 0.02f)
        lineTo(x + w * 0.10f, baseY)
        close()
    }

    // القبة الكبرى وجسمان جانبيان
    val mainTop = baseY - bodyH - domeR * 0.4f
    drawPath(domePath(cx, domeR, mainTop), color)
    drawRect(color, topLeft = Offset(cx - domeR, baseY - bodyH), size = Size(domeR * 2, bodyH))
    val sideR = domeR * 0.62f
    drawPath(domePath(cx - width * 0.24f, sideR, baseY - bodyH * 0.8f), color)
    drawRect(
        color, topLeft = Offset(cx - width * 0.24f - sideR, baseY - bodyH * 0.8f),
        size = Size(sideR * 2, bodyH * 0.8f),
    )
    drawPath(domePath(cx + width * 0.24f, sideR, baseY - bodyH * 0.8f), color)
    drawRect(
        color, topLeft = Offset(cx + width * 0.24f - sideR, baseY - bodyH * 0.8f),
        size = Size(sideR * 2, bodyH * 0.8f),
    )
    // مآذن أربع
    val mW = width * 0.018f * scale
    val mH = bodyH * 2.1f
    listOf(
        cx - width * 0.38f, cx - width * 0.30f, cx + width * 0.30f, cx + width * 0.38f,
    ).forEach { mx ->
        drawPath(minaretPath(mx, mW, mH), color)
    }
    // إضاءة القبة والمآذن بحدٍّ ذهبيٍّ
    if (litColor != null) {
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(2.4f * scale)
        drawPath(domePath(cx, domeR, mainTop), litColor, style = stroke)
        listOf(
            cx - width * 0.38f, cx - width * 0.30f, cx + width * 0.30f, cx + width * 0.38f,
        ).forEach { mx ->
            drawPath(minaretPath(mx, mW, mH), litColor, style = stroke)
        }
    }
}

/** نخلة ظلّيةٌ — جذعٌ منحنٍ وسعفٌ متقوسٌ؛ [swayRad] ميلٌ للسعف */
fun DrawScope.drawPalm(x: Float, baseY: Float, height: Float, color: Color, swayRad: Float) {
    val trunkW = height * 0.045f
    val topX = x + height * 0.10f
    val topY = baseY - height
    val trunk = Path().apply {
        moveTo(x - trunkW / 2, baseY)
        quadraticTo(x + trunkW * 0.2f, baseY - height * 0.55f, topX - trunkW * 0.22f, topY)
        lineTo(topX + trunkW * 0.34f, topY + height * 0.012f)
        quadraticTo(x + trunkW * 0.8f, baseY - height * 0.5f, x + trunkW / 2, baseY)
        close()
    }
    drawPath(trunk, color)
    // تسع سعفاتٍ بقوسٍ بيزيه لكلٍّ منها
    for (i in 0..8) {
        val a = Math.PI * (0.08 + 0.84 * i / 8.0) + swayRad
        val len = height * (0.30f + 0.05f * (i % 3))
        val ex = topX + (len * cos(a)).toFloat()
        val ey = topY + (len * sin(a) * 0.9f).toFloat() - height * 0.03f
        val leaf = Path().apply {
            moveTo(topX, topY)
            quadraticTo(
                topX + (len * cos(a) * 0.5f).toFloat(),
                topY + (len * sin(a) * 0.42f).toFloat() - height * 0.09f,
                ex, ey,
            )
            quadraticTo(
                topX + (len * cos(a) * 0.52f).toFloat(),
                topY + (len * sin(a) * 0.5f).toFloat(),
                topX, topY + height * 0.015f,
            )
            close()
        }
        drawPath(leaf, color)
    }
}

/** قمرٌ كاملٌ أو هلالٌ بهالةٍ ناعمة */
fun DrawScope.drawMoon(center: Offset, radius: Float, color: Color, crescent: Boolean, glow: Color) {
    drawCircle(glow.copy(alpha = 0.10f), radius * 1.9f, center)
    drawCircle(glow.copy(alpha = 0.16f), radius * 1.45f, center)
    drawCircle(color, radius, center)
    if (crescent) {
        // اقطع قرصاً منزاحاً بلون السماء المحلي — يرسمه المتصل فوقه
        drawCircle(glow.copy(alpha = 0f), 0f, center)
    }
}

/** ماندالا ذهبية — حلقاتٌ وبتلاتٌ شعاعيةٌ كمرجع «المدّ النيلي» */
fun DrawScope.drawMandala(center: Offset, radius: Float, color: Color, alpha: Float) {
    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(1.8f)
    val c = color.copy(alpha = alpha)
    drawCircle(c, radius, center, style = stroke)
    drawCircle(c, radius * 0.72f, center, style = stroke)
    drawCircle(c, radius * 0.45f, center, style = stroke)
    drawCircle(c.copy(alpha = alpha * 0.5f), radius * 0.18f, center)
    // بتلات شعاعية: 16 بتلةً بأسنان
    for (i in 0 until 16) {
        val a = Math.PI * 2 * i / 16.0
        rotate(degrees = Math.toDegrees(a).toFloat(), pivot = center) {
            val petal = Path().apply {
                moveTo(center.x, center.y - radius * 0.45f)
                cubicTo(
                    center.x - radius * 0.10f, center.y - radius * 0.62f,
                    center.x - radius * 0.10f, center.y - radius * 0.85f,
                    center.x, center.y - radius * 0.97f,
                )
                cubicTo(
                    center.x + radius * 0.10f, center.y - radius * 0.85f,
                    center.x + radius * 0.10f, center.y - radius * 0.62f,
                    center.x, center.y - radius * 0.45f,
                )
                close()
            }
            drawPath(petal, c, style = stroke)
        }
    }
    // نقاط زخرفية بين البتلات
    for (i in 0 until 8) {
        val a = Math.PI * 2 * i / 8.0 + Math.PI / 8
        val px = center.x + (radius * 0.84f * cos(a)).toFloat()
        val py = center.y + (radius * 0.84f * sin(a)).toFloat()
        drawCircle(c, radius * 0.035f, Offset(px, py))
    }
}

/** شمس الفجر — قرصٌ ساطعٌ بأشعةٍ طويلةٍ خافتة */
fun DrawScope.drawDawnSun(center: Offset, radius: Float, core: Color, ray: Color) {
    drawCircle(ray.copy(alpha = 0.10f), radius * 2.6f, center)
    drawCircle(ray.copy(alpha = 0.18f), radius * 1.8f, center)
    drawCircle(ray.copy(alpha = 0.30f), radius * 1.25f, center)
    drawCircle(core, radius, center)
    for (i in 0 until 12) {
        val a = Math.PI * 2 * i / 12.0 + 0.26
        val x1 = center.x + (radius * 1.35f * cos(a)).toFloat()
        val y1 = center.y + (radius * 1.35f * sin(a)).toFloat()
        val x2 = center.x + (radius * (1.9f + 0.25f * (i % 2)) * cos(a)).toFloat()
        val y2 = center.y + (radius * (1.9f + 0.25f * (i % 2)) * sin(a)).toFloat()
        drawLine(
            ray.copy(alpha = 0.35f), Offset(x1, y1), Offset(x2, y2),
            strokeWidth = radius * 0.07f,
        )
    }
}

/** خشبة أرضيةٍ بألواحٍ أفقيةٍ دافئةٍ (مكتبة الرقّ) */
fun DrawScope.drawWoodFloor(topY: Float, color: Color, grain: Color) {
    val h = size.height - topY
    drawRect(color, topLeft = Offset(0f, topY), size = Size(size.width, h))
    val planks = 5
    for (i in 1 until planks) {
        val y = topY + h * i / planks
        drawLine(grain.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), 1.6f)
    }
    // عروق خفيفة عشوائية ثابتة
    for (i in 0 until 14) {
        val x = size.width * (0.06f + 0.065f * i)
        val y = topY + h * ((i * 37 % 97) / 100f + 0.05f)
        drawLine(grain.copy(alpha = 0.22f), Offset(x, y), Offset(x + size.width * 0.05f, y), 1.2f)
    }
}

/** شلالٌ نهرٌ أفقيةٌ بلمعان — التفاصيل الحية في [TvEffects] */
fun DrawScope.drawWaterBody(topY: Float, deep: Color, surface: Color) {
    val h = size.height - topY
    drawRect(deep, topLeft = Offset(0f, topY), size = Size(size.width, h))
    drawRect(
        Brush.verticalGradient(
            listOf(surface.copy(alpha = 0.35f), Color.Transparent),
            startY = topY, endY = topY + h * 0.6f,
        ),
        topLeft = Offset(0f, topY), size = Size(size.width, h * 0.6f),
    )
}

/** مصحفٌ مفتوحٌ على حاملٍ خشبيٍّ (ريحال) — مرجع الصور */
fun DrawScope.drawOpenMushahif(centerX: Float, baseY: Float, width: Float, color: Color, pages: Color, gold: Color) {
    val h = width * 0.34f
    // الحامل: قائمان مائلان
    val legColor = color.copy(alpha = 0.9f)
    drawLine(legColor, Offset(centerX - width * 0.30f, baseY), Offset(centerX - width * 0.10f, baseY - h * 0.8f), width * 0.03f)
    drawLine(legColor, Offset(centerX + width * 0.30f, baseY), Offset(centerX + width * 0.10f, baseY - h * 0.8f), width * 0.03f)
    drawLine(legColor, Offset(centerX - width * 0.22f, baseY), Offset(centerX + width * 0.22f, baseY), width * 0.035f)
    // الكتاب المفتوح بصفحتين مائلتين
    val tilt = 0.10f
    val bookY = baseY - h * 0.86f
    val half = width * 0.42f
    val leftPage = Path().apply {
        moveTo(centerX - 4f, bookY)
        lineTo(centerX - half, bookY - h * tilt)
        lineTo(centerX - half, bookY + h * 0.55f)
        lineTo(centerX - 4f, bookY + h * 0.62f)
        close()
    }
    val rightPage = Path().apply {
        moveTo(centerX + 4f, bookY)
        lineTo(centerX + half, bookY - h * tilt)
        lineTo(centerX + half, bookY + h * 0.55f)
        lineTo(centerX + 4f, bookY + h * 0.62f)
        close()
    }
    drawPath(leftPage, pages)
    drawPath(rightPage, pages)
    drawPath(leftPage, gold.copy(alpha = 0.65f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
    drawPath(rightPage, gold.copy(alpha = 0.65f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
    // أسطر نصٍّ رمزيةٍ على الصفحتين
    for (i in 0 until 4) {
        val ly = bookY + h * (0.16f + i * 0.11f)
        drawLine(
            color.copy(alpha = 0.5f),
            Offset(centerX - half * 0.82f, ly - h * tilt * (0.3f - i * 0.07f)),
            Offset(centerX - half * 0.2f, ly - h * tilt * (0.3f - i * 0.07f)),
            width * 0.008f,
        )
        drawLine(
            color.copy(alpha = 0.5f),
            Offset(centerX + half * 0.2f, ly - h * tilt * (0.3f - i * 0.07f)),
            Offset(centerX + half * 0.82f, ly - h * tilt * (0.3f - i * 0.07f)),
            width * 0.008f,
        )
    }
}

/** مصحفٌ مغلقٌ متغطٍّ بذخيرةٍ ذهبيةٍ (مرجع الرقّ والمخمل) */
fun DrawScope.drawClosedMushaf(centerX: Float, baseY: Float, width: Float, cover: Color, gold: Color) {
    val h = width * 0.28f
    drawRoundRect(
        cover, topLeft = Offset(centerX - width / 2, baseY - h),
        size = Size(width, h),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(width * 0.03f),
    )
    drawRoundRect(
        gold.copy(alpha = 0.8f), topLeft = Offset(centerX - width / 2, baseY - h),
        size = Size(width, h),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(width * 0.03f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width * 0.015f),
    )
    // زخرفة مركزية: معينٌ ذهبيٌ ودوائر
    val cx = centerX
    val cy = baseY - h / 2
    drawDiamond(gold.copy(alpha = 0.85f), Offset(cx, cy), width * 0.10f)
    drawCircle(gold.copy(alpha = 0.9f), width * 0.035f, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width * 0.008f))
    drawCircle(gold.copy(alpha = 0.55f), width * 0.16f, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width * 0.006f))
}

/** ورقة ريشةٍ بيضاءٍ في محبرةٍ (مرجع الرقّ) */
fun DrawScope.drawQuill(x: Float, baseY: Float, height: Float, quill: Color, inkwell: Color) {
    // المحبرة
    val iw = height * 0.16f
    drawRoundRect(
        inkwell, topLeft = Offset(x - iw / 2, baseY - iw * 0.8f),
        size = Size(iw, iw * 0.8f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(iw * 0.2f),
    )
    // الريشة مائلة
    val tipX = x + height * 0.30f
    val tipY = baseY - height
    drawLine(quill.copy(alpha = 0.9f), Offset(x, baseY - iw * 0.6f), Offset(tipX, tipY), height * 0.016f)
    val feather = Path().apply {
        moveTo(tipX, tipY)
        quadraticTo(tipX - height * 0.16f, tipY + height * 0.10f, tipX - height * 0.24f, tipY + height * 0.26f)
        quadraticTo(tipX - height * 0.10f, tipY + height * 0.16f, tipX, tipY)
        close()
    }
    drawPath(feather, quill.copy(alpha = 0.85f))
}

/** سجادةٌ بأقواسٍ ذهبيةٍ (مرجع الزمردي) */
fun DrawScope.drawPrayerCarpet(centerX: Float, topY: Float, width: Float, height: Float, base: Color, gold: Color) {
    val p = Path().apply {
        moveTo(centerX - width / 2, topY)
        lineTo(centerX + width / 2, topY)
        lineTo(centerX + width * 0.44f, topY + height)
        lineTo(centerX - width * 0.44f, topY + height)
        close()
    }
    drawPath(p, base)
    // قوس المحراب الأوسط ذهبيٌ خافت
    drawArc(
        gold.copy(alpha = 0.4f), 180f, 180f, false,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width * 0.02f),
        topLeft = Offset(centerX - width * 0.22f, topY + height * 0.16f),
        size = Size(width * 0.44f, height * 0.4f),
    )
    // صفان من المعينات
    for (i in 0 until 5) {
        drawDiamond(
            gold.copy(alpha = 0.35f),
            Offset(centerX - width * 0.28f + width * 0.14f * i, topY + height * 0.72f),
            width * 0.022f,
        )
    }
}

/** نبتةٌ في قِدرٍ ذهبيٍّ منقوش (مرجع الزمردي) */
fun DrawScope.drawPottedPlant(centerX: Float, baseY: Float, height: Float, leaf: Color, pot: Color, gold: Color, swayRad: Float) {
    val pw = height * 0.34f
    val ph = height * 0.26f
    // القدر
    val potPath = Path().apply {
        moveTo(centerX - pw / 2, baseY - ph)
        lineTo(centerX + pw / 2, baseY - ph)
        lineTo(centerX + pw * 0.38f, baseY)
        lineTo(centerX - pw * 0.38f, baseY)
        close()
    }
    drawPath(potPath, pot)
    drawRect(
        gold.copy(alpha = 0.5f),
        topLeft = Offset(centerX - pw / 2, baseY - ph),
        size = Size(pw, ph * 0.18f),
    )
    // أوراق مروحية بتمايل
    for (i in 0 until 7) {
        val a = Math.PI * (0.12 + 0.76 * i / 6.0) + swayRad * 0.5
        val len = height * (0.55f + 0.10f * (i % 3))
        val ex = centerX - ph - (len * cos(a)).toFloat()
        val ey = (baseY - ph) - (len * sin(a)).toFloat() * -1f
        val leafPath = Path().apply {
            moveTo(centerX, baseY - ph)
            quadraticTo(
                centerX + (len * cos(a) * 0.4f).toFloat(),
                baseY - ph - (len * sin(a) * 0.55f).toFloat(),
                centerX + (len * cos(a)).toFloat(),
                baseY - ph - (len * sin(a) * 0.92f).toFloat(),
            )
            quadraticTo(
                centerX + (len * cos(a) * 0.3f).toFloat(),
                baseY - ph - (len * sin(a) * 0.4f).toFloat(),
                centerX, baseY - ph,
            )
            close()
        }
        drawPath(leafPath, leaf)
    }
}

/** تجميلي: تحويل مزاحةٍ مسماةٍ للقراءة */
fun DrawScope.shift(dx: Float, dy: Float, block: DrawScope.() -> Unit) = translate(dx, dy) { block() }
