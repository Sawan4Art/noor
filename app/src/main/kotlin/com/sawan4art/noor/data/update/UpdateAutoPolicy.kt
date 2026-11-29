package com.sawan4art.noor.data.update

/**
 * سياسة التنزيل التلقائي — دالةٌ نقيةٌ تُختبر آلياً (v1.89 بلاغ المالك:
 * «اضف في قسم التحديثات ميزه التحديث التلقائى واضف امكانيه اختيار
 * تنزيل التحديث التلقائي على وايفاي فقط او على اي شبكه»).
 *
 * شروط التنزيل الصامت كلها معاً:
 * - الميزة مفعّلة من إعدادات قسم التحديثات.
 * - شبكة الوضع الحالي تناسب الاختيار: «وايفاي فقط» تعني شبكةً غير
 *   محسوبة (Wi-Fi) و«أي شبكة» تعني حتى بيانات المحمول.
 * - لا تنزيلٌ جارٍ ولا ملفٌ جاهز سلفاً لنفس النسخة.
 * - إذن «التثبيت من هذا المصدر» ممنوح سلفاً — وإلا فالتنزيل الصامت
 *   يكتمل ثم يعجز التثبيت؛ فالأجدر ترك الطلب اليدوي يمنحه أولاً.
 */
object UpdateAutoPolicy {

    fun shouldDownload(
        autoEnabled: Boolean,
        wifiOnly: Boolean,
        networkUnmetered: Boolean,
        downloadIdle: Boolean,
        canInstall: Boolean,
    ): Boolean =
        autoEnabled && downloadIdle && canInstall && (!wifiOnly || networkUnmetered)
}
