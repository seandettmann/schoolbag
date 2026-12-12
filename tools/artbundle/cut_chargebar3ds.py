"""Adds the 3DS charge bar (T71) to an art bundle.

    python3 tools/artbundle/cut_chargebar3ds.py --ui3ds <extraction/3ds/gfx/ui> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/ui_chargebar_3ds.png   the 3DS sheet as it is (128 x 128, 32 x 64 cells, four to a row)
    regions.json                  bar3-Empty, bar3-Full, bar3-Overlay12, 6, 4, 3, 2, 1

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, shutil

CELLS = ('Empty', 'Full', 'Overlay12', 'Overlay6', 'Overlay4', 'Overlay3', 'Overlay2', 'Overlay1')


def add(ui3ds, bundle):
    name = 'ui_chargebar_3ds.png'
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    shutil.copyfile(os.path.join(ui3ds, name), os.path.join(bundle, 'sheets', name))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    for i, c in enumerate(CELLS):
        regions['bar3-' + c] = [name, (i % 4) * 32, (i // 4) * 64, 32, 64]
    json.dump(regions, open(rpath, 'w'))
    print('chargebar3ds: %d cells' % len(CELLS))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui3ds', required=True, help="extraction/3ds/gfx/ui in the art repo")
    ap.add_argument('--out', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.ui3ds, a.out)


if __name__ == '__main__':
    main()
