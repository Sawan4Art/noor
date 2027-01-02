package com.sawan4art.noor.ui.hadith

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.sawan4art.noor.data.hadith.HadithBookEntity
import com.sawan4art.noor.data.hadith.HadithEntity
import com.sawan4art.noor.data.hadith.HadithSectionEntity
import com.sawan4art.noor.domain.hadith.HadithSearch
import com.sawan4art.noor.domain.tasbih.MisbahaMath
import com.sawan4art.noor.ui.home.KhutbahZoomInIcon
import com.sawan4art.noor.ui.home.KhutbahZoomIconButton
import com.sawan4art.noor.ui.home.KhutbahZoomOutIcon
import com.sawan4art.noor.ui.icons.NoorIcons
import com.sawan4art.noor.ui.theme.NoorPageTitle
import com.sawan4art.noor.ui.theme.NoorUthmani

/** **vc50151** — مقياس زوم شاشة الحديث الكامل بنفس مدى وخطوة أزرار الخطبة */
private const val READER_SCALE_MIN = 1f
private const val READER_SCALE_MAX = 2.6f
private const val READER_SCALE_STEP = 0.2f

/** خط صفحة القراءة بملء الشاشة — أساسه أكبر من الكارت (بلاغ المالك alpha44) */
private const val READER_BASE_SP = 20f

/** أرقام الترقيم نصّية (قد تحمل لواحق «1716.2») — تُعرض بالهندية كما يليق بالعربي */
private fun arabicNumberText(value: String): String = value
    .map { if (it in '0'..'9') ('٠' + (it - '0')) else it }
    .joinToString("")

/**
 * تبويب مكتبة الأحاديث — (**النسخة السابعة — إعادة بناء اختيار الكتب
 * والبحث** توجيه المالك 2026-12-21):
 *
 * - **بطاقات الكتب رأسياً**: قائمة بطاقات فوق بعضها بغلافٍ مرسومٍ بالكود
 *   كلياً (تدرّج من هوية التطبيق + زخرفة إسلامية هندسية خفيفة + اسم
 *   الكتاب) وشارة عدد الأحاديث — لا شرائح أفقية ولا صور جاهزة.
 * - **شريحتا «المفضلة/الكل»** أعلى القائمة كما هي.
 * - **البحث المتقدم**: عبارة تامة "…"، بادئة تلقائية، AND/OR، فلاتر
 *   الكتب المتعددة والدرجة، ترتيب الصلة، إبراز المطابق، تاريخ البحث
 *   محلياً، وترقيم تدريجي — والصيغة الذكية «البخاري ١» تفتح الحديث.
 * - الآيات المحصورة ﴿ ﴾ داخل نص الحديث تُعرض بالخط العثماني فقط دون
 *   أي اكتشافٍ تلقائي (HadithText).
 *
 * **vc50152 — إصلاح انزياح البرواز يميناً في صفحة القراءة الكاملة**:
 * الشاشة الكاملة كانت نافذة Dialog مستقلة — وفي RTL مع edge-to-edge
 * تُنسَّق هذه النافذة أعرضَ من الشاشة فينزاح محتواها (والبرواز)
 * يميناً خارج المنتصف (عين علة الخطبة التي أُصلحت جذرياً في v2.5.4
 * بنقل العرض إلى تراكبٍ داخل نافذة التطبيق). العلاج نفسه: لا نافذة
 * مستقلة — الحالة (HadithReading) مرفوعةٌ إلى جذر NoorApp، و
 * [FullScreenHadithReader] تراكبٌ يُرسَمه الجذر فوق كل شيء،
 * والبرواز إذن متمركزٌ فعلًا بهوامش متساوية يميناً ويساراً.
 */

/** القراءة الكاملة للحديث — الحديث مع اسم كتابه (يرتفعان معاً إلى الجذر
 * كي يُرسَم القارئ تراكباً من NoorApp ويبقى اسم الكتاب متاحاً للمشاركة) */
data class HadithReading(
    val hadith: com.sawan4art.noor.data.hadith.HadithEntity,
    val bookName: String,
)

