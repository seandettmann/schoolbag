package io.github.seandettmann.schoolbag.core;

/**
 * P2: a hook for timing the cold placement searches (Hud.pairSpot, Switch.tuck, Trinkets.tuck). The app sets sink to log one
 * line a search; with none set (the off-device checks) nothing is read or logged. Android-free.
 */
public final class Timing {
    private Timing() {}

    public interface Sink { void searched(String what, String ids, double ms, String thread); }

    public static volatile Sink sink;

    /** The start mark for a search: 0 with no sink. */
    static long start() { return sink == null ? 0 : System.nanoTime(); }

    /** Report a finished search that began at t0 (from start()). */
    static void done(long t0, String what, String ids) {
        Sink s = sink;
        if (s != null && t0 != 0) s.searched(what, ids, (System.nanoTime() - t0) / 1e6, Thread.currentThread().getName());
    }
}
