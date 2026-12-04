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

### T1 Leftovers: design `open`
- **Agent:** schoolbag-architect (Opus high). Output: `docs/leftovers.md`.
- **Why:** the map doesn't show what's left in other rooms. Sean's top priority.
- **Known constraints:** protocol v1 `map.rooms[]` has no pickup info. The mod only knows rooms the player has been in (spoiler rule). It must remember each room's leftovers on leaving and persist them with the run, as the bag does. Additive field, no protocol bump. Lua's 200-locals limit applies.
- **Spec must settle:** what counts as a leftover (pedestal items, chests, coins, bombs, keys, hearts, cards, pills, trinkets); item IDs versus kinds; blind and unknown items; shops and devil deals; things removed by other means; mirror world; what the map draws and how it stays readable.
- **Acceptance:** a spec a Sonnet builder can implement without further design questions, with a `/watch` and Render check for each case.

### T2 Leftovers: mod `blocked by T1`
- **Agent:** schoolbag-builder (high). Mod 0.4.0, new protocol field, Lua tests in `tests/`.

### T3 Leftovers: app `blocked by T1, T2`
- **Agent:** schoolbag-builder (high). Map tab drawing, `tools/mock_server.py` scenario, Render check.

### T4 Leftovers: verify `blocked by T2, T3`
- **Agent:** schoolbag-verifier.

### T5 Active item too close to the top-left `open` (D3)
- **Agent:** schoolbag-builder (medium). `Hud.activeItem` / `ACTIVE_X`, `ACTIVE_Y`.
- **Acceptance:** Render of three actives (Red Key, D100, a Schoolbag second active) with comfortable margin; hearts and bar don't overlap or clip.

### T6 Hearts shouldn't move when an active is held or dropped `open` (D4)
- **Agent:** schoolbag-builder (medium). `HEARTS_X` is 188 with an active and 24 without.
- **Acceptance:** Render with and without an active shows the hearts in the same place.

### T7 Double-charged bar missing on actives `open`
- **Agent:** schoolbag-builder (medium). The mod already sends `battery`. Progress and full state both missing.
- **Acceptance:** Render of a charged, partly charged and double-charged (battery) active.

### T8 Pocket items `open`
- **Agent:** schoolbag-builder (medium). Three fixes, in order:
  1. Re-align the pocket text area.
  2. A title shows when two pocket items are held.
  3. The swap animation also works when both items are the same.
- **Acceptance:** Render of each; the swap check uses two identical cards.

### T9 Pill notes: drop good/bad `open` (D2)
- **Agent:** schoolbag-mechanical. Horse pills keep saying they're horse pills.
- **Acceptance:** `CardCheck`/Render still pass; no "Good"/"Bad" left in pill notes.

### T10 Welcome screen: text colour and cut-off pictures `open`
- **Agent:** schoolbag-mechanical for the colour (match the game's menu ink); schoolbag-builder (medium) for the animated pictures cut off on the right.
- **Acceptance:** `WelcomeCheck` passes; Render at the pixel-shift corners shows nothing clipped.

### T11 Death screen: ghost and text off-centre `open`
- **Agent:** schoolbag-builder (medium).
- **Acceptance:** Render of the death page, centred on the screen with the shift at its extremes.

### T12 Challenge icon: tap for more information `open`
- **Agent:** schoolbag-builder (medium). Header icon (`Hud.headerRight`); `data/challenges.json` has the goal.
- **Needs decision:** what "more information" shows (name, goal, rules?). Propose in a mock-up first.

### T13 Map misalignment and missing treasure room `needs evidence`
- **Agent:** schoolbag-builder (medium) to diagnose; schoolbag-architect if two attempts fail.
- **Evidence needed:** `/watch` → Copy state, captured when it happens, plus a note of what the game's own minimap showed. Two suspects: the app's L-shape offsets (shapes 9–12, top-left index) or the mod dropping a room (display flags 0).
- **Acceptance:** the captured state reproduces in Render before any fix; the fix makes the map match.

## 0.4.1: fidelity pass

### T14 Palette and parchment shadows `open`
- **Agent:** schoolbag-builder (high). Measure from the game's `pausescreen.png` (art repo `extraction/`) rather than eyeballing; match the scraps' colours and the pause screen's shadows.
- **Acceptance:** side-by-side Render of Schoolbag next to the pause screen, with sampled values listed.

### T15 Item descriptions and floor curse under banners `open` (D1)
- **Agent:** schoolbag-builder (high), mod. Description under the ink banner for items, trinkets and pocket items, in the game's size and font; an active floor curse's name on a paper strip below the floor banner. The app already sends the `_DESCRIPTION` strings.
- **Acceptance:** matches the game's own banner in screenshots; `SchoolbagBannerPaper` behaviour documented.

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
