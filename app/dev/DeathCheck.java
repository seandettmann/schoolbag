package io.github.seandettmann.schoolbag.core;

/**
 * Checks that the death picture is centred by what shows of it, whatever its size or
 * the empty margin round it: the drawn part's middle lands on the sheet's centre across,
 * and the picture, gap and line together are centred down it.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.DeathCheck
 */
public final class DeathCheck {
    static int failures = 0;

    static void expect(String what, float got, float want) {
        boolean ok = Math.abs(got - want) < 0.01f;
        if (!ok) failures++;
        System.out.printf("%-4s %-58s %s%n", ok ? "ok" : "FAIL", what, ok ? got : got + " (wanted " + want + ")");
    }

    static void check(String name, int[] b, float zoom) {
        float[] at = TabMap.deathLayout(b, zoom);
        float left = at[0] + b[0] * zoom, right = left + b[2] * zoom;
        float top = at[1] + b[1] * zoom, bottom = top + b[3] * zoom;
        float lineInkTop = at[2] + TabMap.DEATH_INK_TOP, lineInkBottom = lineInkTop + TabMap.DEATH_INK_H;
        expect(name + ": drawn part centred across", (left + right) / 2f, TabMap.DEATH_CX);
        expect(name + ": picture and line centred down", (top + lineInkBottom) / 2f, TabMap.DEATH_CY);
        expect(name + ": gap from picture to line", lineInkTop - bottom, TabMap.DEATH_GAP);
    }

    public static void main(String[] a) {
        check("ghost (59 x 96, full box)", new int[]{0, 0, 59, 96}, 3);
        check("wide picture with a margin (120 x 40 at 7, 3)", new int[]{7, 3, 120, 40}, 3);
        check("tall and thin, offset (20 x 150 at 30, 12)", new int[]{30, 12, 20, 150}, 2);
        check("small at a bigger zoom (16 x 16 at 8, 8)", new int[]{8, 8, 16, 16}, 6);
        // the loading-screen drawings: the biggest of 3x and 2x that fits (DEATH_MAX_W x DEATH_MAX_H), the ghost always 3x
        expect("a 56 x 53 drawing (318 high at 6x) is drawn at 4x", TabMap.deathZoom("dr42", new int[]{0, 0, 56, 53}), 4);
        expect("a 43 x 59 drawing (354 high at 6x) is drawn at 4x", TabMap.deathZoom("dr5", new int[]{0, 0, 43, 59}), 4);
        expect("a 37 x 38 drawing is drawn at 6x", TabMap.deathZoom("dr7", new int[]{0, 0, 37, 38}), 6);
        expect("a 68 x 21 drawing (408 wide at 6x) is drawn at 6x", TabMap.deathZoom("dr40", new int[]{0, 0, 68, 21}), 6);
        expect("the old full-size ghost is drawn at 3x", TabMap.deathZoom("ghost", new int[]{0, 0, 59, 96}), 3);
        expect("the half-size ghost is drawn at 6x", TabMap.deathZoom("ghost", new int[]{0, 0, 30, 48}), 6);
        System.out.println(failures == 0 ? "all ok" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
