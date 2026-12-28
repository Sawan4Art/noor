package com.sawan4art.noor.domain.khutbah

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * **نظام قوالب خطبة الجمعة** — أمر المالك 2026-12-26: «المطلوب إضافة
 * نظام قوالب في قسم خطبة الجمعة (يضيفها الإمام بنفسه)»:
 *
 * 1. **قوالب المقدمة والخاتمة**: بدلاً من مقدمةٍ واحدةٍ وخاتمةٍ واحدةٍ
 *    قوائمٌ يديرها الإمام — كل قالبٍ اسمٌ ونصٌّ ووصفٌ اختياري، مع
 *    إضافةٍ وتعديلٍ وحذفٍ وإعادة ترتيبٍ وتحديدٍ لقالبٍ افتراضي، وعند
 *    الإدراج في شاشة الكتابة قائمةٌ بكل القوالب مع معاينةٍ قبل الإدراج.
 * 2. **تصدير واستيراد**: ملفٌ JSON واحدٌ يحمل قوالب المقدمة والخاتمة.
 *
 * **قوالب هياكل الخطبة أُزيلت نهائيًّا** — أمر المالك 2026-12-29 البند ٦:
 * «استبدل قسم «قوالب هياكل الخطبة» بالكامل بقسم «الخطب المحفوظة»» —
 * مكتبة الخطب الكاملة في [KhutbahSavedSermons] مكانها، وملفات التصدير
 * القديمة التي تحمل قائمة «outlines» تُستورد عاديًّا وتُهمَل قائمةُ
 * الهياكل فيها بلا إخلالٍ بالمقدمات والخواتم.
 *
 * القوالب قائمةٌ حرةٌ بلا سقفٍ مسبق، وتُحفظ في DataStore صفوفاً JSON
 * (لا قاعدةَ بياناتٍ جديدةً ولا وزناً على الـAPK)، والهجرة من القالبين
 * الفرديين القديمين تحفظ تعديلَ المالك السابق قالباً افتراضياً أول.
 */

/** قالب نصّي (مقدمة أو خاتمة) يضيفه الإمام — اسمٌ ونصٌّ ووصفٌ اختياري */
data class KhutbahTemplate(
    val id: String,
    val name: String,
    val text: String,
    val description: String = "",
    val isDefault: Boolean = false,
)

/** حزمة قوالب التصدير والاستيراد — المقدمات والخواتم (أمر 2026-12-29) */
data class KhutbahTemplatesPack(
    val intros: List<KhutbahTemplate> = emptyList(),
    val conclusions: List<KhutbahTemplate> = emptyList(),
)

object KhutbahTemplates {

    /** بصمة ملف التصدير — ملفاتٌ أخرى تُرفض عند الاستيراد */
    const val EXPORT_KIND = "noor-khutbah-templates"

    /** نسخة شكل الملف — للتوافق المستقبلي */
    const val EXPORT_VERSION = 1

    /** اسم ملف التصدير المقترح */
    const val EXPORT_FILENAME = "noor-almuslim-khutbah-templates.json"

    /** اسم قالب المقدمة الافتراضي المنقول من القالب المعهد */
    const val DEFAULT_INTRO_NAME = "المقدمة الافتراضية"

    /** اسم قالب الخاتمة الافتراضي المنقول من القالب المعهد */
    const val DEFAULT_CONCLUSION_NAME = "الخاتمة الافتراضية"

    /** معرّف جديد فريد للقالب */
    fun newId(): String = "kt-" + UUID.randomUUID().toString().substring(0, 8)

    // ===== أدوات القائمة الصافية =====

    /**
     * إعادة ترتيب عنصرٍ بالتقديم/التأخير خطوةً — خارج المدى يعود
     * بالقائمة كما هي بلا تغيير (تحصين).
     */
    fun <T> move(list: List<T>, index: Int, delta: Int): List<T> {
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return list
        val mutable = list.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        return mutable.toList()
    }

    /**
     * تثبيت الافتراضي الواحد: القائمة الفارغة كما هي، ولا افتراضيٌّ
     * فالأول يصير افتراضياً، وأكثر من افتراضيٍّ فالأولُ منها فقط.
     */
    fun <T> withSingleDefault(list: List<T>, isDefault: (T) -> Boolean, setDefault: (T, Boolean) -> T): List<T> {
        if (list.isEmpty()) return list
        val first = list.indexOfFirst(isDefault)
        val chosen = if (first >= 0) first else 0
        return list.mapIndexed { i, item -> setDefault(item, i == chosen) }
    }

