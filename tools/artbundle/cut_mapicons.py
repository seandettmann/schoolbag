"""Adds all of the game's leftover icons for the Map tab (T146) to an art bundle.

    python3 tools/artbundle/cut_mapicons.py --ui <extraction/gfx/ui> --bundle <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/mapicons.png   every frame of minimap_icons.anm2's leftover animations,
                          cut by the frames' own rectangles, 16 to a row
    regions.json          ic-<animation without Icon, in lower case>-<frame>,
                          as ic-heart-0..9 and ic-slot-0..8: 55 in all

The i-* names the bundle already has stay as they are. Game art: the output goes
in the private art repo, never here.
"""
import argparse, json, os
import xml.etree.ElementTree as ET
from PIL import Image

# the animations, and how many frames each has
ANIMS = {'IconHeart': 10, 'IconTrinket': 1, 'IconChest': 10, 'IconRune': 1, 'IconCard': 1, 'IconPill': 2,
         'IconKey': 3, 'IconBomb': 2, 'IconPoop': 1, 'IconCoin': 4, 'IconBattery': 2, 'IconBeggar': 6,
         'IconSlot': 9, 'IconLadder': 1, 'IconPortal': 1, 'IconItem': 1}


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def add(ui, bundle):
    src = Image.open(find(ui, 'minimap_icons.png')).convert('RGBA')
    root = ET.parse(find(ui, 'minimap_icons.anm2')).getroot()
    frames = {a.get('Name'): [tuple(int(f.get(k)) for k in ('XCrop', 'YCrop', 'Width', 'Height'))
                              for layer in a.iter('LayerAnimation') for f in layer.findall('Frame')]
              for a in root.iter('Animation')}
    cells = []
    for anim, count in ANIMS.items():
        if len(frames.get(anim, [])) != count:
            raise ValueError('%s has %d frames, not %d' % (anim, len(frames.get(anim, [])), count))
        cells += [('ic-%s-%d' % (anim[4:].lower(), i), box) for i, box in enumerate(frames[anim])]
    cw, ch = max(b[2] for _, b in cells), max(b[3] for _, b in cells)
    sheet = Image.new('RGBA', (cw * 16, ch * ((len(cells) + 15) // 16)), (0, 0, 0, 0))
    found = {}
    for i, (name, (x, y, w, h)) in enumerate(cells):
        at = (i % 16 * cw, i // 16 * ch)
        sheet.paste(src.crop((x, y, x + w, y + h)), at)
        found[name] = ['mapicons.png', at[0], at[1], w, h]
    sheet.save(os.path.join(bundle, 'sheets', 'mapicons.png'))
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
