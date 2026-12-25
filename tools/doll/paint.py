"""Paints the doll's one texture, 1024 pixels square: face, hair, cloth, frills, stockings, ribbons and the two shine spheres."""
import numpy as np, sys
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter as blur, gaussian_filter1d as blur1

N = 1024; rng = np.random.default_rng(5); sheet = np.zeros((N, N, 3)) + .8
hexa = lambda h: np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)]) / 255
ss = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
mix = lambda a, b, t: a + (b - a) * np.asarray(t)[..., None]


def put(region, img):
    x0, y0, x1, y1 = [int(round(v * N)) for v in region]; assert img.shape[:2] == (y1 - y0, x1 - x0), (img.shape, region); sheet[y0:y1, x0:x1] = img[..., :3]


# The face, painted four times larger ----------------------------------------------------------------------------------------------------------
S = 512 * 4; PX = S / 5.8; PY = S / 6.7
X = lambda x: S / 2 + x * PX
Y = lambda y: (30.9 - y) * PY
skin = hexa('#f8e9e7'); yy, xx = np.mgrid[0:S, 0:S]; fx, fy = (xx - S / 2) / PX, 30.9 - yy / PY
f = np.broadcast_to(skin, (S, S, 3)).copy()
f = mix(f, hexa('#d9c2c4'), .75 * ss(28.6, 30.4, fy)); f = mix(f, hexa('#cdb3b6'), .55 * ss(1.7, 2.6, np.abs(fx)) * ss(24.6, 25.6, fy)); f = mix(f, hexa('#c9b0b4'), .6 * ss(24.9, 24.35, fy))
f = mix(f, hexa('#d8bfc2'), .5 * np.exp(-((np.abs(fx) - 1.2) / .85) ** 2 - ((fy - 27.55) / .38) ** 2))
for s in (1, -1): f = mix(f, hexa('#e0a5a4'), .36 * np.exp(-((fx - s * 1.62) / .62) ** 2 - ((fy - 26.12) / .34) ** 2))
f = mix(f, hexa('#cfb2b4'), .55 * np.exp(-((fx - .05) / .13) ** 2 - ((fy - 25.88) / .09) ** 2)); f = mix(f, np.ones(3), .5 * np.exp(-((fx + .03) / .07) ** 2 - ((fy - 26.10) / .09) ** 2))
f = mix(f, hexa('#d3b7b9'), .5 * np.exp(-(fx / .34) ** 2 - ((fy - 25.02) / .07) ** 2))


def bez(points, n=60):
    from scipy.interpolate import CubicSpline
    p = np.asarray(points, float); d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))]; return CubicSpline(d, p)(np.linspace(0, d[-1], n))


def layer(draw_, soft=0.0):
    im = Image.new('L', (S, S), 0); draw_(ImageDraw.Draw(im)); a = np.asarray(im).astype(float) / 255; return blur(a, soft) if soft else a


poly = lambda pts: (lambda d: d.polygon([(X(x), Y(y)) for x, y in pts], fill=255))


def stroke(pts, w):
    p = np.asarray(pts, float); q = np.stack([X(p[:, 0]), Y(p[:, 1])], 1); t = np.gradient(q, axis=0); t /= np.maximum(np.linalg.norm(t, axis=1, keepdims=True), 1e-6); n = np.stack([-t[:, 1], t[:, 0]], 1); w = np.interp(np.linspace(0, 1, len(p)), np.linspace(0, 1, len(w)), w)[:, None] * PX / 2
    return lambda d: d.polygon([tuple(v) for v in np.concatenate([q + n * w, (q - n * w)[::-1]])], fill=255)


