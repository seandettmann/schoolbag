"""Adds the room backdrops (T19, docs/backgrounds.md) to an art bundle.

    python3 tools/artbundle/cut_backdrops.py --backdrop <extraction/gfx/backdrop> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/backdrops.png   every look's floor patch, packed on one RGB sheet
    regions.json           bd_<look> for each look in LOOKS (nothing else is touched)

The HUD tiles a look's patch at 3x behind the page, so each patch has to join
itself without a seam, and has to stay dark (hearts, stats and the floor name sit
straight on it): every patch is checked for both. How a patch is made:
    grid    cut on the sheet's own tile grid, a whole number of repeats wide and
            high (the Cathedral's L-floor is a checkerboard of 26 px slabs whose
            outlines are part of the art: a crop that starts on a grid line and
            is a whole number of 52 px repeats continues itself)
    blend   a wall-free crop of a room's floor; the patch's right and bottom
            edges are cross-faded with the pixels just past them, so the far
            edge flows into the near one (no outline, no brightness step)
    once    drawn once at 3x, never tiled (the planetarium's starfield)
    blocks  the I AM ERROR room's blocky colours, built from effects_error.png
Every patch is then darkened by the look's factor (never brightened).

The curse room has no art: the app tints today's floor. Left out on purpose:
the black market (22) and the ultra secret room (29) have no backdrop of their
own in backdrops.xml (29 is "reserved"), so which floor they show can't be known
from the extraction.

Game art: the output goes in the private art repo, never here.
"""
import argparse, io, json, os, random
import numpy as np
from PIL import Image

MAX_LUMA = 45.0      # mean Rec.601 luminance of a patch
MAX_SEAM = 1.5       # a tiled join may be at most this much sharper than the sharpest step inside the patch (see seams); a plank edge that falls on the join is a natural one
MAX_STEP = 4.0       # and the mean luminance of the 8 edge rows (columns) on either side of a join may differ by at most this
FLOOR = (64, 64, 144, 72)   # inside the first floor variant of a 520 x 468 backdrop sheet: clear of the walls' shadows, and with BLEND px to spare before the floor ends (x 232, y 156)
BLEND = 16           # px of cross-fade for 'blend'

# look -> (room types it serves, source file, mode, crop (x, y, w, h), factor)
LOOKS = [
    ('shop',        (2,),    '0b_shop.png',               'blend', FLOOR, 0.60),
    ('library',     (12,),   '0a_library.png',            'blend', FLOOR, 0.84),
    ('sacrifice',   (13,),   '0g_sacrificeroom.png',      'blend', FLOOR, 1.0),
    ('devil',       (14,),   '09_sheol.png',              'blend', FLOOR, 1.0),
    ('angel',       (15,),   '10_lcathedralfloor.png',    'grid',  (12, 12, 312, 104), 0.91),
    ('dice',        (21,),   '0e_diceroom.png',           'blend', FLOOR, 0.70),
    ('planetarium', (24,),   'planetarium_blue_base.png', 'once',  (115, 37, 370, 326), 1.0),
    ('error',       (3,),    'effects_error.png',         'blocks', (0, 0, 300, 200), 0.50),
    ('secret',      (7, 8),  '0f_secretroom.png',         'blend', FLOOR, 0.80),
    ('arcade',      (9,),    '0e_arcade.png',             'blend', FLOOR, 1.0),
    ('isaac',       (18,),   '0c_isaacsroom.png',         'blend', FLOOR, 0.50),
    ('barren',      (19,),   '0d_barrenroom.png',         'blend', FLOOR, 0.62),
]


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def luma(a):
    a = np.asarray(a, dtype=float)
    return float((0.299 * a[..., 0] + 0.587 * a[..., 1] + 0.114 * a[..., 2]).mean())


def seamless(s, w, h, m):
    """s is the (h + m) x (w + m) crop; returns the h x w patch whose right (bottom) edge
    flows into its left (top) one: the first m columns (rows) fade from the pixels
    just past the far edge into the crop's own."""
    t = s[:, :w + m].copy()
    a = (np.arange(m) + 1.0) / (m + 1)
    t[:, :m] = t[:, :m] * a[None, :, None] + t[:, w:w + m] * (1 - a)[None, :, None]
    t = t[:, :w]
    t[:m] = t[:m] * a[:, None, None] + t[h:h + m] * (1 - a)[:, None, None]
    return t[:h]


