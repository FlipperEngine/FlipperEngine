// The fight: somebody flies around with another client, somebody with FlipperEngine comes and kicks them into the eye.
// Everything but the eye is a function of the scene's own time t, so it can run slowly at the kick, start again, and stand still for visitors who want no motion.
import {
  AdditiveBlending, AmbientLight, BoxGeometry, CanvasTexture, Color, CylinderGeometry, DirectionalLight, DoubleSide, Group, InstancedMesh, Matrix4, Mesh, MeshBasicMaterial, MeshLambertMaterial,
  NearestFilter, PCFSoftShadowMap, PerspectiveCamera, PlaneGeometry, PointLight, Quaternion, RingGeometry, Scene, Sprite, SpriteMaterial, SRGBColorSpace, Vector3,
} from "three";
import { TAU, clamp, mix, soft, out, picture, renderer, fit, person, crispMap } from "./depth.js";

const HIT = 4, EATEN = 5.85, CROWNED = 7.5, END = 11.2, BLOCK = 16;
const GOLD = 0xf2b632, EYE = new Vector3(0, 108, -150), STAND = new Vector3(20, 9, 0);
/** Always the same numbers, so that every visit sees the same world. */
const dice = seed => () => { seed = seed * 16807 % 2147483647; return seed / 2147483647; };
const step = (t, from, to) => soft((t - from) / (to - from));

function sheet(w, h, paint) {
  const c = document.createElement("canvas"); c.width = w; c.height = h; paint(c.getContext("2d"));
  const t = new CanvasTexture(c); t.colorSpace = SRGBColorSpace; return t;
}
const pixels = (seed, tones, extra) => crispMap(sheet(16, 16, g => { const r = dice(seed); for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) { g.fillStyle = extra?.(x, y, r) || tones[r() * tones.length | 0]; g.fillRect(x, y, 1, 1); } }));

/** The one who flies in: a dark suit, a gold tie and gold shoes. */
const suit = () => crispMap(sheet(64, 64, g => {
  const r = dice(77), box = (x, y, w, h, tones) => { for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) { g.fillStyle = tones[r() * tones.length | 0]; g.fillRect(x + i, y + j, 1, 1); } };
  const skin = ["#d9a27c", "#dda883", "#d59d76"], hair = ["#2c1d16", "#33221a", "#261812"], cloth = ["#1b1a24", "#201f2a", "#181720"], gold = ["#f2b632", "#ffcf57", "#dc9f22"], white = ["#e9e9ee", "#dcdce4"];
  box(0, 8, 32, 8, skin); box(8, 0, 8, 8, hair); box(16, 0, 8, 8, skin); box(0, 8, 32, 2, hair); box(24, 8, 8, 7, hair); box(0, 10, 3, 4, hair); box(21, 10, 3, 4, hair);
  box(8, 11, 8, 1, ["#0a0a0c"]); box(8, 12, 3, 1, ["#0a0a0c"]); box(13, 12, 3, 1, ["#0a0a0c"]); box(9, 11, 1, 1, ["#6f7a8a"]); box(14, 11, 1, 1, ["#6f7a8a"]); box(10, 14, 4, 1, ["#ffffff"]); box(13, 13, 1, 1, ["#b77b58"]);
  box(16, 16, 24, 16, cloth); box(22, 20, 4, 6, white); box(23, 20, 2, 7, gold); box(21, 20, 1, 7, ["#2e2c3b"]); box(26, 20, 1, 7, ["#2e2c3b"]); box(20, 30, 8, 1, gold);
  for (const [x, y] of [[40, 16], [32, 48]]) { box(x, y, 14, 16, cloth); box(x, y + 13, 14, 1, gold); box(x, y + 14, 14, 2, skin); box(x + 7, y, 3, 4, skin); }
  for (const [x, y] of [[0, 16], [16, 48]]) { box(x, y, 16, 16, cloth); box(x, y + 14, 16, 2, gold); }
}));

