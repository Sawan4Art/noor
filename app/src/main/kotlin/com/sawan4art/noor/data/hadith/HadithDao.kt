package com.sawan4art.noor.data.hadith

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery

/** صف عددٍ واحد من استعلام COUNT — Room لا يعرف جدول FTS5 فرجع POJO */
data class CountRow(val n: Int)

/** صف (كتاب، عدد أحاديثه) — شارة عدد الأحاديث على بطاقة الكتاب */
data class BookCountRow(val book_key: String, val n: Int)

/** صف نصٍّ واحد — قيم فلاتر البحث (الدرجات) */
data class StringRow(val s: String)

@Dao
interface HadithDao {

    @Query("SELECT * FROM hadith_books ORDER BY display_order")
    suspend fun books(): List<HadithBookEntity>

    @Query("SELECT * FROM hadiths WHERE id = :id")
    suspend fun byId(id: Long): HadithEntity?

    /**
     * البحث والتصفح عبر SQL يُبنى في [HadithRepository] — استعلامات
     * fts_hadiths (فهرس FTS5 خارجي المحتوى داخل ملف الـ assets، محرك
     * SQLite المدمج يفتحه من API 24) لا يعرفها Room لأنه لا يملك كياناً
     * لجدول افتراضي FTS5، لذا RawQuery هو الباب الصحيح: بلا تحقق زمن
     * الترجمة، ومع تتبع تعديل جدول hadiths.
     */
    @RawQuery(observedEntities = [HadithEntity::class])
    suspend fun searchRaw(query: RoomRawQuery): List<HadithEntity>

    @RawQuery(observedEntities = [HadithEntity::class])
    suspend fun countRaw(query: RoomRawQuery): CountRow?

    @RawQuery(observedEntities = [HadithEntity::class])
    suspend fun bookCountsRaw(query: RoomRawQuery): List<BookCountRow>

    @RawQuery(observedEntities = [HadithEntity::class])
    suspend fun stringsRaw(query: RoomRawQuery): List<StringRow>
}
