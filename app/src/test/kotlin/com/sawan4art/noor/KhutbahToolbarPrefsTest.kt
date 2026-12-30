package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahToolbarPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات تفضيلات شريط أدوات محرر الخطبة — توجيه المالك 2026-12-31
 * (البندان ٣ و٥): تنقية الترتيب المحفوظ فلا زرٌّ يُفقد ولا يتكرر،
 * والنقل النقي للسحب والإفلات بلا استثناءٍ مهما كانت الفهارس،
 * وتقريب حجم الخط لأقرب قيمةٍ معتمدةٍ مهما كان المخزن فاسداً.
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
        assertTrue(KhutbahToolbarPrefs.ACTION_FONT_SIZE in KhutbahToolbarPrefs.DEFAULT_ORDER)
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

    // ===== حجم الخط =====

    @Test
    fun `الحجوم المعتمدة أربعة والافتراضي أربعة عشر`() {
        assertEquals(listOf(14f, 16f, 18f, 20f), KhutbahToolbarPrefs.FONT_SIZES)
        assertEquals(14f, KhutbahToolbarPrefs.DEFAULT_FONT_SP, 0.001f)
    }

    @Test
    fun `حجم معتمد يعود كما هو`() {
        assertEquals(16f, KhutbahToolbarPrefs.nearestFontSp(16f), 0.001f)
        assertEquals(20f, KhutbahToolbarPrefs.nearestFontSp(20f), 0.001f)
    }

    @Test
    fun `حجم بين قيمتين يقرب لأقربه`() {
        assertEquals(14f, KhutbahToolbarPrefs.nearestFontSp(14.9f), 0.001f)
        assertEquals(16f, KhutbahToolbarPrefs.nearestFontSp(15.6f), 0.001f)
    }

    @Test
    fun `قيم فاسدة تقص للحدود ثم تقرب`() {
        assertEquals(14f, KhutbahToolbarPrefs.nearestFontSp(0f), 0.001f)
        assertEquals(14f, KhutbahToolbarPrefs.nearestFontSp(-3f), 0.001f)
        assertEquals(20f, KhutbahToolbarPrefs.nearestFontSp(100f), 0.001f)
        assertEquals(14f, KhutbahToolbarPrefs.nearestFontSp(Float.NaN), 0.001f)
    }
}
