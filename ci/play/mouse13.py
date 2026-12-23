docmd("/gamemode creative","reative"); docmd("/tp @s 100 150 98 0 0","eleported")
# BACK = y of Back to Game
lockin(); e0=len(errs())
free(); wait(1.5); shot('m1'); a=locked(); r=None
click(640,BACK,.3); wait(2.5); click(640,300,.6); M('1',not a); M('2',locked()); shot('m2')
for i in range(20):
    free(); wait(random.choice([.15,.3,.6])); pg.mouse.move(640,BACK); pg.mouse.down(); wait(.06); pg.mouse.up(); wait(random.choice([.1,.4,1.4])); click(640,300,.1)
wait(2); ok=lockin(); r1=rot(); wait(1); r2=rot(); M('3',ok and r1==r2,'%s %s'%(r1,r2)); shot('m3')
lk=0
for i in range(20):
    key('e',.35); f=not locked(); key('e' if i%2 else 'Escape',.5); 
    if not locked(): click(640,300,.4)
    lk+= f and locked()
for i in range(5):
    key('t',.5); f=not locked(); key('Escape',.6)
    if not locked(): click(640,300,.4)
    lk+= f and locked()
M('4',lk>=25,'%d of 25'%lk); shot('m4')
p0=pos(); lockin(); pg.keyboard.down('w'); wait(.6); key('e',.6); pg.keyboard.up('w'); wait(.3); key('e',.5); lockin(); p1=pos(); wait(1.5); p2=pos(); M('7',p1==p2,'%s %s %s'%(p0,p1,p2))
logs.append('MERR '+str(errs()[e0:]))
def slot():
    n=len(logs); say('/data get entity @s SelectedItemSlot',1.3); t=[l for l in logs[n:] if 'entity data' in l]; return int(re.findall(r'data: (\d+)',t[-1])[0]) if t else None
e0=len(errs())
# M5
docmd('/gamemode survival','urvival'); lockin(); say('/kill @s',3); shot('m5a'); a=locked(); free(); wait(2); shot('m5b'); click(640,426,5); r=lockin(); M('5',(not a) and r,'locked on death screen %s, after respawn %s'%(a,r)); docmd('/gamemode creative','reative')
# M7b/M6: another tab while W is held
lockin(); p0=pos(); lockin(); pg.keyboard.down('w'); wait(.5); q=c.new_page(); q.goto('about:blank'); q.bring_to_front(); wait(4); pg.evaluate("()=>{window.dispatchEvent(new Event('blur'));document.exitPointerLock()}"); q.close(); pg.bring_to_front(); wait(1); shot('m6'); pg.keyboard.up('w'); key('Escape',1); r=lockin(); p1=pos(); wait(1.5); p2=pos(); M('6',r and p1==p2,'%s %s'%(p1,p2))
# M8
lockin(); key('F11',3); shot('m8a'); f=pg.evaluate("()=>[!!document.fullscreenElement,innerWidth,innerHeight]"); r1=lockin(); key('F11',3); r2=lockin(); shot('m8b'); M('8',r1 and r2,str(f))
# M9 dimension change keeps the lock
lockin(); say('/execute in minecraft:the_nether run tp @s 0 100 0',8); r1=lockin(); say('/execute in minecraft:overworld run tp @s 100 150 98',6); r2=lockin(); M('9',r1 and r2)
# M10
free(); pg.evaluate("()=>{window.__refuse=true;window.__asks=0}"); wait(1.5); click(640,BACK,4); shot('m10'); n1=pg.evaluate("window.__asks"); wait(3); n2=pg.evaluate("window.__asks"); pg.evaluate("()=>{window.__refuse=false}"); wait(1); r=lockin(); M('10',n2-n1<=3 and r,'asked %s then %s'%(n1,n2)); shot('m10b')
# M11 no raw movement
free(); pg.evaluate("""()=>{const o=Element.prototype.requestPointerLock;Element.prototype.requestPointerLock=function(q){if(q&&q.unadjustedMovement)return Promise.reject(new DOMException('no raw','NotSupportedError'));return o.call(this)}}"""); wait(2); click(640,BACK,2); r=lockin(); M('11',r)
def slot():
    n=len(logs); say('/data get entity @s SelectedItemSlot',1.3); t=[l for l in logs[n:] if 'entity data' in l]; return int(re.findall(r'data: (\d+)',t[-1])[0]) if t else None
lockin(); docmd('/tp @s ~ ~1 ~ 0 0','eleported')
def turn(dx,steps):
    lockin(); pg.mouse.move(640,300); wait(.5); a=rot(); lockin(); wait(.6); pg.mouse.move(640,300); wait(.4)
    pg.mouse.move(640+dx,300,steps=steps); wait(.8); b=rot(); return round((float(b[0])-float(a[0])+540)%360-180,1) if a and b else (a,b)
s1=turn(200,40); s2=turn(200,2); M('12',s1==s2,'200 px slow %s fast %s'%(s1,s2))
lockin(); key('1',.3); a=[slot()]; lockin()
for i in range(3): pg.mouse.wheel(0,100); wait(.25)
a.append(slot()); lockin(); pg.mouse.wheel(0,-100); wait(.3); a.append(slot()); M('13',a==[0,3,2],str(a)); shot('m13')
logs.append('MERR '+str(errs()))
