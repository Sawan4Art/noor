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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.data.TvDisplayPrefs
import com.sawan4art.noor.data.TvDisplayStore
import com.sawan4art.noor.ui.theme.CairoFontFamily
import com.sawan4art.noor.ui.tv.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * **v2.1.7 — حاوية «عرض التلفاز» داخل النشاط الأفقي المستقل**
 * ([TvDisplayActivity]) — إصلاح جذر بلاغ المالك «كل الأشكال مرحّلة يمين
 * وغير متزنة»: العرض كان Dialogاً فوق نافذة المصحف العمودية فيُقاس
 * بعرضها وينزاح الرسم، والآن الحاوية تُستضاف في نشاطٍ خاص مقفلٍ أفقياً
 * من البيان قبل أول إطار فتمتلئ الرسومات الشاشة كلها ومنتصفها حقيقي.
 *
 * - **التصميمات الستة** مرسومة بالكود بطبقاتها (خلفية/زخارف/مؤثرات/رقعة)
 *   ورقع الآيات **بنسب ملءٍ متمركزة** (fillMaxWidth/Height من المركز)
 *   فتبقى في منتصف الشاشة على أي حجمٍ من الهاتف الصغير إلى 4K.
 * - **القائمة العلوية** المصغرة: إغلاق وتشغيل وإظهار/إخفاء الشريط فقط —
 *   **أُزيل مبدّل التصميمات منها بأمر المالك** ولم يبقِ تغيير الشكل إلا
 *   من قسم الإعدادات.
 * - الشريط السفلي بعدّاد الصلاة القادمة ولفات المواقيت المتحركة،
 *   وشعار القناة دائرةً فوقها الاسم بأقصى حافةٍ علياٍ يمينٍ بلا إطار.
 */
