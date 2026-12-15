package com.sawan4art.noor.ui.home

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.composed
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import com.sawan4art.noor.domain.prayer.PrayerMath
import com.sawan4art.noor.domain.prayer.PrayerTimes
import com.sawan4art.noor.ui.theme.DialTrackLayout
import com.sawan4art.noor.ui.theme.LocalNoorColors
import com.sawan4art.noor.ui.icons.NoorIcons
import com.sawan4art.noor.ui.nav.GooeyMath
import com.sawan4art.noor.ui.nav.addLiquidBlob
import com.sawan4art.noor.util.Hijri
import com.sawan4art.noor.util.TimeFormat
import java.time.DayOfWeek
import java.time.Duration
import kotlin.math.cos
import kotlin.math.sin
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * الشاشة الرئيسية — **بلا تمرير** (بطلب المالك 2026-10-30):
 * تعديلات alpha12 (بطلب المالك حرفياً):
 * - «الحاجة الوحيدة اللي هتبقى فوق هي هيدر تغيير المظهر» — بطاقة المدينة
 *   المستقلة أُزيلت من الأعلى، ومسار المزلاج صار وحده أول عنصر في الشاشة.
 * - المدينة ودبوسها وزر التحديد انتقلوا **داخل الهيدر المربع (بطاقة الهيرو)
 *   تحت التواريخ** مباشرة.
 * - «مواقيت اليوم» أُزيلت ومكانها **هيدر التذكيرات الجديد** (التذكير المتغير
 *   بأيقونة التطبيق) فوق شبكة المواقيت.
 *
 * المزلاج نفسه يُرسم فوق كل الشاشة من جذر التطبيق (ThemeDialOverlay)
 * **في الرئيسية فقط** (بطلب المالك alpha9) — هنا مساره الفارغ كي يستقر السائل.
 */
