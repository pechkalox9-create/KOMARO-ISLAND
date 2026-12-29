import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js';

const $ = id => document.getElementById(id);
const root = $('world');
const WORLD = 800; // игровой прототип; расширение до 2300 м требует синхронного обновления сервера и координат
const WORLD_DISPLAY = 2300;
const HALF = WORLD / 2;
const scene = new THREE.Scene();
scene.background = new THREE.Color(0x9db9bb);
scene.fog = new THREE.Fog(0x9db9bb, 260, 850);
const camera = new THREE.PerspectiveCamera(78, innerWidth / innerHeight, 0.1, 3500);
const renderer = new THREE.WebGLRenderer({ antialias: false, powerPreference: 'high-performance' });
renderer.setPixelRatio(Math.min(devicePixelRatio, 1.1));
renderer.shadowMap.enabled = true;
renderer.shadowMap.type = THREE.PCFSoftShadowMap;
renderer.setSize(innerWidth, innerHeight);
root.appendChild(renderer.domElement);

scene.add(new THREE.HemisphereLight(0xdff4ff, 0x53634b, 1.9));
const sun = new THREE.DirectionalLight(0xffedc9, 2.1);
sun.position.set(-180, 300, 120);
sun.castShadow = true;
sun.shadow.mapSize.set(1024, 1024);
sun.shadow.camera.left = -500; sun.shadow.camera.right = 500; sun.shadow.camera.top = 500; sun.shadow.camera.bottom = -500;
scene.add(sun);

const mat = (color, roughness = 1) => new THREE.MeshStandardMaterial({ color, roughness });
const oceanMat = mat(0x286b80, 0.32);
const roadMat = mat(0x454947);
const riverMat = new THREE.MeshStandardMaterial({ color: 0x398da2, roughness: 0.22, metalness: 0.08 });
const woodMat = mat(0x62452f);
const leafMats = [mat(0x31583b), mat(0x426b42), mat(0x587a48)];
const rockMat = mat(0x777e7a);
const stumpMat = mat(0x725036);

const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const smooth = (a, b, x) => {
  const t = clamp((x - a) / (b - a), 0, 1);
  return t * t * (3 - 2 * t);
};
function heightAt(x, z) {
  const r = Math.hypot(x, z);
  const hills = 8 + 5 * Math.sin(x * 0.018) * Math.cos(z * 0.016) +
    3.2 * Math.sin((x + z) * 0.035) + 2.1 * Math.cos((x - z) * 0.047);
  const peak1 = 112 * Math.exp(-((x + 55) ** 2 + (z + 92) ** 2) / 19000);
  const peak2 = 72 * Math.exp(-((x - 55) ** 2 + (z + 155) ** 2) / 14500);
  const ridge = 27 * Math.exp(-((x + 5) ** 2) / 18000) * Math.exp(-((z + 75) ** 2) / 85000);
  const inland = hills + peak1 + peak2 + ridge;
  return inland * (1 - smooth(326, 395, r)) - 9 * smooth(360, 395, r);
}
function biomeAt(x, z, h) {
  const r = Math.hypot(x, z);
  if (r > 330) return 'beach';
  if (h > 72 || z < -205) return 'snow';
  if (x > 135 && z > -175 && z < 210) return 'desert';
  if (x < -145 && z > 65) return 'jungle';
  if (x > 115 && z > 150) return 'swamp';
  return 'forest';
}
const biomeColors = {
  beach: new THREE.Color(0xb9a77d),
  snow: new THREE.Color(0xc8d3d1),
  desert: new THREE.Color(0xb59a62),
  jungle: new THREE.Color(0x315c3d),
  swamp: new THREE.Color(0x52664b),
  forest: new THREE.Color(0x66834b)
};

