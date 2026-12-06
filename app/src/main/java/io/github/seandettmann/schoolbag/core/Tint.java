package io.github.seandettmann.schoolbag.core;

/**
 * Recolours a grey sprite of three tones, as the Map tab's rooms are: the black outline, the lit
 * fill and the darker shade band along the fill's top and left edge. Plain arithmetic on pixels,
 * shared by both painters and checked off the device (MapMarksCheck).
 */
public final class Tint {
    private Tint() {}

    /**
     * `px` (ARGB) with black pixels in `outline`, the sprite's lighter tone in `fill` and its darker
     * tone in `shade`; see-through pixels stay as they are. The lighter and darker tone are told
     * apart by which side of the sprite's own middle tone a pixel lies on. A sprite of one tone
     * is all fill. Returns a new array.
     */
    public static int[] map(int[] px, int outline, int fill, int shade) {
        int lo = 256, hi = -1;
        for (int c : px) {
            int l = tone(c);
            if ((c >>> 24) == 0 || l == 0) continue;
            lo = Math.min(lo, l);
            hi = Math.max(hi, l);
        }
        int[] out = new int[px.length];
        for (int i = 0; i < px.length; i++) {
            int c = px[i], a = c >>> 24, l = tone(c);
            if (a == 0) { out[i] = c; continue; }
            int to = l == 0 ? outline : (l * 2 >= lo + hi ? fill : shade);
            out[i] = (Math.round((to >>> 24) * a / 255f) << 24) | (to & 0xFFFFFF);
        }
        return out;
    }

    // the brightest channel: 0 only for black
    private static int tone(int c) { return Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)); }
}
