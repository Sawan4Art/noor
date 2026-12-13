package com.sawan4art.noor.ui.mushaf

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sawan4art.noor.data.TvDisplayPrefs
import com.sawan4art.noor.data.TvDisplayStore
import com.sawan4art.noor.ui.theme.CairoFontFamily
import com.sawan4art.noor.ui.tv.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * **v2.1.6 — «عرض التلفاز» بنظام التصميمات الستة المرسومة بالكود**
 * (بلاغ المالك الكامل) — الحاوية تُقفل أفقيةً بوضع Immersive، وتعرض
 * التصميمَ النشط من DataStore بكل طبقاته: خلفيةٌ مرسومة، زخارفٌ
 * معمارية، مؤثراتٌ حيةٌ هادئة، ومساحةُ الآيات المحكومة التي تعرض
 * الآية الحالية فقط بلونٍ واحدٍ بلا تمييز — وشعارُ القناة أعلى اليمين،
 * والشريطُ السفلي بعدّادِ الصلاة القادمة وتمريرِ المواقيت، والقائمة
 * العلوية تخفى ذاتياً بعد ٣ ثوانٍ وتبقى على الهاتف وتخفى أثناء البث.
 */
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
    val tvScope = rememberCoroutineScope()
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
    val prefs by TvDisplayStore.prefs(context).collectAsState(initial = TvDisplayPrefs())
    val design = TvDesigns[prefs.designIndex.coerceIn(0, TvDesigns.lastIndex)]
    val ticker = rememberTvTicker()

    // ===== القائمة العلوية — تُخفى ذاتياً بعد ٣ ثوانٍ =====
    var menuVisible by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(menuVisible) {
        if (menuVisible) {
            delay(3_000)
            menuVisible = false
        }
    }
    var tickerEnabled by rememberSaveable { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
            // Box الخارجي: التصميم+الشريط عمودياً والقائمة فوق الجميع
            // في نطاق BoxScope خالصٍ بلا مستقبلٍ متضارب
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                // ===== التصميم النشط — يملأ المساحة فوق الشريط =====
                Box(
                    Modifier
                        .fillMaxSize()
                        .weight(1f)
                        // ضغطةٌ على أي مكانٍ تُبدّل القائمة العلوية
                        .pointerInput(Unit) {
                            detectTapGestures { menuVisible = !menuVisible }
                        },
                ) {
                    TvScaledStage { scale ->
                        TvDesignRoot(
                            design = design,
                            scale = scale,
                            ayahText = initialAyah?.text ?: "",
                            prefs = prefs,
                        )
                    }

                    // شعار القناة أعلى اليمين — دائماً ظاهرٌ كأي قناةٍ تلفزيونية
                    TvScaledStage { scale ->
                        Box(Modifier.fillMaxSize()) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(scaledDp(14f, scale)),
                            ) {
                                TvChannelBadge(
                                    design = design,
                                    scale = scale,
                                    channelName = prefs.channelName,
                                    channelLogoUri = prefs.channelLogoUri,
                                )
                            }
                        }
                    }
                }

                // ===== الشريط السفلي — العدّاد والمواقيت =====
                if (tickerEnabled) {
                    TvTickerBar(
                        ticker = ticker,
                        scale = 1f,
                        showCountdown = prefs.showCountdown,
                        showPrayerTimes = prefs.showPrayerTimes,
                    )
                }
            }

            // القائمة العلوية — إغلاق/تشغيل/شريط + مبدّل التصميمات الستة
            // فوق الجميع في نطاق BoxScope خالصٍ
            AnimatedVisibility(
                visible = menuVisible,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        TvMenuChip("إغلاق ✕", Color.White, Color(design.gold)) { onClose() }
                        val playLabel = when {
                            hasRealPlayer && playing -> "إيقاف التلاوة ⏸"
                            hasRealPlayer -> "تشغيل التلاوة ▶"
                            else -> "تلاوة الصفحة ▶"
                        }
                        if (hasRealPlayer) {
                            TvMenuChip(playLabel, Color.White, Color(design.gold)) { onPlayPause() }
                        }
                        TvMenuChip(
                            if (tickerEnabled) "إخفاء الشريط" else "إظهار الشريط",
                            Color.White, Color(design.gold),
                        ) { tickerEnabled = !tickerEnabled }
                        Spacer(Modifier.weight(1f))
                        // مبدّل التصميمات الستة — دوائر بألوان كل تصميم
                        TvDesigns.forEachIndexed { i, t ->
                            val selected = i == prefs.designIndex
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 26.dp else 22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(t.skyTop), Color(t.skyBottom)),
                                        ),
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color(t.gold) else Color(t.gold).copy(alpha = 0.5f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        tvScope.launch { TvDisplayStore.saveDesign(context, i) }
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * جذر التصميم الواحد — يفصل الطبقات بالترتيب المطلوب: خلفية، زخارف،
 * مؤثرات، ثم رقعة الآيات فوقها، فشعار القناة.
 */
@Composable
private fun TvDesignRoot(
    design: TvDesignSpec,
    scale: Float,
    ayahText: String,
    prefs: TvDisplayPrefs,
) {
    Box(Modifier.fillMaxSize()) {
        when (prefs.designIndex) {
            0 -> DesignParchment(design, scale, ayahText)
            1 -> DesignMoonlitLanterns(design, scale, ayahText)
            2 -> DesignRoyalCrimson(design, scale, ayahText)
            3 -> DesignEmeraldMihrab(design, scale, ayahText)
            4 -> DesignIndigoVerse(design, scale, ayahText)
            else -> DesignDawnSerenity(design, scale, ayahText)
        }
    }
}

/** حدٌّ الرقعة + توهجٌ ذهبيٌّ ناعمٌ حولها بظلٍّ ملوّنٍ بلون التصميم */
private fun Modifier.androidx_border_glow(
    design: TvDesignSpec,
    borderScale: Float,
    shape: androidx.compose.ui.graphics.Shape,
): Modifier = this
    .shadow(
        elevation = scaledDp(22f, borderScale),
        shape = shape,
        spotColor = Color(design.gold).copy(alpha = 0.65f),
        ambientColor = Color(design.gold).copy(alpha = 0.35f),
    )
    .border(
        width = scaledDp(3.2f, borderScale),
        color = Color(design.stageBorder),
        shape = shape,
    )

// ==================================================================
// ٠) مخطوط الرقّ — مكتبةٌ خشبيةٌ برقٍّ وفانوسٍ ومصحفٍ وريشة
// ==================================================================
@Composable
private fun BoxScope.DesignParchment(design: TvDesignSpec, scale: Float, ayahText: String) {
    val glow = rememberPulse(2600)
    val sway = rememberSway(7000)
    TvBackdrop(design)
    TvBackdropFrame(design, scale)
    Canvas(Modifier.fillMaxSize()) {
        // أرضية المكتب الخشبية
        drawWoodFloor(size.height * 0.80f, Color(0xFF5A3A20), Color(0xFF3A2410))
        // مصحف مغلق يسار + ريشة ومحبرة
        drawClosedMushaf(size.width * 0.16f, size.height * 0.82f, size.width * 0.22f, Color(0xFF2A1A10), Color(design.gold))
        drawQuill(size.width * 0.33f, size.height * 0.84f, size.height * 0.24f, Color(0xFFF3EAD7), Color(0xFF14100C))
    }
    // فانوس نحاسي يمين يتوهج بنبضٍ هادئ
    TvLantern(
        design, Modifier
            .align(Alignment.CenterEnd)
            .padding(end = scaledDp(30f, scale))
            .size(scaledDp(120f, scale), scaledDp(210f, scale)),
        glow = glow,
    )
    SparkleDust(12, Color(design.glow))
    GoldSweep(design, 7600)
    // رقعة الرقّ الورقية
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize(0.78f)
                .padding(horizontal = scaledDp(130f, scale), vertical = scaledDp(70f, scale))
                .background(Color(design.stageColor), ParchmentStageShape)
                .androidx_border_glow(design, scale, ParchmentStageShape)
                .drawBehind {
                    // ظلٌّ دافئٌ داخل حواف الرقّ
                    drawRoundRect(
                        Color(0xFFB98A4A).copy(alpha = 0.16f),
                        style = Stroke(width = 26f),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            TvAyahStage(
                design, scale, ayahText,
                Modifier.fillMaxSize().padding(scaledDp(20f, scale)),
            )
        }
    }
}

// ==================================================================
// ١) ليلة الفانوس — قمرٌ ومسجدٌ أبيضٌ وشلالٌ وزهورٌ وفوانيسٌ معلقة
// ==================================================================
@Composable
private fun BoxScope.DesignMoonlitLanterns(design: TvDesignSpec, scale: Float, ayahText: String) {
    val sway = rememberSway(6200)
    val glow = rememberPulse(2400)
    TvBackdrop(design)
    TwinklingStars(30, design.gold)
    DriftingClouds(4, 46000, 0xFF9FB4D8)
    Canvas(Modifier.fillMaxSize()) {
        // القمر الكامل المتوهج يمين أعلى
        drawMoon(Offset(size.width * 0.82f, size.height * 0.16f), size.width * 0.055f, Color(0xFFFDF6E0), false, Color(design.glow))
        // المسجد الأبيض المضاء خلف الرقعة
        drawMasjidSilhouette(
            size.height * 0.52f, size.width * 0.52f,
            Color(0xFF243B6B), Color(design.glow).copy(alpha = 0.75f),
        )
        // نخلتان يتمايلان على الطرفين
        drawPalm(size.width * 0.06f, size.height * 0.62f, size.height * 0.30f, Color(0xFF123055), sway * 0.05f)
        drawPalm(size.width * 0.95f, size.height * 0.60f, size.height * 0.26f, Color(0xFF123055), -sway * 0.05f)
        // النهر والشلال أسفل
        drawWaterBody(size.height * 0.84f, Color(0xFF0A1B3C), Color(0xFF3C5E8F))
        val wx = size.width * 0.80f
        for (i in 0 until 5) {
            drawRect(
                Color(0xFFDDEBF5).copy(alpha = 0.5f),
                topLeft = Offset(wx + i * size.width * 0.020f, size.height * 0.80f),
                size = Size(size.width * 0.009f, size.height * 0.045f),
            )
        }
    }
    WaterShimmer(design, 0.84f)
    // فانوسان معلقان متوهجان على الطرفين
    TvLantern(design, Modifier.align(Alignment.CenterStart).padding(start = scaledDp(24f, scale)).size(scaledDp(90f, scale), scaledDp(170f, scale)), glow = glow)
    TvLantern(design, Modifier.align(Alignment.CenterEnd).padding(end = scaledDp(24f, scale)).size(scaledDp(90f, scale), scaledDp(170f, scale)), glow = 1f - glow)
    GoldSweep(design, 6800)
    // الرقعة العاجية الكبيرة بأركانها المقوسة
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = scaledDp(150f, scale), vertical = scaledDp(64f, scale))
                .background(Color(design.stageColor), ScallopedStageShape)
                .androidx_border_glow(design, scale, ScallopedStageShape),
            contentAlignment = Alignment.Center,
        ) {
            TvAyahStage(
                design, scale, ayahText,
                Modifier.fillMaxSize().padding(scaledDp(22f, scale)),
            )
        }
    }
    // زهور وردية بالزوايا تتمايل بخفةٍ
    TvRoses(design, Modifier.align(Alignment.BottomStart).size(scaledDp(120f, scale), scaledDp(90f, scale)), sway)
    TvRoses(design, Modifier.align(Alignment.BottomEnd).size(scaledDp(120f, scale), scaledDp(90f, scale)), -sway)
}

