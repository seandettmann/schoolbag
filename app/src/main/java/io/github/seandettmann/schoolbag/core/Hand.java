package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The game's hand lettering, put together letter by letter: every letter is a
 * real one cut from the game's own hand-lettered words (the menus' and the
 * unlock papers'), several drawings of each, so a word never uses the same
 * drawing of a letter twice in a row and reads as handwriting rather than a
 * font. tools/artbundle/cut_welcome.py cuts them into the bundle, with the
 * welcome sheet's edges (data/welcome.json).
 *
 * Sizes, as the game draws them: big (about 17 game pixels: menu words),
 * medium (14-16) and small (about 11: the unlock papers' subtitles). There's no
 * Q, X or Z; a line that needs one isn't written by hand (see {@link Writer#line}).
 */
final class Hand {
    private Hand() {}

    static final String BIG = "big", MEDIUM = "medium", SMALL = "small";

    /** One letter: its region, what it is, its size, its ink height, and its picture's size (game pixels). */
    static final class Letter {
        final String region, tier;
        final char ch;
        final int ink, w, h;

        Letter(String region, char ch, String tier, int ink, int w, int h) {
            this.region = region; this.ch = ch; this.tier = tier; this.ink = ink; this.w = w; this.h = h;
        }
    }

    /** The letters, and the welcome sheet: where it sits in wel_bg and its edges. */
    static final class Kit {
        final List<Letter> letters = new ArrayList<>();
        int margin, sheetX, sheetY, sheetW, sheetH;
        int[] left, right, top;

        /** The furthest-in left edge of the sheet over rows y0 to y1 (sheet pixels). */
        int leftAt(int y0, int y1) {
            int m = 0;
            for (int y = Math.max(0, y0); y < Math.min(left.length, y1); y++) m = Math.max(m, left[y]);
            return m;
        }

        /** The furthest-in right edge over rows y0 to y1. */
        int rightAt(int y0, int y1) {
            int m = sheetW;
            for (int y = Math.max(0, y0); y < Math.min(right.length, y1); y++) if (right[y] >= 0) m = Math.min(m, right[y]);
            return m;
        }

        /** The lowest point of the top edge over columns x0 to x1. */
        int topAt(int x0, int x1) {
            int m = 0;
            for (int x = Math.max(0, x0); x < Math.min(top.length, x1); x++) m = Math.max(m, top[x]);
            return m;
        }
    }

    /**
     * Regions of cuts the bundle has with a side missing; they are left out of the kit and the letter is
     * taken from the next size down. Empty since the art bundle's big K was re-cut whole (Dec 6): the
     * old one, region hl_178 of the bundle before that, was cut with its right side missing. WordInkCheck
     * catches such a cut by its height, so a new one need not be listed by hand.
     */
    static final java.util.Set<String> CLIPPED = new java.util.HashSet<>();

    private static Kit kit;
    private static Painter kitFor;

    /** The kit from the art bundle, or null if the bundle has none. */
    static Kit kit(Painter p) {
        if (kitFor == p) return kit;
        kitFor = p;
        kit = null;
        String raw = p.data("data/welcome.json");
        if (raw == null) return null;
        try {
            Json.J j = Json.parse(raw);
            Kit k = new Kit();
            k.margin = j.get("margin").integer();
            Json.J s = j.get("sheet");
            k.sheetX = s.at(0).integer(); k.sheetY = s.at(1).integer();
            k.sheetW = s.at(2).integer(); k.sheetH = s.at(3).integer();
            k.left = ints(j.get("left"));
            k.right = ints(j.get("right"));
            k.top = ints(j.get("top"));
            for (Json.J l : j.get("letters").items()) {
                String region = l.at(0).str();
                int[] size = p.size(region);
                if (size == null || l.at(1).str().isEmpty() || CLIPPED.contains(region)) continue;
                k.letters.add(new Letter(region, l.at(1).str().charAt(0), l.at(2).str(), l.at(3).integer(), size[0], size[1]));
            }
            kit = k;
        } catch (Exception e) {
            kit = null;
        }
        return kit;
    }

    private static int[] ints(Json.J a) {
        int[] out = new int[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.at(i).integer(-1);
        return out;
    }

    /** A letter placed in a line: its top-left from the line's start on its baseline (game pixels). */
    static final class Glyph {
        final String region;
        final int x, y;

        Glyph(String region, int x, int y) { this.region = region; this.x = x; this.y = y; }
    }

    /**
     * A line of hand lettering, ready to draw: its letters, its width, and how
     * far it reaches above (top, negative) and below (bottom) its baseline, all
     * in game pixels, the slope included.
     */
    static final class Line {
        final List<Glyph> glyphs = new ArrayList<>();
        int width, top, bottom;

        int height() { return bottom - top; }
    }

    /**
     * Writer.fit with a fresh writer each try: one line as soon as a try comes
     * out on one line no wider than width, otherwise the first try that fits in
     * two (a long line can, now and then, draw its widest letters all at once),
     * or the narrowest of the tries if none do. Null if a character isn't in
     * the kit.
     */
    static List<Line> fit(Kit k, Random rng, String text, String tier, float slope, int width) {
        List<Line> best = null, two = null;
        int bestW = Integer.MAX_VALUE;
        for (int i = 0; i < 24; i++) {
            List<Line> rows = new Writer(k, rng.nextLong()).fit(text, tier, slope, width);
            if (rows == null) return null;
            int w = 0;
            for (Line l : rows) w = Math.max(w, l.width);
            if (w <= width && rows.size() == 1) return rows; // one line whenever some draw allows it
            if (w <= width && two == null) two = rows;
            if (w < bestW) { bestW = w; best = rows; }
        }
        return two != null ? two : best;
    }

    /** Draws a line with its start on the baseline at x, baseline (points), at a zoom. */
    static void draw(Painter p, Line l, float x, float baseline, float zoom) {
        for (Glyph g : l.glyphs) p.sprite(g.region, x + g.x * zoom, baseline + g.y * zoom, zoom, 1f);
    }

    /**
     * Puts lines together from a kit, cycling through each letter's drawings (in
     * a shuffled order) so the same drawing never comes twice in a row. The
     * same seed gives the same lines.
     */
    static final class Writer {
        private final Kit kit;
        private final Random rng;
        private final Map<String, List<Letter>> used = new HashMap<>();

        Writer(Kit kit, long seed) {
            this.kit = kit;
            this.rng = new Random(seed);
        }

        private static String[] tiers(String tier) {
            switch (tier) {
                case BIG: return new String[]{BIG, MEDIUM, SMALL};
                case MEDIUM: return new String[]{MEDIUM, BIG, SMALL};
                default: return new String[]{SMALL, MEDIUM};
            }
        }

        /** The height a size's letters are written at (game pixels). */
        static int target(String tier) {
            return BIG.equals(tier) ? 17 : MEDIUM.equals(tier) ? 15 : 11;
        }

        /** True if every character in text can be written by hand at this size. */
        boolean can(String text, String tier) {
            for (char c : text.toCharArray()) {
                if (c == ' ') continue;
                if (options(c == '\'' ? ',' : c, tier).isEmpty()) return false;
            }
            return true;
        }

        private List<Letter> options(char ch, String tier) {
            for (String t : tiers(tier)) {
                List<Letter> opts = new ArrayList<>();
                for (Letter l : kit.letters) if (l.ch == ch && l.tier.equals(t)) opts.add(l);
                if (!opts.isEmpty()) return opts;
            }
            return new ArrayList<>();
        }

        /**
         * The next drawing of a letter: one written at about the size's height
         * (within a pixel for big letters, two for small), like one person
         * writing at one size, cycling through them.
         */
        private Letter pick(char ch, String tier) {
            List<Letter> opts = options(ch, tier);
            if (opts.isEmpty()) return null;
            int target = target(tier);
            if (Character.isLetter(ch)) {
                int tol = BIG.equals(tier) ? 1 : 2;
                List<Letter> near = new ArrayList<>();
                for (Letter l : opts) if (Math.abs(l.ink - target) <= tol) near.add(l);
                if (near.isEmpty()) {
                    opts.sort((a, b) -> Math.abs(a.ink - target) - Math.abs(b.ink - target));
                    near = new ArrayList<>(opts.subList(0, Math.min(2, opts.size())));
                }
                opts = near;
            }
            List<Letter> order = used.computeIfAbsent(ch + ":" + tier, k -> new ArrayList<>());
            order.retainAll(opts);
            if (order.isEmpty()) {
                List<Letter> fresh = new ArrayList<>(opts);
                java.util.Collections.shuffle(fresh, rng);
                order.addAll(fresh);
            }
            return order.remove(order.size() - 1);
        }

        /**
         * A line of text at a size, sloping down by slope pixels per pixel
         * across; gap is the room between letters (gapMin to gapMax, at random),
         * space a space's width. Each letter stands on the line; commas hang below it, dashes sit mid-height, and an
         * apostrophe is the comma raised to the letters' tops. Null if a
         * character isn't in the kit.
         */
        Line line(String text, String tier, float slope, int gapMin, int gapMax, int space) {
            Line out = new Line();
            int x = 0, last = 0;
            out.top = Integer.MAX_VALUE;
            out.bottom = Integer.MIN_VALUE;
            for (char c : text.toCharArray()) {
                if (c == ' ') { x += space; continue; }
                boolean apostrophe = c == '\'';
                Letter l = pick(apostrophe ? ',' : c, tier);
                if (l == null) return null;
                int dy = Math.round(slope * x);
                int y;
                if (apostrophe) y = -target(tier) + dy;
                else if (c == ',') y = -l.h + 3 + dy;
                else if (c == '-') y = -5 - l.h / 2 + dy;
                else y = -l.h + dy;
                out.glyphs.add(new Glyph(l.region, x, y));
                out.top = Math.min(out.top, y);
                out.bottom = Math.max(out.bottom, y + l.h);
                last = x + l.w;
                x += l.w + gapMin + rng.nextInt(gapMax - gapMin + 1);
            }
            if (out.glyphs.isEmpty()) { out.top = 0; out.bottom = 0; }
            out.width = last;
            return out;
        }

        /** A line with the size's usual spacing: a gap of 1 or 2, and a space of 8 (big), 6 or 5 (small). */
        Line line(String text, String tier, float slope) {
            return line(text, tier, slope, 1, 2, BIG.equals(tier) ? 8 : MEDIUM.equals(tier) ? 6 : 5);
        }

        /** About how wide text comes out at a size (the average drawing of each letter, the average gap). */
        float estimate(String text, String tier, float gap, int space) {
            float w = 0;
            int letters = 0;
            for (char c : text.toCharArray()) {
                if (c == ' ') { w += space; continue; }
                List<Letter> opts = options(c == '\'' ? ',' : c, tier);
                float sum = 0;
                for (Letter l : opts) sum += l.w;
                w += opts.isEmpty() ? 0 : sum / opts.size();
                letters++;
            }
            return w + Math.max(0, letters - 1) * gap;
        }

        /**
         * Text in one or two lines no wider than width: on one line as usual if
         * it fits, then with the letters closer (a gap of 1, a space of 4); else
         * broken in two, after a full stop or question mark where both halves
         * fit (after a comma only if they come out about even), otherwise where
         * the halves come out most even. Null if a character isn't in the kit.
         */
        List<Line> fit(String text, String tier, float slope, int width) {
            List<Line> out = new ArrayList<>();
            if (!can(text, tier)) return null;
            Line l = line(text, tier, slope);
            if (l.width > width) l = line(text, tier, slope, 1, 1, 4);
            if (l.width <= width || text.indexOf(' ') < 0) { out.add(l); return out; }
            // the places to break, best first
            List<int[]> cuts = new ArrayList<>(); // {at, score}
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) != ' ') continue;
                float a = estimate(text.substring(0, i), tier, 1, 4), b = estimate(text.substring(i + 1), tier, 1, 4);
                boolean fits = a <= width && b <= width;
                // after a sentence; after a comma only if the halves come out about even
                // ("WAIT," alone on a line reads oddly)
                char before = text.charAt(i - 1);
                boolean stop = ".?!".indexOf(before) >= 0 || (before == ',' && Math.min(a, b) >= 0.5f * Math.max(a, b));
                cuts.add(new int[]{i, (fits ? 0 : 100000) + (stop ? 0 : 10000) + Math.round(Math.abs(a - b))});
            }
            cuts.sort((x, y) -> x[1] - y[1]);
            List<Line> best = null;
            int bestOver = Integer.MAX_VALUE;
            for (int[] c : cuts) {
                List<Line> rows = new ArrayList<>();
                int over = 0;
                for (String part : new String[]{text.substring(0, c[0]), text.substring(c[0] + 1)}) {
                    Line p = line(part, tier, slope);
                    if (p.width > width) p = line(part, tier, slope, 1, 1, 4);
                    over += Math.max(0, p.width - width);
                    rows.add(p);
                }
                if (over == 0) return rows;
                if (over < bestOver) { bestOver = over; best = rows; }
            }
            return best;
        }
    }
}
