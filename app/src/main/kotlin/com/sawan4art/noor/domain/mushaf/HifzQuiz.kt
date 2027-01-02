package com.sawan4art.noor.domain.mushaf

import com.sawan4art.noor.util.Hijri
import kotlin.random.Random

/**
 * **vc50154 — البند ١ — إعادة تنظيم اختبارات الحفظ الميسر** (توجيه
 * المالك 2027-01-02): حُذف اختبار «من أي سورة؟» («غير منطقي لأن اسم
 * السورة معروف/ظاهر أصلًا») وأُضيفت الأساليب الجديدة الثلاثة.
 *
 * منطقٌ نقيٌّ بلا أندرويد: المُدخلات نصوصٌ جاهزة من قاعدة المصحف،
 * والمخرجات أسئلةٌ بأربعة خياراتٍ وخيارٌ صحيحٌ واحد — قابلٌ للاختبار
 * الوحدوي على JVM كما باقي ملفات domain.
 *
 * الأساليب:
 * 1) [HifzQuizType.COMPLETE] «أكمل الآية» — يُعرض الشطر الأول من الآية
 *    ويُختار تكملتها الصحيحة من بين تكملاتٍ مشوِّشة.
 * 2) [HifzQuizType.NEXT] «ما الآية التالية؟» — تُعرض الآية ويُختار نص
 *    الآية التي تليها من بين نصوصٍ مشوِّشة.
 * 3) [HifzQuizType.WORD] «أكمل كلمة أو كلمتين» — يُعرض جزءٌ من الآية
 *    وفيه فراغٌ لكلمةٍ أو كلمتين، وتُختار التكملة الصحيحة من عدة
 *    اختيارات (أصعبٌ من «أكمل الآية»).
 * 4) [HifzQuizType.WORD_BY_WORD] «أكمل الآية كلمة بكلمة» — يُعرض اسم
 *    السورة ورقم الآية وأول كلمةٍ أو كلمتين كنقطةِ بداية، ثم تُعرض
 *    اختياراتٌ للكلمة التالية، وبعد الإجابة الصحيحة ينتقل للكلمة
 *    التي تليها كلمةً كلمةً حتى نهاية الآية فتُعرض النتيجة النهائية
 *    — سلسلةُ أسئلةٍ لآيةٍ واحدةٍ في الجلسة.
 * 5) [HifzQuizType.MIXED] «الاختبار الشامل» — يجمع كل الأساليب
 *    (أكمل الآية / ما الآية التالية / أكمل كلمة أو كلمتين / أكمل
 *    كلمة بكلمة) عشوائياً على الآيات المحددة.
 */
enum class HifzQuizType(val label: String) {
    COMPLETE("أكمل الآية"),
    NEXT("ما الآية التالية؟"),
    WORD("أكمل كلمة أو كلمتين"),
    WORD_BY_WORD("أكمل الآية كلمة بكلمة"),
    MIXED("الاختبار الشامل"),
}

/** سؤال مراجعة واحد — أربعة خياراتٍ وخيارٌ صحيحٌ واحد */
data class HifzQuizQuestion(
    val type: HifzQuizType,
    /** السورة ورقم الآية الأصلية للمرجعية */
    val sura: Int,
    val ayah: Int,
    /** نص السؤال المعروض (الشطر، أو الآية، أو البداية المكتملة كلمةً كلمة) */
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
)

/** آية محفوظة أو مرشحة للتشويش — نصها العثماني كما في قاعدة الطبعة */
data class HifzAyah(val sura: Int, val ayah: Int, val text: String) {
    val key: String get() = "$sura:$ayah"
}

/** نتيجة جلسة مراجعة — للعدّ في نهاية الاختبار */
data class HifzQuizResult(val total: Int, val correct: Int)

object HifzQuiz {

    /** عدد الخيارات في كل سؤال — أربعة اختياراتٍ كما توجيه المالك */
    const val OPTIONS_COUNT = 4

    /** الحد الأدنى لطول الآية كي يُقسَم شطراً في «أكمل الآية» */
    private const val SPLIT_MIN_LENGTH = 24

    /** الحد الأدنى لعدد كلمات الآية في أسلوبَي الكلمات */
    private const val WORDS_MIN = 5

    /** نطاق طول الآية المفضَّل في «كلمة بكلمة» — جلسةٌ معقولةٌ لا طويلة */
    private const val WORDS_PREFERRED_MAX = 20

