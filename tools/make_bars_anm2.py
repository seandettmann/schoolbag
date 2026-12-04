"""Writes the mod's animation files for the top-screen corners of Jacob & Esau:
mod/schoolbag/resources/gfx/ui/schoolbag_bar.anm2, schoolbag_bar_small.anm2 and
schoolbag_item.anm2.

Each one of ours points at an image of the game's own, loaded from the player's
copy of the game, so the mod ships no art.

The bar files (the game's gfx/ui/ui_chargebar.png, 16 x 32 a cell, and the small
one, ui_chargebar_small.png, 16 x 16 a cell) have what the game's own animation
files have, drawn with the top-middle of the cell at the position given:
  "Empty"        the empty bar
  "Fill<k>"      the filled bar with its top k rows left off (k from 0), so the
                 mod fills it by choosing k, with no clipping at draw time
  "Overlay<n>"   the notches for an item of n charges
The item file draws a collectible's 32 x 32 picture from its top-left corner;
the mod swaps in the item's own image (ReplaceSpritesheet) before drawing.
"""
import os
OUT = os.path.join(os.path.dirname(__file__), '..', 'mod', 'schoolbag', 'resources', 'gfx', 'ui')
# the notch overlays' cells in the sheet, as the game's own animation file has them (x, row)
OVERLAYS = {12: (32, 0), 6: (48, 0), 4: (0, 1), 3: (16, 1), 2: (32, 1), 1: (48, 1), 5: (64, 0), 8: (64, 1)}

ROOT = ('<RootAnimation><Frame XPosition="0" YPosition="0" XScale="100" YScale="100" Delay="1" Visible="true" '
        'RedTint="255" GreenTint="255" BlueTint="255" AlphaTint="255" RedOffset="0" GreenOffset="0" '
        'BlueOffset="0" Rotation="0" Interpolated="false"/></RootAnimation>')


def animation(name, pivot, y, crop, size):
    frame = ('<Frame XPosition="0" YPosition="%d" XPivot="%d" YPivot="%d" XCrop="%d" YCrop="%d" Width="%d" Height="%d" '
             'XScale="100" YScale="100" Delay="1" Visible="true" RedTint="255" GreenTint="255" BlueTint="255" '
             'AlphaTint="255" RedOffset="0" GreenOffset="0" BlueOffset="0" Rotation="0" Interpolated="false"/>'
             % (y, pivot[0], pivot[1], crop[0], crop[1], size[0], size[1]))
    return ('<Animation Name="%s" FrameNum="1" Loop="false">%s<LayerAnimations>'
            '<LayerAnimation LayerId="0" Visible="true">%s</LayerAnimation></LayerAnimations>'
            '<NullAnimations/><Triggers/></Animation>' % (name, ROOT, frame))


def write(name, sheet, anims, default):
    xml = ('<AnimatedActor>\n'
           '<Info CreatedBy="Schoolbag" CreatedOn="01.12.2026 00:00:00" Version="1" Fps="30"/>\n'
           '<Content><Spritesheets><Spritesheet Path="%s" Id="0"/></Spritesheets>'
           '<Layers><Layer Name="Main" Id="0" SpritesheetId="0"/></Layers>'
           '<Nulls/><Events/></Content>\n'
           '<Animations DefaultAnimation="%s">\n%s\n</Animations>\n</AnimatedActor>\n'
           % (sheet, default, '\n'.join(anims)))
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, name)
    open(path, 'w').write(xml)
    print(path, len(xml))


def bar(name, sheet, h):
    anims = [animation('Empty', (8, 0), 0, (0, 0), (16, h))]
    for k in range(h):
        anims.append(animation('Fill%d' % k, (8, 0), k, (16, k), (16, h - k)))
    for n, (x, row) in sorted(OVERLAYS.items()):
        anims.append(animation('Overlay%d' % n, (8, 0), 0, (x, row * h), (16, h)))
    write(name, sheet, anims, 'Empty')


bar('schoolbag_bar.anm2', 'ui_chargebar.png', 32)
bar('schoolbag_bar_small.anm2', 'ui_chargebar_small.png', 16)
# the sheet here only has to exist; the mod replaces it with the item's own
write('schoolbag_item.anm2', '../items/collectibles/collectibles_001_thesadonion.png',
      [animation('Item', (0, 0), 0, (0, 0), (32, 32))], 'Item')
