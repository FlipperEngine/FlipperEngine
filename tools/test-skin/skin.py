"""My own skin for the test pictures: clay hair, cream hoodie with a spark on it, dark trousers. skin.py <folder>"""
import sys, os, json, math, random
from PIL import Image, ImageDraw
out = sys.argv[1]
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4)) + (255,)
def lit(c, k): return tuple(max(0, min(255, round(v * k))) for v in c[:3]) + (255,)
CLAY, CREAM, INK, SKIN = rgb('D97757'), rgb('F0EADC'), rgb('34322F'), rgb('F6D3BC')
DEEP, DUSK = rgb('B4573A'), rgb('24221F')

def box(x, y, w, h, d):
    """Where the six sides of a box lie on the sheet: right, front, left, back, top, bottom."""
    return dict(right=(x, y+d, d, h), front=(x+d, y+d, w, h), left=(x+d+w, y+d, d, h), back=(x+2*d+w, y+d, w, h), top=(x+d, y, w, d), bottom=(x+d+w, y, w, d))
def boxes(arm):
    return dict(head=(box(0,0,8,8,8), box(32,0,8,8,8)), body=(box(16,16,8,12,4), box(16,32,8,12,4)),
        rarm=(box(40,16,arm,12,4), box(40,32,arm,12,4)), larm=(box(32,48,arm,12,4), box(48,48,arm,12,4)),
        rleg=(box(0,16,4,12,4), box(0,32,4,12,4)), lleg=(box(16,48,4,12,4), box(0,48,4,12,4)))
SHADE = dict(front=1.0, right=.95, left=.95, back=.94, top=1.04, bottom=.82)

def skin(arm):
    im = Image.new('RGBA', (64, 64)); px = im.load(); B = boxes(arm); R = random.Random(7)
    def fill(b, col, rows=None, sides=('front','right','left','back','top','bottom'), grain=.02, fall=0):
        for s in sides:
            x, y, w, h = b[s]
            for j in (range(h) if rows is None or s in ('top','bottom') else rows):
                for i in range(w):
                    px[x+i, y+j] = lit(col, SHADE[s] * (1 + R.uniform(-grain, grain)) * (1 - fall * j / max(1, h-1)))
    def dots(b, side, col, spots):
        x, y, w, h = b[side]
        for i, j in spots: px[x+i, y+j] = col
    def hair(b, side, col0, rows):
        """Strands: every column keeps its own tone, a light band runs over it."""
        x, y, w, h = b[side]
        for i in range(w):
            tone = (1.0, .92, 1.05, .96, 1.02, .90, 1.04, .95)[i % 8]
            for j in rows(i): px[x+i, y+j] = lit(col0, tone * SHADE[side] * (1.12 if j == 2 else 1 - .018 * j))
    head, hat = B['head']
    fill(head, SKIN, grain=.008)
    for s in ('right','left','back'): hair(head, s, CLAY, lambda i: range(8))
    hair(head, 'top', CLAY, lambda i: range(8))
    hair(head, 'front', CLAY, lambda i: range((3, 2, 2, 1, 2, 2, 2, 3)[i]))
    # Face: big dark eyes with a light in them, a little blush, a small smile.
    dots(head, 'front', rgb('FFFFFF'), [(1,4),(6,4),(1,5),(6,5)])
    dots(head, 'front', INK, [(2,4),(5,4)]); dots(head, 'front', rgb('8A4A33'), [(2,5),(5,5)])
    dots(head, 'front', rgb('F3B8A2'), [(1,6),(6,6)]); dots(head, 'front', rgb('DD9480'), [(3,6),(4,6)])
    # Over it: a fringe, long sides, and the spark as a hair clip.
    hair(hat, 'top', CLAY, lambda i: range(8))
    hair(hat, 'back', CLAY, lambda i: range(8))
    hair(hat, 'front', CLAY, lambda i: range((7, 3, 2, 1, 2, 2, 3, 7)[i]))
    for s in ('right','left'): hair(hat, s, CLAY, lambda i, s=s: range(8 if (i > 3) == (s == 'right') or i in (3, 4) else 7))
    dots(hat, 'front', CREAM, [(6,0),(5,1),(6,1),(7,1),(6,2)])
    dots(hat, 'left', CREAM, [(0,1)])
    body, coat = B['body']
    fill(body, CREAM, fall=.07)
    dots(body, 'front', SKIN, [(3,0),(4,0)]); dots(body, 'front', lit(CREAM,.80), [(2,0),(5,0),(3,1),(4,1)])
    # The spark: eight rays, on the chest.
    ray = [(3,j) for j in range(2, 9)] + [(i,5) for i in range(7)]
    dots(body, 'front', CLAY, ray + [(1,3),(2,4),(4,4),(5,3),(1,7),(2,6),(4,6),(5,7)])
    dots(body, 'front', lit(CREAM,.86), [(1,10),(2,10),(3,10),(4,10),(5,10),(6,10)])
    for s in ('front','right','left','back'): fill(body, DEEP, rows=[11], sides=(s,), grain=0)
    # Long hair down the back, over the hoodie; its tips are uneven.
    hair(coat, 'back', CLAY, lambda i: range((5, 7, 8, 7, 8, 8, 6, 5)[i]))
    for name in ('rarm','larm'):
        a, sleeve = B[name]
        fill(a, CREAM, fall=.06)
        fill(a, CLAY, rows=[2, 3], sides=('front','right','left','back'), grain=.01)
        fill(a, DEEP, rows=[9], sides=('front','right','left','back'), grain=0)
        fill(a, SKIN, rows=[10, 11], sides=('front','right','left','back','bottom'), grain=.008)
        x, y, w, h = a['top']
        for i in range(w):
            for j in range(h): px[x+i, y+j] = lit(CREAM, 1.03)
    for name in ('rleg','lleg'):
        l, _ = B[name]
        fill(l, INK, fall=.12, grain=.03)
        fill(l, CREAM, rows=[9], sides=('front','right','left','back'), grain=0)
        fill(l, CLAY, rows=[10], sides=('front','right','left','back'), grain=.01)
        fill(l, DUSK, rows=[11], sides=('front','right','left','back','bottom'), grain=0)
        dots(l, 'front', CREAM, [(1,10),(2,10)])
    return im

