package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * The transformations on the Items tab: the shelf under the grid and the panel for a tapped one (what is held, and what to look
 * for). One player's shelf (T176) is Isaac in each form's costume with three pips and the name: one big, two side by side, three
 * or four in columns, "+" for the next four. Jacob and Esau keep the chips (T134: the name, the items held toward it, and "N/3"
 * when fewer icons than the count). A form shows once its count is above zero.
 */
final class ItemForms {
    private ItemForms() {}

    static final float TRACK = 0.6f;
    // the "+" (TabNotes' old stepped one): x, y, width, height of its blocks; 33 x 33
    static final int[][] PLUS = {{12, 0, 6, 3}, {12, 3, 9, 6}, {12, 9, 15, 3}, {0, 12, 33, 6}, {3, 18, 18, 3}, {12, 21, 9, 6}, {12, 27, 6, 3}};
    static final float PLUS_W = 33;
    static final int LOOK_SHOWN = 4;
    // the panel's lettering, at the mock-ups' sizes: the count, then "Look for" and its names
    static final float COUNT_SIZE = 46, LOOK_SIZE = TabNotes.SMALL_SIZE;
    static final float PANEL_CX = (TabItems.PANEL_X + TabItems.PANEL_X1) / 2, PANEL_NAME_W = 308;
    static final float COUNT_Y = 381, HELD_Y = 367, HELD_STEP = 56, LOOK_Y = 457, ENTRY_Y = 505, ENTRY_STEP = 106, ENTRY_NAME_DX = 106, ENTRY_NAME_W = 180;

    /** A form's name, and the items held toward it (up to three). */
    static final class Chip {
        final List<Integer> icons;
        final String name;
        Chip(Json.J unlocks, Json.J player, int form) {
            List<Integer> held = TabNotes.heldFor(unlocks, player, form);
            icons = held.subList(0, Math.min(held.size(), TabNotes.FULL));
            name = TabNotes.formName(form);
        }
    }

    // ---- one player's shelf (T176) ----
    static final int SHELF_SHOWN = 4;
    static final float SHELF_CX = TabItems.WIDE_CX, SHELF_W = 765;          // the columns share x 230 to 995
    static final float HIT_TOP = 730, HIT_BOTTOM = 930;                     // from under the down arrow to the time line
    static final float TALL_TOP = 724;                                      // a tall figure's top: 8 px under the arrow's ink
    static final float FEET_LOWEST = 926;                                   // 20 px above the run timer's ink, even if a head then passes TALL_TOP
    static final float BIG_BOTTOM = 912, PAIR_BOTTOM = 905, COL_BOTTOM = 839;   // the figures' feet
    static final float PAIR_APART = 392, PAIR_ROOM = 380, NAME_GAP = 18;
    static final float COL_PIPS_Y = 867.5f, COL_NAME_Y = 894, COL_NAME_SIZE = 38, COL_NAME_PAD = 9;
    static final float PIP_PITCH = 11.5f;                                   // from one pip to the next, per zoom step
    static final float SHELF_PLUS_X = 972, SHELF_PLUS_Y = 800;
    static final float FAINT = 0.35f;                                       // a form not yet taken
    static final float EVEN = 12;                                           // figure to pips to name, ink to ink (T177)
    static final float PIPS_H = 44;                                         // the pips' height beside a large figure

    // ---- Jacob and Esau (T177): each the same shelf in his own half, centred under his down arrow ----
    static final int TWIN_SHOWN = 2;
    static final float TWIN_APART = 210, TWIN_NAME_W = 174, TWIN_ROOM = 380;  // between the columns; a name clear of the divider; the lone form's row
    static final float TWIN_FIG_W = 105, TWIN_NAME_SIZE = 46;
    static final float TWIN_HIT_TOP = 748, TWIN_ONE_HIT_TOP = 780;           // under the grid; under the arrow, which a lone form sits below
    static final float ARROW_HIT_HALF = 48;                                  // the columns' hits leave the down arrow this much each way
    static final float SIDE_OUT = 172, SIDE_Y = 835, SIDE_HIT_IN = 164, SIDE_HIT_W = 48;

    /**
     * The forms in the order each first appeared in this run (a form that drops to zero leaves). Kept per character, a new one
     * starting from the last one's (Lazarus rising keeps the order; Tainted Lazarus's two sides each have their own after). With
     * nothing remembered, after a restart, TabNotes.rows' order. Jacob and Esau are two players: each keeps his own order.
     */
    static List<Integer> ordered(Ui ui, Json.J player) {
        List<Integer> now = TabNotes.rows(player.get("forms"));
        int type = player.get("type").integer();
        List<Integer> order = ui.formOrder.get(type);
        boolean brother = player.get("twin").exists();
        if (order == null) {
            order = brother ? new ArrayList<>() : new ArrayList<>(ui.formOrderLast);
            ui.formOrder.put(type, order);
        }
        order.retainAll(now);
        for (Integer f : now) if (!order.contains(f)) order.add(f);
        if (!brother) ui.formOrderLast = order;
        return order;
    }

