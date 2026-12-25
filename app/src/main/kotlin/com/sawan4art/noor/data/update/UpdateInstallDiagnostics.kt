package com.sawan4art.noor.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.sawan4art.noor.util.CrashLog

/**
 * **v2.4.0 — شاشة/رسالة تشخيص ذكية حسب الشركة المصنّعة** (حزمة
 * التثبيت بلاغ المالك: «تحسين آلية التثبيت والتحديث لحل مشاكل الرفض
 * الصامت/تعارض الحزمة على أجهزة شاومي/أوبو/هواوي وبعض الأجهزة
 * الأخرى»).
 *
 * كل رسالة رفضٍ من نظام التثبيت تُترجَم إلى خطواتٍ عربيةٍ عمليةٍ
 * تحمل اسم الشركة نفسها، مع زرٍّ يفتح صفحة الإعدادات المناسبة
 * (الأمان/خيارات المطوّر/تفاصيل التطبيق) وزرّ إلغاء التثبيت عند
 * التعارض — بلا أي تثبيتٍ صامتٍ وبلا أي حذفٍ تلقائيٍّ أبداً.
 */
object UpdateInstallDiagnostics {

    private const val TAG = "UpdateInstallDiag"

    /** وجهة الإعدادات المطلوبة بعد رسالة التشخيص */
    enum class SettingsTarget { NONE, SECURITY, DEVELOPMENT, APP_DETAILS, UNINSTALL_SELF }

    /** بطاقة تشخيص جاهزة العرض في الواجهة */
    data class Diag(
        val title: String,
        val steps: List<String>,
        val target: SettingsTarget,
        val targetLabel: String,
    )

    // ================= كشف الشركة =================

    /** مفتاح عائلة الشركة الحالية — للسجل وللاختبار */
    fun manufacturerKey(): String = runCatching {
        Build.MANUFACTURER.orEmpty().lowercase().trim()
    }.getOrDefault("")

    /** شاومي بأسواقها: شاومي/ريدمي/بوكو */
    fun isXiaomiFamily(): Boolean = manufacturerKey() in setOf("xiaomi", "redmi", "poco")

    /** أوبو بأسواقها: أوبو/ريلمي (ColorOS) */
    fun isOppoFamily(): Boolean = manufacturerKey() in setOf("oppo", "realme")

    /** هواوي بأسواقها: هواوي/هونر (EMUI/HarmonyOS) */
    fun isHuaweiFamily(): Boolean = manufacturerKey() in setOf("huawei", "honor")

    // ================= بطاقات التشخيص =================

    /**
     * التشخيص المناسب لحالة فشلٍ من نظام التثبيت — يُبنى من كود
     * [status] القادم في بث النتيجة واسم الحزمة الأخرى إن وُجدت.
     */
    fun diagFor(status: Int, otherPackage: String): Diag? = when (status) {
        PackageInstaller.STATUS_FAILURE_BLOCKED -> blockedDiag()
        PackageInstaller.STATUS_FAILURE_CONFLICT -> conflictDiag(otherPackage)
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> Diag(
            title = "النسخة غير متوافقة مع هذا الجهاز",
            steps = listOf(
                "النسخة المبنية لا تناسب نسخة أندرويد على الجهاز (نحتاج أندرويد 7 فما فوق)",
                "تأكد أنك نزّلت الملف من قسم التحديثات داخل التطبيق لا من مصدرٍ آخر",
                "لو استمر الرفض بعد تحديث النظام أبلغنا بنسخة أندرويد عندك",
            ),
            target = SettingsTarget.NONE,
            targetLabel = "",
        )
        PackageInstaller.STATUS_FAILURE_STORAGE -> Diag(
            title = "المساحة غير كافية للتثبيت",
            steps = listOf(
                "التثبيت يحتاج مساحةً حرةً إضافيةً فوق حجم النسخة نفسها (٢٢٢ ميجابايت)",
                "الإعدادات ثم التخزين ثم نظّف الملفات غير الضرورية أو ناقل الملفات الكبيرة",
                "الأفضل توفر ٣ جيجابايت حرةً ثم أعد «تحديث الآن»",
            ),
            target = SettingsTarget.NONE,
            targetLabel = "",
        )
        PackageInstaller.STATUS_FAILURE_INVALID -> Diag(
            title = "ملف النسخة غير صالح",
            steps = listOf(
                "الملف وصل تالفًا أو ناقصًا رغم فحص البصمة — نادر لكنه يحدث",
                "اضغط «تحديث الآن» لتنزيلٍ جديد من الصفر وسيمحى القديم تلقائياً",
            ),
            target = SettingsTarget.NONE,
            targetLabel = "",
        )
        else -> null
    }

