package com.sawan4art.noor.data.mushaf

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * مدير قواعد القرّاء المحلية — مصدر روابط التلاوة الوحيد (توجيه المالك
 * 2026-12-15: «إزالة مولد الروابط نهائيًا… الاعتماد الكامل على ٣٠ ملف
 * قاعدة SQLite محلية، ملفٌّ لكل قارئ»). كل ملفٍ في
 * `assets/reciters_db/{reciterKey}.db` بجدوليه:
 *  • `meta(key, value)` — reciter_key وname_ar وfolder وbase_url
 *    وtotal_ayahs وschema_version
 *  • `ayahs(surah, ayah, url)` — ٦٢٣٦ صفًّا وعمود `url` فيه الرابط
 *    الكامل الجاهز لملف MP3.
 *
 * عقد الإزالة: **لا يُبنى أي رابطٍ في الكود** — لا قوالب ولا مجلدات
 * ولا صيغ أسماء؛ الرابط يُقرأ من عمود `url` كما كُتب في القاعدة، وما
 * غيبه صفُّ آيةٍ يُعاد كـnull فيسير المستدعى بأمان (فشلٌ صريحٌ ببصمةٍ
 * في دفتر الأعطال لا رابطٌ مُختلَق).
 *
 * • **النسخ مرةً واحدةً** — [ensureDbCopied] تنقل الملف من الأصول إلى
 *   مجال قواعد التطبيق عند أول استعمال، وتعيد النسخ إن اختلف حجم
 *   الملف المثبَّت عن الأصل (تحديث التطبيق يشحن قواعد أحدث) — والنسخة
 *   تُكتب باسمٍ مؤقتٍ ثم تُنقل فلا يُفتح ملفٌ ناقصٌ قط.
 * • **القراءة للقراءة فقط** — [openDb] بـOPEN_READONLY على ملف النسخة.
 * • **ذاكرة جلسة** — روابط السورة تُقرأ مرةً ثم تُخدَّم من الذاكرة
 *   فلا تُفتح القاعدة مع كل آية؛ والمسح عند مسح صوت القارئ من الجهاز.
 *
 * كل الدوال متزامنةٌ (تُستدعى من Dispatchers.IO عند منادييها) ولا
 * تبدّل المجال بنفسها، وآمنةٌ من أي خيطٍ بالتزامن.
 */
object ReciterDatabaseManager {

    private const val TAG = "ReciterDbManager"

    /** مجلد الأصول الذي يحوي ملفات القراء الثلاثين */
    private const val ASSETS_DIR = "reciters_db"

    /** ذاكرة الجلسة — «مفتاح القاعدة:السورة» ← روابط آياتها بترتيبها */
    private val session = ConcurrentHashMap<String, List<String>>()

    /** ملف قاعدة القارئ داخل مجال قواعد التطبيق */
    private fun dbFile(context: Context, reciterKey: String): File =
        context.getDatabasePath("$reciterKey.db")

    /**
     * نسخ ملف القاعدة من الأصول إلى مجال التطبيق عند أول استعمال فقط —
     * وإن وُجد مثبَّتٌ قديمٌ باحجمٍ مختلفٍ عن الأصل أُعيدت نسخه (ملفات
     * التطبيق الأحدث تشحن قواعدٍ أحدث). مفتاحٌ لا ملفَّ له في الأصول
     * يسير بأمانٍ بلا نسخ.
     */
    fun ensureDbCopied(context: Context, reciterKey: String) {
        val out = dbFile(context, reciterKey)
        val source = runCatching {
            context.assets.open("$ASSETS_DIR/$reciterKey.db")
        }.getOrNull()
        if (source == null) {
            Log.w(TAG, "لا ملف قاعدةٍ في الأصول للمفتاح $reciterKey")
            return
        }
        source.use { input ->
            val assetSize = runCatching {
                context.assets.openFd("$ASSETS_DIR/$reciterKey.db").length
            }.getOrNull() ?: -1L
            if (out.isFile && out.length() > 0L &&
                (assetSize <= 0L || out.length() == assetSize)
            ) return // منسوخةٌ سليمة من قبل — عند أول استعمال فقط تُنسخ
            out.parentFile?.mkdirs()
            val tmp = File(out.parentFile, "${out.name}.tmp")
            tmp.outputStream().use { output -> input.copyTo(output) }
            if (out.exists()) out.delete()
            if (!tmp.renameTo(out)) {
                tmp.delete()
                Log.e(TAG, "فشل تثبيت قاعدة القارئ $reciterKey")
            }
        }
    }

