# varied long play: MIN minutes; every round does another thing and checks it
import time,random,glob as _g,traceback
def rss():
    t=0
    for p in _g.glob('/proc/[0-9]*/status'):
        try:
            s=open(p).read()
            if 'chrome' in s[:40]: t+=int(re.search(r'VmRSS:\s+(\d+)',s).group(1))
        except Exception: pass
    return t//1024
cd=c.new_cdp_session(pg)
def heap(): cd.send('HeapProfiler.collectGarbage'); return round(cd.send('Runtime.getHeapUsage')['usedSize']/1e6)
def fpsn(): return pg.evaluate("()=>new Promise(r=>{let n=0,t=performance.now();(function f(){n++;const d=performance.now()-t;d>5000?r(Math.round(n/d*1000)):requestAnimationFrame(f)})()})")
def ask(cmd,pat,w=1.5):
    n=len(logs); say(cmd,w); m=[re.search(pat,l) for l in logs[n:]]; m=[x for x in m if x]; return m[-1] if m else None
def look(y,p): say('/tp @s ~ ~ ~ %d %d'%(y,p),.7)
def iff(cond): 
    n=len(logs); say('/execute %s run say YES-IT-IS'%cond,1.2); return any('] YES-IT-IS' in l for l in logs[n:])
def slot(i): key(str(i),.3)
def g(x,y,w=.6): click(3*(125+x+8),3*(37+y+8),w)
def base(mode='survival'):
    lockin(); say('/execute in minecraft:overworld run tp @s 0.5 150 0.5 0 30',3); say('/gamemode '+mode,.6); say('/effect give @s instant_health 1 5 true',.4)
def hold(b,s): pg.mouse.down(button=b); wait(s); pg.mouse.up(button=b); wait(.4)
def a_mine():
    say('/clear',.4); say('/give @s diamond_pickaxe',.4); say('/setblock ~ ~ ~2 stone',.5); look(0,30); slot(1); hold('left',4 if SLOW else 2.5); return iff('if block ~ ~ ~2 air')
def a_build():
    say('/fill ~-2 ~ ~1 ~2 ~2 ~4 air',.4); say('/clear',.4); say('/give @s cobblestone 16',.4); look(0,45); slot(1); hold('right',.2); return iff('if block ~ ~ ~1 cobblestone') or iff('if block ~ ~ ~2 cobblestone')
def a_craft():
    say('/fill ~-2 ~ ~1 ~2 ~2 ~4 air',.4); say('/clear',.4); say('/give @s oak_log 1',.5); pg.mouse.move(640,360); key('e',1.5); g(8,142); g(98,18); g(154,28); g(26,142); shot('L_craft'); key('Escape',1); lockin(); return bool(ask('/clear @s oak_planks 0',r'(?:Found|found) 4'))or iff('if items entity @s container.* oak_planks')
def a_eat():
    say('/clear',.4); say('/give @s bread 5',.4); say('/effect give @s hunger 8 200 true',9); a=ask('/data get entity @s foodLevel',r'data: (\d+)'); slot(1); look(0,-40); hold('right',3.5 if SLOW else 2.5); z=ask('/data get entity @s foodLevel',r'data: (\d+)'); return a and z and int(z.group(1))>int(a.group(1))
def a_sleep():
    say('/fill ~-2 ~ ~1 ~2 ~2 ~4 air',.4); say('/clear',.4); say('/time set midnight',.6); say('/setblock ~ ~ ~2 white_bed[part=foot,facing=south]',.3); say('/setblock ~ ~ ~3 white_bed[part=head,facing=south]',.5); say('/kill @e[type=!player,distance=..20]',.5); look(0,35); hold('right',.2); wait(1.5); shot('L_sleep'); wait(9); lockin(); m=pg.evaluate('0'); r=ask('/data get entity @s respawn',r'(0|dimension|pos)'); shot('L_woke'); say('/fill ~-2 ~ ~1 ~2 ~2 ~4 air',.4); say('/time set day',.4); return bool(r)
def a_chest():
    say('/fill ~-2 ~ ~1 ~2 ~2 ~4 air',.4); say('/clear',.4); say('/setblock ~ ~ ~2 chest',.4); say('/give @s gold_ingot 7',.4); pg.mouse.move(640,360); wait(.3); look(0,30); hold('right',.2); wait(1); pg.keyboard.down('Shift'); g(8,142); pg.keyboard.up('Shift'); shot('L_chest'); key('Escape',1); lockin(); return iff('if items block ~ ~ ~2 container.* gold_ingot')
