// The 3D scenes of the site: the menu taken apart, the player who dances in the pictures of the effects, and the people who made it. Built into site/depth.js.
import {
  AmbientLight, BackSide, BoxGeometry, BufferAttribute, CanvasTexture, CircleGeometry, Color, CylinderGeometry, DirectionalLight, DoubleSide, ExtrudeGeometry, Group, Mesh,
  MeshBasicMaterial, MeshLambertMaterial, MeshStandardMaterial, NearestFilter, PerspectiveCamera, PlaneGeometry, PMREMGenerator, Raycaster, RingGeometry, Scene, ShaderMaterial,
  Shape, ShapeGeometry, Sprite, SpriteMaterial, SRGBColorSpace, TextureLoader, TorusGeometry, Vector2, Vector3, WebGLRenderer, AdditiveBlending,
} from "three";

export { fight } from "./fight.js";

export const TAU = Math.PI * 2, clamp = (v, a = 0, b = 1) => Math.max(a, Math.min(b, v)), mix = (a, b, t) => a + (b - a) * t;
export const soft = t => { t = clamp(t); return t * t * (3 - 2 * t); }, out = t => 1 - (1 - clamp(t)) ** 4;
const loader = new TextureLoader();
// A picture that fails gets two more tries.
const fetchPicture = (url, tries = 2) => loader.loadAsync(url).catch(e => { if (!tries) throw new Error("no picture " + url); return new Promise(r => setTimeout(r, 900)).then(() => fetchPicture(url + (tries === 2 ? "?again" : "&again"), tries - 1)); });
export const picture = url => fetchPicture(url).then(t => { t.colorSpace = SRGBColorSpace; return t; });

export function renderer(canvas) {
  const r = new WebGLRenderer({ canvas, antialias: true, alpha: true });
  r.setPixelRatio(Math.min(devicePixelRatio, 2)); r.setClearColor(0, 0);
  return r;
}
export function fit(r, camera) {
  const c = r.domElement, w = c.clientWidth, h = c.clientHeight, size = r.getSize(new Vector2());
  if (size.x !== w || size.y !== h) { r.setSize(w, h, false); camera.aspect = w / h; camera.updateProjectionMatrix(); }
  return w / h;
}
/** A dark studio with a few soft lamps: this is what the chrome has to reflect. */
function studio(r) {
  const s = new Scene(); s.background = new Color(.012, .012, .014);
  const lamp = (x, y, z, w, h, power) => { const m = new Mesh(new PlaneGeometry(w, h), new MeshBasicMaterial({ color: new Color(power, power, power * 1.02), side: DoubleSide })); m.position.set(x, y, z); m.lookAt(0, 0, 0); s.add(m); };
  lamp(0, 9, 2, 12, 3, 9); lamp(-9, 2, 4, 2, 9, 6); lamp(9, -1, 5, 1.2, 8, 7); lamp(3, -8, 3, 9, 1, 2.5); lamp(0, 3, -9, 8, 1.4, 5);
  const p = new PMREMGenerator(r), t = p.fromScene(s, .02).texture; p.dispose(); return t;
}
function rounded(w, h, r) {
  const s = new Shape(), x = -w / 2, y = -h / 2;
  s.moveTo(x + r, y); s.lineTo(x + w - r, y); s.absarc(x + w - r, y + r, r, -Math.PI / 2, 0); s.lineTo(x + w, y + h - r); s.absarc(x + w - r, y + h - r, r, 0, Math.PI / 2);
  s.lineTo(x + r, y + h); s.absarc(x + r, y + h - r, r, Math.PI / 2, Math.PI); s.lineTo(x, y + r); s.absarc(x + r, y + r, r, Math.PI, Math.PI * 1.5); return s;
}
/** A flat rounded face that shows the part [u, v, width, height] of a picture, counted from its top left. */
function face(w, h, r, [u, v, uw, vh]) {
  const g = new ShapeGeometry(rounded(w, h, r), 10), p = g.attributes.position, t = g.attributes.uv;
  for (let i = 0; i < p.count; i++) t.setXY(i, u + (p.getX(i) / w + .5) * uw, 1 - (v + (.5 - p.getY(i) / h) * vh));
  return g;
}
function block(w, h, r, depth, edge) {
  const g = new ExtrudeGeometry(rounded(w - edge * 2, h - edge * 2, Math.max(.01, r - edge)), { depth: depth - edge * 2, bevelSize: edge, bevelThickness: edge, bevelSegments: 4, curveSegments: 10 });
  g.translate(0, 0, -depth / 2 + edge); return g;
}

// ---- the menu ---- one unit is 100 pixels of a 2400 x 1350 photo of it
const px = x => x / 100 - 12, py = y => 6.75 - y / 100;
const COUNT = [8, 5, 1, 18, 10, 5, 9, 0], FIXED = { 1: [4], 4: [2, 3, 8, 9] }, STARTS_ON = { 4: [0, 5, 6] }, TITLE_END = [513, 395, 495, 364, 440, 470, 621, 533];

