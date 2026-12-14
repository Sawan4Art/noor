package com.sawan4art.noor.data.mushaf

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.json.JSONObject

/**
 * Remote EveryAyah directory overrides.
 *
 * Firestore collection: reciters/{reciterId}
 * Required field: baseUrl (a direct HTTPS EveryAyah directory URL).
 * The bundled QuranReciters catalog remains the offline fallback.
 */
object FirestoreReciterCatalog {
    private const val PREFS = "firestore_reciter_catalog"
    private const val KEY = "base_urls"
    private const val COLLECTION = "reciters"

    @Volatile
    private var initialized = false

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    val cached = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .getString(KEY, null)
                    if (!cached.isNullOrBlank()) {
                        runCatching {
                            val json = JSONObject(cached)
                            val values = buildMap {
                                val keys = json.keys()
                                while (keys.hasNext()) {
                                    val id = keys.next()
                                    val url = json.optString(id)
                                    if (isAllowedBaseUrl(url)) put(id, url.trimEnd('/'))
                                }
                            }
                            QuranReciters.installRemoteBaseUrls(values)
                        }
                    }
                    initialized = true
                }
            }
        }

        FirebaseFirestore.getInstance().collection(COLLECTION).get()
            .addOnSuccessListener { snapshot ->
                val values = buildMap {
                    for (document in snapshot.documents) {
                        val id = document.id
                        val baseUrl = document.getString("baseUrl")
                            ?: document.getString("base_url")
                            ?: document.getString("folder")?.let { folder ->
                                "https://everyayah.com/data/${folder.trim('/')}"
                            }
                        if (id.isNotBlank() && !baseUrl.isNullOrBlank() && isAllowedBaseUrl(baseUrl)) {
                            put(id, baseUrl.trimEnd('/'))
                        }
                    }
                }
                if (values.isNotEmpty()) {
                    QuranReciters.installRemoteBaseUrls(values)
                    val json = JSONObject()
                    values.forEach { (id, url) -> json.put(id, url) }
                    appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putString(KEY, json.toString()).apply()
                }
            }
            .addOnFailureListener {
                // Keep the last validated cache or bundled catalog; audio remains usable offline.
            }
    }

    private fun isAllowedBaseUrl(value: String): Boolean = runCatching {
        val uri = java.net.URI(value.trim())
        uri.scheme == "https" &&
            uri.host.equals("everyayah.com", ignoreCase = true) &&
            uri.path.startsWith("/data/") &&
            uri.query == null && uri.userInfo == null
    }.getOrDefault(false)
}
