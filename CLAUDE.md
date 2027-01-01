# Schoolbag: working rules for Claude Code sessions

Schoolbag is a dual-screen companion for The Binding of Isaac on the AYN Thor: a Lua mod (`mod/schoolbag/`) and a native Android app (`app/`). Protocol: `docs/protocol.md`. Backlog: `docs/tickets-0.4.md`. Where things stand: `docs/state.md`. Thor tests waiting: `docs/thor-queue.md`.

## Model routing

The goal is verified work per unit of subscription usage, not the most capable model on everything. Work goes through tickets in `docs/tickets-0.4.md`; each names its agent.

| Agent | Model / effort | Use for |
|---|---|---|
| `schoolbag-mechanical` | Sonnet low | Named file, exact change |
| `schoolbag-builder` | Sonnet medium (high only when a ticket is genuinely complex; multi-file or mod work alone isn't enough) | Most tickets |
| `schoolbag-architect` | Opus high, read-only | Designs, protocol changes, bugs the builder failed twice |
| `schoolbag-verifier` | Sonnet medium, read-only | Independent check, only for risky or uncertain work (see below) |

- **Agents load on the turn after the repo is registered (Sean, Dec 25)**, never in the same one, so waiting or retrying in that turn doesn't help. Before a session's first ticket work: attach the repo with push access, clone it, register its root, read `docs/state.md`, then end the turn and ask Sean to reply "go". If the agent a ticket needs still isn't available after that, stop and tell him. Don't do its work in the main chat or use a stand-in (`general-purpose`, `Plan`) unless he says "build it here".
- **Escalate** after two failed attempts: builder reports evidence, architect diagnoses and writes a spec, work drops back to the builder.
- **One agent per ticket by default.** The builder runs its own targeted checks. Use the verifier only for protocol, persistence, compatibility, security or release changes, complex or uncertain work, substantial regression risk, or when Sean asks. Don't spawn separate plan, explore, implement and verify agents for simple work; resume a related agent or batch mechanical changes instead.
- **Don't escalate** on a hunch. Opus xhigh/max is for problems where high is demonstrably not enough.
- Every ticket is a self-contained brief. Agents start cold, so decisions and acceptance criteria travel in the ticket, not in anyone's memory.
- Read only your own ticket's section of `docs/tickets-0.4.md` (finished tickets are in `docs/tickets-0.4-archive.md`; don't read it unless a ticket points there). Search `docs/protocol.md` and other long docs by section instead of reading them whole.
- A ticket marked **needs decision** or **needs evidence** isn't started until that arrives.

## Repo rules

- Fetch `main` before changing anything; several chats work on this repo.
- Read `docs/state.md` at the start of a session. At the end, overwrite it (under 40 lines) instead of writing a new handoff, and add anything that needs the device to `docs/thor-queue.md`.
- **Check with `tools/check.sh`** (`app`, `mod` or `all`; prints only failures; CI runs the same script). A new check goes in `app/dev/` or `tests/`, and a new Java one is also listed in the script. For anything visual, also look at a `Render` still (`app/README.md`).
- Commands Sean types (`/push`, `/prerelease`, `/release`, `/modupload`, `/check`, `/handoff`, `/todo`) are in `.claude/skills/`. Run one only when he types it.
- Never put game art in this repo or in the Workshop upload. New art goes in the private `schoolbag-art` repo, pushed **before** any app change that uses it.
- App versions: the latest public release is 0.9.0 (Jan 1 2027), and main's app `versionName` is 1.0.0 (not released; test build v1.0.0-test.206, Jan 1). Mod 0.9.1 is uploaded to the Workshop (Jan 1 2027), and the item is public (Sean switched it on its Workshop page, Dec 23 2026), so every mod upload now reaches players. The next app change after a public release raises `versionName` in `app/build.gradle` and adds a new CHANGELOG section, or the App workflow fails ("already out").
- **Every time a public release is made** (the App workflow's `release` task, or a mod release to the Workshop), update the version line above in the same session: the version on main, and whether it is released. Check it against `gh api repos/seandettmann/schoolbag/releases` first.
- **Save every mock-up and still (Sean, Dec 18):** before the session ends, and in the same session that made them, commit the mock-ups, filmstrips, GIFs, stills and the throwaway scripts (or diffs against `core`) that rendered them to the private `schoolbag-art` repo under `tools/mockups/3dsplus/<topic>-<date>/` (`out/`, `scripts/`, a short README naming what Sean picked), and push. Never to this public repo. Chat-only files don't survive.
- **Renders and mock-ups leave the hearts out (Sean, Dec 12):** the hearts live on the top screen now (the mod's `mod.heartsOnTop`), so every still, mock-up and GIF is rendered from a state with `mod.heartsOnTop` set to true. Leave it off only for the old-mod compatibility check (hearts drawn as before) and say so.
- `mod/schoolbag/main.lua` has room for about 23 more locals in its main chunk (less partway through the file); `tools/check.sh mod` fails under 10. New mod code goes inside a function of its own (see the Jacob & Esau `twins` block) or its own file.
- Protocol changes are additive. Bump `protocol` only for breaking changes. The mod never sends what the game hides from the player.
- Push straight to `main`; no feature branches (Sean, Dec 5). Fetch first and fast-forward. A push that touches `mod/schoolbag/` only runs the mod's tests; the Workshop upload is started on Sean's say-so with `gh api repos/seandettmann/schoolbag/actions/workflows/mod.yml/dispatches -f ref=main -f 'inputs[note]=<note>'` (REST, not `gh workflow run`: GraphQL gets a 403 from a session). A mod upload is a release step: if it is a public release, update the version line above the same session. A push that touches `app/` runs the checks and builds the APK but publishes nothing; a test build is the App workflow's `prerelease` task and a public release its `release` task, each only when Sean asks.

## Release docs

- Every public release, app or mod, gets the docs pass in `.claude/skills/release/SKILL.md`: `ROADMAP.md`, `README.md` and the pictures (Sean, Dec 24). Don't wait to be asked.
- The pictures hold game art, so they are release assets, never committed here.

## Release notes

- `CHANGELOG.md` follows Keep a Changelog. Write a change's bullet in the same commit that makes the change, under its version's section.
- A version's heading is exactly `## X.Y.Z` (no date: the App workflow matches it with awk), then `Released <Month D, YYYY>.` and the "Needs the Schoolbag mod X (Workshop)" line.
- Inside a version: `### App`, then one `### Mod X.Y.Z` block per mod version released with it, newest first. The Workshop change note is built from that mod block's bullets.
- Each block has `#### Added`, `#### Changed`, `#### Removed` and `#### Fixed`; leave out empty ones. Changed is for behaviour that is neither new nor a fix.
- One sentence per bullet, capital first, full stop last, about 25 words at most, plain language about what a player notices. No function or file names, protocol fields, ticket numbers, tests, "Sean" or "Claude". Name `--luadebug` and the like only where a player must act.
- Check with `awk -v v="## 0.4.0" '$0 == v { on = 1; next } /^## / && on { exit } on' CHANGELOG.md` (it must print the whole section) and `python3 tests/check_workshop.py`.
