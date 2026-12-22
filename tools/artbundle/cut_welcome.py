"""Cuts the welcome page's art (the page shown whenever there's no run) and the
hand lettering the app writes its lines in, and adds them to an art bundle.

    python3 tools/artbundle/cut_welcome.py --ui <extraction/gfx/ui> --bundle <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/welcome.png   one sheet with every piece below
    regions.json         wel_bg: the whole background at the game's pixel size,
                         316 x 276 (the bottom screen's 310 x 270 and 3 pixels
                         all round, so the pixel shift never shows past it): the
                         title screen's pale wall (flat: the title screen's art
                         has no vignette, and menuoverlay.png, which the menus'
                         files never reference, is left out), doodles from the
                         game's spare sketch sheets and the Bestiary's left sheet
                         exactly as the game draws it.
                         wel_title: SCHOOLBAG as the game's artist lettered it,
                         on the Schoolbag unlock paper, in the menu words' ink
                         and corners (see "The unlock papers' lettering").
                         wel_<run|star|face|poop>_<a|b>: the loading screen's
                         four little pictures, both frames, in ink.
                         hl_<n>: single hand-drawn letters (see below).
    data/welcome.json    where the sheet sits in wel_bg, its edges (left and
                         right on each row, top in each column, -1 off the
                         sheet), and the letters: [region, character, size,
                         ink height]

The letters are cut from the game's own hand-lettered words: the main menu's
and its neighbours' (NEW RUN, CONTINUE, SECRETS, LEADERBOARDS...) and the unlock
papers' (item names; "HAS APPEARED IN THE BASEMENT" and other subtitles), each
labelled with what it says, split at the thinnest column where letters touch.
Only clean cuts are kept: hand_picks.json lists, by size and letter, the cuts
that passed a look by eye ("only") and the ones that didn't ("skip"). Sizes, as
the game draws them: big (about 17 pixels: menu words, item names), medium
(14-16) and small (about 11: the subtitles). The dots come from "ISAAC NOW
HOLDS...", the comma from "TODAY," and the dash from "POP-UPS"; the app raises
the comma for an apostrophe. There's no Q, X or Z at any size.

The unlock papers' lettering (item names, subtitles, the wordmark) is inked
(54,47,45) with square corners; the menu words are (55,43,45) with their convex
corner pixels softened to the grey (159,150,152) (about 14 in 100 of a word's
pixels), which makes the menu words read a little paler. So every letter cut
from an unlock paper is redrawn in the menu ink with the corners softened by
the same kind of rule (soften()), same size, no extra pixels: the wordmark, Isaac's
line, HELP and the rest then weigh the same as SETTINGS and ABOUT.

The unlock papers' big letters are also drawn with a thinner pen than the menu words
(strokes about 3.3 pixels across against 4.4), which made HELP (its H and E come from
unlock papers) read paler than SETTINGS and ABOUT although the ink is the same. So the
big unlock-paper letters are thickened by one pixel (down and right) before the corners
are softened (thicken()); their listed ink height stays, so the app picks the same letters as before.

Game art: the output goes in the private art repo, never here.
"""
import argparse, json, os, random
import numpy as np
from PIL import Image
from scipy import ndimage

HERE = os.path.dirname(os.path.abspath(__file__))
INK, EDGE = np.array([55, 43, 45]), np.array([159, 150, 152])
SHEET_PAPER = np.array([233, 218, 223])
WALL = (204, 190, 187)
BW, BH, M = 310, 270, 3            # the bottom screen in game pixels, and the margin for the pixel shift

