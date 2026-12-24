# Schoolbag

[![Made with Claude](https://img.shields.io/badge/made%20with-Claude-6A5C52)](#made-with-ai)

Schoolbag, a dual-screen companion for The Binding of Isaac: Repentance+,
comes in two pieces:

- **The mod** (`mod/schoolbag`) runs inside the game and sends your run to
  the app. It never changes the game. Get it from the
  [Steam Workshop](https://steamcommunity.com/sharedfiles/filedetails/?id=3846036075).
- **The app** (`app/`) shows your HUD on the bottom screen of an Android
  handheld like the AYN Thor. Get it from
  [GitHub Releases](https://github.com/seandettmann/schoolbag/releases), through
  Obtainium.

## How it works

Your items, map and notes move to the bottom screen, laid out like the New 3DS
version's, on its parchment, so the main screen is just the game. The game's
banners (floor names, items, pills and cards) and the boss health bar still
show up top, and so do your hearts, shields and extra lives: the mod draws
them in the bottom left corner of the top screen while it hides the game's HUD
(not for Jacob & Esau, who have their own corners).

The game's own HUD comes back by itself:

- **In co-op,** since the other players only see the main screen. (Jacob &
  Esau count as one player, so it stays hidden for them; the mod then draws
  their active items, charge bars and hearts itself.)
- **On Tainted Cain, while his Bag of Crafting is full,** so you can see
  what it will make. It hides again once he crafts.
- **When the app closes,** a few seconds later, so you're never left without
  a HUD.

## On the bottom screen

**On every tab:**

- Your active item at the top left, large when you hold one and a big first
  and a small second, tucked together, when you hold two (the Schoolbag's
  second active), each with a charge bar as tall as its item (a Battery's
  extra charge fills the bar a second time, in gold). Picking up, dropping or
  swapping an active slides the items and fades the bars.
- Coins, bombs and keys in a column under the active item, in the game's own
  number font.
- Your trinkets in the bottom left corner.
- Your pocket item on the right, above the tab icons; a second pocket item
  tucks in beside it, and swapping them slides them to each other's place
  (cards turn over).
- The run's clock at the bottom of the parchment; along the top, the wave in
  Greed mode (instead of the clock), the curses as icons and, on a challenge,
  the challenge's icon.
- Tap the challenge icon to see its name and goal; tap a curse's icon to see
  the curse's name. The strip closes when you tap it again, tap another tab,
  or after 6 seconds.
- The hearts are not on the bottom screen while the mod draws them on the top
  one (see above); with an older mod, or when the mod can't, the app draws
  them as before.

**The tabs** (a map, a box and a book down the right edge; a tap on one
makes its icon pop and buzzes the Thor):

- **Map:** the floor's map, as much as you've uncovered. By default it follows
  you, keeping your room in the middle; the game's Map button (Select)
  switches between that and the whole floor. Rooms show small marks for
  what's still lying in them, as you last saw it: pedestal items as their own
  pictures (or "?" under Curse of the Blind), and one icon each for chests,
  trinkets, cards and runes, pills, hearts, batteries, keys, bombs, coins, and
  slot machines or beggars not yet paid off. Needs mod 0.4.0 or newer for the
  marks. Reaching a new floor fades the old map out and the new one in.
- **Items** ("My Stuff!"): everything you've picked up, in order, five across.
  Tap one to narrow the grid and see its name, room icons for the item pools
  it can come from (treasure, shop, boss, devil, angel, secret, library,
  curse, planetarium, ultra secret) and its description. Once something counts
  toward a transformation, it is listed under the items with what you hold;
  tap it for the items to look for (only ones you've unlocked, when the mod
  sends your save's progress). Jacob and Esau stand side by side, each with
  their own items and transformations.
- **Notes:** the devil, angel and Planetarium chances, your speed, tears,
  damage, range, shot speed and luck as pause-screen marks (a change shows as a
  number for a moment), and the next completion mark to go for with what it unlocks (needs
  mod 0.5.0; with an older mod it says it can't read the save's marks). Tap an
  icon to read its name.
- **Switching tabs:** tap a tab or swipe sideways. Select jumps to the Map;
  otherwise the tabs stay where you put them.
- **Restart the run:** with the game paused, hold Select and X together on a controller for a second, like
  holding R on a keyboard (gamepad only; needs mod 0.7.2). Select doesn't switch the app's tabs while the game is paused.

**Backgrounds:** one setting, **Settings > Backgrounds**, with three values (tap it to cycle):

- **Pale:** the welcome page's pale wall on every floor and in every room, with dark text.
- **Dirt:** a flat, lighter, redder brown (the New 3DS Basement's average colour), with light text.
- **Dynamic** (the default): the same brown with the game's own floor under it. Each floor has its
  look (the Basement's tile, the Caves, the Depths, and so on, down to the Dark Room and Home); the special
  rooms (shop, secret room, arcade, library, sacrifice room, devil room, angel room, Isaac's room,
  barren room, dice room, Planetarium, I AM ERROR) show their own floor instead; a curse room shows the floor
  under a red tint. Light text.

Backgrounds fade when you walk into a room and crossfade when you change the
setting (also between runs, though the welcome page always shows the pale wall). The pages
sit on the New 3DS parchment, which has doodles of its own; the app draws no wall doodles.

**More:**

- **Characters:** Jacob & Esau (a header row for each brother, and a split
  My Stuff!), what's in Tainted Cain's Bag of Crafting, and hearts of every
  kind, shields and extra lives (drawn by the mod on the top screen; The Lost's
  starting Holy Mantle shows as the plain Holy Mantle).
- **When you die,** Isaac's ghost shows on every tab, with a drawing from
  the game's loading screens.
- **Screen care:** the picture shifts very slightly over time, to protect the
  screen. The app has no brightness or dim setting: brightness and sleep are
  the Thor's own.
- **Between runs:** a welcome page in the style of the game's title screen
  (starting a run fades it out and the HUD in over the floor's background;
  ending a run fades back, and a silence of up to 10 seconds, such as a floor
  loading, keeps the HUD up), with one of the game's loading-screen drawings and a line from
  Isaac about what's going on (starting up, how the last run ended, or a
  problem and what to do about it), and **Settings**, **Help** (what
  Schoolbag needs) and **About**.
- **Settings:** **Hide the game's HUD** (on by default), **Backgrounds** (Pale,
  Dirt or Dynamic, see above), **Banner language** (Automatic follows the Thor's;
  English, Spanish, German, French, Russian, Japanese, Korean and Simplified
  Chinese).

**On the top screen,** while the game's HUD is hidden, the mod draws the
banners itself: the name of a floor, item, trinket, card or pill in the
game's ink, with an item's, trinket's or card's description under it in
white with a dark outline, and an active curse's name on a paper strip under
the floor name. The boss health bar is drawn too.

## Installing

1. **Mod:** subscribe to Schoolbag on the
   [Steam Workshop](https://steamcommunity.com/sharedfiles/filedetails/?id=3846036075).
   On the Thor, GameNative installs and syncs it.
2. **Launch option:** add `--luadebug`. In GameNative, it goes in the game
   container's Exec Arguments; in Steam on a PC, right-click the game →
   Properties → Launch Options. Without it, the mod only shows "Schoolbag is
   offline" at the top of the screen.
3. **App:** download the APK from this repo's
   [GitHub Releases](https://github.com/seandettmann/schoolbag/releases) and install it,
   or add the repo to Obtainium, which also tells you when there's an update.
4. **Bottom screen:** in Cocoon, make Schoolbag Isaac's companion app, so it
   opens down here with the game.
5. **Play:** start a run. The app connects by itself, and shows its
   welcome page while Isaac starts up (it takes a minute or two).

The same three steps are on the app's **Help** page.

Good to know:

- `--luadebug` gives every Lua mod you have installed access to your files
  and the network, not just Schoolbag. Only use it with mods you trust.
- Turn off any other mod that hides the game's HUD. It would keep the HUD
  hidden when Schoolbag needs it back.
- Opening the app doesn't take the controller away from the game. If the
  app ever says **"Tap the top screen to play"**, tap the top screen once.
- Keep the app and the mod on the same middle number (0.7.x with 0.7.x).
  With an older mod, the app still works, but the Map has no marks (before mod
  0.4.0), the app draws the hearts itself (before 0.5.0) and the Notes tab
  can't read your save's marks (before 0.5.0).

## Status

**The latest public release is app 0.7.1** (Dec 19 2026). It works with the
0.7.x mod, which is public on the
[Steam Workshop](https://steamcommunity.com/sharedfiles/filedetails/?id=3846036075).

Some of what this page describes is newer than 0.7.1 and is only in test
builds so far, such as the stats on the Notes tab and the transformations
under your items. They're listed under 0.7.5 in [`CHANGELOG.md`](CHANGELOG.md).

The mod is tested against a stand-in for the game's API (see `tests/`) before
each upload. Testing on a real Thor is still under way, and the newest
features haven't all been checked there yet. If something looks wrong, please
[open an issue](https://github.com/seandettmann/schoolbag/issues).

What changed in each version is in [`CHANGELOG.md`](CHANGELOG.md).

## Roadmap

**Next**
- **The map's odd spots:** on a Burning Basement some rooms drew apart from
  the rest and a treasure room didn't show. The mod only sends rooms the game
  has displayed, and the app draws each from its grid index, so the cause
  isn't known; it may be the game's own look (a Compass shows special rooms
  without the rooms between). To tell, capture `/watch` -> **Copy state** on
  that floor, with a photo of the game's own minimap.
- **Reference captures:** stills or short clips of the game next to
  Schoolbag, to check timing and behaviour.
- The Boss Rush and Hush countdowns, transformations, and what killed you.
- **Finishing the testing on the Thor:** the 0.5.0 features (checklist in
  [`docs/thor-checklist-0.5.0.md`](docs/thor-checklist-0.5.0.md)) and the 0.4.0
  ones ([`docs/thor-checklist-0.4.0.md`](docs/thor-checklist-0.4.0.md)), banners,
  boss bar, the Bag of Crafting and death, and Jacob & Esau's top-screen
  corners (their position at other HUD Offset values, the second active's
  spot, eternal and gold hearts, where extra lives and shields sit, a third
  row of hearts, and drawing under the pause menu).
- **Not designed yet:** ascension when dying, boss-specific health bars, passive
  run icons (the mod would have to send the data first), and the 6 point
  alignment of the two actives for the trinket and pocket spots.
- **Jacob & Esau, later:** hearts flashing when hit, the full-charge flash,
  battery overcharge in the twins' corners; the stat-change flashes, lives
  count and pocket swap animation in the twin header rows; and the same
  layout for Tainted Forgotten and Tainted Lazarus, if it feels necessary.

**Parked** (on hold, with the work kept)
- **Pill tracker:** a page of all 13 pill colours, each named once you've
  identified it in the run, so nothing is spoiled. Designed as a "Pills" tag
  on the Items tab; the mod already sends the data (`players[].pills`).
- **Co-op on the bottom screen:** the mod already sends every player, but
  how to show several at once isn't designed. Local co-op on a handheld is
  unusual.
- **A blood stain on the welcome page** for Hard and Greedier, as in the
  game's character select. Without REPENTOGON, mods only see the difficulty
  during a run, so it could only show after such a run.

**To revisit**
- **Tainted Cain's crafting preview** on the bottom screen, so the game's
  HUD can stay hidden while his bag is full. Needs the game's mod API to let
  mods read the bag's result, or a calculation that's reliable on Repentance+.
- **D Infinity's selected die:** the app shows the plain D Infinity, not the
  die it's set to. The game keeps the choice in the item's hidden value
  (`VarData`), which mods can't read without REPENTOGON. The likely way: the
  mod follows the drop button while D Infinity is held (a best guess, saved
  with the run, marked "not sure" when it can't be certain), as it does for
  the Bag of Crafting. Needs first: a photo of the game's HUD on two
  different dice (which pictures it uses, and where the cycle starts), and,
  if the game has its own D Infinity pictures, those from the extraction.

## Technical details

### How the mod and the app talk

The mod listens on `127.0.0.1:8089` (loopback only, so nothing outside the
device can reach it). The app says hello over UDP once a second, and the mod
sends it the state whenever something changes (and once a second anyway).
If UDP doesn't get through, the app asks over HTTP instead, about ten times
a second. The mod never makes the game wait on the app. The format is in
[`docs/protocol.md`](docs/protocol.md).

Without `--luadebug`, the game doesn't let mods open network connections or
read files. That's why the mod needs it, and why it opens those up to every
other mod too. When the mod can't listen, its offline banner says why:
"Needs --luadebug", or "Port 8089 is busy".

### The save's collection

The game's mod API can't tell which items you've collected on a save
(REPENTOGON can, but isn't out for Repentance+). So the mod reads the game's
save file itself, once each run, and Look for only names items the
save has. From the same file it reads the character's completion marks and
unlocked achievements (the protocol's `progress`), which the Notes tab's Next
goal and My Stuff!'s Look for use. Items you're holding count too, since the game only
saves between runs. If the save can't be found or read, every item is
described. The test page (`/watch`, below) shows how it went, or where it
looked.

### Hiding the game's HUD

While the app is reading, the mod hides the game's HUD on the main screen.
It comes back a few seconds after the app stops reading, when the run ends,
and on the menus.

The game only lets mods show or hide the whole HUD, not parts of it, so
hiding it also hides the game's floor, item, pill and card banners and the
boss health bar. The mod draws those itself, with the game's own art and
the game's words sent over by the app (in the language set in **Banner
language**; Automatic follows the Thor's). Each banner is the name in the
game's ink with the game's own line under it, as in the game: an item's,
trinket's or card's description in white with a dark outline, and an active
curse's name on a paper strip under the floor name (pills *used* show the
name alone, as the game's do). **Hide the game's
HUD** in the settings (on by default) can turn all of this off, leaving the
game's HUD, banners and boss bar alone.

Co-op means two or more people, one per controller. Jacob & Esau is one
person, so the HUD still hides. On Tainted Cain, the game only shows what
the Bag of Crafting will make inside its own HUD, and mods can't read it,
so the HUD comes back while the bag is full. On the bottom screen, Schoolbag
shows what's in the bag (the mod follows what goes in).

Another mod that hides the HUD would keep it hidden when Schoolbag brings
it back, which is why it should be off.

### The controller

When the app opens, Android gives it the controller, as it does any app
that opens last. Schoolbag hands it straight back to the top screen, so you
don't need to tap there first. Android only lets the system move the
controller between screens, so on the Thor this goes through the system
helper in AYN's firmware (the one behind its "Run Script as Root").
Schoolbag asks it for that one thing only, and only in the first few
seconds after opening. Where the helper can't be reached (with the Thor's
**Force SELinux** on, say), the app says "Tap the top screen to play".

Taps on the bottom screen leave the controller with the game. If taps ever
start taking the controller (a Thor update could change how this works),
set the Thor's **Focus Mode** to keep focus on the top screen.

If the app opens on the top screen (opened by hand, say), it moves
itself to the bottom one.

### The bottom screen

- **Layout:** the New 3DS layout on a 1240 x 1080 point screen: the parchment
  and map area at 4x, the side columns at 5x. The active item at the top left
  has two templates: one active at 10x, or two actives with the first at 8x
  and the Schoolbag's second at 4x, tucked so their drawn outlines are 6
  points apart (worked out once for each pair of items), each charge bar as
  tall as its item. The clock ("Time:") is drawn in the game's Team Meat 12
  font at the bottom of the parchment.
- **Tabs:** icons down the right edge (map, box, book), the open one bright
  and the others dimmed, with the pocket items above them and the pencil and
  eraser pictures below. A tap pops the icon.
- **Map:** drawn in the game's own minimap art, in a map area on the
  parchment that follows your room (Select switches between that and the
  whole floor). Trinkets sit in the bottom left corner and the pocket items on
  the right: the one you'll use next is large, the next one tucked beside it
  and tilted; they slide to each other's place when you switch. Between floors
  the map stays until the next one's arrives, then fades out and in.
- **Items:** the items you have picked up, in the order you picked them
  up, five across. Tap one to narrow the grid and see it with its name, rooms
  and description (the others fade). With more than one page, tap the arrows
  above and below the items or swipe up or down. Transformations you have
  something toward are listed under the items; tap one for what to look for,
  and tap the panel to close it. With more than four, tap the "+".
- **Notes:** the next completion mark to go for.
- **Along the top:** in Greed mode, the wave instead of the clock. Extra
  lives are drawn with the hearts (by the mod, when it draws them).
- **Fades:** a floor change fades the old map out over 250 ms and the new one in by
  600 ms while the background crossfades over 600 ms; a run start fades the welcome page out
  (300 ms) and the HUD in (600 to 1050 ms) over the floor's background, and a run end is the same
  backwards. Taps are ignored while a run fade lasts. The designs are in the tickets
  archive (`docs/tickets-0.4-archive.md`, F1 and F2).
- **Screen care:** the picture creeps a pixel at a time, up to 8 pixels
  from the middle. The app doesn't dim the screen or set its brightness
  (use the Thor's own brightness and sleep controls); it only keeps the
  screen on during a run and for 5 minutes after it. While the game is on
  its pause menu, the app reads the mod twice a second instead of ten
  times, and nothing dims.
- **Backgrounds:** one ground per run, set by Settings > Backgrounds (Pale: the pale wall; Dirt: a flat
  lighter, redder brown with light text; Dynamic: that brown with the floors' dark looks and the special rooms' looks on top,
  picked from the room's type and the floor's backdrop). Looks and the fade are cached per look. The design is in
  [`docs/backgrounds.md`](docs/backgrounds.md).
- **Map marks:** the mod records what's lying in each room while you're in
  it, per floor and per world (the mirror world has its own), and sends it
  as `map.rooms[].left`. The design is in
  [`docs/leftovers.md`](docs/leftovers.md).
- **The welcome page:** Isaac's lines are written in the game's own hand
  lettering, letters cut from its menus and unlock papers, and never repeat
  until each has shown. The loading-screen drawings come from a
  shuffled deck (57 on the welcome page, 14 on the death page) that's kept
  across restarts, so each shows before any repeats; see
  [`docs/loading-drawings.md`](docs/loading-drawings.md). A pencil line marks the entry you opened last, and
  a run starting closes whichever is open. **Help** lists the three things
  Schoolbag needs: the Workshop mod, `--luadebug`, and Schoolbag as Isaac's
  companion app in Cocoon.
- **About** shows the version, and how fast the app is drawing and reading
  the mod, for testing.

## For developers

```
app/                    the Android app (Java): core/ draws the HUD, the rest is the
                        Android side; dev/ renders a frame to a PNG on a computer
docs/protocol.md        what the mod sends (protocol 1)
docs/                   also the designs for the map marks (leftovers.md), backgrounds,
                        the loading drawings, REPENTOGON, and the Thor test checklist
CHANGELOG.md            what changed in each version (Keep a Changelog)
mod/schoolbag/          the Workshop mod: main.lua + metadata.xml, and resources/ with
                        animation files for the boss bar and the banners' longer paper
                        strip (they point at the game's own images)
tools/make_bossbar_anm2.py  writes the boss bar's animation file
tools/make_paper_anm2.py    writes the paper strip's animation file
tools/artbundle/        builds the app's art bundle from the game's extracted files
                        (the bundle is game art: it lives in a private repo);
                        build_bundle.py runs it, and cut_*.py scripts cut the
                        welcome page, drawings (cut_drawings), pool icons
                        (cut_pools), backgrounds (cut_backdrops), challenge goals
                        (cut_goals), twins, intro and scribbles
tools/draw_preview.py   draws the Workshop image, mod/preview.png
tools/draw_icon.py      draws the app icon's layers into app/icon/
tools/draw_icon_options.py  mock-up round for a new icon (four options, drawn in code)
tools/workshop_vdf.py   writes what steamcmd sends to update the Workshop item
tools/steam_login.sh    saves the Steam login the Mod workflow uses
tools/mock_server.py    a fake mod with scenarios, for building the app without the game
tests/                  runs the real mod against a stubbed game API, and checks the fake
```

**Fake mod:** `python3 tools/mock_server.py`, then open
`http://127.0.0.1:8089/state`. Switch scenarios with `/scenario/<name>`
(`/scenarios` lists them: normal, dead, loading, greed, shields, devil, offline…).
Add `--host 0.0.0.0` to reach it from another device on your Wi-Fi.

**Tests** (need Lua 5.3 and LuaSocket, e.g. `apt install lua5.3 lua-socket`):

```
python3 tests/check_mod.py    # the real mod, stubbed game, real HTTP
python3 tests/check_mock.py   # every fake-mod scenario against the protocol
lua5.3 tests/check_reminder.lua  # the "Schoolbag is offline" banner
lua5.3 tests/check_hud.lua       # hiding the game's HUD while the app reads
lua5.3 tests/check_banners.lua   # the banners and boss bar drawn in the HUD's place
lua5.3 tests/check_bag.lua       # tracking what goes into the Bag of Crafting
lua5.3 tests/check_net.lua       # never blocking the game, keep-alive, UDP, timing
lua5.3 tests/check_collection.lua  # reading the save's collection
lua5.3 tests/check_twins.lua     # Jacob & Esau's corners drawn on the main screen
lua5.3 tests/check_deals.lua     # the devil and angel deal chances
lua5.3 tests/check_leftovers.lua # remembering what's left in each room
lua5.3 tests/check_backdrop.lua  # the room's backdrop sent for the app's backgrounds
lua5.3 tests/check_options.lua   # the game's Gamma and HUD Offset
lua5.3 tests/check_hearts.lua    # the hearts drawn on the top screen
python3 tests/check_workshop.py  # the file the Workshop upload is built from
```

The app's own checks run off the device too (`Render`, `LineCheck`,
`WelcomeCheck`, `CardCheck`, `MapMarksCheck`, `DrawingsCheck`, and
`BackdropsCheck`, `PoolsCheck`, `ChallengeCheck`, `SwapCheck`,
`StyleCheck`, `SpotCheck`, `FloorFadeCheck`, `RunFadeCheck`, `NextGoalCheck`,
`LookForCheck` and others in `app/dev/`); [`app/README.md`](app/README.md) says how to run them.

`check_banners.lua` also checks that every card's line stays on its paper
strip: with `SCHOOLBAG_GAME` (a folder of the game's unpacked resources, with
`font/upheavalmini.fnt` and `other/pocketitems.xml`) and `SCHOOLBAG_WORDS`
(the art bundle's `strings/en.json`) set, the game's own cards in the game's
own font; without them, made-up lines. With `SCHOOLBAG_ART` set to the art
bundle, it also checks the descriptions and curse names of all 8 languages.

**Trying the mod:** copy `mod/schoolbag` into the game's `mods`
folder, launch with `--luadebug`, start a run and open
`http://127.0.0.1:8089/watch` in a browser (on the Thor, on the bottom
screen). That test page reads the mod twice a second, as the app does, so
the game's HUD stays hidden, and shows the values worth checking. The mod only
listens during a run, so on the menus the page says "No answer" (and a fresh
load of it there just fails to connect). It also
lists any **problems** (parts of the mod that failed) and the game calls that
didn't answer, and its **Copy state** button copies all of it, with the full
state, to paste into a chat or an issue. `/state` is the raw data. The game's
`log.txt` also shows lines starting with `[Schoolbag]`.

**Versions and releases:** the version is `versionName` in `app/build.gradle`
and `VERSION` in `mod/schoolbag/main.lua` (also in its `metadata.xml`). The app
and the mod share the middle number. The first change after a release raises
the version, and a push that leaves a released version unchanged fails the App
workflow ("already out").

- **App:** a push to `main` that touches `app/` runs the checks and builds
  the APK without publishing it. The App workflow's `prerelease` task makes a
  test build, a pre-release that replaces the one before ("Schoolbag 0.4.0
  test 16"); Obtainium skips pre-releases unless told to include them.
  `tools/check.sh` runs the same checks off GitHub. To release:
  write the version's section in `CHANGELOG.md`, then run the App workflow
  (Actions tab) with the task `release`; it publishes "Schoolbag X.Y" (tag
  `vX.Y.Z`) from `main` with that section as its notes and removes the test
  builds toward it. The workflow reads the game's art from the private
  `schoolbag-art` repo, so it never lands here; new art is pushed there
  before any app change that uses it.
- **Mod:** every push to `main` that touches `mod/schoolbag/` runs the mod's
  tests. The Mod workflow uploads the mod to its Workshop item (with a saved
  steamcmd login) only when started by hand, after the tests pass. GameNative
  then updates it on the Thor like any subscribed mod. The upload never
  changes the item's visibility.
- **Changelog:** [`CHANGELOG.md`](CHANGELOG.md) follows
  [Keep a Changelog](https://keepachangelog.com/): one `## X.Y.Z` section per
  version, with `### App` and `### Mod X.Y.Z` blocks of Added, Changed,
  Removed and Fixed. Its bullets are written for players, and become the
  release notes and the Workshop change note. `CLAUDE.md` has the rules.
- **Locals:** `mod/schoolbag/main.lua` is at Lua's limit of 200 locals in its
  main chunk, so new mod code goes inside a function of its own.

## Credits and game art

Schoolbag is an unofficial, fan-made dual-screen companion. It isn't made or
endorsed by Edmund McMillen or Nicalis, and it needs your own copy of the
game.

The Binding of Isaac and all of its art are © Edmund McMillen and Nicalis.
**No game art is in this repository.** The release APK is built with art
extracted from the maintainer's own copy of the game, using the game's
`tools/ResourceExtractor`. If the rights holders ask, releases will come down
promptly.

Inspired by [isaac-hud](https://github.com/SufficientOO/isaac-hud) and the
Eden Duo emulator's dual-screen
[companion for The Binding of Isaac](https://github.com/igawa6/eden-duo-companions#the-binding-of-isaac-afterbirth-and-repentance-dlc).

Boss health bars in the mod use
[Enhanced Boss Bars](https://github.com/Wofsauge/Enhanced-Boss-Bars) by
wofsauge, with sprites by Blind and Ferry. Further credits are in
[`mod/schoolbag/vendor/ebb/credits.txt`](mod/schoolbag/vendor/ebb/credits.txt).

## Made with AI

Most of Schoolbag's code, docs and design were written with Claude, Anthropic's
AI model. No AI image generator was used: the app's art is the game's own, and
the Workshop image and the app icon are doodles drawn in code.

## License

GPL-3.0 (see [`LICENSE`](LICENSE)). It covers Schoolbag's own code and docs. The game's art isn't in this repository and
isn't covered by it: it belongs to Edmund McMillen and Nicalis.

The files under `mod/schoolbag/vendor/ebb` and
`mod/schoolbag/resources/gfx/ui/schoolbag_ebb` are MIT-licensed, not GPL-3.0
(see the LICENSE there).
