package com.sawan4art.noor.domain.khutbah

import com.sawan4art.noor.domain.mushaf.MushafSearch

/**
 * **توصيل آيات الخطبة بالنص العثماني الموثوق** — أمر المالك 2026-12-25
 * (شاشة «خطبة الجمعة — العرض الكامل»): «أي آية قرآنية داخل نص الخطبة
 * يجب أن تُعرض بالخط العثماني المشكّل الكامل … وبدون كتابة الآيات
 * يدوياً (من مصدر عثماني موثوق). وضع الآيات بين علامتي ﴿ ﴾ بدلاً من
 * الأقواس العادية».
 *
 * المصدر الموثوق هو قاعدة الطبعة المرفقة نفسها (`MushafDb.allAyahs` —
 * طبعة مجمع الملك فهد بنصّها العثماني الخام)، فنصُّ الشريحة المبحوثة
 * يُطابَق على نصوص الآيات ثم يُستبدل ما ظهر بنصّ القاعدة الخام الذي
 * يعرضه خط KFGQPC Uthmanic HAFS دون أي تحويل.
 *
 * **جسر الرسمين** — النص المكتوب في الخطبة إملائيٌّ قياسي («هذا»،
 * «القرآن»، «زكّاها») والقاعدة عثمانيّةٌ الرسم («هَٰذَا»، «ٱلْقُرْءَانَ»،
 * «زَكَّىٰهَا») فلا مساواةً حرفاً بحرف. المطابقة تجري على **هيكلٍ
 * صوتيّ** يُبنى للطرفين على السواء: حذفُ كل صور الألف (ا أ إ آ ٱ) والهمزة
 * المفردة (ء) وألف العُلْوة (U+0670) والفراغات، مع إجزال الحرف المسبوق
 * بألف العُلْوة (تُقَٰتِهِ→قته، زَكَّىٰهَا→زكه، صَلَوٰةِ→صله) — فهي
 * ألفٌ واحدةٌ في الكتابة القياسية لا حرفان. الهيكل للمطابقة فقط؛ النص
 * المعروض يعود من القاعدة بحروفه الأصلية كاملة عبر خريطة المؤشرات.
 *
 * المطابقة درجتان: **آية كاملة** (هيكل الشريحة مساوٍ لهيكل آية — أو زوج
 * آيتين متتاليتين في السورة للاقتباس عبر حدود الآيات) ثم **مقطع من
 * مرشّح** (هيكلها داخل هيكل أقصر مرشّح) بشرط طولٍ يمنع صدفة الكلمات.
 * فشلُ المطابقة آمنٌ دائماً: الشريحة تبقى كما كُتبت.
 */
object KhutbahAyahStyler {

    /** نوع القوس الذي وُجدت الشريحة بينه في النص الأصلي */
    enum class Bracket { ORNATE, PAREN }

    /** شريحة عرض واحدة — نص خطبةٍ عاديٌّ أو آيةٌ مرشَّحة */
    data class Segment(
        /** محتوى الشريحة بدون الأقواس (مقصوص الأطراف) للشرائح المرشَّحة */
        val text: String,
        /** هل هي مرشَّحة آيةً (بين ﴿ ﴾ أو بين ( ) لم يُحسم بعد) */
        val isVerse: Boolean,
        /** نوع القوس الأصلي — null للنص العادي */
        val bracket: Bracket?,
        /** النص الأصلي الكامل بالأقواس كما ورد — يُعرض للشرائح العادية */
        val raw: String,
    )

    /** أقصر مقطعٍ مقتبسٍ يُقبل مطابقته على آية (بحروف الهيكل الصوتي) */
    const val MIN_FRAGMENT_CHARS = 10

    // ===== الهيكل الصوتي — جسر الرسمين للمطابقة فقط =====

    private fun isCombining(c: Char): Boolean =
        c in '\u064B'..'\u065F' || c == '\u0670' || c in '\u06D6'..'\u06ED' || c == '\u0640'

    /**
     * زخارفُ موضعِ الآية ( Divider ۞ ۝ وعلامات السجدات) — تُلحق بما بعد
     * آخر حرفٍ هيكليٍّ في القص لكنها لا تُجرُّ القصَّ خلف أول حرفٍ، فلا
     * تدخل زخرفةُ فاتحة الآية بدايةَ الاقتباس.
     */
    private fun isOrnament(c: Char): Boolean = c in '\u06D6'..'\u06ED' || c == '\u06DD'

    private fun isAlefLike(c: Char): Boolean =
        c == 'ا' || c == 'أ' || c == 'إ' || c == 'آ' || c == '\u0671' || c == 'ء' || c == '\u0670'

