#!/usr/bin/env python3
"""
Builds app/src/main/res/raw/starter_domains.txt for offline day-1 protection.
Usage:
  python3 scripts/build_starter_blocklist.py          # offline curated seed
  python3 scripts/build_starter_blocklist.py --fetch  # fetch & merge StevenBlack porn list
"""
import re
import sys
import urllib.request
from pathlib import Path

OUT_FILE = Path("app/src/main/res/raw/starter_domains.txt")
STEVEN_BLACK_URL = "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/porn-only/hosts"
HOST_RE = re.compile(r"^[a-z0-9.-]+$")

SEED_DOMAINS = [
    # Major tubes & mirrors
    "pornhub.com", "pornhub.org", "pornhubpremium.com", "pornhub.net",
    "xvideos.com", "xvideos.es", "xvideos2.com", "xvideos3.com", "xvideos4.com", "xvideos5.com",
    "xhamster.com", "xhamster.desi", "xhamster.one", "xhamsterlive.com", "xhopen.com", "xhwebsite.com",
    "xnxx.com", "xnxx.tv", "xnxx2.com", "xnxx3.com",
    "eporner.com", "xtube.com", "xxxcube.com", "pornhd.com", "pornhat.com", "pornhoarder.tv",
    "redtube.com", "youporn.com", "tube8.com", "spankbang.com", "beeg.com",
    "txxx.com", "upornia.com", "vporn.com", "tnaflix.com", "empflix.com",
    "motherless.com", "heavy-r.com", "xmoviesforyou.com", "porntrex.com",
    "pornone.com", "hqporner.com", "daftsex.com", "sxyprn.com", "fullxcinema.com",
    "youjizz.com", "jizzbunker.com", "4tube.com", "sunporno.com", "nuvid.com",
    "gotporn.com", "drtuber.com", "fuq.com", "anysex.com", "sex.com", "xozilla.com",
    # Major studios & networks
    "brazzers.com", "brazzersnetwork.com", "adulttime.com", "puretaboo.com",
    "bangbros.com", "realitykings.com", "naughtyamerica.com", "mofos.com",
    "digitalplayground.com", "twistys.com", "babes.com", "vixen.com", "tushy.com", "blacked.com",
    # Live cam sites
    "chaturbate.com", "stripchat.com", "bongacams.com", "cam4.com",
    "myfreecams.com", "camsoda.com", "livejasmin.com", "flirt4free.com",
    # Hentai, leak & creator sites
    "nhentai.net", "hentaihaven.xxx", "hanime.tv", "rule34.xxx", "gelbooru.com",
    "e-hentai.org", "exhentai.org", "hitomi.la", "sankakucomplex.com",
    "erome.com", "fapello.com", "coomer.su", "coomer.party", "kemono.su",
    "onlyfans.com", "fansly.com", "manyvids.com", "clips4sale.com",
    "literotica.com", "porndude.com", "theporndude.com"
]

def normalize(raw: str):
    s = raw.strip().lower()
    if not s or s.startswith("#"):
        return None
    if "#" in s:
        s = s.split("#", 1)[0].strip()
    parts = s.split()
    if len(parts) >= 2 and parts[0] in ("0.0.0.0", "127.0.0.1"):
        s = parts[1]
    s = s.lstrip("*.").strip(".")
    if len(s) < 4 or "." not in s or s in ("localhost", "localhost.localdomain"):
        return None
    if not HOST_RE.match(s):
        return None
    return s

def main():
    domains = set(d for d in (normalize(x) for x in SEED_DOMAINS) if d)
    if "--fetch" in sys.argv:
        print(f"Fetching live hosts from {STEVEN_BLACK_URL} ...")
        req = urllib.request.Request(STEVEN_BLACK_URL, headers={"User-Agent": "PBlocker-Builder/1.0"})
        with urllib.request.urlopen(req, timeout=30) as resp:
            for line in resp.read().decode("utf-8", errors="ignore").splitlines():
                d = normalize(line)
                if d:
                    domains.add(d)
                if len(domains) >= 60000:
                    break
    OUT_FILE.parent.mkdir(parents=True, exist_ok=True)
    sorted_domains = sorted(domains)
    OUT_FILE.write_text("\n".join(sorted_domains) + "\n", encoding="utf-8")
    print(f"Wrote {len(sorted_domains)} domains to {OUT_FILE}")

if __name__ == "__main__":
    main()
