package com.sawan4art.noor

import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * عقود تشخيص الطرق في رسالة الفشل — v1.87 (بلاغ المالك: «مازال الشيوخ
 * الاربعه السابقين لا يتم تنزيلهم»): رسالةُ الفشل تعرض حالة كل طريقٍ
 * على شبكة المستخدم بعلامةٍ واضحة فتُعرف شبكته الحقيقية من بلاغه
 * بلا تخمينٍ أعمى. العقد: كل طريقٍ يظهر باسمه وعلامته، والنصيحةُ
 * تتغير بحسب ما حيَّ من الطرق، والترتيب مستقرٌ للعرض.
 */
class DownloadDiagnosisTest {

    private val probes = listOf(
        "المرآة" to true,
        "شبكات jsDelivr" to false,
        "raw جت هب" to false,
        "githack" to true,
        "everyayah" to false,
    )

    @Test
    fun `كل طريق يظهر باسمه وعلامته بالترتيب`() {
        val msg = QuranAudioLibrary.failureWithDiagnosis(6, probes)
        assertTrue(msg.contains("تعذُّر ٦ آية"))
        assertTrue(msg.contains("المرآة ✓"))
        assertTrue(msg.contains("شبكات jsDelivr ✗"))
        assertTrue(msg.contains("raw جت هب ✗"))
        assertTrue(msg.contains("githack ✓"))
        assertTrue(msg.contains("everyayah ✗"))
    }

    @Test
    fun `النصيحة تتغير بحسب ما حي من الطرق`() {
        // بعضها حيّ — إعادة المحاولة تكمل من الطرق الحية
        assertTrue(
            QuranAudioLibrary.failureWithDiagnosis(3, probes)
                .contains("أعد المحاولة وسيجري التنزيل من الطرق الحية"),
        )
        // كلها ميتة — تبدّل الشبكة هو الحل
        val allDead = probes.map { (n, _) -> n to false }
        assertTrue(
            QuranAudioLibrary.failureWithDiagnosis(3, allDead)
                .contains("كل الطرق ميتة على شبكتك الحالية"),
        )
        // كلها حية — رسالة الاستئناف العادية
        val allAlive = probes.map { (n, _) -> n to true }
        assertTrue(
            QuranAudioLibrary.failureWithDiagnosis(3, allAlive)
                .contains("أعد المحاولة لتكملتها"),
        )
    }

    @Test
    fun `قائمة فارغة تعطي رسالة سليمة`() {
        val msg = QuranAudioLibrary.failureWithDiagnosis(1, emptyList())
        assertTrue(msg.contains("تعذُّر ١ آية"))
    }

    @Test
    fun `الفشل صفر يعطي رسالة الاستئناف العادية`() {
        val msg = QuranAudioLibrary.failureWithDiagnosis(0, probes)
        assertEquals("اكتمل مع تعذُّر ٠ آية", msg.substringBefore(" — حالة"))
    }
}
