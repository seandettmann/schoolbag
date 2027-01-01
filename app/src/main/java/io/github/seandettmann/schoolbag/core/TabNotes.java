package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Notes tab: the nine stats (T135, Chances) over the Next goal (ticket N2, NextGoal), its label, the goal's mark and boss, and what it unlocks as icons in two
 * fixed slots on the right; with two unlocks a tap fades the other and names the tapped one, and a single one too long to name beside "Unlocks:" is named on a tap.
 * The transformations are on the Items tab (T134, ItemForms); what both need to know about them is here (names, order, items held).
 */
final class TabNotes {
    private TabNotes() {}

    // the Next goal (the picked mock-ups nextgoal_long_shrink, nextgoal_tap_last, nextgoal_single_withlabel): screen pixels
    static final float GOAL_TOP = 754, GOAL_BOTTOM = 904;           // the Next goal's block
    // T186: the block starts clear of the bottom-left doodle, whose ink ends at x 324
    static final float G_LABEL_X = 348, G_LABEL_Y = 764, G_MARK_X = 348, G_MARK_Y = 820, G_MARK_ZOOM = 4;
    static final float G_NAME_X = 438, G_NAME_Y = 812, G_LINE2_Y = 856, G_SMALL_DROP = 6;   // the smaller size is drawn 6 lower
    static final float G_LINE3_Y = 900;                             // only under a tapped name that wraps; ends above the time line (942)
    static final float G_ICON_Y = 798, G_ICON_ZOOM = 3, G_SLOT_RIGHT = 834, G_SLOT_LEFT = 726, G_SLOT_W = 96;
    static final float G_END_ONE = G_SLOT_RIGHT - 24, G_END_TWO = G_SLOT_LEFT - 24;   // where the text ends, left of one icon, of two
    static final float G_GROUP_GAP = 6, G_GROUP_AFTER = 14;            // between a group's marks, and from the last one to the names (after its gap)
    // lettering sizes the other pages share
    static final float HEAD_TOP = 200, HEAD_SIZE = 72, HEAD_TRACK = 5.8f;
    static final float NAME_SIZE = 54, NAME_TRACK = 1.2f, COUNT_TRACK = 1, SMALL_SIZE = 38, SMALL_TRACK = 0;
    static final float FADE = 0.4f;                                 // the unlock that is not the tapped one
    static final int FULL = 3;                                      // a transformation needs three items

    /** The game's transformation names by PlayerForm number. */
    static String formName(int form) {
        String[] names = {"Guppy", "Beelzebub", "Fun Guy", "Seraphim", "Bob", "Spun", "Yes Mother?", "Conjoined", "Leviathan",
                "Oh Crap", "Book Worm", "Adult", "Spider Baby", "Stompy"};
        if (form == 15) return "Necromancer";   // PlayerForm 14 is not one the game gives
        return form >= 0 && form < names.length ? names[form] : "Form " + form;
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
        Hud.sheet(h.p());
        if (StatLog.draw(h, s, player)) return;   // T216: the stat log takes the page
        Chances.draw(h, s);
        goal(h, s, GameData.unlocks(h.p()));
        StatLog.wayIn(h, player);   // after the goal, whose tap to dismiss covers the sheet
    }

    /** Whether a line 2 fits the room at the large size (3x); otherwise it is drawn at the smaller (2x), 6 px lower. */
    static boolean fitsLarge(Painter p, String s, float room) {
        return TabItems.spacedWidth(p, Face.SMALL, NAME_SIZE, NAME_TRACK, s) <= room;
    }

    static boolean fitsSmall(Painter p, String s, float room) {
        return TabItems.spacedWidth(p, Face.SMALL, SMALL_SIZE, SMALL_TRACK, s) <= room;
    }

    /** A name too wide for its room even at the smaller size, cut at a space into two lines (the first as long as fits); null without a space. */
    static String[] wrap(Painter p, String s, float room) {
        String[] best = null;
        for (int i = s.indexOf(' '); i >= 0; i = s.indexOf(' ', i + 1)) {
            if (best != null && !fitsSmall(p, s.substring(0, i), room)) break;
            best = new String[]{s.substring(0, i), s.substring(i + 1)};
        }
        return best;
    }

    private static void line2(Hud h, String s, float x, float room) {
        if (fitsLarge(h.p(), s, room)) TabItems.spaced(h, Face.SMALL, NAME_SIZE, NAME_TRACK, NAME_SIZE, s, x, G_LINE2_Y, Style.INK_3);
        else TabItems.spaced(h, Face.SMALL, SMALL_SIZE, SMALL_TRACK, SMALL_SIZE, s, x, G_LINE2_Y + G_SMALL_DROP, Style.INK_3);
    }

    /** A tapped unlock's name: line 2, or (T186) lines 2 and 3 at the smaller size when it is too wide even there. */
    private static void tapped(Hud h, String s, float x, float room) {
        String[] two = fitsSmall(h.p(), s, room) ? null : wrap(h.p(), s, room);
        if (two == null) { line2(h, s, x, room); return; }
        TabItems.spaced(h, Face.SMALL, SMALL_SIZE, SMALL_TRACK, SMALL_SIZE, two[0], x, G_LINE2_Y + G_SMALL_DROP, Style.INK_3);
        TabItems.spaced(h, Face.SMALL, SMALL_SIZE, SMALL_TRACK, SMALL_SIZE, two[1], x, G_LINE3_Y, Style.INK_3);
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
        }
        String title = g.title();   // the boss's name alone for one mark
        if (fitsLarge(p, title, (n == 2 ? G_END_TWO : G_END_ONE) - nameX)) TabItems.spaced(h, Face.SMALL, NAME_SIZE, NAME_TRACK, NAME_SIZE, title, nameX, G_NAME_Y);
        else TabItems.spaced(h, Face.SMALL, SMALL_SIZE, SMALL_TRACK, SMALL_SIZE, title, nameX, G_NAME_Y);
        float end = n == 2 ? G_END_TWO : G_END_ONE;
        // T186: a single unlock too wide for "Unlocks: <name>" is left out at rest, and its icon names it on a tap
        String only = n == 1 ? NextGoal.name(h.words(), unlocks, g.unlocks.get(0)) : null;
        boolean tappable = n == 2 || n == 1 && !fitsSmall(p, "Unlocks: " + only, end - nameX);
        if (ui.goalTap >= n || !tappable) ui.goalTap = -1;
        if (ui.goalTap >= 0) ui.hit(Hud.SHEET_LEFT, Hud.SHEET_TOP, Hud.SHEET_RIGHT - Hud.SHEET_LEFT, Hud.SHEET_BOTTOM - Hud.SHEET_TOP,
                () -> ui.goalTap = -1);
        for (int k = 0; k < n; k++) {
            final int slot = k;
            float x = n == 2 && k == 0 ? G_SLOT_LEFT : G_SLOT_RIGHT;
            unlockIcon(h, g.unlocks.get(k), x, ui.goalTap >= 0 && ui.goalTap != k ? FADE : 1f);
            if (tappable) ui.hit(Hud.MX + x, Hud.MY + G_ICON_Y, G_SLOT_W, G_SLOT_W, () -> ui.goalTap = ui.goalTap == slot ? -1 : slot);
        }
        if (n == 0) return;
        if (ui.goalTap >= 0) tapped(h, NextGoal.name(h.words(), unlocks, g.unlocks.get(ui.goalTap)), nameX, end - nameX);
        else line2(h, tappable ? "Unlocks:" : "Unlocks: " + only, nameX, end - nameX);
    }
}
