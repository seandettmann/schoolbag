package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Items tab ("My Stuff!"): every item in pickup order, the transformations started (ItemForms) under them, and a panel for the
 * item or transformation tapped. Title, grids and shelves are centred; Jacob and Esau stand side by side (T134). One player's
 * page is spread over the parchment (T176); Jacob and Esau's and Tainted Isaac's keep the earlier, tighter layout.
 */
final class TabItems {
    private TabItems() {}

    static final class Cell {
        final int id;
        final String name;
        int count = 1;
        /** The picture's kind: "items", or "trinkets" for a smelted trinket. */
        final String kind;
        Cell(int id, String name) { this(id, name, "items"); }
        Cell(int id, String name, String kind) { this.id = id; this.name = name; this.kind = kind; }
    }

    /** One cell per item, in order of first pickup (repeats count up instead), then one per smelted trinket. */
    static List<Cell> cells(Json.J player) {
        Map<Integer, Cell> byId = new LinkedHashMap<>();
        for (Json.J it : player.get("items").items()) {
            int id = it.get("id").integer();
            Cell c = byId.get(id);
            if (c != null) c.count++;
            else byId.put(id, new Cell(id, it.get("name").str()));
        }
        List<Cell> out = new ArrayList<>(byId.values());
        smelted(player, out);
        return out;
    }

    private static void smelted(Json.J player, List<Cell> out) {
        for (Json.J t : player.get("smelted").items())
            out.add(new Cell(t.get("id").integer(), t.get("name").str(), "trinkets"));
    }

    /**
     * Tainted Isaac's page (HUD gaps 6): a cell per slot, an empty one null, then the smelted trinkets. The items
     * that take no slot (actives, quest items) aren't on it.
     */
    static List<Cell> slotCells(Json.J slots, Json.J player) {
        List<Cell> out = new ArrayList<>();
        for (Json.J it : slots.get("items").items()) out.add(new Cell(it.get("id").integer(), it.get("name").str()));
        while (out.size() < slots.get("max").integer()) out.add(null);
        smelted(player, out);
        return out;
    }

    private static int filled(List<Cell> cells) {
        int n = 0;
        for (Cell c : cells) if (c != null) n++;
        return n;
    }

