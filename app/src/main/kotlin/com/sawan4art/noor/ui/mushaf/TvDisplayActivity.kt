package com.sawan4art.noor.ui.mushaf

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sawan4art.noor.ui.theme.NoorTheme

/**
 * **v2.1.7 — نشاط «عرض التلفاز» المستقل الأفقي إجبارياً** — جذر بلاغ
 * المالك «كل أشكال الثيمات غير متزنة … مرحّلة يمين» و«وضع عرض التلفاز
 * يجب أن يكون أفقياً وليس رأسياً حتى في معاينة الشكل من الإعدادات
 * إجباري»: العرض كان Dialogاً فوق نافذة المصحف فيُقاس بعرضها العمودي
 * فينزاح الرسم — الآن شاشةٌ كاملة خاصة بها:
 *
 * - `screenOrientation="landscape"` بالبيان: **أفقيةٌ قبل أول إطار**
 *   ولا سبيل لجعلها رأسية إطلاقاً (يدوياً أو بتدوير الجهاز).
 * - إخفاء شريطي النظام Immersive فتملأ الرسومات كل الدقة المتاحة.
 * - تستضيف [TvBroadcastScreen] الحاوية نفسها بالتصميمات الستة، فتنقل
 *   حالة الآية والتلاوة عبر [TvLiveAyah]، والرجوع يُنهي النشاط.
 */
class TvDisplayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // أفقية إجبارية (سطر دفاعي إضافي فوق تثبيت البيان)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        // Immersive كامل — لا شريط حالة ولا تنقّل
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            NoorTheme {
                TvBroadcastScreen(
                    initialAyah = TvLiveAyah.ayah ?: TvLiveAyah.stagedAyah,
                    playing = TvLiveAyah.playing,
                    hasRealPlayer = TvLiveAyah.hasRealPlayer,
                    onPlayPause = { TvLiveAyah.onPlayPause?.invoke() },
                    onClose = { finish() },
                )
            }
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}
