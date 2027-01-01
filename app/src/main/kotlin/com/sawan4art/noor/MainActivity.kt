package com.sawan4art.noor

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import android.graphics.Color
import com.sawan4art.noor.data.SettingsRepository
import com.sawan4art.noor.data.ThemeMode
import com.sawan4art.noor.data.ThemeSnapshot
import com.sawan4art.noor.data.update.UpdateManager
import com.sawan4art.noor.domain.permissions.PermissionGate
import com.sawan4art.noor.ui.NoorApp
import com.sawan4art.noor.ui.home.HomeViewModel
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    /**
     * الأذونات تُطلب في حوارات منفصلة بالتتابع — درس v0.4.2:
     * الطلب المجمّع يجعل بعض الأجهزة تعرض حوار الموقع فقط وتُسقط الباقي صامتاً.
     *
     * **بوابة الصلاحيات** (alpha57 — بلاغ المالك: «في مشكله مع كل فتح
     * للتطبيق بيطلب اذن عدم الازعاج انا عايز طالما الاوذنات كلها تعمل
     * لا يطلب التطبيق الاذن مره اخرى الا اذا تم الغاء اذونات منها …
     * و لو حتى حدث المستخدم التطبيق ألا اذا طبعا اضفنا اذن اخر مستقبلا»):
     * لكل إذنٍ حالةٌ في [PermissionGate] تُخزَّن في DataStore — الممنوح
     * لا يُزاح أبداً حتى بعد أي تحديث، وغيرُ المسأل يُطلب، والممنوح
     * الذي فُقد يُطلب ثانيةً. رفض الإشعارات أو المنبهات الدقيقة يعيد
     * التوضيح والطلب في الفتح التالي، أما الصلاحيات الاختيارية فلا تكرر
     * الطلب بعد الرفض الأول. الرفض النهائي يوجّه إلى إعدادات التطبيق.
     *
     * السلسلة الكاملة (بترتيبها المعهود):
     * 1) الموقع الدقيق + التقريبي — المواقيت والقبلة.
     * 2) الإشعارات (33+) — تنبيهات الأذان والتحديث.
     * 3) المنبهات الدقيقة (31-32) — مواعيد الأذان بالثانية؛ على 33+
     *    USE_EXACT_ALARM ممنوح تلقائياً فلا خطوة.
     * 4) نافذة التنبيه كاملة الشاشة (34+) — انبثاق الأذان فوق القفل.
     * 5) عدم الإزعاج — لكتم أصوات الهاتف كاملاً بعد الإقامة.
     * أما بقية الأذونات في المانيفست (الإنترنت، الاهتزاز، الاستيقاظ،
     * الإقلاع، تثبيت التحديث) فممنوحة تلقائياً بلا حوار نظام.
     */
    private val steps = ArrayDeque<() -> Unit>()
    private var permissionFlowStarted = false
    private var permissionCheckRunning = false
    private var permissionFlowInProgress = false
    private var permissionStateBeforeFlow: Map<String, PermissionGate.PermState> = emptyMap()
    private var lastPermissionSnapshot: Map<String, Boolean>? = null

    /** مفاتيح السلسلة الجارية — تُحفظ حالتها عند اكتمالها */
    private var askedKeys: List<String> = emptyList()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        // بغض النظر عن النتيجة نكمل السلسلة؛ قرار إعادة الطلب محفوظ
        // في PermissionGate ويُنفذ في الفتح التالي للصلاحيات المهمة.
        launchNextStep()
    }

    /**
     * **البند ٦-ب — إذن الكتابة للأجهزة ٧-٩**: حفظ نسخة التحديث في
     * مجلد التنزيلات العام على الأجهزة القديمة يحتاج الإذن وقت
     * التشغيل لحظةَ الحاجة الفعلية فقط — الردّ يعود لمدير التحديث
     * فيُستكمل المسار تلقائياً بعد المنح أو يسقط لملف التطبيق الداخلي.
     */
    private val updateWritePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        com.sawan4art.noor.data.update.UpdateManager.onWritePermissionResult(granted)
    }

    /** خطوات صفحات النظام (المنبهات الدقيقة/كامل الشاشة/عدم الإزعاج):
     *  لا حاجة للنتيجة — الرجوع من الصفحة يكمل السلسلة بالحالة الفعلية */
    private val systemPageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { launchNextStep() }

    /** الوضع الحقيقي لكل إذن الآن — أساس قرار البوابة وحفظها بعدا */
    private fun currentlyGranted(): Map<String, Boolean> {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val background = Manifest.permission.ACCESS_BACKGROUND_LOCATION
        val notifications = Manifest.permission.POST_NOTIFICATIONS
        val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
        val alarm = getSystemService(ALARM_SERVICE) as? AlarmManager
        return mapOf(
            "location" to (
                ContextCompat.checkSelfPermission(this, fine) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
                ),
            "background_location" to (
                Build.VERSION.SDK_INT < 29 ||
                    ContextCompat.checkSelfPermission(this, background) == PackageManager.PERMISSION_GRANTED
                ),
            "notifications" to (
                Build.VERSION.SDK_INT < 33 ||
                    ContextCompat.checkSelfPermission(this, notifications) == PackageManager.PERMISSION_GRANTED
                ),
            "exact_alarm" to (
                Build.VERSION.SDK_INT !in 31..32 ||
                    (alarm != null && runCatching { alarm.canScheduleExactAlarms() }.getOrDefault(true))
                ),
            "full_screen" to (
                Build.VERSION.SDK_INT < 34 ||
                    (nm != null && runCatching { nm.canUseFullScreenIntent() }.getOrDefault(true))
                ),
            "dnd" to (nm != null && runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)),
        )
    }

    private fun permissionCopy(key: String): Pair<String, String> = when (key) {
        "location" -> "صلاحية الموقع" to "السماح بالموقع يفعّل تحديد مدينتك تلقائياً وحساب المواقيت بدقة أفضل."
        "background_location" -> "السماح بالموقع طوال الوقت" to "الميزة التلقائية تحتاج الموقع بالخلفية لتحديث المواقيت حتى لو التطبيق مقفول."
        "notifications" -> "صلاحية الإشعارات مهمة" to "بدونها قد لا تصلك تنبيهات الأذان والأذكار والتحديثات في موعدها."
        "exact_alarm" -> "صلاحية المنبهات الدقيقة مهمة" to "بدونها قد تتأخر تنبيهات الأذان عن وقتها المحدد."
        "full_screen" -> "عرض التنبيه فوق القفل" to "السماح بها يتيح إظهار شاشة تنبيه الأذان فوق شاشة القفل؛ ويمكنك الاستمرار بدونها."
        else -> "صلاحية عدم الإزعاج" to "تسمح للتطبيق بكتم الأصوات بعد الإقامة عند تفعيل الميزة."
    }

    private fun showPermissionPrompt(
        key: String,
        positiveLabel: String,
        onPositive: () -> Unit,
    ) {
        val (title, message) = permissionCopy(key)
        android.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(positiveLabel) { _, _ -> onPositive() }
            .setNegativeButton("لاحقاً") { _, _ -> launchNextStep() }
            .setOnCancelListener { launchNextStep() }
            .show()
    }

    private fun openAppPermissionSettings() {
        val intent = Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.parse("package:$packageName"),
        )
        runCatching { systemPageLauncher.launch(intent) }
            .onFailure { launchNextStep() }
    }

    /** إعادة طلب إذن وقتي مهم؛ وبعد الرفض النهائي نوجّه المستخدم لإعدادات التطبيق. */
    private fun requestRuntimePermission(key: String, permissions: Array<String>) {
        val previouslyAsked = permissionStateBeforeFlow[key]?.asked == true
        if (!previouslyAsked && key != "background_location") {
            permissionLauncher.launch(permissions)
            return
        }
        if (!previouslyAsked && key == "background_location") {
            showPermissionPrompt(key, "متابعة") {
                permissionLauncher.launch(permissions)
            }
            return
        }
        val canAskAgain = permissions.any { shouldShowRequestPermissionRationale(it) }
        if (canAskAgain) {
            showPermissionPrompt(key, "إعادة طلب الصلاحية") {
                permissionLauncher.launch(permissions)
            }
        } else {
            showPermissionPrompt(key, "فتح إعدادات التطبيق") {
                openAppPermissionSettings()
            }
        }
    }

    /** صلاحيات صفحات النظام لا تملك حوار Runtime؛ نوضح سبب إعادة فتح الصفحة بعد الرفض. */
    private fun requestSpecialAccess(key: String, intent: Intent) {
        val launch: () -> Unit = {
            runCatching { systemPageLauncher.launch(intent) }
                .onFailure { launchNextStep() }
            Unit
        }
        if (permissionStateBeforeFlow[key]?.asked == true || key == "exact_alarm" || key == "background_location") {
            showPermissionPrompt(key, "فتح الإعدادات", launch)
        } else {
            launch()
        }
    }

    /** خطوة واحدة لكل مفتاحٍ من مفاتيح البوابة المقرر طلبه */
    private fun enqueueStep(key: String) {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
        val notifications = Manifest.permission.POST_NOTIFICATIONS
        when (key) {
            "location" -> {
                if (ContextCompat.checkSelfPermission(this, fine) != PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(this, coarse) != PackageManager.PERMISSION_GRANTED
                ) {
                    steps.addLast { requestRuntimePermission("location", arrayOf(fine, coarse)) }
                }
            }
            "background_location" -> {
                if (Build.VERSION.SDK_INT < 29 ||
                    currentlyGranted()["location"] != true ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
                ) return
                steps.addLast {
                    if (Build.VERSION.SDK_INT >= 30) {
                        requestSpecialAccess(
                            "background_location",
                            Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:$packageName"),
                            ),
                        )
                    } else {
                        requestRuntimePermission(
                            "background_location",
                            arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                        )
                    }
                }
            }
            "notifications" -> {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(this, notifications) != PackageManager.PERMISSION_GRANTED
                ) {
                    steps.addLast { requestRuntimePermission("notifications", arrayOf(notifications)) }
                }
            }
            "exact_alarm" -> {
                if (Build.VERSION.SDK_INT !in 31..32) return
                steps.addLast {
                    requestSpecialAccess(
                        "exact_alarm",
                        Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM),
                    )
                }
            }
            "full_screen" -> {
                if (Build.VERSION.SDK_INT < 34) return
                steps.addLast {
                    requestSpecialAccess(
                        "full_screen",
                        Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName),
                    )
                }
            }
            "dnd" -> {
                steps.addLast {
                    requestSpecialAccess(
                        "dnd",
                        Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                    )
                }
            }
        }
    }

    private fun launchNextStep() {
        steps.removeFirstOrNull()?.invoke() ?: run {
            // السلسلة اكتملت — نثبت لقطة الحالة حتى لا نكرر الطلب فور العودة
            // من نافذة النظام، مع اكتشاف أي صلاحية كانت ممنوحة ثم سُحبت لاحقاً.
            permissionFlowInProgress = false
            lastPermissionSnapshot = currentlyGranted()
            lifecycleScope.launch {
                runCatching {
                    val settings = SettingsRepository(this@MainActivity)
                    val state = PermissionGate.fromJson(settings.permissionGateJsonOnce())
                    val asked = PermissionGate.markAsked(state, askedKeys, currentlyGranted())
                    settings.setPermissionGateJson(PermissionGate.toJson(asked))
                }.onFailure {
                    com.sawan4art.noor.util.CrashLog.breadcrumb(
                        "PermissionGate save failed: ${it.javaClass.simpleName}",
                    )
                }
            }
        }
    }

    /**
     * **بوابة الصلاحيات** — تُقرأ حالة كل إذنٍ من DataStore وتُقارن
     * بالوضع الحقيقي: يُبنى طلبٌ لأول مرة أو بعد سحب إذنٍ ممنوح،
     * ويُعاد طلب الإشعارات والمنبهات الدقيقة بعد الرفض في الفتح التالي.
     */
    private suspend fun shouldRunPermissionFlow(): Pair<List<String>, Map<String, Boolean>>? {
        val settings = SettingsRepository(this@MainActivity)
        val state = runCatching {
            PermissionGate.fromJson(settings.permissionGateJsonOnce())
        }.getOrElse {
            // فشل القراءة لا يُعامل كأول تشغيل حتى لا نعيد إزعاج المستخدم كل مرة.
            com.sawan4art.noor.util.CrashLog.breadcrumb(
                "PermissionGate read failed: ${it.javaClass.simpleName}",
            )
            return null
        }
        permissionStateBeforeFlow = state
        val now = currentlyGranted()
        val autoLocationEnabled = runCatching { settings.autoLocationOnce() }.getOrDefault(false)
        val activeKeys = if (autoLocationEnabled) {
            PermissionGate.KEYS
        } else {
            PermissionGate.KEYS.filterNot { it == "background_location" }
        }
        val retryKeys = if (autoLocationEnabled) {
            PermissionGate.RETRY_ON_DENIAL + "location"
        } else {
            PermissionGate.RETRY_ON_DENIAL
        }
        val toAsk = PermissionGate.decide(state, now, activeKeys, retryKeys)
        return if (toAsk.isEmpty()) null else toAsk to now
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // **البند ٧ — جـ (vc50150): أشرطة النظام قبل أول رسمٍ لا بعده** —
        // النمط يُشتق من مرآة الثيم المتزامنة (قُرئت في Application.onCreate
        // قبل هذا أصلاً) لا من وضع النظام وحده: من حفظ الداكن يبدأ النافذة
        // بأيقوناتٍ فاتحةٍ من أول إطارٍ فلا انقلابُ ألوانٍ بعد التركيب
        val snapshotDark = when (ThemeSnapshot.currentMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM ->
                (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
        }
        val barStyle = if (snapshotDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        applyImmersiveNav()
        handleUpdateIntent(intent)
        // البند ٦-ب — تسجيل طالب إذن الكتابة لمسار التنزيلات (٧-٩)
        com.sawan4art.noor.data.update.UpdateManager.writePermissionRequester = {
            updateWritePermissionLauncher.launch(
                com.sawan4art.noor.data.update.UpdateInstallRecovery.WRITE_PERMISSION_LEGACY,
            )
        }
        openWidgetSettings.value =
            intent?.action == com.sawan4art.noor.widget.NoorWidget.ACTION_OPEN_WIDGET_SETTINGS
        openWidgetId.value = if (openWidgetSettings.value) {
            intent?.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        } else {
            -1
        }
        setContent {
            // ثبات كثافة Compose (v1.87) وارتقاؤها للمسرح الموحّد (v1.98
            // بلاغ المالك: «بردو مشكله حجم الايقونات في التطبيق في بعض
            // الاجهزه تكون بشكل اصغر غير عندي على الجهاز») — الكثافة
            // تُقرأ من موارد النشاط المثبتة في BaseActivity (stageDpi من
            // أقصر ضلعٍ بالبكسل على أساس عرض تصميمٍ موحّد 360dp) فتطابق
            // screenWidthDp المحسوبةً بالكثافة نفسها — فأي عنصرٍ يُحسب
            // نسبةً من عرض الشاشة يقع في موضعه على كل جهاز، وحصة كل dp
            // واحدةٌ مهما اختلف الجهاز أو إعداد «حجم العرض»
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides
                    androidx.compose.ui.unit.Density(
                        density = resources.displayMetrics.density,
                        fontScale = BaseActivity.NOOR_FONT_SCALE,
                    ),
            ) {
                val viewModel: HomeViewModel = viewModel()
                NoorApp(viewModel, openWidgetSettings, openWidgetId)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // رجوع التركيز (من حوار أو من تطبيق آخر) يعيد الإخفاء — النظام
        // قد يُظهر الأشرطة عند التنقل بين النوافذ
        if (hasFocus) applyImmersiveNav()
    }

    /**
     * الشريط النظامي للهاتف يختفي عند فتح التطبيق ويظهر بسحب
     * المستخدم من الأسفل لأعلى (alpha28 توجيه المالك: «شريط التنقل
     * الخاص بالهاتف يخطي على شريط التنقل الخاص بالتطبيق .. عايز
     * شريط التنقل بتاع الهاتف يختفي عند فتح التطبيق و يظهر اذا سحب
     * المستخدم من الاسفل الى فوق»):
     *
     * - إخفاء شريط التنقل فقط — شريط الحالة يبقى ظاهراً كي لا يفقد
     *   المستخدم الوقت والبطارية.
     * - السلوك BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE: السحب من
     *   الأسفل يُظهره **عابراً فوق محتوى التطبيق** (overlay) ثم يختفي
     *   وحده بعد لحظات — لا يدفع محتوى التطبيق ولا يبقى عالقاً فوق
     *   شريط التطبيق الزجاجي، فانقلاب «الشريطين فوق بعض» انتهى.
     * - توافق كامل مع الأجهزة القديمة (WindowInsetsControllerCompat
     *   يعمل من API 24، وشريط الإيماءات وشريط الأزرار كلاهما مغطى).
     */
    private fun applyImmersiveNav() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // الإشعار يفتح التطبيق وهو حي — نفس المسار: فحص فوري فيفتح «ما الجديد»
        handleUpdateIntent(intent)
        // ضغطة الويدجت والنشاط حي — نفس المسار: فتح قسم إعدادات الويدجت (alpha63)
        if (intent.action == com.sawan4art.noor.widget.NoorWidget.ACTION_OPEN_WIDGET_SETTINGS) {
            openWidgetSettings.value = true
            openWidgetId.value =
                intent.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        }
    }

    /** ضغطة الويدجت على الشاشة تفتح قسم إعداداتها داخل التطبيق (alpha63) */
    private val openWidgetSettings = androidx.compose.runtime.mutableStateOf(false)

    /** ومعرّف الويدجت المضغوطة — المحرر يحرّر تخصيصها هي (الأشكال الستة) */
    private val openWidgetId = androidx.compose.runtime.mutableIntStateOf(-1)

    /** ضغط إشعار التحديث → إلغاء أي استبعاد + فحص فوري بلا سقف زمني
     *  فيظهر ملخص ما الجديد دائماً بضغطة الإشعار (alpha37) */
    private fun handleUpdateIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(UpdateManager.EXTRA_OPEN_UPDATE, false) == true) {
            UpdateManager.openFromNotification()
        }
    }

    override fun onResume() {
        super.onResume()
        // **v2.4.0 — إعادة التحقق من إذن التثبيت بعد الرجوع** (حزمة
        // التثبيت): لو كانت سلسلة التحديث واقفةً على «المصادر غير
        // المعروفة» ورجع المستخدم وقد منح الإذن، تُستكمل التنزيلات
        // والتثبيت تلقائياً بلا ضغطةٍ إضافية
        UpdateManager.onAppResumed()
        // بوابة الصلاحيات — يُبنى الطلب لمن يلزمه فقط (توجيه المالك alpha57):
        // الممنوح يعمل فلا يُزاح، وأولُ مرةٍ أو المفقود ممنوحٌ كان يُطلب
        val currentPermissions = currentlyGranted()
        val previousPermissions = lastPermissionSnapshot
        if (permissionFlowStarted && !permissionFlowInProgress && previousPermissions != null) {
            val permissionWasRevoked = previousPermissions.any { (key, wasGranted) ->
                wasGranted && currentPermissions[key] == false
            }
            if (permissionWasRevoked) {
                // سُحبت صلاحية كانت ممنوحة أثناء وجود التطبيق في الخلفية.
                permissionFlowStarted = false
            } else if (previousPermissions != currentPermissions) {
                // نحدّث اللقطة أيضاً عند منح صلاحية من صفحة الإعدادات؛
                // حتى نكتشف سحبها لاحقاً في دورة onResume.
                lastPermissionSnapshot = currentPermissions
            }
        }
        if (!permissionFlowStarted && !permissionCheckRunning) {
            permissionCheckRunning = true
            lifecycleScope.launch {
                try {
                    val plan = shouldRunPermissionFlow()
                    if (plan != null) {
                        permissionFlowStarted = true
                        permissionFlowInProgress = true
                        lastPermissionSnapshot = currentlyGranted()
                        askedKeys = plan.first
                        steps.clear()
                        for (key in plan.first) enqueueStep(key)
                        launchNextStep()
                    } else {
                        // اكتمل الفحص بلا طلب؛ لا نقرأ DataStore مجدداً مع كل onResume.
                        permissionFlowStarted = true
                        lastPermissionSnapshot = currentlyGranted()
                    }
                } finally {
                    permissionCheckRunning = false
                }
            }
        }
        // إشعار «الوقت المتبقي» الدائم + البلاطة السريعة — يظهران مع كل
        // إقلاعٍ إن كان المفتاح مفعّلاً (v1.81 بلاغ المالك: «مش مجرد
        // اشعار ثابت الاشعار الثابت ده شيله Quick Settings Tile يكون
        // داعم ليها») ويُغلقان إن طفأ المفتاح في مكانٍ آخر — الإحالة
        // لـrefreshFromSettings تحسب الصلاة القادمة الحية وتجدد
        // الإشعار بالعدّاد الحي وتطلب إعادة رسم البلاطة
        lifecycleScope.launch {
            runCatching {
                // refreshFromSettings مكتفيةٌ ذاتياً بمفتاحين مستقلين
                // (v1.82): الإشعار يظهر ويُغلق بمفتاحه والبلاطة بمفتاحها
                com.sawan4art.noor.util.QuickLaunch.refreshFromSettings(this@MainActivity)
            }
        }
    }
}
