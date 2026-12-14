package com.sawan4art.noor

import com.sawan4art.noor.data.mushaf.SurahZipFetch
import com.sawan4art.noor.data.mushaf.DownloadStack
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ناقل ضغطات السور (alpha62 — بلاغ المالك: «مازال هناك اصوات للشيخ
 * لا يتم تحميلها … و الذي يعمل بطئ في التحميل ايضا») — العقد النقي:
 * قراءة الحجم من رأس Content-Range وحدود التنزيل المتوازي، وهما ما
 * يقومان التقطيع والاستئناف الذي ينهي «البطء والتعطل» في السور الكبيرة.
 */
class SurahZipFetchTest {

    @Test
    fun `الحجم الكلي من رأس نطاق المحتوى`() {
        assertEquals(
            12345678L,
            SurahZipFetch.contentRangeTotal("bytes 0-0/12345678"),
        )
        assertEquals(-1L, SurahZipFetch.contentRangeTotal(null))
        assertEquals(-1L, SurahZipFetch.contentRangeTotal(""))
        assertEquals(-1L, SurahZipFetch.contentRangeTotal("bytes 0-0/*"))
        assertEquals(-1L, SurahZipFetch.contentRangeTotal("bytes 0-0/"))
        assertEquals(-1L, SurahZipFetch.contentRangeTotal("بلا معنى"))
    }

    @Test
    fun `رأس النطاق يجب أن يطابق بداية ونهاية القطعة والحجم الكلي`() {
        assertTrue(SurahZipFetch.isValidContentRange("bytes 100-199/1000", 100L, 199L, 1000L))
        assertFalse(SurahZipFetch.isValidContentRange("bytes 0-99/1000", 100L, 199L, 1000L))
        assertFalse(SurahZipFetch.isValidContentRange("bytes 100-198/1000", 100L, 199L, 1000L))
        assertFalse(SurahZipFetch.isValidContentRange("bytes 100-199/2000", 100L, 199L, 1000L))
        assertFalse(SurahZipFetch.isValidContentRange(null, 100L, 199L, 1000L))
    }

    @Test
    fun `استئناف التنزيل لا يقبل نطاقا يبدأ من موضع مختلف`() {
        assertTrue(SurahZipFetch.contentRangeStartsAt("bytes 500-999/1000", 500L, 1000L))
        assertFalse(SurahZipFetch.contentRangeStartsAt("bytes 0-999/1000", 500L, 1000L))
        assertFalse(SurahZipFetch.contentRangeStartsAt("bytes 500-999/2000", 500L, 1000L))
    }

    @Test
    fun `مدير التنزيل يميز أرشيف ZIP عن ملف MP3`() {
        val zip = File.createTempFile("noor", ".zip")
        val html = File.createTempFile("noor", ".zip")
        try {
            zip.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 1, 2, 3, 4))
            html.writeText("<html>blocked</html>")
            assertTrue(DownloadStack.isZipFile(zip))
            assertFalse(DownloadStack.isZipFile(html))
        } finally {
            zip.delete()
            html.delete()
        }
    }

    @Test
    fun `حدود التنزيل المتوازي معقولة`() {
        // أربعة اتصالاتٍ كحدٍّ أقصى والحد الأدنى للتوازي ثمانية ميغابايت
        assertEquals(4, SurahZipFetch.MAX_CONNECTIONS)
        assertEquals(8L * 1024 * 1024, SurahZipFetch.PARALLEL_MIN_BYTES)
    }
}
