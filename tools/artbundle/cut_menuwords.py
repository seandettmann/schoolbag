"""Adds the words and small pictures of the Settings, Help, About and Performance pages to an art bundle.

    python3 tools/artbundle/cut_menuwords.py --ui <extraction/gfx/ui> --out <art bundle>

The names on those pages are the game's own menu lettering: letters cut out of the words on its Options and
Extras pages (main menu/optionsmenu.png, optionsextra.png) and set side by side. Adds to the bundle (replacing
what an earlier run added):

    sheets/menuwords.png   everything below, packed
    regions.json           mw_<word>, one per name (WORDS below)
                           mw_on, mw_off, mw_cur    the Options page's ON, OFF and its pointer
                           mw_tally0 to mw_tally10  its ten volume bars, n marks lit
                           mw_btn_select            the Select button (buttons.png)
                           mw_rkey, mw_rkeys        the R Key (items/636.png of the bundle) and its shadow

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from cut_goals import find

INK, PAPER = (55, 43, 45), (199, 178, 154)
EDGE = tuple((i + p) // 2 for i, p in zip(INK, PAPER))

# letter boxes (x0, x1, y0, y1): 'a' is optionsmenu.png, 'b' optionsextra.png. BIG is the hand of the menu's
# headings, SMALL that of its entries.
BIG = {'G': ('a', 29, 38, 360, 378), 'A': ('b', 3, 15, 202, 216), 'M': ('b', 20, 32, 202, 216),
       'E': ('b', 81, 91, 260, 277), 'B': ('b', 77, 89, 70, 88), 'C': ('b', 56, 64, 202, 216),
       'K': ('b', 64, 75, 202, 216), 'R': ('b', 128, 139, 196, 218), 'Y': ('b', 109, 119, 260, 277),
       'I': ('b', 7, 13, 264, 280), 'D': ('b', 53, 62, 40, 56), 'N': ('b', 40, 51, 40, 56),
       'P': ('b', 87, 97, 196, 218), 'L': ('b', 91, 102, 260, 280), 'S': ('b', 111, 119, 68, 86),
       'H': ('b', 71, 83, 40, 56), 'c': ('a', 0, 10, 282, 300), 'U': ('b', 38, 48, 260, 277),
       'T': ('b', 49, 61, 260, 277), 'O': ('b', 20, 29, 40, 56), 'F': ('b', 10, 19, 40, 56),
       'OUND': ('b', 20, 63, 40, 56), 'HUD': ('b', 71, 107, 40, 56),
       '$': ('a', 71, 81, 282, 300)}   # the big S of CONTROLS
SMALL = {'D': ('b', 210, 218, 128, 143), 'Y': ('a', 161, 168, 284, 297), 'N': ('a', 151, 157, 284, 297),
         'n': ('b', 201, 211, 294, 310), 'A': ('b', 155, 163, 79, 93), 'a': ('b', 213, 221, 79, 93),
         'M': ('b', 149, 163, 262, 280), 'I': ('b', 146, 149, 294, 310), 'C': ('b', 195, 203, 79, 93),
         'R': ('b', 187, 196, 64, 78), 'T': ('b', 211, 220, 294, 310), 'P': ('b', 132, 139, 128, 143),
         'L': ('b', 224, 231, 294, 310), 'e': ('b', 130, 138, 294, 312), 'O': ('a', 143, 150, 284, 297),
         'H': ('b', 203, 212, 79, 93), 'S': ('a', 162, 169, 442, 460)}

# name: (hand, letters, space width). A list of letters where one is a whole cut word.
WORDS = {
    'hud': (BIG, ['G', 'A', 'M', 'E', ' ', 'HUD'], 7), 'bg': (BIG, ['B', 'A', 'C', 'K', 'G', 'R', 'OUND'], 5),
    'dyn': (SMALL, 'DYNAMIC', 5), 'dirt': (SMALL, 'DIRT', 5), 'pale': (SMALL, 'PALe', 5),
    'hold': (SMALL, 'HOLD TO ReSTaRT', 5),
    'setup': (BIG, 'SET UP', 7), 'controls': (BIG, 'cONTROLS', 5), 'problems': (BIG, 'PROBLEMS', 5),
    'tap': (BIG, 'TAP', 5), 'select': (BIG, 'SELECT', 5), 'pause': (BIG, 'PAUSE', 5),
    'twof': (BIG, 'TWO FINGERS', 7), 'redc': (BIG, 'RED cORNER', 7), 'offline': (BIG, 'OFFLINE', 5),
    'stuck': (BIG, 'STUcK BUTTONS', 7), 'oldmod': (BIG, 'OLD MOD', 7), 'lag': (BIG, 'LAG', 5),
    'bag': (BIG, '$cHOOLBAG', 5), 'credits': (BIG, 'cREDITS', 5), 'thegame': (BIG, 'THE GAME', 7),
    'inspired': (BIG, 'INSPIRED BY', 7), 'bossbars': (BIG, 'BOSS BARS', 7), 'ai': (BIG, 'MADE WITH AI', 7),
    'stats': (BIG, 'STATS', 5),
    'themod': (BIG, 'THE MOD', 7), 'theapp': (BIG, 'THE APP', 7), 'details': (BIG, 'DETAILS', 5),
}


def clean(im):
    """A cut off its paper: the ink, and one tone for its soft edge."""
    im = im.crop(im.getbbox())
    q = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = q[x, y]
            q[x, y] = (0, 0, 0, 0) if a < 60 else (INK if a > 200 and r + g + b < 240 else EDGE) + (255,)
    return im.crop(im.getbbox())


def one(im):
    """Only the letter itself: what its neighbours left at the edges goes."""
    import numpy as np
    from scipy import ndimage as nd
    from PIL import Image
    a = np.array(im)
    labels, n = nd.label((a[..., 3] > 200) & (a[..., 0] < 80), np.ones((3, 3)))
    if n > 1:
        k = 1 + int(np.argmax(nd.sum(labels > 0, labels, range(1, n + 1))))
        keep = nd.binary_dilation(labels == k, np.ones((3, 3)))
        a[~keep] = 0
        a[(labels > 0) & (labels != k)] = 0
    im = Image.fromarray(a)
    return im.crop(im.getbbox())


def word(sheets, hand, letters, space, gap=1):
    """The letters set side by side on one base line; the M turned over serves as the W the menus don't have."""
    from PIL import Image

    def letter(c):
        if c == 'W' and hand is BIG:
            return letter('M').transpose(Image.FLIP_TOP_BOTTOM)
        s, x0, x1, y0, y1 = hand[c]
        i = clean(sheets[s].crop((x0, y0, x1, y1)))
        return i if x1 - x0 > 30 else one(i)

    parts, x = [], 0
    for c in letters:
        if c == ' ':
            x += space
            continue
        i = letter(c)
        parts.append((x, i))
        x += i.width + gap
    h = max(i.height for _, i in parts)
    out = Image.new('RGBA', (parts[-1][0] + parts[-1][1].width, h))
    for x, i in parts:
        out.alpha_composite(i, (x, h - i.height))
    return out


