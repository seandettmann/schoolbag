# Performance audit, Schoolbag 0.5 (ticket P1)

Audited Dec 18 2026 at `main` `afe61d7` (app 0.5.0 code, mod 0.5.0). Read-only; no code changed. **Nothing was run on the Thor.** The game and the Android app were not run at all. The mod was measured under `tests/stub_isaac.lua` with Lua 5.3 on a desktop container. The app's active-pair search was timed on its own with synthetic masks, because the art bundle isn't here. A number from the stub shows how big a cost is and where it comes from; it is not a Thor frame time.

## Summary

- The mod's biggest costs run on the game's own Lua thread, and three of the five largest run whether or not the app is open: the room-leftovers scan (every update), the pickup-order scan (every 10th update, all in one frame) and the boss scan (every update). Most of the cost is calls into the game's API and short-lived Lua garbage.
- While the app reads, the mod also builds and encodes the whole state 10 times a second, and rebuilds the top-screen hearts on every render frame.
- Garbage rate on the stub (app reading, game HUD hidden, a quiet room): about **1.24 MB/s** (render 426 KB/s, update 99 KB/s, state 718 KB/s). With the game's HUD shown and the app closed: about 0.12 MB/s. A room with 30 pickups adds about 0.46 MB/s. Whether this costs the game frame time on the Thor is **suspected only**.
- The checklist's measurement tool can't measure what it should. `perf` on `/watch` and About times only the server (answering the app), not the hearts drawing or the update scans. Its clock is suspected to tick in whole milliseconds under Wine. So the checklist's "per-frame draw cost of the mod's hearts" can't be read on the Thor yet. **P2 fixes that first.**
- The app runs on its own threads, not the game's. It redraws only on changes: about once a second in a quiet room (read from the code), 60 fps during short animations. Its costs to Isaac are CPU/GPU sharing, heat and battery, all **suspected**.
- Recommended order: P2 first; P3, P4 and P7 can go alongside it (no visible change, effect measured on the stub); Sean then captures the Thor numbers; P5 goes with or after H3 (same function); P6, P8, P9, P10 only if the Thor numbers call for them.

