package com.sawan4art.noor.ui.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.ui.theme.AccentPalette
import com.sawan4art.noor.util.Hijri
import com.sawan4art.noor.widget.WidgetCustomization
import com.sawan4art.noor.widget.WidgetStore
import com.sawan4art.noor.widget.WidgetUpdater

/**
 * قسم «الويدجت» في الإعدادات — alpha57 بلاغ المالك:
 * «خليها ويدجيت واحده و قابلة للتخصيص بالكامل من الاعدادات …»
 *
 * وأوسع في alpha59 بلاغ المالك:
 * - «عايز خانات لتحديد حجم الخط ولونه لكل عنصر» — فلكل عنصرٍ
 *   صفُّه: رقاقات الحجم (صغير/عادي/كبير) ودوائر اللون (تلقائي +
 *   ثمانية ألوان) خريطتَي [WidgetCustomization.elementSizes] و[elementColors].
 * - «عايز صيغ اكثر للتواريخ و عند اختيار صيغه للتاريخ تفتح له قائمه
 *   منبثقه» — فقائمتان منبثقتان بستٍّ صيغٍ لكل تقويمٍ بنموذجها الحي.
 * - «يتم ايضا اضافه ساعه تناظريه يمكن للمستخدم الاختيار بينها و بين
 *   الرقميه» — فرقاقتا شكل الساعة.
 * - «مواقيت الصلاه و اسماءها تظهر بشكل صغير في الويدجت» — فالخلايا
 *   الصغيرة عنصرٌ مستقلٌ بحجمه ولونه.
 * - وضمُّ العناصر الباقية عند إخفاء عنصرٍ — فلا فراغات مكانه.
 *
 * فالقسم كله ضباطٌ حيّة: كل ضغطة تُحفظ في [WidgetStore] وتعيد رسم
 * الويدجت المنصوبة فوراً بـ [WidgetUpdater].
 */