@Composable
fun TvBroadcastScreen(
    /** الآية الافتتاحية — آية التلاوة الحية أو آية الكرسي المجهزة */
    initialAyah: TvAyah?,
    /** تلاوةٌ فعليةٌ جاريةٌ (مسار مشغّل المصحف) */
    playing: Boolean = false,
    /** هل يوجد مشغّل تلاوةٍ فعليٍّ خلف الزر؟ */
    hasRealPlayer: Boolean = false,
    /** تشغيل/إيقاف التلاوة الفعلية */
    onPlayPause: () -> Unit = {},
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    // **v2.1.9 — حالة زر البث** بعرض التلفاز
    var castOn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // **v2.4.0 — تحذير الخيار السلكي قبل التفعيل** (حزمة البث: «إن
    // أردت الإبقاء على بث الشاشة فليكن خيارًا منفصلًا ثانويًا مع
    // تحذير واضح»)
    var wireWarning by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val tvScope = rememberCoroutineScope()
    BackHandler(onBack = onClose)

    // إخفاء شريطي النظام Immersive — النشاط أفقيٌّ من البيان أصلاً
    LaunchedEffect(Unit) {
        val window = (context as? android.app.Activity)?.window ?: return@LaunchedEffect
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
        controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    // الآية الحية من مشغّل المصحف عندما توجد تلاوة فعلية، وإلا الافتتاحية
    val liveAyah = if (TvLiveAyah.hasRealPlayer) TvLiveAyah.ayah else initialAyah
    val livePlaying = if (TvLiveAyah.hasRealPlayer) TvLiveAyah.playing else playing
    val liveHasPlayer = TvLiveAyah.hasRealPlayer || hasRealPlayer

    // **v2.4.0 — إبقاء الشاشة مضاءة تلقائيًا** (حزمة الشاشة): شاشة
    // التلفاز KeepOn = التلاوة عاملةٌ × الشاشة نشطة — بلا زرٍّ يدوي،
    // وعند توقف الصوت (انتهاء/إيقاف/خطأ) تُزال الإبقاء فورًا، وعند
    // مغادرة الشاشة (onDispose) كذلك — بلا WakeLock نهائيًا
    val keepOnView = LocalView.current
    DisposableEffect(livePlaying) {
        keepOnView.keepScreenOn = livePlaying
        onDispose { keepOnView.keepScreenOn = false }
    }

    // تفضيلات التلفاز — التصميم النشط وهوية القناة ومفاتيح الشريط
    val prefs by TvDisplayStore.prefs(context).collectAsState(initial = TvDisplayPrefs())
    val design = TvDesigns[prefs.designIndex.coerceIn(0, TvDesigns.lastIndex)]
    val ticker = rememberTvTicker()

    // القائمة العلوية — تُخفى ذاتياً بعد ٣ ثوانٍ ولا تظهر أثناء المشاهدة
    var menuVisible by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(menuVisible) {
        if (menuVisible) {
            delay(3_000)
            menuVisible = false
        }
    }
    var tickerEnabled by rememberSaveable { mutableStateOf(true) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectTapGestures { menuVisible = !menuVisible }
                    },
            ) {
                TvScaledStage { scale ->
                    TvDesignRoot(
                        design = design,
                        scale = scale,
                        ayahText = liveAyah?.text ?: "",
                        prefs = prefs,
                    )
                }

                // شعار القناة: دائرة الشعار والاسم تحته — أقصى حافةٍ علياٍ يمينٍ بلا إطار
                TvScaledStage { scale ->
                    Box(Modifier.fillMaxSize()) {
                        // **v2.1.9 — الشعار والاسم على اليمين** (بلاغ المالك)
                        Box(
                            Modifier
                                .align(Alignment.TopStart)
                                .padding(
                                    top = scaledDp(10f, scale),
                                    start = scaledDp(14f, scale),
                                ),
                        ) {
                            TvChannelBadge(
                                design = design,
                                scale = scale,
                                channelName = prefs.channelName,
                                channelLogoUri = prefs.channelLogoUri,
                            )
                        }
                        // **v2.4.0 — الخيار السلكي الثانوي** بإعادة تسمية
                        // وتحذير: هذا ليس كرومكاست — عرضٌ سلكيٌّ للشاشة
                        // الثانوية (HDMI/محوّل) يشبه المرآة
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.45f),
                            onClick = {
                                if (castOn) {
                                    castOn = false
                                    TvCastService.stop(context)
                                } else {
                                    wireWarning = true
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(
                                    top = scaledDp(10f, scale),
                                    end = scaledDp(14f, scale),
                                ),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = scaledDp(10f, scale), vertical = scaledDp(6f, scale)),
                            ) {
                                TvBroadcastScreenPlayGlyph(
                                    tint = Color(design.gold),
                                    modifier = Modifier.size(scaledDp(13f, scale)),
                                )
                                Text(
                                    text = if (castOn) "إيقاف العرض الخارجي" else "عرض على شاشة خارجية",
                                    fontSize = scaledSp(10f, scale),
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CairoFontFamily,
                                    color = Color(design.gold),
                                )
                            }
                        }
                    }
                }
            }

            // ===== الشريط السفلي — العدّاد ولفات المواقيت =====
            if (tickerEnabled) {
                TvTickerBar(
                    design = design,
                    ticker = ticker,
                    scale = 1f,
                    showCountdown = prefs.showCountdown,
                    showPrayerTimes = prefs.showPrayerTimes,
                )
            }
        }

        // القائمة العلوية المصغرة — فوق الجميع في نطاق BoxScope خالص
        AnimatedVisibility(
            visible = menuVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    TvMenuChip("إغلاق ✕", Color(design.gold)) { onClose() }
                    if (hasRealPlayer) {
                        TvMenuChip(
                            if (livePlaying) "إيقاف التلاوة" else "تشغيل التلاوة",
                            Color(design.gold),
                        ) { onPlayPause() }
                    }
                    TvMenuChip(
                        if (tickerEnabled) "إخفاء الشريط" else "إظهار الشريط",
                        Color(design.gold),
                    ) { tickerEnabled = !tickerEnabled }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = design.name,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CairoFontFamily,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        }

        // **v2.4.0 — تحذير الخيار السلكي** (حزمة البث): عرضُ الشاشة
        // الخارجية يشبه المرآة وليس كرومكاست — «يبث كامل شاشة الهاتف»
        AlertDialog(
            onDismissRequest = { wireWarning = false },
            title = {
                Text(
                    text = "عرض على شاشة خارجية (HDMI)",
                    fontWeight = FontWeight.Bold,
                    fontFamily = CairoFontFamily,
                )
            },
            text = {
                Text(
                    text = "هذا الخيار لِشاشةٍ خارجيةٍ موصولةٍ بالهاتف (HDMI أو محوّل) لا لكرومكاست — " +
                        "وهو يشبه مرآة الشاشة: يعرض نافذة التلفاز فقط على تلك الشاشة، ولو انقطع الاتصال " +
                        "أو تغيّرت الشاشة قد يتوقف العرض. إن أردت بث التلاوة إلى Chromecast أو أندرويد " +
                        "TV فاستخدم زر «بث إلى شاشة كرومكاست» في بطاقة التلاوة بالمصحف — فهو يُبقي " +
                        "هاتفك حرًّا والشاشة الكبيرة تعمل.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    wireWarning = false
                    castOn = true
                    TvCastService.start(context)
                }) { Text("متابعة العرض الخارجي") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { wireWarning = false }) {
                    Text("تراجع")
                }
            },
        )
    }
}

