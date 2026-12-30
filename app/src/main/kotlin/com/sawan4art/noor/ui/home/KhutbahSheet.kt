package com.sawan4art.noor.ui.home

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.sawan4art.noor.data.khutbah.KhutbahShortcutResolver
import com.sawan4art.noor.data.mushaf.MushafDb
import com.sawan4art.noor.domain.khutbah.KhutbahAyahStyler
import com.sawan4art.noor.domain.khutbah.KhutbahLibrary
import com.sawan4art.noor.domain.khutbah.KhutbahSavedSermon
import com.sawan4art.noor.domain.khutbah.KhutbahSectionMark
import com.sawan4art.noor.domain.khutbah.KhutbahShortcut
import com.sawan4art.noor.domain.khutbah.KhutbahTemplate
import com.sawan4art.noor.domain.khutbah.KhutbahTemplates
import com.sawan4art.noor.domain.khutbah.KhutbahTemplatesPack
import com.sawan4art.noor.domain.khutbah.KhutbahToolbarPrefs
import com.sawan4art.noor.domain.mushaf.MushafSearch
import com.sawan4art.noor.ui.theme.NoorUthmani
import com.sawan4art.noor.util.CrashLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * لوحتا خطبة الجمعة (alpha57 — بلاغ المالك: «زر اعدادات الخطبه الموجود
 * في الاعدادات عايزه يشمل الخطب الجاهزه و الخطب المكتوبه او الصور
 * المحمله و زر العرض اللي بيظهر يوم الجمعه فقط يظهر الخطبه المسبق
 * تعديلها في اعدادت الخطبه يعني زر الخطبه الموجود في الرئيسيه ده
 * لعرض الخطبه فقط المراد عرضها»):
 *
 * - **[KhutbahEditorContent]** — مركز التعديل داخل قسم «خطبة الجمعة»
 *   في الإعدادات: تبويب «خطبة اليوم» (عنوان ونص وصور تُنسخ إلى ملفات
 *   التطبيق فتبقى) — **تبويب الخطب الجاهزة أُزيل نهائياً بأمر المالك
 *   2026-12-26**: حُذفت الخطب الجاهزة الخمسون من القائمة ومن البيانات.
 * - **[KhutbahDisplaySheet]** — زر الرئيسية صار للعرض فقط: يعرض
 *   الخطبة المعتمدة كما حُرِّرت في الإعدادات، بلا حقول كتابةٍ إطلاقاً.
 */

/**
 * شاشات مركز الخطبة — إعادة التصميم (alpha62 بلاغ المالك: «اعد تصميم
 * زر اعدادات الخطبه لانه من الواضح ان المشكله مازالت قائمه»): ثلاث
 * إصلاحاتٍ تركيبيةٍ لم تُوقف «الجلتش ثم الإغلاق» على جهاز المالك، فالقسم
 * صار **قائمةً خفيفةً أولًا**: فتح القسم لا يركّب حقولَ كتابةٍ ولا صوراً
 * ولا قائمةَ خطبٍ — ثلاث بطاقاتٍ هادئةٍ فقط، وكل شاشةٍ ثقيلةٍ لا تُركَّب
 * إلا بضغطةٍ عليها، وكل نداءٍ حفظٍ/حذفٍ محصّنٌ بعطلٍ مُسجَّلٍ في دفتر
 * الأعطال مع فتات طريق آخر خطواتٍ — فلو عاد الجلتشُ جاء التقريرُ حاملاً
 * مكانَه بالضبط.
 */
/**
 * شاشات مركز الخطبة — نظام القوالب (أمر المالك 2026-12-26): القائمة
 * أولًا، وكل شاشةٍ ثقيلةٍ لا تُركَّب إلا بضغطةٍ عليها:
 * كتابة خطبة اليوم وعرضها، وإدارة قوالب المقدمة والخاتمة، والخطب
 * المحفوظة، وتصدير واستيراد القوالب — لا نافذة Dialog بعد اليوم.
 * (قوالب هياكل الخطبة أُزيلت واستُبدلت بالخطب المحفوظة — أمر 2026-12-29)
 */
private enum class KhutbahView { MENU, READING, INTROS, CONCLUSIONS, SAVED, BACKUP }

/** سقف نص الخطبة المحفوظ — نصٌّ هائلٌ يخنق حقلَ الكتابة فيُقصّ عند الحفظ */
private const val MAX_KHUTBAH_CHARS = 60_000

/**
 * بذرة فتح المحرر الكامل — عنوانٌ ونصٌّ يملآن المحرر لحظة فتحه:
 * فارغةٌ اليوم (القائمة تفتح المحرر فيقرأ المحفوظ)، وقد حملت قالباً
 * معبّأً في نظام هياكل الخطبة المزال — فبقيت البذرة لمنشأتٍ مستقبلية.
 */
data class KhutbahEditorSeed(val title: String, val text: String)

/** بطاقة قائمة المركز — عنوانٌ ووصفٌ وضغطةٌ تفتح شاشتها */
@Composable
private fun KhutbahMenuCard(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "‹",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

/**
 * مكتبة الخطب المحفوظة: إضافة نسخة من خطبة اليوم، عرض المحتوى،
 * تعديل العنوان والنص، الحذف، وتحديد خطبة الجمعة القادمة.
 */
@Composable
private fun KhutbahSavedSermonsView(
    accent: Color,
    sermons: List<KhutbahSavedSermon>,
    onUpdate: (String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onSelect: (String) -> Unit,
) {
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var text by rememberSaveable { mutableStateOf("") }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale("ar", "EG")) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "كل خطبةٍ تحفظها من المحرر تظهر هنا تلقائياً — افتح أي خطبة لعرضها أو تعديلها أو حذفها.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (sermons.isEmpty()) {
            Text(
                text = "لا توجد خطب محفوظة بعد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        sermons.sortedByDescending { it.dateMillis }.forEach { sermon ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (sermon.isNext) accent.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = sermon.title.ifBlank { "خطبة بدون عنوان" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "تاريخ الحفظ: " + dateFormat.format(Date(sermon.dateMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (sermon.isNext) {
                            Text(
                                text = "خطبة الجمعة القادمة",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    if (openedId == sermon.id) {
                        Spacer(Modifier.height(8.dp))
                        if (editingId == sermon.id) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                singleLine = true,
                                label = { Text("عنوان الخطبة") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                label = { Text("نص الخطبة") },
                                minLines = 6,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SheetChip(
                                    text = "حفظ التعديل",
                                    filled = true,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (title.isNotBlank() || text.isNotBlank()) {
                                            onUpdate(sermon.id, title.trim(), text)
                                            editingId = null
                                        }
                                    },
                                )
                                SheetChip(
                                    text = "إلغاء",
                                    filled = false,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = { editingId = null },
                                )
                            }
                        } else {
                            Text(
                                text = sermon.text.ifBlank { "لا يوجد نص لهذه الخطبة." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SheetChip(
                                    text = "تعديل",
                                    filled = false,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        title = sermon.title
                                        text = sermon.text
                                        editingId = sermon.id
                                    },
                                )
                                SheetChip(
                                    text = "تحديد للجمعة القادمة",
                                    filled = true,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    enabled = !sermon.isNext,
                                    onClick = { onSelect(sermon.id) },
                                )
                                SheetChip(
                                    text = "حذف",
                                    filled = false,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = { deleteId = sermon.id },
                                )
                            }
                            if (deleteId == sermon.id) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "تأكيد حذف «${sermon.title}»؟",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SheetChip(
                                        text = "تأكيد الحذف",
                                        filled = true,
                                        accent = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            onDelete(sermon.id)
                                            deleteId = null
                                            openedId = null
                                        },
                                    )
                                    SheetChip(
                                        text = "إلغاء",
                                        filled = false,
                                        accent = accent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { deleteId = null },
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        SheetChip(
                            text = "فتح الخطبة",
                            filled = false,
                            accent = accent,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { openedId = sermon.id },
                        )
                    }
                }
            }
        }
    }
}

/**
 * مركز تعديل الخطبة — قائمة الشاشات أولًا (درس الجلتش alpha62)،
 * **والكتابة صارت محرراً كامل الشاشة** (أمر المالك 2026-12-28): بطاقة
 * «كتابة خطبة اليوم» تفتح [KhutbahEditorSheet] فوق كل شيء — بلا عنوان
 * علوي وبلا شريط تنقل — بشريط أدواتٍ سفليٍّ فوق الكيبورد، وكل ما
 * كُتب يُحفظ عند الرجوع فلا يضيع حرفٌ للإمام.
 */
