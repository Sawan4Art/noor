package com.sawan4art.noor.domain.khutbah

import com.sawan4art.noor.domain.hadith.HadithSearch
import com.sawan4art.noor.domain.mushaf.MushafSurahs

/**
 * اختصارات الآيات والأحاديث في كتابة الخطبة وتحويلُها — أمر المالك
 * 2026-12-26: «المطلوب إضافة ميزة تنسيق النص في شاشة كتابة خطبة الجمعة
 * لتحويل اختصارات الآيات والأحاديث إلى نصوصها الكاملة مع مراجعها».
 *
 * الصيغة (بين قوسين فقط): `(اسم السورة:رقم)` أو `(اسم الكتاب:رقم)`
 * والنطاق المتصل بنجمة `رقم1*رقم2` (255*258 = 255…258) — بالأرقام
 * العربية والإنجليزية، وبالتشكيل أو بدونه، مع تطبيع الأسماء (التشكيل،
 * الهمزات، «سورة»، «صحيح»، «سنن»).
 *
 * الناتج: كل آية بين ﴿ ﴾ بالخط العثماني المشكّل وكل حديث بين « »،
 * ثم **مرجعٌ واحد** لنفس السورة/الكتاب: [البقرة: 255-258] أو [البقرة: 255]
 * و[صحيح البخاري: 1-5] — **وفي النطاق المتعدد من الآيات يُرسَم رقمُ كل
 * آيةٍ بين الآيات** لتمييز نهايتها وبداية تاليةها: ﴿…﴾ (255) ﴿…﴾ (256)…
 * والآية الأخيرة يكفيها المرجع النهائي (أمر المالك 2026-12-29) —
 * والعنصر غير السليم لا يتحوّل ويُنَبَّه، ونصٌّ لا يطابق الصيغة يُترك
 * كما هو بلا تنبيه.
 *
 * هذه الوحدة **نقية** بلا أي أندرويد — مصادر النصوص (MushafDb وRoom)
 * تُمرَّر من الخارج عبر [AyahProvider]/[HadithProvider] فاختبارها وحدةً
 * حُرّ من قواعد البيانات، وكل فشلٍ يبقي الاختصار سليماً في مكانه.
 */
object KhutbahShortcut {

    /** نوع الاختصار — قرآنٌ أو حديثٌ أو اسمٌ لا نعرفه */
    enum class Kind { QURAN, HADITH }

    /**
     * اختصارٌ مفهوم من النص — موضعُه بالإزاحات [start]/[end] (نهايةٌ
     * حصرية) وبيانُه كاملاً أو سبب رفضه في [error].
     */
    data class Ref(
        val start: Int,
        val end: Int,
        val raw: String,
        val kind: Kind?,
        val surah: Int? = null,
        val bookKey: String? = null,
        val displayName: String? = null,
        val numbers: List<Int> = emptyList(),
        val error: String? = null,
    )

    /** مصدر نصوص الآيات وعدّها — يطبَّق من MushafDb في الطبقة الحية */
    interface AyahProvider {
        fun text(surah: Int, ayah: Int): String?
        fun count(surah: Int): Int
    }

    /** مصدر نصوص الأحاديث وحدودها — يطبَّق من Room (والاسم الرسمي في الفهرس) */
    interface HadithProvider {
        fun text(bookKey: String, number: String): String?
        fun maxNumber(bookKey: String): Int?
    }

    /** ناتج التحويل — النص الجديد وأسماء ما رُفض بلا تحويل */
    data class Result(val replacedText: String, val errors: List<String>)

    /**
     * مصدر أحاديثٍ من خريطةٍ محمّلة مسبقاً — جلبُ Room كلّه `suspend`
     * فيُحضَّر دفعةً واحدةً على نُقل الخلفية (أرقام النطاقات المطلوبة
     * فحسب) ثم يُغذّى التحويل المتزامن منها — وقيمة الحد `null` تعني
     * «لا حد معلوم» فيتجاوز فحص الحد ويُحاكم النقص عند الجلب.
     */
    class PreloadedHadiths(
        texts: Map<String, Map<Int, String>>,
        private val maxes: Map<String, Int?>,
    ) : HadithProvider {
        private val texts = texts.mapValues { (_, row) -> row.filterValues { it.isNotEmpty() } }

        override fun text(bookKey: String, number: String): String? =
            texts[bookKey]?.get(number.toIntOrNull() ?: Int.MIN_VALUE)

        override fun maxNumber(bookKey: String): Int? = maxes[bookKey]
    }

    /** مؤشّرات التلوين أثناء الكتابة — بلا أندرويد فتُختبَر حُرّة */
    enum class Mark { BRACKET, REF }