export async function gui(canvas, { eye, motion, gaze, onSection, calm }) {
  const r = renderer(canvas), scene = new Scene(), camera = new PerspectiveCamera(22, 1, 1, 300), sharp = Math.min(8, r.capabilities.getMaxAnisotropy());
  scene.environment = studio(r);
  const crisp = t => { t.anisotropy = sharp; return t; };
  const sets = [], load = i => sets[i] ??= Promise.all([picture(`gui/${i}.webp`), COUNT[i] ? picture(`gui/${i}-off.webp`) : null, COUNT[i] ? picture(`gui/${i}-on.webp`) : null]).then(a => { for (const t of a) if (t) { crisp(t); r.initTexture(t); } return a; }).catch(e => { delete sets[i]; throw e; });
  const [first, orbs] = await Promise.all([load(0), picture("gui/orbs.webp").then(crisp)]);

  const world = new Group(), body = new Group(); scene.add(world); world.add(body);
  const chrome = new MeshStandardMaterial({ color: 0xc9cace, metalness: 1, roughness: .16 }), dark = new MeshStandardMaterial({ color: 0x3a3a3e, metalness: 1, roughness: .3 }), piano = new MeshStandardMaterial({ color: 0x050506, metalness: .5, roughness: .16 });
  body.add(new Mesh(block(24.5, 14, 1.05, .8, .2), chrome));
  const back = new Mesh(face(24, 13.5, .85, [0, 0, 1, 1]), piano); back.rotation.y = Math.PI; back.position.z = -.402; body.add(back);
  const plate = new Mesh(face(24, 13.5, .85, [0, 0, 1, 1]), new MeshBasicMaterial({ map: first[0] })); plate.position.z = .402; body.add(plate);

  // the eye, alive: small on the front, large on the back
  const look = new CanvasTexture(eye.out.canvas); look.colorSpace = SRGBColorSpace; look.anisotropy = sharp;
  const living = new MeshBasicMaterial({ map: look, transparent: true, depthWrite: false });
  const glowPicture = (() => { const c = document.createElement("canvas"); c.width = c.height = 128; const g = c.getContext("2d"), l = g.createRadialGradient(64, 64, 0, 64, 64, 64); for (let i = 0; i <= 10; i++) { const f = i / 10; l.addColorStop(f, `rgba(255,255,255,${clamp((Math.exp(-f * f * 3.2) - .0408) / .9592)})`); } g.fillStyle = l; g.fillRect(0, 0, 128, 128); return new CanvasTexture(c); })();
  const glow = (w, h, power) => new Mesh(new PlaneGeometry(w, h), new MeshBasicMaterial({ map: glowPicture, transparent: true, opacity: power, depthWrite: false, blending: AdditiveBlending }));
  const small = new Mesh(new PlaneGeometry(4.3, 4.3 / 1.5), living); small.position.set(px(379), py(136), .95); body.add(small);
  const smallGlow = glow(5, 3.4, .16); smallGlow.position.set(px(379), py(131), .41); body.add(smallGlow);
  const large = new Mesh(new PlaneGeometry(19, 19 / 1.5), living); large.rotation.y = Math.PI; large.position.z = -.95; body.add(large);
  const largeGlow = glow(24, 13, .13); largeGlow.rotation.y = Math.PI; largeGlow.position.z = -.42; body.add(largeGlow);

  // how many are on, written beside the title
  const note = document.createElement("canvas"); note.width = 320; note.height = 80; const ng = note.getContext("2d"), noteMap = new CanvasTexture(note); noteMap.colorSpace = SRGBColorSpace;
  const count = new Mesh(new PlaneGeometry(1.6, .4), new MeshBasicMaterial({ map: noteMap, transparent: true, depthWrite: false })); body.add(count);
  const write = () => { const n = on[section].size; ng.clearRect(0, 0, 320, 80); if (n) { ng.font = "300 46px Host, sans-serif"; ng.fillStyle = "#9b9ca1"; ng.fillText(n + " on", 0, 56); } noteMap.needsUpdate = true; count.position.set(px(TITLE_END[section] + 24) + .8, py(286), .41); };

  // the round buttons
  const buttons = Array.from({ length: 8 }, (_, i) => {
    const g = new Group(), rim = new Mesh(new CylinderGeometry(.375, .375, .17, 48).rotateX(Math.PI / 2), dark);
    const disc = row => { const c = new CircleGeometry(.36, 48), p = c.attributes.position, t = c.attributes.uv, k = row ? 78 : 69; for (let n = 0; n < p.count; n++) t.setXY(n, (i * 96 + 48 + p.getX(n) / .72 * k) / 768, 1 - (row * 96 + 48 - p.getY(n) / .72 * k) / 192); return new Mesh(c, new MeshBasicMaterial({ map: orbs })); };
    const a = disc(0), b = disc(1); a.position.z = .09; b.position.z = -.09; b.rotation.x = Math.PI; g.add(rim, a, b);
    g.position.set(px(620 + 146.6 * i), py(131), .6); g.userData = { button: i, lift: 0, turn: 0 }; body.add(g); return g;
  });

  // the cards: off on one side, on on the other
  const offFace = new MeshBasicMaterial({ map: first[1] }), onFace = new MeshBasicMaterial({ map: first[2] }), solid = block(6.34, 1.21, .2, .16, .035);
  const cards = Array.from({ length: 18 }, (_, i) => {
    const c = i % 3, l = Math.floor(i / 3), uv = [650 * c / 1934, 140 * l / 821, 634 / 1934, 121 / 821], g = new Group(), shape = face(6.34, 1.21, .2, uv);
    const a = new Mesh(shape, offFace), b = new Mesh(shape, onFace); a.position.z = .082; b.position.z = -.082; b.rotation.x = Math.PI; g.add(new Mesh(solid, dark), a, b);
    g.position.set(px(233 + 650 * c + 317), py(346 + 140 * l + 60.5), 0); g.userData = { card: i, there: 0, lift: 0, turn: 0, nudge: 0, delay: (c + l) * .045 }; body.add(g); return g;
  });

  // the ring, and three lights that run on it
  const ringMaterial = new ShaderMaterial({ transparent: true, depthWrite: false, uniforms: { run: { value: 0 }, shown: { value: 0 } },
    vertexShader: "varying float a;void main(){a=uv.x;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}",
    fragmentShader: "varying float a;uniform float run,shown;void main(){float t=fract((run-a)*3.);float l=.2+.8*pow(1.-t,14.);gl_FragColor=vec4(vec3(.965),l*step(a,shown));}" });
  const RING = 16.4, ring = new Mesh(new TorusGeometry(RING, .028, 8, 420), ringMaterial), tilt = new Group(); tilt.rotation.set(-1.5, .13, 0); tilt.add(ring); world.add(tilt);
  const heads = [0, 1, 2].map(() => { const s = new Sprite(new SpriteMaterial({ map: glowPicture, transparent: true, depthWrite: false, blending: AdditiveBlending })); s.scale.setScalar(1.5); tilt.add(s); return s; });

  const on = COUNT.map((_, i) => new Set(STARTS_ON[i])), ray = new Raycaster(), point = new Vector2(9, 9);
  let section = 0, next = null, change = 1, shown = 0, age = 0, wink = 1, hover = null, down = null, yaw = 0, pitch = 0, vy = 0, vp = 0, idle = 9, loose = false, dirty = true;
  const homeYaw = -.34, homePitch = .13;
  const pickAt = e => { const b = canvas.getBoundingClientRect(); point.set((e.clientX - b.left) / b.width * 2 - 1, 1 - (e.clientY - b.top) / b.height * 2); ray.setFromCamera(point, camera);
    const hit = ray.intersectObject(body, true)[0]; for (let o = hit?.object; o; o = o.parent) if (o.userData.card !== undefined || o.userData.button !== undefined) return o; return null; };

  async function show(i) {
    if (i === (next ?? section)) return;
    next = i; onSection(i); const want = i, set = await load(i).catch(() => null); if (want !== next) return;
    if (!set) { next = null; onSection(section); return; }
    const swap = () => {
      section = i; next = null; plate.material.map = set[0]; if (set[1]) { offFace.map = set[1]; onFace.map = set[2]; }
      cards.forEach(c => { c.userData.there = 0; c.userData.turn = on[i].has(c.userData.card) ? 1 : 0; }); write(); change = 0; dirty = true;
    };
    if (calm()) { swap(); change = 9; draw(0); } else { leaving = { at: 0, swap }; vy += (i > section ? 1 : -1) * 1.1; }
  }
  let leaving = null;
  function press(o) {
    if (o.userData.button !== undefined) return show(o.userData.button);
    const i = o.userData.card; if (FIXED[section]?.includes(i)) { o.userData.nudge = 1; return; }
    on[section].has(i) ? on[section].delete(i) : on[section].add(i); write(); if (calm()) draw(0);
  }

  canvas.addEventListener("pointerdown", e => { down = { x: e.clientX, y: e.clientY, far: 0, id: e.pointerId, over: pickAt(e) }; canvas.setPointerCapture(e.pointerId); });
  canvas.addEventListener("pointermove", e => {
    if (down && e.pointerId === down.id) {
      const dx = e.clientX - down.x, dy = e.clientY - down.y; down.far += Math.abs(dx) + Math.abs(dy); down.x = e.clientX; down.y = e.clientY;
      if (down.far > 6) { hover = null; loose = true; idle = 0; const k = 4.6 / canvas.clientWidth; yaw += dx * k; vy = clamp(dx * k * 45, -4, 4); if (e.pointerType === "mouse") { pitch = clamp(pitch + dy * k, -1, 1); vp = 0; } if (calm()) draw(0); }
    } else if (e.pointerType === "mouse") { hover = pickAt(e); canvas.style.cursor = hover ? "pointer" : "grab"; }
  });
  const up = e => { if (!down || e.pointerId !== down.id) return; if (e.type === "pointerup" && down.far <= 6 && down.over) press(down.over); down = null; };
  canvas.addEventListener("pointerup", up); canvas.addEventListener("pointercancel", up); canvas.addEventListener("pointerleave", () => hover = null);

  function draw(dt) {
    const still = calm(), a = fit(r, camera), ease = k => still ? 1 : 1 - Math.exp(-dt * k);
    age += dt; idle += dt; change += dt; shown = still ? 1 : Math.min(1, shown + dt / 1.5);
    // Wide screens see the whole ring, narrow ones come closer and let it run off the edge.
    const wide = a < 1.25 ? 27 : 35, away = Math.max(wide / (2 * Math.tan(camera.fov * Math.PI / 360) * a), 18.6 / (2 * Math.tan(camera.fov * Math.PI / 360)));
    camera.position.set(0, 0, away + 3);
    if (!down && !still) {
      yaw += vy * dt; vy *= Math.exp(-dt * 2.6);
      if (loose && idle > 2.5 || !loose) { const home = Math.round(yaw / TAU) * TAU; yaw += (home - yaw) * ease(1.7); pitch += (0 - pitch) * ease(1.7); if (Math.abs(yaw - home) < .01) loose = false; }
    }
    const arrive = 1 - out(shown);
    world.rotation.y = homeYaw + yaw + (still ? 0 : .1 * Math.sin(age * .45)) - arrive * 1.5; world.rotation.x = homePitch + pitch + (still ? 0 : .035 * Math.sin(age * .6)); world.scale.setScalar(1 - .25 * arrive);

    if (leaving) { leaving.at += dt; if (leaving.at > .42) { const s = leaving.swap; leaving = null; s(); } }
    wink += ((leaving || change < .18 ? 0 : 1) - wink) * ease(16);
    cards.forEach((c, i) => {
      const d = c.userData, here = i < COUNT[section], t = leaving ? 1 - soft((leaving.at - (.28 - d.delay)) / .16) : out((change - d.delay) / .75) * (section || change > 1 ? 1 : out((shown - .45 - d.delay) * 3));
      d.there = here ? t : 0; c.visible = d.there > .002;
      d.turn += ((on[section].has(i) ? 1 : 0) - d.turn) * ease(9); d.lift += ((hover === c ? 1 : 0) - d.lift) * ease(12); d.nudge *= still ? 0 : Math.exp(-dt * 5);
      const mid = Math.sin(clamp(d.turn) * Math.PI);
      c.rotation.x = d.turn * Math.PI + (1 - d.there) * -1.2; c.rotation.z = d.nudge * .05 * Math.sin(age * 50);
      c.position.z = .36 + (1.0 + .5 * d.lift + mid * 1.1 + (still ? 0 : .07 * Math.sin(age * 1.1 + i * .9))) * d.there; c.scale.setScalar(Math.max(.001, .7 + .3 * d.there));
    });
    buttons.forEach((b, i) => {
      const d = b.userData, me = i === (next ?? section); d.turn += ((me ? 1 : 0) - d.turn) * ease(8); d.lift += ((hover === b ? 1 : 0) - d.lift) * ease(12);
      b.rotation.x = d.turn * Math.PI; b.position.z = .54 + .1 * d.turn + .25 * d.lift + Math.sin(clamp(d.turn) * Math.PI) * .5; b.scale.setScalar(1 + .14 * d.turn + .08 * d.lift);
    });
    const box = canvas.getBoundingClientRect(), g = gaze(box.left + box.width / 2, box.top + box.height / 2);
    if (still) motion.open = .62; else motion.step(dt, .66 * wink + .01, g);
    // From behind the picture is mirrored in x, so the eye on the back would look away from the mouse.
    if (Math.cos(world.rotation.y) < 0 && !still) motion.x = -motion.x, motion.paint(eye), motion.x = -motion.x; else motion.paint(eye);
    look.needsUpdate = true;
    const run = still ? .2 : age * .045; ringMaterial.uniforms.run.value = run; ringMaterial.uniforms.shown.value = shown * 1.02;
    heads.forEach((h, i) => { const q = (run + i / 3) * TAU; h.position.set(Math.cos(q) * RING, Math.sin(q) * RING, 0); h.material.opacity = shown > .98 ? .75 : 0; });
    r.render(scene, camera);
  }
  write(); draw(0);
  for (let i = 1; i < 8; i++) (window.requestIdleCallback ?? setTimeout)(() => load(i).catch(() => {}));
  return { draw, show, get state() { return { section, on: [...on[section]], yaw }; } };
}

