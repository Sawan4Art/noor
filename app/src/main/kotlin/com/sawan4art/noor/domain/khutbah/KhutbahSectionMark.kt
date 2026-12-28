package com.sawan4art.noor.domain.khutbah

/**
 * عنوانا أقسام الخطبة والفاصل البصري وإدراجُهما — أمر المالك 2026-12-26:
 * «عند الضغط على إدراج مقدمة جاهزة تُدرج المقدمة في بداية نص الخطبة
 * فوقها عنوان «المقدمة» وبعدها فاصل بصري خط أفقي بلون الثيم/الإطار
 * غير ملاصق لحواف الإطار، وبنفس المبدأ للخاتمة في الذيل».
 *
 * العنوان والفاصل **نصٌّ عادي** داخل خانة الخطبة فتُعدَّل وتُحذف حرّة،
 * ولا يُضافان إذا كانت الخانة فارغة قبل الإدراج. والفاصل سطرُ مدٍّ
 * (تطويل) يُرسَم خطاً أفقياً متصلاً ويتلوّن بلون الإطار في العرض
 * الكامل، والهامش عن حواف الإطار مضمونٌ بحشوة النص الداخلية.
 *
 * ومنع تكرار القسم نفسه (أمر المالك 2026-12-29): «مسموح بإضافة أكثر
 * من مقدمة (مختلفة) وأكثر من خاتمة (مختلفة)، وممنوع إضافة نفس
 * المقدمة أو نفس الخاتمة مرتين في نفس الخطبة» — الفحص عبر
 * [containsSection] قبل الإدراج، وحذفُ القالب من النص يدوياً يعيد
 * فتح باب الإدراج تلقائياً فلا قفلَ دائماً.
 */
object KhutbahSectionMark {

    /** الفاصل البصري — سطرُ مدٍّ خالص يُرسَم خطاً أفقياً متصلاً */
    const val SEPARATOR = "ــــــــــــــــــــــــ"

    /** سطر عنوان قسم — «المقدمة» أو «الخاتمة» وحدهما */
    fun isSectionTitle(line: String): Boolean = line == "المقدمة" || line == "الخاتمة"

    /** سطر فاصل بصري — مدٌّ خالص بلا أي حرفٍ آخر */
    fun isSeparatorLine(line: String): Boolean = line.isNotEmpty() && line.all { it == 'ـ' }

    /**
     * إدراج المقدمة في صدر النص: فوقها العنوان وبعدها الفاصل — والخانة
     * الفارغة تأخذ المقدمة وحدها بلا عنوانٍ ولا فاصل.
     */
    fun insertIntro(current: String, template: String): String {
        val intro = template.trim()
        if (current.isBlank()) return intro
        return "المقدمة\n$SEPARATOR\n$intro\n\n${current.trimEnd()}"
    }

    /** إدراج الخاتمة في ذيل النص بنفس المبدأ — والخانة الفارغة تأخذها وحدها */
    fun insertConclusion(current: String, template: String): String {
        val closing = template.trim()
        if (current.isBlank()) return closing
        return "${current.trimEnd()}\n\nالخاتمة\n$SEPARATOR\n$closing"
    }

    /**
     * هل نصُّ القالب موجودٌ حرفيًّا في الخطبة؟ — أمر المالك 2026-12-29:
     * «ممنوع إضافة نفس المقدمة أو نفس الخاتمة مرتين في نفس الخطبة».
     *
     * المطابقة **بأسطرٍ متتابعةٍ كاملة** لا بجزءٍ من سطرٍ — فلا يخدعُ
     * قالبٌ قصيرٌ قالباً أطول يشترك معه في بداية سطر، والأسطر الفارغة
     * لا تُحسب في الطرفين فتقابل قالباً أدخِل مع فواصل أسطرٍ مختلفة.
     * القالب الفارغ لا يطابق شيئاً، والخانة الفارغة لا تحوي شيئاً.
     */
    fun containsSection(current: String, template: String): Boolean {
        val needle = template.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (needle.isEmpty() || current.isBlank()) return false
        val hay = current.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (needle.size > hay.size) return false
        for (i in 0..hay.size - needle.size) {
            var matched = true
            for (j in needle.indices) {
                if (hay[i + j] != needle[j]) {
                    matched = false
                    break
                }
            }
            if (matched) return true
        }
        return false
    }
}
