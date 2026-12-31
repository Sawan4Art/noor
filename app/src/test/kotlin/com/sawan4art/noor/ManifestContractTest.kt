package com.sawan4art.noor

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * عقد المانيفست (توجيه المالك 2026-11-03):
 * «ضيف الاذونات دي في ملف AndroidManifest.xml علشان التطبيق يشتغل صح
 * معانا في المستقبل ويقوم بالوظائف كاملة بدون مشاكل من أندرويد 7 لحد
 * أندرويد 15 ... وكمان سجل المكونات دي (AlarmActivity, BootReceiver,
 * AlarmService) بالخصائص المطلوبة لتشغيل الشاشة فوق القفل والصوت في
 * الخلفية» — عقد يمنع ضياع أي إذنٍ من حزمة الجاهزية أو أي تسجيل مكوّن
 * (حذفُها أثناء تنظيفٍ قادم يفشل البناء فوراً بدل أن يكتشف في الميدان).
 *
 * الملف يُقرأ من شجرة المصدر مباشرة (اختبارات الجهاز الافتراضي تعمل
 * بمجلد الوحدة مجلداً عاملًا).
 */
class ManifestContractTest {

    private val manifest: Element by lazy {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("المانيفست غير موجود عند: $candidates — المجلد العامل: ${File(".").absolutePath}")
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
    }

    private fun permissions(): Set<String> =
        manifest.getElementsByTagName("uses-permission").let { nodes ->
            (0 until nodes.length).map { nodes.item(it) as Element }
                .map { it.getAttribute("android:name") }
                .toSet()
        }

    private fun component(tag: String, name: String): Element =
        manifest.getElementsByTagName(tag).let { nodes ->
            (0 until nodes.length).map { nodes.item(it) as Element }
                .firstOrNull { it.getAttribute("android:name") == name }
                ?: error("المكوّن $name غير مسجّل في المانيفست")
        }

    // ===== حزمة أذونات الجاهزية (طلب المالك الحرفي + المكمّلة) =====

    @Test
    fun `أذونات المالك التسع كلها معلنة حرفياً`() {
        val required = setOf(
            "android.permission.WAKE_LOCK",
            "android.permission.RECEIVE_BOOT_COMPLETED",
            "android.permission.VIBRATE",
            "android.permission.USE_FULL_SCREEN_INTENT",
            "android.permission.SCHEDULE_EXACT_ALARM",
            "android.permission.USE_EXACT_ALARM",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
        )
        val present = permissions()
        val missing = required - present
        assertTrue("أذونات ناقصة عن طلب المالك: $missing", missing.isEmpty())
    }

    /**
     * عقد alpha49 (توجيه المالك: «امنح التطبيق اذونات عدم الازعاج»):
     * كتم أصوات الهاتف كاملاً بعد الإقامة يحتاج إذن عدم الإزعاج معلناً
     * — يُمنح من صفحة النظام ضمن سلسلة الصلاحيات.
     */
    @Test
    fun `إذن عدم الإزعاج معلن لكتم ما بعد الإقامة`() {
        assertTrue(
            "ACCESS_NOTIFICATION_POLICY مفقودة — كتم ما بعد الإقامة الكامل معطّل",
            "android.permission.ACCESS_NOTIFICATION_POLICY" in permissions(),
        )
    }

