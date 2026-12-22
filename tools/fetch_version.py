#!/usr/bin/env python3
"""Download a Minecraft client JAR and its version JSON from Mojang.

Usage: fetch_version.py VERSION OUTDIR

Writes OUTDIR/client.jar, OUTDIR/version.json, OUTDIR/version-id.txt and
OUTDIR/versions.txt (the newest manifest entries, to see what is available).
If VERSION is not in the manifest the script fails and prints the newest ids.
"""
import hashlib
import json
import pathlib
import sys
import urllib.request

MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"


def get(url):
    with urllib.request.urlopen(url, timeout=120) as r:
        return r.read()


def main():
    version, out = sys.argv[1], pathlib.Path(sys.argv[2])
    out.mkdir(parents=True, exist_ok=True)
    manifest = json.loads(get(MANIFEST))
    lines = [f"latest: {manifest['latest']}"]
    lines += [f"{v['id']}\t{v['type']}\t{v['releaseTime']}" for v in manifest["versions"][:40]]
    (out / "versions.txt").write_text("\n".join(lines) + "\n")
    print("\n".join(lines[:15]))

    entry = next((v for v in manifest["versions"] if v["id"] == version), None)
    if entry is None:
        (out / "version-id.txt").write_text(f"MISSING {version}\n")
        print(f"Version {version} is not in Mojang's manifest; see versions.txt")
        return
    meta_bytes = get(entry["url"])
    (out / "version.json").write_bytes(meta_bytes)
    meta = json.loads(meta_bytes)
    client = meta["downloads"]["client"]
    jar = get(client["url"])
    if hashlib.sha1(jar).hexdigest() != client["sha1"]:
        sys.exit("client.jar SHA-1 mismatch")
    (out / "client.jar").write_bytes(jar)
    (out / "version-id.txt").write_text(version + "\n")
    (out / "client-sha.txt").write_text(
        f"sha1 {client['sha1']}\nsha256 {hashlib.sha256(jar).hexdigest()}\nsize {len(jar)}\n")
    print(f"client.jar {len(jar)} bytes, sha1 {client['sha1']}")


if __name__ == "__main__":
    main()
