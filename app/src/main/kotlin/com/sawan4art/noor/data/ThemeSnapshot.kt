package com.sawan4art.noor.data

import android.content.Context

/**
 * **مرآة الثيم المتزامنة** (توجيه المالك 2027-01-01 البند ١ — «عند فتح
 * التطبيق يظهر الثيم الافتراضي لجزء من الثانية ثم يتبدل للثيم المحفوظ») —
 *
 * **الجذر**: حالة الواجهة الابتدائية كانت `NoorSettingsState()` بقيمها
 * الافتراضية (نظام/زمردي) حتى تصدر DataStore قيمها المحفوظة في إطلاقٍ
 * لاحقٍ غير متزامن — فأول إطارات التركيب تُرسَم بالافتراضي ثم تتبدل:
 * الومضة.
 *
 * **العلاج المقرر من المالك حرفياً**: قراءة الثيم المحفوظ **بشكل متزامن**
 * قبل أول رسم — تُكتب الثلاثية المعتبرة للثيم (وضعُه ولونُ التطبيق
 * واللونُ الأساسي المستقل) في `SharedPreferences` مرآةً مع كل كتابةٍ
 * لها في DataStore (`apply` يحدّث الذاكرة داخل العملية لحظياً)، وتُقرأ
 * متزامنةً في `NoorApplication.onCreate` قبل أي تركيبٍ — فحالةُ الواجهة
 * الابتدائية تولد من المرآة فتظهر الصورة الصحيحة من أول إطار، وعند
 * صدور DataStore (قيمُها المُحفوظة نفسها) لا يتغير شيءٌ فلا ومضة.
 *
 * المرآة للقراءة السريعة الأولى فقط — **DataStore بقي مصدر الحقيقة**
 * لكل الإعدادات، وهذه الثلاثية تُحفظ دائماً بنفس قيمه.
 */
object ThemeSnapshot {

    @Volatile private var mode: ThemeMode = ThemeMode.SYSTEM
    @Volatile private var accent: String = "emerald"
    @Volatile private var primary: String = ""

    private const val PREFS = "noor_theme_mirror"
    private const val K_MODE = "theme_mode"
    private const val K_ACCENT = "accent_color"
    private const val K_PRIMARY = "primary_color"

    /** القراءة المتزامنة قبل أول رسم — تُستدعى مرةً في Application.onCreate */
    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        mode = p.getString(K_MODE, null)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        accent = p.getString(K_ACCENT, null) ?: "emerald"
        primary = p.getString(K_PRIMARY, null) ?: ""
    }

    /** كتابة المرآة مع كل تغييرٍ للثيم في DataStore — لحظيٌّ للعملية نفسها */
    fun save(context: Context, newMode: ThemeMode, newAccentId: String, newPrimaryId: String) {
        mode = newMode
        accent = newAccentId
        primary = newPrimaryId
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(K_MODE, newMode.name)
            .putString(K_ACCENT, newAccentId)
            .putString(K_PRIMARY, newPrimaryId)
            .apply()
    }

    /** آخر وضعٍ معروف — لتكوين حفظة المرآة عند تغيير طرفٍ واحدٍ منها */
    val currentMode: ThemeMode get() = mode
    val currentAccentId: String get() = accent
    val currentPrimaryId: String get() = primary

    /**
     * حالة الإعدادات الابتدائية للواجهة من المرآة — حقول الثيم فقط
     * من قيمها المحفوظة والبقية بافتتاضياتها (تُعوَّض كاملاً فور صدور
     * DataStore في أول لحظات الإقلاع).
     */
    fun initialState(): NoorSettingsState = NoorSettingsState(
        themeMode = mode,
        accentId = accent,
        primaryId = primary,
    )
}
