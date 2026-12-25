package io.github.seandettmann.schoolbag.core;

/**
 * F1: the floor-change fade of the Map tab, and the in-place crossfade of the map's Curse of the Lost block. Pure (a
 * clock is passed in), so the off-device checks drive it.
 *
 * A floor change is a change of the floor's identity (stage, stageType, mirrored, altPath), never of the map's
 * contents. Over MS the old map fades out until OUT, then the new one fades in (smoothstep both), while the floor's
 * backdrop crossfades over the whole MS (HudView.drawFloor). The first state after a reset (app start, a run
 * starting) is not a floor change. When the curse hides or shows the map with no floor change, the two blocks
 * crossfade over MS instead (old out as the new comes in).
 */
public final class FloorFade {
    public static final long MS = 600, OUT = 250;

    private String id;
    private Json.J map;      // the map of the last state seen
    private Json.J oldMap;   // the map that is fading out
    private Json.J floor, oldFloor;   // the floor each map belongs to (its icons depend on it)
    private long since = -1;
    private boolean place;   // an in-place crossfade (no floor change), not the sequential one

    /** Forget everything: the next state is the first (app start, a run starting or ending). */
    public void reset() { id = null; map = null; oldMap = null; floor = null; oldFloor = null; since = -1; place = false; }

    /** The floor's identity in a state, or null when the state doesn't carry one. */
    public static String identity(Json.J s) {
        String floor = floorId(s);
        return floor == null ? null : floor + ":" + s.get("map").get("mirrored").bool();
    }

    /** The same without the side of the mirror (T154: each side keeps its drawings for the whole floor). */
    static String floorId(Json.J s) {
        Json.J f = s.get("floor");
        if (!f.exists() || !f.get("stage").exists()) return null;
        return f.get("stage").integer() + ":" + f.get("stageType").integer() + ":" + f.get("altPath").bool();
    }

    /** Call with each state drawn (twice in a frame is fine). */
    public void track(Json.J s, long now) {
        String nid = identity(s);
        Json.J nmap = s.get("map");
        if (nid == null) return;
        if (id != null && !id.equals(nid)) {
            oldMap = map;
            oldFloor = floor;
            since = now;
            place = false;
        } else if (id != null && map != null && map.get("hidden").bool() != nmap.get("hidden").bool()) {
            oldMap = map;
            oldFloor = floor;
            since = now;
            place = true;
        }
        id = nid;
        map = nmap;
        floor = s.get("floor");
    }

    private long t(long now) { return since < 0 ? Long.MAX_VALUE : now - since; }

    /** A fade is running (the frame must be drawn again). */
    public boolean fading(long now) { return oldMap != null && t(now) < MS; }

    /** A floor change fade (not the in-place one) is running: the backdrop uses MS too. */
    public boolean floorFading(long now) { return fading(now) && !place; }

    public Json.J oldMap() { return oldMap; }

    public Json.J oldFloor() { return oldFloor; }

    static float smooth(float x) {
        if (x <= 0) return 0;
        if (x >= 1) return 1;
        return x * x * (3 - 2 * x);
    }

    /** Opacity of the map fading out (0 when none runs). */
    public float oldAlpha(long now) {
        if (!fading(now)) return 0f;
        long t = t(now);
        return place ? 1 - smooth(t / (float) MS) : 1 - smooth(t / (float) OUT);
    }

    /** Opacity of the current map: 1 when no fade runs. */
    public float newAlpha(long now) {
        if (!fading(now)) return 1f;
        long t = t(now);
        return place ? smooth(t / (float) MS) : smooth((t - OUT) / (float) (MS - OUT));
    }
}
