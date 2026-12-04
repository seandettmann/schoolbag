"""Mock-up round for a new Schoolbag icon: four options, drawn in code only
(no game art, no AI image generator). Does not touch draw_icon.py or res/.

    python3 tools/draw_icon_options.py [out_dir] [--preview]

Writes opt_{a,b,c,d}_{foreground,background}.png (432x432) and opt_*_legacy.png
(192x192) to out_dir (default /tmp/r28). --preview also writes compare.png,
showing each option and the current icon through circle and squircle masks at
the visible 288 px, 96 px and 48 px. Needs Pillow and numpy.

Everything is drawn on a 216-unit grid (2 px a unit -> 432), so strokes step
in 2-px blocks like the app's welcome page. Subject stays inside the middle
144 units (the 66% safe zone).
"""
import math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw

G = 216
PAPER = np.array((232, 218, 222), float)   # the app's welcome/settings paper
TAN = np.array((205, 186, 158), float)
WALL = np.array((200, 189, 187), float)
INK = np.array((55, 43, 45), float)
BLOOD = np.array((150, 20, 20), float)
SS = 4


def wobble(pts, rnd, amt=0.7, closed=False, over=1.5):
    out = []
    seq = pts + ([pts[0]] if closed else [])
    for (ax, ay), (bx, by) in zip(seq, seq[1:]):
        n = max(1, int(math.hypot(bx - ax, by - ay) / 4))
        for i in range(n):
            t = i / n
            out.append((ax + (bx - ax) * t + rnd.uniform(-amt, amt), ay + (by - ay) * t + rnd.uniform(-amt, amt)))
    out.append(seq[-1])
    if not closed and over and len(out) > 2:
        (ax, ay), (bx, by) = out[-2], out[-1]
        L = math.hypot(bx - ax, by - ay) or 1
        out.append((bx + (bx - ax) / L * over, by + (by - ay) / L * over))
    return out


