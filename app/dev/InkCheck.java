package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * W2 (draw and erase) checks, off the device, through Hud.draw and the same taps and touches the app makes (Ui.tap, Ink.begin /
 * move / end) and the same state calls HudView makes (Ink.track, Ink.silence): which page's strokes show (draw on the Map: not on
 * Items, back on the Map again), pause and resume, a run's end, the 10 s grace, the waiting page's strokes (kept across a run
 * starting and ending, cleared on a different session id, kept when there is none, empty on a fresh start), draw mode and its
 * toggle out of a run, the eraser's sizes and what each clears, the size pips (only with draw mode on), the ring's size, and the
 * strokes' whole-pixel steps and width.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.InkCheck <art bundle> <state.json (mod.heartsOnTop true)>
 */
public final class InkCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    /** Notes what a frame draws: the strokes' layers, the drawing's sprites, the rects (pips and ring). */
    static final class Rec extends LineCheck.Sizes {
        final List<Ink.Layer> inks = new ArrayList<>();
        final List<String> sprites = new ArrayList<>();
        final List<float[]> rects = new ArrayList<>();
        Rec(File art) throws Exception { super(art); }
        void reset() { inks.clear(); sprites.clear(); rects.clear(); }
        @Override public void ink(Ink.Layer l, int line, int edge) { inks.add(l); }
        @Override public void sprite(String r, float x, float y, float z, float a) { sprites.add(r); }
        @Override public void rect(float x, float y, float w, float h, int argb) { rects.add(new float[]{x, y, w, h, argb}); }
        boolean drewDrawing() { for (String s : sprites) if (s.startsWith("dr") && !s.startsWith("draw_")) return true; return false; }
        /** The pips' fills (the 12 point squares at y 964), left to right, as colours. */
        int[] pips() {
            List<Integer> c = new ArrayList<>();
            for (float[] r : rects) if (r[2] == 12 && r[3] == 12 && r[1] == Hud.DRAW_Y - 26 + 4) c.add((int) r[4]);
            int[] o = new int[c.size()];
            for (int i = 0; i < o.length; i++) o[i] = c.get(i);
            return o;
        }
    }

    static Rec p;
    static Words words = new Words(new HashMap<>(), Json.J.NONE);
    static long now = 1_000_000;

    static void frame(Ui ui, Json.J s) {
        p.reset();
        Hud.draw(p, s, ui, words, now);
        now += 50;
    }

    static final float PENCIL_X = 1104, ERASER_X = 1188, ICON_Y = 1026;   // the draw and erase icons' centres (HUD points)

    static void stroke(Ui ui, float x0, float y0, float x1, float y1) {
        ok(ui.ink.begin(x0, y0), "a touch at " + (int) x0 + "," + (int) y0 + " starts a stroke");
        ui.ink.move(x1, y1);
        ui.ink.end();
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J run = Json.parse(new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8"));
        p = new Rec(art);
        String seed = run.get("run").get("seed").str();

        // ---- a run: strokes belong to the page they were drawn on ----
        Ui ui = new Ui();
        ui.ink.track("S1", true, seed);
        frame(ui, run);
        ok(ui.ink.shown("map") == null && p.inks.isEmpty(), "a fresh app: no strokes anywhere, none drawn");
        ok(!ui.ink.begin(300, 400), "draw mode off: a touch is not a stroke");
        ok(ui.tap(PENCIL_X, ICON_Y) && ui.ink.drawIn && !ui.ink.drawOut, "a tap on the pencil icon in a run starts draw mode (the run's)");
        frame(ui, run);
        ok(!ui.ink.begin(1160, 700) && !ui.ink.begin(1100, 600), "a touch on the tab icon column is a tap, not a stroke");
        ok(!ui.ink.begin(Hud.PENCIL_LEFT, Hud.DRAW_Y + 1) && !ui.ink.begin(Hud.PENCIL_LEFT + 1, 1070) && ui.ink.begin(Hud.PENCIL_LEFT - 2, 1050), "a touch at the pencil's left edge in draw mode is a tap, not a stroke; just left of it draws");
        ui.ink.end();
        stroke(ui, 300, 400, 500, 450);
        Ink.Layer map = ui.ink.shown("map");
        ok(map != null && ui.ink.shown("items") == null && ui.ink.shown("notes") == null, "the stroke is on the Map's layer only");
        frame(ui, run);
        ok(p.inks.size() == 1 && p.inks.get(0) == map, "the Map shows its strokes");
        ok(ui.tap(1160, 742) && ui.tab.equals("items"), "a tap on the Items icon (in draw mode) selects Items");
        frame(ui, run);
        ok(p.inks.isEmpty(), "Items: the Map's strokes are not shown");
        stroke(ui, 100, 100, 160, 100);
        frame(ui, run);
        ok(p.inks.size() == 1 && p.inks.get(0) == ui.ink.shown("items") && p.inks.get(0) != map, "Items shows its own layer (a stroke drawn there), not the Map's");
        ui.tap(1160, 602);
        frame(ui, run);
        ok(ui.tab.equals("map") && p.inks.size() == 1 && p.inks.get(0) == map, "back on the Map: its strokes are shown again");
        ok(ui.tap(PENCIL_X, ICON_Y) && !ui.ink.drawIn, "a tap on the pencil again leaves draw mode");
        frame(ui, run);
        ok(ui.ink.shown("map") == map && p.inks.size() == 1, "the strokes stay after leaving draw mode");
        ok(p.pips().length == 0, "no size pips with draw mode off");

        // pause and resume: the mod keeps answering; nothing clears
        ui.ink.track("S1", true, seed);
        ui.ink.track("S1", true, seed);
        ok(ui.ink.shown("map") == map && !map.isEmpty(), "pause and resume (answers with the same run): the strokes are kept");

        // the grace: silence inside 10 s keeps a run's strokes, and a return keeps them
        long last = now;
        ui.ink.silence(last + 5_000, last);
        ui.ink.track("S1", true, seed);
        ok(ui.ink.shown("map") == map, "silence of 5 s, then the run again (inside the grace): kept");
        ui.ink.silence(last + RunFade.GRACE, last);
        ok(ui.ink.shown("map") == map, "silence of exactly the grace: kept");
        ui.ink.silence(last + RunFade.GRACE + 1, last);
        ok(ui.ink.shown("map") == null && !ui.ink.drawIn, "silence past the grace: the run is over, its strokes are gone");

        // a run's end (the mod says inRun false)
        ui.ink.track("S1", true, seed);
        ui.ink.drawIn = true;
        stroke(ui, 300, 400, 500, 450);
        ok(ui.ink.shown("map") != null, "(a new run's stroke)");
        ui.ink.track("S1", false, null);
        ok(ui.ink.shown("map") == null && !ui.ink.drawIn, "the run ends: its strokes go, draw mode is off");
        // a different seed (a new run with the end not seen) clears too
        ui.ink.track("S1", true, seed);
        ui.ink.drawIn = true;
        stroke(ui, 300, 400, 500, 450);
        ui.ink.track("S1", true, seed + "x");
        ok(ui.ink.shown("map") == null, "a different run (another seed): the strokes of the last go");

        // ---- the waiting page ----
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ok(ui.ink.shown(Ink.OUT) == null, "a fresh start: nothing drawn out of a run");
        ok(p.drewDrawing() && p.inks.isEmpty(), "the waiting page shows its big drawing");
        ok(ui.tap(PENCIL_X, ICON_Y) && ui.ink.drawOut && !ui.ink.drawIn, "Draw on the waiting page: draw mode (out of a run)");
        frame(ui, null);
        ok(!p.drewDrawing(), "Draw tapped: the big drawing is gone (a blank place to draw)");
        stroke(ui, 300, 420, 500, 480);
        frame(ui, null);
        Ink.Layer out = ui.ink.shown(Ink.OUT);
        ok(out != null && p.inks.size() == 1 && p.inks.get(0) == out && !p.drewDrawing(), "the stroke shows on the cleared parchment");
        ok(ui.tap(PENCIL_X, ICON_Y) && !ui.ink.drawOut, "Draw tapped again: back out of the mode");
        frame(ui, null);
        ok(p.drewDrawing() && p.inks.isEmpty() && ui.ink.shown(Ink.OUT) == out, "...back to the drawing (strokes kept, not shown)");
        ui.tap(PENCIL_X, ICON_Y);
        frame(ui, null);
        ok(!p.drewDrawing() && p.inks.size() == 1, "Draw again: the strokes are back on the blank parchment");
        ok(out.at(400, 450) == 1 || out.at(400, 451) == 1 || out.at(400, 449) == 1, "the line reaches along its path");
        // a page opens over the waiting page: draw mode ends
        ui.tap(1160, 602);   // Settings icon
        ok("main".equals(ui.settings) && !ui.ink.drawOut, "opening Settings ends draw mode");
        ok(ui.ink.shown(Ink.OUT) == out, "...and keeps the strokes");
        frame(ui, null);
        ok(p.inks.isEmpty(), "Settings shows no strokes");
        ui.tap(PENCIL_X, ICON_Y);
        ok("none".equals(ui.settings) && ui.ink.drawOut, "the Draw icon on an open page closes it and starts draw mode");

        // kept across a run starting and ending
        ui.ink.track("S1", true, seed);
        ok(ui.ink.shown(Ink.OUT) == out, "a run starts: the waiting page's strokes are kept");
        ui.ink.track("S1", true, seed);
        ui.ink.track("S1", false, null);
        ok(ui.ink.shown(Ink.OUT) == out, "the run ends: kept");
        ui.ink.track("S1", true, "other");
        ui.ink.silence(now + 60_000, now);
        ok(ui.ink.shown(Ink.OUT) == out, "another run, then silence past the grace: kept");
        ui.ink.track(null, false, null);
        ui.ink.track(null, true, seed);
        ok(ui.ink.shown(Ink.OUT) == out, "answers without a session (an older mod): never cleared");
        ui.ink.track("S1", true, seed);
        ok(ui.ink.shown(Ink.OUT) == out, "the same session id again: kept");
        ui.ink.track("S2", true, seed);
        ok(ui.ink.shown(Ink.OUT) == null || ui.ink.shown(Ink.OUT).isEmpty(), "a different session id (the game restarted): cleared");
        ok(ui.ink.shown("map") == null, "(a run's layers are not made by that)");
        Ui fresh = new Ui();
        ok(fresh.ink.shown(Ink.OUT) == null && !fresh.ink.drawOut && !fresh.ink.drawIn, "the app launching afresh: empty, draw mode off");
        fresh.ink.track("S9", false, null);
        ok(fresh.ink.shown(Ink.OUT) == null, "the first session id seen is only noted");

        // ---- the strokes: whole pixels, 8 wide, an edge in a run ----
        ui = new Ui();
        ui.ink.track("S1", true, seed);
        frame(ui, run);
        ui.tap(PENCIL_X, ICON_Y);
        stroke(ui, 300, 500, 600, 500);
        Ink.Layer l = ui.ink.shown("map");
        int line = 0, edge = 0, other = 0;
        for (int y = 400; y < 600; y++) { int c = l.at(450, y); if (c == 1) line++; else if (c == 2) edge++; else if (c != 0) other++; }
        ok(line == Ink.PEN && edge == 2 * Ink.EDGE && other == 0, "in a run: the line is " + line + " points wide with " + edge + " of pale edge (8 and 2 x 4)");
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y);
        stroke(ui, 300, 500, 600, 500);
        l = ui.ink.shown(Ink.OUT);
        line = 0; edge = 0;
        for (int y = 400; y < 600; y++) { int c = l.at(450, y); if (c == 1) line++; else if (c == 2) edge++; }
        ok(line == Ink.PEN && edge == 0, "out of a run: " + line + " wide and no pale edge");
        stroke(ui, 300, 600, 500, 700);   // a diagonal: no half-covered points, only 0, 1 (all bytes are codes)
        boolean codes = true;
        for (int y = 590; y < 720; y++) for (int x = 290; x < 520; x++) if (l.at(x, y) > 1) codes = false;
        ok(codes, "a diagonal stroke is hard-stepped: every point is drawn or not");

        // ---- the eraser ----
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y);
        stroke(ui, 200, 500, 800, 500);
        l = ui.ink.shown(Ink.OUT);
        ok(ui.ink.size == 1 && ui.ink.eraserSize() == 48, "the eraser starts at Medium, 48");
        frame(ui, null);
        ok(java.util.Arrays.equals(p.pips(), new int[]{Style.INK_PALE, Style.INK_PALE, Style.PIP_DIM}), "pips (draw mode on, Medium): pale pale dim");
        ok(ui.tap(ERASER_X, ICON_Y) && ui.ink.tool == Ink.ERASER && ui.ink.size == 1, "the eraser tapped: the tool, Medium still");
        int[] sizes = new int[4];
        for (int i = 0; i < 4; i++) { ui.tap(ERASER_X, ICON_Y); frame(ui, null); sizes[i] = ui.ink.eraserSize(); }
        ok(java.util.Arrays.equals(sizes, new int[]{96, 24, 48, 96}), "tapping it again cycles Large, Small, Medium, Large: " + java.util.Arrays.toString(sizes));
        ok(java.util.Arrays.equals(p.pips(), new int[]{Style.INK_PALE, Style.INK_PALE, Style.INK_PALE}), "pips for Large: all three filled");
        ui.tap(ERASER_X, ICON_Y); frame(ui, null);
        ok(java.util.Arrays.equals(p.pips(), new int[]{Style.INK_PALE, Style.PIP_DIM, Style.PIP_DIM}), "pips for Small: one filled");
        // what each size clears from a line at y 496 to 503 (x 200 to 800)
        int[] cleared = new int[3];
        for (int sz = 0; sz < 3; sz++) {
            Ui u = new Ui();
            u.ink.track("S1", false, null);
            frame(u, null);
            u.tap(PENCIL_X, ICON_Y);
            stroke(u, 200, 500, 800, 500);
            u.ink.tool = Ink.ERASER; u.ink.size = sz;
            Ink.Layer q = u.ink.shown(Ink.OUT);
            int before = q.count();
            u.ink.begin(500, 500);
            u.ink.end();
            cleared[sz] = before - q.count();
            int d = Ink.SIZES[sz], half = d / 2;
            ok(q.at(500, 500) == 0 && q.at(500 - half + 2, 500) == 0 && q.at(500 + half - 3, 500) == 0, d + " px: the line is gone at the middle and near each edge of the disc");
            ok(q.at(500 - half - 3, 500) == 1 && q.at(500 + half + 2, 500) == 1, d + " px: the line is untouched just outside the disc");
        }
        ok(cleared[0] < cleared[1] && cleared[1] < cleared[2], "bigger sizes clear more: " + java.util.Arrays.toString(cleared));
        // a drag erases along its path, and the line starting a stroke draws a dot where tapped
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y);
        stroke(ui, 300, 300, 300, 300);
        ok(ui.ink.shown(Ink.OUT).at(300, 300) == 1 || ui.ink.shown(Ink.OUT).at(299, 299) == 1, "a tap in draw mode leaves a dot");
        // the eraser's ring: only while the finger is down with the eraser, at the true size
        for (int sz = 0; sz < 3; sz++) {
            ui = new Ui();
            ui.ink.track("S1", false, null);
            frame(ui, null);
            ui.tap(ERASER_X, ICON_Y);
            ui.ink.size = sz;
            frame(ui, null);
            ok(p.rects.stream().noneMatch(r -> r[3] == 1 && r[1] > 400 && r[1] < 800 && r[0] < 900) && !ui.ink.ringShown(), "no ring before a touch");
            ui.ink.begin(600, 600);
            frame(ui, null);
            float x0 = 9999, x1 = -1, y0 = 9999, y1 = -1;
            boolean ink = false, pale = false;
            for (float[] r : p.rects) {
                if (r[3] != 1 || r[1] < 400 || r[1] > 800 || r[0] > 900) continue;
                x0 = Math.min(x0, r[0]); x1 = Math.max(x1, r[0] + r[2]); y0 = Math.min(y0, r[1]); y1 = Math.max(y1, r[1] + 1);
                if ((int) r[4] == Style.INK_1) ink = true;
                if ((int) r[4] == Style.INK_PALE) pale = true;
            }
            int d = Ink.SIZES[sz];
            ok(ui.ink.ringShown() && ink && pale && x1 - x0 == d + 2 * Ink.EDGE && y1 - y0 == d + 2 * Ink.EDGE,
                    d + " px ring while touching: " + (int) (x1 - x0) + " x " + (int) (y1 - y0) + " across with its pale edges (" + (d + 8) + "), ink and pale");
            ui.ink.end();
            frame(ui, null);
            ok(!ui.ink.ringShown() && p.rects.stream().noneMatch(r -> r[3] == 1 && r[1] > 400 && r[1] < 800 && r[0] < 900), "no ring once the finger is up");
        }
        // the pencil with the pencil lit has no ring
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y);
        ui.ink.begin(600, 600);
        ok(!ui.ink.ringShown(), "the pencil shows no ring");
        ui.ink.end();

        // ---- pips follow draw mode, in a run and out of it ----
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ok(p.pips().length == 0, "waiting page, draw mode off: no pips");
        ui.tap(PENCIL_X, ICON_Y); frame(ui, null);
        ok(p.pips().length == 3, "Draw tapped: the pips appear (with the pencil lit; they show the eraser's size)");
        ui.tap(PENCIL_X, ICON_Y); frame(ui, null);
        ok(p.pips().length == 0, "Draw tapped back to the drawing: the pips are gone");
        ui = new Ui();
        ui.ink.track("S1", true, seed);
        frame(ui, run);
        ok(p.pips().length == 0, "in a run, draw mode off: no pips");
        ui.tap(ERASER_X, ICON_Y); frame(ui, run);
        ok(p.pips().length == 3 && ui.ink.drawIn, "the eraser tapped in a run: draw mode on, the pips show");
        ui.tap(PENCIL_X, ICON_Y); frame(ui, run);
        ok(ui.ink.drawIn && ui.ink.tool == Ink.PENCIL && p.pips().length == 3, "the pencil tapped while erasing: the pencil is the tool, draw mode stays");
        ui.tap(PENCIL_X, ICON_Y); frame(ui, run);
        ok(!ui.ink.drawIn && p.pips().length == 0, "the pencil tapped again: draw mode ends, the pips go");
        ui.tap(ERASER_X, ICON_Y); ui.ink.track("S1", false, null); frame(ui, null);
        ok(p.pips().length == 0, "the run ends in draw mode: no pips on the waiting page");

        // ---- nothing is drawn while a run starts or ends (taps are not taken) ----
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y);
        frame(ui, run);   // a run begins while on the waiting page in draw mode: the transition starts
        ok(!ui.ink.begin(300, 400), "while the run's transition runs, a touch does not draw");

        System.out.println(bad == 0 ? "InkCheck: all passed" : "InkCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }
}
