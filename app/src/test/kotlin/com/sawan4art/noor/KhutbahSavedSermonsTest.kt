package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahSavedSermon
import com.sawan4art.noor.domain.khutbah.KhutbahSavedSermons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات عمليات الخطب المحفوظة النقية (أمر المالك 2026-12-29 البند ٦):
 * الإضافة ترفض الفارغ، والتعديل يعود لصاحب المعرّف فقط، وشارة «خطبة
 * الجمعة القادمة» واحدةٌ في القائمة، والحذف لا يمسّ الغائب، والترتيب
 * يقدّم المحدَّدة للجمعة ثم الأحدث، والـJSON دائرٌ آمنٌ ينهار الشارات
 * المتعددة إلى الأولى ويسقط المدخلات الفارغة، والتالف يعود آمناً.
 */
class KhutbahSavedSermonsTest {

    private fun sermon(id: String, title: String = "خطبتي", date: Long = 1_000L, isNext: Boolean = false) =
        KhutbahSavedSermon(id = id, title = title, text = "نص الخطبة", dateMillis = date, isNext = isNext)

    // ===== الإضافة =====

    @Test
    fun `النسخة الفارغة تُرفض والقائمة تعود بلا تغيير`() {
        val list = listOf(sermon("a"))
        assertNull(KhutbahSavedSermons.addCopy(list, "  ", "", 1_000L))
        assertNull(KhutbahSavedSermons.addCopy(list, "", "  \n ", 1_000L))
        assertEquals(1, list.size)
    }

    @Test
    fun `الحفظ التلقائي لا يكرر النسخة المطابقة تماماً`() {
        val first = KhutbahSavedSermons.addCopyIfChanged(emptyList(), "خطبة الجمعة", "نص", 1_000L)!!
        assertEquals(1, first.size)
        // حفظٌ ثانٍ لنفس الخطبة — بلا نسخةٍ مكررة
        assertNull(KhutbahSavedSermons.addCopyIfChanged(first, " خطبة الجمعة ", "نص", 2_000L))
        assertEquals(1, first.size)
    }

    @Test
    fun `الحفظ التلقائي يضيف نسخةً عند تغيّر النص ويرفض الفارغ`() {
        val first = KhutbahSavedSermons.addCopyIfChanged(emptyList(), "خطبة", "نص", 1_000L)!!
        val second = KhutbahSavedSermons.addCopyIfChanged(first, "خطبة", "نصٌّ معدَّل", 2_000L)!!
        assertEquals(2, second.size)
        assertNull(KhutbahSavedSermons.addCopyIfChanged(first, "  ", "", 3_000L))
    }

    @Test
    fun `الإضافة تسجل نسخةً بمعرفٍ جديدٍ وعنوانٍ مقصوصٍ وتاريخ اللحظة`() {
        val out = KhutbahSavedSermons.addCopy(emptyList(), " خطبة الجمعة ", "نص", 777_777L)!!
        assertEquals(1, out.size)
        assertTrue(out[0].id.startsWith("ks-"))
        assertEquals("خطبة الجمعة", out[0].title)
        assertEquals("نص", out[0].text)
        assertEquals(777_777L, out[0].dateMillis)
        assertFalse(out[0].isNext)
    }

    // ===== التعديل =====

    @Test
    fun `التعديل يعود لصاحب المعرّف وحده ويحدّث تاريخه`() {
        val list = listOf(sermon("a", date = 100L), sermon("b", title = "أخرى", date = 200L))
        val out = KhutbahSavedSermons.upsert(list, "b", "عنوان جديد", "نص جديد", 900L)
        assertEquals("عنوان جديد", out[1].title)
        assertEquals("نص جديد", out[1].text)
        assertEquals(900L, out[1].dateMillis)
        // صاحبة المعرف الآخر لم تُلمس
        assertEquals("خطبتي", out[0].title)
        assertEquals(100L, out[0].dateMillis)
    }

    @Test
    fun `التعديل بمعرفٍ غريبٍ يعود بالقائمة كما هي`() {
        val list = listOf(sermon("a"))
        val out = KhutbahSavedSermons.upsert(list, "zzz", "جديد", "نص", 900L)
        assertEquals(list, out)
    }

