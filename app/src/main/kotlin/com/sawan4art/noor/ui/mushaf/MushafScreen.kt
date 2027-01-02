package com.sawan4art.noor.ui.mushaf

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.BitmapFactory
import android.util.Log
import android.widget.Toast
import com.sawan4art.noor.cast.NoorCast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sawan4art.noor.data.mushaf.AyahAudioCache
import com.sawan4art.noor.data.mushaf.AyahTimings
import com.sawan4art.noor.data.mushaf.MushafDb
import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import com.sawan4art.noor.domain.mushaf.HifzAyah
import com.sawan4art.noor.domain.mushaf.HifzQuiz
import com.sawan4art.noor.domain.mushaf.HifzQuizQuestion
import com.sawan4art.noor.domain.mushaf.HifzQuizType
import com.sawan4art.noor.domain.mushaf.MushafAyah
import com.sawan4art.noor.domain.mushaf.MushafGeometry
import com.sawan4art.noor.domain.mushaf.MushafHizb
import com.sawan4art.noor.domain.mushaf.MushafJuz
import com.sawan4art.noor.domain.mushaf.MushafPages
import com.sawan4art.noor.domain.mushaf.MushafPlaylist
import com.sawan4art.noor.domain.mushaf.MushafSearch
import com.sawan4art.noor.domain.mushaf.MushafSegment
import com.sawan4art.noor.domain.mushaf.MushafSelection
import com.sawan4art.noor.domain.mushaf.MushafSelectionOps
import com.sawan4art.noor.domain.mushaf.MushafSurahs
import com.sawan4art.noor.domain.mushaf.MushafTransform
import com.sawan4art.noor.domain.mushaf.MushafZoomMath
import com.sawan4art.noor.domain.mushaf.QuranReciters
import com.sawan4art.noor.ui.icons.NoorIcons
import com.sawan4art.noor.ui.theme.NoorUthmani
import com.sawan4art.noor.ui.nav.GooeyMath
import com.sawan4art.noor.ui.nav.addLiquidBlob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * المصحف — صفحات طبعة التجويد الملون المتسعة بكامل الشاشة وتفاعل آيات
 * سائل حي، وكله مرفق داخل التطبيق (alpha53).
 *
 * توجيه المالك ٢٠٢٦-١١-٠٦ بعد alpha52 — ثماني وصايا:
 *
 * 1) «هو في خطأ في شكل الايقونات في المصحف حيث ان النقطه التي في المنتصف
 *    تلتصق مع نقطه اخرى» — جسور السائل من قلب المنغّلة لقطراتها كانت
 *    تلصق الإغلاق بجاره، فأُسقطت الجسور وبُعِّدت الحلقة (٥٦←٦٤dp) وبقيت
 *    القطرة تموج سطحها بلا تلاصق أبداً.
 * 2) «زر تشغيل الصوت لما اضغط عليه للمره الثانيه يتم ايقاف الصوت» —
 *    تلاوة تعمل وضغطة ثانية على الزر تقف فوراً.
 * 3) «في القائمه المنبثقه الخاصه بتشغيل الصوت يظهر خيار اخير يفيد
 *    باغلاق القائمه انا عايز اشيل الخيار ده و احد فقط علامه اكس فوق
 *    يمين القائمه» — القائمة ثلاثة خيارات صافية وإكس صغير أعلى يمينها.
 * 4) «اول ما اضغط على ايقونه المصحف يظهر لي اختيار السوره قائمه مرتبه
 *    بترتيب السور المعتمد» + «فيها اختيار عرض اجزاء القران» — لوحة
 *    اختيار تنبثق عند الدخول: متابعة القراءة، العلامة المرجعية، تبويب
 *    السور ال١١٤ وتبويب الأجزاء ال٣٠، وبحث بكلمة واحدة بلا تشكيل.
 * 5) «صفحات المصحف تظهر علامه تحميل انا مش عايز كده انا عايز التفاسير
 *    و المصحف يكونوا داخل التطبيق بشكل دائم» — الصفحات ال٦٠٤ كلها مرفق
 *    داخل التطبيق (WebP) تُقرأ من ذاكرة الجهاز في لمح البصر، فلا علامة
 *    تحميل تظهر أبداً والتفسير المرفق بقاعدة المصحف كذلك.
 * 6) «استايل الايقونات السائله تمام لاكن اللون غير متناسق مع الثيم فهي
 *    تظهر دائما بلون برتقالي» — المنغّلة صارت بوصفة عائلة السوائل نفسها
 *    (primaryContainer ← secondaryContainer وأيقونتها onPrimaryContainer)
 *    عين شريط التنقل فتتبع الثيم المختار أينما تغيّر.
 * 7) «عايز ايقونه جديده تظهر مع الايقونات السائله المنبثقه في المصحف
 *    تكون خاصه بنظام حفظ القران و عايز نظام حفظ ميسر» — قطرتُ الحفظ
 *    تفتح لوحة الحفظ الميسر: نص الآيات يختبئ وتكشفه ضغطة، تلاوة تكرار
 *    ثلاث مرات للآية تدور على المُدى، وتعليم آية أو المُدى كله محفوظاً
 *    فيُحفظ تعليمه داخل التطبيق.
 * 8) «نظام بحث بالكلمه في ايات المصحف و يكون نظام بحث بدون تشكيل يكفي
 *    فقط كتابه كلمه واحده» — حقل البحث في لوحة الاختيار يطبع تطبيع
 *    التشكيل على الكلمة والنص معاً فيرجع كل الآيات الحاملة لها ولموضعها
 *    سورةً ورقماً وصفحةً تقفز إليها الضغطة.
 *
 * توجيه المالك ٢٠٢٦-١١-٠٦ بعد alpha53 — ست وصايا جديدة:
 *
 * 9) «عايز تحديد الايات لا يقتصر على ايه واحده فقط عايز يبقى في
 *    امكانيه تحديد عده ايات مع بعضها» — الضغط المطوّل ثم السحب على
 *    الأسطر يمدّ المُدى حيّاً آيةً وراء آية بإيماءة واحدة، والنقر على
 *    آيةٍ أخرى يمدّه، والمنغّلة تظهر على نهاية الإيماءة.
 * 10) «شكل التحديد بدل ما هو بنفسجي خليه بالوان تتماشى مع الوان
 *     الثيم و يكون شفاف لدرجه تسمح برؤيه النص المحدد» — الإبراز
 *     من لون الثيم الأساسي بشفافية تُبقي النص مقروءاً.
 * 11) «اضف امكانيه عمل زوم في صفحات المصحف» — القرص بإصبعين يكبّر
 *     حتى ٤٫٥×حول مركز القرص، والنقرة المزدوجة تقلب بين ١× و٢٫٥×،
 *     والإصبع الواحد عند التكبير يحرّك الصفحة (التنقل موقوف) ويعود
 *     عند العودة إلى ١×.
 * 12) «قائمه اختيار السوره والجزء اخر جزء منها تحت شريط التنقل…
 *     خلي حدود القائمه مع اخر حدود شريط التنقل» — كل اللوحات
 *     الصاعدة رُفعت حدّها السفلي ليقف على آخر شريط التنقل فلا
 *     يبقى سطرٌ مخفي تحتَه.
 * 13) «اضف عشرين مقرء يتم تحميل اصواتهم من قبل المستخدم نفسه…» —
 *     التلاوة صارت بصوت الشيخ المختار من قسم «أصوات الشيخ» في
 *     الإعدادات: الملف المحلي المنزَّل يُشغَّل أولاً والغائب يُبثّ
 *     من الشبكة بالمعرّف نفسه.
 */

/** المساحة المحجوزة أسفل الشاشة قبل شريط التنقل السائل (١٨+٧٦dp — alpha45) */
private val NAV_BAR_CLEAR = 94.dp

/**
 * **زوال آخر عنصرٍ فوق شريط التنقل السائل** (توجيه المالك 2027-01-01
 * البند ٣: «الفراغ السفلي = ارتفاع شريط التنقل السفلي + 3px») —
 * ارتفاع الحجز نفسه ([NAV_BAR_CLEAR] = ٩٤dp) زائد ٣px، ويُطبَّق
 * حشوةً سفليةً للقوائم (contentPadding bottom) لا Spacer ثابتٍ
 * بعدُ — والثابت الذي كان يحمل ٦٤dp إضافيةً أُلغي بفراغه.
 */
private val LIST_BOTTOM_CLEAR = NAV_BAR_CLEAR + 3.dp

/**
 * خلفية بطاقات المصحف — من الثيم نفسه (توجيه المالك alpha60: «خلي شكل
 * قائمه اختيار السوره في المصحف بنفس شكل و تصميم متماشي مع التطبيق
 * و بنفس الالوان الثيم») فاللوحات تتبع الثيم الفاتح والمظلم وألوانه
 * المختارة أينما تغيّرت.
 */

/**
 * شفافية إبراز التحديد — توجيه المالك: «بدل ما هو بنفسجي خليه بالوان
 * تتماشى مع الوان الثيم و يكون شفاف لدرجه تسمح برؤيه النص المحدد» —
 * اللون الآن من لون الثيم الأساسي نفسه، والشفافية تُبقي النص مقروءًا
 * تحته، فالإبراز تابعةٌ للثيم المختار أينما تغيّر.
 */
// **v2.5.0 — شفافية أفتح** بأمر المالك: 0.32 ← 0.20 فالنص تحت
// التظليل يبقى واضحاً على كل الثيمات
private const val SELECTION_ALPHA = 0.20f

/**
 * حالة تكبير صفحات المصحف — معامل وإزاحة محصورة بحدود [MushafZoomMath]،
 * واحدة لكل المصحف (صفحةٌ ظاهرةٌ واحدة) وتُصفَّر عند قلب الصفحة.
 */
internal class MushafZoomState {
    var scale by androidx.compose.runtime.mutableFloatStateOf(1f)
    var offX by androidx.compose.runtime.mutableFloatStateOf(0f)
    var offY by androidx.compose.runtime.mutableFloatStateOf(0f)

    /** هل الصفحة مكبَّرة الآن؟ (وإذن التنقل موقوف والسحب يحرّك الصفحة) */
    val zoomed: Boolean get() = MushafZoomMath.isZoomed(scale)

    fun set(s: Float, x: Float, y: Float) {
        scale = s
        offX = x
        offY = y
    }

    fun reset() {
        scale = 1f
        offX = 0f
        offY = 0f
    }
}

/** هندسة المنغّلة السائلة — حلقة سداسية حول قلب الإغلاق (alpha53) */
private val RING_RADIUS = 70.dp
private val ITEM_SIZE = 46.dp
private val CLUSTER_SIZE = 208.dp

/** **تكرار تلاوة الحفظ الميسر — الحد الأقصى والافتراضي** (البند ١-ج
 *  vc50154: عددُ مرات تشغيل كل آيةٍ يختاره المستخدم من ١ إلى ٣) */
private const val HIFZ_REPEATS = 3

/** **vc50151 — البند ٧** — عدد أسئلة جلسة مراجعة المحفوظ الواحدة */
private const val HIFZ_QUIZ_COUNT = 10

/**
 * **vc50154 — البند ١-هـ** — قراءة رقمٍ مكتوبٍ بأرقامٍ هنديةٍ (٠..٩)
 * أو لاتينية (0..9) من خانات تحديد النطاق — الغريب يعود بلا قيمةٍ.
 */
