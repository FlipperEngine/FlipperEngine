"""Renders the black-and-white eye used by the injector and the loading screen.

usage: python3 render.py <out dir> [--test] [--missing] [--angry]
--angry draws the same eye with a lowered brow, on black.
Writes ball.png (white of the eye), iris.png (the black lens), gloss.png and lids-NN.png (closed to terrified), all grey with alpha.
"""
import sys, os
import numpy as np
from concurrent.futures import ProcessPoolExecutor
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter as blur, map_coordinates

W, H, SS = 960, 640, 2
FRAMES = 30
ANGRY = '--angry' in sys.argv
CX, CY, R = 0.0, 0.02, 0.62          # eyeball centre and radius; x runs -1.5..1.5, y -1..1 down

def grid(w=W, h=H, ss=SS):
    y, x = np.mgrid[0:h * ss, 0:w * ss].astype(np.float32)
    return (x + .5) / (h * ss) * 2 - w / h, (y + .5) / (h * ss) * 2 - 1

def noise(shape, scale, seed, octaves=4):
    rng = np.random.default_rng(seed); out = np.zeros(shape, np.float32); amp = 1
    for _ in range(octaves):
        gh, gw = int(shape[0] / scale) + 3, int(shape[1] / scale) + 3
        g = rng.standard_normal((gh, gw)).astype(np.float32)
        yy, xx = np.mgrid[0:shape[0], 0:shape[1]].astype(np.float32) / scale
        out += amp * map_coordinates(g, [yy, xx], order=3, mode='reflect'); amp *= .5; scale = max(1.2, scale / 2)
    return out / 1.6

def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)

def lerp(a, b, t): return a + (b - a) * t

# --- lid geometry, t: 0 closed, 0.62 awake, 1 terrified
XI, XO = -.98, .90                   # inner and outer corner
def lid_curves(x, t):
    u = np.clip((x - XI) / (XO - XI), 0, 1)
    corner = lerp(.17, .02, u) + .03 * t * (1 - u)
    up = np.power(np.clip(np.sin(np.pi * np.power(u, .86)), 0, 1), .72)
    lo = np.power(np.clip(np.sin(np.pi * np.power(u, 1.14)), 0, 1), .80)
    seam = .20
    if ANGRY:                                   # the upper lid is pulled down towards the nose, the lower one is tense and high
        up = np.power(np.clip(np.sin(np.pi * np.power(u, 1.75)), 0, 1), .92); lo = np.power(np.clip(np.sin(np.pi * np.power(u, 1.02)), 0, 1), .90)
        corner = corner + .06 * t * (1 - u) ** 2
        top = corner - up * lerp(-seam, .47, t) + .05 * t * np.sin(np.pi * u) * (1 - u); bottom = corner + lo * lerp(seam + .004, .36, t ** 1.3)
        return top, np.maximum(bottom, top + .001), u
    top = corner - up * lerp(-seam, .56, t)
    bottom = corner + lo * lerp(seam + .004, .47, t ** 1.3)
    # skin beyond the corners simply meets
    return top, np.maximum(bottom, top + .001), u

