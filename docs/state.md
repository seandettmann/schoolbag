# State (Dec 26 2026)
Overwritten each session (`/handoff`). Device tests: `thor-queue.md`.
## Versions
- App: 0.7.7 released Dec 24 (3f6cf50). Main is 0.8.0, not released; test build v0.8.0-test.178 (de170f5, Dec 26) has the HUD work, the new menus and T176 to T178.
- Mod: 0.7.23 (T175) uploaded to the Workshop Dec 26 (public, f1874ad). New Workshop description not uploaded; Sean adds the gallery images on Steam.
## Latest (Dec 25 and 26): transformations and My Stuff! paging
- T178 (fe50d9b; art fee9c2f): two item rows for a transformed brother; side arrows page My Stuff! (by the names for Jacob and Esau); one player with a panel open keeps up and down arrows. `check.sh app` 36 passed, App workflow passed; in test.178, not run on the Thor. Stills in `schoolbag-art` `.../paging-2026-12-26/built/`.
- T176 (3d29ef3; art df7dc4d): new transformation shelf and Items page layout, from Sean's picks. `check.sh app` 36 passed, App workflow passed; in test.178, not run on the Thor. Stills in `schoolbag-art` `.../transformations-g-variants-2026-12-25/built/`.
- T175: the mod's transformation banner (0.7.23). `check.sh mod` 27 passed; not run in the game. Uploaded Dec 26. English names until the art bundle is rebuilt.
- T177 built (J1, F1, E1, P1; art fa1baf3): brothers' shelf, Stompy and Necromancer figures, even gaps. `check.sh app` 36 passed; in test.178, not run on the Thor. Stills in `schoolbag-art` `.../transformations-twins-2026-12-25/built/`. Limit: tallest column figures have 4 to 7 px (not 12) over their pips.
## Earlier on Dec 25: Workshop page
- Mock-ups in `schoolbag-art` `tools/mockups/3dsplus/workshop-page-2026-12-25/`. Sean picked B (its description is 8d9108b; CI Mod passed). Open: C or D (ten images, longer text). Several images show 0.8.0 features.
- The readme-moments scripts are stale against mod 0.7.22: the server refuses `Host: x`, and the stand-in game gives no transformation counts.
## Earlier on Dec 25: T169 to T171 built and pushed (2629f6d), in test.172, not released
- Help (Set up, Controls, Problems), About (Credits), Performance (Details). All nine stills match pixel for pixel; `check.sh app` 36 passed; CI (App, APK build) passed. Not run on the Thor.
- Not-drawn states for Sean to check: `schoolbag-art` `tools/mockups/3dsplus/menus-built-2026-12-25/` (pushed). T171 shortened the Controller line and cuts long values with "...".
- T167 to T173 ("New menus") written; T167 done, T168 to T174 built. HUD gaps T158 to T166 built.
## Verified
- T168's full `build_bundle.py` was not run. bd44570 (T167, T168): `tools/check.sh` app 36 and mod 27 passed, and CI passed (App, Mod). The verifier's one finding on T167 was fixed. `/watch` was tried in Chrome with the live view's style, not in the game.
- T158 to T166: `tools/check.sh all` passed for each, CI passed, the verifier found no defects. None of it has run in the game.
- Unconfirmed against the real game: `HasTrinket(id, true)`, `HasPlayerForm(15)`, the locked-room display flags, the Dice Bag die's slot, the victory lap flag frame, Duality's total.
- Still unconfirmed from T156, T157: `ItemConfig.TAG_*` names, held actives in `GetCollectibleNum`, `CountSeedEffects`. T102's brightness step was seen in one run only.
## Open problems
- Kept as is (Sean): the paused Settings header overlaps; `main.lua` until after 1.0; the launch fade (he might want the welcome screen ~5 s earlier).
- Not built: Tainted Isaac's "swapped next" marker and more changing actives (need a Thor probe). The Bag's result and the Urn of Souls count aren't possible without REPENTOGON.
- `STATE_FULL_MAP_EFFECT` isn't read, so The World and the like may not light the map icons.
- `check_boss_layout`, SpotCheck and TuckCheck have each failed once and passed on reruns.
- T148: pickup animation names, two-trinket order and fading come from code and other mods. T125: no early fade on the first run after launch; closing on the death screen leaves that run showing.
- Fortunes and the Boss Rush wave count may be lost while the game's HUD is hidden (Thor check queued). With a panel open on My Stuff!, the curse or goal name may cover the scroll-down arrow (not rechecked since T178; no ticket).
- README now describes 0.8.0 (not yet released; checked against the changelog, not the code) with T173's restart line. ROADMAP lists the new menus.
## Next
- Test on v0.8.0-test.178 with mod 0.7.23. Closed Dec 26: T13, T85, T111 (Next goal shows on the Thor); dropped T21, T27, T29, T33.
- Sean picks Workshop C, D or a mix; adds the gallery images on Steam; says when to upload the description (suggested: with 0.8.0).
- **Before the 0.8.0 release:** T172 (new Settings, no language setting) and T173 (R Key restart, mod 0.7.24; replaces Select + X) are built and pushed, and T179 (bigger, stacked Settings, Sean's pick D). T173's verifier found no defects. No test build yet (the R Key works with mod 0.7.23). Upload mod 0.7.24 with the 0.8.0 release: its change note names the key, which app 0.7.7 lacks. Nothing is uploaded or released until Sean says.
- T167 on the Thor (Dec 26): *Restart now* works while paused; language reads `en`, and Repentance+ has no language setting. Korean, Japanese and Chinese banners drop characters, so T172 sends English for them.
- Sean looks over the not-drawn states, before release. New README pictures are not drawn.
- Sean: re-tick the mod (0.7.23) in GameNative, then the tests in `thor-queue.md`.
- **Art bundle rebuild pending:** `schoolbag-art` `extraction/` has the Dec 24 patch's `info_display.xml` and `stringtable.sta` (c65f0c6; `items.xml`, `pocketitems.xml` unchanged). Rebuild the bundle, then release, for the new item text and transformation names. Nothing waiting on Sean's PC.
- `extraction/` now also has (961b64f, e440f6a) `gfx` except cutscenes, `font`, `scripts`, `rooms` and the jp/kr/zh folders, so the Cracked Key art and CJK fonts are there to use. Not looked at: the Christmas event art (`gfx/promo/xmas`) and whether the app handles its items.
- 1.0 audit (Dec 21): nine proposals waiting on Sean (the readable `--luadebug` on Help is in the new design); project doc `claude/Audit - 1.0 recommendations (Dec 21).md`. `ROADMAP.md` has 0.8.0 and 1.0.
