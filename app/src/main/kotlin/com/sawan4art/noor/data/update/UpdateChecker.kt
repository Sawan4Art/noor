package com.sawan4art.noor.data.update

import com.sawan4art.noor.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * فاحص التحديثات — يسأل واجهة GitHub Releases (الريبو عام فلا توكن مطلوب،
 * والفحص مقيّد بفواصل زمنية في المدير كي لا نستهلك حد الـ 60 طلباً/ساعة لكل IP).
 *
 * القناة العادية الواحدة (بلاغ المالك v1.73: «الغب النظام ده و اعمل اصدار
 * جديد يتثبت على كل الاصدارات الموجوده») — أي إصدارٍ منشورٍ غير مسودةٍ
 * وبملف APK وأحدث من الحالي، وإصدارات المعاينة (prerelease) تُتجاهل —
 * بلا قنواتٍ ولا نكهاتٍ ولا تفضيلات.
 */
object UpdateChecker {

    private const val RELEASES_URL =
        "https://api.github.com/repos/Sawan4Art/noor/releases?per_page=10"

    /** بيان نسخة الموقع — أجزاءُ Pages وبصمةُ السلامة (v1.86) */
    const val SITE_MANIFEST_URL = "https://sawan4art.github.io/noor/version.json"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 12_000

    /**
     * اختيار التحديث من قائمة إصدارات مرتبة (الأحدث أولاً كترتيب الـ API):
     * أول إصدار أحدث من الحالي ويحمل ملف APK (تُتخطى المسودات بلا APK
     * والوسوم الغريبة وإصدارات المعاينة).
     */
    fun pickUpdate(
        releases: List<ReleaseSummary>,
        currentVersion: String,
    ): UpdateInfo? = releases
        .filter { it.apkUrl != null }
        .filter { !it.isPrerelease }
        .filter { NoorVersion.isNewer(it.tag, currentVersion) }
        .mapNotNull { summary ->
            NoorVersion.parse(summary.tag)?.let { version ->
                summary to version
            }
        }
        .maxByOrNull { it.second }
        ?.let { (summary, _) ->
            UpdateInfo(
                tag = summary.tag,
                versionName = summary.tag.removePrefix("v"),
                title = summary.title.ifBlank { summary.tag },
                body = summary.body,
                apkName = summary.apkName!!,
                apkUrl = summary.apkUrl!!,
                apkSizeBytes = summary.apkSizeBytes,
                releaseUrl = summary.releaseUrl,
                publishedAt = summary.publishedAt,
            )
        }

    /**
     * فحص الشبكة الفعلي — v1.86 (بلاغ المالك: «تحميل التحديث بقا بطئ
     * شويه»): **بيان الموقع أولاً** — نسخةُ version.json على GitHub
     * Pages (سحابة Fastly) تحمل أجزاءَ النسخة المقتطعة وبصمةَ SHA-256،
     * فالأجزاء أسرعُ تنزيلاً من أصل الإصدار الواحد على مخزن الأصول،
     * وملاحظات الإصدار (ما الجديد) تُجلب من واجهة الإصدارات كما هي —
     * وإن فشل البيان أو كان أقدمَ من المجرَّب سار الواحدُ القديم
     * بواجهة الإصدارات كما كان. أي خطأ شبكة/تحليل في القناة الاحتياطية
     * يُمرَّر لمن يناديه (المدير يحوّله حالة Failed).
     */
    suspend fun check(currentVersion: String): UpdateInfo? = withContext(Dispatchers.IO) {
        val manifest = runCatching { fetchSiteManifest() }.getOrNull()
        if (manifest != null && NoorVersion.isNewer(manifest.tag, currentVersion)) {
            // ملاحظات الإصدار من واجهة الإصدارات — بلا نصٍّ يفقد البطاقة معناها
            val notes = runCatching {
                pickUpdate(parseReleases(fetchReleasesJson()), currentVersion)
            }.getOrNull()
            return@withContext manifest.copy(
                body = notes?.body.orEmpty().ifBlank { manifest.body },
                title = notes?.title?.takeIf { it.isNotBlank() && it != notes.tag }
                    ?: manifest.title,
            )
        }
        val json = fetchReleasesJson()
        // تطبيقٌ واحدٌ بملفٍ واحدٍ (v1.73) — بلا اختيارٍ بنكهة الحزمة
        val releases = parseReleases(json)
        pickUpdate(releases, currentVersion)
    }