/** جذر التصميم الواحد — الطبقات: خلفية، زخارف، مؤثرات، رقعة الآيات */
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
private fun Modifier.stageBorder(
    design: TvDesignSpec,
    scale: Float,
    shape: androidx.compose.ui.graphics.Shape,
): Modifier = this
    .shadow(
        elevation = scaledDp(22f, scale),
        shape = shape,
        spotColor = Color(design.gold).copy(alpha = 0.65f),
        ambientColor = Color(design.gold).copy(alpha = 0.35f),
    )
    .border(
        width = scaledDp(3.2f, scale),
        color = Color(design.stageBorder),
        shape = shape,
    )

/**
 * رقعة الآيات **بنسبٍ متمركزة** — fillMaxWidth/Height من مركز الشاشة
 * بدل حشواتٍ جانبية ثابتة، فلا انزياح يمينٍ ولا يسار على أي مقاس،
 * والحماية الهندسية للنص داخلها كما هي.
 */
@Composable
private fun BoxScope.CenteredStage(
    design: TvDesignSpec,
    scale: Float,
    widthFraction: Float,
    heightFraction: Float,
    shape: androidx.compose.ui.graphics.Shape,
    ayahText: String,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth(widthFraction * 0.88f)
                .fillMaxHeight(heightFraction * 0.88f)
                .background(Color(design.stageColor), shape)
                .stageBorder(design, scale, shape),
            contentAlignment = Alignment.Center,
        ) {
            TvAyahStage(
                design = design,
                scale = scale,
                ayahText = ayahText,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaledDp(16f, scale)),
            )
        }
    }
}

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
        drawWoodFloor(size.height * 0.80f, Color(0xFF5A3A20), Color(0xFF3A2410))
        drawClosedMushaf(size.width * 0.14f, size.height * 0.82f, size.width * 0.20f, Color(0xFF2A1A10), Color(design.gold))
        drawQuill(size.width * 0.30f, size.height * 0.84f, size.height * 0.24f, Color(0xFFF3EAD7), Color(0xFF14100C))
    }
    TvLantern(
        design, Modifier
            .align(Alignment.CenterEnd)
            .padding(end = scaledDp(28f, scale))
            .size(scaledDp(115f, scale), scaledDp(200f, scale)),
        glow = glow,
    )
    SparkleDust(12, Color(design.glow))
    GoldSweep(design, 7600)
    CenteredStage(design, scale, 0.618f, 0.64f, ParchmentStageShape, ayahText)
}

