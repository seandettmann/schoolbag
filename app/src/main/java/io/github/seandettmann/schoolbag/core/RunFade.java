package io.github.seandettmann.schoolbag.core;

/**
 * F2 and W3: the run start and run end transition between the waiting pages (welcome, between runs, death, win, saved) and
 * the HUD, over the empty parchment on pure black (#000000, the OLED off), which a run start holds on until its data is in. Pure (a clock is passed in),
 * so the off-device checks drive it.
 *
 * One clock t, in ms since the transition began, and three legs (every fade a smoothstep):
 *   out   0 to OUT_MS      what was showing leaves: its contents out over 0 to CONTENTS_OUT, its backdrop eased to black
 *                          over BLACK_FROM to OUT_MS
 *   hold  OUT_MS on        only while a starting run's data is missing: the parchment alone over black
 *   in    from the release the next state arrives: its backdrop over BACK_IN, then its contents over FRONT_IN
 * Run start (from the page): page contents and tab icons out, the welcome wall to black; then the run's floor in from black,
 * then the HUD. Run end (from the HUD): the HUD out, the run's floor to black; then the welcome wall in, then the page and
 * its icons last. The parchment is drawn once, fixed, under the contents and never fades.
 *
 * The next state is ready when the run it shows has its floor and room (what the floor's look and the HUD need), or at
 * once when it is the page, and the page has no hold. There is no minimum hold either way (Sean, Dec 21): a start waits for its data, but never past HOLD_MAX from the black (a state that never gets its data still comes back, as
 * a HUD without its floor, as before W3). The 10 s grace is the caller's: HudView keeps the run live through a floor loading, so RunFade
 * only ever sees a run end after GRACE of silence (or the mod's inRun false), and a game returning inside the grace
 * never starts a hold. A run coming back after the hold has begun is the next state of that hold (it waits for its data
 * like any other).
 *
 * The first call decides the start (a frame drawn with a run already live is a settled HUD, as the checks and an app
 * joining a run draw it).
 */
public final class RunFade {
    /** Contents (the page and its tab icons, or the HUD) leave over this long from the start. */
    public static final long CONTENTS_OUT = 300;
    /** The backdrop eases to black from BLACK_FROM to OUT_MS; the hold starts at OUT_MS. */
    public static final long BLACK_FROM = 200, OUT_MS = 800;
    /** Coming back: the backdrop over BACK_IN, then the contents over FRONT_IN (the HUD, or the page and its icons). */
    public static final long BACK_IN = 600, FRONT_IN = 400;
    /** The whole way back. */
    public static final long IN_MS = BACK_IN + FRONT_IN;
    /** The hold never lasts longer than this from the black, data or not. */
    public static final long HOLD_MAX = 8000;
    /** The latest the way back can begin, on the transition's clock. */
    public static final long HOLD_CAP = OUT_MS + HOLD_MAX;
    /** Silence from the mod kept as the same run (a floor loading): the HUD stays up for this long. */
    public static final long GRACE = 10_000;
    /** While the hold waits for data nobody asks for a redraw but the data's own arrival; this is the backstop. */
    static final long WAIT_POLL = 250;

    private boolean side;          // what is on screen (settled) or what is leaving (moving): true the HUD, false the page
    private boolean moving;
    private long t;                // ms since the transition began
    private long release = -1;     // t when the way back began, -1 while out or holding
    private boolean to;            // the side coming (set at the release)
    private long at = -1;
    private boolean live, ready;
    /** The mod says a run is loading: black, waiting for it, with no state yet. Set by HudView. */
    public boolean loading;
    private boolean bare;          // loading with no state at the last call: nothing to come back to yet
    private Json.J held;           // the last live state, drawn while the HUD fades out and the floor goes black

    /** Forget everything: the next call is the first. */
    public void reset() { side = false; moving = false; t = 0; release = -1; to = false; at = -1; live = false; ready = false; held = null; loading = false; bare = false; }

    /**
     * T141: a run arrives while the launch fade holds: carry on as a run start already at its black hold, so the way
     * back begins as soon as the data is in.
     */
    public void fromBlack(long now) { side = false; moving = true; t = OUT_MS; release = -1; to = false; at = now; held = null; }

    /** Whether the silence since lastAnswer is long enough that the run has ended (HudView.silence). */
    public static boolean graceOver(long now, long lastAnswer) { return now - lastAnswer > GRACE; }

