package io.github.seandettmann.schoolbag.core;

/**
 * Checks where the two pocket items slide from after the drop button (TabMap.swapSources),
 * off the device, with different items and with two of the same, and the switch animation (T66: Switch):
 * which items flip, the poses, and, with a stub painter that records what is drawn, that the pocket column and the
 * actives slide or flip through Hud.draw and end exactly where the static layout puts them. Give the art bundle and
 * a mock state.json to run the Hud part:
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.SwapCheck [<art bundle> <state.json>]
 */
public final class SwapCheck {
    private static int bad;

    public static void main(String[] a) {
        // a swap of two different cards: each comes from the other's place
        check("different", new String[]{"card:1:0", "card:2:0"}, new String[]{"card:2:0", "card:1:0"}, 1, 0);
        // two of the same card: each stays where it is, none claims the same place twice
        check("identical", new String[]{"card:1:0", "card:1:0"}, new String[]{"card:1:0", "card:1:0"}, 0, 1);
        // the first used up, a new second arrives: the old second moves to the front, the new one fades in
        check("used up", new String[]{"card:1:0", "card:2:0"}, new String[]{"card:2:0", "card:3:0"}, 1, -1);
        // two of the same, then one used and a different one is next
        check("identical then different", new String[]{"card:1:0", "card:1:0"}, new String[]{"card:1:0", "card:2:0"}, 0, -1);
        // nothing before (no swap yet)
        check("none before", new String[]{"", ""}, new String[]{"card:1:0", "card:2:0"}, -1, -1);
        animation();
        if (a.length > 1) try { hud(new java.io.File(a[0]), a[1]); } catch (Exception e) { throw new RuntimeException(e); }
        else System.out.println("skip Hud (give the art bundle and a mock state.json)");
        System.out.println(bad == 0 ? "SwapCheck: all passed" : "SwapCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static void check(String what, String[] before, String[] now, int want0, int want1) {
        int[] got = TabMap.swapSources(before, now);
        boolean ok = got[0] == want0 && got[1] == want1;
        if (!ok) bad++;
        System.out.println((ok ? "  ok   " : "  FAIL ") + what + ": from " + got[0] + ", " + got[1]);
    }

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    private static boolean near(float a, float b, float eps) { return Math.abs(a - b) <= eps; }

    /** The pure part of the animation. */
    private static void animation() {
        ok(Switch.isCard("card", 1) && !Switch.isCard("card", 32) && !Switch.isCard("card", 55) && !Switch.isCard("card", 81) && !Switch.isCard("pill", 0),
                "a tarot card is a card; a rune, the Rune Shard, a soul stone and a pill are not");
        boolean[] cc = Switch.flips(new boolean[]{true, true}, new int[]{1, 0});
        ok(cc[0] && cc[1], "card and card: both flip");
        boolean[] pp = Switch.flips(new boolean[]{false, false}, new int[]{1, 0});
        ok(!pp[0] && !pp[1], "pill and pill (or rune): both swap");
        boolean[] front = Switch.flips(new boolean[]{true, false}, new int[]{1, 0});
        ok(!front[0] && !front[1], "a card to the front, a non-card to the back: both slide");
        boolean[] back = Switch.flips(new boolean[]{false, true}, new int[]{1, 0});
        ok(!back[0] && !back[1], "a non-card to the front, a card to the back: both swap");
        boolean[] gone = Switch.flips(new boolean[]{true, true}, new int[]{1, -1});
        ok(!gone[0] && !gone[1], "the first used up: the old second slides to the front; the new one only fades in");
        boolean[] cp = Switch.flips(new boolean[]{true, false}, new int[]{1, -1});
        ok(!cp[0] && !cp[1], "a card whose partner wasn't showing slides");
        boolean[] still = Switch.flips(new boolean[]{true, true}, new int[]{0, 1});
        ok(!still[0] && !still[1], "two of the same card that stay put don't flip");
        ok(Switch.widthScale(true, 0) == 1 && near(Switch.widthScale(true, 0.5f), 0, 1e-6f) && near(Switch.widthScale(true, 1), 1, 1e-6f)
                && Switch.widthScale(true, 0.25f) < 1 && Switch.widthScale(true, 0.25f) > Switch.widthScale(true, 0.4f) && Switch.widthScale(false, 0.5f) == 1,
                "a flip's width is 1, then 0 at the midpoint, then 1; a slide's stays 1");
        Switch.Pose a = new Switch.Pose(100, 100, 9, 0), b = new Switch.Pose(200, 300, 4, -30);
        Switch.Pose end = Switch.at(a, b, false, 1f), mid = Switch.at(a, b, false, 0.5f), start = Switch.at(a, b, false, 0f);
        ok(end == b && start.cx == 100 && start.z == 9, "a slide starts at the old pose and ends exactly on the new one");
        ok(mid.cx > 100 && mid.cx < 200 && mid.z < 9 && mid.z > 4 && mid.tilt < 0 && mid.tilt > -30, "halfway, position, size and tilt are between");
        ok(Switch.at(a, b, true, 0.4f) == a && Switch.at(a, b, true, 0.6f) == b, "a flip stays at the old place up to the midpoint, then is at the new one");
        ok(Switch.progress(2000, 2000) == 0 && Switch.progress(2000 + Switch.MS, 2000) == 1 && Switch.progress(1000, Long.MIN_VALUE) == 1, "progress runs 0 to 1 in Switch.MS (500 ms since T71), and is 1 with no switch");
    }

    /** A painter that remembers what is drawn: each sprite or picture with the rotation it was drawn under. */
    static class Rec extends LineCheck.Sizes {
        final java.util.List<float[]> calls = new java.util.ArrayList<>();   // x, y, w, h (dest), tilt, rcx, rcy, alpha
        final java.util.List<String> names = new java.util.ArrayList<>();
        private final java.util.ArrayDeque<float[]> rot = new java.util.ArrayDeque<>();
        private float[] cur = {0, 0, 0, -1};   // rotation degrees, its centre, the clip's width (-1: none)
        Rec(java.io.File art) throws Exception { super(art); }
        void clear() { calls.clear(); names.clear(); }
        @Override public int[] regionBounds(String r) { int[] s = size(r); return s == null ? null : new int[]{1, 1, s[0] - 2, s[1] - 2}; }
        @Override public int[] pictureBounds(String kind, int id) { return kind.equals("items") ? new int[]{2 + id % 5, 3, 20 + id % 7, 22} : null; }
        @Override public boolean pictureOpaque(String kind, int id, int x, int y) {
            int[] b = pictureBounds(kind, id);
            return b != null && x >= b[0] && y >= b[1] && x < b[0] + b[2] && y < b[1] + b[3];
        }
        @Override public void save() { rot.push(cur); }
        @Override public void restore() { if (!rot.isEmpty()) cur = rot.pop(); }
        @Override public void rotate(float d, float cx, float cy) { cur = new float[]{d, cx, cy, cur[3]}; }
        @Override public void clip(float x, float y, float cw, float ch) { cur = new float[]{cur[0], cur[1], cur[2], cw}; }
        @Override public void sprite(String r, float x, float y, float z, float al) { int[] s = size(r); if (s != null) spritePart(r, 0, 0, s[0], s[1], x, y, z, al); }
        @Override public void spritePart(String r, int sx, int sy, int sw, int sh, float x, float y, float z, float al) {
            names.add(r);
            calls.add(new float[]{x, y, cur[3] >= 0 ? Math.min(cur[3], sw * z) : sw * z, sh * z, cur[0], cur[1], cur[2], al});
        }
        @Override public boolean picture(String kind, int id, float x, float y, float z, float al, boolean trim) {
            names.add(kind + id);
            calls.add(new float[]{x, y, 32 * z, 32 * z, cur[0], cur[1], cur[2], al});
            return true;
        }
    }

    @SuppressWarnings("unchecked")
    private static void setPockets(Json.J st, java.util.List<String> items) {
        java.util.List<Object> pk = (java.util.List<Object>) st.get("players").at(0).get("pockets").raw();
        pk.clear();
        for (int i = 0; i < items.size(); i++) {
            String[] k = items.get(i).split(":");
            java.util.Map<String, Object> m = new java.util.HashMap<>();
            m.put("slot", (double) i); m.put("kind", k[0]); m.put("id", Double.valueOf(k[1])); m.put("color", Double.valueOf(k[2]));
            m.put("identified", Boolean.FALSE); m.put("name", "#X");
            pk.add(m);
        }
    }

    /** The calls drawn for the named regions, in order, centre-based: {cx, cy, w, h, tilt, alpha}. */
    private static java.util.List<float[]> drawn(Rec r, String... regions) {
        java.util.List<float[]> out = new java.util.ArrayList<>();
        java.util.List<String> want = java.util.Arrays.asList(regions);
        for (int i = 0; i < r.calls.size(); i++) {
            if (!want.contains(r.names.get(i))) continue;
            float[] c = r.calls.get(i);
            if (c[2] <= 4.01f && c[3] <= 4.01f && c[4] == 0) {
                // T78: the tilted secondary at rest is drawn as one 4x block per rotated pixel: merge a run of them into one box
                float x0 = c[0], y0 = c[1], x1 = c[0] + c[2], y1 = c[1] + c[3];
                while (i + 1 < r.calls.size() && r.names.get(i + 1).equals(r.names.get(i)) && r.calls.get(i + 1)[2] <= 4.01f && r.calls.get(i + 1)[3] <= 4.01f) {
                    float[] n = r.calls.get(++i);
                    x0 = Math.min(x0, n[0]); y0 = Math.min(y0, n[1]); x1 = Math.max(x1, n[0] + n[2]); y1 = Math.max(y1, n[1] + n[3]);
                }
                out.add(new float[]{(x0 + x1) / 2f, (y0 + y1) / 2f, x1 - x0, y1 - y0, 0, c[7]});
                continue;
            }
            out.add(new float[]{c[0] + c[2] / 2f, c[1] + c[3] / 2f, c[2], c[3], c[4], c[7]});
        }
        return out;
    }

    private static void hud(java.io.File art, String stateFile) throws Exception {
        String base = new String(java.nio.file.Files.readAllBytes(new java.io.File(stateFile).toPath()), "UTF-8");
        Json.J items = Json.parse(new String(java.nio.file.Files.readAllBytes(new java.io.File(art, "data/items.json").toPath()), "UTF-8"));
        Words w = new Words(new java.util.HashMap<String, String>(), items);
        Rec p = new Rec(art);
        String[][] cases = {
            // before, after, regions drawn for the items, whether the first (now at the front) and second flip
            {"pill:0:3,pill:0:5", "pill:0:5,pill:0:3", "pill-3,pill-5", "slide", "slide"},
            {"card:1:0,card:2:0", "card:2:0,card:1:0", "card-1,card-2", "flip", "flip"},
            {"pill:0:3,card:1:0", "card:1:0,pill:0:3", "pill-3,card-1", "slide", "slide"},  // the card to the front
            {"card:1:0,pill:0:3", "pill:0:3,card:1:0", "pill-3,card-1", "slide", "slide"},  // the pill to the front
            {"card:32:0,pill:0:3", "pill:0:3,card:32:0", "pill-3,i-rune", "slide", "slide"} // a rune is not a card
        };
        for (String[] c : cases) {
            String name = c[0] + " -> " + c[1];
            Ui ui = new Ui();
            ui.firstDone = true;
            Json.J before = Json.parse(base), after = Json.parse(base);
            setPockets(before, java.util.Arrays.asList(c[0].split(",")));
            setPockets(after, java.util.Arrays.asList(c[1].split(",")));
            String[] regions = c[2].split(",");
            p.clear(); Hud.draw(p, before, ui, w, 1000);
            long t0 = 2000;
            p.clear(); Hud.draw(p, after, ui, w, t0);
            java.util.List<float[]> first = drawn(p, regions);
            ui.wakeAt = Long.MAX_VALUE;
            p.clear(); Hud.draw(p, after, ui, w, t0 + Switch.MS / 2);
            java.util.List<float[]> mid = drawn(p, regions);
            ok(ui.wakeAt != Long.MAX_VALUE, name + ": the animation asks for the next frame");
            p.clear(); Hud.draw(p, after, ui, w, t0 + Switch.MS - 1);
            java.util.List<float[]> late = drawn(p, regions);
            ui.wakeAt = Long.MAX_VALUE;
            p.clear(); Hud.draw(p, after, ui, w, t0 + 5000);
            java.util.List<float[]> rest = drawn(p, regions);
            ok(ui.wakeAt == Long.MAX_VALUE && rest.size() == 2, name + ": once over it draws the static layout and asks for nothing");
            // which item is where at rest: the front one is bigger
            boolean ok = late.size() == 2 && rest.size() == 2;
            for (int i = 0; ok && i < 2; i++) {
                float[] l = late.get(i), r = null;
                for (float[] cand : rest) if (near(cand[2], l[2], 1f) && near(cand[4], l[4], 0.5f)) r = cand;
                ok = r != null && near(l[0], r[0], 1.5f) && near(l[1], r[1], 1.5f) && near(l[3], r[3], 1.5f);
            }
            ok(ok, name + ": the last animated frame is where the static layout draws them (no jump)");
            boolean f0 = c[3].equals("flip"), f1 = c[4].equals("flip");
            // at the midpoint a flipping item is drawn with no width (nothing drawn); a sliding one is drawn between its places
            int expected = 2 - (f0 ? 1 : 0) - (f1 ? 1 : 0);
            ok(mid.size() == expected, name + ": at the midpoint " + (2 - expected) + " item(s) are edge-on and " + expected + " drawn (drawn " + mid.size() + ")");
            for (float[] m : mid) {
                float bw = 0;
                for (float[] r : rest) bw = Math.max(bw, r[2]);
                ok(m[2] <= bw + 1 && m[2] > 0, name + ": a sliding item is between its sizes at the midpoint (w " + Math.round(m[2]) + ")");
            }
            // a flip is narrower than at the start a quarter of the way in (its columns are cut to a share)
            boolean[] fl = {f0, f1};
            for (int i = 0; i < 2; i++) {
                if (!fl[i]) continue;
                p.clear(); Hud.draw(p, after, ui, w, t0);
                float full = width(p, regions[i]);
                p.clear(); Hud.draw(p, after, ui, w, t0 + Switch.MS / 4);
                float got = width(p, regions[i]);
                ok(full > 0 && got > 0 && got < full * 0.85f, name + ": a quarter in, the flipping " + regions[i] + " is narrower (" + Math.round(got) + " of " + Math.round(full) + ")");
            }
        }
        actives(base, w, p);
        templates(base, w, p);
    }

    /** The primary and the Schoolbag's second active exchanging places: they slide (never flip) and end on the static layout. */
    @SuppressWarnings("unchecked")
    private static void actives(String base, Words w, Rec p) {
        Ui ui = new Ui();
        ui.firstDone = true;
        Json.J before = Json.parse(base), after = Json.parse(base);
        java.util.List<Object> acts = (java.util.List<Object>) after.get("players").at(0).get("actives").raw();
        java.util.Map<String, Object> a0 = (java.util.Map<String, Object>) acts.get(0), a1 = (java.util.Map<String, Object>) acts.get(1);
        Object id0 = a0.get("id"), id1 = a1.get("id");
        a0.put("id", id1); a1.put("id", id0);   // the same two, swapped
        int i0 = ((Number) id0).intValue(), i1 = ((Number) id1).intValue();
        String[] names = {"items" + i1, "items" + i0};   // now at the front, now behind
        p.clear(); Hud.draw(p, before, ui, w, 1000);
        p.clear(); Hud.draw(p, after, ui, w, 2000);
        java.util.List<float[]> start = firstOf(p, names);
        p.clear(); Hud.draw(p, after, ui, w, 2000 + Switch.MS / 2);
        java.util.List<float[]> mid = firstOf(p, names);
        p.clear(); Hud.draw(p, after, ui, w, 2000 + Switch.MS - 1);
        java.util.List<float[]> late = firstOf(p, names);
        ui.wakeAt = Long.MAX_VALUE;
        p.clear(); Hud.draw(p, after, ui, w, 2000 + 5000);
        java.util.List<float[]> rest = firstOf(p, names);
        ok(ui.wakeAt == Long.MAX_VALUE && rest.size() == 2, "actives: once over, the static layout and no more frames");
        boolean same = late.size() == 2 && rest.size() == 2;
        for (int i = 0; same && i < 2; i++) {
            float[] l = late.get(i), r = null;
            r = rest.get(i);   // the same item, in the same order
            same = near(l[2], r[2], 1f) && near(l[0], r[0], 1.5f) && near(l[1], r[1], 1.5f);
        }
        ok(same, "actives: the last animated frame is where the static layout draws them (no jump)");
        float[] big = rest.get(0)[2] > rest.get(1)[2] ? rest.get(0) : rest.get(1), small = big == rest.get(0) ? rest.get(1) : rest.get(0);
        ok(start.size() == 2 && start.get(0)[2] > 0, "actives: the first frame is drawn");
        boolean between = mid.size() == 2;
        for (float[] m : mid) between &= m[2] <= big[2] + 1 && m[2] >= small[2] - 1 && m[4] == 0;
        ok(between, "actives: halfway they are between the two sizes and upright (slide, no flip)");
    }

    /** The state with the player's actives set to {id, charge, maxCharge} per slot (a slot is left out when its id is 0). */
    @SuppressWarnings("unchecked")
    private static Json.J withActives(String base, int[]... acts) {
        Json.J st = Json.parse(base);
        java.util.List<Object> l = (java.util.List<Object>) st.get("players").at(0).get("actives").raw();
        l.clear();
        for (int i = 0; i < acts.length; i++) {
            if (acts[i][0] == 0) continue;
            java.util.Map<String, Object> m = new java.util.HashMap<>();
            m.put("slot", (double) i); m.put("id", (double) acts[i][0]); m.put("name", ""); m.put("charge", (double) acts[i][1]);
            m.put("maxCharge", (double) acts[i][2]); m.put("chargeType", 0.0); m.put("battery", 0.0);
            l.add(m);
        }
        return st;
    }

    /** The picture frame {x, y, zoom} drawn for the active id (its first call), or null. */
    private static float[] pictureAt(Rec r, int id) {
        for (int i = 0; i < r.calls.size(); i++)
            if (r.names.get(i).equals("items" + id)) { float[] c = r.calls.get(i); return new float[]{c[0], c[1], c[2] / 32f}; }
        return null;
    }

    /** The charge bars drawn (the empty bar's calls): {x, y, zoom, alpha}. */
    private static java.util.List<float[]> bars(Rec r) {
        java.util.List<float[]> out = new java.util.ArrayList<>();
        for (int i = 0; i < r.calls.size(); i++)
            if (r.names.get(i).equals("bar3-Empty")) { float[] c = r.calls.get(i); out.add(new float[]{c[0], c[1], c[2] / 32f, c[7]}); }
        return out;
    }

    /** T79: the single and two templates, the bars' places, and the moves between them (pick up, drop, swap) with fading bars. */
    private static void templates(String base, Words w, Rec p) {
        final int d6 = 105, yum = 45;
        int[] bd = p.pictureBounds("items", d6), by = p.pictureBounds("items", yum);
        // single (T82): the primary at 10x, drawn corner (86, 143 - 5 * h): its drawn pixels centred on the bar; its bar at 5x, ink at (12, 18) (the cell's ink starts at 12, 4)
        Ui ui = new Ui(); ui.firstDone = true;
        p.clear(); Hud.draw(p, withActives(base, new int[]{d6, 3, 6}), ui, w, 1000);
        float[] f = pictureAt(p, d6);
        final float sy = Math.max(18, 143 - 5 * bd[3]);   // the single's corner y: the D6's drawn pixels centred on y 143
        ok(f != null && near(f[2], 10, 0.01f) && near(f[0] + bd[0] * 10, 86, 0.5f) && near(f[1] + bd[1] * 10, sy, 0.5f), "single: the active is at 10x with its drawn corner at (86, " + sy + ")");
        ok(f != null && near(f[1] + (bd[1] + bd[3] / 2f) * 10, 143, 0.5f), "single: the D6's drawn middle is on the bar's middle, y 143");
        java.util.List<float[]> b = bars(p);
        ok(b.size() == 1 && near(b.get(0)[2], 5, 0.01f) && near(b.get(0)[0] + 12 * 5, 12, 0.5f) && near(b.get(0)[1] + 4 * 5, 18, 0.5f) && b.get(0)[3] == 1f, "single: the bar is at 5x with its ink at (12, 18)");
        // two (T80): the primary at 8x with its corner where its drawn pixels are 6 points clear of the second's (Hud.pairSpot, not (120, 76));
        // the second at 4x, corner (38, 10); bars follow the drawn heights
        float[] sp = Hud.pairSpot(p, d6, yum);
        ok(!(near(sp[0], 120, 0.01f) && near(sp[1], 76, 0.01f)), "two: the test pair's spot (" + sp[0] + ", " + sp[1] + ") is not the old fixed (120, 76), so the checks below can tell");
        ui = new Ui(); ui.firstDone = true;
        p.clear(); Hud.draw(p, withActives(base, new int[]{d6, 6, 6}, new int[]{yum, 4, 6}), ui, w, 1000);
        float[] fp = pictureAt(p, d6), fs = pictureAt(p, yum);
        ok(fp != null && near(fp[2], 8, 0.01f) && near(fp[0] + bd[0] * 8, sp[0], 0.5f) && near(fp[1] + bd[1] * 8, sp[1], 0.5f), "two: the primary is at 8x with its drawn corner at the pair's spot");
        ok(fs != null && near(fs[2], 4, 0.01f) && near(fs[0] + by[0] * 4, 38, 0.5f) && near(fs[1] + by[1] * 4, 10, 0.5f), "two: the second is at 4x with its drawn corner at (38, 10)");
        b = bars(p);
        float zp = Math.max(1f, bd[3] * 8 / 50f), zs = Math.max(1f, by[3] * 4 / 50f);
        float inkP = sp[0] + bd[2] * 8 + 10, inkS = Math.max(4f, 38 - 15 - 9 * zs);
        boolean gotP = false, gotS = false;
        for (float[] x : b) {
            if (near(x[2], zp, 0.01f) && near(x[0] + 12 * zp, inkP, 0.5f) && near(x[1] + 4 * zp, sp[1], 0.5f)) gotP = true;
            if (near(x[2], zs, 0.01f) && near(x[0] + 12 * zs, inkS, 0.5f) && near(x[1] + 4 * zs, 10, 0.5f)) gotS = true;
        }
        ok(b.size() == 2 && gotP && gotS, "two: the primary's bar (zoom " + zp + ") is 10 right of it, the second's (zoom " + zs + ") 15 left of it, tops level with their items");
        ok(inkS >= 4 && near(zp, bd[3] * 8 / 50f, 0.01f), "two: the bar zoom is the drawn height over 50, and the second's bar is never left of x 4");
        // pick up: d6 alone, then d6 and yum
        ui = new Ui(); ui.firstDone = true;
        Json.J one = withActives(base, new int[]{d6, 6, 6}), two = withActives(base, new int[]{d6, 6, 6}, new int[]{yum, 4, 6});
        p.clear(); Hud.draw(p, one, ui, w, 1000);
        p.clear(); Hud.draw(p, two, ui, w, 2000);
        fs = pictureAt(p, yum);
        ok(fs != null && fs[0] + (by[0] + by[2]) * fs[2] <= 0.5f, "pick up: at the start the new second is off the left edge");
        b = bars(p);
        ok(b.size() == 1 && near(b.get(0)[3], 1f, 0.01f) && near(b.get(0)[2], 5, 0.01f), "pick up: at the start only the old (single) bar shows, at full strength");
        p.clear(); Hud.draw(p, two, ui, w, 2000 + Switch.MS / 4);
        b = bars(p);
        ok(b.size() == 1 && near(b.get(0)[2], 5, 0.01f) && near(b.get(0)[3], 0.5f, 0.02f), "pick up: a quarter in the old bar is half faded and the new bars are not there yet");
        p.clear(); Hud.draw(p, two, ui, w, 2000 + Switch.MS / 2);
        ok(bars(p).isEmpty() || bars(p).get(0)[3] < 0.02f, "pick up: halfway no bar shows");
        p.clear(); Hud.draw(p, two, ui, w, 2000 + 3 * Switch.MS / 4);
        b = bars(p);
        boolean newOnly = b.size() == 2;
        for (float[] x : b) newOnly &= near(x[3], 0.5f, 0.02f) && !near(x[2], 5, 0.01f);
        ok(newOnly, "pick up: three quarters in the two new bars are half faded in");
        fp = pictureAt(p, d6);
        ok(fp != null && fp[2] < 10 && fp[2] > 8, "pick up: the primary is shrinking from 10x towards 8x");
        // T80: and moving from the single spot to the pair's: a quarter of the way in its drawn corner is between them, off both
        p.clear(); Hud.draw(p, two, ui, w, 2000 + Switch.MS / 2);
        fp = pictureAt(p, d6);
        float cxm = fp[0] + bd[0] * fp[2], cym = fp[1] + bd[1] * fp[2];
        ok(fp != null && cxm > Math.min(86, sp[0]) - 0.5f && cxm < Math.max(86, sp[0]) + 0.5f && cym > Math.min(sy, sp[1]) - 0.5f && cym < Math.max(sy, sp[1]) + 0.5f
                && !(near(cxm, 86, 0.5f) && near(cym, sy, 0.5f)) && !(near(cxm, sp[0], 0.5f) && near(cym, sp[1], 0.5f)), "pick up: halfway the primary's corner (" + cxm + ", " + cym + ") is between the single spot and the pair's (" + sp[0] + ", " + sp[1] + ")");
        p.clear(); Hud.draw(p, two, ui, w, 2000 + Switch.MS - 1);
        fp = pictureAt(p, d6); float[] fs2 = pictureAt(p, yum);
        p.clear(); ui.wakeAt = Long.MAX_VALUE; Hud.draw(p, two, ui, w, 2000 + 5000);
        float[] rp = pictureAt(p, d6), rs = pictureAt(p, yum);
        ok(ui.wakeAt == Long.MAX_VALUE && near(fp[0], rp[0], 1.5f) && near(fp[1], rp[1], 1.5f) && near(fs2[0], rs[0], 1.5f) && near(fs2[1], rs[1], 1.5f) && bars(p).size() == 2 && bars(p).get(0)[3] == 1f,
                "pick up: the last frame is the two template (no jump), the bars at full strength, and no more frames asked for");
        // drop back: the second goes out to the left, the remaining one grows to the single template
        ui = new Ui(); ui.firstDone = true;
        p.clear(); Hud.draw(p, two, ui, w, 1000);
        p.clear(); Hud.draw(p, one, ui, w, 2000);
        fs = pictureAt(p, yum);
        ok(fs != null && near(fs[2], 4, 0.01f) && near(fs[0] + by[0] * 4, 38, 0.5f), "drop: at the start the dropped second is still where it was");
        b = bars(p);
        ok(b.size() == 2, "drop: at the start both old bars show");
        p.clear(); Hud.draw(p, one, ui, w, 2000 + 3 * Switch.MS / 4);
        b = bars(p);
        ok(b.size() == 1 && near(b.get(0)[2], 5, 0.01f) && near(b.get(0)[3], 0.5f, 0.02f), "drop: three quarters in one bar, the single one, is half faded in");
        fs = pictureAt(p, yum);
        ok(fs != null && fs[0] + (by[0] + by[2]) * fs[2] < 38 + by[2] * 4, "drop: the dropped second is on its way out to the left");
        p.clear(); Hud.draw(p, one, ui, w, 2000 + Switch.MS - 1);
        fp = pictureAt(p, d6);
        p.clear(); ui.wakeAt = Long.MAX_VALUE; Hud.draw(p, one, ui, w, 2000 + 5000);
        rp = pictureAt(p, d6);
        ok(ui.wakeAt == Long.MAX_VALUE && pictureAt(p, yum) == null && near(fp[0], rp[0], 1.5f) && near(fp[1], rp[1], 1.5f) && near(rp[2], 10, 0.01f), "drop: the last frame is the single template with only the remaining item, no more frames asked for");
        // swap: each item's bar fades out at its old place and in at its new one
        ui = new Ui(); ui.firstDone = true;
        Json.J sw = withActives(base, new int[]{yum, 4, 6}, new int[]{d6, 6, 6});
        p.clear(); Hud.draw(p, two, ui, w, 1000);
        p.clear(); Hud.draw(p, sw, ui, w, 2000);
        p.clear(); Hud.draw(p, sw, ui, w, 2000 + Switch.MS / 4);
        b = bars(p);
        boolean oldTwo = b.size() == 2;
        for (float[] x : b) oldTwo &= near(x[3], 0.5f, 0.02f);
        ok(oldTwo, "swap: a quarter in the two old bars are half faded out");
        p.clear(); Hud.draw(p, sw, ui, w, 2000 + 3 * Switch.MS / 4);
        b = bars(p);
        float zy = Math.max(1f, by[3] * 8 / 50f), zd = Math.max(1f, bd[3] * 4 / 50f);   // the yum heart is now the primary
        boolean newTwo = b.size() == 2;
        for (float[] x : b) newTwo &= near(x[3], 0.5f, 0.02f) && (near(x[2], zy, 0.01f) || near(x[2], zd, 0.01f));
        ok(newTwo, "swap: three quarters in the two new bars (zooms " + zy + " and " + zd + ") are half faded in");
        p.clear(); ui.wakeAt = Long.MAX_VALUE; Hud.draw(p, sw, ui, w, 2000 + 5000);
        fp = pictureAt(p, yum);
        float[] sp2 = Hud.pairSpot(p, yum, d6);
        ok(ui.wakeAt == Long.MAX_VALUE && near(fp[2], 8, 0.01f) && near(fp[0] + by[0] * 8, sp2[0], 0.5f) && near(fp[1] + by[1] * 8, sp2[1], 0.5f) && bars(p).size() == 2,
                "swap: once over, the Yum Heart is the primary at 8x at the spot for the new pair (" + sp2[0] + ", " + sp2[1] + ") with both bars at rest");
        // T80: halfway through the swap the Yum Heart is between the second's place and its new spot, and the D6 is between its old spot and the second's
        ui = new Ui(); ui.firstDone = true;
        p.clear(); Hud.draw(p, two, ui, w, 1000);
        p.clear(); Hud.draw(p, sw, ui, w, 2000);
        p.clear(); Hud.draw(p, sw, ui, w, 2000 + Switch.MS / 2);
        float[] my = pictureAt(p, yum), md = pictureAt(p, d6);
        float yx = my[0] + by[0] * my[2], dx = md[0] + bd[0] * md[2];
        ok(my != null && md != null && yx > 38 && yx < sp2[0] && dx > 38 && dx < sp[0] && my[2] > 4 && my[2] < 8 && md[2] > 4 && md[2] < 8, "swap: halfway the Yum Heart (corner x " + yx + ") is between 38 and its new spot and the D6 (x " + dx + ") between 38 and its old one");
        pure();
    }

    /** A solid w x h block of drawn pixels. */
    private static boolean[][] block(int w, int h) {
        boolean[][] m = new boolean[h][w];
        for (boolean[] r : m) java.util.Arrays.fill(r, true);
        return m;
    }

    /** The least distance, in points, between the drawn pixels (as squares) of two masks at the given corners and zooms. */
    private static double gap(boolean[][] a, float az, float ax, float ay, boolean[][] b, float bz, float bx, float by) {
        return gap(a, az, ax, ay, b, bz, bx, by, 12);
    }

    /** The gap between the drawn pixels once each side's offset is cut by the two outlines (T81: a square of m points), then the disc. */
    private static double gap(boolean[][] a, float az, float ax, float ay, boolean[][] b, float bz, float bx, float by, double m) {
        double best = 1e9;
        for (int j = 0; j < a.length; j++) for (int i = 0; i < a[j].length; i++) if (a[j][i])
            for (int l = 0; l < b.length; l++) for (int k = 0; k < b[l].length; k++) if (b[l][k]) {
                double dx = Math.max(0, Math.max(0, Math.max(ax + i * az - (bx + (k + 1) * bz), bx + k * bz - (ax + (i + 1) * az))) - m);
                double dy = Math.max(0, Math.max(0, Math.max(ay + j * az - (by + (l + 1) * bz), by + l * bz - (ay + (j + 1) * az))) - m);
                best = Math.min(best, Math.sqrt(dx * dx + dy * dy));
            }
        return best;
    }

    /** T80/T81: the pure spot search, on solid blocks: clear by 6 points beyond the two 12-point outlines (gap() cuts 12 from each offset), the nearest such spot, further out for a wide secondary. */
    private static void pure() {
        boolean[][] pri = block(16, 16), sec = block(10, 8);   // 128 x 128 points at 8x, 40 x 32 at 4x, corner (38, 10)
        float[] r = Switch.primarySpot(pri, 8, sec, 4, 38, 10, 120, 76, 6, 12);
        double g = gap(pri, 8, r[0], r[1], sec, 4, 38, 10);
        ok(g >= 6 - 1 && g < 6 + 1.5, "spot: blocks end whole points " + g + " (6 wanted, within the rounding) apart at (" + r[0] + ", " + r[1] + ")");
        ok(r[0] == Math.round(r[0]) && r[1] == Math.round(r[1]), "spot: the corner is whole points");
        float[] again = Switch.primarySpot(pri, 8, sec, 4, 38, 10, 120, 76, 6, 12);
        ok(java.util.Arrays.equals(r, again), "spot: the same pair gives the same spot");
        boolean[][] wide = block(32, 16);                     // 128 x 64 points at 4x: the masks are already within 6 at (120, 76)
        float[] w2 = Switch.primarySpot(pri, 8, wide, 4, 38, 10, 120, 76, 6, 12);
        ok(gap(pri, 8, 120, 76, wide, 4, 38, 10) < 6 && w2[0] > 120 && w2[1] > 76, "spot: a wide secondary leaves them close at (120, 76), so the primary lands further down and right (" + w2[0] + ", " + w2[1] + ")");
        ok(gap(pri, 8, w2[0], w2[1], wide, 4, 38, 10) >= 6 - 1, "spot: and there they are 6 clear");
        boolean[][] hole = block(16, 16);                     // a ring: an empty middle must not let the primary through
        for (int y = 4; y < 12; y++) for (int x = 4; x < 12; x++) hole[y][x] = false;
        float[] h = Switch.primarySpot(hole, 8, sec, 4, 38, 10, 120, 76, 6, 12);
        ok(gap(hole, 8, h[0], h[1], sec, 4, 38, 10) >= 6 - 1, "spot: a primary with an empty middle is still 6 clear of the second (" + h[0] + ", " + h[1] + ")");
    }

    /** The first call for each name (the second active is drawn in row runs, all at the same place), in the order given. */
    private static java.util.List<float[]> firstOf(Rec r, String... names) {
        java.util.List<float[]> out = new java.util.ArrayList<>();
        for (String n : names)
            for (int i = 0; i < r.calls.size(); i++)
                if (r.names.get(i).equals(n)) {
                    float[] c = r.calls.get(i);
                    out.add(new float[]{c[0] + c[2] / 2f, c[1] + c[3] / 2f, c[2], c[3], c[4], c[7]});
                    break;
                }
        return out;
    }

    /** The total drawn width of the calls for a region (a flipping card is drawn in columns cut to its width). */
    private static float width(Rec r, String region) {
        float sum = 0;
        for (int i = 0; i < r.calls.size(); i++) if (r.names.get(i).equals(region)) sum += r.calls.get(i)[2];
        return sum;
    }
}
