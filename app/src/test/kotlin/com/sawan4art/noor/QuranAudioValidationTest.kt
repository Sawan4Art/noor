package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.QuranAudioMath
import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAudioValidationTest {

    @Test
    fun allThirtyRecitersHaveStableIdsAndUniqueNames() {
        assertEquals(30, QuranReciters.ALL.size)
        assertEquals(30, QuranReciters.ALL.map { it.id }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.name }.toSet().size)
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
    fun fourRestoredRecitersRemainAvailable() {
        val ids = listOf("al_banna", "tablaway", "qatami", "dossary")
        ids.forEach { id -> assertTrue(QuranReciters.ALL.any { it.id == id }) }
    }

    @Test
    fun localFileNameIsOnlyAStorageName() {
        assertEquals("001001.mp3", QuranAudioMath.localAudioFileName(1, 1))
        assertEquals("002255.mp3", QuranAudioMath.localAudioFileName(2, 255))
        assertEquals("114006.mp3", QuranAudioMath.localAudioFileName(114, 6))
    }
}
