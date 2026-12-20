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
        ui.settings = "none"; ui.welcomeFresh = true; // BACK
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
        expect("icons: the page still has its five icons as the only taps besides Back", ui.hits.size(), 6);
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
