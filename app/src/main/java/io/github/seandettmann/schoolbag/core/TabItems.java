package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The Items tab ("My Stuff!"): every item in pickup order, and a card for the one selected. */
final class TabItems {
    private TabItems() {}

    static final class Cell {
        final int id;
        final String name;
        int count = 1;
        Cell(int id, String name) { this.id = id; this.name = name; }
    }

    /** One cell per item, in order of first pickup; repeats count up instead. */
    static List<Cell> cells(Json.J player) {
        Map<Integer, Cell> byId = new LinkedHashMap<>();
        for (Json.J it : player.get("items").items()) {
            int id = it.get("id").integer();
            Cell c = byId.get(id);
            if (c != null) c.count++;
            else byId.put(id, new Cell(id, it.get("name").str()));
        }
        return new ArrayList<>(byId.values());
    }

    // how far "My Stuff!" sits below where the game's page has it (game pixels), and
    // where the grid starts under it
    static final float HEADING_X = 360, HEADING_Y = 290;   // T60: right of the active item's corner (x < 345, y < 305)
    static final float GRID_TOP = Hud.GRID_TOP;
    // the Items tab's own pencil sketches (see Hud.sketches): {region, x, y, zoom, tilt};
    // the last is on the strip
    private static final Object[][] SKETCHES = {
            {"wm_hanger", 760, 34, 2, -8}, {"doodle_022", 250, 180, 1, 6}, {"doodle_009", 690, 196, 1, -12},
            {"wm_isaac", 440, 290, 1, -6}, {"wm_knife", 120, 300, 2, 18}, {"doodle_028", 180, 450, 1, -5},
            {"doodle_017", 700, 420, 1, 7}, {"wm_bible", 790, 660 + 54, 2, -4},
            // scribbles: a drip off the top edge, scratches, and on the strip
            {"sc_drip3", 600, 28, 3, 0}, {"sc_s4", 30, 496, 3, 0}, {"sc_s9", 874, 360, 3, 0}, {"sc_star", 40, 40, 3, 0},
            {"sc_s3", 28, 640, 3, 0}, {"sc_blot", 862, 652, 3, 0}, {"sc_s10", 440, 790, 3, 0}};

    // ---- the single player's page (T69, layout B): 5 x 4 items, 3 x 4 beside the detail panel once one is tapped ----
    static final int ROWS = 4, WIDE_COLS = 5, NARROW_COLS = 3;
    static final float ZOOM = 4, STEP = 124, FRAME = 128;           // an item's picture at 4x is 128 square; cells 124 apart (tight)
    static final float TOP = 362;                                    // the first row's top; four rows end at 862
    static final float WIDE_CX = 595, NARROW_CX = 427.5f;            // the grid's middle: the content area's, then the left half's (x 205 to 650)
    static final float PANEL_DIVIDER_X = 650, PANEL_X = 670, PANEL_X1 = 940, BAR_X = 952, BAR_W = 8;
    static final float ARROW_UP_Y = 312, ARROW_DOWN_Y = 844;         // the 4x arrow's 128 x 64 frame; its ink is 80 x 28, 20 down in it (so 332 to 360, 864 to 892)
    static final float ARROW_DIM = 0.35f;
    static final float PANEL_TOP = 322, ICON_5X = 160, DESC_BOTTOM = Hud.PY1;
    static final int SCROLL_STEP = 108;                              // two lines of the description

