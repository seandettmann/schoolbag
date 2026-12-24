#!/usr/bin/env python3
"""Writes tests/boss_art_bounds.lua: where the opaque pixels of every picture the
boss bars and hearts draw lie, relative to the point it is rendered at, for
tests/check_boss_layout.lua. Numbers only, no art. Rerun after an EBB update.

    python3 tools/measure_boss_art.py ../schoolbag-art   (needs Pillow and the art)
"""
import glob
import os
import sys
import xml.etree.ElementTree as ET
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
RES = os.path.join(ROOT, "mod/schoolbag/resources")
EBB = os.path.join(RES, "gfx/ui/schoolbag_ebb")
GAME = os.path.join(sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "../schoolbag-art"), "extraction/gfx/ui")


def anims(path):
    r = ET.parse(path).getroot()
    sheets = {s.get("Id"): s.get("Path") for s in r.iter("Spritesheet")}
    layers = {l.get("Id"): l.get("SpritesheetId") for l in r.find("Content").iter("Layer")}
    out = {}
    for a in r.iter("Animation"):
        out[a.get("Name")] = [(sheets[layers[l.get("LayerId")]], f) for l in a.iter("LayerAnimation")
                              if l.get("Visible") == "true" for f in l.findall("Frame") if f.get("Visible") == "true"]
    return out


images = {}


def image(path):
    if path not in images:
        images[path] = Image.open(path).convert("RGBA").getchannel("A")
    return images[path]


def bounds(frames, sheet, folder):
    box = None
    for own, f in frames:
        g = lambda k: float(f.get(k))
        file = sheet or os.path.join(folder, own.replace("\\", "/"))
        if not os.path.exists(file):
            continue
        x, y = int(g("XCrop")), int(g("YCrop"))
        seen = image(file).crop((x, y, x + int(g("Width")), y + int(g("Height")))).getbbox()
        if not seen:
            continue
        sx, sy = g("XScale") / 100, g("YScale") / 100
        q = (g("XPosition") + (seen[0] - g("XPivot")) * sx, g("YPosition") + (seen[1] - g("YPivot")) * sy,
             g("XPosition") + (seen[2] - g("XPivot")) * sx, g("YPosition") + (seen[3] - g("YPivot")) * sy)
        box = q if box is None else (min(box[0], q[0]), min(box[1], q[1]), max(box[2], q[2]), max(box[3], q[3]))
    return box


table = {}


def add(anm2_path, anm2_name, sheet_path=None, sheet_name="", only=None):
    for name, frames in anims(anm2_path).items():
        if only and name not in only:
            continue
        box = bounds(frames, sheet_path, os.path.dirname(anm2_path))
        table["%s|%s|%s" % (anm2_name, sheet_name, name)] = box or ()


def game_name(path):  # as the mod names it: "gfx/..."
    return os.path.relpath(path, RES).replace(os.sep, "/")


icons = [p for p in glob.glob(EBB + "/bosshp_icons/**/*.png", recursive=True) if "statuseffect" not in p]
for anm2 in glob.glob(EBB + "/bosshp_icons/**/*.anm2", recursive=True):
    n = os.path.basename(anm2)
    if "statuseffect" in n:
        add(anm2, game_name(anm2), os.path.join(os.path.dirname(anm2), "statuseffect_icons.png"))
        continue
    for p in icons:
        base = os.path.basename(p)
        if "dogma" in n and "dogma" not in base:
            continue
        if "64px" in n and not base.startswith(("mega_satan", "ultra_famine", "ultra_pest", "ultra_war", "ultra_death")):
            continue
        add(anm2, game_name(anm2), p, game_name(p))
# each bar animation with the sheets the boss styles put on it (its own for overlays)
BARS = EBB + "/bosshp_bars/"
for anm2 in glob.glob(BARS + "**/*.anm2", recursive=True):
    add(anm2, game_name(anm2))
for p in glob.glob(BARS + "bosses/bossbar_*.png") + [BARS + "custom_bosshp_default.png"]:
    if "overlay" in p or "vertical" in p:
        continue
    anm2 = BARS + "custom_bosshp.anm2"
    for special in ("delirium", "colostomia"):
        if special in os.path.basename(p):
            anm2 = BARS + "bosses/%s_bosshp.anm2" % special
    add(anm2, game_name(anm2), p, game_name(p))
for anm2, p in (("bosses/dogma_bosshp.anm2", "bosses/dogma_bar.png"), ("default_overlay.anm2", "bosses/bossbar_overlay_mother.png")):
    add(BARS + anm2, game_name(BARS + anm2), BARS + p, game_name(BARS + p))
skulls = {"": "ui_bosshealthbar.png", "_mini": "ui_bosshealthbar_mini.png", "_stone": "ui_bosshealthbar_stone.png"}
for suffix, sheet in skulls.items():
    anm2 = os.path.join(RES, "gfx/ui/schoolbag_ebb_skull%s.anm2" % suffix)
    add(anm2, game_name(anm2), os.path.join(GAME, sheet), "gfx/ui/" + sheet)
add(os.path.join(RES, "gfx/ui/schoolbag_bossbar.anm2"), "gfx/ui/schoolbag_bossbar.anm2",
    os.path.join(GAME, "ui_bosshealthbar.png"))
add(os.path.join(GAME, "ui_hearts.anm2"), "gfx/ui/ui_hearts.anm2")

with open(os.path.join(ROOT, "tests/boss_art_bounds.lua"), "w") as out:
    out.write("-- Written by tools/measure_boss_art.py. Do not edit; rerun the script.\n")
    out.write("-- [\"anm2|replaced sheet|animation\"] = opaque box { x0, y0, x1, y1 } from the render point\n")
    out.write("return {\n")
    for k in sorted(table):
        out.write('["%s"]={%s},\n' % (k, ",".join("%g" % v for v in table[k])))
    out.write("}\n")
print(len(table), "boxes")