// ---- the people ---- one unit is one pixel of a skin; skins have the slim arms
function part(skin, w, h, d, u, v, grow, shell) {
  const g = new BoxGeometry(w + grow, h + grow, d + grow), t = g.attributes.uv, spots = [[u + d + w, v + d, d, h], [u, v + d, d, h], [u + d, v, w, d], [u + d + w, v, w, d], [u + d, v + d, w, h], [u + d + w + d, v + d, w, h]];
  spots.forEach(([x, y, a, b], f) => { const flip = f === 3; for (let k = 0; k < 4; k++) { const right = k % 2, low = k > 1 ? 1 : 0; t.setXY(f * 4 + k, (x + right * a) / 64, 1 - (y + (flip ? 1 - low : low) * b) / 64); } });
  return new Mesh(g, new MeshLambertMaterial({ map: skin, transparent: shell, alphaTest: shell ? .5 : 0, side: shell ? DoubleSide : 0 }));
}
export function person(skin) {
  const all = new Group(), limb = (x, y, z, w, h, d, u, v, u2, v2, drop, grow = .5) => { const g = new Group(); g.position.set(x, y, z); for (const m of [part(skin, w, h, d, u, v, 0, false), part(skin, w, h, d, u2, v2, grow, true)]) { m.position.y = drop; g.add(m); } all.add(g); return g; };
  return { all, head: limb(0, 24, 0, 8, 8, 8, 0, 0, 32, 0, 4, 1), body: limb(0, 24, 0, 8, 12, 4, 16, 16, 16, 32, -6), right: limb(-5.5, 22, 0, 3, 12, 4, 40, 16, 40, 32, -4), left: limb(5.5, 22, 0, 3, 12, 4, 32, 48, 48, 48, -4), rightLeg: limb(-2, 12, 0, 4, 12, 4, 0, 16, 0, 32, -6, .48), leftLeg: limb(2, 12, 0, 4, 12, 4, 16, 48, 0, 48, -6, .46) };
}