# (file under gfx/ui without .png, the word's box, what it says (| between lines), turned 90 degrees,
# and, where the file's name alone would give the same ids as another word's, what the ids start with)
SOURCES = [
    ('main menu/gamemenu', (168, 296, 241, 329), 'RERUN', False),
    ('main menu/gamemenu', (96, 297, 142, 320), 'RUN', False),
    ('main menu/gamemenu', (37, 304, 81, 329), 'NEW', False),
    ('main menu/gamemenu', (39, 346, 143, 377), 'CONTINUE', False),
    ('main menu/gamemenu', (184, 387, 263, 413), 'ONLINE', False),
    ('main menu/gamemenu', (37, 391, 150, 426), 'CHALLENGES', False),
    ('main menu/gamemenu', (40, 443, 114, 471), 'STATS', False),
    ('main menu/gamemenu', (200, 478, 271, 512), 'MODS', False),
    ('main menu/gamemenu', (39, 489, 132, 521), 'OPTIONS', False),
    ('main menu/statsmenu', (139, 227, 245, 279), 'ITEMS|ENDINGS', False),
    ('main menu/statsmenu', (143, 291, 246, 317), 'SECRETS', False),
    ('main menu/saveselectmenu', (167, 53, 239, 78), 'SURE?', False),
    ('main menu/saveselectmenu', (113, 55, 155, 73), 'YOU', False),
    ('main menu/saveselectmenu', (59, 57, 99, 77), 'ARE', False),
    ('main menu/saveselectmenu', (89, 128, 127, 147), 'YES', False),
    ('main menu/saveselectmenu', (177, 128, 210, 144), 'NO', False),
    ('main menu/saveselectmenu', (86, 204, 151, 222), 'DELETE', False),
    ('main menu/saveselectmenu', (306, 562, 361, 581), 'SYNC', False),
    ('main menu/saveselectmenu', (61, 563, 126, 581), 'DELETE', False),
    ('main menu/keyconfigmenu', (337, 229, 414, 248), 'DEFAULT', False),
    ('main menu/keyconfigmenu', (243, 230, 324, 251), 'RESETTO', False),
    ('main menu/modsmenu', (92, 12, 151, 31), 'MODS', False),
    ('main menu/onlinemenu', (212, 32, 350, 64), 'PUBLICMATCH', False),
    ('main menu/onlinemenu', (209, 64, 352, 96), 'FRIENDMATCH', False),
    ('main menu/onlinemenu', (217, 96, 325, 126), 'DAILYRUN', False),
    ('main menu/onlinemenu', (214, 130, 312, 159), 'OPTIONS', False),
    ('main menu/menu_dailyrun', (304, 20, 393, 56), 'NEWRUN|IN', False),
    ('main menu/menu_dailyrun', (154, 199, 267, 239), 'PRACTICE', False),
    ('main menu/menu_dailyrun', (83, 214, 139, 236), 'SOLO', False),
    ('main menu/menu_dailyrun', (132, 243, 270, 285), 'MULTIPLAYER', False),
    ('main menu/menu_dailyrun', (275, 273, 427, 318), 'LEADERBOARDS', False),
    ('main menu/statsmenu', (228, 405, 251, 509), 'BESTIARY', True),
    ('achievement/achievement_planetarium', (96, 109, 159, 132), 'STARS', False),
    ('achievement/achievement_planetarium', (174, 113, 209, 131), 'ARE', False),
    ('achievement/achievement_planetarium', (39, 115, 84, 135), 'THE', False),
    ('achievement/achievement_planetarium', (80, 138, 165, 161), 'CALLING', False),
    ('achievement/achievement_spindowndice', (154, 17, 202, 39), 'DICE', False),
    ('achievement/achievement_spindowndice', (45, 19, 147, 42), 'SPINDOWN', False),
    ('achievement/achievement_strangekey', (62, 20, 146, 42), 'STRANGE', False),
    ('achievement/achievement_redkey', (106, 14, 142, 36), 'RED', False),
    ('achievement/achievement_redkey', (153, 15, 189, 38), 'KEY', False),
    ('achievement/achievement_rottenpenny', (52, 20, 123, 45), 'ROTTEN', False),
    ('achievement/achievement_bloodypenny', (75, 18, 142, 42), 'BLOODY', False),
    ('achievement/achievement_sacredorb', (48, 24, 140, 47), 'SACRED', False),
    ('achievement/achievement_sacredorb', (152, 24, 200, 49), 'ORB', False),
    ('achievement/achievement_starofbethlehem', (37, 17, 86, 41), 'STAR', False),
    ('achievement/achievement_starofbethlehem', (94, 17, 116, 37), 'OF', False),
    ('achievement/achievement_urnofsouls', (144, 17, 207, 39), 'SOULS', False),
    ('achievement/achievement_urnofsouls', (54, 19, 95, 39), 'URN', False),
    ('achievement/achievement_urnofsouls', (107, 19, 133, 36), 'OF', False),
    ('achievement/achievement_thelost', (122, 46, 171, 66), 'LOST', False),
    ('achievement/achievement_thelost', (73, 48, 114, 66), 'THE', False),
    ('achievement/achievement_d6', (126, 123, 162, 150), 'D6', False),
    ('achievement/achievement_d6', (36, 15, 90, 34), 'ISAAC', False),
    ('achievement/achievement_d6', (103, 15, 145, 34), 'NOW', False),
    ('achievement/achievement_d6', (154, 13, 236, 34), 'HOLDS...', False),
    ('achievement/achievement_thelost', (111, 24, 193, 42), 'UNLOCKED', False),
    ('achievement/achievement_thelost', (56, 26, 94, 44), 'YOU', False),
    ('achievement/achievement_bluebaby', (108, 28, 190, 46), 'UNLOCKED', False),
    ('achievement/achievement_bluebaby', (53, 30, 91, 48), 'YOU', False),
    ('achievement/achievement_schoolbag', (165, 130, 232, 147), 'BASEMENT', False),
    ('achievement/achievement_schoolbag', (58, 135, 112, 147), 'APPEARED', False),
    ('achievement/achievement_schoolbag', (120, 135, 157, 147), 'INTHE', False),
    ('achievement/achievement_schoolbag', (26, 137, 50, 148), 'HAS', False),
    ('achievement/achievement_227_2newpills1', (73, 137, 106, 149), 'HAVE', False),
    ('achievement/achievement_246_everythingisterrible2', (128, 129, 163, 141), 'MODE', False),
    ('achievement/achievement_chad', (63, 41, 147, 54), 'SOMETHING', False),
    ('achievement/achievement_challenge24', (103, 135, 127, 148), 'TO', False),
    ('achievement/achievement_conquest', (64, 40, 123, 52), 'FORGOTTEN', False),
    ('achievement/achievement_conquest', (80, 146, 192, 159), 'INTHEBASEMENT', False),
    ('achievement/achievement_everythingisterrible', (55, 134, 157, 148), 'GAMEJUSTGOT', False),
    ('achievement/achievement_greedier', (116, 19, 149, 33), 'JUST', False),
    ('achievement/achievement_greedier', (155, 20, 183, 33), 'GOT', False),
    ('achievement/achievement_harbingers', (42, 140, 223, 154), 'THEHORSEMENARELOOSE', False),
    ('achievement/achievement_itlives', (25, 135, 54, 146), 'YOUR', False),
    ('achievement/achievement_pillgulp', (78, 138, 101, 149), 'HAS', False),
    ('achievement/achievement_secretexit', (64, 141, 96, 154), 'YOUR', False),
    ('achievement/achievement_secretexit', (104, 143, 132, 154), 'FATE', False),
    ('achievement/achievement_secretexit', (141, 143, 197, 154), 'DIVERGES', False),
    ('achievement/achievement_sistersvis', (120, 144, 172, 158), 'SHEOL', False),
    ('achievement/achievement_strangedoor', (176, 135, 219, 149), 'DEPTHS', False),
    ('main menu/statsmenu', (26, 228, 79, 247), 'DEATHS', False, 'statsmenu2'),
    ('main menu/statsmenu', (26, 249, 75, 267), 'ITEMS', False, 'statsmenu2'),
    ('main menu/statsmenu', (21, 269, 95, 290), 'MOMKILLS', False, 'statsmenu2'),
    ('main menu/statsmenu', (18, 287, 80, 307), 'SECRETS', False, 'statsmenu2'),
    ('main menu/optionsmenu', (102, 285, 167, 296), 'HEARTSONLY', False),
    ('main menu/optionsmenu', (87, 365, 114, 377), 'BIG', False),
    ('main menu/optionsmenu', (86, 384, 128, 397), 'SMALL', False),
    ('main menu/optionsmenu', (101, 402, 178, 416), 'EXTRAHUD', False),
    ('main menu/optionsmenu', (77, 464, 119, 475), 'CLASSIC', False),
    ('main menu/optionsmenu', (5, 322, 98, 338), 'PENOPACITY', False),
    ('main menu/optionsmenu', (5, 403, 90, 418), 'ACTIVECAM', False),
    ('main menu/menu_dailyrun', (16, 176, 141, 206), 'TODAY,|GOTASCOREOF', False),
    ('main menu/menu_dailyrun', (136, 290, 250, 316), 'HASNOTPLAYED|THEDAILYRUN', False),
    ('main menu/winstreakwidget', (11, 12, 91, 35), 'WINSTREAK', False),
    ('pausescreen', (56, 143, 128, 161), 'RESUME', False),
    ('pausescreen', (130, 140, 183, 159), 'GAME', False),
    ('pausescreen', (70, 163, 116, 183), 'EXIT', False),
    ('pausescreen', (118, 164, 171, 183), 'GAME', False, 'pausescreen2'),
    ('pausescreen', (250, 129, 295, 142), 'INVITE', False),
    ('pausescreen', (253, 195, 291, 208), 'KICK', False),
    ('pausescreen', (76, 22, 164, 48), 'PAUSED!', False),
    ('pausescreen', (26, 212, 104, 238), 'MENU!', False),
]
# letters cut by hand, where the words' letters touch: (file, exact box, letter, size)
HAND_CUTS = [
    # the K of "THE BLACK RUNE", whole (the one in RED KEY touches the E, got split there and lost its
    # right side); the box also catches the C's tail, so only the K's own piece of ink is kept
    ('achievement/achievement_blackrune', (129, 19, 143, 38), 'K', 'big', True),
    ('achievement/achievement_bluebaby', (181, 136, 195, 155), 'W', 'small'),   # WTF!?
    ('achievement/achievement_bluebaby', (219, 134, 225, 155), '!', 'small'),
    ('achievement/achievement_bluebaby', (226, 134, 240, 156), '?', 'small'),
]
TITLE = ('achievement/achievement_schoolbag', (72, 17, 183, 45))
HOLDS = ('achievement/achievement_d6', (154, 13, 236, 34))          # the dots
TODAY = ('main menu/menu_dailyrun', (16, 176, 141, 206))            # the comma, on its first line
POPUPS = ('main menu/optionsmenu', (5, 241, 102, 318))              # the dash

