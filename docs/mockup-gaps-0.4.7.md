# 0.4.7: build vs final mock-ups (audit, Dec 12 2026, main 6f68054)

Source of truth: the picked outputs in the private art repo, `tools/mockups/3dsplus/out/` (README lists the picks; scripts hold exact numbers). Where a Project doc and a mock-up disagree, the doc wins. Measured by a read-only verifier at 1:1 (1240x1080) with states built from the mock scripts' data; measurements are bounding boxes, so treat differences under about 6 px as noise to be re-measured by the ticket that fixes them. Not measured: animations (code read only), card art (mock used stand-ins), the planetarium "+3%" line (needs history).

## Matches (nothing to do)
Parchment and map area (0.14% of map-area pixels differ), room tiles and marks, active item (9x, x98 y60), second active sprite position, pocket primary frame, hidden-map picture (option B), Dynamic floor-look colours (the mock's flat red-brown is the 3DS tile, not Dynamic), Items 5x4 grid x, chance-row pitch (54), pickup digit size and row pitch (63), Pop pivot, tilt/size blend of the pocket switch.

## Differs (fix in the build; numbers are mock vs build)
**Main screen**
- Charge bar: mock uses the **3DS bar at 5x** (ink 50x260 at x12 y18); build draws the PC bar (30x135 at x48 y60). Second active's bar likewise (mock 2x narrow, x262 y10, ~87 tall; build x272 y8, 32 tall).
- Pickups: mock digits x92 and rows y361/424/487 (icons 12 px left of the build's); build x102, y273/336/399. (`PK_X` 40 / `PK_Y0` 300 are too far right and 88 too high.)
- Chances stack and column: mock icon column x18, build x40; percent text ~18 px right; stack top 0/1/2 trinkets mock y885/721/672 vs build 874/724/653; gap last row to trinket 35 vs 26.
- Trinkets: primary 6 px high (bottom margin 30 vs 24); secondary 12 px right and 28 px high (mock tucks it pixel-tight, build uses bounding box + 3 px).
- Pocket title: mock shows the full "A Card Against Humanity" from x503; build truncates it (clamp at x590, set for the hearts); title 10 px high.
- Tab icons: 2 to 10 px off (mock centres the trimmed sprite, build the 32x32 frame).
- Draw/erase: mock eraser is **dark** (pencil lit); build lights both. Eraser 12 px right, 6 px high.
- Second active's white "charged" outline: in the build only (decide).
- **Time line:** mock "Time: 00:53:40" in the big hand font (4x, colour 70,58,56), centred, text box (412,946)-(824,998); build small clock icon + digits (536,959)-(719,991). **Needs your word** (see questions).
**Items tab**
- B4: grid 48 px low (mock onion y330, build 378); arrows +49/+38 px; title "My Stuff!" is the big hand font (x353-665, y201-255), build's is smaller and 89 px low.
- B3: unselected items **faded to 40%** (build full); grid ~48 px low and ~8 px left; the 5x item sits in the header row at (791,218) (build above the name at (725,352)); name in the big 3x font wrapping to 2 lines (build small, one line); pool lines short ("Treasure / Devil / Ultra Secret", build "Treasure Room..."); description starts y~620 at 45 px spacing with 5-6 lines (build y~690, 55 px, 4 lines); divider x649-652, y305-916; scrollbar a rounded grey track x950-959, y640-791.
- Default selection underline on the newest item at rest (mock: none).
**Pages (welcome, between-run, win, death, saved, Settings, Help, About, Language)**: still the old pink-white hand-drawn sheet; mock uses the 3DS paper, game-font (pickup font) entries with gear / "?" / Isaac-face icons, Back in the game font, Settings rows with checkbox/"< >" arrows. `gear_white_a/b`, `check_on/off` are in the bundle, unused. Welcome title 25 px high, drawing 85 px high, paper bottom 970 vs 1020. `between_pages.png` and `welcome_B.png` disagree on icons: needs your pick.
**Fades**: only the floor-look backdrop fades (500 ms; mock floor change 600 ms with the map out 0-250 ms and in 250-600 ms). No run-start, run-end or map fades.
**Animations (code read)**: Pop frames/lighting differ slightly (the mock gif is slowed to 60 ms; docs say about 45 ms); pocket slide/flip 280 ms in the build vs ~1000 ms in the mock gifs (previews, probably slowed); pocket title should cross-fade; chance-slide 300 ms ease-out vs 360 ms smoothstep.
**Leftovers marks**: the red Leviathan icon is ~1.4x the "Bigger" mock (low confidence, mock is half scale).

## Not built at all
Notes F2 page (Transformations, Look for, Next goal, tap state; Look for logic exists, unused), passive run icons (+ mod data), top-screen hearts at 4x with tap toggle (mod; Thor mouse test first), welcome/between-run art above, the three fades, Next goal data (E0, M1, N2).
