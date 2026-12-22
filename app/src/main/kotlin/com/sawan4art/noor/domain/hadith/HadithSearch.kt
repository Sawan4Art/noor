package com.sawan4art.noor.domain.hadith

import java.text.Normalizer

/**
 * مُطبِّع وبانِد البحث الأوفلاين في مكتبة الأحاديث — قلب البحث النقي
 * (**النسخة السابعة — فهرس FTS5 على المحرك المدمج**):
 *
 * الفهرس (fts_hadiths — جدول FTS5 خارجي المحتوى داخل databases/hadiths.db)
 * مبني مسبقاً على نص مُطبَّع بهذه الخطوات الحرفية، فالاستعلام يُطبَّع بنفس
 * الخطوات فيصل المستخدم للحديث سواء كتب بالتشكيل أو بدونه، وبأي صور همزة
 * أو تاء مربوطة أو ألف مقصورة أو تطويل أو أرقام هندية:
 *
 * 1) الزخارف الصريحة ﷺ/ﷲ/﷽ تُفكَّك قبل NFKC (إصدارات Unicode تختلف بين
 *    أجهزة أندرويد وجلسات الاختبار في فكّ بعضها فالخريطة تجعلها حتمية).
 * 2) NFKC — يفكّك أشكال العرض ويُركّب الهمزات المفككة.
 * 3) حذف التشكيل والحركات القرآنية والتطويل وألف الخنجرية وعلامات الاتجاه.
 * 4) توحيد الحروف: أ إ آ ٱ ← ا ، ة ← ه ، ى ← ي ، ؤ ← و ، ئ ← ي.
 * 5) توحيد الأرقام العربية والفارسية إلى 0-9، وتوحيد المسافات.
 *
 * **عقد التوافق**: هذه الخطوات انعكاس حرفي لمنطق مولّد القاعدة
 * scripts/build_hadith_db.py، وعقد اختبار HadithNormalizationFixtures
 * (٣٠٨ زوجاً من نصوص الكوربس نفسه) يمنع انحراف أحدهما عن الآخر —
 * أي تعديل هنا بلا مقابل في المولّد يكسر البناء فوراً.
 */
object HadithSearch {

    /**
     * نطاق الحذف — مطابق للـ STRIP_RE في مولّد قاعدة البيانات حرفياً:
     * حركات الإعراب والتشكيل U+064B-065F، علامات وقف وتزيين المصحف
     * U+0610-061A/U+06D6-06ED/U+08D3-08FF، التطويل U+0640، ألف خنجرية
     * U+0670، زخارف ﴾﴿، وعلامات الاتجاه والحروف الصفرية العرض.
     */
    private val STRIP = Regex(
        "[\\u0610-\\u061A\\u0640\\u064B-\\u065F\\u0670\\u06D6-\\u06ED" +
            "\\u08D3-\\u08FF\\uFD3E\\uFD3F\\u200B-\\u200F\\u202A-\\u202E" +
            "\\u2066-\\u2069\\uFEFF\\uFFF9-\\uFFFC]",
    )

    /** فاصل الكلمات — كل ما ليس حرفاً أو رقماً يفصل بين كلمات الاستعلام */
    private val TOKEN_SPLIT = Regex("[^\\p{L}\\p{N}]+")

    /**
     * كلمات عطفٍ تُحذف عند فحص «رقم الحديث» — «حديث ٥» و«رقم ١٢»
     * و«الحديث ١٤» تصير كلها رقماً خالصاً — بمشاهِد التطبيع (أ→ا).
     */
    private val NUMBER_NOISE = setOf("حديث", "الحديث", "رقم", "الرقم", "احاديث")

    /**
     * عطف الصيغة الذكية — «مسلم حديث ١٠٠» و«البخاري ١»: كلمة عطفٍ بين
     * اسم الكتاب ورقمه لا تكسر اكتشاف الصيغة — بمشاهِد التطبيع.
     */
    private val SMART_NOISE = NUMBER_NOISE + setOf("عن", "في")

    /**
     * مقوّمات أسماء الكتب تُقبل فقط مع اسمٍ صريح — «صحيح مسلم» و«سنن
     * الترمذي» و«جامع الترمذي» و«أبو داود» — بمشاهِد التطبيع (الهمزة
     * توحّدت ألفاً).
     */
    private val BOOK_MODIFIERS = setOf("صحيح", "سنن", "جامع", "ابو", "ابي", "ابن")

