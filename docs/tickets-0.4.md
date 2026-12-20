# Tickets: 0.4.0 and beyond

From Sean's Dec 4 2026 play notes. Agent names and model routing: see `CLAUDE.md`. A ticket marked **needs decision** or **needs evidence** isn't started until that arrives. Order within a release is priority order.

Status key: `open`, `blocked`, `done`.

Finished tickets live in `docs/tickets-0.4-archive.md`; this file keeps one index line for each. Agents read only their own ticket's section, never the whole file or the archive.

## Open after 0.5.0: to do and to decide

Nothing here is started; each needs Sean's decision first (and mock-ups for anything that changes appearance).

- **First, before any other work (Sean, Dec 14 2026): P1, the performance audit** (section "0.5.1: performance and hearts" below). Sean wants Schoolbag not to affect Rebirth's performance on the Thor in any way. Hearts ticket H3 and everything else wait for it.

- **Not yet ticketed:** passive run icons (the mod must send the data first); the tap toggle that moves the top-screen hearts to the top-left (waits for the Thor mouse test, `input.mouse` on `/watch`, M2); whether the floor-change fade should keep the fade-B timings (assumed yes, confirm after Sean has seen F1 on the Thor).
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

### T12 Challenge icon: tap for more information `open`
- **Agent:** schoolbag-builder (medium). Header icon (`Hud.headerRight`); `data/challenges.json` has the goal.
- **Needs decision:** what "more information" shows (name, goal, rules?). Propose in a mock-up first.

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

### T14 Palette and parchment shadows `open`
- **Agent:** schoolbag-builder (high). Measure from the game's `pausescreen.png` (art repo `extraction/`) rather than eyeballing; match the scraps' colours and the pause screen's shadows.
- **Acceptance:** side-by-side Render of Schoolbag next to the pause screen, with sampled values listed.

### T15 Item descriptions and floor curse under banners `open` (D1)
- **Agent:** schoolbag-builder (high), mod. Description under the ink banner for items, trinkets and pocket items, in the game's size and font; an active floor curse's name on a paper strip below the floor banner. The app already sends the `_DESCRIPTION` strings.
- **Acceptance:** matches the game's own banner in screenshots; `SchoolbagBannerLines` behaviour documented.

### T16 Watermark doodles: fewer and larger `open`
- **Agent:** schoolbag-builder (medium). Mock two densities first and let Sean choose.

### T17 Item pool icon in the Items strip `open`
- **Agent:** schoolbag-builder (medium). Pool data from `itempools.xml`; pool icon art must come from the game's files (find the source in `extraction/gfx/ui` first, art repo).
- **Acceptance:** a selected item's strip shows its pool icon, cut by script into the art bundle.

## Later (open tickets filed for after 0.4.x)

### T18 Repentogon research `open`
- **Agent:** general-purpose, Sonnet. Is it out for Repentance+ now? What would it unlock? Candidates: exact Bag of Crafting and its result; reading the collection without parsing the save; anything else that improves the map or the Room tab. Short written findings, with sources.

### T19 Dynamic backgrounds for special rooms `open`
- **Agent:** schoolbag-architect for the design, then builders. Curse room, shop, sacrifice, devil, angel, library, dice, planetarium, error room, Void compatibility, and a non-jarring transition. Raw art is in `extraction/gfx/backdrop` and `backdrops.xml`.

### T20 New app icon `open`
- **Agent:** schoolbag-builder (medium) after a mock-up round; match the game-coloured look.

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

### T30 Test card: mod `open` (do before T24)
- **Agent:** schoolbag-builder (medium). A debug global (like `SchoolbagBannerPaper`), `SchoolbagTestCard = true` in the game's console, makes the mod draw a test card on the main screen while a run is going: swatches of the game's own colours (the menu wall `CCBEBB`, paper tan `C7B29A`, paper shadow/mid/light, ink `372B2D`, grey `726C69`, black, white) and a grey ramp of 16 steps from black to white. New code goes inside a function of its own (200-locals limit). Setting it back to false (or ending the run) removes it.
- **Acceptance:** a Lua test with the stub shows the swatches draw only while the flag is true; the swatch values are the same table the app uses (T31); `/watch` is unaffected.

### T31 Test card: app `open` (do before T24)
- **Agent:** schoolbag-builder (medium). A hidden page reached from About (tap the version line three times) showing the same swatches as T30, in the same order, with hex labels, and the same 16-step grey ramp. Colours come from `Style` where a token exists; no new colour literals outside `Style` (`StyleCheck`). The page ignores Brightness and the 85% scrap dimming so it shows the raw values; it still pixel-shifts.
- **Acceptance:** Render of the page; `StyleCheck` passes; the swatch hex values match T30's.

### T32 Test card: switch it from the app `open` (after T30, T31)
- **Why:** turning the mod's test card on needs the game's debug console, which the Thor has no keyboard for. The app's hidden test page gets a switch instead.
- **Agent:** schoolbag-builder (high; mod and app). Mod first, then the app.
- **Mod:** a new endpoint `GET /testcard?on=1` and `GET /testcard?on=0` (any other value, or none, just reports) sets the same flag the console global sets (`SchoolbagTestCard`), answers `on` or `off` as plain text, and leaves the game's HUD hiding alone (like `/health`, it isn't a `/state` read). `/state` gets an additive `testCard` boolean (true while the card is showing). Documented in `docs/protocol.md` and `docs/test-card.md`; no protocol bump. It works only while a run is going (the mod only listens then). New code goes inside functions of their own (200-locals limit). Lua test in `tests/`; `/watch` shows `testCard`.
- **App:** the hidden test page gets a switch ("Top screen card: on / off") that calls the endpoint over HTTP and shows the state from `/state`. While there's no run, the switch is greyed with "Start a run first". The switch doesn't change what the page draws. `tools/mock_server.py` serves the endpoint.
- **Acceptance:** Lua test passes (flag on, off, junk value, the state field); `/watch` shows it; Render of the page in both states; `StyleCheck` passes; an older app ignores `testCard`.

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

### T34 Welcome page: remove the pencil underline `open`
- **Agent:** schoolbag-mechanical. `core/Pages.java`: remove the `underline(...)` call under the entry last opened (line ~219) and the `underline` method; drop `ui.lastOpened` and its assignment only if nothing else reads it (grep first).
- **Acceptance:** `WelcomeCheck` and a Render of the welcome page after returning from Settings, Help and About show no pencil line; `StyleCheck` passes; CHANGELOG `### App` `#### Removed` bullet.

### T35 "Back" loses the right edge of its K `open`
- **Agent:** schoolbag-builder (medium; escalate to architect after two failed attempts).
- **Evidence:** Sean's Thor screenshot: the K in BACK is cut off on its right side in the menus. Suspect `Hand.Line.width` (ink width) is narrower than the K's real right arm, or the draw clips to it. Find which, in `core/Hand.java` and `Pages.back`.
- **Fix:** fix it for every hand-lettered word, not only BACK; the hit box (`w.width + 36`) follows.
- **Acceptance:** Render of Settings, Help, About, Language and Backgrounds shows a whole K; a check in `WelcomeCheck` (or a new one wired into the App workflow) fails if any letter's ink falls outside its word's width, for every entry and title.

- T36 Map: special rooms keep their full-size type icon `done` (full text: docs/tickets-0.4-archive.md)

- T37 Map: soft room edges like the game's own minimap `done` (full text: docs/tickets-0.4-archive.md)

### T38 Map: follow zoom on Select `open` (D8; spec in docs/map-zoom.md; Sean's answers Dec 6: zoom 14, ignore Select on small floors, Select only (no tap); T38a, T38b, then T38c verifier)
- **Agent:** schoolbag-architect (Opus high, read-only) writes the spec; builder implements.
- **Evidence:** Sean: with most of a floor revealed the zoom drops to about 4 to 6 (`ms`; the floor is fitted to the sheet, `TabMap.rooms`), and several marks in one room can't be told apart. The marks' own size follows `ms` (`MapMarks.fitZoom`). Output: a spec in `docs/map-zoom.md` covering the options in D8, the thresholds (below which `ms` marks reduce to the top one plus "+"), and how it interacts with T36/T37.

### T39 Trinket and pocket pictures and text bigger `open`
- **Agent:** schoolbag-builder (high; Render needed).
- **Scope:** the strip under the Map (`TabMap.strip`): trinkets at 3x and pocket items at 3x, names at 48 or 32; the Jacob & Esau header row (`Hud` rows at 3x). Raise pictures to 4x and names one font-grid step wherever the strip's height and half-width allow; keep the 4 x 2 trinket grid working. If it can't fit without taking height from the map sheet, stop and report the numbers instead of resizing the sheet.
- **Acceptance:** Render of: no trinkets; one; four; eight; a long item name; a long pocket name; two pockets sliding; Jacob & Esau. Nothing overlaps or clips; `StyleCheck` passes (sizes on the font grid).

### T40 Tab labels like the pause menu `open` (D9; Sean chose mock-up A, hand lettering at the big tier, Dec 6)
- **Agent:** schoolbag-builder (medium; Render needed). `core/Hud.tabs()` draws the labels in `Face.SMALL` at `TAB_TEXT` 64, `Style.INK_1`, with a pencil line under the open tab. Goal: heavier, larger, closer to the game's pause-menu lettering. Try first: the app's hand-lettering kit (core/Hand, as used for the welcome entries; this reverses style decision 1 for the tab labels only; Sean asked for it), upper or mixed case as the kit allows, at the largest tier that fits each scrap without touching its torn edges. If the kit can't do it (missing letters, too wide), fall back to the bitmap font emboldened one pixel, or one grid step bigger. Remove the pencil line under the open tab and the label lift (`TAB_LIFT`) that made room for it. Keep the tap areas. `StyleCheck` and the word-ink check must pass. Acceptance: Render of the three tabs with each open (and the Jacob & Esau layout), a before and after side by side; labels inside their scraps in every language the labels exist in (check `Words`).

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
Decisions (Project doc "Requirements - 0.4.7 overrides (Dec 11)", section "Hearts"; read that section only): the mod draws the single-player heart row on the top screen at **4x** (a 6-heart row is 384 px wide on the 1920x1080 top screen, i.e. 16-px hearts scaled 4 / 4.5 of the game's own point scale, since the game's view is 426.67 x 240 points), **default bottom-left**, 24 px from the left and bottom edges. **Sean, Dec 12: use the bottom-left default now; the tap toggle (top-left on a tap) waits for the Thor mouse test (M2).** Jacob & Esau keep their two fixed corners (existing `twins` code) and are not touched. Standing rule (this file, "Standing rule for every top-screen drawing"): everything the mod draws on the top screen follows the game's HUD Offset live and stays visible while paused. Hearts hidden by Curse of the Unknown: draw nothing (the mod never draws what the game hides from the player; `healthInfo`/`health.hidden`). **Superseded Dec 13 2026 by H3 (below): the `?` heart is drawn.** The mod draws hearts only while it is hiding the game's HUD (`SchoolbagHudHidden`); with the HUD showing, the game's own hearts are there and the mod draws none.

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

### T82 Single active centred on its charge bar `done`
- **Agent:** schoolbag-builder (Sonnet medium). One file (`Hud.java`) and its checks.
- **Objective:** with one active held (spot 0), its drawn pixels sit vertically centred on the 3DS charge bar, whatever the item's height. Today the corner is fixed at y 60, so the item's top is 42 points below the bar's top (bar ink y 18 to 268, middle 143): Void (24 px tall) ends 32 points below the bar's bottom, Wooden Nickel (18 px) is about 7 low.
- **Spec:** for spot 0, corner y = `BAR3_INK_Y + BAR_INK_H * BAR_ZOOM / 2 - b[3] * SPOT_Z[0] / 2` = 143 - 5 * h (h = the drawn height in game pixels, `b[3]`), never above `BAR3_INK_Y` (18; only matters for sprites 26 px or taller). x stays `SPOT_X[0]` = 86; zoom stays 10; the bar stays where it is. Spots 1 and 2 (two actives) are unchanged. `cornerAt` has no bounds today: give spot 0 the item's bounds, so the slide, resize and fade between the single and two templates (T79) start from and end at the same corner.
- **Expected corners (y):** Void (477, 24 px) 23, Wooden Nickel (349, 18) 53, The Bible (33, 23) 28, D4 (284, 16) 63. So Void moves up 37, Nickel 7, Bible 32, D4 down 3.
- **Acceptance:** stills with `mod.heartsOnTop` true of those four items (charged and part charged) show each item's drawn middle on y 143 within 5 points; the charged outline moves with the item; single-to-two and two-to-single slides still start and end on the right corners (`SwapCheck`, `SpotCheck`, `StackCheck`, `SpotStills` pass, expected numbers updated); `docs/style.md` and the T79 comment above `SPOT_X` say the new rule. CHANGELOG bullet under the next version's `### App`, e.g. "A single active item now sits centred on its charge bar."
- **Mock-up:** done (option A).

