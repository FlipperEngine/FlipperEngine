"""Draws the pictures of the menu's book: old paper, stitched leather, a chrome claw and mist. Everything is computed here, nothing is taken from elsewhere."""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../client/common/resources/assets/flipperv2/textures/gui")
rng = np.random.default_rng(66)


def noise(h, w, rough, low=1.0):
    """Clouds from 0 to 1; the rougher, the finer."""
    fy = np.fft.fftfreq(h)[:, None] * h
    fx = np.fft.rfftfreq(w)[None, :] * w
    f = np.maximum(low, np.hypot(fy, fx))
    wave = np.fft.irfft2(np.fft.rfft2(rng.normal(size=(h, w))) / f ** rough, s=(h, w))
    lo, hi = np.percentile(wave, [0.5, 99.5])
    return np.clip((wave - lo) / (hi - lo), 0, 1)


def soft(a, r):
    return np.asarray(Image.fromarray(np.clip(a * 255, 0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(r)), float) / 255


def lines(h, w, draw, blur=0.8, scale=2):
    image = Image.new("L", (w * scale, h * scale))
    draw(ImageDraw.Draw(image), scale)
    return np.asarray(image.resize((w, h), Image.LANCZOS).filter(ImageFilter.GaussianBlur(blur)), float) / 255


def step(a, lo, hi):
    t = np.clip((a - lo) / (hi - lo), 0, 1)
    return t * t * (3 - 2 * t)


def light(height, strength, direction=(-0.55, -0.7, 0.62)):
    gy, gx = np.gradient(height)
    n = np.stack([-gx * strength, -gy * strength, np.ones_like(height)])
    n /= np.linalg.norm(n, axis=0)
    d = np.array(direction) / np.linalg.norm(direction)
    return n, np.tensordot(d, n, 1)


def grey(name, a, levels):
    a = np.round(np.clip(a, 0, 1) * (levels - 1)) / (levels - 1)
    Image.fromarray((a * 255).astype(np.uint8)).quantize(levels).save(f"{OUT}/{name}", optimize=True)


def claws(d, s, x, y, length, angle, width, count=4):
    """Marks of a hand that was dragged across."""
    dx, dy = np.cos(angle), np.sin(angle)
    for k in range(count):
        ox, oy = -dy * (k - 1.5) * 21, dx * (k - 1.5) * 21
        reach = length * (1 - 0.16 * abs(k - 1.3))
        steps = 60
        for i in range(steps):
            t = i / steps
            wide = width * np.sin(np.pi * min(1, t * 1.04)) ** 0.6 * (0.8 + 0.4 * rng.random())
            bow = 16 * np.sin(np.pi * t)
            px = x + ox + dx * reach * (t - 0.5) - dy * bow + rng.normal() * 0.35
            py = y + oy + dy * reach * (t - 0.5) + dx * bow + rng.normal() * 0.35
            d.ellipse([(px - wide) * s, (py - wide) * s, (px + wide) * s, (py + wide) * s], fill=255)


def paper():
    h, w = 672, 640
    y, x = np.mgrid[0:h, 0:w] / np.array([h, w])[:, None, None]
    clouds, fine, blots = noise(h, w, 1.7), noise(h, w, 0.7), noise(h, w, 2.1, 3)
    a = 0.70 + 0.20 * (clouds - 0.5) + 0.12 * (fine - 0.5)
    # Something was spilled: dark inside, darker at the rim.
    spill = step(blots, 0.60, 0.68)
    a -= 0.10 * spill + 0.16 * np.exp(-((blots - 0.63) / 0.012) ** 2)
    # Folds that were pressed flat again
    creased = light(noise(h, w, 2.4, 4) * 26 + noise(h, w, 1.6, 10) * 3, 1.0)[1]
    a += 0.55 * (creased - creased.mean())
    fibres = lines(h, w, lambda d, s: [d.line([(px * s, py * s), ((px + 26 * np.cos(t)) * s, (py + 26 * np.sin(t)) * s)], fill=int(90 + 120 * rng.random())) for px, py, t in zip(rng.random(420) * w, rng.random(420) * h, rng.random(420) * 6.3)], 0.5)
    a -= 0.09 * fibres
    # Burnt from the outer edges inwards; the spine is on the left.
    edge = np.minimum(np.minimum(y, 1 - y) * 1.05, 1 - x) + 0.10 * (noise(h, w, 1.5, 2) - 0.5)
    a *= 0.26 + 0.74 * step(edge, -0.02, 0.15)
    a -= 0.16 * np.exp(-((edge - 0.055) / 0.014) ** 2)
    drops = lines(h, w, lambda d, s: [d.ellipse([(px - r) * s, (py - r) * s, (px + r) * s, (py + r * 1.15) * s], fill=230) for px, py, r in zip(rng.normal(0.83, 0.10, 70) * w, rng.normal(0.80, 0.11, 70) * h, rng.exponential(2.1, 70) + 0.5)], 0.6)
    a *= 1 - 0.55 * drops
    torn = lines(h, w, lambda d, s: (claws(d, s, w * 0.80, h * 0.15, 200, 2.0, 2.7), claws(d, s, w * 0.16, h * 0.86, 150, 1.1, 2.0)), 0.7)
    _, lit = light(-soft(torn, 1.0) * 6, 1.0)
    a = a * (1 - 0.72 * torn) + 0.5 * (lit - 0.62 / np.linalg.norm([0.55, 0.7, 0.62])) * (1 - 0.6 * torn)
    grey("book-paper.png", a, 32)


def leather():
    h, w = 672, 640
    py, px = np.mgrid[0:h, 0:w].astype(float)
    cx, cy = w / 2, h * 0.47
    dx, dy = (px - cx) / 210, (py - cy) / 118
    away = np.hypot(dx, dy)
    angle = np.arctan2(dy, dx)
    warp = noise(h, w, 1.9, 2)
    # The skin is drawn together around the eye.
    folds = np.sin(away * 21 + warp * 13 + 1.2 * np.cos(angle * 2)) * np.exp(-((away - 1.25) / 0.55) ** 2)
    pores = soft(noise(h, w, 1.1, 40), 0.8)
    skin = noise(h, w, 2.15, 5)
    height = 40 * skin + 3.4 * pores + 9 * folds + 9 * warp
    height -= 34 * np.exp(-(np.maximum(0, away - 0.55) / 0.33) ** 2)
    m = 34
    frame = np.minimum(np.minimum(px, w - px), np.minimum(py, h - py))
    height -= 5 * (np.exp(-((frame - m) / 2.6) ** 2) + np.exp(-((frame - m - 11) / 1.6) ** 2))

    def scar(d, s):
        t = np.linspace(0, 1, 90)
        sx, sy = w * (0.13 + 0.74 * t), h * (0.90 - 0.14 * t + 0.018 * np.sin(t * 11))
        d.line([(a * s, b * s) for a, b in zip(sx, sy)], fill=255, width=7 * s)

    def thread(d, s):
        for t in np.linspace(0.05, 0.95, 15):
            sx, sy = w * (0.13 + 0.74 * t), h * (0.90 - 0.14 * t + 0.018 * np.sin(t * 11))
            lean = rng.normal() * 3
            d.line([((sx - 5 + lean) * s, (sy - 15) * s), ((sx + 5 - lean) * s, (sy + 15) * s)], fill=255, width=4 * s)

    cut, sewn = lines(h, w, scar, 2.0), lines(h, w, thread, 0.9)
    height += -20 * cut + 15 * sewn + 14 * soft(cut, 9)
    marks = lines(h, w, lambda d, s: claws(d, s, w * 0.80, h * 0.13, 170, 2.1, 3.2), 1.0)
    height -= 13 * marks
    n, lit = light(height, 0.33)
    shine = np.maximum(0, np.tensordot(np.array([-0.31, -0.40, 0.86]), n, 1)) ** 26
    a = 0.06 + 0.30 * np.maximum(0, lit) + 0.42 * shine
    a *= (0.72 + 0.5 * skin) * (1 - 0.55 * marks) * (1 - 0.5 * cut * (1 - sewn))
    a = a * (0.35 + 0.65 * step(frame, 0, 26)) + 0.30 * sewn * lit
    a *= 1 - 0.75 * np.exp(-(np.maximum(0, away - 0.35) / 0.36) ** 2)
    grey("book-leather.png", a, 48)


def claw():
    """One finger: three bones, knuckles, and a nail that ends in a point. It reaches to the right."""
    h, w = 192, 512
    y, x = np.mgrid[0:h, 0:w].astype(float)
    t = x / w
    spine = h * (0.62 - 0.27 * np.sin(np.pi * np.clip(t * 1.02, 0, 1)) + 0.16 * t ** 3)
    half = np.where(t < 0.70, 38 + 12 * np.exp(-((t - 0.05) / 0.07) ** 2) + 14 * np.exp(-((t - 0.34) / 0.045) ** 2) + 11 * np.exp(-((t - 0.655) / 0.035) ** 2) - 14 * t, 0)
    nail = 29 * np.clip((1 - t) / 0.30, 0, 1) ** 0.72
    half = np.where(t < 0.70, half, nail)
    side = (y - spine) / np.maximum(half, 0.4)
    body = np.sqrt(np.clip(1 - side ** 2, 0, 1)) * half
    ridge = np.sin(t * 150 + side * 2) * np.exp(-((t - 0.34) / 0.06) ** 2) * 1.6 + np.sin(t * 170) * np.exp(-((t - 0.655) / 0.04) ** 2) * 1.2
    body = body + ridge * np.clip(1 - side ** 2, 0, 1) - 7 * np.exp(-((t - 0.71) / 0.008) ** 2) * (np.abs(side) < 1)
    gy, gx = np.gradient(soft(body / 64, 3.0) * 64)
    n = np.stack([-gx, -gy, np.full_like(body, 0.62)])
    n /= np.linalg.norm(n, axis=0)
    # Polished metal: bands of a dark room with two bright windows
    up = -n[1]
    a = 0.10 + 0.95 * np.exp(-((up - 0.62) / 0.13) ** 2) + 0.34 * np.exp(-((up + 0.55) / 0.10) ** 2) + 0.20 * np.exp(-((up - 0.12) / 0.10) ** 2)
    a += 0.5 * np.exp(-((n[0] - 0.55) / 0.12) ** 2) * (up > -0.2)
    a *= 1 - 0.4 * np.clip(side, 0, 1)
    seen = np.clip((1 - np.abs(side)) * np.maximum(half, 0.4) / 1.4, 0, 1) * step(x, 0, 150)
    rgba = np.dstack([np.clip(a, 0, 1)] * 3 + [seen])
    Image.fromarray((rgba * 255).astype(np.uint8)).resize((384, 144), Image.LANCZOS).save(f"{OUT}/book-claw.png", optimize=True)


def mist():
    s = 192
    y, x = np.mgrid[0:s, 0:s] / (s - 1) * 2 - 1
    a = noise(s, s, 1.7, 1.5) * step(1 - np.hypot(x, y), 0, 0.75)
    a = np.round(np.clip(a * 1.2, 0, 1) * 40) / 40
    Image.fromarray(np.dstack([np.full((s, s, 3), 255, np.uint8), (a * 255).astype(np.uint8)])).save(f"{OUT}/book-mist.png", optimize=True)


paper()
leather()
claw()
mist()
