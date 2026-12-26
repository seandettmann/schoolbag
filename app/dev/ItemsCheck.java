package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * T69, T134 and T176: the Items tab's pages, selection, transformations and Jacob & Esau's page. Page counts and bounds (20 a page at 5 wide, 12 at 3 wide), that the
 * selected item stays on screen when the grid reflows either way, and that the description's scroll stays inside its
 * range. Given the art bundle and a mock state.json it also drives the drawn page: a tap on a cell opens the panel
 * (3 wide) and again closes it, the arrows page, are dimmed (no tap target) at the ends and hidden with one page, a swipe
 * pages over the grid and scrolls over the panel, and a new item jumps to it. For the transformations it records what the
 * page draws and checks: the shelf with no forms, one, two, three, four, five and the "+", the figures and pips, the order
 * forms first appeared in, a tapped form and closing it, both twins with different forms, each twin's paging and taps, hit
 * boxes, centring, nothing overlapping on the shelf, and nothing in the active item's corner (x < 345, y < 300).
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.ItemsCheck [<art bundle> <state.json>]
 */
public final class ItemsCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    public static void main(String[] a) throws Exception {
        sizes();
        reflow();
        smelted();
        if (a.length > 1) {
            drawn(new File(a[0]), a[1]);
            new Forms(new File(a[0]), a[1]).run();
        }
        else System.out.println("skip the drawn page (give the art bundle and a mock state.json)");
        System.out.println(bad == 0 ? "ItemsCheck: all passed" : "ItemsCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    /** HUD gaps 12 and 6: smelted trinkets follow the items; Tainted Isaac's cells are his slots, then the smelted. */
    private static void smelted() {
        Json.J p = Json.parse("{\"items\":[{\"id\":1,\"name\":\"a\"},{\"id\":1,\"name\":\"a\"}],\"smelted\":[{\"id\":1,\"name\":\"t\"}],"
                + "\"slots\":{\"max\":8,\"items\":[{\"id\":2,\"name\":\"b\"}]}}");
        List<TabItems.Cell> c = TabItems.cells(p);
        ok(c.size() == 2 && c.get(0).count == 2 && c.get(0).kind.equals("items") && c.get(1).kind.equals("trinkets"), "a smelted trinket has its own cell after the items");
        c = TabItems.slotCells(p.get("slots"), p);
        ok(c.size() == 9 && c.get(0).id == 2 && c.get(1) == null && c.get(7) == null && c.get(8).kind.equals("trinkets"), "8 slots, the empty ones kept, then the smelted");
    }

    /** No word of any description is wider than the panel once wrapped, and nothing is lost in breaking one. */
    private static void descriptions(Painter p, Words w) {
        float width = TabItems.PANEL_X1 - TabItems.PANEL_X - 22;
        int over = 0, lost = 0;
        for (int id = 1; id < 800; id++) {
            for (Json.J line : w.lines(id)) {
                List<String> rows = TabItems.wrapDesc(p, Face.SMALL, TabItems.DESC_SIZE, TabItems.DESC_TRACK, line.str(), width);
                for (String r : rows) if (TabItems.spacedWidth(p, Face.SMALL, TabItems.DESC_SIZE, TabItems.DESC_TRACK, r) > width) over++;
                // added hyphens aside; a row of symbols is trimmed on purpose
                if (!line.str().startsWith(">") && !String.join("", rows).replace(" ", "").replace("-", "").equals(line.str().replace(" ", "").replace("-", ""))) lost++;
            }
        }
        ok(over == 0 && lost == 0, "item descriptions fit the panel (" + over + " rows too wide, " + lost + " lines changed)");
        List<String> rows = TabItems.wrapDesc(p, Face.SMALL, TabItems.DESC_SIZE, TabItems.DESC_TRACK, "unlimited-range", width);
        ok(rows.size() > 1 && rows.get(0).equals("unlimited-"), "a hyphenated word breaks after its hyphen: " + rows);
        rows = TabItems.wrapDesc(p, Face.SMALL, TabItems.DESC_SIZE, TabItems.DESC_TRACK, "counterparts", width);
        ok(rows.size() == 2 && rows.get(0).endsWith("-") && rows.get(1).length() >= 3 && (rows.get(0) + rows.get(1)).replace("-", "").equals("counterparts"),
                "another long word breaks with a hyphen, three or more letters carried: " + rows);
    }

    private static void sizes() {
        ok(TabItems.perPage(false, false) == 20 && TabItems.perPage(false, true) == 15 && TabItems.perPage(true, false) == 12 && TabItems.perPage(true, true) == 12,
                "a page: 20 at 5 x 4, 15 at 5 x 3 with a transformation shelf, 12 at 3 x 4 beside a panel");
        int[][] want = {{0, 1, 1, 1}, {1, 1, 1, 1}, {12, 1, 1, 1}, {13, 1, 1, 2}, {15, 1, 1, 2}, {16, 1, 2, 2}, {20, 1, 2, 2}, {21, 2, 2, 2}, {30, 2, 2, 3}, {31, 2, 3, 3}, {41, 3, 3, 4}};
        for (int[] w : want)
            ok(TabItems.pageCount(w[0], 20) == w[1] && TabItems.pageCount(w[0], 15) == w[2] && TabItems.pageCount(w[0], 12) == w[3],
                    w[0] + " items: " + w[1] + ", " + w[2] + " and " + w[3] + " pages at 20, 15 and 12 a page");
        ok(TabItems.pageOf(19, 20) == 0 && TabItems.pageOf(20, 20) == 1 && TabItems.pageOf(14, 15) == 0 && TabItems.pageOf(15, 15) == 1 && TabItems.pageOf(12, 12) == 1, "page boundaries");
        ok(TabItems.shownPage(-1, 44, 45, 20) == 2 && TabItems.shownPage(0, 44, 45, 20) == 0, "-1 is the selected item's page, a chosen page is kept");
        ok(TabItems.shownPage(9, 3, 45, 20) == 2 && TabItems.shownPage(5, 3, 8, 12) == 0, "a page past the end is held at the last");
        ok(TabItems.shownPage(-1, -1, 0, 20) == 0, "no items: page 0");
    }

    /** For every count and every selection: the page after a reflow (chosen page reset to -1) holds the selected item; every page of 1..100 items is inside its range. */
    private static void reflow() {
        int worst = 0, checked = 0;
        for (int n = 1; n <= 100; n++) {
            for (int sel = 0; sel < n; sel++) {
                for (int per : new int[]{20, 15, 12, 9}) {
                    int page = TabItems.shownPage(-1, sel, n, per);
                    checked++;
                    if (sel < page * per || sel >= (page + 1) * per || page < 0 || page >= TabItems.pageCount(n, per)) worst++;
                }
            }
        }
        ok(worst == 0, "the selected item is on the page shown after a reflow, at every size (" + checked + " cases, " + worst + " off)");
    }

    private static void drawn(File art, String stateFile) throws Exception {
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Words w = new Words(new HashMap<String, String>(), items);
        descriptions(new LineCheck.Sizes(art), w);
        Json.J state = withItems(stateFile, 45);
        Ui ui = new Ui();
        ui.firstDone = true;
        draw(art, state, ui, w);
        ok(ui.itemsPages == 3 && ui.itemsPageShown == 2, "45 items, nothing chosen: 3 pages, the newest's (the last) showing");
        // arrows: the last page's down arrow has no target, the up arrow turns back one page
        float l = 228, r = 984, y = 586;
        ok(!tap(ui, r, y), "last page: the dimmed right arrow does nothing");
        ok(tap(ui, l, y) && ui.itemsPage == 1, "left arrow: page 2");
        draw(art, state, ui, w);
        ok(ui.itemsPageShown == 1, "page 2 drawn");
        ok(tap(ui, l, y) && ui.itemsPage == 0, "left arrow: page 1");
        draw(art, state, ui, w);
        ok(!tap(ui, l, y), "first page: the dimmed left arrow does nothing");
        ok(tap(ui, r, y) && ui.itemsPage == 1, "right arrow: page 2");
        // a swipe pages too
        draw(art, state, ui, w);
        ok(ui.scroll(1) && ui.itemsPage == 2, "swipe up: the next page");
        draw(art, state, ui, w);
        ok(!ui.scroll(1), "swipe up on the last page: nothing");
        ok(ui.scroll(-1) && ui.itemsPage == 1, "swipe down: the page before");
        // tap the first cell on this page (item 20 of 45; index 20): the panel opens, the grid reflows to 3 wide, the item stays on screen
        draw(art, state, ui, w);
        ok(tap(ui, 252 + 60, TabItems.TOP + 60) && ui.detail && ui.sel == 20, "a tap on a cell selects it and opens the panel");
        draw(art, state, ui, w);
        ok(ui.itemsPages == 4 && ui.itemsPageShown == 1, "3 wide: 4 pages, and item 20 (index 20) is on page 2 (12 a page)");
        ok(ui.itemsPageShown == TabItems.pageOf(20, 12), "the shown page holds the selected item");
        // 3 wide: the second cell of the first row; the panel stays open, the selection moves
        float step = TabItems.STEP;
        float left = Math.round(TabItems.NARROW_CX - ((TabItems.NARROW_COLS - 1) * step + TabItems.FRAME) / 2f);
        int second = ui.itemsPageShown * 12 + 1;   // the page's second cell
        ok(tap(ui, left + step + 60, TabItems.TOP + 60) && ui.detail && ui.sel == second, "a tap on another cell moves the selection, the panel stays");
        draw(art, state, ui, w);
        // a tap on the selected cell closes the panel and the grid goes back to 5 wide, with the item on screen
        ok(tap(ui, left + step + 60, TabItems.TOP + 60) && !ui.detail && ui.sel == second, "a tap on the selected cell closes the panel");
        draw(art, state, ui, w);
        ok(ui.itemsPages == 3 && ui.itemsPageShown == TabItems.pageOf(second, 20), "5 wide again, on the selected item's page");
        // paging in the 3-wide view keeps the panel; the swipe over the right half scrolls the text, over the left pages
        ui.detail = true;
        ui.sel = 3;
        ui.itemsPage = -1;
        draw(art, state, ui, w);
        ui.detailScrollMax = 300;
        int before = ui.itemsPageShown;
        ok(ui.scroll(1, 400) && ui.itemsPageShown == before + 1, "3 wide: a swipe over the grid pages");
        ok(ui.scroll(1, 800) && ui.detailScroll == TabItems.SCROLL_STEP, "a swipe over the panel scrolls the description two lines");
        ui.detailScroll = 300;
        ok(!ui.scroll(1, 800) && ui.detailScroll == 300, "the description stops at its end");
        ok(ui.scroll(-1, 800) && ui.detailScroll == 300 - TabItems.SCROLL_STEP, "and scrolls back");
        draw(art, state, ui, w);
        ok(ui.detailScroll >= 0 && ui.detailScroll <= ui.detailScrollMax, "the scroll stays inside the text drawn (max " + ui.detailScrollMax + ")");
        // T178: beside a panel one player pages with the up and down arrows, not the side ones
        ui.detail = true;
        ui.sel = 20;
        ui.itemsPage = -1;
        draw(art, state, ui, w);
        float nx = TabItems.NARROW_CX;
        ok(ui.itemsPageShown == 1 && tap(ui, nx, 270) && ui.itemsPage == 0, "panel open: the up arrow turns back");
        ui.itemsPage = 1;
        draw(art, state, ui, w);
        ok(tap(ui, nx, 900) && ui.itemsPage == 2, "panel open: the down arrow goes on");
        Rec shown = new Rec(art);
        ui.itemsPage = 1;
        Hud.draw(shown, state, ui, w, 1000);
        Object[] up = shown.sprite("arrow_up", 0, 1240), dn = shown.sprite("arrow_down", 0, 1240);
        ok(up != null && dn != null && near((Float) up[1], 371) && near((Float) up[2], 236) && near((Float) dn[2], 872)
                && shown.sprite("side_l", 0, 1240) == null && shown.sprite("side_r", 0, 1240) == null, "panel open: up at 236, down at 872, no side arrows");
        // a new item: back to the newest, on its page
        ui.itemsPage = 0;
        ui.sel = 0;
        Json.J more = withItems(stateFile, 46);
        draw(art, more, ui, w);
        ok(ui.sel == -1 && ui.itemsPageShown == TabItems.pageOf(45, 12), "a new item jumps to it and its page");
        // few items: one page, both arrows dimmed, no target
        Json.J few = withItems(stateFile, 8);
        Ui u2 = new Ui();
        u2.firstDone = true;
        draw(art, few, u2, w);
        ok(u2.itemsPages == 1 && !tap(u2, l, y - 60) && !tap(u2, r, y - 60), "8 items: one page, no arrow targets");
    }

    private static boolean tap(Ui ui, float x, float y) { return ui.tap(x, y); }

    @SuppressWarnings("unchecked")
    private static Json.J withItems(String stateFile, int n) throws Exception {
        Json.J state = Json.parse(new String(Files.readAllBytes(new File(stateFile).toPath()), "UTF-8"));
        List<Object> list = (List<Object>) state.get("players").at(0).get("items").raw();
        list.clear();
        for (int i = 1; i <= n; i++) {
            Map<String, Object> it = new java.util.LinkedHashMap<>();
            it.put("id", Double.valueOf(i));
            it.put("name", "#ITEM" + i);
            list.add(it);
        }
        return state;
    }

    private static void draw(File art, Json.J state, Ui ui, Words w) throws Exception {
        ui.tab = "items";
        Hud.draw(new LineCheck.Sizes(art), state, ui, w, 1000);
    }

    // ---- T134: transformations on the Items tab, and the twins ----

    /** Remembers what the Items page itself draws (between the tab's translate and its restore): pictures, sprites, rectangles, texts. */
    private static final class Rec extends LineCheck.Sizes {
        final List<float[]> pics = new ArrayList<>();       // id, x, y, zoom, alpha
        final List<Object[]> sprites = new ArrayList<>();   // region, x, y, zoom, alpha
        final List<float[]> rects = new ArrayList<>();      // x, y, w, h, colour
        final List<Object[]> texts = new ArrayList<>();     // string, x, baseline, colour, size
        private int depth, page = -1;
        private boolean done;

        Rec(File art) throws Exception { super(art); }

        @Override public void save() { depth++; }
        @Override public void translate(float x, float y) { if (page < 0) page = depth; }
        @Override public void restore() { if (depth == page) done = true; depth--; }
        private boolean on() { return page >= 0 && !done; }
        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
            if (on() && kind.equals("items")) pics.add(new float[]{id, x, y, zoom, alpha});
            return true;
        }
        @Override public int[] pictureBounds(String kind, int id) { return new File(art, kind + "/" + id + ".png").isFile() ? new int[]{0, 0, 32, 32} : null; }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) { if (on()) sprites.add(new Object[]{region, x, y, zoom, alpha}); }
        @Override public void rect(float x, float y, float w, float h, int argb) { if (on()) rects.add(new float[]{x, y, w, h, argb}); }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) { if (on()) texts.add(new Object[]{s, x, baseline, argb, size}); }

        /** The item pictures at a zoom, in the order drawn. */
        List<float[]> at(int zoom) {
            List<float[]> out = new ArrayList<>();
            for (float[] c : pics) if (c[3] == zoom) out.add(c);
            return out;
        }
        Object[] sprite(String region, float x0, float x1) {
            for (Object[] s : sprites) if (s[0].equals(region) && (Float) s[1] >= x0 && (Float) s[1] < x1) return s;
            return null;
        }
        /** The letters drawn in a box, joined (spaces too). */
        String text(float x0, float x1, float y0, float y1) {
            StringBuilder b = new StringBuilder();
            for (Object[] t : texts) if ((Float) t[1] >= x0 && (Float) t[1] < x1 && (Float) t[2] >= y0 && (Float) t[2] < y1) b.append((String) t[0]);
            return b.toString();
        }
        /** Where a run of letters starts, or null. */
        Object[] find(String s) {
            for (int i = 0; i + s.length() <= texts.size(); i++) {
                int k = 0;
                while (k < s.length() && texts.get(i + k)[0].equals(s.substring(k, k + 1))) k++;
                if (k == s.length()) return texts.get(i);
            }
            return null;
        }
        boolean plus(float x, float y) {
            for (float[] r : rects) if (near(r[0], x) && near(r[1], y + 12) && near(r[2], 33)) return true;
            return false;
        }
        /** Nothing of the page in the active item's corner (which ends above the grid's first row, y 300). */
        boolean cornerClear() {
            boolean c = true;
            for (float[] q : pics) c &= !(q[1] < 345 && q[2] < 300);
            // (a twins run draws no active item there, and the picked mock-up has Jacob's head start at x 302, y 282)
            for (Object[] q : sprites) if (!q[0].equals("head_jacob") && !(q[0].equals("side_l") && ((Number) q[3]).intValue() == 3)) c &= !((Float) q[1] < 345 && (Float) q[2] < 300);
            for (float[] q : rects) c &= !(q[0] < 345 && q[1] < 300);
            for (Object[] q : texts) c &= !((Float) q[1] < 345 && (Float) q[2] < 300);
            return c;
        }
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) <= 1f; }

    private static final class Forms {
        final File art;
        final String stateFile;
        final Words w;
        final Painter sizes;
        Ui ui = new Ui();
        Rec p;
        boolean corner = true, titled = true, pair = false;   // pair: drawing Jacob and Esau, whose title stays at 595
        int frames = 0;

        Forms(File art, String stateFile) throws Exception {
            this.art = art;
            this.stateFile = stateFile;
            sizes = new LineCheck.Sizes(art);
            Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
            w = new Words(new HashMap<String, String>(), items);
        }

        @SuppressWarnings("unchecked")
        private static void set(Json.J player, int[] forms, int... ids) {
            Map<String, Object> m = (Map<String, Object>) player.raw();
            List<Object> f = new ArrayList<>();
            for (int i = 0; i < 16; i++) f.add(0.0);
            for (int i = 0; i + 1 < forms.length; i += 2) f.set(forms[i], (double) forms[i + 1]);
            m.put("forms", f);
            List<Object> list = new ArrayList<>();
            for (int id : ids) {
                Map<String, Object> it = new java.util.LinkedHashMap<>();
                it.put("id", (double) id);
                it.put("name", "#ITEM" + id);
                list.add(it);
            }
            m.put("items", list);
        }

        /** The mock state with one player holding these items and forms (form, count pairs). */
        Json.J single(int[] forms, int... ids) throws Exception {
            Json.J state = Json.parse(new String(Files.readAllBytes(new File(stateFile).toPath()), "UTF-8"));
            set(state.get("players").at(0), forms, ids);
            return state;
        }

        @SuppressWarnings("unchecked")
        Json.J twins(int[] jf, int[] ji, int[] ef, int[] ei) throws Exception {
            Json.J state = single(jf, ji), other = single(ef, ei);
            Map<String, Object> j = (Map<String, Object>) state.get("players").at(0).raw(), e = (Map<String, Object>) other.get("players").at(0).raw();
            j.put("type", 19.0); j.put("name", "Jacob"); j.put("twin", twin(1, true));
            e.put("type", 20.0); e.put("name", "Esau"); e.put("twin", twin(0, false));
            List<Object> players = (List<Object>) state.get("players").raw();
            players.clear(); players.add(j); players.add(e);
            return state;
        }

        private static Map<String, Object> twin(int index, boolean main) {
            Map<String, Object> m = new HashMap<>();
            m.put("index", (double) index);
            m.put("main", main);
            return m;
        }

        void draw(Json.J state) throws Exception {
            p = new Rec(art);
            ui.tab = "items";
            Hud.draw(p, state, ui, w, 1000);
            frames++;
            corner &= p.cornerClear();
            // "My Stuff!" centred on the parchment (x 612), Jacob and Esau's on 595
            pair = state.get("players").size() > 1;
            float mid = pair || state.get("players").at(0).get("slots").exists() ? TabItems.MID_CX : TabItems.WIDE_CX;
            float right = TabItems.titleRight(sizes), width = TabItems.spacedWidth(sizes, Face.TITLE, TabItems.TITLE_SIZE, TabItems.TITLE_TRACK, "My Stuff!");
            Object[] t = p.find("My Stuff!");
            titled &= t != null && near((Float) t[1], right - width - (TabItems.WIDE_CX - mid)) && Math.abs((Float) t[1] + width / 2 - mid) <= 1;
        }

        /** A hand-drawn vertical line: 4 wide strokes within 3 of x, adding up to h from top. */
        static boolean downLine(List<float[]> rects, float x, float top, float h) {
            float y = top;
            for (float[] r : rects) if (near(r[2], 4) && Math.abs(r[0] + 1 - x) <= 2.5f && near(r[1], y)) y += r[3];
            return near(y, top + h);
        }

        /** The panel's item: the 4x picture right of the divider. */
        List<float[]> panelIcon() {
            List<float[]> out = new ArrayList<>();
            for (float[] q : p.at(4)) if (q[1] >= 672) out.add(q);
            return out;
        }

        void fresh() { ui = new Ui(); ui.firstDone = true; }

        private static int[] range(int from, int n) {
            int[] out = new int[n];
            for (int i = 0; i < n; i++) out[i] = from + i;
            return out;
        }

        /** The middle of the grid's pictures (their 128 px frames). */
        private static float middle(List<float[]> cells) {
            float lo = 1e9f, hi = -1e9f;
            for (float[] c : cells) { lo = Math.min(lo, c[1]); hi = Math.max(hi, c[1] + 128); }
            return (lo + hi) / 2;
        }

        void run() throws Exception {
            none();
            one();
            panel();
            five();
            noIcons();
            order();
            twinsPage();
            twinShelves();
            paging();
            fits();
            ok(titled, "every page drawn has \"My Stuff!\" centred on its middle (" + frames + " frames)");
            ok(corner, "nothing any of them draws is in the active item's corner (x < 345, y < 300)");
        }

        /** The shelf's figures (form_*), in the order drawn: region, x, y, zoom, alpha. */
        List<Object[]> figures() {
            List<Object[]> out = new ArrayList<>();
            for (Object[] q : p.sprites) if (((String) q[0]).startsWith("form_")) out.add(q);
            return out;
        }

        String figureNames() {
            StringBuilder b = new StringBuilder();
            for (Object[] q : figures()) b.append(((String) q[0]).substring(5)).append(' ');
            return b.toString().trim();
        }

        int count(String region) {
            int n = 0;
            for (Object[] q : p.sprites) if (q[0].equals(region)) n++;
            return n;
        }

        float[] box(Object[] q) {
            int[] sz = sizes.size((String) q[0]);
            float x = (Float) q[1], y = (Float) q[2];
            int z = ((Number) q[3]).intValue();
            return new float[]{x, y, x + sz[0] * z, y + sz[1] * z};
        }

        List<Ui.Hit> shelfHits() {
            List<Ui.Hit> out = new ArrayList<>();
            for (Ui.Hit h : ui.hits) if (near(h.y, ItemForms.HIT_TOP) && near(h.h, ItemForms.HIT_BOTTOM - ItemForms.HIT_TOP)) out.add(h);
            return out;
        }

        /** No forms: 5 x 4 spread over the page; with nothing at all, the note. */
        void none() throws Exception {
            fresh();
            draw(single(new int[0], range(1, 45)));
            List<float[]> g = p.at(4);
            ok(g.size() == 5 && ui.itemsPages == 3, "no forms: 20 a page (the last page holds 5 of 45)");
            ui.sel = 0;
            draw(single(new int[0], range(1, 45)));
            g = p.at(4);
            Object[] lt = p.sprite("side_l", 0, 1240), rt = p.sprite("side_r", 0, 1240);
            ok(g.size() == 20 && near(middle(g), 612) && near(g.get(19)[2], 300 + 3 * 148) && near((Float) lt[1], 214) && near((Float) rt[1], 982)
                            && near((Float) rt[2], 546) && near((Float) rt[4], 1f) && figures().isEmpty(),
                    "no forms: 5 x 4 centred on 612, side arrows 10 px outside it at its middle, no shelf");
            fresh();
            draw(single(new int[0], range(1, 3)));
            ok(p.sprite("side_l", 0, 1240) == null && p.sprite("side_r", 0, 1240) == null && p.find("Nothing yet!") == null, "one page: no arrows, no note");
            fresh();
            draw(single(new int[0]));
            ok(p.find("Nothing yet!") != null && figures().isEmpty() && p.at(4).isEmpty(), "no items and no forms: \"Nothing yet!\"");
            fresh();
            draw(single(new int[]{0, 1}));
            ok(p.find("Nothing yet!") == null && figures().size() == 1, "a form and no items: the shelf, no note");
        }

        /** One form: 5 x 3, one big figure with its name and pips, the jump to the newest, a tap on it. */
        void one() throws Exception {
            fresh();
            int[] ids = range(1, 45);
            Json.J state = single(new int[]{5, 2}, ids);
            draw(state);
            ok(ui.itemsPages == 3 && ui.itemsPageShown == 2 && p.at(4).size() == 15, "one form: 15 a page, the newest's page showing");
            ui.sel = 0;
            draw(state);
            List<float[]> g = p.at(4);
            Object[] rt = p.sprite("side_r", 0, 1240);
            ok(g.size() == 15 && near(middle(g), 612) && near(g.get(14)[2], 300 + 2 * 132) && near((Float) rt[2], 456), "one form: 5 x 3 centred, the arrows at its middle");
            Object[] f = figures().get(0), name = p.find("Spun");
            ok(figures().size() == 1 && f[0].equals("form_5") && ((Number) f[3]).intValue() == 5 && near(box(f)[3], 912) && near((Float) f[4], 0.35f),
                    "a big faint figure, feet at y 912");
            ok(name != null && (Float) name[1] > box(f)[2] && p.at(2).isEmpty() && p.find("2/3") == null, "the name to its right, no item icons and no \"2/3\"");
            ok(count("pip_filled") == 2 && count("pip_empty") == 1 && count("pip_done") == 0, "two of three pips filled");
            ok(ui.tap(996, 496) && ui.itemsPage == 1, "the right arrow beside the three rows pages");
            ui.sel = -1; ui.itemsPage = 0;
            draw(state);
            draw(single(new int[]{5, 2}, range(1, 46)));
            ok(ui.sel == -1 && ui.itemsPageShown == 3 && p.at(4).size() == 1, "a new item jumps to it: page 4 of 15 a page");
            draw(single(new int[]{5, 3}, ids));
            ok(near((Float) figures().get(0)[4], 1f) && count("pip_done") == 3, "taken: full colour and three gold pips");
        }

        /** The tapped form's panel, its closing, and the item panel over the shelf. */
        void panel() throws Exception {
            fresh();
            int[] ids = range(1, 14);
            Json.J state = single(new int[]{5, 2}, ids);
            draw(state);
            float[] f = box(figures().get(0));
            ok(ui.tap(f[0] + 20, f[1] + 30) && ui.formOpen == 5 && ui.formTwin == 0 && !ui.detail, "a tap on the figure opens the form");
            ui.sel = 0;
            draw(state);
            List<float[]> g = p.at(4), held = p.at(2), look = p.at(3);
            ok(g.size() == 12 && near(middle(g), 435) && downLine(p.rects, 650, 305, 611), "a form open: 3 x 4 left of the divider");
            ok(figures().isEmpty() && held.size() == 2 && near(held.get(0)[2], 367) && held.get(0)[1] > 650, "the shelf is hidden; the panel holds the two items");
            Object[] title = p.find("Spun"), count = p.find("2 of 3");
            float tw = TabItems.spacedWidth(sizes, Face.TITLE, TabItems.NAME_SIZE, TabItems.NAME_TRACK, "Spun");
            float cw = TabItems.spacedWidth(sizes, Face.SMALL, 46, 0.6f, "2 of 3");
            ok(title != null && Math.abs((Float) title[1] + tw / 2 - 816) <= 1 && count != null && Math.abs(((Float) count[1] + held.get(1)[1] + 56) / 2 - 816) <= 1 && cw > 0,
                    "the name and \"2 of 3\" with its icons are centred at x 816");
            boolean placed = look.size() == 4 && p.find("Look for") != null;
            for (int i = 0; i < look.size(); i++) placed &= near(look.get(i)[2], 505 + 106 * i) && look.get(i)[1] >= 660 && look.get(i)[1] == look.get(0)[1];
            for (float[] q : look) placed &= (int) q[0] != 13 && (int) q[0] != 14;
            int pools = 0;
            for (Object[] s : p.sprites) if (((String) s[0]).startsWith("pool_")) pools++;
            ok(placed && pools >= 4, "Look for: four items at 3x, none held, with their names and " + pools + " pool icons");
            ok(!ui.scroll(1, 800) && ui.formOpen == 5, "a swipe over the form's panel does nothing");
            ok(ui.tap(800, 700) && ui.formOpen == -1 && !ui.detail, "a tap on the panel closes it");
            draw(state);
            ok(p.at(4).size() == 14 && figures().size() == 1, "closed: the 5 x 3 grid and the shelf are back");
            ui.formOpen = 5;
            draw(state);
            float left = p.at(4).get(0)[1];
            ok(ui.tap(left + 184, 360) && ui.formOpen == -1 && ui.detail && ui.sel == 1, "a tap on a grid item while a form is open opens that item");
            draw(state);
            List<float[]> five = panelIcon();
            ok(five.size() == 1 && figures().isEmpty() && p.at(3).isEmpty(), "an item's panel: the shelf is hidden under it");
            ok(five.get(0)[1] >= TabItems.titleRight(sizes) + 6 && five.get(0)[1] + 128 <= 960, "the panel's item stays 6 points clear of the centred title, whatever its ink (x " + five.get(0)[1] + ")");
            // the count drops to zero, and a new run
            ui.detail = false;
            ui.formOpen = 5;
            draw(single(new int[0], ids));
            ok(ui.formOpen == -1, "a form whose count drops to zero closes");
            ui.formOpen = 5; ui.detail = true; ui.itemsPage = 1; ui.shelfFirst[0] = 4; ui.twinPage[1] = 2;
            ui.restItems();
            ok(ui.formOpen == -1 && !ui.detail && ui.itemsPage == -1 && ui.shelfFirst[0] == 0 && ui.twinPage[1] == -1, "a new run closes the panels and starts the pages over");
            // 3 of 3: no Look for
            fresh();
            ui.formOpen = 5;
            draw(single(new int[]{5, 3}, 13, 14, 70));
            ok(p.find("3 of 3") != null && p.find("Look for") == null && p.at(3).isEmpty() && p.at(2).size() == 3, "3 of 3: three icons, no Look for");
            // a curse's name in the strip takes the shelf's place
            fresh();
            Json.J cursed = single(new int[]{5, 2}, 13, 14);
            @SuppressWarnings("unchecked") Map<String, Object> floor = (Map<String, Object>) cursed.get("floor").raw();
            floor.put("curses", 1.0);
            ui.tab = "items";
            ui.openCurseInfo(0);
            draw(cursed);
            ok(figures().isEmpty(), "while a curse's name shows, the shelf stays out of its way");
        }

        /** Five forms: four in columns, then "+" round to the fifth and back. */
        void five() throws Exception {
            fresh();
            Json.J state = single(new int[]{5, 2, 2, 2, 0, 1, 1, 1, 6, 1}, 13, 14, 12, 71, 81);
            draw(state);
            ok(figureNames().equals("5 2 6 1"), "five forms: the first four (equals by the higher number): " + figureNames());
            List<Ui.Hit> hits = shelfHits();
            boolean apart = hits.size() == 4;
            for (int i = 0; i < hits.size(); i++) {
                Ui.Hit a = hits.get(i);
                apart &= a.x >= 200 && a.x + a.w <= ItemForms.SHELF_PLUS_X - 8;
                for (int j = 0; j < i; j++) apart &= a.x + a.w <= hits.get(j).x || hits.get(j).x + hits.get(j).w <= a.x;
            }
            ok(apart, "four hit boxes, apart from each other and from the \"+\"");
            ok(p.plus(972, 800), "a \"+\" at the shelf's right");
            ok(ui.tap(988, 816) && ui.shelfFirst[0] == 4, "a tap on the \"+\" shows the next four");
            draw(state);
            ok(figureNames().equals("0") && ((Number) figures().get(0)[3]).intValue() == 3 && p.plus(972, 800), "the fifth alone, column sized, the \"+\" still there");
            ok(ui.tap(988, 816) && ui.shelfFirst[0] == 0, "and round to the first");
            draw(single(new int[]{5, 2, 2, 2, 0, 1, 1, 1}, 13, 14, 12, 71, 81));
            ok(!p.plus(972, 800) && figures().size() == 4, "four forms: no \"+\"");
        }

        /** Pills only, Stompy and Adult: no icons on the shelf, the panel says what it can. */
        void noIcons() throws Exception {
            fresh();
            Json.J state = single(new int[]{5, 2, 13, 1, 0, 3}, 1);
            draw(state);
            ok(p.at(2).isEmpty() && figures().size() == 3 && p.find("2/3") == null && count("pip_done") == 3 && count("pip_filled") == 3, "from pills: figures and pips only");
            ui.formOpen = 13;
            draw(state);
            ok(p.find("1 of 3") != null && p.find("Look for") == null && p.at(3).isEmpty(), "Stompy has no items: no Look for");
            ui.formOpen = 5;
            draw(state);
            ok(p.find("2 of 3") != null && p.find("Look for") != null && p.at(3).size() == 4 && p.at(2).isEmpty(), "a form from pills: no held icons, and its Look for");
        }

        /** The order forms first appeared in is kept, whatever their counts do later. */
        void order() throws Exception {
            fresh();
            draw(single(new int[]{0, 1}));
            draw(single(new int[]{0, 1, 5, 2}));
            ok(figureNames().equals("0 5"), "a later form goes after, though further along: " + figureNames());
            draw(single(new int[]{0, 1, 5, 3, 2, 1}));
            ok(figureNames().equals("0 5 2"), "counts going up move nothing: " + figureNames());
            draw(single(new int[]{5, 3, 2, 1}));
            draw(single(new int[]{0, 2, 5, 3, 2, 1}));
            ok(figureNames().equals("5 2 0"), "a form that drops to zero leaves, and comes back last: " + figureNames());
            ui.restItems();
            draw(single(new int[]{0, 2, 5, 3, 2, 1}));
            ok(figureNames().equals("5 0 2"), "a new run (or a restart) starts from the furthest along: " + figureNames());
            // noted on every tab
            fresh();
            ui.tab = "map";
            Hud.draw(new Rec(art), single(new int[]{0, 1}), ui, w, 1000);
            draw(single(new int[]{0, 1, 5, 2}));
            ok(figureNames().equals("0 5"), "the order is noted while another tab shows: " + figureNames());
        }

        /** Jacob and Esau: both sides, their own forms, pages and taps. */
        void twinsPage() throws Exception {
            fresh();
            int[] ji = range(20, 20), ei = range(1, 14);   // Jacob's 29, 30 and 31 are Mom's; Esau's 13 and 14 syringes
            int[] jf = {2, 2, 0, 1, 6, 1}, ef = {5, 2};
            Json.J state = twins(jf, ji, ef, ei);
            draw(state);
            List<float[]> g = p.at(4), left = new ArrayList<>(), right = new ArrayList<>();
            for (float[] q : g) (q[1] < 595 ? left : right).add(q);
            boolean divider = false;
            divider = downLine(p.rects, 595, 306, 594);
            ok(left.size() == 2 && right.size() == 2 && divider, "twins at rest: each brother's newest page of 6, a divider between (20 and 14 items)");
            ui.twinPage[0] = 0; ui.twinPage[1] = 0;
            draw(state);
            g = p.at(4); left.clear(); right.clear();
            for (float[] q : g) (q[1] < 595 ? left : right).add(q);
            ok(left.size() == 6 && right.size() == 6 && near(middle(left), 395) && near(middle(right), 795) && near(left.get(0)[2], 384) && near(left.get(5)[2], 384 + 148),
                    "3 x 2 each once transforming, centred at x 395 and 795 from y 384, rows 148 apart");
            for (int k = 0; k < 2; k++) {
                Object[] head = p.sprite(k == 0 ? "head_jacob" : "head_esau", k == 0 ? 0 : 595, k == 0 ? 595 : 1240);
                String name = k == 0 ? "Jacob" : "Esau";
                Object[] t = p.find(name);
                float nw = TabItems.spacedWidth(sizes, Face.TITLE, 46, 2, name);
                ok(head != null && t != null && Math.abs(((Float) head[1] + (Float) t[1] + nw) / 2 - (k == 0 ? 395 : 795)) <= 1, name + "'s head and name are centred over his side");
            }
            ok(figures(195, 595).equals("2 6") && figures(595, 1000).equals("5") && p.at(2).isEmpty(),
                    "each brother's own forms under him, two shown, no item icons: " + figures(195, 595) + " / " + figures(595, 1000));
            ok(!p.plus(554, 844) && sideArrows("side_l", 0, 1240) == 1 && sideArrows("side_r", 0, 1240) == 0, "no \"+\": a left arrow for Jacob's third form, none for Esau");
            ok(ui.tap(210, 835) && ui.shelfFirst[0] == 2 && ui.shelfFirst[1] == 0, "his arrow moves only his shelf");
            draw(state);
            Object[] last = figures().get(0);
            ok(figures(195, 595).equals("0") && Math.abs((box(last)[0] + box(last)[2]) / 2 - 290) <= 1 && sideArrows("side_l", 0, 1240) == 1,
                    "his third form, alone, keeps the left column and the arrow");
            ok(ui.tap(210, 835) && ui.shelfFirst[0] == 0, "and round again");
            // paging: each his own, by the arrows either side of his name
            draw(state);
            Object[] jl = p.sprite("side_l", 200, 260), jr = p.sprite("side_r", 500, 580), el = p.sprite("side_l", 600, 660), er = p.sprite("side_r", 900, 960);
            ok(jl != null && jr != null && el != null && er != null && near((Float) jl[1], 235) && near((Float) jr[1], 534) && near((Float) el[1], 635)
                    && near((Float) er[1], 934) && near((Float) jr[2], 286) && ((Number) jr[3]).intValue() == 3, "3x side arrows 160 left and 139 right of each name");
            ok(near((Float) jl[4], TabItems.ARROW_DIM) && near((Float) jr[4], 1f) && p.sprite("arrow_up", 0, 1240) == null && p.sprite("arrow_down", 0, 1240) == null,
                    "first page: left dimmed, and no up or down arrows");
            ok(!ui.tap(245, 316) && ui.tap(544, 316) && ui.twinPage[0] == 1 && ui.twinPage[1] == 0, "Jacob's right arrow turns his page only");
            draw(state);
            ok(ui.tap(245, 316) && ui.twinPage[0] == 0, "and his left one turns it back");
            draw(state);
            ok(ui.scroll(1, 800) && ui.twinPage[1] == 1 && ui.twinPage[0] == 0 && ui.scroll(1, 300) && ui.twinPage[0] == 1, "a swipe turns the page of the side it began on");
            ui.twinPage[0] = 0; ui.twinPage[1] = 0;
            draw(state);
            // a tapped form: that brother and the panel
            float fx = 0, fy = 0;
            for (Object[] q : figures()) if (q[0].equals("form_5")) { fx = box(q)[0] + 20; fy = box(q)[3] - 20; }
            ok(ui.tap(fx, fy) && ui.formOpen == 5 && ui.formTwin == 1, "a tap on Esau's figure opens his form");
            draw(state);
            Object[] head = p.sprite("head_esau", 0, 650);
            ok(head != null && p.sprite("head_jacob", 0, 1240) == null && p.at(4).size() == 6 && near(middle(p.at(4)), 435) && p.at(3).size() == 4 && p.find("Spun") != null,
                    "Esau's head and 3 x 3 on the left, the panel on the right");
            boolean own = true;
            for (float[] q : p.at(3)) own &= (int) q[0] != 13 && (int) q[0] != 14;
            ok(own, "his Look for leaves out what he holds");
            ok(ui.scroll(1, 300) && ui.twinPage[1] == 1, "a swipe over his grid turns his page");
            ok(ui.tap(800, 600) && ui.formOpen == -1, "a tap on the panel closes back to both");
            ui.twinPage[0] = 0; ui.twinPage[1] = 0;
            draw(state);
            ok(p.at(4).size() == 12, "both again");
            // a tapped item
            ok(ui.tap(270, 450) && ui.detail && ui.selTwin == 0 && ui.sel == 0, "a tap on Jacob's first item opens it");
            draw(state);
            ok(p.sprite("head_jacob", 0, 650) != null && p.sprite("head_esau", 0, 1240) == null && panelIcon().size() == 1 && p.at(2).isEmpty()
                    && panelIcon().get(0)[1] >= TabItems.titleRight(sizes) + 6 && p.at(4).get(1)[4] == TabItems.FADE,
                    "Jacob and the item's panel, the others faded");
            ok(ui.tap(800, 600) && !ui.detail, "a tap on the panel closes it");
            ui.twinPage[0] = 0; ui.twinPage[1] = 0;
            draw(state);
            ok(ui.tap(830, 450) && ui.detail && ui.selTwin == 1, "a tap on Esau's item");
            draw(state);
            int sel = ui.sel;
            float x = 0, y = 0;
            for (float[] q : p.at(4)) if (q[4] == 1f && q[1] < 672) { x = q[1] + 60; y = q[2] + 60; }
            ok(ui.tap(x, y) && !ui.detail && ui.sel == sel, "a tap on the selected cell closes it too");
            // a new item jumps to that brother's newest, and a form that drops to zero closes
            ui.twinPage[0] = 0; ui.twinPage[1] = 0;
            draw(state);
            int[] ei2 = range(1, 19);
            draw(twins(jf, ji, ef, ei2));
            ok(ui.selTwin == 1 && ui.sel == -1 && ui.twinShown[1] == 3 && ui.twinShown[0] == 0, "a new item of Esau's jumps to his page, Jacob's stays");
            ui.formOpen = 5; ui.formTwin = 1;
            draw(twins(jf, ji, new int[0], ei2));
            ok(ui.formOpen == -1, "his form closes when its count drops to zero");
        }

        /** Jacob and Esau's shelf with none, one, two and more forms: the layout, the order each keeps, and the taps. */
        void twinShelves() throws Exception {
            int[] ji = range(20, 14), ei = range(1, 14);
            fresh();
            draw(twins(new int[0], ji, new int[0], ei));
            ok(figures().isEmpty() && sideArrows("side_l", 0, 1240) + sideArrows("side_r", 0, 1240) == 0, "no forms: no shelf");
            ui.twinPage[0] = 0; ui.twinPage[1] = 0;
            draw(twins(new int[0], ji, new int[]{5, 1}, ei));
            ok(p.at(4).size() == 9 + 6 && ui.twinPages[0] == 2 && ui.twinPages[1] == 3, "a brother with no form keeps 3 x 3; the transforming one has 6 a page");
            fresh();
            draw(twins(new int[]{3, 1}, ji, new int[]{15, 3, 13, 2}, ei));
            Object[] one = figures().get(0), name = p.find("Seraphim");
            ok(((Number) one[3]).intValue() == 3 && name != null && near((Float) name[1] - box(one)[2], 12) && box(one)[2] < 595,
                    "one form: a 3x figure, its name 12 px to the right");
            ok(p.find("Necromancer") != null && p.find("Stompy") != null && figures(595, 1000).equals("15 13"), "two forms: columns, Necromancer by name");
            ok(Math.abs((box(figures().get(1))[0] + box(figures().get(1))[2]) / 2 - 690) <= 1
                    && Math.abs((box(figures().get(2))[0] + box(figures().get(2))[2]) / 2 - 900) <= 1, "Esau's columns 105 either side of x 795");
            ui.twinPage[0] = 0;
            draw(twins(new int[]{3, 1}, ji, new int[]{15, 3, 13, 2}, ei));
            ok(p.at(4).size() == 6 + 2 && ui.tap(544, 316) && ui.twinPage[0] == 1 && ui.formOpen == -1, "Jacob's page of 6 (two rows) beside Esau's last, and his right arrow pages him");
            // more than two on each side: the arrows at the outer edges
            fresh();
            draw(twins(new int[]{3, 1, 0, 1, 7, 1}, ji, new int[]{15, 1, 13, 1, 2, 1}, ei));
            Object[] l = shelfArrow("side_l", 0, 1240), r = shelfArrow("side_r", 0, 1240);
            ok(l != null && r != null && near(box(l)[2], 395 - 172) && near(box(r)[0], 795 + 172) && near((box(l)[1] + box(l)[3]) / 2, 835),
                    "a sideways arrow 172 out from each brother's middle, centred on y 835");
            ui.twinPage[0] = 0;
            draw(twins(new int[]{3, 1, 0, 1, 7, 1}, ji, new int[]{15, 1, 13, 1, 2, 1}, ei));
            ok(ui.tap(544, 316) && ui.twinPage[0] == 1 && ui.formOpen == -1, "his name's arrow pages the grid with the shelf's arrows showing");
            ok(ui.tap(980, 835) && ui.shelfFirst[1] == 2 && ui.shelfFirst[0] == 0, "Esau's arrow pages his own");

            // the order each brother's forms first appeared in, kept apart from the other's
            fresh();
            draw(twins(new int[]{0, 1}, ji, new int[]{5, 1}, ei));
            draw(twins(new int[]{0, 1, 5, 2}, ji, new int[]{5, 1, 0, 2}, ei));
            ok(figures(195, 595).equals("0 5") && figures(595, 1000).equals("5 0"), "each brother keeps his own order: " + figures(195, 595) + " / " + figures(595, 1000));
            ok(ui.formOrderLast.isEmpty(), "and neither sets the order a lone character starts from");
            fresh();
            draw(twins(new int[]{5, 1, 0, 1}, ji, new int[0], ei));
            draw(twins(new int[]{5, 1, 0, 1}, ji, new int[]{0, 1, 5, 2}, ei));
            ok(figures(595, 1000).equals("5 0"), "Esau's first look does not start from Jacob's order: " + figures(595, 1000));
            // noted on every tab
            fresh();
            ui.tab = "map";
            Hud.draw(new Rec(art), twins(new int[]{0, 1}, ji, new int[0], ei), ui, w, 1000);
            draw(twins(new int[]{0, 1, 5, 2}, ji, new int[0], ei));
            ok(figures(195, 595).equals("0 5"), "the brothers' order is noted while another tab shows");

            // every form in every place on a brother's shelf: clear of each other, in his half, 20 px above the clock
            int bad = 0;
            for (int n = 1; n <= 3; n++) for (int start = 0; start < ALL.length; start++) {
                int[] f = new int[2 * n];
                for (int k = 0; k < n; k++) { f[2 * k] = ALL[(start + k * 7) % ALL.length]; f[2 * k + 1] = 3; }
                fresh();
                draw(twins(f, ji, f, ei));
                bad += overlapping(shelfBoxes(), 180, 1010);
            }
            ok(bad == 0, "the brothers' shelves: nothing overlaps or leaves x 180 to 1010, y 721 to 928 (" + bad + " bad)");
        }

        /** T178: the paging arrows stay 8 px clear of everything, and their taps cover no item, figure or other arrow. */
        void paging() throws Exception {
            int bad = 0, taps = 0, n = 0;
            int[] some = {0, 3, 5, 2, 2, 1}, many = range(1, 45), j = range(20, 30), e = range(60, 30);
            List<Json.J> states = new ArrayList<>();
            states.add(single(new int[0], many));
            states.add(single(some, many));
            states.add(tainted(new int[0]));
            states.add(tainted(some));
            states.add(twins(some, j, some, e));
            states.add(twins(some, j, new int[0], e));
            states.add(twins(new int[0], j, new int[0], e));
            for (Json.J state : states) for (boolean panel : new boolean[]{false, true}) {
                fresh();
                ui.detail = panel;
                ui.sel = 13;
                draw(state);
                List<float[]> solid = new ArrayList<>(), arrows = new ArrayList<>();
                for (float[] c : p.pics) if (c[3] >= 3) solid.add(new float[]{c[1], c[2], c[1] + 32 * c[3], c[2] + 32 * c[3]});
                for (Object[] q : p.sprites) {
                    String name = (String) q[0];
                    boolean turn = name.startsWith("side_") && (((Number) q[3]).intValue() == 4 ? !twinShelfArrow(q) : true);
                    if (turn) arrows.add(box(q));
                    else if (name.equals("arrow_up") || name.equals("arrow_down"))   // by the ink: 80 x 28, inside a 128 x 64 frame
                        arrows.add(new float[]{(Float) q[1] + 24, (Float) q[2] + 20, (Float) q[1] + 104, (Float) q[2] + 48});
                    else if (name.startsWith("form_") || name.startsWith("head_")) solid.add(box(q));
                }
                n += arrows.size();
                for (float[] a : arrows) {
                    if (a[0] < 196 || a[2] > 1010 || (panel && a[0] < TabItems.PANEL_DIVIDER_X && a[2] > TabItems.PANEL_DIVIDER_X - 11)) bad++;
                    for (float[] b : solid) if (a[0] < b[2] + 8 && b[0] < a[2] + 8 && a[1] < b[3] + 8 && b[1] < a[3] + 8) bad++;
                    for (Ui.Hit h : ui.hits) {
                        if (a[0] < h.x || a[2] > h.x + h.w || a[1] < h.y || a[3] > h.y + h.h) continue;
                        for (float[] b : solid) if (b[3] - b[1] > 80 && h.x < b[2] - 6 && b[0] + 6 < h.x + h.w && h.y < b[3] - 6 && b[1] + 6 < h.y + h.h) taps++;
                        for (float[] o : arrows) if (o != a && h.x < o[2] && o[0] < h.x + h.w && h.y < o[3] && o[1] < h.y + h.h) taps++;
                    }
                }
            }
            ok(n > 20 && bad == 0, "the paging arrows (" + n + " drawn) keep 8 px from items, figures and heads, inside the paper and left of the divider (" + bad + " bad)");
            ok(taps == 0, "their taps cover no item, figure or other arrow (" + taps + " bad)");
        }

        /** A brother's shelf arrow (T177): 4x, beside the figures at the bottom. */
        private static boolean twinShelfArrow(Object[] q) { return (Float) q[2] > 750; }

        @SuppressWarnings("unchecked")
        private Json.J tainted(int[] forms) throws Exception {
            Json.J state = single(forms);
            List<Object> slots = new ArrayList<>();
            for (int id = 1; id <= 30; id++) {
                Map<String, Object> it = new java.util.LinkedHashMap<>();
                it.put("id", (double) id);
                it.put("name", "#ITEM" + id);
                slots.add(it);
            }
            Map<String, Object> m = new HashMap<>();
            m.put("max", 30.0);
            m.put("items", slots);
            ((Map<String, Object>) state.get("players").at(0).raw()).put("slots", m);
            return state;
        }

        String figures(float x0, float x1) {
            StringBuilder b = new StringBuilder();
            for (Object[] q : figures()) if ((Float) q[1] >= x0 && (Float) q[1] < x1) b.append(((String) q[0]).substring(5)).append(' ');
            return b.toString().trim();
        }

        int sideArrows(String region, float x0, float x1) { return shelfArrow(region, x0, x1) == null ? 0 : 1; }

        /** A brother's shelf arrow (not the paging ones higher up). */
        Object[] shelfArrow(String region, float x0, float x1) {
            for (Object[] s : p.sprites) if (s[0].equals(region) && (Float) s[1] >= x0 && (Float) s[1] < x1 && twinShelfArrow(s)) return s;
            return null;
        }

        /** The figures, pips, side arrows and names at the bottom of the page. */
        List<float[]> shelfBoxes() {
            List<float[]> boxes = new ArrayList<>();
            for (Object[] q : p.sprites) if (((String) q[0]).startsWith("form_") || ((String) q[0]).startsWith("pip_") || ((String) q[0]).startsWith("side_") && twinShelfArrow(q)) boxes.add(box(q));
            for (Object[] t : p.texts) {
                float x = (Float) t[1], base = (Float) t[2], size = (Float) t[4];
                if (base > 750 && base < 940 && !t[0].equals(" ")) boxes.add(new float[]{x, base - size * 0.6f, x + sizes.width(Face.SMALL, size, (String) t[0]), base});
            }
            return boxes;
        }

        static int overlapping(List<float[]> boxes, float left, float right) {
            int bad = 0;
            for (int i = 0; i < boxes.size(); i++) {
                float[] a = boxes.get(i);
                if (a[0] < left || a[2] > right || a[1] < ItemForms.TALL_TOP - 3 || a[3] > 928) bad++;
                for (int j = 0; j < i; j++) {
                    float[] b = boxes.get(j);
                    if (a[0] < b[2] - 1 && b[0] < a[2] - 1 && a[1] < b[3] - 1 && b[1] < a[3] - 1) bad++;
                }
            }
            return bad;
        }

        static final int[] ALL = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 15};

        /** Every name fits, nothing on the shelf overlaps, and every form's panel stays inside its half. */
        void fits() throws Exception {
            // every form in every place: figures, pips and names clear of each other, the down arrow and the clock
            int bad = 0;
            for (int n = 1; n <= 5; n++) for (int start = 0; start < ALL.length; start++) {
                int[] forms = new int[2 * n];
                for (int k = 0; k < n; k++) { forms[2 * k] = ALL[(start + k * (n == 2 ? 7 : 3)) % ALL.length]; forms[2 * k + 1] = 3; }
                fresh();
                draw(single(forms, range(1, 45)));
                List<float[]> boxes = shelfBoxes();
                bad += overlapping(boxes, 225, 1010);
                if (n > 4) for (float[] a : boxes) if (a[2] > ItemForms.SHELF_PLUS_X && a[1] < ItemForms.SHELF_PLUS_Y + 33 && a[3] > ItemForms.SHELF_PLUS_Y) bad++;
            }
            ok(bad == 0, "the shelf: nothing overlaps or leaves x 225 to 1010, y 721 to 928 (" + bad + " bad)");

            boolean inside = true;
            for (int f = 0; f < 14; f++) {
                fresh();
                ui.formOpen = f;
                draw(single(new int[]{f, 1}, 1, 2));
                for (Object[] t : p.texts) if ((Float) t[1] > 650) inside &= (Float) t[1] + sizes.width(Face.SMALL, (Float) t[4], (String) t[0]) <= 1010 && (Float) t[2] <= 935;
                for (float[] q : p.pics) if (q[1] > 650) inside &= q[1] >= 660 && q[2] + 32 * q[3] <= 935;
            }
            ok(inside, "every form's panel stays right of the divider, above the time line, inside the paper");
        }

        /** Three items that count toward a form, if the game has that many. */
        private static int[] holding(Json.J unlocks, int form) {
            List<Integer> ids = new ArrayList<>();
            for (int id = 1; id < 800 && ids.size() < 3; id++)
                for (Json.J f : unlocks.get("items").get(String.valueOf(id)).get("f").items()) if (f.integer(-1) == form) { ids.add(id); break; }
            int[] out = new int[ids.size()];
            for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
            return out;
        }
    }
}
