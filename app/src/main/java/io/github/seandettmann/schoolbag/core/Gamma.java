package io.github.seandettmann.schoolbag.core;

/**
 * The game's gamma setting (Options.Gamma, 0.5 to 1.5; the menu shows 50 to 150), which the game applies to
 * the whole frame as {@code out = in ^ (1 / g)} on each of red, green and blue (0 to 1). The app draws its
 * frame as usual and then runs it through this curve, so the bottom screen shows what the game would show
 * (T24 measured the formula, T26 applies it). At 1.0 the curve is the identity and nothing is done.
 *
 * One lookup table of 256 entries is built when the value changes; a change under {@link #STEP} is ignored.
 * No Android and no AWT here: the callers hand over pixels as int arrays.
 */
public final class Gamma {
    /** Changes smaller than this are ignored (the menu moves in steps of 0.01). */
    public static final float STEP = 0.005f;
    public static final float MIN = 0.5f, MAX = 1.5f;

    private float value = 1f;
    private int[] lut; // null while the curve is the identity

    /** One channel through the curve: round(255 * (v / 255) ^ (1 / g)). */
    public static int curve(int v, double g) {
        return (int) Math.round(255 * Math.pow(v / 255.0, 1 / g));
    }

    /** What a state's value means: 1.0 (no change) when missing or not a usable number. */
    public static float clean(double g) {
        if (!(g >= MIN * 0.5 && g <= MAX * 2)) return 1f; // NaN, zero, negative or absurd
        return (float) Math.max(MIN, Math.min(MAX, g));
    }

    /** Takes the game's gamma. True when the curve changed (so the frame needs drawing again). */
    public boolean set(double g) {
        float v = clean(g);
        if (Math.abs(v - value) < STEP) return false;
        boolean wasActive = lut != null;
        value = v;
        if (Math.abs(v - 1f) < STEP) {
            value = 1f;
            lut = null;
            return wasActive;
        }
        int[] t = new int[256];
        for (int i = 0; i < 256; i++) t[i] = curve(i, v);
        lut = t;
        return true;
    }

    /** True when the frame needs the curve (the value is not 1.0). */
    public boolean active() { return lut != null; }

    public float value() { return value; }

    /** The curve applied to the first n pixels (ARGB, not premultiplied) in place; alpha stays. Does nothing at 1.0. */
    public void apply(int[] px, int n) {
        int[] t = lut;
        if (t == null) return;
        for (int i = 0; i < n; i++) {
            int c = px[i];
            px[i] = (c >>> 24) << 24 | t[c >> 16 & 255] << 16 | t[c >> 8 & 255] << 8 | t[c & 255];
        }
    }
}
