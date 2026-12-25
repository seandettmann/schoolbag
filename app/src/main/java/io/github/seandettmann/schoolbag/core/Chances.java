package io.github.seandettmann.schoolbag.core;

import java.util.Locale;

/**
 * The nine stats on the Notes tab, over the Next goal (T135): the devil, angel and Planetarium chances big across the
 * top, then speed, tears, damage, range, shot speed and luck as the game's pause-screen tally marks, the levels wiki.gg
 * lists for the game's Stat Screen. One player has two columns, a change showing as a number beside its marks; Jacob
 * and Esau stand side by side under their heads, a change taking its marks' place. Speed and the chances are one value
 * for both twins. A change shows for 2 s and a half-second fade; changes are tracked on every tab.
 */
final class Chances {
    /** {icon, state key}: the six stats in reading order (two to a row), then the three chances. */
    static final String[][] STATS = {{"stat_speed", "speed"}, {"stat_tears", "tears"}, {"stat_damage", "damage"},
            {"stat_range", "range"}, {"stat_shotspeed", "shotSpeed"}, {"stat_luck", "luck"},
            {"stat_devil", "devil"}, {"stat_angel", "angel"}, {"stat-planet", "planetarium"}};
    static final int MARKED = 6;
    /** The values (in hundredths) each of the six stats needs for marks 1 to 7. */
    static final int[][] LEVELS = {
            {67, 89, 112, 134, 156, 178, 200},
            {159, 233, 314, 400, 492, 587, 687},
            {170, 284, 422, 585, 770, 978, 1207},
            {425, 575, 725, 875, 1025, 1175, 1325},
            {70, 90, 110, 130, 150, 170, 190},
            {-150, -50, 50, 150, 250, 350, 450}};
    /** Duality: with it the two deal chances are one, drawn as one icon and tracked under this key. */
    static final int DUALITY = 498;
    static final String DEAL = "deal";
    static final float DUALITY_STEP = 150;   // the merged icon and the Planetarium, each this far from the middle

    /** Whether any player holds Duality. */
    static boolean duality(Json.J s) {
        for (Json.J p : s.get("players").items())
            for (Json.J it : p.get("items").items()) if (it.get("id").integer() == DUALITY) return true;
        return false;
    }

    /** The one deal chance under Duality: the devil's and the angel's together; null when the state has neither. */
    private static Long deal(Json.J s) {
        Long d = value(s, Json.J.NONE, "devil"), a = value(s, Json.J.NONE, "angel");
        return d == null && a == null ? null : Long.valueOf((d == null ? 0 : d) + (a == null ? 0 : a));
    }

    /** Added to a key for Esau's own value. */
    static final String TWIN = "/1";

    // the page's places, in the parchment's screen pixels (the picked mock-ups A, C2 and D1)
    static final float CX = 596, LINE_L = 232, LINE_R = 970, LINE_1 = 456, LINE_2 = 730;
    static final float CHANCE_STEP = 250, CHANCE_ICON_Y = 278, CHANCE_Y = 388, CHANCE_SIZE = 78, CHANCE_CHANGE_Y = 434;
    static final float ICON_ZOOM = 7, SMALL_ICON = 3, CHANGE_SIZE = 39;
    static final float COL_DX = 175, ROW_Y = 518, ROW_STEP = 74, MARK_ZOOM = 5;
    static final float TWIN_DX = 188, TWIN_Y = 564, TWIN_STEP = 60, TWIN_MARK_ZOOM = 3, HEAD_Y = 468, HEAD_ZOOM = 3;
    static final int PENCIL = Style.PENCIL;
    static final String SHEET = "pausemeter";
    /** Where the sheet's frame for 0 to 7 marks is; its second variant is MARK_VARIANT lower. */
    static final int[][] FRAMES = {{352, 16}, {320, 16}, {288, 16}, {256, 16}, {352, 0}, {320, 0}, {288, 0}, {256, 0}};
    static final int MARK_W = 32, MARK_H = 16, MARK_VARIANT = 48;
    static final float FAINT_ALPHA = 0.28f;

    private static boolean chance(String key) { return key.equals("devil") || key.equals("angel") || key.equals("planetarium"); }

    /** One value for both twins: the chances, and speed. */
    private static boolean shared(String key) { return chance(key) || key.equals("speed"); }

    /** How many of its levels a stat's value (in hundredths) reaches: 0 to 7. */
    static int level(int stat, long v) {
        int n = 0;
        while (n < LEVELS[stat].length && v >= LEVELS[stat][n]) n++;
        return n;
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
        boolean one = duality(s);
        // what isn't shown isn't kept, so it can't come back later as a change
        for (String key : one ? new String[]{"devil", "angel"} : new String[]{DEAL}) { ui.lastStats.remove(key); ui.changes.remove(key); }
        if (one) note(h, DEAL, deal(s));
        for (String[] r : STATS) {
            String key = r[1];
            if (one && (key.equals("devil") || key.equals("angel"))) continue;
            for (int k = 0; k < (tw != null && !shared(key) ? 2 : 1); k++) {
                Long v = value(s, k == 0 ? first : tw[k], key);
                note(h, k == 0 ? key : key + TWIN, v);
            }
        }
    }

