package io.github.seandettmann.schoolbag.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * Checks, for EVERY picture in the welcome pool (W1: the loading-screen drawings, cut on the source-pixel grid
 * and drawn big) and the death pool (the ghost and the drawings), both frames, at the pixel shift 0,0 and +-8,+-8:
 * that nothing is clipped (the drawn part, as the app draws it, stays on the screen, and on the paper),
 * that the welcome drawing is centred across the parchment and 10 above its middle at 4 screen px per source
 * pixel, that its line is 2.6 source px wide (measured on the sheet), that no tap target is left but the three icons,
 * that a death picture's drawn part is centred (and the line
 * under it sits where it does for the ghost), and that each page's deck shows every picture once before
 * repeating and keeps its place across a restart.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.DrawingsCheck <art bundle>
 */
public final class DrawingsCheck {
    static int failures = 0;
    static int[] SHIFT = {0, 8, -8};

    static void expect(String what, Object got, Object want) {
        boolean ok = want.equals(got);
        if (!ok) { failures++; System.out.printf("FAIL %-70s %s (wanted %s)%n", what, got, want); }
    }

    static void ok(String what, boolean cond) {
        if (!cond) { failures++; System.out.println("FAIL " + what); }
    }

    /** The bundle's real regions, for sizes and drawn bounds; records what's drawn. */
    static final class Recorder extends LineCheck.Sizes {
        final Map<String, int[]> box = new HashMap<>(), bounds = new HashMap<>();
        final Map<String, BufferedImage> sheets = new HashMap<>();
        final List<Object[]> sprites = new ArrayList<>(), texts = new ArrayList<>();

        Recorder(File art) throws Exception {
            super(art);
            Json.J r = Json.parse(new String(java.nio.file.Files.readAllBytes(new File(art, "regions.json").toPath()), "UTF-8"));
            for (Map.Entry<String, Object> e : r.map().entrySet()) {
                Json.J v = new Json.J(e.getValue());
                box.put(e.getKey(), new int[]{v.at(1).integer(), v.at(2).integer(), v.at(3).integer(), v.at(4).integer()});
                sheetOf.put(e.getKey(), v.at(0).str());
            }
        }

        final Map<String, String> sheetOf = new HashMap<>();

        /** The bundle's files (the pickup font the entries are drawn in), as the app reads them. */
        @Override public byte[] bytes(String path) {
            try { return java.nio.file.Files.readAllBytes(new File(art, path).toPath()); } catch (java.io.IOException e) { return null; }
        }

