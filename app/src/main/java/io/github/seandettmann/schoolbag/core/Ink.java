package io.github.seandettmann.schoolbag.core;

import java.util.HashMap;
import java.util.Map;

/**
 * W2: draw and erase. The player's strokes live here, in memory only, on one pixel layer per page, in the HUD's 1240 x 1080
 * points (a layer pixel is a point, so every stroke is hard-stepped to whole pixels). Android-free: the app feeds it touches and
 * a Painter shows a layer (Painter.ink), so the off-device checks drive all of it.
 *
 * The layers: OUT is the waiting page's (out of a run); "map", "items" and "notes" are a run's, each its own, and a stroke shows
 * only on the page it was drawn on. A run's layers survive pause and resume (the state keeps arriving) and the F2 grace, and go
 * when the run ends (track and silence, which HudView calls where it ends the run) or a new run begins. OUT is never touched by a
 * run starting or ending; it goes when the mod's `session` id changes (the game was closed and started again), and with the app's
 * own start (nothing is kept on disk). A mod that sends no session never clears it.
 *
 * The modes: draw mode is separate out of a run (drawOut) and in one (drawIn); the pencil (and its mode), and the eraser (and its
 * size), are one choice for both. The eraser's three sizes are 24, 48 and 96 points. The pencil has three modes (T153): Fine, an 8
 * point line; Bold, a 24 point one; both with a pale 4 point edge in a run so they read over dark backdrops; and Shade, 56 points of
 * grey with a lighter grain fixed to the screen, which never covers a line or its edge (a line drawn over shade covers it).
 */
public final class Ink {
    public static final int W = 1240, H = 1080;
    public static final String OUT = "out";
    public static final int PENCIL = 0, ERASER = 1;
    /** The pencil's modes, in the order a tap on the pencil goes through them, and each one's width (points). */
    public static final int FINE = 0, BOLD = 1, SHADE = 2;
    public static final int[] WIDTHS = {8, 24, 56};
    /** The eraser's sizes (diameter, points): Small, Medium, Large. */
    public static final int[] SIZES = {24, 48, 96};
    /** The pale edge each side of a Fine or Bold line in a run. */
    public static final int EDGE = 4;
    static final byte NONE = 0, STROKE = 1, HALO = 2, SHADED = 3, GRAIN = 4;
    /** The grain's cell (points), and the share of cells that are the lighter grey (percent). */
    static final int GRAIN_CELL = 4, GRAIN_SHARE = 42;

    /** Whether the shade at a point is the lighter grain: a fixed speckle of GRAIN_CELL squares, so going over it changes nothing. */
    static boolean grain(int x, int y) {
        int h = Math.floorDiv(x, GRAIN_CELL) * 73856093 ^ Math.floorDiv(y, GRAIN_CELL) * 19349663;
        h ^= h >>> 13;
        h *= 1540483477;
        h ^= h >>> 15;
        return Math.floorMod(h, 100) < GRAIN_SHARE;
    }

    /** One page's strokes: a byte a point (0 none, 1 line, 2 the line's pale edge, 3 shade, 4 the shade's grain). */
    public static final class Layer {
        final boolean edge;
        private byte[] px;
        /** Counts every change; a painter redraws what it holds when it differs. */
        public int version;
        /** Counts clears: after one, the painter's copy is wiped, not patched. */
        public int generation;
        private int dx0 = Integer.MAX_VALUE, dy0 = Integer.MAX_VALUE, dx1 = -1, dy1 = -1;   // changed since takeDirty(), inclusive
        private int bx0 = Integer.MAX_VALUE, by0 = Integer.MAX_VALUE, bx1 = -1, by1 = -1;   // everything drawn since the last clear

        Layer(boolean edge) { this.edge = edge; }

        /** Nothing has been drawn since the last clear. */
        public boolean isEmpty() { return px == null || bx1 < 0; }

