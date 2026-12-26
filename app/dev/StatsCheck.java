package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * T135: the nine stats on the Notes tab. The mark levels at each boundary; where the chances, lines, icons, marks and
 * change numbers go for one player and for Jacob and Esau; the changes and their fade (tracked on every tab, a new run
 * or character starting afresh); missing values; a bundle without the marks sheet; nothing in the left column on any
 * tab; and no Stats row in either Settings.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.StatsCheck <art bundle> <state.json>
 */
public final class StatsCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    private static final class Text {
        final String s; final float size, x, baseline; final int color;
        Text(String s, float size, float x, float baseline, int color) { this.s = s; this.size = size; this.x = x; this.baseline = baseline; this.color = color; }
    }

    private static final class Frame {
        final int n, row; final float x, y, zoom, alpha;
        Frame(int sx, int sy, float x, float y, float zoom, float alpha) {
            row = sy / Chances.MARK_VARIANT;
            int found = -1;
            for (int i = 0; i < Chances.FRAMES.length; i++) if (Chances.FRAMES[i][0] == sx && Chances.FRAMES[i][1] == sy % Chances.MARK_VARIANT) found = i;
            n = found;
            this.x = x; this.y = y; this.zoom = zoom; this.alpha = alpha;
        }
    }

    /** The bundle's sizes and a memory of the numbers, stat icons, heads, marks and pencil lines drawn. */
    private static final class Rec extends LineCheck.Sizes {
        final List<Text> texts = new ArrayList<>();
        final List<Object[]> sprites = new ArrayList<>();   // region, x, y, zoom
        final List<Frame> frames = new ArrayList<>();
        final List<float[]> pencil = new ArrayList<>();     // x, y, w, h
        boolean noSheet;

        Rec(File art) throws Exception { super(art); }
        @Override public int[] size(String region) { return noSheet && region.equals(Chances.SHEET) ? null : super.size(region); }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) {
            if (face == Face.NUMBER) texts.add(new Text(s, size, x, baseline, argb));
        }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) {
            if (region.startsWith("stat") || region.startsWith("head_")) sprites.add(new Object[]{region, x, y, zoom});
        }
        @Override public void spritePart(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {
            if (region.equals(Chances.SHEET)) frames.add(new Frame(sx, sy, x, y, zoom, alpha));
        }
        @Override public void rect(float x, float y, float w, float h, int argb) {
            if (argb == Chances.PENCIL) pencil.add(new float[]{x, y, w, h});
        }
        void clear() { texts.clear(); sprites.clear(); frames.clear(); pencil.clear(); }

        /** The change numbers: the ones in a rise's or a fall's colour. */
        List<Text> changes() {
            List<Text> v = new ArrayList<>();
            for (Text t : texts) { int rgb = t.color & 0xFFFFFF; if (rgb == (Style.PLUS & 0xFFFFFF) || rgb == (Style.MINUS & 0xFFFFFF)) v.add(t); }
            return v;
        }
        String changeText() { StringBuilder b = new StringBuilder(); for (Text t : changes()) b.append(t.s).append(' '); return b.toString().trim(); }
        /** The chances' percents. */
        String chanceText() { StringBuilder b = new StringBuilder(); for (Text t : texts) if (t.size == Chances.CHANCE_SIZE) b.append(t.s).append(' '); return b.toString().trim(); }
        /** The marks lit at each place that has a faint set, in drawing order. */
        String markText() {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < frames.size(); i++) {
                Frame f = frames.get(i);
                if (f.alpha >= 1) continue;
                Frame over = i + 1 < frames.size() && frames.get(i + 1).alpha >= 1 ? frames.get(i + 1) : null;
                b.append(over == null ? 0 : over.n);
            }
            return b.toString();
        }
        /** Where the faint sets are: "x,y@zoom/row" for each. */
        String places() {
            StringBuilder b = new StringBuilder();
            for (Frame f : frames) if (f.alpha < 1) b.append((int) f.x).append(',').append((int) f.y).append('@').append((int) f.zoom).append('/').append(f.row).append(' ');
            return b.toString().trim();
        }
    }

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

    private static Ui ui(String tab) {
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.tab = tab;
        return ui;
    }

    /** speed, tears, damage, range, shot speed, luck; then the three chances. */
    private static Json.J with(double[] st, String chances) throws Exception {
        Json.J s = state();
        Json.J stats = s.get("players").at(0).get("stats");
        for (int i = 0; i < 6; i++) set(stats, Chances.STATS[i][1], st[i]);
        set(s, "chances", Json.parse(chances).raw());
        return s;
    }

    private static final double[] MOCK = {1.34, 3.41, 9.8, 4.25, 1.1, -1};   // 4, 3, 6, 1, 3, 1 marks
    private static final String CH = "{\"devil\":0.33,\"angel\":0.33,\"planetarium\":0.21}";

    private static double[] mock() { return MOCK.clone(); }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        base = new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8");
        words = new Words(new HashMap<String, String>(), Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8")));
        rec = new Rec(art);
        levels();
        onePlayer();
        changes();
        twins();
        elsewhere();
        settings();
        System.out.println(bad == 0 ? "StatsCheck: all passed" : "StatsCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static void levels() throws Exception {
        double[][] want = {
                {.67, .89, 1.12, 1.34, 1.56, 1.78, 2.00},
                {1.59, 2.33, 3.14, 4.00, 4.92, 5.87, 6.87},
                {1.70, 2.84, 4.22, 5.85, 7.70, 9.78, 12.07},
                {4.25, 5.75, 7.25, 8.75, 10.25, 11.75, 13.25},
                {.70, .90, 1.10, 1.30, 1.50, 1.70, 1.90},
                {-1.50, -.50, .50, 1.50, 2.50, 3.50, 4.50}};
        String[] name = {"speed", "tears", "damage", "range", "shot speed", "luck"};
        for (int i = 0; i < 6; i++) {
            boolean good = true;
            for (int k = 0; k < 7; k++) {
                long at = Math.round(want[i][k] * 100);
                good &= Chances.level(i, at) == k + 1 && Chances.level(i, at - 1) == k;
            }
            ok(good && Chances.level(i, -100000) == 0 && Chances.level(i, 100000) == 7, name[i] + ": a mark at each level, none a hundredth under");
        }
        // rounded to two places before it is compared
        double[] st = mock();
        st[0] = 0.669; st[1] = 1.586; st[2] = 1.6949; st[3] = 4.249; st[4] = 0.70; st[5] = -1.5;
        draw(ui("notes"), with(st, CH), 1000);
        ok(rec.markText().equals("110111"), "0.669 is .67 and 1.586 is 1.59, 1.6949 is not 1.70: " + rec.markText());
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) <= 0.6f; }

    private static void onePlayer() throws Exception {
        Ui u = ui("notes");
        draw(u, with(mock(), CH), 1000);
        ok(rec.markText().equals("436131"), "marks: speed, tears, damage, range, shot speed, luck: " + rec.markText());
        ok(rec.places().equals("373,478@5/0 723,478@5/0 373,552@5/1 723,552@5/1 373,626@5/0 723,626@5/0"), "two columns at 5x, rows alternating the variants: " + rec.places());
        boolean faint = true;
        for (Frame f : rec.frames) faint &= f.alpha >= 1 || (f.n == 7 && near(f.alpha, 0.28f));
        ok(faint, "a faint full set under each");
        ok(rec.chanceText().equals("33% 33% 21%"), "chances: " + rec.chanceText());
        boolean centred = true;
        int k = 0;
        for (Text t : rec.texts) if (t.size == 78) centred &= near(t.x + rec.width(Face.NUMBER, 78, t.s) / 2, 346 + 250 * k++) && near(t.baseline, Face.NUMBER.baseline(388 - 39 - 6, 78, 78)) && t.color == Style.INK_1;
        ok(centred && k == 3, "percents centred on x 346, 596, 846 at y 388");
        // the fill pass of each icon (after its four outlines)
        Map<String, Object[]> at = new HashMap<>();
        for (Object[] i : rec.sprites) at.put((String) i[0], i);
        boolean icons = true;
        String[] chance = {"stat_devil", "stat_angel", "stat-planet"};
        for (int i = 0; i < 3; i++) {
            Object[] o = at.get(chance[i]);
            icons &= o != null && near((Float) o[1], 346 + 250 * i - 56) && (Float) o[3] == 7f && near((Float) o[2] + rec.size(chance[i])[1] * 3.5f, 278);
        }
        ok(icons, "chance icons at 7x, centred on their columns at y 278");
        icons = true;
        for (int i = 0; i < 6; i++) {
            String n = Chances.STATS[i][0];
            Object[] o = at.get(n);
            icons &= o != null && near((Float) o[1], (i % 2 == 0 ? 421 : 771) - 112) && (Float) o[3] == 3f && near((Float) o[2] + rec.size(n)[1] * 1.5f, 518 + (i / 2) * 74);
        }
        ok(icons, "stat icons at 3x left of their marks");
        ok(!at.containsKey("head_jacob"), "no heads for one player");
        float lo = 9999, hi = 0;
        boolean two = true;
        for (float[] r : rec.pencil) { two &= near(r[1], 456) || near(r[1], 458) || near(r[1], 730) || near(r[1], 732); lo = Math.min(lo, r[0]); hi = Math.max(hi, r[0] + r[2]); }
        ok(two && lo == 232 && hi == 970 && rec.pencil.size() > 80, "two pencil lines from 232 to 970 at y 456 and 730");

        Json.J s = state();
        set(s.get("players").at(0), "stats", new HashMap<String, Object>());
        set(s, "chances", new HashMap<String, Object>());
        draw(ui("notes"), s, 1000);
        ok(rec.chanceText().equals("- - -") && rec.markText().equals("000000"), "missing values: \"-\" and the faint sets alone: " + rec.chanceText() + " " + rec.markText());
        // HUD gaps 13: Duality makes the two deal chances one
        Ui du = ui("notes");
        Json.J d = with(mock(), CH);
        Map<String, Object> duality = new HashMap<>();
        duality.put("id", 498.0);
        ((java.util.List<Object>) d.get("players").at(0).get("items").raw()).add(duality);
        Map<String, Object> half = new HashMap<>();
        half.put("devil", 0.2); half.put("angel", 0.13); half.put("planetarium", 0.21);
        set(d, "chances", half);
        draw(du, d, 1000);
        boolean merged = false, apart = false;
        for (Object[] i : rec.sprites) { merged |= "stat_duality".equals(i[0]); apart |= "stat_devil".equals(i[0]) || "stat_angel".equals(i[0]); }
        ok(merged && !apart && rec.chanceText().equals("33% 21%"), "Duality: one icon and one number: " + rec.chanceText());
        half.put("devil", 0.3);
        draw(du, d, 2000);
        ok(du.changes.containsKey("deal") && du.changes.get("deal")[0] == 10 && !du.changes.containsKey("devil"), "its change is tracked as one");
        rec.noSheet = true;
        draw(ui("notes"), with(mock(), CH), 1000);
        ok(rec.frames.isEmpty() && rec.chanceText().equals("33% 33% 21%"), "a bundle without the sheet draws the page with no marks");
        rec.noSheet = false;
    }

    private static void changes() throws Exception {
        Ui u = ui("notes");
        draw(u, with(mock(), CH), 1000);
        ok(rec.changes().isEmpty(), "the first read of a run shows no change");
        double[] st = mock();
        st[2] = 11;       // damage up 1.20
        st[0] = 1.19;     // speed down 0.15
        draw(u, with(st, "{\"devil\":0.38,\"angel\":0.33,\"planetarium\":0.21}"), 2000);
        ok(rec.changeText().equals("+5% -0.15 +1.20"), "the chance, then the stats: " + rec.changeText());
        List<Text> c = rec.changes();
        ok(c.size() == 3 && near(c.get(0).x + rec.width(Face.NUMBER, 39, "+5%") / 2, 346) && near(c.get(0).baseline, Face.NUMBER.baseline(434 - 20 - 3, 39, 39)), "a chance's change under its percent");
        ok(c.size() == 3 && near(c.get(1).x, 541) && near(c.get(2).x, 541) && c.get(2).size == 39 && (c.get(1).color & 0xFFFFFF) != (c.get(2).color & 0xFFFFFF), "a stat's beside its marks, rise and fall in their colours");
        ok(rec.frames.size() == 12, "one player's marks stay beside the number: " + rec.frames.size());
        ok(u.wakeAt == 4000, "asks to be drawn when the fade starts: " + u.wakeAt);
        Json.J now = with(st, "{\"devil\":0.38,\"angel\":0.33,\"planetarium\":0.21}");
        draw(u, now, 4250);
        ok(rec.changes().size() == 3 && (rec.changes().get(0).color >>> 24) == 128, "half faded at 2.25 s");
        draw(u, now, 4600);
        ok(rec.changes().isEmpty(), "gone after 2.5 s");
        // too small to show
        st[1] = 3.414;
        draw(u, with(st, "{\"devil\":0.38,\"angel\":0.33,\"planetarium\":0.21}"), 5000);
        ok(rec.changes().isEmpty(), "a change too small to show is none");
        // another character, another run
        Json.J other = with(mock(), CH);
        set(other.get("players").at(0), "type", 4.0);
        draw(u, other, 6000);
        ok(rec.changes().isEmpty(), "a change of character shows no change");
        Json.J run = with(new double[]{1, 1, 1, 5, 1, 0}, CH);
        set(run.get("run"), "seed", "ZZZZ 1111");
        draw(u, run, 7000);
        ok(rec.changes().isEmpty(), "a new run shows no change");
        // tracked on the other tabs
        for (String tab : new String[]{"map", "items"}) {
            Ui v = ui(tab);
            draw(v, with(mock(), CH), 1000);
            st = mock(); st[5] = 1;
            draw(v, with(st, CH), 2000);
            v.tab = "notes";
            draw(v, with(st, CH), 2600);
            ok(rec.changeText().equals("+2.00"), "a change on the " + tab + " tab shows on Notes: " + rec.changeText());
        }
    }

    private static Json.J twinState(double[] jacob, double[] esau) throws Exception {
        Json.J s = with(jacob, CH);
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) s.get("players").raw();
        Json.J j = s.get("players").at(0);
        set(j, "type", 19.0);
        set(j, "twin", Json.parse("{\"index\":1,\"main\":true}").raw());
        Json.J e = with(esau, CH).get("players").at(0);
        set(e, "type", 20.0);
        set(e, "twin", Json.parse("{\"index\":0,\"main\":false}").raw());
        if (list.size() > 1) list.set(1, e.raw()); else list.add(e.raw());
        return s;
    }

    private static void twins() throws Exception {
        double[] j = mock(), e = {1.34, 2.5, 3, 5.75, 0.9, 0.5};
        Ui u = ui("notes");
        draw(u, twinState(j, e), 1000);
        ok(rec.markText().equals("436131" + "422223"), "each brother's marks, speed one value: " + rec.markText());
        ok(rec.places().startsWith("294,540@3/0 474,540@3/0 294,600@3/1 474,600@3/1 294,660@3/0 474,660@3/0 670,540@3/0 850,540@3/0"), "2 x 3 each at 3x: " + rec.places());
        List<String> heads = new ArrayList<>();
        for (Object[] o : rec.sprites) if (((String) o[0]).startsWith("head_") && (Float) o[2] > 400) heads.add(o[0] + "@" + Math.round((Float) o[1]) + "," + Math.round((Float) o[2]) + "x" + Math.round((Float) o[3]));
        ok(heads.toString().equals("[head_jacob@375,468x3, head_esau@751,468x3]"), "their heads over their halves: " + heads);
        float end = 476;   // hand-drawn: 4 wide strokes within 3 of the centre, end to end
        for (float[] r : rec.pencil) if (r[2] == 4 && Math.abs(r[0] - 594) <= 3 && Math.abs(r[1] - end) < 0.1f) end += r[3];
        boolean divider = Math.abs(end - 714) < 0.1f;
        ok(divider, "a divider between them");
        ok(rec.chanceText().equals("33% 33% 21%"), "the chances once");
        // Esau's tears up: the number takes his marks' place
        e[1] = 3;
        draw(u, twinState(j, e), 2000);
        List<Text> c = rec.changes();
        ok(c.size() == 1 && c.get(0).s.equals("+0.50") && near(c.get(0).x, 856), "Esau's change in his tears slot: " + (c.isEmpty() ? "none" : c.get(0).x));
        ok(rec.frames.size() == 22 && !rec.places().contains("850,540"), "his marks there are replaced: " + rec.frames.size());
        draw(u, twinState(j, e), 4600);
        ok(rec.changes().isEmpty() && rec.frames.size() == 24, "and are back after the fade");
        // speed is one value: it shows for both
        j[0] = e[0] = 1.54;
        draw(u, twinState(j, e), 6000);
        c = rec.changes();
        ok(rec.changeText().equals("+0.20 +0.20") && near(c.get(0).x, 300) && near(c.get(1).x, 676) && rec.frames.size() == 20, "a speed change shows in both brothers' slots: " + rec.changeText());
    }

    /** Nothing of the stats is drawn on the other tabs. */
    private static void elsewhere() throws Exception {
        for (String tab : new String[]{"map", "items"}) {
            draw(ui(tab), with(mock(), CH), 1000);
            boolean none = rec.frames.isEmpty();
            for (Object[] o : rec.sprites) none &= !((String) o[0]).startsWith("stat");
            for (Text t : rec.texts) none &= !t.s.endsWith("%");
            ok(none, tab + ": no stats in the left column or anywhere");
        }
    }

    private static void settings() throws Exception {
        Ui u = ui("map");
        Json.J s = state();
        set(s, "pauseMenu", Boolean.TRUE);
        draw(u, s, 1000); draw(u, s, 1300);
        ok(u.tap(Hud.COL_CX, 448), "the Gamekid opens Settings");
        draw(u, s, 1400);
        int choices = 0;
        for (Ui.Hit h : u.hits) if (h.x >= Menu.LEFT && h.x + h.w <= Menu.RIGHT && h.y >= 300 && h.y < 920) choices++;
        ok(u.tab.equals("settings") && choices == 5, "the run's Settings has five choices, none for Stats: " + choices);
        Ui v = new Ui();
        v.firstDone = true;
        v.settings = "main";
        draw(v, null, 1000);
        choices = 0;
        for (Ui.Hit h : v.hits) if (h.x < 1060) choices++;
        ok(choices == 5 && Pages.iconOf("stats") == -1, "and so has the one outside a run: " + choices);
    }
}
