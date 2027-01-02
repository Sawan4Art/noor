package com.sawan4art.noor.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.BuildConfig
import kotlinx.coroutines.launch
import com.sawan4art.noor.data.AdhanPrefs
import com.sawan4art.noor.data.NoorSettingsState
import com.sawan4art.noor.data.update.DownloadState
import com.sawan4art.noor.data.update.UpdateUiState
import com.sawan4art.noor.data.update.UpdateNotifier
import com.sawan4art.noor.domain.mushaf.QuranReciters
import com.sawan4art.noor.domain.prayer.CalculationMethod
import com.sawan4art.noor.domain.khutbah.KhutbahSavedSermon
import com.sawan4art.noor.domain.khutbah.KhutbahTemplate
import com.sawan4art.noor.ui.home.KhutbahEditorContent
import com.sawan4art.noor.ui.home.KhutbahEditorSeed
import com.sawan4art.noor.ui.icons.NoorIcons
import com.sawan4art.noor.ui.settings.adhan.AdhanActions
import com.sawan4art.noor.ui.settings.adhan.AdhanSection
import com.sawan4art.noor.ui.theme.AccentPalette
import com.sawan4art.noor.ui.theme.LiquidDeveloperBadge
import com.sawan4art.noor.ui.theme.NoorPageTitle
import java.util.Locale

/**
 * الإعدادات — كل قسمٍ في صفحته الخاصة (alpha28 توجيه المالك:
 * «عايز كل قسم في الاعدادت يكون له صفحه لوحده»):
 *
 * الصفحة الرئيسية قائمة أقسام بملخصاتها الحية (المدينة، الطريقة
 * المختارة ومذهب العصر معها، اسم اللون وحالة الأساسي، حالة التحديث)
 * وكل قسم يفتح صفحته الخاصة بزر رجوع يصعد خطوة واحدة — التنقل الداخلي
 * على نمط تبويب الأذكار نفسه (الرجوع يعود للقائمة ولا يسرقه معالج
 * NoorApp لأن آخر معالج مُركَّب هو الأسبق).
 *
 * alpha34 بتوجيه المالك:
 * 1) «صفحه مذهب العصر ضيفه داخل صفحه طريقه حساب المواقيت» — قائمة
 *    مذهب العصر انتقلت داخل صفحة طريقة الحساب فأُلغيت صفحتها المستقلة.
 * 2) «عايز الوان الون الاساسي داخل صفح الوان التطبيق و عند الضغط على
 *    زر الحالي يتبع اللون تختفي قائمه الالوان الثانيه و عند فصله تظهر
 *    قائمه الالوان الاخرى مره اخرى و عند اختيار نفس الون في القائمتين
 *    يتم تلقائى تفعيل زر الحالى يتبع اللون» — قائمة اللون الأساسي
 *    انتقلت داخل صفحة ألوان التطبيق: زر «الحالي» يطوي القائمة الثانية
 *    ويُظهرها عند فصله، واختيار اللون نفسه في القائمتين يفعّل الزر
 *    تلقائياً لأن التطابق يعني أن الأساسي يتبع أصلاً.
 */