    static void shelf(Hud h, Json.J player, List<Integer> forms) {
        if (forms.isEmpty()) return;
        Ui ui = h.ui();
        int first = ui.shelfFirst[0];
        if (first >= forms.size() || first % SHELF_SHOWN != 0) first = 0;
        ui.shelfFirst[0] = first;
        int n = Math.min(SHELF_SHOWN, forms.size() - first);
        boolean more = forms.size() > SHELF_SHOWN;   // then every page is in columns, so it keeps its size while paging
        for (int k = 0; k < n; k++) {
            int form = forms.get(first + k);
            if (!more && n <= 2) large(h, player, form, k, n);
            else {
                int slots = more ? SHELF_SHOWN : n;
                float w = SHELF_W / slots, cx = Math.round(SHELF_CX + (k - (n - 1) / 2f) * w);
                column(h, player, form, cx, w - COL_NAME_PAD);
                float right = cx + w / 2 - 2;
                hit(h, form, 0, cx - w / 2 + 2, more ? Math.min(right, SHELF_PLUS_X - 8) : right, HIT_TOP);
            }
        }
        if (!more) return;
        for (int[] b : PLUS) h.p().rect(SHELF_PLUS_X + b[0], SHELF_PLUS_Y + b[1], b[2], b[3], Style.INK_3);
        final int next = first + SHELF_SHOWN >= forms.size() ? 0 : first + SHELF_SHOWN;
        ui.hit(Hud.MX + SHELF_PLUS_X - 8, Hud.MY + SHELF_PLUS_Y - 24, PLUS_W + 24, PLUS_W + 48, () -> ui.shelfFirst[0] = next);
    }

    /** One of one or two forms: the figure, with the name and pips to its right. */
    private static void large(Hud h, Json.J player, int form, int k, int n) {
        Painter p = h.p();
        boolean one = n == 1;
        float figW = one ? 180 : 140, size = one ? 68 : 48, pipsW = one ? 140 : 132;
        String name = TabNotes.formName(form);
        float nameW = TabItems.spacedWidth(p, Face.SMALL, size, TRACK, name);
        float room = one ? 2 * PAIR_ROOM : PAIR_ROOM;
        if (figW + NAME_GAP + nameW > room) {   // a long name shrinks to fit
            size *= (room - figW - NAME_GAP) / nameW;
            nameW = room - figW - NAME_GAP;
        }
        float block = figW + NAME_GAP + Math.max(nameW, pipsW);
        float cx = one ? SHELF_CX : SHELF_CX + (k - 0.5f) * PAIR_APART;
        float x = Math.round(cx - block / 2);
        beside(h, player, form, x, figW, one ? 5 : 4, one ? BIG_BOTTOM : PAIR_BOTTOM, name, size);
        hit(h, form, 0, x, x + block, HIT_TOP);
    }

    /** The figure in a slot figW wide at x, then EVEN to its right the name over the pips, EVEN apart and centred on the figure. */
    private static void beside(Hud h, Json.J player, int form, float x, float figW, int zoom, float bottom, String name, float size) {
        int[] s = h.p().size("form_" + form);
        float figure = s == null ? figW : s[0] * zoom, height = s == null ? 0 : s[1] * zoom;
        float inkTop = Math.round(size * 0.045f), inkH = Math.round(size * 0.72f);   // the small hand face's capitals
        float textX = x + (figW + figure) / 2 + EVEN;
        float y = Math.round(feet(bottom, height) - height / 2 - (inkH + EVEN + PIPS_H) / 2);
        figure(h, player, form, x + figW / 2, bottom, zoom);
        TabItems.spaced(h, Face.SMALL, size, TRACK, size, name, textX, y - inkTop);
        pips(h, player, form, textX, y + inkH + EVEN + PIPS_H / 2, 4);
    }

    /** A form in a column, centred on cx: the figure over its pips and name; a name wider than nameRoom shrinks. */
    private static void column(Hud h, Json.J player, int form, float cx, float nameRoom) {
        figure(h, player, form, cx, COL_BOTTOM, 3);
        pips(h, player, form, cx - 48, COL_PIPS_Y, 3);
        String name = TabNotes.formName(form);
        float size = COL_NAME_SIZE, nameW = TabItems.spacedWidth(h.p(), Face.SMALL, size, TRACK, name);
        if (nameW > nameRoom) {
            size *= nameRoom / nameW;
            nameW = nameRoom;
        }
        // a shrunk name keeps its gap under the pips
        TabItems.spaced(h, Face.SMALL, size, TRACK, size, name, Math.round(cx - nameW / 2), COL_NAME_Y - (COL_NAME_SIZE - size) * 0.35f);
    }