// The dance: every move takes the beat (half a turn is one beat) and says where the limbs go. Arms and legs: x swings, minus is forward; z lifts sideways.
const MOVES = [
  b => ({ rx: -.9 * Math.sin(b), lx: .9 * Math.sin(b), rz: -.25, lz: .25, tilt: .07 * Math.sin(b), twist: .3 * Math.sin(b), nod: .16 * Math.cos(b * 2), rl: .45 * Math.sin(b), ll: -.45 * Math.sin(b), hop: 1 }),
  b => ({ rz: -2.55 - .4 * Math.sin(b), lz: 2.55 - .4 * Math.sin(b), tilt: .12 * Math.sin(b), roll: -.2 * Math.sin(b), twist: .12 * Math.sin(b), rs: -.12, ls: .12, hop: 2 }),
  b => { const s = Math.max(-1, Math.min(1, Math.sin(b) * 1.7)), front = Math.cos(b / 2) > 0 ? -.55 : .5; return { rz: .75 * s - .1, lz: .75 * s + .1, rx: front, lx: -front, shift: -1.5 * s, tilt: .09 * s, roll: -.1 * s, rs: -.06, ls: .06, hop: .5 }; },
  b => { const s = (Math.sin(b / 2) > 0 ? 1 : -1) * Math.min(1, Math.abs(Math.sin(b / 2)) * 2.4), up = (1 + s) / 2; return { rz: -.3 - 2.1 * up, lz: .3 + 2.1 * (1 - up), rx: -.8 * (1 - up), lx: -.8 * up, twist: .4 * s, look: .35 * s, roll: -.12 * s, rl: -.35 * up, ll: -.35 * (1 - up), hop: 1.2 }; },
  b => ({ nod: .3 + .55 * Math.sin(b * 2), rx: -1.15 + .3 * Math.sin(b * 4), rz: .28, lx: -1.5, lz: .55, twist: -.35 + .08 * Math.sin(b), rs: -.16, ls: .16, rl: -.12, ll: .12, tilt: .04 * Math.sin(b), hop: .4 }),
];
const POSE = ["rx", "rz", "lx", "lz", "tilt", "twist", "nod", "roll", "look", "shift", "rl", "ll", "rs", "ls", "hop"];
const LONG = 8 * Math.PI;                    // a move lasts eight beats
const dancer = map => ({ ...person(map), y: 0, speed: 0, fly: false, landed: 9, wave: 0, waving: 0, spin: 0, vs: 0, lookX: 0, lookY: 0, squash: 0, beat: 0, move: 0, until: LONG, pose: Object.fromEntries(POSE.map(n => [n, 0])) });
export const crispMap = t => { t.magFilter = t.minFilter = NearestFilter; t.generateMipmaps = false; return t; };
const jump = p => { if (p.fly) return; p.fly = true; p.speed = 56; p.vs = 15; p.move = (p.move + 1) % MOVES.length; p.until = p.beat + LONG; };
/** One step of the dance: turn is what the whole body turns on, home where it faces, look where the head wants to go. */
function dance(p, dt, { still, on, turn, home, look: [lx, ly], s, held }) {
  const k = 1 - Math.exp(-dt * 7);
  if (p.fly) { p.speed -= 190 * dt; p.y += p.speed * dt; if (p.y <= 0) { p.squash = clamp(-p.speed / 110, .2, 1); p.y = 0; p.speed = 0; p.fly = false; p.landed = 0; } }
  p.landed += dt; p.squash *= Math.exp(-dt * 7); p.wave += (p.waving - p.wave) * k;
  // It dances by itself; under the mouse it throws its hands up and speeds up, and a click brings the next move.
  p.beat += dt * (6 + 3 * p.wave); if (p.beat > p.until) { p.move = (p.move + 1) % MOVES.length; p.until = p.beat + LONG; }
  const to = still || !on ? {} : MOVES[p.waving && !p.fly ? 1 : p.move](p.beat), d = p.pose, quick = still ? 1 : 1 - Math.exp(-dt * 16); for (const n of POSE) d[n] += ((to[n] ?? 0) - d[n]) * quick;
  p.all.position.set(d.shift, p.y - p.squash * 2.2 + (p.fly ? 0 : d.hop * Math.abs(Math.sin(p.beat))), 0); p.all.rotation.z = d.tilt;
  if (!held) { p.spin += p.vs * dt; p.vs *= Math.exp(-dt * 2.4); if (Math.abs(p.vs) < .3) p.spin += (Math.round(p.spin / TAU) * TAU - p.spin) * (1 - Math.exp(-dt * 1.3)); }
  turn.rotation.y = home + p.spin + d.twist;
  // The head follows the mouse, as far as a neck lets it.
  p.lookX += ((still ? 0 : lx) - p.lookX) * k; p.lookY += ((still ? 0 : ly) - p.lookY) * k;
  p.head.rotation.set(p.lookY * .5 + d.nod, p.lookX * .85 - home * .8 - d.twist * .7 + d.look, d.roll); const breath = Math.sin(s * 1.7), air = clamp(p.y / 9);
  p.right.rotation.set(d.rx - air * .5, 0, d.rz - .07 - .035 * breath - air * .5); p.left.rotation.set(d.lx - air * .5, 0, d.lz + .07 + .035 * breath + air * .5);
  p.rightLeg.rotation.x = d.rl + air * .55 - p.squash * .5; p.leftLeg.rotation.x = d.ll - air * .35 - p.squash * .5; p.rightLeg.rotation.z = d.rs - .02; p.leftLeg.rotation.z = d.ls + .02; p.all.scale.y = 1 - p.squash * .07;
}

