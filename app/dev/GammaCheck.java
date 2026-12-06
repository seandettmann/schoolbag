package io.github.seandettmann.schoolbag.core;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Checks the game's gamma curve in the app (T26), off the device and without the art bundle: the hidden test
 * page is drawn (it needs no art; its rectangles are all this check looks at) at no gamma, at 1.0, at 1.5 and
 * at 0.5. At 1.0 the image must equal the one without gamma, pixel for pixel; at the others every swatch and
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

    /** Rectangles only: text, sprites and pictures are left out. Enough for the test card's swatches. */
    static final class Rects implements Painter {
        final Graphics2D g;
        final Deque<AffineTransform> stack = new ArrayDeque<>();
        Rects(Graphics2D g) { this.g = g; }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) {}
        @Override public void spritePart(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {}
        @Override public void tile(String region, float x, float y, float w, float h, float zoom) {}
        @Override public int[] size(String region) { return null; }
        @Override public int[] regionBounds(String region) { return null; }
        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) { return false; }
        @Override public int[] pictureBounds(String kind, int id) { return null; }
        @Override public String data(String path) { return null; }
        @Override public void rect(float x, float y, float w, float h, int argb) {
            g.setComposite(AlphaComposite.SrcOver);
            g.setColor(new Color(argb, true));
            g.fill(new java.awt.geom.Rectangle2D.Float(x, y, w, h));
        }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) {}
        @Override public float width(Face face, float size, String s) { return s.length() * size * 0.5f; }
        @Override public void save() { stack.push(g.getTransform()); }
        @Override public void restore() { if (!stack.isEmpty()) g.setTransform(stack.pop()); }
        @Override public void translate(float dx, float dy) { g.translate(dx, dy); }
        @Override public void rotate(float degrees, float cx, float cy) { g.rotate(Math.toRadians(degrees), cx, cy); }
        @Override public void clip(float x, float y, float w, float h) {}
        @Override public void brightness(float factor) {}
    }

    /** The test page over no run, as Render draws it, then through the curve as Render does (none: no gamma at all). */
    static BufferedImage page(Double gamma) {
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.settings = "testcard";
        BufferedImage img = new BufferedImage((int) Hud.W, (int) Hud.H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Hud.draw(new Rects(g), null, ui, new Words(new java.util.HashMap<>(), Json.parse("{\"collectibles\":{}}")), 1000);
        g.dispose();
        if (gamma != null) {
            Gamma curve = new Gamma();
            curve.set(gamma);
            if (curve.active()) {
                int[] px = img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
                curve.apply(px, px.length);
                img.setRGB(0, 0, img.getWidth(), img.getHeight(), px, 0, img.getWidth());
            }
        }
        return img;
    }

    /** The swatch's and ramp step's middle pixels, as TestCard lays them out. */
    static int[][] spots() {
        int n = TestCard.NAMES.length, steps = TestCard.STEPS;
        float left = 52, gap = 8, w = (Hud.W - 2 * left - gap * (n - 1)) / n;
        int[][] out = new int[n + steps][];
        for (int i = 0; i < n; i++) out[i] = new int[]{(int) (left + i * (w + gap) + w / 2), 140 + 150, TestCard.COLOURS[i]};
        float step = (Hud.W - 2 * left) / steps;
        for (int i = 0; i < steps; i++) out[n + i] = new int[]{(int) (left + i * step + step / 2), 620 + 100, TestCard.ramp(i)};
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
