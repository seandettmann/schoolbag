package io.github.seandettmann.schoolbag.core;

/**
 * Settings, between runs and as the paused run's tab (T172, re-spaced in T217; the stills are stats-return-2027-01-01
 * in the art repo, tools/mockups/3dsplus). Positions are in the screen's 1240 x 1080 points. Drawn with Menu. Game HUD
 * over On and Off, Background over its three choices, the way in to the Stats page and, paused with a mod that can
 * restart, the R Key: equal gaps above, between and below them. The pointer and full ink mark the choice in use, the
 * rest are pale, and the words stay put when the choice changes. A tap target reaches halfway to its neighbours.
 */
final class SettingsPages {
    private SettingsPages() {}

    /** The ink of a choice not in use. */
    static final float PALE = 0.68f;
    /** The room's top, under the title's ink, and its bottom: above the Time line, or on the paper outside a run. */
    static final float TOP = 232, PAUSED_BOTTOM = 946, BETWEEN_BOTTOM = 1012;
    /** The R Key (T173): its zoom, the room its shadow takes under it, and the gap to its words. */
    static final int KEY_Z = 8;
    static final float KEY_SHADOW = 3 * KEY_Z, KEY_GAP = 28, KEY_WORDS_DY = 6;
    /** Background's values, in the order of its words. */
    private static final String[] MODES = {Backdrops.DYNAMIC, Backdrops.DIRT, Backdrops.PALE};

    /** The page outside a run. */
    static void between(Hud h) {
        page(h, false, false);
    }

    /** The run's tab, while the game is paused: the Stats page when it was opened, else Settings. */
    static void paused(Hud h, Json.J state) {
        h.ui().restart.area = null;
        if (h.ui().statsPage) StatsPage.draw(h);
        else page(h, true, RestartKey.offered(state));
    }

    private static void page(Hud h, boolean paused, boolean key) {
        Ui ui = h.ui();
        Painter p = h.p();
        Menu m = new Menu(h);
        m.cover("sncdrlb");
        m.header("Settings", "sc_star", "sc_moon", paused ? 68 : 90, 206);

        int z = key ? Menu.Z : Menu.Z + 1;   // the names, and On and Off; Background's choices stay 4x
        float inner = key ? 16 : 20;
        float hudName = size(p, "mw_hud", 3, z), onH = size(p, "mw_on", 3, z);
        float bgName = size(p, "mw_bg", 3, z), choiceH = size(p, "mw_dyn", 3, Menu.Z);
        float statsH = size(p, "mw_stats", 3, z), keyH = key ? size(p, "mw_rkey", 3, KEY_Z) + KEY_SHADOW : 0;
        float[] tall = {hudName + inner + onH, bgName + inner + choiceH, statsH, keyH};
        int n = key ? 4 : 3;
        float sum = 0;
        for (int i = 0; i < n; i++) sum += tall[i];
        float gap = ((paused ? PAUSED_BOTTOM : BETWEEN_BOTTOM) - TOP - sum) / (n + 1);

        float y = TOP + gap;
        name(p, "mw_hud", y, z);
        row(h, new String[]{"mw_on", "mw_off"}, ui.hideHud ? 1 : 0, y + hudName + inner, z, key ? 96 : 120, 0,
                y - gap / 2, tall[0] + gap, i -> ui.hideHud = i == 1);
        y += tall[0] + gap;
        name(p, "mw_bg", y, z);
        row(h, new String[]{"mw_dyn", "mw_dirt", "mw_pale"}, inUse(ui), y + bgName + inner, Menu.Z, 90, 22,
                y - gap / 2, tall[1] + gap, i -> ui.bgMode = MODES[i]);
        y += tall[1] + gap;
        name(p, "mw_stats", y, z);
        ui.hit(Menu.LEFT, y - gap / 2, Menu.RIGHT - Menu.LEFT, statsH + gap, () -> {
            if (paused) ui.statsPage = true; else Pages.open(ui, "stats");
        });
        y += statsH + gap;
        if (key) key(h, m, y, keyH);
    }

    /** The key over its shadow with "hold to restart" beside it, the pair centred. */
    private static void key(Hud h, Menu m, float top, float tall) {
        Ui ui = h.ui();
        Painter p = h.p();
        float w = size(p, "mw_rkey", 2, KEY_Z), words = m.width("mw_hold");
        float x = Math.round(Menu.CX - (w + KEY_GAP + words) / 2f), y = Math.round(top);
        p.sprite("mw_rkeys", x + KEY_Z, y + KEY_SHADOW, KEY_Z, 1f);
        p.sprite("mw_rkey", x, y + ui.restart.depth(h.now()) * KEY_Z, KEY_Z, 1f);
        float mid = top + (tall - KEY_SHADOW) / 2f + KEY_WORDS_DY;
        p.sprite("mw_hold", x + w + KEY_GAP, Math.round(mid - size(p, "mw_hold", 3, Menu.Z) / 2f), Menu.Z, 1f);
        // the key, its shadow and its words
        ui.restart.area = new float[]{x, y, w + KEY_GAP + words, tall};
        if (ui.restart.moving(h.now())) ui.wake(h.now() + 16);
    }

    private static int inUse(Ui ui) {
        String mode = Backdrops.mode(ui);
        for (int i = 0; i < MODES.length; i++) if (MODES[i].equals(mode)) return i;
        return 0;
    }

    /** A region's width (side 2) or height (3) at zoom z, or 0 when the bundle hasn't got it. */
    private static float size(Painter p, String region, int side, int z) {
        int[] b = p.regionBounds(region);
        return b == null ? 0 : b[side] * z;
    }

    private static void name(Painter p, String region, float y, int z) {
        p.sprite(region, Math.round(Menu.CX - size(p, region, 2, z) / 2f), Math.round(y), z, 1f);
    }

    private interface Choice { void set(int i); }

    /** Choices in a line from y down, the words gap apart, shift right of centre; their taps take the block's top and height. */
    private static void row(Hud h, String[] words, int on, float y, int z, float gap, float shift, float hitTop, float hitH, Choice set) {
        Ui ui = h.ui();
        Painter p = h.p();
        float sum = 0;
        for (String w : words) sum += size(p, w, 2, z);
        float x = Math.round(Menu.CX + shift - (sum + gap * (words.length - 1)) / 2f), tall = size(p, words[0], 3, z);
        float from = Menu.LEFT;
        for (int i = 0; i < words.length; i++) {
            if (i == on) p.sprite("mw_cur", x - Menu.POINT_CHOICE * z / Menu.Z, Math.round(y + (tall - size(p, "mw_cur", 3, z)) / 2f), z, 1f);
            p.sprite(words[i], x, Math.round(y), z, i == on ? 1f : PALE);
            float w = size(p, words[i], 2, z);
            float to = i == words.length - 1 ? Menu.RIGHT : x + w + gap / 2f;
            final int choice = i;
            ui.hit(from, hitTop, to - from, hitH, () -> set.set(choice));
            from = to;
            x += w + gap;
        }
    }
}