// ==================================================================
// ١) ليلة الفانوس — قمرٌ ومسجدٌ أبيضٌ وشلالٌ ونهرٌ وفوانيسٌ وزهور
// ==================================================================
@Composable
private fun BoxScope.DesignMoonlitLanterns(design: TvDesignSpec, scale: Float, ayahText: String) {
    val sway = rememberSway(6200)
    val glow = rememberPulse(2400)
    TvBackdrop(design)
    TwinklingStars(30, design.gold)
    DriftingClouds(4, 46000, 0xFF9FB4D8)
    Canvas(Modifier.fillMaxSize()) {
        drawMoon(Offset(size.width * 0.80f, size.height * 0.15f), size.width * 0.05f, Color(0xFFFDF6E0), false, Color(design.glow))
        drawMasjidSilhouette(size.height * 0.46f, size.width * 0.50f, Color(0xFF243B6B), Color(design.glow).copy(alpha = 0.75f))
        drawPalm(size.width * 0.06f, size.height * 0.62f, size.height * 0.30f, Color(0xFF123055), sway * 0.05f)
        drawPalm(size.width * 0.95f, size.height * 0.60f, size.height * 0.26f, Color(0xFF123055), -sway * 0.05f)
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
    TvLantern(design, Modifier.align(Alignment.CenterStart).padding(start = scaledDp(22f, scale)).size(scaledDp(88f, scale), scaledDp(165f, scale)), glow = glow)
    TvLantern(design, Modifier.align(Alignment.CenterEnd).padding(end = scaledDp(22f, scale)).size(scaledDp(88f, scale), scaledDp(165f, scale)), glow = 1f - glow)
    GoldSweep(design, 6800)
    CenteredStage(design, scale, 0.618f, 0.62f, ScallopedStageShape, ayahText)
    TvRoses(design, Modifier.align(Alignment.BottomStart).size(scaledDp(115f, scale), scaledDp(85f, scale)), sway)
    TvRoses(design, Modifier.align(Alignment.BottomEnd).size(scaledDp(115f, scale), scaledDp(85f, scale)), -sway)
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
        drawMasjidSilhouette(size.height * 0.70f, size.width * 0.50f, Color(0xFFB23A48).copy(alpha = 0.5f), null)
        drawRect(Color(0xFF6B0F1C), topLeft = Offset(0f, size.height * 0.78f), size = Size(size.width, size.height * 0.22f))
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)),
            topLeft = Offset(0f, size.height * 0.78f), size = Size(size.width, size.height * 0.10f),
        )
        drawOpenMushahif(size.width * 0.12f, size.height * 0.86f, size.width * 0.16f, Color(0xFF5A0812), Color(0xFFF6EDD8), Color(design.gold))
    }
    TvCurtains(design)
    TvCornerArabesque(design, 0)
    TvCornerArabesque(design, 1)
    TvCornerArabesque(design, 2)
    TvCornerArabesque(design, 3)
    TvLantern(design, Modifier.align(Alignment.CenterStart).padding(start = scaledDp(28f, scale)).size(scaledDp(95f, scale), scaledDp(180f, scale)), glow = glow)
    TvLantern(design, Modifier.align(Alignment.CenterEnd).padding(end = scaledDp(28f, scale)).size(scaledDp(95f, scale), scaledDp(180f, scale)), glow = 1f - glow)
    TvRoses(design, Modifier.align(Alignment.BottomStart).size(scaledDp(130f, scale), scaledDp(100f, scale)), sway)
    TvRoses(design, Modifier.align(Alignment.BottomEnd).size(scaledDp(130f, scale), scaledDp(100f, scale)), -sway)
    SparkleDust(12, Color(design.glow))
    GoldSweep(design, 7000)
    CenteredStage(design, scale, 0.618f, 0.62f, ScallopedStageShape, ayahText)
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
        drawMoon(Offset(size.width * 0.76f, size.height * 0.11f), size.width * 0.033f, Color(0xFFF7EFD4), false, Color(design.glow))
        drawMasjidSilhouette(size.height * 0.34f, size.width * 0.54f, Color(0xFF0E4630), Color(design.glow).copy(alpha = 0.7f))
        drawPalm(size.width * 0.09f, size.height * 0.36f, size.height * 0.16f, Color(0xFF0A3221), sway * 0.04f)
        drawPalm(size.width * 0.92f, size.height * 0.35f, size.height * 0.15f, Color(0xFF0A3221), -sway * 0.04f)
        drawPrayerCarpet(size.width * 0.5f, size.height * 0.88f, size.width * 0.55f, size.height * 0.12f, Color(0xFF0E3F29), Color(design.gold))
        drawPottedPlant(size.width * 0.90f, size.height * 0.94f, size.height * 0.16f, Color(0xFF2E7D46), Color(0xFFB98A4A), Color(design.gold), sway)
        drawOpenMushahif(size.width * 0.12f, size.height * 0.94f, size.width * 0.15f, Color(0xFF5A3A18), Color(0xFFF6EDD8), Color(design.gold))
    }
    TvLantern(design, Modifier.align(Alignment.CenterStart).padding(start = scaledDp(20f, scale)).size(scaledDp(105f, scale), scaledDp(250f, scale)), glow = glow)
    TvLantern(design, Modifier.align(Alignment.CenterEnd).padding(end = scaledDp(20f, scale)).size(scaledDp(105f, scale), scaledDp(250f, scale)), glow = 1f - glow)
    EmberFall(design)
    GoldSweep(design, 7200)
    CenteredStage(design, scale, 0.618f, 0.60f, MihrabStageShape, ayahText)
}