def arc(cx, cy, rx, ry, a0, a1, n=16):
    return [(cx + rx * math.cos(math.radians(a0 + (a1 - a0) * i / n)),
             cy + ry * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]


def raster(paths, width, fills=()):
    big = Image.new('L', (G * SS, G * SS), 0)
    d = ImageDraw.Draw(big)
    for f in fills:
        d.polygon([(x * SS, y * SS) for x, y in f], fill=255)
    for p in paths:
        d.line([(x * SS, y * SS) for x, y in p], fill=255, width=max(1, int(width * SS)), joint='curve')
    return np.array(big).reshape(G, SS, G, SS).mean(axis=(1, 3)) > 100


class Pen:
    def __init__(self, seed):
        self.r = random.Random(seed)
        self.paths = []
        self.fills = []

    def add(self, pts, closed=False, passes=1, amt=0.7):
        for k in range(passes):
            dx, dy = (self.r.uniform(-1, 1), self.r.uniform(-1, 1)) if k else (0, 0)
            self.paths.append(wobble([(x + dx, y + dy) for x, y in pts], self.r, amt, closed))

    def mask(self, width):
        return raster(self.paths, width, self.fills)


def backpack(pen, detail=True, cx=108, top=64, bottom=158):
    """Original schoolbag: domed body, handle, flap, front pocket, side pockets."""
    L, R = cx - 38, cx + 38
    h = bottom - top
    body = [(L, bottom - 6)] + [(L, top + 36)] + arc(cx, top + 36, 38, 28, 180, 360)[1:] + [(R, bottom - 6)] \
        + arc(cx, bottom - 6, 38, 6, 0, 180)[1:]
    pen.add(body, closed=True, passes=2)
    pen.add(arc(cx, top - 1, 10, 9, 180, 360))                     # handle
    flap = [(L + 5, top + 52)] + [(L + 5, top + 62)] + arc(cx, top + 62, 33, 10, 180, 0, 12)[1:] + [(R - 5, top + 52)]
    pen.add(flap)
    pen.add(arc(cx, top + 40, 24, 12, 200, 340))                   # top zip
    if detail:
        pen.add([(L + 6, top + 82), (R - 6, top + 82), (R - 4, bottom - 14), (L + 4, bottom - 14)], closed=True)
    pen.add([(L, top + 44), (L - 6, top + 52), (L - 7, bottom - 20), (L, bottom - 14)])    # side pockets
    pen.add([(R, top + 44), (R + 6, top + 52), (R + 7, bottom - 20), (R, bottom - 14)])


def tear(pen, x, y, s=1.0):
    pts = [(x, y - 9 * s), (x + 5 * s, y - 1 * s)] + arc(x, y + 2 * s, 5 * s, 6 * s, 0, 180, 8)[0:] + [(x - 5 * s, y - 1 * s)]
    pen.add(pts, closed=True)


def star(pen, x, y, r=7):
    pts = []
    for i in range(10):
        rr = r if i % 2 == 0 else r * 0.42
        a = math.radians(-90 + i * 36)
        pts.append((x + rr * math.cos(a), y + rr * math.sin(a)))
    pen.add(pts, closed=True)


S_BITS = ["01110", "11011", "11000", "01110", "00011", "11011", "01110"]


def letter_s(pen, x, y, u=4):
    """Bold pixel-block S, each block a slightly off-square (fills, not strokes)."""
    for r, row in enumerate(S_BITS):
        for c, ch in enumerate(row):
            if ch == '1':
                j = lambda: pen.r.uniform(-0.5, 0.5)
                x0, y0 = x + c * u, y + r * u
                pen.fills.append([(x0 + j(), y0 + j()), (x0 + u + j(), y0 + j()), (x0 + u + j(), y0 + u + j()), (x0 + j(), y0 + u + j())])


def scrap(seed, box, rot=0.0, nicks=6):
    """Torn paper scrap mask, wavy edge with a few bites."""
    rnd = random.Random(seed)
    x0, y0, x1, y1 = box
    pts = []
    def edge(a, b, n):
        for i in range(n):
            t = i / n
            pts.append((a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t))
    edge((x0, y0), (x1, y0), 9); edge((x1, y0), (x1, y1), 9); edge((x1, y1), (x0, y1), 9); edge((x0, y1), (x0, y0), 9)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    out = []
    for x, y in pts:
        d = rnd.uniform(-2.2, 2.2)
        if rnd.random() < 0.08:
            d -= rnd.uniform(3, 6)
        ang = math.atan2(y - cy, x - cx)
        out.append((x - d * math.cos(ang) * 0.6 - d * 0, y - d * math.sin(ang) * 0.6))
    c, s = math.cos(rot), math.sin(rot)
    out = [(cx + (x - cx) * c - (y - cy) * s, cy + (x - cx) * s + (y - cy) * c) for x, y in out]
    big = Image.new('L', (G * SS, G * SS), 0)
    ImageDraw.Draw(big).polygon([(x * SS, y * SS) for x, y in out], fill=255)
    return np.array(big).reshape(G, SS, G, SS).mean(axis=(1, 3)) > 127


def shift(m, dx, dy):
    return np.roll(np.roll(m, dy, 0), dx, 1)


def erode(m, n=1):
    for _ in range(n):
        p = np.pad(m, 1)
        m = m & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
    return m


def paper_bg(base, seed, speck=4, folds=()):
    rnd = np.random.RandomState(seed)
    img = np.zeros((G, G, 3)) + base
    n = rnd.randint(-speck, speck + 1, (G // 3, G // 3))   # blotchy 3-unit tone
    img += np.kron(n, np.ones((3, 3)))[:G, :G, None] * 0.8
    for _ in range(40):                                      # tiny scratches
        x, y = rnd.randint(0, G - 4), rnd.randint(0, G - 4)
        for k in range(rnd.randint(2, 4)):
            img[y + k, x + k] -= 14
    for (x, y, ln) in folds:
        img[y, x:x + ln] -= 10
    return img


def compose(bg, layers):
    """layers: (mask, colour, alpha) painted in order onto an RGBA foreground."""
    fg = np.zeros((G, G, 4), float)
    for m, col, a in layers:
        fg[m, :3] = col
        fg[m, 3] = a
    return fg


def up(img, mode):
    a = np.clip(img, 0, 255).astype(np.uint8)
    return Image.fromarray(a, mode).resize((G * 2, G * 2), Image.NEAREST)


def option(name):
    pen = Pen(11)
    layers = []
    if name == 'A':
        bg = paper_bg(PAPER, 3, folds=[(20, 70, 90), (40, 160, 120)])
        backpack(pen); tear(pen, 148, 70, 1.1); star(pen, 70, 70, 6)
        ink = pen.mask(3.6)
        layers = [(ink, INK, 240)]
    elif name == 'B':
        bg = paper_bg(WALL, 5, speck=5)
        sc = scrap(8, (52, 50, 164, 168), rot=-0.05)
        layers = [(shift(sc, 3, 4), INK * 0.5, 90), (sc, PAPER, 255), (sc & ~erode(sc), TAN * 0.75, 255)]
        backpack(pen, detail=True, cx=108, top=66, bottom=156)
        # patch on the pocket, stitched, with the letter
        px0, py0, px1, py1 = 91, 130, 125, 150
        pen.add([(px0, py0), (px1, py0), (px1, py1), (px0, py1)], closed=True, amt=0.4)
        stitch = Pen(2)
        for (ax, ay, bx, by) in [(px0 - 3, py0 - 3, px1 + 3, py0 - 3), (px1 + 3, py0 - 3, px1 + 3, py1 + 3),
                                 (px1 + 3, py1 + 3, px0 - 3, py1 + 3), (px0 - 3, py1 + 3, px0 - 3, py0 - 3)]:
            L = math.hypot(bx - ax, by - ay)
            for i in range(0, int(L), 6):
                t0, t1 = i / L, min(L, i + 3) / L
                stitch.paths.append([(ax + (bx - ax) * t0, ay + (by - ay) * t0), (ax + (bx - ax) * t1, ay + (by - ay) * t1)])
        letter_s(pen, 100, 132, 3)
        layers += [(pen.mask(3.4), INK, 240), (stitch.mask(2.0), INK, 230)]
    elif name == 'C':
        bg = paper_bg(WALL, 9, speck=5)
        sc = scrap(21, (50, 46, 166, 170), rot=0.06)
        layers = [(shift(sc, 3, 4), INK * 0.5, 90), (sc, PAPER, 255), (sc & ~erode(sc), TAN * 0.75, 255)]
        backpack(pen, detail=True, top=62, bottom=154)
        layers.append((pen.mask(3.4), INK, 235))
        red = Pen(4)
        cx = 108
        red.fills.append([(cx + 17, 98), (cx + 27, 98), (cx + 27, 118), (cx + 22, 123), (cx + 17, 118)])  # zip pull
        layers.append((red.mask(3.4), BLOOD, 255))
        layers = [l for l in layers]
    else:  # D
        bg = paper_bg(PAPER, 13, folds=[(30, 60, 70)])
        cx = 108
        pen.add([(cx - 36, 160)] + [(cx - 36, 100)] + arc(cx, 100, 36, 28, 180, 360)[1:] + [(cx + 36, 160)] +
                arc(cx, 160, 36, 5, 0, 180)[1:], closed=True, amt=0.5)
        pen.add(arc(cx, 76, 11, 10, 180, 360), amt=0.4)
        pen.add([(cx - 36, 122), (cx + 36, 122)], amt=0.4)                        # flap line
        pen.add([(cx - 24, 138), (cx + 24, 138), (cx + 24, 160)], amt=0.4)
        pen.add([(cx - 24, 138), (cx - 24, 160)], amt=0.4)
        pen.fills.append([(cx - 6, 116), (cx + 6, 116), (cx + 6, 134), (cx - 6, 134)])
        layers = [(pen.mask(6.0), INK, 250)]
    return bg, compose(bg, layers)


def legacy(bg, fg):
    """Full-bleed 192: the visible middle 288 px of both layers, flattened."""
    b = up(bg, 'RGB').convert('RGBA')
    b.alpha_composite(up(fg, 'RGBA'))
    return b.crop((72, 72, 360, 360)).convert('RGB').resize((192, 192), Image.LANCZOS)


def mask_shape(kind, n):
    y, x = np.mgrid[0:n, 0:n]
    u, v = (x + .5) / n * 2 - 1, (y + .5) / n * 2 - 1
    if kind == 'circle':
        return (u * u + v * v) <= 1
    return (np.abs(u) ** 4 + np.abs(v) ** 4) <= 1


def masked(bg_img, fg_img, kind, size):
    comp = bg_img.convert('RGBA'); comp.alpha_composite(fg_img)
    vis = comp.crop((72, 72, 360, 360)).resize((size, size), Image.LANCZOS)
    a = Image.fromarray((mask_shape(kind, 288) * 255).astype(np.uint8)).resize((size, size), Image.LANCZOS)
    vis.putalpha(a)
    return vis


def preview(items, out):
    rows = len(items)
    cell, pad = 288, 14
    sizes = [('circle', cell), ('squircle', cell), ('circle', 96), ('squircle', 96), ('circle', 48), ('squircle', 48)]
    W = pad + sum(s + pad for _, s in sizes) + 120
    H = pad + rows * (cell + pad)
    sheet = Image.new('RGB', (W, H), (60, 70, 85))
    d = ImageDraw.Draw(sheet)
    for r, (label, bg, fg) in enumerate(items):
        x, y = pad, pad + r * (cell + pad)
        d.text((x, y + cell // 2), label, fill=(255, 255, 255))
        x += 120
        for kind, s in sizes:
            m = masked(bg, fg, kind, s)
            sheet.paste(m, (x, y + (cell - s) // 2), m)
            x += s + pad
    sheet.save(out)


def main(out='/tmp/r28', do_preview=False):
    os.makedirs(out, exist_ok=True)
    items = []
    cur = Image.open(os.path.join(os.path.dirname(__file__), '..', 'app/src/main/res/mipmap-xxxhdpi/ic_launcher_background.png')).convert('RGB')
    curf = Image.open(os.path.join(os.path.dirname(__file__), '..', 'app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png')).convert('RGBA')
    items.append(('CURRENT', cur, curf))
    for n in 'ABCD':
        bg, fg = option(n)
        b, f = up(bg, 'RGB'), up(fg, 'RGBA')
        k = n.lower()
        b.save(f'{out}/opt_{k}_background.png'); f.save(f'{out}/opt_{k}_foreground.png')
        legacy(bg, fg).save(f'{out}/opt_{k}_legacy.png')
        items.append(('OPTION ' + n, b, f))
    if do_preview:
        preview(items, os.path.join(out, 'compare.png'))


if __name__ == '__main__':
    a = [x for x in sys.argv[1:] if not x.startswith('--')]
    main(*(a[:1]), do_preview='--preview' in sys.argv)
