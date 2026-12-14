package com.sawan4art.noor

import com.sawan4art.noor.data.mushaf.QuranAudioLibrary
import com.sawan4art.noor.domain.mushaf.QuranAudioMath
import com.sawan4art.noor.domain.mushaf.QuranReciters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات القراء الاثني عشر ومسارات المرآة وفروع الاستضافة.
 * تتحقق من بقاء المعرفات القديمة للقراء الأربعة المستعادين، ومن
 * مطابقة روابطهم لأصول الإصدارات المنشورة.
 */
class QuranRecitersTest {

    @Test
    fun `القائمة اثنا عشر قارئا مع استعادة الأربعة`() {
        assertEquals(12, QuranReciters.COUNT)
        assertEquals(12, QuranReciters.ALL.size)
        val removed = listOf(
            "mustafa_ismail", "sowaid", "hajjaj", "neana", "jibreel",
            "juhany", "rifai", "bukhatir", "tunaiji", "shuraym",
        )
        assertTrue(QuranReciters.ALL.none { it.id in removed })
        for (name in listOf(
            "مصطفى إسماعيل", "أيمن سويد", "الحجاج", "نائنا",
            "جبريل", "الجهني", "الرفاعي", "بو خاطر", "الطنيجي", "الشريم",
        )) {
            assertTrue(QuranReciters.ALL.none { it.name.contains(name) })
        }
        for (id in listOf("al_banna", "tablaway", "qatami", "dossary")) {
            assertEquals(id, QuranReciters.byId(id).id)
        }
    }

    @Test
    fun `القراء الاثنا عشر بأسمائهم ومعرفاتهم`() {
        assertEquals(
            listOf(
                "abdelbaset", "minshawi", "minshawi_mujawwad", "husary",
                "husary_mujawwad", "al_banna", "tablaway",
                "sudais", "muaiqly", "qatami", "dossary", "alafasy",
            ),
            QuranReciters.ALL.map { it.id },
        )
        for (name in listOf(
            "عبد الباسط", "المنشاوي", "الحصري", "البنا", "الطبلاوي",
            "السديس", "المعيقلي", "القطامي", "الدوسري", "العفاسي",
            "المنشاوي المجود", "الحصري المجود",
        )) {
            assertTrue(QuranReciters.ALL.any { it.name.contains(name) })
        }
    }

    @Test
    fun `سبعة مصريين وخمسة من غير المصريين`() {
        val egyptian = QuranReciters.ALL.filter { it.origin == QuranReciters.Origin.EGYPTIAN }
        val other = QuranReciters.ALL.filter { it.origin == QuranReciters.Origin.OTHER }
        assertEquals(QuranReciters.EGYPTIAN_COUNT, egyptian.size)
        assertEquals(QuranReciters.OTHER_COUNT, other.size)
        assertTrue(egyptian.all { it.country == "مصر" })
    }

    @Test
    fun `العفاسي وعبد الباسط والمنشاوي بين الشيوخ`() {
        val names = QuranReciters.ALL.map { it.name }
        assertTrue(names.any { it.contains("العفاسي") })
        assertTrue(names.any { it.contains("عبد الباسط") })
        assertTrue(names.any { it.contains("المنشاوي") })
    }

    @Test
    fun `المعرّفات والمجلدات فريدة`() {
        assertEquals(12, QuranReciters.ALL.map { it.id }.toSet().size)
        assertEquals(12, QuranReciters.ALL.map { it.folder }.toSet().size)
        assertTrue(QuranReciters.ALL.all { it.id.isNotBlank() && it.folder.isNotBlank() })
        assertTrue(QuranReciters.ALL.all { !it.folder.contains(' ') || it.folder.contains("_") })
    }

    @Test
    fun `المصريون أولا في الترتيب المعتمد`() {
        assertEquals(
            QuranReciters.Origin.EGYPTIAN,
            QuranReciters.ALL.first().origin,
        )
        assertEquals(
            QuranReciters.Origin.OTHER,
            QuranReciters.ALL.last().origin,
        )
    }