def eye(f, s):
    """One eye. e turns 'towards the ear' into the side it lies on. Heavy lid, tall dark iris that is brown-grey below, light at the same side in both."""
    cx, cy = s * 1.21, 26.93; at = lambda pts: [(cx + s * u, cy + v) for u, v in pts]
    top = bez([(-.78, .16), (-.56, .24), (-.24, .28), (.14, .25), (.50, .16), (.76, .02), (.84, -.10)]); low = bez([(.84, -.10), (.70, -.36), (.42, -.53), (.02, -.57), (-.34, -.50), (-.60, -.26), (-.78, .16)])
    white = layer(poly(at(np.concatenate([top, low]))), 1.5); w = mix(np.broadcast_to(hexa('#e9e2e8'), f.shape), hexa('#9f929c'), ss(cy - .15, cy + .24, fy)); f = f * (1 - white[..., None]) + w * white[..., None]
    ix = cx - .02 * s; iy = cy - .08; ex, ey = (fx - ix) / .49, (fy - iy) / .57; r = np.sqrt(ex ** 2 + ey ** 2); inside = ss(1.02, .98, r) * white
    iris = np.broadcast_to(hexa('#4a3a3d'), f.shape).copy(); iris = mix(iris, hexa('#8d7a7b'), ss(.1, -.75, ey) * ss(1.0, .55, r)); iris = mix(iris, hexa('#b3a0a0'), .55 * np.exp(-((ey + .62) / .20) ** 2 - (ex / .42) ** 2)); ang = np.arctan2(ey, ex); iris = iris * (1 + .10 * np.sin(ang * 23) * ss(.3, .7, r) * ss(.95, .8, r))[..., None]
    iris = mix(iris, hexa('#0e0b0d'), ss(-.28, .22, ey)); iris = mix(iris, hexa('#0b090a'), ss(.52, .44, np.sqrt((ex / 1.0) ** 2 + ((ey + .02) / 1.0) ** 2))); iris = mix(iris, hexa('#151011'), ss(.80, .95, r))
    f = f * (1 - inside[..., None]) + iris * inside[..., None]
    f = mix(f, hexa('#0c090b'), .6 * white * ss(cy + .02, cy + .26, fy))
    # The light: a leaf at her right side of the iris, a small one below, two flecks opposite
    lx = ix - .40; g = layer(poly(bez([(lx - .14, iy + .10), (lx + .0, iy + .16), (lx + .19, iy + .07), (lx + .06, iy + .02), (lx + .09, iy - .08), (lx - .07, iy - .02), (lx - .14, iy + .10)])), 1.2); f = mix(f, np.ones(3), g)
    for a, b in (((ix + .28, iy + .06), (ix + .42, iy + .0)), ((ix + .22, iy - .22), (ix + .34, iy - .29))): f = mix(f, np.array([.95, .92, .95]), .85 * layer(stroke([a, b], [.035, .02]), 1))
    f = mix(f, np.array([.9, .85, .88]), .5 * np.exp(-((fx - ix - .05) / .20) ** 2 - ((fy - iy + .42) / .07) ** 2) * inside)
    # Lashes: a thick upper line that runs out behind the eye, spikes, a thinner line below that opens in the middle
    line = bez([(-.92, .16), (-.62, .29), (-.26, .345), (.14, .32), (.52, .22), (.80, .06), (1.06, -.10)]); f = mix(f, hexa('#0d0a0c'), layer(stroke(at(line), [.01, .13, .20, .22, .23, .23, .02]), 1.2))
    for u, v, du, dv, wd in ((-.62, .30, -.22, .09, .06), (-.72, .20, -.22, -.03, .05), (.80, .12, .30, .10, .09), (.86, .0, .28, -.10, .09), (.70, .22, .24, .18, .07), (.52, .30, .12, .15, .05), (-.40, .36, -.10, .11, .045)):
        f = mix(f, hexa('#0d0a0c'), layer(stroke(at(bez([(u, v), (u + du * .55, v + dv * .35), (u + du, v + dv)], 20)), [wd, wd * .7, .005]), 1))
    f = mix(f, hexa('#120e10'), layer(stroke(at(bez([(.86, -.10), (.73, -.36), (.45, -.545), (.05, -.60), (-.30, -.54)])), [.035, .075, .075, .055, .01]), 1.1))
    f = mix(f, hexa('#1c1618'), .8 * layer(stroke(at(bez([(-.78, .14), (-.64, -.18), (-.47, -.40)])), [.05, .03, .005]), 1.1))
    for u, v, du, dv in ((.62, -.46, .11, -.10), (.44, -.55, .07, -.12), (.74, -.32, .13, -.06)): f = mix(f, hexa('#1a1416'), layer(stroke(at([(u, v), (u + du, v + dv)]), [.035, .004]), 1))
    # The fold above the lid, a second faint one, the thin brow, the blush strokes
    f = mix(f, hexa('#6a4f52'), .85 * layer(stroke(at(bez([(-.70, .42), (-.32, .54), (.12, .55), (.56, .46), (.92, .24)])), [.005, .032, .036, .034, .005]), 1.3)); f = mix(f, hexa('#a98d90'), .7 * layer(stroke(at(bez([(-.34, .66), (.08, .69), (.46, .62)])), [.004, .022, .004]), 1.2))
    f = mix(f, hexa('#8a7270'), .75 * layer(stroke(at(bez([(-.78, .92), (-.36, 1.03), (.14, 1.03), (.72, .84)])), [.02, .05, .05, .006]), 1.6))
    for u in (.10, .24, .38, .52): f = mix(f, hexa('#c98f90'), .5 * layer(stroke(at([(u + .06, -.72), (u - .02, -.90)]), [.018, .006]), 1.6))
    return f


