# Schoolbag protocol, version 1

The Schoolbag mod runs inside The Binding of Isaac: Repentance+ and listens on
**`127.0.0.1:8089`**, for HTTP (TCP) and UDP on the same port. The Schoolbag
app gets the state from it, pushed over UDP when it changes or read over HTTP
(below), and draws the bottom-screen HUD. While the app is watching, the mod
hides the game's own HUD (below), and the app sends the mod the
game's words for the banners the mod draws in the HUD's place
(`POST /strings`), plus, if asked, a restart of the run (`POST /restart`).

The server only listens on the loopback address, so nothing outside the
device can reach it.

## Endpoints

| Path | Answer |
|---|---|
| `GET /state` | The full state below, as JSON. Hides the game's HUD while the app keeps reading (below). |
| `GET /state?hud=keep` | The same state, without hiding the game's HUD (the app's "Game HUD" setting turned to On). If the HUD was hidden, it comes straight back. |
| `GET /health` | `ok` (plain text). Cheap check that the mod is up. Doesn't hide the HUD. |
| `GET /watch` | A test page for a browser on the device: reads `/state` twice a second (so the HUD stays hidden, as with the app) and shows the values worth checking, plus `problems` and `misses`. Its **Copy state** button copies a plain-text report (the summary, problems, misses and the full state) to paste into a chat or an issue. For trying the mod before the app exists. |
| `POST /strings` | The game's words, from the app (below). Answers `200 ok` as soon as the body is all there, before reading it (mod 0.8.5; earlier mods answer `ok <count>` once read), or `400` if it doesn't look like a JSON object. `?id=<id>` names the words (`wordsId`). |
| `POST /restart` | Restart the run (mod 0.7.22; no body): the app's R Key, held for a second on its paused Settings tab. With the pause menu open in a run (`pauseScreen`) the mod queues the game's `restart` command for the next frame, after answering `200 ok`; otherwise `409 not paused`. A post while one is waiting, or within a second of it running, adds nothing. The app posts once per hold and treats anything but `200` as not done. |
| anything else | `404`. |

The hidden test card's `GET /testcard` endpoint and the `testCard` state field are gone (app 0.5.0; mod 0.5.0). `protocol` stays 1: the field was optional and only ever read, and an older app that still asks for `/testcard` gets a `404`, which it ignores.

Added since mod 0.4.5, all in mod 0.5.0 and additive (`protocol` stays 1; an older app ignores them, an older mod simply lacks them): `progress` and `mod.heartsOnTop` (described in the table below). The Lost's starting Holy Mantle now arrives as the plain `holyMantle` in `players[].shields`; no new field.

Web pages can't use the server (mod 0.7.17): no response has a CORS header, and a request gets `403` when its
`Host` isn't `127.0.0.1` or `localhost`, its `Origin` isn't that same host, or its `Sec-Fetch-Site` is anything but
`same-origin` or `none`. `/watch` and the app are unaffected. Connections are kept
open for the next request (`Connection: keep-alive`) unless the request says
`Connection: close` (or is HTTP/1.0 without `keep-alive`); the mod then closes
after answering. A connection left with nothing going on for 5 seconds is
closed, and up to 8 can be open at once. Requests and answers never make the
game wait: the mod reads and sends a little each frame, and a request that
arrives in pieces is answered once it's all there. A request whose connection
the client has closed before it's answered is dropped unhandled (mod 0.8.5), so
a client must not half-close. A body over 4 MB gets
`413` and the connection is closed.

## UDP: the loading message

