package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات أدوات خطبة الجمعة بعد حذف الخطب الجاهزة نهائياً
 * (أمر المالك 2026-12-26) — بقي من المكتبة قالبا المقدمة/الخاتمة
 * الجاهزتان وعصا الجلتش [KhutbahLibrary.thumbnailSampleSize] فاختبارُها
 * عقدٌ قائم: الخطوة دائماً قوى اثنين حتى الحافة المطلوبة.
 */
class KhutbahLibraryTest {

    @Test
    fun `خطوة تصغير المصغر قوى اثنين حتى الحافة المطلوبة — عقد alpha59`() {
        // صورة كاميرا ١٢ ميغابكسل (٤٠٠٠×٣٠٠٠) نحو حافة ٢١٦ — الشرط على
        // الضلع الأطول: ٤٠٠٠→٢٠٠٠→١٠٠٠→٥٠٠→٢٥٠ (كلها ≥ ٢١٦) ثم ١٢٥ يتوقف
        assertEquals(16, KhutbahLibrary.thumbnailSampleSize(4000, 3000, 216))
        // وصورة ١٦ ميغابكسل (٤٦٤٠×٣٤٨٠) الخطوة نفسها
        assertEquals(16, KhutbahLibrary.thumbnailSampleSize(4640, 3480, 216))
        // وصورة صغيرة تنكمش خطوةً واحدة تُلائم المربع
        assertEquals(2, KhutbahLibrary.thumbnailSampleSize(500, 400, 216))
        // وصورة بحجم الحافة المطلوبة تبقى كما هي
        assertEquals(1, KhutbahLibrary.thumbnailSampleSize(216, 216, 216))
        // والخطوة دائماً قوى اثنين كما يطلب BitmapFactory
        for (w in intArrayOf(2000, 3000, 4000, 8000)) {
            val s = KhutbahLibrary.thumbnailSampleSize(w, w, 216)
            assertTrue("قوى اثنين: $s", s == 1 || s % 2 == 0 && (s and (s - 1)) == 0)
        }
        // فك الفاشل (أبعاد صفر أو سالبة أو هدف صفر) بأمان خطوة ١
        assertEquals(1, KhutbahLibrary.thumbnailSampleSize(0, 0, 216))
        assertEquals(1, KhutbahLibrary.thumbnailSampleSize(-100, 300, 216))
        assertEquals(1, KhutbahLibrary.thumbnailSampleSize(4000, 3000, 0))
        // وحافة الاستيراد ١٦٠٠ تعطي خطوات معقولة للصور العملاقة
        assertEquals(2, KhutbahLibrary.thumbnailSampleSize(4000, 3000, 1600))
        assertEquals(4, KhutbahLibrary.thumbnailSampleSize(8000, 6000, 1600))
    }

    @Test
    fun `القوالب الجاهزتان قائمتان بلا خطبٍ جاهزة`() {
        // حذف الخطب الجاهزة لا يمس المقدمة والخاتمة الجاهزتين (أمر المالك)
        assertTrue(KhutbahLibrary.INTRO_TEMPLATE.contains("أوصيكم"))
        assertTrue(KhutbahLibrary.CONCLUSION_TEMPLATE.contains("اللهم ارحمنا بالقرآن"))
    }
}