    /** Where a figure's feet go: at bottom, lower for one so tall that its head would pass TALL_TOP, never below FEET_LOWEST. */
    private static float feet(float bottom, float height) { return Math.min(FEET_LOWEST, Math.max(bottom, TALL_TOP + height)); }

    /** Isaac in the form's costume, feet at bottom (see feet). */
    private static void figure(Hud h, Json.J player, int form, float cx, float bottom, int zoom) {
        String region = "form_" + form;
        int[] s = h.p().size(region);
        if (s == null) return;
        h.p().sprite(region, Math.round(cx - s[0] * zoom / 2f), feet(bottom, s[1] * zoom) - s[1] * zoom, zoom, full(player, form) ? 1f : FAINT);
    }

    /** The three pips from x, their middles at cy: filled ones up to the count, all gold once taken. */
    private static void pips(Hud h, Json.J player, int form, float x, float cy, int zoom) {
        int count = player.get("forms").at(form).integer();
        for (int i = 0; i < TabNotes.FULL; i++) {
            String region = full(player, form) ? "pip_done" : i < count ? "pip_filled" : "pip_empty";
            int[] s = h.p().size(region);
            if (s != null) h.p().sprite(region, x + (int) (i * PIP_PITCH * zoom), (float) Math.floor(cy - s[1] * zoom / 2f), zoom, 1f);
        }
    }

    private static boolean full(Json.J player, int form) { return player.get("forms").at(form).integer() >= TabNotes.FULL; }

    private static void hit(Hud h, int form, int twin, float x0, float x1, float top) {
        final Ui ui = h.ui();
        ui.hit(Hud.MX + x0, Hud.MY + top, x1 - x0, HIT_BOTTOM - top, () -> open(ui, form, twin));
    }

    private static void open(Ui ui, int form, int twin) {
        ui.formOpen = form;
        ui.formTwin = twin;
        ui.detail = false;
        ui.itemsPage = -1;
        ui.detailScroll = 0;
    }

    /**
     * A brother's shelf, centred on his half: one form large with its name and pips beside it, else two columns; with more
     * than two, a sideways arrow at his outer edge shows the next two, and round.
     */
    static void twinShelf(Hud h, Json.J player, int twin) {
        Ui ui = h.ui();
        List<Integer> forms = ordered(ui, player);
        if (forms.isEmpty()) return;
        float cx = TabItems.TWIN_CX[twin];
        int first = ui.shelfFirst[twin];
        if (first >= forms.size() || first % TWIN_SHOWN != 0) first = 0;
        ui.shelfFirst[twin] = first;
        if (forms.size() == 1) {
            int form = forms.get(0);
            String name = TabNotes.formName(form);
            float size = TWIN_NAME_SIZE, nameW = TabItems.spacedWidth(h.p(), Face.SMALL, size, TRACK, name);
            float most = TWIN_ROOM - TWIN_FIG_W - EVEN;
            if (nameW > most) {
                size *= most / nameW;
                nameW = most;
            }
            float block = TWIN_FIG_W + EVEN + Math.max(nameW, 132), x = Math.round(cx - block / 2);
            beside(h, player, form, x, TWIN_FIG_W, 3, PAIR_BOTTOM, name, size);
            hit(h, form, twin, x, x + block, TWIN_ONE_HIT_TOP);
            return;
        }
        for (int k = 0; k < TWIN_SHOWN && first + k < forms.size(); k++) {   // a last page of one keeps the left column
            int form = forms.get(first + k);
            float col = Math.round(cx + (k - 0.5f) * TWIN_APART);
            column(h, player, form, col, TWIN_NAME_W);
            if (k == 0) hit(h, form, twin, col - TWIN_APART / 2 + 2, cx - ARROW_HIT_HALF, TWIN_HIT_TOP);
            else hit(h, form, twin, cx + ARROW_HIT_HALF, col + TWIN_APART / 2 - 2, TWIN_HIT_TOP);
        }
        if (forms.size() <= TWIN_SHOWN) return;
        String arrow = twin == 0 ? "side_l" : "side_r";
        int[] s = h.p().size(arrow);
        if (s == null) return;   // an art bundle from before T177
        h.p().sprite(arrow, twin == 0 ? cx - SIDE_OUT - s[0] * 4 : cx + SIDE_OUT, SIDE_Y - s[1] * 2, 4, 1f);
        final int next = first + TWIN_SHOWN >= forms.size() ? 0 : first + TWIN_SHOWN;
        // after the columns, so it wins where their hits run under it
        ui.hit(Hud.MX + (twin == 0 ? cx - SIDE_HIT_IN - SIDE_HIT_W : cx + SIDE_HIT_IN), Hud.MY + TWIN_HIT_TOP, SIDE_HIT_W, HIT_BOTTOM - TWIN_HIT_TOP,
                () -> ui.shelfFirst[twin] = next);
    }

