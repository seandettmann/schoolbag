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

    // ---- the ink ramp, darkest first (on the wall / on paper: contrast) ----

    /** Titles, entries and every main word (the game's menu ink): 7.5 / 6.6. */
    public static final int INK_1 = 0xFF372B2D;
    /** The big "Time:" line on the sheet (the mock-up's (70, 58, 56)). */
    public static final int CLOCK_INK = 0xFF463A38;
    /** T213: the stat notice on the time line: its total, a rise, a fall and their outline (not 0: that tint means none). */
    public static final int NOTICE_TOTAL = 0xFFFFFFFF, NOTICE_UP = 0xFF3FD435, NOTICE_DOWN = 0xFFFF3B30, NOTICE_EDGE = 0xFF101010;
    /** Body text and secondary words (the app's own; the game has no dark step here): 5.6 / 4.9. */
    public static final int INK_2 = 0xFF4A403C;
    /** Line art and secondary marks (the game's menu grey): 2.9 / 2.5. Not for body text. */
    public static final int INK_3 = 0xFF726C69;
    /** Faint decoration: doodles, scribbles, creases (the game's lighter menu grey): 1.9 / 1.7. */
    public static final int INK_4 = 0xFF908789;

    /** The outline round light text, and the one black. */
    public static final int BLACK = 0xFF000000;

    // ---- W2: draw and erase ----

    /** The pencil's pale edge in a run, the eraser ring's pale edge, and the size pips filled for the current size (233, 218, 223). */
    public static final int INK_PALE = 0xFFE9DADF;
    /** The lighter grain in the pencil's shade, which is INK_4 (172, 160, 152). */
    public static final int SHADE_GRAIN = 0xFFACA098;
    /** The size pips not filled (96, 84, 84). */
    public static final int PIP_DIM = 0xFF605454;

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
    /** The faint pencil lines across the Notes tab (T135): INK_3 at a third. */
    public static final int PENCIL = 0x55726C69;

    /** A stat that went up or down, over the wall (outlined): 5.0 / 4.4 and 4.6 / 4.0. */
    public static final int PLUS = 0xFF1A5510, MINUS = 0xFF971A14;

    // ---- the preset crayons (T210; black is INK_1) ----

    public static final int BLOT_RED = 0xFFC4262E, BLOT_BLUE = 0xFF2B5CB8, BLOT_GREEN = 0xFF2F8636, BLOT_WHITE = 0xFFF5F0EA;
    /** The crayon's tip outline, and the unlit one's tip, shade and outline (the dark pencil's tones). */
    public static final int CRAYON_EDGE = 0xFF080101, CRAYON_DIM = 0xFF54483C, CRAYON_DIM_SHADE = 0xFF45382D, CRAYON_DIM_EDGE = 0xFF030000;
    /** T209: the picker's doodled outlines, and the pale ring inside its markers' black one. */
    public static final int PICKER_PENCIL = 0xFF806C5E, PICKER_PALE = 0xFFF0E8DC;

    // ---- the menu pages (Settings, Help, About, Performance) ----

    /** The dark chip behind what has to be typed (--luadebug), its words in HUD_TEXT. */
    public static final int CHIP = 0xFF2A2022;
    /** The cross and a bad verdict's words, on paper. */
    public static final int BAD_RED = 0xFF7A0000;

    // ---- the Map tab's rooms (the game's minimap) ----

    /**
     * The outline round every room and the whole group (the game's own is charcoal, not black), and the three
     * fills: the room you are in (brightest), rooms visited, rooms seen but not visited. The game's own greys
     * (T53, Dec 7 2026; the first lavender values came from a tinted TV photo).
     */
    public static final int MAP_OUTLINE = 0xFF2A2828;
    public static final int MAP_CURRENT = 0xFFF4F4F4, MAP_VISITED = 0xFFA8A8A8, MAP_UNSEEN = 0xFF666666;
    /** A room's shade band (its top and left edge) as a share of its fill, as in the game's own room pictures. */
    public static final float MAP_SHADE = 0.63f;
    /** A room known only from the Compass or Blue Map. */
    public static final int MAP_DARK_EDGE = 0xFF141212, MAP_DARK = 0xFF201D1D;

    /** The "something is left" badge on a room that shows a type icon: red, so it reads on the light fills and not as part of the dark outline beside it. */
    public static final int MAP_BADGE = 0xFFC4262E;

    // ---- the dark grounds (Settings > Backgrounds; docs/style.md) ----

    /**
     * Dirt's flat ground: the mean of the New 3DS's Basement bottom-screen picture, 734136 (Sean, Dec 12: Dirt
     * matches the 3DS colour). StyleCheck holds the dark inks legible on it.
     */
    public static final int DIRT = 0xFF734136;
    /** Secondary words over a dark ground (the header's floor name and clock). */
    public static final int HUD_DIM = 0xFFBDB0A2;
    /** A stat that went up or down, over a dark ground (outlined). The minus is lighter than 0.4.0's F0504A, which fails on the Basement brown. */
    public static final int PLUS_DARK = 0xFF63D64A, MINUS_DARK = 0xFFFF6A60;
    /** The curse room's wash over a dark ground. */
    public static final int CURSE_WASH_DARK = 0x59180010;
    /** T102: the Ascent's dawn light, drawn over the floor's look at the dawn's own alphas (Backdrops.dawnLight). */
    public static final int DAWN = 0xC9A582;
    /** Added to a wall doodle (drawn in INK_1) to bring it up to WALL's tone over a dark ground: INK_1 + this = WALL. */
    public static final int DOODLE_LIGHT_ADD = 0x95938E;
    /** How strong a wall doodle is over the pale wall, and over a dark ground. */
    public static final float WALL_DOODLE_PALE = 0.13f, WALL_DOODLE_DARK = 0.12f;

    /** The inks the header and stats use on a ground: main words, the secondary line ink, and a stat going up or down. */
    public static final class Ground {
        public final boolean dark;
        public final int main, line, plus, minus;

        Ground(boolean dark, int main, int line, int plus, int minus) {
            this.dark = dark; this.main = main; this.line = line; this.plus = plus; this.minus = minus;
        }
    }

    public static final Ground ON_PALE = new Ground(false, INK_1, INK_2, PLUS, MINUS);
    public static final Ground ON_DARK = new Ground(true, HUD_TEXT, HUD_DIM, PLUS_DARK, MINUS_DARK);

    /** Dirt's inks: ON_DARK's main, and a lighter line, plus and minus, each just over 4.5 on DIRT's lighter ground. */
    public static final Ground ON_DIRT = new Ground(true, HUD_TEXT, 0xFFC9BEB3, 0xFF69D851, 0xFFFFA9A3);

    public static Ground onGround(boolean dark) { return dark ? ON_DARK : ON_PALE; }

    /** The inks for a ground: Dirt takes ON_DIRT, any other dark ground ON_DARK, Pale ON_PALE. */
    public static Ground onGround(boolean dark, boolean dirt) { return dirt ? ON_DIRT : onGround(dark); }

    // ---- the welcome page's rule under Isaac's line, on the 3DS paper ----

    public static final int RULE = 0xFF9F9698;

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

    /** T217: the left column's change numbers, as the game's Found HUD tints them (over its white font, drawn at half). */
    public static final int STAT_UP = 0x00FF00, STAT_DOWN = 0xFF0000;
}
