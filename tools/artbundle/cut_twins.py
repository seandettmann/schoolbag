"""Adds the two twins' heads (Jacob & Esau) to an art bundle.

    python3 tools/artbundle/cut_twins.py --ui <extraction/gfx/ui> --characters <extraction/gfx/characters> --bundle <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/twins.png   the two heads side by side
    regions.json       head_jacob and head_esau, each the head's own pixels (22 x 21)

The game has no head icon of Esau's own: the co-op menu (gfx/ui/coop menu.png;
frames 19 and 20 of the "players" animation in text_icons.anm2) draws Jacob's
head for both. Jacob's is that head as it is. Esau's is the same head
recoloured from his sprite: the red skin and the ash hair of
gfx/characters/costumes/character_003x_esau_red.png and character_003x_esauhair.png,
and blood for the tears. Every colour is read from the game's own sheets (the
skin and hair from Esau's standing pose, matched shade for shade to Jacob's);
only the tears' blood is chosen here, from Esau's red.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os
from PIL import Image

HEAD = (128, 64, 32, 32)   # frames 19 and 20 of text_icons.anm2's "players": Jacob's head, in coop menu.png

# Jacob's colours in that head -> Esau's, lightest to darkest in each group
SKIN = {(227, 198, 197): (153, 36, 36), (207, 156, 155): (121, 32, 32), (185, 115, 113): (107, 25, 25)}
HAIR = {(169, 107, 80): (169, 144, 136), (126, 80, 60): (158, 115, 102), (95, 60, 45): (146, 86, 69)}
TEARS = {(127, 167, 239): (196, 0, 0), (67, 119, 231): (150, 0, 0), (51, 95, 179): (110, 0, 0)}


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def colours(path, box):
    im = Image.open(path).convert('RGBA').crop(box)
    px = im.load()
    out = set()
    for y in range(im.height):
        for x in range(im.width):
            if px[x, y][3] == 255:
                out.add(px[x, y][:3])
    return out


def check(characters):
    """Every colour Esau's head uses (but the tears') is in his own sprite: skin in the red
    sheet's standing pose, hair in his hair sheet."""
    costumes = os.path.join(characters, 'costumes')
    skin = colours(find(costumes, 'character_003x_esau_red.png'), (0, 192, 64, 256))
    hair = colours(find(costumes, 'character_003x_esauhair.png'), (0, 0, 64, 64))
    for c in SKIN.values():
        if c not in skin:
            raise ValueError('Esau skin colour %s is not in his sprite' % (c,))
    for c in HAIR.values():
        if c not in hair:
            raise ValueError('Esau hair colour %s is not in his hair sheet' % (c,))


def add(ui, characters, bundle):
    check(characters)
    x, y, w, h = HEAD
    jacob_full = Image.open(find(ui, 'coop menu.png')).convert('RGBA').crop((x, y, x + w, y + h))
    box = jacob_full.getbbox()
    jacob = jacob_full.crop(box)
    swap = {}
    for table in (SKIN, HAIR, TEARS):
        swap.update(table)
    esau = jacob.copy()
    px = esau.load()
    for yy in range(esau.height):
        for xx in range(esau.width):
            p = px[xx, yy]
            if p[3] and p[:3] in swap:
                px[xx, yy] = swap[p[:3]] + (p[3],)
    sheet = Image.new('RGBA', (jacob.width * 2, jacob.height), (0, 0, 0, 0))
    sheet.paste(jacob, (0, 0))
    sheet.paste(esau, (jacob.width, 0))
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    sheet.save(os.path.join(bundle, 'sheets', 'twins.png'))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions = {k: v for k, v in regions.items() if k not in ('head_jacob', 'head_esau')}
    regions['head_jacob'] = ['twins.png', 0, 0, jacob.width, jacob.height]
    regions['head_esau'] = ['twins.png', jacob.width, 0, jacob.width, jacob.height]
    json.dump(regions, open(rpath, 'w'))
    print('heads: %d x %d each, from the frame at %s' % (jacob.width, jacob.height, box))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help="the game's gfx/ui folder")
    ap.add_argument('--characters', required=True, help="the game's gfx/characters folder")
    ap.add_argument('--bundle', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.ui, a.characters, a.bundle)


if __name__ == '__main__':
    main()
