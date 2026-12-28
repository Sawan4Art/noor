package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات ميزة «تنسيق النص» — أمر المالك 2026-12-26 — عُقودُها:
 * الصيغة بين قوسين (اسم:رقم) و(اسم:رقم1*رقم2) بالأرقام العربية
 * والإنجليزية وبالتشكيل مع التطبيع (تشكيل/همزات/سورة/صحيح/سنن)،
 * الناتج ﴿…﴾ عثماني و«…» بمرجعٍ واحد لنفس السورة/الكتاب — وفي
 * النطاق المتعدد رقمُ كل آيةٍ بين الآيات ﴿…﴾ (255) ﴿…﴾ (256)
 * (أمر المالك 2026-12-29) — والتحقق: مجهولٌ أو رقمٌ خاطئٌ أو معكوسٌ
 * أو مختلطٌ يُنَبَّه ولا يتحوّل، وما لا يطابق الصيغة يُترك بلا تنبيه.
 */
class KhutbahShortcutTest {

    /** آيات وهمية بالخط العثماني الممثَّل — عقد المصدر لا صيغة القاعدة */
    private class FakeAyahs : KhutbahShortcut.AyahProvider {
        val texts = mapOf(
            2 to mapOf(255 to "اللهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ", 256 to "لَا إِكْرَاهَ فِي الدِّينِ", 257 to "اللَّهُ وَلِيُّ الَّذِينَ آمَنُوا", 258 to "أَلَمْ تَرَ إِلَى الَّذِي حَاجَّ إِبْرَاهِيمَ"),
            1 to mapOf(1 to "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"),
            112 to mapOf(1 to "قُلْ هُوَ اللَّهُ أَحَدٌ"),
        )
        val counts = mapOf(1 to 7, 2 to 286, 112 to 4)

        override fun text(surah: Int, ayah: Int): String? = texts[surah]?.get(ayah)
        override fun count(surah: Int): Int = counts[surah] ?: 0
    }

    /** أحاديث وهمية — الترقيم نصٌّ كما في القاعدة */
    private class FakeHadiths : KhutbahShortcut.HadithProvider {
        val texts = mapOf("bukhari" to mapOf(1 to "إنما الأعمال بالنيات", 2 to "وأول ما يحاسب عليه العبد", 3 to "من أحدث في أمرنا", 4 to "يا أيها الناس", 5 to "اللهم أحبب إلى محمد"), "muslim" to mapOf(1 to "الأعمال بالنيات"), "tirmidhi" to mapOf(1 to "الحديث الأول"))
        val maxes = mapOf("bukhari" to 7563, "muslim" to 3033, "tirmidhi" to 3956)

        override fun text(bookKey: String, number: String): String? =
            texts[bookKey]?.get(number.toIntOrNull() ?: -1)

        override fun maxNumber(bookKey: String): Int? = maxes[bookKey]
    }

    private val bookIndex = KhutbahShortcut.buildBookIndex(
        listOf(
            "bukhari" to "صحيح البخاري",
            "muslim" to "صحيح مسلم",
            "tirmidhi" to "سنن الترمذي",
        ),
    )

    private fun run(text: String, ayahs: KhutbahShortcut.AyahProvider = FakeAyahs(), hadiths: KhutbahShortcut.HadithProvider = FakeHadiths()) =
        KhutbahShortcut.transform(text, ayahs, hadiths, bookIndex)

    // ===== البند 1 — الصيغة والتطبيع =====

    @Test
    fun `آية مفردة بالإنجليزية والعربية تعطيان النص نفسه`() {
        val en = run("بدء الخطبة (البقرة:255) والمزيد")
        val ar = run("بدء الخطبة (البقرة:٢٥٥) والمزيد")
        val expected = "بدء الخطبة ﴿اللهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ﴾ [البقرة: 255] والمزيد"
        assertEquals(expected, en.replacedText)
        assertEquals(expected, ar.replacedText)
        assertTrue(en.errors.isEmpty() && ar.errors.isEmpty())
    }

    @Test
    fun `التشكيل والهمزات وكلمة سورة لا تعيق المطابقة`() {
        val out = run("نصٌّ قبل (سُوْرَةُ الفَاتِحَة: 1) وبعد")
        assertTrue(out.errors.isEmpty())
        assertTrue(out.replacedText.contains("﴿بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ﴾"))
        assertTrue(out.replacedText.contains("[الفاتحة: 1]"))
    }