    // ---- one player's page: 5 x 4 items, 5 x 3 above the transformations once one is started, 3 x 4 beside a panel ----
    static final int ROWS = 4, SHELF_ROWS = 3, WIDE_COLS = 5, NARROW_COLS = 3;
    static final float ZOOM = 4, STEP = 124, FRAME = 128;           // an item's picture at 4x is 128 square; cells 124 apart (tight)
    static final float WIDE_STEP = 148, WIDE_SHELF_STEP = 132;       // T176: the 5-wide page's columns, and rows without and with a shelf
    static final int SLOT_COLS = 4;                                  // Tainted Isaac's slots: 4 to a row,
    static final float SLOT_STEP = 148, SLOT_TOP = 326;              // spread out while they fit on one page
    static final float TOP = 300;                                    // the first row's top; four rows 148 apart end at 872
    static final float WIDE_CX = 612, NARROW_CX = 435;               // the grid's middle: the parchment's, then the left half's (x 205 to 650)
    static final float PANEL_DIVIDER_X = 650, PANEL_DIVIDER_TOP = 305, PANEL_DIVIDER_H = 611;
    static final float PANEL_X = 672, PANEL_X1 = 960, BAR_X = 950, BAR_W = 9;
    // the earlier layout, which Jacob and Esau (their middle and title) and Tainted Isaac's slot page keep
    static final float MID_CX = 595, OLD_TOP = 314, OLD_TITLE_TOP = 198;
    // T178: the side arrows that page, 7 x 20 art. One player: at 4x, SIDE_GAP outside the grid's frames, centred on its height
    static final int PAGE_ZOOM = 4, SIDE_W = 7, SIDE_H = 20;
    static final float SIDE_GAP = 10, SIDE_HIT_OUT = 30, SIDE_HIT_IN = 6, SIDE_HIT_H = 200;
    // one player with a panel open pages with up and down arrows over and under the narrow grid: the 4x arrow's frame is
    // 128 x 64, its ink 80 x 28 and 20 down in it (so 256 to 284 and 892 to 920; Tainted Isaac's 276 to 304 and 826 to 854)
    static final float ARROW_UP_Y = 236, ARROW_DOWN_Y = 872, OLD_ARROW_UP_Y = 256, OLD_ARROW_DOWN_Y = 806;
    static final float ARROW_DIM = 0.35f;
    static final float ICON_X = 832, ICON_Y = 196;                   // the panel's 4x item sits in the corner, clear of "My Stuff!"
    static final float NAME_TOP = 325, NAME_SIZE = 78, NAME_LEAD = 61;   // the name in the big face, wrapping to two lines
    static final float DESC_SIZE = 56, DESC_TRACK = 0.8f, DESC_LEAD = 45, DESC_GAP = 12, DESC_BOTTOM = 895, POOL_STEP = 47;
    static final float TITLE_TRACK = 4.1f, NAME_TRACK = 2.5f;        // letter spacing of the big face (px)
    static final float FADE = 0.4f;                                  // the items that are not the selected one, while the panel is open
    static final int SCROLL_STEP = 90;                               // two lines of the description
    static final float TITLE_CX = WIDE_CX, TITLE_TOP = 172, TITLE_SIZE = 76;   // "My Stuff!" in the big hand face, centred
    static final String NOTE = "Nothing yet!";                        // no items and no transformations
    static final float NOTE_SIZE = 60, NOTE_TRACK = 3, NOTE_TOP = 540;
    // ---- Jacob and Esau: each brother's head and name over a 3 x 3 grid on his side ----
    static final int TWIN_COLS = 3, TWIN_ROWS = 3, TWIN_PER = TWIN_COLS * TWIN_ROWS;
    static final float[] TWIN_CX = {395, 795};
    static final float TWIN_TOP = 372, HEAD_TOP = 294, HEAD_ZOOM = 3, HEAD_NAME_SIZE = 46, HEAD_NAME_TRACK = 2, HEAD_GAP = 14;
    static final float TWIN_DIVIDER_TOP = 306, TWIN_DIVIDER_H = 594;
    // T178: a brother with a transformation shows two rows, lower and further apart, clear of the figures
    static final int TWIN_FORM_ROWS = 2, TWIN_FORM_PER = TWIN_COLS * TWIN_FORM_ROWS;
    static final float TWIN_FORM_TOP = 384, TWIN_FORM_STEP = 148;
    // and each pages with 3x side arrows either side of his name; a name too long to fit between them shrinks
    static final int HEAD_ARROW_ZOOM = 3;
    static final float HEAD_ARROW_L = 160, HEAD_ARROW_R = 139, HEAD_ARROW_Y = HEAD_TOP - 8;   // its left edge, from his middle
    static final float HEAD_ROOM = 2 * (HEAD_ARROW_R - 8);

    /** Items a page: 12 (3 x 4) beside a panel, else 15 (5 x 3) with transformations under the grid, else 20 (5 x 4). */
    static int perPage(boolean panel, boolean shelf) { return panel ? NARROW_COLS * ROWS : WIDE_COLS * (shelf ? SHELF_ROWS : ROWS); }
    static int pageCount(int n, int per) { return Math.max(1, (n + per - 1) / per); }
    static int pageOf(int index, int per) { return Math.max(0, index) / per; }
    /** The page to draw: the chosen one (-1: the page the selected item is on), kept inside the pages there are. */
    static int shownPage(int chosen, int sel, int n, int per) {
        return Math.max(0, Math.min(pageCount(n, per) - 1, chosen < 0 ? pageOf(sel, per) : chosen));
    }
    /** "My Stuff!"'s right edge. */
    static float titleRight(Painter p) {
        float w = spacedWidth(p, Face.TITLE, TITLE_SIZE, TITLE_TRACK, "My Stuff!");
        return Math.round(TITLE_CX - w / 2) + w;
    }
    private static void title(Hud h, float cx, float top) {
        float w = spacedWidth(h.p(), Face.TITLE, TITLE_SIZE, TITLE_TRACK, "My Stuff!");
        spaced(h, Face.TITLE, TITLE_SIZE, TITLE_TRACK, TITLE_SIZE, "My Stuff!", Math.round(cx - w / 2), top);
    }

