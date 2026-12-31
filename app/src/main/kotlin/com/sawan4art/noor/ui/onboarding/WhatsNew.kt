package com.sawan4art.noor.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * ما الجديد — لوحةٌ واحدةٌ تظهر **مع كل تحديثٍ جديد** (v1.96 بلاغ المالك:
 * «شاشه ما الجديد لا تظهر مع كل تحديث») — كان شرطُ العرض يقارن برقمٍ
 * ثابتٍ في هذا الملف يُنسى رفعه مع كل إصدار فلا يظهر الحوار؛ الآن يقارن
 * NoorApp بـBuildConfig.VERSION_CODE الفعلي فيُعرض مع كل نسخةٍ حتماً،
 * وميزاتُ اللوحة تُحدَّث مع كل إصدار.
 *
 * **البند ٣ (توجيه المالك 2026-12-31)**: المحتوى يُحدَّث مع كل بناء —
 * قسمٌ مميّزٌ للأزرار «المميزات الجديدة» بأسلوبٍ بارزٍ يسبق قائمة
 * التحسينات، وقائمة هذه الدفعة تحمل ملخص البنود الستة نفسها.
 * الشاشةُ الترحيبية الكاملة تبقى لأول تثبيتٍ وحده (WelcomeScreen) —
 * وهي أيضاً تضيف صفحةً من هذه القائمة فيتطور محتواها مع الإصدارات.
 */
object WhatsNew {

    /** **المميزات الجديدة** — تُبرَز بأسلوبٍ مميّزٍ أعلى اللوحة */
    val highlights = listOf(
        "تحديث التطبيق من داخله بثلاثة طرق آمنة: تثبيت مباشر بحوار النظام، أو حفظ النسخة في مجلد التنزيلات وفتحها من مدير الملفات حين يرفض الجهاز التثبيت المباشر — مع إشعار وزرّ «فتح مدير الملفات» وبدائل «فتح باستخدام».",
        "الجهاز الذي يفشل معه التثبيت المباشر يُتذكَّر: التحديثات القادمة عليه تذهب مباشرةً لطريق مدير الملفات، وملف النسخة يُحذف تلقائياً بعد اكتمال التثبيت.",
        "شاشة الترحيب أصبحت صفحاتها أوضح تبايناً وأضيفت لها صفحة «جديد هذه النسخة» تتغير مع كل تحديث.",
    )

    /** تحسينات وإصلاحات هذه النسخة — تلي قسم المميزات */
    val items = listOf(
        "شاشة «ما الجديد» لم تعد تلمع لجزء من الثانية عند كل فتح — تظهر مرة واحدة فعلاً عند أول فتحٍ بعد التحديث فقط.",
        "زر «تحديد للجمعة القادمة» في الخطب المحفوظة صار «تحديد» قصيراً، والأزرار الثلاثة (تعديل/تحديد/حذف) متساوية العرض والارتفاع والحشو بلا تكسّر نصٍّ مهما كبر خط النظام.",
        "أيقونة الشمس (مزلاج المظهر) تختفي تماماً من محرر خطبة الجمعة في كل مسارات الدخول.",
        "إصلاح نقل أزرار المحرر بالسحب بين الصفّين: الزر المنقول يحتفظ بهويّته فلا زرَّ مكرراً ولا زرَّ مفقوداً، والترتيب والتوزيع يُحفظان تلقائياً.",
        "حفظ نسخة التحديث في التنزيلات على أندرويد ١٠+ عبر MediaStore بلا أي إذنِ تخزين، وبإذنٍ مؤقتٍ على الأجهزة الأقدم (٧-٩ فقط).",
    )
}

/** لوحة «ما الجديد» — حجبٌ صلبٌ تحت اللوحة وزرُ تخطٍ واضحٌ بجانب «تم» */
@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    val scheme = MaterialTheme.colorScheme
    // v1.96 — بلاغ المالك: «خلفيتها شفافه فبتشوش على رؤيه النص المعروض
    // فيها» — حجبٌ معتمٌ كاملٌ تحت اللوحة وسطحُها صلبٌ بلا أي شفافية،
    // والضغطةُ خارجها تُغلقها كما زر الرجوع والأزرار
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surface.copy(alpha = 1f),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* داخل اللوحة لا تُغلق */ },
                ),
        ) {
            Column(Modifier.padding(22.dp)) {
                Text(
                    text = "ما الجديد في نور المسلم",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "الإصدار " +
                        com.sawan4art.noor.util.Hijri.arabicDigits(
                            com.sawan4art.noor.BuildConfig.VERSION_NAME,
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    // **البند ٣ — قسم «مميزات جديدة» المُبرَز** — بطاقةٌ
                    // مصبوغةٌ بلون الثيم ونجمةٌ بارزةٌ لكل سطر
                    Text(
                        text = "مميزات جديدة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                    )
                    Spacer(Modifier.height(6.dp))
                    WhatsNew.highlights.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(scheme.primary.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            // علامة المميز الجديد — مربعٌ سائلٌ بلون الثيم
                            // (بلا أي رمزٍ نصيٍّ التزاماً بقاعدة الإزالة)
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(scheme.primary),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "تحسينات وإصلاحات",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.secondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    WhatsNew.items.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(vertical = 7.dp),
                        ) {
                            // نقطة سائلة بلغة التطبيق
                            Box(
                                Modifier
                                    .padding(top = 6.dp)
                                    .size(9.dp)
                                    .background(scheme.primary, CircleShape),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurface,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // v1.96 — بلاغ المالك: «عايز يكون فيها زر تخطي واضح» —
                // تخطي بإطارٍ بارزٍ بجانب تم، وكلاهما يُغلق ويسجّل النسخة
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.5.dp,
                            scheme.outline.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "تخطي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                        )
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.primaryContainer,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "تم",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}
