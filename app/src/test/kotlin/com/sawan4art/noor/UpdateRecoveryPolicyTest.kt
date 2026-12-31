package com.sawan4art.noor

import com.sawan4art.noor.data.update.UpdateInstallRecovery
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات **سياسة الحذف التلقائي للـAPK المعلَّق** (البند ٦-ج توجيه
 * المالك 2026-12-31): الملف المعلَّق يُمسح فقط حين يكون نسخةُ الكود
 * المثبتة ≥ نسخةِ الملف المعلَّق (التثبيت اكتمل فعلاً)، وأقلُّ منها أو
 * قيمةٌ فاسدةٌ تعني تثبيتاً غير مكتمل فلا حذفَ أبداً — قرارٌ نقيٌّ
 * قابلٌ للاختبار بلا سياق.
 */
class UpdateRecoveryPolicyTest {

    @Test
    fun `التثبيت المكتمل بنفس الكود يمسح الملف`() {
        // ثُبّتت النسخة المعلَّقة نفسها (50147 ≥ 50147) — الحذف واجب
        assertTrue(UpdateInstallRecovery.shouldCleanup(50147, 50147))
    }

    @Test
    fun `التثبيت الأحدث من المعلق يمسح الملف`() {
        // تحديثان متتاليان والمعلَّق القديم باقٍ — يمسح
        assertTrue(UpdateInstallRecovery.shouldCleanup(50148, 50147))
    }

    @Test
    fun `التثبيت الأقدم من المعلق لا يمسح الملف`() {
        // التثبيت لم يكتمل (المستخدم رجع لنسخةٍ أقدم أو فشل) — الملف باقٍ
        assertFalse(UpdateInstallRecovery.shouldCleanup(50146, 50147))
    }

    @Test
    fun `الكود الفاسد أو الصفر لا يمسح شيئاً`() {
        // فشل تحليل كود الملف المعلَّق (صفر) — الحكم ينسحب للأمان فلا حذف
        assertFalse(UpdateInstallRecovery.shouldCleanup(50147, 0))
        assertFalse(UpdateInstallRecovery.shouldCleanup(50147, -1))
        // وفشل قراءة كود المثبّت (-1) كذلك
        assertFalse(UpdateInstallRecovery.shouldCleanup(-1, 50147))
    }
}