const terrainGeo = new THREE.BufferGeometry();
const segments = 160;
const verts = (segments + 1) * (segments + 1);
const positions = new Float32Array(verts * 3);
const colors = new Float32Array(verts * 3);
const indices = [];
let ptr = 0;
for (let iz = 0; iz <= segments; iz++) {
  for (let ix = 0; ix <= segments; ix++) {
    const x = -HALF + WORLD * ix / segments;
    const z = -HALF + WORLD * iz / segments;
    const h = heightAt(x, z);
    positions[ptr * 3] = x;
    positions[ptr * 3 + 1] = h;
    positions[ptr * 3 + 2] = z;
    const c = biomeColors[biomeAt(x, z, h)].clone();
    const variation = 0.94 + 0.06 * Math.sin(x * 0.09 + z * 0.07);
    c.multiplyScalar(variation);
    colors[ptr * 3] = c.r;
    colors[ptr * 3 + 1] = c.g;
    colors[ptr * 3 + 2] = c.b;
    ptr++;
  }
}
for (let z = 0; z < segments; z++) {
  for (let x = 0; x < segments; x++) {
    const a = z * (segments + 1) + x;
    const b = a + 1;
    const c = a + segments + 1;
    const d = c + 1;
    indices.push(a, c, b, b, c, d);
  }
}
terrainGeo.setAttribute('position', new THREE.BufferAttribute(positions, 3));
terrainGeo.setAttribute('color', new THREE.BufferAttribute(colors, 3));
terrainGeo.setIndex(indices);
terrainGeo.computeVertexNormals();
const terrain = new THREE.Mesh(terrainGeo, new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 1 }));
scene.add(terrain);

const ocean = new THREE.Mesh(new THREE.PlaneGeometry(2200, 2200), oceanMat);
ocean.rotation.x = -Math.PI / 2;
ocean.position.y = -1.4;
scene.add(ocean);
const shore = new THREE.Mesh(new THREE.RingGeometry(326, 337, 128), mat(0xc1b087));
shore.rotation.x = -Math.PI / 2;
shore.position.y = 0.35;
scene.add(shore);

function makeLine(points, radius, material) {
  const curve = new THREE.CatmullRomCurve3(points.map(p => new THREE.Vector3(p[0], p[1], p[2])));
  const mesh = new THREE.Mesh(new THREE.TubeGeometry(curve, Math.max(80, points.length * 18), radius, 7, false), material);
  scene.add(mesh);
  return mesh;
}
const riverPath = [
  [-90, heightAt(-90, -260) + 1, -260],
  [-115, heightAt(-115, -190) + 1, -190],
  [-65, heightAt(-65, -105) + 1, -105],
  [-10, heightAt(-10, -20) + 1, -20],
  [48, heightAt(48, 65) + 1, 65],
  [85, heightAt(85, 155) + 1, 155],
  [125, heightAt(125, 245) + 1, 245],
  [150, 0.8, 330]
];
makeLine(riverPath, 3.3, riverMat);

const lake = new THREE.Mesh(new THREE.CircleGeometry(31, 48), riverMat);
lake.rotation.x = -Math.PI / 2;
lake.position.set(-210, heightAt(-210, -30) + 0.8, -30);
scene.add(lake);
const lakeRim = new THREE.Mesh(new THREE.RingGeometry(31, 35, 48), mat(0x8e9b72));
lakeRim.rotation.x = -Math.PI / 2;
lakeRim.position.set(-210, heightAt(-210, -30) + 0.65, -30);
scene.add(lakeRim);

const roadPoints = [
  [-285, heightAt(-285, 210) + 1.1, 210],
  [-205, heightAt(-205, 145) + 1.1, 145],
  [-100, heightAt(-100, 65) + 1.1, 65],
  [10, heightAt(10, 0) + 1.1, 0],
  [115, heightAt(115, -35) + 1.1, -35],
  [220, heightAt(220, -100) + 1.1, -100],
  [300, heightAt(300, -170) + 1.1, -170]
];
makeLine(roadPoints, 2.2, roadMat);