// ---- the pictures of the effects ---- the player in them is taken out, and this one dances in the same place with the effects around it
const LINE = new ShaderMaterial({ transparent: true, depthWrite: false, side: DoubleSide, blending: AdditiveBlending, uniforms: { power: { value: 1 }, thin: { value: .03 }, soft: { value: .12 } },
  vertexShader: "varying vec2 q;void main(){q=uv*2.-1.;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}",
  fragmentShader: "varying vec2 q;uniform float power,thin,soft;void main(){float d=abs(length(q)-.72);float l=(1.-smoothstep(thin*.6,thin,d))+.42*exp(-d*d/(soft*soft))*(1.-smoothstep(.9,1.,length(q)));gl_FragColor=vec4(vec3(1.),clamp(l,0.,1.)*power);}" });
/** A glowing ring that lies flat. Its radius is that of the line. */
function hoop(radius, thin, soft) { const m = new Mesh(new PlaneGeometry(radius * 2 / .72, radius * 2 / .72), LINE.clone()); m.material.uniforms.thin.value = thin; m.material.uniforms.soft.value = soft; m.rotation.x = -Math.PI / 2; return m; }
const TAIL = 1.5;
function comet(spark, radius) {
  const tail = new Mesh(new TorusGeometry(radius, .34, 6, 48, TAIL), new ShaderMaterial({ transparent: true, depthWrite: false, blending: AdditiveBlending,
    vertexShader: "varying float a;void main(){a=uv.x;vec3 c=position-normal*.34;gl_Position=projectionMatrix*modelViewMatrix*vec4(c+normal*.34*a*a,1.);}", fragmentShader: "varying float a;void main(){gl_FragColor=vec4(vec3(1.),a*a*.85);}" }));
  const head = new Sprite(new SpriteMaterial({ map: spark, transparent: true, depthWrite: false, blending: AdditiveBlending })), g = new Group(), flat = new Group(); head.position.set(Math.cos(TAIL) * radius, Math.sin(TAIL) * radius, 0); head.scale.setScalar(5.4);
  flat.add(tail, head); flat.rotation.x = Math.PI / 2; flat.scale.z = -1; g.add(flat); return g;
}
/**
 * pictures: { canvas, photo, empty, at: [x, y] of the piece without the player, size of it, feet: where it stands in the photo, scale: pixels of one pixel of a skin,
 * zoom: how much finer the canvas is than the photo, light, lights, circles }. Gives one draw function for each.
 */
