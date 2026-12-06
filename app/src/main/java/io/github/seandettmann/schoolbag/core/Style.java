package io.github.seandettmann.schoolbag.core;

/**
 * The look, in one place: every colour and stroke weight the app draws with.
 * Nothing else should hold a colour literal; the values come from the game's own
 * art where it has them (sampled from the title screen, menus and paper in the
 * art repo), so a new screen picks a token instead of a number. docs/style.md has
 * the reasoning, the contrast of each ink on each ground, and what each is for.
 */
public final class Style {
    private Style() {}

    // ---- the grounds (the game's) ----

    /** The menu wall: behind the welcome pages and, quietly, behind every floor and room. */
    public static final int WALL = 0xFFCCBEBB;
    /** The wall's mean colour with its vignette: what shows if the bundle has no wall picture. */
    public static final int WALL_MEAN = 0xFFC4B4AA;
    /** The paper tan of every page. */
    public static final int PAPER = 0xFFC7B29A;
    /** The paper's tones in the game's art, for the test card (docs/test-card.md): the darker shadow, the middle and the lighter. */
    public static final int PAPER_SHADOW = 0xFF998675, PAPER_MID = 0xFFB09C87, PAPER_LIGHT = 0xFFD7C8B1;

    // ---- the ink ramp, darkest first (on the wall / on paper: contrast) ----

    /** Titles, entries and every main word (the game's menu ink): 7.5 / 6.6. */
    public static final int INK_1 = 0xFF372B2D;
    /** Body text and secondary words (the app's own; the game has no dark step here): 5.6 / 4.9. */
    public static final int INK_2 = 0xFF4A403C;
    /** Line art and secondary marks (the game's menu grey): 2.9 / 2.5. Not for body text. */
    public static final int INK_3 = 0xFF726C69;
    /** Faint decoration: doodles, scribbles, creases (the game's lighter menu grey): 1.9 / 1.7. */
    public static final int INK_4 = 0xFF908789;

    /** The outline round light text, and the one black. */
    public static final int BLACK = 0xFF000000;

    // ---- accents (each one named; a new colour is added here on purpose) ----

    public static final int WHITE = 0xFFFFFFFF;
    /** The dark box behind a banner's words (88% black). */
    public static final int HUD_BOX = 0xE0000000;
    /** Words over a dark box, outlined in black. */
    public static final int HUD_TEXT = 0xFFF5F0EA;
    /** The curse room's wash over the wall (alpha 0x50). */
    public static final int CURSE_WASH = 0x509A3A55;
    /** Added to The Battery's charge bar for its second, golden fill (rgb, clamped). */
    public static final int BATTERY_ADD = 0xFF0000;
    /** "Greed Mode" in the header, over the wall: 4.8 / 4.3. */
    public static final int GREED_GOLD = 0xFF5F4800;
    /** A stat that went up or down, over the wall (outlined): 5.0 / 4.4 and 4.6 / 4.0. */
    public static final int PLUS = 0xFF1A5510, MINUS = 0xFF971A14;

    // ---- the Map tab's rooms (the game's minimap) ----

    /**
     * The outline round every room and the whole group (the game's own is charcoal, not black), and the three
     * fills: the room you are in (brightest), rooms visited, rooms seen but not visited. Sampled from a photo of
     * the game (Dec 6 2026, TV tint included): starting values, to be judged on the Thor.
     */
    public static final int MAP_OUTLINE = 0xFF3C3634;
    public static final int MAP_CURRENT = 0xFFEDDEFD, MAP_VISITED = 0xFFC3B6DA, MAP_UNSEEN = 0xFF817881;
    /** A room's shade band (its top and left edge) as a share of its fill, as in the game's own room pictures. */
    public static final float MAP_SHADE = 0.63f;
    /**
     * The Map page's paper scratches (T49, Sean's mock-up A): a darker core, the paper x SCRATCH_DARK_K, and on some steps a lighter pixel
     * one step down-right, the paper + 22 per channel. Both are drawn translucent (core alpha SCRATCH_DARK_ALPHA, itself faded along
     * the line; light alpha SCRATCH_LIGHT_ALPHA), so they stay quiet. StyleCheck holds the two colours to those rules.
     */
    public static final int SCRATCH_DARK = 0xFF7B6E5F, SCRATCH_LIGHT = 0xFFDDC8B0;
    public static final float SCRATCH_DARK_K = 0.62f, SCRATCH_DARK_ALPHA = 0.42f, SCRATCH_LIGHT_ALPHA = 0.35f;
    public static final int SCRATCH_LIGHT_ADD = 22;

