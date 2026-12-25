package com.sawan4art.noor

import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** تشخيص المصدر الوحيد: EveryAyah عبر اتصال التطبيق ومدير تنزيل أندرويد. */
class DownloadDiagnosisTest {
    private val probes = listOf(
        "EveryAyah (اتصال التطبيق)" to true,
        "EveryAyah (مدير التنزيل)" to false,
    )

    @Test
    fun bothDownloadTransportsAreReportedForTheSameSource() {
        val msg = QuranAudioLibrary.failureWithDiagnosis(6, probes)
        assertTrue(msg.contains("تعذّر ٦ آية"))
        assertTrue(msg.contains("حالة EveryAyah"))
        // **كلماتٌ لا رموز** (توجيه المالك 2026-12-25: إزالة كل الإيموجي
        // والرموز النصية من التطبيق) — الحالة تُروى «متاح/غير متاح»
        assertTrue(msg.contains("EveryAyah (اتصال التطبيق) متاح"))
        assertTrue(msg.contains("EveryAyah (مدير التنزيل) غير متاح"))
    }

    @Test
    fun adviceReflectsWhetherEitherTransportCanReachEveryAyah() {
        assertTrue(QuranAudioLibrary.failureWithDiagnosis(3, probes).contains("إحدى طريقتَي التنزيل ما زالت تعمل"))
        val bothDead = probes.map { it.first to false }
        assertTrue(QuranAudioLibrary.failureWithDiagnosis(3, bothDead).contains("تعذّر الوصول إلى EveryAyah"))
        val bothAlive = probes.map { it.first to true }
        assertTrue(QuranAudioLibrary.failureWithDiagnosis(3, bothAlive).contains("أعد المحاولة لتكملة الآيات المتبقية"))
    }

    @Test
    fun emptyDiagnosticsRemainReadable() {
        assertTrue(QuranAudioLibrary.failureWithDiagnosis(1, emptyList()).contains("تعذّر ١ آية"))
    }

    @Test
    fun zeroFailuresRemainAValidMessage() {
        val msg = QuranAudioLibrary.failureWithDiagnosis(0, probes)
        assertEquals("اكتمل مع تعذّر ٠ آية", msg.substringBefore(" — حالة"))
    }
}
