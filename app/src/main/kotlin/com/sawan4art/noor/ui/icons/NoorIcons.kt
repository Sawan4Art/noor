package com.sawan4art.noor.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * أيقونات «نور» المخصصة — مرسومة هندسيًا بلا مكتبة الأيقونات الموسعة
 * (قرار المرحلة الأولى: core icons فقط لإبقاء الـ APK خفيفًا).
 * نفس اللغة الهندسية لأيقونة التطبيق: دائرة، هلال، نجمة رباعية.
 * التلوين يتم عبر tint في Icon() — مسار اللون هنا لا يهم.
 */
object NoorIcons {

    /** المواقيت — ساعة هندسية: حلقة + عقارب */
    val PrayerTimes: ImageVector by lazy {
        noorIcon("PrayerTimes") {
            filled(PathFillType.EvenOdd) {
                circle(12f, 12f, 9.4f)
                circle(12f, 12f, 7.4f)
            }
            filled {
                // العقرب العمودي (نحو 12)
                moveTo(11.1f, 6.9f)
                lineTo(12.9f, 6.9f)
                lineTo(12.9f, 12.9f)
                lineTo(11.1f, 12.9f)
                close()
                // العقرب الأفقي (نحو 3)
                moveTo(11.1f, 11.1f)
                lineTo(16.4f, 11.1f)
                lineTo(16.4f, 12.9f)
                lineTo(11.1f, 12.9f)
                close()
            }
        }
    }

    /** المصحف — مصحف مفتوح بصفحتين وشق الكعب الأوسط */
    val Mushaf: ImageVector by lazy {
        noorIcon("Mushaf") {
            filled(PathFillType.EvenOdd) {
                moveTo(12f, 6.2f)
                curveTo(10.2f, 4.8f, 7.4f, 4.4f, 4.9f, 4.9f)
                curveTo(4.4f, 5.0f, 4.0f, 5.4f, 4.0f, 5.9f)
                lineTo(4.0f, 17.5f)
                curveTo(4.0f, 17.95f, 4.35f, 18.3f, 4.8f, 18.25f)
                curveTo(7.2f, 17.9f, 10.1f, 18.3f, 12f, 19.6f)
                curveTo(13.9f, 18.3f, 16.8f, 17.9f, 19.2f, 18.25f)
                curveTo(19.65f, 18.3f, 20f, 17.95f, 20f, 17.5f)
                lineTo(20f, 5.9f)
                curveTo(20f, 5.4f, 19.6f, 5.0f, 19.1f, 4.9f)
                curveTo(16.6f, 4.4f, 13.8f, 4.8f, 12f, 6.2f)
                close()
                // شق الكعب الأوسط — يُفرّغ الصفحتين (EvenOdd)
                moveTo(11.5f, 7.0f)
                curveTo(11.8f, 6.8f, 12.2f, 6.8f, 12.5f, 7.0f)
                lineTo(12.5f, 18.6f)
                curveTo(12.2f, 18.8f, 11.8f, 18.8f, 11.5f, 18.6f)
                close()
            }
        }
    }

    /* ======= أيقونات المصحف المنبثق — علامة ونسخ وإيقاف ======= */

    /** علامة مرجعية مملوءة — شريط الآية المحفوظة */
    val QuranBookmark: ImageVector by lazy {
        noorIcon("QuranBookmark") {
            filled {
                moveTo(7f, 3.2f)
                curveTo(6.45f, 3.2f, 6f, 3.65f, 6f, 4.2f)
                lineTo(6f, 20.6f)
                curveTo(6f, 21.1f, 6.55f, 21.4f, 6.98f, 21.12f)
                lineTo(12f, 17.1f)
                lineTo(17.02f, 21.12f)
                curveTo(17.45f, 21.4f, 18f, 21.1f, 18f, 20.6f)
                lineTo(18f, 4.2f)
                curveTo(18f, 3.65f, 17.55f, 3.2f, 17f, 3.2f)
                close()
            }
        }
    }

    /** علامة مرجعية مجوفة — شريط بلا تعليم (EvenOdd: إطار خارجي وداخلي) */
    val QuranBookmarkOutline: ImageVector by lazy {
        noorIcon("QuranBookmarkOutline") {
            filled(PathFillType.EvenOdd) {
                moveTo(7f, 3.2f)
                curveTo(6.45f, 3.2f, 6f, 3.65f, 6f, 4.2f)
                lineTo(6f, 20.6f)
                curveTo(6f, 21.1f, 6.55f, 21.4f, 6.98f, 21.12f)
                lineTo(12f, 17.1f)
                lineTo(17.02f, 21.12f)
                curveTo(17.45f, 21.4f, 18f, 21.1f, 18f, 20.6f)
                lineTo(18f, 4.2f)
                curveTo(18f, 3.65f, 17.55f, 3.2f, 17f, 3.2f)
                close()
                moveTo(8f, 5.2f)
                lineTo(16f, 5.2f)
                lineTo(16f, 18.7f)
                lineTo(12.62f, 15.98f)
                curveTo(12.26f, 15.7f, 11.74f, 15.7f, 11.38f, 15.98f)
                lineTo(8f, 18.7f)
                close()
            }
        }
    }

