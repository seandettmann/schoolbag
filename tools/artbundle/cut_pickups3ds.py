"""Adds the 3DS pickup icons and the game's pickup font (T62) to an art bundle.

    python3 tools/artbundle/cut_pickups3ds.py --ui3ds <extraction/3ds/gfx/ui> --font <extraction/font> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/hudpickups3ds.png    96 x 64: the 3DS HUD pickups sheet, as the game has it
    sheets/pickupfont.png       the pickup font's page (PFTempestaSevenCondensed_0.png, 512 x 256): white fill, black
                                outline and grey shadow baked into every glyph
    data/pickupfont.fnt         the font's binary BMFont file, copied as it is (core/BitmapFont reads it)
    sheets/pickups_thin.png     160 x 32: the PC art's Tainted ??? poop, Bethany soul heart, Tainted Bethany blood heart (health.png) and giga bomb (hudpickups.png), doubled to the 3DS icons' size with
                                the outline thinned to one pixel of that size, so their outline is as thick as the 3DS icons' (pk3_poop, pk3_soul, pk3_blood, pk3_goldbomb, pk3_giga: 32 x 32 cells; see add_thin). pk3_goldbomb is the exception: the 3DS sheet's
                                regular bomb (pk3_bomb) recoloured gold (see gold);
                                pk3_giga is redrawn with finer steps, keeping the thinned art's skull (see giga)
    regions.json                pk3_coin, pk3_key, pk3_goldkey, pk3_bomb (32 x 32 cells of the 3DS sheet, the icon in the middle, outlined; the 3DS art is twice the PC's size);
                                pk_goldbomb and pk_giga (the PC sheet's golden bomb and giga bomb, which the 3DS sheet
                                lacks; sheets/hudpickups.png is already in the bundle); pickupfont (the whole page)

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, shutil


def lighten_shadow(path):
    """The font page's number shadow (black at alpha 77) at alpha 51 (Sean, Dec 22)."""
    from PIL import Image
    im = Image.open(path).convert('RGBA')
    im.putdata([(0, 0, 0, 51) if c == (0, 0, 0, 77) else c for c in im.getdata()])
    im.save(path)


def thin(im):
    """A PC pickup sprite (RGBA, 16 x 16) at the 3DS icons' size: doubled, then the outline cut to one pixel of the doubled art (the PC art's is one or two
    of its own, so two or four): an outline pixel stays only if it touches (even at a corner) the sprite's coloured fill. Registration is kept: the 32 x 32 cell has the
    sprite where the 16 x 16 had it, doubled."""
    from PIL import Image
    big = im.convert('RGBA').resize((im.width * 2, im.height * 2), Image.NEAREST)
    px = big.load()
    w, h = big.size

    def dark(x, y):
        r, g, b, a = px[x, y]
        return a > 0 and r + g + b < 90

    def fill(x, y):
        return 0 <= x < w and 0 <= y < h and px[x, y][3] > 0 and not dark(x, y)

    cut = [(x, y) for y in range(h) for x in range(w)
           if dark(x, y) and not any(fill(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1)))]
    for x, y in cut:
        px[x, y] = (0, 0, 0, 0)
    return big


def gold(im):
    """The 3DS regular bomb (RGBA) recoloured as the golden bomb: greys to golds, the outline as it is, clear pixels 0,0,0,0."""
    colours = {(67, 67, 67): (206, 200, 90), (51, 51, 51): (144, 104, 24), (99, 99, 99): (175, 152, 57), (151, 151, 151): (255, 255, 255)}
    out = im.convert('RGBA')
    out.putdata([colours.get(c[:3], c[:3]) + (c[3],) if c[3] else (0, 0, 0, 0) for c in out.getdata()])
    return out


def disc(d, cx, cy, r, col):
    for y in range(32):
        for x in range(32):
            if (x + .5 - cx) ** 2 + (y + .5 - cy) ** 2 <= r * r:
                d[x, y] = col


