package io.github.seandettmann.schoolbag.core;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * The transformations on the Items tab (T134): a shelf of chips under the grid (the name, the items held toward it, and "N/3"
 * when fewer icons than the count: pills, trinkets, Stompy and Adult), and the panel for a tapped one (what is held, and what
 * to look for). A form shows once its count is above zero, in TabNotes.rows' order.
 */
final class ItemForms {
    private ItemForms() {}

    static final float SHELF_TOP = 752, TWIN_SHELF_TOP = 790, LINE_STEP = 74, PLUS_DY = 54;   // the "+" sits halfway down two lines
    static final float SHELF_CX = TabItems.WIDE_CX, SHELF_ROOM = TabItems.PANEL_X1 - 230;   // the content's width, x 230 to 960
    static final float TWIN_ROOM = 390;                                             // a brother's column at rest, centred on it
    static final int PER_LINE = 2, SHELF_SHOWN = 4, TWIN_SHOWN = 2;
    static final float GAP = 64, MIN_GAP = 24, NAME_TO_ICON = 10, ICON_END = 56;    // between chips; the last icon's share of its 64 px frame
    static final float TRACK = 0.6f;
    // {lettering size, icons' step}: the first that fits every line shown; long names with three icons take the later ones
    static final float[][] FITS = {{46, 48}, {38, 48}, {38, 40}, {38, 36}};
    // the "+" (TabNotes' old stepped one): x, y, width, height of its blocks; 33 x 33
    static final int[][] PLUS = {{12, 0, 6, 3}, {12, 3, 9, 6}, {12, 9, 15, 3}, {0, 12, 33, 6}, {3, 18, 18, 3}, {12, 21, 9, 6}, {12, 27, 6, 3}};
    static final float PLUS_W = 33, PLUS_X = 972, TWIN_PLUS_GAP = 8, TWIN_PLUS_ROOM = 45;
    static final int LOOK_SHOWN = 4;
    // the panel's lettering, at the mock-ups' sizes: the count, then "Look for" and its names
    static final float COUNT_SIZE = 46, LOOK_SIZE = TabNotes.SMALL_SIZE;
    static final float PANEL_CX = (TabItems.PANEL_X + TabItems.PANEL_X1) / 2, PANEL_NAME_W = 308;
    static final float COUNT_Y = 381, HELD_Y = 367, HELD_STEP = 56, LOOK_Y = 457, ENTRY_Y = 505, ENTRY_STEP = 106, ENTRY_NAME_DX = 106, ENTRY_NAME_W = 180;

    /** One form on a shelf. */
    static final class Chip {
        final int form;
        final List<Integer> icons;
        final String name, count;   // count: "N/3", or null when the icons say it
        Chip(Json.J unlocks, Json.J player, int form) {
            this.form = form;
            List<Integer> held = TabNotes.heldFor(unlocks, player, form);
            icons = held.subList(0, Math.min(held.size(), TabNotes.FULL));
            name = TabNotes.formName(form);
            int n = Math.min(player.get("forms").at(form).integer(), TabNotes.FULL);
            count = icons.size() < n ? n + "/" + TabNotes.FULL : null;
        }

        float width(Painter p, float[] fit) {
            float w = TabItems.spacedWidth(p, Face.SMALL, fit[0], TRACK, name);
            if (!icons.isEmpty()) w += NAME_TO_ICON + (icons.size() - 1) * fit[1] + ICON_END;
            if (count != null) w += (icons.isEmpty() ? 2 * NAME_TO_ICON : NAME_TO_ICON) + TabItems.spacedWidth(p, Face.SMALL, fit[0], TRACK, count);
            return w;
        }
    }

    /** One player's shelf: up to two centred lines of two, and "+" for the next four. */
    static void shelf(Hud h, Json.J player, List<Integer> forms) {
        lines(h, player, forms, 0, SHELF_CX, SHELF_ROOM, SHELF_TOP, PER_LINE, SHELF_SHOWN, PLUS_X);
    }