@Composable
fun SettingsScreen(
    settings: NoorSettingsState,
    /** القسم المطلوب فتحه مباشرة — ضغطة الويدجت تفتح قسمها (alpha63) */
    initialSection: String = "home",
    /** ومعرّف الويدجت المضغوطة — قسم الويدجت يحرّر تخصيصها هي
     *  (الأشكال الستة — بلاغ المالك 2026-11-11)، وسالبٌ يعني العام */
    initialWidgetId: Int = -1,
    locating: Boolean,
    onDetectLocation: () -> Unit,
    onSetMethod: (CalculationMethod) -> Unit,
    onSetHanafi: (Boolean) -> Unit,
    onSetAccent: (String) -> Unit,
    /** اللون الأساسي المستقل — نص فارغ يعني «الحالي» (يتبع لون التطبيق) */
    onSetPrimary: (String) -> Unit,
    adhanPrefs: AdhanPrefs,
    adhanActions: AdhanActions,
    updateState: UpdateUiState,
    /** حالة تنزيل التحديث داخل التطبيق (alpha48) */
    downloadState: DownloadState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    /**
     * **التحديث التلقائي** (v1.89): مفعّل؟ وعلى أي شبكة؟ — وايفاي فقط
     * افتراضياً أو أي شبكةٍ ببيانات المحمول.
     */
    autoUpdateEnabled: Boolean,
    autoUpdateWifiOnly: Boolean,
    onSetAutoUpdate: (enabled: Boolean, wifiOnly: Boolean) -> Unit,
    /** معرّف الشيخ المختار لتلاوة المصحف (alpha54) */
    reciterId: String,
    /** تغيير الشيخ المختار — قسم «أصوات الشيوخ» */
    onSetReciter: (String) -> Unit,
    /** تغيير طبعة التفسير الافتراضية — قسم «التفاسير» (v1.81) */
    onSetTafsirEdition: (String) -> Unit,
    /** بلاطة الإعدادات السريعة — مفتاحٌ مستقلٌّ عن الإشعار (v1.82) */
    onSetQuickTile: (Boolean) -> Unit,
    /** زر خطبة الجمعة في الرئيسية مفعّل؟ — قسم «خطبة الجمعة» (alpha56) */
    khutbahEnabled: Boolean,
    /** تفعيل/إيقاف زر خطبة الجمعة */
    onSetKhutbahEnabled: (Boolean) -> Unit,
    /** مركز تعديل الخطبة (alpha57) — العنوان والنص والصور المحفوظة */
    khutbahTitle: String,
    khutbahText: String,
    khutbahImages: List<String>,
    /** حفظ خطبة الجمعة المكتوبة */
    onSetKhutbah: (String, String) -> Unit,
    khutbahSavedSermons: List<KhutbahSavedSermon>,
    onUpdateKhutbahSavedSermon: (String, String, String) -> Unit,
    onDeleteKhutbahSavedSermon: (String) -> Unit,
    onSelectKhutbahSavedSermon: (String) -> Unit,
    /** قوالب المقدمة — نظام القوالب (أمر المالك 2026-12-26) */
    khutbahIntroTemplates: List<KhutbahTemplate>,
    /** قوالب الخاتمة — بنفس مبدأ قوالب المقدمة */
    khutbahConclusionTemplates: List<KhutbahTemplate>,
    /** حفظ قوالب المقدمة */
    onSetKhutbahIntroTemplates: (List<KhutbahTemplate>) -> Unit,
    /** حفظ قوالب الخاتمة */
    onSetKhutbahConclusionTemplates: (List<KhutbahTemplate>) -> Unit,
    /** استيراد حزمة القوالب كاملة (تأكيدٌ قبلها) */
    onImportKhutbahTemplates: (List<KhutbahTemplate>, List<KhutbahTemplate>) -> Unit,
    /** فتح المحرر الكامل الشاشة — البند ٢ من أمر المالك 2026-12-28 */
    onOpenKhutbahEditor: (KhutbahEditorSeed?) -> Unit,
    /** إشعار التشغيل السريع — شريط الإشعارات (بلاغ 2026-11-11) */
    onSetQuickNotification: (Boolean) -> Unit,
    /** التحديد التلقائي للموقع في الخلفية (بلاغ 2026-11-11) */
    onSetAutoLocation: (Boolean) -> Unit,
    /** حفظ موقعٍ يدوي من القوائم المتدرجة (بلاغ 2026-11-11) */
    onSetManualLocation: (String, Double, Double) -> Unit,
) {
    // الروابط الداخلية: home ← location / method / adhan / colors / voices / khutbah / widgets / updates
    // وinitialSection يفتح قسماً مباشرةً — ضغطة الويدجت تفتح قسمها (alpha63)
    var section by rememberSaveable(initialSection) { mutableStateOf(initialSection) }
    // v1.93 — بلاغ المالك: «ازرار الرجوع في بعض الصفحات ترجع
    // خطوتان مره واحده لا خليها ترجع للصفحه التي قبلها مباشره» —
    // رجوعُ النظام يصعد درجةً واحدةً كزر الرجوع بالسهم تماماً
    val sectionParent = when (section) {
        "general-quick-notification", "general-quick-tile",
        "general-prophet", "reminder", "mute", -> "general"
        else -> "home"
    }
    BackHandler(enabled = section != "home") { section = sectionParent }

    // **البند ٥ — استعادة موضع التمرير عند الرجوع** (توجيه المالك
    // 2027-01-02): حالةُ تمرير قائمة الأقسام وحالات صفحات الأقسام
    // مرفوعةٌ إلى مستوى شاشة الإعدادات التي تبقى مركّبةً أثناء التنقل
    // بينها — فالرجوع من قسمٍ في آخر الصفحة يعرض قائمة الإعدادات بنفس
    // الموضع الأخير لا من أولها، والرجوع من قسمٍ فرعيٍّ يعرض قسمه
    // الأب بموضعه الأخير أيضاً (لكل قسمٍ حالةٌ مستقلةٌ بمعرّفه).
    val homeScroll = remember { androidx.compose.foundation.ScrollState(0) }
    val sectionScrolls = remember { mutableMapOf<String, androidx.compose.foundation.ScrollState>() }
    val sectionScroll = sectionScrolls.getOrPut(section) {
        androidx.compose.foundation.ScrollState(0)
    }

    when (section) {
        "location" -> SectionPage(title = "الموقع", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                LocationSection(
                    settings = settings,
                    locating = locating,
                    onDetectLocation = onDetectLocation,
                    onSetAutoLocation = onSetAutoLocation,
                    onSetManualLocation = onSetManualLocation,
                )
            }
        }
        // **v1.91 — قسم عام: كل قسمٍ منه يفتح صفحةً خاصةً به** (بلاغ
        // المالك: «انقل قسم كتم اصوات الهاتف الى قسم عام و اجعل كل قسم
        // في قسم عام يفتح صفحه خاصه بكل قسم») — الإشعار والبلاطة والنبي
        // ﷺ صفحاتٌ فرعيةٌ بلا شروحات، والكتم المنقول يفتح صفحته نفسها
        "general" -> SectionPage(title = "عام", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                SectionRow(
                    icon = NoorIcons.PrayerTimes,
                    title = "إشعار الوقت المتبقي",
                    summary = "",
                    onOpen = { section = "general-quick-notification" },
                )
                SectionRow(
                    icon = NoorIcons.StarOutline,
                    title = "بلاطة الإعدادات السريعة",
                    summary = "",
                    onOpen = { section = "general-quick-tile" },
                )
                SectionRow(
                    icon = NoorIcons.PrayerTimes,
                    title = "التنبيه قبل أو بعد الأذان",
                    summary = "",
                    onOpen = { section = "reminder" },
                )
                SectionRow(
                    icon = NoorIcons.Adhkar,
                    title = "تذكير الصلاة على النبي",
                    summary = "",
                    onOpen = { section = "general-prophet" },
                )
                // v2.3.0 — قسم جديد داخل (عام) بتوجيه المالك:
                // «قسم جديد داخل (عام) في الإعدادات لتفعيل/إيقاف التذكير بسنن الصلاة»
                SectionRow(
                    icon = NoorIcons.Adhkar,
                    title = "التذكير بسنن الصلاة",
                    summary = "",
                    onOpen = { section = "general-sunan" },
                )
                SectionRow(
                    icon = NoorIcons.Moon,
                    title = "كتم أصوات الهاتف",
                    summary = "",
                    onOpen = { section = "mute" },
                )
            }
        }
        // صفحة عام الفرعية ١ — مفتاح إشعار الوقت المتبقي وحده
        "general-quick-notification" -> SectionPage(
            title = "إشعار الوقت المتبقي",
            onBack = { section = "general" },
            scrollState = sectionScroll,
        ) {
            SectionCard {
                QuickNotificationSection(
                    quickNotification = settings.quickNotification,
                    onSetQuickNotification = onSetQuickNotification,
                )
            }
        }
        // صفحة عام الفرعية ٢ — مفتاح البلاطة وحده
        "general-quick-tile" -> SectionPage(
            title = "بلاطة الإعدادات السريعة",
            onBack = { section = "general" },
            scrollState = sectionScroll,
        ) {
            SectionCard {
                QuickTileSection(
                    quickTile = settings.quickTile,
                    onSetQuickTile = onSetQuickTile,
                )
            }
        }
        // **صفحة عام الفرعية ٣ — تذكير الصلاة على النبي ﷺ بلا أي شرحٍ
        // وبلا اسم «صلي على محمد»** (بلاغ المالك v1.91: «شيل الشروحات
        // الموجوده في قسم التذكير بالصلاه على النبي و اسم التكير صلي
        // على محمد») — المفتاح والفاصل وحدهما والضغطة تعزّم الصوت
        // فوراً (عقد v1.87 باقٍ)
        "general-prophet" -> SectionPage(
            title = "تذكير الصلاة على النبي",
            onBack = { section = "general" },
            scrollState = sectionScroll,
        ) {
            SectionCard {
                ProphetSection()
            }
        }
        // v2.3.0 — صفحة عام الفرعية — التذكير بسنن الصلاة (اختياري)
        "general-sunan" -> SectionPage(
            title = "التذكير بسنن الصلاة",
            onBack = { section = "general" },
            scrollState = sectionScroll,
        ) {
            SectionCard {
                AdhanSection(
                    adhan = adhanPrefs,
                    actions = adhanActions,
                    page = com.sawan4art.noor.ui.settings.adhan.AdhanPage.SUNAN,
                )
            }
        }
        // alpha34: مذهب العصر داخل صفحة طريقة الحساب بأمر المالك —
        // «صفحه مذهب العصر ضيفه داخل صفحه طريقه حساب المواقيت»
        "method" -> SectionPage(title = "طريقة حساب المواقيت", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                MethodSection(settings = settings, onSetMethod = onSetMethod)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "مذهب العصر",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                AsrSection(settings = settings, onSetHanafi = onSetHanafi)
            }
        }
        // صفحة الأذان والصوت — القسم الجديد: الأصوات والفواصل والجمعة والكتم
        // v1.82 (بلاغ المالك: «كل قسم في اقسام الاذان و الصوت يكون
        // داخل صفحه لوحده لعدم التشتيت يعني اعاداد الاذان يكون مدمج
        // معه الاذان و الاقامة») — خمس صفحاتٍ مستقلةٍ بدل صفحةٍ واحدة:
        // إعدادات الأذان (التشغيل + الإقامة مدمجَين) وصوته والجمعة
        // والتنبيه والكتم
        "adhan" -> SectionPage(title = "إعدادات الأذان", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                AdhanSection(
                    adhan = adhanPrefs,
                    actions = adhanActions,
                    page = com.sawan4art.noor.ui.settings.adhan.AdhanPage.SETTINGS,
                )
            }
        }
        "reminder" -> SectionPage(title = "التنبيه قبل أو بعد الأذان", onBack = { section = "general" }, scrollState = sectionScroll) {
            SectionCard {
                AdhanSection(
                    adhan = adhanPrefs,
                    actions = adhanActions,
                    page = com.sawan4art.noor.ui.settings.adhan.AdhanPage.REMINDER,
                )
            }
        }
        "mute" -> SectionPage(title = "كتم أصوات الهاتف", onBack = { section = "general" }, scrollState = sectionScroll) {
            SectionCard {
                AdhanSection(
                    adhan = adhanPrefs,
                    actions = adhanActions,
                    page = com.sawan4art.noor.ui.settings.adhan.AdhanPage.MUTE,
                )
            }
        }
        // alpha34: اللون الأساسي داخل صفحة الألوان بأمر المالك —
        // «عايز الوان الون الاساسي داخل صفح الوان التطبيق»
        "colors" -> SectionPage(title = "ألوان التطبيق", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                ColorsSection(
                    settings = settings,
                    onSetAccent = onSetAccent,
                    onSetPrimary = onSetPrimary,
                )
            }
        }
        // قسم أصوات الشيوخ — القائمة الواحدة بلا شرح (v1.86)
        "voices" -> SectionPage(title = "أصوات الشيوخ", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                QuranVoicesSection(
                    reciterId = reciterId,
                    onSetReciter = onSetReciter,
                )
            }
        }
        // قسم التفاسير — الطبعات الست وتنزيلها واختيار الافتراضية (v1.81)
        "tafasir" -> SectionPage(title = "التفاسير", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                TafsirSection(
                    currentEdition = settings.tafsirEdition,
                    onSetTafsirEdition = onSetTafsirEdition,
                )
            }
        }
        // قسم خطبة الجمعة — التفعيل + مركز التعديل كلّه (alpha57):
        // الخطب الجاهزة والمكتوبة والصور من هنا، وزر الرئيسية للعرض فقط
        "khutbah" -> SectionPage(title = "خطبة الجمعة", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                KhutbahSettingsSection(
                    enabled = khutbahEnabled,
                    onSet = onSetKhutbahEnabled,
                    savedTitle = khutbahTitle,
                    savedText = khutbahText,
                    savedImages = khutbahImages,
                    onSetKhutbah = onSetKhutbah,
                    savedSermons = khutbahSavedSermons,
                    onUpdateSavedSermon = onUpdateKhutbahSavedSermon,
                    onDeleteSavedSermon = onDeleteKhutbahSavedSermon,
                    onSelectSavedSermon = onSelectKhutbahSavedSermon,
                    introTemplates = khutbahIntroTemplates,
                    conclusionTemplates = khutbahConclusionTemplates,
                    onSetIntroTemplates = onSetKhutbahIntroTemplates,
                    onSetConclusionTemplates = onSetKhutbahConclusionTemplates,
                    onImportTemplates = onImportKhutbahTemplates,
                    onOpenEditor = onOpenKhutbahEditor,
                )
            }
        }
        // قسم الويدجت — الأشكال الستة وتخصيص كامل لكل ويدجتٍ على حدة
        "widgets" -> SectionPage(title = "الويدجت", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                WidgetSection(widgetId = initialWidgetId)
            }
        }
        // قسم عرض التلفاز — v2.1.5: الثيمات الخمسة والنص المخصص ومفاتيح
        // الشريط الثلاثة وزرّ الفتح — كلها تُحفظ في DataStore مستقل
        "tv" -> SectionPage(title = "عرض التلفاز", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                TvDisplaySection()
            }
        }
        "updates" -> SectionPage(title = "التحديثات", onBack = { section = "home" }, scrollState = sectionScroll) {
            SectionCard {
                UpdatesSection(
                    updateState = updateState,
                    downloadState = downloadState,
                    currentVersion = BuildConfig.VERSION_NAME,
                    onCheckUpdates = onCheckUpdates,
                    onDownloadUpdate = onDownloadUpdate,
                    autoUpdateEnabled = autoUpdateEnabled,
                    autoUpdateWifiOnly = autoUpdateWifiOnly,
                    onSetAutoUpdate = onSetAutoUpdate,
                )
            }
        }
        else -> SettingsHome(
            settings = settings,
            updateState = updateState,
            adhanPrefs = adhanPrefs,
            reciterId = reciterId,
            khutbahEnabled = khutbahEnabled,
            khutbahReady = khutbahTitle.isNotBlank() || khutbahImages.isNotEmpty(),
            // **البند ٥** — حالة التمرير مرفوعةٌ فقائمة الإعدادات تعود
            // بنفس الموضع الأخير عند الرجوع من أي قسم
            scrollState = homeScroll,
            onOpen = { section = it },
        )
    }
}

