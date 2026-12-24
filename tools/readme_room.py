"""The top screen of the README's in-run picture: Eve on Dross II, and what the
mod draws over the game (the hearts and the banner, where it really put them).

The room, Eve and the fonts are cut from the game's own files in the private art
repo. The exits match the map in readme_shots.py. The game's shallow water isn't
drawn: its art was never extracted.
"""
import json
import struct
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw

Z = 9                # canvas pixels per game point: 3840 x 2160 for the game's 426.67 x 240
VIEW = (3840, 2160)
MID = (234, 156)     # the middle of a room of 468 x 312 with its walls
ORDER = "body body0 body1 head head0 head1 head2 head3 head4 head5 top0".split()


def load(path):
    return Image.open(path).convert("RGBA")


def cell(sheet, x, y, w=32, h=32):
    return sheet.crop((x, y, x + w, y + h))


def frames(path, anim):
    """The first frame of each layer of an .anm2 animation: (layer's name, its numbers)."""
    root = ET.parse(path).getroot()
    layers = {layer.get("Id"): layer.get("Name") for layer in root.iter("Layer")}
    for a in root.iter("Animation"):
        if a.get("Name") == anim:
            for layer in a.iter("LayerAnimation"):
                f = layer.find("Frame")
                if f is not None and layer.get("Visible") != "false":
                    yield layers[layer.get("LayerId")], {k: round(float(f.get(k))) for k in (
                        "XPosition", "YPosition", "XPivot", "YPivot", "XCrop", "YCrop", "Width", "Height")}


def cut(sheet, f):
    return cell(sheet, f["XCrop"], f["YCrop"], f["Width"], f["Height"])


def tile(col, row):
    """The middle of a floor tile (13 x 7 of them)."""
    return MID[0] + (col - 6) * 26, MID[1] + (row - 3) * 26