    /** What to look for toward a form, hiding what the player can't have seen: items the save hasn't collected or unlocked. */
    static LookFor.Result lookFor(Painter p, Json.J s, Json.J player, int form) {
        Set<Integer> held = new HashSet<>();
        for (Json.J it : player.get("items").items()) held.add(it.get("id").integer());
        // items the save hasn't collected yet are hidden: only those the mod has said so for are known to be
        final Set<Integer> unknown = new HashSet<>();
        for (Json.J ped : s.get("room").get("pedestals").items()) if (ped.get("known").exists() && !ped.get("known").bool()) unknown.add(ped.get("id").integer());
        for (Json.J it : s.get("map").get("items").items()) if (it.get("known").exists() && !it.get("known").bool()) unknown.add(it.get("id").integer());
        IntPredicate hasSprite = id -> p.pictureBounds("items", id) != null;
        IntPredicate known = id -> !unknown.contains(id);
        String ach = s.get("progress").exists() ? s.get("progress").get("achievements").str("") : null;   // null: older mod, nothing hidden
        return LookFor.of(GameData.unlocks(p), GameData.pools(p), form, player.get("forms").at(form).integer(), held,
                player.get("type").integer(), s.get("run").get("difficulty").integer(), hasSprite, known, LOOK_SHOWN, ach);
    }

    /** The tapped form's panel, right of the divider, centred: its name, "N of 3" with the items held, then up to four to look for. */
    static void panel(Hud h, Json.J s, Json.J player, int form) {
        Painter p = h.p();
        Chip c = new Chip(GameData.unlocks(p), player, form);
        float w = TabItems.spacedWidth(p, Face.TITLE, TabItems.NAME_SIZE, TabItems.NAME_TRACK, c.name);
        float k = Math.min(1, PANEL_NAME_W / w);   // a long name shrinks to one line
        centred(h, Face.TITLE, TabItems.NAME_SIZE * k, TabItems.NAME_TRACK * k, c.name, PANEL_CX, TabItems.NAME_TOP - 10 + (1 - k) * 24, Style.INK_1);

        String count = Math.min(player.get("forms").at(form).integer(), TabNotes.FULL) + " of " + TabNotes.FULL;
        float cw = TabItems.spacedWidth(p, Face.SMALL, COUNT_SIZE, TRACK, count);
        float x = Math.round(PANEL_CX - (cw + (c.icons.isEmpty() ? 0 : 16 + c.icons.size() * HELD_STEP)) / 2);
        TabItems.spaced(h, Face.SMALL, COUNT_SIZE, TRACK, COUNT_SIZE, count, x, COUNT_Y, Style.INK_3);
        x += cw + 16;
        for (int id : c.icons) { h.itemCell("items", id, x, HELD_Y, 2, 1f); x += HELD_STEP; }

        List<Integer> ids = lookFor(p, s, player, form).ids;
        if (ids.isEmpty()) return;
        centred(h, Face.SMALL, LOOK_SIZE, 0, "Look for", PANEL_CX, LOOK_Y, Style.INK_3);
        float widest = 0;
        for (int id : ids) for (String l : nameLines(h, id)) widest = Math.max(widest, TabItems.spacedWidth(p, Face.SMALL, LOOK_SIZE, 0, l));
        float left = Math.round(PANEL_CX - (ENTRY_NAME_DX + widest) / 2);
        float y = ENTRY_Y;
        for (int id : ids) {
            h.itemCell("items", id, left, y, 3, 1f);
            float ty = y + 8;
            for (String l : nameLines(h, id)) { TabItems.spaced(h, Face.SMALL, LOOK_SIZE, 0, 34, l, left + ENTRY_NAME_DX, ty); ty += 34; }
            float px = left + ENTRY_NAME_DX;
            for (String r : GameData.itemPools(p, id)) {
                int[] sz = p.size(r);
                p.sprite(r, px, ty + 2, 3, 1f);
                px += sz[0] * 3 + 8;
            }
            y += ENTRY_STEP;
        }
    }

    private static List<String> nameLines(Hud h, int id) {
        return TabItems.wrapSpaced(h.p(), Face.SMALL, LOOK_SIZE, 0, h.words().itemName(id), ENTRY_NAME_W);
    }

    private static void centred(Hud h, Face f, float size, float track, String text, float cx, float top, int color) {
        TabItems.spaced(h, f, size, track, size, text, Math.round(cx - TabItems.spacedWidth(h.p(), f, size, track, text) / 2), top, color);
    }
}
