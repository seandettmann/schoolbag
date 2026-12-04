# Thor test checklist: app 0.4.0 / mod 0.4.0

Everything here was verified off-device only (Render, checks, mock server). The game and the Thor are the real test. Note anything off with a photo and what you were doing; "Copy state" in the app captures the state.

## Before you start
- [ ] Art bundle updated in the private art repo first (`regions.json`, `sheets/drawings.png`, `data/drawings.json`, `sheets/welcome.png`, plus T17's files if it lands). Without it the app falls back to the four old welcome pictures and the old ghost.
- [ ] Mod 0.4.0 installed: in GameNative untick, then re-tick Manage Workshop (it doesn't auto-update).
- [ ] App 0.4.0 installed (versionName 0.4.0).

## Leftovers on the map (T2/T3; top priority)
- [ ] Drop a coin / pickup in a room, leave it: the map room shows a mark; come back and pick it up: mark goes.
- [ ] Item pedestal left behind: shows the item's icon in that room (blind/unknown shows the blind mark).
- [ ] Chest unopened: chest mark; blow it open or open it: updates.
- [ ] Shop item you didn't buy: shown; shop pickups (hearts, keys for sale) are not.
- [ ] Beggar / machine (blood donation etc.): shown until broken or gone, then drops off the map.
- [ ] Save and quit, continue: marks persist. New floor: marks reset.
- [ ] Downpour II (mirror world): only the current world's marks.
- [ ] Curse of the Blind: nothing leaks (unknown items stay unknown). Curse of the Lost: no marks.
- [ ] `/watch` perf stays within about 0.2 ms.
- [ ] Marks readable at 4x to 6x zoom; the "+" overflow reads.

## Banners (T15)
- [ ] Item pickup: name on the ink, description as white outlined text under it, no parchment. Check the line's height and outline weight against the game's own banner.
- [ ] Trinket, card, rune pickup/use: same; card used shows its description.
- [ ] Pill used: name only. A picked-up pill draws no banner (never names an unidentified pill).
- [ ] New floor with a curse: curse name on a parchment strip under the floor banner. No curse: ink only.
- [ ] Curse of the Blind floor, then an item pickup.
- [ ] Long French / German descriptions fit the screen.
- [ ] "Schoolbag is offline" banner still shows its strip.

## HUD and page fixes (T5 to T11, T14)
- [ ] Active item no longer hugs the top-left corner; hearts never shift when an active is held, dropped or absent.
- [ ] Double-charge bar fills correctly (gold overcharge colour readable).
- [ ] Pocket items: two-pocket title not cramped; pill notes have no good/bad wording.
- [ ] Welcome page: pictures not cut off; 57 pictures (frames swap about 6 times a second); text colour; three more restarts show different pictures; the four tied lines still show their own picture.
- [ ] Death page: ghost and the 13 drawings centred, pixel-stepped like the welcome pictures; only the ghost floats.
- [ ] Tap near a welcome entry next to a large picture: no stray taps.
- [ ] Doodles (option A, fewer and larger) still readable; inactive tabs still legible at the darker tone.

## Known unverified assumptions
- Whether broken machines drop out of `FindByType(ENTITY_SLOT)` and the `"Collect"` animation name.
- `GetRoomByIdx` dimensions, `IsAscent`, `GetDungeonPlacementSeed`.
- Android-side `spritePartAdd` and the gold Battery colour.

## Jacob & Esau (queued from 0.3.x)
- [ ] Both twins' leftovers, pockets and hearts behave; swap works.

## Still open (not in this build)
T12 challenge icon tap (needs your decision), T13 map misalignment / missing treasure room (needs Copy state plus a photo of the game's own minimap), T16/T17 per their tickets.

## Added after the first draft
- [ ] T12: tap the challenge icon (challenge run) or a floor-curse icon: the bottom strip shows its name and goal (curse: name and icon), centred; closes on tapping the icon again, the strip, a tab change, or after 6 s; icons easy to hit with a thumb; ja/ko/zh boss names render; the 40 pt gap looks right.
- [ ] T17: Items strip shows pool icons (up to 4 seen on real items) under the pickup line; blind/unknown items show none; Room tab strip also shows them for visible items; icons read well at 4x.
- [ ] T16: doodles are option A (fewer, larger).

## T19 room backdrops (new)
- [ ] `/watch` shows "(type T, backdrop B)": note the pairs for shop, library, devil, angel, dice, sacrifice, planetarium, curse, secret, super secret, arcade, black market, ultra secret, Isaac's and Barren rooms (devil = 14 and angel = 15 are assumptions; black market and ultra secret use the normal floor for now).
- [ ] Walking into each special room fades the backdrop over about half a second with no flash; moving between same-look rooms doesn't fade; continuing a run inside one shows it at once.
- [ ] Hearts, stats and the floor name stay readable on every look (dice red icons, planetarium).
- [ ] Settings "Backgrounds": on by default; off shows today's brown floor everywhere (floors included) immediately.
- [ ] Library tile join (faint smudge), angel tiling, curse tint strength.
- [ ] The Android drawing code (HudView/MainActivity) was never compiled here: build the APK first.

## Welcome page, Settings and screen (Dec 4)
- [ ] Welcome page colours: wall, paper and ink match the game's title screen (no lighter or darker); Settings, Help and About too. Help may still read about two levels paler than Settings (its E/L/P letters come from other menu files).
- [ ] Divider under the subtitle: a faint pencil fold crease as wide as the subtitle's words, no end nicks; try a short line ("THAT HURT.") and a two-row one (mod error text); nothing clips at the paper's edge, including with the pixel shift.
- [ ] Settings has three rows only: Hide the game's HUD, Backgrounds, Banner language. No Dim or Brightness rows anywhere; Help and About don't mention them.
- [ ] Screen no longer dims when nothing changes, even after a long idle run; a first tap on an idle screen acts at once (it used to only wake the screen). Brightness and sleep are the Thor's own settings now.
- [ ] Old saved Dim/Brightness values (from a 0.3.x install) cause no crash or odd behaviour.
- [ ] Parked: T23 blood splotch for Hard/Greedier, not in this build.

## T24 floor looks (Dec 4)
- [ ] `/watch` the backdrop id on every floor family, incl. Greed, against `docs/backgrounds.md` (especially 31/45/46/47, Mausoleum 33/40-42, Corpse 34/43/44/48, Mines/Ashpit shafts 58/59, Home 49-54, the Beast's arena, the Ascent).
- [ ] A new floor fades once (never through black); continuing a run shows the floor at once; two rooms on one floor don't fade.
- [ ] Mirror world (Downpour II / Dross II) reports the Downpour/Dross backdrop with `mirrored`: our flipped cool tint (a guess) next to the game's look.
- [ ] Void: each room follows its own backdrop and fades on every room change.
- [ ] Readability: red hearts on Womb and Utero, the Cathedral's bright tiles, Dark Room cracks behind the floor name, Burning Basement and Chest planks behind stats. (Darker fallbacks are ready if needed.)
- [ ] A curse room on a non-Basement floor shows that floor plus the red wash; crawlspaces and the black market now show their floor.
- [ ] Settings "Backgrounds" off: today's brown floor everywhere.
- [ ] Art bundle must include the new `regions.json` and `sheets/backdrops.png` (zip) before the APK build.
