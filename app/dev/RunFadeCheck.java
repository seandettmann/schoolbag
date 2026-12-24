package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * F2 and W3 (run start and run end: the black hold) checks, off the device: the pure timing of every layer (page, wall, black,
 * HUD) through the out leg, the hold (at least 3.0 s, longer while the next state's data is late) and the way back; the frames
 * Hud.draw makes at 0, 150, 300, 800, 500, 799, 800, 1100, 1400, 1600 and 1800 ms of a run starting, and most of those of a run ending (a
 * recording painter notes each layer's opacity: the black, the wall, the parchment, the page's contents, the HUD); the hold at
 * mid-point shows the parchment alone on pure black; a run turning round; the 10 s grace (silence that is not a run's end,
 * and no hold on a quick return); and a floor change (no black).
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.RunFadeCheck <art bundle> <state.json (mod.heartsOnTop true)>
 */
public final class RunFadeCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) < 0.01f; }

    /** The spec's smoothstep, written out again here so the check does not lean on the code it checks. */
    private static float sm(double x) { x = Math.max(0, Math.min(1, x)); return (float) (x * x * (3 - 2 * x)); }

    /** Records each region's opacity (its own times its group's) per frame, and the floor tiles. */
    static final class Rec extends SwapCheck.Rec {
        float group = 1f;
        final List<Float> stack = new ArrayList<>();
        final List<String> tiles = new ArrayList<>();
        final List<Float> blacks = new ArrayList<>();   // each full-screen pure black rect's opacity
        final java.util.Map<String, List<Float>> seen = new java.util.HashMap<>();
        Rec(java.io.File art) throws Exception { super(art); }
        void reset() { clear(); tiles.clear(); seen.clear(); blacks.clear(); group = 1f; stack.clear(); }
        @Override public void rect(float x, float y, float w, float h, int argb) {
            float al = (argb >>> 24) / 255f * group;
            if ((argb & 0xFFFFFF) == 0 && w >= 1240) { blacks.add(al); names.add("black"); calls.add(new float[]{x, y, w, h, 0, 0, 0, al}); return; }
            names.add("rect"); calls.add(new float[]{x, y, w, h, 0, 0, 0, al});
        }
        @Override public void text(Face face, float size, String t, float x, float baseline, int argb) {
            names.add("text"); calls.add(new float[]{x, baseline, 0, 0, 0, 0, 0, (argb >>> 24) / 255f * group});
        }
        @Override public boolean picture(String kind, int id, float x, float y, float z, float al, boolean trim) { return super.picture(kind, id, x, y, z, al * group, trim); }
        /** The black's opacity this frame (0 when none is drawn). */
        float black() { float m = 0; for (float b : blacks) m = Math.max(m, b); return m; }
        /** Everything drawn after the black but the parchment is invisible (opacity 0): the hold's parchment alone (the floor is under the black). */
        boolean parchmentAlone() {
            int from = names.indexOf("black");
            if (from < 0) return false;
            for (int i = from + 1; i < names.size(); i++) if (!names.get(i).equals("paper3ds") && calls.get(i)[7] > 0.0001f) return false;
            return true;
        }
        @Override public void group(float a) { stack.add(group); group *= a; }
        @Override public void endGroup() { group = stack.remove(stack.size() - 1); }
        @Override public void tile(String r, float x, float y, float w, float h, float z) { tiles.add(r); }
        @Override public void spritePart(String r, int sx, int sy, int sw, int sh, float x, float y, float z, float al) {
            seen.computeIfAbsent(r, k -> new ArrayList<>()).add(al * group);
            super.spritePart(r, sx, sy, sw, sh, x, y, z, al * group);
        }
        float of(String region) { List<Float> l = seen.get(region); return l == null ? -1f : l.get(0); }
        /** W1: the page's contents' opacity: the waiting page's big drawing (no title any more), or -1 when it is not drawn. */
        float page() { for (String k : seen.keySet()) if (k.startsWith("drb")) return seen.get(k).get(0); return -1f; }
        int count(String region) { List<Float> l = seen.get(region); return l == null ? 0 : l.size(); }
        /** The first map room's opacity (the HUD's, through its group), or -1 when no room is drawn. */
        float hud() { for (String k : seen.keySet()) if (k.startsWith("mr-")) return seen.get(k).get(0); return -1f; }
    }

    private static int pageAt(Rec r) { for (int i = 0; i < r.names.size(); i++) if (r.names.get(i).startsWith("drb")) return i; return -1; }

    private static boolean sameCalls(Rec a, Rec b) {
        if (!a.names.equals(b.names) || a.calls.size() != b.calls.size()) return false;
        for (int i = 0; i < a.calls.size(); i++) if (!java.util.Arrays.equals(a.calls.get(i), b.calls.get(i))) return false;
        return a.tiles.equals(b.tiles);
    }


    /** What the spec says at ms into a run start whose way back begins at r (the page, wall, black and HUD opacities), written out here. */
    private static float[] startAt(long ms, long r) {
        if (ms < r) return new float[]{1 - sm(ms / 300.0), 1 - sm((ms - 200) / 600.0), 1, 0};
        long s = ms - r;
        return new float[]{0, 0, 1 - sm(s / 600.0), sm((s - 600) / 400.0)};
    }

    /** The same for a run end: the HUD out, the floor to black, then the wall in and the page and its icons last. */
    private static float[] endAt(long ms, long r) {
        if (ms < r) return new float[]{0, 0, sm((ms - 200) / 600.0), 1 - sm(ms / 300.0)};
        long s = ms - r;
        return new float[]{sm((s - 600) / 400.0), sm(s / 600.0), s >= RunFade.IN_MS ? 0 : 1, 0};   // settled: the wall alone covers the floor, no black is drawn
    }

    private static boolean layers(RunFade f, float[] e) {
        return near(f.pageAlpha(), e[0]) && near(f.wallAlpha(), e[1]) && near(f.blackAlpha(), e[2]) && near(f.hudAlpha(), e[3]);
    }

    private static String show(RunFade f) {
        return "page " + f.pageAlpha() + ", wall " + f.wallAlpha() + ", black " + f.blackAlpha() + ", HUD " + f.hudAlpha();
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        java.io.File art = new java.io.File(a[0]);
        String base = new String(java.nio.file.Files.readAllBytes(new java.io.File(a[1]).toPath()), "UTF-8");
        Json.J items = Json.parse(new String(Files_read(art, "data/items.json"), "UTF-8"));
        Words w = new Words(new java.util.HashMap<String, String>(), items);
        Json.J run = Json.parse(base);
        Json.J late = Json.parse(base);   // the same run with no room yet: its data is not all in
        ((java.util.Map<String, Object>) late.raw()).remove("room");
        ok(RunFade.dataIn(run) && !RunFade.dataIn(late) && !RunFade.dataIn(null), "dataIn: a state with its room and floor is ready, one without its room is not");
        ok(RunFade.OUT_MS == 800 && RunFade.IN_MS == 1000, "the spec's numbers: out 0.8 s, no minimum hold, the way back 1.0 s");
        long[] ts = {0, 150, 300, 500, 799, 800, 1100, 1400, 1600, 1800};
        final int black = 5, last = ts.length - 1;   // where 800 ms and the settled frame sit in ts

        // ---- the pure timing: a run start, data in early ----
        RunFade rf = new RunFade();
        rf.track(null, 100);
        ok(rf.settled() && layers(rf, new float[]{1, 1, 0, 0}), "first call with no run: the page alone, no black (" + show(rf) + ")");
        rf.track(run, 1000);
        ok(!rf.settled() && rf.elapsed() == 0 && layers(rf, startAt(0, 800)), "a run starting: the fade begins at 0, the page still all there, black under the wall");
        for (long ms : ts) {
            rf.track(run, 1000 + ms);
            ok(layers(rf, startAt(ms, 800)) && !rf.holding() && (ms == 1800) == rf.settled(), "start at " + ms + " ms: " + show(rf));
        }
        ok(rf.settled() && rf.hudAlpha() == 1f && rf.wallAlpha() == 0f && rf.pageAlpha() == 0f && rf.blackAlpha() == 0f, "at 1800 ms: settled, the HUD alone, no black");
        rf.track(run, 9000);
        ok(rf.settled() && rf.held() == null, "and it stays there, nothing held");
        // data in early: no hold, the way back begins as the black is reached (Sean, Dec 21)
        RunFade h = new RunFade();
        h.track(null, 0); h.track(run, 500);
        h.track(run, 500 + 799);
        ok(!h.holding() && h.releasedAt() < 0, "at 799 ms the out leg is not done");
        h.track(run, 500 + 800);
        ok(h.releasedAt() == 800 && !h.holding() && near(h.blackAlpha(), 1), "data in: the way back begins at 800 ms (" + show(h) + ")");
        // a frame long after (the app was away) still counts the way back from when it was due
        RunFade lag = new RunFade();
        lag.track(null, 0); lag.track(run, 100);
        lag.track(run, 100 + 1100);
        ok(lag.releasedAt() == 800 && near(lag.blackAlpha(), 1 - sm(300 / 600.0)), "a late frame (1100 ms): the way back counts from 800, not from the frame (" + show(lag) + ")");
        lag.track(run, 100 + 9000);
        ok(lag.settled() && lag.hudAlpha() == 1f, "a frame after the app was away a long time: settled on the HUD");
        // the data is late: the hold goes on until it arrives, then the way back begins at once
        RunFade dl = new RunFade();
        dl.track(null, 0); dl.track(late, 1000);
        for (long ms : new long[]{800, 3800, 5199}) {
            dl.track(late, 1000 + ms);
            ok(dl.holding() && dl.releasedAt() < 0 && layers(dl, startAt(ms, Long.MAX_VALUE)), "data late: still holding at " + ms + " ms, black (" + show(dl) + ")");
        }
        dl.track(run, 1000 + 5200);
        ok(dl.releasedAt() == 5200 && layers(dl, startAt(5200, 5200)), "the data arrives at 5200 ms: the hold (4.4 s) ends then, black begins to lift");
        dl.track(run, 1000 + 5200 + 800);
        ok(near(dl.hudAlpha(), 0.5f) && near(dl.blackAlpha(), 0), "800 ms after: the floor is in and the HUD is half way (" + show(dl) + ")");
        dl.track(run, 1000 + 5200 + 1000);
        ok(dl.settled() && dl.hudAlpha() == 1f, "and the HUD is up at 1000 ms after");
        // the data never comes (the mod's floor and room section keeps failing while the game answers): the hold ends at its cap, 8.0 s from the black
        ok(RunFade.HOLD_MAX == 8000 && RunFade.HOLD_CAP == 8800, "the cap: the hold is at most 8.0 s, from 0.8 s to 8.8 s");
        RunFade nv = new RunFade();
        nv.track(null, 0); nv.track(late, 1000);
        for (long ms : new long[]{3800, 6000, 8799}) {
            nv.track(late, 1000 + ms);
            ok(nv.holding() && nv.releasedAt() < 0 && near(nv.blackAlpha(), 1), "no data: still holding at " + ms + " ms (" + show(nv) + ")");
        }
        nv.track(late, 1000 + 8800);
        ok(nv.releasedAt() == 8800 && !nv.holding() && nv.releasedAt() - RunFade.OUT_MS == RunFade.HOLD_MAX, "no data: the way back begins at the cap, 8800 ms (a hold of 8.0 s)");
        nv.track(late, 1000 + 8800 + 800);
        ok(near(nv.blackAlpha(), 0) && near(nv.hudAlpha(), 0.5f), "and the HUD comes back without its floor data (" + show(nv) + ")");
        nv.track(late, 1000 + 8800 + 1000);
        ok(nv.settled() && nv.hudAlpha() == 1f && nv.blackAlpha() == 0f, "and settles: black never hangs");
        RunFade nl = new RunFade();
        nl.track(null, 0); nl.track(late, 100); nl.track(late, 100 + 20_000);
        ok(nl.settled() && nl.hudAlpha() == 1f, "no data and one frame long after (the app was away): settled on the HUD");
        { RunFade nc = new RunFade(); nc.track(null, 0); nc.track(late, 100); nc.track(late, 100 + 12_000);
          ok(nc.settled(), "a frame well past the cap, no data: the way back counted from the cap (done by 9.8 s)"); }
        { RunFade nc = new RunFade(); nc.track(null, 0); nc.track(late, 100); nc.track(late, 100 + 9000);
          ok(nc.releasedAt() == 8800 && near(nc.blackAlpha(), 1 - sm(200 / 600.0)), "a frame 200 ms past the cap, no data: counted from 8800, not from the frame (" + show(nc) + ")"); }
        // the data arrives just before the cap: as without a cap
        RunFade nb = new RunFade();
        nb.track(null, 0); nb.track(late, 1000);
        nb.track(late, 1000 + 8799);
        nb.track(run, 1000 + 8799);
        ok(nb.releasedAt() == 8799 && nb.holding() == false, "data at 8799 ms, just before the cap: the way back begins then, as without a cap");
        ok(nb.wakeAt(0) == 33, "and the way back asks for a frame every 33 ms");
        { RunFade w2 = new RunFade(); w2.track(null, 0); w2.track(late, 1000); w2.track(late, 1000 + 8700);
          ok(w2.wakeAt(1000 + 8700) == 1000 + 8700 + 100, "waiting for data near the cap: the next frame is asked for at the cap, not later"); }
        // the run's end is the mirror: the HUD out, the floor to black, the wall in, the page and its icons last
        rf.track(null, 10_000);
        ok(!rf.settled() && rf.held() == run && layers(rf, endAt(0, 800)), "run end: begins from the HUD and holds the last state");
        for (long ms : new long[]{0, 150, 300, 799, 800, 1100, 1400, 1600, 1800}) {
            rf.track(null, 10_000 + ms);
            ok(layers(rf, endAt(ms, 800)) && !rf.holding() && (ms == 1800) == rf.settled() && (ms == 1800) == (rf.held() == null), "end at " + ms + " ms, no hold: " + show(rf));
        }
        ok(rf.settled() && rf.pageAlpha() == 1f && rf.wallAlpha() == 1f && rf.blackAlpha() == 0f && rf.hudAlpha() == 0f, "at 1800 ms: the page alone, nothing held");
        { Json.J dead = Json.parse("{\"inRun\":true,\"mod\":{\"saysExit\":true},\"death\":{\"gameOver\":true}}");
          Json.J old = Json.parse("{\"inRun\":true,\"mod\":{},\"death\":{\"gameOver\":true}}");
          Json.J alive = Json.parse("{\"inRun\":true,\"mod\":{\"saysExit\":true},\"death\":{\"gameOver\":false}}");
          ok(RunFade.waitsForExit(dead, true) && !RunFade.waitsForExit(dead, false) && !RunFade.waitsForExit(old, true)
                  && !RunFade.waitsForExit(alive, true) && !RunFade.waitsForExit(null, true), "silence after a death waits for the exit: UDP and a mod that says so only"); }
        { // the page's contents are absent for the whole of the hold and the wall's coming back
            RunFade e = new RunFade();
            e.track(run, 0); e.track(null, 1000);
            boolean none = true;
            for (long ms = 300; ms < 800 + 600; ms += 10) { e.track(null, 1000 + ms); if (e.pageAlpha() > 0f) none = false; }
            ok(none, "no page contents until 600 ms into the way back (the wall first, the page and icons last)");
        }
        // black is pure: opacity 1 for as long as the run's data is missing, and the wall and the HUD are 0
        { RunFade e = new RunFade(); e.track(null, 0); e.track(late, 0);
          boolean pure = true;
          for (long ms = 800; ms < 3800; ms += 13) { e.track(late, ms); if (e.blackAlpha() != 1f || e.wallAlpha() != 0f || e.hudAlpha() != 0f || e.pageAlpha() != 0f) pure = false; }
          ok(pure, "while the data is missing (800 to 3800 ms) black is 1.0 with every other layer 0"); }
        // the first call with a run live (a checks' frame, an app joining) is a settled HUD, never a fade
        RunFade j = new RunFade();
        j.track(run, 0);
        ok(j.settled() && j.hudAlpha() == 1f && j.blackAlpha() == 0f, "the first frame with a run live is settled");

        // ---- turning round ----
        // a start whose run is gone again in the out leg: no jump, and no hold on the way back to the page
        RunFade tr = new RunFade();
        tr.track(null, 0); tr.track(run, 100); tr.track(run, 400);
        String before = show(tr);
        tr.track(null, 400);
        ok(show(tr).equals(before), "a run gone 300 ms into its start: no jump (" + before + ")");
        tr.track(null, 100 + 800 + 300);
        ok(tr.releasedAt() == 800 && near(tr.wallAlpha(), sm(300 / 600.0)) && near(tr.blackAlpha(), 1) && tr.pageAlpha() == 0f, "the page comes back (wall first) from the black at once (" + show(tr) + ")");
        tr.track(null, 100 + 800 + 1000);
        ok(tr.settled() && tr.pageAlpha() == 1f && tr.held() == null, "and the page is back");
        // a run ending whose game returns after the grace, in the out leg and then with its data late
        RunFade rt = new RunFade();
        rt.track(run, 0); rt.track(null, 100); rt.track(null, 400);
        before = show(rt);
        rt.track(late, 400);
        ok(show(rt).equals(before) && rt.held() == null, "the game returning 300 ms into the end: no jump (" + before + ")");
        rt.track(late, 100 + 3800 + 500);
        ok(rt.holding() && rt.blackAlpha() == 1f && rt.hudAlpha() == 0f, "its data is not all in: the hold goes on until it arrives (" + show(rt) + ")");
        rt.track(run, 100 + 5000);
        rt.track(run, 100 + 5000 + 800);
        ok(rt.releasedAt() == 5000 && near(rt.blackAlpha(), 0) && near(rt.hudAlpha(), 0.5f), "the data arrives: the floor and the HUD come back (" + show(rt) + ")");

        // ---- the grace: silence is not a run's end until RunFade.GRACE has passed, and no hold on a quick return ----
        ok(!RunFade.graceOver(9999 + 5000, 5000) && !RunFade.graceOver(10000 + 5000, 5000) && RunFade.graceOver(10001 + 5000, 5000), "graceOver: 10 s of silence is kept, more is the run's end");
        ok(RunFade.GRACE == 10_000, "the grace is T55's 10 seconds");
        // HudView keeps its state through the grace (so the HUD is live) and drops it after: the same decisions drive RunFade here
        RunFade g = new RunFade();
        long lastAnswer = 0;
        g.track(run, 0);
        boolean everMoved = false;
        for (long t = 1000; t <= 10_000; t += 1000) {
            boolean live = !RunFade.graceOver(t, lastAnswer);
            g.track(live ? run : null, t);
            if (!g.settled() || g.holding() || g.blackAlpha() > 0f) everMoved = true;
        }
        ok(!everMoved && g.hudAlpha() == 1f, "9 s of silence (a floor loading) and then 10 s: the HUD never moves, no hold, no black");
        lastAnswer = 12_000;   // the game answers again inside the grace
        g.track(run, 12_000);
        ok(g.settled() && g.hudAlpha() == 1f && g.blackAlpha() == 0f, "the game comes back inside the grace: the HUD is as it was (no fade out, no hold, no bounce back)");
        boolean live = !RunFade.graceOver(12_000 + 10_001, lastAnswer);
        g.track(live ? run : null, 12_000 + 10_001);
        ok(!live && !g.settled() && g.elapsed() == 0 && g.hudAlpha() == 1f && g.blackAlpha() == 0f, "more than 10 s of silence is the run's end: the fade starts then, from the full HUD");

        // ---- a run loading: black with no state, however long, until the run or the flag going ----
        { RunFade e = new RunFade(); e.track(null, 0); e.loading = true; e.track(null, 100);
          e.track(null, 900); boolean held = e.holding();
          e.track(null, 15_000);
          ok(held && e.holding() && e.blackAlpha() == 1f && e.wakeAt(15_000) == 15_250, "loading: black is held past the cap, next frame in 250 ms (" + show(e) + ")");
          e.loading = false; e.track(run, 15_100);
          ok(!e.holding(), "the run arrives: the way back begins"); e.track(run, 17_000);
          ok(e.settled() && e.hudAlpha() == 1f, "and settles on the HUD"); }
        { RunFade e = new RunFade(); e.track(null, 0); e.loading = true; e.track(null, 100); e.track(null, 1000);
          e.loading = false; e.track(null, 21_000); e.track(null, 23_000);
          ok(e.settled() && e.pageAlpha() == 1f, "loading given up: back to the page"); }

        // ---- Hud.draw: the layers of each frame ----
        Rec p = new Rec(art);
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.everAnswered = true;
        ui.tab = "map";
        ui.mapFollow = false;
        // the page before the run (state null), settled
        p.reset(); Hud.draw(p, null, ui, w, 1000);
        ok(p.of("wel_bg") == 1f && p.count("paper3ds") == 6 && p.page() == 1f && p.hud() < 0 && p.black() == 0f && ui.hits.size() > 0, "between runs: wall, parchment, page contents; no HUD, no black; taps on the icons");
        // a run starts at t0
        long t0 = 2000;
        List<Rec> start = new ArrayList<>();
        for (long ms : ts) {
            ui.wakeAt = Long.MAX_VALUE;
            Rec r = new Rec(art);
            Hud.draw(r, run, ui, w, t0 + ms);
            start.add(r);
            float[] e = startAt(ms, 800);
            if (ms == 1800) {
                ok(r.of("wel_bg") < 0 && r.page() < 0 && near(r.hud(), 1f) && r.black() == 0f && ui.wakeAt == Long.MAX_VALUE, "start at 1800 ms: the HUD alone, no black, nothing asks for a redraw");
                continue;
            }
            boolean wallOk = e[1] > 0 ? near(r.of("wel_bg"), e[1]) : r.of("wel_bg") < 0;
            boolean pageOk = e[0] > 0 ? near(r.page(), e[0]) : r.page() < 0;
            ok(wallOk && pageOk && near(Math.max(0, r.hud()), e[3]) && near(r.black(), e[2]) && r.count("paper3ds") == 6 && r.of("paper3ds") == 1f
                    && ui.hits.isEmpty() && ui.wakeAt != Long.MAX_VALUE,
                    "start at " + ms + " ms: black " + r.black() + ", wall " + r.of("wel_bg") + ", page " + r.page() + ", HUD " + r.hud() + ", parchment drawn once at full, no taps, next frame asked");
        }
        Rec mid = start.get(black);
        ok(mid.parchmentAlone() && near(mid.black(), 1f) && mid.of("paper3ds") == 1f, "at 800 ms: the parchment alone, over a pure black (#000000) of full opacity");
        // while waiting for data the next frame is asked for at the backstop, not every 33 ms
        Ui uw = new Ui(); uw.firstDone = true; uw.tab = "map"; uw.mapFollow = false;
        Hud.draw(new Rec(art), null, uw, w, 1000);
        uw.wakeAt = Long.MAX_VALUE; Hud.draw(new Rec(art), late, uw, w, 5000);
        uw.wakeAt = Long.MAX_VALUE; Hud.draw(new Rec(art), late, uw, w, 5000 + 2300);
        ok(uw.wakeAt == 5000 + 2300 + 250, "waiting for data: the next frame in 250 ms (wake at " + (uw.wakeAt - 5000) + " ms)");
        uw.wakeAt = Long.MAX_VALUE; Hud.draw(new Rec(art), run, uw, w, 5000 + 3801);
        ok(uw.wakeAt == 5000 + 3801 + 33, "and every 33 ms on the way back");
        ok(start.get(0).tiles.equals(start.get(last).tiles) && !start.get(0).tiles.isEmpty() && start.get(black).tiles.equals(start.get(0).tiles), "the floor under it is the run's own at every step, through the hold (its tiles: " + start.get(0).tiles + ")");
        Rec fresh = new Rec(art);
        { Ui u = new Ui(); u.firstDone = true; u.tab = "map"; u.mapFollow = false; Hud.draw(fresh, run, u, w, 9000); }
        ok(sameCalls(start.get(last), fresh) && fresh.black() == 0f, "after the fade the frame draws exactly what a never-moved HUD frame does (" + fresh.calls.size() + " calls)");
        // the parchment under everything, and before the page and the HUD
        ok(start.get(1).names.indexOf("wel_bg") < start.get(1).names.indexOf("paper3ds") && start.get(1).names.indexOf("paper3ds") < pageAt(start.get(1)),
                "order: wall, then parchment, then the page's contents");
        // the data is late through Hud.draw: the black stays until the state with its room comes
        Ui ul = new Ui(); ul.firstDone = true; ul.tab = "map"; ul.mapFollow = false;
        Hud.draw(new Rec(art), null, ul, w, 1000);
        for (long ms : new long[]{0, 800, 3800, 5999}) {
            Rec r = new Rec(art);
            Hud.draw(r, late, ul, w, 2000 + ms);
            ok(ms == 0 ? near(r.black(), 1f) : r.parchmentAlone() && near(r.black(), 1f) && ul.runFade.holding(), "data late, " + ms + " ms: black" + (ms == 0 ? "" : " and the parchment alone (still holding)"));
        }
        Rec rl = new Rec(art);
        Hud.draw(new Rec(art), run, ul, w, 2000 + 6000);
        Hud.draw(rl, run, ul, w, 2000 + 6000 + 300);
        ok(near(rl.black(), 1 - sm(300 / 600.0)) && ul.runFade.releasedAt() == 6000, "the room arrives at 6000 ms: the floor starts to come in (black " + rl.black() + ")");
        // the data never comes through Hud.draw: the black lifts at the cap and the HUD comes back
        Ui un = new Ui(); un.firstDone = true; un.tab = "map"; un.mapFollow = false;
        Hud.draw(new Rec(art), null, un, w, 1000);
        Hud.draw(new Rec(art), late, un, w, 2000);
        Rec nh = new Rec(art);
        Hud.draw(nh, late, un, w, 2000 + 8799);
        ok(nh.parchmentAlone() && near(nh.black(), 1f) && un.runFade.holding(), "no data, 8799 ms: still the parchment alone on black");
        Rec nh2 = new Rec(art);
        Hud.draw(nh2, late, un, w, 2000 + 8800 + 800);
        ok(near(nh2.black(), 0f) && near(Math.max(0, nh2.hud()), 0.5f), "no data, 800 ms after the cap: the floor is in, the HUD half way");
        // a run ends at t1: the last state is gone (HudView drops it after the grace), the HUD fades out from the held one
        long t1 = 20_000;
        Hud.draw(new Rec(art), run, ui, w, t1 - 1);
        for (long ms : new long[]{0, 150, 300, 800, 1100, 1400, 1600, 1800}) {   // the end has no hold
            ui.wakeAt = Long.MAX_VALUE;
            Rec r = new Rec(art);
            Hud.draw(r, null, ui, w, t1 + ms);
            float[] e = endAt(ms, 800);
            if (ms == 1800) {
                ok(near(r.of("wel_bg"), 1f) && near(r.page(), 1f) && r.hud() < 0 && r.black() == 0f && !ui.hits.isEmpty(), "end at 1800 ms: the page alone, no black, taps back");
                continue;
            }
            boolean wallOk = e[1] > 0 ? near(r.of("wel_bg"), e[1]) : r.of("wel_bg") < 0;
            boolean hudOk = e[3] > 0 ? near(r.hud(), e[3]) : r.hud() <= 0;
            boolean pageOk = e[0] > 0 ? near(r.page(), e[0]) : r.page() < 0;
            ok(wallOk && pageOk && hudOk && near(r.black(), e[2]) && r.count("paper3ds") == 6 && ui.hits.isEmpty() && ui.wakeAt != Long.MAX_VALUE
                    && r.tiles.equals(start.get(last).tiles),
                    "end at " + ms + " ms: black " + r.black() + ", wall " + r.of("wel_bg") + ", page " + r.page() + ", HUD " + r.hud() + ", the run's floor under it, no taps");
            if (ms == 800) ok(r.parchmentAlone() && near(r.black(), 1f), "end at 800 ms: the parchment alone on pure black, for that moment only");
        }
        // the mod's own "not in a run" state (inRun false) ends the run the same way, from the held state
        Ui ue = new Ui(); ue.firstDone = true; ue.everAnswered = true; ue.tab = "map"; ue.mapFollow = false;
        Hud.draw(new Rec(art), run, ue, w, 100);
        Json.J out = Json.parse(base);
        ((java.util.Map<String, Object>) out.raw()).put("inRun", Boolean.FALSE);
        Rec re = new Rec(art);
        Hud.draw(re, out, ue, w, 5000);
        ok(near(re.hud(), 1f) && re.black() == 0f && re.of("wel_bg") < 0, "a state with inRun false starts the end from the full HUD, drawn from the held state");
        Rec re2 = new Rec(art);
        Hud.draw(re2, out, ue, w, 5000 + 800 + 300);
        ok(re2.hud() <= 0 && near(re2.of("wel_bg"), sm(300 / 600.0)) && near(re2.black(), 1f), "and 300 ms into the way back the wall is coming in over the black, the HUD gone");
        // the grace through Hud.draw: the same state drawn after 9.9 s of nothing is the settled HUD
        Ui ug = new Ui(); ug.firstDone = true; ug.tab = "map"; ug.mapFollow = false;
        Hud.draw(new Rec(art), run, ug, w, 0);
        Rec g2 = new Rec(art);
        Hud.draw(g2, run, ug, w, 9_900);
        Rec g3 = new Rec(art);
        { Ui u = new Ui(); u.firstDone = true; u.tab = "map"; u.mapFollow = false; Hud.draw(g3, run, u, w, 9_900); }
        ok(sameCalls(g2, g3) && g2.of("wel_bg") < 0 && g2.black() == 0f && ug.runFade.settled(), "the grace: a live frame after 9.9 s with the same run is the settled HUD (no wall, no page, no black, no fade)");
        // a floor change mid-run is F1's: no black, no wall, no hold (RunFade never moves)
        Ui uf = new Ui(); uf.firstDone = true; uf.tab = "map"; uf.mapFollow = false;
        Hud.draw(new Rec(art), run, uf, w, 0);
        Json.J next = Json.parse(base);
        ((java.util.Map<String, Object>) next.get("floor").raw()).put("stage", 3.0);
        boolean quiet = true;
        for (long ms : new long[]{100, 300, 800, 2300, 3800, 4400}) {
            Rec r = new Rec(art);
            Hud.draw(r, next, uf, w, ms);
            if (!uf.runFade.settled() || r.black() != 0f || r.of("wel_bg") >= 0 || r.page() >= 0) quiet = false;
        }
        ok(quiet, "a floor change: RunFade never moves, no black, no wall, no page at any time (F1's fade is FloorFadeCheck's)");
        Json.J mirror = Json.parse(base);
        ((java.util.Map<String, Object>) mirror.get("map").raw()).put("mirrored", Boolean.TRUE);
        quiet = true;
        for (long ms : new long[]{5000, 5300, 5800, 8000}) {
            Rec r = new Rec(art);
            Hud.draw(r, mirror, uf, w, ms);
            if (!uf.runFade.settled() || r.black() != 0f) quiet = false;
        }
        ok(quiet, "the mirror world (a floor change too): no black, no hold");
        System.out.println(bad == 0 ? "RunFadeCheck: all passed" : "RunFadeCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static byte[] Files_read(java.io.File art, String path) throws Exception {
        return java.nio.file.Files.readAllBytes(new java.io.File(art, path).toPath());
    }
}
