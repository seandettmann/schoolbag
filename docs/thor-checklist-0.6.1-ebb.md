# Thor test checklist: mod 0.6.1 (Enhanced Boss Bars)

Verified off-device only: `tests/check_ebb.lua` with a fake game (loading through the shims, global restoration, HUD gating, fallbacks) and the existing Lua checks. Everything below needs the game on the Thor. The private Workshop test upload is started only on Sean's say-so (T108).

## Boss bar
- [ ] With the app connected (game HUD hidden): an Enhanced Boss Bars bar and icon draw on the main screen during a boss fight, and the game's own bar does not.
- [ ] App closed (HUD showing): the game's own bar only, no EBB bar.
- [ ] The game's own bar stays hidden for the whole fight while the HUD is hidden.
- [ ] Several bosses (two or more at once): the layout is sensible; compare against the Jacob & Esau corners and the HUD Offset (set it to 0 and 10).
- [ ] Jacob & Esau: the corners and the boss bar don't overlap.
- [ ] Leave the boss room, and Continue a saved run: no stale bars.
- [ ] Icons are sharp, not blurry or offset.

## The three skull icons (our files on the game's own sheets)
- [ ] A boss with no special icon shows the generic skull (centred in the icon frame).
- [ ] A miniboss shows its skull.
- [ ] Great Gideon shows the stone skull.
- [ ] `include("vendor.ebb.main")` resolves: no red "could not load" text, and `/watch` says `boss bars: ebb` with no error.
- [ ] Nothing about a missing `boss.png` in the game's log.txt that matters (the 32 px and 64 px icon files still name it; it is replaced straight away).

## Modes and conflicts
- [ ] `lua SchoolbagBossBars="classic"` in the debug console: the old summed bar draws instead; `/watch` shows `classic`. `lua SchoolbagBossBars="ebb"` brings EBB back.
- [ ] Real Enhanced Boss Bars also installed: one set of bars only; `/watch` shows `external`.
- [ ] `/watch` shows the boss bar average and worst time (ms) and it stays small.
