"""Copies the rendered eye to where the injector and the client load it from. Run from the project folder after render.py."""
from pathlib import Path
from shutil import copy
from PIL import Image

SOURCE = Path('assets-eye')
INJECTOR = Path('injector/resources/eye')
CLIENT = Path('client/common/resources/assets/flipperv2/textures/eye')


ANGRY = Path('assets-eye-angry')         # render.py assets-eye-angry --angry


def put(source, name, width, height, folder=SOURCE):
    image = Image.open(folder / f'{source}.png').convert('RGBA')
    image.resize((width, height), Image.LANCZOS).save(CLIENT / f'{name}.png', optimize=True)
    image.resize((width // 2, height // 2), Image.LANCZOS).save(CLIENT / f'small-{name}.png', optimize=True)


for folder in (INJECTOR, CLIENT):
    folder.mkdir(parents=True, exist_ok=True)
for old in ('iris', 'small-iris'):
    (CLIENT / f'{old}.png').unlink(missing_ok=True)
for picture in SOURCE.glob('*.png'):
    if picture.stem not in ('lens', 'pupil'):
        copy(picture, INJECTOR)
for folder, prefix in ((SOURCE, ''), (ANGRY, 'angry-')):
    for index, frame in enumerate([*range(0, 30, 2), 29]):
        put(f'lids-{frame:02d}', f'{prefix}lids-{index:02d}', 768, 512, folder)
    for name in ('ball', 'gloss'):
        put(name, prefix + name, 768, 512, folder)
    for name in ('lens', 'pupil'):
        put(name, prefix + name, 512, 512, folder)

# The same eye, wide open in a white disc, as window icon and as the mark in the player list
from PIL import ImageDraw
from render import FRAMES, compose

big = compose(str(SOURCE), FRAMES - 3).crop((90, 0, 800, 640)).resize((1024, 923), Image.LANCZOS)
disc = Image.new('L', (1024, 1024), 0)
ImageDraw.Draw(disc).ellipse((4, 4, 1019, 1019), fill=255)
icon = Image.new('RGBA', (1024, 1024), 'white')
icon.paste(big, (0, 50))
icon.putalpha(disc)
for size in (16, 32, 48, 64, 128, 256, 512):
    icon.resize((size, size), Image.LANCZOS).save(f'injector/resources/mark/mark-{size}.png')
icon.resize((256, 256), Image.LANCZOS).save('client/common/resources/assets/flipperv2/textures/gui/mark.png')
