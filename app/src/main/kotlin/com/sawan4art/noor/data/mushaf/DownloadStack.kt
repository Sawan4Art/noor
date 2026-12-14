package com.sawan4art.noor.data.mushaf

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * **طريق الاتصال نفسه الذي تعمل به التحديثات على شبكة المالك** —
 * v1.93 (بلاغ المالك: «مشكله الاربع اصوات لسه مفيش ايه واحده بتتحمل
 * منهم الاربعه يعم جرب تشغلهم بنفس الطريقه اللي البقاي شغال بيهم انا
 * بجد عايزهم يشتغلوا»): تشريح جهاز المالك أثبت أن كل ما يعمل على
 * شبكته (تنزيل التحديثات من sawan4art.github.io في كل إصدار) يمرّ
 * **بمدير تنزيل النظام DownloadManager** بينما الآيات كانت تمرّ بمخّ
 * الاتصال داخل التطبيق HttpURLConnection فحجبتها شبكته — فصار لكل
 * محاولةٍ طريقان: مخّ التطبيق أولاً ثم **مدير النظام** فوراً عند
 * الفشل، على كل مصدرٍ من المصادر بلا استثناء.
 *
 * مدير النظام يعرض إشعار اكتمال التنزيل (لا نستخدم VISIBILITY_HIDDEN
 * لأنها تتطلب صلاحية نظام خاصة لا يملكها التطبيق العادي)، ثم يُحذف
 * سجلُه بعد نسخ البايتات إلى ملف الآية فلا يبقى ملفٌ عام.
 */
object DownloadStack {

    /** نوع الملف المطلوب التحقق منه بعد تنزيل مدير النظام. */
    enum class FileType { MP3, ZIP }

    /** مهلة انتظار مدير النظام للآية الصغيرة — ٩٠ ثانيةً كافيةٌ للـ٢٠٠ك.ب */
    private const val WAIT_MS = 90_000L
    private const val POLL_MS = 350L