export async function effects(pictures, url, { mouse }) {
  const map = crispMap(await picture(url)), W = 900, H = 640, r = new WebGLRenderer({ antialias: true, alpha: true, failIfMajorPerformanceCaveat: true }); r.setPixelRatio(1); r.setSize(W, H, false); r.setClearColor(0, 0); r.autoClear = false;
  const spark = (() => { const c = document.createElement("canvas"); c.width = c.height = 64; const g = c.getContext("2d"), l = g.createRadialGradient(32, 32, 0, 32, 32, 32); [[0, 1], [.16, 1], [.26, .5], [.5, .14], [1, 0]].forEach(([f, a]) => l.addColorStop(f, `rgba(255,255,255,${a})`)); g.fillStyle = l; g.fillRect(0, 0, 64, 64); return new CanvasTexture(c); })();
  return pictures.map((o, n) => {
    const { canvas, zoom = 1 } = o, g = canvas.getContext("2d"), [x, y] = o.at, w = Math.round(o.size[0] * zoom), h = Math.round(o.size[1] * zoom), scene = new Scene(), turn = new Group(), p = dancer(map), away = 100, camera = new PerspectiveCamera(2 * Math.atan(o.size[1] / (2 * o.scale * away)) * 180 / Math.PI, w / h, 1, 400);
    camera.position.set(0, 16 + away * Math.sin(o.above), away * Math.cos(o.above)); camera.lookAt(0, 16, 0); camera.updateMatrixWorld();
    // The camera is moved over the picture until the feet stand where they stood.
    const feet = new Vector3(0, 0, 0).project(camera); camera.setViewOffset(w, h, (feet.x * .5 + .5) * w - (o.feet[0] - x) * zoom, (.5 - feet.y * .5) * h - (o.feet[1] - y) * zoom, w, h);
    const [sky, sun, back] = o.light, a = new AmbientLight(sky[0], sky[1]), b = new DirectionalLight(sun[0], sun[1]), c = new DirectionalLight(back[0], back[1]); b.position.set(4, 7, 9); c.position.set(-5, 6, -7);
    turn.add(p.all); scene.add(a, b, c, turn); p.move = n; p.beat = n * 2;
    const solid = []; p.all.traverse(m => m.isMesh && solid.push(m.material));
    const fx = new Group(); scene.add(fx);
    const halo = hoop(5.2, .035, .11); halo.position.y = 12.6; p.head.add(halo);
    const comets = Array.from({ length: o.lights }, (_, i) => { const q = comet(spark, 11.5 + i % 2); fx.add(q); return q; }), circles = Array.from({ length: o.circles }, () => { const q = hoop(1, .016, .07); q.position.y = .2; fx.add(q); return q; });
    const host = canvas.closest("figure, .dusk"); let age = n * 3, next = 2.4;
    host.addEventListener("pointermove", e => { if (e.pointerType === "mouse") p.waving = 1; }); host.addEventListener("pointerleave", () => p.waving = 0); host.addEventListener("click", () => jump(p));
    canvas.width = o.photo.naturalWidth * zoom; canvas.height = o.photo.naturalHeight * zoom; g.imageSmoothingQuality = "high"; g.drawImage(o.photo, 0, 0, canvas.width, canvas.height);
    return dt => {
      age += dt; const box = canvas.getBoundingClientRect(), moved = performance.now() - mouse.at < 5000, cx = box.left + box.width / 2, cy = box.top + box.height * .4;
      if (o.circles && age > next) { jump(p); next = age + 3.6; }
      dance(p, dt, { still: false, on: true, turn, home: -.3, s: age, held: false, look: moved ? [clamp((mouse.x - cx) / 420, -1, 1), clamp((mouse.y - cy) / 420, -1, 1)] : [.5 * Math.sin(age * .5), .15 * Math.sin(age * .37)] });
      comets.forEach((q, i) => { q.position.y = 13 + 7 * Math.sin(age * .8 + i * 2.1); q.rotation.set(.32 * Math.sin(age * .5 + i), age * -2.3 + i * TAU / o.lights, .3 * Math.cos(age * .43 + i * 1.7), "ZXY"); });
      circles.forEach((q, i) => { const t = (p.landed - i * .2) / 1.5; q.visible = t > 0 && t < 1; if (q.visible) { q.scale.setScalar(5 + 21 * out(t)); q.material.uniforms.power.value = (1 - t) ** 1.2 * (1 - i * .3); } });
      const show = () => g.drawImage(r.domElement, 0, H - h, w, h, 0, 0, w, h);
      g.save(); g.beginPath(); g.rect(x * zoom, y * zoom, w, h); g.clip(); g.translate(x * zoom, y * zoom); g.drawImage(o.empty, 0, 0, w, h);
      // its shadow, then the player with a glow around the body, then the lights: those are hidden where the body stands before them
      g.save(); g.translate((o.feet[0] - x) * zoom, (o.feet[1] - y) * zoom); g.scale(1, .42); const wide = 8.5 * o.scale * zoom, dark = g.createRadialGradient(0, 0, 0, 0, 0, wide); dark.addColorStop(0, `rgba(0,0,4,${.6 * (1 - clamp(p.y / 16))})`); dark.addColorStop(1, "rgba(0,0,4,0)"); g.fillStyle = dark; g.fillRect(-wide, -wide, wide * 2, wide * 2); g.restore();
      r.setViewport(0, 0, w, h); r.clear(); fx.visible = halo.visible = false; r.render(scene, camera);
      if (o.glow) { g.shadowColor = `rgba(226,226,255,${o.glow})`; g.shadowBlur = 2.6 * o.scale * zoom; } show(); g.shadowColor = "transparent";
      for (const m of solid) m.colorWrite = false; r.clear(); fx.visible = halo.visible = true; r.render(scene, camera); for (const m of solid) m.colorWrite = true;
      g.globalCompositeOperation = "lighter"; show(); g.restore();
    };
  });
}

