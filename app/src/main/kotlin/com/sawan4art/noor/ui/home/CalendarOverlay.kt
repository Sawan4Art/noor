package com.sawan4art.noor.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sawan4art.noor.util.Hijri
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahDate
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField

/**
 * التقويمان — v1.93 (بلاغ المالك: «خلي ايقونتي التاريخ في الرئيسيه عند
 * الضغط عليهما تعرض التقويم عند الضغط على التاريخ الهجري يعرض تقويم
 * هجري و عند الضغط على الميلادي يعرض التقويم الميلادي و طبعا كلهما
 * يكون مكتوب فيهم ايام الاعياد والعطل الرسميه») — شبكةٌ شهريةٌ بأسبوعٍ
 * يبدأ من السبت، اليومُ الحالي بنقطةٍ سائلةٍ بلغة التطبيق، والعطلُ
 * الرسمية المصرية الثابتة والأعيادُ الهجريةُ محسوبةً حياً بتحويل
 * أم القرى لا بأرقامٍ مكتوبةٍ تَهتِك — وكلا التقويمين يعرض العطلَ
 * في الشهر المعروض وتحتها قائمةُ أسمائها.
 *
 * **vc50151 — البند ٢** (توجيه المالك: «اجعل التقويم يظهر بشكل أوضح من
 * الحالي: وضوح الأيام والشهور والأحداث وتباينها») — وُضوحٌ شاملٌ بلا
 * تغييرٍ في المنطق: خلفيةٌ أفتتُ بظلٍّ رفيعٍ تفصل اللوحة عن الضباب،
 * عنوان الشهر أكبر (titleLarge) وأثقل، أيام الأسبوع أعلى لوناً ووزناً
 * (labelMedium بلون الثيم الأساسي)، أرقام الأيام أكبر (bodyMedium)
 * وبأسطرٍ أعلى، دائرة اليوم أكبر (٣٢dp) بلونٍ أعمق، وسم العطلة
 * أوضح (١٠sp بأسطر ١٣sp) ولونُ العطل أقوى تبايناً، وقائمةُ الأسماء
 * أسفل الشبكة بلونِ النص الكامل بدل الرمادي.
 */