# doodles from the game's spare sketch sheets, none of which the title screen or
# main menu show: (sheet, crop box, top-left on the 310 x 270 screen)
DOODLES = [
    ('sketches2', (15, 84, 90, 174), (-8, 58)),      # the crying baby, half behind the sheet
    ('sketch', (120, 142, 171, 189), (4, 192)),      # the bat skull
    ('sketches2', (206, 177, 255, 254), (258, 76)),  # the ghost
    ('sketch', (229, 89, 255, 125), (270, 206)),     # a little ghost face
    ('sketches2', (12, 9, 90, 80), (-34, -40)),      # the poop cloud, peeking in
    ('sketches2', (95, 10, 191, 70), (236, -30)),    # the spider baby, peeking in
    ('sketch', (174, 112, 227, 145), (190, 241)),    # a dead Isaac
]
# the loading screen's pictures in loading.png: frame a at (x, y), frame b 64 to its right
PICTURES = {'run': (0, 64), 'star': (128, 64), 'face': (0, 128), 'poop': (0, 192)}


def rgba(ui, name):
    return np.array(Image.open(os.path.join(ui, name + '.png')).convert('RGBA')).astype(int)


def ink_mask(a, tol=24):
    return (a[..., 3] == 255) & (np.abs(a[..., :3] - INK).sum(-1) <= tol)


