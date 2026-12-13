package com.sawan4art.noor.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sawan4art.noor.data.TvDisplayPrefs
import com.sawan4art.noor.data.TvDisplayStore
import com.sawan4art.noor.data.mushaf.MushafDb
import com.sawan4art.noor.domain.mushaf.MushafSearch
import com.sawan4art.noor.domain.mushaf.MushafSurahs
import com.sawan4art.noor.ui.mushaf.TvBroadcastScreen
import com.sawan4art.noor.ui.mushaf.TvAyah
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * **v2.1.5 — قسم «عرض التلفاز» الجديد في الإعدادات** (بلاغ المالك:
 * «Create a new TV Display Settings Section … Use DataStore to save
 * all these preferences») — فيه:
 *
 * 1. **محدد الثيم**: خمس دوائر بألوان الثيمات الخمسة نفسها، الضغطة
 *    تحفظ الاختيار في DataStore فوراً فتُطبقه الشاشة عند إطلاقها.
 * 2. **النص المخصص**: خانة كتابةٍ اسم المستخدم أو الشركة، تحفظ في
 *    DataStore بأثرٍ مؤجلٍ نصف ثانيةٍ بعد آخر كتابة.
 * 3. **مفاتيح الشريط الثلاثة**: إظهار العد التنازلي، إظهار مواقيت
 *    الصلاة، إظهار النص المخصص — كلٌّ مستقلٌّ بذاته.
 * 4. **زرّ الفتح الكبير**: يطلق شاشة التلفاز بالثيم والنص والمفاتيح
 *    المحفوظة، وتعرض آيةَ الكرسي كافتتاحيةٍ سينمائية.
 *
 * الشاشة نفسها تقرأ هذه القيم عند كل إطلاقٍ فتطبقها حرفياً.
 */
@Composable
fun TvDisplaySection() {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val prefs by TvDisplayStore.prefs(context).collectAsState(initial = TvDisplayPrefs())
    var showTv by remember { mutableStateOf(false) }
    // النص المخصص محلياً ثم حفظٌ مؤجلٌ عند سكون الكتابة
    var customText by remember(prefs.customText) { mutableStateOf(prefs.customText) }
    LaunchedEffect(customText) {
        if (customText != prefs.customText) {
            delay(500)
            TvDisplayStore.saveCustomText(context, customText)
        }
    }
    // ألوان الثيمات الخمسة للدوائر — مطابقة شاشة التلفاز نفسها
    val themeColors = listOf(
        0xFF41175C to 0xFF16091F,
        0xFF2E1B0C to 0xFF100803,
        0xFF0C4A32 to 0xFF03150E,
        0xFF0B1B3A to 0xFF050B1C,
        0xFFF7F8FA to 0xFFE2E6EC,
    )
    val themeAccents = listOf(
        0xFFC4A6F4, 0xFFD9A441, 0xFF7BE8B0, 0xFF9AE6F4, 0xFF5B6472,
    )
    val themeNames = listOf(
        "سينمائي بنفسجي", "محراب ملكي", "زمردي فاخر", "زجاجي شفاف", "مينمال نظيف",
    )

    Column {
        SettingLabel("عرض التلفاز")
        Text(
            text = "شاشة عرض الآيات بأسلوب قنوات القرآن التلفزيونية — " +
                "أفقيةٌ كاملةُ الشاشة، بتتبعٍ كلمةً كلمةً، وخمسة ثيماتٍ فاخرة، " +
                "وشريطٍ سفليٍّ للعدّاد والمواقيت ونصك المخصص.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp),
        )

        // ===== ١) محدد الثيم — خمس دوائر =====
        Text(
            text = "الثيم النشط",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 4.dp),
        ) {
            themeColors.forEachIndexed { i, (top, bottom) ->
                val selected = i == prefs.themeIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(Color(top), Color(bottom))))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) {
                                    Color(themeAccents[i])
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                },
                                shape = CircleShape,
                            )
                            .clickable {
                                scope.launch { TvDisplayStore.saveTheme(context, i) }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(themeAccents[i])),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = themeNames[i],
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ===== ٢) النص المخصص =====
        Text(
            text = "النص المخصص للشريط (اسمك أو اسم الشركة)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = customText,
            onValueChange = { customText = it.take(120) },
            placeholder = { Text("مثال: دار النور للنشر") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )

        Spacer(Modifier.height(10.dp))

        // ===== ٣) مفاتيح الشريط الثلاثة =====
        TvTickerSwitch(
            title = "إظهار العد التنازلي",
            subtitle = "العدّاد الثابت للصلاة القادمة أقصى يمين الشريط",
            checked = prefs.showCountdown,
            onChange = { scope.launch { TvDisplayStore.saveCountdownVisible(context, it) } },
        )
        TvTickerSwitch(
            title = "إظهار مواقيت الصلاة",
            subtitle = "مواقيت اليوم تمرّ في قسم التمرير",
            checked = prefs.showPrayerTimes,
            onChange = { scope.launch { TvDisplayStore.savePrayerTimesVisible(context, it) } },
        )
        TvTickerSwitch(
            title = "إظهار النص المخصص",
            subtitle = "نصك يُلحق بتمرير الشريط أو يظهر وحده",
            checked = prefs.showCustomText,
            onChange = { scope.launch { TvDisplayStore.saveCustomVisible(context, it) } },
        )

        Spacer(Modifier.height(12.dp))

        // ===== ٤) زرّ الفتح الكبير =====
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary,
            onClick = { showTv = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "فتح عرض التلفاز ▶",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            )
        }
    }

    // ===== شاشة التلفاز — تفتح بآية الكرسي كافتتاحية =====
    if (showTv) {
        val ayah by produceState<TvAyah?>(null) {
            val text = MushafDb.ayahText(context, 2, 255)
            if (text != null) {
                value = TvAyah(
                    2, 255, MushafSurahs.name(2),
                    MushafSearch.displayAyah(text),
                )
            }
        }
        Dialog(
            onDismissRequest = { showTv = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
                TvBroadcastScreen(
                    initialAyah = ayah,
                    hasRealPlayer = false,
                    onClose = { showTv = false },
                )
            }
        }
    }
}

/** صفّ مفتاحٍ واحدٍ للشريط — عنوانٌ ووصفٌ ومفتاحٌ مستقلٌّ */
@Composable
private fun TvTickerSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}
