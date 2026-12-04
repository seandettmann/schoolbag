# Changelog

Each version's notes become its GitHub release's notes. From 0.3 on, the app
and the mod share the version's middle number: app 0.3.x works with mod 0.3.x.

## 0.4.0

The marks on the map need the Schoolbag mod 0.4.0 (Workshop); without it
the app draws the map as before.

**App**
- New app icon: a hand-inked backpack on torn paper, with a star and a teardrop doodle.
- Removed the Dim and Brightness settings: use the Thor's own brightness and sleep controls.
- Challenge runs: tap the challenge icon in the header and the strip under the page shows the challenge's name and its goal (the game's goal icon and the boss's name, in the game's words). Tap the icon again, the strip or another tab to close it; it also closes by itself after 6 seconds.
- Floor curses: tap a curse's icon in the header and the strip shows the curse's name the same way (the game's own name, in your language; the game has no description line for curses, so there is none).
- Colours measured against the game's pause screen: the faint doodles are as light as the game's
  (they were a little dark), and the dimmed tabs use the game's own darker paper tone.
- Pills no longer say whether they are good or bad; a horse pill still says
  "Horse pill" (it did not show before: the app was looking in the wrong place).
- Welcome page: the running Isaac's second frame (arms and feet) and the
  other pictures' frames were cut off at the edges of the first frame's box;
  every frame now shows whole. (Needs the art bundle rebuilt.) The page's own
  words, Settings, Help, About and the pencil lines use the game's main-menu
  ink exactly.
- Welcome page: a pencil fold-crease divider under the subtitle, as wide as its words.
- Welcome, Settings, Language, Help and About pages: the wall is now the title screen's flat pale wall (the dark vignette is gone), and the wordmark, Isaac's line and the headings cut from the unlock papers are redrawn in the menu words' ink with their softened corners, so they weigh the same as SETTINGS and ABOUT (the unlock papers' big letters are also a pixel fatter, to the menu words' pen, so HELP no longer reads paler). (Needs the art bundle rebuilt.)
- Death page: the ghost and "Isaac died..." are centred on the sheet by what
  shows of them (the same spot on all three tabs), and the page can centre any
  picture of any size the same way.
- Items and Room strips: under an item's name and pickup line, a row of the
  game's room icons (treasure, shop, boss, devil, angel, secret, library, curse,
  planetarium, ultra secret) for the item pools it can come from. Items in none
  of those pools, and items you don't know yet or that Curse of the Blind hides,
  show no row. (Needs the art bundle rebuilt.)
- The faint pencil doodles on the paper pages: about half as many, drawn larger.
- Welcome and death pages: more pictures, the game's loading-screen drawings
  (needs the art bundle rebuilt). The welcome page now deals its picture from
  a shuffled deck of 57 (the four it had, and 53 drawings), the death page
  from 14 (the ghost and 13 drawings), kept across restarts so every picture
  shows before any repeats; the four lines that go with their own picture
  still bring it. The drawings swap their two frames six times a second;
  only the ghost bobs. They are drawn at 2x (the three widest at 1x on the
  welcome page, 3x or 2x on the death page) and centred by what shows of them.
- Leftovers on the map: each room the game shows on its map now has little
  marks for what's still lying in it, where the mod saw it last (the mod
  only looks while you're in the room). Items on pedestals show as their own
  pictures, a "?" for one hidden by Curse of the Blind; chests, trinkets,
  cards and runes, pills, hearts, batteries, keys, bombs, coins and slot
  machines or beggars not yet paid off show as one small icon each (no
  counts). A room's box is split into four, with its type icon (treasure,
  shop...) top left and the marks after it; an L-shaped room leaves its
  missing corner empty, and a room with more than fit shows a "+" in its last
  place. A small room with just one mark and no type icon draws it in the
  middle. The marks flip with the rooms in the mirror world, and look the
  same on Jacob & Esau's Map.
- The active item, its charge bar and the hearts sit a little further in from
  the screen's top-left corner, so an item's outline no longer touches the
  edges (a picture that fills its frame is nudged in as well). The Schoolbag's
  second active moves with them.
- The hearts stay in the same place whether you hold an active item or not
  (its space stays free).
- The Battery's extra charge shows on the active's bar: a second, gold fill
  over the full bar, from the bottom up.
- Map tab's strip: the trinkets, the pocket and their words sit in the middle
  of the strip's paper (they sat a little high), and the words line up with
  the pictures beside them.
- With two pocket items, the name of the one in use shows beside them (a
  horse pill says so under it). Two of the same card or pill no longer
  glitch when they switch places.
- Room backgrounds: in a shop, secret room, arcade, curse room, library,
  sacrifice room, devil room, angel room, Isaac's room, the barren room, dice
  room, planetarium or the I AM ERROR room, the floor behind the page takes
  that room's own floor, fading over half a second when you walk in (no fade
  when a run starts or continues). Other rooms keep the basement floor.
  (Needs the art bundle rebuilt; with an older one every room keeps the
  basement floor, the curse room tinted red.)
