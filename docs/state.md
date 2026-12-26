# State (Dec 25 2026)
Overwritten each session (`/handoff`). Device tests: `thor-queue.md`.
## Versions
- App: 0.7.7 released Dec 24 (3f6cf50). Main is 0.8.0, not released; test build v0.8.0-test.172 (df780ea) has the HUD work and the new menus.
- Mod: 0.7.22 (T167) uploaded to the Workshop Dec 25 (public, fcbbd01). New Workshop description pushed, not uploaded; Sean adds the gallery images on Steam.
## Latest (Dec 25): Workshop page
- Mock-ups in `schoolbag-art` `tools/mockups/3dsplus/workshop-page-2026-12-25/`. Sean picked B (its description is 8d9108b; CI Mod passed). Open: C or D (ten images, longer text). Several images show 0.8.0 features.
- The readme-moments scripts are stale against mod 0.7.22: the server refuses `Host: x`, and the stand-in game gives no transformation counts.
## Earlier on Dec 25: T174
- Hand-drawn vertical dividers (c8c9d17): Items panel, and Jacob and Esau on Items and Notes. `check.sh app` 36 passed, CI (App) passed, stills checked by eye. Not in any test build, not run on the Thor.
## Earlier on Dec 25: T169 to T171 built and pushed (2629f6d), in test.172, not released
- Help (Set up, Controls, Problems), About (Credits), Performance (Details). All nine stills match pixel for pixel; `check.sh app` 36 passed; CI (App, APK build) passed. Not run on the Thor.
- Not-drawn states for Sean to check: `schoolbag-art` `tools/mockups/3dsplus/menus-built-2026-12-25/` (pushed). T171 shortened the Controller line and cuts long values with "...".
## Earlier: menu tickets, T167 and T168 built
- T167 to T173 written in `tickets-0.4.md` ("New menus") from the twelve picked stills (`schoolbag-art`, `tools/mockups/3dsplus/menus-final-2026-12-25/`). T167 and T168 are built.
- T167 (mod 0.7.22) is the two Thor checks: a restart while paused, and the game's language, both on `/watch`. T169 to T171 (Help, About, Performance) don't wait for them; T172 (Settings) and T173 (R Key) do.
- Found: on the paused Settings page 123 of 170 actives cover the header's star, and 5 touch the title. Sean keeps the header as picked.
## Earlier on Dec 25
- HUD gaps T158 to T166 (`spec-hud-gaps.md`) built: map, pocket actives, books, smelted trinkets, Tainted characters' extras. App 0.7.7 shows the mod's top-screen changes and Book of Secrets' map icons; the rest is in v0.8.0-test.172.
## Verified
- T168: the full `build_bundle.py` was not run.
- bd44570 (T167, T168): `tools/check.sh` app 36 and mod 27 passed, and CI passed (App, Mod). The verifier's one finding on T167 was fixed. `/watch` was tried in Chrome with the live view's style, not in the game.
- T158 to T166: `tools/check.sh all` passed for each, CI passed, the verifier found no defects. None of it has run in the game.
- Unconfirmed against the real game: `HasTrinket(id, true)`, `HasPlayerForm(15)`, the locked-room display flags, the Dice Bag die's slot, the victory lap flag frame, Duality's total.
- Still unconfirmed from T156, T157: `ItemConfig.TAG_*` names, held actives in `GetCollectibleNum`, `CountSeedEffects`. T102's brightness step was seen in one run only.
## Open problems
- Not built: Tainted Isaac's "swapped next" marker and more changing actives (need a Thor probe). The Bag's result and the Urn of Souls count aren't possible without REPENTOGON.
- `STATE_FULL_MAP_EFFECT` isn't read, so The World and the like may not light the map icons.
- `check_boss_layout`, SpotCheck and TuckCheck have each failed once and passed on reruns.
- T148: pickup animation names, two-trinket order and fading come from code and other mods.
- Fortunes and the Boss Rush wave count may be lost while the game's HUD is hidden (Thor check queued). On My Stuff! the curse or goal name can cover the scroll-down arrow (no ticket).
- T125: no early fade on the first run after launch; closing on the death screen leaves that run showing.
- README now describes 0.8.0 (not yet released; checked against the changelog, not the code) and has no restart line; T173 or T110 adds one. ROADMAP lists the new menus.
## Next
- Sean picks Workshop C, D or a mix; adds the gallery images on Steam; says when to upload the description (suggested: with 0.8.0).
- **To do before the 0.8.0 release (Sean, Dec 25):** T172 (new Settings, banners in the game's language) and T173 (hold the R Key to restart), after T167's two Thor checks.
- Sean looks over the not-drawn states, and confirms the R Key replaces Select + X (T173), before release. New README pictures are not drawn.
- Sean runs T167's two checks (`thor-queue.md`), which decide T172 and T173.
- Sean: re-tick the mod (0.7.22) in GameNative, then the tests in `thor-queue.md`. Then the tests on v0.8.0-test.172.
- T110 after his test. Item text needs four files from the patched game (Sean's PC), a bundle rebuild and a release.
- Launch fade, noted only (Sean, Dec 24): he might want the welcome screen about 5 s earlier. Don't change yet.
- 1.0 audit (Dec 21): nine proposals waiting on Sean (the readable `--luadebug` on Help is in the new design); project doc `claude/Audit - 1.0 recommendations (Dec 21).md`. `ROADMAP.md` has 0.8.0 and 1.0.
- `main.lua`: leave as is until after 1.0 (Sean, Dec 22).
