# Spec: HUD gaps (architect, Dec 25 2026)

From reading code, art and reference mods; nothing built or run in the game. "Thor" = only the device can confirm. Art sheets are in `schoolbag-art/extraction/gfx/ui/`. `protocol` stays 1; old-mod states draw as before; Jacob & Esau, co-op and the crafting HUD rule don't change. No new main-chunk locals in `main.lua` (use `fast.*`, `run.*` or existing closures).

## Picks (Sean)
- Red rooms full red, keyholes full-size, Compass/Blue Map only rooms solid dark square (Dec 25).
- Dec 25, mock-ups in `tools/mockups/3dsplus/hud-gaps-2026-12-25/` (art repo): 4 pocket active **B** (above the trinkets, on the left), with the charge bar on the LEFT of the item and every possible item fitted by its own size. 5 Bag contents: **on the top screen, lower right** (where the game puts it), not the bottom screen; replaces both mock-ups. 6 **A**. 10 **A**. 7 **A**. 12 **A**. 13 **A**.

## Not possible without REPENTOGON
The Bag of Crafting's result (keep today's rule: the game's HUD returns while the bag is full), the Urn of Souls count, an exact Glowing Hourglass count.

## Items
1. **Keyhole** (`TabMap.rooms`): `(display & 2) != 0 && (display & 4) == 0`, not current or visited, type in {2, 12, 18, 19, 20, 21}: draw `i-lockedroom`. One picture for all, so the type stays hidden. Secret rooms (7, 8, 29) untouched.
2. **Compass/Blue Map only:** `(display & 1) == 0`, not current: dark fill, keep the icon. Test the bit, not `== 4` (MinimapAPI uses 6 too).
3. **Cleared look:** use `clear` instead of `visited` for look and fill only (fall back to `visited`). Keep `visited` for the mirror/minecart `found` test.
4. **Pocket actives** (Thor: order): new `core/Pockets.list(player)` walks pocket slots 0-3, using the `pockets[]` entry with that `slot`, else the next active from slots 2 then 3. Don't add `kind: "active"` to `pockets[]` (old apps would draw a card). Use it in `pocketColumn`, `passiveIcons`, `TabMap.trackPocket`, `pocketKey`, `pocketName`, `Switch.art`, `Switch.isCard`. Art is 32x32; charge bar from `Hud.charge()`.
5. **Bag contents:** `bag.items` already sent; art `cr-*`, `bag-0..8` in the bundle (`bag-0` when not `sure`); 4x2, oldest first (`TabMap.strip()` has the layout).
6. **Tainted Isaac** (type 21): `players[].slots = {max, items}`, max 8 or 12 with Birthright; items = order without actives, quest items, 619, 656. `next` only after a probe (no API returns it; never send a guess).
7. **Forgotten/Soul** (types 16, 17; mod `twins` closure, `buildTop`): second `heartRow` from `GetSubPlayer()`, faded (~45%), own row and column in `topSpots`; shields and `xN` stay after row 1; unchanged-state test compares both forms. Curse of the Unknown: nothing extra.
8. **Tainted Magdalene** (type 22): filled red hearts past 2 (3 with Birthright) and filled bone hearts at opacity 0.65 ± 0.2 over 1.2 s, ~16 cached `Color`s; never rotten or eternal. `Hearts.java` unchanged.
9. **Changing actives** (`tools/artbundle/cut_hudactives.py` writes `items/<100000 + id*100 + frame>.png`; `core/ActiveLook` picks, plain picture if missing). Now: Everything Jar 720 (`1 + min(charge,12)`), Flip 711 (1 if player type 38), Mama Mega 483 (1 with golden bomb), Necronomicon 35 (`actives[].powered` when `HasPlayerForm(15)`). Probe first: Smelter 479, Breath of Life 326, Jar of Wisps 685, Glowing Hourglass 422.
10. **Virtues/Belial:** `players[].book` = `virtues`/`belial`/`both` from `HasCollectible(584/59)`; left out if neither, or slot 0 empty or 584. Art `hud_bookofvirtues`, `hud_bookofbelial`, `hud_bookofvirtueswithbelial` under slot 0.
11. **Victory lap:** `cut_passive.py` STATUS `'victorylap': 10` (flag identified by eye); `PassiveIcons.names` adds `pa_victorylap` when `run.victoryLap > 0`.
12. **Smelted:** `players[].smelted = [{id, name}]`; scan a tenth of trinket ids per update with `HasTrinket(id, true)`, skipping held ones; `resetRun` clears. A second copy of a held trinket is missed. `TabItems.Cell` gains a kind.
13. **Duality:** any player holds 498: `Chances` draws one devil+angel icon (`hudstats2` Idle frame 10, crop 48,48,16x16, `stat_duality`); track changes under one key `deal`.

**Probe** (temporary `/watch` line): last `MC_USE_ITEM` id/slot/varData; raw `GetActiveCharge`, `GetCard`, `GetPill` slots 0-3; `HasPlayerForm(15)`; `HasCollectible(59, 584)`.

**Also:** `STATE_FULL_MAP_EFFECT` (The World, The Sun, Crystal Ball) isn't read yet; MinimapAPI shows The Mind's icon for it.

## Build order
| Batch | Work | Waits on |
|---|---|---|
| 0 | Commit T158 | verifier |
| 1a | 1, 2, 3, red rooms (`TabMap.rooms`) | 0 |
| 1b | 7, 8 (mod hearts, `check_hearts`) | 7's pick |
| 2a | 9 powered, 10, 12, 6 fields, probe (mod, schema, protocol) | 1b |
| 2b | 11, 13 (bundle) | 13's pick |
| 3 | 4, 5 (`Hud` right column) | 1a, picks |
| 4 | 9, 10 (`Hud.actives`) | 2a, 3 |
| 5 | 12, 6 (`TabItems`) | 2a, picks |
| 6 | 6 `next`, rest of 9 | Thor probe |

1a+1b and 2a+2b can run together. 2b and 4 both change the art bundle. Ship 1b and 2a as one mod version.

## Acceptance
1-3: `Render` a floor with display 1, 3, 4, 5, 6, 7; a locked shop and library look identical; visited-uncleared has the unseen fill. 4-5: `Render` `tcain` and a Tainted Magdalene scenario; `Pockets.list` has a check. 7-8: `check_hearts.lua` (Forgotten 4 bone + Soul 3 = two rows; Magdalene with 4 red pulses 3 and 4). 9-10: `Render` each; missing art draws the plain picture. 6, 12: Lua tests. `tools/check.sh all` passes; `tests/schema.py` covers new fields.
