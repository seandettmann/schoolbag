package io.github.seandettmann.schoolbag.core;

import java.util.List;

/** The Room tab: the items on the pedestals in this room, numbered the same way everywhere. */
final class TabRoom {
    private TabRoom() {}

    // how far under a row's top the "Take one" line runs: under the items' numbers
    static final float GROUP_LINE = 134;
    // T60: the title's place (right of the active item's corner) and where the rows start, on the 3DS parchment
    static final float TITLE_X = 360, TITLE_Y = 272, ROW_TOP = Hud.GRID_TOP;

    // the Room tab's own pencil sketches (see Hud.sketches): {region, x, y, zoom, tilt};
    // the angel and the poop join them when there are items in the room
    private static final Object[][] SKETCHES = {
            {"wm_mushroom", 800, 40, 2, 6}, {"doodle_001", 650, 170, 1, -4}, {"wm_face", 130, 250, 2, -10},
            {"doodle_039", 110, 440, 1, 5}, {"doodle_030", 760, 410, 1, 10},
            // scribbles: a drip off the top edge, scratches, and on the strip
            {"sc_drip1", 470, 28, 3, 0}, {"sc_s12", 880, 200, 3, 0}, {"sc_star", 36, 506, 3, 0}, {"sc_crack", 600, 470, 3, 0},
            {"sc_blot", 36, 642, 3, 0}, {"sc_s7", 500, 812, 3, 0}, {"sc_s6", 866, 790, 3, 0}};
    private static final Object[][] WITH_ITEMS = {
            {"doodle_033", 380, 320, 2, -3}, {"wm_poop", 90, 340, 2, 4}};