// ==================================================================
// ٤) المدّ النيلي — ماندالاٌ ذهبيةٌ ومسجدٌ بخطٍّ ذهبيٍّ وشريطُ الآيات
// ==================================================================
@Composable
private fun BoxScope.DesignIndigoVerse(design: TvDesignSpec, scale: Float, ayahText: String) {
    TvBackdrop(design)
    Canvas(Modifier.fillMaxSize()) {
        drawIndigoPattern(Color(design.gold))
        drawMandala(Offset(size.width * 0.20f, size.height * 0.30f), size.width * 0.11f, Color(design.gold), 0.55f)
        drawMandala(Offset(size.width * 0.20f, size.height * 0.30f), size.width * 0.075f, Color(0xFFE8A85C), 0.45f)
        drawMasjidSilhouette(size.height * 0.26f, size.width * 0.34f, Color(design.gold).copy(alpha = 0.55f), null)
        for (i in 0 until 12) {
            val fx = ((i * 137) % 991) / 991f * 0.34f + 0.58f
            val fy = ((i * 71) % 613) / 613f * 0.20f + 0.03f
            drawCircle(Color(design.glow).copy(alpha = 0.6f), size.width * 0.0022f, Offset(fx * size.width, fy * size.height))
        }
        drawMoon(Offset(size.width * 0.86f, size.height * 0.10f), size.width * 0.028f, Color(design.gold).copy(alpha = 0.85f), false, Color(design.glow))
        drawOpenMushahif(size.width * 0.13f, size.height * 0.96f, size.width * 0.16f, Color(0xFF0D1830), Color(0xFFF6EDD8), Color(design.gold))
    }
    SparkleDust(14, Color(design.glow))
    GoldSweep(design, 6200)
    CenteredStage(design, scale, 0.618f, 0.42f, BandStageShapeSafe, ayahText)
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
        drawDawnSun(
            Offset(size.width * 0.72f, size.height * 0.24f),
            size.width * 0.045f,
            Color(0xFFFFE9B8).copy(alpha = 0.85f + glow * 0.15f),
            Color(0xFFFFC97A),
        )
        drawMasjidSilhouette(size.height * 0.62f, size.width * 0.58f, Color(0xFF5A3A55).copy(alpha = 0.55f), Color(design.gold).copy(alpha = 0.4f))
        drawPalm(size.width * 0.07f, size.height * 0.64f, size.height * 0.24f, Color(0xFF4A3358), sway * 0.05f)
        drawPalm(size.width * 0.94f, size.height * 0.66f, size.height * 0.20f, Color(0xFF4A3358), -sway * 0.05f)
        drawRect(Color(0xFFD9B48F), topLeft = Offset(0f, size.height * 0.80f), size = Size(size.width, size.height * 0.20f))
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)),
            topLeft = Offset(0f, size.height * 0.80f), size = Size(size.width, size.height * 0.08f),
        )
    }
    PetalDrift(12, Color(0xFFF0A8B8))
    GoldSweep(design, 7800)
    SparkleDust(10, Color(design.glow))
    CenteredStage(design, scale, 0.618f, 0.64f, ParchmentStageShape, ayahText)
}

/** رقاقة القائمة المصغرة — نصٌّ ذهبيٌّ بحدٍّ خافتٍ ولمسةً واحدة */
@Composable
private fun TvMenuChip(text: String, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        onClick = onClick,
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = CairoFontFamily,
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
        )
    }
}


/**
 * **v2.1.9 — مثلث التشغيل الهندسي** — يليق بالتطبيق بدل الإيموجي ▶️
 * والرموز النصية (بلاغ المالك: «ازل ايموجي ▶️ من كل الخانات واستبدله
 * بتصميم هندسي يليق بالتطبيق»).
 */
@Composable
fun TvBroadcastScreenPlayGlyph(tint: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.18f, h * 0.10f)
            lineTo(w * 0.92f, h * 0.5f)
            lineTo(w * 0.18f, h * 0.90f)
            close()
        }
        drawPath(path, color = tint)
    }
}
