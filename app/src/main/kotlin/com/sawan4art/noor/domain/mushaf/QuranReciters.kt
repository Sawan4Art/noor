package com.sawan4art.noor.domain.mushaf

/**
 * قائمة تضم ٣٠ اختيارًا صوتيًّا من قراء القرآن — **مصدر الروابط قاعدة
 * القارئ المحلية وحدها** (توجيه المالك 2026-12-15: «إزالة مولد الروابط
 * نهائيًا… الاعتماد الكامل على ٣٠ ملف SQLite محليًّا ملفٌّ لكل قارئ»).
 * كل قارئٍ هنا يقابله ملفٌّ بنفس مفتاح [Reciter.dbKey] في
 * `assets/reciters_db/` وروابط آياته كلها في عمود `url` بداخله، تُقرأ
 * عبر [com.sawan4art.noor.data.mushaf.ReciterDatabaseManager] — لا
 * يُبنى أي رابطٍ في الكود ولا تُشتق من مجلداتٍ ولا قوالب.
 *
 * المعرفات الثلاثون ثابتةٌ للحفاظ على اختيارات المستخدم المحفوظة
 * ومجلدات صوته المنزَّلة. «أحمد نعينع» وحده بلا ملفِّ قاعدةٍ ضمن
 * الملفات فأُزيل ومعرفه القديم يسير بأمانٍ إلى الافتراضي العفاسي،
 * ومكانه المصري أخذه عبد الباسط المجود بمعرفٍ جديدٍ من مفتاح ملفه.
 * «السديس» رجع بمعرفه القديم sudais بعد إنشاء ملف قاعدته sudais.db
 * بنفس البنية (توجيه المالك 2026-12-15)، و«شهريار برهيزكار» أُزيل
 * هو وملفُّه بطلب المالك في المقابل.
 *
 * **أسماء العرض مطابقةٌ حرفيًّا لحقل name_ar في جدول meta داخل كل
 * ملف قاعدةٍ** — مطابقةُ أسماء التطبيق بأسماء الملفات (توجيه المالك
 * 2026-12-15). والترتيب: ١٠ اختيارات مصرية ثم ٢٠ من بقية البلدان.
 */
object QuranReciters {

    /** بلد القارئ كما يظهر في تصنيف القائمة */
    enum class Origin(val label: String) { EGYPTIAN("مصري"), OTHER("عالمي") }

    /** الشيخ الواحد — معرّف ثابت يُخزَّن ويُقرأ من الإعدادات */
    data class Reciter(
        /** معرّف ثابت لاتيني — مفتاح الملفات المنزَّلة والإعدادات */
        val id: String,
        /** اسمه كما يُعرف بين الناس */
        val name: String,
        /** مفتاح ملف قاعدته المحلية — اسم الملف في assets/reciters_db/ */
        val dbKey: String,
        /** بلد النسب — مصر أو غيرها */
        val country: String,
        val origin: Origin,
    )

    // ===== الاختيارات المصرية العشرة: كل الاختيارات المصرية المحفوظة =====
    // + عبد الباسط المجود (ملف قاعدةٍ جديدٍ ضمن الثلاثين المعتمدة)

    private val EGYPTIAN = listOf(
        Reciter("abdelbaset", "عبد الباسط - مرتل", "abdulbasit_murattal", "مصر", Origin.EGYPTIAN),
        Reciter("abdelbaset_mujawwad", "عبد الباسط - مجود", "abdulbasit_mujawwad", "مصر", Origin.EGYPTIAN),
        Reciter("minshawi", "المنشاوي - مرتل", "minshawy_murattal", "مصر", Origin.EGYPTIAN),
        Reciter("minshawi_mujawwad", "المنشاوي - مجود", "minshawy_mujawwad", "مصر", Origin.EGYPTIAN),
        Reciter("husary", "الحصري - مرتل", "husary_murattal", "مصر", Origin.EGYPTIAN),
        Reciter("husary_mujawwad", "الحصري - مجود", "husary_mujawwad", "مصر", Origin.EGYPTIAN),
        Reciter("al_banna", "محمود علي البنا", "mahmoud_albanna", "مصر", Origin.EGYPTIAN),
        Reciter("tablaway", "محمد الطبلاوي", "mohammad_al_tablaway", "مصر", Origin.EGYPTIAN),
        Reciter("jibreel", "محمد جبريل", "muhammad_jibreel", "مصر", Origin.EGYPTIAN),
        Reciter("hajjaj", "علي حجاج السويسي", "ali_hajjaj_alsuesy", "مصر", Origin.EGYPTIAN),
    )

    // ===== الاختيارات من غير المصريين العشرين =====
    // نعينع وحدها أُزيلت: ملفُّ قاعدةٍ لم يعد لها ضمن الملفات