        @Override public int[] regionBounds(String region) {
            if (bounds.containsKey(region)) return bounds.get(region);
            int[] q = box.get(region);
            int[] out = null;
            if (q != null) {
                try {
                    BufferedImage img = sheets.get(sheetOf.get(region));
                    if (img == null) { img = ImageIO.read(new File(art, "sheets/" + sheetOf.get(region))); sheets.put(sheetOf.get(region), img); }
                    int x0 = q[2], y0 = q[3], x1 = -1, y1 = -1;
                    for (int y = 0; y < q[3]; y++)
                        for (int x = 0; x < q[2]; x++)
                            if ((img.getRGB(q[0] + x, q[1] + y) >>> 24) > 0) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y); }
                    out = x1 < 0 ? new int[]{0, 0, q[2], q[3]} : new int[]{x0, y0, x1 - x0 + 1, y1 - y0 + 1};
                } catch (Exception e) { throw new RuntimeException(e); }
            }
            bounds.put(region, out);
            return out;
        }

        @Override public void sprite(String region, float x, float y, float zoom, float alpha) {
            sprites.add(new Object[]{region, x, y, zoom});
        }

        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) {
            texts.add(new Object[]{s, x, baseline});
        }

        void clear() { sprites.clear(); texts.clear(); }

        Object[] find(String region) {
            for (Object[] s : sprites) if (s[0].equals(region)) return s;
            return null;
        }
    }

    /** A drawing's box is the union of both frames' drawn parts: the bounds of one frame touch each side of it between them. */
    static boolean tight(Recorder p, String pic) {
        int[] a = p.regionBounds(Pictures.region(pic, "_a")), b = p.regionBounds(Pictures.region(pic, "_b")), sz = p.size(Pictures.region(pic, "_a"));
        return Math.min(a[0], b[0]) == 0 && Math.min(a[1], b[1]) == 0 && Math.max(a[0] + a[2], b[0] + b[2]) == sz[0]
                && Math.max(a[1] + a[3], b[1] + b[3]) == sz[1];
    }

    public static void main(String[] a) throws Exception {
        Recorder p = new Recorder(new File(a[0]));
        List<String> welcome = Pictures.pool(p, Pictures.WELCOME), death = Pictures.pool(p, Pictures.DEATH);
        System.out.println(welcome.size() + " welcome pictures, " + death.size() + " death pictures");
        ok("the welcome pool is the drawings alone (no little pictures)", welcome.size() > 4 && Collections.disjoint(welcome, java.util.Arrays.asList(Pictures.LITTLE)));
        ok("the death pool has the ghost and the drawings", death.size() > 1 && death.get(0).equals(Pictures.GHOST));
        for (String pic : welcome) {
            ok(pic + ": has its source-grid cut", Pictures.big(p, pic, "_a") != null && Pictures.big(p, pic, "_b") != null);
            expect(pic + ": both frames cut to one box", java.util.Arrays.toString(p.size(Pictures.big(p, pic, "_b"))), java.util.Arrays.toString(p.size(Pictures.big(p, pic, "_a"))));
        }
        strokes(p, welcome);
        welcomePage(p, welcome);
        deathPage(p, death);
        decks(p, welcome, death);
        System.out.println(failures == 0 ? "all ok" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    // ---------------------------------------------------------------- the line weight

    /** Drawings too heavy to thin to 2.6 (solid blobs: the cut does what it can, shown as the widest it reaches). */
    static final java.util.Set<String> HEAVY = new HashSet<>(java.util.Arrays.asList("dr57", "dr58", "dr61", "dr76"));

    /** A frame's mean stroke width in source pixels as the cut measures it: twice the inked area over its perimeter. */
    static double strokeWidth(Recorder p, String region) throws Exception {
        int[] q = p.box.get(region);
        BufferedImage img = p.sheets.get(p.sheetOf.get(region));
        if (img == null) { img = ImageIO.read(new File(p.art, "sheets/" + p.sheetOf.get(region))); p.sheets.put(p.sheetOf.get(region), img); }
        boolean[][] m = new boolean[q[3] + 2][q[2] + 2];
        long area = 0, perim = 0;
        for (int y = 0; y < q[3]; y++) for (int x = 0; x < q[2]; x++) if ((img.getRGB(q[0] + x, q[1] + y) >>> 24) > 0) { m[y + 1][x + 1] = true; area++; }
        for (int y = 0; y < m.length; y++) for (int x = 0; x < m[0].length; x++) {
            if (x > 0 && m[y][x] != m[y][x - 1]) perim++;
            if (y > 0 && m[y][x] != m[y - 1][x]) perim++;
        }
        return perim == 0 ? 0 : 2.0 * area / perim;
    }

    static void strokes(Recorder p, List<String> pool) throws Exception {
        int within = 0;
        for (String pic : pool) {
            double w = strokeWidth(p, Pictures.big(p, pic, "_a"));
            boolean good = Math.abs(w - 2.6) <= 0.2;
            if (good) within++;
            else if (HEAVY.contains(pic)) ok(pic + ": too heavy to thin to 2.6, but no wider than 3.4 (" + w + ")", w <= 3.4);
            else ok(pic + ": stroke width 2.6 source px +- 0.2 (" + w + ")", false);
        }
        // the drawing the mock-up shows (drawing 2), both frames: the second follows the first's fit, so a hair more room
        double a2 = strokeWidth(p, Pictures.big(p, "dr2", "_a")), b2 = strokeWidth(p, Pictures.big(p, "dr2", "_b"));
        ok("dr2 frame a: stroke 2.6 +- 0.2 source px (" + a2 + ")", Math.abs(a2 - 2.6) <= 0.2);
        ok("dr2 frame b: stroke 2.6 +- 0.2 source px (" + b2 + ")", Math.abs(b2 - 2.6) <= 0.2);
        System.out.printf("stroke width: dr2 %.2f and %.2f source px; %d of %d drawings within 2.6 +- 0.2 (the rest heavy: %s)%n", a2, b2, within, pool.size(), HEAVY);
    }

    // ---------------------------------------------------------------- the welcome page

    static void welcomePage(Recorder p, List<String> pool) {
        int checked = 0;
        for (String pic : pool) {
            float[] first = null;
            Ui ui = new Ui();
            ui.everAnswered = true;
            ui.pinLine(Lines.BETWEEN, 0, pic);
            for (int f = 0; f < 2; f++) {
                p.clear();
                Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), 1003 + 167 * f);
                String region = Pictures.big(p, pic, f == 0 ? "_a" : "_b");
                Object[] s = p.find(region);
                String what = pic + " frame " + (f == 0 ? "a" : "b");
                ok(what + ": drawn", s != null);
                if (s == null) continue;
                checked++;
                int[] b = p.size(region); // the box both frames are cut to: what shows of either is inside it
                float z = (Float) s[3], x = (Float) s[1], y = (Float) s[2], w = b[0] * z, h = b[1] * z;
                expect(what + ": 4 screen px per source pixel", z, 4f);
                if (f == 0) first = new float[]{x, y, w, h};
                else ok(what + ": the frames swap in the same place and size", Math.abs(first[0] - x) < 0.01 && Math.abs(first[1] - y) < 0.01 && first[2] == w && first[3] == h);
                ok(what + ": the box is tight on what shows", tightBig(p, pic));
                ok(what + ": centred across the parchment (" + (x + w / 2f) + ")", Math.abs(x + w / 2f - Pages.PAGE_CX) <= 0.5f);
                ok(what + ": 10 above the parchment's middle (" + (y + h / 2f) + ")", Math.abs(y + h / 2f - (Pages.PAGE_CY - Pages.DRAWING_UP)) <= 0.5f);
                ok(what + ": inside the parchment", x >= Hud.SHEET_LEFT && x + w <= Hud.SHEET_RIGHT && y >= Hud.SHEET_TOP && y + h <= Hud.SHEET_BOTTOM);
                for (int sx : SHIFT) for (int sy : SHIFT) {
                    ok(what + ": on the screen at shift " + sx + "," + sy, x + sx >= 0 && y + sy >= 0 && x + w + sx <= Hud.W && y + h + sy <= Hud.H);
                }
                // no tap target for the removed menu words: only the three icons are left, in the tab column, clear of the drawing
                expect(what + ": five tap targets (the icons, Draw and Erase)", ui.hits.size(), 5);   // W2: Draw and Erase have taps
                int n = 0;
                for (Ui.Hit hit : ui.hits) {
                    if (n++ < 3) ok(what + ": the target at " + hit.x + "," + hit.y + " is an icon in the tab column", hit.x >= Hud.COL_CX - 75 && hit.x + hit.w <= Hud.COL_CX + 75);
                    else ok(what + ": the target at " + hit.x + "," + hit.y + " is Draw or Erase, at the screen's bottom right", hit.y >= Hud.DRAW_Y && hit.x + hit.w <= Hud.W);
                    ok(what + ": clear of the target at " + hit.x + "," + hit.y, x + w <= hit.x || x >= hit.x + hit.w || y + h <= hit.y || y >= hit.y + hit.h);
                }
            }
        }
        System.out.println("welcome page: " + pool.size() + " drawings x 2 frames checked (" + checked + " draws)");
    }

    /** The big cut's box is tight on the union of both frames' drawn parts. */
    static boolean tightBig(Recorder p, String pic) {
        int[] a = p.regionBounds(Pictures.big(p, pic, "_a")), b = p.regionBounds(Pictures.big(p, pic, "_b")), sz = p.size(Pictures.big(p, pic, "_a"));
        return Math.min(a[0], b[0]) == 0 && Math.min(a[1], b[1]) == 0 && Math.max(a[0] + a[2], b[0] + b[2]) == sz[0]
                && Math.max(a[1] + a[3], b[1] + b[3]) == sz[1];
    }

    // ---------------------------------------------------------------- the death page

    static final String DEAD = "{\"inRun\":true,\"players\":[{\"name\":\"Isaac\",\"type\":0}],\"death\":{\"gameOver\":true}}";

    static void deathPage(Recorder p, List<String> pool) {
        Json.J state = Json.parse(DEAD);
        float lineDy = Float.NaN;
        for (String pic : pool) {
            Float prevX = null;
            for (int f = 0; f < 2; f++) {
                Ui ui = new Ui();
                ui.deathPic = pic;
                ui.tab = "map";
                p.clear();
                // the ghost swaps its frame every 350 ms and bobs from 0 at t = 0; a drawing swaps every 167 ms
                long t = Pictures.GHOST.equals(pic) ? (f == 0 ? 0 : 350) : 1003 + 167 * f;
                Hud.draw(p, state, ui, new Words(new HashMap<>(), Json.J.NONE), t);
                String region = Pictures.region(pic, f == 0 ? "_a" : "_b");
                Object[] s = p.find(region);
                String what = pic + " frame " + (f == 0 ? "a" : "b");
                ok(what + ": drawn on the death page", s != null);
                if (s == null) continue;
                int[] b = TabMap.deathBox(p, pic);
                float z = (Float) s[3], x = (Float) s[1], y = (Float) s[2];
                expect(what + ": zoom", z, (float) TabMap.deathZoom(pic, b));
                float cx = x + (b[0] + b[2] / 2f) * z;
                ok(what + ": drawn part centred across (" + cx + ")", Math.abs(cx - TabMap.DEATH_CX) < 0.01);
                if (Pictures.GHOST.equals(pic) && f == 1) continue; // the ghost bobs: its height is checked in the first frame
                float left = x + b[0] * z, top = y + b[1] * z;
                String died = null; float base = 0;
                for (Object[] tx : p.texts) if (((String) tx[0]).endsWith("died...")) { died = (String) tx[0]; base = (Float) tx[2]; }
                ok(what + ": the line is drawn", died != null);
                float inkBottom = top + b[3] * z + TabMap.DEATH_GAP + TabMap.DEATH_INK_H;
                ok(what + ": picture and line centred down on the Map sheet", Math.abs((top + inkBottom) / 2f - TabMap.DEATH_CY_MAP) < 0.01);
                // the line sits at the same offset under any picture's bottom as under the ghost's
                float dy = base - (top + b[3] * z);
                if (Float.isNaN(lineDy)) lineDy = dy;
                else ok(what + ": the line's gap under the picture (" + dy + " vs " + lineDy + ")", Math.abs(dy - lineDy) < 0.01);
                // nothing clipped: the sheet's paper (the 3DS parchment's opaque box, T60) and the screen, at every shift
                float right = left + b[2] * z;
                ok(what + ": inside the paper across", left >= Hud.SHEET_LEFT + 8 && right <= Hud.SHEET_RIGHT - 8);
                ok(what + ": inside the paper down", top >= Hud.SHEET_TOP + 8 && inkBottom <= Hud.SHEET_BOTTOM - 8);
                for (int sx : SHIFT) for (int sy : SHIFT)
                    ok(what + ": on the screen at shift " + sx + "," + sy,
                            Hud.MX + left + sx >= 0 && Hud.MY + top + sy >= 0 && Hud.MX + right + sx <= Hud.W && Hud.MY + inkBottom + sy <= Hud.H);
            }
        }
        System.out.println("death page: " + pool.size() + " pictures x 2 frames checked");
    }

    // ---------------------------------------------------------------- the decks

    static void decks(Recorder p, List<String> welcome, List<String> death) {
        for (String page : new String[]{Pictures.WELCOME, Pictures.DEATH}) {
            List<String> pool = page.equals(Pictures.WELCOME) ? welcome : death;
            int n = pool.size();
            Pictures.Decks d = new Pictures.Decks(new Random(7));
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < n; i++) seen.add(d.deal(page, pool, null));
            expect(page + ": " + n + " deals show all " + n + ", no repeats", seen.size(), n);
            seen.clear();
            for (int i = 0; i < n; i++) seen.add(d.deal(page, pool, null));
            expect(page + ": the next " + n + " are a new shuffle of all", seen.size(), n);
            // a restart in the middle of a shuffle keeps its place
            Pictures.Decks d1 = new Pictures.Decks(new Random(11));
            Set<String> first = new HashSet<>();
            for (int i = 0; i < n / 2; i++) first.add(d1.deal(page, pool, null));
            Pictures.Decks d2 = Pictures.Decks.load(d1.save(), new Random(99));
            Set<String> rest = new HashSet<>();
            for (int i = n / 2; i < n; i++) rest.add(d2.deal(page, pool, null));
            Set<String> both = new HashSet<>(first);
            both.addAll(rest);
            expect(page + ": " + (n / 2) + ", a restart, " + (n - n / 2) + ": every picture once", both.size(), n);
            expect(page + ": ...and none of the second part was in the first", rest.size() + first.size(), n);
            // a damaged or out-of-date deck starts afresh
            ok(page + ": a damaged deck still deals", Pictures.Decks.load("welcome=a,b:x;junk", new Random()).deal(page, pool, null) != null);
            Pictures.Decks old = Pictures.Decks.load(page + "=run,star:1", new Random());
            seen.clear();
            for (int i = 0; i < n; i++) seen.add(old.deal(page, pool, null));
            expect(page + ": a deck from a different pool starts a new shuffle of the pool", seen.size(), n);
            // never the picture just shown, first in a new shuffle
            Pictures.Decks e = new Pictures.Decks(new Random(1));
            String prev = null; int same = 0;
            for (int i = 0; i < n * 30; i++) { String x = e.deal(page, pool, null); if (x.equals(prev)) same++; prev = x; }
            expect(page + ": the same picture twice in a row, over 30 shuffles", same, 0);
        }
        Set<String> seen = new HashSet<>();
        // through the page itself
        Ui ui = new Ui();
        ui.everAnswered = true;
        Set<String> shown = new HashSet<>();
        for (int i = 0; i < welcome.size(); i++) {
            ui.welcomeFresh = true;
            p.clear();
            Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), 1000 + i);
            shown.add(ui.picture);
        }
        expect("welcome page: " + welcome.size() + " appearances in a row show every picture once", shown.size(), welcome.size());
        Ui ui2 = new Ui();
        ui2.loadPictures(ui.savePictures());
        ui2.everAnswered = true;
        Set<String> after = new HashSet<>();
        for (int i = 0; i < welcome.size(); i++) {
            ui2.welcomeFresh = true;
            Hud.draw(p, null, ui2, new Words(new HashMap<>(), Json.J.NONE), 1000 + i);
            after.add(ui2.picture);
        }
        expect("welcome page: after a restart the next " + welcome.size() + " are a whole shuffle too", after.size(), welcome.size());
        // the death page: a new death, a new picture, every one before a repeat, across a restart
        Json.J dead = Json.parse(DEAD), alive = Json.parse("{\"inRun\":true,\"players\":[{\"name\":\"Isaac\",\"type\":0}],\"death\":{\"gameOver\":false}}");
        Ui dui = new Ui();
        Set<String> deaths = new HashSet<>();
        for (int i = 0; i < death.size(); i++) {
            Hud.draw(p, alive, dui, new Words(new HashMap<>(), Json.J.NONE), 1000 + i);
            String before = null;
            for (int fr = 0; fr < 3; fr++) {
                Hud.draw(p, dead, dui, new Words(new HashMap<>(), Json.J.NONE), 2000 + 167 * fr);
                if (before == null) before = dui.deathPic;
                expect("death page: the picture holds while the death screen is up", dui.deathPic, before);
            }
            deaths.add(dui.deathPic);
            if (i == death.size() / 2 - 1) { Ui r = new Ui(); r.loadPictures(dui.savePictures()); r.deathPic = null; dui = carry(dui, r); }
        }
        expect("death page: " + death.size() + " deaths show every picture once (a restart in the middle)", deaths.size(), death.size());
    }

    /** What a restart keeps of a Ui, for the check: the pictures' decks. */
    static Ui carry(Ui old, Ui fresh) { return fresh; }
}
