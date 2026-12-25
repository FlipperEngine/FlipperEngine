"""Paints the cherry blossoms of the Anime Flowers menu. Run from the project folder; takes well under a minute.

Writes the backdrop, loose petals and the bud that opens as a switch.
"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

OUT = Path('client/common/resources/assets/flipperv2/textures/flowers')
rgb = lambda h: np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], np.float32) / 255
HEART, BLUSH, PALE, SNOW = rgb('EE7FA8'), rgb('FBB9D0'), rgb('FFE6EF'), rgb('FFFCFD')
SHADE, LINE = rgb('E9B4DA'), rgb('B9517F')


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)


def over(dst, c, a):
    """dst is premultiplied RGBA."""
    a = a[..., None]; dst[..., :3] = c * a + dst[..., :3] * (1 - a); dst[..., 3:] = a + dst[..., 3:] * (1 - a)


def petal(dst, angle, length, width, seed, reach=1.0, fold=0.0, tilt=1.0, turn=0.0, tint=0.0):
    """One petal from the middle of the picture. reach < 1 foreshortens it, fold curls one side over."""
    n = dst.shape[0]; g = np.random.default_rng(seed)
    y, x = (np.mgrid[0:n, 0:n].astype(np.float32) + .5) / n * 2 - 1
    c, s = np.cos(-turn), np.sin(-turn); x, y = x * c - y * s, x * s + y * c; y = y / tilt
    u = (x * np.cos(angle) + y * np.sin(angle)) / (length * reach); v = -x * np.sin(angle) + y * np.cos(angle)
    v = v - .10 * g.uniform(-1, 1) * np.clip(u, 0, 1) ** 2 * length
    uu = np.clip(u, 0, 1)
    half = width * (np.sin(np.pi * uu ** .80) ** .62) * (.42 + .62 * uu) * (1 - .10 * uu ** 6)
    ruffle = 1 + .022 * np.sin(uu * 23 + g.uniform(0, 6)) + .018 * np.sin(uu * 37 + g.uniform(0, 6))
    t = v / np.maximum(half * ruffle, 1e-4)
    notch = 1 - .115 * np.exp(-(v / (width * .13)) ** 2) - .015 * np.cos(v / width * 14) - .16 * (v / width) ** 2
    d = np.minimum(np.minimum((1 - np.abs(t)) * half, (notch - u) * length * reach), u * length * reach + .004)
    d = np.where((u <= 0) | (u >= .985), -1, d)
    aa = 1.6 / n; a = smooth(-aa, aa, d)
    if a.max() == 0: return
    k = smooth(0, .95, uu / np.maximum(notch, .5))
    col = HEART + (BLUSH - HEART) * smooth(0, .26, k)[..., None]; col = col + (PALE - col) * smooth(.18, .58, k)[..., None]; col = col + (SNOW - col) * smooth(.45, .92, k)[..., None]
    # flat anime shading: one crisp shadow along a side, one soft in the cup, one bright lick near the tip
    side = np.sign(fold) if fold else 1
    crisp = smooth(-.010, .010, (t * side - (.42 + .20 * np.sin(uu * 3.0 + .4) - .25 * uu)) * width) * smooth(.02, .2, uu)
    col = col * (1 - (.46 * crisp)[..., None] * (1 - SHADE))
    lick = smooth(-.008, .008, .034 * width / .3 - np.abs(v + side * width * .30 * (1 - .3 * uu))) * smooth(.50, .62, uu) * (1 - smooth(.80, .88, uu)); col = col + (1 - col) * (.95 * lick)[..., None]
    for i in range(-3, 4):
        vein = np.exp(-((t - i * .24 * (.5 + .5 * uu)) * half / (.0022 + .0012 * (i == 0))) ** 2) * smooth(.02, .15, uu) * (1 - smooth(.42 + .06 * (i % 2), .78, uu)); col = col * (1 - (.20 * vein)[..., None] * (1 - HEART))
    col = col * (1 - tint * .5 * (1 - SHADE))
    if fold:
        lip = smooth(-.006, .006, (np.abs(t) - (.70 + .10 * np.sin(uu * 5))) * half) * (t * side < 0) * smooth(.35, .55, uu); col = col * (1 - lip[..., None]) + (SNOW * lip[..., None]); edge = np.exp(-(((np.abs(t) - (.70 + .10 * np.sin(uu * 5))) * half) / .0035) ** 2) * (t * side < 0) * smooth(.35, .55, uu); col = col * (1 - .45 * edge[..., None] * (1 - LINE))
    wide = .0045 + .0040 * smooth(-1, 1, np.sin(np.arctan2(v, u) * 3 + g.uniform(0, 6))) ; ink = 1 - smooth(wide - aa * 1.5, wide + aa, d); col = col * (1 - ink[..., None] * .92) + LINE * (ink * .92)[..., None]
    # the shadow it drops on what lies below
    sh = np.roll(np.asarray(Image.fromarray((a * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(n * .012)), np.float32) / 255, (int(n * .010), int(n * .006)), (0, 1)); dst[..., :3] *= 1 - (.42 * sh)[..., None] * (1 - rgb('D58BB8'))
    over(dst, col, a)


def blossom(n, seed, openness=1.0, tilt=1.0, turn=0.0):
    """openness 0 is a shut bud, 1 a wide flower."""
    g = np.random.default_rng(seed); dst = np.zeros((n, n, 4), np.float32); start = g.uniform(0, 6.28); o = openness
    order = [0, 2, 4, 1, 3]
    for i in order:
        spread = start + i * 2 * np.pi / 5 + g.normal(0, .05)
        base = -np.pi / 2; a = base + ((spread - base + np.pi) % (2 * np.pi) - np.pi) * (.12 + .88 * o)
        petal(dst, a, (.56 + .30 * o) * g.uniform(.97, 1.03), (.20 + .215 * o) * g.uniform(.95, 1.05), seed * 9 + i, g.uniform(.94, 1), g.choice([-1, 0, 1]) * (o > .6), tilt, turn, .5 * (1 - o))
    y, x = (np.mgrid[0:n, 0:n].astype(np.float32) + .5) / n * 2 - 1; aa = 2 / n
    if o > .55:
        im = Image.new('RGBA', (n, n), (0, 0, 0, 0)); d = ImageDraw.Draw(im); h = n / 2; k = (o - .55) / .45
        for i in range(19):
            a = i / 19 * 2 * np.pi + g.normal(0, .10); r = g.uniform(.20, .36) * k; c, s = np.cos(turn), np.sin(turn); px, py = np.cos(a) * r, np.sin(a) * r * tilt - .05 * (1 - tilt); px, py = px * c - py * s, px * s + py * c
            mx, my = px * .5 - py * .10, py * .5 + px * .10
            pts = [((1 - t) ** 2 * h + 2 * t * (1 - t) * (h + mx * h) + t * t * (h + px * h), (1 - t) ** 2 * h + 2 * t * (1 - t) * (h + my * h) + t * t * (h + py * h)) for t in np.linspace(0, 1, 9)]
            d.line(pts, fill=(214, 92, 138, 255), width=max(1, round(n * .0062)), joint='curve'); q = n * .0125; e = pts[-1]
            d.ellipse((e[0] - q * 1.25, e[1] - q * 1.25, e[0] + q * 1.25, e[1] + q * 1.25), fill=(196, 112, 60, 255)); d.ellipse((e[0] - q, e[1] - q, e[0] + q, e[1] + q), fill=(255, 205, 96, 255)); d.ellipse((e[0] - q * .6, e[1] - q * .7, e[0], e[1] - q * .1), fill=(255, 243, 200, 255))
        q = n * .030; d.ellipse((h - q, h - q * max(.6, tilt), h + q, h + q * max(.6, tilt)), fill=(206, 66, 122, 255))
        st = np.asarray(im, np.float32) / 255; over(dst, st[..., :3], st[..., 3])
    else:                                                       # the green cup that holds the bud
        for i in (-1, 1, 0):
            a = np.pi / 2 + i * .8; u = x * np.cos(a - np.pi) + (y - .10) * np.sin(a - np.pi); v = -x * np.sin(a) + (y - .10) * np.cos(a); w = .115 * np.sqrt(np.clip(1 - ((u + .02) / .20) ** 2, 0, 1)); al = smooth(-aa, aa, w - np.abs(v)) * (np.abs(u + .02) < .20); col = np.ones((n, n, 3), np.float32) * rgb('B4577A'); col = col * (1 - .3 * smooth(-.01, .01, v)[..., None]); over(dst, col, al)
    return dst


def picture(a):
    c = a[..., :3] / np.maximum(a[..., 3:], 1e-4); return Image.fromarray((np.clip(np.dstack([c, a[..., 3]]), 0, 1) * 255).astype(np.uint8), 'RGBA')


def curve(p, n=26):
    p = np.array(p, float); q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]]); out = []
    for i in range(1, len(q) - 2):
        a, b, c, d = q[i - 1:i + 3]
        for t in np.linspace(0, 1, n, endpoint=False): out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(out + [p[-1]])


def branch(im, pts, w0, w1):
    """Bark with a lit upper side and a violet shadow, tapering."""
    d = ImageDraw.Draw(im); c = curve(pts); n = len(c); g = np.random.default_rng(int(w0 * 7 + len(pts)))
    knots = 1 + .10 * np.interp(np.arange(n), np.arange(0, n + 9, 9), g.standard_normal(n // 9 + 2)[:len(np.arange(0, n + 9, 9))])
    for grow, dx, dy, col in ((1.0, 0, 0, (92, 52, 74)), (.80, 0, 0, (134, 84, 102)), (.42, -.14, -.22, (186, 134, 144)), (.12, -.20, -.34, (238, 204, 206))):
        for i in range(n - 1):
            w = (w0 + (w1 - w0) * (i / n) ** .8) * knots[i]; r = max(.6, w * grow / 2)
            for t in (0, .34, .67):
                x, y = c[i] + (c[i + 1] - c[i]) * t; x += dx * w; y += dy * w; d.ellipse((x - r, y - r, x + r, y + r), fill=col + (255,))
    return c


def backdrop(W, H, sprites):
    g = np.random.default_rng(12); y, x = np.mgrid[0:H, 0:W].astype(np.float32); y /= H; x /= W
    sky = np.ones((H, W, 3), np.float32) * rgb('FFFDFE'); sky += (rgb('E3F1FF') - 1) * (np.clip(1.05 - y * 1.25 - x * .30, 0, 1) ** 1.5)[..., None] * .95; sky += (rgb('FFE2EC') - 1) * (smooth(.55, 1.1, y) * smooth(1.05, 0, x))[..., None] * .75
    for k in range(9):                                           # sunlight falling in from the top left
        a = .62 + .085 * k + g.normal(0, .015); s = (x * 1.78 + .25) * np.sin(a) - (y + .30) * np.cos(a); sky += (1 - sky) * (np.exp(-(s / g.uniform(.012, .040)) ** 2) * (1 - smooth(.2, 1.1, y)) * .75)[..., None]
    im = Image.fromarray((np.clip(sky, 0, 1) * 255).astype(np.uint8)).convert('RGBA')
    def put(k, px, py, size, angle, soft=0, alpha=1.0, wash=0.0, target=None):
        s = sprites[k].resize((int(size), int(size)), Image.LANCZOS).rotate(angle, Image.BICUBIC, expand=True)
        if wash: s = Image.merge('RGBA', [*Image.blend(s.convert('RGB'), Image.new('RGB', s.size, (255, 246, 250)), wash).split(), s.getchannel('A')])
        if soft: pad = int(soft * 3); q = Image.new('RGBA', (s.width + pad * 2, s.height + pad * 2)); q.paste(s, (pad, pad)); s = q.convert('RGBa').filter(ImageFilter.GaussianBlur(soft)).convert('RGBA')
        if alpha < 1: s.putalpha(s.getchannel('A').point(lambda v: int(v * alpha)))
        paste(target or im, s, int(px - s.width / 2), int(py - s.height / 2))
    def paste(t, s, px, py):
        box = (max(0, -px), max(0, -py), min(s.width, t.width - px), min(s.height, t.height - py))
        if box[2] > box[0] and box[3] > box[1]: t.alpha_composite(s.crop(box), (max(0, px), max(0, py)))
    U = H / 1080; many = len(sprites)
    for _ in range(46):                                          # the tree far behind, out of focus
        t = g.uniform(0, 1); put(g.integers(many), W * (.02 + .50 * t ** 1.5) + g.normal(0, 50) * U, H * (.05 + .20 * t) * g.uniform(.1, 1.5), g.uniform(90, 200) * U, g.uniform(0, 360), g.uniform(7, 15) * U, .60, .35)
    for _ in range(26): put(g.integers(many), W * g.uniform(-.02, .40), H * g.uniform(.82, 1.05), g.uniform(120, 240) * U, g.uniform(0, 360), g.uniform(9, 17) * U, .60, .30)
    P = lambda *q: [(a * U, b * U) for a, b in q]
    limbs = [(P((-60, 905), (70, 812), (118, 690), (108, 540), (160, 380), (290, 236), (450, 150), (640, 118)), 64, 9), (P((120, 470), (60, 360), (50, 230), (110, 90), (90, -30)), 24, 9), (P((290, 236), (360, 120), (470, 50), (600, 26)), 17, 4), (P((640, 118), (800, 128), (930, 90)), 9, 3), (P((112, 620), (210, 700), (300, 830), (420, 902)), 24, 5), (P((210, 700), (290, 706), (360, 740)), 9, 3), (P((450, 150), (540, 210), (600, 280)), 10, 3)]
    lines = [branch(im, p, a * U, b * U) for p, a, b in limbs]
    shadows = Image.new('RGBA', im.size, (0, 0, 0, 0)); front = Image.new('RGBA', im.size, (0, 0, 0, 0))
    for c, crowd, near, far in ((lines[0], 74, 128, 66), (lines[1], 30, 120, 80), (lines[2], 17, 92, 56), (lines[3], 13, 78, 44), (lines[4], 30, 122, 62), (lines[5], 8, 80, 52), (lines[6], 9, 80, 50)):
        for i in range(crowd):
            t = (i + g.uniform(0, 1)) / crowd; q = c[min(len(c) - 1, int(t * len(c)))]; size = (near + (far - near) * t) * g.uniform(.72, 1.20) * U; put(g.integers(many) if g.random() < .88 else many - 1, q[0] + g.normal(0, 44) * U, q[1] + g.normal(0, 40) * U, size, g.uniform(0, 360), target=front)
    a = front.getchannel('A').filter(ImageFilter.GaussianBlur(9 * U)); s = Image.new('RGBA', im.size, (196, 120, 166, 0)); s.putalpha(ImageChops.offset(a, int(7 * U), int(13 * U)).point(lambda v: int(v * .34))); im.alpha_composite(s); im.alpha_composite(front)
    return im.convert('RGB')


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    kinds = [(3, 1, 1, 0), (5, 1, .72, .5), (8, 1, .86, -1), (11, .94, .60, 2.2), (14, 1, .94, 0), (21, .30, 1, 0)]
    sprites = [picture(blossom(420, *k)) for k in kinds]
    if '--sprites' in sys.argv:
        sheet = Image.new('RGB', (1260, 840), 'white')
        for i, s in enumerate(sprites): sheet.paste(s, (i % 3 * 420, i // 3 * 420), s)
        sheet.save(sys.argv[-1]); sys.exit()
    backdrop(1920, 1080, sprites).save(OUT / 'backdrop.jpg', quality=93, subsampling=0)
    strip = Image.new('RGBA', (128 * 8, 128))
    for i in range(8): strip.paste(picture(blossom(512, 3, .08 + .92 * i / 7)).resize((128, 128), Image.LANCZOS), (i * 128, 0))
    strip.save(OUT / 'switch.png', optimize=True)
    loose = Image.new('RGBA', (512, 128))
    for i, (tilt, reach) in enumerate(((1, 1), (.6, .95), (.36, 1), (.75, .7))):
        one = np.zeros((512, 512, 4), np.float32); petal(one, -np.pi / 2, .92, .38, 40 + i, reach, (-1) ** i * (i % 2), tilt); box = picture(one); b = box.getbbox(); s = box.crop(b); k = 116 / max(s.size); s = s.resize((max(1, int(s.width * k)), max(1, int(s.height * k))), Image.LANCZOS); loose.paste(s, (i * 128 + (128 - s.width) // 2, (128 - s.height) // 2))
    loose.save(OUT / 'petals.png', optimize=True)
