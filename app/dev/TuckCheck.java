package io.github.seandettmann.schoolbag.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

/**
 * T91: the second trinket's and the second pocket item's spots (the T80 rule, Trinkets.layout and Switch.tuck) for the Dec 18 mock-up pairs,
 * with the real art: the secondary's trimmed top-left minus the primary's must be within 3 points of the mock-up's. The first
 * search of each pair is timed (cold: the first call in this JVM), and the pure search (Switch.secondarySpot) again once warm.
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.TuckCheck <art bundle>
 */
public final class TuckCheck {
    static int bad = 0;

    public static void main(String[] a) throws Exception {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        Painter p = make(a[0], img);
        // trinkets: primary, secondary, the mock's offset (C, 6 clear)
        int[][] tp = {{39, 2, -9, -50}, {3, 51, -5, -41}, {51, 3, -10, -111}, {17, 33, -6, -109}};
        String[] tn = {"Cancer + Petrified Poop", "AAA Battery + Flat Penny", "Flat Penny + AAA Battery", "Black Lipstick + Umbilical Cord"};
        for (int i = 0; i < tp.length; i++) {
            Painter q = make(a[0], img);
            long t0 = System.nanoTime();
            Trinkets.Layout l = Trinkets.layout(q, Arrays.asList(tp[i][0], tp[i][1]));
            double ms = (System.nanoTime() - t0) / 1e6;
            // the mock-up's primary sits on whole points; the app's is at a fractional x (centred on the parchment), so the offset is taken from its whole-point corner
            float dx = l.secondary.x - Math.round(l.primary.x), dy = l.secondary.y - Math.round(l.primary.y);
            System.out.println("         secondary's left edge: x " + l.secondary.x + (l.secondary.x < Trinkets.MIN_LEFT ? " LEFT OF MIN_LEFT" : " (clear of it)"));
            check(tn[i], dx, dy, tp[i][2], tp[i][3], ms);
        }
        // pockets: two cards (card 26 and card 18 are the mock's cells (4, 0) and (3, 0)), the mock's offset (E, 14 clear)
        Switch.Art pa = Switch.art(p, card(26), Hud.POCKET_ZOOM), sa = Switch.art(p, card(18), Hud.POCKET2_ZOOM);
        long t0 = System.nanoTime();
        Switch.Pose pose = Hud.pocketPose(p, sa, 1, pa);
        double ms = (System.nanoTime() - t0) / 1e6;
        Switch.Tilted t = Switch.tilted(p, sa, Hud.POCKET2_TILT);
        int minU = 1 << 20, minV = 1 << 20;
        for (int v = 0; v < t.h; v++) for (int u = 0; u < t.w; u++) if (t.cols[v * t.w + u] >= 0) { minU = Math.min(minU, u); minV = Math.min(minV, v); }
        float tx = pose.cx - t.w * sa.z / 2f + minU * sa.z, ty = pose.cy - t.h * sa.z / 2f + minV * sa.z;
        float px = Hud.COL_RIGHT - pa.w, py = Hud.POCKET_TOP;
        check("two cards (26 + 18)", tx - px, ty - py, 43, 175, ms);
        // warm: the pure search again on fresh arguments, the slowest of 20
        boolean[][] pri = new boolean[pa.sh][pa.sw], sec = new boolean[t.h][t.w];
        for (int y = 0; y < pa.sh; y++) for (int x = 0; x < pa.sw; x++) pri[y][x] = p.regionOpaque(pa.region, pa.sx + x, pa.sy + y);
        for (int y = 0; y < t.h; y++) for (int x = 0; x < t.w; x++) sec[y][x] = t.cols[y * t.w + x] >= 0;
        long worst = 0;
        for (int i = 0; i < 60; i++) {
            long s = System.nanoTime();
            Switch.secondarySpot(pri, 9, px, py, sec, 4, px - 20, py + 150, 14);
            if (i >= 40) worst = Math.max(worst, System.nanoTime() - s);
        }
        System.out.println("  warm pocket search (slowest of rounds 40 to 59): " + worst / 1e6 + " ms");
        if (worst > 25000000L) { System.out.println("  FAIL warm search over 25 ms"); bad++; }   // a guard against a slow search, not a benchmark: 10 ms flaked on a busy machine (11.2 ms)
        System.out.println(bad == 0 ? "TuckCheck: all passed" : "TuckCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    /** The desktop painter (a class of app/dev in the default package, so by reflection). */
    static Painter make(String art, BufferedImage img) throws Exception {
        return (Painter) Class.forName("DesktopPainter").getConstructor(File.class, java.awt.Graphics2D.class).newInstance(new File(art), img.createGraphics());
    }

    static Json.J card(int id) {
        return Json.parse("{\"kind\":\"card\",\"id\":" + id + "}");
    }

    static void check(String name, float dx, float dy, int mx, int my, double ms) {
        boolean ok = Math.abs(dx - mx) <= 3 && Math.abs(dy - my) <= 3;
        if (!ok) bad++;
        System.out.println((ok ? "  ok   " : "  FAIL ") + name + ": (" + Math.round(dx) + ", " + Math.round(dy) + ") against the mock-up's (" + mx + ", " + my + "), cold " + ms + " ms");
    }
}
