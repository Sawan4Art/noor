package com.sawan4art.noor.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sawan4art.noor.data.SettingsRepository

/**
 * مستقبِل تذكير الصلاة على النبي ﷺ — v1.86 (بلاغ المالك: «في قسم عام
 * هنظيف زر تفعيل تذكير الصلاه على النبي الزر ده هيصدر صوت صلي على
 * محمد المشهور و عند تفعيل الزر يمكن للمستخدم كتابه اي وقت مثلا كل
 * ساعه يتم اصدار الصوت و هكذا حريه المستخدم في تغيير الفاصل الزمني»):
 *
 * دقةُ المنبه تشغّل الخدمةَ الأماميةَ البسيطةَ فيصدَر الصوت ولو الجهاز
 * نائم، وتجدول ما بعدها بالفاصل الزمني المختار لحظة الدقّ من الإعدادات
 * (فأي تغييرٍ للمفتاح أو الفاصل لحظةٍ قبل الدقّ يعمل فوراً) — ذاتيُّ
 * التجديد فلا ينقطع ما دام المفتاح مفعّلاً، والإقلاعُ من جديد يجدوله
 * AlarmScheduler.reschedule عبر مستقبِل الإقلاع.
 */
class ProphetReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return

        // قراءة الإعدادات لحظة الدقّ — مفتاحٌ مطفأٌ لا يصوت ولا يجدول
        val settings = runCatching {
            kotlinx.coroutines.runBlocking { SettingsRepository(context).settingsOnce() }
        }.getOrNull()
        if (settings == null || !settings.prophetReminderEnabled) return

        // الصوت عبر خدمةٍ أماميةٍ صغيرةٍ كي لا يُنمَت وسيطَ الصوتِ وسطَ الليل
        runCatching {
            val service = Intent(context, ProphetReminderService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(service)
            } else {
                context.startService(service)
            }
        }

        // التجديد الذاتي: ما بعدها بالفاصل المختار نفسه من الإعدادات الحية
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
            if (am != null) {
                val pi = AlarmScheduler.prophetPendingIntent(context)
                val at = System.currentTimeMillis() + settings.prophetReminderMinutes * 60_000L
                AlarmScheduler.setExactSafelyPublic(am, at, pi)
            }
        }
    }

    companion object {
        const val ACTION = "com.sawan4art.noor.PROPHET_REMINDER"
    }
}