@Composable
fun HadithScreen(
    readingHadith: HadithReading? = null,
    onOpenHadith: (HadithReading) -> Unit = {},
    onCloseHadith: () -> Unit = {},
    viewModel: HadithViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    // **البند ٥ — استعادة موضع التمرير عند الرجوع** (توجيه المالك
    // 2027-01-02): حالات القوائم الثلاث مرفوعةٌ هنا إلى مستوى الشاشة
    // التي تبقى مركّبةً أثناء التنقل (كتب ← أبواب ← أحاديث) — فحين
    // يرجع المستخدم من صفحةٍ إلى ما قبلها تعود القائمة إلى نفس
    // الموضع الأخير الذي كان فيه، لا من أولها كما كانت تتذكر صفراً
    val listState = rememberLazyListState()
    val booksListState = rememberLazyListState()
    val sectionsListState = rememberLazyListState()

    // القراءة بلغت آخر القائمة — عند الاقتراب يُحمَّل صف التالي
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            state.items.isNotEmpty() && last >= state.items.size - 6
        }
    }
    LaunchedEffect(nearEnd, state.items.size) {
        if (nearEnd) viewModel.loadMore()
    }
    // نتائج جديدة (بحث/فلتر/فتح كتاب) — القائمة تبدأ من أعلى
    LaunchedEffect(state.resetToken) {
        if (state.resetToken > 0) listState.scrollToItem(0)
    }

    val bookNames = remember(state.books) {
        state.books.associate { it.book_key to it.name_ar }
    }
    val context = LocalContext.current
    // صفحة القراءة بملء الشاشة (alpha44) — وفتح الصيغة الذكية مباشرة
    // **vc50152**: الحالة مرفوعةٌ إلى NoorApp — النقر يبلّغ الجذر والقارئ
    // يُرسَم تراكباً من الجذر كي لا ينزاح بروازه في نافذة Dialog مستقلة
    LaunchedEffect(state.smartOpen) {
        state.smartOpen?.let {
            onOpenHadith(HadithReading(it, bookNames[it.book_key].orEmpty()))
            viewModel.consumeSmartOpen()
        }
    }
    val shareHadith: (HadithEntity, String) -> Unit = { hadith, title ->
        // نص المشاركة: الحديث ثم مصدره ثم توقيع التطبيق — مقروء في أي وسيط مشاركة
        val text = buildString {
            append('«').append(hadith.text_ar).append('»')
            append("\n\n")
            append(title)
            append(" · حديث ")
            append(arabicNumberText(hadith.hadith_number))
            append("\n\n")
            append("من تطبيق نور المسلم")
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    },
                    "مشاركة الحديث",
                ),
            )
        }.onFailure {
            android.util.Log.e("HadithScreen", "تعذر فتح وسيط المشاركة", it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(2.dp))
        // alpha39: العنوان داخل إطار NoorPageTitle (توجيه المالك)
        NoorPageTitle(text = "الأحاديث")
        // **حُذف النص التوضيحي أسفل العنوان نهائياً** (توجيه المالك 2026-12-25:
        // «حذف نهائيا النص التوضيحي... والاكتفاء بالعنوان + شريط البحث +
        // أزرار الكل/المفضلة + العداد») — والعلوي صغُر قدر الإمكان
        Spacer(Modifier.height(6.dp))

        HadithSearchField(
            query = state.query,
            onQueryChange = viewModel::onQueryChange,
        )
        // تاريخ البحث المحلي — مقترحات تحت الحقل حين يفرغ (DataStore فقط)
        if (state.query.isEmpty() && state.history.isNotEmpty() &&
            !state.favoritesMode && state.selectedBookKey == null
        ) {
            Spacer(Modifier.height(6.dp))
            HadithHistoryRow(
                history = state.history,
                onPick = viewModel::onHistoryPick,
                onClear = viewModel::onHistoryClear,
            )
        }
        Spacer(Modifier.height(8.dp))

        if (state.selectedBookKey != null) {
            // رأس قائمة الكتاب — زر الرجوع (إلى الأبواب إن كان بابٌ مفتوح
            // وإلى مكتبة الكتب من صفحة الأبواب) واسم الكتاب أو الباب
            val book = state.books.firstOrNull { it.book_key == state.selectedBookKey }
            val sectionTitle = state.sections
                .firstOrNull { it.section_id == state.selectedSectionId }?.title_ar
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = if (state.selectedSectionId != null) {
                        viewModel::onBackToSections
                    } else {
                        viewModel::onBackToBooks
                    },
                ) {
                    Icon(
                        Icons.Filled.ArrowBack,
                        contentDescription = if (state.selectedSectionId != null) {
                            "رجوع إلى أبواب الكتاب"
                        } else {
                            "رجوع إلى مكتبة الكتب"
                        },
                        tint = scheme.primary,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(
                        text = if (state.selectedSectionId != null && sectionTitle != null) {
                            sectionTitle
                        } else {
                            book?.name_ar ?: state.selectedBookKey.orEmpty()
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    if (state.selectedSectionId != null) {
                        Text(
                            text = book?.name_ar.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            // شريحتا المفضلة/الكل — أعلى مكتبة الكتب كما كانت (alpha38)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    label = "المفضلة",
                    selected = state.favoritesMode,
                    onClick = viewModel::onFavoritesToggle,
                    star = true,
                )
                FilterChip(
                    label = "الكل",
                    selected = !state.favoritesMode,
                    onClick = viewModel::onFavoritesToggle,
                )
            }
        }

        // فلاتر البحث المتقدم — في البحث العام (لا داخل المفضلة ولا داخل كتاب)
        if (state.isSearching && !state.favoritesMode && state.selectedBookKey == null) {
            Spacer(Modifier.height(8.dp))
            SearchFilterChips(
                books = state.books,
                filterBookKeys = state.filterBookKeys,
                filterGrade = state.filterGrade,
                grades = state.availableGrades,
                onToggleBook = viewModel::onFilterBookToggle,
                onGrade = viewModel::onFilterGrade,
                onClear = viewModel::onClearFilters,
            )
        }
        Spacer(Modifier.height(8.dp))

        InfoBanners(state)

        Text(
            text = when {
                state.isSearching && state.fuzzyUsed ->
                    "تقريبي: " + MisbahaMath.arabicNumber(state.items.size.toLong()) +
                        " نتيجة — يجيد الكلمات الملتصقة بحروف الجر"
                state.isSearching && state.capped ->
                    "أول " + MisbahaMath.arabicNumber(state.items.size.toLong()) +
                        " نتيجة — جرّب كلمات أدق"
                state.isSearching ->
                    "النتائج: " + MisbahaMath.arabicNumber(state.totalCount.toLong())
                state.favoritesMode ->
                    "المحفوظة: " + MisbahaMath.arabicNumber(state.totalCount.toLong())
                state.selectedBookKey != null && state.selectedSectionId != null ->
                    MisbahaMath.arabicNumber(state.totalCount.toLong()) + " حديثاً في الباب"
                state.selectedBookKey != null ->
                    MisbahaMath.arabicNumber(state.totalCount.toLong()) + " حديثاً في الكتاب"
                else ->
                    MisbahaMath.arabicNumber(
                        state.bookCounts.values.sum().toLong(),
                    ) + " حديثاً في المكتبة"
            },
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        when {
            // **بطاقات الكتب أولاً بلا شرط تحميل** (درس جلتش الفتح في مسودة
            // 2.5.3): شبكة الكتب لا تحتاج صفحة التصفح، وغطاؤها بمؤشر التحميل
            // كان يجعل القائمة تظهر ثم تختفي ثم تعود عند اكتمال التحميل
            // المؤجَّل — الآن بمجرد تحميل الكتب تثبت الشاشة مهما أتى بعده
            !state.isSearching && !state.favoritesMode &&
                state.selectedBookKey == null && state.books.isNotEmpty() ->
                BooksCardList(
                    books = state.books,
                    counts = state.bookCounts,
                    onOpen = viewModel::onBookOpen,
                    listState = booksListState,
                    modifier = Modifier.weight(1f),
                )
            // **صفحة أبواب الكتاب** (البند ٢ — توجيه المالك 2027-01-01):
            // عند فتح أي كتاب تُعرض قائمة أقسامه مرتبةً بالترتيب الصحيح
            // حسب المصدر، مع سطر «كل أحاديث الكتاب» وتوضيح مصدر الترقيم
            !state.isSearching && !state.favoritesMode &&
                state.selectedBookKey != null && state.selectedSectionId == null ->
                BookSectionsList(
                    book = state.books.firstOrNull { it.book_key == state.selectedBookKey },
                    sections = state.sections,
                    totalCount = state.totalCount,
                    onOpenSection = viewModel::onSectionSelect,
                    onOpenAll = { viewModel.onSectionSelect(null) },
                    listState = sectionsListState,
                    modifier = Modifier.weight(1f),
                )
            state.loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = scheme.primary)
            }
            state.failed -> FailedState(onRetry = viewModel::retry, modifier = Modifier.weight(1f))
            state.items.isEmpty() && state.favoritesMode ->
                EmptyFavorites(modifier = Modifier.weight(1f))
            state.items.isEmpty() -> EmptyState(modifier = Modifier.weight(1f))
            else -> LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(state.items, key = { it.id }) { hadith ->
                    HadithCard(
                        hadith = hadith,
                        bookName = bookNames[hadith.book_key].orEmpty(),
                        showBookName = state.selectedBookKey == null,
                        highlightTerms = state.highlightTerms,
                        isFavorite = hadith.id in state.favoriteIds,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onShare = shareHadith,
                        onRead = { onOpenHadith(HadithReading(hadith, bookNames[hadith.book_key].orEmpty())) },
                    )
                }
                if (state.canLoadMore) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = scheme.primary,
                            )
                        }
                    }
                }
                item {
                    // **vc50150 — البند ٤**: الزوال بعد آخر عنصر = ارتفاع شريط
                    // التنقل السفلي + 3px (٩٤+٣) — والشريط يظل ظاهراً أثناء التمرير
                    Spacer(Modifier.height(97.dp))
                }
            }
        }
    }

    // **البند ٤ — الرجوع خطوةً واحدةً** (توجيه المالك 2027-01-02):
    // الرجوع النظامي داخل الكتاب يصعد درجةً واحدةً — بابٌ مفتوح يعود
    // لأبواب الكتاب، وصفحةُ الأبواب تعود لمكتبة الكتب، ثم يعالج العامُ
    // (المُركَّب قبل الجسد في NoorApp) خروج التبويب للرئيسية — لا
    // قفزَ خطوتين مرةً واحدة كما كان
    BackHandler(enabled = state.selectedBookKey != null) {
        if (state.selectedSectionId != null) {
            viewModel.onBackToSections()
        } else {
            viewModel.onBackToBooks()
        }
    }
}

