package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.MushafSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات قفزة «اسم السورة + رقم الآية» — **v2.1.4 بلاغ المالك:
 * «البحث بسورة ورقم الآية: إصلاح الميزة بحيث يمكن للمستخدم كتابة (اسم
 * السورة + رقم الآية) لتظهر الآية المطلوبة مباشرة (حالياً لا تعمل)»**
 * — يعيد الاختبار كل الصيغ التي قد يكتبها المالك بأي أرقامٍ وأي تهجئةٍ
 * ليضمن أن التحليل يظل حياً في كلها.
 */
class MushafJumpTest {

    private val names = (1..114).map { it to com.sawan4art.noor.domain.mushaf.MushafSurahs.name(it) }

    private fun jump(q: String): Pair<Int, Int>? {
        val j = MushafSearch.extractSurahJump(q) ?: return null
        val target = j.suraNumber
            ?: MushafSearch.matchingSurahs(q, names).firstOrNull()
            ?: MushafSearch.matchingSurahs(j.suraNameQuery, names).firstOrNull()
            ?: return null
        return target to j.ayah
    }

    @Test
    fun `الصيغ الأساسية بأرقام هندية ولاتينية`() {
        assertEquals(19 to 50, jump("مريم ٥٠"))
        assertEquals(19 to 50, jump("مريم 50"))
        assertEquals(2 to 255, jump("البقرة ٢٥٥"))
        assertEquals(2 to 255, jump("البقرة 255"))
        assertEquals(3 to 200, jump("آل عمران ٢٠٠"))
    }

    @Test
    fun `الصيغة المقررة وحدها تقفز — نقطتان وشرطة وقوسان ورقمان عاريان لا تقفز (vc50152)`() {
        // **vc50152 — البند ٥** — أمر المالك: صيغةٌ واحدةٌ فقط «اسم السورة
        // + مسافة + رقم الآية» وإزالةٌ كاملةٌ لصيغة النقطتين وما جاورها
        assertTrue(jump("2:60") == null)
        assertTrue(jump("٢:٦٠") == null)
        assertTrue(jump("2 60") == null)
        assertTrue(jump("٢ ٦٠") == null)
        assertTrue(jump("19:50") == null)
        assertTrue(jump("١١٤ : ٦") == null)
        // صيغ الاسم بالفواصل المزالة كذلك بلا قفزة
        assertTrue(jump("النور-50") == null)
        assertTrue(jump("النور(50)") == null)
        assertTrue(jump("النور 24 50") == null)
        // خارج المدى وصفرية الآية ورقمٌ وحيد — بلا قفزةٍ كلها
        assertTrue(MushafSearch.extractSurahJump("300:5") == null)
        assertTrue(MushafSearch.extractSurahJump("2:0") == null)
        // رقم واحد وحده ليس قفزة — ببحث الكلمات كما هو
        assertTrue(MushafSearch.extractSurahJump("60") == null)
    }

    @Test
    fun `صيغ أرحب — سابقة السورة وكلمة الآية وبدون همزة`() {
        assertEquals(19 to 50, jump("سورة مريم ٥٠"))
        assertEquals(19 to 50, jump("مريم آية ٥٠"))
        assertEquals(19 to 50, jump("مريم ايه ٥٠"))
        // بقرة بلا ألفٍ وبهاءٍ بدل التاء المربوطة
        assertEquals(2 to 255, jump("بقره ٢٥٥"))
    }

    @Test
    fun `أسماء مركبة ورموز — النور والانفطار وذاريّات`() {
        assertEquals(24 to 59, jump("النور ٥٩"))
        assertEquals(102 to 9, jump("التكاثر ٩"))
        assertEquals(51 to 47, jump("الذاريات ٤٧"))
    }

    @Test
    fun `بحث الكلمات لا يُختل بقفزة — نص بلا رقمٍ في الذيل`() {
        assertTrue(MushafSearch.extractSurahJump("الأطفال") == null)
        assertTrue(MushafSearch.extractSurahJump("الاطفل") == null)
    }

    @Test
    fun `النص المعروض منقّى من العلامات العثمانية الخاصة`() {
        // آيةٌ عثمانيةٌ بصورٍ خاصة: واوٌ صغيرةٌ (ضمة) وياءٌ صغيرةٌ (كسرة)
        // وعلاماتُ وقفٍ — العرض يجب أن يكون حروفَ متصلةً وتشكيلاً عادياً
        val uthmani = "\u0645\u064E\u0646\u0643\u064F\u06E5\u0645\u064F" + // منكُمُ (واو صغيرة)
            "\u06D6\u0644\u064E\u0627" + // علامة وقفٍ صغيرة ثم لا
            "\u06D1" // علامة وقف
        val shown = MushafSearch.displayAyah(uthmani)
        // الواو الصغيرة صارت ضمةً عادية والياء الصغيرة كسرةً
        assertTrue("الواو الصغيرة صارت ضمة: $shown", !shown.contains('\u06E5'))
        assertTrue("لا علامات وقفٍ صغيرة: $shown", !shown.contains('\u06D6'))
        assertTrue("الضمة العادية حاضرة: $shown", shown.contains('\u064F'))
        // نصٌّ إملائيٌّ عاديٌّ يمرُّ دون مساس
        assertEquals("الصلاة عمود الدين", MushafSearch.displayAyah("الصلاة عمود الدين"))
    }
}
