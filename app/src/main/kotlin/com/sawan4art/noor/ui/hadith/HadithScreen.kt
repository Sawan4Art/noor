package com.sawan4art.noor.ui.hadith

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.sawan4art.noor.data.hadith.HadithBookEntity
import com.sawan4art.noor.data.hadith.HadithEntity
import com.sawan4art.noor.domain.hadith.HadithSearch
import com.sawan4art.noor.domain.tasbih.MisbahaMath
import com.sawan4art.noor.ui.icons.NoorIcons
import com.sawan4art.noor.ui.theme.NoorPageTitle
import com.sawan4art.noor.ui.theme.NoorUthmani

/** مدى تكبير خط بطاقات الأحاديث وصفحة القراءة — أرضية لضعاف البصر وسقفٌ معقول */
private const val FONT_SCALE_MIN = 0.85f
private const val FONT_SCALE_MAX = 2f
private const val FONT_SCALE_STEP = 0.15f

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
 */
@Composable
fun HadithScreen(viewModel: HadithViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()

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
    var readingHadith by remember { mutableStateOf<HadithEntity?>(null) }
    LaunchedEffect(state.smartOpen) {
        state.smartOpen?.let {
            readingHadith = it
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
            // رأس قائمة الكتاب — زر الرجوع واسم الكتاب وعدد أحاديثه
            val book = state.books.firstOrNull { it.book_key == state.selectedBookKey }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::onBackToBooks) {
                    Icon(
                        Icons.Filled.ArrowBack,
                        contentDescription = "رجوع إلى مكتبة الكتب",
                        tint = scheme.primary,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = book?.name_ar ?: state.selectedBookKey.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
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
                        onRead = { readingHadith = hadith },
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
                    Spacer(Modifier.height(100.dp)) // مساحة شريط التنقل الزجاجي
                }
            }
        }
    }

    // صفحة القراءة بملء الشاشة — فوق كل شيء (alpha44)
    readingHadith?.let { hadith ->
        FullScreenHadithReader(
            hadith = hadith,
            bookName = bookNames[hadith.book_key].orEmpty(),
            onDismiss = { readingHadith = null },
        )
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
                                    text = "ابحث في الأحاديث… «البخاري ١» أو كلمة أو \"عبارة\"",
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
 * التبويبات الأفقية بقائمة بطاقات رأسية»): كل بطاقة غلافٌ مرسومٌ بالكود
 * كلياً — تدرّج لوني من لون الكتاب المعتمد لدى مولّد القاعدة، فوقه
 * زخرفة إسلامية هندسية خفيفة (نجوم ثمانية متكررة بشفافية)، واسم الكتاب
 * بخطٍ عربيٍّ واضحٍ ومؤلفه وشارة عدد الأحاديث — بلا صورٍ جاهزة.
 */
