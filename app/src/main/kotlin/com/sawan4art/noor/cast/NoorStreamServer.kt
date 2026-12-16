package com.sawan4art.noor.cast

import android.content.Context
import android.util.Log
import com.sawan4art.noor.data.mushaf.AyahAudioCache
import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import com.sawan4art.noor.util.CrashLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

/**
 * **v2.4.1 — سيرفر البث داخل الهاتف** (توجيه المالك بعد v2.4.0:
 * «غير مقبول تمامًا إن التلفزيون يحمل الآية من الرابط — أريد الصوت
 * يبث من الهاتف هو»): سيرفر HTTP صغير جدًا داخل التطبيق يخدم ملفات
 * الآيات **من ذاكرة التطبيق نفسها** على شبكة البيت، والمستقبِل
 * (كرومكاست/أندرويد TV) يشير روابطُه إلى الهاتف لا إلى الإنترنت:
 *
 * - **الهاتف هو المصدر**: الصوت ينزّله التطبيق مرةً واحدةً (بنظام
 *   التنزيل الذكي القائم) ثم يخدمه للشاشة عبر الواي فاي المنزلي.
 * - **التلفزيون لا يلمس الإنترنت إطلاقًا** — الروابط المحلية
 *   `http://<هاتف-الواي-فاي>:<منفذ>/audio/<قارئ>/<سورة>/<آية>` فقط،
 *   والمسارات تُحقَّق صرامةً (أرقام فقط) فلا وصولاً لأي ملفٍ آخر.
 * - **Range/206 كامل**: المستقبِل يطلب مقاطعٍ (فحص/تقديم/تأخير)
 *   فالسيرفر يخدمها من الملف المحلي بدقة.
 * - **انتظار الآية**: طلبُ آيةٍ لم تُنزَّل بعد يُشغِّل التنزيل
 *   (بنفس عقد [AyahAudioCache.ensureAyah] ولا تنزيلًا مزدوجًا) ثم
 *   يبقى المقبض مفتوحًا لحين جاهزيتها — فيتحمّل المستقبِلُ وصفُّ
 *   التحميل بدل أن يقفز فصلًا صامتًا (حد ٩٠ ثانية ثم 404 صريح).
 * - عمر السيرفر مع عمر جلسة البث فقط: يفتح عند بدء البث بمنفذٍ
 *   عابرٍ ويُغلق عند نهايته — لا منفذًا مفتوحًا بعد النهاية.
 *
 * تنفيذٌ يدويٌّ بمقبس جافا القياسي (بلا أي مكتبةٍ خارجية): قِراءة
 * رأس الطلب بحدٍّ صريح، خيط قبول وحيد، ومسبح ٦ خيوطٍ للاتصالات —
 * كل خطأ يُسجَّل في Logcat (لا كَتْمَ قط).
 */
object NoorStreamServer {

    private const val TAG = "NoorStream"

    /** سقف انتظار تنزيل آيةٍ طُلبت من المستقبِل قبل 404 */
    private const val WAIT_FOR_FILE_MS = 90_000L

    /** حجم رأس الطلب الأقصى — طلبات HTTP عادية أقل من ذلك بكثير */
    private const val MAX_HEADER_BYTES = 8 * 1024

    /** حجم قطعة النسخ أثناء البث */
    private const val CHUNK = 64 * 1024

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var appContext: Context? = null
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var pool: ExecutorService? = null
    private val threadSeq = AtomicLong(0)
    private val lock = Any()

    @Volatile private var running = false

    /** هل السيرفر يعمل الآن؟ */
    val isRunning: Boolean get() = running