    /**
     * هيكل صوتي مع خريطةٍ تعيد لكل حرفٍ هيكليٍّ موضعَه الأصلي — كي يُقتطع
     * المقطع المطابق من نصّ القاعدة العثماني بحروفه وتشكيله الكامل.
     * الحروف الهيكلية: كل ما عدا الألفات والهمزة المفردة وألف العُلْوة
     * والتشكيل والفراغات، والحرف المسبوق بألف العُلْوة يُجزَل هو الآخر.
     */
    fun skeletonWithMap(text: String): Pair<String, IntArray> {
        val sb = StringBuilder(text.length)
        val map = IntArray(text.length)
        var n = 0
        for ((i, c) in text.withIndex()) {
            when {
                // الحرف المسبوق بألف العُلْوة يُجزَل معها (ىٰ و تٰ هٰ وٰ)
                c == '\u0670' -> Unit
                // التشكيل وعلامات الوقف والتلاوة والمدّ — تحذف كلها
                isCombining(c) -> Unit
                // الألف بأشكالها والهمزة المفردة — لا أثر لها في الهيكل
                c == 'ا' || c == 'أ' || c == 'إ' || c == 'آ' || c == '\u0671' || c == 'ء' -> Unit
                c == 'ة' -> { sb.append('ه'); map[n++] = i }
                c == 'ى' -> {
                    // المقصورة المتبوعة بألف عُلْوة تُجزَل معها — وإلا ياءً
                    val next = text.getOrNull(i + 1)
                    if (next != null && isCombining(next) && next != '\u0670') {
                        // تشكيلٌ بين المقصورة وألفها — ابحث بعد التشكيل
                        var j = i + 1
                        while (j < text.length && isCombining(text[j]) && text[j] != '\u0670') j++
                        if (j < text.length && text[j] == '\u0670') continue
                    }
                    if (next == '\u0670') continue
                    sb.append('ي'); map[n++] = i
                }
                c == 'و' -> {
                    // الواو المسبوقة بألف عُلْوة (صَلَوٰةِ) تُجزَل معها
                    val next = text.getOrNull(i + 1)
                    if (next != null && isCombining(next) && next != '\u0670') {
                        var j = i + 1
                        while (j < text.length && isCombining(text[j]) && text[j] != '\u0670') j++
                        if (j < text.length && text[j] == '\u0670') continue
                    }
                    if (next == '\u0670') continue
                    sb.append('و'); map[n++] = i
                }
                else -> if (!c.isWhitespace()) { sb.append(c); map[n++] = i }
            }
        }
        return sb.toString() to map.copyOf(n)
    }

    /**
     * تقطيع نص الخطبة إلى شرائح بالترتيب: ما بين ﴿ ﴾ آيةٌ بالعهد، وما بين
     * ( ) مرشَّحٌ يحسمه [stylize]، والباقي نصٌّ عادي محفوظ حرفاً بحرف.
     */
    fun segments(text: String): List<Segment> {
        val out = ArrayList<Segment>()
        var i = 0
        while (i < text.length) {
            val open = text.indexOf('﴿', i)
            val paren = text.indexOf('(', i)
            if (open < 0 && paren < 0) {
                out.add(Segment(text.substring(i), false, null, text.substring(i)))
                break
            }
            val at = if (open < 0) paren else if (paren < 0) open else minOf(open, paren)
            if (at > i) {
                val plain = text.substring(i, at)
                out.add(Segment(plain, false, null, plain))
            }
            if (at == open) {
                val close = text.indexOf('﴾', open + 1)
                if (close < 0) {
                    val rest = text.substring(open)
                    out.add(Segment(rest, false, null, rest))
                    break
                }
                val content = text.substring(open + 1, close).trim()
                if (content.isNotEmpty()) out.add(Segment(content, true, Bracket.ORNATE, content))
                i = close + 1
            } else {
                val close = text.indexOf(')', paren + 1)
                if (close < 0) {
                    val rest = text.substring(paren)
                    out.add(Segment(rest, false, null, rest))
                    break
                }
                val content = text.substring(paren + 1, close).trim()
                if (content.isNotEmpty()) out.add(Segment(content, true, Bracket.PAREN, content))
                i = close + 1
            }
        }
        return out
    }

    /**
     * الشريح النهائي المعروض — كل شريحةٍ مرشَّحة تُحسم من قاعدة المصحف:
     *  - شريحة ﴿ ﴾: آيةٌ دائماً — بنصّ القاعدة الموثوق إن طابقت، وإلا
     *    بنصّها كما كُتب (يظل معروضاً بالخط العثماني في الواجهة).
     *  - شريحة ( ) طابقت: تُرقَّى آيةً وتُحاط بالقوسين العثمانيين ﴿ ﴾.
     *  - شريحة ( ) لم تطابق: نص خطبةٍ عاديٌّ بأقواسه الأصلية.
     * [allAyahs] null (قبل تحميل القاعدة) تعني الشرائح بأقواسها الأصلية
     * بلا حسم.
     */
    fun stylize(text: String, allAyahs: List<MushafSearch.Hit>?): List<Segment> {
        val raw = segments(text)
        if (allAyahs == null) {
            return raw.map { seg ->
                when (seg.bracket) {
                    Bracket.ORNATE -> Segment("﴿" + seg.text + "﴾", true, Bracket.ORNATE, seg.raw)
                    Bracket.PAREN -> Segment("(" + seg.text + ")", true, Bracket.PAREN, seg.raw)
                    null -> seg
                }
            }
        }
        // مرشّحو المطابقة (آياتٌ وأزواجٌ متتالية) يُبنون مرةً واحدةً لهذا
        // النص كله (لا لكل شريحة)
        val candidates = buildCandidates(allAyahs)
        return raw.map { seg ->
            if (!seg.isVerse || seg.bracket == null) {
                seg
            } else {
                val authentic = matchSegment(seg.text, candidates)
                when (seg.bracket) {
                    Bracket.ORNATE -> Segment("﴿" + (authentic ?: seg.text) + "﴾", true, Bracket.ORNATE, seg.raw)
                    Bracket.PAREN ->
                        if (authentic != null) {
                            Segment("﴿" + authentic + "﴾", true, Bracket.ORNATE, seg.raw)
                        } else {
                            Segment("(" + seg.text + ")", false, null, seg.raw)
                        }
                }
            }
        }
    }