function makeMonument(x, z, name, kind) {
  const group = new THREE.Group();
  group.position.set(x, heightAt(x, z), z);
  const concrete = mat(kind === 'observatory' ? 0x89918c : 0x777d78);
  const dark = mat(0x38413e);
  const box = (w, h, d, px, py, pz, material = concrete) => {
    const m = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), material);
    m.position.set(px, py, pz);
    group.add(m);
  };
  if (kind === 'tower') {
    box(10, 22, 10, 0, 11, 0);
    box(17, 2, 17, 0, 21, 0, dark);
    box(5, 5, 5, 0, 25, 0);
    for (let i = 0; i < 4; i++) box(1, 18, 1, -4 + i * 2.7, 9, 6);
  } else if (kind === 'quarry') {
    box(34, 3, 26, 0, 1.5, 0);
    box(8, 10, 8, -10, 6, -5);
    box(7, 7, 7, 10, 4.5, 5);
    box(15, 2, 8, 0, 8, 0, dark);
  } else if (kind === 'village') {
    for (let i = 0; i < 4; i++) {
      box(9, 6, 8, (i % 2) * 16 - 8, 3, Math.floor(i / 2) * 14 - 7);
      box(11, 1.5, 10, (i % 2) * 16 - 8, 6.7, Math.floor(i / 2) * 14 - 7, dark);
    }
  } else {
    box(18, 8, 18, 0, 4, 0);
    box(12, 12, 12, 0, 14, 0);
    box(26, 2, 26, 0, 21, 0, dark);
  }
  scene.add(group);
  const sign = new THREE.Mesh(new THREE.BoxGeometry(15, 2.5, 0.5), mat(0x3d4d40));
  sign.position.set(x, heightAt(x, z) + 3, z + 15);
  scene.add(sign);
  return { x, z, name };
}
const monuments = [
  makeMonument(-285, 210, 'Береговая станция', 'tower'),
  makeMonument(210, 145, 'Старая каменоломня', 'quarry'),
  makeMonument(-185, -10, 'Лесная деревня', 'village'),
  makeMonument(80, -245, 'Обсерватория', 'observatory')
];

let seed = 913741;
function random() {
  seed = (seed * 1664525 + 1013904223) >>> 0;
  return seed / 4294967296;
}
const treeGeo = new THREE.CylinderGeometry(0.7, 1, 7, 6);
const crownGeos = [
  new THREE.ConeGeometry(5.2, 9, 7),
  new THREE.ConeGeometry(4.2, 8, 7),
  new THREE.ConeGeometry(3.2, 7, 7)
];
const treeInstances = [
  new THREE.InstancedMesh(treeGeo, woodMat, 1500),
  new THREE.InstancedMesh(crownGeos[0], leafMats[0], 1500),
  new THREE.InstancedMesh(crownGeos[1], leafMats[1], 1500),
  new THREE.InstancedMesh(crownGeos[2], leafMats[2], 1500)
];
const treeRecords = [];
const dummy = new THREE.Object3D();
const reserved = monuments.map(m => [m.x, m.z]);
for (let i = 0; i < 1500; i++) {
  const angle = random() * Math.PI * 2;
  const radius = 35 + Math.sqrt(random()) * 285;
  const x = Math.cos(angle) * radius;
  const z = Math.sin(angle) * radius;
  const h = heightAt(x, z);
  const biome = biomeAt(x, z, h);
  if (biome === 'desert' && random() < 0.88) continue;
  if (biome === 'snow' && random() < 0.7) continue;
  if (reserved.some(p => Math.hypot(x - p[0], z - p[1]) < 32)) continue;
  const scale = 0.65 + random() * 0.8;
  const y = h;
  const ids = [];
  dummy.position.set(x, y + 3.5 * scale, z);
  dummy.rotation.set(0, random() * 6.28, 0);
  dummy.scale.set(scale, scale, scale);
  dummy.updateMatrix();
  for (let k = 0; k < treeInstances.length; k++) {
    const id = treeRecords.length;
    const local = dummy.clone();
    if (k === 0) local.position.y = y + 3.5 * scale;
    else local.position.y = y + (4 + (k - 1) * 3.0) * scale;
    if (k > 0) local.scale.set(scale, scale, scale);
    local.updateMatrix();
    treeInstances[k].setMatrixAt(id, local.matrix);
    ids.push(id);
  }
  treeRecords.push({ x, z, ids, active: true });
}
treeInstances.forEach(mesh => { mesh.count = treeRecords.length; mesh.instanceMatrix.needsUpdate = true; scene.add(mesh); });

const rockGeo = new THREE.DodecahedronGeometry(3.2, 0);
const rockInstances = new THREE.InstancedMesh(rockGeo, rockMat, 500);
const rocks = [];
for (let i = 0; i < 500; i++) {
  const angle = random() * Math.PI * 2;
  const radius = 30 + Math.sqrt(random()) * 290;
  const x = Math.cos(angle) * radius;
  const z = Math.sin(angle) * radius;
  const h = heightAt(x, z);
  const biome = biomeAt(x, z, h);
  if (biome === 'beach' || random() < 0.08) continue;
  dummy.position.set(x, h + 1.8, z);
  dummy.rotation.set(random(), random() * 6, random());
  const s = 0.5 + random() * 1.3;
  dummy.scale.set(s, s * 0.75, s * 1.1);
  dummy.updateMatrix();
  const id = rocks.length;
  rockInstances.setMatrixAt(id, dummy.matrix);
  rocks.push({ x, z, id, active: true });
}
rockInstances.count = rocks.length;
rockInstances.instanceMatrix.needsUpdate = true;
scene.add(rockInstances);

