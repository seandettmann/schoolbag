package io.github.seandettmann.schoolbag.core;

import java.util.Locale;

/**
 * The devil, angel and Planetarium chances (T63): a tight stack in the left column, rows 54 points apart, just above
 * the highest held trinket on every tab. Each row is the game's stat icon at 3x with a black outline, and the percent
 * in the stat font (Face.NUMBER at its native size, 3x) in light grey, outlined, a little see-through. The Planetarium's
 * change shows in small green type under its number for a moment. The stack slides (0.36 s) when a trinket is
 * picked up or dropped, and rests on the bottom margin with none.
 */
final class Chances {
    static final float ROW = 54, GAP = 29, X = 18, ICON_ZOOM = 3, NUMBER_SIZE = 39, SMALL_SIZE = 26, OUTLINE = 3;
    static final float TEXT_X = X + 48 + 20;                  // T71: the percents start 68 in from the icons' left edge (16 left of before; measured on the mock-up's ink)
    static final int FILL = Style.CHANCE_TEXT;
    static final long SLIDE_MS = 360;
    static final String[][] ROWS = {{"stat_devil", "devil"}, {"stat_angel", "angel"}, {"stat-planet", "planetarium"}};

    /** Where the stack's bottom edge goes when the highest held trinket's top is at trinketTop (the bottom margin's line with none). */
    static float target(float trinketTop) { return trinketTop - GAP; }

    /** The stack's eased position: moves to a new target over SLIDE_MS, ease-out, and says when it has settled. */
    static final class Slide {
        private float from, to;
        private long start;
        private boolean set;

        float at(float target, long now) {
            if (!set) { set = true; from = to = target; start = now; }
            else if (target != to) { from = current(now); to = target; start = now; }
            return current(now);
        }

        float current(long now) {
            if (now - start >= SLIDE_MS || from == to) return to;
            float t = Math.max(0, (now - start) / (float) SLIDE_MS);
            float e = 1 - (1 - t) * (1 - t) * (1 - t);
            return from + (to - from) * e;
        }

        boolean moving(long now) { return set && from != to && now - start < SLIDE_MS; }
        float target() { return to; }
    }

    /** Draws the stack with its bottom edge at bottom. */
    static void draw(Hud h, Json.J s, float bottom) {
        Painter p = h.p();
        Ui ui = h.ui();
        Json.J ch = s.get("chances");
        String who = "chances:" + s.get("run").get("seed").str();
        boolean fresh = !who.equals(ui.statsOf);
        ui.statsOf = who;
        for (int i = 0; i < ROWS.length; i++) {
            float cy = bottom - ROW / 2f - (ROWS.length - 1 - i) * ROW;
            String key = ROWS[i][1];
            // the icon with a black outline of one art pixel, applied before scaling
            int[] sz = p.size(ROWS[i][0]);
            float iw = (sz == null ? 16 : sz[0]) * ICON_ZOOM, ih = (sz == null ? 16 : sz[1]) * ICON_ZOOM;
            float ix = X, iy = cy - ih / 2f;
            p.save();
            p.brightness(0f);
            for (float[] d : new float[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                p.sprite(ROWS[i][0], ix + d[0] * ICON_ZOOM, iy + d[1] * ICON_ZOOM, ICON_ZOOM, 1f);
            p.restore();
            p.sprite(ROWS[i][0], ix, iy, ICON_ZOOM, 1f);
            Json.J v = ch.get(key);
            String value = !v.exists() ? "-" : Math.round(v.num() * 100) + "%";
            h.outlined(Face.NUMBER, NUMBER_SIZE, NUMBER_SIZE, value, TEXT_X, cy - NUMBER_SIZE / 2f - 3, FILL, OUTLINE);   // 3 up: the mock-up's ink
            if (!key.equals("planetarium") || !v.exists()) continue;
            // the change, small and green, under the number for 2 s then a half-second fade
            double now = Math.round(v.num() * 100);
            Double was = ui.lastStats.get(key);
            if (!fresh && was != null && Math.abs(now - was) > 1e-9) ui.changes.put(key, new double[]{now - was, h.now()});
            ui.lastStats.put(key, now);
            double[] c = ui.changes.get(key);
            if (fresh) ui.changes.remove(key);
            else if (c != null && h.now() - c[1] < 2500) {
                String d = (c[0] > 0 ? "+" : "") + Math.round(c[0]) + "%";
                float a = (float) Math.min(1, (2500 - (h.now() - c[1])) / 500.0);
                int col = c[0] > 0 ? h.g.plus : h.g.minus;
                h.outlined(Face.NUMBER, SMALL_SIZE, SMALL_SIZE, d, TEXT_X, cy + NUMBER_SIZE / 2f - 4, (Math.round(a * 255) << 24) | (col & 0xFFFFFF), 3);
                ui.wake(h.now() - c[1] < 2000 ? (long) c[1] + 2000 : h.now() + 50);
            }
        }
    }
}
