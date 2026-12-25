"""Adds the New 3DS bottom-screen parchment (T60) to an art bundle.

    python3 tools/artbundle/cut_paper3ds.py --ui3ds <extraction/3ds/gfx/ui> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/paper3ds.png   the parchment, 256 x 240 RGBA, as the game ships it
    sheets/paper3ds_plain.png   the same with its printed doodles painted out, for where a page's text would cross them
    regions.json          paper3ds and paper3ds_plain (nothing else is touched)

The app draws it at 4x, stretched down by repeating a plain horizontal band and
slimmed by leaving out a plain vertical band (Hud.sheet3ds). The paper has a transparent margin at the top
and left (its opaque box is (12, 23) to (250, 240): a black torn-edge outline and a drop shadow bottom right),
its doodles sit in the corners, so rows 100 to 119 and columns 100 to 107 are plain tan.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, shutil

SRC = os.path.join('bottomscreen_backgrounds', 'paper.png')
TAN, DOODLE = (199, 178, 154, 255), (176, 156, 135)
# the doodles' boxes (x0, y0, x1, y1): star, nub, scratches, drips, crystal, hanged man (two), strongman
DOODLES = [(28, 34, 52, 54), (18, 60, 29, 70), (29, 78, 56, 98), (164, 29, 211, 64), (213, 44, 232, 109),
           (24, 158, 56, 214), (18, 154, 28, 174), (167, 176, 237, 212)]


def plain(im):
    """The parchment with the doodle-coloured pixels inside the doodles' boxes made plain tan."""
    out = im.copy()
    px = out.load()
    for x0, y0, x1, y1 in DOODLES:
        for y in range(y0, y1):
            for x in range(x0, x1):
                if sum(abs(px[x, y][i] - DOODLE[i]) for i in range(3)) < 12:
                    px[x, y] = TAN
    return out


def add(ui3ds, bundle):
    from PIL import Image
    src = os.path.join(ui3ds, SRC)
    im = Image.open(src).convert('RGBA')
    assert im.size == (256, 240), im.size
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    im.save(os.path.join(bundle, 'sheets', 'paper3ds.png'), optimize=True)
    plain(im).save(os.path.join(bundle, 'sheets', 'paper3ds_plain.png'), optimize=True)
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions['paper3ds'] = ['paper3ds.png', 0, 0, 256, 240]
    regions['paper3ds_plain'] = ['paper3ds_plain.png', 0, 0, 256, 240]
    json.dump(regions, open(rpath, 'w'))
    print('paper3ds: 256 x 240, opaque box %s' % (im.getbbox(),))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui3ds', required=True, help="extraction/3ds/gfx/ui in the art repo")
    ap.add_argument('--out', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.ui3ds, a.out)


if __name__ == '__main__':
    main()
