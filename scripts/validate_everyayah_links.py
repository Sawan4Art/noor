#!/usr/bin/env python3
"""Live-check every Quran ayah URL for every configured EveryAyah reciter.

Checks exactly 6,236 expected files per reciter (187,080 URLs total).
Uses HEAD where supported, then a one-byte Range GET when needed.
Writes a machine-readable report and exits non-zero if any URL fails.
"""
from __future__ import annotations
import concurrent.futures
import json
import os
import time
import urllib.error
import urllib.request
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

RECITERS = [
    ("abdelbaset", "Abdul_Basit_Murattal_192kbps"),
    ("minshawi", "Minshawy_Murattal_128kbps"),
    ("minshawi_mujawwad", "Minshawy_Mujawwad_192kbps"),
    ("husary", "Husary_128kbps"),
    ("husary_mujawwad", "Husary_128kbps_Mujawwad"),
    ("al_banna", "mahmoud_ali_al_banna_32kbps"),
    ("tablaway", "Mohammad_al_Tablaway_128kbps"),
    ("jibreel", "Muhammad_Jibreel_128kbps"),
    ("neana", "Ahmed_Neana_128kbps"),
    ("hajjaj", "Ali_Hajjaj_AlSuesy_128kbps"),
    ("sudais", "Abdurrahmaan_As-Sudais_192kbps"),
    ("muaiqly", "MaherAlMuaiqly128kbps"),
    ("qatami", "Nasser_Alqatami_128kbps"),
    ("dossary", "Yasser_Ad-Dussary_128kbps"),
    ("alafasy", "Alafasy_128kbps"),
    ("basfar", "Abdullah_Basfar_192kbps"),
    ("shaatree", "Abu_Bakr_Ash-Shaatree_128kbps"),
    ("ajamy", "ahmed_ibn_ali_al_ajamy_128kbps"),
    ("ghamdi", "Ghamadi_40kbps"),
    ("hani_rifai", "Hani_Rifai_192kbps"),
    ("hudhaify", "Hudhaify_128kbps"),
    ("ibrahim_akhdar", "Ibrahim_Akhdar_32kbps"),
    ("ayyoub", "Muhammad_Ayyoub_128kbps"),
    ("shuraym", "Saood_ash-Shuraym_128kbps"),
    ("parhizgar", "Parhizgar_48kbps"),
    ("bukhatir", "Salaah_AbdulRahman_Bukhatir_128kbps"),
    ("muhsin_alqasim", "Muhsin_Al_Qasim_192kbps"),
    ("juhany", "Abdullaah_3awwaad_Al-Juhaynee_128kbps"),
    ("ali_jaber", "Ali_Jaber_64kbps"),
    ("fares_abbad", "Fares_Abbad_64kbps"),
]
AYAH_COUNTS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128,
    111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30,
    73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
    60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52,
    52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17,
    19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4,
    7, 3, 6, 3, 5, 4, 5, 6
]
assert len(AYAH_COUNTS) == 114 and sum(AYAH_COUNTS) == 6236, (len(AYAH_COUNTS), sum(AYAH_COUNTS))
TOTAL = len(RECITERS) * 6236
TIMEOUT = 20
RETRIES = 3
USER_AGENT = "NoorAlMuslim-EveryAyah-LinkValidator/1.0"

def check_one(item):
    reciter_id, folder, surah, ayah = item
    filename = f"{surah:03d}{ayah:03d}.mp3"
    url = f"https://everyayah.com/data/{folder}/{filename}"
    last_error = "unknown"
    for attempt in range(RETRIES):
        try:
            req = urllib.request.Request(url, method="HEAD", headers={"User-Agent": USER_AGENT})
            try:
                with urllib.request.urlopen(req, timeout=TIMEOUT) as response:
                    status = response.status
                    length = response.headers.get("Content-Length")
                    ctype = response.headers.get("Content-Type", "")
                    if status == 200 and (length is None or int(length) > 0) and ("audio" in ctype.lower() or not ctype):
                        return (reciter_id, filename, True, status, int(length) if length else None, "")
                    last_error = f"HEAD status={status}, length={length}, type={ctype}"
            except urllib.error.HTTPError as e:
                last_error = f"HEAD HTTP {e.code}"
            # Some CDNs do not implement HEAD consistently: verify a real byte.
            req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Range": "bytes=0-0"})
            with urllib.request.urlopen(req, timeout=TIMEOUT) as response:
                status = response.status
                first = response.read(1)
                length = response.headers.get("Content-Length")
                ctype = response.headers.get("Content-Type", "")
                if status in (200, 206) and first and ("audio" in ctype.lower() or not ctype):
                    return (reciter_id, filename, True, status, int(length) if length and status == 200 else None, "")
                last_error = f"RANGE status={status}, bytes={len(first)}, length={length}, type={ctype}"
        except Exception as exc:
            last_error = f"{type(exc).__name__}: {exc}"
        if attempt + 1 < RETRIES:
            time.sleep(0.4 * (2 ** attempt))
    return (reciter_id, filename, False, None, None, last_error)

def main():
    started = datetime.now(timezone.utc)
    items = (
        (rid, folder, s, a)
        for rid, folder in RECITERS
        for s, count in enumerate(AYAH_COUNTS, 1)
        for a in range(1, count + 1)
    )
    results = []
    done = 0
    with concurrent.futures.ThreadPoolExecutor(max_workers=32) as pool:
        futures = [pool.submit(check_one, item) for item in items]
        for future in concurrent.futures.as_completed(futures):
            results.append(future.result())
            done += 1
            if done % 5000 == 0:
                print(f"Checked {done}/{TOTAL}", flush=True)
    failures = [r for r in results if not r[2]]
    per_reciter = {}
    for rid, _ in RECITERS:
        rows = [r for r in results if r[0] == rid]
        per_reciter[rid] = {
            "checked": len(rows),
            "passed": sum(1 for r in rows if r[2]),
            "failed": sum(1 for r in rows if not r[2]),
            "failed_files": [{"file": r[1], "error": r[5]} for r in rows if not r[2]],
        }
    report = {
        "source": "EveryAyah",
        "started_at": started.isoformat(),
        "finished_at": datetime.now(timezone.utc).isoformat(),
        "reciters": len(RECITERS),
        "expected_urls": TOTAL,
        "checked_urls": len(results),
        "passed": len(results) - len(failures),
        "failed": len(failures),
        "all_passed": len(results) == TOTAL and not failures,
        "method": "HEAD with Range GET fallback; retries=3; workers=32",
        "per_reciter": per_reciter,
    }
    out = Path("everyayah-validation-report.json")
    out.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps({k: report[k] for k in ("expected_urls", "checked_urls", "passed", "failed", "all_passed")}, ensure_ascii=False))
    if failures:
        raise SystemExit(1)

if __name__ == "__main__":
    main()
