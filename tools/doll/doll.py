"""The doll. Units are the game's sixteenths of a block, y up from the ground, z to the front, x to her left."""
import numpy as np
from kit import *

FACE, HAIR, CLOTH, FRILL = (0, 0, .5, .5), (.5, 0, 1, .5), (0, .5, .25, .75), (.25, .5, .5, .75)
SOCK, SKIN, RIBBON, GLOSS, METAL = (.5, .5, .75, .75), (.75, .5, .875, .625), (.875, .5, 1, .625), (.75, .625, .875, .75), (.875, .625, 1, .75)
LID, SKIRT = (0, .75, .25, .875), (.25, .75, .75, 1)
inset = lambda r, k=2 / 1024: (r[0] + k, r[1] + k, r[2] - k, r[3] - k)
FACE, HAIR, CLOTH, FRILL, SOCK, SKIN, RIBBON, GLOSS, METAL, LID, SKIRT = map(inset, (FACE, HAIR, CLOTH, FRILL, SOCK, SKIN, RIBBON, GLOSS, METAL, LID, SKIRT))

HIPS, CHEST, HEAD = 0, 1, 2
ARM, FORE, HAND = {1: 3, -1: 6}, {1: 4, -1: 7}, {1: 5, -1: 8}
THIGH, SHIN, FOOT = {1: 9, -1: 12}, {1: 10, -1: 13}, {1: 11, -1: 14}
FLARE, BACK, FRONT, TIE = 15, 23, 35, 39
PIVOT = np.zeros((43, 3)); PARENT = np.zeros(43, int) - 1
JOINTS = {HIPS: (0, 16.4, 0, -1), CHEST: (0, 17.9, 0, HIPS), HEAD: (0, 23.9, -.2, CHEST)}
for s in (1, -1):
    JOINTS |= {ARM[s]: (s * 2.55, 21.7, -.1, CHEST), FORE[s]: (s * 2.75, 17.8, -.1, ARM[s]), HAND[s]: (s * 2.85, 14.5, .0, FORE[s])}
    JOINTS |= {THIGH[s]: (s * 1.12, 15.2, 0, HIPS), SHIN[s]: (s * 1.08, 8.7, .05, THIGH[s]), FOOT[s]: (s * 1.05, 2.9, -.35, SHIN[s])}
for k in range(8): JOINTS[FLARE + k] = (1.5 * np.sin(k * TAU / 8), 17.3, 1.25 * np.cos(k * TAU / 8), HIPS)
BACKY = (25.6, 21.8, 18.2, 15.0)
for c, x in enumerate((2.3, 0, -2.3)):
    for j, y in enumerate(BACKY): JOINTS[BACK + c * 4 + j] = (x, y, -2.1 if c == 1 else -1.5, HEAD if j == 0 else BACK + c * 4 + j - 1)
for c, s in enumerate((1, -1)):
    JOINTS |= {FRONT + c * 2: (s * 2.5, 26.0, 1.3, HEAD), FRONT + c * 2 + 1: (s * 2.1, 22.4, 1.7, FRONT + c * 2)}
    JOINTS |= {TIE + c * 2: (s * 3.15, 27.6, -.1, HEAD), TIE + c * 2 + 1: (s * 3.5, 24.6, -.3, TIE + c * 2)}
for k, (x, y, z, p) in JOINTS.items(): PIVOT[k] = (x, y, z); PARENT[k] = p

only = lambda b: (lambda P: [(b, 1.0)])


def by_height(low, high, y0, y1): return lambda P: [(high, smooth(y0, y1, P[:, 1])), (low, 1 - smooth(y0, y1, P[:, 1]))]


m = Model()

# Her body: how wide it is, how far it comes to the front and to the back, at each height ------------------------------------------------------
wide = curve({15.4: 1.9, 16.4: 1.72, 17.4: 1.48, 18.3: 1.52, 19.4: 1.8, 20.4: 2.02, 21.3: 2.08, 22.0: 1.98, 22.45: 1.66, 22.8: 1.1, 23.15: .74, 23.7: .62, 25.2: .6})
front = curve({15.4: 1.35, 16.4: 1.28, 17.4: 1.16, 18.3: 1.24, 19.3: 1.5, 20.1: 1.62, 20.9: 1.5, 21.7: 1.18, 22.3: .9, 22.8: .66, 23.2: .54, 23.7: .5, 25.2: .5})
back = curve({15.4: 1.5, 16.4: 1.4, 17.4: 1.1, 18.3: 1.12, 19.4: 1.25, 20.6: 1.32, 21.6: 1.2, 22.3: .98, 22.8: .78, 23.2: .68, 23.7: .66, 25.2: .66})