def pictures(ui, bundle):
    """{region name: picture}."""
    import numpy as np
    from PIL import Image

    def rgba(path):
        return Image.open(path).convert('RGBA')

    def trim(i):
        return i.crop(i.getbbox())

    menu = find(ui, 'main menu')
    sheets = {'a': rgba(find(menu, 'optionsmenu.png')), 'b': rgba(find(menu, 'optionsextra.png'))}
    o = sheets['a']
    out = {name: word(sheets, *spec) for name, spec in WORDS.items()}
    # ON and OFF are stored on their sides
    out['on'] = clean(trim(o.crop((235, 127, 256, 167)).rotate(-90, expand=True)))
    out['off'] = clean(trim(o.crop((236, 74, 256, 113)).rotate(-90, expand=True)))
    out['cur'] = clean(trim(o.crop((235, 24, 253, 46))))
    for k in range(11):
        out['tally%d' % k] = clean(o.crop((192, 400 - 16 * k, 256, 416 - 16 * k)))
    out['btn_select'] = trim(rgba(find(ui, 'buttons.png')).crop((168, 111, 184, 122)))
    key = trim(rgba(os.path.join(bundle, 'items', '636.png')))
    out['rkey'] = key
    a = np.array(key)
    shadow = np.zeros_like(a)
    shadow[a[..., 3] > 0] = (0, 0, 0, 88)
    out['rkeys'] = Image.fromarray(shadow)
    return {'mw_' + k: v for k, v in out.items()}


def add(ui, bundle):
    from PIL import Image
    pics = pictures(ui, bundle)
    # in rows, tallest first, a clear pixel between
    width, x, y, row, places = 256, 0, 0, 0, {}
    for name, im in sorted(pics.items(), key=lambda kv: (-kv[1].height, kv[0])):
        assert im.width <= width, name
        if x + im.width > width:
            x, y, row = 0, y + row + 1, 0
        places[name] = (x, y)
        x, row = x + im.width + 1, max(row, im.height)
    sheet = Image.new('RGBA', (width, y + row))
    rpath = os.path.join(bundle, 'regions.json')
    regions = {k: v for k, v in json.load(open(rpath)).items() if not k.startswith('mw_')}
    for name, (x, y) in places.items():
        sheet.paste(pics[name], (x, y))
        regions[name] = ['menuwords.png', x, y, pics[name].width, pics[name].height]
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    sheet.save(os.path.join(bundle, 'sheets', 'menuwords.png'), optimize=True)
    json.dump(regions, open(rpath, 'w'))
    print('menu words:', len(places), 'regions, sheet %d x %d' % sheet.size)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help="the art repo's extraction/gfx/ui")
    ap.add_argument('--out', required=True, help='the art bundle (art/)')
    a = ap.parse_args()
    add(a.ui, a.out)


if __name__ == '__main__':
    main()
