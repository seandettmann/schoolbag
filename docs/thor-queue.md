# Waiting on the Thor

Tests only the device can do. Remove a line when Sean reports it passed; full steps are in the ticket (search its number in `tickets-0.4-archive.md` or `tickets-0.4.md`) or the checklist named.

Before testing: mod 0.7.22 loaded (untick and re-tick it in GameNative's Manage Workshop) and app v0.7.6-test.150 or later.

## Start and continue a run
- [ ] T123: no self-pausing at run start (one flicker may happen the first time); the blinking Gamekid icon is gone.
- [ ] T111: Notes shows your marks; `/watch` `collection:` says `read` with a path.
- [ ] T85 (with T111): does Notes' "Next goal" still say it can't read your save's marks? If so, copy `/watch`.

## In a run
- [ ] T176 (needs a new test build): My Stuff! with 0 to 5+ transformations: figures and pips are clear of arrows and time, order holds, tapping a figure opens its panel.
- [ ] T178 (needs a new test build): My Stuff!'s side arrows are easy to hit and page the right way (Isaac, Jacob and Esau by their names), and with Isaac's panel open the up and down arrows still work; two item rows clear the figures.
- [ ] T177 (needs a new test build): Jacob and Esau's transformations (side arrows page and wrap, figures open the panel); Stompy and Necromancer figures.
- [ ] T174 (needs a new test build): the vertical dividers look hand-drawn: Items with an item selected, and Jacob and Esau on Items and Notes.
- [ ] T169 to T171 (needs a new test build): every link on Help, About and Performance responds and the lit icon steps back up; Performance and Details show live numbers and the battery.
- [ ] T152 (new test build): with giga bombs, the icon's edge looks round and clear of its number.
- [ ] T150 (new test build): with a golden bomb, the icon matches the regular bomb's size and place.
- [ ] Mod 0.7.16: on Basement I, Notes shows devil and angel 0%, matching the game's Found HUD; Basement II shows chances again; Sheol, Cathedral or Blue Womb show 0%.
- [ ] T135 (new test build): Notes shows the chances and stat marks over Next goal; a stat item shows its change, then the marks; Jacob & Esau side by side; nothing left of the trinkets; Settings has no Stats row.
- [ ] T128 (new test build): hold the time line; the readings update; white on black; they scroll; Copy state pastes; Close; the controller still drives the game while it is open.
- [ ] T118: the passive icons don't move when you pick up or use a card.
- [ ] T96, T99: passive icons with a map item and a curse, playing and paused; Restock; challenge destination.
- [ ] T89: the Settings icon shows only on a real pause, not boss intros or floor changes.
- [ ] T110 (Select + X on the pause screen failed, Dec 24): try the game's own controller restart. On a throwaway run, not paused, hold L1 + R1 + L3 + R3 for 3 seconds; if nothing happens, L2 + R2 + L3 + R3. Note: does it restart; does the Item Descriptions popup or the emote wheel appear; is Item Descriptions still on in the new run; does Schoolbag pick up the new run.
- [ ] Isaac's Dec 24 patch: the mod still loads and the top-screen HUD looks right; picking up Zodiac shows its new icon above Isaac's head with the game's HUD hidden.
- [ ] T158 (needs a new test build and mod 0.7.21 uploaded): a Devil's Crown treasure room has a red crown before you enter; in Greed the other treasure room's crown is silver; the minecart room in Mines II shows its icon once entered; after Book of Secrets the map icons match the game's.
- [ ] T159 (same test build, mod 0.7.21): Red Key rooms are red; a locked shop or library next door has a keyhole; with the Compass or Blue Map alone the far rooms are dark squares; an entered room with enemies left stays dark grey until cleared.
- [ ] T93: die; the tabs keep their content; restart or quit returns to the between-runs page.

- [ ] Mod 0.7.18: as Magdalene holding Guppy's Head, Guppy shows 1; swap it away, still 1; quit and continue, still there; /watch lists no form calls and no item-tag problem.
- [ ] T102 (needs a new test build and mod 0.7.20 uploaded), Dynamic backgrounds: on the Ascent the dawn light grows each floor and crossfades with the floor change; the Dad's Note floor and Home are plain; the header text on the last floor (Basement I) stays readable; a Red Key room there does not brighten the floor. Ideally take a different route down than on Dec 24; if a floor's brightness looks off, copy `/watch` there.
- [ ] Mod 0.7.19: the trophy icon shows in a challenge and in a typed-seed run, not in a normal run; after quit and continue of the seeded run it is still there.
- [ ] T84: hold the Bible, pick up the Rosary; if no transformation shows under the items on My Stuff!, copy `/watch`.
- [ ] T134 (needs a new test build): pick up something toward a transformation and see it under the items; tap it, then the panel; with more than four, the "+"; on Jacob & Esau, taps and swipes on each side; Notes shows only the next goal.

- [ ] T151 (mod 0.7.16): Turdlet phase 2 and two Larry Jr.s with one row of hearts: one bar each, side by side, moved just enough to clear hearts, extra lives and two heart rows (right; left for Jacob & Esau); kill segments (bar never rises) and watch a split; a multi-boss room. Say if the move looks jumpy when a boss appears.

- [ ] T160 (needs a new test build): as Tainted Magdalene, Yum Heart shows above the trinkets with its bar on the left, filling as it charges; Tainted Cain's bag and Tainted ???'s Hold sit there too (no bar), clear of the poop queue.

- [ ] T161 (mod 0.7.21 uploaded): as The Forgotten, the Soul's hearts sit faded under yours and swap on switching; as Tainted Magdalene the hearts past 2 pulse (3 with Birthright) and match the ones that drain.

- [ ] T162 (needs a new test build and mod 0.7.21 uploaded): holding the Book of Virtues or Belial with another active, the book sits behind it as in the game; with Duality, Notes shows one deal chance (compare with the game's Found HUD); on a victory lap a flag is among the small icons (is it the right picture?).

- [ ] T163 (needs a new test build and mod 0.7.21 uploaded): swallow or smelt trinkets (Smelter, a gulp pill): within a second each follows your items on My Stuff!, stays after quit and continue, and nothing you don't have shows. As Tainted Isaac: the slots match the game's row, with and without Birthright, and actives aren't in them.

- [ ] T164 (needs a new test build and mod 0.7.21 uploaded): compare with the game's HUD: Everything Jar as it charges, Mama Mega with a golden bomb, Flip after switching as Tainted Lazarus, the Necronomicon with three Necromancer items.

- [ ] T165 (needs a new test build): with the Dice Bag as Tainted Magdalene, the die shows under Yum Heart, no bar, and goes once used. As Isaac with the Dice Bag, note whether the die shows with no bar (it assumes the game puts it in the single-use slot).

- [ ] T166 (needs mod 0.7.21 uploaded): as Tainted Cain with the app connected, the bag's contents sit at the bottom right of the top screen. Compare with the game's own spot (set "Hide the game’s HUD" to Off), also at HUD Offset 0; at 8 pickups the game's HUD returns with nothing doubled.

## Specific places
- [ ] T92: fresh Dross II, visited rooms are lit, also after the white fire.
- [ ] T142 (needs a new test build): on Downpour II or Dross II, the mirror room next door has no icon on the Map; once you enter it, the icon shows, before and after going through the mirror.
- [ ] T143 (needs a new test build): enter the mirror world: the oval mirror icon is last among the passive icons, nothing at the top right; pause there (it re-flows with the others); leave: it goes.
- [ ] T130 (same build): in the mirror world the Map's icons are flipped like the game's minimap (challenge sword, "?").
- [ ] T117: a boss challenge room shows the bloody sword; an ordinary one doesn't.
- [ ] H3, T113: hearts under Curse of the Unknown, and the white-fire ghost form.
- [ ] `/watch` `left:` lists each room once (mod 0.7.7).

## Drawing (0.8.0, needs a new test build)
- [ ] T153: draw Fine, Bold and Shade by finger: are the weights right? Shade a large area, then keep drawing: any lag or stutter?
- [ ] T155: two-finger tap undoes one stroke each time, leaves no stray dot, and doesn't fire when you rest a finger while drawing.
- [ ] T154: circle a room, move around, press Select, go through the mirror, take the stairs: the drawing stays with its room, then clears. Heavy shading, then change rooms: any hitch?

## Menus and waiting page
- [ ] T125 (mod 0.7.9 + new test build): exit to the menu: the waiting screen comes at once, no long black. Die and wait 30 s: the tabs stay. Then leave: fades at once. Die and restart: straight to the new run. Restart mid-run (R, or the game's controller combo if T110's test finds one): note any black. Start a new run and continue one: note when the welcome screen starts to fade, against the game's loading screen (the first run after launching the game gets no early fade).
- [ ] T121: no Back on Settings, Help, About, Language; Performance page from About.
- [ ] T167, restart (needs mod 0.7.22 uploaded; the released app is enough): start a throwaway run, pause, hold the time line and tap "Restart now". If nothing happens, tap "Restart on resume", close, and unpause. Note which one restarted, what the "Restart test" line says, whether Schoolbag picked up the new run, and send Copy state. Decides T173 (the R Key).
- [ ] T167, language (same upload): hold the time line in a run and note the game language it shows. Then set the game to Japanese in its Options (main menu only), start a run, look again, and send Copy state. Japanese because its code is the likeliest to differ from the app's. Decides T172 (Banner language).
- [ ] Passive icons (needs a new test build): pause with no card or pill, icons keep their size; on a cursed floor no curse icon at top right, and tapping the passive one shows its name; same for a challenge goal; Greed Mode header has text only.
- [ ] T114: the redrawn Gamekid icon.
- [ ] T119, T120: waiting drawings have even line weight and no doodle showing through.
- [ ] T126 (new test build): watch the greed drawings' frames on the waiting screen; no outline thins out or breaks up.

## Numbers to capture
- [ ] P2, P6: `/watch` `perf` and state `avgMs`; logcat first-search ms.

## Looks to review
- [ ] T103b: random floor decals on the floors that weren't mocked up (Dynamic backgrounds), and whether Angel's decals are the right darkness (T103a's open question).
- [ ] Very sparse floor decals (one floor in three): over a few floor changes, do plain, very sparse and sparse all turn up and read well?

## Older checklists not yet confirmed
- [ ] `thor-checklist-0.7.0-ebb.md` (boss bars).
- [ ] T4 (leftovers on the map).

- T136 (test.143): bigger pickup counters and lighter shadow, including golden and giga bombs; do the 3.5x icons look uneven? No pale second sheet on welcome, Settings, Help, About.

- T137 (mod 0.7.11): pick up an item or trinket; the description has a thin outline like the game's, not a black block.

## Launch fade (T141; test.150, mod 0.7.15)
- [ ] With `--luadebug`: open Schoolbag, then launch Isaac and press nothing. Black and blank parchment; about when the title screen appears the wall fades in, then the drawing and icons. Note whether it was early or late, by how much (with and without skipping the intro).
- [ ] Open Schoolbag with Isaac not running and wait: it fades in at 2 minutes. Open it again (close first) and tap the black: fades at once, and the tap does nothing else.
- [ ] Open Schoolbag with Isaac already at the menu: black until a tap or 2 minutes; during a run, the run fades in from black.
- [ ] With Schoolbag open on the between-runs page, close and relaunch Isaac: back to black, then the fade again.
- [ ] The controller still goes back to the game after opening, during the black.
- [ ] About has no start-up lines at the bottom.
- [ ] T144 (needs a new test build and mod 0.7.16 uploaded): leave a beggar and a slot machine unpaid in one room, then walk away: the Map shows the beggar's face and the slot icon there.

## Map rooms and icons (needs a new test build and mod 0.7.16 uploaded)
- [ ] T145: the Map's rooms are the game's bigger ones; follow and whole floor (Select) both read well, also on a 13-wide floor (rooms are small there); no mark touches an outline; no "+".
- [ ] T146: leave behind a slot machine, a blood donation machine, a beggar that isn't the plain one and a soul heart: each has its own icon. A shop with only a donation or restock machine has no red dot. A crawlspace shows its ladder.
- [ ] T146: a mimic chest looks like a plain chest while you're in its room and after leaving shows as the game's map does; compare.
- [ ] T147: in the Void, every boss room is one small room on the Map (compare with the game's map), Delirium's too, also after entering it.

## What hiding the game's HUD loses (any build)
- [ ] With Schoolbag running, use a fortune teller machine until it gives a fortune: does its message show on the top screen?
- [ ] With Schoolbag running, start Boss Rush: does the wave count show on the top screen?

## Jacob & Esau's trinkets and pocket items (needs mod 0.7.16 uploaded)
- [ ] T148: compare with the game's own HUD, in both "Jacob+Esau Controls" settings, with and without Drop: one and two trinkets (order), two pocket items (the tiny one), a pill (unknown "???" and known, its picture), a rune or soul stone (its picture), names in place, hearts clear of the bars, HUD Offset 0 and 10.
- [ ] T149 (needs a new test build too): playing as Jacob and Esau with the game's HUD hidden, the bottom screen has no trinkets, pocket items or names on any tab, paused too; with the HUD shown (or an older mod) the two rows are there.

- **0.7.17 mod + 0.7.7 app:** the app still connects and draws; `http://127.0.0.1:8089/watch` still opens in the Thor's browser; Technology's description reads in full, and pool icons without names are recognisable.

## Transformation banner (needs mod 0.7.23 uploaded)
- [ ] T175: become a transformation: its name shows once with the HUD hidden and once (the game's own) with the HUD shown; continuing that run doesn't show it again.
