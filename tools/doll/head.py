"""Her head: the face, the hair and the bonnet."""
from doll import *

skull = only(HEAD)
# The face ------------------------------------------------------------------------------------------------------------------------------------
side = curve({24.38: .12, 24.5: .42, 24.8: .88, 25.3: 1.5, 25.9: 2.02, 26.6: 2.38, 27.4: 2.56, 28.4: 2.6, 29.4: 2.3, 30.1: 1.6, 30.5: .75, 30.62: .05})
fore = curve({24.38: 1.86, 24.5: 1.98, 24.8: 2.08, 25.3: 2.17, 25.9: 2.25, 26.5: 2.24, 27.1: 2.22, 27.8: 2.32, 28.6: 2.36, 29.4: 2.05, 30.1: 1.35, 30.5: .6, 30.62: .05})
rear = curve({24.38: 1.5, 24.5: 1.2, 24.8: .6, 25.3: -.4, 25.9: -1.5, 26.6: -2.3, 27.4: -2.6, 28.4: -2.7, 29.4: -2.35, 30.1: -1.6, 30.5: -.7, 30.62: -.05})


def face(a, y):
    a, y = np.broadcast_arrays(np.asarray(a, float), np.asarray(y, float)); c, s = np.cos(a), np.sin(a); mid = (fore(y) + rear(y)) / 2; mid = np.maximum(mid, 0 * mid); f, b = fore(y) - mid, mid - rear(y)
    x = side(y) * np.sign(s) * np.abs(s) ** .92; z = np.where(c > 0, mid + f * np.sign(c) * np.abs(c) ** .82, mid + b * np.sign(c) * np.abs(c) ** .95)
    nose = np.exp(-((x / .2) ** 2)) * np.where(y > 26.02, np.exp(-((y - 26.02) / .42) ** 2), np.exp(-((y - 26.02) / .13) ** 2)); z = z + .24 * nose * (c > 0)
    lips = np.exp(-((x / .55) ** 2) - ((y - 25.22) / .2) ** 2) * .05; socket = np.exp(-(((np.abs(x) - 1.2) / .7) ** 2) - ((y - 27.0) / .5) ** 2) * .07
    return np.stack([x, y, z + (lips - socket) * (c > 0)], -1)


ya = np.r_[24.38, 24.46, 24.6, 24.8, 25.05, 25.25, 25.45, 25.65, 25.8, 25.92, 26.02, 26.14, 26.3, 26.5, 26.75, 27.0, 27.3, 27.6, 28.0, 28.5, 29.1, 29.7, 30.2, 30.5, 30.62]
q = np.array([0, .07, .16, .28, .42, .57, .72, .88, 1.05, 1.24, 1.48, 1.8, 2.2, 2.65, np.pi]); aa = np.r_[-q[::-1], q[1:]]
P = face(aa[None], ya[:, None])[::-1]; soft = unit((P - [0, 27.2, -.6]) * [1.0, .5, 1.25] + [0, 1.1, 0]); UVF = lambda P: (.5 + P[..., 0] / 5.8, (30.9 - P[..., 1]) / 6.7)
m.sheet('face', P, FACE, UVF(P), skull, closed=True, around=(0, 27.2, 0), normals=soft)
for s in (1, -1):  # the lids, shown for a moment when she blinks
    x = np.linspace(-.92, .92, 9); y = np.linspace(27.62, 26.32, 6); X, Y = np.meshgrid(s * 1.2 + x, y); A = np.arcsin(np.clip(np.sign(X) * (np.abs(X) / side(Y)) ** (1 / .92), -1, 1)); L = face(A, Y); L[..., 2] += .035
    m.sheet('blink', L, LID, (((x if s > 0 else x) * s / 1.84 + .5)[None], np.linspace(0, 1, 6)[:, None]), skull, around=(0, 27, 0), normals=(L - [0, 27.2, -.6]) * [1.0, .5, 1.25] + [0, 1.1, 0])
    # An ear, mostly under the hair
    m.ball('face', (s * 2.62, 26.75, -.25), (.2, .55, .34), (FACE[0] + .02, FACE[1] + .33, FACE[0] + .06, FACE[1] + .36), skull, rows=4, sides=7)