    static int cols(boolean detail) { return detail ? NARROW_COLS : WIDE_COLS; }
    static int perPage(boolean detail) { return cols(detail) * ROWS; }
    static int pageCount(int n, boolean detail) { return Math.max(1, (n + perPage(detail) - 1) / perPage(detail)); }
    static int pageOf(int index, boolean detail) { return Math.max(0, index) / perPage(detail); }
    /** The page to draw: the chosen one (-1: the page the selected item is on), kept inside the pages there are. */
    static int shownPage(int chosen, int sel, int n, boolean detail) {
        int pages = pageCount(n, detail);
        return Math.max(0, Math.min(pages - 1, chosen < 0 ? pageOf(sel, detail) : chosen));
    }
    /** The English name beside a pool's icon (the game's string tables have no room names). */
    static String poolName(String region) {
        switch (region) {
            case "pool_treasure": return "Treasure Room";
            case "pool_shop": return "Shop";
            case "pool_boss": return "Boss Room";
            case "pool_devil": return "Devil Room";
            case "pool_angel": return "Angel Room";
            case "pool_secret": return "Secret Room";
            case "pool_library": return "Library";
            case "pool_curse": return "Curse Room";
            case "pool_planetarium": return "Planetarium";
            case "pool_ultraSecret": return "Ultra Secret";
            default: return region.startsWith("pool_") ? region.substring(5) : region;
        }
    }

    static void draw(Hud h, Json.J s, Json.J player) {
        Ui ui = h.ui();
        if (h.twins() != null) { ui.itemsPaged = false; drawTwins(h, s, h.twins()); return; }
        Painter p = h.p();
        // the page without its "My Stuff!", which goes back on a little lower, clear of the top edge
        Hud.sheet(p);
        p.spritePart("paper", 45, 15, 69, 13, HEADING_X, HEADING_Y, 3, 1f);
        List<Cell> cells = cells(player);
        // a new item: jump to it
        if (cells.size() != ui.itemCountSeen) {
            // (the first look at the page, itemCountSeen -1, keeps whatever was chosen: a new run resets it elsewhere)
            if (ui.itemCountSeen >= 0 && cells.size() > ui.itemCountSeen) { ui.sel = -1; ui.selKind = "run"; ui.itemsRow = -1; ui.itemsPage = -1; ui.detailScroll = 0; }
            ui.itemCountSeen = cells.size();
        }
        int selIndex = ui.sel < 0 || ui.sel >= cells.size() ? cells.size() - 1 : ui.sel;
        boolean dead = TabMap.dead(s);
        boolean detail = ui.detail && selIndex >= 0 && !dead;

        h.sketches(SKETCHES, dead, () -> Hud.sheet(p));

        if (dead) { ui.itemsPaged = false; TabMap.ghost(h, player); return; }

        int cols = cols(detail), per = perPage(detail), pages = pageCount(cells.size(), detail);
        int page = shownPage(ui.itemsPage, selIndex, cells.size(), detail);
        ui.itemsPaged = true;
        ui.itemsPages = pages;
        ui.itemsPageShown = page;
        float gridW = (cols - 1) * STEP + FRAME, left = Math.round((detail ? NARROW_CX : WIDE_CX) - gridW / 2f);
        for (int i = page * per; i < cells.size() && i < (page + 1) * per; i++) {
            int k = i - page * per;
            cell4(h, cells.get(i), i, i == selIndex, selIndex, detail, left + (k % cols) * STEP, TOP + (k / cols) * STEP);
        }
        // the game's pause-menu arrows over and under the grid, dimmed at either end
        float cx = left + gridW / 2f;
        boolean back = page > 0, more = page < pages - 1;
        p.sprite("arrow_up", cx - 64, ARROW_UP_Y, 4, back ? 1f : ARROW_DIM);
        p.sprite("arrow_down", cx - 64, ARROW_DOWN_Y, 4, more ? 1f : ARROW_DIM);
        if (back) ui.hit(Hud.MX + cx - 100, Hud.MY + ARROW_UP_Y, 200, TOP - ARROW_UP_Y, () -> ui.page(-1));
        if (more) ui.hit(Hud.MX + cx - 100, Hud.MY + TOP + 3 * STEP + FRAME, 200, 50, () -> ui.page(1));
        if (detail) {
            Hud.pencilDown(p, PANEL_DIVIDER_X, TOP - 6, 3 * STEP + FRAME + 12);
            panel(h, cells.get(selIndex));
        }
    }