- Settings: "Backgrounds" turns this off (on by default); off, every
  room shows the basement floor and nothing fades.
- Backgrounds follow the floor: the Cellar, Burning Basement, Downpour, Dross, Caves through Home each have their own floor behind the page, and the mirror world its own Downpour and Dross; special rooms keep their own looks, the curse room is the floor's under its red tint. (Needs the art bundle rebuilt.)

**Mod 0.4.0**
- The banners the mod draws while it hides the game's HUD show the game's
  description line again, as the game's own do: an item's, trinket's, card's
  or rune's description in white with a dark outline straight under the
  name, no paper, and an active curse's name on a paper strip under the
  floor name. Pills used show the name alone. (Reverses "name alone" of mod
  0.3.2; `SchoolbagBannerLines = false` in the debug console goes back.)
  The words come from the app's language setting; a line too wide for the
  screen is written narrower.
- `room.backdrop`: the game's backdrop id of the room the player is in (for
  checking the app's special-room looks on the device; `/watch` shows it as
  "(type T, backdrop B)"). Protocol stays 1.

## 0.3.0

Needs the Schoolbag mod 0.3.4 (Workshop).

**App**
- The Map, Items and Room tabs have room round their labels: the labels are
  a size smaller and the scraps a little wider.
- On a Curse of the Lost floor, "the map returns next floor" wraps onto two
  lines instead of running off the page.
- The tabs stay where they are when you switch: the open one is bright,
  with a pencil line under its label, and the others are dimmed.