/** بنرات معلومة تحت البحث — الصيغة الذكية ووضع البحث التقريبي */
@Composable
private fun InfoBanners(state: HadithViewModel.HadithUiState) {
    val scheme = MaterialTheme.colorScheme
    if (state.isSearching && state.smartBooks.isNotEmpty()) {
        val names = state.books
            .filter { it.book_key in state.smartBooks }
            .joinToString(" · ") { it.name_ar }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = scheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    tint = scheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "صيغة ذكية — البحث في: " + names +
                        if (state.isNumberSearch) " برقم الحديث" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSecondaryContainer,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** صف تاريخ البحث — شرائح صغيرة بترتيب الأحدث + زر تفريغ (محلياً فقط) */
@Composable
private fun HadithHistoryRow(
    history: List<String>,
    onPick: (String) -> Unit,
    onClear: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "بحث سابق:",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClear, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "تفريغ تاريخ البحث",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            history.take(8).forEach { q ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.28f)),
                    onClick = { onPick(q) },
                ) {
                    Text(
                        text = q,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/** شريط البحث — نفس هوية الكروت: Surface بحاشية outline وأيقونة هادئة */
@Composable
private fun HadithSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    text = "ابحث: كتاب + رقم (البخاري ٥)، كتاب، باب، كلمة، أو \"عبارة\"",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "مسح البحث",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * فلاتر البحث المتقدم — صف الكتب (متعدد الاختيار) وصف الدرجات، بعطف
 * «الكل» يفرغ الفلاتر (توجيه المالك: «فلاتر الكتاب (متعدد)، الدرجة»).
 */
@Composable
private fun SearchFilterChips(
    books: List<HadithBookEntity>,
    filterBookKeys: Set<String>,
    filterGrade: String?,
    grades: List<String>,
    onToggleBook: (String) -> Unit,
    onGrade: (String?) -> Unit,
    onClear: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (filterBookKeys.isNotEmpty() || filterGrade != null) {
                SmallChip(label = "إلغاء الفلاتر", selected = true, onClick = onClear)
            }
            books.forEach { book ->
                SmallChip(
                    label = book.name_ar,
                    selected = book.book_key in filterBookKeys,
                    onClick = { onToggleBook(book.book_key) },
                )
            }
        }
        if (grades.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SmallChip(label = "كل الدرجات", selected = filterGrade == null, onClick = { onGrade(null) })
                grades.forEach { grade ->
                    SmallChip(label = grade, selected = filterGrade == grade, onClick = { onGrade(grade) })
                }
            }
        }
    }
}

