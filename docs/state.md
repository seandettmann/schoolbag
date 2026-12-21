# State (Dec 21 2026)

Overwritten each session (`/handoff`). Device tests: `thor-queue.md`.

## Versions
- App: latest public release 0.7.1; `main` is `versionName` 0.7.5, unreleased.
- Mod: 0.7.8 uploaded to the Workshop (item still private).

## Just changed
- `tools/check.sh` runs every check; CI uses it (TuckCheck, a timing check, only off CI).
- A push publishes nothing. Test APKs come from the App workflow's `prerelease` task.
- Commands in `.claude/skills/`: push, prerelease, release, modupload, check, handoff, todo.
- Finished and built tickets moved to the archive.

## Open problems
- T123 self-pausing: seemed fixed after a full restart, but the loaded mod version wasn't confirmed.
- Pocket card name overlaps its art on the game's main menu (noted, no ticket).
- Ticket statuses that look stale and need checking before anyone builds them: T19, T20, T35, T38, T39 (seem shipped), T100 to T103b and T104 to T107 (marked ready; CHANGELOG suggests shipped). Others marked open from 0.4.x may be too.

## Next
- Owed: a `schoolbag-verifier` check of the `app.yml` change (it wasn't loaded in the session that made it), before the next `/prerelease` or `/release`.
- Thor testing from `thor-queue.md`.
- Later: have the architect plan splitting `mod/schoolbag/main.lua` (at Lua's 200-local limit).
