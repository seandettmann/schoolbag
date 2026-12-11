package io.github.seandettmann.schoolbag.core;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Checks the game's gamma curve in the app (T26), off the device and without the art bundle: a flat picture of
 * swatches in the app's colours and a 16-step grey ramp is drawn here and put through the curve at no gamma, at
 * 1.0, at 1.5 and at 0.5. At 1.0 the image must equal the one without gamma, pixel for pixel; at the others every swatch and
 * every ramp step must equal round(255 * (v / 255) ^ (1 / g)), within 1, on each channel.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.GammaCheck
 */
public final class GammaCheck {
    static int bad;

    static void ok(boolean good, String what) {
        if (!good) bad++;
        System.out.println((good ? "ok   " : "FAIL ") + what);
    }

    static final int[] COLOURS = {0xFFCCBEBB, 0xFFC7B29A, 0xFF998675, 0xFFB09C87, 0xFFD7C8B1, 0xFF372B2D, 0xFF726C69, 0xFF000000, 0xFFFFFFFF};
    static final int STEPS = 16;
    static final int W = 1000, H = 400, LEFT = 40, GAP = 8;

    /** Ramp step i (0 to 15): round(255 * i / 15) on each of red, green and blue. */
    static int ramp(int i) {
        int v = Math.round(255f * i / (STEPS - 1));
        return 0xFF000000 | v << 16 | v << 8 | v;
    }

    /** Flat swatches over a ramp on a dark ground, then through the curve (none: no gamma at all). */
    static BufferedImage page(Double gamma) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.setColor(new Color(0xFF2A2020, true));
        g.fillRect(0, 0, W, H);
        int n = COLOURS.length;
        float w = (W - 2 * LEFT - GAP * (n - 1)) / (float) n;
        for (int i = 0; i < n; i++) {
            g.setColor(new Color(COLOURS[i], true));
            g.fill(new java.awt.geom.Rectangle2D.Float(LEFT + i * (w + GAP), 100, w, 100));
        }
        float step = (W - 2 * LEFT) / (float) STEPS;
        for (int i = 0; i < STEPS; i++) {
            g.setColor(new Color(ramp(i), true));
            g.fill(new java.awt.geom.Rectangle2D.Float(LEFT + i * step, 250, step, 100));
        }
        g.dispose();
        if (gamma != null) {
            Gamma curve = new Gamma();
            curve.set(gamma);
            if (curve.active()) {
                int[] px = img.getRGB(0, 0, W, H, null, 0, W);
                curve.apply(px, px.length);
                img.setRGB(0, 0, W, H, px, 0, W);
            }
        }
        return img;
    }

    /** The swatch's and ramp step's middle pixels, as page() lays them out. */
    static int[][] spots() {
        int n = COLOURS.length;
        float w = (W - 2 * LEFT - GAP * (n - 1)) / (float) n;
        int[][] out = new int[n + STEPS][];
        for (int i = 0; i < n; i++) out[i] = new int[]{(int) (LEFT + i * (w + GAP) + w / 2), 150, COLOURS[i]};
        float step = (W - 2 * LEFT) / (float) STEPS;
        for (int i = 0; i < STEPS; i++) out[n + i] = new int[]{(int) (LEFT + i * step + step / 2), 300, ramp(i)};
        return out;
    }

    static boolean same(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return false;
        for (int y = 0; y < a.getHeight(); y++)
            for (int x = 0; x < a.getWidth(); x++)
                if (a.getRGB(x, y) != b.getRGB(x, y)) return false;
        return true;
    }

    static void curve(BufferedImage img, double g) {
        int worst = 0, wrong = 0;
        int[][] spots = spots();
        for (int[] s : spots) {
            int px = img.getRGB(s[0], s[1]);
            for (int sh = 16; sh >= 0; sh -= 8) {
                int d = Math.abs((px >> sh & 255) - Gamma.curve(s[2] >> sh & 255, g));
                worst = Math.max(worst, d);
                if (d > 1) wrong++;
            }
        }
        ok(wrong == 0, String.format("gamma %.1f: %d swatches and ramp steps within 1 of round(255 * (v / 255) ^ (1 / g)) (worst %d)", g, spots.length, worst));
    }

    public static void main(String[] a) {
        BufferedImage none = page(null);
        // the spots really are the swatches (and the check is not reading the page's background by mistake)
        boolean raw = true;
        for (int[] s : spots()) raw &= (none.getRGB(s[0], s[1]) & 0xFFFFFF) == (s[2] & 0xFFFFFF);
        ok(raw, "without gamma, every sampled pixel is the swatch's own colour");
        ok(same(none, page(1.0)), "gamma 1.0 is identical to no gamma, pixel for pixel");
        ok(same(none, page(1.003)), "gamma 1.003 (under 0.005 from 1.0) changes nothing");
        ok(!same(none, page(1.5)), "gamma 1.5 changes the picture");
        curve(page(1.5), 1.5);
        curve(page(0.5), 0.5);
        ok(Gamma.curve(0, 1.5) == 0 && Gamma.curve(255, 0.5) == 255 && Gamma.curve(255, 1.5) == 255, "black and white stay put");
        Gamma gm = new Gamma();
        ok(!gm.set(1.0) && !gm.active(), "a fresh curve at 1.0 is off");
        ok(gm.set(1.5) && gm.active() && !gm.set(1.503) && gm.set(1.0) && !gm.active(), "the table is rebuilt only when the value moves 0.005 or more");
        ok(!gm.set(Double.NaN) && !gm.set(0) && !gm.active(), "a missing or junk value means no curve");
        System.out.println(bad == 0 ? "ALL PASSED" : bad + " FAILED");
        System.exit(bad == 0 ? 0 : 1);
    }
}
