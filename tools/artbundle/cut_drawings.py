"""Cuts the game's loading-screen drawings for the welcome and death pages and
adds them to an art bundle.

    python3 tools/artbundle/cut_drawings.py --ui <extraction/gfx/ui> --bundle <art bundle> [--list docs/loading-drawings.md]

The numbering, the file names and Sean's sort (welcome / death / both / cut) are
in docs/loading-drawings.md; a cut drawing is left out. Each drawing is a pair of
frames (X.png, X_2.png; numbers 57 to 76 are in greedmode/) that swap like the
title screen's Press Start drawing.

Adds to the bundle (replacing what an earlier run added):
    sheets/drawings.png   one sheet with every frame
    regions.json          dr<N>_a and dr<N>_b: the two frames of drawing N, in the
                          menus' ink, both cut to the one box that holds the drawn
                          part of both (so the frames swap without a jump, and the
                          app centres a picture by what shows of it)
    data/drawings.json    {"use": {"<N>": "welcome" | "death" | "both"}}

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, re
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
INK = (55, 43, 45)            # the main menu words' ink, as the welcome page's pictures
FAINT = 32                    # the drawings' faintest halo (alpha 15, 31 of 255) is dropped: invisible, and it only widens the box


def listing(path):
    """[(number, frame 1 file, frame 2 file, use)] from the numbering doc, cut ones left out."""
    out = []
    for line in open(path, encoding='utf-8'):
        m = re.match(r'\|\s*(\d+)\s*\|\s*`([^`]+)`\s*\|\s*`([^`]+)`\s*\|\s*(\w+)\s*\|', line)
        if m and m.group(4) in ('welcome', 'death', 'both'):
            out.append((int(m.group(1)), m.group(2), m.group(3), m.group(4)))
    return out


PIXEL = 2                     # source pixels per picture pixel: the drawings are drawn at this many times the zoom of their size
THRESH = 100                  # a picture pixel is ink when this much of its source block is
EMBOLDEN = 1                  # pixels the strokes grow by on every side (the old pictures' lines are heavier than the drawings')


def frame(path):
    """One frame in the menus' ink, alpha kept (faint halo dropped, strokes grown by EMBOLDEN)."""
    return steps(np.array(Image.open(path).convert('RGBA')))


