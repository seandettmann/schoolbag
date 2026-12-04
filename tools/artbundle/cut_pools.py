"""Adds the item pool icons and the table of which items are in which pools to an
art bundle (T17, Sean's decision of Dec 4: only the pools that are also a room).

    python3 tools/artbundle/cut_pools.py --ui <extraction/gfx/ui> --data <extraction> --bundle <art bundle>

The game has no art of its own for item pools. The ten pools that are also a
kind of room use that room's minimap icon (gfx/ui/minimap_icons.png, 16 x 16
cells, the crops of minimap_icons.anm2's Icon* animations), in the game's own
pixels. Adds to the bundle (replacing what an earlier run added):
    sheets/pools.png    the ten icons side by side, each trimmed to the 12 x 11
                        its drawn pixels fit in (cell pixels 2..13 across, 2..12 down)
    regions.json        pool_<name> for each, in ORDER
    data/pools.json     {item ID: [pool names, in ORDER]} from itempools.xml, only
                        the ten pools; an item in none of them is left out. Greed
                        variants, chest and machine pools are not used.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, re, xml.etree.ElementTree as ET

# the pool (as itempools.xml names it) -> the minimap animation whose icon it takes, and the
# order the app draws them in
ORDER = ['treasure', 'shop', 'boss', 'devil', 'angel', 'secret', 'library', 'curse', 'planetarium', 'ultraSecret']
ICON = {'treasure': 'IconTreasureRoom', 'shop': 'IconShop', 'boss': 'IconBoss', 'devil': 'IconDevilRoom',
        'angel': 'IconAngelRoom', 'secret': 'IconSecretRoom', 'library': 'IconLibrary',
        'curse': 'IconCurseRoom', 'planetarium': 'IconPlanetarium', 'ultraSecret': 'IconUltraSecretRoom'}
TRIM = (2, 2, 14, 13)  # inside a 16 x 16 cell: x0, y0, x1, y1
GAP = 1


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def crops(anm2):
    """{animation: (x, y, w, h)}: the first frame's crop of each animation."""
    root = ET.parse(anm2).getroot()
    out = {}
    for a in root.iter('Animation'):
        f = next((f for f in a.iter('Frame') if f.get('XCrop') is not None), None)
        if f is not None:
            out[a.get('Name')] = tuple(int(f.get(k)) for k in ('XCrop', 'YCrop', 'Width', 'Height'))
    return out


def pools(path):
    """{item ID: [pool names in ORDER]} for the ten pools."""
    raw = open(path, encoding='utf-8-sig').read()
    raw = re.sub(r'<\?xml[^>]*\?>', '', raw)
    root = ET.fromstring('<root>' + raw + '</root>')
    members = {}
    for pool in root.iter('Pool'):
        name = pool.get('Name')
        if name in ICON:
            members[name] = {int(i.get('Id')) for i in pool.iter('Item')}
    out = {}
    for name in ORDER:
        for i in sorted(members.get(name, ())):
            out.setdefault(str(i), []).append(name)
    return dict(sorted(out.items(), key=lambda kv: int(kv[0])))


def add(ui, data, bundle):
    from PIL import Image
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    os.makedirs(os.path.join(bundle, 'data'), exist_ok=True)
    src = Image.open(find(ui, 'minimap_icons.png')).convert('RGBA')
    cr = crops(find(ui, 'minimap_icons.anm2'))
    w, h = TRIM[2] - TRIM[0], TRIM[3] - TRIM[1]
    sheet = Image.new('RGBA', (len(ORDER) * (w + GAP) - GAP, h), (0, 0, 0, 0))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions = {k: v for k, v in regions.items() if not k.startswith('pool_')}
    for i, name in enumerate(ORDER):
        x, y, cw, ch = cr[ICON[name]]
        if (cw, ch) != (16, 16):
            raise ValueError('%s is %dx%d, not a 16x16 cell' % (ICON[name], cw, ch))
        cell = src.crop((x, y, x + 16, y + 16))
        bb = cell.getbbox()
        if bb is None or bb[0] < TRIM[0] or bb[1] < TRIM[1] or bb[2] > TRIM[2] or bb[3] > TRIM[3]:
            raise ValueError('%s has pixels outside the trim: %s' % (ICON[name], bb))
        sheet.paste(cell.crop(TRIM), (i * (w + GAP), 0))
        regions['pool_' + name] = ['pools.png', i * (w + GAP), 0, w, h]
    sheet.save(os.path.join(bundle, 'sheets', 'pools.png'))
    json.dump(regions, open(rpath, 'w'))
    table = pools(find(data, 'itempools.xml'))
    json.dump(table, open(os.path.join(bundle, 'data', 'pools.json'), 'w'), indent=0)
    from collections import Counter
    print('pool icons:', ORDER)
    print(len(table), 'items in at least one of the ten pools;',
          dict(Counter(p for v in table.values() for p in v)))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help="the game's gfx/ui folder")
    ap.add_argument('--data', required=True, help="the folder with the game's itempools.xml")
    ap.add_argument('--bundle', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.ui, a.data, a.bundle)


if __name__ == '__main__':
    main()
