const http = require('http');
const fs = require('fs');
const path = require('path');
const WebSocket = require('ws');

const root = path.join(__dirname, 'public');
const players = new Map();
const banFile = path.join(__dirname, 'banned-users.json');
let banned = new Set();
try {
  banned = new Set(JSON.parse(fs.readFileSync(banFile, 'utf8')));
} catch (_) {}
function saveBans() {
  fs.writeFileSync(banFile, JSON.stringify([...banned], null, 2));
}

const ADMIN_NAME = 'VorlozMC';
const ADMIN_KEY = process.env.ADMIN_KEY || '';
const WORLD_LIMIT = 390;
const types = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8'
};

const server = http.createServer((req, res) => {
  const pathname = decodeURIComponent(new URL(req.url, 'http://localhost').pathname);
  if (pathname === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
    return res.end(JSON.stringify({ ok: true, service: 'KOMARO ISLAND', players: players.size }));
  }
  const file = path.resolve(root, '.' + (pathname === '/' ? '/index.html' : pathname));
  if (!file.startsWith(root + path.sep) && file !== path.join(root, 'index.html')) {
    res.writeHead(403);
    return res.end();
  }
  fs.readFile(file, (error, data) => {
    if (error) {
      res.writeHead(404);
      return res.end('Not found');
    }
    res.writeHead(200, {
      'Content-Type': types[path.extname(file)] || 'application/octet-stream',
      'Cache-Control': 'no-store'
    });
    res.end(data);
  });
});

const wss = new WebSocket.Server({ server });
const clamp = (value, min, max) => Math.max(min, Math.min(max, Number(value) || 0));
function send(ws, data) {
  if (ws.readyState === WebSocket.OPEN) ws.send(JSON.stringify(data));
}
function broadcast() {
  const packet = {
    type: 'world',
    players: Object.fromEntries([...players].map(([id, p]) => [id, {
      x: p.x, z: p.z, yaw: p.yaw, name: p.name, admin: p.admin, invisible: p.invisible
    }]))
  };
  for (const client of wss.clients) send(client, packet);
}

wss.on('connection', ws => {
  let id = null;
  ws.on('message', raw => {
    let message;
    try { message = JSON.parse(raw); } catch (_) { return; }
    if (!message || typeof message.type !== 'string') return;

    if (message.type === 'join' && !id) {
      const name = String(message.name || '').trim();
      if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) {
        return send(ws, { type: 'error', message: 'Ник: 3–16 символов, латиница, цифры и _' });
      }
      if (banned.has(name.toLowerCase())) {
        return send(ws, { type: 'error', message: 'Этот игрок заблокирован на сервере' });
      }
      if ([...players.values()].some(p => p.name.toLowerCase() === name.toLowerCase())) {
        return send(ws, { type: 'error', message: 'Этот ник занят' });
      }
      const wantsAdmin = name.toLowerCase() === ADMIN_NAME.toLowerCase();
      if (wantsAdmin && (!ADMIN_KEY || message.adminKey !== ADMIN_KEY)) {
        return send(ws, { type: 'error', message: 'Для VorlozMC нужен действующий ключ администратора' });
      }
      id = Math.random().toString(36).slice(2, 10);
      ws.playerId = id;
      players.set(id, { x: -245, z: 250, yaw: 0, name, admin: wantsAdmin, invisible: false });
      send(ws, { type: 'joined', id, admin: wantsAdmin });
      broadcast();
      return;
    }
    if (!id) return;
    const player = players.get(id);
    if (!player) return;
    if (message.type === 'move') {
      player.x = clamp(message.x, -WORLD_LIMIT, WORLD_LIMIT);
      player.z = clamp(message.z, -WORLD_LIMIT, WORLD_LIMIT);
      if (Math.hypot(player.x, player.z) > WORLD_LIMIT) {
        const factor = WORLD_LIMIT / Math.hypot(player.x, player.z);
        player.x *= factor;
        player.z *= factor;
      }
      player.yaw = clamp(message.yaw, -20, 20);
    }
    if (message.type === 'admin' && player.admin && message.action === 'ban') {
      const targetId = String(message.target);
      const target = players.get(targetId);
      if (target && target !== player) {
        banned.add(target.name.toLowerCase());
        saveBans();
        for (const client of wss.clients) {
          if (client.playerId === targetId) {
            send(client, { type: 'banned', message: 'Администратор заблокировал вас' });
            client.close(4003, 'Banned');
          }
        }
        players.delete(targetId);
        broadcast();
      }
    }
  });
  ws.on('close', () => {
    if (id) {
      players.delete(id);
      broadcast();
    }
  });
});

setInterval(broadcast, 250);
const port = process.env.PORT || 3000;
server.listen(port, '0.0.0.0', () => console.log('KOMARO ISLAND on ' + port));
