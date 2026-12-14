package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAudioValidationTest {

    @Test
    fun allThirtyRecitersResolveToIndependentEveryAyahFolders() {
        assertEquals(30, QuranReciters.ALL.size)
        assertEquals(30, QuranReciters.ALL.map { it.folder }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.name }.toSet().size)

        for (reciter in QuranReciters.ALL) {
            val url = QuranReciters.ayahUrl(reciter, 1, 1)
            assertEquals(
                "https://everyayah.com/data/${reciter.folder}/001001.mp3",
                url,
            )
            assertTrue(url.startsWith(QuranReciters.DATA_BASE_URL))
            assertTrue(url.endsWith("/001001.mp3"))
            assertTrue(QuranReciters.ayahSourceUrls(reciter, 1, 1, 1) == listOf(url))
            assertTrue(QuranReciters.ayahSystemFallbackUrls(reciter, 1, 1, 1) == listOf(url))
        }
    }

    @Test
    fun allPreviousTwelveChoicesArePreserved() {
        val previousIds = listOf(
            "abdelbaset", "minshawi", "minshawi_mujawwad", "husary", "husary_mujawwad",
            "al_banna", "tablaway", "sudais", "muaiqly", "qatami", "dossary", "alafasy",
        )
        previousIds.forEach { id -> assertTrue(QuranReciters.ALL.any { it.id == id }) }
    }

    @Test
    fun fourRestoredRecitersUseTheirEveryAyahFolders() {
        val expected = mapOf(
            "al_banna" to "mahmoud_ali_al_banna_32kbps",
            "tablaway" to "Mohammad_al_Tablaway_128kbps",
            "qatami" to "Nasser_Alqatami_128kbps",
            "dossary" to "Yasser_Ad-Dussary_128kbps",
        )
        expected.forEach { (id, folder) ->
            assertEquals(folder, QuranReciters.byId(id).folder)
        }
    }
}