    /**
     * جلب بيان نسخة الموقع وتحليله — null إن فشل الجلب أو كان البيان
     * ناقصَ الأجزاء (فلا طريقٌ أسرع، فالاحتياطي يُدار من المنادي).
     */
    internal fun fetchSiteManifest(): UpdateInfo? {
        val connection = URL(SITE_MANIFEST_URL).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("User-Agent", "noor-almuslim/${'$'}{BuildConfig.VERSION_NAME}")
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) return null
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parseSiteManifest(text)
        } catch (_: Exception) {
            return null
        } finally {
            connection.disconnect()
        }
    }

    /**
     * تحليل بيان النسخة إلى تحديثٍ بأجزاء — دالةٌ نقيةٌ للاختبار:
     * نسخةٌ وأسماءُ وأحجامُ الأجزاء وبصمةُ السلامة، وأصلُ الإصدار
     * عنوانُ احتياطٍ مركَّبٌ من الوسم ليمرّ الطريقُ الواحدُ عند فشل
     * الأجزاء كلها. وبيانٌ ناقصُ الأجزاء يعود null.
     */
    internal fun parseSiteManifest(json: String): UpdateInfo? = runCatching {
        val obj = org.json.JSONObject(json)
        val version = obj.optString("version", "")
        val partsJson = obj.optJSONArray("parts") ?: return null
        if (version.isBlank() || partsJson.length() == 0) return null
        val parts = (0 until partsJson.length()).mapNotNull { i ->
            val part = partsJson.getJSONObject(i)
            val url = part.optString("url", "")
            val bytes = part.optLong("bytes", 0L)
            if (url.isBlank() || bytes <= 0L) return@mapNotNull null
            UpdatePart(
                url = url,
                mirror = part.optString("mirror", ""),
                bytes = bytes,
            )
        }
        if (parts.isEmpty()) return null
        val tag = "v$version"
        UpdateInfo(
            tag = tag,
            versionName = version,
            title = "رفيق النور $version",
            body = "",
            apkName = obj.optString("apk", "noor-almuslim-$tag.apk"),
            apkUrl = "https://github.com/Sawan4Art/noor/releases/download/$tag/" +
                obj.optString("apk", "noor-almuslim-$tag.apk"),
            apkSizeBytes = obj.optLong("size", 0L),
            releaseUrl = "https://github.com/Sawan4Art/noor/releases/tag/$tag",
            publishedAt = obj.optString("updated", ""),
            parts = parts,
            sha256 = obj.optString("sha256", ""),
        )
    }.getOrNull()

    private fun fetchReleasesJson(): String {
        val connection = URL(RELEASES_URL).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            // GitHub يرفض الطلبات بلا User-Agent — اسم التطبيق + نسخته
            connection.setRequestProperty("User-Agent", "noor-almuslim/${BuildConfig.VERSION_NAME}")
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw UpdateException("استجابة غير متوقعة من GitHub: $code")
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /** تحليل مصفوفة إصدارات GitHub — تسامح: عنصر تالف يُتخطى ولا يُسقط البقية.
     *  من إصدارٍ يحمل أكثر من أصلٍ (القديم 1.70→1.72 بمستقرةٍ وألفا) يُختار
     *  أصل المستقرة — أول ملفٍ بلا كلمة alpha — فلا يُعرض على مستخدمٍ
     *  ملفُّ حزمةٍ منفصلةٍ لن يتثبت فوقه، والإصدار بملفٍ واحدٍ يتخذه كما هو */
    internal fun parseReleases(
        json: String,
    ): List<ReleaseSummary> {
        val array = JSONArray(json)
        val summaries = mutableListOf<ReleaseSummary>()
        for (i in 0 until array.length()) {
            runCatching {
                val release = array.getJSONObject(i)
                if (release.optBoolean("draft", false)) return@runCatching
                var apkName: String? = null
                var apkUrl: String? = null
                var apkSize = 0L
                val assets = release.optJSONArray("assets") ?: JSONArray()
                for (j in 0 until assets.length()) {
                    val asset = assets.getJSONObject(j)
                    val name = asset.optString("name", "")
                    if (!name.endsWith(".apk", ignoreCase = true)) continue
                    val isAlphaAsset = name.contains("alpha", ignoreCase = true)
                    if (apkName != null && isAlphaAsset) continue
                    if (apkName == null || !isAlphaAsset) {
                        // أول أصلٍ كخطةٍ احتياطيةٍ ثم بديلُ المستقرة يفوز دائماً
                        apkName = name
                        apkUrl = asset.optString("browser_download_url", "")
                        apkSize = asset.optLong("size", 0L)
                    }
                    if (!isAlphaAsset) break
                }
                summaries.add(
                    ReleaseSummary(
                        tag = release.optString("tag_name", ""),
                        title = release.optString("name", ""),
                        body = release.optString("body", ""),
                        isPrerelease = release.optBoolean("prerelease", false),
                        releaseUrl = release.optString("html_url", ""),
                        publishedAt = release.optString("published_at", ""),
                        apkName = apkName,
                        apkUrl = apkUrl,
                        apkSizeBytes = apkSize,
                    ),
                )
            }
        }
        return summaries
    }
}

/** خطأ فاحص/منزّل التحديث — رسالته عربية جاهزة للعرض */
class UpdateException(message: String) : Exception(message)