private fun parseArabicNumber(text: String): Int? {
    val normalized = text.map { ch ->
        if (ch in '٠'..'٩') ('0' + (ch - '٠')) else ch
    }.joinToString("").trim()
    return normalized.toIntOrNull()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MushafScreen(
    /** طبعة التفسير الافتراضية من قسم «التفاسير» (v1.81) */
    tafsirEdition: String,
    /** تغيير طبعة التفسير من لوحة التفسير نفسها — تُحفظ في الإعدادات */
    onSetTafsirEdition: (String) -> Unit,
    /** آخر صفحة محفوظة (١..٦٠٤) — نقطة بداية المصحف */
    initialPage: Int,
    /** سورة العلامة المرجعية — صفر يعني لا علامة */
    bookmarkSura: Int,
    /** آية العلامة المرجعية */
    bookmarkAyah: Int,
    /** صفحة العلامة المرجعية — قفزة الضغطة عليها */
    bookmarkPage: Int,
    /** معرّف الشيخ المختار من قسم «أصوات الشيخ» (alpha54) */
    reciterId: String,
    /** آيات الحفظ المعلَّمة — سلاسل «سورة:آية» */
    hifzMemorized: Set<String>,
    /** حفظ آخر صفحة وصل إليها القارئ */
    onSavePage: (Int) -> Unit,
    /** حفظ علامة مرجعية أو مسحها — سورة صفر للمسح */
    onSetBookmark: (Int, Int, Int) -> Unit,
    /** تعليم آيات محفوظة أو مسح التعليم — الحفظ الميسر */
    onSetHifz: (Int, List<Int>, Boolean) -> Unit,
    /** عودة للرئيسية عبر إيماءة الرجوع النظامية */
    onBack: () -> Unit,
    /**
     * تبليغ الغمر — v1.83 (بلاغ المالك: «شريط التنقل يختفي في صفحه
     * المصحف فقط») — صحيحٌ في صفحة القراءة وكاذبٌ في قائمة السور
     * فيختفي شريط التنقل في القراءة وحدها ويعود مع قائمة السور
     * (الإيماءة الرجوع تفتح القائمة فيعود الشريط معها).
     */
    onImmersive: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current

    // كامل الشاشة: شريط الحالة مستخفى أثناء القراءة — السحب يُظهره عابراً
    // ويعود عند مغادرة المصحف، وتشغيل التلاوة يقف مع الخروج
    DisposableEffect(Unit) {
        val controller = context.findActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, window.decorView).apply {
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.statusBars())
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.statusBars())
            MushafPlayer.stop()
        }
    }

    val pagerState = rememberPagerState(
        initialPage = MushafPages.clampPage(initialPage) - 1,
        pageCount = { MushafPages.PAGE_COUNT },
    )
    val scope = rememberCoroutineScope()

    // زوم الصفحات — حالة واحدة لكل المصحف وتُصفَّر عند قلب الصفحة (alpha54)
    val zoom = remember { MushafZoomState() }

    // لون إبراز التحديد من الثيم — يتتبع اللون المختار أينما تغيّر
    val selectionColor = MaterialTheme.colorScheme.primary.copy(alpha = SELECTION_ALPHA)

    // لوحة اختيار السورة تنبثق عند الدخول — توجيه المالك الحرفي: «اول ما
    // اضغط على ايقونه المصحف يظهر لي اختيار السوره»
    var chooserOpen by remember { mutableStateOf(true) }
    // تبليغ شريط التنقل — القراءة بلا شريطٍ والقائمة به (v1.83)
    LaunchedEffect(chooserOpen) { onImmersive(!chooserOpen) }

    // التحديد والمنغّلة وقائمتا التلاوة والحفظ ولوحة التفسير — فوق الصفحات.
    // **التحديد لا يُحذف أبداً** (بلاغ المالك 2026-11-11: «عند التحديد على
    // ايه في المصحف لا يتم حذف التحديد ابدا») — فحالته محفوظةٌ عبر التنقل
    // بين التبويبات والصفحات كي لا يفقد المستخدم تحديده إلا بإزالته بنفسه
    var selection by rememberSaveable(
        stateSaver = listSaver<MushafSelection?, Any>(
            save = { sel ->
                if (sel == null) {
                    emptyList()
                } else {
                    mutableListOf<Any>().apply { add(sel.sura); addAll(sel.ayahs) }
                }
            },
            restore = { list ->
                if (list.size < 2) {
                    null
                } else {
                    MushafSelection(
                        (list[0] as Int),
                        list.drop(1).map { it as Int },
                    )
                }
            },
        ),
    ) { mutableStateOf<MushafSelection?>(null) }
    var menuAt by remember { mutableStateOf<Offset?>(null) }
    var playMenuOpen by remember { mutableStateOf(false) }
    var tafsirOpen by remember { mutableStateOf(false) }
    var hifzOpen by remember { mutableStateOf(false) }
    // **البند ٢** (توجيه المالك 2027-01-02): الحفظ الميسر صفحتان كاملتان
    // — صفحة طرق الحفظ (hifzOpen) ثم صفحة الاختبار (hifzQuizType) — والرجوع
    // خطوةً واحدة: الاختبار ← الطرق ← المصحف
    var hifzQuizType by remember { mutableStateOf<HifzQuizType?>(null) }
    var hifzQuizQuestions by remember { mutableStateOf<List<HifzQuizQuestion>>(emptyList()) }
    var hifzQuizBuilding by remember { mutableStateOf(false) }
    var hifzQuizIndex by remember { mutableIntStateOf(0) }
    var hifzQuizPicked by remember { mutableIntStateOf(-1) }
    var hifzQuizCorrect by remember { mutableIntStateOf(0) }
    // **vc50154 — البند ١-هـ — تحديد نطاق الحفظ**: «من آية رقم … إلى آية
    // رقم …» بدل زر «مسح التعليم» — النطاق يحدد آيات العرض والتلاوة
    // ومصدر الأسئلة كلها، وهو زوجٌ (البداية، النهاية) داخل سورة التحديد
    var hifzRange by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var surahCount by remember { mutableStateOf(0) }

    // **البند ٥ — استعادة موضع التمرير** (توجيه المالك 2027-01-02):
    // حالاتُ قوائم منتقي السور الأربع مرفوعةٌ إلى مستوى شاشة المصحف
    // كي تعود قائمة السور/الأجزاء/الأحزاب/نتائج البحث إلى نفس الموضع
    // الأخير عند إعادة فتح المنتقي بعد التنقل أو الرجوع
    val chooserSurahState = rememberLazyListState()
    val chooserJuzState = rememberLazyListState()
    val chooserHizbState = rememberLazyListState()
    val chooserSearchState = rememberLazyListState()

    // **النظام الذكي (بلاغ المالك ٢٠٢٦-١١-١٢)**: التلاوة بلا حوارَ
    // تنزيلٍ ولا انتظارِ سورةٍ كاملة — الآية المطلوبة تُنزَّل وحدها
    // وتُشغَّل فور جاهزيتها، والبقية تجلب للذاكرة خلفيةً أثناء
    // التلاوة، وما حاضرٌ يعمل لحظياً بلا إنترنت
    val playing by MushafPlayer.playing.collectAsState()
    val playState by MushafPlayer.state.collectAsState()

    // عطل التجهيز يُعلن هادئاً — والتشغيل التالي يمسحه
    LaunchedEffect(playState.error) {
        if (playState.error.isNotBlank()) {
            Toast.makeText(context, playState.error, Toast.LENGTH_LONG).show()
        }
    }

    // الإيماءة الرجوع: تُغلق اللوحات أولاً ثم تلغي التحديد ثم تفتح قائمة
    // السور ثم تعود للرئيسية — الرجوع خطوةً خطوة (توجيه المالك alpha56:
    // «عايز لما ارجع خطوه للوراء يتم عرض قائمه اختيار السوره مره اخرى»)
    // **البند ٢**: صفحة الاختبار تعود لصفحة طرق الحفظ أولىً — لا تُغلق
    // الحفظ كله بضغطة واحدة
    BackHandler(enabled = true) {
        when {
            tafsirOpen -> tafsirOpen = false
            hifzQuizType != null -> hifzQuizType = null
            hifzOpen -> hifzOpen = false
            selection != null || menuAt != null || playMenuOpen -> {
                selection = null
                menuAt = null
                playMenuOpen = false
            }
            chooserOpen -> {
                chooserOpen = false
                onBack()
            }
            else -> chooserOpen = true
        }
    }

    // **البند ٢ — بناء أسئلة الاختبار خلفيةً** عند اختيار طريقة الحفظ —
    // الأسئلة من آياته المحفوظة **داخل نطاق الحفظ المحدد** (البند ١-هـ
    // vc50154: «من آية رقم … إلى آية رقم …») وخياراتها من نصوص المصحف
    // نفسها (المنطق النقي في HifzQuiz — الصفحات الكاملة في العرض فقط)
    LaunchedEffect(hifzQuizType, hifzRange) {
        val type = hifzQuizType ?: return@LaunchedEffect
        hifzQuizBuilding = true
        hifzQuizQuestions = emptyList()
        hifzQuizIndex = 0
        hifzQuizPicked = -1
        hifzQuizCorrect = 0
        val built = withContext(Dispatchers.IO) {
            // النطاق المحدد يحصر مصدر الأسئلة — بلا نطاقٍ فكل المحفوظ كما كان
            val scoped = hifzRange?.let { (lo, hi) ->
                hifzMemorized.filter { key ->
                    val parts = key.split(":")
                    (parts.getOrNull(0)?.toIntOrNull() == selection?.sura) &&
                        (parts.getOrNull(1)?.toIntOrNull() in lo..hi)
                }
            } ?: hifzMemorized
            val memorized = scoped.mapNotNull { key ->
                val parts = key.split(":")
                val sura = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                val ayah = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                val text = MushafDb.ayahText(context, sura, ayah) ?: return@mapNotNull null
                HifzAyah(sura, ayah, text)
            }
            val nextTexts = memorized.associate {
                it.key to (MushafDb.ayahText(context, it.sura, it.ayah + 1) ?: "")
            }
            val pool = MushafDb.randomAyahTexts(context, 60)
                .map { (sura, ayah, text) -> HifzAyah(sura, ayah, text) }
            val names = (1..114).associateWith { MushafSurahs.name(it) }
                .filterValues { it.isNotBlank() }
            HifzQuiz.buildQuestions(
                memorized = memorized,
                distractorPool = pool,
                nextTexts = nextTexts,
                surahNames = names,
                type = type,
                count = HIFZ_QUIZ_COUNT,
            )
        }
        hifzQuizQuestions = built
        hifzQuizBuilding = false
    }

    // حفظ آخر صفحة عند وصول القارئ إليها — المصحف يظل مكمنه الذي تركه
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                onSavePage(page + 1)
                zoom.reset() // قلب الصفحة يعيد الزوم للعرض الطبيعي
                menuAt = null // قلب الصفحة يُخفي المنغّلة والتحديد يبقى للمُدى
                playMenuOpen = false
            }
    }

    // **v2.1.8 — قائمة نطاق التلفاز**
    var tvOptionsOpen by remember { mutableStateOf(false) }
    val tvScope = rememberCoroutineScope()

    // عدّ آيات السورة المحددة — لعناوين خيارات التلاوة الثلاثة
    LaunchedEffect(selection?.sura) {
        val sura = selection?.sura ?: return@LaunchedEffect
        surahCount = withContext(Dispatchers.IO) { MushafDb.surahAyahCount(context, sura) }
    }

    val density = LocalDensity.current
    val clusterHalfPx = with(density) { CLUSTER_SIZE.toPx() / 2f }

    // الآية الصاخبة الآن — تُبرَز على أسطر المصحف مزامنةً حيّة
    val playingTrack = playState.track?.takeIf { playState.playing }

    // **v2.1.4 — «عرض التلفاز»** (بلاغ المالك: «إضافة ميزة جديدة لعرض
    // الآيات مع تشغيل الصوت بأسلوب قنوات القرآن التلفزيونية، مع توفير
    // 5 ثيمات») — الآية الجارية تُجلب منقّاةً وتتحدث حيّاً مع التلاوة
    var tvOpen by remember { mutableStateOf(false) }
    var tvAyah by remember { mutableStateOf<TvAyah?>(null) }

    // **v2.4.0 — حالة البث إلى كرومكاست** (حزمة البث): شريط علوي
    // للاتصال والتحكم وقائمة الأجهزة، والرسائل العربية من [NoorCast]
    val casting by NoorCast.casting.collectAsState()
    val castConnecting by NoorCast.connecting.collectAsState()
    val castDevices by NoorCast.devices.collectAsState()
    val castDeviceName by NoorCast.deviceName.collectAsState()
    var castChooserOpen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { NoorCast.init(context) }
    LaunchedEffect(casting) { if (casting) castChooserOpen = false }
    val castMessage = NoorCast.message.collectAsState()
    LaunchedEffect(castMessage.value) {
        val text = NoorCast.consumeMessage() ?: return@LaunchedEffect
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    // **v2.4.0 — إبقاء الشاشة مضاءة في صفحات المصحف** (حزمة الشاشة):
    // مفتاحٌ افتراضيُّ التفعيل + منطقٌ موحّد: الإبقاء ما دامت القراءة
    // مفتوحةً والمستخدم راغبًا أو التلاوة عاملة — وعند توقف الصوت أو
    // مغادرة الشاشة تُزال الإبقاء فورًا (بلا WakeLock نهائيًا)
    var mushafKeepOn by rememberSaveable { mutableStateOf(true) }
    // **v2.5.0 — صفحة «إبقاء الشاشة مضاءة»** تُفتح من زرّ المنغّلة
    // (مجموعة أزرار تحديد الآية) وليس من رقاقةٍ عائمةٍ — وتلميح
    // إلغاء التحديد يظهر مرةً واحدةً في الجلسة
    var keepAwakeOpen by rememberSaveable { mutableStateOf(false) }
    var cancelHintShown by rememberSaveable { mutableStateOf(false) }
    val keepOnView = LocalView.current
    DisposableEffect(mushafKeepOn, playing) {
        keepOnView.keepScreenOn = mushafKeepOn || playing
        onDispose { keepOnView.keepScreenOn = false }
    }
    fun toggleMushafKeepOn() {
        mushafKeepOn = !mushafKeepOn
        Toast.makeText(
            context,
            if (mushafKeepOn) "إبقاء الشاشة مضاءة: مفعّل — يتوقف تلقائيًا عند توقف التلاوة"
            else "إبقاء الشاشة مضاءة: متوقف — الشاشة تنطفئ بالخمول العادي",
            Toast.LENGTH_SHORT,
        ).show()
    }
    LaunchedEffect(playingTrack) {
        val t = playingTrack ?: return@LaunchedEffect
        val txt = withContext(Dispatchers.IO) {
            MushafDb.ayahText(context, t.sura, t.ayah)
        }
        if (txt != null) {
            tvAyah = TvAyah(
                t.sura, t.ayah, MushafSurahs.name(t.sura),
                txt,
            )
            // قناة الآية الحية — شاشة التلفاز (النشاط المستقل) تلتقطها
            TvLiveAyah.ayah = tvAyah
        }
    }

    fun clampMenu(pos: Offset): Offset {
        val w = rootSize.width.toFloat()
        val h = rootSize.height.toFloat()
        return Offset(
            pos.x.coerceIn(clusterHalfPx, (w - clusterHalfPx).coerceAtLeast(clusterHalfPx + 1f)),
            pos.y.coerceIn(clusterHalfPx, (h - clusterHalfPx).coerceAtLeast(clusterHalfPx + 1f)),
        )
    }

    /** قفزة صفحة من اللوحات — تُغلق اللوحة فيصير المصحف مكمن القفزة */
    fun jumpTo(page: Int) {
        scope.launch {
            pagerState.scrollToPage(MushafPages.clampPage(page) - 1)
            chooserOpen = false
        }
    }

    /** تشغيل مُدى آيات متتابع بصوت الشيخ المختار — **النظام الذكي**
     *  (بلاغ المالك ٢٠٢٦-١١-١٢): لا حوارَ تنزيلٍ ولا انتظارَ سورةٍ
     *  كاملة — الآية الأولى تُنزَّل إن غابت وتُشغَّل فور جاهزيتها
     *  (مئات الكيلوبايت في ثوانٍ)، والبقية تجلب للذاكرة وتُحضَّر
     *  خلفيةً أثناء التلاوة فلا صمتَ ولا فجوة بين الآيات، وما حاضرٌ
     *  يعمل لحظياً بلا إنترنت
     *  **vc50154 — البند ١-ج**: عدد مرات تشغيل كل آيةٍ يختاره المستخدم
     *  (١..٣ — الحد الأقصى ٣ مراتٍ لكل آية) لا عددٌ ثابتٌ */
    fun startPlaylist(sura: Int, ayahs: List<Int>, loop: Boolean = false, repeats: Int = HIFZ_REPEATS) {
        playMenuOpen = false
        val sequence = if (loop) MushafPlaylist.hifzRepeats(ayahs, repeats.coerceIn(1, HIFZ_REPEATS)) else ayahs
        MushafPlayer.play(context, reciterId, sura, sequence, loop)
    }

    // **v2.5.4 — الهامش العلوي بلا جمعٍ مزدوج** (البند ٥): حشوة أعلى
    // الصفحة = الأعلى بين شريط الحالة والثقب (max لا مجموع) — فالإطار
    // الزخرفي يقترب من أعلى الشاشة بقدر ما يقتضيه الثقب فقط ولا يتغطى
    // ولا يُقص، والأجهزة بلا ثقب فحشوتها ارتفاع شريط الحالة نفسه
    val mushafTopInset = with(density) {
        maxOf(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top).getTop(density),
            WindowInsets.displayCutout.only(WindowInsetsSides.Top).getTop(density),
        ).toDp()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .onSizeChanged { rootSize = it },
    ) {
        // مساحة القراءة — تقف قبل شريط التنقل السائل، والصفحة تتسع لكاملها.
        // عند التكبير لا يحتاج قلبُ الصفحات مفتاحَ إيقاف خارجيّ — معالج
        // التحريك على الصفحة نفسها يستهلك السحب فلا يبلغ قلب الصفحات
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                // v2.3.0 — إصلاح قصّ أعلى الصفحة (توجيه المالك: «الجزء العلوي
                // مقصوص حتى الإطار الأخضر المزخرف تحت شريط الحالة») — الجذر:
                // الصفحة تُرسم بكامل الشاشة وثقب الكاميرا (Cutout) يغطي
                // هامشَ الإطار العلوي على أجهزة الشاشة الثقبية، فالرسم
                // ينزل تحت منطقة الشريط والثقب بكاملٍ فتظهر الترويسة
                // والإطار الأخضر كاملين بلا أي قص — أجهزةٌ بلا ثقب
                // لا يتغيّر لديها شيء (الإزاحة صفر) والأسفل يبقى بكامل
                // الشاشة كما في v1.83
                // **v2.5.4 (البند ٥)** — الحشوة العلوية واحدةٌ بقيمة أعلى
                // (safeDrawing ∪ displayCutout) بدل سلسلتين متتابعتين:
                // الجمعُ المزدوج للحشوتين كان يدفع الإطار أسفلَ الشاشة
                // أكثر من الثقب بقدرٍ لا يلزم — والقيمة الآن بالضبط
                // ارتفاع الثقب/شريط الحالة، وجانبا الشاشة حشوة الثقب
                // الصريحة كما هي
                .padding(top = mushafTopInset)
                .windowInsetsPadding(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                )
                // الغمر (v1.83 بلاغ المالك: «عايز بقا تكون صفحه المصحف
                // بكامل الشاشه») — صفحة القراءة تصل لحافة الشاشة السفلى
                // وحين تظهر قائمة السور يعود الشريط فتُحجز مساحته
                .padding(bottom = if (chooserOpen) NAV_BAR_CLEAR else 0.dp),
        ) { index ->
            MushafPage(
                page = index + 1,
                selection = selection,
                zoom = zoom,
                selectionColor = selectionColor,
                playingAyah = playingTrack,
                onLongPressAyah = { ayah ->
                    // بداية تحديد جديد — والمنغّلة تظهر عند نهاية الإيماءة
                    selection = MushafSelectionOps.extend(null, ayah)
                    playMenuOpen = false
                    menuAt = null
                    // **v2.5.0 — تلميحٌ خفيفٌ لمرةٍ واحدة**: الضغطة
                    // المطوّلة على الآية المحددة تلغي التحديد (قاعدة
                    // المالك القائمة alpha63) — والتلميح يُعلَّم حتى
                    // لا يتكرر في كل تحديد
                    if (!cancelHintShown) {
                        cancelHintShown = true
                        Toast.makeText(
                            context,
                            "تلميح: ضغطة مطوّلة على الآية المحددة تلغي التحديد",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onClearSelection = {
                    // الضغطة المطوّلة على الآية الوحيدة المحددة تمسح
                    // التحديد كلياً (alpha63) — وقواعد 2026-11-11: مع أكثر
                    // من آيةٍ تمسح الآية وحدها من القائمة
                    selection = null
                    menuAt = null
                    playMenuOpen = false
                },
                onRemoveSingleAyah = { ayah ->
                    // **الضغطة المطوّلة على آيةٍ من مُدىٍ متعددٍ تُسقط
                    // الآية وحدها** (بلاغ المالك 2026-11-11: «لازم
                    // المستخدم يضغط ضغطة طويلة لإلغاء تحديدها»)
                    selection = selection?.let { MushafSelectionOps.removeSingle(it, ayah) }
                },
                onDragExtendAyah = { ayah ->
                    // السحب على الأسطر يمدّ المُدى حيّاً — تحديد آيات مع بعضها
                    selection = selection?.let { MushafSelectionOps.extend(it, ayah) }
                        ?: MushafSelectionOps.extend(null, ayah)
                },
                onDragEndAyah = { at ->
                    menuAt = clampMenu(at)
                },
                onTapAyah = { ayah, at ->
                    // **الضغطة الواحدة على آيةٍ محدّدةٍ في مُدىٍ متعددٍ
                    // تقطع الذيل**: من الآية المضغوطة إلى آخر التحديد
                    // (بلاغ المالك 2026-11-11) — وعلى غير المحددة تمدّ
                    // المُدى كما كان (alpha51)
                    selection = if (selection != null &&
                        MushafSelectionOps.contains(selection, ayah) &&
                        !selection!!.isSingle
                    ) {
                        MushafSelectionOps.truncateFrom(selection!!, ayah)
                    } else {
                        MushafSelectionOps.extend(selection, ayah)
                    }
                    menuAt = clampMenu(at)
                },
            )
        }

        // **v2.1.8 — بطاقة نطاق عرض التلفاز** (بلاغ المالك: زر التلفاز
        // بدل المشاركة بالسائل ويفتح قائمة تشغيلٍ شبيهة بقائمة الصوت)
        if (tvOptionsOpen) {
            val selTv = selection
            if (selTv != null) {
                PlayOptionsCard(
                    selection = selTv,
                    surahCount = surahCount,
                    reciterName = QuranReciters.byId(reciterId).name,
                    onCast = { ayahs ->
                        tvOptionsOpen = false
                        NoorCast.requestCast(context, reciterId, selTv.sura, ayahs, false)
                        castChooserOpen = true
                    },
                    onPlay = { ayahs ->
                        tvOptionsOpen = false
                        tvScope.launch {
                            val text0 = withContext(Dispatchers.IO) {
                                runCatching { MushafDb.ayahText(context, selTv.sura, ayahs.first()) }.getOrNull()
                            }
                            if (text0 != null) {
                                TvLiveAyah.ayah = TvAyah(
                                    selTv.sura, ayahs.first(), MushafSurahs.name(selTv.sura),
                                    text0,
                                )
                            }
                            TvLiveAyah.hasRealPlayer = true
                            TvLiveAyah.onPlayPause = {
                                if (playing) MushafPlayer.stop()
                            }
                            startPlaylist(selTv.sura, ayahs)
                            context.startActivity(
                                android.content.Intent(context, TvDisplayActivity::class.java),
                            )
                        }
                    },
                    onClose = { tvOptionsOpen = false },
                )
            }
        }

        // المنغّلة السائلة أو قائمة التلاوة الثلاثة
        val at = menuAt
        if (at != null) {
            val sel = selection
            if (sel != null) {
                if (playMenuOpen) {
                    PlayOptionsCard(
                        selection = sel,
                        surahCount = surahCount,
                        reciterName = QuranReciters.byId(reciterId).name,
                        onCast = { ayahs ->
                            playMenuOpen = false
                            NoorCast.requestCast(context, reciterId, sel.sura, ayahs, false)
                            castChooserOpen = true
                        },
                        onPlay = { ayahs -> startPlaylist(sel.sura, ayahs) },
                        onClose = { playMenuOpen = false },
                    )
                } else {
                    AyahMenuCluster(
                        offset = at,
                        playing = playing,
                        bookmarkedHere = bookmarkSura == sel.sura &&
                            bookmarkAyah == MushafSelectionOps.firstOf(sel).ayah,
                        keepOn = mushafKeepOn,
                        onPlay = {
                            // تلاوة تعمل وضغطة ثانية تقف — توجيه المالك الحرفي
                            if (playing) MushafPlayer.stop() else playMenuOpen = true
                        },
                        onHifz = { hifzOpen = true },
                        onTv = { tvOptionsOpen = true },
                        // **v2.5.0 — زرّ الشاشة يفتح صفحة الإبقاء** ويغلق المنغّلة
                        onKeepAwake = {
                            menuAt = null
                            keepAwakeOpen = true
                        },
                        onBookmark = {
                            val first = MushafSelectionOps.firstOf(sel)
                            if (bookmarkSura == first.sura && bookmarkAyah == first.ayah) {
                                onSetBookmark(0, 0, 0)
                                Toast.makeText(context, "أُزيلت العلامة المرجعية", Toast.LENGTH_SHORT).show()
                            } else {
                                onSetBookmark(first.sura, first.ayah, pagerState.currentPage + 1)
                                Toast.makeText(
                                    context,
                                    "حُفظت العلامة · ${MushafSurahs.caption(sel)}",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                            menuAt = null
                        },
                        onTafsir = { tafsirOpen = true },
                        onCopy = {
                            scope.launch {
                                val text = withContext(Dispatchers.IO) {
                                    MushafDb.ayahRangeText(context, sel.sura, sel.first, sel.last)
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("آيات", text))
                                Toast.makeText(
                                    context,
                                    "نُسخ نص ${MushafSurahs.caption(sel)}",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                menuAt = null
                            }
                        },
                        onShare = {
                            scope.launch {
                                val text = withContext(Dispatchers.IO) {
                                    MushafDb.ayahRangeText(context, sel.sura, sel.first, sel.last)
                                }
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${MushafSurahs.caption(sel)}\n$text")
                                }
                                context.startActivity(Intent.createChooser(send, "مشاركة الآيات"))
                                menuAt = null
                            }
                        },
                        onClose = { menuAt = null },
                    )
                }
            }
        }

        // لوحة التفسير الميسر — صاعدة من الأسفل فوق كل شيء
        if (tafsirOpen) {
            val sel = selection
            if (sel != null) {
                TafsirPanel(
                    selection = sel,
                    rootSize = rootSize,
                    editionId = tafsirEdition,
                    onSetEdition = onSetTafsirEdition,
                    onDismiss = { tafsirOpen = false },
                )
            }
        }

        // **الحفظ الميسر — صفحة طرق الحفظ بكامل الشاشة** (البند ٢):
        // نص الآيات يختبئ وتكشفه ضغطة مع تلاوة تكرار وتعليم محفوظ،
        // وأيقونات طرق المراجعة الثلاث واضحةٌ ومتناسقةٌ تفتح صفحة الاختبار
        if (hifzOpen) {
            val sel = selection
            if (sel != null) {
                HifzPanel(
                    selection = sel,
                    hifzMemorized = hifzMemorized,
                    playing = playing,
                    rootSize = rootSize,
                    // **vc50154 — البند ١-هـ** — نطاق الحفظ المحدد وضبطه
                    range = hifzRange,
                    onSetRange = { lo, hi -> hifzRange = lo to hi },
                    onSetHifz = onSetHifz,
                    // **البند ١-ج** — عدد التكرار يختاره المستخدم (١..٣)
                    onPlayRepeated = { ayahs, repeats ->
                        startPlaylist(sel.sura, ayahs, loop = true, repeats = repeats)
                    },
                    onStopPlaying = { MushafPlayer.stop() },
                    quizOpen = hifzQuizType,
                    onOpenQuiz = { type -> hifzQuizType = type },
                    onDismiss = { hifzOpen = false },
                )
            }
        }

        // **صفحة الاختبار بكامل الشاشة** (البند ٢) — تفتح بضغطة أي طريقةٍ
        // من صفحة الطرق، والرجوع يعود خطوةً واحدةً لصفحة الطرق
        hifzQuizType?.let { quizType ->
            HifzQuizScreen(
                type = quizType,
                questions = hifzQuizQuestions,
                building = hifzQuizBuilding,
                index = hifzQuizIndex,
                picked = hifzQuizPicked,
                correctCount = hifzQuizCorrect,
                rootSize = rootSize,
                onPick = { pick ->
                    val qs = hifzQuizQuestions
                    if (hifzQuizPicked == -1 && hifzQuizIndex < qs.size &&
                        pick in qs[hifzQuizIndex].options.indices
                    ) {
                        hifzQuizPicked = pick
                        if (pick == qs[hifzQuizIndex].correctIndex) hifzQuizCorrect += 1
                    }
                },
                onNext = {
                    if (hifzQuizIndex < hifzQuizQuestions.size) {
                        hifzQuizIndex += 1
                        hifzQuizPicked = -1
                    }
                },
                onRestart = {
                    hifzQuizIndex = 0
                    hifzQuizPicked = -1
                    hifzQuizCorrect = 0
                },
                onDismiss = { hifzQuizType = null },
            )
        }

        // شريط التجهيز الخلفي — الآية الغائبة تُنزَّل خلفيةً بلا انجمادٍ
        // ولا حوارٍ: يُرى هذا اللمح حتى جاهزية الصوت ثم يختفي وحده
        if (playState.loading) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // مع الغمر (بلا شريطٍ) يطفو قرب الحافة مباشرة
                    .padding(bottom = if (chooserOpen) NAV_BAR_CLEAR + 8.dp else 14.dp),
            ) {
                Text(
                    text = "جارٍ تجهيز صوت التلاوة — تُحفظ الآية بالجهاز فتردّ لحظياً بعدما",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        // **v2.5.0 — أُزيل الرقم الكبير المعوم** وأُزيحت الرقاقة العائمة:
        // منطقة المعلومات الجديدة (اسم السورة يميناً، رقم الصفحة
        // في المنتصف، الجزء والحزب يساراً) تُرسَم داخل كل صفحة
        // ([MushafPage] ← منطقة المعلومات أسفلها) فلا تراكب ولا حجب

        // **v2.5.0 — صفحة إبقاء الشاشة مضاءة**: تُفتح من زرّ الشاشة
        // في المنغّلة، بمفتاحٍ واحدٍ واضحٍ ووصفٍ للسلوك وزرّ إغلاق
        if (keepAwakeOpen) {
            KeepAwakePanel(
                enabled = mushafKeepOn,
                onSet = { on -> if (on != mushafKeepOn) toggleMushafKeepOn() },
                onDismiss = { keepAwakeOpen = false },
            )
        }

        // **v2.4.0 — شريط البث العلوي** (حزمة البث): اتصالٌ بأجهزة
        // كرومكاست وتحكّمٌ من الهاتف (تشغيل/إيقاف/التالي/السابق/إنهاء)
        // والصوت من الهاتف نفسه (v2.4.1) — «الهاتف حرّ والتلفزيون شغال»
        if (castConnecting || casting || castChooserOpen) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.97f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 40.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (casting) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "يُبث إلى $castDeviceName — الصوت من هاتفك على الشاشة الكبيرة",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.TextButton(onClick = { MushafPlayer.previous() }) {
                                Text("السابق", style = MaterialTheme.typography.labelMedium)
                            }
                            androidx.compose.material3.TextButton(
                                onClick = { if (playing) MushafPlayer.pause() else MushafPlayer.resume() },
                            ) {
                                Text(if (playing) "إيقاف مؤقت" else "تشغيل", style = MaterialTheme.typography.labelMedium)
                            }
                            androidx.compose.material3.TextButton(onClick = { MushafPlayer.next() }) {
                                Text("التالي", style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(Modifier.weight(1f))
                            androidx.compose.material3.TextButton(onClick = { NoorCast.stopCasting() }) {
                                Text("إنهاء البث", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (playState.loading) {
                            Text(
                                text = "جارٍ تجهيز الآية على الشاشة…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                    } else {
                        Text(
                            text = if (castConnecting) "جارٍ الاتصال بالشاشة…"
                            else "اختر شاشة الكرومكاست للبث",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (castChooserOpen && !castConnecting) {
                            castDevices.forEach { device ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    onClick = { NoorCast.selectDevice(device.routeId) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                ) {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // **v2.1.9 — أُزيل زر «عرض التلفاز» العلوي** (بلاغ المالك):
        // «ازل زر عرض التلفاز الموجود فوق يمين صفحة المصحف واكتفي
        // بالزر الموجود بالقائمة المنبثقة»

        // **v2.1.7 — الفتح بالنشاط الأفقي الإجباري** (بلاغ المالك: الشاشة
        // لم تكن متزنة ومرحّلة يمين لأنها Dialog فوق نافذةٍ عمودية):
        // الزر يجهّز قناة الآية الحية وزر التشغيل الحقيقي ثم يطلق
        // TvDisplayActivity المقفلة أفقياً من البيان
        LaunchedEffect(tvOpen) {
            if (!tvOpen) return@LaunchedEffect
            tvOpen = false
            TvLiveAyah.ayah = tvAyah
            TvLiveAyah.hasRealPlayer = true
            TvLiveAyah.onPlayPause = {
                if (playing) {
                    MushafPlayer.stop()
                } else {
                    scope.launch {
                        val page = pagerState.currentPage + 1
                        val segs = withContext(Dispatchers.IO) {
                            MushafDb.segments(context, page)
                        }
                        val sura = segs.firstOrNull()?.sura ?: return@launch
                        startPlaylist(sura, segs.filter { it.sura == sura }.map { it.ayah })
                    }
                }
            }
            context.startActivity(
                android.content.Intent(context, TvDisplayActivity::class.java),
            )
        }

        // لوحة اختيار السورة — تنبثق عند الدخول وعلى الصفحات كالضباب الخفيف
        if (chooserOpen) {
            SurahChooserPanel(
                rootSize = rootSize,
                bookmarkSura = bookmarkSura,
                bookmarkAyah = bookmarkAyah,
                bookmarkPage = bookmarkPage,
                lastPage = pagerState.currentPage + 1,
                surahListState = chooserSurahState,
                juzListState = chooserJuzState,
                hizbListState = chooserHizbState,
                searchListState = chooserSearchState,
                onJump = { jumpTo(it) },
                onHighlightAyah = { sura, ayah ->
                    selection = MushafSelection(sura, ayah)
                    menuAt = null
                    playMenuOpen = false
                },
                onDismiss = { chooserOpen = false },
            )
        }

        // العلامة المرجعية — نقطة صغيرة أعلى اليمين تظهر إن وجدت علامة:
        // ضغطة تقفز إلى صفحتها، وضغط مطوّل يمسحها
        if (bookmarkSura > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp)
                    .size(30.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.38f))
                    .combinedClickable(
                        onClick = {
                            scope.launch {
                                pagerState.scrollToPage(MushafPages.clampPage(bookmarkPage) - 1)
                            }
                            Toast.makeText(
                                context,
                                "العلامة: سورة ${MushafSurahs.name(bookmarkSura)} · آية ${MushafSurahs.arabicDigits(bookmarkAyah)}",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        onLongClick = {
                            onSetBookmark(0, 0, 0)
                            Toast.makeText(context, "أُزيلت العلامة المرجعية", Toast.LENGTH_SHORT).show()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = NoorIcons.QuranBookmarkOutline,
                    contentDescription = "العلامة المرجعية",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * صفحة واحدة من المصحف — صورة الطبعة **المرفقة داخل التطبيق** (alpha53)
 * المقصوصة المتسعة بكامل مساحة القراءة: تُقرأ من مرفقات الجهاز في لمح
 * البصر فلا علامة تحميل تظهر أبداً — توجيه المالك: «انا مش عايز كده انا
 * عايز التفاسير و المصحف يكونوا داخل التطبيق بشكل دائم مش يتم تحميلهم
 * كل مره .. علشان ميظهرش ابدا ان الصفحه بتحمل» — مع إبراز الآيات
 * المحدَّدة بلون الثيم، والزوم بالقرص والنقرة المزدوجة (alpha54)،
 * وشرائح الآيات من قاعدة الطبعة المصاحبة.
 */
@Composable
private fun MushafPage(
    page: Int,
    selection: MushafSelection?,
    zoom: MushafZoomState,
    selectionColor: Color,
    /** الآية الصاخبة الآن — إبرازُ مزامنةٍ حيّ يتبع التلاوة لحظياً */
    playingAyah: MushafPlayer.Track? = null,
    /** بداية تحديد جديد بالضغط المطوّل — بلا منغّلة بعد */
    onLongPressAyah: (MushafAyah) -> Unit,
    /** **مسح التحديد كلياً بالضغطة المطوّلة على الآية الوحيدة المحددة** */
    onClearSelection: () -> Unit,
    /** **إزالة الآية الوحيدة من مُدىٍ متعدد بالضغطة المطوّلة** (بلاغ 2026-11-11) */
    onRemoveSingleAyah: (MushafAyah) -> Unit,
    /** سحب الأسطر يمدّ المُدى حيّاً آيةً وراء آية */
    onDragExtendAyah: (MushafAyah) -> Unit,
    /** نهاية سحب التحديد — موضع ظهور المنغّلة */
    onDragEndAyah: (Offset) -> Unit,
    /** ضغطة على آيةٍ تمدّ المُدى الحالي */
    onTapAyah: (MushafAyah, Offset) -> Unit,
) {
    val context = LocalContext.current

    var bitmap by remember(page) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(page) { mutableStateOf(false) }
    var attempt by remember(page) { mutableIntStateOf(0) }

    LaunchedEffect(page, attempt) {
        failed = false
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(MushafPages.assetPath(page)).use { input ->
                    BitmapFactory.decodeStream(input)
                }
            }.getOrNull()
        }
        if (bmp != null) {
            bitmap = bmp.asImageBitmap()
        } else {
            bitmap = null
            failed = true
        }
    }

    // شرائح الآيات من قاعدة الطبعة — استعلام صفحة لا يذكر بالذاكرة
    var segments by remember(page) { mutableStateOf<List<MushafSegment>?>(null) }
    LaunchedEffect(page) {
        segments = withContext(Dispatchers.IO) { MushafDb.segments(context, page) }
    }

    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    val transform = remember(page, bitmap, viewSize, segments) {
        val bmp = bitmap ?: return@remember null
        if (viewSize.width == 0 || viewSize.height == 0) return@remember null
        val segs = segments
        val minX = segs?.minOf { it.minX } ?: 0f
        val maxX = segs?.maxOf { it.maxX } ?: MushafGeometry.REF_W
        val crop = MushafGeometry.cropX(page, minX, maxX)
        MushafTransform(
            imgW = bmp.width.toFloat(),
            imgH = bmp.height.toFloat(),
            cropX0 = crop?.first ?: 0f,
            cropX1 = crop?.second ?: MushafGeometry.REF_W,
            // **v2.5.4 — قصّ الهامش العلوي الزائد** (البند ٥): الرسم من
            // فوق الهامش الورقي الداخلي وبأدنى الأمان تحت الإطار المزخرف
            cropY0 = MushafGeometry.cropY0(page),
            viewW = viewSize.width.toFloat(),
            viewH = viewSize.height.toFloat(),
            // قصّ شريط رقم الصفحة الأصفر (v1.83) — والرقم رقاقةٌ زجاجية
            cropY1 = MushafGeometry.cropY1(page),
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        // مساحة الرسم — مربعٌ مرجَّحٍ فوق الشريط السفلي، وقياسُها هو
        // مرجع التحويل والإيماءات كي يمتدّ الامتداد على الصفحة وحدها
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // **البند ٤ (توجيه المالك 2027-01-01)** — الصفحة في مربعٍ
                // مرجَّحٍ فتُحجز مساحةُ الشريط السفلي الحقيقي تحت دليل
                // ألوان التجويد
                .weight(1f)
                // **v2.1.4 — خلفية ورق المصحف الكريمي المتدرجة** (بلاغ المالك:
                // «تغيير الخلفية البيضاء لصفحات المصحف لتكون مطابقة تماماً
                // للصورة المرفقة — اللون الكريمي المتدرج») — تدرجٌ كريميٌّ
                // كورق الطبعة، وحدود القص (crop) تبقى كما هي بالضبط
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF8F2E4), Color(0xFFEFE5CD)),
                    ),
                )
                .onSizeChanged { viewSize = it }
                // الزوم بالقرص أُلغي من أصله (alpha63 — بلاغ المالك: «امنع
                // التكبير و التصغير في صفحات المصحف») — الصفحة تُعرض دوماً
                // بحجمها الكامل ولا إيماءة تكبيرٍ تستقبلها أصلاً.
                // ===== الضغط المطوّل ثم السحب — تحديد آيات متتابعة بإيماءة
                // واحدة: «عايز يبقى في امكانيه تحديد عده ايات مع بعضها» =====
                .pointerInput(page, bitmap, segments, viewSize) {
                    var dragging = false
                    var lastPos = Offset.Zero
                    detectDragGesturesAfterLongPress(
                        onDragStart = { pos ->
                            dragging = false
                            val segs = segments ?: return@detectDragGesturesAfterLongPress
                            val t = transform ?: return@detectDragGesturesAfterLongPress
                            val (gx, gy) = glyphAt(t, pos, zoom, viewSize)
                            MushafSelectionOps.hit(segs, gx, gy)?.let { ayah ->
                                // **قواعد الإزالة (بلاغ المالك 2026-11-11):**
                                // الضغطة المطوّلة على آيةٍ محدّدةٍ:
                                // — آيةً واحدةً محدّدة: يُمسح التحديد كلياً
                                // — من مُدىٍ متعدد: تُسقط الآية وحدها
                                val sel = selection
                                if (MushafSelectionOps.contains(sel, ayah)) {
                                    if (sel!!.isSingle) {
                                        onClearSelection()
                                    } else {
                                        onRemoveSingleAyah(ayah)
                                    }
                                    return@detectDragGesturesAfterLongPress
                                }
                                onLongPressAyah(ayah)
                                lastPos = pos
                                dragging = true
                            }
                        },
                        onDrag = { change, _ ->
                            if (!dragging) return@detectDragGesturesAfterLongPress
                            change.consume()
                            lastPos = change.position
                            val segs = segments ?: return@detectDragGesturesAfterLongPress
                            val t = transform ?: return@detectDragGesturesAfterLongPress
                            val (gx, gy) = glyphAt(t, lastPos, zoom, viewSize)
                            MushafSelectionOps.hit(segs, gx, gy)?.let { onDragExtendAyah(it) }
                        },
                        onDragEnd = {
                            if (dragging) {
                                dragging = false
                                onDragEndAyah(lastPos)
                            }
                        },
                        onDragCancel = { dragging = false },
                    )
                }
                // ===== النقر يمدّ المُدى الحالي، والنقرة المزدوجة تقلب الزوم
                // بين ١× و٢٫٥× حول نقطة الضغطة =====
                .pointerInput(page, bitmap, segments, viewSize, selection != null) {
                    detectTapGestures(
                        // النقرة على آيةٍ تمدّ المُدى حتى الآية الجديدة (٥٠ ← ٥٥)
                        onTap = { pos ->
                            if (selection != null) {
                                val segs = segments ?: return@detectTapGestures
                                val t = transform ?: return@detectTapGestures
                                val (gx, gy) = glyphAt(t, pos, zoom, viewSize)
                                MushafSelectionOps.hit(segs, gx, gy)?.let { onTapAyah(it, pos) }
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val bmp = bitmap
            val t = transform
            // لون إبراز التلاوة الجارية — أعمق من شفافية التحديد بنفس لون
            // الثيم، ويُحسب هنا في التركيب لا داخل كانفس الرسم
            val playingColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            if (bmp != null && t != null) {
                // طبقة الزوم — تكبير حول مركز الصفحة مع الإزاحة المحصورة،
                // والإبرازات داخلها تتكبّر معها لأنها تُرسم في الكانفس نفسه
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom.scale
                            scaleY = zoom.scale
                            translationX = zoom.offX
                            translationY = zoom.offY
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawMushafPage(
                            bmp, t, page, segments, selection, selectionColor,
                            playingAyah = playingAyah,
                            playingColor = playingColor,
                        )
                    }
                }
            }

            if (failed) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { attempt += 1 },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "تعذّر عرض الصفحة $page",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "اضغط للمحاولة من جديد",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // **البند ٤ — الشريط السفلي الحقيقي لصفحة المصحف** (توجيه المالك
        // 2027-01-01): أسفل دليل ألوان التجويد بخلفيةٍ كريميةٍ هادئةٍ
        // متناسقةٍ مع هوية التطبيق — اسم السورة يميناً ورقم الصفحة
        // وسطاً والجزء والحزب شمالاً (التفصيل في [MushafPageInfoBar])
        MushafPageInfoBar(context = context, page = page)
    }
}

/**
 * رسم الصفحة داخل الكانفس: القص الجانبي (بلا تفاسير) ثم تنظيف الزوايا
 * العلوية بلون الورق ثم إبراز المُدى المحدَّد بلون الثيم الشفاف على
 * أسطره — والامتداد الكامل للمساحة يجري في التحويل نفسه.
 */
private fun DrawScope.drawMushafPage(
    bitmap: ImageBitmap,
    t: MushafTransform,
    page: Int,
    segments: List<MushafSegment>?,
    selection: MushafSelection?,
    selectionColor: Color,
    /** الآية الصاخبة الآن — تُرسم بعد التحديد فتظهر أعمق فوقه */
    playingAyah: MushafPlayer.Track? = null,
    /** لون إبراز التلاوة الجارية — أعمق من التحديد لنفس لون الثيم */
    playingColor: Color = Color.Transparent,
) {
    // **v2.1.10 — صباغةُ الورق عاجياً بالتحويل اللوني**: مصفوفةٌ تحوّل
    // الأبيضَ/الورقَ إلى عاجٍ مريحٍ والنصَّ الأسود يظل أسودَ النص
    // (ر×0.955+5 ، ض×0.94+8 ، ب×0.88+16) — على الصورة نفسها لا طبقةٌ فوقها
    drawImage(
        image = bitmap,
        // الرسم من أعلى الإطار الأخضر المزخرف (v2.1.9 القصّ المرجعي)
        srcOffset = IntOffset(t.srcX0.roundToInt(), t.srcY0.roundToInt()),
        srcSize = IntSize(
            (t.srcX1 - t.srcX0).roundToInt(),
            (t.srcY1 - t.srcY0).roundToInt(),
        ),
        dstOffset = IntOffset(t.dstLeft.roundToInt(), t.dstTop.roundToInt()),
        dstSize = IntSize(t.dstWidth.roundToInt(), t.dstHeight.roundToInt()),
        filterQuality = FilterQuality.High,
        colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix(
                floatArrayOf(
                    0.955f, 0f, 0f, 0f, 5f,
                    0f, 0.94f, 0f, 0f, 8f,
                    0f, 0f, 0.88f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        ),
    )

    val segs = segments ?: return

    // تنظيف زوايا الإشارات العلوية خارج الإطار — الصفحات المقصوصة فقط،
    // بلون ورق الطبعة نفسه فلا يُعرف الفرق بين المطلوي والمطبوع
    if (page >= MushafGeometry.FIRST_CROPPED_PAGE) {
        val minX = segs.minOf { it.minX }
        val maxX = segs.maxOf { it.maxX }
        val (fx0, fx1) = MushafGeometry.frameX(minX, maxX)
        val paper = Color(MushafGeometry.PAPER_RGB)
        val cornerH = t.toDisplay(0f, MushafGeometry.CORNER_CLEAN_H).second - t.dstTop
        val leftEnd = t.toDisplay(fx0 - 2f, 0f).first
        val rightStart = t.toDisplay(fx1 + 2f, 0f).first
        val rightEnd = t.dstLeft + t.dstWidth
        if (leftEnd > t.dstLeft) {
            drawRect(
                color = paper,
                topLeft = Offset(t.dstLeft, t.dstTop),
                size = Size(leftEnd - t.dstLeft, cornerH),
            )
        }
        if (rightStart < rightEnd) {
            drawRect(
                color = paper,
                topLeft = Offset(rightStart, t.dstTop),
                size = Size(rightEnd - rightStart, cornerH),
            )
        }
    }

    // إبراز المُدى المحدَّد — شريط بلون الثيم الشفاف على أسطر الآيات
    // (توجيه المالك: «بدل ما هو بنفسجي خليه بالوان تتماشى مع الوان
    // الثيم و يكون شفاف لدرجه تسمح برؤيه النص المحدد») — لكل شريحة
    // سطر على حِدة فالسطر المشترك يُبرز نصيبه
    // **v2.5.0 — حدود مضبوطة**: امتداد الشرائح يسدّ عند منتصف الممر
    // الفاصل بين آيتين تشاركان السطر فلا يعدي التظليل الآية المجاورة
    // إطلاقاً (كانت حاشية ‎±2‎ بكسلٍ تعدي جارتها في بعض الصفحات)،
    // والحواف الدائرية بمقياسٍ من كثافة الشاشة فتبين على كل جهاز،
    // والشفافية أفتح (0.32 ← 0.20) لتظل النصوص واضحة
    val sel = selection
    if (sel != null) {
        segs.filter { it.sura == sel.sura && it.ayah in sel.ayahs }.forEach { seg ->
            val (cx0, cx1) = corridorX(segs, seg)
            val (x0, y0) = t.toDisplay(cx0, seg.minY - 1f)
            val (x1, y1) = t.toDisplay(cx1, seg.maxY + 1f)
            drawRoundRect(
                color = selectionColor,
                topLeft = Offset(x0, y0),
                size = Size(x1 - x0, y1 - y0),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
            )
        }
    }

    // إبراز الآية الصاخبة الآن — مزامنة التلاوة الحيّة: الشريط الأعمق
    // يسير مع الصوت آيةً آية (ومن توقيتات القاعدة لحظةً بلحظة) فيُرى
    // موضع الصوت على السطر حتى مع مُدىٍ محدَّدٍ أوسع منه — وبممرّ
    // مُسدَّدٍ ذاته فلا تعدياً للآيات المجاورة (v2.5.0)
    val sounding = playingAyah
    if (sounding != null) {
        segs.filter { it.sura == sounding.sura && it.ayah == sounding.ayah }.forEach { seg ->
            val (cx0, cx1) = corridorX(segs, seg)
            val (x0, y0) = t.toDisplay(cx0, seg.minY - 1f)
            val (x1, y1) = t.toDisplay(cx1, seg.maxY + 1f)
            drawRoundRect(
                color = playingColor,
                topLeft = Offset(x0, y0),
                size = Size(x1 - x0, y1 - y0),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
            )
        }
    }
}

/**
 * **v2.5.0 — ممرّ الآية بين جاراتها**: يضيّق امتداد الشريحة أفقياً
 * إلى منتصف الفجوة بينها وبين أقرب شريحةٍ مجاورةٍ في السطر ذاته —
 * فحاشية الرسم (‎±2‎ بكسل مرجعي) لا تعدي آيةً أخرى تشارك السطر
 * مهما اقتربت الهلايات، وشرائح السطر الحِرّ تبقى بحاشيتها الكاملة.
 */
private fun corridorX(segs: List<MushafSegment>, seg: MushafSegment): Pair<Float, Float> {
    val pad = 2f
    var x0 = seg.minX - pad
    var x1 = seg.maxX + pad
    val sameLine = segs.filter { it.line == seg.line && it !== seg }
    // الجارة التي تبدأ يمين هذه الشريحة (آيةٌ سابقةٌ في RTL على السطر ذاته)
    sameLine.filter { it.minX > seg.maxX }.minByOrNull { it.minX }?.let { neighbor ->
        x1 = minOf(x1, (seg.maxX + neighbor.minX) / 2f)
    }
    // الجارة التي تنتهي يسار هذه الشريحة (آيةٌ لاحقةٌ في RTL على السطر ذاته)
    sameLine.filter { it.maxX < seg.minX }.maxByOrNull { it.maxX }?.let { neighbor ->
        x0 = maxOf(x0, (neighbor.maxX + seg.minX) / 2f)
    }
    return x0 to x1
}

/**
 * نقطة شاشة ← إحداثي فراغ المرجع بالآيات — تمرّ بعكس زوم الصفحة أولاً
 * ثم بعكس تحويل الطبعة، فتبقى المعاينة مليمترية مع الصفحة المكبّرة.
 */
private fun glyphAt(
    t: MushafTransform,
    pos: Offset,
    zoom: MushafZoomState,
    viewSize: IntSize,
): Pair<Float, Float> {
    val (cx, cy) = MushafZoomMath.toContent(
        pos.x, pos.y, zoom.scale, zoom.offX, zoom.offY,
        viewSize.width.toFloat(), viewSize.height.toFloat(),
    )
    return t.toGlyph(cx, cy)
}

/** فعل المنغّلة — أيقونة وعنوان وإجراء */
private data class MenuAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/**
 * المنغّلة السائلة الحية — من نفس عائلة شريط التنقل السائل بوصفته
 * اللونية ذاتها (alpha53 بلاغ المالك: «اللون غير متناسق مع الثيم فهي
 * تظهر دائما بلون برتقالي»): القطرة تدرّج primaryContainer ←
 * secondaryContainer وأيقونتها onPrimaryContainer فتتبع الثيم المختار.
 *
 * **ولا التصاق في القلب** — بلاغ المالك: «النقطه التي في المنتصف تلتصق
 * مع نقطه اخرى» — كانت جسور السائل من القلب للقطرات تلصق الإغلاق
 * بجاره؛ أُسقطت الجسور كلها وبُعِّدت الحلقة (٥٦←٦٤dp) حتى مع أعلى
 * تموجٍ للقطرة تظل الأنقاط منفصلة نظيفة.
 *
 * الحلقة سداسية: علامة أعلى، تلاوة يمينَها الأعلى، حفظ يمينَها الأسفل
 * (الجديد بنظمة النجمة)، تفسير أسفل، نسخ أسفل اليسار، مشاركة يسارَها
 * الأعلى — والإغلاق في القلب فوق نقطة الضغط.
 */
@Composable
private fun AyahMenuCluster(
    offset: Offset,
    playing: Boolean,
    bookmarkedHere: Boolean,
    onPlay: () -> Unit,
    onHifz: () -> Unit,
    onBookmark: () -> Unit,
    onTafsir: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onTv: () -> Unit,
    // **v2.5.0 — زر «إبقاء الشاشة مضاءة»** في المنغّلة تفتح صفحة المفتاح
    onKeepAwake: () -> Unit = {},
    // **vc50151 — حالة الإبقاء تلوّن الأيقونة**: لمبة مضيئة مفعّلة، ومطفأة متوقفة
    keepOn: Boolean = true,
    onClose: () -> Unit,
) {
    val density = LocalDensity.current
    val ringPx = with(density) { RING_RADIUS.roundToPx() }
    val itemPx = with(density) { ITEM_SIZE.roundToPx() }
    val clusterPx = with(density) { CLUSTER_SIZE.roundToPx() }
    val half = clusterPx / 2f

    // زمن حي لا يتوقف — السائل لا يسكن (تموج ورفرفة في الثبات ذاته)
    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withInfiniteAnimationFrameNanos { frameNanos = it }
        }
    }

    // قفزة السائل من نقطة الضغط — نابض بزوائد فيتضخم ويستقر كماء لزج
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 340f))
    }
    val timeSec = frameNanos / 1_000_000_000f
    val ap = appear.value
    val grow = ap.coerceIn(0f, 1f)

    // لون عائلة السوائل — تدرّج الحاوين وأيقونة حاوية العنوان عين شريط التنقل
    val blobTop = MaterialTheme.colorScheme.primaryContainer
    val blobBottom = MaterialTheme.colorScheme.secondaryContainer
    val iconOn = MaterialTheme.colorScheme.onPrimaryContainer
    val blobBrush = Brush.verticalGradient(
        listOf(blobTop, blobBottom),
        startY = half - ringPx * 0.7f,
        endY = half + ringPx * 0.7f,
    )

    // **v2.5.0 — الحلقة السباعية**: زرّ الشاشة السابع في المنغّلة،
    // والزوايا موزّعة بالتساوي (٣٦٠ ÷ ٧) مع نصف قطرٍ أكبر (٦٤ ← ٧٠dp)
    // كي تتنفس الأيقونات ولا تتصادم
    val actions = listOf(
        -90f to MenuAction("علامة مرجعية", if (bookmarkedHere) NoorIcons.QuranBookmark else NoorIcons.QuranBookmarkOutline, onBookmark),
        -90f + 360f / 7f to MenuAction("تلاوة", if (playing) NoorIcons.QuranStop else Icons.Filled.PlayArrow, onPlay),
        -90f + 2 * 360f / 7f to MenuAction("حفظ", NoorIcons.QuranHifz, onHifz),
        -90f + 3 * 360f / 7f to MenuAction("تفسير", NoorIcons.QuranTafsir, onTafsir),
        -90f + 4 * 360f / 7f to MenuAction("نسخ", NoorIcons.QuranCopy, onCopy),
        -90f + 5 * 360f / 7f to MenuAction("تلفاز", TvScreenIcon, onTv),
        -90f + 6 * 360f / 7f to MenuAction(
            "إبقاء الشاشة مضاءة",
            // **vc50151** — اللمبة تتبع الحالة: مضيئةٌ عند التفعيل ومطفأةٌ عند الإيقاف
            if (keepOn) BulbLitIcon else BulbDimIcon,
            onKeepAwake,
        ),
    )

    Box(modifier = Modifier.offset {
        IntOffset((offset.x - half).roundToInt(), (offset.y - half).roundToInt())
    }) {
        // السائل الموحد — مسار واحد للقطرات الست والقلب بلا جسور فلا التصاق
        Canvas(modifier = Modifier.size(CLUSTER_SIZE)) {
            if (ap <= 0.02f) return@Canvas
            val centerR = itemPx / 2f * grow
            val liquid = Path()
            addLiquidBlob(liquid, half, half, centerR, timeSec, 0.32f, 0f)
            actions.forEachIndexed { i, (deg, _) ->
                val rad = deg * PI.toFloat() / 180f
                val cx = half + ringPx * grow * cos(rad)
                val cy = half + ringPx * grow * sin(rad)
                val wave = 1f + GooeyMath.surfaceWave(rad, timeSec, 0.26f, i * 0.9f)
                addLiquidBlob(liquid, cx, cy, itemPx / 2f * grow * wave, timeSec, 0.22f, i * 0.9f)
            }
            drawPath(liquid, blobBrush)
        }

        // الأيقونات عائمة فوق القطرات — نفس المواضع والتموج بعينه
        actions.forEachIndexed { i, (deg, action) ->
            val rad = deg * PI.toFloat() / 180f
            val cx = half + ringPx * grow * cos(rad)
            val cy = half + ringPx * grow * sin(rad)
            MenuButton(
                icon = action.icon,
                contentDescription = action.label,
                tint = iconOn,
                offsetPx = IntOffset(
                    (cx - itemPx / 2f).roundToInt(),
                    (cy - itemPx / 2f).roundToInt(),
                ),
                appear = ap,
                onClick = action.onClick,
            )
        }
        // الإغلاق في قلب المنغّلة — فوق نقطة الضغط عينها
        MenuButton(
            icon = Icons.Filled.Close,
            contentDescription = "إغلاق",
            tint = iconOn,
            offsetPx = IntOffset(
                (half - itemPx / 2f).roundToInt(),
                (half - itemPx / 2f).roundToInt(),
            ),
            appear = ap,
            onClick = onClose,
        )
    }
}

/**
 * قطرة المنغّلة القابلة للضغط — بلا خلفية ذاتية: السائل المرسوم في
 * الكانفس هو الدائرة المرئية، وأيقونتها بلون الثيم على الحاوين.
 */
@Composable
private fun MenuButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    offsetPx: IntOffset,
    appear: Float,
    onClick: () -> Unit,
) {
    val pop = appear.coerceIn(0.2f, 1.12f)
    Box(
        modifier = Modifier
            .offset { offsetPx }
            .size(ITEM_SIZE)
            .scale(pop)
            .alpha(appear.coerceIn(0f, 1f))
            .clickable(enabled = appear > 0.55f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * قائمة التلاوة الثلاثية — توجيه المالك الحرفي: «تشغيل السوره كامله من
 * بدايه التحديد او تشغيل المحدد فقط او تشغيل السوره كامله من بدايتها
 * بغض النظر عن التحديد» — بطاقة دافئة تنبثق مكان المنغّلة، وخيار
 * الإغلاق ذو الأسفل أُسقط بتوجيه المالك: «انا عايز اشيل الخيار ده و
 * احد فقط علامه اكس فوق يمين القائمه المنبثقه» — فالإكس صغير أعلى
 * يمينها هو القافل وحده.
 */
@Composable
private fun PlayOptionsCard(
    selection: MushafSelection,
    surahCount: Int,
    reciterName: String,
    onPlay: (List<Int>) -> Unit,
    onClose: () -> Unit,
    /** **v2.4.0 — بث المُدى إلى شاشة كرومكاست** (حزمة البث) — بلا
     *  زرٍّ إذ لم يُمرَّر */
    onCast: ((List<Int>) -> Unit)? = null,
) {
    // **v2.1.8 بلاغ المالك**: قوائم القائمة المنبثقة تظهر دائماً في
    // منتصف الشاشة بغض النظر عن موضع التحديد — القائمة الفرعية بDialog
    androidx.compose.ui.window.Dialog(onDismissRequest = { onClose() }) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 380f))
    }
    val ap = appear.value

    val first = MushafSelectionOps.firstOf(selection).ayah
    val last = selection.last
    val span = MushafSurahs.caption(selection)
    val accent = MaterialTheme.colorScheme.primary

        Column(
            modifier = Modifier
                .width(252.dp)
                .scale(0.85f + 0.15f * ap)
                .alpha(ap.coerceIn(0f, 1f))
                .shadow(16.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.97f))
                .padding(vertical = 4.dp),
        ) {
            // الترويسة والإكس أعلى يمينها — في RTL أول العناصر يظهر يميناً
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق قائمة التلاوة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "التلاوة · ${MushafSurahs.name(selection.sura)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = "الشيخ $reciterName",
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            PlayOptionRow(
                icon = Icons.Filled.PlayArrow,
                accent = accent,
                title = "تشغيل المحدد فقط",
                subtitle = span,
            ) { onPlay(MushafPlaylist.selected(selection)) }
            PlayOptionRow(
                icon = Icons.Filled.PlayArrow,
                accent = accent,
                title = "تشغيل السورة من بداية التحديد",
                subtitle = "من آية ${MushafSurahs.arabicDigits(first)} إلى آية ${MushafSurahs.arabicDigits(surahCount)}",
            ) { onPlay(MushafPlaylist.surahFromSelection(selection, surahCount)) }
            PlayOptionRow(
                icon = Icons.Filled.PlayArrow,
                accent = accent,
                title = "تشغيل السورة كاملة من بدايتها",
                subtitle = "الآيات ١–${MushafSurahs.arabicDigits(surahCount)} بغض النظر عن التحديد",
            ) { onPlay(MushafPlaylist.surahFull(surahCount)) }
            if (onCast != null) {
                // **v2.4.1 — بث التلاوة إلى التلفزيون من الهاتف نفسه**:
                // سيرفر داخل الهاتف يخدم الصوت على شبكة البيت والتلفزيون
                // لا يحتاج إنترنت إطلاقًا والهاتف حرّ للاستخدام
                PlayOptionRow(
                    icon = TvScreenIcon,
                    accent = accent,
                    title = "بث إلى شاشة كرومكاست",
                    subtitle = span + " — صوتك من هاتفك على الشاشة الكبيرة والهاتف يبقى حرًا",
                ) { onCast(MushafPlaylist.selected(selection)) }
            }
        }
    }
}

/** سطر خيار واحد في بطاقة التلاوة — أيقونة بلون الثيم وعنوان ووصفه */
@Composable
private fun PlayOptionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/**
 * لوحة التفسير الميسر — صاعدة من الأسفل فوق صفحة المصحف: لكل آية في
 * المُدى المحدد نصها العثماني وتفسيرها الميسر، ومصدرها مرفق التطبيق نفسه
 * فتعمل بلا إنترنت. ضغطة العاتم أو الإيماءة الرجوع أو زر الإغلاق يقفلها.
 */
@Composable
private fun TafsirPanel(
    selection: MushafSelection,
    rootSize: IntSize,
    /** طبعة التفسير الحالية — من الإعدادات (v1.81 بلاغ المالك: قسم التفاسير) */
    editionId: String,
    /** اعتماد طبعةٍ من المبدِّل داخل اللوحة — تُحفظ للجلسات القادمة */
    onSetEdition: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    // الطبعة الحالية تتبع الإعدادات حتى يبدّلها القارئ من هنا فتُحفظ
    var edition by remember(editionId) { mutableStateOf(editionId) }
    // v2.3.0 — اختيار اللغة: عربي / English / الاثنين (توجيه المالك)
    // — حالة جلسةٍ داخل اللوحة تفلتر طبعات المبدّل
    var langView by remember {
        mutableStateOf(com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ARABIC)
    }

    // محتوى المُدى: (الآية، نصها العثماني، تفسيرها) — قراءةٌ خفيفة
    // تُعاد عند تغيّر المُدى **أو الطبعة**
    var entries by remember(selection) {
        mutableStateOf<List<Triple<Int, String, String>>?>(null)
    }
    LaunchedEffect(selection, edition) {
        entries = withContext(Dispatchers.IO) {
            val lo = selection.first
            val hi = selection.last
            com.sawan4art.noor.data.tafsir.TafsirLibrary
                .rangeFor(context, edition, selection.sura, lo, hi)
                .map { (ayah, tafsir) ->
                    Triple(ayah, MushafDb.ayahText(context, selection.sura, ayah) ?: "", tafsir)
                }
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    BottomSheet(
        rootSize = rootSize,
        fraction = 0.72f,
        // v2.5.0 — تفسير يُفتح أثناء الغمر والشريط مخفي فلا حجزاً زائداً
        clearNavBar = false,
        onDismiss = onDismiss,
    ) {
        SheetHeader(
            icon = NoorIcons.QuranTafsir,
            accent = accent,
            title = com.sawan4art.noor.domain.tafsir.TafsirEditions.displayName(edition),
            subtitle = MushafSurahs.caption(selection),
            onClose = onDismiss,
        )
        // v2.3.0 — مبدّل اللغة: عربي / English / الاثنين
        LanguageSwitcher(langView) { picked ->
            langView = picked
            // إن كانت الطبعة الحالية خارج اللغة المختارة فانتقل لأول
            // طبعةٍ فيها كي يوافق النصُّ اختيارَ اللغة دائماً
            val TE = com.sawan4art.noor.domain.tafsir.TafsirEditions
            val current = TE.byId(edition)
            val inScope = when (picked) {
                com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ARABIC -> current?.lang == com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ARABIC
                com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ENGLISH -> current?.lang == com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ENGLISH
                else -> true
            }
            if (!inScope) {
                val fallback = TE.ofLang(
                    if (picked == com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ENGLISH) {
                        com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ENGLISH
                    } else {
                        com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ARABIC
                    },
                ).first()
                edition = fallback.id
                onSetEdition(fallback.id)
            }
        }
        // مبدّل الطبعة — شرائح الطبعات المفلترة بلغة اللوحة
        EditionSwitcher(
            edition = edition,
            editions = when (langView) {
                com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ARABIC ->
                    com.sawan4art.noor.domain.tafsir.TafsirEditions.ofLang(
                        com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ARABIC,
                    )
                com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ENGLISH ->
                    com.sawan4art.noor.domain.tafsir.TafsirEditions.ofLang(
                        com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ENGLISH,
                    )
                else -> com.sawan4art.noor.domain.tafsir.TafsirEditions.ALL
            },
            onPick = { picked ->
                edition = picked
                onSetEdition(picked)
            },
        )

        val content = entries
        if (content == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    color = accent,
                    strokeWidth = 2.dp,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            ) {
                items(content) { (ayah, text, tafsir) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "آية ${MushafSurahs.arabicDigits(ayah)}",
                                    color = accent,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        if (text.isNotBlank()) {
                            Text(
                                text = text,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        if (tafsir.isBlank()) {
                            Text(
                                text = "لم يفسِّر هذه الآية في هذه الطبعة — جرّب طبعةً أخرى من المبدّل أعلاه",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        } else {
                            // v2.3.0 — نصّ التفسير باتجاه لغته وخطّها: العربية
                            // RTL بخط التطبيق، والإنجليزية LTR بخط النظام
                            // الواضح (لا العثماني) فلا قصّ ولا تداخل
                            val isEnglish = com.sawan4art.noor.domain.tafsir.TafsirEditions
                                .byId(edition)?.lang ==
                                com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.ENGLISH
                            Text(
                                text = tafsir,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.95f),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = if (isEnglish) FontFamily.Default else null,
                                    textDirection = if (isEnglish) {
                                        androidx.compose.ui.text.style.TextDirection.Ltr
                                    } else {
                                        androidx.compose.ui.text.style.TextDirection.Rtl
                                    },
                                ),
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .height(0.5.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    )
                }
            }
        }
    }
}

/**
 * v2.3.0 — مبدّل اللغة الثلاثي للوحة التفسير (توجيه المالك:
 * «أضف اختيار اللغة (عربي / English / الاثنين)») — شرائحٌ ثلاثٌ
 * تفلتر طبعات المبدّل تحتها.
 */
@Composable
private fun LanguageSwitcher(
    current: com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang,
    onPick: (com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        items(com.sawan4art.noor.domain.tafsir.TafsirEditions.TafsirLang.entries) { lang ->
            val selected = lang == current
            Text(
                text = lang.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) accent else accent.copy(alpha = 0.12f))
                    .clickable { onPick(lang) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
}

/**
 * مبدّل طبعة التفسير — صفُّ شرائحٍ أفقيٌّ للطبعات (القائمة تُمرَّر
 * إليه مفلترةً بلغة اللوحة، والتوقيع القديم يعرضها كلها — v1.81).
 */
@Composable
private fun EditionSwitcher(
    edition: String,
    onPick: (String) -> Unit,
) {
    // التوقيع القديم — يعرض الطبعات كلها
    EditionSwitcher(
        edition = edition,
        editions = com.sawan4art.noor.domain.tafsir.TafsirEditions.ALL,
        onPick = onPick,
    )
}

@Composable
private fun EditionSwitcher(
    edition: String,
    editions: List<com.sawan4art.noor.domain.tafsir.TafsirEditions.Edition>,
    onPick: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val available = editions
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        items(available) { ed ->
            val selected = ed.id == edition
            Text(
                text = ed.arabicName,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) accent else accent.copy(alpha = 0.12f),
                    )
                    .clickable { onPick(ed.id) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
}

/**
 * **صفحة طرق الحفظ الميسر بكامل الشاشة** — توجيه المالك (البند ٢
 * 2027-01-02: «عند الضغط على أيقونة التحفيظ تفتح صفحة كاملة بكامل
 * الشاشة، بداخلها أيقونات طرق الحفظ بشكل واضح ومتناسق، وعند اختيار
 * أي طريقة تفتح صفحة أخرى بكامل الشاشة لتنفيذ الاختبار، وعند الرجوع
 * رجوع خطوة واحدة») — **وإعادة تنظيم vc50154** (البند ١ 2027-01-02):
 *
 * • **صفحةٌ كاملة** لا لوحة ٧٢٪ — BottomSheet بوضع fullScreen.
 * • النص يختبئ افتراضياً وضغطة على الآية تكشفه — اختبار النفس بنظرة،
 *   **وزرّ «إخفاء الكل» حُذف** بأمر المالك — الكشف فرديٌّ بالضغطة.
 * • «تشغيل بالتكرار» تفتح اختيارَ عدد المرات: مرةٌ أو مرتان أو ثلاث —
 *   **الحد الأقصى ٣ مراتٍ لكل آية** والعدد اختياريٌّ (البند ١-ج).
 * • **«تحديد النطاق» بدل «مسح التعليم»** (البند ١-هـ): خانتا «من آية
 *   رقم … إلى آية رقم …» تحددان نطاقَ الحفظ والأسئلة معاً.
 * • **آيات الحفظ والاختبارات بخطٍّ عثمانيٍّ مشكَّل** (البند ١-د) —
 *   [NoorUthmani] بخط كي اف جي كيو بي سي حفص وخصائصه المفتوحة.
 * • **أيقونات طرق المراجعة الخمس** كروتٌ كبيرةٌ واضحةٌ ومتناسقةٌ
 *   بأيقوناتٍ وأوصافٍ — الضغطة تفتح صفحة الاختبار الكاملة
 *   (HifzQuizScreen) والبناءُ في المضيف والرجوعُ درجةً واحدةً هنا.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HifzPanel(
    selection: MushafSelection,
    hifzMemorized: Set<String>,
    playing: Boolean,
    rootSize: IntSize,
    /** **البند ١-هـ (vc50154)** — النطاق المحدد «من آية… إلى آية…» أو لا نطاق */
    range: Pair<Int, Int>?,
    /** ضبط النطاق — زوجٌ (البداية، النهاية) داخل سورة التحديد */
    onSetRange: (Int, Int) -> Unit,
    onSetHifz: (Int, List<Int>, Boolean) -> Unit,
    /** **البند ١-ج (vc50154)** — تشغيل المُدى بكل آيةٍ تتكرر [Int] مراتٍ (١..٣) */
    onPlayRepeated: (List<Int>, Int) -> Unit,
    onStopPlaying: () -> Unit,
    /** **البند ٢** — الطريقة المفتوحة الآن (لتمييز الكارت المختار فقط) */
    quizOpen: HifzQuizType?,
    /** **البند ٢** — فتح صفحة الاختبار الكاملة لطريقةٍ ما */
    onOpenQuiz: (HifzQuizType) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    // **البند ١-هـ** — النطاق الفعال للعرض والتلاوة: النطاق المحدد إن
    // وُجد وإلا مدى التحديد الأصلي كما كان
    val activeFirst = range?.first ?: selection.first
    val activeLast = range?.second ?: selection.last

    // محتوى النطاق الفعال: (الآية، نصها العثماني) — قراءة واحدة خفيفة
    var entries by remember(selection, range) {
        mutableStateOf<List<Pair<Int, String>>?>(null)
    }
    LaunchedEffect(selection, activeFirst, activeLast) {
        entries = withContext(Dispatchers.IO) {
            (activeFirst..activeLast).map { ayah ->
                ayah to (MushafDb.ayahText(context, selection.sura, ayah) ?: "")
            }
        }
    }

    // عدد آيات السورة — لتحقّق خانتَي النطاق (البند ١-هـ)
    var surahMax by remember { mutableIntStateOf(0) }
    LaunchedEffect(selection) {
        surahMax = withContext(Dispatchers.IO) { MushafDb.surahAyahCount(context, selection.sura) }
    }

    // النص مختبئ افتراضياً — وضغطة الآية تكشفه. الكشوف المحلية تُنسى
    // بين الفتحتين فتبدأ الصفحة كل مرة اختباراً نظيفاً — وزرّ «إخفاء
    // الكل» حُذف بأمر المالك فالكشفُ فرديٌّ بالضغطة وحدها
    var revealed by remember(selection, range) { mutableStateOf(setOf<Int>()) }

    val accent = MaterialTheme.colorScheme.primary
    val rangeAyahs = (activeFirst..activeLast).toList()
    val memorizedInRange = rangeAyahs.count { hifzMemorized.contains("${selection.sura}:$it") }

    // **البند ١-ج — اختيار عدد مرات التكرار** (١..٣) — يفتح بضغطة الزر
    var repeatChooserOpen by remember { mutableStateOf(false) }
    // **البند ١-هـ — محرِّر النطاق** «من آية رقم … إلى آية رقم …»
    var rangeEditorOpen by remember { mutableStateOf(false) }
    var rangeFrom by remember { mutableStateOf("") }
    var rangeTo by remember { mutableStateOf("") }
    var rangeError by remember { mutableStateOf<String?>(null) }

    // **البند ٢ — الصفحة بكامل الشاشة** (fullScreen) بدل لوحةٍ بـ٧٢٪
    BottomSheet(
        rootSize = rootSize,
        fraction = 1f,
        fullScreen = true,
        clearNavBar = false,
        onDismiss = onDismiss,
    ) {
        SheetHeader(
            icon = NoorIcons.QuranHifz,
            accent = accent,
            title = "الحفظ الميسر",
            subtitle = MushafSurahs.caption(selection),
            onClose = onDismiss,
        )

        // **البند ١-ب — أيقونات طرق الحفظ الخمس** — كروتٌ كبيرةٌ واضحةٌ
        // ومتناسقةٌ بأيقوناتٍ وأوصافٍ، وكل ضغطة تفتح صفحة الاختبار.
        // اختبار «من أي سورة؟» حُذف بأمر المالك («غير منطقي لأن اسم
        // السورة معروف/ظاهر أصلًا») محلاه الأساليب الجديدة الثلاثة
        Text(
            text = "طرق الحفظ والمراجعة — اختر طريقةً للاختبار",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
        )
        HifzMethodCard(
            icon = Icons.Filled.Edit,
            title = "أكمل الآية",
            subtitle = "يُعرض شطرٌ من آيةٍ محفوظةٍ وتختار تكملتها الصحيحة",
            selected = quizOpen == HifzQuizType.COMPLETE,
            accent = accent,
            enabled = hifzMemorized.isNotEmpty(),
            onClick = { onOpenQuiz(HifzQuizType.COMPLETE) },
        )
        HifzMethodCard(
            icon = Icons.Filled.ArrowForward,
            title = "ما الآية التالية؟",
            subtitle = "تُعرض الآية وتختار نص الآية التي تليها",
            selected = quizOpen == HifzQuizType.NEXT,
            accent = accent,
            enabled = hifzMemorized.isNotEmpty(),
            onClick = { onOpenQuiz(HifzQuizType.NEXT) },
        )
        HifzMethodCard(
            icon = NoorIcons.Mushaf,
            title = "أكمل كلمة أو كلمتين",
            subtitle = "يُعرض جزءٌ من آيةٍ وفيه فراغٌ لكلمةٍ أو كلمتين — اختر التكملة الصحيحة",
            selected = quizOpen == HifzQuizType.WORD,
            accent = accent,
            enabled = hifzMemorized.isNotEmpty(),
            onClick = { onOpenQuiz(HifzQuizType.WORD) },
        )
        HifzMethodCard(
            icon = NoorIcons.QuranVoice,
            title = "أكمل الآية كلمة بكلمة",
            subtitle = "اسم السورة ورقم الآية وأول كلمتين — فأكملها كلمةً كلمةً حتى نهايتها",
            selected = quizOpen == HifzQuizType.WORD_BY_WORD,
            accent = accent,
            enabled = hifzMemorized.isNotEmpty(),
            onClick = { onOpenQuiz(HifzQuizType.WORD_BY_WORD) },
        )
        HifzMethodCard(
            icon = NoorIcons.StarFilled,
            title = "الاختبار الشامل",
            subtitle = "يجمع الأساليب الأربعة عشوائياً على آياتك المحفوظة",
            selected = quizOpen == HifzQuizType.MIXED,
            accent = accent,
            enabled = hifzMemorized.isNotEmpty(),
            onClick = { onOpenQuiz(HifzQuizType.MIXED) },
        )
        Text(
            text = if (hifzMemorized.isEmpty()) {
                "علّم آياتٍ محفوظةً أولاً من نقاط الدوائر ثم اختبر نفسك بالطرق الخمس"
            } else {
                "المحفوظ " + MushafSurahs.arabicDigits(hifzMemorized.size) +
                    " آية — الأسئلة من آياتك المحفوظة في نطاقك المحدد وخياراتها من نصوص المصحف نفسها"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
        )

        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .height(0.5.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        )

        // صف الأدوات: تكرارٌ بعددٍ يختاره المستخدم + تحديدُ النطاق
        // — **البند ١-أ**: زرّ «إخفاء الكل» حُذف، و**البند ١-هـ**: زرّ
        // «مسح التعليم» صار «تحديد النطاق» — والتعليمُ الفرديّ يبقى
        // من نقاط الدوائر بجانب كل آيةٍ كما هو
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SheetChip(
                text = if (playing) "إيقاف التكرار" else "تشغيل بالتكرار",
                filled = playing,
                accent = accent,
                // **vc50152 — البند ٧** — أزرارٌ متساوية العرض لا متفاوتة
                modifier = Modifier.weight(1f),
                onClick = {
                    if (playing) {
                        onStopPlaying()
                    } else {
                        repeatChooserOpen = !repeatChooserOpen
                        rangeEditorOpen = false
                    }
                },
            )
            SheetChip(
                // **البند ١-هـ (vc50154)** — «تحديد النطاق» بدل «مسح التعليم»:
                // «من آية رقم … إلى آية رقم …» لنطاق الحفظ والأسئلة
                text = "تحديد النطاق",
                filled = range != null,
                accent = accent,
                modifier = Modifier.weight(1f),
                onClick = {
                    rangeEditorOpen = !rangeEditorOpen
                    repeatChooserOpen = false
                    rangeFrom = MushafSurahs.arabicDigits(activeFirst)
                    rangeTo = MushafSurahs.arabicDigits(activeLast)
                    rangeError = null
                },
            )
        }
        // **البند ١-ج — اختيار عدد المرات** (١..٣) — الحد الأقصى ٣ مراتٍ
        // لكل آية والعدد اختياريٌّ كما أمر المالك
        if (repeatChooserOpen && !playing) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "مرة", 2 to "مرتان", 3 to "٣ مرات").forEach { (count, label) ->
                        SheetChip(
                            text = label,
                            filled = false,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                repeatChooserOpen = false
                                onPlayRepeated(rangeAyahs, count)
                            },
                        )
                    }
                }
                Text(
                    text = "اختر عدد مرات تشغيل كل آية — الحد الأقصى ٣ مراتٍ لكل آية",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        // **البند ١-هـ — محرِّر النطاق**: خانتا «من آية رقم … إلى آية رقم …»
        // وتحديدها يحصر آيات العرض والتلاوة ومصدرَ الأسئلة كلها
        if (rangeEditorOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rangeFrom,
                        onValueChange = { rangeFrom = it; rangeError = null },
                        label = { Text("من آية رقم") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = rangeTo,
                        onValueChange = { rangeTo = it; rangeError = null },
                        label = { Text("إلى آية رقم") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
                rangeError?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    SheetChip(
                        text = "اعتماد النطاق",
                        filled = true,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val lo = parseArabicNumber(rangeFrom)
                            val hi = parseArabicNumber(rangeTo)
                            when {
                                lo == null || hi == null ->
                                    rangeError = "أدخل رقمَي الآيتين بالأرقام"
                                lo < 1 ->
                                    rangeError = "أقل رقمٍ للآية هو ١"
                                surahMax > 0 && hi > surahMax ->
                                    rangeError = "هذه السورة فيها " +
                                        MushafSurahs.arabicDigits(surahMax) + " آية فقط"
                                lo > hi ->
                                    rangeError = "آية البداية بعد آية النهاية — صحّح الترتيب"
                                else -> {
                                    onSetRange(lo, hi)
                                    rangeEditorOpen = false
                                    rangeError = null
                                }
                            }
                        },
                    )
                    if (range != null) {
                        SheetChip(
                            text = "العودة لكل المُدى",
                            filled = false,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onSetRange(selection.first, selection.last)
                                rangeEditorOpen = false
                                rangeError = null
                            },
                        )
                    }
                }
            }
        }
        Text(
            text = if (range != null) {
                "نطاق الحفظ: من آية " + MushafSurahs.arabicDigits(activeFirst) +
                    " إلى آية " + MushafSurahs.arabicDigits(activeLast) +
                    " — المحفوظ فيه " + MushafSurahs.arabicDigits(memorizedInRange) +
                    " من " + MushafSurahs.arabicDigits(rangeAyahs.size) +
                    "، وضغطة على الآية تكشف نصها للاختبار"
            } else {
                "المحفوظ في هذا المُدى: " + MushafSurahs.arabicDigits(memorizedInRange) +
                    " من " + MushafSurahs.arabicDigits(rangeAyahs.size) +
                    " — وضغطة على الآية تكشف نصها للاختبار"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
        )

        val content = entries
        if (content == null) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    color = accent,
                    strokeWidth = 2.dp,
                )
            }
        } else {
            LazyColumn(
                // **vc50152 — البند ٧** — وزنٌ بدل fillMaxSize: القائمة
                // تُقاس بباقي الارتفاع المضمون فلا تدفع ما قبلها ولا تُقص
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            ) {
                items(content) { (ayah, text) ->
                    val key = "${selection.sura}:$ayah"
                    val memorized = hifzMemorized.contains(key)
                    // **البند ١-أ** — بلا زرّ إخفاءٍ عامٍّ: الكشف فرديٌّ بالضغطة
                    val visible = revealed.contains(ayah)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    revealed = if (visible) {
                                        revealed - ayah
                                    } else {
                                        revealed + ayah
                                    }
                                },
                            )
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        // نقطة الحفظ — ضغطة تعلّم الآية محفوظة أو تمسح التعليم
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    if (memorized) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
                                )
                                .combinedClickable(
                                    onClick = { onSetHifz(selection.sura, listOf(ayah), !memorized) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (memorized) {
                                Text(
                                    text = "تم",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(
                                text = "آية " + MushafSurahs.arabicDigits(ayah) +
                                    if (memorized) " · محفوظة" else "",
                                color = if (memorized) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                style = MaterialTheme.typography.labelSmall,
                            )
                            if (text.isNotBlank()) {
                                if (visible) {
                                    // **البند ١-د** — نص الآية بالخط العثماني
                                    // المشكَّل (كي اف جي كيو بي سي حفص) لا خطاً عادياً
                                    Text(
                                        text = text,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.95f),
                                        style = NoorUthmani.style(16f),
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                } else {
                                    // النص المختبئ — نقاطٌ بعرضه تقريباً تفاخر
                                    // المختبِر بأن هنا آية لا يحفظها إلا بذكرها
                                    Text(
                                        text = "•".repeat((text.length / 4).coerceIn(8, 64)),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f),
                                        style = MaterialTheme.typography.bodyMedium,
                                        letterSpacing = 2.5.sp,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .height(0.5.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    )
                }
            }
        }
    }
}

/**
 * **البند ٢ — كارت طريقة الحفظ** — أيقونةٌ كبيرةٌ في صندوقٍ ملوَّنٍ
 * وعنوانٌ ووصفٌ واحدٌ واضحٌ — الكروت الثلاثة متطابقةُ الأبعادِ
 * فتبدو «بشكل واضح ومتناسق» كما أمر المالك، والضغطة تفتح صفحة
 * الاختبار الكاملة، والتعطيل (بلا آياتٍ محفوظةٍ بعد) يعتّم الكارت.
 */
@Composable
private fun HifzMethodCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) scheme.primaryContainer else scheme.surfaceVariant.copy(alpha = 0.35f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) accent else scheme.outline.copy(alpha = 0.28f),
        ),
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * **البند ٢ — صفحة الاختبار بكامل الشاشة** — تُفتح بضغطة أي طريقةٍ
 * من صفحة طرق الحفظ: ترويسةُ الأسلوب بآيته وعنوانه وزرُّ رجوعٍ يعود
 * خطوةً واحدةً لصفحة الطرق، وشاشةُ السؤال [[HifzQuizView]] تملأ باقي
 * الصفحة (weight 1f) — والأسئلة كلها من آيات المستخدم المحفوظة
 * وخياراتها من نصوص المصحف الحقيقية.
 */
@Composable
private fun HifzQuizScreen(
    type: HifzQuizType,
    questions: List<HifzQuizQuestion>,
    building: Boolean,
    index: Int,
    picked: Int,
    correctCount: Int,
    rootSize: IntSize,
    onPick: (Int) -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    BottomSheet(
        rootSize = rootSize,
        fraction = 1f,
        fullScreen = true,
        clearNavBar = false,
        onDismiss = onDismiss,
    ) {
        SheetHeader(
            icon = when (type) {
                HifzQuizType.COMPLETE -> Icons.Filled.Edit
                HifzQuizType.NEXT -> Icons.Filled.ArrowForward
                HifzQuizType.WORD -> NoorIcons.Mushaf
                HifzQuizType.WORD_BY_WORD -> NoorIcons.QuranVoice
                HifzQuizType.MIXED -> NoorIcons.StarFilled
            },
            accent = accent,
            title = type.label,
            subtitle = "مراجعة المحفوظ — الأسئلة من آياتك المحفوظة كلها",
            onClose = onDismiss,
        )
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            HifzQuizView(
                type = type,
                questions = questions,
                building = building,
                index = index,
                picked = picked,
                correctCount = correctCount,
                accent = accent,
                onPick = onPick,
                onNext = onNext,
                onRestart = onRestart,
                onFinish = onDismiss,
            )
        }
    }
}


/**
 * **vc50151 — البند ٧** — شاشة اختبار مراجعة المحفوظ داخل لوحة الحفظ
 * الميسر: سؤالٌ واحدٌ في الوجه، عدّادُ تقدّمٍ ونتيجةٍ حيّة، نصُّ السؤال
 * في بطاقةٍ بارزةٍ **بالخط العثماني المشكَّل** (البند ١-د)، وأربعة
 * خياراتٍ بأرقامٍ هنديةٍ — الضغطة تجيب وتلوّن الصحيحَ أخضرَ الحاوية
 * والخطأَ خطأً فوراً، ثم زرّ «السؤال التالي» — **وزرّ «عرض النتيجة»
 * حُذف** (البند ١-أ vc50154): النتيجة تُعرض لحظياً أثناء الإجابة
 * من عدّاد «الصحيحة»، والإجابةُ الأخيرة تنتقل تلقائياً بعد لمحٍ قصيرٍ
 * فتظهر النتيجة النهائية وحدها عند انتهاء الاختبار — والأسئلة كلها
 * من آيات المستخدم المحفوظة وخياراتها من نصوص المصحف الحقيقية.
 */
@Composable
private fun HifzQuizView(
    type: HifzQuizType,
    questions: List<HifzQuizQuestion>,
    building: Boolean,
    index: Int,
    picked: Int,
    correctCount: Int,
    accent: Color,
    onPick: (Int) -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit,
    onFinish: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    // **البند ١-أ (vc50154)** — حذف زرّ «عرض النتيجة»: آخر إجابةٍ تنتقل
    // تلقائياً بعد لمحٍ قصيرٍ يُبقي تلوينَ الصحيح/الخطأ مرئياً، فتظهر
    // النتيجة النهائية وحدها عند انتهاء الاختبار بلا ضغطةٍ إضافية
    LaunchedEffect(picked, index) {
        if (picked != -1 && questions.isNotEmpty() && index == questions.lastIndex) {
            kotlinx.coroutines.delay(1400)
            onNext()
        }
    }

    when {
        building -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = accent,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "يُبنى الاختبار من المحفوظ…",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
        questions.isEmpty() -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "لا أسئلة بعد",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "علّم آياتٍ محفوظةً من نطاقك المحدد كي تُبنى أسئلةٌ كافية لهذا الأسلوب",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            }
        }
        index >= questions.size -> {
            // الخلاصة — نتيجة الجلسة وإعادتها أو إنهاؤها
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "انتهى الاختبار",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "أجبت صحيحاً عن " + MushafSurahs.arabicDigits(correctCount) +
                            " من " + MushafSurahs.arabicDigits(questions.size) +
                            " — أسلوب «" + type.label + "»",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (correctCount == questions.size) accent else scheme.onSurfaceVariant,
                        fontWeight = if (correctCount == questions.size) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SheetChip(
                            text = "إعادة الاختبار",
                            filled = true,
                            accent = accent,
                            onClick = onRestart,
                        )
                        SheetChip(
                            text = "إنهاء المراجعة",
                            filled = false,
                            accent = accent,
                            onClick = onFinish,
                        )
                    }
                }
            }
        }
        else -> {
            val question = questions[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
            ) {
                // رأس الجلسة — التقدّم والنتيجة الحية
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = "سؤال " + MushafSurahs.arabicDigits(index + 1) +
                            " من " + MushafSurahs.arabicDigits(questions.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "الصحيحة: " + MushafSurahs.arabicDigits(correctCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }
                LinearProgressIndicator(
                    progress = { index.toFloat() / questions.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    color = accent,
                    trackColor = scheme.surfaceVariant,
                )
                Text(
                    text = "الأسلوب: " + type.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 2.dp),
                )
                // نص السؤال — بطاقةٌ بارزةٌ تحفظ النص عن الخيارات،
                // **بالخط العثماني المشكّل** (البند ١-د)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                ) {
                    Text(
                        text = question.prompt,
                        style = NoorUthmani.style(18f),
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    )
                }
                // الخيارات الأربعة — أرقامٌ هنديةٌ وتلوينٌ فوريٌّ للإجابة
                question.options.forEachIndexed { i, option ->
                    val isCorrect = i == question.correctIndex
                    val isPicked = i == picked
                    val answered = picked != -1
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            answered && isCorrect -> scheme.primaryContainer
                            answered && isPicked && !isCorrect -> scheme.errorContainer
                            else -> scheme.onSurface.copy(alpha = 0.05f)
                        },
                        contentColor = when {
                            answered && isCorrect -> scheme.onPrimaryContainer
                            answered && isPicked && !isCorrect -> scheme.onErrorContainer
                            else -> scheme.onSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                answered && isCorrect -> accent
                                answered && isPicked && !isCorrect -> scheme.error
                                else -> scheme.outline.copy(alpha = 0.3f)
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !answered) { onPick(i) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = MushafSurahs.arabicDigits(i + 1) + ".",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (answered && (isCorrect || isPicked)) {
                                    scheme.onSurface.copy(alpha = 0.6f)
                                } else {
                                    accent
                                },
                            )
                            Spacer(Modifier.width(10.dp))
                            // **البند ١-د** — الخيارات نصوصٌ قرآنيةٌ بالخط العثماني
                            Text(
                                text = option,
                                style = NoorUthmani.style(16f),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.weight(1f),
                            )
                            if (answered && isCorrect) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "إجابة صحيحة",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else if (answered && isPicked && !isCorrect) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "إجابة خاطئة",
                                    tint = scheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                // التقدّم للسؤال التالي بعد الإجابة — **وزرّ «عرض النتيجة»
                // حُذف** (البند ١-أ): آخر إجابةٍ تنتقل تلقائياً فتظهر النتيجة
                // النهائية وحدها عند انتهاء الاختبار
                if (picked != -1 && index + 1 < questions.size) {
                    Spacer(Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SheetChip(
                            text = "السؤال التالي",
                            filled = true,
                            accent = accent,
                            onClick = onNext,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/**
 * لوحة اختيار السورة — تنبثق عند الدخول للمصحف بتوجيه المالك: «اول ما
 * اضغط على ايقونه المصحف يظهر لي اختيار السوره يعني قائمه مرتبه بترتيم
 * السور المعتمد» + «عايزها تكون فيها اختيار عرض اجزاء القران».
 *
 * صفّا متابعة القراءة والعلامة أولاً، ثم تبويب السور والأجزاء، وحقل
 * بحثٍ بكلمة واحدة بلا تشكيل يجعل النتائج تعلو القائمتين — كل نتيجة
 * تحمل سورتها ورقم آيتها وضغطة تقفز إلى صفحتها في المصحف.
 */
@Composable
private fun SurahChooserPanel(
    rootSize: IntSize,
    bookmarkSura: Int,
    bookmarkAyah: Int,
    bookmarkPage: Int,
    lastPage: Int,
    /** **البند ٥** — حالات القوائم مرفوعةٌ فتموضع التمرير يُستعاد */
    surahListState: LazyListState,
    juzListState: LazyListState,
    hizbListState: LazyListState,
    searchListState: LazyListState,
    onJump: (Int) -> Unit,
    /** إبراز الآية المطلوبة عند الوصول إلى صفحتها (بلاغ 2026-11-11) */
    onHighlightAyah: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    // فهارس الاختيار — صفحات بداية السور وعدّ آياتها وأول سورة في الأجزاء
    var startPages by remember { mutableStateOf<Map<Int, Int>?>(null) }
    var surahCounts by remember { mutableStateOf<Map<Int, Int>?>(null) }
    var juzFirstSura by remember { mutableStateOf<List<Int>?>(null) }
    LaunchedEffect(Unit) {
        val pages = withContext(Dispatchers.IO) { MushafDb.surahStartPages(context) }
        val counts = withContext(Dispatchers.IO) {
            (1..114).associateWith { MushafDb.surahAyahCount(context, it) }
        }
        val juzSura = withContext(Dispatchers.IO) {
            MushafJuz.START_PAGES.map { MushafDb.firstSurahOnPage(context, it) }
        }
        startPages = pages
        surahCounts = counts
        juzFirstSura = juzSura
    }

    // تبويب القائمة: سور أو أجزاء
    var tab by remember { mutableIntStateOf(0) }

    // البحث الذكي — المحلّل يعرّف نوع الاستعلام تلقائياً (جزء/حزب/آية/
    // سورة/كلمة) — البند ٣ (توجيه المالك 2027-01-01)
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<MushafSearch.Hit>?>(null) }
    var searching by remember { mutableStateOf(false) }
    // السور المطابقة لاسم البحث (alpha63) — وقفزة الآية «مريم ٥٠»
    var surahMatches by remember { mutableStateOf<List<Int>>(emptyList()) }
    var surahJump by remember { mutableStateOf<Pair<Int, Int>?>(null) } // (سورة، آية)
    // **قفزة الجزء/الحزب** (البند ٣) — عنوانٌ وصفيٌّ وصفحةُ القفزة
    var partJump by remember { mutableStateOf<Pair<String, Int>?>(null) }
    // **رسالة السقف الحقيقي** (مواصفة المالك): «إذا كان رقم
    // الآية أكبر من عدد آيات السورة أو أقل من ١: أظهر رسالة واضحة
    // ومفيدة (مثلاً: سورة البقرة تحتوي على 286 آية فقط)» — وتوسَّع
    // الآن لمدى الجزء والحزب واسم السورة غير المعروف (البند ٣)
    var jumpError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isEmpty()) {
            results = null
            searching = false
            surahMatches = emptyList()
            surahJump = null
            partJump = null
            jumpError = null
            return@LaunchedEffect
        }
        searching = true
        jumpError = null
        surahJump = null
        partJump = null
        surahMatches = emptyList()
        results = null
        // المحلّل الذكي — نوع الاستعلام يُعرَّف من صياغته (البند ٣)
        val names = (1..114).map { it to MushafSurahs.name(it) }
        when (val parsed = MushafSearch.parseQuery(q)) {
            is MushafSearch.ParsedQuery.Juz -> {
                if (parsed.number in 1..MushafJuz.COUNT) {
                    val page = MushafJuz.startPage(parsed.number)
                    val sura = juzFirstSura?.getOrNull(parsed.number - 1)
                    val label = "الجزء " + MushafSurahs.arabicDigits(parsed.number) +
                        (sura?.let { " · من سورة ${MushafSurahs.name(it)}" } ?: "")
                    partJump = label to page
                } else {
                    jumpError = "الأجزاء " + MushafSurahs.arabicDigits(MushafJuz.COUNT) +
                        " فقط — اكتب رقماً بين ١ و " + MushafSurahs.arabicDigits(MushafJuz.COUNT)
                }
            }
            is MushafSearch.ParsedQuery.Hizb -> {
                if (parsed.number in 1..MushafHizb.COUNT) {
                    val page = MushafHizb.startPage(parsed.number)
                    val jz = MushafHizb.juzOf(parsed.number)
                    val label = "الحزب " + MushafSurahs.arabicDigits(parsed.number) +
                        " · من الجزء " + MushafSurahs.arabicDigits(jz)
                    partJump = label to page
                } else {
                    jumpError = "الأحزاب " + MushafSurahs.arabicDigits(MushafHizb.COUNT) +
                        " فقط — اكتب رقماً بين ١ و " + MushafSurahs.arabicDigits(MushafHizb.COUNT)
                }
            }
            is MushafSearch.ParsedQuery.AyahJump -> {
                // هدف السورة: رقمٌ مباشر للصيغ الرقمية فاسمٌ فمرادفٌ
                val target = parsed.suraNumber
                    ?: parsed.suraNameQuery.takeIf { it.isNotBlank() }
                        ?.let { MushafSearch.matchingSurahs(it, names).firstOrNull() }
                val maxAyah = surahCounts?.get(target)
                when {
                    parsed.ayah < 1 -> jumpError = "رقم الآية " +
                        MushafSurahs.arabicDigits(1) + " على الأقل — مثال: «النور 50»"
                    target != null && target !in 1..114 -> {
                        jumpError = "رقم السورة بين " + MushafSurahs.arabicDigits(1) + " و " +
                            MushafSurahs.arabicDigits(114)
                    }
                    target == null -> {
                        // **البند ٣** — اسم السورة غير معروف: رسالةٌ واضحة
                        // ومتابعةٌ ببحث الكلمات فلا صفحةً فارغة
                        jumpError = "اسم السورة غير معروف — تأكد من الاسم أو ابحث بكلمةٍ من الآية"
                        results = withContext(Dispatchers.IO) {
                            MushafSearch.search(q, MushafDb.allAyahs(context))
                        }
                    }
                    maxAyah == null -> {
                        // عدد الآيات لم يُحمَّل بعد — بحث نصّيٍّ احتياطي
                        results = withContext(Dispatchers.IO) {
                            MushafSearch.search(q, MushafDb.allAyahs(context))
                        }
                    }
                    parsed.ayah <= maxAyah -> surahJump = target to parsed.ayah
                    else -> jumpError = "سورة " + MushafSurahs.name(target) + " تحتوي على " +
                        MushafSurahs.arabicDigits(maxAyah) + " آية فقط"
                }
            }
            is MushafSearch.ParsedQuery.SurahName -> {
                // السور المطابقة بالاسم ومرادفاته — وبحث الكلمات تحتها
                surahMatches = MushafSearch.matchingSurahs(parsed.query, names)
                results = withContext(Dispatchers.IO) {
                    MushafSearch.search(q, MushafDb.allAyahs(context))
                }
            }
            is MushafSearch.ParsedQuery.Word -> {
                // بحث نصّ الآيات — كلمة واحدة بلا تشكيل كما هو
                results = withContext(Dispatchers.IO) {
                    MushafSearch.search(q, MushafDb.allAyahs(context))
                }
            }
        }
        searching = false
    }

    // قفزة نتيجة بحث — إلى أول صفحة تظهر فيها الآية
    val scope = rememberCoroutineScope()
    fun jumpToHit(hit: MushafSearch.Hit) {
        scope.launch {
            val page = withContext(Dispatchers.IO) {
                MushafDb.pageOfAyah(context, hit.sura, hit.ayah)
            }
            // الآية تُبرز عند وصول القارئ — بلا بحثٍ ثانٍ عنها
            onHighlightAyah(hit.sura, hit.ayah)
            onJump(page)
        }
    }

    BottomSheet(
        rootSize = rootSize,
        // **v2.5.4 — اللوحة بكامل الشاشة** (البند ٢): من أعلى الشاشة حتى
        // آخرها بدل لوحةٍ جزئيةٍ مقطوعةٍ من فوق
        fraction = 1f,
        fullScreen = true,
        onDismiss = onDismiss,
    ) {
        SheetHeader(
            icon = NoorIcons.Mushaf,
            accent = MaterialTheme.colorScheme.primary,
            title = "المصحف",
            subtitle = "اختر سورة أو جزءاً أو حزباً أو ابحث — آية، جزء، حزب، أو كلمة من الآية",
            onClose = onDismiss,
        )

        // متابعة القراءة والعلامة المرجعية — قفزتان سريعتان قبل القائمة
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SheetChip(
                text = "متابعة القراءة · صفحة ${MushafSurahs.arabicDigits(lastPage)}",
                filled = true,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = { onJump(lastPage) },
            )
            if (bookmarkSura > 0) {
                SheetChip(
                    text = "العلامة: ${MushafSurahs.name(bookmarkSura)} ${MushafSurahs.arabicDigits(bookmarkAyah)}",
                    filled = false,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onJump(bookmarkPage) },
                )
            }
        }

        // حقل البحث — كلمة واحدة بلا تشكيل
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = {
                Text(
                    // **البند ٣** — النص المقترح حرفياً من المالك لمواصفة
                    // البحث الذكي الجديد
                    text = "ابحث: سورة، آية (البقرة 60)، جزء، حزب، أو كلمة",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "مسح البحث",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { query = "" },
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )

        // v1.103 — رسالة السقف الحقيقي فوق النتائج مباشرةً
        jumpError?.let { msg ->
            Text(
                text = msg,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }

        // نتائج البحث تعلو القائمتين: قفزة الجزء/الحزب فقفزة الآية ثم
        // السور المطابقة بالاسم ثم آيات الكلمة (البند ٣)
        // **vc50152 — البند ٥**: شرط العرض كان يُغفل «surahJump» فلا
        // تظهر بطاقة قفزة الآية «مريم 50» أبداً رغم سلامة التحليل —
        // أُضيف للشرط فالبطاقة تظهر لحظة نجاح الاستعلام
        when {
            results != null || surahMatches.isNotEmpty() ||
                partJump != null || surahJump != null -> {
                val hits = results ?: emptyList()
                if (hits.isEmpty() && surahMatches.isEmpty() &&
                    partJump == null && surahJump == null
                ) {
                    Text(
                        text = "لا نتائج — جرّب اسم سورة، أو كلمة من الآية " +
                            "بلا تشكيل، أو «اسم السورة ورقم الآية» مثل: البقرة ٢٥٥",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 4.dp),
                    ) {
                        // ===== بطاقة قفزة الجزء/الحزب — «الجزء ٢٥» أو «الحزب ٦» =====
                        val part = partJump
                        if (part != null) {
                            val (partLabel, partPage) = part
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .clickable { onJump(partPage) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        // أيقونة المصحف — علامة قفزة الجزء/الحزب
                                        Icon(
                                            imageVector = NoorIcons.Mushaf,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = partLabel,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = "اضغط لفتح الصفحة " +
                                                MushafSurahs.arabicDigits(partPage),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        // ===== بطاقة قفزة الآية — الآية ٥٠ من سورة مريم =====
                        val jump = surahJump
                        if (jump != null) {
                            val (jumpSura, jumpAyah) = jump
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .clickable {
                                        scope.launch {
                                            val page = withContext(Dispatchers.IO) {
                                                MushafDb.pageOfAyah(context, jumpSura, jumpAyah)
                                            }
                                            // **القفزة تُبرز الآية نفسها** — بلاغ
                                            // المالك 2026-11-11: «البحث يوديه الى
                                            // سوره الاعراف الايه ٦٠» فلا يُترك
                                            // القارئ يبحث عنها في الصفحة
                                            onHighlightAyah(jumpSura, jumpAyah)
                                            onJump(page)
                                        }
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = MushafSurahs.arabicDigits(jumpAyah),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "سورة ${MushafSurahs.name(jumpSura)} — الآية " +
                                                MushafSurahs.arabicDigits(jumpAyah),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = "اضغط لفتح صفحة الآية",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        // ===== السور المطابقة بالاسم — كلمةً أو عدة كلمات =====
                        if (surahMatches.isNotEmpty()) {
                            Text(
                                text = "السور المطابقة",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                            )
                        }
                        LazyColumn(
                            state = searchListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = LIST_BOTTOM_CLEAR),
                        ) {
                            items(surahMatches) { sura ->
                                SurahRow(
                                    sura = sura,
                                    title = MushafSurahs.name(sura),
                                    detail = "سورة رقم ${MushafSurahs.arabicDigits(sura)}",
                                    accent = MaterialTheme.colorScheme.primary,
                                    onClick = {
                                        // الصفحة غير المحمّلة بعد — أولها من السورة
                                        val start = startPages?.get(sura)
                                        if (start != null) onJump(start)
                                    },
                                )
                            }
                            if (hits.isNotEmpty()) {
                                item {
                                    Text(
                                        text = if (hits.size >= 200) {
                                            "أول ٢٠٠ نتيجة — حدد بحثك بكلمة أدق"
                                        } else {
                                            "آيات تحمل الكلمة: ${MushafSurahs.arabicDigits(hits.size)}"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                    )
                                }
                            }
                            items(hits) { hit ->
                                SearchHitRow(hit = hit, accent = MaterialTheme.colorScheme.primary) {
                                    jumpToHit(hit)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                // تبويب السور والأجزاء + القائمة
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    SegmentedTab(
                        text = "السور",
                        selected = tab == 0,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { tab = 0 },
                    )
                    SegmentedTab(
                        text = "أجزاء القرآن",
                        selected = tab == 1,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { tab = 1 },
                    )
                    // **v2.1.9 — تبويب الأحزاب** بجانب الأجزاء
                    SegmentedTab(
                        text = "الأحزاب",
                        selected = tab == 2,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { tab = 2 },
                    )
                }

                val pages = startPages
                val juzSura = juzFirstSura
                if (pages == null || juzSura == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                        )
                    }
                } else if (tab == 0) {
                    // السور ال١١٤ بترتيبها المعتمد
                    val counts = surahCounts
                    LazyColumn(
                        state = surahListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = LIST_BOTTOM_CLEAR),
                    ) {
                        items((1..114).toList()) { sura ->
                            val start = pages[sura] ?: 1
                            val count = counts?.get(sura) ?: 0
                            SurahRow(
                                sura = sura,
                                title = MushafSurahs.name(sura),
                                detail = "${MushafSurahs.arabicDigits(count)} آية · الصفحة ${MushafSurahs.arabicDigits(start)}",
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = { onJump(start) },
                            )
                        }
                    }
                } else if (tab == 1) {
                    // الأجزاء الثلاثون من المصحف المدني
                    LazyColumn(
                        state = juzListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = LIST_BOTTOM_CLEAR),
                    ) {
                        items((1..MushafJuz.COUNT).toList()) { juz ->
                            val start = MushafJuz.startPage(juz)
                            val sura = juzSura.getOrNull(juz - 1) ?: 1
                            SurahRow(
                                sura = juz,
                                title = "الجزء ${MushafSurahs.arabicDigits(juz)}",
                                detail = "من سورة ${MushafSurahs.name(sura)} · الصفحة ${MushafSurahs.arabicDigits(start)}",
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = { onJump(start) },
                            )
                        }
                    }
                } else {
                    // **v2.1.9 — الأحزاب الستون** بجانب الأجزاء (بلاغ المالك)
                    LazyColumn(
                        state = hizbListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = LIST_BOTTOM_CLEAR),
                    ) {
                        items((1..MushafHizb.COUNT).toList()) { hizb ->
                            val start = MushafHizb.startPage(hizb)
                            val jz = MushafHizb.juzOf(hizb)
                            SurahRow(
                                sura = hizb,
                                title = "الحزب ${MushafSurahs.arabicDigits(hizb)}",
                                detail = "من الجزء ${MushafSurahs.arabicDigits(jz)} · الصفحة ${MushafSurahs.arabicDigits(start)}",
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = { onJump(start) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** سطر نتيجة بحث — «سورة X · آية N» ونص الآية وضغطة تقفز لصفحتها */
@Composable
private fun SearchHitRow(
    hit: MushafSearch.Hit,
    accent: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Text(
                text = "سورة ${MushafSurahs.name(hit.sura)} · آية ${MushafSurahs.arabicDigits(hit.ayah)}",
                color = accent,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Text(
            // v2.3.0 — النص العثماني **الخام** بخط المصحف نفسه (توجيه المالك:
            // «إصلاح تقطيع الحروف وفساد التشكيل في نتائج البحث داخل شاشة
            // المصحف» + «استخدم خطًا عثمانيًا متوافقًا مع النص مع تفعيل
            // خصائص OpenType») — kfgqpc_hafs_uthmanic_script يحمل كل
            // العلامات العثمانية فالحروف متصلة والتشكيل في مواضعه
            // دون أي تحويل، وارتفاع السطر مُرحبٌ فلا يُقص تشكيلٌ ولا مد،
            // والبحث نفسه يبقى على النص العثماني الكامل
            text = hit.text,
            color = MaterialTheme.colorScheme.onSurface,
            style = NoorUthmani.style(15f, 2.0f),
            maxLines = 2,
            modifier = Modifier.padding(top = 5.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(0.5.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        )
    }
}

/** سطر قائمة السور والأجزاء — مربع رقم وعنوان وتفصيل الصفحة */
@Composable
private fun SurahRow(
    sura: Int,
    title: String,
    detail: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // مربع الرقم مائل الزوايا — يلفت كعلامة الموضع في الصفحات
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = MushafSurahs.arabicDigits(sura),
                color = accent,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
    }
}

/** رأس أي لوحة مصحف — أيقونة وعنوان وسطر تفصيل وإكس أعلى اليمين */
@Composable
private fun SheetHeader(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // الإكس أعلى يمين اللوحة — أول العناصر في RTL يظهر يميناً
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "إغلاق",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier
                .padding(start = 12.dp)
                .size(22.dp),
        )
        Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** رقاقة زر صغيرة في لوحات المصحف — filled يبرزها بلون الثيم */
@Composable
private fun SheetChip(
    text: String,
    filled: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (filled) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** تبويب مقسوم — السور/الأجزاء في لوحة الاختيار */
@Composable
private fun SegmentedTab(
    text: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/**
 * اللوحة الصاعدة الموحدة لكل نوافذ المصحف — عاتم وصعود نابض من الأسفل
 * ومقبض سحب، والمحتوى يمرَّر إليها كي تشترك اللوحات في عين الصعود.
 *
 * **v2.5.4 — وضع الشاشة الكاملة** (توجيه المالك 2027-01-01 البند ٢:
 * «افتح صفحة اختيار السورة بكامل الشاشة/من أعلى الشاشة حتى آخرها بدل
 * كونها Bottom Sheet جزئي مقطوع من فوق») — اللوحة تغطي الشاشة كاملة
 * من أولها فوق إلى آخرها تحت بلا زواياٍ علويةٍ ولا مقبض سحب، وتحترم
 * شريط الحالة والثقب بكحوةٍ علويةٍ آمنة، وأما زوالُ آخر عنصرٍ عن
 * شريط التنقل فيحضَر داخل القوائم نفسها (LIST_BOTTOM_CLEAR = ارتفاع
 * الشريط + ٣px) فلا يلتصق آخر عنصرٍ بالشريط مع بقاء شفافيته كما هي.
 */
@Composable
private fun BottomSheet(
    rootSize: IntSize,
    fraction: Float,
    onDismiss: () -> Unit,
    /** **v2.5.0 — حجز منطقة شريط التنقل أسفل اللوحة** (true لقائمة السور) */
    clearNavBar: Boolean = true,
    /** **v2.5.4 — اللوحة بكامل الشاشة** (البند ٢ — قائمة اختيار السورة) */
    fullScreen: Boolean = false,
    /** **vc50152 — البند ٧**: نطاق Column كي تستخدم اللوحات weight(1f)
     * على مساحتها المرنة — قوائمها واختباراتها تُقاس بباقي الارتفاع
     * المضمون فلا تُدفع خارج اللوحة ولا تُقص (كانت fillMaxSize بلا
     * وزنٍ تُقاس صفراً حين تمتد ما قبلها في لوحةٍ ثابتة الارتفاع) */
    content: @Composable ColumnScope.() -> Unit,
) {
    // صعود اللوحة — نابض هادئ من أسفل الشاشة
    val slide = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        slide.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 420f))
    }
    val density = LocalDensity.current
    val cardH = if (fullScreen) {
        // **البند ٢** — من أعلى الشاشة حتى آخرها بلا سقفٍ ولا أرضية
        rootSize.height.toFloat()
    } else {
        (rootSize.height * fraction)
            .coerceAtLeast(320f)
            .coerceAtMost(rootSize.height - with(density) { 90.dp.roundToPx() }.toFloat())
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // العاتم — ضغطة تقفل. **بلاغ المالك 2026-11-13: «شريط التنقل عند
        // قائمه اختيار السوره الشريط اسفله يظهر بلون اسود فبتالي شكل
        // الشريط يكون متغيير و لونه غير معتاد»** — فالعاتم لا يلمس منطقة
        // شريط التنقل الزجاجي إطلاقاً: يخفت تدرّجاً قبل حدها الأعلى
        // ([NAV_BAR_CLEAR]) كي يواصل الزجاج لمحةَ محتواه الفاتح غير
        // المعتّم فيبقى على شكله ولونه المعتادين، والضغطة تغلق على
        // الصفحة كلها كما هي
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val scrimAlpha = 0.55f * slide.value.coerceIn(0f, 1f)
                    val endY = (size.height - NAV_BAR_CLEAR.toPx()).coerceAtLeast(0f)
                    if (endY > 0f && scrimAlpha > 0f) {
                        val fade = 28.dp.toPx()
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = scrimAlpha),
                                ((endY - fade) / endY).coerceIn(0f, 1f) to
                                    Color.Black.copy(alpha = scrimAlpha),
                                1f to Color.Black.copy(alpha = 0f),
                                startY = 0f,
                                endY = endY,
                            ),
                        )
                    }
                }
                .clickable(onClick = onDismiss),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                // **v2.5.0 — القائمة تمتد إلى حافة الشاشة السفلى**: بلا
                // رفعٍ فوق الشريط — المحتوى نفسه يحجز منطقة الشريط بحشوةٍ
                // سفليةٍ كافية (Spacer: ارتفاع الشريط + هامش) فآخر سورةٍ
                // أو آخر خيارٍ يظل مضموناً فوق الشريط لا مخفياً تحته
                .height(with(density) { cardH.toDp() })
                .graphicsLayer { translationY = (1f - slide.value) * cardH }
                // v2.3.0 — إزالة ظل اللوحة (توجيه المالك: «أزل الظل/الهالة
                // السوداء أو الرمادية المحيطة بالشريط التنقل التي تظهر فقط
                // عند فتح صفحه المصحف») — حافة اللوحة السفلية تجلس على
                // منطقة شريط التنقل فكان ظلُّها ١٨dp يهبط حوله هالةً
                // رماديةً لا تظهر إلا هنا؛ اللوحة بقيت بجسمها الزجاجي
                // وزواياها العليا المدوّرة بلا أي ظل
                .clip(
                    RoundedCornerShape(
                        topStart = if (fullScreen) 0.dp else 26.dp,
                        topEnd = if (fullScreen) 0.dp else 26.dp,
                    ),
                )
                .background(MaterialTheme.colorScheme.surface)
                .clickable(enabled = false) { }
                // **البند ٢ — الشاشة الكاملة تحت شريط الحالة**: محتوى اللوحة
                // يبدأ تحت شريط الحالة والثقب (Safe Insets) وجسمُ اللوحة
                // نفسه يمتد تحت الجهازين فلا يُقص ولا يتغطى الإطار —
                // واللوحات الجزئية كما كانت بلا حشوةٍ علوية
                .windowInsetsPadding(
                    if (fullScreen) {
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
                    } else {
                        WindowInsets(0, 0, 0, 0)
                    },
                ),
        ) {
            // مقبض السحب — للشاشة الكاملة لا مقبضٍ فاللوحة صفحةٌ كاملة
            if (!fullScreen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp)
                        .size(width = 44.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)),
                )
            }
            if (clearNavBar) {
                // **vc50150 — البند ٢: علاج التراكب أعلى لوحة السور**: كان
                // المحتوى مغلَّفاً في Box فتراكبت عناصره كلها فوق بعضها
                // (زر متابعة القراءة وحقل البحث والتبويبات وأول عنصرٍ في
                // القائمة على المساحة نفسها) — الغلاف الآن Column فيتتابع
                // العناصر رأسياً كلٌّ في مساحته، والعمود مرجَّحٌ فلا يبتلع
                // مساحةَ ما بعده (كانت LazyColumn بfillMaxSize تبتلع كل
                // الباقي) — **البند ٣**: الفراغ السفلي الثابت أُزيل
                // كلياً (كان ١٧٢dp زائداً عن الحاجة) وصار الزوالُ في
                // contentPadding القوائم نفسها: آخر عنصرٍ يقف فوق شريط
                // التنقل بفراغ = ارتفاع الشريط + ٣px (NAV_BAR_CLEAR + 3.dp)
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    content()
                }
            } else {
                // **vc50152 — البند ٧** — نفس الغلاف المرجّح بلا شرط:
                // محتوى اللوحة يُقاس بباقي الارتفاع المضمون دومًا
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    content()
                }
            }
        }
    }
}

/**
 * مشغّل التلاوة الذكي — توجيه المالك: «امكانيه تحديد عده ايات مع بعض
 * لتشغيلها» — آية وراء آية حتى آخر المُدى المختار، وواحد فقط في آن،
 * ويقف مع مغادرة المصحف أو الضغطة على زر الإيقاف — وفي الحفظ الميسر
 * يدور على المُدى من جديد حتى يقف المستخدم (loop).
 *
 * **الذكاء الجديد** (بلاغ المالك ٢٠٢٦-١١-١٢: نظام تحميلٍ وتشغيلٍ
 * وتخزينٍ ذكيٍّ للآيات):
 * • **التنزيل والتحضير في الخلفية** — محرك Media3 ExoPlayer واحدٌ
 *   على خيط الواجهة، وكل تنزيلٍ وتجهيزٍ للملفات في الخلفية؛ وقائمة
 *   تشغيلٍ تُضاف إليها الآيات الجاهزة تدريجياً كي يدير المحرك الانتقال
 *   بينها دون ربط مشغّلات MediaPlayer يدوياً.
 * • **الضغطة تُشغّل فوراً** — لا حوارَ تنزيلٍ ولا انتظارَ سورةٍ
 *   كاملة: الآية المطلوبة وحدها تُنزَّل إن غابت ([AyahAudioCache.ensureAyah]
 *   برابطها من قاعدة القارئ المحلية) وتُحفَظ بالجهاز، وطلبُها التالي
 *   يعود **لحظياً من الذاكرة بلا إنترنت**.
 * • **التحميل المسبق** — أثناء سماع الآية تُجلَب تاليتها للذاكرة
 *   (نافذة [AyahAudioCache.PRELOAD_AHEAD]) وتُحضَّر مسبقاً وتُضاف
 *   إلى قائمة ExoPlayer لتبدأ تلقائياً عند نهاية سابقتها، وإن تأخر تحضيرُ
 *   تالٍ فالمتابعة تُبدأه فور جاهزيته.
 * • **مزامنة الآية النشطة لحظياً** — [activeAyah] تُحدَّث كل ١٠٠
 *   مللي: مع قاعدة التوقيتات [AyahTimings] يُحسب الموضع من مرساة
 *   بداية الآية زائد موضع المشغّل فيها فتُحدَّد الآية النشطة قبل
 *   نهاية ملفها، وبغياب القاعدة تُحدَّث من انتقال المسارات وهي أدق
 *   ساعةٍ — وفي الحالين بلا قراءةِ قاعدةٍ ولا تخصيصِ كائنات.
 * • **الفشل مهذب** — آيةٌ تالفةٌ تُتخطى والتسلسل يكمل، وثلاثٌ
 *   متتالية تقف برسالةٍ واضحة بدل حلقةٍ صامتة.
 */
/**
 * المحرك العام للتلاوة — v1.83 جعله عاماً لخدمة الإشعار التفاعلي
 * [com.sawan4art.noor.audio.QuranAudioService] التي تعكس حالته وتحمل
 * أزرارها إليه، وبقي المحرك وحده مالكَ الصوت بلا مصدرَين للحقيقة.
 */
object MushafPlayer {

    data class Track(val sura: Int, val ayah: Int)

    data class State(
        val playing: Boolean = false,
        val loading: Boolean = false,
        val track: Track? = null,
        val error: String = "",
        // v2.4.0 — هل الصوت يُبثّ الآن إلى شاشة كرومكاست؟ (حزمة البث)
        val casting: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state
    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing
    private val _activeAyah = MutableStateFlow<Track?>(null)
    val activeAyah: StateFlow<Track?> = _activeAyah

    private const val PREPARE_ERROR = "تعذّر تجهيز صوت التلاوة — تحقق من الاتصال ثم أعد المحاولة"
    private const val CORRUPT_ERROR = "تعذّر تشغيل التلاوة — أعد تنزيل صوت السورة من قسم «أصوات الشيوخ»"
    private const val MAX_CONSECUTIVE_ERRORS = 3

    @Volatile private var queue: List<Track> = emptyList()
    @Volatile private var playingIndex = 0
    @Volatile private var loop = false
    @Volatile private var reciterId = ""
    private var appContext: Context? = null
    val currentReciterId: String get() = reciterId
    @Volatile private var paused = false
    @Volatile private var generation = 0L
    @Volatile private var consecutiveErrors = 0
    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var engine: androidx.media3.exoplayer.ExoPlayer? = null
    private val queuedIndices = mutableSetOf<Int>()
    private val retryCounts = mutableMapOf<Int, Int>()

    // ===== إدارة التركيز الصوتي اليدوية — بلا Ducking (توجيه المالك
    // 2027-01-01: «لا تقلل الصوت بسبب Audio Focus/Ducking إلا عند الضرورة»)
    // فقدانٌ كلي (مشغّل آخر) → إيقاف؛ خسارة انتقالية (مكالمة) → إيقافٌ
    // مؤقتٌ واستئنافٌ آلي؛ ding عابر → يُتجاهَل فتبقى التلاوة بكامل الصوت
    private var focusHeld = false
    private var focusPaused = false
    private var focusRequest: android.media.AudioFocusRequest? = null

    private fun audioManager(): android.media.AudioManager? =
        appContext?.getSystemService(android.content.Context.AUDIO_SERVICE)
            as? android.media.AudioManager

    private fun handleFocusChange(focusChange: Int) {
        when (focusChange) {
            android.media.AudioManager.AUDIOFOCUS_LOSS -> {
                focusPaused = false
                stop()
            }
            android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (engine?.isPlaying == true) {
                    focusPaused = true
                    pause()
                }
            }
            android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // **بلا خفض** — التلاوة تكمل بكامل مستواها (التوجيه أعلاه)
            }
            android.media.AudioManager.AUDIOFOCUS_GAIN -> {
                if (focusPaused) {
                    focusPaused = false
                    resume()
                }
            }
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager() ?: return
        val listener = android.media.AudioManager.OnAudioFocusChangeListener {
            handleFocusChange(it)
        }
        focusHeld = if (android.os.Build.VERSION.SDK_INT >= 26) {
            val req = focusRequest ?: android.media.AudioFocusRequest.Builder(
                android.media.AudioManager.AUDIOFOCUS_GAIN,
            )
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                .setOnAudioFocusChangeListener(listener)
                .build()
                .also { focusRequest = it }
            am.requestAudioFocus(req) == android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                listener,
                android.media.AudioManager.STREAM_MUSIC,
                android.media.AudioManager.AUDIOFOCUS_GAIN,
            ) == android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager() ?: return
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
        focusRequest = null
        focusHeld = false
        focusPaused = false
    }

    /** محرك Media3 واحد على خيط الواجهة؛ يتولى قوائم التشغيل والانتقال الآمن بين ملفات الآيات. */
    private fun player(context: Context): androidx.media3.exoplayer.ExoPlayer {
        engine?.let { return it }
        return androidx.media3.exoplayer.ExoPlayer.Builder(context.applicationContext).build().also { exo ->
            exo.setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                // **بلا إدارة تركيزٍ آلية** (توجيه المالك 2027-01-01: «لا تقلل
                // الصوت بسبب Audio Focus/Ducking إلا عند الضرورة») — Media3
                // الافتراضي يخفض الصوت إلى ~٠٫٢ عند ding إشعارٍ عابر؛ التركيز
                // يُدار يدوياً أدناه: إيقافٌ عند الضرورة الكلية فقط وبلا أي Ducking
                false,
            )
            exo.setHandleAudioBecomingNoisy(true)
            // **أعلى مستوى صوت** (توجيه المالك: أصوات القراء على Max Volume)
            // — كامل كسب المحرك، وبلا تطبيعٍ أو خفضٍ قصديٍّ من التطبيق
            exo.volume = 1f
            exo.addListener(object : androidx.media3.common.Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (exo !== engine || !isCurrentMediaGeneration(exo) || exo.isPlaying != isPlaying) return
                    _playing.value = isPlaying
                    _state.value = _state.value.copy(playing = isPlaying, loading = false)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (exo !== engine || !isCurrentMediaGeneration(exo) || exo.playbackState != playbackState) return
                    when (playbackState) {
                        androidx.media3.common.Player.STATE_BUFFERING -> {
                            if (_state.value.track != null) {
                                _state.value = _state.value.copy(loading = true, playing = false)
                                _playing.value = false
                            }
                        }
                        androidx.media3.common.Player.STATE_READY -> {
                            _state.value = _state.value.copy(loading = false, playing = exo.isPlaying)
                            _playing.value = exo.isPlaying
                        }
                        androidx.media3.common.Player.STATE_ENDED -> handleEnded(generation)
                    }
                }

                override fun onMediaItemTransition(
                    mediaItem: androidx.media3.common.MediaItem?,
                    reason: Int,
                ) {
                    val mediaId = mediaItem?.mediaId ?: return
                    val mediaGeneration = mediaId.substringBefore(':').toLongOrNull() ?: return
                    val index = mediaId.substringAfter(':').toIntOrNull() ?: return
                    if (exo !== engine || mediaGeneration != generation || index !in queue.indices) return
                    playingIndex = index
                    _activeAyah.value = queue[index]
                    _state.value = State(
                        playing = exo.isPlaying,
                        loading = exo.playbackState == androidx.media3.common.Player.STATE_BUFFERING,
                        track = queue[index],
                    )
                    _playing.value = exo.isPlaying
                    refreshProtection()
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    // Media3 يستدعي onPlayerError قبل انتقال حالة المشغل إلى IDLE؛
                    // فحص STATE_IDLE هنا كان يُسقط الخطأ الحقيقي أحياناً ويترك الجلسة معلّقة.
                    if (exo !== engine || !isCurrentMediaGeneration(exo)) return
                    // طباعة الخطأ في Logcat كما يوجه المالك — بلا كتمٍ
                    android.util.Log.w(
                        "MushafPlayer",
                        "Media3 onPlayerError code=${error.errorCode} name=${error.errorCodeName}",
                        error,
                    )
                    com.sawan4art.noor.util.CrashLog.breadcrumb(
                        "Media3 playback error code=${error.errorCode} name=${error.errorCodeName} " +
                            "cause=${error.cause?.javaClass?.simpleName} message=${error.message}",
                    )
                    handlePlaybackError(generation)
                }
            })
            engine = exo
        }
    }

    fun play(context: Context, reciterId: String, sura: Int, ayahs: List<Int>, loop: Boolean = false) {
        val tracks = ayahs.filter { it >= 1 }.distinct().map { Track(sura, it) }
        if (tracks.isEmpty()) return
        // **v2.4.0 — الهاتف مرتبطٌ بشاشة كرومكاست** (حزمة البث): أي
        // تلاوةٍ جديدةٍ تذهب للشاشة الكبيرة لا للمحرك المحلي — «الهاتف
        // حرّ والتلفزيون شغال»، والمرآة تحدّث الإشعار وشاشة المصحف
        if (casting) {
            NoorCast.replaceQueue(reciterId, sura, tracks.map { it.ayah }, loop)
            return
        }
        val ctx = context.applicationContext
        val gen: Long
        synchronized(lock) {
            stopInternal()
            appContext = ctx
            this.reciterId = reciterId
            queue = tracks
            playingIndex = 0
            this.loop = loop
            paused = false
            consecutiveErrors = 0
            retryCounts.clear()
            queuedIndices.clear()
            gen = generation
            _state.value = State(loading = true, track = tracks.first())
            _activeAyah.value = tracks.first()
            player(ctx)
            requestAudioFocus()
            scope.launch { runCatching { AyahTimings.suraTimings(ctx, sura) } }
            scope.launch { loadAndPlay(0, gen) }
            startTicker(gen)
            AyahAudioCache.preload(ctx, reciterId, sura, tracks.drop(1).take(AyahAudioCache.PRELOAD_AHEAD).map { it.ayah })
            com.sawan4art.noor.audio.QuranAudioService.start(ctx)
        }
    }

    fun stop() {
        val ctx = appContext
        synchronized(lock) {
            // **v2.4.0 — الإيقاف أثناء البث** ينهي جلسة التلفزيون نفسها
            // (المستقبِل يصمت) ويُنظّف الحالة المحلية معها — بلا صوتٍ
            // مزدوجٍ وبلا جلسةٍ يتيمة
            if (casting) NoorCast.stopCasting()
            stopInternal()
        }
        ctx?.let { com.sawan4art.noor.audio.QuranAudioService.stop(it) }
    }

    /**
     * إيقاف صادر من خدمة الإشعار نفسها؛ لا يعيد إرسال ACTION_STOP
     * للخدمة، لتجنّب حلقة استدعاء stop() بين المحرك والخدمة.
     */
    fun stopFromService() {
        synchronized(lock) {
            if (casting) NoorCast.stopCasting()
            stopInternal()
        }
    }

    /**
     * **v2.4.0 — الآية التالية/السابقة** — على شاشة التلفزيون إن كان
     * البث جاريًا (المطلوب: «تحكم بسيط من الهاتف: تشغيل/إيقاف/التالي/
     * السابق») وإلا على المحرك المحلي. تُستدعى من شريط البث بالمصحف
     * ومن إشعار التلاوة.
     */
    fun next(): Boolean {
        synchronized(lock) {
            if (casting) return NoorCast.next()
            if (queue.isEmpty()) return false
            val next = nextIndexOf(playingIndex) ?: return false
            val gen = generation
            scope.launch { loadAndPlay(next, gen) }
            return true
        }
    }

    fun previous(): Boolean {
        synchronized(lock) {
            if (casting) return NoorCast.previous()
            if (queue.isEmpty()) return false
            val prev = (playingIndex - 1).coerceAtLeast(0)
            if (prev == playingIndex) return false
            val gen = generation
            scope.launch { loadAndPlay(prev, gen) }
            return true
        }
    }

    // ============ v2.4.0 — مرآة بث كرومكاست ([NoorCast]) ============
    // أثناء البث يبقى هذا المحرك مالكَ القائمة والحالة كما يقول مبدأ
    // «المرآة لا المالك»، و[NoorCast] يُلقي حالة المستقبِل في التدفقات
    // نفسها فتستمر شاشة المصحف وعرض التلفاز السلكي وإشعار التلاوة
    // تعمل من غير سطرٍ واحدٍ يتغير فيها.

    /** بيانات تلاوةٍ محليةٍ جاريةٍ يمكن نقلُها للتلفزيون لحظة الربط */
    data class CastTakeover(
        val reciterId: String,
        val sura: Int,
        val ayahs: List<Int>,
        val loop: Boolean,
    )

    /** هل جلسة بثٍ قائمةٌ الآن؟ — يملكه [NoorCast] وحده التغيير */
    @Volatile internal var casting: Boolean = false

    /** تلاوةٌ محليةٌ تعمل الآن — تُنقل للتلفزيون تلقائيًا عند الربط */
    fun castTakeoverCandidate(): CastTakeover? {
        synchronized(lock) {
            if (casting || queue.isEmpty() || !_playing.value) return null
            val sura = queue.first().sura
            return CastTakeover(reciterId, sura, queue.map { it.ayah }.distinct(), loop)
        }
    }

    /** بداية البث — **إيقاف المحرك المحلي** (المطلوب: «أوقف/اكتم صوت
     *  ExoPlayer المحلي أثناء البث لمنع الصوت المزدوج») مع حفظ القائمة
     *  مرنومةً لاستئنافها عند انتهاء الجلسة، ووضع الحالة في وضع المرآة */
    fun beginCastMirror(reciterId: String, sura: Int, tracks: List<Track>, loop: Boolean) {
        synchronized(lock) {
            casting = true
            this.reciterId = reciterId
            queue = tracks
            playingIndex = 0
            this.loop = loop
            paused = false
            runCatching { engine?.pause() }
            _playing.value = false
            _activeAyah.value = tracks.firstOrNull()
            _state.value = State(loading = true, track = tracks.firstOrNull(), casting = true)
        }
        Log.i("MushafPlayer", "بدأ وضع البث: ${tracks.size} آية — سورة $sura")
    }

    /** تحديث المرآة من حالة المستقبِل — آيةٌ حيّةٌ وتشغيلٌ وتحميل */
    fun updateCastMirror(playing: Boolean, loading: Boolean, track: Track?, activeAyah: Track?) {
        if (!casting) return
        if (track != null) _activeAyah.value = activeAyah ?: track
        _playing.value = playing
        _state.value = _state.value.copy(
            playing = playing,
            loading = loading,
            track = track ?: _state.value.track,
            casting = true,
            error = "",
        )
    }

    /**
     * نهاية البث — إن كانت النهاية بطلب المستخدم (زر إنهاء) يبقى
     * الصوت ساكتًا، وإن كانت انقطاعًا خارجيًا يستأنف المحرك المحلي
     * من مكانه (المطلوب: «استئنفه عند انتهاء/قطع جلسة البث»).
     */
    fun endCastMirror(resumeLocal: Boolean) {
        synchronized(lock) {
            if (!casting) return
            casting = false
            if (resumeLocal && queue.isNotEmpty()) {
                paused = false
                runCatching { engine?.play() }
                val exo = engine
                _playing.value = exo?.isPlaying == true
                _state.value = State(
                    playing = _playing.value,
                    loading = exo?.playbackState == androidx.media3.common.Player.STATE_BUFFERING,
                    track = _activeAyah.value,
                )
                Log.i("MushafPlayer", "انتهى البث — استئناف التلاوة المحلية")
            } else {
                paused = false
                _playing.value = false
                _state.value = State()
                Log.i("MushafPlayer", "انتهى البث — بلا استئناف محلي")
            }
        }
    }

    fun pause() {
        synchronized(lock) {
            paused = true
            if (casting) {
                // بثٌ جارٍ — الأمر للتلفزيون لا للمحرك المحلي (v2.4.0)
                NoorCast.remotePause()
                _playing.value = false
                _state.value = _state.value.copy(playing = false)
                return
            }
            engine?.pause()
            _playing.value = false
            _state.value = _state.value.copy(playing = false)
        }
    }

    fun resume() {
        synchronized(lock) {
            paused = false
            if (casting) {
                NoorCast.remotePlay()
                _state.value = _state.value.copy(playing = true, loading = false)
                _playing.value = true
                return
            }
            engine?.play()
            requestAudioFocus()
            _playing.value = engine?.isPlaying == true
            _state.value = _state.value.copy(
                playing = engine?.isPlaying == true,
                loading = engine?.playbackState == androidx.media3.common.Player.STATE_BUFFERING,
            )
        }
    }

    private fun stopInternal() {
        // إبطال callbacks وعمليات التحميل القديمة أولاً قبل لمس المشغل.
        generation++
        // محرك Media3 واحد طوال عمر عملية التطبيق. نوقفه ونفرغ عنصره الحالي
        // دون release؛ التشغيل التالي يضع MediaItem جديداً ثم prepare() من جديد.
        // هذا يمنع تراكم/تداخل جلسات المشغل عند التكرار أو تبديل القارئ.
        // عقد المالك 2026-12-15: لا release بعد انتهاء الآية أو السورة
        // ولا عند تبديل القارئ أو تكرار التشغيل إطلاقاً — المثيل الواحد
        // يُعاد استعماله ولا يُنشأ الجديد إلا حين يغيب المحرك أصلًا.
        runCatching {
            engine?.pause()
            engine?.clearMediaItems()
        }
        queue = emptyList()
        playingIndex = 0
        loop = false
        paused = false
        queuedIndices.clear()
        retryCounts.clear()
        consecutiveErrors = 0
        _playing.value = false
        _state.value = State()
        _activeAyah.value = null
        AyahAudioCache.protectedPaths = emptySet()
        abandonAudioFocus()
    }

    /** معرّف المسار يحمل جيل التشغيل؛ يمنع callbacks القديمة من التأثير على قارئ جديد. */
    private fun isCurrentMediaGeneration(exo: androidx.media3.exoplayer.ExoPlayer): Boolean =
        exo.currentMediaItem?.mediaId?.substringBefore(':')?.toLongOrNull() == generation

    private fun item(index: Int, path: String, gen: Long): androidx.media3.common.MediaItem =
        androidx.media3.common.MediaItem.Builder()
            .setMediaId("$gen:$index")
            .setUri(android.net.Uri.fromFile(java.io.File(path)))
            .build()

    /** تجهيز الملف محلياً ثم تشغيله؛ كل تنزيل وقراءة ملفات خارج خيط الواجهة. */
    private suspend fun loadAndPlay(index: Int, gen: Long) {
        val ctx = appContext ?: return
        val track = queue.getOrNull(index) ?: return
        if (gen != generation) return
        playingIndex = index
        _activeAyah.value = track
        _state.value = State(loading = true, track = track)
        _playing.value = false
        val path = withContext(Dispatchers.IO) {
            AyahAudioCache.ensureAyah(ctx, reciterId, track.sura, track.ayah)
        }
        if (gen != generation) return
        if (path.isNullOrBlank()) {
            onPrepareFailed(gen, index)
            return
        }
        val exo = player(ctx)
        // عقد المالك (إصلاح توقف الصوت بعد أول تشغيل): حين تكون كل آيات
        // المُدى حاضرةً على الجهاز — تكرارُ جلسةٍ سابقة أو تشغيلٌ بعد
        // اكتمال التحضير المسبق — تُبنى قائمة التشغيل كاملةً بـsetMediaItems
        // بترتيب الآيات ثم prepare() ثم playWhenReady=true، فيدير Media3
        // الانتقال بين الملفات بنفسه بلا تحميلٍ بين الآية وأختها.
        val allPaths = if (gen == generation) {
            withContext(Dispatchers.IO) {
                queue.map { QuranAudioLibrary.localAyahPath(ctx, reciterId, it.sura, it.ayah) }
            }
        } else null
        if (gen == generation && allPaths != null && allPaths.all { it != null }) {
            queuedIndices.clear()
            queuedIndices += queue.indices
            exo.setMediaItems(
                queue.mapIndexed { i, _ -> item(i, allPaths[i]!!, gen) },
                index,
                0L,
            )
            exo.prepare()
            if (!paused) exo.playWhenReady = true
            refreshProtection()
            return
        }
        // أول تشغيلٍ للمُدى: الآية الجارية الآن وحدها بمسار setMediaItem
        // ثم prepare() ثم playWhenReady=true (تبديل القارئ أو السورة يمر
        // من هنا ذاته)، والبقية تُحضَّر مسبقًا وتتوالى عند انتهائها
        queuedIndices.clear()
        queuedIndices += index
        exo.setMediaItem(item(index, path, gen))
        exo.prepare()
        if (!paused) exo.playWhenReady = true
        refreshProtection()
    }

    /**
     * تشغيل متسلسل حتمي: كل ملف آية يُحمّل إلى محرك Media3 نفسه،
     * وعند STATE_ENDED ينتقل handleEnded إلى الآية التالية. لا نضيف
     * MediaItems ديناميكياً أثناء انتهاء الملف، لتفادي سباق التحميل
     * مع نهاية الآية الذي كان قد يترك قائمة التشغيل فارغة.
     */
    private fun nextIndexOf(index: Int): Int? {
        if (queue.isEmpty()) return null
        val next = index + 1
        if (next < queue.size) return next
        return if (loop) 0 else null
    }

    private fun handleEnded(gen: Long) {
        if (gen != generation) return
        // لا نُصفّر عدادات الفشل لمجرد إعادة تعيين MediaItem؛ فقط إكمال آية
        // بنجاح يقطع سلسلة الأخطاء المتتالية.
        consecutiveErrors = 0
        retryCounts.remove(playingIndex)
        val next = nextIndexOf(playingIndex)
        if (next == null) {
            parkEngineAfterRange()
            return
        }
        scope.launch { loadAndPlay(next, gen) }
    }

    /**
     * نهاية المُدى — عقد المالك (إصلاح توقف الصوت بعد أول تشغيل): لا
     * إفناءً ولا release للمحرك عند انتهاء الآيات أو تبديل القارئ؛
     * المحرك يُركَن إلى بداية مساره (seekTo(0) وplayWhenReady=false
     * فقط) باقيًا جاهزًا للطلبات التالية، وتُنظَّف حالةُ الجلسة
     * والإشعار وحدهما. المحرك الواحد يعاد استعماله كل الجلسات، ولا
     * يُنشأ مثيلٌ جديدٌ إلا في player() حين يغيب المحرك أصلًا.
     */
    private fun parkEngineAfterRange() {
        runCatching {
            engine?.seekTo(0L)
            engine?.playWhenReady = false
        }
        _playing.value = false
        _state.value = State()
        queue = emptyList()
        playingIndex = 0
        loop = false
        paused = false
        queuedIndices.clear()
        retryCounts.clear()
        _activeAyah.value = null
        AyahAudioCache.protectedPaths = emptySet()
        appContext?.let { com.sawan4art.noor.audio.QuranAudioService.stop(it) }
    }

    /** الملف الذي فشل فكّه يُحذف ويُعاد جلبه من المصادر؛ لا نعتبر وجوده دليلاً على سلامته. */
    private fun handlePlaybackError(gen: Long) {
        if (gen != generation) return
        val index = playingIndex
        val track = queue.getOrNull(index)
        if (track != null) {
            appContext?.let { ctx ->
                runCatching { QuranAudioLibrary.invalidateAyah(ctx, reciterId, track.sura, track.ayah) }
            }
        }
        val attempts = (retryCounts[index] ?: 0) + 1
        retryCounts[index] = attempts
        consecutiveErrors++
        if (attempts <= 2) {
            queuedIndices.clear()
            engine?.clearMediaItems()
            scope.launch { loadAndPlay(index, gen) }
        } else {
            skipForwardOrStop(gen)
        }
    }

    private fun onPrepareFailed(gen: Long, index: Int) {
        if (gen != generation) return
        consecutiveErrors++
        if (consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
            _playing.value = false
            _state.value = State(error = PREPARE_ERROR)
            queue = emptyList()
            _activeAyah.value = null
            AyahAudioCache.protectedPaths = emptySet()
            engine?.clearMediaItems()
            appContext?.let { com.sawan4art.noor.audio.QuranAudioService.stop(it) }
            return
        }
        val next = nextIndexOf(index)
        if (next == null) {
            _playing.value = false
            _state.value = State(error = PREPARE_ERROR)
            queue = emptyList()
            _activeAyah.value = null
            AyahAudioCache.protectedPaths = emptySet()
            appContext?.let { com.sawan4art.noor.audio.QuranAudioService.stop(it) }
            return
        }
        scope.launch { loadAndPlay(next, gen) }
    }

    private fun skipForwardOrStop(gen: Long) {
        if (gen != generation) return
        val next = nextIndexOf(playingIndex)
        if (next == null || consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
            _playing.value = false
            _state.value = State(error = CORRUPT_ERROR)
            queue = emptyList()
            engine?.clearMediaItems()
            _activeAyah.value = null
            AyahAudioCache.protectedPaths = emptySet()
            appContext?.let { com.sawan4art.noor.audio.QuranAudioService.stop(it) }
            return
        }
        scope.launch { loadAndPlay(next, gen) }
    }

    private fun refreshProtection() {
        val ctx = appContext ?: return
        val paths = mutableSetOf<String>()
        queue.getOrNull(playingIndex)?.let {
            paths += QuranAudioLibrary.ayahFile(ctx, reciterId, it.sura, it.ayah).absolutePath
        }
        nextIndexOf(playingIndex)?.let { index ->
            queue.getOrNull(index)?.let {
                paths += QuranAudioLibrary.ayahFile(ctx, reciterId, it.sura, it.ayah).absolutePath
            }
        }
        AyahAudioCache.protectedPaths = paths
    }

    private fun startTicker(gen: Long) {
        scope.launch {
            while (isActive && gen == generation) {
                delay(100L)
                val exo = engine ?: continue
                val track = queue.getOrNull(playingIndex) ?: continue
                if (!exo.isPlaying) continue
                val timings = AyahTimings.cachedSuraTimings(track.sura)
                val ayah = if (timings != null) {
                    val anchor = timings.startTimeOf(track.ayah)
                    if (anchor >= 0L) AyahTimings.ayahAt(timings, anchor + exo.currentPosition.coerceAtLeast(0))
                    else track.ayah
                } else track.ayah
                val current = _activeAyah.value
                if (current?.sura != track.sura || current?.ayah != ayah) {
                    _activeAyah.value = Track(track.sura, ayah)
                }
            }
        }
    }
}

/** سياق التطبيق → النشاط الحامل — لطيّ شريط الحالة داخل المصحف */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}


/**
 * أيقونة شاشة التلفاز المرسومة — نمط الأيقونات المرسومة بالتطبيق.
 */
@Composable
private fun TvScreenGlyph(modifier: Modifier, tint: Color) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.09f)
        drawLine(tint, Offset(w * 0.28f, h * 0.06f), Offset(w * 0.42f, h * 0.26f), w * 0.07f)
        drawLine(tint, Offset(w * 0.72f, h * 0.06f), Offset(w * 0.58f, h * 0.26f), w * 0.07f)
        drawRoundRect(
            tint,
            topLeft = Offset(w * 0.06f, h * 0.26f),
            size = androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f),
            style = stroke,
        )
        drawLine(tint, Offset(w * 0.32f, h * 0.94f), Offset(w * 0.68f, h * 0.94f), w * 0.07f)
    }
}


/**
 * **v2.1.8 — أيقونة شاشة التلفاز** بنمط أيقونات المواد للسائل الدائري.
 */
private val TvScreenIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "TvScreen",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black),
        ) {
            moveTo(21f, 3f)
            horizontalLineTo(3f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            verticalLineTo(17f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineTo(8f)
            verticalLineTo(21f)
            horizontalLineTo(16f)
            verticalLineTo(19f)
            horizontalLineTo(21f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(5f)
            curveTo(23f, 3.9f, 22.1f, 3f, 21f, 3f)
            close()
            moveTo(21f, 17f)
            horizontalLineTo(3f)
            verticalLineTo(5f)
            horizontalLineTo(21f)
            close()
            moveTo(19f, 8f)
            horizontalLineTo(8f)
            verticalLineTo(11f)
            horizontalLineTo(19f)
            close()
        }
    }.build()
}


/**
 * **البند ٤ (توجيه المالك 2027-01-01) — الشريط السفلي لصفحة المصحف**
 * **vc50150 — البند ١: التصغير الأقصى** (توجيه المالك: «صغّر ارتفاع
 * الشريط لأقصى درجة ممكنة، وصغّر حجم الخط لأقصى درجة ممكنة مع بقاء
 * النص مقروءاً، لتوفير أقصى مساحة رأسية لصفحة المصحف») — الارتفاع
 * ٣٦٫٦dp ← ١٦٫٥dp والخط ١٣sp ← ٩٫٥sp (رقم الصفحة ١٠٫٥sp).
 * **vc50151 — البند ١ مرة ثانية: أنحفُ ممّا سبق وتوسيطٌ دقيق** (توجيه
 * المالك: «صغّر حجم الشريط شوية كمان عن الحجم الحالي، وصغّر حجم الخط
 * كذلك لأقصى درجة ممكنة مع بقاء النص مقروءاً، والترتيب أفقياً: اسم
 * السورة أقصى اليمين مع هامشٍ من الحافة، ورقم الصفحة في المنتصف
 * تماماً، وجزء X · حزب Y على أقصى اليسار مع هامشٍ من الحافة»):
 * • الارتفاع ٢٠dp ← ١٤dp والحشوة الرأسية ٢dp ← ١dp والخطوط ٩٫٥/١٠٫٥sp
 *   ← ٨/٨٫٥sp (الأدنى المقروء) — كل توفيرٍ رأسيٍّ يذهب لصفحة المصحف.
 * • **التوسيط الدقيق للرقم**: الصف الثلاثي السابق (وزنٌ للأطراف ووزنٌ
 *   للوسط) كان يوسّط الرقم داخل المساحة المتبقية فقط — وهو ليس منتصف
 *   الشريط إن اختلفت عرضا الأطراف؛ الآن رقمان الصفحة معلّقٌ في
 *   منتصف الصندوق بعينه (Alignment.Center) واسم السورة عند
 *   CenterStart والجزء والحزب عند CenterEnd — كلٌّ بهامشٍ ٨dp من
 *   الحافة — فالرقم في المنتصف تماماً على كل صفحةٍ مهما طال الاسم.
 * تحت دليل ألوان التجويد — **شريطٌ حقيقيٌّ بكامل العرض** لا طبقةٌ عائمة:
 * خلفيةٌ كريميةٌ هادئةٌ متدرجةٌ بلون ورق الطبعة نفسه متناسقةٍ مع هوية
 * التطبيق وفاصلٌ علويٌّ رفيعٌ يفصل الشريط عن الصفحة، وحساب الجزء
 * والحزب بأول بدايةٍ لا تعدي صفحة القارئ (المؤشرات المحلية بلا
 * قاعدةٍ ولا شبكة)، واسم السورة من فهرس بدايات السور المُكاش
 * ([[MushafDb.surahStartPages]] يُقرأ من القاعدة مرةً واحدةً ثم من
 * الذاكرة). ألوان الحبر ثابتةٌ داكنةٌ لأن الشريط كريميٌّ دائماً كما
 * ورقُ المصحف في الثيمين معاً.
 */
@Composable
private fun MushafPageInfoBar(context: android.content.Context, page: Int) {
    // اسم السورة — من الفهرس المُكاش (قراءةُ قاعدةٍ أولَ مرةٍ فقط)
    val sura = remember(page) {
        runCatching {
            MushafDb.surahStartPages(context)
                .entries.filter { it.value <= page }
                .maxByOrNull { it.value }?.key ?: 1
        }.getOrDefault(1)
    }
    val juz = remember(page) {
        (MushafJuz.COUNT downTo 1).firstOrNull { MushafJuz.startPage(it) <= page } ?: 1
    }
    val hizb = remember(page) {
        (MushafHizb.COUNT downTo 1).firstOrNull { MushafHizb.startPage(it) <= page } ?: 1
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // **خلفية كريميةٌ هادئة** — تدرّج ورق الطبعة نفسه (تقابل
            // خلفية الصفحة فوقه) فالشريط جزءٌ من الورق لا رقاقةٌ غريبة
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF8F2E4), Color(0xFFEFE5CD)),
                ),
            ),
    ) {
        // فاصلٌ علويٌّ رفيع — يفصل الشريط عن دليل ألوان التجويد بلونٍ
        // هادئٍ من عائلة الورق فلا يتوهّم القصّ عند التقليب
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(Color(0xFFD9CBA6)),
        )
        // **الصندوق المعلَّق** — الرقم في المنتصف تماماً والأطراف عند
        // البداية والنهاية (يمين/يسار في RTL) بهامشٍ صريحٍ من الحافة
        // **vc50152 — البند ٦: هوامش الأمان من حوافّ الشاشة عبر Safe
        // Insets لا حشوةٍ ثابتةٍ فقط** (بلاغ المالك: «نصّ الشريط ما زال
        // ملصقاً بحافة الشاشة»): النص يرتفع فوق منطقة إيماءة النظام
        // السفلية (navigationBars ضمن safeDrawing) وبعيداً عن ثقب
        // الكاميرا أفقياً (displayCutout ∪ safeDrawing) على الأجهزة ذات
        // الثقب الجانبي — والخلفية الكريمية تبقى ممتدةً إلى حافة الشاشة
        // كاملةً لأن الحشوة على الصندوق الداخلي لا على العمود الملوَّن،
        // وعلى الأجهزة بلا حوافٍّ مشغولة تبقى هوامش ٨dp الثابتة كما هي
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 14.dp)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                    ),
                )
                // **البند ٣** (توجيه المالك 2027-01-02): هامشٌ أفقيٌّ أكبر
                // (٨ ← ١٦dp فوق حواف Safe Insets) للنص بعيداً عن الحواف
                // المنحنية للشاشات العالية
                .padding(horizontal = 16.dp, vertical = 1.dp),
        ) {
            // المنتصف تماماً ورُفع لأعلى الصندوق (محاذاة علوية داخل
            // الشريط بأمر المالك بلا تكبيرٍ للنص أو الشريط)
            Text(
                text = MushafSurahs.arabicDigits(page),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 10.5.sp,
                ),
                fontWeight = FontWeight.Black,
                color = Color(0xFF3E3118),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            // أقصى اليمين (بداية الصف في RTL): اسم السورة — بهامش الحافة وعالياً
            Text(
                text = "سورة ${MushafSurahs.name(sura)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    lineHeight = 10.5.sp,
                ),
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B5738),
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopStart),
            )
            // أقصى اليسار (نهاية الصف في RTL): الجزء + الحزب — بهامش الحافة وعالياً
            Text(
                text = "جزء ${MushafSurahs.arabicDigits(juz)} · حزب ${MushafSurahs.arabicDigits(hizb)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    lineHeight = 10.5.sp,
                ),
                color = Color(0xFF6B5738),
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

