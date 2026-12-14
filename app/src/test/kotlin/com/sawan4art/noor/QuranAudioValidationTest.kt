package com.sawan4art.noor

import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuranAudioValidationTest {

    private fun frame(): ByteArray = byteArrayOf(
        0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte(),
    ) + ByteArray(512)

    @Test
    fun validMpegLayerThreeFrameIsAccepted() {
        val bytes = frame()
        assertTrue(QuranAudioLibrary.sniffAudio(bytes, bytes.size))
    }

    @Test
    fun htmlAndId3HeaderWithoutAudioAreRejected() {
        val html = "<html>blocked</html>".toByteArray()
        assertFalse(QuranAudioLibrary.sniffAudio(html, html.size))

        val id3Only = byteArrayOf(
            0x49, 0x44, 0x33, 0x04, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        ) + ByteArray(512)
        assertFalse(QuranAudioLibrary.sniffAudio(id3Only, id3Only.size))
    }

    @Test
    fun fileValidationSkipsId3AndRequiresAnActualMpegFrame() {
        val file = File.createTempFile("noor-audio-check", ".mp3")
        try {
            val id3 = byteArrayOf(
                0x49, 0x44, 0x33, 0x04, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            )
            file.writeBytes(id3 + frame())
            assertTrue(QuranAudioLibrary.isAudioFile(file))

            file.writeBytes(id3 + ByteArray(512))
            assertFalse(QuranAudioLibrary.isAudioFile(file))
        } finally {
            file.delete()
        }
    }
    @Test
    fun fourRestoredRecitersHaveIndependentHostedAudioAndMirrorSources() {
        val expected = mapOf(
            "al_banna" to ("ayah-banna" to "audio-v1"),
            "tablaway" to ("ayah-tablawy" to "audio-v1"),
            "qatami" to ("ayah-qatami" to "audio-v2"),
            "dossary" to ("ayah-dossary" to "audio-v3"),
        )

        expected.forEach { (id, mapping) ->
            val reciter = QuranReciters.byId(id)
            assertTrue(QuranReciters.ALL.any { it.id == id })
            assertTrue(QuranReciters.hasNoCdnPath(reciter))
            assertTrue(QuranReciters.hostAyahBranch(reciter) == mapping.first)
            assertTrue(QuranReciters.mirrorRelease(reciter) == mapping.second)

            val hosted = QuranReciters.hostedAyahUrls(reciter, 1, 1)
            assertTrue(hosted.size >= 4)
            assertTrue(hosted.all { it.contains("/${mapping.first}/") })
            assertTrue(QuranReciters.hostedAyahGithackUrl(reciter, 1, 1)!!.contains(mapping.first))
            assertTrue(QuranReciters.hostedAyahRawUrl(reciter, 1, 1)!!.contains(mapping.first))
            assertTrue(QuranReciters.ayahSourceUrls(reciter, 1, 1, 1).isNotEmpty())
            assertTrue(QuranReciters.mirrorSurahUrl(reciter, 1)!!.contains(mapping.second))
        }
    }

}
