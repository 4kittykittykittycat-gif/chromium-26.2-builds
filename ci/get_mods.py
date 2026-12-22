#!/usr/bin/env python3
"""Downloads the mods that may not be re-uploaded from Modrinth, and puts back the pictures, sounds and data the game
takes from them. ci/modrinth-lock.json pins each one: Modrinth is asked for the file with exactly this SHA-512, and the
download is checked against it again, so another version can never slip in."""
import hashlib, io, json, os, sys, time, urllib.request, zipfile

os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
lock = json.load(open("ci/modrinth-lock.json"))
UA = {"User-Agent": "4kittykittykittycat-gif/chromium-26.2-builds (build)"}


def get(url):
    for i in range(4):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
                return r.read()
        except Exception as e:
            if i == 3 or getattr(e, "code", 0) == 404:
                raise
            time.sleep(3 * (i + 1))


os.makedirs("fabric/mod-library", exist_ok=True)
jars, bad = {}, []
for m in lock["mods"]:
    dest = "fabric/mod-library/" + m["file"]
    try:
        if os.path.exists(dest):
            data = open(dest, "rb").read()
        else:
            v = json.loads(get("https://api.modrinth.com/v2/version_file/%s?algorithm=sha512" % m["sha512"]))
            url = next(f["url"] for f in v["files"] if f["hashes"]["sha512"] == m["sha512"])
            if not url.startswith("https://cdn.modrinth.com/"):
                raise ValueError("unexpected address " + url)
            data = get(url)
        if len(data) != m["size"] or hashlib.sha512(data).hexdigest() != m["sha512"]:
            raise ValueError("hash mismatch")
        open(dest, "wb").write(data)
        jars[m["file"]] = data
        print("ok  ", m["file"])
    except Exception as e:
        bad.append(m["file"])
        print("FAIL", m["file"], e)
if bad:
    sys.exit("Could not get: " + ", ".join(bad))
for f in lock["files"]:
    data = jars[f["mod"]]
    for part in f["in"]:
        data = zipfile.ZipFile(io.BytesIO(data)).read(part)
    if hashlib.sha256(data).hexdigest() != f["sha256"]:
        sys.exit("wrong content: " + f["path"])
    p = "game/src/main/resources/" + f["path"]
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, "wb").write(data)
print("%d mods, %d files put back" % (len(jars), len(lock["files"])))
