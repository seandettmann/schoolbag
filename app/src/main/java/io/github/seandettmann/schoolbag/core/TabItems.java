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
    static final int HEADING_DOWN = 6;
    static final float GRID_TOP = 100 + HEADING_DOWN * 3;
    // the Items tab's own pencil sketches (see Hud.sketches): {region, x, y, zoom, tilt};
    // the last is on the strip
    private static final Object[][] SKETCHES = {
            {"wm_hanger", 760, 34, 2, -8}, {"doodle_022", 250, 180, 1, 6}, {"doodle_009", 690, 196, 1, -12},
            {"wm_isaac", 440, 290, 1, -6}, {"wm_knife", 120, 300, 2, 18}, {"doodle_028", 180, 450, 1, -5},
            {"doodle_017", 700, 420, 1, 7}, {"wm_bible", 790, 660 + Hud.EXTRA * 3, 2, -4},
            // scribbles: a drip off the top edge, scratches, and on the strip
            {"sc_drip3", 600, 28, 3, 0}, {"sc_s4", 30, 496, 3, 0}, {"sc_s9", 874, 360, 3, 0}, {"sc_star", 40, 40, 3, 0},
            {"sc_s3", 28, 640, 3, 0}, {"sc_blot", 862, 652, 3, 0}, {"sc_s10", 440, 790, 3, 0}};

    static void draw(Hud h, Json.J s, Json.J player) {
        if (h.twins() != null) { drawTwins(h, s, h.twins()); return; }
        Painter p = h.p();
        Ui ui = h.ui();
        Words w = h.words();
        // the page without its "My Stuff!", which goes back on a little lower, clear of the top edge
        Hud.page(p, "paper_blank", Hud.EXTRA, 0);
        p.spritePart("paper", 45, 15, 69, 13, 45 * 3, (15 + HEADING_DOWN) * 3, 3, 1f);
        List<Cell> cells = cells(player);
        // a new item: jump to it
        if (cells.size() != ui.itemCountSeen) {
            if (cells.size() > ui.itemCountSeen) { ui.sel = -1; ui.selKind = "run"; ui.itemsRow = -1; }
            ui.itemCountSeen = cells.size();
        }
        int selIndex = ui.sel < 0 || ui.sel >= cells.size() ? cells.size() - 1 : ui.sel;
        boolean dead = TabMap.dead(s);
        boolean detail = ui.detail && selIndex >= 0 && !dead;

        h.sketches("items", SKETCHES, dead, () -> Hud.page(p, "paper_blank", Hud.EXTRA, 0));

        if (dead) {
            TabMap.ghost(h, player);
        } else if (detail) {
            h.itemDetail(cells.get(selIndex).id, GRID_TOP + 8);
        } else {
            // 7 across at 3x, three rows in view; past that the grid scrolls (newest rows
            // first, until you scroll), with an arrow under it
            int rows = (cells.size() + Hud.GRID_COLS - 1) / Hud.GRID_COLS;
            int most = Math.max(0, rows - Hud.GRID_ROWS);
            int first = ui.itemsRow < 0 ? most : Math.min(ui.itemsRow, most);
            for (int i = first * Hud.GRID_COLS; i < cells.size() && i < (first + Hud.GRID_ROWS) * Hud.GRID_COLS; i++) {
                int k = i - first * Hud.GRID_COLS;
                float x = Hud.GRID_LEFT + (k % Hud.GRID_COLS) * Hud.GRID_STEP_X, y = GRID_TOP + (k / Hud.GRID_COLS) * Hud.GRID_STEP_Y;
                cell(h, cells.get(i), i, i == selIndex, 0, x, y, 3);
            }
            h.gridScroll(rows, first);
        }

        // the card for the selected item
        if (selIndex >= 0 && !dead && !h.infoUp()) { // after a death the strip is left blank
            Cell c = cells.get(selIndex);
            h.itemCard(c.id, c.name, false, detail, "Tap here again for all your items", () -> ui.detail = !ui.detail);
        }
    }

    // Jacob & Esau's My Stuff! (Sean, Nov 28): Jacob's items on the left, 4 across, Esau's on the
    // right, 3 across, each numbered from 1, a pencil line between, and each brother's head and name
    // on the heading's line over his side. The grids sit where the single grid does; the rows scroll
    // together.
    static final int JACOB_COLS = 4, ESAU_COLS = 3;
    static final float ESAU_LEFT = 540, DIVIDER_X = 531, DIVIDER_TOP = 62, DIVIDER_BOTTOM = 496;

    private static void drawTwins(Hud h, Json.J s, Json.J[] tw) {
        Painter p = h.p();
        Ui ui = h.ui();
        Hud.page(p, "paper_blank", Hud.EXTRA, 0);
        p.spritePart("paper", 45, 15, 69, 13, 45 * 3, (15 + HEADING_DOWN) * 3, 3, 1f);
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

        h.sketches("items", SKETCHES, dead, () -> Hud.page(p, "paper_blank", Hud.EXTRA, 0));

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
        float[] at = {358, 548};
        for (int k = 0; k < 2; k++) {
            int[] hs = p.size(heads[k]);
            float x = at[k];
            if (hs != null) {
                p.sprite(heads[k], x, 82 - hs[1] * Hud.HEAD_ZOOM / 2f, Hud.HEAD_ZOOM, 1f);
                x += hs[0] * Hud.HEAD_ZOOM + 14;
            }
            String name = h.words().text(tw[k].get("name").str());
            if (name.isEmpty()) name = fallback[k];
            h.text(Face.TITLE, 40, 40, name, x, 82 - 20, Style.INK_1);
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
