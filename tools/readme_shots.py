#!/usr/bin/env python3
"""Draws the README's pictures: placeholders until 1.0.

    python3 tools/readme_shots.py <schoolbag-art checkout> <out folder>

schoolbag-hero.png is the title screen over the app's between-runs page, on a
handheld, and schoolbag-run.png is both screens in a run (readme_room.py draws
the top one). The others are the bottom screen at a moment of a made-up run. Each
moment is one entry in SHOTS: readme_moment.lua plays it through the real mod,
and the app's own renderer (app/dev/Render.java) draws the state that comes out.

The pictures hold game art, so they go on a GitHub release (the README pictures
workflow does it), never into this repo. The handheld is our own drawing:
readme_handheld.svg, exported to readme_handheld.png (a browser at 1640 x 2030
with a clear background). Needs javac, lua5.3 with lua-socket, and Pillow.

Keep the runs believable: items from pools they really come from, numbers that
match the items, and floors the game could make (floor() refuses one with a loop).
"""
import json
import re
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw

import readme_room

ROOT = Path(__file__).resolve().parent.parent
TOP, BOTTOM = (156, 112, 1328, 747), (444, 1092, 752, 655)  # the screens in readme_handheld.png: x, y, w, h
MARKS = "momsHeart isaac satan blueBaby lamb bossRush hush megaSatan delirium mother beast greed"
CHEST, COIN, HEART, BATTERY, PILL = ({"v": v, "s": s} for v, s in ((60, 1), (20, 1), (10, 1), (90, 1), (70, 5)))
SLOTS, BLOOD, BEGGAR = {"slot": 1}, {"slot": 2}, {"slot": 4}


def item(n, price=None):
    return {"v": 100, "s": n, **({"price": price} if price else {})}


def person(kind, name, items, hearts, actives=(), trinkets=(), pockets=(), **stats):
    base = {"speed": 1.0, "tears": 2.73, "damage": 3.5, "range": 6.5, "shotSpeed": 1.0, "luck": 0}
    most, now, soul, *black = hearts  # halves; black marks which soul hearts are black, a bit each
    return {"type": kind, "name": name, "items": items, "hp": {"max": most, "hearts": now, "soul": soul, "black": sum(black)}, "actives": actives,
            "trinkets": trinkets, "pockets": pockets, "stats": {**base, **stats}}


# Pencil strokes on the 1240 x 1080 screen: a "?" circled where three rooms meet, an arrow, and "Bomb!"
NOTE = ("585,448 635,436 676,466 678,515 645,546 595,544 566,512 572,466 612,440;604,474 616,458 640,462 643,484 626,498 624,510;"
        "623,526 625,529;730,290 712,345 682,405;682,405 680,375;682,405 708,393;590,250 590,190;590,190 625,195 622,218 590,220;"
        "590,220 632,226 628,250 590,250;660,222 645,238 660,252 676,238 660,222;695,252 696,222;696,230 712,222 718,234 718,252;"
        "718,232 734,222 742,234 741,252;766,190 764,252;764,236 780,224 794,238 780,252 765,248;820,188 817,232;816,249 818,252")

