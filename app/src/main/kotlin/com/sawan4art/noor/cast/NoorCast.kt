package com.sawan4art.noor.cast

import android.content.Context
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import android.util.Log
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.CastStatusCodes
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaQueueData
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.sawan4art.noor.audio.QuranAudioService
import com.sawan4art.noor.data.mushaf.AyahAudioCache
import com.sawan4art.noor.domain.mushaf.MushafSurahs
import com.sawan4art.noor.domain.mushaf.QuranReciters
import com.sawan4art.noor.ui.mushaf.MushafPlayer
import com.sawan4art.noor.util.CrashLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * **v2.4.0 — مدير Google Cast لتلاوة القرآن** (حزمة البث بلاغ المالك:
 * «عند تفعيل البث يحدث جلتش وخروج من التطبيق … المطلوب أن يعمل البث
 * بحيث يبقى المحتوى شغالاً على الشاشة الكبيرة ويستخدم المستخدم هاتفه
 * بشكل طبيعي — Casting محتوى وليس Screen Mirroring»).
 *
 * ## الفلسفة — «المرآة لا المالك» من جديد
 * لا يملك هذا المدير صوتاً ولا مصدر حقيقة ثانياً: **المحرك الوحيد
 * [MushafPlayer]** يظل صاحب قائمة الآيات والقارئ والحالة، وهنا حين
 * ترتبط جلسة كرومكاست نحوّلَ إخراجَ الصوت إلى المستقبِل الافتراضي
 * (Default Media Receiver) فالتلفزيون يشغّل ملفات الآيات من روابطها
 * الأصلية على الشبكة بنفسه، ونُلقّي حالةَ التشغيل في تدفقات المحرك
 * نفسها (كأنها مرآة) فتبقى شاشة المصحف وعرض التلفاز السلكي وإشعار
 * التلاوة الثابت تعمل كلها من غير سطرٍ واحدٍ يتغير فيها.
 *
 * ## الصوت من الهاتف نفسه (v2.4.1 — توجيه المالك)
 * بعد v2.4.0 بلاغ المالك: «غير مقبول تمامًا إن التلفزيون يحمل الآية
 * من الرابط — أريد الصوت يبث من الهاتف هو» — فكل روابط القائمة تشير
 * إلى **سيرفرٍ صغيرٍ داخل الهاتف** ([NoorStreamServer]) يخدم ملفات
 * الآيات من ذاكرة التطبيق نفسها عبر شبكة البيت: الهاتف ينزّل الصوت
 * مرةً واحدةً كعادته والشاشة تشرب من الهاتف — **التلفزيون لا يلمس
 * الإنترنت إطلاقًا**، والروابط كلها محليةٌ بعنوان هاتفِك على
 * الواي فاي.
 *
 * ## الهاتف حرّ
 * الجلسة تعيش في خدمة جوجل بلا شاشةٍ مجسّرة: المستخدم يقفل الهاتف
 * أو يفتح تطبيقاً آخر والتلفزيون مستمرّ، والتحكم يبقى من الهاتف عبر
 * إشعار التلاوة القديم نفسه (تشغيل/إيقاف/إيقاف كامل) وشريط البث في
 * المصحف (التالي/السابق/إنهاء).
 *
 * ## الأجهزة بلا خدمات جوجل (هواوي/بعض الرومات)
 * يُفحَص توفر Play Services أول ما يلزم ([GoogleApiAvailability]) —
 * إن لم تتوفر تُعرض رسالةٌ عربيةٌ واضحةٌ من الواجهة بلا أي انهيار،
 * وتبقى بثّ الشاشة السلكي (HDMI/الشاشة الثانوية) متاحاً كخيارٍ ثانوي.
 *
 * كل الخطأ هنا يُسجَّل في Logcat (بلا كَتْمٍ ولا catch فارغ — قاعدة
 * المالك) وتظهر رسالته العربية على الواجهة دون خروجٍ من التطبيق.
 */
object NoorCast {

    /** جهازٌ مكتشفٌ في الشبكة — للقائمة داخل التطبيق */
    data class CastDeviceUi(val routeId: String, val name: String)