def a_boat():
    say('/gamemode creative',.4); say('/fill -8 148 -8 8 148 20 glass',.6); say('/fill -5 149 -5 5 149 18 water',.6); say('/summon oak_boat ~ ~ ~1 {Tags:["b"]}',.6); say('/ride @s mount @e[tag=b,limit=1,sort=nearest]',1); p=pos(); pg.keyboard.down('w'); wait(4); pg.keyboard.up('w'); q=pos(); shot('L_boat'); say('/ride @s dismount',.5); say('/kill @e[tag=b]',.4); say('/execute in minecraft:overworld run fill -8 149 -8 8 149 20 stone',.5); return p and q and abs(q[2]-p[2])>3 and q[1]>148.5
def a_walk():
    say('/gamemode creative',.4); say('/spreadplayers ~ ~ 0 %d false @s'%random.choice([80,200,400]),7); p=pos(); 
    for i in range(3):
        pg.mouse.move(640+random.randint(-200,200),360+random.randint(-40,40),steps=6); pg.keyboard.down('w'); pg.keyboard.down('Control')
        for j in range(8): pg.keyboard.press(' ',delay=90); wait(.7)
        pg.keyboard.up('Control'); pg.keyboard.up('w')
    q=pos(); return p and q and (abs(q[0]-p[0])+abs(q[2]-p[2]))>2
def arrive(d): # the game makes the destination first, then moves you
    e=time.time()+70
    while time.time()<e:
        lockin()
        if iff('if dimension minecraft:'+d): return True
        wait(3)
    return False
def a_nether():
    say('/gamemode creative',.4); say('/execute in minecraft:the_nether run tp @s %d 75 %d'%(random.randint(-150,150),random.randint(-150,150)),8); r=arrive('the_nether'); shot('L_nether'); return r
def a_end():
    say('/gamemode creative',.4); say('/execute in minecraft:the_end run tp @s 0 90 30',8); r=arrive('the_end'); shot('L_end'); return r
def a_die():
    say('/gamemode survival',.4); n=len(logs); say('/kill',4); shot('L_dead'); click(640,426,8); lockin(); h=ask('/data get entity @s Health',r'data: ([\d.]+)',2) or ask('/data get entity @s Health',r'data: ([\d.]+)',2); return bool(h) and float(h.group(1))>5
def a_video():
    esc(2)
    if locked(): free(); wait(2)
    click(*C['POPT'],3); shot('L_opt'); click(VID[0],VID[1],3); shot('L_video'); pg.mouse.move(640,400); pg.mouse.wheel(0,300); wait(1); pg.mouse.wheel(0,-300); wait(.5); key('Escape',1.5); key('Escape',1.5); key('Escape',2); lockin(); return True
CM=['/weather rain','/weather clear','/xp add @s 30','/enchant @s sharpness','/effect give @s speed 5 1','/summon pig ~ ~ ~3','/particle minecraft:flame ~ ~1 ~2 1 1 1 0 50','/playsound minecraft:block.bell.use master @s','/title @s actionbar "hello"','/locate structure minecraft:village_plains','/time query gametime','/seed','/difficulty easy','/give @s diamond 3']
def a_cmds():
    for x in random.sample(CM,10): say(x,.8)
    return docmd('/say commands-done','commands-done',2)
SLOW=True
VID=(400,362)
say('/gamemode creative',.6); say('/tp @s 0.5 160 0.5',6); say('/fill -8 149 -8 8 149 20 stone',1); 
T=time.time(); k=0; out=[]; res={}; acts=[a_mine,a_build,a_craft,a_eat,a_chest,a_walk,a_sleep,a_boat,a_cmds,a_nether,a_die,a_walk,a_video,a_end,a_walk]
try: MIN
except NameError: MIN=45
while time.time()-T<MIN*60:
    f=acts[k%len(acts)]; k+=1; base()
    try: ok=bool(f())
    except Exception as e: ok=False; logs.append('ACT '+f.__name__+' '+repr(e)[:200])
    r=res.setdefault(f.__name__[2:],[0,0]); r[0]+=ok; r[1]+=1
    print('ACT',f.__name__[2:],ok,flush=True)
    if not ok: shot('L_fail_'+f.__name__[2:])
    m=(time.time()-T)/60
    if not out or m-out[-1][0]>=5: out.append((round(m,1),heap(),rss(),fpsn()))
    print('min, MB page, MB Chrome, fps: '+str(out)+'\n'+str(res)+'\nERRS '+str(errs())+'\nrounds %d\n'%k,flush=True)
    if errs() or pg.evaluate("!!document.querySelector('._eaglercraftX_crash_element')"): break
base('creative'); al=docmd('/say long-play-done','long-play-done',4); shot('long'); print('alive=%s page errors in log: %s\n'%(al,[l for l in logs if l.startswith('PAGEERR')][:3]))