function tag(text) {
  const c = document.createElement("canvas"), g = c.getContext("2d"), font = "500 44px Host, sans-serif"; g.font = font;
  const w = c.width = Math.ceil(g.measureText(text).width) + 40; c.height = 68;
  g.font = font; g.fillStyle = "rgba(0,0,0,.62)"; g.fillRect(0, 0, w, 68); g.fillStyle = "#fff"; g.textBaseline = "middle"; g.fillText(text, 20, 36);
  const t = new CanvasTexture(c); t.colorSpace = SRGBColorSpace;
  const s = new Sprite(new SpriteMaterial({ map: t, transparent: true, depthWrite: false })); s.scale.set(w / 68 * 5.4, 5.4, 1); return s;
}
const crown = () => {
  const g = new Group(), m = new MeshLambertMaterial({ color: GOLD, emissive: 0x6a4300 }), red = new MeshLambertMaterial({ color: 0xc2273d, emissive: 0x3a0710 });
  const put = (w, h, d, x, y, z, what = m) => { const b = new Mesh(new BoxGeometry(w, h, d), what); b.position.set(x, y, z); b.castShadow = true; g.add(b); };
  for (const s of [-1, 1]) { put(10, 2, 1, 0, 1, s * 4.5); put(1, 2, 8, s * 4.5, 1, 0); for (const z of [-4.5, 0, 4.5]) put(1, 2, 1, s * 4.5, 3, z); put(1, 3, 1, 0, 3.4, s * 4.5); }
  put(1.4, 1.2, .4, 0, 1, 5.1, red); return g;
};
/** root is where the feet are, turn faces it somewhere, tip turns it over around its middle. */
function fighter(map, name) {
  const p = person(map), root = new Group(), turn = new Group(), tip = new Group(), sign = tag(name);
  root.add(turn, sign); turn.add(tip); tip.position.y = 16; tip.add(p.all); p.all.position.y = -16; sign.position.y = 41; root.traverse(o => { if (o.isMesh) o.castShadow = true; });
  return { ...p, root, turn, tip, sign, pose(rx, rz, lx, lz, rl, ll, nod = 0, look = 0, spread = 0) {
    p.right.rotation.set(rx, 0, rz); p.left.rotation.set(lx, 0, lz); p.rightLeg.rotation.set(rl, 0, -.03 - spread); p.leftLeg.rotation.set(ll, 0, .03 + spread); p.head.rotation.set(nod, look, 0);
  } };
}

