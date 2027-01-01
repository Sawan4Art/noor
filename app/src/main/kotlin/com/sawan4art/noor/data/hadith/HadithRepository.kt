package com.sawan4art.noor.data.hadith

import android.content.Context
import androidx.room.RoomRawQuery
import com.sawan4art.noor.domain.hadith.HadithSearch

/**
 * مستودع مكتبة الأحداث — القراءة فقط فوق قاعدة الـ assets
 * (**النسخة السابعة — isnady المفتوح، بحث FTS5 عبر المحرك المدمج**).
 *
 * أنماط القراءة:
 * - **التصفح**: بلا استعلام — يُرتب بـ (ترتيب الكتاب على الرفّ، تاريخ
 *   الإدراج) — درس alpha57: الترتيب بالمعرف وحده انكسر حين لحق الحديث
 *   الناقص في ذيل الـ id؛ هنا id نفسه يتبع ترتيب مولّد القاعدة فالتسلسل
 *   مصان دون عمود إضافي.
 * - **البحث**: MATCH على فهرس FTS5 الخارجي المحتوى — مرتب **بالصلة
 *   (rank/bm25) أولاً** ثم ترتيب الرفّ (توجيه المالك 2026-12-21:
 *   «ترتيب الأهمية عند البحث، وترتيب الكتاب+رقم الحديث عند التصفح») —
 *   وصيغة MATCH تُكتب باسم الجدول الأصلي حتى مع الاسم المستعار
 *   (سلوك SQLite نفسه الذي ثبتت به صيغة FTS4 قبلاً).
 * - **البحث بالرقم** (alpha38): مطابقة تامة في hadith_number نصّياً.
 *
 * وسيطات الاستعلام تُربَط عبر مُربِّط RoomRawQuery (واجهة KMP: دالة
 * على SQLiteStatement) لا قائمةٍ قديمة — وترتيب الربط يطابق مراتب
 * العلامات في SQL حرفياً.
 *
 * الفلاتر: كتاب واحد أو قائمة كتب (بحث عام متعدد)، درجة، والراوي
 * عمودٌ فارغٌ في isnady ففلترُه يبقى بلا خيارات حتى تتوفر بياناته.
 */
class HadithRepository(context: Context) {

    private val dao = HadithDatabase.get(context).hadithDao()

    suspend fun books(): List<HadithBookEntity> = dao.books()

    /** عدد أحاديث كل كتاب — شارة البطاقة في مكتبة الكتب */
    suspend fun bookCounts(): Map<String, Int> =
        dao.bookCountsRaw(
            RoomRawQuery("SELECT book_key, COUNT(*) AS n FROM hadiths GROUP BY book_key"),
        ).associate { it.book_key to it.n }

    /** قيم الدرجات الموجودة فعلاً — خيارات فلتر الدرجة */
    suspend fun grades(): List<String> =
        dao.stringsRaw(
            RoomRawQuery(
                "SELECT DISTINCT grade AS s FROM hadiths " +
                    "WHERE grade IS NOT NULL AND grade != '' ORDER BY grade",
            ),
        ).map { it.s }

    /** رابط نصي أو NULL بمكان محدد من مُربِّط KMP */
    private fun androidx.sqlite.SQLiteStatement.bindTextOrNull(index: Int, value: String?) {
        if (value == null) bindNull(index) else bindText(index, value)
    }

    /** رابط عددي أو NULL بمكان محدد — باب التصفح/البحث اختياري */
    private fun androidx.sqlite.SQLiteStatement.bindLongOrNull(index: Int, value: Long?) {
        if (value == null) bindNull(index) else bindLong(index, value)
    }

    /**
     * **أبواب الكتاب بترتيب الرفّ** (البند ٢ — توجيه المالك 2027-01-01):
     * من جدول hadith_sections الذي يبنيه المولّد من حدود المصدر الرسمية —
     * بترتيب section_id (= ترتيب الظهور في الكتاب) وبعدّاد كل باب.
     */
    suspend fun sections(bookKey: String): List<HadithSectionEntity> = dao.sections(bookKey)

