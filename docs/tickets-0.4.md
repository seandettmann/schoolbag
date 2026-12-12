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

### T41 Jacob & Esau header at 4x `needs decision`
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

### T48 Wall doodles: many Scatter variants, one per run `needs decision` (mock-up first)
- **Agent:** art in `schoolbag-art` (builder, `cut_walldoodles.py`), then app.
- **Sean (D13):** Scatter only; many variations (maybe a lot); one set per run, kept until the next run. Items and Room tabs keep their fixed doodles. Needs a mock-up of the variation approach (for example 8 to 12 `wd_scatter_N` layouts from the same sketch pieces with different picks and positions, and which run number picks which) and how Dynamic and Dirt grounds show them, before a ticket. Open: whether Pale shows them too.

- T49 Map tab: paper scratches instead of doodles `done` (full text: docs/tickets-0.4-archive.md)

### T50 Map strip: empty trinket and pocket states `needs decision` (Sean rejected `placeholders_A/B/C` on Dec 6, 4 pm: wants an empty spot that looks like it is waiting to be filled; new options `empty_slots_A/B/C`: A empty pedestal, B dotted frames with a plus, C dashed pencil outline of the thing that fits)
- Two separate states, today plain text ("No trinkets", "Empty pocket" in `TabMap.strip`): nothing in the trinket slots, and nothing in the pocket. Options: A dimmed slot icons and the game's empty-card brackets, B pencilled dashed boxes with a small word, C icon plus the words. Jacob and Esau's header rows (`Hud.twinRow`) also need the same states.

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