def skin(t):
    X, Y = grid(); shape = X.shape; px = H * SS / 2
    top, bot, u = lid_curves(X, t)
    inside = (X > XI) & (X < XO)
    du, dl = top - Y, Y - bot                       # distance above the upper / below the lower margin
    d = np.where(Y < (top + bot) / 2, du, dl)
    outx = np.maximum(XI - X, X - XO); d = np.where(outx > 0, np.hypot(np.maximum(outx, 0), d) , d)
    upper = Y < (top + bot) / 2
    # broad form: ball pushing the lids, brow bone, socket, cheek
    r2 = ((X - CX) / 1.02) ** 2 + ((Y - CY) / .80) ** 2
    h = .50 * np.exp(-r2 * .80) + .05 * np.exp(-r2 ** 2 * 1.4)
    h += .34 * np.exp(-((Y + 1.12 - .10 * X) / .34) ** 2) * (1 - .25 * smooth(.3, 1.4, X))
    h += .18 * np.exp(-((Y - 1.15) / .42) ** 2)
    h += .42 * np.exp(-((X + 1.72) / .42) ** 2)     # bridge of the nose
    # lid fold: a sharp crease that climbs and tightens as the eye opens
    fold = top - lerp(.40, .13, t) * np.power(np.clip(np.sin(np.pi * np.clip(u * .96 + .02, 0, 1)), 0, 1), .45) - .02
    f = Y - fold; inx = smooth(XI - .06, XI + .34, X) * (1 - smooth(XO - .30, XO - .01, X))
    depth = lerp(.028, .085, t) * inx
    h -= depth * np.exp(-(f / lerp(.022, .017, t)) ** 2)
    h += depth * .75 * np.exp(-((f + .06) / .055) ** 2) + depth * .30 * np.exp(-((f - .05) / .05) ** 2)
    h -= .4 * depth * np.exp(-((f + .15 + .03 * X) / .02) ** 2) * smooth(.45, 1, t)
    # lower lid: bag and tension creases
    for off, a, w in ((.115, .020, .018), (.20, .026, .03), (.31, .020, .045)):
        g = Y - bot - off * (1 + .25 * (1 - u)); h -= a * inx * np.exp(-(g / w) ** 2) * (.7 + .6 * t)
        h += a * .5 * inx * np.exp(-((g + w * 2.2) / (w * 1.6)) ** 2)
    # crow's feet
    for k, ang in enumerate((-.42, -.12, .20, .48)):
        dx, dy = X - XO - .03, Y - .05; al = dx * np.cos(ang) + dy * np.sin(ang); ac = -dx * np.sin(ang) + dy * np.cos(ang) + .05 * al * al
        h -= (.0035 + .0065 * t) * np.exp(-(ac / .017) ** 2) * smooth(.02, .12, al) * (1 - smooth(.22, .52, al))
    if ANGRY:
        # the brow is pressed onto the lid and folds the skin above the nose
        line = brow_line(X); h += .30 * np.exp(-((Y - line) / .17) ** 2) * smooth(-1.35, -.9, X) - .13 * np.exp(-((Y - line - .20) / .045) ** 2) * smooth(-1.2, -.8, X) * (1 - smooth(.3, 1.0, X))
        for off, a, w in ((0, .055, .026), (.115, .040, .022), (.21, .022, .02)):
            c0 = -1.13 - off * .75 + .22 * (Y + .55) + .10 * (Y + .55) ** 2; h -= a * np.exp(-((X - c0) / w) ** 2) * np.exp(-((Y + .62) / .26) ** 2); h += a * .6 * np.exp(-((X - c0 - .05) / .04) ** 2) * np.exp(-((Y + .62) / .26) ** 2)
        for k in range(3):                      # creases running up from the inner corner
            g = Y - (.10 - .16 * k) + (.55 + .16 * k) * (X + 1.0); h -= .014 * np.exp(-(g / .016) ** 2) * smooth(-1.32, -1.2, X) * (1 - smooth(-1.05, -.98, X))
    # rounded margin, fading out where the lids meet
    ends = smooth(0, .07, u) * (1 - smooth(.95, 1, u))
    h -= .11 * ends * np.exp(-np.clip(d, 0, None) / .020)
    # micro relief: pores, fine wrinkles running with the lids
    flow = np.stack([Y * 1.0 + .35 * (X - CX) ** 2 * np.sign(Y - .1)], 0)[0]
    s1 = noise(shape, 5 * SS, 3, 3); s2 = noise(shape, 26 * SS, 4, 3)
    wr = np.sin((flow + .018 * s2) * 150 + s2 * 2.2) * np.exp(-np.clip(d, 0, None) / .30)
    h += .00042 * s1 + .00055 * wr + .0022 * s2
    pores = noise(shape, 3.2 * SS, 9, 2); h -= .0009 * np.clip(pores - .55, 0, None) * smooth(.12, .5, d)
    gy, gx = np.gradient(h, 1 / px)
    n = np.stack([-gx, -gy, np.ones_like(h)], -1); n /= np.linalg.norm(n, axis=-1, keepdims=True)
    def light(v, w=0):
        v = np.array(v, np.float32); v /= np.linalg.norm(v); return np.clip((n @ v + w) / (1 + w), 0, None), v
    key, L = light((-.48, -.72, .62), .18); rim, _ = light((.95, -.05, .35), 0); fill, _ = light((.1, .9, .6), .3)
    hv = L + np.array([0, 0, 1]); hv /= np.linalg.norm(hv); ndh = np.clip(n @ hv.astype(np.float32), 0, 1)
    sheen = ndh ** 18 * (.85 + .30 * np.clip(s1, -1, 1))
    ao = np.clip(1 + (h - blur(h, 14 * SS)) * 9, .25, 1.25) * np.clip(1 + (h - blur(h, 46 * SS)) * 2.6, .35, 1.2)
    alb = 1.10 + .020 * s2 + .012 * s1
    # eye shadow: heavy between the lashes and the fold, thin smoke above it and below the eye
    lidzone = smooth(-.012, .015, f) * upper * smooth(XI - .10, XI + .10, X) * (1 - smooth(XO - .02, XO + .20, X))
    smoke = np.exp(-np.clip(-f, 0, None) / lerp(.06, .085, t)) * (Y < fold) * smooth(XI - .20, XI + .30, X) * (1 - smooth(XO - .10, XO + .30, X))
    under = np.exp(-np.clip(-dl, 0, None) / .060) * (~upper) * smooth(XI - .05, XI + .25, X) * (1 - smooth(XO, XO + .16, X))
    outer = smooth(-.5, .8, X)
    glit = .45 * noise(shape, 3.4 * SS, 41, 2)
    shade = np.clip(.95 * lidzone * (.80 + .20 * outer) + .80 * smoke * (.30 + .70 * outer) + .84 * under * (.6 + .4 * outer), 0, .97)
    shade = np.clip(shade * (1 + .10 * glit * (1.5 - outer)), 0, .985)
    alb *= 1 - shade
    alb *= 1 - .22 * ends * np.exp(-np.clip(d, 0, None) / .05)
    c = alb * (.62 * key + .34 * fill + .16 * rim ** 2 + .16) * (.25 + .75 * ao) + .08 * sheen * ao
    # powder: a satin sheen across the ball of the lid and few, bright specks instead of an even grain
    satin = lidzone * np.exp(-((f - .5 * (top - fold)) / (.32 * np.abs(top - fold) + .02)) ** 2) * smooth(.12, .5, u) * (1 - smooth(.62, .95, u))
    c += .16 * satin * (.5 + key)
    sparkle = np.clip(noise(shape, 1.7 * SS, 43, 1) - 1.32, 0, None) * (lidzone + .35 * smoke + .25 * under)
    c += 1.7 * sparkle * (.35 + key)
    c = 1 - np.exp(-c * (1.9 if ANGRY else 2.75))
    # wet rim of the lower lid
    wet = np.exp(-((dl - .012) / .010) ** 2) * (~upper) * inside * smooth(.05, .3, t)
    c += wet * (.10 + .30 * np.clip(noise(shape, 16 * SS, 21, 2) + .2, 0, 1))
    # vignette to pure black
    if ANGRY:
        v = np.hypot((X + .12) / 1.46, (Y + .16) / 1.0) + .012 * s2; c = np.clip(c, 0, 1) ** 1.25 * (1 - smooth(.42, .84, v)); fade = 1 - smooth(.90, 1.0, v)
    else:
        v = np.hypot((X + .02) / 1.46, (Y + .02) / .98) + .010 * s2; c = lerp(c, 1.0, smooth(.42, .84, v)); fade = 1 - smooth(.86, .99, v)
    aa = 1.5 / px
    a = np.where(outx > 0, 1, smooth(-aa, aa, d)); a = np.maximum(a, 0)
    # tear duct
    duct = np.exp(-(((X - XI - .055) / .075) ** 2 + ((Y - .165 - .02 * t) / .045) ** 2) * 1.2) * smooth(.08, .35, t)
    c = np.where(a < .99, c, c); dv = .34 * (1 + .5 * s1) * duct
    a2 = np.clip(a + duct * 1.3 * (1 - a), 0, 1); c = (c * a + (.12 + dv) * (a2 - a)) / np.maximum(a2, 1e-4)
    # shadow the lids drop on the eyeball
    sh = (1 - a2) * inside * (.92 * np.exp(-np.clip(-du, 0, None) / lerp(.05, .085, t)) + .45 * np.exp(-np.clip(-dl, 0, None) / .05)
        + .55 * np.exp(-np.clip(X - XI, 0, None) / .16) + .50 * np.exp(-np.clip(XO - X, 0, None) / .16))
    sh = np.clip(sh, 0, .96) * smooth(0, .035, u) * (1 - smooth(.975, 1, u))
    alpha = (a2 + (1 - a2) * sh) * fade; a2 = a2 * fade; col = np.clip(c, 0, 1) * a2 / np.maximum(alpha, 1e-4)
    return col, alpha