@Composable
fun HomeScreen(
    state: HomeViewModel.HomeUiState,
    locating: Boolean,
    onDetectLocation: () -> Unit,
    /** الثيم المثبّت المُعاشُ حالياً — قلبه يحرّك دوران جمل التذكير */
    isDark: Boolean,
    /** خطبة الجمعة المحفوظة — العنوان والنص والصور (alpha54) */
    khutbahTitle: String,
    khutbahText: String,
    khutbahImages: List<String>,
    /** زر خطبة الجمعة في الرئيسية مفعّل؟ — قسم «خطبة الجمعة» (alpha56) */
    khutbahEnabled: Boolean,
) {
    val zone = remember { ZoneId.systemDefault() }
    val now: ZonedDateTime = remember(state.nowMillis) {
        Instant.ofEpochMilli(state.nowMillis).atZone(zone)
    }
    val today = now.toLocalDate()
    val settings = state.settings
    val times: PrayerTimes = remember(
        settings.method, settings.isHanafi, settings.latitude, settings.longitude, today, zone,
    ) {
        PrayerMath.compute(today, settings.latitude, settings.longitude, zone, settings.method, settings.isHanafi)
    }
    val yesterday: PrayerTimes = remember(
        settings.method, settings.isHanafi, settings.latitude, settings.longitude, today, zone,
    ) {
        PrayerMath.compute(
            today.minusDays(1), settings.latitude, settings.longitude,
            zone, settings.method, settings.isHanafi,
        )
    }
    val next = remember(times, now, yesterday) { PrayerMath.nextPrayer(times, now, yesterday) }

    // زر خطبة الجمعة — لا يظهر إلا يوم الجمعة ومع تفعيله من الإعدادات
    // (توجيه المالك alpha54 + قسم «خطبة الجمعة» alpha56)
    var khutbahOpen by remember { mutableStateOf(false) }
    // v1.92 — بلاغ المالك: «عايز ايقونات عرض اوقات الصلاه تكون تفاعليه
    // عند الضغط عليها تعرض السنن الرواتب … و تصدر صوت فقاعه ماء عند
    // الضغط عليها» — صلاةُ المنبثق
    var rawatibFor by remember { mutableStateOf<PrayerTimeKey?>(null) }
    // v1.93 — بلاغ المالك: «خلي ايقونتي التاريخ في الرئيسيه عند الضغط
    // عليهما تعرض التقويم … هجري … ميلادي» بالأعياد والعطل الرسمية
    var calHijri by remember { mutableStateOf(false) }
    var calGreg by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val isFriday = today.dayOfWeek == DayOfWeek.FRIDAY
    val khutbahVisible = isFriday && khutbahEnabled

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 12.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        // مسار مزلاج الشمس/القمر — **الوحيد أعلى الشاشة** (بطلب المالك alpha12)
        // والسائل نفسه يُرسم فوق الكل من الجذر. درس alpha18: هذه **فجوة تخطيط
        // فقط** بلا أي قياس — القياس من مسار ثابت على النافذة في ThemeDialOverlay
        // (DialTrackLayout) كي لا يركب المزلاج انزلاق التبويب فيعلق في النص
        Spacer(
            Modifier
                .padding(top = DialTrackLayout.SelfTopPad)
                .fillMaxWidth()
                .height(DialTrackLayout.Height),
        )
        // v1.92 — بلاغ المالك: «عايز فارق بين هيدر ايقونه تبديل الوضع
        // و بين الهيدر المربع في الرئيسيه بحيث يكونا غير ملتصقين و لو
        // فارق بسيط ٣ بكسل مثلا» — الفجوة صارت ٣dp مرئية؛ ثلاث بكسل
        // الفعلية كانت أقل من نصف بكسلٍ عرضياً على شاشاته فظنّ أنها
        // ملتصقة، والمرئية تحقّق قصدَه: غير ملتصقين
        Spacer(Modifier.height(3.dp))
        // v1.88 بلاغ المالك: «كبر حجم هيدر المربع في الرئيسيه ليكون
        // مستطيل اكثر منه مربع ليكبر حجم النقطه السائله بتاعت الوقت
        // المتبقي عايزك تكبرها اكثر» — الهيدر يكسر حشوة العمود فيصل
        // لعرض الشاشة كاملاً فتصير النقطة السائلة أكبر بقدر الفرق
        HeroCard(
    next = next,
            now = now,
            city = settings.city,
            locating = locating,
            /** v1.102 — رسالة تحديد الموقع تُعرض تحت صف الموقع */
            locationMessage = state.locationMessage,
            onDetectLocation = onDetectLocation,
            isFriday = khutbahVisible,
            onKhutbahClick = { khutbahOpen = true },
            onHijriDateClick = { calHijri = true },
            onGregDateClick = { calGreg = true },
            modifier = Modifier
                .weight(1f)
                .breakoutHorizontal(12.dp - with(LocalDensity.current) { (2f / density).dp }),
        )
        Spacer(Modifier.height(3.dp))
        // هيدر التذكيرات — مكان «مواقيت اليوم» المحذوفة (بطلب المالك alpha12)
        // alpha24: يتبدل مع كل قلبٍ للثيم كذلك
        ReminderBadge(isDark = isDark)
        // v1.99 — الفجوات ٨←٦dp: كل توفيرٍ رأسيٍّ يذهب للهيدر المربع
        Spacer(Modifier.height(6.dp))
        PrayerTimesGrid(
            times = times, activeKey = next.key, today = today,
            onInfo = { key ->
                // فقاعة الماء لحظة الضغط (v1.92) ثم المنبثق الصغير
                com.sawan4art.noor.util.BubbleSfx.play(context)
                rawatibFor = key
            },
            // v1.102 — زر خطبة الجمعة داخل بطاقة الجمعة نفسها
            onKhutbah = if (khutbahVisible) {
                { khutbahOpen = true }
            } else {
                null
            },
        )
        Spacer(Modifier.height(6.dp))
        // سطر الصدقة الجارية — **جملة ثابتة غير متغيرة** بأمر المالك
        // alpha30: «التذكيرات التي في الاسفل نستبدلها بجمله ثابته غير
        // متغيره الجمله التاليه هي هذا العمل صدقة جارية لي و لأبي و أمي
        // نسألكم صالح الدعاء» — بلا دوران ولا تبديل مع قلب الثيم،
        // تظهر هذه الجملة وحدها دائماً
        // v2.3.0 — توجيه المالك: «صغّر حجم الخط لأقصى حجم قابل للقراءة
        // بحيث يظهر في سطر واحد فقط مع تقليل المساحة الرأسية» — تقليصٌ
        // تلقائيٌّ يبدأ من ١١sp وينحدر نصفَ نقطةٍ حتى يتّسع السطر كله
        // بلا لفّ ولا كسر، بارتفاع سطرٍ محكمٍ فتوفّر المساحةَ الرأسية
        // للهيدر المربع الذي يربحها بـweight(1f) فيمتدّ رأسيًّا
        var sadaqahSp by remember { mutableFloatStateOf(11f) }
        Text(
            text = SADAQAH_LINE,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = sadaqahSp.sp,
                lineHeight = (sadaqahSp + 4f).sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            onTextLayout = { result ->
                // أكبرُ خطٍّ يتّسع في سطرٍ واحد — ينزل نصف نقطةٍ حتى يقيسر
                if (result.hasVisualOverflow && sadaqahSp > 8f) sadaqahSp -= 0.5f
            },
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0.75f),
        )
        Spacer(Modifier.height(104.dp)) // مساحة شريط التنقل الزجاجي العائم (alpha45: مرفوعٌ وأكبر)
    }

    // **v1.94 — بلاغ المالك: «الشاشه المنبثقه متفتحش صفحه لا انا
    // عايزها منبثقه داخل الرئيسيه نفسها»** — المنبثق والتقويمان كانا
    // أبناء العمود فيسرقان باقي العمود وتبدوان صفحةً تدفع المواقيت؛
    // الآن يُرسمان فوق كل شيءٍ من جذر الرئيسية (كالخطبة تماماً)
    // والمنبثق الصغير يلتصق ببطاقة الصلاة التي وُلدت منها
    if (rawatibFor != null) {
        RawatibPopup(
            key = rawatibFor!!,
            onDismiss = { rawatibFor = null },
        )
    }
    // التقويمان — الهجري والميلادي بالأعياد والعطل الرسمية
    if (calHijri) CalendarOverlay(hijri = true, onDismiss = { calHijri = false })
    if (calGreg) CalendarOverlay(hijri = false, onDismiss = { calGreg = false })

    // لوحة خطبة الجمعة — تنبثق فوق الرئيسية من زر يوم الجمعة
    if (khutbahOpen) {
        // alpha57 — زر الرئيسية للعرض فقط (بلاغ المالك: «زر الخطبه
        // الموجود في الرئيسيه ده لعرض الخطبه فقط المراد عرضها»):
        // الخطبة تُحرَّر من قسم «خطبة الجمعة» في الإعدادات وتُقرأ هنا
        KhutbahDisplaySheet(
            savedTitle = khutbahTitle,
            savedText = khutbahText,
            savedImages = khutbahImages,
            onDismiss = { khutbahOpen = false },
        )
    }
    } // Box
}

// جمل التذكير الدوّارة (تجمع السطر السفلي وشريط الهيدر) في ملفٍ نقيّ
// يُختبر آلياً — ReminderRotation.kt (توجيه المالك alpha24)

