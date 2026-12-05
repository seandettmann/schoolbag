"""Adds the room backdrops (T19, docs/backgrounds.md) to an art bundle.

    python3 tools/artbundle/cut_backdrops.py --backdrop <extraction/gfx/backdrop> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/backdrops.png   the 12 room looks, tinted, and the quiet wall, packed on one RGB sheet
    sheets/backdrops_dark.png  the same 12 room looks untinted plus the 24 FLOOR_LOOKS, as cut
    regions.json           bd_<look> for each look in LOOKS and bd_wall, and bdd_<look> for each look
                           in LOOKS and FLOOR_LOOKS (nothing else is touched)

The HUD tiles a look's patch at 3x behind the page, so each patch has to join
itself without a seam: every patch is checked, as cut, for that and for staying
dark (it is then tinted onto the quiet wall's pale tones, see TINT, and checked
again for those). bd_wall is the quiet wall itself (see WALL_COLOR). How a patch is made:
    grid    cut on the sheet's own tile grid, a whole number of repeats wide and
            high (the Cathedral's L-floor is a checkerboard of 26 px slabs whose
            outlines are part of the art: a crop that starts on a grid line and
            is a whole number of 52 px repeats continues itself)
    blend   a wall-free crop of a room's floor; the patch's right and bottom
            edges are cross-faded with the pixels just past them, so the far
            edge flows into the near one (no outline, no brightness step)
    once    drawn once at 3x, never tiled (the planetarium's starfield)
    blocks  the I AM ERROR room's blocky colours, built from effects_error.png
    mirror  (phase 3) another look's patch flipped left to right, desaturated 70%,
            tinted cool, and scaled back to that patch's mean: the Mirror floors
Every patch is then darkened by the look's factor (never brightened).

The curse room has no art: the app tints today's floor. Left out on purpose:
the black market (22) and the ultra secret room (29) have no backdrop of their
own in backdrops.xml (29 is "reserved"), so which floor they show can't be known
from the extraction.

Game art: the output goes in the private art repo, never here.
"""
import argparse, io, json, math, os, random
import numpy as np
from PIL import Image

MAX_LUMA = 45.0      # mean Rec.601 luminance of a patch
MAX_SEAM = 1.5       # a tiled join may be at most this much sharper than the sharpest step inside the patch (see seams); a plank edge that falls on the join is a natural one
MAX_STEP = 4.0       # and the mean luminance of the 8 edge rows (columns) on either side of a join may differ by at most this
FLOOR = (64, 64, 144, 72)   # inside the first floor variant of a 520 x 468 backdrop sheet: clear of the walls' shadows, and with BLEND px to spare before the floor ends (x 232, y 156)
BLEND = 16           # px of cross-fade for 'blend'
DARKROOM = (72, 66, 144, 72)   # (72, 72) runs into transparent pixels

# look -> (room types it serves, source file, mode, crop (x, y, w, h), factor)
# For 'mirror' the source field is the name of the look it is made from (crop None).
# Phase 3 looks serve no room type yet (the app picks them by the floor's backdrop).
# Their factor is min(1, floor(42 / raw mean * 100) / 100): a mean of about 42, never brightened.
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


