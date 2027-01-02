"""Adds the game's Found HUD font, LuaMini Outlined, for the left column's stats (T217), to an art bundle.

    python3 -I tools/artbundle/cut_luamini.py --src <art repo>/extraction/font --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/luamini.png    the font's page (luaminioutlined_0.png, 128 x 128)
    data/luamini.fnt      the font's binary BMFont file, copied as it is (core/BitmapFont reads it)
    regions.json          luamini (the whole page)

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, shutil


def add(src, bundle):
    from PIL import Image
    img = Image.open(os.path.join(src, 'luaminioutlined_0.png')).convert('RGBA')
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    os.makedirs(os.path.join(bundle, 'data'), exist_ok=True)
    img.save(os.path.join(bundle, 'sheets', 'luamini.png'), optimize=True)
    shutil.copyfile(os.path.join(src, 'luaminioutlined.fnt'), os.path.join(bundle, 'data', 'luamini.fnt'))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath))
    regions['luamini'] = ['luamini.png', 0, 0, img.width, img.height]
    json.dump(regions, open(rpath, 'w'))
    print('luamini: font added', img.size)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--src', required=True, help="the art repo's extraction/font folder")
    ap.add_argument('--out', required=True)
    a = ap.parse_args()
    add(a.src, a.out)


if __name__ == '__main__':
    main()