    /** رفضٌ من مُثبِّت الشركة أو Play Protect — خطوات كل عائلة */
    fun blockedDiag(): Diag = when {
        isXiaomiFamily() -> Diag(
            title = "خطوات شاومي / ريدمي / بوكو (MIUI/HyperOS)",
            steps = listOf(
                "١) الإعدادات ثم التطبيقات ثم إدارة التطبيقات ثم نور المسلم ثم «تثبيت تطبيقات غير معروفة» ثم اسمح «لهذا المصدر فقط»",
                "٢) لو رفض بالصمت: إعدادات إضافية ثم خيارات المطوّر ثم عطّل «تحسين MIUI» مؤقتًا ثم أعد المحاولة",
                "٣) تطبيق «الأمان» أو Play Protect: افتح متجر Play ثم الصورة الشخصية ثم Play Protect ثم الإعدادات ثم عطّل «فحص التطبيقات» مؤقتًا",
                "٤) أعد «تحديث الآن» واضغط «تثبيت» في نافذة النظام بيده",
            ),
            target = SettingsTarget.APP_DETAILS,
            targetLabel = "فتح صفحة التطبيق",
        )
        isOppoFamily() -> Diag(
            title = "خطوات أوبو / ريلمي (ColorOS)",
            steps = listOf(
                "١) الإعدادات ثم الأمان والخصوصية ثم «تثبيت تطبيقات من مصادر غير رسمية» ثم اسمح لنور المسلم",
                "٢) مدير الأمان (Security/iManager) ثم «حماية التثبيت» أو «الفحص الأمني» ثم أوقف الفحص مؤقتًا",
                "٣) أعد «تحديث الآن» واضغط «تثبيت» في نافذة النظام بيده",
            ),
            target = SettingsTarget.SECURITY,
            targetLabel = "فتح إعدادات الأمان",
        )
        isHuaweiFamily() -> Diag(
            title = "خطوات هواوي / هونر (EMUI/HarmonyOS)",
            steps = listOf(
                "١) الإعدادات ثم الأمان ثم المزيد من الإعدادات الأمنية ثم «تثبيت التطبيقات من مصادر خارجية» ثم اسمح لنور المسلم",
                "٢) لو فُعّل «الوضع الأمني المحسّن» أوقفه مؤقتًا ثم أعد المحاولة",
                "٣) AppGallery/Play Protect قد يعترض: تابع التثبيت رغم التحذير بضغط «تثبيت بالرغم من ذلك»",
            ),
            target = SettingsTarget.SECURITY,
            targetLabel = "فتح إعدادات الأمان",
        )
        else -> Diag(
            title = "النظام منع التثبيت",
            steps = listOf(
                "١) الإعدادات ثم التطبيقات ثم نور المسلم ثم «تثبيت تطبيقات غير معروفة» ثم اسمح",
                "٢) متجر Play ثم Play Protect ثم الإعدادات ثم عطّل الفحص مؤقتًا إن ظهر تحذير",
                "٣) أعد «تحديث الآن» وأكمل التثبيت من نافذة النظام",
            ),
            target = SettingsTarget.APP_DETAILS,
            targetLabel = "فتح صفحة التطبيق",
        )
    }

    /**
     * تعارض حزمة (STATUS_FAILURE_CONFLICT) — احتمالاته الثلاثة كما
     * يطلب المالك: versionCode أقل أو أعلى/توقيعٌ مختلف/بقايا نسخةٍ
     * قديمةٍ مثل ١٫١٠١ — والحل المفصَح: إلغاء تثبيتٍ واحدٍ ثم التثبيت.
     */
    fun conflictDiag(otherPackage: String): Diag {
        val otherNote = if (otherPackage.isNotBlank()) {
            " (الحزمة المتعارضة: $otherPackage)"
        } else ""
        return Diag(
            title = "تعارض مع نسخةٍ مثبّتة على الجهاز$otherNote",
            steps = listOf(
                "أ) عندك نسخةٌ أحدثُ رقمًا من هذا الملف (مثلًا تحديثٌ تجريبي) — أو ملفٌ قديمٌ رقمه أقل من المثبّت",
                "ب) أو نسخةٌ مثبّتةٌ بتوقيعٍ مختلف (نسخة قديمة من سنة ١٫١٠١ وما قبلها بمنشئٍ آخر)",
                "ج) الحل مرةً واحدة: أزل نور المسلم من الجهاز ثم اضغط «تحديث الآن» فيثبّت النسخة الجديدة سليمة",
                "مهم: إزالة النسخة تمسح إعداداتها المحلية — احفظ ما تريد (علاماتك محفوظة على السحابة إن فُعّلت) قبل الإزالة",
            ),
            target = SettingsTarget.UNINSTALL_SELF,
            targetLabel = "إلغاء تثبيت النسخة الحالية",
        )
    }

    // ================= فتح الإعدادات =================

    /**
     * فتح وجهة الإعدادات — أعلام النوافذ الجديدة، وفشلُ الفتح يُسجَّل
     * ويعود false كي تعرض الواجهة الخطوات يدوياً فقط.
     */
    fun openSettings(context: Context, target: SettingsTarget): Boolean {
        val intent: Intent = when (target) {
            SettingsTarget.SECURITY -> Intent(Settings.ACTION_SECURITY_SETTINGS)
            SettingsTarget.DEVELOPMENT -> Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            SettingsTarget.APP_DETAILS -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:" + context.packageName))
            SettingsTarget.UNINSTALL_SELF -> Intent(Intent.ACTION_DELETE)
                .setData(Uri.parse("package:" + context.packageName))
            SettingsTarget.NONE -> return false
        }
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Log.i(TAG, "فتح إعدادات التشخيص: $target")
            true
        }.getOrElse { t ->
            Log.w(TAG, "فتح إعدادات التشخيص فشل: $target", t)
            CrashLog.breadcrumb("UpdateDiag: فتح $target فشل: ${t.javaClass.simpleName}")
            false
        }
    }
}
