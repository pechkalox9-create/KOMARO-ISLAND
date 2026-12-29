const http=require('http'),fs=require('fs'),path=require('path'),WebSocket=require('ws');
const root=path.join(__dirname,'public'),players=new Map();
const types={'.html':'text/html; charset=utf-8','.css':'text/css; charset=utf-8','.js':'text/javascript; charset=utf-8'};
const server=http.createServer((req,res)=>{const pathname=decodeURIComponent(new URL(req.url,'http://localhost').pathname);const file=path.resolve(root,'.'+(pathname==='/'?'/index.html':pathname));if(!file.startsWith(root)){res.writeHead(403);return res.end();}fs.readFile(file,(e,b)=>{if(e){res.writeHead(404);return res.end('Not found');}res.writeHead(200,{'Content-Type':types[path.extname(file)]||'application/octet-stream','Cache-Control':'no-store'});res.end(b);});});
const wss=new WebSocket.Server({server});
const clamp=(v,a,b)=>Math.max(a,Math.min(b,Number(v)||0));
wss.on('connection',ws=>{const id=Math.random().toString(36).slice(2,10);players.set(id,{x:0,z:0,yaw:0,name:'Survivor'});ws.on('message',raw=>{let m;try{m=JSON.parse(raw)}catch{return}if(m.type==='move'){const p=players.get(id);if(p){p.x=clamp(m.x,-47,47);p.z=clamp(m.z,-47,47);p.yaw=clamp(m.yaw,-20,20);}}});ws.on('close',()=>players.delete(id));ws.send(JSON.stringify({type:'welcome',id}));});
setInterval(()=>{const packet=JSON.stringify({type:'world',players:Object.fromEntries(players)});for(const c of wss.clients)if(c.readyState===WebSocket.OPEN)c.send(packet)},80);
const port=process.env.PORT||3000;server.listen(port,'0.0.0.0',()=>console.log('KOMARO ISLAND on '+port));