# A floor is drawn a letter a room: n plain, s shop, t treasure, b boss, q secret, u super secret, a arcade, c curse,
# k sacrifice, m the mirror's room; a capital has been visited, @ is the room he's in (its type is `here`), = is the rest of a wide room.
# `top` is the first row's place on the game's 13 x 13 grid; `hidden` rooms are there but not on the map yet.
SHOTS = {
    "run": dict(  # both screens: Eve has just picked up Petrified Poop
        stage=2, stageType=5, backdrop=45, floor="Dross II", seed="EVE5 M1RR", time=613, coins=17, bombs=2, keys=0, deal=0.28, here=1, top=3,
        map=["....TN.......", ".....N@n.....", "...sNN.......", ".....N.......", "....MNn......", "......b......"], hidden=[(6, 8)],
        path=[(5, 6), (5, 7), (4, 7), (5, 7), (5, 6), (5, 5), (4, 5), (5, 5), (5, 4), (5, 3), (4, 3), (5, 3), (5, 4), (6, 4)],
        left={(5, 7): [CHEST], (4, 5): [BEGGAR], (5, 3): [PILL]},
        people=[person(5, "Eve", [122, 117, 142, 25, 46, 28], (6, 5, 6, 1), [(126, 0)], [], [{"card": 9}], speed=1.53, luck=1)],
        event={"kind": "hold", "trinket": 2}, page=["map"]),
    "map": dict(  # Isaac has just picked up Curved Horn
        stage=3, stageType=0, backdrop=4, floor="Caves I", seed="T3RS B4GS", time=701, coins=12, bombs=3, keys=0, deal=0.26, here=1, top=3,
        map=[".........b...", ".....T@n=n...", ".....qN......", "...nSNNNn....", "......N......", "......n......"],
        hidden=[(9, 4), (5, 5), (6, 8)], path=[(6, 6), (5, 6), (4, 6), (5, 6), (6, 6), (7, 6), (6, 6), (6, 7), (6, 6), (6, 5), (6, 4), (5, 4), (6, 4)],
        left={(7, 6): [CHEST], (5, 6): [SLOTS], (4, 6): [item(54, 15), item(63, 15)], (6, 7): [PILL], (5, 4): [item(111)]},
        people=[person(0, "Isaac", [1, 25, 21, 46, 28], (8, 7, 2), [(105, 4)], [], [{"card": 8}], speed=1.3, tears=3.43, damage=5.5, luck=1)],
        event={"kind": "hold", "trinket": 35}, page=["map", "decals=5a17"]),
    "item": dict(  # Judas reads what Tech X does
        stage=3, stageType=1, backdrop=5, floor="Catacombs I", seed="JUD4 SKSS", time=654, coins=26, bombs=4, keys=1, here=4, top=4,
        map=["......N......", "...@NNNn.....", "......N......", "......s......"], path=[(6, 4), (6, 5), (6, 6), (6, 5), (5, 5), (4, 5), (3, 5)],
        people=[person(3, "Judas", [3, 27, 21, 142], (4, 4, 4), [(34, 3)], [36], [{"card": 20}], speed=1.3)],
        event={"kind": "hold", "item": 395}, page=["items", "-", "-", "open"]),
    "notes": dict(  # Isaac takes Wire Coat Hanger from the boss
        stage=2, stageType=0, backdrop=1, floor="Basement II", seed="H4NG 3RYY", time=497, coins=14, bombs=3, keys=2, deal=0.42, here=5, top=4,
        map=["......N......", "...TNNNs.....", "......N......", "......N@....."],
        path=[(6, 5), (6, 4), (6, 5), (5, 5), (4, 5), (3, 5), (4, 5), (5, 5), (6, 5), (6, 6), (6, 7), (7, 7)],
        people=[person(0, "Isaac", [48, 25, 46], (8, 7, 0), [(105, 6)], [], [{"card": 6}], tears=3.43, luck=1)],
        event={"kind": "hold", "item": 32}, page=["notes", "change=tears:0.7", "marks"]),
    "draw": dict(  # Lazarus marks where he thinks the secret room is
        stage=5, stageType=2, backdrop=9, floor="Dank Depths I", seed="B0MB HERE", time=1173, coins=8, bombs=3, keys=0, here=1, top=3,
        map=["...TNNNA.....", "....Nq@......", "...NN.Nn.....", "...s..n......", "......nb....."], hidden=[(5, 4), (6, 7), (7, 7)],
        path=[(4, 3), (4, 4), (4, 5), (3, 5), (4, 5), (4, 4), (4, 3), (3, 3), (4, 3), (5, 3), (6, 3), (7, 3), (6, 3), (6, 4), (6, 5), (6, 4)],
        left={(6, 4): [CHEST, COIN, COIN], (4, 5): [HEART], (7, 3): [SLOTS, BLOOD], (3, 5): [PILL]},
        people=[person(8, "Lazarus", [214, 46, 25, 72], (8, 8, 2), [(97, 2)], [36], [{"card": 5}], luck=1)],
        page=["map", "mapzoom=full", "draw=1", f"ink={NOTE}"]),
    "reveal": dict(  # Cain takes I can see forever!
        stage=2, stageType=1, backdrop=2, floor="Cellar II", seed="C4NT S33M", time=470, coins=9, bombs=2, keys=4, here=1, top=3,
        map=["........u....", "......@qn....", ".....sNNN....", ".......N.....", "......TNn....", "........b...."],
        hidden=[(8, 3), (7, 4), (8, 8)], path=[(7, 6), (7, 7), (6, 7), (7, 7), (7, 6), (7, 5), (8, 5), (7, 5), (6, 5), (6, 4)],
        left={(8, 5): [BATTERY], (7, 7): [HEART]}, identified=[4], pillEffects={"4": 23},
        people=[person(2, "Cain", [46, 25, 48], (6, 6, 0), [(66, 2)], [19], luck=1)],
        event={"kind": "pill", "effect": 23, "reveals": [(8, 3), (7, 4)]}, page=["map"]),
    "actives": dict(  # Magdalene in a Sacrifice Room, with the Schoolbag and Starter Deck
        stage=5, stageType=1, backdrop=30, floor="Necropolis I", seed="M4GG 13HP", time=1266, coins=11, bombs=1, keys=2, here=13, top=2,
        map=["....t........", "....NNNNN....", "....N.@.N....", "...NNN..n....", "...S.n......."],
        path=[(4, 5), (5, 5), (4, 5), (3, 5), (3, 6), (3, 5), (4, 5), (4, 4), (4, 3), (5, 3), (6, 3), (7, 3), (8, 3), (8, 4), (8, 3), (7, 3), (6, 3), (6, 4)],
        left={(5, 5): [HEART, HEART], (8, 4): [BLOOD], (5, 3): [PILL], (3, 6): [item(63, 15)]},
        people=[person(1, "Magdalene", [534, 22, 251, 72, 28], (14, 9, 0), [(45, 4), (58, 1)], [34], [{"card": 6}, {"card": 51}])], page=["map"]),
    "floor": dict(  # Samson arrives on an XL floor with the Compass and Treasure Map
        stage=5, stageType=0, backdrop=7, floor="Depths XL", curses=2, seed="8K2V 0PXM", time=1456, coins=23, bombs=5, keys=2, here=1, top=2,
        map=[".t....t......", ".n=...n..s...", "..n...n..n.k.", "..nnn.@nnnn=.", "..c.nnn.a.n..", "......n...b..", "......n...b.."],
        people=[person(6, "Samson", [157, 25, 54, 14, 21, 28], (8, 8, 2), [(65, 3)], [1], [{"card": 4}])],
        event={"kind": "floor"}, page=["map", "mapzoom=full"]),
    "twins": dict(
        stage=8, stageType=1, backdrop=11, floor="Utero II", seed="TW1N TW1N", time=2205, coins=42, bombs=7, keys=5, here=1, top=4,
        map=["......N......", "....nN@n.....", "......N......"], path=[(6, 6), (6, 5), (6, 4), (6, 5), (5, 5), (6, 5)], identified=[3], pillEffects={"3": 16},
        people=[person(19, "Jacob", [1, 27, 48, 14, 142, 21], (6, 5, 2), [(105, 4)], [35], [{"card": 6}]),
                person(20, "Esau", [7, 46, 28, 118, 22, 51], (4, 4, 3), [(35, 4)], [42], [{"pill": 3}])], page=["items"]),
}
TYPES = {"n": 1, "s": 2, "t": 4, "b": 5, "q": 7, "u": 8, "a": 9, "c": 10, "k": 13, "m": 1}


