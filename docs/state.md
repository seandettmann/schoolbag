# State (Dec 24 2026)
Overwritten each session (`/handoff`). Device tests: `thor-queue.md`.
## Versions
- App: 0.7.5 released Dec 23 (f559932), with T128's live readings and T138's About line in it. `main` is `versionName` 0.7.6, not released.
- Mod: 0.7.15 uploaded to the Workshop Dec 23 (public). `main` has 0.7.16, not uploaded. Latest test build v0.7.6-test.150 (3d4e37e).

## Just changed
- T144 (Dec 24, mod, app, protocol `left.beggars`): unpaid beggars show the game's beggar face on the Map, machines keep the slot machine. Still in art `beggar-icon-2026-12-24`. Not seen on the Thor or in game.
- T143 (Dec 24, app only, pushed): the mirror world's icon is the last passive icon (our own `pa_mirror`, in the art repo), not at the top right. Stills in art `mirror-passive-icon-2026-12-24/out/built`. Not seen on the Thor.
- T142 (Dec 24, app only, pushed 4fa81f6): the mirror room's Map icon shows only once that room has been entered. Not seen on the Thor.
- Mod 0.7.16 (Dec 24, pushed, not uploaded): devil and angel 0% where no deal can open (first floor unless XL, Corpse II, Ascent, after Womb II, Ultra Greed). Corpse II and Ascent are inferred. Not seen in game.
- T141 (Dec 23, pushed): launch fade synced to Isaac's title screen (mock-up B, 2 min fallback); T138/T139 diagnostics removed (mod 0.7.15, uploaded). Stills identical to the mock-up. HudView and MainActivity only compile in CI. T140 (mod 0.7.14) made the datagram send work.
- T137 (Dec 22, pushed 3bdf595, mod 0.7.11 uploaded): banner description drawn once, 1 point higher. Not seen on the Thor.
- T136 (Dec 22, pushed, in test.143): pickup counters 7x digits, 3.5x icons; lighter number shadow; no second sheet in the wall art. Not seen on the Thor.
- T135 (Dec 22, app only, pushed 2952d25): all nine stats on the Notes tab over Next goal (24 px lower); Settings > Stats and the left-column stack removed. Stills match the picks (art `notes-stats-2026-12-22/out/built`). Settings keeps its row positions with three rows. Art (`pausescreen.png`) is pushed. Not seen on the Thor.
- T134 (Dec 22, app only, pushed): transformations moved from Notes to a shelf on My Stuff! with a tap panel; page centred; Jacob & Esau side by side; the item panel icon is 4x in the top corner (Sean's pick). Check app passed (31); the long-description stills are pixel-identical to the pick (art `items-transformations-2026-12-22`). Not seen on the Thor.
- T116, T130 (Dec 22, app only, pushed): the mirror room shows its icon on the Map, and the Map's icons flip in the mirror world. In test.143.
- T128 (Dec 22): holding the time line shows `/watch`'s live text (WebView, `LiveView.java`); T122's page removed. In test.137; the view shows on the Thor (Sean's photos). T129 removes it after Sean's tests.
- T125: run-end fade starts on leaving; no minimum black hold at run start or end; death screen stays until exit or restart (mod 0.7.9). The mod also signals a loading run early; how early is untested.
- `tools/check.sh` runs every check (CI too). A push publishes nothing; test APKs come from the App workflow's `prerelease` task.

## Verified
- T144: `tools/check.sh all` with art: 56 passed, SpotCheck over its 10 ms limit (known off CI); still looked at.
- T143: `tools/check.sh app` passed (33) with art; playing, paused and Jacob & Esau stills looked at. App CI green on 4cf449a. Not seen on the Thor.
- 4fa81f6 (T142): `tools/check.sh app` passed (33) with art, App CI green, stills in art `mirror-icon-entered-2026-12-24`. Not seen on the Thor.
- Mod 0.7.16: `tools/check.sh mod` passed (24) and `check_workshop.py` passed; Mod CI green on affc0cb.
- 3d4e37e (T141): `tools/check.sh all` passed (57), App and Mod CI green, test.150 published, mod 0.7.15 uploaded. Not seen on the Thor.
- 3bdf595 (T136, T137): `tools/check.sh all` passed (54), App and Mod CI green, mod upload and prerelease succeeded.
- 2952d25 (T135): `tools/check.sh app` passed (31), CI green. Not seen on the Thor.

## Open problems
- On the Items tab the curse or goal name can cover the scroll-down arrow (not new; Sean told, no ticket).
- T125: the first run after a game launch gets no early fade; closing the game on the death screen leaves that run showing until the next one (T141's restart fade is ignored then too).
- SpotCheck's 10 ms timing limit fails now and then off CI, then passes on reruns.
- T123 self-pausing: seemed fixed after a full restart, but the loaded mod version wasn't confirmed.

## Next
- Sean: say when to upload mod 0.7.16; then its floor test in `thor-queue.md`.
- Sean: T142 to T144 need a new test build (`/prerelease`), then their Thor tests.
- Sean: T141 tests in `thor-queue.md` with test.150 and mod 0.7.15 (timing early or late, tap, restart).
- 1.0 audit (Dec 21): nine changes proposed before 1.0, waiting on Sean's decisions; no tickets yet. See the project doc `claude/Audit - 1.0 recommendations (Dec 21).md` (stills and scripts: art `audit-1.0-2026-12-21`).
- `main.lua` has room for 23 more main-chunk locals; leave as is (Sean, Dec 22), full split after 1.0.
