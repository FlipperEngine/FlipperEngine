"""Draws the section icons and the small eye that opens as a switch. Run from the project folder. White, so the menu can draw them in any colour."""
from math import cos, hypot, pi, radians, sin, sqrt
from PIL import Image, ImageDraw

OUT = 'client/common/resources/assets/flipperv2/textures/gui/'
# About as large as it is shown: the graphics card skips pixels of anything much larger.
SIZE, SS = 72, 14
N = SIZE * SS
LINE = .068


class Pen:
    def __init__(self):
        self.im = Image.new('L', (N, N), 0)
        self.d = ImageDraw.Draw(self.im)

    def dot(self, x, y, r, fill=255):
        self.d.ellipse(((x - r) * N, (y - r) * N, (x + r) * N, (y + r) * N), fill=fill)

    def line(self, points, width=LINE, fill=255):
        for (ax, ay), (bx, by) in zip(points, points[1:]):
            steps = max(2, int(hypot(bx - ax, by - ay) * N / 3))
            for i in range(steps + 1):
                t = i / steps
                self.dot(ax + (bx - ax) * t, ay + (by - ay) * t, width / 2, fill)

    def shape(self, points, fill=255):
        self.d.polygon([(x * N, y * N) for x, y in points], fill=fill)

    def ring(self, x, y, r, width=LINE, start=0, end=2 * pi):
        self.line([(x + cos(start + (end - start) * i / 120) * r, y + sin(start + (end - start) * i / 120) * r) for i in range(121)], width)


def turned(points, axis, angle):
    """Points turned around an axis of length one."""
    c, s = cos(angle), sin(angle); x, y, z = axis; out = []
    for p in points:
        along = (p[0] * x + p[1] * y + p[2] * z) * (1 - c); cross = (y * p[2] - z * p[1], z * p[0] - x * p[2], x * p[1] - y * p[0])
        out.append(tuple(p[i] * c + cross[i] * s + axis[i] * along for i in range(3)))
    return out

def combat(age=120, core_size=.55):
    """An end crystal as it floats in the game, tipped over by the same angles: a cube of glass with its frame, and the core inside."""
    p = Pen(); slant = (sqrt(.5), 0, sqrt(.5)); up = (0, 1, 0); cube = [(x, y, z) for x in (-1, 1) for y in (-1, 1) for z in (-1, 1)]
    edges = [(i, i | bit) for i in range(8) for bit in (1, 2, 4) if not i & bit]
    place = lambda points: turned(turned(turned(points, slant, pi / 3), up, radians(age)), (1, 0, 0), radians(12))
    glass = place(cube); core = [tuple(v * core_size for v in q) for q in place(turned(turned(cube, slant, pi / 3), up, radians(age)))]
    flat = lambda q: (.5 + q[0] * .262, .5 - q[1] * .262)
    depth = lambda e: glass[e[0]][2] + glass[e[1]][2]
    near = max(range(8), key=lambda i: glass[i][2]); far = 7 - near
    sides = []
    for axis in (1, 2, 4):
        for side in (0, axis):
            four = [i for i in range(8) if i & axis == side]; four[2], four[3] = four[3], four[2]
            middle = [sum(core[i][k] for i in four) / 4 for k in range(3)]
            if middle[2] > .02: sides.append((middle, [flat(core[i]) for i in four]))
    for i, j in edges:
        if near in (i, j): p.line([flat(glass[i]), flat(glass[j])], .046)
    # The core shines through, with a gap around it
    for _, side in sides: p.shape([(.5 + (x - .5) * 1.30, .5 + (y - .5) * 1.30) for x, y in side], 0)
    # The side on top is the brightest one
    for tone, (_, side) in zip((150, 200, 255), sorted(sides, key=lambda one: one[0][1])): p.shape(side, tone)
    for i, j in edges:
        if near not in (i, j) and far not in (i, j): p.line([flat(glass[i]), flat(glass[j])], .058)
    return p

def misc():
    p = Pen()
    for y, x in ((.28, .64), (.50, .36), (.72, .58)):
        p.line([(.18, y), (.82, y)]); p.dot(x, y, .105); p.dot(x, y, .045, 0)
    return p

def leaf(u, up, low, x0=.10, x1=.90, y0=.5):
    s = sin(pi * u) ** 1.35
    return x0 + (x1 - x0) * u, y0 - up * s, y0 + low * s

def render():
    p = Pen()
    p.line([leaf(i / 80, .27, 0)[:2] for i in range(81)]); p.line([(leaf(i / 80, 0, .27)[0], leaf(i / 80, 0, .27)[2]) for i in range(81)])
    p.ring(.5, .5, .115); return p