    static void draw(Hud h, Json.J s, Json.J player) {
        Ui ui = h.ui();
        ui.itemsTwins = h.twins() != null;
        if (ui.itemsTwins) { drawTwins(h, s, h.twins()); return; }
        Painter p = h.p();
        Hud.sheet(p);
        Json.J slots = player.get("slots");
        boolean slotted = slots.exists();
        title(h, slotted ? MID_CX : TITLE_CX, slotted ? OLD_TITLE_TOP : TITLE_TOP);
        List<Cell> cells = slotted ? slotCells(slots, player) : cells(player);
        // a new item: jump to it
        if (filled(cells) != ui.itemCountSeen) {
            // (the first look at the page, itemCountSeen -1, keeps whatever was chosen: a new run resets it elsewhere)
            if (ui.itemCountSeen >= 0 && filled(cells) > ui.itemCountSeen) { ui.sel = -1; ui.selKind = "run"; ui.itemsPage = -1; ui.detailScroll = 0; }
            ui.itemCountSeen = filled(cells);
        }
        int selIndex = ui.sel;
        if (selIndex < 0 || selIndex >= cells.size() || cells.get(selIndex) == null) {
            selIndex = cells.size() - 1;
            while (selIndex >= 0 && cells.get(selIndex) == null) selIndex--;
        }
        List<Integer> forms = ItemForms.ordered(ui, player);
        // a tapped transformation closes when its count drops to zero
        if (ui.formOpen >= 0 && (ui.formTwin != 0 || !forms.contains(ui.formOpen))) ui.formOpen = -1;
        boolean detail = ui.detail && selIndex >= 0 && ui.formOpen < 0;
        boolean open = detail || ui.formOpen >= 0, shelf = !forms.isEmpty();

        int cols = open ? NARROW_COLS : slotted ? SLOT_COLS : WIDE_COLS, rows = !open && shelf ? SHELF_ROWS : ROWS;
        int per = slotted ? cols * rows : perPage(open, shelf);
        // Tainted Isaac's page opens on his slots, not on the newest smelted trinket
        int chosen = slotted && !detail && ui.itemsPage < 0 ? 0 : ui.itemsPage;
        int page = shownPage(chosen, selIndex, cells.size(), per), pages = pageCount(cells.size(), per);
        ui.itemsPages = pages;
        ui.itemsPageShown = page;
        float cx = open ? NARROW_CX : slotted ? MID_CX : WIDE_CX;
        boolean spread = slotted && !open && pages == 1;
        boolean wide = !slotted && !open;
        float top = spread ? SLOT_TOP : slotted ? OLD_TOP : TOP;
        float step = spread ? SLOT_STEP : wide ? WIDE_STEP : STEP;
        float rowStep = wide && shelf ? WIDE_SHELF_STEP : step;
        float left = Math.round(cx - ((cols - 1) * step + FRAME) / 2f);
        for (int i = page * per; i < cells.size() && i < (page + 1) * per; i++) {
            int k = i - page * per;
            if (cells.get(i) != null) cell4(h, cells.get(i), 0, i, detail && i == selIndex, detail, left + (k % cols) * step, top + (k / cols) * rowStep);
        }
        // the game's pause-menu arrows, dimmed at either end: up and down beside a panel (no room at the sides), else either
        // side of the grid
        if (pages > 1 && open) {
            float upY = slotted ? OLD_ARROW_UP_Y : ARROW_UP_Y, downY = slotted ? OLD_ARROW_DOWN_Y : ARROW_DOWN_Y;
            float gridEnd = top + (rows - 1) * rowStep + FRAME;
            p.sprite("arrow_up", cx - 64, upY, 4, page > 0 ? 1f : ARROW_DIM);
            p.sprite("arrow_down", cx - 64, downY, 4, page < pages - 1 ? 1f : ARROW_DIM);
            if (page > 0) ui.hit(Hud.MX + cx - 100, Hud.MY + upY, 200, top - upY, () -> ui.page(-1));
            if (page < pages - 1) ui.hit(Hud.MX + cx - 100, Hud.MY + gridEnd, 200, Math.max(50, downY + 56 - gridEnd), () -> ui.page(1));
        } else if (pages > 1) {
            float right = left + (cols - 1) * step + FRAME, mid = top + ((rows - 1) * rowStep + FRAME) / 2f;
            float lx = left - SIDE_GAP - SIDE_W * PAGE_ZOOM, rx = right + SIDE_GAP;
            float y = Math.round(mid - SIDE_H * PAGE_ZOOM / 2f), hy = mid - SIDE_HIT_H / 2;
            // the taps reach out from the grid
            float rEnd = rx + SIDE_W * PAGE_ZOOM + SIDE_HIT_OUT;
            arrow(h, "side_l", lx, y, PAGE_ZOOM, page > 0, lx - SIDE_HIT_OUT, hy, left - SIDE_GAP + SIDE_HIT_IN - (lx - SIDE_HIT_OUT), SIDE_HIT_H, () -> ui.page(-1));
            arrow(h, "side_r", rx, y, PAGE_ZOOM, page < pages - 1, right + SIDE_GAP - SIDE_HIT_IN, hy, rEnd - (right + SIDE_GAP - SIDE_HIT_IN), SIDE_HIT_H, () -> ui.page(1));
        }
        if (open) {
            divider(p);
            if (detail) panel(h, cells.get(selIndex));
            else {
                ItemForms.panel(h, s, player, ui.formOpen);
                closeOnTap(ui);
            }
        } else if (shelf) {
            if (!h.infoUp()) ItemForms.shelf(h, player, forms);   // the curse's or challenge's name takes the shelf's place
        } else if (cells.isEmpty()) {
            float w = spacedWidth(p, Face.TITLE, NOTE_SIZE, NOTE_TRACK, NOTE);
            spaced(h, Face.TITLE, NOTE_SIZE, NOTE_TRACK, NOTE_SIZE, NOTE, Math.round(cx - w / 2), NOTE_TOP);
        }
    }