def names(art_repo):
    """What the game calls every item, trinket, card and pill, from its own files."""
    items = (art_repo / "extraction/items.xml").read_text(encoding="utf8")
    pockets = (art_repo / "extraction/pocketitems.xml").read_text(encoding="utf8")
    out = {}
    for kind, tags, source in (("items", "passive|active|familiar", items), ("trinkets", "trinket", items),
                               ("cards", "card|rune", pockets), ("pills", "pilleffect", pockets)):
        out[kind] = {}
        for tag in re.findall(rf"<(?:{tags})\s[^>]*>", source):
            a = dict(re.findall(r'\b(\w+)="([^"]*)"', tag))
            name = a["name"].strip("#").removesuffix("_NAME")
            out[kind][a["id"]] = {"name": name, "charges": int(a.get("maxcharges", 0))} if kind == "items" else name
    return out


def floor(shot):
    """The shot's rooms, checked: every room but the secret ones is joined to the rest one way only, as in the game."""
    grid = {(x, shot["top"] + dy): ch for dy, row in enumerate(shot["map"]) for x, ch in enumerate(row) if ch != "."}
    rooms, at = [], {}
    for (x, y), ch in sorted(grid.items(), key=lambda c: (c[0][1], c[0][0])):
        if ch == "=":
            continue
        kind = shot["here"] if ch == "@" else TYPES[ch.lower()]
        wide = grid.get((x + 1, y)) == "="
        rooms.append({"index": y * 13 + x, "shape": 6 if wide else 1, "type": kind, "subtype": 34 if ch in "mM" else 0,
                      "seen": 0 if (x, y) in shot.get("hidden", ()) else 5 if kind != 1 or ch in "mM" else 1, "left": shot.get("left", {}).get((x, y), [])})
        at[x, y] = len(rooms)
        if wide:
            at[x + 1, y] = len(rooms)
    plain = {c: i for c, i in at.items() if rooms[i - 1]["type"] not in (7, 8)}
    links = {tuple(sorted((i, plain[n]))) for (x, y), i in plain.items() for n in ((x + 1, y), (x, y + 1)) if plain.get(n, i) != i}
    if len(links) != len(set(plain.values())) - 1:
        raise SystemExit(f"{shot['floor']}: the floor has a loop or a gap")
    here = next(c for c, ch in grid.items() if ch == "@")
    path = shot.get("path", [here])
    if path[-1] != here or set(path) != {c for c, ch in grid.items() if ch.isupper() or ch == "@"}:
        raise SystemExit(f"{shot['floor']}: the path doesn't match the visited rooms")
    if any(abs(a[0] - b[0]) + abs(a[1] - b[1]) != 1 for a, b in zip(path, path[1:])):
        raise SystemExit(f"{shot['floor']}: the path jumps")
    return rooms, [at[c] for c in path]


