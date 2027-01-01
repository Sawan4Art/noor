package com.sawan4art.noor.ui.hadith

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sawan4art.noor.data.SettingsRepository
import com.sawan4art.noor.data.hadith.HadithBookEntity
import com.sawan4art.noor.data.hadith.HadithDatabase
import com.sawan4art.noor.data.hadith.HadithEntity
import com.sawan4art.noor.data.hadith.HadithSectionEntity
import com.sawan4art.noor.data.hadith.HadithRepository
import com.sawan4art.noor.domain.hadith.HadithSearch
import com.sawan4art.noor.util.CrashLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * مسؤول مكتبة الأحداث — (**النسخة السابعة — بطاقات الكتب الرأسية والبحث
 * المتقدم FTS5** توجيه المالك 2026-12-21):
 *
 * - **مكتبة الكتب**: بطاقات رأسية فوق بعضها (لا شرائح أفقية) — وضع
 *   selectedBookKey = null — والضغط على بطاقة يفتح أحاديث الكتاب.
 * - **البحث المتقدم**: هدوء ٣٠٠ مللي ثانية ثم MATCH على فهرس FTS5 بعبارة
 *   حرفيةٍ وكلماتٍ ببادئةٍ تلقائيةٍ وAND/OR، بفلاتر الكتب (متعدد) والدرجة،
 *   وترتيب الصلة (rank) أولاً — وعدّ نتائج البحث بالـ COUNT فلا سقف
 *   مخفيّاً بلا معنى.
 * - **الصيغة الذكية**: «البخاري ١» و«صحيح مسلم ١٠٠» و«مسلم حديث ١٠٠»
 *   تفتح الحديث برقمه في كتابه مباشرة (أول نتيجةٍ في القارئ الكامل)،
 *   واسم الكتاب بلا رقمٍ يفتح الكتاب نفسه.
 * - **البحث التقريبي**: فراغ الفهرس يلجأ لمسار LIKE يصيد الكلمات
 *   الملتصقة بحروف الجر («بالكتاب») — اختياريٌ ومرئيٌ في الواجهة.
 * - **المفضلة**: شريحة النجمة — بترتيب الحفظ الأحدث أولاً.
 * - **تاريخ البحث**: DataStore محلياً فقط (٢٠ استعلاماً).
 * - **ترقية القاعدة**: أول فتحٍ بعد التحديث يمسح مفضلة الأحاديث القديمة
 *   (معرفات isnady لا تطابق القديمة — أمر المالك: امسحها إن تعذرت
 *   المطابقة) — وسمٌ واحدٌ في Preferences ثم لا يعاد.
 */
class HadithViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val PAGE_SIZE = 30
        private const val SEARCH_CAP = 300
        private const val DEBOUNCE_MS = 300L
        private const val HISTORY_CAP = 20
        private const val FUZZY_MIN_TOKENS = 2
    }

    data class HadithUiState(
        val books: List<HadithBookEntity> = emptyList(),
        val bookCounts: Map<String, Int> = emptyMap(),
        val query: String = "",
        /** بطاقة الكتب الرأسية (null) أو قائمة أحاديث كتابٍ مفروح (مفتاحه) */
        val selectedBookKey: String? = null,
        /** **أبواب الكتاب المفتوح** بترتيب المصدر (البند ٢ — توجيه المالك) */
        val sections: List<HadithSectionEntity> = emptyList(),
        /** الباب المفتوح — فارغ يعني صفحة الأبواب أو الكتاب كله */
        val selectedSectionId: Long? = null,
        val items: List<HadithEntity> = emptyList(),
        /** عدد أحاديث التصفح أو نتائج البحث — فارغ عند الإخفاق (-1) */
        val totalCount: Int = 0,
        val isSearching: Boolean = false,
        /** الاستعلام رقماً خالصاً أو صيغةً ذكيةٍ برقم — التحميل من hadith_number */
        val isNumberSearch: Boolean = false,
        /** كتب الصيغة الذكية المكتشفة — للمعلومة تحت البحث */
        val smartBooks: Set<String> = emptySet(),
        /** وضع قائمة المفضلة — شريحة النجمة في أول صف الفلترة */
        val favoritesMode: Boolean = false,
        /** معرفات المحفوظ بترتيب الحفظ الأحدث أولاً */
        val favoriteIds: List<Long> = emptyList(),
        /** فلاتر البحث المتقدم — كتب متعددة ودرجة */
        val filterBookKeys: Set<String> = emptySet(),
        val filterGrade: String? = null,
        val availableGrades: List<String> = emptyList(),
        /** تاريخ البحث المحلي — مقترحات تحت الحقل الفارغ */
        val history: List<String> = emptyList(),
        /** كلمات الإبراز في نتائج البحث */
        val highlightTerms: List<String> = emptyList(),
        /** النتائج من المسار التقريبي لا الفهرس — للمعلومة تحت البحث */
        val fuzzyUsed: Boolean = false,
        val loading: Boolean = true,
        val canLoadMore: Boolean = false,
        /** بلغ سقف نتائج البحث — تظهر رسالة «جرّب كلمات أدق» */
        val capped: Boolean = false,
        val failed: Boolean = false,
        /** الصيغة الذكية وجدت حديثاً واحداً — يُفتح في القارئ فوراً */
        val smartOpen: HadithEntity? = null,
        /** تزيد مع كل تحميل جديد — الشاشة تمرر القائمة لأعلى حينها */
        val resetToken: Int = 0,
    )

    private data class BrowsePage(
        val items: List<HadithEntity>,
        val total: Int,
        val numberSearch: Boolean = false,
        val fuzzy: Boolean = false,
        val smartBooks: Set<String> = emptySet(),
        val highlight: List<String> = emptyList(),
        val capped: Boolean = false,
    )

    /**
     * المستودع بالبناء الكسول (درس انهيار التبويب في مسودة 2.5.3): كان
     * يُبنى حقلياً على الخيط الرئيسي أثناء تركيب الشاشة نفسها — بناء
     * Room والمحرك المدمج وحذف نسخة القاعدة القديمة كلها كانت تُقام
     * هناك بلا حمايةٍ فأي فشلٍ فيها يخرج بالتطبيق كله. الآن أول استعمال
     * يقع داخل مسارات runCatching الجاهزة فيُظهر شاشة الإخفاق بدل
     * انهيار العملية، ويُوثَّق السبب في دفتر الأعطال.
     */
    private val repository: HadithRepository by lazy { HadithRepository(application) }
    private val settings = SettingsRepository(application)
    private val _state = MutableStateFlow(HadithUiState())
    val state: StateFlow<HadithUiState> = _state.asStateFlow()

    private val queryFlow = MutableStateFlow("")
    private var loadJob: Job? = null
    private var loadMoreRunning = false
    private var favoritesCleared = false
    /** مفتاح آخر تحميلٍ اكتمل بنجاح — تحميلٌ بنفس المفتاح يُتخطى بلا مسّ */
    private var lastReloadKey: String? = null

    init {
        viewModelScope.launch {
            runCatching {
                val loaded = repository
                _state.update {
                    it.copy(
                        books = loaded.books(),
                        bookCounts = loaded.bookCounts(),
                        availableGrades = loaded.grades(),
                        // بطاقات الكتب لا تحتاج صفحة التصفح — تظهر فور تجهيز
                        // الكتب بدل انتظار التحميل المؤجَّل (جلتش ظهور القائمة
                        // ثم اختفاؤها ثلاثمائة مللي ثانية بعد الفتح)
                        loading = false,
                    )
                }
                // نجاح أول قراءةٍ = النسخ من الأصل تم — وسم النسخة يُقام
                // هنا لا عند البناء (درس انهيار التبويب: كان الوسم يُكتب
                // قبل نجاح الفتح فتعلق نسخةٌ تالفة بلا إعادة بناء أبداً)
                HadithDatabase.markInstalledNow(application)
            }.onFailure {
                android.util.Log.e("HadithViewModel", "تعذر تحميل مكتبة الكتب", it)
                CrashLog.note("HadithViewModel: تعذر تحميل مكتبة الكتب", it)
                _state.update { it.copy(failed = true, loading = false) }
            }
        }
        // ترقية القاعدة v6→v7: معرفات المفضلة القديمة ميتة — مسحٌ مرةً واحدة
        if (HadithDatabase.upgradePending(application) && !favoritesCleared) {
            favoritesCleared = true
            viewModelScope.launch {
                runCatching { settings.clearHadithFavorites() }
                    .onFailure {
                        android.util.Log.e("HadithViewModel", "تعذر مسح مفضلة القاعدة القديمة", it)
                    }
            }
        }
        // قائمة المفضلة تعيش في DataStore — أي حفظ أو حذف يجددها هنا
        viewModelScope.launch {
            settings.favoriteHadithIds.collect { ids ->
                val previous = _state.value.favoriteIds
                _state.update { it.copy(favoriteIds = ids) }
                // حذف من قائمة المفضلة المفتوحة يُسقط الكارت فوراً
                if (previous != ids && _state.value.favoritesMode &&
                    _state.value.query.isBlank()
                ) {
                    reload()
                }
            }
        }
        viewModelScope.launch {
            settings.hadithSearchHistory.collect { history ->
                _state.update { it.copy(history = history) }
            }
        }
        // انطلاق أول تحميل + البحث المؤجَّل: آخر قيمة بعد هدوئها هي التي تُحمَّل
        viewModelScope.launch {
            queryFlow.debounce(DEBOUNCE_MS).collectLatest { reload() }
        }
    }

    /** كل ضغطة تُحدّث الحقل فوراً وتعيد توقيت التحميل المؤجَّل */
    fun onQueryChange(query: String) {
        _state.update { it.copy(query = query) }
        queryFlow.value = query
    }

    /**
     * فتح بطاقة كتاب — تحميل فوري بلا انتظار هدوء البحث، وبخروجٍ من
     * المفضلة والفلاتر (الفلاتر للبحث العام لا رفّ الكتاب).
     */
    fun onBookOpen(bookKey: String) {
        val current = _state.value
        if (current.selectedBookKey == bookKey && !current.favoritesMode &&
            current.sections.isNotEmpty()
        ) {
            return
        }
        _state.update {
            it.copy(
                selectedBookKey = bookKey,
                selectedSectionId = null,
                favoritesMode = false,
                filterBookKeys = emptySet(),
                filterGrade = null,
            )
        }
        // **أبواب الكتاب أولاً** (البند ٢): عند فتح أي كتاب تُعرض قائمة
        // أقسامه مرتبةً بالترتيب الصحيح حسب المصدر
        viewModelScope.launch {
            runCatching { repository.sections(bookKey) }
                .onSuccess { loaded ->
                    _state.update { if (it.selectedBookKey == bookKey) it.copy(sections = loaded) else it }
                }
                .onFailure {
                    android.util.Log.e("HadithViewModel", "تعذر تحميل أبواب الكتاب", it)
                    _state.update { if (it.selectedBookKey == bookKey) it.copy(sections = emptyList()) else it }
                }
        }
        reload()
    }

    /**
     * **فتح بابٍ من أبواب الكتاب** (البند 2) — أحاديث الباب بترتيبها
     * الصحيح، والبحث داخل الحقل يصير محصوراً بهذا الباب فقط، وnull
     * يعود لكل أحاديث الكتاب.
     */
    fun onSectionSelect(sectionId: Long?) {
        if (_state.value.selectedSectionId == sectionId) return
        _state.update { it.copy(selectedSectionId = sectionId) }
        reload()
    }

    /** الرجوع من الباب إلى قائمة أبواب الكتاب */
    fun onBackToSections() {
        onSectionSelect(null)
    }

    /** الرجوع إلى بطاقات الكتب — **الرجوع دائماً إلى مكتبة الكتب النظيفة**
     *  (بلاغ المالك 2026-12-25: «عند الرجوع من كتاب يرجع من صفحة الأحاديث
     *  كلها — المفروض يرجع إلى صفحة الكتب»): البحث الداخلي وفلاتره ووضع
     *  المفضلة تُمسح كلها فتظهر بطاقات الكتب الخمسة لا قائمة كل الأحاديث */
    fun onBackToBooks() {
        if (_state.value.selectedBookKey == null) return
        queryFlow.value = ""
        _state.update {
            it.copy(
                selectedBookKey = null,
                selectedSectionId = null,
                sections = emptyList(),
                query = "",
                filterBookKeys = emptySet(),
                filterGrade = null,
                favoritesMode = false,
                isSearching = false,
            )
        }
        reload()
    }

    /** شريحة المفضلة — تبديل وضع القائمة المحفوظة وإعادة التحميل فوراً */
    fun onFavoritesToggle() {
        val entering = !_state.value.favoritesMode
        _state.update {
            it.copy(
                favoritesMode = entering,
                // المفضلة قائمة مستقلة — لا رفّ كتاب داخلها
                selectedBookKey = if (entering) null else it.selectedBookKey,
            )
        }
        reload()
    }

    /** تبديل كتابٍ في فلتر البحث العام (متعدد الاختيار) */
    fun onFilterBookToggle(bookKey: String) {
        val current = _state.value.filterBookKeys
        val next = if (bookKey in current) current - bookKey else current + bookKey
        _state.update { it.copy(filterBookKeys = next) }
        reload()
    }

    /** اختيار درجة الفلتر — الضعف نفسه يلغيها */
    fun onFilterGrade(grade: String?) {
        if (_state.value.filterGrade == grade) return
        _state.update { it.copy(filterGrade = grade) }
        reload()
    }

    /** تفريغ كل فلاتر البحث وإعادة التحميل */
    fun onClearFilters() {
        if (_state.value.filterBookKeys.isEmpty() && _state.value.filterGrade == null) return
        _state.update { it.copy(filterBookKeys = emptySet(), filterGrade = null) }
        reload()
    }

    /** استعلام من التاريخ أو الاقتراح — حقل البحث يمتلئ ويبحث فوراً */
    fun onHistoryPick(query: String) {
        _state.update { it.copy(query = query) }
        queryFlow.value = query
        reload()
    }

    fun onHistoryClear() {
        viewModelScope.launch {
            runCatching { settings.clearHadithSearchHistory() }
                .onFailure { android.util.Log.e("HadithViewModel", "تعذر تفريغ تاريخ البحث", it) }
        }
    }

    /** نجمة كارت — حفظ أو إخراج، والحالة تعود من تدفّق DataStore نفسها */
    fun toggleFavorite(id: Long) {
        val saved = id in _state.value.favoriteIds
        viewModelScope.launch {
            if (saved) settings.removeHadithFavorite(id) else settings.addHadithFavorite(id)
        }
    }

    fun retry() = reload(force = true)

    /** استهلاك فتح الصيغة الذكية بعد عرضه في القارئ */
    fun consumeSmartOpen() {
        _state.update { it.copy(smartOpen = null) }
    }

    /** بلغ المستخدم آخر القائمة — صفحة تالية من النتائج نفسها */
    fun loadMore() {
        val current = _state.value
        if (current.loading || !current.canLoadMore || loadMoreRunning) return
        loadMoreRunning = true
        viewModelScope.launch {
            val offset = current.items.size
            val request = runCatching {
                when {
                    current.favoritesMode && current.query.trim().isEmpty() -> {
                        val pageIds = current.favoriteIds.drop(offset).take(PAGE_SIZE)
                        repository.byIds(pageIds) to pageIds.size
                    }
                    current.isNumberSearch ->
                        loadNumberPage(current, offset)
                    current.isSearching && !current.fuzzyUsed ->
                        loadSearchPage(current, offset)
                    else ->
                        repository.browse(
                            current.selectedBookKey,
                            current.selectedSectionId,
                            PAGE_SIZE,
                            offset,
                        ) to PAGE_SIZE
                }
            }
            request.fold(
                onSuccess = { (more, requested) ->
                    _state.update { state ->
                        val items = state.items + more
                        val exhausted = state.favoritesMode && state.query.trim().isEmpty() &&
                            items.size >= state.favoriteIds.size
                        state.copy(
                            items = items,
                            canLoadMore = !exhausted &&
                                requested > 0 &&
                                more.size == requested &&
                                items.size < state.totalCount &&
                                (!state.isSearching || items.size < SEARCH_CAP),
                            capped = state.isSearching && items.size >= SEARCH_CAP,
                        )
                    }
                },
                onFailure = {
                    android.util.Log.e("HadithViewModel", "تعذر تحميل صفحة تالية", it)
                    _state.update { it.copy(failed = true, canLoadMore = false) }
                },
            )
            loadMoreRunning = false
        }
    }

    private suspend fun loadNumberPage(current: HadithUiState, offset: Int): Pair<List<HadithEntity>, Int> {
        val number = HadithSearch.pureNumber(current.query.trim()) ?: return emptyList<HadithEntity>() to 0
        val page = repository.byNumber(
            number,
            current.selectedBookKey,
            current.selectedSectionId,
            PAGE_SIZE,
            offset,
        )
        return page to PAGE_SIZE
    }

    private suspend fun loadSearchPage(current: HadithUiState, offset: Int): Pair<List<HadithEntity>, Int> {
        val expr = HadithSearch.matchExpression(current.query.trim())
            ?: return emptyList<HadithEntity>() to 0
        val limit = minOf(PAGE_SIZE, SEARCH_CAP - offset)
        return if (current.fuzzyUsed) {
            repository.fuzzySearch(
                HadithSearch.highlightTokens(current.query.trim()),
                current.filterBookKeys.toList(),
                current.filterGrade,
                current.selectedSectionId,
                limit,
                offset,
            ) to limit
        } else {
            repository.search(
                expr,
                current.filterBookKeys.toList(),
                current.filterGrade,
                current.selectedSectionId,
                limit,
                offset,
            ) to limit
        }
    }

    /**
     * إلغاء أي تحميل جارٍ وبدء صفحة أولى جديدة من الحالة الحالية.
     * **حماية الجلتش (درس انهيار التبويب)**: التحميل المؤجَّل بعد هدوء
     * الحقل كان يعيد التحميل دائماً حتى بلا أي تغييرٍ حقيقي — فيمسح
     * القائمة ويقلب loading فتختفي بطاقات الكتب الظاهرة وتعود بعد
     * لحظة (وميضٌ كامل عند كل فتحٍ للتبويب). الآن التحميل بنفس مفتاح
     * الحالة الذي اكتمل للتو يُتخطى صامتاً، و[force] يتجاوز التخطي
     * لإعادة المحاولة بعد الإخفاق.
     */
    private fun reload(force: Boolean = false) {
        val snapshot = _state.value
        val key = reloadKey(
            favoritesMode = snapshot.favoritesMode,
            favoriteIds = snapshot.favoriteIds,
            bookKey = snapshot.selectedBookKey,
            sectionId = snapshot.selectedSectionId,
            query = snapshot.query.trim(),
            books = snapshot.filterBookKeys,
            grade = snapshot.filterGrade,
        )
        if (!force && key == lastReloadKey) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = true,
                    failed = false,
                    items = emptyList(),
                    totalCount = 0,
                    isSearching = snapshot.query.trim().isNotEmpty(),
                    isNumberSearch = false,
                    canLoadMore = false,
                    capped = false,
                    fuzzyUsed = false,
                    smartBooks = emptySet(),
                    highlightTerms = emptyList(),
                    resetToken = it.resetToken + 1,
                )
            }
            runCatching {
                when {
                    // المفضلة بلا بحث — بترتيب الحفظ الأحدث أولاً
                    snapshot.favoritesMode && snapshot.query.trim().isEmpty() ->
                        BrowsePage(
                            repository.byIds(snapshot.favoriteIds.take(PAGE_SIZE)),
                            snapshot.favoriteIds.size,
                        )
                    snapshot.query.trim().isEmpty() ->
                        BrowsePage(
                            repository.browse(
                                snapshot.selectedBookKey,
                                snapshot.selectedSectionId,
                                PAGE_SIZE,
                                0,
                            ),
                            repository.browseCount(snapshot.selectedBookKey, snapshot.selectedSectionId),
                        )
                    else -> searchPage(
                        snapshot.query.trim(),
                        snapshot.selectedBookKey,
                        snapshot.selectedSectionId,
                        snapshot.favoritesMode,
                        snapshot.favoriteIds,
                    )
                }
            }.fold(
                onSuccess = { page ->
                    lastReloadKey = key
                    _state.update { state ->
                        state.copy(
                            loading = false,
                            items = page.items,
                            totalCount = page.total,
                            isNumberSearch = page.numberSearch,
                            fuzzyUsed = page.fuzzy,
                            smartBooks = page.smartBooks,
                            highlightTerms = page.highlight,
                            capped = page.capped,
                            canLoadMore = page.items.size < page.total &&
                                (!state.isSearching || page.items.size < SEARCH_CAP),
                        )
                    }
                    // بحثٌ نصيٌّ ناجح يُسجَّل في التاريخ المحلي (٢٠ استعلاماً)
                    if (!page.numberSearch && !page.fuzzy && snapshot.query.trim().isNotEmpty() &&
                        page.total > 0 && _state.value.filterBookKeys.isEmpty()
                    ) {
                        runCatching { settings.addHadithSearchHistory(snapshot.query.trim()) }
                    }
                },
                onFailure = {
                    android.util.Log.e("HadithViewModel", "تعذر تحميل مكتبة الأحداث", it)
                    CrashLog.note("HadithViewModel: تعذر تحميل مكتبة الأحداث", it)
                    _state.update { it.copy(loading = false, failed = true) }
                },
            )
        }
    }

    /** مفتاح حالة التحميل — يُبنى من كل ما يحوّل نتيجته فلا يتساوى مفتاحان مختلفان */
    private fun reloadKey(
        favoritesMode: Boolean,
        favoriteIds: List<Long>,
        bookKey: String?,
        sectionId: Long?,
        query: String,
        books: Set<String>,
        grade: String?,
    ): String = listOf(
        favoritesMode.toString(),
        bookKey ?: "-",
        sectionId?.toString() ?: "-",
        query,
        books.sorted().joinToString(","),
        grade ?: "-",
        favoriteIds.hashCode().toString(),
    ).joinToString("|")

    private suspend fun searchPage(
        query: String,
        bookKey: String?,
        sectionId: Long?,
        favoritesMode: Boolean,
        favoriteIds: List<Long>,
    ): BrowsePage {
        val favFilter: (HadithEntity) -> Boolean =
            if (favoritesMode) ({ it.id in favoriteIds }) else ({ true })

        // ١) الصيغة الذكية: «البخاري ١» / «صحيح مسلم ١٠٠» / «مسلم حديث ١٠٠»
        val smart = HadithSearch.smartQuery(query)
        if (smart != null) {
            // اسم الكتاب بلا رقمٍ — يفتح الكتاب نفسه (بأبوابه إذا كان مفتوحاً)
            if (smart.number == null && smart.bookKeys.size == 1 && !favoritesMode) {
                val only = smart.bookKeys.first()
                return BrowsePage(
                    repository.browse(only, sectionId, PAGE_SIZE, 0),
                    repository.browseCount(only, sectionId),
                    smartBooks = smart.bookKeys,
                )
            }
            if (smart.number != null) {
                // رقمٌ وكتبٌ صريحة — افتح الحديث مباشرة أو أول نتيجة
                val raw = smart.bookKeys.flatMap { book ->
                    repository.byNumber(smart.number, book, sectionId, SEARCH_CAP, 0)
                }.ifEmpty {
                    repository.byNumber(smart.number, null, sectionId, SEARCH_CAP, 0)
                }
                val filtered = raw.filter(favFilter)
                if (filtered.isNotEmpty()) {
                    // فتحٌ مباشر: نتيجةٌ واحدةٌ خارج المفضلة تفتح القارئ فوراً
                    if (filtered.size == 1 && !favoritesMode) {
                        _state.update { it.copy(smartOpen = filtered.first()) }
                    }
                    return BrowsePage(
                        filtered,
                        filtered.size,
                        numberSearch = true,
                        smartBooks = smart.bookKeys,
                        highlight = HadithSearch.highlightTokens(query),
                    )
                }
                // الرقم غير موجود بالكتب المذكورة — أرجع للبحث النصي العادي
            }
        }

        // ٢) رقمٌ خالص أو «حديث ٥» — مطابقة تامة بالرقم من كل الكتب
        val number = HadithSearch.pureNumber(query)
        if (number != null && smart == null) {
            val raw = repository.byNumber(number, bookKey, sectionId, SEARCH_CAP, 0)
            val filtered = raw.filter(favFilter)
            return BrowsePage(
                filtered,
                filtered.size,
                numberSearch = true,
                highlight = HadithSearch.highlightTokens(query),
            )
        }

        // ٣) البحث النصي على الفهرس — بفلاتر الكتب والدرجة وترتيب الصلة
        val expr = HadithSearch.matchExpression(query)
        if (expr != null) {
            val keys = when {
                favoritesMode -> emptyList()
                smart?.bookKeys?.isNotEmpty() == true -> smart.bookKeys.toList()
                else -> _state.value.filterBookKeys.toList()
            }
            val grade = if (favoritesMode) null else _state.value.filterGrade
            val scope = if (favoritesMode) null else _state.value.selectedSectionId
            val limit = if (favoritesMode) SEARCH_CAP else minOf(PAGE_SIZE, SEARCH_CAP)
            val raw = repository.search(expr, keys, grade, scope, limit, 0)
            val filtered = raw.filter(favFilter)
            if (filtered.isNotEmpty()) {
                return BrowsePage(
                    filtered,
                    if (favoritesMode) filtered.size else repository.searchCount(expr, keys, grade, scope),
                    smartBooks = smart?.bookKeys ?: emptySet(),
                    highlight = HadithSearch.highlightTokens(query),
                    capped = false,
                )
            }
        }

        // ٤) البحث التقريبي — فراغ الفهرس يلجأ لمسار LIKE (كلمات ملتصقة)
        val fuzzyTokens = HadithSearch.highlightTokens(query)
            .filter { it.length >= FUZZY_MIN_TOKENS }
        if (fuzzyTokens.isNotEmpty()) {
            val keys = when {
                favoritesMode -> emptyList()
                smart?.bookKeys?.isNotEmpty() == true -> smart.bookKeys.toList()
                else -> _state.value.filterBookKeys.toList()
            }
            val grade = if (favoritesMode) null else _state.value.filterGrade
            val scope = if (favoritesMode) null else _state.value.selectedSectionId
            val limit = if (favoritesMode) SEARCH_CAP else minOf(PAGE_SIZE, SEARCH_CAP)
            val raw = repository.fuzzySearch(fuzzyTokens, keys, grade, scope, limit, 0)
            val filtered = raw.filter(favFilter)
            return BrowsePage(
                filtered,
                if (favoritesMode) filtered.size else repository.fuzzySearchCount(fuzzyTokens, keys, grade, scope),
                fuzzy = true,
                smartBooks = smart?.bookKeys ?: emptySet(),
                highlight = fuzzyTokens,
            )
        }

        // ٥) استعلام من علاماتٍ فقط — يتصرف كالتصفح
        return BrowsePage(
            repository.browse(bookKey, sectionId, PAGE_SIZE, 0),
            repository.browseCount(bookKey, sectionId),
        )
    }
}