// Низкополигональная трава размещается инстансами, чтобы не создавать тысячи отдельных объектов.
const grassGeo = new THREE.ConeGeometry(0.13, 0.9, 3);
const grassMat = new THREE.MeshStandardMaterial({ color: 0x587b43, roughness: 1 });
const grass = new THREE.InstancedMesh(grassGeo, grassMat, 3600);
let grassCount = 0;
for (let i = 0; i < 3600; i++) {
  const angle = random() * Math.PI * 2;
  const radius = 28 + Math.sqrt(random()) * 290;
  const x = Math.cos(angle) * radius, z = Math.sin(angle) * radius;
  const h = heightAt(x, z), biome = biomeAt(x, z, h);
  if (!['forest', 'jungle', 'swamp'].includes(biome) || reserved.some(p => Math.hypot(x-p[0],z-p[1]) < 22)) continue;
  dummy.position.set(x, h + 0.42, z);
  dummy.rotation.set((random() - 0.5) * 0.2, random() * 6.28, (random() - 0.5) * 0.2);
  const s = 0.55 + random() * 0.9;
  dummy.scale.set(s, s, s);
  dummy.updateMatrix();
  grass.setMatrixAt(grassCount++, dummy.matrix);
}
grass.count = grassCount;
grass.instanceMatrix.needsUpdate = true;
scene.add(grass);

// Минеральные выходы у скал: декоративные залежи меди и железа.
const oreMaterials = [mat(0x9a6b45, 0.8), mat(0x697b80, 0.75)];
for (let i = 0; i < 72; i++) {
  const angle = random() * Math.PI * 2, radius = 65 + random() * 245;
  const x = Math.cos(angle) * radius, z = Math.sin(angle) * radius;
  const h = heightAt(x, z);
  if (biomeAt(x, z, h) === 'beach') continue;
  const ore = new THREE.Mesh(new THREE.DodecahedronGeometry(1.7 + random() * 1.4, 1), oreMaterials[i % 2]);
  ore.position.set(x, h + 1.1, z);
  ore.scale.set(1.15, 0.8, 1);
  ore.rotation.set(random(), random() * 6.28, random());
  scene.add(ore);
}

const player = new THREE.Group();
const body = new THREE.Mesh(new THREE.CapsuleGeometry(0.8, 1.7, 4, 8), mat(0x405b4a));
const head = new THREE.Mesh(new THREE.SphereGeometry(0.55, 10, 8), mat(0xd2a984));
body.position.y = 1.2;
head.position.y = 2.5;
player.add(body, head);
scene.add(player);
player.visible = false; // локальная модель скрыта в режиме от первого лица
// Простая модель рук от первого лица — без сторонних игровых ассетов.
const arms = new THREE.Group();
const sleeveMat = mat(0x394b3d);
const gloveMat = mat(0x76604a);
const armGeo = new THREE.CapsuleGeometry(0.16, 0.62, 4, 8);
const leftArm = new THREE.Mesh(armGeo, sleeveMat);
const rightArm = new THREE.Mesh(armGeo, sleeveMat);
leftArm.position.set(-0.48, -0.48, -0.78);
rightArm.position.set(0.48, -0.48, -0.78);
leftArm.rotation.z = -0.28;
rightArm.rotation.z = 0.28;
const leftGlove = new THREE.Mesh(new THREE.SphereGeometry(0.17, 10, 8), gloveMat);
const rightGlove = leftGlove.clone();
leftGlove.position.set(-0.43, -0.75, -0.92);
rightGlove.position.set(0.43, -0.75, -0.92);
arms.add(leftArm, rightArm, leftGlove, rightGlove);
camera.add(arms);
scene.add(camera);
const spawn = { x: -245, z: 250 };
player.position.set(spawn.x, heightAt(spawn.x, spawn.z), spawn.z);

