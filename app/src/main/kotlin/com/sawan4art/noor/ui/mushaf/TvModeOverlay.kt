package com.sawan4art.noor.ui.mushaf

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sawan4art.noor.ui.icons.NoorIcons

/**
 * **v2.1.4 — «عرض التلفاز»** — بلاغ المالك: «إضافة ميزة جديدة لعرض
 * الآيات مع تشغيل الصوت بأسلوب قنوات القرآن التلفزيونية، مع توفير
 * 5 ثيمات (أشكال) مختلفة للاختيار بينها».
 *
 * شاشةٌ كاملةٌ بأسلوب قنوات القرآن: الآيةُ الجاريةُ الآن بخطٍّ كبيرٍ
 * في منتصف الشاشة تتتبّع التلاوة الحيّة آيةً آيةً (مثل شاشة قناة
 * القرآن الكريم)، وتحتها اسم السورة ورقم الآية، وفي الأسفل قائمةُ
 * الثيمات الخمسة (ليلةُ زُجاجٍ أخضر، أزرقُ ليلٍ، كريمُ ورقٍ، ليلٌ
 * بنفسجي، أسودٌ بذهبٍ) تُختار بضغطةٍ وتتذكر خلال الجلسة.
 *
 * إن لم تكن تلاوةً جاريةً تُعرض لوحةُ الإرشاد: اضغط آيةً في المصحف
 * واختر التلاوة من قائمتها ثم ارجع للوضع، وإن كانت جاريةً فالشاشة
 * حيّةٌ فور فتحها.
 */

/** ثيم وضع التلفاز — خلفيةٌ متدرجةٌ ولونان للنص */
data class TvTheme(
    val id: Int,
    val name: String,
    val bgTop: Long,
    val bgBottom: Long,
    val text: Long,
    val accent: Long,
)

/** الثيمات الخمسة — بلاغ المالك: «توفير 5 ثيمات مختلفة للاختيار» */
val TV_THEMES = listOf(
    TvTheme(0, "ليلة زجاج أخضر", 0xFF0A1F14, 0xFF14301F, 0xFFEAF6EE, 0xFF8FD6A8),
    TvTheme(1, "أزرق ليل", 0xFF0A1224, 0xFF16223C, 0xFFEAF0FA, 0xFF9FB8E8),
    TvTheme(2, "كريم ورق", 0xFFF6EFDC, 0xFFE9DEC4, 0xFF2E2418, 0xFF9A7B3F),
    TvTheme(3, "ليل بنفسجي", 0xFF170F22, 0xFF251836, 0xFFF1EAF8, 0xFFC4A6E8),
    TvTheme(4, "أسود وذهب", 0xFF0D0B08, 0xFF1B1710, 0xFFF5EBD8, 0xFFD9B45C),
)

/** آيةٌ معروضةٌ على شاشة التلفاز — السورة والرقم والنص المنقّى */
data class TvAyah(
    val sura: Int,
    val ayah: Int,
    val suraName: String,
    val text: String,
)

@Composable
fun TvModeOverlay(
    current: TvAyah?,
    playing: Boolean,
    onStartPlaying: () -> Unit,
    onStopPlaying: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    var themeIndex by rememberSaveable { mutableIntStateOf(0) }
    val theme = TV_THEMES[themeIndex.coerceIn(0, TV_THEMES.lastIndex)]
    val bgTop = Color(theme.bgTop)
    val bgBottom = Color(theme.bgBottom)
    val textColor = Color(theme.text)
    val accent = Color(theme.accent)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(bgTop, bgBottom)),
                ),
            color = Color.Transparent,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // الترويسة — اسم الوضع والإيقاف والإغلاق
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TvChip(text = "عرض التلفاز", color = accent, borderColor = accent) {}
                    Spacer(Modifier.weight(1f))
                    if (playing) {
                        TvChip(text = "إيقاف التلاوة", color = textColor, borderColor = accent) {
                            onStopPlaying()
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    TvChip(text = "إغلاق ✕", color = textColor, borderColor = accent) {
                        onDismiss()
                    }
                }

                Spacer(Modifier.weight(1f))

                if (current != null) {
                    // الآية الجارية — بخطٍّ كبيرٍ في منتصف الشاشة كما شاشة
                    // قناة القرآن، وتبدل آيةً وراء آيةٍ مع التلاوة الحيّة
                    Text(
                        text = current.text,
                        fontSize = 30.sp,
                        lineHeight = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(26.dp))
                    // اسم السورة ورقم الآية — شريط القرآن التلفزيوني
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = "سورة ${current.suraName} — الآية " +
                                com.sawan4art.noor.domain.mushaf.MushafSurahs.arabicDigits(current.ayah),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    // لا تلاوة جارية — لوحة الإرشاد
                    Text(
                        text = "عرض التلفاز يعرض الآيات مع الصوت شاشةً كاملةً\n" +
                            "بأسلوب قنوات القرآن التلفزيونية",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "اضغط آيةً في المصحف واختر التلاوة من قائمتها ثم ارجع لهذه الشاشة، " +
                            "أو ابدأ تلاوة الصفحة الحالية الآن",
                        fontSize = 13.sp,
                        color = textColor.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                    Spacer(Modifier.height(20.dp))
                    TvChip(text = "تلاوة الصفحة الحالية ▶", color = textColor, borderColor = accent) {
                        onStartPlaying()
                    }
                }

                Spacer(Modifier.weight(1f))

                // الثيمات الخمسة — بلاغ المالك: «5 ثيمات (أشكال) مختلفة»
                Text(
                    text = "الثيمات الخمسة",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor.copy(alpha = 0.8f),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TV_THEMES.forEachIndexed { i, t ->
                        val selected = i == themeIndex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(t.bgTop), Color(t.bgBottom)),
                                    ),
                                )
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color(t.accent) else Color(t.accent).copy(alpha = 0.4f),
                                    shape = CircleShape,
                                )
                                .clickable { themeIndex = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(t.accent)),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = TV_THEMES[themeIndex.coerceIn(0, TV_THEMES.lastIndex)].name,
                    fontSize = 11.sp,
                    color = accent,
                )
            }
        }
    }
}

/** رقاقة زرٍ التلفاز — حدٌّ بلون الثيم ونصٌّ بلون النص */
@Composable
private fun TvChip(
    text: String,
    color: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
        onClick = onClick,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
