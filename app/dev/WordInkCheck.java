package io.github.seandettmann.schoolbag.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Every hand-lettered entry and page title (Pages.WORDS: SETTINGS, HELP, ABOUT, BACK, LANGUAGE,
 * BACKGROUNDS): each letter's real ink, read from the bundle's pixels, lies inside the word's
 * width (which the hit box follows), and no letter is one the kit knows is cut off (Hand.CLIPPED).
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.WordInkCheck <art bundle>
 */
public final class WordInkCheck {
    static int failures = 0;

    static void expect(String what, Object got, Object want) {
        boolean ok = want.equals(got);
        if (!ok) failures++;
        System.out.printf("%-4s %-58s %s%n", ok ? "ok" : "FAIL", what, ok ? got : got + " (wanted " + want + ")");
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Painter p = new LineCheck.Sizes(art);
        Hand.Kit k = Hand.kit(p);
        if (k == null) { System.out.println("FAIL no letter kit in the bundle"); System.exit(1); }
        Json.J regions = Json.parse(new String(java.nio.file.Files.readAllBytes(new File(art, "regions.json").toPath()), "UTF-8"));
        Map<String, BufferedImage> sheets = new HashMap<>();
        for (String text : Pages.WORDS) {
            Hand.Line w = Pages.word(k, text);
            int outside = 0, clipped = 0;
            for (Hand.Glyph g : w.glyphs) {
                Json.J r = regions.get(g.region);
                String sheet = r.at(0).str();
                BufferedImage im = sheets.get(sheet);
                if (im == null) { im = ImageIO.read(new File(art, "sheets/" + sheet)); sheets.put(sheet, im); }
                int rx = r.at(1).integer(), ry = r.at(2).integer(), rw = r.at(3).integer(), rh = r.at(4).integer();
                int left = rw, right = -1;
                for (int y = 0; y < rh; y++)
                    for (int x = 0; x < rw; x++)
                        if ((im.getRGB(rx + x, ry + y) >>> 24) > 0) { left = Math.min(left, x); right = Math.max(right, x); }
                if (right < 0) continue;
                if (g.x + left < 0 || g.x + right + 1 > w.width) outside++;
                if (Hand.CLIPPED.contains(g.region)) clipped++;
            }
            expect(text + ": letters' ink outside the word's width", outside, 0);
            expect(text + ": letters known to be cut off", clipped, 0);
        }
        System.out.println(failures == 0 ? "all ok" : failures + " failed");
        if (failures > 0) System.exit(1);
    }
}