    // Jacob and Esau: both brothers side by side; with an item or transformation tapped, that brother on the left and its panel
    private static void drawTwins(Hud h, Json.J s, Json.J[] tw) {
        Painter p = h.p();
        Ui ui = h.ui();
        Hud.sheet(p);
        title(h, MID_CX, OLD_TITLE_TOP);
        List<List<Cell>> cells = new ArrayList<>();
        for (Json.J t : tw) cells.add(cells(t));
        // a new item: jump to it, on whichever brother's side it came
        boolean jNew = ui.itemCountSeen >= 0 && cells.get(0).size() > ui.itemCountSeen;
        boolean eNew = ui.itemCountSeenEsau >= 0 && cells.get(1).size() > ui.itemCountSeenEsau;
        if (jNew) ui.twinPage[0] = -1;
        if (eNew) ui.twinPage[1] = -1;
        if (jNew || eNew) { ui.selTwin = jNew ? 0 : 1; ui.sel = -1; ui.selKind = "run"; ui.detailScroll = 0; }
        ui.itemCountSeen = cells.get(0).size();
        ui.itemCountSeenEsau = cells.get(1).size();
        if (cells.get(ui.selTwin).isEmpty()) ui.selTwin = cells.get(0).isEmpty() ? 1 : 0;
        List<Cell> sel = cells.get(ui.selTwin);
        int selIndex = ui.sel < 0 || ui.sel >= sel.size() ? sel.size() - 1 : ui.sel;
        if (ui.formOpen >= 0 && !TabNotes.rows(tw[ui.formTwin].get("forms")).contains(ui.formOpen)) ui.formOpen = -1;
        boolean detail = ui.detail && selIndex >= 0 && ui.formOpen < 0;

        if (detail || ui.formOpen >= 0) {
            int k = detail ? ui.selTwin : ui.formTwin;
            side(h, tw, cells.get(k), k, NARROW_CX, detail, selIndex);
            divider(p);
            if (detail) panel(h, sel.get(selIndex));
            else ItemForms.panel(h, s, tw[ui.formTwin], ui.formOpen);
            closeOnTap(ui);
            return;
        }
        Hud.pencilDown(p, MID_CX, TWIN_DIVIDER_TOP, TWIN_DIVIDER_H, Style.INK_4);
        for (int k = 0; k < 2; k++) {
            side(h, tw, cells.get(k), k, TWIN_CX[k], false, selIndex);
            if (!h.infoUp()) ItemForms.twinShelf(h, tw[k], k);
        }
    }