| Rank | Finding | Where | Runs | Evidence | Stub numbers (per second, at the game's rates) | Ticket |
|---|---|---|---|---|---|---|
| prereq | F0 On-device timers miss most of the mod's frame work | `perf`, `serve` | n/a | measured (from code); clock suspected | n/a | P2 |
| 1 | F1 Leftovers scan, 10 protected calls per pickup, every update | `leftovers` `L.scan` | every update, app or not | measured (stub) | 30 pickups: +13,500 API calls/s, +9,000 pcalls/s, +463 KB/s | P3 |
| 2 | F2 Building and encoding `/state` | `buildState`, `fast.encode`, `net.serveUdp` | 10/s while the app reads | measured (stub) | 718 KB/s, 3,590 API calls/s (2.7 KB state) | P6 (needs evidence) |
| 3 | F3 Top-screen hearts and J&E corners rebuilt every render frame | `drawTopHearts`, `healthInfo`, `heartRow`, `drawCorner`, `updateGameHud` | 60/s while the HUD is hidden | measured (stub) | hearts 366 KB/s, 3,960 API calls/s; J&E render total 896 KB/s | P5 |
| 4 | F4 Pickup-order scan does every item in one update | `scanAllPlayers`, `scanItems` | every 10th update | measured (stub) | +631 API calls in one update (J&E +1,262), 3/s | P4 |
| 5 | F5 Boss scan lists every entity in the room | `scanBosses` | every update | measured (stub) | 300 vs 40 entities: +7,800 API calls/s, +215 KB/s | P7 |
| 6 | F6 Sockets polled every render frame | `serve`, `net.serveUdp` | 60/s with `--luadebug` | suspected | n/a | P8 (needs evidence) |
| 7 | F7 Save file written on the game thread at room changes | `saveRun` | room changes | suspected | n/a | timed by P2 |
| 8 | F8 App redraw rate and cost, gamma pass, beside GameNative, battery | `HudView`, `CanvasPainter` | on changes, at least 1/s in a run | suspected | n/a | Thor only |
| 9 | F9 Tilted second pocket item drawn pixel by pixel | `Switch.drawTilted`, `CanvasPainter` | every redraw with two pocket items | suspected (count from code) | n/a | P9 (needs evidence) |
| 10 | F10 First search of a new active pair | `Hud.pairSpot`, `Switch.primarySpot`, `Switch.tuck` | once per new pair per app session, UI thread | measured (desktop, synthetic) | 2-3 ms warm, 16-44 ms first, 58-81 ms uncompiled | P10 (needs evidence) |

**Checked and fine:**
- Sprite and font loads are one-off. Measured: 0 new `Sprite()` or `Font()` in 300 update+render frames, single player and J&E.
- `updateGameHud` itself is cheap: about 6 `try` closures a frame while the HUD is hidden, nothing while shown (counted in F3).
- The app holds no wake lock (read from code: its only permission is INTERNET). It keeps the screen on only in a run and for 5 minutes after.
- The poller thread runs at background priority and stops in `onStop`.
- Sheets are decoded once, off the UI thread. Each floor bitmap is drawn once per look.

## How the numbers were taken

- **Harness:** a scratch Lua script outside the repo (P2 commits an equivalent as `tests/perf_probe.lua`). It loads `tests/stub_isaac.lua` and the mod the way `tests/check_hearts.lua` does, starts a run and makes the app "read" with a real `GET /state` over LuaSocket. `lua5.3` and `lua-socket` were installed with apt, as the Mod workflow does. Per callback it records: bytes allocated (`collectgarbage("count")` with the GC stopped, averaged over 50-100 calls); function calls via `debug.sethook(..., "c")`, split into mod / stub API / C; pcalls (wrapped `pcall`); draw calls (counted in stub `Sprite`/`Font`); desktop microseconds via `os.clock` (a relative guide only; on the Thor each API call crosses into the game's C++ as translated x86 code).
- **Stub scene:** one Isaac with 6 red containers (4.5 full) and 5 soul (4 black), so 9 hearts plus "x1"; 2 actives; 40 room entities and no pickups unless stated. Variations: Jacob & Esau; HUD hidden or kept (`?hud=keep`); 30 coins on the floor; 300 entities; Curse of the Unknown (hearts off).
- **Allocations include the stub's own objects.** Its `Vector`, `Color`, `KColor`, `FindByType`, `ToPickup` and `GetSprite` return tables standing in for the game's userdata. Real sizes differ.
- **`try` micro-benchmark** (Lua 5.3, desktop): `try(function() return o:m() end)` costs 72 B and 146 ns, against 23 ns for a direct call and 95 ns (0 B) for `pcall(o.m, o)` without a closure.
- **Baseline per callback** (single player, 9 hearts):

| Callback | Bytes | Calls (mod / API / C) | pcalls | Draws | Desktop us |
|---|---|---|---|---|---|
| Render, HUD hidden | 7,104 | 274 (75 / 113 / 86) | 30 | 10 | 20 |
| Render, HUD hidden, hearts off (Unknown) | 1,007 | 123 | 21 | 0 | 7.3 |
| Render, HUD shown | 317 | 55 | 8 | 0 | 4 |
| Update | 3,285 | 221 (API 88) | 20 | n/a | 14 |
| Update with the item scan | 3,350 | 1,487 (API 719) | 20 | n/a | 110 |
| One `/state` answer (2,708-byte state) | 71,793 | 2,235 (API 359, `encodeInto` 293) | 125 | n/a | 269 incl. socket |

- **Tests:** `check_hearts.lua` and `check_net.lua` pass at `afe61d7` (run during the audit).

## Findings

### F0 The on-device timers miss most of the mod's frame work (prerequisite)
- **Where:** `main.lua`, the `perf` table. `perf.frame` wraps only `serve()`. `perf.answer` times one state build+encode. `perf.clock` is `os.clock`, or `Isaac.GetTime()/1000` as a fallback.
- **Why it matters:** About's "Mod: x ms a state, worst y, worst frame z" and `perf` on `/watch` cover only answering the app. Nothing times `drawStandIns` (hearts, J&E corners, banners, boss bar), the update scans (F1, F2, F5) or the save writes (F7). The checklist line "per-frame draw cost of the mod's hearts (`perf` on `/watch`)" can't be read today.
- **Measured** (from the code, not a timing): the timed region is `serve()` only.
- **Suspected:** the clock ticks in 1 ms steps under Wine (the Windows C runtime's `CLOCKS_PER_SEC` is 1000), so sub-millisecond costs read as 0 or 1 ms. Not checked on the Thor.
- **Fix:** P2. Risk: low; adds fields only.

**Proposed ticket P2 Measure the mod's frame work on the Thor** `open`
- **Agent:** schoolbag-builder (Sonnet medium). Mod, plus a small app part. Verifier: yes (additive protocol fields).
- **Objective:** on-device timings for every part of the mod that runs per frame or per update, and a logcat timing for the app's cold placement searches. No change to what the player sees.
- **Decisions:**
  1. `perf.clock` uses LuaSocket's `socket.gettime()` when the server's `socket` module loaded; today's fallbacks stay.
  2. Each 5-second window adds to `perf`, additively: `renderAvgMs`/`renderMaxMs` (the whole `MC_POST_RENDER` callback), `drawAvgMs`/`drawMaxMs` (`drawStandIns`), `updateAvgMs`/`updateMaxMs` (the whole `MC_POST_UPDATE` callback), `scanMaxMs` (item-order scan), `leftoversMaxMs` (`leftovers.scan`), `saveMaxMs` (`saveRun`), and `luaKb` (`collectgarbage("count")` at the window's end).
  3. The `/watch` summary shows them. About is unchanged unless Sean asks.
  4. App: when `Hud.pairSpot`, `Switch.tuck` or `Trinkets.tuck` computes a new entry (a cache miss), log one line, tag `Schoolbag`, with the ids, the ms and the thread name. Nothing on hits. `core` stays Android-free: use a hook the app sets.
  5. Commit the probe as `tests/perf_probe.lua`: measurement only, not pass/fail, not in the Mod workflow's list. It reproduces this report's tables (single and J&E; HUD hidden and kept; 0 and 30 pickups; 40 and 300 entities; Unknown) and prints, for each render, update, scanning update and answer: bytes, calls (mod/API/C), pcalls, draws, desktop us. Its game-loop mode runs one update then two renders, as the game does.
- **Constraints:** at most two clock reads per timed section per call; new mod code inside a function of its own (200-locals limit); protocol changes additive only, update the `perf` row in `docs/protocol.md`; versions and CHANGELOG per CLAUDE.md.
- **Acceptance:**
  - Every mod check passes: `python3 tests/check_mod.py`, and `lua5.3 tests/check_$t.lua` for reminder, hud, banners, bag, net, collection, deals, twins, leftovers, backdrop, options, mouse, hearts.
  - A check asserts the new `perf` fields appear after 5 s of stubbed frames and are finite numbers.
  - `tests/perf_probe.lua` single-player numbers are within +/-10% of this report's (render 7,104 B, update 3,285 B, answer 71.8 KB).
  - The app's off-device checks pass.
  - A Thor checklist line: "`/watch` `perf` shows render, draw, update and scan times; logcat shows the first-search ms".
- **Paths:** `mod/schoolbag/main.lua` (`perf`, `serve`, the callbacks, `WATCH_PAGE`), `docs/protocol.md`, `app/src/main/java/.../core/Hud.java`, `Switch.java`, `Trinkets.java`, `App.java` or `MainActivity.java`, `tests/perf_probe.lua`.

### F1 The room-leftovers scan makes 10 protected calls per pickup, every update
- **Where:** `main.lua`, the `leftovers` block. `L.scan` is called from `MC_POST_UPDATE` with `call`, `get` and `taken`.
- **Why it costs:** it runs on every game update (30/s) for the whole run, app or no app. Each update it builds a new entity table with `FindByType` for pickups and for slots; for each pickup checks `ToPickup`, `Exists`, `IsDead`, `GetSprite` and `IsPlaying` through `call` (two pcalls per method, 10 per pickup); makes new `items`/`counts` tables and a sort closure; and rebuilds the signature string even when nothing changed.
- **Measured** (stub, per update): 0 pickups: 3,285 B, 221 calls, 20 pcalls, 14 us. With 30 coins: **18,733 B, 1,647 calls, 320 pcalls, 77 us**. `get` and `call` ran 150 times each per update.
- **Suspected:** shops, Greed mode and after-boss rooms commonly hold 10-30 pickups, so this is the largest steady cost in those rooms.
- **Fix:** one `pcall` per entity around direct method calls, falling back to today's `call` path for that entity only on error (identical results); skip the sort under 2 items; build `rec` and the signature only when counts or items differ from the last scan of the same room.
- **Risk:** low to medium. What is recorded, saved and sent must not change.

**Proposed ticket P3 Cheaper leftovers scan** `open`
- **Agent:** schoolbag-builder (Sonnet medium). Mod only. Verifier: only if the change alters when `L.dirty` is set.
- **Objective:** the same leftovers with far fewer protected calls per update.
- **Decisions:** as in the fix above. The scan still runs every update.
- **Constraints:** no change to what is recorded, saved or sent (blind items, groups, prices, husks, dimensions, caps); new code in functions of their own.
- **Acceptance:** `tests/check_leftovers.lua` and every other mod check pass unchanged; with `tests/perf_probe.lua` (from P2; add it here if P2 isn't done) at 30 pickups: **pcalls per update <= 60 (was 320)** and **mod-function calls <= 120 (was 411)**; bytes reported before and after; 0 pickups no worse than 3,285 B / 221 calls.
- **Paths:** `mod/schoolbag/main.lua` (the `leftovers` block), `tests/perf_probe.lua`.

### F2 Building and encoding `/state`
- **Where:** `buildState`, `fast.encode`/`encodeInto`, `net.serveUdp` (`PUSH_EVERY = 6`), `handle` (`/state`). App side: `Poller` (`FAST = 100` ms).
- **Why it costs:** while the app reads, the whole state is built and encoded on the game's thread, inside the render callback, 10 times a second. Over UDP, every 6th render frame, even when nothing changed (it must build the state to compare it), then a `gsub` copy drops `timeFrames`. Over HTTP, on every app read (10/s, 2/s on the pause menu). Each build makes new tables per section, a closure per section and `try`, and escapes every string and key with `gsub`. The map and per-player item fragments are already cached.
- **Measured** (stub, 2,708-byte state): per answer **71,793 B, 2,235 calls (293 `encodeInto`, 125 pcalls, 359 API)**, 269 us desktop including socket work; about **718 KB/s** at 10/s.
- **Suspected:** the real state is larger (map rooms, items, leftovers), so the per-answer cost is higher. About's "Mod: x ms a state" already reports it; after P2 it has sub-millisecond resolution.
- **Fix** (only if the Thor shows `avgMs` >= 0.5 or `maxMs` >= 2 with P2's clock): cache escaped key strings; skip `gsub` for strings with nothing to escape; reuse the output buffer with an explicit length; in `serveUdp` cut the `timeFrames` number out by position; cache more fragments by cheap signatures (floor, chances). The 10/s rate stays.
- **Risk:** medium. The JSON must stay byte-identical.

**Proposed ticket P6 Cheaper state encoding** `needs evidence` (Thor `avgMs`/`maxMs` from P2)
- **Agent:** schoolbag-builder (Sonnet medium). Mod only. Verifier: yes (protocol output).
- **Objective:** the same bytes with less work and garbage per answer.
- **Constraints:** output byte-identical for the same state tables; new code in functions; protocol unchanged; no rate change.
- **Acceptance:** for 20 stubbed states (single, J&E, Unknown, Lost, Keeper, shop, cursed, dead) the new output equals the old encoder's byte for byte; `check_net.lua`, `check_mod.py` and `schema.py` pass; `tests/perf_probe.lua` answer allocation <= 40 KB (was 71.8 KB); Thor `avgMs` recorded before and after.
- **Paths:** `mod/schoolbag/main.lua` (`fast`, `buildState`, `net.serveUdp`).

### F3 Top-screen hearts and J&E corners rebuilt every render frame
- **Where:** in the `twins` block, `drawTopHearts` and `drawCorner`, with `healthInfo`, `heartRow`, `shieldsInfo`, `hudShift`, `drawHeart` and `activesInfo` (J&E). Also `updateGameHud` (`craftingPreviewShowing`, `coopRun` calling `humanCount`, `setGameHud`), all from `MC_POST_RENDER`.
- **Why it costs:** every render frame (60/s, including while paused) while the HUD is hidden, the mod re-reads health (about 11 API calls plus a `try` per optional call and per bone-heart slot), builds new row tables, makes a new `Vector` and `Color` per heart, and rechecks co-op and crafting with `try` closures. Health can only change on a game update (30/s); positions change only with screen size or HUD Offset.
- **Measured** (stub): render with 9 hearts and "x1": **7,104 B, 274 calls, 30 pcalls, 10 draws**. With hearts off (Unknown): 1,007 B, 123 calls, 21 pcalls. So **the hearts cost about 6.1 KB, about 150 calls and 9 pcalls per frame**, about 366 KB/s. The rest of the HUD-hidden render path is 1,007 B against 317 B with the HUD shown (about 0.7 KB/frame from `updateGameHud` and the stand-ins' early checks). J&E render: **14,938 B, 495 calls, 40 pcalls, 26 draws**. The draws themselves are needed.
- **Fix:** build the row (and J&E actives) once per game update keyed on `game:GetFrameCount()`; cache slot position `Vector`s keyed on screen size, HUD Offset and row length; use one shared white `Color` and one `KColor`; replace `try(function ...)` around always-present calls with `pcall(method, obj)`; compute co-op and crafting-preview once per update.
- **Risk:** low to medium. Health changed while paused (debug console) shows on unpausing. The fix assumes Isaac copies `Sprite.Color` and `Sprite.Scale` on assignment, as in normal Isaac modding; the tests confirm draws are unchanged. H3 rewrites `drawTopHearts` (5x, two rows, `?` heart, ghost form, a possible 0.5 s fade); a fade must stay per render frame.

**Proposed ticket P5 Hearts and render path once per update** `open`, after H3 (same function), or folded into H3 if Sean prefers one pass
- **Agent:** schoolbag-builder (Sonnet medium). Mod only.
- **Objective:** the same top-screen hearts, J&E corners and HUD hiding with far less work per render frame.
- **Constraints:** no change to what is drawn, where, in which frame or colour; fades and animations stay per render frame; new code in functions.
- **Acceptance:** `check_hearts.lua`, `check_twins.lua`, `check_hud.lua` and `check_banners.lua` pass unchanged (same draw calls, positions, animations, colours, scale); `tests/perf_probe.lua` in game-loop mode (one update, two renders), HUD hidden: **single-player render <= 3,500 B and <= 180 calls per frame on average (was 7,104 B / 274)**; **J&E <= 7,000 B (was 14,938)**; numbers reported.
- **Paths:** `mod/schoolbag/main.lua` (the `twins` block, `updateGameHud`, `MC_POST_RENDER`/`MC_POST_UPDATE`).

### F4 The pickup-order scan does every item in one update
- **Where:** `MC_POST_UPDATE` runs `if game:GetFrameCount() % SCAN_EVERY == 0 then scanAllPlayers()`, which calls `scanItems`: one `GetCollectibleNum` per known collectible, per player.
- **Why it costs:** 3 times a second, app or no app, the whole item list is checked in one update: a spike frame.
- **Measured** (stub, 628 known ids): a scanning update is **1,487 calls (719 API, 713 C) against 221 (88 API)**, so +631 API calls, 110 us against 14 us desktop. J&E: **2,845 calls (1,381 API)**, 195 us.
- **Suspected:** with the real game's 700-plus items, each call crossing into C++ under x86 translation, this is the mod's largest single-frame spike. P2's `scanMaxMs` gives the Thor number.
- **Fix:** spread the same work over the 10 updates: each update checks the next tenth of the list (about 63 ids per player), so a full pass still completes every 10 updates. The full scan at run start or continue stays whole.
- **Risk:** low. Two items picked up within the same third of a second may be ordered by which tenth saw them, not by id; both orders are arbitrary today.

**Proposed ticket P4 Spread the pickup-order scan** `open`
- **Agent:** schoolbag-builder (Sonnet medium). Mod only.
- **Objective:** the same pickup order with no spike update.
- **Constraints:** same order rules; a full pass every 10 updates; saves and `/state` unchanged; new code in functions.
- **Acceptance:** `check_mod.py` (pickup order, reorder, continue), `check_bag.lua` and every other mod check pass; `tests/perf_probe.lua` over 50 updates: **the most API calls in any one update <= 170 single player (was 719) and <= 260 J&E (was 1,381)**; a new check: an item added is in the order within 10 updates.
- **Paths:** `mod/schoolbag/main.lua` (`scanItems`, `scanAllPlayers`, `MC_POST_UPDATE`).

### F5 The boss scan lists every entity in the room, every update
- **Where:** `MC_POST_UPDATE` calls `pcall(scanBosses)`, which uses `Isaac.GetRoomEntities()` and `IsBoss` on each entity. `boss.hp` and `boss.max` are read only by `drawBossBar`, which draws only while the HUD is hidden.
- **Why it costs:** every update, app or no app, the game hands back a new table with every entity in the room and the mod checks each one.
- **Measured** (stub, per update): 40 entities: 3,285 B and 221 calls; **300 entities: 10,453 B and 741 calls (+260 API)**.
- **Suspected:** each real entity is also a new userdata.
- **Fix:** scan only while the mod hides the HUD (`SchoolbagHudHidden`); otherwise set `boss.hp, boss.max = 0, 0`. An optional later gate needing a Thor check: skip when `room:GetAliveBossesCount()` is 0.
- **Risk:** low. The bar appears up to one update (33 ms) after the HUD hides.

**Proposed ticket P7 Boss scan only while the HUD is hidden** `open`
- **Agent:** schoolbag-mechanical (Sonnet low).
- **Change:** in `mod/schoolbag/main.lua`'s `MC_POST_UPDATE` callback, call `scanBosses` only when `SchoolbagHudHidden` is true; otherwise set `boss.hp, boss.max = 0, 0`.
- **Constraints:** nothing else changes. If `check_banners.lua`'s boss-bar case fails only because it fires an update before the HUD hides, add one update to the test.
- **Acceptance:** every mod check passes; `tests/perf_probe.lua` (if present) with the HUD kept: update allocation at 300 entities equals the 40-entity figure.

### F6 Sockets polled every render frame
- **Where:** `serve()` from `MC_POST_RENDER`: `server:accept()` up to 4 times until it returns nothing, receive/send for each open client, and `udp:receivefrom()` in `net.serveUdp`.
- **Why it might cost:** at least two non-blocking socket calls per frame (60/s), in every run with `--luadebug`, app or no app. In GameNative they go through Wine's Winsock to Android's kernel as translated x86 code.
- **Suspected**, no Thor number. On the stub the whole HUD-shown render, including `serve()` with no client, is 317 B, 55 calls, 4 us; the stub's sockets are native Linux, so that says nothing about Wine.
- **Fix** (only if Thor config B against A shows a CPU or frame-time cost): with no client connected and no app hello in the last 3 s, check `accept` and `receivefrom` every 4th render frame; keep per-frame checks while connected.
- **Risk:** low to medium. First contact is up to about 67 ms later.

**Proposed ticket P8 Idle socket polling every 4th frame** `needs evidence` (Thor B against A)
- **Agent:** schoolbag-builder (Sonnet medium). Mod. Verifier: yes (protocol timing).
- **Constraints:** no protocol change; app reconnection and `/watch` still work; new code in functions.
- **Acceptance:** `check_net.lua` and `check_mod.py` pass; a check shows a new client is answered within 4 render frames when idle and every frame while connected; Thor B against A recorded before and after.

### F7 Save file written on the game thread at room changes
- **Where:** `saveRun`: from `MC_POST_NEW_ROOM` when `leftovers.dirty`, from `MC_POST_NEW_LEVEL`, and from `MC_POST_UPDATE` when a Tainted Cain bag changed. `json.encode` then `mod:SaveData` writes the file synchronously.
- **Suspected:** a few ms at most, mostly during the room-transition fade where the game pauses anyway. Not measured; P2's `saveMaxMs` times it.
- **Fix:** none proposed until the Thor number exists.

### F8 App redraw rate and cost, gamma pass, running beside GameNative, battery
- **Where:** `HudView` (`apply`, `schedule`, `onDraw`, `drawFloor`) and `CanvasPainter`.
- **What the code does:**
  - The view is redrawn when the state's text changes (ignoring `timeFrames` and `perf`), when the run clock's second changes, on a tap, every 30 s for the pixel shift, and while something animates (`ui.wake`): 16 ms during moves, pops, floor fades and pocket switches; 33 ms during run start and end; 66 ms for the ghost bob after a death; 167 ms for the welcome drawings.
  - The mod pushes over UDP only when the state changes, plus a 1/s heartbeat, so a quiet room is **about 1 redraw a second** (from the code).
  - Each redraw draws the whole view: one full-screen floor bitmap, then the parchment, tabs and map.
  - With the game's Gamma not 1.0 (API 33+), every redraw also runs a full-view shader pass. The Dec 5 handoff already lists this as unmeasured on the Thor.
  - `Json.parse` and the noise regex run on the poller thread at background priority. The UI thread and RenderThread run at normal priority and share the GPU with GameNative.
  - The bottom screen stays lit in a run and for 5 minutes after (`setKeepScreenOn`, no wake lock).
- **Suspected:** small CPU and GPU cost at about 1 redraw a second, more during animations. The dominant battery cost is likely the lit bottom screen itself. No Thor numbers exist.
- **Fix:** none proposed until the Thor numbers below exist.

### F9 Tilted second pocket item drawn one pixel at a time
- **Where:** `Switch.drawTilted` (called from `Hud.java` around lines 1122 and 1174) and `CanvasPainter.spritePart`/`sprite`/`bitmap`/`mask`/`applyBright`.
- **Why it costs:** on every redraw with two pocket items, the tilted second item is one `drawBitmap` per opaque art pixel (each a z x z block); a 16x24 card would be up to 384 draws. Each `sprite`/`spritePart` call also builds `"sheets/" + name` and takes the bitmaps lock. `mask()` makes a new `PorterDuffXfermode` per call. `applyBright()` makes a new `ColorMatrixColorFilter` each time a dimmed brightness is set or restored.
- **Suspected cost.** Counts are from the code; nothing was timed.
- **Fix:** cache the rotated art as one Bitmap per (art part, tilt), drawn once with filtering off at zoom z (pixel-identical); resolve region to Bitmap once after preload; keep one `Xfermode`; cache filters per brightness value.
- **Risk:** low to medium. The `Painter` interface gains a method (`DesktopPainter` too). `CanvasPainter`'s output can only be checked on the Thor.

**Proposed ticket P9 One draw for the tilted pocket item; fewer painter allocations** `needs evidence` (Thor app frame times with two pocket items against one)
- **Agent:** schoolbag-builder (Sonnet medium). App only.
- **Constraints:** no look change; `core` stays Android-free; versions and CHANGELOG per CLAUDE.md.
- **Acceptance:** `SwitchStills`/`Render` stills for states with two pocket items (a card, a pill, a rune) pixel-identical before and after with `DesktopPainter`; a counting `Painter` in a check shows painter calls per frame for those states fall by at least (opaque pixels - 1); `StyleCheck` and every off-device check pass; a Thor checklist line: a screenshot of two pocket items before and after, identical, and `gfxinfo` before and after.

### F10 First search of a new active pair
- **Where:** `Hud.pairSpot` calls `Switch.primarySpot` (two actives with the Schoolbag item). `Switch.tuck` handles two pocket items and `Trinkets.tuck` two trinkets. Results are cached in static maps per pair, computed inside `onDraw` on the app's UI thread the first time a pair shows.
- **Measured** (the algorithm alone, synthetic disc masks, desktop JVM):

| Masks | First call | Warm best | JIT off (`-Xint`, like code ART hasn't compiled) |
|---|---|---|---|
| 28 and 28 px | 17.6 ms | 1.96 ms | 59.0 ms |
| 32 and 32 px | 43.8 ms | 2.75 ms | 80.7 ms |
| 20 and 32 px | 16.1 ms | 3.34 ms | n/a |

  The checklist's 74 ms cold / 6 ms warm (desktop, real art) fits this. Most of the cold cost is code running uncompiled, not loading the art.
- **Suspected:** `build.gradle` ships no baseline profile, so on the Thor the first searches after install or update likely run uncompiled: tens of ms, once per new pair per app session, on the app's thread, not the game's. Isaac could only feel it as CPU sharing for that moment; the bottom screen may miss a few frames during the swap.
- **Fix:** compute new pairs on the poller thread (background priority) before handing the state to the UI thread, with thread-safe caches; or ship a baseline profile.
- **Risk:** medium (threading).

**Proposed ticket P10 New-pair search off the UI thread** `needs evidence` (P2's logcat ms on the Thor, and the game's frame times at that moment)
- **Agent:** schoolbag-builder (Sonnet medium); schoolbag-architect first if the threading design isn't obvious. App only.
- **Constraints:** identical placements; no look change; caches thread-safe (`CanvasPainter.bounds` too); `core` stays Android-free.
- **Acceptance:** `SpotCheck`, `SwitchStills` and the other off-device checks pass with identical placements; on the Thor, logcat shows the search on the poller thread and `gfxinfo` shows no app frame over 32 ms when a new pair appears.

## Measurements only the Thor can give

**Setup, once:**
- On the Thor, turn on Developer options and USB debugging. On a PC with Android platform-tools, check that `adb devices` lists the Thor.
- With Isaac running in GameNative, run `adb shell dumpsys SurfaceFlinger --list` and copy the game's layer name exactly, including its `#number` (a `SurfaceView` line from GameNative's package). Call it `L` below.
- Use a seeded run so the scenes repeat.

**Scenes:** S1 the start room, standing still, 30 s. S2 a shop or other room with many pickups, 30 s (F1's worst case). S3 (optional) a busy fight. S4 (C only) Jacob & Esau.

**Configurations:**
- A: the mod disabled in the game's Mods menu (game restarted); the app closed.
- B: the mod on with `--luadebug`; the app force-stopped.
- C: the mod on; the app open on the bottom screen with "Hide the game's HUD" on.
- D: like C with "Hide the game's HUD" off.

Don't keep the `/watch` page open during captures: it reads `/state` twice a second itself.

1. **Frame time with and without the mod, and with and without the app** (A, B, C, D in S1 and S2). On the PC:
   ```
   L='<layer name from --list>'
   for i in $(seq 10); do
     adb shell dumpsys SurfaceFlinger --latency-clear
     sleep 2
     adb shell "dumpsys SurfaceFlinger --latency '$L'"
   done | awk 'NF==1 { p=0; next } NF==3 && $2>0 && $2<9e18 { if (p) { d=($2-p)/1e6; n++; s+=d; if (d>m) m=d; if (d>20) j++ } p=$2 }
     END { printf "%d frames, average %.2f ms, worst %.2f ms, slower than 20 ms: %d\n", n, s/n, m, j }'
   ```
   The game is probably held to 60 fps, so the average may not move. Compare the worst frame and the count over 20 ms, and add CPU use: during the same 30 s run `adb shell top -b -d 5 -n 7 -m 15` and average the last 6 `%CPU` values for the GameNative and Wine processes (names with wine, box64 or isaac) and for `io.github.seandettmann.schoolbag`.
   - B against A is the mod's own cost (F1, F4, F5, F6).
   - D against B is answering the app plus the app running beside the game.
   - C against D is the stand-ins (F3), minus the game's own HUD, which C doesn't draw.
2. **`/watch` timings** (C and D, S1 and S2): open the app's About page and wait at least 10 s (5-second windows). Note "Mod: x ms a state, worst y, worst frame z" and "Reading the mod over ...". Without the app (B), open `http://127.0.0.1:8089/watch` in the Thor's browser and note `perf` in Full state. Before P2 these are server-only, with a clock suspected to tick in whole ms (F0). After P2, also note `renderAvgMs`/`renderMaxMs`, `drawAvgMs`/`drawMaxMs`, `updateAvgMs`/`updateMaxMs`, `scanMaxMs`, `leftoversMaxMs`, `saveMaxMs` and `luaKb`. P6 starts if `avgMs` >= 0.5 or `maxMs` >= 2.
3. **Per-frame draw cost.**
   - Mod: the hearts and J&E corners can only be timed after P2: `drawAvgMs`/`drawMaxMs` in C, S1 and S4. Before P2, use C against D from item 1.
   - App: About's "Drawing: N frames in the last minute, X ms each" is UI-thread time only. In C, S1, also run `adb shell dumpsys gfxinfo io.github.seandettmann.schoolbag reset`, play 60 s, then `adb shell dumpsys gfxinfo io.github.seandettmann.schoolbag | grep -E "Total frames|Janky|percentile"` (includes RenderThread and GPU). A quiet room should be about 60 frames a minute (F8); much more means the state changes when it shouldn't.
   - Repeat with two pocket items (F9), and with the game's Gamma at 1.0 and then 1.5 (the gamma pass, F8).
4. **First-search cost of a new active pair** (C).
   - Force-stop the app (Settings, Apps, Schoolbag) and reopen it.
   - Start the run and get the Schoolbag item and two actives not yet seen together; with the debug console on, for example `giveitem c534`, `giveitem c105`, `giveitem c45`.
   - Just before the second active arrives, run `adb shell dumpsys gfxinfo io.github.seandettmann.schoolbag reset`.
   - Within 2 s after it arrives:
     ```
     adb shell dumpsys gfxinfo io.github.seandettmann.schoolbag framestats | awk -F, '/^Flags/ { for (i=1;i<=NF;i++) c[$i]=i; next } c["IntendedVsync"] && NF>10 && $1==0 { d=($c["FrameCompleted"]-$c["IntendedVsync"])/1e6; if (d>m) m=d } END { printf "worst app frame %.1f ms\n", m }'
     ```
   - Run item 1's SurfaceFlinger capture across the same moment to see whether the top screen hitched.
   - Repeat with the same pair (cached, warm) and with another new pair in the same session (new pair, compiled code).
   - After P2, `adb logcat -s Schoolbag` gives the search's own ms. P10 starts if the top screen shows a slow frame at that moment, or the app frame is over 32 ms.
5. **Battery and heat** (A against C). Run 20 minutes each, same brightness, performance mode and route. At the start and end run `adb shell dumpsys battery | grep -E "level|temperature"` (temperature is in tenths of a degree C).
