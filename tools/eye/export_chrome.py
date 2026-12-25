"""Copies the chrome eye to the injector and the client and makes the icons. Run from the project folder after chrome.py assets-eye-chrome."""
import sys
from pathlib import Path
from shutil import copy
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, 'tools/eye')
from chrome import FRAMES, compose

SOURCE = Path('assets-eye-chrome')
INJECTOR = Path('injector/resources/eye')
CLIENT = Path('client/common/resources/assets/flipperv2/textures/eye')


def put(source, name, width, height):
    image = Image.open(SOURCE / f'{source}.png').convert('RGBA').convert('RGBa')
    image.resize((width, height), Image.LANCZOS).convert('RGBA').convert('LA').save(CLIENT / f'chrome-{name}.png', optimize=True)
    image.resize((width // 2, height // 2), Image.LANCZOS).convert('RGBA').convert('LA').save(CLIENT / f'small-chrome-{name}.png', optimize=True)


for old in INJECTOR.glob('*.png'):
    old.unlink()
for picture in SOURCE.glob('*.png'):
    if picture.stem != 'sheet':
        copy(picture, INJECTOR)
for index, frame in enumerate([*range(0, 30, 2), 29]):
    put(f'lids-{frame:02d}', f'lids-{index:02d}', 768, 512)
put('ball', 'ball', 768, 512)
put('gloss', 'gloss', 768, 512)
put('iris', 'lens', 512, 512)
put('pupil', 'pupil', 512, 512)

# The mark: the eye alone, tips to the edges, on a black tile whose rim catches a little light
N = 1024
y, x = (np.mgrid[0:N, 0:N].astype(np.float32) + .5) / N * 2 - 1
back = 14 + 30 * np.exp(-((x * .8) ** 2 + (y * 1.1) ** 2) * 2.4) + 8 * np.clip(-y, 0, 1)
tile = Image.fromarray(np.clip(back, 0, 255).astype(np.uint8)).convert('RGBA')
eye = Image.new('RGBA', (960, 640))
for name in ('ball', 'iris', 'pupil', 'gloss', f'lids-{20:02d}'):
    p = Image.open(SOURCE / f'{name}.png').convert('RGBA')
    if name in ('iris', 'pupil'):
        p = p.resize((483, 483), Image.LANCZOS)
        eye.alpha_composite(p, (480 - 241, 326 - 241))
    else:
        eye.alpha_composite(p)
eye = eye.crop((64, 70, 896, 530)).resize((980, 542), Image.LANCZOS)
glow = Image.new('RGBA', (N, N))
glow.alpha_composite(eye, (22, 245))
tile = Image.alpha_composite(tile, Image.blend(Image.new('RGBA', (N, N)), glow.filter(ImageFilter.GaussianBlur(36)), .45))
tile.alpha_composite(eye, (22, 245))
mask = Image.new('L', (N * 2, N * 2))
ImageDraw.Draw(mask).rounded_rectangle((0, 0, N * 2 - 1, N * 2 - 1), 460, fill=255)
rim = Image.new('L', (N * 2, N * 2))
ImageDraw.Draw(rim).rounded_rectangle((5, 5, N * 2 - 6, N * 2 - 6), 456, outline=255, width=10)
fall = Image.fromarray(np.clip(110 - 90 * (y + 1) / 2, 0, 255).astype(np.uint8))
tile.paste((255, 255, 255, 255), mask=Image.composite(fall, Image.new('L', (N, N)), rim.resize((N, N), Image.LANCZOS)))
tile.putalpha(mask.resize((N, N), Image.LANCZOS))
for size in (16, 32, 48, 64, 128, 256, 512):
    tile.resize((size, size), Image.LANCZOS).save(f'injector/resources/mark/mark-{size}.png', optimize=True)
tile.resize((256, 256), Image.LANCZOS).save('client/common/resources/assets/flipperv2/textures/gui/mark.png', optimize=True)
tile.save('packaging/common/discord-eye.png', optimize=True)