/**
 * **v2.5.0 — صفحة «إبقاء الشاشة مضاءة»** الصغيرة — تُفتح من زرّ
 * الشاشة في المنغّلة (مجموعة أزرار تحديد الآية): مفتاح تشغيل/إيقاف
 * واضح (الافتراضي مفعّل) ووصفٌ للسلوك وزرّ إغلاق، وتُدعم بـBack.
 */
@Composable
private fun KeepAwakePanel(
    enabled: Boolean,
    onSet: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        // **vc50151** — اللمبة هنا أيضاً بالحالة: مضيئة/مطفأة
                        imageVector = if (enabled) BulbLitIcon else BulbDimIcon,
                        contentDescription = "إبقاء الشاشة مضاءة",
                        tint = if (enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "إبقاء الشاشة مضاءة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    // الإكس أعلى — قافل واضح
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "إغلاق",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "إبقاء شاشة الهاتف مضاءةً أثناء قراءة المصحف — " +
                        "وينطفئ الخمول العادي عند إيقافه، ويتوقف تلقائياً " +
                        "عند توقف التلاوة أو مغادرة صفحات المصحف.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (enabled) "مفعّل — الشاشة تبقى مضاءة" else "متوقف — الشاشة تنطفئ بالخمول",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = onSet,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }
    }
}

