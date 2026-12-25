# State (Dec 24 2026)
Overwritten each session (`/handoff`). Device tests: `thor-queue.md`.
## Versions
- App: 0.7.7 released Dec 24 (3f6cf50). Main is 0.8.0, not released, no test build made.
- Mod: 0.7.18 uploaded to the Workshop Dec 24, late (public, 0790572). App 0.7.7 and 0.8.0 work with it.

## This session (Dec 24, night): 0.8.0 draw and erase
- T153: the pencil goes Fine, Bold, Shade, off, with pips. T155: a two-finger tap undoes one stroke. T154: Map strokes are kept in map units, stay with their rooms, clear each floor; each mirror side has its own.
- Two consequences of T154: with rooms showing, Map ink is cut at the parchment edge (drawing over the pickups shows nothing); undo takes the page's last stroke even if it has scrolled out of view.
- Built in the main chat: the project agents did not load in the session.
## Verified
- `tools/check.sh app` passed (34) with art after each ticket, `InkCheck` extended for all three; stills viewed (art `tools/mockups/3dsplus/draw-2026-12-24`); Shade matches Sean's P1. App CI green for T155 (7c474ac) and T154 (4b88baf). Never on a device; the multi-finger code in `HudView` has no off-device check.
- Redrawing 200 Map strokes took about 50 ms in the session's container, once per room change. Not measured on the Thor.
## Earlier Dec 24 (released, none seen on the Thor)
- 0.7.7 / mod 0.7.17 and 0.7.6 / 0.7.16: one boss bar per body (T151), Jacob & Esau's items on the top screen (T148, T149), expanded-map rooms and all leftover icons (T144 to T147), new bomb icons, privacy fix, pool icons. Details: CHANGELOG and the tickets.
- Isaac patched Dec 24: item descriptions reworded (the app's copies come from the art bundle); L Shift or L3 held 1 second toggles Item Descriptions.

## Transformations fix (T156, Dec 24 late)
- Mod 0.7.18 pushed and uploaded: the mod counts transformations itself (the game has no `GetPlayerFormCounter`). `check.sh mod` passed (26); verifier found no high defect. Never run in the game.
- Unconfirmed against the real API: `ItemConfig.TAG_*` names, held actives in `GetCollectibleNum`, `HasPlayerForm`. The Thor line in `thor-queue.md` tests them.
- Small gaps, no tickets: rewinds can miscount by one; `check_forms` misses the stale-save paths.
- T157: mod 0.7.19 committed locally, not pushed or uploaded: no-achievements icon in challenges and plain typed seeds without REPENTOGON. `check.sh mod` passed; not run in the game.
## Open problems
- T148: the pickups' animation names ("HUD", "HUDSmall"), the order of two trinkets and the tiny ones' fading come from code and other mods; a picture that won't load is left out, the name still shows.
- **HUD gaps** (project doc "Reference - Isaac's default HUD, and what Schoolbag should change (Dec 24)", section 8), no tickets yet: pocket actives (nine Tainted characters) and the Bag of Crafting are sent but never drawn (needs mock-ups); The Forgotten's second heart row; Tainted Magdalene's fading hearts; keyholes, red rooms and other map looks; actives that change picture.
- Fortunes and the Boss Rush wave count may be lost while the game's HUD is hidden: Thor check queued. On the Items tab the curse or goal name can cover the scroll-down arrow (Sean told, no ticket).
- T125: the first run after a game launch gets no early fade; closing the game on the death screen leaves that run showing until the next one. T123 self-pausing: seemed fixed after a full restart, but the loaded mod version wasn't confirmed. SpotCheck's 10 ms limit fails now and then off CI, then passes on reruns.
- The README still tells players to restart with Select + X while paused, which failed for Sean. Fix it with T110.

## Next
- 0.8.0 draw and erase is built (T153 to T155): `/prerelease` for a test build, then the Drawing tests in `thor-queue.md`. Room stamps skipped for now.
- T102 (Ascent dawn gradient) is ready, Sean picked mock D, Home dark: Sean captured every Ascent floor on the Thor (Dec 24); table in the ticket. Needs a small mod field too. No code yet; header contrast unchecked for D (art `ascent-real-floors-dec24`).
- Launch fade, noted only (Sean, Dec 24): after skipping the intro the welcome screen faded in within 2 to 3 s; he might want it about 5 s earlier. Do not change yet.
- T110, after Sean's test. Item text: needs `info_display.xml`, `stringtable.sta`, `items.xml` and `pocketitems.xml` from the patched game (Sean's PC), then a bundle rebuild and an app release.
- 0.8.0 also has Tainted character HUD parity (not started). Then 1.0. `ROADMAP.md` has both.
- The README's pictures are assets of the latest release, drawn by the `readme.yml` workflow; `/release` and `/modupload` now include the docs pass.
- Sean: update the app to 0.7.7 and re-tick the mod, then the tests in `thor-queue.md` (the older "needs a new test build" ones work on 0.7.6; the Drawing ones need a 0.8.0 build), T141's launch fade included. T129 removes the live-readings page after his tests.
- 1.0 audit (Dec 21): nine changes proposed, waiting on Sean's decisions; no tickets yet. See the project doc `claude/Audit - 1.0 recommendations (Dec 21).md`.
- `main.lua`: leave as is until after 1.0 (Sean, Dec 22). `tools/check.sh mod` watches the room for locals.
