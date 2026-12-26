package com.sawan4art.noor.data.khutbah

import android.content.Context
import com.sawan4art.noor.data.hadith.HadithDatabase
import com.sawan4art.noor.data.mushaf.MushafDb
import com.sawan4art.noor.domain.khutbah.KhutbahShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * مصدر اختصارات الخطبة الحي — يصل الوحدة النقية [KhutbahShortcut]
 * بقواعد التطبيق: الآيات من [MushafDb] (الخط العثماني المشكّل KFGQPC
 * وعدّ آيات كل سورة) والأحاديث من مكتبة الأحاديث (Room) بنصّها
 * وترقيمها واسم كتبها الرسمي — والقراءة كلها على نُقل الخلفية.
 *
 * أمر المالك 2026-12-26: «للآيات كل آية بين ﴿ ﴾ بالخط العثماني المشكّل
 * (KFGQPC من MushafDb)، للأحاديث كل حديث بين « » (من hadiths.db)».
 */
object KhutbahShortcutResolver {

    /** مصدر الآيات الحي — قراءات متزامنة آمنة على قاعدة المصحف */
    class AyahSource(private val context: Context) : KhutbahShortcut.AyahProvider {
        override fun text(surah: Int, ayah: Int): String? = MushafDb.ayahText(context, surah, ayah)
        override fun count(surah: Int): Int = MushafDb.surahAyahCount(context, surah)
    }

    /**
     * تحضير مصدر الأحاديث مسبقاً — كلُّ وصولٍ إلى Room هو `suspend`
     * فتُحمَّل نصوصُ أرقام الاختصارات وحدودُ كتبها دفعةً واحدةً على
     * نُقل الخلفية ثم يتحوّل النصُّ المتزامن منها بلا أي انتظارٍ داخل
     * التحويل (أمر المالك: «الأحاديث كل حديث بين « » من hadiths.db»).
     */
    suspend fun loadHadiths(
        context: Context,
        refs: List<KhutbahShortcut.Ref>,
    ): KhutbahShortcut.PreloadedHadiths = withContext(Dispatchers.IO) {
        val dao = HadithDatabase.get(context).hadithDao()
        val texts = HashMap<String, HashMap<Int, String>>()
        val maxes = LinkedHashMap<String, Int?>()
        for (key in refs.mapNotNull { it.bookKey }.toSet()) {
            maxes[key] = dao.maxHadithNumber(key)
        }
        for (ref in refs) {
            val key = ref.bookKey ?: continue
            val book = texts.getOrPut(key) { HashMap() }
            for (n in ref.numbers.first()..ref.numbers.last()) {
                if (n in book) continue
                book[n] = dao.byBookAndNumber(key, n.toString())?.text_ar.orEmpty()
            }
        }
        KhutbahShortcut.PreloadedHadiths(
            texts.mapValues { it.value.toMap() },
            maxes,
        )
    }

    /** فهرس أسماء الكتب المطبَّعة من القاعدة الحية — للمطابقة النقية */
    suspend fun bookIndex(context: Context): Map<String, Pair<String, String>> =
        withContext(Dispatchers.IO) {
            KhutbahShortcut.buildBookIndex(
                HadithDatabase.get(context).hadithDao().books().map { it.book_key to it.name_ar },
            )
        }
}
