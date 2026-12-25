package io.github.seandettmann.schoolbag.core;

/**
 * Help and its three pages, Set up, Controls and Problems (T169; the stills are help*.png in the art repo,
 * tools/mockups/3dsplus/menus-final-2026-12-25). Positions are in the screen's 1240 x 1080 points. Drawn with
 * Menu; a link's whole row is its tap target. Pages routes to these and steps up from them.
 */
final class HelpPages {
    private HelpPages() {}

    /** Help's links, top to bottom: the pages, their names, their lines, and the first name's top and the pitch. */
    static final String[] LINKS = {"setup", "controls", "problems"};
    static final int LINK_TOP = 312, LINK_STEP = 220;
    /** A link row's box, from the name's top (Help) less this, and its height. */
    static final int ROW_ABOVE = 20, ROW_H = 180;
    /** A problem that is a link: its row's height from the name's top. */
    static final int FIX_H = 140;

    /** The header: every doodle on the paper painted out, the title, and Help's coin and face out from its ends. */
    private static Menu top(Hud h, String title) {
        Menu m = new Menu(h);
        m.cover("sncdrlb");
        float gap = Math.min(90, Menu.HEAD_CX - m.titleWidth(title) / 2f - 272);
        m.header(title, "sc_coin", "sc_xface", gap, 212);
        return m;
    }

    private static boolean allDone(Ui ui) {
        for (boolean d : Pages.stepsDone(ui)) if (!d) return false;
        return true;
    }

    /** A tick and "Done", or a red cross and "Not yet": the mark at x, markY and the word 60 or 58 on. */
    private static void state(Menu m, boolean done, float x, float markY, float wordX, float wordY) {
        if (done) m.tick(x, markY, Style.PLUS); else m.cross(x, markY, Style.BAD_RED);
        m.sentence(done ? "Done" : "Not yet", wordX, wordY, Menu.BIG, done ? Style.PLUS : Style.BAD_RED, Menu.FROM);
    }

    static void help(Hud h) {
        Ui ui = h.ui();
        Menu m = top(h, "Help");
        String[] names = {"mw_setup", "mw_controls", "mw_problems"};
        String[] lines = {null, "What the taps and buttons do", "Fixes, and performance"};
        for (int i = 0; i < LINKS.length; i++) {
            float y = LINK_TOP + i * LINK_STEP, x = Menu.CX - m.width(names[i]) / 2f;
            m.stand(names[i], x, Math.round(y + 60), 1f);
            m.pointer(x, y + 32, Menu.POINT_NAME);
            if (i == 0) {
                boolean done = allDone(ui);
                float sx = Menu.CX - (m.sentenceWidth(done ? "Done" : "Not yet", Menu.BIG) + 58) / 2f;
                state(m, done, sx, y + 90, sx + 58, y + 80);
            } else {
                m.sentence(lines[i], Menu.CX, y + 80, Menu.BIG, Style.INK_2, Menu.MIDDLE);
            }
            final String page = LINKS[i];
            ui.hit(Menu.LEFT, y - ROW_ABOVE, Menu.RIGHT - Menu.LEFT, ROW_H, () -> link(ui, page));
        }
    }

    static void setup(Hud h) {
        Menu m = top(h, "Set up");
        boolean[] done = Pages.stepsDone(h.ui());
        float x = 340;
        number(h, "1", 292);
        m.paragraph("Subscribe to Schoolbag on the Steam Workshop.", x, 306, 640, Menu.BIG, Menu.BIG_LEAD, Style.INK_1, Menu.FROM);
        state(m, done[0], x, 434, x + 60, 424);
        number(h, "2", 510);
        m.paragraph("In GameNative, add this to Isaac’s Exec Arguments:", x, 524, 640, Menu.BIG, Menu.BIG_LEAD, Style.INK_1, Menu.FROM);
        m.chip("--luadebug", x, 650, Menu.BIG);
        state(m, done[1], x + 330, 668, x + 390, 658);
        number(h, "3", 754);
        m.paragraph("In Cocoon, make Schoolbag Isaac’s companion app.", x, 768, 640, Menu.BIG, Menu.BIG_LEAD, Style.INK_1, Menu.FROM);
        state(m, done[2], x, 896, x + 60, 886);
    }