def skin(a, y, off=0.0):
    a, y = np.broadcast_arrays(np.asarray(a, float), np.asarray(y, float)); c, s = np.cos(a), np.sin(a)
    sq = lambda v: np.sign(v) * np.abs(v) ** .9
    return np.stack([(wide(y) + off) * sq(s), y, np.where(c > 0, front(y) + off, back(y) + off) * sq(c)], -1)


spine = lambda P: [(HIPS, 1 - smooth(16.9, 18.7, P[:, 1])), (CHEST, smooth(16.9, 18.7, P[:, 1]) * (1 - smooth(23.0, 24.4, P[:, 1]))), (HEAD, smooth(23.0, 24.4, P[:, 1]))]
y = np.r_[np.linspace(25.0, 23.2, 5), np.linspace(22.9, 20.2, 9)]; a = np.linspace(-np.pi, np.pi, 21)
m.sheet('neck', skin(a[None], y[:, None]), SKIN, ((a / TAU + .5)[None], ((25 - y) / 5)[:, None]), spine, closed=True, around=(0, 21, 0))

# The dress: a ring up to the neckline, the part around the back above it, and the straps over the shoulders ------------------------------------
NECK, NAPE, OFF, HALF = 20.95, 22.05, .07, 1.36
seam = lambda y: np.arcsin(np.clip(HALF / (wide(y) + OFF), 0, .985)) * 1.0
a = np.linspace(-np.pi, np.pi, 29); y = np.linspace(17.35, NECK, 11); m.sheet('bodice', skin(a[None], y[:, None], OFF), CLOTH, ((a / TAU * 2 % 1.0001 * 0 + np.abs(a) / np.pi)[None], ((NECK - y) / 6)[:, None]), spine, closed=True, around=(0, 19, 0))
y = np.linspace(NECK, NAPE, 5); k = np.linspace(0, 1, 21); A = np.stack([seam(t) + (TAU - 2 * seam(t)) * k for t in y])
m.sheet('bodice', skin(A, y[:, None], OFF), CLOTH, (np.abs(k * 2 - 1)[None], ((23 - y) / 6)[:, None]), spine, around=(0, 21, 0))
y = np.linspace(NAPE, 22.70, 5); k = np.linspace(0, 1, 9)
for s in (1, -1):
    A = np.stack([s * (seam(t) + (np.pi - 2 * seam(t)) * k) for t in y]); m.sheet('strap', skin(A, y[:, None], OFF), CLOTH, (k[None], ((23 - y) / 6)[:, None]), spine, around=(0, 21, 0))

out = lambda P: unit(P * np.array([1, 0, 1.0]) + [0, 1e-6, 0])
# The frill around the neckline
x = np.linspace(-1, 1, 15); aa = x * seam(NECK); E = skin(aa, np.full(15, NECK), OFF + .02)
m.ruffle('neckline', E, out(E), (0, 1, 0), .34, FRILL, spine, 13, amp=.085, rows=2, repeat=4)
m.ruffle('neckline', E, out(E), (0, -1, 0), .22, FRILL, spine, 13, amp=.07, rows=1, repeat=4, stand=.06)
for s in (1, -1):
    yy = np.r_[np.linspace(NECK, 22.42, 8)]; F = skin(s * seam(yy), yy, OFF + .02); G = skin(s * (np.pi - seam(yy)), yy, OFF + .02)[::-1]; top = (F[-1] + G[0]) / 2 + [0, .16, 0]
    path = np.concatenate([F, top[None], G[:5]]); o = unit(path - [s * 1.2, 20.6, 0]); inward = np.tile([-s * .75, .35, 0], (len(path), 1)) + o * .35
    m.ruffle('neckline', path, o, inward, .32, FRILL, spine, 13, amp=.08, rows=2, repeat=4); m.ruffle('neckline', path, o, -inward * [1, -.2, 1] + o * .2, .2, FRILL, spine, 13, amp=.06, rows=1, repeat=4)
