package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahAyahStyler
import com.sawan4art.noor.domain.mushaf.MushafSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات توصيل آيات الخطبة بالنص العثماني الموثوق — أمر المالك
 * 2026-12-25: «أي آية قرآنية داخل نص الخطبة يجب أن تُعرض بالخط العثماني
 * المشكّل الكامل … وبدون كتابة الآيات يدوياً (من مصدر عثماني موثوق)،
 * وضع الآيات بين ﴿ ﴾ بدلاً من الأقواس العادية».
 *
 * العقد الحاكم: المطابقة تجري على **الهيكل الصوتي** (جسر الرسم الإملائي
 * والعثماني: كل صور الألف والهمزة المفردة وألف العُلْوة والفراغات تُحذف
 * من الطرفين، والحرف المسبوق بألف عُلْوة يُجزَل معها) — والاستبدال يعود
 * بنصّ القاعدة الخام حرفاً بحرف عبر خريطة المؤشرات فلا حرفاً مكتوباً
 * يدوياً، وفشلُ المطابقة آمنٌ (الشريحة تبقى كما كُتبت). العينات هنا
 * نصوصٌ عثمانيةٌ خام كما في القاعدة، ومقابلتها نصوصٌ إملائيةٌ كما كُتبت
 * في الخطبة — وكلا الرسمين يجسرانهما الهيكل ذاته.
 */
class KhutbahAyahStylerTest {

    /** عينات قاعدة عثمانية خام (حروفٌ صغيرةٌ وعلامات وقفٍ وتلاوة) */
    private val corpus = listOf(
        MushafSearch.Hit(40, 60, "وَقَالَ رَبُّكُمُ ٱدْعُونِىٓ أَسْتَجِبْ لَكُمْ"),
        MushafSearch.Hit(17, 9, "إِنَّ هَٰذَا ٱلْقُرْءَانَ يَهْدِى لِلَّتِى هِىَ أَقْوَمُ"),
        MushafSearch.Hit(14, 7, "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ"),
        MushafSearch.Hit(
            3,
            102,
            "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوا۟ ٱتَّقُوا۟ ٱللَّهَ حَقَّ تُقَٰتِهِۦ " +
                "وَلَا تَمُوتُنَّ إِلَّا وَأَنتُم مُّسْلِمُونَ",
        ),
        MushafSearch.Hit(96, 2, "خَلَقَ ٱلْإِنسَٰنَ مِنْ عَلَقٍ"),
        MushafSearch.Hit(102, 1, "أَلۡهَىٰكُمُ ٱلتَّكَاثُرُ"),
        MushafSearch.Hit(102, 2, "حَتَّىٰ زُرۡتُمُ ٱلۡمَقَابِرَ"),
        MushafSearch.Hit(8, 46, "وَٱصۡبِرُوٓاْۚ إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ"),
    )

    // ===== عقود جسر الرسمين — الهيكل الصوتي =====

    @Test
    fun `الإملائي والعثماني يجسرهما هيكل واحد للقرآن`() {
        val bridges = listOf(
            "الْقُرْآنَ" to "ٱلْقُرْءَانَ",
            "هَذَا" to "هَٰذَا",
            "زَكَّاهَا" to "زَكَّىٰهَا",
            "الصَّلَاةِ" to "ٱلصَّلَوٰةِ",
            "يَا أَيُّهَا" to "يَٰٓأَيُّهَا",
            "الصَّابِرِينَ" to "ٱلصَّٰبِرِينَ",
            "أُوتُوا" to "أُوتُوا۟",
            "اتَّقُوا" to "ٱتَّقُوا۟",
        )
        for ((plain, uthmani) in bridges) {
            assertEquals(
                "لم يجسر الرسمين: " + plain + " ↔ " + uthmani,
                KhutbahAyahStyler.skeletonWithMap(plain).first,
                KhutbahAyahStyler.skeletonWithMap(uthmani).first,
            )
        }
    }

    @Test
    fun `هيكل النص الإملائي يطابق هيكل القاعدة للآية كاملة`() {
        val typed = "يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ حَقَّ تُقَاتِهِ " +
            "وَلَا تَمُوتُنَّ إِلَّا وَأَنْتُمْ مُسْلِمُونَ"
        assertEquals(
            KhutbahAyahStyler.skeletonWithMap(corpus[3].text).first,
            KhutbahAyahStyler.skeletonWithMap(typed).first,
        )
    }

    // ===== خط الأنابيب الكامل =====

    @Test
    fun `آية كاملة تُستبدل بنص القاعدة الخام وتظل محاطة بالقوسين العثمانيين`() {
        val typed = "قال تعالى: ﴿وَقَالَ رَبُّكُمُ ادْعُونِي أَسْتَجِبْ لَكُمْ﴾ [الغافر: ٦٠]."
        val segs = KhutbahAyahStyler.stylize(typed, corpus)
        assertEquals(3, segs.size)
        assertTrue(segs[1].isVerse)
        assertEquals("﴿" + corpus[0].text + "﴾", segs[1].text)
        assertFalse(segs[0].isVerse)
        assertEquals("قال تعالى: ", segs[0].text)
        assertEquals(" [الغافر: ٦٠].", segs[2].text)
    }