    /** نسخ — لوحتان متراكبتان بإطارين مفرّغين (EvenOdd) */
    val QuranCopy: ImageVector by lazy {
        noorIcon("QuranCopy") {
            filled(PathFillType.EvenOdd) {
                // اللوحة الخلفية بإطار سماكة ١٫٦
                moveTo(9.6f, 3f)
                lineTo(19f, 3f)
                curveTo(19.55f, 3f, 20f, 3.45f, 20f, 4f)
                lineTo(20f, 13.4f)
                curveTo(20f, 13.95f, 19.55f, 14.4f, 19f, 14.4f)
                lineTo(17.2f, 14.4f)
                lineTo(17.2f, 12.8f)
                lineTo(18.4f, 12.8f)
                lineTo(18.4f, 4.6f)
                lineTo(10.2f, 4.6f)
                lineTo(10.2f, 6.8f)
                lineTo(8.6f, 6.8f)
                lineTo(8.6f, 4f)
                curveTo(8.6f, 3.45f, 9.05f, 3f, 9.6f, 3f)
                close()
                // اللوحة الأمامية بإطار سماكة ١٫٦
                moveTo(5f, 8.6f)
                lineTo(14.4f, 8.6f)
                curveTo(14.95f, 8.6f, 15.4f, 9.05f, 15.4f, 9.6f)
                lineTo(15.4f, 20f)
                curveTo(15.4f, 20.55f, 14.95f, 21f, 14.4f, 21f)
                lineTo(5f, 21f)
                curveTo(4.45f, 21f, 4f, 20.55f, 4f, 20f)
                lineTo(4f, 9.6f)
                curveTo(4f, 9.05f, 4.45f, 8.6f, 5f, 8.6f)
                close()
                moveTo(5.6f, 10.2f)
                lineTo(5.6f, 19.4f)
                lineTo(13.8f, 19.4f)
                lineTo(13.8f, 10.2f)
                close()
            }
        }
    }

    /** إيقاف — مربع مستدير الزوايا مملوء */
    val QuranStop: ImageVector by lazy {
        noorIcon("QuranStop") {
            filled {
                moveTo(7.4f, 5.6f)
                lineTo(16.6f, 5.6f)
                curveTo(17.7f, 5.6f, 18.4f, 6.3f, 18.4f, 7.4f)
                lineTo(18.4f, 16.6f)
                curveTo(18.4f, 17.7f, 17.7f, 18.4f, 16.6f, 18.4f)
                lineTo(7.4f, 18.4f)
                curveTo(6.3f, 18.4f, 5.6f, 17.7f, 5.6f, 16.6f)
                lineTo(5.6f, 7.4f)
                curveTo(5.6f, 6.3f, 6.3f, 5.6f, 7.4f, 5.6f)
                close()
            }
        }
    }

    /** تفسير — كتاب مفتوح بصفحتين وشقّ للعمود الفقري (EvenOdd) */
    val QuranTafsir: ImageVector by lazy {
        noorIcon("QuranTafsir") {
            filled(PathFillType.EvenOdd) {
                // كتلة الكتاب المفتوح — الصفحتان تلتقيان في عمود منخفض بالمنتصف
                moveTo(12f, 7.6f)
                curveTo(9.5f, 5.9f, 6.1f, 5.5f, 3.5f, 5.9f)
                curveTo(3.21f, 5.94f, 3f, 6.2f, 3f, 6.5f)
                lineTo(3f, 17.6f)
                curveTo(3f, 17.92f, 3.25f, 18.18f, 3.57f, 18.21f)
                curveTo(6.4f, 18.5f, 9.5f, 19.05f, 12f, 20.4f)
                curveTo(14.5f, 19.05f, 17.6f, 18.5f, 20.43f, 18.21f)
                curveTo(20.75f, 18.18f, 21f, 17.92f, 21f, 17.6f)
                lineTo(21f, 6.5f)
                curveTo(21f, 6.2f, 20.79f, 5.94f, 20.5f, 5.9f)
                curveTo(17.9f, 5.5f, 14.5f, 5.9f, 12f, 7.6f)
                close()
                // شقّ العمود الفقري — يفصل الصفحتين
                moveTo(11.6f, 8.4f)
                curveTo(11.85f, 8.14f, 12.15f, 8.14f, 12.4f, 8.4f)
                lineTo(12.4f, 19.0f)
                curveTo(12.15f, 19.26f, 11.85f, 19.26f, 11.6f, 19.0f)
                close()
            }
        }
    }

