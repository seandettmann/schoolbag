package io.github.seandettmann.schoolbag.core;

import java.util.Locale;

/**
 * The stats stack in the left column (T63, T124): any of nine stats (Settings > Stats; the devil, angel and Planetarium
 * chances unless changed), resting just above the highest held trinket on every tab, or on the bottom margin with none.
 * Each row is the game's stat icon with a black outline and the value in the stat font (Face.NUMBER) in light grey,
 * outlined, a little see-through. When the rows do not fit under the pickups they close up and the icons and numbers
 * shrink (the trinkets never do). A stat's change shows in green or red beside its number for a moment. The stack
 * slides (0.36 s) when its room changes. Jacob and Esau show their own stats one above the other.
 */
final class Chances {
    static final float ROW = 54, X = 18, COLUMN = 48, TEXT_X = X + COLUMN + 14, CHANGE_GAP = 6;
    /** The stack's distance above the highest trinket, and above the bottom margin's line with none. */
    static final float GAP = 14, EMPTY_GAP = 10;
    /** The room begins this far under the last pickup row's centre; further under Tainted ???'s poop queue. */
    static final float UNDER_PICKUPS = 32, UNDER_QUEUE = 112;
    static final int FILL = Style.CHANCE_TEXT;
    static final long SLIDE_MS = 360;
    /** {icon, state key, name}, in the order shown. */
    static final String[][] STATS = {{"stat_speed", "speed", "Speed"}, {"stat_tears", "tears", "Tears"}, {"stat_damage", "damage", "Damage"},
            {"stat_range", "range", "Range"}, {"stat_shotspeed", "shotSpeed", "Shot speed"}, {"stat_luck", "luck", "Luck"},
            {"stat_devil", "devil", "Devil"}, {"stat_angel", "angel", "Angel"}, {"stat-planet", "planetarium", "Planetarium"}};
    static final String[] DEFAULT = {"devil", "angel", "planetarium"};
    /** Added to a key for Esau's own value. */
    static final String TWIN = "/1";

    private static boolean chance(String key) { return key.equals("devil") || key.equals("angel") || key.equals("planetarium"); }

    /** One value for both twins: the chances, and speed. */
    private static boolean shared(String key) { return chance(key) || key.equals("speed"); }

    /** Where the stack's bottom edge goes when the highest held trinket's top is at trinketTop (the bottom margin's line with none). */
    static float target(float trinketTop, boolean held) { return trinketTop - (held ? GAP : EMPTY_GAP); }

    /** The rows' pitch for n stats in the room from top to bottom. */
    static float pitch(float top, float bottom, int n) { return Math.min(ROW, (bottom - top) / n); }

    /** The numbers' size at a pitch; the icons' zoom goes with it (52: 3x, 39: 2x, 26: 1x). */
    static float numberSize(float pitch) { return pitch >= 41 ? 52 : pitch >= 23 ? 39 : 26; }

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

    /** A value as shown: hundredths for a stat, whole percent for a chance; null when the state has none. */
    private static Long value(Json.J s, Json.J player, String key) {
        Json.J v = chance(key) ? s.get("chances").get(key) : player.get("stats").get(key);
        if (!v.exists()) return null;
        if (chance(key)) return Math.round(v.num() * 100);
        return Math.round(Double.parseDouble(String.format(Locale.ROOT, "%.2f", v.num())) * 100);
    }

    private static String text(String key, Long v) {
        if (v == null) return "-";
        return chance(key) ? v + "%" : String.format(Locale.ROOT, "%.2f", v / 100.0);
    }

    private static String changeText(String key, double d) {
        if (chance(key)) return (d > 0 ? "+" : "") + Math.round(d) + "%";
        return String.format(Locale.ROOT, "%+.2f", d / 100.0);
    }

    /** Notes every stat's value, shown or not, and when it changed. A new run or character starts afresh. */
    static void track(Hud h, Json.J s) {
        Ui ui = h.ui();
        Json.J first = s.get("players").at(0);
        String who = s.get("run").get("seed").str() + "/" + first.get("type").integer();
        if (!who.equals(ui.statsOf)) { ui.lastStats.clear(); ui.changes.clear(); }
        ui.statsOf = who;
        Json.J[] tw = h.twins();
        for (String[] r : STATS) {
            String key = r[1];
            for (int k = 0; k < (tw != null && !shared(key) ? 2 : 1); k++) {
                Long v = value(s, k == 0 ? first : tw[k], key);
                if (v == null) continue;
                String id = k == 0 ? key : key + TWIN;
                Double was = ui.lastStats.put(id, (double) v);
                if (was != null && was != (double) v) ui.changes.put(id, new double[]{v - was, h.now()});
            }
        }
    }