    @Test
    fun `المعرّف الغريب ومعرّفات النسخ المحذوفة تسير بأمان إلى الافتراضي`() {
        assertEquals("alafasy", QuranReciters.DEFAULT_ID)
        assertEquals("alafasy", QuranReciters.byId("alafasy").id)
        assertEquals("alafasy", QuranReciters.byId("ghost").id)
        // شيوخٌ حُذفوا بأمر المالك 2026-11-13 والأربعة الأخيرة v1.104 —
        // إعدادُ من اختارهم في نسخةٍ قديمة يسير بأمانٍ إلى الافتراضي العفاسي
        for (old in listOf(
            "mustafa_ismail", "sowaid", "hajjaj", "neana", "jibreel",
            "juhany", "rifai", "bukhatir", "tunaiji", "shuraym",
        )) {
            assertEquals("alafasy", QuranReciters.byId(old).id)
        }
    }

    @Test
    fun `رابط الآية بصيغة ثلاثة وأ ثلاثة`() {
        val reciter = QuranReciters.byId("alafasy")
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/002255.mp3",
            QuranReciters.ayahUrl(reciter, 2, 255),
        )
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/001001.mp3",
            QuranReciters.ayahUrl(reciter, 1, 1),
        )
    }

    @Test
    fun `أعلى جودة متاحة لكل شيخ — 192 لعبد الباسط والسديس`() {
        // بلاغ المالك: «اعلى جوده للصوت» — القياس الحي 2026-11-13 أثبت
        // أن هذه المجلدات هي أقصى الجودات الموجودة في المصادر المفتوحة
        assertEquals("Abdul_Basit_Murattal_192kbps", QuranReciters.byId("abdelbaset").folder)
        assertEquals("Abdurrahmaan_As-Sudais_192kbps", QuranReciters.byId("sudais").folder)
        for (id in listOf("minshawi", "husary", "muaiqly", "alafasy")) {
            assertTrue(
                "الشيخ $id على 128kbps: ${QuranReciters.byId(id).folder}",
                QuranReciters.byId(id).folder.contains("128"),
            )
        }
    }

    @Test
    fun `روابط الاحتياط من مكتبة القرآن المفتوحة للشيخ صاحبها فقط`() {
        // العفاسي بنظيره ar.alafasy وبترقيم الآية الكلي
        assertEquals(
            "https://cdn.islamic.network/quran/audio/64/ar.alafasy/262.mp3",
            QuranReciters.fallbackUrl(QuranReciters.byId("alafasy"), 262),
        )
        // والعفاسي يظل رابطه الأساسي من everyayah
        assertTrue(QuranReciters.ayahUrl(QuranReciters.byId("alafasy"), 2, 255).startsWith("https://everyayah.com"))
    }

    @Test
    fun `مدير التنزيل يستخدم قائمة احتياط قصيرة وموحدة`() {
        val banna = QuranReciters.byId("al_banna")
        val bannaUrls = QuranReciters.ayahSystemFallbackUrls(banna, 1, 1, 1)
        assertEquals(4, bannaUrls.size)
        assertEquals(QuranReciters.hostedAyahUrl(banna, 1, 1), bannaUrls[0])
        assertEquals(QuranReciters.hostedAyahGithackUrl(banna, 1, 1), bannaUrls[1])
        assertEquals(QuranReciters.hostedAyahRawUrl(banna, 1, 1), bannaUrls[2])
        assertEquals(QuranReciters.ayahUrl(banna, 1, 1), bannaUrls[3])
        val afasy = QuranReciters.byId("alafasy")
        val afasyUrls = QuranReciters.ayahSystemFallbackUrls(afasy, 1, 1, 1)
        assertEquals(3, afasyUrls.size)
        assertEquals(QuranReciters.cdnAyahUrl(afasy, 1), afasyUrls[0])
        assertEquals(QuranReciters.ayahUrl(afasy, 1, 1), afasyUrls[1])
        assertEquals(QuranReciters.fallbackUrl(afasy, 1), afasyUrls[2])
    }

    @Test
    fun `إصدارات الاحتياط مضبوطة للشيوخ الذين لهم نظير حي`() {
        assertEquals("ar.abdulbasitmurattal", QuranReciters.byId("abdelbaset").fallbackEdition)
        assertEquals("ar.minshawi", QuranReciters.byId("minshawi").fallbackEdition)
        assertEquals("ar.husary", QuranReciters.byId("husary").fallbackEdition)
        assertEquals("ar.mahermuaiqly", QuranReciters.byId("muaiqly").fallbackEdition)
        assertEquals("ar.abdurrahmaansudais", QuranReciters.byId("sudais").fallbackEdition)
        // والمجودان (v1.85): المنشاوي المجود يخدم ٦٤ فقط على CDN
        // والحصري المجود يخدم ١٢٨ — قياساً حياً
        assertEquals("ar.minshawimujawwad", QuranReciters.byId("minshawi_mujawwad").fallbackEdition)
        assertEquals("ar.husarymujawwad", QuranReciters.byId("husary_mujawwad").fallbackEdition)
        // القراء الأربعة المستعادون يحتفظون بمعرفاتهم القديمة.
        assertEquals("al_banna", QuranReciters.byId("al_banna").id)
        assertEquals("tablaway", QuranReciters.byId("tablaway").id)
        assertEquals("qatami", QuranReciters.byId("qatami").id)
        assertEquals("dossary", QuranReciters.byId("dossary").id)
    }

    @Test
    fun `مرآة جت هب رابطها أصل السورة المضغوطة في إصداره — بلاغ alpha59`() {
        // بلاغ المالك: «عايز اخلي الاصوات دي تكون موجوده على سيرفر على
        // جت هب علشان نضمن ان التحميل يتم صح» — فالسورة أصلٌ واحد
        assertEquals(
            "https://github.com/Sawan4Art/noor-audio/releases/download/audio-v1/Abdul_Basit_Murattal_192kbps-002.zip",
            QuranReciters.mirrorSurahUrl(QuranReciters.byId("abdelbaset"), 2),
        )
        // جت هب يحصر ١٠٠٠ أصلٍ للإصدار — فالعفاسي في audio-v2
        assertEquals(
            "https://github.com/Sawan4Art/noor-audio/releases/download/audio-v2/Alafasy_128kbps-001.zip",
            QuranReciters.mirrorSurahUrl(QuranReciters.byId("alafasy"), 1),
        )
        assertEquals("Alafasy_128kbps-001.zip", QuranReciters.mirrorAssetName("Alafasy_128kbps", 1))
        // خارج النطاق يسير بأمان إلى حدوده
        assertEquals("Alafasy_128kbps-001.zip", QuranReciters.mirrorAssetName("Alafasy_128kbps", 0))
        assertEquals("Alafasy_128kbps-114.zip", QuranReciters.mirrorAssetName("Alafasy_128kbps", 200))
        // أصول القراء المستعادين موجودة في إصدارات المرآة المنشورة.
        assertEquals(5, QuranReciters.ALL.count { QuranReciters.mirrorRelease(it) == "audio-v1" })
        assertEquals(4, QuranReciters.ALL.count { QuranReciters.mirrorRelease(it) == "audio-v2" })
        assertEquals(1, QuranReciters.ALL.count { QuranReciters.mirrorRelease(it) == "audio-v3" })
        assertEquals(
            "https://github.com/Sawan4Art/noor-audio/releases/download/audio-v1/mahmoud_ali_al_banna_32kbps-001.zip",
            QuranReciters.mirrorSurahUrl(QuranReciters.byId("al_banna"), 1),
        )
        assertEquals(
            "https://github.com/Sawan4Art/noor-audio/releases/download/audio-v1/Mohammad_al_Tablaway_128kbps-114.zip",
            QuranReciters.mirrorSurahUrl(QuranReciters.byId("tablaway"), 114),
        )
        assertEquals(
            "https://github.com/Sawan4Art/noor-audio/releases/download/audio-v2/Nasser_Alqatami_128kbps-002.zip",
            QuranReciters.mirrorSurahUrl(QuranReciters.byId("qatami"), 2),
        )
        assertEquals(
            "https://github.com/Sawan4Art/noor-audio/releases/download/audio-v3/Yasser_Ad-Dussary_128kbps-003.zip",
            QuranReciters.mirrorSurahUrl(QuranReciters.byId("dossary"), 3),
        )
        // والمجودان الجديدان بلا أصول مرآة إطلاقاً — CDN طريقهما الأول
        assertEquals(null, QuranReciters.mirrorRelease(QuranReciters.byId("minshawi_mujawwad")))
        assertEquals(null, QuranReciters.mirrorRelease(QuranReciters.byId("husary_mujawwad")))
        assertEquals(null, QuranReciters.mirrorSurahUrl(QuranReciters.byId("minshawi_mujawwad"), 1))
        // وكل الشيوخ مجلداتهم بلا فراغات فأسماء الأصول روابط سليمة
        assertTrue(QuranReciters.ALL.all { !it.folder.contains(' ') })
    }
}

