package com.sawan4art.noor.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.domain.calendar.CalendarAlert
import com.sawan4art.noor.domain.calendar.CalendarAlertKind
import com.sawan4art.noor.domain.calendar.CalendarAlerts
import com.sawan4art.noor.util.Hijri
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import android.widget.Toast

/**
 * التقويمان — **إعادة التنظيم الكاملة** (توجيه المالك 2027-01-02 — البند ١)
 * **وتحسينات vc50154** (توجيه المالك 2027-01-02 — البند ٢):
 *
 * • **البند ٢-أ: العرض بكامل الشاشة بهامش ٥ بكسلٍ من كل جانبٍ فقط**
 *   (يمين ويسار) وهي في المنتصف، وبطولٍ ثابتٍ في كل الصفحات — واتساعُ
 *   العرض يحلّ تداخل أسماء الأيام والنصوص كما أمر المالك.
 * • **البند ٢-ب: اتجاه التمرير الأفقي صُحّح** — كان معكوساً فصار
 *   سحبةٌ لليمين تُطلع الشهر التالي وسحبةٌ لليسار السابق بأصبع القراءة.
 * • **البند ٢-ج: منع ضبط تنبيهٍ ليومٍ فائت** — محاولةُ الضبط لتاريخٍ
 *   قديمٍ تُمنع برسالةٍ واضحةٍ: «التاريخ قديم، لا يمكن ضبط المنبه».
 * • **البند ٢-د: اختيار الوقت بثلاث خاناتٍ بجانب بعضها** — الساعة
 *   والدقائق (حتى ٥٩) وعلامة ص/م — بنظام ١٢ ساعةً.
 * • **حُذفت زرّا «الشهر السابق/التالي» نهائياً** — التنقل بين الشهور
 *   تمريرٌ أفقيٌّ بالإصبع.
 * • **أسماء الأيام** (سبت..جمعة) سطرٌ واحدٌ بلا كسرٍ ولا تداخل،
 *   و**أرقام الأيام مصطفةٌ في شبكةٍ منتظمةٍ** من بطاقات اليوم.
 * • **كل يومٍ كارتٌ قابلٌ للضغط** — الضغطة تفتح صفحة اليوم: عرضُ
 *   المناسبة إن وُجدت، وضبطُ اسم التنبيه ونوعه (**قبل الأذان** بمدةٍ
 *   يحددها المستخدم / **بعد الأذان** بمدةٍ / **وقت محدد**).
 * • **الأيام ذات المناسبة يتغيّر لونها فقط** — بلا كتابةِ اسمِ المناسبة
 *   تحت الرقم — والقائمة الكاملة لأسماء المناسبات تظل أسفل التقويم.
 *
 * التقويمان (الهجري والميلادي) بمنطق الحساب الحي نفسه: الأعياد الهجرية
 * بأم القرى وقيامة الشرق باليولياني، وعُطل مصر الثابتة — ولا شيءٌ من
 * منطقِ العطلِ تغيّر، تغيّر العرضُ فقط كما أمر المالك.
 */
