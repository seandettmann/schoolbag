"""Adds data/unlocks.json to an art bundle: what each item, trinket, card and character
needs unlocking, plus the completion marks table (ticket A2; docs/notes-data.md, "Art data").

    python3 tools/artbundle/cut_unlocks.py --data <extraction> --marks <tables/marks.csv> --bundle <art bundle>

Writes data/unlocks.json (compact):
    items       {id: {q: quality, a: achievement id (0 = never locked), f: [form ids], t: [tags]}};
                f and t are left out when empty
    trinkets    {id: achievement id}
    cards       {id: achievement id}
    characters  {player type: achievement id}
    marks       [{c: character, n: [mark keys needed], d: difficulty, a: [achievement ids]}]
    others      {achievement id: name} for every id used by a marks row that is not an item,
                trinket, card or character unlock (ticket A3); the same ids get a 32 x 32
                icon in unlocks/<id>.png when --ui is given (see icon())

Sources: items_metadata.xml (quality and tags), items.xml (achievement), pocketitems.xml,
players.xml, playerforms.xml and tables/marks.csv. The form ids are the game's own:
an item is in a form when its metadata tags hold that form's tag in playerforms.xml
(guppy 0, fly 1, mushroom 2, angel 3, bob 4, syringe 5, mom 6, baby 7, devil 8, poop 9,
book 10, spider 12). Other tags kept: nokeeper, offensive, nogreed, quest.
"""
import argparse, csv, json, os, re, xml.etree.ElementTree as ET
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

KEEP = ['nokeeper', 'offensive', 'nogreed', 'quest']
FORMS = {'guppy': 0, 'fly': 1, 'mushroom': 2, 'angel': 3, 'bob': 4, 'syringe': 5, 'mom': 6,
         'baby': 7, 'devil': 8, 'poop': 9, 'book': 10, 'spider': 12}


def root(path):
    return ET.parse(path).getroot()


def build(data, marks_csv):
    # form tag -> id, checked against the game's playerforms.xml
    forms = {}
    for e in root(os.path.join(data, 'playerforms.xml')):
        if e.get('tags'):
            forms[e.get('tags')] = int(e.get('id'))
    assert forms == FORMS, (forms, FORMS)

    ach = {e.get('id'): int(e.get('achievement', 0)) for e in root(os.path.join(data, 'items.xml')) if e.tag in ('passive', 'active', 'familiar')}
    tach = {e.get('id'): int(e.get('achievement', 0)) for e in root(os.path.join(data, 'items.xml')) if e.tag == 'trinket'}
    items, trinkets = {}, {}
    for e in root(os.path.join(data, 'items_metadata.xml')):
        tags = e.get('tags', '').split()
        i = e.get('id')
        if e.tag == 'trinket':
            trinkets[i] = tach.get(i, 0)
        elif e.tag == 'item':
            it = {'q': int(e.get('quality', 0)), 'a': ach.get(i, 0)}
            f = sorted(forms[t] for t in tags if t in forms)
            t = [x for x in KEEP if x in tags]
            if f:
                it['f'] = f
            if t:
                it['t'] = t
            items[i] = it
    cards = {e.get('id'): int(e.get('achievement', 0)) for e in root(os.path.join(data, 'pocketitems.xml'))
             if e.tag == 'card' and e.get('id') != '0'}
    chars = {e.get('id'): int(e.get('achievement', 0)) for e in root(os.path.join(data, 'players.xml'))
             if e.tag == 'player'}
    marks = []
    for r in csv.DictReader(open(marks_csv, newline='')):
        marks.append({'c': int(r['character']), 'n': r['need'].split('+'), 'd': int(r['difficulty']),
                      'a': [int(x) for x in r['achievements'].split('+')]})
    u = {'items': items, 'trinkets': trinkets, 'cards': cards, 'characters': chars, 'marks': marks}
    u['others'] = {str(a): n for a, (n, _) in others(data, u).items()}
    u['others'].update({str(a): n for a, n in NAME_OVERRIDES.items()})
    return u


# Names the pop-up text gets wrong: {achievement id: name}.
NAME_OVERRIDES = {191: "Keeper's Penny", 236: "Keeper's Wooden Nickel", 237: "Keeper's Store Key", 240: "Sticky Nickels"}


def achievements(data):
    """{id: (text, gfx file name)} from achievements.xml."""
    return {int(e.get('id')): (e.get('text', ''), e.get('gfx', '')) for e in root(os.path.join(data, 'achievements.xml'))
            if e.tag == 'achievement'}


def others(data, u):
    """{achievement id: (name, gfx)} for every id in a marks row that no item, trinket or card
    entry carries, and for every character's unlock. The name is the quoted one in the pop-up text, else the cleaned text."""
    known = {int(v['a']) for v in u['items'].values()} | {int(v) for v in u['trinkets'].values()} \
        | {int(v) for v in u['cards'].values()} | {int(v) for v in u['characters'].values()}
    ach = achievements(data)
    out = {}
    # a character's unlock gets an icon and a name too (the Next goal draws it), unless an item carries the same achievement
    # (Black Judas comes with Judas' Shadow: the item is the unlock shown)
    chars = {int(v) for v in u['characters'].values()} - {int(v['a']) for v in u['items'].values()}
    for r in u['marks']:
        for a in r['a']:
            if (a in known and a not in chars) or a in out:
                continue
            text, gfx = ach[a]
            q = re.search(r'"([^"]+)"', text)
            name = q.group(1) if q else re.sub(r'\s+', ' ', text).strip()
            out[a] = (name, gfx)
    return dict(sorted(out.items()))


