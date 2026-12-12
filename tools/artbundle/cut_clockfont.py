"""Adds the game's Team Meat 12 bitmap font, for the main screen's Time line (T76), to an art bundle.

    python3 -I tools/artbundle/cut_clockfont.py --src <art repo>/tools/mockups/3dsplus/data/font --pcx2png <art repo>/tools/pcx32_to_png.py --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/clockfont.png    the font's page (teammeatfont12_0.pcx, 512 x 64), converted to RGBA PNG
    data/clockfont.fnt      the font's binary BMFont file, copied as it is (core/BitmapFont reads it)
    regions.json            clockfont (the whole page)

Game art: the output goes in the private art repo, never here.
"""
import argparse, importlib.util, json, os, shutil


def add(src, pcx2png, bundle):
    spec = importlib.util.spec_from_file_location('pcx32_to_png', pcx2png)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    img = mod.decode(open(os.path.join(src, 'teammeatfont12_0.pcx'), 'rb').read())
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    os.makedirs(os.path.join(bundle, 'data'), exist_ok=True)
    img.save(os.path.join(bundle, 'sheets', 'clockfont.png'), optimize=True)
    shutil.copyfile(os.path.join(src, 'teammeatfont12.fnt'), os.path.join(bundle, 'data', 'clockfont.fnt'))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath))
    regions['clockfont'] = ['clockfont.png', 0, 0, img.width, img.height]
    json.dump(regions, open(rpath, 'w'))
    print('clockfont: font added', img.size)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--src', required=True, help="the art repo's tools/mockups/3dsplus/data/font folder")
    ap.add_argument('--pcx2png', required=True, help="the art repo's tools/pcx32_to_png.py")
    ap.add_argument('--out', required=True)
    a = ap.parse_args()
    add(a.src, a.pcx2png, a.out)


if __name__ == '__main__':
    main()