/** اختبارات رياضيات ملفات صوت الآيات (alpha54) */
class QuranAudioMathTest {

    @Test
    fun `اسم ملف الآية ثلاث خانات للسورة وثلاث للآية`() {
        assertEquals("001001.mp3", QuranAudioMath.ayahFileName(1, 1))
        assertEquals("002255.mp3", QuranAudioMath.ayahFileName(2, 255))
        assertEquals("114006.mp3", QuranAudioMath.ayahFileName(114, 6))
    }

    @Test
    fun `خارج النطاق يسير بأمان`() {
        assertEquals("114001.mp3", QuranAudioMath.ayahFileName(120, 1))
        assertEquals("001001.mp3", QuranAudioMath.ayahFileName(1, -5))
    }

    @Test
    fun `اسم مجلد السورة بثلاث خانات`() {
        assertEquals("surah_001", QuranAudioMath.surahDirName(1))
        assertEquals("surah_030", QuranAudioMath.surahDirName(30))
    }

    @Test
    fun `عدد ملفات التنزيل هو عدد الآيات`() {
        assertEquals(286, QuranAudioMath.surahFileCount(2, 286))
        assertEquals(0, QuranAudioMath.surahFileCount(2, -1))
    }

    @Test
    fun `تقدير الحجم خطي في عدد الآيات`() {
        assertEquals(0L, QuranAudioMath.estimatedBytes(0))
        assertEquals(
            QuranAudioMath.AYAH_ESTIMATED_BYTES * 7,
            QuranAudioMath.estimatedBytes(7),
        )
    }

