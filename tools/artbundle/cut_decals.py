"""Adds the floor decals (T103a, docs/tickets-0.4.md) to an art bundle.

    python3 tools/artbundle/cut_decals.py --grid <extraction/gfx/grid> --backdrop <extraction/gfx/backdrop> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/decals.png   the small props (bones, plants, rubble) of each floor's props sheet, darkened
                        to sit on that floor's dark look, packed on one RGBA sheet
    regions.json        dc_<look>_<i> for every look in LOOKS (i = 0 .. n-1; looks that share a props
                        sheet and darkening point at the same rectangles)

Run it after cut_backdrops: the darkening reads the bundle's own bdd_<look> regions
(floor_basement for the basement). Pieces are cut as the mock-up did (backgrounds-immersive-dec18
gen3.comps_of): alpha > 40 is the prop, connected pieces are found on the mask grown by 2 px, a
piece is kept if its masked area is 12 to 600 px squared, and its whole bounding box is cropped.
Darkening: k = min(1, dark_k * 1.25), dark_k = min(1, luma(look region) / max(1, luma(raw backdrop
sheet [64:136, 64:208]))); RGB is multiplied by k, alpha is left alone.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os
import numpy as np
from PIL import Image
from scipy import ndimage

# look: (backdrop sheet for the darkening factor, props sheet), from the mock-up's gen4.py
LOOKS = {
    'basement': ('01_basement.png', 'props_01_basement.png'), 'cellar': ('02_cellar.png', 'props_01_basement.png'),
    'burning': ('13_the burning basement.png', 'props_01_basement.png'), 'downpour': ('01x_downpour.png', 'props_01x_downpour.png'),
    'dross': ('02x_dross.png', 'props_02x_dross.png'),
    'mirror_downpour': ('01x_downpour.png', 'props_01x_downpour.png'), 'mirror_dross': ('02x_dross.png', 'props_02x_dross.png'),
    'caves': ('03_caves.png', 'props_03_caves.png'), 'catacombs': ('04_catacombs.png', 'props_03_caves.png'),
    'flooded': ('14_the drowned caves.png', 'props_03_caves.png'), 'mines': ('03x_mines.png', 'props_03x_mines.png'),
    'ashpit': ('04x_ashpit.png', 'props_03x_mines.png'),
    'depths': ('05_depths.png', 'props_05_depths.png'), 'necropolis': ('06_necropolis.png', 'props_05_depths.png'),
    'dank': ('15_the dank depths.png', 'props_05_depths.png'), 'mausoleum': ('05x_mausoleum.png', 'props_05_depths.png'),
    'gehenna': ('06x_gehenna.png', 'props_09_sheol.png'),
    'womb': ('07_the womb.png', 'props_07_the womb.png'), 'utero': ('08_utero.png', 'props_07_utero.png'),
    'scarred': ('16_the scarred womb.png', 'props_07_the womb.png'), 'corpse': ('07x_corpse.png', 'props_07_the corpse.png'),
    'bluewomb': ('18_blue womb.png', 'props_07_the womb_blue.png'), 'devil': ('09_sheol.png', 'props_09_sheol.png'),
    'angel': ('10_cathedral.png', 'props_10_cathedral.png'), 'darkroom': ('12_darkroom.png', 'props_11_chest.png'),
    'chest': ('11_chest.png', 'props_11_chest.png'), 'home': ('0ex_isaacs_bedroom.png', 'props_0ex_isaacs_bedroom.png'),
}
MIN_AREA, MAX_AREA, GROW = 12, 600, 2
BOOST = 1.25
SHEET_W = 512


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def luma(a):
    a = np.asarray(a, dtype=float)
    return float((0.299 * a[..., 0] + 0.587 * a[..., 1] + 0.114 * a[..., 2]).mean())


def comps_of(path):
    """The mock-up's comps_of: RGBA crops (float) of the props sheet's small pieces."""
    p = np.array(Image.open(path).convert('RGBA')).astype(float)
    mask = p[..., 3] > 40
    lab, _ = ndimage.label(ndimage.binary_dilation(mask, iterations=GROW))
    out = []
    for i, sl in enumerate(ndimage.find_objects(lab)):
        m = (lab[sl] == i + 1) & mask[sl]
        if MIN_AREA <= m.sum() <= MAX_AREA:
            out.append(p[sl].copy())
    return out


def look_luma(bundle, regions, look):
    f, x, y, w, h = regions['floor_basement' if look == 'basement' else 'bdd_' + look]
    return luma(np.array(Image.open(os.path.join(bundle, 'sheets', f)).convert('RGB').crop((x, y, x + w, y + h))))


def factor(grid, backdrop, bundle, regions, look, sheet=None):
    raw = np.array(Image.open(find(backdrop, sheet or LOOKS[look][0])).convert('RGBA')).astype(float)[64:136, 64:208, :3]
    return min(1.0, min(1.0, look_luma(bundle, regions, look) / max(1, luma(raw))) * BOOST)


def pack(pieces, sw=SHEET_W):
    """Shelf packing in the given order (tallest first, stable): ([(x, y)], sheet height)."""
    order = sorted(range(len(pieces)), key=lambda i: (-pieces[i].shape[0], i))
    x = y = rowh = 0
    pos = [None] * len(pieces)
    for i in order:
        h, w = pieces[i].shape[:2]
        if x + w > sw:
            x, y, rowh = 0, y + rowh, 0
        pos[i] = (x, y)
        x += w
        rowh = max(rowh, h)
    return pos, y + rowh


def add(grid, backdrop, bundle):
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath))
    groups = {}      # (props sheet, k rounded) -> [looks]
    for look, (sn, pn) in LOOKS.items():
        k = round(factor(grid, backdrop, bundle, regions, look), 2)
        groups.setdefault((pn, k), []).append(look)
    cut = {}
    for (pn, k), looks in groups.items():
        cut[(pn, k)] = [np.clip(np.floor(np.concatenate([c[..., :3] * k, c[..., 3:]], axis=2) + 0.5), 0, 255).astype('uint8')
                        for c in comps_of(find(grid, pn))]
    keys = list(groups)
    flat = [(g, c) for g in keys for c in cut[g]]
    pos, height = pack([c for _, c in flat])
    sheet = Image.new('RGBA', (SHEET_W, height), (0, 0, 0, 0))
    rect = {g: [] for g in keys}
    for (g, c), (x, y) in zip(flat, pos):
        sheet.paste(Image.fromarray(c, 'RGBA'), (x, y))
        rect[g].append([x, y, c.shape[1], c.shape[0]])
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    sheet.save(os.path.join(bundle, 'sheets', 'decals.png'), optimize=True)
    new = {}
    for g, looks in groups.items():
        for look in looks:
            for i, r in enumerate(rect[g]):
                new['dc_%s_%d' % (look, i)] = ['decals.png'] + r
    regions = {k: v for k, v in regions.items() if not k.startswith('dc_') or k in new}
    regions.update(new)
    json.dump(regions, open(rpath, 'w'))
    counts = {look: len(rect[g]) for g, ls in groups.items() for look in ls}
    assert all(counts[l] >= 1 for l in LOOKS), 'a look has no decal: %s' % [l for l in LOOKS if counts[l] < 1]
    print('decals: %s' % ', '.join('%s %d' % (l, counts[l]) for l in LOOKS))
    print('decals: %d groups, %d pieces on a %d x %d sheet (%d bytes, %d bytes decoded)' % (
        len(groups), len(flat), SHEET_W, height, os.path.getsize(os.path.join(bundle, 'sheets', 'decals.png')), SHEET_W * height * 4))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--grid', required=True, help="the game's gfx/grid folder (the props sheets)")
    ap.add_argument('--backdrop', required=True, help="the game's gfx/backdrop folder (for the darkening)")
    ap.add_argument('--out', required=True, help='the art bundle to add to (cut_backdrops already run)')
    a = ap.parse_args()
    add(a.grid, a.backdrop, a.out)


if __name__ == '__main__':
    main()
