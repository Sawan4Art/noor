package com.sawan4art.noor.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sawan4art.noor.domain.adhan.AdhanGaps
import com.sawan4art.noor.domain.adhan.PrayerReminder
import com.sawan4art.noor.domain.adhan.PrayerVoiceMaps
import com.sawan4art.noor.domain.khutbah.KhutbahSavedSermon
import com.sawan4art.noor.domain.khutbah.KhutbahSavedSermons
import com.sawan4art.noor.domain.khutbah.KhutbahTemplate
import com.sawan4art.noor.domain.khutbah.KhutbahTemplates
import com.sawan4art.noor.domain.mushaf.MushafPages
import com.sawan4art.noor.domain.prayer.CalculationMethod
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "noor_settings",
)

/** وضع المظهر */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * **v2.5.0 — بطاقة صلاة الجمعة**: مفتاح قاعدة تنبيه الجمعة داخل خريطة
 * التنبيهات نفسها (ليس PrayerTimeKey) ليظل التخزين CSV واحداً، ويوم
 * الجمعة تحلّ هذه القاعدة مكان تنبيه الظهر إن وُجدت.
 */
const val FRIDAY_REMINDER_RULE_KEY = "FRIDAY"

/**
 * تفضيلات الأذان والإقامة — القسم الجديد في الإعدادات:
 * - الأذان مفعّل افتراضياً للصلوات الخمس (الشروق بلا أذان)
 * - الإقامة مطفأة افتراضياً — وفاصلها خانة كتابة **لكل صلاة على حدة**
 *   (تحديث المالك 2026-11-06: «خانه كتابه رقم مش اختيارات و يكون لكل
 *   صلاه على حده») — الافتراضي كل الصلوات ١٠ دقائق ماعاد الفجر ١٥ دقيقة
 * - الجمعة استثناء: أذان مرتين — فاصل ١٠ دقائق بين الأذانين ثم
 *   الإقامة بعد ٣٠ دقيقة (خانتا كتابة مستقلتان حتى ١٢٠ دقيقة)
 * - كتم أصوات الهاتف **بعد الإقامة** اختياري (مطفأ افتراضياً، ١٠ دقائق)
 *   واختيار جانبي لإلغاء الكتم بمجرد فتح قفل الشاشة يظهر مع تفعيل الكتم فقط
 * - صوت مخصص من الهاتف للأذان وللإقامة (مسار واسم الملف)
 * - أو نغمة إشعارات الهاتف بدلاً من الأذان/الإقامة
 */
data class AdhanPrefs(
    val enabled: Boolean = true,
    /** صوت الأذان: معرّف مدمج | custom (من الهاتف) | notification (نغمة الإشعارات) */
    val adhanVoice: String = "main",
    val iqamahEnabled: Boolean = false,
    /** فاصل الأذان←الإقامة لكل صلاة على حدة (خانة كتابة ١..١٢٠ دقيقة) */
    val gapFajrMinutes: Int = AdhanGaps.DEFAULT_FAJR_GAP_MINUTES,
    val gapDhuhrMinutes: Int = AdhanGaps.DEFAULT_PRAYER_GAP_MINUTES,
    val gapAsrMinutes: Int = AdhanGaps.DEFAULT_PRAYER_GAP_MINUTES,
    val gapMaghribMinutes: Int = AdhanGaps.DEFAULT_PRAYER_GAP_MINUTES,
    val gapIshaMinutes: Int = AdhanGaps.DEFAULT_PRAYER_GAP_MINUTES,
    val iqamahVoice: String = "makkah",
    val fridayDouble: Boolean = true,
    val fridayAdhanGapMinutes: Int = AdhanGaps.DEFAULT_FRIDAY_ADHAN_GAP_MINUTES,
    val fridayIqamahGapMinutes: Int = AdhanGaps.DEFAULT_FRIDAY_IQAMAH_GAP_MINUTES,
    val muteEnabled: Boolean = false,
    val muteMinutes: Int = 10,
    /** مدة كتم الجمعة بعد الأذان الأول — افتراضي ٩٠ د حتى ١٨٠ (v1.82) */
    val fridayMuteMinutes: Int = AdhanGaps.DEFAULT_FRIDAY_MUTE_MINUTES,
    /** إلغاء الكتم بمجرد فتح قفل الشاشة — اختيار جانبي يظهر مع الكتم فقط */
    val muteCancelOnUnlock: Boolean = true,
    /**
     * **الكانم بلا أذان** (v1.92 — بلاغ المالك: «اضيف ميزه جديده الى كتم
     * اصوات الهاتف عند تفعيلها تسمح بكتم اصوات الهاتف حتى لو الاذان غير
     * مفعل و عند ايقافها يعكس الوضع كتم الاصوات يعمل فقط مع تفعيل
     * الاذان») — مطفأً افتراضياً فالكتم تابعٌ للأذان كما كان؛ ومفعلاً
     * يُجدول حدث كتمٍ صامتٌ عند وقت كل صلاةٍ ولو صوت الأذان والإقامة
     * مطفآن، وإيقافُه يعكس الوضع فوراً.
     */
    val muteWithoutAdhan: Boolean = false,
    /**
     * **v2.3.0 — التذكير بسنن الصلاة** (اختياري، توجيه المالك) —
     * القبليّة: تنبيهٌ صامتٌ بعد الأذان بدقيقة واحدة؛ البعدية: تنبيهٌ
     * صامتٌ بعد الإقامة بالمُدة المحددة (افتراضي ١٠ دقائق) — ومفاتيحهما
     * تُفحص لحظة الدقّ فلا إشعارٍ لمن أطفأه قبل الموعد.
     */
    val sunanPreEnabled: Boolean = false,
    val sunanPostEnabled: Boolean = false,
    val sunanPostMinutes: Int = 10,
    val customAdhanPath: String = "",
    val customAdhanName: String = "",
    val customIqamahPath: String = "",
    val customIqamahName: String = "",
    /**
     * صوت لكل صلاة على حدة (alpha61 — بلاغ المالك: «عايز ظبط اصوات
     * الاذان و الاقامه يكون اما لكل صلاه على حده او لكل الصلوات») —
     * مطفأً افتراضياً: صوتٌ واحد للصلوات كلها. ومفعلاً: صوتُ كل صلاة
     * من خريطتها وإن غاب مفتاحها عاد لصوت الكل.
     */
    val perPrayerVoices: Boolean = false,
    /** صوت أذان كل صلاة — مفتاح PrayerTimeKey.name إلى معرّف الصوت */
    val perPrayerAdhanVoices: Map<String, String> = emptyMap(),
    /** صوت إقامة كل صلاة — مفتاح PrayerTimeKey.name إلى معرّف الصوت */
    val perPrayerIqamahVoices: Map<String, String> = emptyMap(),
    /**
     * التنبيه قبل/بعد أذان أي صلاة (alpha61) — مفعّلٌ من مفتاحٍ رئيسي،
     * وكل صلاة قاعدتها من [reminders] (فارغة = لا تنبيه لأحد).
     */
    val reminderEnabled: Boolean = false,
    /** قواعد التنبيه — مفتاح PrayerTimeKey.name إلى قاعدتها */
    val reminders: Map<String, PrayerReminder.Rule> = emptyMap(),
    /**
     * **اهتزاز أثناء الرنين** (بلاغ المالك v1.71: «اضف ميزه الاهتزاز
     * اثنار الرنين لكل الاصوات الصادره من التطبيق و يكون كل صوت قابل
     * لتفعيل الميزه او ايقافها») — كلٌّ من الأصوات الثلاثة مستقلٌ بمفتاحه:
     * الاهتزاز يبدأ مع الصوت ويُقطع مع انتهائه، مفعّلٌ افتراضياً.
     */
    val adhanVibrate: Boolean = true,
    /** اهتزاز أثناء رنين الإقامة */
    val iqamahVibrate: Boolean = true,
    /** اهتزاز أثناء رنين التنبيه */
    val reminderVibrate: Boolean = true,
) {
    /** فاصل الأذان←الإقامة الخاص بصلاة معينة — استهلاك خطّة الأذان */
    fun gapFor(key: PrayerTimeKey): Int = when (key) {
        PrayerTimeKey.FAJR -> gapFajrMinutes
        PrayerTimeKey.DHUHR -> gapDhuhrMinutes
        PrayerTimeKey.ASR -> gapAsrMinutes
        PrayerTimeKey.MAGHRIB -> gapMaghribMinutes
        PrayerTimeKey.ISHA -> gapIshaMinutes
        PrayerTimeKey.SUNRISE -> 0 // الشروق ليست صلاة ولا أذان فيها
    }

    /**
     * صوت الأذان الفعلي لصلاة معينة — الخريطة الخاصة إن كان الوضع
     * «لكل صلاة» وإن غاب مفتاحها فصوت الكل (سقوطٌ آمن دائماً).
     */
    fun adhanVoiceFor(key: PrayerTimeKey): String {
        if (!perPrayerVoices) return adhanVoice
        return perPrayerAdhanVoices[key.name] ?: adhanVoice
    }

    /** صوت الإقامة الفعلي لصلاة معينة — بنفس عقد صوت الأذان */
    fun iqamahVoiceFor(key: PrayerTimeKey): String {
        if (!perPrayerVoices) return iqamahVoice
        return perPrayerIqamahVoices[key.name] ?: iqamahVoice
    }

    /** مسار الصوت المخصص الفعلي لأذان صلاة معينة — للـ «custom» فقط */
    fun adhanCustomPathFor(key: PrayerTimeKey): String =
        if (adhanVoiceFor(key) == "custom") customAdhanPath else ""

    /** مسار الصوت المخصص الفعلي لإقامة صلاة معينة — للـ «custom» فقط */
    fun iqamahCustomPathFor(key: PrayerTimeKey): String =
        if (iqamahVoiceFor(key) == "custom") customIqamahPath else ""

    /** قاعدة التنبيه الفعلية لصلاة معينة — لا شيء إلا مع المفتاح الرئيسي */
    fun reminderFor(key: PrayerTimeKey): PrayerReminder.Rule? {
        if (!reminderEnabled) return null
        return reminders[key.name]
    }

    /**
     * **v2.5.0 — بطاقة صلاة الجمعة** (بلاغ المالك): قاعدة الجمعة تُخزَّن
     * بمفتاحٍ خاصٍّ [FRIDAY_REMINDER_RULE_KEY] في خريطة التنبيهات ذاتها، ويوم
     * الجمعة تستخدم إعدادات الجمعة **بدلاً من تنبيه الظهر** إن وُجدت
     * (وإن غابت يعود تنبيه الظهر كالعادية)، وبقية الأيام الظهر كالعادة
     * — والوقت الرئيسي يظل يعرض «الجمعة» كما هو.
     */
    fun reminderFor(key: PrayerTimeKey, isFriday: Boolean): PrayerReminder.Rule? {
        if (!reminderEnabled) return null
        if (isFriday && key == PrayerTimeKey.DHUHR) {
            reminders[FRIDAY_REMINDER_RULE_KEY]?.let { return it }
        }
        return reminders[key.name]
    }

    /** قاعدة تنبيه الجمعة من الخريطة ذاتها */
    fun fridayReminder(): PrayerReminder.Rule? {
        if (!reminderEnabled) return null
        return reminders[FRIDAY_REMINDER_RULE_KEY]
    }

    /**
     * مفتاح الاهتزاز الفعلي للوضع الحالي — بلاغ v1.71: «كل صوت قابل
     * لتفعيل الميزه او ايقافها» — التنبيه ثم الإقامة ثم الأذان كلٌّ بمفتاحه.
     */
    fun vibrateFor(isReminder: Boolean, isIqamah: Boolean): Boolean = when {
        isReminder -> reminderVibrate
        isIqamah -> iqamahVibrate
        else -> adhanVibrate
    }
}