# Hair ----------------------------------------------------------------------------------------------------------------------------------------
rng = np.random.default_rng(11)
MID = np.array([0, 27.55, -.12]); CAP = np.array([3.02, 3.32, 3.0])


def cap(b, w, r=1.0):
    """A place over the head: b turns from her right to her left, w goes from the front (0) over the top (90) to the back (180)."""
    b, w = np.radians(b), np.radians(w); b, w = np.broadcast_arrays(b, w); return MID + CAP * np.stack([np.sin(b), np.cos(b) * np.sin(w), np.cos(b) * np.cos(w)], -1) * np.asarray(r)[..., None]


def hang(P):
    """Long hair at the back: carried by the head at the top, by its own bones further down."""
    y = P[:, 1]; t = np.clip(P[:, 0] / 2.3, -1, 1); col = [np.clip(t, 0, 1), 1 - np.abs(t), np.clip(-t, 0, 1)]; e = [smooth(26.6, 25.0, y), smooth(22.6, 21.0, y), smooth(19.0, 17.4, y), smooth(15.8, 14.2, y), 0 * y]; lots = [(HEAD, 1 - e[0])]
    for c in range(3): lots += [(BACK + c * 4 + j, col[c] * (e[j] - e[j + 1])) for j in range(4)]
    return lots


def fall(P):
    y = P[:, 1]; b = np.where(P[:, 0] > 0, FRONT, FRONT + 2); e, g = smooth(27.0, 25.2, y), smooth(23.2, 21.6, y); return [(HEAD, 1 - e), (b, e - g), (b + 1, g)]


strand = lambda: (lambda u, w=.22: (u, u + w))(rng.uniform(0, .77))
shade = lambda v: (v, v * .985, v * .97)
# What lies on the head, under the bonnet and the locks
a = np.linspace(0, TAU, 29); ys = np.r_[30.95, 30.8, 30.3, 29.5, 28.6, 27.6, 26.6, 25.6, 24.4, 22.6, 20.8]; rr = curve({20.8: .62, 22.6: .7, 24.4: .84, 25.6: .95, 26.6: 1.0, 27.6: 1.0, 28.6: .95, 29.5: .8, 30.3: .53, 30.8: .23, 30.95: .02})
P = np.stack([MID[0] + 2.86 * rr(ys)[:, None] * np.sin(a), np.repeat(ys[:, None], 29, 1), MID[2] - .55 * smooth(25.4, 22.6, ys)[:, None] + np.where(np.cos(a) > 0, 2.5, 2.85) * rr(ys)[:, None] * np.cos(a)], -1)
C = (P[:-1, :-1] + P[1:, 1:]) / 2; open_face = (C[..., 2] > .55) & (C[..., 1] < 28.7) | (C[..., 2] > -.95) & (C[..., 1] < 25.2)
m.sheet('scalp', P, HAIR, ((np.abs((a / TAU * 4) % 2 - 1) * .9)[None], np.linspace(0, .45, 11)[:, None]), hang, closed=True, around=MID, keep=~open_face, tint=shade(.78))