def spec(shot, data, words):
    s = {k: v for k, v in shot.items() if k not in ("map", "top", "here", "hidden", "left", "page")}
    s["rooms"], s["path"] = floor(shot)
    if "reveals" in s.get("event", {}):
        s["event"] = {**s["event"], "reveals": [y * 13 + x for x, y in s["event"]["reveals"]]}
    held = s.get("event", {})  # the banner's words, which the app hands the mod
    key = data["trinkets"].get(str(held.get("trinket"))) or data["items"].get(str(held.get("item")), {"name": "THE_D6"})["name"]
    return json.dumps({**s, "data": data, "words": {k: words[k] for k in (f"{key}_NAME", f"{key}_DESCRIPTION")}})


def renderer(tmp):
    """The app's own Render, with one more option: ink=<pencil strokes>, drawn through the same touches as strokes=mock."""
    source = (ROOT / "app/dev/Render.java").read_text()
    hook = '            if ("eraser".equals(opt.get("tool")))'
    if source.count(hook) != 1:
        raise SystemExit("Render.java has changed: ink= can't be added")
    source = source.replace(hook, """            if (opt.containsKey("ink")) for (String line : opt.get("ink").split(";")) {
                String[] at = line.split(" ");
                float[][] pts = new float[at.length][];
                for (int i = 0; i < at.length; i++) { String[] c = at[i].split(","); pts[i] = new float[]{Float.parseFloat(c[0]), Float.parseFloat(c[1])}; }
                stroke(ink, pts);
            }
""" + hook)
    (tmp / "Render.java").write_text(source)
    sources = [*(ROOT / "app/src/main/java").rglob("core/*.java"), ROOT / "app/dev/DesktopPainter.java", tmp / "Render.java"]
    subprocess.run(["javac", "-d", str(tmp / "classes"), *map(str, sources)], check=True)


