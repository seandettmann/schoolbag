# Tickets: 0.4.0 and beyond

From Sean's Dec 4 2026 play notes. Agent names and model routing: see `CLAUDE.md`. A ticket marked **needs decision** or **needs evidence** isn't started until that arrives. Order within a release is priority order.

Status key: `open`, `blocked`, `done`.

Finished tickets live in `docs/tickets-0.4-archive.md`; this file keeps one index line for each. Agents read only their own ticket's section, never the whole file or the archive.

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

## 0.5.0 and onward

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
- **Everything the mod draws on the top screen** (hearts, corners, charge bars, boss bar, anything new in 0.4.7) must **follow the game's HUD Offset setting** (every frame, live while the slider moves) and **stay visible and current while the game is paused**. Banners and the offline reminder are notifications, not HUD, and may still hide after a long pause (T46 point 4).
- **The 0.4.7 hearts ticket must carry this in its acceptance:** hearts at 4× on the top screen shift with `Options.HUDOffset` by the same step the game's own hearts use (`hudShift`), keep drawing while paused (no `hiddenByPause()` check), and a stub test pauses 100 frames and changes the offset between two renders. T46 (mod 0.4.5) covered the twin corners and the boss bar; its Thor photos (offset 0, 5, 10, paused) are still the open check.

## 0.4.7: the 3DS layout (Sean's picks, Dec 11 2026)

The in-run main screen is redone in the New 3DS version's layout (Sean calls the new look "3DS+"). Every mock-up below was picked by Sean on Dec 11, so these tickets are exempt from the mock-up-first rule; **each still ends with Render stills for Sean to judge**, and positions marked "about" are the mock-up's, to be corrected after he sees the still. The mock-up scripts lived only in an earlier workspace and are gone: build from these numbers, not from scripts.

**Common to T60 to T65 (repeated here because agents read only their own ticket):**
- The bottom screen is **1240x1080**. Scale C: parchment and map at 4x; side columns at 5x with their heights spread over the full 1080 (art y x 4.5).
- **Overlap is intended.** The active item straddles the parchment's top-left corner, as in the Nicalis 3DS screenshot. This replaces "the bar clears the pages below it" (Nov 27 decisions, item 11) and the 16 px text padding to the parchment's edge **for HUD pieces only**; text drawn ON the parchment still keeps its padding. Still true: no fold marks or nails on any parchment, and the game's tan palette.
- Outline rule for any drawn icon: 1 art px of black applied at the sprite's own pixel size **before** scaling.
- T60 to T65 land together before any release (T60 removes the strip, so trinkets and pocket items are absent until T63 and T64 land). Push each only when the app still compiles; Sean installs only released versions.
- Every ticket adds its player-facing bullet under `## 0.4.7` / `### App` in `CHANGELOG.md` in the same commit (CLAUDE.md, Release notes).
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

## 0.4.7: Notes tab data (Sean's decisions, Dec 12 2026)

Design: `docs/notes-data.md` (read only the section named in each ticket). Decisions: Next goal **prefers** marks reachable this run, then falls back to any pending mark; a Look-for item not in the collection **stays hidden** (as on the Room tab); mark names **English for now**. Order is **A1, A2, N1**: N1 reads `unlocks.json`, so A2 comes first. E0, M1 and N2 are written after A2 (M1 and N2 need E0's evidence: Sean's PC save dump). No appearance change here beyond the Look for text, so no mock-up; N1 ends with Render stills.

### A1: `marks.csv` (art repo)
- **Agent:** schoolbag-builder (Sonnet medium). **Repo:** private `seandettmann/schoolbag-art` only; nothing goes in the schoolbag repo.
- **Objective:** hand-made `tables/marks.csv`: which completion marks unlock which achievements, per character. Columns `character,need,difficulty,achievements` (`need` = mark keys joined with `+`: momsHeart, isaac, satan, blueBaby, lamb, bossRush, hush, megaSatan, delirium, mother, beast, greed; `difficulty` 1 or 2, Greed rows 1 = Greed, 2 = Greedier; `achievements` = ids joined with `+`; "all marks" rows list every mark in `need`). About 350 to 450 rows covering all 34 characters.
- **Sources:** the wiki's Completion Marks page (CC BY-SA; note it in the art README), cross-checked against `achievements.xml` text. Flag rows you are unsure of in a `notes` file beside the CSV rather than guessing; tainted rows are the hardest.
- **Accept:** a check script (`tools/check_marks.py`, in the art repo) passes: every achievement id exists in `achievements.xml`, every `need` key is valid, all 34 characters appear, Sean's rule difficulty in {1,2}. Report the unsure-row list so Sean can spot-check 10 rows.

### A2: `cut_unlocks.py` and `unlocks.json`
- **Agent:** schoolbag-builder. **Needs:** A1 done. **Repo:** the script and wiring live in this repo (`tools/artbundle/`); the generated `art/data/unlocks.json` goes in the art repo, pushed **before** N1.
- **Objective:** `tools/artbundle/cut_unlocks.py` writes `art/data/unlocks.json` (under 50 KB): `items {id:{q,a,f:[forms],t:[tags]}}`, `trinkets {id:a}`, `cards {id:a}`, `characters {type:a}`, `marks [{c,n:[...],d,a:[...]}]`. Quality `q` and `a` (achievement id, 0 = never locked) come from `items.xml` / `pocketitems.xml` / `players.xml`. Form tags f: guppy 0, fly 1, mushroom 2, angel 3, bob 4, syringe 5, mom 6, baby 7, devil 8, poop 9, book 10, spider 12. Tags t: `nokeeper`, `offensive`, `nogreed`, `quest`. Wire into `build_bundle.py` like the other data files. Full field spec: `docs/notes-data.md`, "Art data".
- **Accept:** item 20 has `a: 8`; Sacred Heart 182 has `a: 0`; Guppy form lists 7 items; file under 50 KB; bundle builds.

### N1: Look for column (app)
- **Agent:** schoolbag-builder. **Needs:** A2 pushed. **Paths:** `GameData`, `pools.json`, the Notes transformations page.
- **Objective:** in the Notes tab's Transformations list, show **Look for** per `docs/notes-data.md`, section "Look for": candidates are items with the form tag that are in `pools.json`, have a sprite, are not already held, have no `quest` tag, and are unlocked (`a == 0`, or `progress` absent so everything counts). Tainted Lost needs `offensive`; Keeper and Tainted Keeper exclude `nokeeper`; `run.difficulty >= 2` excludes `nogreed`. Rank by score (quality + reach), then reach, pool count, id. Show the first 3 and `+` when more remain; `forms[f] >= 3` or no candidates: nothing. An item not in the collection stays hidden, as on the Room tab.
- **Constraints:** app only; no mod or protocol change (`progress` does not exist yet, so unlocked-ness is "assume unlocked" for now). Bump nothing: 0.4.7 is already open. CHANGELOG bullet under `## 0.4.7` / `### App` / `#### Added`.
- **Accept:** Render: Guppy 1 of 3 holding item 145 shows 81, 133, 134 and `+`; Book Worm 0 of 3 shows 78, 292, 58. `StyleCheck` passes; Items and Notes checks still pass.