    /** صفحة تصفح — [bookKey] فارغ يعني كل الكتب و[sectionId] بابٌ داخل
     *  كتابٍ مفتوح (البند ٢) — **الترتيب الرقمي الصارم** بCAST على الرقم
     *  ثم id (أمر المالك 2026-12-25: الترتيب رقمي لا نصي) */
    suspend fun browse(bookKey: String?, sectionId: Long?, limit: Int, offset: Int): List<HadithEntity> =
        dao.searchRaw(
            RoomRawQuery(
                "SELECT h.* FROM hadiths h JOIN hadith_books b ON b.book_key = h.book_key " +
                    "WHERE (? IS NULL OR h.book_key = ?) " +
                    "AND (? IS NULL OR h.section_id = ?) " +
                    "ORDER BY b.display_order, CAST(h.hadith_number AS REAL), h.id LIMIT ? OFFSET ?",
            ) { s ->
                s.bindTextOrNull(1, bookKey)
                s.bindTextOrNull(2, bookKey)
                s.bindLongOrNull(3, sectionId)
                s.bindLongOrNull(4, sectionId)
                s.bindLong(5, limit.toLong())
                s.bindLong(6, offset.toLong())
            },
        )

    /** عدد أحاديث التصفح — عرض «عدد الأحداث» فوق القائمة */
    suspend fun browseCount(bookKey: String?, sectionId: Long? = null): Int =
        dao.countRaw(
            RoomRawQuery(
                "SELECT COUNT(*) AS n FROM hadiths " +
                    "WHERE (? IS NULL OR book_key = ?) AND (? IS NULL OR section_id = ?)",
            ) { s ->
                s.bindTextOrNull(1, bookKey)
                s.bindTextOrNull(2, bookKey)
                s.bindLongOrNull(3, sectionId)
                s.bindLongOrNull(4, sectionId)
            },
        )?.n ?: 0

    /**
     * صفحة نتائج بحث مرتبة بالصلة (rank/bm25) — [expr] تعبير MATCH جاهز
     * من [HadithSearch.matchExpression] والمستدعي يتأكد أنه غير فارغ
     * أولاً. [bookKeys] قائمة كتب الفلتر (فارغة = الكل) و[grade] درجة.
     */
    suspend fun search(
        expr: String,
        bookKeys: List<String>,
        grade: String?,
        sectionId: Long?,
        limit: Int,
        offset: Int,
    ): List<HadithEntity> =
        dao.searchRaw(
            RoomRawQuery(buildSearchSql(bookKeys, sectionId != null)) { s ->
                s.bindSearch(expr, bookKeys, grade, sectionId)
                s.bindLong(nextIndex(bookKeys, sectionId != null), limit.toLong())
                s.bindLong(nextIndex(bookKeys, sectionId != null) + 1, offset.toLong())
            },
        )

    /** عدد نتائج البحث — لعُدّاد «النتائج» ونهاية الترقيم */
    suspend fun searchCount(
        expr: String,
        bookKeys: List<String>,
        grade: String?,
        sectionId: Long? = null,
    ): Int =
        dao.countRaw(
            RoomRawQuery(buildSearchCountSql(bookKeys, sectionId != null)) { s ->
                s.bindSearch(expr, bookKeys, grade, sectionId)
            },
        )?.n ?: 0

    /**
     * SQL العدّ — **لا نفس SQL البحث** (درس اختبار التكامل في مسودة
     * 2.5.3): buildSearchSql تعيد `SELECT h.*` حتى بلا ترقيم فلا يجد
     * كائن CountRow عمودَ n أصلاً فيعود العدد صفراً مع نتائجٍ موجودة.
     * العدّ هنا مستقلٌّ بلا JOIN الكتب (الترتيب وحده ما يحتاجه).
     */
    private fun buildSearchCountSql(bookKeys: List<String>, hasSection: Boolean): String {
        val sb = StringBuilder(
            "SELECT COUNT(*) AS n FROM hadiths h " +
                "JOIN fts_hadiths f ON f.rowid = h.id " +
                "WHERE fts_hadiths MATCH ? ",
        )
        if (bookKeys.isNotEmpty()) {
            sb.append("AND h.book_key IN (")
            sb.append(bookKeys.joinToString(",") { "?" })
            sb.append(") ")
        }
        sb.append("AND (? IS NULL OR h.grade = ?) ")
        if (hasSection) sb.append("AND h.section_id = ?")
        return sb.toString()
    }

    /** ترتيب أول مكانٍ بعد (التعبير + الكتب + الدرجة مرتين + الباب) */
    private fun nextIndex(bookKeys: List<String>, hasSection: Boolean): Int =
        1 + 1 + bookKeys.size + 2 + (if (hasSection) 2 else 0)

