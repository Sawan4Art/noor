package com.sawan4art.noor.data.hadith

import android.content.Context
import androidx.room.RoomRawQuery
import com.sawan4art.noor.domain.hadith.HadithSearch

/**
 * مستودع مكتبة الأحاديث — القراءة فقط فوق قاعدة الـ assets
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

    /** صفحة تصفح — [bookKey] فارغ يعني كل الكتب — مرتبة كالرفّ لا كالإدخال */
    suspend fun browse(bookKey: String?, limit: Int, offset: Int): List<HadithEntity> =
        dao.searchRaw(
            RoomRawQuery(
                "SELECT h.* FROM hadiths h JOIN hadith_books b ON b.book_key = h.book_key " +
                    "WHERE (? IS NULL OR h.book_key = ?) " +
                    "ORDER BY b.display_order, h.id LIMIT ? OFFSET ?",
                listOf(bookKey, bookKey, limit, offset),
            ),
        )

    /** عدد أحاديث التصفح — عرض «عدد الأحاديث» فوق القائمة */
    suspend fun browseCount(bookKey: String?): Int =
        dao.countRaw(
            RoomRawQuery(
                "SELECT COUNT(*) AS n FROM hadiths WHERE ? IS NULL OR book_key = ?",
                listOf(bookKey, bookKey),
            ),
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
        limit: Int,
        offset: Int,
    ): List<HadithEntity> =
        dao.searchRaw(
            RoomRawQuery(
                buildSearchSql(bookKeys, includeOrder = true),
                buildSearchArgs(expr, bookKeys, grade, limit, offset),
            ),
        )

    /** عدد نتائج البحث — لعُدّاد «النتائج» ونهاية الترقيم */
    suspend fun searchCount(expr: String, bookKeys: List<String>, grade: String?): Int =
        dao.countRaw(
            RoomRawQuery(
                buildSearchSql(bookKeys, includeOrder = false),
                buildSearchArgs(expr, bookKeys, grade, null, null),
            ),
        )?.n ?: 0

    private fun buildSearchSql(bookKeys: List<String>, includeOrder: Boolean): String {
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
        if (includeOrder) {
            sb.append("ORDER BY rank, b.display_order, h.id LIMIT ? OFFSET ?")
        }
        return sb.toString()
    }

    private fun buildSearchArgs(
        expr: String,
        bookKeys: List<String>,
        grade: String?,
        limit: Int?,
        offset: Int?,
    ): List<Any?> = buildList {
        add(expr)
        addAll(bookKeys)
        add(grade)
        add(grade)
        if (limit != null) {
            add(limit)
            add(offset)
        }
    }

    /**
     * **البحث التقريبي** (توجيه المالك: اختياري) — الطبقة الاحتياطية حين
     * يعود الفهرس بلا نتائج: LIKE على text_normalized يجيد الكلمات
     * الملتصقة بحروف الجر والتعريف («بالكتاب» تحوي «كتاب» وهي توكن
     * واحدٌ لا يمسكه البادئة) — مسحٌ كاملٌ أبطأ فلا يُستدعى إلا بعد
     * فراغ الفهرس، وبنفس فلاتر الكتب والدرجة.
     */
    suspend fun fuzzySearch(
        tokens: List<String>,
        bookKeys: List<String>,
        grade: String?,
        limit: Int,
        offset: Int,
    ): List<HadithEntity> =
        dao.searchRaw(
            RoomRawQuery(
                buildFuzzySql(bookKeys, includeOrder = true),
                buildFuzzyArgs(tokens, bookKeys, grade, limit, offset),
            ),
        )

    /** عدد نتائج البحث التقريبي — لعُدّاد النتائج ونهاية الترقيم */
    suspend fun fuzzySearchCount(tokens: List<String>, bookKeys: List<String>, grade: String?): Int =
        dao.countRaw(
            RoomRawQuery(
                buildFuzzySql(bookKeys, includeOrder = false),
                buildFuzzyArgs(tokens, bookKeys, grade, null, null),
            ),
        )?.n ?: 0

    private fun buildFuzzySql(bookKeys: List<String>, includeOrder: Boolean): String {
        val sb = StringBuilder("SELECT h.* FROM hadiths h JOIN hadith_books b ON b.book_key = h.book_key WHERE (")
        val likes = (0 until maxOf(1, tokens.size)).joinToString(" OR ") { "h.text_normalized LIKE ?" }
        sb.append(likes)
        sb.append(") ")
        if (bookKeys.isNotEmpty()) {
            sb.append("AND h.book_key IN (")
            sb.append(bookKeys.joinToString(",") { "?" })
            sb.append(") ")
        }
        sb.append("AND (? IS NULL OR h.grade = ?) ")
        if (includeOrder) sb.append("ORDER BY b.display_order, h.id LIMIT ? OFFSET ?")
        return sb.toString()
    }

    private fun buildFuzzyArgs(
        tokens: List<String>,
        bookKeys: List<String>,
        grade: String?,
        limit: Int?,
        offset: Int?,
    ): List<Any?> = buildList {
        val toks = tokens.ifEmpty { listOf("") }
        toks.forEach { add("%$it%") }
        addAll(bookKeys)
        add(grade)
        add(grade)
        if (limit != null) {
            add(limit)
            add(offset)
        }
    }

    /**
     * البحث برقم الحديث (alpha38 توجيه المالك) — مطابقة تامة في
     * hadith_number نصّياً مرتبة بترتيب الكتب كما على رفّ المكتبة.
     */
    suspend fun byNumber(number: String, bookKey: String?, limit: Int, offset: Int): List<HadithEntity> =
        dao.searchRaw(
            RoomRawQuery(
                "SELECT h.* FROM hadiths h JOIN hadith_books b ON b.book_key = h.book_key " +
                    "WHERE h.hadith_number = ? AND (? IS NULL OR h.book_key = ?) " +
                    "ORDER BY b.display_order, h.id LIMIT ? OFFSET ?",
                listOf(number, bookKey, bookKey, limit, offset),
            ),
        )

    /** عدد أحاديث الرقم الواحد — لإظهار «النتائج» وضبط نهاية الترقيم */
    suspend fun countByNumber(number: String, bookKey: String?): Int =
        dao.countRaw(
            RoomRawQuery(
                "SELECT COUNT(*) AS n FROM hadiths " +
                    "WHERE hadith_number = ? AND (? IS NULL OR book_key = ?)",
                listOf(number, bookKey, bookKey),
            ),
        )?.n ?: 0

    /**
     * الأحاديث المحفوظة — [ids] معرفات بترتيب الحفظ (الأحدث أولاً) فتُعاد
     * بترتيبها نفسه لا بترتيب المعرف. الدفعات تُقطَّع دون حدّ متغيرات
     * SQLite، وصفحات الترقيم تُمرَّر شريحةً جاهزة فلا تحميل كله دفعة.
     */
    suspend fun byIds(ids: List<Long>): List<HadithEntity> {
        if (ids.isEmpty()) return emptyList()
        val rows = ids.chunked(500).flatMap { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            dao.searchRaw(
                RoomRawQuery(
                    "SELECT * FROM hadiths WHERE id IN ($placeholders)",
                    chunk,
                ),
            )
        }
        val byId = rows.associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }
}