/** قائمة الأقسام — صفحة الإعدادات الرئيسية: كل قسم صفٌ بملخصه الحي */
@Composable
private fun SettingsHome(
    settings: NoorSettingsState,
    updateState: UpdateUiState,
    adhanPrefs: AdhanPrefs,
    reciterId: String,
    khutbahEnabled: Boolean,
    khutbahReady: Boolean,
    /** **البند ٥** — حالة التمرير مرفوعةٌ فتُستعاد عند الرجوع */
    scrollState: androidx.compose.foundation.ScrollState,
    onOpen: (String) -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        // alpha39 (بلاغ المالك: «في نص تحت كلمه الاعدادت … النص ده شيله
        // و اكتفي بكلمه الاعدادت اللي هي عنوان الصفحه») — العنوان وحده
        // داخل إطار NoorPageTitle والنص التوضيحي أُزيل تماماً
        NoorPageTitle(text = "الإعدادات")
        Spacer(Modifier.height(16.dp))

        SectionRow(
            icon = Icons.Filled.LocationOn,
            title = "الموقع",
            summary = settings.city,
            onOpen = { onOpen("location") },
        )
        SectionRow(
            icon = androidx.compose.material.icons.Icons.Filled.Settings,
            title = "عام",
            summary = "الإشعار السريع والبلاطة وتذكير الصلاة على النبي وكتم أصوات الهاتف",
            onOpen = { onOpen("general") },
        )
        SectionRow(
            icon = NoorIcons.PrayerTimes,
            title = "طريقة حساب المواقيت",
            summary = methodSummary(settings),
            onOpen = { onOpen("method") },
        )
        SectionRow(
            icon = NoorIcons.Mosque,
            title = "إعدادات الأذان",
            summary = adhanSummary(adhanPrefs),
            onOpen = { onOpen("adhan") },
        )
        SectionRow(
            icon = NoorIcons.QuranVoice,
            title = "أصوات الشيوخ",
            summary = reciterSummary(reciterId),
            onOpen = { onOpen("voices") },
        )
        SectionRow(
            icon = NoorIcons.QuranTafsir,
            title = "التفاسير",
            summary = "الطبعات الست مدمجةٌ داخل التطبيق — اختر افتراضيتك من هنا",
            onOpen = { onOpen("tafasir") },
        )
        SectionRow(
            icon = NoorIcons.Minbar,
            title = "خطبة الجمعة",
            summary = when {
                !khutbahEnabled -> "متوقفة — زر الخطبة مخفي عن الرئيسية"
                khutbahReady -> "جاهزة — تُحرَّر من هنا وتُعرض من زر الرئيسية يوم الجمعة"
                else -> "اكتب خطبتك وأضف صورها — والعرض من زر الرئيسية"
            },
            onOpen = { onOpen("khutbah") },
        )
        SectionRow(
            icon = NoorIcons.WidgetPhone,
            title = "الويدجت",
            summary = "ويدجت واحدة قابلة للتخصيص بالكامل — العناصر والألوان والشفافية والفقاعات",
            onOpen = { onOpen("widgets") },
        )
        // قسم عرض التلفاز — v2.1.5 (بلاغ المالك: قسمٌ جديدٌ كاملٌ بالثيمات
        // والنص المخصص ومفاتيح الشريط الثلاثة وزرّ فتح الشاشة)
        SectionRow(
            icon = NoorIcons.ScreenCast,
            title = "عرض التلفاز",
            summary = "شاشة الآيات بأسلوب قنوات القرآن — خمسة ثيمات فاخرة وشريطٌ للعدّاد والمواقيت ونصك المخصص",
            onOpen = { onOpen("tv") },
        )
        SectionRow(
            icon = NoorIcons.Palette,
            title = "ألوان التطبيق",
            summary = colorsSummary(settings),
            accentDot = AccentPalette.byId(settings.accentId).day.primary,
            onOpen = { onOpen("colors") },
        )
        SectionRow(
            icon = NoorIcons.Update,
            title = "التحديثات",
            summary = updatesSummary(updateState),
            onOpen = { onOpen("updates") },
        )

        Spacer(Modifier.height(24.dp))
        // توقيع المطور (alpha39 — بلاغ المالك: «اعاده البناء الاصليه بلغه
        // كوتلن ده شيله و استبدله باسم المطور و اسمه Yousef Sawan و تحته
        // رقم اصدار النسخه») — الاسم داخل الإطار السائل الحي المستطيل
        // (LiquidDeveloperBadge) وتحته رقم الإصدار وحده
        LiquidDeveloperBadge(
            name = "Yousef Sawan",
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(10.dp))
        // زر الشكاوى والمقترحات (alpha56 — بلاغ المالك: «عايز اضيف تحت
        // اسم المطور زر شكاوى و مقترحات و ده الايميل الخاص») — يفتح
        // تطبيق البريد على العنوان المعتمد والعنوان جاهز مكتوباً
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            ),
            onClick = {
                runCatching {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:yousefsawan940@gmail.com")
                        putExtra(Intent.EXTRA_SUBJECT, "شكاوى ومقترحات — نور المسلم")
                    }
                    context.startActivity(
                        Intent.createChooser(intent, "شكاوى ومقترحات")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Icon(
                    imageVector = NoorIcons.QuranCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    // **v2.5.0 — «الدعم الفني»** بأمر المالك (في صفحة
                    // الإعدادات فقط) بدل «الشكاوى والمقترحات»
                    text = "الدعم الفني",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        // زر «تقرير آخر عطل» محذوف (alpha63 — بلاغ المالك: «ازل زر
        // اخر عطل») — دفتر الأعطال باقٍ يكتب أثر أي انهيارٍ خلفياً
        // بلا زرٍ في الواجهة.

        Spacer(Modifier.height(6.dp))
        Text(
            text = "الإصدار ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(116.dp)) // مساحة شريط التنقل الزجاجي العائم
    }
}

/** ملخص التحديث في القائمة — لغة مفهومة من غير فتح الصفحة */
private fun updatesSummary(state: UpdateUiState): String = when (state) {
    is UpdateUiState.Available -> "تحديث جديد متاح: ${state.info.versionName}"
    is UpdateUiState.Failed -> "تعذّر الفحص — افتح الصفحة لإعادة المحاولة"
    else -> "أنت على أحدث نسخة — والفحص تلقائي عند فتح التطبيق"
}

/** ملخص قسم أصوات الشيوخ — اسم الشيخ المختار وعلامة الصوت المحمَّل */
private fun reciterSummary(reciterId: String): String {
    val name = QuranReciters.byId(reciterId).name
    return "تلاوة المصحف بصوت: $name — والتنزيل للجهاز من القسم"
}

/** ملخص قسم الأذان في القائمة — الحالة والصوت الحالي بلا فتح الصفحة */
private fun adhanSummary(adhan: AdhanPrefs): String {
    if (!adhan.enabled) return "متوقف — افتح الصفحة لتشغيل الأذان"
    val voice = if (adhan.adhanVoice == "custom") {
        adhan.customAdhanName.ifEmpty { "صوت من الهاتف" }
    } else if (adhan.adhanVoice == "notification") {
        "نغمة إشعارات الهاتف"
    } else {
        com.sawan4art.noor.domain.adhan.AdhanVoices.adhanById(adhan.adhanVoice).name
    }
    return if (adhan.iqamahEnabled) {
        "مفعّل مع الإقامة — $voice"
    } else {
        "مفعّل — $voice"
    }
}

/**
 * صف قسمٍ في القائمة — بنية بطاقات مجموعات الأذكار نفسها: أيقونة في
 * مربع متدرّج، عنوان وملخص حي، وسهم الدخول في اتجاه القراءة.
 */
@Composable
private fun SectionRow(
    icon: ImageVector,
    title: String,
    summary: String,
    accentDot: Color? = null,
    onOpen: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = scheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = scheme.outline.copy(alpha = 0.28f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clickable(onClick = onOpen),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(
                        brush = Brush.linearGradient(
                            listOf(
                                scheme.primaryContainer.copy(alpha = 0.75f),
                                scheme.secondaryContainer.copy(alpha = 0.75f),
                            ),
                        ),
                        shape = RoundedCornerShape(15.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    if (accentDot != null) {
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = CircleShape, color = accentDot, modifier = Modifier.size(16.dp)) {}
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "فتح",
                tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** صفحة قسمٍ — ترويسة برجوع يصعد خطوةً واحدة ومحتوى قابل للسحب */
@Composable
private fun SectionPage(
    title: String,
    onBack: () -> Unit,
    /** **البند ٥** — حالة التمرير مرفوعةٌ فتُستعاد عند الرجوع */
    scrollState: androidx.compose.foundation.ScrollState,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = scheme.primary,
                )
            }
            // alpha39: عنوان الصفحة داخل إطار NoorPageTitle (توجيه المالك:
            // «عايز كل عناوين الصفحات تكون داخل اطار متماشي مع تصميم التطبيق»)
            NoorPageTitle(text = title)
        }
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState),
        ) {
            content()
            Spacer(Modifier.height(116.dp)) // مساحة شريط التنقل الزجاجي العائم
        }
    }
}

