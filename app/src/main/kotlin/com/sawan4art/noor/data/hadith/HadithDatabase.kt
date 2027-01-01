package com.sawan4art.noor.data.hadith

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.sawan4art.noor.util.CrashLog
import java.io.File
import kotlinx.coroutines.runBlocking

/**
 * قاعدة مكتبة الأحاديث — Room فوق ملف SQLite جاهز في الـ Assets:
 *
 * databases/hadiths.db مولَّد بواسطة scripts/build_hadith_db.py (الجذر
 * /home/z/my-project/scripts) من بيانات **isnady-data** المفتوحة
 * (ترخيص Unlicense لكل كتاب) ويحوي ٢٩٨١٥ حديثاً من خمسة كتب بفهرس
 * **FTS5** خارجي المحتوى (fts_hadiths + مشغّلات مزامنة) وفهارس كاملة.
 *
 * **v7 — محرك SQLite المدمج (BundledSQLiteDriver)**: أندرويد لا يبني
 * SQLite بنظام FTS5 نهائياً («no such module: fts5» على أجهزة حقيقية —
 * درس alpha46 المسجل هنا منذ alpha58) فكانت المكتبة محصورة بـFTS4.
 * الإصدار الجديد يعتمد FTS5 عبر androidx.sqlite:sqlite-bundled الذي
 * يدمج محرك SQLite حديثاً بتطبيقنا نفسه — المحرك محصور بقاعدة الأحاديث
 * حصراً (setDriver هنا فقط) فلا يلمس أي قاعدةٍ أخرى للتطبيق، ويعمل
 * على كل الأجهزة من API 24 بلا استثناء.
 *
 * **النسخ من الأصل بأيدينا لا بـcreateFromAsset (درس انهيار التبويب في
 * مسودة 2.5.3 — مؤكد اختبارياً)**: Room KMP يرفض الجمع بين
 * `createFromAsset` ومحركٍ مخصصٍ مباشرةً عند `build()` —
 * «Pre-Package Database is not supported when an SQLiteDriver is
 * configured» — والاستثناء كان يقع على الخيط الرئيسي أثناء تركيب
 * الشاشة فيخرج بالتطبيق كله عند أول ضغطةٍ على التبويب. الحل: الملف
 * يُنسخ من الأصل يدوياً في [ensureFreshCopy] ثم يفتح Room الملف
 * الجاهز بالمحرك المدمج — فالتحقق من المخطط يجري على النسخة المفتوحة
 * كالجهاز بالضبط.
 *
 * القاعدة للقراءة فقط: لا إدراج ولا تعديل من التطبيق إطلاقاً، فلا
 * حاجة لترحيلات ولا استشعار للمشغّلات — والنسخة القديمة تُحذف عند
 * أول فتحٍ (وسم النسخة في SharedPreferences لا في رأس الملف — قد
 * لا يفتح محركٌ الأساس رأس ملفٍ فيه جدول افتراضي مجهول له).
 * المحفوظات تعيش في DataStore خارج القاعدة — ولأن ترقيم المصدر
 * تغيّر كلياً في النسخة السابعة فمفضلة الأحداث القديمة تُمسح مرة
 * واحدة عند هذه الترقية (HadithViewModel يتولى الوسم والمسح).
 */
@Database(
    entities = [HadithBookEntity::class, HadithSectionEntity::class, HadithEntity::class],
    version = 9,
    exportSchema = false,
)
abstract class HadithDatabase : RoomDatabase() {

    abstract fun hadithDao(): HadithDao