    /**
     * تنزيل ملفٍ واحدٍ بمدير النظام — true عند نجاح النسخ للملف الهدف.
     * بإشعار اكتمال واضح؛ لا يعتمد على صلاحية DOWNLOAD_WITHOUT_NOTIFICATION.
     */
    fun fetchViaManager(
        context: Context,
        url: String,
        target: File,
        waitTimeoutMs: Long = WAIT_MS,
        fileType: FileType = FileType.MP3,
    ): Boolean = runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: return@runCatching false
        val name = "${target.name}.${System.currentTimeMillis()}.part"
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Noor")
            // إشعار عند الاكتمال؛ VISIBILITY_HIDDEN يسبب SecurityException بلا صلاحية نظام
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setVisibleInDownloadsUi(false)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                "ayah_parts/$name",
            )
            // هوية متصفحٍ عادية — بعض الفلاتر تردّ على الهوية الغريبة
            .addRequestHeader("User-Agent", userAgent())
            .addRequestHeader("Accept", "audio/mpeg,audio/*;q=0.9,*/*;q=0.8")
            .addRequestHeader("Referer", "https://everyayah.com/")
        val id = dm.enqueue(request)
        if (id < 0L) return@runCatching false
        val query = DownloadManager.Query().setFilterById(id)
        val deadline = System.currentTimeMillis() + waitTimeoutMs.coerceAtLeast(1_000L)
        var ok = false
        var terminal = false
        var lastStatus = -1
        try {
            while (System.currentTimeMillis() < deadline) {
                Thread.sleep(POLL_MS)
                dm.query(query)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        if (statusCol >= 0) {
                            when (cursor.getInt(statusCol)) {
                                DownloadManager.STATUS_SUCCESSFUL -> {
                                    ok = copyFromManager(context, dm, id, target, fileType)
                                    terminal = true
                                    return@use
                                }
                                DownloadManager.STATUS_FAILED -> {
                                    // COLUMN_REASON هو كود الخطأ من طبقة النظام نفسها.
                                    val reasonCol = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                                    lastStatus = if (reasonCol >= 0) cursor.getInt(reasonCol) else -1
                                    terminal = true
                                    return@use
                                }
                            }
                        }
                    }
                }
                if (ok || terminal) break
            }
        } finally {
            // لا نترك طلبات معلقة حتى لو انقطع الخيط أو حدث استثناء.
            runCatching { dm.remove(id) }
        }
        if (!ok) {
            // v1.103 — تسجيل الفشل بالرابط الكامل وكود سبب النظام
            com.sawan4art.noor.util.CrashLog.breadcrumb(
                "مدير النظام ✗ (سبب $lastStatus) $url",
            )
        }
        ok
    }.getOrDefault(false)

    /** نسخ البايتات من سجل مدير النظام إلى ملف الآية (حكم النجاح من الحجم) */
    private fun copyFromManager(
        context: Context,
        dm: DownloadManager,
        id: Long,
        target: File,
        fileType: FileType,
    ): Boolean = runCatching {
        dm.openDownloadedFile(id).use { parcel ->
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.${System.nanoTime()}.dmpart")
            try {
                parcel.fileDescriptor.let { pfd ->
                    java.io.FileInputStream(pfd).use { input ->
                        tmp.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                // فحص نوع المحتوى قبل اعتماد الملف النهائي.
                val valid = when (fileType) {
                    FileType.MP3 -> QuranAudioLibrary.isAudioFile(tmp)
                    FileType.ZIP -> isZipFile(tmp)
                }
                if (!valid) {
                    tmp.delete()
                    return false
                }
                QuranAudioLibrary.finalizeDownloadFile(tmp, target)
            } catch (t: Throwable) {
                tmp.delete()
                throw t
            }
        }
    }.getOrDefault(false)

    /** تحقق سريع من توقيع ZIP قبل اعتماد أرشيف السورة. */
    internal fun isZipFile(file: File): Boolean = runCatching {
        if (!file.isFile || file.length() < 4L) return@runCatching false
        java.io.FileInputStream(file).use { input ->
            val signature = ByteArray(4)
            if (input.read(signature) != 4) return@use false
            signature[0] == 0x50.toByte() &&
                signature[1] == 0x4B.toByte() &&
                (
                    (signature[2] == 0x03.toByte() && signature[3] == 0x04.toByte()) ||
                    (signature[2] == 0x05.toByte() && signature[3] == 0x06.toByte())
                )
        }
    }.getOrDefault(false)

    /** هوية الاتصال — متصفحٌ عاديٌّ بلغة أندرويد تمرّ من الفلاتر */
    fun userAgent(): String =
        "Mozilla/5.0 (Linux; Android 11; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/120.0.0.0 Mobile Safari/537.36"

    /**
     * فحص حيّة مصدرٍ — GET خفيف (أول ٤ كيلوبايت فقط) لمساحة سرعة الشبكة
     * ويرجع كود الرد أو رسالة العطل — للفحص من صفحة الأصوات (v1.93).
     */
    fun probe(context: Context, url: String): String {
        val appResult = runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("User-Agent", userAgent())
                setRequestProperty("Accept", "audio/mpeg,audio/*;q=0.9,*/*;q=0.8")
                setRequestProperty("Referer", "https://everyayah.com/")
            }
            try {
                conn.connect()
                val code = conn.responseCode
                if (code !in 200..299) {
                    "تطبيق: ✗ كود $code"
                } else {
                    val contentType = (conn.contentType ?: "").lowercase()
                    if (contentType.contains("text/") || contentType.contains("application/json")) {
                        "تطبيق: ✗ رد غير صوتي ($contentType)"
                    } else {
                        val validPrefix = conn.inputStream.use { input ->
                            val prefix = ByteArray(4096)
                            val count = input.read(prefix)
                            count >= 3 && (
                                (prefix[0] == 0x49.toByte() && prefix[1] == 0x44.toByte() && prefix[2] == 0x33.toByte()) ||
                                    (prefix[0] == 0xFF.toByte() && (prefix[1].toInt() and 0xE0) == 0xE0)
                                )
                        }
                        if (validPrefix) "تطبيق: ✓" else "تطبيق: ✗ محتوى غير صوتي"
                    }
                }
            } finally {
                conn.disconnect()
            }
        }.getOrElse { "تطبيق: ✗ ${it.javaClass.simpleName}" }
        val managerOk = runCatching {
            val tmp = File.createTempFile("probe", ".probe", context.cacheDir)
            try {
                fetchViaManager(context, url, tmp, waitTimeoutMs = 20_000L)
            } finally {
                tmp.delete()
            }
        }.getOrDefault(false)
        return "$appResult — النظام: ${if (managerOk) "✓" else "✗"}"
    }
}