def page(art_repo, tmp, state, args):
    png = tmp / "page.png"
    args = [f"progress={tmp / 'progress.json'}" if a == "marks" else a for a in args]
    subprocess.run(["java", "-cp", str(tmp / "classes"), "Render", str(art_repo / "art"), str(state), str(png), *args], check=True)
    return Image.open(png).convert("RGB")


def framed(shot):
    """The bottom screen in a rounded frame like the handheld's, clear outside it."""
    k, edge = 4, 26  # drawn at 4x for smooth corners
    w, h = shot.width + 2 * edge, shot.height + 2 * edge
    big = Image.new("RGBA", (w * k, h * k), (0, 0, 0, 0))
    ImageDraw.Draw(big).rounded_rectangle((0, 0, w * k - 1, h * k - 1), 46 * k, fill=(20, 19, 23, 255), outline=(85, 83, 92, 255), width=3 * k)
    im = big.resize((w, h), Image.LANCZOS)
    hole = Image.new("L", (shot.width * k, shot.height * k), 0)
    ImageDraw.Draw(hole).rounded_rectangle((0, 0, shot.width * k - 1, shot.height * k - 1), 22 * k, fill=255)
    im.paste(shot, (edge, edge), hole.resize(shot.size, Image.LANCZOS))
    return im


def handheld(above, below):
    im = Image.open(ROOT / "tools/readme_handheld.png").convert("RGBA")
    for shot, (x, y, w, h) in ((above, TOP), (below, BOTTOM)):
        im.paste(shot.resize((w, h), Image.LANCZOS), (x, y))
    return im


def title_screen(art_repo):
    """The game's title screen: its 480 points wide art (pieces and places from titlemenu.anm2), the middle 426.67 showing."""
    menu = art_repo / "extraction/gfx/ui/main menu"
    sheet, logo = (Image.open(menu / f).convert("RGBA") for f in ("titlemenu.png", "logo.png"))
    im = sheet.crop((0, 0, 480, 272))
    im.alpha_composite(sheet.crop((0, 384, 156, 540)), (153, 86))   # the drawing and "Press start"
    im.alpha_composite(logo.crop((0, 160, 480, 320)))                 # the logo's shadow, then the logo
    im.alpha_composite(logo.crop((0, 0, 480, 160)))
    return im.resize((3840, 2176), Image.NEAREST).crop((0, 8, 3840, 2168)).convert("RGB")


def main():
    art_repo, out = Path(sys.argv[1]).resolve(), Path(sys.argv[2])
    out.mkdir(parents=True, exist_ok=True)
    data, words = names(art_repo), json.loads((art_repo / "art/strings/en.json").read_text())
    with tempfile.TemporaryDirectory() as folder:
        tmp = Path(folder)
        renderer(tmp)
        # the stand-in game has no save to read, so Next goal's marks are made up here
        (tmp / "progress.json").write_text(json.dumps({"character": 0, "marks": dict.fromkeys(MARKS.split(), 0), "achievements": "0" * 641}))
        for name, shot in SHOTS.items():
            (tmp / "spec.json").write_text(spec(shot, data, words))
            subprocess.run(["lua5.3", "tools/readme_moment.lua", str(tmp / "spec.json"), str(tmp / "state.json"), str(tmp / "calls.json")], cwd=ROOT, check=True, timeout=120)
            below = page(art_repo, tmp, tmp / "state.json", shot["page"])
            picture = handheld(readme_room.top_screen(art_repo, tmp / "calls.json"), below) if name == "run" else framed(below)
            picture.save(out / f"schoolbag-{name}.png")
        between = page(art_repo, tmp, "-", ["-", "-", "welcome=between", "pic=dr38", "seed=1", "t=1000"])
        handheld(title_screen(art_repo), between).save(out / "schoolbag-hero.png")


if __name__ == "__main__":
    main()
