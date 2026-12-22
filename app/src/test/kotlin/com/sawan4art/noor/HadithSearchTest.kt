package com.sawan4art.noor

import com.sawan4art.noor.domain.hadith.HadithSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * عقود مكتبة الأحداث النقية — المُطبِّع وبانِد الاستعلام
 * (**النسخة السابعة — FTS5 على المحرك المدمج + الصيغة الذكية**):
 *
 * **توافق التطبيع**: HadithNormalizationFixtures مولَّد آلياً من
 * scripts/build_hadith_db.py (مولّد الفهرس نفسه) — ٣٠٨ زوجاً من نصوص
 * الكوربس الحقيقية وحالات مصاغة يدوياً؛ أي انحراف في HadithSearch.normalize
 * عن منطق المولّد يفشل البناء فوراً كي لا يصمت البحث عن المستخدم.
 */
class HadithSearchTest {

    @Test
    fun `normalization matches the corpus fixtures exactly`() {
        assertTrue(
            "عدد العقود يجب أن يبقى مئات — ملف مولّد آلياً",
            HadithNormalizationFixtures.size >= 300,
        )
        HadithNormalizationFixtures.forEach { (raw, expected) ->
            assertEquals(
                "انحراف في تطبيع: $raw",
                expected,
                HadithSearch.normalize(raw),
            )
        }
    }

    @Test
    fun `normalization is idempotent`() {
        HadithNormalizationFixtures.forEach { (raw, _) ->
            val once = HadithSearch.normalize(raw)
            assertEquals(once, HadithSearch.normalize(once))
        }
    }

    @Test
    fun `diacritics hamza forms taa marbuta and alef maqsura unify`() {
        // التشكيل يسقط — الصورتان تلتقيان في مكان واحد
        assertEquals(
            HadithSearch.normalize("إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ"),
            HadithSearch.normalize("انما الاعمال بالنيات"),
        )
        // الهمزات كلها ألف
        assertEquals("الايمه", HadithSearch.normalize("الأَئِمَّةُ"))
        assertEquals("الامام", HadithSearch.normalize("الإِمَامُ"))
        assertEquals("امن", HadithSearch.normalize("آمَنَّ"))
        assertEquals("احمد", HadithSearch.normalize("أَحْمَدُ"))
        // التاء المربوطة هاء والألف المقصورة ياء — والهمزة المفردة ثابتة
        assertEquals("صلاه", HadithSearch.normalize("صَلَاةٌ"))
        assertEquals("علي", HadithSearch.normalize("عَلَىٰ"))
        assertEquals("شيء", HadithSearch.normalize("شَيْءٌ"))
        // التطويل وألف الخنجرية
        assertEquals("كتب", HadithSearch.normalize("كِتَـٰبٌ"))
        assertEquals("حسبنا", HadithSearch.normalize("حَسْــبُــنَا"))
    }

    @Test
    fun `whitespace collapses in normalization`() {
        // توجيه المالك 2026-12-21: توحيد المسافات
        assertEquals("بسم الله الرحمن", HadithSearch.normalize("بسم   الله\t\n الرحمن"))
    }

    @Test
    fun `blessings and basmala expand via nfkc`() {
        assertEquals("قال رسول صلي الله عليه وسلم", HadithSearch.normalize("قَالَ رَسُولُ ﷺ"))
        assertEquals("بسم الله الرحمن الرحيم", HadithSearch.normalize("﷽"))
        assertEquals("الله", HadithSearch.normalize("ﷲ"))
    }

    @Test
    fun `arabic and persian digits unify to latin`() {
        assertEquals("0123", HadithSearch.normalize("٠١٢٣"))
        assertEquals("0123", HadithSearch.normalize("۰۱۲۳"))
        assertEquals("حديث 40", HadithSearch.normalize("حديث ٤٠"))
    }

    @Test
    fun `direction and zero width marks vanish`() {
        assertEquals("بسم الله", HadithSearch.normalize("بِسْمِ\u200F اللَّهِ"))
        assertEquals("بسم الله", HadithSearch.normalize("\u200Eبسم\u200B الله\uFEFF"))
        assertEquals("قال", HadithSearch.normalize("\u202Bقال\u202C"))
    }

    @Test
    fun `match expression prefixes every bare word joined by implicit and`() {
        // كلمة واحدة تبقى بادئةً خالصة
        assertEquals("\"الصلاه\"*", HadithSearch.matchExpression("الصَّلَاةَ"))
        // كلمتان فأكثر: بادئة لكل كلمة وAND ضمني (توجيه المالك 2026-12-21)
        assertEquals(
            "\"قل\"* \"الحمد\"*",
            HadithSearch.matchExpression("قل الحمد"),
        )
        // التطبيع يمر عبر التعبير — أي صورة للكلمة تصير نفس البادئة
        assertEquals(
            HadithSearch.matchExpression("الأئمة"),
            HadithSearch.matchExpression("الائمة"),
        )
    }

    @Test
    fun `match expression treats quoted phrase as exact with final prefix`() {
        assertEquals(
            "\"الطهور شطر الايمان\"*",
            HadithSearch.matchExpression("\"الطهور شطر الايمان\""),
        )
        // العبارة الحرفية مع كلماتٍ متفرقة تضمّ معاً بـ AND
        assertEquals(
            "\"الطهور شطر\"* \"الايمان\"*",
            HadithSearch.matchExpression("\"الطهور شطر\" الايمان"),
        )
    }