    private const val TAG = "NoorCast"

    private var appContext: Context? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _serviceAvailable = MutableStateFlow<Boolean?>(null)
    /** هل خدمات جوجل للبث متاحة؟ — null: لم يُفحص بعد */
    val serviceAvailable: StateFlow<Boolean?> = _serviceAvailable

    private val _connecting = MutableStateFlow(false)
    /** جلسةٌ قيد الاتصال الآن (يظهر مُنتظِرٌ في الواجهة) */
    val connecting: StateFlow<Boolean> = _connecting

    private val _casting = MutableStateFlow(false)
    /** جلسةٌ مرتبطةٌ وتلاوةٌ تُبثّ فعلاً إلى المستقبِل */
    val casting: StateFlow<Boolean> = _casting

    private val _deviceName = MutableStateFlow("")
    /** اسم الشاشة المرتبطة — «غرفة المعيشة» مثلًا */
    val deviceName: StateFlow<String> = _deviceName

    private val _devices = MutableStateFlow<List<CastDeviceUi>>(emptyList())
    /** أجهزة الكرومكاست المكتشفة على الشبكة */
    val devices: StateFlow<List<CastDeviceUi>> = _devices

    private val _messages = MutableStateFlow<String?>(null)
    /** رسالةٌ عربيةٌ جاهزةٌ للعرض — الواجهة تعرضها ثم تعيد التصفير */
    val message: StateFlow<String?> = _messages

    private var castContext: CastContext? = null
    private var session: CastSession? = null
    private var router: MediaRouter? = null
    private var routeSelector: MediaRouteSelector? = null

    /** قائمة الآيات المبثّة الآن — بترتيبها نفسه لحساب الآية الجارية */
    @Volatile private var castTracks: List<MushafPlayer.Track> = emptyList()
    @Volatile private var castLoop = false
    private var mirrorTicker: Job? = null

    // ================= التهيئة والفحص =================

