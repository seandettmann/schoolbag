package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * T122: the testing data page. The logic runs without the art: the long-press rule (opens at 600 ms inside 30 px, not at
 * 500 ms, not once the finger has gone 30 px), the entries' order and status words, the older-mod and empty states, the
 * rows with "n/a" for a missing field, and Copy state's text. Given the art bundle and a mock state.json it also draws the
 * page into a recording painter: heading, sections, Close and Copy state as the only taps, the long-press area, closing by
 * Close and by the gesture, and the page closing when the run ends.
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.DataCheck [<art bundle> <state.json>]
 */
public final class DataCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    public static void main(String[] a) throws Exception {
        logic();
        if (a.length > 1) drawn(new File(a[0]), a[1]);
        else System.out.println("skip the drawn page (give the art bundle and a mock state.json)");
        System.out.println(bad == 0 ? "DataCheck: all passed" : "DataCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static final String TESTS = "\"tests\":[{\"id\":\"daily\",\"title\":\"Daily or seeded\",\"hint\":\"Seeded run: tap Copy state.\",\"value\":\"daily false\",\"now\":false},"
            + "{\"id\":\"ascent\",\"title\":\"Ascent floor\",\"hint\":\"On each Ascent floor, tap Copy state.\",\"value\":\"isAscent true · stage 3 · type 0 · bd 7\",\"now\":true}]";

    private static Json.J state(String extra) {
        return Json.parse("{\"protocol\":1,\"mod\":{\"name\":\"Schoolbag\",\"version\":\"0.7.6\"},\"inRun\":true,"
                + "\"perf\":{\"avgMs\":0.4,\"maxMs\":1.1,\"transport\":\"udp\"},\"problems\":[],\"misses\":[\"m1\",\"m2\"],"
                + "\"collection\":{\"status\":\"read\",\"path\":\"C:/save.dat\"}" + (extra.isEmpty() ? "" : "," + extra) + "}");
    }

    private static void logic() {
        // the long-press rule
        LongPress lp = new LongPress();
        lp.down(100, 100, 0, true); lp.move(110, 110);
        ok(!lp.due(599) && lp.due(600), "opens at 600 ms inside 30 px, not before (599 no, 600 yes)");
        ok(!lp.due(700) && lp.up(), "fires once; the lift after it is not also a tap");
        lp.down(100, 100, 0, true);
        ok(!lp.due(500) && !lp.up(), "not at 500 ms; a lift before 600 ms is an ordinary tap");
        lp.down(100, 100, 0, true); lp.move(129, 0 + 100);
        ok(lp.due(600), "29 px away: still within the slop");
        lp.down(100, 100, 0, true); lp.move(130, 100);
        ok(!lp.due(900), "30 px away: no long-press, however long it is held");
        lp.down(100, 100, 0, true); lp.move(120, 100); lp.move(100, 100); lp.move(135, 100); lp.move(100, 100);
        ok(!lp.due(900), "once past 30 px, coming back does not bring it back");
        lp.down(100, 100, 0, false);
        ok(!lp.due(900), "a touch that did not start on the time line never fires");
        lp.down(100, 100, 0, true); lp.cancel();
        ok(!lp.due(900), "a cancelled touch never fires");

        // the page's data
        List<TabData.Entry> es = TabData.entries(state(TESTS));
        ok(es.size() == 2 && es.get(0).id.equals("ascent") && es.get(0).now && TabData.status(es.get(0)).equals("Capture now")
                && es.get(1).id.equals("daily") && TabData.status(es.get(1)).equals("Waiting"), "entries: those with now first, 'Capture now' and 'Waiting'");
        ok(TabData.entries(state("")) == null, "an older mod (no tests field): null, which the page shows as the fallback line");
        ok(TabData.entries(state("\"tests\":[]")).isEmpty(), "an empty list: no entries");
        List<TabData.Row> rows = TabData.rows(state(TESTS));
        ok(rows.get(0).value.equals("0.7.6 · UDP") && rows.get(1).value.equals("0.4 ms · worst 1.1 ms") && rows.get(2).value.equals("None") && rows.get(2).kind == 1
                && rows.get(3).value.startsWith("2 · m1") && rows.get(3).kind == 2 && rows.get(4).value.equals("read · C:/save.dat"), "rows: mod and transport, per state, problems, calls unanswered, save");
        ok(rows.size() == 5, "no ghost row when the mod sends no ghost signals");
        List<TabData.Row> bare = TabData.rows(Json.parse("{\"inRun\":true}"));
        boolean na = true;
        for (TabData.Row r : bare) na &= r.value.contains("n/a");
        ok(na && bare.size() == 5, "every field missing: each row reads n/a, no error");
        List<TabData.Row> g = TabData.rows(Json.parse("{\"players\":[{\"ghostWatch\":{\"lostCurseEffect\":true,\"levelCurseLost\":false,\"type\":3}}]}"));
        ok(g.get(g.size() - 1).label.equals("Ghost signals") && g.get(g.size() - 1).value.equals("effect yes · curse no · type 3"), "ghost row from players[0].ghostWatch");

        // Copy state's text
        Ui ui = new Ui();
        ui.appVersion = "0.7.5";
        String raw = "{\"raw\":\"state\"}";
        ui.rawState = raw; ui.rawAt = 10_000;
        String r = TabData.report(state(TESTS), ui, 17_000);
        boolean all = true;
        for (String k : new String[]{"To test now", "Ascent floor - Capture now", "isAscent true · stage 3 · type 0 · bd 7", "On each Ascent floor, tap Copy state.", "Mod and app",
                "Mod: 0.7.6 · UDP", "Problems", "Misses", "  m2", "Collection", "\"status\":\"read\"", "Tests", "\"id\":\"ascent\"", "Raw state (received 7 s ago)", raw})
            if (!r.contains(k)) { all = false; System.out.println("    missing: " + k); }
        ok(all, "the report has the page's lines, problems, misses, collection, tests and the raw state with its age");
        ok(r.indexOf("To test now") < r.indexOf("Mod and app") && r.indexOf("Problems\n") > r.indexOf("Mod and app") && r.indexOf("Tests\n") < r.indexOf("Raw state"), "in that order");
        ui.rawState = null;
        String old = TabData.report(state(""), ui, 1);
        ok(old.contains(TabData.NO_LIST) && old.contains("Raw state: n/a") && old.contains("Tests\n  n/a"), "an older mod's report: the fallback line, tests n/a, no raw state yet");

        // the Ui side
        final List<String> clip = new ArrayList<>();
        ui.clipboard = clip::add;
        ui.copyState(state(TESTS), 5_000);
        ok(clip.size() == 1 && clip.get(0).contains("To test now") && ui.copiedUntil == 6_500, "Copy state: the text goes to the clipboard; 'Copied' shows for 1.5 s");
        ui.timeArea = new float[]{100, 900, 800, 80};
        ok(ui.onTimeLine(500, 940) && !ui.onTimeLine(500, 800) && !ui.onTimeLine(99, 940), "the long-press area: inside it, not above it or beside it");
        ui.toggleData();
        ok(ui.dataOpen, "the gesture opens the page");
        ui.toggleData();
        ok(!ui.dataOpen, "the same gesture closes it");
    }

    private static final class Rec extends LineCheck.Sizes {
        final List<Object[]> texts = new ArrayList<>();   // string, x, baseline
        final List<float[]> rects = new ArrayList<>();
        Rec(File art) throws Exception { super(art); }
        @Override public void rect(float x, float y, float w, float h, int argb) { rects.add(new float[]{x, y, w, h}); }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) { texts.add(new Object[]{s, x, baseline}); }
        String all() {
            StringBuilder b = new StringBuilder();
            for (Object[] t : texts) b.append((String) t[0]);
            return b.toString();
        }
    }