        /** The layer's code at a point: 0 none, 1 line, 2 edge, 3 shade, 4 grain. */
        public int at(int x, int y) { return px == null || x < 0 || y < 0 || x >= W || y >= H ? 0 : px[y * W + x]; }

        /** How many points are drawn (a line, its edge or shade). */
        public int count() {
            int n = 0;
            if (px != null) for (byte b : px) if (b != 0) n++;
            return n;
        }

        /** What has changed since the last call, {x0, y0, x1, y1} inclusive, or null: for a painter that patches its copy. */
        public int[] takeDirty() {
            if (dx1 < 0) return null;
            int[] r = {dx0, dy0, dx1, dy1};
            dx0 = dy0 = Integer.MAX_VALUE; dx1 = dy1 = -1;
            return r;
        }

        /** Everything drawn: {x0, y0, x1, y1} inclusive, or null when empty. */
        public int[] bounds() { return isEmpty() ? null : new int[]{bx0, by0, bx1, by1}; }

        /** The codes of a rectangle (row after row), for a painter turning them into colours. */
        public void copy(int x0, int y0, int w, int h, byte[] out) {
            for (int y = 0; y < h; y++) {
                if (px == null) { java.util.Arrays.fill(out, y * w, y * w + w, (byte) 0); continue; }
                System.arraycopy(px, (y0 + y) * W + x0, out, y * w, w);
            }
        }

        void clear() {
            px = null;
            bx0 = by0 = Integer.MAX_VALUE; bx1 = by1 = -1;
            dx0 = dy0 = Integer.MAX_VALUE; dx1 = dy1 = -1;
            generation++;
            version++;
        }

        /**
         * A hard-edged disc of diameter d about the corner point (cx, cy): the points whose centres are within d / 2 of it. STROKE
         * goes over anything, HALO over nothing or shade, SHADED over nothing only (with its grain), and NONE clears.
         */
        private void disc(int cx, int cy, int d, byte code) {
            boolean erase = code == NONE;
            double r = d / 2.0;
            int x0 = W, x1 = -1, y0 = H, y1 = -1;
            for (int y = Math.max(0, cy - d / 2); y <= Math.min(H - 1, cy + d / 2 - 1); y++) {
                double dy = y + 0.5 - cy;
                double half = Math.sqrt(Math.max(0, r * r - dy * dy));
                int xa = Math.max(0, (int) Math.ceil(cx - half - 0.5)), xb = Math.min(W - 1, (int) Math.floor(cx + half - 0.5));
                if (xa > xb) continue;
                if (px == null) { if (erase) return; px = new byte[W * H]; }
                for (int x = xa; x <= xb; x++) {
                    int i = y * W + x;
                    byte was = px[i];
                    if (erase || code == STROKE) px[i] = code;
                    else if (code == HALO) { if (was != STROKE) px[i] = HALO; }
                    else if (was == NONE) px[i] = grain(x, y) ? GRAIN : SHADED;
                }
                x0 = Math.min(x0, xa); x1 = Math.max(x1, xb); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
            }
            if (x1 < 0) return;
            if (!erase) { bx0 = Math.min(bx0, x0); by0 = Math.min(by0, y0); bx1 = Math.max(bx1, x1); by1 = Math.max(by1, y1); }
            dx0 = Math.min(dx0, x0); dy0 = Math.min(dy0, y0); dx1 = Math.max(dx1, x1); dy1 = Math.max(dy1, y1);
            version++;
        }

        /** The pencil's mark at a point in a mode: shade, or the pale edge (not over a line) and then the line over it. */
        void mark(int x, int y, int mode) {
            int d = WIDTHS[mode];
            if (mode == SHADE) { disc(x, y, d, SHADED); return; }
            if (edge) disc(x, y, d + 2 * EDGE, HALO);
            disc(x, y, d, STROKE);
        }

        void wipe(int x, int y, int d) { disc(x, y, d, NONE); }
    }

    // ---- the modes ----