    /**
     * فتح السيرفر — يعود بالمنفذ الفعلي (عابرٌ لكل جلسة) أو null
     * عند تعذّر الفتح (يُسجَّل ولا يُلقي قط).
     */
    fun start(context: Context): Int? {
        synchronized(lock) {
            if (running) return serverSocket?.localPort
            val ctx = context.applicationContext
            val socket = runCatching {
                ServerSocket(0, 50, InetAddress.getByName("0.0.0.0"))
            }.getOrElse { t ->
                Log.w(TAG, "فتح سيرفر البث فشل", t)
                CrashLog.breadcrumb("NoorStream: فتح السيرفر فشل: ${t.javaClass.simpleName}")
                return null
            }
            appContext = ctx
            serverSocket = socket
            pool = Executors.newFixedThreadPool(6) { r ->
                Thread(r, "noor-stream-${threadSeq.incrementAndGet()}").apply { isDaemon = true }
            }
            running = true
            acceptThread = Thread({
                while (running) {
                    val client = runCatching { socket.accept() }.getOrElse { t ->
                        if (running) {
                            Log.w(TAG, "قبول اتصالٍ فشل", t)
                        }
                        return@Thread
                    }
                    val handler = pool ?: run { runCatching { client.close() }; return@Thread }
                    handler.execute { handleConnection(client) }
                }
            }, "noor-stream-accept").apply { isDaemon = true; start() }
            Log.i(TAG, "سيرفر البث يعمل على المنفذ ${socket.localPort}")
            CrashLog.breadcrumb("NoorStream: بدأ على المنفذ ${socket.localPort}")
            return socket.localPort
        }
    }

    /** إغلاق السيرفر — يُنادى عند نهاية جلسة البث */
    fun stop() {
        synchronized(lock) {
            if (!running) return
            running = false
            runCatching { serverSocket?.close() }
                .onFailure { t -> Log.w(TAG, "إغلاق مقبس السيرفر فشل", t) }
            runCatching { pool?.shutdownNow() }
            serverSocket = null
            pool = null
            acceptThread = null
            Log.i(TAG, "سيرفر البث أُغلق")
        }
    }

    /**
     * عنوان IP المحلي للهاتف على الواي فاي (site-local IPv4 فقط:
     * 192.168.x / 10.x / 172.16-31.x) — قراءة واجهات الشبكة مباشرةً
     * بلا أي صلاحية موقعٍ ولا اعتمادٍ على WifiManager.
     */
    fun phoneLanIp(): String? {
        val candidates = runCatching {
            val list = mutableListOf<Pair<String, String>>()
            val enums = NetworkInterface.getNetworkInterfaces() ?: return null
            while (enums.hasMoreElements()) {
                val nif = enums.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                for (addr in nif.inetAddresses) {
                    if (addr.isLoopbackAddress || addr.hostAddress?.contains(':') == true) continue
                    if (addr.isSiteLocalAddress) {
                        list.add(nif.name to addr.hostAddress.orEmpty())
                    }
                }
            }
            list
        }.getOrElse { t ->
            Log.w(TAG, "قراءة واجهات الشبكة فشلت", t)
            emptyList()
        }
        // الأولوية للواي فاي ثم أي واجهةٍ محليةٍ أخرى (هوت سبوت مثلًا)
        return candidates.firstOrNull { it.first.startsWith("wlan") }?.second
            ?: candidates.firstOrNull()?.second
    }

    /**
     * رابط الآية على سيرفر الهاتف — null إن لم يكن الهاتف على شبكةٍ
     * محليةٍ أو السيرفر غير مفتوح (الواجهة تعرض رسالتها حينها).
     */
    fun ayahUrl(context: Context, reciterId: String, sura: Int, ayah: Int): String? {
        val port = serverSocket?.localPort ?: return null
        val ip = phoneLanIp() ?: return null
        val reciter = reciterId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        if (reciter.isEmpty() || reciter != reciterId) return null
        return "http://$ip:$port/audio/$reciter/$sura/$ayah"
    }

    // ================= معالجة الاتصالات =================

