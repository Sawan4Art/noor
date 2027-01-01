package com.sawan4art.noor

import android.app.Application
import com.sawan4art.noor.data.mushaf.AyahAudioCache
import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import com.sawan4art.noor.data.update.UpdateManager
import com.sawan4art.noor.data.update.UpdateNotifier
import com.sawan4art.noor.data.update.UpdateWorker
import com.sawan4art.noor.util.CrashLog
import kotlinx.coroutines.launch

/**
 * منصة التطبيق — تهيئة قناة إشعارات التحديث وجدولة الفاحص الدوري
 * ومدير التحديثات مرة واحدة لكل عملية (كلها عملية رخيصة ومعرّفة idempotent).
 *
 * (alpha53) الصفحات كلها مرفق داخل التطبيق فلا محمّل صور شبكة بعدما —
 * محمّل Coil الذي كان يخزّن صفحات المصحف من الشبكة حُذف من الأصل،
 * والصفحات تُقرأ من مرفقات الجهاز نفسه في لمح البصر بلا إنترنت.
 *
 * (alpha61) **دفتر الأعطال**: بلاغ المالك المتكرر «زر إعدادات الخطبة
 * يحدث له جلتش ثم يغلق التطبيق» أعادَنا ثلاثَ مرات دون أثرٍ للسبب
 * على جهازه — فأصبح كل انهيارٍ غير متوقع يُكتَب سطرُه الأخير كاملاً
 * في [CrashLog]، وزر «تقرير آخر عطل» في الإعدادات يشاركه بالبريد
 * فنرى الجذر الحقيقي من أول بلاغٍ قادم بدل تخمينٍ أعمى.
 */
class NoorApplication : Application() {

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // تثبيت حجم العرض ومقياس الخط على مستوى العملية (v1.87 بلاغ
        // المالك): أي تغييرٍ لإعدادات الهاتف والنظام يعيد توزيع
        // الإعدادات هنا يُسوَّى فوراً إلى القيم الثابتة للتطبيق
        runCatching {
            newConfig.fontScale = BaseActivity.NOOR_FONT_SCALE
            newConfig.densityDpi = android.util.DisplayMetrics.DENSITY_DEVICE_STABLE
        }
    }

    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        // **مرآة الثيم المتزامنة** (توجيه المالك 2027-01-01 البند ١) —
        // قراءة الوضع المحفوظ **قبل أول رسمٍ للواجهة** كي تولد حالة
        // التركيب الابتدائية من الثيم المحفوظ لا الافتراضي فلا ومضةٍ
        // عند فتح التطبيق
        com.sawan4art.noor.data.ThemeSnapshot.load(this)
        UpdateManager.init(this)
        UpdateNotifier.ensureChannel(this)
        UpdateWorker.schedule(this)
        // v1.102 — عدّاد التثبيت المجهول: نداءٌ صامتٌ واحدٌ عند أول
        // تشغيلٍ بعد التثبيت (بلا أي بياناتٍ شخصية — إفصاحٌ كاملٌ في
        // سياسة الخصوصية)، والرابط فارغٌ فلا اتصالً حتى يضبطه المالك
        com.sawan4art.noor.data.telemetry.InstallPing.pingIfFirstLaunch(this)
        // الطابور الدائم لأصوات الشيوخ (alpha63) — لو ماتت العملية وسط
        // تنزيلٍ (إغلاق من الريسنتس أو إعادة تشغيل الجهاز) كان التنزيل
        // يموت صامتاً فيبدو «بعض الأصوات لا تُنزَّل»؛ الآن كل إدخالٍ في
        // الطابور يُستأنف وحده من إقلاع التطبيق من حيث توقف
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            runCatching { QuranAudioLibrary.resumePending(this@NoorApplication) }
        }
        // الذاكرة الذكية للتلاوة (بلاغ المالك ٢٠٢٦-١١-١٢) — جردٌ أوليٌّ
        // لإحصائها وتطبيقُ سياسة الإخلاء (سقف ٢٫٥ غيغابايت، الأقدم
        // استعمالاً يمضي أولاً) إن تجاوزها المخزن في جلسةٍ سابقة
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            runCatching { AyahAudioCache.init(this@NoorApplication) }
        }
        // **التسخين المسبق لمكتبة الأحداث (درس انهيار تبويب الأحداث في
        // مسودة 2.5.3)**: نسخ أصل القاعدة ٨٢MB وفحص مخططها كان يقع كله
        // عند أول ضغطةٍ على التبويب (تجميدٌ قصير ثم جلتش) — الآن يُقام
        // بخلفية إقلاع العملية فيجد المستخدم المكتبة جاهزةً حين يضغطها
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            runCatching { com.sawan4art.noor.data.hadith.HadithDatabase.prewarm(this@NoorApplication) }
        }
    }
}
