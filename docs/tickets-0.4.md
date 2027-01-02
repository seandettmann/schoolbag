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

- T13 Map misalignment and missing treasure room `done` (full text: docs/tickets-0.4-archive.md)

## 0.4.1: fidelity pass

- T14 Palette and parchment shadows `superseded` (full text: docs/tickets-0.4-archive.md)

- T15 Item descriptions and floor curse under banners `done` (full text: docs/tickets-0.4-archive.md)

- T16 Watermark doodles: fewer and larger `superseded` (full text: docs/tickets-0.4-archive.md)

- T17 Item pool icon in the Items strip `done` (full text: docs/tickets-0.4-archive.md)

## Later (open tickets filed for after 0.4.x)

- T18 Repentogon research `done` (full text: docs/tickets-0.4-archive.md)

- T19 Dynamic backgrounds for special rooms `done` (full text: docs/tickets-0.4-archive.md)

- T20 New app icon `done` (full text: docs/tickets-0.4-archive.md)

- T21 Reference captures `dropped` (full text: docs/tickets-0.4-archive.md)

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

- T33 Test card: the mod draws the swatches too bright and too blue `dropped` (full text: docs/tickets-0.4-archive.md)

- T24 Gamma: measure the curve `done` (full text: docs/tickets-0.4-archive.md)

- T25 Gamma and HUD Offset: mod `done` (full text: docs/tickets-0.4-archive.md)

- T26 Gamma: app applies the curve `done` (full text: docs/tickets-0.4-archive.md)

- T26b Gamma: GPU curve instead of the software pass `done` (full text: docs/tickets-0.4-archive.md)

- T27 "Match top screen" page in Settings `dropped` (full text: docs/tickets-0.4-archive.md)

- T28 HUD Offset: confirm the Jacob & Esau step sizes `done` (full text: docs/tickets-0.4-archive.md)

- T29 Screen match: verify `dropped` (full text: docs/tickets-0.4-archive.md)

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

- T85 Notes: "Next goal" always shows "Can't read your save's marks" `done` (full text: docs/tickets-0.4-archive.md)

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

- T110 Mod: hold Select + X to restart the run `superseded` by T173 (Sean, Dec 26): the R Key replaces the combo, and T173 removes what is left of it (full text: docs/tickets-0.4-archive.md)

## Save not found under GameNative (Sean, Dec 19 2026)

Thor `/watch` (Dec 19): `collection: save not found`, looked in `C:\users\xuser\AppData\Roaming\GSE Saves\...`, `...\Goldberg SteamEmu Saves\...` (both `rep+persistentgamedata1.dat`) and `C:\users\xuser\Documents\My Games\Binding of Isaac Repentance+\persistentgamedata1.dat` (no `rep+`). So Notes says the save can't be read and `progress` is never sent. The Wine prefix is private to GameNative (Android/data shows only crash_logs, powercontrol, wine_logs), so Sean can't find the file by hand. GameNative maps Steam's userdata to `C:\Program Files (x86)\Steam\userdata\<id>\...` in the prefix, but the mod only searches there for accounts listed in `Steam\config\loginusers.vdf`, which GameNative probably lacks. Unconfirmed: the real location.

- T111 Mod: find the save under GameNative `done` (full text: docs/tickets-0.4-archive.md)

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
- Not to be started until Sean says his Thor tests are finished. Left after T131 and T185: remove the live view and long-press (T128) and its CHANGELOG bullets. Brief to be completed then; whether `/watch` itself stays is Sean's call.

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