k = np.linspace(0, 1, 13); aa = np.pi - seam(NAPE) + 2 * seam(NAPE) * k; E = skin(aa, np.full(13, NAPE), OFF + .02); m.ruffle('neckline', E, out(E), (0, 1, 0), .26, FRILL, spine, 11, amp=.07, rows=1, repeat=4)
# The choker: a band with a frill on both sides
aa = np.linspace(0, TAU, 25); cy = 23.62; tilt = lambda y: skin(aa, np.full(25, y), .05) + np.stack([0 * aa, .12 * -np.cos(aa), 0 * aa], 1)
neck = lambda P: [(CHEST, .6), (HEAD, .4)]
m.sheet('choker', np.stack([tilt(cy + .12), tilt(cy - .12)]), CLOTH, ((aa / TAU)[None], np.array([[.1], [.2]])), neck, closed=True, around=(0, cy, 0))
E = tilt(cy + .1); m.ruffle('choker', E, out(E), (0, 1, 0), .24, FRILL, neck, 17, amp=.09, rows=2, stand=.12, repeat=5); E = tilt(cy - .1); m.ruffle('choker', E, out(E), (0, -1, 0), .26, FRILL, neck, 17, amp=.1, rows=2, stand=.16, repeat=5)

# The lacing down the front --------------------------------------------------------------------------------------------------------------------
flat = lambda x, y, off: np.stack([np.asarray(x, float) + 0 * y, y + 0. * x, (front(y) + off) * np.sqrt(np.clip(1 - (x / (wide(y) + off)) ** 2, .05, 1))], -1)
half = curve({17.4: .4, 18.9: .5, 19.6: .58, 20.7: .55}); ys = np.linspace(20.72, 17.55, 20)
for s in (1, -1):
    for w, e, h in ((.3, 1, 0), (.17, -1, .03)):
        E = flat(s * half(ys), ys, OFF + .02 + h); m.ruffle('laceedge', E, (0, 0, 1), (e * s, 0, 0), w, FRILL, spine, 17, amp=.08, rows=2 if e > 0 else 1, repeat=5, stand=.05)
    E = flat(s * half(ys) * .42, ys, OFF + .06); m.ribbon('cord', E[::2], (1, 0, 0), .09, RIBBON, spine)
rung = np.linspace(20.45, 17.85, 11)
for j in range(10):
    for s in (1, -1):
        t = np.linspace(0, 1, 4); yy = rung[j] + (rung[j + 1] - rung[j]) * t; xx = s * (half(yy) - .06) * (1 - 2 * t); m.ribbon('lace', flat(xx, yy, OFF + .05 + .02 * (s > 0)), (0, 1, 0), .075, RIBBON, spine)


def bow(at, size, bones, normal=(0, 0, 1), right=(1, 0, 0), tails=1.0, drop=.55, width=.24, spread=.5, name='bow', loop=1.0):
    n = unit(np.asarray(normal, float)); r = unit(np.asarray(right, float) - n * np.dot(n, right)); u = np.cross(n, r); at = np.asarray(at, float)
    for s in (1, -1):
        t = np.linspace(0, 1, 9); fat = np.sin(np.pi * t); x = s * size * loop * np.sin(np.pi * t) ** .8; z = .10 * size + size * .30 * np.sin(TAU * t) * .9; yy = size * (.22 * np.sin(np.pi * t))
        p = at + x[:, None] * r + yy[:, None] * u + z[:, None] * n; m.ribbon(name, p, u + s * .15 * r, width * size * (.35 + .95 * fat), RIBBON, bones)
        t = np.linspace(0, 1, 5); p = at + (s * size * spread * (t ** .8) + 0 * t)[:, None] * r - (size * drop * 1.7 * tails * t)[:, None] * u + (.1 * size + .10 * size * np.sin(np.pi * t))[:, None] * n
        m.ribbon(name, p, r + s * .25 * u, width * size * (.55 + .7 * t), RIBBON, bones)
    m.ball(name, at + n * .12 * size, (.17 * size, .17 * size, .14 * size), RIBBON, bones, rows=4, sides=6)


for yy, sz in ((20.62, .82), (18.98, .74), (17.5, .74)): bow(flat(np.float64(0), np.float64(yy), OFF + .1), sz, spine, tails=.8 if yy > 18 else .95)

# The skirt: three tiers in deep folds, then a closed layer below them --------------------------------------------------------------------------