    /**
     * Draw mode out of a run (on the waiting page) and in one; the tool (PENCIL or ERASER), the pencil's mode (FINE, BOLD or SHADE)
     * and the eraser's size (index into SIZES).
     */
    public boolean drawOut, drawIn;
    public int tool = PENCIL, pen = FINE, size = 1;

    /** What the frame last drawn showed: a live run (else the waiting page), and nothing moving (no run start or end in between). */
    public boolean inRun, settled = true;
    /** The page showing in a run (the tab), set by the frame. */
    public String page = "map";

    /** Draw mode for what is showing. */
    public boolean drawing() { return inRun ? drawIn : drawOut; }

    /** The layer key for what is showing: OUT, or the run's tab. */
    public String key() { return inRun ? page : OUT; }

    /**
     * The pencil icon was tapped (onPage: on the waiting page, else in a run). It goes off, Fine, Bold, Shade, off; from the eraser
     * it goes back to the pencil's last mode.
     */
    public void tapDraw(boolean onPage) {
        boolean on = onPage ? drawOut : drawIn;
        if (!on) { on = true; tool = PENCIL; pen = FINE; }
        else if (tool != PENCIL) tool = PENCIL;
        else if (pen < SHADE) pen++;
        else on = false;
        set(onPage, on);
    }

    /** The eraser icon was tapped: it enters draw mode with the eraser, or takes over from the pencil, or (when it is the tool) goes Small, Medium, Large, Small. */
    public void tapErase(boolean onPage) {
        boolean on = onPage ? drawOut : drawIn;
        if (!on) tool = ERASER;
        else if (tool == ERASER) size = (size + 1) % SIZES.length;
        else tool = ERASER;
        set(onPage, true);
    }

    private void set(boolean onPage, boolean on) {
        if (onPage) drawOut = on; else drawIn = on;
        if (!on) end();
    }

    /** Draw mode off out of a run (a page opened over the waiting page). */
    public void leavePage() { drawOut = false; if (!inRun) end(); }

    /** The eraser's diameter now. */
    public int eraserSize() { return SIZES[size]; }

    // ---- the layers ----

    private final Map<String, Layer> layers = new HashMap<>();

    /** A page's layer if anything was drawn on it, else null (nothing to show). */
    public Layer shown(String key) {
        Layer l = layers.get(key);
        return l == null || l.isEmpty() ? null : l;
    }

    private Layer layer(String key) {
        return layers.computeIfAbsent(key, k -> new Layer(!OUT.equals(k)));
    }

    /** The run's layers go (a run ended or a new one began); the waiting page's stays. */
    public void clearRun() {
        layers.keySet().removeIf(k -> !OUT.equals(k));
        drawIn = false;
        if (inRun) end();
    }

    /** The waiting page's strokes go. */
    public void clearOut() {
        Layer l = layers.get(OUT);
        if (l != null) l.clear();
    }

    // ---- the state's side: run ends and the game's restarts ----

    private boolean wasInRun = false;
    private String lastSeed = null, lastSession = null;

    /**
     * What each answer from the mod says (HudView.apply): the `session` id (null from an older mod), whether a run is on and its seed.
     * A different session id than the last seen clears the waiting page's strokes (the first id seen is only noted: an app that
     * has just started has none). A run's end (inRun false after a run) or a different run (seed) clears the run's.
     */
    public void track(String session, boolean inRun, String seed) {
        if (session != null && !session.isEmpty()) {
            if (lastSession != null && !lastSession.equals(session)) clearOut();
            lastSession = session;
        }
        boolean ended = wasInRun && !inRun;
        boolean newRun = inRun && seed != null && (!wasInRun || !seed.equals(lastSeed));
        if (ended) { clearRun(); drawOut = false; }
        else if (newRun) clearRun();
        if (seed != null) lastSeed = seed;
        wasInRun = inRun;
    }

