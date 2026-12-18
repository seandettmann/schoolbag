# Thor test checklist: app 0.5.0 / mod 0.5.0

Everything here was verified off-device only (Render, the off-device checks, the mod's stubbed tests). The game and the Thor are the real test. Note anything off with a photo and what you were doing; "Copy state" on `/watch` captures the state. The list of what is still unverified is at the end.

## Before you start
- [ ] Mod 0.5.0 installed: in GameNative untick, then re-tick Manage Workshop (it doesn't auto-update). The Workshop upload is started on Sean's say-so.
- [ ] App 0.5.0 installed (About shows the version).
- [ ] The Hide the game's HUD setting is On (hearts on the top screen only draw while the mod hides the game's HUD).

## The two active templates and the tuck
- [ ] One active: large (10x) at the top left, its charge bar beside it.
- [ ] Two actives (Schoolbag): a big first and a small second, tucked together with 6 points between their outlines; the bars match their items' heights.
- [ ] Fully charged items (the white outline): the two still sit 6 points apart, nothing overlaps.
- [ ] Try a few pairs: a tall one with a wide one, D6 with a small item, the same two swapped.
- [ ] Pick up a second active, drop one, swap them: they slide and resize between the layouts.

## Charge bars
- [ ] The bars fade out and back in on pick up, drop and swap, instead of sliding.
- [ ] A Battery's extra charge fills the bar a second time, in gold.
- [ ] A single active at 10x: the bar's height matches the item, not a fixed size.

## Floor-change fade
- [ ] Take a trapdoor: the old map fades out, the new one in, while the background crossfades; no black frame.
- [ ] Floor loading silence of a few seconds: the between-runs page does not appear.
- [ ] Moving between rooms and switching tabs does not fade the map.

## Run start and run end
- [ ] Start a run: the welcome page fades out and the HUD fades in over the floor's background.
- [ ] End a run (die or win): the same backwards, back to the page.
- [ ] Close the game or lose the connection for under 10 seconds: the HUD stays up (the grace); after 10 seconds it fades to the page.
- [ ] Taps are ignored for about a second while a run fade lasts, then work again.

## Backgrounds
- [ ] Settings > Backgrounds: changing the value crossfades, also between runs.
- [ ] Pale, Dirt and Dynamic each read fine (the Dirt colour is the 3DS Basement's lighter red-brown; Dynamic no longer uses it).
- [ ] The welcome page shows the pale wall in every mode.

## Hearts on the top screen (mod)
- [ ] Hearts, shields and extra lives (xN) sit in the bottom left corner of the top screen; the app's bottom screen draws none.
- [ ] The row is 304 px wide (six hearts at the game's own spacing); a seventh heart starts a second row.
- [ ] All the kinds: red, soul, black, bone, rotten, golden, broken, eternal; Keeper's coin hearts.
- [ ] The Lost: his starting Holy Mantle shows as the plain Holy Mantle icon at the first heart place; broken after a hit.
- [ ] Change the game's HUD Offset: the hearts move with it, also while paused (including the pause menu).
- [ ] Curse of the Unknown: no hearts drawn.
- [ ] Jacob & Esau: their own corners as before, nothing new; co-op: the game's HUD returns.

## Mouse readout on /watch (mod)
- [ ] Open `http://127.0.0.1:8089/watch`: the "mouse:" line shows a position, whether the left button is down, and a press count.
- [ ] Tap the top screen: does the count go up and the position follow your finger? This decides whether a tap toggle for the hearts is possible.

## Dirt colour and the Time line
- [ ] The Time line ("Time: HH:MM:SS") at the bottom of the parchment is in the game's own font and readable on every background.
- [ ] Text and numbers read well on Dirt (its own lighter inks).

## Pocket items
- [ ] Two pocket items: the second tucks in beside the first, tilted, pixel-tight, nothing overlapping.
- [ ] Swapping them slides them to each other's place; cards turn over.

## Notes and Next goal
- [ ] Notes: transformations with items held and Look for; Look for shows only items you have unlocked.
- [ ] Next goal: shows the next completion mark for your character and what it unlocks; tap an icon to read its name.
- [ ] A grouped goal (a Tainted character) shows all missing marks together; four marks as a 2x2 grid.
- [ ] A tap stays put when you change tabs and clears on a new run.
- [ ] In a challenge: "No marks in challenges". With an older mod: "Can't read your save's marks".

## Timing (P2: needs a mod and an app built after 0.5.0)
- [ ] `/watch` `perf` shows render, draw, update and scan times (`renderAvgMs`, `drawAvgMs`, `updateAvgMs`, `scanMaxMs`, `leftoversMaxMs`, `saveMaxMs`, `luaKb`) after 10 s with the HUD hidden; note them with and without the app reading, single player and Jacob & Esau.
- [ ] The values are not all whole milliseconds (the clock now ticks finer than 1 ms).
- [ ] `adb logcat -s Schoolbag` shows one line with the ms and thread the first time each new active pair, pocket pair or trinket pair appears, and nothing on later frames.

## Hearts (H3: needs mod 0.5.1 and app 0.5.1)
- [ ] Resuming a run shows no hearts on the lower screen at any moment, Keeper's coin hearts included.
- [ ] Under Curse of the Unknown the `?` heart shows on the top screen in the hearts' place, nothing over the active item on the lower screen.
- [ ] The top-screen hearts are at the larger size (a six-heart row is about 380 px wide on the 1920 x 1080 screen).
- [ ] Twelve hearts plus a Holy Mantle stays on two rows, the extra ones carrying on to the right of the second row.
- [ ] White-fire ghost form (Downpour II or Dross II): the hearts fade to partly see-through over about half a second, the mantle takes the first slot with the hearts to its right; leaving the form fades them back.
- [ ] In the ghost form the hearts' numbers are still readable and the Curse of the Lost flag clears when Isaac returns to normal (if not, capture `/watch`).
- [ ] The real Lost (no hearts) looks as before; Jacob and Esau and co-op unchanged.
- [ ] `/watch` `perf` render and draw times with hearts, before and after (P5).

## Waiting page (W1: app only)
- [ ] The opening, between-runs, win, death and saved pages show the parchment with one big drawing, centred about 10 px above its middle; no logo, subtitle, divider, menu words or corner doodle.
- [ ] The drawing swaps its two frames steadily, and a different drawing shows each time the page appears (back from a page, after a run).
- [ ] The Gamekid, Magic 8 Ball and Polaroid icons sit in the tab column (Settings, Help, About, top to bottom), all lit; the pencil and eraser are under them.
- [ ] Tapping an icon opens its page with a buzz and the Pop; its icon is lit and the other two dim; tapping the lit icon returns to the waiting page; tapping another icon switches page.
- [ ] Settings, Help, About and Language look as before; Back still works; Settings' Language page keeps the Settings icon lit.
- [ ] The line weight of the big drawing looks like the game's little pictures (about 10 px), not heavier.

## Run start and end: the black hold (W3: app only)
- [ ] Starting a run: the page's drawing and the tab icons fade out in about 0.3 s, the backdrop sinks to pure black by about 0.8 s, and only the empty parchment shows on black (the lower screen's OLED looks fully off around it).
- [ ] The black holds for at least 3.0 s, longer if the run's first state is slow; then the floor backdrop fades in over about 0.6 s and the HUD over about 0.4 s after it.
- [ ] Ending a run (death, win, save and quit, game closed): the HUD fades out, the floor sinks to black, the parchment holds on black for at least 3.0 s, then the pale wall fades in and the page and its icons last. The death page now shows at least 3.0 s after the run ends: judge whether that feels too long.
- [ ] A floor change mid-run, the mirror world and Ascent show no black (the F1 fade as before); a floor loading for up to 10 s keeps the HUD with no fade out and no black; the game answering again within the 10 s shows no black.
- [ ] Locking the screen or switching apps during the hold and coming back: it carries on or has finished, never stuck black.
- [ ] If a run's first state never gets its room and floor (the mod's floor section failing while the game answers), the black still ends by about 8.8 s and the HUD comes back without its floor, never hanging on black.
- [ ] Taps are ignored for the whole transition (about 4.8 s at the shortest): how that feels.

## Draw and erase (W2: app, and the mod's `session` id)
- [ ] Out of a run: tapping the pencil clears the parchment's big drawing (the paper's baked doodles stay) and three small size pips appear above the eraser; drawing with a finger leaves an 8 px dark line with no pale edge, hard-stepped, with no visible lag.
- [ ] Out of a run: tapping the pencil again goes back to the drawing and the pips go; tapping it a third time shows your strokes again where you left them.
- [ ] Out of a run: opening Settings, Help or About ends draw mode (pips gone, strokes kept); the pencil or eraser on an open page closes it and starts draw mode.
- [ ] In a run: draw mode lets you draw over the Map, Items and Notes; the line has a pale edge so it reads on the dark backdrop; swipes and taps on the page do not act while drawing, but the tab icons, pencil and eraser still do.
- [ ] In a run: strokes on the Map are not on Items or Notes (each page its own), and are back when you return to the page; pausing and resuming keeps them; tapping the pencil again leaves draw mode and keeps the strokes.
- [ ] A run ending (death, win, save and quit, game closed) clears the run's strokes; a floor loading or the game answering again within 10 s keeps them.
- [ ] Out-of-run strokes survive a run starting and ending; they are cleared when Schoolbag is launched again, and when the Isaac game is closed and started again (the app learns of it when the mod next answers, so check after the next run starts); not when the app is only switched away and back.
- [ ] Eraser: tapping it selects it (the pencil dims) and a thin ring follows the finger at the true size; tapping it again cycles Small (24 px), Medium (48), Large (96); the pips fill to match; the pips show only while draw mode is on, whichever tool is lit; a long press on it does nothing.
- [ ] Erasing takes out the pencil's pale edge with the line, and clears the pixels under the ring with hard edges.
- [ ] A mod without the `session` field (0.5.0 or older) never clears the out-of-run strokes by itself.
- [ ] Frame rate while drawing and while a finger moves quickly (About's speed lines): the strokes are blitted from an offscreen bitmap, but the whole HUD still redraws on each touch move.

## Known unverified (not checked in the real game)
- The top-screen heart offset units: the bottom-left anchor's HUD Offset step is derived from Jacob's and Esau's measured units, not measured itself.
- The eternal heart's half cut: the white half is the game's half heart turned and cut to one half (an 8 point clip); how it lines up with the game's art is untried.
- The coin-heart animation names used for Keeper (`CoinHeartFull`, `CoinHeartHalf`, `CoinEmpty`, `BrokenCoinHeart`).
- The Lost's mantle count: that the game's effect count is 1 at the start and falls to 0 when it breaks.
- The per-frame draw cost of the mod's hearts and of the app's fades on the Thor (`perf` on `/watch`, About's speed lines).
- The first search of a new active pair on the Thor: the tuck's placement is worked out once per pair (about 74 ms cold, about 6 ms warm on a desktop), which may show as a hitch the first time a pair appears.
- W2's touch handling (`HudView`) and the stroke bitmap (`CanvasPainter.ink`) have never been compiled or run: the off-device checks drive the core `Ink` only.
- `HudView` and `CanvasPainter` compiling and running for real: their first real Android compile is the App workflow's gradle build; only the off-device checks (which run the core package) ran.
- The Pale and Dynamic text ink flipping during the Backgrounds crossfade (dark text to light, or the reverse), which may show a frame of poor contrast.
- The welcome page always draws the pale wall, so the Backgrounds crossfade can't be seen there.
- Taps ignored for about 4.8 s at the shortest during run start and end (the intended behaviour since W3; how it feels is not known).
