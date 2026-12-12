package io.github.seandettmann.schoolbag.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * Checks, for EVERY picture in the welcome pool (the four little ones and the loading-screen drawings)
 * and the death pool (the ghost and the drawings), both frames, at the pixel shift 0,0 and +-8,+-8:
 * that nothing is clipped (the drawn part, as the app draws it, stays on the screen, and on the paper),
 * that no welcome picture sits on an entry, that a death picture's drawn part is centred (and the line
 * under it sits where it does for the ghost), and that each page's deck shows every picture once before
 * repeating, ties a line to its picture, and keeps its place across a restart.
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
        ok("the welcome pool has the four little pictures and the drawings", welcome.size() > 4 && welcome.containsAll(java.util.Arrays.asList(Pictures.LITTLE)));
        ok("the death pool has the ghost and the drawings", death.size() > 1 && death.get(0).equals(Pictures.GHOST));
        for (String pic : welcome) {
            expect(pic + ": both frames cut to one box", java.util.Arrays.toString(p.size(Pictures.region(pic, "_b"))), java.util.Arrays.toString(p.size(Pictures.region(pic, "_a"))));
        }
        welcomePage(p, welcome);
        deathPage(p, death);
        decks(p, welcome, death);
        System.out.println(failures == 0 ? "all ok" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    // ---------------------------------------------------------------- the welcome page

    static void welcomePage(Recorder p, List<String> pool) {
        int lines = Ui.lineCount(Lines.BETWEEN), short_ = 0, long_ = 0;
        for (int i = 0; i < lines; i++) {
            if (Ui.lineText(Lines.BETWEEN, i).length() < Ui.lineText(Lines.BETWEEN, short_).length()) short_ = i;
            if (Ui.lineText(Lines.BETWEEN, i).length() > Ui.lineText(Lines.BETWEEN, long_).length()) long_ = i;
        }
        Hand.Kit k = Hand.kit(p);
        int zoomed = 0;
        List<String> smaller = new ArrayList<>();
        for (int line : new int[]{short_, long_}) {          // a line on one row, and one on two
            for (String pic : pool) {
                float[] first = null;
                Ui ui = new Ui(); // one page, drawn at both frames (its line's rows are laid out once, as on the device)
                ui.everAnswered = true;
                ui.pinLine(Lines.BETWEEN, line, pic);
                for (int f = 0; f < 2; f++) {
                    p.clear();
                    Hud.draw(p, null, ui, new Words(new HashMap<>(), Json.J.NONE), 1003 + 167 * f);
                    String region = Pictures.region(pic, f == 0 ? "_a" : "_b");
                    Object[] s = p.find(region);
                    String what = pic + " frame " + (f == 0 ? "a" : "b") + " line " + line;
                    ok(what + ": drawn", s != null);
                    if (s == null) continue;
                    int[] b = p.size(region); // the box both frames are cut to: what shows of either is inside it
                    float z = (Float) s[3], x = (Float) s[1], y = (Float) s[2], w = b[0] * z, h = b[1] * z;
                    if (f == 0) first = new float[]{x, y, w, h, z};
                    else ok(what + ": the frames swap in the same place and size", Math.abs(first[0] - x) < 0.01 && Math.abs(first[1] - y) < 0.01 && first[2] == w && first[3] == h);
                    if (Pictures.drawing(pic) && f == 0) { if (z == Pages.DRAWING_ZOOM) zoomed++; else smaller.add(pic + " (line " + line + ")"); }
                    // the paper: inside its right edge and above its bottom, and the screen, at every shift
                    float paperRight = Pages.sx(k, k.rightAt((int) Math.floor(y / Pages.Z) + k.margin - k.sheetY, (int) Math.ceil((y + h) / Pages.Z) + k.margin - k.sheetY));
                    ok(what + ": the box is tight on what shows", Pictures.drawing(pic) ? tight(p, pic) : true);
                    ok(what + ": inside the paper's right edge", x + w <= paperRight);
                    ok(what + ": above the floor", y + h <= Pages.sy(k, Pages.PICTURE_FLOOR) + 1);
                    for (int sx : SHIFT) for (int sy : SHIFT) {
                        ok(what + ": on the screen at shift " + sx + "," + sy,
                                x + sx >= 0 && y + sy >= 0 && x + w + sx <= Hud.W && y + h + sy <= Hud.H);
                    }
                    // not on an entry's lettering (its tap area runs 12 sheet pixels left of the word and 24 right of it)
                    for (Ui.Hit hit : ui.hits) {
                        float inkL = hit.x + 12 * Pages.Z, inkR = hit.x + hit.w - 24 * Pages.Z;
                        ok(what + ": clear of the entry at " + hit.x + "," + hit.y,
                                x + w <= inkL || x >= inkR || y + h <= hit.y || y >= hit.y + hit.h);
                    }
                    // the line's rows are above it
                }
            }
        }
        System.out.println("welcome page: " + pool.size() + " pictures x 2 frames x 2 lines checked, " + zoomed + " drawings at the full zoom; smaller: " + smaller);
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
        // the sketches keep clear of the picture and its line, whatever its size
        Hud h = new Hud(p, new Ui(), new Words(new HashMap<>(), Json.J.NONE), 0);
        for (String pic : pool) {
            h.ui().deathPic = pic;
            int[] b = TabMap.deathBox(p, pic);
            float z = TabMap.deathZoom(pic, b);
            float left = TabMap.DEATH_CX - b[2] * z / 2f, right = left + b[2] * z;
            ok(pic + ": a sketch under it is left out", TabMap.underGhost(h, left, TabMap.DEATH_CY - 20, right - left, 40));
            ok(pic + ": one well clear of it stays", !TabMap.underGhost(h, 0, 0, 40, 40));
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
        // a line tied to a picture shows it, and it counts as dealt
        Pictures.Decks d = new Pictures.Decks(new Random(5));
        Set<String> seen = new HashSet<>();
        seen.add(d.deal(Pictures.WELCOME, welcome, "star"));
        expect("tied: asked for star, got it", seen.iterator().next(), "star");
        for (int i = 1; i < welcome.size(); i++) seen.add(d.deal(Pictures.WELCOME, welcome, null));
        expect("tied: with the star counted, the shuffle still shows each once", seen.size(), welcome.size());
        expect("tied: asking again for a picture already dealt doesn't move the deck", d.deal(Pictures.WELCOME, welcome, "star"), "star");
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
        // the four lines tied to their picture
        Map<String, String> tied = new HashMap<>();
        for (Lines.Line l : Lines.ALL) if (l.picture != null) tied.put(l.text, l.picture);
        expect("four lines are tied to a picture", tied.size(), 4);
        Set<String> tiedSeen = new HashSet<>(), otherPics = new HashSet<>();
        Ui u3 = new Ui();
        u3.firstDone = true; // the starting-up lines hold the four tied ones
        for (int i = 0; i < 400 && tiedSeen.size() < 4; i++) {
            u3.welcomeFresh = true;
            Hud.draw(p, null, u3, new Words(new HashMap<>(), Json.J.NONE), 1000 + i);
            String text = u3.welcomeLine.text;
            if (tied.containsKey(text)) { tiedSeen.add(text); expect("tied line \"" + text + "\" shows its picture", u3.picture, tied.get(text)); }
            else otherPics.add(u3.picture);
        }
        expect("all four tied lines came up", tiedSeen.size(), 4);
        ok("any other line shows pictures from the whole deck (drawings too)", otherPics.stream().anyMatch(Pictures::drawing));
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
