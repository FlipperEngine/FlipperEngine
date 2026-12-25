"""The white lily: makes every picture of the White Lily menu and of the cape from lily-master.jpg. Run from the project folder.

The petals of the flower that falls and opens are cut out of the picture itself.
"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

HERE = Path(__file__).parent
TEXTURES = Path('client/common/resources/assets/flipperv2/textures')
MASTER = Image.open(HERE / 'lily-master.jpg').convert('L')
S = MASTER.width / 1302                                       # outlines below are in pixels of the first, small picture

# The two petals of the flower that nothing lies over: outline, base, tip
PETALS = [
    ([(828, 256), (828, 300), (829, 335), (839, 362), (861, 392), (885, 422), (907, 447), (925, 468), (927, 440), (930, 419), (943, 402), (962, 381), (981, 358), (992, 338), (1000, 317), (1006, 294),
      (1012, 268), (1021, 235), (1031, 200), (1037, 170), (1040, 146), (1044, 130), (1049, 111), (1048, 96), (1042, 85), (1034, 81), (1026, 81), (1019, 76), (1008, 74), (990, 76), (970, 82), (950, 89),
      (931, 101), (916, 119), (903, 141), (891, 161), (872, 183), (854, 205), (842, 230)], (925, 468), (1030, 82)),
    ([(979, 432), (975, 412), (985, 392), (994, 365), (1000, 338), (1003, 315), (1010, 291), (1021, 268), (1036, 254), (1058, 244), (1080, 235), (1100, 232), (1125, 229), (1150, 219), (1168, 211),
      (1185, 211), (1210, 215), (1233, 225), (1246, 238), (1249, 248), (1243, 250), (1231, 248), (1215, 255), (1200, 269), (1185, 292), (1168, 314), (1150, 334), (1125, 349), (1100, 360), (1070, 372),
      (1045, 384), (1028, 399), (1018, 414), (1000, 427)], (975, 432), (1249, 242)),
]


def round_curve(points, many=12):
    p = np.array(points, float); n = len(p); out = []
    for i in range(n):
        a, b, c, d = p[i - 1], p[i], p[(i + 1) % n], p[(i + 2) % n]
        for t in np.linspace(0, 1, many, endpoint=False):
            out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(out)


def cut(petal):
    """A petal on its own, standing on its base in the middle of the lower edge, tip up."""
    outline, base, tip = petal; q = round_curve(outline) * S; lo = q.min(0) - 6; hi = q.max(0) + 6
    box = tuple(int(v) for v in (*np.floor(lo), *np.ceil(hi))); grey = MASTER.crop(box)
    k = 4; mask = Image.new('L', (grey.width * k, grey.height * k)); ImageDraw.Draw(mask).polygon([tuple(v) for v in (q - box[:2]) * k], fill=255)
    mask = mask.resize(grey.size, Image.LANCZOS)
    g = np.asarray(grey, np.float32) / 255; a = np.asarray(mask, np.float32) / 255
    # A line along the edge, or it would melt into a white room; the light falls from the left.
    soft = np.asarray(mask.filter(ImageFilter.GaussianBlur(2.2 * S)), np.float32) / 255; rim = np.clip(1 - (soft - .5) * 2.3, 0, 1) ** 1.6
    g = g * (1 - .62 * rim); im = Image.fromarray((np.dstack([g, g, g, a]).clip(0, 1) * 255).astype(np.uint8), 'RGBA')
    b = np.array(base) * S - box[:2]; t = np.array(tip) * S - box[:2]; long = np.hypot(*(t - b)); angle = np.arctan2(t[0] - b[0], b[1] - t[1])
    size = 1024; c, s = np.cos(angle), np.sin(angle); z = long / (size * .94)       # target -> source
    data = (z * c, -z * s, b[0] - z * (c * size / 2 - s * size * .97), z * s, z * c, b[1] - z * (s * size / 2 + c * size * .97))
    return im.convert('RGBa').transform((size, size), Image.AFFINE, data, Image.BICUBIC).convert('RGBA')


def place(canvas, petal, angle, long, wide, at=(.5, .5), dark=0.0, shadow=.55):
    """The petal with its base at a place, turned by an angle in degrees (0 is up), long and wide as parts of the canvas."""
    n = canvas.width; size = petal.width; r = np.radians(angle); c, s = np.cos(r), np.sin(r); kx = wide * n / size; ky = long * n / (size * .94)
    data = (c / kx, s / kx, size / 2 - (c * at[0] * n + s * at[1] * n) / kx, -s / ky, c / ky, size * .97 - (-s * at[0] * n + c * at[1] * n) / ky)
    p = petal.convert('RGBa').transform((n, n), Image.AFFINE, data, Image.BICUBIC).convert('RGBA')
    if dark: g = p.convert('RGB').point(lambda v: int(v * (1 - dark))); g.putalpha(p.getchannel('A')); p = g
    a = p.getchannel('A'); drop = ImageChops.offset(a.filter(ImageFilter.GaussianBlur(n * .016)), int(n * .004), int(n * .012)).point(lambda v: int(v * shadow)); drop = ImageChops.multiply(drop, canvas.getchannel('A'))
    dim = Image.new('RGBA', canvas.size, (20, 20, 22, 0)); dim.putalpha(drop); canvas.alpha_composite(dim); canvas.alpha_composite(p)


def lily(n, open_, petals, turn=0.0):
    """The flower from the front; open_ 0 is a shut bud, 1 wide open."""
    im = Image.new('RGBA', (n, n)); o = open_; a, b = petals; flip = [p.transpose(Image.FLIP_LEFT_RIGHT) for p in petals]
    base = (.5, .5 + .42 * (1 - o)); long = .80 - .30 * o
    order = [(180, a, 1), (60, b, 1), (-60, flip[1], 1), (0, b, 0), (120, flip[0], 0), (-120, a, 0)]
    for goal, petal, back in order:
        spread = (goal + turn) * (.07 + .93 * o ** .8)
        reach = 1 - .25 * abs(np.sin(np.radians(goal))) * (1 - o)
        if goal == 180: spread = goal + turn; reach = max(.02, (o - .45) / .55)      # it points at the viewer first
        place(im, petal, spread, long * reach * (.95 if back else 1), (.40 if petal in (a, flip[0]) else .44) * (.95 + .05 * o), base, .10 * back + .04)
    k = np.clip((o - .35) / .65, 0, 1)
    if k > 0:
        big = 4; t = Image.new('RGBA', (n * big // 2, n * big // 2)); m = t.width; d = ImageDraw.Draw(t); q = lambda x, y: (x * m, y * m)
        throat = Image.new('L', (n, n)); ImageDraw.Draw(throat).ellipse([n * (base[0] - .05), n * (base[1] - .05), n * (base[0] + .05), n * (base[1] + .05)], fill=int(235 * k)); throat = ImageChops.multiply(throat.filter(ImageFilter.GaussianBlur(n * .022)), im.getchannel('A'))
        dark = Image.new('RGBA', (n, n), (12, 12, 14, 0)); dark.putalpha(throat); im.alpha_composite(dark)
        for i in range(7):
            w = np.radians(i / 6 * 300 - 150 + turn + 14); r = (.235 if i != 3 else .285) * k; ex, ey = base[0] + np.sin(w) * r, base[1] - np.cos(w) * r; bx, by = base[0] + np.sin(w - .55) * r * .5, base[1] - np.cos(w - .55) * r * .5
            pts = [((1 - v) ** 2 * base[0] + 2 * v * (1 - v) * bx + v * v * ex, (1 - v) ** 2 * base[1] + 2 * v * (1 - v) * by + v * v * ey) for v in np.linspace(0, 1, 240)]
            for j, (x, y) in enumerate(pts): rr = .0060 - .002 * j / 239; d.ellipse([*q(x - rr, y - rr), *q(x + rr, y + rr)], fill=(16, 16, 18, 255))
            along = np.arctan2(pts[-1][1] - pts[-9][1], pts[-1][0] - pts[-9][0]) + 1.15
            for v in np.linspace(-1, 1, 30): x, y = ex + np.cos(along) * v * .034, ey + np.sin(along) * v * .034; rr = .0125 * (1 - v * v * .72); d.ellipse([*q(x - rr, y - rr), *q(x + rr, y + rr)], fill=(8, 8, 9, 255))
        im.alpha_composite(t.resize((n, n), Image.LANCZOS))
    return im


def small(im, size):
    return im.convert('RGBa').resize((size, size), Image.LANCZOS).convert('RGBA')


def firm(im):
    """Small pictures lose their lines; this brings them back."""
    g, a = im.convert('L'), im.getchannel('A'); g = g.point(lambda v: int(255 * (v / 255) ** 1.35)); return Image.merge('RGBA', (g, g, g, a.point(lambda v: min(255, int(v * 1.15)))))


if __name__ == '__main__':
    petals = [cut(p) for p in PETALS]
    if '--look' in sys.argv:
        sheet = Image.new('RGB', (1800, 900), (246, 246, 247))
        for i, p in enumerate(petals): q = small(p, 450); sheet.paste(q, (i * 450, 0), q)
        for i, o in enumerate((0, .3, .55, .8)): q = small(lily(900, o, petals), 450); sheet.paste(q, (i * 450, 450), q)
        q = small(lily(900, 1, petals), 450); sheet.paste(q, (900, 0), q); q = small(lily(900, 1, petals, 25), 450); sheet.paste(q, (1350, 0), q); sheet.save(sys.argv[-1]); sys.exit()

    def save(im, name): (TEXTURES / name).parent.mkdir(parents=True, exist_ok=True); im.save(TEXTURES / name, **({'quality': 92} if name.endswith('jpg') else {'optimize': True}))

    W, H = MASTER.size; wide = H * 16 / 9                      # her eye stays in the middle, where the ring turns around it
    save(MASTER.crop((0, 0, round(wide), H)).resize((2560, 1440), Image.LANCZOS), 'flowers/lily-backdrop.jpg')
    for name in ('lily-', ''): save(Image.open(TEXTURES / f'flowers/{name}backdrop.jpg').resize((256, 144), Image.LANCZOS), f'flowers/{name}thumb.jpg')
    # Small ones are cut from their own size: the game would skip most of a large picture and leave noise.
    strip = Image.new('RGBA', (64 * 8, 64))
    for i in range(8): strip.paste(firm(small(lily(1000, i / 7, petals), 64)), (i * 64, 0))
    save(small(lily(1200, 1, petals), 256), 'flowers/lily.png')
    save(strip, 'flowers/lily-switch.png')
    loose = Image.new('RGBA', (512, 128))
    for i, (petal, thin) in enumerate(((petals[0], 1), (petals[1], 1), (petals[0].transpose(Image.FLIP_LEFT_RIGHT), .45))):
        q = petal.crop(petal.getbbox()).convert('RGBa'); k = 122 / q.height; q = q.resize((max(1, round(q.width * k * thin)), 122), Image.LANCZOS).convert('RGBA'); loose.paste(q, (i * 128 + (128 - q.width) // 2, 3))
    loose.paste(small(lily(1000, 1, petals, 12), 128), (384, 0)); save(loose, 'flowers/lily-petals.png')
    save(firm(loose.convert('RGBa').resize((224, 56), Image.LANCZOS).convert('RGBA')), 'flowers/lily-petals-small.png')

    # The cape, laid out as the game lays out its own: 64 by 32, the outside at 1, 1 and 10 by 16 large, everything else dark lining
    whole = MASTER.crop((140 * S, 0, 140 * S + H * 16 // 10, H)).rotate(-90, expand=True); part = MASTER.crop((420 * S, 0, 420 * S + H * 10 // 16, H))
    for name, face in (('sideways', whole), ('upright', part)):
        for size in (1024, 512):
            k = size // 64; cape = Image.new('L', (size, size // 2), 26); cape.paste(face.resize((10 * k, 16 * k), Image.LANCZOS), (k, k)); save(cape, f'cosmetics/cape-{name}-{size}.png')
