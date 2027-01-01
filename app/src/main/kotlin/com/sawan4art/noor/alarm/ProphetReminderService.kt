package com.sawan4art.noor.alarm

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.IBinder
import com.sawan4art.noor.R

/**
 * خدمة تذكير الصلاة على النبي ﷺ — v1.86: خدمةٌ أماميةٌ صغيرةٌ تُشغّل
 * صوت «اللهم صلِّ وسلِّم على سيدنا محمد» كاملًا ثم تُوقف نفسها، مع
 * إشعارٍ هادئٍ يُنظَّف فور انتهاء الصوت — والخدمةُ الأماميةُ كي لا
 * يُنمَت النظامُ مشغّلَ الصوتِ ولو الجهاز نائمٌ بلا شاشة.
 */
class ProphetReminderService : Service() {

    private var player: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // قناة الإشعارات مضمونة — الخدمة قد تعمل قبل أي أذانٍ فالقناة
        // غير موجودةٍ بعد فيتجراهل الإشعار (v1.87)
        AlarmService.ensureChannels(this)
        // **v1.101 — حماية إعادة الدخول** (بلاغ المالك: تفعيلٌ وإغلاقٌ
        // متكرران يُخرجان التطبيق): إن أُعيد النداءُ على الخدمة وهي تعمل
        // فالمُشغّلُ القديمُ يُوقف ويُفرَج عنه قبل بناء الجديد — فلا
        // مثيلاتِ صوتٍ متداخلةٍ تتنافس على نفس المورد فيقتل التراكُم
        // العمليةَ
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        // عُدْلة استيقاظٍ جزئية (v1.88 — «شغالة حتى الهاتف مغلق»): الشاشة
        // المقفلة تُنيم المعالج فيسكت الصوت قبل نهايته — العُدْلة تحمل
        // المعالجَ حيّاً حتى نهاية التشغيل ثم تُفرَج في onDestroy
        runCatching {
            wake?.release()
            wake = (getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager)
                ?.newWakeLock(
                    android.os.PowerManager.PARTIAL_WAKE_LOCK,
                    "noor:prophet_service",
                )?.also { it.acquire(60_000L) }
        }
        startForeground(NOTIFICATION_ID, buildNotification())
        runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        // ستريم الإنذار كالأذان — يُسمع ولو الوضع صامتٌ
                        // أو اهتزاز (v1.87 بلاغ «الصوت لا يعمل»)
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(
                    this@ProphetReminderService,
                    android.net.Uri.parse("android.resource://$packageName/${R.raw.prophet_reminder}"),
                )
                setOnCompletionListener {
                    stopSelf()
                }
                prepare()
                // **أعلى مستوى صوت** (توجيه المالك 2027-01-01)
                runCatching { setVolume(1f, 1f) }
                start()
            }
        }.onFailure {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(): Notification {
        val openPi = android.app.PendingIntent.getActivity(
            this,
            0,
            Intent(this, com.sawan4art.noor.MainActivity::class.java),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        return androidx.core.app.NotificationCompat.Builder(this, AlarmService.NOTIFY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_update)
            .setContentTitle("تذكير الصلاة على النبي ﷺ")
            .setContentText("اللهم صلِّ وسلِّم على سيدنا محمد")
            .setContentIntent(openPi)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
            .setSound(null)
            .build()
    }

    override fun onDestroy() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        // فرجُ عُدْلة الاستيقاظ فوراً — الصوت انتهى فلا احتفاظٍ بالمعالج
        runCatching { wake?.release() }
        wake = null
        // تنظيف إشعار الخدمة الفورية — الصوت انتهى فلا بقاءَ للإشعار
        runCatching {
            (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(NOTIFICATION_ID)
        }
        super.onDestroy()
    }

    /** عُدْلة استيقاظ الصوت — حيّة أثناء التشغيل فقط (v1.88) */
    private var wake: android.os.PowerManager.WakeLock? = null

    companion object {
        private const val NOTIFICATION_ID = 4102
    }
}