def lashes(t, col, alpha):
    S = 2; w, h = W * SS, H * SS; px = h / 2
    im = Image.new('L', (w, h), 0); dr = ImageDraw.Draw(im); hi = Image.new('L', (w, h), 0); dh = ImageDraw.Draw(hi)
    rng = np.random.default_rng(77)
    def hair(x0, y0, ang, ln, bend, width, light):
        n = 16; p = []; x, y, a = x0, y0, ang
        for i in range(n + 1):
            p.append(((x + W / H) * px, (y + 1) * px)); x += np.cos(a) * ln / n; y += np.sin(a) * ln / n; a += bend / n
        for i in range(n):
            k = 1 - i / n; r = width * k ** .75 * SS
            dr.line([p[i], p[i + 1]], fill=int(255 * min(1, .45 + r / SS)), width=max(1, int(round(r))))
            if light and 3 < i < 9: dh.line([p[i], p[i + 1]], fill=int(70 * light), width=1)
    k2 = float(smooth(.10, .5, t))
    for k in range(330):
        u = .05 + .95 * (k + rng.uniform(-.9, .9)) / 330; x = np.float32(lerp(XI, XO, min(u, 1))); top, bot, _ = lid_curves(np.array([x]), t)
        cl = round(u * 30) / 30; clump = (cl - u) * 9 * rng.uniform(.5, 1.2)
        openang = lerp(-2.35, .02, u ** 1.25) + clump + rng.normal(0, .07); closedang = lerp(2.15, .42, u ** 1.1) - clump * .8 + rng.normal(0, .06)
        mid = lerp(2.5, .30, u)
        ang = (1 - k2) ** 2 * closedang + 2 * k2 * (1 - k2) * (.5 * closedang + .5 * mid) + k2 ** 2 * openang if u < .5 else lerp(closedang, openang, k2)
        ln = (.12 + .24 * u ** 1.6 + .05 * np.sin(np.pi * u)) * rng.uniform(.50, 1.12)
        curl = lerp(-.45, -.85, u) * (1 if u > .38 else -1)
        hair(x + rng.normal(0, .004), top[0] + .006, ang, ln, curl * rng.uniform(.6, 1.3), rng.uniform(1.8, 4.0), rng.uniform(0, .8))
    for k in range(190):
        u = .10 + .90 * (k + rng.uniform(-.8, .8)) / 190; x = np.float32(lerp(XI, XO, min(u, 1))); _, bot, _ = lid_curves(np.array([x]), t)
        cl = round(u * 22) / 22; clump = (cl - u) * 8 * rng.uniform(.4, 1.2)
        hair(x, bot[0] + .022, lerp(2.0, .50, u) + clump + rng.normal(0, .10), rng.uniform(.06, .13) + .10 * u ** 2 * rng.uniform(.3, 1), (-.7 if u > .35 else .4) * rng.uniform(.5, 1.3), rng.uniform(1.1, 2.4), 0)
    m = np.asarray(im.filter(ImageFilter.GaussianBlur(.6)), np.float32) / 255; g = np.asarray(hi.filter(ImageFilter.GaussianBlur(.8)), np.float32) / 255
    soft = blur(m, 5 * SS) * .55
    al2 = np.maximum(alpha, 0); c = col * (1 - np.clip(np.roll(soft, 5 * SS, 0), 0, .45))
    a = m + al2 * (1 - m); c = (g * m + c * al2 * (1 - m)) / np.maximum(a, 1e-4)
    return c, a

