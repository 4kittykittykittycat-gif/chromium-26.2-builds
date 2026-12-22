#!/usr/bin/env python3
"""Overlay Mojang's asset-index textures for a version onto the game resources (CI only).

    python3 tools/fetch_asset_overlay.py <version> <resources_dir>

Newer clients ship some textures (the title panorama, for one) only through the asset
index, with 1x1 placeholders in client.jar. This downloads every non-sound, non-lang
asset-index object under minecraft/ and writes it to <resources_dir>/assets/<name>,
checking each SHA-1. Nothing is committed: it runs on the build runner before packaging.
"""
import hashlib
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from fetch_sounds import MANIFEST_URL, OBJECT_URL, fetch  # noqa: E402


def main() -> int:
    if len(sys.argv) != 3:
        print(__doc__)
        return 2
    version, res = sys.argv[1:]
    manifest = json.loads(fetch(MANIFEST_URL))
    match = [v for v in manifest["versions"] if v["id"] == version]
    if not match:
        print(f"version {version} is not in Mojang's manifest", file=sys.stderr)
        return 1
    version_json = json.loads(fetch(match[0]["url"]))
    objects = json.loads(fetch(version_json["assetIndex"]["url"]))["objects"]
    names = sorted(objects)
    print("asset-index entries matching 'title':", [n for n in names if "/title/" in n])
    done = 0
    for name in names:
        if not name.startswith("minecraft/") or name.startswith(("minecraft/sounds/", "minecraft/lang/")):
            continue
        if name.endswith((".ogg", "sounds.json")) or name.startswith(("minecraft/icons/", "minecraft/resourcepacks/")):
            continue
        digest = objects[name]["hash"]
        data = fetch(OBJECT_URL.format(prefix=digest[:2], hash=digest))
        if hashlib.sha1(data).hexdigest() != digest:
            raise RuntimeError(f"sha1 mismatch for {name}")
        dest = os.path.join(res, "assets", name)
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        with open(dest, "wb") as f:
            f.write(data)
        done += 1
        print(f"overlay {name} ({len(data)} B)")
    print(f"overlaid {done} asset-index files for {version}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
