package com.sawan4art.noor.domain.mushaf

/**
 * قائمة تضم 30 اختياراً صوتياً من قراء القرآن، وروابطها كلها مباشرة من
 * EveryAyah. تمت مطابقة أسماء المجلدات مع فهرس التلاوات المنشور للمصدر؛
 * لا توجد مصادر بديلة أو مسارات احتياطية خارج EveryAyah.
 *
 * المعرفات ثابتة للحفاظ على اختيارات المستخدم المحفوظة، وأي معرف قديم
 * لم يعد موجوداً يعود بأمان إلى القارئ الافتراضي العفاسي.
 *
 * الترتيب: 10 اختيارات مصرية (مع الحفاظ على نسختي المنشاوي والحصري المجودتين) ثم 20 اختياراً من بقية البلدان.
 * جميع الملفات تستخدم نمط SSSAAA.mp3 (ثلاث خانات للسورة وثلاث للآية).
 */
object QuranReciters {

    /** بلد القارئ كما يظهر في تصنيف القائمة */
    enum class Origin(val label: String) { EGYPTIAN("مصري"), OTHER("عالمي") }

    /** الشيخ الواحد — معرّف ثابت يُخزَّن ويُقرأ من الإعدادات */
    data class Reciter(
        /** معرّف ثابت لاتيني — مفتاح الملفات والإعدادات */
        val id: String,
        /** اسمه كما يُعرف بين الناس */
        val name: String,
        /** مجلد صوته في مصدر التلاوات (everyayah/data/…) */
        val baseUrl: String,
        /** بلد النسب — مصر أو غيرها */
        val country: String,
        val origin: Origin,
    )


    // ===== الاختيارات المصرية العشرة: كل الاختيارات المصرية السابقة محفوظة =====

