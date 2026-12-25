"""The Jump Eye: white lines only, see-through, an eye that opens inside a still circle. Run from the project folder."""
import numpy as np
from PIL import Image

OUT = 'client/common/resources/assets/flipperv2/textures/vfx/'
N, S = 256, 4
y, x = (np.mgrid[0:N * S, 0:N * S].astype(np.float32) + .5) / (N * S) * 2 - 1
r = np.hypot(x, y)
angle = np.arctan2(y, x)


def line(distance, width, soft=.012):
    """1 on the line, falling to 0 past its half width."""
    return np.clip((width / 2 + soft - np.abs(distance)) / soft, 0, 1)


def fill(distance, soft=.012):
    return np.clip(.5 - distance / soft, 0, 1)


def save(name, white):
    # A thin dark edge keeps the white lines readable on snow and quartz
    small = lambda a: np.asarray(Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8)).resize((N, N), Image.LANCZOS)).astype(np.float32) / 255
    white = small(white)
    padded = np.pad(white, 3)
    edge = np.max([padded[3 + j:3 + j + N, 3 + i:3 + i + N] for j in range(-3, 4) for i in range(-3, 4) if i * i + j * j <= 8], axis=0)
    dark = .45 * edge * (1 - white)
    alpha = white + dark
    colour = np.where(alpha > 0, white / np.maximum(alpha, 1e-6), 1)
    # The same colour under fully clear pixels, or the borders would darken when the picture is scaled
    grey = (colour * 255).astype(np.uint8)
    Image.merge('LA', (Image.fromarray(grey), Image.fromarray((np.clip(alpha, 0, 1) * 255).astype(np.uint8)))).save(OUT + name, optimize=True)


# The circle
save('ring.png', line(r - .94, .042))

# The eye: two arcs that meet in points, the iris with its rays, the pupil. Everything between the lines stays empty.
half, lift = .78, .42
R = (half ** 2 + lift ** 2) / (2 * lift)
lid = np.maximum(np.hypot(x, y - (R - lift)) - R, np.hypot(x, y + (R - lift)) - R)
inside = fill(lid)
iris = .30
rays = np.clip((np.cos(angle * 20) - .35) / .3, 0, 1) * np.clip((r - .175) / .02, 0, 1) * np.clip((iris - .045 - r) / .02, 0, 1)
eye = np.maximum.reduce([line(lid, .042), line(r - iris, .032) * inside, .8 * rays * inside, fill(r - .12) * inside])
# The glint cuts a clear hole into the pupil
eye *= 1 - fill(np.hypot(x - .045, y + .05) - .035)
save('eye.png', eye)
