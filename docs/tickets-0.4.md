# Tickets: 0.4.0 and beyond

From Sean's Dec 4 2026 play notes. Agent names and model routing: see `CLAUDE.md`. A ticket marked **needs decision** or **needs evidence** isn't started until that arrives. Order within a release is priority order.

Status key: `open`, `blocked`, `done`.

## Before 0.4.0: the 0.3.1 / mod 0.3.5 queue

Jacob & Esau (app 0.3.0, mod 0.3.4) hasn't run on the Thor yet. Anything the Thor test turns up goes into 0.3.1 / mod 0.3.5, ahead of the tickets below. See `Requirements - Jacob & Esau` and `Thor testing handoff` in the Project.

## Decisions needed from Sean (these reverse earlier decisions)

- **D1** Banner descriptions and floor-curse strip (T15) reverse "titles only" (Nov 27 decisions #2). Assumed yes.
- **D2** Dropping good/bad from pill notes (T9) changes #5's "Good horse pill" wording. Assumed yes.
- **D3** Active item spacing (T5) revisits #11 option C (the game's layout). Assumed yes: add margin, keep the game's proportions.
- **D4** Hearts never shift (T6): always reserve the active item's space, even with no active. Check what the game does first.

---

## 0.4.0: room memory and bug fixes

### T1 Leftovers: design `done` (spec: `docs/leftovers.md`, Dec 4)
- **Agent:** schoolbag-architect (Opus high). Output: `docs/leftovers.md`.
- **Why:** the map doesn't show what's left in other rooms. Sean's top priority.
- **Known constraints:** protocol v1 `map.rooms[]` has no pickup info. The mod only knows rooms the player has been in (spoiler rule). It must remember each room's leftovers on leaving and persist them with the run, as the bag does. Additive field, no protocol bump. Lua's 200-locals limit applies.
- **Spec must settle:** what counts as a leftover (pedestal items, chests, coins, bombs, keys, hearts, cards, pills, trinkets); item IDs versus kinds; blind and unknown items; shops and devil deals; things removed by other means; mirror world; what the map draws and how it stays readable.
- **Acceptance:** a spec a Sonnet builder can implement without further design questions, with a `/watch` and Render check for each case.

### T2 Leftovers: mod `done` (Dec 4; Thor checks pending, see `docs/leftovers.md` section 3)
- **Agent:** schoolbag-builder (high). Mod 0.4.0, new protocol field, Lua tests in `tests/`.

### T3 Leftovers: app `done` (Dec 4; Render R1-R5 run against the art bundle, R5 byte-identical to 0.3.0; marks in thin/wide rooms are small, judge on the Thor)
- **Agent:** schoolbag-builder (high). Map tab drawing, `tools/mock_server.py` scenario, Render check.

### T4 Leftovers: verify `open` (Thor checklist only; Render done)
- **Agent:** schoolbag-verifier.

### T5 Active item too close to the top-left `done` (Dec 4; judge on the Thor) (D3)
- **Agent:** schoolbag-builder (medium). `Hud.activeItem` / `ACTIVE_X`, `ACTIVE_Y`.
- **Seen (Sean's photo, Dec 4, Flooded Caves):** a blue octagonal active sits hard in the screen's top-left corner, its outline nearly touching the top and left edges, with the charge bar right beside it. This is the game's own offset at 5x, so it's the layout itself that's too tight on this screen, not a bug.
- **Acceptance:** Render of three actives (Red Key, D100, a Schoolbag second active) with comfortable margin; hearts and bar don't overlap or clip.

### T6 Hearts shouldn't move when an active is held or dropped `done` (Dec 4; judge on the Thor) (D4)
- **Agent:** schoolbag-builder (medium). `HEARTS_X` is 188 with an active and 24 without.
- **Acceptance:** Render with and without an active shows the hearts in the same place.

### T7 Double-charged bar missing on actives `done` (Dec 4; judge on the Thor)
- **Agent:** schoolbag-builder (medium). The mod already sends `battery`. Progress and full state both missing.
- **Acceptance:** Render of a charged, partly charged and double-charged (battery) active.

### T8 Pocket items `done` (Dec 4; judge on the Thor)
- **Agent:** schoolbag-builder (medium). Three fixes, in order:
  1. Re-align the pocket text area.
  2. A title shows when two pocket items are held.
  3. The swap animation also works when both items are the same.
- **Acceptance:** Render of each; the swap check uses two identical cards.

### T9 Pill notes: drop good/bad `done` (Dec 4; needs the art repo change for T10) (D2)
- **Agent:** schoolbag-mechanical. Horse pills keep saying they're horse pills.
- **Acceptance:** `CardCheck`/Render still pass; no "Good"/"Bad" left in pill notes.

### T10 Welcome screen: text colour and cut-off pictures `done` (Dec 4; needs the art repo change for T10)
- **Agent:** schoolbag-mechanical for the colour (match the game's menu ink); schoolbag-builder (medium) for the animated pictures cut off on the right.
- **Acceptance:** `WelcomeCheck` passes; Render at the pixel-shift corners shows nothing clipped.

### T11 Death screen: ghost and text off-centre `done` (Dec 4; needs the art repo change for T10)
- **Agent:** schoolbag-builder (medium).
- **Acceptance:** Render of the death page, centred on the screen with the shift at its extremes.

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

## T22 Loading drawings for welcome and death (done; judge on Thor)
Sean's sort in `docs/loading-drawings.md`. Welcome deck 57 (4 old + 53; #23, #33, #34 cut after Sean found them too small; strokes grown 1px so line weight matches the old pictures), death deck 14 (ghost + 13), shuffled and kept across restarts (`Pictures.java`, pref `pictureDecks`). Drawings swap frames every 167 ms; only the ghost bobs. Needs art repo files: `sheets/drawings.png`, `data/drawings.json`, `regions.json`. Judge on Thor: 2x vs the old 4x pictures; stray taps near entries; death 3x/2x.
T22 follow-up: drawings are cut at half size into 2-pixel blocks (hard-edged, like the little pictures) and drawn at 4x on the welcome page and 6/4/2x on the death page; strokes grown 1px before the downscale (`cut_drawings.py --pixel 2 --embolden 1`). Superseded in 0.4.4: each drawing is fitted to one stroke width (`STROKE` = 2.6 picture px, `--stroke`; `--stroke 0` restores the fixed embolden/thresh).
T22: the death ghost is cut through the same pixel-stepping (`ghost_a/_b` in drawings.png; atlas cut kept as `ghost0_*`), drawn at 6x.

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

### T24 Gamma: measure the curve `done` (Dec 5; screenshots at Gamma 100, 150 and 50)
- **Finding:** the game's gamma is a plain power curve on every channel, applied to the whole frame (room, paper and ink alike): `out = in ^ (1 / g)` with `g = Options.Gamma` (1.5 at the menu's 150). At Gamma 100 the picture is unchanged. Measured, 0 to 255 per channel (100 -> 150): pause paper (195, 179, 157) -> (213, 201, 184); ink (53, 47, 45) -> (90, 83, 81); the small left paper (212, 200, 179) -> (226, 217, 202). The formula predicts each of these within 1 step. The pause ink at 100 (`352F2D`) matches the art's `362F2D`, so 100 is identity.
- **Cross-check (Dec 5, top-screen test card at Gamma 150 and at Gamma 50):** undoing `in ^ (1/g)` on each shot (exponent 1/1.5, and 2 for Gamma 50) gives the SAME colours from both within 1 to 2 steps on every swatch and every ramp step. So the curve is exact, Gamma 50 is `c ^ 2`, and the mod's own drawing (the card) gets the same curve as the game's art. The paused game's paper and ink at Gamma 50 also match `c ^ 2`.
- **Still open:** the bottom screen's values at the same moment (a screenshot of the app's test page); T26 (the app applies `c ^ (1/g)` to its colours and art).
- **Next:** fold the formula straight into T26 (no architect step needed).

(The original T24 text follows.)

### T24 Gamma: measure the curve (original ticket)
- **Agent:** schoolbag-architect (Opus high, read-only). Output: `docs/screen-match.md`.
- **Needs from Sean:** with the test cards (T30, T31) in place, a screenshot of each screen showing the card at Gamma 100 and 150 (and 50 if easy). Without them, the same known game art (the menu wall `CCBEBB`, the paper tan `C7B29A`, the pause screen's ink) at those settings, HUD on.
- **Spec must settle:** the game's gamma formula, fitted from the screenshots and the known art values; whether the mod's banners and Jacob & Esau corners are affected too; how the app applies a curve to its `Style` colours and art (a lookup table built when the value changes, bitmaps remapped once, not every frame); what happens at Gamma 100.
- **Acceptance:** a spec a Sonnet builder can follow, with a Render check showing the same swatch at 100 and 150.

### T25 Gamma and HUD Offset: mod `done` (Dec 5; judge on the Thor)
- **Agent:** schoolbag-builder (medium). New additive `/state` fields `options.gamma` and `options.hudOffset`; no protocol bump. New code goes inside a function of its own (200-locals limit). Lua tests in `tests/`; `/watch` shows both.
- **Acceptance:** the Lua test passes with the stub; `/watch` shows both values; an older app ignores them.

### T26 Gamma: app applies the curve `done` (Dec 5; judge on the Thor)
- **Agent:** schoolbag-builder (high). Reads `options.gamma`, applies T24's curve to `Style` colours and art, and does nothing when the field is absent. `Render` takes `gamma=`.
- **Design used (Dec 5):** one post-process pass over the finished frame, not per-colour or per-bitmap remapping. `core/Gamma` holds the 256-entry table (rebuilt only when the value moves 0.005 or more; off at 1.0). On the device `HudView` draws the frame normally and applies the curve with a GPU `RenderEffect` (AGSL `RuntimeShader`) on the view, only while gamma is not 1.0 (API 33+; none below 33, the frame draws as at gamma 1.0); Render does the same to its image (`gamma=<value>`). One pass covers every colour and all art, so nothing can be missed. Checked by `app/dev/GammaCheck.java` (wired into the App workflow).
- **Acceptance:** Render at `gamma=1.0` is byte-identical to today; at `gamma=1.5` the swatches match T24's measured colours; `StyleCheck` passes.

### T26b Gamma: GPU curve instead of the software pass `done` (Dec 5; judge on the Thor)
- **Agent:** schoolbag-builder (medium). Single file: `HudView.java`.
- **Diagnosis:** at game gamma 101+ the doodles on the paper went near-black. The off-screen software Bitmap path (`shot`/`shotCanvas`/`shotPx`) draws the `Hud.sketches` saveLayer + DST_IN group differently from the hardware canvas. The curve itself is not at fault: gamma 1.01 changes pixels by less than one level.
- **Fix:** the frame draws on the normal hardware path again; `applyCurve()` sets a `RenderEffect` (AGSL, `c^(1/g)` on unpremultiplied colour) on the view when `options.gamma` changes. All API 33 types sit in the nested `Curve33`, since minSdk is 29. `core/Gamma`, `Render gamma=`, `GammaCheck`, `Hud.sketches` and the floor cache are unchanged.
- **Acceptance:** `StyleCheck`, `GammaCheck` pass; Render at `gamma=1.0` unchanged; doodles stay visible at gamma 101+ on the Thor (confirmed by Sean on the Thor, Dec 5: the wall doodles stay faint across the whole game gamma range after the GPU curve change).

### T27 "Match top screen" page in Settings `open` (after T26) (D6)
- **Status (Dec 5):** Sean checked the bottom screen against the top at game gamma 150 and the colours look good, so T27 is not needed now and is parked until a visible mismatch shows up.
- **Agent:** schoolbag-builder (high). A Settings page with sliders for gamma offset, saturation and brightness that adjust only what's left after T26 (panel differences). The top-screen reference is the paused game itself: its pause paper and ink are the game's own art, with known values. The page shows the same colours as swatches (paper `C3B39D`-ish tan and ink `362F2D`, from `docs/test-card.md` / the pause screen, passed through the same gamma as T26), and Sean pauses the game and adjusts until the two screens look alike. Saved in the app's settings. No mod drawing.
- **Acceptance:** Render of the page; saved values change every screen; reset puts everything back to the T26 look.

### T28 HUD Offset: confirm the Jacob & Esau step sizes `done` (Dec 5; corner placement confirmed by Sean on the Thor, Dec 5: Jacob & Esau corners follow the game's HUD Offset setting and look right)
- **Agent:** schoolbag-mechanical once the evidence is in (named constants, exact numbers).
- **Needs from Sean:** one screenshot of Jacob & Esau at HUD Offset 0 and one at a middle setting. Also confirm in the mod's code that `Options.HUDOffset` (0 to 1, steps of 0.1) is converted to the 0 to 10 scale the measured points use. **Done:** the API reports HUD Offset as 0..1 (menu 10 -> 1.0, 5 -> 0.49999991, 0 -> 0.0); fixed in mod 0.4.4. Per-notch step sizes measured from Sean's screenshots match `TW_OFFSET_UNIT` (Jacob 1.98/1.20, Esau -1.61/-0.61 view points).
- **Acceptance:** the corners sit where the game's own HUD does at 0, 5 and 10.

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

### T36 Map: special rooms keep their full-size type icon `done` (Dec 6; judge on the Thor: badge on the current room's light fill unchecked) (D7 = b: full-size icon plus one small corner badge when anything is left; badge style to settle with D8)
- **Agent:** schoolbag-builder (medium). `TabMap.rooms` calls `MapMarks.draw`, which takes the type icon into a 2x2 slot and `continue`s; that is what shrinks the boss icon. Fix per D7. `MapMarksCheck` gets cases for a boss room, a shop and a treasure room with leftovers: the icon's size and position equal the no-leftovers case.
- **Acceptance:** Render of a floor with leftovers in the boss room, shop and treasure room: icons identical in size and place to the same rooms without leftovers; `MapMarksCheck` passes.

### T37 Map: soft room edges like the game's own minimap `done` (Dec 6; rooms at the game's 8x7 pitch with one thin seam; colour and outline continue in T42)
- **Agent:** schoolbag-builder (medium; high if it touches the big-room seams).
- **Evidence (Sean, Dec 6, two photos, same floor, Depths I, a plus-shaped group with an L room):** the game's minimap outlines the whole group in dark charcoal (not pure black), with thin dark seams between rooms; rooms are flat tan with square corners and nearly touch. The app's map has a pure black outline, wide black gaps between rooms, and rooms drawn with chamfered corners, so black shows in each corner. Photo colours are only roughly reliable; measure against the art's minimap frames.
- **Likely cause (from Sean's photos):** `TabMap.rooms` first fills every cell a room covers with a full `Style.BLACK` rectangle (9 x 8 game pixels at `ms`), then draws the room sprite on it. The sprite has chamfered corners, so each corner shows a square black notch, and every gap between rooms is solid black. The game's minimap has no such block; its dark outline is the sprite's own.
- **Fix to try:** drop the per-cell block and draw black only on the seam pixels that big-room art leaves (the case the comment gives), or draw the block at the game's outline alpha; compare with the shot.
- **Acceptance:** Render beside Sean's shot: corners chamfered, no black squares in them; L and big rooms have no gaps; `MapMarksCheck` passes.

### T38 Map: follow zoom on Select `open` (D8; spec in docs/map-zoom.md; Sean's answers Dec 6: zoom 14, ignore Select on small floors, Select only (no tap); T38a, T38b, then T38c verifier)
- **Agent:** schoolbag-architect (Opus high, read-only) writes the spec; builder implements.
- **Evidence:** Sean: with most of a floor revealed the zoom drops to about 4 to 6 (`ms`; the floor is fitted to the sheet, `TabMap.rooms`), and several marks in one room can't be told apart. The marks' own size follows `ms` (`MapMarks.fitZoom`). Output: a spec in `docs/map-zoom.md` covering the options in D8, the thresholds (below which `ms` marks reduce to the top one plus "+"), and how it interacts with T36/T37.

### T39 Trinket and pocket pictures and text bigger `open`
- **Agent:** schoolbag-builder (high; Render needed).
- **Scope:** the strip under the Map (`TabMap.strip`): trinkets at 3x and pocket items at 3x, names at 48 or 32; the Jacob & Esau header row (`Hud` rows at 3x). Raise pictures to 4x and names one font-grid step wherever the strip's height and half-width allow; keep the 4 x 2 trinket grid working. If it can't fit without taking height from the map sheet, stop and report the numbers instead of resizing the sheet.
- **Acceptance:** Render of: no trinkets; one; four; eight; a long item name; a long pocket name; two pockets sliding; Jacob & Esau. Nothing overlaps or clips; `StyleCheck` passes (sizes on the font grid).

### T40 Tab labels like the pause menu `open` (D9; Sean chose mock-up A, hand lettering at the big tier, Dec 6)
- **Agent:** schoolbag-builder (medium; Render needed). `core/Hud.tabs()` draws the labels in `Face.SMALL` at `TAB_TEXT` 64, `Style.INK_1`, with a pencil line under the open tab. Goal: heavier, larger, closer to the game's pause-menu lettering. Try first: the app's hand-lettering kit (core/Hand, as used for the welcome entries; this reverses style decision 1 for the tab labels only; Sean asked for it), upper or mixed case as the kit allows, at the largest tier that fits each scrap without touching its torn edges. If the kit can't do it (missing letters, too wide), fall back to the bitmap font emboldened one pixel, or one grid step bigger. Remove the pencil line under the open tab and the label lift (`TAB_LIFT`) that made room for it. Keep the tap areas. `StyleCheck` and the word-ink check must pass. Acceptance: Render of the three tabs with each open (and the Jacob & Esau layout), a before and after side by side; labels inside their scraps in every language the labels exist in (check `Words`).

### T35b Re-cut the big K in the art bundle `done` (Dec 6; art commit 1ebf97a in schoolbag-art; app change in the working tree)
- **Agent:** schoolbag-builder (medium). T35 found the cause: the only big K (`hl_178`, 12x24 px in `sheets/welcome.png`) was cut with its right side missing, and 24 px tall against about 18 for the other big letters. The app skips it (`Hand.CLIPPED`) and BACK uses the small K, drawn with a slightly thinner pen.
- **Fix:** re-cut the K in `tools/artbundle/cut_welcome.py` or `hand_picks.json` (its K picks are `bluebaby:UNLOCKED:5`, `pausescreen:KICK:0`, `thelost:UNLOCKED:5`), regenerate the art, push it to `schoolbag-art` **before** the app change, then remove `hl_178` from `Hand.CLIPPED` (the region id may change on regeneration).
- **Acceptance:** Render of BACK uses a big K as thick as its neighbours; `CLIPPED` is empty. Also make `WordInkCheck` able to catch a mis-cut letter (for example, compare each letter's picture height and right-edge ink against its tier's other letters), since its width test can't see this bug.

### T41 Jacob & Esau header at 4x `needs decision`
- T39 left the header pictures at 3x: at 4x row 1 clips the top and row 2 meets the coin and bomb box (about y=180). Options: move the coin box down, or grow the row step to about 105. Sean's call.

### T37b Map: charcoal outline and corner pixels `superseded by T42` (Dec 6: Sean's photo answers the charcoal question)

### T42 Map: match the game's outline, corners and fills `done` (Dec 6, built and verified off the device; judge colours on the Thor) (Sean said yes to the "closest match" mock-up, Dec 6; mock-up "Mockup map match to game", made from the art bundle's own room sprites)
- **Agent:** schoolbag-builder (high; touches `TabMap.rooms`, `MapMarks` colours and the big-room seams; Render needed). Do it after T39, same file, and before T43.
- **Evidence (Sean's photo of the game, Dec 6, a floor with an L room, a 2x2-sized dark L and a row of five rooms, TV tint included):** the game's outline is charcoal, about (60, 54, 52) in the photo, not black. It is 2 game pixels wide round the outside of the whole group and 1 game pixel between rooms; the outside corners step in by one pixel because the outline follows the rooms' own cut corners. Rooms keep a 1 pixel cut on each corner. Fills are much lighter than the app's: the current room brightest, visited rooms a light lilac (about (195, 182, 218) in the photo), seen but unvisited rooms mid grey (about (129, 120, 129)). The app's unvisited rooms are nearly black.
- **Note on T37:** T37 recorded the game's rooms as square-cornered. This photo shows a one pixel cut on every room corner, so the sprites' cut corners are right; only their colour is off.
- **Change:** (1) draw every black pixel of the room sprites in a charcoal `Style` colour (new token, start at 3C3634; check on the Thor), (2) add a ring of that colour one game pixel wide round the outside of the whole drawn group, grown with a plus-shaped step (4 neighbours) so outside corners step in and inside corners of L shapes stay square; seams between rooms stay 1 pixel, (3) map fills: visited, current and unvisited each get a `Style` colour as above, current brightest; recolour the sprite shading proportionally (shading stays visible), (4) icons and the leftover badge keep reading on all three fills (re-check `Style.HUD_TEXT` on the lighter fills). Colours are starting values sampled from a photo and are to be judged on the Thor, so keep them as three or four named tokens in `core/Style.java`.
- **Mock-up of the target:** `Mockup map match to game.png` (in the Schoolbag chat of Dec 6); the layout there is Sean's photo redrawn with the app's sprites.
- **Acceptance:** Render beside Sean's photo (a plus-shaped group with an L room, plus the 2x2 and L big rooms): outline charcoal and 2 pixels outside, 1 between rooms; outside corners stepped, inside corners of L shapes square; no gaps or black blocks in big rooms; fills as above; `MapMarksCheck`, `StyleCheck` pass and the map's text and icons are still legible. CHANGELOG `### App` `#### Changed` bullet under `## 0.4.5`.

### T43 Map: leftover marks scale with the room `done` (Dec 6, built and verified off the device) (Sean approved the "Mockup leftover icons v3 your picks" mock-up, Dec 6, 1:57 pm)
- **Agent:** schoolbag-builder (high; `MapMarks`, `MapMarksCheck`; Render needed). Do it after T42 (same file area).
- **Evidence (Sean, Dec 6):** a lone item in a large room draws small. Cause (read from `MapMarks`): every room's box is split into 2x2 slots and a single mark takes the first slot, each slot only one cell big, so a 2x2 room's one item is drawn at about a cell's size in its top-left corner, and an L room's first mark lands in its tip cell. Only a plain 1x1 room with one mark and no type icon is centred and bigger.
- **Rule (Sean's picks per room shape and count; sizes in whole-number zoom, `fitZoom`):**
  - **1 mark, every shape:** centred in the room's lit area, at the size a type icon has (62% of one cell: zoom 4 at map zoom 6) in 1x1, 1x2, 2x1 and L rooms; in a 2x2 room 62% of the lit area (zoom 6 at map zoom 6). In an L room it sits midway between the L's outer corner and its inner corner (for an L with the notch top-left, the point 12, 10.5 game pixels from the room's top-left, one pixel up and one left of the elbow cell's centre); mirror and rotate for the other L shapes.
  - **2 or 3 marks, in 1x2, 2x1 and 2x2 rooms:** the grid with the biggest whole-number zoom that leaves one game pixel between marks, centred in the lit area (a column in a tall room, a row in a wide room; in a 2x2 room 2 side by side, or 2 over 1 with the third centred under them).
  - **1x1 room, 2 marks:** side by side and larger than the slot grid (the 2x1 layout in miniature: biggest whole-number zoom with one game pixel between, centred in the lit area; zoom 2 at map zoom 6).
  - **1x1 room, 3 marks:** two across the top, the third centred under them (the same pattern as the pool icons on the item card), at the slot size used today. **4 marks:** the 2x2 slot grid as today.
  - **L room, 2 or more marks:** the corner (elbow) cell first, then a leg in reading order (top leg, then the left leg), each centred in its cell's lit area as the slots do today; with 4 or more the last slot is the "+".
  - **Everything else stays as today:** 4 or 6 marks in any other room, 2 marks in a 1x1 room is covered above (3 and 4 are as above or as today); the "+" appears when marks don't fit.
- **Centring fix (Sean saw marks leaning left, Dec 6):** the bright fill of a room sprite covers columns 2 to 7 of a 9-wide room (2 to 15 of an 18-wide one) and rows 2 to 6 of an 8-tall room, because the left and top edge carry a darker shade band. `MapMarks.INTERIOR` and `slots` end the lit box one column early (7 and 15, so the centre is half a game pixel left of the bright fill's centre). Use end columns 8 and 16 (exclusive) so the centre falls on the bright fill; rows stay as they are. The single mark in a small room (`(9 * ms - w * z) / 2`) has the same half-pixel lean. `MapMarksCheck` measures the lit box pixel by pixel; make it assert the new ends and that every drawn mark's centre is within one screen pixel of its slot's centre.
- **Type-icon rooms are unchanged** (T36): full-size icon plus one corner badge.
- **Acceptance:** Render of every shape (1x1, 1x2, 2x1, 2x2, each L orientation, mirrored) with 1, 2, 3, 4 and 6 marks matching the mock-up; marks centred and a pixel apart; `MapMarksCheck` and `StyleCheck` pass. CHANGELOG `### App` `#### Changed` bullet under `## 0.4.5`.

### T44 Banner descriptions: match the game's font, case and outline `needs evidence` (Sean's screenshots, Dec 6: Samson's Chains = the game, Perfection and Rusted Key = ours)
- **Agent:** schoolbag-builder (medium, mod; new code in its own function, 200-locals limit).
- **Evidence (three 1920x1080 screenshots, Dec 5 night):** the game writes the pickup line in mixed case, in a heavy, tightly spaced font with a solid black outline about two pixels wide, and about a quarter taller than ours. Ours is written in capitals only, in a lighter, wide-set font with wide gaps between letters and words and a grey outline. Both sit centred under the name on the ink, so placement and colour (white) already match. The cause is in `mod/schoolbag/main.lua`: `DETAIL_FONTS` tries `upheavalmini.fnt` first, which draws only capitals, and the fonts the game really uses for this line were never checked.
- **Needs evidence:** the game's `resources/font/` folder (all `.fnt` files and their pictures) from the PC with `ResourceExtractor`, into `schoolbag-art/extraction/font/`, so the right font file can be named instead of guessed. Also one more game screenshot of a description with a long line (to see how the game narrows it) and of a card pickup if the card line looks different.
- **Fix once the font is known:** put the game's own description font first in `DETAIL_FONTS` (keep the old ones as fallbacks), keep the text's own case, draw it with a solid black outline (two pixels, the game's way) instead of the grey one, size so the cap height matches the game's within a pixel, and re-check the squeeze for lines that are too wide.
- **Acceptance:** the same item (Samson's Chains, Perfection, Rusted Key) pickups side by side with the game's own banner for an item the game does show: same case, weight, outline and spacing; a long line still fits the screen; `python3 tests/check_workshop.py` passes; CHANGELOG `### Mod` `#### Fixed` bullet.

## Dec 6 afternoon feedback (drafted Dec 6 2026, 3 pm)

Source: Sean's message after the Thor session. Mock-ups (made from the art bundle, sent as PNGs, not published): `map_scratches_A/B/C`, `placeholders_A/B/C`, `backgrounds_row`.

### Decisions (Sean, Dec 6)
- **D10 Backgrounds is one setting with three values: Pale, Dirt (the old Brown, flat `0xFF1D1410`), Dynamic (default).** Dynamic = the dark per-floor looks plus the special-room looks (old Floor looks and Room looks both on). The Basement base, the Floor looks, Room looks and wall-doodle toggles and the Map/Items/Room doodle toggles are removed; no Backgrounds sub-page. The row shows hand-written text with a left and right arrow so it reads as tappable (tap cycles; layout still to pick from `backgrounds_row`, see T47).
- **D11 Doodles:** background, Items and Room tabs keep their doodles; the Map tab gets none. Items and Room doodle sets stay as they are, the same every run. Map tab gets paper scratches instead (D12).
- **D12 Map paper: scratches, scrapes and blemishes** instead of doodles. Sean first picked B, then changed his mind (Dec 6, 4 pm) to mock-up **A (light wear)**, the least intense: 7 scratches 5 to 12 game px, no scuffs, no specks; low contrast so rooms stay legible.
- **D13 Wall doodles:** Scatter is the one that stays, and it needs many variations that rotate per run (a set is chosen when a run starts and stays until the next run). T48.

### T45 Remove the long-press Backgrounds overlay `done` (Dec 6, verified off the device; HudView read but not compiled, the App workflow is the first compile)
- **Agent:** schoolbag-builder (medium; `HudView`, `core/Ui`, `core/Hud`, `core/Pages`, docs).
- **Spec (Sean, exact):** the 600 ms long-press on the floor name (and Greed target) that opens the Backgrounds page over the run, the page it opens (`Pages.overlay`), and everything tied to that workflow go. Remove `HudView.LONG_PRESS` and its hold timer, `Ui.bgOverlay`, `Ui.hold`/`longPress` and `holds` if nothing else uses them (grep first), the `ui.hold(...)` call in `Hud` (~line 754), the overlay draw in `Hud.frame` (~104, 130), the `bgOverlay` branches in `Pages` (~313, 439, 451) and `Ui.mapButton`, and their checks (`BackdropsCheck` overlay assertions, Render's `overlay=1`). Keep the Settings > Backgrounds sub-page for now: T47 replaces it. Update `docs/backgrounds.md` and `docs/backgrounds-settings.md` (delete the in-run entry paragraphs). Also remove the touch-slop and second-finger code that existed only for the hold.
- **Acceptance:** nothing left that mentions `bgOverlay` or `LONG_PRESS` (grep); a press held on the floor name does nothing; taps and swipes behave as before; all `app/dev` checks that run without art pass, and with the art bundle `MapZoomCheck` and `BackdropsCheck` pass; CHANGELOG `## 0.4.5` `### App` `#### Removed` bullet (a player-facing sentence).

### T46 Top-screen HUD stays visible and live while the game is paused `done` (Dec 6, mod 0.4.5; judge on the Thor: needs photos of the pause menu at HUD Offset 0, 5 and 10; open: whether the game updates the offset live, draw order over the pause panel, how corners look over boss intros and floor changes)
- **Agent:** schoolbag-builder (high; `mod/schoolbag/main.lua`, new code inside a function: 200-locals limit).
- **Evidence (Sean, Dec 6):** any HUD item the mod draws on the top screen must be visible and reactive while the game is paused, and changing HUD Offset in the pause menu must show the change at each step. Today `drawTwinCorners` (Jacob and Esau's actives and hearts) returns early when `hiddenByPause()` (paused 45 frames or more, `PAUSE_HIDE`), and so do the boss bar and the banners.
- **Change:** (1) `drawTwinCorners` and `drawBossBar` no longer check `hiddenByPause()`; they draw every render frame while paused. (2) The twin corners read `Options.HUDOffset` every frame (`hudShift` already does); check that its value follows the pause menu's HUD Offset slider live and, if the game only commits it on leaving the menu, say so in the report with the evidence (the debug console prints `HUD offset`). (3) The corners' contents (hearts, active item, charge bar) are read every frame, so they stay current while paused; confirm no cached value is only refreshed on `MC_POST_UPDATE` (which stops while paused) and, if one is, refresh it from the render callback. (4) Banners (item names, floor name) and the offline reminder stay hidden by a long pause, as they are notifications, not HUD. (5) Draw order: the corners must not sit on top of the pause menu's own panel; if the render callback draws above it, say so in the report and propose a fix (do not guess).
- **Needs from the Thor after the build:** a photo with the game paused and the HUD Offset slider at 0, 5 and 10 (Jacob and Esau run) showing the corners move.
- **Acceptance:** `tests/check_twins.lua` gains a case with `signals.pausedFrames = 100`: corners still draw, and changing `Options.HUDOffset` between two renders changes the drawn positions by `hudShift`'s step; `check_hud.lua`, `check_banners.lua`, `check_reminder.lua` and `python3 tests/check_workshop.py` pass; the CHANGELOG `### Mod` block (new mod version, see how 0.4.5's blocks are named) has a `#### Fixed` bullet.

### T47 Settings: one Backgrounds selector (Pale, Dirt, Dynamic) `done` (Dec 6, verified off the device; `MainActivity` and `HudView` read but not compiled, the App workflow is the first compile; Sean, 4:47 pm: layout A, Pale and Dirt both flat)
- **Agent:** schoolbag-builder (high; `Ui`, `Pages`, `Backdrops`, `Hud`, `MainActivity` prefs, `HudView`, checks, docs). Do after T45 (done).
- **Model:** replace `Ui.bgBase`, `floorLooks`, `roomLooks`, `wallDoodles`, `mapDoodles`, `itemsDoodles`, `roomDoodles` with one `Ui.bgMode`: `"pale"`, `"dirt"`, `"dynamic"` (default `"dynamic"`).
  - **Pale:** a flat wall, the 0.4.4 wall colour, no floor looks and no special-room looks (Sean: "drop the special-room looks").
  - **Dirt:** flat `BROWN` (`0xFF1D1410`, the old Brown), no looks.
  - **Dynamic:** the 24 dark floor looks plus the 12 special-room looks (old Floor looks on and Room looks on). The old Basement base goes.
  - `dark = mode != pale`. Text colours follow `dark` only, as in `docs/backgrounds-settings.md` (c).
  - **Wall doodles:** the toggle is gone. Until T48 lands, draw the existing `wd_scatter` layer on every mode (the builder's call; say so in the report). Pale uses the pale-ground tint, Dirt and Dynamic the dark-ground tint, as in the spec.
  - **Tab doodles:** the three toggles are gone; Items and Room always draw their doodles and scribbles. The Map tab's doodles and scribbles go too; T49 adds scratches in their place, so leave the Map page's paper plain meanwhile.
- **Prefs:** one pref `bgMode`. Migration from 0.4.4 prefs (`bgBase`, `bgFloorLooks`, `bgRoomLooks`): brown becomes dirt; pale with floor looks and room looks both off becomes pale; anything else (including the defaults) becomes dynamic. Remove the old keys in `settingsChanged()`.
- **UI (Sean picked layout A, `backgrounds_row`):** the Backgrounds sub-page and its `ui.settings = "backgrounds"` route go. Settings row 2 is a selector: label "Backgrounds" at the left, the value in the same hand-written face as the other row values with a "<" before it and a ">" after it (for example `< Dynamic >`), right-aligned on the sheet, the whole row a tap target that cycles Pale, Dirt, Dynamic (and wraps). Row height as today (50 in the row list); `rows()` handles it as a string value with the arrows included in the string.
- **Render:** `bg=pale|dirt|dynamic` replaces `base=`, `floorlooks=`, `roomlooks=`, `walldoodles=`, `mapdoodles=`, `itemsdoodles=`, `roomdoodles=` (keep `backdrop=0` as an alias for pale).
- **Built (builder's calls):** every mode draws the `wd_scatter` layer until T48 (the key always ends `+scatter`); `Style.BROWN_BASEMENT` stays only as StyleCheck's yardstick for the Basement tile; a 0.4.4 `basement` base migrates to Dynamic (the ticket's "anything else"); the Map tab's sketch table and the unused `BACKGROUNDS` title word were deleted; `Hud.sketches` lost its tab argument.
- **Acceptance:** `BackdropsCheck` and `StyleCheck` rewritten for three modes (keys: pale and dirt never contain a look; dynamic on a shop in the Caves gives `caves`-floor look and the shop's own look as in the spec's table); a Render of Settings looks like layout A; Settings > Backgrounds taps cycle through all three and wrap; Items and Room doodles unchanged against 0.4.4 defaults; Map tab shows no doodles; old prefs migrate as above (a small check); `docs/backgrounds.md`, `docs/backgrounds-settings.md` and the README's backgrounds paragraph rewritten (README also says what Pale, Dirt and Dynamic are); CHANGELOG `## 0.4.5` `### App` `#### Changed` bullet: Backgrounds is now one setting with Pale, Dirt and Dynamic (the default), and the extra options are gone.

### T48 Wall doodles: many Scatter variants, one per run `needs decision` (mock-up first)
- **Agent:** art in `schoolbag-art` (builder, `cut_walldoodles.py`), then app.
- **Sean (D13):** Scatter only; many variations (maybe a lot); one set per run, kept until the next run. Items and Room tabs keep their fixed doodles. Needs a mock-up of the variation approach (for example 8 to 12 `wd_scatter_N` layouts from the same sketch pieces with different picks and positions, and which run number picks which) and how Dynamic and Dirt grounds show them, before a ticket. Open: whether Pale shows them too.

### T49 Map tab: paper scratches instead of doodles `done` (Dec 6, verified off the device; mock-up A picked; judge on the Thor)
- **Agent:** schoolbag-builder (high; art script then `Hud.sketches`/`TabMap`). Do after T47's model is in (the Map doodle toggle is gone).
- **Change:** the Map tab draws no doodles or scribbles on the page; instead a fixed set of scratch marks, drawn into the paper layer under the rooms and icons: per mock-up A, 7 scratches of 5 to 12 game px with small bends, a darker core and a one-pixel light edge on some, no scuffs or specks, at the page's 4x. Fixed positions (not random per frame), the same every run. Cut as art (`sc_scratch_*` pieces in `scribbles.png`) or drawn in code from one seeded list; the builder chooses and says which. The mock-up script lives only in the Dec 6 chat's scratch folder; A's values: dark = paper x 0.62, alpha about 0.42 times a 0.6 to 1.4 fade along the line; light = paper + 22 at alpha 0.35.
- **Acceptance:** Render of the Map tab beside `map_scratches_A`: marks visible but quiet, none over text, rooms or icons; Items and Room tabs unchanged; CHANGELOG `### App` `#### Changed` bullet.
- **Built (builder's calls):** drawn in code, no art push: `core/Scratches.java` holds one fixed list of 7 marks (start, step string, light flags) and draws them in a layer kept to the page's paper, called from `TabMap.draw` after the page; colours are `Style.SCRATCH_*` tokens. Steps are `Style.UNIT` (4 points, as the mock-up's page zoom 4; the paper art itself is at 3x). `ScratchCheck` (needs the art bundle and state files for the pictures) holds them fixed and 12 points clear of everything but bare paper; StyleCheck holds the two colours to the mock-up's rules. The CHANGELOG bullet is under `#### Added` (a new thing, as Sean's brief said), not Changed.

### T50 Map strip: empty trinket and pocket states `needs decision` (Sean rejected `placeholders_A/B/C` on Dec 6, 4 pm: wants an empty spot that looks like it is waiting to be filled; new options `empty_slots_A/B/C`: A empty pedestal, B dotted frames with a plus, C dashed pencil outline of the thing that fits)
- Two separate states, today plain text ("No trinkets", "Empty pocket" in `TabMap.strip`): nothing in the trinket slots, and nothing in the pocket. Options: A dimmed slot icons and the game's empty-card brackets, B pencilled dashed boxes with a small word, C icon plus the words. Jacob and Esau's header rows (`Hud.twinRow`) also need the same states.

### T51 Dirt is the lighter, redder brown `done` (Dec 6, verified off the device; not compiled for Android) (Sean, Dec 6, 5:06 pm; exact spec, no mock-up needed: the colour is the old Basement base's, shown in `basement_backgrounds`)
- **Agent:** schoolbag-builder (medium; `core/Style`, `core/Backdrops`, checks, docs). Build on T47 and T49's uncommitted tree.
- **Change:** the near-black brown `0xFF1D1410` (`Style.BROWN`) is removed. Dirt becomes `0xFF3F231D` (today's `Style.BROWN_BASEMENT`, the mean of the Basement floor tile). Keep one token for it (name it `DIRT`; drop `BROWN` and the old name) and make `Backdrops.fill`, the Dirt draw path and every check use it. Dynamic is unchanged: the floor looks come from the game's backdrop ids, so they still differ floor by floor (the Basement look is about the same colour as Dirt).
- **Migration (`Backdrops.migrate`):** `brown` base becomes dirt; `basement` base with floor looks and room looks off becomes dirt; pale with both off stays pale; anything else becomes dynamic (a `basement` or `brown` base with looks on is dynamic).
- **Contrast:** every `StyleCheck` and `BackdropsCheck` rule that measured ink against `BROWN` or `BROWN_BASEMENT` now measures against `DIRT`; text colours must still pass (4.5 normal, 3.0 for the worst 10% of pixels as in the spec). If an ink fails on the lighter Dirt, report the numbers and propose the smallest token change; do not guess.
- **Docs and changelog:** `docs/backgrounds.md`, `docs/backgrounds-settings.md`, `docs/style.md` and the README say Dirt is the lighter brown; the T47 CHANGELOG bullet needs no change.
- **Acceptance:** nothing references `BROWN` or `BROWN_BASEMENT` any more (grep); Render `bg=dirt` shows `3F231D` ground (sample a corner pixel); the migration table checks pass for brown, basement (looks off, looks on) and pale; all app/dev checks pass.
- **Built (builder's calls):** `Style.DIRT` replaces `BROWN` and `BROWN_BASEMENT` (also `TestCard`'s flat fill); `Backdrops.migrate` sends a `brown` or `basement` base with both looks off to Dirt and the same bases with any look on to Dynamic (the ticket's parenthesis wins over its first line, so brown with looks on is Dynamic, not Dirt); no ink failed on Dirt; StyleCheck now measures ON_DARK against Dirt and grey 45 only (Dirt is the old tile-mean yardstick).

### T52 Map follow view: centre on the player, no edge clamp `done` (Dec 7, verified off the device; not compiled for Android) (Sean, Dec 7; exact spec, no mock-up needed)
- **Agent:** schoolbag-builder (medium; `TabMap.layout`, `MapZoomCheck`, `docs/map-zoom.md`).
- **Evidence:** Thor photos (IMG_8452, 8453): with Select zoom on a wide floor, the current room sits one cell left of the sheet's middle (and at the edge in another photo) because `layout` clamps each axis to the floor's box. Sean wants the player centred.
- **Change:** in follow view, an axis whose floor does not fit the map area is centred on the followed room's middle with no clamp (empty paper shows past the floor's edge; the clip is unchanged). An axis whose floor already fits keeps centring the floor as full view does (builder: say if you think that axis should centre on the player too; do not change it unasked). `centre == null` still means the floor box's middle.
- **Acceptance:** `MapZoomCheck` rewritten: wide floor 13x5 current at column 0, 6 and 12 gives the room's middle at page x = MAP_CX every time; same for rows on the tall floor 5x13 (and the Jacob & Esau area); mirrored floors centre too; small floors still equal full view; `docs/map-zoom.md` says "no clamp"; CHANGELOG `## 0.4.6` `### App` `#### Fixed`: the zoomed Map now stays centred on your room, also near the floor's edge.

- **Built (builder's calls):** `TabMap.layout` drops both clamps in follow view, nothing else in it changed (an axis that fits still centres the floor, as the ticket says; `rooms()` and its clip untouched); `MapZoomCheck` now asserts the room's middle at MAP_CX for columns 0, 6, 12 and at the area's middle for rows 0, 6, 12 on both areas (within 1 px on rows, since the origin is floored), plus new origins (ox 412 and -932, oy 272 and -904, J&E -813, mirrored -932); `docs/map-zoom.md` updated. The 16-of-21 visible and 9-whole counts at column 6 are unchanged.

### T53 Map room colours: game greys `done` (Dec 7, verified off the device; not compiled for Android) (Sean picked option A, Dec 7, from `map_colors_mock`)
- **Agent:** schoolbag-builder (medium; `core/Style`, `StyleCheck`, docs).
- **Change:** `MAP_CURRENT` 0xFFF4F4F4, `MAP_VISITED` 0xFFA8A8A8, `MAP_UNSEEN` 0xFF666666, `MAP_OUTLINE` 0xFF2A2828 (the old lavender values were sampled from a tinted TV photo). Shade stays 0.63 of the fill. The red corner badge `MAP_BADGE` stays; check it still reads on the lighter greys and report if not (do not change it unasked). Leftover-mark colours and icons stay.
- **Acceptance:** Render of the Map tab with the three room looks and a badge matches option A's mock-up values (sample a pixel of each fill); `StyleCheck`, `MapMarksCheck`, `ScratchCheck` pass; CHANGELOG `## 0.4.6` `### App` `#### Changed`: map rooms use the game's own greys instead of lavender.
- **Version:** raise `versionName` in `app/build.gradle` to 0.4.6 and add a `## 0.4.6` section ("Needs the Schoolbag mod 0.4.5 (Workshop)", no mod change). Do this once, with whichever of T52/T53 lands first. Do not push; report to the main chat for the verifier.
- **Built (builder's calls):** the four tokens in `Style` changed as specced and `docs/style.md` updated; no check needed a threshold change. `MAP_BADGE` left alone: against the new fills its contrast is 5.2 on current, 2.4 on visited and 1.0 on unseen, but leftovers only exist in visited rooms (current or visited), so it reads on both; flagged for a Thor look. 0.4.6 version and CHANGELOG section were added once, here.

### T54 Mod uploads on request, not on every push `done` (Dec 8, verified; dry-run dispatch run 48085046963: test passed, upload skipped) (Sean, Dec 8; decision made: gate now, manual upload; exact spec, no mock-up needed)
- **Agent:** schoolbag-builder (medium; `.github/workflows/mod.yml`, `CLAUDE.md`, `README.md`). No app or mod code changes.
- **Why:** a push to `main` that touches `mod/` uploads to the Workshop at once. The item is private today, but once it is public that reaches every subscriber untested, and the Distribution plan lists it as "to decide before release". Sean chose to gate now. Main stays the trunk (no feature branches); the push only checks, the upload is a decision.
- **Change:**
  1. `mod.yml`: split into two jobs. `test` (today's "Test the mod" step, unchanged commands) runs on every trigger: the push to `main` touching `mod/schoolbag/**` or `mod/preview.png`, and `workflow_dispatch`. `upload` (the "What to upload" and "Upload to the Workshop" steps, unchanged) has `needs: test` and runs **only** on `workflow_dispatch` from `main` with the new input `upload` true. Keep the existing `note` input.
  2. New `workflow_dispatch` input `upload`: boolean, default `true`. `false` runs the tests only (a dry run, so the dispatch path can be checked without touching the Workshop).
  3. Concurrency: keep the `mod-workshop` group with `cancel-in-progress: false` on the `upload` job only, so test runs on pushes never queue behind an upload.
  4. Rewrite the header comment of `mod.yml` to say what the push does now (tests only) and that the upload is started by hand (Actions tab, Mod, Run workflow, or by a session with the REST call below).
  5. `CLAUDE.md` repo rules: replace "Pushes to `main` that touch `mod/schoolbag/` upload to the Workshop" with: a push that touches `mod/schoolbag/` only runs the mod's tests; the upload is started on Sean's say-so with `gh api repos/seandettmann/schoolbag/actions/workflows/mod.yml/dispatches -f ref=main -f 'inputs[note]=<note>'` (REST, not `gh workflow run`: GraphQL gets a 403 from a session); pushes that touch `app/` still build the APK. Add that a mod upload is a release step: update the version line the same session if it is a public release.
  6. `README.md` "Mod" bullet (about line 397): the push runs the mod's tests; the Mod workflow uploads when started by hand.
  7. Leave `tools/steam_login.sh`, `tools/workshop_vdf.py`, the secrets handling and the `if: github.ref == 'refs/heads/main'` guard as they are. Do not touch `app.yml`: test builds on every push stay.
- **Acceptance:** `python3 -c "import yaml; yaml.safe_load(open('.github/workflows/mod.yml'))"` parses; `on.push` still has the same `branches` and `paths`; `upload` has `needs: test` and an `if` that requires `github.event_name == 'workflow_dispatch'`, `github.ref == 'refs/heads/main'` and the `upload` input; the `test` job has no `if` that skips it on push; `python3 tests/check_workshop.py` still passes (update it only if it reads the workflow file; say so); `actionlint` run if installed, otherwise say it was not; CLAUDE.md and README read as above; no change under `app/`, `mod/`, or `.github/workflows/app.yml`. Do not push; report to the main chat for the verifier.
- **After the push (main chat, not the builder):** dispatch the Mod workflow on `main` with `upload=false` and confirm `test` passes and `upload` is skipped. The next push that really touches the mod must show `test` only.
- **Not in this ticket:** a second private Workshop item for test uploads (Sean chose the manual gate over it); making the item public.

### T55 Silence grace 5 s to 10 s `done` (Dec 11, verified; HudView not compiled off-device) (Sean, Dec 11; exact spec, no mock-up needed: no visual change)
- **Agent:** schoolbag-builder (medium; `HudView.java`, `docs/map-zoom.md`, `docs/protocol.md` if it names 5 s for this, `CHANGELOG.md`, `app/build.gradle`).
- **Why:** Sean saw the between-runs page appear during a long floor-change cutscene, before the next floor's map loaded. The app treats more than `GRACE` (5 s) of silence from the mod as the run having ended (`HudView.silence()`), which shows the welcome page and resets the Map's follow state. Sean wants 10 s for now and will watch whether it still happens. The larger fix (a longer grace after a paused state, keeping the run when the seed matches) is written up in the project doc "Handoff - 0.4.7 floor-change silence bug (Dec 11)" and is **not** part of this ticket.
- **Change:** `HudView.GRACE` from `5_000` to `10_000` (keep the comment accurate). Update `docs/map-zoom.md` ("A silence over 5 s (GRACE)") to 10 s. Search the repo for other mentions of this 5 s grace (not the 5 s connection timeouts or the `perf` window in `docs/protocol.md`, which are unrelated) and update only those. Raise `versionName` in `app/build.gradle` to 0.4.7 and add a `## 0.4.7` section to `CHANGELOG.md` (`Released` line with today's date left as `Released December 11, 2026.`, "Needs the Schoolbag mod 0.4.5 (Workshop)", `### App`, `#### Fixed`: the between-runs page no longer appears during a short pause between floors.) if no 0.4.7 section exists yet. Do not touch anything else.
- **Acceptance:** `grep -n "GRACE" -r app/src docs` shows 10_000 / 10 s everywhere; the app's Java checks that exist for `HudView` or the silence path (search `app/dev` for a Check that exercises it) still pass, or say none exists; the CHANGELOG section passes the awk check in CLAUDE.md; no change under `mod/`. Do not push; report to the main chat for the verifier.
- **Built (Dec 11):** `HudView.GRACE` 10_000, `docs/map-zoom.md` 10 s, `versionName` 0.4.7, CHANGELOG 0.4.7 section. No other 5 s grace mention found (`docs/protocol.md` 5 s items are unrelated). No Check exercises `HudView` (Android View). Not committed.

### T56 Remove the test card completely `done` (Sean, Dec 11, 4:40pm: "remove the test card completely"; exact spec, no mock-up needed: nothing new is drawn)
- **Agent:** schoolbag-builder (high: app, mod, tests, tools and docs).
- **What it is:** the hidden colour-comparison page (`docs/test-card.md`, tickets T30 to T32): the app's page reached from About (`core/TestCard.java`, `Ui.testCard`, `Pages`/`Hud`/`HudView`/`Poller` hooks), and the mod's matching swatches on the main screen (the `SchoolbagTestCard` debug global, `GET /testcard`, `testCard` in `/state` and `/watch`).
- **Change:** delete it from the whole repo: `core/TestCard.java`; every use in `Ui`, `Hud`, `Pages`, `Style` (tokens used only by it), `HudView`, `Poller`; the About page's hidden entry; the mod's test-card code, endpoint and `testCard` state field in `mod/schoolbag/main.lua`; `tests/check_testcard.lua`, its entries in `tests/schema.py`, `tests/check_mock.py`, `tools/mock_server.py`, `app/dev/Render.java`, `app/dev/MapZoomCheck.java`, `app/dev/GammaCheck.java`, `.github/workflows/mod.yml` (a test step or path that names it); `docs/test-card.md` (delete); `docs/protocol.md` and `docs/map-zoom.md` (remove the mentions; the protocol change is a removal of an optional field the app only read, so do not bump `protocol`, and an older app that still asks for it must keep working: say in `docs/protocol.md` that the field is gone since mod 0.4.x / app 0.4.7). Old tickets in `docs/tickets-0.4.md` stay as history. Do not touch anything else (no refactoring of neighbouring code).
- **Careful:** if `GammaCheck`, `Style` or anything else uses the test card's swatch values for something that stays (for example the gamma maths or the colour tokens), keep that part and report it; do not delete shared code. The mod's main chunk is at Lua's 200-locals limit: removing locals is fine, adding is not.
- **Mod version:** make no Workshop upload. If the mod's version string has to change for a mod change to ship, say so in the report and leave it (Sean decides); the mod change only runs the mod's tests when pushed.
- **App version/CHANGELOG:** the app is already at 0.4.7 (T55). Add under `## 0.4.7` `### App` a `#### Removed` bullet: The hidden colour test card is gone. Add a `### Mod` block only if a mod version is released with it (it is not).
- **Acceptance:** `grep -rIi "testcard\|test card\|test-card" . --exclude-dir=.git` finds only old ticket history in `docs/tickets-0.4.md` and the CHANGELOG bullet; the core classes and every `app/dev` check still compile and pass (run the Java checks that exist, as the verifier would, and `python3 tests/check_workshop.py`, the mod tests the repo has: `tests/*.lua` with the repo's runner, and the Python tests); About page renders with `Render ... map about` and shows no hidden entry; `/state` from `tools/mock_server.py` has no `testCard`; the Android-only files (`HudView`, `Poller`) are not compiled off-device, so report that and review their diff by eye; no change outside the files named. Do not push; report to the main chat for the verifier.
- **Built (Dec 11, not pushed):** the test card is gone from app, mod, tests, tools and docs. Calls made: (1) `GammaCheck` stays, because it tests `Gamma` (which stays); it used the test page only as a source of flat swatches, so it now draws its own flat swatches and 16-step ramp (the same nine colours as literals) and keeps every assertion. (2) `Style.PAPER_SHADOW`, `PAPER_MID` and `PAPER_LIGHT` were used only by the test card, so they are deleted; `WALL`, `PAPER`, `INK_*`, `BLACK`, `WHITE` and `DIRT` are used elsewhere and stay. (3) Also deleted: the mod's `resources/gfx/ui/schoolbag_swatch.anm2` (used only by the test card), About's three-tap counter (`aboutTaps`, `aboutTapAt`, `TAP_GAP_MS`) and the run-start exception for the "testcard" page. (4) `app.yml` Gamma check comment reworded (it named the test page). (5) `docs/map-zoom.md` stated `onMap` with the old test card clause, and the real code already read `"none".equals(settings)`, so it now says that. (6) `docs/protocol.md` has a note that `/testcard` and `testCard` are gone (app 0.4.7, mod after 0.4.5); `protocol` stays 1. (7) Old CHANGELOG entries for 0.4.x releases that mention the test card are released history and were left. Mod version string not changed and no upload (Sean decides).
