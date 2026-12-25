"""Paints the soft light, the glint and the key caps of the VFX section. Run from the project folder."""
from pathlib import Path
import numpy as np
from PIL import Image

OUT = Path('client/common/resources/assets/flipperv2/textures/vfx'); OUT.mkdir(parents=True, exist_ok=True)


def grid(n): y, x = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1; return x, y
def grey(name, v): v = (np.clip(v, 0, 1) * 255).astype(np.uint8); Image.merge('RGBA', [Image.fromarray(v)] * 3 + [Image.new('L', v.shape[::-1], 255)]).save(OUT / f'{name}.png', optimize=True)
def white(name, a): a = (np.clip(a, 0, 1) * 255).astype(np.uint8); Image.merge('RGBA', [Image.new('L', a.shape[::-1], 255)] * 3 + [Image.fromarray(a)]).save(OUT / f'{name}.png', optimize=True)


# Added to the picture behind them, so these two are light on black
x, y = grid(128); r = np.hypot(x, y); edge = np.clip(1 - r, 0, 1)
grey('glow', (np.exp(-(r / .42) ** 2) * .75 + np.exp(-(r / .16) ** 2) * .25) * np.clip(edge * 4, 0, 1))
arm = lambda a, b: np.exp(-(np.abs(a) / (.030 * np.clip(1 - np.abs(b), .02, 1) ** 1.5)) ** 1.3) * np.clip(1 - np.abs(b), 0, 1) ** 1.6
d1, d2 = (x + y) / 2 ** .5, (x - y) / 2 ** .5
grey('glint', arm(x, y) + arm(y, x) + .45 * arm(d1 * 1.9, np.clip(d2 * 1.9, -1, 1)) + .45 * arm(d2 * 1.9, np.clip(d1 * 1.9, -1, 1)) + np.exp(-(r / .10) ** 2) + .16 * np.exp(-(r / .32) ** 2) * np.clip(edge * 4, 0, 1))

# Key caps, stretched from their middle: 64 px with corners of 16
x, y = grid(512); x *= 32; y *= 32
def cap(inset, radius): q = np.maximum(np.hypot(np.maximum(np.abs(x) - (32 - inset - radius), 0), np.maximum(np.abs(y) - (32 - inset - radius), 0)) - radius, np.maximum(np.abs(x), np.abs(y)) - 32 + inset); return np.clip(.5 - q * 8, 0, 1)
small = lambda a: np.asarray(Image.fromarray((a * 255).astype(np.uint8)).resize((64, 64), Image.LANCZOS)) / 255
white('cap', small(cap(1, 11))); white('cap-line', small(cap(1, 11) - cap(3.2, 9)))
q = np.hypot(np.maximum(np.abs(x) - 14, 0), np.maximum(np.abs(y) - 14, 0)); white('cap-glow', small(np.exp(-(q / 8.5) ** 2) * np.clip((18 - q) / 6, 0, 1)))

# One pane of glass inside the frame of a crystal: clear, a little denser towards its edge, light falling across
x, y = grid(256); rim = 1 - np.maximum(np.abs(x), np.abs(y)); d = (x + y) / 2
band = lambda at, w: np.clip((w - np.abs(d - at)) / .015, 0, 1)
white('pane', .13 + .15 * np.exp(-(rim / .30) ** 2) + .24 * band(-.28, .085) + .17 * band(-.12, .025) + .12 * band(.40, .05))

# Painted over what is behind them, so these also show on bright ground
x, y = grid(128); r = np.hypot(x, y); edge = np.clip(1 - r, 0, 1)
white('soft', np.clip(np.exp(-(r / .40) ** 2) * 1.12, 0, 1) * np.clip(edge * 4, 0, 1))
x, y = grid(256); r = np.hypot(x, y); a = np.arctan2(y, x); rng = np.random.default_rng(4)
q = r - .46 - sum(rng.uniform(.03, .07) * np.cos(k * a + rng.uniform(0, 6.3)) for k in (2, 3, 5, 7))
for _ in range(13): t, d, s = rng.uniform(0, 6.3), rng.uniform(.55, .88), rng.uniform(.02, .075); q = np.minimum(q, np.hypot(x - np.cos(t) * d, y - np.sin(t) * d) - s)
white('blob', np.clip(.5 - q * 60, 0, 1) * (.80 + .20 * np.clip(r * 2, 0, 1)))
x, y = grid(128); w = .52 * np.clip(1 - y ** 2, 0, 1) ** .55 * (1 - .28 * y); notch = np.hypot(x * 1.5, y + .98) - .20
white('petal', np.clip((w - np.abs(x)) * 30, 0, 1) * np.clip(notch * 30, 0, 1) * (.72 + .28 * np.clip((y + 1) / 1.4, 0, 1)))
flake = np.zeros_like(x)
for k in range(3):
    c, s = np.cos(k * np.pi / 3), np.sin(k * np.pi / 3); u, v = x * c + y * s, np.abs(-x * s + y * c)
    flake = np.maximum(flake, np.clip((.045 - np.abs(u)) * 40, 0, 1) * (v < .9)); flake = np.maximum(flake, np.clip((.035 - np.abs(np.abs(u) - (v - .48) * .8)) * 40, 0, 1) * (v > .48) * (v < .80))
white('flake', flake)
