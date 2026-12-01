package com.sawan4art.noor.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * ما الجديد — v1.93 (بلاغ المالك: «اذا اضفنا ميزه جديده تعرض فقط
 * الميزه الجديده عند التحديث مره واحده فقط») — لوحةٌ واحدةٌ تظهر
 * بعد التحديث مرةً واحدةً بميزات النسخة الجديدة فقط، والشاشةُ
 * الترحيبية الكاملة تبقى لأول تثبيتٍ وحده (WelcomeScreen).
 */
object WhatsNew {

    /** نسخة الحوار الحالية — تُرفع مع كل إصدارٍ فيه ميزاتٌ تُرى */
    const val VERSION_CODE = 50093

    /** ميزات النسخة الحالية — ما يظهر للمالك بعد التحديث لا غير */
    val items = listOf(
        "الأصوات الأربعة (الدوسري والقاطمي والطبلاوي والبنا) تُنزَّل بطريق مدير النظام نفسه الذي تعمل به التحديثات على شبكتك",
        "السنن الرواتب: منبثق صغير يولد من بطاقة الصلاة نفسها — بالمؤكدة فقط",
        "وقت بطاقات المواقيت في سطرٍ واحدٍ منسق لا ينكسر",
        "التقويم الهجري والميلادي بأيام الأعياد والعطل الرسمية من أيقونتي التاريخ",
        "الإيقاف المؤقت للتذكير بالنبي ﷺ بتحديد صباحاً ومساءً",
        "التنبيه قبل أو بعد الأذان رجع إلى قسم عام",
        "أزرار الرجوع ترجع للصفحة التي قبلها مباشرة",
        "إصلاح جلتش تبديل الساعة/الدقيقة وترتيب كلمة دقيقة",
        "الهيدر بلا ظلٍّ ولا حواف واسم الموقع في المنتصف دائماً",
    )
}

/** لوحة «ما الجديد» — تُغلق بضغطة تم أو بالخارج أو بزر الرجوع */
@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surface,
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .padding(8.dp),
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
                text = "الإصدار " + com.sawan4art.noor.util.Hijri.arabicDigits("1.93"),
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
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(18.dp),
                color = scheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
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