@Composable
fun WidgetSection(widgetId: Int = -1) {
    val context = LocalContext.current
    // **تحرير ويدجتٍ بعينها**: ضغطة الويدجت على الشاشة تفتح هذا القسم
    // بمعرّفها (الأشكال الستة — بلاغ المالك 2026-11-11) فتُحرَّر تخصيصها
    // هي، ومن القائمة تُحرَّر القيمة العامة التي ترثها الويدجتات الجديدة
    var customization by remember {
        mutableStateOf(
            if (widgetId > 0) {
                WidgetStore.customizationFor(context, widgetId)
            } else {
                WidgetStore.customization(context)
            },
        )
    }
    // معاينة المُحرر بحجمٍ أكبر — حوارٌ يملأ الشاشة (alpha63 — بلاغ
    // المالك: «عايزك تكبر شاشه معاينه الويدجت»)، ومنذ بلاغ 2026-11-11
    // صارت بالحجم الأصلي («لتعرض كامل الويدجت بالحجم الاصلي»)
    var bigPreview by remember { mutableStateOf(false) }
    // v2.1.4 — صفحة لوحة ألوان الويدجت المستقلة (بلاغ المالك أعلاه)
    var palettePage by remember { mutableStateOf(false) }
    // زر الحفظ — بلاغ المالك alpha63: «عايز زر حفظ في اعادادات
    // الويدجت علشان احفظ التعديل في يظهر في نفس الوقت على الويدجت
    // الموجوده في الشاشه» — ولمسة حفظٍ حديثة تُطمئن صاحبها
    var savedFlash by remember { mutableStateOf(false) }

    fun apply(update: (WidgetCustomization) -> WidgetCustomization) {
        val next = update(customization)
        customization = next
        if (widgetId > 0) {
            WidgetStore.saveFor(context, widgetId, next)
        } else {
            WidgetStore.save(context, next)
        }
        WidgetUpdater.refreshAll(context)
        // شكل الساعة يدير منبه الدقيقة — التناظرية تُنَبَّه والرقمية تُهدأ
        WidgetUpdater.updateMinuteTick(context, next)
    }

    fun saveNow() {
        if (widgetId > 0) {
            WidgetStore.saveFor(context, widgetId, customization)
        } else {
            WidgetStore.save(context, customization)
        }
        WidgetUpdater.refreshAll(context)
        WidgetUpdater.updateMinuteTick(context, customization)
        savedFlash = true
    }

    // بلا تمريرٍ خاص — صفحة القسم نفسها تتمرّر فلا تمريرٌ مزدوج
    // **v2.1.4 — درع الإفيضان**: الصفحة كلها داخل [AutoFitBox] —
    // أي نافذةٍ أضيق من عرض التصميم تُصغَّر بمقياسٍ واحدٍ فلا تزحلق
    // ولا تُقطع نصوصٌ ولا ذيولُ عناصرٍ على الحافة اليسرى
    AutoFitBox {
        Column {
        // **v2.1.4 — أُزيلت الأشكال الستة الجاهزة كلياً** (بلاغ المالك:
        // «إزالة كل أشكال الويدجت الجاهزة تماماً») — الاعتماد صار كلُّه
        // على ضباط العناصر: تشغيل/إيقاف ولونٌ وحجمٌ وخلفيةٌ وترتيبٌ لكل
        // عنصرٍ على حدة في المحرر التفاعلي أدناه

        // ===== المحرر التفاعلي (alpha61) — المعاينة الحية والسحب والزوم
        // واللوحة المنبثقة في واحدٍ — توجيه المالك: «عايز شكل الويدجت
        // يظهر في اعدادت الويدجت داخل التطبيق و يكون قابل لتحريك كل
        // العناصر و تكبيرها من خلال الزوم باليد … و لوحه الالوان تكون منبثقه»
        WidgetInteractiveEditor(
            customization = customization,
            onUpdate = { next -> apply { next } },
        )

        // معاينة أكبر — بلاغ المالك alpha63: «عايزك تكبر شاشه معاينه الويدجت»
        // **v2.1.4 — الزر أصغر** (بلاغ المالك: «تصغير زر افتح صفحة
        // المعاينة الكاملة — كبير جداً حالياً»)
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "المعاينة الكاملة ←",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        RoundedCornerShape(8.dp),
                    )
                    .clickable { bigPreview = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            // زر الحفظ — بلاغ المالك alpha63: «عايز زر حفظ في اعادادات
            // الويدجت علشان احفظ التعديل في يظهر في نفس الوقت على
            // الويدجت الموجوده في الشاشه»
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                onClick = { saveNow() },
            ) {
                Text(
                    text = if (savedFlash) "حُفظ ✓ وعلى الويدجت الآن" else "حفظ التعديلات",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
        if (savedFlash) {
            LaunchedEffect(savedFlash) {
                kotlinx.coroutines.delay(2_500L)
                savedFlash = false
            }
        }

        Spacer(Modifier.height(16.dp))
        // ===== المظهر =====
        SettingLabel("المظهر")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeChip("بالثيم", customization.theme == WidgetCustomization.Theme.APP) {
                apply { it.copy(theme = WidgetCustomization.Theme.APP) }
            }
            ThemeChip("فاتح", customization.theme == WidgetCustomization.Theme.LIGHT) {
                apply { it.copy(theme = WidgetCustomization.Theme.LIGHT) }
            }
            ThemeChip("داكن", customization.theme == WidgetCustomization.Theme.DARK) {
                apply { it.copy(theme = WidgetCustomization.Theme.DARK) }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ===== الشفافية =====
        SettingLabel("الشفافية — ${customization.opacityPercent}٪")
        Slider(
            value = customization.opacityPercent.toFloat(),
            onValueChange = { value ->
                val next = customization.copy(opacityPercent = value.toInt())
                customization = next
                WidgetStore.save(context, next)
            },
            onValueChangeFinished = { WidgetUpdater.refreshAll(context) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )

        Spacer(Modifier.height(10.dp))

        // ===== v2.1.4 — لوحة ألوان الويدجت — صفحةٌ مستقلةٌ بذاتها =====
        // (بلاغ المالك: «إضافة لوحة ألوان مخصصة للويدجت في صفحة مستقلة،
        // تكون مطابقة في التصميم والشكل للوحة الموجودة في قسم ألوان
        // التطبيق — لوحة مستقلة خاصة بالويدجت ولا تنقل أو تغير ألوان
        // التطبيق الأساسية») — زرّها هنا والصفحة [WidgetPalettePage]
        // أسفل الملف: شبكة ألوان التطبيق نفسها بالشكل نفسه لكنها تعدل
        // ألوان الويدجت وحدها (accentId الويدجت + خطها العام + إطارها)
        SettingLabel("لوحة ألوان الويدجت — صفحة مستقلة")
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            onClick = { palettePage = true },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            AccentPalette.byId(customization.accentId).day.primary,
                        ),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "افتح لوحة ألوان الويدجت — مستقلة عن ألوان التطبيق",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "فتح ←",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ===== لون الخط العام — لوحة منبثقة (alpha61) =====
        SettingLabel("لون الخط العام")
        ColorPanelChipInline(
            selected = customization.textColor,
            onSelect = { hex -> apply { it.copy(textColor = hex) } },
        )

        Spacer(Modifier.height(16.dp))

        // ===== عناصر العرض =====
        SettingLabel("ما يظهر داخل الويدجت — والمخفي يُضمُّ ما حوله")
        ToggleRow("الوقت الحالي", customization.showClock) { on ->
            apply { it.copy(showClock = on) }
        }
        ToggleRow("مواقيت الصلوات الخمس — بلا الشروق", customization.showPrayerTimes) { on ->
            apply { it.copy(showPrayerTimes = on) }
        }
        ToggleRow("المتبقي على الصلاة التالية", customization.showCountdown) { on ->
            apply { it.copy(showCountdown = on) }
        }
        ToggleRow("التاريخ الهجري", customization.showHijri) { on ->
            apply { it.copy(showHijri = on) }
        }
        ToggleRow("التاريخ الميلادي", customization.showGregorian) { on ->
            apply { it.copy(showGregorian = on) }
        }
        ToggleRow("المدينة", customization.showCity) { on ->
            apply { it.copy(showCity = on) }
        }
        ToggleRow("اسم التطبيق", customization.showBrand) { on ->
            apply { it.copy(showBrand = on) }
        }

        // ===== شكل الساعة — رقمية أو تناظرية (بلاغ alpha59) =====
        if (customization.showClock) {
            Spacer(Modifier.height(14.dp))
            SettingLabel("شكل الساعة")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip(
                    "رقمية حيّة",
                    customization.clockStyle == WidgetCustomization.ClockStyle.DIGITAL,
                ) {
                    apply { it.copy(clockStyle = WidgetCustomization.ClockStyle.DIGITAL) }
                }
                ThemeChip(
                    "تناظرية",
                    customization.clockStyle == WidgetCustomization.ClockStyle.ANALOG,
                ) {
                    apply { it.copy(clockStyle = WidgetCustomization.ClockStyle.ANALOG) }
                }
            }
        }

        // ===== صيغ التاريخ — قائمتان منبثقتان بنماذج حية (بلاغ alpha59) =====
        if (customization.showHijri || customization.showGregorian) {
            Spacer(Modifier.height(14.dp))
            SettingLabel("صيغ التاريخ — تختار من القائمة المنبثقة")
            if (customization.showHijri) {
                val samples = remember { Hijri.hijriFormatSamples() }
                FormatDropdown(
                    label = "التاريخ الهجري",
                    selected = samples.getOrElse(customization.hijriFormat) { samples.first() },
                    samples = samples,
                    onSelect = { i -> apply { it.copy(hijriFormat = i) } },
                )
                Spacer(Modifier.height(8.dp))
            }
            if (customization.showGregorian) {
                val samples = remember { Hijri.gregorianFormatSamples() }
                FormatDropdown(
                    label = "التاريخ الميلادي",
                    selected = samples.getOrElse(customization.gregFormat) { samples.first() },
                    samples = samples,
                    onSelect = { i -> apply { it.copy(gregFormat = i) } },
                )
            }
        }

        // ضباط كل عنصرٍ (الحجم واللون والترتيب) صارت في المحرر التفاعلي أعلاه
        // ولوحاته المنبثقة — بلا صفوفٍ مكرّرة (alpha61)

        Spacer(Modifier.height(16.dp))

        // ===== الإطار — بألوانٍ مختارةٍ أو بلا (alpha63) — والإطار
        // منذ بلاغ 2026-11-11 مربّعٌ بحوافٍ دائريةٍ فوق الحواف الحادة
        SettingLabel("إطار الويدجت")
        Text(
            text = "إطارٌ مربّعٌ بحوافٍ دائريةٍ بلونٍ تختاره من اللوحة — " +
                "أو بلا إطارٍ خالصاً — ولكل عنصرٍ على حدة إطاره من لوحته " +
                "(اضغط العنصر في المعاينة).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        ColorPanelChipInline(
            selected = customization.frameColor,
            allowNone = true,
            onSelect = { hex -> apply { it.copy(frameColor = hex) } },
        )
        }
    }

    // ===== صفحة المعاينة الكاملة (v1.71) — بلاغ المالك: «شاشه المعاينه
    // في اعدادات الويدجت نفسها صغيره و لا تعرض كامل شكل الويدجت بشكل
    // صحيح اعلها صفحه معاينه كامله لوحدها» — لم تكن حواراً بحشواتٍ
    // وحوافٍ دائريةٍ بعدُ فبدا صغيراً لا يعرض الشكل كاملاً؛ صارت الآن
    // صفحةً مستقلةً تملأ الشاشة كلَّها: شريطٌ علويٌّ بالعودة والحفظ،
    // والويدجت بالحجم الأصلي بعرض الشاشة كاملاً والتمرير يكمل ما لا
    // تتسع له، وكل تعديلٍ فيها يُحفظ ويُعاد رسم الويدجت المنصوبة فوراً
    if (bigPreview) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { bigPreview = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
            ),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // الشريط العلوي — رجوعٌ وعنوانٌ وحفظ
                    // **v2.5.0 — إصلاح القص من اليمين** (بلاغ المالك):
                    // حشوةٌ أفقية ١٦dp للصفحة كلها، والعنوان يتقلّص بسطرٍ
                    // واحدٍ مع Ellipsis بدل softWrap=false الذي كان يقصّه،
                    // والصف تُقيَّد بعرض الشاشة فلا تزحلق RTL ولا تُقطع
                    // أزرار الرجوع والحفظ على الأجهزة الضيقة
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "رجوع ←",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { bigPreview = false }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                        )
                        Text(
                            text = "معاينة الويدجت — الحجم الأصلي",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (savedFlash) "حُفظ ✓" else "حفظ",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { saveNow() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    if (savedFlash) {
                        LaunchedEffect(savedFlash) {
                            kotlinx.coroutines.delay(2_500L)
                            savedFlash = false
                        }
                    }
                    androidx.compose.material3.HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    )
                    // جسم الصفحة — الويدجت بالحجم الأصلي بعرض الشاشة
                    // كاملاً، والتمرير الرأسي يكمل ما لا تتسع له الشاشة
                    // **v2.1.4 — توسيط الويدجت في منتصف الشاشة** (بلاغ
                    // المالك: «توسيط الويدجت في منتصف شاشة المعاينة بدلاً
                    // من تزحلقه لليمين») ودرعُ الإفيضان [AutoFitBox]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(androidx.compose.foundation.rememberScrollState())
                            // **v2.5.0 — حشوة أفقية ١٦dp** بأمر المالك: المحتوى
                            // لا يلاصق حواف الشاشة ولا يُقص من الجانبين
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AutoFitBox(
                            modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally),
                        ) {
                            WidgetInteractiveEditor(
                                customization = customization,
                                onUpdate = { next -> apply { next } },
                                realSize = true,
                                fullPage = true,
                            )
                        }
                    }
                }
            }
        }
    }

    // ===== v2.1.4 — صفحة لوحة ألوان الويدجت المستقلة =====
    // (بلاغ المالك: «إضافة لوحة ألوان مخصصة للويدجت في صفحة مستقلة،
    // تكون مطابقة في التصميم والشكل للوحة الموجودة في قسم ألوان
    // التطبيق — لوحة مستقلة خاصة بالويدجت ولا تنقل أو تغير ألوان
    // التطبيق الأساسية») — الشبكة نفسها بعينها (AccentGrid بلغة
    // قسم ألوان التطبيق) لكن كل ضغطةٍ فيها تعدل ألوان الويدجت وحدها
    // (لونها العام + خطها + إطارها) ولا تلمس ألوان التطبيق إطلاقاً
    if (palettePage) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { palettePage = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
            ),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxSize()
                    // v2.3.0 — حشوة شريط الحالة والتنقل: الترويسة لا تُقص
                    // والمحتوى لا يلاصق حواف الشاشة
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "رجوع ←",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { palettePage = false }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                        )
                        Text(
                            text = "لوحة ألوان الويدجت — مستقلة",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "لوحةٌ خاصةٌ بالويدجت وحدها بنفس شكل لوحة ألوان " +
                            "التطبيق — ضغطةُ لونٍ هنا تغيّر ألوان الويدجت فقط " +
                            "ولا تمسّ ألوان التطبيق الأساسية أبداً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    SettingLabel("لون الويدجت العام — مطابقٌ لشبكة ألوان التطبيق")
                    AccentGrid(
                        selectedId = customization.accentId,
                        onSelect = { id -> apply { it.copy(accentId = id) } },
                    )
                    Spacer(Modifier.height(20.dp))
                    SettingLabel("لون خط الويدجت العام")
                    ColorPanelChipInline(
                        selected = customization.textColor,
                        onSelect = { hex -> apply { it.copy(textColor = hex) } },
                    )
                    Spacer(Modifier.height(20.dp))
                    SettingLabel("إطار الويدجت")
                    ColorPanelChipInline(
                        selected = customization.frameColor,
                        allowNone = true,
                        onSelect = { hex -> apply { it.copy(frameColor = hex) } },
                    )
                }
            }
        }
    }
}