    @Test
    fun `أسماء الكتب بصحيح وسنن وبلا مؤهّل تُطابَق`() {
        val full = run("(صحيح البخاري: 1)")
        val short = run("(البخاري: 1)")
        val sunan = run("(سنن الترمذي: 1)")
        for (out in listOf(full, short, sunan)) {
            assertTrue("أخطاء: ${out.errors}", out.errors.isEmpty())
        }
        assertTrue(full.replacedText.contains("[صحيح البخاري: 1]"))
        assertTrue(short.replacedText.contains("[صحيح البخاري: 1]"))
        assertTrue(sunan.replacedText.contains("[سنن الترمذي: 1]"))
    }

    @Test
    fun `ما لا يطابق الصيغة يُترك بلا تنبيه`() {
        val out = run("الأقواس العادية (بدون نقطتين) والنص (35) كما هو")
        assertEquals("الأقواس العادية (بدون نقطتين) والنص (35) كما هو", out.replacedText)
        assertTrue(out.errors.isEmpty())
    }

    // ===== البند 2 — الناتج والمرجع الواحد =====

    @Test
    fun `نطاق آيات متصل يعطي كل آية في إطار ومرجعا واحدا`() {
        val out = run("(البقرة:255*258)")
        assertEquals(
            "﴿اللهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ﴾ (255) " +
                "﴿لَا إِكْرَاهَ فِي الدِّينِ﴾ (256) " +
                "﴿اللَّهُ وَلِيُّ الَّذِينَ آمَنُوا﴾ (257) " +
                "﴿أَلَمْ تَرَ إِلَى الَّذِي حَاجَّ إِبْرَاهِيمَ﴾ [البقرة: 255-258]",
            out.replacedText,
        )
        assertTrue(out.errors.isEmpty())
        assertEquals(1, Regex("\\[البقرة: ").findAll(out.replacedText).count())
    }

    @Test
    fun `رقم الآية يُرسَم بين الآيات لا بعد الأخيرة ولا في المفردة`() {
        // أمر المالك 2026-12-29: في النطاق المتعدد رقمٌ بعد كل آيةٍ
        // لتمييز نهايتها وبداية تاليةها — والآية الأخيرة يكفيها المرجع
        val range = run("(البقرة:255*258)")
        assertTrue(range.replacedText.contains("﴾ (255) ﴿"))
        assertTrue(range.replacedText.contains("﴾ (256) ﴿"))
        assertTrue(range.replacedText.contains("﴾ (257) ﴿"))
        assertFalse(range.replacedText.contains("﴾ (258)"))
        assertTrue(range.replacedText.endsWith("[البقرة: 255-258]"))
        // والآية المفردة بلا رقمٍ نهائيًّا
        val single = run("(البقرة:255)")
        assertFalse(single.replacedText.contains("(255)"))
        assertTrue(
            single.replacedText.contains("﴿اللهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ﴾ [البقرة: 255]"),
        )
    }

    @Test
    fun `نطاق الأحاديث بلا أرقامٍ بينها — الترقيم للآيات حصرا`() {
        val out = run("(البخاري:1*2)")
        assertTrue(out.errors.isEmpty())
        assertEquals(
            "«إنما الأعمال بالنيات» «وأول ما يحاسب عليه العبد» [صحيح البخاري: 1-2]",
            out.replacedText,
        )
    }

    @Test
    fun `نطاق أحاديث متصل يعطي كل حديث بتنصيص ومرجعا واحدا`() {
        val out = run("(البخاري:1*5)")
        assertTrue(out.errors.isEmpty())
        assertTrue(out.replacedText.contains("«إنما الأعمال بالنيات»"))
        assertTrue(out.replacedText.contains("«اللهم أحبب إلى محمد»"))
        assertTrue(out.replacedText.endsWith("[صحيح البخاري: 1-5]"))
        assertEquals(5, Regex("«[^»]+»").findAll(out.replacedText).count())
    }

    @Test
    fun `اختصاران منفصلان يعطيان مرجعين لا مدى موحدا`() {
        val out = run("(الإخلاص:1) ثم (البقرة:255)")
        assertTrue(out.errors.isEmpty())
        assertTrue(out.replacedText.contains("[الإخلاص: 1]"))
        assertTrue(out.replacedText.contains("[البقرة: 255]"))
    }

    // ===== البند 4 — التحقق والأخطاء =====

    @Test
    fun `اسم مجهول يُنَبَّه ولا يتحول`() {
        val out = run("(نام: 3)")
        assertTrue(out.replacedText.contains("(نام: 3)"))
        assertTrue(out.errors.firstOrNull()?.contains("لا نعرف سورةً أو كتاباً") == true)
    }