    // ===== شارة الجمعة القادمة =====

    @Test
    fun `التحديد شارةٌ واحدةٌ فقط واختيار جديدةٍ تنزعها من السابقة`() {
        val list = listOf(sermon("a", isNext = true), sermon("b"))
        val out = KhutbahSavedSermons.withSelection(list, "b")
        assertFalse(out[0].isNext)
        assertTrue(out[1].isNext)
    }

    @Test
    fun `التحديد بمعرفٍ غريبٍ لا يغيّر شيئاً والمحددة تُعرف بالانتقاء`() {
        val list = listOf(sermon("a", isNext = true), sermon("b"))
        assertEquals(list, KhutbahSavedSermons.withSelection(list, "zzz"))
        assertEquals("a", KhutbahSavedSermons.selected(list)!!.id)
        assertNull(KhutbahSavedSermons.selected(listOf(sermon("a"), sermon("b"))))
    }

    // ===== الحذف والترتيب =====

    @Test
    fun `الحذف ينزع صاحب المعرف والغائب لا يغيّر شيئاً`() {
        val list = listOf(sermon("a"), sermon("b", isNext = true))
        val out = KhutbahSavedSermons.without(list, "b")
        assertEquals(1, out.size)
        assertEquals("a", out[0].id)
        assertEquals(2, KhutbahSavedSermons.without(list, "zzz").size)
    }

    @Test
    fun `الترتيب يقدّم المحددة للجمعة أولا ثم الأحدث حفظا`() {
        val list = listOf(
            sermon("old", date = 100L),
            sermon("new", date = 300L),
            sermon("next", date = 200L, isNext = true),
        )
        val out = KhutbahSavedSermons.sortedForDisplay(list)
        assertEquals(listOf("next", "new", "old"), out.map { it.id })
    }

    // ===== JSON — الحفظ والقراءة الآمنة =====

    @Test
    fun `الـJSON دائرٌ يحفظ كل الحقول ويعيدها كما هي`() {
        val list = listOf(sermon("a", title = "الأول", date = 500L, isNext = true), sermon("b", title = "الثاني", date = 600L))
        val back = KhutbahSavedSermons.parse(KhutbahSavedSermons.toJson(list).toString())!!
        assertEquals(2, back.size)
        assertEquals("a", back[0].id)
        assertEquals("الأول", back[0].title)
        assertEquals(500L, back[0].dateMillis)
        assertTrue(back[0].isNext)
        assertFalse(back[1].isNext)
    }

    @Test
    fun `الشارات المتعددة في المخزن تنهار إلى الأولى فقط`() {
        val json = """[
            {"id":"a","title":"واحدة","text":"نص","date":100,"isNext":true},
            {"id":"b","title":"اثنتان","text":"نص","date":200,"isNext":true},
            {"id":"c","title":"ثلاث","text":"نص","date":300}
        ]"""
        val back = KhutbahSavedSermons.parse(json)!!
        assertEquals(3, back.size)
        assertTrue(back[0].isNext)
        assertFalse(back[1].isNext)
        assertFalse(back[2].isNext)
    }

    @Test
    fun `المدخلات الفارغة العنوان والنص تسقط من القراءة`() {
        val json = """[
            {"id":"a","title":"","text":"  ","date":100},
            {"id":"b","title":"صالحة","text":"نص","date":200}
        ]"""
        val back = KhutbahSavedSermons.parse(json)!!
        assertEquals(1, back.size)
        assertEquals("b", back[0].id)
    }

    @Test
    fun `الـJSON التالف يعود آمناً والمدخل الرقمي الفارغ يسقط والمخزن الغائب قائمة فارغة`() {
        assertNull(KhutbahSavedSermons.parse("ليس JSON"))
        assertTrue(KhutbahSavedSermons.parse("""[{"id":1}]""")!!.isEmpty())
        assertEquals(emptyList<KhutbahSavedSermon>(), KhutbahSavedSermons.load(null))
        assertEquals(emptyList<KhutbahSavedSermon>(), KhutbahSavedSermons.load("  "))
    }
}
