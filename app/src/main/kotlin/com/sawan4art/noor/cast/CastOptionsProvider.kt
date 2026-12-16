package com.sawan4art.noor.cast

import android.content.Context
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.framework.CastOptions
import com.google.android.gms.cast.framework.OptionsProvider
import com.google.android.gms.cast.framework.SessionProvider

/**
 * **v2.4.0 — مزوّد خيارات Google Cast** (المطلوب «ج» من حزمة البث:
 * استبدال بث الشاشة بـ Cast حقيقي للمحتوى). يُسجَّل في
 * AndroidManifest عبر
 * `com.google.android.gms.cast.framework.OPTIONS_PROVIDER_CLASS_NAME`
 * فيقرأ إطار Cast الإعدادات عند أول `CastContext.getSharedInstance`.
 *
 * - **معرّف المستقبِل الافتراضي** (Default Media Receiver): يشغّل
 *   الصوت بنفسه على التلفزيون ويُظهر اسمَ السورة والقارئ من
 *   Metadata — «التلفزيون يشغّل الصوت بنفسه» كما يطلب المالك،
 *   بلا تطبيقٍ مستقبِلٍ خاصٍ نحتاج نشره.
 * - **إيقاف تطبيق المستقبِل عند نهاية الجلسة** كي لا تبقى شاشة
 *   التلفزيون معلّقةً على جلسةٍ ميتة بعد «إنهاء البث».
 */
class CastOptionsProvider : OptionsProvider {

    override fun getCastOptions(context: Context): CastOptions {
        android.util.Log.i(TAG, "buildCastOptions: default media receiver")
        return CastOptions.Builder()
            .setReceiverApplicationId(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)
            .setStopReceiverApplicationWhenEndingSession(true)
            .build()
    }

    /** لا مزوّدات جلساتٍ إضافية — المستقبِل الافتراضي يكفي تلاوةَ الصوت */
    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider>? = null

    companion object {
        private const val TAG = "NoorCast"
    }
}
