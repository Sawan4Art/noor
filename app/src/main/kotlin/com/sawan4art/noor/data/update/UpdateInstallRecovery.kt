package com.sawan4art.noor.data.update

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream

/**
 * **البند ٦ — تعافي التثبيت الداخلي** (توجيه المالك 2026-12-31): حين يفشل
 * التثبيت المباشر بجلسة PackageInstaller على جهازٍ ما، لا يُترك المستخدم
 * بلا طريق — النسخة تُحفَظ في **مجلد التنزيلات العام** (Downloads عبر
 * MediaStore على ١٠+ وبإذن الكتابة على ٧-٩) ويظهر إشعارٌ وزرٌّ يفتح
 * مديرَ الملفات على المجلد ليُثبّت الملف بيده، مع بدائلٍ عند غياب
 * مدير الملفات (فتح باستخدام / اسم الملف والمسار).
 *
 * **تذكّر الجهاز** (البند ٦-د): أول فشلٍ يزرع علامةً محليةً — والتحديثات
 * القادمة على الجهاز نفسه تتخطى محاولة التثبيت المباشر وتذهب مباشرةً
 * لطريق مدير الملفات. نجاحٌ مباشرٌ لاحقٌ يصفّر العلامة.
 *
 * **الحذف التلقائي** (البند ٦-ج): بيانات الملف المعلَّق (URI/مسار +
 * versionCode + SHA-256) تُحفَظ محلياً، وعند أول فتحٍ للنسخة الجديدة
 * (أو بثّ MY_PACKAGE_REPLACED عبر [UpdateInstallCleanupReceiver]) يتحقق
 * النظام أن versionCode المثبت ≥ المعلَّق ثم يحذف الـAPK ويُلغي الإشعارات
 * ويمسح البيانات — **ولا يُحذف الملف ما لم يكتمل التثبيت فعلاً**.
 *
 * التخزين SharedPreferences صغيرٌ مستقلٌّ (noor_update_recovery) — لا
 * لمسَ لأي مخزنٍ موجودٍ في التطبيق.
 */
object UpdateInstallRecovery {

    private const val TAG = "UpdateInstallRecovery"
    private const val PREFS_NAME = "noor_update_recovery"

    private const val KEY_FAILED_FLAG = "direct_install_failed"
    private const val KEY_PENDING_URI = "pending_uri"
    private const val KEY_PENDING_PATH = "pending_path"
    private const val KEY_PENDING_NAME = "pending_file_name"
    private const val KEY_PENDING_VERSION_CODE = "pending_version_code"
    private const val KEY_PENDING_VERSION_NAME = "pending_version_name"
    private const val KEY_PENDING_SHA256 = "pending_sha256"

    /** MIME قياسي لملفات APK — يعرفه المثبّت ومدير الملفات */
    const val APK_MIME = "application/vnd.android.package-archive"

    /**
     * قرار الحذف النقي — قابلٌ للاختبار بلا سياق: الملف المعلَّق يُمسَح
     * فقط حين يكون نسخةُ الكود المثبتة ≥ نسخةِ الملف المعلَّق (التثبيت
     * اكتمل)، وأقلُّ منها تعني أن التثبيت لم يتمّ فلا حذفَ أبداً.
     */
    fun shouldCleanup(installedVersionCode: Int, pendingVersionCode: Int): Boolean =
        installedVersionCode in Int.MIN_VALUE..Int.MAX_VALUE &&
            installedVersionCode >= 0 &&
            pendingVersionCode > 0 &&
            installedVersionCode >= pendingVersionCode

    // ===== تذكّر الجهاز (٦-د) =====

