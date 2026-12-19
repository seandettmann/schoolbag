# Thor checklist: hold Select + X to restart (mod 0.7.2, T110)

- [ ] Hold Select + X for 1 second: the run restarts (new seed). Release before 1 second: nothing happens.
- [ ] The Thor's X button is the game's shoot-left action under GameNative. If it is another action, note which and change the one constant (`ACTION_X` in `signals`, fallback 4).
- [ ] Holding X alone (shooting left) never restarts; Select alone only flips the app to its Map tab.
- [ ] Restart works with the pause menu closed, in a boss room and on a seeded run (seeded: starts that seed again, like R).
- [ ] The app returns to its between-runs page and picks up the new run.
- [ ] Keyboard: R still restarts; Tab + Left arrow does not.