def edge_mask(a):
    return (a[..., 3] == 255) & (np.abs(a[..., :3] - EDGE).sum(-1) <= 12)


def _shift(m, dy, dx):
    p = np.pad(m, 3)
    return p[3 + dy:3 + dy + m.shape[0], 3 + dx:3 + dx + m.shape[1]]


def _corners(m, reach, inside):
    """Convex corners of a mask: two perpendicular sides open, the pixel diagonally
    inside set (if inside), and the pixels along both sides set to `reach` deep."""
    out = np.zeros(m.shape, bool)
    for a, b in (((-1, 0), (0, -1)), ((-1, 0), (0, 1)), ((1, 0), (0, -1)), ((1, 0), (0, 1))):
        c = m & ~_shift(m, *a) & ~_shift(m, *b)
        if inside:
            c &= _shift(m, -a[0] - b[0], -a[1] - b[1])
        for d in (a, b):
            for r in range(1, reach + 1):
                c &= _shift(m, -r * d[0], -r * d[1])
        out |= c
    return out


SOFT = 0.10    # target share of grey-edge pixels in a letter: the title menu words have 0.139, but the discrete strictness levels overshoot on thin strokes, so aim lower


def soften(m):
    """The pixels of a letter's mask the game's menu words draw in the grey edge
    colour: its convex corners. The artist chose which, so there's no exact rule;
    of three strictnesses (a corner of a stroke at least 3 wide, at least 2, any)
    this takes the one that leaves the share nearest the title menu's words
    (SOFT of all pixels), so thin letters weigh the same as fat ones."""
    best, gap = np.zeros(m.shape, bool), 9
    for reach, inside in ((2, True), (1, True), (1, False)):
        c = _corners(m, reach, inside)
        g = abs(c.sum() / max(m.sum(), 1) - SOFT)
        if g < gap:
            best, gap = c, g
    return best