def blocks(src, w, h, seed=19):
    """The I AM ERROR room's floor: 100 px blocks (the game draws effects_error.png's
    25 px squares at 400%), in the order of a fixed shuffle. 4x4 art px per block, so
    the patch is flat colour and tiles exactly."""
    sq = Image.open(src).convert('RGB')
    cells = [(0, 0), (26, 0), (26, 26), (52, 0), (78, 0), (0, 26)]   # the animation's frames
    cols = [sq.getpixel((x + 12, y + 12)) for x, y in cells]
    rnd = random.Random(seed)
    out = np.zeros((h, w, 3))
    bs = 100
    prev = None
    for j in range(h // bs):
        for i in range(w // bs):
            c = rnd.choice([c for c in cols if c != prev])
            out[j * bs:(j + 1) * bs, i * bs:(i + 1) * bs] = c
            prev = c
    return out


def seams(t):
    """(horizontal, vertical, brightness step) of a patch tiled with itself.
    The first two: the join's step over the largest step between any two neighbouring
    columns (rows) inside the patch, the join being the difference between the last and the
    first column (row) averaged over the rows (columns). Up to 1 it is no sharper than the
    patch's own sharpest line. The third: the largest difference in mean luminance between
    the 8 columns (rows) on one side of a join and the 8 on the other."""
    t = np.asarray(t, dtype=float)
    out, step = [], 0.0
    for a in (t, t.transpose(1, 0, 2)):
        inner = np.abs(np.diff(a, axis=1)).mean(axis=(0, 2)).max()
        join = np.abs(a[:, 0] - a[:, -1]).mean()
        out.append(join / max(inner, 1.0))
        step = max(step, abs(luma(a[:, :8]) - luma(a[:, -8:])))
    return out[0], out[1], step


def make(backdrop, look):
    name, rooms, src, mode, (x, y, w, h), k = look
    if mode == 'blocks':
        a = blocks(find(backdrop, src), w, h)
    else:
        im = Image.open(find(backdrop, src)).convert('RGB')
        if mode == 'blend':
            a = seamless(np.array(im.crop((x, y, x + w + BLEND, y + h + BLEND))).astype(float), w, h, BLEND)
        else:
            a = np.array(im.crop((x, y, x + w, y + h))).astype(float)
    return Image.fromarray(np.clip(np.floor(a * k + 0.5), 0, 255).astype('uint8'))


def png_size(im):
    b = io.BytesIO()
    im.save(b, 'PNG', optimize=True)
    return len(b.getvalue())


def add(backdrop, bundle, report=None):
    patches = [(l, make(backdrop, l)) for l in LOOKS]
    for l, p in patches:
        lum = luma(p)
        assert lum <= MAX_LUMA, '%s is too bright for the HUD: %.1f' % (l[0], lum)
        if l[3] != 'once':
            hs, vs, st = seams(p)
            assert max(hs, vs) <= MAX_SEAM and st <= MAX_STEP, '%s shows a seam when tiled: %.2f %.2f, step %.1f' % (l[0], hs, vs, st)
    # shelf packing, tallest first, on a sheet 640 wide
    order = sorted(patches, key=lambda lp: (-lp[1].height, lp[0][0]))
    sw, x, y, rowh, pos = 640, 0, 0, 0, {}
    for l, p in order:
        if x + p.width > sw:
            x, y, rowh = 0, y + rowh, 0
        pos[l[0]] = (x, y)
        x += p.width
        rowh = max(rowh, p.height)
    sheet = Image.new('RGB', (sw, y + rowh), (0, 0, 0))
    for l, p in patches:
        sheet.paste(p, pos[l[0]])
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    sheet.save(os.path.join(bundle, 'sheets', 'backdrops.png'), optimize=True)
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions = {k: v for k, v in regions.items() if not k.startswith('bd_')}
    for l, p in patches:
        regions['bd_' + l[0]] = ['backdrops.png', pos[l[0]][0], pos[l[0]][1], p.width, p.height]
    json.dump(regions, open(rpath, 'w'))
    if report is not None:
        report.extend(patches)
    print('backdrops: %d looks on a %d x %d sheet (%d bytes)' % (len(patches), sheet.width, sheet.height,
          os.path.getsize(os.path.join(bundle, 'sheets', 'backdrops.png'))))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--backdrop', required=True, help="the game's gfx/backdrop folder")
    ap.add_argument('--out', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.backdrop, a.out)


if __name__ == '__main__':
    main()