    /** ترتيب قائمة الاختيار: الافتراضي أولًا ثم ترتيب الحفظ الأصلي */
    fun <T> sortedForChooser(list: List<T>, isDefault: (T) -> Boolean): List<T> =
        list.sortedByDescending { if (isDefault(it)) 1 else 0 }

    // ===== قوالب المقدمة والخاتمة =====

    /**
     * تحميل قوالب المقدمة: المخزَّن JSON أولًا، وإن غاب أو تلفّ فهجرة
     * المقدمة الفردية القديمة قالباً افتراضياً — ولا تعديلٌ سابقٌ يضيع.
     */
    fun loadIntroTemplates(storedJson: String?, legacySingle: String?): List<KhutbahTemplate> =
        storedJson?.takeIf { it.isNotBlank() }
            ?.let { parseTemplates(it) }
            ?: seedFromLegacy(legacySingle, DEFAULT_INTRO_NAME, KhutbahLibrary.INTRO_TEMPLATE)

    /** تحميل قوالب الخاتمة بنفس مبدأ المقدمة */
    fun loadConclusionTemplates(storedJson: String?, legacySingle: String?): List<KhutbahTemplate> =
        storedJson?.takeIf { it.isNotBlank() }
            ?.let { parseTemplates(it) }
            ?: seedFromLegacy(legacySingle, DEFAULT_CONCLUSION_NAME, KhutbahLibrary.CONCLUSION_TEMPLATE)

    /**
     * بذور الهجرة: نصٌّ قديمٌ معدّلٌ يصير قالباً افتراضياً واحداً،
     * والفراغ يعود بالقالب المعهد [KhutbahLibrary].
     */
    private fun seedFromLegacy(legacy: String?, name: String, builtin: String): List<KhutbahTemplate> {
        val text = legacy?.takeIf { it.isNotBlank() }?.trim() ?: builtin.trim()
        return listOf(KhutbahTemplate(id = newId(), name = name, text = text, isDefault = true))
    }

    // ===== ملف التصدير والاستيراد — JSON =====

    /** بناء ملف التصدير من قوالب المقدمة والخاتمة (أمر 2026-12-29) */
    fun packToJson(pack: KhutbahTemplatesPack): String {
        val root = JSONObject()
        root.put("kind", EXPORT_KIND)
        root.put("version", EXPORT_VERSION)
        root.put("intros", templatesArrayToJson(pack.intros))
        root.put("conclusions", templatesArrayToJson(pack.conclusions))
        return root.toString(2)
    }

    /**
     * قراءة ملف الاستيراد — الملف الغريبُ أو التالفُ أو غير الحامل
     * لبصمة [EXPORT_KIND] يعود بصفرٍ (null) فلا يُستبدل شيء؛ وقائمة
     * «outlines» في ملفات الإصدارات السابقة تُهمَل (الهياكل أُزيلت —
     * أمر المالك 2026-12-29 البند ٦) ولا تُفسد المقدمات والخواتم.
     */
    fun packFromJson(json: String): KhutbahTemplatesPack? = runCatching {
        val root = JSONObject(json)
        if (root.optString("kind") != EXPORT_KIND) return null
        KhutbahTemplatesPack(
            intros = parseTemplates(root.optJSONArray("intros") ?: newTemplatesArray()),
            conclusions = parseTemplates(root.optJSONArray("conclusions") ?: newTemplatesArray()),
        )
    }.getOrNull()

    /** صف قوالب نصية إلى JSON — للحفظ في DataStore وللملف معاً */
    fun templatesArrayToJson(templates: List<KhutbahTemplate>): JSONArray {
        val array = JSONArray()
        for (t in templates) {
            val o = JSONObject()
            o.put("id", t.id)
            o.put("name", t.name)
            o.put("text", t.text)
            if (t.description.isNotBlank()) o.put("description", t.description)
            if (t.isDefault) o.put("isDefault", true)
            array.put(o)
        }
        return array
    }

    private fun newTemplatesArray() = JSONArray()

    /** قراءة صف قوالب نصية — التالف يعود بقائمةٍ فارغةٍ آمنة */
    fun parseTemplates(json: String): List<KhutbahTemplate>? = runCatching {
        parseTemplates(JSONArray(json))
    }.getOrNull()

    private fun parseTemplates(array: JSONArray): List<KhutbahTemplate> {
        val result = mutableListOf<KhutbahTemplate>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            val text = o.optString("text")
            if (name.isEmpty() || text.isBlank()) continue
            result.add(
                KhutbahTemplate(
                    id = o.optString("id").ifBlank { newId() },
                    name = name,
                    text = text,
                    description = o.optString("description").trim(),
                    isDefault = o.optBoolean("isDefault", false),
                ),
            )
        }
        return result
    }
}
