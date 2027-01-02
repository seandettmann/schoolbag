package io.github.seandettmann.schoolbag.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * T217: the stats in the left column, the Stats page and the way in to it. The rows stay inside their room with every
 * trinket and pair of trinkets, for the characters with a fourth pickup row and the rest; the limits of 5, 4 and 3; the
 * saved list; toggling and the cap; the change numbers; and the taps on Settings and Stats, in a run and outside one.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.StatsColumnCheck <art bundle> <state.json>
 */
public final class StatsColumnCheck {
    private static int bad;
    private static File art;
    private static Words words;
    private static String stateText;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        if (!c) System.out.println("FAIL " + what); else System.out.println("ok   " + what);
    }

    /** A painter with the art's real shapes, which remembers what the column and the pages draw. */
    static final class Rec extends LineCheck.Sizes {
        final Map<String, int[]> at = new HashMap<>();          // region -> sheet x, y, w, h
        private final Map<String, String> sheetOf = new HashMap<>();
        private final Map<String, BufferedImage> images = new HashMap<>();
        private final Map<String, int[]> bounds = new HashMap<>();
        final List<float[]> text = new ArrayList<>();           // LuaMini glyphs: x, y top, y bottom, alpha, tint
        final Map<String, float[]> sprites = new HashMap<>();   // region -> x, y, zoom, alpha (the last drawn)
        final Map<String, float[]> pictures = new HashMap<>();  // kind + id -> x, y, zoom, alpha
        private final BitmapFont mini;

        Rec() throws Exception {
            super(StatsColumnCheck.art);
            Json.J r = Json.parse(new String(Files.readAllBytes(new File(art, "regions.json").toPath()), "UTF-8"));
            for (Map.Entry<String, Object> e : r.map().entrySet()) {
                Json.J v = new Json.J(e.getValue());
                sheetOf.put(e.getKey(), v.at(0).str());
                at.put(e.getKey(), new int[]{v.at(1).integer(), v.at(2).integer(), v.at(3).integer(), v.at(4).integer()});
            }
            mini = BitmapFont.parse(bytes("data/luamini.fnt"), "luamini");
        }

        private BufferedImage image(String path) {
            return images.computeIfAbsent(path, n -> {
                try { return ImageIO.read(new File(art, n)); } catch (Exception e) { return null; }
            });
        }

        private static int[] box(BufferedImage img, int x0, int y0, int w, int h) {
            int l = w, t = h, r = -1, b = -1;
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++)
                    if (img.getRGB(x0 + x, y0 + y) >>> 24 != 0) { l = Math.min(l, x); t = Math.min(t, y); r = Math.max(r, x); b = Math.max(b, y); }
            return r < 0 ? null : new int[]{l, t, r - l + 1, b - t + 1};
        }

        private BufferedImage sheet(String region) {
            String s = sheetOf.get(region);
            return s == null ? null : image(s.contains("/") ? s : "sheets/" + s);
        }

        @Override public byte[] bytes(String path) {
            try { return Files.readAllBytes(new File(art, path).toPath()); } catch (Exception e) { return null; }
        }
        @Override public int[] regionBounds(String region) {
            int[] g = at.get(region);
            return g == null ? null : bounds.computeIfAbsent(region, n -> box(sheet(n), g[0], g[1], g[2], g[3]));
        }
        @Override public boolean regionOpaque(String region, int x, int y) {
            int[] g = at.get(region);
            return x >= 0 && y >= 0 && x < g[2] && y < g[3] && sheet(region).getRGB(g[0] + x, g[1] + y) >>> 24 != 0;
        }
        @Override public int[] pictureBounds(String kind, int id) {
            int[] known = bounds.get(kind + id);
            if (known != null) return known;
            BufferedImage img = image(kind + "/" + id + ".png");
            return img == null ? null : bounds.computeIfAbsent(kind + id, n -> box(img, 0, 0, img.getWidth(), img.getHeight()));
        }
        /** Each picture's drawn pixels, read once: the sweep of pairs asks for them millions of times. */
        private final Map<Integer, boolean[][]> masks = new HashMap<>();
        @Override public boolean pictureOpaque(String kind, int id, int x, int y) {
            if (!kind.equals("trinkets")) return true;
            boolean[][] m = masks.get(id);
            if (m == null) {
                BufferedImage img = image(kind + "/" + id + ".png");
                m = new boolean[img.getHeight()][img.getWidth()];
                for (int j = 0; j < m.length; j++)
                    for (int i = 0; i < m[j].length; i++) m[j][i] = img.getRGB(i, j) >>> 24 != 0;
                masks.put(id, m);
            }
            return y >= 0 && y < m.length && x >= 0 && x < m[y].length && m[y][x];
        }
        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
            pictures.put(kind + id, new float[]{x, y, zoom, alpha});
            return true;
        }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) { sprites.put(region, new float[]{x, y, zoom, alpha}); }
        @Override public void spritePart(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {
            if (region.equals("luamini")) text.add(new float[]{x, y, y + sh * zoom, alpha, -1});
        }
        @Override public void spritePartTint(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha, int rgb) {
            if (region.equals("luamini")) text.add(new float[]{x, y, y + sh * zoom, alpha, rgb});
        }

        void clear() { text.clear(); sprites.clear(); pictures.clear(); }

        /** T219: the PHD drawn at 6x, its drawn pixels centred on the slot at cy, and the Gamekid not drawn there. */
        boolean phd(float cy) {
            float[] s = pictures.get("items75");
            if (s == null || s[2] != 6 || s[3] != 1f) return false;
            int[] b = pictureBounds("items", 75);
            return Math.abs(s[0] + b[2] * 3f - Hud.COL_CX) < 0.01f && Math.abs(s[1] + b[3] * 3f - cy) < 0.01f;
        }

        /** The usual Gamekid, and no PHD. */
        boolean gamekid() { return sprites.containsKey("gamekid") && !pictures.containsKey("items75"); }

        /** How many change glyphs of a colour the last frame drew. */
        int tinted(int rgb) {
            int n = 0;
            for (float[] t : text) if ((int) t[4] == rgb) n++;
            return n;
        }
    }

    public static void main(String[] a) throws Exception {
        art = new File(a[0]);
        stateText = new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8");
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        words = new Words(new HashMap<>(), items);
        saved();
        room();
        drawn();
        duality();
        changes();
        pages();
        System.out.println(bad == 0 ? "StatsColumnCheck ok" : "StatsColumnCheck " + bad + " failed");
        if (bad > 0) System.exit(1);
    }

    private static void saved() {
        Ui ui = new Ui();
        ok(ui.saveStats().equals("") && ui.statCount() == 0, "a new install: none on");
        ui.loadStats("devil");
        ui.loadStats(null);
        ok(ui.statCount() == 0, "never saved: none");
        ui.loadStats("");
        ok(ui.saveStats().equals("") && ui.statCount() == 0, "saved empty: none");
        ui.loadStats("luck,nonsense,tears,luck");
        ok(ui.saveStats().equals("luck,tears"), "unknown and doubled keys are ignored: " + ui.saveStats());
        ui.loadStats("speed,tears,damage,range,shotSpeed,luck,devil");
        ok(ui.saveStats().equals("speed,tears,damage,range,shotSpeed"), "more than five: the first five");
        ok(!ui.toggleStat("luck") && ui.statCount() == 5 && !ui.statOn("luck"), "a sixth stays off");
        ok(ui.toggleStat("tears") && !ui.statOn("tears") && ui.toggleStat("luck") && ui.statOn("luck"), "off makes room for another");
        ok(StatColumn.limit(18, 0) == 5 && StatColumn.limit(36, 1) == 4 && StatColumn.limit(25, 2) == 3 && StatColumn.limit(0, 2) == 5
                && StatColumn.limit(19, 0) == 5, "5, 4 and 3 rows for the Bethanys and Tainted ???, five for the rest");
    }

    private static List<StatColumn.Row> fake(int n, int two) {
        List<StatColumn.Row> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            StatColumn.Row r = new StatColumn.Row();
            r.values = new Long[i < two ? 2 : 1];
            out.add(r);
        }
        return out;
    }

    /** Every trinket alone and in pairs, for each height of pickups: the rows fit without squeezing together. */
    private static void room() throws Exception {
        Rec p = new Rec();
        List<Integer> ids = new ArrayList<>();
        for (String f : new File(art, "trinkets").list()) ids.add(Integer.parseInt(f.substring(0, f.indexOf('.'))));
        java.util.Collections.sort(ids);
        List<float[]> tops = new ArrayList<>();   // trinkets held, highest top, and their ids
        tops.add(new float[]{0, Trinkets.layout(p, Arrays.<Integer>asList()).top, 0, 0});
        for (int one : ids) {
            tops.add(new float[]{1, Trinkets.layout(p, Arrays.asList(one)).top, one, 0});
            for (int other : ids) if (one != other) tops.add(new float[]{2, Trinkets.layout(p, Arrays.asList(one, other)).top, one, other});
        }
        // {character, where the pickups' room starts}: three rows, Bethany, Tainted Bethany, Tainted ???
        int[][] who = {{0, 560}, {18, 637}, {36, 637}, {25, 640}};
        int failed = 0, smallest = StatColumn.BIGGEST;
        float least = Float.MAX_VALUE;
        for (int[] w : who)
            for (float[] t : tops) {
                int held = (int) t[0], n = StatColumn.limit(w[0], held);
                float bottom = t[1] - (held == 0 ? StatColumn.EMPTY_GAP : StatColumn.TRINKET_GAP);
                StatColumn.Places at = StatColumn.places(fake(n, 0), bottom - w[1], bottom);
                float up = at.mid[0] - at.pitch[0] / 2f;
                boolean fits = up >= w[1] - 1 && at.mid[n - 1] + at.pitch[n - 1] / 2f <= bottom + 1 && at.pitch[0] >= 12 * at.zoom;
                if (!fits && failed++ < 5) System.out.println("  character " + w[0] + ", trinkets " + (int) t[2] + "," + (int) t[3] + ": room " + (bottom - w[1]) + ", zoom " + at.zoom);
                smallest = Math.min(smallest, at.zoom);
                least = Math.min(least, bottom - w[1]);
            }
        ok(failed == 0, ids.size() + " trinkets, every one and pair, " + who.length + " characters: rows inside the room and never squeezed (least room "
                + Math.round(least) + ", smallest zoom " + smallest + "); " + failed + " do not");
        for (float room : new float[]{500, 360}) {
            StatColumn.Places at = StatColumn.places(fake(5, 5), room, 1060);
            ok(at.mid[0] - at.pitch[0] / 2f >= 1060 - room - 1 && at.pitch[0] >= 16 * at.zoom, "Jacob and Esau, five two-line rows in " + (int) room + ": zoom " + at.zoom);
        }
    }

    // ---- whole frames ----

    @SuppressWarnings("unchecked")
    private static Map<String, Object> raw(Json.J j) { return (Map<String, Object>) j.raw(); }

    @SuppressWarnings("unchecked")
    private static Json.J state(int type, int... trinkets) {
        Json.J s = Json.parse(stateText);
        Map<String, Object> pl = raw(s.get("players").at(0));
        pl.put("type", (double) type);
        List<Object> t = new ArrayList<>();
        for (int id : trinkets) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", (double) id);
            m.put("name", "");
            t.add(m);
        }
        pl.put("trinkets", t);
        if (type == 25) pl.put("poops", Json.parse("{\"queue\":[1,2,3],\"max\":9}").raw());
        return s;
    }

    private static void draw(Rec p, Json.J s, Ui ui, long now) {
        p.clear();
        Hud.draw(p, s, ui, words, now);
    }

    /** The drawn frame: the column's ink is under the pickups' and over the trinkets'. */
    private static void drawn() throws Exception {
        Rec p = new Rec();
        String[] icons = {"stat_speed", "stat_tears", "stat_damage", "stat_range", "stat_shotspeed"};
        for (int type : new int[]{0, 18, 36, 25})
            for (int[] held : new int[][]{{}, {1}, {3, 142}}) {
                Ui ui = new Ui();
                ui.loadStats("speed,tears,damage,range,shotSpeed");
                Json.J s = state(type, held);
                draw(p, s, ui, 1000);
                float pickups = 0, top = 1080, bottom = 0;
                for (Map.Entry<String, float[]> e : p.sprites.entrySet()) {
                    String n = e.getKey();
                    if (!n.startsWith("pk3_") && !n.startsWith("pb-")) continue;
                    int[] b = p.regionBounds(n);
                    pickups = Math.max(pickups, e.getValue()[1] + (b[1] + b[3]) * e.getValue()[2]);
                }
                int shown = 0;
                for (String icon : icons) {
                    float[] at = p.sprites.get(icon);
                    if (at == null) continue;
                    shown++;
                    int[] b = p.regionBounds(icon);
                    top = Math.min(top, at[1] + b[1] * at[2]);
                    bottom = Math.max(bottom, at[1] + (b[1] + b[3]) * at[2]);
                    if (at[3] != 0.5f) ok(false, "an icon not at half opacity");
                }
                float trinket = Trinkets.layout(p, toList(held)).top;
                int most = StatColumn.limit(type, held.length);
                ok(shown == most && top >= pickups && bottom <= (held.length == 0 ? Hud.H : trinket),
                        "character " + type + ", " + held.length + " trinkets: " + shown + " rows (" + most + "), ink " + Math.round(top) + " to "
                                + Math.round(bottom) + " between " + Math.round(pickups) + " and " + Math.round(trinket));
            }
        Ui ui = new Ui();
        ui.loadStats("");
        draw(p, state(0), ui, 1000);
        ok(p.text.isEmpty() && !p.sprites.containsKey("stat_devil"), "all off: nothing drawn");
        ui.loadStats("devil,angel");
        Json.J s = state(0);
        ok(StatColumn.rows(ui, s, null).size() == 2, "two deal chances are two rows");
        @SuppressWarnings("unchecked") List<Object> held = (List<Object>) s.get("players").at(0).get("items").raw();
        held.add(Json.parse("{\"id\":498,\"name\":\"\"}").raw());
        draw(p, s, ui, 2000);
        ok(StatColumn.rows(ui, s, null).size() == 1 && p.sprites.containsKey("stat_duality") && !p.sprites.containsKey("stat_devil"), "Duality: one row");
        ui.loadStats("angel");
        ok(StatColumn.rows(ui, s, null).size() == 1, "Duality with only Angel on still shows the one row");
        StatColumn.Row r = StatColumn.rows(ui, state(0), null).get(0);
        ok(StatColumn.text(r, null).equals("-") && StatColumn.text(r, 333L).equals("33.3%"), "a chance in one decimal, a missing value a dash");
    }

    /** Duality's ink keeps off the ink of whatever can stand above it or below it, at every zoom and in drawn frames. */
    private static void duality() throws Exception {
        Rec p = new Rec();
        int[] d = p.regionBounds("stat_duality");
        String[] above = {"stat_speed", "stat_tears", "stat_damage", "stat_range", "stat_shotspeed", "stat_luck"};
        for (int z = StatColumn.SMALLEST; z <= StatColumn.BIGGEST; z++) {
            float iz = StatColumn.iconZoom("stat_duality", z), pitch = StatColumn.ONE_LINE * z;
            float top = -8 * iz + d[1] * iz, bottom = top + d[3] * iz;   // from its row's middle
            boolean clear = true;
            for (String icon : above) {
                int[] b = p.regionBounds(icon);
                clear &= -pitch - 8 * z + (b[1] + b[3]) * z <= top;
            }
            int[] b = p.regionBounds("stat-planet");
            clear &= pitch - 8 * z + b[1] * z >= bottom;
            ok(clear, "Duality's icon at zoom " + z + " (" + iz + ") clear of the rows above and below");
        }
        String[] keys = {"speed", "tears", "damage", "range", "shotSpeed", "luck"};
        for (int[] held : new int[][]{{}, {3, 142}})
            for (int k = 0; k < keys.length; k++) {
                Ui ui = new Ui();
                ui.loadStats(keys[k] + ",devil,planetarium");
                Json.J s = state(25, held);
                @SuppressWarnings("unchecked") List<Object> items = (List<Object>) s.get("players").at(0).get("items").raw();
                items.add(Json.parse("{\"id\":498,\"name\":\"\"}").raw());
                draw(p, s, ui, 1000);
                float[] up = ink(p, above[k]), mid = ink(p, "stat_duality"), down = ink(p, "stat-planet");
                ok(up[1] <= mid[0] && mid[1] <= down[0], "drawn, " + held.length + " trinkets: " + keys[k] + " ends " + up[1] + ", Duality "
                        + mid[0] + " to " + mid[1] + ", Planetarium from " + down[0]);
            }
    }

    /** The top and bottom of a sprite's drawn pixels in the last frame. */
    private static float[] ink(Rec p, String region) {
        float[] at = p.sprites.get(region);
        int[] b = p.regionBounds(region);
        return new float[]{at[1] + b[1] * at[2], at[1] + (b[1] + b[3]) * at[2]};
    }

    private static List<Integer> toList(int[] a) {
        List<Integer> out = new ArrayList<>();
        for (int v : a) out.add(v);
        return out;
    }

    private static final int UP = Style.STAT_UP, DOWN = Style.STAT_DOWN;

    private static void set(Json.J s, int player, String key, double v) { raw(s.get("players").at(player).get("stats")).put(key, v); }

    private static void changes() throws Exception {
        Rec p = new Rec();
        Ui ui = new Ui();
        ui.loadStats("damage,devil");
        Json.J s = state(0);
        set(s, 0, "damage", 5);
        draw(p, s, ui, 1000);
        ok(p.tinted(UP) == 0 && p.tinted(DOWN) == 0, "no change on a run's first read");
        set(s, 0, "damage", 6.2);
        raw(s.get("chances")).put("devil", 0.01);
        draw(p, s, ui, 2000);
        ok(p.tinted(UP) == "+1.20".length() && p.tinted(DOWN) > 0, "up in green, down in red");
        draw(p, s, ui, 4250);
        float a = 0;
        for (float[] t : p.text) if ((int) t[4] == UP) a = t[3];
        ok(a > 0 && a < 0.5f, "fading after 2 s: " + a);
        draw(p, s, ui, 4600);
        ok(p.tinted(UP) == 0, "gone after the fade");
        set(s, 0, "tears", 9);
        draw(p, s, ui, 5000);
        ui.toggleStat("tears");
        draw(p, s, ui, 5100);
        ok(p.tinted(UP) == 0, "switched on: no difference from while it was off");
        ui.toggleStat("tears");
        draw(p, s, ui, 5200);
        set(s, 0, "tears", 11);
        draw(p, s, ui, 5300);
        ui.toggleStat("tears");
        draw(p, s, ui, 5400);
        ok(p.tinted(UP) == 0, "changed while off, then switched on: nothing");
        raw(s.get("players").at(0)).put("type", 5.0);
        set(s, 0, "damage", 2);
        draw(p, s, ui, 5500);
        ok(p.tinted(DOWN) == 0, "no change on a character change");

        // Jacob and Esau: his own damage over Jacob's, one speed
        Json.J t = state(19);
        Map<String, Object> jacob = raw(t.get("players").at(0));
        jacob.put("twin", Json.parse("{\"index\":1,\"main\":true}").raw());
        Map<String, Object> esau = raw(Json.parse(stateText).get("players").at(0));
        esau.put("type", 20.0);
        @SuppressWarnings("unchecked") List<Object> players = (List<Object>) t.get("players").raw();
        while (players.size() > 1) players.remove(1);
        players.add(esau);
        set(t, 0, "damage", 5);
        set(t, 1, "damage", 7);
        Ui two = new Ui();
        two.loadStats("speed,damage,devil,angel,planetarium");
        List<StatColumn.Row> rows = StatColumn.rows(two, t, Hud.twins(t));
        ok(rows.size() == 5 && rows.get(0).values.length == 1 && rows.get(1).values.length == 2 && rows.get(2).values.length == 1,
                "twins: damage has two values, speed and the chances one");
        draw(p, t, two, 1000);
        set(t, 1, "damage", 6);
        draw(p, t, two, 1500);
        ok(p.tinted(DOWN) == "-1.00".length() && p.tinted(UP) == 0, "Esau's change is his own");
    }

    private static float[] centre(Rec p, String region) {
        float[] s = p.sprites.get(region);
        if (s == null) throw new IllegalStateException(region + " not drawn");
        int[] b = p.regionBounds(region);
        return new float[]{s[0] + (b[0] + b[2] / 2f) * s[2], s[1] + (b[1] + b[3] / 2f) * s[2]};
    }

    private static void tap(Rec p, Ui ui, Json.J s, long now, String region) {
        float[] c = centre(p, region);
        ui.tap(c[0], c[1]);
        draw(p, s, ui, now);
    }

    /** The page's own tap areas keep off each other and the R Key. */
    private static boolean clear(Ui ui) {
        List<float[]> all = new ArrayList<>();
        for (Ui.Hit h : ui.hits) if (h.x >= Menu.LEFT && h.x + h.w <= Menu.RIGHT + 1) all.add(new float[]{h.x, h.y, h.x + h.w, h.y + h.h});
        float[] k = ui.restart.area;
        if (k != null) all.add(new float[]{k[0], k[1], k[0] + k[2], k[1] + k[3]});
        for (int i = 0; i < all.size(); i++)
            for (int j = i + 1; j < all.size(); j++) {
                float[] a = all.get(i), b = all.get(j);
                if (a[0] < b[2] - 0.5f && b[0] < a[2] - 0.5f && a[1] < b[3] - 0.5f && b[1] < a[3] - 0.5f) return false;
            }
        return true;
    }

    private static void pages() throws Exception {
        Rec p = new Rec();
        // by default every stat on the page is off
        Ui ui = new Ui();
        ui.settings = "stats";
        draw(p, null, ui, 500);
        boolean faded = true;
        for (String[] st : Chances.STATS) faded &= p.sprites.get(st[0])[3] == StatsPage.OFF_ALPHA;
        ok(faded && ui.statCount() == 0, "the Stats page starts with all nine off");

        // outside a run
        ui = new Ui();
        ui.loadStats("devil,angel,planetarium");
        ui.settings = "main";
        draw(p, null, ui, 1000);
        draw(p, null, ui, 2000);
        ok(p.sprites.containsKey("mw_stats") && clear(ui), "outside a run: Settings has Stats, no tap areas overlap");
        ok(p.gamekid(), "outside a run: the Gamekid before the Stats page");
        tap(p, ui, null, 3000, "mw_stats");
        ok(p.phd(Hud.TAB_Y0) && !p.sprites.containsKey("gamekid"), "the Stats page: the PHD at 6x has the Gamekid's place");
        ok(ui.settings.equals("stats") && Pages.iconOf(ui.settings) == 0 && Pages.parentOf(ui.settings, "help").equals("main"), "it opens the Stats page, a sub-page of Settings");
        ok(p.sprites.get("stat_speed")[3] == StatsPage.OFF_ALPHA && p.sprites.get("stat_devil")[3] == 1f, "off is faded, on is solid");
        tap(p, ui, null, 3100, "stat_speed");
        tap(p, ui, null, 3200, "stat_tears");
        ok(ui.saveStats().equals("devil,angel,planetarium,speed,tears"), "taps switch them on: " + ui.saveStats());
        float[] c = centre(p, "stat_damage");
        ok(!ui.tap(c[0], c[1]) && !ui.statOn("damage"), "a sixth tap does nothing");
        draw(p, null, ui, 3300);
        tap(p, ui, null, 3400, "stat_speed");
        ok(!ui.statOn("speed"), "a tap switches one off");
        ui.tap(Hud.COL_CX, Hud.TAB_Y0);
        ok(ui.settings.equals("main"), "the Settings icon returns to Settings");
        draw(p, null, ui, 3500);
        ok(p.gamekid(), "and the Gamekid is back");
        tap(p, ui, null, 3600, "mw_stats");
        ui.tap(Hud.COL_CX, Hud.TAB_Y0 + Hud.TAB_STEP);
        draw(p, null, ui, 3700);
        ok(ui.settings.equals("help") && p.gamekid(), "another page's icon leaves it, Gamekid back");

        // in a paused run
        for (boolean can : new boolean[]{false, true}) {
            ui = new Ui();
            ui.tab = "settings";
            Json.J s = state(0);
            raw(s).put("pauseMenu", true);
            if (can) raw(s.get("mod")).put("canRestart", true);
            draw(p, s, ui, 1000);
            draw(p, s, ui, 2000);
            ok(p.sprites.containsKey("mw_stats") && (ui.restart.area != null) == can && clear(ui), "paused" + (can ? " with the R Key" : "") + ": Settings has Stats, no tap areas overlap");
            ok(p.sprites.get("mw_hud")[2] == (can ? 4 : 5) && p.sprites.get("mw_dyn")[2] == 4, "its lettering's size");
            ok(p.gamekid(), "paused: the Gamekid before the Stats page");
            tap(p, ui, s, 2100, "mw_stats");
            ok(p.phd(Hud.GK_CY) && !p.sprites.containsKey("gamekid"), "paused: the PHD at 6x has the Gamekid's place above Map");
            ok(ui.statsPage && p.sprites.containsKey("stat_luck") && ui.restart.area == null, "the Stats page in the tab, with no R Key");
            ui.tap(Hud.COL_CX, Hud.GK_CY);
            draw(p, s, ui, 2200);
            ok(!ui.statsPage && ui.tab.equals("settings") && p.sprites.containsKey("mw_stats"), "the Settings icon returns to Settings");
            ok(p.gamekid(), "and the Gamekid is back");
            tap(p, ui, s, 2300, "mw_stats");
            ui.tap(Hud.COL_CX, Hud.TAB_Y0);
            draw(p, s, ui, 2400);
            ok(!ui.statsPage && ui.tab.equals("map") && p.gamekid(), "another tab leaves it, Gamekid back");
            ui.tap(Hud.COL_CX, Hud.GK_CY);
            draw(p, s, ui, 2500);
            tap(p, ui, s, 2600, "mw_stats");
            raw(s).put("pauseMenu", false);
            draw(p, s, ui, 2700);
            draw(p, s, ui, 3700);
            ok(!ui.statsPage && !ui.tab.equals("settings") && !p.pictures.containsKey("items75"), "resuming leaves it, no PHD");
        }
    }
}
