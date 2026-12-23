# wstack.py: list targets; pause each worker a few times and print where it is
import json,asyncio,urllib.request as U,websockets,sys
async def main():
    v=json.load(U.urlopen('http://127.0.0.1:9333/json/version'))['webSocketDebuggerUrl']
    async with websockets.connect(v,max_size=None) as w:
        i=0; box=[]
        async def send(m,s=None,**p):
            nonlocal i; i+=1; d={'id':i,'method':m,'params':p}
            if s: d['sessionId']=s
            await w.send(json.dumps(d)); return i
        async def until(f,t=20):
            e=asyncio.get_event_loop().time()+t
            for m in list(box):
                if f(m): box.remove(m); return m
            while asyncio.get_event_loop().time()<e:
                try: m=json.loads(await asyncio.wait_for(w.recv(),2))
                except asyncio.TimeoutError: continue
                if f(m): return m
                box.append(m)
        k=await send('Target.setAutoAttach',autoAttach=True,waitForDebuggerOnStart=False,flatten=True)
        k=await send('Target.getTargets'); r=await until(lambda m:m.get('id')==k); T=r['result']['targetInfos']
        pages=[x for x in T if x['type']=='page' and '8123' in x['url']]
        k=await send('Target.attachToTarget',targetId=pages[0]['targetId'],flatten=True); r=await until(lambda m:m.get('id')==k); ps=r['result']['sessionId']
        await send('Target.setAutoAttach',ps,autoAttach=True,waitForDebuggerOnStart=False,flatten=True); await asyncio.sleep(2); await until(lambda m:False,4)
        ws=[m['params'] for m in box if m.get('method')=='Target.attachedToTarget' and m['params']['targetInfo']['type']=='worker']; box.clear()
        print(len(ws),'workers')
        for x in ws:
            s=x['sessionId']; print('=====',x['targetInfo']['title'][:80],x['targetInfo']['url'][:60]); await send('Debugger.enable',s)
            for q in range(3):
                await send('Debugger.pause',s); m=await until(lambda m:m.get('method')=='Debugger.paused' and m.get('sessionId')==s,8)
                if m: print('---',len(m['params']['callFrames'])); [print('  ',f['functionName'][:120],f['location'].get('columnNumber')) for f in m['params']['callFrames'][:40]]
                else: print('--- idle (no code running)')
                await send('Debugger.resume',s); await asyncio.sleep(.5)
asyncio.run(main())
