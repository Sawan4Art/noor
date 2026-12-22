package com.sawan4art.noor.data.hadith

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File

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
 * القاعدة للقراءة فقط: لا إدراج ولا تعديل من التطبيق إطلاقاً، فلا
 * حاجة لترحيلات ولا استشعار للمشغّلات — والنسخة القديمة تُحذف عند
 * أول فتحٍ (وسم النسخة في SharedPreferences لا في رأس الملف — قد
 * لا يفتح محركٌ الأساس رأس ملفٍ فيه جدول افتراضي مجهول له).
 * المحفوظات تعيش في DataStore خارج القاعدة — ولأن ترقيم المصدر
 * تغيّر كلياً في النسخة السابعة فمفضلة الأحاديث القديمة تُمسح مرة
 * واحدة عند هذه الترقية (HadithViewModel يتولى الوسم والمسح).
 */
@Database(
    entities = [HadithBookEntity::class, HadithEntity::class],
    version = 7,
    exportSchema = false,
)
abstract class HadithDatabase : RoomDatabase() {

    abstract fun hadithDao(): HadithDao

    companion object {
        const val NAME = "hadiths.db"
        const val VERSION = 7
        private const val PREFS = "noor_hadith_meta"
        private const val KEY_INSTALLED_VERSION = "installed_db_version"

        @Volatile
        private var instance: HadithDatabase? = null

        fun get(context: Context): HadithDatabase =
            instance ?: synchronized(this) {
                instance ?: run {
                    val app = context.applicationContext
                    replaceStaleCopy(app)
                    Room
                        .databaseBuilder(app, HadithDatabase::class.java, NAME)
                        .createFromAsset("databases/$NAME")
                        // محرك SQLite المدمج — FTS5 مضمون من API 24 (درس alpha46)
                        .setDriver(BundledSQLiteDriver())
                        .build()
                        .also { db ->
                            markInstalled(app)
                            instance = db
                        }
                }
            }

        /** وسم النسخة المثبتة بعد نجاح البناء — لا حذفاً مكرراً */
        private fun markInstalled(context: Context) {
            runCatching {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(KEY_INSTALLED_VERSION, VERSION)
                    .apply()
            }.onFailure {
                android.util.Log.e("HadithDatabase", "تعذر وسم نسخة القاعدة", it)
            }
        }

        /** هل القاعدة المثبتة قديمة (ترقية لم تُستهل بعد)؟ — لواجهة المسح */
        fun upgradePending(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_INSTALLED_VERSION, 0) < VERSION

        /**
         * نسخة المستخدم أقدم من المرفق؟ احذفها ليُعاد بناؤها من الأصل الجديد.
         * الوسم في SharedPreferences (لا رأس الملف): ملفٌ فيه جدول FTS5
         * قد لا يستطيع محرك الأساس فتحه أصلاً للتأكد من نسخته.
         */
        private fun replaceStaleCopy(context: Context) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getInt(KEY_INSTALLED_VERSION, 0) >= VERSION) return
            val file = context.getDatabasePath(NAME)
            if (!file.isFile) return
            runCatching {
                file.delete()
                File(file.path + "-wal").delete()
                File(file.path + "-shm").delete()
                File(file.path + "-journal").delete()
            }.onFailure {
                android.util.Log.e("HadithDatabase", "تعذر حذف نسخة القاعدة القديمة", it)
            }
        }
    }
}