    @Test
    fun `مدخلات ضغط المرآة السليمة فقط تمر — عقد alpha59`() {
        // اسم الآية المعتمد لسورتها يقبل
        assertTrue(QuranAudioMath.validZipEntry("001001.mp3", 1))
        assertTrue(QuranAudioMath.validZipEntry("002255.mp3", 2))
        assertTrue(QuranAudioMath.validZipEntry("114006.mp3", 114))
        // سورة غير المطلوبة يُرمى
        assertTrue(!QuranAudioMath.validZipEntry("001001.mp3", 2))
        assertTrue(!QuranAudioMath.validZipEntry("003001.mp3", 2))
        // وكل الغريب: مسارات ومجلدات وامتدادات وأسماء فارغة
        assertTrue(!QuranAudioMath.validZipEntry("../evil.mp3", 2))
        assertTrue(!QuranAudioMath.validZipEntry("folder/002001.mp3", 2))
        assertTrue(!QuranAudioMath.validZipEntry("002001.mp3.bak", 2))
        assertTrue(!QuranAudioMath.validZipEntry("002001.mp4", 2))
        assertTrue(!QuranAudioMath.validZipEntry("", 2))
        assertTrue(!QuranAudioMath.validZipEntry("surah_002", 2))
        // ورقم الآية يُستخرج من الاسم السليم وحده
        assertEquals(255, QuranAudioMath.zipEntryAyah("002255.mp3"))
        assertEquals(1, QuranAudioMath.zipEntryAyah("001001.mp3"))
        assertEquals(0, QuranAudioMath.zipEntryAyah("hackers.mp3"))
    }
}

/**
 * اختبارات مسار الصوت بعد الدراسة الحية (2026-11-13) — بلاغ المالك:
 * «ادرس كويس جدا طريق تنزيل و اصوات الشيوخ الموجوده داخل تطبيقات
 * المصحف علشان التنزيل للاصوات عندنا مش شغال و مش سريع» — عقد
 * المصدر الأول (CDN ١٢٨ لمن ثبت له بالقياس الحي) وعقد الاستسلام
 * المبكر للطريق الآية-آية.
 */
class QuranAudioRouteTest {

    @Test
    fun `الأربعة المتحقق منهم لهم رابط CDN مئة وثمانية وعشرون`() {
        // القياس الحي: هذه التقديرات تخدم /128 في مكتبة القرآن المفتوحة
        // (المحذوف جبريل كان خامسهم فخرج معه من العقد بحذفه)
        val four = listOf("minshawi", "husary", "muaiqly", "alafasy")
        for (id in four) {
            val reciter = QuranReciters.byId(id)
            assertEquals(
                "https://cdn.islamic.network/quran/audio/128/${reciter.fallbackEdition}/262.mp3",
                QuranReciters.cdnAyahUrl(reciter, 262),
            )
        }
    }

