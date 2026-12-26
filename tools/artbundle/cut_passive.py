"""Adds the passive run icons (T94) to an art bundle.

    python3 tools/artbundle/cut_passive.py --ui <extraction/gfx/ui> --out <art bundle>

Cut from the game's .anm2 frame rectangles (a frame is picked by its index in the named animation, the
rectangle is read from the .anm2, nothing is a hard-coded coordinate). Adds to the bundle (replacing what an
earlier run added):
    sheets/hudpickups.png      the HUD pickups sheet (already there from cut_goals.py; copied again, same bytes)
    sheets/mapitemicons.png    the map item and curse icons sheet (64 x 64)
    regions.json               pa_<name>, 16 x 16 except pa_lamb and pa_megasatan (24 x 16, the game's own frames):
        status       hard noach greed greedier daily   (hudpickups.anm2 Idle: frames 4, 5, 7, 11, 8)
                     victorylap (frame 10, a flag, identified by eye)
        map items    compass bluemap treasuremap restock mind   (mapitemicons.anm2 icons: frames 0, 1, 2, 4, 5)
        curses       darkness labyrinth lost unknown cursed maze blind giant   (mapitemicons.anm2 curses: frames 0 to 7)
        destination  mom momsheart satan isaac lamb bluebaby megasatan hush delirium mother beast
                     (hudpickups.anm2 Destination, the same frame order as cut_goals.py)
Which frame is which icon: the destination frames and the curses' order are the game's (see the docs); the
anm2 does not name the Idle frames or the map icons, so those are identified from the sheet (see the report of T94).
Idle frames 6 (gold bomb), 9 (a chest), 16 (poop) and 17 (1.9.7.22's book: item descriptions on, T183) and the icons
frame 3 (a red pentagram) are not used.

pa_mirror (16 x 16, T143) is not cut here: it is added back when sheets/pa_mirror.png is already in the bundle.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, shutil, sys
import xml.etree.ElementTree as ET

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from cut_goals import GOALS, find

# name -> frame index in the animation
STATUS = {'hard': 4, 'noach': 5, 'greed': 7, 'daily': 8, 'greedier': 11, 'victorylap': 10}  # hudpickups.anm2 Idle
MAPS = {'compass': 0, 'bluemap': 1, 'treasuremap': 2, 'restock': 4, 'mind': 5}  # Sean, Dec 18: the eye ring is the Compass, the arrow The Mind  # mapitemicons.anm2 icons
CURSES = ['darkness', 'labyrinth', 'lost', 'unknown', 'cursed', 'maze', 'blind', 'giant']  # curses, frames 0..7
DEST = {'mom': 'mom', 'momsheart': 'heart', 'satan': 'satan', 'isaac': 'isaac', 'lamb': 'lamb', 'bluebaby': 'bluebaby',
        'megasatan': 'megasatan', 'hush': 'hush', 'delirium': 'delirium', 'mother': 'mother', 'beast': 'beast'}


def frames(anm2, anim):
    """[(x, y, w, h) or None when hidden] for an animation's first layer."""
    root = ET.parse(anm2).getroot()
    for a in root.iter('Animation'):
        if a.get('Name') == anim:
            layer = next(a.iter('LayerAnimation'))
            return [tuple(int(f.get(k)) for k in ('XCrop', 'YCrop', 'Width', 'Height')) if f.get('Visible', 'true').lower() == 'true' else None
                    for f in layer.iter('Frame')]
    raise ValueError('no %s animation in %s' % (anim, anm2))


def add(ui, bundle):
    from PIL import Image
    sheets = os.path.join(bundle, 'sheets')
    os.makedirs(sheets, exist_ok=True)
    shutil.copyfile(find(ui, 'hudpickups.png'), os.path.join(sheets, 'hudpickups.png'))
    shutil.copyfile(find(ui, 'mapitemicons.png'), os.path.join(sheets, 'mapitemicons.png'))
    idle = frames(find(ui, 'hudpickups.anm2'), 'Idle')
    dest = frames(find(ui, 'hudpickups.anm2'), 'Destination')
    icons = frames(find(ui, 'mapitemicons.anm2'), 'icons')
    curses = frames(find(ui, 'mapitemicons.anm2'), 'curses')
    assert len(idle) == 18 and len(dest) == len(GOALS) and len(icons) == 6 and len(curses) == 8, 'the .anm2 files changed'
    new = {}
    for n, i in STATUS.items():
        new[n] = ('hudpickups.png', idle[i])
    for n, i in MAPS.items():
        new[n] = ('mapitemicons.png', icons[i])
    for i, n in enumerate(CURSES):
        new[n] = ('mapitemicons.png', curses[i])
    for n, g in DEST.items():
        new[n] = ('hudpickups.png', dest[GOALS.index(g)])
    rpath = os.path.join(bundle, 'regions.json')
    regions = {k: v for k, v in json.load(open(rpath)).items() if not k.startswith('pa_')}
    for n, (sheet, r) in new.items():
        assert r is not None, n
        x, y, w, h = r
        im = Image.open(os.path.join(sheets, sheet)).convert('RGBA').crop((x, y, x + w, y + h))
        assert im.getchannel('A').getbbox() is not None, 'empty icon ' + n
        regions['pa_' + n] = [sheet, x, y, w, h]
    # T143: our own mirror-world icon, not cut from the game; its sheet is kept in the bundle
    if os.path.exists(os.path.join(sheets, 'pa_mirror.png')):
        regions['pa_mirror'] = ['pa_mirror.png', 0, 0, 16, 16]
    json.dump(regions, open(rpath, 'w'))
    print('passive icons:', len(new), 'regions')


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help="the art repo's extraction/gfx/ui")
    ap.add_argument('--out', required=True, help='the art bundle (art/)')
    a = ap.parse_args()
    add(a.ui, a.out)


if __name__ == '__main__':
    main()