def flare(P):
    a = np.arctan2(P[:, 0], P[:, 2]) % TAU / (TAU / 8); lo = np.floor(a).astype(int) % 8; f = a - np.floor(a); f = f * f * (3 - 2 * f); g = smooth(17.4, 15.4, P[:, 1])
    return [(HIPS, 1 - g), (FLARE + lo, g * (1 - f)), (FLARE + (lo + 1) % 8, g * f)]


def tier(name, y0, r0, y1, r1, folds, deep, lift, rows, phase, both=True, per=6, belly=.0):
    n = folds * per + 1; a = np.linspace(0, TAU, n); t = np.linspace(0, 1, rows + 1); P, V = [], []
    for v in t:
        g = v ** 1.15; ph = folds * a + phase + .55 * np.sin(2 * a + phase * 2) + .35 * np.sin(3 * a + phase); wave = np.cos(ph)
        rad = r0 + (r1 - r0) * (v ** .82 + belly * np.sin(np.pi * v)) + deep * g * wave; yy = y0 + (y1 - y0) * v ** 1.12 + lift * g * (wave * .6 + .4 * np.cos(ph * 1.0 + .9))
        oval = 1.0 - .2 * (1 - v); turn = a + .05 * g * np.sin(ph) * 6 / folds
        P.append(np.stack([rad * np.sin(turn), yy, rad * oval * np.cos(turn)], -1)); V.append(v)
    m.sheet(name, np.array(P), SKIRT, ((a / TAU * 2)[None] % 1.0001 if False else (np.abs((a / TAU * 4) % 2 - 1))[None], np.array(V)[:, None]), flare, closed=True, both=both, around=(0, 14, 0))
    return np.array(P)


T1 = tier('skirt', 17.5, 1.52, 14.0, 4.35, 12, .42, .32, 7, .4, belly=.03)
T2 = tier('skirt', 15.6, 3.0, 13.0, 4.95, 14, .40, .28, 3, 1.7)
T3 = tier('skirt', 14.6, 3.7, 12.15, 5.2, 16, .36, .24, 3, 3.1)
aa = np.linspace(0, TAU, 33); E = skin(aa, np.full(33, 17.5), OFF + .03); m.sheet('waist', np.stack([E + [0, .1, 0], E - [0, .1, 0]]), CLOTH, ((aa / TAU)[None], np.array([[.3], [.36]])), spine, closed=True, around=(0, 17.5, 0))