def thicken(m):
    """A mask one pixel fatter down and right (a 2 x 2 dilation; the mask grows a row and a column)."""
    h, w = m.shape
    out = np.zeros((h + 1, w + 1), bool)
    for dy in (0, 1):
        for dx in (0, 1):
            out[dy:dy + h, dx:dx + w] |= m
    return out


def menu_img(m):
    im = Image.fromarray(menu_ink(m), 'RGBA')
    return im.crop(im.getbbox())


def menu_ink(m):
    """A letter's mask as the game's menu words are drawn: ink, corners in the edge grey."""
    sub = np.zeros(m.shape + (4,), np.uint8)
    sub[m] = tuple(INK) + (255,)
    sub[soften(m)] = tuple(EDGE) + (255,)
    return sub


# ------------------------------------------------------------------ letters

def tidy(m):
    """A letter's main stroke and anything within two pixels of it (drops stray bits)."""
    lab, k = ndimage.label(m, structure=np.ones((3, 3)))
    if k <= 1:
        return m
    sizes = ndimage.sum(m, lab, range(1, k + 1))
    keep = lab == (np.argmax(sizes) + 1)
    near = ndimage.binary_dilation(keep, iterations=2)
    for i in range(1, k + 1):
        if (near & (lab == i)).any():
            keep |= lab == i
    return keep


def cut(ui, name, box, text, turn, key=None):
    """A word's letters: [{ch, img, h (ink rows), id}], or fewer if it didn't split cleanly."""
    x0, y0, x1, y1 = box
    unlock = name.startswith('achievement/')
    a = rgba(ui, name)[max(y0 - 2, 0):y1 + 2, max(x0 - 2, 0):x1 + 2]
    ink, edge = ink_mask(a), edge_mask(a)
    if turn:
        a, ink, edge = np.rot90(a, 1), np.rot90(ink, 1), np.rot90(edge, 1)
    lab, k = ndimage.label(ink, structure=np.ones((3, 3)))
    pieces = []
    for i in range(1, k + 1):
        m = lab == i
        ys, xs = np.nonzero(m)
        if (ys.max() - ys.min()) <= 4 and (xs.max() - xs.min()) > 14:
            continue                                   # an underline
        pieces.append(m)
    lines = text.split('|')
    cy = lambda m: np.nonzero(m)[0].mean()
    pieces.sort(key=cy)
    if len(lines) > 1:
        cs = [cy(p) for p in pieces]
        cuts = sorted(sorted(range(1, len(cs)), key=lambda i: cs[i] - cs[i - 1])[-(len(lines) - 1):])
        rows = [pieces[s:e] for s, e in zip([0] + cuts, cuts + [len(pieces)])]
    else:
        rows = [pieces]
    x0s = lambda m: np.nonzero(m)[1].min()
    x1s = lambda m: np.nonzero(m)[1].max() + 1
    out = []
    for row, line in zip(rows, lines):
        n = len(line)
        dots = sum(1 for c in line if c in '.')
        small = [p for p in row if p.sum() < 10 and not dots]
        row = [p for p in row if p.sum() >= 10 or dots]
        for sm in small:                               # a broken stroke joins the piece it sits over
            if not row:
                break
            mx = np.nonzero(sm)[1].mean()
            best = min(range(len(row)), key=lambda i: 0 if x0s(row[i]) - 1 <= mx <= x1s(row[i]) + 1
                       else min(abs(mx - x0s(row[i])), abs(mx - x1s(row[i]))) + 3)
            row[best] = row[best] | sm
        row.sort(key=x0s)
        if not row:
            continue
        allm = np.logical_or.reduce(row)
        avg = (x1s(allm) - x0s(allm)) / n
        guard = 0
        while len(row) < n and guard < 40:             # letters that touch: split at the thinnest column
            guard += 1
            pi = max(range(len(row)), key=lambda i: (x1s(row[i]) - x0s(row[i])) / avg)
            p = row[pi]
            px0, px1 = x0s(p), x1s(p)
            if px1 - px0 < 6:
                break
            col = p.sum(0)
            want = max(round((px1 - px0) / avg), 2)
            target = px0 + (px1 - px0) / want
            c = min(range(px0 + 3, px1 - 2), key=lambda x: col[x] * 3 + abs(x - target) * 0.6)
            l, r = p.copy(), p.copy()
            l[:, c:] = False
            r[:, :c] = False
            row.pop(pi)
            row += [l, r]
            row.sort(key=x0s)
        while len(row) > n:                            # a letter in two pieces: join the narrowest to its neighbour
            i = min(range(len(row)), key=lambda i: x1s(row[i]) - x0s(row[i]))
            j = i - 1 if i == len(row) - 1 or (i > 0 and x0s(row[i]) - x1s(row[i - 1]) < x0s(row[i + 1]) - x1s(row[i])) else i + 1
            row[j] = row[j] | row[i]
            row.pop(i)
        if len(row) != n:
            continue
        for m, ch in zip(row, line):
            m = tidy(m) if ch not in '.!?:' else m
            if unlock:                                     # an unlock paper's letters: redrawn as the menu words are
                sub = menu_ink(m)
            else:
                mm = m | (ndimage.binary_dilation(m) & edge)   # with the grey edging the game draws round its ink
                sub = np.zeros(a.shape, np.uint8)
                sub[mm] = a[mm]
            im = Image.fromarray(sub, 'RGBA')
            bb = im.getbbox()
            if not bb:
                continue
            ys = np.nonzero(m)[0]
            out.append(dict(ch=ch, img=im.crop(bb), h=int(ys.max() - ys.min() + 1), unlock=unlock,
                            id='%s:%s:%d' % (key or os.path.basename(name).replace('achievement_', ''), line, len(out))))
    return out


