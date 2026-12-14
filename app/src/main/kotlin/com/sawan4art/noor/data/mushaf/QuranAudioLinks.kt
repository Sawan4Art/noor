package com.sawan4art.noor.data.mushaf

import android.content.Context
import com.sawan4art.noor.domain.mushaf.QuranReciters
import java.util.concurrent.ConcurrentHashMap

/**
 * Static, bundled per-ayah URL catalog.
 *
 * Each asset line is already a complete HTTPS URL copied from the verified
 * EveryAyah file manifest. This class only looks up a stored string; it never
 * constructs, rewrites, fetches, or falls back to another URL source.
 */
object QuranAudioLinks {
    private const val ASSET_DIRECTORY = "audio_links"
    private val cache = ConcurrentHashMap<String, List<String>>()

    fun url(context: Context, reciterId: String, sura: Int, ayah: Int): String? {
        if (QuranReciters.ALL.none { it.id == reciterId }) return null
        if (sura !in 1..114 || ayah < 1) return null

        val urls = runCatching {
            cache[reciterId] ?: synchronized(cache) {
                cache[reciterId] ?: context.applicationContext.assets
                    .open("$ASSET_DIRECTORY/$reciterId.txt")
                    .bufferedReader(Charsets.UTF_8)
                    .useLines { lines -> lines.toList() }
                    .also { loaded -> cache[reciterId] = loaded }
            }
        }.getOrNull() ?: return null

        val index = runCatching { MushafDb.globalAyah(context, sura, ayah) - 1 }
            .getOrDefault(-1)
        if (index !in urls.indices) return null

        return urls[index].takeIf { value ->
            value.startsWith("https://everyayah.com/data/") &&
                value.endsWith(".mp3") &&
                !value.contains('\\r') &&
                !value.contains('\\n')
        }
    }
}
