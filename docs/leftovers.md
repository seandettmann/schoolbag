# Leftovers on the map (spec for T2, T3, T4)

Designed Dec 4 2026 by schoolbag-architect for ticket T1. Mod 0.4.0 and app 0.4.0. No `protocol` bump. (0.5.0: the Room tab named below is gone, the Notes tab replaced it; the map marks are unchanged.)

**Sean's answers (Dec 4):** yes to mirror world (only the current world's leftovers), yes to shop items on the map without shop pickups, yes to Curse of the Lost showing nothing; and machines show until paid off.

## 1. Decision

While the player is in an on-map room, the mod scans its pickups on every game update and keeps the result as that room's record: what is still lying there. A room's record only changes while the player is inside it, so it always holds the last thing the player saw there, and taking, blowing up or re-rolling something shows up within one update. Records are kept per floor and per dimension (the mirror world has its own), saved with the run whenever one changes (on the next room change and on exit), and wiped when the floor changes.

They go out as one new field on rooms the map already sends: `map.rooms[].left`. Pedestal items are sent by ID, with the same blind and unknown rules as `room.pedestals`. Everything else is a count per kind. The app draws marks inside each room's box on a 2x2 grid: the item's own picture for pedestals, the game's minimap icons for everything else.

## 2. Spec

### 2.1 What counts

| Kind (JSON key) | Counted when | Not counted |
|---|---|---|
| `items[]` | Collectible pedestal (variant 100) with SubType > 0. **Includes items for sale** (shops, Tainted Keeper, library). | Empty pedestals (SubType 0) |
| `chests` | Variants 50-58, 60 and 360 with SubType ~= 0 (closed). Grab bags (69) count here too. | Opened chests (SubType 0), big chest 340, Mom's chest 390 |
| `trinkets` | Variant 350 | |
| `cards` | Variant 300 (cards, runes, soul stones; never their ID) | |
| `pills` | Variant 70 (never colour or effect) | |
| `hearts` | Variant 10, any subtype | |
| `batteries` | Variant 90 | |
| `keys` | Variant 30 | |
| `bombs` | Variant 40 | Troll bombs: SubType 3, 5, 6 |
| `coins` | Variant 20 (pickups, not their value) | |
| `machines` | A slot entity (EntityType 6, `ENTITY_SLOT`) that still exists, of variant: slot machine 1, blood donation 2, fortune teller 3, beggar 4, devil beggar 5, shell game 6, key master 7, bomb bum 9, battery bum 13, hell game 15, crane game 16, rotten beggar 18. **Sean, Dec 4: machines show until they're paid off**, meaning until they break or the beggar leaves, which removes the entity. | Shop machines that never pay off: donation machine 8, restock machine 10, greed donation machine 11. Also left out: Mom's dressing table 12, confessional 17, Isaac 14. |

Never recorded:
- Anything that isn't a pedestal and has `Price ~= 0` (shop stock, devil-priced pickups).
- Pickups whose sprite `IsPlaying("Collect")` (just taken, still animating).
- Entities that are dead or no longer exist.
- Poop pickups, trophies and beds.
- Machines and beggars that have been paid off: the game removes them (or they stop being a slot entity), so the next scan drops them. T2 must check on the Thor that a broken machine really disappears from `FindByType(ENTITY_SLOT)`; if it leaves a husk, test its sprite state (`GetSprite():GetAnimation()`).

### 2.2 JSON (additive)

`map.rooms[].left` appears only on rooms that are in `map.rooms`, have a record, and have something left:

```json
{ "index": 45, "shape": 1, "type": 4, "visited": true, "clear": true, "display": 5,
  "left": { "items": [ {"id": 118}, {"blind": true}, {"id": 33, "known": false, "group": 1} ],
            "chests": 1, "coins": 3, "keys": 1, "machines": 1 } }
```

- `items[]`: at most 8, in the order `roomInfo` uses (rows of 40 units, then x).
  - `id`, plus `known: false` under the same rule as `pedestals[].known`. Work `known` out when the map is encoded, not when the room is recorded.
  - `blind: true` and **no `id`** when the pedestal was blind when recorded. Blind items are stored without their ID, even in the save.
  - `group` only when it isn't 0.
  - No names, no prices.
- Counts: only the kinds above that aren't zero, each capped at 99. `items` is left out when empty.
- Spoiler safety: a record only exists for a room the player stood in, and is only attached to rooms `mapInfo` already sends. Under Curse of the Lost `rooms` is empty, so nothing is sent.

