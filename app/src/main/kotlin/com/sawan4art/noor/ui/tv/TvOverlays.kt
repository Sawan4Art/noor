package com.sawan4art.noor.ui.tv

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.width
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.ui.theme.CairoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * **v2.1.7 — الطبقات العلوية للعرض** بإصلاحات بلاغ المالك:
 *
 * - **الشريط أصغر** (٤٠dp بدل ٦٠dp) وبخطٍّ أصغر، والعدّاد الثابت
 *   للصلاة القادمة أقصى يمينه كما كان.
 * - **تمرير المواقيت بلفاتٍ منظّمة**: كل لفة تعرض **صلاتين** فقط
 *   (الفجر+الشروق، الظهر+العصر، المغرب+العشاء) تدخل من اليمين وتخرج
 *   يساراً ثم تلفت للزوج التالي — فتُعرض أوقات الصلاة كلها بالتناوب
 *   والفجر أول الترتيب لا مفقوداً.
 * - **شعار القناة**: دائرة الشعار دائماً **والاسم تحتها**، في أقصى
 *   الحافة العليا اليمنى **بلا إطارٍ ولا خلفية**، والاسم الافتراضي
 *   «يوسف صوان»، وبغياب صورةٍ مختارة يظهر **الشعار الافتراضي المرسوم**
 *   (قرصٌ نيليٌّ بهلالٌ ذهبيٌّ ونجمة) — ويمكن للمستخدم تغييره كله من
 *   قسم الإعدادات.
 */

data class TvTickerState(
    /** نص العدّاد الثابت: «متبقي على العصر: 01:20:30» */
    val countdown: String?,
    /** أزواج المواقيت — كل لفة تمرير تعرض زوجاً واحداً */
    val pairs: List<String>,
)

/** مواقيت اليوم مقسومة أزواجاً + العدّاد — تُحدَّث كل ثانية */
@Composable
fun rememberTvTicker(): TvTickerState {
    val context = LocalContext.current
    val state = produceState(TvTickerState(null, emptyList())) {
        val repo = com.sawan4art.noor.data.SettingsRepository(context)
        val st = repo.settingsOnce()
        val zone = ZoneId.systemDefault()
        val fmt = DateTimeFormatter.ofPattern("HH:mm")
        while (true) {
            val now = ZonedDateTime.now(zone)
            val times = try {
                com.sawan4art.noor.domain.prayer.PrayerMath.compute(
                    date = LocalDate.now(zone),
                    lat = st.latitude, lng = st.longitude, zone = zone,
                    method = st.method, isHanafi = st.isHanafi,
                )
            } catch (_: Exception) {
                null
            }
            if (times != null) {
                val next = com.sawan4art.noor.domain.prayer.PrayerMath.nextPrayer(times, now)
                val names = mapOf(
                    com.sawan4art.noor.domain.prayer.PrayerTimeKey.FAJR to "الفجر",
                    com.sawan4art.noor.domain.prayer.PrayerTimeKey.SUNRISE to "الشروق",
                    com.sawan4art.noor.domain.prayer.PrayerTimeKey.DHUHR to "الظهر",
                    com.sawan4art.noor.domain.prayer.PrayerTimeKey.ASR to "العصر",
                    com.sawan4art.noor.domain.prayer.PrayerTimeKey.MAGHRIB to "المغرب",
                    com.sawan4art.noor.domain.prayer.PrayerTimeKey.ISHA to "العشاء",
                )
                // أزواج اللفات — الفجر أولها فلا يغيب أبداً
                val pairs = listOf(
                    listOf(
                        com.sawan4art.noor.domain.prayer.PrayerTimeKey.FAJR,
                        com.sawan4art.noor.domain.prayer.PrayerTimeKey.SUNRISE,
                    ),
                    listOf(
                        com.sawan4art.noor.domain.prayer.PrayerTimeKey.DHUHR,
                        com.sawan4art.noor.domain.prayer.PrayerTimeKey.ASR,
                    ),
                    listOf(
                        com.sawan4art.noor.domain.prayer.PrayerTimeKey.MAGHRIB,
                        com.sawan4art.noor.domain.prayer.PrayerTimeKey.ISHA,
                    ),
                ).map { two ->
                    two.joinToString("  •  ") { key -> names[key] + " " + times[key].format(fmt) }
                }
                val s = next.remainingSeconds.coerceAtLeast(0)
                value = TvTickerState(
                    countdown = "متبقي على " + next.arabicName + ": " +
                        "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60),
                    pairs = pairs,
                )
            } else {
                value = TvTickerState(null, emptyList())
            }
            delay(1_000)
        }
    }
    return state.value
}