    /**
     * بناء أسئلة المراجعة — المشوِّشات من آياتٍ أخرى حقيقية (لا نصوصٍ
     * مُلفَّقة)، والآيات الغائية (قصيرةٌ جداً أو بلا آيةٍ تاليةٍ للأسلوب
     * «التالية») تُتخطّى فلا سؤالاً مكسوراً.
     *
     * في «أكمل الآية كلمة بكلمة» تُبنى سلسلةُ آيةٍ واحدةٍ كلمةً كلمةً
     * حتى نهايتها — سؤالٌ لكل كلمةٍ تاليةٍ — فالنتيجة النهائية تظهر
     * بعد إكمال الآية كما أمر المالك.
     *
     * @param memorized الآيات المحفوظة (مصدر الأسئلة)
     * @param distractorPool آياتٌ حقيقيةٌ مرشحةٌ للتشويش (من القاعدة)
     * @param nextTexts نص الآية التالية لكل مفتاحٍ «سورة:آية» من المحفوظ
     *        — الغائب يعني «لا آية تالية» فيتخطى السؤال في أسلوب NEXT
     * @param surahNames أسماء السور مفهرسةً برقمها (لترويسة «كلمة بكلمة»)
     * @param count عدد الأسئلة المطلوب
     * @param seed بذرة الخلط — ثابتةٌ في الاختبارات
     */
    fun buildQuestions(
        memorized: List<HifzAyah>,
        distractorPool: List<HifzAyah>,
        nextTexts: Map<String, String>,
        surahNames: Map<Int, String>,
        type: HifzQuizType,
        count: Int = 10,
        seed: Long = System.nanoTime(),
    ): List<HifzQuizQuestion> {
        if (memorized.isEmpty()) return emptyList()
        val rng = Random(seed)
        val questions = mutableListOf<HifzQuizQuestion>()
        when (type) {
            HifzQuizType.WORD_BY_WORD -> {
                val ayah = pickChainAyah(memorized, rng) ?: return emptyList()
                questions += buildWordByWordChain(ayah, surahNames, distractorPool, rng)
            }
            else -> {
                val picked = memorized.shuffled(rng).take(count.coerceAtLeast(1))
                for (ayah in picked) {
                    val question = when (type) {
                        HifzQuizType.COMPLETE -> buildComplete(ayah, distractorPool, rng)
                        HifzQuizType.NEXT -> buildNext(ayah, nextTexts, distractorPool, rng)
                        HifzQuizType.WORD -> buildWord(ayah, distractorPool, rng)
                        HifzQuizType.MIXED -> buildMixed(ayah, nextTexts, distractorPool, surahNames, rng)
                        HifzQuizType.WORD_BY_WORD -> null // فُعِلت أعلاه كشريطٍ كامل
                    }
                    if (question != null) questions += question
                }
            }
        }
        return questions
    }

    /** «أكمل الآية» — شطرٌ معلومٌ وتكملةٌ تُختار من بين تكملاتٍ حقيقية */
    private fun buildComplete(
        ayah: HifzAyah,
        pool: List<HifzAyah>,
        rng: Random,
    ): HifzQuizQuestion? {
        val text = ayah.text.trim()
        if (text.length < SPLIT_MIN_LENGTH) return null
        val split = splitPoint(text, rng)
        val head = text.take(split).trim()
        val tail = text.substring(split).trim()
        if (head.isBlank() || tail.isBlank()) return null
        // المشوِّشات: تكملات آياتٍ أخرى حقيقية لا تشبه الصحيحة
        val wrongTails = pool.asSequence()
            .map { it.text.trim() }
            .map { it.substring(splitPoint(it, rng)).trim() }
            .filter { it.isNotBlank() && it != tail }
            .distinct()
            .take(OPTIONS_COUNT - 1)
            .toList()
        if (wrongTails.size < OPTIONS_COUNT - 1) return null
        val options = (wrongTails + tail).shuffled(rng)
        return HifzQuizQuestion(
            type = HifzQuizType.COMPLETE,
            sura = ayah.sura,
            ayah = ayah.ayah,
            prompt = head + " …",
            options = options,
            correctIndex = options.indexOf(tail),
        )
    }

    /** «ما الآية التالية؟» — الآية معروضةٌ والنص التاليُ يُختار */
    private fun buildNext(
        ayah: HifzAyah,
        nextTexts: Map<String, String>,
        pool: List<HifzAyah>,
        rng: Random,
    ): HifzQuizQuestion? {
        val next = nextTexts[ayah.key]?.trim().orEmpty()
        if (next.isBlank()) return null // آخر آيةٍ في سورتها أو النص غائب
        val wrongs = pool.asSequence()
            .map { it.text.trim() }
            .filter { it.isNotBlank() && it != next && it != ayah.text.trim() }
            .distinct()
            .take(OPTIONS_COUNT - 1)
            .toList()
        if (wrongs.size < OPTIONS_COUNT - 1) return null
        val options = (wrongs + next).shuffled(rng)
        return HifzQuizQuestion(
            type = HifzQuizType.NEXT,
            sura = ayah.sura,
            ayah = ayah.ayah,
            prompt = ayah.text.trim(),
            options = options,
            correctIndex = options.indexOf(next),
        )
    }

