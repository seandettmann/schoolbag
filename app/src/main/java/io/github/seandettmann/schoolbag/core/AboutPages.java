package io.github.seandettmann.schoolbag.core;

/**
 * About and its Credits (T170; the stills are about*.png in the art repo,
 * tools/mockups/3dsplus/menus-final-2026-12-25). Positions are in the screen's 1240 x 1080 points. Drawn with
 * Menu; a link's whole row is its tap target. Pages routes to these and steps up from them.
 */
final class AboutPages {
    private AboutPages() {}

    /** The link to Credits: its middle, and its row's height. */
    static final float LINK_MID = 884, LINK_H = 100;

    /** The header: every doodle on the paper painted out, the title, and About's two faces out from its ends. */
    private static Menu top(Hud h, String title) {
        Menu m = new Menu(h);
        m.cover("sncdrlb");
        m.header(title, "sc_smile", "sc_guy", 90, 206, 220);
        return m;
    }

    static void about(Hud h) {
        Ui ui = h.ui();
        Menu m = top(h, "About");
        HelpPages.item(h.p(), 534, Menu.CX, 366, 8);
        m.stand("mw_bag", Menu.CX - m.width("mw_bag") / 2f, 546, 1f);
        String version = "App " + ui.appVersion + " · Mod " + (ui.modVersion.isEmpty() ? "?" : ui.modVersion);
        m.sentence(version, Menu.CX, 562, Menu.BIG, Style.INK_2, Menu.MIDDLE);
        boolean connected = !ui.transport.isEmpty();
        String s = connected ? "Connected to the mod" : "Not connected to the mod";
        float x = Menu.CX - (m.sentenceWidth(s, Menu.BIG) + 58) / 2f;
        if (connected) m.tick(x, 644, Style.PLUS); else m.cross(x, 644, Style.BAD_RED);
        m.sentence(s, x + 58, 634, Menu.BIG, connected ? Style.PLUS : Style.BAD_RED, Menu.FROM);
        Hud.pencil(h.p(), Menu.LEFT, 730, Menu.RIGHT - Menu.LEFT, 0, Style.INK_3);
        m.sentence("Unofficial and fan-made. GPL-3.0.", Menu.CX, 758, Menu.BIG, Style.INK_2, Menu.MIDDLE);
        float lx = Menu.CX - (m.width("mw_credits") + Menu.POINT_NAME) / 2f + Menu.POINT_NAME;
        m.pointer(lx, LINK_MID, Menu.POINT_NAME);
        m.middle("mw_credits", lx, LINK_MID, 1f);
        ui.hit(Menu.LEFT, LINK_MID - LINK_H / 2f, Menu.RIGHT - Menu.LEFT, LINK_H, () -> Pages.open(ui, "credits"));
    }

    /** Each credit's picture (an item's id, or 0 for a boss room's tile), name and words. */
    private static final int[] PICTURES = {105, 381, 0, 95};
    private static final String[] NAMES = {"mw_thegame", "mw_inspired", "mw_bossbars", "mw_ai"};
    private static final String[] WORDS = {
            "Art and words © Edmund McMillen and Nicalis",
            "isaac-hud and Eden Duo",
            "Enhanced Boss Bars by wofsauge (MIT), sprites by Blind and Ferry",   // a licence credit: never shorten it
            "Claude by Anthropic"};

    static void credits(Hud h) {
        Menu m = top(h, "Credits");
        float y = 266;
        for (int i = 0; i < NAMES.length; i++) {
            m.stand(NAMES[i], 396, Math.round(y + 58), 1f);
            float end = m.paragraph(WORDS[i], 396, y + 66, 580, Menu.BIG, 54, Style.INK_2, Menu.FROM);
            float cy = y + Math.min((end - y) / 2f, 88);
            if (PICTURES[i] > 0) HelpPages.item(h.p(), PICTURES[i], 312, cy, 5);
            else m.mapTile("i-boss", 312, cy, false);
            y = end + 24;
        }
    }
}
