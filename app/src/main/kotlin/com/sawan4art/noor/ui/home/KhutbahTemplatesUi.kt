package com.sawan4art.noor.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sawan4art.noor.domain.khutbah.KhutbahOutline
import com.sawan4art.noor.domain.khutbah.KhutbahOutlineSection
import com.sawan4art.noor.domain.khutbah.KhutbahTemplate
import com.sawan4art.noor.domain.khutbah.KhutbahTemplates
import com.sawan4art.noor.domain.khutbah.KhutbahTemplatesPack

/**
 * **شاشات نظام قوالب خطبة الجمعة** — أمر المالك 2026-12-26:
 *
 * - **[KhutbahTemplateChooserPanel]** — قائمة كل القوالب عند الإدراج
 *   في شاشة كتابة الخطبة مع معاينةٍ قبل الإدراج (البند ١).
 * - **[KhutbahSimpleTemplatesView]** — «إدارة قوالب المقدمة» و«إدارة
 *   قوالب الخاتمة»: إضافة وتعديل وحذف وإعادة ترتيب وتحديد افتراضي.
 * - **[KhutbahOutlinesView]** — «قوالب الخطبة»: هياكل بعناوينها وليست
 *   نصوص خطب جاهزة، واختيارها يفتح محرر خطبةً جديدًا معبّأً (البند ٢).
 * - **[KhutbahBackupView]** — تصدير واستيراد JSON مع تأكيدٍ قبل
 *   استبدال الموجود (البند ٣).
 *
 * كل شيء **مضمّنٌ في صفحة القسم** — لا نافذة Dialog بعد اليوم (درس
 * الإطار المزاح 2026-12-25: نوافذ Dialog المستقلة تُنسَّق أعرض من
 * الشاشة على جهاز المالك) — وبلا أي إيموجي (أمر المالك 2026-12-25).
 */

/** شارة صغيرة — «افتراضية» وغيرها بلون الثيم الخفيف */
@Composable
private fun KhutbahBadge(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** صف قالب نصي داخل القوائم — اسمٌ ووصفٌ وشارة الافتراضي وأزرار الصف */
@Composable
private fun KhutbahTemplateRow(
    accent: Color,
    template: KhutbahTemplate,
    showDefault: Boolean = true,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (template.isDefault && showDefault) {
                accent.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (template.isDefault && showDefault) {
                    Spacer(Modifier.width(8.dp))
                    KhutbahBadge("افتراضية", accent)
                }
            }
            if (template.description.isNotBlank()) {
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = template.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetChip("تعديل", filled = false, accent = accent, modifier = Modifier.weight(1f), onClick = onEdit)
                SheetChip("حذف", filled = false, accent = accent, modifier = Modifier.weight(1f), onClick = onDelete)
            }
        }
    }
}

/**
 * **لوحة اختيار قالب عند الإدراج** — البند ١ من أمر المالك: «عند
 * الإدراج في شاشة كتابة الخطبة قائمة بكل القوالب لاختيار أحدها مع
 * معاينة قبل الإدراج» — الافتراضي أولًا، وضغطة «معاينة» تفتح النص
 * كاملًا، وضغطة «إدراج» تُدرج بتنسيق العنوان والفاصل المعتمد.
 */
