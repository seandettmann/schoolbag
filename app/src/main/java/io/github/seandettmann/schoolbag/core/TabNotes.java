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
 * The block under the rows (y 730 to 880) is the Next goal (ticket N2, NextGoal): its label, the goal's mark and boss, and what it
 * unlocks as icons in two fixed slots on the right; with two unlocks a tap fades the other and names the tapped one.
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
    static final float GOAL_TOP = 730, GOAL_BOTTOM = 880;           // the Next goal's block
    // the Next goal (the picked mock-ups nextgoal_long_shrink, nextgoal_tap_last, nextgoal_single_withlabel): screen pixels
    static final float G_LABEL_X = 252, G_LABEL_Y = 740, G_MARK_X = 252, G_MARK_Y = 796, G_MARK_ZOOM = 4;
    static final float G_NAME_X = 342, G_NAME_Y = 788, G_LINE2_Y = 832, G_SMALL_DROP = 6;   // the smaller size is drawn 6 lower
    static final float G_ICON_Y = 774, G_ICON_ZOOM = 3, G_SLOT_RIGHT = 858, G_SLOT_LEFT = 738, G_SLOT_W = 96;
    static final float G_GROUP_GAP = 6, G_GROUP_AFTER = 14;            // between a group's marks, and from the last one to the names (after its gap)
    static final float G_ROOM_ONE = 492, G_ROOM_TWO = 372;           // line 2's width left of one icon, of two
    static final float NAME_X = 248, NAME_DY = 22, COUNT_DY = 80;   // the form's name and "N of 3" under it
    static final float HEAD_X = 350, HEAD_TOP = 200, HEAD_SIZE = 72, HEAD_TRACK = 5.8f;
    static final float NAME_SIZE = 54, NAME_TRACK = 1.2f, COUNT_TRACK = 1, SMALL_SIZE = 38, SMALL_TRACK = 0, TAP_TRACK = -0.3f;
    // T75c: a page whose widest name ends past the mock-up's (Fun Guy's, x 414) moves the held items and the Look-for column (label, icons, tap state)
    // right by the difference, the same for every row; icons that would then pass the content's right edge go to 2x, then sit closer
    static final float NAME_KEEP_RIGHT = 414, CONTENT_RIGHT = 960, PLUS_OVERLAP = 4;
    static final float TITLE_RIGHT = 1010, TITLE_WRAP_DY = 42, TITLE_WRAP_STEP = 34;   // a shifted page wraps the tapped item's name to fit (the mock-up's reaches 1009) and lifts it under the small choices
    static final float[][] LOOK_FITS = {{3, 90}, {2, 64}, {2, 60}, {2, 56}};   // zoom, step
    static final float[][] TAP_FITS = {{2, 72}, {1, 36}};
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

    /** Where a page's columns go (T75c): the widest shown name decides the shift; icons are shrunk to stay inside x 960. */
    static final class Cols {
        float shift, held, look, label, plus, tap, lookZoom = LOOK_ZOOM, lookStep = LOOK_STEP, tapZoom = TAP_ZOOM, tapStep = TAP_STEP;
        boolean fits = true;   // false: even the smallest icons pass the right edge
        float lookRight() { return look + 2 * lookStep + 32 * lookZoom; }
        float tapRight() { return tap + 3 * tapStep + 32 * tapZoom; }
    }

    static Cols cols(Painter p, List<Integer> forms) {
        Cols c = new Cols();
        float widest = 0;
        for (int f : forms) widest = Math.max(widest, NAME_X + TabItems.spacedWidth(p, Face.SMALL, NAME_SIZE, NAME_TRACK, formName(f)));
        c.shift = Math.max(0, (float) Math.ceil(widest - NAME_KEEP_RIGHT));
        c.held = HELD_X + c.shift;
        c.look = LOOK_X + c.shift;
        c.label = LABEL_X + c.shift;
        c.tap = TAP_X + c.shift;
        for (float[] o : LOOK_FITS) {
            c.lookZoom = o[0]; c.lookStep = o[1];
            if (c.lookRight() <= CONTENT_RIGHT) break;
        }
        c.fits = c.lookRight() <= CONTENT_RIGHT;
        c.plus = c.look + 2 * c.lookStep + 32 * c.lookZoom - PLUS_OVERLAP;
        for (float[] o : TAP_FITS) {
            c.tapZoom = o[0]; c.tapStep = o[1];
            if (c.tapRight() <= CONTENT_RIGHT) break;
        }
        return c;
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

        String ach = s.get("progress").exists() ? s.get("progress").get("achievements").str("") : null;   // null: older mod, nothing hidden
        List<Integer> all = rows(player.get("forms"));
        // a row at a time (a swipe or an arrow); the first in view stays inside what there is
        int first = Math.max(0, Math.min(ui.notesRow, all.size() - SHOWN));
        ui.notesRow = first;
        ui.gridRows = all.size();
        ui.gridFirst = first;
        List<Integer> forms = all.subList(first, Math.min(all.size(), first + SHOWN));
        Cols cols = cols(p, forms);
        boolean anyLook = false;
        final List<int[]> hits = new ArrayList<>();   // form, id of every Look-for icon drawn, for the tap state's check
        List<LookFor.Result> looks = new ArrayList<>(), tapLooks = new ArrayList<>();
        for (int f : forms) {
            int progress = player.get("forms").at(f).integer();
            looks.add(LookFor.of(unlocks, pools, f, progress, held, type, difficulty, hasSprite, known, LookFor.SHOWN, ach));
            tapLooks.add(LookFor.of(unlocks, pools, f, progress, held, type, difficulty, hasSprite, known, TAP_SHOWN, ach));
            anyLook |= !looks.get(looks.size() - 1).ids.isEmpty();
        }
        // the tapped icon must still be a choice of its row
        int tapRow = -1;
        for (int r = 0; r < forms.size(); r++) if (forms.get(r) == ui.notesForm && looks.get(r).ids.contains(ui.notesItem)) tapRow = r;
        if (tapRow < 0) { ui.notesForm = -1; ui.notesItem = -1; }
        else ui.hit(Hud.SHEET_LEFT, Hud.SHEET_TOP, Hud.SHEET_RIGHT - Hud.SHEET_LEFT, Hud.SHEET_BOTTOM - Hud.SHEET_TOP, () -> { ui.notesForm = -1; ui.notesItem = -1; });
        goal(h, s, unlocks);
        if (anyLook) TabItems.spaced(h, Face.SMALL, SMALL_SIZE, SMALL_TRACK, SMALL_SIZE, "Look for", cols.label, LABEL_Y, Style.INK_3);

        if (all.size() > SHOWN) arrows(h, all.size(), first);
        for (int r = 0; r < forms.size(); r++) {
            int f = forms.get(r), progress = player.get("forms").at(f).integer();
            float y = ROW_TOP + r * ROW_STEP;
            TabItems.spaced(h, Face.SMALL, NAME_SIZE, NAME_TRACK, NAME_SIZE, formName(f), NAME_X, y + NAME_DY);
            TabItems.spaced(h, Face.SMALL, NAME_SIZE, COUNT_TRACK, NAME_SIZE, Math.min(progress, FULL) + " of " + FULL, NAME_X, y + COUNT_DY, Style.INK_3);
            List<Integer> mine = heldFor(unlocks, player, f);
            for (int k = 0; k < mine.size() && k < FULL; k++) h.itemCell("items", mine.get(k), cols.held + k * HELD_STEP, y + HELD_DY, (int) HELD_ZOOM, 1f);
            LookFor.Result look = looks.get(r);
            if (look.ids.isEmpty()) continue;
            if (r == tapRow) { tapped(h, f, y, tapLooks.get(r), cols); continue; }
            for (int k = 0; k < look.ids.size(); k++) {
                final int id = look.ids.get(k), form = f;
                float x = cols.look + k * cols.lookStep;
                h.itemCell("items", id, x, y + LOOK_DY, (int) cols.lookZoom, 1f);
                ui.hit(Hud.MX + x + 3, Hud.MY + y + LOOK_DY, cols.lookStep, 32 * cols.lookZoom, () -> { ui.notesForm = form; ui.notesItem = id; });
            }
            if (look.more) for (int[] b : PLUS) p.rect(cols.plus + b[0], y + PLUS_DY + b[1], b[2], b[3], Style.INK_3);
        }
    }

    /** Whether a line 2 fits the room at the large size (3x); otherwise it is drawn at the smaller (2x), 6 px lower. */
    static boolean fitsLarge(Painter p, String s, float room) {
        return TabItems.spacedWidth(p, Face.SMALL, NAME_SIZE, NAME_TRACK, s) <= room;
    }

    static boolean fitsSmall(Painter p, String s, float room) {
        return TabItems.spacedWidth(p, Face.SMALL, SMALL_SIZE, SMALL_TRACK, s) <= room;
    }

    private static void line2(Hud h, String s, float x, float room) {
        if (fitsLarge(h.p(), s, room)) TabItems.spaced(h, Face.SMALL, NAME_SIZE, NAME_TRACK, NAME_SIZE, s, x, G_LINE2_Y, Style.INK_3);
        else TabItems.spaced(h, Face.SMALL, SMALL_SIZE, SMALL_TRACK, SMALL_SIZE, s, x, G_LINE2_Y + G_SMALL_DROP, Style.INK_3);
    }

    /** One unlock's icon in its slot, 3x (a card, drawn at its own shape, is centred in the slot). */
    private static void unlockIcon(Hud h, NextGoal.Unlock u, float x, float alpha) {
        Painter p = h.p();
        switch (u.kind) {
            case 'i': h.itemCell("items", u.id, x, G_ICON_Y, (int) G_ICON_ZOOM, alpha); break;
            case 't': h.itemCell("trinkets", u.id, x, G_ICON_Y, (int) G_ICON_ZOOM, alpha); break;
            case 'c': Cards.draw(p, u.id, x + 24, G_ICON_Y + 12, (int) G_ICON_ZOOM, alpha); break;
            default: h.itemCell("unlocks", u.ach, x, G_ICON_Y, (int) G_ICON_ZOOM, alpha);
        }
    }

    /** The Next goal (ticket N2): its picture is the picked mock-ups'; with nothing to show the special cases write one line (and "Marks left"). */
    private static void goal(Hud h, Json.J s, Json.J unlocks) {
        Painter p = h.p();
        Ui ui = h.ui();
        TabItems.spaced(h, Face.SMALL, NAME_SIZE, COUNT_TRACK, NAME_SIZE, "Next goal", G_LABEL_X, G_LABEL_Y, Style.INK_3);
        NextGoal.Result r = NextGoal.of(unlocks, s.get("progress"), s.get("run").get("difficulty").integer(), s.get("run").get("challenge").integer());
        if (r.goal == null) {
            ui.goalTap = -1;
            TabItems.spaced(h, Face.SMALL, NAME_SIZE, NAME_TRACK, NAME_SIZE, r.text, G_LABEL_X, G_NAME_Y);
            if (r.line2 != null) TabItems.spaced(h, Face.SMALL, NAME_SIZE, NAME_TRACK, NAME_SIZE, r.line2, G_LABEL_X, G_LINE2_Y, Style.INK_3);
            return;
        }
        NextGoal.Goal g = r.goal;
        int n = g.unlocks.size();
        float nameX = G_NAME_X;
        if (g.marks.size() < 2) {
            int[] c = NextGoal.crop(g.mark, g.d);
            if (p.size(NextGoal.SHEET) != null) p.spritePart(NextGoal.SHEET, c[0], c[1], NextGoal.CROP_SIZE, NextGoal.CROP_SIZE, G_MARK_X, G_MARK_Y, G_MARK_ZOOM, 1f);
            TabItems.spaced(h, Face.SMALL, NAME_SIZE, NAME_TRACK, NAME_SIZE, g.boss(), G_NAME_X, G_NAME_Y);
        } else {
            // a goal that needs several marks together (Tainted): the missing ones in a row where the mark goes, 3x for two and 2x for three,
            // vertically centred on the 64 px slot, four in a 2 x 2 grid; the names follow, joined; line 2 moves with them (the picked mock group_A)
            float k = g.marks.size() <= 2 ? 3 : 2, x = G_MARK_X;
            if (g.marks.size() == 4) {
                // four marks: a 2 x 2 grid at 2x (70 x 70), centred on the slot, in reading order; the names start 20 after it, as for a single goal
                float cell = NextGoal.CROP_SIZE * k, top = G_MARK_Y + (64 - (2 * cell + G_GROUP_GAP)) / 2;
                for (int i = 0; i < 4; i++) {
                    int[] c = NextGoal.crop(g.marks.get(i), g.d);
                    if (p.size(NextGoal.SHEET) != null) p.spritePart(NextGoal.SHEET, c[0], c[1], NextGoal.CROP_SIZE, NextGoal.CROP_SIZE,
                            G_MARK_X + (i % 2) * (cell + G_GROUP_GAP), top + (i / 2) * (cell + G_GROUP_GAP), k, 1f);
                }
                nameX = G_NAME_X;
            } else {
                for (int m : g.marks) {
                    int[] c = NextGoal.crop(m, g.d);
                    if (p.size(NextGoal.SHEET) != null) p.spritePart(NextGoal.SHEET, c[0], c[1], NextGoal.CROP_SIZE, NextGoal.CROP_SIZE, x, G_MARK_Y + (64 - NextGoal.CROP_SIZE * k) / 2, k, 1f);
                    x += NextGoal.CROP_SIZE * k + G_GROUP_GAP;
                }
                nameX = x + G_GROUP_AFTER;
            }
            String title = g.title();
            float room = (n == 2 ? G_SLOT_LEFT - 24 : G_SLOT_RIGHT - 24) - nameX;
            if (fitsLarge(p, title, room)) TabItems.spaced(h, Face.SMALL, NAME_SIZE, NAME_TRACK, NAME_SIZE, title, nameX, G_NAME_Y);
            else TabItems.spaced(h, Face.SMALL, SMALL_SIZE, SMALL_TRACK, SMALL_SIZE, title, nameX, G_NAME_Y);
        }
        if (ui.goalTap >= n || n < 2) ui.goalTap = -1;
        if (ui.goalTap >= 0) ui.hit(Hud.SHEET_LEFT, Hud.SHEET_TOP, Hud.SHEET_RIGHT - Hud.SHEET_LEFT, Hud.SHEET_BOTTOM - Hud.SHEET_TOP,
                () -> { ui.goalTap = -1; ui.notesForm = -1; ui.notesItem = -1; });
        for (int k = 0; k < n; k++) {
            final int slot = k;
            float x = n == 1 ? G_SLOT_RIGHT : k == 0 ? G_SLOT_LEFT : G_SLOT_RIGHT;
            unlockIcon(h, g.unlocks.get(k), x, ui.goalTap >= 0 && ui.goalTap != k ? FADE : 1f);
            if (n == 2) ui.hit(Hud.MX + x, Hud.MY + G_ICON_Y, G_SLOT_W, G_SLOT_W, () -> ui.goalTap = ui.goalTap == slot ? -1 : slot);
        }
        Json.J table = unlocks;
        if (n == 0) return;
        if (n == 1) line2(h, "Unlocks: " + NextGoal.name(h.words(), table, g.unlocks.get(0)), nameX, G_ROOM_ONE - (nameX - G_NAME_X));
        else line2(h, ui.goalTap < 0 ? "Unlocks:" : NextGoal.name(h.words(), table, g.unlocks.get(ui.goalTap)), nameX, G_ROOM_TWO - (nameX - G_NAME_X));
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
    private static void tapped(Hud h, int form, float y, LookFor.Result look, Cols cols) {
        Painter p = h.p();
        Ui ui = h.ui();
        for (int k = 0; k < look.ids.size(); k++) {
            final int id = look.ids.get(k);
            float x = cols.tap + k * cols.tapStep;
            h.itemCell("items", id, x, y + TAP_DY, (int) cols.tapZoom, id == ui.notesItem ? 1f : FADE);
            ui.hit(Hud.MX + x, Hud.MY + y + TAP_DY, cols.tapStep, 32 * cols.tapZoom, () -> {
                if (id == ui.notesItem) { ui.notesForm = -1; ui.notesItem = -1; } else ui.notesItem = id;
            });
        }
        String name = h.words().itemName(ui.notesItem);
        if (cols.shift == 0) TabItems.spaced(h, Face.SMALL, SMALL_SIZE, TAP_TRACK, SMALL_SIZE, name, cols.tap, y + TAP_TITLE_DY);
        else {
            float top = y + TAP_TITLE_DY - (cols.tapZoom == TAP_ZOOM ? 0 : TAP_TITLE_DY - TITLE_WRAP_DY);
            for (String l : TabItems.wrapSpaced(p, Face.SMALL, SMALL_SIZE, TAP_TRACK, name, TITLE_RIGHT - cols.tap)) {
                TabItems.spaced(h, Face.SMALL, SMALL_SIZE, TAP_TRACK, TITLE_WRAP_STEP, l, cols.tap, top);
                top += TITLE_WRAP_STEP;
            }
        }
        float x = cols.tap;
        List<String> regions = GameData.itemPools(p, ui.notesItem);
        for (int i = 0; i < regions.size() && i < 3; i++) {
            int[] sz = p.size(regions.get(i));
            p.sprite(regions.get(i), x, y + TAP_POOLS_DY, POOL_ZOOM, 1f);
            x += sz[0] * POOL_ZOOM + POOL_GAP;
        }
    }
}