    static void draw(Hud h, Json.J s, Json.J player) {
        Painter p = h.p();
        Ui ui = h.ui();
        Words w = h.words();
        Hud.sheet(p);
        Json.J room = s.get("room");
        h.sketches(SKETCHES, TabMap.dead(s), () -> Hud.sheet(p));
        if (TabMap.dead(s)) {
            // the run is over: the death picture, and the strip left blank
            TabMap.ghost(h, player);
            return;
        }
        int type = room.get("type").integer();
        String typeName = name(type);
        if (typeName == null) {
            h.text(Face.TITLE, 60, 64, "In the Room", TITLE_X, TITLE_Y, Style.INK_1);
        } else {
            String icon = TabMap.icon(type);
            float x = TITLE_X + 12;
            if (icon != null) {
                p.sprite("i-" + icon, x - 18, TITLE_Y, 4, 1f);
                x += 64 - 18 - 14 + 18;
            }
            h.text(Face.TITLE, 60, 64, typeName, x, TITLE_Y, Style.INK_1);
        }
        List<Json.J> peds = room.get("pedestals").items();
        // a new room: select the first item
        int idx = room.get("index").integer(-1);
        if (idx != ui.roomIndexSeen) { ui.roomIndexSeen = idx; ui.roomSel = 0; ui.roomRow = 0; ui.roomDetail = false; }
        if (peds.isEmpty()) {
            int[] d = p.size("doodle_006");
            p.sprite("doodle_006", (Hud.PX0 + Hud.PX1) / 2f - (d == null ? 0 : d[0] * 3) / 2f, ROW_TOP, 3, 1f);
            h.centered(Face.SMALL, Hud.BODY, Hud.BODY, "Nothing to pick up in here.", Hud.PX0, ROW_TOP + 300, Hud.PX1 - Hud.PX0, Style.INK_1);
            return;
        }
        if (ui.roomSel >= peds.size()) ui.roomSel = 0;
        Json.J chosen = peds.get(ui.roomSel);
        // not in the save's collection yet (the mod says known: false): no name or description
        boolean hidden = chosen.get("blind").bool() || chosen.get("known").exists() && !chosen.get("known").bool();
        if (ui.roomDetail && !hidden) {
            h.itemDetail(peds.get(ui.roomSel).get("id").integer(), ROW_TOP + 8);
            Json.J sel = peds.get(ui.roomSel);
            if (!h.infoUp()) h.itemCard(sel.get("id").integer(), sel.get("name").str(), false, true,
                    "Tap here again for the room", () -> ui.roomDetail = !ui.roomDetail);
            return;
        }
        h.sketches(WITH_ITEMS, false, () -> Hud.sheet(p));
        // items that share an options group: a pencil line under them all (under their
        // numbers), "Take one" under it
        int g0 = -1, g1 = -1, group = 0;
        for (int i = 0; i < peds.size(); i++) {
            int g = peds.get(i).get("group").integer();
            if (g > 0 && (group == 0 || g == group)) { group = g; if (g0 < 0) g0 = i; g1 = i; }
        }
        // 6 across at 3x, three rows in view; past that the grid scrolls, as on the Items tab
        int rows = (peds.size() + Hud.GRID_COLS - 1) / Hud.GRID_COLS;
        int first = Math.min(ui.roomRow, Math.max(0, rows - Hud.GRID_ROWS));
        int from = first * Hud.GRID_COLS, to = Math.min(peds.size(), (first + Hud.GRID_ROWS) * Hud.GRID_COLS);
        int row0 = g0 / Hud.GRID_COLS;
        if (group > 0 && g1 > g0 && g1 / Hud.GRID_COLS == row0 && g0 >= from && g1 < to) {
            float lx = Hud.GRID_LEFT + (g0 % Hud.GRID_COLS) * Hud.GRID_STEP_X;
            float lw = (g1 - g0) * Hud.GRID_STEP_X + 96, ly = ROW_TOP + (row0 - first) * Hud.GRID_STEP_Y + GROUP_LINE;
            Hud.pencil(p, lx, ly, lw);
            // "Take one" under the line, unless another row of items is there
            if (rows == 1) h.centered(Face.SMALL, 48, 48, "Take one", lx, ly + 14, lw, Style.INK_1);
        }
        for (int i = from; i < to; i++) {
            Json.J ped = peds.get(i);
            int k = i - from;
            float x = Hud.GRID_LEFT + (k % Hud.GRID_COLS) * Hud.GRID_STEP_X, y = ROW_TOP + (k / Hud.GRID_COLS) * Hud.GRID_STEP_Y;
            boolean blindOne = ped.get("blind").bool();
            if (blindOne) p.sprite("c_question", x, y, 3, 1f);
            else h.itemCell("items", ped.get("id").integer(), x, y, 3, 1f);
            // the selected one: a pencil line under it, as under the pocket item in use
            if (i == ui.roomSel) h.underItem("items", ped.get("id").integer(), blindOne, x, y);
            h.text(Face.SMALL, 48, 50, String.valueOf(i + 1), x + 4, y + 94, Style.INK_1);
            final int index = i;
            ui.hit(Hud.MX + x - 12, Hud.MY + y - 5, 120, 127, () -> { ui.roomSel = index; ui.roomDetail = false; });
        }
        h.gridScroll(rows, first);
        Json.J sel = peds.get(ui.roomSel);
        boolean blind = sel.get("blind").bool();
        boolean unknown = !blind && sel.get("known").exists() && !sel.get("known").bool();
        if (!h.infoUp()) h.itemCard(sel.get("id").integer(), sel.get("name").str(), blind, unknown, ui.roomDetail,
                "Tap here again for the room", () -> ui.roomDetail = !ui.roomDetail);
    }

    /** The room's name, where it has a type worth naming. */
    static String name(int type) {
        switch (type) {
            case 2: return "Shop";
            case 4: return "Treasure Room";
            case 5: return "Boss Room";
            case 7: return "Secret Room";
            case 8: return "Super Secret Room";
            case 9: return "Arcade";
            case 10: return "Curse Room";
            case 11: return "Challenge Room";
            case 12: return "Library";
            case 13: return "Sacrifice Room";
            case 14: return "Devil Room";
            case 15: return "Angel Room";
            case 16: return "Crawl Space";
            case 17: return "Boss Challenge";
            case 18: return "Bedroom";
            case 19: return "Bedroom";
            case 20: return "Vault";
            case 21: return "Dice Room";
            case 22: return "Black Market";
            case 24: return "Planetarium";
            case 29: return "Ultra Secret Room";
            default: return null;
        }
    }
}
