package com.sawan4art.noor.data.update

import java.util.Locale

/** ملخص إصدار مستخرج من واجهة GitHub — طبقة نقية قابلة للاختبار بلا JSON */
data class ReleaseSummary(
    val tag: String,
    val title: String,
    val body: String,
    val isPrerelease: Boolean,
    val releaseUrl: String,
    val publishedAt: String,
    val apkName: String?,
    val apkUrl: String?,
    val apkSizeBytes: Long,
)

/**
 * جزءٌ واحد من نسخة التحديث — v1.86 (بلاغ المالك: «تحميل التحديث بقا
 * بطئ شويه»): النسخة مقتطعةٌ على GitHub Pages (سحابة Fastly أسرع من
 * raw للملفات الثنائية الكبيرة) مع مرآةٍ على raw — كل جزءٍ يُجرَّب
 * على أساسه ثم مرآته، والاستئناف لكل جزءٍ مستقلٌّ ففشلٌ جزئيّ يعاد
 * لجزءٍ صغيرٍ لا للنسخة كلها.
 */
data class UpdatePart(
    /** الرابط الأساسي — Pages (Fastly) */
    val url: String,
    /** المرآة الاحتياطية — raw.githubusercontent */
    val mirror: String,
    /** حجم الجزء بالبايت — الاكتمال يُحكم به */
    val bytes: Long,
)

/** بيانات تحديث متاح — ما تظهره الواجهة وتحتاجه سلسلة التنزيل/التثبيت */
data class UpdateInfo(
    val tag: String,
    val versionName: String,
    val title: String,
    val body: String,
    val apkName: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val releaseUrl: String,
    val publishedAt: String,
    /** أجزاء النسخة المقتطعة — إن حضرت يُنزَّل بها لا بأصلٍ واحد */
    val parts: List<UpdatePart> = emptyList(),
    /** بصمة SHA-256 للنسخة الكاملة — تُتحقق قبل فتح المثبّت */
    val sha256: String = "",
) {
    /** نص الحجم: «7.1 م.ب» */
    val sizeText: String
        get() {
            val mb = apkSizeBytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) String.format(Locale.US, "%.1f م.ب", mb)
            else String.format(Locale.US, "%.0f ك.ب", apkSizeBytes / 1024.0)
        }
}

/** حالة نظام التحديث — تُجمع من الواجهة (الحوار + بطاقة الإعدادات)
 *
 * alpha48: حالتا «جارٍ التنزيل» و«جاهز للتثبيت» عادتا — التحديث من
 * جوّه التطبيق تاني (توجيه المالك: «التحديث بقا يفتح المتصفح انا
 * مش عايز كده») بحالتها الجديدة في DownloadState.
 */
sealed interface UpdateUiState {
    /** بلا فحص جارٍ ولا تحديث معروض */
    data object Idle : UpdateUiState

    /** جارٍ سؤال GitHub */
    data object Checking : UpdateUiState

    /** تحديث جديد متاح — «ما الجديد» جاهز للعرض */
    data class Available(val info: UpdateInfo) : UpdateUiState

    /** فشل (شبكة) — مع ما يمكن إعادة المحاولة عليه */
    data class Failed(val message: String, val info: UpdateInfo?) : UpdateUiState

    /** فحص انتهى ولا يوجد أحدث — تظهر في الإعدادات فقط */
    data class UpToDate(val currentVersion: String) : UpdateUiState
}

/**
 * حالة تنزيل التحديث داخل التطبيق (alpha48 — عودة التحديث من جوّه
 * التطبيق بتوجيه المالك بدل فتح المتصفح).
 */
sealed interface DownloadState {

    /** لا تنزيل جارٍ */
    data object Idle : DownloadState

    /** التطبيق بلا حق «التثبيت من هذا المصدر» — يُفتح بيان الإذن ثم يعيد المستخدم الضغط */
    data object NeedsPermission : DownloadState

    /** جارٍ التنزيل من جوّه التطبيق مباشرةً — بالنسبة المئوية (alpha53) */
    data class Running(val percent: Int) : DownloadState

    /** اكتمل التنزيل — الملف جاهزٌ في ملفات التطبيق ويُفتح التثبيت به */
    data object Done : DownloadState

    // **v2.4.0 — حالات جلسة التثبيت (PackageInstaller)** — حزمة
    // التثبيت: كل STATUS_* له حالته ورسالته العربية واضحةً

    /** الجلسة سُلّمت للنظام — بانتظار تأكيد المستخدم من نافذة النظام */
    data object Installing : DownloadState

    /** فشل التثبيت — برسالة عربيةٍ وتشخيص الشركة المصنّعة إن وُجد */
    data class InstallFailed(
        val message: String,
        /** خطوات جهازك بالاسم الحقيقي للشركة (شاومي/أوبو/هواوي…) */
        val diag: UpdateInstallDiagnostics.Diag? = null,
        /** تعارض حزمة — تعرض الواجهة زر إلغاء التثبيت مرةً واحدة */
        val conflict: Boolean = false,
    ) : DownloadState

    /** ثُبّت بنجاح — حتى إعادة الفتح التالية تختفي الحالة */
    data object Installed : DownloadState

    /**
     * **البند ٦ — التثبيت اليدوي من التنزيلات**: التثبيت المباشر فشل
     * (أو تخطّاه الجهازُ المُتذكَّر)، فحُفظت النسخة في مجلد التنزيلات
     * العام ويُفتح مديرُ الملفات عليها — أو بقيت داخلياً مع «فتح
     * باستخدام» حين يتعذر الحفظ العام.
     */
    data class ManualInstall(
        /** اسم الملف الظاهر (في التنزيلات أو الداخلي) */
        val fileName: String,
        /** رقم النسخة المعروضة */
        val versionName: String,
        /** وصف المسار الظاهر — Download/… أو المسار الداخلي الكامل */
        val pathLabel: String?,
        /** true = النسخة في التنزيلات العامة (زر «فتح مدير الملفات») */
        val inPublicDownloads: Boolean,
        /** true = تنتظر إذن الكتابة على الأجهزة ٧-٩ قبل الحفظ العام */
        val needsWritePermission: Boolean = false,
    ) : DownloadState

    /** فشل التنزيل (شبكة/مساحة) — بإعادة المحاولة من الزر نفسه */
    data class Failed(val message: String) : DownloadState
}