/**
 * **الشريط السفلي المصغر** — العدّاد يميناً ولفات المواقيت تتحرك:
 * كل لفة تعرض صلاتين من اليمين إلى اليسار بسرعةٍ ثابتةٍ هادئة.
 */
@Composable
fun TvTickerBar(
    design: TvDesignSpec,
    ticker: TvTickerState,
    scale: Float,
    showCountdown: Boolean,
    showPrayerTimes: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(scaledDp(40f, scale))
            .background(Color(design.skyBottom).copy(alpha = 0.88f)),
    ) {
        androidx.compose.animation.AnimatedVisibility(visible = showCountdown && ticker.countdown != null) {
            // **v2.1.9 — الإطار ثابت لا يتحرك مع العدّاد**: عرضٌ مقفول
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(scaledDp(150f, scale))
                    .background(Color(design.gold).copy(alpha = 0.14f)),
            ) {
                Text(
                    text = ticker.countdown ?: "",
                    fontSize = scaledSp(11f, scale),
                    fontWeight = FontWeight.Bold,
                    fontFamily = CairoFontFamily,
                    color = Color(design.gold),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = scaledDp(8f, scale)),
                )
            }
        }
        Box(Modifier.weight(1f)) {
            PairMarquee(
                design = design,
                pairs = ticker.pairs,
                scale = scale,
                visible = showPrayerTimes,
            )
        }
    }
}

/** لفات الأزواج — **v2.1.9**: كل زوجٍ يظهر **كاملاً** في الشريط ثم
 * ينزلق يميناً ويحل مكانه التالي (AnimatedContent) — لا تمريرٌ يظهر جزئياً
 * ثم يختفي، والمواقيت مرئيةٌ كاملةً دائماً (بلاغ المالك) */
@Composable
private fun PairMarquee(design: TvDesignSpec, pairs: List<String>, scale: Float, visible: Boolean) {
    if (!visible || pairs.isEmpty()) return
    var idx by remember { mutableIntStateOf(0) }

    LaunchedEffect(pairs) { idx = 0 }
    LaunchedEffect(idx, pairs.size) {
        kotlinx.coroutines.delay(4200)
        idx = (idx + 1) % pairs.size
    }

    androidx.compose.animation.AnimatedContent(
        targetState = idx,
        transitionSpec = {
            (androidx.compose.animation.slideInHorizontally(
                animationSpec = tween(durationMillis = 700, easing = LinearOutSlowInEasing),
            ) { full -> full } + androidx.compose.animation.fadeIn(tween(400)))
                .togetherWith(
                    androidx.compose.animation.slideOutHorizontally(
                        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                    ) { full -> -full } + androidx.compose.animation.fadeOut(tween(300)),
                )
        },
        label = "tvTickerPairs",
        modifier = Modifier.fillMaxWidth(),
    ) { i ->
        Text(
            text = pairs[i],
            fontSize = scaledSp(11f, scale),
            fontWeight = FontWeight.Bold,
            fontFamily = CairoFontFamily,
            color = Color(design.gold),
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = scaledDp(10f, scale)),
        )
    }
}

@Composable
private fun PairMarquee(design: TvDesignSpec, pairs: List<String>, scale: Float, visible: Boolean) {
    if (!visible || pairs.isEmpty()) return
    var idx by remember { mutableIntStateOf(0) }
    var boxW by remember { mutableIntStateOf(0) }
    var textW by remember { mutableIntStateOf(0) }
    val offset = remember { Animatable(0f) }

    LaunchedEffect(pairs) { idx = 0 }
    LaunchedEffect(idx, boxW, textW, pairs) {
        if (boxW <= 0 || textW <= 0) return@LaunchedEffect
        val start = boxW.toFloat()
        val end = -textW.toFloat()
        val duration = ((start - end) / 0.055f).toInt().coerceIn(6000, 26000)
        offset.snapTo(start)
        offset.animateTo(
            end,
            tween(durationMillis = duration, easing = LinearEasing),
        )
        delay(350)
        idx = (idx + 1) % pairs.count()
    }

    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterStart,
    ) {
        val boxPx = with(androidx.compose.ui.platform.LocalDensity.current) {
            maxWidth.toPx().toInt()
        }
        androidx.compose.runtime.SideEffect { boxW = boxPx }
        Text(
            text = pairs[idx],
            fontSize = scaledSp(11f, scale),
            fontWeight = FontWeight.Bold,
            fontFamily = CairoFontFamily,
            color = Color(design.gold),
            maxLines = 1,
            onTextLayout = { textW = it.size.width },
            modifier = Modifier.offset { IntOffset(offset.value.toInt(), 0) },
        )
    }
}

