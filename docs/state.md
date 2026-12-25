# State (Dec 25 2026)
Overwritten each session (`/handoff`). Device tests: `thor-queue.md`.
## Versions
- App: 0.7.7 released Dec 24 (3f6cf50). Main is 0.8.0, not released; test build v0.8.0-test.165 (c7250c2, Dec 25).
- Mod: 0.7.20 uploaded to the Workshop Dec 25 (public, c7250c2). App 0.7.7 works with it, without the Ascent light. Main's mod is 0.7.21, **not uploaded**.
## This session (Dec 24 night, into Dec 25)
- T156 (mod 0.7.18): transformations never showed on a real game (`GetPlayerFormCounter` doesn't exist there; likely also T84). The mod now counts them itself.
- T157 (mod 0.7.19): the no-achievements icon now works without REPENTOGON, in challenges and plain typed seeds. Both pushed and uploaded.
- T102 (mod 0.7.20, app 0.8.0): the Ascent's dawn light, mock D as picked. `tools/check.sh all` passed (60) and CI passed; not run in the game.
- Project agents were failing because they only load on the turn after the repo is registered. `CLAUDE.md` now says to set up, end the turn and ask for "go" (d2c8384); not yet tried in a new chat.
## Verified
- `tools/check.sh mod` passed (26) and both Workshop uploads succeeded; verifier found no high defect in T156. Neither has run in the game.
- Unconfirmed against the real API: `ItemConfig.TAG_*` names, held actives in `GetCollectibleNum`, `HasPlayerForm`, `CountSeedEffects`. The Thor lines in `thor-queue.md` test them.
- T102's brightness step is `rooms - 8`, not counting red rooms, seen in one run only; another route could show a wrong step.
- Small gaps, no tickets: rewinds can miscount a form by one; `check_forms` misses the stale-save paths.
## 0.8.0 draw and erase (T153 to T155, built Dec 24, not released)
- `tools/check.sh app` passed (34) with art; never on a device (the multi-finger code in `HudView` has no off-device check). 200 Map strokes redrew in about 50 ms in a container.
- With rooms showing, Map ink is cut at the parchment edge; undo takes the page's last stroke even if scrolled out of view.
## Earlier Dec 24 (released, none seen on the Thor)
- 0.7.7 / mod 0.7.17 and 0.7.6 / 0.7.16: one boss bar per body (T151), Jacob & Esau's items on the top screen (T148, T149), expanded-map rooms and all leftover icons (T144 to T147), new bomb icons, privacy fix, pool icons. Details: CHANGELOG and the tickets.
- Isaac patched Dec 24: item descriptions reworded (the app's copies come from the art bundle); L Shift or L3 held 1 second toggles Item Descriptions.

## Open problems
- T148: the pickups' animation names ("HUD", "HUDSmall"), the order of two trinkets and the tiny ones' fading come from code and other mods; a picture that won't load is left out, the name still shows.
- **HUD gaps** (`spec-hud-gaps.md`, picks in it): T158 built (verified off-device). T159 (red rooms, keyholes, dark squares) built, not seen on the Thor. Other items picked Dec 25, not built; T160 (pocket active) built. Bag contents go on the top screen lower right: still sent to Sean, not built. `check_boss_layout` failed once, passed on reruns.
- Fortunes and the Boss Rush wave count may be lost while the game's HUD is hidden: Thor check queued. On the Items tab the curse or goal name can cover the scroll-down arrow (Sean told, no ticket).
- T125: the first run after a game launch gets no early fade; closing the game on the death screen leaves that run showing until the next one. T123 self-pausing: seemed fixed after a full restart, but the loaded mod version wasn't confirmed. SpotCheck's 10 ms limit fails now and then off CI, then passes on reruns.
- The README still tells players to restart with Select + X while paused, which failed for Sean. Fix it with T110.

## Next
- 0.8.0 draw and erase (T153 to T155) is in test.165: Drawing tests in `thor-queue.md`. Room stamps skipped for now.
- T102 (Ascent dawn gradient): Sean kept D as is (Dec 25). Out for testing in mod 0.7.20 and test.165; test in `thor-queue.md`.
- Launch fade, noted only (Sean, Dec 24): after skipping the intro the welcome screen faded in within 2 to 3 s; he might want it about 5 s earlier. Do not change yet.
- T110, after Sean's test. Item text: needs `info_display.xml`, `stringtable.sta`, `items.xml` and `pocketitems.xml` from the patched game (Sean's PC), then a bundle rebuild and an app release.
- 0.8.0 also has Tainted character HUD parity (not started). Then 1.0. `ROADMAP.md` has both.
- The README's pictures are assets of the latest release, drawn by the `readme.yml` workflow; `/release` and `/modupload` now include the docs pass.
- Sean: install test.165 and re-tick the mod (0.7.20), then the tests in `thor-queue.md`, the 0.7.18 and 0.7.19 lines first (the older "needs a new test build" ones work on 0.7.6, the Drawing ones too), T141's launch fade included. T129 removes the live-readings page after his tests.
- 1.0 audit (Dec 21): nine changes proposed, waiting on Sean's decisions; no tickets yet. See the project doc `claude/Audit - 1.0 recommendations (Dec 21).md`.
- `main.lua`: leave as is until after 1.0 (Sean, Dec 22). `tools/check.sh mod` watches the room for locals.
