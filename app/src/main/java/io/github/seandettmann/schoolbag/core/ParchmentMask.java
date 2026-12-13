package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The inside of the 3DS parchment (T83): every pixel of the paper3ds art inside its black outline (the tan, its
 * shaded rim, the doodles), with the outline itself and everything outside it (the see-through margin and the
 * faint shadow) left out. The Map tab clips to it, so rooms run right up to the outline along every tear.
 *
 * It comes from the art's own shape, not from a colour test on the render: the outline is the art's black opaque
 * pixels, the outside is whatever reaches the art's border without crossing the outline, and the inside is the
 * rest. Computed once per painter (the art does not change) and independent of the Backgrounds setting. It is
 * laid out as the sheet is drawn (Hud.sheet: the plain columns left out, the plain rows repeated, at
 * SHEET_ZOOM from SHEET_X, SHEET_Y) and handed out as {x, y, w, h} rectangles, bands of rows with the same
 * spans, for Painter.clipRects.
 */
public final class ParchmentMask {
    private ParchmentMask() {}

    private static final Map<Painter, float[]> CACHE = new WeakHashMap<>();
    private static final float[] NONE = new float[0];
    private static final int ART_W = 256, ART_H = 240;

    /** The interior as clip rectangles on the screen, or null when the art isn't there (a bundle without it). */
    public static synchronized float[] interior(Painter p) {
        float[] hit = CACHE.get(p);
        if (hit == null) {
            boolean[][] in = art(p);
            hit = in == null ? NONE : rects(in);
            CACHE.put(p, hit);
        }
        return hit.length == 0 ? null : hit;
    }

    /** Whether art pixel (x, y) of paper3ds is inside the outline: null when the bundle has no such art or no outline. */
    static boolean[][] art(Painter p) {
        int[] size = p.size("paper3ds");
        if (size == null || size[0] != ART_W || size[1] != ART_H) return null;
        boolean[][] black = new boolean[ART_H][ART_W];
        boolean any = false;
        for (int y = 0; y < ART_H; y++)
            for (int x = 0; x < ART_W; x++) {
                int c = p.regionArgb("paper3ds", x, y);
                black[y][x] = (c >>> 24) == 255 && (c & 0xFFFFFF) == 0;
                any |= black[y][x];
            }
        if (!any) return null;
        // the outside: from every border pixel that isn't outline, across anything that isn't outline
        boolean[][] out = new boolean[ART_H][ART_W];
        int[] queue = new int[ART_W * ART_H];
        int head = 0, tail = 0;
        for (int y = 0; y < ART_H; y++)
            for (int x = 0; x < ART_W; x++)
                if ((x == 0 || y == 0 || x == ART_W - 1 || y == ART_H - 1) && !black[y][x] && !out[y][x]) {
                    out[y][x] = true;
                    queue[tail++] = y * ART_W + x;
                }
        int[] dx = {1, -1, 0, 0}, dy = {0, 0, 1, -1};
        while (head < tail) {
            int x = queue[head] % ART_W, y = queue[head++] / ART_W;
            for (int d = 0; d < 4; d++) {
                int a = x + dx[d], b = y + dy[d];
                if (a >= 0 && b >= 0 && a < ART_W && b < ART_H && !black[b][a] && !out[b][a]) {
                    out[b][a] = true;
                    queue[tail++] = b * ART_W + a;
                }
            }
        }
        boolean[][] in = new boolean[ART_H][ART_W];
        for (int y = 0; y < ART_H; y++)
            for (int x = 0; x < ART_W; x++) in[y][x] = !black[y][x] && !out[y][x];
        return in;
    }

    /** The art row that screen-art row r (0 to 259: the stretched sheet) repeats: Trinkets.parchmentEdge's mapping. */
    static int sourceRow(int r) {
        return r < Hud.STRETCH_FROM + Hud.STRETCH_ROWS ? r
                : r < Hud.STRETCH_FROM + 2 * Hud.STRETCH_ROWS ? Hud.STRETCH_FROM + (r - Hud.STRETCH_FROM - Hud.STRETCH_ROWS)
                : r - Hud.STRETCH_ROWS;
    }

    /** The art column that drawn column c (0 to 247: the slimmed sheet) shows. */
    static int sourceCol(int c) { return c < Hud.SLIM_FROM ? c : c + Hud.SLIM_COLS; }

    private static float[] rects(boolean[][] in) {
        int rows = ART_H + Hud.STRETCH_ROWS, cols = ART_W - Hud.SLIM_COLS;
        List<float[]> out = new ArrayList<>();
        List<int[]> open = new ArrayList<>();   // spans {from, to, startRow} still growing downwards
        for (int r = 0; r <= rows; r++) {
            List<int[]> spans = new ArrayList<>();
            if (r < rows) {
                int src = sourceRow(r), from = -1;
                for (int c = 0; c <= cols; c++) {
                    boolean on = c < cols && in[src][sourceCol(c)];
                    if (on && from < 0) from = c;
                    if (!on && from >= 0) { spans.add(new int[]{from, c, r}); from = -1; }
                }
            }
            List<int[]> next = new ArrayList<>();
            for (int[] o : open) {
                boolean kept = false;
                for (int[] s : spans) if (s[0] == o[0] && s[1] == o[1] && s[2] == r) { s[2] = o[2]; kept = true; break; }
                if (!kept) out.add(rect(o, r));
            }
            for (int[] s : spans) next.add(s);
            open = next;
        }
        float[] flat = new float[out.size() * 4];
        for (int i = 0; i < out.size(); i++) System.arraycopy(out.get(i), 0, flat, i * 4, 4);
        return flat;
    }

    private static float[] rect(int[] span, int endRow) {
        float z = Hud.SHEET_ZOOM;
        return new float[]{Hud.SHEET_X + span[0] * z, Hud.SHEET_Y + span[2] * z, (span[1] - span[0]) * z, (endRow - span[2]) * z};
    }
}
