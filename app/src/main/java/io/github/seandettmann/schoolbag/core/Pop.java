package io.github.seandettmann.schoolbag.core;

/**
 * The tab Pop (T67, minimal since T87): the tab icon just selected stays at its rest zoom while it lights to full
 * brightness and the one that was selected dims, over 4 frames of 50 ms (200 ms). Pure, so it can be checked off the device.
 *
 * The only keyframe is 5 (zoom of the 32 x 32 icon frame; its size at rest), so the icon never grows.
 */
final class Pop {
    private Pop() {}

    static final float[] KEYS = {5};
    static final int FRAMES = 4;
    static final long FRAME_MS = 50, MS = FRAMES * FRAME_MS;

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