@Composable
private fun SmallChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) scheme.primaryContainer else scheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) scheme.primary else scheme.outline.copy(alpha = 0.28f),
        ),
        onClick = onClick,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    star: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) scheme.primaryContainer else scheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) scheme.primary else scheme.outline.copy(alpha = 0.28f),
        ),
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            )
            if (star) {
                Spacer(Modifier.width(5.dp))
                Icon(
                    imageVector = if (selected) NoorIcons.StarFilled else NoorIcons.StarOutline,
                    contentDescription = null,
                    tint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * **مكتبة الكتب — بطاقات رأسية فوق بعضها** (توجيه المالك: «استبدل شريط
 * التبويبات الأفقية بقائمة بطاقات رأسية») — والبطاقات الآن (البند ٦)
 * بتباعد الأذكار نفسه (١٠dp) وبالتصميم نفسه لكروت «الصلاة على النبي»
 * و«أسماء الله الحسنى».
 */
@Composable
private fun BooksCardList(
    books: List<HadithBookEntity>,
    counts: Map<String, Int>,
    onOpen: (String) -> Unit,
    /** **البند ٥** — الحالة مرفوعةٌ لشاشة الأحاديث فتموضع التمرير يُستعاد عند الرجوع */
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(books, key = { it.book_key }) { book ->
            BookCoverCard(
                book = book,
                hadithCount = counts[book.book_key] ?: 0,
                onOpen = { onOpen(book.book_key) },
            )
        }
        item { Spacer(Modifier.height(97.dp)) }
    }
}

/**
 * **قائمة أبواب الكتاب** (البند ٢ — توجيه المالك 2027-01-01: «عند فتح أي
 * كتاب اعرض قائمة أقسامه مرتبة بالترتيب الصحيح حسب المصدر، واجعل المستخدم
 * قادراً على الدخول لقسم معين») — صفٌّ أول لكل أحاديث الكتاب ثم أبواب
 * المصدر بترتيبها الرسمي مع عدد أحاديث كل باب ومداه، وأسفل القائمة
 * **توضيح مصدر الترقيم** (البند ٣): الترقيم تابع لطبعةٍ أو مصدرٍ معتمدٍ
 * لكل كتابٍ وقد يختلف بين الطبعات.
 */
@Composable
private fun BookSectionsList(
    book: HadithBookEntity?,
    sections: List<HadithSectionEntity>,
    totalCount: Int,
    onOpenSection: (Long) -> Unit,
    onOpenAll: () -> Unit,
    /** **البند ٥** — الحالة مرفوعةٌ لشاشة الأحاديث فتموضع التمرير يُستعاد عند الرجوع */
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // كل أحاديث الكتاب — سلوك الفتح القديم محفوظ (لا وظيفة تُكسر)
        item(key = "all") {
            SectionRow(
                title = "كل أحاديث الكتاب",
                badge = MisbahaMath.arabicNumber(totalCount.toLong()) + " حديثاً",
                onClick = onOpenAll,
                emphasized = true,
            )
        }
        if (sections.isEmpty()) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = scheme.primary,
                    )
                }
            }
        }
        items(sections, key = { it.section_id }) { section ->
            val range = buildString {
                if (!section.number_from.isNullOrBlank() && !section.number_to.isNullOrBlank()) {
                    append("الأحاديث ")
                    append(arabicNumberText(section.number_from))
                    if (section.number_from != section.number_to) {
                        append("–")
                        append(arabicNumberText(section.number_to))
                    }
                }
            }
            SectionRow(
                title = section.title_ar,
                badge = MisbahaMath.arabicNumber(section.hadith_count.toLong()) +
                    (if (range.isNotBlank()) " · $range" else ""),
                onClick = { onOpenSection(section.section_id) },
                emphasized = false,
            )
        }
        // **البند ٣ — توضيح مصدر الترقيم** أسفل قائمة الأبواب
        item(key = "numbering-note") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = book?.numbering_note
                                ?: "الترقيم تابع للمصدر المعتمد لكل كتاب",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "قد يختلف الترقيم بين الطبعات المطبوعة والمصادر الرقمية",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(97.dp)) }
    }
}

