package io.github.seandettmann.schoolbag.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Checks the Map page's paper scratches (T49, Scratches) off the device. Without the art bundle: the fixed list's
 * numbers (7 marks of 5 to 12 pixels, each pixel one step from the last, about half of them with a light pixel,
 * the core's fade 0.6 to 1.4 peaking mid-line, the two colours the Style rules make of the paper) and that every square
 * is inside the page's bare area (the mock-up's region, x 320 to 1175 and y 225 to 810 on the 1240 x 1080 screen).
 * With it, through Render, for each state file given (the mock server's normal floor, a large floor, the hidden map,
 * the death page, Jacob & Esau): two renders are identical (the marks are fixed), the page differs from the page
 * without them only on pixels that were bare paper, every mark is there, and every square has 12 points of bare paper
 * round it (so none is on a room, an icon, a word or the torn edge, or reaches outside the page).
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.ScratchCheck [<art bundle> <state.json>...]
 */
public final class ScratchCheck {
    static int bad = 0, checks = 0;
    static final int OX = Hud.MX, OY = Hud.MY, HALO = 12;

    static void check(boolean ok, String what) {
        checks++;
        if (!ok) { bad++; System.out.println("FAIL " + what); }
    }

    static int channel(int rgb, int shift) { return rgb >> shift & 255; }

    public static void main(String[] a) throws Exception {
        data();
        if (a.length >= 2) {
            File art = new File(a[0]);
            Path tmp = Files.createTempDirectory("scratchcheck");
            for (int i = 1; i < a.length; i++) pictures(art, a[i], tmp);
        } else {
            System.out.println("no art bundle: the pictures were not checked");
        }
        System.out.println(checks + " checks, " + (bad == 0 ? "all ok" : bad + " failed"));
        if (bad != 0) System.exit(1);
    }

    static void data() {
        check(Scratches.MARKS.length == 7, "seven marks");
        int light = 0, pixels = 0;
        for (int m = 0; m < Scratches.MARKS.length; m++) {
            Object[] k = Scratches.MARKS[m];
            String steps = (String) k[2], mask = (String) k[3];
            int n = steps.length() + 1;
            check(n >= 5 && n <= 12, "mark " + m + " is " + n + " pixels (5 to 12)");
            check(mask.length() == n, "mark " + m + " has one light flag per pixel");
            check(steps.matches("[rdub]+"), "mark " + m + "'s steps are right, down, up or down-right");
            pixels += n;
            for (char c : mask.toCharArray()) if (c == '1') light++;
        }
        check(light * 100 >= pixels * 35 && light * 100 <= pixels * 65, "about half the pixels have a light one: " + light + " of " + pixels);
        // the two colours are the paper's, by the rules of the mock-up
        int p = Style.PAPER;
        for (int s : new int[]{16, 8, 0}) {
            check(channel(Style.SCRATCH_DARK, s) == Math.round(channel(p, s) * Style.SCRATCH_DARK_K), "SCRATCH_DARK is the paper x 0.62 (channel at " + s + ")");
            check(channel(Style.SCRATCH_LIGHT, s) == channel(p, s) + Style.SCRATCH_LIGHT_ADD, "SCRATCH_LIGHT is the paper + 22 (channel at " + s + ")");
        }
        // every square: on the 4-point grid steps from its mark's start, in the region, with the fade and the colours
        int[] firstCore = new int[Scratches.MARKS.length];
        java.util.Arrays.fill(firstCore, -1);
        int[] cores = new int[Scratches.MARKS.length];
        List<Scratches.Cell> cells = Scratches.cells();
        for (Scratches.Cell c : cells) {
            check(c.x + OX >= 320 && c.x + OX + Style.UNIT <= 1175 && c.y + OY >= 225 && c.y + OY + Style.UNIT <= 810,
                    "mark " + c.mark + "'s square at " + c.x + "," + c.y + " is inside the bare region");
            int rgb = c.argb & 0xFFFFFF, al = c.argb >>> 24;
            if (rgb == (Style.SCRATCH_LIGHT & 0xFFFFFF)) {
                check(al == Math.round(Style.SCRATCH_LIGHT_ALPHA * 255), "a light pixel's alpha is 0.35");
            } else {
                check(rgb == (Style.SCRATCH_DARK & 0xFFFFFF), "a core pixel is SCRATCH_DARK");
                float f = al / 255f / Style.SCRATCH_DARK_ALPHA;
                check(f >= 0.58f && f <= 1.42f, "a core pixel's fade " + f + " is 0.6 to 1.4");
                cores[c.mark]++;
            }
        }
        for (int m = 0; m < Scratches.MARKS.length; m++) {
            check(cores[m] == ((String) Scratches.MARKS[m][2]).length() + 1, "mark " + m + " draws every core pixel");
            // the fade peaks mid-line: the strongest core pixel is one of the middle ones, the ends are the weakest
            int best = -1, bestAl = -1, i = 0, n = cores[m], lowEnds = 0;
            int[] al = new int[n];
            for (Scratches.Cell c : cells) {
                if (c.mark != m || (c.argb & 0xFFFFFF) != (Style.SCRATCH_DARK & 0xFFFFFF)) continue;
                al[i] = c.argb >>> 24;
                if (al[i] > bestAl) { bestAl = al[i]; best = i; }
                i++;
            }
            check(Math.abs(best - (n - 1) / 2.0) <= 1, "mark " + m + "'s core peaks mid-line (pixel " + best + " of " + n + ")");
            check(al[0] <= al[best] * 0.5 && al[n - 1] <= al[best] * 0.5, "mark " + m + "'s ends are faint against its middle");
        }
        System.out.println("data: " + cells.size() + " squares in " + Scratches.MARKS.length + " marks");
    }