# The fringe: locks that start under the bonnet and end over the brows, the middle ones between the eyes
for layer, n, wid, off in ((0, 9, .50, 0), (1, 8, .36, .20), (2, 5, .17, .32)):
    for j in range(n):
        f = (j + .5) / n * 2 - 1 + (.03 if layer else 0) + .04 * np.sin(j * 3.1 + layer * 2); b = f * 56; up = off + .07 * (j % 2); x0 = cap(b * .86, 76 - 6 * abs(f), .93); x1 = cap(b * .95, 56 - 6 * abs(f), .985 + up * .12); lean = .13 * np.sin(j * 2.4 + layer * 1.3)
        end = 27.72 + .12 * np.sin(j * 1.9 + layer) - 1.35 * smooth(.62, 1.0, abs(f)) - .62 * np.exp(-(f / .16) ** 2) - (.35 if layer == 2 else 0) - .18 * layer
        xs = np.sin(np.radians(b)) * 2.86; z = lambda x, y: 2.62 * np.sqrt(max(.05, 1 - (x / 3.15) ** 2)) - .02 * (28.5 - y) ** 2 + up
        p = [x0, x1, [xs * 1.02 + lean * .3, 28.6, z(xs, 28.6) + .08], [xs * 1.02 + lean, (28.6 + end) / 2, z(xs, 27.6) + .06], [xs * .98 + lean * 2.4, end, z(xs, 26.9) - .10]]
        m.lock('fringe', p, wid, .13, unit(np.array([xs * .9, .25, 2.6])), HAIR, skull, segs=9 if layer == 0 else 8, window=strand(), length=(.04, .66), tint=shade((.86, .97, 1.03)[layer]), slim=layer != 0)
# Locks beside the face, over the shoulders and down to the chest
for s in (1, -1):
    for j, (b, w0, wx, end, wid, sway, zz) in enumerate(((58, 76, 2.52, 19.6, .50, .28, 1.95), (66, 70, 2.78, 18.6, .46, -.20, 1.45), (52, 78, 2.34, 21.2, .28, .25, 2.12), (72, 62, 3.0, 17.4, .42, .35, .95), (47, 80, 2.14, 24.9, .22, -.10, 2.22), (62, 72, 2.62, 18.9, .22, .05, 2.12), (55, 76, 2.44, 25.6, .20, .1, 2.2))):
        if s < 0: end += .5 * np.sin(j * 2 + 1); sway *= .8
        x0 = cap(s * b, w0, .92); long_ = end < 24; q = lambda y: (28.0 - y) / (28.0 - end)
        lo = [x0, cap(s * (b + 5), w0 - 24, .975), [s * wx * 1.01, 27.9, zz - .15], [s * (wx - .02), 26.7, zz]]
        lo += [[s * (wx - .06), 25.4, zz - .08], [s * (wx - .22 + sway * .3), 23.8, zz - .12], [s * (wx - .50 - sway), (23.8 + end) / 2 + .1, zz + .16], [s * (wx - .58 + sway), end + .9, zz + .22], [s * (wx - .90 + sway * 2.2), end, zz + .16]] if long_ else [[s * (wx - .12), (26.7 + end) / 2, zz + .02], [s * (wx - .34), end, zz - .02]]
        m.lock('side', lo, wid, .17, unit(np.array([s * .8, .1, 1.0])), HAIR, fall, segs=17 if long_ else 9, window=strand(), length=(.04, .95), tint=shade((1.0, .9, 1.04, .84, 1.0, 1.05, 1.0)[j]), slim=j not in (0, 1))
# The long hair at the back, three layers and a few loose strands
for layer, (n, wid, r, low, wave) in enumerate(((11, .88, .95, 11.3, .62), (10, .70, 1.02, 10.9, 1.25), (7, .44, 1.08, 10.4, 1.75))):
    for j in range(n):
        f = (j + .5) / n * 2 - 1 + rng.uniform(-.05, .05); a = np.pi - f * (1.92 if layer < 2 else 1.75); sx, cz_ = np.sin(a), np.cos(a); g = rng.uniform(-1, 1); y0 = 28.0 if abs(f) < .75 else 28.8
        top = np.array([MID[0] + 2.62 * sx, y0 + .3, MID[2] + 2.6 * cz_]); wide_ = 2.9 * sx; back_ = -1.9 - .30 * layer + .85 * abs(sx) ** 2 * (1 if cz_ < 0 else 1.4); down = low + .9 * abs(f) + rng.uniform(-.6, .9)
        flow = lambda t: wide_ * (1.0 + .62 * t ** 1.5) + wave * .62 * np.sin(TAU * (.95 * t + .13 * j) + g) * t ** .9
        over = lambda t, y: back_ * (1 + .15 * np.sin(t * 5 + j)) - 1.55 * smooth(18.6, 14.0, y) * (1 - .55 * abs(sx)) - .12 * layer
        p = [top, [2.98 * r * sx, 26.3, MID[2] + 2.86 * r * cz_], [2.9 * r * sx, 24.6, -.25 + 2.45 * r * cz_ - .15]]
        for t in (.28, .46, .64, .82, 1.0): yy = 24.6 + (down - 24.6) * t; p.append([flow(t), yy, over(t, yy)])
        p[-1][0] += (.5 * wave + .45) * np.sign(g) * (1 if layer else .5); p[-1][1] += .25 * layer; p[-1][2] += .3
        m.lock('back', p, wid * rng.uniform(.85, 1.12), .24, unit(np.array([sx * 1.0, .05, min(cz_, -.35)])), HAIR, hang, segs=15, window=strand(), length=(.06, 1), tint=shade((.80, .92, 1.0)[layer]), slim=layer != 1)
