# Thor test checklist: tab animation, pocket flip and in-run Settings (app 0.5.1, no mod change)

Verified off-device only (Render and the off-device checks). Note anything off with a photo and what you were doing. The app is installed through Obtainium (About shows the version); the mod needs no update for these three.

## Tab animation (T87)
- [ ] Tap Items, Notes and Map in turn: the tapped icon lights up and the old one dims, quickly (about a fifth of a second).
- [ ] The tapped icon does not grow at any point.
- [ ] Tapping the tab that is already open does nothing (no flash, no buzz).
- [ ] Select (the game's Map button) from Items or Notes returns to Map with the same quick light-up.

## Pocket flip (T86)
- [ ] Two cards (for example two tarot cards): swapping them flips both.
- [ ] A card with a pill: they slide, no flip, in both orders.
- [ ] A card with a rune or soul stone: they slide.
- [ ] Two pills: they slide.
- [ ] Pick up a second pocket item while holding a card: the new item fades in, nothing flips.

## Settings icon while paused (T88)
- [ ] Open the pause menu: after about three quarters of a second a Gamekid appears above the Map tab, fading in. Map, Items, Notes, the pencil and the eraser stay put.
- [ ] Walking between rooms or taking a quick pause does not make the icon flicker on and off.
- [ ] Pause in a normal room: the icon appears after about 3/4 s. Pause right after entering an ordinary room: it appears (no waiting window).
- [ ] Uncleared boss room (mod 0.5.2, T89): no icon during the VS screen; read `pauseGap` on `/watch` and raise the mod's boss gap if it is over 60. Pause about 2 s after entering a boss room: the icon appears.
- [ ] Trapdoor and light beam: no icon through the cutscene and the new floor's arrival. If reached: Mom's Heart, Hush, Delirium, Mega Satan, Mother, a Greed-mode boss wave (known: pauses with no room change may still show it).
- [ ] Tap the Gamekid: the Settings tab opens with the Gamekid lit. Three rows (Hide the game's HUD, Backgrounds, Banner language), centred, easy to read, no Back button.
- [ ] Toggle Hide the game's HUD and change Backgrounds from there: the game's screen reacts as it does from the welcome page's Settings.
- [ ] Banner language opens a list inside the tab; picking one works; tapping the Gamekid or another tab leaves the list.
- [ ] Unpause the game with Settings open: the icon fades out and the app returns to the tab you were on (try from Map, Items and Notes).
- [ ] Unpause while the language list is open: same return.
- [ ] Jacob and Esau run: the icon sits in the same place and nothing overlaps the twins' pocket card.
- [ ] Thumb check: with the icon showing, Map, Items and Notes are still easy to hit.
