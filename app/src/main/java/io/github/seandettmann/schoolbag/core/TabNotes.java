package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * The Notes tab (T74, layout F2): "Transformations", one row per transformation the player has started (its name and
 * "N of 3", the items held toward it, and on the right what to look for), then the time line. Plain information on the
 * parchment: no boxes or lines. A tap on a Look-for icon shows that item's name and pools under the row.
 * T75: three rows show at a time; with more, the game's pause-menu arrows above and below the rows scroll one row.
 * The block under the rows (y 730 to 880) is kept free for the Next goal (tickets N2 and M1): nothing draws there yet.
 */
final class TabNotes {
    private TabNotes() {}

    // the page's coordinates (the mock-up's, notes2_F2m.png): content inside x 230 to 960, y 280 to 880
    static final float ROW_TOP = 280, ROW_STEP = 148;
    static final int SHOWN = 3;                                     // rows in view (T75); the Next goal's block (730 to 880) stays free
    // the pause menu's arrows at 4x (a 128 x 64 frame, ink 80 x 28 and 20 down in it), centred on the content (x 230 to 960) as the Items tab's are on its grid:
    // the up arrow's ink (270 to 298) ends 2 above the first row's pictures (300), the down arrow's (700 to 728) starts 8 under the last row's (692)
    static final float ARROW_CX = 595, ARROW_UP_Y = 250, ARROW_DOWN_Y = 680, ARROW_DIM = TabItems.ARROW_DIM;
    static final float ARROW_HIT_W = 140, ARROW_HIT_H = 52;
    static final float GOAL_TOP = 730, GOAL_BOTTOM = 880;           // reserved for the Next goal
    static final float NAME_X = 248, NAME_DY = 22, COUNT_DY = 80;   // the form's name and "N of 3" under it
    static final float HEAD_X = 350, HEAD_TOP = 200, HEAD_SIZE = 72, HEAD_TRACK = 5.8f;
    static final float NAME_SIZE = 54, NAME_TRACK = 1.2f, COUNT_TRACK = 1, SMALL_SIZE = 38, SMALL_TRACK = 0, TAP_TRACK = -0.3f;
    // T75b: a name or count line that would run to the held items is set smaller. What the mock-up showed (its widest, Fun Guy, ends at
    // 413) stays as drawn; anything wider must end 12 clear of the first held item, by less letter spacing first, then in steps down in size to the page's smallest (38); a two-word name still too wide there goes on two lines, no smaller than 46
    static final float NAME_KEEP_RIGHT = 414, NAME_CLEAR = 12, NAME_MIN_SIZE = 38, NAME_SIZE_STEP = 2;
    static final float WRAP_SIZE = 46, WRAP_STEP = 40;                                   // a two-line name: its lines 40 apart, the count the third, ending with the row's 148
    static final float[] NAME_TRACK_SHARES = {1f, 0.5f, 0f};        // of the form's own letter spacing
    static final float HELD_X = 406, HELD_STEP = 90, HELD_DY = 20, HELD_ZOOM = 3;
    static final float LOOK_X = 664, LOOK_STEP = 90, LOOK_DY = 21, LOOK_ZOOM = 3;
    static final float LABEL_X = 664, LABEL_Y = 262;                // "Look for", once above the column
    static final float PLUS_X = 936, PLUS_DY = 73;                 // the "+" is the mock-up's own: stepped blocks of 3, as the game's lettering draws it
    static final int[][] PLUS = {{12, 0, 6, 3}, {12, 3, 9, 6}, {12, 9, 15, 3}, {0, 12, 33, 6}, {3, 18, 18, 3}, {12, 21, 9, 6}, {12, 27, 6, 3}};   // x, y, width, height
    static final float TAP_X = 670, TAP_STEP = 72, TAP_DY = 4, TAP_ZOOM = 2;
    static final float TAP_TITLE_DY = 80, TAP_POOLS_DY = 114, POOL_ZOOM = 3, POOL_GAP = 8;
    static final int TAP_SHOWN = 4;                                 // the tapped row lists up to four choices
    static final float FADE = 0.4f;                                 // the choices that are not the tapped one
    static final int FULL = 3;                                      // a transformation needs three items

