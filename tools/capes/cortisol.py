"""The Cortisol cape, made from cortisol.png. Run from the project folder.

Laid out as the game lays out its own capes: 64 by 32, the outside at 1, 1 and 10 by 16 large.
"""
from pathlib import Path
from PIL import Image, ImageChops

HERE = Path(__file__).parent
OUT = Path('client/common/resources/assets/flipperv2/textures/cosmetics')
WHITE = (255, 255, 255)

picture = Image.open(HERE / 'cortisol.png').convert('RGB')
seen = ImageChops.difference(picture, Image.new('RGB', picture.size, WHITE)).convert('L').point(lambda v: 255 if v > 8 else 0)
gauge = picture.crop(seen.getbbox())

for size in (1024, 512):
    k = size // 64
    face = Image.new('RGB', (10 * k, 16 * k), WHITE)
    wide = 10 * k - k // 2
    small = gauge.resize((wide, round(gauge.height * wide / gauge.width)), Image.LANCZOS)
    face.paste(small, ((face.width - small.width) // 2, (face.height - small.height) // 2))
    cape = Image.new('RGB', (size, size // 2), WHITE)
    cape.paste(face, (k, k))
    cape.save(OUT / f'cape-cortisol-{size}.png', optimize=True)