/**
 * القائمة المنبثقة لصيغ التاريخ — بلاغ المالك alpha59: «عند اختيار
 * صيغه للتاريخ تفتح له قائمه منبثقه» — القيمة الظاهرة نموذج اليوم الحي،
 * وخيارات القائمة الستة كلٌّ بنموذجه فالاختيار بعينٍ لا بالأرقام.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormatDropdown(
    label: String,
    selected: String,
    samples: List<String>,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        // عضو نطاق ExposedDropdownMenuBoxScope — لا يُنادي إلا من داخلها
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            samples.forEachIndexed { index, sample ->
                DropdownMenuItem(
                    text = { Text(sample) },
                    onClick = {
                        onSelect(index)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ColorDot(
    hex: String,
    selected: Boolean,
    dimmed: Boolean = false,
    onClick: () -> Unit,
    autoContent: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val color = if (autoContent) {
        Color.Transparent
    } else {
        runCatching { Color(android.graphics.Color.parseColor(hex)) }
            .getOrDefault(scheme.primary)
    }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) scheme.onSurface else scheme.outline.copy(alpha = 0.35f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (autoContent) {
            Text(
                text = "أ",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurface.copy(alpha = if (dimmed) 0.4f else 0.75f),
            )
        }
    }
}

@Composable
internal fun SettingLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/** رقاقة اختيار — مشتركة بين قسم الويدجت وقسم التحديثات (قنوات الإشعار v1.71) */
@Composable
internal fun ThemeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) scheme.primary else scheme.surface,
        border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.3f)),
        onClick = onClick,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) scheme.onPrimary else scheme.onSurface,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
        )
    }
}

