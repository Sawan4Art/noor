package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.MushafSearch
import com.sawan4art.noor.domain.mushaf.MushafSearch.ParsedQuery.AyahJump
import com.sawan4art.noor.domain.mushaf.MushafSearch.ParsedQuery.Hizb
import com.sawan4art.noor.domain.mushaf.MushafSearch.ParsedQuery.Juz
import com.sawan4art.noor.domain.mushaf.MushafSearch.ParsedQuery.SurahName
import com.sawan4art.noor.domain.mushaf.MushafSurahs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات المحلّل الذكي للاستعلام — توجيه المالك 2027-01-01 البند ٣:
 * «تعرّف تلقائياً على نوع الاستعلام (جزء / حزب / آية / سورة / كلمة)
 * من صياغة الإدخال» — كل صيغ المواصفة تُختبر بالأرقام العربية
 * والإنجليزية والحروف الترتيبية، مع تجاهل «ال» والتشكيل والهمزات.
 */
class MushafQueryParserTest {

    private val names = (1..114).map { it to MushafSurahs.name(it) }

    // ===== أ) البحث بالآية — اسم السورة أولاً ثم رقم الآية =====

    @Test
    fun `الآية بالاسم ثم الرقم بأشكال المواصفة`() {
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور 50"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور ٥٠"))
        assertEquals(AyahJump("نور", 50), MushafSearch.parseQuery("نور 50"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("سورة النور 50"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("سورة النور آية 50"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور آية 50"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور ايه 50"))
    }

    @Test
    fun `الآية بنقطتين وشرطة وفراغ ومرادفات الاسم`() {
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور : 50"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور:50"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور-50"))
        assertEquals(AyahJump("", 50, 24), MushafSearch.parseQuery("24:50"))
        assertEquals(AyahJump("", 50, 24), MushafSearch.parseQuery("24 50"))
        assertEquals(AyahJump("", 50, 24), MushafSearch.parseQuery("24-50"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور(50)"))
        assertEquals(AyahJump("النور", 50), MushafSearch.parseQuery("النور (٥٠)"))
        // رقمان بعد اسم السورة: الأول رقم السورة والثاني الآية
        assertEquals(AyahJump("النور", 50, 24), MushafSearch.parseQuery("النور 24 50"))
    }

    @Test
    fun `الأرقام الهندية في كل الصيغ الرقمية`() {
        assertEquals(AyahJump("", 50, 24), MushafSearch.parseQuery("٢٤:٥٠"))
        assertEquals(AyahJump("", 50, 24), MushafSearch.parseQuery("٢٤ ٥٠"))
        assertEquals(AyahJump("", 50, 24), MushafSearch.parseQuery("٢٤-٥٠"))
    }

    @Test
    fun `التشكيل والهمزات والال تُتجاهل في قفزة الآية`() {
        assertEquals(AyahJump("النّور", 50), MushafSearch.parseQuery("النّور 50"))
        // تحقّق أن المطابقة في الواجهة تلحق الاسم المشكول والهمزي
        assertEquals(24, MushafSearch.matchingSurahs("النّور", names).first())
        assertEquals(2, MushafSearch.matchingSurahs("بقره", names).first())
        assertEquals(2, MushafSearch.matchingSurahs("البَقَرَة", names).first())
        // الآية الصفرية تصل للواجهة كي تُتصرف رسالة «رقم الآية ١ على الأقل»
        val zero = MushafSearch.parseQuery("النور 0")
        assertTrue(zero is AyahJump && zero.ayah == 0)
    }

    // ===== ب) البحث بالجزء =====

    @Test
    fun `الجزء بالصيغ الرقمية المقررة`() {
        assertEquals(Juz(5), MushafSearch.parseQuery("الجزء 5"))
        assertEquals(Juz(5), MushafSearch.parseQuery("جزء 5"))
        assertEquals(Juz(5), MushafSearch.parseQuery("ج 5"))
        assertEquals(Juz(5), MushafSearch.parseQuery("ج5"))
        assertEquals(Juz(5), MushafSearch.parseQuery("الجزء رقم 5"))
        assertEquals(Juz(5), MushafSearch.parseQuery("5 جزء"))
        assertEquals(Juz(12), MushafSearch.parseQuery("الجزء ١٢"))
        assertEquals(Juz(12), MushafSearch.parseQuery("١٢ جزء"))
    }

    @Test
    fun `الجزء بالأعداد المكتوبة بالحروف`() {
        assertEquals(Juz(5), MushafSearch.parseQuery("الجزء الخامس"))
        assertEquals(Juz(5), MushafSearch.parseQuery("جزء خامس"))
        assertEquals(Juz(25), MushafSearch.parseQuery("الخامس والعشرون"))
        assertEquals(Juz(11), MushafSearch.parseQuery("الحادي عشر"))
        assertEquals(Juz(12), MushafSearch.parseQuery("الثاني عشر"))
        assertEquals(Juz(13), MushafSearch.parseQuery("الثالث عشر"))
        assertEquals(Juz(30), MushafSearch.parseQuery("الثلاثون"))
        assertEquals(Juz(20), MushafSearch.parseQuery("العشرون"))
        assertEquals(Juz(5), MushafSearch.parseQuery("الخامس"))
        // بالكلمة المفتاحية يبقى جزءاً فوق الثلاثين ليُتصرف رسالة المدى،
        // والترتيبُ العارِ فوق الثلاثين يُقرأ حزباً (مداه الستون)
        assertEquals(Juz(45), MushafSearch.parseQuery("الجزء ٤٥"))
        assertEquals(Hizb(45), MushafSearch.parseQuery("الخامس والأربعون"))
    }

    // ===== ج) البحث بالحزب =====

    @Test
    fun `الحزب بالصيغ الرقمية المقررة`() {
        assertEquals(Hizb(6), MushafSearch.parseQuery("الحزب 6"))
        assertEquals(Hizb(6), MushafSearch.parseQuery("حزب 6"))
        assertEquals(Hizb(6), MushafSearch.parseQuery("ح 6"))
        assertEquals(Hizb(6), MushafSearch.parseQuery("ح6"))
        assertEquals(Hizb(6), MushafSearch.parseQuery("الحزب رقم 6"))
        assertEquals(Hizb(6), MushafSearch.parseQuery("6 حزب"))
        assertEquals(Hizb(60), MushafSearch.parseQuery("الحزب ٦٠"))
    }

    @Test
    fun `الحزب بالأعداد المكتوبة بالحروف`() {
        assertEquals(Hizb(6), MushafSearch.parseQuery("الحزب السادس"))
        assertEquals(Hizb(60), MushafSearch.parseQuery("الحزب الستون"))
    }

    // ===== د) اسم السورة فقط — بالمرادفات والجزئية =====

    @Test
    fun `أسماء السور بمرادفاتها الشائعة`() {
        assertEquals(SurahName("الحمد"), MushafSearch.parseQuery("الحمد"))
        assertEquals(1, MushafSearch.matchingSurahs("الحمد", names).first())
        assertEquals(9, MushafSearch.matchingSurahs("البراءة", names).first())
        assertEquals(67, MushafSearch.matchingSurahs("تبارك", names).first())
        assertEquals(94, MushafSearch.matchingSurahs("الانشراح", names).first())
        assertEquals(1, MushafSearch.matchingSurahs("الفاتحة", names).first())
        // البحث الجزئي — «نور» تلحق النور
        assertEquals(24, MushafSearch.matchingSurahs("نور", names).first())
    }

    // ===== هـ/و) كلمة الآية — أي نصٍّ آخر يمر للبحث النصي في الواجهة =====

    @Test
    fun `نص بلا قفزةٍ ولا ترتيبٍ يُعامل اسمَ سورةٍ وكلمةً معاً`() {
        val parsed = MushafSearch.parseQuery("الصلاة")
        assertTrue(parsed is SurahName)
        // لا سورةً تحمل «الصلاة» فتظل نتائج الكلمات هي المخرج في الواجهة
        assertTrue(MushafSearch.matchingSurahs("الصلاة", names).isEmpty())
    }

    @Test
    fun `حرفا الج والحزب لا يُختلان بحرفي السور`() {
        // «ص 5» سورة الصاد آية ٥ لا جزءاً — و«ق 50» قاف
        val sad = MushafSearch.parseQuery("ص 5")
        assertTrue(sad is AyahJump && sad.suraNameQuery == "ص" && sad.ayah == 5)
        val qaf = MushafSearch.parseQuery("ق 50")
        assertTrue(qaf is AyahJump && qaf.suraNameQuery == "ق" && qaf.ayah == 50)
    }

    // ===== التطبيع الموحّد للهمزات (البند ٣: تجاهل الهمزات واختلافات الرسم) =====

    @Test
    fun `الهمزة على الواو والياء والمفردة تُوحَّد`() {
        assertEquals("سوال", MushafSearch.normalize("سُؤال"))
        assertEquals("ميه", MushafSearch.normalize("مِئَة"))
        assertEquals("جسر", MushafSearch.normalize("جَسَر"))
        assertEquals("شي", MushafSearch.normalize("شيء"))
    }
}
