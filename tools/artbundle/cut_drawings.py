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

With --source-grid it also adds (W1, the waiting page's big drawing) every welcome and both drawing cut on the
source-pixel grid (PIXEL 1, STROKE 2.6), so it keeps a 2.6 px line when drawn at 4 screen px per source pixel
(the 2-pixel cuts above at 8x would give a 21 px line):
    sheets/drawings_big.png   one sheet with every such frame
    regions.json              drb<N>_a and drb<N>_b, cut to one box like dr<N>_a and dr<N>_b
    sheets/drawings_patch.png the parchment-tan silhouette under each drawing (T120)
    regions.json              drp<N>: the silhouette of both frames' ink (gaps up to 4 source px closed, holes filled), grown by
                              PATCH_MARGIN source px, in a box PATCH_PAD source px bigger than drb<N>'s on every side
Without the flag, none of that is touched and the outputs above are as before.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, re
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
INK = (55, 43, 45)            # the main menu words' ink, as the welcome page's pictures
PATCH_TAN = (199, 178, 154)    # the parchment's flat colour (the waiting page's patch hides the baked-in doodles under a drawing)
PATCH_PAD, PATCH_MARGIN = 8, 3   # source px: the patch region's padding around the drb box; the silhouette's growth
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
EMBOLDEN = 1                  # pixels the strokes grow by on every side; used only when STROKE is 0
BINARY = False                # with PIXEL 1 (the --source-grid cut): threshold each source pixel too, so STROKE can be met
STROKE = 2.6                  # the one line weight, in picture pixels, every drawing is cut to (0: the fixed EMBOLDEN and THRESH above).
                              # The game's little pictures are about 3.7; the drawings come out between 2.6 and 4.7 when cut alike
                              # and the heavy ones fill in their eyes and mouths.


def stroke_width(alpha):
    """Mean stroke width of a mask in picture pixels: twice its area over its perimeter."""
    m = np.asarray(alpha) > 0
    area = m.sum()
    if not area:
        return 0.0
    p = np.pad(m, 1)
    perim = (p[:, 1:] != p[:, :-1]).sum() + (p[1:, :] != p[:-1, :]).sum()
    return 2.0 * area / perim


def fills(a):
    """The solid fills (mouths, eyes) of a source frame, found on the untouched source."""
    from scipy import ndimage as ndi
    fill = ndi.binary_opening(np.pad(a[..., 3] >= 128, 8), np.ones((8, 8)))[8:-8, 8:-8]
    return ndi.binary_dilation(fill, iterations=2)


def fit(a, fill=None):
    """(embolden, thresh) that cut this frame closest to STROKE. The 2-pixel cut shares frame 1's fit
    between a drawing's frames; the big cut fits each frame on its own (drawings(per_frame=True)) and
    leaves the solid fills out of the measured width (fill, source-pixel cut only)."""
    if not STROKE:
        return EMBOLDEN, THRESH
    best = None
    for emb in (-1, 0, 1) if (PIXEL == 1 and BINARY) else (0, 1):
        for th in (range(30, 230, 10) if not (PIXEL == 1 and BINARY) else range(20, 255, 3)):
            al = steps(a, emb, th)[..., 3]
            w = stroke_width(al if fill is None else (al > 0) & ~fill)
            if w and (best is None or abs(w - STROKE) < best[0]):
                best = (abs(w - STROKE), emb, th)
    return best[1], best[2]


def steps(a, embolden=None, thresh=None):
    """A frame's pixels in the menus' ink, faint halo dropped, strokes grown, hard-stepped."""
    embolden = EMBOLDEN if embolden is None else embolden
    thresh = THRESH if thresh is None else thresh
    a = a.copy()
    a[..., :3] = INK
    a[a[..., 3] < FAINT] = 0
    if embolden:
        from PIL import ImageFilter
        n = 2 * abs(embolden) + 1                   # negative: the strokes shrink (the source-pixel cut's heavy drawings)
        al = Image.fromarray(a[..., 3]).filter(ImageFilter.MaxFilter(n) if embolden > 0 else ImageFilter.MinFilter(n))
        pad = np.array(al)
        a = np.dstack([a[..., :3], pad])
    if PIXEL == 1 and BINARY:                       # the source-pixel cut: every source pixel ink or not, at the fitted threshold
        out = np.zeros(a.shape, np.uint8)
        out[..., :3] = INK
        out[..., 3] = np.where(a[..., 3] >= thresh, 255, 0)
        a = out
    elif PIXEL > 1:                                 # hard pixel steps like the game's little pictures
        h, w = a.shape[:2]
        al = np.zeros((-h // PIXEL * -PIXEL, -w // PIXEL * -PIXEL), np.float32)
        al[:h, :w] = a[..., 3]
        al = al.reshape(al.shape[0] // PIXEL, PIXEL, al.shape[1] // PIXEL, PIXEL).mean(axis=(1, 3))
        out = np.zeros(al.shape + (4,), np.uint8)
        out[..., :3] = INK
        out[..., 3] = np.where(al >= thresh, 255, 0)
        a = out
    return a


def drawings(loadimages, rows, per_frame=False):
    """{dr<N>_a / _b: image}, both frames of a drawing cut to the one box that holds both.
    The frames share frame 1's fit, or with per_frame each is fitted on its own (the big cut: a shared
    fit left 17 of 53 drawings with a frame more than 0.3 off the line weight)."""
    out = {}
    for n, f1, f2, use in rows:
        src = [np.array(Image.open(os.path.join(loadimages, f)).convert('RGBA')) for f in (f1, f2)]
        if per_frame:
            a, b = (steps(x, *fit(x, fills(x))) for x in src)
        else:
            fitted = fit(src[0])
            a, b = (steps(x, *fitted) for x in src)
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
        src = {k: np.array(im) for k, im in out.items()}
        fitted = fit(src['ghost_a'])
        both = {k: steps(v, *fitted) for k, v in src.items()}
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


def patch(a, b):
    """T120 (S2, 3 px margin): the silhouette of both frames' ink together as a tan image PATCH_PAD bigger on every side:
    gaps up to 4 source px closed (3x3, 4 iterations), holes filled, the ink added back, grown outward by PATCH_MARGIN."""
    from scipy import ndimage as ndi
    ink = np.pad((np.asarray(a)[..., 3] > 0) | (np.asarray(b)[..., 3] > 0), PATCH_PAD)
    sq = np.ones((3, 3), bool)
    sil = ndi.binary_fill_holes(ndi.binary_closing(ink, structure=sq, iterations=4)) | ink
    sil = ndi.binary_dilation(sil, structure=ndi.generate_binary_structure(2, 1), iterations=PATCH_MARGIN)   # a diamond: 3 steps up, down, left or right (Sean, Dec 20)
    if sil[0].any() or sil[-1].any() or sil[:, 0].any() or sil[:, -1].any():
        raise SystemExit('patch reaches its region edge')
    out = np.zeros(sil.shape + (4,), np.uint8)
    out[sil] = PATCH_TAN + (255,)
    return Image.fromarray(out, 'RGBA')


def add_big(ui, bundle, rows):
    """W1: the welcome and both drawings on the source-pixel grid, drb<N>_a/_b on sheets/drawings_big.png."""
    old = PIXEL, STROKE, BINARY
    globals()['PIXEL'], globals()['STROKE'], globals()['BINARY'] = 1, 2.6, True
    try:
        pieces = drawings(os.path.join(ui, 'loadimages'), [r for r in rows if r[3] in ('welcome', 'both')], per_frame=True)
    finally:
        globals()['PIXEL'], globals()['STROKE'], globals()['BINARY'] = old
    pieces = {'drb' + k[2:]: v for k, v in pieces.items()}
    img, pos = pack(pieces, 2048)
    img.save(os.path.join(bundle, 'sheets', 'drawings_big.png'), optimize=True)
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath))
    regions = {k: v for k, v in regions.items() if not re.match(r'drb\d+_[ab]$', k)}
    for n, p in pos.items():
        regions[n] = ['drawings_big.png'] + p
    json.dump(regions, open(rpath, 'w'))
    print('drawings_big sheet', img.size, len(pieces) // 2, 'drawings')
    patches = {'drp' + k[3:-2]: patch(pieces[k], pieces[k[:-1] + 'b']) for k in pieces if k.endswith('_a')}
    pimg, ppos = pack(patches, 2048)
    pimg.save(os.path.join(bundle, 'sheets', 'drawings_patch.png'), optimize=True)
    regions = {k: v for k, v in regions.items() if not re.match(r'drp\d+$', k)}
    for n, q in ppos.items():
        regions[n] = ['drawings_patch.png'] + q
    json.dump(regions, open(rpath, 'w'))
    print('drawings_patch sheet', pimg.size, len(patches), 'patches')


def add(ui, bundle, listfile=None, big=False):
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
    if big:
        add_big(ui, bundle, rows)
    print('drawings sheet', img.size, len(rows), 'drawings', dict(Counter(u for _, _, _, u in rows)))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help='the extraction\'s gfx/ui folder')
    ap.add_argument('--bundle', required=True, help='the art bundle to add to')
    ap.add_argument('--list', help='the numbering doc (default: docs/loading-drawings.md)')
    ap.add_argument('--pixel', type=int, default=PIXEL)
    ap.add_argument('--thresh', type=int, default=THRESH)
    ap.add_argument('--embolden', type=int, default=EMBOLDEN, help='grow the strokes by this many pixels (with --stroke 0)')
    ap.add_argument('--stroke', type=float, default=STROKE, help='line weight in picture pixels; 0 uses --embolden and --thresh')
    ap.add_argument('--source-grid', action='store_true', help='also cut the welcome and both drawings on the source-pixel grid (W1)')
    a = ap.parse_args()
    globals()['EMBOLDEN'], globals()['PIXEL'], globals()['THRESH'], globals()['STROKE'] = a.embolden, a.pixel, a.thresh, a.stroke
    add(a.ui, a.bundle, a.list, a.source_grid)


if __name__ == '__main__':
    main()