    /** المطابقة الموثوقة مع بناء المرشّحين — للاستدعاء المباشر والاختبارات */
    fun authenticVerse(segment: String, allAyahs: List<MushafSearch.Hit>): String? =
        matchSegment(segment, buildCandidates(allAyahs))

    /**
     * مرشّح المطابقة — **آيةٌ واحدةٌ أو زوجٌ متتالٍ في السورة**: الخطب
     * تقتبس أحياناً عبر حدود الآيات («أَلْهَىٰكُمُ ٱلتَّكَاثُرُ ۝ حَتَّىٰ
     * زُرْتُمُ ٱلْمَقَابِرَ») فلا آيةً واحدةً تحويه — والزوجان يُحكمان
     * بنصٍّ واحدٍ موثوقٍ بفاصلٍ فراغيٍّ كما في المصحف.
     */
    private data class Candidate(
        val text: String,
        val skeleton: String,
        val map: IntArray,
    )

    private fun buildCandidates(allAyahs: List<MushafSearch.Hit>): List<Candidate> {
        val out = ArrayList<Candidate>(allAyahs.size * 2)
        fun cand(text: String): Candidate {
            val (skel, map) = skeletonWithMap(text)
            return Candidate(text, skel, map)
        }
        for (i in allAyahs.indices) {
            val a = allAyahs[i]
            out.add(cand(a.text))
            val j = i + 1
            if (j < allAyahs.size && allAyahs[j].sura == a.sura) {
                out.add(cand(a.text + " " + allAyahs[j].text))
            }
        }
        return out
    }

    private fun matchSegment(segment: String, candidates: List<Candidate>): String? {
        val (segSkel, _) = skeletonWithMap(segment)
        if (segSkel.isEmpty()) return null

        // 1) مطابقة تامة — مساواة الهيكلين
        for (cand in candidates) {
            if (cand.skeleton == segSkel) return cand.text
        }

        // 2) مقطع من مرشّح — بشرط طولٍ يمنع صدفة الكلمات العادية
        if (segSkel.length < MIN_FRAGMENT_CHARS) return null
        var best = -1
        var bestLen = Int.MAX_VALUE
        for ((index, cand) in candidates.withIndex()) {
            if (cand.skeleton.contains(segSkel) && cand.skeleton.length < bestLen) {
                best = index
                bestLen = cand.skeleton.length
            }
        }
        if (best < 0) return null
        val cand = candidates[best]
        val start = cand.skeleton.indexOf(segSkel)
        if (start < 0) return null
        val end = start + segSkel.length - 1
        var origStart = cand.map[start]
        var origEnd = cand.map[end]
        // استكمال حدود القص: ما قبل أول حرفٍ هيكليٍّ وما بعد آخر حرفٍ
        // هيكليٍّ من التشكيل والألفات والهمزة المفردة يعود مع النص الأصلي —
        // الحلقة متشابكةٌ كي لا يتوقف الامتداد عند اختلاط الأنواع (إِنَّ، ٰٓا)
        while (origStart > 0 &&
            (isAlefLike(cand.text[origStart - 1]) ||
                (isCombining(cand.text[origStart - 1]) && !isOrnament(cand.text[origStart - 1])))
        ) {
            origStart--
        }
        while (origEnd + 1 < cand.text.length) {
            val ch = cand.text[origEnd + 1]
            if (isAlefLike(ch) || isCombining(ch)) {
                origEnd++
                continue
            }
            // ثنائية الحرف المُجزَل: حرفٌ تلاه ألفُ عُلْوة (ربواْ/صلوٰة)
            // يعودان معاً — وإلا تغيّرت الكلمة عند نهاية الاقتباس
            if (origEnd + 2 < cand.text.length && cand.text[origEnd + 2] == '\u0670') {
                origEnd += 2
                continue
            }
            break
        }
        if (origEnd < origStart) return null
        return cand.text.substring(origStart, origEnd + 1)
    }
}
