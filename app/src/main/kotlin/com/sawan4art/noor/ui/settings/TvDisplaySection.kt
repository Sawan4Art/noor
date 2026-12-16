package com.sawan4art.noor.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.sawan4art.noor.domain.mushaf.MushafSurahs
import com.sawan4art.noor.ui.mushaf.TvAyah
import com.sawan4art.noor.ui.mushaf.TvBroadcastScreen
import com.sawan4art.noor.ui.theme.CairoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * **v2.1.6 — قسم «عرض التلفاز» بنظام التصميمات الستة المرسومة**
 * (بلاغ المالك: ٦ تصميماتٍ قرآنيةٍ متحركةٍ بالكود) — فيه:
 *
 * 1. **محدد التصميم**: ست بطاقاتٍ مصغرةٍ بألوان كل تصميمٍ واسمه،
 *    الضغطة تحفظ الاختيار في DataStore فوراً.
 * 2. **هوية القناة**: خانة اسم القناة وزرّ اختيار صورة الشعار من
 *    الهاتف — يظهران معاً صغيرين أعلى يمين الشاشة كأي قناةٍ تلفزيونية
 *    (بدل خانة النص المخصص المنسوخة من الشريط بأمر المالك).
 * 3. **مفاتيح الشريط**: «إظهار العد التنازلي» و«إظهار مواقيت الصلاة»
 *    — كلٌّ مستقلٌّ ويُحفظ في DataStore.
 * 4. **زرّ الفتح الكبير**: يطلق شاشة التلفاز بالتصميم المحفوظ وآية
 *    الكرسي كافتتاحية.
 */
