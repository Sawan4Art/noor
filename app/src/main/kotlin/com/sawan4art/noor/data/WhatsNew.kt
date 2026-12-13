package com.sawan4art.noor.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.whatsNewStore by preferencesDataStore(name = "whatsnew")

/**
 * **v2.1.7 — «ما الجديد» المضمّن بالنسخة نفسها** — بلاغ المالك: حوار
 * ما الجديد «تعرض بيانات قديمة دائماً» لأنه كان يجلب آخر إصدارٍ من
 * الشبكة (فيتأخر أو يعرض نسخاً سابقة، وحتى حوار فشل الفحص كان يفتح
 * محتوى مخزناً قديماً). الآلية الجديدة **متتفاعلة مع كل تحديث**:
 *
 * - ملخص النسخة نفسها يسافر **داخل APK** في `assets/whatsnew.txt`
 *   (يُحدَّث مع كل إصدار قسم CHANGELOG الخاص به) فمحتواه دقيقٌ دوماً.
 * - عند أول إقلاعٍ بعد تثبيت نسخةٍ جديدة (versionCode ≠ آخر نسخةٍ
 *   شاهدها المستخدم) يظهر الحوار مرةً واحدةً ثم يُعلَّم شاهداً.
 * - لا شبكة ولا تأخير ولا محتوى قديم إطلاقاً.
 */
object WhatsNew {

    private val LAST_SEEN = intPreferencesKey("last_seen_version_code")

    data class Entry(val versionName: String, val text: String)

    /** ملخص النسخة المثبتة إن لم تُشاهد بعد — وإلا null */
    suspend fun pending(context: Context): Entry? {
        val pm = context.packageManager
        val pkg = pm.getPackageInfo(context.packageName, 0)
        val code = if (android.os.Build.VERSION.SDK_INT >= 28) {
            pkg.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            pkg.versionCode
        }
        val seen = context.whatsNewStore.data.map { it[LAST_SEEN] ?: 0 }.first()
        if (seen == code) return null
        val text = runCatching {
            context.assets.open("whatsnew.txt").bufferedReader().use { it.readText() }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
        val name = pkg.versionName ?: ""
        return Entry(versionName = name, text = text.trim())
    }

    /** تعليم النسخة الحالية شاهدةً — لا يظهر الحوار ثانيةً */
    suspend fun markSeen(context: Context) {
        val pm = context.packageManager
        val pkg = pm.getPackageInfo(context.packageName, 0)
        val code = if (android.os.Build.VERSION.SDK_INT >= 28) {
            pkg.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            pkg.versionCode
        }
        context.whatsNewStore.edit { it[LAST_SEEN] = code }
    }
}
