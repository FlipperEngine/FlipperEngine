"""Renders the chrome eye: a jewel of liquid metal around a dark ball, with an eclipse for a pupil.

usage: python3 chrome.py <out dir> [--test]
Writes ball.png, iris.png, pupil.png, gloss.png and lids-NN.png (closed to terrified), grey with alpha, made for a black room.
"""
import os
import sys
import numpy as np
from concurrent.futures import ProcessPoolExecutor
from PIL import Image
from scipy.ndimage import gaussian_filter as blur, map_coordinates

W, H, SS, FRAMES = 960, 640, 2, 30
R = .60                                     # radius of the ball; x runs -1.5..1.5, y -1..1 downwards
SIZE = .66                                  # the iris in its picture; the rest is room for its glow


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def grid(w=W, h=H):
    y, x = np.mgrid[0:h * SS, 0:w * SS].astype(np.float32)
    return (x + .5) / (h * SS) * 2 - w / h, (y + .5) / (h * SS) * 2 - 1


def small(a):
    h, w = a.shape
    return a.reshape(h // SS, SS, w // SS, SS).mean((1, 3))


def save(path, grey, alpha):
    """Grey comes multiplied with alpha, so soft edges average well."""
    grey, alpha = small(grey), np.clip(small(alpha), 0, 1)
    plain = np.where(alpha > .002, grey / np.maximum(alpha, .002), 0)
    rng = np.random.default_rng(3)
    plain = plain * 255 + rng.uniform(-.5, .5, plain.shape)   # hides steps in dark ramps
    Image.fromarray(np.dstack([np.clip(plain + .5, 0, 255), alpha * 255 + .5]).astype(np.uint8), 'LA').save(path, optimize=True)


def noise(x, y, seed):
    g = np.random.default_rng(seed).standard_normal((64, 64)).astype(np.float32)
    return map_coordinates(g, [y % 64, x % 64], order=3, mode='grid-wrap')


def studio(nx, ny, nz, bend=0.0):
    """What polished metal with this normal shows of a black studio with soft boxes."""
    rx, ry = 2 * nz * nx, 2 * nz * ny
    rz = 2 * nz * nz - 1
    up = np.arctan2(-ry, np.hypot(rx, rz) + 1e-6) / (np.pi / 2) + bend
    side = np.arctan2(rx, rz) / np.pi
    sky = smooth(.02, .16, up) * (1 - .86 * smooth(.17, .52, up))      # bright right above the horizon, dark overhead
    roof = smooth(.70, .78, up) * (1 - smooth(.90, .98, up)) * .95
    ground = .20 * smooth(-.02, -.55, up) + .42 * smooth(-.50, -.62, up) * smooth(-.86, -.70, up)
    left = smooth(-.52, -.44, side) * smooth(-.24, -.33, side) * smooth(-.30, .1, up) * .8
    right = smooth(.60, .66, side) * smooth(.88, .80, side) * .45
    return np.clip(.025 + sky * .98 + roof + ground + left + right, 0, 1.15)


# --- the shape. t: 0 closed, .62 awake, 1 terrified
XI, XO = -1.28, 1.28                        # the tips
def outline(x):
    """The jewel's outer edge, a leaf with long drawn tips that lean like a cat's eye."""
    u = np.clip((x - XI) / (XO - XI), 0, 1)
    lean = .16 * (.5 - u) + .05 * np.sin(2 * np.pi * u)
    top = np.power(np.clip(np.sin(np.pi * np.power(u, .93)), 0, 1), 1.55)
    low = np.power(np.clip(np.sin(np.pi * np.power(u, 1.07)), 0, 1), 1.75)
    return lean - .74 * top, lean + .60 * low, lean


IN = .20                                    # how far the opening's corners lie inside the tips
def opening(x, t):
    a, b = XI + IN * 1.25, XO - IN * 1.25
    u = np.clip((x - a) / (b - a), 0, 1)
    lean = .115 * (.5 - u) + .045 * np.sin(2 * np.pi * u)
    top = np.power(np.clip(np.sin(np.pi * np.power(u, .90)), 0, 1), 1.05)
    low = np.power(np.clip(np.sin(np.pi * np.power(u, 1.08)), 0, 1), 1.15)
    shut = .235                             # the lids meet below the middle
    upper = lean + top * (shut * (1 - t) - .575 * t)
    lower = lean + low * (shut * (1 - t) + .455 * t) + .0
    return upper, np.maximum(lower, upper), (x > a) & (x < b)


def distance(inside):
    from scipy.ndimage import distance_transform_edt as edt
    unit = 2 / (H * SS)
    return (edt(inside) - edt(~inside)) * unit


def lids(t):
    X, Y = grid()
    top, low, _ = outline(X)
    body = distance((Y > top) & (Y < low) & (X > XI) & (X < XO))
    up, down, within = opening(X, t)
    hole = distance((Y > up) & (Y < down) & within)
    if t < .02:                             # closed: a groove along the seam
        hole = -np.where(within, np.abs(Y - up) * .93, np.hypot(np.maximum(XI + IN * 1.25 - X, X - XO + IN * 1.25), Y - up))
    solid = np.minimum(body, -hole)
    # Height: a round bevel at both edges, over the bulge of the ball.
    def bevel(d, r):
        q = np.clip(d / r, 0, 1)
        return r * np.sqrt(np.maximum(0, 1 - (1 - q) ** 2))
    wide = np.clip(body, 0, None)
    rim = np.clip(-hole, 0, None)
    bulge = np.sqrt(np.maximum(.0, (R + .16) ** 2 - np.minimum(X * X * .62 + (Y - .02) ** 2, (R + .15) ** 2)))
    height = bulge * .62 * smooth(0, .24, wide) + bevel(wide, .17) * .9 + bevel(rim, .075) * .85
    # the crease of the upper lid, and a second soft fold in the lower one
    crease = up - (.085 + .075 * t) * np.clip(1 - (X / 1.02) ** 2, 0, 1) ** .6
    height -= .050 * (1 - .72 * smooth(.2, .8, t)) * np.exp(-((Y - crease) / (.021 + .016 * t)) ** 2) * smooth(1.0, .72, np.abs(X)) * smooth(.02, .10, wide)
    fold = down + (.080 + .02 * t) * np.clip(1 - (X / .95) ** 2, 0, 1) ** .6
    height -= .022 * np.exp(-((Y - fold) / .024) ** 2) * smooth(.92, .55, np.abs(X)) * smooth(.02, .10, wide)
    height += .012 * noise(X * 2.1 + 9, Y * 2.6 + 4, 4) * smooth(0, .12, solid)      # the metal is not quite still
    height = blur(height, 4.2 * SS)
    step = 2 / (H * SS)
    gy, gx = np.gradient(height, step)
    nz = 1 / np.sqrt(1 + gx * gx + gy * gy)
    nx, ny = -gx * nz, -gy * nz
    light = studio(nx, ny, nz, .05 * noise(X * 1.3, Y * 1.7, 8))
    # what lies deep in the bevels is darker; a thin bright line runs on the very edge
    light *= .35 + .65 * smooth(0, .035, solid)
    edge = np.exp(-((-hole - .012) / .0055) ** 2) * smooth(.0, .5, 1 - np.abs(X) / 1.05)
    light += .55 * edge * (.35 + .65 * smooth(.25, -.35, Y))
    if t < .02:
        light *= 1 - .9 * np.exp(-(np.abs(Y - up) / .010) ** 2) * within
    alpha = smooth(-step * .8, step * .8, solid)
    light = np.clip(light, 0, 1) ** 1.08 * alpha
    # the upper lid throws a shadow on the ball
    if t >= .02:
        inside = np.clip(hole, 0, None)
        shade = np.exp(-np.clip(Y - up, 0, None) / (.055 + .05 * t)) * .92
        shade = np.maximum(shade, np.exp(-inside / .030) * .75) * (hole > -step)
        alpha = np.maximum(alpha, shade * (1 - alpha))
    return light, alpha


def ball():
    X, Y = grid()
    r = np.hypot(X * .80, Y - .02) / R
    n = np.sqrt(np.maximum(0, 1 - np.minimum(r, 1) ** 2))
    light = .055 + .20 * n ** 1.5 * (.7 - .35 * Y) + .030 * noise(X * 3, Y * 3, 21) * n
    light += .11 * np.exp(-((np.hypot(X, Y - .02) - .50) / .13) ** 2)      # the iris lights the ball around it
    top, low, _ = outline(X)
    inside = distance((Y > top) & (Y < low) & (X > XI + .1) & (X < XO - .1))
    alpha = smooth(.012, .030, inside)                                    # never looks out behind the metal
    return np.clip(light, 0, 1) * alpha, alpha


def iris():
    n = 512 * SS
    y, x = (np.mgrid[0:n, 0:n].astype(np.float32) + .5) / n * 2 - 1
    r, a = np.hypot(x, y) / SIZE, np.arctan2(y, x)
    turn = a / (2 * np.pi) * 64
    light = np.zeros_like(r)
    for k, (many, twist, gain, seed) in enumerate(((1, 1.5, .50, 31), (3, -1.0, .60, 32), (7, .8, .55, 33))):
        f = noise(turn * many + twist * r * 3, r * (2.0 + k) + 5 * k, seed)
        light += gain * np.clip(f, -.4, 2.2) ** 2 * np.sign(f + .4)
    fibre = np.clip(light, 0, 1.6)
    inner, outer = .36, 1.0
    falloff = np.exp(-(r - inner) / .23)
    body = .10 + fibre * (.34 + .55 * falloff) + .62 * falloff ** 2
    ring = np.exp(-((r - .885) / .035) ** 2) * (.30 + .35 * np.clip(noise(turn * 2, r * 0 + 3, 35), 0, 1))
    body = body * smooth(1.0, .80, r) + ring
    body *= .72 + .42 * smooth(.7, -.8, y)                                # lit from above
    alpha = smooth(1.02, .955, r)
    glow = .20 * np.exp(-np.clip(r - .97, 0, None) / .045)               # light spills over the edge
    alpha = np.maximum(alpha, glow * smooth(1.24, 1.08, r))
    return np.clip(body, 0, 1) * alpha, alpha


def pupil():
    """The moon before the sun: black, with a hair of light round it and one bead where the sun breaks through."""
    n = 512 * SS
    y, x = (np.mgrid[0:n, 0:n].astype(np.float32) + .5) / n * 2 - 1
    r, a = np.hypot(x, y) / SIZE, np.arctan2(y, x)
    edge = .345
    disc = smooth(edge + .004, edge - .004, r)
    streak = np.clip(noise(a / (2 * np.pi) * 64 * 2, r * 1.5, 41) * .5 + .6, .1, 1.4)
    away = np.clip(r - edge, 0, None)
    corona = (np.exp(-(away / .016) ** 2) * 1.0 + np.exp(-away / .050) * .52 * streak + np.exp(-away / .13) * .20) * (1 - disc)
    where = -np.pi * .27
    bx, by = np.cos(where) * edge * SIZE, np.sin(where) * edge * SIZE
    b = np.hypot(x - bx, y - by)
    bead = np.exp(-(b / .030) ** 2) * 1.8 + np.exp(-b / .045) * .95
    along = np.abs((x - bx) * np.cos(where) + (y - by) * np.sin(where))
    across = np.abs(-(x - bx) * np.sin(where) + (y - by) * np.cos(where))
    bead += .8 * np.exp(-across / .16) * np.exp(-(along / .0055) ** 2) + .5 * np.exp(-along / .10) * np.exp(-(across / .0050) ** 2)
    light = np.clip(corona + bead * np.maximum(1 - disc, np.exp(-(b / .06) ** 2)), 0, 1)
    alpha = np.clip(np.maximum(disc, light), 0, 1)
    return light * 1.0, np.maximum(alpha, light)


def gloss():
    X, Y = grid()
    x, y = X + .15, Y + .235                   # a soft box above, bent by the ball
    bend = y + .30 * (x - .15) ** 2
    box = smooth(-.155, -.140, x) * smooth(.150, .135, x) * smooth(-.050, -.040, bend) * smooth(.030, .018, bend)
    split = 1 - smooth(.008, .003, np.abs(x - .03))
    light = box * split * (.62 + .3 * smooth(.03, -.05, bend))
    low = np.exp(-((np.hypot(X, Y - .02) - .43) / .020) ** 2) * smooth(.25, .75, np.sin(np.arctan2(Y, X) - .25)) * .16
    light = np.clip(light + low, 0, 1)
    return light, light


def frame(job):
    out, i = job
    save(f'{out}/lids-{i:02d}.png', *lids(i / (FRAMES - 1)))


def compose(out, i, look=(0.0, 0.0), wide=1.0):
    page = Image.new('RGBA', (W, H), 'black')
    lens = Image.open(f'{out}/iris.png').convert('RGBA').resize((483, 483), Image.LANCZOS)
    n = round(483 * wide)
    moon = Image.open(f'{out}/pupil.png').convert('RGBA').resize((n, n), Image.LANCZOS)
    if i > 0:
        page.alpha_composite(Image.open(f'{out}/ball.png').convert('RGBA'))
        at = (480 + round(look[0] * 46), 326 + round(look[1] * 26))
        page.alpha_composite(lens, (at[0] - 241, at[1] - 241))
        page.alpha_composite(moon, (at[0] - n // 2, at[1] - n // 2))
        page.alpha_composite(Image.open(f'{out}/gloss.png').convert('RGBA'))
    page.alpha_composite(Image.open(f'{out}/lids-{i:02d}.png').convert('RGBA'))
    return page


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    save(f'{out}/ball.png', *ball())
    save(f'{out}/iris.png', *iris())
    save(f'{out}/pupil.png', *pupil())
    save(f'{out}/gloss.png', *gloss())
    wanted = (0, 6, 18, 29) if '--test' in sys.argv else range(FRAMES)
    with ProcessPoolExecutor(4) as pool:
        list(pool.map(frame, [(out, i) for i in wanted]))
    if '--test' in sys.argv:
        sheet = Image.new('RGB', (W * 2, H * 2))
        for k, i in enumerate(wanted):
            sheet.paste(compose(out, i, ((0, 0), (0, 0), (.0, 0), (.6, -.3))[k]).convert('RGB'), (k % 2 * W, k // 2 * H))
        sheet.save(f'{out}/sheet.png')