### T83 Map: clip to the parchment's exact edge `done`
- **Agent:** schoolbag-builder (Sonnet medium; the mask is the only hard part).
- **Objective:** the Map tab's rooms are cut by the parchment's own edge, not a rectangle. Before T83 the follow view clipped to x 205 to 1035, y 170 to 910, but the paper's right edge is only about x 1011 (so rooms run onto the side rail, seen on the Thor), its left tear bites in to about x 212, and the top-left corner is crossed by the charge bar and the active icon. Thick room outlines then butt straight against an uneven edge.
- **Spec (P1):** clip the rooms (and the ring, marks and the hidden-map picture's neighbours) to the parchment's **interior**: every pixel of the `paper3ds` art inside its black outline (the tan, its shaded rim, the doodles), excluding the outline itself and everything outside it. The map's pixels must touch the outline, with no paper-coloured pixel between: on the mock-up render the rim pixels the first mask missed (the 2 to 4 point shaded rim, about 670 pixels) are what showed as a gap, so use the art's own shape, not a colour threshold on the render. Build the mask once from the art (cache it like `PAIR_SPOTS`), independent of the Backgrounds setting. Keep what is drawn over the paper on top of the map: the charge bars and active icons (top-left), tab icons, the pencil and eraser, the clock. Keep only the map's bottom limit at y 910 (Sean, Dec 13: no left, right or top rectangle; the mask alone cuts those sides). The clip also applies in the whole-floor view, so nothing ever draws past the paper (a 13-wide floor at zoom 8 is 840 wide).
- **Unchanged:** centring (`MAP_CX`/`MAP_CY`, zoom 14, the snap on a room change), `layout`, Select, the checks in `MapZoomCheck`.
- **Acceptance:** `Render` stills (hearts on top, a floor wide and tall enough to run past all four sides, for example a 12-wide floor with a long row and a column through the current room, with the current room at both ends) show: (1) no room pixel outside the interior mask, on any Backgrounds mode; (2) along the left tear, the right edge and the top, the nearest room pixel to the outline is 1 point away wherever a room reaches the edge (measure it; say the numbers); (3) the charge bar, dice and tab icons are not covered; (4) the walk GIF from the chat shows no gap and no flicker as the view snaps. Add a small off-device check (new, like `MapMarksCheck`) for (1) and (2). `MapZoomCheck` and `MapMarksCheck` still pass. CHANGELOG bullet, e.g. "The map now runs right up to the parchment's torn edge instead of stopping in a straight line."
- **Mock-up:** done (P1, with the tighter mask).

### T84 Notes: Transformations stay empty after picking up a Rosary `needs evidence`
- Sean (Dec 12): with the Bible held and the Rosary picked up (two of the three Seraphim items), the Notes tab's Transformations section showed nothing. Evidence first: a `/watch` capture of the run's items and the progress counts after the Rosary, and `docs/notes-data.md` for what the Transformations section should show (a row appears only at some count? whether the mod sends form counts at all). No code until it is known which side drops it.

### T85 Notes: "Next goal" always shows "Can't read your save's marks" `needs evidence`
- Sean (Dec 12): on the Thor the Next goal line shows this fallback text all hour. Evidence first: whether the mod's `progress` object (E0, M1, N2) reaches the app on the Thor, and what the app's check for readable marks is (`NextGoalCheck`, `NotesCheck`). The chances stack's 0% / 0% / 1% is a different thing (the deal chances), not save progress.

### Open: smoother, more automatic map behaviour (Sean, Dec 12; not designed or ticketed)
Sean sent photos of odd map behaviour and wants it smoother, easier to understand, automatic and reactive. Candidate ideas, each needing a pick and mock-ups first: fit the whole floor when it fits and follow only when it does not; a follow dead zone with eased moves, not a snap on every room; a brief whole-floor view on arriving at a new floor; drag to look around with an automatic return after a few idle seconds; double-tap to recentre. Ask Sean which photo showed which behaviour before designing.


## 0.5.1: performance and hearts (Sean, Dec 13 to Dec 14 2026; drafted Dec 18 2026)

Full handoff: Project doc "Handoff - performance audit first, hearts H3 (Dec 18)". Mock-ups for H3 were made in chat from the game's heart sheet (`ui_hearts.anm2`) and not saved to the repo (game art).

### P1 Performance audit (read-only report) `done` (Dec 18: report in docs/perf-audit-0.5.md; proposed tickets P2 to P10 are copied below)
- **Agent:** schoolbag-architect (Opus high, read-only). Report only, no code changes. Stop after the one report.
- **Objective (Sean, Dec 14):** make sure Schoolbag does not hurt Isaac's performance on the AYN Thor in any way. Find and rank everything the mod and app do per frame or per poll that could cost frame time, memory, battery or heat, and say how to measure each.
- **Scope, mod (`mod/schoolbag/main.lua`):** everything on the render and update callbacks: `updateGameHud` (checked every frame), `drawTopHearts` (rebuilds `healthInfo` and `heartRow`, with a `try` per API call, every frame; sprite and font loads), the twin corners, banners, stand-ins and bars; building and encoding `/state` and how often; the HTTP server and its polling; anything that allocates tables or strings every frame (GC pressure on the game's Lua). Count Lua allocations and calls per frame in `tests/stub_isaac.lua` where it can be done honestly.
- **Scope, app (`app/`):** `HudView` and `CanvasPainter` draw cost per frame (first real compile was never run on a device), invalidation rate, bitmap and font loads and caches, per-frame allocations (`Json` parsing of `/state`, layout objects), polling interval and wake locks, battery and thermal impact on the Thor, and the cost of running the app beside GameNative.
- **Out of scope:** changing behaviour or looks.
- **Deliverable:** `docs/perf-audit-0.5.md`: ranked findings, each with the file and function, why it costs, **how it was measured or that it is only suspected**, a proposed fix and its risk, and a proposed ticket. A last section lists the measurements only the Thor can give (frame time with and without the mod, with and without the app, `/watch` timings) and how Sean captures them.
- **Acceptance:** every finding says measured or suspected; no claim of a speed-up without a number; proposed tickets are self-contained briefs (agent, constraints, acceptance). The checklist items "per-frame draw cost" and "first-search cost of a new active pair" (`docs/thor-checklist-0.5.0.md`) are covered.

### H3 Hearts: app draws none, `?` heart, 5x, two rows, white-fire ghost form, hearts once per update (P5 folded in) `built and verified (1e27e06); needs the Thor`
P1 is done. Picks (Dec 18): fade; dim **A** (the assistant's lean, Sean named only the fade: confirm or change on the Thor). Mock-ups done in chat.
- **Agent:** schoolbag-builder (Sonnet medium). Mod and app. Mod work goes inside a function of its own (200 locals limit). Next versions: app 0.5.1, mod 0.5.1; CHANGELOG bullets in the same commit.
- **Root causes (found Dec 13 by reading the code, not run on a device):** the app draws its own lower-screen hearts whenever `mod.heartsOnTop` is absent (`Hud.header`). The mod sets it only after it hides the game's HUD and its first `drawTopHearts`, so on resume the app's own hearts (Keeper's coin hearts for Keeper) show for a couple of seconds; and under Curse of the Unknown the mod draws nothing and never sets the flag, so the app's `CurseHeart` stays on the lower screen over the active item.
- **Decisions (Sean, Dec 13):**
  1. The app never draws hearts, shields or extra lives in its header (remove the fallback branch in `Hud.header`; keep Jacob & Esau's twin rows; update the "old mod" notes in `docs/protocol.md` and `app/README.md`). An older mod would show no hearts on the lower screen; accepted.
  2. Curse of the Unknown: the mod draws the game's `CurseHeart` in the same spot as the other hearts (bottom-left now, the placement table's `anchor` decides later), and sends `mod.heartsOnTop` true then. The earlier "draw nothing" rule is replaced.
  3. Top-screen hearts at **5x** (`HEARTS_TOP.px` 4 to 5; a six-heart row is 380 px wide on the 1920 x 1080 screen, was 304).
  4. Never more than two rows: entries past 12 continue along the second row to the right, as the game and the app's old code do (`rows` in `drawTopHearts` is uncapped today, so 12 hearts plus a mantle made a third row).
  5. White-fire ghost form (Downpour II / Dross II, also Soul of the Lost): layout **B**: the mantle takes the **first** slot and the player's own hearts follow, shifted right and still visible, **dimmed**. Applies to the ghost form only: the real Lost character has no hearts and keeps today's look; a normal Holy Mantle after the hearts is unchanged.
- **Picks (Sean, Dec 18):** (a) the dim: **A**, hearts 45% see-through (not B darkened, not C grey). Sean did not name it; A was the assistant's lean after a frame-by-frame look at a video of vanilla (hearts turn faint and reddish, not grey; mantle appears about 2 s after the hearts dim, in the first slot, hearts to its right), so keep the alpha in one named constant for an easy change. (b) **Fade** over about 0.5 s when entering and leaving the ghost form, not a snap. The fade is per render frame (a timer on `Isaac.GetTime()` or render frames, not game updates, so it also runs while paused).
- **P5 folded in (performance, from `docs/perf-audit-0.5.md` F3):** build the hearts row (and J&E corner actives) once per game update keyed on `game:GetFrameCount()`, not every render frame; cache slot position `Vector`s keyed on screen size, HUD Offset and row length; share one white `Color`/`KColor`; use `pcall(method, obj)` instead of `try(function ...)` for always-present calls; compute co-op and crafting-preview once per update. Fades and animations stay per render frame. Acceptance for this part: `tests/perf_probe.lua` in game-loop mode (`lua5.3 tests/perf_probe.lua single loop`, HUD hidden): single-player render <= 3,500 B and <= 180 calls per frame on average (was about 7,100 B and 274); J&E <= 7,000 B (was about 9,400 B to 14,900 B depending on harness: report the probe's own before and after, scale if the baseline differs); numbers reported in the commit message. No change to what is drawn apart from H3's own decisions.
- **Detection (unverified on a device):** the level's Curse of the Lost flag (the mod already hides the map for it, `mapInfo`) with a player type that is not `PLAYER_THELOST`. Builder must first confirm the hearts' values stay readable in the ghost form (Sean's Dec 13 photos show them) and that the flag clears when Isaac returns to normal. If either fails, stop and report with a `/watch` capture.
- **References:** the wiki says the ghost form keeps the main character's health and picks up health for it, and that the mantle shows next to the hearts. A removed community mod's change notes say vanilla draws the mantle over the hearts under white fires and Soul of the Lost; no pixel details were found. Sean chose B anyway.
- **Acceptance:** `tests/check_hearts.lua` updated and passing (flag set under Unknown, `CurseHeart` row, 5x placement, two-row cap with overflow right, ghost form row = mantle first then dimmed hearts, no change for the real Lost, Keeper, Jacob & Esau); `HudView`/Render stills with `mod.heartsOnTop` true show no hearts on the lower screen in any state, including a state with the flag absent from a 0.5.x mod; `StyleCheck` and the other app checks pass; Thor checklist lines added (resume shows no lower-screen hearts; Unknown `?` heart on the top screen; ghost form layout and dim; twelve hearts plus mantle stays two rows).


### P2 to P10: tickets from the P1 audit (Dec 18 2026)
Briefs come from `docs/perf-audit-0.5.md` (findings F0 to F10, with the numbers each acceptance line refers to). Order: P2, then P3, P4, P7; P5 with or after H3; P6, P8, P9, P10 only on Thor evidence.

#### P2 Measure the mod's frame work on the Thor `built, needs the Thor numbers`
- **Agent:** schoolbag-builder (Sonnet medium). Mod, plus a small app part. Verifier: yes (additive protocol fields).
- **Objective:** on-device timings for every part of the mod that runs per frame or per update, and a logcat timing for the app's cold placement searches. No change to what the player sees.
- **Decisions:**
  1. `perf.clock` uses LuaSocket's `socket.gettime()` when the server's `socket` module loaded; today's fallbacks stay.
  2. Each 5-second window adds to `perf`, additively: `renderAvgMs`/`renderMaxMs` (the whole `MC_POST_RENDER` callback), `drawAvgMs`/`drawMaxMs` (`drawStandIns`), `updateAvgMs`/`updateMaxMs` (the whole `MC_POST_UPDATE` callback), `scanMaxMs` (item-order scan), `leftoversMaxMs` (`leftovers.scan`), `saveMaxMs` (`saveRun`), and `luaKb` (`collectgarbage("count")` at the window's end).
  3. The `/watch` summary shows them. About is unchanged unless Sean asks.
  4. App: when `Hud.pairSpot`, `Switch.tuck` or `Trinkets.tuck` computes a new entry (a cache miss), log one line, tag `Schoolbag`, with the ids, the ms and the thread name. Nothing on hits. `core` stays Android-free: use a hook the app sets.
  5. Commit the probe as `tests/perf_probe.lua`: measurement only, not pass/fail, not in the Mod workflow's list. It reproduces this report's tables (single and J&E; HUD hidden and kept; 0 and 30 pickups; 40 and 300 entities; Unknown) and prints, for each render, update, scanning update and answer: bytes, calls (mod/API/C), pcalls, draws, desktop us. Its game-loop mode runs one update then two renders, as the game does.
- **Constraints:** at most two clock reads per timed section per call; new mod code inside a function of its own (200-locals limit); protocol changes additive only, update the `perf` row in `docs/protocol.md`; versions and CHANGELOG per CLAUDE.md.
- **Acceptance:**
  - Every mod check passes: `python3 tests/check_mod.py`, and `lua5.3 tests/check_$t.lua` for reminder, hud, banners, bag, net, collection, deals, twins, leftovers, backdrop, options, mouse, hearts.
  - A check asserts the new `perf` fields appear after 5 s of stubbed frames and are finite numbers.
  - `tests/perf_probe.lua` single-player numbers are within +/-10% of this report's (render 7,104 B, update 3,285 B, answer 71.8 KB).
  - The app's off-device checks pass.
  - A Thor checklist line: "`/watch` `perf` shows render, draw, update and scan times; logcat shows the first-search ms".
- **Paths:** `mod/schoolbag/main.lua` (`perf`, `serve`, the callbacks, `WATCH_PAGE`), `docs/protocol.md`, `app/src/main/java/.../core/Hud.java`, `Switch.java`, `Trinkets.java`, `App.java` or `MainActivity.java`, `tests/perf_probe.lua`.

#### P3 Cheaper leftovers scan `done`
- **Agent:** schoolbag-builder (Sonnet medium). Mod only. Verifier: only if the change alters when `L.dirty` is set.
- **Objective:** the same leftovers with far fewer protected calls per update.
- **Decisions:** as in the fix above. The scan still runs every update.
- **Constraints:** no change to what is recorded, saved or sent (blind items, groups, prices, husks, dimensions, caps); new code in functions of their own.
- **Acceptance:** `tests/check_leftovers.lua` and every other mod check pass unchanged; with `tests/perf_probe.lua` (from P2; add it here if P2 isn't done) at 30 pickups: **pcalls per update <= 60 (was 320)** and **mod-function calls <= 120 (was 411)**; bytes reported before and after; 0 pickups no worse than 3,285 B / 221 calls.
- **Paths:** `mod/schoolbag/main.lua` (the `leftovers` block), `tests/perf_probe.lua`.

#### P6 Cheaper state encoding `built and verified (d2e211d); needs the Thor avgMs before and after` (evidence Dec 18, Sean's Thor, mod 0.5.0 About: 2.80 ms a state, worst 4.0, worst frame 8.0; old whole-ms clock, scene unknown)
- **Agent:** schoolbag-builder (Sonnet medium). Mod only. Verifier: yes (protocol output).
- **Objective:** the same bytes with less work and garbage per answer.
- **Constraints:** output byte-identical for the same state tables; new code in functions; protocol unchanged; no rate change.
- **Acceptance:** for 20 stubbed states (single, J&E, Unknown, Lost, Keeper, shop, cursed, dead) the new output equals the old encoder's byte for byte; `check_net.lua`, `check_mod.py` and `schema.py` pass; `tests/perf_probe.lua` answer allocation <= 40 KB (was 71.8 KB); Thor `avgMs` recorded before and after.
- **Paths:** `mod/schoolbag/main.lua` (`fast`, `buildState`, `net.serveUdp`).

#### P5 Hearts and render path once per update `folded into H3`, after H3 (same function), or folded into H3 if Sean prefers one pass
- **Agent:** schoolbag-builder (Sonnet medium). Mod only.
- **Objective:** the same top-screen hearts, J&E corners and HUD hiding with far less work per render frame.
- **Constraints:** no change to what is drawn, where, in which frame or colour; fades and animations stay per render frame; new code in functions.
- **Acceptance:** `check_hearts.lua`, `check_twins.lua`, `check_hud.lua` and `check_banners.lua` pass unchanged (same draw calls, positions, animations, colours, scale); `tests/perf_probe.lua` in game-loop mode (one update, two renders), HUD hidden: **single-player render <= 3,500 B and <= 180 calls per frame on average (was 7,104 B / 274)**; **J&E <= 7,000 B (was 14,938)**; numbers reported.
- **Paths:** `mod/schoolbag/main.lua` (the `twins` block, `updateGameHud`, `MC_POST_RENDER`/`MC_POST_UPDATE`).

#### P4 Spread the pickup-order scan `done`
- **Agent:** schoolbag-builder (Sonnet medium). Mod only.
- **Objective:** the same pickup order with no spike update.
- **Constraints:** same order rules; a full pass every 10 updates; saves and `/state` unchanged; new code in functions.
- **Acceptance:** `check_mod.py` (pickup order, reorder, continue), `check_bag.lua` and every other mod check pass; `tests/perf_probe.lua` over 50 updates: **the most API calls in any one update <= 170 single player (was 719) and <= 260 J&E (was 1,381)**; a new check: an item added is in the order within 10 updates.
- **Paths:** `mod/schoolbag/main.lua` (`scanItems`, `scanAllPlayers`, `MC_POST_UPDATE`).

#### P7 Boss scan only while the HUD is hidden `done`
- **Agent:** schoolbag-mechanical (Sonnet low).
- **Change:** in `mod/schoolbag/main.lua`'s `MC_POST_UPDATE` callback, call `scanBosses` only when `SchoolbagHudHidden` is true; otherwise set `boss.hp, boss.max = 0, 0`.
- **Constraints:** nothing else changes. If `check_banners.lua`'s boss-bar case fails only because it fires an update before the HUD hides, add one update to the test.
- **Acceptance:** every mod check passes; `tests/perf_probe.lua` (if present) with the HUD kept: update allocation at 300 entities equals the 40-entity figure.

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

### T86 Pocket switch: flip only for two cards `done`
- **Result (Dec 18):** flips() now true only for two showing cards that swapped; SwapCheck updated and passing.
- **Agent:** schoolbag-mechanical (Sonnet low). Named files, exact change.
- **Decision (Sean, Dec 18):** the flip is for exactly two cards changing places. Every other combination slides: card with pill, card with rune or soul stone, two non-cards, and a card with an item that wasn't showing before. This replaces the Dec 12 rule ("mixed swap flips only when a card moves to the front").
- **Change:** `Switch.flips(card, from)` in `core/Switch.java`: both entries true only when `card[0] && card[1]` and both are showing and moved (`from[0] == 1 && from[1] == 0`); otherwise both false. Update its javadoc and the comment on `switchPockets` in `core/Hud.java`. Update `app/dev/SwapCheck.java`: card+card swap flips both; card+pill, pill+card (front or back), card+rune, pill+pill, a card whose partner wasn't showing, and no-move all slide.
- **Constraints:** poses, easing, the 500 ms length and everything else in `Switch` stay as they are (T87 may change timing separately). No look change beyond which items flip, so no mock-up.
- **Acceptance:** `SwapCheck` passes with the cases above; `SwitchStills` for card+card still flips and for card+pill slides. CHANGELOG bullet under the next app version (plain language, e.g. "Pocket items now only flip when you swap two cards; everything else slides.").
- **Paths:** `app/src/main/java/io/github/seandettmann/schoolbag/core/Switch.java`, `.../Hud.java`, `app/dev/SwapCheck.java`, `CHANGELOG.md`.

### T87 Tab animation: minimal (option B) `done`
- **Result (Dec 18):** Pop is KEYS={5}, 4 frames of 50 ms (200 ms); TabsCheck updated and passing.
- **Agent:** schoolbag-mechanical (Sonnet low), done in the same session as T86 (one CHANGELOG section, one version bump).
- **Decision (Sean, Dec 18):** option B "minimal": the selected tab icon no longer grows; it stays at its rest zoom 5 and only the light and dim crossfade, over 200 ms (was a 5-6-7-7-6-6-5 grow over 540 ms). Applies to the tab Pop only (the tab icons); floor and run fades, the Items reflow and the pocket slide are not covered.
- **Change:** `core/Pop.java`: `KEYS = {5}`, `FRAMES = 4`, `FRAME_MS = 50` (so `MS` = 200); update the class javadoc. `Hud.tabs` needs no change (it reads `Pop.scale`, `Pop.lighting`, `Pop.dimming`, `Pop.MS`). Update `app/dev/TabsCheck.java`: its Pop scale sequence now stays at 5x throughout, and the Pop is over by 200 ms.
- **Acceptance:** `TabsCheck` passes with the new sequence; a Render at 0, 100 and 200 ms after selecting Items shows the Items icon at 5x lighting up and Map dimming, matching the mock-up `tabs_B` (rendered Dec 18). CHANGELOG bullet (Changed): "Tab icons no longer grow when selected; they simply light up faster."
- **Paths:** `core/Pop.java`, `app/dev/TabsCheck.java`, `CHANGELOG.md`.

### T88 Settings tab in a run, with a Gamekid icon while the game is paused `done` (Sean's picks, Dec 18; mock-ups in the session, Settings layout B)
- **Agent:** schoolbag-builder (Sonnet medium). App only; no protocol change. Verifier: no.
- **Objective:** while the game's pause menu is up, a Settings icon fades into the in-run tab stack; tapping it opens a Settings tab inside the run so players reach settings without stopping the run. When the game resumes, the icon fades out and the app returns to the tab the player was on.
- **Decisions (Sean):**
  - Icon: the same Gamekid as the waiting and between-run pages' Settings icon (Items picture 93, `Pages.icons`), drawn at **7x** (98 x 126 pt), centre y 448.5 (bottom at y 512, 27.5 pt above Map), in the right column above Map. Map, Items, Notes, pencil and eraser do not move. Dimmed like an unselected tab, lit when Settings is open.
  - Appears and disappears by **fading** in its own slot over 200 ms, no movement (same speed as the tab fade of T87). Tapping it selects the Settings tab with the same light/dim crossfade as other tabs (no size change).
  - Shown while `pauseMenu` is true (the protocol's "paused for 3/4 s or more"; also true for boss intros and floor changes, which Sean accepted as "more or less"). Not `paused` (it is true for a moment on every room change).
  - On resume (`pauseMenu` false) with Settings open: fade the icon out and return to the previous tab (the tab open when Settings was selected). Closing Settings by tapping another tab is allowed any time.
  - **No back button** on the Settings tab.
  - Layout **B** (Notes-style): a "Settings" heading like the Notes tab's "Transformations" heading, each setting a section on the Notes row grid (first row y 280, 148 apart): label in the Notes name font, current value under it in the dimmer ink, Backgrounds keeps its two arrows around its value. Rows are the three existing ones: Hide the game's HUD, Backgrounds, Banner language. **Sean's tweak: text centred (labels, values and the Backgrounds arrows centred on the content width, as the Items and Notes tab content is centred) and larger where it makes sense** (try the next font-grid step up for labels and values; keep every row inside the parchment, no overlap with the rail, and the three rows evenly spaced and vertically balanced).
- **Defaults I chose (Sean may overrule):** Help and About stay out of the in-run Settings for now. The Banner language row opens its existing language list inside the tab; tapping the Gamekid again, or any other tab, returns from it (no back button anywhere).
- **Constraints:** the settings keep working as today (same stored values, same toggles); the Gamekid slot never overlaps the pocket card above (its bottom is about y 185); StyleCheck and the word-ink check pass; new strings go through `Words` in every language the labels exist in; `core` stays Android-free; CHANGELOG under the 0.5.1 section (not yet publicly released; check `gh api repos/seandettmann/schoolbag/releases` first).
- **Acceptance:** off-device checks (extend `TabsCheck` or add a new check): the icon is absent when `pauseMenu` is false and fully shown 200 ms after it becomes true; tapping it selects Settings; on `pauseMenu` false with Settings open the tab returns to the previous one (Map, Items and Notes each tested); no tap target for a back button exists; a tap on the Banner language row opens the language list and the Gamekid or another tab leaves it. `Render` stills (hearts out, `mod.heartsOnTop` true) of: Map open with no icon, Map open with the icon, Settings open (all three rows, with the Backgrounds arrows), the language list, and the Jacob & Esau layout with the icon, so Sean can review the centring and sizes. Measured bounding boxes in the report. CHANGELOG bullet (Added): "While the game is paused, a Settings icon appears beside the tabs so you can change settings without leaving your run."
- **Paths:** `core/Hud.java` (right column, tabs), `core/Pages.java` (settings rows), `core/Ui.java` (tab state, previous tab), `core/TabItems.java`/`TabNotes.java` for the grammar to copy, `app/dev/TabsCheck.java`, `core/Words.java`, `CHANGELOG.md`. Mock-up code from this session is in `/home/claude/mockwork/icon` (throwaway, not in the repo; do not commit it).
- **Result (Dec 18):** built; TabsCheck extended (icon fade, resume returns to the previous tab, no Back target, language list), Style/WordInk/Swap/FloorFade/RunFade/Notes/Welcome checks pass. Settings rows are label 72 and value 64, centred, pitch 185 from y 330 (not Notes' 148, to fit the larger text and balance the page); stills in /home/claude/out/t88 (not committed).

### T89 Settings icon only on a real pause, not boss intros or floor changes `built and verified off-device; needs the Thor` (Sean, Dec 18; spec by schoolbag-architect, same day)
- **Agent:** schoolbag-builder (Sonnet medium). Mod and app. **Verifier: yes** (protocol and mod timing, and a mod release step).
- **Objective:** the T88 Gamekid icon must not appear on boss intros or floor changes (Sean). Cause: `pauseMenu` is only "`game:IsPaused()` for 45 or more render frames" (`signals.pauseMenu()`, `mod/schoolbag/main.lua` about line 624, counted in `MC_POST_RENDER` about line 3691), and intros and stage transitions pause the game too; vanilla has no pause-menu API (REPENTOGON's `Game:IsPauseMenuOpen()` and `RoomTransition.IsRenderingBossIntro()` would be exact but REPENTOGON on the Thor is unverified, so not used here).
- **Design:** the mod works out the pause's cause and sends a new additive field `pauseScreen` (protocol stays 1). The app uses it and falls back to `pauseMenu` and no `transition` for older mods.
- **Rule (mod), revised Dec 18 (Sean asked to remove the 1 s window after every room change):** event-based, not time-after-any-room. When a pause begins (`pausedFrames` 0 to 1) it is "the game's" (`byGame`) if ANY of: (a) the last update saw `transitionInfo(Isaac.GetPlayer(0))` set (trapdoor or beam exit); (b) a `MC_POST_NEW_LEVEL` fired within `LEVEL_GAP` render frames before it (start 120; the new floor's arrival); (c) the room entered by the last `MC_POST_NEW_ROOM` is an uncleared boss room (room type boss, or `room:GetBossID() ~= 0`, and not `IsClear()`: the builder confirms which calls the repo already uses or docs/repentogon.md/the stubs support, and falls back to room type boss alone) and it fired within `BOSS_GAP` render frames before the pause (start 90, 1.5 s; the intro's VS screen). A `NEW_ROOM` into a boss room or a `NEW_LEVEL` that fires while already paused also sets `byGame`. An ordinary room change never sets it. Unpausing clears it. `pauseScreen = pauseMenu() and not byGame`.
- **REPENTOGON path:** when `Game().IsPauseMenuOpen` (and optionally `RoomTransition.IsRenderingBossIntro`) exist at runtime (feature-detect with `type(...) == "function"` inside `try`), `pauseScreen` is exactly `IsPauseMenuOpen()` (and not a boss intro); otherwise the rule above. Unverified on the Thor (docs/repentogon.md): the code must be inert when the functions are absent, and the Lua stubs test both paths.
- **Mod changes** (`main.lua` is at the 200-locals limit: add no main-chunk locals): in the `signals` block add `gameAt`, `byGame`, `leaving`, `LEVEL_GAP`, `BOSS_GAP`, `signals.gameEvent()`, `signals.tick(paused)` (replaces the inline counter near line 3691), `signals.pauseScreen()`, `signals.gap()`; in `MC_POST_UPDATE` set `signals.leaving` from `transitionInfo`; a new loop after the existing callback loop registering `MC_POST_NEW_ROOM` and `MC_POST_NEW_LEVEL` calling `pcall(signals.gameEvent)`; in `buildState()` add `pauseScreen` and `pauseGap` (testing only, left out when not paused or no room event); add both to the `/watch` line. Unchanged: `paused`, `pauseMenu`, `hiddenByPause()`/`PAUSE_HIDE`, the reminder, `transition`.
- **App changes:** `core/Hud.java`: `trackSettingsTab(pauseScreen(s))` with a new `static boolean pauseScreen(Json.J s)` (the field when present, else `pauseMenu && !transition`). `HudView`'s polling stays on `pauseMenu`.
- **Docs:** `docs/protocol.md` rows for `pauseScreen` ("pause menu as best the mod can tell: paused 3/4 s or more and the pause didn't start within 1 s of a room or floor change or during a trapdoor or beam; additive, mod 0.5.2") and `pauseGap`; `tests/schema.py` (bool, int); update the `pauseMenu` row's "the app only uses it to poll". CHANGELOG: under the mod's 0.5.2 `#### Changed` (check `gh api repos/seandettmann/schoolbag/releases` and CLAUDE.md first: `VERSION` in `main.lua` is already 0.5.2 and the Workshop has 0.5.0): "The app's Settings icon now appears only for the pause menu, not during boss intros or floor changes." A mod upload is a release step and waits for Sean's say-so.
- **Acceptance (Lua, `tests/check_net.lua` beside the existing pause test, using `frames()`):** (1) pause 60 frames: `pauseMenu` and `pauseScreen` true; unpause 2 frames: both false. (2) `fire(MC_POST_NEW_ROOM)` into an uncleared boss room then pause 60: `pauseMenu` true, `pauseScreen` false, `pauseGap` 0 or 1. (3) boss `NEW_ROOM`, 10 unpaused frames, pause 60: false. (4) boss `NEW_ROOM`, 120 unpaused frames, pause 60: true. (4b) an ordinary (non-boss) `NEW_ROOM` then pause 60 at once: `pauseScreen` true. (4c) with `Game().IsPauseMenuOpen` stubbed, `pauseScreen` follows it exactly; with it absent the rule above applies. (5) `W.playing = "Trapdoor"`, 4 unpaused frames, pause 60: false (reset `W.playing = nil`). (6) pause, fire `NEW_LEVEL` at frame 20, stay paused 40 more: false. (7) after 6, unpause 120 frames, pause 60: true. (8) `pauseGap` absent while unpaused. (9) `check_reminder.lua`, `run_mod.lua`, `schema.py` and all other mod checks still pass.
- **Acceptance (app, `app/dev/TabsCheck.java`):** `pauseMenu` true and `pauseScreen` false: `gkAlpha` 0 at +200 ms; `pauseScreen` true: 1 at +200 ms; `pauseScreen` absent, `pauseMenu` true, `transition` "trapdoor": hidden; `pauseScreen` absent, `pauseMenu` true: shown (old mod); with Settings open, a switch to `pauseScreen` false returns to the previous tab.
- **Edge cases accepted:** a pause within the boss-room or new-floor window shows no icon (pause again to get it); a pause during an intro with the menu following and no unpaused frame in between shows none.
- **Thor (in `docs/thor-checklist-0.5.1-animations.md`):** pause in a normal room: icon after about 3/4 s; uncleared boss room: no icon during the VS screen, read `pauseGap` on `/watch` and raise `GAME_GAP` if it is over 60; trapdoor and light beam: none through the cutscene and the new floor's arrival; pause right after entering an ordinary room: shown (no window); pause about 2 s after entering a boss room: shown; if reached: Mom's Heart, Hush, Delirium, Mega Satan, Mother, a Greed-mode boss wave.
- **Risks:** whether `NEW_ROOM`/`NEW_LEVEL` fire before or during these pauses is unverified until the Thor test (`pauseGap` measures it); pauses with no room change (Greed boss waves, in-room cutscenes) would still show the icon.

### T90 Lives "xN" in the game's pickup font `done` (Sean, Dec 18; mock-up pick A)
- **Agent:** schoolbag-mechanical (Sonnet low). Mod only.
- **Objective:** the "xN" extra-lives text next to the hearts on the top screen is drawn in the banner font (`DETAIL_FONTS[1]`, Upheaval mini) and looks wrong next to the hearts. Sean picked option A: the game's pickup font, `font/pftempestasevencondensed.fnt` (mock-up: art repo `tools/mockups/3dsplus/lives-font-dec18/`).
- **Change (`mod/schoolbag/main.lua`):** `twinArt.font = loadFont(DETAIL_FONTS)` (about line 3185) becomes `loadFont(LINE_FONTS)`. That is the only edit: both the Jacob & Esau corners (`drawCorner`, `art.font`) and the single-player hearts (`drawTopHearts`) read `art.font`, so both change. `LINE_FONTS` tries the pickup font first and falls back to the old two. Leave `DETAIL_FONTS`, `LINE_FONTS`, the banner and strip code, the text's position, scale and the `?` suffix alone. Add no main-chunk locals.
- **CHANGELOG:** one bullet under `### Mod 0.5.2` `#### Changed`: "The extra-lives count beside the hearts now uses the game's own pickup font."
- **Acceptance:** `lua5.3` checks still pass (`tests/check_hearts.lua`, `check_twins.lua`, `check_encode.lua`, `check_net.lua`, `run_mod.lua`), plus `python3 tests/check_workshop.py` and the changelog awk check for `## 0.5.1`. Report only what ran. The font's look and vertical placement can't be checked off-device; say so.
- **Not in scope:** mod upload (waits for Sean's say-so).

### T91 Trinket and pocket secondaries use the T80 rule, per pair `done` (Dec 18; Sean, mock-up picks: trinkets C, pockets E)
- **Agent:** schoolbag-builder (Sonnet medium). No verifier unless the builder reports a surprise in swap or pose code. App only.
- **Objective:** the "to do later" from Dec 12 (the Dec 12 "To do later" note in `docs/tickets-0.4-archive.md`, line 18): give the trinket pair and the pocket pair the same per-pair, mask-based spacing as the two actives (T80/T81), so differently sized items sit the same way. Mock-ups: art repo `tools/mockups/3dsplus/spacing-trinkets-pockets-dec18/` (`out/trinkets_ABC.png`, `out/pockets_CDE.png`, `scripts/spacing_mock.py`, `scripts/spacing_mock_pockets.py`). Sean picked **trinkets: C (6 clear)** and **pockets: E (14 clear)**.
- **The rule (both places):** the primary stays where it is today. The secondary starts at its spot from today's code, then moves along the line between the two drawn centres (the secondary's drawn centre to the primary's), both directions, in 0.5-point steps, and ends at the free position **nearest the primary**: free means no drawn pixel of the secondary within `clear` points of a drawn pixel of the primary (a disc test, `dx*dx + dy*dy < clear*clear`, as `Switch.primarySpot` does). Round the corner to whole points. Compute once per pair of items and cache (the way `Hud.pairSpot` does), cheap enough for the Thor, with the first computation per pair timed through `Timing` as the existing tucks are. Reuse `Switch.primarySpot`'s helpers where they fit; do not copy its logic a third time if a shared helper is simple.
- **Trinkets (`Trinkets.layout`, `Trinkets.tuck`):** `clear` = **6** (was 3). The primary's spot is unchanged (6x, bottom margin, centred between the screen's left edge and the parchment's edge). The secondary (4x) starts where today's code puts it (x = primary's left minus `SECONDARY_LEFT`, at least `MIN_LEFT` from the screen's edge; y from the current slide) and then follows the rule. `l.top` follows the secondary's new top, so the chance stack above still slides correctly. If the clamp at `MIN_LEFT` applies, keep it.
- **Pockets (`Hud`, the two `Switch.tuck` calls near lines 1053 and 1090, `TUCK_GAP`, `TUCK_DX`, `TUCK_DY`):** `clear` = **14** (was 3). The primary stays at 9x, 22 in from the top and right edges. The secondary stays at 4x, tilted 30 degrees left, drawn as `drawTilted` draws it. It starts at today's right-aligned spot **without the extra `TUCK_DY` drop** (that offset goes away; keep `TUCK_DX` only if it is still needed to define the start), then follows the rule. The passive-icon space that starts just under the secondary pocket item follows the secondary's new drawn bottom (check where `y0` or its equivalent is derived and make it use the new spot).
- **Transitions:** the pocket switch animation (swap, cards flip) and the trinket pick-up/drop slide must still end exactly on the new static layout: no jump on the last frame. `SwapCheck` (or its successor) updated to the new corners, no rule loosened.
- **Mock-up numbers, to match within 3 points** (the secondary's trimmed top-left minus the primary's trimmed top-left, in screen points at the real zooms; the mock's start was the old code, so expect a point or two of difference from the build):
  - Trinkets, C: Cancer (39) + Petrified Poop (2) (-9, -50); AAA Battery (3) + Flat Penny (51) (-5, -41); Flat Penny (51) + AAA Battery (3) (-10, -111) (was (6, -115): the mock's panel put the wide primary at x=2, so its start was clamped at x=10; re-run at the app's primary x with no clamp gives (-10, -111)); Black Lipstick (17) + Umbilical Cord (33) (-6, -109).
  - Pockets, E (cards from `card-<id>` regions, tilted secondary's trimmed box): two cards (43, 175) (the build starts with the tilted ink right-aligned, `TUCK_DX` 0, as the mock does; the old box alignment left 4 points of transparent margin and gave (39, 176)). The mock's pill and rune pairs used arbitrary cells and are for looks only.
  - If a pair cannot be matched within 3 points, stop and report with the numbers instead of adjusting the rule.
- **Constraints:** the hearts are on the top screen (use `mod.heartsOnTop` true in every state used for stills). Pairs with one item only are unchanged. Tainted Cain's bag, Jacob & Esau rows and the single-active template are not touched. Never put game art in this repo; stills go to the art repo (`tools/mockups/3dsplus/spacing-trinkets-pockets-dec18/out/`) with the throwaway script, and that repo is pushed before any app change that needs it (it should not need any).
- **Acceptance:** a pure, tested function (or two thin callers over a shared one) with solid-block tests that keep `clear` between the shapes, plus the mock pairs above as cases (use `app/dev` checks like `SpotCheck`; art from the art repo's `art/` folder). Render stills (`app/dev/Render`, `mod.heartsOnTop` true): the four trinket pairs, and two cards, a card with a pill, a pill with a card, a card with a rune as pockets. (The passive-icon column does not exist in the app yet, so there is no icon space to follow and no still of it; do it with the passive-icon ticket.) Checks pass: SpotCheck, SwapCheck, Style, Stack, Tabs, Swap, WordInk, Gamma, MapZoom (as `docs/tickets-0.4.md`'s earlier tickets list them). Report the cold-computation time per pair on the desktop.
- **CHANGELOG:** one bullet under `## 0.5.1` / `### App` / `#### Changed`: "The second trinket and the second pocket item now sit a set distance from the first, measured on their drawn pixels, so differently sized items keep an even gap."
- **Not in scope:** version bump (0.5.1 is already set and unreleased), mod changes, releases, any other layout.
- **Result (Dec 18):** `Switch.secondarySpot` (the T80 search with the roles swapped) behind `Trinkets.tuck` (clear 6, cached per pair) and `Switch.tuck` (clear 14, `TUCK_DX` 0, `TUCK_DY` gone); `TuckCheck` holds the five mock pairs (the Flat Penny pair at exactly 3 on whole points: its start slide is 6 points higher than the mock's), `StackCheck` the solid-block cases. Stills in the art repo `tools/mockups/3dsplus/spacing-trinkets-pockets-dec18/out/t91/`. Follow-up (Dec 18, all 35,344 trinket and 10,201 pocket pairs checked with `AllPairs`, art repo `scripts/t91/`): a trinket secondary that would end left of `MIN_LEFT` now stays at `MIN_LEFT` and goes up (or back down) until 6 clear (1,243 pairs moved, none other; if that would leave the top of the screen it keeps the search's spot, which never happened); a hollow pocket primary (the no-picture outline, card 99) is filled solid before the search, and ink more than 4 points right of the column falls back to the 3-clear start (never happened). Gaps 6.00 to 7.21 (trinkets) and 14.42 to 15.81 (pockets); 27 pairs moved, all with card 99 as primary.

### T92 Map: rooms not lit as visited on Dross II, all lit in the mirror world `built; needs the Thor` (Sean, Dec 18)
- **Agent:** schoolbag-builder (Sonnet medium). No verifier. Mod only.
- **Symptom (Sean, Thor):** on a fresh Dross II (Downpour II presumably the same) the visited rooms show on the app's map but all in the dark unvisited grey. After the white fire turns the player into the Lost and takes them to the mirror world, every room of the floor shows in the light visited grey. Earlier note (Dec 11): going back to the normal Dross II then shows visited rooms correctly. Root cause **not known**: `mapInfo` (`mod/schoolbag/main.lua`, about line 963) reads `VisitedCount`, `DisplayFlags` and `Clear` from `level:GetRooms()` descriptors, and nothing checks that those are the current dimension's descriptors (the mirror world is its own dimension; `dimensionOf` in the leftovers block finds it by pointer hash).
- **Change 1 (candidate fix):** in `mapInfo`, for each room from `GetRooms()` take `visited`, `display` and `clear` from `level:GetRoomByIdx(d.SafeGridIndex, -1)` (the current dimension's descriptor), falling back to the `GetRooms()` descriptor when that call fails or returns nil. Keep `index`, `shape`, `type`, the `GridIndex >= 0` filter, the `display ~= 0 or isCurrent` rule and `left` exactly as they are. Do it inside `mapInfo` or a helper function of its own (no new main-chunk locals: the chunk is at the 200-local limit). Wrap game calls in the file's `try` helper.
- **Change 2 (evidence for /watch):** extend the existing /watch map section (find where `mapInfo`/the map is shown on `/watch`) with the current dimension (reuse `dimensionOf`; add no new local to the main chunk) and, per room on the map, `GetRooms()`'s VisitedCount and DisplayFlags next to the current-dimension descriptor's, so a mismatch is visible. Text only; **nothing new in the protocol or the app** (`map` fields unchanged).
- **Acceptance:** `tests/stub_isaac.lua` gets a per-dimension case (`GetRoomByIdx(idx, -1)` returning a descriptor that differs from `GetRooms()`'s for the same index); a new check (in `tests/check_leftovers.lua` or a small new test) proves the map's `visited`/`display`/`clear` follow the current-dimension descriptor, and that with no differing descriptor the output is identical to today's. `lua5.3` checks pass (`check_hud`, `check_hearts`, `check_twins`, `check_encode`, `check_net`, `check_leftovers`, `run_mod`), plus `python3 tests/check_workshop.py` and the changelog awk check. Report only what ran. Whether it fixes the Thor symptom can't be checked off-device; say so.
- **CHANGELOG:** one bullet under the current unreleased mod block (`### Mod 0.5.2`), `#### Fixed`: "Rooms you have visited on Dross II and Downpour II now light up on the map, and the mirror world no longer shows every room as visited."
- **Not in scope:** the app, the protocol, a version bump, the Workshop upload (waits for Sean's say-so, later with other mod changes).
- **Thor test (Sean):** fresh Dross II: visit 3 or 4 rooms, check the app's map and copy `/watch`; after the white fire, again. If it is still wrong, send `/watch` plus a photo of the game's own minimap: the ticket then needs the architect.
- **Result (Dec 18):** `fast.mapDesc` (in `main.lua` just above `mapInfo`) takes visited, display and clear from `level:GetRoomByIdx(idx, -1)`, falling back to the `GetRooms()` descriptor; `index`, `shape`, `type`, the filter and `left` still come from `GetRooms()`. `/watch` gets a `map:` line (dimension, then per room GetRooms visited/display against the dimension's, DIFFERENT where they disagree), fed by a new `mapWatch` field in `/state` (read only by `/watch`; `map` unchanged). `tests/check_leftovers.lua` has the per-dimension case (stub `W.dimDesc`, `W.noDimDesc`). Not checked: the Thor symptom.

### T93 Remove the in-run death screen: tabs keep showing their content after a death `built; needs the Thor` (Sean, Dec 18)
- **Agent:** schoolbag-builder (Sonnet medium). No verifier. App only (no mod or protocol change). Exempt from mock-ups: it removes a screen and shows nothing new.
- **Decision (Sean):** get rid of the death screen the app shows when the player dies (the ghost or loading drawing plus "<name> died..." drawn over the sheet). The Map tab keeps showing the map, Items the items, Notes the notes, until the player restarts or ends the run. Nothing replaces it.
- **Change:** in `app/src/main/java/io/github/seandettmann/schoolbag/core/`: `TabMap.draw`, `TabItems` (both the single-player and the Jacob & Esau paths, including the "strip is left blank after a death" rule and `!dead` in `detail`), `TabNotes.draw`, `Ui.mapButton` (`roomsShow`) and `Hud` (`ChallengeInfo.update(..., dead)`, the `deathPic = null` lines) stop special-casing `TabMap.dead(s)`; the tabs draw as in a live run. Remove what becomes unused: `TabMap.ghost`, `deathPic`, `deathBox`, `deathZoom`, `deathLayout`, `deathCy`, `DEATH_*` constants, `Ui.deathPic`, and `TabMap.dead` itself if nothing else uses it (delete `app/dev/DeathCheck.java`; trim `DrawingsCheck`'s in-run death-page sections).
- **Keep:** the between-runs welcome page's death line and ghost doodle (`Pages`, `Lines.DEATH`, `Pictures.DEATH` pool, `Ui.runEnded`/`killedBy`), `death.gameOver` in the protocol and the mod (the app still reads it in `HudView.runEnded` to choose the "loss" page when the run ends), and the mod's `death.killer`. Don't touch `docs/protocol.md` beyond a note if it describes the death screen.
- **Acceptance:** off-device checks pass: javac over core + dev, `StyleCheck`, `TabsCheck`, `ItemsCheck`, `NotesCheck`, `ChallengeCheck`, `WelcomeCheck`, `DrawingsCheck` (pool and welcome sections still pass), `RunFadeCheck`; add or extend one check proving a state with `death.gameOver` true draws the same Map, Items and Notes content as the same state with it false (the Select button still toggles follow/whole floor). Render stills of Map, Items and Notes with `gameOver` true for Sean (hearts left out, `mod.heartsOnTop` true); save them to `schoolbag-art` per CLAUDE.md. Report only what ran; the Thor behaviour is unverified.
- **Version and CHANGELOG:** check `app/build.gradle` against `gh api repos/seandettmann/schoolbag/releases`; app 0.5.1 is unreleased, so no bump. One bullet in the current unreleased App section, `#### Changed`: "After you die, the Map, Items and Notes tabs keep showing your run instead of the death page." Run the changelog awk check.
- **Thor test (Sean):** die; check Map, Items, Notes and Settings still show and respond; then restart or quit and confirm the usual between-runs death page appears.

## Passive run icons (Sean, Dec 11 and Dec 18 2026; drafted Dec 18 3:40 pm)

Supersedes the passive-icon part of "Requirements - 0.4.7 overrides (Dec 11)" where they disagree. Mock-ups are in the private art repo, `tools/mockups/3dsplus/passive-area-settings-icon-dec18/` (`out/mock_p2p3_{2,3,4}.png`, `out/mock_{3,6,10}.png`, `scripts/mock.py`). **Sean picked P3 (Dec 18, 3:36 pm)** because the icons stay visible while the game is paused.

**The rule (P3).** Icons sit in the right column between the secondary pocket item and the Map tab, right-aligned to x = 1228 (`W - DRAW_RIGHT_MARGIN`), filling **right to left, then top to bottom**, in this order: run status, mapping and shop effects, curses, destination. Each icon is a 16 x 16 art cell at a whole zoom, cells tight (pitch 16 x zoom).
- **Playing:** the area is from the secondary pocket's drawn bottom plus a gap (about y 320 with two cards; derive it from the same place `Hud` derives the secondary's spot, so it follows the T80/T91 rule) down to y 525 (clear of the Map tab's top). Zoom = the biggest of 4, 3, 2 at which all icons fit (4x: 2 per row; 3x: 3; 2x: 5). With 2 to 4 icons they draw at 4x.
- **Paused (the Gamekid showing, `Hud.pauseScreen`):** the area shrinks to the **band** from the same top to the Gamekid's top (about y 385; take it from `GK_CY` and the picture's height, not a number), about 60 high. The icons re-flow into the band at the biggest zoom that fits (3x for 1 to 3 icons, 2x for 4 to 10); what does not fit is hidden (more than 10 at 2x). The re-flow runs with the Gamekid's fade (`Ui.GK_MS`, 200 ms): each icon slides and scales between its two places; icons that drop out fade. The same pause signal as T88/T89 (no boss intro or floor change flash).
- **Sean (Dec 18, 3:46 pm):** icons draw at 4x whenever they fit (no 3x cap). No tap behaviour and no tooltip.
- **What the mod sends (T95, 6a1c4e8):** `run.difficulty` (hard, greed, greedier), `floor.curses`, `passives.achievementsOff`, `passives.maps` {treasure, blue, compass, mind}. **Never sent (no API found; an architect question for later): `daily`, `restock`, `dest`.** So this build draws only: Hard, Greed, Greedier, Achievements-off, the four map icons, the curses. Destinations, Daily and Restock are not drawn (their art is in the bundle, `pa_*`, for later; the 24-wide `pa_lamb` and `pa_megasatan` need a rule then). An absent `passives` or field is unknown: draw nothing for it (an older mod).

### T94 Art: the passive icons in the bundle `done` (Dec 18, 169e325 art, 5e385d6; identities to confirm: pa_noach, pa_restock, five curses) (builder, Sonnet medium; art repo first)
- **Change:** cut every icon in the Dec 11 list from `extraction/gfx/ui/hudpickups.png` (status and destination cells) and `mapitemicons.png` (map items, the eight curses in the `.anm2`'s frame order) into the bundle as regions `pa_<name>` (16 x 16), from the `.anm2` frame rectangles, not hard-coded; script `tools/artbundle/cut_passive.py` called from `build_bundle.py`. Names: `hard greed greedier noach daily treasuremap bluemap compass mind restock darkness labyrinth lost unknown cursed maze blind giant mom momsheart isaac satan bluebaby lamb megasatan hush delirium mother beast`. Sean confirmed the identities earlier; "Basement I" is dropped. Report cells that are unclear instead of guessing (the Dec 18 mock-up sheet is in the art repo's mock-up folder).
- **Acceptance:** bundle builds twice byte-identically; each region non-empty; a contact sheet in the art repo. Push the art before T96.

### T95 Mod: the data the icons need `done, partly` (Dec 18, 6a1c4e8; achievementsOff and maps only; Thor unverified) (builder, Sonnet high; protocol additive, `protocol` stays 1)
- **Already sent:** `run.difficulty` (0 normal, 1 hard, 2 greed, 3 greedier), `run.challenge`, `floor.curses` bits. Do not resend.
- **Add (new top-level object `passives`, left out when unknown, never null):** `daily` (bool), `achievementsOff` (bool: the run cannot unlock achievements), `maps` (`treasure`, `blue`, `compass`, `mind`: bool, only what the player has *and the game shows them*; the mod never sends what the game hides), `restock` (bool), `dest` (one of `mom momsheart isaac satan bluebaby lamb megasatan hush delirium mother beast`, left out when there is none; one at a time).
- **Constraints:** new code inside a function of its own (main.lua is at the 200-locals limit); documented in `docs/protocol.md`; stub and test cases in `tests/`; a `/watch` line for testing. Where the game offers no way to read one of these, say so in the report and leave the field out; do not guess from item ownership alone for `dest`.
- **Acceptance:** all 14 Lua checks plus a new one for the fields, `check_mod`, `tests/check_workshop.py`; CHANGELOG bullet under `### Mod 0.5.2` / `#### Added` ("The mod now tells the app which run modes, map effects and destinations are active, for the new icon area."). No Workshop upload (waits for Sean).

### T96 App: the passive icon area, P3 `built; needs the Thor` (Dec 18, 2a0c4d9, art stills 8172b23; PassiveIcons.java, PassiveCheck; gap 34 below the secondary pocket's ink and the 3x paused cap are the builder's choices to match the mock; Mind and Compass swapped per Sean) (builder, Sonnet high)
- **Mock-up:** picked (P3, above); exempt from new mock-ups. If the area's top cannot follow the secondary pocket within 3 points of the mock's y 320 with two cards, stop and report.
- **Change:** the rule above in `Hud` (a pure, tested layout function `PassiveIcons.layout(count, top, bottom, paused)` returning zoom and cell positions so the pause re-flow can interpolate); fall back to nothing when `passives` is absent (an older mod): `difficulty` and `floor.curses` alone may draw their icons. Icons draw behind nothing and never over the Gamekid, the pockets or the Map tab. They fade out and in with the run's other column items on run start and end (W3) and follow the stack's brightness rules (full brightness; the tabs' dimming does not apply).
- **Acceptance:** a check (`app/dev/PassiveCheck`) proving: 2, 3 and 4 icons give 4x playing and 3x, 3x, 2x paused; 10 fit the band at 2x and an 11th is hidden; no icon rect intersects the Gamekid, the pocket masks or the Map tab; the re-flow's first and last frames equal the two static layouts. Render stills (`mod.heartsOnTop` true, hearts out) of 2, 3, 4 and 10 icons playing and paused, saved to the art repo; `StyleCheck`, `TabsCheck`, `StackCheck`, `SwapCheck`, `WordInkCheck` pass.
- **CHANGELOG:** `## 0.5.1` / `### App` / `#### Added`: "A column of small icons under your pocket items shows your run's mode, map effects, curses and destination, and stays visible while the game is paused."
- **Thor test (Sean):** Hard mode run with a Treasure Map or Compass, and a curse; pause and resume; boss intro and floor change must not flash the Settings icon or jolt the icons.

### T97 Passive icons: re-flow overlap and the area's jumping top `done` (Dec 18, 01076e1, art 85ce172; Thor unverified) (Sean, Dec 18 4:07 pm; builder, Sonnet medium; app only)
- **Fix 1, overlap:** during the 200 ms pause re-flow (`PassiveIcons.frame`, `Hud.passiveIcons`, driven by `ui.gkAlpha`), an icon that is dropped (more than fit at the paused zoom) or that must clear the Gamekid fades out fast enough never to be seen over the fading-in Gamekid, and fades back in late enough on resume. Rule: in every frame, for every icon whose rect intersects the Gamekid's drawn box, `icon alpha x gkAlpha <= 0.1`. Dropped icons stay put and fade (no slide). Kept icons slide and scale as now.
- **Fix 2, jump:** the area's top (`Hud.passiveTop`, derived from the pocket items' drawn layout) eases to its target over 200 ms whenever it changes (a second pocket item appearing or disappearing, a pocket swap or flip finishing, a trinket-style change), instead of jumping. Icons slide with it. At rest it equals today's value exactly (y 320.0 with two cards, 288 with card + pill). State lives in `Ui` (like `gkAt`); the pure layout function stays pure.
- **Acceptance:** `PassiveCheck` extended: the overlap rule at 10 sampled frames of a 4-to-11 icon re-flow, both directions, and a reversed fade; the eased top's first and last frames; the static cases unchanged; every earlier check from T96 still passes; stills of a pocket change mid-ease and a 12-icon pause mid-fade saved to the art repo under `tools/mockups/3dsplus/passive-icons-app-dec18/`. No CHANGELOG bullet (polish on an unreleased feature). Thor behaviour unverified.

### T98 Passive icons: what the mod can read `done` (answers below in T99; Sean, Dec 18 4:07 pm; architect, Opus high, read-only; research and a written spec, no code)
- **Questions:** (1) can the mod tell a Daily Run? (2) is Restock a collectible (the shop's restock effect), and so readable like the map items? (3) what is the run's "destination" the game's HUD shows with `hudpickups` Destination icons, and what API or state exposes it (Mom, Mom's Heart, Isaac, Satan, Blue Baby, Lamb, Mega Satan, Hush, Delirium, Mother, Beast)? (4) verify the four map item ids the mod uses (Compass 21, Treasure Map 54, Blue Map 246, The Mind 333) against `items.xml` in the art bundle, and say what the game's minimap actually requires (item ownership only? Curse of the Lost, Greed mode, Tainted Cain etc.), so `passives.maps` can follow the same rule.
- **Sources:** the art bundle's data (`schoolbag-art/art/data`, `schoolbag-art/extraction`), the repo's stubs and docs, REPENTOGON and IsaacDocs pages (WebFetch), the mod code. Report each answer with its source and confidence; say plainly what cannot be determined without running the game. Never guess `dest` from item ownership.
- **Deliverable:** a short spec for a follow-up mod ticket (fields, API calls with feature detection, the rule, test stubs) for each question that has an answer; for the rest, exactly what Sean would have to capture on the Thor (a `/watch` readout, a log line) to find out.

### T99 Passive icons: Restock, challenge destination, and a daily probe `built, pushed; Thor unverified` (Sean, Dec 18 4:30 pm; builder, Sonnet medium; mod and app; from the T98 research)
- **Findings (sourced, T98):** Restock is collectible **376** (`extraction/items.xml`), shown under the minimap like the map items. The four map ids (21, 54, 246, 333) are right. The Destination icon exists only on **challenges and daily runs**, never on a normal run. Challenge destinations need no mod change (`run.challenge` plus `GameData.challengeGoal()`, rule in `tools/artbundle/cut_goals.py`). A daily needs REPENTOGON (`Isaac.GetPersistentGameData():GetEventCounter(191)` is DAILY_RUN_IS_ACTIVE but may stick after a death or quit; `DailyChallenge.GetChallengeParams()` gives today's goal flags). Whether a run *is* the daily cannot be settled without the game.
- **Part A, mod, Restock:** in `fast.passives` add Restock (id 376) to the ids table so it is sent as `passives.maps.restock`, same ownership rule, left out under Curse of the Lost with the others; `docs/protocol.md` `passives` updated (remove restock from "not sent"); `tests/check_passives.lua` cases with and without `W.items[376]`.
- **Part B, mod, daily probe (temporary, testing only):** an optional `passives.probe` object, each value read through `try()` and left out when unavailable: `dailyCounter` (`GetEventCounter(191)`), `custom` (`game:GetSeeds():IsCustomRun()`), `gp` and `dp` (each `{e, alt, secret, mega, beast}` from `game:GetChallengeParams()` and `DailyChallenge.GetChallengeParams()`: `GetEndStage`, `IsAltPath`, `IsSecretPath`, `IsMegaSatanRun`, `IsBeastPath`), `lf` (`level:GetStateFlag(7..10)`), `has376`. Shown on the `/watch` passives line; documented as testing-only and removable. No `daily` and no `dest` field yet. New code inside `fast`, no new main-chunk locals; stubs/tests for the probe present and absent.
- **Part C, app:** draw `pa_restock` from `passives.maps.restock` (after compass, before mind; an absent field draws nothing). Draw the **destination** icon for a challenge run: the goal from `GameData.challengeGoal()` for `run.challenge`, mapped to `pa_mom pa_momsheart pa_satan pa_isaac pa_lamb pa_bluebaby pa_megasatan pa_hush pa_delirium pa_mother pa_beast` (check the exact `goal_<name>` to `pa_` name mapping and the heart naming), last in the order (status, mapping, curses, destination). `pa_lamb` and `pa_megasatan` are 24 wide (art about 21): the layout must size each cell by its region's width (pitch width x zoom), whole zoom, cols/rows fit as before, tests for a row with a wide icon at 4x, 3x, 2x, in the band, and in the reflow. A normal run draws no destination.
- **Not in scope:** `passives.daily`, `passives.dest` from the mod (they wait for the probe's evidence), the Mind-overrides-others rule (Sean's call, asked), the Workshop upload.
- **Acceptance:** the 14 Lua checks, `check_passives.lua`, `check_mod`, `check_workshop.py`; javac over core + dev; `PassiveCheck` extended and passing; StyleCheck, TabsCheck, StackCheck, SwapCheck, WordInkCheck, TuckCheck, SpotCheck, GammaCheck; stills (hearts out) of Restock + a map item, a challenge run's destination (one wide icon, one normal), playing and paused, saved to the art repo. CHANGELOG: Mod 0.5.2 `#### Added`: "The mod now also tells the app when you hold Restock." App `#### Added` bullet reworded to mention the destination icon in challenges. Thor: unverified.
- **Sean, Dec 18 4:16-4:18 pm:** when The Mind is held it replaces the Treasure Map, Blue Map and Compass icons (built, c465578); Restock keeps drawing alongside it (confirmed).

## Backgrounds: Angel, Scarred Womb and the Ascent (Sean, Dec 18 2026, 5:15 to 6:45 pm)

Mock-ups are in the private art repo, `tools/mockups/3dsplus/backgrounds-scarred-angel-dec18/` and `.../backgrounds-ascent-dec18/` (`out/`, `patches/`, `scripts/`, README). **Sean's picks:** Angel option 1 (big diagonal slabs, patch `n_A1`), Scarred Womb option 5 (scattered scars, patch `n_S5`, 288 x 144), and for the Ascent the **dawn gradient** (row 5 of `out/asc_route.png`; function `o5` in `scripts/gen.py`). Why: the old Angel patch was the L-room checker sheet (small squares) and the old Scarred patch was a floor crop darkened by 0.31 (flat muddy brown). The dynamic looks only ever use floor interiors, never walls (by design: crops avoid walls so the HUD text stays legible).

### T100 Art: Angel slabs and Scarred scatter in the dark looks `ready` (builder, Sonnet medium; art repo first; no app code)
- **Change:** in `tools/artbundle/cut_backdrops.py`, replace the dark patches `bdd_angel` and `bdd_scarred`. Angel: `10_cathedral.png`, `blend` crop (70, 72, 92, 48) with a 12 px blend margin, then contrast gain 1.2 and scaled to mean luminance 42 (see `n_A1` and `scripts/set2.py` `P['A1']`). Scarred: the 144 x 72 floor crop (`16_the scarred womb.png`, (64, 64)) mapped to the blood palette `gmap(..., (30,7,9), (110,28,26), 1.2, 3.0)`, tiled 2 x 2 to 288 x 144, with 9 scar stamps from `16_the scarred womb_nfloor.png` stamped at positions from `random.Random(5)` with wrap-around (see `P['S5']` in `scripts/set2.py`; the stamp list, the alpha rule with the 4 px edge falloff and the stamp palette are there). Port the logic into the cut script as new modes; deterministic.
- **Constraints:** Scarred's region is 288 x 144 (the app tiles by region size, so no app change). The pale patches (`bd_angel`, `bd_scarred` if any) are no longer drawn: keep them building, their look is the builder's call. Game art stays in the art repo; push it before anything else.
- **Acceptance:** `cut_backdrops.py` run twice gives byte-identical output; `bdd_angel` equals `patches/n_A1.png` and `bdd_scarred` equals `patches/n_S5.png` pixel for pixel (before packing); mean luminance of each at most 45; the script's seam checks pass (Angel's horizontal seam ratio 0.37, vertical 0.92 in the mock); other `bd_*` and `bdd_*` regions unchanged (same pixels); `BackdropsCheck` passes. Render stills (hearts out) of an Angel room (`roomtype=15`) and Scarred Womb (`roombackdrop=12`) into the art repo next to the mock-ups.
- **Release:** the art ships with the next app release (raise `versionName`, new CHANGELOG section). Bullet under `### App` / `#### Changed`: "The Angel room and Scarred Womb backgrounds are redrawn with the game's own stone slabs and scarred flesh."

### T101 Mod: Ascent probe for `/watch` `ready` (builder, Sonnet medium; mod only; testing only)
- **Why:** the dawn gradient (T102) needs to know the player is on the Ascent and how far up they are. The notes disagree on the route, order and backdrop ids of the Ascent's mock floors, so nothing can be designed on it yet.
- **Change:** an optional `floor.ascentProbe` (left out when nothing could be read; each value through `try()`; new code inside `fast`, no new main-chunk locals): `isAscent` (`Level:IsAscent()`), `stage` and `stageType` (as already sent), `backdrop` (`Room:GetBackdropType()`), `name` (`Level:GetName()` if available), `rooms` (`level:GetRoomCount()` if available). Shown on the `/watch` floor line; documented in `docs/protocol.md` as testing-only and removable. Stubs and a check in `tests/`.
- **Acceptance:** the 14 Lua checks plus the new one, `check_mod`, `check_workshop.py`. CHANGELOG under the mod block `#### Added`: "The mod can now tell the app when you are on the Ascent." No Workshop upload until Sean says.
- **Then (Sean, on the Thor):** take a Dad's Note run (or console `giveitem`, then the Strange Door) and photograph `/watch` on every Ascent floor: floor name, stage, stage type, backdrop id, `isAscent`. That is the evidence T102 needs.

### T102 App: the Ascent's dawn gradient `needs evidence` (T101's captures; do not start) (builder, Sonnet high)
- **Spec (Sean's pick):** on Ascent floors, draw over the floor's own look a vertical gradient from the look at the bottom to Home's warm light at the top, stronger the further up the route. From `scripts/gen.py` `o5`, in art pixels (3x on screen): `t(y) = clamp(1 - y / (0.95 H), 0, 1) ^ 0.9 * (0.55 + 0.45 w)`; `lit = ground * 0.5 + (49, 39.5, 32) * 1.9`; `out = ground * (1 - t) + lit * t`; `w = (i + 1) / 7` for the i-th Ascent floor of 7; **Home draws plain** (no gradient). Mean luminance of the Caves mock was 64 against about 42 normally, so the header text's contrast must be measured (`BackdropsCheck` text-contrast rule over every look) and the strength lowered if it fails.
- **Needs (T101):** how the app knows it is on the Ascent (`isAscent`), the floors' order and count (the `7` and `i` above), and each floor's backdrop id, so the floor looks themselves are right. The route in the mock-up (Mausoleum, Depths, Mines, Caves, Downpour, Basement, Home) is unconfirmed.
- **Also:** the gradient crossfades with the floor change like any look (`Backdrops.fadeMs`); a cache key part (e.g. `+dawn3`) so it is not redrawn per frame; Pale and Dirt modes show none; `Render` option `ascent=<i>` for stills; checks and stills as the other backgrounds tickets.

### T103 Design then app: sparse floor decals, randomly, inside Dynamic: design done, split into T103a and T103b below
- **Sean's pick (Dec 18, 7:07 pm): C2**, the floor's own prop decals stamped on the ground, sparse: about 46 stamps per full screen, no clusters. Mock-up `tools/mockups/3dsplus/backgrounds-immersive-dec18/` in the art repo: `out/decals_options.png` row C2, `scripts/gen3.py` (`make(name, 'C2')`), README. Sean's rule: **not distracting**; C1 (about 22) was the fallback if C2 reads busy on the Thor.
- **Sean, Dec 18 7:20 pm: part of Dynamic, random, no new mode and no setting.** "Maybe the background has a texture or maybe it doesn't, who's to know?" Every floor look (25, listed in `scripts/gen4.py`, the Angel and Scarred picks as ground) has two variants: plain and with decals. Each time the floor look is chosen (a floor change), the app rolls once: decals with chance 1/2 (my default; Sean can change it), and if yes, a fresh set of decal positions. The roll is kept for as long as that floor look stays up, so nothing flickers or reshuffles on a redraw, a pause or a room change. The same rule applies on the Ascent. Pale and Dirt never show decals. Tests inject the roll and seed.
- **Recipe (from `gen3.py`):** components 12 to 600 px² cut from the floor's props sheet; 46 stamps at uniform random places on the 414 x 360 art screen, skipping the area under the parchment (`70 < x < W-100 and 80 < y < H-75`); each stamp darkened by `min(1, dark_k * 1.25)` and drawn at full alpha; a given seed gives the same stamps every time (the seed is rolled per floor change, see above).
- **Design step (architect, spec only):** the mock stamps a full-screen image, but the app tiles a 144 x 72 region at 3x, so decals baked into the tile would repeat every 144 px and look like wallpaper. The spec picks one of: (a) stamp the decals at draw time into the cached background (cache key part `+decals`, crossfade like any look, no per-frame cost), or (b) a per-floor full-screen sprite in the bundle. Say which (the roll must feed the cache key), how it fits `Backdrops.draw`, memory, and the Render option for stills. Which props sheet each floor uses and how every floor look (not only the six mocked) maps to one.
- **Not mocked yet:** only Basement, Caves, Depths, Womb, Downpour and Corpse were shown. For the other floor looks, Angel and Scarred Womb, the builder renders C2 stills (hearts out) into the art repo and **Sean looks before the release** (do not ship an unseen floor).
- **Acceptance (builder):** same seed gives identical output; roll kept stable across redraws, pause and room changes, re-rolled only on a floor change; chance and seed injectable for tests; ground mean luminance of every look stays at most 45 and the header text contrast check (`BackdropsCheck`) passes with decals on; StyleCheck, TabsCheck, StackCheck, SwapCheck, WordInkCheck, TuckCheck, SpotCheck, GammaCheck; javac over core + dev; stills of all looks playing and paused saved to the art repo. Art goes in the art repo first. CHANGELOG `### App` / `#### Added`: "Each floor's background now has a few of that floor's own bones, plants and rubble scattered on the ground."
- **Release:** with T100 in the next app release (raise `versionName`, new CHANGELOG section).
- **Ascent:** T102's dawn gradient is drawn over whichever variant was rolled; still `needs evidence`.

#### T103 design (architect, Dec 18): decisions both tickets follow
- **Stamp at draw time into the cached floor bitmap** (not per-floor sprites: 25 x 414x360 would be about 15 MB decoded and positions would be fixed). The roll goes in the cache key as `@<hex seed>` (e.g. `dynamic:caves/curse@1f3a+scatter`); the existing `Fade` crossfades on a key change; zero per-frame cost; cache still at most two bitmaps.
- **The roll is tied to the floor's identity** (`FloorFade.identity`: stage, stageType, mirrored, altPath), not the room: room changes, special rooms and back, pauses and redraws give the same key. Not saved across an app restart (a restart mid-floor re-rolls; accepted). **Sean, Dec 18 7:28 pm: the mirror world does not re-roll.** The decal roll's identity ignores `mirrored` (stage, stageType, altPath only; `FloorFade.identity` itself is unchanged), so going into the mirror and back to Downpour or Dross gives the same decals as before.
- With no roll the key is exactly today's, so every existing key and check is unchanged. Pale and Dirt get none; special room looks get none unless they are also the floor's look; no decals on the planetarium (COVER).

### T103a Art: decal sprites in the private bundle `ready` (builder, Sonnet medium; art repo first; no app code)
- New `tools/artbundle/cut_decals.py`, called from `build_bundle.py` (new `--grid <gfx/grid>` next to `--backdrop`); can also run alone against `schoolbag-art/art`. Table: `F` from `scripts/gen4.py` in the art repo's `backgrounds-immersive-dec18` (25 looks, borrowed props included) plus `mirror_downpour` and `mirror_dross` using Downpour's and Dross's sheets.
- Components: as `comps_of` in `scripts/gen3.py`: RGBA, mask alpha > 40, label `binary_dilation(mask, 2)`, keep masked area 12 to 600 px², crop the whole bounding box. scipy is already used by `cut_walldoodles.py`.
- Darkening baked in: `k = min(1, dark_k * 1.25)`, `dark_k = min(1, luma(bundle look region) / max(1, luma(raw sheet[64:136, 64:208])))`; look region is `floor_basement` for basement, `bdd_<look>` otherwise, read from the bundle being built; multiply RGB, leave alpha. Run **after** `cut_backdrops` (T100's new Angel and Scarred feed k).
- Packing: each unique (props sheet, k rounded to 0.01) group once on `sheets/decals.png`; regions `dc_<look>_<i>` for every look (looks sharing a group point at the same rectangle); clear old `dc_` keys first as `cut_backdrops` does; print count per look and the sheet size.
- Acceptance: every look has at least one decal; two runs byte-identical; sheet size reported (estimate under 1 MB decoded); other regions unchanged; push the art repo before any app change. No CHANGELOG entry (the app ticket has it). Open: Angel's k uses `10_cathedral.png` as in the mock, while the room look `angel` uses `10_lcathedralfloor.png`; confirm.

### T103b App: random decals inside Dynamic `ready` after T103a is pushed (builder, Sonnet medium)
- **`core/Decals.java`** (pure): `public static float CHANCE = 0.5f`, `chance`, `Decals(Random)`, `id`, `on`, `seed`. `track(state)`: `nid` = the roll identity (`FloorFade.identity` without `mirrored`); null does nothing; if `nid` differs from `id` set `id`, `on = rnd.nextFloat() < chance`, `seed = rnd.nextInt() | 1`. `reset()` sets `id` null. `force(on, seed)` (id `"*"`) for Render. `seedFor(s)`: the seed if on and (id is `"*"` or equals `identity(s)`), else 0. `Ui` gets `public final Decals decals = new Decals(new Random())`.
- **`HudView`:** when `live()` call `ui.decals.track(state)` (near line 295); where `floorFade` is reset for a new or rejoined run (near line 161) also `ui.decals.reset()`. Do not reset when the run isn't live (the run-end fade holds its key).
- **`Backdrops`:** `DECAL_LOOKS` = the 25 plus the two mirror looks. In `key()`, in Dynamic, when the base of `look(s, ui)` (curse stripped) equals `floorLook(s)`, is in `DECAL_LOOKS` and `seedFor(s) != 0`, add `"@" + Integer.toHexString(seed)` after the look. In `draw()` split the look on `@` before the CURSED handling (`Integer.parseUnsignedInt(hex, 16)`); after `p.tile`, before the curse wash, `stamp`: probe `p.size("dc_"+base+"_"+i)` for n (n = 0 draws nothing, so old bundles are fine); `Random r = new Random(seed)`; 46 points `ax = r.nextInt(414)`, `ay = r.nextInt(360)` rejecting `70 < ax < 314 && 80 < ay < 285`; then for each, `p.sprite("dc_"+base+"_"+r.nextInt(n), ox + ax*3, oy + ay*3, 3, 1f)` with `ox = x + (w-1242)/2`, `oy = y + (h-1080)/2`.
- **`dev/Render.java`:** option `decals=<hex>|off` (default off, existing stills unchanged), documented in the class comment.
- **Must stay unchanged:** every existing key string and check using one (`BackdropsCheck.keys`, `FloorFadeCheck`); `look()`, `dark()`, `Style.onGround`; Pale and Dirt; the protocol.
- **Acceptance:** new `dev/DecalsCheck.java` with `Random(1)`: chance 1: same identity with another room type or backdrop gives the same seed, a new identity a new seed, leaving and returning from a shop room the same key; chance 0 no `@`; Pale and Dirt never `@`; a shop room on a floor no `@`; a curse room `/curse@hex`; `seedFor` on another floor's held state 0; same key twice identical pixels, two seeds different pixels; a bundle without `dc_` regions draws as the plain key. `BackdropsCheck.contrastOnArt`: every `DECAL_LOOK`, plain and `/curse`, seeds 1 to 8, existing floors (4.5 on the mean, 3.0 on the worst tenth) pass, plus mean luminance at most 45; if a look fails lower that look's k in a cutter override table, never the floors. StyleCheck, TabsCheck, StackCheck, SwapCheck, WordInkCheck, TuckCheck, SpotCheck, GammaCheck; javac over core + dev. Stills (hearts out), `decals=1f3a`, every look, playing and paused, under `tools/mockups/3dsplus/decals-<date>/` in the art repo; **Sean reviews the floors not mocked before release** (the mock covered all 25 looks; check the parchment keep-out against the real parchment bounds in a still).
- **CHANGELOG:** `### App` / `#### Added` in `## 0.7.0`: "Each floor's background now has a few of that floor's own bones, plants and rubble scattered on the ground."
- **Risks:** a bright decal right under the header text could read badly on the Thor without failing the global contrast check (then add a keep-out band at the top); the decal sheet's memory on the Thor is unverified; if C2 reads busy, C1 is one constant (22).

## Enhanced Boss Bars (EBB) baked into the mod (Sean, Dec 19 2026; spec in the Project doc "Spec - EBB vendored into Schoolbag (Dec 19)")

Sean's decisions: EBB (github.com/Wofsauge/Enhanced-Boss-Bars, MIT, Copyright (c) 2026 wofsauge, permission and licence on issue #34, credit required; sprites by Blind and Ferry) is vendored under `mod/schoolbag/vendor/ebb/`, shows only while the app has hidden the game's HUD, and is credited everywhere (wording refined later). Pinned upstream commit: `e04d51992c03cc436b32e6827a5326595cf4614c`. The four community bar designs (`bossbar_design1-4`) and the Agnry Faic icons **stay in** (Sean); a follow-up question is open on issue #34, and dropping them is one EXCLUDE line. Our earlier own-art boss bar plan is shelved (art repo `tools/mockups/3dsplus/boss-bars-batch1-2026-12-18/`).

### T104 Vendor EBB: import script, notice, CI guard `ready` (builder, Sonnet medium)
- **Objective:** `tools/update_ebb.py --ref <sha>` (default: the ref in `mod/schoolbag/vendor/ebb/UPSTREAM`): clone upstream into a fresh temp dir **outside the repo**, check out the ref, then fully replace `mod/schoolbag/vendor/ebb/` (main.lua, config.lua, bossbar_data.lua, mcm.lua, LICENSE, credits.txt, README.md) and `mod/schoolbag/resources/gfx/ui/schoolbag_ebb/{bosshp_icons,bosshp_bars}/` (upstream `resources/gfx/ui/bosshp_icons` and `bosshp_bars`, tree kept intact). Write `UPSTREAM` (url, sha, commit date, fetch date, LICENSE sha256, the exclusions with reasons). Add `mod/schoolbag/THIRD_PARTY_NOTICES.txt` (credit line, then the full MIT text with "Copyright (c) 2026 wofsauge", verbatim) and `tests/check_vendor.py` wired into `.github/workflows/mod.yml`'s test step. First import at the pinned sha.
- **Decisions:** zero patches to vendored files (the patch set `tools/ebb_patches/` is empty by design; the script applies any `*.patch` with `git apply --check` first and fails on a reject). EXCLUDE list, each with a reason: upstream's four blank `ui_bosshealthbar{,_mini,_static,_stone}.png` overrides (they would hide the vanilla bar even with the HUD showing); and three icons that contain game pixels (verified by pixel match against the game's UI sheets): `bosshp_icons/boss.png`, `bosshp_icons/miniboss.png`, `bosshp_icons/altpath/great_gideon.png`. Not shipped: `metadata.xml`, `.ipynb`, `.gitignore`. Community designs and Agnry Faic icons are **included**. The script asserts the anchors the T105 shims rely on and exits non-zero if any is missing: the line `HPBars = RegisterMod(`; `require("config")` before `require("bossbar_data")`; `HPBars.iconPath` or the `iconPath =` assignment; `function HPBars:onRender`; no new global assignment; no new `require` names; no load-time REPENTOGON or StageAPI use other than the render-hook choice near upstream L752 to L758; every gfx path the Lua builds or an anm2 references resolves in the shipped tree (allowlist one known-dangling upstream reference: `default_overlay.anm2` to `..\custom_bosshp_default.png`; allowlist the three excluded icons, whose references T105 redirects).
- **`tests/check_vendor.py`:** `vendor/ebb/LICENSE` exists and holds the MIT text with "Copyright (c) 2026 wofsauge"; `THIRD_PARTY_NOTICES.txt` exists and contains the MIT text; `UPSTREAM` has a 40-hex sha; gfx references resolve (with the allowlist above); no excluded filename is present; every PNG under `mod/schoolbag` is inside `resources/gfx/ui/schoolbag_ebb/` or is an already-existing Schoolbag file (list the existing ones explicitly so nothing new can sit at a vanilla path).
- **Constraints:** no edits to vendored files; scratch clone outside both repos; no game art in the repo; idempotent; run Python with `-I`. Do not touch `main.lua`.
- **Acceptance:** a second run of `update_ebb.py` produces no diff; `check_vendor.py` passes, and fails on a planted `resources/gfx/ui/ui_bosshealthbar.png`, on a missing LICENSE and on a planted `boss.png`; the existing checks (16 Lua checks, `check_mod.py`, `check_workshop.py`) pass; the Workshop upload folder size is reported. CHANGELOG not touched here (T107).
- **Paths:** `tools/update_ebb.py`, `mod/schoolbag/vendor/ebb/`, `mod/schoolbag/resources/gfx/ui/schoolbag_ebb/`, `mod/schoolbag/THIRD_PARTY_NOTICES.txt`, `tests/check_vendor.py`, `.github/workflows/mod.yml`.

### T105 Mod: EBB adapter, HUD-hidden gating, three skull icons, classic fallback `ready` after T104 (builder, Sonnet high; then schoolbag-verifier)
- **Objective:** replace the summed boss bar's main-chunk locals (`BOSSBAR_*`, `boss`, `bossBar`, `scanBosses`, `drawBossBar`, main.lua about 3200 to 3233) with one `local bossBars = (function() ... end)()` block (main.lua is at the 200-locals limit; net locals must go down). It loads EBB at mod load time under shims and draws it from `drawStandIns` only while `SchoolbagHudHidden and run.inRun`.
- **Loader (option b, from the spec):** inside the block, save `RegisterMod`, `require`, `HPBars`, `StageAPI`, `REPENTOGON`; install a fake mod object (`AddCallback`/`AddPriorityCallback` no-ops, `HasData` false, `SaveData`/`LoadData` no-ops); set `StageAPI = nil`, `REPENTOGON = true` so EBB's render-hook choice lands on the fake's AddCallback; remap `require("config")` and `require("bossbar_data")` to `include("vendor.ebb.<name>")` (setting `iconPath`/`barPath` on the fake to `gfx/ui/schoolbag_ebb/bosshp_icons/` and `.../bosshp_bars/` before they load), `require("mcm")` to nothing; `pcall(include, "vendor.ebb.main")`; **restore every saved global on every path**. Never call EBB's `OnGameStart` (no badload test, nothing saved). Each draw: `local prev = HPBars; HPBars = ebb; pcall(ebb.onRender, ebb); HPBars = prev`. New run (`MC_POST_GAME_STARTED`): `ebb.currentBosses = {}`.
- **Three skull icons:** the three excluded icons are replaced at runtime by references to the game's own sheets, never copies: a small anm2 of ours (generated by a `tools/` script, numbers only) per icon that crops the skull from the game's `ui_bosshealthbar.png` (generic boss), `ui_bosshealthbar_mini.png` (miniboss) and `ui_bosshealthbar_stone.png` (Great Gideon), sized and offset to sit in EBB's 32 px icon frame; redirect EBB's three references to them (in our adapter, not in vendored files). Skull positions in the vanilla sheet: bar sheets are 150x64 (skull in the lower 32 rows, about x3 to 19); the builder measures exact crop boxes from the art repo extraction and puts only numbers in the repo. **Unverified, needs Thor test:** that anm2 spritesheet paths can point at the game's own `gfx/ui` sheets from our resources (our current `schoolbag_bossbar.anm2` already does this with `ui_bosshealthbar.png`, which is the precedent).
- **Modes and conflicts:** global `SchoolbagBossBars`: nil or `"ebb"` (default, also for the test build) or `"classic"` (the old summed bar, kept as the fallback: used when EBB fails to load or draw, logged once, for the rest of the run). If a real EBB is installed (`type(HPBars) == "table" and HPBars ~= ours` at draw time) draw neither and let theirs run. Mode (`ebb`/`classic`/`external`/`failed`) and a `perf.note("bossbars")` timing shown on `/watch`. **No protocol change.** No MCM, no saving. `EBB_OVERRIDES` empty table in the adapter for later tuning (never edit vendored `config.lua`). Scan for the classic bar only in classic mode.
- **Version and docs:** mod version 0.7.0 in `main.lua` and `metadata.xml`; update the version line in `CLAUDE.md`; CHANGELOG mod block `### Mod 0.7.0` / `#### Added`: "Boss health bars now use Enhanced Boss Bars by wofsauge." (credits text in T107).
- **Acceptance (offline):** `luac5.3 -p` on main.lua and the vendored Lua; the 16 existing Lua checks (`check_banners` unchanged); `check_mod.py`; `check_workshop.py`; `check_vendor.py`; new `tests/check_ebb.lua` with a fake Isaac API (`include` mapped to files, minimal Sprite/Font/Vector/Color): EBB loads through the shims and the globals `HPBars`, `require`, `RegisterMod`, `StageAPI`, `REPENTOGON` are restored afterwards; a pre-existing fake real-EBB global gives mode `external` and nothing is drawn; with a boss entity and HUD hidden the EBB sprite paths are under `schoolbag_ebb`; HUD visible gives zero EBB work and no draws; `onRender` erroring falls back to the classic bar; the three icon anm2 files reference only game sheet names (no PNG of game art added). Then `schoolbag-verifier` (compatibility, load order and global restoration are the risks).
- **Thor-only (list in a new `docs/thor-checklist-0.7.0-ebb.md`):** an EBB bar and icon with the app connected and no game bar; app closed gives the game's bar only; multi-boss layout vs the Jacob and Esau corners and HUD offset; `lua SchoolbagBossBars="classic"`; no stale bars after room exit or continue; no red "could not load" text; real EBB also installed gives one set; icon sharpness; the three skull icons render; `include("vendor.ebb.main")` resolves; the game's bar stays hidden while the HUD is hidden.
- **Stopping point:** everything passes offline and is pushed to `main`. **No Workshop upload** until Sean says.

### T107 Credits `ready` after T104 (mechanical, Sonnet low)
- `README.md`: a "Credits and game art" line with a link to Enhanced Boss Bars by wofsauge (sprites by Blind and Ferry; further credits in `mod/schoolbag/vendor/ebb/credits.txt`), and a licence note: files under `mod/schoolbag/vendor/ebb` and `mod/schoolbag/resources/gfx/ui/schoolbag_ebb` are MIT (see the LICENSE there), not GPL-3.0. `mod/schoolbag/metadata.xml` description: one sentence crediting EBB by wofsauge. App About page (`Pages.java` about lines 595 to 606): "Boss bars: Enhanced Boss Bars by wofsauge (MIT), sprites by Blind and Ferry." Wording is a first pass; Sean will refine. CHANGELOG bullet is in T105.
- **Acceptance:** CHANGELOG awk check and `check_workshop.py` pass; the app builds (javac over core + dev).

### T108 Thor checklist and private test upload `needs Sean's yes` (do not start)
- The checklist file is written in T105. The private Workshop test upload is started only on Sean's say-so, via the documented dispatch call.

### T109 EBB provenance `needs evidence` (do not start)
- Block-match the remaining EBB icons and bars against the full game `gfx` (bosses, monsters) on a machine with a full extraction; read wofsauge's reply on issue #34 about the community designs and Agnry Faic icons.

## Hold to restart the run (Sean, Dec 19 2026)

Sean: holding R on the keyboard restarts the run; he wants a held controller combination to do the same. Decisions: **Select + X**, held about **1 second** (like R), **no on-screen indicator**, **always on** (no setting, no protocol change), and **documented as a feature** so players know how to do it. No visual change, so no mock-up. A Help-page line in the app is *not* part of this ticket (it is a visual change; Sean decides after this).

### T110 Mod: hold Select + X to restart the run `built, mod 0.7.2 uploaded; Thor test pending` (builder, Sonnet medium; mod and docs only)
- **Objective:** while a run is going, if the same gamepad holds the Map action and the X-button action together for 60 render frames (1 s) without a break while the pause menu is open, the mod starts a new run exactly as holding R does.
- **Decisions and facts:**
  - Map is `ButtonAction.ACTION_MAP` (the mod already reads it in `signals.watchMap` with `enum(ButtonAction, "ACTION_MAP", 13)` and `Input.IsActionPressed`; follow that pattern, with `try`). On the Xbox layout the game maps X to **shooting left** (`ACTION_SHOOTUP`), so test that action, not a button name; use the `enum(ButtonAction, name, fallback)` helper with the real number (`ACTION_SHOOTUP` is 4).
  - **Gamepads only, per controller:** loop `Input.IsActionPressed(action, ci)` over each human player's `ControllerIndex`, and ignore keyboard (Rep+ 1.9.7.19: keyboard is -2, pads start at 0; skip any `ci < 0`). Both actions must be held on the **same** controller. The keyboard keeps R, and Tab + Left arrow must never restart.
  - The hold counts **render frames** (like `signals.tick`), resets to 0 the moment either action is released, and is reset while the game is paused or not in a run. After it fires, require both to be released before it can count again.
  - To restart use `Isaac.ExecuteCommand("restart")` (no argument: same as R, new seed, or the seed's start on a seeded run). Call it from a post-update callback, not from the render callback: set a flag when the hold completes and run the command in `MC_POST_UPDATE` (or the nearest existing update hook), once. Wrap in `try`; log once with the mod's existing `log` on failure.
  - **Changed Dec 19 (Sean): pause screen only.** The hold counts only while `signals.pauseScreen()` is true (the pause menu, not boss intros or floor changes); it resets whenever the pause menu is not open or either button is released, and after firing both must be released. It never fires during play. Sean's reason: a hold during play would also press Select, which flips the app's tabs.
  - **Select while paused doesn't move the app:** `signals.watchMap` doesn't advance `signals.mapAt` while `signals.pausedFrames > 0` (the game is paused), but `mapHeld` keeps following the button so a Select still held at resume isn't a fresh press. Outside pause, unchanged.
  - **Changed Dec 19 (builder):** `MC_POST_UPDATE` does not run while the pause menu is open, so the restart command is run from the render callback the frame the hold completes (still once, under `try`). Thor check: `ExecuteCommand` from render works.
  - New code goes inside a function or `do` block of its own (`main.lua` is at the 200-locals limit; net locals must not increase). Hook it where `signals.watchMap()` is called each render frame.
  - Co-op: any one controller completing the hold restarts the run (R does the same for the keyboard player).
  - No protocol change, no app change, nothing sent to the app.
- **Docs (same commit):** `README.md` controls section (near line 64 and 81) gets a short bullet: hold Select and X for a second to restart the run, like holding R on a keyboard, gamepad only. `mod/schoolbag/metadata.xml` Workshop description: one short sentence saying the same (keep `tests/check_workshop.py` passing). `CHANGELOG.md`: new `## 0.7.2` section following the 0.7.1 precedent (mod only, `Released December 19, 2026.`, "Needs the Schoolbag mod 0.7.2 (Workshop)." and `### Mod 0.7.2` / `#### Added`): "Hold Select and X for a second on a controller to restart the run, like holding R on a keyboard." Mod version 0.7.2 in `main.lua` `VERSION` and `metadata.xml`, and `tests/check_ebb.lua`'s version assertion if it still pins one. Do **not** edit the CLAUDE.md version line (no release yet) and do **not** upload to the Workshop.
- **Acceptance (offline):** new `tests/check_restart.lua` (fake `Input`, `Isaac`, `ButtonAction` like the other checks): Select + X on controller 0 held 59 frames does nothing, 60 frames queues one restart and one `ExecuteCommand("restart")` call on the next update; releasing either at frame 30 resets the count; Select + X split across two controllers never fires; keyboard index -2 never fires; paused or not-in-run never fires; held on after firing gives no second restart until both are released. `luac5.3 -p` on `main.lua`; every existing Lua check; `check_mod.py`; `check_workshop.py`; the CHANGELOG awk check for `## 0.7.2`; local-count check that `main.lua` has no more main-chunk locals than before.
- **Thor-only (add to a new `docs/thor-checklist-0.7.2-restart.md`, short):** Select + X for 1 s restarts and Select + X for under 1 s doesn't; the Thor's X button really is the game's shoot-up action under GameNative (if it is another action, say which and change the one constant); holding X alone to shoot left never restarts; restart works from the pause menu closed, in a boss room and on a seeded run; the app returns to its between-runs page and picks up the new run.
- **Risks:** `ExecuteCommand` behaviour inside this game build is documented but untested here; X may not be shoot-up on Sean's GameNative binding; Select also flips the app to its Map tab during the hold (harmless). Stop and report evidence after two failed attempts.
- **Paths:** `mod/schoolbag/main.lua`, `mod/schoolbag/metadata.xml`, `tests/check_restart.lua`, `README.md`, `CHANGELOG.md`, `docs/thor-checklist-0.7.2-restart.md`.

## Save not found under GameNative (Sean, Dec 19 2026)

Thor `/watch` (Dec 19): `collection: save not found`, looked in `C:\users\xuser\AppData\Roaming\GSE Saves\...`, `...\Goldberg SteamEmu Saves\...` (both `rep+persistentgamedata1.dat`) and `C:\users\xuser\Documents\My Games\Binding of Isaac Repentance+\persistentgamedata1.dat` (no `rep+`). So Notes says the save can't be read and `progress` is never sent. The Wine prefix is private to GameNative (Android/data shows only crash_logs, powercontrol, wine_logs), so Sean can't find the file by hand. GameNative maps Steam's userdata to `C:\Program Files (x86)\Steam\userdata\<id>\...` in the prefix, but the mod only searches there for accounts listed in `Steam\config\loginusers.vdf`, which GameNative probably lacks. Unconfirmed: the real location.

### T111 Mod: find the save under GameNative `ready` (builder, Sonnet medium; mod only; no verifier)
- **Objective:** `collection.places` / `collection.load` find `rep+persistentgamedataN.dat` when Steam's `loginusers.vdf` is missing, and `/watch` shows enough to see where to look next if it still isn't found.
- **Decisions:**
  - The Documents fallback tries `rep+persistentgamedataN.dat` first, then the old `persistentgamedataN.dat` (kept for plain Repentance-style folders).
  - Add accounts found by **listing** each Steam root's `userdata` folder (roots as today: `ProgramFiles(x86)`, `ProgramFiles`, `C:\Program Files (x86)`, `C:\Program Files`): for each numeric folder add `<root>\Steam\userdata\<id>\250900\remote\<rep+ name>`. Accounts from `loginusers.vdf` stay first; skip duplicates.
  - Listing goes through a new swappable `collection.list(dir)` (like `collection.read`), returning a table of names or nil. The real one uses `io.popen('dir /b "<dir>" 2>nul')` inside `pcall` (it needs `--luadebug`; if `io.popen` is missing or fails, return nil, never error). Keep names that are all digits only.
  - Also try the same `userdata\<id>\250900\remote\` folder for id `0` as a last Steam guess.
  - Diagnostics: append one extra entry to `collection.tried` (so `/watch` prints it with the paths) saying what the listing saw, e.g. `userdata listing: 12345, 67890` or `userdata listing: none (no popen)`. No protocol change: `collection.tried` already goes out; check the schema accepts an extra string.
  - Order is unchanged otherwise (cloud places first when the log line says Steam Cloud).
  - New code goes inside existing functions or its own function; `main.lua`'s main-chunk locals must not increase (200 limit).
  - Mod version 0.7.3 (`VERSION` in `main.lua`, `metadata.xml`, and `tests/check_ebb.lua` if it pins one). CHANGELOG: new `## 0.7.3` section, mod only, following the 0.7.2 precedent, `### Mod 0.7.3` / `#### Fixed`: "Item descriptions and Notes can now find the game's save when playing through GameNative." Do **not** edit CLAUDE.md's version line. Do **not** push, upload or release: commit locally only.
- **Acceptance (offline):** extend `tests/check_collection.lua`: (a) log says Steam Cloud, no `loginusers.vdf`, a fake `collection.list` returns `{ "12345" }` for `...\Steam\userdata`, and the save is served from `...\userdata\12345\250900\remote\rep+persistentgamedata1.dat`: status `read`; (b) Documents fallback serves `rep+persistentgamedata2.dat` and, separately, the old name; (c) `collection.list` returning nil adds the "no popen"/none line and nothing errors; (d) non-numeric names are ignored; (e) all existing cases still pass (the 09R and 10R ones too). Then `luac5.3 -p mod/schoolbag/main.lua`, every existing Lua check, `check_mod.py`, `check_workshop.py`, the CHANGELOG awk check for `## 0.7.3`, and the main-chunk local count.
- **Thor-only (Sean, after an upload he approves):** `/watch` `collection:` shows `read` with a path; if not, its `tried` list and the `userdata listing:` line say what GameNative has. Then Notes shows the marks.
- **Risks:** `io.popen` may be blocked or the prefix folder layout may differ; the listing line is there to show that. Stop and report evidence after two failed attempts.
- **Paths:** `mod/schoolbag/main.lua`, `mod/schoolbag/metadata.xml`, `tests/check_collection.lua`, `CHANGELOG.md`.

## White-fire ghost form read from the player (Sean, Dec 19 2026)

Thor (Dec 19, Dross II): after touching the white fire the player turns into The Lost (to enter the mirror world), but the top hearts did not fade and the Holy Mantle stayed after the hearts instead of taking the first slot. `/watch` in the mirror world read `floor: curses 0, MIRROR WORLD`, player type 0 Isaac, `shields: holyMantle`. H3's `buildTop` decides the ghost form from the level's Curse of the Lost (`curses & K.CURSE_LOST`), which is a different thing and is not set by the white fire (any character, Downpour II or Dross II). The real signal is unconfirmed.

### T112 Mod: ghost form from the player, not the level curse `ready` (builder, Sonnet medium; mod only; no verifier)
- **Objective:** the white-fire ghost layout (mantle first, hearts faded 0.5 s) switches on when the player is in the white-fire Lost form, whatever the character, and never because of the level's Curse of the Lost. `/watch` shows what the game reports so the real signal can be confirmed on the Thor.
- **Decisions:**
  - In `buildTop`, `ghost` no longer reads `curses & K.CURSE_LOST`. New helper (inside its own function, no new main-chunk locals) `lostForm(p)`: pcall `p:GetEffects():HasNullEffect(NullItemID.ID_LOST_CURSE)`. The enum name is a best guess and unconfirmed: look the enum up defensively (`enum` helper or `rawget`), and if it is missing or the call fails return nil. `ghost = lostForm(p) == true and t ~= PLAYER_THELOST`. No fallback to the level flag (under the real Curse of the Lost a character would wrongly go ghost-style).
  - Leave every other `CURSE_LOST` use alone (hidden map, passives, leftovers): they are right for the real curse.
  - `shieldsInfo(p, ghost)` keeps its parameter.
  - `/watch`: add an additive `ghostWatch` field on the player section (only `/watch` reads it; not in `docs/protocol.md`), and print one line under the player's hearts: `ghost signals: lostCurseEffect=<true|false|n/a>, levelCurseLost=<true|false>, type=<n>`. `n/a` when the enum or call is unavailable.
  - Mod version 0.7.4 (`VERSION` in `main.lua`, `metadata.xml`, and any test that pins it). CHANGELOG: new `## 0.7.4` section above 0.7.3 (`Released December 19, 2026.`, "Needs the Schoolbag mod 0.7.4 (Workshop)."), `### Mod 0.7.4` / `#### Fixed`: "The hearts now switch to the faded ghost layout when you touch a white fire, whichever character you play." Do **not** edit CLAUDE.md's version line. Commit locally only: no push, no upload.
- **Acceptance (offline, stub):** (a) null effect true, type Isaac: row is mantle first then hearts, `ghost` true; (b) null effect true, type PLAYER_THELOST: not ghost; (c) level Curse of the Lost set, null effect false: normal order, not ghost; (d) enum missing or call erroring: no error, not ghost, `/watch` line says `n/a`; (e) `/watch` line present and the existing H3 and fade tests still pass (update the ones that set ghost via the level curse to set the null effect instead). Then `luac5.3 -p mod/schoolbag/main.lua`, every existing Lua check, `check_mod.py`, `check_workshop.py`, the CHANGELOG awk check for `## 0.7.4`, and the main-chunk local count.
- **Thor-only (Sean, after an upload he approves):** before the fire `/watch` shows `lostCurseEffect=false`; right after it, `true` (or, if it still says false, copy the line: the signal is wrong and the ticket goes to evidence). Hearts fade and the mantle takes the first slot at the touch, in the mirror world and after leaving it.
- **Risks:** `ID_LOST_CURSE` may not be the right name or may not be set by the white fire. Stop and report the `/watch` evidence after two failed attempts.
- **Paths:** `mod/schoolbag/main.lua`, `mod/schoolbag/metadata.xml`, the H3 tests under `tests/`, `CHANGELOG.md`.

### T113 Mod: ghost hearts a bit more see-through `ready` (mechanical, Sonnet low; mod only; no verifier)
- **Objective:** the white-fire ghost form's hearts are 55% see-through (alpha 0.45), Sean's pick B from the Dec 20 mock-ups (was 45%, alpha 0.55). The shield stays solid.
- **Changes (exact):** `mod/schoolbag/main.lua`: `GHOST_SEE_THROUGH = 0.45` becomes `0.55` and its comment reads "Sean's pick B (Dec 20): the ghost form's hearts are 55% see-through"; `VERSION` 0.7.5. `mod/schoolbag/metadata.xml` version 0.7.5. `tests/check_ebb.lua` line pinning "0.7.4" becomes 0.7.5. `tests/check_hearts.lua` line 337: expected alpha 0.55 becomes 0.45 and its message "55% see-through: alpha". `CHANGELOG.md`: new `## 0.7.5` section above 0.7.4 (`Released December 20, 2026.`, "Needs the Schoolbag mod 0.7.5 (Workshop)."), `### Mod 0.7.5` / `#### Changed`: "The hearts are a little more see-through in the white-fire ghost form." Do not edit CLAUDE.md's version line. Commit locally only: no push, no upload.
- **Acceptance:** `luac5.3 -p mod/schoolbag/main.lua`; `lua5.3 tests/check_hearts.lua` and `check_ebb.lua` pass; `python3 tests/check_mod.py` and `tests/check_workshop.py` pass; the CHANGELOG awk check for `## 0.7.5` prints the whole section.
- **Paths:** the five files above.

### T114 Gamekid icon redrawn at the tab icons' scale `built (673a450); Thor test pending` (builder, Sonnet medium; app only; no verifier)
- **Objective:** the Settings icon (the Gamekid) is the same size and line weight as the tab icons. Sean (Dec 20): the native sprite's outline looked too thick because it was drawn at 7x while the tabs are 5x; he picked mock-up **A**, a redraw on the 5x grid that follows the original sprite ("as long as we're scaling and modifying the original icon"). It shows wherever it does today: the waiting and between-run pages' Settings icon, and the in-run icon while the game is paused (T88/T89, not during a run).
- **Art (done, in the art repo `schoolbag-art` main `09a277c`, do not touch):** region `gamekid` on `art/sheets/gamekid.png`, 20 x 26 source px, 2 px native outline, no transparent margin. It replaces Items picture 93 everywhere. Mock-up: `tools/mockups/3dsplus/gamekid-redraw-2026-12-20/out/gamekid_options.png` (A, middle).
- **Changes:** draw the `gamekid` region at **5x** (100 x 130 pt) instead of `p.picture("items", 93, ...)` at 7x: `Hud.settingsIcon` (GK_PICTURE, GK_ZOOM), `Hud.gamekidTop` and `Hud.gamekidBox` (take the box from the region's size, so the passive-icon band above it, T96/T97, keeps working), and `Pages.ICON_ITEMS[0]` / `Pages.icons` (the waiting and between-run pages' Settings icon, already 5x). Keep the in-run centre y 448.5 (centre of the drawn box; the box is now 130 high, bottom y 513.5, the same as today's 126 at 512 within 2 pt) and the column x. Selection pop, dimming, fade and tap area stay as they are (the tap area stays 150 x 140). Help and About keep their item sprites. Update any comment, dev check and checklist text that says 7x or Items picture 93 for this icon (`app/dev/*Check.java`, `docs/thor-checklist-*.md` only where it names the 7x).
- **Constraints:** `core` stays Android-free; the pocket card above is not overlapped (its bottom is about y 185); StyleCheck passes. Version: set `versionName` to 0.7.5 if no public app release is 0.7.5 (check `gh api repos/seandettmann/schoolbag/releases`), otherwise the next free number, and put an `### App` block with `#### Changed` ahead of `### Mod 0.7.5` in the matching CHANGELOG section: "The Settings icon is redrawn to match the tab icons in size and line weight." Do not edit CLAUDE.md's version line. Commit locally only: no push.
- **Acceptance:** off-device checks pass (TabsCheck, WelcomeCheck, PassiveCheck and the rest of what the repo runs). `Render` stills (hearts out, `mod.heartsOnTop` true) of: the waiting page with its three icons, the in-run Map tab with the icon showing (game paused), and the paused re-flow of the passive icons, with the icon's measured box (expect 100 x 130) and its gap to the Map icon and to the passive band in the report. The CHANGELOG awk check passes.
- **Paths:** `app/src/main/java/io/github/seandettmann/schoolbag/core/{Hud,Pages}.java`, `app/dev/`, `app/build.gradle`, `CHANGELOG.md`, docs named above.

### T115 Mod: /watch probe for the mirror room `ready` (builder, Sonnet medium; mod only; no verifier)
- **Objective:** find out how a mod can tell which room holds the mirror in Downpour II / Dross II (and its twin in the mirror world), so T116 can draw the game's mirror-room icon on the app's map. Sean (Dec 20, Thor): the game's own minimap shows the mirror icon on that room, Schoolbag's map shows it blank, in the real world and in the mirror world. The game computes the icon itself; the mod only sends `type`, and the mirror room's `type` is probably an ordinary room's, so nothing marks it today. Evidence only: no protocol or app change.
- **Changes:** extend `fast.mapWatch` (`mod/schoolbag/main.lua`; code in its own function, the main chunk is at 200 locals) so each room row also carries, each read inside `try`: `Data.Type`, `Data.Subtype`, `Data.Variant`, `Data.StageID`, `Data.Name`, `Flags`, and the room's `GetRoomByIdx(idx, -1)` twin's same fields when they differ. For the **current room only**, also: `Room:GetType()`, `IsMirrorWorld()`, `Level:GetStateFlag(LevelStateFlag.STATE_MIRROR_BROKEN)` (when the constant exists), and the grid entities and doors in the room (`GetGridEntity` over the room's grid: type and variant of every non-rock, non-floor entry, plus each door slot's `TargetRoomType`). Show it in `/watch` under the existing `map:` line as `mirror probe:` lines, one per room, rooms with a non-default Subtype/Variant/StageID or any unusual grid entity marked `<<`. Additive; not in `docs/protocol.md` (like `mapWatch`).
- **Constraints:** read-only game calls, nothing the game hides from the player (the `display` filter stays; probe rows only for rooms already in `map.rooms`). Stub support in `tests/` for the new calls, defensive against nil.
- **Acceptance:** `luac5.3 -p mod/schoolbag/main.lua`; the existing `lua5.3 tests/check_*.lua` pass plus one new case in `tests/check_leftovers.lua` that the probe rows appear; `python3 tests/check_mod.py` and `tests/check_workshop.py` pass. CHANGELOG: none (testing only). Commit locally; no upload.
- **Sean's test (after the next mod upload):** fresh Dross II or Downpour II, walk to the room with the mirror (the game's minimap shows its icon), open `/watch`, copy it; again in the mirror world standing in the room you return through. Photo of the game's minimap each time.
- **Paths:** `mod/schoolbag/main.lua`, `tests/` stub and `check_leftovers.lua`.

### T116 Map: mirror-room icon on the map `needs evidence` (T115) (builder, Sonnet medium; mod then app)
- **Objective:** the room that holds the mirror shows the game's mirror-room icon on the Map tab, in the real world and in the mirror world (so the way back is findable), as the game's minimap does. The art already exists (`i-mirrorroom`, used in the header, `Hud.java`); no new art and no mock-up needed (same icon, same size and placement as the other type icons, `TabMap` icon path). Not started until T115's evidence names the field that identifies the room.
- **Likely shape:** the mod adds `icon: "mirror"` (additive) to that room's `map.rooms[]` entry, only where the game's own minimap shows it (`display & 4`); the app's `TabMap` prefers it over the `type` icon. Protocol doc, CHANGELOG (App and Mod blocks) and a stub test follow.

### T117 Map: boss challenge rooms get the bloody orange sword `ready` (builder, Sonnet medium; mod then app; verifier not needed)
- **Objective:** on the Map tab an ordinary challenge room keeps the blue sword and a **boss challenge room** (the challenge room whose waves are bosses) shows the orange sword with blood on its tip, as the game's own minimap does. Sean (Dec 20, Thor photo, Dross II; he confirmed which is which): the game showed the bloody sword, Schoolbag showed the blue one.
- **Cause:** both are `RoomType` 11 (challenge); the boss kind is told apart by the room's `Data.Subtype` (1), which the mod doesn't send. `TabMap.icon` maps 11 to `i-ambushroom` (blue sword, `map.png` 212,0) and 17 to `i-bossambushroom` (bloody sword, `map.png` 102,59). Type 17 is `ROOM_BOSSRUSH` (the Boss Rush room), whose game icon is the bloody sword too; leave it as is. No art change.
- **Changes:** (1) mod, `mapInfo` in `mod/schoolbag/main.lua`: add `subtype = d0.Data and d0.Data.Subtype or 0` to each `map.rooms[]` entry, inside the existing `try` style, only for rooms already sent (so only what the game's minimap shows). Also add the room's `Subtype` to the T115-style `/watch` map line if cheap, so the next test shows it. (2) `docs/protocol.md`, `map` table: new additive row `rooms[].subtype`, "`RoomDescriptorData.Subtype`; for a challenge room (type 11) 1 means the boss challenge. Left out when 0." Send it only when non-zero; do not bump `protocol`. (3) app, `TabMap.java` (the `icon(...)` call site in the room loop, line about 232): for `type` 11 with `subtype` 1 use `"bossambushroom"`; everything else unchanged; an old mod without the field gives the blue sword as today. (4) `CHANGELOG.md`: `## 0.7.5` / `### App` / `#### Fixed`: "Boss challenge rooms show the orange sword with blood on the map, as in the game." and the same under `### Mod 0.7.5` / `#### Changed`: "The mod now tells the app which challenge rooms are boss challenges." (create blocks as needed, in the existing order; no CLAUDE.md version edit).
- **Tests:** stub test in `tests/` (a type-11 room with `Data.Subtype` 1 sends `subtype` 1; subtype 0 sends none); a dev check that type 11 + subtype 1 resolves to `bossambushroom`, type 11 alone to `ambushroom`, 17 unchanged.
- **Acceptance:** `luac5.3 -p mod/schoolbag/main.lua`; `lua5.3 tests/check_*.lua`, `python3 tests/check_mod.py` and `tests/check_workshop.py` pass; `javac` over core and dev and the repo's off-device checks pass; CHANGELOG awk check for `## 0.7.5` prints the whole section; a `Render` still (hearts out, `mod.heartsOnTop` true) with one plain and one boss challenge room shows blue and orange swords. Commit locally; no push, no upload.
- **Sean's test:** needs mod 0.7.5 uploaded as well as the new app: a boss challenge room (the game's own minimap shows the bloody sword) and an ordinary challenge room.
- **Paths:** `mod/schoolbag/main.lua`, `docs/protocol.md`, `app/.../core/TabMap.java`, `app/dev/`, `tests/`, `CHANGELOG.md`.

### T118 Passive icons stay put when the first pocket item appears `built (f34f0da); Thor test pending` (builder, Sonnet medium; app only; no verifier)
- **Objective:** the passive run icons no longer slide up when the first pocket item (card, pill, rune) is picked up, or back down when it is used. Sean (Dec 20, Thor video): with no pocket item the icons sat low (y 320) and moved up under the card when one arrived. He picked mock-up **1, "Reserved slot"**: the icons always start where they sit under a single card, so the empty top-right slot is just empty (no placeholder outline). Mock-up: `schoolbag-art` `tools/mockups/3dsplus/passive-pocket-slot-dec20/out/sheet.png` (row "1 Reserved slot"); the throwaway patch that drew it is `scripts/hud-variants.diff` in the same folder (variant `pv` 1).
- **Behaviour:** no pocket item (not the twins): the area top is the one-card top. One pocket item: unchanged. Two pocket items: unchanged (the icons drop to the two-card top, 320, with T97's ease; this stays the one place they move). The twins keep 320. With a single small item (a pill or rune as primary) use the larger of the reserved card bottom and its drawn bottom, so a one-item state never moves the icons between item kinds.
- **Changes:** `Hud.passiveTop`: when `pk.isEmpty()` and not twins, return the reserved top instead of `PASSIVE_TOP_NONE`: `POCKET_TOP` plus the drawn height of a reference tarot card at `POCKET_ZOOM` (`Switch.art` of a card id, as in the patch: any ordinary card, id 13) plus `PASSIVE_GAP`. Leave `PASSIVE_TOP_NONE` for the twins and the two-item case, and fix the comments above `PASSIVE_GAP` / `PASSIVE_TOP_NONE` and `passiveTop`. Nothing in `pocketColumn` changes (an empty slot draws nothing, no placeholder). `PassiveIcons.layout` is untouched; check the paused band (the icons re-flow above the Gamekid, T96/T97) still fits with the higher top and report the zoom it picks for 1 to 4 icons.
- **Constraints:** `core` stays Android-free; the secondary card still never overlaps the icons (two items keep their own top); StyleCheck passes. Pushes that touch `app/` build the APK, so commit locally only: no push. CHANGELOG: under the open `## 0.7.5` section's `### App` (create `#### Changed` if missing, ahead of the mod block; if 0.7.5 is already released, use the next free version and set `versionName`), "The passive icons no longer move when you pick up or use your first card or pill." Do not edit CLAUDE.md's version line.
- **Acceptance:** `PassiveCheck` extended and passing: `passiveTop` with no pocket items equals the value with one card, the two-card value is still 320, twins still 320, and a pill as the only item gives the same value as a card; TabsCheck, StyleCheck, StackCheck, SwapCheck, TuckCheck, SpotCheck, GammaCheck and the rest of what the repo runs pass; javac over core and dev; CHANGELOG awk check passes. `Render` stills (hearts out, `mod.heartsOnTop` true) of no pocket, one card, two cards, with 2 and 4 passive icons, playing and paused, saved to `schoolbag-art` under `tools/mockups/3dsplus/passive-pocket-slot-dec20/` (add an `out-t118/` folder) and pushed. Report only what ran; Thor behaviour is unverified.
- **Sean's test (Thor):** start a run with an icon showing (Hard mode, or a map item), then pick up a card: the icons must not move. Use the card: still no move. Pick up two cards: they drop once, as today.
- **Paths:** `app/src/main/java/io/github/seandettmann/schoolbag/core/Hud.java`, `app/dev/PassiveCheck.java`, `CHANGELOG.md`.

### T119 Waiting-screen drawings: every frame cut to the same line weight `done (846d220, art 3ceec84); Thor test pending` (builder, Sonnet medium; art repo and `tools/artbundle` only; no verifier)
- **Objective:** both frames of every big waiting-screen drawing (`drb<N>_a/_b`) have a line weight within 0.3 of the 2.6 target, so the line no longer thins (or swells) when the frames swap. Sean (Dec 20): "each frame fitted on its own". Evidence (Dec 20): with frame 1's fit reused on frame 2, 17 of the 53 welcome/both drawings have a frame more than 0.3 off (worst 0.82; drawing 31 B 2.08 vs A 2.52; 59/70/75 B 3.2 to 3.4). Fitting each frame alone: 4 of 53 off, mean miss 0.08. Mock-up and numbers: art repo `tools/mockups/3dsplus/thin-lines-doodles-2026-12-20/` (`out/sheet1.png`, `out/widths.json`, `scripts/cmp.py`).
- **Changes:** `tools/artbundle/cut_drawings.py`: `drawings()` takes a `per_frame` flag; when set, each frame uses its own `fit()` instead of frame 1's. `add_big` sets it; the 2-pixel `dr<N>` cut (death pool, ghost, old bundle fallback) keeps the shared fit and is untouched. Both frames still crop to one shared box. Recut with `--source-grid` into the art repo's `art/` bundle (`--ui extraction/gfx/ui`), which rewrites `sheets/drawings_big.png` and the `drb*` entries in `regions.json` only.
- **Constraints:** no game art in the public repo; push the art repo first (straight to `main`, fetch first); no app code change, so no `versionName` bump and no CHANGELOG entry. `PIXEL = 1`, `STROKE = 2.6`, `BINARY` as today. The drawings' sizes and centring must not change (DrawingsCheck).
- **Acceptance:** a stroke-width report over every `drb` frame (use `stroke_width`): at least 49 of 53 within 0.3 of 2.6 and none worse than 0.7, both frames of each drawing the same crop size; `DrawingsCheck` against the new bundle and `StyleCheck` pass; only `sheets/drawings_big.png` and `regions.json` differ in the art repo's `art/`, and the `dr*` regions are byte-identical.
- **Sean's test (Thor):** new APK is not needed if the app loads the bundle at build time; otherwise the next app build carries it. Watch drawings 31, 59, 70, 75: the line keeps its weight as the frames swap.
- **Paths:** `tools/artbundle/cut_drawings.py`, art repo `art/sheets/drawings_big.png`, `art/regions.json`, `app/dev/DrawingsCheck.java` (run only).

### T120 Waiting screen: parchment doodles never show through the drawing `built (diamond growth); Thor test pending` (builder, Sonnet medium; art repo then app; no verifier)
- **Objective:** no faint parchment doodle (the paper's baked-in `176,156,135` / `153,134,117` marks) is visible through or around the waiting page's big drawing, and nothing else on the paper changes. Sean (Dec 20): doodles showed through the animated drawings; he rejected box wipes (the square edge showed, "never cover anything past the boundary") and **picked S2 with a 3 px margin**.
- **The rule (S2 + 3):** per drawing, take the ink of **both frames together** (union of `drb<N>_a` and `_b`, so nothing flickers when they swap). Close gaps of up to 4 source px (`binary_closing`, 3x3, 4 iterations), fill holes, add the frame ink back, then grow the result outward by **3 source px**. That outline shape is the wipe: every doodle pixel inside it is painted the paper tan (199,178,154) under the drawing, above the paper; nothing outside it changes. Never a rectangle or a hull. Reference implementation: art repo `tools/mockups/3dsplus/thin-lines-doodles-2026-12-20/scripts/doodle.py` (`silhouettes`, S2) and `out/doodle_silhouette.png`; the margin grow is the only addition.
- **Findings to respect:** at the real centring only a few drawings overlap a doodle at all (the scratch beside the left wing or horn on drawings 2 and 3); most doodle pixels in a drawing's box lie in empty corners and must stay. The wipe only counts where doodle pixels are inside the shape. Alignment: a source px is 4 screen px like a paper px, but the page's burn-in shift (up to 8 screen px) and centring need not land on the paper's grid, so draw the patch in screen px from the drawing's real drawn position and keep the 3 px margin.
- **Changes:** pick the lighter of (a) a precomputed per-drawing patch region in the bundle (`drp<N>`, tan-filled silhouette, art repo `tools/artbundle` cutter plus bundle push first), or (b) computing the shape once per drawing at runtime from the `drb` alphas and caching it. Draw it in `Pages.home` just before the drawing, at the drawing's position. Only the waiting page's big drawing (`drb`); the death pool, the ghost and the 2-pixel fallback cut are out of scope. The patch must fade with the page contents (same alpha as the drawing at run start and end), not stay behind: parchment never fades but the patch must not show as a tan blob on the black hold.
- **Constraints:** no game art in the public repo; art repo first; `core` stays Android-free; the Draw toggle still clears the drawing and its patch together; the paper's own doodles stay when Draw is on.
- **Acceptance:** a check (extend `DrawingsCheck` or a new one) that for every welcome and both drawing, at shifts 0,0 and +-8,+-8: no doodle-coloured pixel lies inside the S2+3 shape on a Render still, and every pixel outside the shape equals the render without the patch; `Render` stills (hearts out, `mod.heartsOnTop` true) of drawings 2, 3, 59 with and without the patch and one mid-fade frame; `DrawingsCheck`, `StyleCheck` and the repo's other checks pass; CHANGELOG under `## 0.7.5` / `### App` / `#### Fixed`: one sentence that the faint paper doodles no longer show through the waiting screen's drawings. Commit locally; do not push `app/` (it builds the APK).
- **Sean's test (Thor):** waiting page with drawings 2 and 3 (the angel and the horned one): the thin scratch beside the left wing or horn is gone where the drawing is; the other doodles in the corners are untouched.
- **Paths:** `tools/artbundle/cut_drawings.py` (if a patch region), `app/src/main/java/io/github/seandettmann/schoolbag/core/Pages.java`, `Pictures.java`, `app/dev/DrawingsCheck.java`, `CHANGELOG.md`.

### T121 Settings, Help, About, Language restyled; Back removed; Performance page `built (5152390); Thor test pending` (builder, Sonnet medium; app only; no verifier)
- **Objective:** the four out-of-run pages (Settings, Help, About, Language) lose their Back buttons and take the in-run Settings tab's look (centred heading, larger text, darker values); About gets a "Measure performance" link to a new Performance page that replaces About's speed lines. Sean (Dec 20) picked mock-up **B** for the style, link option **5 revised** (Stop Watch + text, no underline, centred in the free space), the verdict line, spikes shown only when high, a battery row, and the tab-stack swap. **No system Back button handling** (he said no).
- **Mock-ups (private `schoolbag-art`, `tools/mockups/3dsplus/`; the references to match):** `pages-no-back-2026-12-20/out/pages_B.png` (Settings, Help, About, Language), `about-testing-data-link-2026-12-20/out/link5.png` (the link, before it moved up), `about-performance-page-2026-12-20/out/about5.png` (About with the link where it goes), `out/perf_both.png` (Performance, calm and busy, Stop Watch in the stack). The code that drew them: `about-performance-page-2026-12-20/scripts/PagesMock_v2.java` (all four pages plus link and Performance) and `pages_mock_v2.diff` (the hooks in `Pages`). Copy its positions and sizes; it is throwaway, never commit it.
- **Navigation (the tab stack; no Back anywhere):**
  - Remove `back(...)`, `BACK_X/BACK_Y`, `PF_BACK_X/PF_BACK_Y`, the `"BACK"` word and every Back hit region.
  - New page `perf`. It lights the **About** slot, and while it is open that slot draws the **Stop Watch** (item 232, same size and lit/dim rules as the other icons) instead of the Polaroid. `iconOf("perf")` = About, as `language` = Settings today.
  - Tapping a **lit** icon on a top-level page goes to the waiting page, as now. On a sub-page it steps up one level instead: `perf` to `about` (Polaroid returns), `language` to `main`. Tapping another icon opens that page, as now.
  - Choosing a language sets it (as now) and returns to Settings.
  - Do not add any `onBackPressed` / back-callback handling.
- **Style (B):** every page uses the Settings tab's grammar (`Pages.tabSettings`, `TabNotes.HEAD_*`): heading in `Face.TITLE`, centred on `TAB_CX`; text in `Face.SMALL`; values in `INK_2` or `INK_1`, never `INK_3` for anything a player reads; the old hand-lettered titles, tilted text and the Backgrounds "< >" text arrows go on these pages. Settings keeps the row taps and adds a one-line hint under each value ("Schoolbag draws these instead", "Follows your floor and room", "For the names shown up top"). Help is three numbered steps, left aligned beside a large numeral, shortened to: "Subscribe to the Schoolbag mod on the Steam Workshop." / "In GameNative, add --luadebug to Isaac's Exec Arguments." / "In Cocoon, make Schoolbag Isaac's companion app." with **Done** (`PLUS`) or **Not yet** (`MINUS`) under each numeral: steps 1 and 2 are Done once the app has read the mod (`ui.transport` not empty), else Not yet; step 3 is always Done. Language reuses `tabLanguage`'s two-column list (subtitle in `INK_2`). Font sizes: use the mock's; if `StyleCheck` demands the font's grid, move to the nearest grid size and report any that moved more than 4 points.
- **About:** heading, "Schoolbag <app version>", "Mod <version> · GPL-3.0", then a status line: connected (`ui.transport` not empty) = "Connected to the mod" in `PLUS` with "Mod answering · drawing smoothly" under it (say "drawing slowly" when `ui.frameMs` is 16 or more); not connected = "Not connected to the mod" in `MINUS` with "See Help" under it. Then the four credit lines as now (sizes from the mock), then the link row: Stop Watch sprite at 3x on the left, "Measure performance" (`Face.SMALL`, 48, `INK_1`, no underline) beside it, the row centred between the last credit line and the paper's bottom edge (the mock puts its text top near y 892). The whole row is the tap target (at least 150 wide and 90 tall). Remove `speedLines` and its use from About.
- **Performance page** (layout exactly as `perf_both.png`; heading "Performance"; rows are label left in `INK_2`, value right-aligned in `INK_1`, `Face.SMALL` 36):
  - **Verdict** (centred, top): "The mod uses about N ms of Isaac's 16.7 ms frame", where N is the mod's cost per frame = `renderAvgMs + updateAvgMs` from `perf`, rounded to a whole ms (at least 1). Headline: under 2 ms "Light on the game" (`PLUS`); 2 to 5 ms "Noticeable" (`INK_1`; **not mocked**: report a still for Sean); over 5 ms "Busy right now" (`MINUS`; the sentence stays "uses", the mock's "used" was a slip). Before the mod's first `perf` (first 5 s) or with a mod that lacks it: headline "Measuring..." in `INK_2`, no sentence, mod rows show "Measuring...".
  - **The mod, in the game:** Drawing the HUD = `drawAvgMs` "· worst" `drawMaxMs`; Game updates = `updateAvgMs` / `updateMaxMs`; Answering the app = `avgMs` / `maxMs`; Worst single frame = `frameMaxMs`; Lua memory = `luaKb` as MB with one decimal. Format "0.3 ms · worst 1.2". **Slowest part** (shown only when the largest of `scanMaxMs`, `leftoversMaxMs`, `saveMaxMs`, `bossBarsMaxMs` is over 2 ms): one `MINUS` row "Slowest part: <Item scan | Room scan | Run save | Boss bars>" with that time. A mod without the P2 fields shows just the avg/worst rows it has.
  - **The app, down here:** Drawing = `framesLastMinute` "a minute ·" `frameMs` "ms each"; Reading the mod = transport name and `readMs` ("Not reading the mod yet" when none); Screen = `viewW x viewH`, "· pixel for pixel" at 1240 x 1080, else "at N.NNx"; **Battery** = level %, battery temperature in °C and charging state ("78% · 31 °C · not charging"); Controller = `ui.controller` as it is today (row hidden when empty).
  - **Battery data (new):** read the sticky `ACTION_BATTERY_CHANGED` broadcast (no permission needed) in the Android layer, only while the Performance page is open (on open and about every 10 s), into new `Ui` fields (`batteryPct`, `batteryTenthsC`, `batteryCharging`; -1 when unknown, row then says "Not available"). `core` stays Android-free. It must cost nothing while the page is closed.
  - The page redraws about once a second while open (the `ui.wake(h.now() + 1000)` About has today moves here).
- **Constraints:** app only, no protocol or mod change (every `perf` field above is already in `docs/protocol.md`); art stays out of the public repo; the draw/erase icons and the other pages' taps are untouched; `core` Android-free; no game art copied anywhere public.
- **CHANGELOG** (open `## 0.7.5` section's `### App`, ahead of the mod block; add `#### Added` and `#### Removed`, keep `#### Changed`; if 0.7.5 is already public, use the next free version and set `versionName`): Added "A Measure performance page, opened from About, shows how much the mod and the app are using." Changed "Settings, Help and About are larger and easier to read, in the same style as the Settings tab." Removed "The Back buttons are gone from Settings, Help and About; tap the lit icon to go back." Do not edit CLAUDE.md's version line.
- **Acceptance:** javac over `core` and `app/dev`; `StyleCheck`, `TabsCheck`, `WelcomeCheck`, `StackCheck` and the other checks the repo runs pass (update `WelcomeCheck` if it names Back or the old pages); a new or extended check proving: no page registers a Back hit region; the lit-icon step-up table (`perf` to `about`, `language` to `main`, top-level to waiting); the slot-2 icon is the Stop Watch on `perf` and the Polaroid elsewhere; the verdict thresholds (1.9 ms Light, 2.0 Noticeable, 5.1 Busy), the Measuring state, and the Slowest-part row only above 2 ms; CHANGELOG awk check and `python3 tests/check_workshop.py`. `Render` stills (hearts out, `mod.heartsOnTop` true) of Settings, Help (connected and not), About (connected and not), Language, Performance calm, Noticeable and Busy, and Performance before the mod's first `perf`; saved to `schoolbag-art` under `tools/mockups/3dsplus/pages-build-2026-12-20/out/` and pushed. Report only what ran; Thor behaviour (battery reading, the icon swap, tap targets) is unverified. Commit locally; do not push `app/` (it builds the APK).
- **Sean's test (Thor):** open Settings, Help, About from the waiting page: no Back; tap the lit icon to leave. About: tap Measure performance, the About icon becomes the Stop Watch; tap it to return to About and the Polaroid comes back. Language: pick one, you land on Settings. Performance with a run going: numbers move about once a second, the battery row shows a plausible level and temperature, the verdict reads Light.
- **Paths:** `app/src/main/java/io/github/seandettmann/schoolbag/core/Pages.java`, `Ui.java`, `Hud.java` (icon swap only), `app/src/main/java/io/github/seandettmann/schoolbag/HudView.java` or `MainActivity.java` (battery), `app/dev/` checks, `CHANGELOG.md`.
