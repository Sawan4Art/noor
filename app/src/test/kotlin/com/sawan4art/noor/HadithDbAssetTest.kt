package com.sawan4art.noor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.StandardCharsets

/**
 * عقد أصل قاعدة الأحداث — (**النسخة السابعة — isnady المفتوح مع FTS5**,
 * توجيه المالك 2026-12-21): الملف المرفق نفسه يُفحص: نسخته ٧ (فتحذف
 * الأجهزة نسخها القديمة وتعيد البناء)، رأسه SQLite سليمٌ، وهو فهرس
 * FTS5 خارجي المحتوى بالمشغّلات الثلاثة وجدولي الكتب والأحاديث —
 * فلا يُبَثَّ مرفقٌ أعمى أو فهرسٌ قديم.
 */
class HadithDbAssetTest {

    private val dbFile: File = File(
        System.getProperty("user.dir") ?: ".",
    ).let { dir ->
        // مسارات الجدول: جذر الريبو أو مجلد app — كلٌّ يُجرب
        sequenceOf(
            File(dir, "app/src/main/assets/databases/hadiths.db"),
            File(dir, "src/main/assets/databases/hadiths.db"),
        ).firstOrNull { it.isFile }
            ?: sequenceOf(
                File(dir.parentFile, "app/src/main/assets/databases/hadiths.db"),
                File(dir.parentFile, "src/main/assets/databases/hadiths.db"),
            ).firstOrNull { it.isFile }
            ?: error("أصل قاعدة الأحداث غير موجود")
    }

    /** user_version في رأس SQLite — إزاحة 60 بأربعة بايتاتٍ بالترتيب الكبير */
    private fun userVersion(bytes: ByteArray): Int =
        ((bytes[60].toInt() and 0xFF) shl 24) or
            ((bytes[61].toInt() and 0xFF) shl 16) or
            ((bytes[62].toInt() and 0xFF) shl 8) or
            (bytes[63].toInt() and 0xFF)

    @Test
    fun `الأصل موجودٌ وله رأس SQLite سليم`() {
        assertTrue("ملف القاعدة فارغ", dbFile.length() > 20_000_000)
        val head = dbFile.inputStream().use { it.readNBytes(100) }
        assertEquals("SQLite format 3\u0000", String(head.copyOfRange(0, 16)))
    }

    @Test
    fun `نسخة الأصل ٧ — مكتبة isnady الجديدة`() {
        val bytes = dbFile.inputStream().use { it.readNBytes(100) }
        assertEquals(7, userVersion(bytes))
    }

    @Test
    fun `الأصل يحوي فهرس FTS5 الخارجي المحتوى وجدولي الكتب والأحاديث`() {
        // الفحص الثابت: أسماء الجداول والمشغّلات داخل الملف نفسه (SQL نصيٌّ
        // مخزّن في sqlite_master) — فلا قاعدةً بلا فهرسٍ ولا مشغّلات مزامنة
        val probe = dbFile.readBytes()
        val ascii = String(probe, StandardCharsets.ISO_8859_1)
        assertTrue("جدول الفهرس fts_hadiths مفقود", ascii.contains("CREATE VIRTUAL TABLE fts_hadiths"))
        assertTrue("الجدول يجب أن يكون FTS5", ascii.contains("USING fts5"))
        assertTrue("محتوى خارجي مفقود", ascii.contains("content='hadiths'"))
        assertTrue("مشغّل الإدراج مفقود", ascii.contains("CREATE TRIGGER fts_ai"))
        assertTrue("مشغّل الحذف مفقود", ascii.contains("CREATE TRIGGER fts_ad"))
        assertTrue("مشغّل التحديث مفقود", ascii.contains("CREATE TRIGGER fts_au"))
        assertTrue("جدول الكتب الجديد مفقود", ascii.contains("CREATE TABLE hadith_books"))
        assertTrue("فهرس (الكتاب، الرقم) مفقود", ascii.contains("idx_hadiths_book_number"))
    }
}
