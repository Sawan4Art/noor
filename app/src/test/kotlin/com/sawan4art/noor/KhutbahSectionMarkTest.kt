package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahSectionMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات عنوانَي المقدمة/الخاتمة والفاصل البصري وإدراجهما —
 * أمر المالك 2026-12-26: العنوان والفاصل نصٌّ عادي قابلان للتعديل
 * والحذف، والمقدمة تُدرج في الصدر والخاتمة في الذيل، ولا يُضاف
 * عنوانٌ ولا فاصلٌ إذا كانت الخانة فارغة قبل الإدراج.
 */
class KhutbahSectionMarkTest {

    @Test
    fun `الخانة الفارغة تأخذ المقدمة وحدها بلا عنوان ولا فاصل`() {
        val out = KhutbahSectionMark.insertIntro("", "نص المقدمة")
        assertEquals("نص المقدمة", out)
        assertFalse(out.contains("المقدمة\n"))
        assertFalse(out.contains(KhutbahSectionMark.SEPARATOR))
    }

    @Test
    fun `الخانة الفارغة تأخذ الخاتمة وحدها بلا عنوان ولا فاصل`() {
        val out = KhutbahSectionMark.insertConclusion("", "نص الخاتمة")
        assertEquals("نص الخاتمة", out)
        assertFalse(out.contains("الخاتمة\n"))
    }

    @Test
    fun `المقدمة تُدرج في الصدر بعنوان وفاصل فوقها`() {
        val out = KhutbahSectionMark.insertIntro("نص الخطبة القديم", "نص المقدمة")
        assertTrue(out.startsWith("المقدمة\n"))
        assertTrue(out.contains("المقدمة\n${KhutbahSectionMark.SEPARATOR}\nنص المقدمة"))
        assertTrue(out.trimEnd().endsWith("نص الخطبة القديم"))
        assertTrue(out.indexOf("نص المقدمة") < out.indexOf("نص الخطبة القديم"))
    }

    @Test
    fun `الخاتمة تُدرج في الذيل بعنوان وفاصل فوقها`() {
        val out = KhutbahSectionMark.insertConclusion("نص الخطبة", "نص الخاتمة")
        assertTrue(out.startsWith("نص الخطبة"))
        assertTrue(out.contains("\n\nالخاتمة\n${KhutbahSectionMark.SEPARATOR}\nنص الخاتمة"))
        assertTrue(out.indexOf("الخاتمة") > out.indexOf("نص الخطبة"))
    }

    @Test
    fun `الإدراج المتكرر يتراكم بلا إتلاف للنص`() {
        var text = KhutbahSectionMark.insertIntro("", "مقدمة أولى")
        text = KhutbahSectionMark.insertConclusion(text, "خاتمة أولى")
        text = KhutbahSectionMark.insertIntro(text, "مقدمة ثانية")
        assertTrue(text.contains("مقدمة أولى"))
        assertTrue(text.contains("خاتمة أولى"))
        assertTrue(text.contains("مقدمة ثانية"))
    }

    @Test
    fun `عنوانا القسمين يُعرفان والكلمات الأخرى لا`() {
        assertTrue(KhutbahSectionMark.isSectionTitle("المقدمة"))
        assertTrue(KhutbahSectionMark.isSectionTitle("الخاتمة"))
        assertFalse(KhutbahSectionMark.isSectionTitle("المقدمات"))
        assertFalse(KhutbahSectionMark.isSectionTitle("خاتمات"))
        assertFalse(KhutbahSectionMark.isSectionTitle("المقدمة جميلة"))
    }

    @Test
    fun `سطر المد الخالص فاصل وسطر آخر ليس`() {
        assertTrue(KhutbahSectionMark.isSeparatorLine("ــــــــــــــ"))
        assertTrue(KhutbahSectionMark.isSeparatorLine(KhutbahSectionMark.SEPARATOR))
        assertFalse(KhutbahSectionMark.isSeparatorLine("ـ ـ ـ"))
        assertFalse(KhutbahSectionMark.isSeparatorLine("――――"))
        assertFalse(KhutbahSectionMark.isSeparatorLine(""))
        assertFalse(KhutbahSectionMark.isSeparatorLine("نص"))
    }
}
