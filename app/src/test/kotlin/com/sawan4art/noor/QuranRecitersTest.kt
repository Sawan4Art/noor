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
    fun catalogContainsThirtyUniqueEveryAyahChoices() {
        assertEquals(30, QuranReciters.COUNT)
        assertEquals(30, QuranReciters.ALL.size)
        assertEquals(30, QuranReciters.ALL.map { it.id }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.folder }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.name }.toSet().size)
        assertEquals(10, QuranReciters.ALL.count { it.origin == QuranReciters.Origin.EGYPTIAN })
        assertEquals(20, QuranReciters.ALL.count { it.origin == QuranReciters.Origin.OTHER })
    }

    @Test
    fun recitersAreGroupedByTheirActualCountriesInStableOrder() {
        assertEquals(
            listOf("مصر", "السعودية", "الكويت", "الإمارات", "إيران", "اليمن"),
            QuranReciters.COUNTRY_ORDER,
        )
        assertEquals(
            setOf("مصر", "السعودية", "الكويت", "الإمارات", "إيران", "اليمن"),
            QuranReciters.ALL.map { it.country }.toSet(),
        )
        assertEquals(10, QuranReciters.ALL.count { it.country == "مصر" })
        assertEquals(15, QuranReciters.ALL.count { it.country == "السعودية" })
    }

    @Test
    fun allChoicesBuildOnlyEveryAyahUrls() {
        QuranReciters.ALL.forEach { reciter ->
            assertEquals(
                "https://everyayah.com/data/${reciter.folder}/002255.mp3",
                QuranReciters.ayahUrl(reciter, 2, 255),
            )
        }
    }

    @Test
    fun allPreviousChoicesAndFourRestoredRecitersRemainAvailable() {
        val previousIds = listOf(
            "abdelbaset", "minshawi", "minshawi_mujawwad", "husary", "husary_mujawwad",
            "al_banna", "tablaway", "sudais", "muaiqly", "qatami", "dossary", "alafasy",
        )
        assertTrue(previousIds.all { id -> QuranReciters.ALL.any { it.id == id } })
        val expected = mapOf(
            "al_banna" to "mahmoud_ali_al_banna_32kbps",
            "tablaway" to "Mohammad_al_Tablaway_128kbps",
            "qatami" to "Nasser_Alqatami_128kbps",
            "dossary" to "Yasser_Ad-Dussary_128kbps",
        )
        expected.forEach { (id, folder) -> assertEquals(folder, QuranReciters.byId(id).folder) }
    }

    @Test
    fun unknownSavedReciterFallsBackToDefault() {
        assertEquals("alafasy", QuranReciters.DEFAULT_ID)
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
