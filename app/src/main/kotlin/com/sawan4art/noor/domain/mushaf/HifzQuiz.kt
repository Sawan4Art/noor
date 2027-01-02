package com.sawan4art.noor.domain.mushaf

import kotlin.random.Random

/**
 * **vc50151 — البند ٧: نظام مراجعة الآيات المحفوظة بالاختبارات** (توجيه
 * المالك: «أضف نظام اختبارات لمراجعة الآيات المحفوظة بثلاثة أساليب
 * يختار المستخدم منها: أكمل الآية — اختيار من متعدد، وما الآية التالية؟،
 * ومن أي سورة؟ — واجعل نظام الحفظ يشمل الاختيارات والاختبارات»).
 *
 * منطقٌ نقيٌّ بلا أندرويد: المُدخلات نصوصٌ جاهزة من قاعدة المصحف،
 * والمخرجات أسئلةٌ بأربعة خياراتٍ وخيارٌ صحيحٌ واحد — قابلٌ للاختبار
 * الوحدوي على JVM كما باقي ملفات domain.
 *
 * الأساليب الثلاثة:
 * 1) [HifzQuizType.COMPLETE] «أكمل الآية» — يُعرض الشطر الأول من الآية
 *    ويُختار تكملتها الصحيحة من بين تكملاتٍ مشوِّشة.
 * 2) [HifzQuizType.NEXT] «ما الآية التالية؟» — تُعرض الآية ويُختار نص
 *    الآية التي تليها من بين نصوصٍ مشوِّشة.
 * 3) [HifzQuizType.SURAH] «من أي سورة؟» — تُعرض نص الآية ويُختار اسم
 *    سورتها من بين أسماءٍ مشوِّشة.
 */
enum class HifzQuizType(val label: String) {
    COMPLETE("أكمل الآية"),
    NEXT("ما الآية التالية؟"),
    SURAH("من أي سورة؟"),
}

/** سؤال مراجعة واحد — أربعة خياراتٍ وخيارٌ صحيحٌ واحد */
data class HifzQuizQuestion(
    val type: HifzQuizType,
    /** السورة ورقم الآية الأصلية للمرجعية */
    val sura: Int,
    val ayah: Int,
    /** نص السؤال المعروض (الشطر الأول، أو الآية، أو الآية مع سطر التوجيه) */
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

    /** أقصى طولٍ يُعرض من نص الآية في سؤال «من أي سورة؟» كي لا يُقصّ الإطار */
    private const val SURAH_PROMPT_MAX = 200

    /** الحد الأدنى لطول الآية كي يُقسَم شطراً في «أكمل الآية» */
    private const val SPLIT_MIN_LENGTH = 24

    /**
     * بناء أسئلة المراجعة — آيةٌ واحدةٌ لكل سؤالٍ بترتيبٍ مخلوطٍ ببذرة
     * ثابتة، والمشوِّشات من آياتٍ أخرى حقيقية (لا نصوصٍ مُلفَّقة)،
     * والآيات الغائية (قصيرةٌ جداً أو بلا آيةٍ تاليةٍ للأسلوب «التالية»)
     * تُتخطّى فلا سؤالاً مكسوراً.
     *
     * @param memorized الآيات المحفوظة (مصدر الأسئلة)
     * @param distractorPool آياتٌ حقيقيةٌ مرشحةٌ للتشويش (من القاعدة)
     * @param nextTexts نص الآية التالية لكل مفتاحٍ «سورة:آية» من المحفوظ
     *        — الغائب يعني «لا آية تالية» فيتخطى السؤال في أسلوب NEXT
     * @param surahNames أسماء السور مفهرسةً برقمها (لأسلوب SURAH)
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
        val picked = memorized.shuffled(rng).take(count.coerceAtLeast(1))
        val questions = mutableListOf<HifzQuizQuestion>()
        for (ayah in picked) {
            val question = when (type) {
                HifzQuizType.COMPLETE -> buildComplete(ayah, distractorPool, rng)
                HifzQuizType.NEXT -> buildNext(ayah, nextTexts, distractorPool, rng)
                HifzQuizType.SURAH -> buildSurah(ayah, surahNames, rng)
            }
            if (question != null) questions += question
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

    /** «من أي سورة؟» — نص الآية معروضٌ واسم السورة يُختار */
    private fun buildSurah(
        ayah: HifzAyah,
        surahNames: Map<Int, String>,
        rng: Random,
    ): HifzQuizQuestion? {
        val correctName = surahNames[ayah.sura]?.trim().orEmpty()
        if (correctName.isBlank()) return null
        val prompt = ayah.text.trim().let {
            if (it.length > SURAH_PROMPT_MAX) it.take(SURAH_PROMPT_MAX).trim() + " …" else it
        }
        // المشوِّشات: أسماء سورٍ أخرى بلا تكرارٍ ولا مطابقةٍ للصحيح
        val wrongNames = surahNames.entries.asSequence()
            .map { it.value.trim() }
            .filter { it.isNotBlank() && it != correctName }
            .distinct()
            .shuffled(rng)
            .take(OPTIONS_COUNT - 1)
            .toList()
        if (wrongNames.size < OPTIONS_COUNT - 1) return null
        val options = (wrongNames + correctName).shuffled(rng)
        return HifzQuizQuestion(
            type = HifzQuizType.SURAH,
            sura = ayah.sura,
            ayah = ayah.ayah,
            prompt = prompt,
            options = options,
            correctIndex = options.indexOf(correctName),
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
