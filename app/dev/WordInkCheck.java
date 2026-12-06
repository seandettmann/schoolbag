package io.github.seandettmann.schoolbag.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Every hand-lettered entry and page title (Pages.WORDS: SETTINGS, HELP, ABOUT, BACK, LANGUAGE,
 * BACKGROUNDS): each letter's real ink, read from the bundle's pixels, lies inside the word's
 * width (which the hit box follows), no letter is one the kit knows is cut off (Hand.CLIPPED), and no
 * letter the Writer could pick for those words is a mis-cut: its picture's ink height must be within
 * HEIGHT_SLACK rows of the median of its tier's letters. (The old big K was cut with its right side missing
 * and was 24 rows tall against about 19: the width tests cannot see that, the height does.)
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.WordInkCheck <art bundle>
 */
public final class WordInkCheck {
    static int failures = 0;
    /** How far a letter's ink height may differ from its tier's median, in game pixels. */
    static final int HEIGHT_SLACK = 3;

    static void expect(String what, Object got, Object want) {
        boolean ok = want.equals(got);
        if (!ok) failures++;
        System.out.printf("%-4s %-58s %s%n", ok ? "ok" : "FAIL", what, ok ? got : got + " (wanted " + want + ")");
    }

    /** Rows with ink in a region's picture. */
    static int inkRows(File art, Json.J regions, Map<String, BufferedImage> sheets, String region) throws Exception {
        Json.J r = regions.get(region);
        String sheet = r.at(0).str();
        BufferedImage im = sheets.get(sheet);
        if (im == null) { im = ImageIO.read(new File(art, "sheets/" + sheet)); sheets.put(sheet, im); }
        int rx = r.at(1).integer(), ry = r.at(2).integer(), rw = r.at(3).integer(), rh = r.at(4).integer();
        int top = rh, bottom = -1;
        for (int y = 0; y < rh; y++)
            for (int x = 0; x < rw; x++)
                if ((im.getRGB(rx + x, ry + y) >>> 24) > 0) { top = Math.min(top, y); bottom = Math.max(bottom, y); }
        return bottom < 0 ? 0 : bottom - top + 1;
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Painter p = new LineCheck.Sizes(art);
        Hand.Kit k = Hand.kit(p);
        if (k == null) { System.out.println("FAIL no letter kit in the bundle"); System.exit(1); }
        Json.J regions = Json.parse(new String(java.nio.file.Files.readAllBytes(new File(art, "regions.json").toPath()), "UTF-8"));
        Map<String, BufferedImage> sheets = new HashMap<>();
        // every letter's ink height (rows with ink in its picture), and each tier's median
        Map<String, Integer> inkRows = new HashMap<>();
        Map<String, List<Integer>> byTier = new HashMap<>();
        for (Hand.Letter l : k.letters) {
            if (!Character.isLetter(l.ch)) continue;
            int h = inkRows(art, regions, sheets, l.region);
            inkRows.put(l.region, h);
            byTier.computeIfAbsent(l.tier, t -> new ArrayList<>()).add(h);
        }
        Map<String, Integer> median = new HashMap<>();
        for (Map.Entry<String, List<Integer>> e : byTier.entrySet()) {
            Collections.sort(e.getValue());
            median.put(e.getKey(), e.getValue().get(e.getValue().size() / 2));
        }
        Set<Character> chars = new TreeSet<>();
        for (String text : Pages.WORDS) for (char c : text.toCharArray()) if (c != ' ') chars.add(c);
        for (char c : chars) {
            // the letters the Writer chooses between for c: the first size that has it, those written at about the size's height
            String tier = null;
            for (String t : new String[]{Hand.BIG, Hand.MEDIUM, Hand.SMALL}) {
                for (Hand.Letter l : k.letters) if (l.ch == c && l.tier.equals(t)) { tier = t; break; }
                if (tier != null) break;
            }
            if (tier == null) continue;
            List<Hand.Letter> opts = new ArrayList<>();
            for (Hand.Letter l : k.letters) if (l.ch == c && l.tier.equals(tier)) opts.add(l);
            int target = Hand.Writer.target(Hand.BIG.equals(tier) ? Hand.BIG : tier), tol = Hand.BIG.equals(tier) ? 1 : 2;
            List<Hand.Letter> near = new ArrayList<>();
            for (Hand.Letter l : opts) if (Math.abs(l.ink - target) <= tol) near.add(l);
            if (near.isEmpty()) {
                opts.sort((x, y) -> Math.abs(x.ink - target) - Math.abs(y.ink - target));
                near = new ArrayList<>(opts.subList(0, Math.min(2, opts.size())));
            }
            int bad = 0;
            StringBuilder which = new StringBuilder();
            for (Hand.Letter l : near) {
                int h = inkRows.get(l.region);
                if (Math.abs(h - median.get(tier)) > HEIGHT_SLACK) { bad++; which.append(' ').append(l.region).append('=').append(h).append("rows"); }
            }
            expect(c + " (" + tier + "): picks off its tier's height (median " + median.get(tier) + " +-" + HEIGHT_SLACK + ")" + which, bad, 0);
        }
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