/** بطاقة القسم الواحد داخل صفحته — بلا عنوان مكرر فوقه */
@Composable
private fun SectionCard(
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

// ===== محتوى الأقسام الخمسة — كامل إعدادات المرحلة الأولى =====

/** قسم الموقع — ثلاث مجموعاتٍ مرتبةٍ: التلقائي في الخلفية واليدوي والفوري */
@Composable
private fun LocationSection(
    settings: NoorSettingsState,
    locating: Boolean,
    onDetectLocation: () -> Unit,
    onSetAutoLocation: (Boolean) -> Unit,
    onSetManualLocation: (String, Double, Double) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var showBackgroundPermissionDialog by remember { mutableStateOf(false) }
    var showPermissionSettingsDialog by remember { mutableStateOf(false) }

    fun hasForegroundLocation(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasBackgroundLocation(): Boolean =
        Build.VERSION.SDK_INT < 29 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    val appSettingsIntent = remember(context) {
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
    }

    val appSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (hasForegroundLocation() && hasBackgroundLocation()) {
            onSetAutoLocation(true)
        }
    }

    val foregroundPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        if (hasForegroundLocation()) {
            if (hasBackgroundLocation()) onSetAutoLocation(true)
            else showBackgroundPermissionDialog = true
        } else {
            showPermissionSettingsDialog = true
        }
    }

    val backgroundPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && hasForegroundLocation()) onSetAutoLocation(true)
        else showPermissionSettingsDialog = true
    }

    Column {
        // ===== المجموعة الأولى: الموقع الحالي =====
        SettingLabel("موقعك الحالي")
        Text(
            text = settings.city,
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurface,
        )
        Text(
            text = String.format(Locale.US, "%.4f° ، %.4f°", settings.latitude, settings.longitude),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(18.dp))

        // ===== المجموعة الثانية: التحديد التلقائي في الخلفية — بلاغ
        // المالك 2026-11-11: «زر تحديد الموقع تلقائى اذا تم تفعيله سيتم
        // كل مره فيها فتح الموقع و يوجد اتصال انترنت في الهاتف سواء
        // فتحت التطبيق ام لا… يعني التطبيق لازم يشتغل في الخلفيه»
        SettingLabel("التحديد التلقائي — في الخلفية")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.primary.copy(alpha = 0.08f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "تحديد الموقع تلقائياً",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
                Text(
                    text = "كل ربع ساعة وفي الهاتف اتصال: يُقرأ الموقع وتُحدّث " +
                        "المواقيت ولو كان التطبيق مغلقاً تماماً",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = settings.autoLocation,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        onSetAutoLocation(false)
                    } else if (hasForegroundLocation() && hasBackgroundLocation()) {
                        onSetAutoLocation(true)
                    } else {
                        showBackgroundPermissionDialog = true
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = scheme.onPrimary,
                    checkedTrackColor = scheme.primary,
                ),
            )
        }

        if (showBackgroundPermissionDialog) {
            AlertDialog(
                onDismissRequest = { showBackgroundPermissionDialog = false },
                title = { Text("السماح بالموقع طوال الوقت") },
                text = {
                    Text(
                        "الميزة دي بتحدّث مواقيت الصلاة كل ربع ساعة حتى لو التطبيق مقفول. " +
                            "لازم تسمح بالموقع أثناء الاستخدام، وبعدها تسمح بالموقع طوال الوقت " +
                            "من إعدادات التطبيق على أندرويد 11 وما بعده.",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showBackgroundPermissionDialog = false
                            if (!hasForegroundLocation()) {
                                foregroundPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            } else if (Build.VERSION.SDK_INT >= 30) {
                                appSettingsLauncher.launch(appSettingsIntent)
                            } else if (Build.VERSION.SDK_INT >= 29) {
                                backgroundPermissionLauncher.launch(
                                    Manifest.permission.ACCESS_BACKGROUND_LOCATION,
                                )
                            } else {
                                onSetAutoLocation(true)
                            }
                        },
                    ) { Text("متابعة") }
                },
                dismissButton = {
                    TextButton(onClick = { showBackgroundPermissionDialog = false }) {
                        Text("لاحقاً")
                    }
                },
            )
        }

        if (showPermissionSettingsDialog) {
            AlertDialog(
                onDismissRequest = { showPermissionSettingsDialog = false },
                title = { Text("الصلاحية غير مفعّلة") },
                text = {
                    Text(
                        "علشان التحديد التلقائي يشتغل والتطبيق مقفول، افتح إعدادات التطبيق " +
                            "ثم الأذونات ثم الموقع واختر السماح طوال الوقت.",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showPermissionSettingsDialog = false
                            appSettingsLauncher.launch(appSettingsIntent)
                        },
                    ) { Text("فتح إعدادات التطبيق") }
                },
                dismissButton = {
                    TextButton(onClick = { showPermissionSettingsDialog = false }) {
                        Text("إلغاء")
                    }
                },
            )
        }

        Spacer(Modifier.height(18.dp))

        // ===== المجموعة الثالثة: التحديد اليدوي — دولة ← تقسيم ← مدينة ←
        // قرية إن وجدت (بلاغ المالك 2026-11-11) وكل دولةٍ باسم تقسيمها
        SettingLabel("التحديد اليدوي — دولة، تقسيم، مدينة، قرية")
        ManualLocationPicker(
            onSaved = onSetManualLocation,
        )

        Spacer(Modifier.height(18.dp))

        // ===== المجموعة الرابعة: التحديد الفوري بالسواتل =====
        SettingLabel("التحديد الفوري الآن")
        Button(
            onClick = onDetectLocation,
            enabled = !locating,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
        ) {
            if (locating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = scheme.onPrimary,
                )
                Spacer(Modifier.size(8.dp))
            }
            Text("تحديد موقعي الآن بالسواتل")
        }
    }
}

/**
 * منتقي الموقع اليدوي — قوائم متدرجة (دولة ← تقسيمها ← مدينة) وحقلٌ
 * حرّ للقرية «إن وجدت» — والإحداثيات من الترميز الجغرافي للاسم المركب
 * فلا اختلاقٍ ولا خطأ في الموقع.
 */
@Composable
private fun ManualLocationPicker(
    onSaved: (String, Double, Double) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val geocoder = remember { com.sawan4art.noor.domain.location.CityGeocoder() }
    var countryName by remember { mutableStateOf("") }
    var divisionName by remember { mutableStateOf("") }
    var cityName by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val country = countryName.takeIf { it.isNotBlank() }
        ?.let { com.sawan4art.noor.domain.location.ManualLocations.country(it) }
    val division = country?.let { c ->
        divisionName.takeIf { it.isNotBlank() }
            ?.let { com.sawan4art.noor.domain.location.ManualLocations.division(c, it) }
    }

    Column {
        DropdownRow(
            label = "الدولة",
            options = com.sawan4art.noor.domain.location.ManualLocations.COUNTRIES.map { it.name },
            selected = countryName,
            onSelect = {
                countryName = it
                divisionName = ""
                cityName = ""
                error = null
            },
        )
        Spacer(Modifier.height(8.dp))
        if (country != null) {
            DropdownRow(
                label = country.divisionLabel,
                options = country.divisions.map { it.name },
                selected = divisionName,
                onSelect = {
                    divisionName = it
                    cityName = ""
                    error = null
                },
            )
            Spacer(Modifier.height(8.dp))
        }
        if (division != null) {
            DropdownRow(
                label = "المدينة",
                options = division.cities,
                selected = cityName,
                onSelect = {
                    cityName = it
                    error = null
                },
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(
            value = village,
            onValueChange = { village = it },
            singleLine = true,
            label = { Text("القرية أو العزبة أو الكفر — إن وجدت (اختياري)") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = scheme.primary,
                unfocusedBorderColor = scheme.outline.copy(alpha = 0.35f),
                focusedTextColor = scheme.onSurface,
                unfocusedTextColor = scheme.onSurface,
                cursorColor = scheme.primary,
            ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth(),
        )

        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val cName = countryName.trim()
                if (cName.isEmpty() || divisionName.isBlank() || cityName.isBlank()) {
                    error = "اختر الدولة والتقسيم والمدينة أولاً"
                    return@Button
                }
                saving = true
                error = null
                scope.launch {
                    val query = com.sawan4art.noor.domain.location.ManualLocations
                        .geocodeQuery(cName, divisionName, cityName, village)
                    val coords = runCatching {
                        geocoder.forwardGeocode(query)
                    }.getOrNull()
                    saving = false
                    if (coords == null) {
                        error = "تعذّر تحديد إحداثيات المكان — تحقق من الاتصال " +
                            "أو اكتب اسم القرية كما هو معروف ثم أعد المحاولة"
                    } else {
                        val label = com.sawan4art.noor.domain.location.ManualLocations
                            .locationLabel(cName, divisionName, cityName, village)
                        onSaved(label, coords.first, coords.second)
                        error = null
                    }
                }
            },
            enabled = !saving,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = scheme.onPrimary,
                )
                Spacer(Modifier.size(8.dp))
            }
            Text("حفظ هذا الموقع")
        }
    }
}