    /**
     * أسماء الكتب المعتمدة **بأشكالها المطبَّعة** (تطبيع الهمزة/المقصورة
     * يسبق المقارنة فالمفاتيح كلها بياءٍ ما بعد التطبيع: «البخاري» و
     * «النسايي») — كلمةٌ واحدةٌ صريحةٌ تُفتح بها الصيغة الذكية.
     */
    private val BOOK_ALIASES: Map<String, String> = mapOf(
        "بخاري" to "bukhari",
        "البخاري" to "bukhari",
        "مسلم" to "muslim",
        "ترمذي" to "tirmidhi",
        "الترمذي" to "tirmidhi",
        "داود" to "abudawud",
        "داوود" to "abudawud",
        "ابوداود" to "abudawud",
        "نسايي" to "nasai",
        "النسايي" to "nasai",
    )

    /**
     * الزخارف تُفكّك صراحةً **قبل** NFKC — إصدارات Unicode تختلف بين
     * أجهزة أندرويد وجلسات الاختبار في فكّ بعضها (﷽ لم تُفكّك في JDK
     * الحديث بينما فكّتها بايثون المولّدة) فالخريطة الصريحة تجعل
     * النتيجة حتمية على كل جهاز وتحفظ عقد التوافق مع المولّد.
     */
    private val LIGATURES = listOf(
        "\uFDFA" to "صلى الله عليه وسلم",
        "\uFDF2" to "الله",
        "\uFDFD" to "بسم الله الرحمن الرحيم",
    )

    /** توحيد المسافات — نفس منطق المولّد في آخر خطوة */
    private val WS = Regex("\\s+")

