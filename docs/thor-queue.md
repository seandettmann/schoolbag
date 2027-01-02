# Waiting on the Thor

Tests only the device can do. Remove a line when Sean reports it passed; full steps are in the ticket (search its number in `tickets-0.4-archive.md` or `tickets-0.4.md`) or the checklist named.

Before testing: mod 0.9.2 loaded (untick and re-tick it in GameNative's Manage Workshop) and app test build v1.0.0-test.208.

## Before 1.0, first
- [ ] With mod 0.9.2 and the released app 0.9.0, before installing the test build: start a run; Schoolbag connects and draws as before.

## Stats in the left column (T217, test.208; off-device only so far)
- [ ] Settings, STATS (paused and outside a run): tap stats on and off; a sixth does nothing; the Settings icon returns; resuming or another tab leaves.
- [ ] After updating, nothing shows in the lower left and the Stats page says "0 of 5 on." Close and reopen: your stats are still on.
- [ ] Faded numbers and icons are readable on each background, and the smallest size (two trinkets, as Bethany) too.
- [ ] Pick up a stat item: green or red amount beside the value for about 2 s; none when a run starts or a stat is switched on.
- [ ] One and two trinkets, Bethany and Tainted ???: 4 and 3 rows, nothing overlapping. Duality: one deal row.
- [ ] Jacob & Esau: Jacob's value over Esau's, each change on its own line.
- [ ] R Key still holds to restart; Settings taps land where aimed.

## PHD on the stats screens (T219, needs a new test build)
- [ ] Settings, STATS (paused and outside a run) and the stat log from Notes: the PHD takes the Gamekid's or Necronomicon's place at a good size, tapping it does what that icon did, and the usual icon is back on leaving.

## Stat change log, app side (T216, test.206 with mod 0.9.1)
- [ ] Notes: tap the stats, the list opens; tap a stat, its receipt; the lit stat or the paper goes back; the Notes icon closes it. Taps on the small stat icons are easy to hit.
- [ ] Swipe the list and a long receipt; pick something up while scrolled down (nothing jumps), and at the top (it appears).
- [ ] Each receipt's total matches the game's stat. A Lucky Penny shows its penny.
- [ ] Jacob & Esau: the heads switch brothers and keep the stat.
- [ ] Game in Japanese, Chinese or Korean: names show and fit (the off-device stills can't draw those letters).
- [ ] With mod 0.9.0, a tap on the stats does nothing.

## Stat change log, mod side (T215, mod 0.9.1, uploaded Jan 1; nothing here has run in the game)
Read each on `/watch`'s `stat log` line, then use Copy state. It must say "adds up" (it may say OFF BY for under half a second).
- [ ] Pick up a stat item: its own name, not `none`.
- [ ] Book of Belial, then leave the room: one row, `over: "room"`. Repeat with The Devil card: the card is named, not the book.
- [ ] A stat pill, normal and horse: right colour.
- [ ] A Lucky Penny, and an item that completes Spun: named.
- [ ] D4 or D100: one row. Tainted Eden hit: `reroll`.
- [ ] Money = Power while spending coins; Whore of Babylon at half a heart: one row each.
- [ ] Forgotten/Soul swaps; Tainted Lazarus flips; Clicker.
- [ ] Jacob & Esau: a speed item on Esau; Speed matches in both logs.
- [ ] Exit and continue, once in a room with a one-room effect on: still adds up.
- [ ] Late in a long run: `perf` update average and worst against 0.9.0, and the app's read time.
- [ ] The released app (0.9.0) still works as before with this mod.

## App 0.9.0
- [ ] T207, what's left (two things held passed Dec 29): as Tainted Magdalene with two waiting, the next in line is leftmost and Drop goes through them in the game's order. With no pocket active (Isaac), pills and cards look and sit as before.
- [ ] T208 and T213, what's left (the notice itself passed Dec 29): start a run, continue one and switch character (Tainted Lazarus): no notice (note any that appears in the first second). Jacob and Esau: Jacob's only. In Greed it shows in the empty spot. Long press still works while it shows. Note any stat that changes so often the time rarely shows.
- [ ] T209 and T210, picker: in draw mode tap Rainbow Baby: the page fades out and the picker fades in; tap him again and it reverses. Drag the hue strip (stays open), lift off the square, tap the colour bar or tap a crayon (picks and closes), tap outside (closes, no mark). Are the five crayons and the strip easy to hit? Try the Map and the waiting page, and with a large active held (it should not be covered).
- [ ] T210, paused: in draw mode pause the game: the Baby stands where the Gamekid would and opens the picker; turn draw mode off and the Gamekid returns. Passive icons stay clear of the Baby.
- [ ] T210, lines and icon: draw Fine and Bold by finger (weights right? any lag on a long scribble?), undo, then check Map strokes stay with their rooms. The crayon icon dims with the eraser (that it shows the picked colour, black too, passed Dec 29).
- [ ] Greed header: in Greed and Greedier neither the mode's text nor "Wave x/y" shows at the top, and the passive icon shows the mode.

## Mod 0.8.9 (boss bars and the intro, Settings icon; uploaded Dec 28)
- [ ] T205: walk into a boss room, once letting the "VS" screen play and once skipping it: no bar, not even a flash, until play starts, then at once; no hitch as play starts. The pause menu mid-fight still shows the bars, and a boss room entered again shows them at once. Copy the "boss bars" worst from `/watch` (it now includes the loading done under the intro).
- [ ] T206: with the Member Card, go down from a shop and back up, several times: no Settings icon at any point. The same for a crawlspace and its ladder, and the black market. A pause menu in a shop, a crawlspace or the underground shop still shows the icon, about 2.5 s after pausing (elsewhere as fast as before).
- [ ] T206, not known from the code (note any icon, and how long it showed): teleport cards and items, the Cursed room, mirror and mineshaft doors, Glowing Hourglass, R Key, Genesis, Death Certificate, Forget Me Now; continuing a saved run; the Dogma, Beast, Mega Satan and Mother changes and cutscenes (a cutscene or phase change in a boss room with no room change is the likeliest miss); an achievement popup during a run; a full-screen book or giant page longer than 2 s; the game over and victory screens.

## Mod 0.8.8 (performance, after upload)
- [x] T199 to T202: copy the live readings' "speed", "frame work" (now with `sockets`) and "boss bars" lines in a quiet room, a busy fight, a boss fight and paused, to compare with 0.8.7 (baseline table in tickets-0.4.md).
  - 0.8.8, paused, large room (Magdalene, Sean, Dec 28), avg/worst ms: state 3.24/4.46 (16 answers in 5 s), worst frame 9.56, render 1.91/10.03, draw 0.3/0.46, update 0/0, sockets 0.78/8.35, boss bars 0.01/0.02. Timings: run start 28.14, 2814 words in 29 slices (worst 1.79), longest gap 336 (mod 0.85).
  - 0.8.8, quiet room (new run, two readings), avg/worst ms: state 3.24/4.48 and 3.11/4.78 (61, 60 answers), worst frame 8.19 and 7.13, render 2.46/8.67 and 2.4/7.71, draw 0.35/0.63 and 0.34/0.75, update 0.76/0.94 and 0.72/1, sockets 0.76/3.78 and 0.78/4.54, boss bars 0.02/0.07 and 0.01/0.04. Note: the /watch page is itself an HTTP client, which makes the mod ask the sockets every frame, so sockets likely reads higher than in normal play.
  - 0.8.8, busy room, no boss (video, two readings), avg/worst ms: state 3.16/4.59 and 3.08/3.83, worst frame 8.97 and 8.59, render 2.42/9.61 and 2.42/9.23, draw 0.41/1.12 and 0.4/0.76, update 0.72/0.99 and 0.72/0.95, sockets 0.72/4.26 and 0.78/4.65, boss bars 0.08/0.68 and 0.07/0.21.
  - 0.8.8, boss fight, Larry Jr. (video, Dec 28), ms: at the bar's first appearance boss bars worst 89.77, draw 90.01, render 96.75 (0.8.7: 13.63, different boss). In the fight: render avg 3.6-4.1, draw 1.8-2.2, boss bars avg 1.5-1.85, usual worst 2.6-3.9, later single spikes 8.75-16.84. Cause of the first spike not known (suspect first load of bar pictures, unproven): compare a second boss fight without restarting the game.
- [ ] T200 to T202: boss bars appear at once, also for segmented bosses and bosses that appear mid-fight; the map, the crawlspace mark, pickups and health keep up.
- [ ] T203: jump into the chest after Isaac (and, when you can, Mega Satan's or a challenge trophy): no Settings icon during the whole cutscene and the load; the pause menu on the next floor shows it again.
- [ ] T204: hold Mysterious Paper for a floor, scrolled back in My Stuff!: nothing blinks and the list stays put; the trinket stays steady where held ones show. Note anything that still flickers, and which picture.

## Start and continue a run
- [ ] T194, T195 (mod 0.8.5, app 0.8.2; five continues passed and the timings line received, Dec 28): The game's HUD doesn't flash back at a run's start, and item banners have their words, also after closing and reopening Schoolbag mid-run. (Sean, Dec 28: runs great so far; the timings line and the rest not yet reported.)
- [ ] T123: no self-pausing at run start (one flicker may happen the first time); the blinking Gamekid icon is gone.

## In a run
- [ ] T198 (mod 0.8.7 after upload, app 0.8.3 test build): pick up a Lucky Penny with the HUD hidden and compare with the HUD showing: title "Lucky Penny", line "Luck up" under it, like an item; also once in another language (try Spanish).
- [ ] Issue #3, eternal heart (mod 0.8.7, after upload): with the HUD hidden, the white half shows on the right half of the last red heart and nothing sticks out past the heart; also with that heart full. (Only soul hearts passed Dec 29.) Fate, Act of Contrition or `spawn 5.10.4` give one.
- [ ] T197 (mod 0.8.7, after upload): Jacob and Esau under Curse of the Unknown with the HUD hidden show one ? heart each and no extra lives (`--luadebug` console: `curse 8`).
- [ ] Issue #3, white fire (Downpour or Dross II, HUD showing): after visiting the fire room, does the game's own map mark it? Screenshot.
- [ ] Issue #3, pocket active with a pill or card (such as Tainted Magdalene's Yum Heart, HUD showing): screenshot both screens, press Drop, screenshot again. How does the game show which one is in use, and does anything change on the bottom screen?
- [ ] T190 (mod 0.8.1, after upload): smelt Lazy Worm and Petrified Poop; both show on My Stuff! after the items, and stay after quit and continue. With Mom's Box and a golden trinket held, nothing you don't have shows.
- [ ] T191 (mod 0.8.2, after upload): in a new run, smelt two trinkets one at a time (higher-numbered first), quit and continue; My Stuff!'s order matches the game's. Also smelt two held at once (Smelter with Mom's Purse) and compare. (Sean, Dec 27: the order is right, also after quit and continue. Left: two held smelted at once.)
- [ ] T191 (mod 0.8.2, after upload): holding NO! unsmelted, it isn't on My Stuff!, also after quit and continue; smelt one, then pick up the same trinket again: listed once, with a golden copy and with Mom's Box too. If a held one still shows, copy `/watch` and say what you did just before. (Sean, Dec 27: a held trinket is not listed; the rest not yet reported.)
- [ ] T186 (new test build): Next goal is clear of the hanged man; two unlock icons are easy to tap; a single unlock with a long name shows "Unlocks:" and names itself on a tap; a three or four boss goal reads well.
- [ ] T176: My Stuff! with 0 to 5+ transformations: figures and pips are clear of arrows and time, order holds, tapping a figure opens its panel.
- [ ] T178: My Stuff!'s side arrows are easy to hit and page the right way (Isaac, Jacob and Esau by their names), and with Isaac's panel open the up and down arrows still work; two item rows clear the figures.
- [ ] T177: Jacob and Esau's transformations (side arrows page and wrap, figures open the panel); Stompy and Necromancer figures.
- [ ] T174: the vertical dividers look hand-drawn: Items with an item selected, and Jacob and Esau on Items and Notes.
- [ ] T169 to T171 (needs a new test build): every link on Help, About and Performance responds and the lit icon steps back up; Performance and Details show live numbers and the battery.
- [ ] T152 (new test build): with giga bombs, the icon's edge looks round and clear of its number.
- [ ] T150 (new test build): with a golden bomb, the icon matches the regular bomb's size and place.
- [ ] Mod 0.7.16: on Basement I, Notes shows devil and angel 0%, matching the game's Found HUD; Basement II shows chances again; Sheol, Cathedral or Blue Womb show 0%.
- [ ] T135 (new test build): Notes shows the chances and stat marks over Next goal; a stat item shows its change, then the marks; Jacob & Esau side by side; nothing left of the trinkets; Settings has no Stats row.
- [ ] T128 (new test build): hold the time line; the readings update; white on black; they scroll; Copy state pastes; Close; the controller still drives the game while it is open.
- [ ] T118: the passive icons don't move when you pick up or use a card.
- [ ] T96, T99: passive icons with a map item and a curse, playing and paused; Restock; challenge destination.
- [ ] T89: the Settings icon shows only on a real pause, not boss intros or floor changes.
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
- [ ] T172 (needs a new test build): every Settings choice responds, between runs and paused; with the Thor set to another language (try Spanish, then Japanese) banners follow it (English for Japanese) with no missing characters.
- [ ] T125 (mod 0.7.9 + new test build): exit to the menu: the waiting screen comes at once, no long black. Die and wait 30 s: the tabs stay. Then leave: fades at once. Die and restart: straight to the new run. Restart mid-run (R, or the game's controller combo if T110's test finds one): note any black. Start a new run and continue one: note when the welcome screen starts to fade, against the game's loading screen (the first run after launching the game gets no early fade).
- [ ] T121: no Back on Settings, Help, About, Language; Performance page from About.
- [ ] Passive icons (needs a new test build): pause with no card or pill, icons keep their size; on a cursed floor no curse icon at top right, and tapping the passive one shows its name; same for a challenge goal.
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
- [ ] T192 (mod 0.8.3 and test build 190), fortunes with the HUD hidden: a fortune machine's fortune shows and looks like the game's (compare with Game HUD on; 1, 2 and 3 lines); a prize shows none; the swish plays once. (Sean, Dec 27: fortunes show and look good, a prize shows no paper. Left: the swish, and a 3-line one.) With mod 0.8.4 (T193): is the paper solid enough now?
- [ ] T192 (same): a Fortune Cookie that drops nothing shows a fortune; the Rules Card shows one over its name banner; "You feel blessed!" shows from a sacrifice room and from a confessional.
- [x] With Schoolbag running, start Boss Rush: does the wave count show on the top screen? No, it is hidden (Sean, Dec 28).

## Jacob & Esau's trinkets and pocket items (needs mod 0.7.16 uploaded)
- [ ] T148: compare with the game's own HUD, in both "Jacob+Esau Controls" settings, with and without Drop: one and two trinkets (order), two pocket items (the tiny one), a pill (unknown "???" and known, its picture), a rune or soul stone (its picture), names in place, hearts clear of the bars, HUD Offset 0 and 10.
- [ ] T149 (needs a new test build too): playing as Jacob and Esau with the game's HUD hidden, the bottom screen has no trinkets, pocket items or names on any tab, paused too; with the HUD shown (or an older mod) the two rows are there.

- **0.7.17 mod + 0.7.7 app:** the app still connects and draws; `http://127.0.0.1:8089/watch` still opens in the Thor's browser; Technology's description reads in full, and pool icons without names are recognisable.

## Transformation banner
- [ ] T175: become a transformation: its name shows once with the HUD hidden and once (the game's own) with the HUD shown; continuing that run doesn't show it again.

## HOHOHO update (needs mod 0.7.24 uploaded and a new test build)
- [ ] T181: start a run with the seed H0H0 H0H0: Christmas Love, Stocking, Eggnog, Naughty List, Candy Cane and North Pole show their Christmas pictures and names (My Stuff!, Map leftovers, pickup banner with the HUD hidden), and the no-achievements trophy shows.
- [ ] T182: in that run, a room with a present and one with the tree shows the game's icon on the Map, and the present's mark goes once it's gone.

## Tainted Isaac "swapped next" probe (T218, needs the mod uploaded)
On `http://127.0.0.1:8089/watch` the player has a "swap probe" line. Turn Game HUD on in Schoolbag's Settings to see the game's white square. After each step, compare the square with both guesses, and tap Copy state if neither matches.
- [ ] With fewer than 8 items: tap Drop several times, past the last item. Does the square wrap at the last item or go on over empty slots?
- [ ] Hold Drop for a few seconds once: does the square move (on press, on release or not at all)?
- [ ] With a full set, move the square off the first slot and pick up an item: which slot is replaced, what does "last swap" say, and does the new item take that slot or go to the end? Compare the order with the Items the app shows.
- [ ] Swap twice in a row without pressing Drop: where is the square after each?
- [ ] With Birthright (12 slots): tap past the 8th and the 12th.
- [ ] Press Drop while paused, and during a pickup animation or room transition: did the square move?
- [ ] Quit and continue: where is the square? (The line starts again and says "reset by continue".)
- [ ] Lose or reroll an item another way (a reroll item, a sacrifice): where do the square and the order end up?