// ==================================================================
// ٢) المخمل الملكي — ستائرٌ حمراء وإطارٌ أرابيسكٌ وفوانيسٌ وورود
// ==================================================================
@Composable
private fun BoxScope.DesignRoyalCrimson(design: TvDesignSpec, scale: Float, ayahText: String) {
    val sway = rememberSway(5800)
    val glow = rememberPulse(2700)
    TvBackdrop(design)
    Canvas(Modifier.fillMaxSize()) {
        drawDamaskPattern(Color(design.gold), 0.06f)
        // أفق مسجدٍ حمراءً باهتاً أسفل الرقعة
        drawMasjidSilhouette(size.height * 0.70f, size.width * 0.50f, Color(0xFFB23A48).copy(alpha = 0.5f), null)
        // أرضية رخامية لامعة
        drawRect(Color(0xFF6B0F1C), topLeft = Offset(0f, size.height * 0.78f), size = Size(size.width, size.height * 0.22f))
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)),
            topLeft = Offset(0f, size.height * 0.78f), size = Size(size.width, size.height * 0.10f),
        )
        // مصحف على حاملٍ يمين الزاوية
        drawOpenMushahif(size.width * 0.13f, size.height * 0.86f, size.width * 0.17f, Color(0xFF5A0812), Color(0xFFF6EDD8), Color(design.gold))
    }
    TvCurtains(design)
    TvCornerArabesque(design, 0)
    TvCornerArabesque(design, 1)
    TvCornerArabesque(design, 2)
    TvCornerArabesque(design, 3)
    TvLantern(design, Modifier.align(Alignment.CenterStart).padding(start = scaledDp(30f, scale)).size(scaledDp(100f, scale), scaledDp(190f, scale)), glow = glow)
    TvLantern(design, Modifier.align(Alignment.CenterEnd).padding(end = scaledDp(30f, scale)).size(scaledDp(100f, scale), scaledDp(190f, scale)), glow = 1f - glow)
    TvRoses(design, Modifier.align(Alignment.BottomStart).size(scaledDp(140f, scale), scaledDp(110f, scale)), sway)
    TvRoses(design, Modifier.align(Alignment.BottomEnd).size(scaledDp(140f, scale), scaledDp(110f, scale)), -sway)
    SparkleDust(12, Color(design.glow))
    GoldSweep(design, 7000)
    // الرقعة المخملية الأغمق بحدٍّ ذهبيٍّ متوهج
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = scaledDp(160f, scale), vertical = scaledDp(70f, scale))
                .background(Color(design.stageColor), ScallopedStageShape)
                .androidx_border_glow(design, scale, ScallopedStageShape),
            contentAlignment = Alignment.Center,
        ) {
            TvAyahStage(
                design, scale, ayahText,
                Modifier.fillMaxSize().padding(scaledDp(22f, scale)),
            )
        }
    }
}

