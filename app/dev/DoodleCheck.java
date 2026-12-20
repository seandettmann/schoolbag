package io.github.seandettmann.schoolbag.core;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;

/**
 * T120: for every welcome and both drawing, both frames, at the pixel shift 0,0 and +-8,+-8, on a real render of the
 * waiting page: no parchment-doodle colour lies inside the drawing's patch (the S2 silhouette grown 3 source px), every
 * pixel outside the patch is what the render without the patch draws, the patch holds every ink pixel of both frames and
 * reaches 3 source px past it, and the patch is not a rectangle.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.DoodleCheck <art bundle>
 */
public final class DoodleCheck {
    static int failures = 0, checks = 0;
    static final int DOODLE_1 = 0xFFB09C87, DOODLE_2 = 0xFF998675;   // (176,156,135) and (153,134,117)

    static void ok(String what, boolean cond) {
        checks++;
        if (!cond) { failures++; System.out.println("FAIL " + what); }
    }

    /** The painter, with the patch's sprites dropped when asked. */
    static Painter wrap(Painter real, boolean patch) {
        return (Painter) Proxy.newProxyInstance(Painter.class.getClassLoader(), new Class<?>[]{Painter.class}, (proxy, m, args) -> {
            if (!patch && m.getName().equals("sprite") && args[0] instanceof String && ((String) args[0]).startsWith("drp")) return null;
            try { return m.invoke(real, args); } catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause(); }
        });
    }

    /** The dev painter (in the default package, so by name). */
    static Painter desktop(File art, Graphics2D g) throws Exception {
        return (Painter) Class.forName("DesktopPainter").getConstructor(File.class, Graphics2D.class).newInstance(art, g);
    }

    static BufferedImage render(File art, String pic, long now, int sx, int sy, boolean patch) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.translate(sx, sy);
        Painter p = desktop(art, g);
        Ui ui = new Ui();
        ui.everAnswered = true;
        ui.pinLine(Lines.BETWEEN, 0, pic);
        Hud.draw(wrap(p, patch), null, ui, new Words(new HashMap<>(), Json.J.NONE), now);
        g.dispose();
        return img;
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Painter p = desktop(art, new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB).createGraphics());
        List<String> pool = Pictures.pool(p, Pictures.WELCOME);
        int overlapping = 0, patchedDoodles = 0;
        for (String pic : pool) {
            String region = Pictures.big(p, pic, "_a");
            ok(pic + ": has a patch region", region != null && p.size(Pictures.patch(pic)) != null);
            if (region == null || p.size(Pictures.patch(pic)) == null) continue;
            int[] ps = p.size(region), pp = p.size(Pictures.patch(pic));
            int padX = (pp[0] - ps[0]) / 2, padY = (pp[1] - ps[1]) / 2;
            ok(pic + ": the patch is the drawing's box plus an even pad", (pp[0] - ps[0]) % 2 == 0 && (pp[1] - ps[1]) % 2 == 0 && padX >= 7 && padY >= 7);
            // the patch's mask in patch pixels, and the ink of both frames in the same
            boolean[][] mask = new boolean[pp[1]][pp[0]], ink = new boolean[pp[1]][pp[0]];
            int maskCount = 0;
            for (int y = 0; y < pp[1]; y++) for (int x = 0; x < pp[0]; x++) {
                mask[y][x] = p.regionOpaque(Pictures.patch(pic), x, y);
                if (mask[y][x]) maskCount++;
                ok(pic + ": the patch is the parchment's tan", !mask[y][x] || (p.regionArgb(Pictures.patch(pic), x, y) & 0xFFFFFF) == 0xC7B29A);
            }
            for (String f : new String[]{"_a", "_b"})
                for (int y = 0; y < ps[1]; y++) for (int x = 0; x < ps[0]; x++)
                    if (p.regionOpaque(Pictures.big(p, pic, f), x, y)) ink[y + padY][x + padX] = true;
            boolean inkIn = true, margin = true, notBox = false;
            for (int y = 0; y < pp[1]; y++) for (int x = 0; x < pp[0]; x++) {
                if (ink[y][x] && !mask[y][x]) inkIn = false;
                if (!mask[y][x]) notBox = true;
                if (ink[y][x]) for (int dy = -3; dy <= 3; dy++) for (int dx = -3; dx <= 3; dx++) {
                    if (Math.abs(dx) + Math.abs(dy) > 3) continue;   // the margin is a diamond
                    int yy = y + dy, xx = x + dx;
                    if (yy < 0 || xx < 0 || yy >= pp[1] || xx >= pp[0] || !mask[yy][xx]) margin = false;
                }
            }
            ok(pic + ": the patch holds every ink pixel of both frames", inkIn);
            ok(pic + ": the patch reaches 3 source px past the ink", margin);
            ok(pic + ": the patch is not a box", notBox);

            for (int f = 0; f < 2; f++) {
                long now = 1003 + 167 * f;
                float z = Pages.BIG_ZOOM;
                int dx = Math.round(Pages.PAGE_CX - ps[0] * z / 2f), dy = Math.round(Pages.PAGE_CY - Pages.DRAWING_UP - ps[1] * z / 2f);
                int px = dx - Math.round(padX * z), py = dy - Math.round(padY * z);
                for (int sx : Draws.SHIFT) for (int sy : Draws.SHIFT) {
                    BufferedImage with = render(art, pic, now, sx, sy, true), without = render(art, pic, now, sx, sy, false);
                    String what = pic + " frame " + (f == 0 ? "a" : "b") + " shift " + sx + "," + sy;
                    int doodlesInside = 0, outsideDiff = 0, doodlesBefore = 0;
                    for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++) {
                        int u = Math.floorDiv(x - sx - px, 4), v = Math.floorDiv(y - sy - py, 4);
                        boolean in = u >= 0 && v >= 0 && u < pp[0] && v < pp[1] && mask[v][u];
                        int w = with.getRGB(x, y), wo = without.getRGB(x, y);
                        if (in) {
                            if (w == DOODLE_1 || w == DOODLE_2) doodlesInside++;
                            if (wo == DOODLE_1 || wo == DOODLE_2) doodlesBefore++;
                        } else if (w != wo) outsideDiff++;
                    }
                    ok(what + ": no doodle colour inside the patch (" + doodlesInside + ")", doodlesInside == 0);
                    ok(what + ": nothing outside the patch differs from the render without it (" + outsideDiff + ")", outsideDiff == 0);
                    if (sx == 0 && sy == 0 && f == 0 && doodlesBefore > 0) { overlapping++; patchedDoodles += doodlesBefore; System.out.println(pic + ": " + doodlesBefore + " doodle screen px under the patch, now hidden"); }
                }
            }
        }
        System.out.println("drawings with a doodle under their patch: " + overlapping + " of " + pool.size() + " (" + patchedDoodles + " screen px)");
        System.out.println(checks + " checks, " + failures + " failures");
        if (failures > 0) System.exit(1);
    }

    static final class Draws { static final int[] SHIFT = {0, 8, -8}; }
}