for s in (1, -1):
    for j, (o, low, wid, bend_, z0) in enumerate(((.25, 12.4, .62, .55, -1.0), (.75, 13.2, .50, 1.05, -.8), (1.15, 14.6, .30, 1.35, -1.3), (.45, 15.4, .16, 1.7, -.6), (1.35, 13.0, .13, 1.2, -1.6), (.9, 16.6, .11, 1.9, -.9))):
        g = rng.uniform(-1, 1) * .18; o += g * .8
        p = [[s * 2.5, 28.4, -.7], [s * 2.94, 26.4, -.75], [s * (2.96 + .1 * j), 24.2, -.95], [s * (3.0 + o), 21.4, z0], [s * (3.1 + o + bend_ * .8), 18.4, z0 - .3], [s * (3.1 + o + bend_ * (.95 + g)), 15.8, z0 - .5], [s * (2.95 + o + bend_ * (.74 - g)), low, z0 - .3]]
        m.lock('loose', p, wid, .16 if j < 3 else .07, unit(np.array([s * 1.0, .0, -.35])), HAIR, hang, segs=16 if j < 3 else 13, window=strand(), length=(.06, 1), slim=True, tint=shade((.88, .97, 1.02, 1, 1, 1)[j]))

# The bonnet: a padded band with frills, a full back, bows at both corners and long ribbons ----------------------------------------------------
B = np.linspace(-78, 78, 25); fr, crest, nape = lambda b: 53 + 8 * (np.abs(b) / 78) ** 2, lambda b: 100 + 0 * b, lambda b: 187 + 6 * (np.abs(b) / 78) ** 2
R0 = 1.045
rows = np.linspace(0, 1, 7); P = np.stack([cap(B, fr(B) + (crest(B) - fr(B)) * t, R0 + .045 * np.sin(np.pi * t) ** .7 + .11 * t) for t in rows]); m.sheet('bonnet', P, CLOTH, (((B + 78) / 156)[None], (rows * .4)[:, None]), skull, around=MID)
rows = np.linspace(0, 1, 9); puff_ = lambda t: R0 + .11 * (1 - t) + .09 * np.sin(np.pi * t ** .9) ** .7
P = np.stack([cap(B, crest(B) + (nape(B) - crest(B)) * t, puff_(t) + .010 * np.cos(B * .42) * smooth(.45, 1, t)) for t in rows]); m.sheet('bonnet', P, CLOTH, (((B + 78) / 156)[None], (.4 + rows * .6)[:, None]), skull, around=MID)
grow = lambda E: unit(E - MID)
B2 = np.linspace(-79, 79, 41); E = cap(B2, fr(B2), R0 + .012); ahead = cap(B2, fr(B2) - 4, R0 + .012) - E
m.ruffle('bonnetfrill', E, grow(E), ahead, .52, FRILL, skull, 23, amp=.14, rows=2, repeat=9, stand=.12, per=4); m.ruffle('bonnetfrill', E, grow(E), -ahead, .26, FRILL, skull, 23, amp=.09, rows=1, repeat=9, stand=.10)
E = cap(B2, crest(B2), R0 + .105); m.ruffle('bonnetfrill', E, cap(B2, crest(B2) + 4, R0) - cap(B2, crest(B2), R0), grow(E), .60, FRILL, skull, 23, amp=.15, rows=2, repeat=9, phase=1.0)
E = cap(B2, nape(B2), R0 + .012); lower = cap(B2, nape(B2) + 4, R0 + .012) - E; m.ruffle('bonnetfrill', E, grow(E), lower, .5, FRILL, skull, 19, amp=.14, rows=2, repeat=8, stand=.10)