    @Test
    fun `match expression honors explicit or`() {
        assertEquals(
            "\"الصلاه\"* OR \"الزكاه\"*",
            HadithSearch.matchExpression("الصلاة أو الزكاة"),
        )
        assertEquals(
            "\"الصلاه\"* OR \"الزكاه\"*",
            HadithSearch.matchExpression("الصلاة OR الزكاة"),
        )
        // بلا كلمة «أو/OR» فلا وضع OR — بادئةٌ لكل كلمة بـ AND ضمني،
        // ورموز FTS الخاصة (*) لا تتسرب إلى التعبير
        assertEquals(
            "\"حديث\"* \"نبوي\"*",
            HadithSearch.matchExpression("حديث* نبوي?"),
        )
    }

    @Test
    fun `match expression returns null for empty or marks only`() {
        assertNull(HadithSearch.matchExpression(""))
        assertNull(HadithSearch.matchExpression("   "))
        assertNull(HadithSearch.matchExpression("، ؟ ! ــ"))
        assertNull(HadithSearch.matchExpression("\u064B\u064C")) // تشكيل فقط
    }

    @Test
    fun `match expression survives fts special characters`() {
        // علامات FTS5 الخاصة لا تتسرب إلى التعبير — كل كلمة داخل اقتباس
        assertEquals("\"الحديث\"*", HadithSearch.matchExpression("الحديث\""))
        // «NEAR» كلمة نصية مقتبسة لا صيغة جوار
        val nearExpr = HadithSearch.matchExpression("عشرة NEAR")
        assertTrue(nearExpr.orEmpty().contains("\"NEAR\"*"))
        assertFalse(nearExpr.orEmpty().contains(" NEAR ")) // لا «NEAR» عارية بين مسافات
    }

    @Test
    fun `smart query catches book plus number with any digits`() {
        // التوجيه: «البخاري 1» أو «صحيح مسلم 100» أو «مسلم حديث 100»
        assertEquals(
            HadithSearch.SmartQuery(setOf("bukhari"), "1"),
            HadithSearch.smartQuery("البخاري 1"),
        )
        assertEquals(
            HadithSearch.SmartQuery(setOf("muslim"), "100"),
            HadithSearch.smartQuery("صحيح مسلم 100"),
        )
        assertEquals(
            HadithSearch.SmartQuery(setOf("muslim"), "100"),
            HadithSearch.smartQuery("مسلم حديث ١٠٠"),
        )
        assertEquals(
            HadithSearch.SmartQuery(setOf("tirmidhi"), "1205"),
            HadithSearch.smartQuery("جامع الترمذي 1205"),
        )
        assertEquals(
            HadithSearch.SmartQuery(setOf("abudawud"), "907"),
            HadithSearch.smartQuery("أبو داود ٩٠٧"),
        )
    }

    @Test
    fun `smart query opens book by name alone`() {
        assertEquals(
            HadithSearch.SmartQuery(setOf("bukhari"), null),
            HadithSearch.smartQuery("صحيح البخاري"),
        )
        assertEquals(
            HadithSearch.SmartQuery(setOf("nasai"), null),
            HadithSearch.smartQuery("النسائي"),
        )
    }

    @Test
    fun `smart query rejects ordinary text mentioning a book`() {
        // «حدثنا مسلم» نصُّ حديثٍ عادي — لا يُفتح بها كتاب مسلم
        assertNull(HadithSearch.smartQuery("حدثنا مسلم عن قتادة"))
        // عبارة مقتبسة طلبٌ حرفيٌّ صريح لا اكتشافاً
        assertNull(HadithSearch.smartQuery("\"البخاري\""))
        assertNull(HadithSearch.smartQuery(""))
        assertNull(HadithSearch.smartQuery("صلاة الجمعة")) // كلمة غريبة تُسقط الاكتشاف
    }

    @Test
    fun `pure number catches plain digits and arabic digits`() {
        assertEquals("5", HadithSearch.pureNumber("٥"))
        assertEquals("7563", HadithSearch.pureNumber("7563"))
        assertEquals("40", HadithSearch.pureNumber("٤٠"))
        assertEquals("12", HadithSearch.pureNumber(" 12 "))
    }

    @Test
    fun `pure number strips polite words like hadith and raqm`() {
        assertEquals("5", HadithSearch.pureNumber("حديث ٥"))
        assertEquals("14", HadithSearch.pureNumber("الحديث ١٤"))
        assertEquals("1200", HadithSearch.pureNumber("رقم 1200"))
        assertEquals("7", HadithSearch.pureNumber("الرقم ٧"))
    }

    @Test
    fun `pure number rejects mixed words and empty`() {
        assertNull(HadithSearch.pureNumber(""))
        assertNull(HadithSearch.pureNumber("   "))
        assertNull(HadithSearch.pureNumber("انما الاعمال"))
        assertNull(HadithSearch.pureNumber("١٢ سنة")) // رقم مع كلمة غير عطف
        assertNull(HadithSearch.pureNumber("حديث")) // كلمة العطف وحدها ليست رقماً
        assertNull(HadithSearch.pureNumber("12a"))
    }

    @Test
    fun `highlight tokens exclude noise and dedupe`() {
        assertEquals(
            listOf("الطهور", "شطر", "الايمان"),
            HadithSearch.highlightTokens("الطُّهُور شطر الايمان"),
        )
        assertTrue(HadithSearch.highlightTokens("حديث ٥ أو الصلاة").contains("الصلاه"))
        assertFalse(HadithSearch.highlightTokens("حديث ٥ أو الصلاة").contains("او"))
        assertTrue(
            HadithSearch.highlightTokens("\"الطهور شطر\" الايمان")
                .containsAll(listOf("الطهور", "شطر", "الايمان")),
        )
    }
}
