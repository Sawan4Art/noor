package com.sawan4art.noor.domain.khutbah

import android.content.Context

/**
 * **تفضيلات شريط أدوات محرر الخطبة** — توجيه المالك 2026-12-31:
 * (٣) «أضف إمكانية ترتيب أزرار الشريط السفلي بالضغط المطول ثم السحب
 * والإفلات، مع حفظ الترتيب تلقائياً» و(٥) «زر لتغيير حجم الخط، مع
 * حفظ الحجم المختار تلقائياً».
 *
 * التخزين SharedPreferences صغيرٌ مستقلٌّ داخل قسم الخطبة نفسه — لا
 * لمسَ لـDataStore العام ولا لأي مفتاحٍ موجودٍ فلا خطرٌ على أي قسمٍ
 * آخر، والمنطق النقي ([sanitizeOrder] و[move] و[nearestFontSp])
 * مُختبرٌ بالوحدة في KhutbahToolbarPrefsTest.
 */
object KhutbahToolbarPrefs {

    /** اسم ملف التفضيلات الخاص بالمحرر — مستقلٌّ تماماً عن كل التخزين الحالي */
    private const val PREFS_NAME = "noor_khutbah_toolbar"

    /** مفتاح ترتيب الأزرار — قيمته معرّفاتٌ مفصولةٌ بفواصل */
    private const val KEY_ORDER = "toolbar_order"

    /** مفتاح حجم خط المحرر بالـsp */
    private const val KEY_FONT_SP = "editor_font_sp"

    // معرّفات أزرار الشريط السفلي — الثمانية المعتمدة

    const val ACTION_HELP = "help"
    const val ACTION_INTRO = "intro"
    const val ACTION_CONCLUSION = "conclusion"
    const val ACTION_TRANSFORM = "transform"
    const val ACTION_IMAGE = "image"
    const val ACTION_FONT_SIZE = "fontsize"
    const val ACTION_SHOW = "show"
    const val ACTION_SAVE = "save"

    /**
     * الترتيب الافتراضي للثمانية — نفس ترتيب التصميم الحالي ثم زر حجم
     * الخط بين «صورة» و«عرض» (السطر الذي يعلو سطر الرموز كما أمر المالك).
     */
    val DEFAULT_ORDER: List<String> = listOf(
        ACTION_HELP,
        ACTION_INTRO,
        ACTION_CONCLUSION,
        ACTION_TRANSFORM,
        ACTION_IMAGE,
        ACTION_FONT_SIZE,
        ACTION_SHOW,
        ACTION_SAVE,
    )

    /** أحجام خط المحرر المسموحة بالـsp — والافتراضي الأول */
    val FONT_SIZES: List<Float> = listOf(14f, 16f, 18f, 20f)

    /** حجم خط المحرر الافتراضي — كما كان التصميم قبل الميزة */
    const val DEFAULT_FONT_SP = 14f

    /** حدّ أدنى وأقصى معقول للحجم — يحمي من قيمٍ فاسدةٍ في المخزن */
    private const val FONT_MIN_SP = 10f
    private const val FONT_MAX_SP = 26f

    /**
     * **تنقية ترتيبٍ محفوظٍ** — منطقٌ نقيٌّ مُختبرٌ بالوحدة: المجهول
     * يُسقَط، والمكرر يُحذف، والناقص يُعاد بترتيبه الافتراضي في ذيل
     * القائمة، والفارغة أو الفاسدة تعود بالافتراضي كاملاً — فلا يُفقد
     * زرٌّ أبداً ولا يظهر زرٌّ مكررٌ مهما كان المحفوظ.
     */
    fun sanitizeOrder(
        saved: List<String>?,
        defaults: List<String> = DEFAULT_ORDER,
    ): List<String> {
        if (saved.isNullOrEmpty()) return defaults.toList()
        val cleaned = saved.distinct().filter { it in defaults }
        return cleaned + defaults.filter { it !in cleaned }
    }

    /**
     * **نقل عنصرٍ داخل قائمة الترتيب** — المنطق النقي الذي ينفذه السحب:
     * الفهرس يُقصَّ داخل الحدود فلا استثناءً مهما طال السحب، والقيمة
     * نفسها عند الفهارس المتساوية.
     */
    fun move(list: List<String>, fromIndex: Int, toIndex: Int): List<String> {
        if (list.isEmpty()) return list
        val from = fromIndex.coerceIn(0, list.size - 1)
        val to = toIndex.coerceIn(0, list.size - 1)
        if (from == to) return list.toList()
        val mutable = list.toMutableList()
        val item = mutable.removeAt(from)
        mutable.add(to, item)
        return mutable
    }

    /**
     * **تقريب حجمٍ محفوظٍ إلى المسموح** — القيم الفاسدة (صفرٌ أو سالبٌ
     * أو NaN أو خارج السقف) تُقصَّ للحدود ثم تُقرَّب لأقرب حجمٍ معتمدٍ
     * فلا يفشل المحرر مهما كان المخزن.
     */
    fun nearestFontSp(raw: Float, allowed: List<Float> = FONT_SIZES): Float {
        if (allowed.isEmpty()) return DEFAULT_FONT_SP
        val clamped = if (raw.isNaN()) DEFAULT_FONT_SP else raw.coerceIn(FONT_MIN_SP, FONT_MAX_SP)
        return allowed.minByOrNull { kotlin.math.abs(it - clamped) } ?: DEFAULT_FONT_SP
    }

    /** قراءة الترتيب المحفوظ — لا شيءٍ محفوظ يعود بلا قيمةٍ */
    fun loadOrder(context: Context): List<String>? {
        return runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ORDER, null)
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
        }.getOrNull()
    }

    /** حفظ الترتيب تلقائياً بعد كل إفلاتٍ للزر — الفشل لا يُرمى */
    fun saveOrder(context: Context, order: List<String>) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ORDER, order.joinToString(","))
                .apply()
        }
    }

    /** قراءة الحجم المحفوظ — لا شيءٍ محفوظ يعود بالافتراضي */
    fun loadFontSp(context: Context): Float {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getFloat(KEY_FONT_SP, DEFAULT_FONT_SP)
            nearestFontSp(raw)
        }.getOrDefault(DEFAULT_FONT_SP)
    }

    /** حفظ الحجم تلقائياً لحظة الاختيار — الفشل لا يُرمى */
    fun saveFontSp(context: Context, sp: Float) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_FONT_SP, nearestFontSp(sp))
                .apply()
        }
    }
}