/** قائمة منسدلة بسيطة بلغة قسم الموقع */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selected.ifBlank { "$label…" },
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

/**
 * أقسام صفحة عام — كلٌّ في صفحةٍ مستقلة (v1.91) — **v1.92 أضافها**
 * «التنبيه قبل أو بعد الأذان» ببلاغ المالك: «انقل قسم تنبيه قبل وبعد
 * الاذان الى قسم عام» — أربعة أقسامٍ الآن بلا شروحاتٍ: إشعار الوقت
 * المتبقي وبلاطة الإعدادات السريعة والتنبيه وتذكير الصلاة على النبي ﷺ
 * (شروحاته واسم «صلي على محمد» باقيةً محذوفة بأمر المالك)، والقسم
 * الخامس «كتم أصوات الهاتف» يفتح صفحته القديمة نفسها.
 */

/** مفتاح إشعار الوقت المتبقي — وحده في صفحته (v1.91) */
@Composable
private fun QuickNotificationSection(
    quickNotification: Boolean,
    onSetQuickNotification: (Boolean) -> Unit,
) {
    QuickToggleRow(
        title = "إشعار الوقت المتبقي",
        summary = "",
        checked = quickNotification,
        onChange = onSetQuickNotification,
    )
}

/** مفتاح بلاطة الإعدادات السريعة — وحده في صفحته (v1.91) */
@Composable
private fun QuickTileSection(
    quickTile: Boolean,
    onSetQuickTile: (Boolean) -> Unit,
) {
    QuickToggleRow(
        title = "بلاطة الإعدادات السريعة",
        summary = "",
        checked = quickTile,
        onChange = onSetQuickTile,
    )
}

/**
 * تذكير الصلاة على النبي ﷺ — **v1.93**: عقودُ v1.92 باقيةً (بلا
 * شروحاتٍ وبلا اسم «صلي على محمد» والفاصل «كل [عدد] [ساعة|دقيقة]»
 * وشرائحُ الوحدة داخل إطارين ملوّنين بألوان الثيم) مع إصلاحات بلاغ
 * المالك:
 * - «عند التبديل بين ايقونه الساعه او الدقيقه يحصل جلتش و يخرج
 *   التطبيق» — كان كل حفظٍ يشغّل خدمة الصوت الأمامية والمراقبةُ تعيد
 *   كتابة الحال من المخزن فتتنافس الحالات — الآن القراءة الأولية مرة
 *   واحدةً والخدمة تُشغَّل عند تفعيل المفتاح فقط لا مع كل ضغطة،
 *   وتبديلُ الوحدة يبدّل ويحفظ صامتاً.
 * - «كلمه دقيقه داخل الاطار غير مرتبه حيث ان حرف ة في اخر كلمه دقيقه
 *   مكتوب في السطر اللي تحته» — الشرائح بلا لفٍّ (سطر واحد) وبحشوة
 *   أرحب.
 * - «اضيف صباحا و مساءا الى قسم الايقاف المؤقت … ليحدد الوقت بالضبط
 *   صباحا كان ام مساءً» — حقلا الساعة ١..١٢ مع شرائح ص/م ملوّنةٍ
 *   بالثيم والتحويلُ الداخليٌّ لدقائق الـ٢٤ ساعة.
 */
@Composable
private fun ProphetSection() {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { com.sawan4art.noor.data.SettingsRepository(context) }
    var prophetEnabled by remember { mutableStateOf(false) }
    var prophetUnitHours by remember { mutableStateOf(true) }
    var prophetText by remember { mutableStateOf("1") }
    var quietEnabled by remember { mutableStateOf(false) }
    var quietStartMin by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var quietEndMin by remember { androidx.compose.runtime.mutableIntStateOf(420) }
    // القراءة الأولية مرةً واحدةً — لا مراقبةً تعيد الكتابة فوق كتابة
    // المستخدم فتتنافس الحالات (علاج الجلتش والخروج)
    LaunchedEffect(Unit) {
        val st = repo.settingsOnce()
        prophetEnabled = st.prophetReminderEnabled
        prophetUnitHours = st.prophetReminderMinutes % 60 == 0
        prophetText = if (prophetUnitHours) {
            (st.prophetReminderMinutes / 60).toString()
        } else {
            st.prophetReminderMinutes.toString()
        }
        quietEnabled = st.prophetQuietEnabled
        quietStartMin = st.prophetQuietStartMin
        quietEndMin = st.prophetQuietEndMin
    }

    /** حفظ الفاصل من الحقل: الساعات ×٦٠ والدقائق كما هي — محصورٌ ١..١٤٤٠ */
    fun saveProphet(enabled: Boolean, text: String, hours: Boolean) {
        val n = text.trim().toIntOrNull() ?: return
        val minutes = if (hours) (n * 60).coerceIn(1, 1440) else n.coerceIn(1, 1440)
        scope.launch {
            repo.setProphetReminder(enabled, minutes)
            com.sawan4art.noor.alarm.AlarmScheduler.reschedule(context)
        }
    }

    // **معاينة الصوت داخل الإعدادات** — v1.101 إصلاحٌ جذريٌّ لبلاغ المالك
    // («عند تفعيلها و اغلاقها كذا مره يحصل جلتش و يخرج التطبيق»): كان كل
    // تفعيلٍ يبدأ **خدمةً أماميةً** كاملةً بصوتٍ وإشعارٍ ومُعدْلاً
    // MediaPlayer على الخيط الرئيسي — والتكرارُ السريعُ يتراكم مثيلاتُ
    // الصوت ويجعل الخدمة تُهيَّأ وتُقتل بتعاقبٍ وثيق فتقتل العمليةُ
    // كليّاً (RemoteServiceException). الآن المعاينة **مشغّلٌ داخليٌّ
    // واحداً بلا خدمةٍ ولا إشعارٍ ولا خيطٍ رئيسيٍّ**: كل ضغطةٍ تُوقف
    // السابق وتُفرِج عنه قبل الجديد فلا تراكمَ ولا سباقاً، والصوت على
    // خيط IO — وهذا نصيحة مطوّري الوسائط (طولُ العمر بيد المُنادي لا
    // الخدمة للأصوات القصيرة)
    var preview by remember { mutableStateOf<android.media.MediaPlayer?>(null) }

    /** معاينةٌ صوتيةٌ آمنةٌ داخل الإعدادات — تُوقف السابقة دائماً أولاً */
    fun playPreview() {
        preview?.let { p ->
            runCatching { p.stop() }
            runCatching { p.release() }
            preview = null
        }
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val p = android.media.MediaPlayer()
            preview = p
            runCatching {
                p.setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                p.setDataSource(
                    context,
                    android.net.Uri.parse(
                        "android.resource://${context.packageName}/" +
                            "${com.sawan4art.noor.R.raw.prophet_reminder}",
                    ),
                )
                p.setOnCompletionListener { player ->
                    runCatching { player.release() }
                    if (preview === player) preview = null
                }
                p.prepare()
                // **أعلى مستوى صوت** (توجيه المالك 2027-01-01) — المعاينة
                // تسمع بعين ما يسمعه وقت التنبيه: كامل الكسب بلا خفض
                runCatching { p.setVolume(1f, 1f) }
                p.start()
            }.onFailure {
                runCatching { p.release() }
                if (preview === p) preview = null
            }
        }
    }

    /** التفعيل وحده يعزّم صوتاً فورياً (عقد v1.87 بمعاينةٍ آمنةٍ الآن v1.101) */
    fun toggleProphet(on: Boolean) {
        val was = prophetEnabled
        prophetEnabled = on
        saveProphet(on, prophetText, prophetUnitHours)
        if (on && !was) {
            playPreview()
        } else if (!on) {
            // الإلغاء يصمتُ المعاينة فوراً — لا صوتاً معلقاً بعد رفض المستخدم
            preview?.let { p ->
                runCatching { p.stop() }
                runCatching { p.release() }
                preview = null
            }
        }
    }

    /** حفظ الإيقاف المؤقت — بدقائقٍ من منتصف الليل */
    fun saveQuiet(enabled: Boolean, startMin: Int, endMin: Int) {
        quietEnabled = enabled
        quietStartMin = startMin
        quietEndMin = endMin
        scope.launch { repo.setProphetQuiet(enabled, startMin, endMin) }
    }

    Column {
        QuickToggleRow(
            title = "تفعيل التذكير",
            summary = "",
            checked = prophetEnabled,
            onChange = { toggleProphet(it) },
        )
        if (prophetEnabled) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "كل",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                )
                Spacer(Modifier.width(10.dp))
                OutlinedTextField(
                    value = prophetText,
                    onValueChange = { v ->
                        // أرقامٌ فقط لا غير
                        prophetText = v.filter { it.isDigit() }.take(4)
                    },
                    modifier = Modifier.width(110.dp),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.width(12.dp))
                // شرائح الوحدة — **v1.101 بلاغ المالك: «ايقونه اختيار ساعه
                // او دقيقه عايزهم يكونوا باختصار يعني ساعه تكون حرف س
                // و دقيقيه تكون حرف د»** — حرفٌ واحدٌ لكل وحدةٍ بحشوةٍ أضيق
                listOf(true to "س", false to "د").forEach { (hours, label) ->
                    val selected = prophetUnitHours == hours
                    androidx.compose.material3.Surface(
                        onClick = {
                            prophetUnitHours = hours
                            saveProphet(prophetEnabled, prophetText, hours)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) scheme.primaryContainer else scheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.5.dp,
                            color = if (selected) scheme.primary else scheme.outline,
                        ),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
            }
            Spacer(Modifier.height(22.dp))
            SettingLabel("الإيقاف المؤقت لوقت النوم")
            Spacer(Modifier.height(4.dp))
            QuickToggleRow(
                title = "تفعيل الإيقاف المؤقت",
                summary = "",
                checked = quietEnabled,
                onChange = { on -> saveQuiet(on, quietStartMin, quietEndMin) },
            )
            if (quietEnabled) {
                Spacer(Modifier.height(8.dp))
                QuietTimeRow(
                    label = "من",
                    minutesOfDay = quietStartMin,
                    onCommit = { saveQuiet(quietEnabled, it, quietEndMin) },
                )
                Spacer(Modifier.height(6.dp))
                QuietTimeRow(
                    label = "إلى",
                    minutesOfDay = quietEndMin,
                    onCommit = { saveQuiet(quietEnabled, quietStartMin, it) },
                )
            }
        }
    }
}

