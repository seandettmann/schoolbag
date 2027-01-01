# Stat log: what the mod records and sends (T214)

Spec for T215 (mod) and T216 (app). Written Jan 1 2027 against 629811c. Nothing here has been run, in the stub or in the game. **(U)** = unconfirmed in the real game, covered by the Thor list.

## 1. Decision

- Each update the mod compares the six stats with the last update's. When one moves, it looks for a cause close in time and writes a row. Rows hold differences only.
- **Invariant:** `start` + the sum of the counted rows = the stats the log has explained. Anything not yet explained waits at most 12 updates (0.4 s), then becomes a row whatever happens, so the receipt always adds up.
- One-room effects need no item list. A use (active, card, pill) makes a normal, counted row. When a later move exactly undoes it, that row turns grey and stops counting.
- It is sent as `players[].statLog`, encoded only when a row changes. Additive; `protocol` stays 1.

## 2. Spec for T215 (mod)

### Where
- `mod/schoolbag/main.lua`: one block, `run.statLog = (function() ... end)()`, just before the `-- Callbacks` header. It adds no main-chunk locals. Inline rather than its own file, because several tests load `main.lua` without `include`.
- Wrap every entry point in `pcall`, like `run.smelted`. On an error: `problem("stat log: ...")`, switch off for the run, send no `statLog`.

### Who gets a log
- Player index 0. If his type is 19, also his twin of type 20 (find by `GetPtrHash(GetOtherTwin())`). Nobody else: the Notes tab shows only these.
- Books are keyed by player index, except Tainted Lazarus (types 29 and 38), who has a book per type, because the flip swaps the whole inventory. `state(i)` returns the current type's book.
- **Jacob and Esau:** both books read Speed from Jacob's `MoveSpeed`, as the Notes tab does. If a move is Speed only and the player has no cause of his own, use his brother's.

### Units
Integer hundredths, `floor(x * 100 + 0.5)`, from the same formulas as `statsInfo` (tears `30 / (MaxFireDelay + 1)`, range `TearRange / 40`). Integers keep the sums exact.

### The row
```lua
{ seq = 12, kind = "item", id = 4, name = "#CRICKETS_HEAD_NAME",
  changes = { damage = 314 }, stage = 2, stageType = 0, at = 8430 }
```
- `kind`: `item`, `trinket`, `card`, `active`, `pill` (`id` is the effect), `form` (`id` is the `PlayerForm`), `penny`, `character` (`id` is the new `PlayerType`, `name` from `GetName()`), `reroll`, `none`.
- Optional: `lost = true`; `xl = true` (Curse of the Labyrinth); `color` and `horse` (pills); `times` (2 or more, merged); `over = "room"` or `"time"` (grey, not counted); `also` (up to 2 more causes, each `kind`, `id`, `name`, `lost`).
- `at` is `game.TimeCounter`. `seq` is unique per book and never reused.
- There is no new total per row. The app adds it up from `start`, since a stored total would go wrong whenever an earlier row changes.
- Internal only, not sent: room visit number, cause key, live flag.

### Noticing causes
Keep a list per player, each cause stamped with the log's own update counter. Drop entries older than 24 updates.

| Cause | Hook | Timing |
|---|---|---|
| Item picked up | `watchPickups`: when `heldItem[i]` changes away from `"<type>:<id>"` and type isn't 2 | exact (U) |
| Any other item gain or loss | `scanItems`, beside `run.formBook.change`; ignore a gain already noted from the hands | swept, up to 10 updates late |
| Trinket gained or lost | `watchPockets`: compare `before` and `counts` for `trinket<raw>` keys; mask the golden bit | exact |
| Smelted trinket | `run.smelted`'s `add` (pass it the player index) | swept |
| Active | new `MC_USE_ITEM` callback (item, rng, player, flags, slot); return nothing | exact |
| Card, pill | the existing `MC_USE_CARD` (add its player argument) and `MC_USE_PILL` | exact |
| Transformation | `run.watchForms`, where it shows the banner | exact |
| Lucky Penny | `run.watchPennies`; store the collider's `GetPtrHash` in `touched` | exact |
| Character change | the log's own tick, when `GetPlayerType()` differs (not 29 ↔ 38) | exact |

