package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The Map page's paper scratches (T49, Sean's mock-up A, light wear): seven short, slightly bending lines of 5 to 12
 * game pixels (Style.UNIT points each), drawn into the paper under the rooms, the icons and the words, so the page
 * has some wear to it and the doodles it used to carry are not missed. Drawn in code from the one fixed list below, so
 * they are the same on every frame and every run, and no art is needed.
 *
 * Each mark is {x, y, steps, light}: its first pixel's top-left on the page (in points, the page's own origin, as
 * TabMap draws), the steps from each pixel to the next ('r' right, 'd' down, 'u' up, 'b' down and right: mostly
 * horizontal, vertical or back-diagonal with a bend or two), and one '0' or '1' for each pixel, where 1 gets a lighter
 * pixel one step down and right. The core's alpha is Style.SCRATCH_DARK_ALPHA times a fade of 0.6 at the ends to 1.4 in
 * the middle. The marks sit on the page's bare paper, clear of the floors the mock server draws, the words of the hidden
 * and death pages and the page's torn edge; they are only kept where the paper is (Painter.layer), so none can leave it.
 */
final class Scratches {
    private Scratches() {}

    /** Off for the check that compares the page with and without them. */
    static boolean enabled = true;

    static final Object[][] MARKS = {
            {88, 72, "rrrrbrrr", "101100101"},            //  9 px, top left, horizontal with a dip
            {313, 100, "dddbddd", "10010110"},            //  8 px, top, vertical
            {788, 110, "bbrbb", "110101"},                //  6 px, top right, back-diagonal
            {863, 280, "ddddbddddd", "01101001011"},      // 11 px, right, vertical
            {73, 290, "rrrrrdrrrrr", "100110010101"},     // 12 px, left, horizontal
            {168, 555, "bbbrbbb", "10110100"},            //  8 px, bottom left, back-diagonal
            {760, 545, "rrrrbrrurr", "01001101010"},      // 11 px, bottom right, horizontal
    };

    /** One drawn square: its top-left on the page, its colour, and the mark it belongs to. */
    static final class Cell {
        final int x, y, argb, mark;
        Cell(int x, int y, int argb, int mark) { this.x = x; this.y = y; this.argb = argb; this.mark = mark; }
    }

    private static final List<Cell> CELLS = build();

    /** Every square of every mark, in drawing order (a mark's light pixels first, then its core). */
    static List<Cell> cells() { return CELLS; }

    private static int argb(int rgb, float alpha) {
        return (Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static List<Cell> build() {
        List<Cell> out = new ArrayList<>();
        int u = Style.UNIT;
        for (int m = 0; m < MARKS.length; m++) {
            Object[] k = MARKS[m];
            int x = (Integer) k[0], y = (Integer) k[1];
            String steps = (String) k[2], light = (String) k[3];
            int n = steps.length() + 1;
            int[][] at = new int[n][];
            for (int i = 0; i < n; i++) {
                at[i] = new int[]{x, y};
                if (i == n - 1) break;
                char c = steps.charAt(i);
                if (c == 'r' || c == 'b') x += u;
                if (c == 'd' || c == 'b') y += u;
                if (c == 'u') y -= u;
            }
            for (int i = 0; i < n; i++) {
                if (light.charAt(i) != '1') continue;
                int lx = at[i][0] + u, ly = at[i][1] + u;
                boolean onCore = false;
                for (int[] c : at) if (c[0] == lx && c[1] == ly) onCore = true;
                if (!onCore) out.add(new Cell(lx, ly, argb(Style.SCRATCH_LIGHT, Style.SCRATCH_LIGHT_ALPHA), m));
            }
            for (int i = 0; i < n; i++) {
                float fade = 0.6f + 0.8f * (float) Math.sin(Math.PI * i / (n - 1));
                out.add(new Cell(at[i][0], at[i][1], argb(Style.SCRATCH_DARK, Style.SCRATCH_DARK_ALPHA * fade), m));
            }
        }
        return out;
    }

    /** The scratches over the page's paper: `paper` draws the page's sheet again, which they are kept inside. */
    static void draw(Painter p, Runnable paper) {
        if (!enabled) return;
        p.layer();
        for (Cell c : CELLS) p.rect(c.x, c.y, Style.UNIT, Style.UNIT, c.argb);
        p.mask(true);
        paper.run();
        p.mask(false);
        p.endLayer();
    }
}