def components(ui, name, box):
    x0, y0, x1, y1 = box
    a = rgba(ui, name)[y0 - 2:y1 + 2, x0 - 2:x1 + 2]
    lab, k = ndimage.label(ink_mask(a), structure=np.ones((3, 3)))
    res = []
    for i, sl in enumerate(ndimage.find_objects(lab)):
        m = lab == i + 1
        if name.startswith('achievement/'):
            sub = menu_ink(m)
        else:
            sub = np.zeros(a.shape, np.uint8)
            sub[m] = a[m]
        im = Image.fromarray(sub, 'RGBA')
        res.append((sl[1].start, sl[0].start, int(m.sum()), im.crop(im.getbbox())))
    return res, y1 - y0


def marks(ui):
    """Punctuation, cut straight out: the dots of HOLDS..., the comma of TODAY, and the dash of POP-UPS."""
    out = []
    comps, _ = components(ui, *HOLDS)
    for x, y, area, im in comps:
        if area <= 16:
            out.append(dict(ch='.', img=im, h=im.height, id='holds:.:%d' % x, tier='small'))
    comps, height = components(ui, *TODAY)
    first = [c for c in comps if c[1] < height / 2]
    x, y, area, im = max(first, key=lambda c: c[0])
    out.append(dict(ch=',', img=im, h=im.height, id='today:,', tier='small'))
    comps, _ = components(ui, *POPUPS)
    for x, y, area, im in comps:
        if im.height <= 3 and 3 <= im.width <= 8:
            out.append(dict(ch='-', img=im, h=im.height, id='popups:-:%d' % x, tier='small'))
    return out


def hand_cut(ui, name, box, ch, tier, one_piece=False):
    """One letter from an exact box: its ink and grey edging, nothing from outside the box.
    one_piece: keep only the biggest connected piece of ink (a neighbour's tail in the box is dropped)."""
    x0, y0, x1, y1 = box
    a = rgba(ui, name)[y0:y1, x0:x1]
    m = ink_mask(a)
    if one_piece:
        lab, k = ndimage.label(m, structure=np.ones((3, 3)))
        m = lab == 1 + int(np.argmax(ndimage.sum(m, lab, range(1, k + 1))))
    if name.startswith('achievement/'):
        sub = menu_ink(m)
    else:
        mm = m | (ndimage.binary_dilation(m) & edge_mask(a))
        sub = np.zeros(a.shape, np.uint8)
        sub[mm] = a[mm]
    im = Image.fromarray(sub, 'RGBA')
    ys = np.nonzero(m)[0]
    return dict(ch=ch, img=im.crop(im.getbbox()), h=int(ys.max() - ys.min() + 1), tier=tier,
                unlock=name.startswith('achievement/'),
                id='%s:%s:hand' % (os.path.basename(name).replace('achievement_', ''), ch))


