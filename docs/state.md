# State (Dec 25 2026)
Overwritten each session (`/handoff`). Device tests: `thor-queue.md`.
## Versions
- App: 0.7.7 released Dec 24 (3f6cf50). Main is 0.8.0, not released; test build v0.8.0-test.165 (c7250c2) predates the HUD work below.
- Mod: 0.7.21 uploaded to the Workshop Dec 25 (public, cdb683c).
## This session (Dec 25, afternoon): menu designs, no code
- Sean picked new designs for Settings, Help, About and Performance (12 stills). Designs, decisions and open questions: `schoolbag-art`, `tools/mockups/3dsplus/menus-final-2026-12-25/README.md`. No tickets yet, nothing built.
- In short: Settings has Game HUD, Background and, while paused, the R Key held for a second to restart; Banner language goes. Help is Set up, Controls and Problems, with Performance opened from Problems. About has a Credits page.
## Earlier on Dec 25
- HUD gaps T158 to T166 (`spec-hud-gaps.md`) built: map, pocket actives, books, smelted trinkets, Tainted characters' extras.
- App 0.7.7 shows the mod's top-screen changes and Book of Secrets' map icons; the rest needs an 0.8.0 test build. Sean declined one for now.
## Verified
- `tools/check.sh all` passed for each ticket (62 at the end), CI passed, the verifier found no defects in T158 to T166. None of it has run in the game.
- Unconfirmed against the real game: `HasTrinket(id, true)`, `HasPlayerForm(15)`, the locked-room display flags, the Dice Bag die's slot, the victory lap flag frame, Duality's total.
- Still unconfirmed from T156, T157: `ItemConfig.TAG_*` names, held actives in `GetCollectibleNum`, `CountSeedEffects`. T102's brightness step was seen in one run only.
## Open problems
- Not built: Tainted Isaac's "swapped next" marker and more changing actives (need a Thor probe). The Bag's result and the Urn of Souls count aren't possible without REPENTOGON.
- `STATE_FULL_MAP_EFFECT` isn't read, so The World and the like may not light the map icons.
- `check_boss_layout`, SpotCheck and TuckCheck have each failed once and passed on reruns.
- T148: pickup animation names, two-trinket order and fading come from code and other mods.
- Fortunes and the Boss Rush wave count may be lost while the game's HUD is hidden (Thor check queued). On My Stuff! the curse or goal name can cover the scroll-down arrow (no ticket).
- T125: no early fade on the first run after launch; closing on the death screen leaves that run showing.
- The README still says to restart with Select + X while paused, which failed for Sean. Fix with T110, or when the R Key button replaces it.
## Next
- Menu tickets, in a fresh chat, from the README above. First the two checks under "Menus and waiting page" in `thor-queue.md`: they can change the design.
- Sean: re-tick the mod (0.7.21) in GameNative, then the tests in `thor-queue.md`. An 0.8.0 test build when he asks.
- T110 after his test. Item text needs four files from the patched game (Sean's PC), a bundle rebuild and a release.
- Launch fade, noted only (Sean, Dec 24): he might want the welcome screen about 5 s earlier. Don't change yet.
- 1.0 audit (Dec 21): nine proposals waiting on Sean (the readable `--luadebug` on Help is in the new design); project doc `claude/Audit - 1.0 recommendations (Dec 21).md`. `ROADMAP.md` has 0.8.0 and 1.0.
- `main.lua`: leave as is until after 1.0 (Sean, Dec 22).
