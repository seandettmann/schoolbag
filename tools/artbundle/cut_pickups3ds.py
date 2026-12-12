"""Adds the 3DS pickup icons and the game's pickup font (T62) to an art bundle.

    python3 tools/artbundle/cut_pickups3ds.py --ui3ds <extraction/3ds/gfx/ui> --font <extraction/font> --out <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/hudpickups3ds.png    96 x 64: the 3DS HUD pickups sheet, as the game has it
    sheets/pickupfont.png       the pickup font's page (PFTempestaSevenCondensed_0.png, 512 x 256): white fill, black
                                outline and grey shadow baked into every glyph
    data/pickupfont.fnt         the font's binary BMFont file, copied as it is (core/BitmapFont reads it)
    regions.json                pk3_coin, pk3_key, pk3_goldkey, pk3_bomb (32 x 32 cells of the 3DS sheet, the icon in the middle, outlined; the 3DS art is twice the PC's size);
                                pk_goldbomb and pk_giga (the PC sheet's golden bomb and giga bomb, which the 3DS sheet
                                lacks; sheets/hudpickups.png is already in the bundle); pickupfont (the whole page)

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, shutil


def add(ui3ds, font, bundle):
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    os.makedirs(os.path.join(bundle, 'data'), exist_ok=True)
    shutil.copyfile(os.path.join(ui3ds, 'hudpickups_3ds.png'), os.path.join(bundle, 'sheets', 'hudpickups3ds.png'))
    shutil.copyfile(os.path.join(font, 'pftempestasevencondensed_0.png'), os.path.join(bundle, 'sheets', 'pickupfont.png'))
    shutil.copyfile(os.path.join(font, 'pftempestasevencondensed.fnt'), os.path.join(bundle, 'data', 'pickupfont.fnt'))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath))
    for name, (x, y) in {'pk3_coin': (0, 0), 'pk3_key': (32, 0), 'pk3_bomb': (0, 32), 'pk3_goldkey': (32, 32)}.items():
        regions[name] = ['hudpickups3ds.png', x, y, 32, 32]
    regions['pk_goldbomb'] = ['hudpickups.png', 48, 16, 16, 16]
    regions['pk_giga'] = ['hudpickups.png', 96, 16, 16, 16]
    regions['pickupfont'] = ['pickupfont.png', 0, 0, 512, 256]
    json.dump(regions, open(rpath, 'w'))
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
