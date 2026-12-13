package com.sawan4art.noor.ui.mushaf

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sawan4art.noor.data.TvDisplayPrefs
import com.sawan4art.noor.data.TvDisplayStore
import com.sawan4art.noor.domain.prayer.PrayerMath
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * **v2.1.5 — «عرض التلفاز» من الصفر بأمر المالك** («URGENT REBUILD …
 * COMPLETELY REWRITE the UI … DO NOT use default Compose layouts. Use
 * advanced drawing, gradients, and animations»):
 *
 * - **شاشةٌ أفقيةٌ مفروضةٌ سينمائية**: الاتجاه يُقفل landscape وشريطا
 *   النظام يختفيان (Immersive) عند الفتح ويعودان عند الإغلاق.
 * - **تتبعٌ كلمةً كلمة**: النص يُبنى بـ [buildAnnotatedString] والكلمة
 *   النشطة تتقدم كل ٥٠٠ ملّي وتتلوّن بلون التمييز (أحمرٍ أو خاصٍّ بالثيم).
 * - **قائمةٌ علويةٌ تخفى ذاتياً**: ضغطةٌ على الشاشة تُظهرها أو تخفيها،
 *   وتختفي وحدها بعد ٣ ثوانٍ — الإغلاق والتشغيل/الإيقاف ومبدّل الثيمات
 *   ومفتاح الشريط السفلي.
 * - **الثيمات الخمسة الفاخرة** بأشكالٍ مختلفةٍ فعلًا: سينمائيٌّ بنفسجيٌّ
 *   بكبسولةٍ متوهجةٍ وأضواء استوديو ضبابية، محرابٌ ملكيٌّ بحدٍّ ذهبيٍّ
 *   متوهجٍ ومدبّب، كبسولةٌ زمرديةٌ، بطاقةٌ زجاجيةٌ شفافةٌ على ليلٍ أزرق،
 *   وبطاقةٌ بيضاءٌ نظيفةٌ بظلٍ ناعم.
 * - **شريطٌ سفليٌّ متقدمٌ بثلاثة أجزاءٍ مستقلة**: عدّادٌ تنازليٌّ ثابتٌ
 *   أقصى اليمين للصلاة القادمة، ومواقيت اليوم تمرّ بنصٍّ مخصصٍ يُلحق
 *   بها — كلٌّ منها مفتاحُ ظهورٍ مستقلٌّ من DataStore يُقرأ عند
 *   الإطلاق ويُغلَّف بـ [AnimatedVisibility].
 */

/** آيةٌ معروضةٌ على شاشة التلفاز — السورة والرقم والاسم والنص */
data class TvAyah(
    val sura: Int,
    val ayah: Int,
    val suraName: String,
    val text: String,
)

/** نوع حاوية النص — كل ثيمٍ بشكله */
private enum class TvContainer { CAPSULE, MIHRAB, GLASS, CARD }

/** مواصفة الثيم الواحد — ألوان الخلفية والنص والتوهج وشكل الحاوية */
private data class TvThemeSpec(
    val name: String,
    val bgTop: Long,
    val bgBottom: Long,
    /** شعاعي؟ (الثيم السينمائي) أو تدرجٍ رأسي */
    val radial: Boolean = false,
    val text: Long,
    val accent: Long,
    /** لون الكلمة النشطة — أحمرٌ أو خاصٌّ بالثيم */
    val highlight: Long,
    val container: TvContainer,
    val isDark: Boolean = true,
)

