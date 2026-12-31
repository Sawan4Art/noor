package com.sawan4art.noor.domain.khutbah

import android.content.Context

/**
 * **تفضيلات شريط أدوات محرر الخطبة** — توجيه المالك 2026-12-31:
 * (٣) «أضف إمكانية ترتيب أزرار الشريط السفلي بالضغط المطول ثم السحب
 * والإفلات، مع حفظ الترتيب تلقائيًا» و(٥) «زر لتغيير حجم الخط، مع
 * حفظ الحجم المختار تلقائيًا» — وتوجيهه الجديد (دفعة vc50145):
 * **الصفّان قابلان للترتيب معاً** (صف الأيقونات وسطر الرموز) مع
 * **نقل الأزرار بين الصفّين بالسحب** وحفظ الترتيب والتوزيع معاً،
 * و**قائمة حجم الخط** بأرقامٍ من ١٤ إلى ٣٠.
 *
 * التخزين SharedPreferences صغيرٌ مستقلٌّ داخل قسم الخطبة نفسه — لا
 * لمسَ لـDataStore العام ولا لأي مفتاحٍ موجودٍ فلا خطرٌ على أي قسمٍ
 * آخر، والمنطق النقي ([sanitizeOrder] و[move] و[moveCross]
 * و[sanitizeLayout] و[nearestFontSp]) مُختبرٌ بالوحدة في
 * KhutbahToolbarPrefsTest.
 */
object KhutbahToolbarPrefs {

    /** اسم ملف التفضيلات الخاص بالمحرر — مستقلٌّ تماماً عن كل التخزين الحالي */
    private const val PREFS_NAME = "noor_khutbah_toolbar"

    /** مفتاح ترتيب الأزرار القديم (دفعة vc50144) — للترحيل فقط */
    private const val KEY_ORDER_LEGACY = "toolbar_order"

    /** مفتاح ترتيب الصف العلوي (أزرار الأيقونات) */
    private const val KEY_TOP = "top_order"

    /** مفتاح ترتيب الصف السفلي (سطر الرموز) */
    private const val KEY_BOTTOM = "bottom_order"

    /** مفتاح حجم خط المحرر بالـsp */
    private const val KEY_FONT_SP = "editor_font_sp"

    // معرّفات أزرار الصف العلوي — الأيقونات الثمانية المعتمدة

    const val ACTION_HELP = "help"
    const val ACTION_INTRO = "intro"
    const val ACTION_CONCLUSION = "conclusion"
    const val ACTION_TRANSFORM = "transform"
    const val ACTION_IMAGE = "image"
    const val ACTION_FONT_SIZE = "fontsize"
    const val ACTION_SHOW = "show"
    const val ACTION_SAVE = "save"

    // معرّفات أزرار سطر الرموز — الصف السفلي القابل للترتيب أيضاً

    const val SYM_SAWS = "sym_saws"
    const val SYM_JALLA = "sym_jalla"
    const val SYM_LPAREN = "sym_lparen"
    const val SYM_RPAREN = "sym_rparen"
    const val SYM_COLON = "sym_colon"
    const val SYM_STAR = "sym_star"
    const val ACTION_BASMALA = "basmala"

    /**
     * الترتيب الافتراضي للصف العلوي — الأيقونات الثمانية كما في
     * التصميم المعتمد، وزر حجم الخط بين «صورة» و«عرض» (السطر الذي
     * يعلو سطر الرموز كما أمر المالك).
     */
    val DEFAULT_TOP: List<String> = listOf(
        ACTION_HELP,
        ACTION_INTRO,
        ACTION_CONCLUSION,
        ACTION_TRANSFORM,
        ACTION_IMAGE,
        ACTION_FONT_SIZE,
        ACTION_SHOW,
        ACTION_SAVE,
    )

    /** صف الأيقونات الثماني — اسم التوافق القديم (دفعة vc50144) */
    val DEFAULT_ORDER: List<String> get() = DEFAULT_TOP

    /**
     * الترتيب الافتراضي لسطر الرموز — كما ظهر في التصميم من اليمين:
     * ﷺ ﷻ ( ) : * وزر «البسملة» في الذيل.
     */
    val DEFAULT_BOTTOM: List<String> = listOf(
        SYM_SAWS,
        SYM_JALLA,
        SYM_LPAREN,
        SYM_RPAREN,
        SYM_COLON,
        SYM_STAR,
        ACTION_BASMALA,
    )

    /** كل المعرّفات المعروفة في الصفّين معاً — ما عداها يُسقَط */
    val KNOWN_IDS: Set<String> = (DEFAULT_TOP + DEFAULT_BOTTOM).toSet()

    /**
     * **معرّفات الأزرار الرمزية** (سطر الرموز افتراضياً) — أساس
     * **هويّة الزر الثابتة عبر الصفّين** (إصلاح البند ٥ دفعة vc50147):
     * رسم الزر وسلوكه يتبعان معرّفَه لا الصفَّ الذي يقبع فيه، فزرٌّ
     * «حفظ» منقولٌ إلى سطر الرموز يبقى زرَّ حفظٍ بأيقونته، و«البسملة»
     * منقولةٌ إلى صف الأيقونات تبقى بأسملتها — لا زرَّ مكرراً ولا
     * زرَّ يتحوّل هويةً عند النقل.
     */
    val SYMBOL_IDS: Set<String> = setOf(
        SYM_SAWS,
        SYM_JALLA,
        SYM_LPAREN,
        SYM_RPAREN,
        SYM_COLON,
        SYM_STAR,
        ACTION_BASMALA,
    )

