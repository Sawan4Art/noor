package com.sawan4art.noor.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.sawan4art.noor.data.SettingsRepository
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sawan4art.noor.data.ThemeMode
import com.sawan4art.noor.data.update.DownloadState
import com.sawan4art.noor.data.update.UpdateManager
import com.sawan4art.noor.data.update.UpdateUiState
import com.sawan4art.noor.ui.home.CalendarOverlay
import com.sawan4art.noor.ui.home.HomeScreen
import com.sawan4art.noor.ui.home.HomeViewModel
import com.sawan4art.noor.ui.home.KhutbahDisplaySheet
import com.sawan4art.noor.ui.home.KhutbahEditorSeed
import com.sawan4art.noor.ui.home.KhutbahEditorSheet
import com.sawan4art.noor.ui.home.KhutbahImageViewer
import com.sawan4art.noor.domain.azkar.AzkarItem
import com.sawan4art.noor.ui.azkar.AzkarScreen
import com.sawan4art.noor.ui.azkar.FullScreenAzkarReader
import com.sawan4art.noor.ui.hadith.FullScreenHadithReader
import com.sawan4art.noor.ui.hadith.HadithReading
import com.sawan4art.noor.ui.hadith.HadithScreen
import com.sawan4art.noor.ui.nav.LiquidNavScaffold
import com.sawan4art.noor.ui.nav.NoorTab
import com.sawan4art.noor.ui.mushaf.MushafScreen
import com.sawan4art.noor.ui.onboarding.WelcomeScreen
import com.sawan4art.noor.ui.qibla.QiblaScreen
import com.sawan4art.noor.ui.settings.SettingsScreen
import com.sawan4art.noor.ui.tasbih.MisbahaScreen
import com.sawan4art.noor.ui.theme.AccentPalette
import com.sawan4art.noor.ui.theme.NoorTheme
import com.sawan4art.noor.ui.theme.ThemeDialMath
import com.sawan4art.noor.ui.theme.ThemeDialOverlay
import com.sawan4art.noor.ui.theme.ThemeDialState
import com.sawan4art.noor.ui.settings.adhan.AdhanActions
import com.sawan4art.noor.domain.location.LocationGate
import com.sawan4art.noor.domain.khutbah.KhutbahTemplate
import com.sawan4art.noor.ui.notice.NoorNoticeDialog
import com.sawan4art.noor.ui.update.UpdateDialog

/** التطبيق عربي أولاً — الاتجاه مثبت يمين-لليسار مهما كانت لغة الجهاز */
private val AppDirection = LayoutDirection.Rtl

/**
 * مقياس خط التطبيق الثابت (alpha43 — بلاغ المالك بعد alpha42: «كبر تاني
 * و راجع كل الخطوط و الأيقونات في التطبيق كله .. راعي النسبه الذهبيه و
 * كمان راعي ان في ناس نظرها ضعيف ف مش هتقدر تقرأ»): المقياس الآن مثبت
 * على **١.٤** — التطبيق ما يزال غير متأثر بإعدادات خط الهاتف (لا أيقونات
 * تختفي ولا عناصر تزحزح) وكل النصوص (sp) تكبر ٤٠٪ فوق مقاس الأساس،
 * ومع السلم الذهبي الجديد في Type.kt أصغر خطٍّ يُرى بحجمٍ مقروء لنظرٍ
 * ضعيف (١٣sp × ١.٤ ≈ ١٨ فوق الأساس).
 */
private const val APP_FONT_SCALE = 1.4f

/**
 * **vc50151 — البند ٢** — شدة الضباب خلف التقويم: ٢٤dp تقريباً ٧٥٪ من
 * السقف العملي (٣٢dp) فتختفي تفاصيل الرئيسية وتظل طبقة اللون قابلة للتمييز،
 * ولا يُطبَّق إلا على أجهزة API 31+ (RenderEffect) — والأقدم يكتفي
 * بطبقة التعتيم في التراكب نفسه.
 */
private val CALENDAR_BLUR = 24.dp

@Composable
fun NoorApp(
    viewModel: HomeViewModel,
    /** ضغطة الويدجت على الشاشة تفتح قسم إعداداتها داخل التطبيق (alpha63) */
    openWidgetSettings: androidx.compose.runtime.MutableState<Boolean>? = null,
    /** ومعرّف الويدجت المضغوطة — المحرر يحرّر تخصيصها هي (بلاغ 2026-11-11) */
    openWidgetId: androidx.compose.runtime.MutableState<Int>? = null,
) {
    // **ثبات مقاس الخط** (alpha39 — بلاغ المالك: «في مشكله عند تكبير حجم
    // العرض والخط من اعدادات الهاتف يتم ازاله بعض الايقونات انا عايز
    // التطبيق ميتاثرش بحجم الخط في اعداد الهاتف»): مقياس خط النظام
    // (fontScale) يُتجاهَل تماماً — التطبيق يرسم نصوصه بمقاساته الثابتة
    // الخاصة (NoorTypography) فلا تتزحزح عناصر ولا تختفي أيقونات داخل
    // صناديقها مهما كُبّر خط الهاتف، والمقاس الظاهر هو الذي في Type.kt
    // نفسه. ويبقى التأثر بحجم العرض (الكثافة dp) كما هو.
    val system = LocalDensity.current
    val fixed = Density(density = system.density, fontScale = APP_FONT_SCALE)
    CompositionLocalProvider(LocalDensity provides fixed) {
        NoorRoot(viewModel, openWidgetSettings, openWidgetId)
    }
    // v1.100 — **ما الجديد في أعلى طبقةٍ مطلقة** — بلاغ المالك: «شاشه ما
    // الجديد و الشاشه التعريفيه بالتطبيق زر تخطي فيهم لا يعمل حتى زر بدا
    // الذي يظهر بعد قراءه كل الصفحات لا يعمل ايضا و يضطر المستخدم الى
    // الخروج من التطبيق و اعاده فتحه لتخطي الشاشه» — كان الحوار مرسوماً
    // **تحت** حوار الموقع البوابي ومزلاج الثيم فكانا يأكلان ضغطَ أزراره،
    // ومنعُه كان معتمداً على إعادة قراءة المخزن وحدها؛ الآن يُرسم أخيراً
    // فلا شيء فوقه يلمس أزراره، والمنع الإجباري المحلي في الViewModel
    // (whatsNewDismissed) يغلق الشاشة في الومضة نفسها رياضياً بغضّ
    // النظر عن أي جهازٍ أو تأخير قراءة
    val whatsNewDismissed by viewModel.whatsNewDismissed.collectAsStateWithLifecycle()
    val whatsNewUiState by viewModel.uiState.collectAsStateWithLifecycle()
    // **البند ٣ — علاج الومضة** (توجيه المالك 2026-12-31: «تظهر عند كل
    // فتح للتطبيق لجزء من الثانية ثم تختفي»): الشرط كله من مصدرٍ واحدٍ
    // — إعدادات uiState نفسها — فتسلسل التحميل الافتراضي (whatsNewSeen=0)
    // لا يلتقي أبداً مع onboardingDone=true القادمة من تدفقٍ آخر في
    // لحظةٍ سابقة؛ الحوار يظهر فقط حين تحمل الإعداداتُ المحمّلةُ فعلاً
    // onboardingDone=true وwhatsNewSeen أقلّ من كود النسخة الحالي —
    // أي مرةً واحدةً عند أول فتحٍ بعد تثبيت تحديثٍ جديد حصراً
    if (
        !whatsNewDismissed &&
        whatsNewUiState.settings.onboardingDone &&
        whatsNewUiState.settings.whatsNewSeen <
        com.sawan4art.noor.BuildConfig.VERSION_CODE
    ) {
        com.sawan4art.noor.ui.onboarding.WhatsNewDialog(
            onDismiss = {
                viewModel.setWhatsNewSeen(
                    com.sawan4art.noor.BuildConfig.VERSION_CODE,
                )
            },
        )
    }
}

