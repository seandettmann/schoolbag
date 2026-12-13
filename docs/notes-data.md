# Notes tab F2: data design (architect pass, Dec 12 2026)

Design for the two data-driven parts of the Notes tab (layout F2): the **Look for** column in Transformations and the **Next goal** block. Written by schoolbag-architect from the code, the game's data files and the REPENTOGON and Repentance docs. Status (Dec 12 2026, 0.5.0): built and shipping in app and mod 0.5.0: the mod's `progress` field, `unlocks.json`, the Look for column (hiding items you haven't unlocked) and the Next goal block. The text below is the design as written; the code and `docs/protocol.md` are authoritative where they differ.

## Findings

- **No REPENTOGON needed.** The mod already reads the save file `rep+persistentgamedata<slot>.dat` (needs `--luadebug`), in `mod/schoolbag/main.lua` (`collection.parse`, about lines 789 to 907). It walks chunk 1 (one byte per achievement) and throws it away (about line 823); keeping it gives the unlocked set.
- **Completion marks** live in the save as EventCounters (REPENTOGON's `EventCounter` enum): for example `PROGRESSION_KILL_MOMS_HEART_WITH_ISAAC = 27`, the value is a bit set (confirmed by E0, Dec 12): 1 is normal, 2 is hard, 3 is both, so hard wins (`v & 2`), then normal (`v & 1`); Greed is `PROGRESSION_GREED_MODE_CLEARED_WITH_*` (1 Greed, 2 or 3 Greedier); the enum runs to 521, with blocks for Mother (423 to 456) and the Beast (457 to 490). The mod's own comment says chunks 2 and 3 are 4-byte counters. Confirmed by E0: chunk 2 is the EventCounter array (523 counters), and the current save's magic is `ISAACNGSAVE10R`.
- **Vanilla API:** no documented call for marks or achievements (`ItemConfigItem` has `IsAvailable()` and `AchievementID` in type definitions; undocumented, do not rely on them). **REPENTOGON** has `Isaac.GetCompletionMark(PlayerType, CompletionType)` (0 to 2), `Isaac.GetCompletionMarks(PlayerType)` and `PersistentGameData:Unlocked(Achievement)` (callbacks only). A later, optional source; `docs/repentogon.md` still has its Thor test pending.
- **What the app knows today:** the "collection" is save chunk 4 (1 = picked up at least once): **seen, not unlocked**. It arrives only as `pedestals[].known` and map `items[].known`. Nothing tells the app what is unlocked.
- **Game data:** `items.xml` has `achievement="N"` on 370 collectibles and 96 trinkets, `pocketitems.xml` on 74 cards, `players.xml` covers 40 characters. **Mark to achievement is not in the data:** `achievements.xml` has 641 entries with only id, text, gfx and steam_* (requirements appear only as free-text comments; 357 have none). So a hand-made table is needed (from the wiki's Completion Marks page, cross-checked against `achievements.xml` text; the wiki is CC BY-SA).
- Sacred Heart (182) has no `achievement` attribute: it is never locked. (The F2 mock-up's "Hard Mom's Heart unlocks Sacred Heart" was made-up data.)
- **Spoilers:** marks show on the character-select note and unlocked secrets in the game's Secrets menu, so sending them reveals nothing the game hides. Requirements and item names come from bundled data.

## Protocol (additive; `protocol` stays 1)

A top-level `progress`, built when `collection` is (once per run):

```json
"progress": { "character": 16,
  "marks": {"momsHeart":2,"isaac":0,"satan":1,"blueBaby":0,"lamb":0,"bossRush":1,"hush":0,
            "megaSatan":0,"delirium":0,"mother":0,"beast":0,"greed":2},
  "achievements": "0110..." }
```

- `character` is player 1's base character (base PlayerType: Lazarus2 maps to Lazarus, BlackJudas to Judas, TheSoul to Forgotten, Esau to Jacob, and the tainted pairs likewise).
- `achievements[i]` is `'1'` when achievement i is unlocked; index 0 unused; about 650 bytes.
- Leave `progress` out if the save was not read, chunk 2 has fewer than 491 entries, or the character is modded. Never send `null`. `/watch` shows one line, for example `progress: T.Isaac, 5/12 marks, 412 achievements`.

## Mod

`collection.parse` also returns `ach` (chunk 1) and `counters` (chunk 2, `string.unpack("<i4")`); current returns keep working. The counter table is 12 marks x 34 characters, copied from the enum page (not a formula). All new code inside one function (the main chunk is at 200 locals; hang it on `collection`). Update `docs/protocol.md` (Top level table), `tests/schema.py`, `tests/check_collection.lua`.

## Art data (private art repo)

- `tables/marks.csv`, hand-made, about 350 to 450 rows (about 15 KB): `character`, `need` (mark keys joined with `+`), `difficulty` (1 or 2; Greed: 1 Greed, 2 Greedier), `achievements` (ids joined with `+`). "All marks" rows use every mark as `need`.
- `tools/artbundle/cut_unlocks.py` writes `art/data/unlocks.json` (under 50 KB): `items {id:{q,a,f:[forms],t:[nokeeper|offensive|nogreed|quest]}}`, `trinkets {id:a}`, `cards {id:a}`, `characters {type:a}`, `marks [{c,n:[...],d,a:[...]}]`. Form tags: guppy 0, fly 1, mushroom 2, angel 3, bob 4, syringe 5, mom 6, baby 7, devil 8, poop 9, book 10, spider 12.

## Look for (app; `GameData`, `pools.json`, `unlocks.json`)

For player P and form f with `forms[f] < 3`:
1. **Candidates:** items i with f in `f(i)` that are in `pools.json`, have a sprite, are not in P's `items[]`, have no `quest` tag, and are unlocked (`a(i) == 0`, or `progress` absent, or `achievements[a(i)] == '1'`; an index past the string's end is locked; hiding happens before ranking, so the first 3 and the `+` count only unlocked items; trinkets and cards are not listed). Tainted Lost: must have `offensive`. Keeper or Tainted Keeper: must not have `nokeeper`. `run.difficulty >= 2`: must not have `nogreed`.
2. **Ranking:** reach = highest pool weight of the item (treasure 3, shop 3, boss 2, library 2, planetarium 2, devil 1, angel 1, curse 1, secret 0, ultra secret 0); score = quality + reach; sort by score, then reach, then number of pools with weight 1 or more, then id (low first), all high first except id.
3. **Display:** the first 3, plus `+` when more remain. `forms[f] >= 3`: no Look for. No candidates: empty. Adult (11), Stompy (13) and 15 have no items: show them only when `forms[f] > 0`, with no Look for.

## Next goal (app; needs `progress`)

- Rows are the `marks` rows for `progress.character`. A row is **satisfied** when every mark in `need` has `marks[n] >= d`; it is **pending** when not satisfied and at least one of its achievements is `'0'` (or past the end of the string).
- Value: `best` = highest quality among collectibles its locked achievements unlock (-1 if none); `count` = number of locked things it unlocks (items, trinkets, cards, characters, others count 1 each).
- Sort: (1) reachable this run first (difficulty 0: non-Greed rows with d=1; 1: non-Greed rows; 2: Greed with d=1; 3: Greed), (2) `best` high first, (3) `count` high first, (4) fewest marks in `need`, (5) d low first, (6) position of `need[0]` in momsHeart, isaac, satan, blueBaby, lamb, bossRush, hush, megaSatan, delirium, mother, beast, greed, (7) lowest achievement id.
- Display (Sean, Dec 12; supersedes the first text design): the **mark icon** (black for `d` 1, red-outlined for `d` 2), the **boss name only** (never "Hard"; Greed rows say Greed), and under it `Unlocks:` followed by **every unlock as an icon** (3x, up to four, best first). "All marks" rows are never goals. Special cases: no pending goals: `Every unlock done`, plus `Marks left: N` if any mark is below 2; all 2: `All marks complete`; `progress` absent: `Can't read your save's marks`; `run.challenge != 0`: `No marks in challenges`. Goal only: no unlocks from earlier bosses on the route. Layout and numbers: ticket N2.

## Tickets (dependency order)

| # | Ticket | Agent | Thor? | Acceptance |
|---|---|---|---|---|
| E0 | Evidence: Sean runs a short Python dump on a **copy** of the PC save (chunk ids and counts; chunk 2 [27], [423], [457]; chunk 1 count) and compares with the character-select note; `/watch` on the Thor shows `collection: read` | Sean (+ a builder writes the dump script) | PC; Thor only for `/watch` | Chunk 2 count >= 491 and the values match the marks on the note |
| A1 | `marks.csv`, hand-made | builder | No | Check script: every achievement id exists, every `need` key valid, all 34 characters present; Sean spot-checks 10 rows |
| A2 | `cut_unlocks.py` to `unlocks.json`, pushed to the art repo **before** N2 | builder | No | Under 40 KB; item 20 has `a: 8`, 182 has `a: 0`; Guppy lists 7 items |
| N1 | Look for | builder | No | Render: Guppy 1 of 3 holding 145 shows 81, 133, 134 and `+`; Book Worm 0 of 3 shows 78, 292, 58 |
| M1 | Mod `progress` and protocol doc | builder, then verifier (protocol, persistence) | After E0 | `check_collection.lua`: Isaac, The Soul to Forgotten, Esau to Jacob, short chunk 2 gives no `progress`; schema passes; `/watch` line; locals <= 200 |
| N2 | Next goal | builder | After M1 and A2 | Renders: fresh Isaac, all marks complete, `progress` absent, a challenge; Isaac at Mom's Heart 1 shows the expected Hard row |

## Risks and open decisions

- Chunk 2 as the EventCounter array is inferred; E0 settles it. If a newer exe reordered counters, marks would be wrong.
- Marks earned during a run stay stale until the next run (the save is read once per run); re-reading each floor is possible if cheap.
- `marks.csv` is typed by hand from the wiki; expect mistakes; tainted group rows are hardest.
- Greed runs use greed pools, which `pools.json` leaves out, so Look for is approximate in Greed.
- **Decisions (Sean, Dec 12):** Next goal **prefers** marks reachable this run and **falls back** to any pending mark (the sort order above); a Look-for item not in the collection **stays hidden** (the Room tab it came from is gone); mark names are **English for now**.
- Not confirmed: `IsAvailable()` behaviour in vanilla.