    /**
     * الحفظ الميسر — **vc50151: أيقونة التحفيظ الأوضح** (توجيه المالك:
     * «زر التحفيظ الحالي شكل كتاب مفتوح وفوقه نقطة — غيّر أيقونته لأيقونة
     * أوضح تدل على التحفيظ/الحفظ»): رأسٌ (حلقة) بنجمة «نور» الرباعية داخلها
     * فوق الكتفين — نجمة الحفظ في عقل الحافظ، توقيع التطبيق نفسه، وتُقرأ
     * فوراً «حفظ/تسميع» بعيداً عن غموض الكتاب والنقطة السابقة.
     */
    val QuranHifz: ImageVector by lazy {
        noorIcon("QuranHifz") {
            // حلقة الرأس — القبة الناقصة قليلاً أسفل الوجه لدخول الكتفين
            filled(PathFillType.EvenOdd) {
                // الرأس الكامل
                moveTo(12f, 2.1f)
                curveTo(8.8f, 2.1f, 6.2f, 4.7f, 6.2f, 7.9f)
                curveTo(6.2f, 11.1f, 8.8f, 13.7f, 12f, 13.7f)
                curveTo(15.2f, 13.7f, 17.8f, 11.1f, 17.8f, 7.9f)
                curveTo(17.8f, 4.7f, 15.2f, 2.1f, 12f, 2.1f)
                close()
                // التجويف الداخلي — حلقةٌ بسماكةٍ ثابتةٍ تقرأ على أي مقاس
                moveTo(12f, 3.7f)
                curveTo(14.3f, 3.7f, 16.2f, 5.6f, 16.2f, 7.9f)
                curveTo(16.2f, 10.2f, 14.3f, 12.1f, 12f, 12.1f)
                curveTo(9.7f, 12.1f, 7.8f, 10.2f, 7.8f, 7.9f)
                curveTo(7.8f, 5.6f, 9.7f, 3.7f, 12f, 3.7f)
                close()
            }
            // نجمة نور داخل الرأس — توقيع الحفظ
            filled {
                star(cx = 12f, cy = 7.9f, r = 2.6f)
            }
            // الكتفان — قوسٌ واسعٌ تحت الرأس يكمل هيئة الحافظ
            filled {
                moveTo(4.7f, 21.9f)
                curveTo(4.9f, 18.4f, 7.9f, 16.2f, 12f, 16.2f)
                curveTo(16.1f, 16.2f, 19.1f, 18.4f, 19.3f, 21.9f)
                close()
            }
        }
    }

    /** القبلة — بوصلة: حلقة وإبرة معينية */
    val Qibla: ImageVector by lazy {
        noorIcon("Qibla") {
            filled(PathFillType.EvenOdd) {
                circle(12f, 12f, 9.4f)
                circle(12f, 12f, 7.6f)
            }
            filled {
                moveTo(12f, 6.8f)
                lineTo(14.3f, 12f)
                lineTo(12f, 17.2f)
                lineTo(9.7f, 12f)
                close()
            }
        }
    }

    /** الأذكار — نجمتا نور (نفس نجمة أيقونة التطبيق) */
    val Adhkar: ImageVector by lazy {
        noorIcon("Adhkar") {
            filled {
                star(10.2f, 9.4f, 7.2f)
            }
            filled {
                star(17.6f, 17.8f, 3.6f)
            }
        }
    }

    /** المسبحة — سبحة: حبات في حلقة والشاهد المعلق */
    val Tasbih: ImageVector by lazy {
        noorIcon("Tasbih") {
            filled {
                // سبع حبات في حلقة — الفراغ أسفل للشاهد
                bead(12f, 4.0f)
                bead(16.31f, 5.79f)
                bead(18.1f, 10.1f)
                bead(16.31f, 14.41f)
                bead(7.69f, 14.41f)
                bead(5.9f, 10.1f)
                bead(7.69f, 5.79f)
                // الشاهد المعلق أسفل
                moveTo(10.65f, 18.4f)
                curveTo(10.65f, 16.7f, 11.2f, 15.7f, 12f, 15.2f)
                curveTo(12.8f, 15.7f, 13.35f, 16.7f, 13.35f, 18.4f)
                curveTo(13.35f, 20.1f, 12.8f, 21.2f, 12f, 21.7f)
                curveTo(11.2f, 21.2f, 10.65f, 20.1f, 10.65f, 18.4f)
                close()
            }
        }
    }

    /** الأحاديث — ثلاثة كتب مرصوصة فوق بعض (توجيه المالك: «خلي شكل ايقونه
     *  الاحاديث عباره عن كتب ثلاث كتب فوق بعض»): رصّة من ثلاثة مجلدات
     *  مستديرة الأركان بإزاحات متبادلة كرصّة كتبٍ حقيقية على رفّ — الأعلى
     *  مائل يميناً والأوسط زاحفاً يساراً فتُقرأ فوراً رصّة كتب لا ثلاثة
     *  خطوط قائمة. */
    val Hadith: ImageVector by lazy {
        noorIcon("Hadith") {
            filled {
                // الكتاب الأعلى — مائل إلى اليسار
                slab(5.0f, 5.4f, 17.2f, 8.8f, 1.5f)
                // الكتاب الأوسط — زاحف إلى اليمين
                slab(6.2f, 10.2f, 19.4f, 13.6f, 1.5f)
                // الكتاب الأسفل — الأعرض والقاعدة
                slab(4.0f, 15.0f, 19.0f, 18.4f, 1.5f)
            }
        }
    }

    /** نجمة الحفظ الممتلئة — نجمة نور الرباعية (أيقونات «نور» كلها بلا
     *  مكتبة موسعة، والنجمة الأساسية لا تحوي نجمات فارغة) */
    val StarFilled: ImageVector by lazy {
        noorIcon("StarFilled") {
            filled {
                star(12f, 12f, 10.2f)
            }
        }
    }

    /** نجمة الحفظ الفارغة — نجمة نور بإطار: نجمتان متداخلتان EvenOdd */
    val StarOutline: ImageVector by lazy {
        noorIcon("StarOutline") {
            filled(PathFillType.EvenOdd) {
                star(12f, 12f, 10.2f)
                star(12f, 12f, 6.4f)
            }
        }
    }