    /** Silence from the mod (HudView.silence): after the grace the run is over and its strokes go; inside it they stay. */
    public void silence(long now, long lastAnswer) {
        if (wasInRun && RunFade.graceOver(now, lastAnswer)) { clearRun(); drawOut = false; wasInRun = false; }
    }

    // ---- touches (HUD points) ----

    private boolean down;
    private int lastX, lastY;
    private float ringX, ringY;
    private Layer target;

    /** The tab icons and the draw and erase icons keep their taps in draw mode: from this x and y down (the tab column's hit boxes). */
    public static boolean onControls(float x, float y) {
        return x >= Math.min(Hud.COL_CX - 75, Hud.PENCIL_LEFT) && y >= Hud.TAB_Y0 - Hud.TAB_STEP / 2f;
    }

    /** A finger went down at (x, y): true if it starts a stroke (draw mode, nothing moving, not on the icons), so it is not a tap. */
    public boolean begin(float x, float y) {
        if (!drawing() || !settled || onControls(x, y)) return false;
        down = true;
        target = layer(key());
        lastX = Math.round(x); lastY = Math.round(y);
        ringX = x; ringY = y;
        apply(lastX, lastY, lastX, lastY);
        return true;
    }

    /** The finger moved to (x, y). */
    public void move(float x, float y) {
        if (!down) return;
        int nx = Math.round(x), ny = Math.round(y);
        if (nx != lastX || ny != lastY) apply(lastX, lastY, nx, ny);
        lastX = nx; lastY = ny;
        ringX = x; ringY = y;
    }

    /** The finger went up or the touch was cancelled. */
    public void end() { down = false; }

    /** A stroke is in progress. */
    public boolean stroking() { return down; }

    private void apply(int x0, int y0, int x1, int y1) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i++) {
            int x = n == 0 ? x0 : Math.round(x0 + (x1 - x0) * (float) i / n), y = n == 0 ? y0 : Math.round(y0 + (y1 - y0) * (float) i / n);
            if (tool == ERASER) target.wipe(x, y, eraserSize()); else target.mark(x, y, pen);
        }
    }

    // ---- drawing ----

    /** Puts a page's strokes on the frame, if it has any. */
    public void paint(Painter p, String key) {
        Layer l = shown(key);
        if (l != null) p.ink(l, Style.INK_1, Style.INK_PALE, Style.INK_4, Style.SHADE_GRAIN);
    }

    /** Whether the eraser's ring shows: the finger is down with the eraser. */
    public boolean ringShown() { return down && tool == ERASER && drawing(); }

    /** For Render: shows the eraser's ring at (x, y) without a touch (nothing is erased). */
    public void previewRing(float x, float y) { down = true; ringX = x; ringY = y; }

    /** The eraser's ring, if shown, at the true size (paintRing). */
    public void paintRing(Painter p) { if (ringShown()) paintRing(p, ringX, ringY, eraserSize()); }

    /**
     * The ring at (cx, cy) for an eraser of diameter d: a 4 point ink ring (its outside at the diameter) with a 4 point pale edge
     * each side, in whole pixels about the corner point (cx, cy).
     */
    public static void paintRing(Painter p, float cxf, float cyf, int d) {
        double r = d / 2.0;
        int cx = Math.round(cxf), cy = Math.round(cyf), R = d / 2 + EDGE;
        for (int y = -R; y < R; y++) {
            int runStart = -R, runCol = 0;
            for (int x = -R; x <= R; x++) {
                int col = x == R ? 0 : band(x + 0.5, y + 0.5, r);
                if (col != runCol) {
                    if (runCol != 0) p.rect(cx + runStart, cy + y, x - runStart, 1, runCol);
                    runStart = x; runCol = col;
                }
            }
        }
    }

    /** The ring's colour at a point's centre (dx, dy from the ring's centre), 0 for none. */
    static int band(double dx, double dy, double r) {
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d > r + EDGE || d <= r - 2 * EDGE) return 0;
        return d <= r && d > r - EDGE ? Style.INK_1 : Style.INK_PALE;
    }
}
