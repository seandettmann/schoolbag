package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * T96: the passive run icons (run mode, map effects, curses), 16 x 16 art cells in the right column between the pocket items
 * and the Map tab. The pure part is here (which icons, the grid, the pause re-flow's in-between frames) so it is checked off the
 * device; Hud draws with it. Icons fill right to left, then top to bottom, cells tight, at a whole zoom.
 */
public final class PassiveIcons {
    private PassiveIcons() {}

    /** The area's right edge (the draw icons' margin) and width; cols = floor(WIDTH / (16 * zoom)). */
    public static final float RIGHT = Hud.W - Hud.DRAW_RIGHT_MARGIN, WIDTH = 162, LEFT = RIGHT - WIDTH;
    /** The zooms tried, biggest first (Sean, Dec 18: 4x whenever it fits). */
    static final int[] ZOOMS = {4, 3, 2};
    /** The curse bits (floor.curses), in the bundle's pa_ names. */
    static final String[] CURSES = {"darkness", "labyrinth", "lost", "unknown", "cursed", "maze", "blind", "giant"};

    /**
     * The bundle's region names (pa_*) of what the state shows, in order: run status (hard, greed, greedier from run.difficulty;
     * noach from passives.achievementsOff, victorylap from run.victoryLap), mapping (treasuremap, bluemap, compass from passives.maps; The Mind's icon alone replaces those three when held, as in the game's minimap), restock (a shop effect, not a map icon: it always draws), curses, then
     * the destination of a challenge run (T99), then the mirror world (map.mirrored, T143). An absent field draws nothing (an older mod); daily and destinations are not sent
     * by the mod.
     */
    public static List<String> names(Json.J s) { return names(s, null); }

    /**
     * The same, with the challenge's goal region (GameData.challengeGoal: goal_mom, goal_heart...) or null for a normal run: its
     * destination icon (pa_mom, pa_momsheart...) follows the curses; in the mirror world pa_mirror comes after everything.
     */
    public static List<String> names(Json.J s, String goal) {
        List<String> out = new ArrayList<>();
        int d = s.get("run").get("difficulty").integer();
        if (d == 1) out.add("pa_hard"); else if (d == 2) out.add("pa_greed"); else if (d == 3) out.add("pa_greedier");
        Json.J ps = s.get("passives");
        if (ps.get("achievementsOff").bool()) out.add("pa_noach");
        if (s.get("run").get("victoryLap").integer() > 0) out.add("pa_victorylap");
        Json.J m = ps.get("maps");
        if (m.get("mind").bool()) out.add("pa_mind");
        else {
            String[][] maps = {{"treasure", "pa_treasuremap"}, {"blue", "pa_bluemap"}, {"compass", "pa_compass"}};
            for (String[] k : maps) if (m.get(k[0]).bool()) out.add(k[1]);
        }
        if (m.get("restock").bool()) out.add("pa_restock");
        int curses = s.get("floor").get("curses").integer();
        for (int i = 0; i < CURSES.length; i++) if ((curses & (1 << i)) != 0) out.add("pa_" + CURSES[i]);
        String dest = destination(goal);
        if (dest != null) out.add(dest);
        if (s.get("map").get("mirrored").bool()) out.add("pa_mirror");
        return out;
    }

    /** A goal region's passive icon: goal_<boss> is pa_<boss>, except Mom's Heart (goal_heart, pa_momsheart); null for no goal. */
    static String destination(String goal) {
        if (goal == null || !goal.startsWith("goal_") || goal.length() == 5) return null;
        String boss = goal.substring(5);
        return "pa_" + (boss.equals("heart") ? "momsheart" : boss);
    }

    /** One arrangement: the zoom, how many of the icons show (the first `shown`), each shown icon's top-left corner and each icon's art width. */
    public static final class Layout {
        public final int zoom, shown;
        public final float[] x, y;
        /** Each icon's region width in art pixels (16 for most; 24 for the Lamb and Mega Satan), for all icons asked about. */
        public final int[] w;
        Layout(int zoom, int shown, float[] x, float[] y, int[] w) { this.zoom = zoom; this.shown = shown; this.x = x; this.y = y; this.w = w; }
        /** Icon i's drawn width in points at this zoom. */
        public float width(int i) { return (i < w.length ? w[i] : 16) * zoom; }
    }

    /**
     * Where `count` icons go in the box left..right x top..bottom: the biggest of 4, 3, 2 at which all fit (cols x rows of
     * 16 * zoom cells), else 2x with what fits showing. Cell i is column i % cols from the right, row i / cols from the top.
     */
    public static Layout layout(int count, float top, float bottom, float left, float right) {
        return layout(count, top, bottom, left, right, ZOOMS[0]);
    }

    /** The same with no zoom above maxZoom (the paused band's icons stay at 3x or less, as picked in the mock-up). */
    public static Layout layout(int count, float top, float bottom, float left, float right, int maxZoom) {
        int[] w = new int[count];
        java.util.Arrays.fill(w, 16);
        return layout(w, top, bottom, left, right, maxZoom);
    }

    /**
     * T99: the same for icons of different widths (their regions' widths in art pixels, in order): a cell is its icon's width x the
     * zoom wide and 16 x the zoom high; a row takes cells from the right until the next would pass `left`, then the next row starts.
     * The zoom is still a whole 4, 3 or 2, the biggest (not above maxZoom) at which every icon fits; else 2x with what fits.
     */
    public static Layout layout(int[] widths, float top, float bottom, float left, float right, int maxZoom) {
        int count = widths.length;
        int z = ZOOMS[ZOOMS.length - 1], shown = 0;
        for (int zoom : ZOOMS) {
            if (zoom > maxZoom) continue;
            int fit = fit(widths, zoom, top, bottom, left, right);
            z = zoom;
            if (fit >= count) { shown = count; break; }
            if (zoom == ZOOMS[ZOOMS.length - 1]) shown = Math.max(0, Math.min(count, fit));
        }
        float[] x = new float[shown], y = new float[shown];
        float used = 0;
        int row = 0;
        for (int i = 0; i < shown; i++) {
            float cw = widths[i] * (float) z;
            if (used > 0 && used + cw > right - left + 1e-4f) { row++; used = 0; }
            used += cw;
            x[i] = right - used;
            y[i] = top + 16f * z * row;
        }
        return new Layout(z, shown, x, y, widths.clone());
    }

    /** How many of the icons, in order, fit the box at this zoom. */
    private static int fit(int[] widths, int zoom, float top, float bottom, float left, float right) {
        int rows = (int) Math.floor((bottom - top) / (16f * zoom) + 1e-4);
        if (rows <= 0) return 0;
        float used = 0;
        int row = 0, n = 0;
        for (int w : widths) {
            float cw = w * (float) zoom;
            if (cw > right - left + 1e-4f) break;
            if (used > 0 && used + cw > right - left + 1e-4f) { row++; used = 0; }
            if (row >= rows) break;
            used += cw;
            n++;
        }
        return n;
    }

    /**
     * Icon i at t (0 the playing layout, 1 the paused one; the Gamekid's opacity): {x, y, zoom, alpha}. An icon in both slides and
     * scales between its places; one only the playing layout shows stays where it is and fades out over the first third; one only
     * the paused layout shows fades in over the second half. At 0 and 1 this is exactly the two static layouts.
     */
    public static float[] frame(Layout play, Layout paused, int i, float t) {
        return frame(play, paused, i, t, null);
    }

    /** Most an icon over the Gamekid's drawn box may show: icon alpha x the Gamekid's opacity (T97). */
    public static final float OVER_GAMEKID = 0.1f;

    /**
     * The same, with the Gamekid's box {left, top, right, bottom}: whatever the slide does, an icon whose rect meets the box never
     * shows more than OVER_GAMEKID / t, so (alpha x t) stays at 0.1 or less in every frame, a reversed fade included. A dropped icon
     * fades over the first third (1 - 3t, whose product with t peaks near 0.083) so it is gone before the Gamekid is strong.
     */
    public static float[] frame(Layout play, Layout paused, int i, float t, float[] box) {
        float[] f = frame0(play, paused, i, t);
        if (box != null && f[3] > 0f && t > OVER_GAMEKID) {
            float s = 16f * f[2], sw = (i < play.shown ? play : paused).width(i) / (i < play.shown ? play : paused).zoom * f[2];
            if (f[0] < box[2] && f[0] + sw > box[0] && f[1] < box[3] && f[1] + s > box[1]) f[3] = Math.min(f[3], OVER_GAMEKID / t);
        }
        return f;
    }

    private static float[] frame0(Layout play, Layout paused, int i, float t) {
        t = Math.max(0f, Math.min(1f, t));
        boolean a = i < play.shown, b = i < paused.shown;
        if (a && b) {
            return new float[]{play.x[i] + (paused.x[i] - play.x[i]) * t, play.y[i] + (paused.y[i] - play.y[i]) * t,
                    play.zoom + (paused.zoom - play.zoom) * t, 1f};
        }
        if (a) return new float[]{play.x[i], play.y[i], play.zoom, Math.max(0f, 1f - 3f * t)};
        if (b) return new float[]{paused.x[i], paused.y[i], paused.zoom, Math.max(0f, 2f * t - 1f)};
        return new float[]{0, 0, 0, 0};
    }
}
