package com.sawan4art.noor.data.hadith

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * **النسخة ٩ (v2.5.3 — إصلاح الترقيم والأبواب)**: كتب المكتبة الخمسة من
 * المصدر المفتوح isnady-data (ترخيص Unlicense لكل كتاب — مؤكد في
 * catalog.json وكلا book.json) — المعرّف نصّي ثابت (bukhari/muslim/
 * tirmidhi/abudawud/nasai) لا معرف عدديةٍ يتغير بمصدر البيانات.
 *
 * **جديد النسخة التاسعة**: [numbering_note] — توضيح مصدر الترقيم المعتمد
 * لكل كتاب (فتح الباري للبخاري، التسلسلي المعتمد لمسلم…) وتنبيه اختلاف
 * الترقيم بين الطبعات (توجيه المالك: «أضف توضيحاً داخل كل كتاب يذكر أن
 * الترقيم تابع لطبعة/مصدر معين»).
 */
@Entity(tableName = "hadith_books")
data class HadithBookEntity(
    @PrimaryKey val book_key: String,
    val name_ar: String,
    val author_ar: String,
    val display_order: Int,
    val license: String,
    /** لون غلاف البطاقة المرسوم — مصدر الحقيقة لدى مولّد القاعدة */
    val cover_color: Long,
    /** توضيح مصدر الترقيم المعتمد لهذا الكتاب (البند ٣ — توجيه المالك) */
    val numbering_note: String,
)

/**
 * **باب/قسم من أقسام الكتاب** (البند ٢ — توجيه المالك 2027-01-01: «عند
 * فتح أي كتاب اعرض قائمة أقسامه مرتبة بالترتيب الصحيح حسب المصدر») —
 * الحدود الرسمية من sunnah.com لمسلم ومن ترقيم الطبعة للكتب الأربعة،
 * وsection_id موضع القسم على رفّ الكتاب (0 = المقدمة عند وجودها).
 */
@Entity(tableName = "hadith_sections", primaryKeys = ["book_key", "section_id"])
data class HadithSectionEntity(
    val book_key: String,
    val section_id: Long,
    val title_ar: String,
    /** عدد أحاديث الباب — شارة القائمة */
    val hadith_count: Int,
    /** أول رقمِ حديثٍ في الباب وآخره (نصّياً كما في القاعدة) */
    val number_from: String?,
    val number_to: String?,
)

/**
 * حديث واحد من المصدر (isnady) — النص المُشكَّل كامل كما ورد، وترقيم
 * المصدر المعتمد نصّياً (قد يحمل لواحقًا مثل «1716.2» فلا يُضغط Int)،
 * والدرجة عربياً بمنزلة الأولوية (الألباني إن وُجد) وتفصيلها في
 * comment، والراوي غير متاحٍ في isnady فعمودُه فارغٌ باحتياط.
 *
 * text_normalized نسخة مطبَّعة بعقد التطبيع الموثّق في HadithSearch
 * (مولّد القاعدة scripts/build_hadith_db.py يطبّع بهاتفياً بنفس المنطق
 * واختبار HadithNormalizationFixtures يمنع انحراف أحدهما عن الآخر).
 *
 * **جديد النسخة التاسعة**: [section_id] موضع باب الحديث على رفّ كتابه
 * (البند ٢) — والقاعدة v9 كاملة الاستيراد: صفر صفٍّ محذوف، وترقيمٌ
 * متصلٌ من ١ في الكل، و62 صف مسلم فقط بلا نصٍّ في أي مرآة (نصٌّ إرشادي
 * بلا فهرسة).
 *
 * **الفهارس معلنة بأسمائها الحرفية من المولّد (درس انهيار التبويب في
 * مسودة 2.5.3 — مؤكد اختبارياً)**: Room يطابق فهارس الجدول المفتوح
 * حرفياً مع ما تعلنه الكيانات — القاعدة المرفقة تحمل خمسة فهارس
 * بأسماء idx_hadiths_* والغائبة هنا كانت تُسقط فحص المخطط كله
 * («Pre-packaged database has an invalid schema») فتعذر فتح المكتبة.
 */
@Entity(
    tableName = "hadiths",
    indices = [
        Index(name = "idx_hadiths_book", value = ["book_key"]),
        Index(name = "idx_hadiths_book_number", value = ["book_key", "hadith_number"]),
        Index(name = "idx_hadiths_book_section", value = ["book_key", "section_id"]),
        Index(name = "idx_hadiths_grade", value = ["grade"]),
        Index(name = "idx_hadiths_narrator", value = ["narrator"]),
    ],
)
data class HadithEntity(
    @PrimaryKey val id: Long,
    val book_key: String,
    val hadith_number: String,
    val text_ar: String,
    val text_normalized: String,
    /** موضع باب الحديث على رفّ كتابه (hadith_sections.section_id) */
    val section_id: Long?,
    val chapter: String?,
    /** غير متاح في isnady — فارغ باحتياط لطبقة البحث عند توفّره لاحقاً */
    val narrator: String?,
    /** الدرجة الرئيسة بالعربية (صحيح/حسن/ضعيف…) أو فارغ في الصحيحين */
    val grade: String?,
    /** المحدِّث صاحب الدرجة الرئيسة (الألباني إن وُجد وإلا أول المحكّمين) */
    val muhaddith: String?,
    /** تفصيل كل الدرجات «المحدِّث: الدرجة؛ …» كما في المصدر */
    val comment: String?,
    /** اسم الكتاب بالعربية مكرراً للفهرس النصي — يخدم «اسم الكتاب» في البحث */
    val book_name: String,
    /** معرف المصدر المستقر: isnady:<slug>:<رقم الحديث في المصدر> */
    val source_id: String,
)