/**
 * **v2.5.1 — شبكة ألوان الويدجت بنمط «ألوان التطبيق» تمامًا** (بلاغ
 * المالك: صفحة اللوحة كانت دوائر صغيرة بلا أسماءٍ وتوزيعٍ غير منتظمٍ
 * والجزء الأيمن مقطوع) — أربعة أعمدةٍ متساوية بعرض العمود، دائرةُ
 * اللون واسمُه العربي تحتها مباشرة، والمختار بإطارٍ مميزٍ وعلامة ✓
 * بنفس أسلوب شبكة قسم الألوان — والضغطة تعدّل ألوان الويدجت وحدها
 * ولا تلمس ألوان التطبيق إطلاقًا.
 */
@Composable
private fun AccentGrid(selectedId: String, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AccentPalette.All.chunked(4).forEach { rowColors ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowColors.forEach { accent ->
                    val selected = accent.id == selectedId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            onClick = { onSelect(accent.id) },
                            shape = CircleShape,
                            color = accent.day.primary,
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) {
                                    scheme.secondary
                                } else {
                                    scheme.outline.copy(alpha = 0.35f)
                                },
                            ),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = accent.day.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = accent.arabicName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) scheme.secondary else scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** صف مفتاح جانبي */
@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

/**
 * معاينة الشكل الجاهز — أُزيلت مع الأشكال الجاهزة (v2.1.4 بلاغ المالك:
 * «إزالة كل أشكال الويدجت الجاهزة تماماً»)
 */