/** شعار القناة — دائرة فوقها الاسم؟ لا: الدائرة والاسم تحتها كأي قناة */
@Composable
fun TvChannelBadge(
    design: TvDesignSpec,
    scale: Float,
    channelName: String,
    channelLogoUri: String,
) {
    val context = LocalContext.current
    val logoState = produceState<android.graphics.Bitmap?>(null, channelLogoUri) {
        if (channelLogoUri.isBlank()) return@produceState
        value = withContext(Dispatchers.IO) {
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(android.net.Uri.parse(channelLogoUri))
                    ?.use { BitmapFactory.decodeStream(it, null, opts) }
                var sample = 1
                while (opts.outWidth / sample > 512 || opts.outHeight / sample > 512) sample *= 2
                val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(android.net.Uri.parse(channelLogoUri))
                    ?.use { BitmapFactory.decodeStream(it, null, o2) }
            } catch (_: Exception) {
                null
            }
        }
    }
    val logo = logoState.value
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (logo != null) {
            Image(
                bitmap = logo.asImageBitmap(),
                contentDescription = "شعار القناة",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(scaledDp(120f, scale))
                    .clip(CircleShape),
            )
        } else {
            Image(
                painter = androidx.compose.ui.res.painterResource(
                    com.sawan4art.noor.R.drawable.tv_default_logo,
                ),
                contentDescription = "الشعار الافتراضي",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(scaledDp(120f, scale))
                    .clip(CircleShape),
            )
        }
        Spacer(Modifier.height(scaledDp(4f, scale)))
        Text(
            text = channelName.ifBlank { "يوسف صوان" },
            fontSize = scaledSp(36f, scale),
            fontWeight = FontWeight.Bold,
            fontFamily = CairoFontFamily,
            style = TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.Black.copy(alpha = 0.8f),
                    offset = Offset(1.5f, 1.5f),
                    blurRadius = 3f,
                ),
            ),
            color = Color(design.gold),
        )
    }
}

/** الشعار الافتراضي المرسوم — قرصٌ نيليٌّ بهلالٌ ذهبيٍّ ونجمة */
@Composable
fun TvDefaultLogo(design: TvDesignSpec, sizeDp: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(sizeDp).clip(CircleShape)) {
        val s = min(size.width, size.height)
        val c = Offset(size.width / 2f, size.height / 2f)
        // قرص نيلي داكن بحد ذهبي
        drawCircle(Color(0xFF16294B), s / 2f, c)
        drawCircle(
            Color(design.gold).copy(alpha = 0.9f),
            s * 0.44f, c,
            style = Stroke(width = s * 0.035f),
        )
        // هلال ذهبي مفتوح لليمين
        val r = s * 0.27f
        drawCircle(Color(design.gold), r, Offset(c.x - s * 0.05f, c.y))
        drawCircle(Color(0xFF16294B), r * 0.82f, Offset(c.x + s * 0.035f, c.y - s * 0.05f))
        // نجمة صغيرة أسفل الهلال
        val sx = c.x + s * 0.20f
        val sy = c.y + s * 0.16f
        val sr = s * 0.075f
        val star = androidx.compose.ui.graphics.Path()
        for (i in 0 until 5) {
            val a = Math.PI * 2 * i / 5.0 - Math.PI / 2
            val ax = sx + (sr * cos(a)).toFloat()
            val ay = sy + (sr * sin(a)).toFloat()
            if (i == 0) star.moveTo(ax, ay) else star.lineTo(ax, ay)
            val a2 = a + Math.PI / 5
            star.lineTo(sx + (sr * 0.42f * cos(a2)).toFloat(), sy + (sr * 0.42f * sin(a2)).toFloat())
        }
        star.close()
        drawPath(star, Color(design.gold))
    }
}