// ==================================================================
// ٣) المحراب الزمردي — إطارٌ ذهبيٌ كبيرٌ ومساحةٌ خضراءٌ ومسجدٌ مضيء
// ==================================================================
@Composable
private fun BoxScope.DesignEmeraldMihrab(design: TvDesignSpec, scale: Float, ayahText: String) {
    val sway = rememberSway(6600)
    val glow = rememberPulse(3000)
    TvBackdrop(design)
    TwinklingStars(22, design.gold)
    Canvas(Modifier.fillMaxSize()) {
        // هلالٌ ليليٌّ ومسجدٌ أخضرٌ مضيءٌ أعلى الخلفية
        drawMoon(Offset(size.width * 0.78f, size.height * 0.12f), size.width * 0.035f, Color(0xFFF7EFD4), false, Color(design.glow))
        drawMasjidSilhouette(size.height * 0.34f, size.width * 0.56f, Color(0xFF0E4630), Color(design.glow).copy(alpha = 0.7f))
        // نخيلٌ على الطرفين فوق خط الأرض
        drawPalm(size.width * 0.09f, size.height * 0.36f, size.height * 0.16f, Color(0xFF0A3221), sway * 0.04f)
        drawPalm(size.width * 0.92f, size.height * 0.35f, size.height * 0.15f, Color(0xFF0A3221), -sway * 0.04f)
        // سجادةٌ خضراءٌ بأقواسٍ ذهبيةٍ أسفل
        drawPrayerCarpet(size.width * 0.5f, size.height * 0.88f, size.width * 0.55f, size.height * 0.12f, Color(0xFF0E3F29), Color(design.gold))
        // نبتةٌ يمين الزاوية السفلى
        drawPottedPlant(size.width * 0.90f, size.height * 0.94f, size.height * 0.16f, Color(0xFF2E7D46), Color(0xFFB98A4A), Color(design.gold), sway)
        // مصحفٌ مفتوحٌ يسار الأسفل
        drawOpenMushahif(size.width * 0.12f, size.height * 0.94f, size.width * 0.16f, Color(0xFF5A3A18), Color(0xFFF6EDD8), Color(design.gold))
    }
    // فانوسان عموديان طويلان على الجانبين
    TvLantern(design, Modifier.align(Alignment.CenterStart).padding(start = scaledDp(22f, scale)).size(scaledDp(110f, scale), scaledDp(260f, scale)), glow = glow)
    TvLantern(design, Modifier.align(Alignment.CenterEnd).padding(end = scaledDp(22f, scale)).size(scaledDp(110f, scale), scaledDp(260f, scale)), glow = 1f - glow)
    EmberFall(design)
    GoldSweep(design, 7200)
    // الرقعة الزمردية الداكنة بشكل المحراب بحدٍّ ذهبيٍّ سميك
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = scaledDp(165f, scale), vertical = scaledDp(58f, scale))
                .background(Color(design.stageColor), MihrabStageShape)
                .androidx_border_glow(design, scale, MihrabStageShape),
            contentAlignment = Alignment.Center,
        ) {
            TvAyahStage(
                design, scale, ayahText,
                Modifier.fillMaxSize().padding(scaledDp(24f, scale)),
            )
        }
    }
}

