package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * T74: the Notes tab (layout F2). The logic runs without the art: which forms get a row and in what order, the names, the
 * items held toward a form. Given the art bundle and a mock state.json it also draws the page into a recording painter and
 * checks where things go: held items and Look-for icons at the mock-up's places and sizes inside x 230 to 960, y 280 to
 * 880, none in the active item's corner (x < 345, y < 305), the tap state (2x choices, the others faded, name and pools
 * under the row), hit boxes (tap, tap again, tap elsewhere, the "+" does nothing), done forms with no Look for, no forms
 * with nothing drawn. The pixel match with the mock-up is measured on Render's stills, not here.
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.NotesCheck [<art bundle> <state.json>]
 */
public final class NotesCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    public static void main(String[] a) throws Exception {
        logic();
        if (a.length > 1) NOTES_STATE = a[1];
        if (a.length > 1) drawn(new File(a[0]), a[1]);
        else System.out.println("skip the drawn page (give the art bundle and a mock state.json)");
        System.out.println(bad == 0 ? "NotesCheck: all passed" : "NotesCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static void logic() {
        Json.J forms = Json.parse("[1,0,2,0,0,2,0,0,0,0,0,0,0,0,0]");
        ok(TabNotes.rows(forms).equals(Arrays.asList(5, 2, 0)), "rows: the furthest along first, equals by the higher form number: " + TabNotes.rows(forms));
        ok(TabNotes.rows(Json.parse("[0,0,0]")).isEmpty() && TabNotes.rows(Json.J.NONE).isEmpty(), "no progress, or no forms: no rows");
        ok(TabNotes.rows(Json.parse("[3,0,1,0,0,0,0,0,0,0,0,1]")).equals(Arrays.asList(0, 11, 2)), "a finished form (3) stays, first; the item-less Adult shows once started");
        ok(TabNotes.formName(0).equals("Guppy") && TabNotes.formName(2).equals("Fun Guy") && TabNotes.formName(5).equals("Spun") && TabNotes.formName(10).equals("Book Worm"), "form names");
        ok(TabNotes.formName(40).equals("Form 40"), "a form number past the table still has a name");
        Json.J unlocks = Json.parse("{\"items\":{\"1\":{\"q\":1,\"f\":[0,2]},\"2\":{\"q\":1,\"f\":[2]},\"3\":{\"q\":1,\"f\":[5]}}}");
        Json.J player = Json.parse("{\"items\":[{\"id\":2},{\"id\":1},{\"id\":3},{\"id\":1},{\"id\":9}]}");
        ok(TabNotes.heldFor(unlocks, player, 2).equals(Arrays.asList(2, 1)), "held toward Fun Guy: in pickup order, once each: " + TabNotes.heldFor(unlocks, player, 2));
        ok(TabNotes.heldFor(unlocks, player, 0).equals(Arrays.asList(1)) && TabNotes.heldFor(unlocks, player, 7).isEmpty(), "held toward Guppy, and toward a form with none");
        Json.J pools = Json.parse("{\"1\":[\"treasure\"],\"2\":[\"shop\"],\"3\":[\"boss\"],\"4\":[\"treasure\"],\"5\":[\"devil\"],\"6\":[\"angel\"]}");
        Json.J all = Json.parse("{\"items\":{\"1\":{\"q\":4,\"f\":[0]},\"2\":{\"q\":3,\"f\":[0]},\"3\":{\"q\":2,\"f\":[0]},\"4\":{\"q\":1,\"f\":[0]},\"5\":{\"q\":1,\"f\":[0]},\"6\":{\"q\":0,\"f\":[0]}}}");
        java.util.function.IntPredicate yes = id -> true;
        LookFor.Result three = LookFor.of(all, pools, 0, 0, new HashSet<Integer>(), 0, 0, yes, yes);
        LookFor.Result four = LookFor.of(all, pools, 0, 0, new HashSet<Integer>(), 0, 0, yes, yes, TabNotes.TAP_SHOWN);
        ok(three.ids.size() == 3 && three.more && four.ids.size() == 4 && four.more && four.ids.subList(0, 3).equals(three.ids), "the tapped row lists four choices, the first three as at rest");
    }

