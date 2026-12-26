package com.sawan4art.noor

import com.sawan4art.noor.domain.khutbah.KhutbahLibrary
import com.sawan4art.noor.domain.khutbah.KhutbahOutline
import com.sawan4art.noor.domain.khutbah.KhutbahOutlineSection
import com.sawan4art.noor.domain.khutbah.KhutbahTemplate
import com.sawan4art.noor.domain.khutbah.KhutbahTemplates
import com.sawan4art.noor.domain.khutbah.KhutbahTemplatesPack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات **نظام قوالب خطبة الجمعة** — أمر المالك 2026-12-26:
 * قوالب المقدمة والخاتمة (إدارة حرة بلا سقف)، وقوالب هياكل الخطبة
 * (هياكل وليست خطباً جاهزة)، وتصدير واستيراد JSON بكل القوالب.
 *
 * العقد الحاكم: ملف التصدير يحمل بصمة kind فلا ملفٌ غريبٌ يستبدل
 * القوالب، والهجرة تحفظ تعديلَ المالك القديم قالباً افتراضياً أولًا،
 * والافتراضي واحدٌ في كل قائمة مهما فعل الإمام.
 */
class KhutbahTemplatesTest {

    private fun tpl(name: String, text: String, def: Boolean = false, desc: String = "") =
        KhutbahTemplate(id = "id-$name", name = name, text = text, description = desc, isDefault = def)

    // ===== 1) قوالب المقدمة والخاتمة =====

    @Test
    fun `seed from legacy keeps owner's edited text as default`() {
        val legacy = "مقدمة المالك المعدّلة بخطه"
        val list = KhutbahTemplates.loadIntroTemplates(null, legacy)
        assertEquals(1, list.size)
        assertTrue(list[0].isDefault)
        assertEquals(legacy, list[0].text)
    }

    @Test
    fun `seed without legacy falls back to builtin intro`() {
        val list = KhutbahTemplates.loadIntroTemplates(null, "")
        assertEquals(1, list.size)
        assertTrue(list[0].isDefault)
        assertEquals(KhutbahLibrary.INTRO_TEMPLATE.trim(), list[0].text)
    }

    @Test
    fun `conclusion seeding mirrors intro`() {
        val list = KhutbahTemplates.loadConclusionTemplates(null, null)
        assertEquals(1, list.size)
        assertEquals(KhutbahLibrary.CONCLUSION_TEMPLATE.trim(), list[0].text)
    }

    @Test
    fun `stored json wins over legacy seed`() {
        val stored = KhutbahTemplates.templatesArrayToJson(
            listOf(tpl("مقدمة الإمام", "نص الإمام", def = true)),
        ).toString()
        val list = KhutbahTemplates.loadIntroTemplates(stored, "قديم")
        assertEquals(1, list.size)
        assertEquals("نص الإمام", list[0].text)
    }

    @Test
    fun `corrupt stored json falls back to legacy seed`() {
        val list = KhutbahTemplates.loadIntroTemplates("{broken json", "قديم")
        assertEquals("قديم", list[0].text)
    }

    // ===== 2) قوالب الهياكل =====

    @Test
    fun `default outline has the six known elements`() {
        val outlines = KhutbahTemplates.defaultOutlines()
        assertEquals(1, outlines.size)
        assertTrue(outlines[0].isDefault)
        val headings = outlines[0].sections.map { it.heading }
        assertTrue(headings.contains("المقدمة"))
        assertTrue(headings.contains("الآية"))
        assertTrue(headings.contains("الحديث"))
        assertTrue(headings.contains("الخاتمة"))
    }

    @Test
    fun `outline fills a new editor with structure not a ready sermon`() {
        val outline = KhutbahOutline(
            id = "o1",
            name = "هيكل",
            title = "فضل التقوى",
            sections = listOf(
                KhutbahOutlineSection("المقدمة", "افتتح بالحمد"),
                KhutbahOutlineSection("الآية", ""),
                KhutbahOutlineSection("", "ملاحظة بلا عنوان"),
                KhutbahOutlineSection(" ", "   "), // فارغٌ كليًا يُتخطى
            ),
        )
        val text = KhutbahTemplates.outlineToSermonText(outline)
        val blocks = text.split("\n\n")
        assertEquals(3, blocks.size)
        assertEquals("المقدمة\nافتتح بالحمد", blocks[0])
        assertEquals("الآية", blocks[1])
        assertEquals("ملاحظة بلا عنوان", blocks[2])
    }

