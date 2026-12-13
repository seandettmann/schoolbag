import io.github.seandettmann.schoolbag.core.Hud;

import java.awt.image.BufferedImage;
import java.io.File;

/**
 * T80: the two template's primary spot (Hud.pairSpot, Switch.primarySpot) for the four mock-up pairs, with the real art:
 * each corner must be within 3 points of the mock-up's, and one search is timed.
 *   java -cp <classes> SpotCheck <art bundle>
 */
public final class SpotCheck {
    public static void main(String[] a) throws Exception {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        DesktopPainter p = new DesktopPainter(new File(a[0]), img.createGraphics());
        // primary, secondary, the mock-up's primary corner
        int[][] pairs = {{105, 45, 95, 55}, {441, 580, 85, 42}, {283, 145, 98, 57}, {145, 441, 132, 87}};
        String[] names = {"D6 + Yum Heart", "Mega Blast + Red Key", "D100 + Guppy's Head", "Guppy's Head + Mega Blast"};
        int bad = 0;
        long worst = 0;
        for (int i = 0; i < pairs.length; i++) {
            int[] q = pairs[i];
            long t0 = System.nanoTime();
            float[] r = Hud.pairSpot(p, q[0], q[1]);
            long us = (System.nanoTime() - t0) / 1000;
            worst = Math.max(worst, us);
            boolean ok = Math.abs(r[0] - q[2]) <= 3 && Math.abs(r[1] - q[3]) <= 3;
            if (!ok) bad++;
            System.out.println((ok ? "  ok   " : "  FAIL ") + names[i] + ": (" + (int) r[0] + ", " + (int) r[1] + ") against the mock-up's (" + q[2] + ", " + q[3] + "), " + us / 1000.0 + " ms");
            long t1 = System.nanoTime();
            Hud.pairSpot(p, q[0], q[1]);
            System.out.println("         cached: " + (System.nanoTime() - t1) / 1000.0 + " us");
        }
        System.out.println(bad == 0 ? "SpotCheck: all passed (slowest search " + worst / 1000.0 + " ms)" : "SpotCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }
}
