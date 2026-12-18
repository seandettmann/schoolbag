package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * F2 (run start and run end fades) checks, off the device, with a time argument like FloorFadeCheck's: the pure timing of every
 * layer, the frames Hud.draw makes at 0, 150, 300, 450, 600, 825 and 1050 ms of a run starting and of a run ending (a recording
 * painter notes each layer's opacity: the wall, the parchment, the page's contents, the HUD), turning round half way, and the
 * 10 s grace (silence that is not a run's end).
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
        final java.util.Map<String, List<Float>> seen = new java.util.HashMap<>();
        Rec(java.io.File art) throws Exception { super(art); }
        void reset() { clear(); tiles.clear(); seen.clear(); group = 1f; stack.clear(); }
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
        float hud() { for (String k : seen.keySet()) if (k.startsWith("m-")) return seen.get(k).get(0); return -1f; }
    }

    private static int pageAt(Rec r) { for (int i = 0; i < r.names.size(); i++) if (r.names.get(i).startsWith("drb")) return i; return -1; }

    private static boolean sameCalls(Rec a, Rec b) {
        if (!a.names.equals(b.names) || a.calls.size() != b.calls.size()) return false;
        for (int i = 0; i < a.calls.size(); i++) if (!java.util.Arrays.equals(a.calls.get(i), b.calls.get(i))) return false;
        return a.tiles.equals(b.tiles);
    }

    public static void main(String[] a) throws Exception {
        java.io.File art = new java.io.File(a[0]);
        String base = new String(java.nio.file.Files.readAllBytes(new java.io.File(a[1]).toPath()), "UTF-8");
        Json.J items = Json.parse(new String(java.nio.file.Files.readAllBytes(new java.io.File(art, "data/items.json").toPath()), "UTF-8"));
        Words w = new Words(new java.util.HashMap<String, String>(), items);
        Json.J run = Json.parse(base);

        // ---- the pure timing: u moves one ms a ms toward its target, every layer a smoothstep of it ----
        RunFade rf = new RunFade();
        rf.track(null, 100);
        ok(rf.settled() && rf.position() == 0 && near(rf.pageAlpha(), 1) && near(rf.wallAlpha(), 1) && near(rf.hudAlpha(), 0), "first call with no run: the page alone");
        rf.track(run, 1000);
        ok(!rf.settled() && rf.position() == 0, "a run starting: the fade begins at 0 and the page is still all there");
        long[] ts = {0, 150, 300, 450, 600, 825, 1050};
        float[] page = {1, sm(1 - .5), 0, 0, 0, 0, 0}, wall = new float[7], hud = new float[7];
        for (int i = 0; i < ts.length; i++) { page[i] = 1 - sm(ts[i] / 300.0); wall[i] = 1 - sm(ts[i] / 1050.0); hud[i] = sm((ts[i] - 600) / 450.0); }
        for (int i = 0; i < ts.length; i++) {
            rf.track(run, 1000 + ts[i]);
            ok(rf.position() == ts[i] && near(rf.pageAlpha(), page[i]) && near(rf.wallAlpha(), wall[i]) && near(rf.hudAlpha(), hud[i]),
                    "start at " + ts[i] + " ms: page " + rf.pageAlpha() + ", wall " + rf.wallAlpha() + ", HUD " + rf.hudAlpha());
        }
        ok(rf.settled() && rf.hudAlpha() == 1f && rf.wallAlpha() == 0f && rf.pageAlpha() == 0f, "at 1050 ms: settled, the HUD alone");
        rf.track(run, 5000);
        ok(rf.settled() && rf.position() == RunFade.MS, "and it stays there");
        ok(rf.held() == null, "nothing is held while live");
        // the run ending is the same sequence backwards
        rf.track(null, 6000);
        ok(!rf.settled() && rf.held() == run, "run end: the fade begins from the HUD and holds the last state");
        for (int i = 0; i < ts.length; i++) {
            rf.track(null, 6000 + ts[i]);
            long u = 1050 - ts[i];
            ok(rf.position() == u && near(rf.pageAlpha(), 1 - sm(u / 300.0)) && near(rf.wallAlpha(), 1 - sm(u / 1050.0)) && near(rf.hudAlpha(), sm((u - 600) / 450.0)),
                    "end at " + ts[i] + " ms: page " + rf.pageAlpha() + ", wall " + rf.wallAlpha() + ", HUD " + rf.hudAlpha());
        }
        ok(rf.settled() && rf.held() == null && near(rf.pageAlpha(), 1) && near(rf.hudAlpha(), 0), "at 1050 ms: the page alone, nothing held");
        // no black: the wall is the only thing that ever fades over the (opaque) floor, so wall + floor is always whole
        boolean mono = true;
        RunFade m = new RunFade();
        m.track(null, 0);
        float last = 2;
        for (long t = 0; t <= 1050; t += 7) { m.track(run, t); if (m.wallAlpha() > last + 1e-6) mono = false; last = m.wallAlpha(); }
        ok(mono && near(last, 0), "the wall only ever fades out going to the HUD (a smooth, continuous crossfade)");
        // turning round: a run ends 300 ms into its start and comes back; no jump at the turn
        RunFade tr = new RunFade();
        tr.track(null, 0); tr.track(run, 100); tr.track(run, 400);
        long uTurn = tr.position();
        float hudBefore = tr.hudAlpha(), wallBefore = tr.wallAlpha();
        tr.track(null, 400);
        ok(tr.position() == uTurn && near(tr.hudAlpha(), hudBefore) && near(tr.wallAlpha(), wallBefore), "a run ending as it starts turns round from where it is (u " + uTurn + ")");
        tr.track(null, 500);
        ok(tr.position() == uTurn - 100, "and goes back at the same pace");
        // the first call with a run live (a checks' frame, an app joining) is a settled HUD, never a fade
        RunFade j = new RunFade();
        j.track(run, 0);
        ok(j.settled() && j.position() == RunFade.MS, "the first frame with a run live is settled");

        // ---- the grace: silence is not a run's end until RunFade.GRACE has passed ----
        ok(!RunFade.graceOver(9999 + 5000, 5000) && !RunFade.graceOver(10000 + 5000, 5000) && RunFade.graceOver(10001 + 5000, 5000), "graceOver: 10 s of silence is kept, more is the run's end");
        ok(RunFade.GRACE == 10_000, "the grace is T55's 10 seconds");
        // HudView keeps its state through the grace (so the HUD is live) and drops it after: the same decisions drive RunFade here
        RunFade g = new RunFade();
        long lastAnswer = 0;
        g.track(run, 0);
        boolean everFaded = false;
        for (long t = 1000; t <= 10_000; t += 1000) {
            boolean live = !RunFade.graceOver(t, lastAnswer);
            g.track(live ? run : null, t);
            if (!g.settled()) everFaded = true;
        }
        ok(!everFaded && g.position() == RunFade.MS, "9 s of silence (a floor loading) and then 10 s: the HUD never moves, no fade out");
        lastAnswer = 12_000;   // the game answers again inside the grace
        g.track(run, 12_000);
        ok(g.settled() && g.hudAlpha() == 1f, "the game comes back inside the grace: the HUD is as it was (no fade out, no bounce back)");
        boolean live = !RunFade.graceOver(12_000 + 10_001, lastAnswer);
        g.track(live ? run : null, 12_000 + 10_001);
        ok(!live && !g.settled() && g.position() == RunFade.MS && g.hudAlpha() == 1f, "more than 10 s of silence is the run's end: the fade starts, from the full HUD");
        g.track(null, 12_000 + 10_001 + 300);
        float mid = g.hudAlpha();
        g.track(run, 12_000 + 10_001 + 300);   // the game returns after the grace: a new run starts (or the same one resumes) from this point
        ok(near(g.hudAlpha(), mid), "the game returning during the end fade turns it round without a jump");

        // ---- Hud.draw: the layers of each frame ----
        Rec p = new Rec(art);
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.everAnswered = true;
        ui.tab = "map";
        ui.mapFollow = false;
        // the page before the run (state null), settled
        p.reset(); Hud.draw(p, null, ui, w, 1000);
        ok(p.of("wel_bg") == 1f && p.count("paper3ds") == 6 && p.page() == 1f && p.hud() < 0 && ui.hits.size() > 0, "between runs: wall, parchment, page contents; no HUD; taps on the icons");
        // a run starts at t0
        long t0 = 2000;
        List<Rec> start = new ArrayList<>();
        for (long ms : ts) {
            ui.wakeAt = Long.MAX_VALUE;
            Rec r = new Rec(art);
            Hud.draw(r, run, ui, w, t0 + ms);
            start.add(r);
            float pg = 1 - sm(ms / 300.0), wl = 1 - sm(ms / 1050.0), hd = sm((ms - 600) / 450.0);
            if (ms == 1050) {
                ok(r.of("wel_bg") < 0 && r.page() < 0 && near(r.hud(), 1f) && ui.wakeAt == Long.MAX_VALUE, "start at 1050 ms: the HUD alone, nothing asks for a redraw");
                continue;
            }
            boolean pageOk = pg > 0 ? near(r.page(), pg) : r.page() < 0;
            ok(near(r.of("wel_bg"), wl) && pageOk && near(r.hud(), hd) && r.count("paper3ds") == 6 && r.of("paper3ds") == 1f
                    && ui.hits.isEmpty() && ui.wakeAt != Long.MAX_VALUE,
                    "start at " + ms + " ms: wall " + r.of("wel_bg") + ", page " + r.page() + ", HUD " + r.hud() + ", parchment drawn once at full, no taps, next frame asked");
        }
        ok(start.get(0).tiles.equals(start.get(6).tiles) && !start.get(0).tiles.isEmpty(), "the floor under it is the run's own at every step (its tiles: " + start.get(0).tiles + ")");
        Rec fresh = new Rec(art);
        { Ui u = new Ui(); u.firstDone = true; u.tab = "map"; u.mapFollow = false; Hud.draw(fresh, run, u, w, 9000); }
        ok(sameCalls(start.get(6), fresh), "after the fade the frame draws exactly what a never-moved HUD frame does (" + fresh.calls.size() + " calls)");
        // the parchment under everything, and before the page and the HUD
        ok(start.get(1).names.indexOf("wel_bg") < start.get(1).names.indexOf("paper3ds") && start.get(1).names.indexOf("paper3ds") < pageAt(start.get(1)),
                "order: wall, then parchment, then the page's contents");
        // a run ends at t1: the last state is gone (HudView drops it after the grace), the HUD fades out from the held one
        long t1 = 20_000;
        Hud.draw(new Rec(art), run, ui, w, t1 - 1);
        for (long ms : ts) {
            ui.wakeAt = Long.MAX_VALUE;
            Rec r = new Rec(art);
            Hud.draw(r, null, ui, w, t1 + ms);
            long u = 1050 - ms;
            float pg = 1 - sm(u / 300.0), wl = 1 - sm(u / 1050.0), hd = sm((u - 600) / 450.0);
            if (ms == 1050) {
                ok(near(r.of("wel_bg"), 1f) && near(r.page(), 1f) && r.hud() < 0 && !ui.hits.isEmpty(), "end at 1050 ms: the page alone, taps back");
                continue;
            }
            boolean hudOk = hd > 0 ? near(r.hud(), hd) : r.hud() < 0;
            boolean pageOk = pg > 0 ? near(r.page(), pg) : r.page() < 0;
            ok(near(r.of("wel_bg"), wl) && pageOk && hudOk && r.count("paper3ds") == 6 && ui.hits.isEmpty() && ui.wakeAt != Long.MAX_VALUE
                    && r.tiles.equals(start.get(6).tiles),
                    "end at " + ms + " ms: wall " + r.of("wel_bg") + ", page " + r.page() + ", HUD " + r.hud() + ", the run's floor under it, no taps");
        }
        // the mod's own "not in a run" state (inRun false) ends the run the same way, from the held state
        Ui ue = new Ui(); ue.firstDone = true; ue.everAnswered = true; ue.tab = "map"; ue.mapFollow = false;
        Hud.draw(new Rec(art), run, ue, w, 100);
        Json.J out = Json.parse(base);
        ((java.util.Map<String, Object>) out.raw()).put("inRun", Boolean.FALSE);
        Rec re = new Rec(art);
        Hud.draw(re, out, ue, w, 5000);
        ok(near(re.hud(), 1f) && near(re.of("wel_bg"), 0f), "a state with inRun false starts the fade from the full HUD, drawn from the held state");
        Rec re2 = new Rec(art);
        Hud.draw(re2, out, ue, w, 5000 + 825);
        ok(re2.hud() < 0 && near(re2.of("wel_bg"), 1 - sm(225 / 1050.0)), "and at 825 ms the HUD is gone and the page is coming back");
        // the grace through Hud.draw: the same state drawn after 9.9 s of nothing is the settled HUD
        Ui ug = new Ui(); ug.firstDone = true; ug.tab = "map"; ug.mapFollow = false;
        Hud.draw(new Rec(art), run, ug, w, 0);
        Rec g2 = new Rec(art);
        Hud.draw(g2, run, ug, w, 9_900);
        Rec g3 = new Rec(art);
        { Ui u = new Ui(); u.firstDone = true; u.tab = "map"; u.mapFollow = false; Hud.draw(g3, run, u, w, 9_900); }
        ok(sameCalls(g2, g3) && g2.of("wel_bg") < 0 && ug.runFade.settled(), "the grace: a live frame after 9.9 s with the same run is the settled HUD (no wall, no page, no fade)");
        System.out.println(bad == 0 ? "RunFadeCheck: all passed" : "RunFadeCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }
}
