"""Puts the icons of the buttons on top of the menu behind those of the sections: the bell, the people and the cross. Run from the project folder."""
from pathlib import Path
from PIL import Image
exec(Path(__file__).with_name('icons.py').read_text().split("strip('sections'")[0])

def bell():
    p = Pen()
    left = [(.20, .70), (.27, .60), (.29, .42), (.35, .27), (.50, .20)]
    curve = lambda a, b, c, d: [tuple((1 - t) ** 3 * a[k] + 3 * t * (1 - t) ** 2 * b[k] + 3 * t * t * (1 - t) * c[k] + t ** 3 * d[k] for k in (0, 1)) for t in (i / 40 for i in range(41))]
    side = curve((.20, .69), (.32, .60), (.27, .46), (.29, .40)) + curve((.29, .40), (.31, .27), (.40, .21), (.50, .21))
    p.line(side); p.line([(1 - x, y) for x, y in side]); p.line([(.20, .69), (.80, .69)])
    p.line([(.50, .13), (.50, .20)]); p.ring(.5, .74, .085, start=.25, end=pi - .25)
    return p

def people():
    p = Pen()
    p.ring(.69, .36, .095); p.ring(.69, .82, .22, start=-pi / 2, end=-.22)
    p.ring(.39, .34, .135); p.ring(.39, .80, .27, start=pi + .06, end=2 * pi - .06); p.line([(.125, .79), (.655, .79)])
    return p

def cross():
    p = Pen(); p.line([(.27, .27), (.73, .73)], .085); p.line([(.73, .27), (.27, .73)], .085); return p

old = Image.open(OUT + 'sections.png').convert('RGBA').crop((0, 0, 10 * SIZE, SIZE))
strip('sections', [bell(), people(), cross()])
new = Image.open(OUT + 'sections.png').convert('RGBA')
page = Image.new('RGBA', (13 * SIZE, SIZE), (255, 255, 255, 0)); page.paste(old, (0, 0)); page.paste(new, (10 * SIZE, 0))
page.save(OUT + 'sections.png', optimize=True)
