#!/usr/bin/env python3
"""Validate bundled full ayah URLs and smoke-test the exact stored URLs."""
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
import re
import sys
import time
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
CATALOG = ROOT / "app/src/main/kotlin/com/sawan4art/noor/domain/mushaf/QuranReciters.kt"
ASSETS = ROOT / "app/src/main/assets/audio_links"
EXPECTED_AYAHS = 6236
USER_AGENT = "Mozilla/5.0 (compatible; NoorAlMuslim-AudioLinkCheck/2.0)"


def has_mp3_frame(data: bytes) -> bool:
    if data.startswith(b"ID3") and len(data) >= 10:
        tag_size = ((data[6] & 0x7F) << 21) | ((data[7] & 0x7F) << 14) | ((data[8] & 0x7F) << 7) | (data[9] & 0x7F)
        data = data[10 + tag_size + (10 if data[5] & 0x10 else 0):]
    for i in range(max(0, len(data) - 3)):
        if data[i] != 0xFF or (data[i + 1] & 0xE0) != 0xE0:
            continue
        second, third = data[i + 1], data[i + 2]
        version, layer = (second >> 3) & 3, (second >> 1) & 3
        bitrate, sample_rate = (third >> 4) & 15, (third >> 2) & 3
        if version != 1 and layer != 0 and 1 <= bitrate <= 14 and sample_rate != 3:
            return True
    return False


def check_one(reciter_id: str, url: str):
    last_error = "unknown"
    for attempt in range(1, 4):
        request = urllib.request.Request(url, headers={
            "User-Agent": USER_AGENT,
            "Accept": "audio/mpeg,audio/*;q=0.9,*/*;q=0.8",
            "Referer": "https://everyayah.com/",
            "Range": "bytes=0-65535",
            "Cache-Control": "no-cache",
        })
        try:
            with urllib.request.urlopen(request, timeout=20) as response:
                status = response.status
                content_type = (response.headers.get("Content-Type") or "").lower()
                data = response.read(65536)
                if status in (200, 206) and not any(x in content_type for x in ("text/", "json", "html")) and len(data) >= 128 and has_mp3_frame(data):
                    return True, reciter_id, status, content_type, len(data), url
                last_error = f"HTTP {status}; {content_type}; {len(data)} bytes"
        except (urllib.error.URLError, TimeoutError, OSError) as exc:
            last_error = f"{type(exc).__name__}: {exc}"
        if attempt < 3:
            time.sleep(attempt)
    return False, reciter_id, last_error, "", 0, url


def main() -> int:
    source = CATALOG.read_text(encoding="utf-8")
    ids = re.findall(r'Reciter\\("([^"]+)"', source)
    if len(ids) != 30 or len(set(ids)) != 30:
        print(f"Expected 30 unique reciter IDs, parsed {len(ids)}", file=sys.stderr)
        return 2

    jobs = []
    for reciter_id in ids:
        path = ASSETS / f"{reciter_id}.txt"
        if not path.is_file():
            print(f"Missing static URL asset: {path}", file=sys.stderr)
            return 2
        urls = path.read_text(encoding="utf-8").splitlines()
        if len(urls) != EXPECTED_AYAHS:
            print(f"{reciter_id}: expected {EXPECTED_AYAHS} URLs, got {len(urls)}", file=sys.stderr)
            return 2
        if any(not u.startswith("https://everyayah.com/data/") or not u.endswith(".mp3") for u in urls):
            print(f"{reciter_id}: malformed or non-EveryAyah URL in static asset", file=sys.stderr)
            return 2
        if len(set(urls)) != EXPECTED_AYAHS:
            print(f"{reciter_id}: duplicate URL in static asset", file=sys.stderr)
            return 2
        # The sample URLs are read verbatim from the assets; no URL is generated here.
        jobs.extend(((reciter_id, urls[0]), (reciter_id, urls[261])))

    failures = []
    with ThreadPoolExecutor(max_workers=4) as pool:
        futures = [pool.submit(check_one, *job) for job in jobs]
        for future in as_completed(futures):
            result = future.result()
            ok, reciter_id, status, content_type, size, url = result
            if ok:
                print(f"OK   {reciter_id:18} HTTP {status} {content_type} {size} bytes {url}")
            else:
                failures.append(result)
                print(f"FAIL {reciter_id:18} {status} {url}")

    print(f"Validated {len(ids)} static assets / {len(ids) * EXPECTED_AYAHS} complete URLs; sampled {len(jobs)} live MP3s; failures={len(failures)}")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
