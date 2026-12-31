"""Paints the eye of the menu: iris.png and veins.png, both unrolled. Across is the angle (half of the way round, it repeats), down is from the pupil outwards."""
import math, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

random.seed(11)
W, H, S = 2048, 384, 2


def layer():
    image = Image.new("L", (W * S, H * S), 0)
    return image, ImageDraw.Draw(image)


def path(draw, points, light, width):
    # Three times, so that it goes on at the other side.
    for shift in (-W * S, 0, W * S):
        draw.line([(x * S + shift, y * S) for x, y in points], fill=light, width=max(1, round(width * S)), joint="curve")


def blur(image, by):
    wide = Image.new("L", (W * S + 400, H * S))
    wide.paste(image, (200, 0))
    wide.paste(image.crop((W * S - 200, 0, W * S, H * S)), (0, 0))
    wide.paste(image.crop((0, 0, 200, H * S)), (W * S + 200, 0))
    return wide.filter(ImageFilter.GaussianBlur(by * S)).crop((200, 0, W * S + 200, H * S))


def array(image):
    return np.asarray(image, dtype=np.float32) / 255.0


def wave(x, seed):
    r = random.Random(seed)
    return sum(math.sin(2 * math.pi * x / W * k + r.random() * 7) / k ** 0.6 for k in (3, 5, 9, 14, 23, 37)) / 3.2


def fibres(draw, count, top, bottom, light, width, sway):
    for _ in range(count):
        x = random.random() * W
        a, b = top(x) + random.uniform(-6, 10), bottom(x) * random.uniform(0.72, 1.0)
        lean, bend, turn, fast = random.gauss(0, sway), random.uniform(1, 5), random.random() * 7, random.uniform(3, 6)
        steps = 14
        points = [(x + lean * t + bend * math.sin(turn + t * fast), a + (b - a) * t) for t in (i / steps for i in range(steps + 1))]
        path(draw, points, round(255 * random.uniform(*light)), random.uniform(*width))


# The frill the inner zone ends in
def frill(x):
    return H * (0.25 + 0.05 * wave(x, 1) + 0.028 * abs(math.sin(2 * math.pi * x / W * 31 + 2 * wave(x, 2))))


deep, d = layer()
fibres(d, 1300, lambda x: 0, lambda x: H * 0.97, (0.18, 0.55), (1.0, 3.2), 9)
deep = array(blur(deep, 0.8))

front, d = layer()
fibres(d, 620, frill, lambda x: H * 0.95, (0.45, 1.0), (0.7, 2.3), 12)
front = array(blur(front, 0.45))

inner, d = layer()
fibres(d, 760, lambda x: 4, lambda x: frill(x) * 1.12, (0.35, 0.95), (0.8, 2.0), 3)
inner = array(blur(inner, 0.4))

edge, d = layer()
for lift, light, width in ((0, 230, 3.4), (7, 120, 2.0), (-7, 110, 1.6)):
    path(d, [(x, frill(x) + lift + 3.5 * wave(x * 5 % W, 3 + lift)) for x in range(0, W + 1, 4)], light, width)
edge = array(blur(edge, 1.3))

# Hollows between the fibres
holes, d = layer()
for _ in range(74):
    x = random.random() * W
    y = frill(x) + abs(random.gauss(0, 1)) * H * 0.17 + 14
    w, h = random.uniform(4, 13), random.uniform(12, 40)
    lean = random.uniform(-6, 6)
    for shift in (-W, 0, W):
        d.polygon([((x + shift + dx * w + lean * dy) * S, (y + dy * h) * S) for dx, dy in ((0, -1), (0.75, -0.35), (0.9, 0.2), (0, 1), (-0.9, 0.25), (-0.7, -0.4))], fill=round(255 * random.uniform(0.5, 0.95)))
holes = array(blur(holes, 2.4))

# Folds that run around where it widens and narrows
folds, d = layer()
for _ in range(30):
    x, y, n = random.random() * W, H * random.uniform(0.52, 0.88), random.uniform(120, 420)
    path(d, [(x + n * t, y + 5 * math.sin(t * 5 + x)) for t in (i / 24 for i in range(25))], round(255 * random.uniform(0.3, 0.8)), random.uniform(1.5, 3.5))
folds = array(blur(folds, 2.2))

v = np.linspace(0, 1, H * S, dtype=np.float32)[:, None]
u = np.arange(W * S) / S
patch = np.array([wave(x, 21) for x in u], dtype=np.float32)[None, :]
light = 0.10 + 0.50 * deep
light = light * (1 - 0.55 * front) + 0.86 * front
near = np.clip((np.array([frill(x) for x in u], dtype=np.float32)[None, :] / H + 0.04 - v) / 0.06, 0, 1)
light = light * (1 - near) + near * (0.10 + 0.80 * inner + 0.15 * deep)
light = light * (1 - 0.80 * holes) + 0.42 * edge * (0.7 + 0.3 * patch)
light *= 1 - 0.34 * folds
light *= 0.92 + 0.16 * patch
# Dark at the pupil and at the white
light *= np.clip(v / 0.05, 0, 1) ** 0.7
light *= 1 - 0.94 * np.clip((v - 0.76) / 0.24, 0, 1) ** 1.5
out = Image.fromarray((np.clip(light, 0, 1) * 255).astype(np.uint8)).resize((W, H), Image.LANCZOS)
out.quantize(48).save(sys.argv[1] + "/iris.png", optimize=True)

# The white: veins that come from outside and part on their way in
W, H = 2048, 256
red, d = layer()


def vein(x, y, width, light, turn):
    while y > 26 and width > 0.35:
        n = random.uniform(4, 8)
        turn = turn * 0.88 + random.gauss(0, 0.2)
        to = (x + n * turn, y - n * random.uniform(0.35, 0.9))
        path(d, [(x, y), to], round(255 * light), width)
        x, y = to
        width *= 0.983
        light *= 0.988
        if random.random() < 0.05:
            vein(x, y, width * 0.68, light * 0.8, turn + random.choice((-1.1, 1.1)))


for _ in range(38):
    vein(random.random() * W, H + 4, random.uniform(1.0, 3.2), random.uniform(0.35, 0.9), random.gauss(0, 0.5))
red = np.maximum(array(blur(red, 0.5)), 0.5 * array(blur(red, 2.6)))
Image.fromarray((np.clip(red, 0, 1) * 255).astype(np.uint8)).resize((W, H), Image.LANCZOS).quantize(32).save(sys.argv[1] + "/veins.png", optimize=True)
