package com.sawan4art.noor.ui.theme

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.ui.icons.NoorIcons
import com.sawan4art.noor.ui.nav.GooeyMath
import com.sawan4art.noor.ui.nav.addBridgePath
import com.sawan4art.noor.ui.nav.addLiquidBlob
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * مزلاج الشمس والقمر — طبقة فوق كل شيء (فوق طبقتي الثيم) في الرئيسية فقط:
 * كبسولة المسار + السائل الحي (ذيل ورأس وجسر بلا فصل) + أيقونتا الشمس والقمر
 * تتقاطفان بموضع اليد.
 *
 * درس alpha7 (ملاحظة المالك): الإيماءة كانت على الطبقة الكاملة فصارت حاجز لمس
 * يبتلع ضربات الشريط السفلي، والإمساك بالمسار الفارغ يولّد الانقسام الثقيل (لاج).
 * الإصلاح: الطبقة ترسم فقط بلا أي قبضة لمس، والإيماءة على **صندوق يركب الأيقونة
 * وحدها** — الفراغ يمر للطبقات تحتيه طبيعياً، والانقسام لا يشتغل إلا بسحب فعلي.
 *
 * شكل الفاصل — **الكلمة الأخيرة (توجيه المالك alpha23، 2026-11-01):
 * «تأثير الفاصل بين اللونين حالياً يظهر كخط مستقيم حاد بدلاً من دمج
 * ومزج اللونين معاً بسلاسة أثناء حركة السحب»**: بعد موت الفاصل الضوئي
 * (alpha22 — سبع محاولات توهج رفضها المالك واحداً تلو الآخر، ولا
 * عنصر ضوئي على الحدّ أبداً)، صار الحدّ نفسه **تدرّجاً لونياً ناعماً
 * مدموجاً** في NoorApp: قناع ألفا متدرّج (±15% من عرض الشاشة حول
 * الحدّ بمنحنى smoothstep) يتحرك مع السحب لحظة بلحظة — شفافية خالصة
 * بلا أي شعاع ولا هالة. طبقة المزلاج ترسم السائل والأيقونتين فقط.
 *
 * الاتجاه داخلياً LTR دائماً — الرسم كله بإحداثيات فيزيائية مطلقة محصّنة من RTL.
 */