@Composable
private fun NoorRoot(
    viewModel: HomeViewModel,
    openWidgetSettings: androidx.compose.runtime.MutableState<Boolean>? = null,
    openWidgetId: androidx.compose.runtime.MutableState<Int>? = null,
) {
    var tab by rememberSaveable { mutableStateOf(NoorTab.PRAYER) }
    // قسم الإعدادات المطلوب فتحه مباشرة — ضغطة الويدجت تفتح قسمها (alpha63)
    var settingsSectionHint by remember { mutableStateOf("home") }
    // ومعرّف الويدجت المضغوطة — المحرر يحرّر تخصيصها هي (الأشكال الستة)
    var settingsWidgetIdHint by remember { mutableIntStateOf(-1) }
    androidx.compose.runtime.LaunchedEffect(openWidgetSettings?.value == true) {
        if (openWidgetSettings?.value == true) {
            tab = NoorTab.SETTINGS
            settingsSectionHint = "widgets"
            settingsWidgetIdHint = openWidgetId?.value ?: -1
            openWidgetSettings.value = false
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val locating by viewModel.locating.collectAsStateWithLifecycle()
    // بوابة الموقع الإلزامية — حوار فتح الموقع والبيانات لو مقفولين (أمر المالك 2026-11-13)
    val locationGate by viewModel.locationGate.collectAsStateWithLifecycle()
    // شاشة الترحيب — أول تشغيلٍ فقط (null = ما زال يُتحقّق)
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    // تفضيلات الأذان والإقامة — القسم الجديد في الإعدادات
    val adhanPrefs by viewModel.adhanPrefs.collectAsStateWithLifecycle()
    // نظام التحديثات — حالة واحدة تخدم حوار «ما الجديد» وبطاقة الإعدادات
    val updateState by UpdateManager.state.collectAsStateWithLifecycle()
    val dismissedVersion by UpdateManager.dismissedVersion.collectAsStateWithLifecycle()
    // حالة تنزيل التحديث داخل التطبيق (alpha48 — بلا متصفح)
    val downloadState by UpdateManager.download.collectAsStateWithLifecycle()
    // فحص الفتح — بسقف 3 ساعات، والفحص اليدوي من الإعدادات بلا سقف
    LaunchedEffect(Unit) { UpdateManager.onAppStart() }
    // الظلام الفعلي الحالي — مزلاج الشمس/القمر يقلبه (من النظام → عكس المعمول به الآن)
    val darkTheme = when (uiState.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // مزلاج المظهر — حالة واحدة تخدم طبقة الانقسام والمزلاج نفسه
    // (الطبقتان في الرئيسية فقط — بطلب المالك: الأيقونة لا تظهر في كل الصفحات)
    val onHome = tab == NoorTab.PRAYER
    val dial = remember { ThemeDialState() }
    // v2.5.4 — عرض خطبة الجمعة بالشاشة الكاملة: الحالة هنا في الجذر كي يُخفى
    // مزلاج الثيم (أيقونة الشمس) ما دامت الشاشة مفتوحة — كان يُرسم بعد
    // NoorBody فوق التراكب متداخلاً مع العنوان (أمر المالك 2026-12-26)
    var khutbahOpen by remember { mutableStateOf(false) }
    // **المحرر الكامل الشاشة** (أمر المالك 2026-12-28 البند ٢): الحالة
    // مرفوعةٌ إلى الجذر كي يغطي المحرر شريطَ التنقل ويُخفى مزلاج الثيم،
    // والبذرة عنوانٌ ونصٌّ يُفتَح بهما المحرر — فارغةٌ اليوم (يقرأ المحفوظ)
    var khutbahEditorOpen by remember { mutableStateOf(false) }
    var khutbahEditorSeed by remember { mutableStateOf<KhutbahEditorSeed?>(null) }
    // **العارض المكبَّر للصور** (البند ٤): اسم ملف الصورة المعروضة أو null
    var khutbahViewerImage by remember { mutableStateOf<String?>(null) }
    // **vc50152 — البندان ١ و٣** — الحالات المرفوعة الجديدة إلى الجذر:
    // التقويم (فتحه يخفي مزلاج الثيم عن شاشة التقويم — البند ٣) وقارئا
    // الحديث والأذكار الكاملان (يُرسَمان تراكباً من الجذر بدل نافذة
    // Dialog مستقلة تنزاح بروازُها يميناً مع RTL وedge-to-edge — البند ١)
    var calendarOpen by remember { mutableStateOf(false) }
    var calendarHijri by rememberSaveable { mutableStateOf(true) }
    var hadithReading by remember { mutableStateOf<HadithReading?>(null) }
    var azkarExpanded by remember { mutableStateOf<AzkarItem?>(null) }
    val commitThemeFromDial: (Boolean) -> Unit = { light ->
        viewModel.setThemeMode(if (light) ThemeMode.LIGHT else ThemeMode.DARK)
    }
    // لون التطبيق المختار من الإعدادات (alpha18) — يغذّي الثيمات الثلاث كلها
    val accent = remember(uiState.settings.accentId) {
        AccentPalette.byId(uiState.settings.accentId)
    }
    // **اللون الأساسي المستقل** (alpha32) — فارغ = يتبع لون التطبيق الحالي
    val primaryAccent = remember(uiState.settings.primaryId) {
        uiState.settings.primaryId.takeIf { it.isNotBlank() }?.let { AccentPalette.byId(it) }
    }
    // بوابات الموقع — حوار الرسالة مع إجراء فتح الإعدادات المناسب (alpha18)
    val context = LocalContext.current

    // **تنبيهات التقويم** (البند ١-هـ) — إعادة جدولة منبهاتها عند فتح
    // التطبيق فتبقى حيةً ولو تغيّر التاريخ أو ماتت المنبهات المعلّقة
    LaunchedEffect(Unit) {
        runCatching { com.sawan4art.noor.alarm.CalendarAlertScheduler.reschedule(context) }
    }

    // **البند ٤ — الرجوع خطوةً واحدةً لكل الصفحات** (توجيه المالك
    // 2027-01-02): معالج الرجوع العام يُركَّب **أولاً** قبل جسد التطبيق
    // كله — آخر معالجٍ مُركَّبٍ هو الأسبق في أخذ ضغطة الرجوع، وتركيبه
    // بعد الجسد كان يأكل ضغطات معالجات الشاشات الداخلية كلها فيقفز
    // للرئيسية خطوتين مرةً واحدة (من كتابٍ للأحاديث للرئيسية، ومن قسم
    // الإعدادات للرئيسية، ومن لوحات المصحف للرئيسية). وبتركيبه هنا
    // قبلها تصعد الشاشاتُ درجةً واحدةً بمعالجاتها الداخلية (باب ←
    // أبواب الكتاب ← قائمة الكتب ← الرئيسية…) ولا يأخذ العامُ إلا ما
    // لم يتناوله معالجٌ داخليٌّ مفعَّل.
    BackHandler(enabled = tab != NoorTab.PRAYER && tab != NoorTab.ADHKAR) {
        tab = NoorTab.PRAYER
    }

    CompositionLocalProvider(LocalLayoutDirection provides AppDirection) {
        Box(modifier = Modifier.fillMaxSize()) {
            // ===== الطبقة الأساسية — الثيم المثبت =====
            NoorTheme(
                themeMode = uiState.settings.themeMode,
                accent = accent,
                primaryAccent = primaryAccent,
            ) {
                NoorBody(
                    tab = tab,
                    onTab = { tab = it },
                    settingsSectionHint = settingsSectionHint,
                    settingsWidgetIdHint = settingsWidgetIdHint,
                    uiState = uiState,
                    locating = locating,
                    isDark = darkTheme,
                    onDetectLocation = viewModel::detectLocation,
                    onSetMethod = viewModel::setMethod,
                    onSetHanafi = viewModel::setHanafi,
                    onSetAccent = viewModel::setAccent,
                    onSetPrimary = viewModel::setPrimary,
                    onSetQuickNotification = viewModel::setQuickNotification,
                    onSetQuickTile = viewModel::setQuickTile,
                    onSetTafsirEdition = viewModel::setTafsirEdition,
                    onSetAutoLocation = viewModel::setAutoLocation,
                    onSetManualLocation = viewModel::setManualLocation,
                    adhanPrefs = adhanPrefs,
                    adhanActions = viewModel,
                    updateState = updateState,
                    downloadState = downloadState,
                    onCheckUpdates = UpdateManager::checkNow,
                    onDownloadUpdate = {
                        (updateState as? UpdateUiState.Available)?.info
                            ?.let { UpdateManager.downloadAndInstall(it) }
                    },
                    onSaveMushafPage = viewModel::setMushafPage,
                    onSetMushafBookmark = viewModel::setMushafBookmark,
                    hifzMemorized = uiState.settings.mushafHifz,
                    onSetMushafHifz = viewModel::setMushafHifz,
                    reciterId = uiState.settings.quranReciter,
                    onSetReciter = viewModel::setQuranReciter,
                    khutbahTitle = uiState.settings.khutbahTitle,
                    khutbahText = uiState.settings.khutbahText,
                    khutbahImages = uiState.settings.khutbahImages,
                    khutbahOpen = khutbahOpen,
                    onKhutbahOpenChange = { khutbahOpen = it },
                    // **vc50152** — التقويم وقارئا الحديث والأذكار من الجذر
                    calendarOpen = calendarOpen,
                    calendarHijri = calendarHijri,
                    onOpenCalendar = { hijri ->
                        calendarHijri = hijri
                        calendarOpen = true
                    },
                    onCloseCalendar = { calendarOpen = false },
                    hadithReading = hadithReading,
                    onOpenHadithReading = { hadithReading = it },
                    onCloseHadithReading = { hadithReading = null },
                    azkarExpanded = azkarExpanded,
                    onExpandAzkar = { azkarExpanded = it },
                    onSetCalendarAlert = viewModel::setCalendarAlert,
                    onDeleteCalendarAlert = viewModel::deleteCalendarAlert,
                    onSetKhutbah = viewModel::setKhutbah,
                    onAddKhutbahSavedSermon = viewModel::addKhutbahSavedSermon,
                    onUpdateKhutbahSavedSermon = viewModel::updateKhutbahSavedSermon,
                    onDeleteKhutbahSavedSermon = viewModel::deleteKhutbahSavedSermon,
                    onSelectKhutbahSavedSermon = viewModel::selectKhutbahSavedSermon,
                    khutbahIntroTemplates = uiState.settings.khutbahIntroTemplates,
                    khutbahConclusionTemplates = uiState.settings.khutbahConclusionTemplates,
                    onSetKhutbahIntroTemplates = viewModel::setKhutbahIntroTemplates,
                    onSetKhutbahConclusionTemplates = viewModel::setKhutbahConclusionTemplates,
                    onImportKhutbahTemplates = viewModel::importKhutbahTemplates,
                    onImportKhutbahImage = viewModel::importKhutbahImage,
                    onDeleteKhutbahImage = viewModel::deleteKhutbahImage,
                    onReplaceKhutbahImage = viewModel::replaceKhutbahImage,
                    khutbahEditorOpen = khutbahEditorOpen,
                    khutbahEditorSeed = khutbahEditorSeed,
                    onOpenKhutbahEditor = { seed -> khutbahEditorSeed = seed; khutbahEditorOpen = true },
                    onKhutbahEditorSeedConsumed = { khutbahEditorSeed = null },
                    onShowKhutbahDisplay = { khutbahOpen = true },
                    onDismissKhutbahEditor = { khutbahEditorOpen = false },
                    khutbahViewerImage = khutbahViewerImage,
                    onZoomKhutbahImage = { khutbahViewerImage = it },
                    onDismissKhutbahViewer = { khutbahViewerImage = null },
                    khutbahEnabled = uiState.settings.khutbahButtonEnabled,
                    onSetKhutbahEnabled = viewModel::setKhutbahButtonEnabled,
                )
            }

            // ===== طبقة المعاينة المقسومة — الثيم الهدف خلف الأيقونة (الرئيسية فقط) =====
            // **تدرّج مزج ناعم** (توجيه المالك alpha23 بعد قصّ alpha22 الصلب:
            // «الفاصل بين اللونين حالياً يظهر كخط مستقيم حاد بدلاً من دمج
            // ومزج اللونين معاً بسلاسة أثناء حركة السحب») — بدل قطع الخلفية
            // بحدّ واحد، طبقة المعاينة تُرسم كاملة داخل saveLayer معزول ثم
            // يُقنَّع ألفاها بقناع تدرّج خطي (BlendMode.DstIn) مركزه يركب
            // الحدّ لحظة بلحظة: الحزام ±15% من عرض الشاشة حول الحدّ بمنحنى
            // smoothstep (وقفاته من ThemeDialMath مصدر واحد للرسم والاختبارات
            // والمرآة) — مزج 50/50 عند الحدّ نفسه وشفافية كاملة خارجه،
            // فتتداخل الثيمتان بمرونة تامة مع حركة الإصبع بلا حواف حادة.
            // **بلا أي عنصر ضوئي** (حكم alpha22 قائم): القناع شفافية ألفا
            // خالصة بلا أي لون زائد. وقناع DstIn بهذا الشكل حاضر ومجرَّب
            // على جهاز المالك نفسه (حقول alpha17-21 حُكم عليها زخرفةً لا
            // عطلاً — كانت تُرى وتُرَفض بصرياً)، وTileMode.Clamp يمدّ طرفي
            // المنحدر خارج الحزام فيبقى الشفافية الكاملة عبر الشاشة كلها
            // حتى خارجها عند المسح النهائي (sweepTargetX يشمل الحزام —
            // عقد الومضة كامل بلا حزام متبقٍّ لحظة القلب).
            if (onHome && dial.splitActive) {
                // وقفات القناع ثابتة (الشكل لا يتحرك — الحزام كله يزحف مع الحدّ)
                // فتُحسب مرة واحدة: نفس blendMaskAlpha حرفياً بوقفات BLEND_STOPS
                val lightStops = remember {
                    Array(ThemeDialMath.BLEND_STOPS) { i ->
                        val s = i / (ThemeDialMath.BLEND_STOPS - 1).toFloat()
                        s to Color.Black.copy(alpha = 1f - ThemeDialMath.smoothstep(s))
                    }
                }
                val darkStops = remember {
                    Array(ThemeDialMath.BLEND_STOPS) { i ->
                        val s = i / (ThemeDialMath.BLEND_STOPS - 1).toFloat()
                        s to Color.Black.copy(alpha = ThemeDialMath.smoothstep(s))
                    }
                }
                NoorTheme(
                    themeMode = if (dial.overlayIsLight) ThemeMode.LIGHT else ThemeMode.DARK,
                    accent = accent,
                    primaryAccent = primaryAccent,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val edge = dial.maskX.value
                                val w = size.width
                                val h = size.height
                                val half = ThemeDialMath.blendHalfSpan(w)
                                drawIntoCanvas { canvas ->
                                    val bounds = Rect(0f, 0f, w, h)
                                    canvas.saveLayer(bounds, Paint())
                                    this@drawWithContent.drawContent()
                                    // قناع الألفا المتدرّج: الفاتح يسار الحدّ
                                    // والمظلم يمينه — ثابت فيزيائياً بلا RTL،
                                    // ومركز التدرّج يركب الحدّ كل إطار
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            *(if (dial.overlayIsLight) lightStops else darkStops),
                                            start = Offset(edge - half, 0f),
                                            end = Offset(edge + half, 0f),
                                            tileMode = TileMode.Clamp,
                                        ),
                                        size = size,
                                        blendMode = BlendMode.DstIn,
                                    )
                                    canvas.restore()
                                }
                            },
                    ) {
                        NoorBody(
                            tab = tab,
                            onTab = { tab = it },
                            settingsSectionHint = settingsSectionHint,
                            settingsWidgetIdHint = settingsWidgetIdHint,
                            uiState = uiState,
                            locating = locating,
                            // نسخة المعاينة تتلقى الثيم **المثبّت** لا هدف المعاينة
                            // كي لا تتقدم دورة الجمل مرتين للقلب الواحد (الطبقة
                            // تظهر بالثيم الهدف ثم يصل المثبّت — الجملة تتقدم
                            // عند التثبيت فقط لأن الدوران مرتبط بالثيم المثبّت)
                            isDark = darkTheme,
                            onDetectLocation = viewModel::detectLocation,
                            onSetMethod = viewModel::setMethod,
                            onSetHanafi = viewModel::setHanafi,
                            onSetAccent = viewModel::setAccent,
                            onSetPrimary = viewModel::setPrimary,
                            onSetQuickNotification = viewModel::setQuickNotification,
                            onSetQuickTile = viewModel::setQuickTile,
                            onSetTafsirEdition = viewModel::setTafsirEdition,
                            onSetAutoLocation = viewModel::setAutoLocation,
                            onSetManualLocation = viewModel::setManualLocation,
                            adhanPrefs = adhanPrefs,
                            adhanActions = viewModel,
                            updateState = updateState,
                            downloadState = downloadState,
                            onCheckUpdates = UpdateManager::checkNow,
                            onDownloadUpdate = {
                                (updateState as? UpdateUiState.Available)?.info
                                    ?.let { UpdateManager.downloadAndInstall(it) }
                            },
                            onSaveMushafPage = viewModel::setMushafPage,
                            onSetMushafBookmark = viewModel::setMushafBookmark,
                            hifzMemorized = uiState.settings.mushafHifz,
                            onSetMushafHifz = viewModel::setMushafHifz,
                            reciterId = uiState.settings.quranReciter,
                            onSetReciter = viewModel::setQuranReciter,
                            khutbahTitle = uiState.settings.khutbahTitle,
                            khutbahText = uiState.settings.khutbahText,
                            khutbahImages = uiState.settings.khutbahImages,
                            khutbahOpen = khutbahOpen,
                            onKhutbahOpenChange = { khutbahOpen = it },
                            // **vc50152** — التقويم وقارئا الحديث والأذكار من
                            // الجذر — ونسخة المعاينة تتقاسم الحالات نفسها
                            calendarOpen = calendarOpen,
                            calendarHijri = calendarHijri,
                            onOpenCalendar = { hijri ->
                                calendarHijri = hijri
                                calendarOpen = true
                            },
                            onCloseCalendar = { calendarOpen = false },
                            hadithReading = hadithReading,
                            onOpenHadithReading = { hadithReading = it },
                            onCloseHadithReading = { hadithReading = null },
                            azkarExpanded = azkarExpanded,
                            onExpandAzkar = { azkarExpanded = it },
                            onSetCalendarAlert = viewModel::setCalendarAlert,
                            onDeleteCalendarAlert = viewModel::deleteCalendarAlert,
                            onSetKhutbah = viewModel::setKhutbah,
                    onAddKhutbahSavedSermon = viewModel::addKhutbahSavedSermon,
                    onUpdateKhutbahSavedSermon = viewModel::updateKhutbahSavedSermon,
                    onDeleteKhutbahSavedSermon = viewModel::deleteKhutbahSavedSermon,
                    onSelectKhutbahSavedSermon = viewModel::selectKhutbahSavedSermon,
                            khutbahIntroTemplates = uiState.settings.khutbahIntroTemplates,
                            khutbahConclusionTemplates = uiState.settings.khutbahConclusionTemplates,
                            onSetKhutbahIntroTemplates = viewModel::setKhutbahIntroTemplates,
                            onSetKhutbahConclusionTemplates = viewModel::setKhutbahConclusionTemplates,
                            onImportKhutbahTemplates = viewModel::importKhutbahTemplates,
                            onImportKhutbahImage = viewModel::importKhutbahImage,
                            onDeleteKhutbahImage = viewModel::deleteKhutbahImage,
                            onReplaceKhutbahImage = viewModel::replaceKhutbahImage,
                            khutbahEditorOpen = khutbahEditorOpen,
                            khutbahEditorSeed = khutbahEditorSeed,
                            onOpenKhutbahEditor = { seed -> khutbahEditorSeed = seed; khutbahEditorOpen = true },
                            onKhutbahEditorSeedConsumed = { khutbahEditorSeed = null },
                            onShowKhutbahDisplay = { khutbahOpen = true },
                            onDismissKhutbahEditor = { khutbahEditorOpen = false },
                            khutbahViewerImage = khutbahViewerImage,
                            onZoomKhutbahImage = { khutbahViewerImage = it },
                            onDismissKhutbahViewer = { khutbahViewerImage = null },
                            khutbahEnabled = uiState.settings.khutbahButtonEnabled,
                            onSetKhutbahEnabled = viewModel::setKhutbahButtonEnabled,
                        )
                    }
                }
            }

            // ===== المزلاج فوق كل شيء — السائل والتوهج الخافت والأيقونة والإيماءة =====
            // في الرئيسية فقط (بطلب المالك) — بقية الصفحات بلا أيقونة ولا طبقة،
            // **ويُخفى كلياً ما دامت شاشة الخطبة الكاملة مفتوحة أو محرر الخطبة
            // الكامل مفتوحاً** — لا يظهر ولا يأخذ مساحة ولا يتداخل مع العنوان
            // (أمر المالك 2026-12-26؛ **والبند ٢ 2026-12-31**: المحرر من كل
            // مسارات دخوله — من شاشة العرض ومن القائمة العادية — يخفيه أيضاً)
            // **vc50152 — البند ٣**: ويُخفى كذلك ما دام التقويم مفتوحاً —
            // كان يُرسَم فوق شبكة التقويم («اسحب او اضغط») متداخلاً مع عنوان
            // الشهر وفوق شريط تبديل الهجري/الميلادي، وما دام قارئ الحديث
            // أو الأذكار الكامل مفتوحاً (التراكبات الجديدة من البند ١)
            if (onHome && !khutbahOpen && !khutbahEditorOpen && !calendarOpen &&
                hadithReading == null && azkarExpanded == null
            ) {
                NoorTheme(
                    themeMode = uiState.settings.themeMode,
                    accent = accent,
                    primaryAccent = primaryAccent,
                ) {
                    ThemeDialOverlay(
                        dial = dial,
                        committedDark = darkTheme,
                        onCommitLight = commitThemeFromDial,
                    )
                }
            }
        }
    }

    // زر الرجوع العام رُكِّب أعلاه قبل جسد التطبيق (البند ٤) كي لا
    // يقفز فوق معالجات الشاشات الداخلية — والرجوع درجةً واحدةً من كل صفحة.

    // مغادرة الرئيسية (أو تغيّر الثيم بعيداً عنها) تُطبّع حالة المزلاج كاملة —
    // الطبقة أُزيلت فنطاقها مات وأنيميشناتها أُلغيت؛ التطبيع **بلا شرط** (درس
    // alpha13: الإحباط المشروط كان يترك عالقاً خارج شرطه فترجع الأيقونة
    // «معلقة في النص») — كي تعود الرئيسية نظيفة عند العودة دائماً
    LaunchedEffect(tab, darkTheme) {
        if (tab != NoorTab.PRAYER) dial.abort(darkTheme)
    }

    // قاتل الومضة (بلاغ المالك alpha12: «ومضة بعد ما الوضع يتفعل سواء المظلم
    // أو الفاتح»): عند نهاية الرحلة يُطلب تثبيت الثيم فيصل عبر DataStore بعد
    // إطار أو أكثر — الإسقاط الفوري لغطاء المعاينة كان يكشف الثيم القديم
    // خلال تلك الفجوة = الومضة. الآن الغطاء (صورة كاملة للثيم الجديد والحدي
    // مسوق خارج الشاشة) يبقى معلقاً ويُسقط هنا في اللحظة نفسها التي يصل فيها
    // الثيم المثبت إلى هدفه — الغطاء والأساس يعرضان الثيم الجديد معاً فلا ومضة.
    LaunchedEffect(darkTheme) {
        if (dial.splitActive && darkTheme != dial.overlayIsLight) {
            dial.dropPreview()
        }
    }

    // حوار «ما الجديد» — يظهر مرة لكل نسخة، والاستبعاد يخفي كل حالاتها
    // لذلك الإصدار (alpha48: زر التحديث ينزّل من داخل التطبيق ويفتح مثبّت النظام)
    // **v2.1.8 — حوار التحديث لم يعد يظهر تلقائياً**: بلاغ المالك
    // «شاشتين ما الجديد بعد التحديث الأولى الجديدة والثانية القديمة
    // ازل القديمة» — «ما الجديد» أصبح حواراً واحداً مضمّناً
    // (WhatsNewGate أعلاه)، والحوار القديم من الشبكة يُفتح فقط بضغطة
    // المستخدم من صفحة التحديثات بالإعدادات أو من إشعار النسخة الجديدة.

    // **شاشة الترحيب — أول تثبيتٍ فقط** (بلاغ المالك v1.93: «شاشه
    // ترحيبيه بالتطبيق و بكيفيه استخدامه و بكل مميزات تعرض لاول مره
    // يتم فيها تثبيت التطبيق») — كانت مكتوبةً كاملةً ولم تُستدعَ
    // من أي مكانٍ فما رآها أحد؛ الآن تُعرض فعلاً وإتمامُها يسجّل
    // نسخة ما الجديد كي لا يرى المستخدمُ الجديدُ حوارَه على التثبيت
    // الأول
    if (onboardingDone == false) {
        com.sawan4art.noor.ui.onboarding.WelcomeScreen(
            onFinish = {
                viewModel.setOnboardingDone(true)
                viewModel.setWhatsNewSeen(
                    com.sawan4art.noor.BuildConfig.VERSION_CODE,
                )
            },
        )
    }
    // **ما الجديد** انتقل في v1.100 إلى أعلى طبقةٍ مطلقةٍ في NoorApp نفسه
    // (فوق كل الحواري والمزلاج كي لا يؤكل ضغط أزراره) ومعه المنع الإجباري
    // whatsNewDismissed — بلاغ المالك: «زر تخطي لا يعمل»

    // حوار بوابات الموقع الإلزامي — راجع بأمر المالك 2026-11-13: «عايز
    // تنبيه بضروره فتح الموقع و البيانات لو مقفولين عند الضغط على زر
    // تحديد الموقع» — يظهر **فقط** حين بوابةٌ مقفولة (إذن/خدمة الموقع/
    // الإنترنت) ولها زرٌ يفتح الإعدادات المناسبة مباشرةً، ومتى كل
    // البوابات مفتوحة فلا حوارَ إطلاقاً (توجيه v1.71 الباقي). والحوار
    // عبر **القالب الموحد** NoorNoticeDialog — نفس لون الثيم ونفس تصميم
    // حوار التحديث (بلاغ المالك alpha19).
    locationGate?.let { gate ->
        NoorNoticeDialog(
            title = "تحديد الموقع",
            message = gate.message.orEmpty(),
            icon = Icons.Filled.LocationOn,
            iconDescription = "الموقع",
            actionLabel = if (gate.action != LocationGate.Action.NONE) gate.actionLabel else null,
            onAction = if (gate.action != LocationGate.Action.NONE) {
                {
                    viewModel.dismissLocationGate()
                    // فشل فتح الإعدادات على أجهزة غريبة لا يكسر التطبيق
                    runCatching {
                        val intent = when (gate.action) {
                            LocationGate.Action.OPEN_APP_SETTINGS ->
                                android.content.Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.fromParts("package", context.packageName, null),
                                )
                            LocationGate.Action.OPEN_LOCATION_SETTINGS ->
                                android.content.Intent(
                                    android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS,
                                )
                            LocationGate.Action.OPEN_INTERNET_SETTINGS ->
                                android.content.Intent(
                                    android.provider.Settings.ACTION_WIRELESS_SETTINGS,
                                )
                            LocationGate.Action.NONE -> null
                        }?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        intent?.let(context::startActivity)
                    }
                }
            } else {
                null
            },
            onDismiss = viewModel::dismissLocationGate,
        )
    }
}