def brow_line(x):
    """Height of the angry brow: low at the nose, climbing outwards, with a short drop at its tail."""
    u = np.clip((x + 1.16) / 2.36, 0, 1); return -.40 - .50 * np.power(u, .88) + .40 * np.clip(u - .72, 0, None) ** 1.2 * 2

def brow(col, alpha):
    w, h = W * SS, H * SS; px = h / 2; rng = np.random.default_rng(5); im = Image.new('L', (w, h), 0); dr = ImageDraw.Draw(im); hi = Image.new('L', (w, h), 0); dh = ImageDraw.Draw(hi)
    for k in range(2600):
        u = rng.beta(1.05, 1.35); x = lerp(-1.16, 1.20, u); th = .085 * (1 - .82 * u ** 1.4) * smooth(-.02, .10, u) + .008
        off = np.clip(rng.normal(0, .5), -1, 1); y = brow_line(x) + off * th
        a = lerp(-1.05, .05, min(1, u * 1.9)) + off * .42 + rng.normal(0, .12); ln = rng.uniform(.07, .15) * (1 - .35 * u); bend = rng.uniform(.2, .6)
        p = [((x + W / H + np.cos(a + bend * i / 7) * ln * i / 7) * px, (y + 1 + np.sin(a + bend * i / 7) * ln * i / 7) * px) for i in range(8)]
        for i in range(7): dr.line([p[i], p[i + 1]], fill=int(235 * (1 - i / 9)), width=max(1, int(round(1.7 * SS * (1 - i / 8)))))
        if k % 5 == 0: dh.line(p[1:5], fill=90, width=1)
    m = np.asarray(im.filter(ImageFilter.GaussianBlur(.6)), np.float32) / 255; g = np.asarray(hi.filter(ImageFilter.GaussianBlur(.7)), np.float32) / 255
    shade = blur(m, 9 * SS) * .55
    return np.clip(col * (1 - shade) * (1 - .97 * m) + .5 * g * np.clip(col * 1.6, 0, 1), 0, 1), alpha

