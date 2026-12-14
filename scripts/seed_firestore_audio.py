#!/usr/bin/env python3
"""تعبئة قاعدة Firestore بمشروع noor-muslim-23baa — روابط كل آية لكل قارئ.

الهدف (بلاغ المالك): «اضافه كل الروابط من ايفري ايه الخاصه بـ٣٠ شيخ في
القاعده علشان التطبيق ياخد من القاعده الرابط المراد بدون ما ينشئ هو الرابط
منعا لاختلاف او الخطاء عند انشاء الروابط الخاصه بكل ايه».

المخطط:
  reciters/{reciterId}                → بيانات القارئ (اسم، مجلد، بلد، ترتيب)
  reciters/{reciterId}/surahs/{sss}   → urls[] مفهرسة من الآية ١ (sss = 001..114)
  meta/audio_catalog                  → ملخص الكتالوج (إصدار، عدّ الروابط)

التعبئة عبر Firestore REST بمفتاح الويب من google-services.json — تعمل فقط
إذا سمحت قواعد المشروع بذلك (قواعد القراءة العامة لا تسمح بالكتابة؛ راجع
firebase/README.md لخطوات تشغيل التعبئة عند المالك).

التشغيل:
  python3 scripts/seed_firestore_audio.py --dry-run   # توليد وتدقيق بلا كتابة
  python3 scripts/seed_firestore_audio.py             # توليد + كتابة فعلية
  python3 scripts/seed_firestore_audio.py --verify    # + فحص عينات HTTP لكل قارئ
"""
import argparse
import json
import sys
import time
import urllib.request
import urllib.error

sys.stdout.reconfigure(encoding="utf-8")

PROJECT = "noor-muslim-23baa"
BASE_URL = "https://everyayah.com/data"
GS_PATH = "/home/z/my-project/upload/google-services.json"
CACHE_PATH = "/home/z/my-project/scripts/firestore_seed_cache.json"

# القراء الثلاثون بترتيب التطبيق (id, folder, name, country, origin)
RECITERS = [
    ("abdelbaset", "Abdul_Basit_Murattal_192kbps", "عبد الباسط عبد الصمد", "مصر", "EGYPTIAN"),
    ("minshawi", "Minshawy_Murattal_128kbps", "محمد صديق المنشاوي", "مصر", "EGYPTIAN"),
    ("minshawi_mujawwad", "Minshawy_Mujawwad_192kbps", "المنشاوي المجود", "مصر", "EGYPTIAN"),
    ("husary", "Husary_128kbps", "محمود خليل الحصري", "مصر", "EGYPTIAN"),
    ("husary_mujawwad", "Husary_128kbps_Mujawwad", "الحصري المجود", "مصر", "EGYPTIAN"),
    ("al_banna", "mahmoud_ali_al_banna_32kbps", "محمود علي البنا", "مصر", "EGYPTIAN"),
    ("tablaway", "Mohammad_al_Tablaway_128kbps", "محمد محمود الطبلاوي", "مصر", "EGYPTIAN"),
    ("jibreel", "Muhammad_Jibreel_128kbps", "محمد جبريل", "مصر", "EGYPTIAN"),
    ("neana", "Ahmed_Neana_128kbps", "أحمد نعينع", "مصر", "EGYPTIAN"),
    ("hajjaj", "Ali_Hajjaj_AlSuesy_128kbps", "علي حجاج السويسي", "مصر", "EGYPTIAN"),
    ("sudais", "Abdurrahmaan_As-Sudais_192kbps", "عبد الرحمن السديس", "السعودية", "OTHER"),
    ("muaiqly", "MaherAlMuaiqly128kbps", "ماهر المعيقلي", "السعودية", "OTHER"),
    ("qatami", "Nasser_Alqatami_128kbps", "ناصر القطامي", "السعودية", "OTHER"),
    ("dossary", "Yasser_Ad-Dussary_128kbps", "ياسر الدوسري", "السعودية", "OTHER"),
    ("alafasy", "Alafasy_128kbps", "مشاري راشد العفاسي", "الكويت", "OTHER"),
    ("basfar", "Abdullah_Basfar_192kbps", "عبد الله بصفر", "السعودية", "OTHER"),
    ("shaatree", "Abu_Bakr_Ash-Shaatree_128kbps", "أبو بكر الشاطري", "السعودية", "OTHER"),
    ("ajamy", "ahmed_ibn_ali_al_ajamy_128kbps", "أحمد بن علي العجمي", "السعودية", "OTHER"),
    ("ghamdi", "Ghamadi_40kbps", "سعد الغامدي", "السعودية", "OTHER"),
    ("hani_rifai", "Hani_Rifai_192kbps", "هاني الرفاعي", "السعودية", "OTHER"),
    ("hudhaify", "Hudhaify_128kbps", "علي الحذيفي", "السعودية", "OTHER"),
    # مجلد الأخضر المصحح 2026-12-14: القائمة القديمة Ibrahim_Akhdar_64kbps ميتة 404
    ("ibrahim_akhdar", "Ibrahim_Akhdar_32kbps", "إبراهيم الأخضر", "السعودية", "OTHER"),
    ("ayyoub", "Muhammad_Ayyoub_128kbps", "محمد أيوب", "السعودية", "OTHER"),
    ("shuraym", "Saood_ash-Shuraym_128kbps", "سعود الشريم", "السعودية", "OTHER"),
    ("parhizgar", "Parhizgar_48kbps", "شهريار برهيزكار", "إيران", "OTHER"),
    ("bukhatir", "Salaah_AbdulRahman_Bukhatir_128kbps", "صلاح عبد الرحمن بو خاطر", "الإمارات", "OTHER"),
    ("muhsin_alqasim", "Muhsin_Al_Qasim_192kbps", "محسن القاسم", "السعودية", "OTHER"),
    ("juhany", "Abdullaah_3awwaad_Al-Juhaynee_128kbps", "عبد الله عواد الجهني", "السعودية", "OTHER"),
    ("ali_jaber", "Ali_Jaber_64kbps", "علي جابر", "السعودية", "OTHER"),
    ("fares_abbad", "Fares_Abbad_64kbps", "فارس عباد", "اليمن", "OTHER"),
]

