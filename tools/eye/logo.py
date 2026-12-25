"""The Discord picture: the eye in a white lace bonnet with a glass butterfly. Run from the project folder after render.py."""
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter as blur
from render import compose

N = 2048
y, x = (np.mgrid[0:N, 0:N].astype(np.float32) + .5) / N * 2 - 1
r = np.hypot(x, y); th = np.arctan2(y, x)
smooth = lambda a, b, v: (lambda t: t * t * (3 - 2 * t))(np.clip((v - a) / (b - a), 0, 1))
rng = np.random.default_rng(5)
img = np.full((N, N), .8, np.float32)              # light, so the cut-out edge has no dark rim
seen = np.zeros((N, N), np.float32)                  # what is not see-through

def ruffle(img, inner, outer, folds, seed, eyelets):
    """One ring of pleated cloth whose edge waves and carries a row of small holes."""
    global seen
    g = np.random.default_rng(seed); warp = sum(g.uniform(.05, .16) * np.sin(k * th + g.uniform(0, 6.28)) for k in range(2, 7))
    p = folds * (th + warp * .35) + g.uniform(0, 6.28)
    wave = np.cos(p); scallop = np.abs(np.sin(p * 1.5))
    edge = outer + .020 * wave + .017 * scallop
    along = np.clip((r - inner) / (edge - inner), 0, 1)
    mask = smooth(.0035, -.0035, r - edge) * smooth(-.004, .004, r - inner)
    crease = np.exp(-((1 - wave) / .16)) * (1 - along * .75)
    light = .91 + .13 * wave * (.35 + .65 * along) - .34 * crease + .05 * np.sin(p * 5 + 2 * np.sin(p)) * (1 - along)
    light *= .60 + .40 * smooth(0, .40, along)
    light *= .90 + .12 * np.clip(-(x * .5 + y * .85), -1, 1)
    hem = np.exp(-((r - edge + .020) / .0035) ** 2); light -= .20 * hem
    if eyelets:
        q = (p * 1.5 / np.pi) % 1 - .5; hole = np.hypot(q * np.pi / 1.5 / folds * r, r - edge + .044)
        light = light * (1 - .62 * smooth(.0095, .0065, hole)) + .10 * np.exp(-((hole - .012) / .003) ** 2)
    shadow = blur(mask, 16) * .75
    img = img * (1 - np.clip(np.roll(shadow, 14, 0), 0, 1) * (1 - mask) * seen)
    seen = np.maximum(seen, np.maximum(mask, smooth(.004, -.004, r - inner)))
    return img * (1 - mask) + np.clip(light, 0, 1) * mask

img = ruffle(img, .60, .955, 19, 1, True)
img = ruffle(img, .56, .850, 23, 2, True)
img = ruffle(img, .52, .745, 27, 3, False)
# porcelain in the middle, sunk into the lace
disc = smooth(.003, -.003, r - .655)
img = img * (1 - np.clip(np.roll(blur(disc, 22), 10, 0) * .7, 0, 1) * (1 - disc))
eye = compose('assets-eye', 22).convert('L').crop((60, 0, 900, 640))
w = int(N * .69); h = int(w * 640 / 840); page = Image.new('L', (N, N), 255); page.paste(eye.resize((w, h), Image.LANCZOS), ((N - w) // 2, (N - h) // 2 - int(N * .012)))
face = np.asarray(page, np.float32) / 255 * (1 - .20 * smooth(.47, .655, r))
img = img * (1 - disc) + face * disc
base = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8)).convert('RGB')