def view(im, arm, turn, s=16):
    """A look at the whole figure without the game."""
    B = boxes(arm); at = dict(head=(-4,24,-4,8,8,8), body=(-4,12,-2,8,12,4), rarm=(-4-arm,12,-2,arm,12,4), larm=(4,12,-2,arm,12,4), rleg=(-4,0,-2,4,12,4), lleg=(0,0,-2,4,12,4))
    quads = []; c, n = math.cos(turn), math.sin(turn); tip = .22; tc, tn = math.cos(tip), math.sin(tip)
    def put(p):
        x, y, z = p; x, z = x*c + z*n, -x*n + z*c; y -= 16; y, z = y*tc + z*tn, -y*tn + z*tc
        return x, -y, z
    for part, (X,Y,Z,w,h,d) in at.items():
        for layer, o in ((0, 0), (1, .5 if part == 'head' else .25)):
            x0,y0,z0,W,H,D = X-o,Y-o,Z-o,w+2*o,h+2*o,d+2*o
            for side, (u,v,tw,th) in B[part][layer].items():
                f = dict(front=lambda a,b:(x0+W*a,y0+H*(1-b),z0+D), back=lambda a,b:(x0+W*(1-a),y0+H*(1-b),z0), right=lambda a,b:(x0,y0+H*(1-b),z0+D*a), left=lambda a,b:(x0+W,y0+H*(1-b),z0+D*(1-a)), top=lambda a,b:(x0+W*a,y0+H,z0+D*b), bottom=lambda a,b:(x0+W*a,y0,z0+D*(1-b)))[side]
                for i in range(tw):
                    for j in range(th):
                        col = im.getpixel((u+i, v+j))
                        if col[3]:
                            q = [put(f((i+a)/tw,(j+b)/th)) for a,b in ((0,0),(1,0),(1,1),(0,1))]
                            quads.append((sum(p[2] for p in q), [(p[0],p[1]) for p in q], lit(col, dict(front=1,back=.95,right=.88,left=.88,top=1.03,bottom=.6)[side])))
    pic = Image.new('RGBA', (24*s, 40*s)); d = ImageDraw.Draw(pic)
    for _, q, col in sorted(quads, key=lambda t: t[0]): d.polygon([(12*s+x*s, 20*s+y*s) for x, y in q], fill=col, outline=col)
    return pic

if __name__ == '__main__':
    os.makedirs(out, exist_ok=True)
    slim, wide = skin(3), skin(4); slim.save(f'{out}/skin.png')
    sheet = Image.new('RGBA', (3*24*16, 40*16), rgb('17161A'))
    for k, t in enumerate((-.5, .55, math.pi+.5)): p = view(slim, 3, t); sheet.alpha_composite(p, (k*24*16, 0))
    sheet.save(f'{out}/look.png')
    pack = f'{out}/pack'
    for kind, im in (('slim', slim), ('wide', wide)):
        folder = f'{pack}/assets/minecraft/textures/entity/player/{kind}'; os.makedirs(folder, exist_ok=True)
        for n in 'alex ari efe kai makena noor steve sunny zuri'.split(): im.save(f'{folder}/{n}.png')
    json.dump({'pack': {'description': 'Skin for the test pictures', 'pack_format': 34, 'supported_formats': [34, 100], 'min_format': 34, 'max_format': 100}}, open(f'{pack}/pack.mcmeta', 'w'))
