"""Resource packs, data packs and every settings page: python3 packs.py <version> <page folder>"""
import os, sys, zipfile, struct, zlib, io, hashlib
HERE0 = os.path.dirname(os.path.abspath(__file__)); PLAY = os.path.join(HERE0, "..", "play"); sys.argv.append("checks")
src = open(PLAY + "/play.py").read(); src = src[:src.index("newworld()\ndef again")]
src = src.replace('HERE = os.path.dirname(os.path.abspath(__file__))', 'HERE = os.path.abspath(PLAY)')
OUT = os.path.abspath("packs-files"); os.makedirs(OUT, exist_ok=True)
def png(rgb, n=16):
    ch = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", n, n, 8, 2, 0, 0, 0)) + ch(b"IDAT", zlib.compress((b"\0" + bytes(rgb) * n) * n)) + ch(b"IEND", b"")
RF, DF = (104, 129) if sys.argv[1] == "26.4" else (88, 107)
def mk(name, icon, stone, fmt, extra={}):
    with zipfile.ZipFile(f"{OUT}/{name}.zip", "w") as z:
        z.writestr("pack.mcmeta", '{"pack":{"description":"Test","min_format":%d,"max_format":%d}}' % (fmt, fmt)); z.writestr("pack.png", png(icon, 64))
        if stone: z.writestr("assets/minecraft/textures/block/stone.png", png(stone))
        for k, v in extra.items(): z.writestr(k, v)
mk("PinkPack", (0, 255, 0), (255, 0, 255), RF); mk("BigYellow", (0, 255, 255), (255, 255, 0), RF, {f"assets/big/{i}.bin": os.urandom(5_000_000) for i in range(10)})
mk("MyData", (0, 255, 0), None, DF, {"data/test/function/hello.mcfunction": "say DATAPACK-WORKS\n", "data/minecraft/tags/function/load.json": '{"values":["test:hello"]}'})
open(OUT + "/Broken.zip", "wb").write(open(OUT + "/PinkPack.zip", "rb").read()[:300])
with zipfile.ZipFile(OUT + "/NotAPack.zip", "w") as z: z.writestr("readme.txt", "hi")
open(OUT + "/NotAZip.zip", "wb").write(b"this is no zip file" * 40)
exec(compile(src, "play.py", "exec"), globals())
from PIL import Image
def look(): return Image.open(io.BytesIO(pg.screenshot())).convert("RGB")
def near(p, q, d=60): return all(abs(a - b) < d for a, b in zip(p, q))
def find(rgb):
    pg.mouse.move(640, 690); wait(.5) # away from the list: under the mouse an icon is covered by arrows
    im = look(); w, h = im.size; px = im.load(); l = [(x, y) for y in range(h) for x in range(w) if near(px[x, y], rgb, 25)]
    if len(l) < 60: return None
    return sum(x for x, y in l) / len(l) * 3, sum(y for x, y in l) / len(l) * 3
def share(f): im = look(); d = list(im.getdata()); return round(sum(1 for p in d if f(*p)) / len(d), 2)
pink = lambda: share(lambda r, g, bl: r > 60 and bl > 60 and g < r * .4 and abs(r - bl) < 40); yellow = lambda: share(lambda r, g, bl: r > 60 and g > 60 and bl < r * .4 and abs(r - g) < 40)
def res(n, ok, note=""): print("RESULT", "PASS" if ok else "FAIL", n, note, flush=True)
def imp(f, w):
    with pg.expect_file_chooser(timeout=20000) as fc: click(400, 672, 1.5)
    fc.value.set_files([] if f is None else OUT + "/" + f)
    wait(w); shot("imp_" + str(f))
GREEN, CYAN = (0, 255, 0), (0, 255, 255)
def packs(menu=True):
    if not menu: free(); wait(2); click(*C["POPT"], 3)
    else: click(*C["OP"], 4)
    click(400, 507, 6)
def leave(menu=True):
    click(880, 672, (90 if V == 'premade' else 25) if menu else (70 if V == 'premade' else 20))
    for i in range(3 if menu else 1):
        if not menu: break
    key("Escape", 2)
    if not menu: key("Escape", 2); lockin()
def floor(tag):
    lockin(); docmd("/gamemode creative", "ode"); docmd("/tp @s 0.5 200 0.5 0 80", "eleported"); docmd("/fill -5 199 -5 5 199 5 stone", "illed", 12); docmd("/tp @s 0.5 200 0.5 0 80", "eleported"); say("/time set noon", 1); wait(5); shot("floor_" + tag); return pink(), yellow()