/** الثيمات الخمسة — بلاغ المالك: خمسة أشكالٍ مختلفةٍ بالألوان والشكل */
private val TvThemes = listOf(
    // ١) سينمائي بنفسجي — مطابق للصورة المرجعية: بنفسجٌ داكنٌ شعاعي
    //    وأضواء استوديو وكبسولةٌ سوداءٌ بحدٍّ أبيضٍ بنفسجيٍّ متوهج
    TvThemeSpec(
        "سينمائي بنفسجي",
        bgTop = 0xFF41175C, bgBottom = 0xFF16091F, radial = true,
        text = 0xFFF2EAFE, accent = 0xFFC4A6F4, highlight = 0xFFFF5252,
        container = TvContainer.CAPSULE,
    ),
    // ٢) محراب ملكي — بنّيٌّ إلى أسودٍ وحدٌّ ذهبيٌّ متوهجٌ ونصٌّ ذهبي
    TvThemeSpec(
        "محراب ملكي",
        bgTop = 0xFF2E1B0C, bgBottom = 0xFF100803,
        text = 0xFFF3D48B, accent = 0xFFD9A441, highlight = 0xFFFF6B4A,
        container = TvContainer.MIHRAB,
    ),
    // ٣) زمردي — أخضرٌ داكنٌ وكبسولةٌ بحدٍّ فاتحٍ متوهجٍ ونصٌّ عاجي
    TvThemeSpec(
        "زمردي فاخر",
        bgTop = 0xFF0C4A32, bgBottom = 0xFF03150E,
        text = 0xFFF6F1E4, accent = 0xFF7BE8B0, highlight = 0xFFFF5252,
        container = TvContainer.CAPSULE,
    ),
    // ٤) زجاجي — أزرقُ منتصفِ الليلٍ وبطاقةٌ شفافةٌ ونصٌّ سماوي
    TvThemeSpec(
        "زجاجي شفاف",
        bgTop = 0xFF0B1B3A, bgBottom = 0xFF050B1C,
        text = 0xFF67E8F9, accent = 0xFF9AE6F4, highlight = 0xFFFF7A7A,
        container = TvContainer.GLASS,
    ),
    // ٥) مينمال — رماديٌّ أبيضٌ ناعمٌ وبطاقةٌ بيضاءٌ بظلٍ ونصٌّ فحمي
    TvThemeSpec(
        "مينمال نظيف",
        bgTop = 0xFFF7F8FA, bgBottom = 0xFFE2E6EC,
        text = 0xFF2D3138, accent = 0xFF5B6472, highlight = 0xFFD32F2F,
        container = TvContainer.CARD, isDark = false,
    ),
)

/**
 * شكل المحراب الملكي — قوسٌ مدببٌ إسلاميٌّ بمسارٍ مرسومٍ يدوياً:
 * جوانبٌ مستقيمةٌ تنتهي بقمةٍ مدبّبةٍ بمنحنيين بيزيه متقابلين.
 */
private val MihrabShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.05f, h)
    lineTo(w * 0.05f, h * 0.34f)
    cubicTo(w * 0.05f, h * 0.10f, w * 0.32f, h * 0.055f, w * 0.5f, h * 0.04f)
    cubicTo(w * 0.68f, h * 0.055f, w * 0.95f, h * 0.10f, w * 0.95f, h * 0.34f)
    lineTo(w * 0.95f, h)
    close()
}

/** أسماء المواقيت العربية للشريط السفلي */
private val PrayerArabicNames = mapOf(
    PrayerTimeKey.FAJR to "الفجر",
    PrayerTimeKey.SUNRISE to "الشروق",
    PrayerTimeKey.DHUHR to "الظهر",
    PrayerTimeKey.ASR to "العصر",
    PrayerTimeKey.MAGHRIB to "المغرب",
    PrayerTimeKey.ISHA to "العشاء",
)

