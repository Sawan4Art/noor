package com.sawan4art.noor.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * **البند ٦-ج — مستقبِل اكتمال التحديث**: أندرويد يبثّ ACTION_MY_
 * PACKAGE_REPLACED للتطبيق المُستبدَل وحده لحظة اكتمال التثبيت —
 * هنا يُحسم مصير الملف المعلَّق: كود المثبّت ≥ كود المعلَّق يعني أن
 * التثبيت اكتمل فعلاً فيُحذف الـAPK (من التنزيلات أو الداخلي) ويُلغى
 * الإشعار وتمسح بيانات المعلَّق، وما دون ذلك تثبيتٌ غير مكتمل فلا حذفَ.
 *
 * المستقبِل بلا تصديرٍ خارجي (بثٌّ نظاميٌّ محميٌّ يصل للتطبيق نفسه
 * حصراً)، ونفس العمل يؤديها نداء consumeIfInstalled عند أول فتحٍ
 * للنسخة الجديدة في UpdateManager.init — المستقبِل استباقٌ لحظيٌّ
 * كي لا يبقى الملف حتى الفتح التالي.
 */
class UpdateInstallCleanupReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        runCatching {
            UpdateInstallRecovery.consumeIfInstalled(context.applicationContext)
        }.onFailure { t ->
            Log.w("UpdateInstallCleanup", "تنظيف الملف المعلَّق بعد التحديث فشل", t)
        }
    }
}
