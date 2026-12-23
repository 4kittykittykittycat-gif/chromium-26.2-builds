"""Joins a real Minecraft 26.2 server (Mojang's own server.jar) with the finished HTML, in Chrome.
Twice without login (offline mode), and once with encryption: a pretend session service on this machine
checks that the browser and the server worked out the same key. No real accounts, tokens or servers are used."""
import glob, http.server, functools, json, os, subprocess, sys, threading, time, urllib.parse
from playwright.sync_api import sync_playwright
W = os.path.abspath("work"); OUT = os.path.abspath("result"); os.makedirs(OUT, exist_ok=True)
V = os.environ.get('V', 'premade')
MP, LEAVE = {'dawn': (350, (543,)), 'oneclient': (435, (467, 449)), 'lunar': (425, (467, 449)), 'premade': (425, (521,))}[V] # where the buttons are
joins = {}; results = []; PF = 88 # pack format of 26.2
UID = "069a79f444e94726a5befca90e38aaf5"[::-1]

class Session(http.server.BaseHTTPRequestHandler):
    def log_message(s, *a): pass
    def do_GET(s):
        print("api", s.command, s.path[:200], flush=True)
        u = urllib.parse.urlparse(s.path); q = dict(urllib.parse.parse_qsl(u.query)); body = b"{}"; code = 200
        if u.path.endswith(("/hasJoined", "/verify")):
            for i in range(100): # the page's answer is read a moment later
                if joins.get("digest"): break
                time.sleep(.1)
            ok = joins.get("digest") and q.get("serverId") == joins["digest"]
            joins["server"] = q.get("serverId"); print("hasJoined", q.get("username"), "same key:", bool(ok), flush=True)
            if ok: body = json.dumps({"id": UID, "name": q["username"], "properties": []}).encode()
            else: code, body = 204, b""
        elif s.command == "GET": # the list of services newer servers ask for first
            H = "http://127.0.0.1:9901/session/minecraft/"
            def group(names): m = {n: {"uri": H + n, "validUris": [H + n]} for n in names}; return {"endpoints": m, **m}
            g = group(["verify", "hasJoined", "hasJoinedServer", "join", "joinServer", "profile", "getProfile", "getTexture", "getPublicKeys", "publicKeys", "blockedServers", "getBlockedServers"])
            d = {k: g for k in ("authentication", "session", "player", "profiles", "telemetry", "signaling")}; d["product"] = "minecraft"
            body = json.dumps({"environment": "test", "product": "minecraft", "discovery": d, **{k: g for k in ("authentication", "session")}}).encode()
        s.send_response(code); s.send_header("Content-Type", "application/json"); s.send_header("Content-Length", str(len(body))); s.end_headers(); s.wfile.write(body)
    do_POST = do_GET
threading.Thread(target=http.server.ThreadingHTTPServer(("127.0.0.1", 9901), Session).serve_forever, daemon=True).start()

class Files(http.server.SimpleHTTPRequestHandler):
    def log_message(s, *a): pass
threading.Thread(target=http.server.ThreadingHTTPServer(("127.0.0.1", 8123), functools.partial(Files, directory=W + "/page")).serve_forever, daemon=True).start()

