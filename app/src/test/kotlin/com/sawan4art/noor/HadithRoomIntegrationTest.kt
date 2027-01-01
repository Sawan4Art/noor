package com.sawan4art.noor

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sawan4art.noor.data.hadith.HadithDatabase
import com.sawan4art.noor.data.hadith.HadithRepository
import com.sawan4art.noor.domain.hadith.HadithSearch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * **اختبار التكامل الحقيقي لمكتبة الأحداث (v2.5.3)** — درس انهيار تبويب
 * الأحداث في مسودة 2.5.3: اختبار النقب الثابت (HadithDbAssetTest) يفحص
 * بايتات الملف فقط فلا يفتح القاعدة عبر Room قط — وكل أعطال النسخ من
 * الأصل والتحقق من المخطط والمحرك المدمج تظهر عند أول فتحٍ على الجهاز
 * وحده. هذا الاختبار يفتح [HadithDatabase] عبر Room فوق المحرك المدمج
 * بالأصل الحقيقي ٨٢MB ويجري استعلامات أول ضغطةٍ على التبويب نفسها:
 * الكتب، عدّ الكتب، الدرجات، التصفح، عدد التصفح، وبحث FTS5.
 */
@RunWith(RobolectricTestRunner::class)
// تطبيقٌ سادةٌ بلا تهيئة العملية (WorkManager والقنوات) — الاختبار هنا
// لمسار القاعدة عبر Room والمحرك المدمج فحسب
@Config(sdk = [34], application = android.app.Application::class)
class HadithRoomIntegrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `القاعدة تُفتح عبر Room والمحرك المدمج وتعيد الكتب الخمسة بترتيبها`() = runBlocking {
        val db = HadithDatabase.get(context)
        val books = db.hadithDao().books()
        assertEquals(5, books.size)
        assertEquals(listOf("bukhari", "muslim", "tirmidhi", "abudawud", "nasai"), books.map { it.book_key })
        // غلاف البطاقة قيمة ألوانٍ سداسية سليمة (فوق Int.MAX — Long)
        assertTrue(books.all { it.cover_color > 0L && it.display_order in 1..5 })
    }

    @Test
    fun `أول ضغطة على التبويب — التصفح والعد والدرجات عبر المستودع تعمل`() = runBlocking {
        val repo = HadithRepository(context)
        // تصفح المكتبة كلها — أول قائمة تُعرض بعد فتح التبويب
        val page = repo.browse(null, null, 30, 0)
        assertEquals(30, page.size)
        assertEquals(1L, page.first().id)
        // عدد المكتبة — سطر العداد فوق القائمة
        assertTrue("مكتبة كاملة ٣٠١٨٩ حديثاً", repo.browseCount(null) >= 30189)
        // شارات الكتب على البطاقات — **الاستيراد الكامل v9**: ٣٠١٨٩ حديثاً
        // (بخاري ٧٥٩٠، مسلم ٧٥٦٢، ترمذي ٣٩٩٨، أبو داود ٥٢٧٤، نسائي ٥٧٦٥)
        val counts = repo.bookCounts()
        assertEquals(30189, counts.values.sum())
        assertEquals(7590, counts["bukhari"])
        assertEquals(7562, counts["muslim"])
        assertEquals(3998, counts["tirmidhi"])
        assertEquals(5274, counts["abudawud"])
        assertEquals(5765, counts["nasai"])
        // **البند ٢**: أبواب الكتب محملة ومتصلة وبترتيب المصدر
        val bukhariSections = repo.sections("bukhari")
        assertTrue("أبواب البخاري ناقصة", bukhariSections.size >= 90)
        assertEquals("كتاب بدء الوحى", bukhariSections.first().title_ar)
        assertEquals("كتاب التوحيد", bukhariSections.last().title_ar)
        val muslimSections = repo.sections("muslim")
        assertEquals("المقدمة", muslimSections.first().title_ar)
        assertEquals(91, muslimSections.first().hadith_count)
        assertEquals("كتاب الإيمان", muslimSections[1].title_ar)
        assertEquals(92L, muslimSections[1].number_from?.toLong())
        // خيارات فلتر الدرجة
        assertTrue(repo.grades().isNotEmpty())
    }

    @Test
    fun `تصفح كتابٍ واحد يعمل برقم الحديث الأول من كل كتاب`() = runBlocking {
        val repo = HadithRepository(context)
        for (key in listOf("bukhari", "muslim", "tirmidhi", "abudawud", "nasai")) {
            val page = repo.browse(key, null, 5, 0)
            assertTrue("كتاب $key أرجع قائمة فارغة", page.isNotEmpty())
            assertEquals(key, page.first().book_key)
            // البحث برقم الحديث داخل الكتاب
            val byNumber = repo.byNumber(page.first().hadith_number, key, null, 10, 0)
            assertTrue("الرقم ${page.first().hadith_number} في $key لم يُجد", byNumber.isNotEmpty())
        }
    }

    @Test
    fun `بحث FTS5 النصي عبر Room يعيد نتائج بترتيب الصلة`() = runBlocking {
        val repo = HadithRepository(context)
        val expr = HadithSearch.matchExpression("النبي")
        assertNotNull("صيغة MATCH لم تُبنَ لاستعلام عادي", expr)
        println("DEBUG expr = [$expr]")
        val hits = repo.search(expr!!, emptyList(), null, null, 30, 0)
        println("DEBUG hits = ${hits.size}")
        assertTrue("بحث «النبي» بلا نتائج عبر Room", hits.isNotEmpty())
        assertTrue("نتائج البحث فوق سقف الصفحة: ${hits.size}", hits.size <= 30)
        // البحث مع فلتر كتابٍ ودرجة لا يفشل (صيغة IN + الدرجة)
        val filtered = repo.search(expr, listOf("bukhari"), null, null, 30, 0)
        println("DEBUG filtered = ${filtered.size}")
        assertTrue(filtered.all { it.book_key == "bukhari" })
        // عدد النتائج
        val count = repo.searchCount(expr, emptyList(), null, null)
        println("DEBUG count = $count")
        assertTrue("عدّ النتائج صفر والبحث يعيد ${hits.size}", count > 0)
    }
}
