package com.sawan4art.noor.domain.mushaf

/**
 * البحث بكلمة واحدة في آيات المصحف — توجيه المالك ٢٠٢٦-١١-٠٦:
 * «نظام بحث بالكلمه في ايات المصحف و يكون نظام بحث بدون تشكيل يكفي فقط
 * كتابه كلمه واحده من قبل المستخدم ليتم عرض كل الايات التي تحمل نفس
 * الكلمه له مع طبعا توضيح لكل ايه هي من سوره اي و ايه رقم اي».
 *
 * التطبيع يحذف التشكيل كله ويوحّد صور الحروف المتشابهة في الكتابة
 * (الألف بأشكالها الأربعة، والتاء المربوطة هاءً، والألف المقصورة ياءً)
 * على طرفَي البحث والنص كليهما — فكلمة يكتبها المستخدم بلا تشكيل
 * تلحق نصَّ المصحف المشكول أينما وردت.
 */
object MushafSearch {

    /**
     * تطبيع نص قرآني للمقارنة — حذف الحركات وعلامات التلاوة والوقف
     * وتوحيد الألف والتاء المربوطة والألف المقصورة **والهمزات كلها**
     * (البند ٣: «تجاهل الال تعريف والتشكيل والهمزات واختلافات الرسم»).
     * يُطبَّق على النص والكلمة المبحوثة معاً فالمساواة مضمونة من الجهتين.
     */
    fun normalize(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) {
            when (c) {
                // التشكيل وعلامات الوقف والتلاوة والمدّ الصغير — تحذف كلها
                in '\u064B'..'\u065F', '\u0670', in '\u06D6'..'\u06ED', '\u0640' -> Unit
                // الألف بأشكالها — ألفاً واحدة ساكنة
                'أ', 'إ', 'آ', 'ٱ', 'ٳ', 'ٵ' -> sb.append('ا')
                // التاء المربوطة هاءً والألف المقصورة ياءً
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                // **البند ٣** — الهمزة على الواو واواً وعلى الياء ياءً
                // والمفردة تسقط — موحّدةٌ على طرفَي المقارنة فلا تفسد
                // فرقُ رسمٍ مطابقةً الكلمة
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                'ء' -> Unit
                else -> if (!c.isWhitespace() || c == ' ') sb.append(c)
            }
        }
        return sb.toString()
    }

    /** نتيجة بحث واحدة — سورة الآية ورقمها ونصها كما في المصحف */
    data class Hit(
        val sura: Int,
        val ayah: Int,
        val text: String,
    )

    /**
     * **v2.1.4 — نصٌّ للعرض من نص المصحف العثماني** (بلاغ المالك: «النص
     * الذي يظهر في نتائج البحث غير مضبوط، الحروف غير متصلة والتشكيل مش
     * في مكانه الصحيح») — الجذر: قاعدة الآيات نصٌّ عثمانيٌّ كامل
     * (U+06D6..U+06ED علاماتُ تلاوةٍ صغيرةٌ وواوٌ وياءٌ صغيرتان تحلان
     * محلَّ الضمة والكسرة ورمزُ رقمِ الآية U+06DD) وهي صُوَرٌ خاصةٌ لا
     * يخدمها خط النسخ العام فيتطاير التشكيل وتنقطع الحروف. الترقية هنا:
     * الواو الصغيرة U+06E5 تُستبدَل ضمةً U+064F والياء الصغيرة U+06E6
     * كسرةً U+0650 وبقيةُ العلامات العثمانية الخاصة ورقمُ الآية تُحذف —
     * فيعرض النص بالنشأة الإملائية المنقّاة بخط النسخ العادي حروفُه
     * متصلةٌ وتشكيلُه في مواضعها تماماً كصفحة المصحف المقروءة.
     */
    fun displayAyah(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) {
            when (c) {
                // الواو والياء الصغيرتان — ضمةٌ وكسرةٌ عاديتان في مكانها
                '\u06E5' -> sb.append('\u064F')
                '\u06E6' -> sb.append('\u0650')
                // علامات التلاوة والوقف الصغيرة العثمانية ورمز رقم الآية —
                // زخارفُ طبعةٍ لا يحملها خط العرض العام فتُسقَط
                '\u06DD', in '\u06D6'..'\u06DC', in '\u06DE'..'\u06E4',
                in '\u06E7'..'\u06ED', -> Unit
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /**
     * البحث بكلمة واحدة — أية آية تحمل الكلمة بعد التطبيع تُرجَع بالترتيب
     * المصحفي (سورةً سورة وآيةً آية)، وحذف الكلمة الفارغة يعيد لا شيء.
     */
    fun search(query: String, allAyahs: List<Hit>, limit: Int = 200): List<Hit> {
        val needle = normalize(query).trim()
        if (needle.isEmpty()) return emptyList()
        val hits = ArrayList<Hit>()
        for (ayah in allAyahs) {
            if (normalize(ayah.text).contains(needle)) {
                hits.add(ayah)
                if (hits.size >= limit) break
            }
        }
        return hits
    }

    // ===== بحث أسماء السور وقفزة الآية (alpha63) =====
    // بلاغ المالك: «اجعل البحث الموجود داخل صفحه اختيار السوره يدعم البحث
    // باسم السوره و عده كلمات او كلمه واحده و يدعم البحث برقم الايه
    // و لتفعيل البحث بالايه يجب علي المستخدم كتابه اسم السوره اولا ثم
    // يتبعها رقم الايه المراد البحث عنها مثلا مريم ٥٠ فتأتي له الايه
    // رقم ٥٠ من سوره مريم و هكذا».

    /** نتيجة قفزة آية — سورةً ورقماً بعد استخراج «الاسم + الرقم» */
    data class SurahJump(
        val suraNameQuery: String,
        val ayah: Int,
        /** v2.3.0 — رقم السورة المباشر للصيغ الرقمية «٢:٦٠» و«٢ ٦٠» */
        val suraNumber: Int? = null,
    )

    /** رقم عربي هندية أو لاتينية — للقراءة بعد التطبيع */
    private val TRAILING_NUMBER = Regex("([٠-٩0-9]+)\\s*$")

    /** v2.3.0 — «٢:٦٠» رقمان بينهما نقطتان — أول الرقمين السورة وثانيهما الآية */
    private val NUMERIC_COLON = Regex("^\\s*([٠-٩0-9]{1,3})\\s*:\\s*([٠-٩0-9]{1,3})\\s*$")

    /** **البند ٣** — «24-50» رقمان بينهما شرطة — السورة ثم الآية كما بالنقطتين */
    private val NUMERIC_DASH = Regex("^\\s*([٠-٩0-9]{1,3})\\s*-\\s*([٠-٩0-9]{1,3})\\s*$")

    /** v2.3.0 — «٢ ٦٠» رقمان مفصولان بفراغ — أول الرقمين السورة وثانيهما الآية */
    private val NUMERIC_PAIR = Regex("^\\s*([٠-٩0-9]{1,3})\\s+([٠-٩0-9]{1,3})\\s*$")

    /** **البند ٣** — «النور : 50» و«النور-50» — اسمٌ ثم رقم الآية بعد نقطتين أو شرطة */
    private val NAME_COLON = Regex("^(.+?)\\s*[:\\-]\\s*([٠-٩0-9]{1,3})\\s*$")

    /** **البند ٣** — «النور(50)» و«النور (50)» — الاسم ثم رقم الآية بين قوسين */
    private val NAME_PAREN = Regex("^(.+?)\\s*\\(\\s*([٠-٩0-9]{1,3})\\s*\\)\\s*$")

    /** **البند ٣** — «النور 24 50» رقمان بعد اسم السورة: الأول رقم السورة والثاني الآية */
    private val NAME_TWO_NUMBERS = Regex("^(.+?)\\s+([٠-٩0-9]{1,3})\\s+([٠-٩0-9]{1,3})\\s*$")

    /** تطهير اسم السورة من سابقة «سورة» ولوحة «آية» وحشو الأقواس والفواصل */
    private fun cleanSurahName(raw: String): String = raw.trim()
        .replace(Regex("\\s*(آية|ايه|آيه)$"), "")
        .replace(Regex("^(سورة|سوره|سور)\\s+"), "")
        .replace(Regex("\\s*[:\\-]\\s*$"), "")
        .replace(Regex("\\(\\s*$"), "")
        .trim()

    /** v2.3.0 — قراءة رقمٍ هندي أو لاتيني إلى قيمة صحيحة */
    private fun digitsToInt(s: String): Int? =
        s.map { c -> when (c) {
            in '٠'..'٩' -> c - '٠'
            in '0'..'9' -> c - '0'
            else -> return null
        } }.reduceOrNull { acc, d -> acc * 10 + d }

    /**
     * استخراج «اسم السورة + رقم الآية» من نصّ البحث — «مريم ٥٠» و«مريم
     * 50» و«آل عمران ٢٠٠» كلها تعود باسم السورة ورقمها، وبدون رقمٍ في
     * الذيل يعود null فالبحث باسمٍ أو كلمةٍ آيةٍ كما هو.
     * v1.102 — صيغ أرحب: «سورة مريم ٥٠» تُسقِط السابقة، و«مريم آية ٥٠»
     * و«مريم ايه ٥٠» تُسقِط كلمة الآية بين الاسم والرقم.
     * **البند ٣ (2027-01-01)** — صيغٌ جديدة: «24-50» بالشرطة، و«النور
     * : 50» و«النور-50» بنقطتين أو شرطةٍ بعد الاسم، و«النور(50)»
     * بالقوسين، و«النور 24 50» رقمانٍ بعد الاسم (الأول رقم السورة
     * والثاني الآية). الآية الصفرية تعود قفزةً هنا كي تُظهر الواجهة
     * رسالة السقف المقررة بدل رفضٍ صامت — والمسار القديم يُصفّيها.
     */
    fun extractSurahJump(query: String): SurahJump? =
        extractSurahJumpLenient(query)?.takeIf { it.ayah >= 1 }

    /** المحلّل الكامل — يقبل الآية الصفرية كي تُتصرف رسالةٌ واضحةٌ في الواجهة */
    private fun extractSurahJumpLenient(query: String): SurahJump? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null
        // v2.3.0 — الصيغ الرقمية أولاً: «٢:٦٠» و«٢-٦٠» و«٢ ٦٠» —
        // الرقم الأول سورةٌ والثاني آية، والتحقق من المدى في الواجهة كي
        // تظهر رسالة العدد الحقيقي لا رفضٌ صامت
        NUMERIC_COLON.find(trimmed)?.let {
            val s = digitsToInt(it.groupValues[1]) ?: return null
            val a = digitsToInt(it.groupValues[2]) ?: return null
            if (s >= 1 && a >= 0) return SurahJump("", a, s)
            return null
        }
        NUMERIC_DASH.find(trimmed)?.let {
            val s = digitsToInt(it.groupValues[1]) ?: return null
            val a = digitsToInt(it.groupValues[2]) ?: return null
            if (s >= 1 && a >= 0) return SurahJump("", a, s)
            return null
        }
        NUMERIC_PAIR.find(trimmed)?.let {
            val s = digitsToInt(it.groupValues[1]) ?: return null
            val a = digitsToInt(it.groupValues[2]) ?: return null
            if (s >= 1 && a >= 0) return SurahJump("", a, s)
            return null
        }
        // **البند ٣** — «النور(50)» بالقوسين
        NAME_PAREN.find(trimmed)?.let {
            val name = cleanSurahName(it.groupValues[1])
            val a = digitsToInt(it.groupValues[2]) ?: return null
            if (name.isNotEmpty() && a >= 0) return SurahJump(name, a)
        }
        // **البند ٣** — «النور : 50» و«النور-50» بنقطتين أو شرطةٍ بعد الاسم
        NAME_COLON.find(trimmed)?.let {
            val name = cleanSurahName(it.groupValues[1])
            val a = digitsToInt(it.groupValues[2]) ?: return null
            if (name.isNotEmpty() && a >= 0) return SurahJump(name, a)
        }
        // **البند ٣** — «النور 24 50» رقمان بعد الاسم: الأول رقم السورة والثاني الآية
        NAME_TWO_NUMBERS.find(trimmed)?.let {
            val name = cleanSurahName(it.groupValues[1])
            val s = digitsToInt(it.groupValues[2])
            val a = digitsToInt(it.groupValues[3])
            if (name.isNotEmpty() && s != null && s >= 1 && a != null && a >= 0) {
                return SurahJump(name, a, s)
            }
        }
        val m = TRAILING_NUMBER.find(trimmed) ?: return null
        val digits = m.groupValues[1]
        // v1.103 — أربعة أرقامٍ سقفُ التحليل (لا سورةً تتجاوز ٢٨٦): الأرقام
        // الخارجة عن سقف السورة المبحوثة **تصل لفحص السورة** فتظهر رسالة
        // العدد الحقيقي («سورة يس تحتوي على ٨٣ آية فقط») بدل رفضٍ صامتٍ
        // يحوّل البحث لبحثٍ نصيٍّ مربك
        if (digits.length > 4) return null
        val ayah = digits.map { c ->
            if (c in '٠'..'٩') c - '٠' else c - '0'
        }.reduceOrNull { acc, d -> acc * 10 + d } ?: return null
        val namePart = cleanSurahName(trimmed.substring(0, m.range.first))
        if (namePart.isEmpty()) return null
        return SurahJump(namePart, ayah)
    }

    /**
     * مطابقة أسماء السور بنصّ البحث — كلمةً واحدةٍ أو عدة كلماتٍ (آل
     * عمران / ال عمران / عمران)، والسابقة «سورة» تُسقط إن حضرت،
     * **ومرادفاتُ الأسماء الشائعة** تتصدر النتائج إن طابقت تماماً
     * (البند ٣: «الفاتحة/الحمد، التوبة/البراءة، الملك/تبارك،
     * الشرح/الانشراح»). النتيجة معرّفات السور بترتيبها المعتمد.
     */
    fun matchingSurahs(
        query: String,
        names: List<Pair<Int, String>>,
    ): List<Int> {
        val stripped = query.trim()
            .replace(Regex("^(سورة|سوره|سور)\\s+"), "")
        val needle = normalize(stripped).trim()
        if (needle.isEmpty()) return emptyList()
        val needleTight = needle.replace(" ", "")
        val out = ArrayList<Int>()
        // المرادف المطابق تماماً يتصدر — «الحمد» تفتح الفاتحة أولاً
        SURAH_ALIASES[needleTight]?.let { aliasSura ->
            if (names.any { it.first == aliasSura }) out.add(aliasSura)
        }
        for ((sura, name) in names) {
            if (sura in out) continue
            val hay = normalize(name)
            if (hay.contains(needle) || hay.replace(" ", "").contains(needleTight)) {
                out.add(sura)
            }
        }
        return out
    }

    // ===== المحلّل الذكي للاستعلام — البند ٣ (توجيه المالك 2027-01-01) =====
    // «تعرّف تلقائياً على نوع الاستعلام (جزء / حزب / آية / سورة / كلمة)
    // من صياغة الإدخال» — المنطق النقي كله هنا مُختبَراً بالوحدة،
    // والواجهة تكتفي بعرض النوع والتحقق من المدى برسائل واضحة.

    /** نوع الاستعلام المفحوص — عرضٌ وتحقُّقٌ مختلفٌ لكل نوعٍ في الواجهة */
    sealed interface ParsedQuery {
        /** آية — اسم سورة أو رقمها ثم رقم الآية (حتى الصفري ليُتصرف رسالة) */
        data class AyahJump(
            val suraNameQuery: String,
            val ayah: Int,
            /** رقم السورة المباشر للصيغ الرقمية «24:50» و«24-50» و«24 50» */
            val suraNumber: Int? = null,
        ) : ParsedQuery

        /** جزء من القرآن الثلاثين — «الجزء 5» و«ج 5» و«5 جزء» و«الجزء الخامس» */
        data class Juz(val number: Int) : ParsedQuery

        /** حزب من الأحزاب الستين — «الحزب 6» و«ح 6» و«6 حزب» و«الحزب السادس» */
        data class Hizb(val number: Int) : ParsedQuery

        /** اسم سورة فقط — بمطابقة جزئيةٍ وبمرادفاتها الشائعة */
        data class SurahName(val query: String) : ParsedQuery

        /** كلمة من نص الآية — البحث النصي كما هو */
        data class Word(val query: String) : ParsedQuery
    }

    /**
     * مرادفات أسماء السور الشائعة — المفتاح **بالصورة المطبَّعة** (كما
     * يعيدها [normalize]: لا همزاتٍ ولا تاءٍ مربوطة) كي يُتّفق الطرفان،
     * والقيمة رقم السورة المعتمد. المطابقة التامة فقط كي لا تعدي
     * المفاتيح أسماءَ سورٍ أخرى.
     */
    val SURAH_ALIASES: Map<String, Int> = mapOf(
        "الحمد" to 1,
        "ام الكتاب" to 1,
        // «البراءة» تطبع إلى «البراه» (همزةٌ تُحذف وتاءٌ مربوطة→هاء)
        "البراه" to 9,
        "براه" to 9,
        "تبارك" to 67,
        "الانشراح" to 94,
        "انشراح" to 94,
    )

    /** أعداد الوحدات الترتيبية المطبَّعة — «الخامس» و«خامس» و«الحادي» */
    private val ORDINAL_UNITS = mapOf(
        "اول" to 1, "واحد" to 1, "حادي" to 1,
        "ثان" to 2, "ثاني" to 2, "ثانيا" to 2,
        "ثالث" to 3, "ثالثا" to 3, "رابع" to 4, "رابعا" to 4,
        "خامس" to 5, "خامسا" to 5, "سادس" to 6, "سادسا" to 6,
        "سابع" to 7, "سابعا" to 7, "ثامن" to 8, "ثامنا" to 8,
        "تاسع" to 9, "تاسعا" to 9, "عاشر" to 10, "عاشرا" to 10,
    )

    /** أعداد العشرات الترتيبية المطبَّعة — «العشرون» و«الثلاثون» وما بعها */
    private val ORDINAL_TENS = mapOf(
        "عشر" to 10, "عشرون" to 20, "ثلاثون" to 30,
        "اربعون" to 40, "خمسون" to 50, "ستون" to 60,
    )

    /**
     * قراءة عددٍ ترتيبيٍّ مكتوبٍ بالحروف — «الخامس» و«الحادي عشر»
     * و«الخامس والعشرون» و«الثلاثون». يعود null لغير العدد الترتيبي.
     */
    fun ordinalNumber(word: String): Int? {
        val w = word.trim().removePrefix("ال").trim()
        if (w.isEmpty()) return null
        fun ord(t: String): Int? = ORDINAL_UNITS[t] ?: ORDINAL_TENS[t]
            // «العشرون» بالسابقة داخل المركّب
            ?: t.removePrefix("ال").takeIf { it != t }?.let { s -> ORDINAL_UNITS[s] ?: ORDINAL_TENS[s] }
            // «والعشرون» بالواو الملتحقة
            ?: t.removePrefix("و").takeIf { it != t }?.let { s -> ORDINAL_UNITS[s] ?: ORDINAL_TENS[s] }
        // المركّب «الحادي عشر» و«الخامس والعشرون» — القطع على المسافات
        // وواو العطف المنفصلة فحسب (لا على الواو داخل الكلمة)
        val tokens = w.split(Regex("\\s+و\\s*|\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty() || tokens.size > 2) return null
        val first = ord(tokens[0]) ?: return null
        if (tokens.size == 1) return first
        val second = ord(tokens[1]) ?: return null
        // «الحادي عشر» عشرٌ + وحدة، و«الخامس والعشرون» عشرون + وحدة
        val ten = maxOf(first, second)
        val unit = minOf(first, second)
        return if (ten >= 10 && unit in 1..9) ten + unit else null
    }

    /** أنماط «الجزء/الحزب + الرقم أو الترتيب» — بالاتجاهين كما في المواصفة؛
     *  الكلمة المفتاحية **بالصورة المطبَّعة** («جز» بعد حذف همزة الجزء) */
    private val JUZ_NUM_PREFIX = Regex("^(?:ال)?جز(?:\\s+رقم)?\\s+([٠-٩0-9]{1,3})$")
    private val JUZ_NUM_SUFFIX = Regex("^([٠-٩0-9]{1,3})\\s+(?:ال)?جز$")
    private val JUZ_LETTER = Regex("^ج\\s*(?:رقم)?\\s*([٠-٩0-9]{1,3})$")
    private val JUZ_ORD_PREFIX = Regex("^(?:ال)?جز(?:\\s+رقم)?\\s+(.+)$")
    private val JUZ_ORD_SUFFIX = Regex("^(.+)\\s+(?:ال)?جز$")
    private val HIZB_NUM_PREFIX = Regex("^(?:ال)?حزب(?:\\s+رقم)?\\s+([٠-٩0-9]{1,3})$")
    private val HIZB_NUM_SUFFIX = Regex("^([٠-٩0-9]{1,3})\\s+(?:ال)?حزب$")
    private val HIZB_LETTER = Regex("^ح\\s*(?:رقم)?\\s*([٠-٩0-9]{1,3})$")
    private val HIZB_ORD_PREFIX = Regex("^(?:ال)?حزب(?:\\s+رقم)?\\s+(.+)$")
    private val HIZB_ORD_SUFFIX = Regex("^(.+)\\s+(?:ال)?حزب$")

    /** فحص «جزء/حزب» أولاً — بالأرقام العربية والإنجليزية والحروف الترتيبية */
    private fun parseJuzOrHizb(q: String): ParsedQuery? {
        fun number(s: String): Int? = digitsToInt(s)
        // جزء برقم مباشر
        JUZ_NUM_PREFIX.find(q)?.let { number(it.groupValues[1])?.let { n -> return ParsedQuery.Juz(n) } }
        JUZ_NUM_SUFFIX.find(q)?.let { number(it.groupValues[1])?.let { n -> return ParsedQuery.Juz(n) } }
        // «ج 5» و«ج5» — حرف الجزء الوحيد المقرر في المواصفة
        JUZ_LETTER.find(q)?.let { number(it.groupValues[1])?.let { n -> return ParsedQuery.Juz(n) } }
        // جزء بالترتيب المكتوب
        JUZ_ORD_PREFIX.find(q)?.let { ordinalNumber(it.groupValues[1])?.let { n -> return ParsedQuery.Juz(n) } }
        JUZ_ORD_SUFFIX.find(q)?.let { ordinalNumber(it.groupValues[1])?.let { n -> return ParsedQuery.Juz(n) } }
        // حزب برقم مباشر وحرف «ح» وبالترتيب
        HIZB_NUM_PREFIX.find(q)?.let { number(it.groupValues[1])?.let { n -> return ParsedQuery.Hizb(n) } }
        HIZB_NUM_SUFFIX.find(q)?.let { number(it.groupValues[1])?.let { n -> return ParsedQuery.Hizb(n) } }
        HIZB_LETTER.find(q)?.let { number(it.groupValues[1])?.let { n -> return ParsedQuery.Hizb(n) } }
        HIZB_ORD_PREFIX.find(q)?.let { ordinalNumber(it.groupValues[1])?.let { n -> return ParsedQuery.Hizb(n) } }
        HIZB_ORD_SUFFIX.find(q)?.let { ordinalNumber(it.groupValues[1])?.let { n -> return ParsedQuery.Hizb(n) } }
        return null
    }

    /**
     * تحديد نوع الاستعلام تلقائياً — الترتيب مقررٌ بالمواصفة: الجزء
     * والحزب أولًا كي لا يُختل «ج 5» باسمٍ، فالقفزة الآية، فالعدد
     * الترتيبي العارٍ (جزءاً افتراضاً — فما دون ٦٠ وما فاق الثلاثين
     * حزباً)، فاسم السورة، فكلمة الآية.
     */
    fun parseQuery(raw: String): ParsedQuery {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParsedQuery.Word("")
        // التطبيع هنا لفحص الأنماط فقط — الاسم والكلمة يعودان بخام
        // الإدخال كي تُطبَّق عليهما مطابقاتُ الواجهة كما هي
        val q = normalize(
            trimmed.map { c -> if (c in '٠'..'٩') '0' + (c - '٠') else c }
                .joinToString(""),
        )
        parseJuzOrHizb(q)?.let { return it }
        extractSurahJumpLenient(trimmed)?.let { j ->
            return ParsedQuery.AyahJump(j.suraNameQuery, j.ayah, j.suraNumber)
        }
        // عددٌ ترتيبيٌّ عارٍ — «الخامس والعشرون» جزءٌ افتراضاً، وترتيبٌ
        // في مدى الأحزاب فما فاق الثلاثين حزباً (البنود أعلاه تُغطي
        // «الحزب السادس» بالكلمة المفتاحية صراحةً)
        ordinalNumber(q)?.let { n ->
            return if (n <= MushafJuz.COUNT) ParsedQuery.Juz(n) else ParsedQuery.Hizb(n)
        }
        return ParsedQuery.SurahName(trimmed)
    }
}
