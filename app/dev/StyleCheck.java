package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks the look stays in Style (docs/style.md), off the device and without the art bundle:
 * no colour literal in the app's source outside Style, every ink at its contrast floor on the
 * wall and the paper, and every literal text size on its font's pixel grid.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.StyleCheck <app/src/main/java>
 */
public final class StyleCheck {
    static final Pattern COLOUR = Pattern.compile("0x[0-9A-Fa-f]{6}(?:[0-9A-Fa-f]{2})?\\b");
    static final Pattern SIZE = Pattern.compile("Face\\.(SMALL|TITLE|NUMBER),\\s*(\\d+)\\b");
    /** Colour literals that are masks or filters, not colours of the look. */
    static final String[] MASKS = {"0xFFFFFF)", "0xFFFFFF;", "0xFFFFFFFF, rgb"};
    static int bad;

    static double lum(int c) {
        double[] v = new double[3];
        for (int i = 0; i < 3; i++) {
            double x = ((c >> (16 - 8 * i)) & 255) / 255.0;
            v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    static double contrast(int a, int b) {
        double x = lum(a), y = lum(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    static int sum(int c) { return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255); }

    static void ok(boolean good, String what) {
        if (!good) bad++;
        System.out.println((good ? "ok   " : "FAIL ") + what);
    }

    static void floor(String name, int ink, double onWall, double onPaper) {
        double w = contrast(ink, Style.WALL), p = contrast(ink, Style.PAPER);
        ok(w >= onWall && p >= onPaper, String.format("%-10s %.2f on the wall (floor %.1f), %.2f on paper (floor %.1f)", name, w, onWall, p, onPaper));
    }

    public static void main(String[] a) throws Exception {
        floor("INK_1", Style.INK_1, 4.5, 4.5);
        floor("INK_2", Style.INK_2, 4.5, 4.5);
        floor("INK_3", Style.INK_3, 2.5, 2.4);     // line art only
        floor("INK_4", Style.INK_4, 1.7, 1.6);     // decoration only
        floor("GREED_GOLD", Style.GREED_GOLD, 4.5, 4.0);
        floor("PLUS", Style.PLUS, 4.5, 4.0);
        floor("MINUS", Style.MINUS, 4.5, 3.9);
        floor("BAD_RED", Style.BAD_RED, 4.5, 4.5);
        double chip = contrast(Style.HUD_TEXT, Style.CHIP);
        ok(chip >= 4.5, String.format("HUD_TEXT on CHIP %.2f", chip));

        // the dark grounds (Dirt and Dynamic): every ink of ON_DARK at 4.5 on Dirt (the Basement tile's mean, the
        // lightest of the dark looks' colours) and on grey 45 (the darkest the 36 dark looks go), and the light inks light, the dark inks dark (Hud.outlined outlines by that sum)
        int grey45 = 0xFF2D2D2D;
        int basementTile = 0xFF3F231D; // the Basement floor tile's mean: the lightest ground under a Dynamic look
        int[] darkGrounds = {basementTile, grey45};
        String[] darkNames = {"Basement tile mean 3F231D", "grey 45"};
        Object[][] onDark = {{"main", Style.ON_DARK.main}, {"line", Style.ON_DARK.line}, {"greed", Style.ON_DARK.greed},
                {"plus", Style.ON_DARK.plus}, {"minus", Style.ON_DARK.minus}};
        for (Object[] ink : onDark) {
            int c = (Integer) ink[1];
            StringBuilder what = new StringBuilder(String.format("ON_DARK.%-5s %06X", ink[0], c & 0xFFFFFF));
            boolean good = true;
            for (int i = 0; i < darkGrounds.length; i++) {
                double v = contrast(c, darkGrounds[i]);
                good &= v >= 4.5;
                what.append(String.format(", %.2f on %s", v, darkNames[i]));
            }
            ok(good, what.toString());
            ok(sum(c) > 384, "ON_DARK." + ink[0] + " is light (rgb sum " + sum(c) + " > 384: outlined in black)");
        }
        // Dirt (734136, lighter than any Dynamic look): its own inks at 4.5, light, main and greed as ON_DARK's
        Object[][] onDirt = {{"main", Style.ON_DIRT.main}, {"line", Style.ON_DIRT.line}, {"greed", Style.ON_DIRT.greed},
                {"plus", Style.ON_DIRT.plus}, {"minus", Style.ON_DIRT.minus}};
        for (Object[] ink : onDirt) {
            int c = (Integer) ink[1];
            double v = contrast(c, Style.DIRT);
            ok(v >= 4.5, String.format("ON_DIRT.%-5s %06X, %.2f on DIRT", ink[0], c & 0xFFFFFF, v));
            ok(sum(c) > 384, "ON_DIRT." + ink[0] + " is light (rgb sum " + sum(c) + " > 384: outlined in black)");
        }
        ok(Style.ON_DIRT.dark && Style.ON_DIRT.main == Style.ON_DARK.main && Style.ON_DIRT.greed == Style.ON_DARK.greed, "ON_DIRT keeps ON_DARK's main and greed");
        ok(Style.onGround(true, true) == Style.ON_DIRT && Style.onGround(true, false) == Style.ON_DARK && Style.onGround(false, false) == Style.ON_PALE,
                "Dirt picks ON_DIRT, Dynamic's dark look ON_DARK, Pale ON_PALE");
        Object[][] onPale = {{"main", Style.ON_PALE.main}, {"line", Style.ON_PALE.line}, {"greed", Style.ON_PALE.greed},
                {"plus", Style.ON_PALE.plus}, {"minus", Style.ON_PALE.minus}};
        for (Object[] ink : onPale) ok(sum((Integer) ink[1]) <= 384, "ON_PALE." + ink[0] + " is dark (rgb sum " + sum((Integer) ink[1]) + " <= 384: no outline)");
        ok(Style.ON_PALE.main == Style.INK_1 && Style.ON_PALE.line == Style.INK_2 && Style.ON_PALE.greed == Style.GREED_GOLD
                && Style.ON_PALE.plus == Style.PLUS && Style.ON_PALE.minus == Style.MINUS, "ON_PALE is today's inks");

        ok(!Style.ON_PALE.dark && Style.ON_DARK.dark && Style.onGround(true) == Style.ON_DARK && Style.onGround(false) == Style.ON_PALE, "onGround picks the set");
        ok(Style.DIRT == 0xFF734136, "Dirt is the 3DS Basement picture's mean, 734136");
        ok(((Style.INK_1 & 0xFFFFFF) + Style.DOODLE_LIGHT_ADD) == (Style.WALL & 0xFFFFFF), "INK_1 + DOODLE_LIGHT_ADD is the wall");
        ok(Style.WALL_DOODLE_PALE > 0 && Style.WALL_DOODLE_PALE < 0.2f && Style.WALL_DOODLE_DARK > 0 && Style.WALL_DOODLE_DARK < 0.2f, "wall doodles are faint");

        int files = 0, colours = 0, sizes = 0;
        File[] list = new File(a[0], "io/github/seandettmann/schoolbag").listFiles();
        java.util.ArrayDeque<File> todo = new java.util.ArrayDeque<>(java.util.Arrays.asList(list));
        while (!todo.isEmpty()) {
            File f = todo.pop();
            if (f.isDirectory()) { todo.addAll(java.util.Arrays.asList(f.listFiles())); continue; }
            if (!f.getName().endsWith(".java")) continue;
            files++;
            String[] lines = new String(Files.readAllBytes(f.toPath()), "UTF-8").split("\n");
            for (int i = 0; i < lines.length; i++) {
                String l = lines[i];
                if (!f.getName().equals("Style.java")) {
                    Matcher m = COLOUR.matcher(l);
                    while (m.find()) {
                        boolean mask = false;
                        for (String k : MASKS) if (l.contains(k)) mask = true;
                        if (mask) continue;
                        colours++;
                        ok(false, f.getName() + ":" + (i + 1) + " colour literal " + m.group() + " outside Style");
                    }
                }
                Matcher s = SIZE.matcher(l);
                while (s.find()) {
                    int grid = s.group(1).equals("SMALL") ? 16 : s.group(1).equals("TITLE") ? 20 : 13, n = Integer.parseInt(s.group(2));
                    sizes++;
                    if (n % grid != 0) ok(false, f.getName() + ":" + (i + 1) + " Face." + s.group(1) + " at " + n + " is off its " + grid + "-pixel grid");
                }
            }
        }
        System.out.println(files + " source files, " + sizes + " literal sizes checked, " + colours + " stray colours");
        System.out.println(bad == 0 ? "all ok" : bad + " failed");
        if (bad != 0) System.exit(1);
    }
}
