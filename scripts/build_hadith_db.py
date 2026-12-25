#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""بناء قاعدة الأحاديث (v8 — مسودة 2.5.3 التحصين) من isnady-data — البنية الفعلية المؤكدة.

المصدر: hadith/sunni/<slug>/book.json (hadiths: n/sort/refs/s[+grades]) + ara.json
(texts: مفتاح=رقم الحديث → نص; sections: مفتاح=رقم الكتاب → عنوان إنجليزي).

الترخيص: كل الكتب الخمسة "Unlicense" (مؤكد من catalog.json وبكل book.json).

الجديد في v8 (توجيه المالك 2026-12-25):
  1. **الترتيب الرقمي الصارم**: id يتبع (أول رقمٍ في hadith_number، sort) —
     التصفح 1،2،3…1716،1716.2 لا نصياً ولا بسوريس المصدر.
  2. **صفر حذف**: لا seen-set ولا تخطي مكرر — كل مدخلٍ له نصٌّ عربي يُدرَج؛
     لو تكرر (key, n) يُلاحَق source_id بترتيب المدخل ولا يُفقد شيء.
  3. **VACUUM** في النهاية + PRAGMA optimize — أخف ملفاً في الـAPK.
  4. ألوان أغلفة دافئة جديدة (بروح إسلامية — تُفسَّر بالتدرج والذهبي في الواجهة).
  5. نسخة القاعدة **8** — كل من جرّب المسودات السابقة يُجدَّد ملفه تلقائياً.
  6. مواءمة الأبواب العربية تقرأ القاعدة v7 الحالية نفسها (نفس المخطط) —
     فتعود العناوين العربية كما هي بلا انحراف بين البناءين.

الفجوات الرقمية (مؤكدة بالتدقيق 2026-12-25): **مصدرية** — ara.json العربي
في isnady يخلو من نصوص مدخلاتٍ كاملة (مسلم: ٢٠٤ مدخلاً أغلبها المقدمة
0–92 + متناثرة؛ البخاري ١٠؛ الترمذي ٧٤؛ أبو داود ٢؛ النسائي ٨٦) —
الاستيراد لا يحذف شيئاً (الفاقد بين المصدر والقاعدة = صفر).

المواءمة العربية للأبواب: حدود الأبواب بالترتيب الرقمي لكل كتاب ونقل
العنوان العربي عند تطابق الحدود (سماحية 5%)، وإلا الإنجليزية + سجل.

الاستخدام:
    python3 -I build_hadith_db.py <isnady-data-dir> <noor-repo-dir> <out.db> [fixtures.json]
