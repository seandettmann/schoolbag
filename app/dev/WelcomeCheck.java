package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

/**
 * Walks the welcome page through an evening's play, off the device, and checks
 * which state's line shows at each step, that a line holds between frames,
 * that a deck shows every line before any repeats (and keeps its place across
 * a restart), and that a run starting closes Settings.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.WelcomeCheck <art bundle>
 */
public final class WelcomeCheck {
    static int failures = 0;

    static void expect(String what, Object got, Object want) {
        boolean ok = want.equals(got);
        if (!ok) failures++;
        System.out.printf("%-4s %-58s %s%n", ok ? "ok" : "FAIL", what, ok ? got : got + " (wanted " + want + ")");
    }

    static long now = 1_000_000;

    static void frame(Painter p, Ui ui) {
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), now);
        now += 167;
    }

    public static void main(String[] a) throws Exception {
        artDir = a[0];
        Painter p = new LineCheck.Sizes(new File(a[0]));
        Ui ui = new Ui();
        ui.openedAt = now;

        frame(p, ui);
        expect("first open ever: a first-time line", ui.welcomeState, Lines.FIRST);
        ui.tapForController = true;
        frame(p, ui);
        expect("the controller still here: a tap line", ui.welcomeState, Lines.CONTROLLER);
        ui.tapForController = false;
        frame(p, ui);
        expect("controller handed back: first time again", ui.welcomeState, Lines.FIRST);
        // Help opened: no longer the first time
        ui.tap(0, 0); // nothing there
        ui.settings = "help"; ui.lastOpened = "help"; ui.firstDone = true;
        frame(p, ui);
        ui.settings = "none"; ui.welcomeFresh = true; // the lit icon's tap
        frame(p, ui);
        expect("back from Help: starting up", ui.welcomeState, Lines.STARTING);
        now += 4 * 60_000;
        frame(p, ui);
        expect("3 minutes without the mod: no answer", ui.welcomeState, Lines.NO_ANSWER);
        ui.foreignAt = now;
        frame(p, ui);
        expect("another mod answering: port", ui.welcomeState, Lines.PORT);

        // the mod answers, a run is played and lost
        ui.everAnswered = true; ui.lastAnswer = now;
        ui.runEnded("loss");
        frame(p, ui);
        expect("after the run is lost: a death line", ui.welcomeState, Lines.DEATH);
        String line = ui.welcomeLine.text;
        for (int i = 0; i < 20; i++) frame(p, ui);
        expect("the line holds while the page shows", ui.welcomeLine.text, line);
        ui.settings = "main"; frame(p, ui); ui.settings = "none"; ui.welcomeFresh = true;
        frame(p, ui);
        expect("back from Settings: between runs", ui.welcomeState, Lines.BETWEEN);
        ui.runEnded("saved");
        frame(p, ui);
        expect("a save and quit", ui.welcomeState, Lines.SAVED);
        ui.runEnded("win");
        frame(p, ui);
        expect("a win", ui.welcomeState, Lines.WIN);
        ui.welcomeFresh = true; // the screen off and on again
        frame(p, ui);
        expect("the app back in view after the win: between runs", ui.welcomeState, Lines.BETWEEN);
        ui.outdated = "mod";
        frame(p, ui);
        expect("an old mod", ui.welcomeState, Lines.MOD_OLD);
        ui.outdated = null;

        // a deck shows every line before any repeats; killer lines wait for a name
        Set<String> seen = new HashSet<>();
        int n = Lines.of(Lines.DEATH).size(), named = 0;
        for (Lines.Line l : Lines.of(Lines.DEATH)) if (l.killer()) named++;
        ui.loadDecks(""); // a fresh deck
        for (int i = 0; i < n - named; i++) { ui.runEnded("loss"); frame(p, ui); seen.add(ui.welcomeLine.text); }
        expect("26 death lines: all 22 without a killer's name, no repeats", seen.size(), n - named);
        ui.runEnded("loss"); frame(p, ui);
        expect("then a new shuffle, still no killer's name", ui.welcomeLine.killer(), false);

        // killed by something the app can name (data/killers.json): its four lines come up too
        ui.loadDecks("");
        Json.J monstro = Json.parse("{\"type\":20,\"variant\":0,\"subtype\":0}");
        Set<String> all = new HashSet<>();
        int naming = 0;
        for (int i = 0; i < n; i++) {
            ui.runEnded("loss", monstro); frame(p, ui);
            all.add(ui.welcomeLine.text);
            if (ui.welcomeLine.killer()) naming++;
        }
        expect("killed by Monstro: all 26 death lines, no repeats", all.size(), n);
        expect("the 4 that name the killer among them", naming, named);
        expect("and his name", ui.killer, "Monstro");
        ui.runEnded("loss", Json.parse("{\"type\":45,\"variant\":10,\"subtype\":0}")); frame(p, ui);
        expect("Mom's foot takes Mom's name", ui.killer, "Mom");
        // killed by something without a name (a fire): its lines are passed over again
        ui.loadDecks("");
        Json.J fire = Json.parse("{\"type\":33,\"variant\":0,\"subtype\":0}");
        boolean namedFire = false;
        for (int i = 0; i < n - named; i++) { ui.runEnded("loss", fire); frame(p, ui); namedFire |= ui.welcomeLine.killer(); }
        expect("killed by a fire: no line names it", namedFire, false);
        ui.runEnded("win", monstro); frame(p, ui);
        expect("a win keeps no killer", ui.killedBy.exists(), false);
        // the pictures are dealt from a deck too (DrawingsCheck checks every one, both frames, shifted)
        int pool = Pictures.pool(p, Pictures.WELCOME).size();
        ui.loadPictures("");
        Set<String> pictures = new HashSet<>();
        ui.runEnded("saved");
        for (int i = 0; i < pool; i++) { ui.welcomeFresh = true; frame(p, ui); pictures.add(ui.picture); }
        expect("the pictures: all " + pool + " turn up, once each", pictures.size(), pool);

        // dark lines never follow each other within a deck
        int darkPairs = 0;
        Lines.Decks d = new Lines.Decks(new java.util.Random(3));
        boolean prev = false;
        for (int i = 0; i < 400; i++) {
            Lines.Line l = d.deal(Lines.STARTING, null);
            if (prev && l.dark()) darkPairs++;
            prev = l.dark();
        }
        expect("400 starting-up lines: two dark in a row", darkPairs, 0);

        // a restart keeps each deck's place
        Lines.Decks d1 = new Lines.Decks(new java.util.Random(5));
        Set<String> first = new HashSet<>();
        for (int i = 0; i < 10; i++) first.add(d1.deal(Lines.BETWEEN, null).text);
        Lines.Decks d2 = Lines.Decks.load(d1.save(), new java.util.Random(9));
        Set<String> rest = new HashSet<>();
        for (int i = 0; i < 10; i++) rest.add(d2.deal(Lines.BETWEEN, null).text);
        rest.retainAll(first);
        expect("between runs, 10 then a restart then 10: repeats", rest.size(), 0);
        expect("a damaged saved deck starts afresh", Lines.Decks.load("between=20:x:y;junk", new java.util.Random()).deal(Lines.BETWEEN, null) != null, true);

        icons(p);
        pages();

        System.out.println(failures == 0 ? "all ok" : failures + " failed");
        if (failures > 0) System.exit(1);
    }

    /** W1: the three icons (Settings, Help, About) in the tab column: all lit on the waiting page, an open page lights its icon and dims the rest, the lit one's tap goes back. */
    static void icons(Painter base) throws Exception {
        final java.util.List<Float> lights = new java.util.ArrayList<>();
        final float[] cur = {1f};
        final java.util.List<Object[]> pics = new java.util.ArrayList<>();
        Painter p = new LineCheck.Sizes(new File(artDir)) {
            @Override public void brightness(float f) { cur[0] = f; }
            @Override public void restore() { cur[0] = 1f; super.restore(); }
            @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
                pics.add(new Object[]{id, cur[0], zoom});
                return true;
            }
            @Override public void sprite(String region, float x, float y, float zoom, float alpha) {   // T114: the Gamekid is a region, recorded as id -1
                if (region.equals(Hud.GK_REGION)) pics.add(new Object[]{-1, cur[0], zoom});
            }
        };
        Ui ui = new Ui();
        ui.everAnswered = true;
        long t = 5_000_000;
        // the waiting page: all three lit, 5x, three taps and no others
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), t);
        expect("icons: five tap targets on the waiting page (the three icons, Draw and Erase)", ui.hits.size(), 5);   // W2: Draw and Erase have taps
        expect("icons: the Gamekid (region, -1), Magic 8 Ball and Polaroid, top to bottom", ids(pics), "[-1, 194, 327]");
        expect("icons: all lit on the waiting page", lit(pics, 1f), 3);
        float[] zs = {(Float) pics.get(0)[2], (Float) pics.get(1)[2], (Float) pics.get(2)[2]};
        expect("icons: at 5x at rest", zs[0] + "," + zs[1] + "," + zs[2], "5.0,5.0,5.0");
        // a tap on Help opens it; its icon is lit and the others dim once the Pop is over
        float x = Hud.COL_CX, y1 = Hud.TAB_Y0 + Hud.TAB_STEP;
        expect("icons: a tap on the second icon is acted on (the buzz)", ui.tap(x, y1), true);
        expect("icons: Help is open", ui.settings, "help");
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), t + 1000);
        pics.clear();
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), t + 1700);   // the Pop (200 ms) is over
        expect("icons: Help lit, the other two dim (62%)", brightness(pics), "[0.62, 1.0, 0.62]");
        expect("icons: Help has the five icons, its three links and no Back (T121, T169)", ui.hits.size(), 8);
        // a tap on another icon moves to its page
        expect("icons: a tap on the third icon opens About", ui.tap(x, Hud.TAB_Y0 + 2 * Hud.TAB_STEP), true);
        expect("icons: About is open", ui.settings, "about");
        // the lit icon's tap returns to the waiting page, with a new drawing
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), t + 2000);
        expect("icons: the lit icon's tap is acted on", ui.tap(x, Hud.TAB_Y0 + 2 * Hud.TAB_STEP), true);
        expect("icons: back on the waiting page", ui.settings, "none");
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), t + 4000);
        pics.clear();
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), t + 4700);
        expect("icons: all lit again", lit(pics, 1f), 3);
        // Settings' Language page keeps Settings' icon lit
        ui.settings = "language";
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), t + 6000);
        pics.clear();
        Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), t + 6700);
        expect("icons: Language keeps Settings' icon lit", brightness(pics), "[1.0, 0.62, 0.62]");
    }

    /** T121: no Back on any page, the lit icon's step-up table, the Polaroid in About's slot everywhere, Language returning to Settings, Performance's verdicts. */
    static void pages() throws Exception {
        final java.util.List<Object[]> pics = new java.util.ArrayList<>();
        Painter p = new LineCheck.Sizes(new File(artDir)) {
            @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) { pics.add(new Object[]{id, 0f, zoom}); return true; }
        };
        Words w = new Words(new HashMap<>(), Json.J.NONE);
        long t = 9_000_000;
        float x = Hud.COL_CX, y0 = Hud.TAB_Y0, y1 = y0 + Hud.TAB_STEP, y2 = y0 + 2 * Hud.TAB_STEP;
        // taps on every page: the icons (3), Draw and Erase (2), and only the page's own: no Back
        String[] pages = {"main", "help", "setup", "controls", "problems", "about", "credits", "perf", "details", "language"};
        int[] own = {3, 3, 0, 0, 2, 1, 0, 1, 0, 9};   // Settings' three rows; Help's three links; Problems' two; About's link to Credits; Performance's link to Details; Language's nine names
        for (int i = 0; i < pages.length; i++) {
            Ui ui = new Ui(); ui.everAnswered = true; ui.settings = pages[i];
            Hud.draw(p, null, ui, w, t += 2000);
            expect("pages: " + pages[i] + " has its icons and its own taps only (no Back)", ui.hits.size(), 5 + own[i]);
        }
        // the slot-2 icon is the Polaroid on every page (T169: the Stop Watch no longer replaces it)
        for (String pg : new String[]{"none", "main", "help", "setup", "controls", "problems", "about", "credits", "perf", "details", "language"}) {
            Ui ui = new Ui(); ui.everAnswered = true; ui.settings = pg;
            pics.clear();
            Hud.draw(p, null, ui, w, t += 2000);
            int slot2 = -9;
            for (Object[] o : pics) if ((Integer) o[0] == 327 || (Integer) o[0] == 232) slot2 = (Integer) o[0];
            expect("pages: " + pg + ": the third icon is the Polaroid", slot2, 327);
        }
        // the lit icon's tap: a sub-page steps up one level, a top-level page returns to the waiting page
        String[][] up = {{"details", "perf"}, {"perf", "problems"}, {"controls", "help"}, {"problems", "help"}, {"setup", "help"}, {"language", "main"}, {"credits", "about"}, {"about", "none"}, {"main", "none"}, {"help", "none"}};
        float[] ys = {y1, y1, y1, y1, y1, y0, y2, y2, y0, y1};
        for (int i = 0; i < up.length; i++) {
            Ui ui = new Ui(); ui.everAnswered = true; ui.settings = up[i][0];
            Hud.draw(p, null, ui, w, t += 2000);
            expect("pages: the lit icon on " + up[i][0] + " is acted on", ui.tap(x, ys[i]), true);
            expect("pages: ...and goes to " + up[i][1], ui.settings, up[i][1]);
        }
        // T169: every link, from the top and the bottom of its row, and the steps back up
        Object[][] links = {{"help", 300f, "setup"}, {"help", 460f, "setup"}, {"help", 520f, "controls"}, {"help", 680f, "controls"},
                {"help", 740f, "problems"}, {"help", 900f, "problems"}, {"problems", 280f, "setup"}, {"problems", 400f, "setup"},
                {"problems", 830f, "perf"}, {"problems", 940f, "perf"}, {"perf", 860f, "details"}, {"perf", 952f, "details"}};
        for (Object[] l : links) {
            Ui ui = new Ui(); ui.everAnswered = true; ui.settings = (String) l[0];
            Hud.draw(p, null, ui, w, t += 2000);
            ui.tap(Menu.CX, (Float) l[1]);
            expect("pages: " + l[0] + " at y " + l[1] + " opens " + l[2], ui.settings, l[2]);
            Hud.draw(p, null, ui, w, t += 2000);
            ui.tap(x, y1);
            expect("pages: ...and its lit icon goes back to " + l[0], ui.settings, l[0]);
        }
        // T169: opening Help from its icon marks it opened
        { Ui ui = new Ui(); ui.everAnswered = true;
          Hud.draw(p, null, ui, w, t += 2000); ui.tap(x, y1);
          expect("pages: opening Help sets firstDone", ui.firstDone, true); }
        // T169: the three new pages and Performance light the Magic 8 Ball
        for (String pg : new String[]{"help", "setup", "controls", "problems", "perf", "details"})
            expect("pages: " + pg + " lights the Magic 8 Ball", Pages.iconOf(pg), 1);
        // T169: a step not done draws the red cross and "Not yet", on Set up and on Help
        final int[] red = {0};
        Painter reds = new LineCheck.Sizes(new File(artDir)) {
            @Override public void rect(float rx, float ry, float rw, float rh, int argb) { if (argb == Style.BAD_RED) red[0]++; }
        };
        for (String pg : new String[]{"help", "setup"}) {
            for (boolean read : new boolean[]{false, true}) {
                Ui ui = new Ui(); ui.everAnswered = true; ui.settings = pg; ui.transport = read ? "Wi-Fi" : "";
                red[0] = 0;
                Hud.draw(reds, null, ui, w, t += 2000);
                expect("pages: " + pg + (read ? ", steps done: no cross" : ", not read yet: a cross"), red[0] > 0, !read);
            }
        }
        // a tap on another icon opens its page, also from Performance
        { Ui ui = new Ui(); ui.everAnswered = true; ui.settings = "perf";
          Hud.draw(p, null, ui, w, t += 2000); ui.tap(x, y0); expect("pages: from Performance, the Gamekid opens Settings", ui.settings, "main"); }
        // T170: About's link opens Credits (top and bottom of its row), and About's icon goes back up
        for (float ly : new float[]{840f, 930f}) {
            Ui ui = new Ui(); ui.everAnswered = true; ui.settings = "about";
            Hud.draw(p, null, ui, w, t += 2000);
            ui.tap(Menu.CX, ly); expect("pages: about at y " + ly + " opens credits", ui.settings, "credits");
            Hud.draw(p, null, ui, w, t += 2000);
            ui.tap(x, y2); expect("pages: ...and its lit icon goes back to about", ui.settings, "about");
        }
        expect("pages: credits lights the Polaroid", Pages.iconOf("credits"), 2);
        // T170: no tap anywhere on About opens Performance
        { boolean perf = false;
          for (float ty = 0; ty < Hud.H; ty += 10) {
              Ui ui = new Ui(); ui.everAnswered = true; ui.settings = "about";
              Hud.draw(p, null, ui, w, t += 2000);
              ui.tap(Menu.CX, ty); perf |= "perf".equals(ui.settings);
          }
          expect("pages: About has no Performance link", perf, false); }
        // T170: About draws the red cross only when not connected to the mod
        for (boolean read : new boolean[]{false, true}) {
            Ui ui = new Ui(); ui.everAnswered = true; ui.settings = "about"; ui.transport = read ? "Wi-Fi" : "";
            red[0] = 0;
            Hud.draw(reds, null, ui, w, t += 2000);
            expect("pages: about" + (read ? ", connected: no cross" : ", not connected: a cross"), red[0] > 0, !read);
        }
        // Settings' language row opens Language; choosing a language returns to Settings
        { Ui ui = new Ui(); ui.everAnswered = true;
          ui.settings = "main"; Hud.draw(p, null, ui, w, t += 2000);
          ui.tap(Pages.TAB_CX, 290 + 2 * 218 + 60); expect("pages: the Banner language row opens Language", ui.settings, "language");
          Hud.draw(p, null, ui, w, t += 2000);
          ui.tap(Pages.TAB_CX + Pages.TAB_LANG_DX, Pages.TAB_LANG_TOP + 20);
          expect("pages: choosing a language sets it", ui.language, "en");
          expect("pages: ...and returns to Settings", ui.settings, "main"); }
        // Help's steps: the first two are done once the app has read the mod
        Ui h = new Ui();
        expect("pages: Help before the mod is read: Not yet, Not yet, Done", java.util.Arrays.toString(Pages.stepsDone(h)), "[false, false, true]");
        h.transport = "Wi-Fi";
        expect("pages: Help once the mod is read: Done x3", java.util.Arrays.toString(Pages.stepsDone(h)), "[true, true, true]");
        // Performance: the verdict's thresholds, the Measuring state, the Slowest part row
        expect("perf: before the first perf: measuring", Pages.modCostMs(Json.J.NONE) < 0, true);
        expect("perf: 1.9 ms is Light", Pages.VERDICTS[Pages.verdictLevel(Pages.modCostMs(perfJson(1.0, 0.9, "")))], "Light on the game");
        expect("perf: 2.0 ms is Noticeable", Pages.VERDICTS[Pages.verdictLevel(Pages.modCostMs(perfJson(2.0, 0.0, "")))], "Noticeable");
        expect("perf: 5.0 ms is Noticeable", Pages.VERDICTS[Pages.verdictLevel(Pages.modCostMs(perfJson(4.0, 1.0, "")))], "Noticeable");
        expect("perf: 5.1 ms is Busy", Pages.VERDICTS[Pages.verdictLevel(Pages.modCostMs(perfJson(4.0, 1.1, "")))], "Busy right now");
        expect("perf: cost is render plus update", Pages.modCostMs(perfJson(1.5, 0.25, "")), 1.75);
        expect("perf: no Slowest part at 2.0 ms", Pages.slowestPart(perfJson(0.1, 0.1, "\"scanMaxMs\":2.0,\"saveMaxMs\":1.0")) == null, true);
        Object[] slow = Pages.slowestPart(perfJson(0.1, 0.1, "\"scanMaxMs\":2.5,\"saveMaxMs\":6.1,\"bossBarsMaxMs\":3"));
        expect("perf: Slowest part over 2 ms is the worst one", slow == null ? "none" : slow[0] + " " + slow[1], "Run save 6.1");
        // T171: the volume bar's marks are the cost's tenths of a frame, 1 to 10; none before the first numbers
        double[] costs = {-1, 0.3, 1, 6, 16.7, 40};
        int[] lit = {0, 1, 1, 4, 10, 10};
        for (int i = 0; i < costs.length; i++) expect("perf: " + costs[i] + " ms lights " + lit[i] + " marks", PerfPages.marks(costs[i]), lit[i]);
        // both pages draw in every state (Measuring too) and wake the screen about once a second
        for (String pg : new String[]{"perf", "details"}) for (Json.J perf : new Json.J[]{Json.J.NONE, perfJson(0.4, 0.2, ""), perfJson(7.6, 1.4, "\"scanMaxMs\":6.8")}) {
            Ui ui = new Ui(); ui.everAnswered = true; ui.settings = pg; ui.perf = perf; ui.wakeAt = Long.MAX_VALUE;
            long now = t += 2000;
            Hud.draw(p, null, ui, w, now);
            expect(pg + ": redraws about once a second", ui.wakeAt <= now + 1000, true);
        }
        Ui b = new Ui();
        expect("perf: an unknown battery says Not available", Pages.batteryText(b), "Not available");
        b.batteryPct = 78; b.batteryTenthsC = 310;
        expect("perf: the battery row", Pages.batteryText(b), "78%, 31 °C");
        // T171: Details' rows, and how far down the last one reaches with all of them
        b.framesLastMinute = 42; b.frameMs = 3.1f; b.transport = "UDP (sent on changes)"; b.readMs = 0.4f;
        expect("details: Drawing", PerfPages.appRows(b).get(0)[1], "3.1 ms, 42 a minute");
        expect("details: Reading the mod", PerfPages.appRows(b).get(1)[1], "UDP, 0.4 ms");
        expect("details: no Controller row before the hand-back", PerfPages.appRows(b).size(), 4);
        b.controller = "Back on the top screen";
        Json.J all = perfJson(0.4, 0.2, "\"drawAvgMs\":0.3,\"luaKb\":6349,\"scanMaxMs\":6.8");
        expect("details: all eleven rows", PerfPages.modRows(all).size() + PerfPages.appRows(b).size(), 11);
        Ui l = new Ui(); l.everAnswered = true;
        Menu lm = new Menu(new Hud(p, l, w, t));
        String cut = PerfPages.fit(lm, "Tap the top screen (Error: a very long reason that cannot fit on one row)", 583);
        expect("details: a long value is cut to its room", cut.endsWith("...") && lm.sentenceWidth(cut, Menu.SMALL) <= 583, true);
        expect("details: a short value is kept", PerfPages.fit(lm, "Back on the top screen", 583), "Back on the top screen");
    }

    static Json.J perfJson(double render, double update, String more) {
        return Json.parse("{\"avgMs\":0.4,\"maxMs\":1.1,\"frameMaxMs\":1.3,\"renderAvgMs\":" + render + ",\"updateAvgMs\":" + update + (more.isEmpty() ? "" : "," + more) + "}");
    }

    static String artDir;

    static String ids(java.util.List<Object[]> pics) {
        java.util.List<Object> l = new java.util.ArrayList<>();
        for (Object[] o : pics) l.add(o[0]);
        return l.toString();
    }

    static String brightness(java.util.List<Object[]> pics) {
        java.util.List<Object> l = new java.util.ArrayList<>();
        for (Object[] o : pics) l.add(o[1]);
        return l.toString();
    }

    static int lit(java.util.List<Object[]> pics, float v) {
        int n = 0;
        for (Object[] o : pics) if ((Float) o[1] == v) n++;
        return n;
    }
}