def star4(p, x, y, r, waist=.20):
    points = []
    for i in range(160):
        a = 2 * pi * i / 160
        c, s = abs(cos(a)), abs(sin(a))
        q = r / (c ** .52 + s ** .52) ** (1 / .52) if min(c, s) > 1e-6 else r
        points.append((x + cos(a) * q, y + sin(a) * q))
    p.shape(points)

def vfx():
    p = Pen(); star4(p, .43, .55, .37); star4(p, .78, .24, .17); star4(p, .80, .78, .11); return p

def client():
    p = Pen(); teeth = 8
    points = []
    for i in range(teeth * 40):
        a = 2 * pi * i / (teeth * 40); wave = max(-1, min(1, 2.6 * cos(teeth * a)))
        points.append((.5 + cos(a) * (.315 + .055 * wave), .5 + sin(a) * (.315 + .055 * wave)))
    p.line(points + points[:1]); p.ring(.5, .5, .125); return p

def sword():
    p = Pen()
    p.shape([(.80, .20), (.80, .33), (.44, .69), (.31, .56), (.67, .20)])
    p.line([(.25, .52), (.48, .75)]); p.line([(.35, .65), (.21, .79)]); p.dot(.20, .80, .055)
    p.line([(.42, .58), (.72, .28)], .030, 0); return p

def kill():
    p = Pen()
    p.dot(.5, .43, .30); p.d.rounded_rectangle((.33 * N, .55 * N, .67 * N, .84 * N), .07 * N, fill=255)
    p.dot(.385, .46, .082, 0); p.dot(.615, .46, .082, 0); p.shape([(.5, .56), (.545, .645), (.455, .645)], 0)
    for x in (.44, .56): p.line([(x, .75), (x, .86)], .030, 0)
    return p

def starred():
    p = Pen(); points = []
    for i in range(10):
        r = .37 if i % 2 == 0 else .175; a = -pi / 2 + pi * i / 5; points.append((.5 + cos(a) * r, .53 + sin(a) * r))
    p.shape(points); p.line(points + points[:1], .06); return p

def search():
    p = Pen(); p.ring(.44, .44, .24); p.line([(.62, .62), (.80, .80)]); return p


def strip(name, pictures):
    page = Image.new('RGBA', (len(pictures) * SIZE, SIZE), (255, 255, 255, 0))
    white = Image.new('L', (SIZE, SIZE), 255)
    for i, p in enumerate(pictures):
        page.paste(Image.merge('RGBA', [white] * 3 + [p.im.resize((SIZE, SIZE), Image.LANCZOS)]), (i * SIZE, 0))
    page.save(OUT + name + '.png', optimize=True)


strip('sections', [f() for f in (combat, misc, render, vfx, client, sword, kill, starred, search)])

FRAMES = 12
eyes = []
for f in range(FRAMES):
    o = f / (FRAMES - 1); p = Pen()
    up, low = .30 * o - .12 * (1 - o), .25 * o + .12 * (1 - o)
    top = [leaf(i / 100, up, 0, .03, .97)[:2] for i in range(101)]; bottom = [(leaf(i / 100, 0, low, .03, .97)[0], leaf(i / 100, 0, low, .03, .97)[2]) for i in range(101)]
    inside = Image.new('L', (N, N), 0); ImageDraw.Draw(inside).polygon([(x * N, y * N) for x, y in top + bottom[::-1]], fill=255)
    if o > .08:
        ball = Pen(); ball.dot(.5, .5, .185); ball.dot(.565, .435, .048, 0); p.im.paste(255, mask=Image.composite(ball.im, Image.new('L', (N, N), 0), inside)); p.d = ImageDraw.Draw(p.im)
    for edge in (top, bottom):                                    # the line swells in the middle and ends in points
        for i in range(100):
            (ax, ay), (bx, by) = edge[i], edge[i + 1]
            for k in range(12):
                t = k / 12; p.dot(ax + (bx - ax) * t, ay + (by - ay) * t, .010 + .024 * sin(pi * (i + t) / 100))
    eyes.append(p)
strip('switch-chrome', eyes)


# The round buttons of the ring, the metal of a card that is on, and the soft line of the ring
import numpy as np

B = 256
v, u = (np.mgrid[0:B * 2, 0:B * 2].astype(np.float32) + .5) / B - 1
r = np.hypot(u, v)


