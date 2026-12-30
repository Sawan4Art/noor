package com.sawan4art.noor.domain.khutbah

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * **الخطب المحفوظة** — أمر المالك 2026-12-29 البند ٦: «استبدل قسم
 * «قوالب هياكل الخطبة» بقسم «الخطب المحفوظة»: السماح بحفظ أكثر من
 * خطبة (كل خطبة بعنوان وتاريخ)، وقائمة الخطب المحفوظة للاختيار بينها،
 * وفتح أي خطبة محفوظة للتعديل/العرض/الحذف، وإمكانية اختيار خطبة
 * محددة لتكون خطبة الجمعة القادمة».
 *
 * كل خطبةٍ سجلٌّ مستقلٌّ (معرّف + عنوان + نص + تاريخ الحفظ + شارة
 * «خطبة الجمعة القادمة»)، وتُحفظ صفوفاً JSON في DataStore كما القوالب —
 * لا قاعدةَ بياناتٍ جديدةً ولا وزناً على الـAPK. التحديد خطبةً للجمعة
 * ينسخ محتواها إلى خطبة اليوم في كتابةٍ ذرّيةٍ واحدةٍ من طبقة
 * التخزين (NoorSettings) فتعرضها زرُ الرئيسية يوم الجمعة.
 */

/** خطبة محفوظة في مكتبة الإمام — عنوان ونص وتاريخ الحفظ وشارة التحديد */
data class KhutbahSavedSermon(
    val id: String,
    val title: String,
    val text: String,
    val dateMillis: Long,
    /** مُحدَّدة خطبةً للجمعة القادمة — واحدةٌ فقط في القائمة */
    val isNext: Boolean = false,
)

object KhutbahSavedSermons {

    /** معرّف جديد فريد لخطبة محفوظة */
    fun newId(): String = "ks-" + UUID.randomUUID().toString().substring(0, 8)

    // ===== القائمة الصافية — عملياتٌ نقيةٌ تُختبر بالوحدة =====

    /**
     * إضافة نسخةٍ جديدةٍ من خطبة اليوم إلى المكتبة: عنوانٌ ونصٌّ فارغان
     * لا يُحفظان (تعود القيمة صفراً فلا تغيير)، والمحفوظ يضاف بنهاية
     * القائمة بتاريخ اللحظة.
     */
    fun addCopy(
        list: List<KhutbahSavedSermon>,
        title: String,
        text: String,
        nowMillis: Long,
    ): List<KhutbahSavedSermon>? {
        if (title.isBlank() && text.isBlank()) return null
        return list + KhutbahSavedSermon(
            id = newId(),
            title = title.trim(),
            text = text,
            dateMillis = nowMillis,
        )
    }

    /**
     * إضافةٌ بحصانةٍ من التكرار — للحفظ التلقائي من المحرر (أمر المالك
     * 2026-12-31: «عند الحفظ تظهر الخطبة تلقائياً في الخطب المحفوظة»):
     * ضغطات «حفظ» متتالية على نفس الخطبة لا تنسخ نسخاً مكررةً — النسخة
     * المطابقة تماماً (عنوان مقصوص ونص) موجودةً تعود بالقائمة بلا تغيير،
     * والمتغيّرة تُضاف نسخةً جديدةً بتاريخ اللحظة.
     */
    fun addCopyIfChanged(
        list: List<KhutbahSavedSermon>,
        title: String,
        text: String,
        nowMillis: Long,
    ): List<KhutbahSavedSermon>? {
        if (title.isBlank() && text.isBlank()) return null
        val trimmed = title.trim()
        if (list.any { it.title == trimmed && it.text == text }) return null
        return list + KhutbahSavedSermon(
            id = newId(),
            title = trimmed,
            text = text,
            dateMillis = nowMillis,
        )
    }