/** ذاكرة نظام التحديثات — متى فُحص آخر مرة وماذا أُشعر عنه ومتى واستُبعد */
data class UpdatePrefs(
    val lastCheckAt: Long = 0L,
    val notifiedVersion: String? = null,
    /** آخر وقت نُشر فيه إشعار فعلي — عصا سياسة التكرار (alpha37) */
    val lastNotifiedAt: Long = 0L,
    val dismissedVersion: String? = null,
    /**
     * **التحديث التلقائي** (v1.89 بلاغ المالك: «اضف في قسم التحديثات
     * ميزه التحديث التلقائى») — مفعّلٌ افتراضياً: كل فحصٍ تلقائي يجد
     * نسخةً جديدة ينزلها صامتاً وينبّه «جاهز للتثبيت» بلا فتح المثبّت
     * فوق المستخدم فجأة.
     */
    val autoUpdateEnabled: Boolean = true,
    /**
     * شبكة التنزيل التلقائي — **v1.102 بلاغ المالك: «اجعل التحديث التلقائي
     * يعمل في الخلفيه طالما في اتصال انترنت» — الافتراضي أي شبكةٍ لا واي
     * فاي فقط**: true = شبكات غير محسوبة فقط، false = حتى بيانات المحمول.
     */
    val autoUpdateWifiOnly: Boolean = false,
)

/**
 * إعدادات التطبيق — DataStore (الخليفة الحديث لـ SharedPreferences).
 * القيم الافتراضية: القاهرة (نفس المرجع) — أول تحديد موقع يستبدلها.
 * accentId معرّف لون التطبيق (ui.theme.AccentPalette) — زمردي افتراضياً.
 * primaryId معرّف **اللون الأساسي** (alpha32) — فارغ = يتبع لون التطبيق
 * الحالي (وهذا هو الافتراضي بأمر المالك: «طبعا الافتراضي هو الحالي»)،
 * وقيمته من AccentPalette نفسها فالقائمتان نفسا بقائمة العشرين.
 */