/**
 * شريط التذكير المتغير — أيقونة التطبيق (الهلال الهندسي بلغة الهوية)
 * وبجانبه تذكير يتبدل مع كل فتح للتطبيق بدل اسم التطبيق (بطلب المالك alpha11)،
 * وأصبح من alpha12 **هيدر التذكيرات** فوق شبكة المواقيت مكان «مواقيت اليوم».
 *
 * **السائل الحي (alpha21 — طلب المالك: «عايز ايقونة الهلال بتاعت التذكيرات
 * تكون داخل سائل متحرك»)**: الصندوق المربع الساكن أُزيل، والهلال الآن يعوم
 * داخل قطرة سائلة حية بلغة مزلاج المظهر نفسها (GooeyMath.addLiquidBlob):
 * سطحها متموج دائماً (موجات الثبات الثلاث)، وتتنفس ببطء، ومركزها ينسيب
 * رأسياً — **والهلال يتبع الانسياب نفسه فيعوم داخل السائل لا فوقه**،
 * وقطرة صغيرة تدور ببطء حوله فتغمر في السطح وتبرز منه كماء حي.
 */
@Composable
private fun ReminderBadge(modifier: Modifier = Modifier, isDark: Boolean) {
    val scheme = MaterialTheme.colorScheme
    // عادة alpha11 محفوظة: بداية عشوائية مع كل فتحٍ للتطبيق،
    // ثم **دوران حتمي مع كل قلبٍ للثيم** (توجيه المالك alpha24)
    val reminderIndex = remember { mutableIntStateOf(HomeReminders.indices.random()) }
    var badgeSeenDark by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isDark) {
        val seen = badgeSeenDark
        if (seen == null) {
            badgeSeenDark = isDark
        } else if (seen != isDark) {
            badgeSeenDark = isDark
            reminderIndex.intValue =
                ReminderRotation.nextIndex(reminderIndex.intValue, HomeReminders.size)
        }
    }
    val reminder = HomeReminders[reminderIndex.intValue]
    val density = LocalDensity.current
    // alpha43 (بلاغ المالك: «الخط و ايقونه السائل الخاصه بالوقت المتبقي
    // صغيره هي كمان») — قطرة التذكير والهلال داخله كبُرا: ١٩←٢٣ و٢٠←٢٦
    val blobR = with(density) { 23.dp.toPx() }
    val iconPx = with(density) { 26.dp.toPx() }
    val moonPainter = rememberVectorPainter(NoorIcons.Moon)

    // زمن حي لا يتوقف — السائل لا يسكن (نفس لغة مزلاج المظهر)
    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withInfiniteAnimationFrameNanos { frameNanos = it }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(with(density) { (blobR * 2.4f).toDp() })
                .drawBehind {
                    val t = frameNanos / 1_000_000_000f
                    val cx = size.width / 2f
                    // الانسياب الرأسي نفسه الذي يعوم به سائل المزلاج —
                    // الهلال يتبعه فلا يثبت فوق السائل بل يعوم داخله
                    val cy = size.height / 2f + blobR * GooeyMath.centerDrift(t, 0.7f)
                    // تنفس بطيء للقطرة كاملة
                    val breathe = 1f + 0.045f * sin(t * 0.9f)
                    val liquid = Path()
                    addLiquidBlob(
                        liquid, cx, cy,
                        blobR * breathe, t, energy = 0f, phase = 0.7f,
                    )
                    // قطرة صغيرة تدور ببطء حول السائل — تغمر في السطح
                    // وتبرز منه (المسار المفلطح يُغرقها أعلى وأسفل)
                    val orbAngle = t * 0.55f
                    val orbDist = blobR * (1.18f + 0.06f * sin(t * 0.8f + 1.1f))
                    val orbX = cx + orbDist * cos(orbAngle)
                    val orbY = cy + orbDist * sin(orbAngle) * 0.72f
                    addLiquidBlob(
                        liquid, orbX, orbY,
                        blobR * 0.16f, t, energy = 0f, phase = 2.1f,
                    )
                    drawPath(
                        liquid,
                        Brush.verticalGradient(
                            listOf(scheme.primaryContainer, scheme.secondaryContainer),
                            startY = cy - blobR * 1.35f,
                            endY = cy + blobR * 1.35f,
                        ),
                    )
                    // الهلال يعوم داخل السائل — بمركز منساب مطابق للقطرة
                    translate(cx - iconPx / 2f, cy - iconPx / 2f) {
                        with(moonPainter) {
                            draw(
                                Size(iconPx, iconPx),
                                colorFilter = ColorFilter.tint(scheme.primary),
                            )
                        }
                    }
                },
        )
        Spacer(Modifier.size(10.dp))
        Text(
            text = reminder,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HeroCard(
    next: com.sawan4art.noor.domain.prayer.NextPrayer,
    now: ZonedDateTime,
    city: String,
    locating: Boolean,
    /** v1.102 — رسالة تحديد الموقع الأخيرة (نجاحٌ صامت = null) */
    locationMessage: String? = null,
    onDetectLocation: () -> Unit,
    /** يوم الجمعة ومع تفعيل الإعدادات — يظهر زر خطبة الجمعة (alpha54/56) */
    isFriday: Boolean,
    /** فتح صفحة خطبة الجمعة كاملة الشاشة */
    onKhutbahClick: () -> Unit,
    onHijriDateClick: () -> Unit,
    onGregDateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val noorColors = LocalNoorColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(32.dp))
            .background(noorColors.heroGradient)
            // v1.93 — بلاغ المالك: «شيل الظل و شيل الحواف من الهيدر
            // المربع في الرئيسيه» — الظل والحدّ اُزيلَا تماماً وفضّل
            // التدرّج الخالص بلا أي إطار
            // alpha45: الحشوة الرأسية ٢٢←١٢dp — كل توفيرٍ داخل البطاقة
            // يذهب للنقطة السائلة التي تظهر أكبر (بلاغ المالك: «كبر النقطه
            // السائله التي تعرض الوقت المتبقي مره و نص كمان»)
            // v1.99 — بلاغ المالك: «تكبر الهيدر المربع … تكبر النقطه
            // السائله بتاعت الوقت المتبقي الى اقصى حد ممكن» — الحشوة
            // ٦←٤ رأسياً و٦←٢ أفقياً: العرض هو القيد الحاكم للنقطة
            // فيربح كل شعرةٍ منها، وحلقةُ الرسم نفسها منزاحةٌ ٣dp عن حافة
            // الكانفس فتبقى النقطة بتنفّسٍ مريحٍ عن الحواف
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            // alpha45: اسم الصلاة ووقتها في سطرٍ واحد أنيق — مكان «الصلاة
            // القادمة» وسطر الوقت المستقل صار مساحةً كاملة للنقطة السائلة
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = next.arabicName,
                    style = MaterialTheme.typography.displaySmall,
                    color = noorColors.heroContent,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = TimeFormat.prayerTime(next.target),
                    style = MaterialTheme.typography.titleMedium,
                    color = noorColors.heroMuted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                // v1.98 — بلاغ المالك: «الشكل يكون واحد مهما اختلف حجم
                // شاشه الهاتف … انا معايا جهاز تاني بجرب عليه و نفس
                // المشكله ظهرت» — القياس الفيزيائي بالإنش الحقيقي (xdpi)
                // الذي جاء بـv1.79 كان يجعل نسبة النقطة من الشاشة تختلف
                // من جهازٍ لآخر: جهازٌ أكثفُ يطلب جانباً أكبر فيصطدم
                // بارتفاع الهيدر فينكمش الهيدر المربع والنقطة السائلة
                // معه — على المسرح الموحّد (360dp على كل الأجهزة) النقطة
                // تملأ الهيدر المربع نفسه في كل مكان: جانبُها أصغر بُعدَي
                // الصندوق المتاح — القص الرأسي من v1.97 باقٍ (الكانفس
                // يرسم الدائرة بـminDimension فالخط والدائرة من المساحة
                // نفسها على كل جهاز) — وسقف v1.88 (٥٢٠dp) وأرضية ١٢٠dp
                // للشاشات الاستثنائية
                val side = minOf(
                    maxWidth,
                    maxHeight,
                    // v1.103 — سقف النقطة ٥٦٠←٦٤٠dp: بلاغ المالك «كبر النقطه
                    // السائله في الرئيسيه الخاصه بالوقت المتبقي اكثر» —
                    // الشاشات الأطول تكبرها لحدٍّ أقصى أرحب
                    640.dp,
                ).coerceAtLeast(120.dp)
                // نسبة التقدم اللحظية — الماضي من الفترة ÷ كاملها بقيمة
                // متصلة (لا أعداد صحيحة) كي يتحرك السائل مع كل ثانية:
                // «اجعله يتقدم مع تقدم انتهاء الوقت» — يكتمل عند الأذان
                val windowSec = Duration.between(next.previous, next.target).seconds.coerceAtLeast(1)
                val progressFraction =
                    (windowSec - next.remainingSeconds).coerceIn(0, windowSec).toFloat() / windowSec
                LiquidCountdown(
                    progressFraction = progressFraction,
                    remainingText = TimeFormat.remainingArabic(next.remainingSeconds),
                    sideDp = side,
                    modifier = Modifier.size(side),
                )
                // v1.101 — بلاغ المالك: «كبر حجم النقطه السائله الخاصه
                // بالوقت المتبقي و كبر نص الوقت المتبقي» — سقفُها ٥٢٠←٥٦٠dp
                // فالشاشات الأطول تربح مباشرةً، ومع أنحاف الشريطِ تحت
                // النقطة تربح النقطةُ والنصُّ معاً
                // v1.102 — زر خطبة الجمعة **انتقل إلى بطاقة الجمعة نفسها**
                // (بلاغ المالك: «زر عرض خطبه الجمعه اجعله يظهر في ايقونه
                // وقت صلاه الجمعه») — الطبقة العائمة التي كانت هنا أُزيلت
                // فالنقطة السائلة تتنفس بمساحةٍ أكبر والزر في مكانه الطبيعي
            }
            // v1.99 — الفجوة ٤←٢dp: كل توفيرٍ رأسيٍّ يذهب لصندوق النقطة
            Spacer(Modifier.height(2.dp))
            // بطاقتا التاريخ — متساويتان تماماً في العرض والارتفاع
            // (بلاغ المالك alpha45: «ظبط ايقونات التواريخ لتكون بنفس
            // المقاس لكل منها»): كل بطاقة نصف عرض الهيدر بالنص مُوسَّط
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                HeroChip(
                    text = Hijri.of(now.toLocalDate()).formatted,
                    onClick = onHijriDateClick,
                    modifier = Modifier.weight(1f),
                )
                HeroChip(
                    text = Hijri.gregorianArabic(now.toLocalDate()),
                    onClick = onGregDateClick,
                    modifier = Modifier.weight(1f),
                )
            }
            // صف الموقع — انتقل من البطاقة المستقلة إلى **داخل الهيدر المربع
            // تحت التواريخ مباشرة** (بطلب المالك alpha12)
            // v1.99 — الفجوة ٦←٤dp لصالح صندوق النقطة السائلة
            Spacer(Modifier.height(4.dp))
            HeroLocationRow(
                city = city,
                locating = locating,
                onDetectLocation = onDetectLocation,
            )
            // v1.102 — رسالة تحديد الموقع: سببٌ واضحٌ بالعربية بدل
            // «القاهرة» الصامتة التي ظنّ بها المستخدم أن التحديد عمل
            if (locationMessage != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = locationMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                )
            }
        }
    }
}