    private val OTHER = listOf(
        Reciter("muaiqly", "ماهر المعيقلي", "maher_almuaiqly", "السعودية", Origin.OTHER),
        Reciter("qatami", "ناصر القطامي", "nasser_alqatami", "السعودية", Origin.OTHER),
        Reciter("dossary", "ياسر الدوسري", "yasser_aldosari", "السعودية", Origin.OTHER),
        // الأخضر بملف قاعدة ibrahim_alakhdar (مجلد 32kbps هو الحيُّ الموثَّق)
        Reciter("ibrahim_akhdar", "إبراهيم الأخضر", "ibrahim_alakhdar", "السعودية", Origin.OTHER),
        Reciter("basfar", "عبد الله بصفر", "abdullah_basfar", "السعودية", Origin.OTHER),
        Reciter("shaatree", "أبو بكر الشاطري", "abu_bakr_alshatri", "السعودية", Origin.OTHER),
        Reciter("ajamy", "أحمد العجمي", "ahmed_alajamy", "السعودية", Origin.OTHER),
        Reciter("ghamdi", "سعد الغامدي", "saad_alghamdi", "السعودية", Origin.OTHER),
        Reciter("hani_rifai", "هاني الرفاعي", "hani_alrefai", "السعودية", Origin.OTHER),
        Reciter("hudhaify", "علي الحذيفي", "ali_alhudhaify", "السعودية", Origin.OTHER),
        Reciter("ayyoub", "محمد أيوب", "muhammad_ayyoub", "السعودية", Origin.OTHER),
        Reciter("shuraym", "سعود الشريم", "saud_alshuraim", "السعودية", Origin.OTHER),
        // السديس بملف قاعدة sudais.db أُنشئ حديثًا (توجيه المالك
        // 2026-12-15) — فولدره الحيُّ المُثبَت 192kbps ومعرفه القديم عاد
        Reciter("sudais", "عبد الرحمن السديس", "sudais", "السعودية", Origin.OTHER),
        Reciter("idrees_abkar", "إدريس أبكر", "idrees_abkar", "السعودية", Origin.OTHER),
        Reciter("muhsin_alqasim", "محسن القاسم", "muhsin_alqasim", "السعودية", Origin.OTHER),
        // الجهني بملف قاعدة abdullah_aljuhani — فولدره المكتوب 3awwaal كان
        // ميتًا 404 فرُقِّع إلى الحيِّ الموثَّق 3awwaad داخل الملف نفسه
        Reciter("juhany", "عبد الله عواد الجهني", "abdullah_aljuhani", "السعودية", Origin.OTHER),
        Reciter("ali_jaber", "علي جابر", "ali_jaber", "السعودية", Origin.OTHER),
        // v2.3.0 — الترتيب حسب الدولة: السعودية كلها أولًا ثم الكويت
        // (العفاسي) ثم الإمارات (بو خاطر) ثم اليمن (فارس عباد)
        Reciter("alafasy", "مشاري العفاسي", "mishary_alafasy", "الكويت", Origin.OTHER),
        Reciter("bukhatir", "صلاح بو خاطر", "salah_bukhatir", "الإمارات", Origin.OTHER),
        Reciter("fares_abbad", "فارس عباد", "fares_abbad", "اليمن", Origin.OTHER),
    )

    /** الثلاثون اختيارًا — المصريون أولًا ثم بقية القراء */
    val ALL: List<Reciter> = EGYPTIAN + OTHER

    /** مقرئ التلاوة الافتراضي — العفاسي (كان هو المصدر الوحيد قبلهما) */
    const val DEFAULT_ID = "alafasy"

    /** الشيخ بالمعرّف — ومعرّف غريب يسير بأمان إلى الافتراضي */
    fun byId(id: String): Reciter = ALL.firstOrNull { it.id == id } ?: ALL.first { it.id == DEFAULT_ID }

    /** عدد عناصر القراء المصريين */
    const val EGYPTIAN_COUNT = 10

    /** عدد عناصر القراء من غير المصريين */
    const val OTHER_COUNT = 20

    /** إجمالي القراء الحاليين */
    const val COUNT = 30
}

/**
 * رياضيات ملفات صوت الآيات — أسماء **الملفات المحلية** المنزَّلة على
 * الجهاز (اسم الملف الموحّد «٣ أرقام للسورة + ٣ أرقام للآية» — البقرة
 * ٢٥٥ = 002255.mp3) ومساراتها وعدّ الملفات المتوقع لكل تنزيل — وحدات
 * نقية تُختبر آليًّا بلا أندرويد. هذا التسميةُ المحليةُ للملفات المنزَّلة
 * فقط وليست توليد روابطٍ: روابط التلاوة تأتي من عمود `url` في قاعدة
 * القارئ عبر ReciterDatabaseManager ولا تُبنى هنا إطلاقًا.
 */
object QuranAudioMath {

    /** اسم ملف آية منزَّلة — السورة ثلاث خانات والآية ثلاث خانات */
    fun ayahFileName(sura: Int, ayah: Int): String {
        val s = sura.coerceIn(1, 114)
        val a = ayah.coerceAtLeast(1)
        return "%03d%03d.mp3".format(s, a)
    }

    /** اسم مجلد السورة داخل مجلد الشيخ — «surah_002» */
    fun surahDirName(sura: Int): String = "surah_%03d".format(sura.coerceIn(1, 114))

    /**
     * عدد ملفات تنزيل السورة — عدّ آياتها كما في المصحف (الفتحة ٧
     * والبقرة ٢٨٦…)، والعهد أن العدّ يأتي من قاعدة المصحف نفسها.
     */
    fun surahFileCount(sura: Int, surahAyahCount: Int): Int = surahAyahCount.coerceAtLeast(0)

    /**
     * حجم تقديري بالبايت لنصيب الآية الواحدة — مبدئيٌّ من متوسط ٧
     * ثوانٍ للآية بمعدل ١٦ كيلوبايت/ثانية (١٢٨kbps) يُستعمل للعرض
     * التقريبي فقط: «نحو ١٫٢ ميغابايت».
     */
    const val AYAH_ESTIMATED_BYTES: Long = 110_000L

    /** تقدير حجم تنزيل بالبايت — لعدد آيات معطى */
    fun estimatedBytes(ayahCount: Int): Long = ayahCount.toLong() * AYAH_ESTIMATED_BYTES
}
