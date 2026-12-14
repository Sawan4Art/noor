package com.sawan4art.noor

import com.sawan4art.noor.data.mushaf.AyahUrlCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * اختبارات كتالوج روابط التلاوة من قاعدة Firestore (v2.1.20) — بلاغ
 * المالك: «التطبيق ياخد من القاعده الرابط المراد بدون ما ينشئ هو الرابط».
 *
 * المستند الصحيح يعطي روابطه كما هي، والمبتور أو المشوَّه يُرفض كله
 * احتياطاً كي لا يصل رابطٌ خاطئٌ إلى مشغّل التلاوة أبداً.
 */
class AyahUrlCatalogTest {

    /** مستند سورة الفاتحة كما تكتبه سكريبت التعبئة في القاعدة */
    private val fatihahDoc = mapOf(
        "surah" to 1L,
        "ayahCount" to 7L,
        "urls" to listOf(
            "https://everyayah.com/data/Alafasy_128kbps/001001.mp3",
            "https://everyayah.com/data/Alafasy_128kbps/001002.mp3",
            "https://everyayah.com/data/Alafasy_128kbps/001003.mp3",
            "https://everyayah.com/data/Alafasy_128kbps/001004.mp3",
            "https://everyayah.com/data/Alafasy_128kbps/001005.mp3",
            "https://everyayah.com/data/Alafasy_128kbps/001006.mp3",
            "https://everyayah.com/data/Alafasy_128kbps/001007.mp3",
        ),
    )

    @Test
    fun `مستند سليم يعطي روابطه كما هي`() {
        val urls = AyahUrlCatalog.parseSurahDoc(fatihahDoc, 1)
        assertEquals(7, urls?.size)
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/001001.mp3",
            urls?.get(0),
        )
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/001007.mp3",
            urls?.get(6),
        )
    }

    @Test
    fun `مستند بلا urls أو فارغ يُرفض`() {
        assertNull(AyahUrlCatalog.parseSurahDoc(null, 1))
        assertNull(AyahUrlCatalog.parseSurahDoc(emptyMap(), 1))
        assertNull(AyahUrlCatalog.parseSurahDoc(mapOf("urls" to emptyList<String>()), 1))
        assertNull(AyahUrlCatalog.parseSurahDoc(mapOf("urls" to null), 1))
    }

    @Test
    fun `عدّ الآيات المعلن المخالف لعدّ الروابط يُرفض`() {
        val broken = fatihahDoc + ("ayahCount" to 8L)
        assertNull(AyahUrlCatalog.parseSurahDoc(broken, 1))
        // بلا عدٍّ معلنٍ تُقبل القائمة كما هي — الحقل اختياريّ للتوافق
        val noCount = fatihahDoc - "ayahCount"
        assertEquals(7, AyahUrlCatalog.parseSurahDoc(noCount, 1)?.size)
    }

    @Test
    fun `رقم السورة المخالف لمعرّف المستند يُرفض`() {
        assertNull(AyahUrlCatalog.parseSurahDoc(fatihahDoc, 2))
        // بلا حقل سورةٍ تُقبل كما هي — الحقل اختياريّ للتوافق
        val noSurah = fatihahDoc - "surah"
        assertEquals(7, AyahUrlCatalog.parseSurahDoc(noSurah, 1)?.size)
    }

    @Test
    fun `رابط شاذ واحد يُسقط المستند كله`() {
        val cases = listOf(
            fatihahDoc + ("urls" to listOf("http://everyayah.com/data/x/001001.mp3")),
            fatihahDoc + ("urls" to listOf("https://everyayah.com/data/x/001001.mp3 ")),
            fatihahDoc + ("urls" to listOf("https://everyayah.com/data/x/001001.ogg")),
            fatihahDoc + ("urls" to listOf("")),
            fatihahDoc + ("urls" to listOf("https://everyayah.com /data/x/001001.mp3")),
        )
        cases.forEach { assertNull(AyahUrlCatalog.parseSurahDoc(it, 1)) }
    }

    @Test
    fun `مصادر غير EveryAyah بصيغة سليمة تُقبل فالقاعدة هي الحقيقة`() {
        val other = mapOf(
            "surah" to 1L,
            "ayahCount" to 2L,
            "urls" to listOf(
                "https://cdn.example.org/audio/001001.mp3",
                "https://cdn.example.org/audio/001002.mp3",
            ),
        )
        assertEquals(2, AyahUrlCatalog.parseSurahDoc(other, 1)?.size)
    }

    @Test
    fun `معرّف مستند السورة ثلاث خانات مقيد بالمدى`() {
        assertEquals("001", AyahUrlCatalog.surahDocId(1))
        assertEquals("007", AyahUrlCatalog.surahDocId(7))
        assertEquals("114", AyahUrlCatalog.surahDocId(114))
        assertEquals("001", AyahUrlCatalog.surahDocId(0))
        assertEquals("114", AyahUrlCatalog.surahDocId(999))
    }

    @Test
    fun `مستند البقرة الحقيقي ٢٨٦ رابطاً يمرّ كاملاً`() {
        val baqarah = (1..286).map {
            "https://everyayah.com/data/Abdul_Basit_Murattal_192kbps/002%03d.mp3".format(it)
        }
        val doc = mapOf("surah" to 2L, "ayahCount" to 286L, "urls" to baqarah)
        assertEquals(286, AyahUrlCatalog.parseSurahDoc(doc, 2)?.size)
    }
}