    /** The detail panel (right of the divider): the item at 5x, its name, its pools and the whole description. */
    private static void panel(Hud h, Cell c) {
        Painter p = h.p();
        Ui ui = h.ui();
        Words w = h.words();
        float x = PANEL_X, width = PANEL_X1 - PANEL_X, y = PANEL_TOP;
        h.itemCell("items", c.id, x, y, 5, 1f);
        y += ICON_5X + 6;
        String name = w.text(c.name);
        float ns = p.width(Face.TITLE, 60, name) <= width ? 60 : 40;
        List<String> nameLines = p.width(Face.TITLE, ns, name) <= width ? java.util.Collections.singletonList(name) : h.wrap(Face.TITLE, 40, name, width);
        float lead = ns == 60 ? 64 : Hud.NAME_LEAD;
        for (String l : nameLines) { h.text(Face.TITLE, ns, lead, l, x, y, Style.INK_1); y += lead; }
        y += 6;
        for (String region : GameData.itemPools(p, c.id)) {
            int[] sz = p.size(region);
            p.sprite(region, x, y + (40 - sz[1] * 3) / 2f, 3, 1f);
            h.text(Face.SMALL, 32, 40, h.fit(Face.SMALL, 32, poolName(region), width - 48), x + 48, y, Style.INK_1);
            y += 40;
        }
        y += 10;
        // the description, scrolled by swipes over this half, with a bar at the edge when it is longer than the room
        List<String> lines = new ArrayList<>();
        for (Json.J l : w.lines(c.id)) lines.add(l.str());
        if (lines.isEmpty()) lines.add(w.quote("collectibles", c.id));
        List<String> rows = new ArrayList<>();
        List<Boolean> gap = new ArrayList<>();
        for (String line : lines) {
            List<String> wrapped = h.wrap(Face.SMALL, Hud.DETAIL, line, width);
            for (int i = 0; i < wrapped.size(); i++) { rows.add(wrapped.get(i)); gap.add(i == wrapped.size() - 1); }
        }
        float total = 0;
        for (Boolean g : gap) total += 54 + (g ? 10 : 0);
        total -= 10;
        float view = DESC_BOTTOM - y;
        int max = (int) Math.max(0, Math.ceil(total - view));
        ui.detailScrollMax = max;
        ui.detailScroll = Math.max(0, Math.min(max, ui.detailScroll));
        p.save();
        p.clip(x - 8, y - 4, width + 16, view + 4);
        float ty = y - ui.detailScroll;
        for (int i = 0; i < rows.size(); i++) {
            h.text(Face.SMALL, Hud.DETAIL, 54, rows.get(i), x, ty, Style.INK_1);
            ty += 54 + (gap.get(i) ? 10 : 0);
        }
        p.restore();
        if (max > 0) {
            Hud.pencilDown(p, BAR_X + BAR_W / 2f - 2, y, view);
            float thumb = Math.max(40, view * view / (total + 0));
            p.rect(BAR_X, y + (view - thumb) * ui.detailScroll / max, BAR_W, thumb, Style.INK_1);
        }
    }