    @Test
    fun `مقطع آية مقتبس بأقواس عادية يُرقَّى آيةً بنص القاعدة العثماني`() {
        val typed = "(وَلَا تَمُوتُنَّ إِلَّا وَأَنْتُمْ مُسْلِمُونَ)"
        val segs = KhutbahAyahStyler.stylize(typed, corpus)
        assertEquals(1, segs.size)
        assertTrue(segs[0].isVerse)
        val expected = "﴿" + corpus[3].text.substring(corpus[3].text.indexOf("وَلَا")) + "﴾"
        assertEquals(expected, segs[0].text)
    }

    @Test
    fun `قوس عادي غير مطابق يبقى نص خطبة عاديا بأقواسه`() {
        val typed = "وهي خلاصة الدين (التقوى) وفق الكتاب والسنة"
        val segs = KhutbahAyahStyler.stylize(typed, corpus)
        assertFalse("كلمة قصيرة صارت آيةً خطأً", segs.any { it.isVerse })
        assertTrue(segs.any { it.text == "(التقوى)" })
    }

    @Test
    fun `الصبر في الأنفال 46 آيةٌ نصّاً تعود بنصّ القاعدة الموثوق`() {
        // التحقق الحي على القاعدة أثبت أن العبارة نصُّ الأنفال 46 حرفاً —
        // فالقوس العادي المطابق يُرقَّى آيةً بالنص العثماني الخام كاملاً
        val typed = "(وَاصْبِرُوا إِنَّ اللَّهَ مَعَ الصَّابِرِينَ)"
        val segs = KhutbahAyahStyler.stylize(typed, corpus)
        assertTrue(segs[0].isVerse)
        assertEquals("﴿" + corpus[7].text + "﴾", segs[0].text)
    }

    @Test
    fun `شريحة ﴿﴾ غير المطابقة تبقى آية بنصها كما كُتب`() {
        val typed = "﴿نصٌّ غيرُ قرآنيٍّ داخل قوسين عثمانيين للتجربة فقط هنا﴾"
        val segs = KhutbahAyahStyler.stylize(typed, corpus)
        assertEquals(1, segs.size)
        assertTrue(segs[0].isVerse)
        assertEquals(typed, segs[0].text)
    }

    @Test
    fun `قبل تحميل القاعدة تُعرض الشرائح بأقواسها الأصلية بلا حسم`() {
        val typed = "قال: ﴿وَقَالَ رَبُّكُمُ ادْعُونِي أَسْتَجِبْ لَكُمْ﴾ ثم (التقوى) كلام"
        val segs = KhutbahAyahStyler.stylize(typed, null)
        assertTrue(segs[1].isVerse)
        assertEquals("﴿وَقَالَ رَبُّكُمُ ادْعُونِي أَسْتَجِبْ لَكُمْ﴾", segs[1].text)
        assertTrue("قوس التقوى ضاع", segs.any { it.text == "(التقوى)" })
        assertTrue(segs.first().text.startsWith("قال:"))
        assertTrue(segs.last().text.endsWith("كلام"))
    }

    @Test
    fun `الأسطر الجديدة والنص العادي تُحفظ حرفاً بحرف حول الآيات`() {
        val typed = "سطر أول\n﴿لَئِنْ شَكَرْتُمْ لَأَزِيدَنَّكُمْ﴾ [إبراهيم: ٧]\nسطر أخير"
        val segs = KhutbahAyahStyler.stylize(typed, corpus)
        assertEquals(3, segs.size)
        assertEquals("﴿" + corpus[2].text + "﴾", segs[1].text)
        assertTrue(segs[0].text.startsWith("سطر أول"))
        assertTrue(segs[2].text.endsWith("سطر أخير"))
    }

    @Test
    fun `المقطع الأقصر من حد المطابقة لا يطابق آية أبداً`() {
        assertNull(KhutbahAyahStyler.authenticVerse("التقوى", corpus))
        assertNull(KhutbahAyahStyler.authenticVerse("الصلاة", corpus))
    }

    @Test
    fun `اقتباس عبر حدود آيتين متتاليتين يعود بنصهما الموثوق من القاعدة`() {
        // التكاثر ١+٢ — لا آيةً واحدةً تحويهما فالزوج المتتالٍ هو المرشّح
        val typed = "﴿أَلْهَاكُمُ التَّكَاثُرُ حَتَّىٰ زُرْتُمُ الْمَقَابِرَ﴾"
        val segs = KhutbahAyahStyler.stylize(typed, corpus)
        assertEquals(1, segs.size)
        assertTrue(segs[0].isVerse)
        assertEquals("﴿" + corpus[5].text + " " + corpus[6].text + "﴾", segs[0].text)
    }
}
