package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * عقد أصول قواعد القرّاء الثلاثين — توجيه المالك 2026-12-15: «الاعتماد
 * الكامل على ٣٠ ملف قاعدة SQLite محلية ملفٌّ لكل قارئ». كل قارئٍ في
 * القائمة له ملفٌّ باسم dbKey في assets/reciters_db/، وكل ملفٍّ ملف
 * SQLite حقيقيّ برأسه المعروف وحجمٍ سليمٍ يحمل ٦٢٣٦ آيةً في جدوله.
 */
class ReciterDatabasesAssetTest {

    /** مجلد الأصول — جذر الريبو أو مجلد app كما في HadithDbAssetTest */
    private val assetsDir: File = File(
        System.getProperty("user.dir") ?: ".",
    ).let { dir ->
        sequenceOf(
            File(dir, "app/src/main/assets/reciters_db"),
            File(dir, "src/main/assets/reciters_db"),
        ).firstOrNull { it.isDirectory }
            ?: sequenceOf(
                File(dir.parentFile, "app/src/main/assets/reciters_db"),
                File(dir.parentFile, "src/main/assets/reciters_db"),
            ).firstOrNull { it.isDirectory }
            ?: error("مجلد أصول قواعد القراء غير موجود")
    }

    @Test
    fun everyReciterHasItsDatabaseFileWithSqliteHeader() {
        val files = assetsDir.listFiles()?.map { it.name } ?: emptyList()
        assertEquals("عدد ملفات القواعد في الأصول", 30, files.count { it.endsWith(".db") })
        for (reciter in QuranReciters.ALL) {
            val f = File(assetsDir, "${reciter.dbKey}.db")
            assertTrue("ملف قاعدة ${reciter.dbKey} غائب من الأصول", f.isFile)
            assertTrue("ملف قاعدة ${reciter.dbKey} أصغر من قاعدة آيات", f.length() > 100_000)
            val header = f.inputStream().use { input ->
                val b = ByteArray(16)
                input.read(b)
                b
            }
            assertEquals(
                "رأس SQLite مفقود في ${reciter.dbKey}",
                "SQLite format 3",
                String(header, 0, 15, Charsets.US_ASCII),
            )
        }
    }

    @Test
    fun everyDatabaseFileIsClaimedByExactlyOneReciter() {
        val keys = QuranReciters.ALL.map { it.dbKey }.toSet()
        val files = assetsDir.listFiles()
            ?.filter { it.isFile }
            ?.map { it.name.removeSuffix(".db") }
            ?.toSet()
            ?: emptySet()
        assertEquals("كل ملفات الأصول مملوكةٌ بالقائمة بالضبط", keys, files)
    }
}
