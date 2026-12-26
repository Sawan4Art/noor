package com.sawan4art.noor.ui.home

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.data.khutbah.KhutbahShortcutResolver
import com.sawan4art.noor.data.mushaf.MushafDb
import com.sawan4art.noor.domain.khutbah.KhutbahAyahStyler
import com.sawan4art.noor.domain.khutbah.KhutbahLibrary
import com.sawan4art.noor.domain.khutbah.KhutbahOutline
import com.sawan4art.noor.domain.khutbah.KhutbahSectionMark
import com.sawan4art.noor.domain.khutbah.KhutbahShortcut
import com.sawan4art.noor.domain.khutbah.KhutbahTemplate
import com.sawan4art.noor.domain.khutbah.KhutbahTemplates
import com.sawan4art.noor.domain.khutbah.KhutbahTemplatesPack
import com.sawan4art.noor.domain.mushaf.MushafSearch
import com.sawan4art.noor.ui.theme.NoorUthmani
import com.sawan4art.noor.util.CrashLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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
 * حافة مصغّرة الصور بالبكسل — مربع العرض ٧٢dp عند كثافة أعلى شائعة
 * (×٣) فلا معنى لفكٍّ أكبر منه — وهي عصا الإصلاح لبلاغ الجلتش:
 * الصور العملاقة لا تدخل الذاكرة أصلاً.
 */
private const val THUMBNAIL_TARGET_PX = 216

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
 * كتابة خطبة اليوم وعرضها، وإدارة قوالب المقدمة والخاتمة، وقوالب
 * هياكل الخطبة، وتصدير واستيراد القوالب — لا نافذة Dialog بعد اليوم.
 */
private enum class KhutbahView { MENU, DAY, READING, INTROS, CONCLUSIONS, OUTLINES, BACKUP }

/** سقف نص الخطبة المحفوظ — نصٌّ هائلٌ يخنق حقلَ الكتابة فيُقصّ عند الحفظ */
private const val MAX_KHUTBAH_CHARS = 60_000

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