/**
 * صف الموقع داخل بطاقة الهيرو تحت التواريخ — زر التحديد التلقائي بألوان
 * بطاقة الهيرو نفسها. alpha18: دبوس الخرائط الذي كان يمين اسم الموقع أُزيل
 * (توجيه المالك: «على يمين اسم الموقع في ايقونة الخرائط شيلها») — يكفي زر
 * التحديد جهة اليسار.
 */
/**
 * **كسر الحشوة الأفقية للعمود** (v1.88) — يقيس العنصر بعرض الوعاء
 * الأصلي كاملاً (بلا حشوة العمود) ويضعه منزاحاً بقدر الحشوة فيلمس
 * حواف الشاشة: طريقة Compose الصحيحة للانفجار الحوافي (edge-to-edge)
 * بلا قيمٍ سالبةٍ ولا حشوات مقلوبة.
 */
private fun Modifier.breakoutHorizontal(pad: androidx.compose.ui.unit.Dp): Modifier =
    composed {
        val px = with(LocalDensity.current) { pad.roundToPx() }
        layout { measurable, constraints ->
            val widened = constraints.copy(
                minWidth = (constraints.maxWidth + 2 * px)
                    .coerceAtLeast(constraints.minWidth),
                maxWidth = constraints.maxWidth + 2 * px,
            )
            val placeable = measurable.measure(widened)
            // v1.89 — إصلاح التوسيط (بلاغ المالك: «الهيدر الرئيسيه غير
            // مظبوط في المنتصف»): كان يُبلَّغ عن العرض الموسَّع نفسه
            // فوضعه العمود عند بدايته وزاحت البطاقة كاملةً جهة النهاية.
            // الآن يُبلَّغ عن عرض الوعاء الأصلي فيتوسط الزائد ±px
            // على الجانبين فيلمس الحواف متماثلاً.
            layout(constraints.maxWidth, placeable.height) {
                placeable.placeRelative(-px, 0)
            }
        }
    }

