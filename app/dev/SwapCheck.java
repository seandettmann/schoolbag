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
        ok(front[0] && !front[1], "a card to the front, a non-card to the back: the card flips, the other slides");
        boolean[] back = Switch.flips(new boolean[]{false, true}, new int[]{1, 0});
        ok(!back[0] && !back[1], "a non-card to the front, a card to the back: both swap");
        boolean[] gone = Switch.flips(new boolean[]{true, true}, new int[]{1, -1});
        ok(gone[0] && !gone[1], "the first used up: the old second, a card, flips to the front; the new one only fades in");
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
    static final class Rec extends LineCheck.Sizes {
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
            {"pill:0:3,card:1:0", "card:1:0,pill:0:3", "pill-3,card-1", "flip", "slide"},   // the card to the front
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