    /** مبدّل المظهر — الشمس والقمر معاً (بطلب المالك 2026-10-30: هندسية شمس وقمر):
     *  هلال بنفس هندسة أيقونة التطبيق (فرق دائرتين بقوسين حقيقيين، الفتحة لأعلى-يمين
     *  نحو الشمس) + قرص شمس بثماني أشعة مثلثية خارج دائرة القمر تماماً.
     *  المسار مولّد بـ scripts/gen_theme_icon.py — لا تُحرَّر يدوياً. */
    val SunMoon: ImageVector by lazy {
        noorIcon("SunMoon") {
            filled {
                // الهلال — قوسان حقيقيان بين نقطتي تقاطع دائرتين (لغة أيقونة التطبيق نفسها)
                moveTo(17.35f, 16.53f)
                curveTo(16.24f, 20.12f, 12.75f, 22.44f, 9.01f, 22.06f)
                curveTo(5.27f, 21.68f, 2.31f, 18.72f, 1.94f, 14.98f)
                curveTo(1.57f, 11.24f, 3.89f, 7.75f, 7.48f, 6.65f)
                curveTo(5.8f, 8.42f, 5.17f, 10.95f, 5.83f, 13.31f)
                curveTo(6.48f, 15.67f, 8.32f, 17.51f, 10.68f, 18.17f)
                curveTo(13.04f, 18.83f, 15.57f, 18.2f, 17.35f, 16.52f)
                close()
            }
            filled {
                // قرص الشمس
                circle(SUN_CX, SUN_CY, SUN_DISC_R)
                // ثماني أشعة مثلثية كل 45°
                for (i in 0 until 8) ray(SUN_CX, SUN_CY, i * 45f)
            }
        }
    }

    /** مزلاج المظهر — القمر وحده (هلال أيقونة التطبيق ممركزاً — مولّد آلي scripts/gen_dial_icons.py) */
    val Moon: ImageVector by lazy {
        noorIcon("Moon") {
            filled {
                moveTo(19.7f, 14.18f)
                curveTo(18.6f, 17.77f, 15.11f, 20.09f, 11.36f, 19.71f)
                curveTo(7.62f, 19.33f, 4.66f, 16.37f, 4.29f, 12.63f)
                curveTo(3.92f, 8.89f, 6.24f, 5.4f, 9.84f, 4.3f)
                curveTo(8.16f, 6.07f, 7.53f, 8.6f, 8.18f, 10.96f)
                curveTo(8.83f, 13.32f, 10.68f, 15.16f, 13.04f, 15.82f)
                curveTo(15.4f, 16.48f, 17.93f, 15.85f, 19.71f, 14.17f)
                close()
            }
        }
    }

    /** مزلاج المظهر — الشمس وحدها (قرص + ثماني أشعة، الأولى نحو الشرق — مولّد آلي) */
    val Sun: ImageVector by lazy {
        noorIcon("Sun") {
            filled {
                // قرص الشمس الممركز
                circle(12f, 12f, 4.5f)
                // ثماني أشعة مثلثية — الأولى نحو اليمين (شرق)
                rayAt(21.2f, 12f, 18.06f, 12.7f, 18.06f, 11.3f)
                rayAt(18.51f, 18.51f, 15.79f, 16.78f, 16.78f, 15.79f)
                rayAt(12f, 21.2f, 11.3f, 18.06f, 12.7f, 18.06f)
                rayAt(5.49f, 18.51f, 7.22f, 15.79f, 8.21f, 16.78f)
                rayAt(2.8f, 12f, 5.94f, 11.3f, 5.94f, 12.7f)
                rayAt(5.49f, 5.49f, 8.21f, 7.22f, 7.22f, 8.21f)
                rayAt(12f, 2.8f, 12.7f, 5.94f, 11.3f, 5.94f)
                rayAt(18.51f, 5.49f, 16.78f, 8.21f, 15.79f, 7.22f)
            }
        }
    }

    /** التحديثات — سهم تنزيل فوق صينية تركيب (نفس لغة المستطيلات المستديرة) */
    val Update: ImageVector by lazy {
        noorIcon("Update") {
            filled {
                // عمود السهم
                moveTo(11.1f, 3.6f)
                lineTo(12.9f, 3.6f)
                lineTo(12.9f, 12.0f)
                lineTo(11.1f, 12.0f)
                close()
                // رأس السهم مثلث لأسفل
                moveTo(6.9f, 11.2f)
                lineTo(17.1f, 11.2f)
                lineTo(12f, 16.9f)
                close()
                // قدمتا الصينية والقاعدة
                moveTo(4.2f, 15.4f)
                lineTo(5.9f, 15.4f)
                lineTo(5.9f, 18.3f)
                lineTo(18.1f, 18.3f)
                lineTo(18.1f, 15.4f)
                lineTo(19.8f, 15.4f)
                lineTo(19.8f, 20.0f)
                lineTo(4.2f, 20.0f)
                close()
            }
        }
    }