    /** The game's transformation names by PlayerForm number. */
    static String formName(int form) {
        String[] names = {"Guppy", "Beelzebub", "Fun Guy", "Seraphim", "Bob", "Spun", "Yes Mother?", "Conjoined", "Leviathan",
                "Oh Crap", "Book Worm", "Adult", "Spider Baby", "Stompy"};
        return form >= 0 && form < names.length ? names[form] : "Form " + form;
    }

    /** The size and letter spacing {size, track} a line is set in: the mock-up's where it fits (when keep), else shrunk from start down to the minimum; null if it never fits (T75b). */
    static float[] fit(Painter p, String text, float track, float start, boolean keep) {
        float limit = HELD_X - NAME_CLEAR - NAME_X;
        if (keep && NAME_X + TabItems.spacedWidth(p, Face.SMALL, NAME_SIZE, track, text) <= NAME_KEEP_RIGHT) return new float[]{NAME_SIZE, track};
        for (float size = start; size >= NAME_MIN_SIZE; size -= NAME_SIZE_STEP)
            for (float share : NAME_TRACK_SHARES)
                if (TabItems.spacedWidth(p, Face.SMALL, size, track * share, text) <= limit) return new float[]{size, track * share};
        return null;
    }

    /**
     * A row's lines of lettering, each {size, track, top offset in the row, size its baseline is kept for}: the name and the count,
     * or, for a two-word name too wide for one line, its two words and the count, stacked tight (T75b2).
     */
    static float[][] layout(Painter p, String name, String count, String[] texts) {
        float[] one = fit(p, name, NAME_TRACK, NAME_SIZE, true), c = fit(p, count, COUNT_TRACK, NAME_SIZE, true);
        int space = name.indexOf(' ');
        float[] w1 = null, w2 = null;
        if (one == null && space > 0) {
            w1 = fit(p, name.substring(0, space), NAME_TRACK, WRAP_SIZE, false);
            w2 = fit(p, name.substring(space + 1), NAME_TRACK, WRAP_SIZE, false);
        }
        if (w1 != null && w2 != null) {
            float[] cw = fit(p, count, COUNT_TRACK, WRAP_SIZE, false);
            texts[0] = name.substring(0, space); texts[1] = name.substring(space + 1); texts[2] = count;
            return new float[][]{{w1[0], w1[1], NAME_DY, w1[0]}, {w2[0], w2[1], NAME_DY + WRAP_STEP, w2[0]}, {cw[0], cw[1], NAME_DY + 2 * WRAP_STEP, cw[0]}};
        }
        if (one == null) one = new float[]{NAME_MIN_SIZE, 0};
        texts[0] = name; texts[1] = count; texts[2] = null;
        return new float[][]{{one[0], one[1], NAME_DY, NAME_SIZE}, {c[0], c[1], COUNT_DY, NAME_SIZE}};
    }

    private static void lines(Hud h, String name, String count, float y) {
        String[] t = new String[3];
        float[][] l = layout(h.p(), name, count, t);
        for (int i = 0; i < l.length; i++)
            TabItems.spaced(h, Face.SMALL, l[i][0], l[i][1], l[i][0], t[i], NAME_X, y + l[i][2] + Face.SMALL.ascent * (l[i][3] - l[i][0]), i == l.length - 1 ? Style.INK_3 : Style.INK_1);
    }

