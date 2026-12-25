"""Draws the small eye that opens as a switch in the menu, and a soft-edged dot. Run from the project folder.

The pictures are white, so the menu can draw them in any colour; the glint in the eye is a hole.
"""
from math import cos, pi, radians, sin
from PIL import Image, ImageDraw

OUT = 'client/common/resources/assets/flipperv2/textures/gui/'
FRAMES, SIZE, SS = 12, 128, 8


def frame(opened, angry):
    n = SIZE * SS; im = Image.new('L', (n, n), 0); d = ImageDraw.Draw(im); w = n * .86; x0 = (n - w) / 2; y0 = n * .53; slant = w * .15 * opened * angry

    def upper(u): return y0 + sin(pi * u) * w * (.17 - .47 * opened * (1 - .55 * u * angry)) + slant * (u - .35)
    def lower(u): return y0 + sin(pi * u) * w * .17 * (1 + .25 * opened) + slant * (u - .35)
    def line(f, middle, ends):
        for i in range(601):
            u = i / 600; r = w * (ends + (middle - ends) * sin(pi * u)) / 2; x = x0 + w * u; y = f(u); d.ellipse((x - r, y - r, x + r, y + r), fill=255)
    if opened > .05:
        shape = [(x0 + w * i / 80, upper(i / 80)) for i in range(81)] + [(x0 + w * i / 80, lower(i / 80)) for i in range(80, -1, -1)]
        white = Image.new('L', (n, n), 0); ImageDraw.Draw(white).polygon(shape, fill=255)
        r = w * .215; cx = n / 2; cy = y0 - w * .045 * opened; ball = Image.new('L', (n, n), 0); b = ImageDraw.Draw(ball); b.ellipse((cx - r, cy - r, cx + r, cy + r), fill=255)
        g = r * .27; b.ellipse((cx - r * .38 - g, cy - r * .32 - g, cx - r * .38 + g, cy - r * .32 + g), fill=0)
        im.paste(255, mask=Image.composite(ball, Image.new('L', (n, n), 0), white)); d = ImageDraw.Draw(im); line(upper, .060, .028)
    line(lower, .062 - .022 * opened, .028)
    lid = upper if opened > .05 else lower; up = 1 if opened <= .36 else -1; long = w * .135 * abs(1 - 2 * min(1, opened * 1.4))
    for i in range(5):
        u = .15 + .175 * i; t = radians((u - .5) * 85); x = x0 + w * u; y = lid(u); r = w * .019; steps = 40
        for k in range(steps + 1):
            q = k / steps; px, py, pr = x + sin(t) * long * q, y + up * cos(t) * long * q, r * (1 - .45 * q); d.ellipse((px - pr, py - pr, px + pr, py + pr), fill=255)
    return im.resize((SIZE, SIZE), Image.LANCZOS)


for name, angry in (('switch', 0), ('switch-angry', 1)):
    strip = Image.new('RGBA', (FRAMES * SIZE, SIZE), (255, 255, 255, 0))
    for i in range(FRAMES): strip.paste(Image.merge('RGBA', [Image.new('L', (SIZE, SIZE), 255)] * 3 + [frame(i / (FRAMES - 1), angry)]), (i * SIZE, 0))
    strip.save(OUT + name + '.png', optimize=True)
big = Image.new('L', (1024, 1024), 0); ImageDraw.Draw(big).ellipse((32, 32, 992, 992), fill=255)
Image.merge('RGBA', [Image.new('L', (64, 64), 255)] * 3 + [big.resize((64, 64), Image.LANCZOS)]).save(OUT + 'dot.png', optimize=True)
