"""Adds the Map's extra room icons to an art bundle.

    python3 tools/artbundle/cut_roomicons.py --ui <extraction/gfx/ui> --bundle <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/roomicons.png  the Devil's Crown and Greed treasure crowns and the minecart room,
                          from minimap_icons.png (the same crops as minimap_icons.anm2)
    regions.json          i-treasureroomred, i-treasureroomgreed, i-minecartroom

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os
import xml.etree.ElementTree as ET
from PIL import Image

from cut_mapicons import find

ICONS = {'i-treasureroomred': 'IconTreasureRoomRed', 'i-treasureroomgreed': 'IconTreasureRoomGreed',
         'i-minecartroom': 'IconMinecartRoom'}


def add(ui, bundle):
    src = Image.open(find(ui, 'minimap_icons.png')).convert('RGBA')
    root = ET.parse(find(ui, 'minimap_icons.anm2')).getroot()
    frames = {a.get('Name'): a.find('.//LayerAnimation/Frame') for a in root.iter('Animation')}
    sheet = Image.new('RGBA', (16 * len(ICONS), 16), (0, 0, 0, 0))
    found = {}
    for i, (name, anim) in enumerate(ICONS.items()):
        x, y, w, h = (int(frames[anim].get(k)) for k in ('XCrop', 'YCrop', 'Width', 'Height'))
        sheet.paste(src.crop((x, y, x + w, y + h)), (i * 16, 0))
        found[name] = ['roomicons.png', i * 16, 0, w, h]
    sheet.save(os.path.join(bundle, 'sheets', 'roomicons.png'))
    path = os.path.join(bundle, 'regions.json')
    regions = json.load(open(path))
    regions.update(found)
    json.dump(regions, open(path, 'w'))


if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('--ui', required=True)
    p.add_argument('--bundle', required=True)
    a = p.parse_args()
    add(a.ui, a.bundle)
