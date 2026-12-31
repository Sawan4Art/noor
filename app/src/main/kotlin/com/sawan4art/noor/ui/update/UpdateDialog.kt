package com.sawan4art.noor.ui.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sawan4art.noor.data.update.ChangelogFormatter
import com.sawan4art.noor.data.update.DownloadState
import com.sawan4art.noor.data.update.UpdateUiState
import com.sawan4art.noor.ui.icons.NoorIcons

/**
 * حوار التحديث — ملخص «ما الجديد» وزر «تحديث الآن».
 *
 * **alpha48**: عودة التنزيل من داخل التطبيق بلا متصفح (توجيه المالك:
 * «التحديث بقا يفتح المتصفح انا مش عايز كده») — الزر ينزّل النسخة
 * بمدير تنزيل النظام بشريط تقدم حي ثم يفتح مثبّت أندرويد مباشرة،
 * وتحت الزر سطر تطمينٍ هادئ لمن يواجه رسالة فحص جوجل عند أول تثبيت.
 *
 * يظهر تلقائياً مع كل نسخة جديدة مرة واحدة، والاستبعاد «لاحقاً» يبقى
 * حتى تصدر بعدها نسخة.
 */
@Composable
fun UpdateDialog(
    state: UpdateUiState,
    download: DownloadState,
    onDismiss: (versionName: String) -> Unit,
    onUpdate: (apkUrl: String) -> Unit,
    onRetry: () -> Unit,
    /** البند ٦ — فتح مدير الملفات على النسخة المعلّقة */
    onOpenManualInstall: () -> Unit = {},
    /** البند ٦ — طلب إذن الكتابة على الأجهزة ٧-٩ */
    onGrantWritePermission: () -> Unit = {},
) {
    val info = when (state) {
        is UpdateUiState.Available -> state.info
        is UpdateUiState.Failed -> state.info
        else -> null
    } ?: return

    androidx.compose.ui.window.Dialog(onDismissRequest = { onDismiss(info.versionName) }) {
        val context = androidx.compose.ui.platform.LocalContext.current
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(22.dp)) {
                // الترويسة: أيقونة + العنوان + رقم النسخة
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = NoorIcons.Update,
                            contentDescription = "تحديث",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "تحديث جديد متاح",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "النسخة ${info.versionName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }

                Spacer(Modifier.padding(top = 14.dp))
                Text(
                    text = "ما الجديد",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.padding(top = 6.dp))

                // ملخص ما الجديد — قابل للتمرير داخل الحوار إن طال
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    val lines = ChangelogFormatter.bodyToLines(info.body)
                    if (lines.isEmpty()) {
                        Text(
                            text = "إصلاحات وتحسينات عامة",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        lines.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.padding(top = 8.dp))
                Text(
                    text = "الحجم: ${info.sizeText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.padding(top = 16.dp))
                when (state) {
                    is UpdateUiState.Available -> {
                        when (download) {
                            is DownloadState.Running -> {
                                // شريط التقدم الحي أثناء تنزيل النسخة من داخل التطبيق
                                LinearProgressIndicator(
                                    progress = { download.percent / 100f },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.padding(top = 8.dp))
                                Text(
                                    text = "جارٍ تنزيل التحديث… ${download.percent}٪",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            is DownloadState.Done -> {
                                PrimaryButton(
                                    text = "فتح مثبِّت التحديث",
                                    onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://sawan4art.github.io/noor/"),
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                onUpdate(info.apkUrl)
            },
                                )
                                Spacer(Modifier.padding(top = 8.dp))
                                Text(
                                    text = "تم التنزيل — اضغط لتفتح مثبِّت أندرويد",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            is DownloadState.Failed -> {
                                Text(
                                    text = download.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(Modifier.padding(top = 10.dp))
                                PrimaryButton(
                                    text = "إعادة المحاولة",
                                    onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://sawan4art.github.io/noor/"),
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                onUpdate(info.apkUrl)
            },
                                )
                            }
                            is DownloadState.NeedsPermission -> {
                                Text(
                                    text = "سمح بنور من «التثبيت من مصادر غير معروفة» " +
                                        "ثم اضغط تحديث تاني — خطوة مرة واحدة بس",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(Modifier.padding(top = 10.dp))
                                PrimaryButton(
                                    text = "فتح صفحة التحميل",
                                    onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://sawan4art.github.io/noor/"),
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                onUpdate(info.apkUrl)
            },
                                )
                            }
                            // **v2.4.0 — حالات جلسة التثبيت** (حزمة
                            // التثبيت): جارٍ التثبيت/فشلٌ برسالة عربية/
                            // نجاح — كل STATUS_* له ظهورٌ واضح
                            is DownloadState.Installing -> {
                                Text(
                                    text = "جارٍ تثبيت النسخة… لو ظهرت نافذة النظام اضغط «تثبيت» بيده",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            is DownloadState.InstallFailed -> {
                                Text(
                                    text = download.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(Modifier.padding(top = 10.dp))
                                PrimaryButton(
                                    text = "إعادة المحاولة",
                                    onClick = { onUpdate(info.apkUrl) },
                                )
                            }
                            is DownloadState.Installed -> {
                                Text(
                                    text = "تم تثبيت النسخة الجديدة بنجاح",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            // **البند ٦ — التثبيت اليدوي**: النسخة في التنزيلات
                            // أو داخلياً — رسالة واضحة وزر مدير الملفات أو
                            // منح صلاحية التخزين وعرض اسم الملف ومساره
                            is DownloadState.ManualInstall -> {
                                Text(
                                    text = if (download.needsWritePermission) {
                                        "التثبيت التلقائي غير متاح على هذا الجهاز — " +
                                            "امنح نور صلاحية التخزين لحفظ النسخة في التنزيلات "
                                    } else if (download.inPublicDownloads) {
                                        "التثبيت التلقائي غير متاح على هذا الجهاز، فحُفظت " +
                                            "النسخة في مجلد التنزيلات باسم «${download.fileName}» — " +
                                            "افتح مدير الملفات واضغط على الملف لتثبيته "
                                    } else {
                                        "التثبيت التلقائي غير متاح على هذا الجهاز والنسخة " +
                                            "باقية داخل ملفات التطبيق باسم «${download.fileName}» "
                                    } +
                                        (download.pathLabel?.let { "(المسار: $it) " } ?: "") +
                                        "— ويُحذف الملف تلقائياً فور اكتمال التثبيت",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(Modifier.padding(top = 10.dp))
                                when {
                                    download.needsWritePermission ->
                                        PrimaryButton(
                                            text = "منح صلاحية التخزين ومتابعة",
                                            onClick = onGrantWritePermission,
                                        )
                                    else ->
                                        PrimaryButton(
                                            text = "فتح مدير الملفات",
                                            onClick = onOpenManualInstall,
                                        )
                                }
                            }
                            DownloadState.Idle -> {
                                PrimaryButton(
                                    text = "فتح صفحة التحميل",
                                    onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://sawan4art.github.io/noor/"),
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                onUpdate(info.apkUrl)
            },
                                )
                            }
                        }
                        Spacer(Modifier.padding(top = 8.dp))
                        // تطمين فحص جوجل (alpha61 — بلاغ المالك: «عالج
                        // اساس مشكله فحص جوجل لان المستخدم يخاف من
                        // التطبيق»): خطواتٌ واضحة بدل خوفٍ غامض —
                        // التنزيل من داخل التطبيق في ملفٍّ خاص لا يمسّه
                        // الفاحص، وعند التثبيت رسالةُ الفاحص معروفة
                        // الوجهة وخطوة تجاوزها واحدة.
                        Text(
                            text = "التنزيل جوّه التطبيق نفسه (من غير متصفح) " +
                                "ويفتح مثبِّت الهاتف على طول. ولو ظهرت رسالة " +
                                "فحص جوجل عند التثبيت: اضغط «التفاصيل» أو " +
                                "السهم ثم اختر «التثبيت على أي حال» — ده " +
                                "الشكل الطبيعي لأي تحديث من خارج متجر جوجل " +
                                "والتطبيق موقّع بنفس المفتاح من أول يوم.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is UpdateUiState.Failed -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.padding(top = 10.dp))
                        PrimaryButton(text = "إعادة المحاولة", onClick = onRetry)
                    }
                    else -> Unit
                }

                TextButton(
                    onClick = { onDismiss(info.versionName) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "لاحقاً",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(text)
    }
}