    /** الإعدادات: ألوان التطبيق — عجلة ألوان بأربع نقاط (نفس حلقة القبلة بحبات لون) */
    val Palette: ImageVector by lazy {
        noorIcon("Palette") {
            filled(PathFillType.EvenOdd) {
                circle(12f, 12f, 9.4f)
                circle(12f, 12f, 7.2f)
            }
            filled {
                circle(15.6f, 9.0f, 1.8f)
                circle(15.6f, 15.0f, 1.8f)
                circle(9.4f, 15.0f, 1.8f)
                circle(9.4f, 9.0f, 1.8f)
            }
        }
    }

    /** الإعدادات: مذهب العصر — مسنة عمودية وظلّها ممتد وخط الأرض (ظل مثله/مثلهين) */
    val AsrShadow: ImageVector by lazy {
        noorIcon("AsrShadow") {
            filled {
                // المِسنة العمودية
                moveTo(11.2f, 5.0f)
                lineTo(12.8f, 5.0f)
                lineTo(12.8f, 17.0f)
                lineTo(11.2f, 17.0f)
                close()
                // الظل — مثلث ممتد يساراً على الأرض
                moveTo(11.2f, 17.0f)
                lineTo(4.0f, 17.0f)
                lineTo(11.2f, 13.6f)
                close()
                // خط الأرض
                moveTo(3.6f, 18.4f)
                lineTo(20.4f, 18.4f)
                lineTo(20.4f, 19.6f)
                lineTo(3.6f, 19.6f)
                close()
            }
        }
    }

    // ===== أيقونات أقسام الأذكار (alpha29 — ٣٠ قسماً بأيقوناته) =====

    /** النوم — سرير هندسي بمنظرة ووسادة */
    val Bed: ImageVector by lazy {
        noorIcon("Bed") {
            filled {
                // قاعدة السرير
                moveTo(3.6f, 7.0f)
                lineTo(5.4f, 7.0f)
                lineTo(5.4f, 17.6f)
                lineTo(3.6f, 17.6f)
                close()
                // المنظرة والمسند
                moveTo(5.4f, 9.2f)
                lineTo(20.4f, 9.2f)
                lineTo(20.4f, 11.0f)
                lineTo(5.4f, 11.0f)
                close()
                moveTo(6.4f, 12.2f)
                lineTo(9.4f, 12.2f)
                lineTo(9.4f, 14.2f)
                lineTo(6.4f, 14.2f)
                close()
                // مرتبة السرير
                moveTo(5.4f, 14.8f)
                lineTo(20.4f, 14.8f)
                lineTo(20.4f, 17.6f)
                lineTo(5.4f, 17.6f)
                close()
                // قدم السرير
                moveTo(18.6f, 17.6f)
                lineTo(20.4f, 17.6f)
                lineTo(20.4f, 19.6f)
                lineTo(18.6f, 19.6f)
                close()
            }
        }
    }

    /** المسجد — قبة وجدران ومئذنتان */
    val Mosque: ImageVector by lazy {
        noorIcon("Mosque") {
            filled(PathFillType.EvenOdd) {
                // القبة والجدران
                moveTo(4.4f, 20.0f)
                lineTo(4.4f, 13.6f)
                curveTo(4.4f, 10.2f, 7.2f, 8.0f, 12.0f, 5.6f)
                curveTo(16.8f, 8.0f, 19.6f, 10.2f, 19.6f, 13.6f)
                lineTo(19.6f, 20.0f)
                close()
                // المئذنتان
                moveTo(2.6f, 20.0f)
                lineTo(2.6f, 11.4f)
                lineTo(4.0f, 11.4f)
                lineTo(4.0f, 20.0f)
                close()
                moveTo(20.0f, 20.0f)
                lineTo(20.0f, 11.4f)
                lineTo(21.4f, 11.4f)
                lineTo(21.4f, 20.0f)
                close()
                // باب المسجد — فجوة EvenOdd
                moveTo(10.4f, 20.0f)
                lineTo(10.4f, 16.2f)
                curveTo(10.4f, 15.2f, 11.1f, 14.6f, 12.0f, 14.0f)
                curveTo(12.9f, 14.6f, 13.6f, 15.2f, 13.6f, 16.2f)
                lineTo(13.6f, 20.0f)
                close()
            }
        }
    }

    /** قطرة ماء — للوضوء والمطر والخلاء */
    val Drop: ImageVector by lazy {
        noorIcon("Drop") {
            filled {
                moveTo(12.0f, 3.0f)
                curveTo(15.0f, 6.8f, 17.2f, 9.9f, 17.2f, 13.1f)
                curveTo(17.2f, 16.4f, 14.9f, 19.0f, 12.0f, 19.0f)
                curveTo(9.1f, 19.0f, 6.8f, 16.4f, 6.8f, 13.1f)
                curveTo(6.8f, 9.9f, 9.0f, 6.8f, 12.0f, 3.0f)
                close()
            }
        }
    }

    /** السفر — طائرة ورقية باتجاه اليمين */
    val Travel: ImageVector by lazy {
        noorIcon("Travel") {
            filled(PathFillType.EvenOdd) {
                moveTo(20.6f, 3.6f)
                lineTo(3.6f, 10.4f)
                curveTo(3.0f, 10.65f, 3.05f, 11.5f, 3.65f, 11.7f)
                lineTo(8.6f, 13.25f)
                lineTo(10.15f, 18.2f)
                curveTo(10.35f, 18.8f, 11.2f, 18.85f, 11.45f, 18.25f)
                lineTo(20.6f, 3.6f)
                close()
                // فجوة الظل الداخلية للجناح
                moveTo(18.4f, 5.6f)
                lineTo(8.9f, 13.1f)
                lineTo(10.3f, 17.3f)
                close()
            }
        }
    }