    /** One cell of the 4x grid, cells 124 apart: the picture, a pencil line under the selected one, "x2" for repeats. */
    private static void cell4(Hud h, Cell c, int i, boolean selected, int selIndex, boolean detail, float x, float y) {
        Painter p = h.p();
        Ui ui = h.ui();
        h.itemCell("items", c.id, x, y, 4, 1f);
        if (selected) h.underItem("items", c.id, false, x, y, 4);
        if (c.count > 1) {
            float tx = x + 66, ty = y + 76, fs = 48;
            String t = "x" + c.count;
            float base = Face.SMALL.baseline(ty, fs, fs);
            float[][] offs = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {3, 3}, {-3, -3}, {3, -3}, {-3, 3}};
            for (float[] d : offs) p.text(Face.SMALL, fs, t, tx + d[0], base + d[1], Style.PAPER);
            p.text(Face.SMALL, fs, t, tx, base, Style.INK_1);
        }
        final int index = i;
        // a tap on a cell opens the panel on it (the grid reflows to 3 wide); on the open one, closes it (back to 5 wide)
        ui.hit(Hud.MX + x - 2, Hud.MY + y - 2, STEP, STEP, () -> {
            if (detail && index == selIndex) ui.detail = false;
            else { ui.sel = index; ui.detail = true; }
            ui.selKind = "run";
            ui.itemsPage = -1;
            ui.detailScroll = 0;
        });
    }

    // Jacob & Esau's My Stuff! (Sean, Nov 28): Jacob's items on the left, 4 across, Esau's on the
    // right, 3 across, each numbered from 1, a pencil line between, and each brother's head and name
    // on the heading's line over his side. The grids sit where the single grid does; the rows scroll
    // together.
    static final int JACOB_COLS = 3, ESAU_COLS = 3;   // 3 + 3 across the content area (T60: it is 730 wide)
    static final float ESAU_LEFT = 607, DIVIDER_X = 595, DIVIDER_TOP = 330, DIVIDER_BOTTOM = 700;

    private static void drawTwins(Hud h, Json.J s, Json.J[] tw) {
        Painter p = h.p();
        Ui ui = h.ui();
        Hud.sheet(p);
        p.spritePart("paper", 45, 15, 69, 13, HEADING_X, HEADING_Y, 3, 1f);
        List<Cell> jc = cells(tw[0]), ec = cells(tw[1]);
        // a new item: jump to it, on whichever brother's side it came
        boolean jNew = jc.size() > ui.itemCountSeen, eNew = ec.size() > ui.itemCountSeenEsau;
        if (jNew || eNew) { ui.selTwin = jNew ? 0 : 1; ui.sel = -1; ui.selKind = "run"; ui.itemsRow = -1; }
        ui.itemCountSeen = jc.size();
        ui.itemCountSeenEsau = ec.size();
        if ((ui.selTwin == 0 ? jc : ec).isEmpty()) ui.selTwin = jc.isEmpty() ? 1 : 0;
        List<Cell> sel = ui.selTwin == 0 ? jc : ec;
        int selIndex = ui.sel < 0 || ui.sel >= sel.size() ? sel.size() - 1 : ui.sel;
        boolean dead = TabMap.dead(s);
        boolean detail = ui.detail && selIndex >= 0 && !dead;
        String selHead = ui.selTwin == 0 ? "head_jacob" : "head_esau";

        h.sketches(SKETCHES, dead, () -> Hud.sheet(p));

        if (dead) {
            TabMap.ghost(h, tw[0]);
        } else {
            heading(h, tw);
            if (detail) {
                h.itemDetail(sel.get(selIndex).id, GRID_TOP + 8);
            } else {
                int rowsJ = (jc.size() + JACOB_COLS - 1) / JACOB_COLS, rowsE = (ec.size() + ESAU_COLS - 1) / ESAU_COLS;
                int rows = Math.max(rowsJ, rowsE), most = Math.max(0, rows - Hud.GRID_ROWS);
                int shared = ui.itemsRow < 0 ? most : Math.min(ui.itemsRow, most);
                grid(h, jc, 0, JACOB_COLS, Hud.GRID_LEFT, ui.itemsRow < 0 ? Math.max(0, rowsJ - Hud.GRID_ROWS) : Math.min(shared, Math.max(0, rowsJ - Hud.GRID_ROWS)), selIndex);
                grid(h, ec, 1, ESAU_COLS, ESAU_LEFT, ui.itemsRow < 0 ? Math.max(0, rowsE - Hud.GRID_ROWS) : Math.min(shared, Math.max(0, rowsE - Hud.GRID_ROWS)), selIndex);
                Hud.pencilDown(p, DIVIDER_X, DIVIDER_TOP, DIVIDER_BOTTOM - DIVIDER_TOP);
                h.gridScroll(rows, shared);
            }
        }
        if (selIndex >= 0 && !dead && !h.infoUp()) { // after a death the strip is left blank
            Cell c = sel.get(selIndex);
            h.itemCard(c.id, c.name, false, false, detail, "Tap here again for all your items", () -> ui.detail = !ui.detail, selHead);
        }
    }

    /** "My Stuff!"'s line: each brother's head and name over his side. */
    private static void heading(Hud h, Json.J[] tw) {
        Painter p = h.p();
        String[] heads = {"head_jacob", "head_esau"}, fallback = {"Jacob", "Esau"};
        float[] at = {600, 780};
        for (int k = 0; k < 2; k++) {
            int[] hs = p.size(heads[k]);
            float x = at[k];
            if (hs != null) {
                p.sprite(heads[k], x, 312 - hs[1] * Hud.HEAD_ZOOM / 2f, Hud.HEAD_ZOOM, 1f);
                x += hs[0] * Hud.HEAD_ZOOM + 14;
            }
            String name = h.words().text(tw[k].get("name").str());
            if (name.isEmpty()) name = fallback[k];
            h.text(Face.TITLE, 40, 40, name, x, 312 - 20, Style.INK_1);
        }
    }

    /** One brother's items: cols across at 3x, three rows in view from row `first`, numbered from 1. */
    private static void grid(Hud h, List<Cell> cells, int twin, int cols, float left, int first, int selIndex) {
        Ui ui = h.ui();
        for (int i = first * cols; i < cells.size() && i < (first + Hud.GRID_ROWS) * cols; i++) {
            int k = i - first * cols;
            float x = left + (k % cols) * Hud.GRID_STEP_X, y = GRID_TOP + (k / cols) * Hud.GRID_STEP_Y;
            cell(h, cells.get(i), i, twin == ui.selTwin && i == selIndex, twin, x, y, 3);
        }
    }

    private static void cell(Hud h, Cell c, int i, boolean selected, int twin, float x, float y, int zoom) {
        Painter p = h.p();
        Ui ui = h.ui();
        h.itemCell("items", c.id, x, y, zoom, 1f);
        // the selected one: a pencil line under it, as under the pocket item in use
        if (selected) h.underItem("items", c.id, false, x, y);
        if (c.count > 1) {
            float tx = zoom == 3 ? x + 50 : x + 34, ty = zoom == 3 ? y + 56 : y + 38, fs = zoom == 3 ? 40 : 32;
            String t = "x" + c.count;
            float b = h.p().width(Face.SMALL, fs, t);
            float base = Face.SMALL.baseline(ty, fs, fs);
            float[][] offs = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {3, 3}, {-3, -3}, {3, -3}, {-3, 3}};
            for (float[] d : offs) p.text(Face.SMALL, fs, t, tx + d[0], base + d[1], Style.PAPER);
            p.text(Face.SMALL, fs, t, tx, base, Style.INK_1);
        }
        if (zoom == 3) h.text(Face.SMALL, 48, 50, String.valueOf(i + 1), x + 4, y + 94, Style.INK_1);
        else h.text(Face.SMALL, 32, 32, String.valueOf(i + 1), x + 2, y + 62, Style.INK_1);
        final int index = i;
        // the whole cell, gaps included (120 x 126 at 3x, 80 x 96 at 2x)
        ui.hit(Hud.MX + x - (zoom == 3 ? 12 : 8), Hud.MY + y - 5, zoom == 3 ? 120 : 80, zoom == 3 ? 126 : 96, () -> {
            ui.sel = index;
            ui.selTwin = twin;
            ui.selKind = "run";
            ui.detail = false;
        });
    }
}