@Composable
internal fun KhutbahTemplateChooserPanel(
    accent: Color,
    title: String,
    templates: List<KhutbahTemplate>,
    onPick: (KhutbahTemplate) -> Unit,
    onDismiss: () -> Unit,
) {
    var previewId by remember { mutableStateOf<String?>(null) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
                SheetChip("إغلاق", filled = false, accent = accent, onClick = onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            val ordered = KhutbahTemplates.sortedForChooser(templates) { it.isDefault }
            if (ordered.isEmpty()) {
                Text(
                    text = "لا توجد قوالب بعد — أضفها من «إدارة القوالب» في قائمة مركز الخطبة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                for (tpl in ordered) {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = tpl.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (tpl.isDefault) {
                                Spacer(Modifier.width(8.dp))
                                KhutbahBadge("افتراضية", accent)
                            }
                        }
                        if (tpl.description.isNotBlank()) {
                            Text(
                                text = tpl.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        // المعاينة قبل الإدراج — مطويةٌ سطرين ومفتوحةٌ كاملة
                        Text(
                            text = tpl.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (previewId == tpl.id) Int.MAX_VALUE else 2,
                            overflow = if (previewId == tpl.id) TextOverflow.Clip else TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SheetChip(
                                text = if (previewId == tpl.id) "طي المعاينة" else "معاينة",
                                filled = false,
                                accent = accent,
                                modifier = Modifier.weight(1f),
                                onClick = { previewId = if (previewId == tpl.id) null else tpl.id },
                            )
                            SheetChip(
                                text = "إدراج",
                                filled = true,
                                accent = accent,
                                modifier = Modifier.weight(1f),
                                onClick = { onPick(tpl) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * **محرر قالب نصي مضمّن** — إضافةٌ أو تعديلٌ: الاسم والوصف الاختياري
 * والنص، والحفظ يرفض الاسمَ الفارغَ والنصَّ الفارغ.
 */
@Composable
private fun KhutbahTemplateEditor(
    accent: Color,
    kindLabel: String,
    initial: KhutbahTemplate?,
    onSave: (KhutbahTemplate) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = if (initial == null) "قالب $kindLabel جديد" else "تعديل قالب $kindLabel",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                singleLine = true,
                label = { Text("اسم القالب") },
                placeholder = { Text("مثال: مقدمة الحث على التقوى") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                singleLine = true,
                label = { Text("وصف اختياري") },
                placeholder = { Text("مثال: تصلح لخطبات الأحكام") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it; error = null },
                label = { Text("نص $kindLabel") },
                minLines = 5,
                maxLines = 14,
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetChip(
                    text = "حفظ القالب",
                    filled = true,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (name.isBlank()) {
                            error = "اكتب اسم القالب أولًا"
                        } else if (text.isBlank()) {
                            error = "نص القالب لا يكون فارغًا"
                        } else {
                            onSave(
                                (initial ?: KhutbahTemplate(id = KhutbahTemplates.newId(), name = "", text = ""))
                                    .copy(
                                        name = name.trim(),
                                        text = text.trim(),
                                        description = description.trim(),
                                    ),
                            )
                        }
                    },
                )
                SheetChip("إلغاء", filled = false, accent = accent, modifier = Modifier.weight(1f), onClick = onCancel)
            }
        }
    }
}

/**
 * **إدارة قوالب المقدمة / قوالب الخاتمة** — البند ١ من أمر المالك:
 * كل قالبٍ اسمٌ ونصٌّ ووصفٌ اختياري، مع إضافةٍ وتعديلٍ وحذفٍ وإعادة
 * ترتيبٍ وتحديدٍ لقالبٍ افتراضي — كلٌّ ذلك مضمّنٌ بلا نوافذ.
 */
@Composable
internal fun KhutbahSimpleTemplatesView(
    accent: Color,
    kindLabel: String,
    hint: String,
    templates: List<KhutbahTemplate>,
    onSaveList: (List<KhutbahTemplate>) -> Unit,
) {
    // التحرير: صفرٌ يعني القائمة، وأكبرَ منه فهي إضافةٌ أو تعديلٌ بالرقم
    var editingIndex by remember { mutableIntStateOf(-1) }
    var editingTemplate by remember { mutableStateOf<KhutbahTemplate?>(null) }
    var deletePending by remember { mutableStateOf<Int?>(null) }

    Column {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        when {
            // ===== محرر الإضافة/التعديل =====
            editingIndex >= 0 -> {
                KhutbahTemplateEditor(
                    accent = accent,
                    kindLabel = kindLabel,
                    initial = editingTemplate,
                    onSave = { saved ->
                        val list = templates.toMutableList()
                        if (editingTemplate == null) list.add(saved) else list[editingIndex] = saved
                        // أول قالبٍ في قائمةٍ كانت فارغةً يصير افتراضيًا
                        val normalized = KhutbahTemplates.withSingleDefault(
                            list,
                            { it.isDefault },
                            { t, d -> t.copy(isDefault = d) },
                        )
                        onSaveList(normalized)
                        editingIndex = -1
                        editingTemplate = null
                    },
                    onCancel = { editingIndex = -1; editingTemplate = null },
                )
            }

            // ===== القائمة =====
            else -> {
                if (deletePending != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                text = "حذف القالب «${templates[deletePending!!].name}»؟ لا يمكن الرجوع بعد الحفظ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SheetChip(
                                    text = "تأكيد الحذف",
                                    filled = true,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val list = templates.toMutableList()
                                        list.removeAt(deletePending!!)
                                        onSaveList(
                                            KhutbahTemplates.withSingleDefault(
                                                list,
                                                { it.isDefault },
                                                { t, d -> t.copy(isDefault = d) },
                                            ),
                                        )
                                        deletePending = null
                                    },
                                )
                                SheetChip(
                                    "إلغاء", filled = false, accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = { deletePending = null },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (templates.isEmpty()) {
                    Text(
                        text = "لا توجد قوالب بعد — أضف أول قالبٍ بالزر أدناه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                templates.forEachIndexed { index, template ->
                    KhutbahTemplateRow(
                        accent = accent,
                        template = template,
                        onEdit = { editingIndex = index; editingTemplate = template },
                        onDelete = { deletePending = index },
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SheetChip(
                            "أعلى", filled = false, accent = accent,
                            enabled = index > 0,
                            modifier = Modifier.weight(1f),
                            onClick = { onSaveList(KhutbahTemplates.move(templates, index, -1)) },
                        )
                        SheetChip(
                            "أسفل", filled = false, accent = accent,
                            enabled = index < templates.lastIndex,
                            modifier = Modifier.weight(1f),
                            onClick = { onSaveList(KhutbahTemplates.move(templates, index, 1)) },
                        )
                        SheetChip(
                            "اجعله الافتراضي", filled = false, accent = accent,
                            enabled = !template.isDefault,
                            modifier = Modifier.weight(2f),
                            onClick = {
                                onSaveList(
                                    templates.mapIndexed { i, t -> t.copy(isDefault = i == index) },
                                )
                            },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                SheetChip(
                    text = "إضافة قالب $kindLabel",
                    filled = true,
                    accent = accent,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { editingIndex = templates.size; editingTemplate = null },
                )
            }
        }
    }
}

/** صف هيكل داخل شاشة «قوالب الخطبة» — اسمٌ وعنوانٌ وعدد عناصر الهيكل */
@Composable
private fun KhutbahOutlineRow(
    accent: Color,
    outline: KhutbahOutline,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (outline.isDefault) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = outline.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (outline.isDefault) {
                    Spacer(Modifier.width(8.dp))
                    KhutbahBadge("افتراضي", accent)
                }
            }
            if (outline.title.isNotBlank()) {
                Text(
                    text = "عنوان الخطبة: ${outline.title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (outline.description.isNotBlank()) {
                Text(
                    text = outline.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "هيكل من ${outline.sections.size} عنصر: " +
                    outline.sections.joinToString("، ") { it.heading.trim().ifEmpty { "بلا عنوان" } },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetChip("استخدام", filled = true, accent = accent, modifier = Modifier.weight(1f), onClick = onUse)
                SheetChip("تعديل", filled = false, accent = accent, modifier = Modifier.weight(1f), onClick = onEdit)
                SheetChip("حذف", filled = false, accent = accent, modifier = Modifier.weight(1f), onClick = onDelete)
            }
        }
    }
}

/**
 * **محرر هيكل الخطبة مضمّن** — اسم القالب والوصف الاختياري وعنوان
 * الخطبة وقائمة العناصر (عنوانٌ وملاحظات) بإضافةٍ وحذفٍ وترتيبٍ حرّ.
 */
@Composable
private fun KhutbahOutlineEditor(
    accent: Color,
    initial: KhutbahOutline?,
    onSave: (KhutbahOutline) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var sections by remember {
        mutableStateOf(initial?.sections ?: listOf(KhutbahOutlineSection(heading = "")))
    }
    var error by remember { mutableStateOf<String?>(null) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = if (initial == null) "قالب هيكل جديد" else "تعديل قالب الهيكل",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                singleLine = true,
                label = { Text("اسم القالب") },
                placeholder = { Text("مثال: هيكل خطبة عن الزكاة") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                singleLine = true,
                label = { Text("وصف اختياري") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("عنوان الخطبة") },
                placeholder = { Text("يملأ خانة عنوان الخطبة عند الاستخدام") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "عناصر الهيكل والملاحظات — ليست نصّ خطبةٍ جاهزة، بل ما يفتتح به محرر الخطبة:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            sections.forEachIndexed { index, section ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(8.dp)) {
                        OutlinedTextField(
                            value = section.heading,
                            onValueChange = {
                                sections = sections.toMutableList().apply {
                                    set(index, section.copy(heading = it))
                                }
                                error = null
                            },
                            singleLine = true,
                            label = { Text("عنوان العنصر ${index + 1}") },
                            placeholder = { Text("مثال: المقدمة — آية — حديث — موضوع") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = section.notes,
                            onValueChange = {
                                sections = sections.toMutableList().apply {
                                    set(index, section.copy(notes = it))
                                }
                            },
                            label = { Text("ملاحظات (اختياري)") },
                            minLines = 2,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SheetChip(
                                "أعلى", filled = false, accent = accent,
                                enabled = index > 0,
                                modifier = Modifier.weight(1f),
                                onClick = { sections = KhutbahTemplates.move(sections, index, -1) },
                            )
                            SheetChip(
                                "أسفل", filled = false, accent = accent,
                                enabled = index < sections.lastIndex,
                                modifier = Modifier.weight(1f),
                                onClick = { sections = KhutbahTemplates.move(sections, index, 1) },
                            )
                            SheetChip(
                                "حذف العنصر", filled = false, accent = accent,
                                modifier = Modifier.weight(1f),
                                onClick = { sections = sections.filterIndexed { i, _ -> i != index } },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            SheetChip(
                "إضافة عنصر", filled = false, accent = accent,
                modifier = Modifier.fillMaxWidth(),
                onClick = { sections = sections + KhutbahOutlineSection(heading = "") },
            )
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetChip(
                    text = "حفظ القالب",
                    filled = true,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (name.isBlank()) {
                            error = "اكتب اسم القالب أولًا"
                        } else if (sections.none { it.heading.isNotBlank() || it.notes.isNotBlank() }) {
                            error = "أضف عنصرًا واحدًا على الأقل بعنوانٍ أو ملاحظات"
                        } else {
                            onSave(
                                (initial ?: KhutbahOutline(id = KhutbahTemplates.newId(), name = ""))
                                    .copy(
                                        name = name.trim(),
                                        description = description.trim(),
                                        title = title.trim(),
                                        sections = sections.map { it.copy(heading = it.heading.trim(), notes = it.notes.trim()) },
                                    ),
                            )
                        }
                    },
                )
                SheetChip("إلغاء", filled = false, accent = accent, modifier = Modifier.weight(1f), onClick = onCancel)
            }
        }
    }
}

/**
 * **شاشة «قوالب الخطبة»** — البند ٢ من أمر المالك: هياكلٌ بعناوينها
 * وليست نصوص خطب جاهزة — إضافة وتعديل وحذف وترتيب وتحديد افتراضي،
 * و«استخدام» تفتح محرر خطبةً جديدًا معبّأً بالهيكل (التأكيد قبل
 * استبدال نصٍّ موجودٍ غير فارغ).
 */
@Composable
internal fun KhutbahOutlinesView(
    accent: Color,
    outlines: List<KhutbahOutline>,
    onSaveList: (List<KhutbahOutline>) -> Unit,
    onUse: (KhutbahOutline) -> Unit,
    confirmOutline: KhutbahOutline?,
    onConfirmUse: () -> Unit,
    onCancelUse: () -> Unit,
) {
    var editingIndex by remember { mutableIntStateOf(-1) }
    var editingOutline by remember { mutableStateOf<KhutbahOutline?>(null) }
    var deletePending by remember { mutableStateOf<Int?>(null) }

    Column {
        Text(
            text = "كل قالبٍ هنا هيكلٌ وملاحظات (عنوان الخطبة وعناصرها) وليس نصّ خطبةٍ جاهزة — «استخدام» يفتح محرر خطبةً جديدًا معبّأً بالهيكل فتكتب بقية المحتوى.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        when {
            editingIndex >= 0 -> {
                KhutbahOutlineEditor(
                    accent = accent,
                    initial = editingOutline,
                    onSave = { saved ->
                        val list = outlines.toMutableList()
                        if (editingOutline == null) list.add(saved) else list[editingIndex] = saved
                        onSaveList(
                            KhutbahTemplates.withSingleDefault(
                                list,
                                { it.isDefault },
                                { t, d -> t.copy(isDefault = d) },
                            ),
                        )
                        editingIndex = -1
                        editingOutline = null
                    },
                    onCancel = { editingIndex = -1; editingOutline = null },
                )
            }

            else -> {
                if (confirmOutline != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.10f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                text = "استخدام قالب «${confirmOutline.name}» يفتح محررًا جديدًا معبّأً بالهيكل ويستبدل النص الموجود — متابعة؟",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SheetChip(
                                    "تأكيد الاستخدام", filled = true, accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = onConfirmUse,
                                )
                                SheetChip(
                                    "إلغاء", filled = false, accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = onCancelUse,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (deletePending != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                text = "حذف قالب الهيكل «${outlines[deletePending!!].name}»؟ لا يمكن الرجوع بعد الحفظ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SheetChip(
                                    text = "تأكيد الحذف",
                                    filled = true,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val list = outlines.toMutableList()
                                        list.removeAt(deletePending!!)
                                        onSaveList(
                                            KhutbahTemplates.withSingleDefault(
                                                list,
                                                { it.isDefault },
                                                { t, d -> t.copy(isDefault = d) },
                                            ),
                                        )
                                        deletePending = null
                                    },
                                )
                                SheetChip(
                                    "إلغاء", filled = false, accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = { deletePending = null },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (outlines.isEmpty()) {
                    Text(
                        text = "لا توجد قوالب هياكل بعد — أضف أول قالبٍ بالزر أدناه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                outlines.forEachIndexed { index, outline ->
                    KhutbahOutlineRow(
                        accent = accent,
                        outline = outline,
                        onUse = { onUse(outline) },
                        onEdit = { editingIndex = index; editingOutline = outline },
                        onDelete = { deletePending = index },
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SheetChip(
                            "أعلى", filled = false, accent = accent,
                            enabled = index > 0,
                            modifier = Modifier.weight(1f),
                            onClick = { onSaveList(KhutbahTemplates.move(outlines, index, -1)) },
                        )
                        SheetChip(
                            "أسفل", filled = false, accent = accent,
                            enabled = index < outlines.lastIndex,
                            modifier = Modifier.weight(1f),
                            onClick = { onSaveList(KhutbahTemplates.move(outlines, index, 1)) },
                        )
                        SheetChip(
                            "اجعله الافتراضي", filled = false, accent = accent,
                            enabled = !outline.isDefault,
                            modifier = Modifier.weight(2f),
                            onClick = {
                                onSaveList(
                                    outlines.mapIndexed { i, t -> t.copy(isDefault = i == index) },
                                )
                            },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                SheetChip(
                    text = "إضافة قالب هيكل",
                    filled = true,
                    accent = accent,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { editingIndex = outlines.size; editingOutline = null },
                )
            }
        }
    }
}

/**
 * **شاشة التصدير والاستيراد** — البند ٣ من أمر المالك: «تصدير يحفظ
 * كل القوالب في ملف JSON» و«استيراد يقرأ الملف ويعيد القوالب مع
 * تأكيد قبل استبدال الموجود» — المتحولات (منتقيات الملفات) أعلاها
 * في مركز الخطبة، وهنا الزرّان والتأكيد.
 */
@Composable
internal fun KhutbahBackupView(
    accent: Color,
    intros: List<KhutbahTemplate>,
    conclusions: List<KhutbahTemplate>,
    outlines: List<KhutbahOutline>,
    onExport: () -> Unit,
    onImportPick: () -> Unit,
    pendingImport: KhutbahTemplatesPack?,
    importNotice: String?,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
) {
    Column {
        Text(
            text = "نسخة احتياطية من كل قوالبك (المقدمات والخواتم والهياكل) في ملفٍ واحد، واستعادتها في أي وقت — والاستيراد يستبدل القوالب الحالية كلها بعد تأكيدك.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetChip(
                text = "تصدير القوالب (JSON)",
                filled = true,
                accent = accent,
                modifier = Modifier.weight(1f),
                onClick = onExport,
            )
            SheetChip(
                text = "استيراد ملف",
                filled = false,
                accent = accent,
                modifier = Modifier.weight(1f),
                onClick = onImportPick,
            )
        }
        Text(
            text = "الملف الحالي: ${intros.size} مقدمة، ${conclusions.size} خاتمة، ${outlines.size} هيكل",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        importNotice?.let {
            Spacer(Modifier.height(8.dp))
            Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        pendingImport?.let { pack ->
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.10f),
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text(
                        text = "الملف صالح ويحمل: ${pack.intros.size} مقدمة، ${pack.conclusions.size} خاتمة، " +
                            "${pack.outlines.size} هيكل — الاستيراد يستبدل كل قوالبك الحالية بلا رجوع. متابعة؟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetChip(
                            "تأكيد الاستيراد", filled = true, accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = onConfirmImport,
                        )
                        SheetChip(
                            "إلغاء", filled = false, accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = onCancelImport,
                        )
                    }
                }
            }
        }
    }
}