    private fun androidx.sqlite.SQLiteStatement.bindSearch(
        expr: String,
        bookKeys: List<String>,
        grade: String?,
        sectionId: Long?,
    ) {
        var i = 1
        bindText(i++, expr)
        bookKeys.forEach { bindText(i++, it) }
        bindTextOrNull(i++, grade)
        bindTextOrNull(i++, grade)
        if (sectionId != null) {
            bindLong(i++, sectionId)
            bindLong(i++, sectionId)
        }
    }

    private fun buildSearchSql(bookKeys: List<String>, hasSection: Boolean): String {
        val sb = StringBuilder(
            "SELECT h.* FROM hadiths h " +
                "JOIN fts_hadiths f ON f.rowid = h.id " +
                "JOIN hadith_books b ON b.book_key = h.book_key " +
                "WHERE fts_hadiths MATCH ? ",
        )
        if (bookKeys.isNotEmpty()) {
            sb.append("AND h.book_key IN (")
            sb.append(bookKeys.joinToString(",") { "?" })
            sb.append(") ")
        }
        sb.append("AND (? IS NULL OR h.grade = ?) ")
        if (hasSection) sb.append("AND h.section_id = ? ")
        sb.append("ORDER BY rank, b.display_order, h.id LIMIT ? OFFSET ?")
        return sb.toString()
    }

    /**
     * **البحث التقريبي** (توجيه المالك: اختياري) — الطبقة الاحتياطية حين
     * يعود الفهرس بلا نتائج: LIKE على text_normalized يجيد الكلمات
     * الملتصقة بحروف الجر («بالكتاب» تحوي «كتاب» وهي توكن واحدٌ لا
     * يمسكه البادئة) — مسحٌ كاملٌ أبطأ فلا يُستدعى إلا بعد فراغ الفهرس،
     * وبنفس فلاتر الكتب والدرجة.
     */
    suspend fun fuzzySearch(
        tokens: List<String>,
        bookKeys: List<String>,
        grade: String?,
        sectionId: Long?,
        limit: Int,
        offset: Int,
    ): List<HadithEntity> =
        dao.searchRaw(
            RoomRawQuery(buildFuzzySql(tokens.size, bookKeys, sectionId != null)) { s ->
                s.bindFuzzy(tokens, bookKeys, grade, sectionId)
                s.bindLong(
                    fuzzyNextIndex(tokens.size, bookKeys, sectionId != null),
                    limit.toLong(),
                )
                s.bindLong(
                    fuzzyNextIndex(tokens.size, bookKeys, sectionId != null) + 1,
                    offset.toLong(),
                )
            },
        )

    /** عدد نتائج البحث التقريبي — لعُدّاد النتائج ونهاية الترقيم */
    suspend fun fuzzySearchCount(
        tokens: List<String>,
        bookKeys: List<String>,
        grade: String?,
        sectionId: Long? = null,
    ): Int =
        dao.countRaw(
            RoomRawQuery(buildFuzzyCountSql(tokens.size, bookKeys, sectionId != null)) { s ->
                s.bindFuzzy(tokens, bookKeys, grade, sectionId)
            },
        )?.n ?: 0

    private fun fuzzyNextIndex(tokenCount: Int, bookKeys: List<String>, hasSection: Boolean): Int =
        tokenCount.coerceAtLeast(1) + bookKeys.size + 2 + (if (hasSection) 2 else 0)

    private fun androidx.sqlite.SQLiteStatement.bindFuzzy(
        tokens: List<String>,
        bookKeys: List<String>,
        grade: String?,
        sectionId: Long?,
    ) {
        var i = 1
        (tokens.ifEmpty { listOf("") }).forEach { bindText(i++, "%$it%") }
        bookKeys.forEach { bindText(i++, it) }
        bindTextOrNull(i++, grade)
        bindTextOrNull(i++, grade)
        if (sectionId != null) {
            bindLong(i++, sectionId)
            bindLong(i++, sectionId)
        }
    }