def wing(points, veins, root):
    """A glass wing: clear in the middle, bright at the rim and along the veins."""
    def curve(p):
        p = np.array(p, float); n = len(p); out = []
        for i in range(n):
            a, b, c, d = p[i - 1], p[i], p[(i + 1) % n], p[(i + 2) % n]
            for t in np.linspace(0, 1, 24, endpoint=False): out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
        return [tuple(q) for q in out]
    outline = curve(points); fill = Image.new('L', (N, N)); ImageDraw.Draw(fill).polygon(outline, fill=255)
    f = np.asarray(fill.filter(ImageFilter.GaussianBlur(2)), np.float32) / 255; rim = np.clip(f - blur(f, 22), 0, 1) * 1.7
    lines = Image.new('L', (N, N)); d = ImageDraw.Draw(lines); d.line(outline + outline[:1], fill=255, width=9, joint='curve')
    for v in veins:
        c = np.array([root, v[0], v[1]], float); pts = [tuple((1 - t) ** 2 * c[0] + 2 * t * (1 - t) * c[1] + t * t * c[2]) for t in np.linspace(0, 1, 40)]; d.line(pts, fill=230, width=6, joint='curve')
    l = np.asarray(lines.filter(ImageFilter.GaussianBlur(1.2)), np.float32) / 255 * np.maximum(f, np.asarray(lines, np.float32) / 255 * .9)
    return f, rim, l

arr = np.asarray(base, np.float32) / 255
cx, cy = 1415, 1500
def P(*q): return [(cx + a * 1.12, cy + b * 1.12) for a, b in q]
wings = [
    (P((0, 0), (60, -150), (190, -330), (350, -400), (400, -330), (330, -150), (170, -20)), [P((90, -170), (330, -385)), P((130, -140), (385, -320)), P((140, -90), (330, -170))]),
    (P((0, 0), (-70, -120), (-210, -230), (-370, -250), (-400, -180), (-290, -50), (-120, 10)), [P((-110, -130), (-360, -240)), P((-130, -90), (-385, -175)), P((-120, -40), (-280, -60))]),
    (P((0, 10), (120, 0), (260, 50), (290, 150), (200, 200), (70, 120)), [P((120, 30), (275, 90)), P((100, 60), (215, 185))]),
    (P((0, 10), (-110, 10), (-230, 70), (-230, 160), (-140, 190), (-40, 110)), [P((-100, 40), (-225, 110)), P((-80, 70), (-150, 180))]),
]
for pts, veins in wings:
    f, rim, l = wing(pts, veins, (cx, cy)); seen = np.maximum(seen, np.maximum(f, l)); shade = np.clip(np.roll(blur(f, 20), (22, 8), (0, 1)) * .42 * (1 - f), 0, 1)[..., None]
    arr = arr * (1 - shade)
    tint = np.array([.80, .84, .90], np.float32); body = (f * .50)[..., None]; arr = arr * (1 - body) + tint * body
    dark = np.clip(np.roll(l, (4, 3), (0, 1)) * .55, 0, 1)[..., None]; arr = arr * (1 - dark) + .18 * dark
    add = np.clip(l * .95 + rim * .55, 0, 1)[..., None]; arr = arr * (1 - add) + add
b = Image.new('L', (N, N)); d = ImageDraw.Draw(b); d.ellipse((cx - 15, cy - 80, cx + 15, cy + 130), fill=255); d.ellipse((cx - 21, cy - 112, cx + 21, cy - 66), fill=255)
for s in (-1, 1): d.line([(cx + s * (6 + 70 * t ** 1.6), cy - 100 - 130 * t) for t in np.linspace(0, 1, 20)], fill=255, width=6)
b = np.asarray(b.filter(ImageFilter.GaussianBlur(1.5)), np.float32)[..., None] / 255; arr = arr * (1 - b) + .05 * b; seen = np.maximum(seen, b[..., 0])
glow = blur(np.clip(arr[..., 0] - .75, 0, 1), 26)[..., None] * .22; arr = np.clip(arr + glow, 0, 1)
arr[..., 0] *= .985; arr[..., 1] *= .99                    # a breath of cold silver
out = Image.fromarray((np.clip(np.dstack([arr, seen]), 0, 1) * 255).astype(np.uint8), 'RGBA').resize((1024, 1024), Image.LANCZOS); out.save('packaging/common/discord-eye.png', optimize=True)