    private val EGYPTIAN = listOf(
        Reciter("abdelbaset", "عبد الباسط عبد الصمد", "https://everyayah.com/data/Abdul_Basit_Murattal_192kbps", "مصر", Origin.EGYPTIAN),
        Reciter("minshawi", "محمد صديق المنشاوي", "https://everyayah.com/data/Minshawy_Murattal_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("minshawi_mujawwad", "المنشاوي المجود", "https://everyayah.com/data/Minshawy_Mujawwad_192kbps", "مصر", Origin.EGYPTIAN),
        Reciter("husary", "محمود خليل الحصري", "https://everyayah.com/data/Husary_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("husary_mujawwad", "الحصري المجود", "https://everyayah.com/data/Husary_128kbps_Mujawwad", "مصر", Origin.EGYPTIAN),
        Reciter("al_banna", "محمود علي البنا", "https://everyayah.com/data/mahmoud_ali_al_banna_32kbps", "مصر", Origin.EGYPTIAN),
        Reciter("tablaway", "محمد محمود الطبلاوي", "https://everyayah.com/data/Mohammad_al_Tablaway_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("jibreel", "محمد جبريل", "https://everyayah.com/data/Muhammad_Jibreel_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("neana", "أحمد نعينع", "https://everyayah.com/data/Ahmed_Neana_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("hajjaj", "علي حجاج السويسي", "https://everyayah.com/data/Ali_Hajjaj_AlSuesy_128kbps", "مصر", Origin.EGYPTIAN),
    )

    // ===== الاختيارات من غير المصريين الثمانية عشر =====

    private val OTHER = listOf(
        Reciter("sudais", "عبد الرحمن السديس", "https://everyayah.com/data/Abdurrahmaan_As-Sudais_192kbps", "السعودية", Origin.OTHER),
        Reciter("muaiqly", "ماهر المعيقلي", "https://everyayah.com/data/MaherAlMuaiqly128kbps", "السعودية", Origin.OTHER),
        Reciter("qatami", "ناصر القطامي", "https://everyayah.com/data/Nasser_Alqatami_128kbps", "السعودية", Origin.OTHER),
        Reciter("dossary", "ياسر الدوسري", "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps", "السعودية", Origin.OTHER),
        Reciter("alafasy", "مشاري راشد العفاسي", "https://everyayah.com/data/Alafasy_128kbps", "الكويت", Origin.OTHER),
        Reciter("basfar", "عبد الله بصفر", "https://everyayah.com/data/Abdullah_Basfar_192kbps", "السعودية", Origin.OTHER),
        Reciter("shaatree", "أبو بكر الشاطري", "https://everyayah.com/data/Abu_Bakr_Ash-Shaatree_128kbps", "السعودية", Origin.OTHER),
        Reciter("ajamy", "أحمد بن علي العجمي", "https://everyayah.com/data/ahmed_ibn_ali_al_ajamy_128kbps", "السعودية", Origin.OTHER),
        Reciter("ghamdi", "سعد الغامدي", "https://everyayah.com/data/Ghamadi_40kbps", "السعودية", Origin.OTHER),
        Reciter("hani_rifai", "هاني الرفاعي", "https://everyayah.com/data/Hani_Rifai_192kbps", "السعودية", Origin.OTHER),
        Reciter("hudhaify", "علي الحذيفي", "https://everyayah.com/data/Hudhaify_128kbps", "السعودية", Origin.OTHER),
        // مجلد الأخضر مُصحَّح (2026-12-14): القديم Ibrahim_Akhdar_64kbps
        // ميت 404 على EveryAyah — المجلد الصحيح المُتحقَّق منه 32kbps
        Reciter("ibrahim_akhdar", "إبراهيم الأخضر", "https://everyayah.com/data/Ibrahim_Akhdar_32kbps", "السعودية", Origin.OTHER),
        Reciter("ayyoub", "محمد أيوب", "https://everyayah.com/data/Muhammad_Ayyoub_128kbps", "السعودية", Origin.OTHER),
        Reciter("shuraym", "سعود الشريم", "https://everyayah.com/data/Saood_ash-Shuraym_128kbps", "السعودية", Origin.OTHER),
        Reciter("parhizgar", "شهريار برهيزكار", "https://everyayah.com/data/Parhizgar_48kbps", "إيران", Origin.OTHER),
        Reciter("bukhatir", "صلاح عبد الرحمن بو خاطر", "https://everyayah.com/data/Salaah_AbdulRahman_Bukhatir_128kbps", "الإمارات", Origin.OTHER),
        Reciter("muhsin_alqasim", "محسن القاسم", "https://everyayah.com/data/Muhsin_Al_Qasim_192kbps", "السعودية", Origin.OTHER),
        Reciter("juhany", "عبد الله عواد الجهني", "https://everyayah.com/data/Abdullaah_3awwaad_Al-Juhaynee_128kbps", "السعودية", Origin.OTHER),
        Reciter("ali_jaber", "علي جابر", "https://everyayah.com/data/Ali_Jaber_64kbps", "السعودية", Origin.OTHER),
        Reciter("fares_abbad", "فارس عباد", "https://everyayah.com/data/Fares_Abbad_64kbps", "اليمن", Origin.OTHER),
    )

    /** الثلاثون اختياراً — المصريون أولاً ثم بقية القراء */
    val ALL: List<Reciter> = EGYPTIAN + OTHER

    /** مقرئ التلاوة الافتراضي — العفاسي (كان هو المصدر الوحيد قبلهما) */
    const val DEFAULT_ID = "alafasy"

    /** الشيخ بالمعرّف — ومعرّف غريب يسير بأمان إلى الافتراضي */
    fun byId(id: String): Reciter = ALL.firstOrNull { it.id == id } ?: ALL.first { it.id == DEFAULT_ID }

    /** عنوان مجلد الصوت الثابت المضمّن لكل قارئ؛ لا Firebase ولا اكتشاف مصادر. */
    fun directAudioFileUrl(reciter: Reciter, sura: Int, ayah: Int): String =
        "${reciter.baseUrl}/${QuranAudioMath.ayahFileName(sura, ayah)}"

    /** عدد عناصر القراء المصريين */
    const val EGYPTIAN_COUNT = 10

    /** عدد عناصر القراء من غير المصريين */
    const val OTHER_COUNT = 20

    /** إجمالي القراء الحاليين */
    const val COUNT = 30
}

/**
 * رياضيات ملفات صوت الآيات — اسم الملف الموحّد «٣ أرقام للسورة + ٣
 * أرقام للآية» (البقرة ٢٥٥ = 002255.mp3) وأسماء المسارات وعدّ الملفات
 * المتوقع لكل تنزيل — وحدات نقية تُختبر آلياً بلا أندرويد.
 */
object QuranAudioMath {

    /** اسم ملف آية — السورة ثلاث خانات والآية ثلاث خانات */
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
