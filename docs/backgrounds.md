# T19: room backdrops for special rooms (design)

Architect design, Dec 4 2026. Status: design only; nothing built. Previews were made under /tmp/r19 in the session (not in the repo: they contain game art).

## Decision
- The look is picked from `room.type` alone (already sent since protocol 1), and shows only for the room the player is standing in, so there is no spoiler under any curse, in the mirror world or in the Void. Sheol and Cathedral ordinary rooms report backdrops 14 and 15 too, so the backdrop id can't decide it.
- Add `room.backdrop` anyway (additive, `protocol` stays 1): the vanilla `Room:GetBackdropType()` (IsaacDocs Rep Room). Phase 2 doesn't use it; it lets us confirm the type-to-backdrop table on the Thor via `/watch` and is phase 3's input.
- Per-floor variation is mostly a myth for special rooms: `extraction/backdrops.xml` has one entry per look (14 Sheol, 15 Cathedral, 19 Library, 20 Shop, 23 Secret, 24 Dice, 25 Arcade, 26 Error, 30 Sacrifice, 35 Planetarium; 28 is the Greed shop). Curse rooms have no backdrop of their own (they use the floor's); the Void picks a random earlier backdrop per room. Only phase 3 can reproduce those.
- Recommended: phase 2 plus the mod field.

## Today
`HudView.java` fills 0xFF1D1410 then draws a cached `floor()` bitmap: region `floor_basement` tiled at 3x. Hearts, stats and the floor name sit directly on the floor, so floor luminance must stay near today's (Rec.601 mean about 42).

## Looks (room.type -> look)
| type | room | look | art (crop, factor) |
|---|---|---|---|
| 2 | shop (and Greed) | shop | `0b_shop.png` (60,60,172,92) x0.62 |
| 3 | I AM ERROR | error | basement patch plus squares from `effects_error.png`, static |
| 10 | curse | curse | today's floor plus overlay rect 0x59180010 (no art) |
| 12 | library | library | `0a_library.png` x0.86 |
| 13 | sacrifice | sacrifice | `0g_sacrificeroom.png` x1.0 |
| 14 | devil | devil | `09_sheol.png` x1.0 (near black) |
| 15 | angel | angel | `10_lcathedralfloor.png` (26,26,156,78) x0.95 (whole slabs tile without seams) |
| 21 | dice | dice | `0e_diceroom.png` x0.70 (x0.55 fallback if it crowds the red stat icons) |
| 24 | planetarium | planetarium | `planetarium_blue_base.png` (89,16,422,368), drawn once at 3x |
| other | | default | today's `floor_basement` |
Crops avoid walls (too busy behind the stat icons). Left out on purpose: black market (22), secret (7), arcade (9), bedrooms.

## Art bundle (T19a)
New `tools/artbundle/cut_backdrops.py` (table at the top; asserts mean luminance <= 45; deterministic), run from `build_bundle.py`. Writes `sheets/backdrops.png` and regions `bd_shop, bd_library, bd_sacrifice, bd_devil, bd_angel, bd_dice, bd_planetarium, bd_error`. About 100 KB total (planetarium 88 KB; a 6x crop saves about 63 KB). Art goes in the private repo, pushed before the app change.

## Mod (T19b)
In `roomInfo`: `r.backdrop = try(function() return room:GetBackdropType() end)` (no new main-chunk locals; stays at 196). `/watch` shows "(type T, backdrop B)". `docs/protocol.md`: `room.backdrop`, current room only, left out if the game doesn't answer. Nothing saved (read live). Tests: stub `GetBackdropType`, `tests/schema.py` optional int, a `check_backdrop.lua`.

## App (T19c)
New `core/Backdrops.java` (`look(state)`, `draw(painter, look, x, y, w, h)`; falls back to default if the bundle lacks `bd_*`). `Hud.java` and `HudView.java` use it; cached bitmap per look; cross-fade about 500 ms (smoothstep), both layers at the same shifted origin, never via black; snap (no fade) at app start, continue, rejoin or a new run; no fade between two rooms with the same look. Welcome and Settings pages stay default. Peak extra memory about 5.6 MB during a fade; no animation (the Error room stays static to avoid continuous redraws).

## Build options
1. Tint only (S). 2. Real floor art for the listed rooms (M; recommended). 3. Exact per-room backdrop for every room (L: `room.backdrop`, about 45 crops, id-to-look table, Void and Home handling).

## Tickets (phase 2)
- T19a cut backdrops (builder medium; tools/artbundle and the private art repo): 8 `bd_*` regions added, luminance <= 45, second run byte-identical, bundle grows <= 110 KB, only `bd_*` keys added.
- T19b `room.backdrop` (builder medium; mod/): tests as above, locals still 196.
- T19c app backdrops and cross-fade (builder high; app/; needs T19a's art): type 1 renders byte-identical to today; types 2, 3, 10, 12, 13, 14, 15, 21, 24 differ and match the look; an old bundle falls back to the default; all checks pass.

## Unverified (Thor / in game)
Devil = 14 and angel = 15; curse rooms report the floor's backdrop; the I AM ERROR room's real look; whether Void rooms report random backdrops; whether the planetarium's starfield moves; tile seams; readability of stats on every look.

## Phase 3: floor looks (art)
`cut_backdrops.py` now cuts 24 more looks (`bd_<name>`, no room type; the app will pick them by the floor's backdrop). Each is a 144 x 72 `blend` crop at (64,64) of the floor's backdrop sheet (Dark Room at (72,66): the crop at (72,72) runs into transparent pixels, and every `blend` crop plus its 16 px margin is now asserted fully opaque), darkened by `min(1, floor(42 / raw mean * 100) / 100)` so the mean luminance is about 42 (never brightened).
- Basement to Womb: `cellar`, `burning`, `downpour`, `dross`, `caves`, `catacombs`, `flooded`, `mines`, `ashpit`, `depths`, `necropolis`, `dank`, `mausoleum`, `gehenna`, `womb`, `utero`, `scarred`, `corpse`.
- Others: `bluewomb`, `darkroom`, `chest`, `home` (the hallway).
- Mirror floors: `mirror_downpour`, `mirror_dross`, new mode `mirror`: the base look flipped left to right, 70% towards grey, channels x (0.82, 1.0, 1.30), rescaled to the base's mean.
The sheet is now 640 x 1174, 131,931 bytes (was 96,048). The 12 older patches are pixel-identical (their sheet positions moved).

## Phase 3: floor looks (app)
`core/Backdrops.look` picks the look of the frame, after the existing guards (setting off, welcome/outdated, no run, no player, no room):
1. A room type with its own look (shop, devil, angel, library, ...) wins: unchanged.
2. Every type whose own look is DEFAULT (ordinary, treasure, boss, miniboss, challenge, boss rush, chest, crawlspace, black market, ultra secret) gets `floorLook`: `room.backdrop` through `lookOfBackdrop` (exact in the Void, Ascent, Home, Mines escape); if missing (mod < 0.4.0) or not a floor id (Mega Satan 18, alt-path entrance rooms 35-39, ...), `floor.stage` + `stageType` through `lookOfStage` (Greed when `run.difficulty >= 2`: stages 1-4 the four families, 5 devil, 6-7 shop). Alt-path entrance rooms therefore keep the current floor's look (no spoiler). The Void (stage 12) has no row of its own: it follows each room's backdrop and fades on each room change.
3. `map.mirrored` turns `downpour`/`dross` into `mirror_downpour`/`mirror_dross` (invented look); other floors are unchanged.
4. The curse room is `<floor look>/curse` (`CURSED`): the floor look plus the same CURSE_WASH rect. On the Basement (look DEFAULT) it stays the key `curse`, pixel-identical to before. Without the `bd_*` regions, any look draws today's tile (the wash still applies).
The cache and cross-fade are keyed by the look string, so a new floor or the mirror fades over 500 ms and two rooms on one floor do not; HudView/Hud needed no change. The setting (pref key `roomBackdrops`, label "Backgrounds") off gives today's floor everywhere. Off-device: `Render stage= stagetype= greed=1 mirrored=1 roombackdrop=<id>|none`, `BackdropsCheck`.
Unverified: the backdrop ids per floor in game (esp. 33/40-42, 34/43/44/48, 58, 59, Home 49-54), the mirror look's colour, legibility of hearts/stats on every floor, the Void's backdrops.

## Quiet wall (0.4.1, Dec 4 2026)
The dark brown floor and the 24 per-floor looks are gone (Sean found the page too dark and brown, and wanted it to match the welcome page, like the game's pause screen). What ships:
- **Every floor and ordinary room:** `bd_wall`, the welcome page's wall colour with the vignette, no doodles, 316 x 276 game pixels drawn at 4x like `wel_bg`. `room.backdrop`, `floor.stage` and `map.mirrored` no longer pick a look (the mod still sends them; nothing reads them).
- **Special rooms:** the 12 room looks of T19, tinted onto the wall's tones by `cut_backdrops.py` (`TINT`: contrast gain and how much of the hue is kept per look; mean luminance asserted 165 to 200). The curse room is the wall under a pale rose wash.
- **Text:** the stats, hearts count, floor name, clock and the Jacob & Esau rows are dark ink with no outline (`Hud.outlined` draws the black outline only for light colours); Greed Mode and the plus and minus numbers use darker colours. The few words over a dark box keep the light text.
- **Sketches:** `Hud.sketches` draws them in a `Painter.layer()` kept only where the page's own paper is, so nothing crosses the torn edge. Painters without layers (the checks' recorders) draw unclipped.
- **Death and Curse of the Lost pages** are centred on the Map sheet's middle (`TabMap.DEATH_CY_MAP`, `DOWN`); Items and Room keep `DEATH_CY`.
- Unverified on the Thor: legibility of the ink text on every special room's tint, the layer clipping on a real device (only the Desktop painter was run), and the curse room's rose.