function world(scene) {
  const grassTop = pixels(3, ["#5f9a45", "#6aa64d", "#578f3f", "#71ae54"]), dirt = pixels(5, ["#79553a", "#6b4a32", "#866043", "#5f412c"]), stone = pixels(9, ["#77777b", "#6d6d71", "#818186", "#646468"]);
  const grassSide = pixels(4, ["#79553a", "#6b4a32", "#866043", "#5f412c"], (x, y, r) => y < 3 + (x * 7 % 3 === 0) + (x % 5 === 2) ? ["#5f9a45", "#6aa64d", "#578f3f"][r() * 3 | 0] : null);
  const barkSide = pixels(11, ["#5b4429", "#4e3a22", "#664d30"], x => x % 4 === 1 ? "#413019" : null), barkTop = pixels(12, ["#a98754", "#9c7b4a"]), leaf = pixels(13, ["#2f6428", "#285622", "#38732f", "#21491b"]);
  const m = map => new MeshLambertMaterial({ map }), six = (side, top, low) => [m(side), m(side), m(top), m(low), m(side), m(side)];
  const kinds = { grass: six(grassSide, grassTop, dirt), dirt: m(dirt), stone: m(stone), log: six(barkSide, barkTop, barkTop), leaf: m(leaf) }, spots = { grass: [], dirt: [], stone: [], log: [], leaf: [] }, r = dice(21);
  const island = (cx, cy, cz, rx, rz, deep, hill) => {
    for (let x = -Math.ceil(rx); x <= rx; x++) for (let z = -Math.ceil(rz); z <= rz; z++) {
      const d = Math.hypot(x / rx, z / rz) + (r() - .5) * .13; if (d > 1) continue;
      const top = hill && z < -1 ? Math.max(0, Math.round((-z - 1.4) * .7 * Math.abs(Math.sin(x * .55 + .6)))) : 0, low = Math.round((1 - d) * deep + r());
      spots.grass.push([cx + x, cy + top, cz + z]);
      for (let y = top - 1; y >= -low; y--) if (y > top - 3 || z > 0 || Math.abs(x) > rx - 3 || y <= -low + 1) spots[y > top - 3 ? "dirt" : "stone"].push([cx + x, cy + y, cz + z]);
    }
  };
  const tree = (x, y, z, tall) => {
    for (let i = 1; i <= tall; i++) spots.log.push([x, y + i, z]);
    for (let i = tall - 1; i <= tall + 2; i++) { const w = i > tall + 1 ? 0 : 1; for (let a = -w; a <= w; a++) for (let b = -w; b <= w; b++) if ((a || b || i > tall) && !(w && Math.abs(a) === 1 && Math.abs(b) === 1 && (i === tall + 1 || r() < .3))) spots.leaf.push([x + a, y + i, z + b]); }
  };
  island(0, 0, -1, 8.6, 4.6, 5, true); tree(-7, 0, -2, 3); tree(7, 0, -2, 2);
  island(-15, 3, -9, 2.6, 2, 3, false); island(16, 5, -10, 3.1, 2.2, 3, false); tree(16, 5, -10, 2); island(-10, -3, 5, 1.5, 1.3, 2, false);
  const box = new BoxGeometry(BLOCK, BLOCK, BLOCK), at = new Matrix4();
  for (const k in spots) { const mesh = new InstancedMesh(box, kinds[k], spots[k].length); spots[k].forEach(([x, y, z], i) => mesh.setMatrixAt(i, at.makeTranslation(x * BLOCK, (y - .5) * BLOCK, z * BLOCK))); mesh.castShadow = mesh.receiveShadow = true; scene.add(mesh); }
  for (const [x, y, z] of [[-70, 0, 14], [66, 0, 18]]) {
    const stick = new Mesh(new BoxGeometry(2, 9, 2), new MeshLambertMaterial({ color: 0x7a5a34 })), fire = new Mesh(new BoxGeometry(2.4, 2.4, 2.4), new MeshBasicMaterial({ color: 0xffd27a })), light = new PointLight(0xffa04a, 2600, 110, 2);
    stick.position.set(x, y + 4.5, z); fire.position.set(x, y + 10, z); light.position.set(x, y + 15, z + 3); scene.add(stick, fire, light);
  }
}

/** Where the flyer is before the kick: wide circles that end where they stand and show off. */
function circling(t, to) {
  const u = clamp(t / 2.9), a = -2.5 - (1 - (1 - u) ** 1.5) * TAU * 1.42, wide = 1 - soft((u - .5) / .5);
  return to.set(mix(STAND.x, Math.cos(a) * 82, wide), mix(STAND.y, 50 + 14 * Math.sin(a * 1.3), wide) + (1 - wide) * 1.4 * Math.sin(t * 5), mix(STAND.z, Math.sin(a) * 44 - 6, wide));
}
const BEND = new Vector3(64, 118, 4);
function flung(w, to) { const a = (1 - w) ** 2, b = 2 * w * (1 - w), c = w * w; return to.set(a * STAND.x + b * BEND.x + c * EYE.x, a * (STAND.y + 2) + b * BEND.y + c * (EYE.y - 9), a * STAND.z + b * BEND.z + c * (EYE.z + 3)); }

