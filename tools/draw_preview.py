"""Draws the Workshop thumbnail, mod/preview.png: an original pixel backpack
beside a charge bar, like an item in Isaac's active slot. Original art drawn in
code (no game art, no AI image generator). Drawn at 64x64 and scaled 8x to
512x512.

    python3 tools/draw_preview.py [out.png]

Needs Pillow.
"""
import sys
from PIL import Image, ImageDraw

N = 64
BG = (62, 35, 30)
OUTLINE = (16, 10, 10)
LEATHER = (166, 100, 58)
POCKET = (132, 76, 46)
STRAP = (96, 54, 36)
FLAP = (194, 128, 78)
BUCKLE = (238, 196, 70)
BAR = (40, 36, 38)
BAR_EMPTY = (80, 76, 78)
BAR_FULL = (36, 190, 50)


def rr(d, box, r, fill, width=2):
    d.rounded_rectangle(box, radius=r, fill=fill, outline=OUTLINE, width=width)


def backpack(d):
    rr(d, (23, 7, 40, 22), 6, STRAP)                  # carry handle
    rr(d, (27, 11, 36, 22), 3, BG)
    for x in (8, 48):                                 # side pockets
        rr(d, (x, 32, x + 7, 52), 3, POCKET)
    rr(d, (12, 15, 51, 56), 12, LEATHER)              # body
    d.line([(19, 18), (27, 17)], fill=FLAP, width=2)
    rr(d, (18, 37, 45, 53), 5, POCKET)                # front pocket
    d.line([(20, 42), (43, 42)], fill=OUTLINE)
    rr(d, (12, 15, 51, 33), 10, FLAP)                 # flap
    for x in (21, 39):                                # buckled straps
        rr(d, (x, 27, x + 4, 39), 1, STRAP, width=1)
        d.rectangle((x + 1, 34, x + 3, 36), fill=BUCKLE)


def draw():
    bag = Image.new('RGBA', (N, N))
    backpack(ImageDraw.Draw(bag))
    bag = bag.crop((7, 6, 57, 58))
    im = Image.new('RGB', (N, N), BG)
    im.paste(bag, (2, 6), bag)
    d = ImageDraw.Draw(im)
    d.rectangle((54, 9, 61, 55), fill=BAR, outline=OUTLINE, width=2)
    for y in range(12, 52, 8):
        d.rectangle((56, y + 1, 59, y + 7), fill=BAR_FULL if y > 18 else BAR_EMPTY)
    return im.resize((N * 8, N * 8), Image.NEAREST)


def main(out='mod/preview.png'):
    draw().save(out, optimize=True)


if __name__ == '__main__':
    main(*sys.argv[1:2])
