package com.sawan4art.noor.data.mushaf

import android.content.Context
import com.sawan4art.noor.domain.mushaf.MushafSurahs
import com.sawan4art.noor.domain.mushaf.QuranAudioMath
import com.sawan4art.noor.domain.mushaf.QuranReciters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
undefined
/**
 * مكتبة تنزيل أصوات القرآن.
 * EveryAyah هو المصدر الوحيد لكل القراء. تنزيل الآية والسورة يستخدمان
 * رابط EveryAyah نفسه، مع التحقق من MP3 والكتابة المؤقتة قبل الاعتماد.
 * التشغيل محلي من الملفات المكتملة فقط؛ لا توجد مرايا أو مصادر بديلة.
 */
object QuranAudioLibrary {

    /** عدد تنزيلات الآيات المتوازية من EveryAyah. */
    internal const val PARALLEL_AYAH_WORKERS = 6
    /** إيقاف الجولة الأولى مبكراً قبل إعادة تجربة كل الآيات المتبقية. */
    internal const val EARLY_ABORT_FAILURES = 8

    /** حالة تنزيل واحد (شيخ × سورة) أو المصحف كاملاً */
    data class DownloadState(
        /** معرّف الشيخ */
        val reciterId: String,
        /** السورة — صفر يعني المصحف كاملاً */
        val sura: Int,
        /** عدد الملفات المكتملة حتى الآن */
        val done: Int,
        /** العدد الكلي المتوقع */
        val total: Int,
        /** هل التنزيل يعمل الآن */
        val active: Boolean = true,
        /** رسالة خطأ أخيرة — فارغة تعني سلامة */
        val error: String = "",
        /**
         * طورٌ جارٍ يُعرض بجوار العدّاد (alpha62) — مثل «جارٍ تكملة
         * السورة من مرآة التطبيق — ٤٥٪» كي لا يبدو الشريط ساكناً
         * أثناء نزول الأصل الكبير.
         */
        val phase: String = "",
    ) {
        val fraction: Float get() = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
    }

    private val _downloads = MutableStateFlow<Map<String, DownloadState>>(emptyMap())

    /** التنزيلات الجارية/المنتهية — المفتاح «شيخ:سورة» وسورة ٠ للمصحف كله */
    val downloads: StateFlow<Map<String, DownloadState>> = _downloads

    /**
     * مجال التنزيل المستقل — حياة التطبيق لا حياة الشاشة؛ إغلاق اللوحة
     * أو صفحة الإعدادات أو المصحف لا يقتل تنزيلاً جارياً.
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // ===== طابور التنزيلات الدائم (alpha63) =====
    // **جذر «بعض الأصوات لا تُنزَّل»** (بلاغ المالك: «مازالت بعض الاصوات
    // لا يتم تنزيلها و تفشل حل المشكله من جذورها»): التنزيل يعيش في مجال
    // التطبيق لكن **العملية نفسها** لو قُتلت (الذاكرة أو المستخدم من
    // الريسنتس أو إعادة تشغيل الجهاز) مات التنزيل صامتاً بلا رسالةٍ ولا
    // استكمال — فيبدو «يفشل» مع أن المرآة سليمة (الفحص الآلي ٢١٦٦/٢١٦٦
    // أصلاً). الطابور الدائم في SharedPreferences يقرأه إقلاع التطبيق
    // فيستأنف كل تنزيلٍ متوقفٍ وحده، والحفظ قبل البدء والمسح بعد النهاية.
    private const val QUEUE_PREFS = "audio_downloads_queue"
    private const val QUEUE_KEY = "pending_json"

    /** إدخال الطابور — «شيخ:سورة» وسورة صفر للمصحف كله */
    private data class QueueEntry(val reciterId: String, val sura: Int)

    private fun queuePrefs(context: Context) =
        context.getSharedPreferences(QUEUE_PREFS, Context.MODE_PRIVATE)

