"""Builds the app's art bundle: the game's art, fonts and words the app needs,
in the layout the app reads. The bundle is game art, so it never goes in this
repo: it goes in the private art repo, which the build checks out into
app/src/main/assets/art.

    python3 tools/artbundle/build_bundle.py --out <bundle folder> \
        --ui <gfx/ui> --collectibles <gfx/items/collectibles> \
        --trinkets <gfx/items/trinkets> --data <folder with items.xml,
        pocketitems.xml, info_display.xml, challenges.xml, entities2.xml
        and stringtable.sta> \
        --sheets <folder with the mock-up sheets: atlas.png/json,
        health_sheet, map_sheet, pills_sheet, and the extra pieces> \
        --pickups <gfx/items/pick ups> [--characters <gfx/characters>] [--backdrop <gfx/backdrop>] [--grid <gfx/grid>]

The mock-up sheets (papers in the game's tan palette, tab scraps, heart and
map sheets...) are made from the same extraction by the mock-up scripts, the
scribbles sheet by cut_scribbles.py and the intro sheet by cut_intro.py;
folding those scripts in here, so the whole bundle comes from one extraction,
is next on the list. The welcome page's art and the hand lettering come from
cut_welcome.py, and the challenge goal icons with data/challenges.json and
data/killers.json from cut_goals.py, the item pool icons (the room icons) with data/pools.json from cut_pools.py, the Map tab's rooms from cut_maprooms.py, its extra room icons from cut_roomicons.py and its leftover icons from cut_mapicons.py, and the two twins' heads from
cut_twins.py and the transformation figures from cut_forms.py (both given --characters), the special rooms' floors from cut_backdrops.py (given --backdrop), the floor decals from cut_decals.py (given --backdrop and --grid, after the backdrops), and the loading-screen drawings (docs/loading-drawings.md) from
cut_drawings.py (with the waiting page's source-grid cuts), and the wall doodles from cut_walldoodles.py, and the books behind the active item from cut_hudactives.py, the menu pages' words from cut_menuwords.py, data/unlocks.json from cut_unlocks.py (given --marks), the paint scrap and popup papers from cut_paint.py (given --paint), all run at the end (each can also add to a
bundle on its own). Build onto the existing bundle: our own drawings (sheets/gamekid.png, sheets/pa_mirror.png)
are only there, and are kept from it.

What comes out:
    regions.json     every named sprite: [sheet file, x, y, w, h], including
                     card-<id>: every card's and soul stone's pocket picture
    sheets/          the sprite sheets
    fonts/           the game's fonts, as TrueType
    items/<id>.png   every collectible (900000 + id: its Christmas picture); trinkets/<id>.png every trinket
    data/items.json  names, pickup lines and info lines for items, trinkets,
                     cards and pill effects (as the game's string keys)
    strings/<lang>.json  the game's words the app and the mod need
"""
import argparse, json, os, re, shutil, sys, xml.etree.ElementTree as ET

LANGS = {'English': 'en', 'Japanese': 'ja', 'Korean': 'ko', 'Chinese (Simple)': 'zh',
         'Russian': 'ru', 'German': 'de', 'Spanish': 'es', 'French': 'fr'}
CATEGORIES = {'Items', 'PocketItems', 'Stages', 'Curses', 'Players', 'Entities'}
# single strings the mod's banners need from other categories
MOD_KEYS = {'YOU_FEEL_BLESSED', 'LUCKY_PENNY_NAME', 'LUCKY_PENNY_DESCRIPTION'}


# T192: the mod draws the fortune paper. Each of these categories names its
# keys Entry_1, Entry_2..., so the number gets the category's own prefix.
FORTUNES = {'Fortune_General': 'FORTUNE_GENERAL_', 'Fortune_Rules': 'FORTUNE_RULES_',
            'Fortune_Seeds': 'FORTUNE_SEEDS_'}


def write_strings(table, out):
    """The game's words, one file per language: <out>/strings/<lang>.json."""
    st = ET.parse(table).getroot()
    langs = {l.get('index'): l.get('name') for l in st.find('languages')}
    words = {code: {} for code in LANGS.values()}
    for cat in st.iter('category'):
        fortune = FORTUNES.get(cat.get('name'))
        for key in cat.iter('key'):
            k = key.get('name')
            if fortune:
                k = fortune + k[len('Entry_'):]
            # the mod's transformation banner (T175), whichever category they're in, its
            # "You feel blessed!" (T192) and its Lucky Penny banner (T198)
            elif cat.get('name') not in CATEGORIES and not k.startswith('TRANSFORMATION_') and k not in MOD_KEYS:
                continue
            english = None
            for i, s in enumerate(key.iter('string')):
                code = LANGS.get(langs.get(str(i + 1)))  # index 0 is the key itself
                if code == 'en':
                    english = s.text
                # a fortune a language lacks (the French seeds) is shown in English
                text = s.text or (english if fortune else None)
                if code and text:
                    words[code][k] = text
    for code, w in words.items():
        json.dump(w, open(os.path.join(out, 'strings', code + '.json'), 'w'), ensure_ascii=False)
    return words


