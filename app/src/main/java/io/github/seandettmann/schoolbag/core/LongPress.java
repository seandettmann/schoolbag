package io.github.seandettmann.schoolbag.core;

/**
 * T128: the rule for the long-press that opens the live readings view: a touch that starts on the time line,
 * stays within SLOP view pixels of where it began and is still down HOLD_MS later. Android-free: the view feeds it
 * the touch and asks when the time is up, so the checks run the same rule off the device.
 */
public final class LongPress {
    public static final long HOLD_MS = 600;
    public static final float SLOP = 30;

    private final long hold;
    private final float slop;
    private boolean down, armed, fired;
    private float x0, y0;
    private long at;

    public LongPress() { this(HOLD_MS, SLOP); }

    /** A hold of another length, and how far the finger may wander. */
    LongPress(long holdMs, float slopPx) {
        hold = holdMs;
        slop = slopPx;
    }

    /** A touch began at x, y (view pixels) at time t (ms); eligible: it began on the time line. */
    public void down(float x, float y, long t, boolean eligible) {
        down = true; armed = eligible; fired = false;
        x0 = x; y0 = y; at = t;
    }

    /** The finger moved to x, y: wandering SLOP or more from where it began ends the chance. */
    public void move(float x, float y) {
        if (down && Math.hypot(x - x0, y - y0) >= slop) armed = false;
    }

    /** True once, when the finger has stayed put for HOLD_MS (asked at time t). */
    public boolean due(long t) {
        if (!down || !armed || fired || t - at < hold) return false;
        fired = true;
        return true;
    }

    /** The finger lifted: true when the long-press had already fired (so the lift is not also a tap). */
    public boolean up() {
        boolean was = fired;
        down = armed = fired = false;
        return was;
    }

    public void cancel() { down = armed = fired = false; }
}
