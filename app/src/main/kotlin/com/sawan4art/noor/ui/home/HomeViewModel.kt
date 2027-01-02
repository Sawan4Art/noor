package com.sawan4art.noor.ui.home

import android.app.Application
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sawan4art.noor.alarm.AlarmScheduler
import com.sawan4art.noor.data.AdhanPrefs
import com.sawan4art.noor.data.NoorSettingsState
import com.sawan4art.noor.data.SettingsRepository
import com.sawan4art.noor.data.ThemeMode
import com.sawan4art.noor.data.location.AutoLocationWorker
import com.sawan4art.noor.domain.adhan.AdhanSoundKind
import com.sawan4art.noor.domain.adhan.PrayerReminder
import com.sawan4art.noor.domain.khutbah.KhutbahLibrary
import com.sawan4art.noor.domain.khutbah.KhutbahTemplate
import com.sawan4art.noor.domain.location.CityGeocoder
import com.sawan4art.noor.domain.location.LocationGate
import com.sawan4art.noor.domain.location.LocationGateChecker
import com.sawan4art.noor.domain.location.LocationSource
import com.sawan4art.noor.domain.prayer.CalculationMethod
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import com.sawan4art.noor.util.CrashLog
import com.sawan4art.noor.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** أطول ضلعٍ لصورة الخطبة المستوردة بالبكسل — وضوحٌ كافٍ للعرض القرائي */
private const val KHUTBAH_IMPORT_EDGE_PX = 1600

