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

    /** The run's tab, while the game is paused; key: the R Key is below (T173), so the rows move up. */
    static void paused(Hud h) {
        page(h, true, h.ui().restartKey);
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
