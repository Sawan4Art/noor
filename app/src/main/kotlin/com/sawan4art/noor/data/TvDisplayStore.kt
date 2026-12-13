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
 * **v2.1.6 — تفضيلات «عرض التلفاز» بنظام التصميمات الستة المرسومة**:
 * بلاغ المالك «تنفيذ 6 تصميمات قرآنية متحركة بالكود» — كل تصميمٍ
 * مرسومٌ برمجياً بالكامل بحركةٍ هادئةٍ مستمرة، ومساحةُ الآيات محكومةٌ
 * هندسياً تعرض الآية الحالية فقط بلونٍ واحدٍ بلا تمييزٍ ولا تلوين.
 *
 * المحفوظات:
 * - [designIndex]: التصميم النشط ٠..٥.
 * - [channelName] و[channelLogoUri]: اسم القناة وشعارها (صورة من
 *   الهاتف) يظهران معاً صغيرين أعلى يمين الشاشة كأي قناةٍ تلفزيونية —
 *   أزيلت بهما خانة النص المخصص من الشريط بأمر المالك.
 * - [showCountdown] و[showPrayerTimes]: مفتاحا الشريط السفلي — العدّاد
 *   الثابت للصلاة القادمة وتمرير مواقيت اليوم.
 */
data class TvDisplayPrefs(
    /** التصميم النشط — ٠..٥ */
    val designIndex: Int = 0,
    /** اسم القناة فوق يمين الشاشة */
    val channelName: String = "يوسف صوان",
    /** صورة الشعار (content:// من مختار الصور) */
    val channelLogoUri: String = "",
    /** إظهار العد التنازلي للصلاة القادمة في الشريط */
    val showCountdown: Boolean = true,
    /** إظهار مواقيت الصلاة في قسم التمرير */
    val showPrayerTimes: Boolean = true,
)

object TvDisplayStore {

    private object Keys {
        val DESIGN = intPreferencesKey("tv_design_index")
        val CHANNEL_NAME = stringPreferencesKey("tv_channel_name")
        val CHANNEL_LOGO = stringPreferencesKey("tv_channel_logo_uri")
        val SHOW_COUNTDOWN = booleanPreferencesKey("tv_show_countdown")
        val SHOW_PRAYERS = booleanPreferencesKey("tv_show_prayer_times")
    }

    /** تدفق التفضيلات الحية — القيم الناقصة تعود لافتراضياتها */
    fun prefs(context: Context): Flow<TvDisplayPrefs> =
        context.tvDisplayStore.data.map { p ->
            TvDisplayPrefs(
                designIndex = (p[Keys.DESIGN] ?: 0).coerceIn(0, 5),
                channelName = p[Keys.CHANNEL_NAME] ?: "يوسف صوان",
                channelLogoUri = p[Keys.CHANNEL_LOGO] ?: "",
                showCountdown = p[Keys.SHOW_COUNTDOWN] ?: true,
                showPrayerTimes = p[Keys.SHOW_PRAYERS] ?: true,
            )
        }

    suspend fun saveDesign(context: Context, index: Int) {
        context.tvDisplayStore.edit {
            it[Keys.DESIGN] = index.coerceIn(0, 5)
        }
    }

    suspend fun saveChannel(context: Context, name: String, logoUri: String) {
        context.tvDisplayStore.edit {
            it[Keys.CHANNEL_NAME] = name.take(48)
            it[Keys.CHANNEL_LOGO] = logoUri.take(300)
        }
    }

    suspend fun saveCountdownVisible(context: Context, visible: Boolean) {
        context.tvDisplayStore.edit { it[Keys.SHOW_COUNTDOWN] = visible }
    }

    suspend fun savePrayerTimesVisible(context: Context, visible: Boolean) {
        context.tvDisplayStore.edit { it[Keys.SHOW_PRAYERS] = visible }
    }
}
