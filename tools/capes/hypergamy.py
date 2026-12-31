"""The Hypergamy cape: the chart, drawn anew for the shape of a cape. Run from the project folder.

A cape is seen about as large as a thumb, so the lines are thicker than in the chart and its small print is left out.
Laid out as the game lays out its own capes: 64 by 32, the outside at 1, 1 and 10 by 16 large.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

OUT = Path('client/common/resources/assets/flipperv2/textures/cosmetics')
SS = 16
W, H = 160 * SS, 256 * SS
RED, BLUE, BLACK, WHITE = (190, 30, 52), (18, 164, 220), (12, 12, 12), (255, 255, 255)
face = Image.new('RGB', (W, H), WHITE)
d = ImageDraw.Draw(face)
s = lambda *v: [round(x * SS) for x in v]

def man(x, y, ink):
    d.ellipse(s(x - 2.2, y, x + 2.2, y + 4.4), fill=ink)
    d.rounded_rectangle(s(x - 4.6, y + 5, x + 4.6, y + 7.6), SS, fill=ink)
    for a, b, low in ((-4.6, -3.2, 12.6), (3.2, 4.6, 12.6), (-2.6, 2.6, 12), (-2.6, -.35, 20), (.35, 2.6, 20)): d.rectangle(s(x + a, y + 6, x + b, y + low), fill=ink)

def woman(x, y, ink):
    d.ellipse(s(x - 2.1, y, x + 2.1, y + 4.2), fill=ink)
    d.rounded_rectangle(s(x - 3.8, y + 5, x + 3.8, y + 7.4), SS, fill=ink)
    for a, b, top, low in ((-3.8, -2.6, 6, 12.4), (2.6, 3.8, 6, 12.4), (-1.6, -.3, 14, 20), (.3, 1.6, 14, 20)): d.rectangle(s(x + a, y + top, x + b, y + low), fill=ink)
    d.polygon(s(x - 1.9, y + 6, x + 1.9, y + 6, x + 1.5, y + 9, x + 3.7, y + 15.4, x - 3.7, y + 15.4, x - 1.5, y + 9), fill=ink)

def arrow(x0, y0, x1, y1, ink):
    d.line(s(x0, y0, x1, y1), fill=ink, width=round(.85 * SS))

font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 100)
box = font.getbbox('HYPERGAMY'); word = Image.new('L', (box[2] - box[0], box[3] - box[1]), 0)
ImageDraw.Draw(word).text((-box[0], -box[1]), 'HYPERGAMY', font=font, fill=255)
word = word.resize(s(132, 18), Image.LANCZOS)
face.paste(BLACK, s(14, 9), word)
d.rectangle(s(8, 31, 152, 32.6), fill=BLACK)
row = lambda i: 39 + i * 21.3
MEN, HER, HIM, WOMEN = 11, 69, 91, 149
for i in range(10):
    for j in range(max(0, i - (2 if i == 2 else 1)), min(9, i + 2) + 1): arrow(MEN + 7, row(i) + 10, HER - 8, row(j) + 10, RED)
    for j in range(3): arrow(WOMEN - 6, row(i) + 10, HIM + 9, row(j) + 10, BLUE)
for i in range(10):
    x, y = HER - 5, row(i) + 10; d.polygon(s(x, y, x - 5, y - 2.8, x - 5, y + 2.8), fill=RED)
    if i < 3: x = HIM + 6; d.polygon(s(x, y, x + 5, y - 2.8, x + 5, y + 2.8), fill=BLUE)
    man(MEN, row(i), RED); woman(HER, row(i), BLACK); man(HIM, row(i), BLACK); woman(WOMEN, row(i), BLUE)

for size in (1024, 512):
    k = size // 64
    cape = Image.new('RGB', (size, size // 2), WHITE)
    cape.paste(face.resize((10 * k, 16 * k), Image.LANCZOS), (k, k))
    cape.save(OUT / f'cape-hypergamy-{size}.png', optimize=True)
