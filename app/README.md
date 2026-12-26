# Schoolbag app

The Android half of Schoolbag, the dual-screen companion: it draws the HUD on
the bottom screen from the mod's state (see `../docs/protocol.md`). Plain Java and the Android framework only, no
libraries.

- `src/main/java/.../core/`: everything that decides what's on screen (the
  state, the hearts, the layout of every page). Plain Java with no Android in
  it, so it compiles and runs off the device too.
- `src/main/java/.../`: the Android side: the full-screen view, the poller
  that reads the mod ten times a second, and drawing onto the Canvas.
- `dev/`: draws any page into a PNG off the device, from the same art, for
  checking against the mock-ups:

      javac -d /tmp/sb src/main/java/io/github/seandettmann/schoolbag/core/*.java dev/*.java
      java -cp /tmp/sb Render <art folder> <state.json or -> out.png [items|map|notes] [main|help|about]

  With no run (`-`), `welcome=<state> line=<n> pic=<picture, or dr<N>> under=<entry>
  t=<ms> shift=<x>,<y> killer=<type>.<variant>` choose what the welcome page
  shows, and `lang=<code>` draws any page with the game's words in another
  language (see `Render.java`). Four checks run off the device too:
  `io.github.seandettmann.schoolbag.core.LineCheck <art folder>` writes every
  one of Isaac's lines in the hand lettering many times over and fails if
  one doesn't fit in two lines, `...core.WelcomeCheck <art folder>` walks
  the welcome page through an evening's states, and `...core.CardCheck <art
  folder>` fits every card's name on the Map strip in every language.
  `TabsCheck <art folder> <state.json>` (no package) checks that a tap on each tab icon selects its tab.
  The app draws no hearts, shields or extra lives at all (H3): the mod draws them on
  the top screen (what mod 0.5.0 and later send as `mod.heartsOnTop`), and with an
  older mod the bottom screen simply shows none. Stills and mock-ups are still
  rendered from a state with `mod.heartsOnTop` true, as the mod's own state has it.
  `...core.StackCheck <art folder>` checks the trinkets' places.
  `...core.MenuCheck <art folder>` checks what the menu pages share (`core/Menu`): its regions, its helpers and
  covering the parchment's doodles.
  `...core.StatsCheck <art folder> <state.json>` checks the Notes tab's stats: the mark levels, their places
  for one player and for Jacob and Esau, and the change numbers; `Render` takes `change=<key>:<n>`.
  `...core.MapMarksCheck` (no art folder needed) checks the layout of the
  marks on the Map's rooms: their slots for every room shape, mirrored or
  not, and that nothing is drawn outside its slot. `...core.DrawingsCheck
  <art folder>` checks every welcome and death picture (both frames, shifted
  0 and +-8) for clipping and centring, and that each page's deck shows them
  all before any repeat. With a finished run's state, `pic=ghost` or `pic=dr<N>`
  chooses the death page's picture.

  On the Items tab `Render` also takes `formtap=<form>[/1]` (that transformation's panel; /1 is Esau's), `shelf=<n>[/1]`
  (the first transformation listed, as the "+" or a brother's side arrow steps), `sel=<n>`, `page=<n>`, `twin=<0|1>` and `open` as the 6th argument
  (an item's panel).

  `../tools/check.sh app` compiles and runs every check at once. Newer checks, all run the same way (`<art folder>` first, then a state file where one is needed; `tools/check.sh`
  shows each command): `StyleCheck` (colours, inks, text sizes; needs no art), `LanguageCheck` (which language the app and the mod get; needs no art), `RestartKeyCheck` (the R Key's hold; needs no art), `SpotCheck` (the two
  actives' 6 point tuck for four item pairs), `FloorFadeCheck` and `RunFadeCheck` (the floor-change and
  run start and end fades' timing), `NextGoalCheck`, `LookForCheck`, `NotesCheck`, `ItemsCheck`,
  `MapZoomCheck`, `GammaCheck`, `WordInkCheck`, `SwapCheck` and `InkCheck` (draw and erase: the layers, the
  waiting page's strokes and the session id, the eraser; `Render` takes `draw=1`, `pen=fine|bold|shade`, `strokes=mock|modes`, `moved=<room>`, `tool=eraser`,
  `eraser=1|2|3` and `ring=x,y`).

  `../tools/mock_server.py` makes state files and serves the same data live.

**Game art is never committed here.** The build reads it from
`src/main/assets/art` (git-ignored), which GitHub's build fills from the private
`schoolbag-art` repo. `../tools/artbundle/build_bundle.py` makes that folder from an
extraction of the game.

**Builds:** every push to `main` that touches `app/` runs the checks and builds
the app on GitHub (`.github/workflows/app.yml`). Nothing is published until the
workflow is run by hand: `prerelease` for a test build, `release` for a public
one, which Obtainium picks up.

`icon/` holds the app icon (our own art, drawn by `../tools/draw_icon.py`): the
two adaptive-icon layers at 432 x 432 and a 192 x 192 square for older
launchers.
