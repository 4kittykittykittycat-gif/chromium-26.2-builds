# Chromium Client: makes a built game page (Chromium-Client-<engine>.html) smaller.
#
# The game's built-in asset pack carried desktop-only files and oversized pictures and sounds:
#  - native libraries for Windows/Linux/macOS (.so .dll .dylib) that a browser can never load
#  - files from mods that aren't in Chromium any more (Distant Horizons, Crash Assistant, Euphoria Patches)
#  - 1,299 Shine particle pictures, most of them 512x512. The game packs every particle picture into one
#    texture, so these made it about 100 million pixels: too big for most Chromebook graphics chips, which
#    is the "Stitching" crash at startup, and a lot of memory for everyone.
#  - a few 2048x2048 mod icons, 2560-wide menu pictures and 450 kbps sound effects
# This removes the first two and swaps the rest for the smaller copies in slim-assets.zip (particles at
# most 64 px, icons 256 px, menu pictures 1024 px, sounds at normal game quality). A file is only swapped
# when it is exactly the one the smaller copy was made from (same CRC), so nothing else changes.
#
# Usage: python slim-game.py <game.html> <slim-assets.zip>
# Writes the page in place (via a temporary file). Running it again on a page it already did does nothing.
import base64, io, json, os, re, struct, sys, zipfile, zlib

DROP_EXT = (".so", ".dll", ".dylib", ".jnilib")
DROP_DIRS = ("assets/chromium-modres/dh_sqlite/", "assets/chromium-modres/DistantHorizons/",
             "assets/chromium-modres/crash_assistant_localization/")
DROP_FILES = ("assets/chromium-modres/EuphoriaPatches_1.10.5.patch",)
# Chromium: a build can leave out whole mods' assets with CHROMIUM_DROP_ASSETS=shine,iris,voicechat (set by bats for
# builds that don't have those mods, e.g. the live-mods general build: shaders and Voice Chat can't run live).
# Shine's shader pack alone is ~18 MB packed, ~24 MB of the page. Voice Chat also takes its noise filter with it.
DROP_NAMESPACES = tuple(n.strip() for n in os.environ.get("CHROMIUM_DROP_ASSETS", "").split(",") if n.strip())
DROP_EXTRA = {"voicechat": ("assets/chromium-modres/rnnoise/",)}


def dropped_namespace(name):
    for ns in DROP_NAMESPACES:
        if name.startswith("assets/" + ns + "/") or name.startswith(DROP_EXTRA.get(ns, ("\0",))):
            return True
    return False


# A mod particle picture bigger than this (and with no smaller copy in the pack, e.g. after a mod update) is
# left out: the particle then shows the game's "missing" picture instead of overflowing the particle texture.
MAX_PARTICLE = 128


def png_size(data):
    if data[:8] == b"\x89PNG\r\n\x1a\n" and data[12:16] == b"IHDR":
        return struct.unpack(">II", data[16:24])
    return None


def find_block(html, block_id):
    m = re.search(rb'<script type="application/octet-stream" id="' + block_id + rb'" data-size="(\d+)"([^>]*)>', html)
    if not m:
        return None
    end = html.find(b"</script>", m.end())
    return m, m.end(), end


def read_epk(epk):
    if not epk.startswith(b"EAGPKG$$"):
        raise ValueError("not an EPK file")
    p = 8
    p += 1 + epk[p]                      # version string
    p += 1 + epk[p]                      # file name
    clen = struct.unpack(">H", epk[p:p + 2])[0]
    p += 2 + clen                        # comment
    p += 8                               # time
    count_at = p
    p += 4
    if epk[p:p + 1] != b"G":
        raise ValueError("unexpected EPK compression " + repr(epk[p:p + 1]))
    head = epk[:p + 1]
    d = zlib.decompressobj(31)
    body = d.decompress(epk[p + 1:]) + d.flush()
    tail = d.unused_data
    return head, count_at, body, tail


