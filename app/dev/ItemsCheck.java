package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * T69: the Items tab's pages and selection. Page counts and bounds (20 a page at 5 wide, 12 at 3 wide), that the
 * selected item stays on screen when the grid reflows either way, and that the description's scroll stays inside its
 * range. Given the art bundle and a mock state.json it also drives the drawn page: a tap on a cell opens the panel
 * (3 wide) and again closes it, the arrows page and are dimmed (no tap target) at the ends, a swipe pages over the
 * grid and scrolls over the panel, and a new item jumps to it.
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
        if (a.length > 1) drawn(new File(a[0]), a[1]);
        else System.out.println("skip the drawn page (give the art bundle and a mock state.json)");
        System.out.println(bad == 0 ? "ItemsCheck: all passed" : "ItemsCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static void sizes() {
        ok(TabItems.perPage(false) == 20 && TabItems.perPage(true) == 12, "20 a page at 5 x 4, 12 at 3 x 4");
        int[][] want = {{0, 1, 1}, {1, 1, 1}, {12, 1, 1}, {13, 1, 2}, {20, 1, 2}, {21, 2, 2}, {24, 2, 2}, {25, 2, 3}, {40, 2, 4}, {41, 3, 4}};
        for (int[] w : want)
            ok(TabItems.pageCount(w[0], false) == w[1] && TabItems.pageCount(w[0], true) == w[2],
                    w[0] + " items: " + w[1] + " pages at 5 wide, " + w[2] + " at 3 wide");
        ok(TabItems.pageOf(19, false) == 0 && TabItems.pageOf(20, false) == 1 && TabItems.pageOf(11, true) == 0 && TabItems.pageOf(12, true) == 1, "page boundaries");
        ok(TabItems.shownPage(-1, 44, 45, false) == 2 && TabItems.shownPage(0, 44, 45, false) == 0, "-1 is the selected item's page, a chosen page is kept");
        ok(TabItems.shownPage(9, 3, 45, false) == 2 && TabItems.shownPage(5, 3, 8, true) == 0, "a page past the end is held at the last");
        ok(TabItems.shownPage(-1, -1, 0, false) == 0, "no items: page 0");
    }

    /** For every count and every selection: the page after a reflow (chosen page reset to -1) holds the selected item; every page of 1..100 items is inside its range. */
    private static void reflow() {
        int worst = 0, checked = 0;
        for (int n = 1; n <= 100; n++) {
            for (int sel = 0; sel < n; sel++) {
                for (boolean detail : new boolean[]{false, true}) {
                    int page = TabItems.shownPage(-1, sel, n, detail), per = TabItems.perPage(detail);
                    checked++;
                    if (sel < page * per || sel >= (page + 1) * per || page < 0 || page >= TabItems.pageCount(n, detail)) worst++;
                }
            }
        }
        ok(worst == 0, "the selected item is on the page shown after a reflow, either way (" + checked + " cases, " + worst + " off)");
    }

    private static void drawn(File art, String stateFile) throws Exception {
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Words w = new Words(new HashMap<String, String>(), items);
        Json.J state = withItems(stateFile, 45);
        Ui ui = new Ui();
        ui.firstDone = true;
        draw(art, state, ui, w);
        ok(ui.itemsPaged && ui.itemsPages == 3 && ui.itemsPageShown == 2, "45 items, nothing chosen: 3 pages, the newest's (the last) showing");
        // arrows: the last page's down arrow has no target, the up arrow turns back one page
        float cx = 595;
        ok(!tap(ui, cx, 840), "last page: the dimmed down arrow does nothing");
        ok(tap(ui, cx, 290) && ui.itemsPage == 1, "up arrow: page 2");
        draw(art, state, ui, w);
        ok(ui.itemsPageShown == 1, "page 2 drawn");
        ok(tap(ui, cx, 290) && ui.itemsPage == 0, "up arrow: page 1");
        draw(art, state, ui, w);
        ok(!tap(ui, cx, 290), "first page: the dimmed up arrow does nothing");
        ok(tap(ui, cx, 840) && ui.itemsPage == 1, "down arrow: page 2");
        // a swipe pages too
        draw(art, state, ui, w);
        ok(ui.scroll(1) && ui.itemsPage == 2, "swipe up: the next page");
        draw(art, state, ui, w);
        ok(!ui.scroll(1), "swipe up on the last page: nothing");
        ok(ui.scroll(-1) && ui.itemsPage == 1, "swipe down: the page before");
        // tap the first cell on this page (item 20 of 45; index 20): the panel opens, the grid reflows to 3 wide, the item stays on screen
        draw(art, state, ui, w);
        ok(tap(ui, 283 + 60, TabItems.TOP + 60) && ui.detail && ui.sel == 20, "a tap on a cell selects it and opens the panel");
        draw(art, state, ui, w);
        ok(ui.itemsPages == 4 && ui.itemsPageShown == 1, "3 wide: 4 pages, and item 20 (index 20) is on page 2 (12 a page)");
        ok(ui.itemsPageShown == TabItems.pageOf(20, true), "the shown page holds the selected item");
        // 3 wide: the second cell of the first row; the panel stays open, the selection moves
        float left = Math.round(TabItems.NARROW_CX - ((TabItems.NARROW_COLS - 1) * TabItems.STEP + TabItems.FRAME) / 2f);
        int second = ui.itemsPageShown * 12 + 1;   // the page's second cell
        ok(tap(ui, left + TabItems.STEP + 60, TabItems.TOP + 60) && ui.detail && ui.sel == second, "a tap on another cell moves the selection, the panel stays");
        draw(art, state, ui, w);
        // a tap on the selected cell closes the panel and the grid goes back to 5 wide, with the item on screen
        ok(tap(ui, left + TabItems.STEP + 60, TabItems.TOP + 60) && !ui.detail && ui.sel == second, "a tap on the selected cell closes the panel");
        draw(art, state, ui, w);
        ok(ui.itemsPages == 3 && ui.itemsPageShown == TabItems.pageOf(second, false), "5 wide again, on the selected item's page");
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
        // a new item: back to the newest, on its page
        ui.itemsPage = 0;
        ui.sel = 0;
        Json.J more = withItems(stateFile, 46);
        draw(art, more, ui, w);
        ok(ui.sel == -1 && ui.itemsPageShown == TabItems.pageOf(45, true), "a new item jumps to it and its page");
        // few items: one page, both arrows dimmed, no target
        Json.J few = withItems(stateFile, 8);
        Ui u2 = new Ui();
        u2.firstDone = true;
        draw(art, few, u2, w);
        ok(u2.itemsPages == 1 && !tap(u2, cx, 290) && !tap(u2, cx, 840), "8 items: one page, both arrows dimmed");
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
}
