package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahToolbarPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات تفضيلات شريط أدوات محرر الخطبة — توجيه المالك 2026-12-31
 * (البندان ٣ و٥ ثم دفعة vc50145): تنقية الترتيب المحفوظ فلا زرٌّ
 * يُفقد ولا يتكرر، والنقل النقي للسحب والإفلات بلا استثناءٍ مهما كانت
 * الفهارس، **وتنقية توزيع الصفّين معاً فلا معرّفٍ مكررٌ بينهما ولا
 * مفقودٌ منهما (درس إصلاح الانهيار)**، والنقل النقي بين الصفّين،
 * **وحجم الخط بأرقامٍ من ١٤ إلى ٣٠** مهما كان المخزن فاسداً.
 */
class KhutbahToolbarPrefsTest {

    // ===== الترتيب الافتراضي =====

    @Test
    fun `الافتراضي يحوي الأزرار الثمانية كلها بمرة واحدة`() {
        val defaults = KhutbahToolbarPrefs.DEFAULT_ORDER
        assertEquals(8, defaults.size)
        assertEquals(defaults.size, defaults.distinct().size)
        for (id in listOf(
            KhutbahToolbarPrefs.ACTION_HELP,
            KhutbahToolbarPrefs.ACTION_INTRO,
            KhutbahToolbarPrefs.ACTION_CONCLUSION,
            KhutbahToolbarPrefs.ACTION_TRANSFORM,
            KhutbahToolbarPrefs.ACTION_IMAGE,
            KhutbahToolbarPrefs.ACTION_FONT_SIZE,
            KhutbahToolbarPrefs.ACTION_SHOW,
            KhutbahToolbarPrefs.ACTION_SAVE,
        )) {
            assertTrue("زر $id مفقود من الافتراضي", id in defaults)
        }
    }

    @Test
    fun `زر حجم الخط ضمن الافتراضي في السطر الأعلى`() {
        // البند ٥: زر تغيير حجم الخط في السطر الذي يعلو سطر الرموز
        assertTrue(KhutbahToolbarPrefs.ACTION_FONT_SIZE in KhutbahToolbarPrefs.DEFAULT_TOP)
    }

    @Test
    fun `الصفّان الافتراضيّان يغطيان خمسة عشر معرّفاً فريدة`() {
        // vc50145: صف الأيقونات الثمانية وسطر الرموز السبعة — لا تقاطعَ ولا نقص
        val all = KhutbahToolbarPrefs.DEFAULT_TOP + KhutbahToolbarPrefs.DEFAULT_BOTTOM
        assertEquals(15, all.size)
        assertEquals(15, all.distinct().size)
        assertEquals(KhutbahToolbarPrefs.KNOWN_IDS, all.toSet())
        // البسملة ورموز الصيغة كلها في الافتراضي السفلي
        for (id in listOf(
            KhutbahToolbarPrefs.SYM_SAWS,
            KhutbahToolbarPrefs.SYM_JALLA,
            KhutbahToolbarPrefs.SYM_LPAREN,
            KhutbahToolbarPrefs.SYM_RPAREN,
            KhutbahToolbarPrefs.SYM_COLON,
            KhutbahToolbarPrefs.SYM_STAR,
            KhutbahToolbarPrefs.ACTION_BASMALA,
        )) {
            assertTrue("رمز $id مفقود من الصف السفلي الافتراضي", id in KhutbahToolbarPrefs.DEFAULT_BOTTOM)
        }
    }

    // ===== تنقية الترتيب المحفوظ =====

    @Test
    fun `المحفوظ الفارغ يعود بالافتراضي`() {
        assertEquals(KhutbahToolbarPrefs.DEFAULT_ORDER, KhutbahToolbarPrefs.sanitizeOrder(null))
        assertEquals(KhutbahToolbarPrefs.DEFAULT_ORDER, KhutbahToolbarPrefs.sanitizeOrder(emptyList()))
    }

    @Test
    fun `ترتيب محفوظ كامل صحيح يعود كما هو`() {
        val custom = listOf("save", "show", "fontsize", "image", "transform", "conclusion", "intro", "help")
        assertEquals(custom, KhutbahToolbarPrefs.sanitizeOrder(custom))
    }