    private static void note(Hud h, String id, Long v) {
        if (v == null) return;
        Double was = h.ui().lastStats.put(id, (double) v);
        if (was != null && was != (double) v) h.ui().changes.put(id, new double[]{v - was, h.now()});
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

    /** The stats, on the Notes tab's parchment. */
    static void draw(Hud h, Json.J s) {
        Painter p = h.p();
        Json.J player = s.get("players").at(0);
        if (duality(s) && p.size("stat_duality") != null) {
            chanceAt(h, "stat_duality", DEAL, "devil", deal(s), CX - DUALITY_STEP);
            chanceAt(h, STATS[MARKED + 2][0], "planetarium", "planetarium", value(s, player, "planetarium"), CX + DUALITY_STEP);
        } else {
            for (int k = 0; k < 3; k++) {
                String[] r = STATS[MARKED + k];
                chanceAt(h, r[0], r[1], r[1], value(s, player, r[1]), CX + (k - 1) * CHANCE_STEP);
            }
        }
        pencil(p, LINE_1);
        Json.J[] tw = h.twins();
        if (tw == null) one(h, s, player); else two(h, s, tw);
        pencil(p, LINE_2);
    }

    /** One chance: its icon, the percent (written as key's) and, under it, the change noted as id's. */
    private static void chanceAt(Hud h, String icon, String id, String key, Long v, float x) {
        icon(h.p(), icon, x - 8 * ICON_ZOOM, CHANCE_ICON_Y, ICON_ZOOM);
        mid(h, text(key, v), x, CHANCE_Y, CHANCE_SIZE, Style.INK_1);
        double[] c = change(h, id);
        if (c != null) mid(h, changeText(key, c[0]), x, CHANCE_CHANGE_Y, CHANGE_SIZE, fade(h, c));
    }

    private static void one(Hud h, Json.J s, Json.J player) {
        for (int i = 0; i < MARKED; i++) {
            float x = CX + (i % 2 == 0 ? -COL_DX : COL_DX), y = ROW_Y + (i / 2) * ROW_STEP;
            String key = STATS[i][1];
            icon(h.p(), STATS[i][0], x - 88 - 8 * SMALL_ICON, y, SMALL_ICON);
            marks(h.p(), i, value(s, player, key), x - 48, y - 40, MARK_ZOOM);
            double[] c = change(h, key);
            if (c != null) number(h, changeText(key, c[0]), x + 120, y, CHANGE_SIZE, fade(h, c));
        }
    }

    private static void two(Hud h, Json.J s, Json.J[] tw) {
        Painter p = h.p();
        Hud.pencilDown(p, CX, 476, 238, PENCIL);
        for (int t = 0; t < 2; t++) {
            float mid = CX + (t == 0 ? -TWIN_DX : TWIN_DX);
            String head = t == 0 ? "head_jacob" : "head_esau";
            if (p.size(head) != null) p.sprite(head, mid - 33, HEAD_Y, HEAD_ZOOM, 1f);
            for (int i = 0; i < MARKED; i++) {
                float x = mid + (i % 2 == 0 ? -166 : 14), y = TWIN_Y + (i / 2) * TWIN_STEP;
                String key = STATS[i][1];
                boolean own = !shared(key);
                icon(p, STATS[i][0], x + 24 - 8 * SMALL_ICON, y, SMALL_ICON);
                double[] c = change(h, own && t == 1 ? key + TWIN : key);
                if (c != null) number(h, changeText(key, c[0]), x + 58, y, CHANGE_SIZE, fade(h, c));
                else marks(p, i, value(s, tw[own ? t : 0], key), x + 52, y - 24, TWIN_MARK_ZOOM);
            }
        }
    }

    /**
     * The game's pause-screen tally: a faint full set with the value's marks over it (a missing value: the faint set
     * alone). Rows alternate the sheet's two variants. A bundle from before the sheet draws none.
     */
    private static void marks(Painter p, int stat, Long v, float x, float y, float zoom) {
        if (p.size(SHEET) == null) return;
        int row = stat / 2 % 2;
        frame(p, FRAMES.length - 1, row, x, y, zoom, FAINT_ALPHA);
        int n = v == null ? 0 : level(stat, v);
        if (n > 0) frame(p, n, row, x, y, zoom, 1f);
    }

    private static void frame(Painter p, int n, int row, float x, float y, float zoom, float alpha) {
        p.spritePart(SHEET, FRAMES[n][0], FRAMES[n][1] + row * MARK_VARIANT, MARK_W, MARK_H, Math.round(x), Math.round(y), zoom, alpha);
    }

    /** A faint pencil line across the page, a pixel or two uneven. */
    private static void pencil(Painter p, float y) {
        for (float a = LINE_L; a < LINE_R; a += 16) p.rect(a, y + (((int) (a / 16)) % 3 == 0 ? 2 : 0), Math.min(16, LINE_R - a), 4, PENCIL);
    }

    /** The change showing for a value, {difference, when}, or null: 2 s and a half-second fade. Asks for its next frames. */
    private static double[] change(Hud h, String id) {
        double[] c = h.ui().changes.get(id);
        if (c == null || h.now() - c[1] >= 2500) return null;
        h.ui().wake(h.now() - c[1] < 2000 ? (long) c[1] + 2000 : h.now() + 50);
        return c;
    }

    /** A change's colour at this moment: up or down, fading over its last half second. */
    private static int fade(Hud h, double[] c) {
        float a = (float) Math.min(1, (2500 - (h.now() - c[1])) / 500.0);
        return (Math.round(a * 255) << 24) | ((c[0] > 0 ? Style.PLUS : Style.MINUS) & 0xFFFFFF);
    }

    /** A number from left x, centred on cy. */
    private static void number(Hud h, String t, float x, float cy, float size, int color) {
        h.p().text(Face.NUMBER, size, t, Math.round(x), Face.NUMBER.baseline(cy - size / 2f - Math.round(size / 13), size, size), color);
    }

    private static void mid(Hud h, String t, float cx, float cy, float size, int color) {
        number(h, t, cx - h.p().width(Face.NUMBER, size, t) / 2, cy, size, color);
    }
}