/** صف بابٍ في قائمة الأبواب — هوية الكروت نفسها بحاشيةٍ هادئة */
@Composable
private fun SectionRow(
    title: String,
    badge: String,
    onClick: () -> Unit,
    emphasized: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (emphasized) scheme.primaryContainer.copy(alpha = 0.35f) else scheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = scheme.outline.copy(alpha = if (emphasized) 0.4f else 0.28f),
        ),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary,
            )
        }
    }
}

/**
 * **البند ٦ (توجيه المالك 2027-01-01) — بطاقة كتابٍ بالتصميم نفسه
 * لكروت «الصلاة على النبي» و«أسماء الله الحسنى» في قسم الأذكار**:
 * نفس الأبعاد والحواف (٢٤dp) والحشو الداخلي (١٨dp) والتوزيع الداخلي
 * (صندوق أيقونة ٤٨dp بزوايا ١٤dp يحمل الأيقونة بلون الثيم ثم عنوان
 * titleMedium عريض وسطر وصفٍ bodySmall بنفس الشفافية، وسطرُ العدد
 * بلون الثيم تحت الصفّ كما سطر «عدّك الحالي») — والخلفية تدرّج الثيم
 * نفسه (primaryContainer ← secondaryContainer) فتبقى الكروت عائلةً
 * واحدةً مع قسم الأذكار في الثيمين الفاتح والمظلم.
 */