    @Test
    fun `الناقص يُعاد والمجهول يُسقَط والمكرر يُحذف`() {
        val saved = listOf("save", "ghost", "show", "save", "help")
        val cleaned = KhutbahToolbarPrefs.sanitizeOrder(saved)
        // المجهول «ghost» سقط والمكرر «save» حُذف والناقص عاد بذيل القائمة
        assertEquals(listOf("save", "show", "help"), cleaned.take(3))
        assertEquals(KhutbahToolbarPrefs.DEFAULT_ORDER.size, cleaned.size)
        assertEquals(cleaned.size, cleaned.distinct().size)
        for (id in KhutbahToolbarPrefs.DEFAULT_ORDER) {
            assertTrue("زر $id فُقد بعد التنقية", id in cleaned)
        }
    }

    // ===== تنقية توزيع الصفّين معاً (درس إصلاح الانهيار) =====

    @Test
    fun `تنقية توزيع فارغ تعود بالافتراضيين`() {
        val (t, b) = KhutbahToolbarPrefs.sanitizeLayout(null, null)
        assertEquals(KhutbahToolbarPrefs.DEFAULT_TOP, t)
        assertEquals(KhutbahToolbarPrefs.DEFAULT_BOTTOM, b)
    }

    @Test
    fun `توزيع صحيح كامل يعود كما هو`() {
        val top = KhutbahToolbarPrefs.DEFAULT_TOP
        val bottom = KhutbahToolbarPrefs.DEFAULT_BOTTOM
        assertEquals(top to bottom, KhutbahToolbarPrefs.sanitizeLayout(top, bottom))
    }

    @Test
    fun `المكرر بين الصفّين يبقى في الأعلى والمفقود يعود لصفّه`() {
        // البسملة انتقلت للأعلى فلا تُكرَّر في الأسفل ولا تُفقد — والناقص يعود
        val top = KhutbahToolbarPrefs.DEFAULT_TOP + KhutbahToolbarPrefs.ACTION_BASMALA
        val bottom = KhutbahToolbarPrefs.DEFAULT_BOTTOM
        val (t, b) = KhutbahToolbarPrefs.sanitizeLayout(top, bottom)
        assertEquals(KhutbahToolbarPrefs.ACTION_BASMALA in t, true)
        assertEquals(KhutbahToolbarPrefs.ACTION_BASMALA in b, false)
        val all = t + b
        assertEquals(15, all.size)
        assertEquals(15, all.distinct().size)
        for (id in KhutbahToolbarPrefs.KNOWN_IDS) {
            assertTrue("زر $id فُقد بعد تنقية التوزيع", id in all)
        }
        // باقي صفّ الأعلى كما هو بترتيبه
        assertEquals(KhutbahToolbarPrefs.DEFAULT_TOP, t.dropLast(1))
        // وصفّ الأسفل استُخرجت البسملة منه فبقي ستة رموزٍ بترتيبها
        assertEquals(
            KhutbahToolbarPrefs.DEFAULT_BOTTOM.filter { it != KhutbahToolbarPrefs.ACTION_BASMALA },
            b,
        )
    }

    @Test
    fun `المجهول يُسقَط من الصفّين والفريدة كاملة تُحفظ`() {
        val top = listOf("ghost", "save", "save")
        val bottom = listOf("sym_saws", "sym_saws", "unknown")
        val (t, b) = KhutbahToolbarPrefs.sanitizeLayout(top, bottom)
        assertEquals("save", t.first())
        assertEquals("sym_saws", b.first())
        val all = t + b
        assertEquals(all.size, all.distinct().size)
        assertEquals(15, all.size)
        assertTrue("ghost" !in all && "unknown" !in all)
    }

    // ===== النقل النقي للسحب والإفلات =====

    @Test
    fun `نقل زر من منتصف القائمة إلى أولها يعيد الترتيب`() {
        val base = KhutbahToolbarPrefs.DEFAULT_ORDER
        val moved = KhutbahToolbarPrefs.move(base, 3, 0)
        assertEquals(base[3], moved.first())
        assertEquals(base.size, moved.size)
        assertEquals(base - base[3], moved.drop(1))
    }

    @Test
    fun `نقل بأخير إلى أولها يعيد الترتيب`() {
        val base = KhutbahToolbarPrefs.DEFAULT_ORDER
        val moved = KhutbahToolbarPrefs.move(base, base.size - 1, 0)
        assertEquals(base.last(), moved.first())
        assertEquals(base.dropLast(1), moved.drop(1))
    }