@Composable
fun CalendarOverlay(
    hijri: Boolean,
    onDismiss: () -> Unit,
    /** **تنبيهات التقويم** (البند ١-هـ) — قائمة المخزن لعرضها على الأيام */
    alerts: List<CalendarAlert> = emptyList(),
    onSaveAlert: (CalendarAlert) -> Unit = {},
    onDeleteAlert: (String) -> Unit = {},
) {
    val scrim = remember { MutableInteractionSource() }

    // صفحة اليوم المفتوحة — الرجوع يغلقها أولاً ثم يغلق التقويم: خطوةٌ خطوة
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    BackHandler(enabled = selectedDay == null) { onDismiss() }
    BackHandler(enabled = selectedDay != null) { selectedDay = null }

    // الشهر المعروض — الميلادي بYearMonth والهجري بإزاحةٍ من شهر اليوم
    var gregMonth by remember { mutableStateOf(YearMonth.now()) }
    var hijriOffset by remember { mutableIntStateOf(0) }
    val today = LocalDate.now()

    // الجبر الهجري كله على الميلادي (LocalDate) والمقارنة لحظةً بلحظة
    // بـHijrahChronology — فلا تعتمد على دوال غير موجودةٍ في HijrahDate
    val hijriBase = remember { HijrahChronology.INSTANCE.date(today) }
    val hijriFirst = remember(hijriOffset) {
        var ld: LocalDate = LocalDate.from(hijriBase)
            .minusDays((hijriBase.get(ChronoField.DAY_OF_MONTH) - 1).toLong())
        if (hijriOffset > 0) {
            repeat(hijriOffset) {
                ld = ld.plusDays(HijrahChronology.INSTANCE.date(ld).lengthOfMonth().toLong())
            }
        } else {
            repeat(-hijriOffset) {
                ld = ld.minusDays(1L)
                ld = ld.minusDays(
                    (HijrahChronology.INSTANCE.date(ld).get(ChronoField.DAY_OF_MONTH) - 1).toLong(),
                )
            }
        }
        HijrahChronology.INSTANCE.date(ld)
    }
    val holidays: List<Pair<Int, String>> =
        remember(gregMonth, hijriOffset, hijri) {
            if (hijri) {
                EgyptHolidays.forHijriMonth(
                    LocalDate.from(hijriFirst),
                    hijriFirst.lengthOfMonth(),
                )
            } else {
                EgyptHolidays.forGregorianMonth(gregMonth)
            }
        }
    val daysInMonth = if (hijri) hijriFirst.lengthOfMonth() else gregMonth.lengthOfMonth()
    // عمود أول اليوم — الأسبوع يبدأ من السبت (السبت=٠..الجمعة=٦)
    val firstCol = if (hijri) {
        colOf(LocalDate.from(hijriFirst).dayOfWeek)
    } else {
        colOf(gregMonth.atDay(1).dayOfWeek)
    }

    // **عنوانٌ من سطرين منظمين**: سطر التقويم المعروض (الشهر + السنة) كبيرٌ،
    // وسطرُ الشهر الموافق في التقويم الآخر صغيرٌ تحته — بلا كسرٍ عموديٍّ
    // كان يحصل بين زرّي التنقل
    val titleMain = if (hijri) {
        val h = Hijri.of(LocalDate.from(hijriFirst))
        "${h.monthName} " + Hijri.arabicDigits(h.year.toString()) + " هـ"
    } else {
        GregorianMonthAr.name(gregMonth.monthValue) + " " + Hijri.arabicDigits(gregMonth.year.toString()) + " م"
    }
    val titleSub = remember(gregMonth, hijriOffset, hijri) {
        if (hijri) {
            val first = LocalDate.from(hijriFirst)
            val last = first.plusDays((hijriFirst.lengthOfMonth() - 1).toLong())
            val m1 = GregorianMonthAr.name(first.monthValue)
            val m2 = GregorianMonthAr.name(last.monthValue)
            val years = Hijri.arabicDigits(first.year.toString()) +
                if (first.year != last.year) " / " + Hijri.arabicDigits(last.year.toString()) else ""
            if (m1 == m2) "$m1 $years م" else "$m1 – $m2 $years م"
        } else {
            val first = gregMonth.atDay(1)
            val last = gregMonth.atEndOfMonth()
            val h1 = Hijri.of(first)
            val h2 = Hijri.of(last)
            val years = Hijri.arabicDigits(h1.year.toString()) +
                if (h1.year != h2.year) " / " + Hijri.arabicDigits(h2.year.toString()) else ""
            if (h1.monthName == h2.monthName) {
                "${h1.monthName} " + Hijri.arabicDigits(h1.year.toString()) + " هـ"
            } else {
                "${h1.monthName} – ${h2.monthName} $years هـ"
            }
        }
    }

    val scheme = MaterialTheme.colorScheme
    // **البند ٢-أ (vc50154)** — بطولٍ ثابتٍ في كل الصفحات كي يبقى التنسيق
    // والطول نفسهما حين يتقلّب الشهر بالتمرير الأفقي
    val maxH = LocalConfiguration.current.screenHeightDp.dp * 0.70f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable(
                interactionSource = scrim,
                indication = null,
                onClick = onDismiss,
            )
            // اللوحة داخل المساحة الآمنة (Safe Insets) — فوق شريط الحالة
            // وتحت منطقة الإيماءات فلا يلمس شئٌ من حواف الشاشة
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Bottom,
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surface,
            shadowElevation = 14.dp,
            modifier = Modifier
                // **البند ٢-أ (vc50154)** — بعرض الشاشة كاملاً بهامش ٥ بكسلٍ
                // فقط من كل جانبٍ (يمين ويسار) وهي في منتصف الشاشة — اتساعٌ
                // يحلّ تداخل أسماء الأيام والنصوص — وبارتفاعٍ ثابتٍ لا يتغيّر
                // بين الشهور كي يبقى التنسيق والطول نفسهما في كل الصفحات
                .padding(horizontal = 5.dp)
                .fillMaxWidth()
                .height(maxH)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* داخل اللوحة لا تُغلق */ },
                ),
        ) {
            Column(
                Modifier
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                // العنوان — الشهر والسنة بسطرين منظمين بلا أزرار تنقل
                Text(
                    text = titleMain,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = titleSub,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                )
                Spacer(Modifier.height(8.dp))
                // أيام الأسبوع — من السبت إلى الجمعة، سطرٌ واحدٌ بلا كسر
                Row(Modifier.fillMaxWidth()) {
                    WeekdayAr.forEach { w ->
                        Text(
                            text = w,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                // **الشبكة القابلة للتمرير الأفقي** — **البند ٢-ب (vc50154)**:
                // الاتجاه صُحّح بعد أن كان معكوساً — سحبةٌ لليمين تُعرض
                // الشهر التالي ولليسار السابق، بلا أي زرّي «السابق/التالي»
                var dragAcc by remember { mutableStateOf(0f) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(hijri) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAcc = 0f },
                                onDragEnd = {
                                    // **البند ٢-ب (vc50154)** — الاتجاه الصحيح بعد
                                    // أن كان معكوساً: عتبة ٨٠dp من الجذمور —
                                    // سحبةٌ لليمين (موجبة) الشهرُ التالي، ولليسار
                                    // (سالبة) الشهرُ السابق
                                    val threshold = 80.dp.toPx()
                                    when {
                                        dragAcc <= -threshold -> {
                                            if (hijri) hijriOffset-- else gregMonth = gregMonth.minusMonths(1)
                                        }
                                        dragAcc >= threshold -> {
                                            if (hijri) hijriOffset++ else gregMonth = gregMonth.plusMonths(1)
                                        }
                                    }
                                    dragAcc = 0f
                                },
                            ) { change, dragAmount ->
                                change.consume()
                                dragAcc += dragAmount
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val weeks = (firstCol + daysInMonth + 6) / 7
                    var day = 1 - firstCol
                    repeat(weeks) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(7) {
                                val d = day++
                                if (d in 1..daysInMonth) {
                                    val cellDate: LocalDate = if (hijri) {
                                        LocalDate.from(hijriFirst).plusDays((d - 1).toLong())
                                    } else {
                                        gregMonth.atDay(d)
                                    }
                                    val isToday = cellDate == today
                                    val occasion = holidays.firstOrNull { it.first == d }?.second
                                    val dayAlerts = CalendarAlerts.forDate(alerts, cellDate.toString())
                                    DayCell(
                                        day = d,
                                        isToday = isToday,
                                        occasion = occasion,
                                        hasAlert = dayAlerts.isNotEmpty(),
                                        hijriMode = hijri,
                                        cellDate = cellDate,
                                        modifier = Modifier.weight(1f),
                                        onClick = { selectedDay = cellDate },
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                // المناسبات هذا الشهر — أسماؤها كاملةً تحت الشبكة كما هي
                if (holidays.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        holidays.forEach { (d, name) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 3.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .background(scheme.tertiary, CircleShape),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = Hijri.arabicDigits(d.toString()) + " — $name",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // **صفحة اليوم** — كارت اليوم قابلٌ للضغط يفتحها: عرض المناسبة
        // إن وُجدت وضبط تنبيه ذلك اليوم (قبل الأذان/بعد الأذان/وقت محدد)
        selectedDay?.let { day ->
            DaySheet(
                day = day,
                holidays = holidays,
                hijriMode = hijri,
                firstOfMonth = if (hijri) LocalDate.from(hijriFirst) else gregMonth.atDay(1),
                alerts = CalendarAlerts.forDate(alerts, day.toString()),
                onSaveAlert = onSaveAlert,
                onDeleteAlert = onDeleteAlert,
                onClose = { selectedDay = null },
            )
        }
    }
}

/**
 * **كارت اليوم في الشبكة** — كل يومٍ كارتٌ قابلٌ للضغط:
 * اليوم الحالي بدائرة الثيم، والأيام ذات المناسبة **بلونٍ مختلفٍ فقط**
 * بلا اسمٍ تحت الرقم (اسم المناسبة كاملٌ في قائمة التقويم وفي صفحة
 * اليوم)، والأيام ذات تنبيهٍ بنقطةٍ صغيرةٍ تخبر أن تنبيهَها مضبوط.
 * في الميلادي يظهر رقم اليوم الرمضاني الموافق تحته وفي الهجري رقم
 * اليوم الميلادي — بلا اسم مناسبةٍ أبداً فلا «رأس ال…» مقطوعة.
 */
@Composable
private fun DayCell(
    day: Int,
    isToday: Boolean,
    occasion: String?,
    hasAlert: Boolean,
    hijriMode: Boolean,
    cellDate: LocalDate,
    /** الوزن يُمرَّر من نطاق الصف (RowScope) فتبقى الخلايا السبع متساوية */
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val hasOccasion = occasion != null
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(11.dp))
            .background(
                when {
                    isToday -> scheme.primaryContainer
                    hasOccasion -> scheme.tertiary.copy(alpha = 0.20f)
                    else -> Color.Transparent
                },
            )
            .border(
                width = if (hasOccasion) 1.dp else 0.dp,
                color = if (hasOccasion) {
                    scheme.tertiary.copy(alpha = 0.55f)
                } else {
                    Color.Transparent
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(11.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Text(
            text = Hijri.arabicDigits(day.toString()),
            fontSize = 15.sp,
            lineHeight = 17.sp,
            fontWeight = when {
                isToday || hasOccasion -> FontWeight.Bold
                else -> FontWeight.Medium
            },
            color = when {
                isToday -> scheme.onPrimaryContainer
                hasOccasion -> scheme.tertiary
                else -> scheme.onSurface
            },
            maxLines = 1,
        )
        // وسمُ التاريخ الموافق فقط — لا اسم مناسبةٍ تحت الرقم أبداً
        val smallLabel: String? = when {
            !hijriMode -> {
                val hd = runCatching { HijrahDate.from(cellDate) }.getOrNull()
                if (hd != null && hd.get(ChronoField.MONTH_OF_YEAR) == 9) {
                    "رمضان " + Hijri.arabicDigits(hd.get(ChronoField.DAY_OF_MONTH).toString())
                } else {
                    null
                }
            }
            else -> Hijri.arabicDigits(cellDate.dayOfMonth.toString())
        }
        if (smallLabel != null) {
            Text(
                text = smallLabel,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Medium,
                color = when {
                    !hijriMode -> scheme.primary
                    else -> scheme.onSurfaceVariant
                },
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
        }
        if (hasAlert) {
            Box(
                Modifier
                    .padding(top = 1.dp)
                    .size(5.dp)
                    .background(scheme.primary, CircleShape),
            )
        }
    }
}

/**
 * **صفحة اليوم** — تُفتح بضغطة كارت اليوم: التاريخ كاملاً (ميلاديٌّ
 * وهجريٌّ ويوم الأسبوع)، والمناسبة إن وُجدت بلونها، و**ضبط التنبيه**:
 * اسمٌ للمستخدم يكتبه، ونوعٌ يختاره — قبل الأذان بمدةٍ يحددها (الصلاة
 * والمدة)، أو بعد الأذان بمدةٍ، أو في وقتٍ محددٍ بساعةٍ ودقيقة —
 * والتنبيهات المضبوطة لليوم معروضةً بأزرار حذف، والرجوع يغلقها
 * خطوةً واحدةً إلى التقويم.
 */
@Composable
private fun DaySheet(
    day: LocalDate,
    holidays: List<Pair<Int, String>>,
    hijriMode: Boolean,
    firstOfMonth: LocalDate,
    alerts: List<CalendarAlert>,
    onSaveAlert: (CalendarAlert) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onClose: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scrim = remember { MutableInteractionSource() }

    // حالة المحرِّر — تجدَّد مع كل يومٍ يُفتَح
    var alertName by remember(day) { mutableStateOf("") }
    var kind by remember(day) { mutableStateOf(CalendarAlertKind.BEFORE_ADHAN) }
    var prayer by remember(day) { mutableStateOf("FAJR") }
    var offset by remember(day) { mutableIntStateOf(15) }
    var hour by remember(day) { mutableIntStateOf(8) }
    var minute by remember(day) { mutableIntStateOf(0) }

    // **البند ٢-ج (vc50154)** — اليوم الفائت لا يُضبط له تنبيهٌ:
    // محاولةُ الضبط تُمنع برسالةٍ واضحةٍ كما أمر المالك
    val isPast = day.isBefore(LocalDate.now())

    // اسم المناسبة إن وُجدت — من قائمة الشهر المعروض (عمود اليوم)
    val dayOffset = java.time.temporal.ChronoUnit.DAYS.between(firstOfMonth, day).toInt()
    val occasion = holidays.firstOrNull { it.first == dayOffset + 1 }?.second

    val maxH = LocalConfiguration.current.screenHeightDp.dp * 0.62f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = scrim,
                indication = null,
                onClick = onClose,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = scheme.surface,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .heightIn(max = maxH)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* داخل الصفحة لا تُغلق */ },
                ),
        ) {
            Column(
                Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                // الترويسة — التاريخ كاملاً بسطرين + زر الإغلاق
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = Hijri.dayNameAr(day) + " " +
                                Hijri.arabicDigits(day.dayOfMonth.toString()) + " " +
                                GregorianMonthAr.name(day.monthValue) + " " +
                                Hijri.arabicDigits(day.year.toString()) + " م",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 2,
                        )
                        val h = Hijri.of(day)
                        Text(
                            text = Hijri.arabicDigits(h.day.toString()) + " " + h.monthName + " " +
                                Hijri.arabicDigits(h.year.toString()) + " هـ",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.TextButton(onClick = onClose) {
                        Text("إغلاق", color = scheme.primary)
                    }
                }
                // المناسبة إن وُجدت — باسمها الكامل بلون المناسبات
                if (occasion != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.tertiary.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .background(scheme.tertiary, CircleShape),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = occasion,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.tertiary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                // تنبيهات اليوم المضبوطة — بأسمائها ووصفها وزر حذفٍ لكلٍّ
                if (alerts.isNotEmpty()) {
                    Text(
                        text = "تنبيهات هذا اليوم",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    alerts.forEach { alert ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = alert.label.ifBlank { "تنبيه" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = CalendarAlerts.describe(alert),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        onDeleteAlert(alert.id)
                                        Toast.makeText(context, "حُذف التنبيه", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Text("حذف", color = scheme.error)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // ضبط تنبيهٍ جديد لليوم
                Text(
                    text = "ضبط تنبيه لهذا اليوم",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
                // **البند ٢-ج (vc50154)** — تنبيهٌ ظاهرٌ أن اليوم فائت
                // والضبط له ممنوعٌ قبل المحاولة نفسها
                if (isPast) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.errorContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "التاريخ قديم، لا يمكن ضبط المنبه",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                // اسم التنبيه — يضعه المستخدم ويظهر في الإشعار
                OutlinedTextField(
                    value = alertName,
                    onValueChange = { alertName = it },
                    label = { Text("اسم التنبيه") },
                    placeholder = {
                        Text(
                            text = occasion ?: "تنبيه",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                // نوع التنبيه — الطرق الثلاث
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarAlertKind.entries.forEach { k ->
                        val selected = kind == k
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) scheme.primaryContainer else scheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) scheme.primary else scheme.outline.copy(alpha = 0.3f),
                            ),
                            onClick = { kind = k },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = k.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                when (kind) {
                    CalendarAlertKind.BEFORE_ADHAN, CalendarAlertKind.AFTER_ADHAN -> {
                        // الصلاة المرجعية — قبل أذانها أو بعده يدق التنبيه
                        Text(
                            text = if (kind == CalendarAlertKind.BEFORE_ADHAN) {
                                "قبل أذان أي صلاة؟"
                            } else {
                                "بعد أذان أي صلاة؟"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA").forEach { p ->
                                val selected = prayer == p
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) scheme.primaryContainer else scheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (selected) scheme.primary else scheme.outline.copy(alpha = 0.3f),
                                    ),
                                    onClick = { prayer = p },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = CalendarAlerts.prayerNameAr(p),
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 7.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        // المدة بالدقائق — يحددها المستخدم من القيم الجاهزة
                        Text(
                            text = "المدة",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(10, 15, 20, 30, 45, 60).forEach { m ->
                                val selected = offset == m
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) scheme.primaryContainer else scheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (selected) scheme.primary else scheme.outline.copy(alpha = 0.3f),
                                    ),
                                    onClick = { offset = m },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = Hijri.arabicDigits(m.toString()),
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 7.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = "دقيقة",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    CalendarAlertKind.EXACT_TIME -> {
                        // **البند ٢-د (vc50154)** — ثلاث خاناتٍ بجانب بعضها
                        // بنظام ١٢ ساعةً: الساعة (١..١٢) والدقائق (٠..٥٩)
                        // وعلامة ص/م بضغطةٍ واحدةٍ على الخانة
                        val h12 = when {
                            hour == 0 -> 12
                            hour > 12 -> hour - 12
                            else -> hour
                        }
                        val isAm = hour < 12
                        fun setH12(newH: Int) {
                            hour = if (isAm) {
                                if (newH == 12) 0 else newH
                            } else {
                                if (newH == 12) 12 else newH + 12
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TimeFieldBox(
                                label = "الساعة",
                                value = Hijri.arabicDigits(h12.toString()),
                                onMinus = { setH12(if (h12 <= 1) 12 else h12 - 1) },
                                onPlus = { setH12(if (h12 >= 12) 1 else h12 + 1) },
                                modifier = Modifier.weight(1f),
                            )
                            TimeFieldBox(
                                label = "الدقيقة",
                                value = Hijri.arabicDigits("%02d".format(minute)),
                                // الدقائق حتى ٥٩ بخطوةٍ واحدةٍ كما أمر المالك
                                onMinus = { minute = if (minute <= 0) 59 else minute - 1 },
                                onPlus = { minute = if (minute >= 59) 0 else minute + 1 },
                                modifier = Modifier.weight(1f),
                            )
                            TimeFieldBox(
                                label = "ص/م",
                                value = if (isAm) "صباحاً" else "مساءً",
                                onClick = {
                                    hour = when {
                                        isAm && hour == 0 -> 12
                                        isAm -> hour + 12
                                        hour == 12 -> 0
                                        else -> hour - 12
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                // زر الحفظ — يضبط التنبيه بمعيار منبهٍ حرجٍ يدقّ ولو
                // التطبيق مقفول والهاتف نائم (جدولته في CalendarAlertScheduler)
                androidx.compose.material3.Button(
                    onClick = {
                        // **البند ٢-ج (vc50154)** — التاريخ الفائت يُمنع ضبطه
                        // برسالةٍ واضحةٍ كما أمر المالك حرفياً
                        if (isPast) {
                            Toast.makeText(
                                context,
                                "التاريخ قديم، لا يمكن ضبط المنبه",
                                Toast.LENGTH_LONG,
                            ).show()
                        } else {
                            onSaveAlert(
                                CalendarAlert(
                                    id = CalendarAlerts.newId(),
                                    dateIso = day.toString(),
                                    label = alertName.trim(),
                                    kind = kind,
                                    prayer = prayer,
                                    offsetMinutes = offset,
                                    hour = hour,
                                    minute = minute,
                                ),
                            )
                            alertName = ""
                            Toast.makeText(
                                context,
                                when (kind) {
                                    CalendarAlertKind.BEFORE_ADHAN -> "ضُبط: قبل أذان " +
                                        CalendarAlerts.prayerNameAr(prayer) + " بـ" +
                                        Hijri.arabicDigits(offset.toString()) + " دقيقة"
                                    CalendarAlertKind.AFTER_ADHAN -> "ضُبط: بعد أذان " +
                                        CalendarAlerts.prayerNameAr(prayer) + " بـ" +
                                        Hijri.arabicDigits(offset.toString()) + " دقيقة"
                                    CalendarAlertKind.EXACT_TIME ->
                                        "ضُبط: في " + CalendarAlerts.timeText(hour, minute)
                                },
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                    ),
                ) {
                    Text("ضبط التنبيه", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * **البند ٢-د (vc50154)** — خانةٌ من الخانات الثلاث للوقت بنظام ١٢
 * ساعةً: عنوانٌ صغيرٌ فوق القيمة الكبيرة، وتحتها زرا ناقصٌ وزائدٌ
 * (للساعة ١..١٢ والدقائق ٠..٥٩)، أو «اضغط للتبديل» في خانة ص/م —
 * والثلاث بجانب بعضها كما أمر المالك.
 */
@Composable
private fun TimeFieldBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onMinus: (() -> Unit)? = null,
    onPlus: (() -> Unit)? = null,
    /** خانة ص/م — ضغطةٌ على الخانة نفسها تبدّل صباحاً/مساءً */
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = scheme.surfaceVariant.copy(alpha = 0.35f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            scheme.outline.copy(alpha = 0.3f),
        ),
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (onMinus != null && onPlus != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceVariant.copy(alpha = 0.6f),
                        onClick = onMinus,
                    ) {
                        Text(
                            text = "−",
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 1.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceVariant.copy(alpha = 0.6f),
                        onClick = onPlus,
                    ) {
                        Text(
                            text = "+",
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 1.dp),
                        )
                    }
                }
            } else {
                Text(
                    text = "اضغط للتبديل",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/** عمود اليوم في شبكة الأسبوع السبتيّ */
private fun colOf(dow: DayOfWeek): Int = when (dow) {
    DayOfWeek.SATURDAY -> 0
    DayOfWeek.SUNDAY -> 1
    DayOfWeek.MONDAY -> 2
    DayOfWeek.TUESDAY -> 3
    DayOfWeek.WEDNESDAY -> 4
    DayOfWeek.THURSDAY -> 5
    DayOfWeek.FRIDAY -> 6
}

/** أسماء الأسبوع بالعربية من السبت إلى الجمعة — بلا كسرٍ ولا تداخل */
private val WeekdayAr = listOf("سبت", "أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة")

/** أسماء الأشهر الميلادية بالعربية */
private object GregorianMonthAr {
    fun name(month: Int): String = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )[month - 1]
}

/**
 * أعياد مصر وعطلها الرسمية — الثابتة الميلادية والأعيادُ الهجرية
 * بحساب أم القرى حياً — وقيامة الشرق محسوبةٌ بخوارزمية اليولياني
 * المعروفة فلا تاريخٌ مكتوبٌ يَهتِك. (المنطق بلا تغييرٍ — البند ١
 * غيّر العرضَ فقط: المناسبة بلونٍ لا بنصٍّ داخل بطاقة اليوم، واسمها
 * الكامل في قائمة التقويم وصفحة اليوم.)
 */
object EgyptHolidays {

    /** قيامة الشرق — التقويم اليولياني محوَّلاً للميلادي (+١٣ يوماً) */
    fun orthodoxEaster(year: Int): LocalDate {
        val c = year % 19
        val d = (19 * c + 15) % 30
        val a = year % 4
        val b = year % 7
        val e = (2 * a + 4 * b - d + 34) % 7
        val month = (d + e + 114) / 31
        val day = ((d + e + 114) % 31) + 1
        return LocalDate.of(year, month, day).plusDays(13)
    }

    /** أعياد مصر الميلادية الثابتة — رسمية ومعروفة */
    private fun gregorianFixed(year: Int): List<Pair<LocalDate, String>> = listOf(
        LocalDate.of(year, 1, 1) to "رأس السنة الميلادية",
        LocalDate.of(year, 1, 7) to "عيد الميلاد الشرقي",
        LocalDate.of(year, 1, 25) to "عيد الشرطة",
        orthodoxEaster(year) to "عيد القيامة",
        orthodoxEaster(year).plusDays(1) to "شم النسيم",
        LocalDate.of(year, 4, 25) to "تحرير سيناء",
        LocalDate.of(year, 5, 1) to "عيد العمال",
        LocalDate.of(year, 7, 23) to "عيد الثورة",
        LocalDate.of(year, 10, 6) to "عيد القوات المسلحة",
    )

    /** الأعياد الهجرية — (الشهر، اليوم، الاسم) بحساب أم القرى */
    private val hijriFixed = listOf(
        Triple(1, 1, "رأس السنة الهجرية"),
        Triple(3, 12, "المولد النبوي"),
        Triple(10, 1, "عيد الفطر"),
        Triple(10, 2, "عيد الفطر"),
        Triple(10, 3, "عيد الفطر"),
        Triple(12, 10, "عيد الأضحى"),
        Triple(12, 11, "عيد الأضحى"),
        Triple(12, 12, "عيد الأضحى"),
        Triple(12, 13, "عيد الأضحى"),
    )

    /** عطل شهر ميلادي — الثابتة + الهجرية الواقعة فيه بالتحويل */
    fun forGregorianMonth(ym: YearMonth): List<Pair<Int, String>> {
        val out = mutableListOf<Pair<Int, String>>()
        gregorianFixed(ym.year).forEach { (date, name) ->
            if (date.monthValue == ym.monthValue) out += date.dayOfMonth to name
        }
        for (d in 1..ym.lengthOfMonth()) {
            val hd = HijrahDate.from(ym.atDay(d))
            val m = hd.get(ChronoField.MONTH_OF_YEAR)
            val day = hd.get(ChronoField.DAY_OF_MONTH)
            hijriFixed.firstOrNull { it.first == m && it.second == day }?.let {
                out += d to it.third
            }
        }
        return out.sortedBy { it.first }
    }

    /** عطل شهر هجري — الأعياد الهجرية + الميلادية الثابتة الواقعة فيه */
    fun forHijriMonth(firstLocal: LocalDate, length: Int): List<Pair<Int, String>> {
        val out = mutableListOf<Pair<Int, String>>()
        for (d in 1..length) {
            val greg = firstLocal.plusDays((d - 1).toLong())
            val hd = HijrahChronology.INSTANCE.date(greg)
            val m = hd.get(ChronoField.MONTH_OF_YEAR)
            val day = hd.get(ChronoField.DAY_OF_MONTH)
            hijriFixed.firstOrNull { it.first == m && it.second == day }?.let {
                out += d to it.third
            }
            gregorianFixed(greg.year).firstOrNull { it.first == greg }?.let {
                out += d to it.second
            }
        }
        return out.sortedBy { it.first }
    }
}
