package com.sawan4art.noor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream

/**
 * عقد أصل قاعدة الأحداث — (**النسخة الثامنة — isnady المفتوح مع FTS5
 * والشحن المضغوط gz**, توجيه المالك 2026-12-25): الأصل المرفق نفسه يُفحص
 * وقد فُكَّ ضغطه: نسخته ٨ (فتحذف الأجهزة نسخها القديمة وتعيد البناء)،
 * رأسه SQLite سليمٌ، وهو فهرس FTS5 خارجي المحتوى بالمشغّلات الثلاثة
 * وجدولي الكتب والأحاديث — فلا يُبَثَّ مرفقٌ أعمى أو فهرسٌ قديم،
 * ولا قاعدةٌ خامٌ ترفع حجم الـAPK بلا داعٍ.
 */
class HadithDbAssetTest {

    private val gzFile: File = File(
        System.getProperty("user.dir") ?: ".",
    ).let { dir ->
        // مسارات الجدول: جذر الريبو أو مجلد app — كلٌّ يُجرب
        sequenceOf(
            File(dir, "app/src/main/assets/databases/hadiths.data"),
            File(dir, "src/main/assets/databases/hadiths.data"),
        ).firstOrNull { it.isFile }
            ?: sequenceOf(
                File(dir.parentFile, "app/src/main/assets/databases/hadiths.data"),
                File(dir.parentFile, "src/main/assets/databases/hadiths.data"),
            ).firstOrNull { it.isFile }
            ?: error("أصل قاعدة الأحداث المضغوط غير موجود")
    }

    /** رأس القاعدة بعد فكّ الضغط — أول ١٠٠ بايت كافية للفحص */
    private fun headBytes(count: Int = 100): ByteArray =
        GZIPInputStream(gzFile.inputStream().buffered()).use { gz ->
            gz.readNBytes(count)
        }

    /** user_version في رأس SQLite — إزاحة 60 بأربعة بايتاتٍ بالترتيب الكبير */
    private fun userVersion(bytes: ByteArray): Int =
        ((bytes[60].toInt() and 0xFF) shl 24) or
            ((bytes[61].toInt() and 0xFF) shl 16) or
            ((bytes[62].toInt() and 0xFF) shl 8) or
            (bytes[63].toInt() and 0xFF)

    @Test
    fun `الأصل مضغوطٌ فعلاً وفكُّ ضغطه ينتج رأس SQLite سليماً`() {
        // الحجم المضغوط أصغر بكثيرٍ من الخام — دليل الشحن المضغوط
        assertTrue("الأصل المضغوط أصغر من المتوقع", gzFile.length() > 8_000_000)
        assertTrue("الأصل المضغوط ينبغي أن يكون أصغر من ٥٠MB", gzFile.length() < 50_000_000)
        val head = headBytes()
        assertEquals("SQLite format 3\u0000", String(head.copyOfRange(0, 16)))
    }

    @Test
    fun `نسخة الأصل ٩ — ترقيم متصل وصفر حذف وأبواب رسمية`() {
        assertEquals(9, userVersion(headBytes()))
    }

    @Test
    fun `الأصل يحوي فهرس FTS5 الخارجي المحتوى وجدولي الكتب والأحاديث`() {
        // الفحص الثابت على الملف المفكوك كاملاً: أسماء الجداول والمشغّلات
        // (SQL نصيٌّ مخزّن في sqlite_master) — فلا قاعدةً بلا فهرسٍ ولا مشغّلات
        val probe = GZIPInputStream(gzFile.inputStream().buffered()).use { gz ->
            gz.readBytes()
        }
        val ascii = String(probe, StandardCharsets.ISO_8859_1)
        assertTrue("جدول الفهرس fts_hadiths مفقود", ascii.contains("CREATE VIRTUAL TABLE fts_hadiths"))
        assertTrue("الجدول يجب أن يكون FTS5", ascii.contains("USING fts5"))
        assertTrue("محتوى خارجي مفقود", ascii.contains("content='hadiths'"))
        assertTrue("مشغّل الإدراج مفقود", ascii.contains("CREATE TRIGGER fts_ai"))
        assertTrue("مشغّل الحذف مفقود", ascii.contains("CREATE TRIGGER fts_ad"))
        assertTrue("مشغّل التحديث مفقود", ascii.contains("CREATE TRIGGER fts_au"))
        assertTrue("جدول الكتب الجديد مفقود", ascii.contains("CREATE TABLE hadith_books"))
        assertTrue("جدول الأبواب مفقود (البند ٢)", ascii.contains("CREATE TABLE hadith_sections"))
        assertTrue("فهرس (الكتاب، الرقم) مفقود", ascii.contains("idx_hadiths_book_number"))
        assertTrue("فهرس (الكتاب، الباب) مفقود", ascii.contains("idx_hadiths_book_section"))
    }
}
