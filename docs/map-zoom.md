# Map follow and whole-floor views (T38, T52, rewritten by T68)

History: T38 (Dec 6, schoolbag-architect, Sean's D8) added a follow view on Select, default off; T52 removed the clamp; **T68 (Dec 11, Sean) replaced the rules below**: follow is the default and the player's room is always centred. No mod or protocol change.

## 1. Rules (current)
- **State:** `Ui.mapFollow` (default **true**) and `Ui.followRoom` (grid index of the last on-map room the player stood in, -1 none). Both reset on a new run (the `newRun` branch in `HudView.apply`: follow on, followRoom -1). They persist across rooms, floors, tab switches, the death page and Curse of the Lost floors. A silence over 10 s (GRACE) already counts as a new run.
- **Follow view:** fixed zoom `FOLLOW_ZOOM` = `MAP_ZOOM` = 14 (`ms`), whatever the floor's size. The current room's whole box (as drawn, so mirrored when the floor is) sits at the exact centre of the map area on both axes, (`MAP_CX`, `MAP_CY`) = (620, 540); Jacob & Esau use `TWIN_CY` for the vertical centre. Nothing is clamped or centred as the floor: empty paper shows past the floor's edge. Rooms are clipped to the map area (`MAP_CX/CY/W/H` = 620, 540, 830, 740, x 205 to 1035; Jacob & Esau `TWIN_H`). The view snaps on a room change, no animation.
- **Whole floor:** the largest whole zoom (14 down to 3) at which the whole floor fits the map area, centred in it; no clip. Floors up to 6 x 5 cells fit at 14; a 13-wide floor fits at 7 (zoom 8 is 840 wide, wider than the 830 area and the parchment's torn edges).
- **Select (`Ui.mapButton`):** on another tab it makes the Map the tab in the view last used (T67's `Ui.selectTab` pops the tab icon); on the Map tab it **always** toggles follow and whole floor, also on a floor where both look alike (predictable). No toggle over a Settings page, with the death page, a hidden map or no rooms.
- **Off-map rooms** (devil, angel, crawlspace, Black Market; `map.current` -1 or not on the map): follow stays on `followRoom`, kept by `TabMap.trackRoom` every live frame. With no room known yet, follow centres on the middle of the floor's box.
- Marks, art, mirroring and unvisited looks are unchanged; marks follow `ms`.

## 2. Code
`TabMap.layout(cols, rows, twins, follow, centre)` returns `{ms, ox, oy}`; follow: `ox = floor(MAP_CX - (cx*8 + 0.5)*14)`, `oy = floor(cy - (cy'*7 + 0.5)*14)`, with `centre` in cells from the floor box's top-left (null: the box's middle). `TabMap.whole` is the fitting zoom. `roomOf`, `centreOf`, `trackRoom` as before. `rooms()` clips with `p.save(); p.clip(...)` in follow only. `followDiffers` is gone.

## 3. Checks
`app/dev/MapZoomCheck` (run in the App workflow): follow is the default; zoom 14 and the room's middle exactly at the area's centre on 1x1, 3x3, 6x5, 13x5, 5x13, 13x13 floors, both areas, at the edges and middle; mirrored; whole-floor zoom is the largest that fits for 1..13 columns and rows (and equals the pre-follow layout); Select toggles (also on a one-room floor) and not with Settings, death, hidden map or no rooms; `trackRoom` keeps the last room. `Render` takes `mapzoom=full` (default is follow), `current=<n>` (-1 off the map), `followroom=<n>`.

## 4. Whole-floor zoom by floor size (normal area, T60 constants)
1x1 to 7x7: 14; 9x9: 11; 13x5, 13x7, 13x9, 13x13: 7; 5x13: 8.
