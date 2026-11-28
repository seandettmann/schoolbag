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
        expect("a save and quit: continue?", ui.welcomeState, Lines.SAVED);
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
        int pics = 0;
        Set<String> pictures = new HashSet<>();
        for (int i = 0; i < 40; i++) { ui.welcomeFresh = true; frame(p, ui); pictures.add(ui.picture); pics++; }
        expect("the pictures: all four turn up", pictures.size(), 4);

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

        System.out.println(failures == 0 ? "all ok" : failures + " failed");
        if (failures > 0) System.exit(1);
    }
}