### T60 3DS frame: parchment, map area, no floor title, no wall doodles `open`
- **Agent:** art step first (builder, in `schoolbag-art`, pushed **before** any app change), then schoolbag-builder (Sonnet medium).
- **Art step:** cut the 3DS bottom-screen paper into the art bundle. The source is on Sean's computer (`SCHOOLBAG/3DS/EXTRACTED - ...zip`, `content0/romfs/resources/`, `bottomscreen_backgrounds/paper.pcx`, 256x240; PCX 32-bit planar RLE, so a small custom decoder is needed). Reach it through the device bridge (stage files from Sean's folder); if the bridge is not connected, stop and ask Sean to attach it. The same pass cuts everything T61 to T64 need: `ui_chargebar_3ds`, `hudpickups_3ds`, `drawing_icons`, and the pickup font (`pftempestasevencondensed`, from the PC `fonts.zip` Sean supplied). Check `schoolbag-art` first; skip what is already there.
- **Parchment:** the 3DS paper at 4x, **stretched down to about 25 px from the bottom of the screen** (repeat a plain 20 art-px horizontal band) and **slimmed 8 art px** (remove a plain vertical band), so the left column has room. No fold marks or nails.
- **Map area:** about **x 205 to 1035, y 170 to 910** (centre 620, 540). Replaces `MAP_CX`, `MAP_CY`, `MAP_W`, `MAP_H`, `SHEET_BOTTOM` and the `GROW` arithmetic in `TabMap`; the map renderer itself stays (follow-by-default is a later ticket). Time centred on the sheet at the bottom (it keeps its text padding).
- **Removed:** the floor title; the app's wall doodles on backgrounds (the 3DS parchment has its own) and the strip under the map (its trinkets go to T63, its pocket items to T64). Backgrounds Pale/Dirt/Dynamic keep working under the new parchment.
- **Items and Room tabs:** only refit to the new sheet (content inside x 230 to 960, y 280 to 880, clear of the active item's corner about x < 345, y < 305). Their redesign (Items B, Notes F2) is later.
- **Acceptance:** Render stills at 1240x1080 for Map (a normal floor, an empty floor), Items and Room, each over Pale, Dirt and Dynamic; app compiles; existing checks pass. No Thor photo needed yet.

### T61 Active item and charge bars; second active `open` (after T60)
- **Agent:** schoolbag-builder (Sonnet medium).
- **Primary active** (mock-up: Yum Heart): **9x**, left edge **x 98, top y 60**, straddling the parchment's top-left corner (overlap intended, see Common), clear of the charge bar.
- **Charge bar:** the game's own overlay for the item's slot count (`ui_chargebar` overlays for 1, 2, 3, 4, 6 and 12 slots; the 3DS sheet has them at twice the PC size), drawn at **5x at the left** of the item; Yum Heart is 4 slots, shown at 3 of 4. Slot count comes from `actives[].maxCharge` (docs/protocol.md, `actives[]`); keep T7's double-charge (`battery`) bar. **If `maxCharge` cannot give the game's slot count for some item** (timed or special charge types), do not invent a protocol field: list the items and stop for the architect.
- **Second active** (Schoolbag's second active, `actives[]` slot 1; mock-up: Guppy's Head, 1 slot, shown full): **5x**, up and **behind** the primary, in the gap between the primary's top and the screen's top edge, to the right of the primary's top at **about x 285, y 6**, with **3 px of clear space** between its pixels and the primary's. Its charge bar is the **narrow one (2x)**, to the **left** of it at the same height (**about x 261, y 8**), partly behind the primary. Shown only while a Schoolbag holds a second active.
- **Acceptance:** Render stills: no active; Yum Heart at 3 of 4; a 1-slot, a 2-slot, a 6-slot and a 12-slot item; a double-charged item; Yum Heart plus Guppy's Head as second active, full and empty. `python3 tests/check_workshop.py` is not needed (app only).

### T62 Pickups: the game's font and 3x icons `open` (after T60)
- **Agent:** schoolbag-builder (Sonnet medium).
- Coins, bombs and keys in the game's own HUD font (`pftempestasevencondensed`: white fill, black outline and grey shadow baked into the glyphs, **drawn as-is, not recoloured**) at **6x**, every digit in a **fixed-width cell**. Icons (`hudpickups_3ds`) at **3x**, on one shared centre line, each level with its number's centre (**coin and key 5 px lower than the cell's centre; the bomb 6 px further left** so it has a gap before its number like the others). **Rows 14 art px apart** (63 px at the column's 4.5 scale). Sean approved the row spacing and 3x on Dec 11.
- Position: left column under the active item; the mock-up's exact x/y was not recorded, so place it clear of the charge bar and the chances stack (T63 sits below it), then expect one correction from Sean's still.
- Golden and giga variants and the key/bomb counts the app already draws keep working (check `pickups.*` in docs/protocol.md).
- **Acceptance:** Render stills for 0, 9, 10 and 99 of each, and a golden key and giga bomb.

### T63 Trinkets, and the chances stack that slides `open` (after T60, T62)
- **Agent:** schoolbag-builder (Sonnet medium).
- **Trinkets** (no text; mock-up: primary Cancer, secondary Petrified Poop): primary at **6x**, centred between the screen's left edge and the parchment's **average visible edge measured over the rows it occupies** (the edge is torn), a little above the bottom margin. Secondary at **4x**, up and slightly left of the primary with **3 px of clear space** between their nearest pixels (no overlap). Empty states (T50) are not decided: draw nothing for an empty slot.
- **Chances:** Devil, Angel and Planetarium sit in a **tight stack, rows 54 px apart**, in the left column **just above the highest held trinket**, on **every tab**. Each row: the game's stat icon at **3x, outlined**, plus the percent in the game's stat style: `Face.NUMBER` (`isaac-tempesta`) at its native size scaled **3x**, light grey fill (about 208, 203, 198), **1 px dark outline**, slightly translucent (matched by eye to Sean's screenshot; the font match is unverified). The Planetarium's change (for example "+3%", green) is small type under its number. Use the data the Notes stats grid reads today. The stats grid is removed from the Notes/Room page (it is gone in F2).
- **The stack slides** up or down when a trinket is picked up or dropped (mock-up `stack_slide.gif`; duration not recorded, use a short ease of about 0.3 s and let Sean judge). With no trinket the stack sits at the bottom margin.
- **Acceptance:** Render stills: no trinket, one trinket, two trinkets, over each tab; a stub test (like the existing animation checks) that the stack's target moves when the held-trinket count changes and settles.

### T64 Right column: pocket items (still), tab icons, draw and erase icons `open` (after T60)
- **Agent:** schoolbag-builder (Sonnet medium).
- **Pocket items:** no black box. Primary at **9x** (about 124x162 px), **22 px in from the top and right edges** of the screen. Its title in the pickup font at **5x**, centred vertically between the screen's top and the parchment's top, **right-aligned so it runs about 26 px over the card's left edge** (drawn on top; legibility over the card's white face is unchecked, report what you see). Secondary at **4x** (same as the secondary trinket), **tilted left 30 degrees**, right-aligned with the primary and tucked under it, then **nudged 5 px down** for a visible gap. Only the primary shows a title. **No switch animation yet** (separate ticket).
- **Tab icons:** the game's own sprites with their native 1 px black outline: **Map = the treasure map, Items = Box (collectible 198), Notes = Necronomicon (collectible 35)**. Centred together between the parchment's right edge and the screen's right edge, **140 px apart centre to centre**, ending just above the draw and erase icons. **Selected = full brightness, the others dimmed to 62%.** Tap selects the tab (existing behaviour); no Pop animation or haptics yet. Notes selects the existing Room page until the Notes ticket replaces it. The old hand-lettered tab labels (T40) go away.
- **Draw and erase icons:** from the 3DS `drawing_icons` sheet (4 tilted tools, 16x16 each; pencil and eraser), at the very bottom-right. **Icons only for now**, no function (assumed, Sean said "later").
- **Acceptance:** Render stills: pocket empty, one card, a card plus a pill, a rune; each tab selected in turn; a long pocket title.

### T65 Hidden map picture (Curse of the Lost) positioned from the map area `open` (after T60)
- **Agent:** schoolbag-builder (Sonnet medium).
- Sean picked option B on Dec 11 (`lost_options.png`). The question mark (`map_question`) at **12x** (384 px) and the line "Curse of the Lost: the map returns next floor" at size **72** (was 64), wrapped to two lines, **width 740**. The whole block (mark, **30 px gap**, two lines at size+4 spacing) is **centred on the map area** (centre x 620, y 540) and **nudged 10 px up**. A (10x, 64) was too small and C (14x, 80) crowded the sheet. The same block shows "The map is hidden for now" for the other hidden-map cause.
- Today's hidden branch in `TabMap` uses fixed page coordinates (mark at 336, text at 64..896, mark at 9x): position from the map area instead (T60's constants), so it follows the map area if that moves.
- **Acceptance:** Render stills of both messages, over Pale and Dynamic.
