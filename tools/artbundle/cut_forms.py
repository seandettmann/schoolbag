"""Adds the Items tab's transformation shelf (T176) to an art bundle.

    python3 tools/artbundle/cut_forms.py --characters <extraction/gfx/characters> --bundle <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/forms.png   the figures, pips and side arrows side by side, at the game's own size
    regions.json       form_0 ... form_13 and form_15: Isaac wearing that transformation's costume, facing us
                       (Stompy, 13, has no costume of its own and wears Leo's; Necromancer, 15, wears The Forgotten's bones);
                       pip_empty, pip_filled, pip_done: the letter O of the game's own lettering (from the
                       bundle's fonts/isaac-teammeat16.ttf), coloured in;
                       side_l, side_r: the bundle's arrow_down turned to point left and right (Jacob and Esau's shelves)

Seraphim's (3) costume has a head sheet that is a plain skin circle with no face. Drawn over Isaac it
leaves him faceless, so that one layer is left out and he has his face and the wings.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, xml.etree.ElementTree as ET
from PIL import Image, ImageDraw, ImageFont

INK = (54, 47, 45, 255)
GOLD = (214, 160, 40, 255)
CREAM = (244, 237, 226, 255)

# form number -> costume; 13 (Stompy) and 15 (Necromancer) borrow Leo's and The Forgotten's
COSTUMES = {0: 'n005_guppy', 1: '263_lordoftheflies', 2: 'n020_transformation mushroom',
            3: 'n021_transformation_angel', 4: 'n022_transformation_bob', 5: 'n023_transformation_drugs',
            6: 'n024_transformation_mom', 7: 'n025_transformation_baby', 8: 'n026_transformation_evilangel',
            9: 'n027_transformation_poop', 10: 'n032_transformation_bookworm', 11: 'n033_transformation_adulthood',
            12: 'n034_transformation_spiderbaby',
            13: '302_leo', 15: 'character_b15_theforgotten'}
FORMS = list(range(14)) + [15]
WINGS = (3, 8)              # their body layers go behind Isaac
BLANK_HEADS = (3,)          # their head layer is left out (see above)
CANVAS, ORIGIN = 96, (48, 72)


def find(folder, path):
    """The file at path under folder, whatever the case of its names; None if there is none."""
    cur = folder
    for part in path.replace('\\', '/').split('/'):
        match = [f for f in os.listdir(cur) if f.lower() == part.lower()]
        if not match:
            return None
        cur = os.path.join(cur, match[0])
    return cur


def layers(characters, anm, animation):
    """The first frame of each visible layer of an animation: (picture, x, y) from Isaac's feet."""
    root = ET.parse(find(characters, anm + '.anm2')).getroot()
    sheets = {s.get('Id'): s.get('Path') for s in root.iter('Spritesheet')}
    used = {l.get('Id'): l.get('SpritesheetId') for l in root.iter('Layer')}
    out = []
    for a in root.iter('Animation'):
        if a.get('Name') != animation:
            continue
        for layer in a.find('LayerAnimations'):
            if layer.get('Visible') == 'false' or not len(layer) or layer[0].get('Visible') == 'false':
                continue
            f = layer[0]
            src = find(characters, sheets[used[layer.get('LayerId')]])
            if not src:
                continue
            n = lambda k: int(float(f.get(k)))
            box = (n('XCrop'), n('YCrop'), n('XCrop') + n('Width'), n('YCrop') + n('Height'))
            out.append((Image.open(src).convert('RGBA').crop(box), n('XPosition') - n('XPivot'), n('YPosition') - n('YPivot')))
        break
    return out


def figure(characters, form):
    canvas = Image.new('RGBA', (CANVAS, CANVAS))
    ox, oy = ORIGIN

    def paste(parts):
        for im, x, y in parts:
            canvas.alpha_composite(im, (ox + x, oy + y))

    isaac = Image.open(find(characters, 'costumes/character_001_isaac.png')).convert('RGBA')
    costume = COSTUMES.get(form)
    if costume and form in WINGS:
        paste(layers(characters, costume, 'WalkDown'))
    canvas.alpha_composite(isaac.crop((0, 64, 32, 96)), (ox - 16, oy - 23))   # body
    canvas.alpha_composite(isaac.crop((0, 0, 32, 32)), (ox - 16, oy - 33))    # head
    if costume:
        if form not in WINGS:
            paste(layers(characters, costume, 'WalkDown'))
        if form not in BLANK_HEADS:
            paste(layers(characters, costume, 'HeadDown'))
    return canvas.crop(canvas.getbbox())


def pips(bundle):
    font = ImageFont.truetype(os.path.join(bundle, 'fonts', 'isaac-teammeat16.ttf'), 16)
    mask = Image.new('L', (32, 32), 0)
    d = ImageDraw.Draw(mask)
    d.fontmode = '1'
    d.text((2, 4), 'O', font=font, fill=255)
    mask = mask.crop(mask.getbbox())
    empty = Image.new('RGBA', mask.size, INK)
    empty.putalpha(mask)
    w, h = empty.size
    # inside the ring: the see-through pixels a fill from outside doesn't reach
    around = Image.new('L', (w + 2, h + 2), 0)
    around.paste(mask, (1, 1))
    ImageDraw.floodfill(around, (0, 0), 128)
    inside = [(x, y) for x in range(w) for y in range(h) if around.getpixel((x + 1, y + 1)) == 0]
    assert inside, 'the letter O has no inside'
    out = {'pip_empty': empty}
    for name, fill in (('pip_filled', INK), ('pip_done', GOLD)):
        pip = empty.copy()
        for p in inside:
            pip.putpixel(p, fill)
        out[name] = pip
    x0, y0 = min(x for x, y in inside), min(y for x, y in inside)
    for p in ((x0 + 1, y0 + 1), (x0 + 2, y0 + 1), (x0 + 1, y0 + 2)):   # the glint
        out['pip_done'].putpixel(p, CREAM)
    return out


def side_arrows(bundle, regions):
    sheet, x, y, w, h = regions['arrow_down']
    down = Image.open(os.path.join(bundle, 'sheets', sheet)).convert('RGBA').crop((x, y, x + w, y + h))
    down = down.crop(down.getbbox())
    return {'side_l': down.transpose(Image.Transpose.ROTATE_270), 'side_r': down.transpose(Image.Transpose.ROTATE_90)}


def add(characters, bundle):
    pictures = {'form_%d' % f: figure(characters, f) for f in FORMS}
    pictures.update(pips(bundle))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    pictures.update(side_arrows(bundle, regions))
    sheet = Image.new('RGBA', (sum(p.width + 1 for p in pictures.values()), max(p.height for p in pictures.values())))
    x = 0
    for name, p in pictures.items():
        sheet.paste(p, (x, 0))
        regions[name] = ['forms.png', x, 0, p.width, p.height]
        x += p.width + 1
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    sheet.save(os.path.join(bundle, 'sheets', 'forms.png'))
    json.dump(regions, open(rpath, 'w'))
    print('forms: %d figures (up to %d x %d), 2 side arrows and 3 pips of %d x %d' % (
        len(FORMS), max(pictures['form_%d' % f].width for f in FORMS), max(pictures['form_%d' % f].height for f in FORMS),
        pictures['pip_empty'].width, pictures['pip_empty'].height))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--characters', required=True, help="the game's gfx/characters folder")
    ap.add_argument('--bundle', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.characters, a.bundle)


if __name__ == '__main__':
    main()
