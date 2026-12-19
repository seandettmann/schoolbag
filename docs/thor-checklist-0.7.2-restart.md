# Thor checklist: hold Select + X on the pause screen to restart (mod 0.7.2, T110)

- [ ] On the pause screen, hold Select + X for 1 second: the run restarts (new seed). Release before 1 second: nothing happens.
- [ ] The restart command runs from the render callback while paused; confirm it really restarts (if not, the hold needs another hook).
- [ ] Select and X do nothing else in the pause menu while held (no menu change, no sound, no item picked).
- [ ] The Thor's X button is the game's shoot-up action (Nintendo layout: the Thor X is the game's Y) under GameNative. If it is another action, note which and change the one constant (`ACTION_X` in `signals`, fallback 4).
- [ ] Pressing Select while paused leaves the app on its current tab (a Settings tab stays open; the map doesn't toggle follow/whole floor). After resuming with Select still held, the app still doesn't jump.
- [ ] Holding Select + X during play never restarts; neither does holding it in a boss intro or a floor change. Select in play still jumps the app to the Map tab.
- [ ] Holding X alone never restarts.
- [ ] Restart works in a boss room's pause menu and on a seeded run (seeded: starts that seed again, like R).
- [ ] The app returns to its between-runs page and picks up the new run.
- [ ] Keyboard: R still restarts; Tab + Left arrow does not.