/**
 * **vc50151 — أيقونتا إبقاء الشاشة مضاءة بالحالة** (توجيه المالك: «زر
 * الإضاءة المستمرة: عند التفعيل شكل لمبة مضيئة، وعند الإيقاف شكل لمبة
 * مطفئة») — لمبةٌ واحدةٌ الهيئة تُميَّز بالنور: المضيئة مملوءةٌ وأشعتها
 * تتوهج فوقها، والمطفأة مجوّفةٌ بلا شعاعٍ فتُقرأ الحالة بنظرةٍ واحدة.
 */
private fun bulbIcon(lit: Boolean, name: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black),
            pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd,
        ) {
            // زجاجة اللمبة — دائرة الزجاج
            moveTo(12f, 3.2f)
            curveTo(8.9f, 3.2f, 6.4f, 5.7f, 6.4f, 8.8f)
            curveTo(6.4f, 10.9f, 7.6f, 12.7f, 9.3f, 13.6f)
            verticalLineTo(15.1f)
            curveTo(9.3f, 15.6f, 9.7f, 16f, 10.2f, 16f)
            horizontalLineTo(13.8f)
            curveTo(14.3f, 16f, 14.7f, 15.6f, 14.7f, 15.1f)
            verticalLineTo(13.6f)
            curveTo(16.4f, 12.7f, 17.6f, 10.9f, 17.6f, 8.8f)
            curveTo(17.6f, 5.7f, 15.1f, 3.2f, 12f, 3.2f)
            close()
            if (!lit) {
                // المطفأة — تجويفٌ داخليٌّ يفرغ الزجاج فتُقرأ مطفأةً
                moveTo(12f, 4.7f)
                curveTo(14.3f, 4.7f, 16.1f, 6.5f, 16.1f, 8.8f)
                curveTo(16.1f, 10.3f, 15.3f, 11.7f, 14.1f, 12.5f)
                curveTo(13.7f, 12.7f, 13.5f, 13.1f, 13.5f, 13.5f)
                verticalLineTo(14.5f)
                horizontalLineTo(10.5f)
                verticalLineTo(13.5f)
                curveTo(10.5f, 13.1f, 10.3f, 12.7f, 9.9f, 12.5f)
                curveTo(8.7f, 11.7f, 7.9f, 10.3f, 7.9f, 8.8f)
                curveTo(7.9f, 6.5f, 9.7f, 4.7f, 12f, 4.7f)
                close()
            }
            // قاعدة اللمبة — شرائط الفتيلة السفلية
            moveTo(9.9f, 17.2f)
            horizontalLineTo(14.1f)
            verticalLineTo(18.3f)
            horizontalLineTo(9.9f)
            close()
            moveTo(10.6f, 19.4f)
            horizontalLineTo(13.4f)
            verticalLineTo(20.4f)
            curveTo(13.4f, 20.8f, 13f, 21.1f, 12.6f, 21.1f)
            horizontalLineTo(11.4f)
            curveTo(11f, 21.1f, 10.6f, 20.8f, 10.6f, 20.4f)
            close()
        }
        if (lit) {
            path(
                fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black),
            ) {
                // أشعة التوهج الثلاث فوق اللمبة — المضيئة وحدها
                moveTo(12f, 0.9f)
                lineTo(12.9f, 0.9f)
                lineTo(12.9f, 2.2f)
                lineTo(12f, 2.2f)
                close()
                moveTo(5.2f, 3.1f)
                lineTo(6.1f, 2.2f)
                lineTo(6.9f, 3f)
                lineTo(6f, 3.9f)
                close()
                moveTo(18.8f, 2.2f)
                lineTo(19.7f, 3.1f)
                lineTo(18.9f, 3.9f)
                lineTo(18f, 3f)
                close()
            }
        }
    }.build()

/** لمبة مضيئة — زجاج مملوء وأشعة توهج (الإضاءة المستمرة مفعّلة) */
private val BulbLitIcon: ImageVector = bulbIcon(lit = true, name = "BulbLit")

/** لمبة مطفأة — زجاج مجوّف بلا أشعة (الإضاءة المستمرة متوقفة) */
private val BulbDimIcon: ImageVector = bulbIcon(lit = false, name = "BulbDim")
