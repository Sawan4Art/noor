package com.sawan4art.noor.ui.mushaf

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.IBinder
import android.view.Display
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.sawan4art.noor.MainActivity
import com.sawan4art.noor.util.CrashLog

/**
 * **v2.1.8 — بث عرض التلفاز إلى شاشةٍ خارجية** — بلاغ المالك: «عند بث
 * شاشة الهاتف على شاشة أخرى في وضع عرض التلفاز اسمح بعرض شاشة التلفاز
 * والصوت مع إمكانية الخروج من التطبيق بحيث المستخدم يستخدم الهاتف عادياً
 * والبث يعمل على شاشة التلفاز».
 *
 * التنفيذ بنافذة **`TYPE_PRESENTATION` على الشاشة الثانوية** يملكها
 * هذه الخدمة الأمامية فتبقى حيّةً رغم خروج التطبيق للمقدمة أو حتى
 * إلى غيره: القارئ يفتح المصحف أو أيّ تطبيقٍ آخر على الهاتف، وشاشة
 * التلفاز الخارجية (Chromecast عبر الشاشة الثانية / HDMI / محولات
 * الشاشات الثانوية) تعرض نفس تصميم عرض التلفاز بآيته الحيّة من
 * [TvLiveAyah] — والصوت تلاوةُ المصحف تعمل كعادتها.
 *
 * الإيقاف من مفتاح «بث العرض على شاشة خارجية» بالإعدادات أو من زر
 * الإيقاف في إشعار الخدمة.
 */
class TvCastService : Service() {

    private var presentation: TvCastPresentation? = null
    private var lifecycle: CastLifecycle? = null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = attach()
        override fun onDisplayRemoved(displayId: Int) = attach()
        override fun onDisplayChanged(displayId: Int) {}
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        (getSystemService(DISPLAY_SERVICE) as DisplayManager)
            .registerDisplayListener(displayListener, null)
    }

    override fun onDestroy() {
        detach()
        (getSystemService(DISPLAY_SERVICE) as DisplayManager)
            .unregisterDisplayListener(displayListener)
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            detach()
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFY_ID, buildNotice())
        attach()
        return START_STICKY
    }

    /** ربط النافذة بالشاشة الثانوية الأولى المتاحة — أو فكُّها إن زالت */
    private fun attach() {
        val dm = getSystemService(DISPLAY_SERVICE) as DisplayManager
        val display = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            .firstOrNull() ?: dm.getDisplays().firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }
        detach()
        if (display == null || display.isValid.not()) {
            Log.i("TvCastService", "لا شاشة ثانوية متاحة الآن — في انتظار onDisplayAdded")
            return
        }
        val owner = CastLifecycle().also { lifecycle = it }
        owner.start()
        val p = TvCastPresentation(this, display, owner)
        try {
            p.show()
            presentation = p
            Log.i("TvCastService", "نافذة العرض رُبطت بالشاشة الثانوية ${display.displayId}")
        } catch (e: Exception) {
            // v2.4.0 — كانت catch فارغةً تُخفي سبب الجلتش؛ الآن يُسجَّل
            // والرسالة تُعرَض والخدمة تعيش (قاعدة المالك: بلا كتمٍ للخطأ)
            Log.w("TvCastService", "فشل عرض النافذة على الشاشة الثانوية", e)
            CrashLog.breadcrumb("TvCastService: فشل Presentation: ${e.javaClass.simpleName}: ${e.message}")
            Toast.makeText(
                this,
                "تعذّر إظهار العرض على الشاشة الخارجية — تأكد من اتصال الشاشة وحاول من جديد",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun detach() {
        runCatching { presentation?.dismiss() }
        presentation = null
        lifecycle?.stop()
        lifecycle = null
    }

    private fun buildNotice(): Notification {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        // v2.4.0 — قنوات الإشعار على ٢٦+ فقط؛ أندرويد 7 (٢٤-٢٥) كان
        // ينهار هنا بوصولٍ غير مُفحَص لNotificationChannel (سببٌ حقيقيّ
        // للخروج عند تفعيل البث على API 24/25)
        if (android.os.Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "بث العرض", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "بث عرض التلفاز على الشاشة الخارجية"
                },
            )
        }
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, TvCastService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = if (android.os.Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("بث عرض التلفاز يعمل")
            .setContentText("العرض يبث على الشاشة الخارجية — ضغط لفتح التطبيق")
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 2,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .addAction(Notification.Action.Builder(null, "إيقاف البث", stop).build())
            .setOngoing(true)
            .build()
    }

    /** مالك دورة الحياة للنافذة خارج نشاطٍ — شرط ComposeView */
    private class CastLifecycle : LifecycleOwner, SavedStateRegistryOwner {
        private val controller = SavedStateRegistryController.create(this)
        private val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: androidx.savedstate.SavedStateRegistry
            get() = controller.savedStateRegistry
        fun start() {
            controller.performAttach()
            controller.performRestore(null)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        fun stop() = registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }

    /**
     * نافذة العرض على الشاشة الثانوية — نفس واجهة عرض التلفاز بتصميمه
     * المحفوظ وآيته الحيّة، وتتبع التلاوة تلقائياً عبر [TvLiveAyah].
     */
    private class TvCastPresentation(
        outer: Context,
        display: Display,
        private val owner: CastLifecycle,
    ) : android.app.Presentation(outer, display) {

        override fun onCreate(savedInstanceState: android.os.Bundle?) {
            super.onCreate(savedInstanceState)
            val view = ComposeView(context)
            view.setViewTreeLifecycleOwner(owner)
            view.setViewTreeSavedStateRegistryOwner(owner)
            view.setContent { TvCastScreen() }
            setContentView(view)
        }

        @Composable
        private fun TvCastScreen() {
            TvBroadcastScreen(
                initialAyah = TvLiveAyah.ayah ?: TvLiveAyah.stagedAyah,
                playing = TvLiveAyah.playing,
                hasRealPlayer = TvLiveAyah.hasRealPlayer,
                onPlayPause = { TvLiveAyah.onPlayPause?.invoke() },
                onClose = { detachExternal() },
            )
        }

        private fun detachExternal() {
            runCatching { dismiss() }
        }
    }

    companion object {
        const val ACTION_STOP = "com.sawan4art.noor.TV_CAST_STOP"
        private const val CHANNEL = "tv_cast"
        private const val NOTIFY_ID = 4002

        /**
         * **v2.5.0 — فحص شاشةٍ خارجيةٍ متاحة** — يُستخدم من زر الشاشة
         * الخارجية داخل شاشة TV: إن وُجدت شاشةٌ ثانويةٌ (Presentation
         * / HDMI / محوّل) صار البث ممكنًا فورًا، وإن لم توجد فالتلميح
         * الخفيف يكفي والوضع المحلي يظل عاملاً بلا أي حجب.
         */
        fun hasSecondaryDisplay(context: Context): Boolean {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                ?: return false
            val presentation = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            if (presentation.isNotEmpty()) return true
            return dm.getDisplays().any { it.displayId != Display.DEFAULT_DISPLAY && it.isValid }
        }

        /** بدء البث — من مفتاح الإعدادات */
        fun start(context: Context) {
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(Intent(context, TvCastService::class.java))
                } else {
                    context.startService(Intent(context, TvCastService::class.java))
                }
            }
        }

        /** إيقاف البث */
        fun stop(context: Context) {
            context.startService(
                Intent(context, TvCastService::class.java).setAction(ACTION_STOP),
            )
        }
    }
}