    fun normalize(raw: String): String {
        var preMapped = raw
        for ((ligature, expansion) in LIGATURES) {
            preMapped = preMapped.replace(ligature, expansion)
        }
        val nfkc = Normalizer.normalize(preMapped, Normalizer.Form.NFKC)
        val stripped = STRIP.replace(nfkc, "")
        val sb = StringBuilder(stripped.length)
        for (ch in stripped) {
            sb.append(
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ة' -> 'ه'
                    'ى' -> 'ي'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    in '٠'..'٩' -> ('0' + (ch - '٠'))
                    in '۰'..'۹' -> ('0' + (ch - '۰'))
                    else -> ch
                },
            )
        }
        return WS.replace(sb.toString(), " ").trim()
    }

    /** كلمات الاستعلام المطبَّعة — أساس كل الصيغ */
    private fun tokens(normalized: String): List<String> = TOKEN_SPLIT
        .split(normalized)
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    /** شرائح العبارة الحرفية «...» داخل الاستعلام (مطبَّعة) */
    private fun quotedPhrases(normalized: String): List<String> = Regex("\"([^\"]+)\"")
        .findAll(normalized)
        .map { it.groupValues[1] }
        .map { it.split(WS).filter { w -> w.isNotBlank() }.joinToString(" ") }
        .filter { it.isNotBlank() }
        .toList()

    /**
     * تعبير MATCH لـ FTS5 من استعلام المستخدم (توجيه المالك 2026-12-21:
     * «عبارة تامة، AND، OR، بادئة تلقائية لكل كلمة»):
     *
     * - **العبارة الحرفية** `"كلمة كلمة أخيرة"*` — ما بين علامتي اقتباسٍ
     *   يُطابق متتالياً وآخر كلمةٍ فيه بادئة.
     * - **كلمات متفرقة** `"أ"* "ب"* ...` — بادئة تلقائية لكل كلمة،
     *   تضمُّها AND ضمنياً بينها، أو OR صريحاً إذا وردت «أو»/«or»
     *   كلمةً مستقلةً في الاستعلام.
     * - العبارة والكلمات المتفرقة تُضمّ معاً بـ AND (العبارة إلزامية
     *   والكلمات تضيّق) — وكلمة واحدة تبقى بادئةً خالصة.
     *
     * يُرجع null إذا لم يبقَ ما يُبحث به (استعلام فارغ أو علامات فقط)
     * فيعيد المستدعي التصفح العادي بدل البحث. الاقتباس يمنع تفسير أي
     * رمزٍ كصيغة FTS خاصة، والفاصل أعلاه يضمن ألا تحمل الكلمة نفسها
     * اقتباساً أو نجمةً أصلاً.
     */
    fun matchExpression(rawQuery: String): String? {
        val normalized = normalize(rawQuery)
        val phrases = quotedPhrases(normalized)
        val orMode = tokens(normalized).let { ts ->
            ts.any { it == "او" || it == "أو" || it.equals("or", true) || it.equals("OR", true) }
        }
        val bare = normalized
            .replace(Regex("\"[^\"]*\""), " ")
            .let { tokens(it) }
            .filter { it != "او" && it != "أو" && !it.equals("or", true) && !it.equals("OR", true) }
        if (phrases.isEmpty() && bare.isEmpty()) return null

        val phraseTerms = phrases.map { p ->
            "\"" + p.split(" ").joinToString(" ") + "\"*"
        }
        val bareTerms = bare.map { "\"$it\"*" }
        val parts = phraseTerms + bareTerms
        return when {
            parts.size == 1 -> parts[0]
            orMode -> parts.joinToString(" OR ")
            else -> parts.joinToString(" ")
        }
    }

    /** الصيغة الذكية المكتشفة — كتب الفلتر ورقم الحديث الاختياري */
    data class SmartQuery(val bookKeys: Set<String>, val number: String?)

    /**
     * الصيغة الذكية (توجيه المالك 2026-12-21): «البخاري 1» أو «صحيح
     * مسلم 100» أو «مسلم حديث 100» → بحث بالكتاب+الرقم يفتح الحديث
     * مباشرة. القاعدة: كل كلمات الاستعلام إما اسم كتابٍ صريح (بعد
     * تطبيع الهمزة/المقصورة) أو مقوّمٌ لاسمه («صحيح»، «سنن»، «جامع»،
     * «أبو») أو عطفٌ معروف («حديث»، «رقم»، «عن») أو رقماً خالصاً —
     * وأي كلمةٍ أخرى تُسقط الاكتشاف فيرجع الاستعلام بحثاً نصياً عادياً
     * (ف«حدثنا مسلم» لا يُفتح بها كتاب مسلم). الاسم بلا رقمٍ يفتح
     * الكتاب نفسه، ورقمٌ بلا اسمٍ يعيده null فتتولى pureNumber.
     *
     * الأرقام مُوحَّدةٌ بالتطبيع (٠١٢ و۱۲۳ تصير 012) فالتقاطها بعد
     * التطبيع يلقط الأرقام الهندية تلقائياً — توجيه المالك.
     */
    fun smartQuery(rawQuery: String): SmartQuery? {
        val normalized = normalize(rawQuery)
        // العبارات المقتبسة تُلغي الاكتشاف الذكي — المستخدم طلب نصّاً حرفياً
        if (Regex("\"[^\"]+\"").containsMatchIn(normalized)) return null
        val ts = tokens(normalized)
        if (ts.isEmpty()) return null
        val books = mutableSetOf<String>()
        val numbers = mutableSetOf<String>()
        for (tok in ts) {
            when {
                tok in BOOK_ALIASES -> books.add(BOOK_ALIASES.getValue(tok))
                tok in BOOK_MODIFIERS || tok in SMART_NOISE -> Unit
                tok.length in 1..5 && tok.all { it in '0'..'9' } -> numbers.add(tok)
                else -> return null // كلمة غريبة — ليست صيغة ذكية
            }
        }
        if (books.isEmpty()) return null
        if (numbers.size > 1) return null
        return SmartQuery(books, numbers.firstOrNull())
    }

    /**
     * فحص «رقم الحديث» الخالص — إن كان الاستعلام رقماً فقط (بعد
     * التطبيع فيوحد ٠١٢ و۱۲۳ إلى 0-9) أو رقماً مسبوقاً بعطفٍ مثل
     * «حديث ٥» فيُبحث في hadith_number بدل نص الحديث.
     */
    fun pureNumber(rawQuery: String): String? {
        val ts = tokens(normalize(rawQuery))
        val rest = ts.filter { it !in NUMBER_NOISE }
        if (rest.size != 1) return null
        val candidate = rest[0]
        if (candidate.isEmpty() || candidate.length > 5) return null
        if (candidate.any { it !in '0'..'9' }) return null
        return candidate
    }

    /**
     * كلمات الإبراز — العبارات المقتبسة تفكَّ إلى كلماتها والكلمات
     * المتفرقة تُؤخذ كما هي، بلا عطفٍ ولا أرقامٍ خالصة (الرقم يظهر
     * في شارة البطاقة أصلاً) — تُبرز بطاقات النتائج بما طابق فعلاً.
     */
    fun highlightTokens(rawQuery: String): List<String> {
        val normalized = normalize(rawQuery)
        val fromPhrases = quotedPhrases(normalized).flatMap { tokens(it) }
        val bare = normalized
            .replace(Regex("\"[^\"]*\""), " ")
            .let { tokens(it) }
        return (fromPhrases + bare)
            .filter { it !in NUMBER_NOISE && it != "او" && it != "أو" }
            .distinct()
            .take(12)
    }
}
