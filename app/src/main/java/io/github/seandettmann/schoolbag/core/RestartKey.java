package io.github.seandettmann.schoolbag.core;

/**
 * T173: the R Key on the paused Settings tab: hold it, or its words, for HOLD_MS to restart the run. Nothing is
 * sent if the finger lifts early or slides off, a second finger lands, or the pause ends. The key drops onto its
 * shadow a step at a time while held and comes back up the same way. Android-free: the view feeds it the touch
 * and posts the restart when due() says so.
 *
 * Two clocks: t is the touch's (for the hold's length), now is the drawing's (for the key's movement).
 */
public final class RestartKey {
    public static final long HOLD_MS = 1000;
    static final long STEP_MS = 40;
    static final int STEPS = 3;

    private final LongPress press = new LongPress(HOLD_MS, Float.MAX_VALUE);   // sliding off is the area's edge, not a distance
    /** Where a touch starts a hold (HUD points): the key and its words; null while not drawn. */
    float[] area;
    private boolean touching, held;
    private long changedAt;
    private int from;   // the depth it was let go from
    private int sends;

    /** The key shows, and a restart can be asked for: the paused run's Settings tab, with a mod that can. */
    public static boolean available(Json.J s, Ui ui) {
        return offered(s) && "settings".equals(ui.tab);
    }

    public static boolean offered(Json.J s) {
        return s != null && s.get("inRun").bool() && Hud.pauseScreen(s) && s.get("mod").get("canRestart").bool();
    }

    private boolean on(float x, float y) {
        float[] a = area;
        return a != null && x >= a[0] && x < a[0] + a[2] && y >= a[1] && y < a[1] + a[3];
    }

    /** A touch began at x, y (HUD points); true if it is the key's. */
    public boolean down(float x, float y, long t, long now) {
        if (!on(x, y)) return false;
        press.down(x, y, t, true);
        touching = held = true;
        changedAt = now;
        sends++;   // an earlier hold's refusal is not this one's
        return true;
    }

    /** The finger moved to x, y: off the key and its words ends the hold. */
    public void move(float x, float y, long now) {
        if (touching && !on(x, y)) cancel(now);
    }

    /** The hold is off (slid off, a second finger, the pause over); the touch is still the key's. */
    public void cancel(long now) {
        press.cancel();
        release(now);
    }

    private void release(long now) {
        if (!held) return;
        from = depth(now);
        held = false;
        changedAt = now;
    }

    /** The finger lifted: true if the touch was the key's (so the lift is not also a tap). */
    public boolean up(long now) {
        boolean was = touching;
        touching = false;
        cancel(now);
        return was;
    }

    /**
     * Asked at time t: once per hold, after HOLD_MS, a number above 0 meaning post the restart now; 0 otherwise.
     * available: see available().
     */
    public int due(long t, long now, boolean available) {
        if (!held) return 0;
        if (!available) {
            cancel(now);
            return 0;
        }
        return press.due(t) ? ++sends : 0;
    }

    /** The mod didn't take the restart that due() numbered: the key comes back up. */
    public void failed(int send, long now) {
        if (send == sends) release(now);
    }

    /** How many steps down the key is, 0 to STEPS. */
    int depth(long now) {
        long steps = Math.max(0, now - changedAt) / STEP_MS;
        return (int) (held ? Math.min(STEPS, 1 + steps) : Math.max(0, from - 1 - steps));
    }

    /** True while the key is still on its way down or up. */
    boolean moving(long now) {
        return depth(now) != (held ? STEPS : 0);
    }
}