    @Test
    fun `أذونات الأساس الوظيفي باقية — الموقع والشبكة والخلفية`() {
        val required = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION",
        )
        val present = permissions()
        val missing = required - present
        assertTrue("أذونات أساسية ناقصة: $missing", missing.isEmpty())
    }

    @Test
    fun `منتقي الصوت الآمن لا يحتاج صلاحيات قراءة التخزين العامة`() {
        val present = permissions()
        assertFalse("لا نطلب READ_MEDIA_AUDIO مع استخدام منتقي ملفات النظام", "android.permission.READ_MEDIA_AUDIO" in present)
        assertFalse("لا نطلب READ_EXTERNAL_STORAGE مع التخزين الخاص بالتطبيق", "android.permission.READ_EXTERNAL_STORAGE" in present)
    }

    /**
     * عقد alpha48 (توجيه المالك: «التحديث بقا يفتح المتصفح انا مش
     * عايز كده»): التحديث الداخلي عاد بالطريق القياسي الآمن — إذن
     * التثبيت إلزامي وموفّر الملفات إلزامي على ملف النسخة داخل ملفات
     * التطبيق فقط (التنزيل بمدير النظام والفتح بمثبّت أندرويد الرسمي).
     * حذف أيٍّ منهما يفشل البناء فوراً.
     */
    @Test
    fun `إذن التثبيت وموفر الملفات عادا للتحديث الداخلي`() {
        val present = permissions()
        assertTrue(
            "REQUEST_INSTALL_PACKAGES إلزامية منذ alpha48 — التحديث من داخل التطبيق",
            "android.permission.REQUEST_INSTALL_PACKAGES" in present,
        )
        val providers = manifest.getElementsByTagName("provider").let { nodes ->
            (0 until nodes.length).map { nodes.item(it) as Element }
        }
        val fileProvider = providers.firstOrNull {
            it.getAttribute("android:name") == "androidx.core.content.FileProvider"
        } ?: error("موفّر الملفات مفقود — فتح مثبّت النظام للتحديث الداخلي معطّل")
        assertEquals(
            "موفّر الملفات بلا تصدير خارجي",
            "false",
            fileProvider.getAttribute("android:exported"),
        )
        assertEquals(
            "موفّر الملفات بلا منح أذونات قراءة",
            "true",
            fileProvider.getAttribute("android:grantUriPermissions"),
        )
        assertTrue(
            "سلطة الموفّر يجب أن تنتهي بـ.fileprovider",
            fileProvider.getAttribute("android:authorities").endsWith(".fileprovider"),
        )
    }

    /**
     * عقد البند ٦ (توجيه المالك 2026-12-31 — آلية التحديث الداخلي):
     * مسار مدير الملفات عند فشل التثبيت المباشر يحفظ النسخة في مجلد
     * التنزيلات العام — على الأجهزة ٧-٩ بإذن الكتابة وقت التشغيل معلَنٌ
     * بmaxSdkVersion=28 (أندرويد ١٠+ يكفيه MediaStore.Downloads بلا أي
     * إذن)، ومستقبِل اكتمال التحديث مسجَّل بلا تصديرٍ لحذف الملف
     * تلقائياً فور اكتمال التثبيت.
     */
    @Test
    fun `أذونات ومستقبل مسار مدير الملفات للتحديث معلنة`() {
        val writes = manifest.getElementsByTagName("uses-permission").let { nodes ->
            (0 until nodes.length).map { nodes.item(it) as Element }
                .filter { it.getAttribute("android:name") == "android.permission.WRITE_EXTERNAL_STORAGE" }
        }
        assertTrue("WRITE_EXTERNAL_STORAGE مفقودة لمسار التنزيلات (٧-٩)", writes.isNotEmpty())
        assertEquals(
            "إذن الكتابة يجب أن ينتهي عند SDK 28 — أندرويد ١٠+ بلا أي إذن تخزين",
            "28",
            writes.first().getAttribute("android:maxSdkVersion"),
        )
        // ولا قراءةٍ للتخزين العام في أي حال (عقد alpha48 الباقي)
        val present = permissions()
        assertFalse(
            "READ_EXTERNAL_STORAGE تعود خطأً",
            "android.permission.READ_EXTERNAL_STORAGE" in present,
        )
        val cleanup = component("receiver", ".data.update.UpdateInstallCleanupReceiver")
        assertEquals("false", cleanup.getAttribute("android:exported"))
        val actions = cleanup.getElementsByTagName("action").let { nodes ->
            (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("android:name") }
        }
        assertTrue(
            "فلتر MY_PACKAGE_REPLACED ناقص — الحذف التلقائي بعد التثبيت معطّل — وجدنا: $actions",
            "android.intent.action.MY_PACKAGE_REPLACED" in actions,
        )
    }

    @Test
    fun `مكمّلات الكفاءة معلنة — إشعال الشاشة واستثناء توفير البطارية`() {
        val present = permissions()
        // أندرويد ١٤+: إشعال الشاشة من شاشة المنبه إذن معلن
        assertTrue("TURN_SCREEN_ON مفقودة", "android.permission.TURN_SCREEN_ON" in present)
        // كفاءة الأذان: هواتف الشركات تقتل المنبهات في التوفير الشديد
        assertTrue(
            "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS مفقودة",
            "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" in present,
        )
    }

    @Test
    fun `المنبه الدقيق بنمطه الصحيح — SCHEDULE للقديم وUSE للجديد`() {
        val present = permissions()
        assertTrue("SCHEDULE_EXACT_ALARM مفقودة", "android.permission.SCHEDULE_EXACT_ALARM" in present)
        assertTrue("USE_EXACT_ALARM مفقودة", "android.permission.USE_EXACT_ALARM" in present)
    }

    // ===== تسجيل مكونات المنبه الثلاثة بخصائصها =====

    @Test
    fun `شاشة المنبه مسجلة فوق القفل وبلا تصدير خارجي`() {
        val activity = component("activity", ".alarm.AlarmActivity")
        assertEquals("true", activity.getAttribute("android:showWhenLocked"))
        assertEquals("true", activity.getAttribute("android:turnScreenOn"))
        assertEquals("false", activity.getAttribute("android:exported"))
        assertEquals("true", activity.getAttribute("android:excludeFromRecents"))
    }

    @Test
    fun `مستقبل الإقلاع مسجل صريح التصدير مع فلتر BOOT_COMPLETED`() {
        val receiver = component("receiver", ".alarm.BootReceiver")
        assertEquals("true", receiver.getAttribute("android:exported"))
        val actions = receiver.getElementsByTagName("action").let { nodes ->
            (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("android:name") }
        }
        assertTrue(
            "فلتر الإقلاع ناقص — وجدنا: $actions",
            "android.intent.action.BOOT_COMPLETED" in actions,
        )
    }

    @Test
    fun `خدمة المنبه خدمة أمامية بنوع تشغيل الوسائط وبلا تصدير`() {
        val service = component("service", ".alarm.AlarmService")
        assertEquals("false", service.getAttribute("android:exported"))
        assertEquals(
            "النوع الأمامي خطأ — صوت الأذان يحتاج تشغيل وسائط",
            "mediaPlayback",
            service.getAttribute("android:foregroundServiceType"),
        )
    }

    /**
     * عقد alpha57 (بلاغ المالك: «تحميل اصوات الشيوخ مش شغال»):
     * خدمة التنزيل الأمامية بنوع dataSync وإذنها المعلن — فبلا الخدمة
     * تموت العملية بإغلاق التطبيق وينقطع التنزيل، وبلا نوعِها المعلن
     * ينهار الإقلاع على أندرويد ١٤+.
     */
    @Test
    fun `خدمة تنزيل التلاوة أمامية بنوع مزامنة البيانات وإذنها معلن`() {
        val service = component("service", ".data.mushaf.QuranDownloadService")
        assertEquals("false", service.getAttribute("android:exported"))
        assertEquals(
            "النوع الأمامي خطأ — تنزيل التلاوة يحتاج مزامنة بيانات",
            "dataSync",
            service.getAttribute("android:foregroundServiceType"),
        )
        assertTrue(
            "FOREGROUND_SERVICE_DATA_SYNC مفقودة — الخدمة تنهار على ٣٤+",
            "android.permission.FOREGROUND_SERVICE_DATA_SYNC" in permissions(),
        )
    }

    /**
     * عقد alpha57: ويدجتٌ واحدة لا أكثر — بلاغ المالك: «خليها ويدجيت
     * واحده و قابلة للتخصيص بالكامل» — وأي مستقبل ويدجتٍ قديمٍ باقٍ
     * يُعدّ انحرافاً عن العقد.
     */
    @Test
    fun `ويدجت واحدة لا أكثر بمستقبلها الواحد`() {
        val receivers = manifest.getElementsByTagName("receiver").let { nodes ->
            (0 until nodes.length).map { nodes.item(it) as Element }
                .map { it.getAttribute("android:name") }
                .filter { it.startsWith(".widget.") }
        }
        // بلاغ المالك 2026-11-11: الأشكال الستة مستقبِلات مستقلة بمعايناتها
        assertEquals(
            "الشكل الافتراضي والأشكال الستة",
            listOf(
                ".widget.NoorWidget",
                ".widget.NoorWidgetPreset1", ".widget.NoorWidgetPreset2",
                ".widget.NoorWidgetPreset3", ".widget.NoorWidgetPreset4",
                ".widget.NoorWidgetPreset5", ".widget.NoorWidgetPreset6",
            ),
            receivers,
        )
    }

    /**
     * عقد alpha57: إعدادات الشبكة تُثبَّت على التطبيق — جذر Let's Encrypt
     * مرفقٌ كي يعمل تنزيل التلاوة على أندرويد ٧.٠ وما بعده.
     */
    @Test
    fun `إعدادات الشبكة مثبتة على التطبيق`() {
        val app = manifest.getElementsByTagName("application").item(0) as Element
        assertEquals(
            "@xml/network_security_config",
            app.getAttribute("android:networkSecurityConfig"),
        )
    }

    // ===== أصناف المكونات موجودة فعلاً في الشجرة (لا مراجع معلقة) =====

    @Test
    fun `أصناف المكونات الثلاثة ملفات موجودة في الحزمة`() {
        val base = "src/main/kotlin/com/sawan4art/noor/alarm"
        val alt = "app/src/main/kotlin/com/sawan4art/noor/alarm"
        val root = listOf(base, alt).firstOrNull { File(it).isDirectory }
            ?: error("حزمة alarm غير موجودة عند: $base أو $alt")
        listOf("AlarmActivity.kt", "BootReceiver.kt", "AlarmService.kt").forEach { name ->
            assertNotNull("ملف $name مفقود", File(root, name).takeIf { it.isFile })
        }
    }
}
