# ملخص الجلسة — اللمسات النهائية: شريط المصحف + تراكب لوحة السور + الزوال السفلي الموحّد + المسبحة + وميض الثيم (مسودة vc50150)

> التاريخ: 2027-01-01 | الفرع: dev | الإصدار: versionCode 50150 / versionName 2.5.4
> الحالة: **مسودة Draft لا إصداراً رسمياً** — مبنية على GitHub تلقائياً
> (أمر المالك 2026-12-25: البناء على GitHub فقط) بانتظار اختبار المالك وموافقته.

## البنود السبعة المنفذة

| # | البند | التنفيذ |
| --- | --- | --- |
| 1 | تصغير الشريط السفلي للمصحف | `MushafPageInfoBar` في MushafScreen.kt: المقعد ٣٦←٢٠dp، الحشوة الرأسية ٦←٢dp، الفاصل ٠٫٦←٠٫٥dp، الخط ١٣sp←٩٫٥sp (رقم الصفحة ١٠٫٥sp مع lineHeight ١٢sp) — الإجمالي ٣٦٫٦dp←١٦٫٥dp. الألوان والأماكن الثلاثة بلا تغيير |
| 2 | تراكب أعلى لوحة السور | الجذر: دفعة 50148 غلّفت `content()` في `Box` داخل BottomSheet فتراكبت عناصر اللوحة كلها على المساحة نفسها. الغلاف الآن `Column(Modifier.fillMaxWidth().weight(1f))` — متابعة القراءة ثم البحث ثم التبويبات ثم القائمة تباعاً كلٌّ في مساحته |
| 3 | الزوال السفلي للوحة السور | حُذف الـSpacer الثابت (NAV_BAR_CLEAR+14+EXTRA_BOTTOM_GAP = ١٧٢dp) وثابته المهجور، وصار الزوال `contentPadding bottom = LIST_BOTTOM_CLEAR (NAV_BAR_CLEAR + 3dp = ٩٧dp)` في القوائم الأربع (نتائج البحث والسور والأجزاء والأحزاب) |
| 4 | الزوال السفلي للأحاديث | الحوامل الثلاثة في HadithScreen.kt: قائمة الأحاديث ١٠٠←٩٧dp وبطاقات الكتب ٨٠←٩٧dp وأبواب الكتاب ٨٠←٩٧dp — والشريط الزجاجي يظل ظاهراً دائماً أثناء التمرير (hideBar في وضع القراءة الغامر فقط كما هو) |
| 5 | توحيد أزرار المسبحة | `SequenceStepChip`: ارتفاعٌ ثابت `height(40.dp)` للأربعة، حشوة أفقية موحّدة بلا حشوةٍ رأسيةٍ متغيرة، خط ١١sp/lineHeight ١٣sp، المحتوى مُوسَّطٌ fillMaxHeight — أيقونة ✓ صارت ١٤dp فلا ترفع الخرزة، والتمييز باللون/الحدود كما هو |
| 6 | نصوص الأزرار كاملة | `MisbahaDhikrList`: shortLabel الرابع «المائة»←«لا إله إلا الله» (يلتفّ سطرين داخل الارتفاع الثابت إن لزم)، والثلاثة الأولى كاملةٌ أصلاً |
| 7 | وميض الثيم | ثلاث مراحل كما ورد بالتوجيه: **(أ) النافذة**: خلفية الإطلاق/السبلاش كانت زمردياً ثابتاً #2B534A لا تطابق الواجهة في الوضعين — أصبحت = خلفية التطبيق بإشارة night: values+values-v31 بالفاتح #F6F2E9 (= DayBackground) وvalues-night + **values-night-v31** الجديدة بالداكن #0C1512 (= NightBackground) مع windowLightStatusBar true/false الملائم؛ **(ب) أول إطار**: منشفةٌ سلفاً بالمرآة المتزامنة (vc50148) وثبتها `ThemeSnapshotTest` الجديد ٤/٤؛ **(ج) أشرطة النظام**: `enableEdgeToEdge` في MainActivity.onCreate بنمطٍ مشتقٍّ من `ThemeSnapshot.currentMode` **قبل أول رسمٍ** (الداكن المحفوظ يبدأ بأيقوناتٍ فاتحةٍ فوراً)، وليس بعد التركيب |

