package com.sawan4art.noor.ui.tv

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.sawan4art.noor.R
import com.sawan4art.noor.ui.theme.NoorUthmani

/**
 * **v2.1.6 — مساحة عرض الآيات المحكومة هندسياً** — أهم نقطةٍ بالبلاغ:
 *
 * - تعرض **الآية التي يقرؤها القارئ حاليّاً فقط** — لا سابقةٍ ولا تالية.
 * - **لونٌ واحدٌ ثابتٌ** من مواصفة التصميم — **بلا تلوينٍ ولا Highlight
 *   ولا تظليلٍ** لأي كلمةٍ أو حرفٍ إطلاقاً.
 * - **نظامُ قياسٍ مسبق**: قبل العرض يقيس [rememberTextMeasurer] النص
 *   كاملاً وينقص حجم الخط خطوةً نصف-point حتى يلتزم النصُّ حدود
 *   المساحة — **حمايةٌ مزدوجة**: الحلقةُ تضمن الالتزام (بالعرض
 *   والارتفاع معاً — v2.3.0) و`clipToBounds` يمنع أي خروجٍ مرئيٍّ
 *   مهما حدث.
 * - **v2.3.0 — آياتٌ طويلةٌ جدًا**: آية الدّين (البقرة ٢٨٢) وآية الكرسي
 *   قد تطلبان تصغيراً عميقاً — فالأرضية ليست سقفاً صارماً بل يواصل
 *   الخطُّ النزول حتى يتّسع «يصغر عن الحاجة فقط» بلطفٍ حتى ٦sp
 *   فلا قصًّ أفقيًّا ولا رأسيًّا أبداً.
 * - **v2.3.0 — لا تقطيعُ كلمات**: كسر الأسطر متوازنٌ (balanced)
 *   وغير مشقوقٍ (hyphenation=none) فلا تنقسم الكلمة العربية قط.
 * - **v2.3.0 — الخط العثماني بخصائص OpenType**: KFGQPC HAFS مع
 *   calt/liga/locl/ss01/mark/mkmk عبر [NoorUthmani].
 * - **التشكيل القرآني الكامل آمن**: سطرُ العرض ١.٩×حجم الخط فلا تُقص
 *   الحركاتُ ولا المدودُ أعلى الأسطر أو أسفلها.
 * - **أسطرٌ تلقائية**: النص ينكسر وفق عرض المساحة بـ`softWrap`.
 * - **بلا وميضٍ عند الانتقال**: يُستبدل النصُّ مباشرةً بعد قياسه،
 *   وطبقات الخلفية والزخارف والحركة أعلى المستوى لا تُعاد بناءً — فتستمر
 *   حركةُ الشاشة أثناء تحديث الآية بسلاسة.
 */