@Composable
fun KhutbahEditorContent(
    savedTitle: String,
    savedText: String,
    savedImages: List<String>,
    /** قوالب المقدمة — نظام القوالب (أمر المالك 2026-12-26) */
    introTemplates: List<KhutbahTemplate>,
    /** قوالب الخاتمة — بنفس مبدأ قوالب المقدمة */
    conclusionTemplates: List<KhutbahTemplate>,
    /** مكتبة الخطب المحفوظة */
    savedSermons: List<KhutbahSavedSermon>,
    onUpdateSavedSermon: (String, String, String) -> Unit,
    onDeleteSavedSermon: (String) -> Unit,
    onSelectSavedSermon: (String) -> Unit,
    /** حفظ قوالب المقدمة */
    onSetIntroTemplates: (List<KhutbahTemplate>) -> Unit,
    /** حفظ قوالب الخاتمة */
    onSetConclusionTemplates: (List<KhutbahTemplate>) -> Unit,
    /** استيراد حزمة القوالب كاملة — يستبدل الاثنتين (تأكيدٌ قبلها) */
    onImportTemplates: (List<KhutbahTemplate>, List<KhutbahTemplate>) -> Unit,
    /** فتح المحرر الكامل الشاشة — بذرة عنوانٍ ونصٍّ أو فارغة (يقرأ المحفوظ) */
    onOpenEditor: (KhutbahEditorSeed?) -> Unit,
) {
    val context = LocalContext.current

    // شاشة المركز الحالية — القائمة أولًا (alpha62) ففتحُ القسم خفيفٌ
    var view by remember { mutableStateOf(KhutbahView.MENU) }
    // الرجوع خطوةً واحدة (أمر المالك 2026-12-31): زرّ الرجوع في الهاتف
    // داخل أي شاشةٍ من شاشات المركز يعود إلى القائمة أولًا فلا يقفز
    // مباشرةً إلى صفحة الإعدادات، والقائمة نفسها تسلّم الرجوع لصفحة
    // الإعدادات كما هو
    BackHandler(enabled = view != KhutbahView.MENU) { view = KhutbahView.MENU }
    var pendingImport by remember { mutableStateOf<KhutbahTemplatesPack?>(null) }
    var importNotice by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // منتقيات ملف التصدير/الاستيراد (بند القوالب ٣) — مسجّلةٌ دائمًا أعلى
    // الشاشة كي لا تفقد نتيجتها على أي حالٍ من حالات دورة الحياة
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            CrashLog.breadcrumb("خطبة: تصدير ملف القوالب")
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val json = KhutbahTemplates.packToJson(
                        KhutbahTemplatesPack(intros = introTemplates, conclusions = conclusionTemplates),
                    )
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("openOutputStream فارغ")
                }.onFailure { CrashLog.note("خطبة: فشل تصدير القوالب", it) }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            CrashLog.breadcrumb("خطبة: قراءة ملف القوالب")
            scope.launch(Dispatchers.IO) {
                val pack = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        KhutbahTemplates.packFromJson(input.readBytes().toString(Charsets.UTF_8))
                    }
                }.getOrNull()
                withContext(Dispatchers.Main) {
                    pendingImport = pack
                    importNotice = if (pack == null) {
                        "تعذّر قراءة الملف — تأكد أنه ملف تصدير قوالب صالح (JSON)"
                    } else {
                        null
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        CrashLog.breadcrumb("خطبة: فتح مركز الخطبة")
    }

    val accent = MaterialTheme.colorScheme.primary

    Column(Modifier.fillMaxWidth()) {
        when (view) {
            // ===== القائمة — بطاقاتٌ هادئةٌ لا تحمل ثقيلاً (الشاشة
            // الثقيلة لا تُركَّب إلا بضغطةٍ عليها) =====
            KhutbahView.MENU -> {
                KhutbahMenuCard(
                    title = "كتابة خطبة اليوم",
                    subtitle = "محرر كامل الشاشة: النص والصور وقوالب المقدمة والخاتمة وتحويل الاختصارات",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح المحرر الكامل من القائمة")
                    onOpenEditor(null)
                }
                Spacer(Modifier.height(8.dp))
                KhutbahMenuCard(
                    title = "عرض خطبة اليوم",
                    subtitle = "كما ستُقرأ من زر الرئيسية يوم الجمعة",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح شاشة العرض")
                    view = KhutbahView.READING
                }
                // ===== شاشات نظام القوالب — أمر المالك 2026-12-26 =====
                Spacer(Modifier.height(8.dp))
                KhutbahMenuCard(
                    title = "إدارة قوالب المقدمة",
                    subtitle = "قوالب صدر الخطبة: إضافة وتعديل وحذف وترتيب وافتراضي",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح إدارة قوالب المقدمة")
                    view = KhutbahView.INTROS
                }
                Spacer(Modifier.height(8.dp))
                KhutbahMenuCard(
                    title = "إدارة قوالب الخاتمة",
                    subtitle = "قوالب ذيل الخطبة: إضافة وتعديل وحذف وترتيب وافتراضي",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح إدارة قوالب الخاتمة")
                    view = KhutbahView.CONCLUSIONS
                }
                Spacer(Modifier.height(8.dp))
                KhutbahMenuCard(
                    title = "الخطب المحفوظة",
                    subtitle = "احفظ أكثر من خطبة، وعدّلها أو اعرضها وحدّد خطبة الجمعة القادمة",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح الخطب المحفوظة")
                    view = KhutbahView.SAVED
                }
                Spacer(Modifier.height(8.dp))
                KhutbahMenuCard(
                    title = "تصدير واستيراد القوالب",
                    subtitle = "نسخة احتياطية JSON من كل القوالب واستعادتها",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح تصدير واستيراد القوالب")
                    pendingImport = null
                    importNotice = null
                    view = KhutbahView.BACKUP
                }
            }

            // ===== عرض خطبة اليوم — كما ستُقرأ من زر الرئيسية =====
            // يقرأ المحفوظ مباشرةً: المحرر الكامل يحفظ فوراً فلا فرقٍ
            // بين ما كُتب للتو وما سيُقرأ (البند ٢ من أمر المالك 2026-12-28)
            KhutbahView.READING -> {
                SheetChip(
                    text = "رجوع إلى القائمة",
                    accent = accent,
                    filled = false,
                    modifier = Modifier,
                    onClick = { view = KhutbahView.MENU },
                )
                Spacer(Modifier.height(6.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (savedTitle.isNotBlank()) {
                        Text(
                            text = savedTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    if (savedImages.isNotEmpty()) {
                        KhutbahImagesRow(
                            images = savedImages,
                            editing = false,
                            onDelete = {},
                            onReplace = {},
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    // v1.102 — النص داخل إطارٍ وخطٌ عريض (نفس بلاغ المالك)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = savedText.ifBlank { "لم تُكتب خطبة اليوم بعد — عد إلى الكتابة واكتبها" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    Spacer(Modifier.height(28.dp))
                }
            }

            // ===== إدارة قوالب المقدمة — البند ١ من أمر المالك 2026-12-26 =====
            KhutbahView.INTROS -> {
                SheetChip(
                    text = "رجوع إلى القائمة",
                    accent = accent,
                    filled = false,
                    modifier = Modifier,
                    onClick = { view = KhutbahView.MENU },
                )
                Spacer(Modifier.height(10.dp))
                KhutbahSimpleTemplatesView(
                    accent = accent,
                    kindLabel = "المقدمة",
                    hint = "كل قالبٍ اسمٌ ونصٌّ ووصفٌ اختياري — عند الإدراج يوضع نصه في صدر الخطبة، وفوقه عنوان «المقدمة» وفاصلٌ بصريّ ما لم تكن الخانة فارغة.",
                    templates = introTemplates,
                    onSaveList = onSetIntroTemplates,
                )
                Spacer(Modifier.height(20.dp))
            }

            // ===== إدارة قوالب الخاتمة — البند ١ من أمر المالك 2026-12-26 =====
            KhutbahView.CONCLUSIONS -> {
                SheetChip(
                    text = "رجوع إلى القائمة",
                    accent = accent,
                    filled = false,
                    modifier = Modifier,
                    onClick = { view = KhutbahView.MENU },
                )
                Spacer(Modifier.height(10.dp))
                KhutbahSimpleTemplatesView(
                    accent = accent,
                    kindLabel = "الخاتمة",
                    hint = "كل قالبٍ اسمٌ ونصٌّ ووصفٌ اختياري — عند الإدراج يوضع نصه في ذيل الخطبة، وفوقه عنوان «الخاتمة» وفاصلٌ بصريّ ما لم تكن الخانة فارغة.",
                    templates = conclusionTemplates,
                    onSaveList = onSetConclusionTemplates,
                )
                Spacer(Modifier.height(20.dp))
            }

            // ===== مكتبة الخطب المحفوظة =====
            KhutbahView.SAVED -> {
                SheetChip(
                    text = "رجوع إلى القائمة",
                    accent = accent,
                    filled = false,
                    modifier = Modifier,
                    onClick = { view = KhutbahView.MENU },
                )
                Spacer(Modifier.height(10.dp))
                KhutbahSavedSermonsView(
                    accent = accent,
                    sermons = savedSermons,
                    onUpdate = onUpdateSavedSermon,
                    onDelete = onDeleteSavedSermon,
                    onSelect = onSelectSavedSermon,
                )
                Spacer(Modifier.height(20.dp))
            }

            // ===== تصدير واستيراد القوالب — البند ٣ من أمر المالك 2026-12-26 =====
            KhutbahView.BACKUP -> {
                SheetChip(
                    text = "رجوع إلى القائمة",
                    accent = accent,
                    filled = false,
                    modifier = Modifier,
                    onClick = { view = KhutbahView.MENU; pendingImport = null; importNotice = null },
                )
                Spacer(Modifier.height(10.dp))
                KhutbahBackupView(
                    accent = accent,
                    intros = introTemplates,
                    conclusions = conclusionTemplates,
                    onExport = {
                        CrashLog.breadcrumb("خطبة: فتح منتقي حفظ الملف")
                        exportLauncher.launch(KhutbahTemplates.EXPORT_FILENAME)
                    },
                    onImportPick = {
                        CrashLog.breadcrumb("خطبة: فتح منتقي فتح الملف")
                        importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                    },
                    pendingImport = pendingImport,
                    importNotice = importNotice,
                    onConfirmImport = {
                        CrashLog.breadcrumb("خطبة: تأكيد استيراد القوالب")
                        pendingImport?.let { pack ->
                            onImportTemplates(pack.intros, pack.conclusions)
                        }
                        pendingImport = null
                        importNotice = null
                    },
                    onCancelImport = { pendingImport = null; importNotice = null },
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/**
 * **صفحة عرض خطبة الجمعة كاملة الشاشة** — بلاغ المالك 2026-11-13:
 * «شاشه عرض الخطبه في الرئيسيه جزء منها تحت شريط التنقل اجعل حدود
 * الشاشه مع اخر حدود شريط التنقل او الافضل اجعلها تفتح صفحه بكامل
 * الشاشه و بدون شريط التنقل و اضف في الصفحه ازرار تكبير و تصغير لحجم
 * الخط» — نوافذ Dialog المستقلة تُعرض فوق النافذة الأم كلها فتغطي
 * الرئيسية وشريط التنقل الزجاجي العائم معاً.
 *
 * **أمر المالك 2026-12-25 — تعديلان على هذه الشاشة وحدها**:
 *  1. **الإطار ثابتٌ مستقلاً عن حجم النص**: متمركزٌ أفقياً بهوامشٍ
 *     متساويةٍ يميناً ويساراً (صندوقٌ ممتدٌّ بحشوةٍ صريحةٍ لا تجميعاً
 *     محتوى)، بحشوةٍ داخليةٍ متساويةٍ بين البرواز والنص، وارتفاعُه
 *     المساحة المتبقية من الشاشة كلها — فلا يتغير بُعدٌ ولا موضعٌ عند
 *     تكبير النص أو تصغيره، والـScroll يتحرك **داخل الإطار** لا الصفحة.
 *  2. **الآيات بالخط العثماني المشكّل**: شرائح ﴿ ﴾ — والأقواس العادية
 *     المطابقة للمصحف تُرقَّى إليها — تُعرض بخط KFGQPC Uthmanic Script
 *     HAFS بخصائص OpenType كما في الأحاديث والأذكار، ونصُّها يُستبدل
 *     بنصّ قاعدة الطبعة المرفقة (مصدر عثماني موثوق) عبر
 *     [KhutbahAyahStyler] — فلا آية مكتوبةً يدوياً.
 */
@Composable
fun KhutbahDisplaySheet(
    savedTitle: String,
    savedText: String,
    savedImages: List<String>,
    /** فتح العارض المكبَّر لصورة الخطبة — البند ٤ من أمر المالك 2026-12-28 */
    onZoomImage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    // اللون الرمادي الخفيف لمرجع التحويل […] — تنسيقٌ موحّد مع حقل الكتابة
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)

    // **v2.5.4 — إصلاح جذري لإزاحة الإطار (بلاغ المالك بلقطة الشاشة 2026-12-25)**:
    // القياس البكسلي للقطة أثبت أن نافذة الـDialog المستقلة نفسها تُنسَق أعرضَ
    // من الشاشة على جهاز المالك (زر الإكس عند x≈1049 بدل 995 المتوقع، وحدّ
    // الإطار الأيمن عند x≈1097 خارج حافة 1080) رغم أن كل حشوات الكود متناظرة
    // منذ v1.104 — علة منصةٍ معروفة في نوافذ Dialog المستقلة مع RTL و
    // edge-to-edge، ولهذا لم تُجبْ إصلاحا الحشوات (v1.104 ثم v2.1.4).
    // العلاج الجذري: لا نافذة مستقلة بعد اليوم — الشاشة تراكبٌ يُرسَمه NoorApp
    // داخل نافذة التطبيق نفسها فوق شريط التنقل (كالمنبثقات التي لا تُزاح
    // أبداً)، وزر الرجوع يغلقها بـBackHandler بدل onDismissRequest.
    BackHandler(onBack = onDismiss)
    // مقياس الخط — يتذكر خلال الجلسة (حفظ الجلسة rememberSaveable)
    var textScale by rememberSaveable { mutableFloatStateOf(1f) }

    // نصوص الآيات العثمانية الموثوقة — قاعدة الطبعة المرفقة تُقرأ مرةً
    // (كاش دائم داخل MushafDb) فلا آيةً معروضةً مكتوبةً يدوياً
    var ayahs by remember { mutableStateOf<List<MushafSearch.Hit>?>(null) }
    LaunchedEffect(Unit) {
        ayahs = withContext(Dispatchers.IO) {
            runCatching { MushafDb.allAyahs(context) }.getOrNull()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxSize()) {
            // الترويسة: زر الإغلاق فقط (أمر المالك 2026-12-26) — النصان
            // التوضيحيان حُذفا وزرا الزوم نُقلا إلى أسفل الإطار، فتُستغَل
            // المساحة العلوية المتحررة كلها لتكبير الإطار لأعلى
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // **الإطار الثابت** — أمر المالك 2026-12-25: «يجب ألا يتأثر
            // الإطار بحجم النص إطلاقاً؛ يبقى الإطار ثابت الأبعاد والموضع،
            // ويتغير حجم النص فقط ويتحرك داخل الإطار مع الـScroll».
            // صندوقٌ ممتدٌّ على المساحة المتبقية كاملةً (weight) بهوامشٍ
            // متساويةٍ يميناً ويساراً وفوقها وتحتها — والإطار داخله
            // fillMaxSize فبُعدُه وموضعُه لا يعرفان الزوم أصلاً،
            // والـScroll صار **داخل** الإطار لا على الصفحة كلها.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.5.dp,
                        // بلون الثيم — لا رمادي الحواف العام
                        MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(Modifier.fillMaxSize()) {
                        // Scroll داخل الإطار — بحشوةٍ داخليةٍ متساويةٍ (٢٠dp)
                        // من كل الجهات فلا يلتصق النص بالبرواز أبداً
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                        ) {
                            if (savedTitle.isNotBlank()) {
                                Text(
                                    text = savedTitle.trim(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = MaterialTheme.typography.titleMedium.fontSize * textScale,
                                        lineHeight = MaterialTheme.typography.titleMedium.lineHeight * textScale,
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                            if (savedImages.isNotEmpty()) {
                                KhutbahImagesRow(
                                    images = savedImages,
                                    editing = false,
                                    onDelete = {},
                                    onReplace = {},
                                    onTap = onZoomImage,
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                            val empty = savedTitle.isBlank() && savedText.isBlank() && savedImages.isEmpty()
                            val displayText = if (empty) {
                                "لم تُجهَّز خطبة الجمعة بعد — جهّزها من الإعدادات.\n" +
                                    "خطبة الجمعة: اكتبها أو اعتمد خطبةً جاهزة، ثم تُعرض هنا يوم الجمعة."
                            } else {
                                savedText.trim().ifBlank { "الخطبة صورٌ فقط — انظر الصور أعلاه" }
                            }
                            // الآيات من المصدر العثماني الموثوق: الشرائح تُقطع
                            // وتُحسم من قاعدة الطبعة عبر KhutbahAyahStyler —
                            // قبل اكتمال القراءة تُعرض كما كُتبت ثم تُرقَّى
                            // لحظة الوصول (كاش دائم فلا قراءة ثانية)
                            val segments = remember(displayText, ayahs) {
                                KhutbahAyahStyler.stylize(displayText, ayahs)
                            }
                            val annotated = remember(segments, textScale, accent, muted) {
                                khutbahAnnotated(segments, textScale, accent, muted)
                            }
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = MaterialTheme.typography.bodyMedium.fontSize * textScale,
                                    // ارتفاعُ سطرٍ مُرحى كي لا تُقصّ الحركاتُ
                                    // العثمانيةُ العاليةُ أسطرَ الآيات عند الزوم
                                    lineHeight = (KHUTBAH_BODY_LINE_SP * textScale).sp,
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (empty) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                // ضبطُ الفقرات على الحدَّين معاً (RTL) — فلا
                                // هامشٌ يغِبّ عن جهةٍ ولا نصٌّ يلاصق البرواز
                                textAlign = TextAlign.Justify,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        // شريط زوم الخط — أسفل الإطار من الداخل (أمر المالك 2026-12-26):
                        // أيقونتا عدسة مكبرة مرسومتان متجهياً بلا حرف «أ» وبلا إيموجي
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KhutbahZoomIconButton(
                                icon = KhutbahZoomOutIcon,
                                contentDescription = "تصغير الخط",
                                enabled = textScale > KHUTBAH_SCALE_MIN,
                                onClick = {
                                    textScale = (textScale - KHUTBAH_SCALE_STEP)
                                        .coerceAtLeast(KHUTBAH_SCALE_MIN)
                                },
                            )
                            Spacer(Modifier.width(16.dp))
                            KhutbahZoomIconButton(
                                icon = KhutbahZoomInIcon,
                                contentDescription = "تكبير الخط",
                                enabled = textScale < KHUTBAH_SCALE_MAX,
                                onClick = {
                                    textScale = (textScale + KHUTBAH_SCALE_STEP)
                                        .coerceAtMost(KHUTBAH_SCALE_MAX)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** سقفا مقياس الخط وخطوته — ١٫٠× إلى ٢٫٦× بخطوة ٠٫٢× */
private const val KHUTBAH_SCALE_MIN = 1f
private const val KHUTBAH_SCALE_MAX = 2.6f
private const val KHUTBAH_SCALE_STEP = 0.2f

/** حجم خط الآية العثماني الأساسي — كما في بطاقات الأحاديث (١٩sp) */
private const val KHUTBAH_VERSE_SP = 19f

/** حجم خط عنوان «المقدمة/الخاتمة» — أوضحَ من المتن قليلًا (١٦sp) */
private const val KHUTBAH_SECTION_TITLE_SP = 16f

/** ارتفاع سطر نص الخطبة الأساسي — مُرحى كي لا تُقصّ حركات الآيات */
private const val KHUTBAH_BODY_LINE_SP = 26f

/**
 * نص الخطبة المعروض — **آلية الأحاديث نفسها**: شرائح الآيات ﴿ ﴾ بالخط
 * العثماني KFGQPC Uthmanic HAFS بخصائص OpenType الموحدة ([NoorUthmani])،
 * وباقي النص بخط النسخ العادي — والنص العثماني نفسه هو نصّ قاعدة الطبعة
 * كما عاد من [KhutbahAyahStyler.stylize] فلا حرفاً مكتوباً يدوياً،
 * وحجمُ خط الآية يتكبّر ويصغُر مع الزوم كالنص كله.
 */
private fun khutbahAnnotated(
    segments: List<KhutbahAyahStyler.Segment>,
    textScale: Float,
    frameColor: Color,
    mutedColor: Color,
): AnnotatedString = buildAnnotatedString {
    for (seg in segments) {
        val segStart = length
        if (seg.isVerse) {
            pushStyle(
                SpanStyle(
                    fontFamily = NoorUthmani.FAMILY,
                    fontSize = (KHUTBAH_VERSE_SP * textScale).sp,
                ),
            )
            append(seg.text)
            pop()
        } else {
            append(seg.text)
            // عنوانا «المقدمة/الخاتمة» والفاصل المرسوم (سطر المدّ) يتلوّنان
            // بلون الإطار/الثيم ويتبعان الزوم مع النص كله، وهامشهما عن
            // حواف الإطار مضمونٌ بحشوة النص الداخلية (أمر المالك 2026-12-26)
            var lineStart = 0
            for (line in seg.text.split('\n')) {
                val trimmed = line.trim()
                val isTitle = KhutbahSectionMark.isSectionTitle(trimmed)
                val isLine = KhutbahSectionMark.isSeparatorLine(trimmed)
                if (trimmed.isNotEmpty() && (isTitle || isLine)) {
                    val s = segStart + lineStart + line.indexOf(trimmed)
                    addStyle(
                        if (isTitle) {
                            SpanStyle(
                                color = frameColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = (KHUTBAH_SECTION_TITLE_SP * textScale).sp,
                            )
                        } else {
                            SpanStyle(color = frameColor)
                        },
                        s,
                        s + trimmed.length,
                    )
                }
                lineStart += line.length + 1
            }
            // مرجع التحويل […] رماديٌّ خفيفٌ في العرض أيضًا — تنسيقٌ موحّد
            // مع حقل الكتابة (أمر المالك 2026-12-26)
            for (ref in Regex("\\[[^\\]\\n]*\\]").findAll(seg.text)) {
                addStyle(
                    SpanStyle(color = mutedColor),
                    segStart + ref.range.first,
                    segStart + ref.range.last + 1,
                )
            }
        }
    }
}

/**
 * أيقونتا عدسة المكبرة مرسومتان متجهياً محلياً (أمر المالك 2026-12-26: «استبدل
 * النص برمز/أيقونة بصرية تعبّر عن التكبير والتصغير بوضوح… بدون استخدام إيموجي»)
 * — دائرةٌ بذراعٍ وعلامة زائد/ناقص، بلا أي اعتمادية أيقوناتٍ جديدة.
 */
private fun khutbahZoomIcon(withPlus: Boolean, name: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
        ) {
            // العدسة — دائرة كاملة بذراعٍ سفلية
            moveTo(17f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, false, false, 4f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, false, false, 17f, 10.5f)
            moveTo(15.3f, 15.3f)
            lineTo(20f, 20f)
            if (withPlus) {
                // علامة الزائد الرأسية
                moveTo(10.5f, 7.7f)
                lineTo(10.5f, 13.3f)
            }
            // الشريط الأفقي — زائدٌ مع الرأسية، ناقصٌ وحده
            moveTo(7.7f, 10.5f)
            lineTo(13.3f, 10.5f)
        }
    }.build()

/** تكبير الخط — عدسة مكبرة بعلامة زائد */
private val KhutbahZoomInIcon: ImageVector = khutbahZoomIcon(withPlus = true, name = "KhutbahZoomIn")

/** تصغير الخط — عدسة مكبرة بعلامة ناقص */
private val KhutbahZoomOutIcon: ImageVector = khutbahZoomIcon(withPlus = false, name = "KhutbahZoomOut")

/**
 * زر دائري أنيق لتكبير/تصغير الخط بهوية الثيم — أيقونة متجهية بدل النص،
 * ويخفت الحدّ والرمز معاً حين يبلغ المقياس سقفَه أو أرضيّتَه.
 */
@Composable
private fun KhutbahZoomIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(
                if (enabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.04f)
                },
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(
                    alpha = if (enabled) 0.28f else 0.12f,
                ),
                CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * صور الخطبة — **بطاقات كامل العرض** (أمر المالك 2026-12-28 البند ٤:
 * «الصورة تظهر بحجم إطار عرض الخطبة كامل داخل المحرر بحيث يمكن قراءة
 * النص المكتوب/المطبوع داخلها») — الضغطة تفتح العارض المكبَّر بالإصبعين،
 * وفي التحرير زرا الاستبدال والحذف تحت كل صورة — **وزر الإضافة أُزيل
 * من هنا** نُقِل إلى الشريط السفلي للمحرر فلا تكرار.
 */
@Composable
internal fun KhutbahImagesRow(
    images: List<String>,
    editing: Boolean,
    onDelete: (String) -> Unit,
    onReplace: (String) -> Unit,
    /** الضغطة على الصورة تفتح العارض المكبَّر — null يلغي الضغطة */
    onTap: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    // عرض البطاقة الداخلية تقريبيًّا — عرض الشاشة ناقص حشوات الصفحة والبطاقة
    val innerWidthDp = (LocalConfiguration.current.screenWidthDp - 28).coerceAtLeast(180)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        images.take(6).forEach { fileName ->
            var bmp by remember(fileName) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(fileName) {
                bmp = withContext(Dispatchers.IO) {
                    // الجذر المُصلَح (alpha59): فكٌّ مصغَّر مسبقاً — والحافة
                    // الجديدة كامل العرض (١٠٨٠px) كي يُقرأ ما داخل الصورة
                    val file = File(File(context.filesDir, "khutbah_images"), fileName)
                    decodeKhutbahImage(file.absolutePath, KHUTBAH_IMAGE_CARD_PX)
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(6.dp)) {
                    // الارتفاع بنسبة الصورة الحقيقية — كامل العرض مع سقفٍ
                    // كي لا تبتلع صورةٌ رأسيةٌ طويلةُ شاشةَ المحرر كلها
                    val cardHeight = bmp?.let {
                        ((innerWidthDp * it.height) / it.width.coerceAtLeast(1)).coerceIn(120, KHUTBAH_IMAGE_CARD_MAX_DP)
                    } ?: KHUTBAH_IMAGE_CARD_MAX_DP
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeight.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                            .clickable(enabled = onTap != null && bmp != null) { onTap?.invoke(fileName) },
                    ) {
                        val image = bmp
                        if (image != null) {
                            androidx.compose.foundation.Image(
                                bitmap = image,
                                contentDescription = "صورة الخطبة",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)),
                            )
                        }
                    }
                    if (editing) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SheetChip("استبدال", filled = false, accent = accent, modifier = Modifier.weight(1f), onClick = { onReplace(fileName) })
                            SheetChip("حذف", filled = false, accent = accent, modifier = Modifier.weight(1f), onClick = { onDelete(fileName) })
                        }
                    }
                }
            }
        }
    }
}

/** فكُّ صورة الخطبة مصغَّراً حتى الحافة المطلوبة — فشلٌ آمن يعود بلا صورة */
private fun decodeKhutbahImage(path: String, targetPx: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val sample = KhutbahLibrary.thumbnailSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
    BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        },
    )
}.getOrNull()?.asImageBitmap()

// ════════════════════════════════════════════════════════════════════
// **المحرر الكامل الشاشة** — أمر المالك 2026-12-28 (خمسة بنود):
// 1) زر «تنسيق النص» صار في الشريط السفلي باسمٍ أوضح «تحويل الاختصارات»
//    بأيقونة عصا السحر.
// 2) المحرر يفتح كامل الشاشة: بلا عنوانٍ علوي، بزر رجوعٍ صغير، وشريط
//    التنقل السفلي للتطبيق مخفيٌّ خلفه (تراكبٌ كامل)، وشريط الأدوات
//    فوق الكيبورد دائماً عبر WindowInsets.safeDrawing — اتحادُ الكيبورد
//    وشريط النظام بحسابٍ واحدٍ فلا تكرارَ ولا فجوة.
// 3) الآيات بعد «تحويل الاختصارات» ﴾…﴿ بالخط العثماني المشكّل KFGQPC
//    بخصائص OpenType داخل المحرر نفسه عبر visualTransformation.
// 4) إضافة صورة من المعرض أو الكاميرا من الشريط السفلي، والضغطة على
//    الصورة تفتح العارض المكبَّر، والاستبدال والحذف تحت كل صورة.
// 5) تلميح الاختصارات في Placeholder الحقل الفارغ + زر «؟» يشرحها.
//
// تعديل 2026-12-29 (أمر المالك): النص الإرشادي الذي كان فوق زر
// «تحويل الاختصارات» أُزيل نهائيًّا — الشرح كاملٌ عبر زر «؟» حصراً؛
// والشريط بلا تمريرٍ أفقيٍّ نهائيًّا — أزرار الوظائف تتدفق تلقائياً
// على سطرين حين تضيق المساحة، ورموز ﷺ و( ) : * سطرٌ خاصٌّ أسفل
// على اليمين لسهولة الكتابة؛ ومنع تكرار نفس المقدمة/الخاتمة.
//
// إعادة التصميم (توجيه المالك 2026-12-30): الشريط السفلي سطرٌ واحدٌ
// من أزرار أيقونيةٍ صغيرةٍ بلا نصوص، وزر «التعليمات» مدموجٌ فيه ويفتح
// نافذة شرحٍ كاملةً (~٨٠٪ من الشاشة): الأيقونات ثم صيغ الاختصارات
// ثم النجمة (*) = من…إلى ثم الرموز الدينية ثم الأمثلة، وتلميح الحقل
// الفارغ يبدأ بـ«مثال:».
//
// توجيه المالك 2026-12-31 (الجولة الثانية): (١) سطرُ الرموز أبقِ فيه
// ( ) : * وﷺ وﷻ وزر البسملة فقط فحُذفت ؓ وؒ؛ (٢) ﷺ وﷻ بلا عريضٍ
// وبحجمٍ أكبر قليلاً واضحتين؛ (٣) أزرار الشريط الثمانية تُرتَّب
// بالضغط المطول ثم السحب والإفلات ويُحفظ الترتيب تلقائياً في تفضيلات
// القسم (KhutbahToolbarPrefs)؛ (٤) أيقونة التعليمات لمبةٌ؛ (٥) زر
// «حجم الخط» في السطر الذي يعلو سطر الرموز يفتح أربع درجاتٍ (١٤/١٦/١٨/٢٠)
// ويُحفظ الاختيار تلقائياً — والآيات العثمانية تتبع الحجمَ (+٣ نقاط).
// ════════════════════════════════════════════════════════════════════

/** حجم خط الآية داخل المحرر — أوضحُ من متن الكتابة بثلاث نقاطٍ مهما كبر الحجم المختار */
private const val KHUTBAH_EDITOR_VERSE_EXTRA_SP = 3f

/** نسبة ارتفاع سطر المحرر إلى حجم خطه — ٢٦/١٤ كما في التصميم الأصلي فلا تغيّر الإيقاع */
private const val KHUTBAH_EDITOR_LINE_RATIO = 26f / 14f

/** سقف ارتفاع بطاقة الصورة داخل المحرر/العرض بالـdp */
private const val KHUTBAH_IMAGE_CARD_MAX_DP = 280

/** حافة فك بطاقة الصورة — كامل العرض بذاكرةٍ آمنة */
private const val KHUTBAH_IMAGE_CARD_PX = 1080

/** حافة فك صورة العارض المكبَّر — الملفات مخزّنةٌ حتى ١٦٠٠px أصلًا */
private const val KHUTBAH_VIEWER_TARGET_PX = 1600

/** حجم رمزي ﷺ وﷻ في أزرار الصف الرمزي — أكبر قليلاً من العنوان الصغير كي تظهرا واضحتين */
private const val KHUTBAH_HONORIFIC_SP = 17f

/** لوحات المحرر السفلية — قالبُ مقدمةٍ أو خاتمةٍ أو مصدرُ الصورة أو حجم الخط */
private enum class KhutbahPanel { INTRO, CONCLUSION, SOURCE, FONTSIZE }

/**
 * **المحرر الكامل الشاشة لكتابة خطبة الجمعة** — أمر المالك 2026-12-28.
 * يُفتَح تراكباً فوق كل شيء من حالة الجذر (درس الإطار المزاح 2026-12-25:
 * لا نوافذ Dialog مستقلة) — والرجوع يحفظ أولًا فلا يضيع حرفٌ للإمام.
 */
@Composable
fun KhutbahEditorSheet(
    savedTitle: String,
    savedText: String,
    savedImages: List<String>,
    introTemplates: List<KhutbahTemplate>,
    conclusionTemplates: List<KhutbahTemplate>,
    onSetKhutbah: (String, String) -> Unit,
    /** إضافة الخطبة إلى «الخطب المحفوظة» تلقائياً عند الحفظ (2026-12-31) */
    onAddSavedSermon: (String, String) -> Unit,
    onImportImage: (android.net.Uri) -> Unit,
    onReplaceImage: (String, android.net.Uri) -> Unit,
    onDeleteImage: (String) -> Unit,
    /** بذرة عنوانٍ ونصٍّ — تُملأ مرةً واحدةً عند الفتح ثم تُستهلَك */
    seed: KhutbahEditorSeed?,
    onSeedConsumed: () -> Unit,
    /** عرض الخطبة في شاشة العرض الكاملة — بعد الحفظ */
    onShow: () -> Unit,
    onDismiss: () -> Unit,
    /** فتح العارض المكبَّر لصورةٍ (البند ٤) */
    onZoomImage: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val context = LocalContext.current

    var title by remember { mutableStateOf(seed?.title ?: savedTitle) }
    // قيمة الحقل بحالة التحديد كي تُدرَج الرموز السريعة عند المؤشر
    var textValue by remember { mutableStateOf(TextFieldValue(seed?.text ?: savedText)) }
    var panel by remember { mutableStateOf<KhutbahPanel?>(null) }
    // نافذة التعليمات الكاملة — إعادة التصميم (توجيه المالك 2026-12-30)
    var showHelp by remember { mutableStateOf(false) }
    var replaceTarget by remember { mutableStateOf<String?>(null) }
    var formatNotice by remember { mutableStateOf<String?>(null) }
    var savedNotice by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // توجيه المالك 2026-12-31 (البندان ٣ و٥): ترتيب أزرار الشريط السفلي
    // بالضغط المطول والسحب وحجم خط المحرر — كلاهما يُحفظ تلقائياً في
    // تفضيلاتٍ صغيرةٍ مستقلةٍ داخل قسم الخطبة فلا يُلمس أي تخزينٍ آخر
    var toolbarOrder by remember { mutableStateOf(KhutbahToolbarPrefs.sanitizeOrder(null)) }
    var editorFontSp by remember { mutableStateOf(KhutbahToolbarPrefs.DEFAULT_FONT_SP) }
    LaunchedEffect(Unit) {
        val savedOrder = withContext(Dispatchers.IO) { KhutbahToolbarPrefs.loadOrder(context) }
        toolbarOrder = KhutbahToolbarPrefs.sanitizeOrder(savedOrder)
        editorFontSp = withContext(Dispatchers.IO) { KhutbahToolbarPrefs.loadFontSp(context) }
    }
    // الحفظ التلقائي للترتيب — كل تبديلٍ أو إفلاتٍ يكتب فوراً (الكتابة
    // صغيرةٌ وفوريةٌ في الذاكرة والقرص لاحقاً — لا انتظارَ ولا زرَّ حفظ)
    LaunchedEffect(toolbarOrder) {
        withContext(Dispatchers.IO) {
            runCatching { KhutbahToolbarPrefs.saveOrder(context, toolbarOrder) }
        }
    }

    // الحفظ محصَّن — الرجوع والعرض والحفظ كلها تمرّ به فلا ضياعَ أبدًا
    fun saveNow() {
        CrashLog.breadcrumb("خطبة: حفظ الخطبة من المحرر الكامل")
        runCatching {
            onSetKhutbah(
                title.take(MAX_KHUTBAH_CHARS),
                textValue.text.take(MAX_KHUTBAH_CHARS),
            )
        }.onFailure {
            CrashLog.note("خطبة: فشل حفظ الخطبة", it)
        }
    }
    BackHandler(onBack = { saveNow(); onDismiss() })

    LaunchedEffect(Unit) {
        if (seed != null) onSeedConsumed()
        CrashLog.breadcrumb("خطبة: فتح المحرر الكامل")
        withContext(Dispatchers.IO) { cleanStaleCameraFiles(context) }
    }
    LaunchedEffect(savedNotice) {
        if (savedNotice) {
            kotlinx.coroutines.delay(2200)
            savedNotice = false
        }
    }

    // البند ١ — «تحويل الاختصارات» من الشريط السفلي: نفس محرّك «تنسيق
    // النص» المعتمد (KhutbahShortcut النقي + Resolver الحي) بلا تغيير
    fun transformNow() {
        CrashLog.breadcrumb("خطبة: تحويل الاختصارات")
        formatNotice = null
        val raw = textValue.text
        val startSel = textValue.selection.min.coerceIn(0, raw.length)
        scope.launch(Dispatchers.IO) {
            // التحصين: قاعدةٌ غائبةٌ أو عطلٌ يُنَبَّه بلا انهيارٍ وبلا تغيير
            runCatching {
                val bookIndex = KhutbahShortcutResolver.bookIndex(context)
                val hadiths = KhutbahShortcutResolver.loadHadiths(
                    context,
                    KhutbahShortcut.parse(raw, bookIndex),
                )
                val result = KhutbahShortcut.transform(
                    raw,
                    KhutbahShortcutResolver.AyahSource(context),
                    hadiths,
                    bookIndex,
                )
                withContext(Dispatchers.Main) {
                    textValue = TextFieldValue(
                        result.replacedText,
                        TextRange(result.replacedText.length.coerceAtMost(startSel)),
                    )
                    formatNotice = result.errors
                        .take(4)
                        .joinToString("\n")
                        .ifEmpty { null }
                }
            }.onFailure {
                CrashLog.note("خطبة: فشل تحويل الاختصارات", it)
                withContext(Dispatchers.Main) {
                    formatNotice = "تعذّر التحويل الآن — حاول مجدداً"
                }
            }
        }
    }

    // منتقيات الصور — مسجّلةٌ دائمًا كي لا تفقد نتيجتها
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val target = replaceTarget
        replaceTarget = null
        uri?.let {
            CrashLog.breadcrumb("خطبة: اختيار صورة من المعرض")
            if (target != null) onReplaceImage(target, it) else onImportImage(it)
        }
    }
    var cameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { ok ->
        val target = replaceTarget
        replaceTarget = null
        val uri = cameraUri
        cameraUri = null
        if (ok && uri != null) {
            CrashLog.breadcrumb("خطبة: صورة من الكاميرا")
            if (target != null) onReplaceImage(target, uri) else onImportImage(uri)
        }
    }
    // البند ٤ — التصوير بالكاميرا: ملفٌّ داخل مجلد صور الخطبة عبر
    // FileProvider (مساره مُعلَنٌ في file_paths.xml) فلا إذنَ RUNTIME
    fun launchCamera() {
        val dir = File(context.filesDir, "khutbah_images").apply { if (!exists()) mkdirs() }
        val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = runCatching {
            androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        }.getOrNull()
        if (uri == null) {
            CrashLog.note("خطبة: تعذّر تهيئة الكاميرا", IllegalStateException("FileProvider"))
            return
        }
        cameraUri = uri
        CrashLog.breadcrumb("خطبة: فتح الكاميرا")
        cameraLauncher.launch(uri)
    }

    // إدراج رمز الاختصار السريع أو الرمز ﷺ عند مؤشر الكتابة (أمر المالك
    // 2026-12-29: زر ﷺ يُدرج الرمز في موضع المؤشر كالرموز الأربعة)
    fun insertSymbol(symbol: String) {
        val sel = textValue.selection.min.coerceIn(0, textValue.text.length)
        val endSel = textValue.selection.max.coerceIn(sel, textValue.text.length)
        val newText = textValue.text.substring(0, sel) + symbol + textValue.text.substring(endSel)
        textValue = TextFieldValue(newText, TextRange(sel + symbol.length))
    }

    val canShow = textValue.text.isNotBlank() || savedImages.isNotEmpty()

    // وصف أزرار الشريط السفلي بترتيبها المحفوظ — التنقية تضمن أن كل
    // معرّفٍ معلومٍ فلا فرعَ مجهولاً ولا زرَّ فاضياً أبداً
    val toolbarActions = remember(toolbarOrder, canShow) {
        toolbarOrder.map { id ->
            when (id) {
                KhutbahToolbarPrefs.ACTION_HELP ->
                    KhutbahToolbarAction(id, KhutbahHelpIcon, "التعليمات")
                KhutbahToolbarPrefs.ACTION_INTRO ->
                    KhutbahToolbarAction(id, KhutbahIntroIcon, "مقدمة")
                KhutbahToolbarPrefs.ACTION_CONCLUSION ->
                    KhutbahToolbarAction(id, KhutbahConclusionIcon, "خاتمة")
                KhutbahToolbarPrefs.ACTION_TRANSFORM ->
                    KhutbahToolbarAction(id, KhutbahWandIcon, "تحويل الاختصارات")
                KhutbahToolbarPrefs.ACTION_IMAGE ->
                    KhutbahToolbarAction(id, KhutbahImageIcon, "صورة")
                KhutbahToolbarPrefs.ACTION_FONT_SIZE ->
                    KhutbahToolbarAction(id, KhutbahFontSizeIcon, "حجم الخط")
                KhutbahToolbarPrefs.ACTION_SHOW ->
                    KhutbahToolbarAction(id, KhutbahEyeIcon, "عرض", enabled = canShow)
                else -> // ACTION_SAVE — الفرع الأخير المعروف
                    KhutbahToolbarAction(id, KhutbahSaveIcon, "حفظ", filled = true)
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            // اتحاد حواف النظام والكيبورد بحسابٍ واحد — الشريط السفلي فوق
            // الكيبورد تماماً فلا تكرارَ في الحشوة ولا فجوةٍ تحت
            .windowInsetsPadding(WindowInsets.safeDrawing),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxSize()) {
            // الترويسة: زر رجوعٍ صغير فقط — بلا عنوانٍ علوي (البند ٢)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                        .clickable { saveNow(); onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (savedNotice) {
                    Text(
                        text = "تم الحفظ في الخطب المحفوظة",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            // عنوان الخطبة — حقلٌ مصغَّرٌ بارتفاعٍ ضيقٍ (توجيه المالك
            // 2026-12-31: «تصغير حقل عنوان الخطبة لأنه واخد مساحة كبيرة»)
            var titleFocused by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (titleFocused) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { titleFocused = it.isFocused }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    decorationBox = { inner ->
                        Box {
                            if (title.isBlank()) {
                                Text(
                                    text = "عنوان الخطبة",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            if (savedImages.isNotEmpty()) {
                KhutbahImagesRow(
                    images = savedImages,
                    editing = true,
                    onDelete = onDeleteImage,
                    onReplace = { fileName ->
                        replaceTarget = fileName
                        panel = KhutbahPanel.SOURCE
                    },
                    onTap = onZoomImage,
                )
                Spacer(Modifier.height(8.dp))
            }
            // حقل النص — يملأ المساحة المتبقية ويتمرر داخلياً (حقلٌ بحدود
            // مغلقة فلا تمريرٌ متداخلٌ — درس الجلتش alpha58/63)، وتلميحُ
            // الاختصارات يظهر حين يكون فارغاً (البند ٥). لا maxLines ولا
            // قصٍّ ولا تمريرٍ أفقيٍّ — فالآيات المحوّلة تلفّ تلقائياً على
            // الأسطر وتظهر كاملةً، والمرجع [السورة: الآية] يظهر كاملاً
            OutlinedTextField(
                value = textValue,
                onValueChange = {
                    textValue = it
                    formatNotice = null
                },
                placeholder = {
                    Text(
                        text = KHUTBAH_EDITOR_HINT,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = accent,
                ),
                // البند ٣ — التلوين أثناء الكتابة + الآيات المحوّلة ﴾…﴿
                // بالخط العثماني المشكّل داخل المحرر نفسه — وحجمُ الخط
                // المختار يُطبَّق هنا (توجيه المالك 2026-12-31 البند ٥)
                visualTransformation = khutbahEditorTransformation(accent, muted, editorFontSp),
                textStyle = TextStyle(
                    fontSize = editorFontSp.sp,
                    lineHeight = (editorFontSp * KHUTBAH_EDITOR_LINE_RATIO).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                minLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            formatNotice?.let { notice ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = notice,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            // لوحة الخيارات — قالبُ مقدمةٍ أو خاتمةٍ أو مصدرُ الصورة أو الشرح
            panel?.let { active ->
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    ) {
                        when (active) {
                            KhutbahPanel.INTRO -> KhutbahTemplateChooserPanel(
                                accent = accent,
                                title = "اختر مقدمة تُدرج في صدر الخطبة",
                                templates = introTemplates,
                                onPick = { tpl ->
                                    // منع تكرار نفس المقدمة (أمر المالك
                                    // 2026-12-29): المقدمة المختلفة مسموحة
                                    // والمُكرَّرة تُنَبَّه بلا إدراجٍ ثانٍ —
                                    // وحذفُها من النص يعيد فتح الإدراج
                                    if (KhutbahSectionMark.containsSection(textValue.text, tpl.text)) {
                                        formatNotice = "المقدمة موجودة بالفعل"
                                        panel = null
                                    } else {
                                        val newText = KhutbahSectionMark.insertIntro(textValue.text, tpl.text)
                                        textValue = TextFieldValue(newText, TextRange(newText.length))
                                        panel = null
                                    }
                                },
                                onDismiss = { panel = null },
                            )
                            KhutbahPanel.CONCLUSION -> KhutbahTemplateChooserPanel(
                                accent = accent,
                                title = "اختر خاتمة تُدرج في ذيل الخطبة",
                                templates = conclusionTemplates,
                                onPick = { tpl ->
                                    // منع تكرار نفس الخاتمة بنفس مبدأ المقدمة
                                    if (KhutbahSectionMark.containsSection(textValue.text, tpl.text)) {
                                        formatNotice = "الخاتمة موجودة بالفعل"
                                        panel = null
                                    } else {
                                        val newText = KhutbahSectionMark.insertConclusion(textValue.text, tpl.text)
                                        textValue = TextFieldValue(newText, TextRange(newText.length))
                                        panel = null
                                    }
                                },
                                onDismiss = { panel = null },
                            )
                            KhutbahPanel.SOURCE -> KhutbahSourcePanel(
                                accent = accent,
                                replacing = replaceTarget != null,
                                onGallery = {
                                    panel = null
                                    pickImage.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onCamera = {
                                    panel = null
                                    launchCamera()
                                },
                                onCancel = { panel = null },
                            )
                            KhutbahPanel.FONTSIZE -> KhutbahFontSizePanel(
                                accent = accent,
                                currentSp = editorFontSp,
                                onPick = { sp ->
                                    // تطبيقٌ فوريٌّ على المحرر + حفظٌ تلقائيٌّ
                                    // للحجم المختار (توجيه المالك 2026-12-31)
                                    editorFontSp = sp
                                    scope.launch(Dispatchers.IO) {
                                        runCatching { KhutbahToolbarPrefs.saveFontSp(context, sp) }
                                    }
                                    panel = null
                                },
                                onDismiss = { panel = null },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            // **الشريط السفلي — ثمانية أزرار أيقونيةٍ صغيرةٍ قابلةٌ للترتيب
            // بالضغط المطول ثم السحب والإفلات** (توجيه المالك 2026-12-31
            // البندان ٣ و٥): التعليمات بأيقونة اللمبة ومقدمةٌ وخاتمةٌ
            // وتحويلُ الاختصارات وصورةٌ وحجمُ خطٍّ وعرضٌ وحفظٌ — كل إفلاتٍ
            // يحفظ الترتيب تلقائياً فتبقى الأزرار كما رتّبها الإمام
            KhutbahToolbarRow(
                accent = accent,
                actions = toolbarActions,
                onMove = { from, to ->
                    toolbarOrder = KhutbahToolbarPrefs.move(toolbarOrder, from, to)
                },
                onAction = { id ->
                    when (id) {
                        KhutbahToolbarPrefs.ACTION_HELP -> { panel = null; showHelp = true }
                        KhutbahToolbarPrefs.ACTION_INTRO ->
                            panel = if (panel == KhutbahPanel.INTRO) null else KhutbahPanel.INTRO
                        KhutbahToolbarPrefs.ACTION_CONCLUSION ->
                            panel = if (panel == KhutbahPanel.CONCLUSION) null else KhutbahPanel.CONCLUSION
                        KhutbahToolbarPrefs.ACTION_TRANSFORM -> { panel = null; transformNow() }
                        KhutbahToolbarPrefs.ACTION_IMAGE -> {
                            replaceTarget = null
                            panel = if (panel == KhutbahPanel.SOURCE) null else KhutbahPanel.SOURCE
                        }
                        KhutbahToolbarPrefs.ACTION_FONT_SIZE ->
                            panel = if (panel == KhutbahPanel.FONTSIZE) null else KhutbahPanel.FONTSIZE
                        KhutbahToolbarPrefs.ACTION_SHOW -> { panel = null; saveNow(); onShow() }
                        KhutbahToolbarPrefs.ACTION_SAVE -> {
                            panel = null
                            saveNow()
                            // الحفظ التلقائي للخطب المحفوظة — بلا خطوةٍ إضافية
                            // (توجيه المالك 2026-12-31: «عند الحفظ تظهر تلقائياً»)
                            onAddSavedSermon(
                                title.take(MAX_KHUTBAH_CHARS),
                                textValue.text.take(MAX_KHUTBAH_CHARS),
                            )
                            savedNotice = true
                        }
                    }
                },
            )
            Spacer(Modifier.height(2.dp))
            // صف الرموز — أسفل الشريط (توجيه المالك 2026-12-31: «أبقِ في
            // سطر الرموز فقط ( ) : * وﷺ وﷻ وزر البسملة»): ؓ وؒ أُزيلتا
            // من الصف فبقي سبعة، والرمزان الدينيان بلا عريضٍ وبحجمٍ أكبر
            // قليلاً كي تظهرا واضحتين — أزرارٌ مرنةٌ تشارك عرض السطر
            // بالوزن فلا تفيض ولا تحتاج تمريراً
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.Start),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
            ) {
                KhutbahSymbolButton(symbol = "ﷺ", larger = true, modifier = Modifier.weight(1f)) { insertSymbol("\uFDFA") }
                KhutbahSymbolButton(symbol = "ﷻ", larger = true, modifier = Modifier.weight(1f)) { insertSymbol("\uFDFB") }
                KhutbahSymbolButton(symbol = "(", modifier = Modifier.weight(1f)) { insertSymbol("(") }
                KhutbahSymbolButton(symbol = ")", modifier = Modifier.weight(1f)) { insertSymbol(")") }
                KhutbahSymbolButton(symbol = ":", modifier = Modifier.weight(1f)) { insertSymbol(":") }
                KhutbahSymbolButton(symbol = "*", modifier = Modifier.weight(1f)) { insertSymbol("*") }
                KhutbahBasmalaButton(accent = accent, modifier = Modifier.weight(2f)) { insertSymbol(KHUTBAH_BASMALA) }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
    // نافذة التعليمات — تُركَّب فوق المحرر حين يُطلبها زر «التعليمات» (2026-12-30)
    if (showHelp) {
        KhutbahHelpDialog(accent = accent, muted = muted, onDismiss = { showHelp = false })
    }
}

/** تلميح الحقل الفارغ — يبدأ بـ«مثال:» (توجيه المالك 2026-12-30) ويتوارى مع أول حرفٍ يُكتب */
private const val KHUTBAH_EDITOR_HINT =
    "مثال: اكتب (البقرة:255) لإدراج آية، أو (البخاري:1) لإدراج حديث، ثم اضغط «تحويل الاختصارات»."

/** لوحة مصدر الصورة — المعرض أو الكاميرا (البند ٤) */
@Composable
private fun KhutbahSourcePanel(
    accent: Color,
    replacing: Boolean,
    onGallery: () -> Unit,
    onCamera: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = if (replacing) "استبدال الصورة — اختر المصدر" else "إضافة صورة — اختر المصدر",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.weight(1f),
        )
        SheetChip("إلغاء", filled = false, accent = accent, onClick = onCancel)
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KhutbahToolButton(
            icon = KhutbahGalleryIcon,
            label = "اختيار من المعرض",
            accent = accent,
            modifier = Modifier.weight(1f),
            onClick = onGallery,
        )
        KhutbahToolButton(
            icon = KhutbahCameraIcon,
            label = "التصوير بالكاميرا",
            accent = accent,
            modifier = Modifier.weight(1f),
            onClick = onCamera,
        )
    }
}

/**
 * **نافذة التعليمات الكاملة** — إعادة التصميم (توجيه المالك 2026-12-30
 * وتحديثه 2026-12-31): نافذة Compose (~٨٠٪ من الشاشة) تشرح بالترتيب:
 * أيقونات الشريط الثمانية وترتيبها بالسحب وحجم الخط، ثم صيغ الاختصارات
 * الأربع، ثم النجمة (*) بمعناها «من…إلى»، ثم الرموز الدينية وزر
 * البسملة، ثم أمثلة تطبيقية — بالاتجاه من اليمين لليسار وبألوان الثيم،
 * وقابلةٌ للتمرير.
 */
@Composable
private fun KhutbahHelpDialog(accent: Color, muted: Color, onDismiss: () -> Unit) {
    // نوافذ Dialog لا ترث اتجاه التخطيط دائماً — يُمرَّر صراحةً كي تُرتَّب
    // المحتويات يميناً لليسار كما التطبيق كله (درس RTL المتكرر)
    val layoutDirection = LocalLayoutDirection.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.background,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    // ~٨٠٪ من الشاشة عرضاً وارتفاعاً (توجيه المالك 2026-12-30)
                    .fillMaxWidth(0.8f)
                    .fillMaxHeight(0.8f),
            ) {
                Column(Modifier.fillMaxSize()) {
                    // الترويسة — العنوان وزر الإغلاق الدائري الصغير
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "التعليمات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق التعليمات",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp),
                    ) {
                        // ١ — أيقونات الشريط الثمانية
                        KhutbahHelpSectionTitle("أيقونات الشريط السفلي")
                        KhutbahHelpIconLine(
                            KhutbahHelpIcon,
                            "التعليمات",
                            "يفتح هذه النافذة — شرح كل أزرار الشريط وصيغ الاختصارات والرموز الدينية.",
                        )
                        KhutbahHelpIconLine(
                            KhutbahIntroIcon,
                            "مقدمة",
                            "يفتح قوائم المقدمات الجاهزة — إدراج قالبٍ في صدر الخطبة فوق عنوان «المقدمة».",
                        )
                        KhutbahHelpIconLine(
                            KhutbahConclusionIcon,
                            "خاتمة",
                            "يفتح قوائم الخواتم الجاهزة — إدراج قالبٍ في ذيل الخطبة فوق عنوان «الخاتمة».",
                        )
                        KhutbahHelpIconLine(
                            KhutbahWandIcon,
                            "تحويل الاختصارات",
                            "يحوّل صيغ الاختصارات بين القوسين إلى نصوصها الكاملة: الآيات ﴿…﴾ بالخط العثماني والأحاديث «…».",
                        )
                        KhutbahHelpIconLine(
                            KhutbahImageIcon,
                            "صورة",
                            "يضيف صورةً للخطبة من المعرض أو بالتصوير، والضغطة على الصورة تفتح العارض المكبَّر.",
                        )
                        KhutbahHelpIconLine(
                            KhutbahFontSizeIcon,
                            "حجم الخط",
                            "يفتح درجات حجم خط المحرر — ١٤ عادي و١٦ متوسط و١٨ كبير و٢٠ أكبر — والاختيار يُحفظ تلقائياً ويبقى للمرات القادمة.",
                        )
                        KhutbahHelpIconLine(
                            KhutbahEyeIcon,
                            "عرض",
                            "يعرض الخطبة كاملة الشاشة كما ستُقرأ من زر الرئيسية يوم الجمعة — ويحفظ قبل العرض.",
                        )
                        KhutbahHelpIconLine(
                            KhutbahSaveIcon,
                            "حفظ",
                            "يحفظ الخطبة فوراً ويضيفها تلقائياً إلى «الخطب المحفوظة» — والرجوع من المحرر يحفظ كذلك فلا يضيع حرفٌ.",
                        )
                        KhutbahHelpLine(
                            "ترتيب الأزرار — اضغط مطولاً على أي زرٍ من الشريط السفلي ثم اسحبه وأفلته حيث تشاء؛ الترتيب الجديد يُحفظ تلقائياً ويبقى في المرات القادمة.",
                            muted,
                        )
                        // ٢ — صيغ الاختصارات
                        KhutbahHelpSectionTitle("صيغ الاختصارات")
                        KhutbahHelpLine(
                            "(السورة:الآية) — تُدرج نص الآية بالخط العثماني المشكّل بين ﴿ ﴾ والمرجع [البقرة: 255] في الذيل. مثال: (البقرة:255)",
                        )
                        KhutbahHelpLine(
                            "(السورة:آية1*آية2) — تُدرج نطاق آياتٍ متتالية ورقم كل آيةٍ بينها. مثال: (البقرة:2*5)",
                        )
                        KhutbahHelpLine(
                            "(الكتاب:الحديث) — يُدرج نص الحديث بين « » والمرجع [صحيح البخاري: 1] في الذيل. مثال: (البخاري:1)",
                        )
                        KhutbahHelpLine(
                            "(الكتاب:حديث1*حديث2) — تُدرج نطاق أحاديثٍ متتالية كلٌّ بين « ». مثال: (البخاري:1*5)",
                        )
                        // ٣ — النجمة = من…إلى
                        KhutbahHelpSectionTitle("النجمة (*) = من … إلى")
                        KhutbahHelpLine(
                            "النجمة بين الرقمين تعني «نطاقاً من…إلى»: (البقرة:255*258) تُدرج الآيات من 255 إلى 258، و(البخاري:1*5) تُدرج الأحاديث من الحديث الأول إلى الخامس.",
                        )
                        // ٤ — الرموز الدينية وزر البسملة
                        KhutbahHelpSectionTitle("الرموز الدينية وزر البسملة")
                        KhutbahHelpLine("ﷺ — صلى الله عليه وسلم: تُدرج في موضع المؤشر.")
                        KhutbahHelpLine("ﷻ — جل جلاله: تُدرج في موضع المؤشر.")
                        KhutbahHelpLine(
                            "زر «البسملة» — يُدرج النص الكامل «بسم الله الرحمن الرحيم» بين ﴿ ﴾ "
                                + "فيُعرض بخط KFGQPC Uthmanic HAFS العثماني المشكّل في المحرر وشاشة العرض معاً.",
                        )
                        // ٥ — أمثلة
                        KhutbahHelpSectionTitle("أمثلة")
                        KhutbahHelpLine(
                            "اكتب (البقرة:255) ثم اضغط «تحويل الاختصارات» — تُدرج آية الكرسي ﴿…﴾ بالخط العثماني المشكّل، والمرجع [البقرة: 255] يُضاف إلى الذيل.",
                        )
                        KhutbahHelpLine(
                            "اكتب (البخاري:1*3) — تُدرج الأحاديث الثلاثة الأولى كلٌّ بين « » مع المرجع في الذيل.",
                        )
                        KhutbahHelpLine(
                            "مثال كامل: «في رحاب القرآن (البقرة:255) وهذه صحيفة حديثٍ شريفٍ (البخاري:1)» ثم «تحويل الاختصارات».",
                        )
                        // ملاحظات ختامية — رماديةٌ خفيفة
                        Spacer(Modifier.height(6.dp))
                        KhutbahHelpLine(
                            "الأرقام تُقبل بالعربية (٢٥٥) والإنجليزية (255) وبالتشكيل أو بدونه.",
                            muted,
                        )
                        KhutbahHelpLine(
                            "القوسان يُلوَّنان أثناء الكتابة بلون الثيم، والمرجع الناتج […] يظهر رمادياً خفيفاً.",
                            muted,
                        )
                        KhutbahHelpLine(
                            "ما لا يطابق صيغةً معتمدةً يبقى كما هو بلا تغيير.",
                            muted,
                        )
                    }
                }
            }
        }
    }
}

/** عنوان قسمٍ داخل نافذة التعليمات — بلون الثيم */
@Composable
private fun KhutbahHelpSectionTitle(text: String) {
    Spacer(Modifier.height(10.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(4.dp))
}

/** سطر أيقونةٍ داخل نافذة التعليمات — أيقونةٌ صغيرةٌ واسمٌ وشرح */
@Composable
private fun KhutbahHelpIconLine(icon: ImageVector, name: String, desc: String) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = name + " — " + desc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** سطر شرحٍ داخل نافذة التعليمات — الافتراضي لونُ النص، والرماديُّ للملاحظات */
@Composable
private fun KhutbahHelpLine(text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = Modifier.padding(vertical = 3.dp),
    )
}

/**
 * **تحويل المحرر البصري** — تلوين القوسين أثناء الكتابة (ما بعد «(» حتى
 * «)» أو نهاية النص بلون الثيم) ومرجع الناتج […] رماديٌّ خفيف، **والآيات
 * المحوّلة ﴾…﴿ بخط KFGQPC Uthmanic Script HAFS بخصائص OpenType داخل
 * المحرر نفسه** (البند ٣ من أمر المالك 2026-12-28 — نفس نمط شاشة العرض
 * الكامل) — عرضٌ بصريٌّ خالصٌ لا يغيّر حرفاً واحداً، وحجمُ الآية يتبع
 * حجمَ متن المحرر المختار (المتن + ٣ نقاطٍ) كي يبقى أوضحَ منه في كل درجة
 * (توجيه المالك 2026-12-31 البند ٥).
 */
private fun khutbahEditorTransformation(accent: Color, muted: Color, fontSp: Float): VisualTransformation = VisualTransformation { an ->
    val b = AnnotatedString.Builder(an.text)
    for ((s, e, mark) in KhutbahShortcut.marks(an.text)) {
        when (mark) {
            KhutbahShortcut.Mark.BRACKET -> b.addStyle(
                SpanStyle(color = accent, fontWeight = FontWeight.Medium),
                s,
                e,
            )
            KhutbahShortcut.Mark.REF -> b.addStyle(
                SpanStyle(color = muted),
                s,
                e,
            )
        }
    }
    // شرائح الآيات المحوّلة — ﴿ U+FD3F يفتح و﴾ U+FD3E يختم، نفس ترتيب
    // KhutbahAyahStyler في شاشة العرض الكاملة فلا انزياحٍ بين المحرر والعرض
    val openChar = '\uFD3F'
    val closeChar = '\uFD3E'
    var open = an.text.indexOf(openChar)
    while (open >= 0) {
        val close = an.text.indexOf(closeChar, open + 1)
        val end = if (close >= 0) close + 1 else an.text.length
        b.addStyle(
            SpanStyle(
                fontFamily = NoorUthmani.FAMILY,
                fontFeatureSettings = NoorUthmani.FEATURES,
                fontSize = (fontSp + KHUTBAH_EDITOR_VERSE_EXTRA_SP).sp,
            ),
            open,
            end,
        )
        open = an.text.indexOf(openChar, end)
    }
    TransformedText(b.toAnnotatedString(), OffsetMapping.Identity)
}

/**
 * زر الشريط السفلي — أيقونةٌ متجهيةٌ مع اسمٍ قصيرٍ سطراً واحداً بلا كسر،
 * بحجمٍ وحشوةٍ وزوايا موحّدة لكل أزرار الشريط (أمر المالك 2026-12-28).
 */
@Composable
private fun KhutbahToolButton(
    icon: ImageVector?,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val alpha = if (enabled) 1f else 0.38f
    val bg = if (filled) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.10f)
    val fg = if (filled) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = alpha)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f * alpha)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** نص البسملة الكامل — بين ﴿ ﴾ فيُعرض بخط Uthmanic في المحرر والعرض */
private const val KHUTBAH_BASMALA = "\uFD3Fبسم الله الرحمن الرحيم\uFD3E"

/** وصف زرٍ في الشريط السفلي القابل للترتيب — معرّفٌ وأيقونةٌ وشرحٌ وحالتا امتلاءٍ وتفعيل */
private data class KhutbahToolbarAction(
    val id: String,
    val icon: ImageVector,
    val desc: String,
    val filled: Boolean = false,
    val enabled: Boolean = true,
)

/** خطوة الانتقال بين زرَّين متجاورين — عرض الزر الموحّد زائد الفاصل (٣٦+٥) */
private const val KHUTBAH_TOOL_PITCH_DP = 41f

/**
 * **صف أدوات المحرر القابل للترتيب** — توجيه المالك 2026-12-31 البند ٣:
 * «أضف إمكانية ترتيب أزرار الشريط السفلي بالضغط المطول ثم السحب
 * والإفلات، مع حفظ الترتيب تلقائياً».
 *
 * الضغط المطول يرفع الزر (هزةٌ لمسيةٌ وتمييزٌ بصريٌّ بالتكبير والخلفية
 * الأزهى) فتسحبه حيث تشاء والترتيب يتحدث حياً تحت إصبعك، والإفلات
 * يعيده حجمه. الرياضيات: الأزرار موحّدة العرض فخطوةُ الانتقال ثابتةٌ
 * (٤١dp)، والإزاحة المتراكمة مقسومةٌ على الخطوة تعطي عدد الانتقالات —
 * واتجاهُ RTL معكوسٌ بإشارةٍ واحدةٍ فالسلوكُ واحدٌ في الاتجاهين،
 * والتعويض اللحظي عند كل تبديلٍ يُبقي الزر تحت الإصبع فلا قفزةً ولا
 * وهجاً. الحفظ ليس هنا: كل تبديلٍ يُبلغ [onMove] فتحفظه حالةُ المحرر
 * تلقائياً في تفضيلات القسم.
 */
@Composable
private fun KhutbahToolbarRow(
    accent: Color,
    actions: List<KhutbahToolbarAction>,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onAction: (String) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    // إشارة الاتجاه: سحبٌ يميناً (+x بالبكسل) في LTR يزيد الفهرس وفي RTL ينقصه
    val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val pitchPx = with(density) { KHUTBAH_TOOL_PITCH_DP.dp.toPx() }

    var draggingId by remember { mutableStateOf<String?>(null) }
    // إزاحة الزر المرفوع عن موضعه الحالي بالبكسل — للرسم فقط (مُعوَّضة)
    var dragVisualX by remember { mutableFloatStateOf(0f) }
    // مجموع إزاحة الإصبع الخام بالبكسل — للقرار (بلا تعويض)
    var rawOffsetX by remember { mutableFloatStateOf(0f) }
    // الفهرس الحالي للزر المرفوع — يُحدَّث مع كل تبديلٍ لحظياً
    // فهرس البداية عند لحظة الرفع — مثبّتٌ طوال السحبة فتُقاس منه الانتقالات
    var startIndex by remember { mutableIntStateOf(-1) }
    var currentIndex by remember { mutableIntStateOf(-1) }
    val count = actions.size

    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        actions.forEachIndexed { index, action ->
            val dragging = draggingId == action.id
            // آخر قيم الفهرس والقائمة لحظة كل تركيبٍ — تُقرأ من داخل
            // إيماءةٍ طويلة الأجلٍ فلا توقّةَ قديمةٍ (نمط rememberUpdatedState)
            val latestIndex by rememberUpdatedState(index)
            // مفتاح المعرّف: كي ينتقل مع الزر مكانَه في الجدول الفُسيلي
            // فتبقى حالةُ التذكر والإيماءةُ الجارية حيّةً عبر كل تبديلٍ
            key(action.id) {
            Box(
                modifier = Modifier
                    .zIndex(if (dragging) 2f else 0f)
                    .graphicsLayer {
                        if (dragging) {
                            translationX = dragVisualX
                            scaleX = 1.12f
                            scaleY = 1.12f
                        }
                    }
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (action.filled) {
                            accent
                        } else {
                            MaterialTheme.colorScheme.outline
                                .copy(alpha = if (dragging) 0.22f else 0.10f)
                        },
                    )
                    .clickable(
                        enabled = action.enabled && draggingId == null,
                    ) { onAction(action.id) }
                    .pointerInput(action.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { _ ->
                                if (draggingId == null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggingId = action.id
                                    startIndex = latestIndex
                                    currentIndex = latestIndex
                                    rawOffsetX = 0f
                                    dragVisualX = 0f
                                    CrashLog.breadcrumb("خطبة: بدء ترتيب زر الشريط بالسحب")
                                }
                            },
                            onDrag = { change, dragAmount ->
                                if (draggingId == action.id) {
                                    rawOffsetX += dragAmount.x
                                    // عدد الانتقالات من فهرس البداية — مقصومٌ
                                    // داخل القائمة فلا فهرساً خارجاً أبداً
                                    val steps = (kotlin.math.round(rawOffsetX / pitchPx) * dirSign)
                                        .toInt()
                                        .coerceIn(-startIndex, count - 1 - startIndex)
                                    val target = startIndex + steps
                                    if (target != currentIndex) {
                                        onMove(currentIndex, target)
                                        currentIndex = target
                                    }
                                    // الرسم: الإزاحة الخام ناقص ما تحرّكه
                                    // التخطيطُ بالفعل من البداية — الزر تحت الإصبع
                                    dragVisualX = rawOffsetX - steps * pitchPx * dirSign
                                }
                            },
                            onDragEnd = {
                                if (draggingId == action.id) {
                                    draggingId = null
                                    dragVisualX = 0f
                                    rawOffsetX = 0f
                                    currentIndex = -1
                                    CrashLog.breadcrumb("خطبة: إفلات زر الشريط وحفظ الترتيب")
                                }
                            },
                            onDragCancel = {
                                if (draggingId == action.id) {
                                    // الإلغاء لا يرجع الترتيب — ما تطبَّق
                                    // حياً محفوظٌ تلقائياً كما هو
                                    draggingId = null
                                    dragVisualX = 0f
                                    rawOffsetX = 0f
                                    currentIndex = -1
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.desc,
                    tint = if (action.filled) {
                        MaterialTheme.colorScheme.onPrimary
                            .copy(alpha = if (action.enabled) 1f else 0.38f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                            .copy(alpha = 0.85f * if (action.enabled) 1f else 0.38f)
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
            }
        }
    }
}

/**
 * **لوحة حجم خط المحرر** — توجيه المالك 2026-12-31 البند ٥: «أضف زرًا
 * في السطر الذي يعلو سطر الرموز لتغيير حجم الخط، مع حفظ الحجم المختار
 * تلقائيًا» — أربع درجاتٍ واضحة، والدرجة الحالية ممتلئةٌ بلون الثيم،
 * واللمسة تطبّق فوراً وتحفظ تلقائياً فتبقى في المرات القادمة.
 */
@Composable
private fun KhutbahFontSizePanel(
    accent: Color,
    currentSp: Float,
    onPick: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "حجم خط المحرر",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.weight(1f),
        )
        SheetChip("إغلاق", filled = false, accent = accent, onClick = onDismiss)
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KhutbahToolbarPrefs.FONT_SIZES.forEachIndexed { i, sp ->
            val label = when (i) {
                0 -> "١٤ عادي"
                1 -> "١٦ متوسط"
                2 -> "١٨ كبير"
                else -> "٢٠ أكبر"
            }
            SheetChip(
                text = label,
                filled = kotlin.math.abs(currentSp - sp) < 0.5f,
                accent = accent,
                modifier = Modifier.weight(1f),
                onClick = { onPick(sp) },
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = "الاختيار يُحفظ تلقائياً ويبقى حجمَ خطِّ المحرر في المرات القادمة.",
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        style = MaterialTheme.typography.bodySmall,
    )
}

/** زر الرموز السريعة ﷺ ﷻ و ( ) : * — يشارك عرض السطر بالوزن (2026-12-31) */
@Composable
private fun KhutbahSymbolButton(
    symbol: String,
    modifier: Modifier = Modifier,
    /** الرمزان الدينيان ﷺ وﷻ — بلا عريضٍ وبحجمٍ أكبر قليلاً كي تظهرا واضحتين (البند ٢) */
    larger: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.10f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            style = MaterialTheme.typography.titleSmall,
            // البند ٢ (توجيه المالك 2026-12-31): «أزل الخط العريض وكبّر
            // حجمها قليلاً واجعلها واضحة» — الرمزان الدينيان عاديان
            // وبارزان بأربعة عشر نقطةً إضافيةً، وما عداها عريضٌ كما هو
            fontWeight = if (larger) FontWeight.Normal else FontWeight.Bold,
            fontSize = if (larger) KHUTBAH_HONORIFIC_SP.sp else TextUnit.Unspecified,
            maxLines = 1,
        )
    }
}

/** زر البسملة — يُدرج النص الكامل بخطٍّ عثمانيٍّ جميل (توجيه المالك 2026-12-31) */
@Composable
private fun KhutbahBasmalaButton(
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "البسملة",
            color = accent,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** تنظيف ملفات الكاميرا المعلَّقة القديمة — فشلُ استيرادٍ أو إلغاءٌ يتركها */
private fun cleanStaleCameraFiles(context: android.content.Context) {
    runCatching {
        val stale = System.currentTimeMillis() - 5 * 60_000L
        File(context.filesDir, "khutbah_images").listFiles()
            ?.filter { it.name.startsWith("cam_") && it.lastModified() < stale }
            ?.forEach { it.delete() }
    }
}

/**
 * **العارض المكبَّر للصور** — بلاغ المالك 2026-12-28 البند ٤: «إمكانية
 * التكبير (Pinch-to-zoom) عند الضغط على الصورة» — تراكبٌ كاملٌ فوق كل
 * شيء بإصبعين للتكبير والتصغير ورفعٍ بإصبعٍ واحد، وضغطةٌ مزدوجةٌ تعيد
 * الحجم أو تُقرب، وزرُ إغلاقٍ صغيرٌ في الترويسة.
 */
@Composable
fun KhutbahImageViewer(
    fileName: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    BackHandler(onBack = onDismiss)
    var bmp by remember(fileName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(fileName) {
        bmp = withContext(Dispatchers.IO) {
            val file = File(File(context.filesDir, "khutbah_images"), fileName)
            decodeKhutbahImage(file.absolutePath, KHUTBAH_VIEWER_TARGET_PX)
        }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black.copy(alpha = 0.94f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق العارض",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val image = bmp
                if (image != null) {
                    androidx.compose.foundation.Image(
                        bitmap = image,
                        contentDescription = "صورة الخطبة مكبَّرة",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 8f)
                                    if (newScale <= 1.01f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = newScale
                                        val maxX = size.width * newScale / 2f
                                        val maxY = size.height * newScale / 2f
                                        offset = Offset(
                                            (offset.x + pan.x).coerceIn(-maxX, maxX),
                                            (offset.y + pan.y).coerceIn(-maxY, maxY),
                                        )
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 3f
                                        }
                                    },
                                )
                            },
                    )
                } else {
                    Text(
                        text = "جارٍ فتح الصورة…",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Text(
                text = "اسحب بإصبعين للتكبير والتصغير — ضغطةٌ مزدوجةٌ تقرب أو تعيد الحجم",
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════════
// **الأيقونات المتجهية المحلية للشريط السفلي** — مرسومةٌ هنا بلا أي
// اعتمادية أيقوناتٍ جديدة (درس زر الزوم 2026-12-26)، بلا إيموجي
// وبلا نصوصٍ طويلة — رأس ١٫٩ وقلمٌ مدورٌ بنمط أيقونتا العدسة المعتمدتين.
// ════════════════════════════════════════════════════════════════════

/** بنية أيقونة الشريط المشتركة — ٢٤×٢٤ بقلمٍ مدورٍ منسّقٍ مع العدستين */
private fun khutbahToolIcon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        ) {
            block()
        }
    }.build()

/** عصا السحر بنجمة — زر «تحويل الاختصارات» (أيقونة تحويل/نجمة كما أمر المالك) */
private val KhutbahWandIcon: ImageVector = khutbahToolIcon("KhutbahWand") {
    // العصا — من أسفل اليسار نحو الطرف
    moveTo(3f, 21f)
    lineTo(13.5f, 10.5f)
    // النجمة — شعاعان متعامدان عند الطرف
    moveTo(17f, 2.5f)
    lineTo(17f, 8.5f)
    moveTo(14f, 5.5f)
    lineTo(20f, 5.5f)
    // وميضان صغيران حول النجمة
    moveTo(20.5f, 10.5f)
    lineTo(21.5f, 11.5f)
    moveTo(10.5f, 3.5f)
    lineTo(9.5f, 4.5f)
}

/** كتاب مفتوح — زر «مقدمة» (إدراج قالب المقدمة) */
private val KhutbahIntroIcon: ImageVector = khutbahToolIcon("KhutbahIntro") {
    moveTo(3f, 5f)
    lineTo(3f, 18.5f)
    moveTo(3f, 5f)
    quadTo(7.5f, 3.2f, 12f, 6f)
    moveTo(21f, 5f)
    lineTo(21f, 18.5f)
    moveTo(21f, 5f)
    quadTo(16.5f, 3.2f, 12f, 6f)
    moveTo(3f, 18.5f)
    quadTo(7.5f, 17f, 12f, 19.8f)
    moveTo(21f, 18.5f)
    quadTo(16.5f, 17f, 12f, 19.8f)
    moveTo(12f, 6f)
    lineTo(12f, 19.8f)
}

/** علامة مرجعية — زر «خاتمة» (إدراج قالب الخاتمة) */
private val KhutbahConclusionIcon: ImageVector = khutbahToolIcon("KhutbahConclusion") {
    moveTo(6f, 3.5f)
    lineTo(18f, 3.5f)
    lineTo(18f, 20.5f)
    lineTo(12f, 16.5f)
    lineTo(6f, 20.5f)
    close()
}

/** صورة بإطار وشمس وجبل — زر «صورة» و«اختيار من المعرض» */
private val KhutbahImageIcon: ImageVector = khutbahToolIcon("KhutbahImage") {
    moveTo(3f, 5f)
    lineTo(21f, 5f)
    lineTo(21f, 19f)
    lineTo(3f, 19f)
    close()
    // الشمس
    moveTo(8f, 9f)
    arcTo(1.5f, 1.5f, 0f, false, false, 9.5f, 9f)
    arcTo(1.5f, 1.5f, 0f, false, false, 8f, 9f)
    // الجبل
    moveTo(4.5f, 17f)
    lineTo(9f, 11.5f)
    lineTo(12.5f, 15f)
    lineTo(15f, 12.5f)
    lineTo(19.5f, 17.5f)
}

/** مستند — زر «التصوير بالكاميرا» يُرى كخيارٍ ثانٍ لصورة الخطبة */
private val KhutbahGalleryIcon: ImageVector = KhutbahImageIcon

/** كاميرا بجسمٍ وعدسة — خيار «التصوير بالكاميرا» */
private val KhutbahCameraIcon: ImageVector = khutbahToolIcon("KhutbahCamera") {
    moveTo(3f, 8.5f)
    lineTo(7f, 8.5f)
    lineTo(8.6f, 6f)
    lineTo(15.4f, 6f)
    lineTo(17f, 8.5f)
    lineTo(21f, 8.5f)
    lineTo(21f, 18.5f)
    lineTo(3f, 18.5f)
    close()
    // العدسة
    moveTo(15.2f, 13.5f)
    arcTo(3.2f, 3.2f, 0f, false, false, 8.8f, 13.5f)
    arcTo(3.2f, 3.2f, 0f, false, false, 15.2f, 13.5f)
}

/** قرص الحفظ — زر «حفظ» (الممتلئ بلون الثيم) */
private val KhutbahSaveIcon: ImageVector = khutbahToolIcon("KhutbahSave") {
    moveTo(4f, 4f)
    lineTo(15.5f, 4f)
    lineTo(20f, 8.5f)
    lineTo(20f, 20f)
    lineTo(4f, 20f)
    close()
    // الشريط العلوي — فتحة القرص
    moveTo(8f, 4f)
    lineTo(8f, 9f)
    lineTo(14.5f, 9f)
    // ملصق الحفظ السفلي
    moveTo(8f, 20f)
    lineTo(8f, 13.5f)
    lineTo(16f, 13.5f)
    lineTo(16f, 20f)
}

/** عينٌ بحدقة — زر «عرض» (شاشة العرض الكاملة) */
private val KhutbahEyeIcon: ImageVector = khutbahToolIcon("KhutbahEye") {
    moveTo(2.5f, 12f)
    quadTo(12f, 2.5f, 21.5f, 12f)
    quadTo(12f, 21.5f, 2.5f, 12f)
    close()
    // الحدقة
    moveTo(14.8f, 12f)
    arcTo(2.8f, 2.8f, 0f, false, false, 12f, 14.8f)
    arcTo(2.8f, 2.8f, 0f, false, false, 9.2f, 12f)
    arcTo(2.8f, 2.8f, 0f, false, false, 12f, 9.2f)
    arcTo(2.8f, 2.8f, 0f, false, false, 14.8f, 12f)
}

/** لمبةٌ — زر «التعليمات» (توجيه المالك 2026-12-31 البند ٤: أيقونة اللمبة بدل علامة الاستفهام) */
private val KhutbahHelpIcon: ImageVector = khutbahToolIcon("KhutbahHelp") {
    // رأس اللمبة — دائرة كاملة
    moveTo(12f, 4.4f)
    arcTo(5f, 5f, 0f, false, false, 17f, 9.4f)
    arcTo(5f, 5f, 0f, false, false, 12f, 14.4f)
    arcTo(5f, 5f, 0f, false, false, 7f, 9.4f)
    arcTo(5f, 5f, 0f, false, false, 12f, 4.4f)
    // قاعدة اللمبة — خطّان
    moveTo(9.8f, 17f)
    lineTo(14.2f, 17f)
    moveTo(10.6f, 19.4f)
    lineTo(13.4f, 19.4f)
}

/** حرفا A بحجمين — زر «حجم الخط» (توجيه المالك 2026-12-31 البند ٥) */
private val KhutbahFontSizeIcon: ImageVector = khutbahToolIcon("KhutbahFontSize") {
    // الـA الكبيرة — قمّتان وساقان وعارضة
    moveTo(8.6f, 4.2f)
    lineTo(3.6f, 19.6f)
    moveTo(8.6f, 4.2f)
    lineTo(13.6f, 19.6f)
    moveTo(5.2f, 13.8f)
    lineTo(12f, 13.8f)
    // الـA الصغيرة — يمينها أسفل
    moveTo(18.6f, 10.8f)
    lineTo(15.6f, 19.6f)
    moveTo(18.6f, 10.8f)
    lineTo(21.6f, 19.6f)
    moveTo(16.8f, 16.8f)
    lineTo(20.4f, 16.8f)
}

/** رقاقة زر صغيرة داخل لوحة الخطبة — بلون الثيم */
@Composable
internal fun SheetChip(
    text: String,
    filled: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (filled) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.10f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (filled) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.85f else 0.35f)
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}
