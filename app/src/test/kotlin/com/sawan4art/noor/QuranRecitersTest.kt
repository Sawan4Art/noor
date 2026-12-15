package com.sawan4art.noor

import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import com.sawan4art.noor.domain.mushaf.QuranAudioMath
import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranRecitersTest {
    @Test
    fun catalogContainsThirtyUniqueReciterDatabases() {
        assertEquals(30, QuranReciters.COUNT)
        assertEquals(30, QuranReciters.ALL.size)
        assertEquals(30, QuranReciters.ALL.map { it.id }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.dbKey }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.name }.toSet().size)
        assertEquals(10, QuranReciters.ALL.count { it.origin == QuranReciters.Origin.EGYPTIAN })
        assertEquals(20, QuranReciters.ALL.count { it.origin == QuranReciters.Origin.OTHER })
    }

    @Test
    fun everyReciterMapsToItsLocalDatabaseFile() {
        // مفاتيح ملفات القواعد في assets/reciters_db/ — توجيه المالك:
        // «لا تغيّر أسماء reciter_key لأنها مرتبطة بأسماء الملفات»
        val expected = mapOf(
            "alafasy" to "mishary_alafasy",
            "abdelbaset" to "abdulbasit_murattal",
            "abdelbaset_mujawwad" to "abdulbasit_mujawwad",
            "minshawi" to "minshawy_murattal",
            "minshawi_mujawwad" to "minshawy_mujawwad",
            "husary" to "husary_murattal",
            "husary_mujawwad" to "husary_mujawwad",
            "al_banna" to "mahmoud_albanna",
            "tablaway" to "mohammad_al_tablaway",
            "qatami" to "nasser_alqatami",
            "dossary" to "yasser_aldosari",
            "ibrahim_akhdar" to "ibrahim_alakhdar",
            "juhany" to "abdullah_aljuhani",
            "hajjaj" to "ali_hajjaj_alsuesy",
            "ajamy" to "ahmed_alajamy",
            "sudais" to "sudais",
            "idrees_abkar" to "idrees_abkar",
        )
        expected.forEach { (id, dbKey) -> assertEquals(dbKey, QuranReciters.byId(id).dbKey) }
        // كل مفتاح بصيغة اسم ملفٍ آمنة: حروف لاتينية وأرقام وشرطات سفلية
        QuranReciters.ALL.forEach {
            assertTrue("${it.dbKey} ليس اسم ملفٍ آمناً", it.dbKey.matches(Regex("[a-z0-9_]+")))
        }
    }

    @Test
    fun stableChoicesRemainAndRemovedOnesAreTheDatabaselessTwo() {
        // المحفوظ من القائمة السابقة كلُّه باقٍ بمعرفاته نفسها
        val kept = listOf(
            "abdelbaset", "minshawi", "minshawi_mujawwad", "husary", "husary_mujawwad",
            "al_banna", "tablaway", "muaiqly", "qatami", "dossary", "alafasy",
            "jibreel", "hajjaj", "basfar", "shaatree", "ajamy", "ghamdi",
            "hani_rifai", "hudhaify", "ibrahim_akhdar", "ayyoub", "shuraym",
            "bukhatir", "muhsin_alqasim", "juhany", "ali_jaber",
            "fares_abbad", "sudais",
        )
        assertTrue(kept.all { id -> QuranReciters.ALL.any { it.id == id } })
        // الجدد بمعرفاتهم الجديدة
        assertTrue(QuranReciters.ALL.any { it.id == "abdelbaset_mujawwad" })
        assertTrue(QuranReciters.ALL.any { it.id == "idrees_abkar" })
        // السديس عاد بمعرفه القديم بعد إنشاء ملف قاعدته sudais.db
        assertTrue(QuranReciters.ALL.any { it.id == "sudais" })
        assertFalse(QuranReciters.ALL.any { it.id == "neana" })
        assertFalse(QuranReciters.ALL.any { it.dbKey == "shahriyar_parhizgar" })
    }

    @Test
    fun unknownSavedReciterFallsBackToDefault() {
        assertEquals("alafasy", QuranReciters.DEFAULT_ID)
        assertEquals("sudais", QuranReciters.byId("sudais").id)
        assertEquals("alafasy", QuranReciters.byId("neana").id)
        assertEquals("alafasy", QuranReciters.byId("unknown-old-id").id)
    }
}

class QuranAudioMathTest {
    @Test
    fun ayahFileNamesUseThreeDigitsForSurahAndAyah() {
        assertEquals("001001.mp3", QuranAudioMath.ayahFileName(1, 1))
        assertEquals("002255.mp3", QuranAudioMath.ayahFileName(2, 255))
        assertEquals("114006.mp3", QuranAudioMath.ayahFileName(114, 6))
    }

    @Test
    fun surahAndAyahValuesAreSafelyBounded() {
        assertEquals("114001.mp3", QuranAudioMath.ayahFileName(120, 1))
        assertEquals("001001.mp3", QuranAudioMath.ayahFileName(1, -5))
    }

    @Test
    fun surahDirectoryUsesThreeDigits() {
        assertEquals("surah_001", QuranAudioMath.surahDirName(1))
        assertEquals("surah_030", QuranAudioMath.surahDirName(30))
    }

    @Test
    fun downloadCountFollowsSurahAyahCount() {
        assertEquals(286, QuranAudioMath.surahFileCount(2, 286))
        assertEquals(0, QuranAudioMath.surahFileCount(2, -1))
    }

    @Test
    fun estimatedSizeScalesWithAyahCount() {
        assertEquals(0L, QuranAudioMath.estimatedBytes(0))
        assertEquals(QuranAudioMath.AYAH_ESTIMATED_BYTES * 7, QuranAudioMath.estimatedBytes(7))
    }
}

class QuranAudioRouteTest {
    @Test
    fun parallelDownloaderAbortThresholdRemainsDeterministic() {
        assertTrue(QuranAudioLibrary.shouldAbortPerAyah(0, 12, 8))
        assertFalse(QuranAudioLibrary.shouldAbortPerAyah(1, 12, 8))
        assertFalse(QuranAudioLibrary.shouldAbortPerAyah(0, 7, 8))
        assertFalse(QuranAudioLibrary.shouldAbortPerAyah(0, 12, 0))
    }
}