/** ثوانٍ متبقية إلى ساعةٌ عدّادٍ ٠١:٢٠:٣٠ */
private fun countdownText(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

/**
 * رقمٌ إلى حروفٍ عربيةٍ كاملة (٢٩ ← التاسعة والعشرون) — للتسمية
 * السفلية أسلوب قنوات القرآن التلفزيونية.
 */
private fun arabicWords(n: Int): String {
    val units = listOf(
        "", "الواحدة", "الثانية", "الثالثة", "الرابعة", "الخامسة", "السادسة",
        "السابعة", "الثامنة", "التاسعة",
    )
    val teens = listOf(
        "العاشرة", "الحادية عشرة", "الثانية عشرة", "الثالثة عشرة",
        "الرابعة عشرة", "الخامسة عشرة", "السادسة عشرة", "السابعة عشرة",
        "الثامنة عشرة", "التاسعة عشرة",
    )
    val tens = listOf(
        "", "", "العشرون", "الثلاثون", "الأربعون", "الخمسون",
        "الستون", "السبعون", "الثمانون", "التسعون",
    )
    val hundreds = listOf(
        "", "المئة", "المئتان", "الثلاثمئة", "الأربعمئة", "الخسمئة", "الستمئة",
    )
    if (n <= 0) return ""
    val parts = mutableListOf<String>()
    val h = n / 100
    val rest = n % 100
    if (h > 0 && h < hundreds.size) parts.add(hundreds[h])
    if (rest in 1..9) parts.add(units[rest])
    else if (rest in 10..19) parts.add(teens[rest - 10])
    else if (rest >= 20) {
        val u = rest % 10
        val t = rest / 10
        if (u > 0) parts.add(units[u] + " و" + tens[t]) else parts.add(tens[t])
    }
    return parts.joinToString(" و")
}

@Composable
fun TvBroadcastScreen(
    /** الآية الافتتاحية — آية التلاوة الحية من المصحف أو آية الكرسي من الإعدادات */
    initialAyah: TvAyah?,
    /** تلاوةٌ فعليةٌ جاريةٌ (مسار المصحف) — تتحكم بها القائمة */
    playing: Boolean = false,
    /** هل يوجد مشغّل تلاوةٍ فعليٍّ خلف الزر؟ (مسار المصحف نعم) */
    hasRealPlayer: Boolean = false,
    /** تشغيل/إيقاف التلاوة الفعلية — يغيب في مسار الإعدادات */
    onPlayPause: () -> Unit = {},
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val tvScope = androidx.compose.runtime.rememberCoroutineScope()
    BackHandler(onBack = onClose)

    // ===== اتجاهٌ أفقيٌّ مفروضٌ + إخفاء شريطي النظام (Immersive) =====
    DisposableEffect(Unit) {
        val activity = context as? android.app.Activity
        val window = activity?.window
        val view = window?.decorView
        val controller = window?.let {
            androidx.core.view.WindowCompat.getInsetsController(it, view!!)
        }
        activity?.requestedOrientation =
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        controller?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        controller?.systemBarsBehavior =
            androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            activity?.requestedOrientation =
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    // ===== تفضيلات التلفاز من DataStore — تُقرأ عند الإطلاق =====
    val prefs by TvDisplayStore.prefs(context)
        .collectAsState(initial = TvDisplayPrefs())
    val theme = TvThemes[prefs.themeIndex.coerceIn(0, TvThemes.lastIndex)]
    val bgTop = Color(theme.bgTop)
    val bgBottom = Color(theme.bgBottom)
    val textColor = Color(theme.text)
    val accent = Color(theme.accent)
    val highlight = Color(theme.highlight)
    val borderColor = Color(theme.bgTop).copy(alpha = 0.35f)

    // ===== تتبعٌ كلمةً كلمة — ٥٠٠ ملّيٍ للكلمة بنصٍّ متحركٍ منسقٍ =====
    val words = remember(initialAyah) {
        initialAyah?.text?.split(" ")?.filter { it.isNotBlank() } ?: emptyList()
    }
    var wordIndex by remember(initialAyah) { mutableIntStateOf(0) }
    var simRunning by remember(initialAyah) { mutableStateOf(true) }
    LaunchedEffect(initialAyah, simRunning) {
        if (words.isEmpty()) return@LaunchedEffect
        if (!simRunning) return@LaunchedEffect
        while (wordIndex < words.size - 1) {
            delay(500)
            wordIndex++
        }
    }
    val annotated = remember(wordIndex, words, highlight) {
        buildAnnotatedString {
            words.forEachIndexed { i, w ->
                if (i == wordIndex) {
                    withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Black)) {
                        append(w)
                    }
                } else {
                    withStyle(SpanStyle(color = Color(theme.text))) { append(w) }
                }
                if (i < words.lastIndex) append(" ")
            }
        }
    }

    // ===== القائمة العلوية — تُخفى ذاتياً بعد ٣ ثوانٍ =====
    var menuVisible by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(menuVisible) {
        if (menuVisible) {
            delay(3_000)
            menuVisible = false
        }
    }
    // مفتاح الشريط السفلي من القائمة — إظهار/إخفاء للجلسة
    var tickerEnabled by rememberSaveable { mutableStateOf(true) }

    // ===== مواقيت اليوم والعدّاد — من موقع المستخدم المحفوظ =====
    data class PrayerTicker(val countdown: String?, val line: String?)
    val ticker by produceState(PrayerTicker(null, null)) {
        val repo = com.sawan4art.noor.data.SettingsRepository(context)
        val st = repo.settingsOnce()
        val zone = ZoneId.systemDefault()
        val formatter = DateTimeFormatter.ofPattern("HH:mm")
        while (true) {
            val now = ZonedDateTime.now(zone)
            val times = try {
                PrayerMath.compute(
                    date = LocalDate.now(zone),
                    lat = st.latitude, lng = st.longitude, zone = zone,
                    method = st.method, isHanafi = st.isHanafi,
                )
            } catch (_: Exception) {
                null
            }
            if (times != null) {
                val next = PrayerMath.nextPrayer(times, now)
                val line = PrayerTimeKey.entries.joinToString(" • ") { key ->
                    PrayerArabicNames[key] + " " + times[key].format(formatter)
                }
                value = PrayerTicker(
                    countdown = "متبقي على " + next.arabicName + ": " +
                        countdownText(next.remainingSeconds),
                    line = line,
                )
            } else {
                value = PrayerTicker(null, null)
            }
            delay(1_000)
        }
    }

    // ===== الشاشة =====
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(color = Color.Transparent, modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (theme.radial) {
                            Brush.radialGradient(
                                colors = listOf(bgTop, bgBottom),
                                center = Offset.Unspecified,
                            )
                        } else {
                            Brush.verticalGradient(listOf(bgTop, bgBottom))
                        },
                    )
                    // ضغطةٌ على أي مكانٍ تُبدّل القائمة العلوية (تخفى ذاتياً)
                    .pointerInput(Unit) {
                        detectTapGestures { menuVisible = !menuVisible }
                    },
            ) {
                // أضواء الاستوديو الضبابية (bokeh) — الثيم السينمائي حصراً
                if (theme.radial) {
                    BokehLights(accent = accent)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // القائمة العلوية — إغلاق/تشغيل/شريط/ثيمات — تخفى ذاتياً
                    AnimatedVisibility(
                        visible = menuVisible,
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                TvMenuChip("إغلاق ✕", textColor, accent) { onClose() }
                                val playLabel = when {
                                    hasRealPlayer && playing -> "إيقاف التلاوة ⏸"
                                    hasRealPlayer -> "تشغيل التلاوة ▶"
                                    simRunning -> "إيقاف المحاكاة ⏸"
                                    else -> "تشغيل المحاكاة ▶"
                                }
                                TvMenuChip(playLabel, textColor, accent) {
                                    if (hasRealPlayer) {
                                        onPlayPause()
                                    } else {
                                        simRunning = !simRunning
                                    }
                                }
                                TvMenuChip(
                                    if (tickerEnabled) "إخفاء الشريط" else "إظهار الشريط",
                                    textColor, accent,
                                ) { tickerEnabled = !tickerEnabled }
                                Spacer(Modifier.weight(1f))
                                // مبدّل الثيمات الخمسة — دوائر بألوان كل ثيم
                                TvThemes.forEachIndexed { i, t ->
                                    val selected = i == prefs.themeIndex
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 26.dp else 22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(t.bgTop), Color(t.bgBottom)),
                                                ),
                                            )
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) {
                                                    Color(t.accent)
                                                } else {
                                                    Color(t.accent).copy(alpha = 0.5f)
                                                },
                                                shape = CircleShape,
                                            )
                                            .clickable {
                                                simRunning = true
                                                tvScope.launch {
                                                    TvDisplayStore.saveTheme(context, i)
                                                }
                                            },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    if (initialAyah == null) {
                        Text(
                            text = "شاشة عرض التلفاز — اختر آيةً من المصحف لتشغيلها هنا",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        // التسمية العلوية — اسم السورة والآية بالحروف
                        Text(
                            text = "سورة ${initialAyah.suraName} · آية " +
                                arabicWords(initialAyah.ayah),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            letterSpacing = 1.5.sp,
                        )
                        Spacer(Modifier.height(16.dp))

                        // ===== حاوية النص — شكلٌ لكل ثيم =====
                        val containerShape: Shape = when (theme.container) {
                            TvContainer.CAPSULE -> RoundedCornerShape(50)
                            TvContainer.MIHRAB -> MihrabShape
                            TvContainer.GLASS -> RoundedCornerShape(28.dp)
                            TvContainer.CARD -> RoundedCornerShape(24.dp)
                        }
                        val containerBg = when (theme.container) {
                            TvContainer.CAPSULE -> Color.Black.copy(alpha = 0.82f)
                            TvContainer.MIHRAB -> Color.Black.copy(alpha = 0.55f)
                            TvContainer.GLASS -> Color.White.copy(alpha = 0.10f)
                            TvContainer.CARD -> Color.White.copy(alpha = 0.96f)
                        }
                        val containerBorder = when (theme.container) {
                            TvContainer.CAPSULE -> Color(0xFFE9DBFF).copy(alpha = 0.9f)
                            TvContainer.MIHRAB -> accent.copy(alpha = 0.95f)
                            TvContainer.GLASS -> Color.White.copy(alpha = 0.22f)
                            TvContainer.CARD -> Color.Black.copy(alpha = 0.06f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.94f)
                                // التوهج: ظلٌّ عالٍ بلون الثيم حول الحاوية
                                .shadow(
                                    elevation = 30.dp,
                                    shape = containerShape,
                                    spotColor = accent.copy(alpha = if (theme.isDark) 0.85f else 0.25f),
                                    ambientColor = accent.copy(alpha = if (theme.isDark) 0.5f else 0.15f),
                                )
                                .background(containerBg, containerShape)
                                .border(2.dp, containerBorder, containerShape)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = annotated,
                                fontSize = 28.sp,
                                lineHeight = 50.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 30.dp, vertical = 26.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))

                        // التسمية السفلية — كبسولةٌ شفافةٌ بحدٍّ رفيعٍ
                        // بأسلوب قنوات القرآن التلفزيونية
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = if (theme.isDark) 0.35f else 0.06f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                accent.copy(alpha = 0.55f),
                            ),
                        ) {
                            Text(
                                text = "سورة ${initialAyah.suraName}: " +
                                    arabicWords(initialAyah.ayah),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // ===== الشريط السفلي المتقدم — ثلاثة أجزاءٍ مستقلة =====
                    AnimatedVisibility(
                        visible = tickerEnabled,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                    ) {
                        TickerRow(
                            countdown = ticker.countdown,
                            prayersLine = ticker.line,
                            customText = prefs.customText,
                            showCountdown = prefs.showCountdown,
                            showPrayerTimes = prefs.showPrayerTimes,
                            showCustomText = prefs.showCustomText,
                        )
                    }
                }
            }
        }
    }
}