    /** A brother's shelf: one form a line, two shown, "+" for the rest (which moves the lines left to make room). */
    static void twinShelf(Hud h, Json.J player, int twin) {
        List<Integer> forms = TabNotes.rows(player.get("forms"));
        boolean more = forms.size() > TWIN_SHOWN;
        float cx = TabItems.TWIN_CX[twin], half = TWIN_ROOM / 2;
        float right = twin == 0 ? TabItems.WIDE_CX - TWIN_PLUS_GAP : TabItems.PANEL_X1 + 26;
        lines(h, player, forms, twin, more ? cx - TWIN_PLUS_ROOM / 2 : cx, more ? 2 * half - TWIN_PLUS_ROOM : 2 * half,
                TWIN_SHELF_TOP, 1, TWIN_SHOWN, right - PLUS_W);
    }

    private static void lines(Hud h, Json.J player, List<Integer> forms, int twin, float cx, float room, float top, int perLine, int shown, float plusX) {
        if (forms.isEmpty()) return;
        Painter p = h.p();
        Ui ui = h.ui();
        Json.J unlocks = GameData.unlocks(p);
        int first = ui.shelfFirst[twin];
        if (first >= forms.size() || first % shown != 0) first = 0;
        ui.shelfFirst[twin] = first;
        Chip[] chips = new Chip[Math.min(shown, forms.size() - first)];
        for (int i = 0; i < chips.length; i++) chips[i] = new Chip(unlocks, player, forms.get(first + i));
        float[] fit = fit(p, chips, perLine, room);
        for (int a = 0; a < chips.length; a += perLine) {
            int b = Math.min(chips.length, a + perLine);
            float sum = 0;
            for (int k = a; k < b; k++) sum += chips[k].width(p, fit);
            float gap = b - a > 1 ? Math.max(MIN_GAP, Math.min(GAP, room - sum)) : 0;
            float x = Math.round(cx - (sum + gap * (b - a - 1)) / 2), y = top + (a / perLine) * LINE_STEP;
            for (int k = a; k < b; k++) {
                chip(h, chips[k], fit, x, y);
                float w = chips[k].width(p, fit);
                final int form = chips[k].form;
                ui.hit(Hud.MX + x - 8, Hud.MY + y - 4, w + 16, LINE_STEP - 2, () -> {
                    ui.formOpen = form;
                    ui.formTwin = twin;
                    ui.detail = false;
                    ui.itemsPage = -1;
                    ui.detailScroll = 0;
                });
                x += w + gap;
            }
        }
        if (forms.size() <= shown) return;
        float py = top + PLUS_DY;
        for (int[] b : PLUS) p.rect(plusX + b[0], py + b[1], b[2], b[3], Style.INK_3);
        final int next = first + shown >= forms.size() ? 0 : first + shown;
        ui.hit(Hud.MX + plusX - 8, Hud.MY + py - 24, PLUS_W + 24, PLUS_W + 48, () -> ui.shelfFirst[twin] = next);
    }

    /** The first fit in which every line of chips stays inside the room (the last if none does). */
    static float[] fit(Painter p, Chip[] chips, int perLine, float room) {
        for (float[] fit : FITS) {
            boolean ok = true;
            for (int a = 0; a < chips.length; a += perLine) {
                float w = -MIN_GAP;
                for (int k = a; k < Math.min(chips.length, a + perLine); k++) w += chips[k].width(p, fit) + MIN_GAP;
                ok &= w <= room;
            }
            if (ok) return fit;
        }
        return FITS[FITS.length - 1];
    }

    private static void chip(Hud h, Chip c, float[] fit, float x, float y) {
        float size = fit[0], step = fit[1], textY = y + 12 + (FITS[0][0] - size) / 2;
        TabItems.spaced(h, Face.SMALL, size, TRACK, size, c.name, x, textY);
        x += TabItems.spacedWidth(h.p(), Face.SMALL, size, TRACK, c.name) + NAME_TO_ICON;
        for (int i = 0; i < c.icons.size(); i++) h.itemCell("items", c.icons.get(i), x + i * step, y, 2, 1f);
        if (c.count != null) {
            x += c.icons.isEmpty() ? NAME_TO_ICON : (c.icons.size() - 1) * step + ICON_END + NAME_TO_ICON;
            TabItems.spaced(h, Face.SMALL, size, TRACK, size, c.count, x, textY, Style.INK_3);
        }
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