// ==================================================================
// ٤) المدّ النيلي — ماندالاٌ ذهبيةٌ ومسجدٌ بخطٍّ ذهبيٍّ وشريطُ الآيات
// ==================================================================
@Composable
private fun BoxScope.DesignIndigoVerse(design: TvDesignSpec, scale: Float, ayahText: String) {
    TvBackdrop(design)
    Canvas(Modifier.fillMaxSize()) {
        drawIndigoPattern(Color(design.gold))
        // ماندالا ذهبية يسار الوسط (خلف الرقعة)
        drawMandala(Offset(size.width * 0.20f, size.height * 0.30f), size.width * 0.11f, Color(design.gold), 0.55f)
        drawMandala(Offset(size.width * 0.20f, size.height * 0.30f), size.width * 0.075f, Color(0xFFE8A85C), 0.45f)
        // مسجدٌ بخطٍّ ذهبيٍّ يمين الوسط مع نجومه
        drawMasjidSilhouette(size.height * 0.26f, size.width * 0.34f, Color(design.gold).copy(alpha = 0.55f), null)
        for (i in 0 until 12) {
            val fx = ((i * 137) % 991) / 991f * 0.34f + 0.58f
            val fy = ((i * 71) % 613) / 613f * 0.20f + 0.03f
            drawCircle(Color(design.glow).copy(alpha = 0.6f), size.width * 0.0022f, Offset(fx * size.width, fy * size.height))
        }
        // هلالٌ صغيرٌ أعلى يمين
        drawMoon(Offset(size.width * 0.86f, size.height * 0.10f), size.width * 0.028f, Color(design.gold).copy(alpha = 0.85f), false, Color(design.glow))
        // مصحفٌ مفتوحٌ يسار الأسفل
        drawOpenMushahif(size.width * 0.14f, size.height * 0.96f, size.width * 0.17f, Color(0xFF0D1830), Color(0xFFF6EDD8), Color(design.gold))
    }
    SparkleDust(14, Color(design.glow))
    GoldSweep(design, 6200)
    // شريط الآيات الأوسط بنيلٍ أغمق
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.44f)
                .background(Color(design.stageColor), BandStageShapeSafe)
                .androidx_border_glow(design, scale, BandStageShapeSafe),
            contentAlignment = Alignment.Center,
        ) {
            TvAyahStage(
                design, scale, ayahText,
                Modifier.fillMaxSize().padding(scaledDp(18f, scale)),
            )
        }
    }
}

