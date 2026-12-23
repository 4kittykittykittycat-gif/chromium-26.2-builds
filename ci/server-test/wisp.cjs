// tiny local Wisp v1 relay for the test: offline.test and online.test only
const {WebSocketServer}=require('ws'),net=require('net');
const PORTS={'offline.test':25570,'no.test':25570,'yes.test':25570,'broken.test':25570,'online.test':25571};
new WebSocketServer({port:5001,host:'127.0.0.1'}).on('connection',ws=>{const S=new Map();
 const send=(t,id,p)=>{const b=Buffer.alloc(5+p.length);b[0]=t;b.writeUInt32LE(id,1);p.copy(b,5);if(ws.readyState===1)ws.send(b)};
 const cont=id=>{const b=Buffer.alloc(4);b.writeUInt32LE(1024);send(3,id,b)}; cont(0);
 ws.on('message',m=>{const t=m[0],id=m.readUInt32LE(1),p=m.subarray(5);
  if(t===1){const h=p.subarray(3).toString();console.log('connect',h);
   if(!PORTS[h])return send(4,id,Buffer.from([0x48]));
   const s=net.connect(PORTS[h],'127.0.0.1');S.set(id,s);s.on('data',d=>send(2,id,d));s.on('close',()=>{if(S.delete(id))send(4,id,Buffer.from([2]))});s.on('error',()=>{});}
  else if(t===2){const s=S.get(id);if(s){s.write(p);cont(id)}} else if(t===4){const s=S.get(id);S.delete(id);s&&s.destroy()}});
 ws.on('close',()=>S.forEach(s=>s.destroy()))});
