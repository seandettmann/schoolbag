package io.github.seandettmann.schoolbag.core;

/**
 * F2: the run start and run end transition between the welcome pages (welcome, between runs, death, win, saved) and
 * the HUD. Pure (a clock is passed in), so the off-device checks drive it.
 *
 * One position u, 0 (the page) to MS (the HUD), moves toward its target at one millisecond a millisecond: forward
 * when a run starts, backward when it ends, so the end is the start run backwards and a run starting (or ending)
 * half way turns round from where it is, never jumping. Every layer is a smoothstep of u:
 *   page contents (logo, line, menu words, doodle)   out over 0 to PAGE_OUT
 *   welcome wall (over the floor's own backdrop)     out over 0 to MS, the floor under it showing through, no black
 *   HUD contents (and its map)                       in over HUD_FROM to MS
 * The parchment is drawn once, fixed, under the page contents and the HUD.
 *
 * The run's end is what Hud.live() says: the mod's state with inRun false, or HudView dropping the state after GRACE of
 * silence (a floor loading keeps the HUD up; the fade starts only when the grace is over). The first call decides the
 * start (a frame drawn with a run already live is a settled HUD, as the checks and an app joining a run draw it).
 */
public final class RunFade {
    public static final long MS = 1050, PAGE_OUT = 300, HUD_FROM = 600;
    /** Silence from the mod kept as the same run (a floor loading): the HUD stays up for this long. */
    public static final long GRACE = 10_000;

    private long u = 0, at = -1;
    private boolean live;
    private Json.J held;   // the last live state, drawn while the HUD fades out

    /** Forget everything: the next call is the first. */
    public void reset() { u = 0; at = -1; live = false; held = null; }

    /** Whether the silence since lastAnswer is long enough that the run has ended (HudView.silence). */
    public static boolean graceOver(long now, long lastAnswer) { return now - lastAnswer > GRACE; }

    /** Call with the state when a run is live (Hud.live), null when not, in each frame (twice in a frame is fine). */
    public void track(Json.J liveState, long now) {
        boolean l = liveState != null;
        if (at < 0) {
            u = l ? MS : 0;
        } else if (now > at) {
            long d = now - at;
            u = live ? Math.min(MS, u + d) : Math.max(0, u - d);
        }
        at = Math.max(at, now);
        live = l;
        if (l) held = liveState;
        else if (u <= 0) held = null;
    }

    /** Position, 0 (page) to MS (HUD), as of the last track. */
    public long position() { return u; }

    /** Nothing is moving: the page alone (not live, at 0) or the HUD alone (live, at MS). */
    public boolean settled() { return live ? u >= MS : u <= 0; }

    /** The state of the run fading out (not live, still showing), else null. */
    public Json.J held() { return !live && u > 0 ? held : null; }

    public boolean running() { return !settled(); }

    public float pageAlpha() { return 1 - FloorFade.smooth(u / (float) PAGE_OUT); }

    /** Opacity of the welcome wall over the floor's own backdrop. */
    public float wallAlpha() { return 1 - FloorFade.smooth(u / (float) MS); }

    public float hudAlpha() { return FloorFade.smooth((u - HUD_FROM) / (float) (MS - HUD_FROM)); }
}
