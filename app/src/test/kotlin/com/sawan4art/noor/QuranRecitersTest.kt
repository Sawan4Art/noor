package com.sawan4art.noor

import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import com.sawan4art.noor.domain.mushaf.QuranAudioMath
import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranRecitersTest {

    @Test
    fun `catalog contains thirty configured EveryAyah reciter choices`() {
        assertEquals(30, QuranReciters.COUNT)
        assertEquals(30, QuranReciters.ALL.size)
        assertEquals(30, QuranReciters.ALL.map { it.id }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.folder }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.name }.toSet().size)
        assertEquals(10, QuranReciters.EGYPTIAN_COUNT)
        assertEquals(20, QuranReciters.OTHER_COUNT)
        assertEquals(10, QuranReciters.ALL.count { it.origin == QuranReciters.Origin.EGYPTIAN })
        assertEquals(20, QuranReciters.ALL.count { it.origin == QuranReciters.Origin.OTHER })
        assertTrue(QuranReciters.ALL.all { it.id.isNotBlank() && it.folder.isNotBlank() })
    }

    @Test
    fun `all reciters use the EveryAyah folder URL convention`() {
        for (reciter in QuranReciters.ALL) {
            assertEquals(
                "https://everyayah.com/data/${reciter.folder}/002255.mp3",
                QuranReciters.ayahUrl(reciter, 2, 255),
            )
            val urls = QuranReciters.ayahSourceUrls(reciter, 2, 255, 262)
            assertEquals(listOf(QuranReciters.ayahUrl(reciter, 2, 255)), urls)
            assertEquals(urls, QuranReciters.ayahSystemFallbackUrls(reciter, 2, 255, 262))
        }
    }

    @Test
    fun `EveryAyah is the only configured audio host`() {
        for (reciter in QuranReciters.ALL) {
            assertNull(QuranReciters.fallbackUrl(reciter, 262))
            assertNull(QuranReciters.cdnAyahUrl(reciter, 262))
            assertNull(QuranReciters.mirrorRelease(reciter))
            assertNull(QuranReciters.mirrorSurahUrl(reciter, 1))
            assertTrue(QuranReciters.hasNoCdnPath(reciter))
            assertTrue(QuranReciters.hostedAyahUrls(reciter, 1, 1).isEmpty())
        }
        assertTrue(QuranReciters.HOST_AYAH_BASE_URLS.isEmpty())
    }

    @Test
    fun `four previously problematic reciters remain available`() {
        val expected = mapOf(
            "al_banna" to "mahmoud_ali_al_banna_32kbps",
            "tablaway" to "Mohammad_al_Tablaway_128kbps",
            "qatami" to "Nasser_Alqatami_128kbps",
            "dossary" to "Yasser_Ad-Dussary_128kbps",
        )
        for ((id, folder) in expected) {
            val reciter = QuranReciters.byId(id)
            assertEquals(id, reciter.id)
            assertEquals(folder, reciter.folder)
        }
    }

    @Test
    fun `all twelve previous choices remain available with their original ids`() {
        val previousIds = listOf(
            "abdelbaset", "minshawi", "minshawi_mujawwad", "husary", "husary_mujawwad",
            "al_banna", "tablaway", "sudais", "muaiqly", "qatami", "dossary", "alafasy",
        )
        assertTrue(previousIds.all { id -> QuranReciters.ALL.any { it.id == id } })
        assertEquals("minshawi_mujawwad", QuranReciters.byId("minshawi_mujawwad").id)
        assertEquals("husary_mujawwad", QuranReciters.byId("husary_mujawwad").id)
    }

    @Test
    fun `unknown saved reciter safely falls back to default`() {
        assertEquals("alafasy", QuranReciters.DEFAULT_ID)
        assertEquals("alafasy", QuranReciters.byId("unknown-old-id").id)
    }
}

class QuranAudioMathTest {
    @Test
    fun `ayah file names use three digits for surah and ayah`() {
        assertEquals("001001.mp3", QuranAudioMath.ayahFileName(1, 1))
        assertEquals("002255.mp3", QuranAudioMath.ayahFileName(2, 255))
        assertEquals("114006.mp3", QuranAudioMath.ayahFileName(114, 6))
    }

    @Test
    fun `surah and ayah values are safely bounded`() {
        assertEquals("114001.mp3", QuranAudioMath.ayahFileName(120, 1))
        assertEquals("001001.mp3", QuranAudioMath.ayahFileName(1, -5))
    }

    @Test
    fun `surah directory uses three digits`() {
        assertEquals("surah_001", QuranAudioMath.surahDirName(1))
        assertEquals("surah_030", QuranAudioMath.surahDirName(30))
    }

    @Test
    fun `download count follows surah ayah count`() {
        assertEquals(286, QuranAudioMath.surahFileCount(2, 286))
        assertEquals(0, QuranAudioMath.surahFileCount(2, -1))
    }

    @Test
    fun `estimated size scales with ayah count`() {
        assertEquals(0L, QuranAudioMath.estimatedBytes(0))
        assertEquals(QuranAudioMath.AYAH_ESTIMATED_BYTES * 7, QuranAudioMath.estimatedBytes(7))
    }

    @Test
    fun `zip entry validation rejects paths and other surahs`() {
        assertTrue(QuranAudioMath.validZipEntry("001001.mp3", 1))
        assertTrue(QuranAudioMath.validZipEntry("002255.mp3", 2))
        assertFalse(QuranAudioMath.validZipEntry("001001.mp3", 2))
        assertFalse(QuranAudioMath.validZipEntry("../evil.mp3", 2))
        assertFalse(QuranAudioMath.validZipEntry("002001.mp3.bak", 2))
        assertEquals(255, QuranAudioMath.zipEntryAyah("002255.mp3"))
        assertEquals(0, QuranAudioMath.zipEntryAyah("bad.mp3"))
    }
}

class QuranAudioRouteTest {
    @Test
    fun `parallel downloader abort threshold remains deterministic`() {
        assertTrue(QuranAudioLibrary.shouldAbortPerAyah(0, 12, 8))
        assertFalse(QuranAudioLibrary.shouldAbortPerAyah(1, 12, 8))
        assertFalse(QuranAudioLibrary.shouldAbortPerAyah(0, 7, 8))
        assertFalse(QuranAudioLibrary.shouldAbortPerAyah(0, 12, 0))
    }
}