    /** هل المعرّف زرٌّ رمزيٌّ (نصٌّ يُدرَج)؟ — زر الأيقونات خلاف ذلك */
    fun isSymbol(id: String): Boolean = id in SYMBOL_IDS

    /**
     * أحجام خط المحرر المسموحة بالـsp — توجيه المالك (دفعة vc50145):
     * «تعرض أرقامًا فقط بالترتيب من 14 إلى 30» — سبعة عشر رقماً
     * متتالياً بلا أي كلماتٍ إضافية.
     */
    val FONT_SIZES: List<Float> = (14..30).map { it.toFloat() }

    /** حجم خط المحرر الافتراضي — كما كان التصميم قبل الميزة */
    const val DEFAULT_FONT_SP = 14f

    /** حدّ أدنى وأقصى معقول للحجم — يحمي من قيمٍ فاسدةٍ في المخزن */
    private const val FONT_MIN_SP = 10f
    private const val FONT_MAX_SP = 30f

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
     * **تنقية توزيع الصفّين معاً** — أساس سلامة النموذج (توجيه المالك:
     * «سلامة الـ keys ومنع تضارب العناصر»): كل معرّفٍ معلومٍ يظهر
     * **مرةً واحدةً بالضبط** في أحد الصفّين:
     * - المجهول يُسقَط من الصفّين، والمكرر داخل صفٍّ واحدٍ يُحذف،
     *   والمعرّف الموجود في الصفّين معاً يبقى في الأعلى.
     * - الناقص يُعاد إلى ذيل صفّه الافتراضي (أيقوناتٌ إلى ذيل الأعلى
     *   ورموزٌ إلى ذيل الأسفل) فلا يُفقد زرٌّ أبداً.
     * - المحفوظ الفارغ كلياً يعود بالافتراضيين كما هما.
     */
    fun sanitizeLayout(
        top: List<String>?,
        bottom: List<String>?,
    ): Pair<List<String>, List<String>> {
        if (top.isNullOrEmpty() && bottom.isNullOrEmpty()) {
            return DEFAULT_TOP.toList() to DEFAULT_BOTTOM.toList()
        }
        val t = (top ?: emptyList()).distinct().filter { it in KNOWN_IDS }
        val b = (bottom ?: emptyList()).distinct().filter { it in KNOWN_IDS && it !in t }
        val missingTop = DEFAULT_TOP.filter { it !in t && it !in b }
        val missingBottom = DEFAULT_BOTTOM.filter { it !in t && it !in b }
        return (t + missingTop) to (b + missingBottom)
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
     * **نقل زرٍّ بين الصفّين** — توجيه المالك (دفعة vc50145 البند ٤):
     * «نقل الأزرار بالسحب والإفلات من الصف العلوي إلى الصف السفلي
     * والعكس» — يُخرَج المعرّف من صاحبه ويُدرَج في الصف الآخر عند
     * الفهرس المطلوب مقصوصاً داخل الحدود، وإن لم يوجد المعرّفٌ في
     * الصفّين يعود التوزيع كما هو بلا تغييرٍ فلا تضاربَ أبداً.
     */
    fun moveCross(
        top: List<String>,
        bottom: List<String>,
        id: String,
        toTop: Boolean,
        toIndex: Int,
    ): Pair<List<String>, List<String>> {
        val t = top.toMutableList()
        val b = bottom.toMutableList()
        val existed = t.remove(id) || b.remove(id)
        if (!existed) return top.toList() to bottom.toList()
        if (toTop) t.add(toIndex.coerceIn(0, t.size), id) else b.add(toIndex.coerceIn(0, b.size), id)
        return t to b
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

    /**
     * **قراءة توزيع الصفّين المحفوظ** — المفاتيح الجديدة أولًا، وإن
     * غابت كلاهما ووجد المفتاح القديم (دفعة vc50144) رُحِّل إلى الصف
     * العلوي وسطر الرموز عاد بترتيبه الافتراضي، ثم تُنقَّى القيمتان
     * معاً فلا صفٌّ مكررٌ ولا زرٌّ مفقودٌ مهما كان المخزن.
     */
    fun loadLayout(context: Context): Pair<List<String>, List<String>> {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val topRaw = prefs.getString(KEY_TOP, null)?.split(',')
                ?.map { it.trim() }?.filter { it.isNotEmpty() }
            val bottomRaw = prefs.getString(KEY_BOTTOM, null)?.split(',')
                ?.map { it.trim() }?.filter { it.isNotEmpty() }
            if (topRaw == null && bottomRaw == null) {
                // ترحيل المحفوظ القديم — صفّ الأيقونات وحده
                val legacy = prefs.getString(KEY_ORDER_LEGACY, null)?.split(',')
                    ?.map { it.trim() }?.filter { it.isNotEmpty() }
                sanitizeLayout(sanitizeOrder(legacy), null)
            } else {
                sanitizeLayout(topRaw, bottomRaw)
            }
        }.getOrDefault(DEFAULT_TOP.toList() to DEFAULT_BOTTOM.toList())
    }

    /** حفظ توزيع الصفّين تلقائياً بعد كل سحبٍ أو إفلاتٍ — الفشل لا يُرمى */
    fun saveLayout(context: Context, top: List<String>, bottom: List<String>) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TOP, top.joinToString(","))
                .putString(KEY_BOTTOM, bottom.joinToString(","))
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
