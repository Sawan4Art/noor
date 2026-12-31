package com.sawan4art.noor.data.update

import android.content.Context
import android.util.Log
import com.sawan4art.noor.BuildConfig
import com.sawan4art.noor.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/**
 * مدير التحديثات — منسق السلسلة: فحص عند **كل فتح للتطبيق** + فحص دوري
 * في الخلفية (12 ساعة) + **إشعار متكرر كل ١٢ ساعة ما دام التحديث لم يُثبَّت**
 * (alpha37) + ملخص «ما الجديد».
 *
 * **alpha48 — عودة التحديث من جوّه التطبيق بلا متصفح**: بلاغ المالك
 * «التحديث بقا يفتح المتصفح انا مش عايز كده» — بعد أن كانت alpha46
 * قد سلّمت التنزيل للمتصفح خوفاً من فحص جوجل. الطريق الجديد أهدأ
 * ما يمكن: التنزيل بمدير تنزيل النظام نفسه (التطبيق لا يلمس بايتات
 * الملف) ثم فتح مثبّت أندرويد الرسمي عبر موفّر الملفات — سلوكٌ قياسي
 * لا كود تثبيت مصنوعاً داخلياً، ومع خطوة إذن «التثبيت من هذا المصدر»
 * مرة واحدة قبل أول تنزيل.
 *
 * alpha35 إصلاح بلاغ المالك «لا مظهرش» — كان الفحص عند الفتح بسقفٍ
 * ٣ ساعات فكانت النسخة الجديدة تمرّ صامتاً ساعاتٍ إذا كان آخر فحص
 * حديثاً: كل فتحات المستخدم داخل السقف لا تفحص ولا تُشعر. الآن كل
 * فتحٍ بارد يفحص فعلاً (نشرُ الإشعار ثوانٍ من صدور النسخة)، وتكفي
 * أرضية دقيقةٍ داخل العملية لضبط كثرة الطلبات عند دوران الشاشة
 * وتغيير المظهر — والفحص اليدوي من الإعدادات بلا أرضية كما هو.
 */
object UpdateManager {

    private const val TAG = "UpdateManager"

    /** Extra نية فتح التحديث — يأتي من ضغط إشعار التحديث */
    const val EXTRA_OPEN_UPDATE = "noor_extra_open_update"

    /** أرضية الفحص داخل العملية — طلب HTTP كل دقيقة على الأكثر في
     *  الجلسة الواحدة، ضد تكرار الدوران وتغيير المظهر لا ضد الفتح */
    private const val PROCESS_CHECK_FLOOR_MS = 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var appContext: Context
    private lateinit var repository: SettingsRepository

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state

    /** حالة تنزيل النسخة الجديدة داخل التطبيق (alpha48) */
    private val _download = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val download: StateFlow<DownloadState> = _download

    /** آخر نسخة استبعد المالك حوارها — لا يُعاد إزعاجه بها حتى تصدر بعدها نسخة */
    private val _dismissedVersion = MutableStateFlow<String?>(null)
    val dismissedVersion: StateFlow<String?> = _dismissedVersion

    val currentVersion: String = BuildConfig.VERSION_NAME
    val currentVersionCode: Int = BuildConfig.VERSION_CODE

    private var initialized = false
    private var checkRunning = false

    /** زمن انتهاء آخر فحص مكتمل (ساعة تشغيل العملية الرتيبة) */
    @Volatile
    private var lastFinishedCheckElapsed = Long.MIN_VALUE / 2