export async function makers(canvas, skins, { mouse, calm }) {
  const maps = await Promise.all(skins.map(picture)); maps.forEach(crispMap);
  const r = renderer(canvas), scene = new Scene(), camera = new PerspectiveCamera(24, 1, 1, 500);
  const key = new DirectionalLight(0xffffff, 2.3), rim = new DirectionalLight(0xffffff, 5), rim2 = new DirectionalLight(0xffffff, 3.4); key.position.set(-3, 5, 9); rim.position.set(6, 5, -7); rim2.position.set(-7, 3, -6);
  scene.add(new AmbientLight(0xffffff, 1.15), key, rim, rim2);
  const people = maps.map((m, i) => {
    const p = dancer(m), g = new Group(), turn = new Group(); turn.add(p.all); g.add(turn); scene.add(g);
    const rings = [0, 1, 2].map(() => { const q = new Mesh(new RingGeometry(.93, 1, 96), new MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0, depthWrite: false, side: DoubleSide })); q.rotation.x = -Math.PI / 2; q.position.y = .05; g.add(q); return q; });
    const floor = new Mesh(new RingGeometry(8.7, 8.9, 96), new MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0, depthWrite: false, side: DoubleSide })); floor.rotation.x = -Math.PI / 2; g.add(floor);
    return { ...p, g, turn, rings, floor, side: i ? 1 : -1, at: maps.length < 2 ? 0 : i ? 1 : -1, off: i * 1.7, start: .15 + i * .28, begun: false };
  });
  let age = 0, down = null, half = 30; const v = new Vector3();
  const over = e => { const b = canvas.getBoundingClientRect(); return people[(e.clientX - b.left) / b.width < .5 ? 0 : people.length - 1]; };
  canvas.addEventListener("pointerdown", e => { down = { x: e.clientX, far: 0, p: over(e), id: e.pointerId }; canvas.setPointerCapture(e.pointerId); });
  canvas.addEventListener("pointermove", e => { if (down) { const dx = e.clientX - down.x; down.x = e.clientX; down.far += Math.abs(dx); if (down.far > 5) { down.p.spin += dx * .012; down.p.vs = dx * .012 * 45; if (calm()) draw(0); } } else if (e.pointerType === "mouse") for (const p of people) p.waving = p === over(e) ? 1 : 0; });
  canvas.addEventListener("pointerup", () => { if (down && down.far <= 5 && down.p.begun) jump(down.p); down = null; }); canvas.addEventListener("pointercancel", () => down = null); canvas.addEventListener("pointerleave", () => { for (const p of people) p.waving = 0; });

  function draw(dt) {
    const still = calm(), a = fit(r, camera), box = canvas.getBoundingClientRect(), tan = Math.tan(camera.fov * Math.PI / 360), away = Math.max(47 / (2 * tan), (people.length < 2 ? 26 : 42) / (2 * tan * a));
    camera.position.set(0, 21, away); camera.lookAt(0, 17.5, 0); half = tan * away * a; age += dt;
    const moved = performance.now() - mouse.at < 5000;
    for (const p of people) {
      const s = still ? 0 : age + p.off, home = -p.side * .3;
      if (still) { p.begun = true; p.y = 0; } else if (!p.begun) { if (age > p.start) { p.begun = true; p.fly = true; p.y = 46; p.speed = -20; } }
      const cx = box.left + box.width * (.5 + p.at * .25), cy = box.top + box.height * .28;
      dance(p, dt, { still, on: p.begun, turn: p.turn, home, s, held: down?.p === p, look: moved ? [clamp((mouse.x - cx) / 420, -1, 1), clamp((mouse.y - cy) / 420, -1, 1)] : [.5 * Math.sin(s * .5), .15 * Math.sin(s * .37)] });
      p.g.visible = p.begun; p.g.position.set(p.at * half * .5, 0, 0); p.floor.material.opacity = still ? .3 : .3 * soft(p.landed * 2) * (p.fly ? .3 : 1);
      p.rings.forEach((q, i) => { const t = (p.landed - i * .11) / .9, l = t > 0 && t < 1; q.visible = l; if (l) { q.scale.setScalar(4 + 13 * out(t)); q.material.opacity = (1 - t) ** 1.5 * (.95 - i * .25); } });
    }
    r.render(scene, camera);
  }
  draw(0);
  return { draw, people };
}