Added in mod 0.7.12 (additive; `protocol` stays 1); it reaches the app from mod 0.7.14, which binds its socket
before sending. Once, as the game loads the mod (not at a run's start), the mod sends one UDP datagram to
`127.0.0.1:8090`, the one time the app is the listener:

| Message | Meaning |
|---|---|
| `schoolbag loading <mod version>` | The game has just loaded the mod; its title screen follows in a few seconds. |

It needs `--luadebug`; without it, or if the send fails, nothing is sent. Nothing is retried or answered. The socket
stays open until the mod is reloaded (`luamod`, which sends the message again).

The app listens on loopback for as long as its window exists and ignores anything not beginning `schoolbag loading `.
It times its launch fade with it: from a fresh launch it holds black and the blank parchment until 8 s after the
message (2 minutes after launch with none, or a tap). A later message outside a run returns it to black for the same
8 s; during a run it is ignored.

## UDP: the state pushed when it changes

Instead of reading `/state` ten times a second, the app can have the mod send
it. Every second, the app sends one UDP message to `127.0.0.1:8089` from a
port of its own:

| Message | Meaning |
|---|---|
| `hello` | Send me the state. Counts as a `/state` read for hiding the game's HUD. |
| `hello keep` | The same, but like `?hud=keep`: the game's HUD isn't hidden (and comes straight back if it was). |

The mod answers a first hello with the state at once (mod 0.8.8: within a tenth of a second while another app is already being sent to; also one from a new address or port, or with `keep` changed; other repeat hellos don't force a send), then sends it to that port
whenever it changes (checked 10 times a second; `run.timeFrames` alone
doesn't count) and at least once a second. Each message is the same JSON as
`GET /state`, in one datagram. A state over 60,000 bytes is sent as
`{"tooBig":true}` instead: read that one over HTTP. With no hello for 3
seconds, the mod stops sending (and the game's HUD comes back as usual). While
it is sending and no HTTP connection is open, the mod looks for new connections
and datagrams only 10 times a second (mod 0.8.8), so either may wait up to a
tenth of a second.

The app should fall back to HTTP when no UDP arrives for a moment but `/state`
answers (a mod before 0.3.0 has no UDP), and try UDP again now and then.

**When nothing answers:** the mod can only answer while the game is rendering a
run, so it only listens during one: it starts listening when a run starts or is
continued and stops when you exit to the menu. Just before it stops, it
pushes one last state with `inRun` `false` over UDP (mod 0.7.9), so the app ends
the run at once instead of waiting through its floor-loading grace. It also
pushes one when the game over screen appears. `mod.saysExit` `true` says the mod
does both, so after a `death.gameOver` state over UDP the app waits for the exit
or the next run, however long the silence. As a run is set up it sends
`loading` `true` (with `inRun` `false`) to the address that last said hello, and
the app holds on black until the run's state arrives, for at most 20 seconds. On the title screen and in menus
the connection is refused straight away, and if `--luadebug` is missing the
server never starts. Give every request a short timeout (about 1.5 seconds) and
keep at most one waiting at a time: a request can still go unanswered, for
example on the game-over screen on the way back to the menu. The app treats
"no answer" (refused or timed out) as "not in a run" and, after a while, shows
a hint to check the mod and the launch option. In the game, the mod says the
same thing itself: from a few seconds into each run it keeps a banner up in the
style of the game's own banners,
"Schoolbag is offline", with "Needs --luadebug" (or "Port 8089 is busy") on
the paper strip under it. It uses the game's own banner sprite and fonts
(Upheaval on the ink, Upheaval mini on the paper) and steps aside whenever the
game shows a banner of its own in the same spot: a new floor, an item or
trinket held overhead, a pill or card used, and a card, pill or trinket picked
up. Brief pauses (room changes) leave it up; it hides while the game has been
paused for about 3/4 of a second (the pause menu).

**The game's own HUD:** while `/state` is being read (or the app keeps saying
hello over UDP), the mod hides the game's HUD on the main screen, since the
app shows it on the other screen. It comes back by itself 3 seconds after the
last `/state` read or hello, when the run ends, and
on the menus, so a closed app or a switched-off bottom screen never leaves the
player without a HUD. Reading while paused keeps it
hidden. Reading with `?hud=keep` never hides it, and gives it back at once if
it was hidden.

**Co-op:** with two or more people playing (counted by controller: Esau,
Tainted Forgotten's Soul, Strawman's Keeper and Found Soul move with their
player's controller, so they don't count), the mod leaves the game's HUD on,
since the other players only see the main screen. `humans` says how many
people there are and `hudHidden` stays false. Jacob & Esau is one person, so
the HUD still hides.

**Tainted Cain:** on a Tainted Cain run, the HUD stays showing while his Bag
of Crafting is full, or while the mod isn't sure what's in it (`bag.sure` is
false). The game only shows what the bag will make inside its own HUD, mods
can't read it, and the game only lets mods show or hide the whole HUD, so this
is the only way to keep the crafting preview on screen. It hides again once he
crafts. Other characters holding the bag don't get this. On the roadmap to
revisit.

**What the mod draws while the HUD is hidden:** hiding the game's HUD also hides
the banners it shows for a new floor (with its curse on a paper strip), a
picked-up item or card (with its one-line description), a pill or card used,
and the boss health bar. While the HUD is hidden, the mod draws these itself
on the main screen with the game's own art and fonts, in the same places and
with the same timing.
If the HUD is hidden partway through a banner, the mod's carries on from the
same frame. When the HUD is showing, the game draws its own and the
mod draws nothing.

Each banner is the name in white on the ink, and under it, as in the game
(mod 0.4.0; before that, titles only), the game's own line: a held item's or
trinket's description, a card's or rune's (picked up or used), as a line of
smaller white text with a dark outline straight under the name, centred, on
the ink, with no paper behind it. The only thing on a paper strip is an
active curse's name under the floor banner (nothing under it when the floor
has no curse). Pill *use* banners are the name alone (a pill effect's
description is the game's "None", which shows nothing), and a picked-up pill
gets no banner, so an unidentified pill is never named. A line comes from the
`_DESCRIPTION` strings the app sends with `POST /strings` (no new field;
nothing is sent in `/state`); until they arrive, or for a code the app doesn't
have, there is no line. The mod only writes what the game itself shows then (an
item overhead is shown by the game whatever the curse), and the mod never uses
`/state`'s hidden or unknown data for it. A line wider than the screen less 16
points is written narrower; a curse name too long for the paper strip gets a
longer strip while the banner stands still. The global `SchoolbagBannerLines`
(debug console, or a test) sets it: `false` goes back to titles only (no
description lines, no curse strip); unset or `true` shows them. The
"Schoolbag is offline" banner always has its paper strip and its fix on it.

**`POST /strings`, the game's words:** the game gives mods codes such as
`#THE_SAD_ONION_NAME`, not the words, and the words are in a game file mods
can't open. The app has them (from `stringtable.sta`, bundled with its art), so
it sends them: a JSON object of string keys **without the `#`** and their text,
in the language the app uses, except Japanese, Korean and Chinese, where it
sends the English words (the banner fonts lack their characters). The mod
keeps what it was given until the game closes, so the app sends again whenever
what it should send changes, and on its first connection.

```json
{ "THE_SAD_ONION_NAME": "The Sad Onion", "THE_SAD_ONION_DESCRIPTION": "Tears up",
  "BASEMENT_NAME": "Basement", "CURSE_OF_THE_BLIND_NAME": "Curse of the Blind!" }
```

- Send the `Items`, `PocketItems`, `Stages` and `Curses` categories (about 2,100
  strings). Sending more is harmless; repeats replace earlier text.
- For the fortune paper (mod 0.8.3): `FORTUNE_GENERAL_1` to `_64`,
  `FORTUNE_RULES_1` to `_8` and `FORTUNE_SEEDS_1` to `_69` (the string table's
  `Fortune_General`, `Fortune_Rules` and `Fortune_Seeds` categories, whose
  `Entry_N` keys take these prefixes), and `YOU_FEEL_BLESSED`. `|` is a line
  break. `Fortune_Seeds` is empty in French: send the English. Without them no
  fortune is drawn, and "You feel blessed!" is in English.
- For the Lucky Penny banner (mod 0.8.7): `LUCKY_PENNY_NAME` and
  `LUCKY_PENNY_DESCRIPTION` (category `Default`). Without them it is in English.
- `/state` has `strings`, the number the mod holds. It is 0 on first connect and
  again after the game restarts. A mod reload keeps them.
- When the app sends (app 0.8.2), only in a run: with `wordsId` in the state, only
  when it differs from the id of the words it wants the mod to have
  (`<language>-` and the CRC32, 8 hex, of the keys and texts in key order, UTF-8,
  each followed by a 0 byte). Without `wordsId`, when `strings` is 0 or it hasn't
  sent these words since it opened. One send at a time, with 20 s for the answer;
  after one that fails it waits 10, 30, then 60 s, and after the fourth stops
  until a new run, `session` or words. A 200 also counts as failed if, 2 s or more
  later, `strings` is 0 with no `wordsId`; only a state showing the words starts
  the count again. A send with no answer counts as arrived if `strings` then goes
  from 0 to more.
- From mod 0.8.5 the mod answers first and reads afterwards, at most 100 entries
  a render frame, also while paused and into the next run; `strings` is never 0
  meanwhile. New words take the place of any still unread. A value that isn't a
  string is skipped; anything it can't read stops it, keeping what it has, and
  is listed under `problems`.
- `POST /strings?id=<id>` (mod 0.8.5, additive): 1 to 40 letters, digits and `-`;
  anything else is ignored. The state's `wordsId` is the id of the words held or
  being read, left out when there is none. A body without an id clears it. A
  body whose id is already held or being read is answered `200` and not read.
  The id survives a mod reload with the words; words cut short by a reload or a
  bad body leave none. Older mods drop the query and take the words as before.
- Until they arrive, the mod makes do: names become words from their codes
  (`#MOMS_KNIFE_NAME` → "Moms Knife") and descriptions are left off.
- Floor numbers ("I", "II", "XL") are added by the mod, as the game does.

**Polling:** over HTTP, about 10 times a second is plenty (2 a second while
the game is paused is enough). The mod builds the state on request, or for
UDP only while the app says hello, so it costs nothing when the app isn't
running. The parts that rarely change (the map, each player's items) are
encoded again only when they change.

## Versioning

`protocol` is an integer. It goes up only when a change would break an older
app (a field removed, renamed or changing meaning). New fields can appear at any
time without a bump, so the app must ignore fields it doesn't know.

## Conventions

- Field names are camelCase. Numbers are plain JSON numbers; ints and floats as
  the game reports them.
- **Empty lists can arrive as `[]` or `{}`** (Lua can't tell an empty list from
  an empty object). The app treats both as an empty list.
- Fields that the game doesn't expose in this version are left out rather than
  sent as `null`.
- If one part of the state can't be read (for example after a game update
  renames something), that part is left out and the rest still arrives. The
  mod logs the problem once to the game's `log.txt` and lists it in
  `problems`.
- **Names:** item, trinket, card and pill names are sent exactly as the game's
  item config holds them. For vanilla content that is usually a string key such
  as `#THE_SAD_ONION_NAME`, which the app looks up in `stringtable.sta`. Modded
  content usually has a plain name. Either way, an older app can still label an
  item it has no art for.
- **Enums** (room types, room shapes, player types…) are sent as
  the game's own numbers from `enums.lua`.

## Spoiler rules

The mod never sends what the game is hiding from the player:

- **Curse of the Blind**, and any pedestal the game reports as blind: the
  pedestal is sent with `"blind": true` and no `id` or `name`.
- **Unidentified pills:** `identified: false` and no `effect`, and the colour
  isn't in `pills` until the game has identified it.
- **Curse of the Unknown:** `health` is `{"hidden": true}` and `shields` is
  empty.
- **Map:** only rooms the game itself shows on the minimap are sent (rooms with
  display flags 0 are left out). Under Curse of the Lost the list is empty and
  `map.hidden` is true.
- **The Void's Delirium:** the game's map draws his 2×2 room as 1×1, so on
  stage 12 outside Greed every boss room of another shape than 1 is sent as one
  1×1 cell of itself (see `rooms[].index`). No boss room's `subtype` (its boss
  id) is sent, on any floor.
- **The stat log:** only the totals already in `stats` and causes the player has seen happen. A pill's colour is sent only once identified, and an unknown cause is sent as `none`.
- **Leftovers (`rooms[].left`):** only for rooms the player was in, and only
  attached to rooms the map already sends. Blind items are sent as
  `{"blind": true}` without `id` (and kept without one in the mod's save).
  Pickups are sent as counts per kind, never their colour, effect, card or
  trinket ID. Shop and devil-deal stock isn't included.

## Top level

```json
{
  "protocol": 1,
  "mod": { "name": "Schoolbag", "version": "0.5.0", "heartsOnTop": true },
  "session": "9f3a6c21b07de458",
  "inRun": true,
  "paused": false,
  "pauseMenu": false,
  "pauseScreen": false,
  "hudHidden": true,
  "options": { "gamma": 1.0, "hudOffset": 0, "language": "en" },
  "progress": { ... },
  "input": { "mapAt": 81234 },
  "perf": { "answers": 50, "avgMs": 0.42, "maxMs": 1.1, "frameMaxMs": 1.3, "seconds": 5, "transport": "udp" },
  "humans": 1,
  "strings": 2104,
  "passives": { "achievementsOff": false, "maps": { "treasure": false, "blue": false, "compass": true, "restock": false, "mind": false } },
  "run": { ... },
  "floor": { ... },
  "map": { ... },
  "room": { ... },
  "players": [ { ... } ],
  "chances": { ... },
  "transition": "trapdoor",
  "death": { ... }
}
```

| Field | Meaning |
|---|---|
| `session` | Additive (W2; `protocol` stays 1): an id the mod makes once, when it loads, so it is new at every game launch and the same in every answer until the game is closed (16 lowercase hex characters, in a run and out of one). The app clears the strokes the player drew out of a run when it sees an id different from the last one it saw (the first one it sees only notes it), so they last until the game is closed and started again. Absent from an older mod: the app then never clears them for this reason. The app only learns of a restart when the mod next answers. Never derived from anything the game hides; it only tells launches apart. |
| `inRun` | `true` while a run is going. Since the mod only listens during a run, an answer almost always says `true`. |
| `humans` | How many people are playing (one per controller). More than 1 is co-op, and the mod leaves the game's HUD on. |
| `strings` | How many of the game's words the app has sent with `POST /strings`. 0 means send them. Never 0 while a body is being read (mod 0.8.5). |
| `wordsId` | The id the app gave those words (`POST /strings?id=`, mod 0.8.5); left out when there is none. |
| `timings` | For `/watch` (mod 0.8.5), each part left out until there is something to say. `start`: milliseconds for the last run start (`restoreMs` the run from the save data, `serverMs` opening the server, `itemsMs` scanning items, `logMs` reading the game's log, `saveMs` finding and reading the save, `totalMs`). `words`: the last read of the app's words (`entries`, `ms` in all, `worstMs` the worst slice, `slices`). `freeze`: `longestMs` the longest gap between two render frames in a run since the game was launched, `modMs` how much of it the mod's own callbacks took, `atFrames` the run clock then, `over` how many gaps passed 500 ms. A change here alone doesn't send the state early. |
| `hudHidden` | `true` while the mod is hiding the game's HUD. |
| `bossBars` | For `/watch` (mod 0.7.0): `{ mode, error }`. `mode` is which boss bar draws while the HUD is hidden: `ebb` (Enhanced Boss Bars), `classic` (asked for with `SchoolbagBossBars`), `external` (a real Enhanced Boss Bars is installed and draws) or `failed` (EBB didn't load or draw; the classic bar). `error` is why, when it failed. `perf` also carries `bossBarsAvgMs` and `bossBarsMaxMs`. |
| `options` | The player's video options as the game reports them (T25, mod 0.4.3): `gamma` (`Options.Gamma`, 0.5 to 1.5; the menu shows 50 to 150; 1.0 changes nothing) and `hudOffset` (`Options.HUDOffset`, 0 to 1 in steps of 0.1); and, from mod 0.7.22, `language` (`Options.Language`, the game's own language code as a non-empty string, such as `en`). The game applies gamma to the whole frame as `out = in ^ (1 / gamma)` on each channel (0 to 1), so the app applies the same to what it draws. A value the mod can't read is left out (and listed once under `problems`); with all missing `options` is left out. An older app ignores it. |
| `mod.canRestart` | Additive (mod 0.7.22; `protocol` stays 1): always `true`, saying the mod takes `POST /restart`. Absent from an older mod: the app then shows no R Key. |
| `collection` | How the save's item collection was read, once a run: `status` ("read", "save not found", "the game's log doesn't say which save", "no file access (--luadebug?)", or a file and why it couldn't be used), and once read `slot` (1–3), `cloud` (from the game's log), `path` and `items` (how many collected); `tried` lists where it looked. Account numbers and Windows user names in these are replaced with `*` (mod 0.7.17). For /watch; the app only uses `pedestals[].known`. |
| `progress` | Additive (mod 0.5.0; `protocol` stays 1): the marks and achievements of player 1's character, read from the save once a run (with `collection`). `character` is the base PlayerType (Lazarus2 gives Lazarus, BlackJudas Judas, TheSoul Forgotten, Esau Jacob, the tainted pairs likewise); `marks` holds `momsHeart`, `isaac`, `satan`, `bossRush`, `blueBaby`, `lamb`, `megaSatan`, `greed`, `hush`, `delirium`, `mother`, `beast`, each 0 (none), 1 (normal) or 2 (hard; Greed 1 is Greed, 2 Greedier); `achievements` is a string of `0`/`1`, character i is achievement i, index 0 unused. Left out (never `null`) when the save was not read, its counters are too few, or the character is modded. |
| `problems` | For testing: parts of the mod that failed since the game started (a part of the state, a banner, the boss bar...), each once, at most 30. Empty when all is well. The app can ignore it. |
| `misses` | For testing: game calls the mod tried that didn't answer, each once, at most 30. Often fine (not every call exists for every character or game version), but a surprise here is the first thing to check when a value is missing. The app can ignore it. |
| `paused` | The game is paused: its pause screen, but also for a moment on every room change, and for boss intros and floor changes. The mod keeps answering while paused. |
| `pauseMenu` | The game has been paused for 3/4 of a second or more: the pause menu, but also a boss intro or a floor change (the game doesn't let mods see the pause button itself). The app only uses it to poll more slowly (twice a second) while it lasts. |
| `pauseScreen` | Additive (T89, mod 0.6.0; `protocol` stays 1): the pause menu as best the mod can tell. `pauseMenu` and the pause did not begin during a trapdoor or beam exit, within 120 render frames (2 s) of a new floor, or within 90 (1.5 s) of entering a boss room; a new floor, or a boss room entered while already paused, also counts as the game's. So does a pause that begins within 300 render frames (5 s) of a player touching a big chest or a trophy (mod 0.8.8), and any pause that follows it within 5 s until the next floor. Before mod 0.8.9 an ordinary room change never did. From mod 0.8.9: a room or floor change during any pause makes it the game's; it is false once the run has ended (game over or victory); and where the game may be fading to another room, the mod waits 150 render frames, not 45, before saying true: a shop, a room off the floor's grid, a room with stairs (grid entity 18), or a pause beginning within 120 render frames of an item, card or pill use. With REPENTOGON's `Game():IsPauseMenuOpen()` present the mod uses its answer exactly (and false during a boss intro). The app shows its Settings icon on this; an older mod has none, so the app uses `pauseMenu` unless `transition` is set. |
| `mod.heartsOnTop` | `true` while the mod itself is drawing the player's hearts, shields and extra lives (mod 0.7.21: also the Forgotten's or Soul's other row, and Tainted Magdalene's pulse) on the top screen (H1; added with mod 0.5.0, additive, `protocol` stays 1): the game's HUD is hidden, the mod is in a run and player 1 is not Jacob or Esau. Under Curse of the Unknown (H3, mod 0.5.1) the mod draws the game's `?` heart (`CurseHeart`) in the hearts' place and the flag is `true` too (0.5.0 drew nothing and left it absent). Absent otherwise (and always from an older mod). The app (H3, app 0.5.1) never draws hearts, shields or extra lives of its own, whether the flag is `true` or absent: with an older mod the bottom screen shows none (the Jacob and Esau rows are the twins' own and stay). Additive: `protocol` stays 1. |
| `mod.twinItemsOnTop` | `true` while the mod itself is drawing Jacob and Esau's trinkets, pocket items and names on the top screen (T148; added with mod 0.7.16, additive, `protocol` stays 1): the game's HUD is hidden and the mod is drawing the twins' corners. `true` even when both hold nothing. Absent otherwise (and always from an older mod). The app then needs no rows of its own for them; without it, it keeps them. |
| `input.mapAt` | When the Map button (Select) last went down, on any controller, in the game's render frames (`Isaac.GetFrameCount()`, 60 a second, counting from the game's start). Only a change means anything: the app shows its Map tab, and with the Map already open switches between the whole floor and a close-up on the current room. 0 until it's pressed. |
| `perf` | For testing: how long the mod spent answering the app over the last 5 seconds (`seconds`): `answers` sent, the average and worst time building and encoding one (`avgMs`, `maxMs`), the worst time the server took in one frame (`frameMaxMs`), and the last `transport` used (`"udp"` or `"http"`). Also, for the same window and in milliseconds (additive, P2): `renderAvgMs`/`renderMaxMs` (the whole render callback), `drawAvgMs`/`drawMaxMs` (the mod's drawing while it hides the game's HUD), `updateAvgMs`/`updateMaxMs` (the whole update callback), `scanMaxMs` (the worst item-order scan), `leftoversMaxMs` (the worst leftovers scan), `saveMaxMs` (the worst run save), and `luaKb` (the Lua memory in use at the window's end, in KB). Mod 0.8.8 adds `socketsAvgMs`/`socketsMaxMs`: the time per render frame spent asking the sockets for new connections and datagrams. A section that didn't run in the window reads 0. The clock is LuaSocket's `socket.gettime()` once the server has started. Missing for the first 5 seconds. Changes every 5 seconds, so leave it out when deciding whether anything changed. |
| `transition` | Present while the player is leaving the floor: `"trapdoor"` or `"beam"`. The app keeps showing the map until the next floor's data arrives. |

## `passives`

Additive (T95, mod 0.6.0; `protocol` stays 1): what the app's passive icon area needs besides `run.difficulty`, `run.challenge` and `floor.curses` (not repeated here). Only in a run. Every field is left out (never `null`) when the mod cannot read it, and the whole object is left out when nothing could be read. The mod never sends what the game hides from the player.

| Field | Meaning |
|---|---|
| `achievementsOff` | `true` when the run cannot unlock achievements (a challenge, a seeded run, etc.), from REPENTOGON's `Game():AchievementUnlocksDisallowed()`. Without REPENTOGON, `true` for challenges, for typed seeds with no special effect and for the Christmas seed (T181), else left out. |
| `maps` | `treasure`, `blue`, `compass`, `restock`, `mind`: `true` when any player holds Treasure Map, Blue Map, Compass, Restock (item 376; added T99) or The Mind (item ownership, as the game's minimap shows them), else `false`. (mod 0.7.21) `treasure`, `blue` and `compass` are also `true` when the floor's map, blue map or compass effect flag is set (Book of Secrets and the like), and `restock` is always `true` in Greed Mode. The whole object is left out under the Curse of the Lost, which hides the minimap. Not checked: other effects that can switch these off. |

Not sent, because the game's Lua API offers no way to read them: `daily` and `dest` (the run's destination; the app takes a challenge run's destination from `run.challenge`). The app must treat their absence as "unknown", not "no". An older mod sends no `maps.restock`: the app draws nothing for it.

## `run`

| Field | Meaning |
|---|---|
| `seed` | Start seed as the game shows it, e.g. `"ABCD EFGH"`. |
| `difficulty` | 0 normal, 1 hard, 2 greed, 3 greedier. |
| `challenge` | Challenge ID (from `challenges.xml`), 0 = none. |
| `victoryLap` | Victory lap count, 0 = none. |
| `timeFrames` | Run time in game frames (30 per second). |
| `bossRushDone`, `blueWombDone` | The game's own state flags. |
| `ended` | Present once the run is over: `"win"` or `"loss"`. |
| `christmas` | Additive (T181, mod 0.7.24; `protocol` stays 1): `true` while the Christmas seed (H0H0 H0H0, seed effect 54) is on, else left out. The app then draws Christmas Love, Stocking, Eggnog, Naughty List, Candy Cane and North Pole (collectibles 150, 362, 436, 530, 544, 658) with their Christmas pictures, names and pickup lines. |

## `floor`

| Field | Meaning |
|---|---|
| `stage` | `LevelStage` number (1 = Basement I … 13 = Home; 1–7 in Greed modes). |
| `stageType` | `StageType` number. 4 and 5 are the Repentance alternate path. |
| `altPath` | `true` on the Downpour/Dross/Mines/Ashpit/Mausoleum/Gehenna path. |
| `name` | The floor name, when the game provides it. |
| `curses` | Curse bit flags: 1 Darkness, 2 Labyrinth, 4 Lost, 8 Unknown, 16 Cursed, 32 Maze, 64 Blind, 128 Giant. |
| `bossCleared` | Every boss room on this floor has been cleared. |
| `greedWave`, `greedWaves` | Greed modes only: current wave and total waves. |
| `ascent` | (mod 0.7.20, T102; additive, `protocol` stays 1) The floor's place in the Ascent's climb, 0 (the first floor up from the Dad's Note) to 6 (the last before Home). Sent only while `Level:IsAscent()` is true, so never on the Dad's Note floor or at Home; left out when the game gives no room count. Worked out as `Level:GetRoomCount()` less the floor's red rooms, less 8, clamped. The app draws its dawn light from it (Dynamic backgrounds only); an older mod has none, so no light. |

## `map`

```json
{ "hidden": false, "width": 13, "current": 45,
  "rooms": [ { "index": 45, "shape": 1, "type": 4, "visited": true,
               "clear": true, "display": 5,
               "left": { "items": [ { "id": 118 }, { "blind": true } ],
                         "chests": 1, "coins": 3 } } ] }
```

| Field | Meaning |
|---|---|
| `hidden` | `true` under Curse of the Lost. |
| `hiddenReason` | `"lost"` when hidden by the curse. |
| `mirrored` | `true` in the mirror world (Downpour II / Dross II). The app flips the map left to right, as the game does. |
| `width` | Grid width (13). Room `index` = `y * width + x`. |
| `current` | Grid index of the room the player is in (for a Void boss room sent as one cell, that cell; `room.index` too). |
| `rooms[].index` | The room's grid index: the box's top-left cell for big rooms, except the L missing its top-left (shape 9), whose index is its top-right cell, as the game gives it (seen Dec 5 2026). (mod 0.7.16) On stage 12 outside Greed, a boss room of any shape but 1 goes out as shape 1, and its index is the cell of the room that touches another room: a neighbour that is itself on the map first, then any room (cells and neighbours in reading order), else its own first cell. Also once entered. |
| `rooms[].shape` | `RoomShape` number (1 = 1×1, 8 = 2×2, 9–12 = L shapes…). |
| `rooms[].type` | `RoomType` number (1 normal, 2 shop, 4 treasure, 5 boss…). |
| `rooms[].subtype` | (mod 0.7.5) `RoomDescriptorData.Subtype`, sent only for types 1 and 11, the two the app reads (mod 0.7.16; a boss room's is its boss id, which the game hides): for a challenge room (type 11) 1 means the boss challenge; for a normal room (type 1) on Mines II 10 means the minecart room (icon once entered); on Downpour or Dross 34 means the room with the mirror (the app shows its icon only once that room has been entered). Left out when 0. |
| `rooms[].display` | The game's minimap flags: 1 shown, 2 shadow, 4 icon shown. The app draws a room without bit 1 (Compass or Blue Map only) as a dark square, and a keyhole on an unentered locked room type (2, 12, 18 to 21) with bit 2 and not 4. |
| `rooms[].red` | (mod 0.7.21) `true` for a room opened with the Red Key (`FLAG_RED_ROOM`); left out otherwise. The app fills such a room red. |
| `rooms[].crown` | (mod 0.7.21) A treasure room's crown where it isn't gold: `"red"` (`FLAG_DEVIL_TREASURE`) or `"silver"` (Greed Mode, a treasure room away from grid index 85); left out otherwise. |
| `rooms[].left` | (mod 0.4.0) What is still lying in the room, as the player last saw it. Only on rooms already in `rooms` that the player has stood in and that have something left; left out otherwise. A room's record only changes while the player is in it, so rooms the player left show what they left behind. Records are kept per floor and per dimension (the mirror world has its own; only the current dimension's are sent), and are wiped when the floor changes. Never sent for off-map rooms (devil, angel, crawlspace, black market) or under Curse of the Lost. See below. |

`rooms[].left` is an object with these optional members:

| Member | Meaning |
|---|---|
| `items[]` | Collectible pedestals, at most 8, in the order of `room.pedestals` (rows of 40 units, then x). Includes items for sale; never their prices or names. Left out when there are none. |
| `items[].id` | The item's ID. Left out when `blind` is true. |
| `items[].blind` | `true` when the pedestal was blind (Curse of the Blind, or the game's own "?") when last seen. Such an item has **no `id`**, and is stored without one in the mod's save too. |
| `items[].known` | `false` when the item isn't in the save's collection yet, as `pedestals[].known`. Worked out when the map is built, so it goes away once the collection knows the item. Left out otherwise. |
| `items[].group` | "Choose one" group (`OptionsPickupIndex`), only when not 0. |
| `machines`, `chests`, `trinkets`, `cards`, `pills`, `hearts`, `batteries`, `keys`, `bombs`, `coins` | How many of that kind are left, 1 to 99 (a kind with none is left out). Counts only; never what a card, pill or trinket is. `machines` are slot machines and beggars that haven't been paid off yet (they break or leave, and then stop counting); donation, restock and greed donation machines don't count. `beggars` (mod 0.7.16; left out when 0) is how many of those `machines` are beggars, the shell and hell games included; `machines` still counts them. `chests` are closed chests and grab bags; `bombs` leave out troll bombs. Other pickups with a price (shop stock, devil deals) and ones being picked up are never counted. |
| `icons` | (mod 0.7.16; left out when empty) `{ group: frame }`: for each group that has something left, the frame of the game's minimap icon (`minimap_icons.anm2`) for its best one. **The best is always the highest frame.** The same pickups and slots count as for the counts (priced, taken, dead and husks never), with additions that have no count: poop pickups, the machines that never pay off (in `slots` only, never in `machines`), a room's crawlspace and portal and (T182) its Christmas present and tree. A room with only `icons` still has `left`. |

The groups, in the order the app draws them:

| Group | Game animation | Frame: what gives it |
|---|---|---|
| `hearts` | IconHeart | by heart SubType: 2 = 0; 1, 5, 9 = 1; 12 = 2; 8 = 3; 10 = 4; 3 = 5; 6 = 6; 11 = 7; 7 = 8; 4 = 9 (another = 1) |
| `trinkets` | IconTrinket | 0 |
| `chests` | IconChest | variant 52, 54 = 0; 51 = 1; grab bag 69 SubType 2 = 3, else 2; 50, 55, 58 = 4; 360 = 5; 56 = 6; 53 = 7; 60 = 8; 57 = 9 |
| `runes` | IconRune | 0: runes and soul stones |
| `cards` | IconCard | 0: every other card |
| `pills` | IconPill | gold (colour 14, horse flag masked) = 1, else 0 |
| `keys` | IconKey | SubType 2 = 1; 4 = 2; else 0 |
| `bombs` | IconBomb | SubType 4 = 1, else 0 (troll bombs are left out) |
| `poops` | IconPoop | 0: variant 42 |
| `coins` | IconCoin | SubType 2, 6 = 1; 3 = 2; 7 = 3; else 0 |
| `batteries` | IconBattery | SubType 4 = 1, else 0 |
| `beggars` | IconBeggar | slot variant 4, 6 = 0; 18 = 1; 5, 15 = 2; 7 = 3; 9 = 4; 13 = 5 |
| `slots` | IconSlot | slot variant 12 = 0; 8, 11 = 1; 1 = 2; 2 = 3; 3 = 4; 16 = 5; 10 = 6; 17 = 7; 19 = 8. A donation machine (8, 11) playing `CoinJam`, `CoinJam2`, `CoinJam3` or `CoinJam4` is a husk. |
| `ladder` | IconLadder | 0: a crawlspace (grid entity 18, `GRID_STAIRS`) |
| `portal` | IconPortal | 0: effect 1000.161, SubType 980 |
| `present` | IconPresent | 0: the Christmas present, entity 894, any variant (T182, mod 0.7.24; no count) |
| `tree` | IconChristmasTree | 0: the Christmas tree, entity 960 variant 10 (T182, mod 0.7.24; no count) |

A mimic chest (variant 54) counts as frame 4 (a plain chest) while the player is in its room and as frame 0 once they have left, as the game's map only learns a room's contents then. The crawlspace and portal are looked for on entering a room. After that the portal is looked for every 30 updates, and (mod 0.8.8) the crawlspace a thirtieth of the room each update, so every square is read once a second.

Additive: apps that don't know `left` ignore it. `protocol` stays 1.

## `room`

```json
{ "index": 45, "type": 4, "backdrop": 1,
  "pedestals": [ { "id": 118, "name": "#BRIMSTONE_NAME", "group": 0 },
                 { "blind": true, "group": 0 } ] }
```

| Field | Meaning |
|---|---|
| `index` | The room's grid index (the same as `map.current`). |
| `type` | `RoomType` number of the room the player is in. |
| `backdrop` | (mod 0.4.0) The game's `BackdropType` id of the room the player is in (`Room:GetBackdropType()`). Additive; `protocol` stays 1. Only for the current room, read live and never saved; left out when the game doesn't answer. Not a spoiler: it is the look the player is standing in. Several room types share a backdrop id (ordinary Sheol and Cathedral rooms report 14 and 15 like devil and angel rooms), so pick a room's own look by `type`. The app also picks the floor's look from it for rooms without a look of their own (falling back to `floor.stage`/`stageType` when it is missing or not a floor id). |
| `pedestals[].id`, `name` | The item on the pedestal. Left out when blind. Empty pedestals aren't listed. |
| `pedestals[].blind` | `true` when the game shows a "?" instead of the item. |
| `pedestals[].group` | "Choose one" group (`OptionsPickupIndex`); 0 = not part of a group. |
| `pedestals[].known` | `false` when the item isn't in the save's collection yet (not collected on this save, and not held now): the app shows its picture but not its name or description, as the game's own Item Descriptions do. Left out otherwise, and always left out when the save couldn't be read (see `collection`). |

Prices aren't sent. The game already shows them on screen, so the app numbers
the items the same way in every room, shops and devil deals included.

## `players[]`

Player 1 is first. Co-op players, Esau, Tainted Forgotten's Soul, helpers
such as Strawman's Keeper, and similar follow, in the game's own order
(`Isaac.GetPlayer`).

```json
{
  "index": 0, "type": 0, "name": "Isaac",
  "health": { "hidden": false, "maxHearts": 12, "hearts": 9, "soulHearts": 5,
              "blackMask": 4, "boneHearts": 0, "boneMask": 0, "goldenHearts": 0,
              "eternalHearts": 0, "rottenHearts": 0, "brokenHearts": 0,
              "heartLimit": 24 },
  "lives": 1, "livesMaybe": true,
  "shields": [ "holyMantle", "woodenCross" ],
  "pickups": { "coins": 7, "bombs": 2, "keys": 1, "goldenBomb": false,
               "goldenKey": false, "gigaBombs": 0 },
  "stats": { "speed": 1.0, "tears": 2.73, "damage": 5.25, "range": 6.5,
             "shotSpeed": 1.0, "luck": 1.0 },
  "actives": [ { "slot": 0, "id": 105, "name": "#THE_D6_NAME", "charge": 4,
                 "maxCharge": 6, "chargeType": 0, "battery": 0 } ],
  "trinkets": [ { "slot": 0, "id": 2, "golden": false, "name": "#PETRIFIED_POOP_NAME" } ],
  "pockets": [ { "slot": 0, "kind": "card", "id": 1, "name": "#FOOL_NAME" },
               { "slot": 1, "kind": "pill", "color": 3, "identified": false } ],
  "pills": [ { "color": 5, "effect": 5, "name": "#FULL_HEALTH_NAME" } ],
  "items": [ { "id": 4, "name": "#CRICKETS_HEAD_NAME" } ],
  "forms": [ 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 ],
  "controller": 0,
  "twin": { "index": 1, "main": true }
}
```

| Field | Meaning |
|---|---|
| `controller` | The player's `ControllerIndex`. Players on the same controller are one person (Jacob and Esau, a player and their Strawman Keeper). |
| `twin` | Only for pairs that play as one: Jacob and Esau, Tainted Forgotten and his Soul, Tainted Lazarus and his other form (with Birthright). `index` is the other one's place in `players`; `main` is true for the first of the pair (Jacob, Tainted Forgotten, Tainted Lazarus) and false for the second (Esau…). The app shows the main twin's HUD where a solo player's goes and Esau's in the bottom-right, like the game. |
| `ghost`, `baby`, `child` | Sent only as `true`. `ghost`: a co-op player who died and is back as a little ghost. `baby`: a co-op baby (the game's co-op babies, Found Soul and the co-op ghosts are all babies). `child`: a helper with a parent player, such as Strawman's Keeper. |
| `type` | `PlayerType` number; the app uses it for special health (Keeper's coins, The Lost…) and the portrait. |
| `health.*` | Raw values in half hearts, as the game reports them. `blackMask` is the game's black-heart bit mask over soul-heart slots; `boneMask` marks which heart slots after the red containers are bone hearts. The app rebuilds the heart row from these. |
| `lives`, `livesMaybe` | Extra lives; `livesMaybe` is true when one depends on chance (Guppy's Collar, Broken Ankh), so the app shows "x1?". |
| `shields` | Holy Mantle-type shields in draw order (`holyMantle`, `blanket`, `holyCard`, `woodenCross`). **The last entry breaks first.** Which item gave which shield is the mod's best guess from what the player holds; the count is exact. |
| `pickups.*` | Coins, bombs, keys and their golden/giga variants. `poopMana` (Tainted ???), `soulCharge` and `bloodCharge` (Bethanys) appear when the game provides them. |
| `stats.*` | Found HUD values: `tears` is shots per second, `range` is in the game's display units. |
| `smelted[]` | Mod 0.7.21: `{ "id", "name" }` for each smelted (or gulped) trinket found, in the order found; left out when there is none. A held trinket is listed only when a smelted copy of it was found too. |
| `slots` | Mod 0.7.21, Tainted Isaac only: `{ "max": 8 or 12, "items": [ { "id", "name" } ] }`, his items in pickup order without actives, quest items, Birthright and Damocles. Which goes next isn't sent. |
| `slotProbe` | Temporary probe (T218), Tainted Isaac only: one line of plain text for `/watch` with two guesses at the slot the next pickup replaces. The app doesn't read it; it will be removed or replaced. |
| `book` | Mod 0.7.21: `"virtues"`, `"belial"` or `"both"`, the book drawn behind the primary active (the player holds the Book of Virtues, the Book of Belial or both); left out with neither, an empty primary, or the Book of Virtues itself in it. |
| `actives[]` | `slot` 0 primary, 1 Schoolbag, 2–3 pocket actives (the app fills the pocket slots that `pockets[]` leaves free with them, 2 then 3, and draws them in the top-right pocket spot). `powered` (mod 0.7.21) is `true` on the Necronomicon with the Necromancer transformation, else left out. `battery` is the extra charge from The Battery. `chargeType` is the item config's `ChargeType` (0 when the game doesn't answer); the app doesn't read it. |
| `trinkets[]` | Up to two; `golden` set for golden trinkets (the ID is sent without the golden bit). |
| `pockets[]` | Cards and runes (`kind: "card"`), pills (`kind: "pill"`, with `color`, `identified` and, once identified, `effect`). Pocket actives are in `actives`. |
| `pills[]` | For the pill tracker, which is parked for now (the app doesn't use this yet): every pill colour the run has identified, in colour order (`PillColor` 1–13, the frames of the pills in `ui_cardspills.png`), with its `effect` (`PillEffect`) and `name` **for this player** (PHD and False PHD change some effects). Colours the game hasn't identified are left out. Gold pills are never listed, since they do something different each time. Horse pills share their colour's entry. |
| `items[]` | Passive and active collectibles **in pickup order**, duplicates kept. Saved with the run, so continuing a run keeps the order. |
| `forms[]` | Progress toward each transformation, indexed by `PlayerForm` number. Counted by the mod from the items, pills and Kid's Drawing it sees (mod 0.7.18), erring low: 0 to 2, and 3 means transformed. Entries 14 and up are always 0. |
| `statLog` | Additive (mod 0.9.1; `protocol` stays 1): the run's stat changes, for player 1 and, with Jacob, for Esau; left out for everyone else and by older mods. See "The stat log" below. |
| `poops` | Tainted ??? only. `queue` is his upcoming poop spells, next first (up to 6, the length of the game's queue), as `PoopSpellType` numbers (1 normal, 2 corny, 3 burning, 4 stone, 5 stinky, 6 black, 7 holy, 8 liquid, 9 fart, 10 bomb, 11 diarrhea; the frames of `ui_poops.anm2`). `max` is how many poops he can hold. How many he holds now is `pickups.poopMana`. |
| `otherForm` | The Forgotten and The Soul only: `type` and `health` of the form **not** in control (`type` and `health` above are the one in control). Left out under Curse of the Unknown, like `health`. |
| `bag` | Only while the player holds the Bag of Crafting (Tainted Cain's pocket). `items` lists what's in it, oldest first, as the game's crafting components 1–29 (the frames of `ui_crafting.anm2`: 1 red heart, 2 soul heart, 3 black heart, 4 eternal heart, 5 gold heart, 6 bone heart, 7 rotten heart, 8 penny, 9 nickel, 10 dime, 11 lucky penny, 12 key, 13 golden key, 14 charged key, 15 bomb, 16 golden bomb, 17 giga bomb, 18 micro battery, 19 lil' battery, 20 mega battery, 21 card, 22 pill, 23 rune or soul stone, 24 dice shard, 25 cracked key, 26 golden penny, 27 golden pill, 28 golden battery, 29 poop). At most 8. See "The Bag of Crafting" below. |

### The Bag of Crafting

The game's mod API can't read the bag (only REPENTOGON can), so the mod works it out and `bag` is a best guess:

- A pickup goes in when it vanishes within half a second of the swung bag reaching it (80 world units, or the game reporting the bag touching it), **and** the player's own counter for that kind of pickup (coins, keys, bombs, hearts, cards and pills, charges, poops) didn't change between the bag first reaching it and it vanishing (a pickup the player takes changes their counter at once, then lingers for its pickup animation). Double packs add two; a blended heart adds a red and a soul heart.
- A full bag drops its oldest pickup for the new one. The drop button cycles the bag (oldest to the end). A full bag empties when a new item turns up in the player's inventory (a craft).
- `sure` is false when the mod knows it may have missed something: it joined a run without knowing the bag (mod save data missing or from another run), or Tainted Cain crafted an active item while holding one (the old item turns into pickups that go into the bag unseen). It turns true again after the next craft.
- The bag is saved with the run whenever it changes, so continuing a run keeps it.
- No crafting result: the mod doesn't send what the bag would make (mods can't read it, and the known calculation isn't reliable on Repentance+). On Tainted Cain runs the game's own HUD comes back while the bag is full, so the game's preview stays on the main screen (see above).

### The stat log

`{ "start": { "speed": 100, "tears": 273, "damage": 350, "range": 650, "shotSpeed": 100, "luck": 0 }, "late": true, "rows": [ ... ] }`

All stat numbers here are whole hundredths. `start` plus the `changes` of every row without `over` is the player's stats, to the hundredth; a new change can take up to 12 game updates (0.4 s) to get its row, and about a second at a run's start. Use this sum, not `stats`, as the receipt's total. `late` is `true` when `start` isn't the run's own start: the mod joined late, or old rows were added into it (at most 60 are kept). `rows` is oldest first. Rows can change, merge or disappear; `seq` identifies one.

| Field | Meaning |
|---|---|
| `seq` | The row's number, unique in this log. |
| `kind`, `id`, `name` | The cause: `item`, `trinket`, `card`, `active`, `pill` (`id` is the `PillEffect`), `form` (`PlayerForm`), `penny` (a Lucky Penny), `character` (the new `PlayerType`), `reroll` (many items changed at once) or `none` (not known). `id` and `name` are left out where there is none. |
| `also` | Up to two more causes (`kind`, `id`, `name`, `lost`) that came at the same moment; the numbers can't be split between them. |
| `lost` | `true` when the change came from losing the item or trinket. |
| `color`, `horse` | Pills: the colour, only once the game has identified it, and whether it was a horse pill. |
| `changes` | Only the stats that moved, by their names in `stats`. |
| `over` | The change has ended and isn't counted: `"room"` (it lasted one room) or `"time"` (it wore off). Left out while it still applies. |
| `times` | How many of the same change are in this row, from 2. |
| `stage`, `stageType`, `xl`, `at` | The floor (`xl` only under Curse of the Labyrinth) and the run clock (as `run.timeFrames`). |

Jacob's and Esau's logs both carry Jacob's speed. Tainted Lazarus has one log for each form; the one in control is sent.

## `chances`

Present when the game exposes them: `devil`, `angel` and `planetarium`, each
0–1.

`devil` and `angel` are the two numbers the game's Found HUD shows. The game's
mod API gives only the chance of a deal of either kind
(`Room:GetDevilRoomChance`, capped at 1); the mod splits it the way the game
does, by the rules IsaacDocs sets out under that call: whether a devil room
has been seen, walked into or dealt with, The Eucharist, Book of Virtues, Act
of Contrition, Rosary Bead, the key pieces, the shop's donation machine, this
floor's beggars and its angel bonus (`Level:GetAngelRoomChance`: confessionals,
sacrifice room blessings). `devil + angel` is the deal chance, give or take
rounding. Both are 0 on floors where no deal can open, though the game still
gives a chance (mod 0.7.16): the first floor (not XL, Downpour or Dross),
Corpse II, the Ascent, everything after Womb II, and Greed mode's last floor.
If the game won't answer one of those calls, `angel` is left out
and `devil` is the whole deal chance (and it's listed in `problems`).

Tainted Lazarus: The Eucharist, Book of Virtues or Act of Contrition held only
by his other form don't count (the mod can't see them without REPENTOGON), so
the split can differ from the game's then. Key pieces are shared and do count.

The app shows `planetarium` as a ninth stat under the angel chance; the game
itself doesn't show it.

## `death`

```json
{ "gameOver": true, "killer": { "type": 10, "variant": 1, "subtype": 0 } }
```

`killer` is the last thing that damaged the player (for projectiles and similar,
whatever fired them). The app turns it into a name and drawing with
`entities2.xml`. A death that an extra life undoes doesn't set `gameOver`.