    /** The "something is left" badge on a room that shows a type icon: red, so it reads on the light fills and not as part of the dark outline beside it. */
    public static final int MAP_BADGE = 0xFFC4262E;

    // ---- the dark grounds (Settings > Backgrounds; docs/style.md) ----

    /**
     * Dirt's flat ground, and the one under every Dynamic look: the mean of the Basement floor tile (luma 42.6),
     * the lighter, redder brown. StyleCheck holds the dark inks legible on it.
     */
    public static final int DIRT = 0xFF3F231D;
    /** Secondary words over a dark ground (the header's floor name and clock). */
    public static final int HUD_DIM = 0xFFBDB0A2;
    /** "Greed Mode" in the header over a dark ground. */
    public static final int GREED_GOLD_DARK = 0xFFF2C94C;
    /** A stat that went up or down, over a dark ground (outlined). The minus is lighter than 0.4.0's F0504A, which fails on the Basement brown. */
    public static final int PLUS_DARK = 0xFF63D64A, MINUS_DARK = 0xFFFF6A60;
    /** The curse room's wash over a dark ground. */
    public static final int CURSE_WASH_DARK = 0x59180010;
    /** Added to a wall doodle (drawn in INK_1) to bring it up to WALL's tone over a dark ground: INK_1 + this = WALL. */
    public static final int DOODLE_LIGHT_ADD = 0x95938E;
    /** How strong a wall doodle is over the pale wall, and over a dark ground. */
    public static final float WALL_DOODLE_PALE = 0.13f, WALL_DOODLE_DARK = 0.12f;

    /** The inks the header and stats use on a ground: main words, the header's line, Greed Mode, and a stat going up or down. */
    public static final class Ground {
        public final boolean dark;
        public final int main, line, greed, plus, minus;

        Ground(boolean dark, int main, int line, int greed, int plus, int minus) {
            this.dark = dark; this.main = main; this.line = line; this.greed = greed; this.plus = plus; this.minus = minus;
        }
    }

    public static final Ground ON_PALE = new Ground(false, INK_1, INK_2, GREED_GOLD, PLUS, MINUS);
    public static final Ground ON_DARK = new Ground(true, HUD_TEXT, HUD_DIM, GREED_GOLD_DARK, PLUS_DARK, MINUS_DARK);

    public static Ground onGround(boolean dark) { return dark ? ON_DARK : ON_PALE; }

    // ---- the welcome page's fold crease: ink and light, translucent ----

    public static final int CREASE_DARK = fade(INK_1, 0x59);
    public static final int CREASE_LIGHT = 0x8CFFFFFF;

    // ---- stroke weight ----

    /** One game pixel at the app's 4x: the fine stroke (pencil lines, creases, scribbles). */
    public static final int UNIT = 4;

    /** A colour with its rgb scaled (a darker or lighter shade of it), alpha kept. */
    public static int scale(int argb, float f) {
        int r = Math.min(255, Math.round((argb >> 16 & 255) * f)), g = Math.min(255, Math.round((argb >> 8 & 255) * f)),
                b = Math.min(255, Math.round((argb & 255) * f));
        return (argb & 0xFF000000) | r << 16 | g << 8 | b;
    }

    /** A colour with another alpha (0 to 255). */
    public static int fade(int argb, int alpha) {
        return (argb & 0xFFFFFF) | (alpha << 24);
    }
}
