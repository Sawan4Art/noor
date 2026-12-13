package com.sawan4art.noor.ui.tv

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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

/**
 * **v2.1.6 — الطبقات العلوية للشاشة**: الشريط السفلي بشريطيه المطلوبين
 * (عدّاد الصلاة القادمة + تمرير المواقيت — **أُزيلت خانة النص المخصص**
 * وأصبح اسم القناة وشعارها أعلى اليمين بدلها)، وشعار القناة نفسه
 * (صورةٌ صغيرةٌ واسمٌ كأي قناةٍ تلفزيونية).
 */

data class TvTickerState(val countdown: String?, val line: String?)

/** مواقيت اليوم والعدّاد — من موقع المستخدم المحفوظ، تُحدَّث كل ثانية */
@Composable
fun rememberTvTicker(): TvTickerState {
    val context = LocalContext.current
    val state = produceState(TvTickerState(null, null)) {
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
                val line = com.sawan4art.noor.domain.prayer.PrayerTimeKey.entries.joinToString(" • ") { k ->
                    names[k] + " " + times[k].format(fmt)
                }
                val s = next.remainingSeconds.coerceAtLeast(0)
                value = TvTickerState(
                    countdown = "متبقي على " + next.arabicName + ": " +
                        "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60),
                    line = line,
                )
            } else {
                value = TvTickerState(null, null)
            }
            delay(1_000)
        }
    }
    return state.value
}

/**
 * **الشريط السفلي** — Row ارتفاعه ٦٠dp بخلفيةٍ سوداءٍ شبه شفافة:
 * الجزء أ (أقصى اليمين): العدّاد الثابت للصلاة القادمة بخلفيةٍ داكنةٍ
 * مميزة. الجزء ب: مواقيت اليوم تمرّ بتمريرٍ دائم — كلٌّ بمفتاحِ ظهورٍ
 * مستقلٍّ يُغلَّف بـ [AnimatedVisibility].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TvTickerBar(
    ticker: TvTickerState,
    scale: Float,
    showCountdown: Boolean,
    showPrayerTimes: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(scaledDp(60f, scale))
            .background(Color.Black.copy(alpha = 0.55f)),
    ) {
        AnimatedVisibility(visible = showCountdown && ticker.countdown != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxHeight()
                    .background(Color(0xFF17151F).copy(alpha = 0.92f)),
            ) {
                Text(
                    text = ticker.countdown ?: "",
                    fontSize = scaledSp(15f, scale),
                    fontWeight = FontWeight.Bold,
                    fontFamily = CairoFontFamily,
                    color = Color(0xFFFFD166),
                    modifier = Modifier.padding(horizontal = scaledDp(18f, scale)),
                )
            }
        }
        AnimatedVisibility(
            visible = showPrayerTimes && ticker.line != null,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = ticker.line ?: "",
                fontSize = scaledSp(15f, scale),
                fontWeight = FontWeight.Bold,
                fontFamily = CairoFontFamily,
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(iterations = Int.MAX_VALUE)
                    .padding(horizontal = scaledDp(14f, scale)),
            )
        }
    }
}

/**
 * **شعار القناة أعلى يمين الشاشة** — صورةٌ صغيرةٌ دائريةٌ واسمٌ بالذهبي
 * كأي قناةٍ قرآنيةٍ تلفزيونية؛ يُفكَّ البتMAP من الصورة المختارة مرةً
 * واحدةً بتخفيضٍ حتى 512px حفظاً للذاكرة على أي شاشةٍ حتى 4K.
 */
@Composable
fun TvChannelBadge(
    design: TvDesignSpec,
    scale: Float,
    channelName: String,
    channelLogoUri: String,
) {
    if (channelName.isBlank() && channelLogoUri.isBlank()) return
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.35f), androidx.compose.foundation.shape.RoundedCornerShape(50))
            .padding(horizontal = scaledDp(12f, scale), vertical = scaledDp(7f, scale)),
    ) {
        if (logo != null) {
            Image(
                bitmap = logo.asImageBitmap(),
                contentDescription = "شعار القناة",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(scaledDp(38f, scale))
                    .clip(CircleShape),
            )
            if (channelName.isNotBlank()) {
                androidx.compose.foundation.layout.Spacer(
                    Modifier.width(scaledDp(10f, scale)),
                )
            }
        }
        if (channelName.isNotBlank()) {
            Text(
                text = channelName,
                fontSize = scaledSp(16f, scale),
                fontWeight = FontWeight.Bold,
                fontFamily = CairoFontFamily,
                color = Color(design.gold),
            )
        }
    }
}