def ease(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def ball(name, light, alpha):
    page = np.stack([np.clip(light, 0, 1)] * 3 + [np.clip(alpha, 0, 1)], -1)
    page[..., :3] *= page[..., 3:]
    small = page.reshape(B, 2, B, 2, 4).mean((1, 3))
    small[..., :3] /= np.maximum(small[..., 3:], 1e-4)
    Image.fromarray((small * 255 + .5).astype(np.uint8), 'RGBA').save(OUT + name + '.png', optimize=True)


edge = 1 - ease(.955, .975, r)
rim = np.exp(-((r - .945) / .018) ** 2)
height = np.sqrt(np.clip(1 - (r / .97) ** 2, 0, 1))
glass = .05 + .10 * ease(.2, -1, v) + rim * (.34 + .50 * ease(.1, -1, v) + .20 * ease(.6, 1, v)) + .20 * np.exp(-((r - .80) / .10) ** 2) * ease(-.2, -.9, v)
ball('orb', glass, edge * (.72 + .28 * np.clip(rim, 0, 1)))
sky = -v * .8 - u * .25
metal = .80 + .20 * ease(.05, .5, sky) - .16 * np.exp(-((sky + .10) / .16) ** 2) + .16 * ease(-.2, -.75, sky)
metal = metal * (.72 + .28 * height ** .5) + .25 * np.exp(-(np.hypot(u + .28, v + .52) / .22) ** 2) + rim * .25
ball('orb-on', metal, edge)

CW, CH, CR = 380, 74, 14
y, x = (np.mgrid[0:CH * 4, 0:CW * 4].astype(np.float32) + .5) / 4
qx, qy = np.abs(x - CW / 2) - CW / 2 + CR, np.abs(y - CH / 2) - CH / 2 + CR
d = np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0) - CR
s = y / CH + (x / CW - .5) * .22
light = .93 + .07 * ease(.35, 0, s) - .12 * np.exp(-((s - .60) / .17) ** 2) + .02 * ease(.75, 1.1, s)
light = np.maximum(light, .98 * np.exp(-((d + 1.0) / .9) ** 2) * ease(.8, .1, y / CH))
page = np.stack([light] * 3 + [np.clip(.5 - d * 4, 0, 1)], -1)
page[..., :3] *= page[..., 3:]
half = page.reshape(CH * 2, 2, CW * 2, 2, 4).mean((1, 3))
half[..., :3] /= np.maximum(half[..., 3:], 1e-4)
Image.fromarray((np.clip(half, 0, 1) * 255 + .5).astype(np.uint8), 'RGBA').save(OUT + 'card-on.png', optimize=True)

line = np.zeros((32, 4, 4), np.uint8)
line[..., :3] = 255
line[..., 3] = (np.exp(-(((np.arange(32) + .5) / 16 - 1) / .36) ** 2) * 255)[:, None]
Image.fromarray(line, 'RGBA').save(OUT + 'line.png')

halo = np.full((B * 2, B * 2, 4), 255, np.float32)
halo[..., 3] = 255 * np.clip(np.exp(-r * r * 3.2) - np.exp(-3.2), 0, 1) / (1 - np.exp(-3.2)) * (r < 1)
Image.fromarray(halo.astype(np.uint8), 'RGBA').resize((B, B), Image.LANCZOS).save(OUT + 'halo.png', optimize=True)


# The glass buttons of the main menu: black, lit from above. A cap of half the height on each side, the middle is stretched.
def glass(name, top, fill, low, rim_top, rim_low, gloss, shine):
    h, s = 96, 4
    H, WW, rad = h * s, h * 2 * s, 27 * s
    gy, gx = np.mgrid[0:H, 0:WW] + .5
    px = np.maximum(np.abs(gx - WW / 2) - (WW / 2 - rad - s), 0)
    py = np.maximum(np.abs(gy - H / 2) - (H / 2 - rad - s), 0)
    d = (np.hypot(px, py) - rad) / s
    inside = np.clip(.5 - d * 2, 0, 1)
    t = gy / H
    a = fill * inside
    c = np.full_like(a, top) + (low - top) * t

    def over(c, a, light, amount):
        out = amount + a * (1 - amount)
        return (light * amount + c * a * (1 - amount)) / np.maximum(out, 1e-5), out

    # A reflection in the upper half that ends in a clean edge, light gathering at the bottom, then the bright rim.
    c, a = over(c, a, 1., inside * gloss * np.clip((.47 - t) * 40, 0, 1) * (1 - t * 1.35))
    c, a = over(c, a, 1., inside * shine * np.clip((t - .45) / .55, 0, 1) ** 2.2)
    line = np.clip(1 - np.abs(d + 1.1) / 1.25, 0, 1)
    c, a = over(c, a, 1., line * (rim_low + (rim_top - rim_low) * (1 - t) ** 1.6))
    page = np.stack([c * a] * 3 + [a], -1).reshape(h, s, h * 2, s, 4).mean((1, 3))
    page[..., :3] /= np.maximum(page[..., 3:], 1e-4)
    Image.fromarray((np.clip(page, 0, 1) * 255 + .5).astype(np.uint8), 'RGBA').save(OUT + name, optimize=True)


glass('glass.png', .10, .66, .015, .62, .16, .105, .05)
glass('glass-on.png', .16, .74, .05, 1., .62, .19, .30)