/**
 * صفُّ وقتٍ بالساعة ١..١٢ وشرائح ص/م الملوّنة — v1.93 (بلاغ المالك:
 * «اضيف صباحا و مساءا الى قسم الايقاف المؤقت … ليحدد الوقت بالضبط
 * صباحا كان ام مساءً») — التحويلُ الداخليٌّ لدقائق الـ٢٤ ساعة والحفظ
 * لحظيٌّ بقيودٍ صحيحة والفعّلُ مُميَّزٌ بألوان الثيم.
 */
@Composable
private fun QuietTimeRow(
    label: String,
    minutesOfDay: Int,
    onCommit: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val hour24 = minutesOfDay / 60
    val minute = minutesOfDay % 60
    var pm by remember(minutesOfDay) { mutableStateOf(hour24 >= 12) }
    var hText by remember(minutesOfDay) {
        mutableStateOf((if (hour24 % 12 == 0) 12 else hour24 % 12).toString())
    }
    var mText by remember(minutesOfDay) { mutableStateOf(minute.toString()) }
    fun commit(h12: Int, m: Int, isPm: Boolean) {
        val h24 = (h12 % 12) + if (isPm) 12 else 0
        onCommit(h24 * 60 + m.coerceIn(0, 59))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
        )
        Spacer(Modifier.width(10.dp))
        OutlinedTextField(
            value = hText,
            onValueChange = { v ->
                val d = v.filter { it.isDigit() }.take(2)
                hText = d
                d.toIntOrNull()?.let { n ->
                    if (n in 1..12) {
                        commit(n, (mText.toIntOrNull() ?: 0).coerceIn(0, 59), pm)
                    }
                }
            },
            modifier = Modifier.width(66.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = ":",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
        )
        Spacer(Modifier.width(4.dp))
        OutlinedTextField(
            value = mText,
            onValueChange = { v ->
                val d = v.filter { it.isDigit() }.take(2)
                mText = d
                d.toIntOrNull()?.let { n ->
                    if (n in 0..59) {
                        commit((hText.toIntOrNull() ?: 12).coerceIn(1, 12), n, pm)
                    }
                }
            },
            modifier = Modifier.width(66.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.width(10.dp))
        // شرائح ص/م — إطاران ملوّنان يُميّزان المفعّل (v1.93)
        listOf(false to "ص", true to "م").forEach { (isPm, lab) ->
            val selected = pm == isPm
            androidx.compose.material3.Surface(
                onClick = {
                    pm = isPm
                    commit(
                        (hText.toIntOrNull() ?: 12).coerceIn(1, 12),
                        (mText.toIntOrNull() ?: 0).coerceIn(0, 59),
                        isPm,
                    )
                },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) scheme.primaryContainer else scheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = if (selected) scheme.primary else scheme.outline,
                ),
            ) {
                Text(
                    text = lab,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
        }
    }
}

/** صفُّ مفتاحٍ واحدٍ للتشغيل السريع */
@Composable
private fun QuickToggleRow(
    title: String,
    summary: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.primary.copy(alpha = 0.08f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = scheme.onPrimary,
                checkedTrackColor = scheme.primary,
            ),
        )
    }
}

