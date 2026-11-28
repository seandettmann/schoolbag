package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks every one of Isaac's lines against the hand lettering, off the device:
 * that the kit has every character, and that each line fits on the welcome
 * sheet in at most two lines at its size (Pages.LINE_Z), however its letters
 * fall (many seeds each).
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.LineCheck <art bundle> [seeds]
 */
public final class LineCheck {
    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        int seeds = a.length > 1 ? Integer.parseInt(a[1]) : 50;
        Painter p = new Sizes(art);
        Hand.Kit k = Hand.kit(p);
        if (k == null) throw new IllegalStateException("no data/welcome.json in " + art);
        int[] lb = Pages.lineBox(p, k);
        lb[1] = lb[1] * Pages.Z / Pages.LINE_Z; // the line's width in its own letters' pixels
        int bad = 0, two = 0;
        for (Lines.Line l : Lines.ALL) {
            String text = l.text.replace("{KILLER}", "MONSTRO");
            int most = 0, widest = 0;
            for (int s = 0; s < seeds; s++) {
                List<Hand.Line> rows = Hand.fit(k, new java.util.Random(s), text, Hand.SMALL, Pages.SLOPE, lb[1]);
                if (rows == null) { most = -1; break; }
                most = Math.max(most, rows.size());
                for (Hand.Line r : rows) widest = Math.max(widest, r.width);
            }
            boolean ok = most > 0 && most <= 2 && widest <= lb[1];
            if (!ok) bad++;
            if (most == 2) two++;
            System.out.printf("%-4s %-10s %d line%s, widest %3d of %d  %s%n", ok ? "ok" : "BAD", l.state,
                    most, most == 1 ? " " : "s", widest, lb[1], text);
        }
        System.out.println(Lines.ALL.length + " lines, " + two + " on two lines, " + bad + " that don't fit");
        if (bad > 0) System.exit(1);
    }

    /** Just enough of a Painter for the kit: the bundle's region sizes and data files. */
    static final class Sizes implements Painter {
        final File art;
        final Map<String, int[]> regions = new HashMap<>();

        Sizes(File art) throws Exception {
            this.art = art;
            Json.J r = Json.parse(new String(Files.readAllBytes(new File(art, "regions.json").toPath()), "UTF-8"));
            for (Map.Entry<String, Object> e : r.map().entrySet()) {
                Json.J v = new Json.J(e.getValue());
                regions.put(e.getKey(), new int[]{v.at(3).integer(), v.at(4).integer()});
            }
        }

        @Override public int[] size(String region) { return regions.get(region); }
        @Override public String data(String path) {
            try { return new String(Files.readAllBytes(new File(art, path).toPath()), "UTF-8"); } catch (Exception e) { return null; }
        }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) {}
        @Override public void spritePart(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {}
        @Override public void tile(String region, float x, float y, float w, float h, float zoom) {}
        @Override public int[] regionBounds(String region) { return null; }
        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) { return false; }
        @Override public int[] pictureBounds(String kind, int id) { return null; }
        @Override public void rect(float x, float y, float w, float h, int argb) {}
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) {}
        @Override public float width(Face face, float size, String s) { return 0; }
        @Override public void save() {}
        @Override public void restore() {}
        @Override public void translate(float dx, float dy) {}
        @Override public void rotate(float degrees, float cx, float cy) {}
        @Override public void clip(float x, float y, float w, float h) {}
        @Override public void brightness(float factor) {}
    }
}