    @Test
    fun `من ليست جودته العالية ثبتة فلا رابط CDN مئة وثمانية وعشرين`() {
        // عبد الباسط والسديس على 192 في everyayah أرفع من 64 المكتبة
        // والبقية بلا إصدارٍ حيٍّ أصلاً — القياس الحي أرجع 403 على /128
        for (id in listOf("abdelbaset", "sudais")) {
            assertEquals(null, QuranReciters.cdnAyahUrl(QuranReciters.byId(id), 262))
        }
        // ومن لا إصدارٍ نظير حيّ له أصلاً فالـ null دائماً — والمنشاوي
        // المجود إصداره حيٌّ على ٦٤ فقط فلا رايةَ جودةٍ عاليةٍ له
        assertEquals(null, QuranReciters.cdnAyahUrl(QuranReciters.byId("minshawi_mujawwad"), 262))
    }

    @Test
    fun `فروع الاستضافة تعود للأصوات الأربعة المستعادة`() {
        val expected = mapOf(
            "al_banna" to "ayah-banna",
            "tablaway" to "ayah-tablawy",
            "qatami" to "ayah-qatami",
            "dossary" to "ayah-dossary",
        )
        for ((id, branch) in expected) {
            val reciter = QuranReciters.byId(id)
            assertEquals(branch, QuranReciters.hostAyahBranch(reciter))
            assertEquals(
                "https://cdn.jsdelivr.net/gh/Sawan4Art/noor-audio@" + branch + "/" + reciter.folder + "/002255.mp3",
                QuranReciters.hostedAyahUrl(reciter, 2, 255),
            )
            assertEquals(
                "https://raw.githubusercontent.com/Sawan4Art/noor-audio/" + branch + "/" + reciter.folder + "/002255.mp3",
                QuranReciters.hostedAyahRawUrl(reciter, 2, 255),
            )
        }
        for (reciter in QuranReciters.ALL.filter { it.id !in expected.keys }) {
            assertEquals(null, QuranReciters.hostAyahBranch(reciter))
        }
        for (reciter in QuranReciters.ALL) {
            assertEquals(null, QuranReciters.pagesAyahUrl(reciter, 2, 255))
        }
        // تغطية أصول المرآة الفعلية للقراء العشرة الذين لهم أرشيفات منشورة.
        val expectedReleases = mapOf(
            "abdelbaset" to "audio-v1",
            "minshawi" to "audio-v1",
            "husary" to "audio-v1",
            "al_banna" to "audio-v1",
            "tablaway" to "audio-v1",
            "sudais" to "audio-v2",
            "muaiqly" to "audio-v2",
            "qatami" to "audio-v2",
            "alafasy" to "audio-v2",
            "dossary" to "audio-v3",
        )
        for ((id, release) in expectedReleases) {
            val reciter = QuranReciters.byId(id)
            assertEquals(release, QuranReciters.mirrorRelease(reciter))
            for (sura in listOf(1, 114)) {
                assertTrue(QuranReciters.mirrorSurahUrl(reciter, sura)!!
                    .endsWith(QuranReciters.mirrorAssetName(reciter.folder, sura)))
            }
        }
    }

    @Test
    fun `المجودان حاضران بالمجلدات والإعدادات الصحيحة`() {
        val m = QuranReciters.byId("minshawi_mujawwad")
        assertEquals("Minshawy_Mujawwad_192kbps", m.folder)
        assertEquals(QuranReciters.Origin.EGYPTIAN, m.origin)
        assertEquals("مصر", m.country)
        assertFalse(m.cdnHighBitrate) // ar.minshawimujawwad بلا ١٢٨ قياساً حياً
        val h = QuranReciters.byId("husary_mujawwad")
        assertEquals("Husary_128kbps_Mujawwad", h.folder)
        assertTrue(h.cdnHighBitrate) // ar.husarymujawwad يخدم ١٢٨ قياساً حياً
        // واسم الملف الموحد يجري عليهما كما على الجميع
        assertEquals(
            "https://everyayah.com/data/Minshawy_Mujawwad_192kbps/002255.mp3",
            QuranReciters.ayahUrl(m, 2, 255),
        )
    }

