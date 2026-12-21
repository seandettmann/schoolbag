package io.github.seandettmann.schoolbag.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * T124: the left column's nine stats and Settings > Stats. Every trinket pair and single with all nine keeps the stack in
 * its room with rows no tighter than the numbers' ink (the real art's trinkets, through Render's painter); what is drawn
 * stays in the room and in order; the saved list (never saved, none, unknown keys) and toggling; the change amounts (first
 * read, up, down, fade, a new character or run, a stat switched on, the twins); and the taps and ways out of both Stats pages.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.StatsCheck <art bundle> <state.json>
 * (compiled with DesktopPainter)
 */
public final class StatsCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    private static final String ALL = "speed,tears,damage,range,shotSpeed,luck,devil,angel,planetarium";

    private static final class Text {
        final String s; final float size, x, baseline; final int color;
        Text(String s, float size, float x, float baseline, int color) { this.s = s; this.size = size; this.x = x; this.baseline = baseline; this.color = color; }
    }

    /** The bundle's sizes, the real art's trinkets and parchment edge, and a memory of the numbers and stat icons drawn. */
    private static final class Rec extends LineCheck.Sizes {
        final Painter real;
        final List<Text> texts = new ArrayList<>();
        final List<Object[]> icons = new ArrayList<>();   // region, x, y, zoom

        Rec(File art) throws Exception {
            super(art);
            real = (Painter) Class.forName("DesktopPainter").getConstructor(File.class, java.awt.Graphics2D.class)
                    .newInstance(art, new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB).createGraphics());
        }
        @Override public int[] pictureBounds(String kind, int id) { return real.pictureBounds(kind, id); }
        @Override public boolean pictureOpaque(String kind, int id, int x, int y) { return real.pictureOpaque(kind, id, x, y); }
        @Override public boolean regionOpaque(String region, int x, int y) { return real.regionOpaque(region, x, y); }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) {
            if (face == Face.NUMBER) texts.add(new Text(s, size, x, baseline, argb));
        }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) {
            if (region.startsWith("stat")) icons.add(new Object[]{region, x, y, zoom});
        }
        void clear() { texts.clear(); icons.clear(); }

        /** The column's values, top to bottom as drawn. */
        List<Text> values() {
            List<Text> v = new ArrayList<>();
            for (Text t : texts) if (t.x == Chances.TEXT_X && (t.color & 0xFFFFFF) == (Chances.FILL & 0xFFFFFF)) v.add(t);
            return v;
        }
        String valueText() { StringBuilder b = new StringBuilder(); for (Text t : values()) b.append(t.s).append(' '); return b.toString().trim(); }
        /** The change amounts: "text@size" in drawing order. */
        List<Text> changes() {
            List<Text> v = new ArrayList<>();
            for (Text t : texts) {
                int rgb = t.color & 0xFFFFFF;
                for (Style.Ground g : new Style.Ground[]{Style.ON_PALE, Style.ON_DARK, Style.ON_DIRT})
                    if (rgb == (g.plus & 0xFFFFFF) || rgb == (g.minus & 0xFFFFFF)) { v.add(t); break; }
            }
            return v;
        }
        String changeText() { StringBuilder b = new StringBuilder(); for (Text t : changes()) b.append(t.s).append(' '); return b.toString().trim(); }
    }

    private static File art;
    private static String base;
    private static Words words;
    private static Rec rec;

    private static Json.J state() throws Exception { return Json.parse(base); }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Json.J j) { return (Map<String, Object>) j.raw(); }

    private static void set(Json.J j, String key, Object v) { map(j).put(key, v); }

    private static void draw(Ui ui, Json.J s, long now) {
        rec.clear();
        ui.wakeAt = Long.MAX_VALUE;
        Hud.draw(rec, s, ui, words, now);
    }

    private static Ui ui(String stats) {
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.loadStats(stats);
        return ui;
    }

    public static void main(String[] a) throws Exception {
        art = new File(a[0]);
        base = new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8");
        words = new Words(new HashMap<String, String>(), Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8")));
        rec = new Rec(art);
        saved();
        room();
        drawn();
        changes();
        twins();
        pages();
        System.out.println(bad == 0 ? "StatsCheck: all passed" : "StatsCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static void saved() {
        final String three = "devil,angel,planetarium";
        ok(new Ui().saveStats().equals(three), "a new Ui shows the default three");
        ok(ui(null).saveStats().equals(three), "never saved: the default three");
        ok(ui("").saveStats().isEmpty(), "saved and empty: none");
        ok(ui("luck,zzz,speed").saveStats().equals("speed,luck"), "unknown keys are ignored; saved in the list's order");
        ok(ui("zzz").saveStats().isEmpty(), "only unknown keys: none");
        ok(ui(ALL).saveStats().equals(ALL), "all nine round trip");
        Ui u = ui(null);
        u.toggleStat("speed");
        u.toggleStat("angel");
        ok(u.saveStats().equals("speed,devil,planetarium"), "toggling turns one on and one off: " + u.saveStats());
        for (String k : ALL.split(",")) if (u.stats.contains(k)) u.toggleStat(k);
        ok(u.saveStats().isEmpty(), "all nine can be off");
    }

    /** The numbers' ink height at each size (Tempesta's digits). */
    private static int ink(float size) { return size == 52 ? 28 : size == 39 ? 21 : 14; }

    private static void room() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 1; i < 200; i++) if (rec.pictureBounds("trinkets", i) != null) ids.add(i);
        ok(ids.size() > 100, "the bundle's trinkets: " + ids.size());
        List<List<Integer>> held = new ArrayList<>();
        held.add(new ArrayList<Integer>());
        for (int x : ids) {
            held.add(Arrays.asList(x));
            for (int y : ids) if (x != y) held.add(Arrays.asList(x, y));
        }
        float[] tops = new float[held.size()];
        boolean[] some = new boolean[held.size()];
        for (int i = 0; i < held.size(); i++) {
            Trinkets.Layout l = Trinkets.layout(rec, held.get(i));
            tops[i] = l.top;
            some[i] = l.primary != null;
        }
        float three = Hud.PK_Y0 + 2 * Hud.PK_STEP;
        float[][] rooms = {{three + Chances.UNDER_PICKUPS, 0}, {three + Chances.UNDER_QUEUE, 1}, {three + Hud.PK_STEP + Chances.UNDER_PICKUPS, 2}};
        String[] who = {"three pickup rows", "Tainted ???", "the Bethanys"};
        for (float[] r : rooms) {
            float top = r[0], tightest = 999;
            int at = 0, fails = 0;
            for (int i = 0; i < held.size(); i++) {
                float bottom = Chances.target(tops[i], some[i]), pitch = Chances.pitch(top, bottom, 9);
                if (pitch < ink(Chances.numberSize(pitch)) || bottom - 9 * pitch < top - 0.01f) fails++;
                if (pitch < tightest) { tightest = pitch; at = i; }
            }
            ok(fails == 0, who[(int) r[1]] + ": " + held.size() + " holdings keep nine rows in the room, the tightest " + tightest + " with " + held.get(at) + " (" + fails + " failed)");
            if (r[1] == 0) ok(Math.abs(tightest - 23.4f) < 0.5f && held.get(at).contains(3) && held.get(at).contains(142), "the tightest pair is 3 with 142, about 23.4");
        }
    }

    private static void trinkets(Json.J s, int... ids) {
        @SuppressWarnings("unchecked")
        List<Object> t = (List<Object>) s.get("players").at(0).get("trinkets").raw();
        t.clear();
        for (int id : ids) { Map<String, Object> m = new HashMap<>(); m.put("id", (double) id); t.add(m); }
    }

    /** What Hud draws for the extremes: nine values, in order, inside the room. */
    private static void drawn() throws Exception {
        int[][] holds = {{}, {1}, {3, 142}, {142, 3}};
        int[] types = {0, 18, 25};
        for (int type : types) {
            for (int[] h : holds) {
                Json.J s = state();
                set(s.get("players").at(0), "type", (double) type);
                if (type == 25) set(s.get("players").at(0), "poops", Json.parse("{\"queue\":[1,2,3]}").raw());
                trinkets(s, h);
                Ui u = ui(ALL);
                draw(u, s, 1000);
                List<Text> v = rec.values();
                float top = Hud.PK_Y0 + 2 * Hud.PK_STEP + (type == 25 ? Chances.UNDER_QUEUE : type == 18 ? Hud.PK_STEP + Chances.UNDER_PICKUPS : Chances.UNDER_PICKUPS);
                Trinkets.Layout l = Trinkets.layout(rec, ints(h));
                float bottom = Chances.target(l.top, l.primary != null);
                boolean in = v.size() == 9;
                for (int i = 0; in && i < v.size(); i++) {
                    Text t = v.get(i);
                    // Tempesta's digits sit on the baseline
                    in = t.baseline - ink(t.size) >= top - 0.01f && t.baseline <= bottom + 0.01f && (i == 0 || t.baseline - ink(t.size) >= v.get(i - 1).baseline - 0.01f);
                }
                ok(in, "type " + type + " holding " + Arrays.toString(h) + ": nine numbers, apart, between " + top + " and " + bottom + " (size " + (v.isEmpty() ? 0 : v.get(0).size) + ")");
                if (type == 0 && h.length == 0) {
                    ok(v.size() == 9 && v.get(0).size == 52, "nothing held: numbers at 52");
                    StringBuilder order = new StringBuilder();
                    for (Object[] i : rec.icons) if ((Float) i[1] > 0 && order.indexOf((String) i[0]) < 0) order.append(i[0]).append(' ');
                    ok(order.toString().trim().equals("stat_speed stat_tears stat_damage stat_range stat_shotspeed stat_luck stat_devil stat_angel stat-planet"), "icons in order: " + order);
                }
                if (type == 0 && h.length == 2) ok(v.size() == 9 && v.get(0).size == 39, "3 with 142: numbers at 39");
            }
        }
        Json.J s = state();
        set(s.get("players").at(0), "stats", new HashMap<String, Object>());
        draw(ui("speed,luck"), s, 1000);
        ok(rec.valueText().equals("- -"), "a missing value reads -: " + rec.valueText());
        draw(ui(""), state(), 1000);
        ok(rec.values().isEmpty() && rec.icons.isEmpty(), "none on: the column is empty");
    }

    private static List<Integer> ints(int[] a) {
        List<Integer> l = new ArrayList<>();
        for (int i : a) l.add(i);
        return l;
    }

    private static Json.J with(double tears, double luck, double planetarium, double range) throws Exception {
        Json.J s = state();
        Json.J st = s.get("players").at(0).get("stats");
        set(st, "speed", 1.0);
        set(st, "tears", tears);
        set(st, "damage", 3.5);
        set(st, "range", range);
        set(st, "shotSpeed", 1.0);
        set(st, "luck", luck);
        set(s, "chances", Json.parse("{\"devil\":0.3,\"angel\":0.3,\"planetarium\":" + planetarium + "}").raw());
        return s;
    }

    private static void changes() throws Exception {
        Ui u = ui("tears,luck,planetarium");
        draw(u, with(2.7, 0, 0.18, 6.5), 1000);
        ok(rec.valueText().equals("2.70 0.00 18%"), "values: two decimals and whole percent: " + rec.valueText());
        ok(rec.changeText().isEmpty(), "the first read of a run shows no change");
        draw(u, with(3.41, -1, 0.21, 7.5), 2000);
        ok(rec.changeText().equals("+0.71 -1.00 +3%"), "up and down, shown stats only: " + rec.changeText());
        List<Text> c = rec.changes();
        ok(c.size() == 3 && (c.get(0).color & 0xFFFFFF) != (c.get(1).color & 0xFFFFFF), "a rise and a fall differ in colour");
        ok(c.size() == 3 && c.get(0).x > Chances.TEXT_X + 6 && c.get(0).size == 39, "beside the number, at 39");
        ok(u.wakeAt == 4000, "asks to be drawn when the fade starts: " + u.wakeAt);
        draw(u, with(3.41, -1, 0.21, 7.5), 4250);
        ok(rec.changes().size() == 3 && (rec.changes().get(0).color >>> 24) == 128, "half faded at 2.25 s");
        draw(u, with(3.41, -1, 0.21, 7.5), 4600);
        ok(rec.changeText().isEmpty(), "gone after 2.5 s");
        draw(u, with(3.414, -1, 0.21, 7.5), 5000);
        ok(rec.changeText().isEmpty(), "a change too small to show is none");
        // switched on: range changed while off, and again the moment before
        draw(u, with(3.41, -1, 0.21, 9.0), 5100);
        u.toggleStat("range");
        draw(u, with(3.41, -1, 0.21, 9.0), 5200);
        ok(rec.valueText().equals("3.41 9.00 -1.00 21%") && rec.changeText().isEmpty(), "a stat switched on flashes no old difference: " + rec.changeText());
        draw(u, with(3.41, -1, 0.21, 9.5), 5300);
        ok(rec.changeText().equals("+0.50"), "and shows the next one: " + rec.changeText());
        // another character
        Json.J other = with(5, 2, 0.5, 6);
        set(other.get("players").at(0), "type", 4.0);
        draw(u, other, 6000);
        ok(rec.changeText().isEmpty(), "a change of character shows no change");
        // another run
        Json.J run = with(1, 1, 0.1, 5);
        set(run.get("run"), "seed", "ZZZZ 1111");
        draw(u, run, 7000);
        ok(rec.changeText().isEmpty(), "a new run shows no change");
        // out of the run and back on the same seed
        Json.J off = state();
        set(off, "inRun", Boolean.FALSE);
        for (long t = 8000; t < 40000; t += 500) draw(u, off, t);
        draw(u, with(2, 2, 0.3, 5), 40000);
        for (long t = 40500; t < 50000; t += 500) draw(u, with(2, 2, 0.3, 5), t);
        ok(rec.changeText().isEmpty(), "back from no run: no change");
        // the small size's change is small too
        Json.J tight = with(2, 2, 0.3, 5);
        set(tight.get("players").at(0), "type", 18.0);
        trinkets(tight, 3, 142);
        Ui v = ui(ALL);
        draw(v, tight, 1000);
        set(tight.get("players").at(0).get("stats"), "tears", 2.5);
        draw(v, tight, 2000);
        ok(rec.changes().size() == 1 && rec.changes().get(0).size == 26, "26 beside 26");
    }

    private static Json.J twinState(double jTears, double eTears, double jLuck, double speed) throws Exception {
        Json.J s = with(jTears, jLuck, 0.2, 6);
        Json.J players = s.get("players");
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) players.raw();
        Json.J jacob = players.at(0);
        set(jacob, "type", 19.0);
        set(jacob, "twin", Json.parse("{\"index\":1,\"main\":true}").raw());
        trinkets(s);
        Json.J esau = Json.parse(base).get("players").at(0);
        set(esau, "type", 20.0);
        set(esau, "twin", Json.parse("{\"index\":0,\"main\":false}").raw());
        set(esau, "stats", Json.parse("{\"speed\":" + speed + ",\"tears\":" + eTears + ",\"damage\":3.75,\"range\":5,\"shotSpeed\":1,\"luck\":0}").raw());
        set(jacob.get("stats"), "speed", speed);
        if (list.size() > 1) list.set(1, esau.raw()); else list.add(esau.raw());
        return s;
    }

    private static void twins() throws Exception {
        Ui u = ui(ALL);
        draw(u, twinState(2.73, 2.5, 1, 1), 1000);
        List<Text> v = rec.values();
        ok(v.size() == 14, "twins: speed and the chances once, the other five twice: " + v.size());
        ok(v.size() == 14 && v.get(0).size == 52 && v.get(1).size == 39 && v.get(2).size == 26 && v.get(1).s.equals("2.73") && v.get(2).s.equals("2.50")
                && v.get(2).baseline > v.get(1).baseline, "Jacob's at 39 above Esau's at 26");
        boolean apart = true;
        for (int i = 1; i < v.size(); i++) apart &= v.get(i).baseline - ink(v.get(i).size) >= v.get(i - 1).baseline - 0.01f;
        ok(apart, "no two numbers overlap");
        draw(u, twinState(2.73, 3.0, 1, 1), 2000);
        List<Text> c = rec.changes();
        ok(c.size() == 1 && c.get(0).s.equals("+0.50") && c.get(0).size == 26 && c.get(0).baseline == rec.values().get(2).baseline, "Esau's change beside Esau's number");
        draw(u, twinState(3.0, 3.0, 1, 1.2), 6000);
        c = rec.changes();
        ok(rec.changeText().equals("+0.20 +0.27") && c.get(1).size == 39 && c.get(1).baseline == rec.values().get(1).baseline, "speed once; Jacob's beside Jacob's: " + rec.changeText());
    }

    private static int rows(Ui u) {
        int n = 0;
        for (Ui.Hit h : u.hits) if (h.w == Pages.TAB_W && h.h == Pages.STATS_STEP) n++;
        return n;
    }

    /** A tap in the middle of the Stats page's row i. */
    private static boolean tapRow(Ui u, int i) { return u.tap(595, Hud.MY + Pages.STATS_TOP + i * Pages.STATS_STEP + 30); }

    private static void pages() throws Exception {
        final float gx = Hud.COL_CX, gy = 448;
        final float statsRow = Hud.MY + Pages.TAB_TOP + 3 * Pages.TAB_STEP + 40;
        for (String leave : new String[]{"gamekid", "tab", "resume", "select", "run over"}) {
            Json.J s = state();
            set(s, "pauseMenu", Boolean.TRUE);
            Ui u = ui(null);
            u.tab = "items";
            draw(u, s, 1000); draw(u, s, 1300);
            u.tap(gx, gy);
            draw(u, s, 1400);
            if (!u.tap(595, statsRow) || !u.runStats) { ok(false, "the Stats row opens the list (" + leave + ")"); continue; }
            draw(u, s, 1500);
            if (leave.equals("gamekid")) {
                ok(rows(u) == 9, "the run's Stats page has nine rows: " + rows(u));
                ok(rec.values().size() == 3, "three in the column");
                tapRow(u, 0);
                draw(u, s, 1600);
                ok(u.saveStats().equals("speed,devil,angel,planetarium") && rec.values().size() == 4 && u.runStats, "a tap on Speed turns it on and the column follows: " + rec.valueText());
                tapRow(u, 8);
                draw(u, s, 2100);
                ok(u.saveStats().equals("speed,devil,angel") && rec.values().size() == 3, "a tap on Planetarium turns it off");
                u.tap(gx, gy);
                ok(!u.runStats && u.tab.equals("settings"), "the Gamekid returns to Settings");
                continue;
            }
            if (leave.equals("tab")) u.tap(1160, 740);
            else if (leave.equals("select")) u.mapButton(s);
            else if (leave.equals("resume")) { set(s, "pauseMenu", Boolean.FALSE); draw(u, s, 2000); }
            else { set(s, "inRun", Boolean.FALSE); for (long t = 2000; t < 40000; t += 500) draw(u, s, t); }
            ok(!u.runStats && !u.tab.equals("settings"), leave + " leaves the run's Stats page (tab " + u.tab + ")");
        }
        Ui u = ui(null);
        u.settings = "main";
        draw(u, null, 1000);
        u.tap(595, Hud.MY + 280 + 3 * 180 + 40);
        ok(u.settings.equals("stats"), "outside a run the Stats row opens the page: " + u.settings);
        draw(u, null, 1100);
        ok(rows(u) == 9, "with nine rows: " + rows(u));
        tapRow(u, 5);
        ok(u.saveStats().equals("luck,devil,angel,planetarium") && u.settings.equals("stats"), "a tap flips its stat");
        ok(Pages.iconOf("stats") == 0 && Pages.parentOf("stats").equals("main"), "a sub-page of Settings");
        draw(u, null, 1200);
        u.tap(gx, Hud.TAB_Y0);
        ok(u.settings.equals("main"), "the lit Gamekid steps back to Settings: " + u.settings);
    }
}