/**
 * بيانات التحديث المعروضة من الحالة — null بلا تحديثٍ أو فشلٍ ببيانات
 */
private fun updateInfo(state: UpdateUiState): com.sawan4art.noor.data.update.UpdateInfo? =
    when (state) {
        is UpdateUiState.Available -> state.info
        is UpdateUiState.Failed -> state.info
        else -> null
    }

/**
 * جسد التطبيق المشترك — يُرسم مرة بالثيم المثبت (الأساس) ومرة بالثيم الهدف
 * (المعاينة المقسومة أثناء السحب) بنفس الحالة تماماً؛ كل آثار جانبية التطبيق
 * (فحص التحديثات، الشبكة، الموقع) تعيش خارج هذا الجسد فلا تتضاعف.
 */
@Composable
private fun NoorBody(
    tab: NoorTab,
    onTab: (NoorTab) -> Unit,
    /** ضغطة الويدجت تفتح قسم الويدجت مباشرة داخل الإعدادات (alpha63) */
    settingsSectionHint: String,
    /** ومعرّف الويدجت المضغوطة — المحرر يحرّر تخصيصها هي (بلاغ 2026-11-11) */
    settingsWidgetIdHint: Int,
    uiState: HomeViewModel.HomeUiState,
    locating: Boolean,
    /** الثيم المثبّت الحالي — ينزل للرئيسية كي تدور جمل التذكير مع قلبه */
    isDark: Boolean,
    onDetectLocation: () -> Unit,
    onSetMethod: (com.sawan4art.noor.domain.prayer.CalculationMethod) -> Unit,
    onSetHanafi: (Boolean) -> Unit,
    onSetAccent: (String) -> Unit,
    /** اللون الأساسي — نص فارغ يعني «الحالي» (يتبع لون التطبيق) */
    onSetPrimary: (String) -> Unit,
    /** إشعار التشغيل السريع — شريط الإشعارات (بلاغ 2026-11-11) */
    /** تغيير طبعة التفسير الافتراضية — قسم «التفاسير» (v1.81) */
    /** بلاطة الإعدادات السريعة — مفتاحٌ مستقلٌّ عن الإشعار (v1.82) */
    onSetQuickTile: (Boolean) -> Unit,
    onSetTafsirEdition: (String) -> Unit,
    onSetQuickNotification: (Boolean) -> Unit,
    /** التحديد التلقائي للموقع في الخلفية (بلاغ 2026-11-11) */
    onSetAutoLocation: (Boolean) -> Unit,
    /** حفظ موقعٍ يدوي من القوائم المتدرجة (بلاغ 2026-11-11) */
    onSetManualLocation: (String, Double, Double) -> Unit,
    /** حفظ آخر صفحة مصحف — المصحف يفتح مكمنه الذي تركه القارئ (alpha49) */
    onSaveMushafPage: (Int) -> Unit,
    /** حفظ علامة مرجعية على آية أو مسحها — سورة صفر للمسح (alpha51) */
    onSetMushafBookmark: (Int, Int, Int) -> Unit,
    /** آيات الحفظ الميسر المعلّمة — سلاسل «سورة:آية» (alpha53) */
    hifzMemorized: Set<String>,
    /** تعليم آيات محفوظة أو مسح التعليم — الحفظ الميسر (alpha53) */
    onSetMushafHifz: (Int, List<Int>, Boolean) -> Unit,
    /** خطبة الجمعة — العنوان والنص والصور المحفوظة (alpha54) */
    khutbahTitle: String,
    khutbahText: String,
    khutbahImages: List<String>,
    /** حفظ خطبة الجمعة المكتوبة */
    onSetKhutbah: (String, String) -> Unit,
    onAddKhutbahSavedSermon: (String, String) -> Unit,
    onUpdateKhutbahSavedSermon: (String, String, String) -> Unit,
    onDeleteKhutbahSavedSermon: (String) -> Unit,
    onSelectKhutbahSavedSermon: (String) -> Unit,
    /** استيراد صورة إلى الخطبة */
    onImportKhutbahImage: (android.net.Uri) -> Unit,
    /** حذف صورة من الخطبة */
    onDeleteKhutbahImage: (String) -> Unit,
    /** زر خطبة الجمعة في الرئيسية مفعّل؟ — قسم «خطبة الجمعة» (alpha56) */
    khutbahEnabled: Boolean,
    /** تفعيل/إيقاف زر خطبة الجمعة */
    onSetKhutbahEnabled: (Boolean) -> Unit,
    /** عرض الخطبة بالشاشة الكاملة — الحالة مرفوعة إلى الجذر كي يُخفى مزلاج الثيم أثناءها */
    khutbahOpen: Boolean,
    onKhutbahOpenChange: (Boolean) -> Unit,
    /** معرّف الشيخ المختار — قسم «أصوات الشيخ» في الإعدادات */
    reciterId: String,
    /** تغيير الشيخ المختار */
    onSetReciter: (String) -> Unit,
    adhanPrefs: com.sawan4art.noor.data.AdhanPrefs,
    adhanActions: AdhanActions,
    updateState: UpdateUiState,
    /** حالة تنزيل التحديث داخل التطبيق (alpha48) */
    downloadState: DownloadState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    /** نظام قوالب الخطبة (أمر المالك 2026-12-26): قوالب المقدمة والخاتمة والهياكل */
    khutbahIntroTemplates: List<KhutbahTemplate>,
    khutbahConclusionTemplates: List<KhutbahTemplate>,
    onSetKhutbahIntroTemplates: (List<KhutbahTemplate>) -> Unit,
    onSetKhutbahConclusionTemplates: (List<KhutbahTemplate>) -> Unit,
    onImportKhutbahTemplates: (List<KhutbahTemplate>, List<KhutbahTemplate>) -> Unit,
    /** **المحرر الكامل الشاشة** (أمر المالك 2026-12-28 البند ٢) — الحالة والبذرة والأفعال */
    khutbahEditorOpen: Boolean,
    khutbahEditorSeed: KhutbahEditorSeed?,
    onOpenKhutbahEditor: (KhutbahEditorSeed?) -> Unit,
    onKhutbahEditorSeedConsumed: () -> Unit,
    onShowKhutbahDisplay: () -> Unit,
    onDismissKhutbahEditor: () -> Unit,
    /** **العارض المكبَّر للصور** (البند ٤) */
    khutbahViewerImage: String?,
    onZoomKhutbahImage: (String) -> Unit,
    onDismissKhutbahViewer: () -> Unit,
    /** **استبدال صورة موجودة** (البند ٤) */
    onReplaceKhutbahImage: (String, android.net.Uri) -> Unit,
    /** **vc50152 — البند ٣** — التقويم مرفوعٌ إلى الجذر: فتحه يخفي مزلاج
     * الثيم («اسحب او اضغط») وشريط التنقل معاً */
    calendarOpen: Boolean,
    calendarHijri: Boolean,
    onOpenCalendar: (Boolean) -> Unit,
    onCloseCalendar: () -> Unit,
    /** **vc50152 — البند ١** — قارئا الحديث والأذكار الكاملان: الحالة
     * مرفوعةٌ والقارئ تراكبٌ من الجذر بدل Dialog مستقل منزاح البرواز */
    hadithReading: HadithReading?,
    onOpenHadithReading: (HadithReading) -> Unit,
    onCloseHadithReading: () -> Unit,
    azkarExpanded: AzkarItem?,
    onExpandAzkar: (AzkarItem?) -> Unit,
    /** **البند ١-هـ** — ضبط/حذف تنبيه يومٍ من التقويم */
    onSetCalendarAlert: (com.sawan4art.noor.domain.calendar.CalendarAlert) -> Unit,
    onDeleteCalendarAlert: (String) -> Unit,
) {

    // v1.89 — تفضيلات التحديث التلقائي (مفعّل؟ وشبكته: وايفاي فقط/أي شبكة)
    val appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val updateRepo = remember { SettingsRepository(appCtx) }
    val updateAutoPrefs by updateRepo.updatePrefs
        .collectAsStateWithLifecycle(com.sawan4art.noor.data.UpdatePrefs())
    val updatePrefsScope = rememberCoroutineScope()
    // الغمر داخل المصحف — تحدَّث من شاشة المصحف نفسها وتُطفأ عند
    // تغيير التبويب كي لا يبقى الشريط مخفياً خارج القراءة
    var mushafImmersive by remember { mutableStateOf(false) }
    // khutbahOpen معلَمٌ مرفوعٌ من الجذر كي يُخفى مزلاج الثيم أثناء العرض (v2.5.4)
    // **vc50151 — البند ٢** — التقويمان مرفوعان إلى الجذر: عرضهما يخفي
    // شريط التنقل السفلي ويضبّب خلفية الشاشة خلفه بنسبة ٧٥٪، والتراكب
    // يُرسَم فوق كل شيءٍ في جذر التطبيق نفسه (عين رفع الخطبة v2.5.4)
    // **vc50152** — التقويم الآن في الجذر نفسه مع قارئي الحديث والأذكار
    // (البند ٣: فتح التقويم يخفي مزلاج الثيم كذلك)
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LaunchedEffect(tab) { if (tab != NoorTab.QURAN) mushafImmersive = false }
        LiquidNavScaffold(
            // **vc50151 — البند ٢: الخلفية الضبابية ٧٥٪** — الضباب يلفّ
            // واجهة التطبيق كلها (المحتوى والشريط) طالما التقويم مفتوح،
            // والتراكب نفسه خارجه فلا يتضبّب
            modifier = if (calendarOpen) Modifier.blur(CALENDAR_BLUR) else Modifier,
            selectedTab = tab,
            onSelectTab = onTab,
            // شريط التنقل يختفي في صفحة قراءة المصحف فقط (v1.83 بلاغ
            // المالك: «شريط التنقل يختفي في صفحه المصحف فقط و يظهر مره
            // اخرى عند الرجوع … مع ظهور صفحه اختيار السوره») والصفحة
            // بكامل الشاشة من أولها إلى آخرها — **vc50151 البند ٢**:
            // ويختفي كذلك أثناء عرض التقويم (الهجري أو الميلادي) بأمر
            // المالك «عند فتح التقويم يجب إخفاء شريط التنقل السفلي»
            hideBar = (tab == NoorTab.QURAN && mushafImmersive) ||
                (tab == NoorTab.PRAYER && calendarOpen),
        ) {
            // الانزلاق الاتجاهي: التبويب «الأبعد يمينًا» في RTL يعني انزلاقًا لليسار
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val rtl = AppDirection == LayoutDirection.Rtl
                    val forward = targetState.ordinal > initialState.ordinal
                    val visual = if (forward != rtl) 1 else -1
                    (slideInHorizontally(tween(300)) { it / 3 * visual } +
                        fadeIn(tween(240))) togetherWith (
                        slideOutHorizontally(tween(260)) { -it / 4 * visual } +
                            fadeOut(tween(180))
                        )
                },
                label = "noorNavigation",
            ) { target ->
                when (target) {
                    NoorTab.PRAYER -> HomeScreen(
                        state = uiState,
                        locating = locating,
                        onDetectLocation = onDetectLocation,
                        isDark = isDark,
                        khutbahEnabled = khutbahEnabled,
                        khutbahOpen = khutbahOpen,
                        onKhutbahOpenChange = onKhutbahOpenChange,
                        // **vc50151 — البند ٢** — التقويمان من الجذر
                        onOpenCalendar = { hijri -> onOpenCalendar(hijri) },
                    )
                    NoorTab.TASBIH -> MisbahaScreen()
                    NoorTab.ADHKAR -> AzkarScreen(
                        onExitTab = { onTab(NoorTab.PRAYER) },
                        expandedItem = azkarExpanded,
                        onExpandItem = onExpandAzkar,
                    )
                    NoorTab.HADITH -> HadithScreen(
                        readingHadith = hadithReading,
                        onOpenHadith = onOpenHadithReading,
                        onCloseHadith = onCloseHadithReading,
                    )
                    NoorTab.SETTINGS -> SettingsScreen(
                        settings = uiState.settings,
                        initialSection = settingsSectionHint,
                        initialWidgetId = settingsWidgetIdHint,
                        locating = locating,
                        onDetectLocation = onDetectLocation,
                        onSetQuickNotification = onSetQuickNotification,
                        onSetTafsirEdition = onSetTafsirEdition,
                        onSetQuickTile = onSetQuickTile,
                        onSetAutoLocation = onSetAutoLocation,
                        onSetManualLocation = onSetManualLocation,
                        onSetMethod = onSetMethod,
                        onSetHanafi = onSetHanafi,
                        onSetAccent = onSetAccent,
                        onSetPrimary = onSetPrimary,
                        adhanPrefs = adhanPrefs,
                        adhanActions = adhanActions,
                        updateState = updateState,
                        downloadState = downloadState,
                        onCheckUpdates = onCheckUpdates,
                        onDownloadUpdate = onDownloadUpdate,
                        autoUpdateEnabled = updateAutoPrefs.autoUpdateEnabled,
                        autoUpdateWifiOnly = updateAutoPrefs.autoUpdateWifiOnly,
                        onSetAutoUpdate = { enabled, wifiOnly ->
                            updatePrefsScope.launch { updateRepo.setAutoUpdate(enabled, wifiOnly) }
                        },
                        khutbahIntroTemplates = khutbahIntroTemplates,
                        khutbahConclusionTemplates = khutbahConclusionTemplates,
                        onSetKhutbahIntroTemplates = onSetKhutbahIntroTemplates,
                        onSetKhutbahConclusionTemplates = onSetKhutbahConclusionTemplates,
                        onImportKhutbahTemplates = onImportKhutbahTemplates,
                        reciterId = reciterId,
                        onSetReciter = onSetReciter,
                        khutbahEnabled = khutbahEnabled,
                        onSetKhutbahEnabled = onSetKhutbahEnabled,
                        // مركز تعديل الخطبة انتقل للإعدادات كلّه (alpha57)
                        khutbahTitle = khutbahTitle,
                        khutbahText = khutbahText,
                        khutbahImages = khutbahImages,
                        onSetKhutbah = onSetKhutbah,
                        khutbahSavedSermons = uiState.settings.khutbahSavedSermons,
                        onUpdateKhutbahSavedSermon = onUpdateKhutbahSavedSermon,
                        onDeleteKhutbahSavedSermon = onDeleteKhutbahSavedSermon,
                        onSelectKhutbahSavedSermon = onSelectKhutbahSavedSermon,
                        onOpenKhutbahEditor = onOpenKhutbahEditor,
                    )
                    NoorTab.QIBLA -> QiblaScreen(settings = uiState.settings)
                    NoorTab.QURAN -> MushafScreen(
                        tafsirEdition = uiState.settings.tafsirEdition,
                        onSetTafsirEdition = onSetTafsirEdition,
                        initialPage = uiState.settings.mushafPage,
                        bookmarkSura = uiState.settings.mushafBookmarkSura,
                        bookmarkAyah = uiState.settings.mushafBookmarkAyah,
                        bookmarkPage = uiState.settings.mushafBookmarkPage,
                        reciterId = reciterId,
                        hifzMemorized = hifzMemorized,
                        onSavePage = onSaveMushafPage,
                        onSetBookmark = onSetMushafBookmark,
                        onSetHifz = onSetMushafHifz,
                        onBack = { onTab(NoorTab.PRAYER) },
                        onImmersive = { immersive -> mushafImmersive = immersive },
                    )
                }
            }
        }

        // **vc50151 — البند ٢: التقويمان فوق كل شيء** — يُرسمان من جذر
        // NoorApp فوق شريط التنقل المخفي وخلفية الرئيسية المضبَّبة،
        // ووضوحُ شبكته محسَّنٌ في CalendarOverlay نفسها (البند ٢)
        if (calendarOpen) {
            CalendarOverlay(
                hijri = calendarHijri,
                onDismiss = onCloseCalendar,
                alerts = uiState.settings.calendarAlerts,
                onSaveAlert = onSetCalendarAlert,
                onDeleteAlert = onDeleteCalendarAlert,
            )
        }

        // **vc50152 — البند ١: قارئا الحديث والأذكار الكاملان فوق كل شيء** —
        // تراكبان داخل نافذة التطبيق نفسها (عين خطبة الجمعة v2.5.4):
        // كانتا نافذتَي Dialog مستقلتين تُنسَّقان أعرضَ من الشاشة مع RTL
        // وedge-to-edge فينزاح بروازهما يميناً عن المنتصف — والتراكبان
        // لا يُزاحان أبداً فالبرواز متمركزٌ بهوامش متساوية يميناً ويساراً
        azkarExpanded?.let { item ->
            FullScreenAzkarReader(
                item = item,
                onDismiss = { onExpandAzkar(null) },
            )
        }
        hadithReading?.let { reading ->
            FullScreenHadithReader(
                hadith = reading.hadith,
                bookName = reading.bookName,
                onDismiss = onCloseHadithReading,
            )
        }

        // **المحرر الكامل الشاشة لكتابة الخطبة** — تراكبٌ داخل نافذة التطبيق
        // نفسها فوق شريط التنقل (أمر المالك 2026-12-28 البند ٢) — يُرسَم
        // **قبل** شاشة العرض الكاملة فتغطيه زرُ «عرض» لحظةً فتُقرأ الخطبة
        if (khutbahEditorOpen) {
            KhutbahEditorSheet(
                savedTitle = khutbahTitle,
                savedText = khutbahText,
                savedImages = khutbahImages,
                introTemplates = khutbahIntroTemplates,
                conclusionTemplates = khutbahConclusionTemplates,
                onSetKhutbah = onSetKhutbah,
                onAddSavedSermon = onAddKhutbahSavedSermon,
                onImportImage = onImportKhutbahImage,
                onReplaceImage = onReplaceKhutbahImage,
                onDeleteImage = onDeleteKhutbahImage,
                seed = khutbahEditorSeed,
                onSeedConsumed = onKhutbahEditorSeedConsumed,
                onShow = onShowKhutbahDisplay,
                onDismiss = onDismissKhutbahEditor,
                onZoomImage = onZoomKhutbahImage,
            )
        }

        // خطبة الجمعة بالشاشة الكاملة — تراكبٌ أخِر داخل الـSurface فيغطي
        // شريط التنقل وكل ما عداه، داخل نافذة التطبيق نفسها لا نافذة مستقلة
        // تُزاح (v2.5.4 — بلاغ المالك بلقطة الشاشة 2026-12-25)
        if (khutbahOpen) {
            KhutbahDisplaySheet(
                savedTitle = khutbahTitle,
                savedText = khutbahText,
                savedImages = khutbahImages,
                onZoomImage = onZoomKhutbahImage,
                onDismiss = { onKhutbahOpenChange(false) },
                // vc50146 البند ٤ — سطر «اضغط لكتابة الخطبة الآن» في الشاشة
                // الفارغة يغلق العرض ويفتح محرر خطبة الجمعة مباشرةً (بلا بذرة
                // — خطبة اليوم كما هي، كما يفعل زر الكتابة في مركز الخطبة)
                onOpenEditor = {
                    onKhutbahOpenChange(false)
                    onOpenKhutbahEditor(null)
                },
            )
        }

        // **العارض المكبَّر للصور** — تراكبٌ فوق الجميع (البند ٤)
        if (khutbahViewerImage != null) {
            KhutbahImageViewer(
                fileName = khutbahViewerImage!!,
                onDismiss = onDismissKhutbahViewer,
            )
        }
    }
}