/**
 * مسؤول الشاشة الرئيسية — لقط كل ثانية والشاشة ظاهرة فقط (توفير بطارية)،
 * والإعدادات تُقرأ رياضياً من DataStore فأي تغيير ينعكس فوراً.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application), com.sawan4art.noor.ui.settings.adhan.AdhanActions {

    private val repository = SettingsRepository(application)
    private val locationSource = LocationSource(application)
    private val geocoder = CityGeocoder()

    val settings: StateFlow<NoorSettingsState> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.sawan4art.noor.data.ThemeSnapshot.initialState())

    /** تفضيلات الأذان والإقامة — مصدر الإعدادات الجديدة */
    val adhanPrefs: StateFlow<AdhanPrefs> = repository.adhanPrefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, AdhanPrefs())

    /**
     * هل اكتملت شاشة الترحيب؟ (alpha56) — **null** حتى يصدر الإعداداتُ
     * القيمة الأولى من المخزن كي لا تومض الشاشة على من أنهى الترحيب من
     * قبل أثناء الجلب، وfalse تعني أول تشغيلٍ فعلي.
     *
     * **v1.100 — الإصلاح الجذري لبلاغ المالك: «شاشه ما الجديد و الشاشه
     * التعريفيه بالتطبيق زر تخطي فيهم لا يعمل حتى زر بدا … يضطر المستخدم
     * الى الخروج من التطبيق و اعاده فتحه لتخطي الشاشه»** — كانت القيمة
     * تُقرأ **مرةً واحدة** عند فتح التطبيق (`settingsOnce`) وضغطة
     * «تخطي/ابدأ الآن» تكتب في المخزن دون أن تنعكس هنا فتبقى الشاشة
     * معلّقةً رغم أن الكتابة نجحت، ولا تختفي إلا بإعادة فتح التطبيق.
     * الآن مشتقٌّ من **تدفق الإعدادات الحيّ** فيتجدد لحظة كل كتابةٍ
     * فتغلق الشاشة في الومضة نفسها.
     */
    val onboardingDone: StateFlow<Boolean?> = repository.settings
        .map { it.onboardingDone as Boolean? }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * **منعٌ بابيٌّ إجباريٌّ لحوار «ما الجديد»** (v1.100 — البلاغ نفسه):
     * الضغطة تضبطه في الومضة نفسها فالشرط يغلق الحوار حتى لو تعثرت
     * إعادةُ قراءة المخزن على جهازٍ غريب — ضمانٌ مزدوجٌ فوق التدفق الحي،
     * فلا يعود الحوار يعلق الجلسة أبداً.
     */
    private val _whatsNewDismissed = MutableStateFlow(false)
    val whatsNewDismissed: StateFlow<Boolean> = _whatsNewDismissed

    /**
     * نبضة الثانية — تعمل والشاشة مشتركة فقط وتتوقف عند الخروج.
     *
     * **مزامنة الثواني مع ساعة الهاتف** (alpha63 — بلاغ المالك: «عايز
     * الثواني تتبع ثواني الهاتف يعني عايز التطبيق يقرا الوقت المظبوط
     * في الهاتف علشان ميحصلش بخبطه في الوقت زي التقديم او التاخير»):
     * النبضة كانت تأخيراً ساكناً `delay(1000)` فتقع أينما وقعت بين
     * الثانية وأولها فتبدو عدّادة الشاشة مقدّمةً أو متأخرةً عن عقارب
     * الهاتف. النبضة الآن تُصفَّر على **حدّ الثانية التالي لساعة
     * الجهاز نفسها** (`now - now % 1000 + 1000`) فتنبض العدّادات مع
     * ثواني الهاتف نبضاً واحداً بلا أي انحرافٍ تراكمي — والباقي يُحسب
     * دوماً من [System.currentTimeMillis] لا من عَدٍّ محليٍّ ينحرف.
     */
    private val ticker: StateFlow<Long> = flow {
        while (true) {
            val now = System.currentTimeMillis()
            emit(now)
            val toNextSecond = 1000L - (now % 1000L)
            kotlinx.coroutines.delay(toNextSecond)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), System.currentTimeMillis())

    data class HomeUiState(
        // **مرآة الثيم المتزامنة** (البند ١): الافتتاض من الثيم المحفوظ
        // المتزامن لا الافتراضي — فأول إطارٍ يُرسم بالثيم الصحيح بلا ومضة
        val settings: NoorSettingsState = com.sawan4art.noor.data.ThemeSnapshot.initialState(),
        val nowMillis: Long = System.currentTimeMillis(),
        /** رسالة تحديد الموقع الأخيرة — null = لا رسالة (v1.102) */
        val locationMessage: String? = null,
    )

    /** رسالة الموقع — نجاحٌ صامت (null) أو سببٌ واضحٌ لعدم التحديد */
    private val _locationMessage = MutableStateFlow<String?>(null)
    val locationMessage: StateFlow<String?> = _locationMessage

    val uiState: StateFlow<HomeUiState> = combine(settings, ticker, _locationMessage) { s, t, m ->
        HomeUiState(s, t, m)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        // **مرآة الثيم المتزامنة** (البند ١) — أول قيمةٍ للمصدر من الثيم المحفوظ
        HomeUiState(com.sawan4art.noor.data.ThemeSnapshot.initialState(), System.currentTimeMillis()),
    )

    /** حالة تحديد الموقع الجاري (لعرض دوّار على الزر) */
    private val _locating = MutableStateFlow(false)
    val locating: StateFlow<Boolean> = _locating

    /**
     * **بوابة الموقع راجعة إلزامياً** — أمر المالك 2026-11-13: «عايز تنبيه
     * بضروره فتح الموقع و البيانات لو مقفولين عند الضغط على زر تحديد
     * الموقع». حوار البوابات عاد بشقّه الإلزامي وحده: يظهر **فقط** حين
     * خدمة الموقع أو الإنترنت أو الإذن مقفول — ولو كل البوابات مفتوحة
     * تمشي الضغطة في التحديد مباشرةً بلا أي رسالة (التوجيه v1.71 باقٍ:
     * لا إزعاجٍ لمن كل شيء عنده شغال).
     */
    private val _locationGate = MutableStateFlow<LocationGate?>(null)
    val locationGate: StateFlow<LocationGate?> = _locationGate

    fun dismissLocationGate() {
        _locationGate.value = null
    }

    fun detectLocation() {
        if (_locating.value) return
        // البوابات أولاً — فحصٌ رخيصٌ فوري على خيط الواجهة: مقفولٌ منها
        // يعرض الحوار الإلزامي مع زر فتح الإعدادات المناسبة، ومفتوحٌ
        // يمرّ صامتاً كما أراد المالك في v1.71 لمن كل بواباته مفتوحة
        val gate = LocationGateChecker.check(getApplication())
        if (gate.blocked) {
            _locationGate.value = gate
            return
        }
        _locating.value = true
        _locationMessage.value = null
        viewModelScope.launch {
            try {
                CrashLog.breadcrumb("الموقع: البوابات مفتوحة — بدء القراءة")
                val coords = locationSource.currentLocation()
                if (coords != null) {
                    CrashLog.breadcrumb("الموقع: إحداثيات وصلت — جلب الاسم")
                    // التحصين الكامل (alpha63 — بلاغ المالك: «عند الضغط على
                    // زر الموقع لتحديد الموقع يحصل جلتش و يغلق التطبيق
                    // فجاه»): الجذر أن المقاطعة كانت try/finally بلا catch
                    // فأي استثناءٍ من جلب الاسم أو الحفظ كان يُقتل به
                    // العملية. كل الشاكلة الآن محصّنة: فشلٌ يُسجَّل في دفتر
                    // الأعطال ويُعرض رسالةً بدل الإغلاق.
                    // **v1.102 — إصلاح «يظهر دائماً موقع القاهرة»**: فشل
                    // ترجمة الإحداثيات كان يُبدَّل صامتاً بنتيجة افتراضية
                    // قيمُها القاهرة — فالحفظ كان يكتب «القاهرة، مصر» فوق
                    // الموقع الحقيقي. الآن الفشل يحفظ الإحداثيات الحقيقية
                    // (ومواقيت الصلاة تُحسب منها بدقة) تحت اسم «موقعي
                    // الحالي» مع رسالةٍ توضّح ما حدث — لا تزييفَ بعد اليوم.
                    val geo = runCatching {
                        geocoder.reverseGeocode(coords.first, coords.second)
                    }.onFailure {
                        CrashLog.note("الموقع: فشل جلب اسم المكان", it)
                    }.getOrNull()
                    // توجيه المالك alpha20: «اسم القرية أو العزبة أو الكفر أولاً
                    // ثم اسم المدينة التابعة لها» — السطر = قرية، مدينة، محافظة
                    val city = if (geo != null) {
                        CityGeocoder.buildLocationLabel(
                            geo.village, geo.city, geo.region, geo.country,
                        )
                    } else {
                        _locationMessage.value =
                            "تعذّر جلب اسم المكان من الإنترنت — حُفظت إحداثيات موقعك فمواقيت الصلاة دقيقة"
                        "موقعي الحالي"
                    }
                    runCatching {
                        repository.setLocation(city, coords.first, coords.second)
                    }.onFailure {
                        CrashLog.note("الموقع: فشل حفظ الموقع", it)
                    }
                } else {
                    // **v1.102 — القراءة فشلت والبوابات مفتوحة**: رسالةٌ
                    // واضحةٌ بدل الصمت الذي يجعل المستخدم يظنّ أن الموقع
                    // «القاهرة» الافتراضي هو نتيجة التحديد
                    _locationMessage.value =
                        "تعذّر قراءة موقعك — تأكد من تفعيل خدمة الموقع ومنح إذن «الموقع الدقيق» ثم أعد المحاولة"
                    CrashLog.note("الموقع: القراءة فشلت بلا نتيجة والبوابات مفتوحة", null)
                }
            } catch (t: Throwable) {
                // أي غلطةٍ غير متوقعة لا تغلق التطبيق ولا تُظهر حواراً — سجلٌّ فقط
                CrashLog.note("الموقع: عطل غير متوقع في مسار التحديد", t)
            } finally {
                _locating.value = false
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }

    /** لون التطبيق الجديد من إعدادات الألوان (alpha18) */
    fun setAccent(id: String) = viewModelScope.launch { repository.setAccentId(id) }

    /**
     * **اللون الأساسي المستقل** (alpha32) — «اعمل نفس الالوان في قائمه
     * جديده لتغيير اللون الاساسي في التطبيق و طبعا الافتراضي هو الحالي» —
     * نص فارغ يعني «الحالي»: يتبع لون التطبيق ولا يجبر على قيمة.
     */
    fun setPrimary(id: String) = viewModelScope.launch { repository.setPrimaryId(id) }

    /** حفظ آخر صفحة مصحف — المصحف يفتح مكمنه الذي تركه القارئ (alpha49) */
    fun setMushafPage(page: Int) = viewModelScope.launch { repository.setMushafPage(page) }

    /** حفظ علامة مرجعية على آية أو مسحها — سورة صفر للمسح (alpha51) */
    fun setMushafBookmark(sura: Int, ayah: Int, page: Int) =
        viewModelScope.launch { repository.setMushafBookmark(sura, ayah, page) }

    /** تعليم مُدى آيات محفوظة أو مسح التعليم — الحفظ الميسر (alpha53) */
    fun setMushafHifz(sura: Int, ayahs: List<Int>, memorized: Boolean) =
        viewModelScope.launch { repository.setMushafHifz(sura, ayahs, memorized) }

    /**
     * **حفظ تنبيه يومٍ من التقويم** (البند ١-هـ 2027-01-02) — بعد الكتابة
     * تُعاد جدولة منبهات التنبيهات كاملةً فتدقّ الجديدة في وقتها ولو
     * التطبيق مقفول، وما أُلغي يُسقط منبهه.
     */
    fun setCalendarAlert(alert: com.sawan4art.noor.domain.calendar.CalendarAlert) =
        viewModelScope.launch {
            repository.setCalendarAlert(alert)
            runCatching {
                com.sawan4art.noor.alarm.CalendarAlertScheduler.reschedule(getApplication())
            }
        }

    /** **حذف تنبيه تقويم** وإسقاط منبهه من الجدولة */
    fun deleteCalendarAlert(id: String) =
        viewModelScope.launch {
            repository.deleteCalendarAlert(id)
            runCatching {
                com.sawan4art.noor.alarm.CalendarAlertScheduler.reschedule(getApplication())
            }
        }

    /** حفظ الشيخ المختار لتلاوة المصحف — قسم «أصوات الشيخ» (alpha54) */
    fun setQuranReciter(id: String) =
        viewModelScope.launch { repository.setQuranReciter(id) }

    /** حفظ خطبة الجمعة المكتوبة — عنوان ونص (alpha54) */
    fun setKhutbah(title: String, text: String) =
        viewModelScope.launch { repository.setKhutbah(title, text) }

    /** تفعيل/إيقاف زر خطبة الجمعة في الرئيسية — قسم «خطبة الجمعة» (alpha56) */
    fun setKhutbahButtonEnabled(on: Boolean) =
        viewModelScope.launch { repository.setKhutbahButtonEnabled(on) }

    /** حفظ قوالب المقدمة — نظام القوالب (أمر المالك 2026-12-26) */
    fun setKhutbahIntroTemplates(templates: List<KhutbahTemplate>) =
        viewModelScope.launch { repository.setKhutbahIntroTemplates(templates) }

    /** حفظ قوالب الخاتمة — بنفس مبدأ قوالب المقدمة */
    fun setKhutbahConclusionTemplates(templates: List<KhutbahTemplate>) =
        viewModelScope.launch { repository.setKhutbahConclusionTemplates(templates) }

    /** إضافة نسخةٍ من خطبة اليوم إلى الخطب المحفوظة (أمر المالك 2026-12-29 البند ٦) */
    fun addKhutbahSavedSermon(title: String, text: String) = viewModelScope.launch {
        repository.addKhutbahSavedSermon(title, text, System.currentTimeMillis())
    }

    /** حفظ تعديل خطبةٍ محفوظة — والمحددة للجمعة تنعكس على خطبة اليوم ذرّيًّا */
    fun updateKhutbahSavedSermon(id: String, title: String, text: String) = viewModelScope.launch {
        repository.saveKhutbahSavedSermon(id, title, text, System.currentTimeMillis())
    }

    /** تحديد خطبة الجمعة القادمة — تنسخ محتواها إلى خطبة اليوم ذرّيًّا */
    fun selectKhutbahSavedSermon(id: String) =
        viewModelScope.launch { repository.selectKhutbahSavedSermon(id) }

    /** حذف خطبةٍ محفوظة من المكتبة */
    fun deleteKhutbahSavedSermon(id: String) =
        viewModelScope.launch { repository.deleteKhutbahSavedSermon(id) }

    /** استيراد حزمة القوالب — يستبدل المقدمات والخواتم في كتابةٍ واحدةٍ ذرّية */
    fun importKhutbahTemplates(
        intros: List<KhutbahTemplate>,
        conclusions: List<KhutbahTemplate>,
    ) = viewModelScope.launch {
        repository.importKhutbahTemplates(intros, conclusions)
    }

    /** إتمام شاشة الترحيب — أول تشغيل فقط (alpha56) */
    fun setOnboardingDone(done: Boolean) =
        viewModelScope.launch { repository.setOnboardingDone(done) }

    /** تسجيل ما الجديد في النسخة الحالية — الحوار لا يعود (v1.93) —
     *  v1.100: المنع الإجباري المحلي **فور الضغط** قبل الكتابة */
    fun setWhatsNewSeen(code: Int) {
        _whatsNewDismissed.value = true
        viewModelScope.launch { repository.setWhatsNewSeen(code) }
    }

    /**
     * إشعار الوقت المتبقي — مفتاحٌ مستقلٌّ عن البلاطة (v1.82 بلاغ
     * المالك: «اقدر افعل ميزه واحده بين الاثنين او كلاهما مع بعض»)
     */
    fun setQuickNotification(on: Boolean) = viewModelScope.launch {
        repository.setQuickNotification(on)
        val app = getApplication<Application>()
        if (on) {
            com.sawan4art.noor.util.QuickLaunch.refreshFromSettings(app)
        } else {
            com.sawan4art.noor.util.QuickLaunchNotification.dismiss(app)
        }
    }

    /** بلاطة الإعدادات السريعة — مفتاحُها المستقلُّ الآخر (v1.82) */
    fun setQuickTile(on: Boolean) = viewModelScope.launch {
        repository.setQuickTile(on)
        // فزعُ إعادة الرسم يجعل البلاطة نشطةً أو «غير متاحة» فوراً
        com.sawan4art.noor.util.QuickLaunch.refreshFromSettings(getApplication())
    }

    /** تغيير طبعة التفسير الافتراضية — قسم «التفاسير» (بلاغ v1.81) */
    fun setTafsirEdition(id: String) = viewModelScope.launch {
        repository.setTafsirEdition(id)
    }

    /**
     * **التحديد التلقائي للموقع في الخلفية** — التفعيل يجدول الدورة
     * الدورية بقيود الشبكة (بلاغ المالك 2026-11-11: «التطبيق لازم
     * يشتغل في الخلفيه»)، والإطفاء يلغيها.
     */
    fun setAutoLocation(on: Boolean) = viewModelScope.launch {
        repository.setAutoLocation(on)
        val app = getApplication<Application>()
        if (on) {
            AutoLocationWorker.schedule(app)
            // دورة فورية أولى كي لا ينتظر المستخدم ربع ساعة
            runCatching {
                androidx.work.WorkManager.getInstance(app).enqueue(
                    androidx.work.OneTimeWorkRequestBuilder<AutoLocationWorker>()
                        .setConstraints(
                            androidx.work.Constraints.Builder()
                                .setRequiredNetworkType(
                                    androidx.work.NetworkType.CONNECTED,
                                )
                                .build(),
                        )
                        .build(),
                )
            }
        } else {
            AutoLocationWorker.cancel(app)
        }
    }

    /**
     * **حفظ موقعٍ يدويّ من القوائم المتدرجة** (دولة ← تقسيم ← مدينة ←
     * قرية) — بلاغ المالك 2026-11-11 — ويُعاد جدول المنبهات فالمواقيت
     * تُحسب من الإحداثيات الجديدة فوراً.
     */
    fun setManualLocation(label: String, latitude: Double, longitude: Double) =
        viewModelScope.launch {
            repository.setManualLocation(label, latitude, longitude)
            runCatching { AlarmScheduler.reschedule(getApplication()) }
        }

    /**
     * استيراد صورة إلى خطبة الجمعة — تُنسخ داخل مجلد صور الخطبة
     * فيصل اسمُها إلى الإعدادات ويبقى ملفُها دائماً (alpha54).
     *
     * **إصلاح alpha59** (بلاغ المالك: «زر قسم اعداد خطبه الجمعه مازال
     * يحدث جلتش و يخرج التطبيق فجأه»): الصورة لم تعد تُنسخ بحجم
     * كاميراتها الأصلي (١٢–٤٨ ميغابكسل) — تُفكّ مصغَّرةً حتى أطول
     * ضلعٍ نحو ١٦٠٠px ثم تُضغط JPEG — فتظل واضحةً في لوحة العرض،
     * ويبقى فكُّها لاحقاً (مصغّرات القسم) رخيصاً لا يفجّر الذاكرة.
     * وفكٌّ فاشل (صورة تالفة) يسقط على النسخ الحرفي كالسابق.
     */
    fun importKhutbahImage(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val app = getApplication<Application>()
                val resolver = app.contentResolver
                val name = queryDisplayName(resolver, uri) ?: "khutbah.jpg"
                val dir = File(app.filesDir, "khutbah_images").apply { if (!exists()) mkdirs() }
                val outFile = File(dir, "kh_${System.currentTimeMillis()}.jpg")
                val imported = withContext(Dispatchers.IO) { importDownscaled(resolver, uri, outFile) }
                if (!imported) {
                    // فشل الفك (صورة غير مدعومة أو غريبة) — النسخ الحرفي كالسابق
                    val ext = guessExtension(resolver, uri, name).takeIf { it != ".audio" }
                        ?: ".jpg"
                    val raw = File(dir, "kh_${System.currentTimeMillis()}$ext")
                    resolver.openInputStream(uri)?.use { input ->
                        raw.outputStream().use { output -> input.copyTo(output) }
                    }
                    repository.setKhutbahImages(uiState.value.settings.khutbahImages + raw.name)
                    return@launch
                }
                val current = uiState.value.settings.khutbahImages
                repository.setKhutbahImages(current + outFile.name)
            }.onFailure {
                // التحصين (alpha62): أي عطلٍ في الاستيراد يُسجَّل في دفتر
                // الأعطال كي يرويه «تقرير آخر عطل» بدل موتٍ صامت
                CrashLog.note("خطبة: فشل استيراد صورة", it)
            }
        }
    }

    /**
     * فكّ الصورة مصغَّرةً (خطوة قوى ٢ من حساب [KhutbahLibrary.thumbnailSampleSize]
     * نحو ١٦٠٠px) ثم ضغطها JPEG في الملف الهدف — true عند النجاح.
     */
    private fun importDownscaled(resolver: ContentResolver, uri: Uri, outFile: File): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return false
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        val sample = KhutbahLibrary.thumbnailSampleSize(
            bounds.outWidth, bounds.outHeight, KHUTBAH_IMPORT_EDGE_PX,
        )
        val bitmap = resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(
                input, null,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
        } ?: return false
        return try {
            FileOutputStream(outFile).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
            }
            true
        } finally {
            bitmap.recycle()
        }
    }

    /** حذف صورة من خطبة الجمعة — من المجلد ومن القائمة معاً */
    fun deleteKhutbahImage(fileName: String) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            runCatching {
                File(File(app.filesDir, "khutbah_images"), fileName).delete()
                repository.setKhutbahImages(
                    uiState.value.settings.khutbahImages - fileName,
                )
            }.onFailure {
                CrashLog.note("خطبة: فشل حذف صورة", it)
            }
        }
    }

    /**
     * استبدال صورة بخطبة الجمعة — الجديدة تُستورد مكان القديمة في خطوةٍ
     * واحدةٍ ذرّية (أمر المالك 2026-12-28 البند ٤: «إمكانية حذف الصورة
     * أو استبدالها») — فلا فجوةٍ بين إضافة الجديدة وحذف القديمة، وفكٌّ
     * مصغَّرٌ مثل الاستيراد فلا ذاكرةً تنفجر، وفشلٌ مسجَّلٌ في دفتر الأعطال.
     */
    fun replaceKhutbahImage(old: String, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val app = getApplication<Application>()
                val resolver = app.contentResolver
                val dir = File(app.filesDir, "khutbah_images").apply { if (!exists()) mkdirs() }
                val outFile = File(dir, "kh_${System.currentTimeMillis()}.jpg")
                val imported = withContext(Dispatchers.IO) { importDownscaled(resolver, uri, outFile) }
                val newName: String
                if (imported) {
                    newName = outFile.name
                } else {
                    // فشل الفك (صورة غير مدعومة) — النسخ الحرفي كمسار الاستيراد
                    val name = queryDisplayName(resolver, uri) ?: "khutbah.jpg"
                    val ext = guessExtension(resolver, uri, name).takeIf { it != ".audio" }
                        ?: ".jpg"
                    val raw = File(dir, "kh_${System.currentTimeMillis()}$ext")
                    resolver.openInputStream(uri)?.use { input ->
                        raw.outputStream().use { output -> input.copyTo(output) }
                    }
                    newName = raw.name
                }
                File(dir, old).delete()
                repository.setKhutbahImages((uiState.value.settings.khutbahImages - old) + newName)
            }.onFailure {
                CrashLog.note("خطبة: فشل استبدال صورة", it)
            }
        }
    }

    fun setMethod(method: CalculationMethod) =
        viewModelScope.launch { repository.setMethod(method) }

    fun setHanafi(hanafi: Boolean) = viewModelScope.launch { repository.setHanafi(hanafi) }

    /* ==================== الأذان والإقامة ==================== */

    override fun setAdhanEnabled(on: Boolean) {
        viewModelScope.launch { repository.setAdhanEnabled(on) }
    }

    override fun setAdhanVoice(id: String) {
        viewModelScope.launch { repository.setAdhanVoice(id) }
    }

    override fun setIqamahEnabled(on: Boolean) {
        viewModelScope.launch { repository.setIqamahEnabled(on) }
    }

    /** فاصل الأذان←الإقامة لصلاة بعينها — خانة كتابة مستقلة لكل صلاة */
    override fun setPrayerGapMinutes(key: PrayerTimeKey, minutes: Int) {
        viewModelScope.launch { repository.setPrayerGapMinutes(key, minutes) }
    }

    override fun setIqamahVoice(id: String) {
        viewModelScope.launch { repository.setIqamahVoice(id) }
    }

    override fun setFridayDouble(on: Boolean) {
        viewModelScope.launch { repository.setFridayDouble(on) }
    }

    override fun setFridayAdhanGapMinutes(minutes: Int) {
        viewModelScope.launch { repository.setFridayAdhanGapMinutes(minutes) }
    }

    override fun setFridayIqamahGapMinutes(minutes: Int) {
        viewModelScope.launch { repository.setFridayIqamahGapMinutes(minutes) }
    }

    override fun setMuteEnabled(on: Boolean) {
        viewModelScope.launch { repository.setMuteEnabled(on) }
    }

    override fun setMuteMinutes(minutes: Int) {
        viewModelScope.launch { repository.setMuteMinutes(minutes) }
    }

    override fun setFridayMuteMinutes(minutes: Int) {
        viewModelScope.launch { repository.setFridayMuteMinutes(minutes) }
    }

    override fun setMuteCancelOnUnlock(on: Boolean) {
        viewModelScope.launch { repository.setMuteCancelOnUnlock(on) }
    }

    override fun setMuteWithoutAdhan(on: Boolean) {
        viewModelScope.launch { repository.setMuteWithoutAdhan(on) }
    }

    /** v2.3.0 — التذكير بسنن الصلاة: القبليّة بعد الأذان بدقيقة */
    override fun setSunanPreEnabled(on: Boolean) {
        viewModelScope.launch { repository.setSunanPreEnabled(on) }
    }

    /** v2.3.0 — التذكير بسنن الصلاة: البعدية بعد الإقامة بالمُدة المحددة */
    override fun setSunanPostEnabled(on: Boolean) {
        viewModelScope.launch { repository.setSunanPostEnabled(on) }
    }

    /** v2.3.0 — مُدة التنبيه بالسنن البعدية بعد الإقامة بالدقائق */
    override fun setSunanPostMinutes(minutes: Int) {
        viewModelScope.launch { repository.setSunanPostMinutes(minutes) }
    }

    /** صوت لكل صلاة على حدة أو للكل (alpha61) */
    override fun setPerPrayerVoices(on: Boolean) {
        viewModelScope.launch { repository.setPerPrayerVoices(on) }
    }

    /** صوت أذان صلاة بعينها (alpha61) */
    override fun setPrayerAdhanVoice(key: PrayerTimeKey, voiceId: String) {
        viewModelScope.launch { repository.setPrayerAdhanVoice(key, voiceId) }
    }

    /** صوت إقامة صلاة بعينها (alpha61) */
    override fun setPrayerIqamahVoice(key: PrayerTimeKey, voiceId: String) {
        viewModelScope.launch { repository.setPrayerIqamahVoice(key, voiceId) }
    }

    /** المفتاح الرئيسي للتنبيه قبل/بعد الأذان (alpha61) */
    override fun setReminderEnabled(on: Boolean) {
        viewModelScope.launch { repository.setReminderEnabled(on) }
    }

    /** قاعدة تنبيه صلاة بعينها — null يلغيها (alpha61) */
    override fun setPrayerReminder(key: PrayerTimeKey, rule: PrayerReminder.Rule?) {
        viewModelScope.launch { repository.setPrayerReminder(key, rule) }
    }

    /** اهتزاز أثناء رنين الأذان — بلاغ المالك v1.71: «كل صوت قابل لتفعيل الميزه او ايقافها» */
    override fun setAdhanVibrate(on: Boolean) {
        viewModelScope.launch { repository.setAdhanVibrate(on) }
    }

    /** اهتزاز أثناء رنين الإقامة */
    override fun setIqamahVibrate(on: Boolean) {
        viewModelScope.launch { repository.setIqamahVibrate(on) }
    }

    /** اهتزاز أثناء رنين التنبيه */
    override fun setReminderVibrate(on: Boolean) {
        viewModelScope.launch { repository.setReminderVibrate(on) }
    }

    /** **v2.5.0 — بطاقة صلاة الجمعة**: حفظ قاعدة تنبيه الجمعة */
    override fun setFridayReminder(rule: PrayerReminder.Rule?) {
        viewModelScope.launch { repository.setFridayReminder(rule) }
    }

    /** استيراد صوت مخصص من الهاتف — يُنسخ داخل مسار التطبيق ليبقى دائماً */
    override fun importCustomSound(kind: AdhanSoundKind, uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            runCatching {
                val resolver = app.contentResolver
                val name = queryDisplayName(resolver, uri) ?: "صوت مخصص"
                val ext = guessExtension(resolver, uri, name)
                val dir = File(app.filesDir, "sounds").apply { if (!exists()) mkdirs() }
                val outFile = File(
                    dir,
                    if (kind == AdhanSoundKind.ADHAN) "adhan_custom$ext" else "iqamah_custom$ext",
                )
                resolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                repository.setCustomSound(kind, outFile.absolutePath, name)
                // الاختيار ينتقل تلقائياً للصوت المستورد
                if (kind == AdhanSoundKind.ADHAN) repository.setAdhanVoice("custom")
                else repository.setIqamahVoice("custom")
            }
        }
    }

    /** حذف الصوت المخصص والعودة للمدمج */
    override fun clearCustomSound(kind: AdhanSoundKind) {
        viewModelScope.launch {
        val app = getApplication<Application>()
        runCatching {
            val path = when (kind) {
                AdhanSoundKind.ADHAN -> adhanPrefs.value.customAdhanPath
                AdhanSoundKind.IQAMAH -> adhanPrefs.value.customIqamahPath
            }
            if (path.isNotEmpty()) File(path).delete()
            repository.clearCustomSound(kind)
            // لو كان المخصص مختاراً — نرجع للافتراضي
            if (kind == AdhanSoundKind.ADHAN && adhanPrefs.value.adhanVoice == "custom") {
                repository.setAdhanVoice("main")
            }
            if (kind == AdhanSoundKind.IQAMAH && adhanPrefs.value.iqamahVoice == "custom") {
                repository.setIqamahVoice("makkah")
            }
        }
        }
    }

    private fun queryDisplayName(resolver: android.content.ContentResolver, uri: Uri): String? {
        runCatching {
            resolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) {
                    c.getString(idx)?.takeIf { it.isNotBlank() }?.let { return it }
                }
            }
        }
        return uri.lastPathSegment
    }

    private fun guessExtension(resolver: android.content.ContentResolver, uri: Uri, name: String): String {
        val fromName = name.substringAfterLast('.', "").lowercase()
        if (fromName.isNotEmpty() && fromName.length <= 4 && fromName.all { ch -> ch.isLetterOrDigit() }) {
            return "." + fromName
        }
        val mime = runCatching { resolver.getType(uri) }.getOrNull() ?: return ".audio"
        return when {
            mime.contains("mpeg") || mime.contains("mp3") -> ".mp3"
            mime.contains("ogg") || mime.contains("opus") -> ".ogg"
            mime.contains("wav") -> ".wav"
            mime.contains("flac") -> ".flac"
            mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> ".m4a"
            else -> ".audio"
        }
    }

    init {
        // v1.100 — ذاكرة الترحيب صارت مشتقةً من تدفق الإعدادات الحيّ
        // (انظر تعريف onboardingDone) فلا قراءةٍ ثابتةٍ تُعطِّل الأزرار
        // أول تشغيل: بناء منبهات الأذان للأيام القادمة فوراً
        viewModelScope.launch {
            runCatching { AlarmScheduler.reschedule(getApplication()) }
        }
        // v2.5.4 — تصحيح «سَرُّ» إلى «سِرُّ» في الخطبة المحفوظة (أمر المالك
        // 2026-12-26): ترحيلٌ موجَّهٌ يُجرى مرةً عند الإقلاع — إن ضمّ العنوان
        // أو النص الصيغةَ الخاطئة صُححت وقُرئت في المخزن فتظهر صحيحةً في
        // العرض الكامل وفي محرر الإعدادات معاً
        viewModelScope.launch {
            runCatching {
                // شرطٌ ينتظر وصول بيانات المخزن الحقيقية (لا الافتراضية) —
                // وإن لم يجهّز المالك خطبةً يبقى الانتظار معلقاً بلا عملٍ
                // ويلغى مع نطاق العمر بلا أي أثر
                val s = repository.settings.first {
                    it.khutbahTitle.isNotBlank() || it.khutbahText.isNotBlank()
                }
                val t = com.sawan4art.noor.domain.khutbah.KhutbahSirrFix.fix(s.khutbahTitle)
                val x = com.sawan4art.noor.domain.khutbah.KhutbahSirrFix.fix(s.khutbahText)
                if (t != s.khutbahTitle || x != s.khutbahText) {
                    repository.setKhutbah(t, x)
                }
            }
        }
        // الويدجتات تُصحى مع فتح التطبيق — تخصيصٌ ومواقيت اليوم
        viewModelScope.launch {
            runCatching { WidgetUpdater.refreshAll(getApplication()) }
        }
        // أي تغيير في الإعدادات المؤثرة (الموقع/الطريقة/تفضيلات الأذان)
        // يعيد الجدولة تلقائياً — الموقع من الكشف اليدوي يمر من هنا أيضاً
        viewModelScope.launch {
            combine(settings, adhanPrefs) { s, a -> s to a }
                .drop(1)
                .distinctUntilChanged()
                .collect {
                    runCatching { AlarmScheduler.reschedule(getApplication()) }
                }
        }
    }
}