def steps(a):
    """A frame's pixels in the menus' ink, faint halo dropped, strokes grown, hard-stepped."""
    a = a.copy()
    a[..., :3] = INK
    a[a[..., 3] < FAINT] = 0
    if EMBOLDEN:
        from PIL import ImageFilter
        al = Image.fromarray(a[..., 3]).filter(ImageFilter.MaxFilter(2 * EMBOLDEN + 1))
        pad = np.array(al)
        a = np.dstack([a[..., :3], pad])
    if PIXEL > 1:                                   # hard pixel steps like the game's little pictures
        h, w = a.shape[:2]
        al = np.zeros((-h // PIXEL * -PIXEL, -w // PIXEL * -PIXEL), np.float32)
        al[:h, :w] = a[..., 3]
        al = al.reshape(al.shape[0] // PIXEL, PIXEL, al.shape[1] // PIXEL, PIXEL).mean(axis=(1, 3))
        out = np.zeros(al.shape + (4,), np.uint8)
        out[..., :3] = INK
        out[..., 3] = np.where(al >= THRESH, 255, 0)
        a = out
    return a


def drawings(loadimages, rows):
    """{dr<N>_a / _b: image}, both frames of a drawing cut to the one box that holds both."""
    out = {}
    for n, f1, f2, use in rows:
        a, b = (frame(os.path.join(loadimages, f)) for f in (f1, f2))
        if a.shape != b.shape:
            raise SystemExit('drawing %d: frames differ in size %s %s' % (n, a.shape, b.shape))
        boxes = [Image.fromarray(x, 'RGBA').getbbox() for x in (a, b)]
        if None in boxes:
            raise SystemExit('drawing %d: a frame is empty' % n)
        bb = (min(boxes[0][0], boxes[1][0]), min(boxes[0][1], boxes[1][1]),
              max(boxes[0][2], boxes[1][2]), max(boxes[0][3], boxes[1][3]))
        out['dr%d_a' % n] = Image.fromarray(a, 'RGBA').crop(bb)
        out['dr%d_b' % n] = Image.fromarray(b, 'RGBA').crop(bb)
    return out


def ghost(bundle):
    """{ghost_a, ghost_b}: the death page's ghost (cut from the atlas by build_bundle) in the same
    hard steps as the drawings, or {} if the bundle has no ghost."""
    regions = json.load(open(os.path.join(bundle, 'regions.json')))
    out = {}
    for f in ('a', 'b'):
        r = regions.get('ghost0_' + f) or regions.get('ghost_' + f)   # ghost0_: the atlas cut, kept so a rerun starts from it
        if not r or r[0] == 'drawings.png':
            continue
        sheet = Image.open(os.path.join(bundle, 'sheets', r[0])).convert('RGBA')
        x, y, w, h = r[1:]
        out['ghost_' + f] = sheet.crop((x, y, x + w, y + h))
    if len(out) == 2:
        both = {k: steps(np.array(im)) for k, im in out.items()}
        boxes = [Image.fromarray(v, 'RGBA').getbbox() for v in both.values()]
        bb = (min(b[0] for b in boxes), min(b[1] for b in boxes), max(b[2] for b in boxes), max(b[3] for b in boxes))
        return {k: Image.fromarray(v, 'RGBA').crop(bb) for k, v in both.items()}
    return {}


def pack(pieces, width=1024):
    """Shelf-packs {name: image} into one sheet: the sheet and {name: [x, y, w, h]}.
    A drawing's two frames are neighbours."""
    order = sorted(pieces, key=lambda n: (-pieces[n].height, n))
    pos, x, y, row = {}, 0, 0, 0
    for n in order:
        im = pieces[n]
        if x + im.width > width:
            x, y, row = 0, y + row + 1, 0
        pos[n] = [x, y, im.width, im.height]
        x += im.width + 1
        row = max(row, im.height)
    sheet = Image.new('RGBA', (width, y + row), (0, 0, 0, 0))
    for n, im in pieces.items():
        sheet.paste(im, tuple(pos[n][:2]))
    return sheet, pos


def add(ui, bundle, listfile=None):
    rows = listing(listfile or os.path.join(HERE, '..', '..', 'docs', 'loading-drawings.md'))
    pieces = drawings(os.path.join(ui, 'loadimages'), rows)
    pieces.update(ghost(bundle))
    img, pos = pack(pieces)
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    os.makedirs(os.path.join(bundle, 'data'), exist_ok=True)
    img.save(os.path.join(bundle, 'sheets', 'drawings.png'), optimize=True)
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions = {k: v for k, v in regions.items() if not re.match(r'dr\d+_[ab]$', k)}
    for k in ('a', 'b'):
        if 'ghost_' + k in pos and regions.get('ghost_' + k, ['drawings.png'])[0] != 'drawings.png':
            regions['ghost0_' + k] = regions['ghost_' + k]
    for n, p in pos.items():
        regions[n] = ['drawings.png'] + p
    json.dump(regions, open(rpath, 'w'))
    json.dump({'use': {str(n): use for n, _, _, use in rows}}, open(os.path.join(bundle, 'data', 'drawings.json'), 'w'))
    from collections import Counter
    print('drawings sheet', img.size, len(rows), 'drawings', dict(Counter(u for _, _, _, u in rows)))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help='the extraction\'s gfx/ui folder')
    ap.add_argument('--bundle', required=True, help='the art bundle to add to')
    ap.add_argument('--list', help='the numbering doc (default: docs/loading-drawings.md)')
    ap.add_argument('--pixel', type=int, default=PIXEL)
    ap.add_argument('--thresh', type=int, default=THRESH)
    ap.add_argument('--embolden', type=int, default=EMBOLDEN, help='grow the strokes by this many pixels')
    a = ap.parse_args()
    globals()['EMBOLDEN'], globals()['PIXEL'], globals()['THRESH'] = a.embolden, a.pixel, a.thresh
    add(a.ui, a.bundle, a.list)


if __name__ == '__main__':
    main()
