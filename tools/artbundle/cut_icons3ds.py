"""Adds the New 3DS right-column icons (T64) to an art bundle.

    python3 tools/artbundle/cut_icons3ds.py --ui3ds <extraction/3ds/gfx/ui> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/icons3ds.png   96 x 32 RGBA: the treasure map's map icon (32 x 32), the pencil and eraser (16 x 16 each), the dark eraser and the dark pencil
    regions.json          map_treasure3ds, draw_pencil3ds, draw_eraser3ds, draw_eraser3ds_dark, draw_pencil3ds_dark

The treasure map is the cell at (0, 32) of mapitemicons_3ds.png. drawing_icons.png is four 16 x 16
cells: the eraser (top) and the pencil (bottom), each in a light (left) and a dark (right) tone; the
light ones are cut, and the dark eraser (16, 0) too: the 3DS shows the pencil lit and the eraser dark when neither is
chosen. W2 adds the dark pencil (16, 16), for the eraser lit and the pencil dark. All of them already carry the game's 1 px black outline.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os


def add(ui3ds, bundle):
    from PIL import Image
    maps = Image.open(os.path.join(ui3ds, 'mapitemicons_3ds.png')).convert('RGBA')
    draw = Image.open(os.path.join(ui3ds, 'drawing_icons.png')).convert('RGBA')
    assert draw.size == (32, 32), draw.size
    sheet = Image.new('RGBA', (96, 32), (0, 0, 0, 0))
    sheet.paste(maps.crop((0, 32, 32, 64)), (0, 0))
    sheet.paste(draw.crop((0, 0, 16, 16)), (32, 0))     # the eraser, light
    sheet.paste(draw.crop((0, 16, 16, 32)), (48, 0))    # the pencil, light
    sheet.paste(draw.crop((16, 0, 32, 16)), (64, 0))    # the eraser, dark
    sheet.paste(draw.crop((16, 16, 32, 32)), (80, 0))   # the pencil, dark (W2: the eraser is the tool)
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    sheet.save(os.path.join(bundle, 'sheets', 'icons3ds.png'), optimize=True)
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions['map_treasure3ds'] = ['icons3ds.png', 0, 0, 32, 32]
    regions['draw_eraser3ds'] = ['icons3ds.png', 32, 0, 16, 16]
    regions['draw_pencil3ds'] = ['icons3ds.png', 48, 0, 16, 16]
    regions['draw_eraser3ds_dark'] = ['icons3ds.png', 64, 0, 16, 16]
    regions['draw_pencil3ds_dark'] = ['icons3ds.png', 80, 0, 16, 16]
    json.dump(regions, open(rpath, 'w'))
    print('icons3ds: map icon bounds %s' % (sheet.crop((0, 0, 32, 32)).getbbox(),))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui3ds', required=True, help="extraction/3ds/gfx/ui in the art repo")
    ap.add_argument('--out', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.ui3ds, a.out)


if __name__ == '__main__':
    main()