FILL = (232, 222, 204, 255)    # the figure's inside
LINE = (55, 43, 45, 255)       # its lines and the 1 px outline the item sprites have
BOX = (40, 40, 225, 120)       # the picture area of a pop-up (263 x 176), above the title line


def icon(path, grid=32):
    """Sean's "version 1" (Dec 12): the pop-up's figure as a 32 x 32 item-like icon. Crop the picture
    area, keep the largest connected figure and the small drops hanging under it (not the rays or
    text), fill its inside, draw its lines, add the 1 px dark outline, fit 28 px and centre."""
    a = np.array(Image.open(path).convert('RGBA').crop(BOX))
    dark = (a[..., 3] > 128) & (a[..., :3].sum(-1) < 330)
    lab, n = ndi.label(ndi.binary_dilation(dark, iterations=3))
    if n == 0:
        return Image.new('RGBA', (grid, grid))
    sizes = ndi.sum(dark, lab, range(1, n + 1))
    main = int(np.argmax(sizes)) + 1
    cy, cx = ndi.center_of_mass(dark & (lab == main))
    keep = np.zeros_like(dark)
    for i in range(1, n + 1):
        m = dark & (lab == i)
        if not m.any():
            continue
        y, x = ndi.center_of_mass(m)
        yy, xx = np.where(m)
        bw, bh = xx.max() - xx.min() + 1, yy.max() - yy.min() + 1
        if i == main or (abs(x - cx) < 22 and 12 < y - cy < 60 and bw < 14 and bh < 26):
            keep |= m
    ys, xs = np.where(keep)
    keep = keep[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    shape = ndi.binary_fill_holes(ndi.binary_closing(keep, iterations=2))
    h, w = shape.shape
    k = (grid - 4) / max(h, w)

    def small(m):
        im = Image.fromarray((m * 255).astype('uint8')).resize((max(1, round(w * k)), max(1, round(h * k))), Image.BOX)
        return np.array(im) > 110
    body, ink = small(shape), small(keep)
    out = np.zeros((grid, grid, 4), 'uint8')
    oy, ox = (grid - body.shape[0]) // 2, (grid - body.shape[1]) // 2
    sub = out[oy:oy + body.shape[0], ox:ox + body.shape[1]]
    sub[body] = FILL
    sub[ink] = LINE
    edge = ndi.binary_dilation(out[..., 3] > 0) & (out[..., 3] == 0)
    out[edge] = LINE
    return Image.fromarray(out)


def portrait_icon(path, grid=32):
    """Bethany's icon ("B1", Sean, Dec 12): the game's stage portrait cropped to its drawn pixels, fitted to 30 px (BOX),
    alpha cut at 110, with a 1 px outline in LINE, centred on grid x grid. (Her pop-up is mostly lettering.)"""
    im = Image.open(path).convert('RGBA')
    im = im.crop(im.getchannel('A').getbbox())
    k = (grid - 2) / max(im.size)
    im = im.resize((max(1, round(im.width * k)), max(1, round(im.height * k))), Image.BOX)
    im.putalpha(im.getchannel('A').point(lambda v: 255 if v > 110 else 0))
    a = np.zeros((im.height + 2, im.width + 2), bool)
    a[1:-1, 1:-1] = np.array(im.getchannel('A')) > 0
    out = np.zeros((a.shape[0], a.shape[1], 4), 'uint8')
    out[ndi.binary_dilation(a, structure=np.ones((3, 3), bool))] = LINE
    o = Image.fromarray(out)
    o.alpha_composite(im, (1, 1))
    c = Image.new('RGBA', (grid, grid), (0, 0, 0, 0))
    c.alpha_composite(o, ((grid - o.width) // 2, (grid - o.height) // 2))
    return c


PORTRAIT_ICONS = {404: 'stage/playerportrait_bethany.png'}   # achievement id: file in gfx/ui, used in place of the pop-up cut


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def add(data, marks_csv, out, ui=None):
    u = build(data, marks_csv)
    if ui:
        folder = os.path.join(out, 'unlocks')
        os.makedirs(folder, exist_ok=True)
        for f in os.listdir(folder):
            os.remove(os.path.join(folder, f))
        for a, (name, gfx) in others(data, u).items():
            if a in PORTRAIT_ICONS:
                portrait_icon(os.path.join(ui, PORTRAIT_ICONS[a])).save(os.path.join(folder, '%d.png' % a))
            else:
                icon(find(os.path.join(ui, 'achievement'), gfx)).save(os.path.join(folder, '%d.png' % a))
    os.makedirs(os.path.join(out, 'data'), exist_ok=True)
    p = os.path.join(out, 'data', 'unlocks.json')
    with open(p, 'w') as f:
        json.dump(u, f, separators=(',', ':'))
    size = os.path.getsize(p)
    assert size < 50 * 1024, size
    return size


if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('--data', required=True)
    ap.add_argument('--marks', required=True)
    ap.add_argument('--bundle', required=True)
    ap.add_argument('--ui', help="the extraction's gfx/ui folder: also cuts unlocks/<id>.png icons")
    a = ap.parse_args()
    print(add(a.data, a.marks, a.bundle, a.ui), 'bytes')
