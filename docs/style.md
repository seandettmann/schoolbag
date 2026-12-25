# Style: one look, in one place

Every colour and stroke weight the app draws with lives in `core/Style.java`. A screen picks a token; it never writes a colour literal. Values come from the game's own art where it has them (sampled from the title screen, menu sheets and paper in the art repo).

## Grounds

| Token | Value | Use |
|---|---|---|
| `WALL` | CCBEBB | the menu wall: welcome pages and, quietly, every floor and room |
| `WALL_MEAN` | C4B4AA | the wall's mean colour with its vignette: the fallback when the bundle has no wall picture |
| `PAPER` | C7B29A | the paper tan of every page |

## Ink ramp (contrast on wall / on paper)

| Token | Value | Contrast | Use |
|---|---|---|---|
| `INK_1` | 372B2D | 7.5 / 6.6 | titles, entries, every main word (the game's menu ink) |
| `INK_2` | 4A403C | 5.6 / 4.9 | body text and secondary words (the app's own; the game has no dark step here) |
| `INK_3` | 726C69 | 2.9 / 2.5 | line art and secondary marks (the game's menu grey); not for body text |
| `INK_4` | 908789 | 1.9 / 1.7 | faint decoration: doodles, scribbles, creases |

The pencil's Shade (T153) is `INK_4` with a lighter speckle, `SHADE_GRAIN` ACA098.

Accents (`HUD_TEXT`, `CURSE_WASH`, `GREED_GOLD`, `PLUS`, `MINUS`, `WHITE`, `HUD_BOX`, `BLACK`) are named in `Style` too. A new colour is added there on purpose, with a reason.

The Map tab's rooms have their own tokens (T53, Dec 7 2026: the game's own greys; the first lavender values were sampled from a tinted TV photo): `MAP_OUTLINE` 2A2828 (every outline pixel of the room pictures and the ring round the group), `MAP_CURRENT` F4F4F4, `MAP_VISITED` A8A8A8 and `MAP_UNSEEN` 666666 (the fills), and `MAP_SHADE` 0.63 (the shade band along a room's top and left edge, as a share of its fill). The "something is left" badge on a type icon is `MAP_BADGE` (a red C4262E): white vanishes on the light fills, and a dark one runs into the outline beside it.

## Dark grounds (Settings > Backgrounds: Dirt and Dynamic)

The page is dark when Backgrounds is Dirt or Dynamic (`Backdrops.dark(ui)`); Pale is the light wall. Text on the ground (the header's line, the hearts' lives, Greed Mode, the stats and their differences) then takes `Style.ON_DARK` in place of `Style.ON_PALE`; `Hud.g` is the set for the frame. Text on paper, scraps and dark boxes is the same on every ground. Every ink of `ON_DARK` has an rgb sum over 384 (`Hud.outlined` outlines those in black), every ink of `ON_PALE` is at most 384, and they hold at 4.5 against the Basement tile's mean 3F231D (the lightest the Dynamic looks go) and grey 45 (the darkest). Dirt has its own lighter ground and inks (below).

| Role (`Ground`) | On pale | On dark (`ON_DARK`) | On 3F231D / grey 45 |
|---|---|---|---|
| `main` (the twins' stats, lives, pocket name) | `INK_1` 372B2D | `HUD_TEXT` F5F0EA | 12.6 / 12.2 |
| `line` (the header's line: curses and Greed's wave) | `INK_2` 4A403C | `HUD_DIM` BDB0A2 | 6.7 / 6.5 |
| `greed` ("Greed Mode") | `GREED_GOLD` 5F4800 | `GREED_GOLD_DARK` F2C94C | 9.0 / 8.7 |
| `plus` (a stat went up) | `PLUS` 1A5510 | `PLUS_DARK` 63D64A | 7.7 / 7.4 |
| `minus` (a stat went down) | `MINUS` 971A14 | `MINUS_DARK` FF6A60 | 5.1 / 4.9 |

`DIRT` 734136 (115,65,54) is the mean of the 3DS Basement picture: Dirt's flat ground only. Dynamic no longer sits on it (0.5.0 changelog: "Dynamic no longer uses the Dirt colour anywhere"); its looks keep `ON_DARK`, checked on 3F231D and grey 45 as before. On 734136 three `ON_DARK` inks fall under 4.5 (line 3.90, plus 4.43, minus 2.95), so Dirt takes `Style.ON_DIRT` through `Style.onGround(dark, dirt)` (`Hud` passes whether `Backdrops.mode(ui)` is Dirt): the same `main` and `greed`, `line` C9BEB3 (4.53 on DIRT), `plus` 69D851 (4.55) and `minus` FFA9A3 (4.51), all light (rgb sum over 384). 0.4.0's minus, F0504A, failed 4.5 on the old dirt, so the dark minus is lighter. `CURSE_WASH_DARK` is the curse room's wash over a dark ground. Wall doodles are cut in `INK_1`: over the pale wall (Pale) they are drawn as they are at `WALL_DOODLE_PALE` (13%); over a dark ground (Dirt, Dynamic) `DOODLE_LIGHT_ADD` is added to them (`INK_1` + it is exactly `WALL`) and they are drawn at `WALL_DOODLE_DARK` (12%), so they show as the wall's own tone.


The Time line (0.5.0) sits on the parchment, not on the ground: the game's Team Meat 12 bitmap font at 4x, tinted `CLOCK_INK` 463A38 on every Backgrounds mode.

## Stroke weight

`Style.UNIT` is one game pixel at the app's 4x (4 points): the fine stroke used by pencil lines, creases and scribbles. Nothing is drawn at a fractional width.

## Text

- Hand lettering (cut from the game's own words) is for the welcome title and the menu entries only. The kit's letters stand on a steady line.
- Everything else is the game's font (`Face`), at whole multiples of its pixel grid where it fits: Team Meat 16 at 16, 32, 48, 64; Team Meat 20 at 20, 40, 60, 80; Tempesta at 13, 26, 39, 52. Isaac's line on the welcome page is `Face.SMALL` at 48, three of its pixels.
- On the sheet, text follows the sheet's slope in whole sheet pixels (`Pages.stepped`), never by rotating: rotation blurs pixel art.

## Checks

`StyleCheck` (`java -cp <classes> io.github.seandettmann.schoolbag.core.StyleCheck app/src/main/java`, no art needed) fails on a colour literal outside `Style`, an ink under its contrast floor (4.5 on the wall for the inks, Greed gold and the stat numbers; line art and decoration keep the relaxed floors above; every `ON_DARK` ink 4.5 on both browns and grey 45, with its rgb sum over 384 and every `ON_PALE` ink's at most 384) and a literal `Face` size off its grid. Greed gold is `5F4800` (4.8 on the wall), the stat numbers `1A5510` and `971A14` (5.0 and 4.6).

## Text sizes at run time

Card layout pass (0.4.4): item names are 60, else 40, else two lines at 40 (a handful of German, Spanish and Russian names; every name in the bundle fits), on `Face.TITLE`'s grid. Challenge names are 60 or 40 and boss names 48 or 32; the map's pocket names are 48, else 32 with their note at 32; the card text (`Hud.BODY`) is 64; item descriptions are 48. Every literal size is on its font's grid, and so is every step of every ladder. Anything chosen by measuring still has to end on a grid size. The About and Help headings are at 32 like the text under them: at 48 the version line runs off the paper.

## Active item placement (3DS layout)

With one active held (T82), its drawn pixels sit vertically centred on the charge bar: the corner is x 86 and y = 143 - 5 * h, where h is the drawn height in game pixels (the bar's ink runs y 18 to 268, middle 143), at 10x, and never above y 18. With two actives the primary and second keep their own templates (`Hud.SPOT_X`, `Hud.SPOT_Y`, `Hud.cornerAt`).
