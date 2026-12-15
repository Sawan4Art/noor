package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** تثبيت أسماء مجلدات EveryAyah للقراء الحاليين. */
class EveryAyahSourceTest {

    @Test
    fun allConfiguredRecitersUseTheVerifiedEveryAyahFolder() {
        val expectedFolders = mapOf(
            "abdelbaset" to "Abdul_Basit_Murattal_192kbps",
            "minshawi" to "Minshawy_Murattal_128kbps",
            "minshawi_mujawwad" to "Minshawy_Mujawwad_192kbps",
            "husary" to "Husary_128kbps",
            "husary_mujawwad" to "Husary_128kbps_Mujawwad",
            "al_banna" to "mahmoud_ali_al_banna_32kbps",
            "tablaway" to "Mohammad_al_Tablaway_128kbps",
            "sudais" to "Abdurrahmaan_As-Sudais_192kbps",
            "muaiqly" to "MaherAlMuaiqly128kbps",
            "qatami" to "Nasser_Alqatami_128kbps",
            "dossary" to "Yasser_Ad-Dussary_128kbps",
            "alafasy" to "Alafasy_128kbps",
        )

        assertEquals(30, QuranReciters.ALL.size)
        assertEquals(30, QuranReciters.ALL.map { it.id }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.baseUrl }.toSet().size)
        for ((id, folder) in expectedFolders) {
            val reciter = QuranReciters.byId(id)
            assertEquals("مجلد EveryAyah للقارئ $id", folder, reciter.baseUrl.substringAfterLast('/'))
            val url = QuranReciters.directAudioFileUrl(reciter, 2, 255)
            assertEquals(
                "https://everyayah.com/data/$folder/002255.mp3",
                url,
            )
            assertTrue("مصدر غير معتمد للقارئ $id: $url", url.startsWith("https://everyayah.com/data/"))
        }
    }
}