export async function fight(canvas, url, { eye, motion, mouse, calm, onMoment }) {
  await document.fonts?.load("500 44px Host").catch(() => {});
  const map = crispMap(await picture(url)), r = renderer(canvas), scene = new Scene(), camera = new PerspectiveCamera(36, 1, 1, 1200);
  r.shadowMap.enabled = true; r.shadowMap.type = PCFSoftShadowMap;
  const moon = new DirectionalLight(0xdfe6ff, 2.6), front = new DirectionalLight(0xffffff, 1.5); moon.position.set(-60, 150, 60); front.position.set(40, 40, 140); moon.castShadow = true; moon.shadow.mapSize.set(1024, 1024); moon.shadow.bias = -.002; moon.shadow.normalBias = .6;
  Object.assign(moon.shadow.camera, { left: -150, right: 150, top: 130, bottom: -110, near: 10, far: 420 });
  const fromEye = new PointLight(0xffffff, 0, 420, 1.2); fromEye.position.set(0, 100, -90); scene.add(new AmbientLight(0xc9d2f2, 1.05), moon, front, fromEye); world(scene);

  const look = new CanvasTexture(eye.out.canvas); look.colorSpace = SRGBColorSpace;
  const sky = new Mesh(new PlaneGeometry(176, 176 / 1.5), new MeshBasicMaterial({ map: look, transparent: true, depthWrite: false })); sky.position.copy(EYE); sky.renderOrder = -2; scene.add(sky);
  const soften = sheet(128, 128, g => { const l = g.createRadialGradient(64, 64, 0, 64, 64, 64); for (let i = 0; i <= 10; i++) { const f = i / 10; l.addColorStop(f, `rgba(255,255,255,${clamp((Math.exp(-f * f * 4) - .0183) / .98)})`); } g.fillStyle = l; g.fillRect(0, 0, 128, 128); });
  const shine = (size, order) => { const s = new Sprite(new SpriteMaterial({ map: soften, transparent: true, depthWrite: false, blending: AdditiveBlending, opacity: 0 })); s.scale.setScalar(size); s.renderOrder = order; scene.add(s); return s; };
  const aura = shine(330, -3), flash = shine(90, 5), gulp = shine(200, 5); aura.position.copy(EYE); aura.position.z -= 5; flash.material.depthTest = false; gulp.position.copy(EYE); gulp.position.z += 8;
  const hoop = () => { const h = new Mesh(new RingGeometry(.955, 1, 96), new MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0, depthWrite: false, side: DoubleSide, blending: AdditiveBlending })); scene.add(h); return h; };
  const shock = [hoop(), hoop(), hoop()], ripples = [hoop(), hoop(), hoop()], floor = [hoop(), hoop()]; floor.forEach(h => h.rotation.x = -Math.PI / 2);
  const grow = (h, p, size, power) => { h.visible = p > 0 && p < 1; if (h.visible) { h.scale.setScalar(size * (.12 + out(p))); h.material.opacity = (1 - p) ** 1.6 * power; } };

  const him = fighter(suit(), "Prestige user"), me = fighter(map, "FlipperEngine user"), prize = crown(); scene.add(him.root, me.root, prize);
  const wings = [-1, 1].map(s => { const g = new Group(), feather = new Mesh(new BoxGeometry(9, 20, 1), new MeshLambertMaterial({ color: 0x5b4a86, emissive: 0x15102a })), edge = new Mesh(new BoxGeometry(9, 2, 1.2), new MeshLambertMaterial({ color: GOLD, emissive: 0x4a3000 })); feather.position.set(s * 4.5, -10, 0); edge.position.set(s * 4.5, -20, 0); feather.castShadow = true; g.add(feather, edge); g.position.set(s * 1, 24, -2.8); him.all.add(g); return g; });
  const swoosh = new Mesh(new RingGeometry(9, 16, 48, 1, 0, 2.7), new MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0, depthWrite: false, side: DoubleSide, blending: AdditiveBlending })); swoosh.rotation.x = -Math.PI / 2; const spinning = new Group(); spinning.add(swoosh); scene.add(spinning);

  // Small cubes: born at a moment, thrown, pulled down, and they stay on the ground until they shrink away.
  const cubes = [], chance = dice(5), any = (a, b) => a + (b - a) * chance(), HITPOINT = new Vector3(18, 27, 2);
  const add = (born, life, x, y, z, vx, vy, vz, size, color, pull = 150) => cubes.push({ born, life, x, y, z, vx, vy, vz, size, pull, color: new Color(color), turn: any(0, 6) });
  for (let i = 0; i < 46; i++) { const a = any(0, TAU), b = any(-1, 1), v = any(30, 105); add(HIT, any(.5, 1.3), HITPOINT.x, HITPOINT.y, HITPOINT.z, Math.cos(a) * v * .9 + 14, Math.abs(Math.sin(a)) * v * .8 + 14 * b, b * v * .6, any(.8, 2.2), i % 3 ? "#ffffff" : i % 2 ? "#ffcf57" : "#b9c4d6"); }
  for (let i = 0; i < 30; i++) add(2.15 + i * .045, .55, mix(-122, -26, i / 30) + any(-2, 2), 1, any(-3, 3), any(-26, -6), any(18, 46), any(-14, 14), any(.9, 2), i % 3 ? "#79553a" : "#6aa64d");
  for (let i = 0; i < 22; i++) { const a = i / 22 * TAU; add(4.86, any(.4, .75), 12, 1, 0, Math.cos(a) * any(22, 46), any(10, 32), Math.sin(a) * any(16, 36), any(.9, 1.9), i % 3 ? "#79553a" : "#6aa64d"); }
  for (let i = 0; i < 34; i++) { const a = any(0, TAU), v = any(24, 88); add(EATEN, any(.6, 1.4), EYE.x, EYE.y - 9, EYE.z + 12, Math.cos(a) * v, Math.sin(a) * v, any(0, 40), any(1.2, 3), i % 3 ? "#ffffff" : "#ffcf57", 40); }
  for (let i = 0; i < 26; i++) { const a = any(0, TAU), v = any(8, 30); add(CROWNED, any(.5, 1), 12, 34, 0, Math.cos(a) * v, any(14, 44), Math.sin(a) * v, any(.6, 1.3), i % 2 ? "#ffcf57" : "#ffffff", 90); }
  const from = new Vector3(), flying = 34; for (let i = 0; i < flying; i++) { circling(i * .08 + .05, from); add(i * .08 + .05, .9, from.x + any(-3, 3), from.y + 14 + any(-3, 3), from.z, any(-3, 3), any(-4, 2), any(-3, 3), any(.7, 1.5), i % 2 ? "#ffcf57" : "#a893e6", 6); }
  for (let i = 0; i < 40; i++) { const w = i / 40; flung(w, from); add(HIT + .06 + w * (EATEN - HIT - .06), .8, from.x + any(-3, 3), from.y + 14, from.z, any(-8, 8), any(-8, 8), any(-5, 5), any(1, 2.4) * (1 + w), i % 2 ? "#ffffff" : "#c9cdd8", 10); }
  const dust = new InstancedMesh(new BoxGeometry(1, 1, 1), new MeshBasicMaterial(), cubes.length); cubes.forEach((c, i) => dust.setColorAt(i, c.color)); dust.frustumCulled = false; scene.add(dust);
  const matrix = new Matrix4(), place = new Vector3(), turned = new Quaternion(), size = new Vector3(), axis = new Vector3(.5, .7, .5).normalize();

  const here = new Vector3(), next = new Vector3(), aim = new Vector3(), view = new Vector3(), seat = new Vector3(), head = new Vector3(), lean = { x: 0, y: 0 };
  function flyer(t) {
    him.root.visible = him.sign.visible = t < EATEN; if (t >= EATEN) return; const s = him;
    if (t < HIT) {
      circling(t, here); circling(t + .03, next); const show = step(t, 2.25, 2.95), dx = next.x - here.x, dz = next.z - here.z, way = Math.atan2(dx, dz);
      // Out of the circle they turn towards the one who is coming, the short way round.
      const face = -Math.PI / 2 + .55, by = Math.atan2(Math.sin(face - way), Math.cos(face - way));
      s.root.position.copy(here); s.turn.rotation.y = way + by * show; s.tip.rotation.set(mix(1.28, 0, show), 0, mix(-.45, 0, show)); const laugh = show * Math.sin(t * 19), scared = step(t, 3.62, 3.86);
      s.pose(mix(.35, mix(-1.15, -2.7, scared), show), mix(-.35, mix(.62, -.5, scared), show), mix(.35, mix(-1.25, -2.7, scared), show), mix(.35, mix(-.62, .5, scared), show), mix(.12 * Math.sin(t * 9), .1, show), mix(-.12 * Math.sin(t * 9), -.06, show), mix(-.9, -.16 + .07 * laugh * (1 - scared), show), 0, .04);
      wings.forEach((g, i) => { const k = i ? 1 : -1; g.rotation.set(mix(.12, .3, show), 0, k * mix(1.15 + .12 * Math.sin(t * 8), .16, show)); });
      s.sign.position.y = mix(34, 45, show); s.root.scale.setScalar(1);
    } else {
      const w = clamp((t - HIT) / (EATEN - HIT)), go = w ** .92; flung(go, here); const roll = go * TAU * 2.6;
      s.root.position.copy(here); s.turn.rotation.y = -Math.PI / 2 + .55 + go * 5; s.tip.rotation.set(-.5 * step(t, HIT, HIT + .08) - roll, 0, roll * .35); const flap = Math.sin(t * 34);
      s.pose(-1.5 + .5 * flap, -.6, -1.5 - .5 * flap, .6, -1.1 + .4 * flap, -.9 - .4 * flap, .5, 0, .12); wings.forEach((g, i) => g.rotation.set(.8, 0, (i ? 1 : -1) * (1.1 + .4 * flap)));
      // The eye breathes them in.
      s.root.scale.setScalar(mix(1, .3, soft((w - .72) / .28))); s.sign.position.y = 45; s.sign.visible = w < .9;
    }
  }
  function kicker(t) {
    const s = me; s.root.visible = t > 1.9; if (!s.root.visible) return; const run = t < 3.5, x0 = -128, jumpAt = 3.5, down = 4.86; let x, y = 0, sink = 0; spinning.visible = false;
    if (run) {
      x = mix(x0, -20, clamp((t - 2.05) / 1.45)); const b = t * 17, crouch = step(t, 3.38, 3.5); sink = crouch * 2.6; y = Math.abs(Math.sin(b)) * 1.7 * (1 - crouch);
      s.turn.rotation.y = Math.PI / 2; s.tip.rotation.set(.24, 0, 0); s.pose(1.15 * Math.sin(b), -.06, -1.15 * Math.sin(b), .06, -1.05 * Math.sin(b), 1.05 * Math.sin(b), -.2);
    } else if (t < down) {
      const u = (t - jumpAt) / (HIT - jumpAt), v = clamp((t - HIT) / (down - HIT)); x = u < 1 ? mix(-20, 3, u) : mix(3, 12, v); y = u < 1 ? 13 * Math.sin(u * Math.PI / 2) : 13 + 9 * v - 22 * v * v;
      // One whole turn in the air, and the leg arrives where the belly is.
      const spin = TAU * (1 - soft(u)), leg = step(t, 3.78, HIT) * (1 - step(t, 4.3, 4.75)); s.turn.rotation.y = Math.PI / 2 - spin + step(t, 4.2, down) * .5; s.tip.rotation.set(-.5 * leg, 0, 0);
      s.pose(mix(-.6, .9, leg), -.5 - .5 * leg, mix(-.6, .5, leg), .5 + .7 * leg, mix(.5, -1.42, leg), mix(-.4, .55, leg), .28 * leg);
      const arc = clamp((t - 3.66) / .5); if (arc < 1 && arc > 0) { spinning.visible = true; spinning.position.set(x, y + 15, 0); spinning.rotation.y = s.turn.rotation.y - 2.6; swoosh.material.opacity = .55 * Math.sin(arc * Math.PI); }
    } else {
      x = 12; const land = Math.exp(-(t - down) * 9), up = step(t, 5, 5.25) * (1 - step(t, 6.15, 6.5)), won = step(t, 7.9, 8.15), b = (t - 7.9) * 9, hop = won * Math.abs(Math.sin(b)) * 4, hit = t > CROWNED ? Math.exp(-(t - CROWNED) * 9) : 0;
      sink = 3.2 * land + 1.6 * hit; y = hop; s.turn.rotation.y = mix(mix(Math.PI / 2 + .5, Math.PI * .82, step(t, 4.95, 5.25)), .12, step(t, 6.15, 6.6)) + won * .3 * Math.sin(b / 2); s.tip.rotation.set(0, 0, won * .08 * Math.sin(b));
      const wait = step(t, 7, 7.25) * (1 - step(t, CROWNED, 7.7)), sway = .05 * Math.sin(t * 2);
      s.pose(mix(sway - .2 * land, 0, won), mix(-.1, -2.6 - .35 * Math.sin(b), won), mix(-sway - .2 * land, 0, won), mix(.1, 2.6 - .35 * Math.sin(b), won), -.75 * land, .55 * land, -.62 * up - .5 * wait - .1 * won + .3 * hit, 0, .02);
    }
    s.root.position.set(x, y - sink, 0); s.all.scale.y = 1 - sink * .012;
  }
  function crowning(t) {
    if (t < HIT || t >= CROWNED) { const who = t < HIT ? him : me; who.head.add(prize); prize.position.set(0, 7.2, 0); prize.rotation.set(0, 0, t < HIT ? .12 : -.1); prize.visible = true; return; }
    scene.add(prize); const T = CROWNED - HIT, s = t - HIT, pull = 52, vy = (38.4 - 48 + pull * T * T / 2) / T; prize.position.set(mix(15, 12, s / T) + 26 * Math.sin(s / T * Math.PI), 48 + vy * s - pull * s * s / 2, 16 * Math.sin(s / T * Math.PI)); prize.rotation.set((T - s) * 5, 0, (T - s) * 3.4);
  }
  const speed = t => t > HIT && t < HIT + .13 ? .11 : t < HIT + .3 && t > HIT ? .5 : 1;
  let t = 0, clock = 0, told = "", fade = 0, slow = 0, sharp = Math.min(devicePixelRatio, 2);
  const tell = what => { if (what !== told) { told = what; onMoment?.(what); } };
  function draw(dt) {
    const still = calm(), a = fit(r, camera); clock += dt; if (still) t = HIT + .03; else { for (let left = dt; left > 0; left -= .004) t += Math.min(left, .004) * speed(t); if (t > END) t = 0; }
    fade = still ? 1 : Math.min(clamp(t / .45), clamp((END - t) / .45)); canvas.style.opacity = fade.toFixed(3);
    flyer(t); kicker(t); crowning(t); tell(t >= EATEN + .1 && t < END - .4 ? "eaten" : t >= HIT && t < EATEN ? "kicked" : "");

    // ---- the eye: it follows the flyer, opens wide for them, shuts on them and looks pleased ----
    const seen = him.root.visible ? him.root.position : me.root.position, gx = clamp((seen.x - EYE.x) / 90, -1, 1), gy = clamp((EYE.y - seen.y - 16) / 110, -1, 1), near = step(t, HIT + .15, EATEN - .15) * (t < EATEN ? 1 : 0), shut = t >= EATEN - .03 && t < EATEN + .42;
    if (still) { motion.open = .9; motion.x = .2; motion.y = .4; } else motion.step(dt, shut ? .005 : t < HIT ? .58 : t < EATEN ? 1 : t < EATEN + 1.7 ? .44 : .62, [gx * (1 - near), gy * (1 - near)], t > HIT && t < EATEN ? 1.4 : 1, shut || (t > HIT && t < EATEN) ? 290 : 80);
    motion.paint(eye); look.needsUpdate = true; const eaten = t - EATEN, chew = eaten > 0 && eaten < 1.3 ? Math.exp(-eaten * 3.4) * Math.sin(eaten * 21) : 0; sky.scale.set(1 + .1 * chew, 1 - .13 * chew, 1); sky.position.y = EYE.y + 1.6 * Math.sin(clock * .7);
    const light = clamp(motion.open * motion.blink); aura.material.opacity = .1 + .13 * light + (eaten > 0 ? .5 * Math.exp(-eaten * 3) : 0); fromEye.intensity = 700 * light + (eaten > 0 ? 5200 * Math.exp(-eaten * 4) : 0);

    // ---- what a kick leaves in the air ----
    const hit = t - HIT; flash.visible = hit > 0 && hit < .5; flash.position.copy(HITPOINT); flash.material.opacity = .85 * Math.exp(-hit * 11); flash.scale.setScalar(46 + 260 * hit);
    shock.forEach((h, i) => { h.position.copy(HITPOINT); h.quaternion.copy(camera.quaternion); if (i) h.rotateY(.9 * (i - 1.5) * 2); grow(h, (hit - i * .03) / .55, 46 + i * 13, .9); });
    ripples.forEach((h, i) => { h.position.set(EYE.x, EYE.y - 3, EYE.z + 6); grow(h, (eaten - i * .13) / 1.1, 130 + i * 34, .8); }); floor.forEach((h, i) => { h.position.set(12, .4, 0); grow(h, (t - 4.86 - i * .1) / .6, 26 + i * 8, .7); }); gulp.material.opacity = eaten > 0 ? .8 * Math.exp(-eaten * 6) : 0;
    cubes.forEach((c, i) => { const age = t - c.born, on = age > 0 && age < c.life; if (on) { const y = c.y + c.vy * age - c.pull * age * age / 2; place.set(c.x + c.vx * age, Math.abs(c.x) < 130 && c.z > -60 ? Math.max(c.size / 2, y) : y, c.z + c.vz * age); turned.setFromAxisAngle(axis, c.turn + age * 7); size.setScalar(c.size * (1 - (age / c.life) ** 3)); } else { place.set(0, -999, 0); size.setScalar(0); } dust.setMatrixAt(i, matrix.compose(place, turned, size)); }); dust.instanceMatrix.needsUpdate = true;

    // ---- the camera: wide for the flight, close for the kick, up with them to the eye, back for the winner ----
    const close = step(t, 3.3, 3.95) * (1 - step(t, HIT + .14, HIT + .75)), rise = step(t, HIT + .2, 5.3) * (1 - step(t, 6.3, 7.1)), win = step(t, 6.5, 7.6), narrow = Math.max(1, 1.42 / a), push = Math.exp(-Math.max(0, hit) * 7) * (hit > 0 ? 1 : 0) + (eaten > 0 ? .7 * Math.exp(-eaten * 6) : 0);
    seat.set(mix(mix(-16 + 14 * Math.sin(clock * .16), -14, close), 8, win), mix(mix(mix(34, 22, close), 20, rise), 27, win), mix(mix(mix(236, 104, close), 216, rise), 196, win) * mix(1, narrow, 1 - .35 * close)); aim.set(mix(mix(0, 11, close), 5, win), mix(mix(mix(46, 25, close), 68, rise), 46, win), 0);
    const over = performance.now() - mouse.at < 5000 && !still, box = canvas.getBoundingClientRect(), k = 1 - Math.exp(-dt * 4); lean.x += ((over ? clamp((mouse.x - box.left) / box.width * 2 - 1, -1, 1) : 0) - lean.x) * k; lean.y += ((over ? clamp((mouse.y - box.top) / box.height * 2 - 1, -1, 1) : 0) - lean.y) * k;
    me.sign.material.opacity = him.sign.material.opacity = 1 - close;
    seat.x += lean.x * 26 * (1 - close * .6); seat.y -= lean.y * 12 * (1 - close * .6); seat.x += push * 3.4 * Math.sin(clock * 91); seat.y += push * 3 * Math.cos(clock * 77); camera.position.copy(seat); camera.lookAt(aim); camera.rotateZ(push * .02 * Math.sin(clock * 63) - close * .05);
    r.render(scene, camera);
    // A slow computer gets fewer pixels before it gets a stuttering fight.
    slow = dt > .028 ? slow + 1 : Math.max(0, slow - 1); if (slow > 24 && sharp > .7) { sharp = Math.max(.7, sharp * .75); r.setPixelRatio(sharp); slow = 0; }
  }
  draw(0);
  return { draw, again() { t = 0; }, at(when) { t = when; } };
}