    @Test
    fun `فهارس خارج الحدود تُقص ولا ترمي استثناء`() {
        val base = KhutbahToolbarPrefs.DEFAULT_ORDER
        // من -5 تُقص إلى 0 والـ0 نفسها فلا تغيير
        assertEquals(base, KhutbahToolbarPrefs.move(base, -5, 0))
        // إلى 99 تُقص إلى آخر الفهرس فالنتيجة نفس النقل إلى آخر القائمة
        assertEquals(KhutbahToolbarPrefs.move(base, 0, base.size - 1), KhutbahToolbarPrefs.move(base, 0, 99))
        assertEquals(base, KhutbahToolbarPrefs.move(base, 0, 0))
    }

    // ===== النقل النقي بين الصفّين (vc50145 البند ٤) =====

    @Test
    fun `نقل بسملة من الأسفل إلى أعلى السفلي يحفظ الصفّين`() {
        val (t, b) = KhutbahToolbarPrefs.moveCross(
            KhutbahToolbarPrefs.DEFAULT_TOP,
            KhutbahToolbarPrefs.DEFAULT_BOTTOM,
            KhutbahToolbarPrefs.ACTION_BASMALA,
            toTop = true,
            toIndex = 2,
        )
        // عاد للأعلى عند الفهرس 2
        assertEquals(KhutbahToolbarPrefs.ACTION_BASMALA, t[2])
        assertEquals(KhutbahToolbarPrefs.DEFAULT_TOP.size + 1, t.size)
        // وخرج من الأسفل فصار ستة
        assertEquals(6, b.size)
        assertTrue(KhutbahToolbarPrefs.ACTION_BASMALA !in b)
    }

    @Test
    fun `نقل أيقونة إلى الأسفل عند فهرسٍ خارج الحدود يُقص`() {
        val (t, b) = KhutbahToolbarPrefs.moveCross(
            KhutbahToolbarPrefs.DEFAULT_TOP,
            KhutbahToolbarPrefs.DEFAULT_BOTTOM,
            KhutbahToolbarPrefs.ACTION_SAVE,
            toTop = false,
            toIndex = 99,
        )
        assertEquals(KhutbahToolbarPrefs.ACTION_SAVE, b.last())
        assertEquals(7, t.size)
        assertEquals(8, b.size)
    }

    @Test
    fun `نقل معرّفٍ مجهولٍ يعود بالصفّين كما هما`() {
        val top = KhutbahToolbarPrefs.DEFAULT_TOP
        val bottom = KhutbahToolbarPrefs.DEFAULT_BOTTOM
        assertEquals(top to bottom, KhutbahToolbarPrefs.moveCross(top, bottom, "ghost", toTop = true, toIndex = 0))
    }

    // ===== هوية الزر الثابتة عبر الصفّين (إصلاح البند ٥ — vc50147) =====

    /**
     * جذر بلاغ المالك «يختفي الزر الأصلي ويظهر زر مكرر مكانه»: فرع
     * else في كل صفٍّ كان يرسم أي معرّفٍ ناقلٍ كحفظٍ أو بسملةٍ مكررة.
     * العلاج: تصنيفٌ نقيٌّ من isSymbol يقرر هوية الزر في أيّ صفٍّ —
     * وهنا عقدُ التصنيف نفسه.
     */
    @Test
    fun `تصنيف الهوية يغطي الخمسة عشر معرّفاً بلا نقصٍ ولا تداخل`() {
        val symbols = KhutbahToolbarPrefs.DEFAULT_BOTTOM.toSet()
        val actions = KhutbahToolbarPrefs.DEFAULT_TOP.toSet()
        // كل رمزٍ معروفٍ رمزيٌّ وكل أمرٍ معروفٍ أمرٌ — لا ثنائية
        symbols.forEach { id ->
            assertTrue("رمز $id لا يُصنَّف رمزياً", KhutbahToolbarPrefs.isSymbol(id))
        }
        actions.forEach { id ->
            assertTrue(
                "أمر $id يُصنَّف رمزياً خطأً — سيظهر مكرراً عند النقل",
                !KhutbahToolbarPrefs.isSymbol(id),
            )
        }
        assertEquals(7, KhutbahToolbarPrefs.SYMBOL_IDS.size)
        assertEquals(15, KhutbahToolbarPrefs.SYMBOL_IDS.size + actions.size)
    }

