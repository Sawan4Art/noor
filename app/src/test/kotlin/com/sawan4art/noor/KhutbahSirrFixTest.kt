package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahSirrFix
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * اختبارات تصحيح «سَرُّ» إلى «سِرُّ» في خطبة الجمعة المحفوظة —
 * أمر المالك 2026-12-26: التصحيح موجَّهٌ فلا يلمس إلا الصيغة الخاطئة
 * قبل «صلاح» مباشرة، والصيغة الصحيحة والنصوص الأخرى تمرُّ كما هي.
 */
class KhutbahSirrFixTest {

    @Test
    fun `العنوان الخاطئ بالفتحة يصحح بكسرة تحت السين`() {
        assertEquals(
            "الإخلاص سِرُّ صلاح الأعمال",
            KhutbahSirrFix.fix("الإخلاص سَرُّ صلاح الأعمال"),
        )
    }

    @Test
    fun `الصيغة بلا فatha يُضاف إليها الكسرة`() {
        assertEquals("سِرُّ صلاح", KhutbahSirrFix.fix("سرُّ صلاح"))
    }

    @Test
    fun `الصيغة بلا ضبطٍ يُضاف إليها الكسرة`() {
        assertEquals("سِر صلاح", KhutbahSirrFix.fix("سر صلاح"))
    }

    @Test
    fun `الصيغة الصحيحة أصلا تمر كما هي بلا تكرار`() {
        assertEquals(
            "الإخلاص سِرُّ صلاح الأعمال",
            KhutbahSirrFix.fix("الإخلاص سِرُّ صلاح الأعمال"),
        )
    }

    @Test
    fun `الكلمات المشابهة خارج سياق صلاح لا تُمس`() {
        assertEquals("سَرَّ الحديثُ سراجًا", KhutbahSirrFix.fix("سَرَّ الحديثُ سراجًا"))
        assertEquals("يَسْرُ الأعمال", KhutbahSirrFix.fix("يَسْرُ الأعمال"))
        assertEquals("سردابُ الصلاة", KhutbahSirrFix.fix("سردابُ الصلاة"))
    }

    @Test
    fun `النص الفارغ ونص بلا صلاح يمران كما هما`() {
        assertEquals("", KhutbahSirrFix.fix(""))
        assertEquals("الإخلاص سَرُّ الأعمال", KhutbahSirrFix.fix("الإخلاص سَرُّ الأعمال"))
    }

    @Test
    fun `التصحيح يعمل في أي موضع من النص`() {
        assertEquals(
            "فإن الإخلاص سِرُّ صلاح الأعمال كلها",
            KhutbahSirrFix.fix("فإن الإخلاص سَرُّ صلاح الأعمال كلها"),
        )
    }
}