@Composable
fun TvDisplaySection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by TvDisplayStore.prefs(context).collectAsState(initial = TvDisplayPrefs())
    var showTv by remember { mutableStateOf(false) }
    // **v2.1.8 — مفتاح بث العرض على الشاشة الخارجية**
    var castOn by remember { mutableStateOf(false) }
    // **v2.4.0 — فحص خدمات جوجل مرةً عند فتح القسم** (حزمة البث)
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.sawan4art.noor.cast.NoorCast.init(context)
    }
    // اسم القناة محلياً ثم حفظٌ مؤجلٌ عند سكون الكتابة
    var channelName by remember(prefs.channelName) { mutableStateOf(prefs.channelName) }
    LaunchedEffect(channelName) {
        if (channelName != prefs.channelName) {
            delay(500)
            TvDisplayStore.saveChannel(context, channelName, prefs.channelLogoUri)
        }
    }
    // مختار الشعار — صورةٌ من الهاتف تُحفظ بصيغةٍ نصيةٍ في DataStore
    val logoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let { scope.launch { TvDisplayStore.saveChannel(context, channelName, it.toString()) } }
    }

    Column {
        SettingLabel("عرض التلفاز")
        Text(
            text = "ستة تصميماتٍ قرآنيةٍ متحركةٍ مرسومةٍ بالكود بالكامل — " +
                "خلفياتٌ وزخارفٌ وفوانيسٌ ونجومٌ ومياهٌ تتحرك بهدوءٍ دون تقطيع، " +
                "ومساحةُ الآيات محكومةٌ هندسياً تعرض الآية الحالية فقط بلونٍ واحدٍ " +
                "بلا تمييزٍ ولا تلوين، وشريطٌ سفليٌّ بعدّاد الصلاة القادمة ومواقيت اليوم.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp),
        )

        // ===== ١) محدد التصميم — ست بطاقات =====
        Text(
            text = "التصميم النشط",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TvDesignsList.chunked(3).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { (index, name, colors) ->
                        val top = colors[0]
                        val bottom = colors[1]
                        val gold = colors[2]
                        val selected = index == prefs.designIndex
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.verticalGradient(listOf(Color(top), Color(bottom))))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color(gold) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable { scope.launch { TvDisplayStore.saveDesign(context, index) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = (index + 1).toString(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(gold),
                                    fontFamily = CairoFontFamily,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = name,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    // تعبئة الصف الناقص
                    repeat(3 - rowItems.count()) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ===== ٢) هوية القناة — الاسم والشعار =====
        Text(
            text = "هوية القناة (تظهر أعلى يمين الشاشة)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = channelName,
            onValueChange = { channelName = it.take(48) },
            placeholder = { Text("الافتراضي: يوسف صوان — اكتب اسم قناتك") },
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
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            onClick = { logoPicker.launch("image/*") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = if (prefs.channelLogoUri.isBlank()) "🖼 اختر صورة الشعار من الهاتف"
                    else "🖼 تم اختيار الشعار — اضغط للتغيير",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                if (prefs.channelLogoUri.isNotBlank()) {
                    TvLogoThumb(prefs.channelLogoUri)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ===== ٣) مفاتيح الشريط =====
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

        Spacer(Modifier.height(12.dp))

        // ===== **v2.4.0 — البث الحقيقي بالكرومكاست** (حزمة البث):
        // توضيح المسار الأساسي مع فحص خدمات جوجل بلا أي انهيار على
        // الأجهزة البلا Play Services (هواوي وغيرها)
        val castAvailable = com.sawan4art.noor.cast.NoorCast.serviceAvailable
            .collectAsState(initial = null).value
        Text(
            text = if (castAvailable == false)
                "هذا الجهاز بلا خدمات جوجل (Play Services) فلا يعمل البث إلى كرومكاست — استخدم الخيار السلكي بالأسفل"
            else
                "البث إلى Chromecast / Android TV: افتح المصحف ← ضغطة مطوّلة على الآية ← «تلاوة» ← «بث إلى شاشة كرومكاست» — الصوت يبث من هاتفك نفسه عبر شبكة البيت (التلفزيون لا يحتاج إنترنت) وهاتفك يبقى حرًّا للاستخدام العادي",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (castAvailable == false) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
        )

        // ===== الخيار السلكي الثانوي (v2.1.8 ثم v2.4.0 بإعادة تسمية
        // وتحذير صريح — حزمة البث: «ليكن خيارًا منفصلًا ثانويًا مع
        // تحذير واضح أنه يبث كامل شاشة الهاتف»): شاشة موصولة بالهاتف
        // (HDMI/محوّل) تعرض نافذة التلفاز وتشبه المرآة لا الكرومكاست
        TvTickerSwitch(
            title = "عرض على شاشة خارجية (HDMI/الشاشة الثانية)",
            subtitle = "خيار سلكي يشبه مرآة الشاشة — لشاشةٍ موصولةٍ بالهاتف فقط، وللبث الحقيقي استخدم كرومكاست من المصحف",
            checked = castOn,
            onChange = { on ->
                castOn = on
                if (on) {
                    com.sawan4art.noor.ui.mushaf.TvCastService.start(context)
                } else {
                    com.sawan4art.noor.ui.mushaf.TvCastService.stop(context)
                }
            },
        )

        // ===== ٤) زرّ الفتح الكبير =====
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary,
            onClick = { showTv = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "فتح عرض التلفاز",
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


    // ===== فتح نشاط العرض الأفقي الإجباري — بآية الكرسي كافتتاحية =====
    LaunchedEffect(showTv) {
        if (!showTv) return@LaunchedEffect
        showTv = false
        val text = withContext(Dispatchers.IO) { MushafDb.ayahText(context, 2, 255) }
        if (text != null) {
            // v2.3.0 — النص العثماني الخام: مسرح التلفاز يعرضه بخط
            // kfgqpc_hafs_uthmanic_script بخصائص OpenType فالتشكيل
            // في مكانه والحروف متصلة بلا أي تحويل
            com.sawan4art.noor.ui.mushaf.TvLiveAyah.stagedAyah = com.sawan4art.noor.ui.mushaf.TvAyah(
                2, 255, MushafSurahs.name(2),
                text,
            )
        }
        com.sawan4art.noor.ui.mushaf.TvLiveAyah.hasRealPlayer = false
        context.startActivity(
            android.content.Intent(context, com.sawan4art.noor.ui.mushaf.TvDisplayActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}


/** البطاقات الست الملخّصة لمواصفات التصميمات (ألوان واسم وذهبي) */
private val TvDesignsList: List<Triple<Int, String, List<Long>>>
    get() = listOf(
        Triple(0, "مخطوط الرقّ", listOf(0xFF3B2314, 0xFF1D1008, 0xFFD9A85C)),
        Triple(1, "ليلة الفانوس", listOf(0xFF0E1E45, 0xFF060B20, 0xFFF0C36A)),
        Triple(2, "المخمل الملكي", listOf(0xFF7A1220, 0xFF3A0710, 0xFFEDCB6E)),
        Triple(3, "المحراب الزمردي", listOf(0xFF0A2E1F, 0xFF04150D, 0xFFE6C46A)),
        Triple(4, "المدّ النيلي", listOf(0xFF16294B, 0xFF0A1226, 0xFFE3B563)),
        Triple(5, "سِدرَة الفجر", listOf(0xFF35284A, 0xFFC98A5E, 0xFFE0A56C)),
    )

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

/** مصغّرة الشعار المختار — صورةٌ دائريةٌ صغيرةٌ بجانب الزرّ */
@Composable
private fun TvLogoThumb(uri: String) {
    val context = LocalContext.current
    val bmp by produceState<android.graphics.Bitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use {
                    android.graphics.BitmapFactory.decodeStream(it)
                }
            } catch (e: Exception) {
                // v2.4.0 — كانت catch صامتة؛ يُسجَّل الخطأ الآن (قاعدة
                // المالك: بلا كتمٍ للخطأ) وتُعاد الصورة فارغةً بهدوء
                android.util.Log.w("TvDisplaySection", "قراءة شعار القناة فشلت: $uri", e)
                null
            }
        }
    }
    if (bmp != null) {
        androidx.compose.foundation.Image(
            bitmap = bmp!!.asImageBitmap(),
            contentDescription = "شعار القناة",
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape),
        )
    }
}