    private static Json.J load(String file) throws Exception { return Json.parse(new String(Files.readAllBytes(new File(file).toPath()), "UTF-8")); }

    private static Rec draw(File art, Json.J s, Ui ui) throws Exception {
        Rec p = new Rec(art);
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Hud.draw(p, s, ui, new Words(new java.util.HashMap<String, String>(), items), 1000);
        return p;
    }

    @SuppressWarnings("unchecked")
    private static void drawn(File art, String stateFile) throws Exception {
        Json.J base = load(stateFile);
        java.util.Map<String, Object> m = (java.util.Map<String, Object>) base.raw();
        m.put("tests", Json.parse("[" + TESTS.substring("\"tests\":[".length())).raw());
        Json.J s = base;
        Ui ui = new Ui(); ui.firstDone = true; ui.tab = "map";
        draw(art, s, ui);
        ok(ui.timeArea != null && ui.onTimeLine(Hud.SHEET_LEFT + 100, 960) && ui.onTimeLine((Hud.SHEET_LEFT + Hud.SHEET_RIGHT) / 2f, 960), "closed: the time line has its long-press area (tab: map)");
        for (String tab : new String[]{"items", "notes"}) { ui.tab = tab; draw(art, s, ui); ok(ui.timeArea != null, "closed: the time line has its long-press area (tab: " + tab + ")"); }
        ui.tab = "map";
        ui.toggleData();
        Rec p = draw(art, s, ui);
        String all = p.all();
        ok(all.contains("Testing") && all.contains("To test now") && all.contains("Mod and app") && all.contains("Capture now") && all.contains("Waiting")
                && all.contains("Copy stateClose"), "open: heading, both sections, status words, Copy state and Close are drawn");
        ok(all.indexOf("Capture now") < all.indexOf("Waiting"), "the entry that applies now comes first");
        Painter sz = new LineCheck.Sizes(art);
        float inner = Hud.PX1 - Hud.PX0 - 2 * TabData.PAD;
        boolean fits = true;
        for (String long_ : new String[]{"isAscent true · stage 3 · type 0 · bd 7", "Seeded, challenge or daily run: tap Copy state.", "a very long reading that goes on and on · and on and on and on · and on and on and on and on and on and on and on"}) {
            TabData.Fit f = TabData.fit(sz, long_, inner);
            fits &= f.lines.size() <= 2 && f.size >= TabData.BODY_MIN;
            for (String l : f.lines) fits &= TabItems.spacedWidth(sz, Face.SMALL, f.size, 0, l) <= inner;
        }
        ok(fits, "long lines shrink (38, 34, 30) then wrap to at most two lines, none wider than the entry's room");
        ok(ui.hits.size() == 2, "open: only Close and Copy state take taps (" + ui.hits.size() + " hit areas)");
        ok(!ui.tap(1100, 300) && !ui.tap(600, 600) && ui.dataOpen, "open: a tap on the tab icons or the page does nothing");
        float[] cl = TabData.closeBox(p), cp = TabData.copyBox(p);
        final List<String> clip = new ArrayList<>();
        ui.clipboard = clip::add;
        ok(ui.tap(cp[0] + 5, cp[1] + 5) && clip.size() == 1 && clip.get(0).contains("Mod and app"), "Copy state copies the report");
        ui.copiedUntil = 1500;
        String copied = draw(art, s, ui).all();
        ok(copied.contains("CopiedClose") && !copied.contains("Copy stateClose"), "'Copied' stands in place of the button");
        ui.copiedUntil = 0;
        ok(ui.timeArea != null && ui.onTimeLine(Hud.PX0 + 50, TabData.BAR_TOP + 30) && !ui.onTimeLine(cp[0] + 10, cp[1] + 10), "open: the time at the left is the long-press area; the buttons are not");
        ok(ui.tap(cl[0] + 5, cl[1] + 5) && !ui.dataOpen, "Close closes the page");
        ui.toggleData();
        draw(art, s, ui);
        ui.toggleData();
        ok(!ui.dataOpen, "the gesture closes it too");
        // an older mod
        m.remove("tests");
        ui.toggleData();
        String old = draw(art, s, ui).all();
        ok(old.contains(TabData.NO_LIST), "an older mod: 'No test list from this mod'");
        // the run ends: the page closes by itself
        Json.J none = Json.parse("{\"protocol\":1,\"mod\":{\"name\":\"Schoolbag\",\"version\":\"0.7.6\"},\"inRun\":false}");
        draw(art, none, ui);
        ok(!ui.dataOpen, "leaving the run closes the page");
    }
}