@Composable
private fun BookCoverCard(
    book: HadithBookEntity,
    hadithCount: Int,
    onOpen: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier
                .background(
                    brush = Brush.linearGradient(
                        listOf(scheme.primaryContainer, scheme.secondaryContainer),
                    ),
                )
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = scheme.surface.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        NoorIcons.Hadith,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = book.name_ar,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onPrimaryContainer,
                    )
                    Text(
                        text = book.author_ar,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
            if (hadithCount > 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "عدد الأحاديث " + MisbahaMath.arabicNumber(hadithCount.toLong()),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                )
            }
        }
    }
}

/**
 * نصّ الحديث المنسوخ — **الآيات المحصورة ﴿ ﴾ بالخط العثماني فقط دون أي
 * اكتشافٍ تلقائي** (توجيه المالك)، وكلمات المطابقة مُبرَزة بخلفيةٍ
 * هادئةٍ في نتائج البحث (المقارنة على المطبَّع فتشكيل الهمزة لا يمنعها).
 */
private fun hadithAnnotated(
    text: String,
    highlightTerms: List<String>,
    ayahFont: FontFamily,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        val open = text.indexOf('﴿', i)
        if (open < 0) {
            appendPlain(text.substring(i), highlightTerms)
            break
        }
        if (open > i) appendPlain(text.substring(i, open), highlightTerms)
        val close = text.indexOf('﴾', open + 1)
        if (close < 0) {
            appendPlain(text.substring(open), highlightTerms)
            break
        }
        // شريحة الآية كما هي بين قوسيها — الخط العثماني حصراً
        pushStyle(SpanStyle(fontFamily = ayahFont, fontSize = 19.sp))
        append(text.substring(open, close + 1))
        pop()
        i = close + 1
    }
}

/** شريحة نصٍّ عادي مع إبراز كلمات المطابقة على التطبيع */
private fun AnnotatedString.Builder.appendPlain(chunk: String, terms: List<String>) {
    if (terms.isEmpty()) {
        append(chunk)
        return
    }
    // نقسم على ما ليس حرفاً أو رقماً ونبقي الفواصل كما هي في النص الأصلي
    val parts = Regex("(\\p{L}+|\\p{N}+|[^\\p{L}\\p{N}]+)").findAll(chunk)
    for (m in parts) {
        val piece = m.value
        val normalizedPiece = HadithSearch.normalize(piece)
        val hit = terms.any { term ->
            normalizedPiece.contains(term) ||
                (term.length >= 3 && normalizedPiece.startsWith(term))
        }
        if (hit) {
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
            append(piece)
            pop()
        } else {
            append(piece)
        }
    }
}

/**
 * بطاقة حديث — على هيئة بطاقة الأذكار تماماً: Surface بحاشية، شارة
 * الكتاب والرقم على نمط عدّاد الأذكار، واسم الباب في الطرف المقابل،
 * ودرجة الحديث (صحيح/حسن/ضعيف) بشارةٍ صغيرةٍ متى وُجدت، ونص الحديث
 * الذي يُطوى ويُفرد بلمسة، وأسفلها صف الحفظ والمشاركة — والإبراز
 * في نتائج البحث بخلفيةٍ هادئةٍ على الكلمات المطابقة.
 *
 * **vc50151 — البند ٣** (توجيه المالك): حُذفت عبارة «قراءة الحديث
 * كاملاً» من الكارت — أيقونة التوسيع [ ] موجودة أصلاً وتؤدي الغرض —
 * **وانُقلا زرّا التكبير/التصغير من الكارت إلى شاشة الحديث الكامل**
 * (بنفس شكل أزرار صفحة عرض الخطبة) — فالكارت أهدأُ والزوم مكانه
 * الصحيح في القراءة الكاملة حيث النص الأساس.
 */
