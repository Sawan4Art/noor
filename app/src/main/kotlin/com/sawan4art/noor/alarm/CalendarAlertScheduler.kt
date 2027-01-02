package com.sawan4art.noor.alarm

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.sawan4art.noor.MainActivity
import com.sawan4art.noor.R
import com.sawan4art.noor.data.SettingsRepository
import com.sawan4art.noor.domain.calendar.CalendarAlert
import com.sawan4art.noor.domain.calendar.CalendarAlerts
import com.sawan4art.noor.domain.prayer.PrayerMath
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * **جدولة تنبيهات التقويم** (توجيه المالك 2027-01-02 — البند ١-هـ):
 * كل تنبيهٍ ضبطه المستخدم ليومٍ من التقويم يسجَّل منبهَ دقةٍ مستقلٍّ
 * يدقّ في موعده حتى لو التطبيق مقفول والهاتف نائم — بنفس معيار
 * المنبهات الحرجة [AlarmScheduler.setCriticalAlarm] المجرَّب في الأذان.
 *
 * - موعد الدق يُحسب من مواقيت صلوات يوم التنبيه بموقع المستخدم
 *   وطريقة الحساب المحفوظة ([CalendarAlerts.triggerAt]) — «قبل أذان
 *   الفجر بـ١٥ دقيقة» ليومٍ قادمٍ تدق على فجر ذلك اليوم الحقيقي.
 * - إعادة الجدولة تحدث عند أي تغييرٍ في التنبيهات، وعند فتح التطبيق،
 *   وبعد إعادة تشغيل الهاتف (من BootReceiver) — والتنبيهات الماضية
 *   تُسقط من الجدولة بلا حذفٍ من مخزنها كي تظل سجلّاً يعرضه التقويم.
 * - نطاق أرقام الطلبات مستقلٌّ تماماً (٧١٠٠+) عن نطاقات الأذان
 *   (٣٠٠٠+/٥٢٠٠+) وتذكير النبي فلا إلغاءٌ يلمس غيره.
 */
object CalendarAlertScheduler {

    /** نطاق طلبات منبهات التنبيهات — ٦٤ فتحةً تكفي سنةً من المناسبات */
    private const val FIRST_REQUEST_CODE = 7100
    private const val SLOTS = 64

    /** إعادة جدولة كل تنبيهات التقويم القادمة — آمنة الاستدعاء من أي مكان */
    fun reschedule(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // إلغاء المنبهات القديمة أولاً — النطاق ثابت فالإلغاء الشامل مضمون
        for (code in FIRST_REQUEST_CODE until FIRST_REQUEST_CODE + SLOTS) {
            am.cancel(pendingIntent(context, code, ""))
        }

        val settings = kotlinx.coroutines.runBlocking {
            runCatching { SettingsRepository(context).settingsOnce() }.getOrNull()
        } ?: return

        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        var slot = 0
        for (alert in settings.calendarAlerts) {
            if (slot >= SLOTS) break
            val trigger = runCatching { triggerOf(alert, settings, zone, now) }.getOrNull() ?: continue
            val pi = pendingIntent(context, FIRST_REQUEST_CODE + slot, alert.id)
            AlarmScheduler.setCriticalAlarm(context, am, trigger.toInstant().toEpochMilli(), pi)
            slot++
        }
    }

    /**
     * موعد دقّ تنبيهٍ واحد — مواقيت صلوات يومه تُحسب لحظة الجدولة
     * بموقع المستخدم وطريقة الحساب، والماضي يعود بقيمةٍ فارغةٍ فلا جدولة.
     */
    private fun triggerOf(
        alert: CalendarAlert,
        settings: com.sawan4art.noor.data.NoorSettingsState,
        zone: ZoneId,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        val date: LocalDate = alert.date
        val times = PrayerMath.compute(
            date = date,
            lat = settings.latitude,
            lng = settings.longitude,
            zone = zone,
            method = settings.method,
            isHanafi = settings.isHanafi,
        )
        val byKey = PrayerTimeKey.entries.associateWith { times[it] }
            .mapKeys { it.key.name }
        val trigger = CalendarAlerts.triggerAt(alert, byKey) ?: return null
        return trigger.takeIf { it.isAfter(now) }
    }

    /** نية المستقبِل — تحمل معرّف التنبيه واسمه ليقرأهما المستقبِل عند الدقّ */
    private fun pendingIntent(context: Context, code: Int, alertId: String): PendingIntent {
        val intent = Intent(context, CalendarAlertReceiver::class.java)
            .setAction(CalendarAlertReceiver.ACTION_CALENDAR_ALERT)
            .putExtra(CalendarAlertReceiver.EXTRA_ALERT_ID, alertId)
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/**
 * **مستقبِل تنبيهات التقويم** — يدقّ في موعد التنبيه فينشر إشعاراً
 * باسمه ووصفه ووقت يومه، وضغطة الإشعار تفتح التطبيق. ولا يعتمد على
 * فتح التطبيق بعده: عند الدقّ يعيد جدولة ما بقي من تنبيهاتٍ قادمةٍ
 * فتبقى السلسلة حيةً ولو قُتلّت العملية (نمط تذكير النبي الذاتي).
 */
class CalendarAlertReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CALENDAR_ALERT) return
        val alertId = intent.getStringExtra(EXTRA_ALERT_ID).orEmpty()

        // التجديد الذاتي أولاً — ما بقي من تنبيهاتٍ قادمةٍ يُعاد جدولته
        runCatching { CalendarAlertScheduler.reschedule(context) }

        val settings = kotlinx.coroutines.runBlocking {
            runCatching { SettingsRepository(context).settingsOnce() }.getOrNull()
        } ?: return
        val alert = settings.calendarAlerts.firstOrNull { it.id == alertId } ?: return
        postNotification(context, alert)
    }

    /** إشعار التنبيه — أهمية عاليةٍ وبصوتٍ واهتزازٍ كمنبه، وضغطه يفتح التطبيق */
    private fun postNotification(context: Context, alert: CalendarAlert) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "تنبيهات التقويم والمناسبات",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "تنبيهات الأيام والمناسبات المضبوطة من التقويم"
                    setSound(null, null)
                    enableVibration(true)
                },
            )
        }
        // نص يوم التنبيه — «السبت ٥ يناير ٢٠٢٧» بالأرقام الهندية
        val dayText = runCatching {
            val d = alert.date
            com.sawan4art.noor.util.Hijri.arabicDigits(
                "${com.sawan4art.noor.util.Hijri.dayNameAr(d)} ${d.dayOfMonth} ${d.monthValue} ${d.year}",
            )
        }.getOrDefault("")
        val title = alert.label.ifBlank { "تنبيه التقويم" }
        val text = buildString {
            if (dayText.isNotBlank()) append(dayText).append(" — ")
            append(CalendarAlerts.describe(alert))
        }
        val openPi = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_update)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        // هوية الإشعار مشتقة من المعرّف فلا تنهار تنبيهاتٌ متقاربةٌ فوق بعضها
        runCatching { nm.notify(NOTIFY_BASE + (alert.id.hashCode() and 0x7FFFFFFF) % 400, notification) }
    }

    companion object {
        const val ACTION_CALENDAR_ALERT = "com.sawan4art.noor.action.CALENDAR_ALERT"
        const val EXTRA_ALERT_ID = "alert_id"
        private const val CHANNEL_ID = "calendar_alerts"
        private const val NOTIFY_BASE = 8300
    }
}
