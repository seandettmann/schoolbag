package io.github.seandettmann.schoolbag.core;

/**
 * Settings, between runs and as the paused run's tab (T172; the stills are settings_*.png in the art repo,
 * tools/mockups/3dsplus/menus-final-2026-12-25). Positions are in the screen's 1240 x 1080 points. Drawn with
 * Menu. Every choice is in sight: the pointer and full ink mark the one in use, the rest are pale, and the words
 * stay put when the choice changes. A choice's tap target reaches halfway to its neighbours.
 */
final class SettingsPages {
    private SettingsPages() {}

    /** The ink of a choice not in use. */
    static final float PALE = 0.68f;
    /** A choice's tap target's height, centred on its middle. */
    static final float HIT_H = 140;
    /** Background's values, in the order of its words. */
    private static final String[] MODES = {Backdrops.DYNAMIC, Backdrops.DIRT, Backdrops.PALE};

    /** The page outside a run. */
    static void between(Hud h) {
        page(h, false, false);
    }

    /** The R Key (T173): its zoom, top, the gap to its words and their middle. */
    static final int KEY_Z = 8;
    static final float KEY_TOP = 726, KEY_GAP = 28, KEY_MID = 812, RULE_Y = 686;

    /** The run's tab, while the game is paused; with a mod that can restart, the R Key is below and the rows move up. */
    static void paused(Hud h, Json.J state) {
        boolean key = RestartKey.offered(state);
        h.ui().restart.area = null;
        page(h, true, key);
        if (key) key(h);
    }

    /** A rule, then the key over its shadow with "hold to restart" beside it, the pair centred. */
    private static void key(Hud h) {
        Ui ui = h.ui();
        Painter p = h.p();
        Menu m = new Menu(h);
        Hud.pencil(p, Menu.LEFT, RULE_Y, Menu.RIGHT - Menu.LEFT, 0, Style.INK_3);
        int[] b = p.regionBounds("mw_rkey");
        float w = b == null ? 0 : b[2] * KEY_Z, ht = b == null ? 0 : b[3] * KEY_Z;
        float words = m.width("mw_hold"), x = Menu.CX - (w + KEY_GAP + words) / 2f;
        p.sprite("mw_rkeys", x + KEY_Z, KEY_TOP + 3 * KEY_Z, KEY_Z, 1f);
        p.sprite("mw_rkey", x, KEY_TOP + ui.restart.depth(h.now()) * KEY_Z, KEY_Z, 1f);
        m.middle("mw_hold", x + w + KEY_GAP, KEY_MID, 1f);
        // the key, its shadow and its words
        ui.restart.area = new float[]{x, KEY_TOP, w + KEY_GAP + words, ht + 3 * KEY_Z};
        if (ui.restart.moving(h.now())) ui.wake(h.now() + 16);
    }

    private static void page(Hud h, boolean paused, boolean key) {
        Ui ui = h.ui();
        Menu m = new Menu(h);
        m.cover(key ? "sdnrclb" : "sdnrc");
        m.header("Settings", "sc_star", "sc_moon", paused ? 68 : 90, 206);
        row(h, m, "mw_hud", new String[]{"mw_on", "mw_off"}, ui.hideHud ? 1 : 0, 96, 0, key ? 346 : 392, key ? 406 : 460,
                i -> ui.hideHud = i == 1);
        String mode = Backdrops.mode(ui);
        int on = 0;
        for (int i = 0; i < MODES.length; i++) if (MODES[i].equals(mode)) on = i;
        row(h, m, "mw_bg", new String[]{"mw_dyn", "mw_dirt", "mw_pale"}, on, 90, 22, key ? 560 : 614, key ? 612 : 668,
                i -> ui.bgMode = MODES[i]);
    }

    private interface Choice { void set(int i); }

    /** A setting's name standing on base, and its choices' middles on mid, the words gap apart, shift right of centre. */
    private static void row(Hud h, Menu m, String name, String[] words, int on, float gap, float shift, float base, float mid, Choice set) {
        Ui ui = h.ui();
        float sum = 0;
        for (String w : words) sum += m.width(w);
        m.stand(name, Menu.CX - m.width(name) / 2f, base, 1f);
        float x = Menu.CX + shift - (sum + gap * (words.length - 1)) / 2f;
        float from = Menu.LEFT;
        for (int i = 0; i < words.length; i++) {
            if (i == on) m.pointer(x, mid, Menu.POINT_CHOICE);
            float w = m.middle(words[i], x, mid, i == on ? 1f : PALE);
            float to = i == words.length - 1 ? Menu.RIGHT : x + w + gap / 2f;
            final int choice = i;
            ui.hit(from, mid - HIT_H / 2f, to - from, HIT_H, () -> set.set(choice));
            from = to;
            x += w + gap;
        }
    }
}
