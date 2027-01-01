#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""بناء قاعدة الأحاديث (v9 — إصلاح الترقيم والأبواب والاستيراد الكامل) من isnady-data.

المصادر:
  1) isnady-data hadith/sunni/<slug>/{book.json, ara.json} — مصدر الصفوف الرسمي
     (ترخيص Unlicense لكل كتاب — يُفحص قبل البناء ويوقف بأي انحراف).
  2) fawazahmed0/hadith-api ara-*.min.json — سدّ نصوصٍ بالرقم المطابق.
  3) CheeseWithSauce/HadithsJSONFormat (كشط sunnah.com) — سدّ المقدمة لمسلم
     (introduction.json Narrations 1..91) وعناوين الكتب العربية ومتناثراتٍ أخرى.
  4) sunnah.com صفحاتٍ مباشرة — آخر سدٍّ للأعداد الصحيحة (ومدىً مثل «5710-5712»).
  5) قاعدة التطبيق السابقة (v8) — لاستصال فصول الكتب الأربعة العربية وحفظ
     معرفات المفضلة (id يتبع الصف المطابق).

**جذور بلاغ المالك (2027-01-01) التي تعالجها النسخة التاسعة:**
  1. **صفوفٌ محذوفة**: v8 كانت تُسقط كل مدخلٍ بلا نصٍّ عربي في isnady
     (مسلم ٢٠٤ — أغلبها المقدمة ١..٩٢ فبدأ الكتاب برقم ٣، والبخاري ١٠،
     الترمذي ٧٤، أبو داود ٢، النسائي ٨٦) — الآن **صفر حذف لأي مدخلٍ له
     نصٌّ في أي مرآة**: سلسلة السد أعلاه تكمل الناقص، وما يبقى بلا نصٍّ
     في أي مصدرٍ يُدرَج بنصٍّ إرشاديٍّ صريحٍ (**بلا فهرسةٍ نصية**) فلا
     بطاقةً فارغة ولا صفًّا مفقوداً.
  2. **فجوات الترقيم**: أرقام isnady الرسمية تُحفَظ للكتب الأربعة، ومسلم
     تُضغَط ترقيته (المقدمة ١..٩١ من Narrations الرسمية ثم الإيمان ٩٢..٧٥٦٢)
     فيبدأ من ١ بلا أي فجوة — المدخلان البنيويان n=0 وn=1 في isnady (ليسا
     حديثَين: لا نصَّ لهما بأي لغةٍ ولا وجود لهما على sunnah.com) يُوقَفان
     توثيقاً.
  3. **الأبواب العشوائية**: مسلم كانت أبوابها من isnady s المبعثرة
     («المقدمة» ١٥٢٩ صفاً متناثرة!) — الآن أقسام مسلم من حدود sunnah.com
     الرسمية (section_details) بعناوينها العربية القياسية، وفصول الكتب
     الأربعة من القاعدة السابقة العربية بنفس نظام الترقيم — وجدول
     hadith_sections الجديد يخدم شاشة الأبواب بالترتيب الصحيح.

الاستخدام:
    python3 -I build_hadith_db.py <isnady-data-dir> <noor-repo-dir> <out.db> [fixtures.json]
    # متغيرات اختيارية: SUNNAH_DUMP_DIR (كشط CheeseWithSauce)،
    # FAWAZ_CACHE_DIR (كاش ara-*.min.json)، SUNNAH_CACHE_DIR (كاش صفحات sunnah.com)
