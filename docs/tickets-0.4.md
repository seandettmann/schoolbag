# Tickets: 0.4.0 and beyond

From Sean's Dec 4 2026 play notes. Agent names and model routing: see `CLAUDE.md`. A ticket marked **needs decision** or **needs evidence** isn't started until that arrives. Order within a release is priority order.

Status key: `open`, `blocked`, `done`.

Finished tickets (and built ones that only await the Thor, listed in `docs/thor-queue.md`) live in `docs/tickets-0.4-archive.md`; this file keeps one index line for each. Agents read only their own ticket's section, never the whole file or the archive.

## Open after 0.5.0: to do and to decide

Nothing here is started; each needs Sean's decision first (and mock-ups for anything that changes appearance).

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

- T82 Single active centred on its charge bar `done` (full text: docs/tickets-0.4-archive.md)

- T83 Map: clip to the parchment's exact edge `done` (full text: docs/tickets-0.4-archive.md)

### T84 Notes: Transformations stay empty after picking up a Rosary `needs evidence`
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

- T110 Mod: hold Select + X to restart the run `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## Save not found under GameNative (Sean, Dec 19 2026)

Thor `/watch` (Dec 19): `collection: save not found`, looked in `C:\users\xuser\AppData\Roaming\GSE Saves\...`, `...\Goldberg SteamEmu Saves\...` (both `rep+persistentgamedata1.dat`) and `C:\users\xuser\Documents\My Games\Binding of Isaac Repentance+\persistentgamedata1.dat` (no `rep+`). So Notes says the save can't be read and `progress` is never sent. The Wine prefix is private to GameNative (Android/data shows only crash_logs, powercontrol, wine_logs), so Sean can't find the file by hand. GameNative maps Steam's userdata to `C:\Program Files (x86)\Steam\userdata\<id>\...` in the prefix, but the mod only searches there for accounts listed in `Steam\config\loginusers.vdf`, which GameNative probably lacks. Unconfirmed: the real location.

- T111 Mod: find the save under GameNative `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## White-fire ghost form read from the player (Sean, Dec 19 2026)

Thor (Dec 19, Dross II): after touching the white fire the player turns into The Lost (to enter the mirror world), but the top hearts did not fade and the Holy Mantle stayed after the hearts instead of taking the first slot. `/watch` in the mirror world read `floor: curses 0, MIRROR WORLD`, player type 0 Isaac, `shields: holyMantle`. H3's `buildTop` decides the ghost form from the level's Curse of the Lost (`curses & K.CURSE_LOST`), which is a different thing and is not set by the white fire (any character, Downpour II or Dross II). The real signal is unconfirmed.

- T112 Mod: ghost form from the player, not the level curse `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T113 Mod: ghost hearts a bit more see-through `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T114 Gamekid icon redrawn at the tab icons' scale `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T115 Mod: /watch probe for the mirror room `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

### T116 Map: mirror-room icon on the map `needs evidence` (T115) (builder, Sonnet medium; mod then app)
- **Objective:** the room that holds the mirror shows the game's mirror-room icon on the Map tab, in the real world and in the mirror world (so the way back is findable), as the game's minimap does. The art already exists (`i-mirrorroom`, used in the header, `Hud.java`); no new art and no mock-up needed (same icon, same size and placement as the other type icons, `TabMap` icon path). Not started until T115's evidence names the field that identifies the room.
- **Likely shape:** the mod adds `icon: "mirror"` (additive) to that room's `map.rooms[]` entry, only where the game's own minimap shows it (`display & 4`); the app's `TabMap` prefers it over the `type` icon. Protocol doc, CHANGELOG (App and Mod blocks) and a stub test follow.

- T117 Map: boss challenge rooms get the bloody orange sword `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T118 Passive icons stay put when the first pocket item appears `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T119 Waiting-screen drawings: every frame cut to the same line weight `done` (full text: docs/tickets-0.4-archive.md)

- T120 Waiting screen: parchment doodles never show through the drawing `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T121 Settings, Help, About, Language restyled; Back removed; Performance page `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T122 In-run testing data page, fed by the mod's own test list `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

- T123 Mod: the save finder stops pausing the game at run start `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)

## Stats column and Settings > Stats (Sean, Dec 21 2026)

- T124 Every stat optional in the left column, bigger numbers, a Stats page `built`, Thor test in docs/thor-queue.md (full text: docs/tickets-0.4-archive.md)
