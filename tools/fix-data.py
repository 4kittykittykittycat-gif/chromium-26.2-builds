# Chromium Client: fixes game data that came along with mods that aren't in Chromium any more.
#
# Tags left behind by Biomes O' Plenty, Farmer's Delight and others pointed at biomes, blocks and items that don't
# exist. For biomes that stopped every Singleplayer world from loading or being created ("Unbound values in registry
# worldgen/biome"). Every tag entry from a mod namespace is made optional here, so a missing one is skipped quietly.
# Two vanilla tags had been replaced outright by Biomes O' Plenty's copies; their vanilla entries are put back.
# Datapack functions (Orbital Strike Cannon, TNT Timer) are left out: the browser's world loader can't run them, and
# they made every new or existing Singleplayer world fail with "Worker failed to load world data / datapacks".
#
# Usage: python fix-data.py <game.html>   (writes the page in place; running it again does nothing)
import base64, json, os, re, struct, sys, zlib, importlib.util

here = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("slim", os.path.join(here, "slim-game.py"))
slim = importlib.util.module_from_spec(spec)
spec.loader.exec_module(slim)

KEEP_NS = ("minecraft", "c")
RESTORE = {
    "data/minecraft/tags/item/overworld_natural_logs.json": ["minecraft:oak_log", "minecraft:spruce_log", "minecraft:birch_log",
        "minecraft:jungle_log", "minecraft:acacia_log", "minecraft:dark_oak_log", "minecraft:mangrove_log", "minecraft:cherry_log",
        "minecraft:pale_oak_log"],
    "data/minecraft/tags/block/plays_ambient_desert_block_sounds.json": ["minecraft:sand", "minecraft:red_sand"],
}


def entry_ns(v):
    s = v if isinstance(v, str) else v.get("id", "") if isinstance(v, dict) else ""
    s = s.lstrip("#")
    return s.split(":", 1)[0] if ":" in s else "minecraft"


def fix_tag(name, data):
    try:
        j = json.loads(data.decode("utf-8"))
    except Exception:
        return None
    vals = j.get("values")
    if not isinstance(vals, list):
        return None
    changed = False
    out = []
    for v in vals:
        if isinstance(v, str) and entry_ns(v) not in KEEP_NS:
            out.append({"id": v, "required": False})
            changed = True
        else:
            out.append(v)
    if name in RESTORE:
        have = set(x if isinstance(x, str) else x.get("id") for x in out)
        for v in RESTORE[name]:
            if v not in have:
                out.append({"id": v, "required": False})
                changed = True
    if not changed:
        return None
    j["values"] = out
    return json.dumps(j, indent=2).encode("utf-8")


def main():
    path = sys.argv[1]
    with open(path, "rb") as f:
        html = f.read()
    found = slim.find_block(html, b"eag-inline-assets")
    if not found:
        print("  no asset pack in " + os.path.basename(path) + ", left alone")
        return 0
    m, a, b = found
    if b'data-fixed="1"' in m.group(2):
        print("  " + os.path.basename(path) + ": game data already fixed")
        return 0
    old_size = int(m.group(1))
    epk = base64.b64decode(b"".join(html[a:b].split()))
    head, count_at, body, tail = slim.read_epk(epk)
    out = bytearray()
    fixed = 0
    dropped = 0
    for kind, info, rec in slim.records(body):
        if kind == "FILE":
            name, crc, at, ln = info
            if name.startswith("data/") and ("/function/" in name or "/functions/" in name):
                dropped += 1
                continue
            if name.startswith("data/") and "/tags/" in name and name.endswith(".json"):
                new = fix_tag(name, body[at:at + ln])
                if new is not None:
                    out += slim.file_record(name, new)
                    fixed += 1
                    continue
        out += rec
    comp = zlib.compressobj(9, zlib.DEFLATED, 31)
    gz = comp.compress(bytes(out)) + comp.flush()
    count = struct.unpack(">I", head[count_at:count_at + 4])[0] - dropped
    new_epk = head[:count_at] + struct.pack(">I", count) + head[count_at + 4:] + gz + tail
    enc = base64.b64encode(new_epk)
    width = 256 * 1024
    lines = b"\n".join(enc[i:i + width] for i in range(0, len(enc), width))
    tag = (b'<script type="application/octet-stream" id="eag-inline-assets" data-size="' + str(len(new_epk)).encode() +
           b'"' + m.group(2) + b' data-fixed="1">')
    new_html = html[:m.start()] + tag + b"\n" + lines + b"\n" + html[b:]
    old = b"var size = " + str(old_size).encode() + b";"
    if new_html.count(old) != 1:
        raise SystemExit("couldn't find the asset size in the server code")
    new_html = new_html.replace(old, b"var size = " + str(len(new_epk)).encode() + b";")
    tmp = path + ".fix-tmp"
    with open(tmp, "wb") as f:
        f.write(new_html)
    os.replace(tmp, path)
    print("  %s: %d tags fixed, %d datapack functions left out" % (os.path.basename(path), fixed, dropped))
    return 0


if __name__ == "__main__":
    sys.exit(main())