    /** قراءة الطابور الحالي — الفاسد يسير بأمان إلى لا شيء */
    private fun queueLoad(context: Context): List<QueueEntry> =
        runCatching {
            org.json.JSONArray(queuePrefs(context).getString(QUEUE_KEY, "[]")).let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val r = o.optString("r")
                    val s = o.optInt("s", -1)
                    if (r.isNotBlank() && s in 0..114) QueueEntry(r, s) else null
                }
            }
        }.getOrDefault(emptyList())

    private fun queueSave(context: Context, entries: List<QueueEntry>) {
        val arr = org.json.JSONArray()
        entries.forEach { arr.put(org.json.JSONObject().put("r", it.reciterId).put("s", it.sura)) }
        queuePrefs(context).edit().putString(QUEUE_KEY, arr.toString()).apply()
    }

    private fun queueAdd(context: Context, entry: QueueEntry) {
        queueSave(context, queueLoad(context).filter { it != entry } + entry)
    }

    private fun queueRemove(context: Context, entry: QueueEntry) {
        queueSave(context, queueLoad(context).filter { it != entry })
    }

    /**
     * استكمال ما توقف — يُنادى من إقلاع التطبيق: كل إدخالٍ في الطابور
     * يُعاد إطلاقه في مجال التطبيق نفسه (والسور المتاحة تُتخطى كعادتها
     * فالاستكمال من حيث توقف). خطأٌ في إدخالٍ لا يمنع بقية الطابور.
     */
    fun resumePending(context: Context) {
        val pending = queueLoad(context)
        if (pending.isEmpty()) return
        val appContext = context.applicationContext
        scope.launch {
            val counts = runCatching {
                (1..114).associateWith { MushafDb.surahAyahCount(appContext, it) }
            }.getOrDefault(emptyMap())
            for (entry in pending) {
                // لا تُعاد إطلاقَ تنزيلٍ يعمل أصلاً (start يعيد نافجه نفسه)
                runCatching {
                    start(appContext, entry.reciterId, entry.sura, counts)
                }
            }
        }
    }

    /** تنزيلات الجري — مفتاحها «شيخ:سورة» وواحد فقط لكل مفتاح */
    private val running = ConcurrentHashMap<String, Deferred<Boolean>>()

    /** قفل واحد لكل ملف آية لمنع تنافس تنزيل السورة مع تشغيل الآية نفسها. */
    private val ayahFileLocks = ConcurrentHashMap<String, Any>()

    /** مجلد صوت القرآن للشيخ — خارجي خاص التطبيق، والقياس بالبايت دائم */
    fun reciterDir(context: Context, reciterId: String): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "quran_audio/$reciterId")
    }

    /** ملف آية الشيخ المحلي — موجودٌ أم لا يعرف المُنادي بنفسه */
    fun ayahFile(context: Context, reciterId: String, sura: Int, ayah: Int): File =
        File(reciterDir(context, reciterId), QuranAudioMath.ayahFileName(sura, ayah))

    /**
     * **بصمة الصوت السحرية** — v1.100 الإصلاح الجذري الثاني لبلاغ المالك
     * («سوره الفاتحه في بعض الاصوات لا تعمل صوتيا ولا اعلم باقي السور
     * التي لا تعمل **بالرغم من تنزيل صوت السوره**»): الفحص الحي بأربعمئة
     * طلبٍ أثبت أن **كل المصادر سليمة والفاتحة حيّة لكل الشيوخ** — فالجذر
     * ليس في الشبكة بل في قبولنا أيَّ استجابةٍ 200 بحجمٍ أكبر من صفرٍ
     * كملفٍ صوتيٍّ مكتمل: شبكةٌ تحجب المصدرَ تردّ **بصفحة HTML كود 200**
     * فتُحفظ صفحةٌ بالغةٌ باسم mp3 وتُحسب الآية «منزّلةً» ثم يفشل المشغّل
     * صوتياً — والصمتُ كاملٌ لا رسالة. الآن بصمة البايتات الأولى الحاكمة
     * (المتّفق عليها بين مطوّري مشغّلات الوسائط: توقّع النمط لا الامتداد):
     * «ID3» وسم ID3v2 أو 0xFF 0xE0 مزامنة إطار MPEG — وكل غريبٍ (HTML
     * يبدأ بـ«<»، JSON، صفحة اعتراض) يُرفض ولا يُحفظ أبداً. دالةٌ نقيةٌ
     * تُختبر آلياً.
     */
    /** البحث عن رأس إطار MPEG صالح — وجود ID3 وحده لا يثبت أن الملف يحتوي صوتاً. */
    internal fun sniffAudio(b: ByteArray, n: Int): Boolean {
        if (n < 4) return false
        for (i in 0..(n - 4)) {
            if ((b[i].toInt() and 0xFF) != 0xFF) continue
            val second = b[i + 1].toInt() and 0xFF
            val third = b[i + 2].toInt() and 0xFF
            if ((second and 0xE0) != 0xE0) continue
            val mpegVersion = (second shr 3) and 0x03
            val layer = (second shr 1) and 0x03
            val bitrateIndex = (third shr 4) and 0x0F
            val sampleRateIndex = (third shr 2) and 0x03
            if (mpegVersion != 0x01 && layer != 0 && bitrateIndex in 1..14 && sampleRateIndex != 0x03) {
                return true
            }
        }
        return false
    }

    /** هل الملف يحوي إطار MP3 فعلياً بعد وسم ID3، وليس صفحة HTML أو ملفاً مبتوراً؟ */
    internal fun isAudioFile(f: File): Boolean {
        if (!f.isFile || f.length() < 128L) return false
        return runCatching {
            RandomAccessFile(f, "r").use { raf ->
                var audioOffset = 0L
                val header = ByteArray(10)
                val headerBytes = raf.read(header)
                if (
                    headerBytes >= 10 &&
                    header[0] == 0x49.toByte() &&
                    header[1] == 0x44.toByte() &&
                    header[2] == 0x33.toByte()
                ) {
                    // حجم ID3v2 مكتوب بصيغة synchsafe؛ تخطّيه للوصول لأول إطار صوت.
                    val tagSize =
                        ((header[6].toInt() and 0x7F) shl 21) or
                        ((header[7].toInt() and 0x7F) shl 14) or
                        ((header[8].toInt() and 0x7F) shl 7) or
                        (header[9].toInt() and 0x7F)
                    val footer = if ((header[5].toInt() and 0x10) != 0) 10L else 0L
                    audioOffset = 10L + tagSize.toLong() + footer
                }
                if (audioOffset < 0L || audioOffset + 4L > raf.length()) return@use false
                raf.seek(audioOffset)
                val bytes = ByteArray(minOf(64L * 1024L, raf.length() - audioOffset).toInt())
                val count = raf.read(bytes)
                sniffAudio(bytes, count)
            }
        }.getOrDefault(false)
    }

    /** هل آية الشيخ موجودة بالجهاز؟ — **والتالفةُ تُعتبر غائبة** فتُعاد
     *  تنزيلها تلقائياً من طرقها دون أي إجراءٍ من المستخدم */
    fun hasAyah(context: Context, reciterId: String, sura: Int, ayah: Int): Boolean =
        isAudioFile(ayahFile(context, reciterId, sura, ayah))

    /** حذف آية ثبت فشل فكّها، تحت القفل نفسه المستخدم في كل مسارات التنزيل. */
    fun invalidateAyah(context: Context, reciterId: String, sura: Int, ayah: Int): Boolean {
        val target = ayahFile(context, reciterId, sura, ayah)
        val lock = ayahFileLocks.computeIfAbsent(target.absolutePath) { Any() }
        return synchronized(lock) {
            !target.exists() || target.delete()
        }
    }

    /**
     * مسار آية الشيخ **المحمَّل على الجهاز فقط** — null إن غاب الملف
     * (توجيه المالك alpha56: لا بثٌّ من الشبكة، كل الأصوات تحميلٌ
     * من المستخدم) — والمشغّل يطلب تنزيلَ الغائب قبل تشغيله.
     */
    fun localAyahPath(context: Context, reciterId: String, sura: Int, ayah: Int): String? {
        val local = ayahFile(context, reciterId, sura, ayah)
        return if (isAudioFile(local)) local.absolutePath else null
    }

    /** عدد ملفات السورة الموجودة فعلاً على القرص — مصدر العرض الوحيد */
    fun surahDownloadedCount(context: Context, reciterId: String, sura: Int, surahAyahCount: Int): Int {
        var n = 0
        for (ayah in 1..surahAyahCount.coerceAtLeast(0)) {
            if (hasAyah(context, reciterId, sura, ayah)) n++
        }
        return n
    }

    /** عدد ملفات الشيخ كلها على القرص — لصف القائمة وعرض الحجم */
    fun totalDownloadedCount(context: Context, reciterId: String): Int {
        val dir = reciterDir(context, reciterId)
        if (!dir.isDirectory) return 0
        return dir.listFiles()?.count { it.isFile && it.extension == "mp3" && isAudioFile(it) } ?: 0
    }

    /** مجموع بايتات صوت الشيخ على القرص */
    fun totalBytes(context: Context, reciterId: String): Long {
        val dir = reciterDir(context, reciterId)
        if (!dir.isDirectory) return 0L
        return dir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    }

    /** مفتاح حالة التنزيل في الخريطة */
    private fun key(reciterId: String, sura: Int) = "$reciterId:$sura"

    /** هل هذا التنزيل يعمل الآن؟ */
    fun isActive(reciterId: String, sura: Int): Boolean =
        _downloads.value[key(reciterId, sura)]?.active == true

    /**
     * بدء تنزيل سورة — أو المصحف كاملاً بسورة صفر — **في مجال التطبيق**:
     * يكمل لو أُغلقت الشاشة كلها، وإن كان هو أصلاً جارياً أُعيد نافجه
     * نفسه فلا يتضاعف. المُنادي إن أراد انتظار الاكتمال awaits النافج.
     */
    fun start(context: Context, reciterId: String, sura: Int, surahCounts: Map<Int, Int>): Deferred<Boolean> {
        val stateKey = key(reciterId, sura)
        val appContext = context.applicationContext
        // الطابور الدائم — لو ماتت العملية يُستأنف من إقلاع التطبيق (alpha63)
        queueAdd(appContext, QueueEntry(reciterId, sura))
        return synchronized(running) {
            running[stateKey] ?: scope.async {
                try {
                    downloadInternal(appContext, reciterId, sura, surahCounts, stateKey)
                } finally {
                    running.remove(stateKey)
                    // اكتمل أو أوقفه المستخدم — خرج من الطابور؛ الموت
                    // المفاجئ للعملية وحده هو الذي يُبقيه للاستكمال
                    runCatching { queueRemove(appContext, QueueEntry(reciterId, sura)) }
                }
            }.also { running[stateKey] = it }
        }
    }

    /**
     * تنزيل سورة أو المصحف كاملاً. كل آية تأتي من EveryAyah فقط،
     * والملفات المكتملة تُتخطى عند الاستكمال.
     */
    private suspend fun downloadInternal(
        context: Context,
        reciterId: String,
        sura: Int,
        surahCounts: Map<Int, Int>,
        stateKey: String,
    ): Boolean {
        val reciter = QuranReciters.byId(reciterId)
        val dir = reciterDir(context, reciterId)
        dir.mkdirs()


        // قائمة العمل: سورة واحدة أو ١١٤ للمصحف كامل
        val surahs = if (sura in 1..114) listOf(sura) else (1..114)
        val total = surahs.sumOf { QuranAudioMath.surahFileCount(it, surahCounts[it] ?: 0) }
        val done = java.util.concurrent.atomic.AtomicInteger(0)
        var failed = 0
        var cancelled = false

        fun publish(active: Boolean, error: String = "", phase: String = "") {
            _downloads.value = _downloads.value + (
                stateKey to DownloadState(
                    reciterId = reciterId, sura = sura,
                    done = done.get(), total = total, active = active, error = error,
                    phase = phase,
                )
                )
        }
        publish(active = true)

        // فحص المساحة قبل أي بايت (alpha63): جهازٌ ممتلئٌ هو أصلٌ شائع
        // لبلاغ «يفشل ولا يكمل» — الرسالة الآن صريحة بدل تعذّرٍ غامض
        val neededBytes = if (sura == 0) 150_000_000L else 15_000_000L
        val usable = runCatching { dir.usableSpace }.getOrDefault(Long.MAX_VALUE)
        if (usable in 0 until neededBytes) {
            publish(
                active = false,
                error = "مساحة التخزين شارفت على الامتلاء — امسح تنزيلاً " +
                    "لا تستعمله أو ملفات أخرى ثم أعد المحاولة",
            )
            return false
        }

        outer@ for (s in surahs) {
            val count = QuranAudioMath.surahFileCount(s, surahCounts[s] ?: 0)
            val base = done.get()
            fun recount() {
                done.set(base + surahDownloadedCount(context, reciterId, s, count))
            }

            // تنزيل الآيات الناقصة من EveryAyah فقط.
            val missing1 = missingAyahs(context, reciterId, s, count)
            if (missing1.isNotEmpty()) {
                runParallelAyahs(
                    context, reciter, dir, reciterId, s, missing1,
                    abortLimit = EARLY_ABORT_FAILURES,
                    onProgress = { publish(active = true) },
                    onError = { failedCount ->
                        // سبب الفشل يُرى — والمساحة الممتلئة أول المشتبهات
                        val spaceTight = runCatching { dir.usableSpace }
                            .getOrDefault(Long.MAX_VALUE) < 50_000_000L
                        publish(
                            active = true,
                            error = when {
                                spaceTight -> "مساحة التخزين شارفت على الامتلاء — " +
                                    "امسح ملفات ثم أعد المحاولة لتكملة المتبقي"
                                else -> "تعذّر " + MushafSurahs.arabicDigits(failedCount) +
                                    " آية حتى الآن — التنزيل يُكمل وإعادة الضغطة تكملتها"
                            },
                        )
                    },
                )
                recount()
                publish(active = true)
            }
            cancelled = cancelled || !kotlinx.coroutines.currentCoroutineContext().isActive
            if (cancelled) break@outer

            // الجولة الأخيرة تعيد تجربة كل آية لم تكتمل بعد الاستسلام المبكر.
            val missing3 = missingAyahs(context, reciterId, s, count)
            if (missing3.isNotEmpty()) {
                runParallelAyahs(
                    context, reciter, dir, reciterId, s, missing3,
                    abortLimit = 0,
                    onProgress = { publish(active = true) },
                    onError = { /* الحساب النهائي يغطي البقية */ },
                )
                recount()
                publish(active = true)
            }
            cancelled = cancelled || !kotlinx.coroutines.currentCoroutineContext().isActive
            if (cancelled) break@outer
            failed += count - surahDownloadedCount(context, reciterId, s, count)
        }
        val message = if (cancelled || failed <= 0) {
            ""
        } else {
            // فحص EveryAyah بطريقتَي الاتصال المتاحتين لعرض سبب الفشل.
            withContext(Dispatchers.IO) {
                val probeSura = surahs.last()
                val probeAyah = missingAyahs(context, reciterId, probeSura, 1)
                    .firstOrNull() ?: 1
                                runCatching {
                    failureWithDiagnosis(
                        failed,
                        diagnoseSources(context, reciter, probeSura, probeAyah),
                    )
                }.getOrDefault(
                    "اكتمل مع تعذُّر ${MushafSurahs.arabicDigits(failed)} آية" +
                        " — أعد المحاولة لتكملتها، والمحمّل باقٍ بلا مس",
                )
            }
        }
        publish(active = false, error = message)
        return !cancelled && failed == 0
    }

    /** قرار الاستسلام المبكر — دالةٌ نقية تُختبر: نجاحٌ صفرٌ وفشلٌ بلغ الحد
     *  يعني شبكةً غير مجدية، وأي نجاحٍ واحدٍ يلغي الاستسلام فالمصدر حيّ */
    internal fun shouldAbortPerAyah(successes: Int, failures: Int, limit: Int): Boolean =
        limit > 0 && successes == 0 && failures >= limit

    /** الآيات الغائبة من القرص لهذه السورة — الموجودة كاملةً لا تُمسّ */
    private fun missingAyahs(context: Context, reciterId: String, sura: Int, count: Int): List<Int> =
        (1..count).filter { ayah ->
            val f = ayahFile(context, reciterId, sura, ayah)
            !isAudioFile(f)
        }

    /**
     * مرورٌ موازٍ على آياتٍ معطاة — كل آيةٍ عاملةٌ مستقلة بعمّال
     * [PARALLEL_AYAH_WORKERS]، والموجودة على القرص تُتخطى (المرور
     * يُستدعى بالغائبة فقط)، والفاشلة تُعاد حتى ثلاثٍ ثم تُحصى ولا
     * تُميت البقية. إلغاء النافج يوقف كل العمال، و[abortLimit] > 0
     * يوقف المرور حين نجاحٌ صفرٌ وفشلٌ بلغ الحد (استسلامٌ مبكرٌ
     * يوقف الجولة الأولى قبل إعادة تجربة الآيات المتبقية).
     * يرجع عدد الناجح في هذا المرور.
     */
    private suspend fun runParallelAyahs(
        context: Context,
        reciter: QuranReciters.Reciter,
        dir: File,
        reciterId: String,
        sura: Int,
        ayahs: List<Int>,
        abortLimit: Int,
        onProgress: () -> Unit,
        onError: (Int) -> Unit,
    ): Int {
        if (ayahs.isEmpty()) return 0
        val successes = java.util.concurrent.atomic.AtomicInteger(0)
        val failures = java.util.concurrent.atomic.AtomicInteger(0)
        kotlinx.coroutines.coroutineScope {
            val semaphore = kotlinx.coroutines.sync.Semaphore(PARALLEL_AYAH_WORKERS)
            for (ayah in ayahs) {
                launch {
                    semaphore.withPermit {
                        if (!kotlinx.coroutines.currentCoroutineContext().isActive) return@withPermit
                        if (shouldAbortPerAyah(successes.get(), failures.get(), abortLimit)) {
                            return@withPermit
                        }
                        val target = ayahFile(context, reciterId, sura, ayah)
                        var ok = withContext(Dispatchers.IO) {
                            fetchAyahFile(context, reciter, sura, ayah)
                        }
                        for (attempt in 1..2) {
                            if (ok) break
                            if (!kotlinx.coroutines.currentCoroutineContext().isActive) return@withPermit
                            delay(1_500L * attempt)
                            ok = withContext(Dispatchers.IO) {
                                fetchAyahFile(context, reciter, sura, ayah, target, allowZip = false)
                            }
                        }
                        if (ok) {
                            successes.incrementAndGet()
                            onProgress()
                        } else {
                            failures.incrementAndGet()
                            onError(failures.get())
                        }
                    }
                }
            }
        }
        return successes.get()
    }

    /** تنزيل آية واحدة من EveryAyah فقط، مع قفل يمنع الكتابة المتزامنة. */
    private fun fetchAyahFile(
        context: Context,
        reciter: QuranReciters.Reciter,
        sura: Int,
        ayah: Int,
        target: File,
    ): Boolean {
        val lock = ayahFileLocks.computeIfAbsent(target.absolutePath) { Any() }
        return synchronized(lock) {
            // قد يكون مسار تنزيلٍ آخر (التشغيل أو تنزيل السورة) أكمل الملف أثناء انتظار القفل.
            if (isAudioFile(target)) {
                true
            } else {
                val url = QuranReciters.ayahUrl(reciter, sura, ayah)
                val appDownloaded = downloadViaAppStack(
                    url, target, connectTimeoutMs = 10_000, readTimeoutMs = 30_000,
                )
                downloaded = appDownloaded || DownloadStack.fetchViaManager(
                    context, url, target, waitTimeoutMs = 20_000L,
                )
                downloaded
                downloaded
            }
        }
    }

    /** جلب آية واحدة عند الطلب؛ لا يُستخدم أي مصدر سوى EveryAyah. */
    suspend fun fetchSingleAyah(context: Context, reciterId: String, sura: Int, ayah: Int): Boolean =
        withContext(Dispatchers.IO) {
            val reciter = QuranReciters.byId(reciterId)
            val target = ayahFile(context, reciterId, sura, ayah)
            if (isAudioFile(target)) return@withContext true

            // التشغيل يطلب آية واحدة: نحمّل ملفها فقط من المصدر الأسرع.
            // لا ننزّل ZIP قد يصل إلى 100+ MB لمجرد تشغيل آية؛ تنزيل
            // السورة المضغوطة يظل احتياطياً في مسار تنزيل السورة نفسه.
            fetchAyahFile(
                context = context,
                reciter = reciter,
                sura = sura,
                ayah = ayah,
                target = target,
            )
        }

    /** تنزيل رابطٍ إلى الملف الهدف — false لأي عطلٍ أو ردٍّ غير سليم */
    /**
     * فحص مصدرٍ حيٍّ بطلبٍ مقطعيٍّ قصيرٍ — للتشخيص لا للتنزيل: عند فشل
     * سورةٍ كاملةٍ يُسأل كل طريقٍ من طرق الشيخ عن حيويته فيُعرض الناتج
     * للمستخدم في رسالة الفشل، فتُعرف شبكةُ المالك الحقيقية من بلاغه
     * بلا تخمينٍ أعمى (v1.87 — ستة إصداراتٍ من التخمين كافية).
     */
    internal fun probeSource(url: String): Boolean = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("Range", "bytes=0-65535")
            setRequestProperty("User-Agent", DownloadStack.userAgent())
            setRequestProperty("Accept", "audio/mpeg,audio/*;q=0.9,*/*;q=0.8")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching false
            val contentType = (conn.contentType ?: "").lowercase()
            if (
                contentType.contains("text/") ||
                contentType.contains("application/json") ||
                contentType.contains("application/xhtml")
            ) return@runCatching false
            conn.inputStream.use { input ->
                val prefix = ByteArray(64 * 1024)
                val count = input.read(prefix)
                count >= 3 && (
                    (prefix[0] == 0x49.toByte() && prefix[1] == 0x44.toByte() && prefix[2] == 0x33.toByte()) ||
                        sniffAudio(prefix, count)
                    )
            }
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    /** تشخيص رابط EveryAyah الوحيد عبر اتصال التطبيق ومدير تنزيل أندرويد. */
    internal fun diagnoseSources(
        context: Context,
        reciter: QuranReciters.Reciter,
        sura: Int,
        ayah: Int,
    ): List<Pair<String, Boolean>> {
        val url = QuranReciters.ayahUrl(reciter, sura, ayah)
        val appAlive = probeSource(url)
        val managerAlive = DownloadStack.probe(context, url).contains("النظام: ✓")
        return listOf(
            "EveryAyah (اتصال التطبيق)" to appAlive,
            "EveryAyah (مدير التنزيل)" to managerAlive,
        )
    }

    /**
     * رسالة الفشل بالتشخيص    }

    /**
     * رسالة الفشل بالتشخيص — نقيةٌ للاختبار: «اكتمل مع تعذُّر N آية»
     * ثم حالة كل طريقٍ حيٌّ أو ميتٌ على شبكة المستخدم بعلامةٍ واضحة،
     * ونصيحةٌ واحدةٌ عمليةٌ بحسب ما حيَّ من الطرق.
     */
    internal fun failureWithDiagnosis(
        failedCount: Int,
        probes: List<Pair<String, Boolean>>,
    ): String {
        val states = probes.joinToString(" • ") { (name, alive) ->
            "$name ${if (alive) "✓" else "✗"}"
        }
        val aliveCount = probes.count { it.second }
        val advice = when {
            aliveCount == 0 -> " — تعذّر الوصول إلى EveryAyah من طريقتَي التنزيل؛ جرّب شبكةً أخرى ثم أعد المحاولة"
            aliveCount < probes.size -> " — أعد المحاولة؛ إحدى طريقتَي التنزيل ما زالت تعمل"
            else -> " — أعد المحاولة لتكملة الآيات المتبقية"
        }
        return "اكتمل مع تعذُّر ${MushafSurahs.arabicDigits(failedCount)} آية — حالة EveryAyah: $states$advice"
    }

    /**
     * **v1.93 — بلاغ المالك: «مشكله الاربع اصوات لسه مفيش ايه واحده
     * بتتحمل منهم … جرب تشغلهم بنفس الطريقه اللي البقاي شغال بيهم»** —
     * تنزيلٌ بطريقين متتاليين: مخّ التطبيق أولاً، وعند فشله على شبكةٍ
     * ما **مدير تنزيل النظام DownloadManager** نفسه الذي تنزل به
     * تحديثاتُ التطبيق من النطاق المضمون على شبكة المالك بنجاحٍ في كل
     * إصدار — فالطريق الذي يعمل على جهازه صار طريقَ الآيات أيضاً.
     */
    private fun downloadTo(context: Context, url: String, target: File): Boolean =
        downloadViaAppStack(url, target) ||
            DownloadStack.fetchViaManager(context, url, target)

    private fun downloadViaAppStack(
        url: String,
        target: File,
        connectTimeoutMs: Int = 20_000,
        readTimeoutMs: Int = 60_000,
    ): Boolean {
        var failReason = ""
        val parent = target.parentFile ?: return false
        val tmp = File(parent, "${target.name}.part")
        val ok = try {
            parent.mkdirs()
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", DownloadStack.userAgent())
                setRequestProperty("Accept", "audio/mpeg,audio/*;q=0.9,*/*;q=0.8")
                setRequestProperty("Referer", "https://everyayah.com/")
                setRequestProperty("Cache-Control", "no-cache")
                useCaches = false
            }
            try {
                conn.connect()
                val code = conn.responseCode
                if (code !in 200..299 || code == HttpURLConnection.HTTP_PARTIAL) {
                    failReason = "HTTP $code"
                    tmp.delete()
                    false
                } else {
                    val contentType = (conn.contentType ?: "").lowercase()
                    val textish = contentType.contains("text/") ||
                        contentType.contains("application/json") ||
                        contentType.contains("application/xhtml")
                    if (textish) {
                        failReason = "رد غير صوتي ($contentType)"
                        tmp.delete()
                        false
                    } else {
                        val expectedLength = conn.contentLengthLong
                        val copied = conn.inputStream.use { input ->
                            tmp.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (expectedLength > 0L && copied != expectedLength) {
                            failReason = "حجم ناقص: $copied من $expectedLength"
                            tmp.delete()
                            false
                        } else if (!isAudioFile(tmp)) {
                            failReason = "محتوى بلا بصمة صوت"
                            tmp.delete()
                            false
                        } else {
                            finalizeDownloadFile(tmp, target).also { finalized ->
                                if (!finalized) failReason = "فشل نقل الملف المؤقت إلى المسار النهائي"
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            failReason = t.javaClass.simpleName
            tmp.delete()
            false
        }
        if (!ok) {
            com.sawan4art.noor.util.CrashLog.breadcrumb("مخّ التطبيق ✗ $failReason $url")
        }
        return ok
    }

    /**
     * إنهاء تنزيلٍ ناجح: المؤقت المكتمل يُسمّى نهائياً والحكم من حجمة
     * **قبل** النقل — دالة نقية لاختبار الوحدة (عقد alpha58: التنزيل
     * الناجح يرجع true بلا استثناء، وقرار النجاح قبل النقل لا بعده).
     */
    internal fun finalizeDownloadFile(tmp: File, target: File): Boolean {
        if (tmp.length() <= 0L) {
            tmp.delete()
            return false
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.delete()
            return false
        }
        return target.isFile && target.length() > 0L
    }

    /** إيقاف تنزيل جارٍ — بلا مسحٍ لما اكتمل منه */
    fun cancel(reciterId: String, sura: Int) {
        running[key(reciterId, sura)]?.cancel()
        val current = _downloads.value[key(reciterId, sura)]
        if (current != null) {
            _downloads.value = _downloads.value + (
                key(reciterId, sura) to current.copy(active = false)
                )
        }
    }

    /** مسح سورة الشيخ من الجهاز — ملفات آياتها المسطّحة في مجلد الشيخ */
    fun deleteSurah(context: Context, reciterId: String, sura: Int, surahAyahCount: Int) {
        for (ayah in 1..surahAyahCount.coerceAtLeast(0)) {
            ayahFile(context, reciterId, sura, ayah).delete()
        }
    }

    /** مسح صوت الشيخ كله — مجلده من الجذور */
    fun deleteReciter(context: Context, reciterId: String) {
        cancel(reciterId, 0)
        for (s in 1..114) cancel(reciterId, s)
        reciterDir(context, reciterId).deleteRecursively()
    }

    /**
     * مسح كل أصوات القرآن من الجهاز — تنهار كل الحالات النشطة معه.
     * نادر الاستعمال من واجهة المكتبة نفسها (زر مسح الكل).
     */
    fun deleteAll(context: Context) {
        for (reciter in QuranReciters.ALL) deleteReciter(context, reciter.id)
        _downloads.value = emptyMap()
    }
}
