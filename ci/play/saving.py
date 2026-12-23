import time
R=[]
def res(n,ok,note=''): R.append('%s %s %s'%('PASS' if ok else 'FAIL',n,note)); print('RESULT',R[-1],flush=True)
def opened(w=27): 
    click(*C['SP'],SPW); click(640,186,1); click(400,592,w); return lockin()
def fresh(): pg.goto('http://127.0.0.1:8123/'+sys.argv[1]); wait(85); click(640,605,9)
try:
    lockin(); docmd('/gamemode creative','reative')
    # game speed
    def gt():
        n=len(logs); t=time.time(); say('/time query gametime',.3); t=time.time(); wait(1.2); l=[m.group(1) for x in logs[n:] for m in [re.search(r'(\d+) tick',x)] if m]; print('LOGT',logs[n:][-3:]); return t,int(l[-1]) if l else None
    a=gt(); wait(40); b=gt(); res('game speed',a[1] and b[1] and 18.5<(b[1]-a[1])/(b[0]-a[0])<21,str(round((b[1]-a[1])/(b[0]-a[0]),1) if a[1] and b[1] else (a,b))+' ticks/s')
    # keys the page must not take
    pg.evaluate("()=>{window.__kp={};addEventListener('keydown',e=>setTimeout(()=>window.__kp[e.code]=e.defaultPrevented,0),true)}")
    for k in ('F1','F1','F3','F3','F5','F5','F5','Tab',' ','Backspace','ArrowUp','ArrowDown'): key(k,.5)
    kp=pg.evaluate('window.__kp'); res('game keys stay in the game',all(kp.values()),json.dumps(kp)); shot('k1')
    # chat: paste and slash
    lockin(); key('/',1); shot('k2'); key('Escape',1); lockin(); key('t',1); c.grant_permissions(['clipboard-read','clipboard-write']); pg.evaluate("()=>navigator.clipboard.writeText('pasted text äö')"); pg.keyboard.down('Control'); pg.keyboard.press('v'); pg.keyboard.up('Control'); wait(1); n=len(logs); key('Enter',2); res('paste in chat',any('pasted text' in l for l in logs[n:]),[l[-60:] for l in logs[n:] if 'pasted' in l][:1])
    res('asks before leaving',pg.evaluate("()=>{const e=new Event('beforeunload',{cancelable:true});return !window.dispatchEvent(e)||!!e.returnValue===false&&e.defaultPrevented}"))
    # tab closed without saving
    pg.on('dialog',lambda d:(R.append('NOTE question before leaving: '+d.type),d.accept()))
    docmd('/time set day','ime'); docmd('/difficulty peaceful','eaceful'); docmd('/tp @s ~ ~2 ~','eleported'); docmd('/fill ~-3 ~-1 ~-3 ~3 ~-1 ~3 glass','illed'); docmd('/setblock ~2 ~ ~2 gold_block','hanged the block'); docmd('/give @s diamond 7','iamond'); p0=pos()
    wait(40); p=pos()
    fresh(); ok=opened(); g=docmd('/execute if block ~2 ~ ~2 gold_block run say GOLD-KEPT','GOLD-KEPT',3); d=docmd('/execute if items entity @s container.* diamond run say DIAMONDS-KEPT','DIAMONDS-KEPT',2); res('closed without saving, 40 s after a change',ok and g and d and pos()==p,'block %s, inventory %s, position %s -> %s'%(g,d,p,pos())); shot('k3')
    # reload in the middle of a save
    docmd('/setblock ~-2 ~ ~2 emerald_block','hanged the block'); free(); wait(2); pg.mouse.move(640,C['SAVE']); pg.mouse.down(); wait(.1); pg.mouse.up(); wait(.35)
    fresh(); ok=opened(); g=docmd('/execute if block ~-2 ~ ~2 emerald_block run say WORLD-OK','WORLD-OK',3); res('page closed in the middle of Save and Quit',g); shot('k4')
    # same world in a second tab
    q=c.new_page(); q.goto('http://127.0.0.1:8123/'+sys.argv[1]); q.wait_for_timeout(100000)
    def qc(x,y,w): q.mouse.move(x/3,y/3); q.wait_for_timeout(250); q.mouse.down(); q.wait_for_timeout(200); q.mouse.up(); q.wait_for_timeout(int(w*1000))
    qc(640,605,9); qc(*C['SP'],SPW); qc(640,186,1); qc(400,592,20); q.screenshot(path='/tmp/k5.png'); pic(q,'k5'); q.close(); pg.bring_to_front(); wait(2); res('second tab (look at k5)',True); shot('k5b')
    # lost graphics
    lockin(); r=pg.evaluate("()=>{const cv=document.querySelector('canvas');const g=cv&&(cv.getContext('webgl2'));const x=g&&g.getExtension('WEBGL_lose_context');if(x){x.loseContext();return true}return false}"); wait(8); shot('k6'); res('lost graphics (look at k6)',r)
    fresh(); ok=opened(); res('world opens after lost graphics',docmd('/say after-lost','after-lost',5)); shot('k6b')
    # damaged settings
    free(); wait(2); click(640,C['SAVE'],15); pg.evaluate("()=>{for(const k of Object.keys(localStorage))if(/^_eaglercraftX.*\\.(g|p)$/.test(k)){console.log('damaging '+k);localStorage.setItem(k,'garbage{{{')}}"); fresh(); shot('k7'); res('starts with damaged settings',not errs(),str(errs()))
except Exception as e: res('script',False,repr(e)[:300])
logs.append('ERRS b6')