    private fun buildFuzzySql(
        tokenCount: Int,
        bookKeys: List<String>,
        hasSection: Boolean,
    ): String {
        val sb = StringBuilder(
            "SELECT h.* FROM hadiths h JOIN hadith_books b ON b.book_key = h.book_key WHERE (",
        )
        sb.append((0 until tokenCount.coerceAtLeast(1)).joinToString(" OR ") {
            "h.text_normalized LIKE ?"
        })
        sb.append(") ")
        if (bookKeys.isNotEmpty()) {
            sb.append("AND h.book_key IN (")
            sb.append(bookKeys.joinToString(",") { "?" })
            sb.append(") ")
        }
        sb.append("AND (? IS NULL OR h.grade = ?) ")
        if (hasSection) sb.append("AND h.section_id = ? ")
        sb.append("ORDER BY b.display_order, h.id LIMIT ? OFFSET ?")
        return sb.toString()
    }

    /** SQL العدّ للتقريبي — مستقلٌّ عن SQL البحث (درس searchCount أعلاه) */
    private fun buildFuzzyCountSql(
        tokenCount: Int,
        bookKeys: List<String>,
        hasSection: Boolean,
    ): String {
        val sb = StringBuilder(
            "SELECT COUNT(*) AS n FROM hadiths h WHERE (",
        )
        sb.append((0 until tokenCount.coerceAtLeast(1)).joinToString(" OR ") {
            "h.text_normalized LIKE ?"
        })
        sb.append(") ")
        if (bookKeys.isNotEmpty()) {
            sb.append("AND h.book_key IN (")
            sb.append(bookKeys.joinToString(",") { "?" })
            sb.append(") ")
        }
        sb.append("AND (? IS NULL OR h.grade = ?) ")
        if (hasSection) sb.append("AND h.section_id = ?")
        return sb.toString()
    }

    /**
     * البحث برقم الحديث (alpha38 توجيه المالك) — مطابقة تامة في
     * hadith_number نصّياً مرتبة بترتيب الكتب كما على رفّ المكتبة.
     */
    suspend fun byNumber(
        number: String,
        bookKey: String?,
        sectionId: Long?,
        limit: Int,
        offset: Int,
    ): List<HadithEntity> =
        dao.searchRaw(
            RoomRawQuery(
                "SELECT h.* FROM hadiths h JOIN hadith_books b ON b.book_key = h.book_key " +
                    "WHERE h.hadith_number = ? AND (? IS NULL OR h.book_key = ?) " +
                    "AND (? IS NULL OR h.section_id = ?) " +
                    "ORDER BY b.display_order, h.id LIMIT ? OFFSET ?",
            ) { s ->
                s.bindText(1, number)
                s.bindTextOrNull(2, bookKey)
                s.bindTextOrNull(3, bookKey)
                s.bindLongOrNull(4, sectionId)
                s.bindLongOrNull(5, sectionId)
                s.bindLong(6, limit.toLong())
                s.bindLong(7, offset.toLong())
            },
        )

    /** عدد أحاديث الرقم الواحد — لإظهار «النتائج» وضبط نهاية الترقيم */
    suspend fun countByNumber(number: String, bookKey: String?, sectionId: Long? = null): Int =
        dao.countRaw(
            RoomRawQuery(
                "SELECT COUNT(*) AS n FROM hadiths " +
                    "WHERE hadith_number = ? AND (? IS NULL OR book_key = ?) " +
                    "AND (? IS NULL OR section_id = ?)",
            ) { s ->
                s.bindText(1, number)
                s.bindTextOrNull(2, bookKey)
                s.bindTextOrNull(3, bookKey)
                s.bindLongOrNull(4, sectionId)
                s.bindLongOrNull(5, sectionId)
            },
        )?.n ?: 0

    /**
     * الأحداث المحفوظة — [ids] معرفات بترتيب الحفظ (الأحدث أولاً) فتُعاد
     * بترتيبها نفسه لا بترتيب المعرف. الدفعات تُقطَّع دون حدّ متغيرات
     * SQLite، وصفحات الترقيم تُمرَّر شريحةً جاهزة فلا تحميل كله دفعة.
     */
    suspend fun byIds(ids: List<Long>): List<HadithEntity> {
        if (ids.isEmpty()) return emptyList()
        val rows = ids.chunked(500).flatMap { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            dao.searchRaw(
                RoomRawQuery("SELECT * FROM hadiths WHERE id IN ($placeholders)") { s ->
                    chunk.forEachIndexed { idx, id -> s.bindLong(idx + 1, id) }
                },
            )
        }
        val byId = rows.associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }
}
