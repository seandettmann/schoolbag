package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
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
 *
 * T155: each layer keeps its strokes (tool, mode or size, points) as well as its pixels, so a two-finger tap in draw mode undoes
 * the last one by drawing the rest again. The history goes when the layer clears; there is no redo.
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
    /** T155, the two-finger tap: both fingers up within TAP_MS of the first going down, neither having moved more than SLOP points. */
    static final long TAP_MS = 300;
    static final float SLOP = 24;

    /** Whether the shade at a point is the lighter grain: a fixed speckle of GRAIN_CELL squares, so going over it changes nothing. */
    static boolean grain(int x, int y) {
        int h = Math.floorDiv(x, GRAIN_CELL) * 73856093 ^ Math.floorDiv(y, GRAIN_CELL) * 19349663;
        h ^= h >>> 13;
        h *= 1540483477;
        h ^= h >>> 15;
        return Math.floorMod(h, 100) < GRAIN_SHARE;
    }

    /** One stroke as it was made, to draw again: the tool, the pencil's mode or the eraser's diameter, and the points passed through. */
    static final class Stroke {
        final int tool, how;
        private int[] xy = new int[16];
        private int n;

        Stroke(int tool, int how) { this.tool = tool; this.how = how; }

        void add(int x, int y) {
            if (n == xy.length) xy = Arrays.copyOf(xy, n * 2);
            xy[n++] = x;
            xy[n++] = y;
        }

        int points() { return n / 2; }
        int x(int i) { return xy[2 * i]; }
        int y(int i) { return xy[2 * i + 1]; }
    }

    /** One page's strokes: a byte a point (0 none, 1 line, 2 the line's pale edge, 3 shade, 4 the shade's grain). */
    public static final class Layer {
        final boolean edge;
        private byte[] px;
        private final List<Stroke> history = new ArrayList<>();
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

        /** How many strokes an undo can take back. */
        public int strokes() { return history.size(); }

        /** Draws the history again from nothing. */
        private void replay() {
            if (px != null) Arrays.fill(px, (byte) 0);
            bx0 = by0 = Integer.MAX_VALUE; bx1 = by1 = -1;
            for (Stroke s : history) {
                segment(s, 0, 0);
                for (int i = 1; i < s.points(); i++) segment(s, i - 1, i);
            }
            dx0 = dy0 = Integer.MAX_VALUE; dx1 = dy1 = -1;
            generation++;
            version++;
        }

        /** Takes the last stroke back, after dropping `discard` (a stroke that is not to count), if either is there. */
        boolean undo(Stroke discard) {
            boolean changed = discard != null && history.remove(discard);
            if (!history.isEmpty()) { history.remove(history.size() - 1); changed = true; }
            if (changed) replay();
            return changed;
        }

        /** Stamps a stroke's way from its point i to its point j (i == j: the one mark), and says whether anything changed. */
        private boolean segment(Stroke s, int i, int j) {
            int x0 = s.x(i), y0 = s.y(i), x1 = s.x(j), y1 = s.y(j);
            int d = s.tool == ERASER ? s.how : WIDTHS[s.how];
            // a wide disc need not be stamped at every point: an edge a fraction of a point out, at a fraction of the work
            int n = (int) Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) / (double) Math.max(1, d / 12));
            boolean changed = false;
            for (int k = 0; k <= n; k++) {
                int x = n == 0 ? x0 : Math.round(x0 + (x1 - x0) * (float) k / n), y = n == 0 ? y0 : Math.round(y0 + (y1 - y0) * (float) k / n);
                changed |= s.tool == ERASER ? wipe(x, y, d) : mark(x, y, s.how);
            }
            return changed;
        }

        void clear() {
            history.clear();
            px = null;
            bx0 = by0 = Integer.MAX_VALUE; bx1 = by1 = -1;
            dx0 = dy0 = Integer.MAX_VALUE; dx1 = dy1 = -1;
            generation++;
            version++;
        }

        /**
         * A hard-edged disc of diameter d about the corner point (cx, cy): the points whose centres are within d / 2 of it. STROKE
         * goes over anything, HALO over nothing or shade, SHADED over nothing only (with its grain), and NONE clears. True if any point
         * changed.
         */
        private boolean disc(int cx, int cy, int d, byte code) {
            boolean erase = code == NONE;
            double r = d / 2.0;
            int x0 = W, x1 = -1, y0 = H, y1 = -1;
            boolean changed = false;
            for (int y = Math.max(0, cy - d / 2); y <= Math.min(H - 1, cy + d / 2 - 1); y++) {
                double dy = y + 0.5 - cy;
                double half = Math.sqrt(Math.max(0, r * r - dy * dy));
                int xa = Math.max(0, (int) Math.ceil(cx - half - 0.5)), xb = Math.min(W - 1, (int) Math.floor(cx + half - 0.5));
                if (xa > xb) continue;
                if (px == null) { if (erase) return false; px = new byte[W * H]; }
                for (int x = xa; x <= xb; x++) {
                    int i = y * W + x;
                    byte was = px[i];
                    if (erase || code == STROKE) px[i] = code;
                    else if (code == HALO) { if (was != STROKE) px[i] = HALO; }
                    else if (was == NONE) px[i] = grain(x, y) ? GRAIN : SHADED;
                    changed |= px[i] != was;
                }
                x0 = Math.min(x0, xa); x1 = Math.max(x1, xb); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
            }
            if (x1 < 0) return false;
            if (!erase) { bx0 = Math.min(bx0, x0); by0 = Math.min(by0, y0); bx1 = Math.max(bx1, x1); by1 = Math.max(by1, y1); }
            dx0 = Math.min(dx0, x0); dy0 = Math.min(dy0, y0); dx1 = Math.max(dx1, x1); dy1 = Math.max(dy1, y1);
            version++;
            return changed;
        }

        /** The pencil's mark at a point in a mode: shade, or the pale edge (not over a line) and then the line over it. */
        private boolean mark(int x, int y, int mode) {
            int d = WIDTHS[mode];
            if (mode == SHADE) return disc(x, y, d, SHADED);
            boolean changed = edge && disc(x, y, d + 2 * EDGE, HALO);
            return disc(x, y, d, STROKE) | changed;
        }

        private boolean wipe(int x, int y, int d) { return disc(x, y, d, NONE); }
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

    private boolean down, recorded;
    private int lastX, lastY;
    private float ringX, ringY, downX, downY, secondX, secondY;
    private Layer target;
    private Stroke stroke;
    /** T155: the gesture so far: the first finger has stayed put, and a second one is down that may make it a two-finger tap. */
    private boolean still, pair;

    /** The tab icons and the draw and erase icons keep their taps in draw mode: from this x and y down (the tab column's hit boxes). */
    public static boolean onControls(float x, float y) {
        return x >= Math.min(Hud.COL_CX - 75, Hud.PENCIL_LEFT) && y >= Hud.TAB_Y0 - Hud.TAB_STEP / 2f;
    }

    /** A finger went down at (x, y): true if it starts a stroke (draw mode, nothing moving, not on the icons), so it is not a tap. */
    public boolean begin(float x, float y) {
        stroke = null;
        pair = false;
        if (!drawing() || !settled || onControls(x, y)) return false;
        down = true;
        still = true;
        recorded = false;
        target = layer(key());
        stroke = new Stroke(tool, tool == ERASER ? eraserSize() : pen);
        lastX = Math.round(x); lastY = Math.round(y);
        downX = ringX = x; downY = ringY = y;
        add(lastX, lastY);
        return true;
    }

    /** The finger moved to (x, y). */
    public void move(float x, float y) {
        if (!down) return;
        if (Math.hypot(x - downX, y - downY) > SLOP) still = pair = false;
        int nx = Math.round(x), ny = Math.round(y);
        if (nx != lastX || ny != lastY) add(nx, ny);
        lastX = nx; lastY = ny;
        ringX = x; ringY = y;
    }

    /** The finger went up or the touch was cancelled. */
    public void end() { down = false; }

    /** A stroke is in progress. */
    public boolean stroking() { return down; }

    /** Adds a point to the stroke and draws the way to it; the stroke counts (for undo) once it has changed something. */
    private void add(int x, int y) {
        stroke.add(x, y);
        int j = stroke.points() - 1;
        if (target.segment(stroke, Math.max(0, j - 1), j) && !recorded) {
            target.history.add(stroke);
            recorded = true;
        }
    }

    // ---- T155: the two-finger tap ----

    /**
     * A second finger went down at (x, y), sinceFirst ms after the first. It can make a two-finger tap if it is early, off the
     * icons, and the first finger is still down and has not gone anywhere: a finger coming to rest during a long stroke does not.
     */
    public void second(float x, float y, long sinceFirst) {
        pair = down && still && sinceFirst <= TAP_MS && !onControls(x, y);
        secondX = x; secondY = y;
    }

    public void secondMove(float x, float y) {
        if (pair && Math.hypot(x - secondX, y - secondY) > SLOP) pair = false;
    }

    /** A third finger, or a cancelled touch: no tap. */
    public void noTap() { pair = false; }

    /**
     * The last finger went up, sinceFirst ms after the first went down. True if that made a two-finger tap: the line the first
     * finger started is dropped, and the last stroke on the page showing is taken back.
     */
    public boolean release(long sinceFirst) {
        boolean tap = pair && sinceFirst <= TAP_MS && drawing() && target != null && target == layers.get(key());
        pair = false;
        down = false;
        if (tap) target.undo(recorded ? stroke : null);
        stroke = null;
        return tap;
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
