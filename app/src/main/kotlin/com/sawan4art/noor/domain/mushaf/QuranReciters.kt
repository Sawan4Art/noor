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

    /** تصنيف البلد الأصلي للقارئ؛ التجميع المرئي يعتمد اسم الدولة لا ثنائية مصري/عالمي. */
    enum class Origin(val label: String) { EGYPTIAN("مصري"), OTHER("عالمي") }

    /** ترتيب الدول في واجهة الأصوات: مصر أولاً ثم بقية الدول. */
    val COUNTRY_ORDER: List<String> = listOf("مصر", "السعودية", "الكويت", "الإمارات", "إيران", "اليمن")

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
    )

    /** مجلد التلاوات المفتوح — مصدر الروابط والتنزيل معاً */
    const val DATA_BASE_URL = "https://everyayah.com/data"

    /** روابط مجلدات موثّقة تُحمّل من Firestore وتُحفظ محلياً للعمل دون اتصال. */
    @Volatile
    private var remoteBaseUrls: Map<String, String> = emptyMap()

    /** تثبيت روابط Firestore بعد التحقق منها؛ أي معرّف غير موجود يبقى على الفهرس المضمّن. */
    fun installRemoteBaseUrls(values: Map<String, String>) {
        remoteBaseUrls = values.filter { (id, url) ->
            ALL.any { it.id == id } &&
                runCatching {
                    val uri = java.net.URI(url)
                    uri.scheme == "https" &&
                        uri.host.equals("everyayah.com", ignoreCase = true) &&
                        uri.path.startsWith("/data/") &&
                        uri.query == null && uri.userInfo == null
                }.getOrDefault(false)
        }.mapValues { it.value.trimEnd('/') }
    }

    /** رابط المجلد المعتمد للقارئ — قاعدة Firestore الموثّقة أولاً ثم الفهرس المحلي. */
    fun baseUrl(reciter: Reciter): String =
        remoteBaseUrls[reciter.id] ?: "$DATA_BASE_URL/${reciter.folder}"

    // ===== الاختيارات المصرية العشرة: كل الاختيارات المصرية السابقة محفوظة =====

    private val EGYPTIAN = listOf(
        Reciter("abdelbaset", "عبد الباسط عبد الصمد", "Abdul_Basit_Murattal_192kbps", "مصر", Origin.EGYPTIAN),
        Reciter("minshawi", "محمد صديق المنشاوي", "Minshawy_Murattal_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("minshawi_mujawwad", "المنشاوي المجود", "Minshawy_Mujawwad_192kbps", "مصر", Origin.EGYPTIAN),
        Reciter("husary", "محمود خليل الحصري", "Husary_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("husary_mujawwad", "الحصري المجود", "Husary_128kbps_Mujawwad", "مصر", Origin.EGYPTIAN),
        Reciter("al_banna", "محمود علي البنا", "mahmoud_ali_al_banna_32kbps", "مصر", Origin.EGYPTIAN),
        Reciter("tablaway", "محمد محمود الطبلاوي", "Mohammad_al_Tablaway_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("jibreel", "محمد جبريل", "Muhammad_Jibreel_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("neana", "أحمد نعينع", "Ahmed_Neana_128kbps", "مصر", Origin.EGYPTIAN),
        Reciter("hajjaj", "علي حجاج السويسي", "Ali_Hajjaj_AlSuesy_128kbps", "مصر", Origin.EGYPTIAN),
    )

    // ===== الاختيارات من غير المصريين الثمانية عشر =====

    private val OTHER = listOf(
        Reciter("sudais", "عبد الرحمن السديس", "Abdurrahmaan_As-Sudais_192kbps", "السعودية", Origin.OTHER),
        Reciter("muaiqly", "ماهر المعيقلي", "MaherAlMuaiqly128kbps", "السعودية", Origin.OTHER),
        Reciter("qatami", "ناصر القطامي", "Nasser_Alqatami_128kbps", "السعودية", Origin.OTHER),
        Reciter("dossary", "ياسر الدوسري", "Yasser_Ad-Dussary_128kbps", "السعودية", Origin.OTHER),
        Reciter("alafasy", "مشاري راشد العفاسي", "Alafasy_128kbps", "الكويت", Origin.OTHER),
        Reciter("basfar", "عبد الله بصفر", "Abdullah_Basfar_192kbps", "السعودية", Origin.OTHER),
        Reciter("shaatree", "أبو بكر الشاطري", "Abu_Bakr_Ash-Shaatree_128kbps", "السعودية", Origin.OTHER),
        Reciter("ajamy", "أحمد بن علي العجمي", "ahmed_ibn_ali_al_ajamy_128kbps", "السعودية", Origin.OTHER),
        Reciter("ghamdi", "سعد الغامدي", "Ghamadi_40kbps", "السعودية", Origin.OTHER),
        Reciter("hani_rifai", "هاني الرفاعي", "Hani_Rifai_192kbps", "السعودية", Origin.OTHER),
        Reciter("hudhaify", "علي الحذيفي", "Hudhaify_128kbps", "السعودية", Origin.OTHER),
        Reciter("ibrahim_akhdar", "إبراهيم الأخضر", "Ibrahim_Akhdar_32kbps", "السعودية", Origin.OTHER),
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
    fun byId(id: String): Reciter = ALL.firstOrNull { it.id == id } ?: ALL.first { it.id == DEFAULT_ID }

    /** الرابط الوحيد المعتمد لتنزيل آية للقارئ المحدد. */
    fun ayahUrl(reciter: Reciter, sura: Int, ayah: Int): String =
        "${baseUrl(reciter)}/${QuranAudioMath.ayahFileName(sura, ayah)}"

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