    /**
     * The forms to show, in order: those with progress, the furthest along first, and among equals the higher form
     * number first (the order of the mock-up).
     */
    static List<Integer> rows(Json.J forms) {
        List<Integer> out = new ArrayList<>();
        final List<Json.J> all = forms.items();
        for (int f = 0; f < all.size(); f++) if (all.get(f).integer() > 0) out.add(f);
        Collections.sort(out, new Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) {
                int pa = all.get(a).integer(), pb = all.get(b).integer();
                return pa != pb ? pb - pa : b - a;
            }
        });
        return out;
    }

    /** The items the player holds that count toward a form (its tag in unlocks.json), in pickup order. */
    static List<Integer> heldFor(Json.J unlocks, Json.J player, int form) {
        List<Integer> out = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (Json.J it : player.get("items").items()) {
            int id = it.get("id").integer();
            if (!seen.add(id)) continue;
            for (Json.J f : unlocks.get("items").get(String.valueOf(id)).get("f").items()) if (f.integer(-1) == form) { out.add(id); break; }
        }
        return out;
    }

    static void draw(Hud h, Json.J s, Json.J player) {
        Painter p = h.p();
        Ui ui = h.ui();
        Hud.sheet(p);
        ui.gridRows = 0;
        if (TabMap.dead(s)) { TabMap.ghost(h, player); return; }
        TabItems.spaced(h, Face.TITLE, HEAD_SIZE, HEAD_TRACK, HEAD_SIZE, "Transformations", HEAD_X, HEAD_TOP);

        Json.J unlocks = GameData.unlocks(p), pools = GameData.pools(p);
        Set<Integer> held = new HashSet<>();
        for (Json.J it : player.get("items").items()) held.add(it.get("id").integer());
        // items the save hasn't collected yet are hidden: only those the mod has said so for are known to be
        final Set<Integer> unknown = new HashSet<>();
        for (Json.J ped : s.get("room").get("pedestals").items()) if (ped.get("known").exists() && !ped.get("known").bool()) unknown.add(ped.get("id").integer());
        for (Json.J it : s.get("map").get("items").items()) if (it.get("known").exists() && !it.get("known").bool()) unknown.add(it.get("id").integer());
        final Painter pp = p;
        IntPredicate hasSprite = id -> pp.pictureBounds("items", id) != null;
        IntPredicate known = id -> !unknown.contains(id);
        int type = player.get("type").integer(), difficulty = s.get("run").get("difficulty").integer();

        List<Integer> all = rows(player.get("forms"));
        // a row at a time (a swipe or an arrow); the first in view stays inside what there is
        int first = Math.max(0, Math.min(ui.notesRow, all.size() - SHOWN));
        ui.notesRow = first;
        ui.gridRows = all.size();
        ui.gridFirst = first;
        List<Integer> forms = all.subList(first, Math.min(all.size(), first + SHOWN));
        boolean anyLook = false;
        final List<int[]> hits = new ArrayList<>();   // form, id of every Look-for icon drawn, for the tap state's check
        List<LookFor.Result> looks = new ArrayList<>(), tapLooks = new ArrayList<>();
        for (int f : forms) {
            int progress = player.get("forms").at(f).integer();
            looks.add(LookFor.of(unlocks, pools, f, progress, held, type, difficulty, hasSprite, known));
            tapLooks.add(LookFor.of(unlocks, pools, f, progress, held, type, difficulty, hasSprite, known, TAP_SHOWN));
            anyLook |= !looks.get(looks.size() - 1).ids.isEmpty();
        }
        // the tapped icon must still be a choice of its row
        int tapRow = -1;
        for (int r = 0; r < forms.size(); r++) if (forms.get(r) == ui.notesForm && looks.get(r).ids.contains(ui.notesItem)) tapRow = r;
        if (tapRow < 0) { ui.notesForm = -1; ui.notesItem = -1; }
        else ui.hit(Hud.SHEET_LEFT, Hud.SHEET_TOP, Hud.SHEET_RIGHT - Hud.SHEET_LEFT, Hud.SHEET_BOTTOM - Hud.SHEET_TOP, () -> { ui.notesForm = -1; ui.notesItem = -1; });
        if (anyLook) TabItems.spaced(h, Face.SMALL, SMALL_SIZE, SMALL_TRACK, SMALL_SIZE, "Look for", LABEL_X, LABEL_Y, Style.INK_3);

        if (all.size() > SHOWN) arrows(h, all.size(), first);
        for (int r = 0; r < forms.size(); r++) {
            int f = forms.get(r), progress = player.get("forms").at(f).integer();
            float y = ROW_TOP + r * ROW_STEP;
            lines(h, formName(f), Math.min(progress, FULL) + " of " + FULL, y);
            List<Integer> mine = heldFor(unlocks, player, f);
            for (int k = 0; k < mine.size() && k < FULL; k++) h.itemCell("items", mine.get(k), HELD_X + k * HELD_STEP, y + HELD_DY, (int) HELD_ZOOM, 1f);
            LookFor.Result look = looks.get(r);
            if (look.ids.isEmpty()) continue;
            if (r == tapRow) { tapped(h, f, y, tapLooks.get(r)); continue; }
            for (int k = 0; k < look.ids.size(); k++) {
                final int id = look.ids.get(k), form = f;
                float x = LOOK_X + k * LOOK_STEP;
                h.itemCell("items", id, x, y + LOOK_DY, (int) LOOK_ZOOM, 1f);
                ui.hit(Hud.MX + x + 3, Hud.MY + y + LOOK_DY, LOOK_STEP, 32 * LOOK_ZOOM, () -> { ui.notesForm = form; ui.notesItem = id; });
            }
            if (look.more) for (int[] b : PLUS) p.rect(PLUS_X + b[0], y + PLUS_DY + b[1], b[2], b[3], Style.INK_3);
        }
    }

    /** The arrows over and under the rows, dimmed at the first and the last page; a tap scrolls one row. */
    private static void arrows(Hud h, int rows, int first) {
        Painter p = h.p();
        Ui ui = h.ui();
        boolean back = first > 0, more = first < rows - SHOWN;
        p.sprite("arrow_up", ARROW_CX - 64, ARROW_UP_Y, 4, back ? 1f : ARROW_DIM);
        p.sprite("arrow_down", ARROW_CX - 64, ARROW_DOWN_Y, 4, more ? 1f : ARROW_DIM);
        if (back) ui.hit(Hud.MX + ARROW_CX - ARROW_HIT_W / 2, Hud.MY + ARROW_UP_Y, ARROW_HIT_W, ARROW_HIT_H, () -> ui.scroll(-1));
        if (more) ui.hit(Hud.MX + ARROW_CX - ARROW_HIT_W / 2, Hud.MY + ARROW_DOWN_Y - 4, ARROW_HIT_W, ARROW_HIT_H, () -> ui.scroll(1));
    }

    /** A row with one of its Look-for icons tapped: the choices at 2x (the others faded), the tapped one's name and pools under them. */
    private static void tapped(Hud h, int form, float y, LookFor.Result look) {
        Painter p = h.p();
        Ui ui = h.ui();
        for (int k = 0; k < look.ids.size(); k++) {
            final int id = look.ids.get(k);
            float x = TAP_X + k * TAP_STEP;
            h.itemCell("items", id, x, y + TAP_DY, (int) TAP_ZOOM, id == ui.notesItem ? 1f : FADE);
            ui.hit(Hud.MX + x, Hud.MY + y + TAP_DY, TAP_STEP, 32 * TAP_ZOOM, () -> {
                if (id == ui.notesItem) { ui.notesForm = -1; ui.notesItem = -1; } else ui.notesItem = id;
            });
        }
        TabItems.spaced(h, Face.SMALL, SMALL_SIZE, TAP_TRACK, SMALL_SIZE, h.words().itemName(ui.notesItem), TAP_X, y + TAP_TITLE_DY);
        float x = TAP_X;
        List<String> regions = GameData.itemPools(p, ui.notesItem);
        for (int i = 0; i < regions.size() && i < 3; i++) {
            int[] sz = p.size(regions.get(i));
            p.sprite(regions.get(i), x, y + TAP_POOLS_DY, POOL_ZOOM, 1f);
            x += sz[0] * POOL_ZOOM + POOL_GAP;
        }
    }
}
