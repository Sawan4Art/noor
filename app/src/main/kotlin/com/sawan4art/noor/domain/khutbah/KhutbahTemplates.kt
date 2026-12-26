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
 * 2. **قوالب هياكل الخطبة بعناوينها**: كل قالبٍ هيكلٌ وملاحظاتٌ (ليس
 *    نصّ خطبةٍ جاهزاً) — عنوان الخطبة وعناصرها (مقدمة، آية، حديث،
 *    موضوع ١، موضوع ٢، خاتمة… أو حقول نصية حرة)، واختيار القالب يفتح
 *    محرر خطبةً جديدًا معبّأً بالهيكل فيكتب الإمام بقية المحتوى.
 * 3. **تصدير واستيراد**: ملفٌ JSON واحدٌ يحمل القوالب الثلاثة كلها.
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

/** عنصر هيكل الخطبة — عنوان القسم وملاحظات الإمام تحته */
data class KhutbahOutlineSection(
    val heading: String,
    val notes: String = "",
)

/**
 * قالب هيكل خطبة — **ليس نصّ خطبةٍ جاهزاً** بل عنوانٌ وعناصرٌ وملاحظات
 * يفتتح بها الإمام خطبته فيكتب المحتوى بنفسه.
 */
data class KhutbahOutline(
    val id: String,
    val name: String,
    val title: String = "",
    val sections: List<KhutbahOutlineSection> = emptyList(),
    val description: String = "",
    val isDefault: Boolean = false,
)

