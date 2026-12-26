package io.github.seandettmann.schoolbag.core;

/**
 * Settings, between runs and as the paused run's tab (T172; the stills are settings_*.png in the art repo,
 * tools/mockups/3dsplus/menus-final-2026-12-25). Positions are in the screen's 1240 x 1080 points. Drawn with
 * Menu. Every choice is in sight: the pointer and full ink mark the one in use, the rest are pale, and the words
 * stay put when the choice changes. A choice's tap target reaches halfway to its neighbours. With the R Key below
 * them the two settings sit side by side; without it (T179) they are bigger, with Background's choices stacked.
 */
final class SettingsPages {
    private SettingsPages() {}

    /** The ink of a choice not in use. */
    static final float PALE = 0.68f;
    /** Beside the R Key: a choice's tap target's height, centred on its middle. */
    static final float HIT_H = 140;
    /** Stacked: the words' zoom, and the middle of the block between runs and in the paused tab (clear of the time). */
    static final int BIG_Z = 5;
    static final float BETWEEN_MID = 630, PAUSED_MID = 594;
    /** Stacked: the space under a name, between the two settings, between stacked choices and between On and Off. */
    private static final float NAME_GAP = 6 * BIG_Z, GROUP_GAP = 16 * BIG_Z, CHOICE_GAP = 6 * BIG_Z, ON_OFF_GAP = 24 * BIG_Z;
    /** Stacked: the lowest choice's tap target is at least this high. */
    private static final float LAST_H = 100;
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
        Menu m = new Menu(h);
        m.cover("sncdrlb");
        m.header("Settings", "sc_star", "sc_moon", paused ? 68 : 90, 206);
        if (key) sideBySide(h, m); else stacked(h, paused ? PAUSED_MID : BETWEEN_MID);
    }

    private static int inUse(Ui ui) {
        String mode = Backdrops.mode(ui);
        for (int i = 0; i < MODES.length; i++) if (MODES[i].equals(mode)) return i;
        return 0;
    }

    /** Above the R Key: each setting's choices in a line under its name. */
    private static void sideBySide(Hud h, Menu m) {
        Ui ui = h.ui();
        row(h, m, "mw_hud", new String[]{"mw_on", "mw_off"}, ui.hideHud ? 1 : 0, 96, 0, 346, 406, i -> ui.hideHud = i == 1);
        row(h, m, "mw_bg", new String[]{"mw_dyn", "mw_dirt", "mw_pale"}, inUse(ui), 90, 22, 560, 612, i -> ui.bgMode = MODES[i]);
    }

    /** T179: the block centred on middle: Game HUD over On and Off, then Background over its three choices. */
    private static void stacked(Hud h, float middle) {
        Ui ui = h.ui();
        Painter p = h.p();
        String[] choices = {"mw_dyn", "mw_dirt", "mw_pale"};
        float nameH = tall(p, "mw_hud"), rowH = tall(p, "mw_on"), bgH = tall(p, "mw_bg");
        float total = nameH + NAME_GAP + rowH + GROUP_GAP + bgH + NAME_GAP + 2 * CHOICE_GAP;
        for (String c : choices) total += tall(p, c);

        float y = Math.round(middle - total / 2f);
        big(p, "mw_hud", centred(p, "mw_hud"), y, 1f);
        y += nameH + NAME_GAP;

        float on = wide(p, "mw_on"), x = Math.round(Menu.CX - (on + ON_OFF_GAP + wide(p, "mw_off")) / 2f);
        float off = x + on + ON_OFF_GAP, split = x + on + ON_OFF_GAP / 2f;
        int hud = ui.hideHud ? 1 : 0;
        pointer(p, hud == 0 ? x : off, y + rowH / 2f);
        big(p, "mw_on", x, y, hud == 0 ? 1f : PALE);
        big(p, "mw_off", off, y, hud == 1 ? 1f : PALE);
        float top = y - NAME_GAP / 2f, height = rowH + (NAME_GAP + GROUP_GAP) / 2f;
        ui.hit(Menu.LEFT, top, split - Menu.LEFT, height, () -> ui.hideHud = false);
        ui.hit(split, top, Menu.RIGHT - split, height, () -> ui.hideHud = true);
        y += rowH + GROUP_GAP;

        big(p, "mw_bg", centred(p, "mw_bg"), y, 1f);
        y += bgH + NAME_GAP;
        for (int i = 0; i < choices.length; i++) {
            float ht = tall(p, choices[i]), left = centred(p, choices[i]);
            if (i == inUse(ui)) pointer(p, left, y + ht / 2f);
            big(p, choices[i], left, y, i == inUse(ui) ? 1f : PALE);
            float from = y - (i == 0 ? NAME_GAP : CHOICE_GAP) / 2f, to = y + ht + CHOICE_GAP / 2f;
            if (i == choices.length - 1) to = Math.max(to, from + LAST_H);
            final int choice = i;
            ui.hit(Menu.LEFT, from, Menu.RIGHT - Menu.LEFT, to - from, () -> ui.bgMode = MODES[choice]);
            y += ht + CHOICE_GAP;
        }
    }

    private static float wide(Painter p, String region) {
        int[] b = p.regionBounds(region);
        return b == null ? 0 : b[2] * BIG_Z;
    }

    private static float tall(Painter p, String region) {
        int[] b = p.regionBounds(region);
        return b == null ? 0 : b[3] * BIG_Z;
    }

    private static float centred(Painter p, String region) {
        return Math.round(Menu.CX - wide(p, region) / 2f);
    }

    private static void big(Painter p, String region, float x, float y, float alpha) {
        p.sprite(region, x, y, BIG_Z, alpha);
    }

    /** The pointer left of a choice starting at x, on its middle my. */
    private static void pointer(Painter p, float x, float my) {
        p.sprite("mw_cur", x - Menu.POINT_CHOICE * BIG_Z / Menu.Z, Math.round(my - tall(p, "mw_cur") / 2f), BIG_Z, 1f);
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