    // ===== «أكمل كلمة أو كلمتين» و«كلمة بكلمة» — أدواتٌ مشتركة =====

    /** كلمات نصٍّ عثماني — على الفراغاتِ بلا فراغاتٍ فارغة */
    private fun wordsOf(text: String): List<String> =
        text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }

    /**
     * «أكمل كلمة أو كلمتين من آية» — يُعرض جزءٌ من الآية وفيه فراغٌ
     * (……) لكلمةٍ واحدةٍ أو كلمتين متجاورتين، ويُختار الملء الصحيح
     * من عدة اختياراتٍ — تشويشٌ من كلمات الآية نفسها وكلماتٍ حقيقيةٍ
     * من آياتٍ أخرى.
     */
    private fun buildWord(
        ayah: HifzAyah,
        pool: List<HifzAyah>,
        rng: Random,
    ): HifzQuizQuestion? {
        val words = wordsOf(ayah.text)
        if (words.size < WORDS_MIN) return null
        val blankLen = if (words.size >= 7 && rng.nextBoolean()) 2 else 1
        val start = rng.nextInt(1, words.size - blankLen + 1)
        val blankRange = start until start + blankLen
        val correct = words.subList(start, start + blankLen).joinToString(" ")
        val prompt = words.mapIndexed { i, w -> if (i in blankRange) "……" else w }
            .joinToString(" ")
        // المشوِّشات: كلمات الآية نفسها (خارج الفراغ) وكلماتٌ ومقاطعٌ
        // من آياتٍ أخرى حقيقية — كلمةً واحدةً أو كلمتين مثل حجم الفراغ
        val sameWords = words.filterIndexed { i, w -> i !in blankRange && w != correct }
        val wrongs: List<String> = if (blankLen == 1) {
            (sameWords + pool.flatMap { wordsOf(it.text) })
                .filter { it.isNotBlank() && it != correct }
                .distinct()
        } else {
            pool.flatMap { a -> wordsOf(a.text).windowed(2).map { it.joinToString(" ") } }
                .filter { it.isNotBlank() && it != correct }
                .distinct()
        }.shuffled(rng).take(OPTIONS_COUNT - 1)
        if (wrongs.size < OPTIONS_COUNT - 1) return null
        val options = (wrongs + correct).shuffled(rng)
        return HifzQuizQuestion(
            type = HifzQuizType.WORD,
            sura = ayah.sura,
            ayah = ayah.ayah,
            prompt = prompt,
            options = options,
            correctIndex = options.indexOf(correct),
        )
    }

    /**
     * سؤال «كلمة بكلمة» واحد — ترويسةُ السورة والآية ثم الكلمات
     * المكتملة حتى الآن، والكلمة التاليةُ تُختار من بين اختياراتٍ
     * حقيقيةٍ من الآية نفسها وآياتٍ أخرى.
     */
    private fun buildWordStep(
        ayah: HifzAyah,
        surahNames: Map<Int, String>,
        shown: List<String>,
        correctWord: String,
        wordPool: List<String>,
        rng: Random,
    ): HifzQuizQuestion? {
        val name = surahNames[ayah.sura]?.trim().orEmpty()
        if (name.isBlank() || correctWord.isBlank()) return null
        val header = "$name — الآية " + Hijri.arabicDigits(ayah.ayah.toString())
        val prompt = header + "\n" + shown.joinToString(" ")
        val wrongs = (wordPool + shown)
            .filter { it.isNotBlank() && it != correctWord }
            .distinct()
            .shuffled(rng)
            .take(OPTIONS_COUNT - 1)
            .toList()
        if (wrongs.size < OPTIONS_COUNT - 1) return null
        val options = (wrongs + correctWord).shuffled(rng)
        return HifzQuizQuestion(
            type = HifzQuizType.WORD_BY_WORD,
            sura = ayah.sura,
            ayah = ayah.ayah,
            prompt = prompt,
            options = options,
            correctIndex = options.indexOf(correctWord),
        )
    }

    /**
     * سلسلة «أكمل الآية كلمة بكلمة» كاملةً لآيةٍ واحدة — أول كلمةٍ
     * أو كلمتين نقطةَ بداية، وسؤالٌ لكل كلمةٍ تاليةٍ حتى نهاية الآية.
     */
    private fun buildWordByWordChain(
        ayah: HifzAyah,
        surahNames: Map<Int, String>,
        pool: List<HifzAyah>,
        rng: Random,
    ): List<HifzQuizQuestion> {
        val words = wordsOf(ayah.text)
        if (words.size < WORDS_MIN) return emptyList()
        val name = surahNames[ayah.sura]?.trim().orEmpty()
        if (name.isBlank()) return emptyList()
        val starter = if (words.size >= WORDS_MIN) 2 else 1
        val wordPool = words.drop(starter) + pool.asSequence().flatMap { wordsOf(it.text).asSequence() }
        val out = mutableListOf<HifzQuizQuestion>()
        for (i in starter until words.size) {
            val step = buildWordStep(
                ayah = ayah,
                surahNames = surahNames,
                shown = words.subList(0, i).toList(),
                correctWord = words[i],
                wordPool = wordPool,
                rng = rng,
            ) ?: continue
            out += step
        }
        return out.toList()
    }

    /** اختيار آية «كلمة بكلمة» — المفضَّل متوسطُ الطول كي تبقى الجلسة معقولة */
    private fun pickChainAyah(memorized: List<HifzAyah>, rng: Random): HifzAyah? {
        val suitable = memorized.filter { wordsOf(it.text).size in WORDS_MIN..WORDS_PREFERRED_MAX }
        val source = if (suitable.isNotEmpty()) suitable else memorized
        return source.randomOrNull(rng)
    }

    /**
     * سؤال «الاختبار الشامل» — نوعٌ عشوائيٌّ لكل آيةٍ من الأساليب
     * الأربعة (أكمل الآية / ما الآية التالية / أكمل كلمة أو كلمتين /
     * أكمل كلمة بكلمة بخطوةٍ واحدةٍ)، ونوعُ السؤال الناتج يحمل
     * الأسلوب الفعلي الذي بُني به.
     */
    private fun buildMixed(
        ayah: HifzAyah,
        nextTexts: Map<String, String>,
        pool: List<HifzAyah>,
        surahNames: Map<Int, String>,
        rng: Random,
    ): HifzQuizQuestion? = when (rng.nextInt(4)) {
        0 -> buildComplete(ayah, pool, rng)
        1 -> buildNext(ayah, nextTexts, pool, rng)
        2 -> buildWord(ayah, pool, rng)
        else -> buildMixedWordStep(ayah, surahNames, pool, rng)
    }

    /** خطوةُ «كلمة بكلمة» واحدةٍ للاختبار الشامل — بداية الآية والكلمة التالية */
    private fun buildMixedWordStep(
        ayah: HifzAyah,
        surahNames: Map<Int, String>,
        pool: List<HifzAyah>,
        rng: Random,
    ): HifzQuizQuestion? {
        val words = wordsOf(ayah.text)
        if (words.size < WORDS_MIN + 1) return null
        val starter = 2
        val wordPool = words.drop(starter) + pool.asSequence().flatMap { wordsOf(it.text).asSequence() }
        return buildWordStep(
            ayah = ayah,
            surahNames = surahNames,
            shown = words.subList(0, starter).toList(),
            correctWord = words[starter],
            wordPool = wordPool,
            rng = rng,
        )
    }

    /**
     * نقطة القسم بين شطرَي الآية — حول منتصف النص على حدِّ فراغٍ كي لا
     * تنقسم الكلمة، مع عشوائيةٍ هادئةٍ كي لا يتكرر نفس الشطر كل مرة
     */
    private fun splitPoint(text: String, rng: Random): Int {
        if (text.length <= SPLIT_MIN_LENGTH) return text.length / 2
        val middle = text.length / 2
        val jitter = rng.nextInt(-text.length / 6, text.length / 6 + 1)
        val target = (middle + jitter).coerceIn(SPLIT_MIN_LENGTH / 2, text.length - 1)
        // أقرب فراغٍ إلى الهدف كي يبقى الشطرَان كلمتين متمكنتين
        val spaceBefore = text.lastIndexOf(' ', target)
        val spaceAfter = text.indexOf(' ', target)
        val cut = when {
            spaceBefore > 0 && (spaceAfter < 0 || target - spaceBefore <= spaceAfter - target) -> spaceBefore
            spaceAfter > 0 -> spaceAfter
            else -> target
        }
        return cut.coerceIn(1, text.length - 1)
    }
}