    /** فتح قاعدة القارئ للقراءة فقط — بنسخها عند غيابها أولًا */
    fun openDb(context: Context, reciterKey: String): SQLiteDatabase {
        ensureDbCopied(context, reciterKey)
        return SQLiteDatabase.openDatabase(
            dbFile(context, reciterKey).absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )
    }

    /**
     * رابط آية القارئ من قاعدته كما هو — null إن غاب الصف أو تعذّرت
     * القراءة (لا يُبنى بديلٌ قط).
     */
    fun getAyahUrl(context: Context, reciterKey: String, surah: Int, ayah: Int): String? {
        if (surah !in 1..114 || ayah < 1) return null
        return getSurahUrls(context, reciterKey, surah).getOrNull(ayah - 1)
    }

    /**
     * روابط آيات السورة كلها بترتيب الآيات — من ذاكرة الجلسة أولًا ثم
     * من القاعدة بـ`ORDER BY ayah ASC`، والقائمة تُخدَّم للجلسة كي لا
     * تُفتح القاعدة مع كل آية. الفشل يعود قائمةً فارغةً مع سجلٍّ.
     */
    fun getSurahUrls(context: Context, reciterKey: String, surah: Int): List<String> {
        val safeSurah = surah.coerceIn(1, 114)
        val key = "$reciterKey:$safeSurah"
        session[key]?.let { return it }
        val urls = runCatching {
            openDb(context, reciterKey).use { db ->
                db.rawQuery(
                    "SELECT url FROM ayahs WHERE surah = ? ORDER BY ayah ASC",
                    arrayOf(safeSurah.toString()),
                ).use { cursor ->
                    val column = cursor.getColumnIndexOrThrow("url")
                    val list = ArrayList<String>(cursor.count)
                    while (cursor.moveToNext()) list += cursor.getString(column)
                    list
                }
            }
        }.getOrElse {
            Log.e(TAG, "فشل قراءة سورة $safeSurah من قاعدة $reciterKey: ${it.message}")
            emptyList()
        }
        if (urls.isNotEmpty()) session[key] = urls
        return urls
    }

    /**
     * جدول meta للقارئ كاملاً — reciter_key وname_ar وfolder وbase_url
     * وtotal_ayahs وschema_version، أو خريطةٌ فارغةٍ عند التعذر.
     */
    fun getMeta(context: Context, reciterKey: String): Map<String, String> = runCatching {
        openDb(context, reciterKey).use { db ->
            db.rawQuery("SELECT key, value FROM meta", null).use { cursor ->
                val k = cursor.getColumnIndexOrThrow("key")
                val v = cursor.getColumnIndexOrThrow("value")
                var map = emptyMap<String, String>()
                while (cursor.moveToNext()) {
                    map = map + (cursor.getString(k) to cursor.getString(v))
                }
                map
            }
        }
    }.getOrElse {
        Log.e(TAG, "فشل قراءة meta من قاعدة $reciterKey: ${it.message}")
        emptyMap()
    }

    /** الاسم العربي للقارئ من جدول meta — أو null إن غاب */
    fun getReciterName(context: Context, reciterKey: String): String? =
        getMeta(context, reciterKey)["name_ar"]

    /**
     * مسح ذاكرة الجلسة — بقارئٍ بعينه عند مسح صوته من الجهاز، أو بالكل
     * عند تبديل القواعد. الروابط نفسها لا تتغير بجلستين، والمسح للنظافة
     * وحده.
     */
    fun clearCache(reciterKey: String? = null) {
        if (reciterKey == null) {
            session.clear()
        } else {
            session.keys.removeAll { it.startsWith("$reciterKey:") }
        }
    }
}
