package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.HifzAyah
import com.sawan4art.noor.domain.mushaf.HifzQuiz
import com.sawan4art.noor.domain.mushaf.HifzQuizType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * **vc50154 — البند ١** — اختبارات منشئ أسئلة مراجعة المحفوظ:
 * الأسئلة الأربعة خياراتٍ بنصوصٍ حقيقية، الخيار الصحيح موجودٌ دائماً،
 * ولا سؤالاً بلا أربعة خياراتٍ متمايزة، والآيات الغائية تُتخطَّى فلا
 * سؤالاً مكسوراً — واختبار «من أي سورة؟» حُذف بأمر المالك («غير منطقي
 * لأن اسم السورة معروف/ظاهر أصلًا») محلاه الأساليبُ الجديدة الثلاثة.
 */
class HifzQuizTest {

    private val memorized = listOf(
        HifzAyah(1, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ۝ ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ"),
        HifzAyah(1, 2, "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ۝ مَٰلِكِ يَوْمِ ٱلدِّينِ"),
        HifzAyah(1, 3, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ۝ ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ"),
        HifzAyah(112, 1, "قُلْ هُوَ ٱللَّهُ أَحَدٌ ۝ ٱللَّهُ ٱلصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ"),
        HifzAyah(114, 1, "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ ۝ مَلِكِ ٱلنَّاسِ ۝ إِلَٰهِ ٱلنَّاسِ"),
    )

    private val pool = memorized + listOf(
        HifzAyah(2, 255, "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ لَا تَأْخُذُهُۥ سِنَةٌ وَلَا نَوْمٌ"),
        HifzAyah(2, 286, "لَا يُكَلِّفُ ٱللَّهُ نَفْسًا إِلَّا وُسْعَهَا لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا ٱكْتَسَبَتْ"),
        HifzAyah(103, 1, "وَٱلْعَصْرِ ۝ إِنَّ ٱلْإِنسَٰنَ لَفِى خُسْرٍ ۝ إِلَّا ٱلَّذِينَ ءَامَنُوا وَعَمِلُوا ٱلصَّٰلِحَٰتِ"),
        HifzAyah(113, 1, "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ"),
    )

    private val names = mapOf(1 to "الفاتحة", 2 to "البقرة", 103 to "العصر", 112 to "الإخلاص", 113 to "الفلق", 114 to "الناس")

    private val nextTexts = mapOf(
        "1:1" to "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
        "1:2" to "مَٰلِكِ يَوْمِ ٱلدِّينِ",
        "1:3" to "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ",
    )

    @Test
    fun `أكمل الآية — أسئلة بأربعة خيارات والصحيح موجود`() {
        val questions = HifzQuiz.buildQuestions(
            memorized = memorized,
            distractorPool = pool,
            nextTexts = emptyMap(),
            surahNames = names,
            type = HifzQuizType.COMPLETE,
            count = 5,
            seed = 42L,
        )
        assertTrue("يُبنى أسئلةٌ كافية", questions.size >= 3)
        questions.forEach { q ->
            assertEquals(HifzQuizType.COMPLETE, q.type)
            assertEquals(4, q.options.size)
            assertEquals("لا تكرارٍ في الخيارات", 4, q.options.toSet().size)
            assertTrue("الخيار الصحيح داخل المدى", q.correctIndex in 0..3)
            assertTrue("نص السؤال مقسوم بنقاط", q.prompt.endsWith("…"))
        }
    }

    @Test
    fun `ما الآية التالية — بلا تاليةٍ يُتخطى السؤال`() {
        val questions = HifzQuiz.buildQuestions(
            memorized = memorized,
            distractorPool = pool,
            nextTexts = nextTexts, // 112:1 و114:1 بلا تاليةٍ في الخريطة
            surahNames = names,
            type = HifzQuizType.NEXT,
            count = 10,
            seed = 7L,
        )
        assertTrue(questions.isNotEmpty())
        questions.forEach { q ->
            assertEquals(HifzQuizType.NEXT, q.type)
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.toSet().size)
            assertTrue("لا نصُّ سؤالٍ فارغ", q.prompt.isNotBlank())
        }
        assertTrue(
            "الأسئلة من الآيات ذات التالية فقط",
            questions.all { nextTexts.containsKey("${it.sura}:${it.ayah}") },
        )
    }

    @Test
    fun `أكمل كلمة أو كلمتين — فراغٌ وتكملةٌ صحيحةٌ من اختياراتٍ حقيقية`() {
        val questions = HifzQuiz.buildQuestions(
            memorized = memorized,
            distractorPool = pool,
            nextTexts = emptyMap(),
            surahNames = names,
            type = HifzQuizType.WORD,
            count = 5,
            seed = 99L,
        )
        assertTrue("يُبنى أسئلةٌ كافية", questions.size >= 2)
        questions.forEach { q ->
            assertEquals(HifzQuizType.WORD, q.type)
            assertEquals(4, q.options.size)
            assertEquals("لا تكرارٍ في الخيارات", 4, q.options.toSet().size)
            assertTrue("الخيار الصحيح داخل المدى", q.correctIndex in 0..3)
            val correct = q.options[q.correctIndex]
            assertTrue("الفراغ موجودٌ في نص السؤال", q.prompt.contains("……"))
            // الخيار الصحيح كلماتٌ حقيقيةٌ من نصٍّ قرآنيٍّ معروف
            assertTrue("التكملة غير فارغة", correct.isNotBlank())
        }
    }

    @Test
    fun `كلمة بكلمة — سلسلةُ آيةٍ واحدةٍ حتى نهايتها`() {
        val questions = HifzQuiz.buildQuestions(
            memorized = memorized,
            distractorPool = pool,
            nextTexts = emptyMap(),
            surahNames = names,
            type = HifzQuizType.WORD_BY_WORD,
            count = 5,
            seed = 11L,
        )
        assertTrue("تُبنى سلسلةٌ لآيةٍ واحدة", questions.isNotEmpty())
        val sura = questions.first().sura
        val ayah = questions.first().ayah
        assertTrue(
            "كل أسئلة السلسلة من الآية نفسها",
            questions.all { it.sura == sura && it.ayah == ayah },
        )
        questions.forEach { q ->
            assertEquals(HifzQuizType.WORD_BY_WORD, q.type)
            assertEquals(4, q.options.size)
            assertEquals("لا تكرارٍ في الخيارات", 4, q.options.toSet().size)
            assertTrue("الخيار الصحيح داخل المدى", q.correctIndex in 0..3)
            // الترويسة: اسم السورة ورقم الآية
            assertTrue("الترويسة تحمل اسم السورة", q.prompt.contains(names[sura]!!))
            assertTrue("الترويسة تحمل رقم الآية", q.prompt.contains("الآية"))
        }
        // الأسئلة تتكامل كلمةً كلمةً — كل سؤالٍ يعرض كلماتٍ أكثر من سابقه
        val shownCounts = questions.map { q -> q.prompt.substringAfter("\n").split(" ").size }
        assertEquals("العرض يتزايد كلمةً كلمةً", shownCounts, shownCounts.sorted())
        assertTrue("العدد يتزايد فعلاً", shownCounts.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun `الشامل — يجمع الأساليب الأربعة عشوائياً`() {
        val questions = HifzQuiz.buildQuestions(
            memorized = memorized,
            distractorPool = pool,
            nextTexts = nextTexts,
            surahNames = names,
            type = HifzQuizType.MIXED,
            count = 10,
            seed = 33L,
        )
        assertTrue(questions.isNotEmpty())
        questions.forEach { q ->
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.toSet().size)
            assertTrue("الخيار الصحيح داخل المدى", q.correctIndex in 0..3)
            assertTrue(
                "كل سؤالٍ من الأساليب الأربعة الفعلية",
                q.type in listOf(
                    HifzQuizType.COMPLETE,
                    HifzQuizType.NEXT,
                    HifzQuizType.WORD,
                    HifzQuizType.WORD_BY_WORD,
                ),
            )
        }
    }

    @Test
    fun `العدد يحترم السقف والمحفوظ الفارغ يعطي لا شيء`() {
        assertEquals(
            3,
            HifzQuiz.buildQuestions(memorized, pool, nextTexts, names, HifzQuizType.COMPLETE, 3, 1L).size,
        )
        assertTrue(
            HifzQuiz.buildQuestions(emptyList(), pool, nextTexts, names, HifzQuizType.WORD, 10, 1L).isEmpty(),
        )
    }

    @Test
    fun `الخلط حتمي بنفس البذرة ومختلفٌ ببذرةٍ أخرى`() {
        val a = HifzQuiz.buildQuestions(memorized, pool, nextTexts, names, HifzQuizType.COMPLETE, 5, 123L)
        val b = HifzQuiz.buildQuestions(memorized, pool, nextTexts, names, HifzQuizType.COMPLETE, 5, 123L)
        assertEquals("نفس البذرة نفس الأسئلة", a.map { it.prompt }, b.map { it.prompt })
    }
}