def save(path, c, a=None):
    c = np.clip(c, 0, 1); im = Image.fromarray((c * 255).astype(np.uint8)).resize((W, H), Image.LANCZOS) if c.shape != (H, W) else Image.fromarray((c * 255).astype(np.uint8))
    if a is not None:
        am = Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8)).resize((W, H), Image.LANCZOS); im = Image.merge('LA', (im, am))
    im.save(path, optimize=True); return im

def lids(args):
    i, out = args; t = i / (FRAMES - 1); c, a = skin(t); c, a = brow(c, a) if ANGRY else (c, a); c, a = lashes(t, c, a)
    save(f'{out}/lids-{i:02d}.png', c[:, ::-1], a[:, ::-1]); return i

def ball(out):
    X, Y = grid(); shape = X.shape; dx, dy = X - CX, Y - CY; r = np.hypot(dx, dy) / .98
    z = np.sqrt(np.clip(1 - r * r, 0, None)); n = np.stack([dx / .98, dy / .98, z], -1)
    L = np.array([-.42, -.55, .72]); L = L / np.linalg.norm(L); d = np.clip(n @ L.astype(np.float32) + .25, 0, None) / 1.25
    s = noise(shape, 60 * SS, 31, 4); c = (.97 + .025 * s) * (.52 + .60 * d) * (.55 + .45 * smooth(0, .75, z))
    w, h = W * SS, H * SS; px = h / 2; rng = np.random.default_rng(12); im = Image.new('L', (w, h), 0); dr = ImageDraw.Draw(im)
    def vein(x, y, a, ln, wd, dep):
        n = int(ln / .012)
        for i in range(n):
            a += rng.normal(0, .30); a += .10 * np.sin(np.arctan2(-y + CY, -x + CX) - a)
            nx, ny = x + np.cos(a) * .012, y + np.sin(a) * .012
            if np.hypot(nx - CX, ny - CY) < .40: return
            k = 1 - i / n; dr.line([((x + W / H) * px, (y + 1) * px), ((nx + W / H) * px, (ny + 1) * px)], fill=int(190 * k * wd / 2.2 + 25), width=max(1, int(round(wd * k * SS * .7))))
            x, y = nx, ny
            if dep and rng.random() < .10: vein(x, y, a + rng.choice([-1, 1]) * rng.uniform(.4, .9), ln * k * .7, wd * .65, dep - 1)
    for _ in range(74):
        side = rng.choice([np.pi, 0]); an = side + rng.normal(0, .42); x, y = CX + np.cos(an) * .97, CY + np.sin(an) * .7
        vein(x, y, np.arctan2(CY - y, CX - x) + rng.normal(0, .3), rng.uniform(.25, .75), rng.uniform(.9, 2.3), 3)
    m = np.asarray(im, np.float32) / 255; m = np.maximum(blur(m, .8 * SS), .55 * blur(m, 3 * SS)); c *= 1 - .55 * np.clip(m, 0, 1)
    for wx, wy, wr in ((-.86, .10, .035), (-.80, .17, .022), (.80, .02, .028)): c = np.maximum(c, np.exp(-(((X - wx) / wr) ** 2 + ((Y - wy) / (wr * .6)) ** 2)))
    top, bot, _ = lid_curves(X, 1.0); m = .03                 # nothing outside the widest opening
    a = smooth(-m, 0, np.minimum(Y - top, bot - Y) + m) * (X > XI - .01) * (X < XO + .01)
    save(f'{out}/ball.png', c[:, ::-1], a[:, ::-1])

