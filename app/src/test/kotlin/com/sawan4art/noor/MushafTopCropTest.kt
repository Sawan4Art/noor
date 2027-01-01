package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.MushafGeometry
import com.sawan4art.noor.domain.mushaf.MushafTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * عقود قصّ الهامش العلوي — توجيه المالك 2027-01-01 البند ٥: «قلّل/أزل
 * الهامش العلوي الزائد فوق الإطار الزخرفي/الترويسة في صفحة المصحف
 * ليقترب من أعلى الشاشة»:
 *
 * ١. القصّ العلوي أقل من بداية الإطار المزخرف المقيسة بكسلياً على
 *    الصور نفسها (صفحات ١-٢ الإطار عند ref≈٦١ وصفحات ٣+ بين ref ١٠
 *    و١٦٫٢) فلا يُقص الإطار ولا الترويسة ولا إشارات الزوايا — درس
 *    v2.1.9 الذي كسر الإطار بقصٍّ كليٍّ لا يراعي بدايته.
 * ٢. القصّ لا يحرك الآيات: التحويلان (فراغ ← شاشة، شاشة ← فراغ)
 *    متعاكسان تماماً تحت القصّ فالضغطة تعود بالآية نفسها.
 */
class MushafTopCropTest {

    @Test
    fun `القص العلوي أقل من بداية الإطار على كل الصفحات`() {
        // صفحات ٣+: أدنى بداية إطارٍ مقيسة = ١٠ (صفحة ٣) — والقصّ ٥
        assertTrue(MushafGeometry.TOP_CROP_DEFAULT < 10f)
        // صفحات ١-٢: الإطار عند ≈٦١ — والقصّ ٤٦ يترك هامشاً فوقه
        assertTrue(MushafGeometry.TOP_CROP_PAGES_12 < 60f)
        assertEquals(MushafGeometry.TOP_CROP_PAGES_12, MushafGeometry.cropY0(1))
        assertEquals(MushafGeometry.TOP_CROP_PAGES_12, MushafGeometry.cropY0(2))
        for (p in 3..604 step 83) {
            assertEquals(MushafGeometry.TOP_CROP_DEFAULT, MushafGeometry.cropY0(p))
        }
    }

    @Test
    fun `القص السفلي يبقى كما هو`() {
        assertEquals(MushafGeometry.REF_H - MushafGeometry.FOOTER_CROP_REF, MushafGeometry.cropY1(50))
        assertEquals(MushafGeometry.REF_H, MushafGeometry.cropY1(1))
    }

    /** صفحة منتصف المصحف — التحويلان متعاكسان تحت القصّ العلوي */
    private fun t50(viewH: Float) = MushafTransform(
        imgW = 1009f, imgH = 1369f,
        cropX0 = 0f, cropX1 = MushafGeometry.REF_W,
        viewW = 1080f, viewH = viewH,
        cropY0 = MushafGeometry.cropY0(50),
        cropY1 = MushafGeometry.cropY1(50),
    )

    @Test
    fun `التحويل العكسي سليم تحت القص العلوي`() {
        val t = t50(2400f)
        val (dx, dy) = t.toDisplay(100f, 500f)
        val (gx, gy) = t.toGlyph(dx, dy)
        assertEquals(100f, gx, 0.01f)
        assertEquals(500f, gy, 0.01f)
    }

    @Test
    fun `أول بكسلٍ مرسومٍ يقابل بداية القصّ لا صفر الصورة`() {
        val t = t50(2400f)
        // أعلى الشاشة (صفر) تعود فراغياً إلى حدّ القصّ العلوي نفسه
        val (gx, gy) = t.toGlyph(0f, 0f)
        assertEquals(0f, gx, 0.01f)
        assertEquals(MushafGeometry.cropY0(50), gy, 0.01f)
        // وأول آيةٍ على الصفحة تُرسم أدنى من صفر الشاشة بقدر القصّ
        assertTrue(t.toDisplay(0f, MushafGeometry.cropY0(50) + 1f).second > 0f)
    }

    @Test
    fun `صفحتا الفاتحة وبداية البقرة بقصّهما الأعلى`() {
        val t1 = MushafTransform(
            imgW = 1075f, imgH = 1505f,
            cropX0 = 0f, cropX1 = MushafGeometry.REF_W,
            viewW = 1080f, viewH = 2400f,
            cropY0 = MushafGeometry.cropY0(1),
            cropY1 = MushafGeometry.cropY1(1),
        )
        val (gx, gy) = t1.toGlyph(0f, 0f)
        assertEquals(0f, gx, 0.01f)
        assertEquals(MushafGeometry.TOP_CROP_PAGES_12, gy, 0.01f)
    }
}