    /**
     * خريطة أسماء الكتب المطبَّعة → (مفتاحها، اسمها الرسمي) — تُبنى من
     * القاعدة الحية (name_ar) بمفتاحها الكامل ومفتاحها بعد سقوط
     * «صحيح/سنن/جامع» فتطابق «صحيح البخاري» و«البخاري» معاً.
     */
    fun buildBookIndex(
        books: List<Pair<String, String>>,
    ): Map<String, Pair<String, String>> {
        val index = LinkedHashMap<String, Pair<String, String>>()
        for ((key, name) in books) {
            val full = HadithSearch.normalize(name)
            index.putIfAbsent(full, key to name)
            val trimmed = dropQualifiers(full)
            if (trimmed.isNotEmpty() && trimmed != full) {
                index.putIfAbsent(trimmed, key to name)
            }
        }
        return index
    }

    /** تطبيع اسم الاختصار — التطبيع المعتمد ثم سقوط «سورة» وما شابهها */
    fun normalizeName(raw: String): String = dropQualifiers(HadithSearch.normalize(raw))

    /** سقوط مؤهّلات البداية — «سورة/سوره» و«صحيح/سنن/جامع» بعد التطبيع (ة→ه) */
    private fun dropQualifiers(normalized: String): String {
        val qualifiers = setOf("سوره", "صحيح", "سنن", "جامع")
        return normalized.split(' ')
            .dropWhile { it in qualifiers }
            .joinToString(" ")
            .trim()
    }

    /** فهرس أسماء السور المطبَّعة — من قائمة المصحف المعتمدة نفسها */
    private val SURAH_INDEX: Map<String, Int> by lazy {
        MushafSurahs.NAMES.withIndex()
            .associate { (i, name) -> HadithSearch.normalize(name) to (i + 1) }
    }

    /** مطابقة اسم سورة بعد التطبيع — يرد رقمها أو لا شيء */
    fun matchSurah(normalizedName: String): Int? = SURAH_INDEX[normalizedName]

    /**
     * أرقام الاختصار — هندية أو إنجليزية مفصولة بنجمة، موجبة، متصاعدة
     * (التراجع 258*255 معكوسٌ مرفوض)، وأي غريبٍ (حرف/فاصلة) يُرد لا شيء.
     */
    fun parseNumbers(raw: String): List<Int>? {
        val normalized = raw.map {
            if (it in '٠'..'٩') ('0' + (it - '٠')) else it
        }.joinToString("").trim()
        if (normalized.isEmpty()) return null
        val parts = normalized.split('*').map { it.trim() }
        if (parts.isEmpty() || parts.any { !it.matches(Regex("\\d+")) }) return null
        val numbers = parts.map { it.toInt() }
        if (numbers.any { it <= 0 }) return null
        for (i in 1 until numbers.size) {
            if (numbers[i] < numbers[i - 1]) return null
        }
        return numbers
    }

    /**
     * تحليل النص كله — كل قوسٍ `(…)` يحوي `:` يُحلَّل اسمُه وأرقامُه،
     * والمجهول يُرد بخطئه والنطاق يُفكَّ مدًىً متصلًا، والمرجع الواحد
     * للأرقام المتصلة يُرسم من أقلِّها إلى أكبرها.
     */
    fun parse(
        text: String,
        bookIndex: Map<String, Pair<String, String>> = emptyMap(),
    ): List<Ref> {
        val refs = ArrayList<Ref>()
        val bracket = Regex("\\(([^()\\n]+)\\)")
        for (m in bracket.findAll(text)) {
            val raw = m.groupValues[1]
            val colon = raw.indexOf(':')
            if (colon <= 0) continue // لا صيغةَ (لا اسم ولا نقطتين) — يُترك
            val nameRaw = raw.substring(0, colon).trim()
            val numbersRaw = raw.substring(colon + 1).trim()
            val name = normalizeName(nameRaw)
            val numbers = parseNumbers(numbersRaw)
            val start = m.range.first
            val end = m.range.last + 1
            if (name.isEmpty() || numbers == null) {
                refs.add(
                    Ref(
                        start, end, m.value, null,
                        error = "الاختصار «${m.value}» لا صيغةَ معروفة له — " +
                            "المطلوب (اسم:رقم) أو (اسم:رقم1*رقم2)",
                    ),
                )
                continue
            }
            val surah = matchSurah(name)
            if (surah != null) {
                refs.add(Ref(start, end, m.value, Kind.QURAN, surah = surah, displayName = MushafSurahs.name(surah), numbers = numbers))
                continue
            }
            val book = bookIndex[name]
            if (book != null) {
                refs.add(Ref(start, end, m.value, Kind.HADITH, bookKey = book.first, displayName = book.second, numbers = numbers))
                continue
            }
            refs.add(
                Ref(
                    start, end, m.value, null,
                    error = "لا نعرف سورةً أو كتاباً باسم «$nameRaw» — " +
                        "تحقّق من الاسم (مثال: (البقرة:255) أو (البخاري:1))",
                ),
            )
        }
        return refs
    }

