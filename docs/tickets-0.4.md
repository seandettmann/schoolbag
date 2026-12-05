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
