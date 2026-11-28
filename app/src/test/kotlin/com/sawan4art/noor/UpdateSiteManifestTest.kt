package com.sawan4art.noor

import com.sawan4art.noor.data.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * عقود بيان نسخة الموقع — v1.86 (بلاغ المالك: «تحميل التحديث بقا بطئ
 * شويه»): version.json على GitHub Pages يحمل أجزاءَ النسخة المقتطعة
 * وبصمةَ SHA-256 — فالتنزيل بالأجزاء أسرعُ من أصل الإصدار الواحد.
 * العقد: البيان الناقصُ يعود null فيسقط لواجهة الإصدارات، والسليمُ
 * يحمل الأجزاءَ بالترتيبِ وبصمةَ السلامةِ وأصلَ احتياطٍ مركّباً.
 */
class UpdateSiteManifestTest {

    private val manifest = """
        {
          "version": "1.86",
          "code": 50086,
          "apk": "noor-almuslim-v1.86.apk",
          "size": 156636393,
          "sha256": "abc123deadbeef",
          "parts": [
            {"url": "https://sawan4art.github.io/noor/parts/p-00", "mirror": "https://raw.githubusercontent.com/Sawan4Art/noor/site-assets/parts/p-00", "bytes": 50331648},
            {"url": "https://sawan4art.github.io/noor/parts/p-01", "mirror": "", "bytes": 50331648},
            {"url": "https://sawan4art.github.io/noor/parts/p-02", "bytes": 55973097}
          ],
          "updated": "2026-11-28T20:00:00Z"
        }
    """.trimIndent()

    @Test
    fun `البيان السليم يحمل الأجزاء والبصمة والأصل الاحتياطي`() {
        val info = UpdateChecker.parseSiteManifest(manifest)
        assertNotNull(info)
        info!!
        assertEquals("v1.86", info.tag)
        assertEquals("1.86", info.versionName)
        assertEquals(3, info.parts.size)
        assertEquals(50331648L, info.parts[0].bytes)
        // الأساس Pages والمرآة raw — والمرآة الغائبة نصٌّ فارغٌ لا رابط
        assertTrue(info.parts[0].url.contains("sawan4art.github.io"))
        assertTrue(info.parts[0].mirror.contains("raw.githubusercontent"))
        assertEquals("", info.parts[1].mirror)
        assertEquals("abc123deadbeef", info.sha256)
        assertEquals(
            "https://github.com/Sawan4Art/noor/releases/download/v1.86/noor-almuslim-v1.86.apk",
            info.apkUrl,
        )
        // مجموع الأجزاء = الحجم المعلن — فالاكتمال يُحكم به
        assertEquals(156636393L, info.parts.sumOf { it.bytes })
    }

    @Test
    fun `البيان الناقص يعود null فيسقط لواجهة الإصدارات`() {
        assertEquals(null, UpdateChecker.parseSiteManifest("{\"version\": \"1.9\"}"))
        assertEquals(null, UpdateChecker.parseSiteManifest("{\"version\": \"1.9\", \"parts\": []}"))
        assertEquals(null, UpdateChecker.parseSiteManifest("ليس جيسون أصلاً"))
        // جزءٌ بلا رابطٍ أو بحجمٍ صفرٍ يُستبعد — وما تبقى فارغاً فnull
        assertEquals(
            null,
            UpdateChecker.parseSiteManifest(
                "{\"version\": \"1.9\", \"parts\": [{\"url\": \"\", \"bytes\": 5}]}",
            ),
        )
    }

    @Test
    fun `الجزء الواحد بحجمٍ موجبٍ يكفي كي يعمل الطريق بالأجزاء`() {
        val info = UpdateChecker.parseSiteManifest(
            "{\"version\": \"1.9\", \"size\": 7, \"sha256\": \"x\", " +
                "\"parts\": [{\"url\": \"https://sawan4art.github.io/noor/parts/a\", \"bytes\": 7}]}",
        )
        assertNotNull(info)
        assertEquals(1, info!!.parts.size)
        assertEquals(7L, info.parts[0].bytes)
    }
}