**Order:** T167 is done (Thor, Dec 26). T168, then T169, T170, T171 are built. T172 then T173 (Sean's go, Dec 26). No upload or release until he says. Release the app tickets together, not one by one.

**Common to T168 to T173 (each brief relies on this):**
- 1240 x 1080 points. Page headers centre on x 600, everything else on **x 606**; left and right text limits 230 and 982.
- Names are pictures cut from the game's menu words, at 4x, never typed text. Sentences are Tempesta (`Face.NUMBER`) at 52, small rows at 39. No other sizes. Menu text is English only, as today.
- No Back button anywhere: the lit icon steps up a level (`Pages.up`). A row with a pointer is a link, and its whole row is the tap target, at least 100 high.
- No picture closer than 40 to the parchment's drawn edge, no header doodle closer than 32 (measure with `menus-final-2026-12-25/scripts/margins.py`).
- **Matching a still:** `Render` uses the same painter as the mock-ups, so a page rendered with the still's data differs from it only in the wall's doodles, if they are dealt differently. Compare by pixel, and explain any other difference.
- **Draw with `core/Menu.java` (T168, built).** `cover("...")` paints out the parchment's doodles; include `r` instead of the mock-ups' flat tan rectangle at x 956. `header` has a second form for doodles at different heights (About). `Menu` takes no taps: each page adds its own.
- States nobody drew (named in each ticket) follow the drawn ones. Render them and show Sean before release.
- Changes go in `CHANGELOG.md` under 0.8.0 `### App`; no version bump (0.8.0 isn't released).

- T167 Mod: the two Thor checks, restart while paused and the game's language `done` (Thor, Dec 26): restart works; language reads `en` (full text: docs/tickets-0.4-archive.md)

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

### T172 App: the new Settings, and banners in the game's language `built` (Dec 26), pushed (after T168) (builder, Sonnet medium; app, app/dev, docs)
- **Evidence (Thor, Dec 26):** `options.language` reads `en`, and Repentance+ on PC has no language setting.
- **Banner fonts (Thor, Dec 26; test.178):** Spanish and Russian banners work. Korean, Japanese and Chinese (Sean confirmed all three) drop every one of their own characters on the top screen: "IX - 은둔자" shows "IX -". The app's own screen draws them fine.
- **Decided (Sean, Dec 26):** no language setting. The language is the game's (`options.language`) only when it is one the app has and isn't `en`; otherwise the Thor's. The app's own screen uses that language. The words sent to the mod are the same, except for `ja`, `ko` and `zh`, where the mod gets the **English** words. This replaces the older wording below where they differ.
- **Resend:** the mod keeps the words it was given until the game closes and only asks when it has none. Send again whenever what should be sent differs from what was last sent, including the first connection after the app starts (it may have been updated while the game ran). English must overwrite every key an earlier send may have set.
- **Stills** (art repo `tools/mockups/3dsplus/menus-final-2026-12-25/out/`): `settings_between_runs.png`, `settings_paused.png` (without the key: T173). Source: `row`, `top`, `between` and `key` in `settings-tune-2026-12-25/scripts/MRun.java`.
- **Two settings, every choice in sight.** Game HUD: On, Off (On is today's `hideHud` false). Background: Dynamic, Dirt, Pale (`bgMode`). The pointer and full ink mark the one in use, the rest are the same ink at 68%; words never move when the choice does. Tapping a choice sets it (targets meet halfway between neighbours, at least 100 high). Saved values and defaults are unchanged.
- **Places:** between runs, names on base 392 and 614, choices' middles 460 and 668. Paused with the key, 346, 406, 560 and 612; paused without it (T173 not built, or an older mod), the between-runs places. The clock stays.
- **Header as picked, paused too (Sean, Dec 25):** star, title and moon stay where the stills have them. The active is drawn over the page, as today, so a wide one covers the star (123 of 170 actives, one held) and 5 reach the title. That is accepted: don't move, shrink or hide anything for it.
- **Banner language goes:** the row, the Language page (`language`, `Ui.runLang`, `tabLanguage`, `LANGS`) and the saved `language` choice. The game's codes are unconfirmed: the app has en, es, de, fr, ru, ja, ko, zh; accept `jp` and `kr` too. A game language that changes between runs applies without restarting the app.
- **CHANGELOG** (0.8.0 `### App`): the setting is gone and the language follows the Thor's; Japanese, Korean and Chinese players now get English banners in place of ones with missing characters.
- **Docs:** `README.md` (Settings, and each "Hide the game's HUD"), `docs/backgrounds-settings.md` section (e), `docs/protocol.md` where it names the setting.
- **Acceptance:** both pages match their stills, bar the key; `Render` can draw the paused tab (`Paused.java` beside `MRun.java` shows how); `TabsCheck` and `WelcomeCheck` lose the language list and gain every choice's tap; a check covers each language code, an unknown one, none, a change between runs, and that `ja`, `ko` and `zh` send English words while the app keeps its own; `tools/check.sh app` passes.

### T173 App and mod: hold the R Key to restart `built` (Dec 26), pushed, mod 0.7.24 not uploaded (Sean's go, Dec 26; T167: *Restart now* works) (after T172) Passed on the Thor (Sean, Dec 26). (builder, Sonnet medium; then verifier: protocol; app, mod, app/dev, tests, docs)
- **Stills:** `settings_paused.png`, `settings_paused_key_held.png`, and the motion in `Schoolbag Settings G7 key press.gif`. Source: `whole` and `key` in `MRun.java` (G7a).
- **Look:** a pencil rule at y 686 (x 230, 752 wide). The key (`mw_rkey`) at 8x, top 726, with `mw_hold` 28 to its right, middle 812, the pair centred on 606; the shadow (`mw_rkeys`) 8 right and 24 down. Pressed, the key drops 8, 16, 24 onto its shadow, 40 ms a step, and keeps its shape; let go, it comes back the same way. No fill, no other sign.
- **Hold:** 1 second from touch-down on the key or its words, then one `POST /restart` off the UI thread, with a buzz. Nothing is sent if the finger lifts early or slides off, a second finger lands, or the pause ends. The key stays down until the finger lifts and never fires twice. If the mod answers anything but 200, or nothing, the key just comes back up. Build on `LongPress`; the time line's own hold still works.
- **Shown** only while paused and only when the mod sends `mod.canRestart`.
- **After it:** the new run arrives as any other does (Map tab). A run on a typed seed restarts with the same seed, which the app doesn't see as new; the pause ending still leaves Settings.
- **Replaces Select + X** (Sean, Dec 26: cut everything left of it): remove `signals.watchRestart` with its counters and `ACTION_X`, its call in the render callback, its cases in `tests/check_restart.lua`, and the comments naming it. `docs/thor-checklist-0.7.2-restart.md` and the queued combo test are already gone. Keep Select ignored while paused (it stops a pause-menu press flipping the app to the Map), with its comment no longer naming T110. CHANGELOG history stays. Also remove `restartTest`, `?when=resume` and the two `/watch` buttons. The next mod version; the CHANGELOG says how to restart now.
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

### T179 App: Settings rebalanced, bigger and stacked `built` (Dec 26), pushed (builder, Sonnet medium; app, app/dev, docs)
- **Pick (Sean, Dec 26):** mock-up D, art repo `tools/mockups/3dsplus/settings-rebalance-2026-12-26/` (`out/D.png`).
- **Look:** without the R Key, Game HUD and Background at 5x, Background's three choices stacked, the block centred on y 630 between runs and 594 paused (clear of the time), bottom doodles covered. The paused page with the key is unchanged.
- **Taps:** full text width, meeting halfway between neighbours; some are under 100 high.

### T178 App: My Stuff! pages left and right, two item rows for a transformed brother `built` (builder, Sonnet medium; app, art repo, docs)
- **Picks (Sean, Dec 25-26):** art repo `tools/mockups/3dsplus/`. G1 from `twin-grid-2026-12-26/` (`out/G1-two-rows.png`). H2 for Jacob and Esau and H1 for everyone else, from `paging-2026-12-26/` (`out/H2-twins.png`, `out/H1-isaac.png`; `scripts/h-vs-core.diff` has the positions, `g` = 1 and `h` = 1 or 2; the twins' stills used G1). Scripts are throwaway: match the stills, write clean code, no system properties, no forced middle page.
- **G1:** a brother with at least one form shows two rows of 4x items, 6 a page (top 384, row step 148). A brother with none keeps 3x3. Page counts and the jump to the selected item follow the page size.
- **H1 (one player, every item page view):** `side_l`/`side_r` at 4x just outside the grid, centred on its height, replacing the up and down arrows. Wide grid: x `cx - 398` and `cx + 370`. Also Tainted Isaac's slot page and the view with the item panel open, which were not mocked: same spacing from the grid, clear of the slots, the panel divider and the paper's edge. If a view has no room, tighten its columns and say so.
- **Changed after the stills (Sean, Dec 26):** for one player (Isaac and Tainted Isaac) with a panel open, the side arrows looked squished, so that state keeps the up and down arrows exactly as before T178 (columns 124 apart, x 435). H1 with the panel closed and H2 (panel open too) stay.
- **H2 (Jacob and Esau):** `side_l`/`side_r` at 3x either side of each brother's name (x `cx - 160` and `cx + 139`, y `HEAD_TOP - 8`), replacing his up and down arrows. Grid columns stay 124 apart.
- **Both:** arrows show only with more than one page, dimmed at the first and last (no wrapping). Each has a generous tap area that covers no item, figure or other arrow. The brothers' shelf arrows (T177) stay as they are.
- **Docs:** CHANGELOG `## 0.8.0`, `### App`, Changed. `docs/thor-queue.md` one line. Mark `built`; update the G1 line in `docs/state.md`.
- **Acceptance:** `tools/check.sh app` passes, with the paging checks updated. `Render` stills (`heartsOnTop` true) on a middle page: Isaac with and without forms, panel open, Tainted Isaac, and Jacob and Esau with both, one and neither transformed and long names. Check by pixels that each arrow's ink is at least 8 px from items, figures, slots, names, divider and paper edge, and that no full item row touches a figure. Save the stills under `paging-2026-12-26/built/`. Commit and push to `main`; no release.

## HOHOHO update support (game 1.9.7.21 and 1.9.7.22, Sean, Dec 26 2026, 0.8.0)

Evidence: art repo `schoolbag-art/extraction/` (Dec 26). `items.xml` gained no entries: the Christmas items are reskins of existing ids, shown with the seed H0H0 H0H0 (seed effect 54, `SeedEffect.SEED_CHRISTMAS`; the enum name is unconfirmed, so fall back to 54). Art is in `gfx/promo/xmas/`, names in `stringtable.sta`. No mock-ups for T181 and T182: they copy the game exactly (Sean's go, Dec 26). The Christmas title screen showed only on Dec 25; the welcome page stays as it is.

### T180 App: rebuild the art bundle from the Dec 26 extraction `built` (builder, Sonnet medium; art repo)
- Run `tools/artbundle/build_bundle.py` (all its flags, sources in `schoolbag-art/extraction/`) onto `schoolbag-art/art`. It picks up the Dec 24 item descriptions (`info_display.xml`), the new strings and the transformation names, and new `hudpickups`/`minimap_icons` sheets.
- Compare old and new bundle before committing: list what changed and why. Anything lost or changed that the game update doesn't explain (hand-added or mock-up-made sheets the script doesn't regenerate) is kept or reported, not dropped. The mock-up sheets (`--sheets`) come from the existing bundle or art repo.
- **Acceptance:** `tools/check.sh app` passes with the new bundle; spot-check `Render` stills of Items with an open description and of the transformation shelf. Commit and push `schoolbag-art`.

### T181 App and mod: Christmas reskins and the no-achievements trophy `built` (builder, Sonnet medium; then verifier: protocol; mod, app, tools/artbundle, art repo, tests, app/dev, docs)
- Reskins (id: Christmas name, over): 150 Christmas Love (Tough Love), 362 Stocking (Lil Chest), 436 Eggnog (Milk!), 530 Naughty List (Death's List), 544 Candy Cane (Pointy Rib), 658 North Pole (Giant Cell). Collectibles only, not the trinkets with those numbers.
- Mod: while the seed effect is on, send an additive, optional flag in the state (in `docs/protocol.md`; `protocol` stays 1), and have the mod's own pickup banner use the Christmas name and line (the game's strings) for those six.
- App: while the flag is on, those six use the Christmas icon (`gfx/promo/xmas/items/collectibles/`, added to the bundle by the build script) and names/lines wherever a collectible's icon or name is drawn, including map leftovers and Next goal. A string the game doesn't have keeps the normal one. Info lines stay the normal item's (same effect). An older bundle without the art shows the normal item.
- Trophy: 1.9.7.22 made the Christmas seed disable achievements. Without REPENTOGON, `achievementsOff` is true when the effect is on.
- **Acceptance:** `tools/check.sh all` passes with checks for the flag, the swap and the trophy; `Render` still (`heartsOnTop` true) of Items with all six and the flag on, and unchanged with it off. CHANGELOG under `## 0.8.0` (App and Mod 0.7.24, not uploaded yet). `docs/thor-queue.md`: start a run with H0H0 H0H0.

### T182 App and mod: tree and present icons on the Map `built` (builder, Sonnet medium; then verifier with T181; mod, app, tools/artbundle, art repo, tests, app/dev, docs)
- The game added `IconPresent` and `IconChristmasTree` to `minimap_icons.anm2`. Cut both in `cut_mapicons.py` (names as its others).
- Mod: the leftovers record marks rooms holding the XMas Present (entity 894, any variant) and the XMas Tree (entity 960, variant 10), by the existing leftovers rules (what was last seen there; a gone present stops counting). Sent in `left.icons` as additive groups; old app and old save data must still work.
- **Acceptance:** `tools/check.sh all` passes with a check for both; `Render` still of a map with each, alone and among other leftovers. CHANGELOG, `docs/leftovers.md`, `docs/thor-queue.md`.

### T183 Book icon while item descriptions are on `needs evidence`
- The game now draws a book (`hudpickups.anm2` `Idle` frame 17, crop 16,32) beside the hard mode icon when item descriptions are on; the toggle is holding L Shift or L3 for 1 second, with a popup. Sean wants it in the app's passive icons next to the hard mode icon, shown when on.
- **Unknown:** whether a mod can read the setting. **Probe (builder, with T181):** on the testing data page's passives line, show what `Options` exposes for item descriptions (the metatable's property names containing "desc" or "info", and likely names such as `ItemDescriptions`, `EnableItemDescriptions`, `ShowItemDescriptions`), with their values. Read-only, `pcall`ed, temporary with that page.
- **Sean on the Thor:** read that line with descriptions on and off; and check whether the game's ON/OFF popup still shows while Schoolbag hides the HUD.
- **Probe is in (Dec 26, mod 0.7.24, not uploaded):** `passives.descProbe`, on the `/watch` passives line. Sean's reading (Dec 26, two photos, descriptions on and off): `EnableItemDescriptions`, `ItemDescriptions` and `ShowItemDescriptions` are all nil both times, and no other desc or info name showed up, so `Options` doesn't expose the setting. Not for 0.8.0; the popup question is still unanswered. The probe was removed in T185 (mod 0.8.0).

### T184 Mod: the item descriptions ON/OFF banner is lost with the HUD hidden `needs decision` (after 0.8.0)
- Holding L3 or Left Shift for 1 second toggles item descriptions; the game's ON/OFF banner is part of its HUD, so it doesn't show while Schoolbag hides it (Sean on the Thor, Dec 26). Sean chose to ship 0.8.0 with it listed as a known issue in the README.
- **Options for later:** A, show the game's HUD from the hold until the banner is gone (real ON/OFF; needs a Thor probe that the mod can detect the L3 hold). B, the mod's own "Item descriptions toggled" banner (can't say ON or OFF, T183).

### T185 Mod 0.8.0: remove the item descriptions and Ascent probes, and `pauseGap` `built` (Sean, Dec 26; builder, Sonnet medium; mod, tests, docs)
- **Remove:** `fast.descProbe` / `passives.descProbe` (T183) and `fast.ascentProbe` / `floor.ascentProbe` (T101), each with its `/watch` line, protocol row, test cases and stubs, and any use in `tools/mock_server.py` or `tests/schema.py`.
- **Also remove (Sean, Dec 26, added during the ticket):** `pauseGap` (T89): the state field, `signals.gap()`, its `/watch` mention, protocol row, `tests/check_net.lua` cases and `tests/schema.py` check. `pauseMenu` and `pauseScreen` are unchanged.
- **Keep:** `floor.ascent` (the app's Ascent brightness) and every check of it, `/watch` itself, the app's live view, `perf`, `problems`.
- **Version:** mod 0.8.0 (`main.lua`, `metadata.xml`). CHANGELOG: a `### Mod 0.8.0` block above `### Mod 0.7.24` under `## 0.8.0`, and "Needs the Schoolbag mod 0.8.0"; follow CLAUDE.md "Release notes" (the block needs a player-facing bullet for the Workshop change note; nothing a player sees changes, so keep it honest and short, or show that the checks and `tools/workshop_vdf.py` don't need one). Don't change CLAUDE.md's uploaded-version line: nothing is uploaded here.
- **Docs:** T129's text (only the live view is left), T183's note, and `docs/state.md`'s lines about the probe (keep it under 40 lines).
- **Acceptance:** `tools/check.sh all` passes with nothing skipped; `grep -rniE "descProbe|ascentProbe|pauseGap|signals\.gap" mod app tests tools docs/protocol.md` finds nothing. Commit and push to `main`; no Workshop upload, no test build.

### T186 Next goal clear of the bottom-left doodle `built` (builder, Sonnet medium; app, app/dev, docs, art repo)
Sean's pick, Dec 26. Mock-ups: `../schoolbag-art/tools/mockups/3dsplus/next-goal-margin-2026-12-26/` (`A2 options.png`, `Four boss goals.png`; `scripts/TabNotes.diff` run with `-Dmode=3` is a throwaway reference only: its third-line wrap at rest and its shortening of pairs are NOT wanted).
The hanged-man doodle's ink ends at x 324; today the block starts at 252, over it. All numbers are screen pixels in `core/TabNotes.java`.
- **Left edge 348** (was 252) for the "Next goal" label, the single mark, every group of marks (including the 2 x 2 grid) and the special lines ("All marks complete", "Marks left" and so on). A single goal's text starts at 438; pairs and triples keep their spacing after their marks; the grid's text at 438.
- **Unlock icons:** slots at x 726 and 834 with two, 834 with one. Tap areas follow. Title room ends at 702 (two) or 810 (one), line 2's too.
- **Titles with three or more bosses** say "???" for Blue Baby and "Lamb" for The Lamb. One or two bosses keep the full names. Sizes as today (large if it fits, else small).
- **A single unlock whose "Unlocks: <name>" is too wide even at the small size:** at rest line 2 is just "Unlocks:" and the icon becomes tappable; tapped, line 2 is the name alone; tapping it again or elsewhere goes back; no fade. Never a third line at rest. Two unlocks behave as today.
- **A tapped name too wide even alone** (a few in de, es, fr, ru; with one or two unlocks): wrap at a space onto a third line, only while tapped, clear of the time line.
- **Acceptance:** `tools/check.sh app` passes. A check covers, on the real bundle: every goal title (every missing subset of each multi-mark row) and every unlock name in all eight languages stays inside its room in the state it is shown in; the omitted single unlock's tap and untap; pairs keep full names. `Render` stills (`heartsOnTop` true) matching the mock-ups: two unlocks (rest, tapped), long single name (rest, tapped), four, three and two bosses, all marks complete, a tapped foreign name that wraps. CHANGELOG bullet(s) under `## 0.8.0`, App. `docs/thor-queue.md` line. Stills committed to the mock-up folder's `out/built/` in the art repo and pushed. Commit and push to `main`; no test build, no release.

## 0.8.1

### T187 Draw in colour: paint scrap, hue and shade popup, blocky lines `done` (builder, Sonnet medium; app, app/dev, docs)
Sean's pick, Dec 26. **Match the mock-ups:** `../schoolbag-art/tools/mockups/3dsplus/draw-colour-2026-12-26/out/9A-Y/` (three screens). Their geometry is in `scripts/ay.py`, which builds on `scripts/nine.py`, `scripts/pick.py` and `scripts/ten.py` (throwaway references for sizes and shapes only). All numbers are screen points (1240 x 1080). Code: `core/Ink.java`, `core/Hud.java`, `core/Painter.java`, `CanvasPainter.java`, `app/dev/DesktopPainter.java`, `app/dev/InkCheck.java`, `app/dev/Render.java`.

**Lines**
- Fine is 18 wide and Bold 30 (the widths the approved mock-ups draw; their 12/24 labels were wrong). No pale edge on any line, in a run or out.
- Blocky, hard-edged pixels on a 6 point grid (a block is filled when at least about half covered; no anti-aliasing, no added wobble). Strokes tied to the map (T154) keep their blocks fixed to the drawing and scale with the rooms, so they don't crawl when the view moves.
- Shade stays 56 wide grey with its grain, whatever the colour, and still never covers a line. The eraser, two-finger undo and layer rules are unchanged.

**Colour**
- Each Fine or Bold stroke keeps the colour it was drawn in, including through undo, replay and map moves. Any of the popup's colours must work (more than 255 distinct values over a session, so don't use a small palette that can overflow).
- One colour choice for all pages, in memory only: black (`INK_1`) at app start. No change to protocol or saved files.

**The paint scrap** (only while draw mode is on: run pages and the waiting page, pencil or eraser)
- A paper scrap at about x 1074 to 1234, y 316 to 522, with six blots in two columns: black `372B2D`, red `C4262E` / blue `2B5CB8`, green `2F8636` / white `F5F0EA`, any-colour (rainbow). Drawn in code (our own shapes), colours named in `Style`.
- Each cell of the scrap is one tap target. A tap picks the colour and, if the eraser was the tool, goes back to the pencil (last mode).
- **No selection marker** on the scrap: no circle, underline, dot or size change. Only the pencil icon shows the colour.
- The lit pencil icon is tinted with the chosen colour (black keeps today's icon); the dark (eraser in use) icon and the mode pips keep their original colours.

**The popup** (opened by the rainbow blot)
- Tapping the rainbow blot picks the last custom colour (starts `E06A1E`) and opens the popup, left of the scrap at about x 640 to 1056, y 250 to 590: a 15 x 12 square of 20 point cells (saturation left to right, brightness top to bottom), a strip of 12 hues at its right, and a bar showing the colour. Pale outlines mark the picked cell and hue.
- Tap or drag in the square or strip updates the colour live. It closes on a tap on the rainbow blot or anywhere outside the popup; that touch does not draw (another swatch still picks its colour).
- It draws over strokes and the map. It also closes when the page or tab changes, the game pauses, a run starts or ends, or draw mode goes off.

**Pause and passive icons**
- While paused the scrap and popup are hidden (the Gamekid has that place); drawing still works in the last colour.
- While the scrap shows, the passive icons lay out above it (between their usual top and the scrap) and those that don't fit are hidden, never overlapping it or the pocket items. With two pocket items there may be no room, and then none show.
- Check the Jacob & Esau and co-op layouts for anything else under the scrap or popup, and report it rather than inventing a new place.

**Acceptance**
- `tools/check.sh app` passes. `InkCheck` covers: widths, no edge, block alignment, a stroke keeping its colour after the choice changes, undo and map-view replay keeping colours, more than 255 custom colours, popup open, drag, close and no stroke from the closing tap, hidden while paused.
- `Render` gets arguments for the colour and the open popup. Stills with `heartsOnTop` true: the three mock-up screens, the waiting page, paused, two pocket items, eraser in use. Compare them with the mock-ups and save them in the mock-up folder's `out/built/` in the art repo.
- `versionName` 0.8.1; CHANGELOG `## 0.8.1` with App bullets per CLAUDE.md "Release notes" (no release date invented, no mod change); README's drawing text if it is now wrong; `docs/thor-queue.md` line (tap sizes of the blots and popup cells, line look, drawing speed).
- Do **not** commit or push, in either repo; leave the changes in the working trees.

### T188 Paint scrap and popup on the Wii U scrap paper `done` (builder, Sonnet medium; app, app/dev, tools/artbundle, art repo)
Sean's pick, Dec 26: option C. T187 draws both papers in code (`Palette.torn`); replace them with sprites. **Match** `../schoolbag-art/tools/mockups/3dsplus/paint-scrap-art-2026-12-26/out/`: `C.png` (scrap) and `lift-1.png` (popup open; Sean picked the dim).

**Art**
- The finished sprites are `paint_scrap_C.png` and `paint_popup_C.png` in that folder (native pixels, shadow included). Add them to the art bundle through a `tools/artbundle/cut_*.py` step, as regions drawn at 4x, nearest neighbour. No art in this repo.

**Geometry** (screen points, 1240 x 1080)
- Scrap sprite top-left (1052, 294).
- Blot centres: columns x 1110 and 1182, rows y 342, 408, 474. Blot shapes and size unchanged. Tap targets follow the new centres with no gaps between cells.
- Popup sprite (124 x 100 native) top-left (553, 232). The square, hue strip, colour bar, their outlines and touch areas all move 50 left and 9 down, leaving about 29 points of clear paper on every side.
- While the popup is open, a black veil (alpha 130 of 255) dims the whole screen behind it, strokes and icons included. Only the popup and the paint scrap stay undimmed. It goes away with the popup.
- Passive icons lay out above the new scrap top, never overlapping it.
- The popup's "tap outside closes" area and the scrap's "no stroke, no swipe" area match the new papers.

**Unchanged:** colours, behaviour, when either one shows or hides.

**Acceptance**
- `tools/check.sh app` passes, with `InkCheck` updated for the new cell and paper positions.
- `Render` stills with `heartsOnTop` true: scrap, popup open, waiting page, two pocket items. Compare with the mock-ups and save them in the mock-up folder's `out/built/` in the art repo.
- `versionName` stays 0.8.1 (not released); no new CHANGELOG bullet unless the existing 0.8.1 text becomes wrong.
- Do **not** commit or push, in either repo; leave the changes in the working trees.

### T189 Mod 0.8.1: Lucky Penny banner while the HUD is hidden `done` (builder, Sonnet medium; mod, tests, docs)

GitHub issue #3 (MrTevan), Sean Dec 27: with the HUD hidden, picking up a Lucky Penny (pickup 5.20.5) shows no banner. The game shows the same "Luck Up" banner as the Luck Up pill. Part of 0.8.1.

**Now** (`mod/schoolbag/main.lua`): banners are redrawn for items, cards, pills, trinkets and floors (`showBanner`, `watchPockets`, the `MC_USE_PILL` callback). Nothing watches coins.

**Change**
- When a player actually collects a Lucky Penny, show the banner exactly as the Luck Up pill does today (same name source and call, `reminderStepAside` included).
- `MC_PRE_PICKUP_COLLISION` can fire for a touch that collects nothing, and again on later frames: confirm the collection and show one banner per penny.
- Not for familiars (Bumbo, Bum Friend give no luck), not for other coins, not for other luck sources.
- Keep within the main chunk's local limit (new code inside a function).

**Acceptance**
- A Lua test in `tests/` covers: a collected Lucky Penny shows one banner; a repeated or failed collision, a familiar and a plain penny show none; HUD showing draws none of ours.
- `tools/check.sh mod` passes.
- Mod version 0.8.1 (`main.lua`, `metadata.xml`); CHANGELOG `## 0.8.1` gets a `### Mod 0.8.1` block with a `#### Fixed` bullet, and its "Needs the Schoolbag mod" line matches the repo's convention.
- `docs/thor-queue.md`: one line to pick up a Lucky Penny with HUD hiding on and compare with HUD hiding off.
- Do **not** commit, push or upload.

### T190 Mod 0.8.1: smelted trinkets missing from My Stuff! `built` (builder, Sonnet medium; mod, tests, docs)
**Report (Sean, Dec 27, on the Thor):** smelted Lazy Worm and Petrified Poop show in the game's My Stuff list but not on the app's Items page.

**Cause:** `run.smelted` in `mod/schoolbag/main.lua` calls `p:HasTrinket(id, true)`. The second argument is `IgnoreModifiers`: per IsaacDocs, true counts only trinkets actually held, so smelted ones never match. `tests/stub_isaac.lua` ignores the argument, so `check_passives.lua` passed.

**Change**
- Detect smelted trinkets with the modifiers counted. Check the choice between `HasTrinket(id)` and `GetTrinketMultiplier(id)` against IsaacDocs: nothing the player doesn't have may show (Mom's Box, golden trinkets, trinket effects lent by items).
- Make the stub honour `IgnoreModifiers` as the real game does, so the current code fails the test before the fix.
- Also confirm that nothing else drops them on the way: the scan slices, the `fast.smelted` cache, the app's `TabItems`.

**Acceptance**
- `check_passives.lua` fails on the old call and passes on the new one; `tools/check.sh mod` passes.
- CHANGELOG `## 0.8.1`, `### Mod 0.8.1`: a `#### Fixed` bullet.
- `docs/thor-queue.md`: smelt Lazy Worm and Petrified Poop, both show on My Stuff!; nothing extra shows with Mom's Box.
- Do **not** commit, push or upload.

### T191 Mod 0.8.2: smelted trinkets in the game's order `built` (builder, Sonnet medium; mod, tests, docs)
**Report (Sean, Dec 27, Thor, mod 0.8.1, a continued run):** smelted trinkets show on My Stuff! but in the wrong order: game has Lazy Worm then Petrified Poop (smelted before the update), the app the reverse.

**Cause:** `run.smelted`'s order isn't in `saveRun`/`loadRun`, so a continue rebuilds it with a full scan in id order. Also, two held trinkets smelted at once (Smelter) are found in scan-slice (id) order, not slot order.

**Change**
- Save the smelted order with the run and restore it on continue only for the same seed (as bags are). Old saves without it still load.
- Trinkets that leave the held slots by being smelted are added at once, in slot order, not when their slice comes round.
- Trinkets smelted before the save held an order can't be recovered: don't guess.

**Acceptance**
- `check_passives.lua` (or another test in `tests/`): smelt 121 then 1 at different times, save, continue: order stays 121, 1. Two held trinkets smelted together keep slot order. Both fail on the current code.
- `tools/check.sh mod` passes.

**Added (Sean, Dec 27):** the held, unsmelted NO! trinket also showed among the smelted ones on 0.8.1.
- A trinket only held is not listed, even if the game reported it before its slot did (test fails without the fix).
- A smelted copy plus a held copy stays listed (`GetTrinketMultiplier` above what the slots and Mom's Box explain).

**Also**
- Mod version 0.8.2; CHANGELOG: a `### Mod 0.8.2` `#### Fixed` bullet above `### Mod 0.8.1` (0.8.1 is already uploaded), "Needs the Schoolbag mod" line per convention.
- `docs/thor-queue.md`: new run, smelt two trinkets one at a time (higher-numbered first), quit and continue; order matches the game's.
- Do **not** commit, push or upload.

### T192 Mod 0.8.3: fortunes on the top screen while the HUD is hidden `built` (builder, Sonnet medium; mod, tools/artbundle, art repo, tests, docs)
**Report (Sean, Dec 27, on the Thor):** the fortune machine's fortunes never show while Schoolbag hides the game's HUD. The game draws them with its HUD, and the mod has nothing in its place. Lost the same way: Fortune Cookie, Rules Card, "You feel blessed!".

**Decided (Sean, Dec 27):** the mod draws the game's own fortune paper, exactly as the game does (mock-up A, exempt from more mock-ups). Not by showing the game's HUD, not even briefly. Mods can't read which line the game picked, so the mod picks at random from the same list. Picture and numbers: `schoolbag-art` `tools/mockups/3dsplus/fortunes-top-screen-2026-12-27/` (`out/A *.png`, README, `scripts/draw.py`).

**Words** (`tools/artbundle/build_bundle.py`, then `schoolbag-art/art/strings/*.json`)
- Bundle the string table's `Fortune_General` (64), `Fortune_Rules` (8) and `Fortune_Seeds` (69) categories, and the key `YOU_FEEL_BLESSED`. The three categories share the key names (`Entry_1`...), so store them as `FORTUNE_GENERAL_1`, `FORTUNE_RULES_1`, `FORTUNE_SEEDS_1`... `Fortune_Seeds` is empty in French: use the English. `|` in a string is a line break; keep it.
- Only `art/strings/` may change in the art repo. If a full bundle run changes anything else, take only the strings.
- The app sends every string in the file with `POST /strings`, so no Java change is expected. Confirm it.
- An older app doesn't send them: then no fortune is drawn. "You feel blessed!" falls back to that English text.

**Telling when** (from a decompile of the game, version not stated, so each has a fallback)
- **Fortune machine** (slot 6.3): in the "Prize" animation it rolls its drop RNG once; low means a fortune, and nothing else happens. Any prize rolls at least twice more, plays `SOUND_SLOTSPAWN` and spawns a pickup, or explodes. So keep each machine's `GetDropRNG():GetSeed()` from the last update. When it changes while "Prize" plays and the machine is still there, it's a fortune if the new seed is exactly one `RNG:Next()` from the old one. The RNG's shift index isn't readable: try 0 to 80 with a scratch `RNG()` and remember the one that matched. If none matches, it's still a fortune if `SOUND_SLOTSPAWN` isn't playing and no pickup appeared that update.
- With one step, new seed x 2.3283061589829401e-10 is the roll: under 0.02 is a line from `FORTUNE_SEEDS`, otherwise `FORTUNE_GENERAL`. In the fallback always `FORTUNE_GENERAL`.
- **Fortune Cookie** (item 557, `MC_USE_ITEM`): a fortune, or one pickup, never both or neither. A fortune if the use spawned no pickup. `FORTUNE_GENERAL`.
- **Rules Card** (card 44, `MC_USE_CARD`): always, `FORTUNE_RULES`. The card's name banner stays as it is; the paper goes over it.
- **"You feel blessed!"**: `Level:GetAngelRoomChance()` goes up (by 0.1 or more; allow for rounding) between two updates in the same room, in a sacrifice room or a room with a confessional (slot 6.17). Entering a room or floor sets the baseline and shows nothing.
- Pick with `math.random` or a scratch RNG. Never advance the game's own RNGs (the machine's, the item's, the seeds').
- A new fortune replaces one still showing. Only drawn while the HUD is hidden, like the other banners. Move the offline reminder aside (`reminderStepAside`).

**Drawing** (measured from Sean's Thor video, in game points)
- `gfx/ui/ui_fortunepaper.anm2`, loaded from the player's game as the banner art is (ship nothing). Animation `Text`, `Text2` or `Text3` for 1, 2 or 3 lines (60, 81, 105 frames at 30 a second, the game's update rate). Position: middle of the screen, y 64. Its own see-through tint (200 of 255) comes with the file; don't add another.
- Words in `font/upheaval.fnt` at scale 1, ink `INK`, each line centred on the middle of the screen. The first line's `DrawString` y is the paper's y less 16, then 21 lower for each line. A line wider than 270 points in that font is broken at the space that leaves the halves most even, so it takes the next paper size up; never more than 3 lines, and a line with no space stays as it is.
- The words fly with the paper, as in the game: follow the .anm2's null, including its interpolated frames. Scale about the paper's anchor.
- Hidden by the pause menu as the other banners are (`hiddenByPause`).
- **Sound:** the game may or may not still play the paper's swish with its HUD hidden (unknown). The frame after the `SlideIn` event (frame 2) and `SlideOut` (6 frames before the end: 55, 76, 100), play `SOUND_PAPER_IN` (17) or `SOUND_PAPER_OUT` (18) only if it isn't already playing, and only while we're drawing.
- If the sprite or font can't be loaded, show plain text as the other banners do.

**Limits:** all new code in a function of its own or its own file (main chunk locals). Look for machines only when the room has them, and allocate nothing per update in rooms without one.

**Acceptance**
- A new `tests/check_fortunes.lua` covers: a machine fortune, a special seed (roll under 0.02), each kind of prize and an explosion (no paper), the fallback when no shift index matches, a cookie with and without a drop, the Rules Card, "You feel blessed!" in both rooms, no paper on entering a room or for a chance change elsewhere, nothing drawn with the HUD showing, no words from an older app, right animation, y and line positions for 1, 2 and 3 lines, one swish at most, and that the game's RNGs aren't advanced. The tests fail without the change.
- `tools/check.sh all` passes. Say how many locals are left.
- `art/strings/*.json`: only additions; all eight files have the 141 fortunes and `YOU_FEEL_BLESSED`.
- Mod version 0.8.3 (`main.lua`, `metadata.xml`). CHANGELOG `## 0.8.1`: a `### Mod 0.8.3` block above `### Mod 0.8.2` with one `#### Fixed` bullet, and the "Needs the Schoolbag mod" line.
- `docs/protocol.md`: the new strings. `ROADMAP.md`: the fortunes half of its "Fortunes and the Boss Rush wave count" line goes. README only if it lists this as a known problem.
- `docs/thor-queue.md`: replace the fortune teller line with: a fortune shows and looks like the game's (compare with Game HUD on, 1 to 3 lines); a prize shows none; Fortune Cookie; Rules Card with its name banner; "You feel blessed!" from a sacrifice room and a confessional; the swish plays once.
- Do **not** commit, push or upload, in either repo.

### T193 Mod 0.8.4: the fortune paper less see-through `built` (builder, Sonnet medium; mod, tools, tests, docs)
**Sean (Dec 27, after T192 on the Thor):** the paper looks good but is a little too see-through. It is drawn at the game's own 200 of 255. He picked **1**, 230 of 255 (mock-up: `schoolbag-art` `tools/mockups/3dsplus/fortunes-top-screen-2026-12-27/out/Paper how solid.png`, `solid 1 *.png`, `scripts/solid.py`).

**Change**
- The see-through amount is the root `AlphaTint` in the game's `ui_fortunepaper.anm2`. Ship an animation file of our own, `gfx/ui/schoolbag_fortune.anm2`, that points at the game's sheet (`Effect_024.2_FortunePaper.png`, from the player's copy) with root `AlphaTint` 230, written by a new `tools/make_fortune_anm2.py` in the way of `tools/make_paper_anm2.py`. Same three animations, frames, crops, pivots and in-between frames as the game's; no PNG.
- Don't get there with a `Color` alpha above 1 or by drawing twice (the shadow would double).
- If our file can't be loaded, use the game's `ui_fortunepaper.anm2` as now, then the plain text.
- Words, position, timing and sound stay as they are.

**Acceptance**
- `tests/check_fortunes.lua`: our file is the one drawn, the game's is the fallback, and every frame of all three animations matches the game's except the tint. The game's file isn't in this repo, so put the expected numbers in the test, not the file.
- `tools/check.sh mod` passes; `python3 tests/check_workshop.py` passes with the new file.
- A still of the 2-line paper at 230 matches `solid 1 Planetarium.png`.
- Mod version 0.8.4 (`main.lua`, `metadata.xml`, the test that names it). CHANGELOG `## 0.8.1`: a `### Mod 0.8.4` block above `### Mod 0.8.3` with one `#### Changed` bullet, and the "Needs the Schoolbag mod" line.
- README's list of tools gets the new script. `docs/thor-queue.md`: the T192 fortune line also asks whether the paper is solid enough now (mod 0.8.4).
- Do **not** commit, push or upload.

## 0.8.2: the freeze when a run starts (Sean, Dec 27 2026)

**What happened.** Sean's video (Dec 27, 8:30 pm): after *Continue*, the Map is up by about 5 s, then the game shows about five frames in a minute (6 to 16 s each), runs normally for about 6 s, and freezes again. Over three minutes in all.

**Cause (found in the code and reproduced against the mod with a pretend slow reader; not yet proven on the Thor).** On its first in-run state the app sends the game's words with `POST /strings` (about 106 KB, 2,814 strings). The mod reads them in one go on the game's thread with the game's `json.decode`, which is slow. The app waits 5 s for the answer; past that it gives up and, since T172 (`Language.due`), sends everything again on the next state, though the mod did get the words. The mod reads every one of those in full, even when the app has hung up. A 4 s read froze the game once; a 5.5 s read never recovered. Public in app 0.8.0 and 0.8.1.

**Order:** T194 (mod) first. It must end the loop on its own, because the Workshop reaches players still on app 0.8.0 and 0.8.1. Then T195 (app), then one verifier for both (protocol, persistence). Nothing is pushed, uploaded or released without Sean's say-so.

### T194 Mod 0.8.5: nothing at a run's start may hold the game up `built` (Dec 27), pushed, mod 0.8.5 uploaded (builder, Sonnet medium; then verifier with T195: protocol, persistence; mod, tests, docs)

**1. The words (`POST /strings`)**
- Answer `200` as soon as the whole body has arrived and looks like an object (first and last non-blank characters are `{` and `}`; otherwise `400` as now), **before** reading it. The answer's text is `ok`; no app reads the count.
- Read it afterwards, a slice per render frame from the render callback: at most 100 entries, stopping early once a slice passes 2 ms (look at the clock every 20 entries), so at least 20 a frame. Reading goes on while the game is paused, and carries on in the next run if this one ends first.
- Read it with a reader of our own that finds the quotes with plain `string.find`, never the game's `json.decode`. It must take every escape `Json.quote` in the app writes, plus the rest of JSON's (`\/`, `\b`, `\f`, `\uXXXX` with surrogate pairs), and any white space between parts. A value that isn't a string is skipped. Something it can't read stops it, keeps what it has so far, and is listed once under `problems`; it must never loop for ever or raise.
- While a read is under way `/state`'s `strings` must **never be 0** (app 0.8.0 and 0.8.1 send again when it is).
- New words arriving while others are being read replace the ones waiting. Words already read stay and are overwritten by key, as now.
- **`wordsId` (additive, `protocol` stays 1).** The app may send `POST /strings?id=<id>` (letters, digits and `-`, at most 40; anything else is ignored). The state's `wordsId` is the id of the words held or being read, left out when there is none. A body without an id clears it. A body whose id is already held or being read is answered `200` and not read again. The id of fully read words survives a mod reload as the words do (a global); words cut short by a reload or a bad body leave no id. Older mods drop the query before matching the path, so they still take the request (checked at 0.8.4).

**2. Requests the app gave up on**
- When a connection is found closed by the other side before its request is answered, drop the request without handling it (any path). Today `serve()` still handles it. No client half-closes.

**3. The mod's own save data**
- Reading it: one `mod:LoadData()` and one parse for a run start (today a continue parses it three times: `loadRun`, `collection.remembered`, `collection.remember`). Read it fresh at **every** run start: the game keeps one per save slot, and the player can change slots between runs.
- Parse it with our own reader (general JSON: nested objects and arrays, numbers, `true`, `false`, `null`). If ours can't, try the game's `json.decode` before giving up. Never lose a player's save: a save written by mod 0.8.4 must load to exactly the same thing, and it is only overwritten where it is today.
- Write it with our own encoder (`fast.encode`; it is defined later in the file, `SchoolbagFast` reaches it) in place of `json.encode`. What is loaded back must equal what the old writer gave: bags (`false` entries in the list), leftovers, forms, smelted, found, empty tables.

**4. The game's log and the save search**
- `collection.load` reads all of `log.txt` at every run start. Remember, for this game launch, how far it has read (up to the last full line) and the slot it found, and read only what's new; if the file is shorter than that, start again. Search for `Loading PersistentGameData` with plain `find` instead of matching every line. The last such line still wins.
- `collection.listOnce` starts a Windows command with `io.popen`. When a listing ran and led to no save, remember it in the mod's save data (by the same slot key as `found`, with the mod's version and the date from `os.time`), and don't list again for that key for 7 days unless the mod's version changes. `saveRun` overwrites all the mod's data, so it must carry this along as it does `found`. The order the places are tried in stays the same. `/watch` says when the listing was skipped for this.

**5. Timings, so the next one is easy to find** (additive `timings` in the state, for `/watch`; left out until there is something to say)
- `start`: ms for the last run start: restoring the run, opening the server, scanning items, reading the log, finding and reading the save, and the total.
- `words`: entries read, total ms, worst slice in ms, slices.
- `freeze`: the longest gap between two render callbacks in the same run since the game was launched, in ms, how much of it was spent in the mod's own callbacks, the run clock when it happened, and how many gaps passed 500 ms. `perf.clock` changes from `os.clock` to `socket.gettime` when the server starts: never measure across that change.
- One `/watch` line for the lot, also in its copied report. These must not make the state go out more often than it does.

**Rules**
- New code goes in a function of its own or a new file beside `boss_art.lua`, loaded the same way (the main chunk is near Lua's local limit; `check.sh mod` fails under 10 left). The vendored Enhanced Boss Bars copy stays untouched.
- Nothing the player sees changes: same banners, words, fortunes, saves.

**Acceptance** (new `tests/check_words.lua`, listed wherever the others are; extend the existing tests)
- The four files `schoolbag-art/art/strings/{en,de,ru,ja}.json`, when the art folder is there, and a made-up body with every escape read the same as the stub's decoder. A cut short body, a body of junk and an empty object end cleanly.
- `json.decode` is never called with a words body. The `200` comes before any entry is read. `strings` is never 0 between the `200` and the end. No slice reads over 100 entries.
- **The loop:** a client that follows app 0.8.1's rule (send when `strings` is 0 or no `200` has come within 5 s) against a mod whose `json.decode` takes a pretend 12 s: one send, no long frame. Show that the same test fails on mod 0.8.4's code.
- `wordsId`: absent at first, set by an id, the same id not read twice, cleared by a body without one, kept over a reload, dropped for a bad body.
- A client that hangs up before its answer: neither `/strings`, `/state` nor `/restart` is handled.
- A continue: one `LoadData`, one parse. Saves written by the old writer and by the new one load to the same run, and a slot change between runs reads the other slot's.
- The log: a second run start reads only the new part, a half-written last line is read next time, a shorter file is read from the start, a slot change later in the log wins.
- The listing: not repeated within 7 days, repeated after them and after a version change, kept through `saveRun`.
- `tools/check.sh mod` passes. `tests/schema.py` knows the new fields.
- Mod version 0.8.5 (`main.lua`, `metadata.xml`, the test that names it). CHANGELOG: a new `## 0.8.2` above `## 0.8.1` with "Needs the Schoolbag mod 0.8.5 (Workshop)." and a `### Mod 0.8.5` block. `docs/protocol.md`: `POST /strings`, `strings`, `wordsId`, `timings`.
- Do **not** commit, push or upload.

### T195 App 0.8.2: send the words once `built` (Dec 27), released in 0.8.2 (after T194; builder, Sonnet medium; then verifier with T194; app, app/dev, docs)

**1. Send only what's missing**
- The words' id is `<language>-<8 hex>`, the CRC32 of the keys and texts in key order, so it is the same every time for the same words. Send `POST /strings?id=<id>`.
- A state with `wordsId`: send only when it differs from the id the mod should have. So an app that Android closed and reopened, or an activity made again, sends nothing the mod already has.
- A state without `wordsId` (a mod before 0.8.5, or one with no words): send when `strings` is 0, or when these words haven't been sent since the app opened, as now. **And** when a send got no answer in time but a later state's `strings` has gone from 0 to more, take it as arrived.

**2. Never pile up**
- One send at a time, never a second while one is waiting for its answer.
- After a send that failed or got no answer, wait before the next: 10 s, then 30 s, then 60 s. After the fourth failure send nothing more for this run. A new run (a state out of a run, or `loading`), a new `session` or other words start the count again.
- Send from a thread of its own at `THREAD_PRIORITY_BACKGROUND`, so the poller goes on saying hello and reading states (today it is stuck for the length of the send, which is why the game's HUD flashed back in the video). Read timeout 20 s. `Poller.finish()` drops a send under way, and nothing may touch a finished poller afterwards.

**3. Prepare once**
- Make the body and its id once per language and keep them; don't read `items.json` for it. Today every attempt reads and parses both files again.

**Where:** the decisions go in a plain Java class in `core/` that takes the state and the time and says whether to send, so a check can drive it without Android; `Poller` only does what it says. `Language.app()` and `mod()` keep their meaning.

**Acceptance**
- A new `app/dev/` check, listed in `tools/check.sh`: first connection; the id matches (nothing sent, also from a fresh app); the id differs; a language change; an old mod with 0 words, and with some; no answer, then `strings` above 0 (taken as arrived); no answer and still 0 (10, 30, 60 s, then nothing); the count starting again on a new run, session and language; never two at once; the id the same whatever order the words are read in. `LanguageCheck` still passes, changed only where a rule moved.
- `Poller`, `MainActivity` and `HudView` can't be compiled here with the usual tools. If Maven Central is reachable, compile them against an Android 13 (API 33) jar kept outside the repo, and say whether it worked. Otherwise say plainly that they were not compiled.
- `tools/check.sh app` passes. No art or layout change.
- `versionName` 0.8.2. CHANGELOG `## 0.8.2`: an `### App` block above the mod's.
- `docs/protocol.md`: when the app sends. `docs/thor-queue.md`, under *Start and continue a run*, in place of the Dec 27 stall line: with mod 0.8.5, continue a run five times, two of them right after launching the game, and copy `/watch`'s timings line; with app 0.8.2 too, the game's HUD doesn't flash back at a run's start; item banners have their words, also after closing and reopening Schoolbag mid-run.
- Do **not** commit, push, or publish.

### T196 Mod 0.8.6: the eternal heart's white half `built` (Dec 28; builder, Sonnet medium; mod, tools, tests, docs)

**Evidence** (Sean's Thor video, Dec 28; mod 0.8.5; Eve, red 2/4, eternal 1; issue #3). The game's HUD fills the right half of the second (empty) container white. With the HUD hidden, Schoolbag shows no white and a dark half-heart outline sticking out past that container's right edge. `/watch` shows `eternal 1`, so the data is right and only the drawing is wrong.

**Cause.** In the game's `ui_hearts.anm2`, `WhiteHeartHalf` is the frame at XCrop 48, YCrop 0, 16 x 16, pivot 8, 8, with the white on its **left** half (the art is in `/home/claude/schoolbag-art/extraction/gfx/ui/`). `drawHeart` in `main.lua` sets `FlipX` and also passes an 8 px clamp to `Render`. The clamp evidently cuts in the picture's own space, or otherwise not as assumed, so the dark half is what gets drawn. The engine's flip plus clamp behaviour can't be checked here, so don't rely on either.

**Fix.** Add our own anm2 (as `tools/make_bars_anm2.py` does, with its own generator) that points at the game's `gfx/ui/ui_hearts.png` and holds two animations made of the white half only (XCrop 48, Width 8, Height 16): one that lands it on the heart's right half, mirrored in the anm2 itself (negative XScale), and one that lands it on the left half, unmirrored (for Esau's mirrored hearts). Draw it with no `FlipX` and no clamp. A normal heart gets the right half, a flipped one the left, as now. No game art in this repo.

**Acceptance**
- `tests/check_hearts.lua` and `tests/check_twins.lua` check the new animation, the side, the draw position, `FlipX` false and no clamp. Update whatever else names `WhiteHeartHalf` (such as the boss-bar layout bounds) so the space the white half covers is still accounted for.
- An off-device still, made from the real art with the anm2's own crop, pivot and scale, shows white exactly on the right half (and the left for Esau) of an empty and a full red heart and a bone heart, inside the heart's outline. Keep it out of this repo; save it in `schoolbag-art` under `tools/mockups/3dsplus/eternal-heart-2026-12-28/`.
- `tools/check.sh mod` passes.
- Mod version 0.8.6 (`main.lua`, `metadata.xml`, the test that names it). CHANGELOG: a new `## 0.8.3` above `## 0.8.2`, "Needs the Schoolbag mod 0.8.6 (Workshop).", a `### Mod 0.8.6` block with one Fixed bullet. The app and its `versionName` don't change.
- `docs/thor-queue.md`: replace the Issue #3 eternal heart line with a check for mod 0.8.6 (HUD hidden, white on the right half of the last red heart, nothing sticking out; also with that heart full).
- Do **not** commit, push or upload.

### T197 Mod 0.8.7: eternal heart with no red or bone containers `built` (Dec 28; soul hearts only passed on the Thor Dec 29; builder, Sonnet medium; mod, tests, docs)

**Evidence** (Sean on the Thor, Dec 28, mod 0.8.5): with only soul hearts and one eternal heart, the game's HUD shows the eternal half on the **right side of the first soul heart**. Schoolbag draws nothing. `heartRow` in `main.lua` only marks an entry in `redSlots`, so with none the eternal heart is dropped. 0.8.6 (T196) changed only the drawing, not this.

**Fix.** With an eternal heart, no red or bone container, and a heart in the row: mark the **first** heart in the row. With containers, as now (the last one). The Keeper rule stays. Shields are not hearts and are never marked. A black heart in first place is treated like a soul heart (assumed, not seen in the game). The mark must survive the gold and rotten passes. Also check whether the app's `Hearts.java` has the same rule for older mods; report it, don't change the app.

**Acceptance**
- `tests/check_hearts.lua`: soul only, black only, several soul hearts (only the first), shields with no hearts (none marked), with containers unchanged, Keeper unchanged. Esau (`check_twins.lua`) if cheap: the flipped side.
- Anything that treats eternal entries specially (such as the draining-heart pulse) still behaves.
- `tools/check.sh mod` passes. Mod version 0.8.7 (`main.lua`, `metadata.xml`, the test that names it). CHANGELOG: a `### Mod 0.8.7` block above `### Mod 0.8.6` under `## 0.8.3`, one Fixed bullet; the "Needs the Schoolbag mod" line says 0.8.7.
- `docs/thor-queue.md`: add the soul-hearts-only case (mod 0.8.7) to the eternal heart line.
- Do **not** commit, push or upload.

### T198 Mod 0.8.7 + app 0.8.3: Lucky Penny banner like an item `built` (Dec 28; builder, Sonnet medium; mod, app build, art bundle, tests, docs)

Sean, Dec 28: picking up a Lucky Penny must look like an item pickup: title "Lucky Penny", line under it "Luck up". This replaces T189's "same banner as the Luck Up pill", which was wrong. The game's `stringtable.sta` has `LUCKY_PENNY_NAME` and `LUCKY_PENNY_DESCRIPTION` in category `Default` (checked), separate from the pill's `LUCK_UP_NAME`. Exactly specified, so no mock-ups.

**Change**
- Mod (`main.lua`, the T189 block): `showBanner` with the words for those two keys, drawn as an item's banner (title plus line; the banner-lines setting applies to the line as for items). When the words haven't arrived (no app, or an older app), show English "Lucky Penny" and "Luck up", never nothing. Collection detection stays as it is.
- Bundle: `tools/artbundle/build_bundle.py` `write_strings` includes those two keys in every language. Add them to `art/strings/*.json` in `/home/claude/schoolbag-art` (fetch main first; change only these keys, from `extraction/stringtable.sta`). Languages the mod gets English for today (Korean, Japanese, Chinese banners) stay as they are.
- Check that an app with the new words really does send them to a mod that already holds the old set (T195 sends only what's missing), and that old app + new mod and new app + old mod both behave. Report what you found.
- App: `versionName` 0.8.3. CHANGELOG: under `## 0.8.3`, add `### App` (other languages now get the penny's words) and a Fixed bullet in `### Mod 0.8.7`.
- `docs/thor-queue.md`: replace the T189 Lucky Penny check with: HUD hiding on, compare with HUD hiding off.

**Acceptance**
- `tests/check_banners.lua`: with words sent, title and line are the game's; without, the English pair; the pill's banner unchanged; T189's one-banner cases still pass.
- `tools/check.sh all` passes (say so if the Android build couldn't run here).
- Do **not** commit, push or upload, in either repo.

## 0.8.3: mod performance (Sean, Dec 28 2026)

From the Dec 28 audit (project doc "Audit - performance, app and mod"). The mod runs on Isaac's thread: the aim is fewer game calls and, above all, a smaller **worst frame**. Order T199 to T202, then one verifier for T200 to T202. **Nothing the player or the app sees may change** (same state contents, banners, bars, map), no protocol change, `vendor/ebb/` stays byte for byte. Prototypes and measuring scripts, for ideas only (not finished code): `/home/claude/schoolbag-art/tools/mockups/3dsplus/perf-audit-2026-12-28/`. Do **not** commit, push or upload. An existing check that fails marks a shortcut to avoid, not a check to loosen, except where a ticket says so.

**Thor baseline, mod 0.8.7** (Sean, Dec 28, live readings; Eve, co-op off, app on UDP). Averages / worst, ms:

| | quiet room | boss fight | paused |
|---|---|---|---|
| one state (answers in 5 s) | 3.07 / 7.66 (66) | 2.76-2.88 / 4.92-6.57 (66) | 3.3 / 5.09 (64) |
| render callback | 2.7 / 12.51 | 2.97-3.24 / 8.9-16.17 | 2.74 / 9.55 |
| draw | 0.63 / 1.03 | 0.98-1.27 / 1.89-14.28 | 0.59 / 0.93 |
| update | 0.94 / 3.85 | 0.86-0.9 / 3.66-4.63 | 0 / 0 |
| boss bars | 0.06 / 0.17 | 0.44-0.75 / 1.19-13.63 (13.63 as the bar first appears) | 0.02 / 0.05 |

States (about 0.7 ms a frame) and drawing (0.6) leave about 1.4 ms of every render frame unexplained, paused too. The socket calls are the suspect (Wine), not proven.

### T199 A performance check that loads the boss bars `built` (Dec 28), pushed (builder, Sonnet medium; tests)
`tests/perf_probe.lua` never loads Enhanced Boss Bars, so the biggest cost in a fight is invisible. New `tests/check_perf.lua` (picked up by `check.sh mod`'s glob), starting from the art repo's `scripts/timeline.lua`.
- Scenes: quiet (40 entities), busy fight (300, no boss), boss fight (200, two bosses), big room (448 squares, 30 rooms), paused, shop (30 pickups), Jacob & Esau. A settled second of the game's loop each (60 renders, 30 updates, the app saying hello over UDP).
- Counts per scene: game-API and mod function calls per second, and in the worst single frame. Counts only, no times. Repeat runs must give the same numbers.
- It **fails** if Enhanced Boss Bars didn't load, or if any count is over its ceiling. Ceilings are today's measured numbers plus 10%, in one table at the top, each with the measured number beside it. `lua5.3 tests/check_perf.lua print` prints the table.
- Uses its own port or waits its turn so it can't clash with the other checks; finishes in under 60 s.
- `tools/check.sh mod` passes. No mod code, version or CHANGELOG change.

### T200 Mod 0.8.8: give the boss bars only enemies `built` (Dec 28), pushed, verified (builder, Sonnet medium; mod, tests, docs)
With the HUD hidden, `ebb.onRender` walks `Isaac.GetRoomEntities()` once per game frame (`vendor/ebb/main.lua`, `updateRoomEntities`): every tear, shot and effect, boss or no boss.
- In `bossBars.draw` (`main.lua`), keep a list of the room's NPCs and have `Isaac.GetRoomEntities` return it for the length of the `pcall(ebb.onRender, ebb)` only, restored on every path (as the global `HPBars` is swapped now). If it can't be swapped, behave as today.
- The list: added to by `MC_POST_NPC_INIT`; rebuilt from the real room list on a new room, when `Isaac.CountBosses()` or `Isaac.CountEnemies()` changes, and at least every 30 game frames (the net for morphs and anything missed). Every entity already in `ebb.currentBosses` is always included.
- With no NPC listed and no current boss, don't call `ebb.onRender`.
- A boss that appears mid-room (spawned, split off, morphed) must get its bar no later than today; segmented bosses and T151's layout and dead-segment counting unchanged.
- Code inside the `bossBars` function (the main chunk is near Lua's local limit).
- Acceptance: `check_ebb`, `check_boss_layout` and the rest of `check.sh mod` pass; new cases for a boss spawned mid-room with shots flying, a morph into a boss with no count change, and an ebb error restoring `Isaac.GetRoomEntities`. Lower the `check_perf` ceilings to the new numbers. Mod 0.8.8 (`main.lua`, `metadata.xml`, the test that names it). CHANGELOG: `### Mod 0.8.8` above `### Mod 0.8.7` under `## 0.8.3`, one bullet in player words; the "Needs the Schoolbag mod" line says 0.8.8.

### T201 Mod 0.8.8: less work when nothing changed `built` (Dec 28), pushed, verified (after T200; builder, Sonnet medium; mod, tests)
1. **Paused.** In `net.serveUdp`, don't build the state when the game's frame count, `signals.pauseScreen()`, `signals.pauseMenu()`, the map-button frame and `SchoolbagHudHidden` are all as at the last build, unless `net.pushNow` or the heartbeat is due. A change made in the pause menu (HUD Offset, gamma, language) reaches the app within the heartbeat.
2. **Map.** `fast.mapSignature` includes the clock, so the map is rebuilt every second. Replace that with a once-a-second checksum of what `mapInfo` reads. First list in your report every input `mapInfo` reads (leftovers marks included); each must be in the signature, bump `mapEpoch`, or be in the checksum. Keep a full rebuild at least every 10 s as a net. A change shows no later than today.
3. **Crawlspace look.** `hasLadder` reads the whole grid in one update each second. The first look in a room stays whole and immediate; later ones read 1/30 of the grid per update. A found stair shows at once, a vanished one after a full pass. Here the `check_leftovers` expectation "no grid scan between looks" **is** to be rewritten: no later update reads more than its share, and every square is read once a second.
4. **Repeat hello.** Set `net.pushNow` only when the app is new or its address, port or `keep` changed. The heartbeat covers the rest.
5. **Pocket closures.** `pocketCounts` makes a closure per slot per update; pass the method and arguments to `try` if it takes them. Leave `run.watchForms` alone (timing of its banner; not worth it).
- Acceptance: a case for each (1 to 4) that fails without the change; `tools/check.sh mod` passes; `check_perf` ceilings lowered; same CHANGELOG bullet covers it (no second one).

### T202 Mod 0.8.8: build the state in slices `built` (Dec 28), pushed, verified (after T201; builder, Sonnet medium; mod, tests)
Today every sixth frame builds and encodes the whole state.
1. **Slices.** Build and encode parts on the five frames before (floor, options and the other small tables; map; room, passives, chances; players), keep them as raw encoded text (`fast.raw`), and join on the sixth, players latest. Slice only when an app is on UDP and the sixth frame is going to build (T201's rule).
   - The joined text equals an unsliced build when nothing changed in between.
   - Never mix old and new: stamp the parts with the run, floor, room and `mapEpoch`; if any differs at the join, or `net.pushNow`, or a part is missing, build that in full. Drop parts on leaving a run.
   - The HTTP path and tests calling `SchoolbagBuildState()` build in full as now.
2. **Sockets.** While an app is on UDP, no HTTP client is open and no push is wanted, call `server:accept()` and `udp:receivefrom()` only every sixth frame. With a client open, every frame as now.
3. **Time the sockets.** Note the time spent in `accept` and `receivefrom` as its own section (average per render frame and worst), add it to the live readings' "frame work" line as `sockets` (an additive field beside the others), so the Thor says what they cost.
- Acceptance: cases for a room change and a floor change between slice and join (no old part sent), a forced push, the joined text equal to a full build, and a new HTTP client served within 6 frames. `tools/check.sh mod` passes, `check_net` and `check_words` included; `check_perf` ceilings lowered. `docs/protocol.md` only if a documented timing changes. `docs/thor-queue.md`: a mod 0.8.8 block: note the live readings' "speed", "frame work" and "boss bars" lines (quiet, busy fight, boss fight, paused) to compare with 0.8.7; boss bars appear at once, also for segmented and mid-fight bosses; the map, crawlspace mark, pickups and health keep up.

## 0.8.8: two bugs before the upload (Sean, Dec 28 2026)

### T203 Mod 0.8.8: no Settings icon during the big chest cutscene `built` (builder, Sonnet medium; mod, tests, docs)
Sean: after beating Isaac, jumping into the chest, the paused-only Settings icon appeared in Schoolbag while the cutscene played, before The Chest loaded.
- Likely cause (from the code, confirm it): `signals.tick` calls a pause the game's own only for a trapdoor/beam (`signals.leaving`), a fresh floor or a boss intro. The chest's cutscene pauses the game first and the new floor comes after, so `pauseScreen()` says pause menu. Check the REPENTOGON branch too (`IsPauseMenuOpen` should already be right).
- Fix in the mod's pause rule so a pause the game starts on taking an end-of-floor big chest (pickup variant 340; check whether the trophy, 370, ends in a cutscene or results pause and treat it the same) is never `pauseScreen`. The mark must expire: a pause menu opened later, or after a touch that started no cutscene, still shows the icon. It must also hold for the whole cutscene and any load after it, however long.
- Also check Mega Satan's chest and other cutscene endings take the same path; say in the report which you could not cover. `POST /restart` uses `pauseScreen`, so it must stay refused during the cutscene.
- Acceptance: test cases that fail without the change (chest taken then a long pause: no `pauseScreen`; a real pause after the window, and on the next floor: `pauseScreen`). `tools/check.sh mod` passes, `check_perf` ceilings not raised.

### T204 Mod 0.8.8: Mysterious Paper must not flicker in My Stuff! `built` (builder, Sonnet medium; mod, tests, docs; app only if the cause is there, and stop and report first)
Sean: while holding Mysterious Paper (trinket 21) it shows on My Stuff! and flashes on and off about every second; this blocks scrolling back through the item list, which keeps being pulled to it.
- Root cause first, not proven. Mysterious Paper switches at random between the effects of The Polaroid (327), The Negative (328), A Missing Page (trinket 48) and Missing Poster (trinket 23). Suspects: `run.smelted` lists a held trinket as smelted because `GetTrinket(slot)` or `HasTrinket` changes moment to moment; or `scanItems` / transformations see Polaroid or Negative come and go. Find why it shows at all and why it toggles, and why the app's scroll jumps.
- Wanted: the held trinket shows where held trinkets normally show, steadily; nothing is added to or removed from My Stuff! by its switching; the list stays where the player scrolled. A really smelted Mysterious Paper is listed once and stays; real smelted trinkets and real Polaroid/Negative pickups behave as today. A run already in progress or saved with the wrong entry drops it.
- Report what is assumed about the real game (it can't be run here) and, if it matters, make the fix hold under each plausible behaviour.
- Acceptance: a test with a pretend trinket that switches as above, failing without the change. `tools/check.sh mod` passes.

For both: version stays mod 0.8.8 (not uploaded; do **not** upload). CHANGELOG: `#### Fixed` bullets in the `### Mod 0.8.8` block under `## 0.8.3`, in player words. Add a line for each to the 0.8.8 block of `docs/thor-queue.md`. Commit and push to `main`.

## 0.8.9 (Sean, Dec 28 2026)

### T205 Mod 0.8.9: boss bars wait until the boss intro is over `built` (builder, Sonnet medium; mod, tests, docs)
Sean, from a video on mod 0.8.8 (Larry Jr.): the boss bars appeared as soon as he opened the door and showed over the "VS" screen. They must not show until the intro cutscene is over, whether it plays out or is skipped.
- `bossBars.draw` has no intro rule (only `pauseScreen` mentions `IsRenderingBossIntro`), so probably older than 0.8.8. Confirm.
- Nothing of the bars (EBB and classic) draws from entering a room with a boss through the door transition and intro. Without REPENTOGON the intro is only seen as a pause the game started; with it, `RoomTransition.IsRenderingBossIntro` answers. Check the render order of `signals.tick` against the draw, so no single frame slips through before the pause begins.
- They show as soon as play starts. A boss room with no intro (re-entered, mid-room spawn, boss rush and the like) still shows them with no noticeable delay. The pause menu keeps showing them, as today.
- **Keep the loading hidden:** on the Thor the first draw cost 89.77 ms (boss bars, 0.8.8), today under the intro. Don't let that move into the start of play: do EBB's entity read and sprite loads (and whatever first-draw cost can be paid without anything visible) while the intro is up. Report what you could and couldn't pay early.
- `vendor/ebb/` stays byte for byte. New code inside existing functions (main chunk local limit).
- Acceptance: tests that fail without the change (intro played, intro skipped, no bars drawn before the pause starts; pause menu mid-fight still draws; no-intro boss room draws). `tools/check.sh mod` passes (`check_boss_layout` takes about 9 minutes: run it in the background with a long limit), `check_perf` ceilings not raised.
- Mod version 0.8.9 (`main.lua`, `metadata.xml`, the test that names it). CHANGELOG: `### Mod 0.8.9` above `### Mod 0.8.8`, one `#### Fixed` bullet in player words; the "Needs the Schoolbag mod" line says 0.8.9. A line in `docs/thor-queue.md`. Commit and push to `main`; do **not** upload.

### T206 Mod 0.8.9: the Settings icon only for a real pause, in every transition `built` (builder, Sonnet medium; mod, tests, docs)
Sean, Dec 28: going into the Member Card shop (the gold card; down from a shop and into its own room) shows the paused-only Settings icon until the room loads, and again going back out. Then: "Check all the other times this might happen, too."
- The rule is `signals` in `mod/schoolbag/main.lua` (`tick`, `gameEvent`, `pauseScreen`; T89, T203): without REPENTOGON any pause of 45 render frames counts as the pause menu unless a listed cause started it. Confirm why the card shop's way in and out slips past (`signals.leaving`, `transitionInfo`, the grid stairs) before changing it.
- Then list every other time the game pauses or freezes long enough, and say for each whether it is covered. Start from: trapdoors, beams, crawlspaces and their exits, the black market, shop stairs; teleports (cards, items, pills, cursed room, devil/angel doors, mirror, mineshaft, Ascent doors); Glowing Hourglass, R Key, Genesis, Death Certificate, Forget Me Now, We Need to Go Deeper; Mom, Mega Satan, Dogma, Beast, Delirium and Mother transitions and cutscenes; boss, ambush and Greed waves; death, run start and continue; in-game popups and cutscenes. Add any you find in the code or the game's API docs.
- Prefer a general rule over more special cases (for example: a pause during which the room changes is the game's, since the pause menu can't change rooms; check the case where that only becomes known after 45 frames, when the icon is already up). A real pause must still show the icon, including right after entering a room, and `POST /restart` stays refused during any game pause. REPENTOGON's branch: check it is right there too.
- If something can't be told apart without the device, say so and don't guess; put it in `docs/thor-queue.md`.
- Acceptance: tests that fail without the change for the card shop in and out and for each other case fixed; a real pause still gives `pauseScreen`. `tools/check.sh mod` passes (`check_boss_layout` takes about 9 minutes: background, long limit), `check_perf` ceilings not raised.
- Version stays mod 0.8.9 (pushed, **not uploaded**; do not upload). CHANGELOG `#### Fixed` bullet in `### Mod 0.8.9`, player words. Add to the 0.8.9 block of `docs/thor-queue.md`; update the `pauseScreen` row in `docs/protocol.md` if the rule changes. Commit and push to `main`.

## 0.9.0 (Sean, Dec 28 2026)

Picks were made from mock-ups in `schoolbag-art` `tools/mockups/3dsplus/` (folders end `-2026-12-28`). Each ticket: `tools/check.sh app` passes, look at a `Render` still (hearts left out), CHANGELOG bullet under `## 0.9.0` in player words. Version (Sean, Dec 28): app 0.8.3 is not released on its own; it ships inside 0.9.0. The first of these raises `versionName` to 0.9.0 (`versionCode` with it) and, in `CHANGELOG.md`, moves the `### App` Lucky Penny bullet out of `## 0.8.3` into `## 0.9.0`, leaving `## 0.8.3` as the mod's releases only, its "Needs" line unchanged. No release without his word.

### T207 App: pocket actives in the pocket spot, row under `built` (two held passed on the Thor Dec 29; builder, Sonnet high; app, dev checks, docs)
The pocket active sat above the trinkets (T160) and nothing showed whether it or a pill or card was in use. Final design (Sean, Dec 28; mock-ups `pocket-mirror-2026-12-28/`, stills `t207-pocket-actives-2026-12-28/`):
- Order: `docs/spec-hud-gaps.md` item 4: `core/Pockets.list(player)` walks pocket slots 0 to 3, using the `pockets[]` entry with that `slot`, else the next active from `actives[]` slots 2 then 3. App only. The T160 spot is gone. The order still needs a Thor check.
- **Only with a pocket active or the Dice Bag die** does anything below apply. Without either, everything is as before: position (right 1218, top 22), title, the tilted second pill or card and where the passive icons start.
- The first entry is large in the top-right corner: the bar's right edge (the item's, with no bar) at x 1228, top y 18.
- A pocket active's charge bar is on its **right**, 8 px away, as tall as the item; its soft shadow ends at the edge. The main active's bar doesn't change. 710, 715 and the die have no bar.
- Sizes: 45, 706, 722, 712 at 7x; 705, 711, 710 at 8x; 713, 715 at 9x. Any other pocket active: the largest whole zoom from 9x to 6x that stays 10 px clear of the parchment's outline (6x if none does). The listed ones may lap the parchment.
- A large pill, card, rune, soul stone or Cracked Key: today's size, drawn art right 1228 and top 18, its title moving with it.
- The row: 24 px under the large thing's own solid height (soft shadow not counted), 4x, 14 px apart, right edge 1228, next in line leftmost. An active waiting there keeps a small bar on its right.
- No title for an active in the large spot. Passive icons start below the row. The switch animation covers any mix.
- Checks: `app/dev/PocketsCheck.java` (order for each mix, sizes, corners, row, passive top) and `SwapCheck` (switches with a pocket active).
- Thor (`docs/thor-queue.md`): as Tainted Magdalene with a pill, both screens match; press Drop, they still match.

### T208 App: a stat change takes over the time line `built` (passed on the Thor Dec 29, design still open; builder, Sonnet medium; app, docs)
- When damage, speed, tears, range, shot speed or luck changes, the time line under the sheet shows icon + signed change (`+1.00`) for about 2.5 s with a short fade, then the time returns. Stat icons are the Notes tab's (`stat_*` regions); changes are already tracked in `core/Chances.java` (`track`, `ui.changes`).
- One change: 4x, centred on the sheet, clock font. Several: side by side (icon gap 3×zoom, between stats 14×zoom); if the line is wider than 700 px drop to 3x. More than three: three, then the rest.
- Up in the clock's ink `#463A38`, down `#8E2A22`. Nothing near the sheet's edges. Mock-up: `stat-time-line-2026-12-28/` (B).
- No notice on a new run, character switch or continue. Jacob & Esau: Jacob's changes only (Esau's stay on Notes). Deal and planetarium chances stay on Notes.
- In Greed, or when the Map's info line has the place, keep the info line and show no notice unless the spot is free (check the Greed still; say what you did).
- The long-press area (`TIME_AREA`) keeps working.
- Acceptance: stills for one up, one down, three at once; a check that the three-change line stays inside 700 px.

### T209 App: colour picker on the parchment `built` (builder, Sonnet medium; app, dev checks, docs)
Replaces the `paint_popup` scrap (`core/Palette.java`, `core/Ink.java`, T187/T188). The paint scrap with its blots stays.
- The rainbow blot fades out what's on the main parchment and fades the picker in on it (about 150 ms each); closing reverses it.
- Look: `colour-picker-doodle-2026-12-28/out/doodle-pencil.png`, script `scripts/pickers2.py`. Screen px: square 300,288 to 840,762 (18×16 cells), hue strip 888,288 to 960,762 (12 steps), colour bar 348,810 to 816,870. Each is filled to a hand-wobbled outline in pencil `#806C5E` (6 px blocks, two passes, 30 px overshoot). Markers: a square on the field (30×30) and a rectangle on the strip (84×34), 4 px black outside 6 px pale. Keep it clear of the active item and its bar. No random change between frames.
- Choosing: the hue strip keeps it open; lifting from the square or tapping the colour bar picks and closes; a tap outside or the rainbow blot again closes without drawing a mark.
- Acceptance: the existing popup touch checks updated to the new boxes; stills closed, open, and open with an active item held.

### T210 App: Rainbow Baby, crayons and the new picker page `built` (builder, Sonnet medium; app, dev checks, docs)

Sean's picks, Dec 28, after T209. Mock-ups: `../schoolbag-art/tools/mockups/3dsplus/draw-icon-2026-12-28/`; **match `out/up-A.png` and `up-A-tallest.png`** (`scripts/up.py`, which builds on `layouts.py` and `tips.py`), lines `out/lines-thin.png` (Thin 8) and `lines-second.png` (18), tip `tips-round-2.png` number 3, edges `edges.png` A.

- **The blot scrap goes** (`paint_scrap`, its blots and hit boxes), everywhere it shows. In its place, in draw mode, **Rainbow Baby** (collectible 174) at 4x, centred on 1160,450. It opens and closes the picker. With the game paused it replaces the Gamekid while draw mode is on; the Gamekid returns when draw mode goes off. Passive icons keep clear of it.
- **Picker page** (screen px): hue strip across, 384,186 to 856,246 (12 steps); square 300,306 to 838,780 (18x16 cells); current colour bar upright, 868,306 to 940,780; five crayon presets (black, red, blue, green, white) centred on x 340, 480, 620, 760, 900, y 858. Time line unchanged. Markers: 30x30 on the square, 34x72 upright on the hue strip.
- **Choosing:** a crayon picks and closes; lifting from the square or tapping the colour bar picks and closes; the hue strip keeps it open; a tap outside or on the Baby closes without drawing. Fades as T209.
- **Edges:** no diagonal tails on the outlines, and colour never shows outside the pencil line.
- **Crayon shape:** the lit draw icon and the presets use the tip-3 "Rounded" shape (`tips.py`, drawn in code from the pencil art's body; it reaches past the 16x16 cell), only the tip in the chosen colour, black included. With the eraser selected the pencil keeps the same shape, dimmed like today's unlit one.
- **Lines:** Fine 8 (4 px blocks), Bold 18 (6 px blocks), Shade unchanged. Undo, replay and map-tied strokes keep each stroke's own block size. Chosen colour still starts black at app start and is kept after that.
- **Acceptance:** dev checks updated to the new boxes, widths and hit targets; stills (hearts left out) of draw mode closed, open, open with the tallest active, paused in draw mode, the waiting page, and a few lines of each weight; `tools/check.sh app` passes; CHANGELOG under `## 0.9.0` in player words (fold T209's bullet into it); thor-queue lines.

- T211 README redesign `done` (full text: docs/tickets-0.4-archive.md)

### T212 App: draw icon stays the plain pencil until a colour is picked `built` (passed on the Thor Dec 29; builder, Sonnet medium; app, dev checks, docs)
Sean, Dec 28, playtest of 0.9.0 test.200: the draw icon should be uncoloured by default, as before T210, even though drawing starts black. Only picking a colour in the picker (black included) changes it.
- Until a pick: the draw icon is the original art, as before T209 (`draw_pencil3ds`; with the eraser selected `draw_pencil3ds_dark`, or the dimmed lit one without that art). No crayon shape, no coloured tip.
- After a pick (a crayon preset, lifting from the square, tapping the colour bar, or the hue strip if it changes the chosen colour): the T210 crayon in that colour, black included. Dim crayon with the eraser, as now.
- Opening and closing the picker without choosing leaves it as it was. Picking is what counts, not the colour's value (a black pick must show the crayon).
- "Picked" lasts exactly as long as the chosen colour does (today: black again at app start). Picker presets and marks don't change.
- `core/Hud.drawEraseIcons`, `core/Ink`, `core/Palette`. `Render`'s `color=` counts as a pick.
- Acceptance: a dev check for unpicked, picked black, picked red, and picker closed without a choice; stills (hearts left out) of unpicked and picked black; `tools/check.sh app` passes; CHANGELOG under `## 0.9.0` in player words (adjust T210's crayon bullet so it stays true); a `docs/thor-queue.md` line. Don't commit or push.

### T213 App: stat notification shows the new total, two at a time, with the game's timing `built` (passed on the Thor Dec 29, design still open; builder, Sonnet medium; app, dev checks, docs)
Sean, Dec 28, after T208 on test.200: changes must last longer and be easier to notice. Picked mock-up C, two at most: `../schoolbag-art/tools/mockups/3dsplus/stat-notice-2026-12-28/` (`out/stat-notice-C-two.png`, `out/stat-notice-flow.gif`; patch `scripts/mockup.diff`, `totals()` with `-Dmock=C`). Match its sizes and places; write it cleanly, don't paste the patch.
- Each entry: stat icon, new total (`%.2f`, white), signed change (green `3FD435` up, red `FF3B30` down), clock font, black `101010` one-font-pixel outline (tint 0 means "no tint"), icons outlined too. Colours go in `Style`.
- At most two at once; more wait their turn (today three). Notice text is never larger than the time line's 4x (Sean, Dec 28). Zooms: one entry 4x total, 3x change; two entries 4x total, 2x change, gap 6x zoom; shrink a step while wider than 790 px (3x totals use 2x change). Nothing touches the parchment's edges, including two two-digit totals (range).
- Timing: 4 s solid, then 0.8 s fade. A newer change restarts it, as now.
- Entry: one or two changes sit 8 px high for 180 ms, then drop (no larger zoom). No other motion.
- Exit: after the fade, the time fades in over about 0.3 s. Where there is no time (Greed), nothing extra.
- Total is the current value even if the same stat changed again while waiting. Unchanged from T208: which stats, Jacob only, no notice on new run/switch/continue, Map info line, long-press area.
- Acceptance: dev check for width with two wide entries, two-at-a-time queue and timing; stills (hearts left out) of one up, one down, two, two range-sized, and three (queued); `Render` can show an aged notice; `tools/check.sh app` passes; CHANGELOG under `## 0.9.0` in player words (adjust T208's bullet); `docs/thor-queue.md` lines. Don't commit or push.

## Stat change log, for 1.0 (Sean, Dec 29 2026; designed, not started: wait for his go)
Tapping the stats on the Notes tab opens a running log of the run's stat changes and what caused each. Mock-ups: `../schoolbag-art/tools/mockups/3dsplus/stat-log-2026-12-29/` (README has every pick; numbers and the run in them are made up).
Decided: the page is the plain list with the row of six stats above it, `out/round2/B Stat row on the list.png`; tapping a stat in the row opens its receipt, `out/05 Receipt.png`. Jacob and Esau: one brother at a time, `out/round2/C ... list.png` and `C ... stat.png`. A change with no known cause reads "No idea". It ships in 1.0, not 0.9.0. Six stats only (speed, tears, damage, range, shot speed, luck); **never the devil, angel or planetarium chances.** The marks, the change shown beside them (T135) and the time-line notice (T208, T213) stay as they are.

- T214 Design: what the mod records for the stat log `done` (spec: `docs/stat-log.md`; full text: docs/tickets-0.4-archive.md)

### T215 Mod: record and send the stat log `built` (mod 0.9.1; not run in the game) (builder, Sonnet medium; mod, tests, docs), then the verifier (protocol and save data)
- **Spec:** `docs/stat-log.md` (T214). Read it; its defaults in section 7 are Sean's picks (Jan 1) and win over this ticket where they differ.
- Build T214's spec. Acceptance: its stub tests, `tools/check.sh mod`, the perf check no worse in a quiet room, old and new app and mod in every pair, CHANGELOG, `docs/thor-queue.md`. Don't commit or push.

- T216 App: the stat log and a single stat's receipt `built` (waits for the Thor; full text: docs/tickets-0.4-archive.md)

### T217 App: pick up to five stats for the left column, a Stats page, Settings re-spaced `built` (builder, Sonnet medium; app, art bundle, dev checks, docs)
Sean, Jan 1 2027: optional stats back in the lower left, each On or Off, at most 5. Every look below is picked and mocked.
Mock-ups: `../schoolbag-art/tools/mockups/3dsplus/stats-return-2027-01-01/` (README). `scripts/MockStats_page.java` holds the drawing that made the pictures (`draw`, `page`, `even`, `way`). It is a prototype: write clean code, no system properties, and where it differs from this ticket, the ticket wins. Targets: `out/A-limit.png` (column), `out/stats-grid.png` left panel B1 (Stats page), `out/stats-way-a.png` (both Settings pages).
Older, removed version for reference only: T124 in the archive (on-list in preferences, sub-page handling, change amounts).

**Art first (push `schoolbag-art` before any app change):**
- The game's Found HUD font, LuaMini Outlined: a `tools/artbundle/cut_luamini.py` like `cut_clockfont.py`, source `schoolbag-art/extraction/font/luaminioutlined.fnt` and `_0.png`, giving `sheets/luamini.png`, `data/luamini.fnt`, region `luamini`; hooked into `build_bundle.py`.
- The menu-lettering word `mw_stats`: `'stats': (BIG, 'STATS', 5)` in `cut_menuwords.py` `WORDS`; re-run it on `schoolbag-art/art` (ui source `schoolbag-art/extraction/gfx/ui`). No other region's pixels may change.

**Left column** (all run tabs, wherever trinkets are drawn; regardless of Game HUD):
- Nine stats in this order: speed, tears, damage, range, shot speed, luck (`stats`, two decimals, `Locale.ROOT`), devil, angel, planetarium (`chances`, **one** decimal and `%`). Missing value: `-`. Icons `stat_speed` `stat_tears` `stat_damage` `stat_range` `stat_shotspeed` `stat_luck` `stat_devil` `stat_angel` `stat-planet`. Duality (498): devil and angel are one row with `stat_duality`, as `Chances` does, shown if either is on.
- Default: none on; the player turns them on (Sean, Jan 1). At most 5 on. All off: nothing drawn.
- As the game's Found HUD: LuaMini font, white at alpha 0.5; icon at alpha 0.5.
- Layout: see `MockStats.draw`. Room runs from under the last pickup row (560; Bethany 18 and Tainted Bethany 36: 637; Tainted ??? 25: 640, under the poop queue; take these from what `pickups()` draws) to the top of the highest trinket less 14 (none: less 10). Stack rests on the bottom. Zoom z = 4 if room >= rows x 48, else 3 if >= rows x 36, else 2; row pitch min(12z, room/rows). Icon at x 14, value at x 14+16z.
- Characters 18, 36 and 25 only: 5 rows with no trinket, 4 with one, 3 with two, keeping the first ones switched on in the order above. Nothing may overlap for any trinket or pair.
- Change amount beside the value (gap 2z), green `00FF00` up or red `FF0000` down, alpha 0.5, 2 s then 0.5 s fade. Nothing on the first read of a run, on a character change, or when a stat is switched on (no stale difference from while it was off). The Notes tab and the time-line notice stay unchanged.
- Jacob & Esau: speed, devil, angel, planetarium shared (one value). Tears, damage, range, shot speed, luck show Jacob's value above Esau's in the same row, same size and alpha, each with its own change. Pick sizes so 5 rows never overlap.

**Settings pages** (`SettingsPages`; see `MockStats.even` and the target):
- The rule above the R Key goes. New item `mw_stats` under Background opens the Stats page; its tap area must not overlap the choices or the R Key.
- Blocks between the title's ink (y 232) and the bottom (paused: above the Time line, 946; outside a run: the paper, 1012), with equal gaps above, between and below: [Game HUD name + On/Off], [Background name + three choices on one line], [Stats], [R Key when offered]. Names sit 16 px (paused with R Key) or 20 px above their choices.
- Paused with R Key: names, Stats and choices at 4x. Without the R Key (outside a run, or paused with a mod that can't restart): Game HUD, Background, Stats names and On/Off at 5x, the three background choices at 4x. Pointer and faded choices as today. Keep today's generous tap areas and the R Key hold behaviour.

**Stats page** (B1; header "Stats" as the mock): 3x3 grid, cell centre x 606 + (col-1)*240, top y 296 + row*184; icon 6x; name under it at +102 (`Menu.BIG`). On: solid, `INK_1`. Off: icon alpha 0.22, name `INK_3`. No check marks. Footer at y 862: "N of 5 on." and at five "5 of 5 on. Turn one off to add another." A tap on a cell flips it; a tap on an off stat at five does nothing. It is a sub-page of Settings: in a run and outside one, leave it the way other sub-pages are left (`Pages.parentOf`, `iconOf`, no Back button); the Settings icon returns to Settings, resuming or another tab leaves it. Names: Speed, Tears, Damage, Range, Shot speed, Luck, Devil, Angel, Planetarium.

**Saved** with the other settings (`HudView.settingsKey`, `MainActivity` load and save) as the list of keys that are on. Never saved, or saved empty: none. Unknown keys ignored; more than five: the first five.

**Acceptance:** a new `app/dev/StatsColumnCheck.java` listed in `tools/check.sh` (every trinket single and pair, each four-row character, five stats: inside the room, rows no tighter than the ink; the 5/4/3 limit; default, empty, unknown-key and over-five loading; toggling and the cap; change amounts; taps and leaving on Settings and Stats pages in and out of a run). `Render` can show the stats, the Stats page and a change. `tools/check.sh app` passes with the art. Stills (hearts left out) of the three targets' states plus twins and Duality, saved to the art repo folder under `out/built/`. CHANGELOG under `## 1.0.0` / App / Added and Changed in player words; `docs/thor-queue.md` lines. Don't commit or push the public repo.

**Out of scope:** the mod, the protocol, `Trinkets`.

### T218 Mod: Tainted Isaac "swapped next" probe `built` (pushed, mod 0.9.2 uploaded Jan 1; Thor test open) (Sean, Jan 1; builder, Sonnet medium; mod, tests, docs)
**Goal:** find out on the Thor whether the mod can track which of Tainted Isaac's (type 21) slots the next pickup replaces, by counting Drop presses. No API returns it. Before 1.0 (Sean). Nothing shown to players, no app change.

**Known:** the game marks one slot with a white square; Drop moves it; a pickup at capacity replaces the marked item (wiki). The slots are sent by `fast.slots` from `playerBook(i).order`. The Bag of Crafting already mirrors Drop with `Input.IsActionTriggered(ACTION_DROP, p.ControllerIndex)`.

**Unknown, which the probe must expose:** tap against hold; whether it wraps over filled slots or all `max` (8/12); pause and frozen-control frames; quit and continue; items removed other ways; and whether the game puts a new item in the replaced item's position (if so, our pickup-order list is wrong after a swap: check the code and report, don't fix).

**Build:** for type 21 only, keep two guesses (wrap over filled, wrap over max), the Drop press count and how long the last press was held. When an item leaves a full set, record which position left beside both guesses at that moment. Show it as one line on `/watch` (and so in Copy state), in player-independent plain text: guess slot and item name for each rule, presses, last hold in frames, last swap. Any protocol field is additive and documented as a temporary probe; the app must be unaffected. No persistence: a continue resets and the line says so. Errors go to `problems`, never to the game. Mind the `main.lua` local limit.

**Acceptance:** a stub test covers both wrap rules, a swap record, non-21 characters (nothing sent) and continue; `tools/check.sh mod` passes (allow about 10 minutes or more); `docs/thor-queue.md` gets the steps (Game HUD on in Schoolbag's Settings to see the real square; taps, a long hold, fewer than 8 items, a swap, two swaps in a row, Birthright, pause, quit and continue, a rerolled or removed item). Commit locally. Don't push or upload. Report whether the mod version needs raising for the upload.

### T219 App: PHD takes the Gamekid's or Necronomicon's place on the stats screens `built` (Sean, Jan 2; builder, Sonnet medium; app, dev checks, docs)
**Goal:** while a stats page is open, the icon that stands for it becomes the game's PHD (collectible 75), so the column shows where you are.

**Decided (Sean, Jan 2):** the game's own PHD sprite (already in the art bundle: no art change, no redraw), at **6x**, centred in the slot by its drawn pixels. Mock-ups: `schoolbag-art`, `tools/mockups/3dsplus/stats-icon-2027-01-02/` (`out/phd-sizes.png`, middle; `scripts/mock.diff` is a throwaway, not the implementation).

**Where (all three):**
- Settings > Stats outside a run: the Gamekid's slot (`Pages.icons`, `ui.settings` is `stats`).
- Settings > Stats paused in a run: the Gamekid above Map (`Hud.settingsIcon`, `ui.statsPage`), with its fade.
- The stat log from Notes, including a single stat's receipt and Jacob & Esau: the Necronomicon's slot (`Hud.rightColumn`, `ui.logOpen`).

**Behaviour unchanged:** tapping the PHD does what tapping that icon does there today (up to Settings, back to Settings, close the log). Same lit and dim levels, no size animation. The usual icon returns as soon as the page is left, by any route (tab change, Select, resuming, run start or end). The PHD item in My Stuff! is untouched.

**Acceptance:** a dev check (extend `StatsColumnCheck` and `StatLogCheck`) shows, for each of the three places, PHD drawn at 6x while open, the usual icon before and after, and the tap still leaving. `tools/check.sh app` passes with the art. `Render` stills of the three (hearts left out) looked at and saved to the same art-repo folder under `out/built/`. CHANGELOG under `## 1.0.0` / App / Changed; one line in `docs/thor-queue.md`.

**Out of scope:** the mod, the protocol, other icons.
