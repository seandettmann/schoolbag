package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * F1 (floor-change fade) checks, off the device, with a time argument like SwapCheck's: the pure timing, the trigger (what is
 * a floor change and what is not), and the frames Hud.draw makes at 0, 125, 250, 425 and 600 ms with a recording painter.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.FloorFadeCheck <art bundle> <state.json (mod.heartsOnTop true)>
 */
public final class FloorFadeCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) < 0.02f; }

    /** Records the room sprites with the opacity of the group they are drawn in. */
    static final class Rec extends SwapCheck.Rec {
        float group = 1f;
        final List<Float> stack = new ArrayList<>();
        final List<Float> roomAlpha = new ArrayList<>();
        int hidden;
        Rec(java.io.File art) throws Exception { super(art); }
        void reset() { clear(); roomAlpha.clear(); hidden = 0; }
        @Override public void group(float a) { stack.add(group); group *= a; }
        @Override public void endGroup() { group = stack.remove(stack.size() - 1); }
        @Override public void spritePart(String r, int sx, int sy, int sw, int sh, float x, float y, float z, float al) {
            if (r.startsWith("mr-")) roomAlpha.add(al * group);
            if (r.equals("map_question")) { hidden++; roomAlpha.add(-(al * group)); }
            super.spritePart(r, sx, sy, sw, sh, x, y, z, al * group);
        }
        /** Rooms drawn and their opacity (the hidden block counts as one with a negative sign). */
        int rooms() { int n = 0; for (float a : roomAlpha) if (a > 0) n++; return n; }
        float alpha() { for (float a : roomAlpha) return Math.abs(a); return 0; }
    }

    @SuppressWarnings("unchecked")
    private static Json.J floor(String base, int stage, int type, boolean mirrored, boolean alt, int keepRooms) {
        Json.J s = Json.parse(base);
        Map<String, Object> f = (Map<String, Object>) s.get("floor").raw();
        f.put("stage", (double) stage); f.put("stageType", (double) type); f.put("altPath", alt);
        ((Map<String, Object>) s.get("map").raw()).put("mirrored", mirrored);
        List<Object> rooms = (List<Object>) s.get("map").get("rooms").raw();
        while (rooms.size() > keepRooms) rooms.remove(rooms.size() - 1);
        ((Map<String, Object>) s.get("map").raw()).put("current", ((Map<String, Object>) rooms.get(0)).get("index"));
        return s;
    }

    public static void main(String[] a) throws Exception {
        java.io.File art = new java.io.File(a[0]);
        String base = new String(java.nio.file.Files.readAllBytes(new java.io.File(a[1]).toPath()), "UTF-8");
        Json.J items = Json.parse(new String(java.nio.file.Files.readAllBytes(new java.io.File(art, "data/items.json").toPath()), "UTF-8"));
        Words w = new Words(new java.util.HashMap<String, String>(), items);

        // the pure timing: the old map out over 0..250, the new one in over 250..600, smoothstep both
        FloorFade ff = new FloorFade();
        Json.J b2 = floor(base, 2, 0, false, false, 10), c1 = floor(base, 3, 0, false, false, 5);
        ff.track(b2, 1000);
        ff.track(c1, 2000);
        long[] ts = {0, 125, 250, 425, 600};
        float[] wantOld = {1, .5f, 0, 0, 0}, wantNew = {0, 0, 0, .5f, 1};
        for (int i = 0; i < ts.length; i++) {
            ok(near(ff.oldAlpha(2000 + ts[i]), wantOld[i]) && near(ff.newAlpha(2000 + ts[i]), wantNew[i]),
                    "at " + ts[i] + " ms: old map " + ff.oldAlpha(2000 + ts[i]) + ", new map " + ff.newAlpha(2000 + ts[i]));
        }
        ok(ff.fading(2599) && !ff.fading(2600), "fades for 600 ms, then is over");
        // the backdrop crossfade over the whole 600 ms (Backdrops.Fade with the floor's length)
        Backdrops.Fade bf = new Backdrops.Fade();
        bf.set("dynamic:basement+scatter", 0, true);
        bf.set("dynamic:caves+scatter", 2000, false, FloorFade.MS);
        boolean bd = true;
        for (long m : ts) bd &= Math.abs(bf.alpha(2000 + m) - Backdrops.fadeAlpha(m, 600)) < 1e-6;
        ok(bd && bf.alpha(2000) == 0f && near(bf.alpha(2300), 0.5f) && bf.alpha(2600) == 1f && bf.fading(2599) && !bf.fading(2600),
                "backdrop blend runs 0 to 1 over 600 ms (half way at 300), and a room-change fade is still 500");
        Backdrops.Fade rf = new Backdrops.Fade();
        rf.set("dynamic:basement+scatter", 0, true);
        rf.set("dynamic:shop+scatter", 2000, false);
        ok(rf.fading(2499) && !rf.fading(2500) && rf.alpha(2500) == 1f, "a room change's crossfade is unchanged (500 ms)");

        // the Backgrounds setting changing between runs (the welcome page) crossfades; nothing else without a run does
        ok(!Backdrops.snap(false, false, true), "no run, setting changed: crossfades (no snap)");
        ok(Backdrops.snap(false, false, false), "no run, setting unchanged (the run ending): snaps");
        ok(Backdrops.snap(true, false, true) && Backdrops.snap(true, true, false), "start, rejoin and run start (snap flag): snap");
        ok(!Backdrops.snap(false, true, false) && !Backdrops.snap(false, true, true), "in a run: a look change fades");
        ok(Backdrops.fadeMs(true, false) == 600 && Backdrops.fadeMs(false, true) == 600 && Backdrops.fadeMs(false, false) == 500, "setting or floor change 600 ms, room change 500 ms");
        Backdrops.Fade wf = new Backdrops.Fade();
        wf.set("dynamic:default+scatter", 0, Backdrops.snap(true, false, false), Backdrops.fadeMs(false, false));
        wf.set("pale:default+scatter", 5000, Backdrops.snap(false, false, true), Backdrops.fadeMs(true, false));
        ok(wf.fading(5599) && !wf.fading(5600) && near(wf.alpha(5300), .5f) && "dynamic:default+scatter".equals(wf.previous(5300)),
                "welcome page: Dynamic to Pale fades over 600 ms, half way at 300");
        Backdrops.Fade ef = new Backdrops.Fade();
        ef.set("dynamic:caves+scatter", 0, true);
        ef.set("dynamic:default+scatter", 5000, Backdrops.snap(false, false, false), Backdrops.fadeMs(false, false));
        ok(!ef.fading(5000) && "dynamic:default+scatter".equals(ef.current()), "the run ending still shows the welcome ground at once");

        // the trigger
        FloorFade t = new FloorFade();
        t.track(b2, 1000);
        ok(!t.fading(1000) && t.newAlpha(1000) == 1f, "the first state is not a floor change");
        t.track(floor(base, 2, 0, false, false, 10), 1100);
        t.track(floor(base, 2, 0, false, false, 4), 1200);
        t.track(floor(base, 2, 0, false, false, 10), 1300);
        ok(!t.fading(1300), "revealing (or fewer) rooms on the same floor does not fade");
        Json.J paused = floor(base, 2, 0, false, false, 10);
        ((Map<String, Object>) paused.raw()).put("paused", Boolean.TRUE);
        ((Map<String, Object>) paused.raw()).put("pauseMenu", Boolean.TRUE);
        t.track(paused, 1400);
        ok(!t.fading(1400), "pausing does not fade");
        Json.J noFloor = Json.parse(base);
        ((Map<String, Object>) noFloor.raw()).remove("floor");
        t.track(noFloor, 1500);
        t.track(b2, 1600);
        ok(!t.fading(1600), "a state without floor data is no floor change");
        t.track(floor(base, 2, 4, false, false, 10), 2000);
        ok(t.fading(2000), "stageType changing fades (Basement to Downpour)");
        t.reset();
        t.track(floor(base, 2, 4, false, true, 10), 3000);
        t.track(floor(base, 2, 4, true, true, 10), 4000);
        ok(t.fading(4000), "entering the mirror world fades");
        t.track(floor(base, 2, 4, false, true, 10), 5000);
        ok(t.fading(5000), "leaving the mirror world fades");
        t.track(floor(base, 2, 4, false, false, 10), 6000);
        ok(t.fading(6000), "altPath changing fades");
        t.track(floor(base, 3, 0, false, false, 5), 7000);
        t.track(floor(base, 2, 0, false, false, 10), 7000 + FloorFade.MS + 100);
        ok(t.fading(7000 + FloorFade.MS + 100), "a snap back to an earlier floor (Hourglass, Forget Me Now) fades");
        t.reset();
        t.track(floor(base, 3, 0, false, false, 5), 9000);
        ok(!t.fading(9000), "after a reset (a run starting) the first state is not a floor change");

        // the curse's block crossfades in place, never in sequence
        FloorFade cf = new FloorFade();
        Json.J lost = floor(base, 2, 0, false, false, 10);
        ((Map<String, Object>) lost.get("map").raw()).put("hidden", Boolean.TRUE);
        cf.track(b2, 0);
        cf.track(lost, 1000);
        ok(cf.fading(1000) && !cf.floorFading(1000) && near(cf.oldAlpha(1300), .5f) && near(cf.newAlpha(1300), .5f) && near(cf.oldAlpha(1000), 1f) && near(cf.newAlpha(1000), 0f),
                "the curse hiding the map crossfades in place (half and half at 300 ms) and is no floor change");

        // Hud.draw at 0, 125, 250, 425, 600 ms
        Rec p = new Rec(art);
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.tab = "map";
        p.reset(); Hud.draw(p, b2, ui, w, 1000);
        ok(p.rooms() == 10 && near(p.alpha(), 1f) && ui.wakeAt == Long.MAX_VALUE, "first frame: 10 rooms at full strength, nothing asks for a redraw");
        List<Rec> keep = new ArrayList<>();
        long t0 = 2000;
        int[] wantRooms = {10, 10, 0, 5, 5};
        float[] wantA = {1, .5f, 0, .5f, 1};
        for (int i = 0; i < ts.length; i++) {
            ui.wakeAt = Long.MAX_VALUE;
            p.reset(); Hud.draw(p, c1, ui, w, t0 + ts[i]);
            boolean fine = p.rooms() == wantRooms[i] && (wantRooms[i] == 0 || near(p.alpha(), wantA[i]));
            ok(fine, "Hud at " + ts[i] + " ms: " + p.rooms() + " rooms at " + (p.roomAlpha.isEmpty() ? "-" : String.valueOf(p.alpha())));
            if (i < ts.length - 1) ok(ui.wakeAt != Long.MAX_VALUE, "  and it asks for the next frame");
        }
        ok(ui.wakeAt == Long.MAX_VALUE, "at 600 ms it asks for nothing");
        // the end is pixel-identical (every draw call) to a never-moved frame of the same state
        Rec fresh = new Rec(art);
        Ui u2 = new Ui(); u2.firstDone = true;
        Hud.draw(fresh, c1, u2, w, 5000);
        p.reset(); Hud.draw(p, c1, ui, w, t0 + 5000);
        boolean same = p.names.equals(fresh.names) && p.calls.size() == fresh.calls.size();
        for (int i = 0; same && i < p.calls.size(); i++) same = java.util.Arrays.equals(p.calls.get(i), fresh.calls.get(i));
        ok(same, "after the fade the frame draws exactly what a never-moved frame does (" + p.calls.size() + " calls)");

        // no fade: revealing rooms, tab switches and pausing through Hud.draw
        Ui u3 = new Ui(); u3.firstDone = true;
        p.reset(); Hud.draw(p, floor(base, 2, 0, false, false, 4), u3, w, 1000);
        p.reset(); Hud.draw(p, b2, u3, w, 1100);
        ok(p.rooms() == 10 && near(p.alpha(), 1f) && !u3.floorFade.fading(1100), "revealing rooms: the new ones are there at full strength at once");
        u3.tab = "items"; p.reset(); Hud.draw(p, b2, u3, w, 1200);
        u3.tab = "notes"; p.reset(); Hud.draw(p, b2, u3, w, 1300);
        u3.tab = "map"; u3.wakeAt = Long.MAX_VALUE; p.reset(); Hud.draw(p, b2, u3, w, 1400);
        ok(p.rooms() == 10 && near(p.alpha(), 1f) && !u3.floorFade.fading(1400), "tab switches: the map is back at full strength, no fade");
        p.reset(); Hud.draw(p, paused, u3, w, 1500);
        ok(p.rooms() == 10 && near(p.alpha(), 1f) && !u3.floorFade.fading(1500), "pausing: the map keeps at full strength");
        // a floor change while on another tab fades only the backdrop (no map drawn), and draws no room
        u3.tab = "items"; p.reset(); Hud.draw(p, c1, u3, w, 1600);
        ok(p.rooms() == 0 && u3.floorFade.fading(1600), "a floor change on the Items tab draws no map (the backdrop fades)");

        // the curse block through Hud.draw: rooms out and the question mark in at the same time
        Ui u4 = new Ui(); u4.firstDone = true;
        p.reset(); Hud.draw(p, b2, u4, w, 1000);
        p.reset(); Hud.draw(p, lost, u4, w, 2000);
        p.reset(); Hud.draw(p, lost, u4, w, 2300);
        float oldA = 0, newA = 0;
        for (float x : p.roomAlpha) { if (x > 0) oldA = x; else newA = -x; }
        ok(p.rooms() == 10 && p.hidden == 1 && near(oldA, .5f) && near(newA, .5f), "curse block through Hud at 300 ms: 10 rooms and the question mark, each at half");
        p.reset(); Hud.draw(p, lost, u4, w, 2700);
        ok(p.rooms() == 0 && p.hidden == 1 && near(newA = Math.abs(p.roomAlpha.get(0)), 1f), "and at 700 ms only the question mark, at full strength");
        System.out.println(bad == 0 ? "FloorFadeCheck: all passed" : "FloorFadeCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }
}