    /** الطعام — شوكة وسكين */
    val Food: ImageVector by lazy {
        noorIcon("Food") {
            filled {
                // أسنان الشوكة الثلاث
                moveTo(6.8f, 3.4f)
                lineTo(8.0f, 3.4f)
                lineTo(8.0f, 8.0f)
                lineTo(6.8f, 8.0f)
                close()
                moveTo(8.9f, 3.4f)
                lineTo(10.1f, 3.4f)
                lineTo(10.1f, 8.0f)
                lineTo(8.9f, 8.0f)
                close()
                moveTo(11.0f, 3.4f)
                lineTo(12.2f, 3.4f)
                lineTo(12.2f, 8.0f)
                lineTo(11.0f, 8.0f)
                close()
                // قاعدة الشوكة
                moveTo(6.8f, 8.0f)
                lineTo(12.2f, 8.0f)
                lineTo(12.2f, 9.8f)
                lineTo(6.8f, 9.8f)
                close()
                // يد الشوكة
                moveTo(8.9f, 9.8f)
                lineTo(10.1f, 9.8f)
                lineTo(10.1f, 20.6f)
                lineTo(8.9f, 20.6f)
                close()
                // السكين — نصلة ومقبض
                moveTo(15.6f, 3.4f)
                curveTo(18.0f, 5.0f, 19.0f, 8.2f, 18.1f, 10.9f)
                curveTo(17.8f, 11.8f, 16.9f, 12.4f, 15.9f, 12.4f)
                lineTo(15.6f, 12.4f)
                close()
                moveTo(14.3f, 3.4f)
                lineTo(15.6f, 3.4f)
                lineTo(15.6f, 20.6f)
                lineTo(14.3f, 20.6f)
                close()
            }
        }
    }

    /** الثياب — قميص بكمين وياقة */
    val Shirt: ImageVector by lazy {
        noorIcon("Shirt") {
            filled {
                moveTo(8.1f, 4.0f)
                lineTo(3.8f, 6.4f)
                lineTo(5.5f, 9.9f)
                lineTo(7.3f, 9.1f)
                lineTo(7.3f, 20.0f)
                lineTo(16.7f, 20.0f)
                lineTo(16.7f, 9.1f)
                lineTo(18.5f, 9.9f)
                lineTo(20.2f, 6.4f)
                lineTo(15.9f, 4.0f)
                curveTo(15.0f, 5.3f, 13.6f, 6.0f, 12.0f, 6.0f)
                curveTo(10.4f, 6.0f, 9.0f, 5.3f, 8.1f, 4.0f)
                close()
            }
        }
    }

    /** الرياح — ثلاث خطوط هواء متدرجة */
    val Wind: ImageVector by lazy {
        noorIcon("Wind") {
            filled {
                moveTo(3.8f, 7.1f)
                lineTo(14.6f, 7.1f)
                curveTo(15.9f, 7.1f, 15.9f, 8.9f, 14.6f, 8.9f)
                lineTo(3.8f, 8.9f)
                close()
                moveTo(6.0f, 11.1f)
                lineTo(17.4f, 11.1f)
                curveTo(18.7f, 11.1f, 18.7f, 12.9f, 17.4f, 12.9f)
                lineTo(6.0f, 12.9f)
                close()
                moveTo(3.8f, 15.1f)
                lineTo(12.8f, 15.1f)
                curveTo(14.1f, 15.1f, 14.1f, 16.9f, 12.8f, 16.9f)
                lineTo(3.8f, 16.9f)
                close()
            }
        }
    }

    /** قراءة بملء الشاشة — أقواس زوايا أربع تحيط بالصفحة (alpha44) */
    val Expand: ImageVector by lazy {
        noorIcon("Expand") {
            filled {
                // الزاوية العلوية اليمنى
                moveTo(4f, 4f)
                lineTo(10f, 4f)
                lineTo(10f, 5.8f)
                lineTo(5.8f, 5.8f)
                lineTo(5.8f, 10f)
                lineTo(4f, 10f)
                close()
                // الزاوية العلوية اليسرى
                moveTo(20f, 4f)
                lineTo(20f, 10f)
                lineTo(18.2f, 10f)
                lineTo(18.2f, 5.8f)
                lineTo(14f, 5.8f)
                lineTo(14f, 4f)
                close()
                // الزاوية السفلية اليسرى
                moveTo(20f, 20f)
                lineTo(14f, 20f)
                lineTo(14f, 18.2f)
                lineTo(18.2f, 18.2f)
                lineTo(18.2f, 14f)
                lineTo(20f, 14f)
                close()
                // الزاوية السفلية اليمنى
                moveTo(4f, 20f)
                lineTo(4f, 14f)
                lineTo(5.8f, 14f)
                lineTo(5.8f, 18.2f)
                lineTo(10f, 18.2f)
                lineTo(10f, 20f)
                close()
            }
        }
    }