private val BandStageShapeSafe = RoundedCornerShape(28)

// ==================================================================
// ٥) سِدرَة الفجر — شمسٌ ساطعةٌ وسحبٌ ورديةٌ وبتلاتٌ تتناثر
// ==================================================================
@Composable
private fun BoxScope.DesignDawnSerenity(design: TvDesignSpec, scale: Float, ayahText: String) {
    val sway = rememberSway(7000)
    val glow = rememberPulse(4200)
    TvBackdrop(design)
    DriftingClouds(5, 38000, 0xFFF2C9A8)
    Canvas(Modifier.fillMaxSize()) {
        // شمس الفجر المنخفضة بأشعتها — تلمع بنبضٍ بطيء
        drawDawnSun(
            Offset(size.width * 0.72f, size.height * 0.24f),
            size.width * 0.045f,
            Color(0xFFFFE9B8).copy(alpha = 0.85f + glow * 0.15f),
            Color(0xFFFFC97A),
        )
        // مسجدٌ ظلّيٌّ أسفل الخلفية
        drawMasjidSilhouette(size.height * 0.62f, size.width * 0.58f, Color(0xFF5A3A55).copy(alpha = 0.55f), Color(design.gold).copy(alpha = 0.4f))
        // نخيلٌ يتمايل
        drawPalm(size.width * 0.07f, size.height * 0.64f, size.height * 0.24f, Color(0xFF4A3358), sway * 0.05f)
        drawPalm(size.width * 0.94f, size.height * 0.66f, size.height * 0.20f, Color(0xFF4A3358), -sway * 0.05f)
        // أرضيةٌ رخاميةٌ دافئةٌ تلمع
        drawRect(Color(0xFFD9B48F), topLeft = Offset(0f, size.height * 0.80f), size = Size(size.width, size.height * 0.20f))
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)),
            topLeft = Offset(0f, size.height * 0.80f), size = Size(size.width, size.height * 0.08f),
        )
    }
    PetalDrift(12, Color(0xFFF0A8B8))
    GoldSweep(design, 7800)
    SparkleDust(10, Color(design.glow))
    // الرقعة البيضاء الفاتحة
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = scaledDp(150f, scale), vertical = scaledDp(64f, scale))
                .background(Color(design.stageColor), ParchmentStageShape)
                .androidx_border_glow(design, scale, ParchmentStageShape),
            contentAlignment = Alignment.Center,
        ) {
            TvAyahStage(
                design, scale, ayahText,
                Modifier.fillMaxSize().padding(scaledDp(20f, scale)),
            )
        }
    }
}

/** رقاقة القائمة العلوية — حدٌّ بلون التصميم ونصٌّ أبيض */
@Composable
private fun TvMenuChip(text: String, color: Color, accent: Color, onClick: () -> Unit) {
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
            fontFamily = CairoFontFamily,
            color = color,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
