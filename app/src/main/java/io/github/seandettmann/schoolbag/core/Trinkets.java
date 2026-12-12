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
    static final float BOTTOM_MARGIN = 30;
    /** Clear space between the two pictures, and how far the secondary sits left of the primary's middle. */
    static final float CLEAR = 3, SECONDARY_LEFT = 20;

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

    /** Where the held trinkets (the ids, primary first) go. Not for the twins (their rows are in the header). */
    static Layout layout(Painter p, List<Integer> ids) {
        Layout l = new Layout();
        float bottom = Hud.H - BOTTOM_MARGIN;
        l.top = bottom;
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
                b.y = a.y - CLEAR - b.h;
                b.x = a.x + a.w / 2f - SECONDARY_LEFT - b.w / 2f;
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