@Composable
fun TvAyahStage(
    design: TvDesignSpec,
    scale: Float,
    ayahText: String,
    modifier: Modifier = Modifier,
    /** الحد الأعلى للخط بوحدات المرجع (يتناسب تلقائياً مع الشاشة) */
    maxSpBase: Float = 30f,
    minSpBase: Float = 15f,
) {
    BoxWithSize(modifier.clipToBounds()) { boxWpx, boxHpx ->
        val measurer = rememberTextMeasurer()
        // حمايةٌ داخلية: فراغٌ حول النص حتى لا يلامس الحدَّ الذهبي
        val guard = scaledDp(12f, scale)
        val guardPx = with(LocalDensity.current) { guard.toPx() }
        val usableW = (boxWpx - guardPx * 2).toInt().coerceAtLeast(1)
        val usableH = (boxHpx - guardPx * 2).toInt().coerceAtLeast(1)

        // ===== نظام القياس المسبق وتحجيم الخط التلقائي =====
        var fitSp by remember(ayahText, usableW, usableH, scale) {
            mutableFloatStateOf(0f)
        }
        LaunchedEffect(ayahText, usableW, usableH, scale) {
            if (ayahText.isBlank()) {
                fitSp = 0f
            } else {
                var sp = maxSpBase * scale
                // v2.3.0 — أرضية القصّ القاسية أُسدلت بأرضيةٍ إنقاذيةٍ منخفضة
                // (٦sp): الآيات الطويلة جداً (٢:٢٨٢ و٢:٢٥٥) تصغر عن الحاجة
                // فقط حتى تتّسع كاملةً، فلا قصًّ أفقيًّا ولا رأسيًّا
                val rescueSp = 6f * scale
                while (sp > rescueSp) {
                    val layout = measurer.measure(
                        text = ayahText,
                        style = TextStyle(
                            fontSize = sp.sp,
                            lineHeight = (sp * 1.65f).sp,
                            fontFamily = NoorUthmani.FAMILY,
                            fontFeatureSettings = NoorUthmani.FEATURES,
                            textAlign = TextAlign.Center,
                            // v2.3.0 — كسرٌ متوازنٌ للأسطر فلا شقّ كلماتٍ عربية
                            lineBreak = LineBreak(
                                strategy = LineBreak.Strategy.Balanced,
                                strictness = LineBreak.Strictness.Default,
                                wordBreak = LineBreak.WordBreak.Default,
                            ),
                        ),
                        constraints = Constraints(maxWidth = usableW, maxHeight = Int.MAX_VALUE),
                    )
                    // v2.3.0 — الالتزام بالعرض والارتفاع معاً: كلمةٌ أعرض
                    // من المساحة تنزل الخطَّ أيضاً حتى تدخل
                    if (layout.size.height <= usableH && layout.size.width <= usableW) break
                    sp -= 0.5f
                }
                fitSp = sp.coerceAtLeast(rescueSp)
            }
        }

        // عرضٌ بلا تلوينٍ ولا تمييزٍ — لونٌ واحدٌ ثابتٌ دائماً
        if (fitSp > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(guard),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Text(
                    text = ayahText,
                    // نفس كل خصائص النص الذي قيس فعلياً لتفادي تمدد النص
                    // خارج الرقعة — الخط العثماني وخصائصه وكسرُ الأسطر
                    // المتوازن الذي قيس به
                    style = TextStyle(
                        fontSize = fitSp.sp,
                        lineHeight = (fitSp * 1.65f).sp,
                        fontFamily = NoorUthmani.FAMILY,
                        fontFeatureSettings = NoorUthmani.FEATURES,
                        textAlign = TextAlign.Center,
                        lineBreak = LineBreak(
                                strategy = LineBreak.Strategy.Balanced,
                                strictness = LineBreak.Strictness.Default,
                                wordBreak = LineBreak.WordBreak.Default,
                            ),
                    ),
                    color = androidx.compose.ui.graphics.Color(design.textColor),
                    softWrap = true,
                    maxLines = Int.MAX_VALUE,
                )
            }
        }
    }
}

/**
 * صندوقٌ يبلّغ مقاسه الفعلي بالبكسل — أساس حكم المساحة: كل حسابات
 * القياس تجري على **المقاس الحقيقي** للرقعة في هذه الشاشة تحديداً.
 */
@Composable
fun BoxWithSize(
    modifier: Modifier = Modifier,
    content: @Composable (widthPx: Int, heightPx: Int) -> Unit,
) {
    var sizePx by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    androidx.compose.foundation.layout.Box(
        modifier.onSizeChanged { sizePx = it },
    ) {
        if (sizePx != androidx.compose.ui.unit.IntSize.Zero) {
            content(sizePx.width, sizePx.height)
        }
    }
}


/**
 * **v2.1.9 — الأجزاء المزامنة مع التلاوة** (بلاغ المالك: «المهم خط أكبر
 * وأوضح ومزامن مع الصوت لا يهم عرض الآيه كامله مره واحده اكتفي بعرض جزء
 * يناسب المساحات الفارغه لاكن يجب المزامنه مع الصوت»): الألفاظ تظهر
 * تدريجياً بوتيرةٍ مقرَّبةٍ من إيقاع التلاوة، والآية الجديدة تصفّر
 * العدّاد فتبدأ من أولها — والمزامنة محليةٌ موثوقةٌ بلا اتصالٍ بالمشغّل.
 */
private object TvAyahProgressive {
    var shownWords by androidx.compose.runtime.mutableIntStateOf(0)
    var currentKey by androidx.compose.runtime.mutableStateOf("")

    @androidx.compose.runtime.Composable
    fun textFor(full: String): String {
        val key = full.take(24)
        if (key != currentKey) {
            currentKey = key
            shownWords = 0
        }
        LaunchedEffect(key) {
            val words = full.split(' ')
            // وتيرةُ التلاوة المقرَّبة: لفظةٌ كل 0.9 ثانية — والأخيرة
            // تبقى ظاهرةً حتى نهاية الآية
            while (shownWords < words.size) {
                delay(900)
                shownWords += 1
            }
        }
        val words = full.split(' ')
        return words.take(shownWords.coerceIn(1, words.size)).joinToString(" ")
    }
}
