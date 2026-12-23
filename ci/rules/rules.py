"""Game rules, commands, screens, light, sound, resizing, background: python3 rules.py <version> <page folder>"""
import os, sys
HERE0 = os.path.dirname(os.path.abspath(__file__)); PLAY = os.path.join(HERE0, "..", "play"); sys.argv.append("checks")
src = open(PLAY + "/play.py").read(); src = src[:src.index("def again(k)")].replace('HERE = os.path.dirname(os.path.abspath(__file__))', 'HERE = os.path.abspath(PLAY)')
src = src.replace("(()=>{window.__errs=[];", "(()=>{const A=window.AudioContext;window.__ac=[];if(A)window.AudioContext=class extends A{constructor(...a){super(...a);window.__ac.push(this)}};window.__errs=[];")
exec(compile(src, "play.py", "exec"), globals())
BACKMIN = 10
def res(n, ok, note=""): print("RESULT", "PASS" if ok else "FAIL", n, note, flush=True)
LOGF = []; pg.on("console", lambda m: LOGF.append(m.text[:4000]))
docmd("/gamemode creative", "ode")
# game rules, commands, screens, light, sound, resizing, background; needs: a creative world, helpers, C, shot, res
import re, time
def iff(cond, w=1.3):
    n = len(logs); say("/execute %s run say YES-IT-IS" % cond, w); return any("] YES-IT-IS" in l for l in logs[n:])
def soon(cond, t=25):
    e = time.time() + t
    while time.time() < e:
        if iff(cond): return True
        wait(1)
    return False
def ask(cmd, pat, w=1.6):
    n = len(logs); say(cmd, w); m = [re.search(pat, l) for l in logs[n:]]; m = [x for x in m if x]; return m[-1] if m else None
def base(mode="creative", pitch=30):
    lockin(); docmd("/tp @s 0.5 201 0.5", "eleported"); docmd("/fill -8 199 -8 8 199 8 stone", "blocks were", 1) if iff("if block 0 199 0 stone") else docmd("/fill -8 199 -8 8 199 8 stone", "ccessfully", 20); say("/fill -7 200 -7 7 206 7 air", .6); say("/kill @e[type=!player,distance=..40]", .6); say("/clear", .4); say("/gamemode " + mode, .4); say("/tp @s 0.5 200 0.5 0 %d" % pitch, 1.2)
def rclick(w=1.5): pg.mouse.down(button="right"); wait(.2); pg.mouse.up(button="right"); wait(w)
def out():
    for i in range(3):
        if locked(): break
        key("Escape", 1); lockin()
def step(name, f):
    if os.environ.get("ONLY") and os.environ["ONLY"] not in name: return
    n = len(LOGF)
    try: r = f(); r = r if isinstance(r, tuple) else (r,); res(name, *r)
    except Exception as e: res(name, False, repr(e)[:200]); shot("r_err"); out()
    c = [i for i, l in enumerate(LOGF[n:]) if "Unreported" in l or "Out of memory" in l]
    if c: wait(40); print("CRASH in", name); print("\n".join(LOGF[n:][max(0, c[0] - 3):c[0] + 70])); sys.stdout.flush(); os._exit(1)
docmd("/tp @s 0.5 202 0.5 0 30", "eleported"); docmd("/fill -8 199 -8 8 199 8 stone", "illed", 12); docmd("/tp @s 0.5 200 0.5 0 30", "eleported"); say("/time set noon", .5); say("/weather clear", .5)
def tabc():
    base(); key("/", 1); typ("gamem"); wait(.8); key("Tab", 1); typ(" sur"); wait(.6); key("Tab", .8); shot("r_tab"); key("Enter", 1.5); return iff("if entity @s[gamemode=survival]")
