package com.sawan4art.noor.data.mushaf

import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * كتالوج روابط التلاوة الجاهزة من قاعدة Firestore — بلاغ المالك
 * (2026-12-14): «اضافه كل الروابط من ايفري ايه الخاصه ب ٣٠ شيخ في القاعده
 * علشان التطبيق ياخد من القاعده الرابط المراد بدون ما ينشئ هو الرابط
 * منعا لاختلاف او الخطاء عند انشاء الروابط الخاصه بكل ايه».
 *
 * فالقاعدة هي مصدر الروابط: مستندٌ لكل سورةٍ لكل قارئ يحمل روابط
 * آياته كلها جاهزةً ومُتحقَّقاً منها، والتطبيق يقرأ الرابط بمكانه
 * ولا يبنيه بنفسه إلا احتياطاً عند تعذر الوصول للقاعدة كي لا تتوقف
 * التلاوة أبداً (المسار الاحتياطي هو [QuranReciters.ayahUrl] نفسه).
 *
 * مستند السورة: `reciters/{id}/surahs/{sss}` بحقل `urls[]` مفهرسٍ
 * من الآية ١ و`ayahCount` — القراءة الأولى تُثبَّت على القرص في
 * استمرارية Firestore المدمجة فتعمل القراءات اللاحقة بلا إنترنت،
 * وذاكرة الجلسة هنا تمنع انتظار الشبكة بين آيةٍ وأختها في السورة.
 */
object AyahUrlCatalog {

    /** مهلة قراءة مستند السورة من القاعدة — بعدها يأخذ الاستدعائي الاحتياطي */
    internal const val READ_TIMEOUT_MS = 5_000L

    /** بادئة الروابط الصالحة المخزّنة — مصدر التلاوات المعتمد وحده */
    internal const val EXPECTED_PREFIX = "https://"

    /** لاحقة الروابط الصالحة — ملفات صوت الآيات كلها MP3 */
    internal const val EXPECTED_SUFFIX = ".mp3"

    /** ذاكرة الجلسة — «المعرف/السورة» ← قائمة الروابط أو null إن فشلت القراءة */
    private val session = ConcurrentHashMap<String, List<String>?>()

    /** حالةُ خطأٍ متكررٍ لا تُعاد القراءة خلالها كي لا يُنتظر مهلة كل آية */
    private val failedAt = ConcurrentHashMap<String, Long>()

    /** فترة صمت القارئ الفاشل قبل إعادة المحاولة */
    internal const val RETRY_AFTER_MS = 60_000L

    /**
     * رابط الآية الجاهز من القاعدة — أو null فحينها يستخدم المستدعئي
     * البناء المحلي الاحتياطي. القراءة من ذاكرة الجلسة أولاً ثم من
     * Firestore (ذي تثبيتٍ قرصي تلقائي) بمهلة قصيرة.
     */
    suspend fun ayahUrl(reciterId: String, surah: Int, ayah: Int): String? {
        val urls = surahUrls(reciterId, surah) ?: return null
        if (ayah < 1 || ayah > urls.size) return null
        return urls[ayah - 1]
    }

    /**
     * روابط آيات السورة كاملة للقارئ — من الذاكرة أو القاعدة، وnull
     * عند تعذر الوصول أو مستندٍ مبتورٍ لا يُعتمد.
     */
    suspend fun surahUrls(reciterId: String, surah: Int): List<String>? {
        val safeSurah = surah.coerceIn(1, 114)
        val key = "$reciterId/$safeSurah"
        session[key]?.let { return it }
        failedAt[key]?.let { failed ->
            if (System.currentTimeMillis() - failed < RETRY_AFTER_MS) return null
        }
        val fetched = withContext(Dispatchers.IO) {
            fetchSurahDoc(reciterId, safeSurah)
        }
        session[key] = fetched
        if (fetched == null) failedAt[key] = System.currentTimeMillis()
        return fetched
    }

    /** مسح ذاكرتي الجلسة والفشل — للاختبارات والتبديل القسريّ */
    fun clearCache() {
        session.clear()
        failedAt.clear()
    }

    /**
     * جلب مستند السورة من Firestore وحلّه — كلّ لمسةٍ لِـ SDK هنا معزولة
     * في دالةٍ واحدة بكاتِش آمنٍ فبقية الكتالوج نقيةٌ قابلةٌ للاختبار
     * بلا أندرويد، وأي أعطالٍ (تأخير، قاعدة مغلقة، مستند مبتور) تعيد null.
     */
    private suspend fun fetchSurahDoc(
        reciterId: String,
        surah: Int,
    ): List<String>? = withTimeoutOrNull(READ_TIMEOUT_MS) {
        runCatching {
            val db = Firebase.firestore
            val snap = db.collection("reciters").document(reciterId)
                .collection("surahs").document(surahDocId(surah))
                .get().await()
            if (!snap.exists()) return@runCatching null
            parseSurahDoc(snap.data, surah)
        }.getOrNull()
    }

    /** معرّف مستند السورة — «001» حتى «114» بثلاث خانات كما في القاعدة */
    internal fun surahDocId(surah: Int): String = "%03d".format(surah.coerceIn(1, 114))

    /**
     * حلّ بيانات مستند السورة إلى قائمة روابط نظيفة — نقيةٌ وتُختبر:
     * يُرفض المستند المبتور (بلا urls أو ayahCount مخالفٍ لعدّها) أو
     * الذي يحمل رابطاً شاذّاً، كي لا يصل رابطٌ خاطئٌ إلى مشغّل التلاوة.
     */
    internal fun parseSurahDoc(
        data: Map<String, Any?>?,
        surah: Int,
    ): List<String>? {
        if (data == null) return null
        val urls = (data["urls"] as? List<*>)?.filterIsInstance<String>() ?: return null
        val declared = (data["ayahCount"] as? Number)?.toInt()
        if (urls.isEmpty()) return null
        if (declared != null && declared != urls.size) return null
        if (data["surah"] != null && (data["surah"] as? Number)?.toInt() != surah) return null
        return validateUrls(urls) ?: return null
    }

    /**
     * تحقّق روابط السورة شكلياً — كل رابط https سليم بلا فراغاتٍ
     * بلاحقة mp3، وإلا رُفض المستند كله احتياطاً فلا يُبنى التلاوة
     * على قاعدةٍ مشوَّهة.
     */
    internal fun validateUrls(urls: List<String>): List<String>? {
        val ok = urls.all {
            it.startsWith(EXPECTED_PREFIX) &&
                it.endsWith(EXPECTED_SUFFIX) &&
                it.length > EXPECTED_PREFIX.length + EXPECTED_SUFFIX.length &&
                it.none(Char::isWhitespace)
        }
        return if (ok) urls else null
    }
}
