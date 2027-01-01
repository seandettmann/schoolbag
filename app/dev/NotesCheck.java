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
 * The Notes tab (T134: the transformations moved to the Items tab; NextGoalCheck covers the Next goal and StatsCheck the
 * stats over it). The logic they share runs without the art: which forms show and in what order, the names, the items held toward a
 * form, and Look for's four. Given the art bundle and a mock state.json it also draws the page with forms started, alone and
 * with Jacob and Esau, and checks that nothing of the transformations is drawn or tappable and the Next goal has not moved.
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
        LookFor.Result four = LookFor.of(all, pools, 0, 0, new HashSet<Integer>(), 0, 0, yes, yes, ItemForms.LOOK_SHOWN);
        ok(three.ids.size() == 3 && three.more && four.ids.size() == 4 && four.more && four.ids.subList(0, 3).equals(three.ids), "the tapped form lists four choices");
    }

    /** A painter that remembers the item pictures, sprites and each text call. */
    private static final class Rec extends LineCheck.Sizes {
        final List<float[]> pics = new ArrayList<>();    // id, x, y, zoom
        final List<String> sprites = new ArrayList<>();
        final List<Object[]> texts = new ArrayList<>();   // string, x, baseline

        Rec(File art) throws Exception { super(art); }

        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
            if (kind.equals("items")) pics.add(new float[]{id, x, y, zoom});
            return true;
        }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) { sprites.add(region); }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) { texts.add(new Object[]{s, x, baseline}); }
        String text() {
            StringBuilder b = new StringBuilder();
            for (Object[] t : texts) b.append((String) t[0]);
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
        pl.remove("statLog");   // the stats' tap into the stat log is StatLogCheck's
        List<Object> items = new ArrayList<>();
        for (int id : ids) { Map<String, Object> it = new HashMap<>(); it.put("id", Double.valueOf(id)); it.put("name", "#X"); items.add(it); }
        pl.put("items", items);
        return state;
    }

    private static void drawn(File art, String stateFile) throws Exception {
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Words w = new Words(new HashMap<String, String>(), items);
        int[] forms = new int[16];
        forms[5] = 2; forms[2] = 2; forms[0] = 1; forms[1] = 1; forms[7] = 1;
        for (boolean twins : new boolean[]{false, true}) {
            String who = twins ? "Jacob and Esau" : "one player";
            Json.J state = withForms(stateFile, forms, 13, 14, 12, 71, 81);
            if (twins) twin(state);
            Ui ui = new Ui();
            ui.firstDone = true;
            ui.tab = "notes";
            Rec p = new Rec(art);
            Hud.draw(p, state, ui, w, 1000);
            String text = p.text();
            boolean gone = !text.contains("Transformations") && !text.contains("Look for") && !text.contains("Spun") && !text.contains("2 of 3");
            boolean icons = true;
            for (float[] c : p.pics) icons &= !(c[1] >= 230 && c[1] < 960 && c[2] >= 280 && c[2] < 730);
            ok(gone && icons, who + ": no transformations heading, rows, icons or Look for");
            Object[] label = null;
            for (Object[] t : p.texts) if (label == null && t[0].equals("N") && (Float) t[1] == TabNotes.G_LABEL_X) label = t;
            ok(label != null && (Float) label[2] > TabNotes.G_LABEL_Y && (Float) label[2] < TabNotes.G_NAME_Y && text.contains("Next goal"), who + ": the Next goal is in its place");
            boolean taps = false;
            for (Ui.Hit h : ui.hits) taps |= h.x >= 200 && h.x < 960 && h.y >= 250 && h.y < 880;
            ok(!taps && !ui.scroll(1) && !ui.scroll(-1), who + ": nothing to tap or scroll on the page");
        }
    }

    /** The state's player and a copy, as Jacob and Esau. */
    @SuppressWarnings("unchecked")
    private static void twin(Json.J state) {
        List<Object> players = (List<Object>) state.get("players").raw();
        Map<String, Object> j = (Map<String, Object>) state.get("players").at(0).raw(), e = new HashMap<>(j);
        Map<String, Object> tj = new HashMap<>(), te = new HashMap<>();
        tj.put("index", 1.0); tj.put("main", true);
        te.put("index", 0.0); te.put("main", false);
        j.put("type", 19.0); j.put("twin", tj);
        e.put("type", 20.0); e.put("twin", te);
        players.clear();
        players.add(j);
        players.add(e);
    }
}
