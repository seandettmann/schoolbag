# Waiting on the Thor

Tests only the device can do. Remove a line when Sean reports it passed; full steps are in the ticket (search its number in `tickets-0.4-archive.md` or `tickets-0.4.md`) or the checklist named.

Before testing: mod 0.7.11 loaded (untick and re-tick it in GameNative's Manage Workshop) and app v0.7.5-test.143 or later.

## Start and continue a run
- [ ] T123: no self-pausing at run start (one flicker may happen the first time); the blinking Gamekid icon is gone.
- [ ] T111: Notes shows your marks; `/watch` `collection:` says `read` with a path.
- [ ] T85 (with T111): does Notes' "Next goal" still say it can't read your save's marks? If so, copy `/watch`.

## In a run
- [ ] T135 (new test build): Notes shows the chances and stat marks over Next goal; a stat item shows its change, then the marks; Jacob & Esau side by side; nothing left of the trinkets; Settings has no Stats row.
- [ ] T128 (new test build): hold the time line; the readings update; white on black; they scroll; Copy state pastes; Close; the controller still drives the game while it is open.
- [ ] T118: the passive icons don't move when you pick up or use a card.
- [ ] T96, T99: passive icons with a map item and a curse, playing and paused; Restock; challenge destination.
- [ ] T89: the Settings icon shows only on a real pause, not boss intros or floor changes.
- [ ] T110: hold Select + X on the pause screen to restart (`thor-checklist-0.7.2-restart.md`).
- [ ] T93: die; the tabs keep their content; restart or quit returns to the between-runs page.

- [ ] T84: hold the Bible, pick up the Rosary; if no transformation shows under the items on My Stuff!, copy `/watch`.
- [ ] T134 (needs a new test build): pick up something toward a transformation and see it under the items; tap it, then the panel; with more than four, the "+"; on Jacob & Esau, taps and swipes on each side; Notes shows only the next goal.

## Specific places
- [ ] T92: fresh Dross II, visited rooms are lit, also after the white fire.
- [ ] T116 (needs a new test build): on Downpour II or Dross II the mirror room shows its icon on the Map, before and after going through the mirror, when the game's minimap shows it.
- [ ] T130 (same build): in the mirror world the Map's icons are flipped like the game's minimap (challenge sword, "?").
- [ ] T117: a boss challenge room shows the bloody sword; an ordinary one doesn't.
- [ ] H3, T113: hearts under Curse of the Unknown, and the white-fire ghost form.
- [ ] `/watch` `left:` lists each room once (mod 0.7.7).

## Menus and waiting page
- [ ] T125 (mod 0.7.9 + new test build): exit to the menu: the waiting screen comes at once, no long black. Die and wait 30 s: the tabs stay. Then leave: fades at once. Die and restart: straight to the new run. Restart with R or Select + X mid-run: note any black. Start a new run and continue one: note when the welcome screen starts to fade, against the game's loading screen (the first run after launching the game gets no early fade).
- [ ] T121: no Back on Settings, Help, About, Language; Performance page from About.
- [ ] Passive icons (needs a new test build): pause with no card or pill, icons keep their size; on a cursed floor no curse icon at top right, and tapping the passive one shows its name; same for a challenge goal; Greed Mode header has text only.
- [ ] T114: the redrawn Gamekid icon.
- [ ] T119, T120: waiting drawings have even line weight and no doodle showing through.
- [ ] T126 (new test build): watch the greed drawings' frames on the waiting screen; no outline thins out or breaks up.

## Numbers to capture
- [ ] T101 (unblocks T102): on a Dad's Note run (or console `giveitem`, then the Strange Door), capture `/watch` (hold the time line, Copy state) on every Ascent floor: floor name, stage, stage type, backdrop id, `isAscent`.
- [ ] P2, P6: `/watch` `perf` and state `avgMs`; logcat first-search ms.

## Looks to review
- [ ] T103b: random floor decals on the floors that weren't mocked up (Dynamic backgrounds), and whether Angel's decals are the right darkness (T103a's open question).
- [ ] Very sparse floor decals (one floor in three): over a few floor changes, do plain, very sparse and sparse all turn up and read well?

## Older checklists not yet confirmed
- [ ] `thor-checklist-0.7.0-ebb.md` (boss bars).
- [ ] T4 (leftovers on the map).

- T136 (test.143): bigger pickup counters and lighter shadow, including golden and giga bombs; do the 3.5x icons look uneven? No pale second sheet on welcome, Settings, Help, About.

- T137 (mod 0.7.11): pick up an item or trinket; the description has a thin outline like the game's, not a black block.

## Startup signal (T138, needs mod 0.7.12 uploaded and a new test build)
- [ ] With `--luadebug` on, close both, then launch Isaac and Schoolbag together. Open About (it says "Isaac loading: not heard yet" until Isaac gets there). When the title screen appears, note the whole About line: "M s ago" is how long the message came before the title.
- [ ] Do that a few times, some skipping the intro and some watching it through; note which, and the line each time. If it never changes from "not heard yet", say so.
