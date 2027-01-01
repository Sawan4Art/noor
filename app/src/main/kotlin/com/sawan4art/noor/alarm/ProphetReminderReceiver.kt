package com.sawan4art.noor.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.PowerManager
import com.sawan4art.noor.R
import com.sawan4art.noor.data.SettingsRepository

/**
 * مستقبِل تذكير الصلاة على النبي ﷺ — v1.86، ومُصلَحٌ في v1.87 بعد
 * بلاغ المالك «صوت التذكير لا يعمل» — ثلاثة أجلةٍ اكتشفها الفحص:
 *
 * ١) **تصفير العدّاد عند كل فتحٍ للتطبيق**: الجدولةُ كانت تحسب
 *    «الآن + الفاصل» فيدخل المنبه حلقةً لا تنتهي من الدفعِ للأمام
 *    ما دام المستخدم يفتح التطبيق — صار الموعدُ محفوظاً
 *    [prophetNextAt] والمستقبِل هنا يجدول ما بعده عند الدقّ نفسها.
 * ٢) **الوضع الصامت**: الصوت كان على ستريم الإشعارات فيسكت مع
 *    الجرس — صار على ستريم الإنذار USAGE_ALARM كالأذان فيُسمع ولو
 *    الجرس مكتوم، فتذكيرُ الصلاةِ على النبي ليس إشعاراً عابراً.
 * ٣) **قيود بدء الخدمة الأمامية من الخلف**: بعض الأجهزة تعتصر
 *    بدءَ الخدمة من مستقبِلٍ خلفي — فأصبح للتشغيل بديلٌ مباشرٌ
 *    داخل المستقبِل بعُدْلةِ استيقاظٍ قصيرةٍ يكفي الصوتَ القصير.
 *
 * دقةُ المنبه تحفظ موعدَ ما بعدها بالفاصل المختار لحظة الدقّ من
 * الإعدادات (فأي تغييرٍ للفاصل لحظةٍ قبل الدقّ يعمل فوراً) ثم تشغّل
 * الصوت — ذاتيُّ التجديد فلا ينقطع ما دام المفتاح مفعّلاً.
 */
class ProphetReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return

        // قراءة الإعدادات لحظة الدقّ — مفتاحٌ مطفأٌ لا يصوت ولا يجدول
        val settings = runCatching {
            kotlinx.coroutines.runBlocking { SettingsRepository(context).settingsOnce() }
        }.getOrNull()
        if (settings == null || !settings.prophetReminderEnabled) return

        // التجديد الذاتي أولاً — حفظ الموعد ثم ضبط المنبه، فلا تُفقد
        // سلسلة التذكير لو مات التشغيل بعده (v1.87)
        runCatching {
            val nextAt = System.currentTimeMillis() +
                settings.prophetReminderMinutes * 60_000L
            kotlinx.coroutines.runBlocking {
                SettingsRepository(context).setProphetNextAt(nextAt)
            }
            (context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager)
                ?.let { am ->
                    AlarmScheduler.setCriticalAlarm(
                        context,
                        am,
                        nextAt,
                        AlarmScheduler.prophetPendingIntent(context),
                    )
                }
        }

        // **v1.92 — الإيقاف المؤقت لوقت النوم** (بلاغ المالك: «ميزه في
        // التذكير بالصلاه على النبي باختيار اوقات معينه من الساعه ١٢ م الى
        // الساعه ٧ص مثلا يكون هذا الوقت الصلاه على النبي غير مفعل …
        // قابله للتفعيل و للايقاف») — داخل النافذة لا صوتَ، والسلسلة
        // أعلاه تجدّدت كالعادة فيكمل التذكير دوره بعد النافذة تلقائياً.
        // النافذة تعبر من منتصف الليل: البدء أكبر من النهاية يعني من
        // البدء حتى منتصف الليل ثم من منتصف الليل حتى النهاية.
        if (settings.prophetQuietEnabled &&
            settings.prophetQuietStartMin != settings.prophetQuietEndMin
        ) {
            val now = java.time.LocalTime.now()
            val m = now.hour * 60 + now.minute
            val qStart = settings.prophetQuietStartMin
            val qEnd = settings.prophetQuietEndMin
            val inWindow = if (qStart < qEnd) m >= qStart && m < qEnd else m >= qStart || m < qEnd
            if (inWindow) return
        }

        // الصوت: الخدمة الأمامية أولاً — وإن اعتصرها الجهاز فالبديل
        // المباشر بعُدْلةِ استيقاظٍ يكفي الصوتَ القصير (v1.87)
        val started = runCatching {
            val service = Intent(context, ProphetReminderService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(service)
            } else {
                context.startService(service)
            }
        }.isSuccess
        if (!started) playInline(context)
    }

    /**
     * تشغيلٌ مباشرٌ داخل المستقبِل — بديل الخدمة الأمامية على الأجهزة
     * التي تقيّد بدءها من الخلف: عُدْلةُ استيقاظٍ تُحمل حتى نهاية
     * الصوت القصير ثم تُفرَج فوراً.
     */
    private fun playInline(context: Context) {
        val wake = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "noor:prophet_reminder")
        wake?.acquire(20_000L)
        runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(
                    context,
                    android.net.Uri.parse(
                        "android.resource://${context.packageName}/${R.raw.prophet_reminder}",
                    ),
                )
                setOnCompletionListener { player ->
                    player.release()
                    wake?.release()
                }
                prepare()
                // **أعلى مستوى صوت** (توجيه المالك 2027-01-01)
                runCatching { setVolume(1f, 1f) }
                start()
            }
        }.onFailure {
            wake?.release()
        }
    }

    companion object {
        const val ACTION = "com.sawan4art.noor.PROPHET_REMINDER"
    }
}
