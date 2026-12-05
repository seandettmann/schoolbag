"""Adds the wall doodles (docs/backgrounds-settings.md, section d and f) to an art bundle.

    python3 tools/artbundle/cut_walldoodles.py --ui <extraction/gfx/ui> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/walldoodles.png   three 316 x 276 layers stacked, in INK_1 on transparent
    regions.json             wd_title, wd_empty, wd_scatter (nothing else is touched)

The game's own menu art has pencil doodles on a pale wall: pixels of one flat
colour (SRC, within L1 distance TOL, alpha > 0) are the pencil, everything else
is dropped. A layer is the doodles that fall around the page (the HUD draws it
behind the tab's page), in game pixels with a 3 px margin all round for the
pixel shift, like the quiet wall (cut_backdrops.WALL_SIZE). The app tints them:
INK_1 on the pale wall, additive on a dark one.

    wd_title    main menu / titlemenu.png: its left 150 and right 150 columns
    wd_empty    main menu / emptyscreen.png: its left 155 and right 155 columns
    wd_scatter  eight pieces of main menu / sketch.png and sketches.png

Where the HUD draws its own things (the numbers column, the floor line, the
hearts, the active item, the pickups' scrap) a doodle would sit under text, so
every doodle (a connected piece of pencil, grown by 2 px) that touches those
rectangles is dropped whole (and, in wd_empty, the game's "ISAAC" lettering: EXTRA_KEEP_OUT).

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os
import numpy as np
from PIL import Image
from scipy import ndimage

SRC = (185, 169, 165)    # the pencil's colour in the menu art
TOL = 6                  # L1 distance
INK_1 = (55, 43, 45, 255)
GAME = (310, 270)        # the bottom screen, in game pixels
MARGIN = 3
SIZE = (GAME[0] + 2 * MARGIN, GAME[1] + 2 * MARGIN)    # 316 x 276
GROW = 2                 # a doodle counts as touching a rectangle this many px before it does
# (x0, y0, x1, y1) in game pixels, the end excluded
KEEP_OUT = {
    'numbers': (28, 108, 54, 264),
    'floor line': (175, 2, 310, 20),
    'hearts': (46, 4, 142, 33),
    'active': (0, 0, 46, 46),
    'pickups scrap': (4, 42, 66, 110),
}
# Not in the spec's list, but its intent: emptyscreen.png carries the game's "ISAAC" lettering (and its
# lightning stroke) at game x 152-277, y 42-150, which the listed rectangles don't reach.
EXTRA_KEEP_OUT = {'empty': {'ISAAC lettering': (150, 38, 280, 152)}}
MENU = 'main menu'
# layer -> pieces (sheet file, source box (x0, y0, x1, y1), x, y in game pixels)
LAYERS = [
    ('title', [('titlemenu.png', (0, 0, 150, 270), 0, 0),
               ('titlemenu.png', (330, 0, 480, 270), 160, 0)]),
    ('empty', [('emptyscreen.png', (0, 0, 155, 270), 0, 0),
               ('emptyscreen.png', (325, 0, 480, 270), 155, 0)]),
    ('scatter', [('sketch.png', (214, 10, 256, 68), 54, 150),
                 ('sketch.png', (207, 161, 256, 193), 2, 240),
                 ('sketches.png', (9, 101, 62, 144), 140, 14),
                 ('sketch.png', (0, 148, 45, 209), 290, 60),
                 ('sketches.png', (196, 92, 243, 135), 40, 236),
                 ('sketch.png', (41, 196, 82, 254), 56, 90),
                 ('sketches.png', (7, 101, 65, 147), 150, 236),
                 ('sketches.png', (127, 84, 180, 131), 252, 190)]),
]


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def pencil(path, box):
    """The boolean mask of the pencil pixels inside box of the sheet at path."""
    a = np.asarray(Image.open(path).convert('RGBA')).astype(int)
    x0, y0, x1, y1 = box
    a = a[y0:y1, x0:x1]
    return (np.abs(a[..., :3] - np.array(SRC)).sum(axis=-1) <= TOL) & (a[..., 3] > 0)


def keep_out(name):
    """The canvas mask of the rectangles the HUD's own things use (and the layer's extras), grown by GROW."""
    k = np.zeros((SIZE[1], SIZE[0]), bool)
    for x0, y0, x1, y1 in list(KEEP_OUT.values()) + list(EXTRA_KEEP_OUT.get(name, {}).values()):
        k[y0 + MARGIN:y1 + MARGIN, x0 + MARGIN:x1 + MARGIN] = True
    return ndimage.binary_dilation(k, structure=np.ones((3, 3), bool), iterations=GROW)


def layer(ui, name, pieces, stats):
    """The canvas mask of one layer: each piece placed, split into doodles, the doodles under the keep-out dropped."""
    out = np.zeros((SIZE[1], SIZE[0]), bool)
    ko = keep_out(name)
    for sheet, box, x, y in pieces:
        m = pencil(find(os.path.join(ui, MENU), sheet), box)
        c = np.zeros_like(out)
        h, w = m.shape
        x, y = x + MARGIN, y + MARGIN
        hh, ww = min(h, SIZE[1] - y), min(w, SIZE[0] - x)       # a piece may run off the bottom: it is cut off
        c[y:y + hh, x:x + ww] = m[:hh, :ww]
        lab, n = ndimage.label(c, structure=np.ones((3, 3), bool))
        bad = np.unique(lab[ko & (lab > 0)])
        stats.append((sheet, box, n, len(bad), int(c.sum())))
        out |= c & ~np.isin(lab, bad)
    return out


def sheet_of(ui, stats=None):
    """The walldoodles sheet (RGBA, the layers stacked) and {layer: (x, y, w, h)}."""
    w, h = SIZE
    sheet = np.zeros((h * len(LAYERS), w, 4), np.uint8)
    sheet[...] = (INK_1[0], INK_1[1], INK_1[2], 0)    # transparent, with the ink's colour so a filtered edge doesn't darken
    pos = {}
    for i, (name, pieces) in enumerate(LAYERS):
        m = layer(ui, name, pieces, stats if stats is not None else [])
        assert m.any(), 'wd_%s is empty' % name
        sheet[i * h:(i + 1) * h][m] = INK_1
        pos['wd_' + name] = ['walldoodles.png', 0, i * h, w, h]
    return Image.fromarray(sheet, 'RGBA'), pos


def add(ui, bundle, stats=None):
    sheet, pos = sheet_of(ui, stats)
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    path = os.path.join(bundle, 'sheets', 'walldoodles.png')
    sheet.save(path, optimize=True)
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions = {k: v for k, v in regions.items() if not k.startswith('wd_') or k in pos}
    regions.update(pos)
    json.dump(regions, open(rpath, 'w'))
    print('walldoodles: %d layers on a %d x %d sheet (%d bytes)' % (len(pos), sheet.width, sheet.height, os.path.getsize(path)))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help="the game's gfx/ui folder")
    ap.add_argument('--out', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    stats = []
    add(a.ui, a.out, stats)
    for s in stats:
        print('  %s %s: %d doodles, %d dropped, %d px' % s)


if __name__ == '__main__':
    main()
