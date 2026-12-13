package com.sawan4art.noor.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tvDisplayStore by preferencesDataStore(name = "tv_display")

/**
 * **v2.1.5 — تفضيلات «عرض التلفاز» في DataStore مستقل** (بلاغ المالك:
 * «Create a new TV Display Settings Section — Use DataStore to save all
 * these preferences») — الثيم المختار من الخمسة، النص المخصص (اسم
 * المستخدم/الشركة)، ومفاتيح أجزاء الشريط السفلي الثلاثة كلٌّ بذاته:
 * العد التنازلي للصلاة القادمة، مواقيت اليوم، والنص المخصص.
 *
 * الشاشة تقرأ هذه القيم **عند كل إطلاقٍ** فتطبق الثيم والنص وظهور
 * كل جزءٍ من الشريط كما ضبطها المستخدم من قسم «عرض التلفاز»
 * في الإعدادات.
 */
data class TvDisplayPrefs(
    /** الثيم النشط — ٠..٤ من [TvThemes] في شاشة التلفاز */
    val themeIndex: Int = 0,
    /** النص المخصص — اسم المستخدم أو الشركة يظهر في الشريط السفلي */
    val customText: String = "",
    /** إظهار العد التنازلي للصلاة القادمة (أقصى يمين الشريط) */
    val showCountdown: Boolean = true,
    /** إظهار مواقيت الصلاة في قسم التمرير */
    val showPrayerTimes: Boolean = true,
    /** إظهار النص المخصص في قسم التمرير */
    val showCustomText: Boolean = true,
)

object TvDisplayStore {

    private object Keys {
        val THEME = intPreferencesKey("tv_theme_index")
        val CUSTOM = stringPreferencesKey("tv_custom_text")
        val SHOW_COUNTDOWN = booleanPreferencesKey("tv_show_countdown")
        val SHOW_PRAYERS = booleanPreferencesKey("tv_show_prayer_times")
        val SHOW_CUSTOM = booleanPreferencesKey("tv_show_custom_text")
    }

    /** تدفق التفضيلات الحية — القيم الناقصة تعود لافتراضياتها */
    fun prefs(context: Context): Flow<TvDisplayPrefs> =
        context.tvDisplayStore.data.map { p ->
            TvDisplayPrefs(
                themeIndex = (p[Keys.THEME] ?: 0).coerceIn(0, 4),
                customText = p[Keys.CUSTOM] ?: "",
                showCountdown = p[Keys.SHOW_COUNTDOWN] ?: true,
                showPrayerTimes = p[Keys.SHOW_PRAYERS] ?: true,
                showCustomText = p[Keys.SHOW_CUSTOM] ?: true,
            )
        }

    suspend fun saveTheme(context: Context, index: Int) {
        context.tvDisplayStore.edit {
            it[Keys.THEME] = index.coerceIn(0, 4)
        }
    }

    suspend fun saveCustomText(context: Context, text: String) {
        context.tvDisplayStore.edit {
            it[Keys.CUSTOM] = text.take(120)
        }
    }

    suspend fun saveCountdownVisible(context: Context, visible: Boolean) {
        context.tvDisplayStore.edit { it[Keys.SHOW_COUNTDOWN] = visible }
    }

    suspend fun savePrayerTimesVisible(context: Context, visible: Boolean) {
        context.tvDisplayStore.edit { it[Keys.SHOW_PRAYERS] = visible }
    }

    suspend fun saveCustomVisible(context: Context, visible: Boolean) {
        context.tvDisplayStore.edit { it[Keys.SHOW_CUSTOM] = visible }
    }
}