# The floors' own dark looks (v0.4.0's 24, copied verbatim; Settings > Backgrounds, docs/backgrounds-settings.md).
# They serve no room type: the app picks them by the floor's backdrop. They share make() and the checks with
# LOOKS, but are only packed on the dark sheet. Their factor is min(1, floor(42 / raw mean * 100) / 100):
# a mean of about 42, never brightened.
FLOOR_LOOKS = [
    ('cellar',      (),      '02_cellar.png',             'blend', FLOOR, 0.50),
    ('burning',     (),      '13_the burning basement.png', 'blend', FLOOR, 0.73),
    ('downpour',    (),      '01x_downpour.png',          'blend', FLOOR, 0.42),
    ('dross',       (),      '02x_dross.png',             'blend', FLOOR, 0.79),
    ('mirror_downpour', (),  'downpour',                  'mirror', None, 1.0),
    ('mirror_dross', (),     'dross',                     'mirror', None, 1.0),
    ('caves',       (),      '03_caves.png',              'blend', FLOOR, 0.68),
    ('catacombs',   (),      '04_catacombs.png',          'blend', FLOOR, 0.82),
    ('flooded',     (),      '14_the drowned caves.png',  'blend', FLOOR, 0.91),
    ('mines',       (),      '03x_mines.png',             'blend', FLOOR, 0.98),
    ('ashpit',      (),      '04x_ashpit.png',            'blend', FLOOR, 0.81),
    ('depths',      (),      '05_depths.png',             'blend', FLOOR, 1.0),
    ('necropolis',  (),      '06_necropolis.png',         'blend', FLOOR, 1.0),
    ('dank',        (),      '15_the dank depths.png',    'blend', FLOOR, 1.0),
    ('mausoleum',   (),      '05x_mausoleum.png',         'blend', FLOOR, 0.92),
    ('gehenna',     (),      '06x_gehenna.png',           'blend', FLOOR, 1.0),
    ('womb',        (),      '07_the womb.png',           'blend', FLOOR, 1.0),
    ('utero',       (),      '08_utero.png',              'blend', FLOOR, 1.0),
    ('scarred',     (),      '16_the scarred womb.png',   'blend', FLOOR, 0.31),
    ('corpse',      (),      '07x_corpse.png',            'blend', FLOOR, 0.60),
    ('bluewomb',    (),      '18_blue womb.png',          'blend', FLOOR, 0.58),
    ('darkroom',    (),      '12_darkroom.png',           'blend', DARKROOM, 1.0),
    ('chest',       (),      '11_chest.png',              'blend', FLOOR, 0.70),
    ('home',        (),      '0fx_hallway.png',           'blend', FLOOR, 0.62),
]


# The quiet look (Dec 4 2026, Sean's pick #3): every ordinary room and floor shows the pale wall of the
# welcome page, flat and vignetted, with no doodles; the special rooms keep their own floors, tinted
# towards that wall so nothing on the page changes much. A patch is cut and checked exactly as before
# (dark, seamless), then tinted: out = WALLC + (px - mean) * gain + (mean - mean luminance) * chroma.
WALL_COLOR = (196, 180, 170)     # the wall's colour before its vignette
WALL_VIGNETTE = 0.22             # how much the corners darken
WALL_SIZE = (316, 276)           # 310 x 270 game pixels (the bottom screen) and 3 all round, for the pixel shift
TINT_BASE = (190, 175, 166)      # a tinted patch's mean colour
MIN_TINT_LUMA, MAX_TINT_LUMA = 165.0, 200.0
# look -> (contrast gain, chroma kept)
TINT = {
    'shop': (1.4, 0.8), 'library': (1.4, 0.8), 'sacrifice': (1.8, 2.0), 'devil': (3.2, 3.0),
    'angel': (1.1, 0.45), 'dice': (1.5, 0.35), 'planetarium': (1.0, 0.5), 'error': (1.4, 0.8),
    'secret': (1.6, 1.5), 'arcade': (1.6, 2.0), 'isaac': (1.4, 0.8), 'barren': (1.4, 0.8),
}


def tint(p, name):
    """The patch p (dark, as cut) moved onto the quiet wall's tones."""
    gain, chroma = TINT[name]
    a = np.asarray(p, dtype=float)
    m = a.mean(axis=(0, 1))
    out = np.array(TINT_BASE, dtype=float) + (a - m) * gain + (m - m.mean()) * chroma
    return Image.fromarray(np.clip(np.floor(out + 0.5), 0, 255).astype('uint8'))


def wall():
    """The quiet wall: one flat colour, darker towards the corners."""
    w, h = WALL_SIZE
    y, x = np.mgrid[0:h, 0:w]
    d = np.sqrt(((x - w / 2) / (w / 2)) ** 2 + ((y - h / 2) / (h / 2)) ** 2) / 1.414
    k = 1 - WALL_VIGNETTE * np.clip((d - 0.45) / 0.55, 0, 1) ** 2
    a = np.array(WALL_COLOR, dtype=float)[None, None, :] * k[..., None]
    return Image.fromarray(np.clip(np.floor(a + 0.5), 0, 255).astype('uint8'))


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


def mirror(p):
    """The Mirror floors: p flipped left to right, 70% towards its grey (Rec.601), the
    channels times (0.82, 1.0, 1.30), then scaled so the mean luminance is p's."""
    a = np.asarray(p, dtype=float)
    t = luma(a)
    a = a[:, ::-1]
    g = (0.299 * a[..., 0] + 0.587 * a[..., 1] + 0.114 * a[..., 2])[..., None]
    a = (0.3 * a + 0.7 * g) * np.array([0.82, 1.0, 1.30])
    a = a * (t / luma(a))
    return Image.fromarray(np.clip(np.floor(a + 0.5), 0, 255).astype('uint8'))