def room(gfx):
    walls, im = load(gfx / "backdrop/02x_dross.png"), Image.new("RGBA", (468, 312), (0, 0, 0, 255))
    piped = cell(walls, 234, 0, 234, 156)               # drains in the wall, a tiled floor
    plain = cell(walls, 0, 0, 234, 156)
    plain.paste(piped.crop((52, 52, 234, 156)), (52, 52))
    pipes = load(gfx / "backdrop/02x_dross_pipes.png")
    for x, row in ((78, 26), (130, 104), (182, 182)):   # sewage out of the top drains, then the side ones
        piped.alpha_composite(cell(pipes, 78, row, 26, 26), (x, 26))
    for y, row in ((78, 0), (130, 52)):
        piped.alpha_composite(cell(pipes, 26, row, 26, 26), (26, y))
    for i, q in enumerate((piped, piped, plain, plain)):
        q = q.transpose(Image.FLIP_LEFT_RIGHT) if i % 2 else q
        q = q.transpose(Image.FLIP_TOP_BOTTOM) if i > 1 else q
        im.alpha_composite(q, (234 * (i % 2), 156 * (i // 2)))
    props = load(gfx / "grid/props_02x_dross.png")
    for col, row, x, y in ((0, 0, 98, 196), (3, 0, 332, 112), (6, 0, 150, 116), (1, 1, 196, 206), (4, 1, 352, 190), (6, 1, 120, 150),
                           (0, 2, 270, 214), (3, 2, 84, 112), (7, 2, 300, 150), (9, 0, 262, 108)):
        im.alpha_composite(cell(props, col * 26, row * 26, 26, 26), (x, y))
    sheet = load(gfx / "grid/door_downpour.png")
    for side, turn in ((-169, 90), (169, -90)):
        door = Image.new("RGBA", (128, 128))
        for x in (64, 0):                               # the way through, then the frame
            door.alpha_composite(cell(sheet, x, 0, 64, 48), (32, 22))
        im.alpha_composite(door.rotate(turn), (MID[0] + side - 64, MID[1] - 64))
    rocks, poop, corn = (load(gfx / f"grid/{n}.png") for n in ("rocks_dross", "grid_poop_1", "grid_poop_corn"))
    for col, row, sheet, x, y in ((2, 1, rocks, 0, 0), (10, 1, rocks, 32, 0), (3, 1, rocks, 64, 32), (9, 1, rocks, 64, 0), (2, 2, rocks, 64, 0),
                                  (10, 2, rocks, 0, 0), (2, 4, rocks, 32, 0), (10, 4, rocks, 32, 32), (2, 5, rocks, 0, 0), (3, 5, poop, 0, 0),
                                  (9, 5, rocks, 64, 64), (10, 5, rocks, 64, 0), (12, 6, corn, 0, 0), (0, 6, poop, 64, 0)):
        cx, cy = tile(col, row)
        im.alpha_composite(cell(sheet, x, y), (cx - 16, cy - 16))
    shade = load(gfx / "backdrop/shading.png")
    im.alpha_composite(shade, (MID[0] - shade.width // 2, MID[1] - shade.height // 2))
    return im


def player(im, gfx, skin, costumes, x, y):
    """Facing us, feet at x, y, with costumes on as the game's own .anm2 files place them."""
    shadow = Image.new("RGBA", (208, 80))
    ImageDraw.Draw(shadow).ellipse((0, 0, 207, 79), fill=(0, 0, 0, 90))
    im.alpha_composite(shadow.resize((26, 10), Image.LANCZOS), (x - 13, y - 5))
    sheet = load(gfx / f"characters/costumes/{skin}.png")
    worn = {"body": (cell(sheet, 0, 32), -16, -23), "head": (cell(sheet, 0, 0), -16, -33)}
    for anm2, png in costumes:
        picture = load(gfx / f"characters/costumes/{png}.png")
        for anim in ("WalkDown", "HeadDown"):
            for name, f in frames(gfx / f"characters/{anm2}.anm2", anim):
                worn[name] = cut(picture, f), f["XPosition"] - f["XPivot"], f["YPosition"] - f["YPivot"]
    for name in ORDER:
        if name in worn:
            part, dx, dy = worn[name]
            im.alpha_composite(part, (x + dx, y + dy))


class Font:
    """One of the game's binary BMFont files."""

    def __init__(self, fnt, sheet):
        d, i = fnt.read_bytes(), 4
        self.sheet, self.glyphs, self.kerns = sheet, {}, {}
        while i < len(d):
            kind, n = d[i], struct.unpack("<I", d[i + 1:i + 5])[0]
            body, i = d[i + 5:i + 5 + n], i + 5 + n
            for j in range(0, n, 20) if kind == 4 else ():
                c, *g = struct.unpack("<IHHHHhhh", body[j:j + 18])
                self.glyphs[c] = g
            for j in range(0, n, 10) if kind == 5 else ():
                a, b, k = struct.unpack("<IIh", body[j:j + 10])
                self.kerns[a, b] = k

    def draw(self, canvas, words, x, y, box):
        pens, pen, last = [], 0, None
        for ch in map(ord, words):
            pen += self.kerns.get((last, ch), 0)
            pens.append((ch, pen))
            pen, last = pen + self.glyphs[ch][6], ch
        x += (box - pen) / 2 if box else 0
        for ch, at in pens:
            gx, gy, w, h, dx, dy, _ = self.glyphs[ch]
            if w and h:
                g = cell(self.sheet, gx, gy, w, h).resize((w * Z, h * Z), Image.NEAREST)
                canvas.alpha_composite(g, (round((x + at + dx) * Z), round((y + dy) * Z)))


def pcx(path):
    """A run-length PCX, as the game's font pages are."""
    d = path.read_bytes()
    x0, y0, x1, y1 = struct.unpack("<4H", d[4:12])
    planes, line, w, h = d[65], struct.unpack("<H", d[66:68])[0], x1 - x0 + 1, y1 - y0 + 1
    out, i = bytearray(), 128
    while len(out) < line * planes * h:
        b, i = d[i], i + 1
        if b >= 0xC0:
            out += bytes([d[i]]) * (b & 0x3F)
            i += 1
        else:
            out.append(b)
    bands = [Image.frombytes("L", (w, h), b"".join(bytes(out[(y * planes + k) * line:(y * planes + k) * line + w]) for y in range(h)))
             for k in range(planes)]
    return Image.merge("RGBA" if planes == 4 else "RGB", bands).convert("RGBA")


def top_screen(art_repo, calls):
    gfx, data = art_repo / "extraction/gfx", art_repo / "tools/mockups/3dsplus/data/font"
    thin = art_repo / "extraction/font/pftempestasevencondensed"
    scene = room(gfx)
    player(scene, gfx, "character_005_eve", [("character_005_evehead", "character_005_evehead"), ("028_the belt", "costume_015_belt")], MID[0], MID[1] + 16)
    big = scene.resize((scene.width * Z, scene.height * Z), Image.NEAREST)
    x, y = (big.width - VIEW[0]) // 2, (big.height - VIEW[1]) // 2
    im = big.crop((x, y, x + VIEW[0], y + VIEW[1]))

    fonts = {"upheaval": Font(data / "upheaval.fnt", pcx(data / "upheaval_0.pcx")),
             "pftempestasevencondensed": Font(thin.with_suffix(".fnt"), load(f"{thin}_0.png"))}
    streak, hearts = load(gfx / "ui/effect_024_streak.png"), load(gfx / "ui/ui_hearts.png")
    for c in json.loads(calls.read_text()):
        name = c["what"].split("/")[-1].rsplit(".", 1)[0]
        if "words" in c:
            fonts[name].draw(im, c["words"], c["x"], c["y"], c["box"])
        elif name == "ui_streak":
            im.alpha_composite(streak.resize((streak.width * Z, streak.height * Z), Image.NEAREST), (round((c["x"] - 208) * Z), round((c["y"] - 30) * Z)))
        elif name == "ui_hearts":
            z = round(c["scale"] * Z)
            for _, f in frames(gfx / "ui/ui_hearts.anm2", c["anim"]):
                h = cut(hearts, f)
                im.alpha_composite(h.resize((h.width * z, h.height * z), Image.NEAREST),
                                   (round(c["x"] * Z) - f["XPivot"] * z, round(c["y"] * Z) - f["YPivot"] * z))
        else:
            raise SystemExit(f"readme_room: don't know how to draw {c['what']}")
    return im.convert("RGB")
