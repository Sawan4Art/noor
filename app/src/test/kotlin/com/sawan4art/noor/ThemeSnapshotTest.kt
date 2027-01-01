package com.sawan4art.noor

import androidx.test.core.app.ApplicationProvider
import com.sawan4art.noor.data.ThemeMode
import com.sawan4art.noor.data.ThemeSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * **عقد مرآة الثيم المتزامنة** (vc50150 — البند ٧ علاج وميض الثيم):
 *
 * سلسلة الومضة المقررة من المالك لها ثلاث مراحل، وهذا الاختبار يثبت
 * المرحلتين القابلتين للفحص الآلي:
 *
 * ١. **مرحلة النافذة (themes.xml)** — ثابتةٌ بالموارد فلا يفحصها
 *    اختبارٌ وحدوي، لكن قيمها المضافة (noor_splash_bg_day = F6F2E9 =
 *    DayBackground، وnoor_splash_bg_night = 0C1512 = NightBackground
 *    بإشارة night في values-night وvalues-night-v31) تجعل خلفية
 *    الإطلاق نفسَ خلفية التطبيق في الوضعين — يجري التثبيت في أصل
 *    الموارد حرفياً.
 *
 * ٢. **المرحلة المتزامنة** — المرآة تُكتب مع كل تغييرٍ للثيم وتُقرأ
 *    متزامنةً في Application.onCreate قبل أول تركيبٍ: هنا نثبت أن
 *    الكتابة ثم القراءة المتزامنة تعيد الثلاثية المعتبرة (الوضع ولون
 *    التطبيق واللون الأساسي) كما حُفظت بالضبط، وأن الحالة الابتدائية
 *    للواجهة تولد منها — فأول إطارٍ بالصورة الصحيحة لا بالافتراضي.
 *
 * ٣. **أشرطة النظام** — تُشتق مبكراً من currentMode في
 *    MainActivity.onCreate قبل أول رسم (تم التثبيت في الكود نفسه).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ThemeSnapshotTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun resetMirror() {
        // تكرير المرآة لحالة القيم الافتراضية قبل كل اختبارٍ كي لا تتلوث
        // الاختبارات ببعضها (الأداة نفسها كائنٌ وحيدٌ للعملية)
        context.getSharedPreferences("noor_theme_mirror", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        ThemeSnapshot.load(context)
    }

    @Test
    fun `الافتراضي بلا مرآة — نظام وزمردي بلا لون أساسي مستقل`() {
        assertEquals(ThemeMode.SYSTEM, ThemeSnapshot.currentMode)
        assertEquals("emerald", ThemeSnapshot.currentAccentId)
        assertEquals("", ThemeSnapshot.currentPrimaryId)
        val initial = ThemeSnapshot.initialState()
        assertEquals(ThemeMode.SYSTEM, initial.themeMode)
        assertEquals("emerald", initial.accentId)
        assertTrue(initial.primaryId.isBlank())
    }

    @Test
    fun `الكتابة ثم القراءة المتزامنة تعيد الثلاثية كما حُفظت`() {
        ThemeSnapshot.save(context, ThemeMode.DARK, "amber", "indigo")
        // القراءة من جديد من القرص — نفس مسار Application.onCreate عند
        // الإقلاع التالي (البارد) كي تُثبت دوامة القرص لا الذاكرة وحدها
        ThemeSnapshot.load(context)
        assertEquals(ThemeMode.DARK, ThemeSnapshot.currentMode)
        assertEquals("amber", ThemeSnapshot.currentAccentId)
        assertEquals("indigo", ThemeSnapshot.currentPrimaryId)

        val initial = ThemeSnapshot.initialState()
        assertEquals(ThemeMode.DARK, initial.themeMode)
        assertEquals("amber", initial.accentId)
        assertEquals("indigo", initial.primaryId)
    }

    @Test
    fun `الوضع الفاتح المحفوظ يقرأ فاتحاً لا نظامياً`() {
        ThemeSnapshot.save(context, ThemeMode.LIGHT, "rose", "")
        ThemeSnapshot.load(context)
        assertEquals(ThemeMode.LIGHT, ThemeSnapshot.currentMode)
        assertFalse(ThemeSnapshot.currentMode == ThemeMode.SYSTEM)
        assertEquals("rose", ThemeSnapshot.currentAccentId)
    }

    @Test
    fun `قيمة تالفة في القرص تسقط للافتراضي بلا انهيار`() {
        context.getSharedPreferences("noor_theme_mirror", android.content.Context.MODE_PRIVATE)
            .edit()
            .putString("theme_mode", "NOT_A_MODE")
            .putString("accent_color", null)
            .commit()
        ThemeSnapshot.load(context)
        assertEquals(ThemeMode.SYSTEM, ThemeSnapshot.currentMode)
        assertEquals("emerald", ThemeSnapshot.currentAccentId)
    }
}