    /**
     * التحويل دفعة واحدة — كل اختصارٍ سليم يتحوّل لنصّه الكامل ومرجعه
     * الواحد، والفاشل يبقى في مكانه مع تنبيهٍ بسببه، والنتيجة تُبنى
     * بإزاحاتٍ عكسيةٍ فلا يطأ تحويلُ كلٍّ موضعَ غيره.
     */
    fun transform(
        text: String,
        ayahs: AyahProvider,
        hadiths: HadithProvider,
        bookIndex: Map<String, Pair<String, String>> = emptyMap(),
    ): Result {
        val refs = parse(text, bookIndex)
        if (refs.isEmpty()) return Result(text, emptyList())
        val errors = ArrayList<String>()
        val out = StringBuilder(text)
        for (ref in refs.sortedByDescending { it.start }) {
            val replacement = when (ref.kind) {
                Kind.QURAN -> quranReplacement(ref, ayahs, errors)
                Kind.HADITH -> hadithReplacement(ref, hadiths, errors)
                else -> {
                    ref.error?.let(errors::add)
                    null
                }
            } ?: continue
            out.replace(ref.start, ref.end, replacement)
        }
        return Result(out.toString(), errors)
    }

    /** نص الآيات ﴿…﴾ والمرجع الواحد — أو لا شيء مع خطأٍ مُسجَّل */
    private fun quranReplacement(ref: Ref, ayahs: AyahProvider, errors: MutableList<String>): String? {
        val surah = ref.surah ?: return null
        val numbers = ref.numbers
        val lo = numbers.first()
        val hi = numbers.last()
        val count = ayahs.count(surah)
        if (hi > count) {
            errors.add(
                "«${ref.raw}» — سورة ${ref.displayName} عدّ آياتها $count " +
                    "والاختصار يطلب إلى $hi — لم يتحوّل",
            )
            return null
        }
        val parts = ArrayList<String>(hi - lo + 1)
        for (ayah in lo..hi) {
            val t = ayahs.text(surah, ayah)
            if (t.isNullOrBlank()) {
                errors.add("«${ref.raw}» — تعذّر جلب الآية $ayah من سورة ${ref.displayName} — لم يتحوّل")
                return null
            }
            parts.add("﴿$t﴾")
            // رقم الآية بين الآيات (أمر المالك 2026-12-29): في النطاق
            // المتعدد يُرسَم رقمُ كل آيةٍ بعدها لتمييز نهايتها وبداية
            // تاليةها — والآية الأخيرة يكفيها المرجع النهائي [السورة:
            // من-إلى]، والآية المفردة بلا رقمٍ نهائيًّا
            if (hi > lo && ayah < hi) parts.add("($ayah)")
        }
        parts.add("[${ref.displayName}: ${refLabel(lo, hi)}]")
        return parts.joinToString(" ")
    }

    /** نصوص الأحاديث «…» والمرجع الواحد — أو لا شيء مع خطأٍ مُسجَّل */
    private fun hadithReplacement(ref: Ref, hadiths: HadithProvider, errors: MutableList<String>): String? {
        val key = ref.bookKey ?: return null
        val numbers = ref.numbers
        val lo = numbers.first()
        val hi = numbers.last()
        val max = hadiths.maxNumber(key)
        if (max != null && hi > max) {
            errors.add(
                "«${ref.raw}» — كتاب ${ref.displayName} أكبر ترقيمٍ فيه $max " +
                    "والاختصار يطلب إلى $hi — لم يتحوّل",
            )
            return null
        }
        val parts = ArrayList<String>(hi - lo + 1)
        for (n in lo..hi) {
            val t = hadiths.text(key, n.toString())
            if (t.isNullOrBlank()) {
                errors.add("«${ref.raw}» — تعذّر جلب الحديث رقم $n من ${ref.displayName} — لم يتحوّل")
                return null
            }
            parts.add("«$t»")
        }
        parts.add("[${ref.displayName}: ${refLabel(lo, hi)}]")
        return parts.joinToString(" ")
    }

    /** ذيل المرجع الواحد — مدًى [أ-ب] أو آيةً مفردةً [أ] */
    private fun refLabel(lo: Int, hi: Int): String = if (lo == hi) lo.toString() else "$lo-$hi"

    /**
     * مؤشّرات التلوين أثناء الكتابة (أمر المالك: «عند كتابة القوس (
     * يتحول لون النص بعد القوس إلى اللون الأساسي حتى إغلاق ) أو مسحه»):
     * كل زوج `(…)` أو ذيل قوسٍ مفتوحٍ إلى نهاية النص = [Mark.BRACKET]،
     * وكل مرجعٍ `[…]` (ناتج التحويل) = [Mark.REF] رمادي خفيف.
     */
    fun marks(text: String): List<Triple<Int, Int, Mark>> {
        val out = ArrayList<Triple<Int, Int, Mark>>()
        for (m in Regex("\\[[^\\]\\n]*\\]").findAll(text)) {
            out.add(Triple(m.range.first, m.range.last + 1, Mark.REF))
        }
        var open = -1
        for ((i, ch) in text.withIndex()) {
            when (ch) {
                '(' -> if (open < 0) open = i
                ')' -> {
                    if (open >= 0) {
                        out.add(Triple(open, i + 1, Mark.BRACKET))
                        open = -1
                    }
                }
            }
        }
        if (open >= 0) out.add(Triple(open, text.length, Mark.BRACKET))
        return out
    }
}