/** حزمة القوالب الثلاثة معاً — شكل ملف التصدير والاستيراد */
data class KhutbahTemplatesPack(
    val intros: List<KhutbahTemplate> = emptyList(),
    val conclusions: List<KhutbahTemplate> = emptyList(),
    val outlines: List<KhutbahOutline> = emptyList(),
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

    /** اسم قالب الهيكل الافتراضي */
    const val DEFAULT_OUTLINE_NAME = "هيكل الخطبة الافتراضي"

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

    // ===== قوالب الهياكل =====

    /**
     * تحميل قوالب الهياكل: المخزَّن JSON أولًا، وإن غاب فالقالب
     * الافتراضي المبذور (عناصر الخطبة الستة المعروفة بملاحظات إرشادية).
     */
    fun loadOutlineTemplates(storedJson: String?): List<KhutbahOutline> =
        storedJson?.takeIf { it.isNotBlank() }
            ?.let { parseOutlines(it) }
            ?: defaultOutlines()

    /** القالب الافتراضي المبذور — الهيكل الست عناصرٍ بملاحظات إرشادية */
    fun defaultOutlines(): List<KhutbahOutline> = listOf(
        KhutbahOutline(
            id = newId(),
            name = DEFAULT_OUTLINE_NAME,
            title = "",
            sections = listOf(
                KhutbahOutlineSection("المقدمة", "افتتح بالحمد لله والصلاة على النبي ﷺ ثم أعلن الموضوع"),
                KhutbahOutlineSection("الآية", "الآية الكريمة التي تُبنى عليها الخطبة"),
                KhutbahOutlineSection("الحديث", "الحديث النبوي الداعم للموضوع"),
                KhutbahOutlineSection("الموضوع الأول", ""),
                KhutbahOutlineSection("الموضوع الثاني", ""),
                KhutbahOutlineSection("الخاتمة", "الاستغفار والدعاء ثم تسليم السلام"),
            ),
            isDefault = true,
        ),
    )

    /**
     * تحويل الهيكل إلى نصِّ خطبةٍ قابلٍ للتحرير يملأ محرراً جديداً:
     * كل عنصرٍ سطرُ عنوانٍ وملاحظاته تحته، والفارغ منهما يُتخطى.
     */
    fun outlineToSermonText(outline: KhutbahOutline): String = outline.sections
        .map { s ->
            val heading = s.heading.trim()
            val notes = s.notes.trim()
            when {
                heading.isEmpty() -> notes
                notes.isEmpty() -> heading
                else -> heading + "\n" + notes
            }
        }
        .filter { it.isNotBlank() }
        .joinToString("\n\n")

    // ===== ملف التصدير والاستيراد — JSON =====

    /** بناء ملف التصدير الكامل من القوالب الثلاثة */
    fun packToJson(pack: KhutbahTemplatesPack): String {
        val root = JSONObject()
        root.put("kind", EXPORT_KIND)
        root.put("version", EXPORT_VERSION)
        root.put("intros", templatesArrayToJson(pack.intros))
        root.put("conclusions", templatesArrayToJson(pack.conclusions))
        root.put("outlines", outlinesArrayToJson(pack.outlines))
        return root.toString(2)
    }

    /**
     * قراءة ملف الاستيراد — الملف الغريبُ أو التالفُ أو غير الحامل
     * لبصمة [EXPORT_KIND] يعود بصفرٍ (null) فلا يُستبدل شيء.
     */
    fun packFromJson(json: String): KhutbahTemplatesPack? = runCatching {
        val root = JSONObject(json)
        if (root.optString("kind") != EXPORT_KIND) return null
        KhutbahTemplatesPack(
            intros = parseTemplates(root.optJSONArray("intros") ?: newTemplatesArray()),
            conclusions = parseTemplates(root.optJSONArray("conclusions") ?: newTemplatesArray()),
            outlines = parseOutlines(root.optJSONArray("outlines") ?: newOutlinesArray()),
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

    /** صف هياكل إلى JSON — بنفس مبدأ القوالب النصية */
    fun outlinesArrayToJson(outlines: List<KhutbahOutline>): JSONArray {
        val array = JSONArray()
        for (o in outlines) {
            val obj = JSONObject()
            obj.put("id", o.id)
            obj.put("name", o.name)
            if (o.title.isNotBlank()) obj.put("title", o.title)
            if (o.description.isNotBlank()) obj.put("description", o.description)
            if (o.isDefault) obj.put("isDefault", true)
            val sections = JSONArray()
            for (s in o.sections) {
                val so = JSONObject()
                so.put("heading", s.heading)
                if (s.notes.isNotBlank()) so.put("notes", s.notes)
                sections.put(so)
            }
            obj.put("sections", sections)
            array.put(obj)
        }
        return array
    }

    private fun newTemplatesArray() = JSONArray()
    private fun newOutlinesArray() = JSONArray()

    /** قراءة صف قوالب نصية — التالف يعود بقائمةٍ فارغةٍ آمنة */
    fun parseTemplates(json: String): List<KhutbahTemplate>? = runCatching {
        parseTemplates(JSONArray(json))
    }.getOrNull()

    /** قراءة صف هياكل — التالف يعود بصفرٍ فتعود البذور */
    fun parseOutlines(json: String): List<KhutbahOutline>? = runCatching {
        parseOutlines(JSONArray(json))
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

    private fun parseOutlines(array: JSONArray): List<KhutbahOutline> {
        val result = mutableListOf<KhutbahOutline>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            val sections = mutableListOf<KhutbahOutlineSection>()
            val sa = o.optJSONArray("sections")
            if (sa != null) {
                for (j in 0 until sa.length()) {
                    val so = sa.optJSONObject(j) ?: continue
                    val heading = so.optString("heading").trim()
                    val notes = so.optString("notes").trim()
                    if (heading.isEmpty() && notes.isEmpty()) continue
                    sections.add(KhutbahOutlineSection(heading = heading, notes = notes))
                }
            }
            result.add(
                KhutbahOutline(
                    id = o.optString("id").ifBlank { newId() },
                    name = name,
                    title = o.optString("title").trim(),
                    sections = sections,
                    description = o.optString("description").trim(),
                    isDefault = o.optBoolean("isDefault", false),
                ),
            )
        }
        return result
    }
}