def outline(im):
    """A one-pixel outline on the clear pixels beside (not at a corner of) a filled one."""
    w, h = im.size
    s = im.load()
    out = im.copy()
    d = out.load()
    for y in range(h):
        for x in range(w):
            if s[x, y][3] == 0 and any(0 <= x + a < w and 0 <= y + b < h and s[x + a, y + b][3] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                d[x, y] = (8, 0, 0, 255)
    return out


def giga(cell):
    """The giga bomb (thin()'s 32 x 32 cell) redrawn with finer steps: the same size, place and colours, with the skull copied from the thinned art."""
    from PIL import Image
    body, low, skin = (54, 54, 54, 255), (37, 37, 37, 255), (112, 112, 112, 255)
    old = cell.load()
    pts = [(x, y) for y in range(32) for x in range(32) if old[x, y] == skin]
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]
    im = Image.new('RGBA', (32, 32))
    d = im.load()
    cx, cy, r = 17, 16.5, 10.6
    disc(d, cx, cy, r, body)
    for y in range(32):
        for x in range(32):
            if d[x, y][3] and (x + .5 - cx) ** 2 + (y + .5 - (cy - 4.5)) ** 2 > (r + .3) ** 2:
                d[x, y] = low
    for j, row in enumerate((".bbbb.", "bbbbbb", "bbbbbb", "bbbbll", ".bbll.", "..ll..")):
        for i, ch in enumerate(row):
            if ch != '.':
                d[6 + i, 6 + j] = body if ch == 'b' else low
    for y in range(min(ys), max(ys) + 1):
        for x in range(min(xs), max(xs) + 1):
            if old[x, y] in (skin, low):
                d[x, y] = old[x, y]
    return outline(im)


def add_thin(bundle):
    """pk3_poop, pk3_soul, pk3_blood (health.png: p-poop, p-soul, p-blood), pk3_goldbomb (pk3_bomb recoloured) and pk3_giga (hudpickups.png: pk_giga, redrawn) on one new sheet."""
    from PIL import Image
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath))
    names = (('pk3_poop', 'p-poop'), ('pk3_soul', 'p-soul'), ('pk3_blood', 'p-blood'), ('pk3_goldbomb', 'pk3_bomb'), ('pk3_giga', 'pk_giga'))
    sheet = Image.new('RGBA', (32 * len(names), 32), (0, 0, 0, 0))
    for i, (new, old) in enumerate(names):
        f, x, y, w, h = regions[old]
        src = Image.open(os.path.join(bundle, 'sheets', f)).convert('RGBA')
        cell = src.crop((x, y, x + w, y + h))
        icon = gold(cell) if new == 'pk3_goldbomb' else giga(thin(cell)) if new == 'pk3_giga' else thin(cell)
        sheet.paste(icon, (i * 32, 0))
        regions[new] = ['pickups_thin.png', i * 32, 0, 32, 32]
    sheet.save(os.path.join(bundle, 'sheets', 'pickups_thin.png'))
    json.dump(regions, open(rpath, 'w'))


def add(ui3ds, font, bundle):
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    os.makedirs(os.path.join(bundle, 'data'), exist_ok=True)
    shutil.copyfile(os.path.join(ui3ds, 'hudpickups_3ds.png'), os.path.join(bundle, 'sheets', 'hudpickups3ds.png'))
    shutil.copyfile(os.path.join(font, 'pftempestasevencondensed_0.png'), os.path.join(bundle, 'sheets', 'pickupfont.png'))
    lighten_shadow(os.path.join(bundle, 'sheets', 'pickupfont.png'))
    shutil.copyfile(os.path.join(font, 'pftempestasevencondensed.fnt'), os.path.join(bundle, 'data', 'pickupfont.fnt'))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath))
    for name, (x, y) in {'pk3_coin': (0, 0), 'pk3_key': (32, 0), 'pk3_bomb': (0, 32), 'pk3_goldkey': (32, 32)}.items():
        regions[name] = ['hudpickups3ds.png', x, y, 32, 32]
    regions['pk_goldbomb'] = ['hudpickups.png', 48, 16, 16, 16]
    regions['pk_giga'] = ['hudpickups.png', 96, 16, 16, 16]
    regions['pickupfont'] = ['pickupfont.png', 0, 0, 512, 256]
    json.dump(regions, open(rpath, 'w'))
    add_thin(bundle)
    print('pickups3ds: sheet and font added')


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui3ds', required=True)
    ap.add_argument('--font', required=True, help="extraction/font in the art repo")
    ap.add_argument('--out', required=True)
    a = ap.parse_args()
    add(a.ui3ds, a.font, a.out)


if __name__ == '__main__':
    main()
