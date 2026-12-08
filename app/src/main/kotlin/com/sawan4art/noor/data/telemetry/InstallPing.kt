package com.sawan4art.noor.data.telemetry

import android.content.Context
import android.os.Build
import com.sawan4art.noor.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * **عدّاد التثبيت المجهول** (v1.102 — بلاغ المالك: «كل ما التطبيق يتم
 * تثبيته على هاتف يرسل رسالة للإيميل الخاص بي بان هناك مستخدم جديد
 * … طبعا بدون ظهور اي اشارة او اشعار بتلك الرساله الرساله دي لاغراض
 * المعرفه فقط عدد المستخدمين»).
 *
 * العقد: نداءٌ **صامتٌ واحد** عند أول تشغيلٍ بعد التثبيت — بلا أي
 * إشعارٍ ولا واجهةٍ ولا انتظارٍ للمستخدم، وبلا **أي بياناتٍ شخصية**:
 * معرّفٌ عشوائيٌّ يُولَّد محلياً (لا IMEI ولا معرّف إعلانات ولا
 * حساب)، ورقم إصدار أندرويد، ورقم إصدار التطبيق. الجهاز المستقبِل
 * هو سكريبت Google Apps Script يملكه المالك نفسه — يكتب صفّاً في
 * جدول بياناته ويرسل له بريداً بالعدد الحالي، ويمكنه رؤيته في
 * [سياسة الخصوصية](https://sawan4art.github.io/noor/privacy.html)
 * حيث أُفصِح عنه بالاسم.
 *
 * الرابط يُضبط هنا في [ENDPOINT] بعد أن ينشئ المالك السكريبت — فارغٌ
 * يعني العدّادُ موقوفٌ تماماً ولا أي اتصالٍ يحدث.
 */
object InstallPing {

    /** رابط Web App الخاص بالسكريبت — يملؤه المالك بعد إنشائه (انظر السجل) */
    const val ENDPOINT = ""

    private const val PREFS = "noor_install_ping"
    private const val KEY_SENT = "sent"
    private const val KEY_ID = "install_id"

    /** نداء أول تشغيل — يُنادى من [com.sawan4art.noor.NoorApplication] مرةً لكل عملية */
    fun pingIfFirstLaunch(context: Context) {
        if (ENDPOINT.isBlank()) return
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SENT, false)) return
        // خيطٌ بسيطٌ منفصل — نداءٌ نارٌ منسيٌّ لا يعطّل الإقلاع ولا يهمّ
        // نتيجته الواجهة، والفشل صامتٌ (بلا إنترنتٍ سيُحاول إقلاعاً قادماً
        // لأن علم «أُرسل» لا يُكتب إلا عند نجاحٍ فعلي)
        Thread {
            runCatching {
                val installId = prefs.getString(KEY_ID, null)
                    ?: UUID.randomUUID().toString().also {
                        prefs.edit().putString(KEY_ID, it).apply()
                    }
                val body = JSONObject()
                    .put("installId", installId)
                    .put("android", Build.VERSION.RELEASE)
                    .put("appVersion", BuildConfig.VERSION_NAME)
                val conn = URL(ENDPOINT).openConnection() as HttpURLConnection
                try {
                    conn.requestMethod = "POST"
                    conn.connectTimeout = 8_000
                    conn.readTimeout = 8_000
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.outputStream.use { it.write(body.toString().toByteArray()) }
                    if (conn.responseCode in 200..299) {
                        prefs.edit().putBoolean(KEY_SENT, true).apply()
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }.start()
    }
}
