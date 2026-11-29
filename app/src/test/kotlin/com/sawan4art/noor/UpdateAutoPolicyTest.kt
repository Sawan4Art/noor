package com.sawan4art.noor

import com.sawan4art.noor.data.update.UpdateAutoPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** اختبار سياسة التنزيل التلقائي — v1.89 (كل الشروط معاً لا بعضها) */
class UpdateAutoPolicyTest {

    @Test fun `مفعّل ووايفاي فقط وشبكة غير محسوبة ووضعٌ خالٍ وإذن جاهز — ينزل`() {
        assertTrue(
            UpdateAutoPolicy.shouldDownload(
                autoEnabled = true, wifiOnly = true, networkUnmetered = true,
                downloadIdle = true, canInstall = true,
            )
        )
    }

    @Test fun `وايفاي فقط على بيانات محمول — لا ينزل`() {
        assertFalse(
            UpdateAutoPolicy.shouldDownload(
                autoEnabled = true, wifiOnly = true, networkUnmetered = false,
                downloadIdle = true, canInstall = true,
            )
        )
    }

    @Test fun `أي شبكة حتى على بيانات محمول — ينزل`() {
        assertTrue(
            UpdateAutoPolicy.shouldDownload(
                autoEnabled = true, wifiOnly = false, networkUnmetered = false,
                downloadIdle = true, canInstall = true,
            )
        )
    }

    @Test fun `الميزة معطلة — لا ينزل أبداً`() {
        assertFalse(
            UpdateAutoPolicy.shouldDownload(
                autoEnabled = false, wifiOnly = false, networkUnmetered = true,
                downloadIdle = true, canInstall = true,
            )
        )
    }

    @Test fun `تنزيل جارٍ أو ملف جاهز — لا يبدأ ثانية`() {
        assertFalse(
            UpdateAutoPolicy.shouldDownload(
                autoEnabled = true, wifiOnly = true, networkUnmetered = true,
                downloadIdle = false, canInstall = true,
            )
        )
    }

    @Test fun `بلا إذن التثبيت — لا تنزيل صامت`() {
        assertFalse(
            UpdateAutoPolicy.shouldDownload(
                autoEnabled = true, wifiOnly = true, networkUnmetered = true,
                downloadIdle = true, canInstall = false,
            )
        )
    }
}