### 2.3 Mod (`mod/schoolbag/main.lua`)

**New local.** Add exactly one main-chunk local, right after the `run` table (line ~145): `local leftovers = {}`. Fill it after `roomInfo` (line ~956) with `;(function() local L = leftovers ... end)()`. All constants and helpers stay inside that closure; use `enum(...)` for the PickupVariant numbers.

**Functions:**
- `L.reset()`: clears `records`, `sigs` and `key`, sets `dirty = false` and `stamp = L.stampNow()`.
- `L.stampNow()`: `table.concat({stage, stageType, try(level:IsAscent) and 1 or 0, try(level:GetDungeonPlacementSeed) or 0}, ":")`.
- `L.newLevel()`: if `L.stampNow() ~= L.stamp`, call `L.reset()`. Comparing stamps gives the same result whichever order the game fires NEW_LEVEL and GAME_STARTED on a continue.
- `L.newRoom()`:
  1. `desc = level:GetCurrentRoomDesc()`. If `desc.SafeGridIndex < 0` (devil, angel, crawlspace, black market, other off-map rooms), set `L.key = nil`.
  2. Otherwise work out the dimension as isaacscript-common does: `cur = GetPtrHash(level:GetRoomByIdx(idx, -1))`, then for `d = 0..2` the first `d` where `GetPtrHash(level:GetRoomByIdx(idx, d)) == cur`. Fall back to 0.
  3. Set `L.dim = d` and `L.key = d .. ":" .. idx`.
- `L.scan()` (every MC_POST_UPDATE, when `L.key` is set):
  1. One `Isaac.FindByType(K.ENTITY_PICKUP, -1, -1, false, false)`, classify per 2.1. Blind items use `pedestalIsBlind(pickup, level:GetCurses())`.
  2. Build a signature string (item IDs, `?` for blind, groups, counts).
  3. If it differs from `L.sigs[key]`: store the record (`{items = {...}, counts = {...}}`, or nil when empty), call `fast.mapChanged()` and set `L.dirty = true`.
- `L.forRoom(index)`: returns the 2.2 table for `L.dim .. ":" .. index`, or nil.
- `L.saveData()`: returns `{stamp = L.stamp, rooms = L.records}`.
- `L.loadData(t)`: only when `t.stamp == L.stampNow()`. Check every type. Drop entries that aren't numbers or booleans. Rebuild `sigs`.

