# Settings > Backgrounds (design, Dec 5 2026)

Architect spec plus Sean's decisions. App 0.4.4 (released Dec 5 2026): bullets went under `## 0.4.4`, no version bump. Art repo: `schoolbag-art` (private; never put game art here).

## Sean's decisions (Dec 5)
- Base colour, three choices: **Pale** (today's wall, default), **Brown** = flat `0xFF1D1410`, **Basement** = flat `0xFF3F231D` (mean of `floor_basement`, luma 42.6). Both browns are flat, no texture.
- **Floor looks** (toggle, off by default): the 24 dark per-floor looks from 0.4.0 plus the Basement tile, always the original dark art, whatever base is picked.
- **Room looks** (toggle, on by default): the 12 special-room looks.
- **Wall doodles**: cycle Off / Title / Empty / Scatter (three candidates to compare on the Thor; trimmed later). Drawn on every base and over room/floor art.
- **Map / Items / Room doodles**: three independent toggles (on by default). Off hides the whole table: pencil sketches and `sc_` scribbles; tab scraps' own scribbles stay.
- **Floor looks make everything dark**: `dark = base != pale || floorLooks`. Text style depends only on that, never on the room.
- **In-run access**: long-press the floor name during a run opens the Backgrounds page over the run; changes show live behind it. Menu route (Settings > Backgrounds) also works.
- **Floor looks on, Room looks off (Dec 5, 2)**: a special room (shop, devil, angel) shows the current floor's plain floor look, never its own art; the room's backdrop id is not read as the floor's when it is a room-look id.
- **Overlay taps (Dec 5, 2)**: while the in-run Backgrounds sheet is up, taps outside its box are swallowed, not passed to the run.
- **Long press (Dec 5, 2)**: fires when the 600 ms hold elapses with the finger still down (not on lift), only on the floor name or Greed target; a tap, a swipe, a move past the slop or a second finger never fires it, and the lift after it fired does nothing.
- Defaults reproduce the 0.4.4 look exactly (pale, floor looks off, room looks on, wall doodles off, tab doodles on).

## (a) Model
`Ui`: replace `roomBackdrops` with
```java
public String bgBase = "pale";          // "pale" | "brown" | "basement"
public boolean floorLooks = false, roomLooks = true;
public String wallDoodles = "off";      // "off" or a Backdrops.WALL_DOODLES name
public boolean mapDoodles = true, itemsDoodles = true, roomDoodles = true;
public boolean doodles(String tab)      // map/items/room -> flag; anything else true
public String backgroundsKey()          // all 7 values joined with ","
```
`MainActivity` prefs: `bgBase` (unknown -> pale), `bgFloorLooks` (false), `bgRoomLooks` (default = old `roomBackdrops`, else true), `bgWallDoodles` ("off"), `bgMapDoodles`/`bgItemsDoodles`/`bgRoomDoodles` (true). `settingsChanged()` writes all seven and removes `roomBackdrops`. `HudView.settingsKey()` = `hideHud,language,ui.backgroundsKey()`; keep a `bgKey` field and snap (no fade) whenever it changes.

## (b) Backdrops
- Constants `PALE/BROWN/BASEMENT`, `FLOOR_LOOKS` (24 from v0.4.0 + "basement"), `WALL_DOODLES = {"title","empty","scatter"}`.
- `ground(ui)`: `ui.bgBase`, except pale with floor looks on returns BROWN. `dark(ui) = !PALE.equals(ground(ui))`. `fill(ground)`: `WALL_MEAN`, `BROWN` or `BROWN_BASEMENT`.
- Restore from tag `v0.4.0` `Backdrops.java`: `ROWS`, `lookOfBackdrop`, `lookOfStage`, `floorLook` (read with `gh api "repos/seandettmann/schoolbag/contents/<path>?ref=v0.4.0" -q .content | base64 -d`). Basement entry becomes `"basement"`; `floorLook` ends `if (DEFAULT.equals(f)) f = "basement"`.
- `look(s, ui)` after today's guards (only `ui.outdated` remains of the setting guard):
```
t = lookOfType(type)
if (ui.roomLooks && !DEFAULT.equals(t) && !"curse".equals(t)) return t;
f = ui.floorLooks ? floorLook(s) : DEFAULT;
if (ui.roomLooks && "curse".equals(t)) return DEFAULT.equals(f) ? "curse" : f + "/curse";
return f;
```
- `key(s, ui)` = `ground + ":" + (s == null ? DEFAULT : look(s, ui)) + ("off".equals(wallDoodles) ? "" : "+" + wallDoodles)`: the cache and fade key.
- `draw(p, key, x, y, w, h)`: parse key; fill `fill(ground)`. Pale ground: today's body unchanged. Dark ground: strip `/curse`; region `floor_basement` for "basement", else `bdd_<look>`; DEFAULT/curse/missing region = flat fill; `COVER` (planetarium) = cover sprite, else tile at 3x; cursed adds `Style.CURSE_WASH_DARK`. Then the doodle `wd_<d>` if present: pale `p.sprite(r, x, y, 4, Style.WALL_DOODLE_PALE)`; dark `p.spritePartAdd(r, 0, 0, w, h, x, y, 4, Style.WALL_DOODLE_DARK, Style.DOODLE_LIGHT_ADD)`. Same origin and 4x as `bd_wall`.
- Callers: `Hud.frame` uses `Backdrops.key(live ? s : null, ui)`; `HudView.drawFloor` uses `key(live() ? state : null, ui)`, snap on `bgKey` change, cache keeps only current and under; `HudView.onDraw` clears with `Backdrops.fill(Backdrops.ground(ui))`. Cross-fade unchanged.

## (c) Text legibility
Add to `Style`: `BROWN 0xFF1D1410`, `BROWN_BASEMENT 0xFF3F231D`, `HUD_DIM 0xFFBDB0A2`, `GREED_GOLD_DARK 0xFFF2C94C`, `PLUS_DARK 0xFF63D64A`, `MINUS_DARK 0xFFFF6A60` (0.4.0's F0504A fails 4.5 on the Basement brown), `CURSE_WASH_DARK 0x59180010`, `DOODLE_LIGHT_ADD 0x95938E` (INK_1 + this = WALL rgb), `WALL_DOODLE_PALE 0.13f`, `WALL_DOODLE_DARK 0.12f`, and `Ground {dark, main, line, greed, plus, minus}` with `ON_PALE = (false, INK_1, INK_2, GREED_GOLD, PLUS, MINUS)`, `ON_DARK = (true, HUD_TEXT, HUD_DIM, GREED_GOLD_DARK, PLUS_DARK, MINUS_DARK)`, `onGround(boolean)`.
`Hud` gets `final Style.Ground g = Style.onGround(Backdrops.dark(ui))`. Change exactly these sites (line numbers as of 17dcb1d; find by context): 574 lives "xN" -> `g.main`; 692 Greed text -> `g.greed`; 737 and 740 `flexRight` text/number defaults -> `g.line`; 826 twin pocket name -> `g.main`; 866, 873 twin stats -> `g.main`; 886 twin delta -> `g.plus/g.minus`; 966 stats -> `g.main`; 979 delta -> `g.plus/g.minus`. No change in TabMap/TabItems/TabRoom/ChallengeInfo/Pages, nor Hud 129, 324-332, 500, 922, 1022 (text on paper, scraps, dark boxes). `Hud.outlined` already outlines colours with rgb sum > 384: every ON_DARK is over it (PLUS_DARK 387), every ON_PALE under it.

## (d) Doodles
`Hud.sketches(String tab, Object[][] table, boolean dead, Runnable paper)` starts with `if (!ui.doodles(tab)) return;`. Calls: `TabMap` (97) "map"; `TabItems` (63, 115) "items"; `TabRoom` (29, 68) "room". Paper-layer clip unchanged.

## (e) Settings sub-page and in-run entry
- `Pages`: `case "backgrounds"`; main Settings row 2 becomes `{"Backgrounds", baseName(ui.bgBase), () -> ui.settings = "backgrounds"}` (value on the right like Banner language; names Pale, Brown, Basement). Extract the row loop of `settings()` into shared `rows(h, k, rows, x, y, width, rowH, ts)`; `settings()` calls it with 84 and 50 so other rows render byte-identical.
- `backgrounds()`: title "BACKGROUNDS" in `Hand.MEDIUM` (BIG is 163 wide against 159 available; `word()` needs a tier per word), then `rows(..., rowH 60, ts 40)`: Base colour (cycle Pale/Brown/Basement), Floor looks (check), Room looks (check), Wall doodles (cycle Off/Title/Empty/Scatter, only candidates whose `wd_` region exists), Map doodles, Items doodles, Room doodles (checks); then `back(h, k, "main")`. 7 x 60 = 420 fits the 448 pt body.
- **In-run entry (Sean's decision)**: Hud.frame only draws `Pages` when not live. Add a long-press on the floor-name area during a run that sets a transient `ui.bgOverlay = true`; while set (and in a run) the Backgrounds page is drawn over the run's normal frame (same sheet look as Settings; background and text of the run behind it stay live and change as rows are tapped), BACK clears it. Must not fire on a normal tap or swipe, must not open outside a run's live frame, and must not change polling. HudView's touch handler owns the gesture; keep it small. If this needs a design the builder cannot settle in one attempt, stop and report (escalate to schoolbag-architect).

## (f) Art (do first, push to schoolbag-art before any app code)
1. `tools/artbundle/cut_backdrops.py`: add `FLOOR_LOOKS`: copy the 24 rows `cellar`..`home` verbatim from `v0.4.0:tools/artbundle/cut_backdrops.py` (`DARKROOM` and `mirror` mode already exist). Build the pale sheet exactly as today (`backdrops.png` sha256 unchanged). Then pack the 12 room patches **before tinting** plus the 24 floor patches (shelf packing at 640 wide) into `sheets/backdrops_dark.png`, regions `bdd_<name>`; assert luminance <= 45 and seams on all 36; region cleanup drops `bd_` and `bdd_`.
2. New `tools/artbundle/cut_walldoodles.py`, called from `build_bundle.py`: source pixels `(185,169,165)` within L1 distance 6 with alpha > 0 from the game's menu art; output INK_1 `(55,43,45,255)` on transparent, 316 x 276 (margin 3). Keep-out: drop whole components (dilated by 2) touching these rects (game px, add margin): numbers (28,108,54,264), floor line (175,2,310,20), hearts (46,4,142,33), active (0,0,46,46), pickups scrap (4,42,66,110).
   - `wd_title`: `titlemenu.png` (0,0,480,270); columns 0-150 at x 0, columns 330-480 at x 160.
   - `wd_empty`: `emptyscreen.png`; columns 0-155 at x 0, columns 325-480 at x 155 (the "ISAAC" word is removed by the keep-out).
   - `wd_scatter`: 8 pieces `(sheet, box, x, y)`: sketch (214,10,256,68) at 54,150; sketch (207,161,256,193) at 2,240; sketches (9,101,62,144) at 140,14; sketch (0,148,45,209) at 290,60; sketches (196,92,243,135) at 40,236; sketch (41,196,82,254) at 56,90; sketch (7,101,65,147) at 150,236; sketches (127,84,180,131) at 252,190.
   - Built (BG-1): the listed keep-out rectangles alone leave the "ISAAC" lettering in `wd_empty`, so `cut_walldoodles.py` adds one more rectangle for it (`EXTRA_KEEP_OUT`, game px 150,38,280,152). The keep-out applies to all three layers: in `wd_scatter` it drops the coin (floor line), the face at 40,236 (numbers) and the girl at 56,90 (pickups scrap); `wd_empty` is sparse (about 530 ink px).
   - Write the three stacked on `sheets/walldoodles.png`. Find the source sheets (`titlemenu.png`, `emptyscreen.png`, `sketch`, `sketches`) under `extraction/` in the art repo.
3. Build into `schoolbag-art/art`, commit and push schoolbag-art.

## Acceptance
**Art (BG-1):** `backdrops.png` sha256 unchanged; 36 new `bdd_*` regions plus `wd_title`, `wd_empty`, `wd_scatter`, no other new region keys; a second run is byte-identical; bundle grows <= 180 KB; art pushed before BG-2.
**Defaults:** Render outputs before and after are byte-identical for `map`/`items`/`room` x `roomtype` in {1, 2, 3, 10, 14, 24} and the welcome page; Settings main differs only in row 2.
**StyleCheck (no art):** every ON_DARK ink >= 4.5 against BROWN, BROWN_BASEMENT and grey 45; ON_PALE unchanged against WALL; rgb sum of every ON_DARK ink > 384 and of every ON_PALE ink <= 384; INK_1 + DOODLE_LIGHT_ADD == WALL.
**BackdropsCheck, pure:** `dark` true exactly when base != pale or floor looks on. Keys: pale F0 R1: Basement room `pale:default`, shop `pale:shop`, curse `pale:curse`; pale F0 R0: shop `pale:default`; brown F0 R1: shop `brown:shop`; pale F1 R1: Basement `brown:basement`, curse on Caves (stage 3) `brown:caves/curse`; basement F1 R0: shop on Caves `basement:caves`; mirror Downpour `...:mirror_downpour`; wall doodles scatter adds `+scatter`. Existing tests move from `roomBackdrops` to `roomLooks`; old-bundle test also strips `bdd_` and `wd_` (a dark ground then draws flat).
**BackdropsCheck, art:** for every reachable look per ground (pale: `bd_wall`, 12 `bd_*`, curse wash; dark: fill, 36 `bdd_*`, `floor_basement`, each with/without wash): contrast of `g.main`, `g.line`, `g.minus` against the patch mean >= 4.5; `g.main` against the worst 10% of pixels >= 3.0; against the ground with the doodle composited >= 4.5 (pale tints measure 5.3-6.5 today). Legibility probe for 3 bases x F x R on Basement, shop, curse: in the stats box (x 114-300, y 444-1030) at least 300 px are exactly `onGround(dark).main` and fewer than 20 px are the other set's main. Tab independence: `mapdoodles=0` changes the map render only inside the page box (x >= 272, y >= 190) and leaves items and room renders byte-equal; same for each tab. Wall doodles never draw over the page: pixels differing from `walldoodles=off` are a subset of the visible-ground mask (pixels differing between roomtype 1 and 14 on pale). Sub-page: after drawing `backgrounds`, `ui.hits` has 8 entries, rows do not overlap and end above BACK, tapping each row's centre flips its field, Base colour returns to pale after 3 taps. In-run entry: a long-press on the floor name in a live run sets the overlay, a normal tap does not, BACK clears it.
**Render options:** `base=`, `floorlooks=`, `roomlooks=`, `walldoodles=`, `mapdoodles=`, `itemsdoodles=`, `roomdoodles=` (`backdrop=0` stays as an alias for both looks off).
**Sweep:** `app/dev/BackgroundsSweep.java <art> <state> <outdir>`: scenes Basement ordinary (map), Caves shop (items), Depths curse (room), mirror Downpour (map), planetarium (map); one contact sheet per scene x wall doodle (rows = 3 bases, columns = (F,R) 00/01/10/11, half scale, labelled), plus one sheet with tab doodles on and off. Output to `/tmp` only (game art).

## Tickets
| Ticket | Agent / model | Scope |
|---|---|---|
| BG-1 Art | schoolbag-builder, Sonnet high | (f); art acceptance; push schoolbag-art |
| BG-2 Core | schoolbag-builder, Sonnet high (needs BG-1 pushed) | (a) Ui fields, (b), (c), (d); `Render` options; `StyleCheck`, `BackdropsCheck`; `docs/style.md` dark inks table; `docs/backgrounds.md` section |
| BG-3 UI and prefs | schoolbag-builder, Sonnet high | (e) sub-page, in-run long-press entry, `HudView`, `MainActivity` prefs and migration, CHANGELOG 0.4.4 `#### Added` bullet |
| BG-4 Sweep | schoolbag-builder, Sonnet medium | the sweep tool, run once |
| BG-5 Verify | schoolbag-verifier, Sonnet medium | every criterion above |

## Risks and unverified
Floor-look backdrop ids per floor in game (33/40-42, 34/43/44/48, 58/59, Home 49-54, the Void); light text over bright parts of dark looks (planetarium stars, angel; the p10 check guards it); Render draws the ground at (0,0) but the device draws it at -12 pt, so doodle positions in Render sit 12 pt off the Thor; with floor looks on, the base colour is hidden by the patch except with an old bundle.
