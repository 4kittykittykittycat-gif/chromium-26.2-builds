#!/usr/bin/env python3
"""Download the game's sound files from Mojang at build time (they are not in the workspace).

    python3 client/tools/fetch_sounds.py <version> <sounds_dir> <music_dir>

Reads Mojang's version manifest and asset index, then saves every .ogg under
<sounds_dir>/assets/minecraft/sounds/..., except music and music discs, which go to
<music_dir> the same way (Eaglercraft ships those as an optional resource pack).
Every file is checked against its SHA-1 from the asset index. Nothing is stored in this repo.
"""
import concurrent.futures
import hashlib
import json
import os
import sys
import time
import urllib.request

MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
OBJECT_URL = "https://resources.download.minecraft.net/{prefix}/{hash}"


def fetch(url: str, attempts: int = 5) -> bytes:
    delay = 2.0
    for attempt in range(1, attempts + 1):
        try:
            with urllib.request.urlopen(url, timeout=60) as resp:
                return resp.read()
        except Exception as exc:  # network hiccups on CI runners are common
            if attempt == attempts:
                raise RuntimeError(f"giving up on {url}: {exc}") from exc
            time.sleep(delay)
            delay *= 2
    raise AssertionError("unreachable")


def main() -> int:
    if len(sys.argv) != 4:
        print(__doc__)
        return 2
    version, sounds_dir, music_dir = sys.argv[1:]
    manifest = json.loads(fetch(MANIFEST_URL))
    match = [v for v in manifest["versions"] if v["id"] == version]
    if not match:
        print(f"version {version} is not in Mojang's manifest", file=sys.stderr)
        return 1
    version_json = json.loads(fetch(match[0]["url"]))
    objects = json.loads(fetch(version_json["assetIndex"]["url"]))["objects"]

    work = []
    for name, info in objects.items():
        if not name.startswith("minecraft/sounds/") or not name.endswith(".ogg"):
            continue
        music = name.startswith(("minecraft/sounds/music/", "minecraft/sounds/records/"))
        root = music_dir if music else sounds_dir
        work.append((info["hash"], os.path.join(root, "assets", name), music))

    def download(item):
        digest, dest, _ = item
        if os.path.isfile(dest):
            with open(dest, "rb") as f:
                if hashlib.sha1(f.read()).hexdigest() == digest:
                    return 0
        data = fetch(OBJECT_URL.format(prefix=digest[:2], hash=digest))
        if hashlib.sha1(data).hexdigest() != digest:
            raise RuntimeError(f"SHA-1 mismatch for {dest}")
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        with open(dest, "wb") as f:
            f.write(data)
        return len(data)

    with concurrent.futures.ThreadPoolExecutor(max_workers=16) as pool:
        downloaded = sum(pool.map(download, work))
    n_music = sum(1 for w in work if w[2])
    print(f"[sounds] {version}: {len(work) - n_music} sounds, {n_music} music tracks, {downloaded / 1048576:.1f} MiB downloaded")
    return 0


if __name__ == "__main__":
    sys.exit(main())