"""

import gzip
import json
import os
import re
import sqlite3
import sys
import time
import unicodedata
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from difflib import SequenceMatcher

BOOKS = [
    ("bukhari", "صحيح البخاري", 1, "sahih_al_bukhari", "bukhari",
     "الإمام محمد بن إسماعيل البخاري",
     "الترقيم المعتمد لصحيح البخاري متصلٌ من ١ إلى ٧٥٦٣ — وهو ترقيم فتح الباري المعتمد في sunnah.com وقد يختلف الترقيم بين الطبعات المطبوعة"),
    ("muslim", "صحيح مسلم", 2, "sahih_muslim", "muslim",
     "الإمام مسلم بن الحجاج القشيري النيسابوري",
     "الترقيم هنا تسلسليٌّ معتمدٌ بترتيب الكتاب من ١ إلى ٧٥٦٢ كما في المصدر الرقمي (ترقيم sunnah.com الداخلي) وليس ترقيم عبد الباقي المطبوع — وقد يختلف الترقيم بين الطبعات والمصادر"),
    ("tirmidhi", "سنن الترمذي", 3, "jami_al_tirmidhi", "tirmidhi",
     "الإمام أبو عيسى محمد بن عيسى الترمذي",
     "الترقيم المعتمد على sunnah.com متصلٌ من ١ إلى ٣٩٥٦ وقد يختلف الترقيم بين الطبعات المطبوعة"),
    ("abudawud", "سنن أبي داود", 4, "sunan_abi_dawud", "abudawud",
     "الإمام سليمان بن الأشعث أبو داود السجستاني",
     "الترقيم المعتمد على sunnah.com متصلٌ من ١ إلى ٥٢٧٤ وقد يختلف الترقيم بين الطبعات المطبوعة"),
    ("nasai", "سنن النسائي", 5, "sunan_al_nasai", "nasai",
     "الإمام أبو عبد الرحمن أحمد بن شعيب النسائي",
     "الترقيم المعتمد على sunnah.com متصلٌ من ١ إلى ٥٧٥٨ وقد يختلف الترقيم بين الطبعات المطبوعة"),
]

# المدخلان البنيويان في isnady لمسلم — ليسا حديثَين (لا نصَّ بأي لغةٍ
# ولا وجود لهما على sunnah.com ولا في أي مرآة) — يُوقَفان توثيقاً فقط
MUSLIM_PHANTOM = {"0", "1"}
MUSLIM_SHIFT = 1  # رقم التطبيق = رقم isnady − MUSLIM_SHIFT (ضغط المقدمة من ١)

NUM_RE = re.compile(r"(\d+(?:\.\d+)?)")
DIACRITICS_RE = re.compile("[\u064b-\u065f\u0670\u0640\u06d6-\u06ed]")
WS_RE = re.compile(r"\s+")

# ===== عقد التطبيع — انعكاس حرفي لـ HadithSearch.normalize في Kotlin =====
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


GRADE_AR = {
    "sahih": "صحيح", "hasan": "حسن", "daif": "ضعيف", "da'if": "ضعيف",
    "sahih lighairihi": "صحيح لغيره", "hasan sahih": "حسن صحيح",
    "sahih - bukhari and muslim": "صحيح — البخاري ومسلم",
    "sahih muslim": "صحيح — مسلم", "sahih bukhari": "صحيح — البخاري",
    "hasan lighairihi": "حسن لغيره", "daif maqtu": "ضعيف مقطوع",
    "maqtu": "مقطوع", "marfu": "مرفوع", "mawquf": "موقوف", "qudsi": "قدسي",
}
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
MUSLIM_INTRO_AR = "المقدمة"

# نص إرشادي للصفوف التي تعذّر جلب نصّها من كل المصادر — **بلا فهرسةٍ
# نصية** (text_normalized فارغ فلا يظهر في البحث أبداً) وبعدّادٍ واضحٍ
NO_TEXT_AR = "لم يتوفر نصُّ هذا الحديث في المصدر المفتوح — سيُستكمل متى توفر من المصدر"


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


# ======================================================================
#  المصادر المساعدة — fawaz + كشط sunnah.com + صفحات sunnah.com المباشرة
# ======================================================================

FW_CACHE = os.environ.get("FAWAZ_CACHE_DIR", "/tmp/hadith_v9_fawaz")
PG_CACHE = os.environ.get("SUNNAH_CACHE_DIR", "/tmp/hadith_v9_sunnah")
DUMP_DIR = os.environ.get("SUNNAH_DUMP_DIR", "/tmp/sunnah-json")
UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/120 Safari/537.36"
ARABIC_RE = re.compile(r'class="arabic_hadith_full[^"]*"[^>]*>(.*?)</div>', re.S)
TAGS_RE = re.compile(r"<[^>]+>")


def fawaz_rows(edition):
    """إصدار fawaz كاملاً — قائمة (رقم نصي، نص) بترتيب المصدر."""
    os.makedirs(FW_CACHE, exist_ok=True)
    path = os.path.join(FW_CACHE, edition + ".min.json")
    if not os.path.exists(path):
        url = ("https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/"
               "editions/%s.min.json" % edition)
        with urllib.request.urlopen(url, timeout=180) as r, open(path, "wb") as f:
            f.write(r.read())
    d = load(path)
    return [(str(h.get("hadithnumber")), (h.get("text") or "").strip())
            for h in d["hadiths"]]


def sunnah_page(path):
    """نص صفحة sunnah.com — (نص عربي أو None) بكاشٍ محلي."""
    os.makedirs(PG_CACHE, exist_ok=True)
    safe = re.sub(r"[^A-Za-z0-9_.-]", "_", path)
    cache = os.path.join(PG_CACHE, safe + ".html")
    html = None
    if os.path.exists(cache):
        with open(cache, encoding="utf-8", errors="ignore") as f:
            html = f.read()
    else:
        for attempt in range(3):
            try:
                req = urllib.request.Request(
                    "https://sunnah.com/%s" % path, headers={"User-Agent": UA})
                with urllib.request.urlopen(req, timeout=30) as r:
                    html = r.read().decode("utf-8", "ignore")
                with open(cache, "w", encoding="utf-8") as f:
                    f.write(html)
                break
            except Exception:
                html = None
                time.sleep(1.0 * (attempt + 1))
    if not html:
        return None
    m = ARABIC_RE.search(html)
    if not m:
        return None
    text = TAGS_RE.sub("", m.group(1)).strip()
    return text or None


def sunnah_page_many(paths, workers=8):
    """جلب متوازٍ لصفحات sunnah.com — dict مسار ← نص أو None."""
    out = {}

    def one(p):
        return p, sunnah_page(p)

    with ThreadPoolExecutor(max_workers=workers) as pool:
        for p, res in pool.map(one, paths):
            out[p] = res
    return out


def dump_book_rows(collection):
    """صفوف كشط sunnah.com لجمعٍ ما — قائمة (عنوان الكتاب، نص، مرجع)
    **بترتيب الكتاب**: المقدمة (introduction.json) أولاً ثم الملفات المرقمة
    001..0NN — ترتيب الملفات الحرفي يضع المقدمة آخراً فتبدأ المحاذاة
    من بعد الإيمان وتضيع المقدمة كلها."""
    out = []
    base = os.path.join(DUMP_DIR, "Sunnah", collection)
    if not os.path.isdir(base):
        return out
    names = [n for n in os.listdir(base) if n.endswith(".json")]
    names.sort(key=lambda n: (0 if "introduction" in n else 1, n))
    for name in names:
        with open(os.path.join(base, name), encoding="utf-8-sig") as f:
            d = json.load(f)
        book = d[0].get("book", "") if d else ""
        for x in d:
            out.append((book, (x.get("arabic") or "").strip(),
                        x.get("reference", "")))
    return out


def dump_abq_number(ref):
    """رقم الطبعة/عبد الباقي من مرجع الكشط («Sahih al-Bukhari 5712» ← 5712)."""
    m = re.search(r"Reference\s*:\s*[^:]+?\s+([\d.]+)", str(ref))
    if not m:
        return None
    tok = m.group(1)
    fm = re.fullmatch(r"(\d+)(?:\.\d+)?", tok)
    return fm.group(1) if fm else None


# ======================================================================
#  فصول الكتب الأربعة من القاعدة السابقة (نفس نظام الترقيم) + المعرفات
# ======================================================================

def old_db_connection(noor_dir):
    """قاعدة التطبيق الحالية — خامٌ أو مضغوطة .data (v8).
    الخام قد يكون ملفاً صفراً عالِماً (شاغراً بفعل الشحن المضغوط) — يُتجاهَل."""
    path = os.path.join(noor_dir, "app/src/main/assets/databases/hadiths.db")
    if os.path.isfile(path) and os.path.getsize(path) > 0:
        return sqlite3.connect("file:%s?mode=ro" % path, uri=True)
    gz = os.path.join(noor_dir, "app/src/main/assets/databases/hadiths.data")
    if os.path.isfile(gz) and os.path.getsize(gz) > 0:
        os.makedirs(PG_CACHE, exist_ok=True)
        raw = os.path.join(PG_CACHE, "old_hadiths.db")
        with gzip.open(gz, "rb") as f_in, open(raw, "wb") as f_out:
            f_out.write(f_in.read())
        return sqlite3.connect("file:%s?mode=ro" % raw, uri=True)
    return None


def old_chapters_and_ids(noor_dir):
    """من القاعدة v8: (book_key ← عدد ← فصل، book_key ← (عدد|نص) ← معرف)"""
    conn = old_db_connection(noor_dir)
    if conn is None:
        print("   ⚠ لا قاعدةٍ حالية — فصول الكتب الأربعة تُبنى من الكشط والمعرفات جديدة")
        return {}, {}, 0
    tables = {r[0] for r in conn.execute(
        "SELECT name FROM sqlite_master WHERE type='table'")}
    ch_map, id_map, max_id = {}, {}, 0
    if "hadith_books" in tables:
        for bk, in conn.execute("SELECT book_key FROM hadith_books"):
            rows = conn.execute(
                "SELECT id, hadith_number, chapter, text_normalized FROM hadiths "
                "WHERE book_key=? ORDER BY CAST(hadith_number AS REAL), id", (bk,)).fetchall()
            by_num, ids = {}, {}
            for _id, num, ch, tx in rows:
                max_id = max(max_id, _id)
                by_num[str(num)] = (ch or "").strip()
                ids[str(num)] = _id
                if tx:
                    ids.setdefault("t:" + tx[:120], _id)
            ch_map[bk] = by_num
            id_map[bk] = ids
    elif "books" in tables:
        title_key = {
            "صحيح البخاري": "bukhari", "صحيح مسلم": "muslim",
            "سنن الترمذي": "tirmidhi", "جامع الترمذي": "tirmidhi",
            "سنن أبي داود": "abudawud", "سنن النسائي": "nasai",
        }
        for bid, title in conn.execute("SELECT id, title FROM books"):
            key = title_key.get(title.strip())
            if not key:
                continue
            rows = conn.execute(
                "SELECT id, numberInBook, chapter FROM hadiths WHERE bookId=? "
                "ORDER BY numberInBook+0, id", (bid,)).fetchall()
            by_num, ids = {}, {}
            for _id, num, ch in rows:
                max_id = max(max_id, _id)
                by_num[str(num)] = (ch or "").strip()
                ids[str(num)] = _id
            ch_map[key] = by_num
            id_map[key] = ids
    conn.close()
    for bk, by_num in ch_map.items():
        print(f"   [فصول القاعدة السابقة] {bk}: {len(by_num)} رقماً بعنوان عربي")
    return ch_map, id_map, max_id


# ======================================================================
#  أقسام مسلم الرسمية — حدود sunnah.com (section_details) بعناوين عربية
# ======================================================================

def muslim_sections(fawaz_meta):
    """أقسام مسلم: [(section_id, title_ar, first_fawaz, last_fawaz)]
    بحدود مستخلصة من آخر رقمٍ لكل قسمٍ (متزايدٌ مؤكد بالفحص) — فتكون
    الأقسام متصلة من المقدمة حتى آخر كتاب."""
    sd = fawaz_meta.get("section_details", {})
    en = fawaz_meta.get("sections", {})
    lasts = []
    for k, v in sd.items():
        try:
            lasts.append((int(k), float(v["hadithnumber_last"])))
        except Exception:
            continue
    lasts.sort(key=lambda kv: kv[1])
    if not lasts or lasts[-1][0] != 56:
        raise SystemExit("!! حدود أقسام مسلم غير مكتملة — توقف بلا تخمين")
    # الحدود الرسمية متصلة: القسم k = (last_{k-1}+1 .. last_k) — القسم 0 من 1
    bounds = []
    prev_last = 0.0
    for k, last in lasts:
        bounds.append((k, prev_last + 1.0, last))
        prev_last = last
    out = [(0, MUSLIM_INTRO_AR, 1.0, bounds[0][2])]
    for k, first, last in bounds[1:]:
        title_en = en.get(str(k), "").strip()
        title = MUSLIM_CH.get(title_en)
        if not title:
            raise SystemExit("!! باب مسلم %s بلا عنوان عربي قياسي: %r" % (k, title_en))
        out.append((k, title, first, last))
    return out


# ======================================================================
#  البناء
# ======================================================================

def main():
    if len(sys.argv) not in (4, 5):
        print(__doc__)
        sys.exit(2)
    data_dir, noor_dir, out_path = map(os.path.abspath, sys.argv[1:4])
    fixtures_path = os.path.abspath(sys.argv[4]) if len(sys.argv) == 5 else None
    os.makedirs(os.path.dirname(out_path), exist_ok=True)

    print("== [أ] القاعدة السابقة: فصول عربية ومعرفات المفضلة ==")
    old_ch, old_ids, max_old_id = old_chapters_and_ids(noor_dir)

    print("== [ب] المصادر المساعدة: fawaz + كشط sunnah.com ==")
    fawaz = {}
    for _key, _name, _order, slug, coll, _author, _note in BOOKS:
        fawaz[slug] = fawaz_rows("ara-" + coll)
        print(f"   fawaz {coll}: {len(fawaz[slug])} صفاً")
    dump = {}
    for _key, _name, _order, slug, coll, _author, _note in BOOKS:
        dump[coll] = dump_book_rows(coll)
        print(f"   dump {coll}: {len(dump[coll])} صفاً")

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
        cover_color INTEGER NOT NULL,
        numbering_note TEXT NOT NULL
    );
    -- ملاحظة Room: id بلا AUTOINCREMENT وبصيغة (NOT NULL PRIMARY KEY)
    -- كي يطابق ما يتوقعه Room من كيان @PrimaryKey(val id: Long)
    CREATE TABLE hadiths(
        id INTEGER NOT NULL PRIMARY KEY,
        book_key TEXT NOT NULL,
        hadith_number TEXT NOT NULL,
        text_ar TEXT NOT NULL,
        text_normalized TEXT NOT NULL,
        section_id INTEGER,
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
    CREATE INDEX idx_hadiths_book_section ON hadiths(book_key, section_id);
    CREATE INDEX idx_hadiths_grade ON hadiths(grade);
    CREATE INDEX idx_hadiths_narrator ON hadiths(narrator);
    CREATE TABLE hadith_sections(
        book_key TEXT NOT NULL,
        section_id INTEGER NOT NULL,
        title_ar TEXT NOT NULL,
        hadith_count INTEGER NOT NULL,
        number_from TEXT,
        number_to TEXT,
        PRIMARY KEY(book_key, section_id)
    );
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

    COLORS = {"bukhari": 0xFF2F6D5A, "muslim": 0xFF2F5D7C, "tirmidhi": 0xFF8A6430,
              "abudawud": 0xFF5C4A80, "nasai": 0xFF8C4A5A}

    stats = {}
    fixtures = []
    fixture_counter = [0]
    next_id = max_old_id + 1

    for key, name, order, slug, coll, author, note in BOOKS:
        folder = os.path.join(data_dir, "hadith", "sunni", slug)
        b = load(os.path.join(folder, "book.json"))
        ara = load(os.path.join(folder, "ara.json"))
        lic = b.get("license", "")
        if lic.lower() != "unlicense":
            print(f"!! ترخيص {key} غير متوقع: {lic!r} — توقف بأمر المالك")
            sys.exit(3)
        texts = {str(k): (v or "").strip() for k, v in ara["texts"].items()}
        entries = sorted(
            b["hadiths"],
            key=lambda e: (num_key(e.get("n", "")), float(e.get("sort", 0.0)),
                           str(e.get("n", ""))),
        )
        is_muslim = (key == "muslim")

        # ===== نظام الترقيم =====
        # مسلم: رقم التطبيق = رقم isnady − 1 (المقدمة ٢..٩٢ ← ١..٩١ والإيمان
        # ٩٣.. ← ٩٢..) فبدءٌ من ١ بلا فجوة؛ والهيكلان n=0 وn=1 يُوقَفان.
        # الكتب الأربعة: الأرقام كما هي في isnady حرفياً.
        def app_number(nnum):
            if is_muslim:
                if nnum in MUSLIM_PHANTOM:
                    return None
                return str(int(float(nnum)) - MUSLIM_SHIFT)
            return nnum

        # ===== سدّ النصوص من المرايا =====
        fw = {}
        for num, tx in fawaz[slug]:
            fw.setdefault(num, []).append(tx)
        dump_by_num = {}
        for _bk, tx, ref in dump[coll]:
            if not tx:
                continue
            n = dump_abq_number(ref)
            if n:
                dump_by_num.setdefault(n, []).append(tx)

        filled = {}
        unfilled = []
        for e in entries:
            nnum = str(e["n"])
            t = texts.get(nnum, "")
            if t.strip():
                filled[nnum] = ("isnady", t)
                continue
            # ١) fawaz بالرقم المطابق (الكسري مطابقٌ بالرقم النصي نفسه)
            cands = [x for x in fw.get(nnum, []) if x]
            if cands:
                filled[nnum] = ("fawaz", cands[0])
                continue
            # ٢) الكشط برقم الطبعة — **للكتب الأربعة فقط**: ترقيم مرجع الكشط
            # هو نفسه ترقيم isnady فيها؛ أما مسلم فيرقّم الكشط بترقيمٍ آخر
            # (عبد الباقي) فمطابقة الأرقام فيه تخطئ النصوص
            if coll != "muslim":
                cands = [x for x in dump_by_num.get(nnum.split(".")[0], []) if x]
                if cands and "." not in nnum:
                    filled[nnum] = ("dump", cands[0])
                    continue
            unfilled.append(e)

        # ٣) صفحات sunnah.com المباشرة — الكتب الأربعة (ترقيم الصفحة نفسه)،
        #    وعند الغياب مدىٌ مثل «5710-5712» يحمل نصَّ المدى كله
        if coll != "muslim" and unfilled:
            paths = []
            for e in unfilled:
                nnum = str(e["n"])
                if "." in nnum:
                    continue
                paths.append(f"{coll}:{nnum}")
            got = sunnah_page_many(paths) if paths else {}
            still = []
            for e in unfilled:
                nnum = str(e["n"])
                if "." in nnum:
                    still.append(e)
                    continue
                tx = got.get(f"{coll}:{nnum}")
                if tx:
                    filled[nnum] = ("sunnah-page", tx)
                else:
                    still.append(e)
            unfilled = still
            # مدىٌ من ثلاثة/خمسة أرقامٍ حول المفقود
            if unfilled:
                cand_paths = []
                for e in unfilled:
                    nnum = str(e["n"])
                    if "." in nnum:
                        continue
                    n = int(nnum)
                    for a2, b2 in ((n, n + 1), (n - 1, n), (n, n + 2),
                                   (n - 1, n + 1), (n - 2, n + 2),
                                   (n - 2, n + 1), (n - 1, n + 2),
                                   (n - 2, n), (n, n + 3)):
                        if a2 >= 1 and b2 >= a2:
                            cand_paths.append(f"{coll}:{a2}-{b2}")
                got = sunnah_page_many(sorted(set(cand_paths))) if cand_paths else {}
                still = []
                for e in unfilled:
                    nnum = str(e["n"])
                    if "." in nnum:
                        still.append(e)
                        continue
                    n = int(nnum)
                    hit = None
                    for a2, b2 in ((n, n + 1), (n - 1, n), (n, n + 2),
                                   (n - 1, n + 1), (n - 2, n + 2),
                                   (n - 2, n + 1), (n - 1, n + 2),
                                   (n - 2, n), (n, n + 3)):
                        if a2 >= 1 and b2 >= a2:
                            tx = got.get(f"{coll}:{a2}-{b2}")
                            if tx:
                                hit = tx
                                break
                    if hit:
                        filled[nnum] = ("sunnah-range", hit)
                    else:
                        still.append(e)
                unfilled = still
            # ٤) الروايات الموازية الكسرية (X.2) — نصُّها متنُ الأم X
            for e in unfilled[:]:
                nnum = str(e["n"])
                if "." in nnum:
                    parent = nnum.split(".")[0]
                    p = filled.get(parent)
                    if p:
                        filled[nnum] = ("parent-parallel", p[1])
                        unfilled.remove(e)

        # ٥) الكشط بالمطابقة الموضعية (المقدمة لمسلم ومتناثراتها): الصفوف
        #    المتبقية بلا نصٍّ تُلاقى صفوف الكشط غير المستعملة بمحاذاة
        #    النصوص المشتركة فيُسنَد لكل صفٍّ ناقصٍ الموافق له بالترتيب
        if unfilled:
            dump_norm = [norm_text(tx)[:120] for (_bk, tx, _ref) in dump[coll]]
            isn_rows = [(norm_text(texts.get(str(e["n"]), ""))[:120], str(e["n"]))
                        for e in entries if texts.get(str(e["n"]), "").strip()]
            sm = SequenceMatcher(None, [r[0] for r in isn_rows], dump_norm,
                                 autojunk=False)
            anchors_i, anchors_d = [], []
            used_dump = set()
            for blk in sm.get_matching_blocks():
                for off in range(blk.size):
                    anchors_i.append(isn_rows[blk.a + off][1])
                    anchors_d.append(blk.b + off)
                    used_dump.add(blk.b + off)
            pairs = sorted(zip(anchors_i, anchors_d),
                           key=lambda p: (num_key(p[0]), p[1]))
            ordered_pairs = sorted(pairs, key=lambda p: p[1])
            windows = []
            if ordered_pairs:
                # نافذة الرأس — الصفوف الناقصة قبل أول مرساة تأخذ صفوف الكشط
                # غير المستعملة قبلها (المقدمة: Narration 1 قبل مرساة ٢)
                first_n, first_j = ordered_pairs[0]
                head_missing = []
                for e in entries:
                    nnum = str(e["n"])
                    if nnum == first_n:
                        break
                    if nnum in MUSLIM_PHANTOM:
                        continue  # الهيكليان لا يُدرَجان فلا يستهلكا نصوصاً
                    if nnum not in filled:
                        head_missing.append(nnum)
                for nnum, j in zip(head_missing,
                                   [j for j in range(0, first_j) if j not in used_dump]):
                    tx = dump[coll][j][1]
                    if tx:
                        filled[nnum] = ("dump-head", tx)
                        used_dump.add(j)
            for (n_before, j_before), (n_after, j_after) in zip(
                    ordered_pairs, ordered_pairs[1:]):
                windows.append((n_before, n_after, range(j_before + 1, j_after)))
            if ordered_pairs:
                last_j = ordered_pairs[-1][1]
                windows.append((ordered_pairs[-1][0], None,
                                range(last_j + 1, len(dump[coll]))))
            for n_before, n_after, jrange in windows:
                gaps = [j for j in jrange if j not in used_dump]
                if not gaps:
                    continue
                between_missing = []
                seen = False
                for e in entries:
                    nnum = str(e["n"])
                    if nnum == n_before:
                        seen = True
                        continue
                    if n_after is not None and nnum == n_after:
                        break
                    if seen and nnum not in filled and nnum not in MUSLIM_PHANTOM:
                        between_missing.append(nnum)
                for nnum, j in zip(between_missing, gaps):
                    tx = dump[coll][j][1]
                    if tx:
                        filled[nnum] = ("dump-order", tx)
                        used_dump.add(j)

        fill_src = {}
        for nnum, (src, _t) in filled.items():
            fill_src[src] = fill_src.get(src, 0) + 1

        # ===== الأقسام =====
        sections = []
        sec_of = {}
        if is_muslim:
            fawaz_meta = load(os.path.join(FW_CACHE, "ara-muslim.min.json"))["metadata"]
            msecs = muslim_sections(fawaz_meta)
            # الأقسام بمساحة أرقام التطبيق: رقم التطبيق = رقم isnady − 1
            # والقسم صفر (المقدمة) يبدأ من ١ بعد إسقاط الهيكلين
            for sid, title, first, last in msecs:
                lo = max(1.0, first - MUSLIM_SHIFT)
                hi = last - MUSLIM_SHIFT
                sections.append((sid, title, lo, hi))
        else:
            # الكتب الأربعة: فصول عربية رسمية (لقطة v4 من sunnah.com بنظام
            # الترقيم نفسه — فصول v8 كانت معوجة بالمواءمة الذاتية) —
            # وما غاب يرث فصلَ سابقه، والترتيب بظهور العنوان أول مرة
            snap_path = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                     "hadith_chapters_v4.json")
            snap = load(snap_path) if os.path.isfile(snap_path) else {}
            by_num = snap.get(key) or old_ch.get(key, {})
            titles = []

            def chapter_for(nnum):
                if nnum in by_num and by_num[nnum]:
                    return by_num[nnum]
                return None

            cur_ch = None
            for e in entries:
                nnum = str(e["n"])
                ch = chapter_for(nnum) or cur_ch
                cur_ch = ch
                if ch and ch not in titles:
                    titles.append(ch)
                sec_of[nnum] = (ch or "", None)
            sections = [(i, t, None, None) for i, t in enumerate(titles)]
            title_ids = {t: i for i, t in enumerate(titles)}
            cur_ch = None
            for e in entries:
                nnum = str(e["n"])
                ch = chapter_for(nnum) or cur_ch
                cur_ch = ch
                sid = title_ids.get(ch, 0) if ch else 0
                sec_of[nnum] = (ch or "", sid)

        # ===== الإدراج — **صفر حذف لأي مدخلٍ له نصٌّ في أي مرآة** =====
        c.execute("INSERT INTO hadith_books VALUES (?,?,?,?,?,?,?)",
                  (key, name, author, order, lic, COLORS[key], note))

        rows_inserted, no_text_count, phantom_count = 0, 0, 0
        grades_count, reused_ids = 0, 0
        old_ids_book = old_ids.get(key, {})
        for e in entries:
            nnum = str(e["n"])
            app_num = app_number(nnum)
            if app_num is None:
                phantom_count += 1  # الهيكلان البنيويان — توثيق فقط
                continue
            src, text = filled.get(nnum, ("none", ""))
            if text and text.strip():
                text_ar = text.strip()
            else:
                text_ar = NO_TEXT_AR
                no_text_count += 1
            normalized = norm_text(text_ar) if text_ar != NO_TEXT_AR else ""
            grades = e.get("grades") or []
            grade_primary, grader_primary, comment = None, None, None
            if grades:
                grades_count += 1
                pick_g = next((g for g in grades if "albani" in g[0].lower()), grades[0])
                grader_primary = grader_ar(pick_g[0])
                grade_primary = grade_ar(pick_g[1])
                comment = "؛ ".join(f"{grader_ar(g[0])}: {grade_ar(g[1])}" for g in grades)
            if src == "parent-parallel":
                note_p = "(رواية موازية — النص من متن الحديث الأم)"
                comment = (comment + "؛ " + note_p) if comment else note_p
            # القسم
            if is_muslim:
                val = float(re.match(r"(\d+)", nnum).group(1)) - MUSLIM_SHIFT
                sec_id, sec_ch = 0, MUSLIM_INTRO_AR
                for sid, title, lo, hi in sections:
                    if lo <= val <= hi:
                        sec_id, sec_ch = sid, title
                        break
            else:
                sec_ch, sec_id = sec_of.get(nnum, ("", 0))
            # معرف مفضلة مستقر — بالرقم القديم (مسلم بإزاحة +1) وبالنص المطبَّع
            old_key_num = str(int(app_num) + 1) if is_muslim else app_num
            rid = old_ids_book.get(old_key_num)
            if rid is None and normalized:
                rid = old_ids_book.get("t:" + normalized[:120])
            if rid is None:
                rid = next_id
                next_id += 1
            else:
                reused_ids += 1
            try:
                c.execute(
                    "INSERT INTO hadiths(id, book_key, hadith_number, text_ar, "
                    "text_normalized, section_id, chapter, narrator, grade, "
                    "muhaddith, comment, book_name, source_id) "
                    "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    (rid, key, app_num, text_ar, normalized, sec_id, sec_ch or None,
                     None, grade_primary, grader_primary, comment, name,
                     f"isnady:{slug}:{nnum}"),
                )
                rows_inserted += 1
            except sqlite3.IntegrityError:
                # نفس المعرف مستعمل من صفٍّ آخر (تقاطع قديم) — معرفٌ جديد
                rid = next_id
                next_id += 1
                c.execute(
                    "INSERT INTO hadiths(id, book_key, hadith_number, text_ar, "
                    "text_normalized, section_id, chapter, narrator, grade, "
                    "muhaddith, comment, book_name, source_id) "
                    "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    (rid, key, app_num, text_ar, normalized, sec_id, sec_ch or None,
                     None, grade_primary, grader_primary, comment, name,
                     f"isnady:{slug}:{nnum}:2"),
                )
                rows_inserted += 1
        conn.commit()

        # ===== جدول الأقسام بأعدادها ومداياتها =====
        for sid, title, _lo, _hi in sections:
            n_first = c.execute(
                "SELECT hadith_number FROM hadiths WHERE book_key=? AND section_id=? "
                "ORDER BY CAST(hadith_number AS REAL) LIMIT 1", (key, sid)).fetchone()
            n_last = c.execute(
                "SELECT hadith_number FROM hadiths WHERE book_key=? AND section_id=? "
                "ORDER BY CAST(hadith_number AS REAL) DESC LIMIT 1", (key, sid)).fetchone()
            cnt = c.execute(
                "SELECT COUNT(*) FROM hadiths WHERE book_key=? AND section_id=?",
                (key, sid)).fetchone()[0]
            if cnt:
                c.execute("INSERT INTO hadith_sections VALUES (?,?,?,?,?,?)",
                          (key, sid, title, cnt,
                           n_first[0] if n_first else None,
                           n_last[0] if n_last else None))
        conn.commit()

        stats[key] = {
            "rows": rows_inserted, "no_text": no_text_count,
            "phantom": phantom_count, "with_grades": grades_count,
            "sections": len(sections), "fills": fill_src,
            "reused_ids": reused_ids,
        }
        print(f"== [ج] {key}: أدرج {rows_inserted} | بلا نصٍّ نهائياً={no_text_count} "
              f"| هيكليان={phantom_count} | بدرجات={grades_count} "
              f"| أقسام={len(sections)} | معرفات محفوظة={reused_ids}")
        print(f"      مصادر السد: {fill_src}")

        # عينات عقود التطبيع من نصوص الكتاب نفسه
        book_texts = [filled[str(e["n"])][1] for e in entries
                      if str(e["n"]) in filled and filled[str(e["n"])][1].strip()]
        fixtures.extend(collect_fixtures(book_texts, fixture_counter))

    total = c.execute("SELECT COUNT(*) FROM hadiths").fetchone()[0]
    fts_n = c.execute("SELECT COUNT(*) FROM fts_hadiths").fetchone()[0]
    m = norm_text("الصلاة")
    sample = c.execute(
        "SELECT h.book_key, h.hadith_number, substr(h.text_ar,1,40) FROM fts_hadiths f "
        "JOIN hadiths h ON h.id=f.rowid WHERE fts_hadiths MATCH ? LIMIT 2",
        (m + "*",)).fetchall()
    ar_ch = c.execute(
        "SELECT COUNT(*) FROM hadiths WHERE chapter GLOB '*[\u0621-\u064a]*'").fetchone()[0]
    # **تحقق الفجوات** — صفر فجوة في الترقيم الصحيح لكل كتاب
    print("== [د] فحص الفجوات الرقمية ==")
    gap_report = {}
    for key, _n, _o, _slug, _c2, _a, _note in BOOKS:
        nums = sorted({int(float(r[0])) for r in c.execute(
            "SELECT hadith_number FROM hadiths WHERE book_key=? "
            "AND hadith_number NOT LIKE '%.%'", (key,))})
        missing = []
        if nums:
            expect = set(range(nums[0], nums[-1] + 1))
            missing = sorted(expect - set(nums))
        gap_report[key] = {"from": nums[0] if nums else None,
                           "to": nums[-1] if nums else None,
                           "missing": missing}
        print(f"   {key}: {nums[0]}..{nums[-1]} فجوات={len(missing)} {missing[:10]}")
    c.execute("PRAGMA user_version=9")
    print(f"== [د] المجموع={total} | FTS={fts_n} | أبواب عربية={ar_ch} | عينة بحث={sample}")
    print(f"== [د] عينة درجات: {c.execute('SELECT book_key, hadith_number, grade, muhaddith, comment FROM hadiths WHERE grade IS NOT NULL LIMIT 3').fetchall()}")

    conn.execute("PRAGMA optimize")
    conn.commit()
    conn.close()
    vac = sqlite3.connect(out_path)
    vac.execute("VACUUM")
    vac.commit()
    vac.close()
    sz = os.path.getsize(out_path)
    print(f"== [ه] الحجم: {sz / 1_048_576:.1f} MB")

    # **الشحن المضغوط gz** — الأصل يُشحن hadiths.data ويُفك عند النسخ الأول
    gz_path = os.path.splitext(out_path)[0] + ".data"
    with open(out_path, "rb") as f_in, gzip.open(gz_path, "wb", compresslevel=9) as f_out:
        while True:
            chunk = f_in.read(1 << 20)
            if not chunk:
                break
            f_out.write(chunk)
    gz_sz = os.path.getsize(gz_path)
    print(f"== [ه] المضغوط: {gz_path} = {gz_sz / 1_048_576:.1f} MB "
          f"(التوفير {(1 - gz_sz / sz) * 100:.0f}%)")
    os.remove(out_path)
    print("== [ه] الخام أُزيل — الأصل الشاغل hadiths.data")

    summary = {"db": out_path, "gz": gz_path, "size": sz, "gz_size": gz_sz,
               "total": total, "books": stats, "gaps": gap_report,
               "arabic_chapters": ar_ch, "search_sample": [list(r) for r in sample]}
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
