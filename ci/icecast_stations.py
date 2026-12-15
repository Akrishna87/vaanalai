#!/usr/bin/env python3
"""Writes the Icecast directory's live stations (dir.xiph.org/yp.xml) to the app's assets, as JSON.

The directory lists stations that are on air right now, so the list is refreshed at every build.
On any failure the app just ships without it.
"""
import json, os, re, sys, time, urllib.request
from html import unescape

OUT = sys.argv[1]
req = urllib.request.Request("https://dir.xiph.org/yp.xml", headers={"User-Agent": "Vaanalai/1.0 (Android)"})
for attempt in range(4):
    try:
        text = urllib.request.urlopen(req, timeout=120).read().decode("utf-8", "replace")
        break
    except Exception as e:
        print(f"Attempt {attempt + 1}: {e}")
        time.sleep(10)
else:
    sys.exit("Couldn't reach dir.xiph.org")

def field(entry, name):
    m = re.search(rf"<{name}>([^<]*)</{name}>", entry)
    return unescape(m.group(1)).strip() if m else ""

stations, seen = [], set()
for entry in re.findall(r"<entry>(.*?)</entry>", text, re.S):
    name, url = field(entry, "server_name"), field(entry, "listen_url")
    if not re.match(r"^https?://[^\s\"'<>]+$", url) or len(name) < 2 or name.lower().startswith("unspecified"):
        continue
    key = name.lower()
    if key in seen:  # the same station often has several streams; keep the first
        continue
    seen.add(key)
    bitrate = field(entry, "bitrate")
    kind = field(entry, "server_type").lower()
    stations.append({
        "n": name[:80],
        "u": url,
        "g": field(entry, "genre")[:60],
        "b": int(bitrate) if bitrate.isdigit() and int(bitrate) < 1000 else 0,
        "c": "AAC" if "aac" in kind else "MP3" if "mpeg" in kind else "OGG" if "ogg" in kind else "",
    })

if len(stations) < 1000:
    sys.exit(f"Only found {len(stations)} stations; the directory has probably changed.")
os.makedirs(os.path.dirname(OUT) or ".", exist_ok=True)
with open(OUT, "w", encoding="utf-8") as f:
    json.dump(stations, f, ensure_ascii=False, separators=(",", ":"))
print(f"Saved {len(stations)} Icecast stations ({os.path.getsize(OUT) // 1024} KB)")