const remotes = new Map();
const remoteMat = mat(0x526f9d);
let wood = 0, stone = 0, vy = 0, grounded = true;
const keys = {};
const stick = { x: 0, y: 0 };
const structures = [];
let socket, clientId = '', lastSend = 0, joined = false, playersNow = {}, admin = false;
let sessionName = '', sessionKey = '';
const adminState = { esp: false, noclip: false, fly: false, invisible: false };

function toast(message) { $('toast').textContent = message; }
function nearestResource() {
  let found = null, distance = 6.5;
  for (const t of treeRecords) if (t.active) {
    const d = Math.hypot(t.x - player.position.x, t.z - player.position.z);
    if (d < distance) { distance = d; found = { kind: 'tree', obj: t }; }
  }
  for (const r of rocks) if (r.active) {
    const d = Math.hypot(r.x - player.position.x, r.z - player.position.z);
    if (d < distance) { distance = d; found = { kind: 'rock', obj: r }; }
  }
  return found;
}
function gather() {
  const found = nearestResource();
  if (!found) { toast('Подойди ближе к дереву или камню'); return; }
  if (found.kind === 'tree') {
    const t = found.obj;
    t.active = false;
    for (const mesh of treeInstances) {
      dummy.position.set(0, -1000, 0);
      dummy.scale.set(0, 0, 0);
      dummy.updateMatrix();
      mesh.setMatrixAt(t.ids[treeInstances.indexOf(mesh)], dummy.matrix);
      mesh.instanceMatrix.needsUpdate = true;
    }
    const stump = new THREE.Mesh(new THREE.CylinderGeometry(0.65, 0.8, 0.7, 7), stumpMat);
    stump.position.set(t.x, heightAt(t.x, t.z) + 0.35, t.z);
    scene.add(stump);
    wood += 4;
    toast('+4 дерева · дерево срублено');
  } else {
    const r = found.obj;
    r.active = false;
    dummy.position.set(0, -1000, 0);
    dummy.scale.set(0, 0, 0);
    dummy.updateMatrix();
    rockInstances.setMatrixAt(r.id, dummy.matrix);
    rockInstances.instanceMatrix.needsUpdate = true;
    stone += 3;
    toast('+3 камня');
  }
  $('wood').textContent = wood;
  $('stone').textContent = stone;
}
function build() {
  if (wood < 6) { toast('Нужно 6 дерева для фундамента'); return; }
  wood -= 6;
  $('wood').textContent = wood;
  const x = Math.round(player.position.x / 3) * 3;
  const z = Math.round(player.position.z / 3) * 3;
  const platform = new THREE.Mesh(new THREE.BoxGeometry(6, 0.7, 6), mat(0x92724b));
  platform.position.set(x, heightAt(x, z) + 0.35, z);
  scene.add(platform);
  structures.push(platform);
  toast('Фундамент установлен');
}
$('use').onclick = gather;
$('build').onclick = build;

addEventListener('keydown', e => {
  keys[e.code] = true;
  if (e.code === 'KeyE') gather();
  if (e.code === 'KeyB') build();
  if (e.code === 'Space' && grounded && !adminState.fly) { vy = 13; grounded = false; }
});
addEventListener('keyup', e => { keys[e.code] = false; });

let pointer = null;\nlet cameraPitch = 0;
const stickEl = $('stick'), nub = $('nub');
stickEl.addEventListener('pointerdown', e => { pointer = e.pointerId; stickEl.setPointerCapture(pointer); drag(e); });
stickEl.addEventListener('pointermove', e => { if (pointer === e.pointerId) drag(e); });
function drag(e) {
  const r = stickEl.getBoundingClientRect();
  const dx = e.clientX - r.left - r.width / 2;
  const dy = e.clientY - r.top - r.height / 2;
  const k = Math.min(1, 42 / Math.max(1, Math.hypot(dx, dy)));
  stick.x = dx * k / 42;
  stick.y = dy * k / 42;
  nub.style.transform = 'translate(' + dx * k + 'px,' + dy * k + 'px)';
}
function release() { pointer = null; stick.x = 0; stick.y = 0; nub.style.transform = ''; }
stickEl.addEventListener('pointerup', release);
stickEl.addEventListener('pointercancel', release);

