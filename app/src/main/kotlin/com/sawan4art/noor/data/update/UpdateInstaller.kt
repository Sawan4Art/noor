package com.sawan4art.noor.data.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.sawan4art.noor.util.CrashLog
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * ناقل التحديث الداخلي — تحديث من جوّه التطبيق بلا متصفح وبلا مدير
 * تنزيل النظام (alpha53 بتوجيه المالك: «عالج مشكله فحص جوجل بان التطبيق
 * قد يكون ضار بدون ما نعمل حركه تحميل التحديث من المتصفح»).
 *
 * alpha48 كانت تنزّل بمدير تنزيل النظام (DownloadManager) — ومدير
 * التنزيل يسجّل ملف الـ APK في قائمة تنزيلات النظام التي يجتاحها فاحص
 * جوجل فيعلّم الملف وهو ينزل وقد يصفه «قد يكون التطبيق ضار» قبل أن
 * يصل المستخدم للتثبيت أصلاً. الطريق الجديد: التنزيل باتصال التطبيق
 * المباشر (HTTPS قياسي) داخل مسار ملفات التطبيق الخاص مباشرةً — لا
 * أثر للملف في أي قائمة عامة يرصدها الفاحص، ومنه يُفتح مثبّت أندرويد
 * الرسمي عبر موفّر الملفات كما كان: لا تثبيت صامت ولا كود مبتكر،
 * والمستخدم يرى حوار التثبيت الذي يعرفه ويضغط «تثبيت» بيده.
 *
 * **alpha61 — بلاغ المالك: «تحميل التحديث صار بطيء»**: النسخة تُنزَّل
 * من جت هب دفعةً واحدةً على اتصالٍ واحد، وقطعُ الاتصال وسط الطريق
 * كان يعيد النزيل من الصفر. فالآن:
 * - **تنزيل متوازٍ بالتقطيع**: النسخ الأكبر من حدٍّ معين تُقسَّم أربعة
 *   قطعٍ تنزّل في وقتٍ واحد (كلٌّ على اتصاله) فتتضاعف السرعة على
 *   الروابط البطيئة، ثم تُلَمّ القطع بترتيبها في ملفٍّ واحد.
 * - **استئناف حقيقي**: كل قطعةٍ تُكتب ملفاً مستقلاً، وفشلُ اتصالٍ
 *   يعيد المحاولة من حيث توقف (طلب Range) لا من الصفر — وضغطة
 *   «تحديث الآن» التالية تكمل ما تبقى كذلك.
 * - **متابعة التحويلات**: روابط جت هب تحوّل (٣٠٢) إلى مخزن الأصول —
 *   التحويلات تُتابَع يدوياً (حتى ٥) مع حمل الطلب نفسه فلا يضيع Range.
 *
 * [UpdateDownloadPlan] الوحدة النقية للتقطيع — مختبرةٌ آلياً بلا شبكة.
 */
object UpdateInstaller {

    private const val TAG = "UpdateInstaller"
    private const val APK_DIR = "updates"
    private const val APK_FILE = "noor-update.apk"
    private const val PART_FILE = "noor-update.apk.part"
    private const val APK_MIME = "application/vnd.android.package-archive"

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000

    /** حد التنزيل المتوازي — الأصغر من هذا ينزل باتصالٍ واحد أهدأ */
    internal const val PARALLEL_MIN_BYTES = 8L * 1024 * 1024

    /** عدد الاتصالات المتوازية القصوى */
    internal const val MAX_CONNECTIONS = 4

    /** محاولات كل قطعةٍ قبل الاستسلام — والاستئناف من الموجود في كلٍّ منها */
    private const val CHUNK_ATTEMPTS = 4

    /** أقصى تحويلاتٍ تُتابَع (جت هب يحوّل مرةً إلى مخزن الأصول غالباً) */
    private const val MAX_REDIRECTS = 5