    /** A stat icon from left x, centred on cy, with a black outline of one art pixel applied before scaling. */
    static void icon(Painter p, String name, float x, float cy, float zoom) {
        iconOutline(p, name, x, cy, zoom);
        p.sprite(name, x, iconTop(p, name, cy, zoom), zoom, 1f);
    }

    private static float iconTop(Painter p, String name, float cy, float zoom) {
        int[] sz = p.size(name);
        return cy - (sz == null ? 16 : sz[1]) * zoom / 2f;
    }

    private static void iconOutline(Painter p, String name, float x, float cy, float zoom) {
        float y = iconTop(p, name, cy, zoom);
        p.save();
        p.brightness(0f);
        for (float[] d : new float[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) p.sprite(name, x + d[0] * zoom, y + d[1] * zoom, zoom, 1f);
        p.restore();
    }

    /**
     * Draws the stack with its bottom edge at bottom and its rows pitch apart, sized for the pitch it is heading to (want).
     * Every outline goes down first, then every icon and number, so a tight row never covers its neighbour.
     */
    static void draw(Hud h, Json.J s, float bottom, float pitch, float want) {
        Painter p = h.p();
        Ui ui = h.ui();
        float num = numberSize(want), zoom = num == 52 ? 3 : num == 39 ? 2 : 1;
        Json.J[] tw = h.twins();
        for (int pass = 0; pass < 2; pass++) {
            int i = 0;
            for (String[] r : STATS) {
                String key = r[1];
                if (!ui.stats.contains(key)) continue;
                float cy = Math.round(bottom - pitch / 2f - (ui.stats.size() - 1 - i++) * pitch);
                int[] sz = p.size(r[0]);
                float ix = X + (COLUMN - (sz == null ? 16 : sz[0]) * zoom) / 2f;
                if (pass == 0) iconOutline(p, r[0], ix, cy, zoom);
                else p.sprite(r[0], ix, iconTop(p, r[0], cy, zoom), zoom, 1f);
                if (tw == null || shared(key)) {
                    row(h, key, key, value(s, s.get("players").at(0), key), cy, num, pass);
                } else {
                    // Jacob's above Esau's; in a room too tight for that, two small numbers about the row's middle
                    boolean roomy = want >= ROW;
                    row(h, key, key, value(s, tw[0], key), roomy ? cy - 9 : cy - pitch / 4f, roomy ? 39 : 26, pass);
                    row(h, key, key + TWIN, value(s, tw[1], key), roomy ? cy + 15 : cy + pitch / 4f, 26, pass);
                }
            }
        }
    }

    /** One number and, for a moment after it changes, the difference beside it: 2 s, then a half-second fade. */
    private static void row(Hud h, String key, String id, Long v, float cy, float size, int pass) {
        Ui ui = h.ui();
        String t = text(key, v);
        number(h, t, TEXT_X, cy, size, FILL, pass);
        double[] c = ui.changes.get(id);
        if (c == null || h.now() - c[1] >= 2500) return;
        float a = (float) Math.min(1, (2500 - (h.now() - c[1])) / 500.0);
        int col = c[0] > 0 ? h.g.plus : h.g.minus;
        number(h, changeText(key, c[0]), TEXT_X + h.p().width(Face.NUMBER, size, t) + CHANGE_GAP, cy, size >= 39 ? 39 : 26,
                (Math.round(a * 255) << 24) | (col & 0xFFFFFF), pass);
        ui.wake(h.now() - c[1] < 2000 ? (long) c[1] + 2000 : h.now() + 50);
    }

    /** As Hud.outlined, in two passes: 0 the outline (under light colours only), 1 the fill. */
    private static void number(Hud h, String t, float x, float cy, float size, int color, int pass) {
        Painter p = h.p();
        float b = Face.NUMBER.baseline(cy - size / 2f - Math.round(size / 13), size, size), o = size >= 52 ? 4 : size >= 39 ? 3 : 2;
        if (pass == 1) p.text(Face.NUMBER, size, t, x, b, color);
        else if ((color >> 16 & 255) + (color >> 8 & 255) + (color & 255) > 384)
            for (float[] d : new float[][]{{o, o}, {-o, 0}, {o, 0}, {0, -o}, {0, o}}) p.text(Face.NUMBER, size, t, x + d[0], b + d[1], Style.BLACK);
    }
}
