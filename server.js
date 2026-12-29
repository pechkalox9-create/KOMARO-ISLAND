const http=require('http'),fs=require('fs'),path=require('path'),WebSocket=require('ws');
const root=path.join(__dirname,'public'),players=new Map(),banFile=path.join(__dirname,'banned-users.json');\nlet banned=new Set();try{banned=new Set(JSON.parse(fs.readFileSync(banFile,'utf8')))}catch{}\nfunction saveBans(){fs.writeFileSync(banFile,JSON.stringify([...banned],null,2));}
const ADMIN_NAME='VorlozMC',ADMIN_KEY=process.env.ADMIN_KEY||'';
const types={'.html':'text/html; charset=utf-8','.css':'text/css; charset=utf-8','.js':'text/javascript; charset=utf-8'};
const server=http.createServer((req,res)=>{const pathname=decodeURIComponent(new URL(req.url,'http://localhost').pathname);const file=path.resolve(root,'.'+(pathname==='/'?'/index.html':pathname));if(!file.startsWith(root)){res.writeHead(403);return res.end();}fs.readFile(file,(e,b)=>{if(e){res.writeHead(404);return res.end('Not found');}res.writeHead(200,{'Content-Type':types[path.extname(file)]||'application/octet-stream','Cache-Control':'no-store'});res.end(b);});});
const wss=new WebSocket.Server({server});
const clamp=(v,a,b)=>Math.max(a,Math.min(b,Number(v)||0));
function send(ws,data){if(ws.readyState===WebSocket.OPEN)ws.send(JSON.stringify(data));}
function broadcast(){const packet={type:'world',players:Object.fromEntries([...players].map(([id,p])=>[id,{x:p.x,z:p.z,yaw:p.yaw,name:p.name,admin:p.admin,invisible:p.invisible}]))};for(const c of wss.clients)send(c,packet);}
wss.on('connection',ws=>{let id=null;ws.on('message',raw=>{let m;try{m=JSON.parse(raw)}catch{return}if(!m||typeof m.type!=='string')return;
 if(m.type==='join'&&!id){const name=String(m.name||'').trim();if(!/^[A-Za-z0-9_]{3,16}$/.test(name))return send(ws,{type:'error',message:'Ник: 3–16 символов, латиница, цифры и _'});if(banned.has(name.toLowerCase()))return send(ws,{type:'error',message:'Этот игрок заблокирован на сервере'});if([...players.values()].some(p=>p.name.toLowerCase()===name.toLowerCase()))return send(ws,{type:'error',message:'Этот ник занят'});const wantsAdmin=name.toLowerCase()===ADMIN_NAME.toLowerCase();if(wantsAdmin&&(!ADMIN_KEY||m.adminKey!==ADMIN_KEY))return send(ws,{type:'error',message:'Для VorlozMC нужен действующий ключ администратора'});id=Math.random().toString(36).slice(2,10);ws.playerId=id;players.set(id,{x:0,z:0,yaw:0,name,admin:wantsAdmin,invisible:false});send(ws,{type:'joined',id,admin:wantsAdmin});broadcast();return;}
 if(!id)return;const p=players.get(id);if(!p)return;
 if(m.type==='move'){p.x=clamp(m.x,-47,47);p.z=clamp(m.z,-47,47);p.yaw=clamp(m.yaw,-20,20);}
 if(m.type==='admin'&&p.admin){if(m.action==='ban'){const target=players.get(String(m.target));if(target&&target!==p){banned.add(target.name.toLowerCase());saveBans();for(const c of wss.clients)if(c.playerId===String(m.target)){send(c,{type:'banned',message:'Администратор заблокировал вас'});c.close(4003,'Banned');}players.delete(String(m.target));}}}
 });
 ws.on('close',()=>{if(id){players.delete(id);broadcast();}});
});
setInterval(broadcast,150);
const port=process.env.PORT||3000;server.listen(port,'0.0.0.0',()=>console.log('KOMARO ISLAND on '+port));