    /** A step's number, in the title face at 100. */
    private static void number(Hud h, String n, float y) {
        TabItems.spaced(h, Face.TITLE, 100, 100 / 32f, 100, n, 258, y, Style.INK_1);
    }

    static void controls(Hud h) {
        Menu m = top(h, "Controls");
        String[] names = {"mw_tap", "mw_select", "mw_pause", "mw_twof", "mw_redc"};
        String[] lines = {"Read an item or an icon", "See the whole floor", "Shows the Settings icon", "Undo, while you’re drawing", "Something’s left in that room"};
        for (int i = 0; i < names.length; i++) {
            float y = 286 + i * 139, cx = 300, cy = y + 60;
            switch (i) {
                case 0: item(h.p(), 467, cx, cy, 5); break;
                case 1: m.picture("mw_btn_select", cx, cy, 9); break;
                case 2: m.picture(Hud.GK_REGION, cx, cy, Menu.Z); break;
                case 3: item(h.p(), 467, cx - 32, cy, 4); item(h.p(), 467, cx + 32, cy, 4); break;
                default: m.mapTile("i-treasureroom", cx, cy, true);
            }
            m.stand(names[i], 388, Math.round(y + 58), 1f);
            m.sentence(lines[i], 388, y + 70, Menu.BIG, Style.INK_2, Menu.FROM);
        }
    }

    /** A collectible's picture centred on cx, cy, at zoom z. */
    private static void item(Painter p, int id, float cx, float cy, float z) {
        int[] b = p.pictureBounds("items", id);
        if (b == null) return;
        p.picture("items", id, Math.round(cx - b[2] * z / 2f), Math.round(cy - b[3] * z / 2f), z, 1f, true);
    }

    static void problems(Hud h) {
        Menu m = top(h, "Problems");
        float y = 272;
        y = fixLink(h, m, "mw_offline", y, "Check Set up", "setup");
        y = fix(m, "mw_stuck", y, "Tap the top screen once.");
        y = fix(m, "mw_oldmod", y, "In Manage Workshop, untick Schoolbag, save, tick it, save.");
        fixLink(h, m, "mw_lag", y, "Check Performance", "perf");
    }

    /** A problem's name, centred; returns the y its fix starts at. */
    private static float problem(Menu m, String name, float y) {
        m.stand(name, Menu.CX - m.width(name) / 2f, Math.round(y + 60), 1f);
        return y + 72;
    }

    /** A problem and what to do about it; returns the next problem's y. */
    private static float fix(Menu m, String name, float y, String s) {
        return m.paragraph(s, Menu.CX - 370, problem(m, name, y), 740, Menu.BIG, Menu.BIG_LEAD, Style.INK_2, Menu.MIDDLE) + 24;
    }

    /** A problem whose fix is another page: the pointer, a sentence, and the whole row to tap. */
    private static float fixLink(Hud h, Menu m, String name, float y, String s, String page) {
        Ui ui = h.ui();
        float top = y;
        y = problem(m, name, y);
        float x = Menu.CX - (m.sentenceWidth(s, Menu.BIG) + Menu.POINT_SENTENCE) / 2f;
        m.pointer(x + Menu.POINT_SENTENCE, y + 32, Menu.POINT_SENTENCE);
        m.sentence(s, x + Menu.POINT_SENTENCE, y, Menu.BIG, Style.INK_1, Menu.FROM);
        ui.hit(Menu.LEFT, top, Menu.RIGHT - Menu.LEFT, FIX_H, () -> link(ui, page));
        return y + Menu.BIG_LEAD + 46;
    }

    /** A link's tap: Set up remembers the page it was opened from, to step back up to it. */
    private static void link(Ui ui, String page) {
        if ("setup".equals(page)) ui.setupFrom = ui.settings;
        Pages.open(ui, page);
    }
}