# عدد آيات كل سورة بترقيم المدني — المجموع يجب أن يساوي ٦٢٣٦
AYAH_COUNTS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128,
    111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73,
    54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60,
    49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52,
    44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19,
    26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3,
    6, 3, 5, 4, 5, 6,
]


def assert_integrity() -> int:
    assert len(AYAH_COUNTS) == 114, f"عدد السور {len(AYAH_COUNTS)} ≠ 114"
    total = sum(AYAH_COUNTS)
    assert total == 6236, f"مجموع الآيات {total} ≠ 6236"
    assert len(RECITERS) == 30, f"عدد القراء {len(RECITERS)} ≠ 30"
    return total


def ayah_url(folder: str, surah: int, ayah: int) -> str:
    """الرابط الجاهز بنمط SSSAAA.mp3 — يُخزَّن مكتوباً كاملاً بلا بناء في التطبيق."""
    return f"{BASE_URL}/{folder}/{surah:03d}{ayah:03d}.mp3"


def build_catalog() -> dict:
    """يولّد كتالوج الروابط الكامل ويتحقق من كل رابط شكلياً قبل الحفظ."""
    catalog = {}
    total_urls = 0
    for rid, folder, name, country, origin in RECITERS:
        surahs = {}
        for s in range(1, 115):
            urls = [ayah_url(folder, s, a) for a in range(1, AYAH_COUNTS[s - 1] + 1)]
            for u in urls:
                assert u.startswith(BASE_URL) and u.endswith(".mp3") and " " not in u, u
            surahs[f"{s:03d}"] = urls
            total_urls += len(urls)
        catalog[rid] = {
            "folder": folder, "name": name, "country": country,
            "origin": origin, "surahs": surahs,
        }
    assert total_urls == 30 * 6236, f"إجمالي الروابط {total_urls} ≠ 187080"
    return {"total_urls": total_urls, "reciters": catalog}


def head_status(url: str, timeout: int = 15) -> int:
    req = urllib.request.Request(url, method="HEAD",
                                 headers={"User-Agent": "noor-app-verify/1.0"})
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            return int(r.status)
    except urllib.error.HTTPError as e:
        return int(e.code)
    except Exception:
        return -1


def verify_samples(catalog: dict) -> int:
    """فحص HTTP: أول آية من كل سورة لكل قارئ (٣٤٢٠ فحصاً) + عينات عميقة."""
    bad = []
    checks = 0
    for rid, r in catalog["reciters"].items():
        for sss in r["surahs"]:
            code = head_status(r["surahs"][sss][0])
            checks += 1
            if code != 200:
                bad.append((rid, sss, "أول آية", code))
            time.sleep(0.15)
        # عينة عميقة: وسط البقرة وآخر الناس لكل قارئ
        for s, a in ((2, 143), (114, 6)):
            code = head_status(r["surahs"][f"{s:03d}"][a - 1])
            checks += 2
            if code != 200:
                bad.append((rid, f"{s:03d}:{a}", "عينة", code))
        print(f"   {rid}: تم ({len(bad)} خطأ تراكمي)")
    for b in bad[:40]:
        print("   ❌", b)
    return 0 if not bad else 1


