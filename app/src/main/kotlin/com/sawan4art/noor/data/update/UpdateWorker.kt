package com.sawan4art.noor.data.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * فاحص الخلفية الدوري — **v1.96 بلاغ المالك: «بالنسبه للتحديث التلقائي
 * لا يتم الا اءا فتحت التطبيق انا عايز التحديث يتم حتى مع اغلاق التطبيق»**
 * — كان كل ١٢ ساعةً بسياسة KEEP فالجدولةُ القديمة لا تتحدّث أبداً وكانت
 * الدورة نادراً ما تلتقط النسخ؛ صار الفحص كل ساعتين بسياسة UPDATE فتتحدّث
 * الجدولة مع كل إصدار، فيكتشف النسخة ويشعَر بها وينزّلها صامتاً لمن فعل
 * التنزيل التلقائي حتى والتطبيق مغلق تماماً.
 */
class UpdateWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        // دفاعٌ إن نُادي العامل قبل مرور التطبيق على init في إقلاع العملية
        UpdateManager.init(applicationContext)
        UpdateManager.backgroundCheck()
        Result.success()
    } catch (_: Exception) {
        // فشل شبكة عابر — نعيد لاحقاً بسياسة الرجوع الافتراضية
        Result.retry()
    }

    companion object {
        private const val WORK_NAME = "noor_update_check"
        private const val PERIOD_HOURS = 2L

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<UpdateWorker>(PERIOD_HOURS, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                // UPDATE لا KEEP: القيمةُ الجديدة للدورة تُطبَّق مع كل
                // إصدارٍ بدل البقاء على جدولة v1.89 القديمة للأبد
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}