    companion object {
        const val NAME = "hadiths.db"
        const val VERSION = 9
        private const val PREFS = "noor_hadith_meta"
        private const val KEY_INSTALLED_VERSION = "installed_db_version"
        // **الأصل الشاغل مضغوطٌ gz باسمٍ محايد** (توجيه المالك 2026-12-25:
        // «الزيادة ~80MB غير مقبولة») — القاعدة الخام ٧٨MB لم تخزَّن بأصل
        // الـAPK غير المضغوط بعد الآن؛ يُفكّ عند النسخ الأول في ensureFreshCopy.
        // الامتداد محايدٌ (.data لا .gz) كي لا يفكّ AGP الضغط أثناء الدمج
        private const val ASSET_PATH = "databases/hadiths.data"

        @Volatile
        private var instance: HadithDatabase? = null

        fun get(context: Context): HadithDatabase =
            instance ?: synchronized(this) {
                instance ?: run {
                    val app = context.applicationContext
                    ensureFreshCopy(app)
                    Room
                        .databaseBuilder(app, HadithDatabase::class.java, NAME)
                        // **لا createFromAsset هنا** — يتعارض مع المحرك المدمج
                        // (درس انهيار التبويب أعلاه) — النسخ في ensureFreshCopy
                        // محرك SQLite المدمج — FTS5 مضمون من API 24 (درس alpha46)
                        .setDriver(BundledSQLiteDriver())
                        .build()
                        .also { db ->
                            // **الوسم لا يُكتب هنا**: كتابة النسخة قبل نجاح أول
                            // قراءةٍ تعني أن نسخةً تالفة النسخ أو فاشلة التحقق
                            // تعلق للأبد بلا إعادة بناء — الوسم انتقل إلى
                            // [markInstalledNow] يُنادى به بعد نجاح أول استعلام
                            instance = db
                        }
                }
            }

        /**
         * وسم النسخة المثبتة بعد نجاح أول قراءةٍ من القاعدة — يُنادى به من
         * HadithViewModel بعد تحميل الكتب (ومع إقلاع التطبيق بعد التسخين
         * المسبق) فلا يُعتبر الملف مثبتاً إلا وهو يعمل فعلاً.
         */
        fun markInstalledNow(context: Context) {
            runCatching {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(KEY_INSTALLED_VERSION, VERSION)
                    .apply()
            }.onFailure {
                CrashLog.note("HadithDatabase: تعذر وسم نسخة القاعدة", it)
            }
        }

        /** هل القاعدة المثبتة قديمة (ترقية لم تُستهل بعد)؟ — لواجهة المسح */
        fun upgradePending(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_INSTALLED_VERSION, 0) < VERSION

        /**
         * **التسخين المسبق (درس انهيار تبويب الأحداث في مسودة 2.5.3)**:
         * بناء قاعدة المكتبة ونسخ أصلها ٨٢MB وفحص مخططها كان يقع كله عند
         * أول ضغطةٍ على التبويب — تجميدٌ للواجهة (الجلتش) وثقلٌ في أول
         * فتحٍ بعد التحديث. يُنادى به من NoorApplication عند إقلاع
         * العملية على خيطٍ خلفي فيجد المستخدمُ المكتبة جاهزةً مهما تأخر
         * لضغطها، والفشل هنا صامتٌ آمن — المحاولة الأولى الحقيقية تعيد
         * كل الخطوات وتُظهر شاشة الإخفاق إن تعذّر.
         */
        fun prewarm(context: Context) {
            try {
                runBlocking { get(context).hadithDao().books() }
            } catch (t: Throwable) {
                CrashLog.note("HadithDatabase: التسخين المسبق فشل (غير قاتل)", t)
            }
        }

        /**
         * تجهيز ملف القاعدة من الأصل — **بديل createFromAsset الذي يتعارض
         * مع المحرك المدمج** (درس انهيار التبويب أعلاه):
         * نسخة المستخدم موسومةٌ بالنسخة الحالية؟ لا مسّاً إطلاقاً.
         * غير ذلك (أول تثبيتٍ أو ترقية أو نسخةٌ تالفة لم تكتمل قراءتها
         * قط): تُحذف بملفاتها الجانبية ثم يُنسخ الأصل ٨٢MB بخيوطٍ
         * متدفقةٍ (بلا حمولةٍ بالحجم كله) إلى ملفٍ مؤقتٍ يُسمّى ثم يُنقل
         * باسمه النهائي، والفشل يُوثَّق ويرمى فتُظهر الواجهة شاشة
         * الإخفاق وتعيد المحاولة القادمة كل الخطوات من جديد.
         */
        private fun ensureFreshCopy(context: Context) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val file = context.getDatabasePath(NAME)
            if (prefs.getInt(KEY_INSTALLED_VERSION, 0) >= VERSION) return
            // نسخةٌ قديمة أو تالفة — أزلها بملفاتها الجانبية كلها
            runCatching {
                file.delete()
                File(file.path + "-wal").delete()
                File(file.path + "-shm").delete()
                File(file.path + "-journal").delete()
            }.onFailure {
                android.util.Log.e("HadithDatabase", "تعذر حذف نسخة القاعدة القديمة", it)
                CrashLog.note("HadithDatabase: تعذر حذف نسخة القاعدة القديمة", it)
            }
            if (file.isFile) {
                // تعذّر الحذف — ملفٌ قديمٌ باقٍ لن يُصلحه نسخٌ فوقه
                throw IllegalStateException("تعذر إزالة نسخة القاعدة القديمة: ${file.path}")
            }
            val tmp = File(file.parentFile, "$NAME.copying")
            runCatching {
                file.parentFile?.mkdirs()
                // **فكّ الضغط أثناء النسخ** — الأصل gz يُقرأ متدفقاً ويُكتب
                // خاماً بلا حمولةٍ بالحجم كله (GZIPInputStream جافا قياسية
                // تعمل من API 24)
                context.assets.open(ASSET_PATH).use { raw ->
                    java.util.zip.GZIPInputStream(raw).use { input ->
                        tmp.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                if (!tmp.renameTo(file)) {
                    tmp.copyTo(file, overwrite = true)
                    tmp.delete()
                }
            }.onFailure { copyError ->
                android.util.Log.e("HadithDatabase", "تعذر نسخ أصل القاعدة", copyError)
                CrashLog.note("HadithDatabase: تعذر نسخ أصل القاعدة", copyError)
                tmp.delete()
                // ملفٌ غائبٌ يعني فتحاً فارغاً بلا فهرس FTS5 — الأصل أن يفشل
                // البناء صريحاً فتُظهر الواجهة الإخفاق وتعيد المحاولة لاحقاً
                throw IllegalStateException("تعذر نسخ أصل قاعدة الأحداث", copyError)
            }
        }
    }
}
