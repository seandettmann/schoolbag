package io.github.seandettmann.schoolbag.core;

/**
 * T217: which stats the left column shows, a sub-page of Settings in a run and outside one: the nine in a grid, each on
 * (solid) or off (faded), at most five on. A tap flips one; a tap on an off stat at five does nothing.
 */
final class StatsPage {
    private StatsPage() {}

    static final String[] NAMES = {"Speed", "Tears", "Damage", "Range", "Shot speed", "Luck", "Devil", "Angel", "Planetarium"};
    static final float COL_STEP = 240, TOP = 296, ROW_STEP = 184, NAME_DY = 102, HIT_UP = 20, FOOT_Y = 862;
    static final int ICON_Z = 6;
    static final float OFF_ALPHA = 0.22f;

    static void draw(Hud h) {
        Painter p = h.p();
        Ui ui = h.ui();
        Menu m = new Menu(h);
        m.cover("sncdrlb");
        m.header("Stats", "sc_star", "sc_moon", 68, 206);
        for (int i = 0; i < NAMES.length; i++) {
            String icon = Chances.STATS[i][0];
            final String key = Chances.STATS[i][1];
            boolean on = ui.statOn(key);
            float cx = Menu.CX + (i % 3 - 1) * COL_STEP, y = TOP + (i / 3) * ROW_STEP;
            if (p.size(icon) != null) p.sprite(icon, cx - 8 * ICON_Z, y, ICON_Z, on ? 1f : OFF_ALPHA);
            m.sentence(NAMES[i], cx, y + NAME_DY, Menu.BIG, on ? Style.INK_1 : Style.INK_3, Menu.MIDDLE);
            ui.hit(cx - COL_STEP / 2, y - HIT_UP, COL_STEP, ROW_STEP, () -> {
                if (!ui.toggleStat(key)) ui.quiet = true;
            });
        }
        int n = ui.statCount();
        String foot = n + " of " + Ui.MOST_STATS + " on." + (n == Ui.MOST_STATS ? " Turn one off to add another." : "");
        m.sentence(foot, Menu.CX, FOOT_Y, Menu.SMALL, Style.INK_1, Menu.MIDDLE);
    }
}