    @Test
    fun `عدد أصحاب الجودة العالية خمسة بالضبط وكلهم أصحاب إصدار`() {
        // خمسة حتى v1.84 ثم الحصري المجود (ar.husarymujawwad يخدم ١٢٨
        // قياساً حياً) — فصاروا خمسة (v1.85)
        assertEquals(5, QuranReciters.ALL.count { it.cdnHighBitrate })
        assertTrue(
            QuranReciters.ALL.filter { it.cdnHighBitrate }
                .all { it.fallbackEdition != null },
        )
    }

    @Test
    fun `الأربعة المستعادون يستخدمون المرآة وفروع الاستضافة لا CDN`() {
        val noCdn = QuranReciters.ALL
            .filter { QuranReciters.hasNoCdnPath(it) }
            .map { it.id }
        assertEquals(listOf("al_banna", "tablaway", "qatami", "dossary"), noCdn)
        val withCdn = QuranReciters.ALL
            .filter { !QuranReciters.hasNoCdnPath(it) }
            .map { it.id }
        assertEquals(
            listOf(
                "abdelbaset", "minshawi", "minshawi_mujawwad", "husary",
                "husary_mujawwad", "sudais", "muaiqly", "alafasy",
            ),
            withCdn,
        )
        assertTrue(noCdn.all { QuranReciters.mirrorSurahUrl(QuranReciters.byId(it), 1) != null })
        assertTrue(noCdn.all { QuranReciters.hostAyahBranch(QuranReciters.byId(it)) != null })
    }

    @Test
    fun `كل مصادر الآية الفعلية مفعلة ولا يقتصر المسار على EveryAyah`() {
        for (reciter in QuranReciters.ALL) {
            val urls = QuranReciters.ayahSourceUrls(reciter, 2, 255, 262)
            assertTrue(urls.contains(QuranReciters.ayahUrl(reciter, 2, 255)))
            assertEquals(urls.distinct(), urls)
            val systemUrls = QuranReciters.ayahSystemFallbackUrls(reciter, 2, 255, 262)
            assertTrue(systemUrls.isNotEmpty())
            assertTrue(systemUrls.all { it in urls })
            assertTrue(systemUrls.contains(QuranReciters.ayahUrl(reciter, 2, 255)))
        }
        val expectedBranches = mapOf(
            "al_banna" to "ayah-banna",
            "tablaway" to "ayah-tablawy",
            "qatami" to "ayah-qatami",
            "dossary" to "ayah-dossary",
        )
        for ((id, branch) in expectedBranches) {
            val urls = QuranReciters.ayahSourceUrls(QuranReciters.byId(id), 2, 255, 262)
            assertTrue(urls.any { it.contains("cdn.jsdelivr.net/gh/Sawan4Art/noor-audio@$branch/") })
            assertTrue(urls.any { it.contains("fastly.jsdelivr.net/gh/Sawan4Art/noor-audio@$branch/") })
            assertTrue(urls.any { it.contains("raw.githack.com/Sawan4Art/noor-audio/$branch/") })
            assertTrue(urls.any { it.contains("raw.githubusercontent.com/Sawan4Art/noor-audio/$branch/") })
            assertTrue(urls.any { it.startsWith("https://everyayah.com/data/") })
        }
        // أصحاب إصدار CDN عالي الجودة يبدأون به قبل EveryAyah.
        val afasyUrls = QuranReciters.ayahSourceUrls(QuranReciters.byId("alafasy"), 2, 255, 262)
        assertTrue(afasyUrls.first().startsWith("https://cdn.islamic.network/quran/audio/128/"))
    }

    @Test
    fun `الاستسلام المبكر بلا نجاح عند بلوغ الحد فقط`() {
        // نجاحٌ صفرٌ وفشلٌ بلغ الحد أو فوقه = استسلام
        assertTrue(QuranAudioLibrary.shouldAbortPerAyah(0, 8, 8))
        assertTrue(QuranAudioLibrary.shouldAbortPerAyah(0, 12, 8))
        // دون الحد لا استسلام
        assertTrue(!QuranAudioLibrary.shouldAbortPerAyah(0, 7, 8))
        // أي نجاحٍ واحدٍ يلغي الاستسلام — المصدر حيّ فالطريق يجدي
        assertTrue(!QuranAudioLibrary.shouldAbortPerAyah(1, 50, 8))
        // والحد صفر = المرور الأخير بلا استسلامٍ أبداً مهما فشل
        assertTrue(!QuranAudioLibrary.shouldAbortPerAyah(0, 1000, 0))
    }
}
