package io.github.seandettmann.schoolbag.core;

import java.util.List;

/**
 * The held trinkets in the left column (T63): the primary at 6x, centred between the screen's left edge and the
 * parchment's visible edge (measured over the rows the picture occupies, the edge being torn), its bottom just above
 * the bottom margin; the secondary at 4x, up and a little left of it with 3 points of clear space between the two
 * pictures. An empty slot draws nothing (T50 has not decided). Shared by the Hud (drawing) and the chances stack,
 * which sits just above the highest of them.
 */
final class Trinkets {
    static final int PRIMARY_ZOOM = 6, SECONDARY_ZOOM = 4;
    /** Where the lowest picture's drawn bottom ends, from the screen's bottom. */
    static final float BOTTOM_MARGIN = 24;
    /** Where the chances stack's line is with nothing held (T71: the mock-up's 10 from the bottom). */
    static final float EMPTY_MARGIN = 10;
    /** Clear space between the two pictures' nearest pixels (T71), and how far the secondary starts left of the primary's left edge (at least MIN_LEFT from the screen's). */
    static final int CLEAR = 3;
    static final float SECONDARY_LEFT = 6, MIN_LEFT = 10;

    /** One placed picture: id, and the drawn pixels' box on the screen. */
    static final class Spot {
        int id, zoom;
        float x, y, w, h;
        float top() { return y; }
    }

    static final class Layout {
        Spot primary, secondary;
        /** The highest drawn y of what is held, or where the bottom margin is when nothing is. */
        float top;
    }

    /**
     * The parchment's visible left edge over screen rows y0 to y1, averaged, in points (the sheet's alpha, with its
     * stretch and slimming: Hud.sheet). The art row of a screen row is mapped back to the source row it repeats.
     */
    static float parchmentEdge(Painter p, float y0, float y1) {
        double sum = 0;
        int n = 0;
        for (int y = (int) Math.floor(y0); y <= (int) Math.ceil(y1); y++) {
            int a = Math.floorDiv(y - Hud.SHEET_Y, Hud.SHEET_ZOOM);
            int row = a < Hud.STRETCH_FROM + Hud.STRETCH_ROWS ? a
                    : a < Hud.STRETCH_FROM + 2 * Hud.STRETCH_ROWS ? Hud.STRETCH_FROM + (a - Hud.STRETCH_FROM - Hud.STRETCH_ROWS)
                    : a - Hud.STRETCH_ROWS;
            if (row < 0 || row > 239) continue;
            int col = 0;
            while (col < Hud.SLIM_FROM && !p.regionOpaque("paper3ds", col, row)) col++;
            if (col >= Hud.SLIM_FROM) continue;   // no paper in this row's left part
            sum += Hud.SHEET_X + col * Hud.SHEET_ZOOM;
            n++;
        }
        return n == 0 ? Hud.SHEET_LEFT : (float) (sum / n);
    }

    private static Spot spot(Painter p, int id, int zoom) {
        int[] b = p.pictureBounds("trinkets", id);
        if (b == null) return null;
        Spot s = new Spot();
        s.id = id; s.zoom = zoom; s.w = b[2] * zoom; s.h = b[3] * zoom;
        return s;
    }

    /**
     * T71: the secondary's top, as high up the primary as it can sit with CLEAR points of empty space between the nearest
     * pixels of the two pictures (measured on the drawn pixels, not their boxes): it starts with its bottom on the primary's
     * top and slides down until a dilated copy of it would touch. Per screen column: the primary's highest drawn point and the
     * secondary's lowest, the secondary's grown by CLEAR each way.
     */
    private static final java.util.Set<String> TUCK_SEEN = new java.util.HashSet<>();

    private static float tuck(Painter p, Spot a, Spot b) {
        // not cached: this runs every frame, so (P2) only the first time for a pair is timed and logged
        long t0 = Timing.sink != null && TUCK_SEEN.add(a.id + "," + b.id) ? Timing.start() : 0;
        float y = tuckSearch(p, a, b);
        if (t0 != 0) Timing.done(t0, "Trinkets.tuck", a.id + "," + b.id);
        return y;
    }

    private static float tuckSearch(Painter p, Spot a, Spot b) {
        int[] ab = p.pictureBounds("trinkets", a.id), bb = p.pictureBounds("trinkets", b.id);
        // the highest drawn row of each of the primary's art columns, the lowest of each of the secondary's (-1: none)
        int[] top = new int[ab[2]], low = new int[bb[2]];
        for (int c = 0; c < ab[2]; c++) {
            top[c] = -1;
            for (int r = 0; r < ab[3] && top[c] < 0; r++) if (p.pictureOpaque("trinkets", a.id, ab[0] + c, ab[1] + r)) top[c] = r;
        }
        for (int c = 0; c < bb[2]; c++) {
            low[c] = -1;
            for (int r = bb[3] - 1; r >= 0 && low[c] < 0; r--) if (p.pictureOpaque("trinkets", b.id, bb[0] + c, bb[1] + r)) low[c] = r;
        }
        int bx = Math.round(b.x), ax = Math.round(a.x);
        float y = a.y - b.h;   // where it starts: touching nothing
        float limit = Float.MAX_VALUE;
        for (int x = bx; x < bx + (int) b.w; x++) {
            int pc = Math.floorDiv(x - ax, a.zoom);
            if (pc < 0 || pc >= top.length || top[pc] < 0) continue;
            float pTop = a.y + top[pc] * a.zoom;
            // the secondary's lowest drawn point within CLEAR columns either side, plus CLEAR
            int lowest = -1;
            for (int dx = -CLEAR; dx <= CLEAR; dx++) {
                int sc = Math.floorDiv(x + dx - bx, b.zoom);
                if (sc >= 0 && sc < low.length) lowest = Math.max(lowest, low[sc]);
            }
            if (lowest < 0) continue;
            float bottomRel = (lowest + 1) * b.zoom + CLEAR;   // below the secondary's top
            limit = Math.min(limit, pTop - bottomRel);
        }
        return limit == Float.MAX_VALUE ? y : limit;
    }

    /** Where the held trinkets (the ids, primary first) go. Not for the twins (their rows are in the header). */
    static Layout layout(Painter p, List<Integer> ids) {
        Layout l = new Layout();
        float bottom = Hud.H - BOTTOM_MARGIN;
        l.top = Hud.H - EMPTY_MARGIN;
        if (ids.isEmpty()) return l;
        Spot a = spot(p, ids.get(0), PRIMARY_ZOOM);
        if (a == null) return l;
        a.y = bottom - a.h;
        float edge = parchmentEdge(p, a.y, bottom);
        a.x = edge / 2f - a.w / 2f;
        l.primary = a;
        l.top = a.y;
        if (ids.size() > 1) {
            Spot b = spot(p, ids.get(1), SECONDARY_ZOOM);
            if (b != null) {
                b.x = Math.max(MIN_LEFT, a.x - SECONDARY_LEFT);
                b.y = tuck(p, a, b);
                l.secondary = b;
                l.top = b.y;
            }
        }
        return l;
    }

    static void draw(Painter p, Layout l) {
        if (l.primary != null) p.picture("trinkets", l.primary.id, l.primary.x, l.primary.y, l.primary.zoom, 1f, true);
        if (l.secondary != null) p.picture("trinkets", l.secondary.id, l.secondary.x, l.secondary.y, l.secondary.zoom, 1f, true);
    }
}