data class NoorSettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val method: CalculationMethod = CalculationMethod.EGYPT,
    val isHanafi: Boolean = false,
    val city: String = "القاهرة، مصر",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    /** هل حدد المستخدم موقعه بنفسه ولو مرة (لعرض زر التحديد كإجراء أول) */
    val locationResolved: Boolean = false,
    /** لون التطبيق (مُعرّف من AccentPalette) — تغييره من الإعدادات (alpha18) */
    val accentId: String = "emerald",
    /** اللون الأساسي (alpha32) — فارغ = يتبع لون التطبيق الحالي */
    val primaryId: String = "",
    /** آخر صفحة مصحف (alpha49) — القارئ يفتح مكمنه الذي تركه، الافتراضي الفاتحة */
    val mushafPage: Int = 1,
    /** العلامة المرجعية للمصحف — صفر سورة يعني لا علامة (alpha51) */
    val mushafBookmarkSura: Int = 0,
    val mushafBookmarkAyah: Int = 0,
    val mushafBookmarkPage: Int = 1,
    /** آيات الحفظ الميسر — مجموعة «سورة:آية» المعلَّمة محفوظة (alpha53) */
    val mushafHifz: Set<String> = emptySet(),
    /** **تنبيهات التقويم** (البند ١-هـ 2027-01-02): تنبيهات الأيام المضبوطة من التقويم — قبل/بعد الأذان أو وقت محدد */
    val calendarAlerts: List<com.sawan4art.noor.domain.calendar.CalendarAlert> = emptyList(),
    /**
     * الشيخ المختار لتلاوة المصحف (alpha54) — معرّف من [com.sawan4art.noor.domain.mushaf.QuranReciters]،
     * والافتراضي العفاسي (كان هو المصدر الوحيد قبل قسم أصوات الشيخ).
     */
    val quranReciter: String = com.sawan4art.noor.domain.mushaf.QuranReciters.DEFAULT_ID,
    /** خطبة الجمعة — العنوان المكتوب (alpha54) */
    val khutbahTitle: String = "",
    /** خطبة الجمعة — نصها المكتوب (alpha54) */
    val khutbahText: String = "",
    /** خطبة الجمعة — أسماء ملفات الصور المرفقة (alpha54) */
    val khutbahImages: List<String> = emptyList(),
    /**
     * **قوالب المقدمة** — أمر المالك 2026-12-26: «بدلاً من مقدمة واحدة
     * وخاتمة واحدة شاشة إدارة قوالب المقدمة وإدارة قوالب الخاتمة» —
     * قائمةٌ يضيفها الإمام بنفسه (اسم + نص + وصف اختياري) مع ترتيبٍ
     * وتحديدٍ لافتراضي، والهجرة من القالب الفردي القديم قالباً
     * افتراضياً أولًا حتى لا يضيع تعديلُ المالك السابق.
     */
    val khutbahIntroTemplates: List<KhutbahTemplate> = emptyList(),
    /** **قوالب الخاتمة** — بنفس مبدأ قوالب المقدمة */
    val khutbahConclusionTemplates: List<KhutbahTemplate> = emptyList(),
    /**
     * **الخطب المحفوظة** — أمر المالك 2026-12-29 البند ٦: «استبدل قسم
     * «قوالب هياكل الخطبة» بالكامل بقسم «الخطب المحفوظة»: حفظ أكثر من
     * خطبةٍ كلٌّ منها بعنوانها وتاريخها، وقائمةٌ للاختيار بينها، وفتح
     * أي خطبةٍ للتعديل/العرض/الحذف، وتحديد خطبةٍ لتكون خطبة الجمعة
     * القادمة» — والتحديد ينسخ محتواها إلى خطبة اليوم ذرّيًّا
     * (شاهد [SettingsRepository.selectKhutbahSavedSermon]).
     */
    val khutbahSavedSermons: List<KhutbahSavedSermon> = emptyList(),
    /**
     * زر خطبة الجمعة في الرئيسية مفعّل؟ (alpha56) — قسم «خطبة الجمعة»
     * في الإعدادات: من أراد إخفاء الزر عن الرئيسية يطفئه من هنا.
     */
    val khutbahButtonEnabled: Boolean = true,
    /** شاشة الترحيب اكتملت؟ — تظهر أول فتحٍ فقط (alpha56) */
    val onboardingDone: Boolean = false,
    /**
     * آخر نسخةٍ رآها المستخدم في حوار «ما الجديد» — v1.93 (بلاغ
     * المالك: «اذا اضفنا ميزه جديده تعرض فقط الميزه الجديده عند
     * التحديث مره واحده فقط») — حوارٌ يظهر بعد التحديث مرةً واحدةً
     * بميزات النسخة الجديدة فقط، وأول تثبيتٍ يراه عبر الشاشة
     * الترحيبية الكاملة فلا يتكرر عليه.
     */
    val whatsNewSeen: Int = 0,
    /**
     * **إشعار التشغيل السريع** (بلاغ المالك 2026-11-11: «عايز يكون
     * للتطبيق ايقونه في شريط الاشعارات لتشغيل سريع للتطبيق») — إشعارٌ
     * دائمٌ هادئٌ ضغطةٌ عليه تفتح التطبيق، مفعّلٌ افتراضياً بأمر المالك.
     */
    val quickNotification: Boolean = true,
    /**
     * **طبعة التفسير الافتراضية** — قسم «التفاسير» (بلاغ المالك v1.81:
     * «اضف التفاسير التاليه … مع ابقاء التفسير الميسر مع امكانيه تغيير
     * طبعه التفسير من الاعدادات») — معرّفٌ من TafsirEditions والميسر
     * المضمّن افتراضيّاً، والصياغة تتحرى بمفتاحٍ قديمٍ فتعود للميسر.
     */
    val tafsirEdition: String = "ar.muyassar",
    /**
     * **بلاطة الإعدادات السريعة** — v1.82 (بلاغ المالك: «عايز فصل
     * بين تشغيل بلاطه الاعدادات السريعه و بين الاشعار الثابت بحيث
     * اقدر افعل ميزه واحده بين الاثنين او كلاهما مع بعض») — مفتاحٌ
     * مستقلٌّ تماماً عن [quickNotification]: البلاطة في شبكة الشريط
     * بعد السحب، وكلٌّ منهما يعمل لوحده أو معاً.
     */
    val quickTile: Boolean = true,
    /**
     * **تحديد الموقع تلقائياً في الخلفية** (بلاغ المالك 2026-11-11:
     * «زر تحديد الموقع تلقائى اذا تم تفعيله سيتم كل مره فيها فتح
     * الموقع و يوجد اتصال انترنت في الهاتف سواء فتحت التطبيق ام لا
     * سيتم البحث عن الموقع لتحديد الاوقات بدقه… يعني التطبيق لازم
     * يشتغل في الخلفيه») — عملٌ دوريٌّ بقيود الشبكة يحدّث الموقع
     * والمواقيت بلا فتحٍ للتطبيق، مطفأٌ افتراضياً.
     */
    val autoLocation: Boolean = false,
    /**
     * **تذكير الصلاة على النبي ﷺ** — v1.86 (بلاغ المالك: «في قسم عام
     * هنظيف زر تفعيل تذكير الصلاه على النبي الزر ده هيصدر صوت صلي على
     * محمد المشهور و عند تفعيل الزر يمكن للمستخدم كتابه اي وقت مثلا
     * كل ساعه يتم اصدار الصوت و هكذا حريه المستخدم في تغيير الفاصل
     * الزمني») — حين تفعيله يُصدَر صوت الصلاة على النبي كل فاصلٍ
     * زمنيٍّ يحدده المستخدم بالدقائق (٦٠ = كل ساعة) ولو التطبيق مغلق.
     */
    val prophetReminderEnabled: Boolean = false,
    /** الفاصل الزمني بين كل صدورٍ للصوت بالدقائق — محصورٌ ١..١٤٤٠ */
    val prophetReminderMinutes: Int = 60,
    /**
     * **موعد الدقة القادمة للتذكير بالمللي** — v1.87 درسٌ من بلاغ
     * «الصوت لا يعمل»: كل rescheduleٍ كان يصفّر العدّاد إلى «الآن +
     * الفاصل» فيُدفع المنبهُ للأمام بلا نهايةٍ ما دام المستخدم يفتح
     * التطبيق — فصار الموعدُ محفوظاً هنا: موجودٌ في المستقبل يُبقى
     * كما هو مهما تكرر الجدولة، وانقضى أو غاب يُحسب من جديد.
     */
    val prophetNextAt: Long = 0,
    /**
     * **ساعات النوم للتذكير** (v1.92 — بلاغ المالك: «ميزه في التذكير
     * بالصلاه على النبي باختيار اوقات معينه من الساعه ١٢ م الى الساعه ٧ص
     * مثلا يكون هذا الوقت الصلاه على النبي غير مفعل … وقت ايقاف مؤقت و
     * وقت ايقاف الوقت المؤقت … قابله للتفعيل و للايقاف») — داخل النافذة
     * لا صوتَ للتذكير (والسلسلة تعيد نفسها كالعادة)، والنافذة تعبر من
     * منتصف الليل (البدء أكبر من النهاية يعني عبورَ الليل).
     */
    val prophetQuietEnabled: Boolean = false,
    /** دقيقة من منتصف الليل — الافتراضي ١٢ ليلاً (صفر) */
    val prophetQuietStartMin: Int = 0,
    /** دقيقة من منتصف الليل — الافتراضي ٧ صباحاً (٤٢٠) */
    val prophetQuietEndMin: Int = 420,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val METHOD = stringPreferencesKey("calc_method")
        val HANAFI = booleanPreferencesKey("asr_hanafi")
        val CITY = stringPreferencesKey("city")
        val LAT = doublePreferencesKey("latitude")
        val LNG = doublePreferencesKey("longitude")
        val LOCATION_RESOLVED = booleanPreferencesKey("location_resolved")
        val ACCENT = stringPreferencesKey("accent_color")
        val PRIMARY = stringPreferencesKey("primary_color")
        val MUSHAF_PAGE = intPreferencesKey("mushaf_page")
        val MUSHAF_BOOKMARK_SURA = intPreferencesKey("mushaf_bookmark_sura")
        val MUSHAF_BOOKMARK_AYAH = intPreferencesKey("mushaf_bookmark_ayah")
        val MUSHAF_BOOKMARK_PAGE = intPreferencesKey("mushaf_bookmark_page")
        val MUSHAF_HIFZ = stringSetPreferencesKey("mushaf_hifz_set")
        // **تنبيهات التقويم** (البند ١-هـ): صفوف JSON كما الخطب المحفوظة
        val CALENDAR_ALERTS = stringPreferencesKey("calendar_alerts")
        // أصوات الشيخ وخطبة الجمعة (alpha54)
        val QURAN_RECITER = stringPreferencesKey("quran_reciter")
        val KHUTBAH_TITLE = stringPreferencesKey("khutbah_title")
        val KHUTBAH_TEXT = stringPreferencesKey("khutbah_text")
        val KHUTBAH_IMAGES = stringPreferencesKey("khutbah_images")
        // المقدمة والخاتمة الجاهزتان الفرديتان القديمتان — مصدر الهجرة فقط (أمر المالك 2026-12-26)
        val KHUTBAH_INTRO_TEMPLATE = stringPreferencesKey("khutbah_intro_template")
        val KHUTBAH_CONCLUSION_TEMPLATE = stringPreferencesKey("khutbah_conclusion_template")
        // **نظام قوالب الخطبة** (أمر المالك 2026-12-26): صفوف JSON —
        // قوالب المقدمة والخاتمة، والخطب المحفوظة (أمر 2026-12-29)
        val KHUTBAH_INTRO_TEMPLATES = stringPreferencesKey("khutbah_intro_templates")
        val KHUTBAH_CONCLUSION_TEMPLATES = stringPreferencesKey("khutbah_conclusion_templates")
        val KHUTBAH_SAVED_SERMONS = stringPreferencesKey("khutbah_saved_sermons")
        // زر خطبة الجمعة وشاشة الترحيب (alpha56)
        val KHUTBAH_BUTTON_ENABLED = booleanPreferencesKey("khutbah_button_enabled")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val WHATS_NEW_SEEN = intPreferencesKey("whats_new_seen")
        // إشعار التشغيل السريع والتحديد التلقائي في الخلفية (بلاغ 2026-11-11)
        val QUICK_NOTIFICATION = booleanPreferencesKey("quick_notification")
        // طبعة التفسير الافتراضية (v1.81 — قسم التفاسير)
        val TAFSIR_EDITION = stringPreferencesKey("tafsir_edition")
        // بلاطة الإعدادات السريعة — مفتاحٌ مستقلٌّ عن الإشعار (v1.82)
        val QUICK_TILE = booleanPreferencesKey("quick_tile")
        val AUTO_LOCATION = booleanPreferencesKey("auto_location")
        val PROPHET_REMINDER_ENABLED = booleanPreferencesKey("prophet_reminder_enabled")
        val PROPHET_REMINDER_MINUTES = intPreferencesKey("prophet_reminder_minutes")
        val PROPHET_NEXT_AT = longPreferencesKey("prophet_next_at")
        val PROPHET_QUIET_ENABLED = booleanPreferencesKey("prophet_quiet_enabled")
        val PROPHET_QUIET_START_MIN = intPreferencesKey("prophet_quiet_start_min")
        val PROPHET_QUIET_END_MIN = intPreferencesKey("prophet_quiet_end_min")
        val UPDATE_LAST_CHECK = longPreferencesKey("update_last_check_at")
        val UPDATE_NOTIFIED = stringPreferencesKey("update_notified_tag")
        val UPDATE_NOTIFIED_AT = longPreferencesKey("update_notified_at")
        val UPDATE_DISMISSED = stringPreferencesKey("update_dismissed_version")
        // v1.89 — التحديث التلقائي وشبكته
        val UPDATE_AUTO_ENABLED = booleanPreferencesKey("update_auto_enabled")
        val UPDATE_AUTO_WIFI_ONLY = booleanPreferencesKey("update_auto_wifi_only")
        val HADITH_FAVORITES = stringPreferencesKey("hadith_favorites")
        // v2.5.3 — تاريخ البحث في مكتبة الأحداث (DataStore محلياً فقط)
        val HADITH_SEARCH_HISTORY = stringPreferencesKey("hadith_search_history")
        // الأذان والإقامة
        val ADHAN_ENABLED = booleanPreferencesKey("adhan_enabled")
        val ADHAN_VOICE = stringPreferencesKey("adhan_voice")
        val IQAMAH_ENABLED = booleanPreferencesKey("iqamah_enabled")
        /** مفتاح النسخ القديم (فاصل عام واحد) — يُورَّث لكل الصلوات إن لم تُحدَّد */
        val IQAMAH_OFFSET = intPreferencesKey("iqamah_offset_minutes")
        /** مفاتيح الفاصل لكل صلاة على حدة (تحديث المالك 2026-11-06) */
        val GAP_FAJR = intPreferencesKey("gap_fajr_minutes")
        val GAP_DHUHR = intPreferencesKey("gap_dhuhr_minutes")
        val GAP_ASR = intPreferencesKey("gap_asr_minutes")
        val GAP_MAGHRIB = intPreferencesKey("gap_maghrib_minutes")
        val GAP_ISHA = intPreferencesKey("gap_isha_minutes")
        val IQAMAH_VOICE = stringPreferencesKey("iqamah_voice")
        val FRIDAY_DOUBLE = booleanPreferencesKey("friday_double_adhan")
        val FRIDAY_ADHAN_GAP = intPreferencesKey("friday_adhan_gap_minutes")
        val FRIDAY_IQAMAH_GAP = intPreferencesKey("friday_iqamah_gap_minutes")
        val MUTE_ENABLED = booleanPreferencesKey("adhan_mute_enabled")
        val MUTE_WITHOUT_ADHAN = booleanPreferencesKey("adhan_mute_without_adhan")
        // v2.3.0 — مفاتيح التذكير بسنن الصلاة (اختياري)
        val SUNAN_PRE_ENABLED = booleanPreferencesKey("sunan_pre_enabled")
        val SUNAN_POST_ENABLED = booleanPreferencesKey("sunan_post_enabled")
        val SUNAN_POST_MINUTES = intPreferencesKey("sunan_post_minutes")
        val MUTE_MINUTES = intPreferencesKey("adhan_mute_minutes")
        val MUTE_CANCEL_ON_UNLOCK = booleanPreferencesKey("adhan_mute_cancel_on_unlock")
        // مدة كتم الجمعة بعد الأذان الأول (v1.82 — افتراضي ٩٠ د حتى ٣ ساعات)
        val FRIDAY_MUTE_MINUTES = intPreferencesKey("friday_mute_minutes")
        val CUSTOM_ADHAN_PATH = stringPreferencesKey("custom_adhan_path")
        val CUSTOM_ADHAN_NAME = stringPreferencesKey("custom_adhan_name")
        val CUSTOM_IQAMAH_PATH = stringPreferencesKey("custom_iqamah_path")
        val CUSTOM_IQAMAH_NAME = stringPreferencesKey("custom_iqamah_name")
        // صوت لكل صلاة على حدة + التنبيه قبل/بعد الأذان (alpha61)
        val PER_PRAYER_VOICES = booleanPreferencesKey("adhan_per_prayer_voices")
        val PER_PRAYER_ADHAN = stringPreferencesKey("adhan_per_prayer_adhan")
        val PER_PRAYER_IQAMAH = stringPreferencesKey("adhan_per_prayer_iqamah")
        val REMINDER_ENABLED = booleanPreferencesKey("adhan_reminder_enabled")
        // اهتزاز أثناء الرنين — لكل صوتٍ مفتاحه (بلاغ v1.71)
        val ADHAN_VIBRATE = booleanPreferencesKey("adhan_vibrate")
        val IQAMAH_VIBRATE = booleanPreferencesKey("iqamah_vibrate")
        val REMINDER_VIBRATE = booleanPreferencesKey("reminder_vibrate")
        val PRAYER_REMINDERS = stringPreferencesKey("adhan_prayer_reminders")
        // طلب الصلاحيات — آخر نسخة طُلبت عندها السلسلة كاملة
        val PERMISSIONS_ASKED_VERSION = intPreferencesKey("permissions_asked_version")
        val PERMISSION_GATE_JSON = stringPreferencesKey("permission_gate_json")
    }

    /**
     * قراءة فاصل صلاة من مخزن مع وراثة المفتاح القديم العام — لو لم
     * تُحدَّد الصلاة قط فقيمة المفتاح القديم (إن وُجدت) تحكم، وإلا الافتراضي.
     */
    private fun readGap(
        p: androidx.datastore.preferences.core.Preferences,
        key: androidx.datastore.preferences.core.Preferences.Key<Int>,
        fallback: Int,
    ): Int {
        p[key]?.let { return AdhanGaps.clampGap(it) }
        p[Keys.IQAMAH_OFFSET]?.let { return AdhanGaps.clampGap(it) }
        return fallback
    }

    val settings: Flow<NoorSettingsState> = context.noorDataStore.data.map { p ->
        NoorSettingsState(
            themeMode = p[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            method = CalculationMethod.fromId(p[Keys.METHOD]),
            isHanafi = p[Keys.HANAFI] ?: false,
            city = p[Keys.CITY] ?: "القاهرة، مصر",
            latitude = p[Keys.LAT] ?: 30.0444,
            longitude = p[Keys.LNG] ?: 31.2357,
            locationResolved = p[Keys.LOCATION_RESOLVED] ?: false,
            accentId = p[Keys.ACCENT] ?: "emerald",
            primaryId = p[Keys.PRIMARY] ?: "",
            mushafPage = MushafPages.clampPage(p[Keys.MUSHAF_PAGE] ?: 1),
            mushafBookmarkSura = p[Keys.MUSHAF_BOOKMARK_SURA] ?: 0,
            mushafBookmarkAyah = p[Keys.MUSHAF_BOOKMARK_AYAH] ?: 0,
            mushafBookmarkPage = MushafPages.clampPage(p[Keys.MUSHAF_BOOKMARK_PAGE] ?: 1),
            mushafHifz = p[Keys.MUSHAF_HIFZ] ?: emptySet(),
            calendarAlerts = com.sawan4art.noor.domain.calendar.CalendarAlerts.load(
                p[Keys.CALENDAR_ALERTS],
            ),
            quranReciter = p[Keys.QURAN_RECITER]
                ?: com.sawan4art.noor.domain.mushaf.QuranReciters.DEFAULT_ID,
            khutbahTitle = p[Keys.KHUTBAH_TITLE] ?: "",
            khutbahText = p[Keys.KHUTBAH_TEXT] ?: "",
            khutbahImages = p[Keys.KHUTBAH_IMAGES]
                ?.split(',')?.filter { it.isNotBlank() } ?: emptyList(),
            khutbahIntroTemplates = KhutbahTemplates.loadIntroTemplates(
                p[Keys.KHUTBAH_INTRO_TEMPLATES],
                p[Keys.KHUTBAH_INTRO_TEMPLATE],
            ),
            khutbahConclusionTemplates = KhutbahTemplates.loadConclusionTemplates(
                p[Keys.KHUTBAH_CONCLUSION_TEMPLATES],
                p[Keys.KHUTBAH_CONCLUSION_TEMPLATE],
            ),
            khutbahSavedSermons = KhutbahSavedSermons.load(
                p[Keys.KHUTBAH_SAVED_SERMONS],
            ),
            khutbahButtonEnabled = p[Keys.KHUTBAH_BUTTON_ENABLED] ?: true,
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            whatsNewSeen = p[Keys.WHATS_NEW_SEEN] ?: 0,
            quickNotification = p[Keys.QUICK_NOTIFICATION] ?: true,
            tafsirEdition = p[Keys.TAFSIR_EDITION] ?: "ar.muyassar",
            quickTile = p[Keys.QUICK_TILE] ?: true,
            autoLocation = p[Keys.AUTO_LOCATION] ?: false,
            prophetReminderEnabled = p[Keys.PROPHET_REMINDER_ENABLED] ?: false,
            prophetReminderMinutes = (p[Keys.PROPHET_REMINDER_MINUTES] ?: 60)
                .coerceIn(1, 1440),
            prophetNextAt = p[Keys.PROPHET_NEXT_AT] ?: 0L,
            prophetQuietEnabled = p[Keys.PROPHET_QUIET_ENABLED] ?: false,
            prophetQuietStartMin = (p[Keys.PROPHET_QUIET_START_MIN] ?: 0).coerceIn(0, 1439),
            prophetQuietEndMin = (p[Keys.PROPHET_QUIET_END_MIN] ?: 420).coerceIn(1, 1440),
        )
    }

    /**
     * تفضيلات الأذان والإقامة — أي تغيير يعيد جدولة منبهات الأذان.
     * القيم المقروءة تُحصر دائماً في حدود خانة الكتابة (١..١٢٠ دقيقة)
     * فلا تعود قيمة من نسخة سابقة خارج الحدود المسموحة، وفواصل الصلوات
     * لكل صلاة على حدة مع وراثة المفتاح العام القديم إن لم تُحدَّد.
     */
    val adhanPrefs: Flow<AdhanPrefs> = context.noorDataStore.data.map { p ->
        AdhanPrefs(
            enabled = p[Keys.ADHAN_ENABLED] ?: true,
            adhanVoice = p[Keys.ADHAN_VOICE] ?: "main",
            iqamahEnabled = p[Keys.IQAMAH_ENABLED] ?: false,
            gapFajrMinutes = readGap(p, Keys.GAP_FAJR, AdhanGaps.DEFAULT_FAJR_GAP_MINUTES),
            gapDhuhrMinutes = readGap(p, Keys.GAP_DHUHR, AdhanGaps.DEFAULT_PRAYER_GAP_MINUTES),
            gapAsrMinutes = readGap(p, Keys.GAP_ASR, AdhanGaps.DEFAULT_PRAYER_GAP_MINUTES),
            gapMaghribMinutes = readGap(p, Keys.GAP_MAGHRIB, AdhanGaps.DEFAULT_PRAYER_GAP_MINUTES),
            gapIshaMinutes = readGap(p, Keys.GAP_ISHA, AdhanGaps.DEFAULT_PRAYER_GAP_MINUTES),
            iqamahVoice = p[Keys.IQAMAH_VOICE] ?: "makkah",
            fridayDouble = p[Keys.FRIDAY_DOUBLE] ?: true,
            fridayAdhanGapMinutes = AdhanGaps.clampGap(
                p[Keys.FRIDAY_ADHAN_GAP] ?: AdhanGaps.DEFAULT_FRIDAY_ADHAN_GAP_MINUTES,
            ),
            fridayIqamahGapMinutes = AdhanGaps.clampGap(
                p[Keys.FRIDAY_IQAMAH_GAP] ?: AdhanGaps.DEFAULT_FRIDAY_IQAMAH_GAP_MINUTES,
            ),
            muteEnabled = p[Keys.MUTE_ENABLED] ?: false,
            muteWithoutAdhan = p[Keys.MUTE_WITHOUT_ADHAN] ?: false,
            sunanPreEnabled = p[Keys.SUNAN_PRE_ENABLED] ?: false,
            sunanPostEnabled = p[Keys.SUNAN_POST_ENABLED] ?: false,
            sunanPostMinutes = AdhanGaps.clampGap(p[Keys.SUNAN_POST_MINUTES] ?: 10),
            muteMinutes = AdhanGaps.clampGap(p[Keys.MUTE_MINUTES] ?: 10),
            fridayMuteMinutes = AdhanGaps.clampFridayMute(p[Keys.FRIDAY_MUTE_MINUTES] ?: AdhanGaps.DEFAULT_FRIDAY_MUTE_MINUTES),
            muteCancelOnUnlock = p[Keys.MUTE_CANCEL_ON_UNLOCK] ?: true,
            customAdhanPath = p[Keys.CUSTOM_ADHAN_PATH] ?: "",
            customAdhanName = p[Keys.CUSTOM_ADHAN_NAME] ?: "",
            customIqamahPath = p[Keys.CUSTOM_IQAMAH_PATH] ?: "",
            customIqamahName = p[Keys.CUSTOM_IQAMAH_NAME] ?: "",
            perPrayerVoices = p[Keys.PER_PRAYER_VOICES] ?: false,
            perPrayerAdhanVoices = PrayerVoiceMaps.parse(p[Keys.PER_PRAYER_ADHAN]),
            perPrayerIqamahVoices = PrayerVoiceMaps.parse(p[Keys.PER_PRAYER_IQAMAH]),
            reminderEnabled = p[Keys.REMINDER_ENABLED] ?: false,
            reminders = PrayerReminder.parseRules(p[Keys.PRAYER_REMINDERS]),
            adhanVibrate = p[Keys.ADHAN_VIBRATE] ?: true,
            iqamahVibrate = p[Keys.IQAMAH_VIBRATE] ?: true,
            reminderVibrate = p[Keys.REMINDER_VIBRATE] ?: true,
        )
    }

    /** قراءة فورية واحدة للتفضيلات — للمجدول والمستقبلات خارج دورة الواجهة */
    suspend fun adhanPrefsOnce(): AdhanPrefs = adhanPrefs.first()

    /** قراءة فورية واحدة للإعدادات العامة — للمجدول */
    suspend fun settingsOnce(): NoorSettingsState = settings.first()

    suspend fun setAdhanEnabled(on: Boolean) {
        context.noorDataStore.edit { it[Keys.ADHAN_ENABLED] = on }
    }

    /** اهتزاز أثناء رنين الأذان — بلاغ المالك v1.71: «كل صوت قابل لتفعيل الميزه او ايقافها» */
    suspend fun setAdhanVibrate(on: Boolean) {
        context.noorDataStore.edit { it[Keys.ADHAN_VIBRATE] = on }
    }

    /** اهتزاز أثناء رنين الإقامة */
    suspend fun setIqamahVibrate(on: Boolean) {
        context.noorDataStore.edit { it[Keys.IQAMAH_VIBRATE] = on }
    }

    /** اهتزاز أثناء رنين التنبيه */
    suspend fun setReminderVibrate(on: Boolean) {
        context.noorDataStore.edit { it[Keys.REMINDER_VIBRATE] = on }
    }

    suspend fun setAdhanVoice(id: String) {
        context.noorDataStore.edit { it[Keys.ADHAN_VOICE] = id }
    }

    suspend fun setIqamahEnabled(on: Boolean) {
        context.noorDataStore.edit { it[Keys.IQAMAH_ENABLED] = on }
    }

    /** فاصل الأذان←الإقامة لصلاة بعينها — خانة كتابة تُحصر في ١..١٢٠ عند الحفظ */
    suspend fun setPrayerGapMinutes(key: PrayerTimeKey, minutes: Int) {
        context.noorDataStore.edit {
            when (key) {
                PrayerTimeKey.FAJR -> it[Keys.GAP_FAJR] = AdhanGaps.clampGap(minutes)
                PrayerTimeKey.DHUHR -> it[Keys.GAP_DHUHR] = AdhanGaps.clampGap(minutes)
                PrayerTimeKey.ASR -> it[Keys.GAP_ASR] = AdhanGaps.clampGap(minutes)
                PrayerTimeKey.MAGHRIB -> it[Keys.GAP_MAGHRIB] = AdhanGaps.clampGap(minutes)
                PrayerTimeKey.ISHA -> it[Keys.GAP_ISHA] = AdhanGaps.clampGap(minutes)
                PrayerTimeKey.SUNRISE -> Unit // الشروق بلا أذان ولا إقامة
            }
        }
    }

    suspend fun setIqamahVoice(id: String) {
        context.noorDataStore.edit { it[Keys.IQAMAH_VOICE] = id }
    }

    suspend fun setFridayDouble(on: Boolean) {
        context.noorDataStore.edit { it[Keys.FRIDAY_DOUBLE] = on }
    }

    /** فاصل الجمعة (الأذان الأول ← الثاني) — يُحصر داخل ١..١٢٠ دقيقة عند الحفظ */
    suspend fun setFridayAdhanGapMinutes(minutes: Int) {
        context.noorDataStore.edit {
            it[Keys.FRIDAY_ADHAN_GAP] = AdhanGaps.clampGap(minutes)
        }
    }

    /** فاصل جمعة (الأذان الثاني ← الإقامة) — يُحصر داخل ١..١٢٠ دقيقة عند الحفظ */
    suspend fun setFridayIqamahGapMinutes(minutes: Int) {
        context.noorDataStore.edit {
            it[Keys.FRIDAY_IQAMAH_GAP] = AdhanGaps.clampGap(minutes)
        }
    }

    suspend fun setMuteEnabled(on: Boolean) {
        context.noorDataStore.edit { it[Keys.MUTE_ENABLED] = on }
    }

    /** مُدة الكتم بعد الإقامة — خانة كتابة تُحصر في ١..١٢٠ دقيقة عند الحفظ */
    suspend fun setMuteMinutes(minutes: Int) {
        context.noorDataStore.edit { it[Keys.MUTE_MINUTES] = AdhanGaps.clampGap(minutes) }
    }

    /** مُدة كتم الجمعة بعد الأذان الأول — تُحصر في ١..١٨٠ دقيقة (v1.82) */
    suspend fun setFridayMuteMinutes(minutes: Int) {
        context.noorDataStore.edit { it[Keys.FRIDAY_MUTE_MINUTES] = AdhanGaps.clampFridayMute(minutes) }
    }

    /** إلغاء الكتم عند فتح قفل الشاشة — اختيار جانبي مع تفعيل الكتم */
    suspend fun setMuteCancelOnUnlock(on: Boolean) {
        context.noorDataStore.edit { it[Keys.MUTE_CANCEL_ON_UNLOCK] = on }
    }

    /**
     * صوت لكل صلاة على حدة أو للكل (alpha61) — الإطفاء يُبقي الخريطتين
     * محفوظتين كي يعود التفعيل بما اختاره المستخدم من قبل.
     */
    suspend fun setPerPrayerVoices(on: Boolean) {
        context.noorDataStore.edit { it[Keys.PER_PRAYER_VOICES] = on }
    }

    /** صوت أذان صلاة بعينها — معرفٌ فارغ يمسح اختيارها فيعود لصوت الكل */
    suspend fun setPrayerAdhanVoice(key: PrayerTimeKey, voiceId: String) {
        context.noorDataStore.edit {
            val map = PrayerVoiceMaps.parse(it[Keys.PER_PRAYER_ADHAN]).toMutableMap()
            if (voiceId.isBlank()) map.remove(key.name) else map[key.name] = voiceId
            it[Keys.PER_PRAYER_ADHAN] = PrayerVoiceMaps.format(map)
        }
    }

    /** صوت إقامة صلاة بعينها — بنفس عقد صوت الأذان */
    suspend fun setPrayerIqamahVoice(key: PrayerTimeKey, voiceId: String) {
        context.noorDataStore.edit {
            val map = PrayerVoiceMaps.parse(it[Keys.PER_PRAYER_IQAMAH]).toMutableMap()
            if (voiceId.isBlank()) map.remove(key.name) else map[key.name] = voiceId
            it[Keys.PER_PRAYER_IQAMAH] = PrayerVoiceMaps.format(map)
        }
    }

    /** المفتاح الرئيسي للتنبيه قبل/بعد الأذان — إطفاؤه يلغي كل المنبهات */
    suspend fun setReminderEnabled(on: Boolean) {
        context.noorDataStore.edit { it[Keys.REMINDER_ENABLED] = on }
    }

    /** قاعدة تنبيه صلاة بعينها — null يعني بلا تنبيهٍ لها */
    suspend fun setPrayerReminder(key: PrayerTimeKey, rule: PrayerReminder.Rule?) {
        context.noorDataStore.edit {
            val map = PrayerReminder.parseRules(it[Keys.PRAYER_REMINDERS]).toMutableMap()
            if (rule == null || rule.mode == PrayerReminder.Mode.OFF) {
                map.remove(key.name)
            } else {
                map[key.name] = rule.copy(minutes = PrayerReminder.clampMinutes(rule.minutes))
            }
            it[Keys.PRAYER_REMINDERS] = PrayerReminder.formatRules(map)
        }
    }

    /**
     * **v2.5.0 — بطاقة صلاة الجمعة**: قاعدة تنبيه الجمعة — يوم الجمعة
     * تحلّ مكان تنبيه الظهر إن وُجدت، وبقية الأيام لا تأثير لها.
     */
    suspend fun setFridayReminder(rule: PrayerReminder.Rule?) {
        context.noorDataStore.edit {
            val map = PrayerReminder.parseRules(it[Keys.PRAYER_REMINDERS]).toMutableMap()
            if (rule == null || rule.mode == PrayerReminder.Mode.OFF) {
                map.remove(FRIDAY_REMINDER_RULE_KEY)
            } else {
                map[FRIDAY_REMINDER_RULE_KEY] = rule.copy(minutes = PrayerReminder.clampMinutes(rule.minutes))
            }
            it[Keys.PRAYER_REMINDERS] = PrayerReminder.formatRules(map)
        }
    }

    /** إشعار التشغيل السريع — أيقونة شريط الإشعارات الدائمة (بلاغ 2026-11-11) */
    suspend fun setQuickNotification(on: Boolean) {
        context.noorDataStore.edit { it[Keys.QUICK_NOTIFICATION] = on }
    }

    /** طبعة التفسير الافتراضية — قسم «التفاسير» (v1.81) */
    suspend fun setTafsirEdition(id: String) {
        context.noorDataStore.edit { it[Keys.TAFSIR_EDITION] = id }
    }

    /**
     * بلاطة الإعدادات السريعة — مفتاحٌ مستقلٌّ عن الإشعار الدائم
     * (v1.82 بلاغ المالك: «اقدر افعل ميزه واحده بين الاثنين او
     * كلاهما مع بعض»)
     */
    suspend fun setQuickTile(on: Boolean) {
        context.noorDataStore.edit { it[Keys.QUICK_TILE] = on }
    }

    /** التحديد التلقائي للموقع في الخلفية — عملٌ دوريٌّ بقيود الشبكة */
    suspend fun setAutoLocation(on: Boolean) {
        context.noorDataStore.edit { it[Keys.AUTO_LOCATION] = on }
    }

    /** تذكير الصلاة على النبي — تفعيله وفاصله الزمني بالدقائق (v1.86) */
    suspend fun setProphetReminder(enabled: Boolean, minutes: Int = 60) {
        context.noorDataStore.edit {
            it[Keys.PROPHET_REMINDER_ENABLED] = enabled
            it[Keys.PROPHET_REMINDER_MINUTES] = minutes.coerceIn(1, 1440)
            // تفعيلٌ جديد يبدأ عدّه من الآن، والتعطيل يمحو الموعد المحفوظ
            it[Keys.PROPHET_NEXT_AT] = if (enabled) System.currentTimeMillis() else 0L
        }
    }

    /** حفظ موعد الدقة القادمة للتذكير — بعد كل دقةٍ أو جدولةٍ جديدة */
    suspend fun setProphetNextAt(atMillis: Long) {
        context.noorDataStore.edit { it[Keys.PROPHET_NEXT_AT] = atMillis }
    }

    /**
     * الكتم بلا أذان (v1.92) — حفظٌ فقط والمراقبُ يعيد الجدولةَ تلقائياً:
     * تفعيلُه مع الأذان مطفأً يبني أحداث الكتم الصامتة فوراً، وإيقافُه
     * يعكس الوضع فيعود الكتم تابعاً للأذان كما كان.
     */
    suspend fun setMuteWithoutAdhan(on: Boolean) {
        context.noorDataStore.edit { it[Keys.MUTE_WITHOUT_ADHAN] = on }
    }

    /** v2.3.0 — مفاتيح التذكير بسنن الصلاة — والمراقب يعيد الجدولة تلقائياً */
    suspend fun setSunanPreEnabled(on: Boolean) {
        context.noorDataStore.edit { it[Keys.SUNAN_PRE_ENABLED] = on }
    }

    suspend fun setSunanPostEnabled(on: Boolean) {
        context.noorDataStore.edit { it[Keys.SUNAN_POST_ENABLED] = on }
    }

    suspend fun setSunanPostMinutes(minutes: Int) {
        context.noorDataStore.edit {
            it[Keys.SUNAN_POST_MINUTES] = minutes.coerceIn(1, 120)
        }
    }

    /** ساعات النوم للتذكير (v1.92) — تفعيلٌ وأوقات البدء والانتهاء بالدقائق */
    suspend fun setProphetQuiet(enabled: Boolean, startMin: Int, endMin: Int) {
        context.noorDataStore.edit {
            it[Keys.PROPHET_QUIET_ENABLED] = enabled
            it[Keys.PROPHET_QUIET_START_MIN] = startMin.coerceIn(0, 1439)
            it[Keys.PROPHET_QUIET_END_MIN] = endMin.coerceIn(1, 1440)
        }
    }

    /** قراءة فورية لمفتاح التحديد التلقائي — لجدولة العمل الدوري خارج دورة الواجهة */
    suspend fun autoLocationOnce(): Boolean =
        context.noorDataStore.data.map { p -> p[Keys.AUTO_LOCATION] ?: false }.first()

    /**
     * حفظ موقعٍ يدويّ من القوائم المتدرجة (دولة ← تقسيم ← مدينة ← قرية)
     * — الإحداثيات تأتي من الترميز الجغرافي للنصّ المُركّب، والتسمية
     * تُبنى قريةً ثم مدينةً ثم تقسيماً ثم دولةً بعين عقد سطر الموقع.
     */
    suspend fun setManualLocation(
        label: String,
        latitude: Double,
        longitude: Double,
    ) {
        context.noorDataStore.edit {
            it[Keys.CITY] = label
            it[Keys.LAT] = latitude
            it[Keys.LNG] = longitude
            it[Keys.LOCATION_RESOLVED] = true
        }
    }

    /**
     * ذاكرة طلب الصلاحيات — السلسلة تعمل أول تشغيل (ذاكرة ٠) فحسب
     * بتوجيه المالك بعد alpha52: «عدم اعاده فتح قائمه اخذ الاوذنات اذا
     * تم اخذها بالفعل مره واحده حتى بعد التحديث» — أي قيمة غير صفرية
     * تعني «أُخذت الأذنات من قبل» فلا يعاد فتح القائمة إطلاقاً.
     */
    val permissionsAskedVersion: Flow<Int> = context.noorDataStore.data.map { p ->
        p[Keys.PERMISSIONS_ASKED_VERSION] ?: 0
    }

    suspend fun permissionsAskedVersionOnce(): Int = permissionsAskedVersion.first()

    suspend fun setPermissionsAskedVersion(code: Int) {
        context.noorDataStore.edit { it[Keys.PERMISSIONS_ASKED_VERSION] = code }
    }

    /**
     * بوابة الصلاحيات (alpha57) — حالة كل إذنٍ (سُئل؟ ممنوحٌ كان؟) JSON
     * يُقرأ عند كل فتح: فالمعطي لا يُزاح أبداً حتى بعد التحديث، والممنوح
     * الذي فُقد يُطلب مرة، والرافض لا يُلحّ — وبلاغ المالك:
     * «طالما الاوذنات كلها تعمل لا يطلب التطبيق الاذن مره اخرى الا اذا
     * تم الغاء اذونات منها … ألا اذا اضفنا اذن اخر مستقبلا».
     */
    val permissionGateJson: Flow<String> = context.noorDataStore.data.map { p ->
        p[Keys.PERMISSION_GATE_JSON] ?: ""
    }

    suspend fun permissionGateJsonOnce(): String = permissionGateJson.first()

    suspend fun setPermissionGateJson(json: String) {
        context.noorDataStore.edit { it[Keys.PERMISSION_GATE_JSON] = json }
    }

    /** حفظ صوت مخصص من الهاتف (الأذان أو الإقامة) — يُنسخ داخل مسار التطبيق */
    suspend fun setCustomSound(
        kind: com.sawan4art.noor.domain.adhan.AdhanSoundKind,
        path: String,
        name: String,
    ) {
        context.noorDataStore.edit {
            if (kind == com.sawan4art.noor.domain.adhan.AdhanSoundKind.ADHAN) {
                it[Keys.CUSTOM_ADHAN_PATH] = path
                it[Keys.CUSTOM_ADHAN_NAME] = name
            } else {
                it[Keys.CUSTOM_IQAMAH_PATH] = path
                it[Keys.CUSTOM_IQAMAH_NAME] = name
            }
        }
    }

    /** حذف الصوت المخصص — يعود الاختيار للأصوات المدمجة */
    suspend fun clearCustomSound(kind: com.sawan4art.noor.domain.adhan.AdhanSoundKind) {
        context.noorDataStore.edit {
            if (kind == com.sawan4art.noor.domain.adhan.AdhanSoundKind.ADHAN) {
                it.remove(Keys.CUSTOM_ADHAN_PATH)
                it.remove(Keys.CUSTOM_ADHAN_NAME)
            } else {
                it.remove(Keys.CUSTOM_IQAMAH_PATH)
                it.remove(Keys.CUSTOM_IQAMAH_NAME)
            }
        }
    }

    suspend fun setAccentId(id: String) {
        context.noorDataStore.edit { it[Keys.ACCENT] = id }
        // مرآة الثيم المتزامنة (البند ١) — فلا ومضةٍ في الفتح التالي
        ThemeSnapshot.save(context, ThemeSnapshot.currentMode, id, ThemeSnapshot.currentPrimaryId)
    }

    /** اللون الأساسي — نص فارغ يعني «الحالي» (يتبع لون التطبيق) */
    suspend fun setPrimaryId(id: String) {
        context.noorDataStore.edit { it[Keys.PRIMARY] = id }
        // مرآة الثيم المتزامنة (البند ١) — فلا ومضةٍ في الفتح التالي
        ThemeSnapshot.save(context, ThemeSnapshot.currentMode, ThemeSnapshot.currentAccentId, id)
    }

    /** حفظ آخر صفحة مصحف — يُقيَّد داخل ١..٦٠٤ عند الكتابة أيضاً */
    suspend fun setMushafPage(page: Int) {
        context.noorDataStore.edit { it[Keys.MUSHAF_PAGE] = MushafPages.clampPage(page) }
    }

    /** حفظ علامة مرجعية على آية — سورة صفر تعني إزالة العلامة */
    suspend fun setMushafBookmark(sura: Int, ayah: Int, page: Int) {
        context.noorDataStore.edit {
            if (sura <= 0 || ayah <= 0) {
                it[Keys.MUSHAF_BOOKMARK_SURA] = 0
                it[Keys.MUSHAF_BOOKMARK_AYAH] = 0
            } else {
                it[Keys.MUSHAF_BOOKMARK_SURA] = sura
                it[Keys.MUSHAF_BOOKMARK_AYAH] = ayah
                it[Keys.MUSHAF_BOOKMARK_PAGE] = MushafPages.clampPage(page)
            }
        }
    }

    /**
     * تعليم مُدى آيات محفوظة أو مسح التعليم — الحفظ الميسر (alpha53):
     * المجموعة تُخزَّن كسلاسل «سورة:آية»، وسورة صفر تمسح كل الحفظ.
     */
    suspend fun setMushafHifz(sura: Int, ayahs: List<Int>, memorized: Boolean) {
        context.noorDataStore.edit { prefs ->
            if (sura <= 0) {
                prefs[Keys.MUSHAF_HIFZ] = emptySet()
                return@edit
            }
            val old = prefs[Keys.MUSHAF_HIFZ] ?: emptySet()
            val updated = old.toMutableSet()
            for (ayah in ayahs) {
                val key = "$sura:$ayah"
                if (memorized) updated.add(key) else updated.remove(key)
            }
            prefs[Keys.MUSHAF_HIFZ] = updated
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.noorDataStore.edit { it[Keys.THEME] = mode.name }
        // مرآة الثيم المتزامنة (البند ١) — فلا ومضةٍ في الفتح التالي
        ThemeSnapshot.save(context, mode, ThemeSnapshot.currentAccentId, ThemeSnapshot.currentPrimaryId)
    }

    /**
     * **حفظ تنبيه يومٍ من التقويم** (البند ١-هـ) — إضافةٌ أو تحديثٌ بالمعرّف،
     * والقائمة مرتبةٌ بالتاريخ ثم الوقت كما تُبنى في [CalendarAlerts.upsert].
     */
    suspend fun setCalendarAlert(alert: com.sawan4art.noor.domain.calendar.CalendarAlert) {
        context.noorDataStore.edit { prefs ->
            val old = com.sawan4art.noor.domain.calendar.CalendarAlerts.load(prefs[Keys.CALENDAR_ALERTS])
            prefs[Keys.CALENDAR_ALERTS] =
                com.sawan4art.noor.domain.calendar.CalendarAlerts.toJson(
                    com.sawan4art.noor.domain.calendar.CalendarAlerts.upsert(old, alert),
                )
        }
    }

    /** **حذف تنبيه تقويم بمعرّفه** (البند ١-هـ) */
    suspend fun deleteCalendarAlert(id: String) {
        context.noorDataStore.edit { prefs ->
            val old = com.sawan4art.noor.domain.calendar.CalendarAlerts.load(prefs[Keys.CALENDAR_ALERTS])
            prefs[Keys.CALENDAR_ALERTS] =
                com.sawan4art.noor.domain.calendar.CalendarAlerts.toJson(
                    com.sawan4art.noor.domain.calendar.CalendarAlerts.without(old, id),
                )
        }
    }

    /** حفظ الشيخ المختار لتلاوة المصحف — يُرجع للافتراضي لو غاب المعرّف */
    suspend fun setQuranReciter(id: String) {
        context.noorDataStore.edit {
            it[Keys.QURAN_RECITER] = id.ifBlank {
                com.sawan4art.noor.domain.mushaf.QuranReciters.DEFAULT_ID
            }
        }
    }

    /** حفظ خطبة الجمعة المكتوبة — عنوان ونص */
    suspend fun setKhutbah(title: String, text: String) {
        context.noorDataStore.edit {
            it[Keys.KHUTBAH_TITLE] = title
            it[Keys.KHUTBAH_TEXT] = text
        }
    }

    /**
     * حفظ قوالب المقدمة — نظام القوالب (أمر المالك 2026-12-26)،
     * والافتراضي الواحد مُثبَّتٌ قبل الكتابة.
     */
    suspend fun setKhutbahIntroTemplates(templates: List<KhutbahTemplate>) {
        context.noorDataStore.edit {
            it[Keys.KHUTBAH_INTRO_TEMPLATES] = KhutbahTemplates.templatesArrayToJson(
                KhutbahTemplates.withSingleDefault(
                    templates,
                    { it.isDefault },
                    { t, d -> t.copy(isDefault = d) },
                ),
            ).toString()
        }
    }

    /** حفظ قوالب الخاتمة — بنفس مبدأ قوالب المقدمة */
    suspend fun setKhutbahConclusionTemplates(templates: List<KhutbahTemplate>) {
        context.noorDataStore.edit {
            it[Keys.KHUTBAH_CONCLUSION_TEMPLATES] = KhutbahTemplates.templatesArrayToJson(
                KhutbahTemplates.withSingleDefault(
                    templates,
                    { it.isDefault },
                    { t, d -> t.copy(isDefault = d) },
                ),
            ).toString()
        }
    }

    /** حفظ قائمة الخطب المحفوظة كاملة كما هي — للعمليات المركّبة */
    suspend fun setKhutbahSavedSermons(sermons: List<KhutbahSavedSermon>) {
        context.noorDataStore.edit {
            it[Keys.KHUTBAH_SAVED_SERMONS] = KhutbahSavedSermons.toJson(sermons).toString()
        }
    }

    /**
     * **إضافة نسخةٍ من خطبة اليوم إلى المحفوظة** — أمر المالك 2026-12-29
     * البند ٦: «السماح بحفظ أكثر من خطبة (كل خطبة بعنوان وتاريخ)» —
     * نسخةٌ مستقلةٌ لا تختل بخطبة اليوم، والخطبة الفارغة لا تُحفظ.
     */
    suspend fun addKhutbahSavedSermon(title: String, text: String, nowMillis: Long) {
        context.noorDataStore.edit { p ->
            val updated = KhutbahSavedSermons.addCopyIfChanged(
                KhutbahSavedSermons.load(p[Keys.KHUTBAH_SAVED_SERMONS]),
                title,
                text,
                nowMillis,
            ) ?: return@edit
            p[Keys.KHUTBAH_SAVED_SERMONS] = KhutbahSavedSermons.toJson(updated).toString()
        }
    }

    /**
     * **حفظ تعديل خطبةٍ محفوظة** — «فتح أي خطبة محفوظة للتعديل»:
     * التعديل يعود إلى صاحبته في المكتبة، والخطبة المحددة خطبةً للجمعة
     * ينعكس تعديلها على خطبة اليوم في الكتابة الذرّية نفسها فلا تفرق
     * نسخةُ العرض عن المكتبة لحظةَ الجمعة.
     */
    suspend fun saveKhutbahSavedSermon(id: String, title: String, text: String, nowMillis: Long) {
        context.noorDataStore.edit { p ->
            val list = KhutbahSavedSermons.load(p[Keys.KHUTBAH_SAVED_SERMONS])
            val updated = KhutbahSavedSermons.upsert(list, id, title, text, nowMillis)
            if (updated === list) return@edit
            p[Keys.KHUTBAH_SAVED_SERMONS] = KhutbahSavedSermons.toJson(updated).toString()
            val saved = updated.firstOrNull { it.id == id }
            if (saved?.isNext == true) {
                p[Keys.KHUTBAH_TITLE] = saved.title
                p[Keys.KHUTBAH_TEXT] = saved.text
            }
        }
    }

    /**
     * **تحديد خطبة الجمعة القادمة** — أمر المالك: «إمكانية اختيار خطبة
     * محددة لتكون خطبة الجمعة القادمة (تحديدها كخطبة اليوم/القادمة)» —
     * شارةٌ واحدةٌ في المكتبة ومحتواها يُنسخ إلى خطبة اليوم في كتابةٍ
     * ذرّيةٍ واحدةٍ فتعرضها زرُ الرئيسية يوم الجمعة.
     */
    suspend fun selectKhutbahSavedSermon(id: String) {
        context.noorDataStore.edit { p ->
            val list = KhutbahSavedSermons.load(p[Keys.KHUTBAH_SAVED_SERMONS])
            val updated = KhutbahSavedSermons.withSelection(list, id)
            if (updated === list) return@edit
            p[Keys.KHUTBAH_SAVED_SERMONS] = KhutbahSavedSermons.toJson(updated).toString()
            updated.firstOrNull { it.id == id }?.let { chosen ->
                p[Keys.KHUTBAH_TITLE] = chosen.title
                p[Keys.KHUTBAH_TEXT] = chosen.text
            }
        }
    }

    /** حذف خطبةٍ محفوظةٍ من المكتبة — خطبة اليوم تبقى كما هي */
    suspend fun deleteKhutbahSavedSermon(id: String) {
        context.noorDataStore.edit { p ->
            val list = KhutbahSavedSermons.load(p[Keys.KHUTBAH_SAVED_SERMONS])
            p[Keys.KHUTBAH_SAVED_SERMONS] = KhutbahSavedSermons.toJson(
                KhutbahSavedSermons.without(list, id),
            ).toString()
        }
    }

    /**
     * **استيراد الحزمة** — البند 3 من أمر المالك 2026-12-26:
     * الاستيراد يستبدل قوالب المقدمة والخاتمة في كتابةٍ واحدةٍ ذرّيةٍ
     * (edit واحد) — التأكيد قبلها من الواجهة؛ وقائمة «outlines» في
     * ملفات الإصدارات السابقة تُهمَل (الهياكل أُزيلت — 2026-12-29).
     */
    suspend fun importKhutbahTemplates(
        intros: List<KhutbahTemplate>,
        conclusions: List<KhutbahTemplate>,
    ) {
        context.noorDataStore.edit {
            it[Keys.KHUTBAH_INTRO_TEMPLATES] = KhutbahTemplates.templatesArrayToJson(
                KhutbahTemplates.withSingleDefault(
                    intros,
                    { it.isDefault },
                    { t, d -> t.copy(isDefault = d) },
                ),
            ).toString()
            it[Keys.KHUTBAH_CONCLUSION_TEMPLATES] = KhutbahTemplates.templatesArrayToJson(
                KhutbahTemplates.withSingleDefault(
                    conclusions,
                    { it.isDefault },
                    { t, d -> t.copy(isDefault = d) },
                ),
            ).toString()
        }
    }

    /** حفظ قائمة صور الخطبة — أسماء الملفات داخل مجلد صور الخطبة */
    suspend fun setKhutbahImages(images: List<String>) {
        context.noorDataStore.edit {
            it[Keys.KHUTBAH_IMAGES] = images.filter { name -> name.isNotBlank() }
                .joinToString(",")
        }
    }

    /** تفعيل/إيقاف زر خطبة الجمعة في الرئيسية — قسم «خطبة الجمعة» (alpha56) */
    suspend fun setKhutbahButtonEnabled(on: Boolean) {
        context.noorDataStore.edit { it[Keys.KHUTBAH_BUTTON_ENABLED] = on }
    }

    /** إتمام شاشة الترحيب — لا تعود للظهور بعد ضغطة البدء أو التخطي */
    suspend fun setOnboardingDone(done: Boolean) {
        context.noorDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    /** نسخة ما الجديد التي رآها المستخدم — تُرفع عند إغلاق الحوار (v1.93) */
    suspend fun setWhatsNewSeen(code: Int) {
        context.noorDataStore.edit { it[Keys.WHATS_NEW_SEEN] = code }
    }

    suspend fun setMethod(method: CalculationMethod) {
        context.noorDataStore.edit { it[Keys.METHOD] = method.id }
    }

    suspend fun setHanafi(hanafi: Boolean) {
        context.noorDataStore.edit { it[Keys.HANAFI] = hanafi }
    }

    suspend fun setLocation(city: String, latitude: Double, longitude: Double) {
        context.noorDataStore.edit {
            it[Keys.CITY] = city
            it[Keys.LAT] = latitude
            it[Keys.LNG] = longitude
            it[Keys.LOCATION_RESOLVED] = true
        }
    }

    /** ذاكرة التحديثات — نفس مخزن الإعدادات لأنها كلها تفضيلات المستخدم */
    val updatePrefs: Flow<UpdatePrefs> = context.noorDataStore.data.map { p ->
        UpdatePrefs(
            lastCheckAt = p[Keys.UPDATE_LAST_CHECK] ?: 0L,
            notifiedVersion = p[Keys.UPDATE_NOTIFIED],
            lastNotifiedAt = p[Keys.UPDATE_NOTIFIED_AT] ?: 0L,
            dismissedVersion = p[Keys.UPDATE_DISMISSED],
            autoUpdateEnabled = p[Keys.UPDATE_AUTO_ENABLED] ?: true,
            autoUpdateWifiOnly = p[Keys.UPDATE_AUTO_WIFI_ONLY] ?: false,
        )
    }

    /**
     * تفضيل التحديث التلقائي — التفعيل وشبكته معاً (v1.89): إما «وايفاي
     * فقط» (الافتراضي) وإما «أي شبكة» ببيانات المحمول.
     */
    suspend fun setAutoUpdate(enabled: Boolean, wifiOnly: Boolean) {
        context.noorDataStore.edit {
            it[Keys.UPDATE_AUTO_ENABLED] = enabled
            it[Keys.UPDATE_AUTO_WIFI_ONLY] = wifiOnly
        }
    }

    suspend fun setUpdateChecked(atMillis: Long) {
        context.noorDataStore.edit { it[Keys.UPDATE_LAST_CHECK] = atMillis }
    }

    /**
     * تسجيل النسخة التي نُشر عنها إشعار فعلي + وقت النشر — الوقت هو
     * ما تمشي عليه سياسة التكرار (alpha37 بلاغ المالك: «عايز الاشعار
     * ده يوصل لو كتير لو المستخدم محدثش التطبيق»).
     */
    suspend fun setNotifiedVersion(tag: String) {
        context.noorDataStore.edit {
            it[Keys.UPDATE_NOTIFIED] = tag
            it[Keys.UPDATE_NOTIFIED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun setDismissedVersion(versionName: String) {
        context.noorDataStore.edit { it[Keys.UPDATE_DISMISSED] = versionName }
    }

    /** إلغاء الاستبعاد — ضغط إشعار التحديث يعيد فتح «ما الجديد» دائماً (alpha37) */
    suspend fun clearDismissedVersion() {
        context.noorDataStore.edit { it.remove(Keys.UPDATE_DISMISSED) }
    }

    /**
     * معرفات الأحداث المحفوظة (alpha38 توجيه المالك: «زر نجمه للحفظ
     * في قائمه المفضله») — سلسلة مفصولة بفواصل بترتيب الحفظ الأحدث
     * أولاً فتظهر قائمة المفضلة بأحدث ما حفظه المستخدم أعلاها.
     */
    val favoriteHadithIds: Flow<List<Long>> = context.noorDataStore.data.map { p ->
        p[Keys.HADITH_FAVORITES]?.split(',')?.mapNotNull { it.toLongOrNull() } ?: emptyList()
    }

    /** حفظ حديث في المفضلة — يُقدَّم إلى رأس القائمة وإن سبق حفظه */
    suspend fun addHadithFavorite(id: Long) {
        context.noorDataStore.edit { p ->
            val current = p[Keys.HADITH_FAVORITES]
                ?.split(',')?.mapNotNull { it.toLongOrNull() }.orEmpty()
            p[Keys.HADITH_FAVORITES] = (listOf(id) + (current - id)).joinToString(",")
        }
    }

    /** إخراج حديث من المفضلة — وتُحذف المفتاح كلياً عند آخر حديث */
    suspend fun removeHadithFavorite(id: Long) {
        context.noorDataStore.edit { p ->
            val current = p[Keys.HADITH_FAVORITES]
                ?.split(',')?.mapNotNull { it.toLongOrNull() }.orEmpty()
            val rest = current - id
            if (rest.isEmpty()) p.remove(Keys.HADITH_FAVORITES)
            else p[Keys.HADITH_FAVORITES] = rest.joinToString(",")
        }
    }

    /**
     * **v2.5.3 — مسح مفضلة الأحداث مرةً واحدة** عند ترقية قاعدة المكتبة
     * (أمر المالك: «احذف بيانات الأحداث الحالية بالكامل بما فيها المفضلة
     * المرتبطة بها إن تعذرت مطابقتها») — معرفات القاعدة القديمة لا تُطابق
     * معرفات isnady الجديدة إطلاقاً فالإبقاء عليها يعرض محفوظاً مفقوداً.
     * أدخار الأذكار ومصحف التطبيق لا يمسّ هذا المفتاح حصراً.
     */
    suspend fun clearHadithFavorites() {
        context.noorDataStore.edit { p -> p.remove(Keys.HADITH_FAVORITES) }
    }

    /**
     * تاريخ البحث في مكتبة الأحداث — أسطر مفصولة بـ\n بترتيب الأحدث
     * أولاً (محلياً في DataStore فقط — توجيه المالك 2026-12-21)، بسقف
     * ٢٠ استعلاماً فلا يتضخم ولا يتكرر.
     */
    val hadithSearchHistory: Flow<List<String>> = context.noorDataStore.data.map { p ->
        p[Keys.HADITH_SEARCH_HISTORY]?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
    }

    /** إضافة استعلامٍ إلى رأس تاريخ البحث — ويُكفّ عن التكرار والفراغ */
    suspend fun addHadithSearchHistory(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        context.noorDataStore.edit { p ->
            val current = p[Keys.HADITH_SEARCH_HISTORY]
                ?.split('\n')?.filter { it.isNotBlank() }.orEmpty()
            p[Keys.HADITH_SEARCH_HISTORY] = (listOf(q) + (current - q)).take(20).joinToString("\n")
        }
    }

    /** تفريغ تاريخ البحث بالكامل */
    suspend fun clearHadithSearchHistory() {
        context.noorDataStore.edit { p -> p.remove(Keys.HADITH_SEARCH_HISTORY) }
    }
}