    /** A run's state has what its floor and HUD need: the room's type and the floor's stage. */
    public static boolean dataIn(Json.J s) {
        return s != null && s.get("room").get("type").exists() && s.get("floor").get("stage").exists();
    }

    /** Call with the state when a run is live (Hud.live), null when not, in each frame (twice in a frame is fine). */
    public void track(Json.J liveState, long now) {
        boolean l = liveState != null || loading;
        if (at < 0) {
            side = l;
        } else if (now > at) {
            advance(now - at);
        }
        at = Math.max(at, now);
        live = l;
        bare = l && liveState == null;
        ready = !l || dataIn(liveState);
        if (l) held = liveState;
        if (!moving && live != side) { moving = true; t = 0; release = -1; }
        if (moving && release < 0 && t >= OUT_MS && (ready || (t >= HOLD_CAP && !bare))) { release = t; to = live; }
        if (!moving && !side && !live) held = null;
    }

    /**
     * The game over screen may stop the mod answering. A mod that says when a run is left (over UDP) is
     * waited for, however long, so that silence there isn't taken as the run's end.
     */
    public static boolean waitsForExit(Json.J s, boolean udp) {
        return udp && s != null && s.get("inRun").bool() && s.get("death").get("gameOver").bool()
                && s.get("mod").get("saysExit").bool();
    }

    private void advance(long d) {
        if (!moving) return;
        long before = t;
        t += d;
        // the hold's minimum ran out (or the data came, at the last call) inside this step: the way back begins exactly then
        if (release < 0 && t >= OUT_MS) {
            if (ready) { release = Math.max(before, OUT_MS); to = live; }
            else if (t >= HOLD_CAP && !bare) { release = Math.max(before, HOLD_CAP); to = live; }   // the data never came: back as it is
        }
        if (release >= 0 && t - release >= IN_MS) {
            moving = false;
            side = to;
            t = 0;
            release = -1;
            if (!side) held = null;
        }
    }

    /** Nothing is moving: the page alone (not live) or the HUD alone (live). */
    public boolean settled() { return !moving; }

    public boolean running() { return moving; }

    /** The transition's clock, ms since it began (0 when settled). */
    public long elapsed() { return moving ? t : 0; }

    /** Out leg done, the way back not begun: the parchment alone on black. */
    public boolean holding() { return moving && t >= OUT_MS && release < 0; }

    /** The transition's clock when the way back began, or -1 (out, or holding). */
    public long releasedAt() { return moving ? release : -1; }

    /** The state of the run fading out or hidden under the black (not live, still moving), else null. */
    public Json.J held() { return !live && moving ? held : null; }

    // ---- the layers ----

    private float back() { return FloorFade.smooth((t - release) / (float) BACK_IN); }

    private float front() { return FloorFade.smooth((t - release - BACK_IN) / (float) FRONT_IN); }

    private float sink() { return FloorFade.smooth((t - BLACK_FROM) / (float) (OUT_MS - BLACK_FROM)); }

    /** Opacity of the page's contents and its tab icons. */
    public float pageAlpha() {
        if (!moving) return side ? 0f : 1f;
        if (release >= 0) return to ? 0f : front();
        return side ? 0f : 1f - FloorFade.smooth(t / (float) CONTENTS_OUT);
    }

    /** Opacity of the HUD's contents. */
    public float hudAlpha() {
        if (!moving) return side ? 1f : 0f;
        if (release >= 0) return to ? front() : 0f;
        return side ? 1f - FloorFade.smooth(t / (float) CONTENTS_OUT) : 0f;
    }

    /** Opacity of the welcome wall, over the black. */
    public float wallAlpha() {
        if (!moving) return side ? 0f : 1f;
        if (release >= 0) return to ? 0f : back();
        return side ? 0f : 1f - sink();
    }

    /** Opacity of the black over the run's own floor (settled: none; the wall or the HUD's floor shows as it is). */
    public float blackAlpha() {
        if (!moving) return 0f;
        if (release >= 0) return to ? 1f - back() : 1f;
        return side ? sink() : 1f;
    }

    /**
     * When the next frame is needed, absolute ms: soon while a leg fades; at the end of the hold's minimum while it
     * holds; a slow backstop while it waits for data (whose arrival redraws anyway); Long.MAX_VALUE when settled.
     */
    public long wakeAt(long now) {
        if (!moving) return Long.MAX_VALUE;
        if (release >= 0 || t < OUT_MS) return now + 33;
        return now + (bare ? WAIT_POLL : Math.max(1, Math.min(WAIT_POLL, HOLD_CAP - t)));
    }
}
