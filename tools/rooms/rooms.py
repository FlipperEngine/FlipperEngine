"""The pictures behind the plain menus, Behind Glass and Late Night. Run from the project folder with the two pictures, each made four times larger by Real-ESRGAN
(realesrgan-x4plus-anime): rooms.py <behind glass> <late night>
"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

OUT = Path('client/common/resources/assets/flipperv2/textures/rooms'); OUT.mkdir(parents=True, exist_ok=True)
SIZE = (2560, 1440)


def save(im, name, dither=0):
    a = np.asarray(im, np.float32)
    # A trace of grain, or the soft shades of a dark room turn into steps.
    if dither: a = a + np.random.default_rng(5).normal(0, dither, a.shape[:2])[..., None]
    im = Image.fromarray((a.clip(0, 255) + .5).astype(np.uint8)); im.save(OUT / f'{name}.jpg', quality=93, subsampling=0, optimize=True)
    im.resize((256, 144), Image.LANCZOS).save(OUT / f'{name}-thumb.jpg', quality=92)


# It came pressed into a square; it was as wide as a screen.
glass = Image.open(sys.argv[1]).convert('L').resize(SIZE, Image.LANCZOS).point(lambda v: 255 if v > 247 else v)
save(glass.convert('RGB'), 'behind-glass')

night = Image.open(sys.argv[2]).convert('RGB'); w, h = night.size; top, low = round(h * 9 / 414), round(h * 8 / 414)      # bars above and below
tall = h - top - low; wide = round(tall * 16 / 9); left = (w - wide) // 2
save(night.crop((left, top, left + wide, h - low)).resize(SIZE, Image.LANCZOS), 'late-night', .9)
