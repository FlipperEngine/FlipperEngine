"""The pictures of the Christmas look for the client. Run from the project folder with the folder scene.py rendered 'hat' (1024 wide) and 'night' (2560 wide) into: export.py <folder>"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

IN = Path(sys.argv[1]); OUT = Path('client/common/resources/assets/flipperv2/textures')
hat = np.asarray(Image.open(IN / 'hat.png').convert('RGBA'), np.float32) / 255
# Shrunk with the colours weighed by how solid they are, or the fur gets a dark rim. The small one is for the eye in the corner of the menu.
for name, size in (('hat', (768, 576)), ('hat-small', (192, 144))):
    solid = np.dstack([hat[..., :3] * hat[..., 3:], hat[..., 3]])
    bands = [np.asarray(Image.fromarray(solid[..., i]).resize(size, Image.LANCZOS)) for i in range(4)]
    alpha = np.clip(bands[3], 0, 1); color = np.dstack(bands[:3]) / np.maximum(alpha, 1e-3)[..., None]
    out = (np.dstack([np.clip(color, 0, 1), alpha]) * 255 + .5).astype(np.uint8); out[out[..., 3] == 0] = (225, 218, 210, 0)
    (OUT / 'christmas').mkdir(parents=True, exist_ok=True); Image.fromarray(out).save(OUT / 'christmas' / f'{name}.png', optimize=True)
night = np.asarray(Image.open(IN / 'night.png').convert('RGB'), np.float32)
# A trace of grain, or the soft sky turns into steps.
night += np.random.default_rng(5).normal(0, 1.1, night.shape[:2])[..., None]
im = Image.fromarray((night.clip(0, 255) + .5).astype(np.uint8)); im.save(OUT / 'rooms/christmas.jpg', quality=93, subsampling=0, optimize=True)
im.resize((256, 144), Image.LANCZOS).save(OUT / 'rooms/christmas-thumb.jpg', quality=92)
