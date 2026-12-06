# Test card

A hidden page on each screen for comparing the two screens' colours (tickets
T30 and T31). Both draw the same swatches in the same order; this table is the
one source for both. Hex values are the game's own colours.

- The mod draws it on the main screen while a run is going and the debug global
  `SchoolbagTestCard` is `true` (set it in the game's debug console; set it back
  to `false` to remove it), or `GET /testcard?on=1` / `?on=0` over HTTP, which sets
  the same flag and answers `on` or `off` (no `on` just reports; it isn't a `/state`
  read, so the game's HUD is left alone). `/state` carries `testCard: true` while it
  shows, and `/watch` shows on or off. Additive, no protocol bump (T32).
- The app shows it on a hidden page reached from About (T31). The page has a
  "Top screen card" switch that calls `/testcard` (T32); greyed with "Start a run
  first" while there is no run.

## Swatches

Left to right, in this order.

| # | Name | Hex |
|---|---|---|
| 1 | menu wall | CCBEBB |
| 2 | paper tan | C7B29A |
| 3 | paper shadow | 998675 |
| 4 | paper mid | B09C87 |
| 5 | paper light | D7C8B1 |
| 6 | ink | 372B2D |
| 7 | grey | 726C69 |
| 8 | black | 000000 |
| 9 | white | FFFFFF |

## Grey ramp

16 steps from black to white, left to right. Step `i` (0 to 15) is
`round(255 * i / 15)` on each of red, green and blue: 00, 11, 22, 33, 44, 55,
66, 77, 88, 99, AA, BB, CC, DD, EE, FF.

## How the mod draws it

No art of ours: a small patch from inside the game's paper strip is stretched to
each swatch, with its own colour multiplied to black and the wanted colour added
as the colour offset, so the result is exactly the wanted RGB.