def anm2_frames(path):
    """{animation: (x, y, w, h)} for the first frame of each animation's first layer."""
    s = open(path, encoding='utf-8', errors='replace').read()
    out = {}
    for m in re.finditer(r'<Animation Name="([^"]+)"[^>]*>(.*?)</Animation>', s, re.S):
        f = re.search(r'XCrop="(\d+)" YCrop="(\d+)" Width="(\d+)" Height="(\d+)"', m.group(2))
        if f:
            out[m.group(1)] = tuple(int(v) for v in f.groups())
    return out


def card_frames(path):
    """{card ID: (x, y, w, h)} from ui_cardspills.anm2's "CardFronts" animation,
    which the HUD's pocket draws at the frame for the card's ID. The frames it
    leaves blank are the runes and soul stones, drawn from their pickups."""
    root = ET.parse(path).getroot()
    out = {}
    for anim in root.iter('Animation'):
        if anim.get('Name') != 'CardFronts':
            continue
        for layer in anim.iter('LayerAnimation'):
            frame = 0
            for f in layer.iter('Frame'):
                if f.get('Visible', 'true') == 'true' and frame > 0:
                    out[frame] = tuple(int(f.get(k)) for k in ('XCrop', 'YCrop', 'Width', 'Height'))
                frame += int(f.get('Delay', '1'))
    return out


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def main():
    ap = argparse.ArgumentParser()
    for k in ('out', 'ui', 'collectibles', 'trinkets', 'data', 'sheets', 'fonts', 'pickups'):
        ap.add_argument('--' + k, required=True)
    ap.add_argument('--characters', help="the game's gfx/characters folder: adds Jacob's and Esau's heads (cut_twins.py) and the transformation figures (cut_forms.py)")
    ap.add_argument('--ui3ds', help="the art repo's extraction/3ds/gfx/ui folder: adds the 3DS parchment (cut_paper3ds.py)")
    ap.add_argument('--font', help="the art repo's extraction/font folder (with --ui3ds): adds the pickup font and the 3DS pickup icons (cut_pickups3ds.py); also the stats' LuaMini font (cut_luamini.py)")
    ap.add_argument('--clockfont', help="the art repo's tools/mockups/3dsplus/data/font folder (needs --pcx2png): adds the Time line's Team Meat 12 font (cut_clockfont.py)")
    ap.add_argument('--pcx2png', help="the art repo's tools/pcx32_to_png.py (with --clockfont)")
    ap.add_argument('--marks', help="the art repo's tables/marks.csv: adds data/unlocks.json (cut_unlocks.py)")
    ap.add_argument('--grid', help="the game's gfx/grid folder: with --backdrop, adds the floor decals (cut_decals.py)")
    ap.add_argument('--backdrop', help="the game's gfx/backdrop folder: adds the special rooms' floors (cut_backdrops.py)")
    ap.add_argument('--paint', help="the art repo's tools/mockups/3dsplus/paint-scrap-art-2026-12-26/out folder: adds the paint scrap and popup papers (cut_paint.py)")
    a = ap.parse_args()
    out = a.out
    for d in ('sheets', 'fonts', 'items', 'trinkets', 'data', 'strings'):
        os.makedirs(os.path.join(out, d), exist_ok=True)
    regions = {}

    def sheet(src, name):
        shutil.copyfile(src, os.path.join(out, 'sheets', name))
        return name

    # the mock-up sheets
    at = json.load(open(os.path.join(a.sheets, 'atlas.json')))
    sheet(os.path.join(a.sheets, 'atlas.png'), 'atlas.png')
    for k, (x, y, w, h) in at['pos'].items():
        regions[k] = ['atlas.png', x, y, w, h]
    for js, png in (('health_sheet.json', 'health.png'), ('map_sheet.json', 'map.png'), ('pills_sheet.json', 'pills.png'),
                    ('scribbles_sheet.json', 'scribbles.png'), ('intro_sheet.json', 'intro.png')):
        d = json.load(open(os.path.join(a.sheets, js)))
        sheet(os.path.join(a.sheets, js.replace('.json', '.png')), png)
        for k, (x, y, w, h) in d['pos'].items():
            assert k not in regions, k
            regions[k] = [png, x, y, w, h]
    # single pictures: settings pieces, tags, Esau's scrap, floors
    for f in sorted(os.listdir(a.sheets)):
        if f.startswith('piece_') and f.endswith('.png'):
            name = f[len('piece_'):-4]
            from PIL import Image
            w, h = Image.open(os.path.join(a.sheets, f)).size
            regions[name] = [sheet(os.path.join(a.sheets, f), f), 0, 0, w, h]

    # the game's own UI sheets, by animation
    for png, anm, prefix in (('ui_chargebar.png', 'ui_chargebar.anm2', 'bar-'),
                             ('ui_cardfronts.png', 'ui_cardfronts.anm2', 'cardfront-')):
        sheet(find(a.ui, png), png)
        for anim, (x, y, w, h) in anm2_frames(find(a.ui, anm)).items():
            regions[prefix + anim] = [png, x, y, w, h]

    # the completion widget's marks (Next goal), the whole sheet
    sheet(find(a.ui, 'completion_widget.png'), 'completion_widget.png')
    regions['completion_widget'] = ['completion_widget.png', 0, 0, 384, 384]
    # our own Gamekid drawing (T114), not cut from the game: kept when its sheet is already in the bundle
    if os.path.exists(os.path.join(out, 'sheets', 'gamekid.png')):
        from PIL import Image
        regions['gamekid'] = ['gamekid.png', 0, 0, *Image.open(os.path.join(out, 'sheets', 'gamekid.png')).size]

    # the pause screen's stat tally marks (the Notes tab's stats): 32 x 16 frames, cut by the app
    sheet(find(a.ui, 'pausescreen.png'), 'pausescreen.png')
    regions['pausemeter'] = ['pausescreen.png', 0, 0, 400, 256]

    # every card's pocket picture by its ID, as the HUD draws it; soul stones
    # (IDs 81-97) are their pickups, 32 x 32 and eight to a row. Runes have no
    # picture of their own here: the app uses the game's minimap rune.
    for cid, (x, y, w, h) in card_frames(find(a.ui, 'ui_cardspills.anm2')).items():
        regions['card-%d' % cid] = ['ui_cardfronts.png', x, y, w, h]
    # the Cracked Key (78) is blank in the card sheet: use its icon from the Bag
    # of Crafting sheet (frame 25, 16 x 16)
    sheet(find(a.ui, 'ui_crafting.png'), 'ui_crafting.png')
    regions['card-78'] = ['ui_crafting.png', 16, 48, 16, 16]
    # the Lucky Penny as it lies on the floor (the stat log's row, T216): the drawn pixels of its first frame
    from PIL import Image
    Image.open(find(a.pickups, 'pickup_002_lucky_penny.png')).crop((7, 19, 25, 31)).save(os.path.join(out, 'sheets', 'lucky_penny.png'))
    regions['penny_lucky'] = ['lucky_penny.png', 0, 0, 18, 12]
    sheet(find(a.pickups, 'pickup_soulstones.png'), 'pickup_soulstones.png')
    for i in range(17):
        regions['card-%d' % (81 + i)] = ['pickup_soulstones.png', (i % 8) * 32, (i // 8) * 32, 32, 32]

    # fonts (TrueType versions of the game's bitmap fonts), with a full name
    # table: Java and some Android versions refuse a font without names
    from fontTools.ttLib import TTFont
    for f in os.listdir(a.fonts):
        if f.endswith('.ttf'):
            font = TTFont(os.path.join(a.fonts, f))
            family = f[:-4].replace('-', ' ').title().replace(' ', '')
            if 'name' not in font:
                from fontTools.ttLib import newTable
                font['name'] = newTable('name')
                font['name'].names = []
            for nid, val in ((1, family), (2, 'Regular'), (3, family + '-Regular'), (4, family), (6, family)):
                font['name'].setName(val, nid, 3, 1, 0x409)
                font['name'].setName(val, nid, 1, 0, 0)
            font.save(os.path.join(out, 'fonts', f))

    # items, trinkets, cards, pills
    items = ET.parse(find(a.data, 'items.xml')).getroot()
    info = {}
    raw = open(find(a.data, 'info_display.xml'), encoding='utf-8').read()
    raw = re.sub(r'<\?xml[^>]*\?>', '', raw)
    for group in ET.fromstring('<root>' + raw + '</root>'):  # several top-level lists
        if group.tag != 'collectibles':
            continue
        for c in group:
            lines = [i.get('text') for i in c if not (set(i.attrib) - {'text'})]
            info[c.get('id')] = [re.sub(r'<[^>]*>', '', t) for t in lines if t]
    data = {'collectibles': {}, 'trinkets': {}, 'cards': {}, 'pills': {}}
    for e in items:
        gid, gfx = e.get('id'), e.get('gfx')
        if not gid or not gfx:
            continue
        if e.tag == 'trinket':
            src, kind, dst = a.trinkets, 'trinkets', 'trinkets'
        elif e.tag in ('passive', 'active', 'familiar'):
            src, kind, dst = a.collectibles, 'collectibles', 'items'
        else:
            continue
        try:
            shutil.copyfile(find(src, gfx), os.path.join(out, dst, gid + '.png'))
        except FileNotFoundError:
            continue
        entry = {'name': e.get('name'), 'desc': e.get('description')}
        if kind == 'collectibles' and info.get(gid):
            entry['lines'] = info[gid]
        data[kind][gid] = entry
    # T181: the Christmas seed's reskins as items/<900000 + id>.png (the app's Christmas.ART), from
    # gfx/promo/xmas beside the collectibles; their names are the string table's own keys, below
    xmas = os.path.join(a.collectibles, '..', '..', 'promo', 'xmas', 'items', 'collectibles')
    if os.path.isdir(xmas):
        for f in os.listdir(xmas):
            m = re.match(r'collectibles_(\d+)_.*\.png$', f, re.I)
            if m:
                shutil.copyfile(os.path.join(xmas, f), os.path.join(out, 'items', '%d.png' % (900000 + int(m.group(1)))))
    pocket = ET.parse(find(a.data, 'pocketitems.xml')).getroot()
    for e in pocket:
        if e.tag in ('card', 'rune') and e.get('id'):
            data['cards'][e.get('id')] = {'name': e.get('name'), 'desc': e.get('description')}
        elif e.tag == 'pilleffect' and e.get('id'):
            data['pills'][e.get('id')] = {'name': e.get('name'), 'class': e.get('class')}
    json.dump(data, open(os.path.join(out, 'data', 'items.json'), 'w'), ensure_ascii=False)

    words = write_strings(find(a.data, 'stringtable.sta'), out)

    json.dump(regions, open(os.path.join(out, 'regions.json'), 'w'))
    # the welcome page's art and the hand lettering (adds to regions.json)
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import cut_welcome
    cut_welcome.add(a.ui, out)
    # the challenge goal icons, each challenge's goal, and killers' names (needs strings/en.json)
    import cut_goals
    cut_goals.add(a.ui, a.data, out)

    import cut_pools
    cut_pools.add(a.ui, a.data, out)
    # the Map tab's rooms (the game's expanded-map art)
    import cut_maprooms
    cut_maprooms.add(a.ui, out)
    import cut_roomicons
    cut_roomicons.add(a.ui, out)
    # all of its leftover icons
    import cut_mapicons
    cut_mapicons.add(a.ui, out)
    # the passive run icons (T94: pa_<name> from hudpickups and mapitemicons)
    import cut_passive
    cut_passive.add(a.ui, out)
    # the books behind the active item (book_<name>)
    import cut_hudactives
    cut_hudactives.add(a.ui, out)
    # the names and small pictures of the Settings, Help, About and Performance pages (mw_<name>)
    import cut_menuwords
    cut_menuwords.add(a.ui, out)
    # what needs unlocking, and the completion marks table (docs/notes-data.md)
    if a.marks:
        import cut_unlocks
        cut_unlocks.add(a.data, a.marks, out, a.ui)
    # the loading-screen drawings for the welcome and death pages (docs/loading-drawings.md)
    import cut_drawings
    cut_drawings.add(a.ui, out, big=True)
    # Jacob's and Esau's heads (Jacob & Esau's header rows, stats and My Stuff!)
    if a.characters:
        import cut_twins
        cut_twins.add(a.ui, a.characters, out)
        # the Items tab's transformation figures and pips (needs the fonts)
        import cut_forms
        cut_forms.add(a.characters, out)
    # the special rooms' floors (docs/backgrounds.md)
    if a.backdrop:
        import cut_backdrops
        cut_backdrops.add(a.backdrop, out)
        if a.grid:
            import cut_decals
            cut_decals.add(a.grid, a.backdrop, out)
    # the wall doodles Settings > Backgrounds can draw (docs/backgrounds-settings.md)
    import cut_walldoodles
    cut_walldoodles.add(a.ui, out)
    if a.ui3ds:
        import cut_paper3ds
        cut_paper3ds.add(a.ui3ds, out)
    if a.paint:
        import cut_paint
        cut_paint.add(a.paint, out)
        import cut_icons3ds
        cut_icons3ds.add(a.ui3ds, out)
        import cut_chargebar3ds
        cut_chargebar3ds.add(a.ui3ds, out)
        if a.font:
            import cut_pickups3ds
            cut_pickups3ds.add(a.ui3ds, a.font, out)
    if a.clockfont:
        assert a.pcx2png, '--clockfont needs --pcx2png'
        import cut_clockfont
        cut_clockfont.add(a.clockfont, a.pcx2png, out)
    if a.font:
        import cut_luamini
        cut_luamini.add(a.font, out)
    regions = json.load(open(os.path.join(out, 'regions.json')))
    print(len(regions), 'regions,', len(data['collectibles']), 'items,', len(data['trinkets']), 'trinkets,',
          {c: len(w) for c, w in words.items()}, 'words')


if __name__ == '__main__':
    main()