    @Test
    fun `اختصار مختلط من سورة وكتاب يُرفض كاسم مجهول`() {
        val out = run("(البقرة والبخاري: 3)")
        assertTrue(out.replacedText.contains("(البقرة والبخاري: 3)"))
        assertTrue(out.errors.firstOrNull()?.contains("لا نعرف") == true)
    }

    @Test
    fun `الصفر والسالب والنص غير العددي تُرفض`() {
        for (raw in listOf("(البقرة:0)", "(البقرة:سالب)", "(البقرة:٣٥٫٥)")) {
            val out = run(raw)
            assertEquals(raw, out.replacedText.trim())
            assertTrue("«$raw» لم يُنبَّه", out.errors.isNotEmpty())
        }
        assertNull(KhutbahShortcut.parseNumbers("-5"))
        assertNull(KhutbahShortcut.parseNumbers("0"))
        assertNull(KhutbahShortcut.parseNumbers("خمس"))
    }

    @Test
    fun `رقم أكبر من حد السورة يُنَبَّه بعدد آياتها`() {
        val out = run("(الفاتحة:100)")
        assertTrue(out.replacedText.contains("(الفاتحة:100)"))
        assertTrue(out.errors.firstOrNull()?.contains("عدّ آياتها 7") == true)
    }

    @Test
    fun `رقم أكبر من حد الكتاب يُنَبَّه بأكبر ترقيم`() {
        val out = run("(البخاري:999999)")
        assertTrue(out.replacedText.contains("(البخاري:999999)"))
        assertTrue(out.errors.firstOrNull()?.contains("7563") == true)
    }

    @Test
    fun `نطاق معكوس يُرفض بلا تحويل`() {
        val out = run("(البقرة:258*255)")
        assertTrue(out.replacedText.contains("(البقرة:258*255)"))
        assertTrue(out.errors.isNotEmpty())
        assertNull(KhutbahShortcut.parseNumbers("258*255"))
        assertNotNull(KhutbahShortcut.parseNumbers("255*258"))
    }

    @Test
    fun `النجاح الجزئي يحول السليم ويبقي الفاشل مع تنبيهه`() {
        val out = run("خاتمةٌ (الإخلاص:1) ثم (نام: 2) وبعدها نص")
        assertTrue(out.replacedText.contains("﴿قُلْ هُوَ اللَّهُ أَحَدٌ﴾ [الإخلاص: 1]"))
        assertTrue(out.replacedText.contains("(نام: 2)"))
        assertEquals(1, out.errors.size)
    }

    // ===== البند 3 — مؤشرات التلوين =====

    @Test
    fun `القوس المفتوح يلوَّن إلى إغلاقه أو إلى نهاية النص`() {
        val closed = KhutbahShortcut.marks("نص (اختصار) بقية")
        assertTrue(closed.contains(Triple(3, 11, KhutbahShortcut.Mark.BRACKET)))
        val open = KhutbahShortcut.marks("نص (اختصار لم يُغلق")
        assertTrue(open.contains(Triple(3, open.last().second, KhutbahShortcut.Mark.BRACKET)))
        assertEquals("نص (اختصار لم يُغلق".length, open.last().second)
    }

    @Test
    fun `المرجع المربع يُلوَّن رمادياً والباقي عادي`() {
        val marks = KhutbahShortcut.marks("﴿آية﴾ [البقرة: 255-258] والبقية")
        assertTrue(marks.contains(Triple(6, 23, KhutbahShortcut.Mark.REF)))
        assertTrue(marks.none { it.third == KhutbahShortcut.Mark.BRACKET })
    }

    @Test
    fun `النص المُحوَّل لا يُلوَّن قوساً بلون الثيم`() {
        val out = run("(البقرة:255)")
        assertTrue(KhutbahShortcut.marks(out.replacedText)
            .none { it.third == KhutbahShortcut.Mark.BRACKET })
    }

    @Test
    fun `تطبيع الأسماء يسقط المؤهلات فقط`() {
        assertEquals("الفاتحه", KhutbahShortcut.normalizeName("سُوْرَةُ الفَاتِحَة"))
        // المؤهلات تسقط دائماً — والمطابقة تجري عبر مفتاحي الفهرس
        // (الكامل والمُسقَط) ف«صحيح البخاري» و«البخاري» كلاهما يطابق
        assertEquals("البخاري", KhutbahShortcut.normalizeName("صحِيحُ البُخَارِي"))
        assertFalse(KhutbahShortcut.matchSurah("البقره") == null)
        assertTrue(KhutbahShortcut.matchSurah("الوحده") == null)
    }
}
