#!/usr/bin/env python3
"""Live smoke-test EveryAyah folder and ayah URLs for every configured reciter.

This checks real HTTP responses and MP3 signatures; string-only unit tests are
not sufficient to prove that the upstream folders currently exist.
"""
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
import re
import sys
import time
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
CATALOG = ROOT / "app/src/main/kotlin/com/sawan4art/noor/domain/mushaf/QuranReciters.kt"
BASE = "https://everyayah.com/data"
USER_AGENT = "Mozilla/5.0 (compatible; NoorAlMuslim-AudioLinkCheck/1.0)"
SAMPLES = ((1, 1), (2, 255))


def has_mp3_frame(data: bytes) -> bool:
    if data.startswith(b"ID3") and len(data) >= 10:
        tag_size = ((data[6] & 0x7F) << 21) | ((data[7] & 0x7F) << 14) | ((data[8] & 0x7F) << 7) | (data[9] & 0x7F)
        offset = 10 + tag_size + (10 if data[5] & 0x10 else 0)
        data = data[offset:]
    for i in range(max(0, len(data) - 3)):
        if data[i] != 0xFF or (data[i + 1] & 0xE0) != 0xE0:
            continue
        second, third = data[i + 1], data[i + 2]
        version = (second >> 3) & 3
        layer = (second >> 1) & 3
        bitrate = (third >> 4) & 15
        sample_rate = (third >> 2) & 3
        if version != 1 and layer != 0 and 1 <= bitrate <= 14 and sample_rate != 3:
            return True
    return False


def check_one(reciter_id: str, folder: str, surah: int, ayah: int):
    filename = f"{surah:03d}{ayah:03d}.mp3"
    url = f"{BASE}/{folder}/{filename}"
    last_error = "unknown"
    for attempt in range(1, 4):
        request = urllib.request.Request(
            url,
            headers={
                "User-Agent": USER_AGENT,
                "Accept": "audio/mpeg,audio/*;q=0.9,*/*;q=0.8",
                "Referer": "https://everyayah.com/",
                "Range": "bytes=0-65535",
                "Cache-Control": "no-cache",
            },
        )
        try:
            with urllib.request.urlopen(request, timeout=20) as response:
                status = response.status
                content_type = (response.headers.get("Content-Type") or "").lower()
                data = response.read(65536)
                if status not in (200, 206):
                    last_error = f"HTTP {status}"
                elif "text/" in content_type or "json" in content_type or "html" in content_type:
                    last_error = f"non-audio Content-Type: {content_type}"
                elif len(data) < 128 or not has_mp3_frame(data):
                    last_error = f"invalid MP3 signature ({len(data)} bytes, {content_type})"
                else:
                    return True, reciter_id, folder, filename, status, content_type, len(data), url
        except (urllib.error.URLError, TimeoutError, OSError) as exc:
            last_error = f"{type(exc).__name__}: {exc}"
        if attempt < 3:
            time.sleep(attempt)
    return False, reciter_id, folder, filename, last_error, "", 0, url


def main() -> int:
    source = CATALOG.read_text(encoding="utf-8")
    entries = re.findall(
        r'Reciter\\("([^"]+)",\\s*"[^"]+",\\s*"([^"]+)",\\s*"[^"]+",\\s*Origin\\.',
        source,
    )
    if len(entries) != 30:
        print(f"Expected 30 configured reciters, parsed {len(entries)}", file=sys.stderr)
        return 2

    jobs = [(rid, folder, surah, ayah) for rid, folder in entries for surah, ayah in SAMPLES]
    failures = []
    with ThreadPoolExecutor(max_workers=4) as pool:
        futures = [pool.submit(check_one, *job) for job in jobs]
        for future in as_completed(futures):
            result = future.result()
            ok, rid, folder, filename, status, content_type, size, url = result
            if ok:
                print(f"OK   {rid:18} {folder:48} {filename} HTTP {status} {content_type} {size} bytes")
            else:
                failures.append(result)
                print(f"FAIL {rid:18} {folder:48} {filename} {status} {url}")

    print(f"Checked {len(jobs)} EveryAyah URLs across {len(entries)} reciters; failures={len(failures)}")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