@Composable
private fun HadithCard(
    hadith: HadithEntity,
    bookName: String,
    showBookName: Boolean,
    highlightTerms: List<String>,
    isFavorite: Boolean,
    onToggleFavorite: (Long) -> Unit,
    onShare: (HadithEntity, String) -> Unit,
    onRead: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }
    var truncated by remember { mutableStateOf(false) }
    // **vc50151 — البند ٣**: زرّا تكبير/تصغير الخط نُقلا إلى شاشة الحديث
    // الكامل، فبطاقة القائمة تقرأ بحجم الخط الموحّد ولا أدوات زومٍ هنا
    val ayahFont = NoorUthmani.FAMILY

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.3f)),
        onClick = { if (truncated) expanded = !expanded },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .animateContentSize(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.surfaceVariant,
                    contentColor = scheme.onSurfaceVariant,
                ) {
                    Text(
                        text = if (showBookName) {
                            bookName + " · " + arabicNumberText(hadith.hadith_number)
                        } else {
                            "حديث " + arabicNumberText(hadith.hadith_number)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                hadith.grade?.takeIf { it.isNotBlank() }?.let { grade ->
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = grade,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                hadith.chapter?.takeIf { it.isNotBlank() }?.let { chapter ->
                    Text(
                        text = chapter,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.2f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = hadithAnnotated(hadith.text_ar, highlightTerms, ayahFont),
                style = MaterialTheme.typography.bodyLarge.copy(
                    // **vc50151 — البند ٣** — الخط الموحّد بلا مضاعفٍ محليٍّ
                    lineHeight = MaterialTheme.typography.bodyLarge.fontSize * 1.65f,
                ),
                color = scheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 7,
                overflow = TextOverflow.Ellipsis,
                // النص يملأ عرض البطاقة ويبدأ من اليمين RTL فلا قصاً
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
                onTextLayout = { result ->
                    if (!expanded) truncated = result.hasVisualOverflow
                },
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onToggleFavorite(hadith.id) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) NoorIcons.StarFilled else NoorIcons.StarOutline,
                        contentDescription = if (isFavorite) "إزالة من المفضلة" else "حفظ في المفضلة",
                        tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                        modifier = Modifier.size(23.dp),
                    )
                }
                IconButton(
                    onClick = { onShare(hadith, bookName) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = "مشاركة الحديث",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                // **vc50151 — البند ٣**: زرّا التكبير/التصغير نُقلا من هنا
                // إلى شاشة الحديث الكامل — وفوق رقاقة التوسيع [ ] كما هي
                // فتح الحديث بصفحة كاملة بخطٍ أكبر (alpha44)
                IconButton(
                    onClick = onRead,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        NoorIcons.Expand,
                        contentDescription = "قراءة بملء الشاشة",
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                NoorIcons.Hadith,
                contentDescription = null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "لا توجد نتائج مطابقة",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "جرّب كلمات أخرى أو رقم الحديث أو \"عبارة تامة\" — البحث يفهم التشكيل والهمزات",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** المفضلة الفاضية — دعوة لأول حفظ بالنجمة (alpha38) */
@Composable
private fun EmptyFavorites(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                NoorIcons.StarOutline,
                contentDescription = null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "لا توجد أحاديث محفوظة بعد",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "اضغط النجمة على أي حديث ليُحفظ هنا",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FailedState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                NoorIcons.Hadith,
                contentDescription = null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "تعذر فتح المكتبة",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                onClick = onRetry,
            ) {
                Text(
                    text = "إعادة المحاولة",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}

/**
 * صفحة قراءة الحديث بملء الشاشة (alpha44) — **vc50151 — البند ٣** (توجيه
 * المالك): «شاشة الحديث الكامل تكون بنفس تصميم صفحة عرض الخطبة بالضبط:
 * إطار (برواز) حول النص + النص في المنتصف + محاذاة مناسبة، وأزرار
 * التكبير/التصغير بنفس شكل أزرار صفحة عرض الخطبة» — نقلٌ حرفيٌّ لهندسة
 * KhutbahDisplaySheet: زرّ إكسٍ صغيرٍ أعلى (٢٤dp)، البرواز الثابت ذو
 * الحدّ الأساسي ١٫٥dp يمتدّ على المساحة المتبقية كلها فيكون ثابتَ الأبعاد
 * لا يعرف الزوم، والنص يدور داخله مع الـScroll، ومشاركة الحديث زرٌّ
 * دائريٌّ صغيرٌ في الطرف المقابل للإكس (لا فقيدان لوظيفةٍ قائمة)، وشريط
 * زوم الخط داخل البرواز أسفله (فاصل رفيع + زرّا عدسةٍ دائريان بنفس
 * KhutbahZoomIconButton مرسومتين متجهياً)، واسم الكتاب والرقم عنوانٌ
 * مركزيٌّ بلون الثيم أعلى البرواز عين عنوان الخطبة.
 */
@Composable
fun FullScreenHadithReader(
    hadith: HadithEntity,
    bookName: String,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    // مقياس الخط — يتذكر خلال الجلسة (حفظ الجلسة rememberSaveable)
    // بنفس مدى وخطوة أزرار الخطبة كي يشعر المستخدم بيدٍ واحدة
    var textScale by rememberSaveable { mutableFloatStateOf(READER_SCALE_MIN) }
    val ayahFont = NoorUthmani.FAMILY

    BackHandler(onBack = onDismiss)
    // **vc50152 — إصلاح انزياح البرواز يميناً**: لا نافذة Dialog مستقلة
    // بعد اليوم — التراكب يُرسَمه NoorApp داخل نافذة التطبيق نفسها فوق
    // كل شيء (عين العلاج الجذري للخطبة v2.5.4): النافذة المستقلة مع RTL
    // وedge-to-edge تُنسَّق أعرضَ من الشاشة فينزاح محتواها يميناً عن
    // المنتصف رغم متناظرية الحشوات — والتراكب داخل النافذة لا يُزاح أبداً
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = scheme.background,
    ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // الترويسة — عين صفحة الخطبة: إكسٌ صغيرٌ في البداية
                // وزرّ مشاركةٍ صغيرٌ بنفس الهيئة في النهاية
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(50))
                            .background(scheme.outline.copy(alpha = 0.14f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "إغلاق القراءة",
                            tint = scheme.onSurface.copy(alpha = 0.75f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(50))
                            .background(scheme.outline.copy(alpha = 0.14f))
                            .clickable {
                                val text = buildString {
                                    append('«').append(hadith.text_ar).append('»')
                                    append("\n\n")
                                    append(bookName)
                                    append(" · حديث ")
                                    append(arabicNumberText(hadith.hadith_number))
                                    append("\n\n")
                                    append("من تطبيق نور المسلم")
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            },
                                            "مشاركة الحديث",
                                        ),
                                    )
                                }.onFailure {
                                    android.util.Log.e("HadithScreen", "تعذر فتح وسيط المشاركة", it)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "مشاركة الحديث",
                            tint = scheme.onSurface.copy(alpha = 0.75f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                // **الإطار الثابت (البرواز)** — أمر المالك 2026-12-25 نفسه:
                // صندوقٌ ممتدٌ على المساحة المتبقية كاملةً (weight) بهوامشٍ
                // متساويةٍ يميناً ويساراً وفوقها وتحتها — والإطار داخله
                // fillMaxSize فبُعدُه وموضعُه لا يعرفان الزوم أصلاً،
                // والـScroll داخل الإطار فحجمُ النص يحرك المحتوى لا الحدود
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.surface,
                        border = BorderStroke(1.5.dp, scheme.primary),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Column(Modifier.fillMaxSize()) {
                            // عنوان المركز — اسم الكتاب والرقم عين عنوان الخطبة
                            Text(
                                text = bookName + " · حديث " +
                                    arabicNumberText(hadith.hadith_number),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = MaterialTheme.typography.titleMedium.fontSize * textScale,
                                    lineHeight = MaterialTheme.typography.titleMedium.lineHeight * textScale,
                                ),
                                fontWeight = FontWeight.Bold,
                                color = scheme.primary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                            )
                            // Scroll داخل الإطار — بحشوةٍ داخليةٍ متساويةٍ (٢٠dp)
                            // من كل الجهات فلا يلتصق النص بالبرواز أبداً
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(20.dp),
                            ) {
                                Text(
                                    text = hadithAnnotated(hadith.text_ar, emptyList(), ayahFont),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = (READER_BASE_SP * textScale).sp,
                                        // ارتفاعُ سطرٍ مُرحى كي لا تُقصّ الحركاتُ
                                        // العثمانيةُ العاليةُ أسطرَ الآيات عند الزوم
                                        lineHeight = ((READER_BASE_SP * textScale) * 1.65f).sp,
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                    // ضبطُ الفقرات على الحدَّين معاً (RTL) عين
                                    // نص الخطبة — فلا هامشٌ يغِبّ عن جهةٍ
                                    // ولا نصٌّ يلاصق البرواز
                                    textAlign = TextAlign.Justify,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                hadith.chapter?.takeIf { it.isNotBlank() }?.let { chapter ->
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        text = chapter,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = MaterialTheme.typography.labelMedium.fontSize * textScale,
                                        ),
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                hadith.comment?.takeIf { it.isNotBlank() }?.let { comment ->
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        text = "التحقيق: " + comment,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = MaterialTheme.typography.labelMedium.fontSize * textScale,
                                        ),
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            // شريط زوم الخط — أسفل البرواز من الداخل بنفس
                            // هندسة صفحة الخطبة: فاصلٌ رفيعٌ ثم زرّا العدسة
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(scheme.primary.copy(alpha = 0.15f)),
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
                                    enabled = textScale > READER_SCALE_MIN,
                                    onClick = {
                                        textScale = (textScale - READER_SCALE_STEP)
                                            .coerceAtLeast(READER_SCALE_MIN)
                                    },
                                )
                                Spacer(Modifier.width(16.dp))
                                KhutbahZoomIconButton(
                                    icon = KhutbahZoomInIcon,
                                    contentDescription = "تكبير الخط",
                                    enabled = textScale < READER_SCALE_MAX,
                                    onClick = {
                                        textScale = (textScale + READER_SCALE_STEP)
                                            .coerceAtMost(READER_SCALE_MAX)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
}