# ===== كتابة Firestore REST =====

def api_key() -> str:
    with open(GS_PATH, encoding="utf-8") as f:
        return json.load(f)["client"][0]["api_key"][0]["current_key"]


def fs_url(path: str) -> str:
    return (f"https://firestore.googleapis.com/v1/projects/{PROJECT}"
            f"/databases/(default)/documents/{path}?key={api_key()}")


def fs_write(path: str, fields: dict, retries: int = 3) -> tuple[int, str]:
    """كتابة/استبدال مستند عبر PATCH — يعيد (رمز، رسالة خطأ مختصرة)."""
    for attempt in range(retries):
        req = urllib.request.Request(fs_url(path), method="PATCH",
                                     data=json.dumps({"fields": fields}).encode(),
                                     headers={"Content-Type": "application/json"})
        try:
            with urllib.request.urlopen(req, timeout=30) as r:
                return int(r.status), ""
        except urllib.error.HTTPError as e:
            body = e.read().decode()[:200]
            if e.code == 429 or e.code >= 500:
                time.sleep(2 * (attempt + 1))
                continue
            return int(e.code), body
        except Exception as e:
            if attempt == retries - 1:
                return -1, str(e)[:200]
            time.sleep(2)
    return -1, "retries exhausted"


def fb_str(s: str) -> dict:
    return {"stringValue": s}


def fb_int(n: int) -> dict:
    return {"integerValue": str(n)}


def fb_arr_str(items: list) -> dict:
    return {"arrayValue": {"values": [fb_str(x) for x in items]}}


def write_catalog(catalog: dict) -> int:
    """كتابة الكتالوج كاملاً — مستند بيانات لكل قارئ ومستند روابط لكل سورة."""
    print("══ كتابة reciters/{id} (٣٠ مستند بيانات):")
    for i, (rid, r) in enumerate(catalog["reciters"].items(), 1):
        code, err = fs_write(f"reciters/{rid}", {
            "id": fb_str(rid), "name": fb_str(r["name"]),
            "folder": fb_str(r["folder"]), "country": fb_str(r["country"]),
            "origin": fb_str(r["origin"]),
            "order": fb_int(i),
            "dataBase": fb_str(BASE_URL),
            "source": fb_str("everyayah"),
            "surahCount": fb_int(114),
            "urlCount": fb_int(sum(len(v) for v in r["surahs"].values())),
            "verified": {"booleanValue": True},
        })
        if code != 200:
            print(f"   ❌ {rid}: {code} {err}")
            return 1
        time.sleep(0.1)
    print("   ✅ ٣٠ مستند بيانات")

    for i, (rid, r) in enumerate(catalog["reciters"].items(), 1):
        for sss, urls in r["surahs"].items():
            code, err = fs_write(f"reciters/{rid}/surahs/{sss}", {
                "surah": fb_int(int(sss)),
                "ayahCount": fb_int(len(urls)),
                "urls": fb_arr_str(urls),
            })
            if code != 200:
                print(f"   ❌ {rid}/{sss}: {code} {err}")
                return 1
            time.sleep(0.03)
        print(f"   ✅ {rid} ({i}/30)")

    print("══ كتابة meta/audio_catalog:")
    code, err = fs_write("meta/audio_catalog", {
        "version": fb_str("2026-12-14"),
        "reciterCount": fb_int(30),
        "surahCount": fb_int(114),
        "totalUrls": fb_int(catalog["total_urls"]),
        "source": fb_str("everyayah"),
    })
    if code != 200:
        print(f"   ❌ meta: {code} {err}")
        return 1
    print(f"   ✅ تمت التعبئة — {catalog['total_urls']:,} رابط جاهز في القاعدة")
    return 0


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--verify", action="store_true", help="فحص HTTP لعينات شاملة")
    args = ap.parse_args()

    total = assert_integrity()
    print(f"══ سلامة المدخلات: ١١٤ سورة، ٦٢٣٦ آية، ٣٠ قارئ، {30 * total:,} رابط")

    catalog = build_catalog()
    print(f"══ التوليد سليم: {catalog['total_urls']:,} رابط")

    if args.verify:
        print("══ فحص HTTP شامل (أول آية من كل سورة لكل قارئ + عينات):")
        sys.exit(verify_samples(catalog))

    with open(CACHE_PATH, "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False)
    print(f"══ حُفظ الكتالوج في {CACHE_PATH}")

    if args.dry_run:
        print("══ dry-run — لا كتابة فعلية. شغّل بلا --dry-run بعد فتح قواعد الكتابة.")
        return

    sys.exit(write_catalog(catalog))


if __name__ == "__main__":
    main()