    /** A painter that remembers what was drawn: item pictures, sprites, rectangles and each text call. */
    private static final class Rec extends LineCheck.Sizes {
        final List<float[]> pics = new ArrayList<>();    // id, x, y, zoom, alpha
        final List<Object[]> sprites = new ArrayList<>(); // region, x, y, zoom, alpha
        final List<float[]> rects = new ArrayList<>();
        final List<Object[]> texts = new ArrayList<>();   // string, x, baseline

        Rec(File art) throws Exception { super(art); }

        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
            if (kind.equals("items")) pics.add(new float[]{id, x, y, zoom, alpha});
            return true;
        }
        @Override public int[] pictureBounds(String kind, int id) { return new File(art, kind + "/" + id + ".png").isFile() ? new int[]{0, 0, 32, 32} : null; }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) { sprites.add(new Object[]{region, x, y, zoom, alpha}); }
        @Override public void rect(float x, float y, float w, float h, int argb) { rects.add(new float[]{x, y, w, h}); }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) { texts.add(new Object[]{s, x, baseline, size}); }
        void clear() { pics.clear(); sprites.clear(); rects.clear(); texts.clear(); }
        String textBetween(float y0, float y1, float x0) {
            StringBuilder b = new StringBuilder();
            for (Object[] t : texts) { float y = (Float) t[2]; if (y >= y0 && y < y1 && (Float) t[1] >= x0) b.append((String) t[0]); }
            return b.toString();
        }
    }

    @SuppressWarnings("unchecked")
    private static Json.J withForms(String stateFile, int[] forms, int... ids) throws Exception {
        Json.J state = Json.parse(new String(Files.readAllBytes(new File(stateFile).toPath()), "UTF-8"));
        Map<String, Object> pl = (Map<String, Object>) state.get("players").at(0).raw();
        List<Object> f = new ArrayList<>();
        for (int v : forms) f.add(Double.valueOf(v));
        pl.put("forms", f);
        List<Object> items = new ArrayList<>();
        for (int id : ids) { Map<String, Object> it = new HashMap<>(); it.put("id", Double.valueOf(id)); it.put("name", "#X"); items.add(it); }
        pl.put("items", items);
        return state;
    }

    private static Rec draw(File art, Json.J state, Ui ui, Words w) throws Exception {
        Rec p = new Rec(art);
        ui.tab = "notes";
        Hud.draw(p, state, ui, w, 1000);
        return p;
    }

    /** T75b: every form's name (on two lines where one is too wide), and every "N of 3", ends clear of the held items and inside the row, at the real font; the mock-up's three stay as drawn. */
    private static void names(File art, Words w) throws Exception {
        Painter fp = new LineCheck.Sizes(art);
        float limit = TabNotes.HELD_X - TabNotes.NAME_CLEAR;
        boolean fits = true, mocks = true, inRow = true;
        for (int f = 0; f <= 14; f++) {
            String n = TabNotes.formName(f);
            for (int prog = 1; prog <= 3; prog++) {
                String[] t = new String[3];
                float[][] l = TabNotes.layout(fp, n, prog + " of 3", t);
                boolean kept = l.length == 2 && l[0][0] == TabNotes.NAME_SIZE && l[0][1] == TabNotes.NAME_TRACK;
                for (int i = 0; i < l.length; i++) {
                    float right = TabNotes.NAME_X + TabItems.spacedWidth(fp, Face.SMALL, l[i][0], l[i][1], t[i]);
                    boolean clear = right <= limit || (kept && i == 0 && right <= TabNotes.NAME_KEEP_RIGHT);
                    if (!clear || l[i][0] < TabNotes.NAME_MIN_SIZE) System.out.println("    " + n + " line " + i + " ends at " + right + " (size " + l[i][0] + ")");
                    fits &= clear && l[i][0] >= TabNotes.NAME_MIN_SIZE;
                }
                // the lines (name, name, count) stay inside the row's 148 and start at the one-line names' top
                inRow &= l[0][2] == TabNotes.NAME_DY && l[l.length - 1][2] + l[l.length - 1][0] <= TabNotes.ROW_STEP;
                if (l.length == 3) inRow &= l[0][0] >= TabNotes.WRAP_SIZE - 8 && l[1][2] >= l[0][2] + l[0][0] - 8 && l[2][2] >= l[1][2] + l[1][0] - 8;
                if (prog == 1 && l.length == 3) System.out.println("    " + n + ": two lines, sizes " + l[0][0] + " / " + l[1][0] + ", count " + l[2][0]);
                if (prog == 1 && l.length == 2 && !kept) System.out.println("    " + n + ": one line, size " + l[0][0] + ", spacing " + l[0][1]);
                if (prog == 1 && (n.equals("Spun") || n.equals("Fun Guy") || n.equals("Guppy"))) mocks &= kept && l[1][0] == TabNotes.NAME_SIZE;
            }
        }
        ok(fits, "every form name and \"N of 3\" line ends 12 clear of the held items (or is the mock-up's own size and ends by x 414), none under size 38");
        ok(mocks, "Spun, Fun Guy and Guppy keep the mock-up's size and spacing");
        ok(inRow, "the lines of every name (one or two, and the count) start at the name's top and end inside the row's 148, the stacked ones less than a line apart");
        // drawn: the longest names in a state, every letter's right edge under the held items' left edge
        int[] forms = new int[16];
        forms[6] = 3; forms[10] = 2; forms[12] = 1;
        Ui ui = new Ui();
        ui.firstDone = true;
        Rec p = draw(art, withForms(NOTES_STATE, forms, 1), ui, w);
        boolean drawn = false, clear = true, inside = true;
        java.util.Set<Float> baselines = new HashSet<>();
        for (Object[] t : p.texts) {
            float x = (Float) t[1], b = (Float) t[2];
            if (x < TabNotes.NAME_X || x > TabNotes.HELD_X || b < 280) continue;
            drawn = true;
            baselines.add(b);
            inside &= b >= 280 && b <= 280 + 3 * TabNotes.ROW_STEP && (b - 280) % TabNotes.ROW_STEP > 0;
            clear &= x + fp.width(Face.SMALL, (Float) t[3], (String) t[0]) <= limit;
        }
        ok(drawn && clear, "Yes Mother?, Book Worm and Spider Baby drawn: every letter ends 12 clear of the held items");
        ok(baselines.size() == 9 && inside, "each of the three is drawn as name, name, count (9 lines), every baseline inside its own row");
    }

    private static String NOTES_STATE;

    private static boolean near(float a, float b) { return Math.abs(a - b) < 0.5f; }

    private static List<float[]> at(Rec p, float y0, float y1, float x0, float x1) {
        List<float[]> out = new ArrayList<>();
        for (float[] c : p.pics) if (c[2] >= y0 && c[2] < y1 && c[1] >= x0 && c[1] < x1) out.add(c);
        return out;
    }

    private static boolean tap(Ui ui, float x, float y) { return ui.tap(x, y); }

    private static void drawn(File art, String stateFile) throws Exception {
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Words w = new Words(new HashMap<String, String>(), items);
        // the mock-up's data: Spun 2 of 3 (13, 14), Fun Guy 2 of 3 (12, 71), Guppy 1 of 3 (81)
        int[] forms = new int[16];
        forms[5] = 2; forms[2] = 2; forms[0] = 1;
        Json.J state = withForms(stateFile, forms, 13, 14, 12, 71, 81);
        Ui ui = new Ui();
        ui.firstDone = true;
        names(art, w);
        Rec p = draw(art, state, ui, w);
        float[] rows = {280, 428, 576};
        // held items: 3x, the mock-up's places
        List<float[]> spun = at(p, rows[0] + 20, rows[0] + 21, 406, 600);
        ok(spun.size() == 2 && near(spun.get(0)[1], 406) && near(spun.get(1)[1], 496) && near(spun.get(0)[3], 3) && (int) spun.get(0)[0] == 13 && (int) spun.get(1)[0] == 14, "Spun: its two held items at 3x, x 406 and 496");
        ok(at(p, rows[1] + 20, rows[1] + 21, 406, 600).size() == 2 && at(p, rows[2] + 20, rows[2] + 21, 406, 600).size() == 1, "Fun Guy holds two, Guppy one (held only, no empty slots)");
        // Look for: three a row at 3x, 664, 754, 844
        for (int r = 0; r < 3; r++) {
            List<float[]> look = at(p, rows[r] + 21, rows[r] + 22, 600, 1000);
            ok(look.size() == 3 && near(look.get(0)[1], 664) && near(look.get(1)[1], 754) && near(look.get(2)[1], 844) && near(look.get(0)[3], 3) && near(look.get(0)[4], 1), "row " + r + ": three Look-for icons at 3x, x 664, 754, 844");
        }
        // the page's own pictures are the 2x and 3x ones between the side columns (the header's and the columns' are other sizes or places)
        boolean inside = true, corner = false;
        for (float[] c : p.pics) {
            if (c[3] > 3 || c[1] < 230 || c[1] >= 1000) continue;
            inside &= c[1] + 32 * c[3] <= 960 && c[2] >= 280 && c[2] + 32 * c[3] <= 880;
            corner |= c[1] < 345 && c[2] < 305;
        }
        boolean lettersClear = true;
        for (Object[] t : p.texts) if ((Float) t[2] < 300 && (Float) t[2] > 150 && (Float) t[1] < 345) lettersClear = false;   // the heading and "Look for" sit right of the corner
        ok(inside && !corner && lettersClear, "everything on the page inside x 230 to 960, y 280 to 880 (the heading above, right of x 345), none in the active item's corner");
        ok(p.textBetween(150, 270, 345).startsWith("Transformations"), "the heading is drawn");
        // the "+" after the third icon: a hint, a tap does nothing
        boolean plus = false;
        for (float[] r : p.rects) plus |= near(r[0], TabNotes.PLUS_X) && near(r[1], rows[0] + TabNotes.PLUS_DY + 12) && near(r[2], 33);
        ok(plus, "a '+' after each list with more");
        ok(!tap(ui, 950, rows[0] + 90) && ui.notesItem == -1, "a tap on the '+' does nothing");
        ok(!tap(ui, 300, 800), "a tap on the page at rest does nothing");
        // tap the second icon of Fun Guy's row
        List<float[]> look = at(p, rows[1] + 21, rows[1] + 22, 600, 1000);
        int tapped = (int) look.get(1)[0], first = (int) look.get(0)[0];
        ok(tap(ui, look.get(1)[1] + 48, rows[1] + 60) && ui.notesForm == 2 && ui.notesItem == tapped, "a tap on a Look-for icon picks it (" + tapped + ")");
        p = draw(art, state, ui, w);
        List<float[]> choices = at(p, rows[1], rows[1] + 20, 600, 1000);
        boolean sized = choices.size() == 4;
        for (int k = 0; k < choices.size(); k++) {
            float[] c = choices.get(k);
            float want = (int) c[0] == tapped ? 1f : TabNotes.FADE;
            sized &= near(c[1], 670 + 72 * k) && near(c[2], rows[1] + 4) && near(c[3], 2) && near(c[4], want);
        }
        ok(sized, "tapped: the row shows four choices at 2x, 72 apart from x 670, the others at 40%");
        ok(at(p, rows[0] + 21, rows[0] + 22, 600, 1000).size() == 3 && at(p, rows[2] + 21, rows[2] + 22, 600, 1000).size() == 3, "the other rows stay at rest");
        String title = p.textBetween(rows[1] + 80, rows[1] + 140, 660);
        ok(title.equals(w.itemName(tapped)) && !title.isEmpty(), "the tapped item's name is under the row: " + title);
        int poolIcons = 0;
        for (Object[] s : p.sprites) if (((String) s[0]).startsWith("pool_") && near((Float) s[2], rows[1] + 114) && near((Float) s[3], 3)) poolIcons++;
        ok(poolIcons >= 1 && poolIcons <= 3, "its pools under the name, 3x: " + poolIcons);
        // another choice moves the tap; the same one again returns to rest; elsewhere returns to rest
        ok(tap(ui, 670 + 72 * 0 + 32, rows[1] + 36) && ui.notesItem == first, "tapping another choice moves the tap");
        ok(tap(ui, 670 + 72 * 0 + 32, rows[1] + 36) && ui.notesItem == -1 && ui.notesForm == -1, "tapping the tapped choice again returns to rest");
        draw(art, state, ui, w);
        tap(ui, look.get(1)[1] + 48, rows[1] + 60);
        draw(art, state, ui, w);
        ok(tap(ui, 300, 820) && ui.notesItem == -1, "a tap elsewhere on the page returns to rest");
        // a change of tab drops the tap, by icon or by swipe
        draw(art, state, ui, w);
        tap(ui, look.get(1)[1] + 48, rows[1] + 60);
        ui.selectTab("items");
        ok(ui.notesItem == -1, "leaving the tab drops the tap");
        ui.tab = "notes";
        // a row the item left (picked up): the tap is dropped, the page rests
        ui.notesForm = 2;
        ui.notesItem = 99999;
        draw(art, state, ui, w);
        ok(ui.notesItem == -1, "a tapped item that is no longer a choice rests the page");
        // done forms hold their items and no Look for; item-less forms show once started
        forms = new int[16];
        forms[0] = 3; forms[11] = 1; forms[2] = 1;
        state = withForms(stateFile, forms, 81, 12, 1, 2);
        ui = new Ui(); ui.firstDone = true;
        p = draw(art, state, ui, w);
        ok(at(p, rows[0] + 21, rows[0] + 22, 600, 1000).isEmpty(), "Guppy at 3 of 3: no Look for");
        ok(at(p, rows[1] + 21, rows[1] + 22, 600, 1000).isEmpty() && at(p, rows[1] + 20, rows[1] + 21, 400, 600).isEmpty(), "Adult (no items): a row with no icons and no Look for");
        ok(at(p, rows[2] + 21, rows[2] + 22, 600, 1000).size() == 3, "Fun Guy 1 of 3: its Look for");
        // nothing started: the title and the time only, nothing to tap
        state = withForms(stateFile, new int[16], 1, 2);
        ui = new Ui(); ui.firstDone = true;
        p = draw(art, state, ui, w);
        boolean none = true;
        for (float[] c : p.pics) none &= c[1] < 230 || c[1] > 960 || c[2] < 280 || c[2] > 880;
        ok(none && !tap(ui, 700, 400), "no progress: no rows, nothing to tap");
        // the Look-for hit boxes sit inside the page's content area
        forms = new int[16]; forms[5] = 2; forms[2] = 2; forms[0] = 1;
        state = withForms(stateFile, forms, 13, 14, 12, 71, 81);
        ui = new Ui(); ui.firstDone = true;
        draw(art, state, ui, w);
        boolean boxes = true;
        for (Ui.Hit h : ui.hits) if (h.x >= 600 && h.x < 1000 && h.y >= 280 && h.y < 880) boxes &= h.x >= 230 && h.x + h.w <= 1000 && h.y >= 280 && h.y + h.h <= 880;
        ok(boxes, "the Look-for hit boxes stay on the page");
        scrolling(art, stateFile, w);
    }

    /** T75: three rows at a time; past three, the pause menu's arrows above and below scroll a row, dimmed at the ends. */
    private static void scrolling(File art, String stateFile, Words w) throws Exception {
        float[] rows = {280, 428, 576};
        int[] forms;
        for (int n = 1; n <= 3; n++) {
            forms = new int[16];
            for (int k = 0; k < n; k++) forms[new int[]{5, 2, 0}[k]] = 1;
            Ui u = new Ui(); u.firstDone = true;
            Rec q = draw(art, withForms(stateFile, forms, 13), u, w);
            boolean arrows = false;
            for (Object[] sp : q.sprites) arrows |= ((String) sp[0]).startsWith("arrow_");
            ok(!arrows && u.hits.stream().noneMatch(h -> h.w == TabNotes.ARROW_HIT_W), n + " rows: no arrows and no arrow hit boxes");
        }
        forms = new int[16];
        forms[5] = 3; forms[2] = 2; forms[0] = 2; forms[1] = 1; forms[7] = 1;   // five rows: 5, 2, 0, then 7, 1 (by progress, then form number)
        Json.J state = withForms(stateFile, forms, 13, 14, 12, 71, 81);
        Ui ui = new Ui(); ui.firstDone = true;
        Rec p = draw(art, state, ui, w);
        ok(ui.gridRows == 5 && ui.gridFirst == 0 && ui.notesRow == 0, "five rows: the first page shows rows 0 to 2 (" + ui.gridRows + ", " + ui.gridFirst + ")");
        Object[] up = null, down = null;
        for (Object[] sp : p.sprites) { if (sp[0].equals("arrow_up")) up = sp; if (sp[0].equals("arrow_down")) down = sp; }
        ok(up != null && down != null, "five rows: both arrows are drawn");
        if (up == null || down == null) return;
        ok(near((Float) up[1] + 64, TabNotes.ARROW_CX) && near((Float) down[1] + 64, TabNotes.ARROW_CX) && near((Float) up[3], 4) && near((Float) down[3], 4), "the arrows are the pause menu's at 4x, centred on the content");
        ok((Float) up[2] < rows[0] + 20 && (Float) down[2] >= rows[2] + 96 && (Float) down[2] + 64 <= TabNotes.GOAL_BOTTOM && (Float) down[2] + 28 + 20 <= TabNotes.GOAL_TOP + 2, "the up arrow is above the rows, the down arrow under them and clear of the Next goal's block");
        ok(near((Float) up[4], TabNotes.ARROW_DIM) && near((Float) down[4], 1f), "first page: the up arrow is dimmed, the down arrow is not");
        float cx = TabNotes.ARROW_CX;
        ok(!tap(ui, cx, TabNotes.ARROW_UP_Y + 20) && ui.notesRow == 0, "first page: the dimmed up arrow does nothing");
        ui.notesForm = 2; ui.notesItem = 12;
        ok(tap(ui, cx, TabNotes.ARROW_DOWN_Y + 20) && ui.notesRow == 1 && ui.notesForm == -1 && ui.notesItem == -1, "the down arrow scrolls one row and clears the tap state");
        p = draw(art, state, ui, w);
        ok(ui.gridFirst == 1 && p.pics.stream().anyMatch(c -> c[2] >= rows[2] + 21 && c[2] < rows[2] + 22 && c[1] >= 600), "one row down: rows 1 to 3 show");
        ok(ui.scroll(1) && ui.notesRow == 2 && !ui.scroll(1) && ui.notesRow == 2, "a swipe scrolls a row too, and stops at the last page");
        p = draw(art, state, ui, w);
        up = null; down = null;
        for (Object[] sp : p.sprites) { if (sp[0].equals("arrow_up")) up = sp; if (sp[0].equals("arrow_down")) down = sp; }
        ok(near((Float) up[4], 1f) && near((Float) down[4], TabNotes.ARROW_DIM), "last page: the down arrow is dimmed, the up arrow is not");
        int before = ui.notesRow;
        ok(!tap(ui, cx, TabNotes.ARROW_DOWN_Y + 20) && ui.notesRow == before, "last page: the dimmed down arrow does nothing");
        boolean upHit = false, downHit = false;
        for (Ui.Hit h : ui.hits) {
            if (h.w == TabNotes.ARROW_HIT_W && near(h.y, Hud.MY + TabNotes.ARROW_UP_Y)) upHit = true;
            if (h.w == TabNotes.ARROW_HIT_W && near(h.y, Hud.MY + TabNotes.ARROW_DOWN_Y - 4)) downHit = true;
            if (h.w == TabNotes.ARROW_HIT_W) ok(h.x >= 230 && h.x + h.w <= 960 && h.y >= 240 && h.y + h.h <= 880 && h.x + h.w <= 660 + 20, "an arrow's hit box stays on the page and clear of the Look-for icons");
        }
        ok(upHit && !downHit, "last page: only the up arrow has a hit box");
        ok(tap(ui, cx, TabNotes.ARROW_UP_Y + 20) && ui.notesRow == 1, "the up arrow scrolls one row back");
        // fewer forms than the page was scrolled to: the window comes back inside what there is
        ui.notesRow = 4;
        draw(art, withForms(stateFile, new int[]{1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, 13), ui, w);
        ok(ui.notesRow == 1 && ui.gridRows == 4, "a scroll past the end is brought back inside (4 rows: the first in view is 1)");
        // a tapped Look-for choice that scrolled out of view rests
        ui.notesForm = 5; ui.notesItem = 13;
        draw(art, withForms(stateFile, new int[]{1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, 13), ui, w);
        ok(ui.notesForm == -1 && ui.notesItem == -1, "a tapped row that is not in view is not kept");
    }
}