    /** One brother's head and name, his items (3 x 3, or 3 x 2 once transforming) and arrows, centred on cx. Each pages on his own. */
    private static void side(Hud h, Json.J[] tw, List<Cell> cells, int k, float cx, boolean detail, int selIndex) {
        Ui ui = h.ui();
        head(h, tw[k], k, cx);
        boolean forms = !TabNotes.rows(tw[k].get("forms")).isEmpty();
        int per = forms ? TWIN_FORM_PER : TWIN_PER;
        float top = forms ? TWIN_FORM_TOP : TWIN_TOP, rowStep = forms ? TWIN_FORM_STEP : STEP;
        int shown = k == ui.selTwin ? selIndex : cells.size() - 1;
        int page = shownPage(ui.twinPage[k], shown, cells.size(), per), pages = pageCount(cells.size(), per);
        ui.twinPages[k] = pages;
        ui.twinShown[k] = page;
        float left = Math.round(cx - ((TWIN_COLS - 1) * STEP + FRAME) / 2f);
        for (int i = page * per; i < cells.size() && i < (page + 1) * per; i++) {
            int n = i - page * per;
            cell4(h, cells.get(i), k, i, detail && i == selIndex, detail, left + (n % TWIN_COLS) * STEP, top + (n / TWIN_COLS) * rowStep);
        }
        if (pages <= 1) return;
        float lx = cx - HEAD_ARROW_L, rx = cx + HEAD_ARROW_R, w = SIDE_W * HEAD_ARROW_ZOOM;
        // the taps: the head's row, above the items, stopping short of the middle and of an open panel
        float hy = HEAD_TOP - 24, hh = TWIN_TOP - 4 - hy;
        arrow(h, "side_l", lx, HEAD_ARROW_Y, HEAD_ARROW_ZOOM, page > 0, lx - 30, hy, w + 60, hh, () -> ui.pageTwin(k, -1));
        arrow(h, "side_r", rx, HEAD_ARROW_Y, HEAD_ARROW_ZOOM, page < pages - 1, rx - 30, hy, w + 60, hh, () -> ui.pageTwin(k, 1));
    }

    /** A paging arrow, faint and with nothing to tap when there is no page that way. */
    private static void arrow(Hud h, String region, float x, float y, int zoom, boolean on, float hx, float hy, float hw, float hh, Runnable turn) {
        h.p().sprite(region, x, y, zoom, on ? 1f : ARROW_DIM);
        if (on) h.ui().hit(Hud.MX + hx, Hud.MY + hy, hw, hh, turn);
    }

    private static void head(Hud h, Json.J pl, int k, float cx) {
        Painter p = h.p();
        String sprite = k == 0 ? "head_jacob" : "head_esau";
        String name = h.words().text(pl.get("name").str());
        if (name.isEmpty()) name = k == 0 ? "Jacob" : "Esau";
        int[] hs = p.size(sprite);
        float headW = hs == null ? 0 : hs[0] * HEAD_ZOOM + HEAD_GAP;
        float nameW = spacedWidth(p, Face.TITLE, HEAD_NAME_SIZE, HEAD_NAME_TRACK, name);
        float fit = Math.min(1, (HEAD_ROOM - headW) / nameW);
        float x = Math.round(cx - (headW + nameW * fit) / 2);
        if (hs != null) p.sprite(sprite, x, HEAD_TOP + 20 - hs[1] * HEAD_ZOOM / 2f, HEAD_ZOOM, 1f);
        spaced(h, Face.TITLE, HEAD_NAME_SIZE * fit, HEAD_NAME_TRACK * fit, HEAD_NAME_SIZE, name, x + headW, HEAD_TOP + (1 - fit) * HEAD_NAME_SIZE * 0.4f);
    }

    private static void divider(Painter p) {
        Hud.pencilDown(p, PANEL_DIVIDER_X, PANEL_DIVIDER_TOP, PANEL_DIVIDER_H, Style.INK_4);
    }

    /** A tap anywhere right of the divider closes the panel. */
    private static void closeOnTap(Ui ui) {
        ui.hit(Hud.MX + PANEL_DIVIDER_X + 2, Hud.MY + PANEL_DIVIDER_TOP, Hud.SHEET_RIGHT - PANEL_DIVIDER_X - 2, PANEL_DIVIDER_H, () -> {
            ui.detail = false;
            ui.formOpen = -1;
            ui.itemsPage = -1;
            ui.detailScroll = 0;
        });
    }

