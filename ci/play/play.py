"""Plays the finished HTML in Chrome by itself: python3 play.py <version> <page folder> <checks|long>. No accounts, no outside servers."""
import base64, functools, glob, http.server, json, os, sys, threading, time, traceback
from playwright.sync_api import sync_playwright
V, DIR, MODE = sys.argv[1], os.path.abspath(sys.argv[2]), sys.argv[3]; HERE = os.path.dirname(os.path.abspath(__file__))
U = dict(SP=(640,353), MP=(640,425), OP=(490,605), EP=(790,605), BACK=233, POPT=(480,377), SAVE=521)
C = {"premade": U, "26.4": U, "lunar": {**U, "BACK": 251, "POPT": (480,395), "SAVE": 467},
     "dawn": dict(SP=(640,284), MP=(640,350), OP=(640,548), EP=(640,482), BACK=260, POPT=(640,449), SAVE=575),
     "oneclient": dict(SP=(640,372), MP=(640,435), OP=(526,561), EP=(37,37), BACK=251, POPT=(480,395), SAVE=467)}[V]
BACK = C["BACK"]; SPW = 14; MARK = "102 152 102" if MODE == "checks" else "4 153 4"
class H(http.server.SimpleHTTPRequestHandler):
    def log_message(s, *a): pass
threading.Thread(target=http.server.ThreadingHTTPServer(("127.0.0.1", 8123), functools.partial(H, directory=DIR)).serve_forever, daemon=True).start()
page = os.path.basename(glob.glob(DIR + "/*.html")[0]); sys.argv[1] = page
p = sync_playwright().start()
b = p.chromium.launch(headless=True, channel="chromium", args=["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist"])
c = b.new_context(viewport={"width": 427, "height": 240}); posts = []; logs = []
for site in ("eaglercraft.online", "chromiumclient.com"): c.route(f"https://{site}/**", lambda r: r.fulfill(status=404, headers={"Access-Control-Allow-Origin": "*"}, body=""))
c.add_init_script("(()=>{window.__errs=[];addEventListener('error',e=>{if(window.__errs.length<4)window.__errs.push(String(e.error&&e.error.stack||e.message))})})()")
pg = c.new_page(); pg.set_default_timeout(150000)
# All positions are for 1280x720. A runner without a graphics card draws 1 picture a second at that size, and about 40 at a third of it (same layout).
move0 = pg.mouse.move; pg.mouse.move = lambda x, y, **k: move0(x / 3, y / 3, **k)
pg.on("console", lambda m: logs.append(m.text[:300])); pg.on("pageerror", lambda e: (logs.append("PAGEERR " + str(e)[:300]), print("PAGEERR", str(e)[:600], flush=True)))
def wait(s): pg.wait_for_timeout(int(s * 1000))
def pic(q, n): print("PIC", n, base64.b64encode(q.screenshot(type="jpeg", quality=45)).decode(), flush=True)
def shot(n): pic(pg, n)
def click(x, y, w=1.5): pg.mouse.move(x, y); wait(.25); pg.mouse.down(); wait(.2); pg.mouse.up(); wait(w)
def key(k, w=.6): pg.keyboard.down(k); wait(.2); pg.keyboard.up(k); wait(w)
def errs(): return pg.evaluate("window.__errs")
def esc(w=3):
    if pg.evaluate("()=>!!document.pointerLockElement"): pg.evaluate("()=>document.exitPointerLock()"); wait(w)
    else: key("Escape", w)
def run(f):
    n = len(logs); t = time.time()
    try: exec(compile(open(HERE + "/" + f).read(), f, "exec"), globals())
    except Exception: print("RESULT FAIL script", f, traceback.format_exc()[-900:], flush=True); shot("fail_" + f)
    for l in logs[n:]:
        if l.startswith(("M", "ERRS", "VID", "damaging", "ACT ")) and l[1:2] in "0123456789ERIC " or l.startswith("damaging"): print("LOG", l, flush=True)
    print("DONE", f, round(time.time() - t), "s", flush=True)
exec(open(HERE + "/helpers.py").read(), globals())
def until_menu(first=False):
    e = time.time() + 240; n = len(logs)
    while time.time() < e and not any("gui.png-atlas" in l for l in logs[n:]): wait(2)
    wait(20)
def start():
    pg.goto("http://127.0.0.1:8123/" + page); until_menu()
start(); shot("start"); click(790, 221, 1); key("End", .3)
for i in range(18): key("Backspace", .05)
typ("maz_35"); click(640, 605, 9)
if V == "oneclient": click(640, 574, 3); click(1168, 99, 6)
shot("menu"); print("RESULT", "PASS" if not errs() else "FAIL", "first start", errs(), flush=True)
def newworld():
    global n0
    click(*C["SP"], SPW + 6); click(640, 281, 6); click(640, 258, 1); click(640, 258, 1.5); shot("create"); n0 = len(logs); t = time.time(); click(402, 671, 2); r = until_world(240); lockin()
    ok = docmd("/say in-the-world", "in-the-world", 4); print("RESULT", "PASS" if ok else "FAIL", "new world, %d s" % (time.time() - t), flush=True); shot("world")
newworld()
def again(k):
    """closes the page, opens it again and goes back into the world"""
    global n0
    esc(3)
    if locked(): free(); wait(2)
    click(640, C["SAVE"], 15); start(); e0 = errs(); click(640, 605, 9); click(*C["SP"], SPW); n0 = len(logs); click(640, 186, 1); click(400, 592, 25); lockin()
    ok = docmd("/execute if block %s diamond_block if items entity @s container.* emerald run say STILL-HERE" % MARK, "STILL-HERE", 5); print("RESULT", "PASS" if ok and not errs() else "FAIL", "start and world again", k, e0, errs(), flush=True); shot("again%s" % k)
if MODE == "checks":
    docmd("/tp @s 100 150 98 0 0", "eleported"); docmd("/fill 92 149 90 108 149 106 stone", "illed"); docmd("/tp @s 100 150 98 0 0", "eleported")
    docmd("/setblock %s diamond_block" % MARK, "hanged the block"); 
    run("mouse13.py"); run("menus.py")
    docmd("/setblock %s diamond_block" % MARK, "hanged the block"); docmd("/give @s emerald 3", "merald")
    for k in (1, 2, 3): again(k)
    run("saving.py")
else:
    docmd("/setblock %s diamond_block" % MARK, "hanged the block")
    run("long.py")
    docmd("/clear", "e"); docmd("/give @s emerald 3", "merald"); docmd("/tp @s 0.5 150 0.5", "eleported"); docmd("/setblock %s diamond_block" % MARK, "e"); again("after the long play")
print("page errors:", errs(), [l for l in logs if l.startswith("PAGEERR")][:5], flush=True)
print("\n".join(l for l in logs if "/ERROR" in l or "/FATAL" in l)[-3000:]); sys.stdout.flush(); os._exit(0)
# U8
# U9