class Server:
    def __init__(s, name, port, online, extra=""):
        d = s.d = f"{W}/{name}"; os.makedirs(d, exist_ok=True); s.log = d + "/out.log"
        open(d + "/eula.txt", "w").write("eula=true\n")
        open(d + "/server.properties", "w").write(f"server-port={port}\nserver-ip=127.0.0.1\nonline-mode={'true' if online else 'false'}\nlevel-type=minecraft\\:flat\nview-distance=5\nsimulation-distance=4\nmotd=Test {name}\nspawn-protection=0\nenforce-secure-profile=false\nwhite-list=false\nenforce-whitelist=false\npause-when-empty-seconds=0\ngamemode=creative\ndifficulty=peaceful\n{extra}")
        api = "http://127.0.0.1:9901"
        props = [f"-Dminecraft.api.{k}.host={api}" for k in ("auth", "account", "session", "services", "profiles", "discovery")] + ["-Dminecraft.api.env=custom"] if online else []
        s.p = subprocess.Popen(["java", "-Xmx1500m", *props, "-jar", W + "/server.jar", "nogui"], cwd=d, stdin=subprocess.PIPE, stdout=open(s.log, "w"), stderr=subprocess.STDOUT, text=True)
    def text(s): return open(s.log, errors="replace").read()
    def wait(s, t, secs=60, at=0):
        e = time.time() + secs
        while time.time() < e:
            if t in s.text()[at:]: return True
            pg.wait_for_timeout(500) if "pg" in globals() else time.sleep(.5)
        return False
    def say(s, c): s.p.stdin.write(c + "\n"); s.p.stdin.flush()

off = Server("offline", 25570, False); print(off.d, "started:", off.wait("Done (", 240), flush=True)

P = sync_playwright().start()
b = P.chromium.launch(headless=True, channel="chromium", args=["--disable-gpu-vsync", "--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist"])
c = b.new_context(viewport={"width": 427, "height": 240}); logs = []
c.add_init_script(r"""(()=>{const R=window.WebSocket;function F(u,p){u=String(u);if(/sslip\.io/.test(u))u='ws://127.0.0.1:5001/';return p?new R(u,p):new R(u)}
F.prototype=R.prototype;F.CONNECTING=0;F.OPEN=1;F.CLOSING=2;F.CLOSED=3;R.prototype.constructor=F;window.WebSocket=F;window.__errs=[];addEventListener('error',e=>window.__errs.push(String(e.error&&e.error.stack||e.message)))})()""")
for site in ("eaglercraft.online", "chromiumclient.com"): c.route(f"https://{site}/**", lambda r: r.fulfill(status=404, body=""))
pg = c.new_page(); pg.set_default_timeout(150000)
pg.on("console", lambda m: logs.append(m.text[:400])); pg.on("pageerror", lambda e: logs.append("PAGEERR " + str(e)[:400]))
def wait(s): pg.wait_for_timeout(int(s * 1000))
def shot(n):
    pg.screenshot(path=f"{OUT}/{n}.png")
    import base64; print("PIC", n, base64.b64encode(pg.screenshot(type="jpeg", quality=60)).decode(), flush=True)
def click(x, y, w=1.5): # positions are for 1280x720; the runner draws a third of that, with the same layout
    pg.mouse.move(x / 3, y / 3); wait(.25); pg.mouse.down(); wait(.15); pg.mouse.up(); wait(w)
def key(k, w=.6): pg.keyboard.down(k); wait(.15); pg.keyboard.up(k); wait(w)
def typ(s):
    for ch in s: pg.keyboard.press(ch, delay=50); wait(.05)
def fps(tag): print("fps", tag, pg.evaluate("()=>new Promise(r=>{let n=0,t=performance.now();(function f(){n++;const d=performance.now()-t;d>8000?r((n/d*1000).toFixed(1)):requestAnimationFrame(f)})()})"), flush=True)
def check(name, ok): results.append((name, bool(ok))); print("RESULT", "PASS" if ok else "FAIL", name, flush=True)

def start(first):
    del logs[:]
    pg.goto("http://127.0.0.1:8123/" + os.path.basename(glob.glob(W + "/page/*.html")[0]))
    e = time.time() + 240
    while time.time() < e and not any("gui.png-atlas" in l for l in logs): wait(2)
    wait(25)
    if not first: return
    fps("start"); shot("00-start"); click(790, 221, 1); key("End", .3)
    for i in range(18): key("Backspace", .05)
    typ("maz_35"); click(640, 605, 9)
    if V == "oneclient": click(640, 574, 3); click(1168, 99, 6)
    shot("00-menu")
