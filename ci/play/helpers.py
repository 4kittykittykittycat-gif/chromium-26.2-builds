n0=0
def until_world(t=150):
    import time
    n=len(logs); e=time.time()+t
    while time.time()<e:
        if any('joined the game' in l or 'logged in with entity' in l for l in logs[n0:]): wait(12); return True
        wait(1)
    return False
import re,random
def locked(): return pg.evaluate("()=>!!document.pointerLockElement")
def free():   # a real Escape: Chrome frees the mouse itself and refuses a new lock for 1.3 s
    pg.evaluate("""()=>{if(!window.__rpl){window.__rpl=Element.prototype.requestPointerLock;window.__noLock=0;window.__asks=0;Element.prototype.requestPointerLock=function(o){window.__asks++;if(performance.now()<window.__noLock||window.__refuse){const e=new DOMException('The user has exited the lock before this request was completed.','SecurityError');setTimeout(()=>document.dispatchEvent(new Event('pointerlockerror')),0);return Promise.reject(e)}return window.__rpl.call(this,o)}}
    window.__noLock=performance.now()+1300; document.exitPointerLock()}""")
def rot():
    n=len(logs); say('/data get entity @s Rotation',1.5); t=[l for l in logs[n:] if 'entity data' in l]; return re.findall(r'(-?[\d.]+(?:E-?\d+)?)f',t[-1]) if t else None
def pos():
    n=len(logs); say('/data get entity @s Pos',1.5); t=[l for l in logs[n:] if 'entity data' in l]; return [round(float(x),2) for x in re.findall(r'(-?[\d.]+(?:E-?\d+)?)d',t[-1])] if t else None
def lockin():
    for i in range(9):
        if locked(): return True
        if i == 2: click(640,426,2) # Respawn, if dead (between the buttons of every other menu)
        if i in (3, 5, 7): key('Escape', .8) # still in some menu
        if not locked(): click(30,600,.5) # nothing is there in any menu
    return locked()
def M(n,ok,note=''): logs.append('M%s %s %s'%(n,'PASS' if ok else 'FAIL',note))
def docmd(c,want,k=6):
    for i in range(k):
        n=len(logs); say(c,1.5)
        if any(want in l for l in logs[n:]): return True
        if i==2: key('Escape',1)
        lockin()
    return False
def typ(s):
    for ch in s: pg.keyboard.press(ch,delay=35); wait(.03)
def say(x,w=5):
    key('t',.8); typ(x); wait(.2); key('Enter',w)
def last(n=6): return ' | '.join(l[l.find(']: ')+3:][:150] for l in logs[-n:])
