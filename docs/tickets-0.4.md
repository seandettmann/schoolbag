# Tickets: 0.4.0 and beyond

From Sean's Dec 4 2026 play notes. Agent names and model routing: see `CLAUDE.md`. A ticket marked **needs decision** or **needs evidence** isn't started until that arrives. Order within a release is priority order.

Status key: `open`, `blocked`, `done`.

Finished tickets (and built ones that only await the Thor, listed in `docs/thor-queue.md`) live in `docs/tickets-0.4-archive.md`; this file keeps one index line for each. Agents read only their own ticket's section, never the whole file or the archive.

## Open after 0.5.0: to do and to decide

Nothing here is started; each needs Sean's decision first (and mock-ups for anything that changes appearance).

- **Not yet ticketed:** passive run icons (the mod must send the data first); whether the floor-change fade should keep the fade-B timings (assumed yes, confirm after Sean has seen F1 on the Thor).
- **To decide later:** the welcome page always draws the pale wall (`wel_bg`) in every Backgrounds mode (it did before F2), so the Backgrounds setting's crossfade between runs can't be seen there; and, from F2, starting a run from Settings/Help/About fades from the home page, not the open page (existing newRun behaviour).
- **To do later (Sean, Dec 12 2026, not yet designed or ticketed; each needs a decision on what it should show, then mock-ups):** ascension when dying; boss-specific health bars where applicable.
- **To do later (Sean, Dec 12 2026):** apply the T80 alignment logic (a mask-based 6 point clearance, computed per pair, with the items' real drawn sizes) to the trinket spots and the pocket item spots, so differently sized items there sit the same way. Needs mock-ups first (appearance change); start from `Trinkets.java` (`CLEAR = 3`) and `Switch.tuck` (`TUCK_GAP = 3`), which use 3 points today.
- **Thor checks for 0.5.0:** `docs/thor-checklist-0.5.0.md`.

## Before 0.4.0: the 0.3.1 / mod 0.3.5 queue

Jacob & Esau (app 0.3.0, mod 0.3.4) hasn't run on the Thor yet. Anything the Thor test turns up goes into 0.3.1 / mod 0.3.5, ahead of the tickets below. See `Requirements - Jacob & Esau` and `Thor testing handoff` in the Project.

## Decisions needed from Sean (these reverse earlier decisions)

- **D1** Banner descriptions and floor-curse strip (T15) reverse "titles only" (Nov 27 decisions #2). Assumed yes.
- **D2** Dropping good/bad from pill notes (T9) changes #5's "Good horse pill" wording. Assumed yes.
- **D3** Active item spacing (T5) revisits #11 option C (the game's layout). Assumed yes: add margin, keep the game's proportions.
- **D4** Hearts never shift (T6): always reserve the active item's space, even with no active. Check what the game does first.

---

## 0.4.0: room memory and bug fixes

- T1 Leftovers: design `done` (full text: docs/tickets-0.4-archive.md)

- T2 Leftovers: mod `done` (full text: docs/tickets-0.4-archive.md)

- T3 Leftovers: app `done` (full text: docs/tickets-0.4-archive.md)

### T4 Leftovers: verify `open` (Thor checklist only; Render done)
- **Agent:** schoolbag-verifier.

- T5 Active item too close to the top-left `done` (full text: docs/tickets-0.4-archive.md)

- T6 Hearts shouldn't move when an active is held or dropped `done` (full text: docs/tickets-0.4-archive.md)

- T7 Double-charged bar missing on actives `done` (full text: docs/tickets-0.4-archive.md)

- T8 Pocket items `done` (full text: docs/tickets-0.4-archive.md)

- T9 Pill notes: drop good/bad `done` (full text: docs/tickets-0.4-archive.md)

- T10 Welcome screen: text colour and cut-off pictures `done` (full text: docs/tickets-0.4-archive.md)

- T11 Death screen: ghost and text off-centre `done` (full text: docs/tickets-0.4-archive.md)

- T12 Challenge icon: tap for more information `done` (full text: docs/tickets-0.4-archive.md)

### T13 Map misalignment and missing treasure room `needs evidence`
- **Agent:** schoolbag-builder (medium) to diagnose; schoolbag-architect if two attempts fail.
- **Seen so far (Sean's photos and a 21 s clip, Dec 4; the photos aren't in the repo, they show game art):** Burning Basement I: a vertical group at the left (a skull-icon room over a tall 1x2 room) sits apart from the main cluster, with no rooms drawn between. The clip shows that group appear as the player moves, and it stays disconnected. An L-shaped room is drawn bottom-centre with a coin-icon room under it. No treasure-room icon is on that floor's map. Flooded Caves: a wide 2x1 room draws as one long bar; two crown-icon rooms; one cell shows a pale blurry circle.
- **What the code does (read Dec 4, not yet proven to be the cause):**
  - The mod (`mapInfo`, `main.lua`) sends a room only if `DisplayFlags ~= 0` or it's the current room, with `index = SafeGridIndex`, `shape` and `type` from the room data.
  - The app (`TabMap.rooms`) draws every cell from `CELLS[shape]` at `index`, and draws a room's icon only when `display & 4`.
- **Hypotheses, most likely first:**
  1. **The game itself shows the same thing** (a Compass or similar reveals special rooms without the rooms between). Compare against the game's own minimap with "Hide the game's HUD" turned off.
  2. A room the game shows is dropped by the `DisplayFlags ~= 0` filter (the missing treasure room); an unvisited neighbour may be shown by the game through something other than `DisplayFlags`.
  3. `SafeGridIndex` isn't the bounding box's top-left cell for some L shapes, shifting those rooms in the app.
- **Found (Dec 5, state from Basement II):** hypothesis 3 for the L missing its top-left (shape 9): index 59 and the L at 47 (shape 12) overlapped at one cell. Fixed in app 0.4.3 (`TabMap.origin`, check in `MapMarksCheck`). The other symptoms above (disconnected group, missing treasure room, 2x1 bar) are not explained by this and still need a state and photo.
- **Evidence still needed:** `/watch` → **Copy state** captured on that floor, with a photo of the game's own minimap (HUD on) at the same moment. Photos alone can't separate the three.
- **Acceptance:** the captured state reproduces in Render before any fix; the fix makes the map match the game's own minimap.

## 0.4.1: fidelity pass

- T14 Palette and parchment shadows `superseded` (full text: docs/tickets-0.4-archive.md)

- T15 Item descriptions and floor curse under banners `done` (full text: docs/tickets-0.4-archive.md)

- T16 Watermark doodles: fewer and larger `superseded` (full text: docs/tickets-0.4-archive.md)

- T17 Item pool icon in the Items strip `done` (full text: docs/tickets-0.4-archive.md)

## Later (open tickets filed for after 0.4.x)

- T18 Repentogon research `done` (full text: docs/tickets-0.4-archive.md)

- T19 Dynamic backgrounds for special rooms `done` (full text: docs/tickets-0.4-archive.md)

- T20 New app icon `done` (full text: docs/tickets-0.4-archive.md)

### T21 Reference captures `needs evidence`
- Claude can't watch video. For timing and behaviour checks, Sean supplies stills or short clips of the game and Schoolbag side by side; they go to schoolbag-verifier.

- T22 Loading drawings for welcome and death `done` (full text: docs/tickets-0.4-archive.md)

### T23 Blood splotch on the welcome page for Hard / Greedier `parked`
- Sean, Dec 4: tabled for later. Idea: a blood stain on the welcome paper, as the game's character select menu shows (the Repentance patch notes mention that stain; that it appears for Hard and Greedier is Sean's recollection, not checked).
- **Needs evidence:** the character select art (not in the art repo; the pause menu's blood splat is a different sheet) and a screenshot of Hard selected. Sean to confirm the stain shows for Hard and Greedier, not Normal or Greed.
- **Limit:** vanilla Lua only sees `game.Difficulty` during a run, so the app can't see the menu selection without REPENTOGON. Fallback: show it after a Hard or Greedier run ends (the "between" and death welcome states).

---

## Screen matching: gamma, colour and HUD Offset (drafted Dec 5 2026)

Why: Sean runs the game's Gamma at 150 (`Options.Gamma` runs 0.5 to 1.5) and sees the same colours differ between the Thor's two screens. He also asked whether the app can colour-correct for the Thor's panels.

Findings (Dec 5 research, not yet tested on the Thor):
- **Game side:** `Options.Gamma` is readable from Lua. The mod doesn't send it and the protocol has no gamma field. `Options.HUDOffset` is already read for Jacob & Esau's corners; its step sizes are guesses (see Requirements - Jacob & Esau in the Project).
- **App side:** the Brightness setting is a black layer (100/85/70%), so it can only dim, never brighten to match a 1.5 gamma. Tab scraps and the stat and pickup icons are drawn at 85% on purpose (burn-in care), which also shifts their colours.
- **Panels:** both AMOLED. Maker specs: top 650 nits and 152% sRGB, bottom 550 nits and 150% sRGB. No published measurements of the bottom panel. On paper they're close, so gamma and the app's own dimming are the likelier cause.
- **Screenshots can't see panel differences.** They capture what the software drew, before the panel. They can show the game's gamma curve, not a panel's colour response. Panel differences need a by-eye match on the device.
- **Unverified:** how AYN's Android 13 build handles wide-gamut colour for apps; whether the mod's own banners and corners get the game's gamma.

### Decisions
- **D5** Plan: read the game's gamma, then a by-eye "Match top screen" page; no built-in Thor profile from spec sheets. Assumed yes (Sean, Dec 5: "this sounds pretty slick").
- **D6** Resolved Dec 5: the Brightness setting no longer exists in the app (since Nov 27), so there is nothing to fold into the new page.

- T30 Test card: mod `superseded` (full text: docs/tickets-0.4-archive.md)

- T31 Test card: app `superseded` (full text: docs/tickets-0.4-archive.md)

- T32 Test card: switch it from the app `superseded` (full text: docs/tickets-0.4-archive.md)

### T33 Test card: the mod draws the swatches too bright and too blue `parked` (Dec 5: not needed now; the pause screen is the top-screen reference, see T27)
- **Agent:** schoolbag-builder (medium; escalate to architect after two failed attempts), only if the card is wanted again.
- **Evidence:** undoing the gamma on Sean's Gamma 150 and Gamma 50 screenshots gives identical results, so the game's curve is exact and the error is in the mod's drawing. The card draws, per channel, about `drawn = raw * k - 4` with `k` of roughly 1.18 (red), 1.13 (green) and 1.31 (blue), clipped at 255. Examples (raw -> drawn): grey step 136 -> (156, 149, 176); `CCBEBB` -> (230, 210, 246); ink `372B2D` -> (56, 46, 56); `726C69` -> (128, 119, 138); black and white are exact. Ramp steps 238 and 255 both clip to white.
- **Likely cause:** the T30 trick (tint multiplied to black, colour offset carrying the value) doesn't give exact RGB in the game. The offset may be scaled, or the paper patch isn't opaque or black after the multiply.
- **Fix:** find a drawing method that gives the exact colour (check the game's `Color` offset behaviour, a different source image, or `SetColor` on a solid sprite); a per-channel pre-distortion (`offset = (raw + 4) / k`) is the fallback. Keep `docs/test-card.md` the shared table.
- **Acceptance:** Sean's next top-screen screenshot at Gamma 100, with the gamma undone, matches the table within 2 steps on every swatch and ramp step (`CCBEBB` must come out `CCBEBB`, not `E6D2F6`). The Lua test keeps passing. Mod version bump and CHANGELOG bullet per CLAUDE.md.

- T24 Gamma: measure the curve `done` (full text: docs/tickets-0.4-archive.md)

- T25 Gamma and HUD Offset: mod `done` (full text: docs/tickets-0.4-archive.md)

- T26 Gamma: app applies the curve `done` (full text: docs/tickets-0.4-archive.md)

- T26b Gamma: GPU curve instead of the software pass `done` (full text: docs/tickets-0.4-archive.md)

### T27 "Match top screen" page in Settings `open` (after T26) (D6)
- **Status (Dec 5):** Sean checked the bottom screen against the top at game gamma 150 and the colours look good, so T27 is not needed now and is parked until a visible mismatch shows up.
- **Agent:** schoolbag-builder (high). A Settings page with sliders for gamma offset, saturation and brightness that adjust only what's left after T26 (panel differences). The top-screen reference is the paused game itself: its pause paper and ink are the game's own art, with known values. The page shows the same colours as swatches (paper `C3B39D`-ish tan and ink `362F2D`, from `docs/test-card.md` / the pause screen, passed through the same gamma as T26), and Sean pauses the game and adjusts until the two screens look alike. Saved in the app's settings. No mod drawing.
- **Acceptance:** Render of the page; saved values change every screen; reset puts everything back to the T26 look.

- T28 HUD Offset: confirm the Jacob & Esau step sizes `done` (full text: docs/tickets-0.4-archive.md)

### T29 Screen match: verify `open` (after T26, T27)
- **Agent:** schoolbag-verifier. Renders and Lua tests; Thor checklist step: Gamma 100 versus 150, screens agree after matching.

## Night of Dec 5 feedback (drafted Dec 6 2026)

Source: Sean's Thor screenshots (Dark Depths II, Utero II, Burning Basement). App 0.4.5 is still unreleased, so no `versionName` bump; each change still gets its bullet under `## 0.4.5` in CHANGELOG.

### Decisions needed
- **D7 decided Dec 6 (Sean): option (b).** Special rooms keep their full-size type icon and get one small corner badge when anything is left. (Original question follows.) What do special rooms (boss, shop, treasure, secret, challenge, arcade, library, devil, angel and the rest that have a type icon) show when something is left in them? Sean's rule: leftovers never shrink or replace the type icon. Options: (a) the icon only, no marks; (b) the full-size icon plus one small corner badge when anything is left (marks come from zoom or tap, D8); (c) the full-size icon plus the marks in the empty corners of the room only if they fit at the current zoom. Shops always have items for sale, so (a) hides that and (c) clutters.
- **D8 decided Dec 6 (Sean): follow zoom, driven by the Select button.** Select (the game's Map button) keeps switching to the Map tab from another tab; pressing it while on the Map tab cycles between the full map (fit the floor, today's view) and a follow zoom (fixed bigger zoom centred on the current room). (Options considered follow.) Map zoom and mark legibility (T38). Options: (a) keep fit-the-floor, but below a zoom threshold show at most one mark per room (the most valuable) plus the "+"; (b) add a follow-the-player zoom (fixed zoom about the current room, the rest off-sheet) with a tap to switch between Fit and Follow; (c) (a) plus a tap on a room that opens a card listing its leftovers large; (d) pinch or double-tap to zoom and drag to pan. Needs Sean's pick.
- **D9 decided Dec 6 (Sean): the tabs' labels (Map, Items, Room) should look more like the game's pause-menu text: larger if possible, heavier lines. Remove the pencil line under the open tab (the open tab is already bright).** Other text is not part of this (T40).

- T34 Welcome page: remove the pencil underline `done` (full text: docs/tickets-0.4-archive.md)

- T35 "Back" loses the right edge of its K `superseded` (full text: docs/tickets-0.4-archive.md)

- T36 Map: special rooms keep their full-size type icon `done` (full text: docs/tickets-0.4-archive.md)

- T37 Map: soft room edges like the game's own minimap `done` (full text: docs/tickets-0.4-archive.md)

- T38 Map: follow zoom on Select `done` (full text: docs/tickets-0.4-archive.md)

- T39 Trinket and pocket pictures and text bigger `superseded` (full text: docs/tickets-0.4-archive.md)

- T40 Tab labels like the pause menu `superseded` (full text: docs/tickets-0.4-archive.md)

- T35b Re-cut the big K in the art bundle `done` (full text: docs/tickets-0.4-archive.md)

### T41 Jacob & Esau header at 4x `deprioritized` (Sean, Dec 12: not now)
- T39 left the header pictures at 3x: at 4x row 1 clips the top and row 2 meets the coin and bomb box (about y=180). Options: move the coin box down, or grow the row step to about 105. Sean's call.

- T37b Map: charcoal outline and corner pixels `superseded by T42` (full text: docs/tickets-0.4-archive.md)

- T42 Map: match the game's outline, corners and fills `done` (full text: docs/tickets-0.4-archive.md)

- T43 Map: leftover marks scale with the room `done` (full text: docs/tickets-0.4-archive.md)

- T44 Banner descriptions: match the game's font, case and outline `done` (full text: docs/tickets-0.4-archive.md)

## Dec 6 afternoon feedback (drafted Dec 6 2026, 3 pm)

Source: Sean's message after the Thor session. Mock-ups (made from the art bundle, sent as PNGs, not published): `map_scratches_A/B/C`, `placeholders_A/B/C`, `backgrounds_row`.

### Decisions (Sean, Dec 6)
- **D10 Backgrounds is one setting with three values: Pale, Dirt (the old Brown, flat `0xFF1D1410`), Dynamic (default).** Dynamic = the dark per-floor looks plus the special-room looks (old Floor looks and Room looks both on). The Basement base, the Floor looks, Room looks and wall-doodle toggles and the Map/Items/Room doodle toggles are removed; no Backgrounds sub-page. The row shows hand-written text with a left and right arrow so it reads as tappable (tap cycles; layout still to pick from `backgrounds_row`, see T47).
- **D11 Doodles:** background, Items and Room tabs keep their doodles; the Map tab gets none. Items and Room doodle sets stay as they are, the same every run. Map tab gets paper scratches instead (D12).
- **D12 Map paper: scratches, scrapes and blemishes** instead of doodles. Sean first picked B, then changed his mind (Dec 6, 4 pm) to mock-up **A (light wear)**, the least intense: 7 scratches 5 to 12 game px, no scuffs, no specks; low contrast so rooms stay legible.
- **D13 Wall doodles:** Scatter is the one that stays, and it needs many variations that rotate per run (a set is chosen when a run starts and stays until the next run). T48.

- T45 Remove the long-press Backgrounds overlay `done` (full text: docs/tickets-0.4-archive.md)

- T46 Top-screen HUD stays visible and live while the game is paused `done` (full text: docs/tickets-0.4-archive.md)

- T47 Settings: one Backgrounds selector (Pale, Dirt, Dynamic) `done` (full text: docs/tickets-0.4-archive.md)

- T48 Wall doodles: many Scatter variants `dropped` (Sean, Dec 12: not doing this any more)

- T49 Map tab: paper scratches instead of doodles `done` (full text: docs/tickets-0.4-archive.md)

- T50 Map strip: empty trinket and pocket states `dropped` (Sean, Dec 12: from before the 3DS layout)

- T51 Dirt is the lighter, redder brown `done` (full text: docs/tickets-0.4-archive.md)

- T52 Map follow view: centre on the player, no edge clamp `done` (full text: docs/tickets-0.4-archive.md)

- T53 Map room colours: game greys `done` (full text: docs/tickets-0.4-archive.md)

- T54 Mod uploads on request, not on every push `done` (full text: docs/tickets-0.4-archive.md)

- T55 Silence grace 5 s to 10 s `done` (full text: docs/tickets-0.4-archive.md)

- T56 Remove the test card completely `done` (full text: docs/tickets-0.4-archive.md)

- T57 Map: leftovers icons not consistently centred in their rooms `done` (full text: docs/tickets-0.4-archive.md)

- T58 Settings: "Hide the game's HUD" shows On or Off, not a checkbox `done` (full text: docs/tickets-0.4-archive.md)

- T59 Dynamic has no Dirt in it `done` (full text: docs/tickets-0.4-archive.md)

### Standing rule for every top-screen drawing (Sean, Dec 11, 9:38pm; first reported Dec 6, see T46)
- **Everything the mod draws on the top screen** (hearts, corners, charge bars, boss bar, anything new in 0.5.0) must **follow the game's HUD Offset setting** (every frame, live while the slider moves) and **stay visible and current while the game is paused**. Banners and the offline reminder are notifications, not HUD, and may still hide after a long pause (T46 point 4).
- **The 0.5.0 hearts ticket must carry this in its acceptance:** hearts at 4× on the top screen shift with `Options.HUDOffset` by the same step the game's own hearts use (`hudShift`), keep drawing while paused (no `hiddenByPause()` check), and a stub test pauses 100 frames and changes the offset between two renders. T46 (mod 0.4.5) covered the twin corners and the boss bar; its Thor photos (offset 0, 5, 10, paused) are still the open check.

## 0.5.0: the 3DS layout (Sean's picks, Dec 11 2026)

The in-run main screen is redone in the New 3DS version's layout (Sean calls the new look "3DS+"). Every mock-up below was picked by Sean on Dec 11, so these tickets are exempt from the mock-up-first rule; **each still ends with Render stills for Sean to judge**, and positions marked "about" are the mock-up's, to be corrected after he sees the still. The mock-up scripts lived only in an earlier workspace and are gone: build from these numbers, not from scripts.

**Common to T60 to T65 (repeated here because agents read only their own ticket):**
- The bottom screen is **1240x1080**. Scale C: parchment and map at 4x; side columns at 5x with their heights spread over the full 1080 (art y x 4.5).
- **Overlap is intended.** The active item straddles the parchment's top-left corner, as in the Nicalis 3DS screenshot. This replaces "the bar clears the pages below it" (Nov 27 decisions, item 11) and the 16 px text padding to the parchment's edge **for HUD pieces only**; text drawn ON the parchment still keeps its padding. Still true: no fold marks or nails on any parchment, and the game's tan palette.
- Outline rule for any drawn icon: 1 art px of black applied at the sprite's own pixel size **before** scaling.
- T60 to T65 land together before any release (T60 removes the strip, so trinkets and pocket items are absent until T63 and T64 land). Push each only when the app still compiles; Sean installs only released versions.
- Every ticket adds its player-facing bullet under `## 0.5.0` / `### App` in `CHANGELOG.md` in the same commit (CLAUDE.md, Release notes).
- Not in these tickets (to be written next, in this order): pocket and second-active switch animation (swap; cards flip; mixed swap flips only when a card moves to the front), tab Pop animation, haptics and Select-to-Map, map follow-by-default with the player always at the centre, passive run icons (needs mod data), Items B and Notes F2 pages, hearts on the top screen (mod), welcome and between-run pages in 3DS+, fades.

- T60 3DS frame: parchment, map area, no floor title, no wall doodles `done` (full text: docs/tickets-0.4-archive.md)

- T61 Active item and charge bars; second active `done` (full text: docs/tickets-0.4-archive.md)

- T62 Pickups: the game's font and 3x icons `done` (full text: docs/tickets-0.4-archive.md)

- T63 Trinkets, and the chances stack that slides `done` (full text: docs/tickets-0.4-archive.md)

- T64 Right column: pocket items (still), tab icons, draw and erase icons `done` (full text: docs/tickets-0.4-archive.md)

- T65 Hidden map picture (Curse of the Lost) positioned from the map area `done` (full text: docs/tickets-0.4-archive.md)

- T66 Pocket and second-active switch animation `done` (full text: docs/tickets-0.4-archive.md)

- T67 Tab Pop, haptics and Select-to-Map `done` (full text: docs/tickets-0.4-archive.md)
- T68 Map follows the player by default, always centred; Select toggles `done` (full text: docs/tickets-0.4-archive.md)
- T69 Items tab, layout B: a 5x4 grid that reflows to 3x4 with a detail panel `done` (full text: docs/tickets-0.4-archive.md)

## 0.5.0: Notes tab data (Sean's decisions, Dec 12 2026)

Design: `docs/notes-data.md` (read only the section named in each ticket). Decisions: Next goal **prefers** marks reachable this run, then falls back to any pending mark; a Look-for item not in the collection **stays hidden** (as on the Room tab); mark names **English for now**. Order is **A1, A2, N1**: N1 reads `unlocks.json`, so A2 comes first. E0, M1 and N2 are written after A2 (M1 and N2 need E0's evidence: Sean's PC save dump). No appearance change here beyond the Look for text, so no mock-up; N1 ends with Render stills.

- A1 `marks.csv` (art repo) `done` (full text: docs/tickets-0.4-archive.md)
- A2 `cut_unlocks.py` and `unlocks.json` `done` (full text: docs/tickets-0.4-archive.md)
- N1 Look for column `done` (full text: docs/tickets-0.4-archive.md)
- E0 save dump (the 10R format) `done` (full text: docs/tickets-0.4-archive.md)
- M1 mod `progress` and protocol doc `done` (full text: docs/tickets-0.4-archive.md)
- A3 unlock icons and names for non-item unlocks `done` (full text: docs/tickets-0.4-archive.md)
- N2, N2b, N2c Next goal (taps persist, icons, grouped goals) `done` (full text: docs/tickets-0.4-archive.md)
- N3 Look for hides items the player has not unlocked `done` (full text: docs/tickets-0.4-archive.md)

## 0.5.0: build to the final mock-ups (Sean's decisions, Dec 12 2026)

Gap list with every measurement: `docs/mockup-gaps-0.5.0.md` (read the section for your ticket only). Mock-ups and their scripts are in the private art repo `schoolbag-art/tools/mockups/3dsplus/` (`out/` images, `scripts/optc.py` and `tabs3ds.py` hold exact numbers); read from there, never copy art into this repo. Decisions: the big "Time:" line is wanted; animations target **half a second** (adjust later); welcome and between-run pages use **hand-written menus, no icons**. The mock wins over the numbers in older tickets; an ordinary rule in a Project doc wins over the mock (record any such case). Each ticket ends with Render stills beside the mock-up crops for Sean, measured bounding boxes in the report, and a CHANGELOG line only for player-visible changes.

- T71 main screen to the mock-up `done` (full text: docs/tickets-0.4-archive.md)

- T72 Items tab to the mock-up `done` (full text: docs/tickets-0.4-archive.md)

- T73 welcome, between-run, win, death, saved, Settings, Help, About, Language pages on the 3DS paper (with T73b) `done` (full text: docs/tickets-0.4-archive.md)

- T74 Notes tab, layout F2 (Transformations + Look for) `done` (full text: docs/tickets-0.4-archive.md)

- T75 Remove the old Room tab; Notes shows at most 3 rows with scroll arrows (with T75b/T75c) `done` (full text: docs/tickets-0.4-archive.md)

- T76 Time line in the mock-up's Team Meat 12 bitmap font `done` (full text: docs/tickets-0.4-archive.md)

- T77 Dirt matches the 3DS colour; Dirt-only inks `done` (full text: docs/tickets-0.4-archive.md)

- T78 second pocket item tucks pixel-tight like the mock `done` (full text: docs/tickets-0.4-archive.md)

- T79 the two active templates: single (10x) and two (8x and 4x), height-matched bars, fades `done` (full text: docs/tickets-0.4-archive.md)

- T80 the primary of two actives tucks 6 points from the secondary, per pair `done` (full text: docs/tickets-0.4-archive.md)

- T81 the 6 point clearance is measured between the charged outlines `done` (full text: docs/tickets-0.4-archive.md)

## 0.5.0: fades and transitions (Sean's decisions, Dec 11 and Dec 12 2026; full handoff in the Project doc "Handoff - 0.4.7 fades and transitions (Dec 11)")
Timing **B (Soft)** was picked from the mock-up (`fade_B.gif` etc. live in the art repo's mock-up outputs if present; otherwise the numbers below are the spec). All fades use smoothstep. No black ever shows between backdrops (**run start and run end: superseded by W3, Dec 18: a black hold**). **Assumption to confirm with Sean after F1 is seen:** he said "B is good to go" for the whole sheet, so floor change uses B's 600 ms timings too.

- F1 floor-change fade (and the Backgrounds crossfade); built and pushed, Thor check in docs/thor-checklist-0.5.0.md `done` (full text: docs/tickets-0.4-archive.md)
- F2 run start and run end fades with the 10 s grace; built and pushed, Thor check in docs/thor-checklist-0.5.0.md `done` (full text: docs/tickets-0.4-archive.md)

## 0.5.0: hearts on the top screen (Sean, Dec 11 and Dec 12 2026)
Decisions (Project doc "Requirements - 0.4.7 overrides (Dec 11)", section "Hearts"; read that section only): the mod draws the single-player heart row on the top screen at **4x** (a 6-heart row is 384 px wide on the 1920x1080 top screen, i.e. 16-px hearts scaled 4 / 4.5 of the game's own point scale, since the game's view is 426.67 x 240 points), **default bottom-left**, 24 px from the left and bottom edges. **Sean, Dec 12: use the bottom-left default now. Sean, Dec 22: the tap toggle (top-left on a tap) is dropped.** Jacob & Esau keep their two fixed corners (existing `twins` code) and are not touched. Standing rule (this file, "Standing rule for every top-screen drawing"): everything the mod draws on the top screen follows the game's HUD Offset live and stays visible while paused. Hearts hidden by Curse of the Unknown: draw nothing (the mod never draws what the game hides from the player; `healthInfo`/`health.hidden`). **Superseded Dec 13 2026 by H3 (below): the `?` heart is drawn.** The mod draws hearts only while it is hiding the game's HUD (`SchoolbagHudHidden`); with the HUD showing, the game's own hearts are there and the mod draws none.

- M2 mouse readout on `/watch` (mod) `done` (full text: docs/tickets-0.4-archive.md)
- H1 single-player hearts on the top screen (mod) `done` (full text: docs/tickets-0.4-archive.md)
- H1b The Lost's mantle on the top-screen hearts (mod) `done` (full text: docs/tickets-0.4-archive.md)
- H2 the app stops drawing hearts when the mod draws them `done` (full text: docs/tickets-0.4-archive.md)

## 0.5.1: Thor playtest, night of Dec 12 (Sean, about an hour on the Thor with 0.5.0; drafted Dec 12 2026, 11:59 pm)

Mock-ups (map edge options P1 to P4 with a room-to-room GIF; single active against the bar, options A and B) were made in chat from `Render` and the art, hearts on top, and not saved to a repo. The picks and their numbers are here and in the Project doc "Mock-ups - map edge and single active (Dec 12 night)".

### Decisions (Sean, Dec 12 2026)
- Single active: **A**, drawn pixels centred on the charge bar. Not B (fixed top 10 points below the bar's top).
- Map edge: **P1, exact clip to the parchment.** Rooms run right up to the paper's black outline, following every tear; "not even a pixel" of paper between the map and the outline. Not the dithered, washed or ragged fades.
- Not yet decided: whether a soft treatment should go at the straight cut above the Time line (P1 leaves a hard horizontal cut there, y 910, because the map must not cover the clock); the smoother, automatic map behaviours (see Open below).

- T82 Single active centred on its charge bar `done` (full text: docs/tickets-0.4-archive.md)

- T83 Map: clip to the parchment's exact edge `done` (full text: docs/tickets-0.4-archive.md)

### T84 Notes: Transformations stay empty after picking up a Rosary `needs evidence`
- **Likely cause found (Dec 24):** the form counts were always zero on a real game; see T156. Close when T156 passes on the Thor.
- Sean (Dec 12): with the Bible held and the Rosary picked up (two of the three Seraphim items), the Notes tab's Transformations section showed nothing. Evidence first: a `/watch` capture of the run's items and the progress counts after the Rosary, and `docs/notes-data.md` for what the Transformations section should show (a row appears only at some count? whether the mod sends form counts at all). No code until it is known which side drops it.

### T85 Notes: "Next goal" always shows "Can't read your save's marks" `needs evidence`
- Sean (Dec 12): on the Thor the Next goal line shows this fallback text all hour. Evidence first: whether the mod's `progress` object (E0, M1, N2) reaches the app on the Thor, and what the app's check for readable marks is (`NextGoalCheck`, `NotesCheck`). The chances stack's 0% / 0% / 1% is a different thing (the deal chances), not save progress.

### Open: smoother, more automatic map behaviour (Sean, Dec 12; not designed or ticketed)
Sean sent photos of odd map behaviour and wants it smoother, easier to understand, automatic and reactive. Candidate ideas, each needing a pick and mock-ups first: fit the whole floor when it fits and follow only when it does not; a follow dead zone with eased moves, not a snap on every room; a brief whole-floor view on arriving at a new floor; drag to look around with an automatic return after a few idle seconds; double-tap to recentre. Ask Sean which photo showed which behaviour before designing.

## 0.5.1: performance and hearts (Sean, Dec 13 to Dec 14 2026; drafted Dec 18 2026)

Full handoff: Project doc "Handoff - performance audit first, hearts H3 (Dec 18)". Mock-ups for H3 were made in chat from the game's heart sheet (`ui_hearts.anm2`) and not saved to the repo (game art).

- P1 Performance audit (read-only report) `done` (full text: docs/tickets-0.4-archive.md)

- H3 Hearts: app draws none, `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

### P2 to P10: tickets from the P1 audit (Dec 18 2026)
Briefs come from `docs/perf-audit-0.5.md` (findings F0 to F10, with the numbers each acceptance line refers to). Order: P2, then P3, P4, P7; P5 with or after H3; P6, P8, P9, P10 only on Thor evidence.

- P2 Measure the mod's frame work on the Thor `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- P3 Cheaper leftovers scan `done` (full text: docs/tickets-0.4-archive.md)

- P6 Cheaper state encoding `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- P5 Hearts and render path once per update `folded` (full text: docs/tickets-0.4-archive.md)

- P4 Spread the pickup-order scan `done` (full text: docs/tickets-0.4-archive.md)

- P7 Boss scan only while the HUD is hidden `done` (full text: docs/tickets-0.4-archive.md)

#### P8 Idle socket polling every 4th frame `needs evidence` (Thor B against A)
- **Agent:** schoolbag-builder (Sonnet medium). Mod. Verifier: yes (protocol timing).
- **Constraints:** no protocol change; app reconnection and `/watch` still work; new code in functions.
- **Acceptance:** `check_net.lua` and `check_mod.py` pass; a check shows a new client is answered within 4 render frames when idle and every frame while connected; Thor B against A recorded before and after.

#### P9 One draw for the tilted pocket item; fewer painter allocations `needs evidence` (Thor app frame times with two pocket items against one)
- **Agent:** schoolbag-builder (Sonnet medium). App only.
- **Constraints:** no look change; `core` stays Android-free; versions and CHANGELOG per CLAUDE.md.
- **Acceptance:** `SwitchStills`/`Render` stills for states with two pocket items (a card, a pill, a rune) pixel-identical before and after with `DesktopPainter`; a counting `Painter` in a check shows painter calls per frame for those states fall by at least (opaque pixels - 1); `StyleCheck` and every off-device check pass; a Thor checklist line: a screenshot of two pocket items before and after, identical, and `gfxinfo` before and after.

#### P10 New-pair search off the UI thread `needs evidence` (P2's logcat ms on the Thor, and the game's frame times at that moment)
- **Agent:** schoolbag-builder (Sonnet medium); schoolbag-architect first if the threading design isn't obvious. App only.
- **Constraints:** identical placements; no look change; caches thread-safe (`CanvasPainter.bounds` too); `core` stays Android-free.
- **Acceptance:** `SpotCheck`, `SwitchStills` and the other off-device checks pass with identical placements; on the Thor, logcat shows the search on the poller thread and `gfxinfo` shows no app frame over 32 ms when a new pair appears.

## Waiting screen v2 (Sean's picks, Dec 18 2026; full spec in the Project doc "Requirements - waiting screen v2 (Dec 18)")

Mock-ups are in the private art repo: `tools/mockups/3dsplus/out/waiting_*.png` (script `scripts/waiting_v2.py`). Picked: graphic **A** (one big drawing), icons **Gamekid / Magic 8 Ball / Polaroid** (Settings / Help / About), hold **at least 3.0 s, until the next state is ready**. Never put the mock-ups or any game art in this repo.

- W1 Waiting page: big drawing, icon tabs, no logo `done` (Dec 18, 71a469b; full text: docs/tickets-0.4-archive.md)
- W2 Draw and erase, mod `session` id `done` (Dec 18, 4cd9285 and 74bec7b; Thor test open; the mod 0.5.2 upload is waiting for Sean's say-so; full text: docs/tickets-0.4-archive.md)
- W3 Run start and end: the black hold `done` (Dec 18, 5d89bd9 and c42e40c, hold capped at 8.0 s; Thor test open; full text: docs/tickets-0.4-archive.md)

## Animation polish (Sean, Dec 18 2026, 11:16 am)

Sean's notes: (1) all tab selection and changing animations should be more subtle; (2) the tab selection icon animation should be shorter or faster; (3) pocket items flip only when it is two cards; every other combination swaps (slides).

- T86 Pocket switch: flip only for two cards `done` (full text: docs/tickets-0.4-archive.md)

- T87 Tab animation: minimal (option B) `done` (full text: docs/tickets-0.4-archive.md)

- T88 Settings tab in a run, with a Gamekid icon while the game is paused `done` (full text: docs/tickets-0.4-archive.md)

- T89 Settings icon only on a real pause, not boss intros or floor changes `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T90 Lives "xN" in the game's pickup font `done` (full text: docs/tickets-0.4-archive.md)

- T91 Trinket and pocket secondaries use the T80 rule, per pair `done` (full text: docs/tickets-0.4-archive.md)

- T92 Map: rooms not lit as visited on Dross II, all lit in the mirror world `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T93 Remove the in-run death screen: tabs keep showing their content after a death `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## Passive run icons (Sean, Dec 11 and Dec 18 2026; drafted Dec 18 3:40 pm)

Supersedes the passive-icon part of "Requirements - 0.4.7 overrides (Dec 11)" where they disagree. Mock-ups are in the private art repo, `tools/mockups/3dsplus/passive-area-settings-icon-dec18/` (`out/mock_p2p3_{2,3,4}.png`, `out/mock_{3,6,10}.png`, `scripts/mock.py`). **Sean picked P3 (Dec 18, 3:36 pm)** because the icons stay visible while the game is paused.

**The rule (P3).** Icons sit in the right column between the secondary pocket item and the Map tab, right-aligned to x = 1228 (`W - DRAW_RIGHT_MARGIN`), filling **right to left, then top to bottom**, in this order: run status, mapping and shop effects, curses, destination. Each icon is a 16 x 16 art cell at a whole zoom, cells tight (pitch 16 x zoom).
- **Playing:** the area is from the secondary pocket's drawn bottom plus a gap (about y 320 with two cards; derive it from the same place `Hud` derives the secondary's spot, so it follows the T80/T91 rule) down to y 525 (clear of the Map tab's top). Zoom = the biggest of 4, 3, 2 at which all icons fit (4x: 2 per row; 3x: 3; 2x: 5). With 2 to 4 icons they draw at 4x.
- **Paused (the Gamekid showing, `Hud.pauseScreen`):** the area shrinks to the **band** from the same top to the Gamekid's top (about y 385; take it from `GK_CY` and the picture's height, not a number), about 60 high. The icons re-flow into the band at the biggest zoom that fits (3x for 1 to 3 icons, 2x for 4 to 10); what does not fit is hidden (more than 10 at 2x). The re-flow runs with the Gamekid's fade (`Ui.GK_MS`, 200 ms): each icon slides and scales between its two places; icons that drop out fade. The same pause signal as T88/T89 (no boss intro or floor change flash).
- **Sean (Dec 18, 3:46 pm):** icons draw at 4x whenever they fit (no 3x cap). No tap behaviour and no tooltip.
- **What the mod sends (T95, 6a1c4e8):** `run.difficulty` (hard, greed, greedier), `floor.curses`, `passives.achievementsOff`, `passives.maps` {treasure, blue, compass, mind}. **Never sent (no API found; an architect question for later): `daily`, `restock`, `dest`.** So this build draws only: Hard, Greed, Greedier, Achievements-off, the four map icons, the curses. Destinations, Daily and Restock are not drawn (their art is in the bundle, `pa_*`, for later; the 24-wide `pa_lamb` and `pa_megasatan` need a rule then). An absent `passives` or field is unknown: draw nothing for it (an older mod).

- T94 Art: the passive icons in the bundle `done` (full text: docs/tickets-0.4-archive.md)

- T95 Mod: the data the icons need `done` (full text: docs/tickets-0.4-archive.md)

- T96 App: the passive icon area, P3 `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T97 Passive icons: re-flow overlap and the area's jumping top `done` (full text: docs/tickets-0.4-archive.md)

- T98 Passive icons: what the mod can read `done` (full text: docs/tickets-0.4-archive.md)

- T99 Passive icons: Restock, challenge destination, and a daily probe `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## Backgrounds: Angel, Scarred Womb and the Ascent (Sean, Dec 18 2026, 5:15 to 6:45 pm)

Mock-ups are in the private art repo, `tools/mockups/3dsplus/backgrounds-scarred-angel-dec18/` and `.../backgrounds-ascent-dec18/` (`out/`, `patches/`, `scripts/`, README). **Sean's picks:** Angel option 1 (big diagonal slabs, patch `n_A1`), Scarred Womb option 5 (scattered scars, patch `n_S5`, 288 x 144), and for the Ascent the **dawn gradient** (row 5 of `out/asc_route.png`; function `o5` in `scripts/gen.py`). Why: the old Angel patch was the L-room checker sheet (small squares) and the old Scarred patch was a floor crop darkened by 0.31 (flat muddy brown). The dynamic looks only ever use floor interiors, never walls (by design: crops avoid walls so the HUD text stays legible).

- T100 Art: Angel slabs and Scarred scatter `done`, released in 0.7.0 (full text: docs/tickets-0.4-archive.md)

- T101 Mod: Ascent probe for `/watch` `done`, released in 0.7.0 (full text: docs/tickets-0.4-archive.md)

### T102 App: the Ascent's dawn gradient `done` (Dec 25, not released) (builder, Sonnet high)
- **Sean's pick (Dec 24, 11:19 pm): D, Home stays dark.** Replaces the Dec 18 strength formula. Art repo `tools/mockups/3dsplus/ascent-real-floors-dec24/` (`out/ascent-D.png`, `out/ascent-climb.gif`, `scripts/gradient_cd.diff`).
- **Spec:** on Ascent floors, after the floor look and its decals (before any curse wash), draw rows of one art pixel (3 px) in colour `0xC9A582`. With `i` = 0 to 6 the floor of the climb, `climb = i / 6`, `H` = box height / 3, `r` = row from the top: `t = clamp(1 - (r + 0.5) / ((0.35 + 0.8 * climb) * H), 0, 1) ^ 0.9`, `alpha = (0.06 + 0.82 * climb) * t`. So each floor is brighter and the light reaches further down. **Home and the Dad's Note floor draw plain.**
- **Evidence (Sean, Thor, Dec 24, mod 0.7.17, one Magdalene run, arrival room = boss room, room type 5, each floor):**
  | Floor | stage, type | backdrop | rooms | isAscent |
  |---|---|---|---|---|
  | Gehenna II (Dad's Note floor, before the Note) | 6, 5 | 47 | 26 | false |
  | Mausoleum II | 6, 4 | 33 | 8 | true |
  | Depths II | 6, 0 | 7 | 9 | true |
  | Depths I | 5, 0 | 7 | 10 | true |
  | Caves II | 4, 0 | 4 | 11 | true |
  | Downpour II | 2, 4 | 31 | 12 | true |
  | Basement II | 2, 0 | 1 | 13 | true |
  | Basement I | 1, 0 | 1 | 14 | true |
  | Home | 13, 0 | 49 | 6 | false |
- **What it settles:** seven Ascent floors; `isAscent` is false on the Dad's Note floor and at Home, so both stay plain; stage numbers repeat (6, 6 and 2, 2) so they can't give `i`. `rooms - 8` gave `i` (0 to 6) on every floor, seen in this one run only (clamp it).
- **Mod side still needed:** `isAscent` and `rooms` exist only in the testing probe, which T129 removes. Send what the app needs as a normal additive `floor` field, with its check and protocol row.
- **Contrast:** not checked for D; white header text measured about 2.9:1 against the bare ground at the top of the last floor (the text is outlined). Run `BackdropsCheck`; if it fails, show Sean before weakening the look.
- **Also:** the gradient crossfades with the floor change like any look (`Backdrops.fadeMs`); a cache key part (e.g. `+dawn3`) so it is not redrawn per frame; Pale and Dirt modes show none; `Render` option `ascent=<i>` for stills; checks and stills as the other backgrounds tickets.
- **Built Dec 25 (mod 0.7.20 sends `floor.ascent`):** Sean keeps D as is after seeing floor 7 (white header text as low as about 2.8:1, readable to him); the Ascent contrast check covers the white ink only, limits just under what D measures (2.4 to 2.6 at the top, 4.5 on the screen mean). Red rooms are not counted and special rooms get no dawn. Not run on the Thor; the mod is not uploaded.

- T103, T103a, T103b Random floor decals `done`, released in 0.7.0 (full text: docs/tickets-0.4-archive.md)

## Enhanced Boss Bars (EBB) baked into the mod (Sean, Dec 19 2026; spec in the Project doc "Spec - EBB vendored into Schoolbag (Dec 19)")

Sean's decisions: EBB (github.com/Wofsauge/Enhanced-Boss-Bars, MIT, Copyright (c) 2026 wofsauge, permission and licence on issue #34, credit required; sprites by Blind and Ferry) is vendored under `mod/schoolbag/vendor/ebb/`, shows only while the app has hidden the game's HUD, and is credited everywhere (wording refined later). Pinned upstream commit: `e04d51992c03cc436b32e6827a5326595cf4614c`. The four community bar designs (`bossbar_design1-4`) and the Agnry Faic icons **stay in** (Sean); a follow-up question is open on issue #34, and dropping them is one EXCLUDE line. Our earlier own-art boss bar plan is shelved (art repo `tools/mockups/3dsplus/boss-bars-batch1-2026-12-18/`).

- T104 Vendor Enhanced Boss Bars `done`, released in 0.7.0 (full text: docs/tickets-0.4-archive.md)

- T105 Mod: Enhanced Boss Bars adapter `done`, released in 0.7.0 (full text: docs/tickets-0.4-archive.md)

- T107 Credits `done`, released in 0.7.0 (full text: docs/tickets-0.4-archive.md)

- T108 Thor checklist and private test upload `superseded` (full text: docs/tickets-0.4-archive.md)

### T109 EBB provenance `needs evidence` (do not start)
- Block-match the remaining EBB icons and bars against the full game `gfx` (bosses, monsters) on a machine with a full extraction; read wofsauge's reply on issue #34 about the community designs and Agnry Faic icons.

## Hold to restart the run (Sean, Dec 19 2026)

Sean: holding R on the keyboard restarts the run; he wants a held controller combination to do the same. Decisions: **Select + X**, held about **1 second** (like R), **no on-screen indicator**, **always on** (no setting, no protocol change), and **documented as a feature** so players know how to do it. No visual change, so no mock-up. A Help-page line in the app is *not* part of this ticket (it is a visual change; Sean decides after this).

- T110 Mod: hold Select + X to restart the run `failed on the Thor (Dec 24 2026), needs evidence` (full text: docs/tickets-0.4-archive.md)
  - Sean, Dec 24: holding Select + X while paused does not restart. Planned as the first fix for 0.7.8. Cause not found: `check_restart.lua` passes but fakes the buttons and the command. Unproven on the device: that the mod sees the pause menu, that his X arrives as shoot up, that `restart` works from the render callback while paused.
  - Sean wants a method that changes nothing on screen. Ruled out: Select + X during play (Select flips the app to the Map at once); L3 alone (since Isaac's Dec 24 patch, holding L3 for 1 second toggles Item Descriptions).
  - Repentance+ on PC has its own controller restart (its 1.9.7.6 notes mention the combo). Players report L1 + R1 + L3 + R3 held about 2 seconds; no official list of the buttons found. Sean tests it first (docs/thor-queue.md).
  - Then: if the game's combo works, propose removing our combo and documenting the game's. If not, propose a `/watch` readout (pause seen, each button seen, command sent) to find the cause. Neither is approved yet.
  - Sean, Dec 25: picked a design for a restart button on the app's Settings tab while paused (the R Key, held for 1 second). It skips the controller, but still depends on `restart` working from the render callback while paused. Ticketed: T167 tests that, T173 builds the button and retires this combo.

## Save not found under GameNative (Sean, Dec 19 2026)

Thor `/watch` (Dec 19): `collection: save not found`, looked in `C:\users\xuser\AppData\Roaming\GSE Saves\...`, `...\Goldberg SteamEmu Saves\...` (both `rep+persistentgamedata1.dat`) and `C:\users\xuser\Documents\My Games\Binding of Isaac Repentance+\persistentgamedata1.dat` (no `rep+`). So Notes says the save can't be read and `progress` is never sent. The Wine prefix is private to GameNative (Android/data shows only crash_logs, powercontrol, wine_logs), so Sean can't find the file by hand. GameNative maps Steam's userdata to `C:\Program Files (x86)\Steam\userdata\<id>\...` in the prefix, but the mod only searches there for accounts listed in `Steam\config\loginusers.vdf`, which GameNative probably lacks. Unconfirmed: the real location.

- T111 Mod: find the save under GameNative `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## White-fire ghost form read from the player (Sean, Dec 19 2026)

Thor (Dec 19, Dross II): after touching the white fire the player turns into The Lost (to enter the mirror world), but the top hearts did not fade and the Holy Mantle stayed after the hearts instead of taking the first slot. `/watch` in the mirror world read `floor: curses 0, MIRROR WORLD`, player type 0 Isaac, `shields: holyMantle`. H3's `buildTop` decides the ghost form from the level's Curse of the Lost (`curses & K.CURSE_LOST`), which is a different thing and is not set by the white fire (any character, Downpour II or Dross II). The real signal is unconfirmed.

- T112 Mod: ghost form from the player, not the level curse `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T113 Mod: ghost hearts a bit more see-through `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T114 Gamekid icon redrawn at the tab icons' scale `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T115 Mod: /watch probe for the mirror room `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T116 Map: mirror-room icon on the map `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T130 Map: icons flipped in the mirror world `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T117 Map: boss challenge rooms get the bloody orange sword `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T118 Passive icons stay put when the first pocket item appears `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T119 Waiting-screen drawings: every frame cut to the same line weight `done` (full text: docs/tickets-0.4-archive.md)

- T120 Waiting screen: parchment doodles never show through the drawing `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T121 Settings, Help, About, Language restyled; Back removed; Performance page `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T122 In-run testing data page, fed by the mod's own test list `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T123 Mod: the save finder stops pausing the game at run start `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## Stats column and Settings > Stats (Sean, Dec 21 2026)

- T124 Every stat optional in the left column, bigger numbers, a Stats page `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T125 Leaving a run fades to the waiting page at once `built and pushed (4d29473), test build 133; Thor test open` (full text: docs/tickets-0.4-archive.md)

- T126 Waiting-screen drawings: solid fills don't count toward the line weight `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## Live readout replaces the testing data page (Sean, Dec 22 2026)

- T128 Long-press on the time line shows /watch's live readings, white on black `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

### T129 Remove the testing feature before release `needs evidence` (Sean's tests done)
- Not to be started until Sean says his Thor tests are finished. Left after T131: remove the live view and long-press (T128) and the mod's Ascent probe `floor.ascentProbe` (T101), their protocol rows and CHANGELOG bullets. Brief to be completed then; whether `/watch` itself stays is Sean's call.

### T131 Mod: remove finished test support and the daily-run probe `built` (Dec 22, mod 0.7.10, not pushed or uploaded) (Sean, Dec 22; builder, Sonnet medium; mod, tests, docs; a first part of T129)
- **Why:** these tests are done, and a daily run cannot be started with any mod on, so its readings can never be captured.
- **Remove, in `mod/schoolbag/main.lua`:** the top-level `tests` list (`fast.tests`, T122); the daily probe `passives.probe` (`fast.probe`, T99, all its fields, including `lf` and `has376`) and its `/watch` line; the "daily/dest: not readable" wording on `/watch`; `mapWatch` (`fast.mapWatch`, T92) with `fast.mirrorProbe` (T115) and their `/watch` `map:` and `mirror probe:` lines; `ghostWatch` (T112) and its `/watch` `ghost signals:` line.
- **Also:** matching cases and stubs in `tests/` (keep every check of behaviour that stays), the `daily`, `tests_idle` and `ascent`-only-for-`tests` parts of `tools/mock_server.py` (keep an Ascent scenario if something other than `tests` uses it), `tests/schema.py`, the rows in `docs/protocol.md`, and update T129's text to what is left (live view and long-press, Ascent probe).
- **Keep:** the Ascent probe `floor.ascentProbe` and its `/watch` line; `fast.mapDesc`, `fast.lostForm` and all behaviour that uses them; `pauseGap`; `perf`; `/watch` itself; challenge destination icons (app side unchanged).
- **Release notes:** bump the mod version as earlier mod changes did (`main.lua`, `metadata.xml`, CHANGELOG block and "Needs the Schoolbag mod" line as the checks require). Remove or reword bullets that promise the removed readings; follow CLAUDE.md "Release notes".
- **Acceptance:** `tools/check.sh all` passes; no reference left to the removed names outside the archive and CHANGELOG history; report the diff summary. Commit locally; no push, no Workshop upload.

### T132 Mod: remove the mouse tracking `built` (Sean, Dec 22; mechanical, Sonnet low; mod, tests, docs)
- **Why:** an early test of screen taps (M2). The app never reads `input.mouse`.
- **Remove:** in `mod/schoolbag/main.lua`, `signals.watchMouse` with its locals and comment, its call in the render callback, `signals.mouse`, the `input.mouse` field (keep `input.mapAt`), and the `/watch` `mouse:` line (`mouseBase`, `mouseLine`). Delete `tests/check_mouse.lua` (and its entry anywhere it is listed), the mouse rule in `tests/schema.py`, the `README.md` line, and the `input.mouse` mentions in `docs/protocol.md`.
- **Release notes:** no version bump (0.7.10 is not uploaded). The existing Mod 0.7.10 bullet covers it; leave CHANGELOG history as is.
- **Acceptance:** `tools/check.sh mod` passes (`lua5.3` and `lua-socket` are needed; install if missing); no `watchMouse`, `mouseLine` or `input.mouse` left outside CHANGELOG and the archive. Mark the ticket built, add the removal to T131's line in `docs/state.md` (under 40 lines), commit locally; no push, no upload.

### T133 Mod: locals headroom check, and Jacob & Esau's corners in their own file `needs decision` (Sean, Dec 22; builder, Sonnet medium; mod, tests, docs)
- **Why:** `main.lua`'s main chunk had a peak of 179 active locals of Lua's 200 (18 to 23 free). The section headed "Jacob & Esau's corners" (up to "Callbacks") declares about 66 of them.
- **Part A, check (commit first):** `tests/check_locals.py`, run by `tools/check.sh mod` and the Mod workflow if it lists checks itself. For every Lua file we own in `mod/schoolbag/` (not `vendor/`), fail when fewer than 10 more locals could be added at the end of the main chunk (measure by compiling a temporary copy with added `local` lines using `luac5.3 -p`, outside the repo). Print the file and the room left on failure.
- **Part B, move:** put that section in its own file under `mod/schoolbag/`, loaded with `include` as EBB's files are (see `loadEbb`). Move code, don't rewrite it: pass what it needs from `main.lua` in one table, return what `main.lua` uses. The section may hold more than corner drawing (e.g. the top-screen hearts); shared code may move with it or stay, whichever keeps the interface smallest, but say which. No new globals, no behaviour change, and a failure to load the file must be logged, listed in `problems` and leave the rest of the mod running. Watch: values reassigned after load (upvalues must still see them), and `include` not caching on a mod reload.
- **Also:** stubs support `include` of the new file; the Workshop upload includes it (`tests/check_workshop.py`, `mod.yml`); in CLAUDE.md "Repo rules", replace the line saying `main.lua` is at the 200-local limit with the true state (room left after this ticket, the check, new mod code goes in its own function or file); same for `docs/state.md` (under 40 lines); add to `docs/thor-queue.md`: a Jacob & Esau run shows both corners, hearts and banners as before (mod 0.7.10).
- **Acceptance:** `tools/check.sh all` passes; before and after, the draw calls of `check_twins.lua`, `check_hearts.lua` and the other HUD checks are unchanged (existing assertions pass without edits to expected values); report room left before and after. No version bump (0.7.10 is not uploaded), no CHANGELOG bullet (nothing a player notices). Commit locally; no push, no upload.
- **Result (Dec 22):** Part A built. Part B not done: the corners section is already inside `local twins = (function() ... end)()`, so its locals don't count against the main chunk; removing the whole block leaves the room at 23, the same as now. The main chunk's own locals (177 live at its end) are mostly elsewhere: the reminder banner and the game's banners (54), the Bag of Crafting (27). Waiting on Sean.

## Transformations move to the Items tab (Sean, Dec 22 2026)

### T134 App: transformations on My Stuff!, centred, the same for every character `built` (Dec 22, not pushed; Thor test in docs/thor-queue.md) (builder, Sonnet high; app, app/dev, docs)
- **Picked (Sean, Dec 22):** A1 for one player, J1 (side by side) for Jacob & Esau. Stills and throwaway code with coordinates: art repo `tools/mockups/3dsplus/items-transformations-2026-12-22/` (`out/final_*.png`, `out/centred_Atap.png`, `scripts/patch2.py`). Match them.
- **When a form shows:** that player's count (`players[].forms[f]`) is above zero, from items, trinkets or pills. Order as `TabNotes.rows`. No mod or protocol change. Super Bum and Necromancer are not added.
- **Centring:** "My Stuff!", the grids, the shelf and the tapped form's panel are centred (page centre x 595), with or without forms. Grids fill from the left; a short last row is not centred. The item description panel keeps its own alignment; its item icon is 4x in the top corner (x 832, y 196; Sean picked this over 5x in the panel, Dec 22), clear of the centred title.
- **One player, no forms:** grid 5 x 4 as today.
- **One player, with forms:** grid 5 x 3 (15 a page; paging and "jump to the newest" follow), down arrow at y 674. Shelf from y 752: up to two centred lines of two, each chip the form's name and the items held toward it (`TabNotes.heldFor`) at 2x, at most three. Icons fewer than the count (pills, trinkets, Stompy, Adult): add "N/3" in the third ink. More than four forms: the Notes stepped "+" at the shelf's right shows the next four and wraps.
- **A form tapped:** grid 3 x 4, divider, shelf hidden; the panel (centred as a block) shows the name, "N of 3" with held icons, then "Look for" with up to four items (`LookFor`, same hiding rules as Notes), each with name and pool icons. No "Look for" at 3 of 3 or when there are none. A tap on the panel closes it; a tap on a grid item opens that item. Closes on a new run or if the count drops to zero. The shelf is also hidden under an item's panel.
- **Jacob & Esau at rest:** title, then each brother's head and name centred over his side (x 395 and 795, head row y 294), a divider between, grid 3 x 3 from y 372 (9 a page, its own paging), then his forms one per line from y 790, two shown, "+" for the rest. The pocket and active corners are unchanged.
- **Jacob & Esau, item or form tapped:** that brother's head and 3 x 3 grid on the left, the same panel as one player on the right (`out/final_J1tap.png`). Tapping it closes back to both.
- **Notes tab, everyone:** remove the Transformations heading, rows, arrows, "Look for" and their tap state. Next goal stays where it is. Jacob & Esau show the same as every character.
- **Out of scope:** Notes redesign (Sean will take it up after this), swipe on the shelf, art repo data changes.
- **Acceptance:** `tools/check.sh app` passes, with `ItemsCheck` and `NotesCheck` extended for: no forms, one form, five forms and "+", pills only, 3 of 3, tapped form and closing, both twins with different forms, per-twin paging and taps, hit boxes, centring, nothing in the active item's corner (x < 345, y < 305). `Render` stills of each state (hearts on top) compared with the mock-ups, saved to the art topic folder and pushed. `Render` gets a `formtap=<form>` option (documented). CHANGELOG bullet under 0.7.5, App, Changed. Commit locally; no push, no release.

## Stats move to the Notes tab (Sean, Dec 22 2026)

### T135 App: all nine stats on the Notes tab, Settings > Stats removed `built`, committed locally, Thor test in docs/thor-queue.md (builder, Sonnet medium; app, app/dev, tools/artbundle, art repo, docs)
- **Picked (Sean, Dec 22):** big chances over two columns of pause-screen marks; Jacob & Esau side by side; a change shows as a number (beside the marks for one player, in place of the marks for the twins). Art repo `tools/mockups/3dsplus/notes-stats-2026-12-22/`: `out/A big chances.png` (-Dmock=17), `out/C2 Number beside.png` (21), `out/D1 In place of marks.png` (22); exact drawing code in `scripts/MockStats.java` (cases 17, 21, 22). Match them.
- **HUD:** remove the stats stack from the left column on every tab (trinkets stay where they are). Remove Settings > Stats on both Settings pages, `Ui.stats`/`runStats`, their saving and loading, and the stack's slide and pitch. Keep the change tracking, still on every tab (a new run or character starts afresh).
- **Chances:** devil, angel, planetarium across the top: centres x 346/596/846, icons 7x centred y 278, percent in Face.NUMBER 78, INK_1, centred y 388, no labels. A missing value shows "-". A change shows under its percent (y 434, size 39, plus/minus colours).
- **Dividers:** faint pencil lines x 232 to 970 at y 456 and 730.
- **One player:** speed, damage, shot speed on the left, tears, range, luck on the right; icons 3x, marks 5x; rows y 518/592/666; change number to the right of its marks.
- **Jacob & Esau:** heads 3x over each half, a divider between, each brother 2 x 3 (same order) with icons and marks at 3x. The changed stat's marks are replaced by the number until it fades. Speed and the chances are one value for both.
- **Marks:** the game's pause-screen tallies (`gfx/ui/pausescreen.png`, 32 x 16 frames; a faint full set at 0.28 alpha under the value's; rows alternate the two variants). Add the sheet and region to `tools/artbundle/build_bundle.py` and to the art repo's `art/`, pushed **before** the app change. Check how the App workflow fills `assets/art`. An older bundle without it must not crash.
- **Levels** (Repentance+, value rounded to 2 places; marks = how many of these it reaches, 0 to 7; wiki.gg "Attributes", Stat Screen):
  speed .67 .89 1.12 1.34 1.56 1.78 2.00; tears 1.59 2.33 3.14 4.00 4.92 5.87 6.87; damage 1.70 2.84 4.22 5.85 7.70 9.78 12.07;
  range 4.25 5.75 7.25 8.75 10.25 11.75 13.25; shot speed .70 .90 1.10 1.30 1.50 1.70 1.90; luck -1.50 -.50 .50 1.50 2.50 3.50 4.50.
- **Change timing:** as today (2 s, then a half-second fade); then the marks are back.
- **Next goal:** 24 px lower than today, including its hit boxes; otherwise unchanged.
- **Docs:** fix the unreleased 0.7.5 CHANGELOG bullets about the Stats page and the left-column stats, the README's two Stats passages, `app/README.md`, and the T124 line in `docs/thor-queue.md` (replace with a T135 line).
- **Acceptance:** `tools/check.sh app` passes; `StatsCheck` rewritten for the levels at each boundary, the positions, both twins, changes and fade, missing chances, and no Stats row in either Settings; `StackCheck` without the stack. `Render` stills (hearts on top; one player, twins, a change for each) match the mock-ups, saved to the art topic folder and pushed. Commit locally; no push of the app repo, no release.

## Pickups one step under the 3DS size (Sean, Dec 22 2026)

### T136 App: bigger pickup counters `built` (Dec 22, pushed)

Sean picked 7x digits and 3.5x icons on the unchanged parchment, over 8x there and over 8x on a moved parchment (tried on branch `t136-parchment-c`, local only, not wanted). Includes the lighter number shadow and no second sheet in the wall art. Mock-ups: art repo `tools/mockups/3dsplus/pickups-3ds-size-2026-12-22`.

## Banner description outline (Sean, Dec 22 2026)

### T137 Mod: description line drawn once `built` (Dec 22, pushed, uploaded)

The pickup font has its own outline and shadow, so the eight extra black copies are gone and the line sits 1 point higher, matching Sean's picture of the game. Mod 0.7.11.

## Startup signal (Sean, Dec 22 2026)

### T138 Mod and app: startup signal probe `built` (Dec 22, committed, not pushed; Thor test in docs/thor-queue.md) (builder, Sonnet medium; mod, app, tests, docs)
- **Goal:** find out whether the app can learn that Isaac is loading, and how long before the title screen. Later feature, not now: Schoolbag holds black and blank parchment at launch and fades in the pale wall when the title screen appears.
- **Temporary test support:** to be removed or replaced by the real feature.
- **Mod 0.7.12:** once, as the mod is loaded (not at run start), one UDP datagram `schoolbag loading <version>` to 127.0.0.1:8090. LuaSocket in `pcall`; no `--luadebug` or any failure is silent. Non-blocking, no retries or callbacks; no main-chunk locals.
- **App (0.7.5):** listens there (loopback only) from app start, off the main thread, ignores other payloads, closes with the activity. About adds "Isaac loaded N s after opening · M s ago" (M ticks once a second while About shows), or "Isaac loading: not heard yet". Latest message only, in memory. No other change.
- **Acceptance:** `tools/check.sh all` passes; a `Render` still of About with no overlap; mod test for the send and the no-socket case. No push, upload or release.


### T139 Mod and app: startup signal diagnostics `built` (Dec 23, committed, not pushed; Thor test in docs/thor-queue.md) (builder, Sonnet medium; mod, app, tests, docs)
- **Why:** with mod 0.7.12 loaded, About still said "Isaac loading: not heard yet" after resuming a run (T138's Thor test). Cause unknown.
- **Temporary:** goes with T138.
- **Mod 0.7.13:** at load, record `os.time()` (guarded) and the send result (`sent` or a short error: require failure, no udp, sendto's nil,err, pcall error); keep the UDP socket open, closed by the next load so it does not leak across `luamod`; report both additively as `mod.loadedAt` and `mod.loadSend` (protocol 1). Silent without `--luadebug`; no main-chunk locals.
- **App (0.7.6):** keeps the latest of both from any state, also after the run ends; About adds under the T138 line "Mod loaded N s after opening" ("before opening" if negative) and "Early send: <result>" (long errors cut). Nothing before a state says so. Fits the parchment. No other behaviour change.
- **Acceptance:** `tools/check.sh all` passes; mod test covers the sent and failure strings; a `Render` still of About with a long error has no overlap. No push, upload or release.

### T140 Mod: bind the early send's socket `built` (Dec 23; Thor test in docs/thor-queue.md) (builder, Sonnet medium; mod, tests, docs)
- **Why:** on the Thor, T139's About line read "sendto: refused". Likely cause: in the game's LuaSocket `socket.udp()` has no OS socket until bound, so `sendto` is refused.
- **Temporary:** goes with T138.
- **Mod 0.7.14:** use `socket.udp4()` when present, else `udp()`; bind with `setsockname("127.0.0.1", 0)` (a failure reports "bind: <error>"), then `sendto`; same silent, `pcall` behaviour. No app change.
- **Also (mock-ups only):** launch fade, black and blank parchment to pale wall to drawing and icons; two GIFs in art `launch-fade-2026-12-23`, awaiting Sean's pick. No app change.
- **Acceptance:** `tools/check.sh all` passes; the mod test's socket refuses `sendto` before binding. No upload or build.

### T141 App: launch fade synced to Isaac's title screen; startup diagnostics removed `built` (Dec 23, pushed; Thor test in docs/thor-queue.md) (builder, Sonnet medium; app, mod, tests, docs)
- **Picks (Sean, Dec 23):** mock-up B (art `launch-fade-2026-12-23`), 2 minute fallback.
- **Fresh launch (activity created, not resumed):** #000000 and the blank parchment only. 8 s after the mod's datagram (port 8090), the pale wall fades in over 1500 ms, then the drawing and right-column icons over 600 ms. No datagram: the same fade 2 minutes after launch. A tap during the black starts it at once and does nothing else; no icon taps until the contents are in. Run start and end transitions unchanged.
- **A run state or the run-loading signal during the hold:** straight into the normal run behaviour (from the black). A later datagram outside a run (Isaac restarted): fade out with the run transition's timings, then black, 8 s, the same fade. Ignored in a run.
- **No redraws while holding** beyond the wake at the deadline. Controller hand-back unchanged.
- **Removed:** the About page's T138/T139 lines (About as before T138), `mod.loadedAt` and `mod.loadSend` (mod 0.7.15). The datagram send stays (bind before `sendto`), now in `docs/protocol.md` as a feature. The app works with mod 0.7.14.
- **Acceptance:** `tools/check.sh all` passes (`LaunchFadeCheck` covers hold, delay, progress, fallback, tap, run, restart, ignored in a run); `Render launch=<ms>` stills match mock-up B. No mod upload or build.


- T142 Map: mirror-room icon only once the room is entered `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T144 Map: beggars get the game's beggar face, apart from slot machines `built` (Dec 24, main chat; mod, app, protocol `left.beggars`), Thor test in docs/thor-queue.md
- T143 App: the mirror world's icon joins the passive run icons `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T145 App: the game's expanded-map rooms, marks clear of the outlines, no "+" (A1) `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T146 Mod and app: all 55 of the game's leftover icons (`left.icons`) `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T147 Mod: the Void's boss rooms sent as one cell, no boss ids `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T148 Mod: Jacob & Esau's trinkets, pocket items and names on the top screen, the game's fading, wider heart spacing (`mod.twinItemsOnTop`) `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T149 App: no header rows for the twins while the mod draws those up top `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## Golden bomb icon (Sean, Dec 24 2026)

### T150 App: the golden bomb is the 3DS bomb in gold `built` (Dec 24, pushed; Thor test in docs/thor-queue.md) (mechanical, Sonnet low; app, tools/artbundle, art repo, docs)
- **Pick (Sean, Dec 24):** mock-up B, art repo `tools/mockups/3dsplus/golden-bomb-size-2026-12-24` (ART-MOCK): the 3DS sheet's regular bomb recoloured, in the regular bomb's size and place. Why: the PC sprite is enlarged, so its pixels are 8.75 px beside the other icons' 3.5, and its body is 70 px wide beside the bomb's 59.5.
- **`tools/artbundle/cut_pickups3ds.py`:** `pk3_goldbomb` stays cell 3 of `pickups_thin.png` (region unchanged), but is now `pk3_bomb`'s cell of `hudpickups3ds.png` recoloured (RGB, alpha kept): 67,67,67 to 206,200,90; 51,51,51 to 144,104,24; 99,99,99 to 175,152,57; 151,151,151 to 255,255,255; the outline 8,0,0 as it is; clear pixels 0,0,0,0. The other four cells don't change. Update the docstrings that say it comes from the PC sheet.
- **Art repo:** run the changed `add_thin` on `art/`. Only `art/sheets/pickups_thin.png` may differ (restore `regions.json` if only its formatting did), and its pixels equal ART-MOCK/out/pickups_thin_B.png.
- **`core/Hud.java`:** `PK3_GOLDBOMB_ZOOM` goes; the golden bomb draws at `PK3_ZOOM`, `PK3_AT` {-12.5, -66.5} (the regular bomb's). Fix the comment above the PC-art entries. Giga bomb, poop and hearts stay as they are.
- **Docs:** CHANGELOG 0.7.6, App, Changed: "The golden bomb icon now matches the regular bomb's size and style." `docs/thor-queue.md`, In a run: a T150 line (new test build): with a golden bomb, the icon matches the regular bomb's size and place.
- **Acceptance:** `tools/check.sh app` passes; `Render <art> ART-MOCK/scripts/gold.json out.png map` equals ART-MOCK/out/B.png pixel for pixel, and `plain.json` equals out/plain.png. One local commit in each repo; no push.

## Boss bars never over the hearts (Sean, Dec 24 2026)

### T151 Mod: one boss bar per body, two half-width bars a row, never over the hearts `done, Thor test queued` (builder, Sonnet medium; mod, tests, docs)
- **Pick 4 (Sean, Dec 24, "Shift"):** where the bars would meet the hearts block (xN text, two rows, ghost form, HUD Offset) or Jacob & Esau's corners, the stack moves sideways only as far as the drawn pixels need (`boss_art.lua`, written by `tools/measure_boss_art.py`), otherwise centred; never lifted. Where two to a row don't fit, one 60-wide bar to a row (a lone bar shrinks to 60). Right in single player; for Jacob & Esau it goes left (up to 13 points with ordinary bosses), since Esau is on the right.
- **Built and checked** (`tests/check_boss_layout.lua`, views 426.67 and 480). Status icons are ignored if they alone stop a fit.
- **Left as they are (all need 18+ containers):** Gideon alone or with others (his bar covers the game's own, which can't move), up to 17.5 points; 12 or more bosses (426.67; 14 at 480) with 24 heart entries fit neither way, up to 15.6 points; 16 bosses with every status effect and 18 containers hang status icons 1 point off screen.
- **Built (Dec 24):** picks 1 to 3, checks in `tests/check_boss_layout.lua`. **Invariant not met:** extra-lives text, 12+ hearts, big icons (Mega Satan, Delirium, Dogma) and Jacob & Esau at 426.67x240 still cross; the picked layout has no room for it. Needs Sean on a fix.
- **Report (Sean, from the Thor):** two bars (Turdlet's second phase) cover the hearts; two Larry Jr.s drew six or seven bars across the whole width. He never wants a boss bar over the player's hearts.
- **Picks (Sean, Dec 24):** (1) one bar per body (EBB `Sorting = "Bosses"`); (2) with two or more bars, half-width (60) bars, **two to a row**, rows stacked upward, centred (mock-up A: art repo `tools/mockups/3dsplus/boss-bars-hearts-2026-12-24`, `out/larry.png`); (3) a body's bar keeps its dead segments in its maximum, so killing a segment never makes the bar rise. One bar alone stays 120 wide, as now.
- **Dead-segment rule:** a body's total counts every segment that died while part of it. Segments that leave for a new body (a split) leave the old total; the new body starts from what it has. Forget on room change, new run, HUD shown again.
- **Never edit `vendor/ebb/*`:** use `EBB_OVERRIDES` or a wrap in `main.lua`'s `bossBars` block (main chunk is near the 200-locals limit; keep it inside the function).
- **Invariant:** nothing the mod's bars draw (bar, icon with its offset, end deco, status icons, text) intersects the top hearts block, including its `xN` lives text, two heart rows, the ghost form and every HUD Offset step 0..10 (hearts move right with it; the bars don't). Screen 480x270 points. Compute the hearts block from `HEARTS_TOP`/`topSpots`, don't hardcode it.
- **Cases to run, all in a new or extended `tests/check_*.lua` that asserts the invariant from the recorded Render calls:** 1 to 16 separate bosses; segmented bodies (Larry Jr., Hollow, several lengths, 1 to 4 bodies, mid-fight split); Turdlet before and after splitting; bosses with `forceSegmentation` (they still draw a bar per part in "Bosses" mode: Gemini family, Heart/Mask of Infamy, Sisters Vis, Chimera and the rest listed in `bossbar_data.lua`); every entry with a special `barStyle` or large or odd icon offset or 64 px icon, paired with a second boss (and Mega Satan, Mother, Dogma, Beast, Delirium, Ultra Greed/ier); Gideon's own bar path (`handleGideonBar`), alone and with other bosses; champion colours; the classic fallback bar; Jacob & Esau (their top-screen hearts, trinkets and pocket items from the twins block are part of the invariant too). Wider art than its bar (skins) must be measured from the anm2 crops and pivots, not assumed.
- **Out of reach:** a separately installed Enhanced Boss Bars draws its own; leave that as is.
- If a case breaks the invariant and the picks don't settle the fix, don't invent a new look: report it. Also report the tallest stack reached (rows, points from the bottom).
- **Docs:** CHANGELOG 0.7.6, `### Mod 0.7.16`: plain bullets (Changed: one bar per boss body; Fixed: bars no longer cover hearts). `docs/thor-queue.md`: Turdlet phase 2, two Larry Jr.s (kill segments, watch a split), a multi-boss room.
- **Acceptance:** `tools/check.sh mod` passes, the new cases included; `python3 tests/check_workshop.py` passes; commit and push to `main`, mod CI green. No Workshop upload, no app build.

## Giga bomb with finer steps (Sean, Dec 24 2026)

### T152 App: the giga bomb icon has finer steps `built` (Dec 24, pushed; Thor test in docs/thor-queue.md) (mechanical, Sonnet low; tools/artbundle, art repo, docs)
- **Pick (Sean, Dec 24):** mock-up A, art repo `tools/mockups/3dsplus/giga-bomb-refine-2026-12-24` (ART-MOCK). Same size, place, colours and skull; only the blocky steps are refined. The other pickup icons stay as they are.
- **`tools/artbundle/cut_pickups3ds.py`:** `pk3_giga` stays the last cell of `pickups_thin.png` (region unchanged) but is drawn by a new function instead of `thin()`. Port `bomb(17, 16.5, 10.6, 6, 6, sku, x0, y0)` with its `disc` and `outline` helpers from ART-MOCK/scripts/g.py and draw.py; the skull (`sku`) is the skin (112) and dark (37) pixels within the skin pixels' box of `thin(pk_giga)`. Update the docstrings.
- **Art repo:** run the changed `add_thin` on `art/`. Only `art/sheets/pickups_thin.png` may differ (restore `regions.json` if only formatting did), and its pixels must equal ART-MOCK/out/pickups_thin_A.png. In ART-MOCK/README.md change "Picked: not yet." to "Picked: A (Sean, Dec 24), T152."; in `pickup-icons-uniform-2026-12-24/README.md` change it to "Picked: neither (Sean kept the current icons)."
- **No Java change.**
- **Docs:** CHANGELOG 0.7.6, App, Changed: "The giga bomb icon has a smoother, rounder edge." `docs/thor-queue.md`, In a run: "T152 (new test build): with giga bombs, the icon's edge looks round and clear of its number."
- **Acceptance:** `tools/check.sh app` passes; the pixel match above. One local commit in each repo; no push.


## Draw and erase updates (Sean, Dec 24 2026, 0.8.0)

- T153 App: the pencil has three modes, Fine, Bold and Shade `done`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T154 App: map drawings stay with their rooms and clear each floor `done`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
- T155 App: two-finger tap undoes the last stroke `done`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)



## Transformation counts (Sean, Dec 24 2026)

### T156 Mod: count transformation progress itself `built` (builder, Sonnet medium; mod, tests, docs)
- **Bug (Thor, Dec 24, mod 0.7.17):** `/watch` lists a nil method `GetPlayerFormCounter` (`formsInfo`), so `players[].forms` was always zeros and My Stuff! never showed a transformation. `tests/stub_isaac.lua` and `tools/readme_moment.lua` define the fake method, so checks passed. Likely also explains T84.
- **Keep:** protocol shape and number, app code, `items[]`. Undercount rather than guess (Sean told; an occasional low count is the working choice).
- **New block** between `collectibleIds` and `scanItems`: `run.formBook = (function() ... end)()` (no new main-chunk local). State: `started`, `saved`, `books[i] = { credit = {[id]=n}, pills = {[form]=n}, list }`, run-wide `lost = {[id]=n}`.
  - `formsOf[id]`, `isActive[id]`: built once on first `start()` from `collectibleIds()`. Form numbers by `ItemConfig` tag: TAG_GUPPY 0, FLY 1, MUSHROOM 2, ANGEL 3, BOB 4, SYRINGE 5, MOM 6, BABY 7, DEVIL 8, POOP 9, BOOK 10, SPIDER 12 (`cfg.Tags & ItemConfig[name] ~= 0`; several may apply). Also form 13 for ids 12 and 302. Active: `cfg.Type == enum(ItemType, "ITEM_ACTIVE", 3)`. A missing TAG constant, or no item with any tag, is a `problem(...)`; no numeric fallback. Confirm the constant names against the IsaacDocs `ItemConfig` page if reachable and say whether you did.
  - `change(i, p, id, d)`: nothing unless `started` and `formsOf[id]`. `plain` = player type 29 or 38 (Tainted Lazarus). `d>0`: `back = plain and 0 or min(d, lost[id] or 0)`; `lost[id] -= back`; `credit += d - back`. `d<0`: unless `plain`, `lost[id] += -d`; if `plain`, or the item is passive and the type isn't 21 (Tainted Isaac), `credit = max(0, credit + d)`; else credit stays.
  - `refresh(i, p)`: `K.NUM_FORMS` zeros; add credits via `formsOf`, then pills; form 0 +1 for each trinket slot (0, 1) holding 169 (Kid's Drawing) after masking the golden bit. Forms 0-13: `try(HasPlayerForm) == true` gives 3, else `min(n, 2)` (one reused closure, as `pillsInfo`). 14 and up stay 0.
  - `info(i)`: cached list, or zeros.
  - `pill(effect, p, flags)`: effect 9 (Puberty) adds 1 to form 11; effect 32 (One Makes You Larger) adds 1 to form 13. Player by `GetPtrHash`; ignore if no match; skip `UseFlag.USE_MIMIC` when that constant exists; then `refresh`.
  - `start()`: after a full scan, held = `run.players[i+1].counts`. No `saved`: credit = held for tagged ids. With `saved` `{id, c, h}`: `d = held - h`; `d<0`: `c = max(0, c + d)` (rollback, leave `lost`); `d>0`: the gain rule; tagged held ids not in `saved` get credit = held. Then `started = true`, refresh all.
  - `save()`: `{ players = { { credit = {{id,c,h},...}, pills = {{form,n},...} } }, lost = {{id,n},...} }`, arrays only, ids where `c` or `h` > 0. `reset()` clears all but the tag tables. `load(t)` validates types, sets `saved`.
- **Hooks** (each in `pcall`, report failures with `problem`): `resetRun` calls `reset`; `scanItems` calls `change(i, player, id, n - prev)` only where `n ~= prev`; `scanAllPlayers` calls `refresh` per player when `slice == SCAN_EVERY - 1` and started; `saveRun` sets `data.forms = save()`; `loadRun` calls `load(data.forms)` inside the seed-match block; `start` runs after the full `scanAllPlayers()` in `MC_POST_GAME_STARTED` and in the mid-run pick-up in `MC_POST_RENDER`; `MC_USE_PILL` takes `(_, effect, player, flags)` and calls `pill` in its own `pcall`. `playerInfo`: `forms = run.formBook.info(i)`; delete `formsInfo`.
- **Precondition to check:** `scanItems` must see held actives (`GetCollectibleNum(id, true)`); if it can't for actives, also read the `GetActiveItem` slots.
- **Docs and version:** `docs/protocol.md` `forms[]` row (counted by the mod; 3 = transformed; 14+ always 0). Mod 0.7.18 in `main.lua`, `metadata.xml`, `tests/check_ebb.lua`. CHANGELOG: under `## 0.8.0` add a `### Mod 0.7.18` block, Fixed: "Transformations now show on My Stuff! once you have something toward one." Follow the release-notes checks. `docs/thor-queue.md`: "Mod 0.7.18: as Magdalene holding Guppy's Head, Guppy shows 1; swap it away, still 1; quit and continue, still there; /watch lists no form calls and no item-tag problem."
- **Acceptance:** no `GetPlayerFormCounter` left in `mod`, `tests`, `tools`. Stub gains `ItemConfig.TAG_*`, `Tags`/`Type` on a few items, `HasPlayerForm` reading `W.forms`. `tests/check_mod.py` expects 16 forms, zeros for untagged items. New `tests/check_forms.lua` (wired into `tools/check.sh mod`): active at start counts 1; swapped away and re-picked still 1; passive gain 1, duplicate 2, both lost 0, one regained 0; Tainted Isaac keeps a lost passive; Kid's Drawing +1/-1, golden +1; Puberty twice = form 11 at 2; Larger pill plus item 12 = form 13 at 2, form 2 at 1; count 3 without `HasPlayerForm` = 2, `HasPlayerForm` true at 0 = 3; exit/continue keeps swapped-active credit and pills; other seed or save without `forms` uses held items; new run resets; Jacob drops a passive and Esau takes it, neither credited; Tainted Lazarus flip and back equals held; missing `ItemConfig` or `HasPlayerForm`: no crash, listed in `problems`/`misses`. `tools/check.sh mod` passes. One local commit; no push, no upload.


### T157 Mod: the no-achievements icon without REPENTOGON `built` (Sean, Dec 24; mechanical, Sonnet low; mod, tests, docs)
- **Why:** `passives.achievementsOff` comes only from REPENTOGON's `Game():AchievementUnlocksDisallowed()`, so the app's crossed-out trophy (`pa_noach`, already in the app) never shows on the standard game. No app change.
- **`fast.passives` in `mod/schoolbag/main.lua`:** call the REPENTOGON method only if `game.AchievementUnlocksDisallowed` exists (so it no longer shows in `/watch`'s misses); a boolean it returns is used as before and nothing else applies. Without it, using `try` and vanilla calls: `game.Challenge > 0` gives `true`; else `game:GetSeeds():IsCustomRun() == true` and `game:GetSeeds():CountSeedEffects() == 0` gives `true` (a typed seed with no special effect); every other case, including a missing call, leaves the field out (never send `false`, never guess). Update the comment there.
- **Tests:** stub gains `IsCustomRun` and `CountSeedEffects` driven by `W`. `tests/check_passives.lua`, without the REPENTOGON method: plain run left out; challenge true; typed seed true; seed with an effect left out; missing `CountSeedEffects` on a seeded run left out, no crash; no miss naming `AchievementUnlocksDisallowed`. With the method, the existing cases stay.
- **Docs and version:** `docs/protocol.md` `achievementsOff` row (REPENTOGON's answer; without it `true` for challenges and plain typed seeds, else left out). Mod 0.7.19 in `main.lua`, `metadata.xml`, `tests/check_ebb.lua`. CHANGELOG under `## 0.8.0`: new `### Mod 0.7.19` above 0.7.18, Added: "The crossed-out trophy icon now shows in challenges and seeded runs without REPENTOGON." and the 0.8.0 "Needs the Schoolbag mod" line to 0.7.19. `docs/thor-queue.md`: "Mod 0.7.19: the trophy icon shows in a challenge and in a typed-seed run, not in a normal run; after quit and continue of the seeded run it is still there."
- **Acceptance:** `tools/check.sh mod` passes. Mark `built`. One local commit; no push, no upload.

## HUD gaps: the map (Sean, Dec 25 2026, 0.8.0)

### T158 Mod and app: treasure crowns, minecart room, floor map effects, Greed Restock `built` (Dec 25, main chat: project agents weren't loaded; verifier check) (mod, app, protocol, art repo, tests, docs)
- **Mod 0.7.21:** `rooms[].crown` `"red"` (`FLAG_DEVIL_TREASURE`) or `"silver"` (Greed, treasure room away from grid index 85, as MinimapAPI); `rooms[].red` for Red Key rooms (not drawn until Sean picks a look). `passives.maps` treasure/blue/compass also true from the floor's effect flags; restock always true in Greed; maps still left out under Curse of the Lost.
- **App:** crown icons on treasure rooms; Mines II (stage 4, or 3 with the Labyrinth, alternate path) normal room of subtype 10 shows the minecart icon once entered. Art: `tools/artbundle/cut_roomicons.py`.
- **Acceptance:** `tools/check.sh all` passes; an older mod's state draws as before; additive protocol; `Render` shows the three icons; nothing hidden by the game is revealed.
- **Waiting on Sean:** red rooms (A/B/C), keyholes (A/B), Compass-only rooms (A/B): art repo `tools/mockups/3dsplus/map-looks-2026-12-25/`.

### T159 Mod and app: red rooms, locked-room keyholes, Compass-only dark squares `built` (Dec 25) (mod, app, protocol, tests, docs)
- **Picks (Sean, Dec 25):** red rooms full red (the mod already sends `rooms[].red`; multiply the room's art by 1, 0.25, 0.25 as MinimapAPI does); keyhole full-size on locked rooms; a room known only from the Compass or Blue Map sits on a solid dark square. Mock-ups: art repo `tools/mockups/3dsplus/map-looks-2026-12-25/`.
- **Acceptance:** matches the picked mock-ups in a `Render` still; only what the game's own map shows is sent; older mod draws as before; `tools/check.sh all` passes.

## HUD gaps: pocket actives (Sean, Dec 25 2026, 0.8.0)

### T160 App: the pocket active above the trinkets `built` (Dec 25) (builder; app, tools/check.sh, docs)
- **Pick (Sean, Dec 25):** item 4 of `spec-hud-gaps.md`, mock B (art repo `tools/mockups/3dsplus/hud-gaps-2026-12-25/`): in the left column above the trinkets, the card column unchanged, the charge bar on the LEFT of the item, every item fitted by its own drawn size. The spec's "pocket list" merge was for mock A and is not built.
- **Built:** `core/PocketActive` (slot 2, else 3; no mod or protocol change, the mod already sends them). 5x, stepping to 4x or 3x only when the item and bar don't fit the column or the room between pickups and trinkets; no bar when `maxCharge` is 0; white outline when charged. Not for Jacob & Esau.
- **Acceptance:** `PocketActiveCheck` (every item picture, 3 and 4 pickup rows and Tainted ???'s poop queue, highest trinkets); `Render` stills; `tools/check.sh all` passes. Stills: art repo `tools/mockups/3dsplus/pocket-bag-2026-12-25/`.
- Both pocket slots filled (a Dice Bag die beside a character's own): T165.

## HUD gaps: the rest (Sean, Dec 25 2026, 0.8.0)

Spec and picks: `spec-hud-gaps.md`; mock-ups in art repo `tools/mockups/3dsplus/hud-gaps-2026-12-25/`, built stills in `hud-built-2026-12-25/`.

### T161 Mod: the other form's hearts, and Tainted Magdalene's pulse `built` (builder; mod, tests, docs)
- **Items 7 (pick A) and 8.** Forgotten/Soul: the other form's row, 45% opacity, under the player's (`twins`, `buildTop`, `topSpots`); shields and `xN` stay after the first row. Tainted Magdalene: filled red hearts past 2 (3 with Birthright) and filled bone hearts at 0.65 +/- 0.2 over 1.2 s, never rotten or eternal. No protocol or app change; mod stays 0.7.21.
- **Acceptance:** `check_hearts.lua` covers both; `tools/check.sh all` passes.

### T162 Mod and app: the books behind the active, Duality, the victory lap flag `built` (builder; mod, app, protocol, art repo, tests, docs)
- **Items 10 (pick A), 13 (pick A), 11.** Mod 0.7.21 sends `players[].book` (`virtues`, `belial`, `both`); the app draws the game's book at full size behind slot 0. With Duality (498) held by anyone, Notes draws `stat_duality` and devil + angel as one number, changes tracked under `deal`. `pa_victorylap` when `run.victoryLap` > 0. Art: `cut_hudactives.py`, `cut_passive.py` (now reads `Visible="True"` too).
- **Acceptance:** `check_passives.lua`, `PassiveCheck`, `StatsCheck`; `Render` still; `tools/check.sh all` passes.

### T163 Mod and app: smelted trinkets and Tainted Isaac's slots on My Stuff! `built` (builder; mod, app, protocol, tests, docs)
- **Items 12 (pick A) and 6 (pick A, no `next` marker).** Mod 0.7.21: `players[].smelted` (every trinket id asked with `HasTrinket(id, true)`, a tenth each update, held ones skipped) and, for type 21, `players[].slots` (pickup order without actives, quest items, 619, 656). App: smelted trinkets are their own cells after the items (panel with the pickup line); with `slots` the grid is the slots, 4 to a row, smelted after them, opening on the slots.
- **Acceptance:** `check_passives.lua`, `ItemsCheck`; `Render` still; `tools/check.sh all` passes.

### T164 Mod and app: actives whose picture changes, the "now" ones `built` (builder; mod, app, protocol, art repo, tests, docs)
- **Item 9, "now" rows only (no probe).** Everything Jar 720 (frame 1 + charge, to 12), Flip 711 (frame 1 for player type 38), Mama Mega 483 (1 with a golden bomb), Necronomicon 35 (mod 0.7.21 sends `actives[].powered` with `HasPlayerForm(15)`). `cut_hudactives.py` writes `items/<100000 + id*100 + frame>.png`; `core/ActiveLook` picks. Smelter, Breath of Life, Jar of Wisps and Glowing Hourglass wait for a probe.
- **Acceptance:** `check_passives.lua`, `PocketActiveCheck`; `Render` still; `tools/check.sh all` passes.

### T165 App: the Dice Bag's die under the pocket active `built` (builder; app, docs)
- **Pick (Sean, Dec 25):** mock B, art repo `tools/mockups/3dsplus/second-pocket-2026-12-25/`. Slot 3 (single-use) beside slot 2 is stacked under it at 3x; the item steps down only when the pair doesn't fit. Slot 3 never has a bar (the mod sends the die's `maxCharge`; the app ignores it) or a charged outline, alone too.
- **Under the very highest trinkets** (one pair in about 30,000 for Tainted ???) both don't fit at the smallest sizes; the die then laps over the item's foot.
- **Acceptance:** `PocketActiveCheck`; `Render` still; `tools/check.sh all` passes.

### T166 Mod: Tainted Cain's bag contents on the top screen `built` (builder; mod, tests, docs)
- **Sean, Dec 25:** the bag's contents on the top screen at the game's own spot, contents only (no arrow, result or bag icon; their space left). Measured from his screenshot (art repo `tools/mockups/3dsplus/pocket-bag-2026-12-25/`): slot centres 127/115/103/91 points from the right, 27 and 15 from the bottom at HUD Offset 10, moved with HUD Offset like Esau's corner. `ui_crafting.anm2` `Idle`, frame 0 for an empty slot.
- Only for Tainted Cain holding the bag, and only while the game's HUD is hidden (never with a full or unsure bag, or in co-op). No protocol or app change.
- **Acceptance:** `check_bag_hud.lua`; still over the screenshot; `tools/check.sh all` passes.

## New menus: Settings, Help, About and Performance (Sean's picks, Dec 25 2026, 0.8.0)

Twelve picked stills and the decisions: art repo `tools/mockups/3dsplus/menus-final-2026-12-25/` (`README.md`, `out/`). The code that drew them is in `settings-tune-`, `help-tune-`, `about-tune-` and `performance-tune-2026-12-25/scripts/` beside it: throwaway, so port the positions, not the classes. Nothing here is built.

**Order:** T167 first (the two Thor checks; mod only). T168, then T169, T170, T171 need nothing from the Thor. T172 and T173 wait. Release the app tickets together, not one by one.

**Common to T168 to T173 (each brief relies on this):**
- 1240 x 1080 points. Page headers centre on x 600, everything else on **x 606**; left and right text limits 230 and 982.
- Names are pictures cut from the game's menu words, at 4x, never typed text. Sentences are Tempesta (`Face.NUMBER`) at 52, small rows at 39. No other sizes. Menu text is English only, as today.
- No Back button anywhere: the lit icon steps up a level (`Pages.up`). A row with a pointer is a link, and its whole row is the tap target, at least 100 high.
- No picture closer than 40 to the parchment's drawn edge, no header doodle closer than 32 (measure with `menus-final-2026-12-25/scripts/margins.py`).
- **Matching a still:** `Render` uses the same painter as the mock-ups, so a page rendered with the still's data differs from it only in the wall's doodles, if they are dealt differently. Compare by pixel, and explain any other difference.
- **Draw with `core/Menu.java` (T168, built).** `cover("...")` paints out the parchment's doodles; include `r` instead of the mock-ups' flat tan rectangle at x 956. `header` has a second form for doodles at different heights (About). `Menu` takes no taps: each page adds its own.
- States nobody drew (named in each ticket) follow the drawn ones. Render them and show Sean before release.
- Changes go in `CHANGELOG.md` under 0.8.0 `### App`; no version bump (0.8.0 isn't released).

### T167 Mod: the two Thor checks, restart while paused and the game's language `built (Dec 25), uploaded (Dec 25); Thor test in docs/thor-queue.md`, first (builder, Sonnet medium; then verifier: protocol; mod, protocol, tests, docs)
- **Why:** the R Key button (T173) needs a restart the mod starts while the game is paused. T110's Select + X never restarted, and it isn't known whether the buttons or the command failed. Dropping Banner language (T172) needs the game's own language. One Workshop upload and one Thor visit should answer both.
- **Language:** `options.language`, the string from `Options.Language`, read like the others in `fast.options` but accepting only a non-empty string (`readOption` takes only numbers). Anything else: left out, and `problems` says `options.language can't be read (<type>)`. `/watch` shows it on the gamma line.
- **Restart:** `POST /restart`, no body. In a run with `signals.pauseScreen()` true it queues the restart and answers `200 ok`; otherwise `409 not paused`. It uses the existing `signals.runRestart` (render callback, `Isaac.ExecuteCommand("restart")`). Keep `runRestart` ahead of `serve()` in the callback, so the answer leaves a frame before the restart. `POST /restart?when=resume` (test only) queues it for the first render frame the game is no longer paused.
- **State:** `mod.canRestart: true`, always sent (T173 shows the key only when it's there). Test only: `restartTest` = `when`, `ran` (did the command run), `ok`, `result` (what `ExecuteCommand` returned, or the error, shortened), `newRunFrames` (render frames until a new, not continued, run started; absent if none did). It must survive the restart.
- **`/watch`:** buttons "Restart now" and "Restart on resume", and a line with the last `restartTest`. The app's live view hides `h1`, `label`, `p` and `details` and turns all text white, so put them outside those, with a black background and a white border. The released app (0.7.7) has the live view, so no app build is needed.
- **Leave alone:** Select + X (T110), so the test also shows which half failed. The foreign-page `403` rule covers the new path too. No app change. `protocol` stays 1.
- **Mod 0.7.22:** `VERSION`, `metadata.xml`, and a `### Mod 0.7.22` block under 0.8.0 (Added: the app can now learn the game's language). `docs/protocol.md`: the endpoint and the fields, test-only ones marked.
- **Acceptance:** `check_options.lua` (string, empty, number, missing); `check_restart.lua` (paused: one command, after the answer; not paused or no run: 409 and no command; resume: runs once, on the first unpaused frame; two quick posts: one command); `check_net.lua` (a foreign page gets 403 on `/restart`); `tools/check.sh mod` passes. The upload is public, so only when Sean types `/modupload`.
- **What the answers mean:** *Restart now* works: T173 as drawn, and T110's fault is the buttons. Only *on resume* works: the key would act after unpausing, so back to Sean. Neither: no R Key, the paused page keeps its two settings, and T110's combo goes too. Language missing: Sean decides whether Banner language stays.

### T168 App and art: the menu words and the shared page pieces `done` (Dec 25, pushed) (builder, Sonnet medium; tools/artbundle, art repo, app, app/dev, docs)
- **Art:** new `tools/artbundle/cut_menuwords.py`, called from `build_bundle.py` like the other cuts, writing `sheets/menuwords.png` and `mw_*` regions. Port the letter boxes and `word()` from `performance-tune-2026-12-25/scripts/game_words.py` (the newest copy) and the ON, OFF and pointer cuts from `settings-tune-2026-12-25/scripts/tune_assets.py`. Only what the finals use, each `tw_x` becoming `mw_x`: hud, bg, on, off, dyn, dirt, pale, cur, hold; setup, controls, problems, tap, select, pause, twof, redc, offline, stuck, oldmod, lag; bag, credits, thegame, inspired, bossbars, ai; themod, theapp, details, tally0 to tally10. Also `mw_btn_select` (`mk_select`: `buttons.png` 168,111 to 184,122, trimmed) and the R Key with its shadow, `mw_rkey` and `mw_rkeys` (`rkey.py`: item 636 trimmed, and its silhouette in black at 88/255).
- **Plain parchment:** region `paper3ds_plain`, the parchment with its printed doodles painted out (`assets.py` in `menus-60-2026-12-25/scripts`, "paper without its doodles"), plus the leftover stub that shows at screen x 956 to 1008, y 484 to 528. The doodles are named s, n, c, d, r, l, b in `MK.clean`; a page covers only those its text would cross.
- **App:** new `core/Menu.java` with what every page shares: `header(title, left, right, gap, y)` (`Face.TITLE` 140, tracking 140/32, line top 128, INK_1; doodles at 4x), a word standing on a base line or centred on a middle, the pointer (its left edge 60 left of a choice, 72 left of a named link, 66 left of a sentence link), sentence, wrapped paragraph, tick, cross, the dotted leader, the dark `--luadebug` chip, the map-room tile, and "cover these doodles". Port from `MK` and `MGame`. `Pages.java` keeps the routing.
- **Colours** go in `Style` (`StyleCheck` fails on any elsewhere): the chip's 2A2022 and the cross and bad-verdict red 7A0000, the red with a contrast floor of 4.5 on paper.
- **No visible change:** no page uses any of this yet.
- **Acceptance:** each `mw_` picture is pixel-identical to the mock-up scripts' own output; a new `MenuCheck` finds every region and draws every helper; `tools/check.sh app` passes; `Render` stills of today's pages are unchanged. Art repo pushed before the app commit.

### T169 App: Help, with Set up, Controls and Problems `built` (Dec 25), pushed (builder, Sonnet medium; app, app/dev, docs)
- **Stills:** `help.png`, `help_set_up.png`, `help_controls.png`, `help_problems.png`. Source: `menu3D`, `setup`, `controlsD`, `problemsD` in `help-tune-2026-12-25/scripts/MHelp2.java`. Header doodles `sc_coin` and `sc_xface`, y 212, out from the title by min(90, 600 - half its width - 272).
- **Pages** (`Ui.settings`): `help`, and new `setup`, `controls`, `problems`. All light the Magic 8 Ball.
- **Help:** three links at y 312, 532 and 752 (name's base +60, line's top +80). Set up shows a green tick and "Done" when every step is done; Controls "What the taps and buttons do"; Problems "Fixes, and performance".
- **Set up:** 1 "Subscribe to Schoolbag on the Steam Workshop." 2 "In GameNative, add this to Isaac’s Exec Arguments:" and the `--luadebug` chip. 3 "In Cocoon, make Schoolbag Isaac’s companion app." Each with its state from today's `stepsDone` (unchanged: 1 and 2 once the mod has been read, 3 always).
- **Controls**, five rows of 139 from y 286 (picture centred on x 300, words from x 388): Tap (item 467) "Read an item or an icon"; Select (`mw_btn_select`) "See the whole floor"; Pause (`gamekid`) "Shows the Settings icon"; Two fingers (467 twice) "Undo, while you’re drawing"; Red corner (a treasure room tile with the Map's red mark) "Something’s left in that room".
- **Problems:** Offline, link "Check Set up"; Stuck buttons "Tap the top screen once."; Old mod "In Manage Workshop, untick Schoolbag, save, tick it, save."; Lag, link "Check Performance".
- **Going up:** Controls and Problems to Help; Set up to the page that opened it (Help or Problems); Performance (`perf`) now to Problems, lighting the 8 Ball. The Stop Watch no longer replaces About's icon: remove `iconItem`'s swap.
- **Not drawn:** a step not done: the red cross and "Not yet", on Set up and beside Set up on Help.
- **Acceptance:** the four pages match their stills; `WelcomeCheck` covers every link, every way up, the lit icon and both states of the steps; opening Help still sets `firstDone`; `tools/check.sh app` passes.

### T170 App: About and Credits `built` (Dec 25), pushed (builder, Sonnet medium; app, app/dev, docs)
- **Stills:** `about.png`, `about_credits.png`. Source: `front` and `credits` in `about-tune-2026-12-25/scripts/MAbout2.java`. Header doodles `sc_smile` (y 206) and `sc_guy` (y 220), 90 out from the title.
- **About:** the Schoolbag (item 534) at 8x centred on 606, 366; its name on base 546; "App <version> · Mod <version>" (`?` until the mod is read) at 562; tick and "Connected to the mod" at 634; a pencil rule at 730; "Unofficial and fan-made. GPL-3.0." at 758; link Credits, middle 884.
- **Credits** (new page `credits`, goes up to About, lights the Polaroid): The game (item 105) "Art and words © Edmund McMillen and Nicalis"; Inspired by (381) "isaac-hud and Eden Duo"; Boss bars (a boss room tile) "Enhanced Boss Bars by wofsauge (MIT), sprites by Blind and Ferry"; Made with AI (95) "Claude by Anthropic". The boss bars wording is a licence credit: never shorten it.
- **Goes:** "Measure performance" and its icon (Performance opens from Help's Problems), and the "Mod answering" line.
- **Not drawn:** "Not connected to the mod" with the red cross.
- **Acceptance:** both pages match their stills; `WelcomeCheck` covers Credits, the way up, both connection states and that About has no Performance link; `tools/check.sh app` passes.

### T171 App: Performance and its Details `built` (Dec 25), pushed (builder, Sonnet medium; app, app/dev, docs)
- **Stills:** `performance.png`, `performance_busy.png`, `performance_details.png`. Source: `a` and `groups` in `performance-tune-2026-12-25/scripts/MPerf.java`. "Performance" has no header doodles; "Details" has Help's, at 90.
- **Performance:** The mod: the game's ten volume bars (`mw_tally<n>`, 6x, middle 420), n = the mod's cost out of 16.7 ms in tenths, rounded, 1 to 10; the verdict at 482; "<n> ms of each 16.7 ms frame" at 544 (whole ms, at least 1). The app: "Drawing smoothly", or "Drawing slowly" from 16 ms a frame (today's rule on About), at 712; "Battery 78%, 31 °C" at 774. Link Details, middle 906.
- **Verdicts and limits stay** (`modCostMs`, `verdictLevel`): Light on the game, green with a tick; Noticeable, INK_1 with no mark; Busy right now, red with a cross.
- **Details** (new page `details`, goes up to Performance): rows at 39 with a dotted leader, 51 apart, in the wording and number format of the still. "Slowest part: <name>" (over 2 ms, `slowestPart`) ends the mod's rows, and Controller (when known) the app's. With either, rows are 44 apart, so the last line stays above y 990. Charging is no longer shown, as drawn.
- **Battery:** `HudView.readBattery` runs only while `ui.settings` is `perf`: add `details`.
- **Not drawn:** before the first numbers, no marks lit and "Measuring..." in INK_2 for the verdict; Noticeable; Drawing slowly; no battery reading (leave the line out); Details with all eleven rows.
- **Acceptance:** the three pages match their stills (extend `Render`'s `perf=` samples to the still's numbers); `WelcomeCheck` keeps its limits and adds the bars at 0.3, 1, 6, 16.7 and 40 ms; `tools/check.sh app` passes.

### T172 App: the new Settings, and banners in the game's language `needs evidence` (T167's language) (after T168) (builder, Sonnet medium; app, app/dev, docs)
- **Stills:** `settings_between_runs.png`, `settings_paused.png` (without the key: T173). Source: `row`, `top`, `between` and `key` in `settings-tune-2026-12-25/scripts/MRun.java`.
- **Two settings, every choice in sight.** Game HUD: On, Off (On is today's `hideHud` false). Background: Dynamic, Dirt, Pale (`bgMode`). The pointer and full ink mark the one in use, the rest are the same ink at 68%; words never move when the choice does. Tapping a choice sets it (targets meet halfway between neighbours, at least 100 high). Saved values and defaults are unchanged.
- **Places:** between runs, names on base 392 and 614, choices' middles 460 and 668. Paused with the key, 346, 406, 560 and 612; paused without it (T173 not built, or an older mod), the between-runs places. The clock stays.
- **Header as picked, paused too (Sean, Dec 25):** star, title and moon stay where the stills have them. The active is drawn over the page, as today, so a wide one covers the star (123 of 170 actives, one held) and 5 reach the title. That is accepted: don't move, shrink or hide anything for it.
- **Banner language goes:** the row, the Language page (`language`, `Ui.runLang`, `tabLanguage`, `LANGS`) and the saved `language`. The app uses `options.language` from the mod, else the Thor's language (`App.language("auto")`). When it differs from the words loaded: load those, send them again (`resendWords`), and save it so the next launch starts right. The game's codes are unconfirmed: the app has en, es, de, fr, ru, ja, ko, zh; expect `jp` and `kr` for Japanese and Korean, and accept both spellings.
- **Docs:** `README.md` (Settings, and each "Hide the game's HUD"), `docs/backgrounds-settings.md` section (e), `docs/protocol.md` where it names the setting.
- **Acceptance:** both pages match their stills, bar the key; `Render` can draw the paused tab (`Paused.java` beside `MRun.java` shows how); `TabsCheck` and `WelcomeCheck` lose the language list and gain every choice's tap; a check covers each language code, an unknown one, none, and a change between runs; `tools/check.sh app` passes.

### T173 App and mod: hold the R Key to restart `needs evidence` (T167's restart) (after T172) (builder, Sonnet medium; then verifier: protocol; app, mod, app/dev, tests, docs)
- **Stills:** `settings_paused.png`, `settings_paused_key_held.png`, and the motion in `Schoolbag Settings G7 key press.gif`. Source: `whole` and `key` in `MRun.java` (G7a).
- **Look:** a pencil rule at y 686 (x 230, 752 wide). The key (`mw_rkey`) at 8x, top 726, with `mw_hold` 28 to its right, middle 812, the pair centred on 606; the shadow (`mw_rkeys`) 8 right and 24 down. Pressed, the key drops 8, 16, 24 onto its shadow, 40 ms a step, and keeps its shape; let go, it comes back the same way. No fill, no other sign.
- **Hold:** 1 second from touch-down on the key or its words, then one `POST /restart` off the UI thread, with a buzz. Nothing is sent if the finger lifts early or slides off, a second finger lands, or the pause ends. The key stays down until the finger lifts and never fires twice. If the mod answers anything but 200, or nothing, the key just comes back up. Build on `LongPress`; the time line's own hold still works.
- **Shown** only while paused and only when the mod sends `mod.canRestart`.
- **After it:** the new run arrives as any other does (Map tab). A run on a typed seed restarts with the same seed, which the app doesn't see as new; the pause ending still leaves Settings.
- **Replaces Select + X** (assumed from `state.md`; Sean to confirm): remove T110's hold (`signals.watchRestart`), its tests and the README's line, but keep Select ignored while paused. Also remove `restartTest`, `?when=resume` and the two `/watch` buttons. The next mod version; the CHANGELOG says how to restart now.
- **Acceptance:** both stills match; a check covers 0.99 s and 1.00 s, sliding off, a second finger, the pause ending mid-hold, one post per hold, and no key with an older mod; `check_restart.lua` updated; `tools/check.sh all` passes. Thor: it restarts, and a quick tap doesn't.

### T174 App: hand-drawn vertical dividers (Sean, Dec 25) `built` (mechanical, Sonnet low; app, CHANGELOG, docs)
Sean picked mock A (`schoolbag-art`, `tools/mockups/3dsplus/vertical-dividers-2026-12-25/`; `scripts/A.diff` is the exact drawing).
- In `core/Hud.java`, beside `pencil`, add `static void pencilDown(Painter p, float x, float y, float h, int ink)`: the vertical form of the long-stroke pencil. Lengths {1.1, .85, 1.05, .9, 1.15, .95}, offsets {1,0,2,1,0,2} times 2 added to x, n = max(3, round(h/48)) strokes filling h exactly, each `Style.UNIT` (4) wide. Match A.diff: left edge = centre - 3 + offset*2.
- Use it for all three straight vertical dividers, passing the centre x, same top, height and ink as today: `TabItems.divider` (item and transformation panel), the Jacob and Esau line in `TabItems.drawTwins`, and the one in `Chances.two` (centre CX).
- CHANGELOG, under 0.8.0 App, Changed: "Vertical dividing lines are now a little uneven and hand-drawn, like the horizontal ones."
- Accept: `tools/check.sh app` passes; a `Render` still of `items main en open` matches A's divider; stills of Items and Notes for Jacob and Esau show the new lines clear of content. No other change.
- Commit and push to `main`.

### T175 Mod: the transformation banner while the HUD is hidden `built` (Sean, Dec 25) (builder, Sonnet medium; mod, tests, docs)
- **Why:** while Schoolbag hides the game's HUD, the mod redraws the floor, item, card and pill banners (`showBanner`, `main.lua`) but not the one the game shows when a player transforms. Not yet seen on the Thor: that the game's own is hidden.
- **Want:** when `player:HasPlayerForm(f)` turns true during a run, show the transformation's name through `showBanner` (name only, no description), in the game's language, the same text the game's own banner uses. Forms in `playerforms.xml`: 0 to 13 and 15. Each player (co-op, Jacob and Esau).
- **Not** on the first look at a player: a continued run, a save-and-quit, or the mod loading mid-run must not replay it. A form lost and regained (e.g. a swapped or rerolled item) may show again, as the game would.
- It takes the spot over the third item's own banner, as the game does. Call `reminderStepAside()` like the other banners. The HUD-shown case is already handled by the banner drawing path (never drawn twice); check that it is.
- How the name is resolved: find out how `readable` turns a `#KEY` into text and use the game's own strings; don't invent an English table if the game can give it. If it can't, say so.
- `main.lua` has little room for new main-chunk locals: put this inside a function or an existing block.
- Mod 0.7.23 (`main.lua`, `metadata.xml`, `tests/check_ebb.lua`). CHANGELOG, under `## 0.8.0`: `### Mod 0.7.23` block, Fixed. `docs/thor-queue.md`: one line to check the banner appears once, HUD hidden and HUD shown, and not on continue.
- **Acceptance:** `tools/check.sh mod` passes with a test for: the banner on gaining a form, none on the first look (continued run), none while already transformed. `tests/check_workshop.py` passes. Commit and push to `main`; **no** Workshop upload.


## Transformations on My Stuff! (Sean, Dec 25 2026)

### T176 App: the new transformation section and Items page layout `built` (builder, Sonnet medium; app, art repo, docs)
- **Approved look (Sean, Dec 25):** art repo `tools/mockups/3dsplus/transformations-g-variants-2026-12-25/`: `out/balance-1.png` to `balance-4.png` are the target (state 2, with the "Nothing yet!" note, over state 1). `scripts/bal.py`, `scripts/duo.py`, `scripts/core-vs-mock.diff` and the costume composer `scripts/make.py` give the exact positions and sizes. The scripts are throwaway: match the stills, write clean code.
- **Art first:** new `tools/artbundle/cut_forms.py` (wired into `build_bundle.py`, uses `--characters`) adds to the bundle: a figure per form 0-13 and 15 (Isaac wearing that transformation's costume) and three pips (empty, filled, done) made from the game font's letter O (`duo.py` `opip`, style P1: done = gold centre with a glint). Run it on `schoolbag-art/art`, commit and **push schoolbag-art before the app push**. No game art in this repo.
  - Stompy (13) and Necromancer (15) have no costume art: use plain Isaac. Look at the Seraphim figure: it came out faceless in the mock composer. Fix it if the costume files show how, else say so.
- **Shelf** (one player): figures full colour with gold pips once transformed, otherwise about 35% alpha with filled/empty pips. 1: big, centred as a group, name and pips to its right. 2: two of those side by side, smaller. 3 and 4: columns with figure, smaller pips, name under. More than 4: "+" pages by 4 as now, placed so it overlaps nothing. No item icons or "N/3" on the shelf. Tapping a form still opens today's panel.
- **Order:** forms keep the order they first appeared in during the run (per player, in `Ui`; a form that drops to 0 leaves; new run resets). After an app restart, today's sort is the starting order.
- **Page:** title higher, wider columns centred on the parchment (x 612), rows spaced wider with no shelf; still 15 items a page with the shelf and 20 without. Page arrows hidden when there is one page. No items and no forms: "Nothing yet!".
- **Leave as they are:** Jacob & Esau's page and shelf, the right-hand panel's content, Tainted Isaac's slot page. Shared constants may affect them: give them their own where needed and look at a still of each.
- **Docs:** CHANGELOG `## 0.8.0`, `### App`, Changed. `docs/thor-queue.md` one line. Mark `built`.
- **Acceptance:** `tools/check.sh app` passes, with a check for the fixed order. `Render` stills (`heartsOnTop` true) for empty, a few items, 20 items, 1, 2, 3, 4 and 6 forms with a full grid, the tapped panel, Jacob & Esau and Tainted Isaac: nothing overlaps (arrows, names, timer). A state with all-zero `forms` shows no shelf. Stills and notes saved under the mock-up folder's `built/`. Commit and push to `main`; no release.

### T177 App: Jacob and Esau's shelf, Stompy and Necromancer figures, even gaps `built` (builder, Sonnet medium; app, tools/artbundle, art repo, docs)
- **Approved look (Sean, Dec 25):** art repo `tools/mockups/3dsplus/transformations-twins-2026-12-25/`: `out/E1-*.png` (with `E1-full-*`) are the target (J1, F1, E1), and `out/P1.png` for the brothers' paging, which replaces the "+" in the E1 stills (`scripts/plus-vs-core.diff`, `plus.py`). `scripts/even-vs-core.diff` has the positions and sizes, `scripts/regions.py` and `cand.py` the two figures. The scripts are throwaway: match the stills, write clean code, no system properties.
- **Art first:** in `tools/artbundle/cut_forms.py`, Stompy (13) wears `302_leo` and Necromancer (15) wears `character_b15_theforgotten` (same layer order as the other costumes); fix its docstring. Run it on `schoolbag-art/art`, commit and **push schoolbag-art before the app push**. No game art in this repo.
- **Name:** the shelf and panel show "Necromancer" for form 15, not "Form 15" (`TabNotes.formName`). Its items and "Look for" stay as they are (none).
- **Even gaps:** 12 px ink to ink from figure to pips to name in columns; beside a large figure, 12 px from figure to text and from name to pips, the text centred on the figure. A shrunk long name keeps about the same gap (3 px off is fine).
- **Timer:** every shelf case ends at least 20 px above the run timer's ink. Single player's down arrow under three rows moves up to 668; a tall figure's top stops at y 724. Look at the arrow's and the figures' tap areas after the move.
- **Arrows:** at least 8 px between a down arrow's ink and anything on a shelf, for every form in every position. Check it by pixels (`scripts/clear.py` shows how), not by eye.
- **Jacob and Esau:** replace the chips with J1 in each brother's half. One form: a 3x figure with name and pips beside it, centred, wholly under the arrow. Two: columns 105 either side of the brother's middle. More: the same columns and a sideways page arrow at the brother's outer edge (Jacob's points left, Esau's right), 172 out from his middle, centred on y 835, at least 8 px from the figures. It pages by two and wraps, with a tap area; a last page of one form keeps the left column. No "+" for the brothers.
- **Side arrows' art:** the game's down arrow turned both ways, added to the bundle as `side_l` and `side_r` by `cut_forms.py` (in the private art repo, with the figures). Tapping a form still opens the panel. Forms keep first-appearance order per brother, as single player's do (`ItemForms.ordered`), each with his own memory: the brothers must not share `formOrderLast`.
- **Unchanged:** the panel's content, Tainted Isaac's slot page, the grids' items and page sizes.
- **Docs:** CHANGELOG `## 0.8.0`, `### App`. `docs/thor-queue.md` one line. Mark `built`.
- **Acceptance:** `tools/check.sh app` passes, with a check for each brother's order. `Render` stills (`heartsOnTop` true) for 1, 2, 3, 4 and 6 forms with a full grid, and Jacob and Esau with 0, 1, 2 and 3+ forms (one brother complete, long names): gaps and timer clearance measured, nothing overlapping. Stills saved under the mock-up folder's `built/`. Commit and push to `main`; no release.
- **Built (Dec 25):** all as above, with three limits. The two tallest figures at 5x reach y 721 to keep the 20 px over the timer; 40 to 41 px tall figures at 3x have 4 to 7 px (not 12) to their pips; a brother's full third row of items can touch or overlap a tall figure under it.

### T178 App: My Stuff! pages left and right, two item rows for a transformed brother `built` (builder, Sonnet medium; app, art repo, docs)
- **Picks (Sean, Dec 25-26):** art repo `tools/mockups/3dsplus/`. G1 from `twin-grid-2026-12-26/` (`out/G1-two-rows.png`). H2 for Jacob and Esau and H1 for everyone else, from `paging-2026-12-26/` (`out/H2-twins.png`, `out/H1-isaac.png`; `scripts/h-vs-core.diff` has the positions, `g` = 1 and `h` = 1 or 2; the twins' stills used G1). Scripts are throwaway: match the stills, write clean code, no system properties, no forced middle page.
- **G1:** a brother with at least one form shows two rows of 4x items, 6 a page (top 384, row step 148). A brother with none keeps 3x3. Page counts and the jump to the selected item follow the page size.
- **H1 (one player, every item page view):** `side_l`/`side_r` at 4x just outside the grid, centred on its height, replacing the up and down arrows. Wide grid: x `cx - 398` and `cx + 370`. Also Tainted Isaac's slot page and the view with the item panel open, which were not mocked: same spacing from the grid, clear of the slots, the panel divider and the paper's edge. If a view has no room, tighten its columns and say so.
- **Changed after the stills (Sean, Dec 26):** for one player (Isaac and Tainted Isaac) with a panel open, the side arrows looked squished, so that state keeps the up and down arrows exactly as before T178 (columns 124 apart, x 435). H1 with the panel closed and H2 (panel open too) stay.
- **H2 (Jacob and Esau):** `side_l`/`side_r` at 3x either side of each brother's name (x `cx - 160` and `cx + 139`, y `HEAD_TOP - 8`), replacing his up and down arrows. Grid columns stay 124 apart.
- **Both:** arrows show only with more than one page, dimmed at the first and last (no wrapping). Each has a generous tap area that covers no item, figure or other arrow. The brothers' shelf arrows (T177) stay as they are.
- **Docs:** CHANGELOG `## 0.8.0`, `### App`, Changed. `docs/thor-queue.md` one line. Mark `built`; update the G1 line in `docs/state.md`.
- **Acceptance:** `tools/check.sh app` passes, with the paging checks updated. `Render` stills (`heartsOnTop` true) on a middle page: Isaac with and without forms, panel open, Tainted Isaac, and Jacob and Esau with both, one and neither transformed and long names. Check by pixels that each arrow's ink is at least 8 px from items, figures, slots, names, divider and paper edge, and that no full item row touches a figure. Save the stills under `paging-2026-12-26/built/`. Commit and push to `main`; no release.
