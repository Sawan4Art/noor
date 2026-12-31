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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
                // vc50145 البند ٨: عنوان القالب كاملاً بلا Ellipsis —
                // يلتفّ إلى الأسطر التي يحتاجها فلا يُقصّ الاسم أبداً
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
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
                            // vc50145 البند ٨: اسم القالب كاملاً بلا Ellipsis
                            Text(
                                text = tpl.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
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
                    // صفّ الأزرار الموحّد — vc50145 البند ٨: أعلى وأسفل
                    // بأيقونتين لا تنكسران، و«افتراضي» بنصٍّ قصيرٍ سطرٍ
                    // واحدٍ، والثلاثة بعرضٍ وارتفاعٍ وحشوٍ وحجم خطٍّ واحد
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SheetChipIcon(
                            icon = Icons.Filled.KeyboardArrowUp,
                            contentDescription = "أعلى",
                            filled = false,
                            accent = accent,
                            enabled = index > 0,
                            modifier = Modifier.weight(1f),
                            chipHeight = 34.dp,
                            onClick = { onSaveList(KhutbahTemplates.move(templates, index, -1)) },
                        )
                        SheetChipIcon(
                            icon = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "أسفل",
                            filled = false,
                            accent = accent,
                            enabled = index < templates.lastIndex,
                            modifier = Modifier.weight(1f),
                            chipHeight = 34.dp,
                            onClick = { onSaveList(KhutbahTemplates.move(templates, index, 1)) },
                        )
                        SheetChip(
                            text = "افتراضي",
                            filled = false,
                            accent = accent,
                            enabled = !template.isDefault,
                            modifier = Modifier.weight(2f),
                            singleLine = true,
                            chipHeight = 34.dp,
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
    onExport: () -> Unit,
    onImportPick: () -> Unit,
    pendingImport: KhutbahTemplatesPack?,
    importNotice: String?,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
) {
    Column {
        Text(
            text = "نسخة احتياطية من قوالب المقدمة والخاتمة في ملفٍ واحد، واستعادتها في أي وقت — والاستيراد يستبدل القوالب الحالية بعد تأكيدك.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        // vc50145 البند ٨: زرّا التصدير والاستيراد مكدّسان بكامل العرض
        // بارتفاعٍ موحّدٍ وسطرٍ واحدٍ — فلا كسرَ نصٍّ ولا تفاوتَ في الحجم
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SheetChip(
                text = "تصدير القوالب (JSON)",
                filled = true,
                accent = accent,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                chipHeight = 38.dp,
                onClick = onExport,
            )
            SheetChip(
                text = "استيراد ملف",
                filled = false,
                accent = accent,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                chipHeight = 38.dp,
                onClick = onImportPick,
            )
        }
        Text(
            text = "الملف الحالي: ${intros.size} مقدمة، ${conclusions.size} خاتمة",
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
                        text = "الملف صالح ويحمل: ${pack.intros.size} مقدمة، ${pack.conclusions.size} خاتمة — الاستيراد يستبدل قوالبك الحالية بلا رجوع. متابعة؟",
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