start(True)
click(640, MP, 4); click(403, 484, .6); click(403, 564, 6); shot("01-servers")

def join(addr, srv, tag, look=12):
    at = len(srv.text()); click(640, 593, 2)
    for i in range(30): key("Backspace", .03)
    typ(addr); shot(tag + "-address"); key("Enter", 1)
    ok = srv.wait("joined the game", 60, at); wait(look)
    if look > 9: fps(tag); shot(tag + "-world")
    return ok
def leave(srv, tag):
    at = len(srv.text())
    click(640, 300, 1); pg.evaluate("()=>document.exitPointerLock()"); wait(3); shot(tag + "-pause"); 
    for y in LEAVE:
        click(640, y, 5)
        if V == 'oneclient': click(405, 435, 4) # its Confirm Disconnect asks first
        if srv.wait("left the game", 6, at): break
    shot(tag + "-left"); return srv.wait("left the game", 12, at)

for n in (1, 2):
    check(f"offline server, join {n}", join("offline.test", off, f"1{n}-offline"))
    at = len(off.text()); key("t", 1); typ("hello server"); key("Enter", 2); check(f"chat reaches the server, join {n}", off.wait("<maz_35> hello server", 10, at))
    if n == 1:
        off.say("say hello player"); wait(2); shot("11-offline-chat")
    check(f"leave {n}", leave(off, f"1{n}-offline"))
join("offline.test", off, "13-offline"); pg.mouse.move(640 / 3, 120); wait(.5); off.say("kick maz_35 Testing the kick message"); wait(5); shot("13-kicked")

# ten times in and out: nothing of the last visit may stay
click(640, 480 if V == "dawn" else 449, 4); good = 0 # Dawn has a Reconnect button above it
for n in range(10):
    ok = join("offline.test", off, "14", 5)
    if n == 8: off.say('title maz_35 times 0 9999 0'); off.say('title maz_35 title "OLD TITLE"'); off.say("say OLD CHAT"); wait(2); shot("14-title")
    if n == 9: wait(4); shot("14-tenth"); pg.keyboard.down("Tab"); wait(1); shot("14-tab"); pg.keyboard.up("Tab"); off.say("list"); wait(1)
    good += ok and leave(off, "14")
check(f"in and out ten times ({good})", good == 10 and "There are 1 of" in off.text())

# a server with its own resource pack: No, Yes, and a pack that isn't there
import hashlib, struct, zipfile, zlib
def png(rgb):
    ch = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 2, 0, 0, 0)) + ch(b"IDAT", zlib.compress((b"\0" + bytes(rgb) * 16) * 16)) + ch(b"IEND", b"")
with zipfile.ZipFile(W + "/page/pack.zip", "w") as z:
    z.writestr("pack.mcmeta", '{"pack":{"description":"Server pack","min_format":%d,"max_format":%d}}' % (PF, PF)); z.writestr("assets/minecraft/textures/block/stone.png", png((255, 0, 255)))
sha = hashlib.sha1(open(W + "/page/pack.zip", "rb").read()).hexdigest()
def pink():
    import io
    from PIL import Image
    im = Image.open(io.BytesIO(pg.screenshot())).convert("RGB"); return sum(1 for r, g, bl in im.getdata() if r > 90 and bl > 90 and g < 60) / (im.width * im.height)
def pack(tag, url, sha, tabs):
    off.p.terminate(); off.p.wait(30)
    s = Server("pack-" + tag, 25570, False, f"resource-pack={url.replace(':', chr(92) + ':')}\nresource-pack-sha1={sha}\n"); globals()["off"] = s; s.wait("Done (", 240)
    wait(60 if V == "premade" else 0) # it reloads its resources after a server with a pack
    at = len(s.text()); click(640, 593, 2)
    for i in range(30): key("Backspace", .03)
    typ(tag + ".test"); key("Enter", 9); shot(f"15-{tag}-question")
    for i in range(tabs): key("Tab", .4)
    key("Enter", 1); ok = s.wait("joined the game", 60, at); wait(10)
    s.say("execute at maz_35 run fill ~-8 ~-1 ~-8 ~8 ~-1 ~8 stone"); s.say("execute as maz_35 at maz_35 run tp s ~ ~ ~ 0 60"); wait(9); shot(f"15-{tag}-world")
    v = pink(); print("pink", tag, round(v, 2), flush=True); ok2 = leave(s, f"15-{tag}"); return ok and ok2, v
