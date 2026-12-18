package com.sawan4art.noor.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sawan4art.noor.data.SettingsRepository
import com.sawan4art.noor.domain.adhan.AdhanEventKind
import com.sawan4art.noor.domain.adhan.AdhanPlan
import com.sawan4art.noor.domain.adhan.AdhanPlanSettings
import com.sawan4art.noor.domain.adhan.PrayerReminder
import com.sawan4art.noor.domain.prayer.PrayerMath
import com.sawan4art.noor.domain.prayer.PrayerTimeKey
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * مُجدول منبهات الأذان — قلب مرحلة الأذان:
 *
 * يحسب مواقيت اليومين القادمين من إعدادات الموقع والطريقة، ويبني من
 * كل صلاة أحداثها (أذان/إقامة/استعادة كتم) وفق تفضيلات المستخدم —
 * وضمنهم أذانا الجمعة المزدوج بالفواصل المحددة — ثم يسجّلها منبهات
 * دقيقة توقظ الجهاز والشاشة مطفأة.
 *
 * - المنبهات تُعاد جدولتها عند أي تغيير في الإعدادات المؤثرة، وعند
 *   كل فتح للتطبيق، وبعد إعادة تشغيل الهاتف، وعندما يدق منبه
 *   «التجديد اليومي» قرب منتصف الليل فيبقى الأذان حياً ولو لم
 *   يفتح المستخدم التطبيق أبداً.
 * - كل جدولة تُلغي المنبهات القديمة أولاً (نطاق أرقام الطلبات ثابت
 *   ومطابق لنطاق الإلغاء — درس النطاقات من النسخة المرجعية).
 */
object AlarmScheduler {

    /** نطاق أرقام طلبات المنبهات — ١٢٠ فتحة تكفي يومين من الأحداث */
    private const val FIRST_REQUEST_CODE = 3000
    private const val SLOTS = 120

    /** نطاق منبهات «حان وقت الصلاة» الهادئة — مستقلٌّ عن نطاق الأذان */
    private const val NOTICE_FIRST_REQUEST_CODE = 5200
    private const val NOTICE_SLOTS = 24
    /** رمز طلب منبه التجديد اليومي — خارج نطاق الأحداث كي لا يُلغى بغيره */
    private const val REFRESH_REQUEST_CODE = 2900

    /** الحد الأقصى لمُدة تشغيل الخدمة (أمان لو فشل اكتمال المشغّل) */
    const val MAX_PLAY_MINUTES: Long = 8

