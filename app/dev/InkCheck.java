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
        int[] colours;
        Rec(File art) throws Exception { super(art); }
        void reset() { inks.clear(); sprites.clear(); rects.clear(); }
        @Override public void ink(Ink.Layer l, int line, int edge, int shade, int grain) { inks.add(l); colours = new int[]{line, edge, shade, grain}; }
        @Override public void sprite(String r, float x, float y, float z, float a) { sprites.add(r); }
        @Override public void rect(float x, float y, float w, float h, int argb) { rects.add(new float[]{x, y, w, h, argb}); }
        boolean drewDrawing() { for (String s : sprites) if (s.startsWith("dr") && !s.startsWith("draw_")) return true; return false; }
        /** The first pip's left edge, or -1 with no pips. */
        float pipX() {
            for (float[] r : rects) if (r[2] == 12 && r[3] == 12 && r[1] == Hud.DRAW_Y - 26 + 4) return r[0] - 4;
            return -1;
        }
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

    // ---- T154: the Map's strokes stay with their rooms ----

    /** The mock state read afresh, the player in the room at grid index `current`. */
    static Json.J at(String file, int current) throws Exception {
        Json.J s = Json.parse(new String(Files.readAllBytes(new File(file).toPath()), "UTF-8"));
        put(s.get("map"), "current", (double) current);
        return s;
    }

    @SuppressWarnings("unchecked")
    static void put(Json.J o, String key, Object value) { ((java.util.Map<String, Object>) o.raw()).put(key, value); }

    /** Adds one-cell rooms to a state's map, so the floor's box grows. */
    @SuppressWarnings("unchecked")
    static Json.J rooms(Json.J s, int... indices) {
        List<Object> list = (List<Object>) s.get("map").get("rooms").raw();
        for (int i : indices) {
            java.util.Map<String, Object> r = new java.util.LinkedHashMap<>();
            r.put("index", (double) i); r.put("shape", 1.0); r.put("type", 1.0); r.put("visited", Boolean.TRUE); r.put("display", 3.0);
            list.add(r);
        }
        return s;
    }

    /**
     * Where pixel (lx, ly) of the one-cell room at grid (gx, gy) is in follow view with the player in the one-cell room `current`:
     * that room's middle is at the map's (620, 540), rooms are 17 by 15 game pixels apart, 7 points to a pixel.
     */
    static float[] spot(int current, int gx, int gy, float lx, float ly) {
        return new float[]{620 + ((gx - current % 13) * 17 + lx - 9) * 7, 540 + ((gy - current / 13) * 15 + ly - 8) * 7};
    }

    /** The same on the mirrored map, which runs right to left. */
    static float[] mirrorSpot(int current, int gx, int gy, float lx, float ly) {
        return new float[]{620 + ((current % 13 - gx) * 17 + 9 - lx) * 7, 540 + ((gy - current / 13) * 15 + ly - 8) * 7};
    }

    static int code(Ui ui, float[] at) {
        Ink.Layer l = ui.ink.shown(ui.ink.key());
        return l == null ? 0 : l.at((int) at[0], (int) at[1]);
    }

    static void draw(Ui ui, float[] from, float[] to) {
        ui.ink.begin(from[0], from[1]);
        ui.ink.move(to[0], to[1]);
        ui.ink.end();
    }

    static void mapChecks(String file) throws Exception {
        String seed = at(file, 72).get("run").get("seed").str();
        Ui ui = pencil(at(file, 72), seed);
        // a line across the room at grid (7, 5), index 72
        draw(ui, spot(72, 7, 5, 3, 4), spot(72, 7, 5, 14, 4));
        ok(code(ui, spot(72, 7, 5, 9, 4)) == 1, "T154: a line across the current room");
        Ink.Layer map = ui.ink.shown("map");
        byte[] drawn = pixels(map);
        int version = map.version;
        frame(ui, at(file, 72));
        frame(ui, at(file, 72));
        ok(map.version == version, "frames with nothing moved do not draw the strokes again");
        frame(ui, at(file, 71));
        ok(code(ui, spot(71, 7, 5, 9, 4)) == 1 && code(ui, spot(72, 7, 5, 9, 4)) == 0, "the view follows the player next door: the line goes with its room");
        frame(ui, at(file, 72));
        ok(same(drawn, map), "and back: the same pixels as drawn");
        Json.J grown = rooms(at(file, 71), 14);   // grid (1, 1): the floor's box grows left and up
        frame(ui, grown);
        ok(code(ui, spot(71, 7, 5, 9, 4)) == 1 && code(ui, spot(71, 7, 5, 4, 4)) == 1, "a room uncovered left and up: the line keeps its room");

        // a floor wide enough that Select's whole-floor view is at zoom 3: origin (287, 381), box from grid (0, 0)
        ui = pencil(rooms(at(file, 72), 0, 12), seed);
        ui.ink.pen = Ink.BOLD;
        draw(ui, spot(72, 7, 5, 3, 4), spot(72, 7, 5, 14, 4));
        map = ui.ink.shown("map");
        drawn = pixels(map);
        ui.mapFollow = false;
        frame(ui, rooms(at(file, 72), 0, 12));
        float[] whole = {287 + (7 * 17 + 9) * 3, 381 + (5 * 15 + 4) * 3};
        int[] n = column(map, (int) whole[0], (int) whole[1] - 20, (int) whole[1] + 20);
        ok(n[1] == 10 && n[2] == 4, "Select's whole floor: the line is in the same room, thinner with it: " + n[1] + " and " + n[2] + " of edge (24 and 8 at 3 / 7)");
        frame(ui, rooms(at(file, 72), 0, 12));
        ui.tap(ERASER_X, ICON_Y);
        ok(ui.ink.ringSize() == Math.round(48 * 3 / 7f) && ui.ink.eraserSize() == 48, "the eraser's ring scales with the rooms: " + ui.ink.ringSize());
        ui.mapFollow = true;
        frame(ui, rooms(at(file, 72), 0, 12));
        ok(same(drawn, map) && ui.ink.ringSize() == 48, "Select again: the follow view's pixels as drawn");

        // what is drawn in the whole-floor view shows over the same room in follow view
        ui = pencil(rooms(at(file, 72), 0, 12), seed);
        ui.mapFollow = false;
        frame(ui, rooms(at(file, 72), 0, 12));
        draw(ui, new float[]{whole[0] - 15, whole[1]}, new float[]{whole[0] + 15, whole[1]});
        ui.mapFollow = true;
        frame(ui, rooms(at(file, 72), 0, 12));
        ok(code(ui, spot(72, 7, 5, 9, 4)) == 1, "drawn on the whole floor, it is in the same room up close");

        // shade and eraser go with the room too, the grain fixed to the drawing
        ui = pencil(at(file, 72), seed);
        ui.ink.pen = Ink.SHADE;
        draw(ui, spot(72, 7, 5, 4, 8), spot(72, 7, 5, 14, 8));
        ui.ink.tool = Ink.ERASER; ui.ink.size = 0;
        draw(ui, spot(72, 7, 5, 9, 8), spot(72, 7, 5, 9, 8));
        map = ui.ink.shown("map");
        byte[] a = new byte[60 * 40], b = new byte[60 * 40];
        float[] s0 = spot(72, 7, 5, 6, 8), s1 = spot(71, 7, 5, 6, 8);
        map.copy((int) s0[0], (int) s0[1] - 20, 60, 40, a);
        frame(ui, at(file, 71));
        map.copy((int) s1[0], (int) s1[1] - 20, 60, 40, b);
        ok(java.util.Arrays.equals(a, b) && code(ui, spot(71, 7, 5, 9, 8)) == 0 && code(ui, spot(71, 7, 5, 6, 8)) >= 3,
                "shade, its grain and a rubbed-out spot move together");

        // the player moves while the finger is down: no line across the jump
        ui = pencil(at(file, 72), seed);
        ui.ink.begin(500, 300);
        ui.ink.move(520, 300);
        frame(ui, at(file, 71));
        ui.ink.move(620, 300);
        ui.ink.move(640, 300);
        ui.ink.end();
        map = ui.ink.shown("map");
        ok(map.at(630, 300) == 1 && map.at(510 + 119, 300) == 1 && map.at(580, 300) == 0 && map.strokes() == 1, "a room change mid-stroke: both parts stay put, not joined, one stroke");

        // the mirror: each side its own strokes, mirrored with the rooms
        ui = pencil(at(file, 72), seed);
        draw(ui, spot(72, 7, 5, 3, 4), spot(72, 7, 5, 14, 4));
        Ink.Layer normal = ui.ink.shown("map");
        byte[] normalPx = pixels(normal);
        Json.J mirror = at(file, 72);
        put(mirror.get("map"), "mirrored", Boolean.TRUE);
        frame(ui, mirror);
        ok(p.inks.isEmpty() && "map-mirrored".equals(ui.ink.key()), "in the mirror world the other side's strokes are hidden");
        draw(ui, mirrorSpot(72, 7, 5, 2, 12), mirrorSpot(72, 7, 5, 8, 12));
        Json.J moved = at(file, 58);   // grid (6, 4): up and to the left on the floor, so right and up on screen
        put(moved.get("map"), "mirrored", Boolean.TRUE);
        frame(ui, moved);
        ok(code(ui, mirrorSpot(58, 7, 5, 5, 12)) == 1 && p.inks.size() == 1, "a mirrored stroke keeps its room through a move");
        twoFingers(ui, 300, 300);
        ok(ui.ink.shown("map-mirrored") == null && normal.strokes() == 1, "undo in the mirror takes back the mirror's stroke only");
        draw(ui, mirrorSpot(58, 7, 5, 2, 12), mirrorSpot(58, 7, 5, 8, 12));
        frame(ui, at(file, 72));
        ok(p.inks.size() == 1 && p.inks.get(0) == normal && same(normalPx, normal), "back: the first side's strokes as they were");
        Ink.Layer other = ui.ink.shown("map-mirrored");

        // floors: a new one clears both sides' Map strokes, nothing else
        ui.tap(1160, 742);
        frame(ui, at(file, 72));
        stroke(ui, 200, 500, 600, 500);
        ui.tap(1160, 602);
        Json.J noFloor = at(file, 72);
        put(noFloor, "floor", new java.util.LinkedHashMap<String, Object>());
        frame(ui, noFloor);
        ok(!normal.isEmpty() && !other.isEmpty(), "a state with no floor clears nothing");
        Json.J next = at(file, 72);
        put(next.get("floor"), "stage", 3.0);
        frame(ui, next);
        ok(ui.ink.shown("map") == null && ui.ink.shown("map-mirrored") == null && ui.ink.shown("items") != null && ui.ink.drawIn,
                "a new floor: both sides of the Map clear, Items keeps its strokes, draw mode stays");
        twoFingers(ui, 300, 300);
        ok(ui.ink.shown("map") == null, "and there is nothing from the last floor to undo back");

        // no rooms showing: fixed to the screen; the tied strokes wait
        ui = pencil(at(file, 72), seed);
        draw(ui, spot(72, 7, 5, 3, 4), spot(72, 7, 5, 14, 4));
        map = ui.ink.shown("map");
        drawn = pixels(map);
        Json.J hidden = at(file, 72);
        put(hidden.get("map"), "hidden", Boolean.TRUE);
        frame(ui, hidden);
        ok(map.isEmpty() && p.inks.isEmpty(), "a hidden map: the strokes on its rooms are not shown");
        draw(ui, new float[]{300, 800}, new float[]{500, 800});
        ok(map.at(400, 800) == 1, "drawn with no rooms: where the finger was");
        frame(ui, hidden);
        twoFingers(ui, 300, 300);
        ok(map.isEmpty() && map.strokes() == 1, "undo there takes back the screen stroke, not the one waiting on the rooms");
        draw(ui, new float[]{300, 800}, new float[]{500, 800});
        frame(ui, at(file, 71));
        ok(code(ui, spot(71, 7, 5, 9, 4)) == 1 && map.at(400, 800) == 1, "the map back: its strokes in their rooms, the screen one where it was");
        frame(ui, next);
        ok(ui.ink.shown("map") == null, "a new floor clears the screen strokes too");
    }

    /** A layer's codes, the whole of it. */
    static byte[] pixels(Ink.Layer l) {
        byte[] b = new byte[Ink.W * Ink.H];
        if (l != null) l.copy(0, 0, Ink.W, Ink.H, b);
        return b;
    }

    static boolean same(byte[] a, Ink.Layer l) { return java.util.Arrays.equals(a, pixels(l)); }

    /** A two-finger tap at (x, y) and (x + 150, y), as HudView passes it on: down 40 ms apart, both up at 120 ms. */
    static boolean twoFingers(Ui ui, float x, float y) {
        ui.ink.begin(x, y);
        ui.ink.second(x + 150, y, 40);
        ui.ink.end();
        return ui.ink.release(120);
    }

    /** A new app in a run (or on the waiting page), pencil out. */
    static Ui pencil(Json.J run, String seed) {
        Ui u = new Ui();
        u.ink.track("S1", run != null, run == null ? null : seed);
        frame(u, run);
        u.tap(PENCIL_X, ICON_Y);
        return u;
    }

    /** How many points of each code (0 to 4) a column holds from y0 to y1. */
    static int[] column(Ink.Layer l, int x, int y0, int y1) {
        int[] n = new int[5];
        for (int y = y0; y < y1; y++) n[l.at(x, y)]++;
        return n;
    }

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
        ui.tap(PENCIL_X, ICON_Y); ui.tap(PENCIL_X, ICON_Y);
        ok(ui.ink.drawIn && ui.ink.pen == Ink.SHADE, "two more taps: Bold, then Shade, still drawing");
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
        ui.tap(PENCIL_X, ICON_Y); ui.tap(PENCIL_X, ICON_Y);
        ok(ui.tap(PENCIL_X, ICON_Y) && !ui.ink.drawOut, "Draw tapped through Bold and Shade: back out of the mode");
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
        ok(line == 8 && edge == 2 * Ink.EDGE && other == 0, "in a run: the line is " + line + " points wide with " + edge + " of pale edge (8 and 2 x 4)");
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y);
        stroke(ui, 300, 500, 600, 500);
        l = ui.ink.shown(Ink.OUT);
        line = 0; edge = 0;
        for (int y = 400; y < 600; y++) { int c = l.at(450, y); if (c == 1) line++; else if (c == 2) edge++; }
        ok(line == 8 && edge == 0, "out of a run: " + line + " wide and no pale edge");
        stroke(ui, 300, 600, 500, 700);   // a diagonal: no half-covered points, only 0, 1 (all bytes are codes)
        boolean codes = true;
        for (int y = 590; y < 720; y++) for (int x = 290; x < 520; x++) if (l.at(x, y) > 1) codes = false;
        ok(codes, "a diagonal stroke is hard-stepped: every point is drawn or not");

        // ---- T153: the pencil's modes ----
        ui = new Ui();
        ui.ink.track("S1", true, seed);
        frame(ui, run);
        StringBuilder cycle = new StringBuilder();
        for (int i = 0; i < 5; i++) { ui.tap(PENCIL_X, ICON_Y); cycle.append(ui.ink.drawIn ? String.valueOf(ui.ink.pen) : "off").append(' '); }
        ok(cycle.toString().equals("0 1 2 off 0 "), "the pencil goes off, Fine, Bold, Shade, off, Fine: " + cycle);
        int[] filled = new int[3];
        for (int i = 0; i < 3; i++) {
            ui.ink.pen = i; frame(ui, run);
            for (int c : p.pips()) if (c == Style.INK_PALE) filled[i]++;
        }
        ok(java.util.Arrays.equals(filled, new int[]{1, 2, 3}), "1, 2 and 3 pips for Fine, Bold and Shade: " + java.util.Arrays.toString(filled));
        ui.ink.pen = Ink.BOLD;
        ui.tap(ERASER_X, ICON_Y); ui.tap(ERASER_X, ICON_Y);
        ui.tap(PENCIL_X, ICON_Y);
        ok(ui.ink.drawIn && ui.ink.tool == Ink.PENCIL && ui.ink.pen == Ink.BOLD, "from the eraser the pencil comes back in its last mode (Bold)");
        stroke(ui, 300, 300, 700, 300);
        l = ui.ink.shown("map");
        int[] n = column(l, 500, 250, 350);
        ok(n[1] == 24 && n[2] == 8 && n[3] + n[4] == 0, "Bold in a run: " + n[1] + " of line, " + n[2] + " of pale edge (24 and 2 x 4)");
        ui.ink.pen = Ink.SHADE;
        stroke(ui, 300, 500, 700, 500);
        n = column(l, 500, 440, 560);
        ok(n[3] + n[4] == 56 && n[1] + n[2] == 0, "Shade: " + (n[3] + n[4]) + " across, no pale edge");
        ui.tap(PENCIL_X, ICON_Y);   // Shade, then off: the frame is what paints
        frame(ui, run);
        ok(java.util.Arrays.equals(p.colours, new int[]{Style.INK_1, Style.INK_PALE, Style.INK_4, Style.SHADE_GRAIN}), "drawn in the line's ink, the pale edge, the grey and its grain");
        int plain = 0, grain = 0;
        for (int y = 476; y < 524; y++) for (int x = 320; x < 680; x++) { if (l.at(x, y) == 3) plain++; else if (l.at(x, y) == 4) grain++; }
        double share = grain / (double) (plain + grain);
        ok(plain + grain == 48 * 360 && share > 0.3 && share < 0.55, "the grain is a lighter speckle over the grey: " + Math.round(share * 100) + "%");
        byte[] was = new byte[400 * 56], now2 = new byte[400 * 56];
        l.copy(300, 472, 400, 56, was);
        ui.ink.drawIn = true; ui.ink.tool = Ink.PENCIL; ui.ink.pen = Ink.SHADE;
        stroke(ui, 700, 500, 300, 500);
        l.copy(300, 472, 400, 56, now2);
        ok(java.util.Arrays.equals(was, now2), "shading over shade changes nothing: the grain is fixed to the screen");
        // shade under line, in either order
        for (boolean shadeFirst : new boolean[]{true, false}) {
            Ui u = new Ui();
            u.ink.track("S1", true, seed);
            frame(u, run);
            u.tap(PENCIL_X, ICON_Y);
            for (int i = 0; i < 2; i++) {
                if ((i == 0) == shadeFirst) { u.ink.pen = Ink.SHADE; stroke(u, 300, 500, 700, 500); }
                else { u.ink.pen = Ink.FINE; stroke(u, 500, 400, 500, 600); }
            }
            Ink.Layer q = u.ink.shown("map");
            int line8 = 0, pale = 0, shade = 0;
            for (int x = 470; x < 530; x++) { int c = q.at(x, 500); if (c == 1) line8++; else if (c == 2) pale++; else if (c >= 3) shade++; }
            ok(line8 == 8 && pale == 8 && shade == 44, (shadeFirst ? "a line drawn over shade covers it" : "shade never covers a line or its edge") + " (" + line8 + " line, " + pale + " edge, " + shade + " shade)");
        }
        // the eraser takes lines, edges and shade alike
        ui.ink.tool = Ink.ERASER; ui.ink.size = 2;
        stroke(ui, 450, 300, 450, 500);
        boolean gone = true;
        for (int y = 290; y < 530; y++) if (l.at(450, y) != 0) gone = false;
        ok(gone, "the eraser removes the line, its edge and the shade");
        // out of a run Bold has no edge either
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y); ui.tap(PENCIL_X, ICON_Y);
        stroke(ui, 300, 500, 600, 500);
        n = column(ui.ink.shown(Ink.OUT), 450, 450, 550);
        ok(n[1] == 24 && n[2] == 0, "Bold out of a run: 24 wide, no pale edge");

        // ---- the eraser ----
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y);
        stroke(ui, 200, 500, 800, 500);
        l = ui.ink.shown(Ink.OUT);
        ok(ui.ink.size == 1 && ui.ink.eraserSize() == 48, "the eraser starts at Medium, 48");
        frame(ui, null);
        ok(java.util.Arrays.equals(p.pips(), new int[]{Style.INK_PALE, Style.PIP_DIM, Style.PIP_DIM}) && p.pipX() == Hud.PENCIL_LEFT + 6, "pips with the pencil (Fine): one filled, above the pencil");
        ok(ui.tap(ERASER_X, ICON_Y) && ui.ink.tool == Ink.ERASER && ui.ink.size == 1, "the eraser tapped: the tool, Medium still");
        frame(ui, null);
        ok(java.util.Arrays.equals(p.pips(), new int[]{Style.INK_PALE, Style.INK_PALE, Style.PIP_DIM}) && p.pipX() == Hud.ERASER_LEFT + 6, "pips with the eraser (Medium): two filled, above the eraser");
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
        ok(p.pips().length == 3, "Draw tapped: the pips appear");
        ui.tap(PENCIL_X, ICON_Y); ui.tap(PENCIL_X, ICON_Y); ui.tap(PENCIL_X, ICON_Y); frame(ui, null);
        ok(p.pips().length == 0, "Draw tapped back to the drawing: the pips are gone");
        ui = new Ui();
        ui.ink.track("S1", true, seed);
        frame(ui, run);
        ok(p.pips().length == 0, "in a run, draw mode off: no pips");
        ui.tap(ERASER_X, ICON_Y); frame(ui, run);
        ok(p.pips().length == 3 && ui.ink.drawIn, "the eraser tapped in a run: draw mode on, the pips show");
        ui.tap(PENCIL_X, ICON_Y); frame(ui, run);
        ok(ui.ink.drawIn && ui.ink.tool == Ink.PENCIL && p.pips().length == 3, "the pencil tapped while erasing: the pencil is the tool, draw mode stays");
        ui.tap(PENCIL_X, ICON_Y); ui.tap(PENCIL_X, ICON_Y); ui.tap(PENCIL_X, ICON_Y); frame(ui, run);
        ok(!ui.ink.drawIn && p.pips().length == 0, "the pencil tapped through its modes: draw mode ends, the pips go");
        ui.tap(ERASER_X, ICON_Y); ui.ink.track("S1", false, null); frame(ui, null);
        ok(p.pips().length == 0, "the run ends in draw mode: no pips on the waiting page");

        // ---- nothing is drawn while a run starts or ends (taps are not taken) ----
        ui = new Ui();
        ui.ink.track("S1", false, null);
        frame(ui, null);
        ui.tap(PENCIL_X, ICON_Y);
        frame(ui, run);   // a run begins while on the waiting page in draw mode: the transition starts
        ok(!ui.ink.begin(300, 400), "while the run's transition runs, a touch does not draw");

        // ---- T155: the two-finger tap ----
        ui = pencil(run, seed);
        ok(twoFingers(ui, 300, 300) && ui.ink.shown("map") == null, "a two-finger tap on an empty page: nothing drawn, no stray dot");
        stroke(ui, 200, 300, 600, 300);
        l = ui.ink.shown("map");
        byte[] one = pixels(l);
        ui.ink.pen = Ink.BOLD;
        stroke(ui, 400, 200, 400, 600);
        byte[] two = pixels(l);
        ui.ink.pen = Ink.SHADE;
        stroke(ui, 250, 450, 700, 450);
        byte[] three = pixels(l);
        ui.ink.tool = Ink.ERASER; ui.ink.size = 2;
        stroke(ui, 300, 250, 500, 500);
        ok(!same(three, l) && l.strokes() == 4, "(a Fine, a Bold, a Shade and an eraser stroke)");
        ok(twoFingers(ui, 800, 700) && same(three, l), "undo takes back the eraser stroke: everything it took is there again");
        ui.ink.tool = Ink.PENCIL;
        ok(twoFingers(ui, 800, 700) && same(two, l), "then the shade, leaving the lines as they were");
        ok(twoFingers(ui, 800, 700) && same(one, l), "then the Bold line");
        ok(twoFingers(ui, 800, 700) && ui.ink.shown("map") == null && l.strokes() == 0, "then the Fine one: the page is empty");
        ok(twoFingers(ui, 800, 700) && ui.ink.shown("map") == null, "a tap with nothing left does nothing");
        ui.ink.tool = Ink.ERASER;
        stroke(ui, 100, 100, 200, 100);
        ok(ui.ink.shown("map") == null && l.strokes() == 0, "an eraser stroke over blank paper is not one to undo");

        // the line the first finger started is dropped
        ui = pencil(run, seed);
        stroke(ui, 200, 300, 600, 300);
        l = ui.ink.shown("map");
        stroke(ui, 200, 500, 600, 500);
        ui.ink.begin(800, 700);
        ui.ink.move(810, 706);
        ui.ink.second(900, 700, 100);
        ui.ink.move(812, 708);
        ui.ink.secondMove(906, 704);
        ui.ink.end();
        ok(ui.ink.release(300) && l.at(800, 700) == 0 && l.at(812, 708) == 0 && l.at(400, 500) == 0 && l.at(400, 300) == 1 && l.strokes() == 1,
                "both up at 300 ms, each having moved a little: the first finger's line goes, and one stroke before it");
        ui.ink.begin(800, 700);
        ui.ink.second(900, 700, 50);
        ui.ink.end();
        ui.ink.tool = Ink.ERASER;
        ok(ui.ink.release(100) && ui.ink.shown("map") == null, "the finger-lift order does not matter; the first stroke goes too");
        // what is not a two-finger tap
        ui = pencil(run, seed);
        stroke(ui, 200, 300, 600, 300);
        l = ui.ink.shown("map");
        ui.ink.begin(200, 600); ui.ink.move(500, 600); ui.ink.second(800, 700, 100); ui.ink.end();
        ok(!ui.ink.release(150) && l.at(400, 600) == 1 && l.at(400, 300) == 1, "a second finger once the line is under way: no undo, the line stays");
        ui.ink.begin(200, 700); ui.ink.second(800, 700, 320); ui.ink.end();
        ok(!ui.ink.release(330) && l.at(200, 700) == 1, "a second finger landing late: no undo");
        ui.ink.begin(200, 800); ui.ink.second(800, 800, 100); ui.ink.move(500, 800); ui.ink.end();
        ok(!ui.ink.release(200) && l.at(400, 800) == 1, "a second finger resting while the first draws on: no undo, the line stays");
        ui.ink.begin(200, 900); ui.ink.second(800, 900, 100); ui.ink.end();
        ok(!ui.ink.release(301), "lifted after 300 ms: no undo");
        ui.ink.begin(200, 150); ui.ink.second(800, 150, 100); ui.ink.secondMove(800, 200); ui.ink.end();
        ok(!ui.ink.release(150), "the second finger moved: no undo");
        ui.ink.begin(200, 150); ui.ink.second(1160, 700, 100); ui.ink.end();
        ok(!ui.ink.release(150), "the second finger on the icon column: no undo");
        ui.ink.begin(200, 150); ui.ink.second(800, 150, 100); ui.ink.noTap(); ui.ink.end();
        ok(!ui.ink.release(150), "a third finger or a cancelled touch: no undo");
        int kept = l.strokes();
        ui.ink.drawIn = false;
        ok(!ui.ink.begin(300, 300), "(draw mode off)");
        ui.ink.second(500, 300, 40);
        ok(!ui.ink.release(100) && l.strokes() == kept, "no undo outside draw mode");

        // at least 20 deep
        ui = pencil(run, seed);
        for (int i = 0; i < 25; i++) { ui.ink.begin(100 + 30 * i, 300); ui.ink.end(); }
        l = ui.ink.shown("map");
        for (int i = 0; i < 20; i++) twoFingers(ui, 500, 700);
        ok(l.strokes() == 5 && l.at(100, 300) == 1 && l.at(100 + 30 * 4, 300) == 1 && l.at(100 + 30 * 5, 300) == 0, "20 undos in a row take back 20 strokes, one each");

        // each page has its own history, and it goes with the page's clear
        ui = pencil(run, seed);
        stroke(ui, 200, 300, 600, 300);
        l = ui.ink.shown("map");
        ui.tap(1160, 742);
        frame(ui, run);
        stroke(ui, 200, 500, 600, 500);
        Ink.Layer items = ui.ink.shown("items");
        twoFingers(ui, 800, 700);
        twoFingers(ui, 800, 700);
        ok(items.strokes() == 0 && l.strokes() == 1 && l.at(400, 300) == 1, "undo on Items leaves the Map's strokes alone");
        stroke(ui, 200, 500, 600, 500);
        ui.ink.track("S1", false, null);
        ui.ink.track("S1", true, seed);
        ok(ui.ink.shown("map") == null && ui.ink.shown("items") == null, "(a run ends: the pages clear)");
        ui.ink.drawIn = true;
        stroke(ui, 200, 800, 300, 800);
        ui.tap(1160, 602);
        frame(ui, run);
        twoFingers(ui, 800, 700);
        ok(ui.ink.shown("map") == null, "after a clear there is nothing from before to bring back");
        ui = pencil(null, seed);
        stroke(ui, 200, 300, 600, 300);
        stroke(ui, 200, 500, 600, 500);
        twoFingers(ui, 800, 700);
        l = ui.ink.shown(Ink.OUT);
        ok(l.at(400, 500) == 0 && l.at(400, 300) == 1, "the waiting page undoes the same way");

        mapChecks(a[1]);

        System.out.println(bad == 0 ? "InkCheck: all passed" : "InkCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }
}