    /**
     * التهيئة من [com.sawan4art.noor.NoorApplication] — فحص خدمات جوجل
     * أولًا (المطلوب: «قبل تهيئة CastContext تحقق من توفر Google Play
     * Services … إن لم يكن متاحًا اعرض رسالة واضحة بدون crash») ثم
     * تهيئة CastContext على مهلك إن توفرت.
     */
    fun init(context: Context) {
        if (appContext != null) return
        val ctx = context.applicationContext
        appContext = ctx
        val code = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(ctx)
        }.getOrElse { t ->
            Log.w(TAG, "فحص Play Services فشل — الروم بلا خدماتٍ جوجل", t)
            CrashLog.breadcrumb("NoorCast: فحص Play Services فشل: ${t.javaClass.simpleName}")
            ConnectionResult.SERVICE_INVALID
        }
        val ok = code == ConnectionResult.SUCCESS
        _serviceAvailable.value = ok
        Log.i(TAG, "توفر Play Services: $ok (كود=$code)")
        if (!ok) {
            CrashLog.breadcrumb("NoorCast: بلا خدمات جوجل (كود=$code) — البث للكرومكاست معطّل والسلكي متاح")
            return
        }
        // تهيئة CastContext — النسخة المتزامنة الموجودة في 21.x داخل
        // runCatching: فشلُها (خدمات جوجل تُحدَّث مثلًا) لا يُسقط التطبيق
        // بل يبثّ رسالته ويظل البث متاحًا من المحاولة التالية
        scope.launch {
            val obtained = runCatching { CastContext.getSharedInstance(ctx) }.getOrElse { t ->
                Log.w(TAG, "تهيئة CastContext فشلت", t)
                CrashLog.breadcrumb("NoorCast: CastContext فشل: ${t.javaClass.simpleName}")
                return@launch
            }
            castContext = obtained
            obtained.sessionManager.addSessionManagerListener(
                sessionListener,
                CastSession::class.java,
            )
            Log.i(TAG, "CastContext جاهز — مستمع الجلسات مسجّل")
        }
        startDiscovery(ctx)
    }

    /** رسالة جاهزة العرض — تُصفَّر بعد قراءتها في الواجهة */
    fun consumeMessage(): String? {
        val m = _messages.value
        _messages.value = null
        return m
    }

    fun showMessage(text: String) {
        Log.i(TAG, "رسالة للمستخدم: $text")
        _messages.value = text
    }

    // ================= اكتشاف الأجهزة =================

    /** بدء مراقبة أجهزة الكاست على الشبكة عبر MediaRouter (بلا حوار
     *  مكتبةٍ يحتاج FragmentActivity — قائمة التطبيق نفسها تكفي) */
    private fun startDiscovery(ctx: Context) {
        val selector = MediaRouteSelector.Builder()
            .addControlCategory(CastMediaControlIntent.categoryForCast(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID))
            .build()
        routeSelector = selector
        val r = runCatching { MediaRouter.getInstance(ctx) }.getOrElse { t ->
            Log.w(TAG, "MediaRouter غير متاح", t)
            return
        }
        router = r
        r.addCallback(
            selector,
            object : MediaRouter.Callback() {
                override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) {
                    refreshDevices(router)
                }

                override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) {
                    refreshDevices(router)
                }

                override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) {
                    refreshDevices(router)
                }

                override fun onRouteVolumeChanged(router: MediaRouter, route: MediaRouter.RouteInfo) = Unit
            },
        )
        refreshDevices(r)
        Log.i(TAG, "اكتشاف الأجهزة بدأ")
    }

    /** تحديث قائمة الأجهزة الظاهرة — الكست الحقيقي فقط لا مُوجِّه الهاتف */
    private fun refreshDevices(router: MediaRouter) {
        val selector = routeSelector ?: return
        val list = router.getRoutes()
            .filter { it.matchesSelector(selector) && !it.isDefault && it.isEnabled }
            .map { CastDeviceUi(it.id, it.name) }
        _devices.value = list
        Log.d(TAG, "أجهزة الكاست المكتشفة: ${list.size} → ${list.joinToString { it.name }}")
    }

    /** ربط بجهازٍ مختار من قائمة التطبيق — اختيار المسار يفتح جلسة
     *  الكست تلقائياً عبر مزوّد مسارات خدمات جوجل */
    fun selectDevice(routeId: String) {
        val r = router ?: return run { showMessage("اكتشاف الأجهزة غير جاهز بعد — أعد المحاولة") }
        val route = r.getRoutes().firstOrNull { it.id == routeId }
        if (route == null) {
            Log.w(TAG, "المسار اختفى قبل الربط: $routeId")
            showMessage("الجهاز اختفى من الشبكة — أعد البحث وحاول من جديد")
            return
        }
        Log.i(TAG, "ربط بجهاز: ${route.name}")
        runCatching { r.selectRoute(route) }
            .onFailure { t ->
                Log.w(TAG, "اختيار المسار فشل: ${route.name}", t)
                CrashLog.breadcrumb("NoorCast: اختيار المسار فشل: ${t.javaClass.simpleName}")
                showMessage("تعذّر الاتصال بالجهاز — تأكد أن التلفزيون مفتوح وعلى نفس شبكة الواي فاي")
            }
    }

    // ================= استقبال الجلسات =================

    private val sessionListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) {
            Log.i(TAG, "جلسة قيد البدء…")
            _connecting.value = true
        }

        override fun onSessionStarted(session: CastSession, requestId: String) {
            this@NoorCast.session = session
            val deviceName = session.castDevice?.friendlyName ?: "الشاشة"
            Log.i(TAG, "جلسة بدأت مع $deviceName")
            CrashLog.breadcrumb("NoorCast: جلسة بدأت مع $deviceName")
            _connecting.value = false
            _casting.value = true
            _deviceName.value = deviceName
            showMessage("متصل بـ $deviceName — الصوت يبث من هاتفك إلى الشاشة والهاتف حرّ")
            onSessionReady(session)
        }

        override fun onSessionStartFailed(session: CastSession, errorCode: Int) {
            Log.w(TAG, "فشل بدء الجلسة — كود=$errorCode (${CastStatusCodes.getStatusCodeString(errorCode)})")
            CrashLog.breadcrumb("NoorCast: فشل بدء الجلسة كود=$errorCode")
            _connecting.value = false
            _casting.value = false
            showMessage(startFailureMessage(errorCode))
        }

        override fun onSessionResuming(session: CastSession, sessionId: String) {
            Log.i(TAG, "جلسة قيد الاستئناف…")
            _connecting.value = true
        }

        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            this@NoorCast.session = session
            val deviceName = session.castDevice?.friendlyName ?: "الشاشة"
            Log.i(TAG, "جلسة استؤنفت مع $deviceName")
            _connecting.value = false
            _casting.value = true
            _deviceName.value = deviceName
            onSessionReady(session)
        }

        override fun onSessionResumeFailed(session: CastSession, errorCode: Int) {
            Log.w(TAG, "فشل استئناف الجلسة — كود=$errorCode (${CastStatusCodes.getStatusCodeString(errorCode)})")
            CrashLog.breadcrumb("NoorCast: فشل استئناف الجلسة كود=$errorCode")
            _connecting.value = false
            _casting.value = false
            showMessage("تعذّر استئناف الاتصال بالشاشة — أعد البث من زر البث بالمصحف")
        }

        override fun onSessionSuspended(session: CastSession, reason: Int) {
            // قطعٌ مؤقت (شبكة/تطبيق آخر) — المستقبِل يواصل والتطبيق يعيد
            // الاتصال تلقائياً؛ المحرك المحلي يظل موقوفاً كي لا يزدوج الصوت
            Log.w(TAG, "الجلسة تعلّقت مؤقتاً — سبب=$reason (${CastStatusCodes.getStatusCodeString(reason)})")
            CrashLog.breadcrumb("NoorCast: جلسة معلقة سبب=$reason")
        }

        override fun onSessionEnding(session: CastSession) {
            Log.i(TAG, "جلسة قيد النهاية…")
        }

        override fun onSessionEnded(session: CastSession, errorCode: Int) {
            Log.i(TAG, "انتهت الجلسة — كود=$errorCode")
            CrashLog.breadcrumb("NoorCast: انتهت الجلسة كود=$errorCode")
            // نهايةٌ بطلب المستخدم (زر إنهاء البث) تبقي الصوت ساكتًا؛
            // انقطاعٌ خارجيٌّ (المستقبِل توقف/شبكة) يستأنف المحلي كما
            // يطلب المالك: «استئنفه عند انتهاء/قطع جلسة البث»
            val byUser = stopRequestedByUser
            stopRequestedByUser = false
            teardownMirror(resumeLocal = !byUser)
        }

        private fun startFailureMessage(code: Int): String = when (code) {
            CastStatusCodes.NETWORK_ERROR ->
                "تعذّر الاتصال بالشاشة — تأكد أن الهاتف والتلفزيون على نفس شبكة الواي فاي وحاول من جديد"
            CastStatusCodes.APPLICATION_NOT_FOUND,
            CastStatusCodes.APPLICATION_NOT_RUNNING,
            ->
                "مستقبِل التلفزيون غير جاهز — افتح تطبيق Chromecast المدمج في التلفزيون أو أعد تشغيله وحاول من جديد"
            else -> "تعذّر الاتصال بالشاشة (كود $code) — أعد المحاولة"
        }
    }

    // ================= البث الفعلي =================

    /**
     * طلب بثٍّ مُدى آيات — يُستدعى من زرّ البث بالمصحف: إن وُجد جهازٌ
     * مرتبطٌ أُرسلت القائمة فوراً، وإن لم يوجد فالطلب محفوظٌ ويُنفَّذ
     * لحظة نجاح الاتصال بأول جهازٍ يختاره المستخدم من قائمة التطبيق.
     */
    fun requestCast(context: Context, reciterId: String, sura: Int, ayahs: List<Int>, loop: Boolean) {
        init(context)
        pendingRequest = PendingCast(reciterId, sura, ayahs, loop)
        if (_casting.value) {
            // جلسةٌ قائمة بالفعل — استبدال القائمة على المستقبِل نفسه
            loadQueue(reciterId, sura, ayahs, loop)
            pendingRequest = null
            return
        }
        if (_serviceAvailable.value == false) {
            showMessage("هذا الجهاز بلا خدمات جوجل (Play Services) فلا يعمل البث للكرومكاست — استخدم بث الشاشة الخارجية HDMI من قسم عرض التلفاز")
            pendingRequest = null
            return
        }
        val list = _devices.value
        if (list.isEmpty()) {
            showMessage("لا توجد شاشات كرومكاست على شبكتك الآن — تأكد أن التلفزيون مفتوح وعلى نفس شبكة الواي فاي ثم أعد المحاولة")
            pendingRequest = null
            return
        }
        if (list.size == 1) {
            // جهازٌ واحد — نربط به مباشرةً بلا خطوةٍ زائدة
            selectDevice(list.first().routeId)
        } else {
            showMessage("اختر الشاشة من قائمة الأجهزة (${list.size} أجهزة على شبكتك)")
        }
    }

    /** طلبٌ معلّق لحظة فتح الجلسة — يُرسَل تلقائياً بعد onSessionStarted */
    private var pendingRequest: PendingCast? = null
    private data class PendingCast(val reciterId: String, val sura: Int, val ayahs: List<Int>, val loop: Boolean)

    /** إرسال القائمة على المستقبِل بعد اكتمال الاتصال */
    private fun onSessionReady(session: CastSession) {
        pendingRequest?.let { pending ->
            pendingRequest = null
            loadQueue(pending.reciterId, pending.sura, pending.ayahs, pending.loop)
        } ?: run {
            // لا طلبٍ معلّق: لو كانت تلاوةٌ محليةٌ جاريةٍ ننقلها للتلفزيون
            val active = MushafPlayer.castTakeoverCandidate()
            if (active != null) loadQueue(active.reciterId, active.sura, active.ayahs, active.loop)
        }
    }

    /**
     * تحميل قائمة الآيات على المستقبِل — **الروابط كلها لسيرفر
     * الهاتف نفسه** (v2.4.1: الصوت يبث من الهاتف والتلفزيون لا يلمس
     * إنترنت): السيرفر يفتح بمنفذٍ عابرٍ، والآيات الغائبة تُنزَّل
     * بالخلفية بنظام التطبيق الذكي نفسه والسيرفر ينتظرها إن طلبها
     * المستقبِل قبل جاهزيتها، وكل آيةٍ MediaInfo برابطها المحلي
     * (Content ID) ونوع audio/mpeg وMetadata باسم السورة والقارئ،
     * ثم مرآة الحالة في المحرك وإيقاف الصوت المحلي كي لا يزدوج.
     */
    private fun loadQueue(reciterId: String, sura: Int, ayahs: List<Int>, loop: Boolean) {
        val ctx = appContext
        val ses = session
        val client = ses?.remoteMediaClient
        if (ctx == null || client == null) {
            Log.w(TAG, "تحميل القائمة بلا جلسةٍ/سياق — تجاهل")
            return
        }
        val tracks = ayahs.filter { it >= 1 }.distinct().map { MushafPlayer.Track(sura, it) }
        if (tracks.isEmpty()) return

        // **سيرفر الهاتف أولًا** — بلا سيرفرٍ ولا عنوانٍ محليٍّ فلا
        // بثًّا (هاتفٌ على بياناتٍ أو شبكةٍ بلا واي فاي): رسالةٌ واضحة
        val port = NoorStreamServer.start(ctx)
        if (port == null || NoorStreamServer.phoneLanIp() == null) {
            Log.w(TAG, "لا شبكةٍ محليةٍ للبث (سيرفر=$port IP=${NoorStreamServer.phoneLanIp()})")
            showMessage("البث يحتاج شبكة واي فاي مشتركة — تأكد أن الهاتف والتلفزيون على نفس شبكة البيت ثم أعد المحاولة")
            return
        }

        val reciter = QuranReciters.byId(reciterId)
        // **التنزيل يبدأ فورًا** بنظام التطبيق الذكي نفسه (العقد
        // الواحد لا ينزّل مرتين) — والسيرفر ينتظر أي طلبٍ سابق
        // جاهزيته فيتحمّل المستقبِل بدل أن يقفز فصلًا صامتًا
        scope.launch {
            for (track in tracks) {
                runCatching { AyahAudioCache.ensureAyah(ctx, reciterId, sura, track.ayah) }
                    .onFailure { t -> Log.w(TAG, "تنزيل آيةٍ للبث فشل ${sura}:${track.ayah}", t) }
            }
        }

        // بناء بنود القائمة — الرابط المحلي لسيرفر الهاتف وحده؛
        // فشلُ بناء أي رابطٍ يُسقط آيته مع تسجيلٍ صريح (لا روابط مُختلَقة)
        val items = mutableListOf<MediaQueueItem>()
        for (track in tracks) {
            val url = runCatching {
                NoorStreamServer.ayahUrl(ctx, reciterId, sura, track.ayah)
            }.getOrElse { t ->
                Log.w(TAG, "بناء رابط الآية ${sura}:${track.ayah} فشل", t)
                null
            }
            if (url.isNullOrBlank()) {
                Log.w(TAG, "رابط الآية ${sura}:${track.ayah} لم يُبنى — أُسقطت من قائمة البث")
                CrashLog.breadcrumb("NoorCast: رابط محلي ${sura}:${track.ayah} فشل")
                continue
            }
            // بناء Metadata بترقيم النسخة ٢١: putString يرجع void —
            // بياناتٌ على أسطر مستقلة (اسم السورة والقارئ للمستقبِل)
            val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MUSIC_TRACK)
            metadata.putString(MediaMetadata.KEY_TITLE, "سورة ${MushafSurahs.name(sura)} — آية ${MushafSurahs.arabicDigits(track.ayah)}")
            metadata.putString(MediaMetadata.KEY_ARTIST, reciter.name)
            metadata.putString(MediaMetadata.KEY_SUBTITLE, "نور المسلم — بث من الهاتف عبر شبكة البيت")
            val info = MediaInfo.Builder(url)
                .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
                .setContentType("audio/mpeg")
                .setMetadata(metadata)
                .build()
            items.add(MediaQueueItem.Builder(info).build())
        }
        if (items.isEmpty()) {
            showMessage("لم تُبنَ قائمة البث — أعد المحاولة من زر البث")
            return
        }

        castTracks = tracks
        castLoop = loop
        // startIndex وrepeatMode من قاعدة القائمة (MediaQueueData) في
        // نسخة ٢١ — MediaLoadRequestData يكفيه setQueueData
        val queueData = MediaQueueData.Builder()
            .setItems(items)
            .setStartIndex(0)
            .setRepeatMode(if (loop) MediaStatus.REPEAT_MODE_REPEAT_ALL else MediaStatus.REPEAT_MODE_REPEAT_OFF)
            .build()
        val request = MediaLoadRequestData.Builder()
            .setQueueData(queueData)
            .build()
        Log.i(TAG, "تحميل قائمة البث: ${items.size} آية — سورة ${MushafSurahs.name(sura)} — قارئ $reciterId — روابط سيرفر الهاتف")
        runCatching {
            client.load(request)
            // **إيقاف المحرك المحلي أثناء البث** (المطلوب: «أوقف/اكتم صوت
            // ExoPlayer المحلي … لمنع الصوت المزدوج») — والمرآة تعمل من
            // هنا، وخدمة التلاوة الأمامية تُشغَّل كي يعيش العمليةُ
            // والسيرفرُ مع قفل الشاشة والخروج من التطبيق
            MushafPlayer.beginCastMirror(reciterId, sura, tracks, loop)
            QuranAudioService.start(ctx)
            startMirrorTicker()
            startNoResponseWatch()
        }.onFailure { t ->
            Log.w(TAG, "تحميل القائمة على المستقبِل فشل", t)
            CrashLog.breadcrumb("NoorCast: تحميل القائمة فشل: ${t.javaClass.simpleName}")
            showMessage("تعذّر إرسال التلاوة للشاشة — أعد المحاولة من زر البث")
        }
    }

    /**
     * **مراقبة «عزل الأجهزة» (AP isolation)** — إن لم يبدأ المستقبِل
     * التحميل أو التشغيل خلال مهلةٍ فأغلب الظن الراوترُ يمنع تواصل
     * الهاتف مع التلفزيون (خاصيةٌ شائعةٌ في راوترات الفنادق وبعض
     * المنازل) أو التلفزيون على شبكةٍ أخرى — رسالةٌ تشرح ذلك بدل
     * صمتٍ محيّر.
     */
    private var noResponseWatch: Job? = null

    private fun startNoResponseWatch() {
        noResponseWatch?.cancel()
        noResponseWatch = scope.launch {
            val deadline = System.currentTimeMillis() + 12_000
            while (isActive && System.currentTimeMillis() < deadline) {
                val st = session?.remoteMediaClient?.mediaStatus
                val alive = st != null && (
                    st.playerState == MediaStatus.PLAYER_STATE_PLAYING ||
                        st.playerState == MediaStatus.PLAYER_STATE_BUFFERING ||
                        st.playerState == MediaStatus.PLAYER_STATE_LOADING ||
                        (st.playerState == MediaStatus.PLAYER_STATE_IDLE && st.currentItemId != null)
                    )
                if (alive) return@launch
                delay(600)
            }
            if (_casting.value) {
                Log.w(TAG, "المستقبِل لم يبدأ التشغيل خلال المهلة — اشتباه عزل AP أو شبكةٍ مختلفة")
                CrashLog.breadcrumb("NoorCast: لا استجابة من المستقبِل — اشتباه AP isolation")
                showMessage("الشاشة وصلت لكن التشغيل لم يبدأ — غالبًا الراوتر يمنع تواصل الهاتف بالتلفزيون (عزل AP) أو التلفزيون على شبكةٍ مختلفة: اجعلهما على نفس شبكة الواي فاي وأعد البث")
            }
        }
    }

    /** مرآة موضع التلاوة: كُلَّ لحظةٍ نقرأ حالة المستقبِل ونعكس الآية
     *  الجارية في المحرك فتتقدّم شاشةُ المصحف وعرضُ التلفاز مع البث */
    private fun startMirrorTicker() {
        mirrorTicker?.cancel()
        mirrorTicker = scope.launch {
            while (isActive && _casting.value) {
                delay(400)
                mirrorOnce()
            }
        }
    }

    private fun mirrorOnce() {
        val client = session?.remoteMediaClient ?: return
        val st = client.mediaStatus ?: return
        val index = st.queueItems?.indexOfFirst { it.itemId == st.currentItemId } ?: -1
        val queueTrack = castTracks.getOrNull(index) ?: castTracks.firstOrNull()
        val playerState = st.playerState
        val playing = playerState == MediaStatus.PLAYER_STATE_PLAYING
        val loading = playerState == MediaStatus.PLAYER_STATE_BUFFERING
        val idle = playerState == MediaStatus.PLAYER_STATE_IDLE
        val liveTrack = if (queueTrack != null && playing) {
            val pos = runCatching { client.approximateStreamPosition }.getOrDefault(0L)
            val timings = com.sawan4art.noor.data.mushaf.AyahTimings.cachedSuraTimings(queueTrack.sura)
            val ayah = if (timings != null) {
                val anchor = timings.startTimeOf(queueTrack.ayah)
                if (anchor >= 0L) com.sawan4art.noor.data.mushaf.AyahTimings.ayahAt(timings, anchor + pos.coerceAtLeast(0))
                else queueTrack.ayah
            } else queueTrack.ayah
            MushafPlayer.Track(queueTrack.sura, ayah)
        } else queueTrack
        MushafPlayer.updateCastMirror(
            playing = playing,
            loading = loading,
            track = queueTrack,
            activeAyah = liveTrack,
        )
        if (playerState == MediaStatus.PLAYER_STATE_IDLE &&
            st.idleReason == MediaStatus.IDLE_REASON_FINISHED
        ) {
            // المستقبِل أنهى قائمةَه كاملةً — تنظيف المرآة بلا صوتٍ محلي
            Log.i(TAG, "قائمة البث انتهت على المستقبِل — إنهاء المرآة")
            teardownMirror(resumeLocal = false)
        }
    }

    // ================= التحكم من الهاتف =================

    /** إيقافٌ صريح للمستقبِل — من زر الإشعار أو شريط البث */
    fun remotePause(): Boolean {
        val client = session?.remoteMediaClient ?: return false
        return runCatching { client.pause(); true }
            .getOrElse { t -> Log.w(TAG, "إيقاف المستقبِل فشل", t); false }
    }

    /** تشغيلٌ صريح للمستقبِل */
    fun remotePlay(): Boolean {
        val client = session?.remoteMediaClient ?: return false
        return runCatching { client.play(); true }
            .getOrElse { t -> Log.w(TAG, "تشغيل المستقبِل فشل", t); false }
    }

    /** استبدال القائمة على جلسةٍ قائمة — تلاوةٌ جديدةٌ تُطلق والهاتف
     *  مرتبطٌ بالشاشة فتذهب للشاشة لا للمحرك المحلي */
    fun replaceQueue(reciterId: String, sura: Int, ayahs: List<Int>, loop: Boolean) {
        loadQueue(reciterId, sura, ayahs, loop)
    }

    /** تشغيل/إيقاف مؤقت — من إشعار التلاوة أو شريط البث */
    fun playPause(): Boolean {
        val client = session?.remoteMediaClient ?: return false
        return runCatching {
            val st = client.mediaStatus
            if (st != null && st.playerState == MediaStatus.PLAYER_STATE_PLAYING) client.pause() else client.play()
            true
        }.getOrElse { t ->
            Log.w(TAG, "أمر التشغيل/الإيقاف فشل", t)
            false
        }
    }

    fun isRemotePlaying(): Boolean {
        val client = session?.remoteMediaClient ?: return false
        val st = client.mediaStatus ?: return false
        return st.playerState == MediaStatus.PLAYER_STATE_PLAYING
    }

    /** الآية التالية على المستقبِل */
    fun next(): Boolean = queueJump(1)

    /** الآية السابقة على المستقبِل */
    fun previous(): Boolean = queueJump(-1)

    private fun queueJump(delta: Int): Boolean {
        val client = session?.remoteMediaClient ?: return false
        val st = client.mediaStatus ?: return false
        val items = st.queueItems ?: return false
        val index = items.indexOfFirst { it.itemId == st.currentItemId }
        if (index < 0) return false
        val target = index + delta
        if (target !in items.indices) {
            Log.i(TAG, "قفزة قائمة خارج المدى: index=$index delta=$delta")
            return false
        }
        val itemId = items[target].itemId
        return runCatching {
            client.queueJumpToItem(itemId, 0L, null)
            true
        }.getOrElse { t ->
            Log.w(TAG, "قفزة القائمة إلى البند $itemId فشلت", t)
            false
        }
    }

    /** إنهاء البث — إيقافُ المستقبِل ونهايةُ الجلسة، والصوت المحلي
     *  يبقى ساكتًا لأن النهاية بطلب المستخدم */
    fun stopCasting() {
        stopRequestedByUser = true
        val client = session?.remoteMediaClient
        runCatching { client?.stop() }
            .onFailure { t -> Log.w(TAG, "إيقاف المستقبِل فشل", t) }
        val ctx = castContext
        runCatching { ctx?.sessionManager?.endCurrentSession(true) }
            .onFailure { t -> Log.w(TAG, "إنهاء الجلسة فشل", t) }
    }

    /** هل آخر طلب إنهاءٍ جاء من زرّ المستخدم؟ — يقرَّر استئناف المحلي */
    @Volatile private var stopRequestedByUser = false

    /** تفكيك المرآة وحالتها — والصوت المحلي يستأنف عند النهاية الخارجية */
    private fun teardownMirror(resumeLocal: Boolean) {
        noResponseWatch?.cancel()
        noResponseWatch = null
        mirrorTicker?.cancel()
        mirrorTicker = null
        session = null
        _casting.value = false
        _connecting.value = false
        castTracks = emptyList()
        // **سيرفر الهاتف يُغلق** مع نهاية الجلسة — لا منفذًا مفتوحًا
        // بعد البث (v2.4.1)
        NoorStreamServer.stop()
        MushafPlayer.endCastMirror(resumeLocal = resumeLocal)
    }
}