    fun reschedule(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelAll(context, am)

        val repo = SettingsRepository(context)
        val settings = kotlinx.coroutines.runBlocking { repo.settingsOnce() }

        // **v1.91 — إصلاح الجذر لعطل «التذكير لا يعمل في الخالتين»**: كانت
        // الجدولة تعود مبكراً هنا فتذكير النبي — الذي كان يُجدول أسفل
        // هذا السطر — لا يُجدول أبداً ما دام الأذان مطفأً أو التفضيل
        // غائباً، بينما cancelAll فوقه كان يقتل منبهه المحفوظ في كل
        // فتحٍ للتطبيق — فصار التذكير يجدَّد هنا قبل أي رجوعٍ مبكرٍ
        // وباستقلالٍ تامٍّ عن إعدادات الأذان
        runCatching { scheduleProphetReminder(context, am, settings) }

        val prefs = kotlinx.coroutines.runBlocking { repo.adhanPrefsOnce() } ?: return

        // **v1.92 — الكتم بلا أذان** (بلاغ المالك): مع الأذان مطفأً و
        // الكتم مفعّلاً والمفتاح الجديد مفعّلاً — تُجدول أحداثُ الكتم
        // الصامتة عند وقت كل صلاةٍ بدل الرجوع الفارغ، وإيقافُ المفتاح
        // يعكس الوضع فلا أحداثَ ولا كتمَ بلا أذان (السلوك القديم)
        val muteOnly = !prefs.enabled && prefs.muteEnabled && prefs.muteWithoutAdhan
        if (!prefs.enabled && !muteOnly) return
        // **v2.1.7 بلاغ المالك «إشعار حان وقت الصلاة حتى لو الأذان غير مفعل»**
        val adhanOn = prefs.enabled

        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val plan = AdhanPlanSettings(
            adhanEnabled = prefs.enabled,
            iqamahEnabled = prefs.iqamahEnabled,
            gapFajrMinutes = prefs.gapFajrMinutes,
            gapDhuhrMinutes = prefs.gapDhuhrMinutes,
            gapAsrMinutes = prefs.gapAsrMinutes,
            gapMaghribMinutes = prefs.gapMaghribMinutes,
            gapIshaMinutes = prefs.gapIshaMinutes,
            fridayDouble = prefs.fridayDouble,
            fridayAdhanGapMinutes = prefs.fridayAdhanGapMinutes,
            fridayIqamahGapMinutes = prefs.fridayIqamahGapMinutes,
            muteEnabled = prefs.muteEnabled,
            muteMinutes = prefs.muteMinutes,
            fridayMuteMinutes = prefs.fridayMuteMinutes,
            // v2.3.0 — إعدادات التذكير بسنن الصلاة (اختياري)
            sunanPreEnabled = prefs.sunanPreEnabled,
            sunanPostEnabled = prefs.sunanPostEnabled,
            sunanPostMinutes = prefs.sunanPostMinutes,
        )

        // مواقيت اليوم + الغد + بعده — ثلاثة أيام تكفي حتى لو لم يُفتح التطبيق
        // ومعها التنبيهات قبل/بعد أذان كل صلاة (alpha61) — منبهاتٌ دقيقة
        // كالأذان نفسه ولو الجهاز نائم.
        // أحداث الأذان الصوتية فقط عند تفعيله (بلاغ المالك v2.1.7)
        // **v2.1.10 — إصلاح الجذر** (بلاغ المالك: الكتم الصامت لا يعمل
        // مع إيقاف الأذان): كان البناء كله داخل `if (adhanOn)` فرعًا
        // خارجياً فلا يُنفَّذ فرعُ الكتم الداخلي أبداً — الآن البناء
        // موحَّدٌ وشرط الأذان داخليٌّ فقط: الكتم يُجدول حتى مع إيقاف
        // الأذان، والأذان الصوتي وفواصله وتنبيهاته لا تُبنى إلا بتشغيله
        val events = buildList {
            for (dayOffset in 0..2L) {
                val date: LocalDate = now.toLocalDate().plusDays(dayOffset)
                val times = PrayerMath.compute(
                    date = date,
                    lat = settings.latitude,
                    lng = settings.longitude,
                    zone = zone,
                    method = settings.method,
                    isHanafi = settings.isHanafi,
                )
                for (key in PrayerTimeKey.entries) {
                    // v2.3.0 — «وقت الشروق ليس صلاة: لا أذان، ولا إقامة،
                    // ولا إشعار حان وقت الصلاة، ولا تفعيل لكتم الصوت
                    // التلقائي بناءً عليه» (توجيه المالك) — كان مسار
                    // الكتم بلا أذان وتذكيرات الصلوات يمرّان على الشروق
                    // فتُجدول لها أحداثٌ صامتة؛ الآن تُسقط من الجدولة
                    // كلها هنا وبقية المسارات (الخطّة والإشعارات والقادم)
                    // تسقطها أصلاً
                    if (key == PrayerTimeKey.SUNRISE) continue
                    val t = times[key]
                    if (t.isBefore(now)) continue
                    if (muteOnly) {
                        // v1.92 — كتمٌ بلا أذان: حدثٌ صامتٌ عند وقت الصلاة
                        // والمدة من إعدادات الكتم لحظة الدقّ (الجمعة بمدتها)
                        add(
                            com.sawan4art.noor.domain.adhan.AdhanEvent(
                                kind = com.sawan4art.noor.domain.adhan.AdhanEventKind.MUTE_ONLY,
                                at = t,
                                prayerKey = key,
                                name = PrayerMath.displayName(key, date),
                            ),
                        )
                    } else if (adhanOn) {
                        addAll(
                            AdhanPlan.eventsForPrayer(
                                key = key,
                                prayerName = PrayerMath.displayName(key, date),
                                prayerTime = t,
                                settings = plan,
                            ),
                        )
                        // التنبيه قبل/بعد الأذان — من تفضيلات لحظة الجدولة
                        // **v2.5.0 — بطاقة صلاة الجمعة**: يوم الجمعة قاعدةُ
                        // الجمعة تحلّ مكان تنبيه الظهر إن وُجدت، وبقية
                        // الأيام كل صلاةٍ بقاعدتها كالعادة
                        prefs.reminderFor(
                            key,
                            date.dayOfWeek == java.time.DayOfWeek.FRIDAY,
                        )?.let { rule ->
                            PrayerReminder.eventAt(t, rule)?.let { at ->
                                add(
                                    com.sawan4art.noor.domain.adhan.AdhanEvent(
                                        kind = com.sawan4art.noor.domain.adhan.AdhanEventKind.REMINDER,
                                        at = at,
                                        prayerKey = key,
                                        name = PrayerMath.displayName(key, date),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }.sortedBy { it.at.toInstant().toEpochMilli() }

        var slot = 0
        for (event in events) {
            if (slot >= SLOTS) break
            val atMillis = event.at.toInstant().toEpochMilli()
            val pi = buildEventPendingIntent(context, FIRST_REQUEST_CODE + slot, event) ?: continue
            setExactSafely(am, atMillis, pi)
            slot++
        }

        // v1.80 — تجديد عدّاد «الوقت المتبقي» بإشعار التشغيل السريع
        // عند كل أذانٍ قادم (بلاغ المالك: «اضف ايقونه داخل شريط
        // الاشعارات لعرض الوقت المتبقي»): منبهٌ خفيفٌ عند لحظة كل أذان
        // يتدحرج نص العدّاد إلى الصلاة التالية حتى لو التطبيق مقفول —
        // رقمُه خارج نطاق الأحداث كي لا يُلغى بغيره
        scheduleQuickRefresh(context, am, events)

        // v1.86 — بلاغ المالك: «عايز التطبيق يعرض اشعار على الهاتف قبل
        // الاذان ب واحد ثانيه حان وقت صلاه الظهر مثلا الاسم طبعا هيتغير
        // مع اسم الصلاه» — إشعارٌ صامتٌ «حان الآن وقت صلاة الفلان» قبل
        // الأذان بثانيةٍ واحدةٍ بالضبط، وباسم الصلاة القادمة نفسها
        scheduleComing(context, am, events)

        // تذكير النبي جُدِّل أعلاه قبل الرجوع المبكر (v1.91)

        // **إشعارات «حان وقت الصلاة» دائماً ولو الأذان معطل** (بلاغ
        // المالك v2.1.7): منبهٌ هادئٌ لكل صلاةٍ فرائضٍ (بلا الشروق) —
        // المستقبِل يهمله إذا كان الأذان مفعلاً فلا تكرار
        var nslot = 0
        for (dayOffset in 0..2L) {
            val noticeDate: LocalDate = now.toLocalDate().plusDays(dayOffset)
            val noticeTimes = PrayerMath.compute(
                date = noticeDate,
                lat = settings.latitude,
                lng = settings.longitude,
                zone = zone,
                method = settings.method,
                isHanafi = settings.isHanafi,
            )
            for (key in PrayerTimeKey.entries) {
                if (key == PrayerTimeKey.SUNRISE) continue
                if (nslot >= NOTICE_SLOTS) break
                val t = noticeTimes[key]
                if (t.isBefore(now)) continue
                val pi = buildNoticePendingIntent(
                    context,
                    NOTICE_FIRST_REQUEST_CODE + nslot,
                    PrayerMath.displayName(key, noticeDate),
                ) ?: continue
                setExactSafely(am, t.toInstant().toEpochMilli(), pi)
                nslot++
            }
            if (nslot >= NOTICE_SLOTS) break
        }


        // التجديد اليومي قرب منتصف الليل: يعيد بناء الأحداث لل أيام القادمة
        var refresh = now.toLocalDate().plusDays(1).atTime(0, 7).atZone(zone)
        if (!refresh.isAfter(now)) refresh = refresh.plusDays(1)
        setExactSafely(am, refresh.toInstant().toEpochMilli(), buildRefreshPendingIntent(context))
    }

    /**
     * منبهات تجديد عدّاد إشعار التشغيل السريع (v1.80) — عند لحظة كل
     * أذانٍ في الخطة (أول حدثٍ لكل صلاة) يتدحرج العدّاد إلى الصلاة
     * التالية. رقم الطلب 2800 خارج نطاق الأحداث (3000+) ونطاق التجديد
     * اليومي (2900) كي لا يُلغى مع أيٍّ منهما.
     */
    internal const val QUICK_REFRESH_REQUEST_CODE = 2800

    /**
     * **v2.1.10 — هويةٌ مستقلةٌ لكل موعد** (بلاغ المالك): كان الرقم
     * 2800 ثابتاً داخل حلقة جدولة عدة مواعيد فتتشارك كل المنبهات
     * هويةَ PendingIntent الواحدة ويستبدل بعضُها بعضاً فلا يبقى إلا
     * آخرها — الآن كل موعدٍ رقمَه (2800 + ترتيبه) وهويةٌ مستقلةٌ
     * ثابتةٌ بين عمليات الجدولة، والإلغاء الشامل يمسحها كلها
     * بالنطاق [2800, 2800+QUICK_REFRESH_SLOTS).
     */
    internal const val QUICK_REFRESH_SLOTS = 16

    private fun scheduleQuickRefresh(
        context: Context,
        am: AlarmManager,
        events: List<com.sawan4art.noor.domain.adhan.AdhanEvent>,
    ) {
        runCatching {
            // لحظة كل أذان (بلا إقامة ولا كتم) — وكل لحظةٍ منبهٌ بهويتها
            // الخاصة فلا موعدٌ يُفقد باستبدالٍ موعدٍ آخر
            val adhanTimes = events
                .filter { it.kind == AdhanEventKind.ADHAN }
                .map { it.at.toInstant().toEpochMilli() }
                .distinct()
                .sorted()
            for ((i, at) in adhanTimes.withIndex()) {
                if (i >= QUICK_REFRESH_SLOTS) break
                val pi = PendingIntent.getBroadcast(
                    context,
                    QUICK_REFRESH_REQUEST_CODE + i,
                    Intent(context, AdhanAlarmReceiver::class.java).setAction(
                        "com.sawan4art.noor.QUICK_REFRESH",
                    ).putExtra(AdhanAlarmReceiver.EXTRA_KIND, "QUICK_REFRESH"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                setExactSafely(am, at, pi)
            }
        }
    }

    /** منبه «حان وقت الصلاة» قبل الأذان بثانية — خارج كل النطاقات */
    internal const val COMING_REQUEST_CODE = 2700

    /** عدد خانات إشعار «حان وقت الصلاة» — هويةٌ لكل موعد (v2.1.10) */
    internal const val COMING_SLOTS = 16

    /** منبه تذكير الصلاة على النبي — خارج كل النطاقات كذلك */
    const val PROPHET_REMINDER_REQUEST_CODE = 2600

    /**
     * جدولة إشعار «حان الآن وقت صلاة …» قبل كل أذانٍ بثانيةٍ واحدةٍ
     * بالضبط (v1.86 بلاغ المالك) — منبهٌ دقيقٌ كالأذان نفسه ولو الشاشة
     * مطفأة، وإشعارُه صامتٌ لا صوتَ فيه فالأذان وراءه بثانيةٍ يصدر صوته.
     */
    private fun scheduleComing(
        context: Context,
        am: AlarmManager,
        events: List<com.sawan4art.noor.domain.adhan.AdhanEvent>,
    ) {
        runCatching {
            val adhanTimes = events
                .filter { it.kind == AdhanEventKind.ADHAN }
                .map { it.at.toInstant().toEpochMilli() }
                .distinct()
                .sorted()
            val now = System.currentTimeMillis()
            // **v2.1.10 — هويةٌ مستقلةٌ لكل إشعارٍ حان** (بلاغ المالك):
            // كان 2700 ثابتاً فتتشارك كل الإشعارات الهويةَ نفسها وتُستبدل
            // بعضُها بعضاً — الآن كل موعدٍ (2700 + ترتيبه) مستقرٌّ
            // بين الجدولات ويُلغى شاملاً بنطاق [2700, 2700+COMING_SLOTS)
            for ((i, adhanAt) in adhanTimes.withIndex()) {
                if (i >= COMING_SLOTS) break
                // قبل الأذان بثانيةٍ واحدةٍ بالضبط — والماضي يُتخطى
                val at = adhanAt - 1_000L
                if (at <= now) continue
                val first = events.first { it.kind == AdhanEventKind.ADHAN && it.at.toInstant().toEpochMilli() == adhanAt }
                val pi = PendingIntent.getBroadcast(
                    context,
                    COMING_REQUEST_CODE + i,
                    Intent(context, AdhanAlarmReceiver::class.java)
                        .setAction("com.sawan4art.noor.COMING")
                        .putExtra(AdhanAlarmReceiver.EXTRA_KIND, "COMING")
                        .putExtra(AdhanAlarmReceiver.EXTRA_NAME, first.name),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                setExactSafely(am, at, pi)
            }
        }
    }

    /**
     * جدولة تذكير الصلاة على النبي ﷺ (v1.86) — منبهٌ ذاتيُّ التجديد:
     * كل دقةٍ تشغّل الصوت وتجدول ما بعدها بالفاصل الزمني المختار،
     * والمفتاحُ مطفأٌ أو الفاصلُ غير سليمٍ يُلغى ما علق.
     */
    private fun scheduleProphetReminder(
        context: Context,
        am: AlarmManager,
        settings: com.sawan4art.noor.data.NoorSettingsState,
    ) {
        val pi = prophetPendingIntent(context)
        if (!settings.prophetReminderEnabled || settings.prophetReminderMinutes <= 0) {
            am.cancel(pi)
            return
        }
        // درس v1.87 من بلاغ «الصوت لا يعمل»: كل فتحٍ للتطبيق كان يجدول
        // «الآن + الفاصل» من جديد فيُدفع المنبه للأمام بلا نهايةٍ ما دام
        // المستخدم في التطبيق — فالموعدُ المحفوظ في المستقبل يُبقى كما
        // هو مهما تكررت الجدولة، وما مضى أو غاب يُحسب من الآن فقط
        val now = System.currentTimeMillis()
        val at = settings.prophetNextAt
            .takeIf { it > now + 30_000L }
            ?: (now + settings.prophetReminderMinutes * 60_000L)
        kotlinx.coroutines.runBlocking {
            runCatching {
                com.sawan4art.noor.data.SettingsRepository(context)
                    .setProphetNextAt(at)
            }
        }
        // v1.88: معيار ساعة المنبه الحرج — يدق في وقته ولو الشاشة
        // مقفلة والجهاز في Doze ولا تتعطل به جدولة المصنّعين
        setCriticalAlarm(context, am, at, pi)
    }

    /** حمل منبه التذكير — رقمٌ ثابتٌ فالجدولةُ الجديدةُ تستبدل القديمة */
    fun prophetPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            PROPHET_REMINDER_REQUEST_CODE,
            Intent(context, com.sawan4art.noor.alarm.ProphetReminderReceiver::class.java)
                .setAction("com.sawan4art.noor.PROPHET_REMINDER"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** إلغاء كل منبهات الأذان — النطاق كله وليس القديم فقط (درس النطاقات) */
    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelAll(context, am)
    }

    private fun cancelAll(context: Context, am: AlarmManager) {
        for (code in FIRST_REQUEST_CODE until FIRST_REQUEST_CODE + SLOTS) {
            buildEventPendingIntent(context, code, null)?.let { am.cancel(it) }
        }
        for (code in NOTICE_FIRST_REQUEST_CODE until NOTICE_FIRST_REQUEST_CODE + NOTICE_SLOTS) {
            buildNoticePendingIntent(context, code, null)?.let { am.cancel(it) }
        }
        am.cancel(buildRefreshPendingIntent(context))
        // منبهات تجديد عدّاد الإشعار (v1.80) والحان (v1.86) وتذكير النبي
        // (v1.86) — تلغى مع البقية
        // **v2.1.10** — إلغاء شاملٌ لنطاقات الهويات المستقلة
        for (code in COMING_REQUEST_CODE until COMING_REQUEST_CODE + COMING_SLOTS) {
            runCatching {
                am.cancel(
                    PendingIntent.getBroadcast(
                        context,
                        code,
                        Intent(context, AdhanAlarmReceiver::class.java)
                            .setAction("com.sawan4art.noor.COMING"),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            }
        }
        for (code in QUICK_REFRESH_REQUEST_CODE until QUICK_REFRESH_REQUEST_CODE + QUICK_REFRESH_SLOTS) {
            runCatching {
                am.cancel(
                    PendingIntent.getBroadcast(
                        context,
                        code,
                        Intent(context, AdhanAlarmReceiver::class.java)
                            .setAction("com.sawan4art.noor.QUICK_REFRESH"),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            }
        }
        runCatching { am.cancel(prophetPendingIntent(context)) }
        runCatching {
            am.cancel(
                PendingIntent.getBroadcast(
                    context,
                    QUICK_REFRESH_REQUEST_CODE,
                    Intent(context, AdhanAlarmReceiver::class.java).setAction(
                        "com.sawan4art.noor.QUICK_REFRESH",
                    ),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }
    }

    /** نسخةٌ عامةٌ للضبط الدقيق — لتجديد تذكير النبي ذاتياً (v1.86) */
    fun setExactSafelyPublic(am: AlarmManager, atMillis: Long, pi: PendingIntent) =
        setExactSafely(am, atMillis, pi)

    /**
     * **منبه حرجٍ بمعيار ساعة المنبه [AlarmManager.setAlarmClock]** —
     * v1.88 بلاغ المالك: «اتأكد ان الميزه دي تعمل بالخلفيه و حتى الهاتف
     * مغلق لانها مش شغاله». الفرق الجوهري عن setExactAndAllowWhileIdle:
     * النظام يعامل منبه الساعة كأمرٍ **حرجٍ للمستخدم** — يظهر في شريط
     * الحالة بأيقونة المنبه، ولا يتعطل في Doze ولا بجدولة مُصنّعات
     * البطاريات، **ولا يحتاج إذن SCHEDULE_EXACT_ALARM أصلاً** — وهو
     * نفس المعيار الذي تضمن به تطبيقات المنبهات الأصلية الدقّ المضمون
     * والشاشة المقفلة. [showIntent] يفتح التطبيق عند الضغط على إشعار
     * المنبه في شريط الحالة.
     */
    fun setCriticalAlarm(
        context: android.content.Context,
        am: AlarmManager,
        atMillis: Long,
        pi: PendingIntent,
    ) {
        runCatching {
            val show = PendingIntent.getActivity(
                context,
                0,
                android.content.Intent(
                    context,
                    com.sawan4art.noor.MainActivity::class.java,
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, show), pi)
        }.onFailure {
            // أقصى احتياط إن رفض الجهاز معيار الساعة نفسه
            setExactSafely(am, atMillis, pi)
        }
    }

    /** PendingIntent لمنبه إشعار الوقت الهادئ — بنية حملٍ مطابقةٍ للإلغاء */
    private fun buildNoticePendingIntent(
        context: Context,
        requestCode: Int,
        prayerName: String?,
    ): PendingIntent? {
        val intent = Intent(context, AdhanAlarmReceiver::class.java).setAction(
            "com.sawan4art.noor.PRAYER_NOTICE_$requestCode",
        )
        if (prayerName != null) {
            intent
                .putExtra(AdhanAlarmReceiver.EXTRA_KIND, "PRAYER_NOTICE")
                .putExtra(AdhanAlarmReceiver.EXTRA_NAME, prayerName)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    /** إعداد منبه دقيق — وبغير الإذن يعمل شبه دقيق (فرق ثوانٍ) بدل الانهيار */
    private fun setExactSafely(am: AlarmManager, atMillis: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            }
        } catch (se: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    /**
     * بناء PendingIntent لحدث — بحمل فارغ يُستخدم للإلغاء فقط
     * (يجب أن يطابق بنية الحمل الحقيقي حتى يلغي النظام المنبه الصحيح).
     */
    private fun buildEventPendingIntent(
        context: Context,
        requestCode: Int,
        event: com.sawan4art.noor.domain.adhan.AdhanEvent?,
    ): PendingIntent? {
        val intent = Intent(context, AdhanAlarmReceiver::class.java).setAction(
            "com.sawan4art.noor.ADHAAN_EVENT_$requestCode",
        )
        if (event != null) {
            intent
                .putExtra(AdhanAlarmReceiver.EXTRA_KIND, event.kind.name)
                .putExtra(AdhanAlarmReceiver.EXTRA_NAME, event.name)
                .putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_KEY, event.prayerKey?.name ?: "")
                .putExtra(AdhanAlarmReceiver.EXTRA_IQAMAH_AT, event.iqamahAt?.toInstant()?.toEpochMilli() ?: 0L)
                .putExtra(AdhanAlarmReceiver.EXTRA_MUTE_START, event.startsMute)
                // مدة الكتم المخصصة للحامل (الجمعة بعد الأذان الأول) —
                // صفرٌ يعني افتراضي الإعدادات (v1.82)
                .putExtra(AdhanAlarmReceiver.EXTRA_MUTE_MINUTES, event.muteMinutes)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun buildRefreshPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AdhanAlarmReceiver::class.java)
            .setAction("com.sawan4art.noor.ADHAAN_REFRESH")
            .putExtra(AdhanAlarmReceiver.EXTRA_KIND, "REFRESH")
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, REFRESH_REQUEST_CODE, intent, flags)
    }
}