/** مركز تعديل الخطبة — قائمة الشاشات أولًا ثم كل شاشةٍ بمطلوبها */
@Composable
fun KhutbahEditorContent(
    savedTitle: String,
    savedText: String,
    savedImages: List<String>,
    onSetKhutbah: (String, String) -> Unit,
    /** قوالب المقدمة — نظام القوالب (أمر المالك 2026-12-26) */
    introTemplates: List<KhutbahTemplate>,
    /** قوالب الخاتمة — بنفس مبدأ قوالب المقدمة */
    conclusionTemplates: List<KhutbahTemplate>,
    /** قوالب هياكل الخطبة — هياكل وليست خطباً جاهزة */
    outlineTemplates: List<KhutbahOutline>,
    /** حفظ قوالب المقدمة */
    onSetIntroTemplates: (List<KhutbahTemplate>) -> Unit,
    /** حفظ قوالب الخاتمة */
    onSetConclusionTemplates: (List<KhutbahTemplate>) -> Unit,
    /** حفظ قوالب هياكل الخطبة */
    onSetOutlineTemplates: (List<KhutbahOutline>) -> Unit,
    /** استيراد حزمة القوالب كاملة — يستبدل الثلاثة (تأكيدٌ قبلها) */
    onImportTemplates: (List<KhutbahTemplate>, List<KhutbahTemplate>, List<KhutbahOutline>) -> Unit,
    onImportImage: (android.net.Uri) -> Unit,
    onDeleteImage: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    // شاشة المركز الحالية — القائمة أولًا (alpha62) ففتحُ القسم خفيفٌ
    var view by remember { mutableStateOf(KhutbahView.MENU) }

    // نصوص التحرير — تبدأ بما هو محفوظ
    var title by remember { mutableStateOf(savedTitle) }
    var text by remember { mutableStateOf(savedText) }

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let {
            CrashLog.breadcrumb("خطبة: اختيار صورة")
            onImportImage(it)
        }
    }

    val accent = MaterialTheme.colorScheme.primary

    LaunchedEffect(Unit) {
        CrashLog.breadcrumb("خطبة: فتح مركز الخطبة")
    }

    // اللون الرمادي الخفيف لمرجع الناتج […] في الحقل وفي العرض معاً
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)

    // ميزة «تنسيق النص» — أمر المالك 2026-12-26: زرٌ واحدٌ يحوّل
    // اختصارات الآيات/الأحاديث دفعةً واحدة (لا تحويلٌ تلقائي أثناء
    // الكتابة) وأخطاؤه تنبيهٌ تحت الأدوات لا تحويلٌ ناقص
    val scope = rememberCoroutineScope()
    var formatNotice by remember { mutableStateOf<String?>(null) }

    // ===== نظام قوالب الخطبة — أمر المالك 2026-12-26 =====
    // لوحة اختيار القالب عند الإدراج (البند ١) وتأكيد استخدام الهيكل
    // (البند ٢) وحالة الاستيراد (البند ٣) — وكلٌّ مضمّنٌ بلا نوافذ
    var introChooser by remember { mutableStateOf(false) }
    var conclusionChooser by remember { mutableStateOf(false) }
    var pendingOutline by remember { mutableStateOf<KhutbahOutline?>(null) }
    var pendingImport by remember { mutableStateOf<KhutbahTemplatesPack?>(null) }
    var importNotice by remember { mutableStateOf<String?>(null) }

    // منتقيات ملف التصدير/الاستيراد (البند ٣) — مسجّلةٌ دائمًا أعلى
    // الشاشة كي لا تفقد نتيجتها على أي حالٍ من حالات دورة الحياة
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            CrashLog.breadcrumb("خطبة: تصدير ملف القوالب")
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val json = KhutbahTemplates.packToJson(
                        KhutbahTemplatesPack(intros = introTemplates, conclusions = conclusionTemplates, outlines = outlineTemplates),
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

    // استخدام قالب هيكل — يفتح محرر خطبةٍ جديدًا معبّأً بالهيكل (البند ٢)
    val applyOutline: (KhutbahOutline) -> Unit = { outline ->
        CrashLog.breadcrumb("خطبة: ملء المحرر من قالب الهيكل")
        title = outline.title
        text = KhutbahTemplates.outlineToSermonText(outline)
        pendingOutline = null
        introChooser = false
        conclusionChooser = false
        view = KhutbahView.DAY
    }

    Column(Modifier.fillMaxWidth()) {
        when (view) {
            // ===== القائمة — بطاقاتٌ هادئةٌ لا تحمل ثقيلاً (الشاشة
            // الثقيلة لا تُركَّب إلا بضغطةٍ عليها) =====
            KhutbahView.MENU -> {
                KhutbahMenuCard(
                    title = "كتابة خطبة اليوم",
                    subtitle = "عنوان الخطبة ونصها وصورها وحفظها",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح شاشة الكتابة")
                    view = KhutbahView.DAY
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
                    introChooser = false
                    conclusionChooser = false
                    view = KhutbahView.INTROS
                }
                Spacer(Modifier.height(8.dp))
                KhutbahMenuCard(
                    title = "إدارة قوالب الخاتمة",
                    subtitle = "قوالب ذيل الخطبة: إضافة وتعديل وحذف وترتيب وافتراضي",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح إدارة قوالب الخاتمة")
                    introChooser = false
                    conclusionChooser = false
                    view = KhutbahView.CONCLUSIONS
                }
                Spacer(Modifier.height(8.dp))
                KhutbahMenuCard(
                    title = "قوالب الخطبة — الهياكل",
                    subtitle = "هياكل بعناوينها ليست خطباً جاهزة — تفتح محرراً معبّأً",
                    accent = accent,
                ) {
                    CrashLog.breadcrumb("خطبة: فتح قوالب هياكل الخطبة")
                    pendingOutline = null
                    view = KhutbahView.OUTLINES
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

            // ===== كتابة خطبة اليوم =====
            KhutbahView.DAY -> {
                SheetChip(
                    text = "رجوع إلى القائمة",
                    accent = accent,
                    filled = false,
                    modifier = Modifier,
                    onClick = { view = KhutbahView.MENU },
                )
                Spacer(Modifier.height(10.dp))
                // **جذر جلتش الشاشات الثلاث** (alpha63 — بلاغ المالك: «عند
                // اختيار خطبه او كتابه خطبه او الضغط على زر عرض يحصل جلتش
                // و يتوقف التطبيق عن العمل»): كلٌّ من هذه الشاشات الثلاث كان
                // يركّب عموداً بخاصية verticalScroll **داخل** صفحة القسم
                // التي تتمرّر أصلاً — والقابل للتمرير الداخلي يُقاس بارتفاع
                // لا نهائيٍّ من محتوى التمرير الخارجي فينفجر لحظة التركيب
                // (نفس جذر alpha58). الصفحة تتمرّر عننا — فحُذفت الخاصية
                // المتداخلة من الشاشات الثلاث كلها.
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "عنوان الخطبة",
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
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            text = it
                            formatNotice = null
                        },
                        placeholder = {
                            Text(
                                text = "نص الخطبة…\n\nابدأ بالحمد والصلاة على النبي ﷺ ثم الموضوع ثم الخاتمة",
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
                        // تلوين الاختصارات أثناء الكتابة (أمر المالك):
                        // ما بعد «(» حتى إغلاق «)» أو نهاية النص بلون الثيم،
                        // ومرجع الناتج […] رماديٌّ خفيف — عرضٌ بصريٌّ خالصٌ
                        // عبر visualTransformation فلا يتغيّر حرفٌ واحد
                        visualTransformation = VisualTransformation { an ->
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
                            TransformedText(b.toAnnotatedString(), OffsetMapping.Identity)
                        },
                        textStyle = MaterialTheme.typography.bodySmall,
                        minLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // ===== زرا المقدمة والخاتمة — نظام القوالب (أمر المالك
                    // 2026-12-26): «عند الإدراج قائمة بكل القوالب لاختيار
                    // أحدها مع معاينة قبل الإدراج» — الضغطة تفتح لوحة
                    // الاختيار بدل الإدراج المباشر بالقالب الفردي القديم
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetChip(
                            text = "إدراج مقدمة جاهزة",
                            filled = false,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                CrashLog.breadcrumb("خطبة: فتح قائمة قوالب المقدمة")
                                introChooser = !introChooser
                                conclusionChooser = false
                            },
                        )
                        SheetChip(
                            text = "إدراج خاتمة جاهزة",
                            filled = false,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                CrashLog.breadcrumb("خطبة: فتح قائمة قوالب الخاتمة")
                                conclusionChooser = !conclusionChooser
                                introChooser = false
                            },
                        )
                    }
                    if (introChooser) {
                        Spacer(Modifier.height(8.dp))
                        KhutbahTemplateChooserPanel(
                            accent = accent,
                            title = "اختر مقدمة تُدرج في صدر الخطبة",
                            templates = introTemplates,
                            onPick = { tpl ->
                                text = KhutbahSectionMark.insertIntro(text, tpl.text)
                                introChooser = false
                            },
                            onDismiss = { introChooser = false },
                        )
                    }
                    if (conclusionChooser) {
                        Spacer(Modifier.height(8.dp))
                        KhutbahTemplateChooserPanel(
                            accent = accent,
                            title = "اختر خاتمة تُدرج في ذيل الخطبة",
                            templates = conclusionTemplates,
                            onPick = { tpl ->
                                text = KhutbahSectionMark.insertConclusion(text, tpl.text)
                                conclusionChooser = false
                            },
                            onDismiss = { conclusionChooser = false },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetChip(
                            text = "تنسيق النص",
                            filled = false,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                CrashLog.breadcrumb("خطبة: تنسيق النص")
                                formatNotice = null
                                val raw = text
                                scope.launch(Dispatchers.IO) {
                                    // التحصين: قاعدةٌ غائبةٌ أو عطلٌ يُنَبَّه
                                    // بلا انهيارٍ وبلا تغييرٍ في النص
                                    runCatching {
                                        val bookIndex = KhutbahShortcutResolver.bookIndex(context)
                                        // الأحاديث تُحمَّل مسبقاً — وصولُ Room
                                        // كلّه معلّقٌ فلا نداً متزامناً له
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
                                            text = result.replacedText
                                            formatNotice = result.errors
                                                .take(4)
                                                .joinToString("\n")
                                                .ifEmpty { null }
                                        }
                                    }.onFailure {
                                        CrashLog.note("خطبة: فشل تنسيق النص", it)
                                        withContext(Dispatchers.Main) {
                                            formatNotice = "تعذّر التحويل الآن — حاول مجدداً"
                                        }
                                    }
                                }
                            },
                        )
                    }
                    formatNotice?.let { notice ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = notice,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    KhutbahImagesRow(
                        images = savedImages,
                        editing = true,
                        onAdd = {
                            CrashLog.breadcrumb("خطبة: فتح منتقي الصور")
                            pickImage.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onDelete = onDeleteImage,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetChip(
                            text = "حفظ الخطبة",
                            filled = true,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                CrashLog.breadcrumb("خطبة: حفظ الخطبة")
                                // التحصين (alpha62): الحفظ محصّنٌ والنصّ
                                // محصورٌ كي لا يخنق نصٌّ هائلٌ فتحَ الشاشة
                                runCatching {
                                    onSetKhutbah(
                                        title.take(MAX_KHUTBAH_CHARS),
                                        text.take(MAX_KHUTBAH_CHARS),
                                    )
                                }.onFailure {
                                    CrashLog.note("خطبة: فشل حفظ الخطبة", it)
                                }
                            },
                        )
                        SheetChip(
                            text = "عرض",
                            filled = false,
                            accent = accent,
                            enabled = text.isNotBlank() || savedImages.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            onClick = { view = KhutbahView.READING },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }


            // ===== عرض خطبة اليوم — كما ستُقرأ من زر الرئيسية =====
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
                    if (title.isNotBlank()) {
                        Text(
                            text = title,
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
                            onAdd = {},
                            onDelete = {},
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
                            text = text.ifBlank { "لم تُكتب خطبة اليوم بعد — عد إلى الكتابة واكتبها" },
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

            // ===== قوالب الخطبة — الهياكل — البند ٢ من أمر المالك 2026-12-26 =====
            KhutbahView.OUTLINES -> {
                SheetChip(
                    text = "رجوع إلى القائمة",
                    accent = accent,
                    filled = false,
                    modifier = Modifier,
                    onClick = { view = KhutbahView.MENU; pendingOutline = null },
                )
                Spacer(Modifier.height(10.dp))
                KhutbahOutlinesView(
                    accent = accent,
                    outlines = outlineTemplates,
                    onSaveList = onSetOutlineTemplates,
                    onUse = { outline ->
                        // النص الفارغ يفتح المحرر المعبّأ فورًا، وغير الفارغ
                        // يطلب التأكيد أولًا فلا يُضيع ما كتبه الإمام
                        if (text.isBlank()) applyOutline(outline) else pendingOutline = outline
                    },
                    confirmOutline = pendingOutline,
                    onConfirmUse = { pendingOutline?.let { applyOutline(it) } },
                    onCancelUse = { pendingOutline = null },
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
                    outlines = outlineTemplates,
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
                            onImportTemplates(pack.intros, pack.conclusions, pack.outlines)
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
                                    onAdd = {},
                                    onDelete = {},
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

/** صفّ صور الخطبة — مصغّرات من ملفات التطبيق، وإضافة/حذف في التحرير */
@Composable
internal fun KhutbahImagesRow(
    images: List<String>,
    editing: Boolean,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    Column {
        Text(
            text = if (editing) "صور الخطبة" else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                // الجذر المُصلَح (alpha58 — بلاغ المالك: «زر قسم اعداد خطبه
                // الجمعه لا يفتح يحصل جلتش و التطبيق يخرج بمجرد الضغط»):
                // كان verticalScroll فصفُّ الصور تُقاس بارتفاعٍ لا نهائيٍّ
                // داخل عمود القسم القابل للتمرير عمودياً — فIllegalStateException
                // تنفجر لحظة فتح القسم. الصفُّ أفقيٌّ بطبعه فالتمرير أفقي:
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            images.take(6).forEach { fileName ->
                var bmp by remember(fileName) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(fileName) {
                    bmp = withContext(Dispatchers.IO) {
                        runCatching {
                            // الجذر المُصلَح (alpha59 — بلاغ المالك: «زر
                            // قسم اعداد خطبه الجمعه مازال يحدث جلتش و
                            // يخرج التطبيق»): الفك الكامل لصور كاميرا
                            // ١٢–٤٨ ميغابكسل لأجل مربع ٧٢dp كان ينفجر
                            // في الذاكرة — فالآن فكٌّ مصغَّر مسبقاً
                            // (خطوة قوى ٢ من حساب KhutbahLibrary النقي)
                            // فالمربع يستهلك كيلوبايتات لا مئات
                            // الميغابايتات.
                            // وتحصين alpha61: RGB_565 يقصّ ذاكرة
                            // المصغّر للنصف، وAny فشلٍ (تالف/نفاد ذاكرة)
                            // يرجع null فيظهر المربع الفارغ ولا يُهدم
                            // التركيب أبداً.
                            val file = File(File(context.filesDir, "khutbah_images"), fileName)
                            val bounds = BitmapFactory.Options().apply {
                                inJustDecodeBounds = true
                            }
                            BitmapFactory.decodeFile(file.absolutePath, bounds)
                            val sample = KhutbahLibrary.thumbnailSampleSize(
                                bounds.outWidth, bounds.outHeight,
                                THUMBNAIL_TARGET_PX,
                            )
                            BitmapFactory.decodeFile(
                                file.absolutePath,
                                BitmapFactory.Options().apply {
                                    inSampleSize = sample
                                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                                },
                            )
                        }.getOrNull()?.asImageBitmap()
                    }
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp),
                        ),
                ) {
                    val image = bmp
                    if (image != null) {
                        androidx.compose.foundation.Image(
                            bitmap = image,
                            contentDescription = "صورة الخطبة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)),
                        )
                    }
                    if (editing) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(3.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .clickable { onDelete(fileName) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "حذف الصورة",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
            if (editing) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                        .clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "إضافة صورة",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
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