for s in (1, -1): f = eye(f, s)
f = mix(f, hexa('#5d4346'), .92 * layer(stroke(bez([(-.36, 25.235), (-.14, 25.262), (.10, 25.25), (.36, 25.20)]), [.008, .034, .030, .006]), 1.2)); f = mix(f, hexa('#dca9aa'), .28 * np.exp(-(fx / .26) ** 2 - ((fy - 25.13) / .06) ** 2))
face = f.reshape(512, 4, 512, 4, 3).mean((1, 3)); put((0, 0, .5, .5), face)
# The closed lid: skin with a lash line that bends down
Hh, Ww = 128 * 4, 256 * 4; v, u = np.mgrid[0:Hh, 0:Ww]; u = (u / Ww - .5) * 1.84; v = 27.62 - v / Hh * 1.3 - 26.93
lid = np.broadcast_to(skin, (Hh, Ww, 3)).copy(); lid = mix(lid, hexa('#d8bfc2'), .55 * np.exp(-((v - .30) / .34) ** 2)); curve_ = -.34 - .15 * np.cos(np.clip(u / .82, -1, 1) * np.pi / 2) + .10 * u; d = v - curve_
wd = .075 * np.sqrt(np.clip(1 - (u / .88) ** 2, 0, 1)) + .004; lid = mix(lid, hexa('#0f0b0d'), ss(1.25, .85, np.abs(d) / wd)); lid = mix(lid, hexa('#8a6e70'), .5 * np.exp(-((d - .62) / .03) ** 2) * ss(.8, .5, np.abs(u)))
for k in range(7): c = -.7 + k * .235; lid = mix(lid, hexa('#0f0b0d'), ss(.024, .010, np.abs(u - c - (c * .25 + .03) * (-(d) / .15))) * ss(-.17 - .03 * (k % 2), -.10, d) * ss(.02, -.01, d) * (abs(c) < .8))
put((0, .75, .25, .875), lid.reshape(128, 4, 256, 4, 3).mean((1, 3)))

# Hair: fine strands of different lightness, a soft band of light near the top, ends that are a little warmer -----------------------------------------
W, H = 512, 512; v = np.linspace(0, 1, H)[:, None]
n = sum(a * blur1(rng.normal(size=W * 1), k, mode='wrap') * np.sqrt(k) for a, k in ((.55, .7), (.8, 2.2), (.9, 7)))[None] * 1.0; drift = blur(rng.normal(size=(H, W)), (60, 1.2), mode='wrap'); drift /= drift.std(); fine = blur(rng.normal(size=(H, W)), (110, .5), mode='wrap'); fine /= fine.std()
n = n / n.std() * .8 + drift * .45 + fine * .35
base = mix(np.broadcast_to(hexa('#b9a698'), (H, W, 3)), hexa('#8d796f'), ss(.3, 2.3, -n) * .85); base = mix(base, hexa('#dccdbd'), ss(.1, 2.0, n) * .85)
band = np.exp(-((v - .20 - .02 * n) / .085) ** 2) * ss(-.9, 1.3, n); base = mix(base, hexa('#f3e8dc'), band * .62); base = base * (1 - .20 * ss(.10, .0, v))[..., None]; base = mix(base, hexa('#d3bfa0'), np.broadcast_to(.42 * ss(.62, 1, v), (H, W)))
put((.5, 0, 1, .5), np.clip(base * 1.12, 0, 1))

# Cloth: a very fine weave and soft unevenness -------------------------------------------------------------------------------------------------------
cloth, deep, light = hexa('#dcd5e2'), hexa('#a89cae'), hexa('#f1ecf5')


def weave(h, w, amount=.012, soft=.02): y_, x_ = np.mgrid[0:h, 0:w]; k = blur(rng.normal(size=(h, w)), 14, mode='wrap'); k /= k.std(); return (1 + amount * ((x_ + y_) % 2 * 2 - 1) + soft * k)[..., None]


