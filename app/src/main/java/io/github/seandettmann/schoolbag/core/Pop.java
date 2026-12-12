package io.github.seandettmann.schoolbag.core;

/**
 * The tab Pop (T67): the tab icon just selected grows a size and settles, over 12 frames of 45 ms, while it lights to
 * full brightness and the one that was selected dims. Pure, so it can be checked off the device.
 *
 * The keyframes are 5, 6, 7, 7, 6, 6, 5 (zoom of the 32 x 32 icon frame; 5 is its size at rest). They are spread over
 * the 12 frames, each held until its turn: frame f shows keyframe floor(f * 7 / 12), so 5, 5, 6, 6, 7, 7, 7, 6, 6, 6, 6, 5.
 */
final class Pop {
    private Pop() {}

    static final float[] KEYS = {5, 6, 7, 7, 6, 6, 5};
    static final int FRAMES = 12;
    static final long FRAME_MS = 45, MS = FRAMES * FRAME_MS;

    /** The icon's zoom this long after it was selected: the rest zoom (KEYS' last) before and after the Pop. */
    static float scale(long sinceMs) {
        if (sinceMs < 0 || sinceMs >= MS) return KEYS[KEYS.length - 1];
        int frame = (int) (sinceMs / FRAME_MS);
        return KEYS[frame * KEYS.length / FRAMES];
    }

    /** How far the light has come, 0 to 1, as the Pop runs; 1 once it is over. */
    static float progress(long sinceMs) {
        return sinceMs < 0 || sinceMs >= MS ? 1f : sinceMs / (float) MS;
    }

    /** The brightness of the icon lighting up (from dim to full) and of the one dimming (from full to dim). */
    static float lighting(float dim, long sinceMs) { return dim + (1 - dim) * progress(sinceMs); }
    static float dimming(float dim, long sinceMs) { return 1 - (1 - dim) * progress(sinceMs); }
}