- **Pill colour:** the callback doesn't give it. In `MC_USE_PILL`, look through `pockets[i]` (still last update's) for a pill whose `GetPillEffect(colour, player)` is the effect used. Send `color` only if `IsPillIdentified(colour)` is true; else leave it out.
- Ignore causes until `run.statLog.start()` has run, so the full scan at a run's start adds none.

### Matching a move
Call `run.statLog.tick()` in `MC_POST_UPDATE` after the other watchers, before the `saveRun` line. Each update's move is handled on its own, in order:

1. **Exact cause** within 12 updates either side: the nearest. Resolve at once.
2. **Exact undo:** the move is the exact opposite of one counted use row (newest first), or of all the use rows of the room just left together. Mark them `over`: `"room"` if a new room began within 12 updates, else `"time"`. If it undoes only some of a row's stats exactly, take those stats out of the row. A `none` row undone exactly is deleted.
3. **Swept cause** seen 0 to 11 updates after the move. Wait the 11 out, so that all of them are in.
4. **Inexact undo**, only within 12 updates of a new room: use rows of the room just left whose every stat moved the opposite way. Mark them `over = "room"` and add the remainder to the newest counted row made after them, or to a `none` row if there is none. (Case: Book of Belial, then a damage multiplier picked up in the same room.)
5. **Live item** (below).
6. **`none`.**

Why 12: the item scan takes 10 updates for a full pass, plus a margin. It is short enough that two pickups can't share it.

**Which items may explain a move:** the item's or trinket's `CacheFlags` must include every stat that moved (1 damage, 2 tears, 4 shot speed, 8 range, 16 speed, 1024 luck). If nothing qualifies, accept one with no stat flags only when it is exact and within 2 updates, because Consolation Prize has an empty cache in `items.xml`. If `CacheFlags` can't be read, accept the item.

**Several at the same distance** (the mod sees only the sum, so they share one row, the first as the main cause):
- A card or pill drops active uses with slot below 0 (the game using an item for the card).
- Any use drops everything else. That makes D4, D100, Void and the like one row.
- A character change drops item and trinket changes.
- Transformations other than Spun (5) count only if nothing else is left.
- Order: gains, Spun, losses. Up to 3 causes: main plus `also`. More than 3, with both gains and losses, is `reroll` (Tainted Eden, Missing No., a dice room). Otherwise keep the first 3.

### Keeping the log short
- A second move from the same cause event adds to its row.
- **Same cause again** (same kind, id and `lost`) as the newest row, same floor, both counted: add to it, `times` + 1. Two neighbouring `over` rows of the same cause on the same floor also become one: keep the newer numbers, `times` + 1.
- **`none`** merges into the newest row if that is also `none` on the same floor, without `times`. Any row that reaches zero in every stat is deleted.
- **Live items** change their stats by themselves. Each has one row, updated where it stands and deleted at zero. Candidates are the held ones whose stats cover the move. With 2 or 3 candidates, one shared row names them all; with more, use `none`.

| Stats | Live items |
|---|---|
| damage | 109, 157, 373, 411, 415, 417, 493, 621, 694; trinkets 40, 58, 80 |
| damage + speed | 122, 569 |
| damage + tears | 543, 651 |
| damage + luck | 588 |
| tears | 368, 549, 560, 567, 589 |
| speed | 299, 497, 594 |
| speed + tears | 695 |
| damage + speed + range | 716 |
| damage + tears + speed + range | 407 |
| luck | trinket 145 |
| all six | 671, 686; trinkets 100, 101 |

  Items come from `run.players[i + 1].counts`, trinkets from `HasTrinket`, asked only at this step. Whether 417, 543 and 651 move the player's own stat is (U); if not, they never match.