def ties(P):
    y = P[:, 1]; b = np.where(P[:, 0] > 0, TIE, TIE + 2); e, g = smooth(27.7, 26.4, y), smooth(25.4, 23.8, y); return [(HEAD, 1 - e), (b, e - g), (b + 1, g)]


for s in (1, -1):
    at = np.array([s * 3.2, 27.72, -.05]); nn = unit(np.array([s * 1.0, .05, .35])); r = unit(np.cross([0, 1., 0], nn)); t = np.linspace(0, 1, 13)
    for e, size, up_, wd in ((1, 1.5, .50, .16), (-1, 1.15, -.55, .16)):  # two thin loops, one up and back, one down and to the front
        fat = np.sin(np.pi * t); p = at + (nn * .1) + (e * -s * size * fat ** .8)[:, None] * r * .9 + (size * (up_ * fat ** 1.2 + .34 * np.sin(TAU * t)))[:, None] * [0, 1, 0] + (.35 * fat * size * .6)[:, None] * nn; m.ribbon('tie', p, nn + [0, .3, 0], wd * (.8 + .4 * fat), RIBBON, skull)
    for ln, dx, dz, wd in ((6.8, .55, -.7, .25), (5.2, .25, .15, .23), (4.4, .75, -.2, .16)):
        q = np.linspace(0, 1, 11); p = at + nn * .12 + np.stack([s * (dx * q ** .8 + .16 * np.sin(q * 5 + dx * 9) * q), -ln * q, dz * q + .14 * np.sin(q * 4 + dz * 5) * q], 1); m.ribbon('tie', p, unit(np.array([.25 * s, 0, 1.0])) + np.stack([.5 * np.sin(q * 3 + dx * 7), 0 * q, 0 * q], 1), wd * (1 - .25 * (q < .1)), RIBBON, ties)
    m.ball('tie', at + nn * .16, (.17, .19, .2), RIBBON, skull, rows=5, sides=7)

# The picture's proportions: longer legs and a smaller head than the parts above were drawn with --------------------------------------------------
HEADY, SCALE = curve({0: 0, 1.8: 1.8, 2.9: 3.0, 8.7: 9.75, 15.2: 16.95, 17.4: 19.2, 21.7: 23.45, 23.2: 24.75, 24.4: 25.5, 40: 40}), .885


def fit(P, long_hair=False):
    P = np.asarray(P, float).copy(); y = P[:, 1]; up = 25.45 + (y - 24.4) * SCALE; body = HEADY(y); low = 13.0 + (y - 11.6) * (25.45 - 13.0) / (24.4 - 11.6)
    t = smooth(23.9, 24.7, y)[:, None] if not long_hair else smooth(20.5, 24.6, y)[:, None]; new = np.where(y > 24.4, up, low) if long_hair else body
    slim = 1 - .05 * smooth(2.9, 5.0, y) * smooth(24, 22, y) if not long_hair else 1.0
    k = (t[:, 0] * SCALE + (1 - t[:, 0]) * slim); return np.stack([P[:, 0] * k, new, P[:, 2] * k], 1)


HEADPARTS = {'face', 'blink', 'scalp', 'fringe', 'side', 'back', 'loose', 'bonnet', 'bonnetfrill', 'tie'}
for i in range(len(m.p)): m.p[i] = fit(m.p[i], m.names[i] in HEADPARTS)
PIVOT[:] = np.where((np.arange(43) >= BACK)[:, None], fit(PIVOT, True), fit(PIVOT)); PIVOT[HEAD] = (0, 25.2, -.2)
