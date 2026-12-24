package io.github.seandettmann.schoolbag.core;

/**
 * T141: the launch fade, in step with Isaac's title screen. From a fresh launch the screen holds the parchment alone on
 * pure black (#000000) until {@link #AFTER_HEARD} after the mod's loading message ({@link LoadListener}), until
 * {@link #FALLBACK} with no message, or until a tap; then the pale wall fades in over {@link #WALL_IN} and the page's
 * drawing and icons over {@link #FRONT_IN}. A later message (Isaac restarted) fades the page back to black (the run
 * transition's way out) and does the same again. Pure (a clock is passed in). Off until {@link #start}.
 */
public final class LaunchFade {
    public static final long AFTER_HEARD = 8_000, FALLBACK = 120_000;
    public static final long WALL_IN = 1500, FRONT_IN = 600;

    private static final int OFF = 0, OUT = 1, HOLD = 2, IN = 3;
    private int phase = OFF;
    private long since;      // when OUT or IN began
    private long deadline;   // when the hold ends (OUT, HOLD)
    private float fromWall, fromFront;   // what OUT leaves from

    /** A fresh launch: black and the parchment, for two minutes at most. */
    public void start(long now) { phase = HOLD; deadline = now + FALLBACK; }

    /** The mod says the game has just loaded it: the fade begins AFTER_HEARD from now, from black. */
    public void heard(long now) {
        if (phase == OFF || phase == IN) {
            fromWall = wallAlpha(now);
            fromFront = frontAlpha(now);
            since = now;
            phase = OUT;
        }
        deadline = now + AFTER_HEARD;
    }

    /** A tap: in the hold it starts the fade at once. */
    public void tap(long now) {
        track(now);
        if (phase == HOLD) { phase = IN; since = now; }
    }

    /** Over, or given up for a run. */
    public void stop() { phase = OFF; }

    /** Call in each frame: moves on to whatever is due. */
    public void track(long now) {
        if (phase == OUT && now - since >= RunFade.OUT_MS) phase = HOLD;
        if (phase == HOLD && now >= deadline) { phase = IN; since = now; }
        if (phase == IN && now - since >= WALL_IN + FRONT_IN) phase = OFF;
    }

    /** The launch fade has the screen: nothing on it takes a tap. */
    public boolean active() { return phase != OFF; }

    /** Black and the parchment alone, waiting. */
    public boolean holding() { return phase == HOLD; }

    /** The pale wall's opacity over the black. */
    public float wallAlpha(long now) {
        if (phase == OFF) return 1f;
        if (phase == IN) return FloorFade.smooth((now - since) / (float) WALL_IN);
        if (phase == HOLD) return 0f;
        return fromWall * (1f - FloorFade.smooth((now - since - RunFade.BLACK_FROM) / (float) (RunFade.OUT_MS - RunFade.BLACK_FROM)));
    }

    /** The opacity of the page's drawing and icons. */
    public float frontAlpha(long now) {
        if (phase == OFF) return 1f;
        if (phase == IN) return FloorFade.smooth((now - since - WALL_IN) / (float) FRONT_IN);
        if (phase == HOLD) return 0f;
        return fromFront * (1f - FloorFade.smooth((now - since) / (float) RunFade.CONTENTS_OUT));
    }

    /** When the next frame is needed: the deadline while holding, soon while fading, never when over. */
    public long wakeAt(long now) {
        return phase == OFF ? Long.MAX_VALUE : phase == HOLD ? deadline : now + 33;
    }
}
