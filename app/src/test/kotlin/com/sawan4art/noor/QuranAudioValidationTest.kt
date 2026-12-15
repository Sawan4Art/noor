package com.sawan4art.noor

import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAudioValidationTest {

    @Test
    fun allThirtyRecitersResolveToIndependentLocalDatabases() {
        assertEquals(30, QuranReciters.ALL.size)
        assertEquals(30, QuranReciters.ALL.map { it.dbKey }.toSet().size)
        assertEquals(30, QuranReciters.ALL.map { it.name }.toSet().size)
        // لا توليد روابط: القائمة معرّفاتٌ فقط، وكل رابطٍ يُقرأ من عمود
        // url في قاعدة القارئ عبر ReciterDatabaseManager
        assertTrue(QuranReciters.ALL.all { it.dbKey.isNotBlank() })
    }

    @Test
    fun allPreviousStableChoicesArePreserved() {
        val previousIds = listOf(
            "abdelbaset", "minshawi", "minshawi_mujawwad", "husary", "husary_mujawwad",
            "al_banna", "tablaway", "muaiqly", "qatami", "dossary", "alafasy",
        )
        previousIds.forEach { id -> assertTrue(QuranReciters.ALL.any { it.id == id }) }
    }

    @Test
    fun knownRecitersUseTheirReciterKeyDatabaseFiles() {
        val expected = mapOf(
            "al_banna" to "mahmoud_albanna",
            "tablaway" to "mohammad_al_tablaway",
            "qatami" to "nasser_alqatami",
            "dossary" to "yasser_aldosari",
        )
        expected.forEach { (id, dbKey) ->
            assertEquals(dbKey, QuranReciters.byId(id).dbKey)
        }
    }
}
