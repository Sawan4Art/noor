package com.sawan4art.noor.domain.permissions

import org.json.JSONObject

/**
 * بوابة الصلاحيات — عقل «متى نطلب؟» النقي (alpha57 — بلاغ المالك):
 *
 * «في مشكله مع كل فتح للتطبيق بيطلب اذن عدم الازعاج انا عايز طالما
 * الاوذنات كلها تعمل لا يطلب التطبيق الاذن مره اخرى الا اذا تم الغاء
 * اذونات منها … و لو حتى حدث المستخدم التطبيق ألا اذا طبعا اضفنا اذن
 * اخر مستقبلا».
 *
 * فالحالة لكل إذنٍ على حدة:
 * - **غير مسأل قطّ** (أول فتح، أو إذنٌ جديد أضفناه مستقبلاً) ← يُطلب.
 * - **ممنوح** (يعمل الآن) ← لا يُزاح أبداً حتى بعد أي تحديث.
 * - **مرفوض بلا سابقة منح**: الإشعارات والمنبهات الدقيقة تُعاد
 *   مطالبتُهما عند الفتح التالي لأنهما تؤثران في تنبيهات الصلاة؛ وإذن
 *   الموقع بالخلفية يُطلب فقط إذا كانت ميزة التحديد التلقائي مفعلة.
 *   أما الموقع أثناء الاستخدام وكامل الشاشة وعدم الإزعاج فلا يُلحّ فيها.
 * - **ممنوحٌ سابقاً ثم فُقد** (أوقفته إعدادات النظام) ← يُعاد طلبه
 *   مرةً واحدة، مع توضيح السبب والتوجيه للإعدادات إذا منع النظام
 *   ظهور نافذة الإذن مرة أخرى.
 *
 * الحالة تُخزَّن JSON في DataStore (إذنٌ سُئل؟ ممنوحٌ كان؟) ويُقرأ
 * عند كل فتح — والمنطق كله هنا نقيٌّ يُختبر بلا أندرويد.
 */
object PermissionGate {

    /** مفاتيح الأذونات المعروفة — إذنٌ جديد مستقبلاً = مفتاح جديد يُطلب مرة */
    val KEYS = listOf("location", "background_location", "notifications", "exact_alarm", "full_screen", "dnd")

    /**
     * صلاحيات أساسية لميزات مفعّلة: الإشعارات والمنبهات الدقيقة،
     * والموقع بالخلفية عند تشغيل التحديد التلقائي. رفضها يعيد التوضيح
     * والطلب في الفتح التالي؛ أما الصلاحيات الاختيارية فتبقى هادئة.
     */
    val RETRY_ON_DENIAL = setOf("notifications", "exact_alarm", "background_location")

    /** حالة الإذن الواحد */
    data class PermState(
        /** سُئل المستخدم عنه من قبل؟ */
        val asked: Boolean = false,
        /** كان ممنوحاً في آخر وضعٍ معروف؟ */
        val granted: Boolean = false,
    )

    /**
     * ما الذي يلزم طلبه الآن؟ — الحالة المخزنة × الوضع الحقيقي:
     * غيرُ مسألٍ يُطلب، وممنوحٌ سابقاً فُقد يُطلب، ورفضُ صلاحية التنبيه
     * المهمة يُعاد عرضه عند الفتح التالي؛ الاختيارية لا تُلحّ بعد الرفض.
     */
    fun decide(
        state: Map<String, PermState>,
        currentlyGranted: Map<String, Boolean>,
        keys: List<String> = KEYS,
        retryOnDenialKeys: Set<String> = RETRY_ON_DENIAL,
    ): List<String> =
        keys.filter { key ->
            val s = state[key] ?: PermState()
            val now = currentlyGranted[key] ?: false
            if (now) {
                false // يعمل — لا يُزاح أبداً
            } else {
                !s.asked || s.granted || key in retryOnDenialKeys // أول مرة/إذن جديد أو سُحب أو رفض إذن مهم
            }
        }

    /**
     * حفظ الحالة بعد سلسلة الطلب — لكل إذن: هل يعمل الآن؟ فالمعطي
     * يصير ممنوحاً، والرافض يُسجَّل مرفوضاً؛ decide يعيد طلب صلاحيات التنبيه المهمة فقط.
     */
    fun markAsked(
        state: Map<String, PermState>,
        keys: List<String>,
        currentlyGranted: Map<String, Boolean>,
    ): Map<String, PermState> {
        val next = state.toMutableMap()
        for (key in keys) {
            val now = currentlyGranted[key] ?: false
            next[key] = if (now) {
                PermState(asked = true, granted = true)
            } else {
                PermState(asked = true, granted = false)
            }
        }
        return next
    }

    fun toJson(state: Map<String, PermState>): String = JSONObject().apply {
        for (key in KEYS) {
            val s = state[key] ?: PermState()
            put(key, JSONObject().put("asked", s.asked).put("granted", s.granted))
        }
    }.toString()

    fun fromJson(raw: String?): Map<String, PermState> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            KEYS.mapNotNull { key ->
                if (!o.has(key)) return@mapNotNull null
                val p = o.getJSONObject(key)
                key to PermState(p.optBoolean("asked", false), p.optBoolean("granted", false))
            }.toMap()
        }.getOrDefault(emptyMap())
    }
}