**Wiring:**
- `resetRun()`: `leftovers.reset()`.
- `saveRun()`: `data.left = leftovers.saveData()`, then `leftovers.dirty = false`.
- `loadRun()`: inside the existing `data.seed == seed` check, `pcall(leftovers.loadData, data.left)`.
- MC_POST_NEW_ROOM: `pcall(leftovers.newRoom)`, then `if run.inRun and leftovers.dirty then saveRun() end`.
- MC_POST_NEW_LEVEL: `pcall(leftovers.newLevel)` **before** its `saveRun()`.
- MC_POST_UPDATE, inside `if run.inRun`: `pcall(leftovers.scan)`, with `logOnce` on failure.
- MC_PRE_GAME_EXIT: no change (it already saves; the last update's scan is current).
- MC_POST_GAME_STARTED: after `loadRun`, `pcall(leftovers.newRoom)` so the key is set on continue.
- `mapInfo(level, curses)` becomes `mapInfo(level, curses, leftFor)`; set `left = leftFor and leftFor(d.SafeGridIndex)` on each room. `buildState` passes `leftovers.forRoom`.
- `/watch`: one line built from `map.rooms[].left`, e.g. `left: 45: #118 ? chests1 coins3 · 58: keys1`, or `left: none`.
- `VERSION = "0.4.0"`.

**Must not change:** the `room` section, existing save fields (`order`, `bags`, `seed`), the bag logic, the map's existing fields, or how often the map cache rebuilds.

**Vanilla API relied on:**
- Certain: `FindByType`, `Price`, `OptionsPickupIndex`, `IsBlind` (already used), `Exists`, `IsDead`, `GetSprite():IsPlaying`, `GetPtrHash`, `GetCurrentRoomDesc`; chest SubType 0 = opened; troll bomb subtypes 3, 5, 6.
- Confident: `Level:GetRoomByIdx(idx, dimension)` (isaac-typescript-definitions list a `dimension` parameter defaulting to CURRENT).
- Likely, wrapped in `try`: `Level:GetDungeonPlacementSeed` and `Level:IsAscent` (the stamp falls back to stage:stageType); the `"Collect"` animation name (without it, a pickup taken in the same update as walking out could linger in the record).

### 2.4 App (`core/TabMap.java`, `rooms()`)

**Marks for a room**, in this order:
1. One per entry in `items` (`p.picture("items", id, ...)`; blind uses `c_question`). `known: false` still shows the picture, as the Room tab does.
2. One per kind present, in this order: machines, chests, trinkets, cards, pills, hearts, batteries, keys, bombs, coins.

Counts are not drawn.

**Slots.** Split the room's box (`bw x bh`) into 2x2 quadrants: top-left, top-right, bottom-left, bottom-right. For L shapes, skip the quadrant missing from `CELLS[drawShape]` (after the mirror swap).

**Layout** (0.4.5, T43, `MapMarks.place`; the first version of this section used the slots for every room):
- No marks: unchanged. A room that shows a type icon: the icon as ever and one red badge (`Style.MAP_BADGE`) in its last corner; no grid.
- The lit box of a room ends at column 8 (16 for a wide room), exclusive, so its centre is the bright fill's centre (the shade band along the left and top edge is not counted).
- **One mark:** centred in the lit box at a type icon's size (62% of one cell: 4x at map zoom 6; in a 2x2 room 62% of the lit box, 6x). In an L, midway between its outer and inner corner: game pixel (12, 10.5) with the notch top-left, turned and mirrored for the others.
- **2 or 3 marks in a 1x2, 2x1 or 2x2 room, or 2 in a 1x1 room:** the grid (columns by rows) with the biggest whole-number zoom, one game pixel between marks, centred in the lit box; of equal zooms the one with fewer cells. 3 in a 2x2 room is two over one, the third centred under them.
- **3 in a 1x1 room:** two over one at the slot size, the third centred under them.
- **An L with 2 or more:** the corner cell first (the one with both legs beside it), then the legs in reading order (top leg, then the left leg), each in its cell's slot; with 4 or more the last slot is the "+".
- **Anything else** (4 or 6 marks in any other room): the 2x2 slots in reading order, a "+" in the last when they don't all fit (two light rects with a dark edge, about half the slot).
- Sizing in a slot: fit each mark's visible bounds (`regionBounds` / `pictureBounds`) to 80% of `min(slotW, slotH)`; integer zoom when it's 1 or more, otherwise the float. Centre it in its slot. Nothing leaves the room's lit area.

**Icons:** `i-machine` (see below), `i-chest`, `i-trinket`, `i-card` (or `i-rune` if no card icon), `i-pill`, `i-heart`, `i-battery`, `i-key`, `i-bomb`, `i-coin`.
- First step of T3: list the `i-*` names in the bundle's `regions.json` and map the kinds to the real names.
- **`machines` has no known game minimap icon.** The art is the slot machines' sprites from the game's files (probably under `gfx/items/slots`, not yet in the art repo's `extraction/`; Sean would need to add them, or T3 finds them). Until then T3 draws machines with a plain fallback mark (a small ink coin-slot rectangle, drawn in code, like the gear) and notes it. Never put game art in this repo.
- A kind with no game minimap icon is left out and noted in the PR. No new art is drawn; any new cut goes into `schoolbag-art` first.

Unchanged: Room tab, strip, twins layout (it uses the same `rooms()`), mirror flip. No legend and no tap (taps go through the focus hand-back, so they aren't cheap).

**Versions:** `versionName` 0.4.0 in `app/build.gradle`, and a new CHANGELOG section.

## 3. Acceptance criteria

**Lua: new `tests/check_leftovers.lua`** in the style of `check_bag.lua`. Extend `tests/stub_isaac.lua`: `W.pickups` entries `{variant, subtype, x, y, price, collecting, group}`; `GetRoomByIdx(idx, d)` per dimension; `GetPtrHash`; `GetDungeonPlacementSeed`; `IsAscent`; sprite `IsPlaying`. Checks:
1. Room 45 has: item 118, 3 coins, a key, a troll bomb, an open chest, a closed locked chest, and a heart priced 3. Its `left` is exactly `{items:[{id:118}], coins:3, keys:1, chests:1}`.
2. A coin that is collecting isn't counted. After everything is removed, `left` is gone.
3. After moving to room 58, room 45's record stays and room 58 is live.
4. Under Curse of the Blind: `{blind:true}`, and `"id":118` appears nowhere in the encoded state.
5. `known:false` for an item the collection doesn't know; it disappears once the collection knows it, without re-entering the room.
6. `group` is present only when not 0. Twelve items send 8. A count stops at 99.
7. A dimension-1 record at index 45 doesn't show in dimension 0, and the reverse.
8. Off-map rooms (SafeGridIndex -1) record nothing. A recorded room not in `map.rooms` sends nothing. Curse of the Lost sends nothing.
9. Saving and loading: `SaveData` holds `left` after a room change; continuing (GAME_STARTED true, same seed and stamp) restores the records; a different stamp or seed restores nothing; NEW_LEVEL with a new stamp clears them.
10. The existing `tests/check_*.lua` and `check_mod.py` still pass (the main chunk loads under lua5.3).

**Mock.** `tools/mock_server.py` scenarios:
- `leftovers`: base map plus a treasure room `T` (current) with one item; a shop `$` with two items; a plain room with a single item; a plain room with 5 kinds; a boss room `B` with an item and a blind pedestal.
- `leftovers_big`: 13 columns wide (zoom <= 6), with a 2x2 room and an L shape (shape 9) with marks.
- `leftovers_mirror`: `leftovers_big` with `mirrored: true`.

`tests/schema.py` checks `left`: counts are ints, items have an int `id` or `blind:true`, a blind item has no `id`. `check_mock.py` passes.

**Render** (Map tab, state from each scenario):
- R1 `leftovers`: treasure icon top-left with the item top-right; the single item centred at icon size; the 5-kind room shows 3 marks plus "+"; the boss room shows icon, item and "?".
- R2 `leftovers_big`: every mark inside its room's box; the L shape's missing quadrant is empty.
- R3 `leftovers_mirror`: marks move with the flipped rooms.
- R4 a Jacob & Esau state with `left`: same marks.
- R5 normal state (no `left`): pixel-identical to the 0.3.0 Render.

**`/watch`:** the `left:` line matches the map in every case above.

**Thor only** (T4 lists these for Sean):
- Leave a treasure item, check the map.
- Take a coin at the doorway and walk out: the mark is gone.
- Leave the shop with an item unbought.
- Blow open a chest from outside its pickup range.
- Save and quit, then continue: marks still there.
- Downpour II mirror world.
- A floor with Curse of the Blind.
- `perf.frameMaxMs` and `avgMs` stay within 0.2 ms of 0.3.x in a room with 30+ pickups.

## 4. Tickets

- **T2 Mod**, schoolbag-builder, Sonnet high: 2.2, 2.3, `check_leftovers.lua`, the stub additions, `docs/protocol.md` edits (map table, plus a spoiler-rules bullet: "leftovers only for rooms the player was in; blind items without `id`"), `schema.py`.
- **T3 App**, schoolbag-builder, Sonnet high: 2.4, the mock scenarios, Render R1-R5. It can start on the mock as soon as this spec is accepted, since the JSON is fixed here; only the Thor pass needs T2.
- **T4 Verify**, schoolbag-verifier, Sonnet medium: everything in section 3, and writes the Thor checklist.

## 5. Risks and open questions for Sean

1. **Mirror world:** the map shows only the leftovers of the world you're in; the normal world's reappear when you step back out. OK?
2. **Shops:** items for sale show on the map; shop pickups (hearts, bombs...) don't. OK?
3. **Not shown:** devil and angel rooms, crawlspaces and the black market aren't map cells. **Decided (Sean, Dec 4):** machines and beggars do show, until paid off (they break or leave).
4. **Curse of the Lost:** nothing is shown, as in the game. A text list could be a later ticket.
5. **Readability:** at 4x (The Void) a slot is about 16 px. Needs the Thor check; a follow-up could drop pickup marks below some zoom.
6. **Icons:** the game's minimap sheet probably has pickup icons (the bundle already has `i-rune`), but the exact names weren't confirmed. T3 checks first.
7. **Stale records:** Glowing Hourglass and Forget Me Now can leave a record stale until the room is visited again. A `luamod` reload mid-run loses the floor's records.
8. **Disk writes:** the mod saves on each room change where something changed, as the bag does.