step("tab completion types /gamemode survival", tabc)
def summon(): base(); say("/summon cow ~ ~ ~4", 1); say("/effect give @s speed 20 2", 1); return iff("if entity @e[type=cow,distance=..12]") and iff("if entity @s[nbt={active_effects:[{id:\"minecraft:speed\"}]}]")
step("/summon and /effect", summon)
def trade():
    base(); say('/summon villager ~ ~ ~2 {NoAI:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"},Offers:{Recipes:[{buy:{id:"minecraft:dirt",count:1},sell:{id:"minecraft:diamond",count:3},maxUses:9}]}}', 1.2); say("/give @s dirt 5", .6)
    pg.mouse.move(640, 360); say("/tp @s ~ ~ ~ 0 12", 1.2); rclick(2); shot("r_trade"); g3(5, 19, 1); pg.keyboard.down("Shift"); g3(220, 38, 1); pg.keyboard.up("Shift"); shot("r_trade2"); key("Escape", 1); out(); return iff("if items entity @s container.* diamond")
def g3(x, y, w=.6): click(3 * ((427 - 276) // 2 + x + 8), 3 * ((240 - 166) // 2 + y + 8), w)
step("trading with a villager", trade)
def book():
    base(); say("/give @s writable_book", .7); key("1", .3); pg.mouse.move(640, 360); wait(.4); rclick(1.5); typ("hello book"); wait(.5); shot("r_book"); click(790, 616, 1.5); out(); return bool(ask("/data get entity @s SelectedItem", r"hello book"))
step("writing in a book", book)
def cmdblock():
    base(); say("/setblock ~ ~ ~2 command_block", .7); pg.mouse.move(640, 360); say("/tp @s ~ ~ ~ 0 30", 1); rclick(2); shot("r_cmdb"); typ("say BLOCK-SPEAKS"); wait(.4); shot("r_cmdb2"); key("Enter", 1.5); out(); n = len(logs); say("/setblock ~1 ~ ~2 redstone_block", 2); return any("BLOCK-SPEAKS" in l for l in logs[n:])
step("command block", cmdblock)
def tnt(): base(); say("/setblock ~ ~ ~5 obsidian", .4); say("/summon tnt ~3 ~ ~5 {fuse:20}", 1); shot("r_tnt"); wait(2.5); ok = not iff("if block 3 199 5 stone"); shot("r_tnt2"); say("/fill -8 199 -8 8 199 8 stone", .8); return ok
step("TNT blows a hole, and the hole shows", tnt)
def fire(): base("survival"); say("/give @s shield", .5); say("/item replace entity @s weapon.offhand with shield", .5); say("/clear @s shield 1", .1) if False else None; pg.mouse.down(button="right"); wait(1); shot("r_shield"); say2 = None; pg.mouse.up(button="right"); say("/summon fireball ~ ~4 ~6 {Motion:[0.0,-0.4,0.0],ExplosionPower:1}", 3); shot("r_fireball"); a = not iff("unless block 0 199 6 stone") ; say("/fill -8 199 -8 8 199 8 stone", .8); say("/summon lingering_potion ~ ~2 ~4 {Item:{id:\"minecraft:lingering_potion\",count:1,components:{\"minecraft:potion_contents\":{potion:\"minecraft:swiftness\"}}}}", 2); shot("r_linger"); return iff("if entity @e[type=area_effect_cloud]"), "fireball hole: %s" % (not a)
step("shield, fireball, lingering potion", fire)
def water(): base(); say("/fill -3 200 3 3 200 7 glass", .5); say("/fill -2 200 4 2 200 6 air", .5); say("/setblock -2 200 5 water", 6); shot("r_water"); return iff("if block 1 200 5 water")
step("water flows", water)
def crops(): base(); say("/fill -2 199 2 2 199 5 farmland[moisture=7]", .5); say("/fill -2 200 2 2 200 5 wheat[age=0]", .5); say("/gamerule random_tick_speed 300", 20); shot("r_crops"); ok = not iff("if block 0 200 3 wheat[age=0]"); say("/gamerule random_tick_speed 3", .5); say("/fill -8 199 -8 8 199 8 stone", .8); return ok
step("crops grow", crops)
def torch():
    base(); say("/time set midnight", .5); say("/tp @s 0.5 203 -6 0 25", 1); wait(1); shot("r_dark"); a = bright(); say("/fill -1 200 0 0 200 0 torch", 3); shot("r_torch"); b2 = bright(); say("/fill -1 200 0 0 200 0 air", 3); shot("r_dark2"); c2 = bright(); say("/time set noon", .5); return b2 > a * 1.15 and abs(c2 - a) < a * .15, (a, b2, c2)
def bright():
    import io
    from PIL import Image
    im = Image.open(io.BytesIO(pg.screenshot())).convert("L"); w, h = im.size; im = im.crop((w // 4, h // 2, 3 * w // 4, int(h * .8))); d = list(im.getdata()); return round(sum(d) / len(d), 1)
step("torch light across a chunk border, and dark again without", torch)
def recipe(): base("survival"); say("/recipe give @s *", 2); say("/give @s oak_log 3", .6); pg.mouse.move(640, 360); key("e", 1.5); shot("r_inv"); click(3 * (125 + 104 + 10), 3 * (37 + 61 + 9), 2); shot("r_recipes"); key("Escape", 1); out(); say("/advancement grant @s everything", 6); key("l", 3); shot("r_adv"); pg.mouse.move(640, 360); pg.mouse.wheel(0, 200); wait(1); shot("r_adv2"); key("Escape", 1); out(); return locked() and docmd("/say after-advancements", "after-advancements", 3)
step("recipe book and advancements open and close", recipe)
def mobs(): base(); say("/summon pig ~2 ~ ~3 {Tags:[\"p\"]}", 1); a = ask("/data get entity @e[tag=p,limit=1] Pos", r"data: \[(.*?)\]"); wait(60); b2 = ask("/data get entity @e[tag=p,limit=1] Pos", r"data: \[(.*?)\]"); return bool(a and b2 and a.group(1) != b2.group(1)), (a and a.group(1)[:40], b2 and b2.group(1)[:40])
step("animals walk around", mobs)
def speed():
    def gt(): n = len(logs); say("/time query gametime", 0); t = time.time(); wait(1); l = [m.group(1) for x in logs[n:] for m in [re.search(r"(\d+) tick", x)] if m]; return t, int(l[-1]) if l else None
    base(); a = gt(); wait(60); b2 = gt(); v = (b2[1] - a[1]) / (b2[0] - a[0]) if a[1] and b2[1] else 0; return 18.5 < v < 21.5, "%.1f ticks a second" % v
step("game speed", speed)
def sound(): a = pg.evaluate("()=>JSON.stringify(window.__ac?window.__ac.map(a=>a.state):'?')"); return "running" in a, a
step("sound is on after the first click (state)", sound)
def resize():
    ok = []
    for w, h in ((320, 240), (800, 300), (500, 480), (427, 240)):
        pg.set_viewport_size({"width": w, "height": h}); wait(3); shot("r_size_%d" % w); ok.append(pg.evaluate("()=>{const c=document.querySelector('canvas');return c.clientWidth==innerWidth&&c.clientHeight==innerHeight}"))
    lockin(); return all(ok) and docmd("/say after-resize", "after-resize", 4), ok
step("resizing the window", resize)
def back():
    base("survival"); a = pos(); pg.evaluate("()=>{Object.defineProperty(document,'visibilityState',{configurable:true,get:()=>'hidden'});Object.defineProperty(document,'hidden',{configurable:true,get:()=>true});document.dispatchEvent(new Event('visibilitychange'));window.dispatchEvent(new Event('blur'))}"); wait(BACKMIN * 60)
    pg.evaluate("()=>{delete document.visibilityState;delete document.hidden;document.dispatchEvent(new Event('visibilitychange'));window.dispatchEvent(new Event('focus'))}"); wait(3); shot("r_back"); out(); ok = docmd("/say after-background", "after-background", 4); return ok and pos() == a, "%d minutes" % BACKMIN
step("tab in the background", back)

print("page errors:", errs(), [l for l in logs if l.startswith("PAGEERR")][:5], flush=True); print("CRASHES", [l[:200] for l in logs if "Out of memory" in l or "Unreported" in l][:3]); sys.stdout.flush(); os._exit(0)
# U12