def iris(out, size=960):
    """The lens that fills the eye. White eye: black, with silver threads around the pupil. Angry eye: pale and burning, with a hard dark rim.
    Written twice: whole for the injector (iris.png), and as lens.png + pupil.png for the client, where the pupil opens and closes."""
    ss = 2; n = size * ss; y, x = (np.mgrid[0:n, 0:n].astype(np.float32) + .5) / n * 2 - 1; r = np.hypot(x, y); th = np.arctan2(y, x)
    rng = np.random.default_rng(1)
    def threads(count, wave, seed):
        g = np.random.default_rng(seed).standard_normal((16, count)).astype(np.float32); g = np.concatenate([g, g[:, :4]], 1)
        return map_coordinates(g, [np.clip(r * 15, 0, 15), ((th + wave * np.sin(r * 21 + th * 3)) / (2 * np.pi) % 1) * count], order=1, mode='nearest')
    fib = .6 * threads(420, .012, 1) + .4 * threads(150, .03, 2) + .35 * threads(900, .006, 3)
    edge = .245 + .018 * threads(90, .02, 7)                       # the frilled ring between the two zones of the iris
    if ANGRY:
        body = .60 + .20 * np.tanh(fib * .9); body *= .80 + .32 * smooth(edge - .02, edge + .03, r); body -= .22 * np.exp(-((r - edge) / .016) ** 2)
        body *= smooth(.70, .545, r); body = lerp(body, body ** 1.6, smooth(.35, .62, r)); body *= .66 + .40 * smooth(-.6, .6, y)
        col = np.clip(body, 0, 1) + .012; zone = .118
    else:
        ring = smooth(.17, .23, r) * (1 - smooth(.40, .60, r)); light = .35 + .65 * smooth(-.35, .45, y * .85 + x * .3)
        body = np.clip(.30 + .34 * np.tanh(fib * 1.1), 0, 1) ** 1.35 * ring; body *= 1 - .45 * np.exp(-((r - edge) / .012) ** 2); body += .16 * np.exp(-((r - edge - .016) / .010) ** 2) * ring
        col = .010 + .62 * body * light
        dust = np.clip(noise((n, n), 2.2 * ss, 17, 1) - 1.25, 0, None); col += .55 * dust * ring * light
        col += .16 * np.exp(-((r - .640) / .0035) ** 2) * (.30 + .70 * smooth(-.4, .5, y)); zone = .185
    col += (.10 if not ANGRY else .05) * smooth(.93, .99, r) * smooth(-.3, .8, y)
    a = 1 - smooth(.965, .998, r)
    pupil = 1 - smooth(zone - .014, zone + .006 + .010 * np.clip(fib, -1, 1), r)
    def put(name, c, al): Image.merge('LA', [Image.fromarray((np.clip(v, 0, 1) * 255).astype(np.uint8)).resize((size, size), Image.LANCZOS) for v in (c, al)]).save(f'{out}/{name}.png', optimize=True)
    put('lens', col, a); put('pupil', np.full_like(col, .004), pupil); put('iris', col * (1 - pupil) + .004 * pupil, a)

