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

    // ---- the welcome page's fold crease: ink and light, translucent ----

    public static final int CREASE_DARK = fade(INK_1, 0x59);
    public static final int CREASE_LIGHT = 0x8CFFFFFF;

    // ---- stroke weight ----

    /** One game pixel at the app's 4x: the fine stroke (pencil lines, creases, scribbles). */
    public static final int UNIT = 4;

    /** A colour with another alpha (0 to 255). */
    public static int fade(int argb, int alpha) {
        return (argb & 0xFFFFFF) | (alpha << 24);
    }
}
