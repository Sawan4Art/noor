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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * ما الجديد — لوحةٌ واحدةٌ تظهر **مع كل تحديثٍ جديد** (v1.96 بلاغ المالك:
 * «شاشه ما الجديد لا تظهر مع كل تحديث») — كان شرطُ العرض يقارن برقمٍ
 * ثابتٍ في هذا الملف يُنسى رفعه مع كل إصدار فلا يظهر الحوار؛ الآن يقارن
 * NoorApp بـBuildConfig.VERSION_CODE الفعلي فيُعرض مع كل نسخةٍ حتماً،
 * وميزاتُ اللوحة تُحدَّث مع كل إصدار. الشاشةُ الترحيبية الكاملة تبقى
 * لأول تثبيتٍ وحده (WelcomeScreen).
 */
object WhatsNew {

    /** ميزات النسخة الحالية — ما يظهر بعد التحديث لا غير */
    val items = listOf(
        "توحيد تنزيل تلاوات جميع القراء من EveryAyah بمسار واحد واضح بدل تعدد مصادر الصوت.",
        "تحسين الاتصال بمصدر التلاوات وإرسال ترويسات الصوت المناسبة لتقليل رفض طلبات التنزيل.",
        "إتاحة التنزيل عبر مدير تنزيلات أندرويد كمسار نقل بديل عند تعذّر الاتصال المباشر.",
        "فحص الملف بعد التنزيل للتأكد أنه MP3 صالح قبل حفظه ضمن الأصوات المحمّلة.",
        "تصحيح مجلد الحصري المجود إلى تسجيل EveryAyah بجودة 128 كيلوبت/ثانية.",
        "استمرار استخدام الملفات المحمّلة محلياً للتشغيل دون إنترنت، مع إعادة محاولة الآيات التي لم يكتمل تنزيلها.",
        "عرض هذه المميزات الخاصة بالإصدار الحالي مرة واحدة فقط بعد أول فتح للتطبيق عقب التحديث.",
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