@Composable
private fun BooksCardList(
    books: List<HadithBookEntity>,
    counts: Map<String, Int>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(books, key = { it.book_key }) { book ->
            BookCoverCard(
                book = book,
                hadithCount = counts[book.book_key] ?: 0,
                onOpen = { onOpen(book.book_key) },
            )
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

/** فاتحة لون نحو الأبيض — أعلى التدرج الدافئ (خلطٌ نحو الأبيض بنسبة [factor]) */
private fun Color.lightened(factor: Float): Color = Color(
    red = red + (1f - red) * factor,
    green = green + (1f - green) * factor,
    blue = blue + (1f - blue) * factor,
    alpha = alpha,
)

/** داكنة لون الغلاف — لنصٍّ مريح التباين فوق الخلفية الفاتحة */
private fun Color.darkened(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

/**
 * بطاقة كتابٍ بغلافٍ مرسومٍ بالكود — **لا صور جاهزة** — **التصميم الدافئ
 * الجديد** (توجيه المالك 2026-12-25: «دافئة وأنيقة بروح إسلامية — تدرجات
 * ناعمة وأفتح، زخرفة رقيقة، لمسة ذهبية، تباين مريح، بدل الداكن ذات
 * المعينات الحادة»):
 * - خلفية تدرّج فاتح دافئ من لون الكتاب (فتّحنا أعلاه كثيراً وأسفله قليلاً).
 * - زخرفة نجومٍ ثمانيةٍ **رقيقة** بلون ذهبيٍّ شفافٍ وبشبكةٍ متباعدةٍ —
 *   بلا معيناتٍ حادةٍ ولا تعبئةٍ ثقيلة.
 * - لمسة ذهبية: شريطٌ علويٌّ رفيع وحلقة ميداليةٌ وسطه، وشارة العدد بإطارٍ
 *   ذهبيٍّ هادئ.
 * - نصٌّ بلون الكتاب الداكن فوق الفاتح — تباينٌ مريحٌ للعين، والمؤلف
 *   بسطرين كاملين بلا قصٍّ ولا «..».
 */
@Composable
private fun BookCoverCard(
    book: HadithBookEntity,
    hadithCount: Int,
    onOpen: () -> Unit,
) {
    val base = Color(book.cover_color)
    val gold = Color(0xFFC8A24B)
    val ink = base.darkened(0.42f)
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, gold.copy(alpha = 0.55f)),
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.height(164.dp)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                // التدرّج الدافئ الفاتح — أعلاه فاتحٌ كثيراً وأسفله أدكن قليلاً
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(base.lightened(0.62f), base.lightened(0.26f)),
                    ),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                )
                // الزخرفة الرقيقة: نجوم ثمانية (مربعان متقاطعان) بلون ذهبيٍّ
                // شفافٍ وشبكةٍ متباعدةٍ وخطٍّ رفيعٍ — دون أي تعبئةٍ ثقيلة
                val step = 64.dp.toPx()
                val starR = 11.dp.toPx()
                var row = 0
                var y = 30.dp.toPx()
                while (y < h) {
                    var x = if (row % 2 == 0) 34.dp.toPx() else 34.dp.toPx() + step / 2
                    while (x < w) {
                        rotate(degrees = 45f, pivot = Offset(x, y)) {
                            drawRect(
                                color = gold.copy(alpha = 0.30f),
                                topLeft = Offset(x - starR, y - starR),
                                size = androidx.compose.ui.geometry.Size(starR * 2, starR * 2),
                                style = Stroke(width = 1.1.dp.toPx()),
                            )
                        }
                        x += step
                    }
                    y += step * 0.78f
                    row++
                }
                // اللمسة الذهبية: شريطٌ علويٌّ رفيع وحلقة ميداليةٌ وسطه
                drawLine(
                    color = gold.copy(alpha = 0.75f),
                    start = Offset(w * 0.10f, 12.dp.toPx()),
                    end = Offset(w * 0.90f, 12.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx(),
                )
                drawCircle(
                    color = gold.copy(alpha = 0.85f),
                    radius = 3.2.dp.toPx(),
                    center = Offset(w / 2f, 12.dp.toPx()),
                )
                drawLine(
                    color = gold.copy(alpha = 0.45f),
                    start = Offset(w * 0.30f, h - 12.dp.toPx()),
                    end = Offset(w * 0.70f, h - 12.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx(),
                )
            }
            Column(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = book.name_ar,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                )
                Spacer(Modifier.height(5.dp))
                // المؤلف بسطرين كاملين بحجمٍ مريح — **بلا قصٍّ ولا «..»**
                // (توجيه المالك 2026-12-25: «عدم قطع اسم المؤلف بكلمةٍ مقطوعة»)
                Text(
                    text = book.author_ar,
                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 17.sp),
                    color = ink.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = gold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, gold.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = MisbahaMath.arabicNumber(hadithCount.toLong()) + " حديثاً",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "فتح الكتاب",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ink.copy(alpha = 0.75f),
                    )
                }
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
    // حجم خط هذه البطاقة — يتذكره التطبيق أثناء التنقل (alpha44)
    var fontScale by rememberSaveable { mutableFloatStateOf(1f) }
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
                    fontSize = (MaterialTheme.typography.bodyLarge.fontSize.value * fontScale).sp,
                    // **v2.5.0 — ارتفاع سطرٍ مناسب** كي لا تتباعد الأسطر
                    lineHeight = (MaterialTheme.typography.bodyLarge.fontSize.value * fontScale * 1.65f).sp,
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
            if (truncated && !expanded) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "قراءة الحديث كاملاً",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRead)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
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
                // أزرار تكبير وتصغير الخط لهذه البطاقة (alpha44/45)
                IconButton(
                    onClick = {
                        fontScale = (fontScale - FONT_SCALE_STEP).coerceAtLeast(FONT_SCALE_MIN)
                    },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        NoorIcons.Minus,
                        contentDescription = "تصغير خط الحديث",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = {
                        fontScale = (fontScale + FONT_SCALE_STEP).coerceAtMost(FONT_SCALE_MAX)
                    },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "تكبير خط الحديث",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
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
 * صفحة قراءة الحديث بملء الشاشة (alpha44): نافذة تمتد على الشاشة كلها،
 * الحديث بخطٍ أساسه أكبر من خط الكارت (٢٠sp) وقابل للتكبير والتصغير،
 * والآيات ﴿ ﴾ بالخط العثماني، وزر إغلاقٍ وزر مشاركة في متناول الإبهام.
 */
@Composable
private fun FullScreenHadithReader(
    hadith: HadithEntity,
    bookName: String,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var fontScale by rememberSaveable { mutableFloatStateOf(1f) }
    val ayahFont = NoorUthmani.FAMILY

    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = scheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp),
            ) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "إغلاق القراءة",
                            tint = scheme.primary,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = scheme.surfaceVariant,
                        contentColor = scheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = bookName + " · حديث " +
                                arabicNumberText(hadith.hadith_number),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = hadithAnnotated(hadith.text_ar, emptyList(), ayahFont),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = (READER_BASE_SP * fontScale).sp,
                            lineHeight = ((READER_BASE_SP * fontScale) * 1.8f).sp,
                        ),
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start,
                    )
                    hadith.chapter?.takeIf { it.isNotBlank() }?.let { chapter ->
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = chapter,
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    hadith.comment?.takeIf { it.isNotBlank() }?.let { comment ->
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "التحقيق: " + comment,
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(40.dp))
                }
                // أدوات الصفحة — تكبير وتصغير ومشاركة
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = {
                            fontScale = (fontScale - FONT_SCALE_STEP).coerceAtLeast(FONT_SCALE_MIN)
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            NoorIcons.Minus,
                            contentDescription = "تصغير خط القراءة",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            fontScale = (fontScale + FONT_SCALE_STEP).coerceAtMost(FONT_SCALE_MAX)
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "تكبير خط القراءة",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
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
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = "مشاركة الحديث",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
