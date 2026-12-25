"""Adds what is drawn with the active item (HUD gaps 10) to an art bundle,
and Duality's one devil/angel icon (HUD gaps 13).

    python3 tools/artbundle/cut_hudactives.py --ui <extraction/gfx/ui> --out <art bundle>

    sheets/hudbooks.png     the game's hud_bookofvirtues, hud_bookofbelial and hud_bookofvirtueswithbelial, side by side
    regions.json            book_virtues, book_belial, book_both (32 x 32, the active item's frame)
    sheets/hudstats2.png    the game's sheet, for stat_duality (hudstats2.anm2 Idle, frame 10: 48,48, 16 x 16)

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, shutil, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from cut_goals import find
from cut_passive import frames

BOOKS = [('virtues', 'hud_bookofvirtues.png'), ('belial', 'hud_bookofbelial.png'), ('both', 'hud_bookofvirtueswithbelial.png')]


def add(ui, bundle):
    from PIL import Image
    sheet = Image.new('RGBA', (32 * len(BOOKS), 32))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath))
    for i, (name, png) in enumerate(BOOKS):
        im = Image.open(find(ui, png)).convert('RGBA')
        assert im.size == (32, 32) and im.getchannel('A').getbbox() is not None, png
        sheet.paste(im, (32 * i, 0))
        regions['book_' + name] = ['hudbooks.png', 32 * i, 0, 32, 32]
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    sheet.save(os.path.join(bundle, 'sheets', 'hudbooks.png'))
    stats = find(ui, 'hudstats2.png')
    r = frames(find(ui, 'hudstats2.anm2'), 'Idle')[10]
    assert r is not None and r[2:] == (16, 16), 'the .anm2 file changed'
    shutil.copyfile(stats, os.path.join(bundle, 'sheets', 'hudstats2.png'))
    regions['stat_duality'] = ['hudstats2.png', *r]
    json.dump(regions, open(rpath, 'w'))
    print('active item books:', len(BOOKS), 'regions')


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help="the art repo's extraction/gfx/ui")
    ap.add_argument('--out', required=True, help='the art bundle (art/)')
    a = ap.parse_args()
    add(a.ui, a.out)


if __name__ == '__main__':
    main()