    static Method render;

    static BufferedImage shot(File art, String state, Path tmp, String name) throws Exception {
        if (render == null) render = Class.forName("Render").getMethod("main", String[].class);
        File out = new File(tmp.toFile(), name + ".png");
        render.invoke(null, (Object) new String[]{art.getPath(), state, out.getPath(), "map", "pic=ghost", "t=0", "seed=1"});
        return ImageIO.read(out);
    }

    static boolean same(BufferedImage p, BufferedImage q) {
        for (int y = 0; y < p.getHeight(); y++) for (int x = 0; x < p.getWidth(); x++) if (p.getRGB(x, y) != q.getRGB(x, y)) return false;
        return true;
    }

    static void pictures(File art, String state, Path tmp) throws Exception {
        String name = new File(state).getName().replace(".json", "");
        Scratches.enabled = true;
        BufferedImage on = shot(art, state, tmp, name + "_on"), again = shot(art, state, tmp, name + "_on2");
        Scratches.enabled = false;
        BufferedImage off = shot(art, state, tmp, name + "_off");
        Scratches.enabled = true;
        check(same(on, again), name + ": two renders are identical (the marks are fixed)");
        int changed = 0, onNonPaper = 0;
        for (int y = 0; y < on.getHeight(); y++)
            for (int x = 0; x < on.getWidth(); x++)
                if (on.getRGB(x, y) != off.getRGB(x, y)) {
                    changed++;
                    if (off.getRGB(x, y) != Style.PAPER) onNonPaper++;
                }
        check(changed > 0, name + ": the marks show");
        check(onNonPaper == 0, name + ": " + onNonPaper + " changed pixels were not bare paper");
        // every square on bare paper with HALO points of bare paper round it, and every one of them changes something
        int crowded = 0, missing = 0;
        for (Scratches.Cell c : Scratches.cells()) {
            int x0 = c.x + OX, y0 = c.y + OY;
            boolean seen = false;
            for (int y = y0 - HALO; y < y0 + Style.UNIT + HALO; y++)
                for (int x = x0 - HALO; x < x0 + Style.UNIT + HALO; x++) {
                    if (off.getRGB(x, y) != Style.PAPER) { crowded++; if (crowded < 4) System.out.println("  mark " + c.mark + " near " + x + "," + y + " is " + Integer.toHexString(off.getRGB(x, y))); }
                    if (x >= x0 && x < x0 + Style.UNIT && y >= y0 && y < y0 + Style.UNIT && on.getRGB(x, y) != off.getRGB(x, y)) seen = true;
                }
            if (!seen) missing++;
        }
        check(crowded == 0, name + ": " + crowded + " pixels within " + HALO + " points of a mark are not bare paper");
        check(missing == 0, name + ": " + missing + " squares leave the page unchanged");
        System.out.println(name + ": " + changed + " pixels changed by the marks");
    }
}
