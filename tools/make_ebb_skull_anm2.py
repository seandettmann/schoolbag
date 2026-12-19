"""Writes the three skull icon animation files under mod/schoolbag/resources/gfx/ui/.

Enhanced Boss Bars (vendor/ebb) ships three icons that hold the game's own
pixels (the generic boss skull, the miniboss skull and Great Gideon's stone
skull); those PNGs are left out of the mod. These files take their place: each
crops the skull out of the game's own boss bar sheet (gfx/ui/ui_bosshealthbar.png,
_mini.png, _stone.png, loaded from the player's copy of the game), the way
schoolbag_bossbar.anm2 does for the bar. Numbers only; no pixels.

The crop boxes were measured on the game's sheets (150x64 with the skull in the
lower 32 rows, 64x32 for the stone one). Each skull is centred in a 32 px icon
frame (pivot at the middle of the crop), 1:1, like EBB's bosshp_icon_32px.anm2.
EBB's setIcon is redirected to these in main.lua (the bossBars block); the
animation is called "idle" because EBB sets its frame by that name.
"""
import os
OUT = os.path.join(os.path.dirname(__file__), '..', 'mod', 'schoolbag', 'resources', 'gfx', 'ui')

# file name -> (game sheet, x, y, width, height of the skull in the sheet)
ICONS = {
    'schoolbag_ebb_skull.anm2':       ('ui_bosshealthbar.png',       3, 37, 19, 20),
    'schoolbag_ebb_skull_mini.anm2':  ('ui_bosshealthbar_mini.png',  5, 40, 17, 17),
    'schoolbag_ebb_skull_stone.anm2': ('ui_bosshealthbar_stone.png', 4,  5, 20, 20),
}

def write(name, sheet, x, y, w, h):
    frame = ('<Frame XPosition="0" YPosition="0" XPivot="%d" YPivot="%d" XCrop="%d" YCrop="%d" Width="%d" Height="%d" '
             'XScale="100" YScale="100" Delay="100" Visible="true" RedTint="255" GreenTint="255" BlueTint="255" AlphaTint="255" '
             'RedOffset="0" GreenOffset="0" BlueOffset="0" Rotation="0" Interpolated="false"/>' % (w // 2, h // 2, x, y, w, h))
    root = ('<RootAnimation><Frame XPosition="0" YPosition="0" XScale="100" YScale="100" Delay="100" Visible="true" '
            'RedTint="255" GreenTint="255" BlueTint="255" AlphaTint="255" RedOffset="0" GreenOffset="0" BlueOffset="0" '
            'Rotation="0" Interpolated="false"/></RootAnimation>')
    xml = ('<AnimatedActor>\n'
           '<Info CreatedBy="Schoolbag" CreatedOn="19.12.2026 00:00:00" Version="1" Fps="30"/>\n'
           '<Content><Spritesheets><Spritesheet Path="%s" Id="0"/></Spritesheets>'
           '<Layers><Layer Name="icon" Id="0" SpritesheetId="0"/></Layers><Nulls/><Events/></Content>\n'
           '<Animations DefaultAnimation="idle">\n'
           '<Animation Name="idle" FrameNum="100" Loop="false">%s<LayerAnimations>'
           '<LayerAnimation LayerId="0" Visible="true">%s</LayerAnimation></LayerAnimations>'
           '<NullAnimations/><Triggers/></Animation>\n'
           '</Animations>\n</AnimatedActor>\n' % (sheet, root, frame))
    path = os.path.join(OUT, name)
    os.makedirs(OUT, exist_ok=True)
    open(path, 'w').write(xml)
    print(path, len(xml))

for name, args in ICONS.items():
    write(name, *args)