## الملفات المتغيّرة

- `app/src/main/kotlin/com/sawan4art/noor/ui/mushaf/MushafScreen.kt` — البنود ١+٢+٣ (الشريط، الغلاف Column، LIST_BOTTOM_CLEAR وحذف EXTRA_BOTTOM_GAP)
- `app/src/main/kotlin/com/sawan4art/noor/ui/hadith/HadithScreen.kt` — البند ٤ (ثلاثة حوامل ٩٧dp)
- `app/src/main/kotlin/com/sawan4art/noor/ui/tasbih/MisbahaScreen.kt` — البند ٥ (توحيد الخرزات + استيرادات fillMaxHeight/width/sp)
- `app/src/main/kotlin/com/sawan4art/noor/domain/tasbih/MisbahaDhikr.kt` — البند ٦ («لا إله إلا الله»)
- `app/src/main/kotlin/com/sawan4art/noor/MainActivity.kt` — البند ٧-جـ (نمط الأشرطة من المرآة قبل أول رسم)
- `app/src/main/res/values/colors.xml` — noor_splash_bg_day/#F6F2E9 وnoor_splash_bg_night/#0C1512
- `app/src/main/res/values/themes.xml` + `values-v31/themes.xml` — الفاتح
- `app/src/main/res/values-night/themes.xml` + `values-night-v31/themes.xml` — **جديدتان** للداكن
- `app/src/test/kotlin/com/sawan4art/noor/ThemeSnapshotTest.kt` — جديد (٤ اختبارات عقد المرآة)
- `app/build.gradle.kts` — versionCode 50149←50150
- التوثيق: CHANGELOG.md + PROJECT_STATE.md + هذا الملخص

## التحقق

- `:app:compileReleaseKotlin` ناجح (offline)
- `:app:processReleaseResources` ناجح — ثيمات night/night-v31 سليمة الملفاخ
- `:app:testReleaseUnitTest`: **٧١٦ اختباراً في ٨٣ حزمة — صفر فشلٍ صفر خطأ**
- تطابق ألوان الإطلاق مع ثوابت Compose مُثبَتٌ آلياً (F6F2E9/0C1512)
- ملاحظة بيئية: أوعية Robolectric (14/15) حُمّلت من مرآة عليون إلى ~/.m2 لأن
  Maven Central يردّ 429 من IP الساندبوكس — قيدٌ بيئيٌّ محليٌّ فقط لا يمس CI.

## البناء الموقَّع (النتيجة)

- run: `53147239716` (run_number 55) — **نجح** في ١٥٫٧ دقيقة من dev @ `cb6a7fa`
- المسودة (Draft حصراً): https://github.com/Sawan4Art/noor-secrets/releases/tag/untagged-3852d95f0e12612c63e6
- APK: noor-almuslim-2.5.4-vc50150-ghrun53147239716.apk
- الحجم: 199,950,845 بايت
- SHA-256: `293ccdd24446820e9ddb5b262a32d7465d5b0697dc0f4d5d16c615210003e11c`
- التوقيع مؤكد على المفتاح الحاكم (بصمة `1bf675a3…c89fdc`) — الإصدار الرسمي Latest يدويٌّ من المالك فقط بعد اختبار المسودة.

## القواعد الملزمة المحفوظة

- Draft حصراً — لا Latest قبل موافقة المالك الصريحة.
- البناء الموقَّع على GitHub حصراً (draft-auto.yml في noor-secrets).
- لا حذفٌ ولا كسرٌ لأي وظيفةٍ قائمة — كل التغييرات داخل مناطق البنود السبعة حصراً.