- **The Forgotten and The Soul** (16 ↔ 17) share one book. The swap is a live `character` row: made on the first swap, updated on each one, deleted at zero. Other character changes are ordinary rows.
- **At most 60 rows a book.** Over that, delete the oldest `over` row outside the newest 10; if there is none, add the oldest row's changes to `start`, delete it and set `late = true`.

### Start, continue, late joins
- **New run:** `start` is the stats at the first tick. For the first 30 updates, a move with no cause goes into `start`, not a row.
- **Continue:** load the book. For 30 updates hold back moves with no cause. Then handle any difference between the stats and the book as one move, as if a room had just been entered, with one extra rule first: if it exactly undoes an item or trinket row of the last room visit, delete that row (the game rolled the room back).
- **No log for this run** (older mod's save, mod loaded mid-run, unreadable data): start from the stats now, `late = true`.
- **Co-op ghost:** while `IsCoopGhost()` is true, record nothing and keep the last values.

### Save data
- In `saveRun`: `data.statLog = run.statLog.save()`. In `loadRun`, inside the same-seed branch: `run.statLog.load(data.statLog)`. In `resetRun`: `reset()`. Call `start(isContinued)` after `run.formBook.start()` in `MC_POST_GAME_STARTED`, and `start(true)` in the render callback's mid-run pickup.
```lua
statLog = { ["0"] = { start = {...}, late = true, rows = [...], here = 2 }, ["0:29"] = {...} }
```
- `rows` is the cached text that is sent, spliced in with `SchoolbagFast.raw`. `here` is how many of the newest rows belong to the current room visit. Live rows are recognised again by their causes.
- Moves still waiting aren't saved; the continue step picks them up.
- On load, drop a book whose `start` lacks a whole number or any row whose `changes` aren't whole numbers under known keys; that run is then `late`.
- No extra saves. An older mod drops the field, and the run is `late` when the newer one returns.

### Cost
- With no move: `GetPlayer`, `GetPlayerType` and six field reads per logged player per update. No tables, no closures.
- Keep each row's encoded text. Rebuild a changed row's text and the joined text only when `state(i)` is asked. In `playerInfo`: `statLog = try(run.statLog.state, i)`, a `fast.raw` value.

### `/watch`
One line per logged player: `stat log: 12 rows, adds up, last: item 4 damage +3.14`. It says `OFF BY damage 0.20` when `start` plus counted rows differs from `stats` (normal for under half a second).

### `docs/protocol.md`
Add to the `players[]` table:

> | `statLog` | Additive (mod X.Y.Z; `protocol` stays 1): the run's stat changes, for player 1 and, with Jacob, for Esau; left out for everyone else and by older mods. See "The stat log" below. |

Add after "The Bag of Crafting":

> ### The stat log
>
> `{ "start": { "speed": 100, "tears": 273, "damage": 350, "range": 650, "shotSpeed": 100, "luck": 0 }, "late": true, "rows": [ ... ] }`
>
> All stat numbers here are whole hundredths. `start` plus the `changes` of every row without `over` is the player's stats, to the hundredth; a new change can take up to 12 game updates (0.4 s) to get its row, and about a second at a run's start. Use this sum, not `stats`, as the receipt's total. `late` is `true` when `start` isn't the run's own start: the mod joined late, or old rows were added into it (at most 60 are kept). `rows` is oldest first. Rows can change, merge or disappear; `seq` identifies one.
>
> | Field | Meaning |
> |---|---|
> | `seq` | The row's number, unique in this log. |
> | `kind`, `id`, `name` | The cause: `item`, `trinket`, `card`, `active`, `pill` (`id` is the `PillEffect`), `form` (`PlayerForm`), `penny` (a Lucky Penny), `character` (the new `PlayerType`), `reroll` (many items changed at once) or `none` (not known). `id` and `name` are left out where there is none. |
> | `also` | Up to two more causes (`kind`, `id`, `name`, `lost`) that came at the same moment; the numbers can't be split between them. |
> | `lost` | `true` when the change came from losing the item or trinket. |
> | `color`, `horse` | Pills: the colour, only once the game has identified it, and whether it was a horse pill. |
> | `changes` | Only the stats that moved, by their names in `stats`. |
> | `over` | The change has ended and isn't counted: `"room"` (it lasted one room) or `"time"` (it wore off). Left out while it still applies. |
> | `times` | How many of the same change are in this row, from 2. |
> | `stage`, `stageType`, `xl`, `at` | The floor (`xl` only under Curse of the Labyrinth) and the run clock (as `run.timeFrames`). |
>
> Jacob's and Esau's logs both carry Jacob's speed. Tainted Lazarus has one log for each form; the one in control is sent.

Add to "Spoiler rules":

> - **The stat log:** only the totals already in `stats` and causes the player has seen happen. A pill's colour is sent only once identified, and an unknown cause is sent as `none`.

### Must stay unchanged
`stats`, `items[]`, `smelted[]`, `forms[]`, every banner, the order of existing callbacks, what existing callbacks return, and the other save fields.

### Other files
- `tests/schema.py`: check the shape above. `tools/mock_server.py`: a `statLog` for the normal and the Jacob & Esau scenarios, adding up to their `stats`; include a grey row, `also`, `times`, `none` and six changes.
- `tests/stub_isaac.lua`: `CacheFlags` from a `W.cache[id]` table, and a default `QueuedItem`.

## 3. What T216 needs from this

- No `statLog`: the stats aren't tappable. Empty `rows`: "Nothing yet!".
- The list is `rows` reversed. The receipt is the rows with that stat, oldest first; its total is the sum, not `stats`.
- **While a one-room effect is on, it is coloured and counted; when it ends, it turns grey and stops counting.** So the total is right at every moment.
- Keep the scroll place by `seq`, since rows can merge or go.
- The floor name comes from `stage`, `stageType`, `xl` and `run.difficulty`; the key tables are in `main.lua` by `floorTitle`.
- No picture for a pill without `color`, or for `character`: use `c_question` unless the art has one.

## 4. Acceptance for T215

`tests/check_stat_log.lua` (new). After every scenario, assert that `start` + counted rows = `stats` in hundredths.

1. Item from the hands: one row at once, right name, floor and clock.
2. Item seen only by the scan, 1 and 10 updates late: one row, never `none`.
3. Two swept items together: one row with `also`. Items with disjoint `CacheFlags`: the right one is named.
4. An item with no stat flags: named if exact; not blamed for a later move.
5. Trinket taken, dropped (`lost`), swapped (gain first, loss in `also`), smelted (no row).
6. Pill: effect, colour and horse; no colour when unidentified.
7. Active, then a new room: one row, counted before, `over: "room"` after. The same wearing off mid-room: `"time"`.
8. The same with a damage multiplier picked up in between: still adds up, and no `none` row.
9. Card that uses an item (slot -1): the card is named.
10. D4 (20 items change over 10 updates): one `active` row. The same with no use: one `reroll` row.
11. Six stats in one row; Spun together with an item.
12. Three Lucky Pennies: one row, `times` 3. The same active in three rooms: one grey row, `times` 3.
13. 200 coin changes with Money = Power: one row. Whore of Babylon on and off 50 times: no row left. Two live damage items: one shared row.
14. 200 unexplained moves: at most one `none` row between known ones.
15. Forgotten ↔ Soul 20 times with an item between: at most one `character` row. Tainted Lazarus: two separate logs.
16. Jacob and Esau: separate logs; a speed item on Esau shows in both with the same Speed total.
17. 100 rows: 60 kept, `late`, still adds up.
18. Save and continue: the same rows; a one-room effect is over; a rolled-back pickup is gone. Other seed, older save and damaged data: `late`, no `problems`.
19. Nothing moving for 300 updates: the same text object is sent, with no row encoded.
20. An error inside the log: no `statLog`, one `problem`, the rest of the state intact.

Also: `tools/check.sh mod` passes; `tests/check_perf.lua` passes with its **ceilings unchanged**; `check_locals` room unchanged; the released app ignores the new field; the new app with mod 0.9.0 behaves as today.

## 5. Thor list (for `docs/thor-queue.md`)

Read each on `/watch`'s `stat log` line, then use Copy state.

- [ ] Pick up a stat item: its own name, not `none`. (Confirms stats move as the item leaves the hands.)
- [ ] Book of Belial, then leave the room: one row, `over: "room"`. (Confirms the loss comes within 12 updates of the new room.) Repeat with The Devil card: the card is named, not the book.
- [ ] A stat pill, normal and horse: right colour.
- [ ] A Lucky Penny, and an item that completes Spun: named.
- [ ] D4 or D100: one row. Tainted Eden hit: `reroll`.
- [ ] Money = Power while spending coins; Whore of Babylon at half a heart: one row each.
- [ ] Forgotten/Soul swaps; Tainted Lazarus flips; Clicker.
- [ ] Jacob & Esau: a speed item on Esau; Speed matches in both logs.
- [ ] Exit and continue, once in a room with a one-room effect on: still adds up.
- [ ] Late in a long run: `perf` update average and worst against 0.9.0, and the app's read time.

## 6. Risks

- **A wrong name is possible** when something unseen moves a stat that a held live item also covers, or in the same 0.4 s as a pickup. The numbers stay right.
- **Size:** estimated about 100 bytes a row, so up to about 6 KB a log and 12 KB for the twins, in every push. That is well under the 60,000-byte limit, but the app parses it up to 10 times a second. If its read time rises on the Thor, skip parsing when the text hasn't changed.
- The live list is hand-made. Anything missing from it shows as "No idea".

## 7. Decided (Sean, Jan 1 2027: all the defaults)

1. **A one-room effect still on:** coloured and counted until it ends. Yes: otherwise the receipt can't match the total.
2. **Worn off without leaving the room** (Mega Mush, My Little Unicorn): grey, with "wore off" instead of "one room".
3. **Two causes at once:** both names joined, "Roid Rage + Spun", with the first one's picture.
4. **Repeats:** "x3" after the floor name.
5. **Rerolls without a D4 or D100:** "Rerolled", with the D4's picture.
6. **An item lost:** "lost"; trinkets keep "dropped".
7. **A log that doesn't reach the run's start:** "Earlier" in place of "Start".
8. **Items like Money = Power:** one row that changes in place, rather than a row per change.

## Sources

Code at 629811c. Item ids and cache flags: `items.xml` in the private art repo; 109, 417 and 543's effects, and the other conditions, from the wiki's [Damage](https://bindingofisaacrebirth.wiki.gg/wiki/Damage), [Fire rate](https://bindingofisaacrebirth.wiki.gg/wiki/Fire_rate) and [Speed](https://bindingofisaacrebirth.wiki.gg/wiki/Speed) pages (the first two read in part). Shared speed: [Jacob and Esau](https://bindingofisaacrebirth.wiki.gg/wiki/Jacob_and_Esau). Callback arguments, the item queue and `CacheFlags`: IsaacDocs [ModCallbacks](https://wofsauge.github.io/IsaacDocs/rep/enums/ModCallbacks.html), [EntityPlayer](https://wofsauge.github.io/IsaacDocs/rep/EntityPlayer.html), [ItemConfig_Item](https://wofsauge.github.io/IsaacDocs/rep/ItemConfig_Item.html) (written for Repentance, not Repentance+). From memory, to check while building: the `CacheFlag` numbers, that only Spun gives stats, and trinket 145's behaviour.