@Composable
private fun HeroLocationRow(
    city: String,
    locating: Boolean,
    onDetectLocation: () -> Unit,
) {
    val noorColors = LocalNoorColors.current
    val gold = MaterialTheme.colorScheme.secondary
    // v1.100 — بلاغ المالك: «ضم ايقونه الموقع الى النص اكثر لانها حاليا
    // على حافه الهيدر المربع» — كان الزر مُثبَّتاً على الحافة البعيدة
    // (CenterEnd) والاسم وحده مُوسَّطاً، فيفصل بينهما مدى كاملُ البطاقة؛
    // الآن الصفُّ كله (الاسم + الزر) **مُوسَّطٌ معاً**: يتبعان نصبَ
    // الاسم أينما كان طولُه فتلتصق الأيقونة بالنص والصف في منتصف
    // الهيدر تماماً
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = city,
            style = MaterialTheme.typography.labelLarge,
            color = noorColors.heroContent,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (locating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = noorColors.heroContent,
                )
            }
            Surface(
                onClick = onDetectLocation,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = "تحديد الموقع تلقائياً",
                        tint = gold,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroChip(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // v1.93 — الضغطة تفتح تقويم الشهر (هجري أو ميلادي بحسب الشريحة)
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.10f),
        contentColor = Color.White,
        shape = RoundedCornerShape(50),
        // v1.96 — بلاغ المالك: «مشكله في شكل اطار التاريخ الهجري حيث انه
        // انحف من اطار التاريخ الميلادي انا عايز الاثنين منسقين و بنفس
        // الحجم» — الشريحتان من الدالة نفسها بإطارٍ صريحٍ واحدٍ فلا
        // يختلف شكلهما أبداً
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color.White.copy(alpha = 0.30f),
        ),
        // v1.100 — بلاغ المالك: «خلي النص داخل اطاري التواريخ في منتصف
        // الاطار لان النص مقطوع قليلا من اسفل» — الجذر: ارتفاع السطر
        // المقصور (labelMedium 18sp) أدنى من الهبوط الفعلي لحروف خط
        // القاهرة فتنقطع ذيول الحروف عند الحشوة الرأسية القسرية؛ الآن
        // الخطُّ السطرُ أوسع (22sp) مع **توسيطٍ رأسيٍّ حقيقي** في صندوقٍ
        // ثابتٍ بدون أي حشوةٍ رأسيةٍ تجبر القص — والنص كله ظاهرٌ من
        // قمّته إلى ذيله في منتصف الإطار بالضبط، والشريحتان بأبعادٍ
        // متطابقةٍ بالبكسل على كل جهاز وبأي نص
        modifier = modifier.height(34.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    lineHeight = 22.sp,
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * **مؤقت الصلاة السائل الحي** — طلب المالك alpha31:
 * **alpha44 (بلاغ المالك): «شيل الشريط الملفوف حول النقطه السائله التي
 * تعرض الوقت المتبقي و كبر النقطه خمس اضعاف … بدل الشريط الملتف حول
 * نقطه المتبقي هنخليه شريط عادي ملتف و الوانه متدرجه بنفس الوان النقطه»**:
 * الشريط أصبح حلقةً عادية ملساء (بلا تموج ولا رقبة اتصال) بتدرّج
 * ألوان النقطة نفسها، والنقطة السائلة كبرت لتملأ الحلقة كلها —
 * «الشريط الذي يحيط ب الوقت المتبقي اجعله يتقدم مع تقدم انتهاء الوقت
 * و اجعل الوقت المتبقي داخل سائل حي و يلتف حوله الشريط الدائري الاسبق»
 * و«ممكن نعمله شريط دائري عباره عن سائل حي برضو».
 *
 * التركيب من الداخل للخارج:
 * ١. **النقطة السائلة الحية** في المركز — بلغة المسبحة والقبلة نفسها
 *    (GooeyMath.addLiquidBlob): سطح متموج وتنفس وانسياب رأسي دائم،
 *    والعدّاد التنازلي «٠٣:٢٤:١٥» وتحته «المتبقي» **يعومان داخلها**
 *    يتبعان الانسياب نفسه فلا يثبتان فوق السائل.
 * ٢. **الحلقة السائلة** حوله — الشريط الدائري نفسه ماءً حياً:
 *    أنبوب حافتاه الخارجية والداخلية متموجتان دائماً (بطور معاكس
 *    كي يتنفس الماء بينهما)، ويمتلئ موضعاً موضعاً كالزئبق **مع كل
 *    ثانية** من عمر الفترة حتى يكتمل اللوب لحظة الأذان، وعلى رأس
 *    السائل قطرة قائدة تسبق الامتلاء، وأخرى واقفة عند نقطة البداية
 *    كي يبقى الأنبوب حياً حتى وهو فارغ.
 * ٣. **الشريط جزء من النقطة نفسها** (توجيه المالك alpha32: «سائل حي
 *    محيط بالنقطه الكبيره و يكون خارج من النقطه الكبيره من نقطه
 *    البدايه و عند انتهاء الشريط المحيط يتم التصاقه بالنقطه
 *    الرئيسيه ثم يبدا الانفصال مره اخرى») — **رقبة اتصال** سائلة
 *    عند نقطة البداية (الأعلى) تلحم النقطة بالأنبوب فالسائل يخرج
 *    منها يلتفّ حولها، وعند اكتمال اللوب يعلق الرأس عند نقطة البداية
 *    نفسها **فيلتصق الشريط كله بالنقطة** بدفعة وصول تتنفّس
 *    (CountdownLiquidMath.attachSurge)، ثم تُبتدأ فترة جديدة فينفصل
 *    السائل ويخرج من جديد — دورة خروجٍ والتصاقٍ لا تنقطع.
 *
 * الحلقة الخافتة الكاملة (الأنبوب الفارغ) تُرسم أولاً ثم السائل
 * الممتلئ فوقها — فتُرى نسبة الباقي كزجاج ماء شفيف.
 * الرياضيات كلها نقية في [CountdownLiquidMath] بعقود اختبار.
 */
@Composable
private fun LiquidCountdown(
    progressFraction: Float,
    remainingText: String,
    sideDp: Dp,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val noorColors = LocalNoorColors.current
    val textMeasurer = rememberTextMeasurer()
    // alpha41: مقياس التطبيق الثابت لا يدخل حلقة العدّاد — رياضيات
    // CountdownLiquidMath تضبط حجم النص على قطرة الحلقة بوحدات الكثافة
    // الخالصة (sp = px دون fontScale) بمقاساتها الصريحة المُكبّرة
    // (alpha43: نسبة ٠.٣٦ وسقف ٣٠sp)، فالقياس بكثافة بمقياس ١
    val baseDensity = LocalDensity.current
    val fitDensity = remember(baseDensity) { Density(baseDensity.density, fontScale = 1f) }

    // أبعاد الطبقات بالـ dp — تُحسب مرة واحدة لكل حجم شاشة.
    // alpha44: النقطة بطل الصفحة — الشريط عاديٌ رقيق يلاصق حافتها
    // الخارجية، والنقطة تملأ الدائرة بامتدادها الأقصى المحسوب
    // alpha45: الشريط أنحف (٧←٦dp) والهوة أضيق (٢←١٫٥dp) — كل
    // بكسلٍ يُوفَّر يذهب لسطح النقطة نفسها فتظهر أكبر
    // v1.90 (بلاغ المالك: «كبر حجم النقطه السائله شويه»): الشريط
    // ٦←٤٫٥dp والهوة ١٫٥←٠٫٧٥dp — والنقطة تربح الفارق كله
    // v1.101 (بلاغ المالك: «كبر حجم النقطه السائله و كبر نص الوقت
    // المتبقي»): الشريط ٤٫٥←٣٫٥dp والهوة ٠٫٧٥←٠٫٥dp — النقطة تربح
    // كلُّ فرقٍ آخر فتظهر أكبر مع نصِّها الذي يتبع قطرَها رياضياً
    val strokeDp = 3.5f
    val edgeGapDp = 0.5f
    val trackDp = CountdownLiquidMath.trackRadius(sideDp.value, strokeDp / 2f + edgeGapDp)
    val ringInnerDp = trackDp - strokeDp / 2f
    val dropDp = CountdownLiquidMath.dropRadius(ringInnerDp, 0f) /
        CountdownLiquidMath.MAX_BLOB_EXTENT
    val fontSizeSp = CountdownLiquidMath.countdownFontSizeSp(dropDp)
    // v1.97 شبكة أمان العرض (نفس بلاغ «لا يظهر بشكل صحيح»): الوتر الآمن
    // داخل السائل = قطره × ٠٫٦٢ — لو القياس أعرض منه (أرقام أطول أو
    // شاشة شاذة الكثافة) ينكمش الخط بنسبةٍ واحدة قبل الرسم فلا فيض
    // v1.97 شبكة أمان العرض: الوتر الآمن داخل السائل — v1.103 بلاغ
    // المالك «كبر معها النص الداخلي الى اقصى حد ممكن»: العامل
    // ١٫٣٦←١٫٤٤ (الوتر ٠٫٦٨←٠٫٧٢ من القطر) فالنص يحمل أوسعَ وترٍ
    // داخل الدائرة قبل أن تنكمش الشبكة، وب margin آمنٍ باقٍ
    val safeChordPx = dropDp * 1.44f * baseDensity.density

    // تخطيط النصوص يُقاس مرة واحدة فقط — لا قياس في كل إطار
    val remainingLayout = remember(remainingText, fontSizeSp, safeChordPx, textMeasurer, fitDensity) {
        fun at(size: Float) = textMeasurer.measure(
            AnnotatedString(remainingText),
            TextStyle(fontSize = size.sp, fontWeight = FontWeight.Black),
            density = fitDensity,
        )
        var layout = at(fontSizeSp)
        if (layout.size.width > safeChordPx && layout.size.width > 0) {
            layout = at(fontSizeSp * (safeChordPx / layout.size.width))
        }
        layout
    }
    // حجم الأرقام بعد شبكة الأمان — الكلمة «المتبقي» تتبعها دائماً
    val remainingSp = remainingLayout.layoutInput.style.fontSize.value
    val labelLayout = remember(remainingSp, textMeasurer, fitDensity) {
        textMeasurer.measure(
            AnnotatedString("المتبقي"),
            TextStyle(fontSize = (remainingSp * 0.56f).sp, fontWeight = FontWeight.Bold),
            density = fitDensity,
        )
    }

    // زمن حي لا يتوقف — السائل لا يسكن (نفس لغة المسبحة والقبلة)
    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withInfiniteAnimationFrameNanos { frameNanos = it }
        }
    }

    val animated by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 600),
        label = "prayerLiquidFill",
    )

    // **حاكم تباين قوس الامتلاء** (بلاغ المالك 2026-11-13: «شريط التقديم
    // الخاص بالوقت المتبقي في بعض الوان الثيمات و خصوصا الثيمات التي في
    // الوضع الليلي الشريط لا يظهر بشكل جيد بسبب تشابه الالوان يكاد يكون
    // غير مرئى») — حاويات الوضع الليلي داكنةٌ كخلفية الهيرو نفسها فالقوس
    // يكاد يختفي: حاكمٌ نقّيٌّ مُختبَر يقيس التباين ضد الهيرو ويحكم
    // بالزوج اللامع المضمون (نص الهيرو الفاتح والذهبي الثانوي) حين التشابه
    val heroLum = remember(noorColors) {
        (noorColors.heroTop.luminance() + noorColors.heroBottom.luminance()) / 2f
    }
    val brightFill = remember(scheme, heroLum) {
        CountdownLiquidMath.ringFillNeedsBrightFallback(
            fillLum = scheme.primaryContainer.luminance(),
            midLum = scheme.secondaryContainer.luminance(),
            heroLum = heroLum,
        )
    }

    Canvas(modifier = modifier) {
        val t = frameNanos / 1_000_000_000f
        val side = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f

        val stroke = strokeDp.dp.toPx()
        val trackR = CountdownLiquidMath.trackRadius(side, stroke / 2f + edgeGapDp.dp.toPx())
        val dropR = CountdownLiquidMath.dropRadius(trackR - stroke / 2f, 0f) /
            CountdownLiquidMath.MAX_BLOB_EXTENT

        // التنفس والانسياب — لغة السائل الحي نفسها في كل أقسام التطبيق
        val breathe = 1f + CountdownLiquidMath.BREATH_AMPLITUDE * sin(t * 0.85f + 0.9f)
        val drift = GooeyMath.centerDrift(t, 0.9f) * 0.8f
        val dropCy = cy + dropR * drift

        // ١) الشريط العادي الملتف — حلقة ملساء بلا تموّج، زجاج الماء الشفيف
        //    الذي يُملأ بالتدرّج (بلاغ المالك alpha44)
        drawCircle(
            color = Color.White.copy(alpha = 0.16f),
            radius = trackR,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )

        // ٢) امتلاء الشريط مع الزمن — يتقدم مع كل ثانية من عمر الفترة
        //    (عقد alpha31 باقٍ: «اجعله يتقدم مع تقدم انتهاء الوقت») ويكتمل
        //    لحظة الأذان — بلاغ المالك alpha46: «الدائرة الملفوفة حول النقطة
        //    السائلة تكن دائرة بألوان متدرجة تكتمل مع انتهاء الوقت». التدرّج
        //    يدور مع بداية القوس (أعلى الحلقة) كي تقرأ الألوان وهي تمشي
        //    مع الامتلاء — من لون النقطة إلى ثانويها ثم عودة عند الاكتمال
        //    — وحاكم التباين (بلاغ 2026-11-13) فوقه: الزوج اللامع المضمون
        //    حين تتشابه حاويات الوضع الليلي مع خلفية الهيرو (brightFill)
        val sweep = CountdownLiquidMath.sweepDegrees(animated)
        if (sweep > 0.5f) {
            rotate(degrees = -90f) {
                drawArc(
                    brush = if (brightFill) {
                        Brush.sweepGradient(
                            0f to noorColors.heroContent,
                            0.5f to scheme.secondary,
                            1f to noorColors.heroContent,
                        )
                    } else {
                        Brush.sweepGradient(
                            0f to scheme.primaryContainer,
                            0.5f to scheme.secondaryContainer,
                            1f to scheme.primaryContainer,
                        )
                    },
                    startAngle = 0f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - trackR, cy - trackR),
                    size = Size(trackR * 2f, trackR * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }

        // ٣) النقطة السائلة الحية — تملأ الحلقة تقريباً (كبر النقطة خمس
        //    أضعافٍ تقريباً بلاغ المالك alpha44): سطحها متموج دائماً بلغة
        //    المسبحة، وامتدادها الأقصى محسوب بـ MAX_BLOB_EXTENT فلا يلمس
        //    موجهاً الشريط العادي الملتف حولها أبداً
        val drop = Path()
        addLiquidBlob(drop, cx, dropCy, dropR * breathe, t, 0f, 1.3f)
        drawPath(
            drop,
            Brush.verticalGradient(
                listOf(scheme.primaryContainer, scheme.secondaryContainer),
                startY = dropCy - dropR * 1.45f,
                endY = dropCy + dropR * 1.2f,
            ),
        )

        // ٤) العدّاد «٠٣:٢٤:١٥» وتحته «المتبقي» — يتبعان الانسياب نفسه
        drawText(
            remainingLayout,
            color = scheme.onPrimaryContainer,
            topLeft = Offset(
                cx - remainingLayout.size.width / 2f,
                dropCy - dropR * 0.10f - remainingLayout.size.height / 2f,
            ),
        )
        drawText(
            labelLayout,
            color = scheme.onPrimaryContainer.copy(alpha = 0.65f),
            topLeft = Offset(
                cx - labelLayout.size.width / 2f,
                dropCy + dropR * 0.34f - labelLayout.size.height / 2f,
            ),
        )
    }
}

@Composable
private fun PrayerTimesGrid(
    times: PrayerTimes,
    activeKey: PrayerTimeKey,
    today: LocalDate,
    onInfo: (PrayerTimeKey) -> Unit,
    /** v1.102 — فتح خطبة الجمعة من بطاقتها، والفراغ يوم غير الجمعة أو مع الإيقاف */
    onKhutbah: (() -> Unit)? = null,
) {
    // v1.89 — بطاقات المواقيت مضغوطة (بطاقات أصغر وخطٌ أصغر) والفارق
    // من ارتفاعها يذهب للهيدر المربع فوقها فيمتد لنصف الشاشة تقريباً
    // v1.95 — **رجعت بالضبط كما كانت في الإصدار ١٫٩٠** بأمر المالك:
    // «لا ده خربت منك خالص رجع ايقونات نواقيت الصلاه تاني زي الاصدار ١.٩٠»
    // — فواصل ٦dp وارتفاعٌ بحسب المحتوى بلا ارتفاعٍ مفروضٍ ولا توسيطٍ
    // قسري، ويُحتفظ بخُطّاف النقر (لا أثر له على الشكل) — ومرساةُ
    // المنبثق انتهت مع توسيطه في v1.98
    // v1.101 — بلاغ المالك: «صغر حجم ايقونات المواقيت و ضمها شويه لخلق
    // مساحه اضافيه لزياده طول الهيدر المربع» — فواصل الشبكة ٤←٢dp: البطاقات
    // ملتصقة أكثر والفارق كله من الارتفاع يذهب للهيدر المربع فوقها
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PrayerTimeKey.entries.toList().chunked(3).forEach { rowKeys ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                rowKeys.forEach { key ->
                    PrayerCard(
                        // يوم الجمعة: صلاة الظهر تُسمّى الجمعة (توجيه المالك alpha30)
                        name = PrayerMath.displayName(key, today),
                        time = TimeFormat.prayerTime(times[key]),
                        active = key == activeKey,
                        onInfo = { onInfo(key) },
                        // v1.102 — زر الخطبة في بطاقة الجمعة وحدها (بلاغ
                        // المالك: «اجعله يظهر في ايقونه وقت صلاه الجمعه»)
                        khutbah = onKhutbah != null &&
                            key == PrayerTimeKey.DHUHR &&
                            today.dayOfWeek == DayOfWeek.FRIDAY,
                        onKhutbah = onKhutbah,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerCard(
    name: String,
    time: String,
    active: Boolean,
    onInfo: () -> Unit,
    /** v1.102 — هذه بطاقة الجمعة؟ يظهر زر «الخطبة» داخلها */
    khutbah: Boolean = false,
    onKhutbah: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onInfo,
        // v1.99 — بلاغ المالك: «صغر من حجم ايقونات مواقيت الصلاه» —
        // بطاقةٌ أكثر إحكاماً (حشوة ٦←٤ وزوايا ١٦←١٤) والفارق من
        // ارتفاعها كلُّه يذهب للهيدر المربع فوقها فيكبر مع نقطته
        shape = RoundedCornerShape(14.dp),
        color = if (active) scheme.secondaryContainer else scheme.surface,
        border = if (active) {
            androidx.compose.foundation.BorderStroke(1.5.dp, scheme.secondary)
        } else {
            androidx.compose.foundation.BorderStroke(1.dp, scheme.outline.copy(alpha = 0.35f))
        },
        // **v1.96 — السبب الجذري لبلاغ المالك: «بطاقات المواقيت عامل ازاي
        // مش متوزعه بشكل صحيح حيث انهم متراكمين في جهه واحده على يمين
        // الشاشه و ايضا البطاقات ليست موحوده في الحجم»** — كان الـmodifier
        // (الذي يحمل weight(1f) ومرساة المنبثق) يُستقبل ولا يُمرَّر إلى
        // Surface فتلتفّ كل بطاقةٍ على محتواها تتراكم عند بداية الصف
        // (اليمين في RTL) بأحجامٍ متفاوتة منذ v1.92 — بتمريره تعود
        // الخانات الثلاث متساويةً بكامل عرض الشاشة كما في ١٫٩٠ تماماً
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 2.dp, horizontal = 4.dp),
        ) {
            // **v1.104 — بلاغ المالك: «زر الخطبه بقا يغير شكل وحجم
            // الايقوانات بتاعت مواقيت الصلاه فبتالى بيغيير حجم الهيدر
            // المربع انا عايز زر عرض الخطبه مأثرش على حجم لا ايقونه و لا
            // حجم اي حاجه تانيه»** — الجذر: سطرُ الزر المضاف داخل البطاقة
            // (v1.102) كان يرفع ارتفاعها فيرفع الصفَّ كلَّه فينكمش الهيدر
            // المربع. الجذري: الزر **داخل سطر الاسم نفسه** — أيقونة المسجد
            // بجوار «الجمعة» بنفس ارتفاع السطر، فلا يتغير ارتفاعُ أي
            // بطاقةٍ ولا الشكل يوم الجمعة أو غيره إطلاقاً، والنقر على
            // الاسم يفتح الخطبة
            if (khutbah && onKhutbah != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onKhutbah)
                        .padding(horizontal = 4.dp),
                ) {
                    Icon(
                        imageVector = NoorIcons.Mosque,
                        contentDescription = "خطبة الجمعة",
                        tint = if (active) scheme.onSecondaryContainer else scheme.secondary,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (active) scheme.onSecondaryContainer else scheme.secondary,
                    )
                }
            } else {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = time,
                // v1.101 — بلاغ المالك: «صغر حجم ايقونات المواقيت اكثر» —
                // الوقت ١٥←١٣sp بطاقةٌ أخفّ والفارق كلُّه للهيدر
                style = MaterialTheme.typography.bodySmall,
                color = if (active) scheme.onSecondaryContainer else scheme.onBackground,
                // v1.93 — «٠٥:٠٢ ص» في سطرٍ واحدٍ لا ينكسر حرفُ ص/م تحته
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