    /** The detail panel (right of the divider): the item at 4x in the top corner, its name in the big face, its pool icons and the description. */
    private static void panel(Hud h, Cell c) {
        Painter p = h.p();
        Ui ui = h.ui();
        Words w = h.words();
        float x = PANEL_X, width = PANEL_X1 - PANEL_X, y = NAME_TOP;
        h.itemCell(c.kind, c.id, ICON_X, ICON_Y, 4, 1f);
        String name = w.text(c.name);
        List<String> nameLines = wrapSpaced(p, Face.TITLE, NAME_SIZE, NAME_TRACK, name, width);
        // a single word wider than the panel ("Experimental"): the whole name shrinks to fit it
        float widest = 0;
        for (String l : nameLines) widest = Math.max(widest, spacedWidth(p, Face.TITLE, NAME_SIZE, NAME_TRACK, l));
        float k = widest > width - 3 ? (width - 3) / widest : 1;
        for (String l : nameLines) { spaced(h, Face.TITLE, NAME_SIZE * k, NAME_TRACK * k, NAME_LEAD, l, x + 3, y + (1 - k) * 14); y += NAME_LEAD; }
        y += 1;
        // the pools as their icons alone, on one line (a second only if they don't fit)
        float ix = x + 3;
        boolean item = "items".equals(c.kind);   // a trinket has no pools, and only its pickup line
        if (item) for (String region : GameData.itemPools(p, c.id)) {
            int[] sz = p.size(region);
            if (ix + sz[0] * 3 > x + width) { ix = x + 3; y += POOL_STEP; }
            p.sprite(region, ix, y + (POOL_STEP - 14 - sz[1] * 3) / 2f, 3, 1f);
            ix += sz[0] * 3 + 12;
        }
        if (ix > x + 3) y += POOL_STEP;
        y += 29;
        // the description, scrolled by swipes over this half, with a bar at the edge when it is longer than the room
        List<String> lines = new ArrayList<>();
        if (item) for (Json.J l : w.lines(c.id)) lines.add(l.str());
        if (lines.isEmpty()) lines.add(w.quote(item ? "collectibles" : "trinkets", c.id));
        List<String> rows = new ArrayList<>();
        List<Boolean> gap = new ArrayList<>();
        for (String line : lines) {
            List<String> wrapped = wrapDesc(p, Face.SMALL, DESC_SIZE, DESC_TRACK, line, width - 22);
            for (int i = 0; i < wrapped.size(); i++) { rows.add(wrapped.get(i)); gap.add(i == wrapped.size() - 1); }
        }
        float total = 0;
        for (Boolean g : gap) total += DESC_LEAD + (g ? DESC_GAP : 0);
        total -= DESC_GAP;
        float view = Math.max(0, (float) Math.floor((DESC_BOTTOM - y) / DESC_LEAD)) * DESC_LEAD;   // whole lines
        int max = (int) Math.max(0, Math.ceil(total - view));
        ui.detailScrollMax = max;
        ui.detailScroll = Math.max(0, Math.min(max, ui.detailScroll));
        p.save();
        p.clip(x - 8, y - 4, width + 16, view + 4);
        float ty = y - ui.detailScroll;
        for (int i = 0; i < rows.size(); i++) {
            spaced(h, Face.SMALL, DESC_SIZE, DESC_TRACK, DESC_LEAD, rows.get(i), x, ty);
            ty += DESC_LEAD + (gap.get(i) ? DESC_GAP : 0);
        }
        p.restore();
        if (max > 0) {
            // a rounded grey bar on a faint track, from just under the first line down to the divider's end
            float top = y + 22, bottom = PANEL_DIVIDER_TOP + PANEL_DIVIDER_H - 10, track = bottom - top;
            float thumb = Math.max(40, track * view / (total + 0));
            roundBar(p, BAR_X, top, BAR_W, track, Style.fade(Style.INK_1, 0x18));
            roundBar(p, BAR_X, top + (track - thumb) * ui.detailScroll / max, BAR_W, thumb, Style.INK_3);
        }
    }