def make(backdrop, look, made=None):
    name, rooms, src, mode, crop, k = look
    if mode == 'mirror':
        return mirror(made[src])
    x, y, w, h = crop
    if mode == 'blocks':
        a = blocks(find(backdrop, src), w, h)
    else:
        raw = Image.open(find(backdrop, src))
        im = raw.convert('RGB')
        if mode == 'blend':
            assert np.array(raw.convert('RGBA'))[y:y + h + BLEND, x:x + w + BLEND, 3].min() == 255, \
                '%s: the crop and its blend margin are not fully opaque' % name
            a = seamless(np.array(im.crop((x, y, x + w + BLEND, y + h + BLEND))).astype(float), w, h, BLEND)
        else:
            a = np.array(im.crop((x, y, x + w, y + h))).astype(float)
    return Image.fromarray(np.clip(np.floor(a * k + 0.5), 0, 255).astype('uint8'))


def png_size(im):
    b = io.BytesIO()
    im.save(b, 'PNG', optimize=True)
    return len(b.getvalue())


def pack(patches, sw=640):
    """Shelf packing, tallest first, on a sheet sw wide: (sheet, {name: (x, y)})."""
    order = sorted(patches, key=lambda lp: (-lp[1].height, lp[0][0]))
    x, y, rowh, pos = 0, 0, 0, {}
    for l, p in order:
        if x + p.width > sw:
            x, y, rowh = 0, y + rowh, 0
        pos[l[0]] = (x, y)
        x += p.width
        rowh = max(rowh, p.height)
    sheet = Image.new('RGB', (sw, y + rowh), (0, 0, 0))
    for l, p in patches:
        sheet.paste(p, pos[l[0]])
    return sheet, pos


def add(backdrop, bundle, report=None):
    patches, made = [], {}
    for l in LOOKS + FLOOR_LOOKS:
        made[l[0]] = make(backdrop, l, made)
        patches.append((l, made[l[0]]))
    for l, p in patches:
        lum = luma(p)
        assert lum <= MAX_LUMA, '%s is too bright for the HUD: %.1f' % (l[0], lum)
        if l[3] != 'once':
            hs, vs, st = seams(p)
            assert max(hs, vs) <= MAX_SEAM and st <= MAX_STEP, '%s shows a seam when tiled: %.2f %.2f, step %.1f' % (l[0], hs, vs, st)
    dark = patches                    # the 12 room looks as cut, and the 24 floor looks
    patches = [(l, tint(p, l[0])) for l, p in patches[:len(LOOKS)]]
    for l, p in patches:
        lum = luma(p)
        assert MIN_TINT_LUMA <= lum <= MAX_TINT_LUMA, '%s tinted to %.1f, outside the quiet wall\'s tones' % (l[0], lum)
    patches.append((('wall', (), None, 'wall', None, 1.0), wall()))
    sheet, pos = pack(patches)
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    sheet.save(os.path.join(bundle, 'sheets', 'backdrops.png'), optimize=True)
    dsheet, dpos = pack(dark)
    dsheet.save(os.path.join(bundle, 'sheets', 'backdrops_dark.png'), optimize=True)
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    new = {}
    for l, p in patches:
        new['bd_' + l[0]] = ['backdrops.png', pos[l[0]][0], pos[l[0]][1], p.width, p.height]
    for l, p in dark:
        new['bdd_' + l[0]] = ['backdrops_dark.png', dpos[l[0]][0], dpos[l[0]][1], p.width, p.height]
    # drop what an earlier run added and this one doesn't; a key that stays keeps its place in the file
    regions = {k: v for k, v in regions.items() if not k.startswith(('bd_', 'bdd_')) or k in new}
    regions.update(new)
    json.dump(regions, open(rpath, 'w'))
    if report is not None:
        report.extend(patches)
    print('backdrops: %d looks on a %d x %d sheet (%d bytes), %d dark looks on a %d x %d sheet (%d bytes)' % (
          len(patches), sheet.width, sheet.height, os.path.getsize(os.path.join(bundle, 'sheets', 'backdrops.png')),
          len(dark), dsheet.width, dsheet.height, os.path.getsize(os.path.join(bundle, 'sheets', 'backdrops_dark.png'))))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--backdrop', required=True, help="the game's gfx/backdrop folder")
    ap.add_argument('--out', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.backdrop, a.out)


if __name__ == '__main__':
    main()
