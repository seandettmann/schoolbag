# State (Dec 24 2026)
Overwritten each session (`/handoff`). Device tests: `thor-queue.md`.
## Versions
- App: 0.7.6 released Dec 24 (749257e). 0.7.7 is on `main` once pushed, not released.
- Mod: 0.7.16 on the Workshop (public). 0.7.17 built, not uploaded.
- 0.7.7 / 0.7.17: web pages can't reach the mod's server, the save report hides account and user names, long description words wrap. `tools/check.sh all` run with art; verifier passed; never on a device.

## Just changed (all Dec 24, released, none seen on the Thor)
- Workshop thumbnail (Sean picked I: backpack and charge bar, `draw_preview.py`) and a shorter description are on `main`; live with the 0.7.16 upload. Checked: `check_workshop.py` and Mod CI passed (76ad30c).
- T151 (mod): one boss bar per body, half width, two a row. The stack shifts sideways off the hearts (Sean: Shift). Still crossing, all 18+ containers: Gideon (up to 17.5 points), 24 heart entries with 12+ bosses (14+ at 480 wide). Status icons are ignored if they alone prevent a fit; 16 bosses with every status put icons 1 point off screen.
- T150 (app, art): the golden bomb icon is the 3DS bomb in gold, at the regular bomb's size and place (Sean's pick B). T152: the giga bomb keeps its look with finer steps (Sean's pick A; `tools/check.sh app` passed, never on a device).
- T148 (mod, protocol `mod.twinItemsOnTop`) draws Jacob & Esau's trinkets, pocket items and names on the top screen, faded as the game does, hearts 3 points from the bars; T149 (app) drops their rows from the bottom screen when that flag is there. Sources and picks: project doc "Requirements - Jacob & Esau".
- T145 (app): the Map draws the game's expanded-map rooms (zoom 7, was 14 on the small ones); marks clear of the outlines, in the game's order; no "+" (four a room at most, three in an L).
- T146 (mod, app, protocol `left.icons`): all 55 of the game's leftover icons, crawlspaces and portals included. Older mods fall back to the counts. A donation, restock or dressing-table machine alone puts no red badge on a special room.
- T144 (mod, app): beggars apart from machines; T146 gives each kind its own face.
- T143, T142 (app): the mirror world's icon is the last passive icon; the mirror room's icon waits until it has been entered. T147 (mod): the Void's big boss rooms go out as one cell, and `subtype` (the boss id) only for room types 1 and 11.
- Mod 0.7.16 also: devil and angel 0% where no deal can open. Corpse II and the Ascent are inferred.
## Verified
- T151 (9c71b43): `tools/check.sh mod` (25) and `check_workshop.py` passed, Mod CI green; stills viewed at 426.67 wide; never on a device. The check now takes about 3.5 minutes.
- T150 (ed68d8e): `tools/check.sh app` passed (34), App CI green; the still equals mock-up B pixel for pixel and the regular bomb is unchanged.
- T148, T149: `tools/check.sh all` passed (58) and `check_workshop.py` passed, App and Mod CI green (5d41934); app stills looked at, an older mod's screens pixel-identical. The mod's drawing is checked by position in `check_twins.lua` only, never seen.
- b5359e9 (T145 to T147): `tools/check.sh all` passed (57) with art, `check_workshop.py` passed, App and Mod CI green; stills looked at (art `map-marks-hud-research-2026-12-24/out/built`), the test floor matching Sean's pick.
- The 55 icon labels were checked against MinimapAPI's and REPENTOGON's tables, not in a running game.

## Open problems
- T148: the pickups' animation names ("HUD", "HUDSmall"), the order of two trinkets and the tiny ones' fading come from code and other mods; a picture that won't load is left out, the name still shows.
- **HUD gaps** (project doc "Reference - Isaac's default HUD, and what Schoolbag should change (Dec 24)", section 8), no tickets yet: pocket actives (nine Tainted characters) and the Bag of Crafting are sent but never drawn (needs mock-ups); The Forgotten's second heart row; Tainted Magdalene's fading hearts; keyholes, red rooms and other map looks; actives that change picture.
- Fortunes and the Boss Rush wave count may be lost while the game's HUD is hidden: Thor check queued.
- On the Items tab the curse or goal name can cover the scroll-down arrow (Sean told, no ticket).
- T125: the first run after a game launch gets no early fade; closing the game on the death screen leaves that run showing until the next one.
- SpotCheck's 10 ms timing limit fails now and then off CI, then passes on reruns.
- T123 self-pausing: seemed fixed after a full restart, but the loaded mod version wasn't confirmed.

## Next
- 0.8.0 (Sean, Dec 24, not started): draw and erase updates, Tainted character HUD parity. Then 1.0. `ROADMAP.md` has both.
- README and `ROADMAP.md` rewritten (Dec 24). The README's pictures are assets of the latest release, drawn by the `readme.yml` workflow; `/release` and `/modupload` now include the docs pass.
- Sean: update the app and re-tick the mod, then the tests in `thor-queue.md` (the "needs a new test build" ones work on 0.7.6).
- Sean: T141's launch-fade tests (0.7.6 is enough). T129 removes the live-readings page after his tests.
- 1.0 audit (Dec 21): nine changes proposed, waiting on Sean's decisions; no tickets yet. See the project doc `claude/Audit - 1.0 recommendations (Dec 21).md`.
- `main.lua`: leave as is until after 1.0 (Sean, Dec 22). `tools/check.sh mod` watches the room for locals.
