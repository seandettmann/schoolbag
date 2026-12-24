"""Adds the game's expanded-map rooms (T145) to an art bundle.

    python3 tools/artbundle/cut_maprooms.py --ui <extraction/gfx/ui> --bundle <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/maprooms.png   the 36 frames of minimap2.anm2's RoomVisited, RoomUnvisited
                          and RoomCurrent, a row each, in the game's own pixels
    regions.json          mr-v1..mr-v12, mr-u1..mr-u12 and mr-c1..mr-c12; the number
                          is the RoomShape (frame = RoomShape - 1)

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os
import xml.etree.ElementTree as ET
from PIL import Image

LOOKS = (('v', 'RoomVisited'), ('u', 'RoomUnvisited'), ('c', 'RoomCurrent'))
CELL = (36, 32)   # the biggest frame, a 2x2 room's


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def crops(anm, animation):
    """The frames' crop rectangles of one animation, in order."""
    for a in ET.parse(anm).getroot().iter('Animation'):
        if a.get('Name') == animation:
            return [tuple(int(f.get(k)) for k in ('XCrop', 'YCrop', 'Width', 'Height'))
                    for layer in a.iter('LayerAnimation') for f in layer.findall('Frame')]
    raise ValueError('no animation %s in %s' % (animation, anm))


def add(ui, bundle):
    src = Image.open(find(ui, 'minimap2.png')).convert('RGBA')
    anm = find(ui, 'minimap2.anm2')
    sheet = Image.new('RGBA', (CELL[0] * 12, CELL[1] * len(LOOKS)), (0, 0, 0, 0))
    found = {}
    for row, (look, animation) in enumerate(LOOKS):
        frames = crops(anm, animation)
        if len(frames) != 12:
            raise ValueError('%s has %d frames, not 12' % (animation, len(frames)))
        for i, (x, y, w, h) in enumerate(frames):
            at = (i * CELL[0], row * CELL[1])
            sheet.paste(src.crop((x, y, x + w, y + h)), at)
            found['mr-%s%d' % (look, i + 1)] = ['maprooms.png', at[0], at[1], w, h]
    sheet.save(os.path.join(bundle, 'sheets', 'maprooms.png'))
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
