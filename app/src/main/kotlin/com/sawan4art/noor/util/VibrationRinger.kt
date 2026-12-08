package com.sawan4art.noor.util

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * **اهتزاز أثناء الرنين** — بلاغ المالك v1.71: «اضف ميزه الاهتزاز اثنار
 * الرنين لكل الاصوات الصادره من التطبيق و يكون كل صوت قابل لتفعيل
 * الميزه او ايقافها».
 *
 * فالعقد هنا: نمطٌ اهتزازيٌّ متكررٌ يبدأ مع بداية الصوت (الأذان أو
 * الإقامة أو التنبيه أو معاينتها) ويُقطع فور انتهائه — لا اهتزازاً
 * لحظةً واحدةً عند نشر الإشعار كما تفعل قنوات النظام، بل اهتزازٌ
 * مواكبٌ للصوت نفسه ما دام يرن. والنمط: نبضةٌ ٧٠٠ms وقفةٌ ٣٠٠ms
 * ثم يعود من بدايته (index=0) حتى الإلغاء.
 *
 * **v1.102 — حارس الأمان الذاتي** (بلاغ المالك: «الاهتزاز لا يتوقف
 * إلا اذا اغلقت التطبيق و اعدت تشغيله»): كلٌّ من الخدمة والمشغّل
 * يلغي الاهتزاز في مسارات نهايته، لكن مساراً معلقاً بلا اكتمالٍ
 * ولا خطأٍ (مشغّلٌ يجمد على بعض الأجهزة) يترك الحلقة اللانهائية
 * ترنّ — فأصبح البدءُ يضع حارساً زمنياً يقطع الاهتزاز ذاتياً بعد
 * أقصى مدةٍ للرنين (٨ دقائق) مهما حدث — ضمانةٌ واحدةٌ لا تعتمد
 * على أي مسارٍ آخر، فالاهتزاز لا يبقى أبداً.
 *
 * مفاتيح كل صوتٍ في [com.sawan4art.noor.data.AdhanPrefs]:
 * adhanVibrate وiqamahVibrate وreminderVibrate — كلٌّ مستقل.
 */
object VibrationRinger {

    /** أقصى مدةٍ للاهتزاز المواكب مهما حدث — أطول رنينٍ ممكنٍ ثم هامش */
    private const val MAX_LOOP_MS = 8 * 60_000L

    /** نبضة ٧٠٠ms وقفة ٣٠٠ms تتكرر من بدايتها — إحساس رنينٍ واضح */
    private val PATTERN = longArrayOf(0, 700, 300)

    /** سياق التطبيق للحارس — يُضبط عند كل بدءٍ كي يلغي الذاتُ بنفسه */
    private var appContext: Context? = null

    /** حارس الأمان الحي — يُلغى عند كل إيقافٍ صريحٍ من المسارات */
    private var watchdog: Runnable? = null

    private val handler by lazy { Handler(Looper.getMainLooper()) }

    private fun vibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    /** بدء الاهتزاز المتكرر — يوقف أي اهتزازٍ سابقٍ أولاً فلا تداخل */
    fun startLooping(context: Context) {
        val app = runCatching { context.applicationContext }.getOrNull() ?: context
        runCatching {
            val v = vibrator(app) ?: return
            v.cancel()
            v.vibrate(VibrationEffect.createWaveform(PATTERN, 0))
        }
        appContext = app
        watchdog?.let { handler.removeCallbacks(it) }
        val w = Runnable { runCatching { stopInternal() } }
        watchdog = w
        handler.postDelayed(w, MAX_LOOP_MS)
    }

    /** إيقاف الاهتزاز — مع نهاية الصوت أو إيقافه أو إطفاء الخدمة */
    fun cancel(context: Context) {
        stopInternal()
    }

    /** الإيقاف الفعلي — إلغاء الحارس ثم إلغاء الاهتزاز على النظام */
    private fun stopInternal() {
        watchdog?.let { handler.removeCallbacks(it) }
        watchdog = null
        runCatching {
            val ctx = appContext ?: return
            vibrator(ctx)?.cancel()
        }
    }
}