- The strip under the map has your trinkets on the left and your pocket on
  the right, where the game's HUD has them, each in at most half the strip.
  One thing on a side shows at full size with its name beside it, towards
  the middle (a pill's good, bad or horse under its name); two show
  side by side at full size, without names. With two pocket items, the one
  you'll use next stays on the very right with a pencil line under it, and
  the next one is dimmed to its left; when you switch them, they slide past
  each other into their new places.
- On the Items and Room tabs, the card shows the item bigger, with just its
  name and pickup line. Tap it for the full description, as before.
- Between floors the Map tab keeps showing the map, instead of a loading
  picture.
- When you die, the ghost shows on all three tabs, not just the Map, at the
  same spot on each, and the strips under them are left blank.
- Each tab's page has its own set of the game's faint pencil sketches,
  about seven a page, scattered over the whole sheet and each turned a
  little, as if drawn by hand. The map and the items cover them where they
  need the room; on the death page they stay clear of the ghost.
- "My Stuff!" sits a little lower on the Items tab, clear of the paper's
  top edge, with the items under it.
- The Items and Room tabs both show 7 items a row at full size. Past three
  rows (21 items), an arrow near the bottom of the page scrolls down a row
  at a time, and points up at the end to go back to the top; a swipe up or
  down on the page scrolls too. The Items tab shows the newest rows until
  you scroll, and a Room with more than 7 pedestals now shows them all.
- The selected item on the Items and Room tabs gets the same pencil line
  under it as the pocket item in use, instead of a box. Items you can take
  only one of get one pencil line under them all, with "Take one" under it,
  instead of a loop round them.
- Every paper scrap has some of the game's faint scribbles on it, cut from
  its own menu papers: scratches, drips off a top edge, a little doodle here
  and there. The pages, the strips under them and the tab scraps all have
  some.
- A welcome page whenever there's no run, made to look like the rest of the
  game's title screen up top: its pale menu wall with doodles from the
  game's own sketch sheets, and the Bestiary's sheet with SCHOOLBAG lettered
  as on its unlock paper. Under the title, a line from Isaac, written in the
  game's own hand lettering (letters cut from the menus and unlock papers),
  for what's going on: Isaac starting up, between runs, after a death, a win
  or a save and quit, the first time, or a problem with what to do about it
  (the mod not answering, another mod on its port, the mod or the app out of
  date, the controller). 101 lines, never the same twice until each has
  shown. Then **Settings**, **Help** (the three things Schoolbag needs) and
  **About**, with a pencil line under the one you opened last, and one of
  the loading screen's little pictures, always moving. It replaces the
  loading-screen intro, the waiting papers and the gear. The question about
  the mod and `--luadebug` comes after three minutes, since Isaac takes a
  minute or two to start. A run starting closes Settings, Help or About.
  After a death, four of the lines say what killed Isaac ("MONSTRO GOT
  ME."), in the game's own name for it, whenever it's a monster or a boss.
- No more tapping the top screen when the game and Schoolbag start together:
  Schoolbag hands the controller back to the game as soon as it opens,
  through the system helper in the Thor's firmware. If that doesn't work,
  it says "Tap the top screen to play", on the welcome page too.
  Settings → About says how it went.
- The tabs stay where you put them. **Follow the game** and **Show new
  items** are gone: walking into a room, picking something up or pausing no
  longer switches tabs. The game's Map button (Select) still brings up the
  Map tab.
- The Room tab shows an item you haven't collected on this save as its
  picture with "???" and "Not in your collection yet", as the game does.
- Easier to read on the Thor: every word is in ink (no more greys), the
  small lettering is bigger (the Map strip's names, item numbers, pickup
  lines), and the closed tabs and the stat and pickup icons are brighter. A
  long name on the Map strip, or a long pickup line, steps down a size
  before it's cut short; so does a name with a word too wide for its half
  of the strip. With an item's full description open, its card shows how
  to close it in place of the pickup line.
- A tarot card's name keeps its number, as the game writes it, and the
  number stays with its dash and the word after it when the name goes onto
  two lines ("X - Wheel of" / "Fortune?").
- The active item, its charge bar and the hearts are laid out as the game
  lays them out, all at one size (the hearts' 5x): every item stands in the
  same place, up against its bar and near the screen's edge, instead of
  being blown up to fill the space. The hearts move closer, leaving more
  room for the floor's name.
- A fully charged active item (and a fully charged second one from the
  Schoolbag) has a thin white outline round it, as in the game.
- Jacob & Esau (needs mod 0.3.4 for the top screen): the header has a row
  for each brother on every tab, with his head, trinkets, and pocket items
  (the next one dimmed) and the first pocket item's name. Esau's head is
  the co-op menu's Jacob recoloured with Esau's colours. The stats show
  two columns under their heads, with speed and the devil, angel and
  Planetarium chances once. My Stuff! splits into Jacob's items on the left
  (4 across) and Esau's on the right (3 across), each numbered from 1, with
  a pencil line between and a head over each side; an item's card shows
  whose it is. The Map tab has no strip under it, so the map is taller.
- On a challenge, the header shows its goal the way the game does: the
  goal boss's icon (Mom's heel, Mom's Heart, Satan, Isaac, ???, Mega Satan
  or Mother) first in the row, before the curses.

**Mod 0.3.4**
- Jacob & Esau: with the game's HUD hidden, the main screen still shows
  both brothers' corners, laid out as the game does: Jacob's active item,
  charge bar and hearts at the top left, Esau's at the bottom right with
  his hearts mirrored. All of it is the game's own art. Hearts of every
  kind, shields and extra lives show, and a second active item (from the
  Schoolbag) is drawn half size tucked into the item's corner, with its own
  small bar. An active that takes charges always shows its bar (empty at
  0), and a fully charged one has the white outline. The corners follow the
  game's HUD Offset setting and the screen's size. With "Hide the game's
  HUD" off in the app, the mod draws nothing, as before.

**Mod 0.3.3**
- Sends the angel deal chance, so the stats column's angel row has a
  number. The devil chance now matches the game's HUD too: the game splits
  the chance of a deal between devil and angel, and Schoolbag showed all of
  it as the devil's. /watch's "chances" line shows both.

**Mod 0.3.2**
- Banners show the name alone, on the ink: no paper strip with a pickup
  line or curse under it, for items, cards, pills and floors. The
  "Schoolbag is offline" banner keeps its strip, since its line is the fix.
- The Map button (Select) is noticed again, on any controller.
- Reads your save's item collection (with --luadebug, from the save file;
  the game's log says which slot), so the Room tab can leave out the name
  and description of items you haven't collected on that save, as the
  game's own Item Descriptions do. If the save can't be found, everything is
  described as before, and /watch's "collection" line says where it looked.

**Mod 0.3.1**
- A banner line too long for the paper strip under it gets a longer strip,
  so the words stay on the paper. Nearly half the cards need one (the tarot
  cards' lines especially), and some items and trinkets.

## 0.2.0

Needs the Schoolbag mod 0.3.0 (Workshop).

**App**
- Tapping the bottom screen no longer takes the controller from the game.
  Just after opening, tap the top screen once ("Tap the top screen to play").
- Opens on the bottom screen even if launched on the top one.
- The Room tab is back. With **Follow the game** on, the tabs switch by
  themselves: Room in a room with items, Map on leaving it or on the Map
  button, Items on the pause menu. **Show new items** shows a new item's card
  for 4 seconds.
- Swipe between tabs; a short buzz on taps; a resting thumb no longer counts
  as a tap.
- Uses much less power when nothing is happening: it only redraws when
  something changes, and the screen can sleep after a run.
- Screen care: a wider pixel shift, a **Brightness** setting (100/85/70%),
  and dimming after 30 seconds on the pause menu.

**Mod 0.3.0**
- Never makes the game wait on the app, and sends updates only when
  something changes.
- Builds its updates about twice as fast.
- Tells the app about the pause menu and the Map button.

## 0.1.0

Needs the Schoolbag mod 0.2.2 (Workshop).

**App**
- First version of the bottom-screen HUD: hearts, pickups, stats, the
  header, and the Map and Items tabs with the item card.
- Pictures for every item, trinket, card, rune and soul stone.
- Settings: hide the game's HUD, dimming, banner language, About.

**Mod 0.2.2**
- Shares your run with the app and hides the game's HUD while the app is
  watching, drawing the game's banners and boss bar in its place.
- Shows "Schoolbag is offline" in the game when `--luadebug` is missing.