    // ===== 3) التصدير والاستيراد =====

    @Test
    fun `pack round trip keeps everything`() {
        val pack = KhutbahTemplatesPack(
            intros = listOf(
                tpl("م١", "نص١", def = true, desc = "دائم"),
                tpl("م٢", "نص٢"),
            ),
            conclusions = listOf(tpl("خ١", "نصخ١", def = true)),
            outlines = listOf(
                KhutbahOutline(
                    id = "o1",
                    name = "هيكل١",
                    title = "عنوان",
                    description = "وصف",
                    sections = listOf(
                        KhutbahOutlineSection("المقدمة", "ملاحظة"),
                        KhutbahOutlineSection("الخاتمة", ""),
                    ),
                    isDefault = true,
                ),
            ),
        )
        val json = KhutbahTemplates.packToJson(pack)
        val parsed = KhutbahTemplates.packFromJson(json)
        assertNotNull(parsed)
        assertEquals(2, parsed!!.intros.size)
        assertEquals(1, parsed.conclusions.size)
        assertEquals(1, parsed.outlines.size)
        assertEquals("م١", parsed.intros[0].name)
        assertTrue(parsed.intros[0].isDefault)
        assertFalse(parsed.intros[1].isDefault)
        assertEquals("دائم", parsed.intros[0].description)
        assertEquals("عنوان", parsed.outlines[0].title)
        assertEquals(2, parsed.outlines[0].sections.size)
        assertEquals("ملاحظة", parsed.outlines[0].sections[0].notes)
    }

    @Test
    fun `foreign or corrupt files are rejected`() {
        assertNull(KhutbahTemplates.packFromJson("{}")) // بلا بصمة kind
        assertNull(KhutbahTemplates.packFromJson("""{"kind":"other-file","version":1}"""))
        assertNull(KhutbahTemplates.packFromJson("not json at all"))
        assertNull(KhutbahTemplates.packFromJson(""))
        // صفٌّ فارغٌ سليمٌ لغويًا يعود بقائمةٍ فارغةٍ لا صفر
        assertTrue(KhutbahTemplates.parseTemplates("[]")!!.isEmpty())
    }

    @Test
    fun `templates without name or text are dropped on import`() {
        val json = """[
            {"id":"a","name":"","text":"بلا اسم"},
            {"id":"b","name":"بلا نص","text":"   "},
            {"id":"c","name":"سليم","text":"نص","isDefault":true}
        ]"""
        val list = KhutbahTemplates.parseTemplates(json)!!
        assertEquals(1, list.size)
        assertEquals("سليم", list[0].name)
    }

    // ===== أدوات القائمة =====

    @Test
    fun `move is safe out of range`() {
        val list = listOf("أ", "ب", "ج")
        assertEquals(list, KhutbahTemplates.move(list, 0, -1))
        assertEquals(list, KhutbahTemplates.move(list, 2, 1))
        assertEquals(listOf("ب", "أ", "ج"), KhutbahTemplates.move(list, 0, 1))
        assertEquals(listOf("أ", "ج", "ب"), KhutbahTemplates.move(list, 2, -1))
    }

    @Test
    fun `single default is enforced`() {
        val normalize: (List<KhutbahTemplate>) -> List<KhutbahTemplate> = { list ->
            KhutbahTemplates.withSingleDefault(list, { it.isDefault }, { t, d -> t.copy(isDefault = d) })
        }
        // بلا افتراضي → الأول يصير افتراضياً
        val noDefault = normalize(listOf(tpl("أ", "١"), tpl("ب", "٢")))
        assertTrue(noDefault[0].isDefault)
        assertFalse(noDefault[1].isDefault)
        // أكثر من افتراضي → الأول منها فقط
        val many = normalize(listOf(tpl("أ", "١", def = true), tpl("ب", "٢", def = true)))
        assertTrue(many[0].isDefault)
        assertFalse(many[1].isDefault)
        // الفارغة تبقى فارغة
        assertTrue(normalize(emptyList()).isEmpty())
    }

    @Test
    fun `chooser puts default first and keeps order`() {
        val list = listOf(tpl("أ", "١"), tpl("ب", "٢", def = true), tpl("ج", "٣"))
        val ordered = KhutbahTemplates.sortedForChooser(list) { it.isDefault }
        assertEquals(listOf("ب", "أ", "ج"), ordered.map { it.name })
    }
}