const GAME_SERVER_URL = 'wss://komaro-island-server.onrender.com';
const localSettings = { cameraSway: true, sensitivity: 1, volume: 65, quality: 'low', fov: 78 };

function connect() {
  socket = new WebSocket(GAME_SERVER_URL);
  socket.onopen = () => {
    $('net').textContent = '● ONLINE';
    if (joined) socket.send(JSON.stringify({ type: 'join', name: sessionName, adminKey: sessionKey }));
  };
  socket.onclose = () => {
    $('net').textContent = 'OFFLINE · reconnecting';
    setTimeout(connect, 2200);
  };
  socket.onerror = () => socket.close();
  socket.onmessage = event => {
    const message = JSON.parse(event.data);
    if (message.type === 'joined') {
      clientId = message.id;
      admin = message.admin;
      $('entry').style.display = 'none';
      if (admin) $('adminPanel').hidden = false;
      toast(admin ? 'Добро пожаловать, администратор VorlozMC' : 'Добро пожаловать на остров');
    }
    if (message.type === 'error') { $('entryError').textContent = message.message; joined = false; }
    if (message.type === 'banned') { $('entry').style.display = 'grid'; $('entryError').textContent = message.message; joined = false; }
    if (message.type === 'world') {
      playersNow = message.players;
      for (const [id, p] of Object.entries(message.players)) {
        if (id === clientId) continue;
        let group = remotes.get(id);
        if (!group) {
          group = new THREE.Group();
          const remoteBody = new THREE.Mesh(new THREE.CapsuleGeometry(0.8, 1.7, 4, 8), remoteMat);
          remoteBody.position.y = 1.2;
          group.add(remoteBody);
          scene.add(group);
          remotes.set(id, group);
        }
        group.position.set(p.x, heightAt(p.x, p.z), p.z);
        group.rotation.y = p.yaw;
        group.visible = !p.invisible || adminState.esp;
        group.traverse(o => { if (o.isMesh) o.material.wireframe = !!adminState.esp; });
      }
      for (const [id, group] of remotes) if (!message.players[id]) { scene.remove(group); remotes.delete(id); }
      $('count').textContent = Object.keys(message.players).length;
      if (!$('banList').hidden) renderBanList();
      if (!$('mapOverlay').hidden) drawMap();
    }
  };
}
connect();
$('nickname').addEventListener('input', () => {
  $('adminKeyWrap').hidden = $('nickname').value.trim().toLowerCase() !== 'vorlozmc';
});
$('join').onclick = () => {
  sessionName = $('nickname').value.trim();
  sessionKey = $('adminKey').value;
  if (!/^[A-Za-z0-9_]{3,16}$/.test(sessionName)) {
    $('entryError').textContent = 'Ник: 3–16 символов, латиница, цифры и _';
    return;
  }
  joined = true;
  if (socket && socket.readyState === 1) socket.send(JSON.stringify({ type: 'join', name: sessionName, adminKey: sessionKey }));
  else $('entryError').textContent = 'Подключаемся к серверу…';
};
function renderBanList() {
  const box = $('banList');
  box.replaceChildren();
  const targets = Object.entries(playersNow).filter(([id]) => id !== clientId);
  if (!targets.length) { box.textContent = 'Сейчас нет других игроков'; return; }
  for (const [id, p] of targets) {
    const button = document.createElement('button');
    button.textContent = 'Забанить · ' + p.name;
    button.onclick = () => {
      if (confirm('Забанить ' + p.name + '?')) socket.send(JSON.stringify({ type: 'admin', action: 'ban', target: id }));
    };
    box.appendChild(button);
  }
}
$('openBan').onclick = () => {
  $('banList').hidden = !$('banList').hidden;
  if (!$('banList').hidden) renderBanList();
};
document.querySelectorAll('[data-toggle]').forEach(button => {
  button.onclick = () => {
    const key = button.dataset.toggle;
    adminState[key] = !adminState[key];
    button.textContent = key.toUpperCase() + ': ' + (adminState[key] ? 'ON' : 'OFF');
    if (key === 'invisible') player.visible = !adminState.invisible;
    if (key === 'esp') for (const group of remotes.values()) group.traverse(o => { if (o.isMesh) o.material.wireframe = adminState.esp; });
  };
});