@Composable
fun CalendarOverlay(hijri: Boolean, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    val scheme = MaterialTheme.colorScheme
    val scrim = remember { MutableInteractionSource() }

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
    val title = remember(gregMonth, hijriOffset) {
        if (hijri) {
            val h = Hijri.of(LocalDate.from(hijriFirst))
            "${h.monthName} ${Hijri.arabicDigits(h.year.toString())} هـ"
        } else {
            GregorianMonthAr.name(gregMonth.monthValue) +
                " " + Hijri.arabicDigits(gregMonth.year.toString())
        }
    }
    val daysInMonth = if (hijri) hijriFirst.lengthOfMonth() else gregMonth.lengthOfMonth()
    // أول اليوم الهجري ميلادياً — خلايا الشبكة كلها تُشتق منه
    // عمود أول اليوم — الأسبوع يبدأ من السبت (السبت=٠..الجمعة=٦)
    val firstCol = if (hijri) {
        colOf(LocalDate.from(hijriFirst).dayOfWeek)
    } else {
        colOf(gregMonth.atDay(1).dayOfWeek)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // **vc50151 — البند ٢**: تعتيمٌ أعلى (٠٫٥ ← ٠٫٧٥) خلف الضباب
            // فتقف اللوحة على خلفيةٍ موحّدةٍ قاتمةٍ والتباين كله لها
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable(
                interactionSource = scrim,
                indication = null,
                onClick = onDismiss,
            )
            // **vc50152 — البند ٣**: اللوحة تتمركز داخل المساحة الآمنة
            // (Safe Insets) — شريط الحالة والثقب فوقها ومنطقة الإيماءات
            // تحتها لا تلمسها اللوحة أبداً، فلا يلامس عنوانُ الشهرُ
            // أعلى الشاشة ولا تُقص أسماءُ الأعياد أسفلها على الأجهزة
            // عالية الشاشة القصيرة
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Bottom,
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = scheme.surface,
        // **vc50151 — البند ٢**: ظلٌّ رفيعٌ يفصل اللوحة عن الخلفية الضبابية
        shadowElevation = 12.dp,
        modifier = Modifier
            // v1.104 — بلاغ المالك: «كبر حجم صفحه التقويم لعرض كامل
            // النصوص التي فيها بشكل واضح وصحيح لان الاجزاء السفليه من
            // ايقونات الايام التي يكون فيها ايام العطل والاعياد تكون
            // مقطوعه» — العرض ٠٫٩٣←٠٫٩٧ والحشوة ١٦←١٠dp فالصفحة أوسع
            // وأرحب بأقصى ما تحتمله الشاشة
            .fillMaxWidth(0.97f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { /* داخل اللوحة لا تُغلق */ },
            ),
    ) {
        Column(
            Modifier
                .padding(10.dp)
                // والتمرير الرأسي ضمانٌ أن ничегоً لا يُقصّ أبداً لو
                // طال الشهرُ بالأعياد على شاشةٍ قصيرة
                .verticalScroll(rememberScrollState()),
        ) {
                // الترويسة — السابق والتالي واسم الشهر بينهما (RTL: السابق يميناً)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        onClick = {
                            if (hijri) hijriOffset-- else gregMonth = gregMonth.minusMonths(1)
                        },
                        shape = CircleShape,
                        color = scheme.surfaceVariant,
                    ) {
                        Text(
                            text = "الشهر التالي",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                    Text(
                        // **vc50151 — البند ٢** — عنوان الشهر أكبر وأثقل
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = {
                            if (hijri) hijriOffset++ else gregMonth = gregMonth.plusMonths(1)
                        },
                        shape = CircleShape,
                        color = scheme.surfaceVariant,
                    ) {
                        Text(
                            text = "الشهر السابق",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                // أيام الأسبوع — من السبت إلى الجمعة
                Row(Modifier.fillMaxWidth()) {
                    WeekdayAr.forEach { w ->
                        Text(
                            text = w,
                            // **vc50151 — البند ٢** — أيام الأسبوع أوضح:
                            // خطٌّ أكبر ووزنٌ أثقل ولونُ الثيم الأساسي
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                // الشبكة — اليوم بنقطةٍ سائلةٍ والعيد بنقطةٍ ملونة تحته
                val weeks = (firstCol + daysInMonth + 6) / 7
                var day = 1 - firstCol
                repeat(weeks) {
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) {
                            val d = day++
                            Box(
                                contentAlignment = Alignment.Center,
                                // v1.104 — ارتفاع البطاقة ٤٦←٦٢dp كي يستوعب
                                // وسمَ العُطلَ والعيد كاملاً بلا قصٍّ —
                                // «كبرها الى اقصى حد ممكن لعرض كل النصوص»
                                // **vc50152 — البند ٣** — ٦٢←٦٨dp لثلاثة
                                // أسطرٍ من اسم العُطل بلا أي قصٍّ
                                modifier = Modifier.weight(1f).height(68.dp),
                            ) {
                                if (d in 1..daysInMonth) {
                                    val cellDate: LocalDate = if (hijri) {
                                        LocalDate.from(hijriFirst).plusDays((d - 1).toLong())
                                    } else {
                                        gregMonth.atDay(d)
                                    }
                                    val isToday = cellDate == today
                                    val holiday = holidays.firstOrNull { it.first == d }
                                    // **v1.96 — بلاغ المالك: «انا عايز التقويم
                                    // الميلادي يكون بيعرض ايام رمضان و كل ايام
                                    // العطل داخل بطاقه اليوم نفسها و كذالك
                                    // التاريخ الهجري داخل بطاقه اليوم يتم عرض
                                    // التاريخ الموافق له في التاريخ الميلادي»**
                                    // — وسمٌ صغيرٌ داخل بطاقة اليوم: اسم العطل
                                    // أو يوم رمضان بالهجري في الميلادي، واليوم
                                    // الميلادي الموافق تحت كل يومٍ في الهجري
                                    val ramadanDay: Int? = if (!hijri) {
                                        val hd = HijrahDate.from(cellDate)
                                        if (hd.get(ChronoField.MONTH_OF_YEAR) == 9) {
                                            hd.get(ChronoField.DAY_OF_MONTH)
                                        } else {
                                            null
                                        }
                                    } else {
                                        null
                                    }
                                    val gregLabel: String? = if (hijri) {
                                        Hijri.arabicDigits(cellDate.dayOfMonth.toString())
                                    } else {
                                        null
                                    }
                                    if (isToday) {
                                        // **vc50151 — البند ٢** — دائرة اليوم أكبر
                                        Box(
                                            Modifier
                                                .size(32.dp)
                                                .background(scheme.primaryContainer, CircleShape),
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = Hijri.arabicDigits(d.toString()),
                                            // **vc50151 — البند ٢** — أرقام الأيام أكبر
                                            // **vc50152 — البند ٣** — أكبرُ وأوضحُ بعدّ:
                                            // ١٤sp ← ١٦sp (titleMedium) بأسطرٍ أرحب
                                            // ووزنٌ متوسطٌ للأيام العادية فالرقم
                                            // أقربَ للعين في الثيمين
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = when {
                                                isToday || holiday != null -> FontWeight.Bold
                                                else -> FontWeight.Medium
                                            },
                                            color = when {
                                                isToday -> scheme.onPrimaryContainer
                                                holiday != null -> scheme.tertiary
                                                else -> scheme.onSurface
                                            },
                                        )
                                        // الوسم الصغير داخل البطاقة — العطل أولاً
                                        // ثم أيام رمضان ثم الميلادي الموافق في الهجري
                                        val smallLabel: String? = when {
                                            holiday != null -> HolidayShort[holiday.second] ?: holiday.second
                                            ramadanDay != null ->
                                                "رمضان " + Hijri.arabicDigits(ramadanDay.toString())
                                            else -> gregLabel
                                        }
                                        if (smallLabel != null) {
                                            Text(
                                                text = smallLabel,
                                                // v1.104 — الوسم أوضح وأكبر (٧←٩sp)
                                                // ويسمح بسطرين فاسمُ العُطلِ
                                                // الطويل يظهر كاملاً لا مقطوعاً
                                                // **vc50151 — البند ٢** — أوضح بعدّ:
                                                // ١٠sp بأسطرٍ ١٣sp ووزنٌ أثقل للعطل
                                                // **vc50152 — البند ٣** — ثلاثةُ أسطرٍ
                                                // بدل سطرين — «رأس السنة هـ» وأمثالها
                                                // تظهر كاملةً لا «رأس ال…» مقطوعةً
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 10.sp,
                                                    lineHeight = 13.sp,
                                                ),
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (holiday != null) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                                color = when {
                                                    holiday != null -> scheme.tertiary
                                                    ramadanDay != null -> scheme.primary
                                                    else -> scheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 1.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // العطل والأعياد هذا الشهر — أسماؤها تحت الشبكة
                if (holidays.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp)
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
                                    text = "${Hijri.arabicDigits(d.toString())} — $name",
                                    // **vc50151 — البند ٢** — قائمة الأسماء بلونِ النص
                                    // الكامل بدل الرمادي فتقرأ بوضوح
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
    }
}

/** أسماء العطل المختصرة لوسم بطاقة اليوم — تكتمل في القائمة تحت الشبكة */
private val HolidayShort = mapOf(
    "رأس السنة الميلادية" to "رأس السنة",
    "عيد الميلاد الشرقي" to "الميلاد الشرقي",
    "عيد الشرطة" to "الشرطة",
    "عيد القيامة" to "القيامة",
    "شم النسيم" to "شم النسيم",
    "تحرير سيناء" to "تحرير سيناء",
    "عيد العمال" to "العمال",
    "عيد الثورة" to "الثورة",
    "عيد القوات المسلحة" to "القوات المسلحة",
    "رأس السنة الهجرية" to "رأس السنة هـ",
    "المولد النبوي" to "المولد النبوي",
    "عيد الفطر" to "الفطر",
    "عيد الأضحى" to "الأضحى",
)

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

/** أسماء الأسبوع بالعربية من السبت إلى الجمعة */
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
 * المعروفة فلا تاريخٌ مكتوبٌ يَهتِك.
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
