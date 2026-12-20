package io.github.seandettmann.schoolbag.core;

/**
 * T122: the rule for the long-press that opens (and closes) the testing page: a touch that starts on the time line,
 * stays within SLOP view pixels of where it began and is still down HOLD_MS later. Android-free: the view feeds it
 * the touch and asks when the time is up, so the checks run the same rule off the device.
 */
public final class LongPress {
    public static final long HOLD_MS = 600;
    public static final float SLOP = 30;

    private boolean down, armed, fired;
    private float x0, y0;
    private long at;

    /** A touch began at x, y (view pixels) at time t (ms); eligible: it began on the time line. */
    public void down(float x, float y, long t, boolean eligible) {
        down = true; armed = eligible; fired = false;
        x0 = x; y0 = y; at = t;
    }

    /** The finger moved to x, y: wandering SLOP or more from where it began ends the chance. */
    public void move(float x, float y) {
        if (down && Math.hypot(x - x0, y - y0) >= SLOP) armed = false;
    }

    /** True once, when the finger has stayed put for HOLD_MS (asked at time t). */
    public boolean due(long t) {
        if (!down || !armed || fired || t - at < HOLD_MS) return false;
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
