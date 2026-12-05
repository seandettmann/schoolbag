package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks every one of Isaac's lines against the welcome sheet, off the device:
 * that each fits in at most two rows of the game's font at its size (Pages.SUB),
 * for MONSTRO and for the longest names the app can give a killer.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.LineCheck <art bundle>
 */
public final class LineCheck {
    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Painter p = new Sizes(art);
        Hand.Kit k = Hand.kit(p);
        if (k == null) throw new IllegalStateException("no data/welcome.json in " + art);
        float avail = Pages.lineBox(p, k)[1] * Pages.Z;
        String[] killers = {"MONSTRO", "CONSTANT STONE SHOOTER", "BRIMSTONE DEATH'S HEAD", "HEADLESS HORSEMAN'S HEAD"};
        int bad = 0, two = 0;
        for (Lines.Line l : Lines.ALL) {
            int most = 0;
            float widest = 0;
            for (String killer : killers) {
                if (!l.text.contains("{KILLER}") && killer != killers[0]) continue;
                String text = l.text.replace("{KILLER}", killer);
                List<String> rows = Hud.wrap(p, Face.SMALL, Pages.SUB, java.util.Arrays.asList(text.split(" ")), avail);
                most = Math.max(most, rows.size());
                for (String r : rows) widest = Math.max(widest, p.width(Face.SMALL, Pages.SUB, r));
            }
            boolean ok = most > 0 && most <= 2 && widest <= avail;
            if (!ok) bad++;
            if (most == 2) two++;
            System.out.printf("%-4s %-10s %d row%s, widest %4.0f of %.0f  %s%n", ok ? "ok" : "BAD", l.state,
                    most, most == 1 ? " " : "s", widest, avail, l.text);
        }
        System.out.println(Lines.ALL.length + " lines, " + two + " on two rows, " + bad + " that don't fit");
        if (bad > 0) System.exit(1);
    }

    /** Just enough of a Painter for the kit: the bundle's region sizes and data files. */
    static class Sizes implements Painter {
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
        private final Map<Face, java.awt.Font> fonts = new HashMap<>();

        @Override public float width(Face face, float size, String s) {
            try {
                java.awt.Font f = fonts.get(face);
                if (f == null) {
                    f = face.file == null ? new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 10)
                            : java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, new File(art, face.file));
                    fonts.put(face, f);
                }
                return (float) f.deriveFont(size).getStringBounds(s,
                        new java.awt.font.FontRenderContext(null, true, true)).getWidth();
            } catch (Exception e) { throw new RuntimeException(e); }
        }
        @Override public void save() {}
        @Override public void restore() {}
        @Override public void translate(float dx, float dy) {}
        @Override public void rotate(float degrees, float cx, float cy) {}
        @Override public void clip(float x, float y, float w, float h) {}
        @Override public void brightness(float factor) {}
    }
}
