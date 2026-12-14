package com.sawan4art.noor.domain.mushaf

/**
 * قائمة تضم 30 اختياراً صوتياً من قراء القرآن، وروابطها كلها مباشرة من
 * EveryAyah. تمت مطابقة أسماء المجلدات مع فهرس التلاوات المنشور للمصدر؛
 * لا تُستخدم روابط GitHub أو CDN أو مرايا خارجية في مسارات تنزيل الآيات.
 *
 * المعرفات ثابتة للحفاظ على اختيارات المستخدم المحفوظة، وأي معرف قديم
 * لم يعد موجوداً يعود بأمان إلى القارئ الافتراضي العفاسي.
 *
 * الترتيب: 12 اختياراً مصرياً ثم 18 اختياراً من بقية البلدان.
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
        val folder: String,
        /** بلد النسب — مصر أو غيرها */
        val country: String,
        val origin: Origin,
        /**
         * بيانات قديمة محفوظة للتوافق فقط؛ لا تُستخدم في بناء أي رابط صوت.
         */
        val fallbackEdition: String? = null,
        /** بيانات جودة قديمة محفوظة للتوافق فقط، ولا تُستخدم كمصدر. */
        val cdnHighBitrate: Boolean = false,
    )

    /** مجلد التلاوات المفتوح — مصدر الروابط والتنزيل معاً */
    const val DATA_BASE_URL = "https://everyayah.com/data"

    // ===== الاختيارات المصرية الاثنا عشر =====

    private val EGYPTIAN = listOf(
        Reciter("abdelbaset", "عبد الباسط عبد الصمد", "Abdul_Basit_Murattal_192kbps", "مصر", Origin.EGYPTIAN, "ar.abdulbasitmurattal"),
        Reciter("minshawi", "محمد صديق المنشاوي", "Minshawy_Murattal_128kbps", "مصر", Origin.EGYPTIAN, "ar.minshawi", cdnHighBitrate = true),
        Reciter("husary", "محمود خليل الحصري", "Husary_128kbps", "مصر", Origin.EGYPTIAN, "ar.husary", cdnHighBitrate = true),
        Reciter("al_banna", "محمود علي البنا", "mahmoud_ali_al_banna_32kbps", "مصر", Origin.EGYPTIAN),
        Reciter("tablaway", "محمد محمود الطبلاوي", "Mohammad_al_Tablaway_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("jibreel", "محمد جبريل", "Muhammad_Jibreel_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("neana", "أحمد نعينع", "Ahmed_Neana_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("hajjaj", "علي حجاج السويسي", "Ali_Hajjaj_AlSuesy_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("yaser_salamah", "ياسر سلامة", "Yaser_Salamah_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("akram_alaqimy", "أكرم العلاقمي", "Akram_AlAlaqimy_128kbps", "مصر", Origin.EGYPTIAN),
    )

    // ===== الاختيارات من غير المصريين الثمانية عشر =====

    private val OTHER = listOf(
        Reciter("sudais", "عبد الرحمن السديس", "Abdurrahmaan_As-Sudais_192kbps", "السعودية", Origin.OTHER, "ar.abdurrahmaansudais"),
        Reciter("muaiqly", "ماهر المعيقلي", "MaherAlMuaiqly128kbps", "السعودية", Origin.OTHER, "ar.mahermuaiqly", cdnHighBitrate = true),
        Reciter("qatami", "ناصر القطامي", "Nasser_Alqatami_128kbps", "السعودية", Origin.OTHER),
        Reciter("dossary", "ياسر الدوسري", "Yasser_Ad-Dussary_128kbps", "السعودية", Origin.OTHER),
        Reciter("alafasy", "مشاري راشد العفاسي", "Alafasy_128kbps", "الكويت", Origin.OTHER, "ar.alafasy", cdnHighBitrate = true),
        Reciter("basfar", "عبد الله بصفر", "Abdullah_Basfar_192kbps", "السعودية", Origin.OTHER),
        Reciter("shaatree", "أبو بكر الشاطري", "Abu_Bakr_Ash-Shaatree_128kbps", "السعودية", Origin.OTHER),
        Reciter("ajamy", "أحمد بن علي العجمي", "ahmed_ibn_ali_al_ajamy_128kbps", "السعودية", Origin.OTHER),
        Reciter("ghamdi", "سعد الغامدي", "Ghamadi_40kbps", "السعودية", Origin.OTHER),
        Reciter("hani_rifai", "هاني الرفاعي", "Hani_Rifai_192kbps", "السعودية", Origin.OTHER),
        Reciter("hudhaify", "علي الحذيفي", "Hudhaify_128kbps", "السعودية", Origin.OTHER),
        Reciter("ibrahim_akhdar", "إبراهيم الأخضر", "Ibrahim_Akhdar_64kbps", "السعودية", Origin.OTHER),
        Reciter("ayyoub", "محمد أيوب", "Muhammad_Ayyoub_128kbps", "السعودية", Origin.OTHER),
        Reciter("shuraym", "سعود الشريم", "Saood_ash-Shuraym_128kbps", "السعودية", Origin.OTHER),
        Reciter("parhizgar", "شهريار برهيزكار", "Parhizgar_48kbps", "إيران", Origin.OTHER),
        Reciter("bukhatir", "صلاح عبد الرحمن بو خاطر", "Salaah_AbdulRahman_Bukhatir_128kbps", "الإمارات", Origin.OTHER),
        Reciter("muhsin_alqasim", "محسن القاسم", "Muhsin_Al_Qasim_192kbps", "السعودية", Origin.OTHER),
        Reciter("juhany", "عبد الله عواد الجهني", "Abdullaah_3awwaad_Al-Juhaynee_128kbps", "السعودية", Origin.OTHER),
        Reciter("ali_jaber", "علي جابر", "Ali_Jaber_64kbps", "السعودية", Origin.OTHER),
        Reciter("fares_abbad", "فارس عباد", "Fares_Abbad_64kbps", "اليمن", Origin.OTHER),
    )

    /** الثلاثون اختياراً — المصريون أولاً ثم بقية القراء */
    val ALL: List<Reciter> = EGYPTIAN + OTHER

    /** مقرئ التلاوة الافتراضي — العفاسي (كان هو المصدر الوحيد قبلهما) */
    const val DEFAULT_ID = "alafasy"

    /** الشيخ بالمعرّف — ومعرّف غريب يسير بأمان إلى الافتراضي */
    fun byId(id: String): Reciter = when (id) {
        // ترحيل اختيارات النسخ القديمة التي كانت تعرض المجود كمدخل مستقل.
        "minshawi_mujawwad" -> ALL.first { it.id == "minshawi" }
        "husary_mujawwad" -> ALL.first { it.id == "husary" }
        else -> ALL.firstOrNull { it.id == id } ?: ALL.first { it.id == DEFAULT_ID }
    }

    /** رابط آية واحدة للشيخ على مصدر التلاوات — «٣ سورة + ٣ آية.mp3» */
    fun ayahUrl(reciter: Reciter, sura: Int, ayah: Int): String =
        "$DATA_BASE_URL/${reciter.folder}/${QuranAudioMath.ayahFileName(sura, ayah)}"

    /**
     * EveryAyah هو المصدر الوحيد للصوت في التطبيق.
     * لا CDN خارجي ولا استضافة فروع ولا ZIP من مستودعات أخرى.
     * ترقيم الملفات موحد: sssaaa.mp3.
     */
    fun fallbackUrl(reciter: Reciter, globalAyah: Int): String? = null

    fun cdnAyahUrl(reciter: Reciter, globalAyah: Int): String? = null

    fun hasNoCdnPath(reciter: Reciter): Boolean = true

    /** لا توجد مرايا أو أرشيفات خارج EveryAyah في سياسة المصدر الحالية. */
    const val MIRROR_BASE_URL = "https://everyayah.com/data"

    fun mirrorRelease(reciter: Reciter): String? = null

    fun mirrorAssetName(folder: String, sura: Int): String =
        QuranAudioMath.ayahFileName(sura, 1)

    fun mirrorSurahUrl(reciter: Reciter, sura: Int): String? = null

    /** لا توجد فروع استضافة بديلة؛ EveryAyah فقط. */
    fun hostAyahBranch(reciter: Reciter): String? = null

    val HOST_AYAH_BASE_URLS: List<String> = emptyList()
    const val HOST_AYAH_BASE_URL = ""
    const val HOST_AYAH_RAW_BASE_URL = ""

    fun hostedAyahUrls(reciter: Reciter, sura: Int, ayah: Int): List<String> = emptyList()
    fun pagesAyahUrl(reciter: Reciter, sura: Int, ayah: Int): String? = null
    fun hostedAyahGithackUrl(reciter: Reciter, sura: Int, ayah: Int): String? = null
    fun hostedAyahUrl(reciter: Reciter, sura: Int, ayah: Int): String? = null
    fun hostedAyahRawUrl(reciter: Reciter, sura: Int, ayah: Int): String? = null

    /** كل مسارات التنزيل والتشغيل والتشخيص تعود إلى رابط EveryAyah نفسه فقط. */
    fun ayahSourceUrls(
        reciter: Reciter,
        sura: Int,
        ayah: Int,
        globalAyah: Int,
    ): List<String> = listOf(ayahUrl(reciter, sura, ayah))

    fun ayahSystemFallbackUrls(
        reciter: Reciter,
        sura: Int,
        ayah: Int,
        globalAyah: Int,
    ): List<String> = listOf(ayahUrl(reciter, sura, ayah))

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
     * هل اسم مُدخلٍ في ضغط المرآة آيةً سليمةً لهذه السورة؟ — عقد
     * alpha59: الاسم حرفيًا «٣ سورة + ٣ آية.mp3» وسورة المدخل هي
     * السورة المطلوبة نفسها — فكل غريبٍ (مسارات «../» أو مجلدات أو
     * امتدادات أخرى) يُرمى ولا يُستخرج أبدًا.
     */
    fun validZipEntry(name: String, sura: Int): Boolean {
        val m = ENTRY_PATTERN.matchEntire(name) ?: return false
        return (m.groupValues[1].toIntOrNull() ?: -1) == sura.coerceIn(1, 114)
    }

    /** رقم الآية من اسم مُدخلٍ سليم — للمُدخل المرفوض يعود صفر */
    fun zipEntryAyah(name: String): Int {
        val m = ENTRY_PATTERN.matchEntire(name) ?: return 0
        return m.groupValues[2].toIntOrNull() ?: 0
    }

    private val ENTRY_PATTERN = Regex("^(\\d{3})(\\d{3})\\.mp3$")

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
