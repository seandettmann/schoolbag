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

Accents (`HUD_TEXT`, `CURSE_WASH`, `GREED_GOLD`, `PLUS`, `MINUS`, `WHITE`, `HUD_BOX`, `BLACK`) are named in `Style` too. A new colour is added there on purpose, with a reason.

## Stroke weight

`Style.UNIT` is one game pixel at the app's 4x (4 points): the fine stroke used by pencil lines, creases and scribbles. Nothing is drawn at a fractional width.

## Text

- Hand lettering (cut from the game's own words) is for the welcome title and the menu entries only. The kit's letters stand on a steady line.
- Everything else is the game's font (`Face`), at whole multiples of its pixel grid where it fits: Team Meat 16 at 16, 32, 48, 64; Team Meat 20 at 20, 40, 60, 80; Tempesta at 13, 26, 39, 52. Isaac's line on the welcome page is `Face.SMALL` at 48, three of its pixels.
- On the sheet, text follows the sheet's slope in whole sheet pixels (`Pages.stepped`), never by rotating: rotation blurs pixel art.

## Still open

Sizes in use that are off the grid (30, 38, 40, 44, 46, 50, 54, 56, 60, 70, 72 and the item-name steps), the contrast of Greed gold and the green and red stat numbers, and a check that fails the build on a colour literal outside `Style`.