    /**
     * حفظ تعديل خطبةٍ محفوظةٍ بالمعرّف — المعرّف الغريب يعود بالقائمة
     * كما هي بلا تغيير (تحصين)، والتاريخ يُحدَّث لحظة الحفظ كي يعكس
     * آخر تعديل، وشارة التحديد تبقى على صاحبتها.
     */
    fun upsert(
        list: List<KhutbahSavedSermon>,
        id: String,
        title: String,
        text: String,
        nowMillis: Long,
    ): List<KhutbahSavedSermon> {
        if (list.none { it.id == id }) return list
        return list.map { sermon ->
            if (sermon.id == id) {
                sermon.copy(title = title.trim(), text = text, dateMillis = nowMillis)
            } else {
                sermon
            }
        }
    }

    /**
     * تحديد خطبة الجمعة القادمة — شارةٌ واحدةٌ فقط: المعرف الغريب يعود
     * بالقائمة كما هي، واختيار خطبةٍ أخرى ينتزع الشارة من سابقتها.
     */
    fun withSelection(list: List<KhutbahSavedSermon>, id: String): List<KhutbahSavedSermon> {
        if (list.none { it.id == id }) return list
        return list.map { it.copy(isNext = it.id == id) }
    }

    /** حذف خطبةٍ محفوظةٍ بالمعرّف — الغائب لا يغيّر شيئاً */
    fun without(list: List<KhutbahSavedSermon>, id: String): List<KhutbahSavedSermon> =
        list.filterNot { it.id == id }

    /** الخطبة المحددة خطبةً للجمعة القادمة — إن وُجدت */
    fun selected(list: List<KhutbahSavedSermon>): KhutbahSavedSermon? =
        list.firstOrNull { it.isNext }

    /**
     * ترتيب العرض: المحددة خطبةً للجمعة أولًا كي تُرى فوراً، ثم
     * الأحدث حفظاً فالأقدم.
     */
    fun sortedForDisplay(list: List<KhutbahSavedSermon>): List<KhutbahSavedSermon> =
        list.sortedWith(
            compareByDescending<KhutbahSavedSermon> { it.isNext }
                .thenByDescending { it.dateMillis },
        )

    // ===== JSON — الحفظ في DataStore صفٍّ واحدٍ كما القوالب =====

    /** صف الخطب إلى JSON — للحفظ في DataStore */
    fun toJson(list: List<KhutbahSavedSermon>): JSONArray {
        val array = JSONArray()
        for (s in list) {
            val o = JSONObject()
            o.put("id", s.id)
            o.put("title", s.title)
            o.put("text", s.text)
            o.put("date", s.dateMillis)
            if (s.isNext) o.put("isNext", true)
            array.put(o)
        }
        return array
    }

    /** قراءة صف الخطب المحفوظة — المخزَّن الغائب يعود بقائمةٍ فارغة */
    fun load(storedJson: String?): List<KhutbahSavedSermon> =
        storedJson?.takeIf { it.isNotBlank() }?.let { parse(it) } ?: emptyList()

    /** قراءة JSON — التالف يعود بقائمةٍ فارغةٍ آمنةٍ فلا انهيار */
    fun parse(json: String): List<KhutbahSavedSermon>? = runCatching {
        parse(JSONArray(json))
    }.getOrNull()

    private fun parse(array: JSONArray): List<KhutbahSavedSermon> {
        val result = mutableListOf<KhutbahSavedSermon>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val text = o.optString("text")
            val title = o.optString("title").trim()
            if (title.isEmpty() && text.isBlank()) continue
            result.add(
                KhutbahSavedSermon(
                    id = o.optString("id").ifBlank { newId() },
                    title = title,
                    text = text,
                    dateMillis = o.optLong("date", 0L),
                    isNext = o.optBoolean("isNext", false),
                ),
            )
        }
        // التحديد واحدةٌ فقط: إن حمل المخزَّن أكثر من شارةٍ فالأولى
        // تُبقى وما عداهما يفقد شارته
        val firstNext = result.indexOfFirst { it.isNext }
        if (firstNext >= 0) {
            return result.mapIndexed { i, s -> if (i != firstNext) s.copy(isNext = false) else s }
        }
        return result
    }
}