    /** علامة ناقص — خط أفقي واحد (أيقونة تصغير الخط في الكروت — alpha45) */
    val Minus: ImageVector by lazy {
        noorIcon("Minus") {
            filled {
                moveTo(19f, 13f)
                lineTo(5f, 13f)
                lineTo(5f, 11f)
                lineTo(19f, 11f)
                close()
            }
        }
    }

    /**
     * صوت الشيخ — مكبر صوت بأمواجه الثلاث (قسم «أصوات الشيخ» — alpha54)
     */
    val QuranVoice: ImageVector by lazy {
        noorIcon("QuranVoice") {
            filled(PathFillType.EvenOdd) {
                // جسم المكبر — مكعب مفرّغ (EvenOdd)
                moveTo(4f, 9.6f)
                lineTo(9f, 9.6f)
                lineTo(14.6f, 4.8f)
                curveTo(15.15f, 4.33f, 16f, 4.73f, 16f, 5.46f)
                lineTo(16f, 18.54f)
                curveTo(16f, 19.27f, 15.15f, 19.67f, 14.6f, 19.2f)
                lineTo(9f, 14.4f)
                lineTo(4f, 14.4f)
                curveTo(3.45f, 14.4f, 3f, 13.95f, 3f, 13.4f)
                lineTo(3f, 10.6f)
                curveTo(3f, 10.05f, 3.45f, 9.6f, 4f, 9.6f)
                close()
                // فجوة جسم المكبر
                moveTo(4.6f, 11.2f)
                lineTo(9.4f, 11.2f)
                curveTo(9.61f, 11.2f, 9.81f, 11.28f, 9.96f, 11.42f)
                lineTo(14.4f, 15.25f)
                lineTo(14.4f, 8.75f)
                lineTo(9.96f, 12.58f)
                curveTo(9.81f, 12.72f, 9.61f, 12.8f, 9.4f, 12.8f)
                lineTo(4.6f, 12.8f)
                close()
            }
            filled {
                // الموجة الأولى — قوس صغير
                moveTo(18f, 9.9f)
                curveTo(18.45f, 10.55f, 18.7f, 11.25f, 18.7f, 12f)
                curveTo(18.7f, 12.75f, 18.45f, 13.45f, 18f, 14.1f)
                lineTo(19.3f, 15f)
                curveTo(19.95f, 14.1f, 20.3f, 13.08f, 20.3f, 12f)
                curveTo(20.3f, 10.92f, 19.95f, 9.9f, 19.3f, 9f)
                close()
                // الموجة الثانية — قوس أوسع
                moveTo(20.4f, 6.6f)
                curveTo(21.42f, 8.13f, 22f, 10f, 22f, 12f)
                curveTo(22f, 14f, 21.42f, 15.87f, 20.4f, 17.4f)
                lineTo(19f, 16.46f)
                curveTo(19.84f, 15.18f, 20.34f, 13.65f, 20.34f, 12f)
                curveTo(20.34f, 10.35f, 19.84f, 8.82f, 19f, 7.54f)
                close()
            }
        }
    }

    /** منبر — أيقونة «خطبة الجمعة» (توجيه المالك 2026-12-31: بدل العلامة المرجعية) */
    val Minbar: ImageVector by lazy {
        noorIcon("Minbar") {
            filled {
                // القبة الصغيرة فوق السقف
                circle(12f, 1.8f, 0.75f)
                // السقف — لوح عريض فوق الجسم والدرج
                slab(5.5f, 2.6f, 19.0f, 4.0f, 0.7f)
                // الدرج الصاعد إلى المنبر — أربع درجات
                slab(4.3f, 18.4f, 12.8f, 19.8f, 0.5f)
                slab(5.8f, 15.8f, 12.8f, 17.2f, 0.5f)
                slab(7.3f, 13.2f, 12.8f, 14.6f, 0.5f)
                slab(8.8f, 10.6f, 12.8f, 12.0f, 0.5f)
            }
            filled(PathFillType.EvenOdd) {
                // جسم المنبر — صندوق مجوّف
                slab(12.8f, 4.6f, 18.6f, 21.0f, 0.8f)
                slab(14.3f, 6.1f, 17.1f, 19.5f, 0.5f)
            }
        }
    }

    /** هاتف ومربع ويدجت — أيقونة «الويدجت» (توجيه المالك 2026-12-31: بدل الساعة) */
    val WidgetPhone: ImageVector by lazy {
        noorIcon("WidgetPhone") {
            filled {
                // مربع الويدجت المثبّت عند ركن الهاتف
                slab(2.6f, 12.8f, 9.6f, 20.0f, 1.6f)
            }
            filled(PathFillType.EvenOdd) {
                // الهاتف — إطار مستطيل مستدير مجوّف
                slab(9.6f, 2.8f, 20.2f, 21.2f, 2.0f)
                slab(11.4f, 4.6f, 18.4f, 19.4f, 1.0f)
            }
        }
    }