U = "http://127.0.0.1:8123/"
ok, v = pack("no", U + "pack.zip", sha, 2); check("server pack: No keeps the normal look", ok and v < .1)
ok, v = pack("yes", U + "pack.zip", sha, 1); check("server pack: Yes loads it", ok and v > .2)
ok, v = pack("broken", U + "nothere.zip", "0" * 40, 1); check("server pack: a failed download still lets you play", ok and v < .1)

# the encrypted login: a pretend account in this page only
start(False); click(640, 605, 9); click(640, MP, 6); shot("19-servers")
off.p.terminate(); on = Server("online", 25571, True); print(on.d, "started:", on.wait("Done (", 240), flush=True)
pg.evaluate("""(id)=>{const w=globalThis.wispcraft; w.authstore.yggToken='test-token'; w.authstore.user=w.authstore.user||{name:'maz_35'};
 const f=globalThis.fetch; globalThis.fetch=function(u,o){u=String(u&&u.url||u);
  if(u.includes('api.minecraftservices.com/minecraft/profile'))return Promise.resolve(new Response(JSON.stringify({id:id,name:'maz_35'}),{status:200}));
  if(u.includes('sessionserver.mojang.com/session/minecraft/join')){window.__digest=JSON.parse(o.body).serverId;return Promise.resolve(new Response(null,{status:204}))}
  return f.apply(this,arguments)}}""", UID)
good = 0
for n in range(1, 11): # ten encrypted logins in a row: the old bug hit about 1 in 8
    joins.clear(); pg.evaluate("window.__digest=null"); at = len(on.text()); click(640, 593, 2)
    for i in range(30): key("Backspace", .03)
    typ("online.test"); key("Enter", .1)
    e = time.time() + 60
    while time.time() < e and "joined the game" not in on.text()[at:]:
        d = pg.evaluate("window.__digest")
        if d: joins["digest"] = d
        wait(.1)
    wait(12 if n == 1 else 5)
    same = bool(joins.get("server")) and joins.get("server") == joins.get("digest"); joined = "joined the game" in on.text()[at:]
    at = len(on.text()); key("t", 1); typ(f"hello {n}"); key("Enter", 2); chat = on.wait(f"<maz_35> hello {n}", 10, at)
    if n in (1, 10): shot(f"21-online-{n}")
    left = leave(on, "22-online") if n < 10 else True
    print("online", n, "same key", same, "joined", joined, "chat", chat, "left", left, flush=True); good += same and joined and chat and left
check(f"online server: {good} of 10 encrypted logins, with chat", good == 10)
at = len(on.text()); pg.mouse.move(640 / 3, 120); wait(.5); on.say("kick maz_35 Testing the kick message"); kicked = on.wait("left the game", 15, at); wait(3); shot("23-online-kicked"); check("online server: kicked", kicked)
check("no page errors", not pg.evaluate("window.__errs") and not any(l.startswith("PAGEERR") for l in logs))
open(OUT + "/console.txt", "w").write("\n".join(logs)); open(OUT + "/offline.log", "w").write(off.text()); open(OUT + "/online.log", "w").write(on.text())
print("\n".join(logs[-40:])); print("---- offline server\n" + off.text()[-2500:]); print("---- online server\n" + on.text()[-4000:])
for s in (off, on): s.p.kill()
sys.stdout.flush(); os._exit(0 if all(r[1] for r in results) else 1)
# U12