    @Test
    fun `نقل حفظ إلى الأسفل ثم تنقية يحفظ هويتَه بلا تكرار`() {
        val (t1, b1) = KhutbahToolbarPrefs.moveCross(
            KhutbahToolbarPrefs.DEFAULT_TOP,
            KhutbahToolbarPrefs.DEFAULT_BOTTOM,
            KhutbahToolbarPrefs.ACTION_SAVE,
            toTop = false,
            toIndex = 0,
        )
        // الحفظ واحدٌ في الأسفل وغائبٌ من الأعلى — فلا زرَّ حفظٍ مكرراً
        assertEquals(1, b1.count { it == KhutbahToolbarPrefs.ACTION_SAVE })
        assertTrue(KhutbahToolbarPrefs.ACTION_SAVE !in t1)
        // والتنقية بعد النقل تعيد الضمانة الكاملة: كل المعروف مرةً واحدة
        val (t2, b2) = KhutbahToolbarPrefs.sanitizeLayout(t1, b1)
        val all = t2 + b2
        assertEquals(15, all.size)
        assertEquals(15, all.distinct().size)
        assertEquals(KhutbahToolbarPrefs.KNOWN_IDS, all.toSet())
    }

    @Test
    fun `نقل بسملة إلى الأعلى ثم تنقية يحفظ هويتَها بلا تكرار`() {
        val (t1, b1) = KhutbahToolbarPrefs.moveCross(
            KhutbahToolbarPrefs.DEFAULT_TOP,
            KhutbahToolbarPrefs.DEFAULT_BOTTOM,
            KhutbahToolbarPrefs.ACTION_BASMALA,
            toTop = true,
            toIndex = 0,
        )
        assertEquals(1, t1.count { it == KhutbahToolbarPrefs.ACTION_BASMALA })
        assertTrue(KhutbahToolbarPrefs.ACTION_BASMALA !in b1)
        val (t2, b2) = KhutbahToolbarPrefs.sanitizeLayout(t1, b1)
        val all = t2 + b2
        assertEquals(15, all.size)
        assertEquals(15, all.distinct().size)
        assertEquals(KhutbahToolbarPrefs.KNOWN_IDS, all.toSet())
    }

    // ===== حجم الخط =====

    @Test
    fun `الحجوم المعتمدة سبعة عشر رقماً من ١٤ إلى ٣٠ بالترتيب`() {
        // توجيه المالك vc50145 البند ١: «أرقامًا فقط بالترتيب من 14 إلى 30»
        assertEquals((14..30).map { it.toFloat() }, KhutbahToolbarPrefs.FONT_SIZES)
        assertEquals(17, KhutbahToolbarPrefs.FONT_SIZES.size)
        assertEquals(14f, KhutbahToolbarPrefs.FONT_SIZES.first(), 0.001f)
        assertEquals(30f, KhutbahToolbarPrefs.FONT_SIZES.last(), 0.001f)
        assertEquals(14f, KhutbahToolbarPrefs.DEFAULT_FONT_SP, 0.001f)
    }

    @Test
    fun `حجم معتمد يعود كما هو`() {
        assertEquals(16f, KhutbahToolbarPrefs.nearestFontSp(16f), 0.001f)
        assertEquals(30f, KhutbahToolbarPrefs.nearestFontSp(30f), 0.001f)
    }

    @Test
    fun `حجم بين قيمتين يقرب لأقربه`() {
        // الحجوم الآن متتاليةٌ كل رقمٍ فالتقريب لأقرب عددٍ صحيح
        assertEquals(15f, KhutbahToolbarPrefs.nearestFontSp(14.9f), 0.001f)
        assertEquals(15f, KhutbahToolbarPrefs.nearestFontSp(15.0f), 0.001f)
        assertEquals(15f, KhutbahToolbarPrefs.nearestFontSp(15.4f), 0.001f)
        assertEquals(16f, KhutbahToolbarPrefs.nearestFontSp(15.6f), 0.001f)
    }

    @Test
    fun `قيم فاسدة تقص للحدود ثم تقرب`() {
        assertEquals(14f, KhutbahToolbarPrefs.nearestFontSp(0f), 0.001f)
        assertEquals(14f, KhutbahToolbarPrefs.nearestFontSp(-3f), 0.001f)
        // السقف صار ٣٠ بعد فتح القائمة من ١٤ إلى ٣٠
        assertEquals(30f, KhutbahToolbarPrefs.nearestFontSp(100f), 0.001f)
        assertEquals(14f, KhutbahToolbarPrefs.nearestFontSp(Float.NaN), 0.001f)
    }
}
