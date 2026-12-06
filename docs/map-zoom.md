# Map follow zoom on Select (spec for T38)

Designed Dec 6 2026 by schoolbag-architect, from Sean's decision D8: Select (the game's Map button) keeps switching to the Map tab from another tab; while already on the Map tab it cycles between the **full** view (today's: the whole floor fitted to the sheet) and a **follow** view (a fixed bigger zoom centred on the current room). Based on main at 4817854. No mod or protocol change.

## 1. Decisions
- **State:** `Ui.mapFollow` (default false = full) and `Ui.followRoom` (grid index of the last on-map room the player stood in, -1 none). Both reset on a new run (the `newRun` branch in `HudView.apply`). They persist across rooms, floors, tab switches, overlays, the death page and Curse of the Lost floors. A silence over 5 s (GRACE) already counts as a new run.
- **Follow zoom:** a fixed `FOLLOW_ZOOM = MAP_ZOOM` = 14 (`ms`). Centred on the middle of the current room's whole box; each axis clamped to the floor's edges; an axis whose floor already fits is centred as full view centres it. Current room off the map (devil, angel, crawlspace, Black Market): stay on `followRoom`.
- **Why 14** (slot in a 1x1 room / pickup mark / item pictures at whole 1x / badge): ms 6 (today, big floor): 15 / 1x / 0% / 12; ms 10: 25 / 2x / 22% / 20; ms 12: 30 / 3x / 70% / 24; **ms 14: 35 / 4x / 94% / 28**. The sheet area holds 6.96 x 5.6 cells at 14 (6.96 x 7.5 for Jacob & Esau): about 2 rooms each way around the current one.
- **Clipping:** `Painter.clip` exists in both painters. In follow mode clip the rooms to the map area full view already fits into: page x 85 to 865, y 52 to 604 (Jacob & Esau y 52 to 787). Full mode has no clip (stays pixel-identical).
- **Small floors:** follow equals full when the floor's box is at most 6 columns by 5 rows (7 rows for Jacob & Esau). Select then does not flip the mode (Q2 default).
- **No mark thresholds** (option a was not chosen); full view's marks stay as they are.

## 2. Spec
**`core/Ui.java`:** `public boolean mapFollow = false; public int followRoom = -1;` and `public void mapButton(Json.J s)`: `onMap = "map".equals(tab) && !bgOverlay && !"testcard".equals(settings)`; `roomsShow = !TabMap.dead(s) && !map.hidden && map.rooms.size() > 0`; if `onMap && roomsShow && TabMap.followDiffers(s)` flip `mapFollow`; then always `tab = "map"`.

**`HudView.apply`:** replace the `ui.tab = "map";` at the Select branch (~line 171) with `ui.mapButton(s);`; in the `newRun` branch add `ui.mapFollow = false; ui.followRoom = -1;`. No new debouncing: each `mapAt` value causes at most one flip; the first state after connecting never flips (existing `lastMapAt >= 0 && wasInRun` guard).

**`core/TabMap.java`:**
- `AX0 = MAP_CX - MAP_W/2` (85), `AX1 = MAP_CX + MAP_W/2` (865); `ay0 = cy - areaH/2`, `ay1 = cy + areaH/2` (cy and areaH as `rooms()` chooses for twins).
- `static float[] layout(int cols, int rows, boolean twins, boolean follow, float[] centre)` returns `{ms, ox, oy}`. Full: today's loop and floors, moved here unchanged. Follow: `ms = max(FOLLOW_ZOOM, full ms)`, `mapW = (cols*8+1)*ms`, `mapH = (rows*7+1)*ms`; x: if `mapW <= MAP_W` then `ox = floor(MAP_CX - mapW/2)` else `ox = floor(clamp(MAP_CX - (centre[0]*8 + 0.5)*ms, AX1 - mapW, AX0))`; y the same with centreY, areaH, ay0, ay1 and `*7`. `centre == null` means the floor box's middle `{cols/2f, rows/2f}`. `centre` is in cells from the floor box's top-left, as drawn (already mirrored): `cx = x' + sw/2f`, `cy = y + sh/2f`, `x' = mirrored ? cols - x - sw : x`.
- `static Json.J roomOf(List<Json.J> rooms, int width, int cell)`: the room whose CELLS (from `origin()`) cover `cell`, or null (same test as `isCurrent`).
- `static void trackRoom(Ui ui, Json.J s)`: if `map.current >= 0` and `roomOf` finds it, set `ui.followRoom = current`; call every live frame in `Hud.frame` next to `TabMap.trackPocket`.
- `static boolean followDiffers(Json.J s)`: compare `layout(..., false, null)` with `layout(..., true, centre)`.
- `rooms()`: find the followed room (`roomOf(current)`, else `roomOf(ui.followRoom)`, else null) and its centre; take ms, ox, oy from `layout`; when `ui.mapFollow`, `p.save(); p.clip(AX0, ay0, MAP_W, areaH);` before the room loop and `p.restore()` after the loop (not inside: the loop uses `continue`). If Q3 is yes, add `h.ui().hit(Hud.MX + AX0, Hud.MY + ay0, MAP_W, areaH, () -> toggle)` guarded by `followDiffers`. Everything else (art, mirroring, unvisited looks, icons, MapMarks.draw, badge) unchanged. View snaps on a room change, no animation.

**`app/dev/Render.java`:** `mapzoom=follow|full`, `current=<n>` (-1 = off the map), `followroom=<n>`. **`tools/mock_server.py`:** send `"input": {"mapAt": Handler.map_at}` in every state; `GET /press/map` sets `map_at = int(time.time()*60)`; `GET /current/<n>` overrides `map.current`. **`app/dev/MapZoomCheck.java`** (new, package core, no art), run in `.github/workflows/app.yml` like GammaCheck. **CHANGELOG** `#### Added`: "Pressing Select with the Map open zooms in on the room you're in; press it again to see the whole floor." (plus "Tapping the map does the same." if Q3 is yes). Optional note on `input.mapAt` in docs/protocol.md.

## 3. Acceptance
**MapZoomCheck:** (1) full layout equals today's formula for cols and rows 1 to 13, both areas. (2) Wide floor 13x5 (`leftovers_big`), follow, normal area: current at column 6: `ox=-260, oy=76`, current room rect (412, 468, 126, 112) centred on x=475; column 0: `ox=85`; column 12: `ox=-605`; 16 of 21 rooms at least partly visible, 9 whole; Jacob & Esau area `oy=167`. (3) Tall floor 5x13, normal: `ox=188`; row 0 `oy=52`; row 6 `oy=-316`; row 12 `oy=-684`; Jacob & Esau row 6 `oy=-225`, row 12 `oy=-501`. (4) Mirrored: the floor's top-left room is drawn at the right, following it gives `ox=-605`. (5) Small floors (6x5 normal, 6x7 Jacob & Esau): follow equals full, `followDiffers` false. (6) `centre == null` gives the floor box's middle. (7) `Ui.mapButton`: from Items the tab becomes map and `mapFollow` is unchanged; on Map with a big floor it flips and flips back; no flip with `bgOverlay`, the test card page, death, a hidden map, empty rooms or a small floor. (8) `trackRoom` keeps `followRoom` when `current=-1`.

**Render** (`leftovers_big`): without `mapzoom` byte-identical to before; `mapzoom=follow`: current room's fill centred at page x=475, nothing of the map outside page x 85..865 / y 52..604, strip below pixel-identical; `mapzoom=follow current=65 mirrored=1`: the floor's right edge sits at the clip; `current=-1 followroom=67`: centred on (2,5); `shift=8,8`: the cut moves with the paper; `leftovers_twins mapzoom=follow`: identical to full.

**Thor:** on Items, Select opens the Map in whichever mode was last used; on the Map, Select gives the close-up, again the whole floor; `/watch` "map button at frame" goes up once per press; in a devil room or crawlspace the close-up stays on the room you came from; a new run starts in full view.

## 4. Tickets
T38a (builder, high): TabMap layout, roomOf, trackRoom, followDiffers, rooms(), the Hud.frame call, Ui fields, Render options, MapZoomCheck and workflow line. T38b (builder, medium): `Ui.mapButton`, the HudView lines, the tap if approved, mock_server changes, CHANGELOG bullet. T38c (verifier): the Render list and Thor steps. Push T38a and T38b in one push.

## 5. Questions and risks (Sean's answers, Dec 6: see the tickets file)
Q1 zoom 14 or 12 (recommended 14). Q2 Select on a floor where both views look the same: ignore the press (recommended; no on-screen cue) or switch anyway with a small magnifier mark. Q3 tapping the map also toggles (recommended yes; a tap takes the controller from the game like tapping a tab). Reset on a new run only (not per floor). A room just past the cut can leave a sliver of outline, accepted (the game's minimap does the same). T37 changed the same function (`rooms()`): fetch first.
Housekeeping: the `big_map` docstring in `tools/mock_server.py` says zoom 6; that floor now fits at 7.