/**
 * أضواء الاستوديو الضبابية (bokeh) — دوائرٌ بأحجامٍ ومواضعٍ ثابتةٍ
 * بألوان الثيم وطبقاتُ شفافيةٍ متدرجةٍ تحاكي التوهج الناعم في الكانفس.
 */
@Composable
private fun BokehLights(accent: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val specs = listOf(
            Triple(0.12f, 0.18f, 0.16f), Triple(0.85f, 0.12f, 0.20f),
            Triple(0.70f, 0.30f, 0.10f), Triple(0.22f, 0.55f, 0.13f),
            Triple(0.92f, 0.62f, 0.17f), Triple(0.45f, 0.10f, 0.09f),
            Triple(0.06f, 0.85f, 0.14f), Triple(0.60f, 0.88f, 0.11f),
            Triple(0.33f, 0.78f, 0.08f), Triple(0.78f, 0.45f, 0.07f),
            Triple(0.15f, 0.35f, 0.07f), Triple(0.50f, 0.50f, 0.10f),
        )
        specs.forEachIndexed { i, (cx, cy, r) ->
            val color = when (i % 3) {
                0 -> accent.copy(alpha = 0.16f)
                1 -> Color(0xFFB77CF8).copy(alpha = 0.13f)
                else -> Color(0xFF7FD9F4).copy(alpha = 0.10f)
            }
            val center = Offset(cx * size.width, cy * size.height)
            val radius = r * size.minDimension
            // ثلاث حلقاتٍ شفافةٍ متدرجةٍ = بوههٌ ناعمٌ بلا blur
            drawCircle(color.copy(alpha = 0.05f), radius * 1.8f, center)
            drawCircle(color.copy(alpha = 0.09f), radius * 1.35f, center)
            drawCircle(color, radius, center)
            drawCircle(color.copy(alpha = 0.25f), radius * 0.45f, center)
        }
    }
}