def gloss(out):
    """Light on the wet lens: a tall window high on one side that melts towards the middle, its echo low on the other, and one hard glint."""
    X, Y = grid(); e = .012
    lens = 1 - smooth(.725, .748, np.hypot(X, Y - .02)); lens *= 1 - .25 * (1 - smooth(.10, .20, np.hypot(X, Y - .02)))
    warp = X + .30 * (Y - .02) ** 2; bars = 1 - .50 * np.exp(-((warp + .42) / .011) ** 2)
    pane = smooth(-.66, -.61, warp) * (1 - smooth(-.30 - .10, -.30 + .10, warp + .24 * Y)) * smooth(-.62, -.50, Y + .12 * X) * (1 - smooth(-.10, .42, Y))
    a = (.30 if ANGRY else .50) * pane * bars * lens * (.55 + .45 * smooth(-.25, -.62, warp))
    curve = np.hypot(X + .05, Y + .10); a += .20 * np.exp(-((curve - .60) / .045) ** 2) * smooth(.05, .42, Y) * smooth(-.25, .30, X) * lens
    a += .85 * np.exp(-((((X + .235) / .034) ** 2 + ((Y + .185) / .030) ** 2) ** 2)) + .22 * np.exp(-(((X + .235) / .10) ** 2 + ((Y + .185) / .09) ** 2)) + .30 * np.exp(-(((X - .205) / .020) ** 2 + ((Y - .215) / .016) ** 2))
    save(f'{out}/gloss.png', np.ones_like(a), np.clip(a, 0, 1))

LENS = .755                          # lens radius, in half heights

def compose(out, i, look=(0, 0), back=255):
    def at(name): return Image.open(f'{out}/{name}.png').convert('RGBA')
    b = Image.new('RGBA', (W, H), (back, back, back, 255)); b.alpha_composite(at('ball')); s = int(H * LENS)
    b.alpha_composite(at('iris').resize((s, s), Image.LANCZOS), (int(W / 2 + look[0] * 46) - s // 2, int((CY + 1) * H / 2 + look[1] * 26) - s // 2))
    b.alpha_composite(at('gloss')); b.alpha_composite(at(f'lids-{i:02d}')); return b

if __name__ == '__main__':
    out = sys.argv[1]; os.makedirs(out, exist_ok=True); test = '--test' in sys.argv
    todo = [0, 9, 18, 29] if test else [i for i in range(FRAMES) if '--missing' not in sys.argv or not os.path.exists(f'{out}/lids-{i:02d}.png')]
    with ProcessPoolExecutor(4) as e:
        jobs = [e.submit(ball, out), e.submit(iris, out), e.submit(gloss, out)] + [e.submit(lids, (i, out)) for i in todo]
        for j in jobs: j.result()
    if test:
        sheet = Image.new('RGB', (W * 2, H * 2))
        for k, (i, look) in enumerate(((0, (0, 0)), (9, (0, 0)), (18, (.9, 0)), (29, (-.5, .3)))): sheet.paste(compose(out, i, look, 0 if ANGRY else 255).convert('RGB'), (k % 2 * W, k // 2 * H))
        sheet.save(f'{out}/sheet.png')