    /** هل يملك التطبيق حق «التثبيت من هذا المصدر» (٢٦+) — الأقدم يسأل عند التثبيت نفسه */
    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    /**
     * **v2.1.10 — بصمة SHA-256 لملفٍ على القرص** — حسابٌ نقٌيٌّ قابلٌ
     * للاختبار، تُبنى عليه حكمةُ الرفض بكل مسارات التنزيل.
     */
    internal fun sha256Of(file: File): String? {
        if (!file.exists() || file.length() <= 0L) return null
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * **v2.1.10 — حِكْمُ الرفض النقي** (بلاغ المالك): لا تثبيتَ بلا
     * بصمةٍ موثوقةٍ من مصدر التحديث، ولا يُمرَّر ملفٌ خالفها —
     * والتحققُ من الحجم ليس بديلاً عن التحقق من السلامة.
     */
    internal sealed interface ShaResult {
        data object Ok : ShaResult
        data object MissingDigest : ShaResult
        data object Mismatch : ShaResult
        data object Unreadable : ShaResult
    }

    internal fun verifyApkSha(file: File, expectedSha256: String): ShaResult {
        if (expectedSha256.isBlank()) return ShaResult.MissingDigest
        val actual = sha256Of(file) ?: return ShaResult.Unreadable
        return if (actual.equals(expectedSha256, ignoreCase = true)) ShaResult.Ok else ShaResult.Mismatch
    }

    /** أسماء أجزاء مرتبطة ببصمة الإصدار؛ لا يُعاد استخدام جزء من APK قديم لمجرد تساوي حجمه. */
    internal fun sourcePartFileName(expectedSha256: String, index: Int): String =
        "$PART_FILE.${expectedSha256.lowercase().take(16)}.src$index"

    /** فتح صفحة «السماح من هذا المصدر» — خطوة واحدة تُمنح مرة واحدة فقط */
    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                    .setData(Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /** مسار ملف النسخة داخل ملفات التطبيق الخارجية — بلا أذونات تخزين */
    private fun targetFile(context: Context): File {
        val dir = File(context.getExternalFilesDir(null), APK_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, APK_FILE)
    }

    /**
     * تنزيل النسخة — متوازٍ بالتقطيع ما أمكن ومستأنفٌ دائماً، وتقدمه
     * يُبلَّغ كل نصف ثانية تقريباً. الملف الجديد يُكتب بصيغة .part
     * فلا يظن مثبّت النظام ملفاً ناقصاً مكتمل، وبعد الاكتمال يُعاد
     * تسميته لاسم التثبيت النهائي.
     */
    fun download(context: Context, info: UpdateInfo, onProgress: (Int) -> Unit): DownloadState {
        val dir = File(context.getExternalFilesDir(null), APK_DIR)
        if (!dir.exists()) dir.mkdirs()
        val final = File(dir, APK_FILE)
        val part = File(dir, PART_FILE)
        // ملفٌ قديمٌ مكتملٌ لم يُثبَّت يُمسح — سنبني النسخة من جديد
        final.delete()
        part.delete()

        return try {
            // (٠) v1.86 — **الأجزاء أولاً**: النسخة مقتطعةٌ على GitHub
            // Pages (سحابة Fastly أسرع من مخزن أصول الإصدارات — بلاغ
            // المالك: «تحميل التحديث بقا بطئ شويه») وكل جزءٍ بمرآةٍ
            // على raw واستئنافٍ مستقلٍّ وبصمةِ SHA-256 للنسخة الكاملة
            // قبل فتح المثبّت. تعذُّر الأجزاء كلياً يسقط للأصل الواحد
            // كما كان — فلا طريقٌ يموت لموتِ طريقٍ فوقه.
            val viaParts = if (info.parts.isNotEmpty()) {
                runCatching { downloadViaParts(info, dir, onProgress) }.getOrNull()
            } else null
            if (viaParts != null) return viaParts
            // السقوط للأصل الواحد: ما بقي من لمٍّ ناقصٍ يُمسح كي لا يختلط
            part.delete()

            // (١) استطلاع: الحجم الكلي وهل يخدم المخدم نطاقات Range؟
            val probe = probe(listOf(info.apkUrl))
            val total = probe.total.takeIf { it > 0 } ?: info.apkSizeBytes
            val parallel = probe.ranges && total >= PARALLEL_MIN_BYTES

            val result = if (parallel && total > 0) {
                downloadParallel(listOf(info.apkUrl), dir, PART_FILE, total, onProgress)
            } else {
                downloadSingle(listOf(info.apkUrl), part, total, onProgress)
            }
            if (result != null) return result

            // (٣) التحقق النهائي: الطول مطابق؟ ثم التسمية النهائية
            if (total > 0 && part.length() != total) {
                part.delete()
                return DownloadState.Failed(
                    "اكتمل التنزيل بناقص (${part.length()} من $total) — أعد المحاولة سيكمل الباقي",
                )
            }
            // **v2.1.10 — بصمة SHA-256 إجبارية قبل أي تثبيت** (بلاغ المالك):
            // التنزيل الكامل والمستأنف كلاهما يمر هنا — غيابُ البصمة
            // من بيان التحديث أو خلافُها يرفض الملفَ ويحذفه فوراً؛ فالتحقق
            // من الحجم وحده ليس بديلاً عن التحقق من السلامة
            when (val sha = verifyApkSha(part, info.sha256)) {
                ShaResult.Ok -> Unit
                ShaResult.MissingDigest ->
                    return DownloadState.Failed(
                        "بيان التحديث بلا بصمة SHA-256 — التنزيل مرفوضٌ احتياطاً. حدّث قائمة المصادر أو أعد المحاولة لاحقاً",
                    )
                ShaResult.Mismatch -> {
                    part.delete()
                    return DownloadState.Failed(
                        "بصمة SHA-256 لا تطابق بيان التحديث — الملف تالفٌ أو مُعبَّثٌ به وحُذف. أعد التنزيل من جديد",
                    )
                }
                ShaResult.Unreadable -> {
                    part.delete()
                    return DownloadState.Failed("تعذّر قراءة ملف التنزيل للتحقق منه — أعد المحاولة من جديد")
                }
            }
            if (!part.renameTo(final)) {
                part.delete()
                return DownloadState.Failed("تعذّر تجهيز ملف التحديث على الجهاز — حاول من جديد")
            }
            DownloadState.Done
        } catch (e: IOException) {
            DownloadState.Failed("توقّف التنزيل — تأكد من اتصالك بالإنترنت وحاول من جديد")
        } catch (e: Exception) {
            DownloadState.Failed("حدث خطأ غير متوقع أثناء التنزيل — حاول من جديد")
        }
    }

    /**
     * التنزيل بالأجزاء — v1.86: كل جزءٍ على أساسه ثم مرآته باتصالاتٍ
     * متوازيةٍ مستأنفةٍ (المحرك نفسه)، وجزءٌ مكتملٌ من محاولةٍ سابقة
     * يُتخطى، ثم اللمُّ بالترتيب مع حَسْبِ SHA-256 أثناء اللمّ فيُتحقق
     * سلامةُ النسخة قبل فتح المثبّت. الإرجاع: Done نجاح، Failed فشلٌ
     * معروض، وnull تعذُّرٌ يستدعي السقوطَ للطريق الواحد.
     */
    private fun downloadViaParts(
        info: UpdateInfo,
        dir: File,
        onProgress: (Int) -> Unit,
    ): DownloadState? {
        val partBytes = info.parts.map { it.bytes }
        val totalBytes = partBytes.sum().takeIf { it > 0 } ?: info.apkSizeBytes
        if (totalBytes <= 0L) return null

        val lastReport = AtomicInteger(-1)
        fun reportGlobal(doneBytes: Long) {
            if (totalBytes <= 0L) return
            val pct = ((doneBytes * 100) / totalBytes).toInt().coerceIn(0, 99)
            if (pct != lastReport.get()) {
                lastReport.set(pct)
                onProgress(pct)
            }
        }

        // الأجزاء واحداً تلو الآخر — كلٌّ مكتملٌ لا يُمسّ والفاشلُ يُستأنف
        for ((index, part) in info.parts.withIndex()) {
            val partName = sourcePartFileName(info.sha256, index)
            val urls = listOf(part.url, part.mirror).filter { it.isNotBlank() }
            if (urls.isEmpty()) return null
            val doneBefore = partBytes.take(index).sum()
            val pf = File(dir, partName)
            if (pf.length() != part.bytes) {
                val result = try {
                    val probe = probe(urls)
                    val total = probe.total.takeIf { it > 0 } ?: part.bytes
                    if (probe.total > 0 && probe.total != part.bytes) {
                        // حجمٌ غير متوقع — البيان والمخدم يختلفان فالمرآةُ أولاً
                        return null
                    }
                    val parallel = probe.ranges && total >= PARALLEL_MIN_BYTES
                    if (parallel && total > 0) {
                        downloadParallel(urls, dir, partName, total) { pct ->
                            reportGlobal(doneBefore + (pct.toLong() * part.bytes) / 100L)
                        }
                    } else {
                        downloadSingle(urls, pf, total) { pct ->
                            reportGlobal(doneBefore + (pct.toLong() * part.bytes) / 100L)
                        }
                    }
                } catch (_: IOException) {
                    null // فشل الجزء — سقوطٌ للأصل الواحد والأجزاءُ المكتملة باقية
                }
                // فشلُ أي جزءٍ كلياً يسقط للطريق الواحد — الأصلُ الواحدُ
                // أبطأ لكنه مجرَّب، والمحاولةُ القادمة تُكمل الأجزاء أولاً
                if (result != null || pf.length() != part.bytes) return null
            }
            reportGlobal(doneBefore + part.bytes)
        }

        // اللمّ بالترتيب مع حَسْبِ البصمة أثناء الكتابة
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val part = File(dir, PART_FILE)
        BufferedOutputStream(FileOutputStream(part)).use { out ->
            for (index in info.parts.indices) {
                val pf = File(dir, sourcePartFileName(info.sha256, index))
                BufferedInputStream(FileInputStream(pf)).use { input ->
                    val buffer = ByteArray(512 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                    }
                }
            }
            out.flush()
        }
        for (index in info.parts.indices) File(dir, sourcePartFileName(info.sha256, index)).delete()

        // بصمةُ السلامة قبل فتح المثبّت — أصلٌ تالفٌ لا يُعرض على المثبّت أبداً
        // **v2.1.10 — البصمة إلزامية** — بلا بصمةٍ لا لمَّ: السقوط للأصل
        // الذي يفحص بالبصمة الإجبارية نفسه
        if (info.sha256.isBlank()) return null
        if (true) {
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actual.equals(info.sha256, ignoreCase = true)) {
                // كل الأجزاء تُمسح — فجزءٌ تالفٌ بالحجم الصحيح لا يعاد
                // تركه ليعاد إنتاج التلف في كل محاولةٍ بعده
                part.delete()
                for (index in info.parts.indices) File(dir, sourcePartFileName(info.sha256, index)).delete()
                return DownloadState.Failed(
                    "النسخة نزلت تالفةً من الشبكة — أعد المحاولة وسيُنزَّل سليماً",
                )
            }
        }
        // نجاحٌ بالأجزاء: التسمية النهائية هنا — ولا رجوعٌ للطريق الواحد
        onProgress(99)
        val final = File(dir, APK_FILE)
        final.delete()
        if (!part.renameTo(final)) {
            part.delete()
            return DownloadState.Failed("تعذّر تجهيز ملف التحديث على الجهاز — حاول من جديد")
        }
        return DownloadState.Done
    }

    /** نتيجة الاستطلاع — الحجم الكلي وهل النطاقات مدعومة */
    private class Probe(val total: Long, val ranges: Boolean)

    /**
     * استطلاع المخدم: طلبٌ بنطاق `bytes=0-0` — ٢٠٦ يعني نطاقاتٌ مدعومة
     * والحجم من رأس Content-Range، و٢٠٠ يعني دعماً بلا نطاقات والحجم
     * من Content-Length. التحويلات تُتابَع يدوياً.
     */
    private fun probe(urls: List<String>): Probe {
        var lastError: IOException = IOException("لا روابط")
        for (url in urls) {
            try {
                val found = probeSingle(url) ?: continue
                return found
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError
    }

    /** استطلاع رابطٍ واحد — التحويلات تُتابَع يدوياً كي يبقى نطاق الطلب */
    private fun probeSingle(url: String): Probe? {
        var current = url
        repeat(MAX_REDIRECTS) {
            val conn = open(current, from = 0L, to = 0L)
            try {
                when (conn.responseCode) {
                    in 300..399 -> {
                        val location = conn.getHeaderField("Location")
                        if (location.isNullOrBlank()) throw IOException("تحويل بلا وجهة")
                        current = absolute(current, location)
                        return@repeat
                    }
                    HttpURLConnection.HTTP_PARTIAL -> {
                        return Probe(
                            total = totalFromContentRange(conn.getHeaderField("Content-Range")),
                            ranges = true,
                        )
                    }
                    HttpURLConnection.HTTP_OK -> {
                        return Probe(conn.contentLengthLong.takeIf { it > 0 } ?: -1L, ranges = false)
                    }
                    else -> throw IOException("استجابة غير متوقعة (${conn.responseCode})")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("تعذّر الوصول للنسخة — تحويلات كثيرة")
    }

    /**
     * التنزيل المتوازٍ: تقطيعٌ خُططه [UpdateDownloadPlan]، كل قطعةٍ على
     * اتصالٍ مستقلٍ بملفٍ مستقل وإعادة محاولةٍ مستأنفة، ثم لمٌّ بالترتيب.
     * null يعني النجاح (الملف .part جاهز)، وغير null حالة فشلٍ جاهزة العرض.
     */
    private fun downloadParallel(
        urls: List<String>,
        dir: File,
        partName: String,
        total: Long,
        onProgress: (Int) -> Unit,
    ): DownloadState? {
        val chunks = UpdateDownloadPlan.plan(total, PARALLEL_MIN_BYTES, MAX_CONNECTIONS)
        val parts = chunks.map { File(dir, "$partName.p${it.index}") }
        val written = AtomicLong(0L)

        // v1.80 — آخر نسبةٍ مُبلَّغة: ذرّية كي تُقرأ وتُكتب من خيوط القطع
        // المتوازية كلها (أسوأ الحالات إبلاغٌ مكررٌ بنفس القيمة — غير
        // مُزرٍ بجمال الشريط الحي) — بلاغ المالك: «شريط التحميل يضل على
        // صفر حتى ينتهي التحميل فجأه»
        val lastReport = AtomicInteger(-1)

        fun reportProgress() {
            if (total <= 0) return
            val pct = ((written.get() * 100) / total).toInt().coerceIn(0, 99)
            if (pct != lastReport.get()) {
                lastReport.set(pct)
                onProgress(pct)
            }
        }

        // استئنافٌ مبدئي: القطع الموجودة من محاولةٍ سابقة تُحسب فوراً
        for ((i, part) in parts.withIndex()) {
            val already = part.length()
            if (already > 0) {
                val cap = chunks[i].length()
                written.addAndGet(minOf(already, cap))
            }
        }
        reportProgress()

        val pool = Executors.newFixedThreadPool(chunks.size)
        try {
            val failed = chunks.map { chunk ->
                pool.submit<Boolean> {
                    val part = parts[chunk.index]
                    for (attempt in 1..CHUNK_ATTEMPTS) {
                        try {
                            // تبديل الروابط بين المحاولات — كل محاولةٍ أصلٌ آخر
                            val url = urls[(attempt - 1) % urls.size]
                            if (downloadChunk(url, chunk, part, written, ::reportProgress)) {
                                return@submit true
                            }
                        } catch (_: Exception) {
                            // محاولة أخرى بعد مهلةٍ قصيرة — والقطعة مستأنفة من موجدها
                        }
                        Thread.sleep(1_500L * attempt)
                    }
                    false
                }
            }.map { it.get() }
            if (failed.any { !it }) {
                // القطع الباقية على القرص — الضغطة القادمة تكملها
                return DownloadState.Failed(
                    "تعذّر إتمام جزء من التنزيل — أعد المحاولة وسيكمل من حيث توقف",
                )
            }
            // v1.80 — لحظة الصفر قبل اللمّ: التنزيل اكتمل فعلاً (٩٩٪
            // القصوى المعروضة) فيعرض الشريط امتلاءه قبل مرحلة تجميع
            // القطع على القرص — بلاغ المالك: «شريط التحميل يضل على صفر
            // حتى ينتهي التحميل فجأه»
            onProgress(99)
        } finally {
            pool.shutdown()
            runCatching { pool.awaitTermination(10, TimeUnit.SECONDS) }
        }

        // اللمّ: القطع بترتيبها في ملف التثبيت المؤقت
        val part = File(dir, partName)
        BufferedOutputStream(FileOutputStream(part)).use { out ->
            for (p in parts) {
                BufferedInputStream(FileInputStream(p)).use { input ->
                    input.copyTo(out, 512 * 1024)
                }
            }
            out.flush()
        }
        for (p in parts) p.delete()
        return null
    }

    /**
     * تنزيل قطعةٍ واحدة — من موجدها إن استُؤنفت (Range من الطول الحالي).
     * true اكتملت القطعة كاملةً بحجمها المطلوب.
     *
     * v1.80 — بلاغ المالك: «شريط التحميل الخاص بتحديث التطبيق يضل على
     * صفر حتى ينتهي التحميل فجأه»: العدّاد كان يتراكم في [written] بلا
     * إبلاغٍ داخل حلقة القراءة، فالآن كل قراءةٍ تحمل الإبلاغ معها —
     * والفرقُ محسوبٌ رخيص (مقارنةُ نسبةٍ مع آخر قيمة) لا يُزحم خيوط
     * القطع المتوازية.
     */
    private fun downloadChunk(
        url: String,
        chunk: UpdateDownloadPlan.Chunk,
        part: File,
        written: AtomicLong,
        onProgress: () -> Unit,
    ): Boolean {
        part.parentFile?.mkdirs()
        var from = chunk.start + part.length()
        if (from > chunk.endInclusive + 1) return true // مكتملة سلفاً
        var current = url
        repeat(MAX_REDIRECTS) {
            val conn = open(current, from = from, to = chunk.endInclusive)
            try {
                when (conn.responseCode) {
                    in 300..399 -> {
                        val location = conn.getHeaderField("Location") ?: throw IOException("تحويل بلا وجهة")
                        current = absolute(current, location)
                        return@repeat
                    }
                    HttpURLConnection.HTTP_PARTIAL, HttpURLConnection.HTTP_OK -> {
                        if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                            // المخدم تجاهل النطاق — نبدا القطعة من صفر
                            written.addAndGet(-part.length())
                            part.delete()
                            from = chunk.start
                        }
                        conn.inputStream.use { input ->
                            FileOutputStream(part, part.length() > 0L && from > chunk.start).use { out ->
                                val buffer = ByteArray(128 * 1024)
                                var remaining = chunk.endInclusive + 1 - from
                                while (remaining > 0) {
                                    val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                                    if (read <= 0) break
                                    out.write(buffer, 0, read)
                                    written.addAndGet(read.toLong())
                                    remaining -= read
                                    // v1.80 — الإبلاغ الحي من داخل الحلقة نفسها
                                    onProgress()
                                }
                                out.flush()
                            }
                        }
                        return part.length() == chunk.length()
                    }
                    else -> throw IOException("استجابة غير متوقعة (${conn.responseCode})")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("تحويلات كثيرة")
    }

    /**
     * الطريق الواحد — للمخدمات بلا نطاقات أو النسخ الصغيرة، وباستئنافٍ
     * من الموجود كذلك. null نجاح، غيرها حالة فشل.
     */
    private fun downloadSingle(
        urls: List<String>,
        part: File,
        total: Long,
        onProgress: (Int) -> Unit,
    ): DownloadState? {
        var lastReport = -1
        fun report() {
            if (total <= 0) return
            val pct = ((part.length() * 100) / total).toInt().coerceIn(0, 99)
            if (pct != lastReport) {
                lastReport = pct
                onProgress(pct)
            }
        }
        for (url in urls) {
            runCatching { downloadSingleUrl(url, part, total, ::report) }
                .getOrNull()?.let { return it }
        }
        return DownloadState.Failed("تعذّر الوصول للنسخة من كل مصادرها — أعد المحاولة")
    }

    /** رابطٌ واحد للطريق الواحد — الاستئناف من موجده */
    private fun downloadSingleUrl(
        url: String,
        part: File,
        total: Long,
        report: () -> Unit,
    ): DownloadState? {
        var from = part.length()
        var current = url
        repeat(MAX_REDIRECTS) {
            val conn = open(current, from = from, to = -1L)
            try {
                when (conn.responseCode) {
                    in 300..399 -> {
                        val location = conn.getHeaderField("Location") ?: throw IOException("تحويل بلا وجهة")
                        current = absolute(current, location)
                        return@repeat
                    }
                    HttpURLConnection.HTTP_OK, HttpURLConnection.HTTP_PARTIAL -> {
                        if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                            // تجاهل النطاق — من الصفر
                            from = 0L
                        }
                        val append = from > 0L
                        conn.inputStream.use { input ->
                            FileOutputStream(part, append).use { out ->
                                val buffer = ByteArray(128 * 1024)
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    out.write(buffer, 0, read)
                                    report()
                                }
                                out.flush()
                            }
                        }
                        return null
                    }
                    else -> throw IOException("استجابة غير متوقعة (${conn.responseCode})")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("تحويلات كثيرة")
    }

    /** فتح اتصالٍ بنطاق اختياري — `to = -1` يعني «حتى النهاية» */
    private fun open(url: String, from: Long, to: Long): HttpURLConnection {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false // التحويل يدوياً كي يبقى نطاق الطلب
            setRequestProperty("User-Agent", "noor-almuslim/0.5 (Android update)")
            if (from > 0L || to >= 0L) {
                setRequestProperty(
                    "Range",
                    if (to >= from) "bytes=$from-$to" else "bytes=$from-",
                )
            }
        }
        conn.connect()
        return conn
    }

    /** ربط وجهة التحويل مع عنوانٍ نسبي */
    private fun absolute(base: String, location: String): String =
        if (location.startsWith("http")) location else URL(URL(base), location).toString()

    /** الحجم الكلي من رأس `Content-Range: bytes 0-0/12345678` */
    private fun totalFromContentRange(header: String?): Long {
        if (header.isNullOrBlank()) return -1L
        val slash = header.lastIndexOf('/')
        if (slash < 0 || slash == header.length - 1) return -1L
        return header.substring(slash + 1).trim().toLongOrNull() ?: -1L
    }

    // ================================================================
    // **v2.4.0 — التثبيت بـ PackageInstaller.Session API** (حزمة
    // التثبيت بلاغ المالك: «استبدل Intent التثبيت القديم») — بدل فتح
    // ACTION_VIEW على الملف تُبنى جلسةُ تثبيتٍ نظامية: MODE_FULL_INSTALL
    // بحجم الملف، كتابةٌ بتيارٍ واحدٍ ثم fsync ثم commit بمستقبِل
    // نتيجةٍ PendingIntent — والنتيجة تُقرأ من بثّ النظام بدقة
    // STATUS_* (نجاح/بانتظار تأكيد المستخدم/منع/تعارض/عدم توافق/
    // ملف تالف/مساحة) بلا أي تثبيتٍ صامت: نافذة تأكيد النظام تظهر
    // للمستخدم ويضغط «تثبيت» بيده.
    // ================================================================

    /** ملف النسخة الجاهز للتثبيت — أو null إن لم يوجد كاملًا */
    fun readyApk(context: Context): File? {
        val file = targetFile(context)
        return if (file.exists() && file.length() > 0L) file else null
    }

    /** نتيجة جلسة التثبيت — تصل من بثّ النظام عبر المستقبِل */
    sealed interface InstallResult {
        /** ثبّت بنجاح */
        data object Success : InstallResult
        /** النظام يعرض نافذة تأكيد المستخدم — الحالة تبقى «جارٍ التثبيت» */
        data object PendingUserAction : InstallResult
        /** فشلٌ بكود STATUS_* — مع رسالة عربيةٍ وتشخيصٍ للشركة إن وُجد */
        data class Failure(
            val statusCode: Int,
            val message: String,
            val rawMessage: String,
            val diag: UpdateInstallDiagnostics.Diag?,
        ) : InstallResult
    }

    /**
     * تثبيت ملف النسخة الجاهز بجلسة PackageInstaller — تُسجَّل نتيجته
     * عبر [onResult] على خيط الواجهة (البث يصل على خيط النظام). يعيد
     * true إن سُلّم الملف للجلسة فعلاً. **لا تثبيت صامت** — جلسة
     * MODE_FULL_INSTALL تُظهر تأكيد النظام للمستخدم حتمًا.
     */
    fun installApk(context: Context, onResult: (InstallResult) -> Unit): Boolean {
        val ctx = context.applicationContext
        val file = readyApk(ctx)
        if (file == null) {
            Log.w(TAG, "التثبيت طُلب بلا ملفٍ جاهز")
            onResult(
                InstallResult.Failure(
                    PackageInstaller.STATUS_FAILURE_INVALID,
                    "ملف النسخة غير موجود على الجهاز — اضغط «تحديث الآن» لتنزيله من جديد",
                    "missing file",
                    null,
                ),
            )
            return false
        }
        val installer = ctx.packageManager.packageInstaller

        // مستقبِل النتيجة — بثٌّ موجَّهٌ باسم حزمة التطبيق فقط، مسجَّل
        // أثناء العملية ويُلغى تسجيله بعد أول نتيجةٍ أو عند الفشل
        val statusAction = ctx.packageName + ".action.INSTALL_STATUS"
        val receiver = object : BroadcastReceiver() {
            private var handled = false
            override fun onReceive(receiveCtx: Context, intent: Intent) {
                if (handled) return
                handled = true
                runCatching { ctx.unregisterReceiver(this) }
                    .onFailure { t -> Log.w(TAG, "إلغاء تسجيل مستقبِل التثبيت فشل", t) }
                val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""
                val otherPackage = intent.getStringExtra(PackageInstaller.EXTRA_OTHER_PACKAGE_NAME) ?: ""
                Log.i(TAG, "نتيجة التثبيت: status=$status (${statusName(status)}) raw=$statusMessage other=$otherPackage")
                CrashLog.breadcrumb("UpdateInstall: status=$status raw=$statusMessage")
                when (status) {
                    PackageInstaller.STATUS_SUCCESS -> {
                        // النسخة تثبّتت — ملف التنزيل لم يعد لزومه
                        runCatching { file.delete() }
                        onResult(InstallResult.Success)
                    }
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        // **نافذة تأكيد النظام** — تفتح هنا والمستخدم
                        // يضغط «تثبيت» بيده (لا تثبيتًا صامتًا) — مفتاح
                        // النية القياسي Intent.EXTRA_INTENT (حزمة التثبيت)
                        val confirm: Intent? = if (Build.VERSION.SDK_INT >= 33) {
                            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(Intent.EXTRA_INTENT)
                        }
                        if (confirm == null) {
                            Log.w(TAG, "STATUS_PENDING_USER_ACTION بلا نية تأكيد")
                            onResult(installFailure(status, statusMessage, otherPackage))
                            return
                        }
                        runCatching {
                            confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(confirm)
                            Log.i(TAG, "نافذة تأكيد النظام فُتحت للمستخدم")
                        }.onFailure { t ->
                            Log.w(TAG, "فتح نافذة تأكيد النظام فشلت", t)
                            CrashLog.breadcrumb("UpdateInstall: فتح التأكيد فشل: ${t.javaClass.simpleName}")
                        }
                        onResult(InstallResult.PendingUserAction)
                    }
                    else -> onResult(installFailure(status, statusMessage, otherPackage))
                }
            }
        }
        try {
            ContextCompat.registerReceiver(
                ctx,
                receiver,
                IntentFilter(statusAction),
                ContextCompat.RECEIVER_EXPORTED,
            )
        } catch (e: Exception) {
            Log.w(TAG, "تسجيل مستقبِل نتيجة التثبيت فشل", e)
            CrashLog.breadcrumb("UpdateInstall: تسجيل المستقبِل فشل: ${e.javaClass.simpleName}")
            onResult(
                InstallResult.Failure(
                    PackageInstaller.STATUS_FAILURE,
                    "تعذّر تجهيز نظام التثبيت — أعد المحاولة من جديد",
                    e.message ?: "",
                    null,
                ),
            )
            return false
        }

        // مستقبِل الإرسال — **FLAG_MUTABLE إلزاميٌّ على أندرويد 12+**
        // (النظام يملأ الإكسترات بنفسه) وعلى الأقدم يكفي UPDATE_CURRENT
        // (حزمة التثبيت: «عالج فحص SDK_INT»)
        val pendingFlags =
            PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val statusIntent = Intent(statusAction).setPackage(ctx.packageName)
        var sessionId = -1
        var session: PackageInstaller.Session? = null
        try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setSize(file.length())
            sessionId = installer.createSession(params)
            val opened = installer.openSession(sessionId)
            session = opened
            Log.i(TAG, "جلسة تثبيت #$sessionId فُتحت — الحجم=${file.length()}")
            // الكتابة ثم **fsync عبر الجلسة** (الطريق القياسي: openWrite ←
            // نسخ ← flush ← Session.fsync(out) ← commit — حزمة التثبيت)
            val out = opened.openWrite("noor-update", 0L, file.length())
            try {
                FileInputStream(file).use { input ->
                    input.copyTo(out, 512 * 1024)
                }
                out.flush()
                opened.fsync(out)
            } finally {
                runCatching { out.close() }
            }
            val pi = PendingIntent.getBroadcast(ctx, sessionId, statusIntent, pendingFlags)
            opened.commit(pi.intentSender)
            opened.close()
            Log.i(TAG, "الجلسة سُلّمت للنظام — بانتظار النتيجة")
            return true
        } catch (e: Exception) {
            Log.w(TAG, "جلسة التثبيت فشلت (جلسة #$sessionId)", e)
            CrashLog.breadcrumb("UpdateInstall: جلسة فشلت: ${e.javaClass.simpleName}: ${e.message}")
            runCatching { session?.abandon() }
            runCatching { ctx.unregisterReceiver(receiver) }
            onResult(
                InstallResult.Failure(
                    PackageInstaller.STATUS_FAILURE_INVALID,
                    "تعذّر تجهيز ملف النسخة للتثبيت — أعد «تحديث الآن» لتنزيلٍ سليم",
                    e.message ?: "",
                    null,
                ),
            )
            return false
        }
    }

    /** رسالة عربية مفهومة لكل كود STATUS_* من نظام التثبيت (المطلوب:
     *  STATUS_SUCCESS/PENDING_USER_ACTION/BLOCKED/CONFLICT/INCOMPATIBLE/
     *  INVALID/STORAGE — كل الأكود مسجَّلةٌ ومعروضة) */
    private fun installFailure(status: Int, raw: String, otherPackage: String): InstallResult.Failure {
        val (message, _) = when (status) {
            PackageInstaller.STATUS_FAILURE_BLOCKED ->
                "النظام أو Play Protect منع التثبيت — تابع خطوات جهازك بالأسفل ثم أعد المحاولة" to "BLOCKED"
            PackageInstaller.STATUS_FAILURE_CONFLICT ->
                "تعارض مع نسخةٍ مثبّتة (رقمٌ أقل/أعلى أو توقيعٌ مختلف أو بقايا نسخةٍ قديمة مثل ١٫١٠١) — أسهل حل: أزل النسخة الحالية مرةً واحدة ثم ثبّت من جديد" to "CONFLICT"
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                "النسخة غير متوافقة مع هذا الجهاز (نسخة أندرويد أو نوع المعالج)" to "INCOMPATIBLE"
            PackageInstaller.STATUS_FAILURE_INVALID ->
                "ملف النسخة تالف أو ناقص — أعد التنزيل من جديد وسيمحى القديم" to "INVALID"
            PackageInstaller.STATUS_FAILURE_STORAGE ->
                "لا مساحة كافية للتثبيت — حرّر مساحةً ثم أعد المحاولة" to "STORAGE"
            PackageInstaller.STATUS_FAILURE_ABORTED ->
                "أُلغي التثبيت من نافذة النظام — أعد «تحديث الآن» متى شئت" to "ABORTED"
            else -> "فشل التثبيت (كود $status)${if (raw.isNotBlank()) " — $raw" else ""} — أعد المحاولة" to "OTHER"
        }
        Log.w(TAG, "فشل تثبيت: $status/$raw other=$otherPackage")
        return InstallResult.Failure(status, message, raw, UpdateInstallDiagnostics.diagFor(status, otherPackage))
    }

    /** اسم وصفي للكود في السجلات */
    private fun statusName(status: Int): String = when (status) {
        PackageInstaller.STATUS_SUCCESS -> "SUCCESS"
        PackageInstaller.STATUS_FAILURE -> "FAILURE"
        PackageInstaller.STATUS_FAILURE_ABORTED -> "ABORTED"
        PackageInstaller.STATUS_FAILURE_BLOCKED -> "BLOCKED"
        PackageInstaller.STATUS_FAILURE_CONFLICT -> "CONFLICT"
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "INCOMPATIBLE"
        PackageInstaller.STATUS_FAILURE_INVALID -> "INVALID"
        PackageInstaller.STATUS_FAILURE_STORAGE -> "STORAGE"
        PackageInstaller.STATUS_PENDING_USER_ACTION -> "PENDING_USER_ACTION"
        else -> "UNKNOWN_$status"
    }

    /**
     * **مسار القديم أُزيل** (v2.4.0): كان الفتح بمثبّت النظام عبر
     * FileProvider/ACTION_VIEW — أُستبدل بالجلسة القياسية أعلاه،
     * والنتيجة أدق: رسائل STATUS_* واضحة وحوارُ تأكيدٍ نظاميّ حتميّ.
     */
}

/**
 * خطة تقطيع التنزيل — وحدةٌ نقية تُختبر آلياً: تقسيم [totalBytes] إلى
 * [maxConnections] قطعٍ متساوية تقريباً (الفارق بايتٌ واحد على أكثرها)
 * بشرط ألا يُقسَّم ما دون [minTotal] أصلاً.
 */
object UpdateDownloadPlan {

    /** قطعةٌ واحدة من الخطة — من [start] إلى [endInclusive] ضمنتاً */
    data class Chunk(val index: Int, val start: Long, val endInclusive: Long) {
        /** طول القطعة بالبايت */
        fun length(): Long = endInclusive - start + 1
    }

    /**
     * الخطة: صفر بايت = بلا قطع، وما دون [minTotal] قطعةٌ واحدة، وما فوق
     * يُقسَّم إلى [maxConnections] قطعٍ متتالٍ تغطي كل بايتٍ مرةً واحدة.
     */
    fun plan(totalBytes: Long, minTotal: Long, maxConnections: Int): List<Chunk> {
        if (totalBytes <= 0) return emptyList()
        if (totalBytes < minTotal || maxConnections <= 1) {
            return listOf(Chunk(0, 0, totalBytes - 1))
        }
        val count = maxConnections
        val base = totalBytes / count
        val remainder = totalBytes % count
        val chunks = mutableListOf<Chunk>()
        var start = 0L
        for (i in 0 until count) {
            val length = base + if (i < remainder) 1L else 0L
            if (length <= 0) continue
            chunks.add(Chunk(chunks.size, start, start + length - 1))
            start += length
        }
        return chunks
    }
}