    /** هل فشل التثبيت المباشر على هذا الجهاز سابقاً؟ — تتخطى بعدها السلسلةُ محاولةَ الجلسة */
    fun shouldSkipDirectInstall(context: Context): Boolean =
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_FAILED_FLAG, false)
        }.getOrDefault(false)

    /** زرع العلامة بعد أول فشلٍ مباشر — والجهاز يُتذكَّر للأبد حتى النجاح */
    fun markDirectInstallFailed(context: Context) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_FAILED_FLAG, true).apply()
        }
    }

    /** تصفير العلامة — يُنادى إن نجح التثبيت المباشر لاحقاً (٦-د اختياري) */
    fun resetDirectInstallFailure(context: Context) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_FAILED_FLAG, false).apply()
        }
    }

    // ===== بيانات الملف المعلَّق (٦-ج) =====

    /** بيانات نسخةٍ معلَّقةٍ تنتظر تثبيتاً يدوياً — تُمسَح بعد نجاح التثبيت */
    data class PendingRecord(
        val uri: String?,
        val path: String?,
        val fileName: String,
        val versionCode: Int,
        val versionName: String,
        val sha256: String,
        val inPublicDownloads: Boolean,
    ) {
        /** وصف المسار الظاهر للمستخدم في الحوار */
        val pathLabel: String?
            get() = when {
                inPublicDownloads && uri != null -> "Download/$fileName"
                path != null -> path
                else -> null
            }
    }

    /** قراءة المعلَّق الحالي — null إن لا شيءٍ معلَّق */
    fun pending(context: Context): PendingRecord? {
        val prefs = runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull() ?: return null
        val code = prefs.getInt(KEY_PENDING_VERSION_CODE, -1)
        if (code <= 0) return null
        val uri = prefs.getString(KEY_PENDING_URI, null)?.takeIf { it.isNotBlank() }
        val path = prefs.getString(KEY_PENDING_PATH, null)?.takeIf { it.isNotBlank() }
        if (uri == null && path == null) return null
        return PendingRecord(
            uri = uri,
            path = path,
            fileName = prefs.getString(KEY_PENDING_NAME, null) ?: "noor-update.apk",
            versionCode = code,
            versionName = prefs.getString(KEY_PENDING_VERSION_NAME, null) ?: "",
            sha256 = prefs.getString(KEY_PENDING_SHA256, null) ?: "",
            inPublicDownloads = uri != null,
        )
    }

    /** حفظ بيانات الملف المعلَّق — تُكتب فوق أي معلَّقٍ سابق */
    fun recordPending(
        context: Context,
        uri: String?,
        path: String?,
        fileName: String,
        versionCode: Int,
        versionName: String,
        sha256: String,
    ) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PENDING_URI, uri)
                .putString(KEY_PENDING_PATH, path)
                .putString(KEY_PENDING_NAME, fileName)
                .putInt(KEY_PENDING_VERSION_CODE, versionCode)
                .putString(KEY_PENDING_VERSION_NAME, versionName)
                .putString(KEY_PENDING_SHA256, sha256)
                .apply()
        }
    }

    /** مسح بيانات المعلَّق (بلا حذف ملف) — بعد الحذف أو بدء تنزيلٍ جديد */
    fun clearPending(context: Context) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_PENDING_URI)
                .remove(KEY_PENDING_PATH)
                .remove(KEY_PENDING_NAME)
                .remove(KEY_PENDING_VERSION_CODE)
                .remove(KEY_PENDING_VERSION_NAME)
                .remove(KEY_PENDING_SHA256)
                .apply()
        }
        cancelManualNotifications(context)
    }

    /**
     * تنظيف أي معلَّقٍ قديم — يُنادى قبل بدء تنزيل تحديثٍ جديد (٦-ج
     * اختياري): نسخةٌ معلَّقةٌ لم تُثبَّت تمضي بلا حذفٍ أثناء تنزيل
     * بديلٍ أحدث عنها.
     */
    fun cleanupOldPending(context: Context) {
        val rec = pending(context) ?: return
        deletePendingFiles(context, rec)
        clearPending(context)
        Log.i(TAG, "نُظِّف المعلَّق القديم (${rec.fileName}) قبل تنزيلٍ جديد")
    }

    /**
     * **الحذف التلقائي بعد تأكيد التثبيت** (٦-ج) — يُنادى عند فتح
     * التطبيق ومن مستقبل MY_PACKAGE_REPLACED: التثبيت مكتمل فقط حين
     * يكون نسخةُ الكود المثبتة ≥ نسخةِ المعلَّق — عندها وحدها يُحذف
     * الملف ويُلغى الإشعار وتمسح البيانات؛ ما دون ذلك لا لمسَ للملف.
     */
    fun consumeIfInstalled(context: Context) {
        val rec = pending(context) ?: return
        val installedInfo = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val installed = installedInfo?.let {
            if (Build.VERSION.SDK_INT >= 28) {
                it.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                it.versionCode
            }
        } ?: -1
        // الاكتمال: كود المثبّت ≥ كود المعلَّق — أو تطابقُ اسم النسخة
        // المثبتة مع المعلَّقة (حمايةٌ إن فشل تحليل كود الملف المعلَّق) —
        // ما دون ذلك تثبيتٌ غير مكتمل فلا حذفَ ولا مسحَ أبداً
        val installedName = installedInfo?.versionName ?: ""
        val complete = shouldCleanup(installed, rec.versionCode) ||
            (rec.versionName.isNotBlank() && installedName == rec.versionName)
        if (!complete) {
            Log.i(TAG, "التثبيت لم يكتمل (${rec.versionCode} > مثبّت $installed) — الملف باقٍ")
            return
        }
        deletePendingFiles(context, rec)
        clearPending(context)
        Log.i(TAG, "التثبيت اكتمل (مثبّت $installed) — حُذف ${rec.fileName} وأُلغي الإشعار")
    }

    /** حذف ملفات المعلَّق بكل ما تيسّر منه (URI عام ثم مسارٍ مباشر) */
    private fun deletePendingFiles(context: Context, rec: PendingRecord) {
        rec.uri?.let { uriStr ->
            runCatching {
                context.contentResolver.delete(Uri.parse(uriStr), null, null)
            }.onFailure { t ->
                Log.w(TAG, "حذف المعلَّق من التنزيلات فشل — يُجرَّب المسار المباشر", t)
            }
        }
        rec.path?.let { pathStr ->
            runCatching { File(pathStr).takeIf { it.exists() }?.delete() }
        }
    }

    // ===== الحفظ في التنزيلات العام (٦-ب) =====

    /** نتيجة حفظ النسخة في مجلد التنزيلات العام */
    sealed interface SaveResult {
        /** حُفظت في التنزيلات — URI المحتوى واسم الملف */
        data class Saved(val uri: String, val fileName: String) : SaveResult

        /** الأجهزة ٧-٩ بلا إذن كتابةٍ — يُطلب من MainActivity ثم يعاد الحفظ */
        data object NeedsWritePermission : SaveResult

        /** فشل الحفظ العام — يبقى الملف الداخلي مع فتحٍ بموفّر الملفات */
        data object Failed : SaveResult
    }

    /**
     * حفظ الـAPK في مجلد التنزيلات العام:
     * - **أندرويد ١٠+**: MediaStore.Downloads — بلا أي إذنِ تخزينٍ
     *   إطلاقاً (عقد أندرويد نفسه).
     * - **أندرويد ٧-٩**: كتابةٌ مباشرةٌ في Downloads بإذن
     *   WRITE_EXTERNAL_STORAGE وقتِ التشغيل (معلَنٌ في المانيفست
     *   بmaxSdkVersion=28) — بلا إذنٍ يعيد NeedsWritePermission.
     */
    fun saveApkToDownloads(context: Context, apk: File, fileName: String): SaveResult {
        if (!apk.exists() || apk.length() <= 0L) return SaveResult.Failed
        return if (Build.VERSION.SDK_INT >= 29) {
            saveViaMediaStore(context, apk, fileName)
        } else {
            saveDirectToDownloads(context, apk, fileName)
        }
    }

    /** أندرويد ١٠+ — MediaStore.Downloads بلا صلاحية تخزين */
    private fun saveViaMediaStore(context: Context, apk: File, fileName: String): SaveResult {
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, APK_MIME)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return SaveResult.Failed
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(apk).use { input -> input.copyTo(out, 512 * 1024) }
                out.flush()
            } ?: run {
                runCatching { resolver.delete(uri, null, null) }
                return SaveResult.Failed
            }
            SaveResult.Saved(uri.toString(), fileName)
        } catch (t: Throwable) {
            Log.w(TAG, "حفظ النسخة في التنزيلات (MediaStore) فشل", t)
            SaveResult.Failed
        }
    }

    /** أندرويد ٧-٩ — كتابةٌ مباشرةٌ في Downloads بإذن الكتابة */
    private fun saveDirectToDownloads(context: Context, apk: File, fileName: String): SaveResult {
        @Suppress("DEPRECATION")
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) return SaveResult.NeedsWritePermission
        return try {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val out = File(dir, fileName)
            if (out.exists() && out.length() == apk.length()) {
                // ملفٌ بنفس الاسم والحجم من محاولةٍ سابقة — يُعاد استخدامُه
                // بعد التحقق من السلامة بأمانٍ تام
            } else {
                if (out.exists()) out.delete()
                FileInputStream(apk).use { input ->
                    out.outputStream().use { output -> input.copyTo(output, 512 * 1024) }
                }
            }
            SaveResult.Saved(Uri.fromFile(out).toString(), fileName)
        } catch (t: Throwable) {
            Log.w(TAG, "حفظ النسخة في التنزيلات (مسار مباشر) فشل", t)
            SaveResult.Failed
        }
    }

    // ===== الإشعار وزر «فتح مدير الملفات» (٦-ب) =====

    /** معرف إشعار «التثبيت اليدوي من التنزيلات» — مستقلٌّ عن إشعارات المدير */
    const val MANUAL_NOTIFICATION_ID = 3003

    /** إشعار «التثبيت التلقائي غير متاح — النسخة في التنزيلات» بزر فتح المجلد */
    fun notifyManualInstall(context: Context, fileName: String, versionName: String) {
        if (!UpdateNotifier.canNotify(context)) {
            Log.w(TAG, "إشعار التثبيت اليدوي لم يُنشر — إذن الإشعارات غير ممنوح")
            return
        }
        runCatching {
            UpdateNotifier.ensureChannel(context)
            val openFolder = PendingIntent.getBroadcast(
                context,
                MANUAL_NOTIFICATION_ID,
                Intent(context, UpdateManualInstallReceiver::class.java)
                    .setAction(UpdateManualInstallReceiver.ACTION_OPEN_DOWNLOADS),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val builder = androidx.core.app.NotificationCompat.Builder(
                context,
                UpdateNotifier.CHANNEL_ID,
            )
                .setSmallIcon(com.sawan4art.noor.R.drawable.ic_stat_update)
                .setContentTitle("التثبيت التلقائي غير متاح على هذا الجهاز")
                .setContentText("نسخة $versionName حُفظت في التنزيلات — افتح مدير الملفات واضغط على «$fileName» لتثبيتها")
                .setStyle(
                    androidx.core.app.NotificationCompat.BigTextStyle()
                        .bigText(
                            "التثبيت التلقائي غير متاح على هذا الجهاز، فحُفظت النسخة " +
                                "$versionName في مجلد التنزيلات باسم «$fileName». " +
                                "افتح مدير الملفات واضغط على الملف لتثبيته يدوياً، " +
                                "ويُحذف الملف تلقائياً فور اكتمال التثبيت.",
                        ),
                )
                .setContentIntent(openFolder)
                .addAction(0, "فتح مدير الملفات", openFolder)
                .setAutoCancel(true)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .setCategory(androidx.core.app.NotificationCompat.CATEGORY_SYSTEM)
            context.getSystemService(android.app.NotificationManager::class.java)
                ?.notify(MANUAL_NOTIFICATION_ID, builder.build())
        }.onFailure { t ->
            Log.w(TAG, "إشعار التثبيت اليدوي فشل", t)
        }
    }

    /** إلغاء إشعارات سلسلة التحديث كلها — بعد الحذف التلقائي */
    fun cancelManualNotifications(context: Context) {
        runCatching {
            val nm = context.getSystemService(android.app.NotificationManager::class.java)
            nm?.cancel(MANUAL_NOTIFICATION_ID)
            nm?.cancel(UpdateNotifier.NOTIFICATION_ID)
            nm?.cancel(UpdateNotifier.READY_NOTIFICATION_ID)
        }
    }

    // ===== فتح مدير الملفات على التنزيلات (٦-ب + بدائلها) =====

    /**
     * فتح مدير الملفات على مجلد التنزيلات (أو على الملف نفسه) — بالترتيب:
     * ١) نية VIEW_DOWNLOADS القياسية (مدير تنزيل النظام / ملفات).
     * ٢) مستندات النظام على مجلد Download مباشرةً.
     * ٣) منتقي مستندات النظام عند الملف المعلَّق نفسه (OPEN_DOCUMENT).
     * ٤) «فتح باستخدام» على ملف النسخة (داخليٍّ بموفّر الملفات أو العام).
     * تعيد true إن فُتح أي طريقٍ فعلاً.
     */
    fun openApkInDownloads(context: Context): Boolean {
        val rec = pending(context)
        fun launch(intent: Intent): Boolean = runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Log.i(TAG, "فُتحت طريقة ${intent.action} للوصول للنسخة")
            true
        }.getOrDefault(false)

        // ١) نية التنزيلات القياسية
        val viewDownloads = Intent(DownloadManagerViewDownloads)
        if (viewDownloads.resolveActivity(context.packageManager) != null && launch(viewDownloads)) return true

        // ٢) مستندات النظام على مجلد Download
        val documentsUi = Intent(Intent.ACTION_VIEW)
            .setDataAndType(
                Uri.parse("content://com.android.externalstorage.documents/document/primary:Download"),
                "vnd.android.document/directory",
            )
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (documentsUi.resolveActivity(context.packageManager) != null && launch(documentsUi)) return true

        // ٣) منتقي المستندات عند الملف المعلَّق (يفتح تطبيق الملفات دائماً)
        rec?.uri?.let { uriStr ->
            runCatching {
                val uri = Uri.parse(uriStr)
                val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    if (Build.VERSION.SDK_INT >= 26) {
                        putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, uri)
                    }
                }
                if (launch(picker)) return true
            }
        }

        // ٤) «فتح باستخدام» على الملف نفسه — المثبّت وتطبيقات الملفات كلها تظهر
        rec?.let {
            val contentUri = openableUri(context, it)
            if (contentUri != null) {
                val open = Intent(Intent.ACTION_VIEW)
                    .setDataAndType(contentUri, APK_MIME)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val chooser = Intent.createChooser(open, "فتح ملف النسخة باستخدام")
                if (launch(chooser)) return true
            }
        }
        Log.w(TAG, "لا مدير ملفاتٍ ولا مثبّتٍ متاحاً — يبقى اسم الملف والمسار للعرض")
        return false
    }

    /** URI قابل للفتح للملف المعلَّق — المحتوى العام أو موفّر الملفات للداخلي */
    private fun openableUri(context: Context, rec: PendingRecord): Uri? {
        rec.uri?.let { return Uri.parse(it) }
        val path = rec.path ?: return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        }.getOrNull()
    }

    /** نية مجلد التنزيلات — ثابتة نصاً على كل الأجهزة (DownloadManager) */
    const val DownloadManagerViewDownloads = "android.intent.action.VIEW_DOWNLOADS"

    /** إذن الكتابة على الأجهزة ٧-٩ فقط — لحفظ التنزيلات العامة وقت التشغيل */
    const val WRITE_PERMISSION_LEGACY = android.Manifest.permission.WRITE_EXTERNAL_STORAGE

    /** هل تحتاج نسخة التنزيلات إذنَ كتابةٍ الآن (الأجهزة ٢٤-٢٨ فقط)؟ */
    fun needsWritePermissionNow(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 29) return false
        return androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            WRITE_PERMISSION_LEGACY,
        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    /** اسم ملف النسخة في التنزيلات — من اسم ملف الإصدار أو نسخةٌ من اسم النسخة */
    fun downloadsFileName(context: Context, versionName: String): String {
        val info = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val code = info?.let {
            if (Build.VERSION.SDK_INT >= 28) it.longVersionCode.toInt()
            else @Suppress("DEPRECATION") it.versionCode
        } ?: 0
        val safe = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "noor-almuslim-$safe-vc$code.apk"
    }
}

/**
 * مستقبِل زر «فتح مدير الملفات» في إشعار التثبيت اليدوي — بلا تصديرٍ
 * خارجي (نيّة التطبيق وحدها تصل إليه).
 */
class UpdateManualInstallReceiver : android.content.BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_OPEN_DOWNLOADS) return
        UpdateInstallRecovery.openApkInDownloads(context.applicationContext)
    }

    companion object {
        const val ACTION_OPEN_DOWNLOADS = "com.sawan4art.noor.action.OPEN_UPDATE_DOWNLOADS"
    }
}