    /** بث الشاشة — أيقونة «عرض التلفاز» (توجيه المالك 2026-12-31: بدل الساعة) */
    val ScreenCast: ImageVector by lazy {
        noorIcon("ScreenCast") {
            filled {
                // إطار الشاشة — أربعة أضلاع والركن السفلي مفتوحٌ للموجات
                slab(3.0f, 4.4f, 21.0f, 6.0f, 0.8f)
                slab(19.4f, 4.4f, 21.0f, 16.6f, 0.8f)
                slab(9.2f, 15.0f, 21.0f, 16.6f, 0.8f)
                slab(3.0f, 4.4f, 4.6f, 10.4f, 0.8f)
                // موجتا البث من الركن السفلي — ربعا حلقة
                quarterWave(3.0f, 16.6f, outerR = 3.8f, innerR = 2.3f)
                quarterWave(3.0f, 16.6f, outerR = 6.6f, innerR = 5.1f)
                // نقطة البث عند الركن
                circle(3.85f, 15.75f, 0.75f)
            }
        }
    }

    // ===== أدوات الرسم =====

    /** هندسة شمس مبدّل المظهر — قرص وأشعة (نفس أرقام المولّد) */
    private const val SUN_CX = 19.2f
    private const val SUN_CY = 4.8f
    private const val SUN_DISC_R = 1.9f
    private const val RAY_BASE_R = 2.55f
    private const val RAY_TIP_R = 3.8f
    private const val RAY_HALF_DEG = 3.4

    private fun noorIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = "Noor.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.filled(
        fillType: PathFillType = PathFillType.NonZero,
        block: PathBuilder.() -> Unit,
    ) = path(
        name = "path",
        fill = SolidColor(Color.Black),
        pathFillType = fillType,
        pathBuilder = block,
    )

    /** دائرة كاملة بأربع منحنيات بيزيه (معامل دائرة 0.5523) */
    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        val k = 0.552284749831f * r
        moveTo(cx - r, cy)
        curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        close()
    }

    /** حبة سبحة صغيرة */
    private fun PathBuilder.bead(cx: Float, cy: Float) = circle(cx, cy, 1.45f)

    /** مستطيل مستدير الأركان — مجلد كتاب في رصّة الأحاديث */
    private fun PathBuilder.slab(x1: Float, y1: Float, x2: Float, y2: Float, r: Float) {
        val k = 0.552284749831f * r
        moveTo(x1 + r, y1)
        lineTo(x2 - r, y1)
        curveTo(x2 - r + k, y1, x2, y1 + r - k, x2, y1 + r)
        lineTo(x2, y2 - r)
        curveTo(x2, y2 - r + k, x2 - r + k, y2, x2 - r, y2)
        lineTo(x1 + r, y2)
        curveTo(x1 + r - k, y2, x1, y2 - r + k, x1, y2 - r)
        lineTo(x1, y1 + r)
        curveTo(x1, y1 + r - k, x1 + r - k, y1, x1 + r, y1)
        close()
    }

    /** ربع حلقة موجات البث — قوسان بيزيه بمعامل الدائرة القياسي */
    private fun PathBuilder.quarterWave(cx: Float, cy: Float, outerR: Float, innerR: Float) {
        val ko = 0.552284749831f * outerR
        val ki = 0.552284749831f * innerR
        // القوس الخارجي من أعلى الركن إلى يمين الركن
        moveTo(cx, cy - outerR)
        curveTo(cx + ko, cy - outerR, cx + outerR, cy - ko, cx + outerR, cy)
        // الحافة اليمنى ثم القوس الداخلي عائدًا إلى أعلى الركن
        lineTo(cx + innerR, cy)
        curveTo(cx + innerR, cy - ki, cx + ki, cy - innerR, cx, cy - innerR)
        close()
    }

    /** شعاع شمس مثلثي بنقاط جاهزة — مولّد آلي (مزلاج المظهر) */
    private fun PathBuilder.rayAt(
        tipX: Float, tipY: Float,
        b1X: Float, b1Y: Float,
        b2X: Float, b2Y: Float,
    ) {
        moveTo(tipX, tipY)
        lineTo(b1X, b1Y)
        lineTo(b2X, b2Y)
        close()
    }

    /** شعاع شمس مثلثي — رأس على RAY_TIP_R وقاعدة حول الزاوية على RAY_BASE_R */
    private fun PathBuilder.ray(cx: Float, cy: Float, angleDeg: Float) {
        val a = Math.toRadians(angleDeg.toDouble())
        val ha = Math.toRadians(RAY_HALF_DEG.toDouble())
        moveTo(
            (cx + RAY_TIP_R * cos(a)).toFloat(),
            (cy + RAY_TIP_R * sin(a)).toFloat(),
        )
        lineTo(
            (cx + RAY_BASE_R * cos(a + ha)).toFloat(),
            (cy + RAY_BASE_R * sin(a + ha)).toFloat(),
        )
        lineTo(
            (cx + RAY_BASE_R * cos(a - ha)).toFloat(),
            (cy + RAY_BASE_R * sin(a - ha)).toFloat(),
        )
        close()
    }

    /** نجمة نور الرباعية بأضلاع مقعّرة — نفس نجمة أيقونة التطبيق */
    private fun PathBuilder.star(cx: Float, cy: Float, r: Float) {
        val a = 0.12f * r
        val b = 0.18f * r
        moveTo(cx, cy - r)
        curveTo(cx + a, cy - b, cx + b, cy - a, cx + r, cy)
        curveTo(cx + b, cy + a, cx + a, cy + b, cx, cy + r)
        curveTo(cx - a, cy + b, cx - b, cy + a, cx - r, cy)
        curveTo(cx - b, cy - a, cx - a, cy - b, cx, cy - r)
        close()
    }
}