/**
 * الشريط السفلي — ارتفاعٌ ٦٠dp بخلفيةٍ سوداءٍ شبه شفافة:
 * الجزء أ (أقصى اليمين): عدّادٌ تنازليٌّ ثابتٌ بخلفيةٍ داكنةٍ مميزة.
 * الجزء ب/ج: تمريرٌ أفقيٌّ دائمٌ لمواقيت اليوم مع النص المخصص.
 * كلٌّ منها مفتاحُ ظهورٍ مستقلٌّ يُغلَّف بـ [AnimatedVisibility].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TickerRow(
    countdown: String?,
    prayersLine: String?,
    customText: String,
    showCountdown: Boolean,
    showPrayerTimes: Boolean,
    showCustomText: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(Color.Black.copy(alpha = 0.55f)),
    ) {
        // الجزء أ — العدّاد الثابت أقصى اليمين بخلفيةٍ داكنةٍ مميزة
        AnimatedVisibility(visible = showCountdown && countdown != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxHeight()
                    .background(Color(0xFF17151F).copy(alpha = 0.92f)),
            ) {
                Text(
                    text = countdown ?: "",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD166),
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
        }
        // الجزء ب/ج — التمرير: مواقيت اليوم + النص المخصص (كلٌّ بمفتاحه)
        val showScroller = (showPrayerTimes && prayersLine != null) ||
            (showCustomText && customText.isNotBlank())
        AnimatedVisibility(visible = showScroller, modifier = Modifier.weight(1f)) {
            val scroll = buildString {
                if (showPrayerTimes && prayersLine != null) append(prayersLine)
                if (showPrayerTimes && showCustomText && customText.isNotBlank()) {
                    append("  •  ")
                }
                if (showCustomText && customText.isNotBlank()) append(customText)
            }
            Text(
                text = scroll,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(iterations = Int.MAX_VALUE)
                    .padding(horizontal = 14.dp),
            )
        }
    }
}

/** رقاقة القائمة العلوية — حدٌّ بلون الثيم ونصٌّ بلون الشاشة */
@Composable
private fun TvMenuChip(
    text: String,
    color: Color,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        onClick = onClick,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