try:
    packs(); shot("packs"); imp(None, 3); res("cancel changes nothing", find(GREEN) is None)
    imp("PinkPack.zip", 7); res("a pack shows up with its picture", bool(find(GREEN)))
    for f in ("Broken.zip", "NotAPack.zip", "NotAZip.zip"): imp(f, 6)
    imp("BigYellow.zip", 20); res("50 MB pack shows up", bool(find(CYAN)))
    p = find(GREEN); click(*p, 2); shot("on"); q = find(GREEN); res("turned on: moves to the right side", q and q[0] > 640, q); leave(); shot("menu2")
    newworld(); docmd("/gamemode creative", "ode"); a = floor("on"); res("the pack is used in a world", a[0] > .25, a)
    esc(3); (click(640, C["SAVE"], 2), click(408, 432, 14) if V == "oneclient" else wait(14)) if not locked() else None; start(); click(640, 605, 9); click(*C["SP"], SPW); click(640, 186, 1); click(400, 592, 25); lockin(); a = floor("restart"); res("still on after opening the page again", a[0] > .25, a)
    packs(False); p = find(CYAN); shot("inworld"); click(*p, 2); shot("both"); leave(False); a = floor("both"); res("two packs: the top one wins", a[1] > .25, a)
    packs(False); p, q = find(GREEN), find(CYAN); shot("order0"); click(q[0] + 21 if q else 0, q[1] + 24, 2) if q and p and q[1] < p[1] else None; shot("order1"); p2, q2 = find(GREEN), find(CYAN); res("order can be changed", p2 and p2[1] < p[1], (p, q, p2, q2)); leave(False); a = floor("order"); res("after changing the order the other one wins", a[0] > .25, a)
    packs(False); p = find(GREEN); click(*p, 2); q = find(CYAN); click(*q, 2); shot("off"); leave(False); a = floor("off"); res("turned off: normal stone again", max(a) < .1, a)
    packs(False); p = find(GREEN); click(549, p[1], 3); shot("ask"); key("Escape", 2); res("delete asks first", bool(find(GREEN))); click(549, p[1], 3); click(400, 437, 6); shot("deleted"); res("deleted", find(GREEN) is None and bool(find(CYAN)))
    key("Escape", 2); key("Escape", 2); lockin()
except Exception as e: res("packs script", False, traceback.format_exc()[-700:]); shot("packs_fail")
print("STORAGE", pg.evaluate("async()=>{const o=[];for(const x of await indexedDB.databases()){const db=await new Promise(a=>{const q=indexedDB.open(x.name);q.onsuccess=()=>a(q.result);q.onerror=()=>a(null)});if(!db)continue;let n=0;for(const s of db.objectStoreNames){const k=await new Promise(a=>{const q=db.transaction(s).objectStore(s).getAllKeys();q.onsuccess=()=>a(q.result)});n+=k.filter(y=>/BigYellow/.test(JSON.stringify(y))).length}o.push(x.name+': '+n);db.close()}return o}"), flush=True)
try: # every settings page, then walk
    for i in range(4):
        if lockin(): break
        key("Escape", 1.5)
    docmd("/tp @s 0.5 200 0.5 0 0", "eleported")
    for nm, x, y in (("online", 876, 117), ("skin", 400, 290), ("sound", 876, 290), ("video", 400, 362), ("controls", 876, 362), ("language", 400, 435), ("chat", 876, 435), ("packs", 400, 507), ("access", 876, 507), ("credits", 400, 578)):
        docmd("/tp @s 0.5 200 0.5 0 0", "eleported"); free(); wait(1.5); click(*C["POPT"], 2.5); n = len(logs); click(x, y, 3); shot("s_" + nm); bad = [l[:160] for l in logs[n:] if "xception" in l]
        for i in range(3): key("Escape", 1.2)
        lockin(); a = pos(); pg.keyboard.down("w"); wait(.6); pg.keyboard.up("w"); wait(.4); p2 = pos(); res("settings page " + nm + ", then walking", a and p2 and a != p2, bad[:1])
except Exception: res("settings script", False, traceback.format_exc()[-500:])
try: # a data pack in a new world
    lockin(); free(); wait(2); click(640, C["SAVE"], 2); click(408, 432, 14) if V == "oneclient" else wait(14); click(*C["SP"], SPW); click(950, 592, 6); click(640, 281, 6); shot("dp0"); click(1000, 40, 3); click(640, 320, 5); shot("dp1")
    imp("MyData.zip", 7); p = find(GREEN); click(*p, 2.5); shot("dp2"); click(880, 672, 30); click(270, 40, 3); click(640, 257, 1); click(640, 257, 1); n0 = len(logs); click(402, 671, 5); shot("dp3")
    until_world(120); wait(4); lockin(); n = len(logs); ran = any("DATAPACK-WORKS" in l for l in logs[n0:]); g = docmd("/function test:hello", "DATAPACK-WORKS", 3); res("a data pack in a new world", ran and g, (ran, g)); shot("dp4")
except Exception: res("data pack script", False, traceback.format_exc()[-500:]); shot("dp_fail")
print("page errors:", errs(), [l for l in logs if l.startswith("PAGEERR")][:5], flush=True); sys.stdout.flush(); os._exit(0)
# U9
# U9, again