"""

import json
import os
import re
import sqlite3
import sys
import unicodedata

BOOKS = [
    ("bukhari", "صحيح البخاري", 1, "sahih_al_bukhari", "الإمام محمد بن إسماعيل البخاري"),
    ("muslim", "صحيح مسلم", 2, "sahih_muslim", "الإمام مسلم بن الحجاج القشيري النيسابوري"),
    ("tirmidhi", "سنن الترمذي", 3, "jami_al_tirmidhi", "الإمام أبو عيسى محمد بن عيسى الترمذي"),
    ("abudawud", "سنن أبي داود", 4, "sunan_abi_dawud", "الإمام سليمان بن الأشعث أبو داود السجستاني"),
    ("nasai", "سنن النسائي", 5, "sunan_al_nasai", "الإمام أبو عبد الرحمن أحمد بن شعيب النسائي"),
]

NUM_RE = re.compile(r"(\d+(?:\.\d+)?)")

DIACRITICS_RE = re.compile("[\u064b-\u065f\u0670\u0640\u06d6-\u06ed]")
WS_RE = re.compile(r"\s+")

# ===== عقد التطبيع — انعكاس حرفي لـ HadithSearch.normalize في Kotlin =====
# (نفس الترتيب: زخارف صريحة ← NFKC ← حذف نطاق واسع ← خريطة حروف ← مسافات)
LIGATURES = [
    ("\uFDFA", "صلى الله عليه وسلم"),
    ("\uFDF2", "الله"),
    ("\uFDFD", "بسم الله الرحمن الرحيم"),
]
STRIP_RE = re.compile(
    "[\u0610-\u061A\u0640\u064B-\u065F\u0670\u06D6-\u06ED"
    "\u08D3-\u08FF\uFD3E\uFD3F\u200B-\u200F\u202A-\u202E"
    "\u2066-\u2069\uFEFF\uFFF9-\uFFFC]"
)
CHAR_MAP = {
    "أ": "ا", "إ": "ا", "آ": "ا", "ٱ": "ا",
    "ة": "ه", "ى": "ي", "ؤ": "و", "ئ": "ي",
}


def num_key(nnum):
    """مفتاح الترتيب الرقمي: أول رقمٍ في النص (1716.2 و1716-ب → 1716)"""
    m = NUM_RE.search(str(nnum))
    return float(m.group(1)) if m else float("inf")


def norm_text(raw):
    """نسخة بايثون الحرفية من HadithSearch.normalize — أي تعديل هنا
    بلا مقابل في Kotlin يكسر اختبار fixtures فوراً."""
    s = str(raw or "")
    for lig, expansion in LIGATURES:
        s = s.replace(lig, expansion)
    s = unicodedata.normalize("NFKC", s)
    s = STRIP_RE.sub("", s)
    out = []
    for ch in s:
        if ch in CHAR_MAP:
            out.append(CHAR_MAP[ch])
        elif "٠" <= ch <= "٩":
            out.append(chr(ord("0") + (ord(ch) - ord("٠"))))
        elif "۰" <= ch <= "۹":
            out.append(chr(ord("0") + (ord(ch) - ord("۰"))))
        else:
            out.append(ch)
    return WS_RE.sub(" ", "".join(out)).strip()

# درجات قياسية → عربية (ترجمة مصطلح قياسي لا اختراع)
GRADE_AR = {
    "sahih": "صحيح", "hasan": "حسن", "daif": "ضعيف", "da'if": "ضعيف",
    "sahih lighairihi": "صحيح لغيره", "hasan sahih": "حسن صحيح",
    "sahih - bukhari and muslim": "صحيح — البخاري ومسلم",
    "sahih muslim": "صحيح — مسلم", "sahih bukhari": "صحيح — البخاري",
    "hasan lighairihi": "حسن لغيره", "daif maqtu": "ضعيف مقطوع",
    "maqtu": "مقطوع", "marfu": "مرفوع", "mawquf": "موقوف", "qudsi": "قدسي",
}
# أسماء محدثين قياسية → عربية
GRADER_AR = {
    "ahmad muhammad shakir": "أحمد محمد شاكر",
    "al-albani": "الألباني", "albani": "الألباني",
    "zubair ali zai": "زبير علي زعي",
    "bashar awad maarouf": "بشار عواد معروف",
    "bashar awad ma'ruf": "بشار عواد معروف",
    "shu'ayb al-arna'ut": "شعيب الأرناؤوط",
    "shuaib al-arnaut": "شعيب الأرناؤوط",
}

# أسماء كتب صحيح مسلم القياسية — مرادف قياسي لا اختراع
MUSLIM_CH = {
    "The Book of Faith": "كتاب الإيمان",
    "The Book of Purification": "كتاب الطهارة",
    "The Book of Menstruation": "كتاب الحيض",
    "The Book of Prayers": "كتاب الصلاة",
    "The Book of Mosques and Places of Prayer": "كتاب المساجد ومواضع الصلاة",
    "The Book of Prayer - Travellers": "كتاب صلاة المسافر وقصرها",
    "The Book of Prayer - Friday": "كتاب الجمعة",
    "The Book of Prayer - Two Eids": "كتاب العيدين",
    "The Book of Prayer - Rain": "كتاب الاستسقاء",
    "The Book of Prayer - Eclipses": "كتاب الكسوف",
    "The Book of Prayer - Funerals": "كتاب الجنائز",
    "The Book of Zakat": "كتاب الزكاة",
    "The Book of Fasting": "كتاب الصوم",
    "The Book of I'tikaf": "كتاب الاعتكاف",
    "The Book of Pilgrimage": "كتاب الحج",
    "The Book of Marriage": "كتاب النكاح",
    "The Book of Suckling": "كتاب الرضاع",
    "The Book of Divorce": "كتاب الطلاق",
    "The Book of Invoking Curses": "كتاب اللعان",
    "The Book of Emancipating Slaves": "كتاب العتق وتحرير الولاء",
    "The Book of Transactions": "كتاب البيوع",
    "The Book of Musaqah": "كتاب المساقاة",
    "The Book of the Rules of Inheritance": "كتاب الفرائض",
    "The Book of Gifts": "كتاب الهبة وعمرى الجاحظية",
    "The Book of Wills": "كتاب الوصايا",
    "The Book of Vows": "كتاب النذور",
    "The Book of Oaths": "كتاب الأيمان",
    "The Book of Oaths, Muharibin, Qasas (Retaliation), and Diyat (Blood Money)": "كتاب الأيمان والمحاربين والقصاص والديات",
    "The Book of Legal Punishments": "كتاب الحدود",
    "The Book of Judicial Decisions": "كتاب الأقضية",
    "The Book of Lost Property": "كتاب اللقطة",
    "The Book of Jihad and Expeditions": "كتاب الجهاد والسير",
    "The Book on Government": "كتاب الإمارة",
    "The Book of Hunting, Slaughter, and what may be Eaten": "كتاب الصيد والذبائح وما يؤكل",
    "The Book of Sacrifices": "كتاب الأضاحي",
    "The Book of Drinks": "كتاب الأشربة",
    "The Book of Clothes and Adornment": "كتاب اللباس والزينة",
    "The Book of Manners and Etiquette": "كتاب الآداب",
    "The Book of Greetings": "كتاب السلام",
    "The Book Concerning the Use of Correct Words": "كتاب الألفاظ من اللغة",
    "The Book of Poetry": "كتاب الشعر",
    "The Book of Dreams": "كتاب الرؤيا",
    "The Book of Virtues": "كتاب الفضائل",
    "The Book of the Merits of the Companions": "كتاب فضائل الصحابة رضي الله عنهم",
    "The Book of Virtue, Enjoining Good Manners, and Joining of the Ties of Kinship": "كتاب البر والصلة والآداب",
    "The Book of Destiny": "كتاب القدر",
    "The Book of Knowledge": "كتاب العلم",
    "The Book Pertaining to the Remembrance of Allah, Supplication, Repentance and Seeking Forgiveness": "كتاب الذكر والدعاء والتوبة والاستغفار",
    "The Book of Heart-Melting Traditions": "كتاب الرقاق",
    "The Book of Repentance": "كتاب التوبة",
    "Characteristics of The Hypocrites And Rulings Concerning Them": "كتاب صفات المنافقين وأحكامهم",
    "Characteristics of the Day of Judgment, Paradise, and Hell": "كتاب صفة القيامة والجنة والنار",
    "The Book of Paradise, its Description, its Bounties and its Inhabitants": "كتاب الجنة وصفة نعيمها وأهلها",
    "The Book of Tribulations and Portents of the Last Hour": "كتاب الفتن وأشراط الساعة",
    "The Book of Zuhd and Softening of Hearts": "كتاب الزهد والرقائق",
    "The Book of Commentary on the Qur'an": "كتاب التفسير",
}

# أقسام خاصة بلا عنوان إنجليزي — (book_key, section_id) → عربي
SPECIAL_CH = {
    ("muslim", "0"): "المقدمة",
}


def strip_harakat(s):
    if not s:
        return ""
    return WS_RE.sub(" ", DIACRITICS_RE.sub("", str(s))).strip()


def grade_ar(g):
    return GRADE_AR.get(str(g).strip().lower(), str(g).strip())


def grader_ar(g):
    return GRADER_AR.get(str(g).strip().lower(), str(g).strip())


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


# حالات يدوية تُضاف لعقود التطبيع (من مولّد القاعدة القديم — تتوسع ﷺ و﷽ والحركات)
MANUAL_FIXTURES = [
    "الأَئِمَّةُ", "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
    "ٱلْحَمْدُ لِلَّٰهِ رَبِّ الْعَـٰلَمِينَ", "قَالَ رَسُولُ \uFDFA",
    "\uFDFA", "\uFD3D\uFD3E\uFDFD", "عَلَىٰ", "كِتَـٰبٌ", "مُؤْمِنٌ", "شَيْءٌ",
    "٠١٢٣٤٥٦٧٨٩", "الصَّلَاةَ", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً",
    "بِسْمِ‏ اللَّهِ", "الْقُرْآنِ الْكَرِيمِـــ", "أَتْعَبْنَا إِذَا أَتْعَبْتَنَا",
    "Fiqh 40", "وَالْعَصْرِ إِنَّ الْإِنسَـٰنَ", "سُـَٔالٌ", "ٱلنَّبِيِّ صَلَّىٰ",
    "عَلَيْهِ \uFDFA وَآلِهِ", "الطُّهُور شطر الايمان",
    "عن أنس رضي الله عنه قال‏:‏   قال رسول الله   صلى الله عليه وسلم   كان يتنفس ثلاثاً",
]


def collect_fixtures(entries_texts, book_counter):
    """عينات موزعة بالتساوي عبر الكتاب — عقدة لكل نحو ٤ أحاديث قصيرة."""
    out = []
    for text in entries_texts:
        if len(out) >= 60:
            break
        book_counter[0] += 1
        if book_counter[0] % 4 == 0 and 40 < len(text) < 300:
            out.append({"raw": text, "expected": norm_text(text)})
    return out


def write_kotlin_fixtures(fixtures, kt_path):
    """توليد HadithNormalizationFixtures.kt من العقود نفسها — مولّد آلي."""
    def esc(s):
        return (s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("$", "\\$").replace("\t", "\\t"))

    lines = [
        "package com.sawan4art.noor",
        "",
        "/**",
        " * عقود توافق التطبيع بين مولّد قاعدة الأحداث (scripts/build_hadith_db.py)",
        " * وHadithSearch.normalize في التطبيق — عينات من نصوص الكوربس نفسه",
        " * + حالات يدوية (همزات، تشكيل، تطويل، أرقام، ﷺ و﷽).",
        " * **مولّد آلياً — لا تُحرَّر يدوياً** (بناء القاعدة يجدده كله).",
        " */",
        "internal val HadithNormalizationFixtures: List<Pair<String, String>> = listOf(",
    ]
    for fx in fixtures:
        lines.append(f"    \"{esc(fx['raw'])}\" to \"{esc(fx['expected'])}\",")
    lines.append(")")
    with open(kt_path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


def db_chapter_ranges(noor_dir):
    """(book_key → [(start_frac, end_frac, chapter_ar)]) من قاعدة التطبيق الحالية.

    تدعم مخطط v7/v8 (hadith_books + hadiths) — والمخطط القديم v6
    (books/hadiths) احتياطاً. الترتيب: الرقم الرقمياً ثم id.
    """
    path = os.path.join(noor_dir, "app/src/main/assets/databases/hadiths.db")
    if not os.path.isfile(path):
        print("   ⚠ لا قاعدةٍ حالية — المواءمة العربية تُبنى من المخطط الإنجليزي")
        return {}
    old = sqlite3.connect(f"file:{path}?mode=ro", uri=True)
    tables = {r[0] for r in old.execute(
        "SELECT name FROM sqlite_master WHERE type='table'")}
    out = {}
    if "hadith_books" in tables:
        # مخطط v7/v8 — الأبواب العربية موجودة أصلاً فتُعاد كما هي
        for bk, disp in old.execute(
                "SELECT book_key, display_order FROM hadith_books ORDER BY display_order"):
            rows = old.execute(
                "SELECT chapter FROM hadiths WHERE book_key=? "
                "ORDER BY CAST(hadith_number AS REAL), id", (bk,)).fetchall()
            n = len(rows)
            ranges, cur, start = [], None, 0
            for i, (ch,) in enumerate(rows):
                ch = (ch or "").strip()
                if ch != cur:
                    if cur is not None:
                        ranges.append((start / n, i / n, cur))
                    cur, start = ch, i
            if cur is not None:
                ranges.append((start / n, 1.0, cur))
            out[bk] = (ranges, n)
            print(f"   [عربية] {bk}: {len(ranges)} أبواب من أصل {n} حديثاً (الحالية)")
    elif "books" in tables:
        # مخطط v6 القديم
        title_key = {
            "صحيح البخاري": "bukhari", "صحيح مسلم": "muslim",
            "سنن الترمذي": "tirmidhi", "جامع الترمذي": "tirmidhi",
            "سنن أبي داود": "abudawud", "سنن النسائي": "nasai",
        }
        for bid, title, sort_o in old.execute("SELECT id, title, sortOrder FROM books"):
            key = title_key.get(title.strip())
            if not key:
                print(f"   ⚠ كتاب قديم غير معروف: {title}")
                continue
            rows = old.execute(
                "SELECT chapter FROM hadiths WHERE bookId=? ORDER BY numberInBook+0, id",
                (bid,)).fetchall()
            n = len(rows)
            ranges, cur, start = [], None, 0
            for i, (ch,) in enumerate(rows):
                ch = (ch or "").strip()
                if ch != cur:
                    if cur is not None:
                        ranges.append((start / n, i / n, cur))
                    cur, start = ch, i
            if cur is not None:
                ranges.append((start / n, 1.0, cur))
            out[key] = (ranges, n)
            print(f"   [عربية] {key}: {len(ranges)} أبواب من أصل {n} حديثاً (القديمة)")
    old.close()
    return out


def map_chapters_ar(ranges_old, entries, sections, book_key):
    """مواءمة أبواب isnady مع العربية عبر كسور الحدود؛ ثم خريطة مسلم؛ ثم الإنجليزية."""
    mapping = {}
    matched, fallback = 0, []
    total = max(1, len(entries))
    for e in entries:
        s = str(e["s"])
        if s in mapping:
            continue
        frac = e["_idx"] / total
        hit = None
        for (a, b, ch) in ranges_old:
            if a - 0.05 <= frac < b + 0.05:
                hit = ch
                break
        en = sections.get(s, f"باب {s}")
        hit = hit or SPECIAL_CH.get((book_key, s))
        if not hit:
            hit = MUSLIM_CH.get(en.strip(), en)
            if hit == en:
                fallback.append(f"{book_key}[{s}]: {en}")
        if hit != en:
            matched += 1
        mapping[s] = hit
    if fallback:
        print(f"   ⚠ عناوين بلا عربية ({len(fallback)}): {fallback[:8]}")
    return mapping, matched


def main():
    if len(sys.argv) not in (4, 5):
        print(__doc__)
        sys.exit(2)
    data_dir, noor_dir, out_path = map(os.path.abspath, sys.argv[1:4])
    fixtures_path = (
        os.path.abspath(sys.argv[4]) if len(sys.argv) == 5 else None
    )
    os.makedirs(os.path.dirname(out_path), exist_ok=True)

    # **مواءمة الأبواب تُقرأ قبل مسّ الملف الهدف** (قد يكونا الملف نفسه)
    print("== [أ] مواءمة الأبواب العربية من القاعدة الحالية ==")
    old_ranges = db_chapter_ranges(noor_dir)

    if os.path.exists(out_path):
        os.remove(out_path)

    conn = sqlite3.connect(out_path)
    c = conn.cursor()
    c.executescript("""
    CREATE TABLE hadith_books(
        book_key TEXT NOT NULL PRIMARY KEY,
        name_ar TEXT NOT NULL,
        author_ar TEXT NOT NULL,
        display_order INTEGER NOT NULL,
        license TEXT NOT NULL,
        cover_color INTEGER NOT NULL
    );
    -- ملاحظة Room: id بلا AUTOINCREMENT وبصيغة (NOT NULL PRIMARY KEY)
    -- كي يطابق ما يتوقعه Room من كيان @PrimaryKey(val id: Long) — فتح
    -- القاعدة يفشل على validateSchema لو اختلفت notnull أو أُضيف FK غير معلن
    CREATE TABLE hadiths(
        id INTEGER NOT NULL PRIMARY KEY,
        book_key TEXT NOT NULL,
        hadith_number TEXT NOT NULL,
        text_ar TEXT NOT NULL,
        text_normalized TEXT NOT NULL,
        chapter TEXT,
        narrator TEXT,
        grade TEXT,
        muhaddith TEXT,
        comment TEXT,
        book_name TEXT NOT NULL,
        source_id TEXT NOT NULL,
        UNIQUE(book_key, hadith_number, source_id)
    );
    CREATE INDEX idx_hadiths_book ON hadiths(book_key);
    CREATE INDEX idx_hadiths_book_number ON hadiths(book_key, hadith_number);
    CREATE INDEX idx_hadiths_grade ON hadiths(grade);
    CREATE INDEX idx_hadiths_narrator ON hadiths(narrator);
    CREATE VIRTUAL TABLE fts_hadiths USING fts5(
        text_normalized, narrator, grade, chapter, book_name, book_key,
        hadith_number, content='hadiths', content_rowid='id', tokenize='unicode61'
    );
    CREATE TRIGGER fts_ai AFTER INSERT ON hadiths BEGIN
        INSERT INTO fts_hadiths(rowid, text_normalized, narrator, grade, chapter,
            book_name, book_key, hadith_number)
        VALUES (new.id, new.text_normalized, new.narrator, new.grade, new.chapter,
            new.book_name, new.book_key, new.hadith_number);
    END;
    CREATE TRIGGER fts_ad AFTER DELETE ON hadiths BEGIN
        INSERT INTO fts_hadiths(fts_hadiths, rowid, text_normalized, narrator,
            grade, chapter, book_name, book_key, hadith_number)
        VALUES ('delete', old.id, old.text_normalized, old.narrator, old.grade,
            old.chapter, old.book_name, old.book_key, old.hadith_number);
    END;
    CREATE TRIGGER fts_au AFTER UPDATE ON hadiths BEGIN
        INSERT INTO fts_hadiths(fts_hadiths, rowid, text_normalized, narrator,
            grade, chapter, book_name, book_key, hadith_number)
        VALUES ('delete', old.id, old.text_normalized, old.narrator, old.grade,
            old.chapter, old.book_name, old.book_key, old.hadith_number);
        INSERT INTO fts_hadiths(rowid, text_normalized, narrator, grade, chapter,
            book_name, book_key, hadith_number)
        VALUES (new.id, new.text_normalized, new.narrator, new.grade, new.chapter,
            new.book_name, new.book_key, new.hadith_number);
    END;
    """)

    # ألوان الأغلفة — **اللوحة الدافئة الجديدة** (توجيه المالك 2026-12-25:
    # «دافئة وأنيقة بروح إسلامية — تدرجات ناعمة وأفتح ولمسة ذهبية وتباين
    # مريح») — بذرة اللون للبطاقة المرسومة بالكود في HadithScreen
    COLORS = {"bukhari": 0xFF2F6D5A, "muslim": 0xFF2F5D7C, "tirmidhi": 0xFF8A6430,
              "abudawud": 0xFF5C4A80, "nasai": 0xFF8C4A5A}

    stats = {}
    fixtures = []
    for key, name, order, slug, author in BOOKS:
        folder = os.path.join(data_dir, "hadith", "sunni", slug)
        b = load(os.path.join(folder, "book.json"))
        ara = load(os.path.join(folder, "ara.json"))
        lic = b.get("license", "")
        if lic.lower() != "unlicense":
            print(f"!! ترخيص {key} غير متوقع: {lic!r} — توقف بأمر المالك")
            sys.exit(3)
        sections = {str(k): v for k, v in (ara.get("sections") or {}).items()}
        texts = {str(k): v for k, v in ara["texts"].items()}
        entries = b["hadiths"]

        # **الترتيب الرقمي الصارم** (أول رقمٍ في الرقم، ثم sort، ثم النص)
        entries_sorted = sorted(
            entries,
            key=lambda e: (num_key(e.get("n", "")), float(e.get("sort", 0.0)),
                           str(e.get("n", ""))),
        )
        for i, e in enumerate(entries_sorted):
            e["_idx"] = i

        ranges_old = old_ranges.get(key, ([], 0))[0]
        ch_map, matched = map_chapters_ar(ranges_old, entries_sorted, sections, key)
        print(f"== [ب] {key}: أقسام={len(sections)} — عناوين عربية موائمة={matched}")
        # عينات عقود التطبيع موزعة بالتساوي عبر نصوص الكتاب نفسه
        book_texts = [str(texts.get(str(e["n"])) or "") for e in entries_sorted]
        fixtures.extend(collect_fixtures([t for t in book_texts if t], [0]))

        c.execute("INSERT INTO hadith_books VALUES (?,?,?,?,?,?)",
                  (key, name, author, order, lic, COLORS[key]))

        # **صفر حذف**: كل مدخلٍ له نصٌّ عربي يُدرَج — المكرر الرقمي يُلاحَق
        # source_id بترتيب المدخل ولا يُفقد (اختلاف السند = حديث مستقل)
        rows, skip_no_text, grades_count = 0, 0, 0
        for e in entries_sorted:
            nnum = str(e["n"])
            text = texts.get(nnum)
            if not text or not str(text).strip():
                skip_no_text += 1
                continue
            grades = e.get("grades") or []
            grade_primary, grader_primary, comment = None, None, None
            if grades:
                grades_count += 1
                pick_g = next((g for g in grades if "albani" in g[0].lower()), grades[0])
                grader_primary = grader_ar(pick_g[0])
                grade_primary = grade_ar(pick_g[1])
                comment = "؛ ".join(f"{grader_ar(g[0])}: {grade_ar(g[1])}" for g in grades)
            chapter = ch_map.get(str(e["s"]))
            inserted = False
            for attempt in range(4):
                suffix = "" if attempt == 0 else f":{attempt}"
                try:
                    c.execute(
                        "INSERT INTO hadiths(book_key, hadith_number, text_ar, "
                        "text_normalized, chapter, narrator, grade, muhaddith, comment, "
                        "book_name, source_id) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                        (key, nnum, text, norm_text(text), chapter or None, None,
                         grade_primary, grader_primary, comment, name,
                         f"isnady:{slug}:{nnum}{suffix}"))
                    rows += 1
                    inserted = True
                    break
                except sqlite3.IntegrityError:
                    continue  # نفس (الرقم+المصدر) موجود — لاحقٍ بلاحقة أدقّ
            if not inserted:
                print(f"   ⚠ تعذر إدراج {key}#{nnum} بأربع لاحقات — تخطٍّ إجباري")
        conn.commit()
        stats[key] = {"rows": rows, "no_text": skip_no_text,
                      "with_grades": grades_count, "sections": len(sections)}
        print(f"== [ج] {key}: أدرج {rows} | بلا نصٍّ في المصدر={skip_no_text} | بدرجات={grades_count}")

    total = c.execute("SELECT COUNT(*) FROM hadiths").fetchone()[0]
    fts_n = c.execute("SELECT COUNT(*) FROM fts_hadiths").fetchone()[0]
    m = norm_text("الصلاة")
    sample = c.execute(
        "SELECT h.book_key, h.hadith_number, substr(h.text_ar,1,40) FROM fts_hadiths f "
        "JOIN hadiths h ON h.id=f.rowid WHERE fts_hadiths MATCH ? LIMIT 2",
        (m + "*",)).fetchall()
    ar_ch = c.execute(
        "SELECT COUNT(*) FROM hadiths WHERE chapter GLOB '*[\u0621-\u064a]*'").fetchone()[0]
    # نسخة القاعدة — Room @Database(version=8) يطابقها والاختبار يفحصها
    c.execute("PRAGMA user_version=8")
    print(f"== [د] المجموع={total} | FTS={fts_n} | أبواب عربية={ar_ch} | عينة بحث={sample}")
    print(f"== [د] عينة درجات: {c.execute('SELECT book_key, hadith_number, grade, muhaddith, comment FROM hadiths WHERE grade IS NOT NULL LIMIT 3').fetchall()}")

    conn.execute("PRAGMA optimize")
    conn.commit()
    conn.close()
    # **VACUUM** — ضغط الملف بعد كل الإدراجات (توجيه المالك 2026-12-25)
    vac = sqlite3.connect(out_path)
    vac.execute("VACUUM")
    vac.commit()
    vac.close()
    sz = os.path.getsize(out_path)
    print(f"== [ه] الحجم: {sz / 1_048_576:.1f} MB")

    # **الشحن المضغوط gz** (توجيه المالك 2026-12-25: «الزيادة ~80MB غير
    # مقبولة»): الأصل يُشحن hadiths.db.gz في الـassets ويُفك عند النسخ
    # الأول في التطبيق (HadithDatabase.ensureFreshCopy بGZIPInputStream)
    # — كي لا يخزن aapt القاعدة الخام ٧٨MB غير مضغوطة داخل الـAPK
    import gzip
    gz_path = os.path.splitext(out_path)[0] + ".db.gz"
    with open(out_path, "rb") as f_in, gzip.open(gz_path, "wb", compresslevel=9) as f_out:
        while True:
            chunk = f_in.read(1 << 20)
            if not chunk:
                break
            f_out.write(chunk)
    gz_sz = os.path.getsize(gz_path)
    print(f"== [ه] المضغوط: {gz_path} = {gz_sz / 1_048_576:.1f} MB "
          f"(التوفير {(1 - gz_sz / sz) * 100:.0f}%)")
    # القاعدة الخام تُحذف من الـassets إن كانت هناك — الأصل الشاغل هو .gz
    if os.path.abspath(gz_path).startswith(os.path.abspath(out_path)[: len(out_path) - len(os.path.basename(out_path))]):
        os.remove(out_path)
        print("== [ه] الخام أُزيل من الـassets — الأصل الشاغل hadiths.db.gz")

    summary = {"db": out_path, "gz": gz_path, "size": sz, "gz_size": gz_sz,
               "total": total, "books": stats,
               "arabic_chapters": ar_ch, "search_sample": [list(r) for r in sample]}
    # الملخص خارج الـassets كي لا يدخل الـAPK — بجوار السكريبت نفسه
    summary_path = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                "hadith_build_summary.json")
    with open(summary_path, "w", encoding="utf-8") as f:
        json.dump(summary, f, ensure_ascii=False, indent=2)
    print(f"== [ه] الملخص: {summary_path}")
    if fixtures_path:
        fixtures.extend({"raw": r, "expected": norm_text(r)} for r in MANUAL_FIXTURES)
        with open(fixtures_path, "w", encoding="utf-8") as f:
            json.dump(fixtures, f, ensure_ascii=False, indent=1)
        print(f"== [و] fixtures: {len(fixtures)} زوجاً → {fixtures_path}")
        kt_path = os.path.join(os.path.dirname(fixtures_path), "..", "kotlin", "com",
                               "sawan4art", "noor", "HadithNormalizationFixtures.kt")
        write_kotlin_fixtures(fixtures, os.path.normpath(kt_path))
        print(f"== [و] HadithNormalizationFixtures.kt جُدِّد من نفس العقود")


if __name__ == "__main__":
    main()