    /** The big face's letters set a little apart, to the mock-up's wider bitmap lettering (the TrueType face is narrower at the same height). */
    static float spacedWidth(Painter p, Face f, float size, float track, String s) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += p.width(f, size, s.substring(i, i + 1)) + track;
        return w - track;
    }

    /** Greedy word wrap on the letter-spaced width. */
    static List<String> wrapSpaced(Painter p, Face f, float size, float track, String text, float width) {
        List<String> out = new ArrayList<>();
        String cur = "";
        for (String word : text.split(" ")) {
            String t = cur.isEmpty() ? word : cur + " " + word;
            if (!cur.isEmpty() && spacedWidth(p, f, size, track, t) > width) { out.add(cur); cur = word; } else cur = t;
        }
        out.add(cur);
        return out;
    }

    /**
     * wrapSpaced, except that a word too wide for a line of its own is broken instead of clipped: after a
     * hyphen where it has one, else between letters with a hyphen added and at least three carried over.
     * A run of symbols (Teleport 2.0's ">>>>") is only trimmed. Names don't use this; they shrink to fit.
     */
    static List<String> wrapDesc(Painter p, Face f, float size, float track, String text, float width) {
        List<String> out = new ArrayList<>();
        String cur = "";
        for (String word : text.split(" ")) {
            boolean wide = spacedWidth(p, f, size, track, word) > width;
            String[] parts = wide ? word.split("(?<=-)") : new String[] {word};
            String join = " ";
            for (String part : parts) {
                String t = cur.isEmpty() ? part : cur + join + part;
                if (!cur.isEmpty() && spacedWidth(p, f, size, track, t) > width) { out.add(cur); cur = part; } else cur = t;
                while (cur.length() > 1 && spacedWidth(p, f, size, track, cur) > width) {
                    if (cur.codePoints().noneMatch(Character::isLetterOrDigit)) {
                        while (cur.length() > 1 && spacedWidth(p, f, size, track, cur) > width) cur = cur.substring(0, cur.length() - 1);
                        break;
                    }
                    int n = Math.max(1, cur.length() - 3);
                    while (n > 1 && spacedWidth(p, f, size, track, cur.substring(0, n) + hyphen(cur, n)) > width) n--;
                    out.add(cur.substring(0, n) + hyphen(cur, n));
                    cur = cur.substring(n);
                }
                join = "";
            }
        }
        out.add(cur);
        return out;
    }

    /** "-" for a break between two letters of an alphabet that hyphenates (not Chinese, Japanese or Korean). */
    private static String hyphen(String s, int at) {
        for (int i = at - 1; i <= at; i++) {
            char c = s.charAt(i);
            Character.UnicodeScript u = Character.UnicodeScript.of(c);
            if (!Character.isLetter(c) || u != Character.UnicodeScript.LATIN && u != Character.UnicodeScript.CYRILLIC) return "";
        }
        return "-";
    }

    static void spaced(Hud h, Face f, float size, float track, float lineHeight, String s, float x, float top) {
        spaced(h, f, size, track, lineHeight, s, x, top, Style.INK_1);
    }

    static void spaced(Hud h, Face f, float size, float track, float lineHeight, String s, float x, float top, int color) {
        Painter p = h.p();
        float base = f.baseline(top, size, lineHeight);
        for (int i = 0; i < s.length(); i++) {
            String ch = s.substring(i, i + 1);
            p.text(f, size, ch, x, base, color);
            x += p.width(f, size, ch) + track;
        }
    }

    /** A bar with rounded ends, from rectangles only (the corners cut two steps in). */
    private static void roundBar(Painter p, float x, float y, float w, float h, int color) {
        p.rect(x, y + 3, w, h - 6, color);
        p.rect(x + 1, y + 1, w - 2, h - 2, color);
        p.rect(x + 2, y, w - 4, h, color);
    }

    /** One cell of the 4x grid, cells 124 apart: the picture, "x2" for repeats. */
    private static void cell4(Hud h, Cell c, int twin, int i, boolean selected, boolean detail, float x, float y) {
        Painter p = h.p();
        Ui ui = h.ui();
        // with an item's panel open the other items fade, so the chosen one stands out (no underline at rest or open, T72)
        h.itemCell(c.kind, c.id, x, y, 4, detail && !selected ? FADE : 1f);
        if (c.count > 1) {
            float tx = x + 66, ty = y + 76, fs = 48;
            String t = "x" + c.count;
            float base = Face.SMALL.baseline(ty, fs, fs);
            float[][] offs = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {3, 3}, {-3, -3}, {3, -3}, {-3, 3}};
            for (float[] d : offs) p.text(Face.SMALL, fs, t, tx + d[0], base + d[1], Style.PAPER);
            p.text(Face.SMALL, fs, t, tx, base, Style.INK_1);
        }
        // a tap on a cell opens its panel (the grid reflows to 3 wide); on the open one, closes it
        ui.hit(Hud.MX + x - 2, Hud.MY + y - 2, STEP, STEP, () -> {
            if (selected) ui.detail = false;
            else { ui.sel = i; ui.selTwin = twin; ui.detail = true; }
            ui.formOpen = -1;
            ui.selKind = "run";
            ui.itemsPage = -1;
            ui.detailScroll = 0;
        });
    }
}
