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
     * وتوحيد الألف والتاء المربوطة والألف المقصورة. يُطبَّق على النص
     * والكلمة المبحوثة معاً فالمساواة مضمونة من الجهتين.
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

    /** v2.3.0 — «٢ ٦٠» رقمان مفصولان بفراغ — أول الرقمين السورة وثانيهما الآية */
    private val NUMERIC_PAIR = Regex("^\\s*([٠-٩0-9]{1,3})\\s+([٠-٩0-9]{1,3})\\s*$")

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
     */
    fun extractSurahJump(query: String): SurahJump? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null
        // v2.3.0 — الصيغ الرقمية أولاً: «٢:٦٠» و«٢ ٦٠» و«2:60» و«2 60» —
        // الرقم الأول سورةٌ والثاني آية، والتحقق من المدى في الواجهة كي
        // تظهر رسالة العدد الحقيقي لا رفضٌ صامت
        val colon = NUMERIC_COLON.find(trimmed)
        if (colon != null) {
            val s = digitsToInt(colon.groupValues[1]) ?: return null
            val a = digitsToInt(colon.groupValues[2]) ?: return null
            if (s >= 1 && a >= 1) return SurahJump("", a, s)
            return null
        }
        val pair = NUMERIC_PAIR.find(trimmed)
        if (pair != null) {
            val s = digitsToInt(pair.groupValues[1]) ?: return null
            val a = digitsToInt(pair.groupValues[2]) ?: return null
            if (s >= 1 && a >= 1) return SurahJump("", a, s)
            return null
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
        if (ayah < 1) return null
        val namePart = trimmed.substring(0, m.range.first).trim()
            // «مريم آية ٥٠» / «مريم ايه ٥٠» — كلمة الآية تُسقَط (v1.102)
            .replace(Regex("\\s+(آية|ايه|آيه)$"), "")
            // «سورة مريم ٥٠» — السابقة تُسقَط
            .replace(Regex("^(سورة|سوره|سور)\\s+"), "")
        if (namePart.isEmpty()) return null
        return SurahJump(namePart, ayah)
    }

    /**
     * مطابقة أسماء السور بنصّ البحث — كلمةً واحدةٍ أو عدة كلماتٍ (آل
     * عمران / ال عمران / عمران)، والسابقة «سورة» تُسقط إن حضرت. النتيجة
     * معرّفات السور بترتيبها المعتمد.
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
        for ((sura, name) in names) {
            val hay = normalize(name)
            if (hay.contains(needle) || hay.replace(" ", "").contains(needleTight)) {
                out.add(sura)
            }
        }
        return out
    }
}