put((0, .5, .25, .75), np.clip(np.broadcast_to(cloth, (256, 256, 3)) * weave(256, 256), 0, 1))
# Frill: gathers that start at the seam and fade, a stitched line, a fine folded edge
v, u = np.mgrid[0:256, 0:256] / 256; g = sum(a * np.cos(2 * np.pi * (k * u + p)) for a, k, p in ((1, 9, .1), (.7, 14, .4), (.5, 23, .7))); fr = np.broadcast_to(cloth, (256, 256, 3)).copy(); fade = (1 - v) ** 1.6
fr = mix(fr, deep, np.clip(.30 * fade + .32 * fade * g, 0, .8)); fr = mix(fr, light, np.clip(.22 * v * (1 + .5 * g), 0, .5)); fr = mix(fr, deep, .55 * np.exp(-((v - .09) / .018) ** 2) * (np.sin(u * 2 * np.pi * 40) > -.3)); fr = mix(fr, deep, .55 * np.exp(-((v - .935) / .012) ** 2)); fr = mix(fr, light, .8 * ss(.945, .965, v))
put((.25, .5, .5, .75), np.clip(fr * weave(256, 256, .008, .01), 0, 1))
# Skirt: long soft folds, darker at the seam, a sewn hem
v, u = np.mgrid[0:256, 0:512] / np.array([256, 512])[:, None, None]; k = blur(rng.normal(size=(256, 512)), (70, 9), mode='wrap'); k /= k.std(); sk = np.broadcast_to(cloth, (256, 512, 3)).copy(); sk = mix(sk, deep, np.clip(.34 * (1 - v) ** 3 + .12 * (1 - v) * np.maximum(0, -k), 0, 1)); sk = mix(sk, light, np.clip(.12 * k * v, 0, .4)); sk = mix(sk, deep, .5 * np.exp(-((v - .945) / .008) ** 2)); sk = mix(sk, light, .6 * ss(.95, .965, v)); sk = mix(sk, deep, .5 * ss(.985, .998, v))
put((.25, .75, .75, 1), np.clip(sk * weave(256, 512, .01, .01), 0, 1))
# Stockings: a knitted net of small dots
y_, x_ = np.mgrid[0:256, 0:256]; dots = ((x_ + (y_ // 2 % 2) * 2) % 4 < 2) * (y_ % 2); so = np.broadcast_to(hexa('#d8d1dc'), (256, 256, 3)) * (1 - .075 * dots)[..., None]; put((.5, .5, .75, .75), np.clip(so * weave(256, 256, 0, .012), 0, 1))
v = np.mgrid[0:128, 0:128][0] / 128; sk = np.broadcast_to(skin, (128, 128, 3)) * (1 - .05 * v)[..., None]; put((.75, .5, .875, .625), sk)
u = np.abs(np.mgrid[0:128, 0:128][1] / 127 * 2 - 1); rb = mix(np.broadcast_to(hexa('#d9d1e0'), (128, 128, 3)), light, .55 * (1 - u ** 2)); rb = mix(rb, hexa('#8f8397'), .75 * ss(.80, .97, u)); put((.875, .5, 1, .625), np.clip(rb, 0, 1))
# Shine: a sphere seen from the front, looked up by the way a surface faces. Polished black, and metal for the buckle
b, a = np.mgrid[0:128, 0:128] / 63.5 - 1; b = -b; r = np.sqrt(a * a + b * b); gl = np.broadcast_to(hexa('#141216'), (128, 128, 3)).copy(); gl = mix(gl, hexa('#4a464f'), .85 * ss(.55, 1.0, r)); gl = mix(gl, hexa('#5a5560'), .7 * ss(.15, .75, b) * ss(1, .6, r))
gl = mix(gl, np.array([.97, .95, 1]), .96 * ss(1.12, .82, np.sqrt(((a + .34) / .20) ** 2 + ((b - .52) / .15) ** 2))); gl = mix(gl, np.array([.85, .83, .9]), .8 * ss(1.15, .8, np.sqrt(((a - .42) / .09) ** 2 + ((b - .40) / .20) ** 2))); gl = mix(gl, hexa('#77727e'), .5 * ss(1.2, .7, np.sqrt((a / .7) ** 2 + ((b + .62) / .12) ** 2)))
put((.75, .625, .875, .75), blur(gl, (1.2, 1.2, 0)))
me = mix(np.broadcast_to(hexa('#8a8690'), (128, 128, 3)), hexa('#f7f5fa'), ss(-.1, .7, b + .3 * a)); me = mix(me, hexa('#3b3840'), ss(-.05, -.5, b)); me = mix(me, hexa('#b9b5c0'), ss(-.55, -.9, b)); put((.875, .625, 1, .75), blur(me, (1, 1, 0)))
out = sys.argv[1] if len(sys.argv) > 1 else 'doll.png'; Image.fromarray((np.clip(sheet, 0, 1) * 255 + .5).astype(np.uint8)).save(out)
