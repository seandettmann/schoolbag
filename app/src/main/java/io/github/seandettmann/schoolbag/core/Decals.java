package io.github.seandettmann.schoolbag.core;

import java.util.Random;

/**
 * T103: the roll for a floor's ground decals. Once per floor identity (stage, stageType, altPath; the mirror world is the
 * same floor, so going in and coming back keeps the roll); room changes, pauses and redraws keep it. Memory only. Pure,
 * so the off-device checks drive it with a seeded Random.
 */
public final class Decals {
    /** The chance a floor's ground has decals; very sparse and sparse share it equally (thirds with plain). */
    public static float CHANCE = 2f / 3;
    /** How many places each variant stamps. */
    public static final int SPARSE = 46, VERY_SPARSE = 22;

    public float chance = CHANCE;
    private final Random rnd;
    private String id;
    private boolean on;
    private int seed, count = SPARSE;

    public Decals(Random rnd) { this.rnd = rnd; }

    /** The floor's identity for the roll: FloorFade.identity without `mirrored`; null when the state carries none. */
    static String identityOf(Json.J s) {
        Json.J f = s.get("floor");
        if (!f.exists() || !f.get("stage").exists()) return null;
        return f.get("stage").integer() + ":" + f.get("stageType").integer() + ":" + f.get("altPath").bool();
    }

    /** Call with each live state drawn (twice in a frame is fine): rolls again only when the floor's identity changes. */
    public void track(Json.J s) {
        String nid = identityOf(s);
        if (nid == null) return;
        if (!nid.equals(id)) {
            id = nid;
            float roll = rnd.nextFloat();
            on = roll < chance;
            count = roll < chance / 2 ? VERY_SPARSE : SPARSE;
            seed = rnd.nextInt() | 1;
        }
    }

    /** Forget the roll: the next floor seen rolls again (a run starting). */
    public void reset() { id = null; on = false; seed = 0; count = SPARSE; }

    /** Render's: decals on or off with this seed, for any state. */
    public void force(boolean on, int seed) { force(on, seed, SPARSE); }

    public void force(boolean on, int seed, int count) { this.id = "*"; this.on = on; this.seed = seed | 1; this.count = count; }

    /** How many places the rolled floor stamps; read with a non-zero seedFor. */
    public int count() { return count; }

    /** The seed of this state's floor's decals, or 0 for none (not rolled on, or the roll is another floor's). */
    public int seedFor(Json.J s) {
        if (!on || id == null) return 0;
        if (!"*".equals(id) && !id.equals(identityOf(s))) return 0;
        return seed;
    }
}