function mapPoint(x, z, size) {
  return [size / 2 + x / WORLD * size, size / 2 + z / WORLD * size];
}
function drawMap() {
  const canvas = $('mapCanvas');
  const ctx = canvas.getContext('2d');
  const size = canvas.width;
  ctx.clearRect(0, 0, size, size);
  ctx.fillStyle = '#1c6174';
  ctx.fillRect(0, 0, size, size);
  const center = size / 2, radius = size * 0.405;
  ctx.beginPath(); ctx.arc(center, center, radius, 0, Math.PI * 2);
  ctx.fillStyle = '#b7a77e'; ctx.fill();
  ctx.save();
  ctx.beginPath(); ctx.arc(center, center, radius, 0, Math.PI * 2); ctx.clip();
  const zones = [
    [0, 0, 0.52, '#68834d'],
    [-0.23, -0.29, 0.31, '#d0d9d4'],
    [0.26, 0.02, 0.31, '#b9a06b'],
    [-0.27, 0.29, 0.32, '#3c7049'],
    [0.25, 0.34, 0.25, '#66764e']
  ];
  for (const zone of zones) {
    ctx.beginPath(); ctx.arc(center + zone[0] * size, center + zone[1] * size, zone[2] * size, 0, Math.PI * 2);
    ctx.fillStyle = zone[3]; ctx.fill();
  }
  ctx.beginPath();
  riverPath.forEach((p, i) => { const q = mapPoint(p[0], p[2], size); if (!i) ctx.moveTo(q[0], q[1]); else ctx.lineTo(q[0], q[1]); });
  ctx.strokeStyle = '#58a8bd'; ctx.lineWidth = 7; ctx.stroke();
  ctx.beginPath();
  roadPoints.forEach((p, i) => { const q = mapPoint(p[0], p[2], size); if (!i) ctx.moveTo(q[0], q[1]); else ctx.lineTo(q[0], q[1]); });
  ctx.strokeStyle = '#5c5b50'; ctx.lineWidth = 4; ctx.stroke();
  for (const m of monuments) {
    const q = mapPoint(m.x, m.z, size);
    ctx.fillStyle = '#f3e7c2'; ctx.fillRect(q[0] - 5, q[1] - 5, 10, 10);
  }
  for (const p of Object.values(playersNow)) {
    const q = mapPoint(p.x, p.z, size);
    ctx.beginPath(); ctx.arc(q[0], q[1], 5, 0, Math.PI * 2);
    ctx.fillStyle = '#ffdf58'; ctx.fill();
  }
  const me = mapPoint(player.position.x, player.position.z, size);
  ctx.beginPath(); ctx.arc(me[0], me[1], 8, 0, Math.PI * 2);
  ctx.fillStyle = '#fff'; ctx.fill(); ctx.strokeStyle = '#202820'; ctx.lineWidth = 3; ctx.stroke();
  ctx.restore();
  ctx.strokeStyle = '#d7e5d0'; ctx.lineWidth = 3;
  ctx.beginPath(); ctx.arc(center, center, radius, 0, Math.PI * 2); ctx.stroke();
}
$('mapBtn').onclick = () => { $('mapOverlay').hidden = false; drawMap(); };
$('closeMap').onclick = () => { $('mapOverlay').hidden = true; };