def letters(ui):
    """Every clean letter cut, with its size: the hand lettering's kit."""
    kit = []
    for s in SOURCES:
        kit += cut(ui, *s)
    by_word = {}
    for k in kit:
        by_word.setdefault(k['id'].rsplit(':', 1)[0], []).append(k['h'])
    for k in kit:
        hs = sorted(by_word[k['id'].rsplit(':', 1)[0]])
        wh = hs[len(hs) // 2]
        k['tier'] = 'big' if wh >= 17 else 'medium' if wh >= 14 else 'small'
    picks = json.load(open(os.path.join(HERE, 'hand_picks.json')))
    skip, only = set(picks['skip']), picks['only']
    looked_at = {i for t in only.values() for ids in t.values() for i in ids}
    good = []
    for k in kit:
        if k['id'] in looked_at:
            good.append(k)
            continue
        # pieces much wider or narrower than usual for their letter are two letters or a scrap
        same = [x['img'].width for x in kit if x['ch'] == k['ch'] and x['tier'] == k['tier']]
        med = sorted(same)[len(same) // 2]
        if k['ch'].isalpha() and k['ch'] != 'I' and not (0.6 * med <= k['img'].width <= 1.4 * med):
            continue
        if k['ch'].isalpha() and k['h'] < 0.65 * max(x['h'] for x in kit if x['id'].rsplit(':', 1)[0] == k['id'].rsplit(':', 1)[0]):
            continue
        good.append(k)
    # big and medium: the listed cuts for a letter that has a list; small: only
    # the listed cuts (every small letter was looked at, Nov 28 2026), and the
    # hand cuts
    chosen = [hand_cut(ui, *c) for c in HAND_CUTS]
    for k in good + marks(ui):
        allowed = only.get(k['tier'], {}).get(k['ch'])
        if k['id'] in skip or (allowed and k['id'] not in allowed) or (k['tier'] == 'small' and not allowed):
            continue
        chosen.append(k)
    for k in chosen:       # after the choosing, which goes by the cuts' widths as the game drew them
        if k.get('unlock') and k['tier'] == 'big' and k['ch'].isalpha():   # the papers' thinner pen, made as fat as the menu words'
            k['img'] = menu_img(thicken(np.array(k['img'])[..., 3] == 255))
            # k['h'] stays: the Writer picks letters by it, so words keep the letters they had
    return chosen


# ------------------------------------------------------------------ the page

def game_sheet(ui):
    """The Bestiary's left sheet, as the game draws it (tilt, outline and shadow untouched)."""
    a = rgba(ui, 'main menu/bestiarymenu')[0:222, 0:240].astype(np.uint8)
    lab, _ = ndimage.label(ndimage.binary_dilation(a[..., 3] > 0, iterations=1))
    keep = lab == lab[a.shape[0] // 2, a.shape[1] // 2]
    a[~keep] = 0
    return Image.fromarray(a, 'RGBA')


def background(ui):
    """The wall and the doodles (no vignette: the title screen has none), with the margin all round. The game's sheet is not drawn
    (Sean, Dec 22: the app's parchment lies here); it and where it would go are returned for the page's measurements."""
    W_, H_ = BW + 2 * M, BH + 2 * M
    im = Image.new('RGBA', (W_, H_), WALL + (255,))
    for sheet, box, at in DOODLES:
        d = Image.open(os.path.join(ui, 'main menu', sheet + '.png')).convert('RGBA').crop(box)
        ax, ay = at[0] + M, at[1] + M
        im.alpha_composite(d, (max(ax, 0), max(ay, 0)), (max(-ax, 0), max(-ay, 0)))
    sheet = game_sheet(ui)
    sx, sy = (W_ - sheet.width) // 2 + 1, (H_ - sheet.height) // 2 + 1
    return im.convert('RGB').convert('RGBA'), sheet, (sx, sy)


def edges(sheet):
    """The sheet's paper: its left and right x on each row, its top y in each column (-1: none)."""
    a = np.array(sheet).astype(int)
    paper = (a[..., 3] == 255) & (np.abs(a[..., :3] - SHEET_PAPER).sum(-1) <= 14)
    left = [int(np.nonzero(r)[0].min()) if r.any() else -1 for r in paper]
    right = [int(np.nonzero(r)[0].max()) if r.any() else -1 for r in paper]
    top = [int(np.nonzero(c)[0].min()) if c.any() else -1 for c in paper.T]
    return left, right, top


def title(ui):
    """SCHOOLBAG as lettered on the Schoolbag unlock paper, redrawn in the menu ink with the menu words' softened corners."""
    name, (x0, y0, x1, y1) = TITLE
    a = rgba(ui, name)[y0 - 1:y1 + 1, x0 - 1:x1 + 1]
    im = Image.fromarray(menu_ink(ink_mask(a)), 'RGBA')
    return im.crop(im.getbbox())


def pictures(ui):
    """The loading pictures (white on nothing in loading.png) in ink, both frames cut to the box that holds both."""
    src = Image.open(os.path.join(ui, 'loading.png')).convert('RGBA')
    def ink(im):
        out = Image.new('RGBA', im.size, tuple(int(v) for v in INK) + (255,))
        out.putalpha(im.convert('L').point(lambda v: 255 if v > 128 else 0))
        return out
    out = {}
    for name, (x, y) in PICTURES.items():
        a = ink(src.crop((x, y, x + 64, y + 64)))
        b = ink(src.crop((x + 64, y, x + 128, y + 64)))
        # both frames cut to the box that holds both: frame b reaches past a's (the running Isaac's arms, the face's tears)
        ba, bb_ = a.getbbox(), b.getbbox()
        bb = (min(ba[0], bb_[0]), min(ba[1], bb_[1]), max(ba[2], bb_[2]), max(ba[3], bb_[3]))
        out['wel_%s_a' % name], out['wel_%s_b' % name] = a.crop(bb), b.crop(bb)
    return out


def pack(pieces, width=512):
    """Shelf-packs {name: image} into one sheet: the sheet and {name: [x, y, w, h]}."""
    order = sorted(pieces, key=lambda n: (-pieces[n].height, n))
    pos, x, y, row = {}, 0, 0, 0
    for n in order:
        im = pieces[n]
        if x + im.width > width:
            x, y, row = 0, y + row + 1, 0
        pos[n] = [x, y, im.width, im.height]
        x += im.width + 1
        row = max(row, im.height)
    sheet = Image.new('RGBA', (width, y + row), (0, 0, 0, 0))
    for n, im in pieces.items():
        sheet.paste(im, tuple(pos[n][:2]))
    return sheet, pos


def add(ui, bundle):
    bg, sheet, (sx, sy) = background(ui)
    pieces = {'wel_bg': bg, 'wel_title': title(ui)}
    pieces.update(pictures(ui))
    kit = letters(ui)
    meta = []
    for i, k in enumerate(kit):
        pieces['hl_%d' % i] = k['img']
        meta.append(['hl_%d' % i, k['ch'], k['tier'], k['h']])
    img, pos = pack(pieces)
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    os.makedirs(os.path.join(bundle, 'data'), exist_ok=True)
    img.save(os.path.join(bundle, 'sheets', 'welcome.png'), optimize=True)
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions = {k: v for k, v in regions.items() if not (k.startswith('wel_') or k.startswith('hl_')) or k in pos}   # in the order they had
    for n, p in pos.items():
        regions[n] = ['welcome.png'] + p
    json.dump(regions, open(rpath, 'w'))
    left, right, top = edges(sheet)
    data = {'margin': M, 'sheet': [sx, sy, sheet.width, sheet.height],
            'left': left, 'right': right, 'top': top, 'letters': meta}
    json.dump(data, open(os.path.join(bundle, 'data', 'welcome.json'), 'w'))
    from collections import Counter
    c = Counter((m[2], m[1]) for m in meta)
    for t in ('big', 'medium', 'small'):
        print(t, sum(v for (tt, _), v in c.items() if tt == t), ''.join(sorted(ch for (tt, ch) in c if tt == t)))
    print('welcome sheet', img.size, len(pos), 'pieces; sheet at', (sx, sy), sheet.size)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help='the extraction\'s gfx/ui folder')
    ap.add_argument('--bundle', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.ui, a.bundle)


if __name__ == '__main__':
    main()