    /** يُنادى من NoorApplication — قناة الإشعار وجدولة الفاحص الدوري عند من يجدها */
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        repository = SettingsRepository(appContext)
        scope.launch {
            _dismissedVersion.value = repository.updatePrefs.first().dismissedVersion
        }
        // البند ٦-ج — الحذف التلقائي للـAPK المعلّق بعد تأكيد التثبيت:
        // أول فتحٍ للنسخة الجديدة يمسح الملف ويُلغي الإشعار وينقي البيانات
        // (والمستقبل MY_PACKAGE_REPLACED يفعل الأمر نفسه لحظة التحديث)
        scope.launch {
            runCatching { UpdateInstallRecovery.consumeIfInstalled(appContext) }
        }
    }

    /** فحص عند فتح التطبيق — كل فتحٍ بارد يفحص فعلاً كي يصل إشعار
     *  النسخة الجديدة فوراً، وأرضية الدقيقة تحمي من تكرار الطلبات
     *  عند دوران الشاشة وتغيير المظهر داخل الجلسة نفسها */
    fun onAppStart() {
        if (!initialized) return
        val sinceLast = android.os.SystemClock.elapsedRealtime() - lastFinishedCheckElapsed
        if (sinceLast < PROCESS_CHECK_FLOOR_MS) return
        if (_state.value is UpdateUiState.Checking) return
        scope.launch { check(auto = true) }
    }

    /** فحص يدوي فوري (زر الإعدادات أو ضغط الإشعار) — بلا سقف زمني */
    fun checkNow() {
        if (!initialized || checkRunning) return
        scope.launch { check(auto = false) }
    }

    /** فحص الخلفية الدوري — نفس مسار الفحص التلقائي مع الإشعار */
    suspend fun backgroundCheck() = check(auto = true)

    private suspend fun check(auto: Boolean) {
        if (checkRunning) return
        checkRunning = true
        _state.value = UpdateUiState.Checking
        try {
            val info = UpdateChecker.check(currentVersion)
            repository.setUpdateChecked(System.currentTimeMillis())
            _state.value = if (info != null) {
                maybeNotify(info)
                // v1.89 — الفحص التلقائي يجد نسخة → تنزيلٌ صامتٌ بتفضيل
                // المالك (مفعّل؟ على أي شبكة؟) ثم إشعار «جاهز للتثبيت»
                if (auto) maybeAutoDownload(info)
                UpdateUiState.Available(info)
            } else {
                UpdateUiState.UpToDate(currentVersion)
            }
        } catch (t: Throwable) {
            // الفحص التلقائي الصامت لا يزعج بحالة فشل — يبقى الفشل للفحص اليدوي
            _state.value = if (auto) UpdateUiState.Idle
            else UpdateUiState.Failed(failureMessage(t), null)
        } finally {
            checkRunning = false
            lastFinishedCheckElapsed = android.os.SystemClock.elapsedRealtime()
        }
    }

    /**
     * الإشعار يتكرر ما دام التحديث لم يُثبَّت — تذكير كل ١٢ ساعة للنسخة
     * نفسها (alpha37 بلاغ المالك: «عايز الاشعار ده يوصل لو كتير لو
     * المستخدم محدثش») وبمجرد نسخة أحدث من آخر إشعار يُشعَر فوراً —
     * بلون الثيم المختار.
     */
    private suspend fun maybeNotify(info: UpdateInfo) {
        val prefs = repository.updatePrefs.first()
        val shouldNotify = UpdateNotifyPolicy.shouldNotify(
            notifiedVersion = prefs.notifiedVersion,
            lastNotifiedAt = prefs.lastNotifiedAt,
            candidateTag = info.tag,
            now = System.currentTimeMillis(),
        )
        if (!shouldNotify) return
        // لون الثيم المختار (alpha19) — فشل قراءته لا يمنع الإشعار
        val accentArgb = runCatching {
            UpdateNotifier.themedAccentArgb(
                appContext,
                repository.settings.first().accentId,
            )
        }.getOrNull()
        // **النشر الفعلي فقط يُحفظ كنسخة أُشعر عنها** — تعطيل إذن
        // الإشعارات (٣٣+) أو فشل النشر لا يضيّع إشعار النسخة: يُترك
        // الوسم غير محفوظ فيعيد الفحص القادم (عند الفتح أو الدوري
        // كل ١٢ ساعة) محاولة الإشعار حتى يصل للمستخدم فعلاً
        if (UpdateNotifier.notifyNewVersion(appContext, info, accentArgb)) {
            repository.setNotifiedVersion(info.tag)
        }
    }

    /** محاولة تلقائية واحدة لكل نسخةٍ في العملية — الفشل لا يعيد
     *  الضغط على الشبكة عند كل فحصٍ لاحقٍ في الجلسة نفسها */
    private var autoAttemptedTag: String? = null

    /**
     * **التنزيل التلقائي الصامت** (v1.89) — قراءة التفضيلات، تحقق
     * السياسة النقية [UpdateAutoPolicy]، ثم التنزيل داخل مسار التطبيق
     * الخاص نفسه، وعند الاكتمال إشعار «التحديث جاهز للتثبيت» — بلا
     * فتح مثبّت النظام فجأةً فوق المستخدم وهو يعمل.
     */
    private suspend fun maybeAutoDownload(info: UpdateInfo) {
        if (autoAttemptedTag == info.tag) return
        val prefs = repository.updatePrefs.first()
        if (!prefs.autoUpdateEnabled) return
        val networkOk = networkUnmeteredNow()
        val downloadIdle = _download.value is DownloadState.Idle ||
            _download.value is DownloadState.Failed
        val canInstall = UpdateInstaller.canInstall(appContext)
        if (!UpdateAutoPolicy.shouldDownload(
                autoEnabled = prefs.autoUpdateEnabled,
                wifiOnly = prefs.autoUpdateWifiOnly,
                networkUnmetered = networkOk,
                downloadIdle = downloadIdle,
                canInstall = canInstall,
            )
        ) return
        autoAttemptedTag = info.tag
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            val result = UpdateInstaller.download(appContext, info) { percent ->
                val current = _download.value
                if (current is DownloadState.Running && current.percent != percent) {
                    _download.value = DownloadState.Running(percent)
                }
            }
            scope.launch {
                when (result) {
                    is DownloadState.Done -> {
                        _download.value = DownloadState.Done
                        UpdateNotifier.notifyReadyToInstall(appContext, info.versionName)
                    }
                    is DownloadState.Failed -> _download.value = result
                    else -> Unit
                }
            }
        }
    }

    /** هل شبكة الوضع الحالي غير محسوبة (Wi-Fi)؟ — لأجل «وايفاي فقط» */
    private fun networkUnmeteredNow(): Boolean = runCatching {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager ?: return false
        val nw = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(nw) ?: return false
        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED) &&
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }.getOrDefault(false)

    /** آخر نسخةٍ عرضت حاجتها لإذن التثبيت — تُستكمل عند الرجوع (v2.4.0) */
    @Volatile
    private var pendingPermissionInfo: UpdateInfo? = null

    /** نسخةٌ تنتظر إذن الكتابة على الأجهزة ٧-٩ لمسار التنزيلات (البند ٦) */
    @Volatile
    private var pendingManualInfo: UpdateInfo? = null

    /** طالب إذن الكتابة وقت التشغيل — يسجّله MainActivity (البند ٦-ب) */
    @Volatile
    var writePermissionRequester: (() -> Unit)? = null

    /**
     * تنزيل النسخة من داخل التطبيق ثم **التثبيت بجلسة PackageInstaller**
     * (v2.4.0 — حزمة التثبيت: «استبدل Intent التثبيت القديم»): اتصال
     * HTTPS مباشر داخل مسار التطبيق الخاص، تحقق SHA-256 إجباري، ثم
     * جلسة تثبيتٍ نظامية MODE_FULL_INSTALL بحوار تأكيد النظام — بلا
     * متصفحٍ وبلا تثبيتٍ صامت. ضغطةٌ أخرى على الزر أثناء جاهزية الملف
     * أو بعد فشل جلسةٍ سابقة تعيد التثبيت مباشرةً بلا تنزيلٍ ثانٍ.
     */
    fun downloadAndInstall(info: UpdateInfo) {
        if (!initialized) return
        when (val current = _download.value) {
            is DownloadState.Running -> return
            is DownloadState.Installing -> return
            // الملف جاهز (أو فشل تثبيتٌ سابق والملف باقٍ) — ثبّت مباشرةً،
            // وإلا فجهازٌ مُتذكَّرُ الفشل يذهب للمسار اليدوي فوراً (البند ٦-د)
            is DownloadState.Done, is DownloadState.InstallFailed -> {
                if (UpdateInstaller.readyApk(appContext) != null) {
                    if (UpdateInstallRecovery.shouldSkipDirectInstall(appContext)) {
                        enterManualInstall(info)
                    } else {
                        startInstall(info)
                    }
                    return
                }
            }
            else -> Unit
        }
        if (!UpdateInstaller.canInstall(appContext)) {
            _download.value = DownloadState.NeedsPermission
            pendingPermissionInfo = info
            UpdateInstaller.openInstallPermissionSettings(appContext)
            return
        }
        // البند ٦-ج — معلَّقٌ قديمٌ لم يُثبَّت يمضي قبل تنزيلٍ بديلٍ أحدث
        runCatching { UpdateInstallRecovery.cleanupOldPending(appContext) }
        pendingManualInfo = null
        _download.value = DownloadState.Running(0)
        scope.launch(Dispatchers.IO) {
            val result = UpdateInstaller.download(appContext, info) { percent ->
                // التقدم يصل من خيط التنزيل — نحدّث الحالة الآمنة قيمةً قيمة
                val current = _download.value
                if (current is DownloadState.Running && current.percent != percent) {
                    _download.value = DownloadState.Running(percent)
                }
            }
            // فتح المثبّت وتحديث الحالة النهائية على الخيط الرئيسي
            scope.launch {
                when (result) {
                    is DownloadState.Done -> {
                        _download.value = DownloadState.Done
                        UpdateNotifier.notifyReadyToInstall(appContext, info.versionName)
                        // **v2.4.0 — التثبيت فور الجاهزية** بجلسة PackageInstaller
                        // **البند ٦-د — جهازٌ مُتذكَّر الفشل يذهب للمسار اليدوي**
                        if (UpdateInstallRecovery.shouldSkipDirectInstall(appContext)) {
                            enterManualInstall(info)
                        } else {
                            startInstall(info)
                        }
                    }
                    is DownloadState.Failed -> _download.value = result
                    else -> Unit
                }
            }
        }
    }

    /**
     * **v2.4.0 — جلسة التثبيت** — يكتب الملف في Session بfsync ثم
     * commit بمستقبِل نتيجةٍ (FLAG_MUTABLE على ١٢+)، والنتيجة STATUS_*
     * تحدّث الحالة للواجهة برسالتها العربية وتشخيص الشركة — والنافذة
     * النظامية للمستخدم حتمية فلا تثبيتًا صامتًا.
     */
    private fun startInstall(info: UpdateInfo) {
        Log.i(TAG, "بدء جلسة تثبيت النسخة ${info.versionName}")
        _download.value = DownloadState.Installing
        UpdateInstaller.installApk(appContext) { result ->
            scope.launch {
                when (result) {
                    is UpdateInstaller.InstallResult.Success -> {
                        Log.i(TAG, "التثبيت نجح — النسخة ${info.versionName} على الجهاز")
                        _download.value = DownloadState.Installed
                        // البند ٦-د — النجاح المباشر يصفّر علامة «تذكّر الجهاز»
                        UpdateInstallRecovery.resetDirectInstallFailure(appContext)
                    }
                    is UpdateInstaller.InstallResult.PendingUserAction -> {
                        // نافذة تأكيد النظام مفتوحة — الحالة تبقى «جارٍ التثبيت»
                        _download.value = DownloadState.Installing
                    }
                    is UpdateInstaller.InstallResult.Failure -> {
                        Log.w(TAG, "التثبيت فشل (كود=${result.statusCode}): ${result.message}")
                        // البند ٦-د — أول فشلٍ يزرع علامة الجهاز
                        UpdateInstallRecovery.markDirectInstallFailed(appContext)
                        // البند ٦-ب — التعافي: التنزيلات + مدير الملفات + إشعار
                        enterManualInstall(info)
                    }
                }
            }
        }
    }

    /** كود النسخة من ملف الـAPK نفسه — أساس قرار الحذف التلقائي (٦-ج) */
    private fun archiveVersionCode(file: File): Int {
        val info = runCatching {
            appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        }.getOrNull()
        return info?.let {
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                it.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                it.versionCode
            }
        } ?: 0
    }

    /**
     * **البند ٦-ب — مسار مدير الملفات**: النسخة تُحفَظ في مجلد التنزيلات
     * العام (MediaStore على ١٠+ بلا إذن، وبإذن الكتابة على ٧-٩) ويُنشر
     * إشعارٌ بزر «فتح مدير الملفات»، وإذا تعذّر الحفظ العام يبقى الملف
     * الداخلي مع «فتح باستخدام» وعرض اسم الملف والمسار. بيانات الملف
     * المعلَّق (URI/مسار + versionCode + SHA-256) تُحفَظ للحدف التلقائي.
     */
    private fun enterManualInstall(info: UpdateInfo) {
        val file = UpdateInstaller.readyApk(appContext)
        if (file == null) {
            _download.value = DownloadState.Failed(
                "ملف النسخة غير موجود على الجهاز — اضغط «تحديث الآن» لتنزيله من جديد",
            )
            return
        }
        _download.value = DownloadState.Installing
        scope.launch(Dispatchers.IO) {
            val pendingCode = archiveVersionCode(file)
            val fileName = UpdateInstallRecovery.downloadsFileName(appContext, info.versionName)
            when (val saved = UpdateInstallRecovery.saveApkToDownloads(appContext, file, fileName)) {
                is UpdateInstallRecovery.SaveResult.Saved -> {
                    // النسخة العامة في التنزيلات هي المرجع المعلَّق —
                    // والنسخة الداخلية تكرارٌ يُمسح توفيراً للمساحة
                    runCatching { file.delete() }
                    UpdateInstallRecovery.recordPending(
                        appContext,
                        uri = saved.uri,
                        path = null,
                        fileName = saved.fileName,
                        versionCode = pendingCode,
                        versionName = info.versionName,
                        sha256 = info.sha256,
                    )
                    UpdateInstallRecovery.notifyManualInstall(appContext, saved.fileName, info.versionName)
                    _download.value = DownloadState.ManualInstall(
                        fileName = saved.fileName,
                        versionName = info.versionName,
                        pathLabel = "Download/${saved.fileName}",
                        inPublicDownloads = true,
                    )
                }
                is UpdateInstallRecovery.SaveResult.NeedsWritePermission -> {
                    // الأجهزة ٧-٩ بلا إذن كتابةٍ — يُطلب من MainActivity
                    // ويُستكمل الحفظ تلقائياً بعد الردّ (عبر onWritePermissionResult)
                    pendingManualInfo = info
                    _download.value = DownloadState.ManualInstall(
                        fileName = fileName,
                        versionName = info.versionName,
                        pathLabel = null,
                        inPublicDownloads = false,
                        needsWritePermission = true,
                    )
                    val hook = writePermissionRequester
                    if (hook != null) {
                        scope.launch { hook() }
                    } else {
                        // بلا طريقٍ لطلب الإذن — الملف الداخلي هو البديل فوراً
                        manualFromPrivate(info, file, pendingCode)
                    }
                }
                is UpdateInstallRecovery.SaveResult.Failed -> {
                    manualFromPrivate(info, file, pendingCode)
                }
            }
        }
    }

    /** **بديل التنزيلات غير المتاح**: الملف الداخلي هو المعلَّق مع «فتح باستخدام» */
    private fun manualFromPrivate(info: UpdateInfo, file: File, pendingCode: Int) {
        UpdateInstallRecovery.recordPending(
            appContext,
            uri = null,
            path = file.absolutePath,
            fileName = file.name,
            versionCode = pendingCode,
            versionName = info.versionName,
            sha256 = info.sha256,
        )
        UpdateInstallRecovery.notifyManualInstall(appContext, file.name, info.versionName)
        _download.value = DownloadState.ManualInstall(
            fileName = file.name,
            versionName = info.versionName,
            pathLabel = file.absolutePath,
            inPublicDownloads = false,
        )
    }

    /** زر «فتح مدير الملفات» في الحوار/البطاقة — أو بدائله عند غيابه */
    fun openManualInstallLocation() {
        if (!initialized) return
        scope.launch(Dispatchers.IO) {
            val opened = UpdateInstallRecovery.openApkInDownloads(appContext)
            Log.i(TAG, "فتح مدير الملفات: $opened")
        }
    }

    /** زر «منح صلاحية التخزين» — يُعيد محاولة الحفظ في التنزيلات (٦-ب) */
    fun requestWritePermissionForManualInstall() {
        if (!initialized) return
        val info = pendingManualInfo ?: return
        enterManualInstall(info)
    }

    /** ردّ MainActivity على إذن الكتابة (٧-٩) — استكمالٌ تلقائيٌّ للمسار */
    fun onWritePermissionResult(granted: Boolean) {
        val info = pendingManualInfo ?: return
        if (granted) {
            enterManualInstall(info)
        } else {
            val file = UpdateInstaller.readyApk(appContext)
            if (file != null) {
                manualFromPrivate(info, file, archiveVersionCode(file))
            } else {
                _download.value = DownloadState.Failed(
                    "تعذّر حفظ النسخة في التنزيلات — أعد «تحديث الآن» للمحاولة من جديد",
                )
            }
        }
    }

    /**
     * **v2.4.0 — إعادة التحقق بعد الرجوع من صفحة الإذن** (حزمة
     * التثبيت: «بعد رجوع المستخدم أعد التحقق») — يُنادى من onResume
     * في MainActivity: كان الزر واقفاً على الإذن والحق مُنحاً الآن؟
     * تُكمل سلسلة التنزيل والتثبيت تلقائياً بلا ضغطةٍ إضافية.
     */
    fun onAppResumed() {
        if (!initialized) return
        val state = _download.value
        if (state !is DownloadState.NeedsPermission) return
        val info = pendingPermissionInfo ?: return
        if (!UpdateInstaller.canInstall(appContext)) return
        Log.i(TAG, "إذن التثبيت مُنح بعد الرجوع — متابعة السلسلة تلقائياً")
        _download.value = DownloadState.Idle
        downloadAndInstall(info)
    }

    /** فتح صفحة إعدادات التشخيص من زر البطاقة (أمان/مطوّر/تفاصيل/إزالة) */
    fun openDiagSettings(target: UpdateInstallDiagnostics.SettingsTarget) {
        if (!initialized) return
        UpdateInstallDiagnostics.openSettings(appContext, target)
    }

    /** إعادة الزر للوضع العادي بعد حالة إذن أو فشل — لا يُبقى على الإنذار
     *  (v2.4.0 — حالة «جارٍ التثبيت» لا تُصفَّر كي لا يفقد المستخدم اللحظة) */
    fun resetDownloadState() {
        if (_download.value !is DownloadState.Running && _download.value !is DownloadState.Installing) {
            _download.value = DownloadState.Idle
        }
    }

    /**
     * استبعاد حوار نسخة حتى تصدر بعدها نسخة — الحالة نفسها تبقى فبطاقة
     * الإعدادات تعرض التحديث وزر التثبيت لمن استبعد الحوار وتراجع.
     */
    fun dismiss(versionName: String) {
        _dismissedVersion.value = versionName
        scope.launch { repository.setDismissedVersion(versionName) }
    }

    /**
     * فتح مسار التحديث من ضغط إشعار النسخة — يلغي أي استبعاد سابق كي
     * يظهر «ما الجديد» دائماً بضغطة الإشعار (alpha37: كان ضغط الإشعار
     * بعد استبعاد الحوار يفحص ولا يظهر شيء فيبدو الزر ميتاً).
     */
    fun openFromNotification() {
        _dismissedVersion.value = null
        scope.launch { repository.clearDismissedVersion() }
        checkNow()
    }

    /** رسالة فشل عربية مفهومة بدل تتبع الاستثناءات الخام — الفحص وحده يفشل الآن */
    private fun failureMessage(t: Throwable): String = when {
        t is UpdateException -> t.message ?: "حدث خطأ غير متوقع"
        t.message?.contains("timeout", ignoreCase = true) == true ||
            t.message?.contains("connect", ignoreCase = true) == true ->
            "تعذر الوصول للشبكة — تأكد من اتصالك وحاول من جديد"
        else -> "حدث خطأ غير متوقع — حاول من جديد"
    }
}