function sendMove() {
  if (joined && socket && socket.readyState === 1) {
    socket.send(JSON.stringify({ type: 'move', x: player.position.x, z: player.position.z, yaw: player.rotation.y }));
  }
}
let previous = performance.now();
function frame(now) {
  const dt = Math.min(0.04, (now - previous) / 1000);
  previous = now;
  let x = (keys.KeyD ? 1 : 0) - (keys.KeyA ? 1 : 0) + stick.x;
  let z = (keys.KeyS ? 1 : 0) - (keys.KeyW ? 1 : 0) + stick.y;
  const length = Math.hypot(x, z);
  if (length > 1) { x /= length; z /= length; }
  const speed = adminState.noclip ? 28 : 13;
  let nx = player.position.x + x * speed * dt;
  let nz = player.position.z + z * speed * dt;
  if (Math.hypot(nx, nz) < 389) {
    player.position.x = nx;
    player.position.z = nz;
  }
  if (length > 0.05) player.rotation.y = Math.atan2(x, z);
  const ground = heightAt(player.position.x, player.position.z);
  if (adminState.fly) {
    player.position.y += ((keys.Space ? 1 : 0) - (keys.ShiftLeft ? 1 : 0)) * 20 * dt;
    vy = 0;
  } else {
    vy -= 34 * dt;
    player.position.y += vy * dt;
    if (player.position.y <= ground) { player.position.y = ground; vy = 0; grounded = true; }
  }
  const sway = localSettings.cameraSway && length > 0.05 ? Math.sin(now * 0.008) * Math.min(0.035, length * 0.035) : 0;\n  arms.position.y = localSettings.cameraSway ? Math.sin(now * 0.008) * 0.012 : 0;
  camera.position.set(player.position.x, player.position.y + 2.15 + sway, player.position.z);
  camera.rotation.order = 'YXZ';\n  camera.rotation.set(cameraPitch, player.rotation.y + Math.PI, 0);
  if (now - lastSend > 100) { sendMove(); lastSend = now; }
  if (!$('mapOverlay').hidden && now % 250 < 18) drawMap();
  renderer.render(scene, camera);
  requestAnimationFrame(frame);
}
requestAnimationFrame(frame);
addEventListener('resize', () => {
  camera.aspect = innerWidth / innerHeight;
  camera.updateProjectionMatrix();
  renderer.setSize(innerWidth, innerHeight);
});
toast('KOMARO ISLAND · вид от первого лица');

const panelIds=['inventoryPanel','serversPanel','settingsPanel'];
function openPanel(id){for(const p of panelIds) $(p).hidden=p!==id;}
$('inventoryBtn').onclick=()=>{$('invWood').textContent=wood;$('invStone').textContent=stone;openPanel('inventoryPanel');};
$('serversBtn').onclick=()=>openPanel('serversPanel');
$('settingsBtn').onclick=()=>openPanel('settingsPanel');
document.querySelectorAll('[data-close]').forEach(b=>b.onclick=()=>$(b.dataset.close).hidden=true);
$('buyForest').onclick=()=>$('shopNote').textContent='Лесной образ: предварительный просмотр. Покупки появятся после серверных аккаунтов.';
$('buySand').onclick=()=>$('shopNote').textContent='Песочный образ: предварительный просмотр. Покупки появятся после серверных аккаунтов.';
function loadLocalSettings(){try{Object.assign(localSettings,JSON.parse(localStorage.getItem('komaro-settings')||'{}'));}catch(_){} $('quality').value=localSettings.quality;$('lookSensitivity').value=localSettings.sensitivity;$('cameraSway').checked=localSettings.cameraSway;$('volume').value=localSettings.volume;$('fov').value=localSettings.fov;camera.fov=Number(localSettings.fov);camera.updateProjectionMatrix();}
loadLocalSettings();
$('saveSettings').onclick=()=>{localSettings.quality=$('quality').value;localSettings.sensitivity=Number($('lookSensitivity').value);localSettings.cameraSway=$('cameraSway').checked;localSettings.volume=Number($('volume').value);localSettings.fov=Number($('fov').value);camera.fov=localSettings.fov;camera.updateProjectionMatrix();renderer.setPixelRatio(Math.min(devicePixelRatio,localSettings.quality==='high'?1.5:localSettings.quality==='medium'?1.2:0.85));try{localStorage.setItem('komaro-settings',JSON.stringify(localSettings));}catch(_){}toast('Настройки сохранены');};
let lookPointer=null,lastLookX=0;renderer.domElement.addEventListener('pointerdown',e=>{if(e.pointerType==='touch'&&e.clientX>innerWidth*0.35){lookPointer=e.pointerId;lastLookX=e.clientX;renderer.domElement._lookY=e.clientY;renderer.domElement.setPointerCapture(e.pointerId);}});renderer.domElement.addEventListener('pointermove',e=>{if(lookPointer===e.pointerId){const dx=e.clientX-lastLookX;lastLookX=e.clientX;player.rotation.y-=dx*0.006*localSettings.sensitivity;cameraPitch=clamp(cameraPitch-(e.clientY-(renderer.domElement._lookY??e.clientY))*0.004*localSettings.sensitivity,-1.25,1.25);renderer.domElement._lookY=e.clientY;}});function stopLook(e){if(lookPointer===e.pointerId)lookPointer=null;}renderer.domElement.addEventListener('pointerup',stopLook);renderer.domElement.addEventListener('pointercancel',stopLook);