m.leg = {}
for s in (1, -1):
    # Legs. The closed layer below the skirt, the skin, the stockings with their frills
    cx = curve({2.5: s * 1.05, 8.7: s * 1.08, 12: s * 1.12, 15.6: s * 1.0}); cz = curve({2.5: -.36, 4.5: -.32, 6.4: -.26, 8.7: .10, 11: .04, 15.6: 0})
    rad = curve({2.4: .46, 3.2: .42, 4.5: .52, 5.6: .70, 6.6: .82, 7.5: .77, 8.6: .69, 9.6: .78, 11.4: .98, 13: 1.1, 15.6: 1.12})
    legs = lambda P, s=s: [(HIPS, smooth(14.4, 16.0, P[:, 1])), (THIGH[s], (1 - smooth(14.4, 16.0, P[:, 1])) * smooth(7.9, 9.5, P[:, 1])), (SHIN[s], (1 - smooth(7.9, 9.5, P[:, 1])) * smooth(2.5, 3.3, P[:, 1])), (FOOT[s], 1 - smooth(2.5, 3.3, P[:, 1]))]
    a = np.linspace(0, TAU, 17)
    def leg(ys, off, s=s): ys = np.asarray(ys, float); r = rad(ys) + off; return np.stack([cx(ys)[:, None] + r[:, None] * np.sin(a), np.repeat(ys[:, None], 17, 1), cz(ys)[:, None] + r[:, None] * np.cos(a) * 1.02], -1)
    ys = np.linspace(14.3, 11.2, 6); m.sheet('leg', leg(ys, 0), SKIN, ((a / TAU)[None], ((25 - ys) / 25)[:, None]), legs, closed=True, around=(s * 1.1, 12, 0))
    ys = np.linspace(16.2, 12.75, 6); P = leg(ys, .16); P[:2, :, 0] = np.where(P[:2, :, 0] * s < .02, .0, P[:2, :, 0]); m.sheet('under', P, CLOTH, ((a / TAU)[None], ((17 - ys) / 6)[:, None]), legs, closed=True, around=(s * 1.1, 14, 0), tint=(.86, .84, .88))
    E = leg([12.8], .15)[0]; m.ruffle('under', E, out(E - [s * 1.12, 0, 0]), (0, -1, 0), .36, FRILL, legs, 12, amp=.09, rows=1, repeat=4, stand=.1, tint=(.86, .84, .88))
    ys = np.r_[11.5, 11.0, np.linspace(10.4, 3.3, 13), 2.9, 2.5]; m.sheet('sock', leg(ys, .035), SOCK, ((a / TAU)[None], ((11.5 - ys) / 9.2)[:, None]), legs, closed=True, around=(s * 1.1, 7, 0))
    for yy, d, w in ((11.42, 1, .24), (11.42, -1, .26), (11.2, -1, .24)): E = leg([yy], .06)[0]; m.ruffle('sockfrill', E, out(E - [s * 1.12, 0, 0]), (0, d, 0), w, FRILL, legs, 14, amp=.06, rows=1, repeat=5, stand=.07)

    # The shoe: platform, heel, upper with its opening, strap and buckle
    foot = only(FOOT[s]); X = s * 1.05; bend = curve({-1.05: 1.72, -.5: 1.62, .1: 1.15, .65: .8, 1.2: .74, 1.95: .8})
    w = curve({-1.1: .30, -.9: .47, -.4: .5, .2: .55, .8: .7, 1.25: .7, 1.6: .56, 1.85: .33, 1.96: .1}); zz = np.r_[-1.1, -1.0, -.8, -.4, 0, .4, .8, 1.15, 1.45, 1.7, 1.86, 1.96]
    h = curve({-1.1: .85, -.8: .95, -.4: .8, .2: .72, .7: .72, 1.15: .72, 1.6: .56, 1.85: .32, 1.96: .1}); openness = curve({-1.1: 2.6, -.8: 2.35, -.4: 1.75, 0: 1.55, .45: 1.62, .8: 2.05, 1.02: 2.9, 1.15: np.pi, 1.96: np.pi})
    k = np.linspace(-1, 1, 15); P = []
    for z in zz:
        q = k * min(openness(z), np.pi); sx, cy_ = np.sin(q), -np.cos(q); hh = h(z); P.append(np.stack([X + w(z) * np.sign(sx) * np.abs(sx) ** .75, bend(z) + hh * .5 + hh * .62 * np.sign(cy_) * np.abs(cy_) ** .85, np.full(15, z) + (.0 if z < 1 else 0)], -1))
    P = np.array(P); P[0, :, 2] += .05; m.sheet('shoe', P, GLOSS, (k[None] * .5 + .5, ((zz + 1.1) / 3.1)[:, None]), foot, around=(X, 1.5, .3), both=False)
    m.sheet('shoe', (P - [X, 1.6, .4]) * .97 + [X, 1.6, .4], GLOSS, (0 * k[None] + .5, 0 * zz[:, None] + .02), foot, tint=(.5, .5, .5), normals=np.tile([0, 1., 0], P.shape[:2] + (1,)))
    t = np.linspace(0, TAU, 21)  # the platform's outline
    ring = lambda grow, z0=-.15: np.stack([X + (w(np.clip(.92 + 1.06 * np.cos(t), -1.0, 1.9)) + grow) * np.sign(np.sin(t)) * np.minimum(1, np.abs(np.sin(t)) * 3.2) ** .8, 0 * t, .9 + (1.06 + grow) * np.cos(t)], 1)
    rows = [(0.0, -.03), (.06, .0), (.62, .03), (.74, .055), (.82, .03)]; P = np.array([ring(g) + np.stack([0 * t, np.full(21, yy) + (np.clip(bend(np.clip(ring(g)[:, 2], -.5, 2)) - .8, 0, 1) if yy > .1 else 0) * (1.0 if yy > .3 else 0), 0 * t], 1) for yy, g in rows])
    m.sheet('sole', P, GLOSS, ((t / TAU)[None], np.linspace(0, 1, 5)[:, None]), foot, closed=True, around=(X, .4, .9), tint=(.8, .8, .8))
    c = P[0].mean(0); m.sheet('sole', np.stack([np.repeat(c[None], 21, 0), P[0]]), GLOSS, ((t / TAU)[None], np.array([[0], [1]])), foot, closed=True, normals=np.tile([0, -1., 0], (2, 21, 1)), tint=(.4, .4, .4))
    t = np.linspace(0, TAU, 17); sq = lambda v, e: np.sign(v) * np.abs(v) ** e
    P = np.array([np.stack([X + (.47 + g) * sq(np.sin(t), .55), np.full(17, yy) - (np.cos(t) * .16 if yy > 1 else 0), -.68 + (.46 + g) * sq(np.cos(t), .5) - sh], 1) for yy, g, sh in ((0, -.02, -.06), (.08, 0, -.06), (.9, .0, -.02), (1.62, .04, .02), (1.8, .03, .02))])
    m.sheet('heel', P, GLOSS, ((t / TAU)[None], np.linspace(0, 1, 5)[:, None]), foot, closed=True, around=(X, .9, -.68), tint=(.86, .86, .86)); m.sheet('heel', np.stack([np.repeat(P[0].mean(0)[None], 17, 0), P[0]]), GLOSS, ((t / TAU)[None], np.array([[0], [1]])), foot, closed=True, normals=np.tile([0, -1., 0], (2, 17, 1)), tint=(.4, .4, .4))
    # The foot in the stocking, seen through the opening
    zz = np.linspace(-.85, 1.02, 7); t = np.linspace(0, TAU, 11); P = np.array([np.stack([X + (w(z) - .10 - .06 * (z > .7)) * np.sin(t), bend(z) + .55 - .10 * (z > .9) + (.30 if z > .5 else .5) * np.cos(t) + .15 * smooth(.6, -.4, z), np.full(11, z)], 1) for z in zz]); m.sheet('sock', P, SOCK, ((t / TAU)[None], (.9 + .1 * np.linspace(0, 1, 7))[:, None]), foot, closed=True, around=(X, 1.6, .2))
    # The strap goes over the front of the ankle
    t = np.linspace(-1.75, 1.75, 11); E = np.stack([X + .56 * np.sin(t), 2.34 - .28 * (1 - np.cos(t)) + .12, -.30 + .86 * np.cos(t)], 1); E[:, 1] += -.22 * np.abs(t) / 1.75; n = unit((E - [X, 0, -.3]) * [1, 0, 1.0]) + [0, .35, 0]
    m.sheet('shoestrap', np.stack([E + [0, .13, -.03], E + unit(n) * .05 + [0, .1, 0], E + unit(n) * .05 - [0, .1, 0], E - [0, .13, -.03]]), GLOSS, ((t / 3.5 + .5)[None], np.linspace(0, 1, 4)[:, None]), foot, around=(X, 2.2, -.3))
    j = 8 if s > 0 else 2; c, nn = E[j] + unit(n[j]) * .09, unit(n[j]); r = unit(np.cross([0, 1., 0], nn)); u = np.cross(nn, r); t = np.linspace(0, TAU, 5) + TAU / 8; path = c + np.cos(t)[:, None] * r * .24 + np.sin(t)[:, None] * u * .25
    for q in range(4): m.tube('buckle', np.stack([path[q], path[q + 1]]), .035, METAL, foot, sides=4, up=nn)
    m.tube('buckle', np.stack([c - r * .16, c + r * .16]), .025, METAL, foot, sides=4, up=nn)

    # Arms: the puffed sleeve, its frill, the arm and the hand
    ax = curve({12.5: 2.9, 14.5: 2.85, 17.8: 2.75, 21.7: 2.5, 22.8: 2.2}); az = curve({12.5: .05, 14.5: 0, 17.8: -.1, 21.7: -.1, 22.8: -.1})
    reach = lambda P, s=s: [(CHEST, .5 * smooth(20.9, 22.4, P[:, 1]) + .5 * smooth(21.6, 22.4, P[:, 1]) * smooth(2.5, 1.7, np.abs(P[:, 0]))), (ARM[s], (1 - .5 * smooth(20.9, 22.4, P[:, 1]) - .5 * smooth(21.6, 22.4, P[:, 1]) * smooth(2.5, 1.7, np.abs(P[:, 0]))) * smooth(17.3, 18.3, P[:, 1])), (FORE[s], (1 - smooth(17.3, 18.3, P[:, 1])) * smooth(14.2, 14.8, P[:, 1])), (HAND[s], 1 - smooth(14.2, 14.8, P[:, 1]))]
    n = 31; t = np.linspace(0, TAU, n); P = []; ys = np.r_[22.62, 22.52, 22.25, 21.8, 21.2, 20.6, 20.0, 19.55, 19.25, 19.05]; puff = curve({19.05: .70, 19.25: .78, 19.55: 1.02, 20.1: 1.24, 20.8: 1.27, 21.5: 1.13, 22.1: .82, 22.45: .46, 22.62: .04})
    for yy in ys: fold = .06 * (smooth(20.6, 19.3, yy) + .6 * smooth(21.2, 22.0, yy) * smooth(22.5, 22.2, yy)); r = puff(yy) * (1 + 0 * t) + fold * np.cos(10 * t + .8 * np.sin(2 * t)); P.append(np.stack([s * (ax(yy) + r * np.sin(t) * (.95)), yy - .12 * np.sin(t) * smooth(21, 22.4, yy) * 1.6, az(yy) + r * np.cos(t)], -1))
    m.sheet('sleeve', np.array(P), CLOTH, (np.abs((t / TAU * 2) % 2 - 1)[None], ((22.7 - ys) / 5)[:, None]), reach, closed=True, around=(s * 2.6, 20.8, -.1))
    t = np.linspace(0, TAU, 21); E = np.stack([s * (ax(19.1) + .73 * np.sin(t)), np.full(21, 19.1), az(19.1) + .73 * np.cos(t)], -1); o = unit((E - [s * ax(19.1), 19.1, az(19.1)])); m.sheet('sleeve', np.stack([E + o * .04 + [0, .08, 0], E + o * .04 - [0, .08, 0]]), CLOTH, ((t / TAU)[None], np.array([[.8], [.85]])), reach, closed=True, around=(s * ax(19.1), 19.1, 0))
    m.ruffle('sleeve', E, o, (0, -1, 0), .62, FRILL, reach, 13, amp=.13, rows=3, repeat=5, stand=.34)
    ar = curve({14.3: .33, 14.8: .34, 16.4: .47, 17.8: .47, 19.2: .56, 20.5: .6}); t = np.linspace(0, TAU, 13); ys = np.linspace(19.9, 14.35, 13); P = np.stack([s * (ax(ys)[:, None] + ar(ys)[:, None] * np.sin(t) * .95), np.repeat(ys[:, None], 13, 1), az(ys)[:, None] + ar(ys)[:, None] * np.cos(t)], -1)
    m.sheet('arm', P, SKIN, ((t / TAU)[None], ((25 - ys) / 25)[:, None]), reach, closed=True, around=(s * 2.8, 17, 0))
    hand = lambda P, s=s: [(FORE[s], smooth(14.2, 14.8, P[:, 1])), (HAND[s], 1 - smooth(14.2, 14.8, P[:, 1]))]
    ys = np.r_[14.45, 14.2, 13.9, 13.55, 13.25, 13.1]; hw = np.r_[.32, .34, .42, .46, .42, .30]; ht = np.r_[.26, .22, .2, .19, .17, .1]; P = np.stack([s * 2.87 + s * ht[:, None] * np.sin(t), np.repeat(ys[:, None], 13, 1), .02 + hw[:, None] * np.cos(t)], -1); m.sheet('hand', P, SKIN, ((t / TAU)[None], ((25 - ys) / 25)[:, None]), hand, closed=True, around=(s * 2.87, 13.7, 0))
    for j, (z, ln) in enumerate(((.33, .74), (.12, .86), (-.09, .82), (-.29, .64))): q = np.linspace(0, 1, 5); path = np.stack([s * (2.87 - .16 * q ** 2), 13.28 - ln * q, z + z * .12 * q + 0 * q], 1); m.tube('hand', path, .105 * np.sqrt(np.clip(1.02 - q ** 4, .02, 1)), SKIN, only(HAND[s]), sides=6, up=(0, 0, 1))
    q = np.linspace(0, 1, 5); m.tube('hand', np.stack([s * (2.84 - .14 * q), 14.02 - .72 * q, .3 + .34 * np.sin(q * 1.5)], 1), .125 * np.sqrt(np.clip(1.02 - q ** 4, .02, 1)), SKIN, only(HAND[s]), sides=6, up=(1, 0, 0))