### E0: done (Dec 12 2026)
Sean's PC save dumped; result in the Project doc "E0 result - save format 10R and counter values (Dec 12)". Facts M1 relies on: the save magic is `ISAACNGSAVE10R` (the mod only accepts 09R, so today it cannot read a current save); chunks 1 to 4 keep their layout (chunk 2 = 523 four-byte counters); **mark counters are a bit set: 1 = normal, 2 = hard, 3 = both** (Greed: 1 Greed, 2 or 3 Greedier), confirmed against Sean's in-game marks (all of Isaac, Magdalene, Cain, Judas, Blue Baby, Eve, Samson, Azazel hard Mom's Heart; Tainted Isaac normal Isaac and Blue Baby = counters 235, 292 = 1; Azazel Greed = counter 137 = 1; Mother hard only Isaac = 423 = 3; Beast hard Isaac and T. Isaac = 457, 474 = 3).

### M1: mod `progress` and protocol doc
- **Agent:** schoolbag-builder (Sonnet medium), then schoolbag-verifier (protocol and persistence change). **Paths:** `mod/schoolbag/main.lua` (`collection.parse`, about lines 789 to 830; new code inside one function hung on `collection`, the main chunk is at 200 locals), `docs/protocol.md`, `docs/notes-data.md` (fix the mark wording), `tests/check_collection.lua`, `tests/schema.py`, `tests/stub_isaac.lua` if needed, `CHANGELOG.md`.
- **Objective:** the mod sends the additive top-level `progress` field described in `docs/notes-data.md` ("Protocol" and "Mod"), built when `collection` is (once per run). Design stays as written there except these corrections from E0:
  1. **Accept the 10R save.** The magic check becomes `ISAACNGSAVE` + two digits + `R` (09R and 10R must both parse); keep the chunk-id order check 1 to 4. Today a 10R save is refused ("not a Repentance+ save"), so `collection` itself is also fixed by this.
  2. **Marks are a bit set.** Decode a counter `v`: 2 if `v & 2 ~= 0`, else 1 if `v & 1 ~= 0`, else 0. The protocol's `marks` values stay 0, 1, 2 (none, normal, hard); `greed` is 1 for Greed and 2 for Greedier by the same rule. Update the "0 none, 1 normal, 2 hard" sentence in `docs/notes-data.md` to say this.
  3. **Counter table (copy exactly, it is not a formula).** Counter id = start + the character's index in its group. Mark keys and start ids per group:

     | mark | base (14) | The Forgotten | Bethany ... T. Jacob and Esau (19) |
     |---|---|---|---|
     | momsHeart | 27 | 203 | 214 |
     | isaac | 41 | 204 | 233 |
     | satan | 55 | 205 | 252 |
     | bossRush | 69 | 206 | 271 |
     | blueBaby | 83 | 207 | 290 |
     | lamb | 97 | 208 | 309 |
     | megaSatan | 116 | 209 | 328 |
     | greed | 130 | 210 | 347 |
     | hush | 144 | 211 | 366 |
     | delirium | 173 | 213 | 404 |

     Base order: Isaac, Magdalene, Cain, Judas, Blue Baby, Eve, Samson, Azazel, Lazarus, Eden, The Lost, Lilith, Keeper, Apollyon. The 19-group order: Bethany, Jacob and Esau, then Tainted Isaac, Magdalene, Cain, Judas, Blue Baby, Eve, Samson, Azazel, Lazarus, Eden, The Lost, Lilith, Keeper, Apollyon, The Forgotten, Bethany, Jacob and Esau. **mother** and **beast** are one 34-entry block each (423 and 457), index order: the 14 base, The Forgotten, Bethany, Jacob and Esau, then the 17 tainted in the same order as above. Source: the REPENTOGON `EventCounter` page (repentogon.com/enums/EventCounter.html); the groups above were read from it entry by entry (Hush base 144 to 157, Delirium base 173 to 186, Forgotten 203 to 213, the 19-groups contiguous).
  4. `character` mapping per `docs/notes-data.md` (base PlayerType; tainted pairs to their own row: Tainted Lazarus, Tainted Forgotten and so on use their own counters, the two halves map to one character). The Soul maps to The Forgotten, Esau to Jacob and Esau, Lazarus2 to Lazarus, BlackJudas to Judas (non-tainted); Tainted Lazarus's second form and Tainted Forgotten's Soul map to their tainted rows. Leave `progress` out for modded characters.
- **Evidence for the tests (Sean's real save, 10R):** a fixture built from these counters: counter 27 to 34 (Isaac, Magdalene, Cain, Judas = 3; Blue Baby, Eve, Samson, Azazel = 2); 216 = 3, 235 = 1, 254 = 3, 292 = 1, 311 = 3, 406 = 3; 137 = 1; 423, 457, 474 = 3; everything else 0. Expected for character Tainted Isaac: momsHeart 2, isaac 1, satan 2, blueBaby 1, lamb 2, delirium 2, beast 2, mother 0, hush 0, megaSatan 0, bossRush 0, greed 0; for Azazel: momsHeart 2, greed 1; for Isaac: momsHeart 2, mother 2, beast 2.
- **Constraints:** `protocol` stays 1; additive only; the mod never sends what the game hides from the player; leave `progress` out (never `null`) if the save was not read, chunk 2 has fewer than 491 entries, or the character is modded; locals at most 200; `/watch` shows one line (`progress: T.Isaac, 5/12 marks, 412 achievements`); `achievements` string of `0`/`1` from chunk 1, index 0 unused. CHANGELOG: a bullet in the current version's `### Mod` block (Added: the mod can read marks; Fixed: the mod could not read newer saves), one sentence, plain language, per CLAUDE.md. Do not change the mod version string beyond what the existing 0.4.7 release gate lists (that is Sean's release step).
- **Accept:** `tests/check_collection.lua` passes with a 09R case, a 10R case, a short chunk 2 (no `progress`), and the fixture above for Tainted Isaac, Azazel and Isaac; Isaac, The Soul to Forgotten, Esau to Jacob map correctly; `tests/schema.py` and `python3 tests/check_workshop.py` pass; local count at most 200 (the repo's check). Report exactly which checks ran. No Workshop upload and no push of the app; push the mod commit straight to `main` after fetching and fast-forwarding only when all checks pass.

- A1/A2/N1 written. Waiting: M1 (mod `progress`, written), N2 (Next goal, after M1).

## 0.4.7: build to the final mock-ups (Sean's decisions, Dec 12 2026)

Gap list with every measurement: `docs/mockup-gaps-0.4.7.md` (read the section for your ticket only). Mock-ups and their scripts are in the private art repo `schoolbag-art/tools/mockups/3dsplus/` (`out/` images, `scripts/optc.py` and `tabs3ds.py` hold exact numbers); read from there, never copy art into this repo. Decisions: the big "Time:" line is wanted; animations target **half a second** (adjust later); welcome and between-run pages use **hand-written menus, no icons**. The mock wins over the numbers in older tickets; an ordinary rule in a Project doc wins over the mock (record any such case). Each ticket ends with Render stills beside the mock-up crops for Sean, measured bounding boxes in the report, and a CHANGELOG line only for player-visible changes.

- T71 main screen to the mock-up `done` (full text: docs/tickets-0.4-archive.md)

- T72 Items tab to the mock-up `done` (full text: docs/tickets-0.4-archive.md)

- T73 welcome, between-run, win, death, saved, Settings, Help, About, Language pages on the 3DS paper (with T73b) `done` (full text: docs/tickets-0.4-archive.md)

- Not yet ticketed: fades (mock `fade_B`), passive run icons (mod data first), top-screen hearts (Thor mouse test), E0, M1, N2.
- To decide later: the welcome page always draws the pale wall (`wel_bg`) in every Backgrounds mode (it did before F2), so the Backgrounds setting's crossfade between runs can't be seen there; and, from F2, starting a run from Settings/Help/About fades from the home page, not the open page (existing newRun behaviour).
- To do later (Sean, Dec 12 2026, not yet designed or ticketed; each needs a decision on what it should show, then mock-ups): ascension when dying; boss-specific health bars where applicable.
- To do later (Sean, Dec 12 2026): apply the T80 alignment logic (a mask-based 6 point clearance, computed per pair, with the items' real drawn sizes) to the trinket spots and the pocket item spots, so differently sized items there sit the same way. Needs mock-ups first (appearance change); start from `Trinkets.java` (`CLEAR = 3`) and `Switch.tuck` (`TUCK_GAP = 3`), which use 3 points today.

- T74 Notes tab, layout F2 (Transformations + Look for) `done` (full text: docs/tickets-0.4-archive.md)

- T75 Remove the old Room tab; Notes shows at most 3 rows with scroll arrows (with T75b/T75c) `done` (full text: docs/tickets-0.4-archive.md)

- T76 Time line in the mock-up's Team Meat 12 bitmap font `done` (full text: docs/tickets-0.4-archive.md)

- T77 Dirt matches the 3DS colour; Dirt-only inks `done` (full text: docs/tickets-0.4-archive.md)

- T78 second pocket item tucks pixel-tight like the mock `done` (full text: docs/tickets-0.4-archive.md)

### T79: the two active templates: single (10x) and two (8x and 4x), height-matched bars, fades (app; Sean, Dec 12 2026)
- **Agent:** schoolbag-builder (Sonnet medium), then `schoolbag-verifier` (the swap and pose code, and four states). **Mock-ups:** picked by Sean (Dec 12; stills and the "Pick up second item" GIF, shown in chat); all numbers below are the mock-ups', so match them within 3 points.
- **Two templates, chosen by how many actives are held** (primary = slot 0, secondary = slot 1; a held item is one with `id > 0`). The primary is the item the player uses; the secondary is the Schoolbag's. No more tucking the secondary behind the primary: remove that mask logic (`BAG_GAP` clearance) if nothing else needs it.
- **Single template** (one active): primary at 10x, its drawn pixels' top-left corner at (86, 60). Its charge bar is where it is today (3DS bar at 5x, ink at (12, 18)); Sean did not ask for a change. Checked on the D6, Yum Heart and Guppy's Head.
- **Two template:** primary at 8x with its drawn corner at (120, 76); secondary at 4x with its drawn corner at (38, 10). They no longer overlap in the mock-ups' states; if a wide pair would overlap, draw the primary over the secondary and say so in the report, don't invent a rule.
- **Bars in the two template** (3DS bar, ink placed by its top-left, top level with its item's drawn top): zoom follows the item's drawn height, `zoom = drawnHeightInPoints / 50` (the bar's ink is 50 cells tall), as a float, kept at least 1. D6 primary at 8x gives about 3.0; Yum Heart secondary at 4x gives 1.6 (Sean picked 1.6). The primary's bar is to the item's right: ink left = the item's drawn right edge + 10 (D6: x 298). The secondary's bar is outside, to the item's left: its ink right edge 15 left of the item's drawn left edge, never left of x 4 (Yum Heart: ink left about 10). Dynamic: it must be right for every active, not just the mock-up pair.
- **Transitions** (reuse the existing pose/swap animation and its duration; ease-out, about 0.75 s in the mock-up): picking up a second item: the primary slides and shrinks from the single template to its two-template spot while the new secondary slides in from the left edge to its spot. Dropping to one item: the same in reverse; whichever item remains becomes the primary of the single template (grows and slides there). Swapping the two (the existing swap): they exchange the two-template spots, sliding and resizing between 8x lower-right and 4x top-left. **Bars fade**: during any of these the old bar fades out over the first half and the new bar fades in over the second half (no sliding bar); a swap does the same with each item's bar.
- **Keep:** the T71 checks, the standing top-screen rules do not apply (bottom screen), Jacob & Esau twins and co-op keep their own rows, the charged white outline and the Battery's gold overlay follow each item and each bar.
- **Accept:** Render stills for D6 alone, Yum Heart alone, Guppy's Head alone, D6 + Yum Heart, and one wide pair, matching the mock-ups; a mid-transition still for each of: pick-up, drop-back, swap (use the pose code's own time argument, as SwapCheck does); Style, Stack, Tabs, Swap, WordInk, Gamma and MapZoom pass, SwapCheck updated for the new spots and fade, with no rule loosened. CHANGELOG: one `#### Changed` bullet each for the new layout and for the fading bars, under `## 0.4.7` / `### App`.
- **Stop and report** instead of redesigning if: the swap code can't express the fade, a pair overlaps in a way the mock-ups don't cover, or a check needs a rule loosened.

### T80: the two-template primary tucks 6 points from the secondary, per pair (app; Sean, Dec 12 2026)
- **Agent:** schoolbag-builder (Sonnet medium), then `schoolbag-verifier` (swap and pose code). **Mock-ups:** picked by Sean (stills "Primary tucked 3 and 6 clear" and "Odd pairs 6 clear", Dec 12). Builds on T79 (`SPOT_X/Y/Z` in `Hud`, the pose code, `Switch`).
- **Change:** in the **two template** the secondary stays at 4x with its drawn corner at (38, 10). The primary stays at 8x but its corner is no longer fixed at (120, 76): it is the point where the primary's drawn pixels are **6 points clear** of the secondary's drawn pixels (a pixel-mask test at the items' own zooms, as the pocket tuck does: no bounding boxes; clear means no drawn pixel of one within 6 points of a drawn pixel of the other, a disc test, `dx*dx + dy*dy < 36`).
- **Rule to find the spot:** move the primary along the line from its drawn centre at the old spot (120, 76) to the secondary's drawn centre, in both directions, in 0.5-point steps; the spot is the free position nearest the secondary (coming from far away, the last free step before the masks come within 6 points). Round the corner to whole points. If the masks are already within 6 points at the old spot (a wide secondary), the primary lands further down and right (see the mock-up pair 3). Compute it once per pair of item ids and cache it; compute with a cheap method (a dilated mask of the secondary, one pass over the primary's pixels), because it runs on the Thor. A "?" placeholder item uses the placeholder picture's bounds and mask.
- **Mock-up numbers, to match within 3 points** (primary + secondary, primary's corner): D6 + Yum Heart (95, 55); Mega Blast (441) + Red Key (580) (85, 42); D100 (283) + Guppy's Head (145) (98, 57); Guppy's Head (145) + Mega Blast (441) (132, 87).
- **Follows from T79 unchanged:** the primary's bar is 10 points right of its drawn right edge and level with its drawn top, so it moves with the primary; the secondary's bar, the single template and all fades stay. The transitions (pick-up, drop-back, swap) end on the pair's computed spot: pick-up slides the primary from the single spot to its spot for the new pair; a swap makes the new primary and secondary a new pair, so each item goes to its new template spot, the primary to the spot computed for that pair.
- **Accept:** a pure, tested function for the spot (put it in `Switch` or beside it) with the four mock-up pairs as test cases; Render stills of those four pairs (use `mod.heartsOnTop` true, per CLAUDE.md); mid-transition stills for a swap and a pick-up with a pair whose spot differs from (120, 76); `SwapCheck` updated, no rule loosened; Style, Stack, Tabs, Swap, WordInk, Gamma and MapZoom pass. CHANGELOG: one `#### Changed` bullet under `## 0.4.7` / `### App` (or fold it into the existing layout bullet if that reads better).
- **Stop and report** instead of redesigning if the spot search can't finish within a frame's budget on the desktop (say how long it takes), or a mock-up pair can't be matched within 3 points.

### T81: the 6 point clearance is measured between the charged outlines (app; Sean, Dec 12 2026)
- **Agent:** schoolbag-builder (Sonnet medium), then `schoolbag-verifier`. **Mock-ups:** picked by Sean (stills "Pairs 6 clear from outline" and "Spacing by charge 0 1 1 2", Dec 12). Builds on T80 (`Switch.primarySpot`, `Hud.pairSpot`, `TWO_CLEAR`).
- **Change:** a fully charged active has a white outline one game pixel wide in all 8 directions (`Hud.chargedOutline`): 8 points on the primary (8x), 4 on the secondary (4x). The spot search now keeps **6 points clear between the two items' outlines**, always, whether or not either is charged (so the spot never moves when an item charges up). Equivalent test: grow the secondary's mask by a square of (secondary zoom + primary zoom) = 12 points (the two outlines), then by the 6 point disc; the primary's drawn pixels must stay out of it. Derive the margin from the two spot zooms (`SPOT_Z`), not a hard-coded 12. The result is rounded to whole points as before. Keep the cache per pair and the speed (report the search time again).
- **Mock-up numbers, to match within 3 points** (primary + secondary, primary's corner): D6 + Yum Heart (109, 66); Mega Blast (441) + Red Key (580) (97, 54); D100 (283) + Guppy's Head (145) (111, 68); Guppy's Head (145) + Mega Blast (441) (145, 99).
- **Follows from T80 unchanged:** the rule's direction (the line between the drawn centres, both directions, nearest free point), the bars (10 right of the primary's drawn right edge, level with its drawn top), the transitions ending on the pair's spot, the single template. A "?" placeholder item has no outline art difference: use the same margin.
- **Accept:** `SpotCheck` and `SwapCheck` expect the new corners (no rule loosened; the pure-function tests on solid blocks keep 6 clear between the grown silhouettes, with the rounding allowance); Render stills (use `mod.heartsOnTop` true) of the four pairs both charged, and the D6 + Yum Heart pair with neither, one and both charged, showing the outlines never overlap and never touch the other's art; Style, Stack, Tabs, Swap, WordInk, Gamma and MapZoom pass. CHANGELOG: the existing layout bullet already covers it; change it only if it is no longer true.
- **Stop and report** instead of redesigning if the search time goes past 10 ms warm on the desktop or a mock-up pair can't be matched within 3 points.

## 0.4.7: fades and transitions (Sean's decisions, Dec 11 and Dec 12 2026; full handoff in the Project doc "Handoff - 0.4.7 fades and transitions (Dec 11)")
Timing **B (Soft)** was picked from the mock-up (`fade_B.gif` etc. live in the art repo's mock-up outputs if present; otherwise the numbers below are the spec). All fades use smoothstep. No black ever shows between backdrops. **Assumption to confirm with Sean after F1 is seen:** he said "B is good to go" for the whole sheet, so floor change uses B's 600 ms timings too.

### F1: floor-change fade (app)
- **Agent:** schoolbag-builder (Sonnet medium), then `schoolbag-verifier` (the trigger and the "no fade" cases are easy to get wrong). **Status:** built, checked off-device (FloorFadeCheck and stills); waiting for the verifier and Sean's look on the Thor.
- **Trigger:** a floor change is a change of the **floor identity** = (`floor.stage`, `floor.stageType`, `floor.mirrored`, and `floor.altPath` if it differs), never a change in the map's contents, so revealing rooms, switching tabs, pausing or room-by-room changes never fade. The mod already sends all of these (`docs/protocol.md`, floor table); no protocol change. The first state after the app starts or a run starts is not a floor change (F2 owns run start).
- **Effect, 600 ms:** the old map fades out from 0 to 250 ms; the new map fades in from 250 to 600 ms; the floor's backdrop crossfades old to new across the whole 600 ms (reuse the existing room-change backdrop crossfade, which is 0.5 s today: make this one 600 ms); the rest of the HUD stays put. During a long floor-change cutscene the old map stays up (T55's 10 s grace) and the fade runs when the new floor's data arrives.
- **Same fade for:** entering or leaving the Dross II mirror world; Ascent and Home (earlier floors in reverse); a Glowing Hourglass or Forget Me Now snap back to an earlier floor (identity changes back).
- **Crossfade in place (no map fade):** the Backgrounds setting changing (old backdrop to new); Curse of the Lost question mark and text fading in and out as the curse comes and goes.
- **No fade (keep cutting):** room-by-room map reveals, tab switches (they keep the Pop animation), pausing.
- **Accept:** `SwapCheck`-style timing checks for the new fade (at 0, 125, 250, 425, 600 ms: map alpha 1, ~.., 0, .., 1; backdrop blend 0 to 1 over 600; ends pixel-identical to a never-moved frame); a check that revealing rooms, tab switches and pausing start no fade; Render stills (use `mod.heartsOnTop` true) mid-fade at 125, 300 and 450 ms for a Basement II to Caves I change and a mirror change; Style, Stack, Tabs, Swap, WordInk, Gamma, MapZoom pass. CHANGELOG: one `#### Added` or `#### Changed` bullet under `## 0.4.7` / `### App`.
- **Stop and report** if the map and backdrop can't be faded independently in the existing draw path, or the floor identity can't be told apart from what the app already holds.

### F2: run start and run end (app; after F1)
- **Agent:** schoolbag-builder (Sonnet medium; high only if the layered rework proves genuinely complex), then `schoolbag-verifier`. **Status (Dec 12):** built, checked off-device (`RunFadeCheck`, stills); waiting for the verifier and Sean's look on the Thor. Core: `core/RunFade.java`, `Hud.transition`, `Pages.wall`/`Pages.contents`.
- **Run start** (new or continued run; welcome or between-runs page to the HUD), 1050 ms, smoothstep: 0 to 300 ms the page's parchment contents (logo, subtitle, menu words, Isaac doodle) fade out; 0 to 1050 ms the welcome backdrop crossfades into the floor's own backdrop, continuous, no black at any point (the parchment itself never fades); 300 to 600 ms only the bare parchment shows over the blended backdrop; 600 to 1050 ms the HUD (map, tab stack, active items, pocket items, pickups, trinkets, passives, time) fades in.
- **Run end** (death, win, saved, or silence past the 10 s grace): the same sequence backwards, ending on the between-runs or death page (HUD fades out, floor backdrop crossfades to the welcome backdrop, page contents fade in last). The HUD must not fade out and then bounce back if the game returns within the grace period.
- **Layers** fade independently: backdrop (crossfade), parchment (fixed), page contents, HUD contents, map.
- **Accept:** timing checks at 0, 300, 600, 1050 ms for start and end; stills mid-fade (use `mod.heartsOnTop` true); the grace-period case has a check; the usual checks pass; CHANGELOG bullet.

## 0.4.7: hearts on the top screen (Sean, Dec 11 and Dec 12 2026)
Decisions (Project doc "Requirements - 0.4.7 overrides (Dec 11)", section "Hearts"; read that section only): the mod draws the single-player heart row on the top screen at **4x** (a 6-heart row is 384 px wide on the 1920x1080 top screen, i.e. 16-px hearts scaled 4 / 4.5 of the game's own point scale, since the game's view is 426.67 x 240 points), **default bottom-left**, 24 px from the left and bottom edges. **Sean, Dec 12: use the bottom-left default now; the tap toggle (top-left on a tap) waits for the Thor mouse test (M2).** Jacob & Esau keep their two fixed corners (existing `twins` code) and are not touched. Standing rule (this file, "Standing rule for every top-screen drawing"): everything the mod draws on the top screen follows the game's HUD Offset live and stays visible while paused. Hearts hidden by Curse of the Unknown: draw nothing (the mod never draws what the game hides from the player; `healthInfo`/`health.hidden`). The mod draws hearts only while it is hiding the game's HUD (`SchoolbagHudHidden`); with the HUD showing, the game's own hearts are there and the mod draws none.

### M2: mouse readout on `/watch` (mod, small)
- **Status (Dec 12): done, pushed.** The mod sends `input.mouse` (`x`, `y`, `down`, `presses`, or `available: false`; `docs/protocol.md`), `/watch` shows the "mouse:" line, `tests/check_mouse.lua`. Not yet tried on the Thor (Sean taps the top screen and watches the count).
- **Agent:** schoolbag-builder (Sonnet medium). **Objective:** Sean taps the top screen on the Thor and sees on the `/watch` page whether the game gets it: add a line "mouse: x, y, left button down/pressed (count of presses since the page loaded)" from `Input.GetMousePosition(true)` and `Input.IsMouseBtnPressed(0)` (wrapped in `try`, since neither is used by the mod today; absent API: "mouse: not available"). Nothing is drawn and nothing else changes; additive only, `protocol` stays 1, the state gets no new field unless `/watch` needs one (it reads the state: add `mouse` under `options`/`debug` only if required, document it in `docs/protocol.md`). main.lua is at the 200-locals limit: put the code inside an existing function or a function of its own. **Accept:** `tests/check_mod.py` and the Lua tests pass with a stub that has no mouse API and one that has it; `/watch` text for both cases shown in the report. No Workshop upload.

### H1: single-player hearts on the top screen (mod)
- **Status (Dec 12): done, pushed (mod only; no upload, no version bump).** `tests/check_hearts.lua`; `mod.heartsOnTop` in the state. Open for Sean on the Thor: how it looks, the HUD Offset units for the bottom-left anchor (derived), the heart spacing (the game's 12-point step gives a 304 px row, not 384 px), where the 24 px margin applies in the offset range. Not ported: The Lost, Tainted Magdalene's draining hearts, the other form of The Forgotten, The Soul and other two-form characters.
- **Agent:** schoolbag-builder (Sonnet **high**: the work is in two big structures, the existing `twins` closure and the heart rules). **After M2** (same file). **Files:** `mod/schoolbag/main.lua` (a function of its own: 200-locals limit), `tests/` (a new `check_hearts.lua` beside `check_twins.lua`), `docs/protocol.md`, `CHANGELOG.md` (one `#### Added` line in the 0.4.7 `### Mod` block), `docs/tickets-0.4.md`.
- **Build on** `twins` ("Jacob & Esau's corners", main.lua around 2740 to 2990): `heartRow`, `drawHeart`, `twinArtLoad`/`art.hearts` (the game's `ui_hearts.anm2`), the shields after the hearts, the "xN" extra lives, `hudShift` for the HUD Offset (its measured units: Jacob's corner moves {2, 1.2} points per Offset step, Esau's {-1.6, -0.6}; for a bottom-left anchor take Jacob's x and Esau's y unit and say that it is derived, not measured). Draw for **every player type except Jacob and Esau** (single player; with more than one human, draw only player 1's row: say what you did), every frame including while paused (no `hiddenByPause()`), nothing when the HUD is showing, nothing when `health.hidden`.
- **Layout:** scale 4/4.5 of the game's point scale (so a heart's frame is 16 points x 0.889 in game units: derive from `Isaac.GetScreenWidth()/GetScreenHeight()` so it stays right if the view size differs, as `drawCorner` does with `sw`, `sh`); six hearts per row, rows below each other as in the game, the block's **bottom-left corner 24 px (of the 1920x1080 screen) from the left and bottom edges** (so a second row sits below the first and the first row moves up when rows are added); shields and "xN" lives after the row as in `drawCorner`. The placement is one table entry (anchor = bottom-left) so a later toggle only switches it.
- **Heart kinds:** at least what `heartRow` supports (red, soul, black, bone, eternal, rotten, golden, broken) plus **Keeper's coin hearts** (the data is already in `health`; the sprite swap is in the Handoff Dec 11: coin heart art names are `h-CoinHeartFull`/`h-CoinHeartHalf`/`h-CoinEmpty`/`h-BrokenCoinHeart` in the app's `Hearts.java` rules, use the matching game animation names in `ui_hearts.anm2`). Characters the app's `Hearts.java` handles specially that the mod does not (The Lost, Tainted Magdalene's draining hearts, The Forgotten and The Soul's bone/soul forms, Tainted Cain, etc.): **do not port them in this ticket**; list in the report exactly which are missing and what the mod draws for them (it must draw nothing wrong: if unsure, draw the normal row).
- **Announce it (additive, protocol stays 1):** add to the state something like `mod.heartsOnTop = true` (name the field in `docs/protocol.md` and `tests/schema.py`; present only while the mod is drawing the hearts) so the app (H2) can stop drawing its own hearts. Do not change the app in this ticket.
- **Accept:** `check_hearts.lua` with the stub: for a representative state (hearts 9 of 12, 6 soul, 4 black mask, no extras) the draw calls' positions and scale at 1920x1080 and at another size, at HUD Offset 0, 5 and 10; a second row case; hidden under the curse; HUD showing; paused (still drawn); Keeper; Jacob/Esau untouched (`check_twins.lua` unchanged and passing); `tests/check_mod.py`, `tests/schema.py`, `python3 tests/check_workshop.py`, the local-count check (at most 200) pass; report the exact numbers. **Not verifiable here:** how it looks and whether the offset units are right: Sean checks on the Thor after a Workshop upload (his say-so; not part of this ticket). Push the mod commit straight to `main` after fetching and only when all checks pass; no Workshop upload; no app change; no mod version bump (release step).

### H1b: The Lost's mantle on the top-screen hearts (mod; Sean, Dec 12)
- **Agent:** schoolbag-builder (Sonnet medium). **Decisions (Sean, Dec 12):** the row stays **304 px wide** (the game's own heart spacing: keep H1's 12-point step); **The Lost must be in H1**: he starts with the Holy Mantle and Sean needs to see it on the top screen.
- **What the code does today (read, not tested in game):** The Lost (player type 10, `hp="0"`, starts with item 609 = Eternal D6; players.xml) and Tainted Lost (type 31, starts with the Holy Card pocket item) have no hearts, so `heartRow` gives an empty row; the game's mantle for The Lost is an *effect* (`GetEffects():GetCollectibleEffectNum(HOLY_MANTLE)` is 1), not an item he holds. `shieldsInfo(p)` (main.lua ~1339) works out the icon from the items held (Wooden Cross, Blanket, Holy Mantle) and **fills any shield it cannot place with `"holyCard"`**, so for The Lost it would draw the Holy Card's mantle icon (`HolyMantleHolyCard`), not the plain Holy Mantle one the game shows. The same `shieldsInfo` feeds the state's `shields` (so the app shows the same icon).
- **Change:** when the player is The Lost or Tainted Lost (`GetPlayerType()` 10 or 31) and the shield effect count is above what Wooden Cross / Blanket / Holy Mantle / Holy Card sources explain, the unexplained shields are the plain `"holyMantle"` (for Tainted Lost: the Holy Card he uses is a real source, keep `"holyCard"` where the card explains it: say what you chose and why). Everyone else unchanged. With no hearts, the mantle is the first and only thing in the row: it sits at the row's first heart position (bottom-left, 24 px margin as H1). The other characters' fill-with-`holyCard` rule stays.
- **Accept:** `tests/check_hearts.lua` gets The Lost (type 10, effect count 1, no collectibles): one `HolyMantle` entry at the first heart position (1920x1080, offset 0: px 56, 984 as H1's first heart); the same with the mantle broken (count 0): nothing drawn; The Lost holding Holy Mantle too (count 2): two shields in break order; Tainted Lost with the Holy Card; Isaac with an unexplained shield still `holyCard`; the state's `shields` for the Lost in `check_mod.py`/schema; `check_twins.lua` and all earlier Lua tests, `tests/check_mod.py`, `tests/schema.py`, `python3 tests/check_workshop.py`, `luac -p` pass; report exact numbers. Add one CHANGELOG line only if player-visible beyond H1's (the Lost's mantle icon in the app changes: one `#### Fixed` line in the 0.4.7 `### Mod` block). Push to `main` after fetching, mod tests only; no Workshop upload, no app change, no version bump.

### H2: the app stops drawing hearts when the mod draws them (app, after H1)
- **Status (Dec 12): done, pushed.** `mod.heartsOnTop` true: the header draws no hearts, shields or extra lives (Jacob & Esau rows unchanged); absent: pixel-identical to before. The second active and pocket title never referenced the hearts, so nothing to clamp. Not yet seen on the Thor; verifier not run.
- **Agent:** schoolbag-builder (Sonnet medium); `schoolbag-verifier` after it (protocol/compatibility change). **Change:** when the state says the mod draws the hearts (`H1`'s field), the app draws none (Hud's header hearts, `Hearts.java`, the second-active bar's overlap with them, the Jacob & Esau rows' hearts stay as they are: twins have their own); with an older mod (field absent) it draws them as today. The 3DS+ layout has no hearts on the bottom screen: check the pocket title clamp (`Hud` drops the hearts clamp already in T71) and the second active's art placement against `bottom_C_second.png`. CHANGELOG: one `#### Changed` bullet. **Accept:** Render stills with and without the field; the checks of T71 (Style, Stack, Tabs, Swap, WordInk, Gamma, MapZoom) pass; compatibility case (field absent) renders as today.

### A3: done (Dec 12 2026)
Unlock icons and names for unlocks that are not collectibles: 69 PNGs (32x32, Sean's "version 1" recipe) in the art repo's `art/unlocks/<achievementId>.png` (plain files in the bundle, no regions), names in `art/data/unlocks.json` under `others {achievementId: name}` (Keeper's Penny, Keeper's Wooden Nickel, Keeper's Store Key and Sticky Nickels set by `NAME_OVERRIDES` in `cut_unlocks.py`). Also fixed: `items.xml` `<null>` costume entries had hidden ten items' achievements (43, 45 to 48 and items 73, 74, 100, 101, 110 now carry theirs). Art `b1301d4`, public `21f2bca`. The full `build_bundle.py` run was not possible in this workspace (no `gfx/items`).

### N2: Next goal (app)
- **Agent:** schoolbag-builder (Sonnet medium). **Needs:** M1 (pushed), A2 and A3 (pushed). **Spec:** `docs/notes-data.md` "Next goal" (updated Dec 12; read only that section and "Protocol"). **Paths:** new `core/NextGoal.java` (logic, no drawing, like `LookFor`), `TabNotes.java` (draw and taps), `Ui` (tap state), `dev/NextGoalCheck.java` (new, wired into CI like `LookForCheck`), `dev/NotesCheck.java`, `dev/Render.java` (let a still set `progress` and a tapped unlock), `CHANGELOG.md`. Unlock data: `GameData.unlocks` (`items`, `trinkets`, `cards`, `characters`, `marks`, and `others {achievementId: name}` for non-collectibles); their icons: items, trinkets and cards from the item art as Look for does, everything in `others` from the bundle's `unlocks/<achievementId>.png` (32x32, drawn at 3x; if the app's bundle loader does not know the folder yet, wire it the way the pools or items folders are loaded).
- **Decisions (Sean, Dec 12), all mocked and picked:**
  1. **Goal only**, no unlocks from earlier bosses on the route. **No "All Marks" goals**: drop the rows whose `need` lists all 12 marks; every other row is its own goal.
  2. **Label is the boss name only**, never the mode: Mom's Heart, Isaac, Satan, Blue Baby, The Lamb, Boss Rush, Hush, Mega Satan, Delirium, Mother, The Beast, Greed (Greed and Greedier both say "Greed").
  3. **The mark icon carries the mode:** the game's completion-widget mark in the **black** row (y 112) for `d` 1 and the **red-outlined** row (y 96) for `d` 2 (Hard Mom's Heart, Greedier). Pin all 12 marks to their crops from `completion_widget.anm2` (layer order: Heart, Cross, UpsideDownCross, Star, Polaroid, Negative, MegaSatan, Greed, Hush, Knife, DadsNote, and the layer for Delirium; the game's own mapping to bosses is Heart = Mom's Heart, Cross = Isaac, UpsideDownCross = Satan, Star = Boss Rush, Polaroid = Blue Baby, Negative = The Lamb, Knife = Mother, DadsNote = The Beast: confirm each against the anm2 and say how, and flag any doubt for Sean instead of guessing).
  4. **Ranking** as the spec: `run.difficulty` 0 ranks `d` 1 non-Greed goals first, a Hard run ranks every non-Greed goal together, Greed runs likewise; then best unlock quality, count, fewest marks, `d` low first, mark order, lowest achievement id. A Hard goal on a normal run falls back behind the reachable ones (its red mark shows it needs Hard).
  5. **Unlocks are icons in two fixed slots on the right, always at 3x (96 px)**: one unlock takes the right slot (x 858 to 954), two take both (x 738 to 834 and 858 to 954); best unlock on the left in the two-icon case. Icon tops at y 774. The most any goal gives is two (304 goals give one, 19 give two); with more than two, show the best two and report it.
  6. **Text:** one unlock: line 2 reads `Unlocks: <name>`. Two unlocks: line 2 reads `Unlocks:`. **Shrink to fit:** the whole line 2 stays at the large size when it fits the room left of the icons (492 px wide with one icon, 372 with two) and otherwise drops to the smaller size (2x, drawn 6 px lower); report any name that still does not fit at the smaller size.
  7. **Tap (only with two unlocks):** tapping an icon fades the other to 40% (icons do **not** shrink or move), replaces line 2 with the tapped unlock's name (same shrink rule), and shows **no pools**. Tapping the same icon again or anywhere else returns to rest.
  8. **Resting on entry (Sean, Dec 12; he may change his mind):** whenever the Notes page opens, the Next goal's tap and Look for's tap (`ui.notesForm`, `ui.notesItem`) are cleared. Put it behind one named constant or method so it can be switched off in one place.
- **Layout (screen pixels, from the picked mocks in the art repo `tools/mockups/3dsplus/out/`: `nextgoal_long_shrink.png` (four states), `nextgoal_tap_last.png`, `nextgoal_single_withlabel.png` for the one-unlock look; script `scripts/nextgoal_mock.py`, read-only):** label "Next goal" at (252, 740) 3x grey; the mark at (252, 796) at 4x; the goal name at (342, 788) 3x ink; line 2 at (342, 832) 3x grey; icon row as item 5. The block stays within y 730 to 880. Fonts as the Notes page's other text in the app. Match the mocks; do not add anything they do not show.
- **Special cases (label line only, no icons):** `run.challenge != 0` first: `No marks in challenges`; `progress` absent or no goals for the character (modded): `Can't read your save's marks`; no pending goals: `Every unlock done`, and `Marks left: N` on line 2 when any of the 12 marks is below 2; all 12 marks at 2: `All marks complete`.
- **Constraints:** app only; no mod or protocol change. Do not change `LookFor`'s ranking (item 8 only clears its tap state). Bump nothing (0.4.7 open). CHANGELOG bullet under `## 0.4.7` / `### App` / `#### Added`, one plain sentence per CLAUDE.md.
- **Accept:** `NextGoalCheck`: Isaac with Mom's Heart and Isaac done normal and Satan normal gives Mega Satan with two icons (Mega Blast, Cry Baby); Hard Mom's Heart shows the red mark, the label `Mom's Heart` and the Lost Baby icon; no All Marks goal ever; Hard versus normal run ordering; every special case's text; tap, re-tap and tap-elsewhere states; tap state cleared on entering the page. Render stills in `/home/claude/out/n2/` beside the mock crops: Mega Satan resting and tapped (both icons), one-unlock states (Isaac's Tears, Lost Baby, a long name such as Immaculate Conception shrunk to fit), fresh Isaac, every special case; measured positions in the report against the numbers above (3 px). `StyleCheck`, `TabsCheck`, `NotesCheck`, `LookForCheck` and the new check pass; report which ran and which did not (the full art bundle cannot be built in the session workspace, so say how the check got its sprites).

### N2b: Notes taps persist for the run; icons for the three character unlocks (app and art)
- **Agent:** schoolbag-builder (resume the N2 builder). **Decisions (Sean, Dec 12), they replace N2 item 8:**
  1. **No rest on entry.** Turn the rest-on-entry switch off (`Ui.NOTES_REST_ON_ENTRY` false, or remove it if nothing else needs it) and change its checks to the opposite: a tapped Look for icon and a tapped unlock stay as the player left them when they switch to another tab and back. They are cleared when a **new run** starts (and when the state they point at no longer exists, as today). Say where in the code the run change is detected.
  2. **Character unlocks get icons like the Babies.** The three goals that unlock a character (Black Judas, Lilith, Bethany: `unlocks.json` `characters` values 108, 199, 404 are their achievement ids) draw the `c_question` tile today. Make 32x32 icons with the same recipe as `icon()` in `tools/artbundle/cut_unlocks.py` from the game's pop-up art (`extraction/gfx/ui/achievement/achievement_*.png`: find the right file for each id from `achievements.xml`, for example `achievement_199_lilith.png` for Lilith; say which file you used for each), write them as `art/unlocks/<achievementId>.png` in the art repo's working tree and add the names (Black Judas, Lilith, Bethany, from `players.xml`) to `others` through the same mechanism, then draw them in the Next goal like the other non-collectible unlocks and drop the `c_question` fallback for them. **Do not commit or push the art repo**: leave the changes uncommitted and tell the main chat, which pushes the art first. Keep `unlocks.json` under 50 KB.
- **Not in this ticket:** Delirium's mark crop (waiting on Sean's pick between two sheet columns).
- **Accept:** `NextGoalCheck` updated for item 1 (stays after tab switch, clears on a new run, Look for likewise) and for the three character goals showing icon and name; Render stills of the three character goals; the usual checks pass; report which ran. Push the app commit only after the main chat confirms the art is pushed.

### N2c: Delirium mark, grouped goals, Bethany icon, no separate Black Judas (app and art)
- **Agent:** schoolbag-builder (resume the N2b builder). Commit 28df339 is local and unpushed; build on it. **Decisions (Sean, Dec 12), mock-ups picked:**
  1. **Delirium mark** = sheet column **x192** of `completion_widget.png` (normal row y112, Hard row y96). Use it for the `delirium` mark everywhere (replace the x192 guess if the builder had one; say what was there). Show a still of a Delirium goal.
  2. **Grouped goals (layout A).** When a goal needs several marks together (34 Tainted rows: Boss Rush + Hush, and Isaac + Blue Baby + Satan + The Lamb), the goal is the whole group, not its first missing mark. In the mock, the marks sit in a row where the single mark normally goes, at 3x for two marks and 2x for four, 6 px apart, vertically centred on the usual 64-px mark slot; the name starts 14 px after the last mark. Line 1 is the boss names joined: `Boss Rush + Hush`; for four, `Isaac, Blue Baby, Satan, The Lamb` (boss names only, as everywhere). Line 1 drops to 2x when it does not fit the width left of the unlock icons (same fit rule as line 2). Line 2 and the unlock icons are unchanged. Show only the still-missing marks of the group in the row and the name list; ranking and tie-breaks stay as in `docs/notes-data.md`, with a group counting as its number of missing marks for "fewest marks". If the missing marks leave one mark, it renders as a normal single goal.
  3. **Bethany icon = "B1"**: the game's `ui/stage/playerportrait_bethany.png`, cropped to its bounding box, scaled to fit 30 px (BOX), alpha thresholded at 110, 1-px ink outline (55,43,45) around it, centred on 32x32. Mock script: `/home/claude/scripts_group_mock.py` (`fit()`); the finished PNG is `/home/claude/out/mock/bethany_B1.png`. Put it in `art/unlocks/404.png` and make `cut_unlocks.py` produce it by that recipe so a re-run does not overwrite it with the pop-up cut.
  4. **Drop the separate Black Judas entry**: remove `108` from `others`, `art/unlocks/108.png`, and the 108 override in `cut_unlocks.py`; Judas' goal shows Judas' Shadow only. Lilith (199) stays as it is.
- **Constraints:** `unlocks.json` stays under 50 KB; protocol and data format unchanged except what item 4 removes; art repo changes stay uncommitted for the main chat to push first; one CHANGELOG bullet for the grouped goals under 0.4.7/App/Added (player wording, no file names).
- **Accept:** `NextGoalCheck` covers: a two-mark group and a four-mark group for a Tainted character (row, joined name, shrink, one icon), a group with one mark left behaving as a single goal, Delirium Normal and Hard marks at x192, no `108` unlock anywhere, Bethany showing her icon; Render stills of each; the usual checks (`NextGoalCheck`, `NotesCheck`, `LookForCheck`, `StyleCheck`, `LineCheck`, `WelcomeCheck`, `TabsCheck`, `python3 tests/check_workshop.py`) pass; report which ran and which did not. Do not push; tell the main chat when ready.

### N2c addendum (Sean, Dec 12): four-mark groups as a 2x2 grid
- Replaces the four-mark row in decision 2. Four marks draw as a **2x2 grid at 2x** (32 px each, 6 px gap, 70x70 total, centred on the 64-px mark slot, left edge x252, order left-to-right then top-to-bottom). Names and line 2 start **20 px** after the grid (x342, the same as a single goal). The full `Isaac, Blue Baby, Satan, The Lamb` ("The Lamb", not "Lamb") then fits at the large size beside the icon; keep the shrink rule for anything that still does not fit. Two- and three-mark groups stay a row. Remove the "OPEN" line in `NextGoalCheck`; assert the fit. New still of the four-mark group. Same acceptance and rules as N2c; do not push.

### N2, N2b, N2c: done (Dec 12)
Notes tab Next goal block, shipped on main. Taps persist for the run (cleared on a new run); character, Baby and other non-item unlocks have icons; grouped goals (two and three marks in a row, four as a 2x2 grid); Delirium mark is sheet column x192 (no Hard Delirium row exists, so the Hard crop is checked by function only). Open: Thor check (tap, resting state, long names, group layouts), Lilith's icon is a rough cut.

### N3: Look for hides items the player has not unlocked (app)
- **Agent:** schoolbag-builder (Sonnet medium). **Files:** `TabNotes.java` and its Look for candidate code, `NextGoal.java` for the `achievements` parsing already there, `LookForCheck.java`; `docs/notes-data.md` (Look for) for the current rules.
- **Change (Sean, Dec 12):** a Look for item that is not unlocked is not shown. Unlocked means: its `unlocks.json` entry has no achievement (`a` is 0), or `progress.achievements` has "1" at index `a` (same indexing as the Next goal uses; the string's end counts as 0 only if `progress` exists). If the state has no `progress` (older mod), show everything as today. Item kinds: collectibles (`items`), and the same rule for `trinkets` and `cards` if Look for lists them. Rows, ranking, the first three and the "+" are applied after hiding, so a row with nothing left unlocked does not show.
- **Accept:** `LookForCheck` covers hidden locked, shown unlocked, no `progress` = unchanged, an achievement index past the string's end; the usual Notes checks pass (`NotesCheck`, `NextGoalCheck`, `StyleCheck`, `LineCheck`, `TabsCheck`); report which ran. Update `docs/notes-data.md` Look for in one sentence. Do not push; report.