    private fun handleConnection(sock: Socket) {
        try {
            sock.tcpNoDelay = true
            sock.soTimeout = 15_000
            val input = sock.getInputStream()
            val raw = readRequestHead(input) ?: return
            val firstLine = raw.firstOrNull() ?: return
            val parts = firstLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val path = parts[1]
            if (method != "GET" && method != "HEAD") {
                writeSimple(sock, 405, "Method Not Allowed")
                return
            }
            val rangeHeader = raw.firstOrNull { it.startsWith("Range:", ignoreCase = true) }
                ?.substringAfter(':')?.trim().orEmpty()

            val match = Regex("^/audio/([A-Za-z0-9_-]+)/([0-9]{1,3})/([0-9]{1,3})$").find(path)
            if (match == null) {
                writeSimple(sock, 404, "Not Found")
                return
            }
            val reciterId = match.groupValues[1]
            val sura = match.groupValues[2].toIntOrNull() ?: return writeSimple(sock, 404, "Not Found")
            val ayah = match.groupValues[3].toIntOrNull() ?: return writeSimple(sock, 404, "Not Found")
            if (sura !in 1..114 || ayah !in 1..286) {
                writeSimple(sock, 404, "Not Found")
                return
            }
            val ctx = appContext
            if (ctx == null) {
                writeSimple(sock, 503, "Server Going Down")
                return
            }
            sock.soTimeout = 0 // البث نفسه بلا مهلة قراءة

            val file = QuranAudioLibrary.ayahFile(ctx, reciterId, sura, ayah)
            if (!QuranAudioLibrary.hasAyah(ctx, reciterId, sura, ayah)) {
                // تشغيل التنزيل بنفس عقد ensureAyah (لا تنزيلًا مزدوجًا)
                // ثم انتظار الملف — المستقبِل يتحمّل التحميل بدل القفز
                Log.i(TAG, "طلب آيةٍ غير منزّلة — بدء التنزيل $reciterId/$sura:$ayah")
                scope.launch {
                    runCatching { AyahAudioCache.ensureAyah(ctx, reciterId, sura, ayah) }
                        .onFailure { t -> Log.w(TAG, "تنزيل آيةٍ للبث فشل $sura:$ayah", t) }
                }
                val ready = waitForFile(file)
                if (!ready) {
                    Log.w(TAG, "الآية $sura:$ayah لم تجهز في ${WAIT_FOR_FILE_MS}ms — 404")
                    writeSimple(sock, 404, "Audio Not Ready")
                    return
                }
            }
            serveAudio(sock, input, file, rangeHeader, method == "HEAD", "$reciterId/$sura:$ayah")
        } catch (e: SocketTimeoutException) {
            Log.d(TAG, "انتهت مهلة قراءة طلبٍ — إغلاق الاتصال")
        } catch (e: SocketException) {
            // المستقبِل أغلق الاتصال وسط البث — طبيعيٌّ مع التقديم
            Log.d(TAG, "المستقبِل أغلق الاتصال: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "معالجة اتصالٍ فشلت", e)
            CrashLog.breadcrumb("NoorStream: اتصال فشل: ${e.javaClass.simpleName}")
        } finally {
            runCatching { sock.close() }
        }
    }

    /** قراءة رأس الطلب حتى CRLFCRLF بحدٍّ صريحٍ فلا استهلاكًا لانهائيًا */
    private fun readRequestHead(input: InputStream): List<String>? {
        val buffer = ByteArray(MAX_HEADER_BYTES)
        var filled = 0
        while (filled < MAX_HEADER_BYTES) {
            val n = input.read(buffer, filled, MAX_HEADER_BYTES - filled)
            if (n < 0) return null
            filled += n
            val text = String(buffer, 0, filled, Charsets.ISO_8859_1)
            val end = text.indexOf("\r\n\r\n")
            if (end >= 0) {
                return text.substring(0, end).split("\r\n")
            }
        }
        return null
    }

    /** انتظار جاهزية ملفٍ تنزيله الخلفية — فحص وجودٍ كل نصف ثانية */
    private fun waitForFile(file: File): Boolean {
        val deadline = System.currentTimeMillis() + WAIT_FOR_FILE_MS
        while (System.currentTimeMillis() < deadline) {
            if (file.exists() && file.length() > 0L) return true
            Thread.sleep(500)
        }
        return false
    }

    /** خدمة الملف الصوتي مع Range/206 الكامل وHEAD */
    private fun serveAudio(
        sock: Socket,
        input: InputStream,
        file: File,
        rangeHeader: String,
        headOnly: Boolean,
        label: String,
    ) {
        val total = file.length()
        var rangeStart = 0L
        var rangeEnd = total - 1
        var isRange = false
        if (rangeHeader.isNotBlank()) {
            val m = Regex("^bytes=([0-9]*)-([0-9]*)$").find(rangeHeader.trim())
            if (m != null) {
                val s = m.groupValues[1]
                val e = m.groupValues[2]
                when {
                    s.isNotEmpty() -> {
                        rangeStart = s.toLong()
                        rangeEnd = if (e.isNotEmpty()) e.toLong().coerceAtMost(total - 1) else total - 1
                    }
                    e.isNotEmpty() -> {
                        // لاحقة "-N": آخر N بايت
                        rangeStart = (total - e.toLong()).coerceAtLeast(0)
                        rangeEnd = total - 1
                    }
                }
                if (rangeStart > rangeEnd || rangeStart >= total) {
                    // 416 بمجالٍ خارج الملف
                    val out = sock.getOutputStream()
                    out.write(
                        ("HTTP/1.1 416 Range Not Satisfiable\r\n" +
                            "Content-Range: bytes */$total\r\n" +
                            "Content-Length: 0\r\nConnection: close\r\n\r\n").toByteArray(Charsets.ISO_8859_1),
                    )
                    out.flush()
                    Log.d(TAG, "416 لمجالٍ خارج الملف ($rangeHeader) — $label")
                    return
                }
                isRange = true
            }
            // رأس Range غير مفهوم؟ يُتجاهَل ويُخدم الملف كاملاً 200
        }

        val out = BufferedOutputStream(sock.getOutputStream(), CHUNK)
        val status = if (isRange) 206 else 200
        val head = StringBuilder()
        head.append("HTTP/1.1 ").append(status)
            .append(if (status == 206) " Partial Content" else " OK").append("\r\n")
        head.append("Content-Type: audio/mpeg\r\n")
        head.append("Accept-Ranges: bytes\r\n")
        if (isRange) {
            head.append("Content-Range: bytes $rangeStart-$rangeEnd/$total\r\n")
        }
        head.append("Content-Length: ").append(rangeEnd - rangeStart + 1).append("\r\n")
        head.append("Connection: close\r\n\r\n")
        out.write(head.toString().toByteArray(Charsets.ISO_8859_1))
        out.flush()

        Log.d(TAG, "بث $label ${if (isRange) "[$rangeStart-$rangeEnd]" else "كامل"}/$total")
        if (headOnly) return

        RandomAccessFile(file, "r").use { raf ->
            raf.seek(rangeStart)
            var remaining = rangeEnd - rangeStart + 1
            val buf = ByteArray(CHUNK)
            while (remaining > 0) {
                val want = minOf(remaining, buf.size.toLong()).toInt()
                val n = raf.read(buf, 0, want)
                if (n < 0) break
                out.write(buf, 0, n)
                remaining -= n
            }
            out.flush()
        }
    }

    /** ردٌّ نصيٌّ بسيط للأكواد غير الملفية */
    private fun writeSimple(sock: Socket, code: Int, reason: String) {
        runCatching {
            val out = sock.getOutputStream()
            out.write(
                ("HTTP/1.1 $code $reason\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
                    .toByteArray(Charsets.ISO_8859_1),
            )
            out.flush()
        }.onFailure { t -> Log.w(TAG, "كتابة ردٍّ $code فشلت", t) }
    }
}