@Composable
fun ThemeDialOverlay(
    dial: ThemeDialState,
    committedDark: Boolean,
    onCommitLight: (Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val currentCommittedDark by rememberUpdatedState(committedDark)
    val currentCommit by rememberUpdatedState(onCommitLight)

    // مقاييس بالبكسل — نفس لغة الشريط السفلي (قطرات أكبر قليلاً من شريط رفيع)
    val blobR = with(density) { 17.dp.toPx() }
    val iconPx = with(density) { 24.dp.toPx() }
    val strokePx = with(density) { 1.dp.toPx() }
    val anchorPad = blobR * 1.6f
    val touchHalf = with(density) { 32.dp.toPx() } // هدف لمس 64dp يركب الأيقونة

    SideEffect {
        dial.configure(
            dial.screenWidth, dial.screenHeight, blobR,
            anchorPad,
        )
    }

    // مزامنة المرسى مع الثيم المثبت (أول قياس + تغيّر الإعدادات + الدوران)
    LaunchedEffect(committedDark, dial.trackWidth) {
        dial.syncTo(committedDark, scope)
    }

    // انزلاق إحداثيات الجذر (دوران أو تغيّر إنسِت): الرأس يُلصق بمرساه كل إطار
    // — قياس المسار نفسه أصبح من النافذة لا من المحتوى المنزلق فلا انزلاق تبويب يعده
    LaunchedEffect(dial.trackLeft, dial.trackTop) {
        dial.followAnchors(currentCommittedDark)
    }

    // زمن حي لا يتوقف — السائل لا يسكن أبداً
    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withInfiniteAnimationFrameNanos { frameNanos = it }
        }
    }

    // ألوان الثيم المثبت — الكبسولة والحدود والسائل
    val scheme = MaterialTheme.colorScheme
    val capsuleFill = scheme.surface.copy(alpha = 0.45f)
    val capsuleBorder = scheme.outline.copy(alpha = 0.35f)
    val sunTop = Color(0xFFFFE2AE)
    val sunBottom = Color(0xFFF4A85C)
    val moonTop = Color(0xFFD7E3F4)
    val moonBottom = Color(0xFF8FA6C8)
    val sunTint = Color(0xFF452B10)
    val moonTint = Color(0xFF1A2433)

    val sunPainter = rememberVectorPainter(NoorIcons.Sun)
    val moonPainter = rememberVectorPainter(NoorIcons.Moon)

    // ===== عبارة «اسحب للتبديل» مع سهم جهة السحب (توجيه المالك alpha60:
    // «عايزك تكتب عباره اسحب للتبديل مع سهم يشير لجهه السحب في داخل
    // هيدر تبديل وضع الليلي») — تُرسم داخل الكبسولة تحت السائل فيعدي
    // فوقها عابراً، وتخفت أثناء السحب كي لا تتزاحم مع الأيقونة المتحركة.
    // السهم يشير جهة السحب اللازمة للتبديل: المظلم يميناً (نحو الفاتح)
    // والفاتح يساراً (نحو المظلم) — داخلياً LTR بإحداثيات فيزيائية.
    val textMeasurer = rememberTextMeasurer()
    // v1.91 (بلاغ المالك: «تعدل جمله اسحب للتبديل … الى اسحب او اضغط»)
    val swipeLabel = "اسحب او اضغط"
    val swipeToRight = committedDark // المظلم → اسحب يميناً للتبديل للفاتح
    val labelAlpha by animateFloatAsState(
        targetValue = if (dial.dragging) 0f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "dialSwipeLabelAlpha",
    )

    // اتجاه داخلي LTR: صندوق الإيماءة يُثبَّت TopStart الفيزيائي (أعلى اليسار)
    // مهما كان اتجاه التطبيق RTL — فالإزاحة الخام = إحداثيات مطلقة صحيحة
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                dial.configure(
                    it.width.toFloat(), it.height.toFloat(), blobR,
                    anchorPad,
                )
            }
            .drawBehind {
                if (dial.trackWidth <= 0f || dial.screenWidth <= 0f) return@drawBehind
                val t = frameNanos / 1_000_000_000f
                val y = dial.trackCenterY
                val headXv = dial.headX.value
                val headRv = dial.headR.value * dial.pulse.value
                val tailXv = dial.tailX.floatValue
                val tailRv = dial.tailR.value
                val energy = dial.energy()
                val p = ThemeDialMath.progress(headXv, dial.anchorLeft, dial.anchorRight)

                // ===== 1) كبسولة المسار (زخرفة لا إيماءة) =====
                // بعد موت الفاصل الضوئي (alpha22) لا يُرسم أي عنصر ضوئي على
                // حدّ الانقسام — الحدّ تدرّج مزج ناعم في طبقة المعاينة (alpha23).
                val topLeft = Offset(dial.trackLeft, dial.trackTop)
                val capsule = Size(dial.trackWidth, dial.trackHeight)
                drawRoundRect(
                    color = capsuleFill,
                    topLeft = topLeft,
                    size = capsule,
                    cornerRadius = CornerRadius(dial.trackHeight / 2f),
                )
                drawRoundRect(
                    color = capsuleBorder,
                    topLeft = topLeft,
                    size = capsule,
                    cornerRadius = CornerRadius(dial.trackHeight / 2f),
                    style = Stroke(strokePx),
                )

                // ===== ١٫٥) عبارة «اسحب للتبديل» + السهم جهة السحب =====
                if (labelAlpha > 0.01f && dial.trackWidth > 0f) {
                    val midX = (dial.anchorLeft + dial.anchorRight) / 2f
                    val labelColor = scheme.onSurface.copy(alpha = 0.58f * labelAlpha)
                    val arrowColor = scheme.onSurface.copy(alpha = 0.75f * labelAlpha)
                    val measured = textMeasurer.measure(
                        text = swipeLabel,
                        style = TextStyle(
                            fontSize = 11.sp,
                            color = labelColor,
                            textAlign = TextAlign.Center,
                        ),
                    )
                    // نبضة جانبية رقيقة للسهم — حيّة بلا إزعاج (نحو جهة السحب)
                    val nudge = sin(t * 2f * Math.PI.toFloat() / 1.6f) * blobR * 0.10f *
                        (if (swipeToRight) 1f else -1f)
                    val arrowLen = blobR * 0.62f
                    val gap = blobR * 0.34f
                    val arrowY = y
                    val arrowTipX = if (swipeToRight) {
                        midX + measured.size.width / 2f + gap + arrowLen + nudge
                    } else {
                        midX - measured.size.width / 2f - gap - arrowLen - nudge
                    }
                    val arrowTailX = arrowTipX - arrowLen * (if (swipeToRight) 1f else -1f)
                    // النص بين المرسين — تحت السائل فيعدي فوقه أثناء السحب
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            midX - measured.size.width / 2f,
                            y - measured.size.height / 2f,
                        ),
                        alpha = labelAlpha,
                    )
                    // السهم: خطٌّ ورأس مثلث صغير يشير جهة السحب
                    drawLine(
                        color = arrowColor,
                        start = Offset(arrowTailX, arrowY),
                        end = Offset(arrowTipX, arrowY),
                        strokeWidth = strokePx * 1.7f,
                        cap = StrokeCap.Round,
                    )
                    val headA = blobR * 0.20f
                    drawLine(
                        color = arrowColor,
                        start = Offset(arrowTipX - headA * (if (swipeToRight) 1f else -1f), arrowY - headA * 0.7f),
                        end = Offset(arrowTipX, arrowY),
                        strokeWidth = strokePx * 1.7f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = arrowColor,
                        start = Offset(arrowTipX - headA * (if (swipeToRight) 1f else -1f), arrowY + headA * 0.7f),
                        end = Offset(arrowTipX, arrowY),
                        strokeWidth = strokePx * 1.7f,
                        cap = StrokeCap.Round,
                    )
                }

                // ===== 2) السائل الحي: ذيل ينقص + رأس + جسر بلا فصل =====
                val blobTop = lerp(moonTop, sunTop, p)
                val blobBottom = lerp(moonBottom, sunBottom, p)
                val blobBrush = Brush.verticalGradient(
                    listOf(blobTop, blobBottom),
                    startY = y - blobR * 1.4f,
                    endY = y + blobR * 1.4f,
                )
                val liquid = Path()
                if (tailRv > GooeyMath.MIN_RADIUS) {
                    addLiquidBlob(
                        liquid,
                        tailXv,
                        y + blobR * GooeyMath.centerDrift(t, 1.7f),
                        tailRv, t, energy, phase = 1.3f,
                    )
                }
                if (headRv > GooeyMath.MIN_RADIUS) {
                    // الرأس يتبع اليد حرفياً أثناء السحب — بلا انزياح رأسي
                    addLiquidBlob(
                        liquid,
                        headXv,
                        if (dial.dragging) y else y + blobR * GooeyMath.centerDrift(t, 0f),
                        headRv, t, energy, phase = 0f,
                    )
                }
                if (tailRv > GooeyMath.MIN_RADIUS && headRv > GooeyMath.MIN_RADIUS) {
                    val bridge = GooeyMath.bridge(
                        tailXv, y, tailRv,
                        headXv, y, headRv,
                        GooeyMath.waistFor(tailRv, blobR),
                    )
                    if (bridge != null) {
                        val sway = blobR * 0.05f * GooeyMath.bridgeSway(t)
                        bridge.qA1y += sway
                        bridge.qA2y += sway * 0.55f
                        bridge.qB1y -= sway * 0.85f
                        bridge.qB2y -= sway * 0.5f
                        addBridgePath(liquid, bridge)
                    }
                }
                if (!liquid.isEmpty) drawPath(liquid, blobBrush)

                // ===== 3) الشمس والقمر فوق السائل — تتقاطفان بموضع اليد =====
                // رسم مباشر داخل اللوحة: محصّن من انعكاس RTL ومتزامن مع السائل بالإطار
                if (headRv > GooeyMath.MIN_RADIUS) {
                    translate(headXv - iconPx / 2f, y - iconPx / 2f) {
                        with(sunPainter) {
                            draw(
                                Size(iconPx, iconPx),
                                alpha = ThemeDialMath.sunAlpha(p),
                                colorFilter = ColorFilter.tint(sunTint),
                            )
                        }
                        with(moonPainter) {
                            draw(
                                Size(iconPx, iconPx),
                                alpha = ThemeDialMath.moonAlpha(p),
                                colorFilter = ColorFilter.tint(moonTint),
                            )
                        }
                    }
                }
            },
    ) {
        // ===== صندوق الإيماءة — ثابت فوق مسار المزلاج كاملاً، والقبض من الأيقونة وحدها =====
        // الطبقة الأم بلا pointerInput فليست حاجز لمس، وهذا الصندوق محصور في فجوة
        // المسار (لا شيء تفاعلي تحتها): اللمس قرب الأيقونة يقبل، وفراغ المسار
        // يُرفض فوراً بلا انقسام ولا لاج (إصلاح ملاحظة المالك)، والشريط السفلي
        // وخارجه يعملان طبيعياً. الصندوق ثابت فالإحداثيات المحلية = إزاحة ثابتة
        // عن الجذر (trackLeft/trackTop) — بلا أي حلقة تغذية راجعة مع حركة الأيقونة.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset {
                    IntOffset(dial.trackLeft.roundToInt(), dial.trackTop.roundToInt())
                }
                .size(
                    with(density) { dial.trackWidth.toDp() },
                    with(density) { dial.trackHeight.toDp() },
                )
                .semantics {
                    contentDescription =
                        "مزلاج المظهر — اسحب الأيقونة يميناً للوضع الفاتح ويساراً للوضع المظلم، أو انقرها للتبديل"
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (dial.busy || dial.dragging) {
                            return@awaitEachGesture // الأيقونة مشغولة برحلة — لا قبضة الآن
                        }
                        // القبض من الأيقونة وحدها — الإحداثيات المحلية + أصل المسار الثابت = جذرية
                        val touchX = down.position.x + dial.trackLeft
                        val touchY = down.position.y + dial.trackTop
                        if (!dial.isInsideIcon(touchX, touchY, touchHalf)) {
                            return@awaitEachGesture // فراغ المسار لا يغيّر المظهر ولا يعطل الأيقونة
                        }
                        down.consume()
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        // داخل awaitEachGesture تُمنع التعليقات العامة — تعديلات الحالة
                        // عبر مسرح النطاق الرئيسي فتتسلسل بترتيب الأحداث نفسه
                        var began = false
                        var totalDx = 0f
                        var totalDy = 0f
                        var crossedLeft = dial.progressOfHead() < 0.5f
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (began) {
                                    // الرفع بعد سحب: الضفة التي عبرها الإصبع تحسم
                                    scope.launch { dial.endDrag(currentCommit, scope) }
                                } else {
                                    // نقرة على الأيقونة: تبديل فوري برحلة كاملة
                                    scope.launch { dial.toggle(currentCommittedDark, currentCommit, scope) }
                                }
                                break
                            }
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y
                            if (!began && !ThemeDialMath.isTap(totalDx, totalDy)) {
                                // أول تجاوز لحساسية اللمس يولد الانقسام — النقرة الصامتة لا تكلف شيئاً
                                began = true
                                scope.launch { dial.beginDrag(change.position.x + dial.trackLeft, currentCommittedDark) }
                            }
                            if (began) {
                                scope.launch { dial.dragTo(change.position.x + dial.trackLeft) }
                                // همسة عند عبور المنتصف — الحاسمة
                                val nowLeft = dial.progressOfHead() < 0.5f
                                if (nowLeft != crossedLeft) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    crossedLeft = nowLeft
                                }
                                change.consume()
                            }
                        }
                    }
                },
        )

        // ===== مسار القياس المثبّت على النافذة (درس alpha18) =====
        // علاج بلاغ المالك «أيقونة المظهر تتأثر بحركة التنقل السفلية وتعلق
        // في النص وترجع تاني»: القياس القديم كان من عنصر داخل محتوى الرئيسية
        // **المنزلق** أثناء انتقال التبويب فمسّم المرسى بإحداثيات متحركة ورحب
        // الأيقونة مع الانزلاق. القياس الآن من هذا المسار اليتيم فوق كل شيء —
        // ليس تحت أي انتقال لا يتحرك أبداً، وتخطيطه مطابق لتخطيط فجوة المسار
        // في الرئيسية (DialTrackLayout — ثوابت مشتركة مصدر واحد للحقيقة)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = DialTrackLayout.HorizontalPad),
        ) {
            Spacer(Modifier.height(DialTrackLayout.TopSpacer))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = DialTrackLayout.SelfTopPad)
                    .height(DialTrackLayout.Height)
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        dial.placeTrack(
                            pos.x, pos.y,
                            coords.size.width.toFloat(), coords.size.height.toFloat(),
                        )
                    },
            )
        }
    }
    }
}

/** تخطيط فجوة مسار المزلاج — مصدر واحد لثوابت الرئيسية ومسار القياس المثبّت */
object DialTrackLayout {
    val HorizontalPad = 20.dp
    val TopSpacer = 8.dp
    val SelfTopPad = 4.dp
    val Height = 46.dp
}