def records(body):
    p = 0
    while p < len(body):
        t = body[p:p + 4]
        if t == b"HEAD":
            q = p + 4
            q += 1 + body[q]
            vl = struct.unpack(">I", body[q:q + 4])[0]
            q += 4 + vl + 1
            yield "HEAD", None, body[p:q]
            p = q
        elif t == b"FILE":
            q = p + 4
            nl = body[q]
            name = body[q + 1:q + 1 + nl].decode("utf-8")
            q += 1 + nl
            ln = struct.unpack(">I", body[q:q + 4])[0]
            crc = struct.unpack(">I", body[q + 4:q + 8])[0]
            data_at = q + 8
            q = q + 4 + ln + 1
            if body[q - 2:q] != b":>":
                raise ValueError("EPK record " + name + " is damaged")
            yield "FILE", (name, crc, data_at, ln - 5), body[p:q]
            p = q
        elif t == b"END$":
            yield "END", None, body[p:p + 4]
            return
        else:
            raise ValueError("unknown EPK record at " + str(p))


def file_record(name, data):
    nb = name.encode("utf-8")
    return (b"FILE" + bytes([len(nb)]) + nb + struct.pack(">I", len(data) + 5) +
            struct.pack(">I", zlib.crc32(data) & 0xFFFFFFFF) + data + b":>")


def main():
    html_path, pack_path = sys.argv[1], sys.argv[2]
    with open(html_path, "rb") as f:
        html = f.read()
    found = find_block(html, b"eag-inline-assets")
    if not found:
        print("  no asset pack in " + os.path.basename(html_path) + ", left alone")
        return 0
    m, a, b = found
    already = b'data-slim="1"' in m.group(2)
    if already and not DROP_NAMESPACES:
        print("  " + os.path.basename(html_path) + " is already slim")
        return 0
    old_size = int(m.group(1))
    epk = base64.b64decode(b"".join(html[a:b].split()))
    if len(epk) != old_size:
        raise SystemExit("asset pack size doesn't match its label")
    head, count_at, body, tail = read_epk(epk)

    z = zipfile.ZipFile(pack_path)
    manifest = json.loads(z.read("manifest.json"))
    out = io.BytesIO()
    kept = dropped = swapped = 0
    saved = 0
    for kind, info, rec in records(body):
        if kind != "FILE":
            if kind == "HEAD":
                kept += 1
            out.write(rec)
            continue
        name, crc, at, ln = info
        if name.lower().endswith(DROP_EXT) or name.startswith(DROP_DIRS) or name in DROP_FILES or dropped_namespace(name):
            dropped += 1
            saved += ln
            continue
        want = manifest.get(name)
        if want is not None and want == crc:
            data = z.read("files/" + name)
            out.write(file_record(name, data))
            swapped += 1
            saved += ln - len(data)
        else:
            if "/textures/particle/" in name and not name.startswith("assets/minecraft/") and name.endswith(".png"):
                size = png_size(body[at:at + 24])
                if size and max(size) > MAX_PARTICLE:
                    dropped += 1
                    saved += ln
                    continue
            out.write(rec)
        kept += 1
    new_body = out.getvalue()
    comp = zlib.compressobj(9, zlib.DEFLATED, 31)
    gz = comp.compress(new_body) + comp.flush()
    new_head = head[:count_at] + struct.pack(">I", kept) + head[count_at + 4:]
    new_epk = new_head + gz + tail

    enc = base64.b64encode(new_epk)
    width = 256 * 1024
    lines = b"\n".join(enc[i:i + width] for i in range(0, len(enc), width))
    tag = (b'<script type="application/octet-stream" id="eag-inline-assets" data-size="' +
           str(len(new_epk)).encode() + b'"' + m.group(2) + (b'' if already else b' data-slim="1"') + b'>')
    new_html = html[:m.start()] + tag + b"\n" + lines + b"\n" + html[b:]
    n = new_html.count(b"var size = " + str(old_size).encode() + b";")
    if n != 1:
        raise SystemExit("couldn't find the asset size in the server code (found %d)" % n)
    new_html = new_html.replace(b"var size = " + str(old_size).encode() + b";", b"var size = " + str(len(new_epk)).encode() + b";")

    tmp = html_path + ".slim-tmp"
    with open(tmp, "wb") as f:
        f.write(new_html)
    os.replace(tmp, html_path)
    if DROP_NAMESPACES:
        print("  left out the assets of: " + ", ".join(DROP_NAMESPACES))
    print("  %s: %d files removed, %d made smaller, asset pack %.1f MB -> %.1f MB, page %.1f MB -> %.1f MB" % (
        os.path.basename(html_path), dropped, swapped, old_size / 1e6, len(new_epk) / 1e6,
        len(html) / 1e6, len(new_html) / 1e6))
    return 0


if __name__ == "__main__":
    sys.exit(main())