/** قسم طريقة الحساب — الطرق الأربع المعتمدة */
@Composable
private fun MethodSection(
    settings: NoorSettingsState,
    onSetMethod: (CalculationMethod) -> Unit,
) {
    CalculationMethod.entries.forEach { method ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            RadioButton(
                selected = settings.method == method,
                onClick = { onSetMethod(method) },
            )
            Column {
                Text(
                    text = method.arabicName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = method.englishName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** قسم مذهب العصر — الحنفي أو الجمهور */
@Composable
private fun AsrSection(
    settings: NoorSettingsState,
    onSetHanafi: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "المذهب الحنفي",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "ظل مثلهين — العصر متأخراً. الإيقاف = ظل مثله (الجمهور)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = settings.isHanafi, onCheckedChange = onSetHanafi)
    }
}

/** قسم الألوان — شبكة الألوان العشرين المتمايزة مع الأسود المحايد */
@Composable
private fun ColorsSection(
    settings: NoorSettingsState,
    onSetAccent: (String) -> Unit,
    onSetPrimary: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = "عشرون لوناً متمايزاً لا تتشابه درجاتها — الجريئة التسع الجديدة مع العائلية والأسود — والتطبيق كله يتبع اختيارك في الوضعين",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(14.dp))
    // القائمة الأولى: لون التطبيق — واختيار نفس لون الأساسي فيها
    // يعيد الأساسي إلى «يتبع» تلقائياً لأن التطابق يساوي الاتباع
    AccentGrid(selectedId = settings.accentId, onPick = { id ->
        onSetAccent(id)
        if (settings.primaryId == id) onSetPrimary("")
    })
    Spacer(Modifier.height(22.dp))
    Text(
        text = "اللون الأساسي",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = scheme.onSurface,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "يغيّر الأزرار والسائل والتحديد فقط — وافتراضياً يتبع لون التطبيق",
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(14.dp))
    // زر «الحالي»: ضغطه والأساسي يتبعٌ يفصله فتظهر القائمة الثانية،
    // وضغطه مجدداً يعيده إلى الاتباع فتختفي القائمة (توجيه المالك)
    // — الفصل يثبّت لون التطبيق الحالي قيمةً صريحة فلا قفزة بصرية
    Surface(
        onClick = { onSetPrimary(if (settings.primaryId.isBlank()) settings.accentId else "") },
        shape = RoundedCornerShape(14.dp),
        color = if (settings.primaryId.isBlank()) scheme.secondaryContainer else scheme.surface,
        border = BorderStroke(
            width = if (settings.primaryId.isBlank()) 1.5.dp else 1.dp,
            color = if (settings.primaryId.isBlank()) scheme.secondary
            else scheme.outline.copy(alpha = 0.35f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = if (settings.primaryId.isBlank()) scheme.secondary else scheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (settings.primaryId.isBlank()) {
                    "الحالي — يتبع لون التطبيق (" + AccentPalette.byId(settings.accentId).arabicName + ")"
                } else {
                    "الحالي — يتبع لون التطبيق"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurface,
            )
        }
    }
    // القائمة الثانية: تختفي والأساسي يتبع وتظهر عند فصله — بطيّ سائل
    AnimatedVisibility(
        visible = settings.primaryId.isNotBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Column {
            Spacer(Modifier.height(14.dp))
            // اختيار نفس لون التطبيق هنا يفعّل «الحالي» تلقائياً —
            // فتطابق القائمتين معناه أن الأساسي يتبع أصلاً
            AccentGrid(selectedId = settings.primaryId, onPick = { id ->
                onSetPrimary(if (id == settings.accentId) "" else id)
            })
        }
    }
}

/** ملخص صف طريقة الحساب — الطريقة ومذهب العصر معاً بعد دمج الصفحتين */
private fun methodSummary(settings: NoorSettingsState): String =
    settings.method.arabicName + " • مذهب العصر: " +
        (if (settings.isHanafi) "الحنفي — ظل مثلهين" else "الجمهور — ظل مثله")

/** ملخص صف الألوان — لون التطبيق وحالة الأساسي بعد دمج القائمتين */
private fun colorsSummary(settings: NoorSettingsState): String =
    AccentPalette.byId(settings.accentId).arabicName + " — الأساسي: " +
        (if (settings.primaryId.isBlank()) "يتبع لون التطبيق"
            else AccentPalette.byId(settings.primaryId).arabicName)

/** قسم التحديثات — النسخة الحالية والفحص اليدوي وزر «تحديث الآن»
 *  الذي ينزّل النسخة من داخل التطبيق بشريط تقدم ثم يفتح مثبّت النظام
 *  مباشرة (alpha48 — توجيه المالك: «التحديث بقا يفتح المتصفح انا
 *  مش عايز كده») ونسخ رابط التحميل الاحتياطي (alpha37). */
@Composable
private fun UpdatesSection(
    updateState: UpdateUiState,
    downloadState: DownloadState,
    currentVersion: String,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    autoUpdateEnabled: Boolean,
    autoUpdateWifiOnly: Boolean,
    onSetAutoUpdate: (enabled: Boolean, wifiOnly: Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val busy = updateState is UpdateUiState.Checking

    // v2.3.0 — Padding علوي مناسب فلا يُقص العنوان ولا الكارت الأول،
    // والتضييق الرأسي العام يجعل الصفحة ثابتةً بلا سكرولٍ زائد
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "النسخة الحالية",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = currentVersion,
            style = MaterialTheme.typography.labelLarge,
            color = scheme.secondary,
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = updateStatusText(updateState),
        style = MaterialTheme.typography.bodySmall,
        color = when {
            updateState is UpdateUiState.Failed -> scheme.error
            updateState is UpdateUiState.Available -> scheme.secondary
            else -> scheme.onSurfaceVariant
        },
    )
    // alpha35: إذن الإشعارات معطّل (٣٣+) = تنبيهات النسخ الجديدة لا تصلك
    // مهما فُحص — نبّه المالك وفتح إعدادات إشعارات التطبيق خطوةً واحدة
    val context = LocalContext.current
    if (!UpdateNotifier.canNotify(context)) {
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = scheme.errorContainer.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "الإشعارات معطّلة",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.error,
                    )
                    Text(
                        text = "اسمح بإشعارات نور المسلم كي يصلك تنبيه كل نسخة جديدة",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= 26) {
                        Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                    } else {
                        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.parse("package:" + context.packageName))
                    }
                    runCatching { context.startActivity(intent) }
                }) {
                    Text("فتح الإعدادات")
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Button(
        onClick = onCheckUpdates,
        enabled = !busy,
        shape = RoundedCornerShape(14.dp),
        // v2.3.0 — توحيد الأزرار: ارتفاعٌ واحدٌ ومحاذاةٌ متمركزة
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
        ),
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = scheme.onPrimary,
            )
            Spacer(Modifier.size(8.dp))
        }
        Text(
            "تحقق من التحديثات الآن",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
        )
    }
    // ===== التحديث التلقائي (v1.89 بلاغ المالك: «اضف في قسم التحديثات
    // ميزه التحديث التلقائى واضف امكانيه اختيار تنزيل التحديث التلقائي
    // على وايفاي فقط او على اي شبكه») — مفتاحٌ بخطٍ وشرحٍ واختيار شبكة =====
    Spacer(Modifier.height(14.dp))
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "التحديث التلقائي",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "تنزيل النسخة الجديدة صامتاً وإشعارك لحظة جاهزيتها للتثبيت",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = autoUpdateEnabled,
                    onCheckedChange = { onSetAutoUpdate(it, autoUpdateWifiOnly) },
                )
            }
            if (autoUpdateEnabled) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "تنزيل التحديث التلقائي على:",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NetworkOption(
                        label = "وايفاي فقط",
                        selected = autoUpdateWifiOnly,
                        onClick = { onSetAutoUpdate(true, true) },
                        modifier = Modifier.weight(1f),
                    )
                    NetworkOption(
                        label = "أي شبكة",
                        selected = !autoUpdateWifiOnly,
                        onClick = { onSetAutoUpdate(true, false) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (downloadState is DownloadState.Running) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "التنزيل التلقائي يعمل الآن…",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.secondary,
                    )
                }
            }
        }
    }
    // **v1.96 — بلاغ المالك: «لو حصل و نزل تحديث اثناء تصفح التطبيق
    // يظهر شريط التحميل في قسم التحديثات»** — الشريط عالميٌّ متى كان
    // تنزيلٌ يعمل الآن (يدويٌّ من الصفحة أو تلقائيٌّ أو من فاحص الخلفية
    // حتى والتطبيق كان مغلقاً) بلا شرطٍ بحالة الفحص
    if (downloadState is DownloadState.Running) {
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { downloadState.percent / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = scheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "جارٍ تنزيل التحديث… ${downloadState.percent}٪",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.secondary,
        )
    }
    // alpha48: زر «تحديث الآن» في الصفحة نفسها — التنزيل من داخل التطبيق
    // بشريط تقدم ثم جلسة تثبيتٍ نظامية، من هنا دائماً حتى بعد استبعاد
    // حوار «ما الجديد» بـ«لاحقاً»
    // **v2.4.0 — حالات جلسة التثبيت** (حزمة التثبيت): جارٍ التثبيت /
    // فشل برسالة STATUS_* وخطوات جهازك / نجاح — وحوار التشخيص الذكي
    var installDiagOpen by remember { mutableStateOf(false) }
    val installDiag = (downloadState as? DownloadState.InstallFailed)?.diag
    when (updateState) {
        is UpdateUiState.Available -> {
            Spacer(Modifier.height(10.dp))
            when (downloadState) {
                // v1.96 — شريط التنزيل صار عالمياً قبل الفروع فلا يتكرر هنا
                is DownloadState.Running -> Unit
                is DownloadState.Failed -> {
                    Text(
                        text = downloadState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    UpdatesButton(text = "إعادة المحاولة", onClick = onDownloadUpdate)
                }
                is DownloadState.NeedsPermission -> {
                    Text(
                        text = "سمح بنور من «التثبيت من مصادر غير معروفة» " +
                            "ثم اضغط تحديث تاني — خطوة مرة واحدة بس (وبعد الرجوع بيتكمل لوحده)",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.secondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    UpdatesButton(text = "تحديث الآن (${updateState.info.sizeText})", onClick = onDownloadUpdate)
                }
                is DownloadState.Done -> {
                    // v2.4.0 — الملف جاهز وابتدأ تثبيته بجلسة النظام
                    UpdatesButton(text = "تثبيت النسخة الآن", onClick = onDownloadUpdate)
                }
                // **v2.4.0 — الجلسة سُلّمت للنظام**: بانتظار تأكيد المستخدم
                is DownloadState.Installing -> {
                    Text(
                        text = "جارٍ تثبيت النسخة… لو ظهرت نافذة النظام اضغط «تثبيت» بيده",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.secondary,
                    )
                }
                // **v2.4.0 — فشل التثبيت**: رسالة STATUS_* بالعربي + خطوات
                // جهازك باسم الشركة + زر إزالة النسخة عند التعارض
                is DownloadState.InstallFailed -> {
                    Text(
                        text = downloadState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (downloadState.conflict) {
                        UpdatesButton(
                            text = "إلغاء تثبيت النسخة الحالية (حل التعارض)",
                            onClick = {
                                com.sawan4art.noor.data.update.UpdateManager.openDiagSettings(
                                    com.sawan4art.noor.data.update.UpdateInstallDiagnostics.SettingsTarget.UNINSTALL_SELF,
                                )
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if (installDiag != null) {
                        UpdatesButton(text = "خطوات حل جهازك", onClick = { installDiagOpen = true })
                        if (installDiag.target != com.sawan4art.noor.data.update.UpdateInstallDiagnostics.SettingsTarget.NONE) {
                            Spacer(Modifier.height(8.dp))
                            UpdatesButton(
                                text = installDiag.targetLabel.ifBlank { "فتح الإعدادات" },
                                onClick = {
                                    com.sawan4art.noor.data.update.UpdateManager.openDiagSettings(installDiag.target)
                                },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    UpdatesButton(text = "إعادة المحاولة", onClick = onDownloadUpdate)
                }
                // **v2.4.0 — النجاح**
                is DownloadState.Installed -> {
                    Text(
                        text = "تم تثبيت النسخة الجديدة بنجاح — لو طلب الجهاز إعادة فتح، افتح نور المسلم من جديد",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.secondary,
                    )
                }
                // **البند ٦ — التثبيت اليدوي من التنزيلات** (توجيه المالك
                // 2026-12-31): التثبيت المباشر غير متاح على الجهاز —
                // النسخة في التنزيلات ويفتح مديرُ الملفات عليها بزر واحد،
                // أو بقي الملف داخلياً مع «فتح باستخدام» وعرض مساره
                is DownloadState.ManualInstall -> {
                    Text(
                        text = if (downloadState.needsWritePermission) {
                            "سمح بنور بالتخزين من إعدادات الأذونات كي نحفظ النسخة " +
                                "في مجلد التنزيلات — أو تابع بالطريق الداخلي بالأسفل"
                        } else if (downloadState.inPublicDownloads) {
                            "التثبيت التلقائي غير متاح على هذا الجهاز، فحُفظت النسخة " +
                                "«${downloadState.fileName}» في مجلد التنزيلات — " +
                                "افتح مدير الملفات واضغط على الملف لتثبيته، ويُحذف " +
                                "الملف تلقائياً فور اكتمال التثبيت"
                        } else {
                            "التثبيت التلقائي غير متاح على هذا الجهاز والنسخة باقية " +
                                "داخل ملفات التطبيق باسم «${downloadState.fileName}» — " +
                                "افتحها بمثبّت النظام أو شاركها مع «فتح باستخدام»" +
                                (downloadState.pathLabel?.let { "\nالمسار: $it" } ?: "")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.secondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    when {
                        downloadState.needsWritePermission -> {
                            UpdatesButton(
                                text = "منح صلاحية التخزين ومتابعة",
                                onClick = {
                                    com.sawan4art.noor.data.update.UpdateManager
                                        .requestWritePermissionForManualInstall()
                                },
                            )
                        }
                        downloadState.inPublicDownloads -> {
                            UpdatesButton(
                                text = "فتح مدير الملفات",
                                onClick = {
                                    com.sawan4art.noor.data.update.UpdateManager
                                        .openManualInstallLocation()
                                },
                            )
                        }
                        else -> {
                            UpdatesButton(
                                text = "فتح ملف النسخة («فتح باستخدام»)",
                                onClick = {
                                    com.sawan4art.noor.data.update.UpdateManager
                                        .openManualInstallLocation()
                                },
                            )
                        }
                    }
                }
                DownloadState.Idle -> {
                    UpdatesButton(text = "تحديث الآن (${updateState.info.sizeText})", onClick = onDownloadUpdate)
                }
            }
        }
        is UpdateUiState.Failed -> {
            Spacer(Modifier.height(10.dp))
            UpdatesButton(text = "إعادة المحاولة", onClick = onCheckUpdates)
        }
        else -> Unit
    }
    // **v2.4.0 — حوار خطوات التشخيص**: خطوات عربية بترقيم حسب عائلة
    // الجهاز (شاومي/ريدمي/بوكو، أوبو/ريلمي، هواوي/هونر) وزر الإعدادات
    if (installDiagOpen && installDiag != null) {
        AlertDialog(
            onDismissRequest = { installDiagOpen = false },
            title = {
                Text(
                    text = installDiag.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Column {
                    installDiag.steps.forEach { step ->
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { installDiagOpen = false }) {
                    Text("فهمت")
                }
            },
            dismissButton = {},
        )
    }
    // alpha37: احتياط المالك «اديني رابط للنسخ» — نسخ رابط الـ APK المباشر
    // إلى الحافظة ليُحمّل من أي متصفح
    val apkInfo = when (updateState) {
        is UpdateUiState.Available -> updateState.info
        is UpdateUiState.Failed -> updateState.info
        else -> null
    }
    // **v2.1.9 — زرا الموقع الدائمان** (بلاغ المالك): فتح الموقع
    // ومشاركة رابطه — دائمان بقسم التحديثات وسهولة الوصول
    // v2.3.0 — توحيد الأزرار: نفس الارتفاع والشكل والخط، وأيقونةٌ
    // متمركزةٌ مع النص، والنص لا يُكسر («وايفاي فقط»، «فتح الموقع»)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Button(
            onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://sawan4art.github.io/noor/"),
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
            ),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "فتح الموقع",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
            )
        }
        Button(
            onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                android.content.Intent.EXTRA_TEXT,
                                "تطبيق نور المسلم — المصحف والتلاوة:\nhttps://sawan4art.github.io/noor/",
                            )
                        },
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
            ),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            // **v2.5.0 — «الرابط» فقط مع أيقونةٍ أكبر** (بلاغ المالك):
            // النص كلمة واحدة لا تكسر سطرين، وأيقونة المشاركة ٢٢dp —
            // وبقياس الزر وارتفاعه دون تغيير (٤٨dp نفسها)
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "الرابط",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * v2.3.0 — زر التحديثات الموحّد: عرضٌ كامل وارتفاعٌ ثابت ٤٨dp
 * وزاوية ١٤dp ونمط خط labelLarge — كل أزرار القسم بعين الوصفة
 * فلا تفاوت بين الكبيرة والصغيرة، والنص متمركزٌ ولا يُكسر.
 */
@Composable
private fun UpdatesButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun NetworkOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) scheme.secondaryContainer else scheme.surface,
        border = if (selected) {
            androidx.compose.foundation.BorderStroke(1.5.dp, scheme.secondary)
        } else {
            androidx.compose.foundation.BorderStroke(1.dp, scheme.outline.copy(alpha = 0.35f))
        },
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
            // v2.3.0 — «وايفاي فقط» و«أي شبكة» سطرٌ واحدٌ لا يُكسر
            maxLines = 1,
            softWrap = false,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        )
    }
}

private fun updateStatusText(state: UpdateUiState): String = when (state) {
    is UpdateUiState.Idle -> "يبحث تلقائياً عند فتح التطبيق ومع كل نسخة جديدة يصلك إشعار"
    is UpdateUiState.Checking -> "جارٍ البحث عن تحديثات…"
    is UpdateUiState.Available -> "تحديث جديد متاح: ${state.info.versionName} — ${state.info.sizeText}"
    is UpdateUiState.Failed -> state.message
    is UpdateUiState.UpToDate -> "أنت على أحدث نسخة — لا يوجد تحديث جديد"
}

/**
 * شبكة الألوان العشرين — صفوف بأربع دوائر في الصف، دائرة لكل لون
 * بلونه النهاري واسمه عربياً تحته، والمختار بإطار مميز (توجيه المالك
 * alpha18 للعشرة الأولى وalpha29 للمتمايزة وalpha32 للعشرين بعد
 * إزالة الأبيض وإضافة الجريئة التسع).
 */
@Composable
private fun AccentGrid(selectedId: String, onPick: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AccentPalette.All.chunked(4).forEach { rowAccents ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowAccents.forEach { accent ->
                    val selected = accent.id == selectedId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            onClick = { onPick(accent.id) },
                            shape = CircleShape,
                            color = accent.day.primary,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) scheme.secondary else scheme.outline.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = accent.day.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = accent.arabicName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) scheme.secondary else scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * قسم «خطبة الجمعة» — توجيه المالك ٢٠٢٦-١١-٠٧:
 * «عايز قسم جديد في الاعدادات خاص باعداد خطبه الجمعه و يكون في زر
 * تفعيل الخطبه او ايقافها علشان لو المستخدم مش عايز زر خطبه الجمعه
 * الموجود في الرئيسيه يظهر».
 *
 * مفتاح واحد واضح: مفعّل — الزر يظهر في مربع الهيدر يوم الجمعة
 * (وهو نفسه هيدر وقت صلاة الجمعة مع تنبيهٍ صغير بضرورة الضغط)،
 * ومطفأ — لا زر ولا لوحة خطبةٍ في الرئيسية.
 */
@Composable
private fun KhutbahSettingsSection(
    enabled: Boolean,
    onSet: (Boolean) -> Unit,
    savedTitle: String,
    savedText: String,
    savedImages: List<String>,
    onSetKhutbah: (String, String) -> Unit,
    /** مكتبة الخطب المحفوظة */
    savedSermons: List<KhutbahSavedSermon>,
    onUpdateSavedSermon: (String, String, String) -> Unit,
    onDeleteSavedSermon: (String) -> Unit,
    onSelectSavedSermon: (String) -> Unit,
    /** قوالب المقدمة — نظام القوالب (أمر المالك 2026-12-26) */
    introTemplates: List<KhutbahTemplate>,
    /** قوالب الخاتمة — بنفس مبدأ قوالب المقدمة */
    conclusionTemplates: List<KhutbahTemplate>,
    /** حفظ قوالب المقدمة */
    onSetIntroTemplates: (List<KhutbahTemplate>) -> Unit,
    /** حفظ قوالب الخاتمة */
    onSetConclusionTemplates: (List<KhutbahTemplate>) -> Unit,
    /** استيراد حزمة القوالب كاملة */
    onImportTemplates: (List<KhutbahTemplate>, List<KhutbahTemplate>) -> Unit,
    /** فتح المحرر الكامل الشاشة — بذرة عنوانٍ ونصٍّ أو فارغة (المحفوظ) */
    onOpenEditor: (KhutbahEditorSeed?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Text(
            text = "اكتب خطبتك، وأضف المقدمة والخاتمة، ثم احفظ الخطب واعرض خطبة الجمعة.",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.primary.copy(alpha = 0.08f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = NoorIcons.Minbar,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "زر خطبة الجمعة في الرئيسية",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
                Text(
                    text = if (enabled) "ظاهر يوم الجمعة فوق التاريخ على اليمين" else "مخفي — لن يظهر زر الخطبة",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onSet,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = scheme.onPrimary,
                    checkedTrackColor = scheme.primary,
                ),
            )
        }

        Spacer(Modifier.height(16.dp))
        // ===== حقلا المقدمة والخاتمة الفرديان حُذفا — أمر المالك
        // 2026-12-26: «بدلاً من مقدمة واحدة وخاتمة واحدة شاشة إدارة
        // قوالب المقدمة وإدارة قوالب الخاتمة» — الإدارة كلها داخل
        // مركز الخطبة أدناه (بطاقات القوالب الجديدة) وقالبا المالك
        // القديمان محفوظان قالبين افتراضيين بالهجرة
        KhutbahEditorContent(
            savedTitle = savedTitle,
            savedText = savedText,
            savedImages = savedImages,
            introTemplates = introTemplates,
            conclusionTemplates = conclusionTemplates,
            savedSermons = savedSermons,
            onUpdateSavedSermon = onUpdateSavedSermon,
            onDeleteSavedSermon = onDeleteSavedSermon,
            onSelectSavedSermon = onSelectSavedSermon,
            onSetIntroTemplates = onSetIntroTemplates,
            onSetConclusionTemplates = onSetConclusionTemplates,
            onImportTemplates = onImportTemplates,
            onOpenEditor = onOpenEditor,
        )
    }
}
