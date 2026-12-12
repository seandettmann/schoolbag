package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * The Notes tab's "Look for" (docs/notes-data.md): for a transformation not yet reached, the items worth
 * looking for, from data/unlocks.json (quality q, unlock a, transformations f, tags t) and data/pools.json.
 * Pure: no drawing. The page passes what it knows (held items, which items have a sprite and are in the
 * collection, as the mod says for a pedestal).
 */
final class LookFor {
    private LookFor() {}

    static final int TAINTED_LOST = 31, KEEPER = 14, TAINTED_KEEPER = 33;
    /** The forms with no items (Adult, Stompy, 15): shown only when started, and with no Look for. */
    static boolean noItemForm(int form) { return form == 11 || form == 13 || form == 15; }

    /** The most items shown; a result with more than this many candidates also sets more. */
    static final int SHOWN = 3;

    /** What the column shows: up to three item ids, best first, and whether more remain (the "+"). */
    static final class Result {
        final List<Integer> ids;
        final boolean more;
        Result(List<Integer> ids, boolean more) { this.ids = ids; this.more = more; }
        static final Result NONE = new Result(Collections.<Integer>emptyList(), false);
    }

    /** How good a pool is to find the item in: treasure and shop 3, boss, library and planetarium 2, devil, angel and curse 1, the secrets 0. */
    static int weight(String pool) {
        switch (pool) {
            case "treasure": case "shop": return 3;
            case "boss": case "library": case "planetarium": return 2;
            case "devil": case "angel": case "curse": return 1;
            default: return 0;
        }
    }

    /**
     * @param unlocks   the unlocks.json table ({"items": {id: {q, a, f, t}}}); unlock state is the `achievements` argument
     * @param pools     the pools.json table (id -> pool names)
     * @param forms     progress per form, or null
     * @param held      the player's item ids
     * @param playerType PlayerType number
     * @param difficulty run.difficulty
     * @param hasSprite the item has a picture in the bundle
     * @param known     the item is in the collection (hidden otherwise)
     */
    static Result of(Json.J unlocks, Json.J pools, int form, int progress, Set<Integer> held, int playerType,
                     int difficulty, IntPredicate hasSprite, IntPredicate known) {
        return of(unlocks, pools, form, progress, held, playerType, difficulty, hasSprite, known, SHOWN);
    }

    /** As above, with the most ids to return (the Notes tab's tapped row lists four). */
    static Result of(Json.J unlocks, Json.J pools, int form, int progress, Set<Integer> held, int playerType,
                     int difficulty, IntPredicate hasSprite, IntPredicate known, int limit) {
        return of(unlocks, pools, form, progress, held, playerType, difficulty, hasSprite, known, limit, null);
    }

    /**
     * As above, hiding what the player has not unlocked: an item with an achievement a is shown only when
     * {@code achievements} has '1' at index a (past its end counts as locked). null (no `progress`, an older mod): nothing is hidden.
     */
    static Result of(Json.J unlocks, Json.J pools, int form, int progress, Set<Integer> held, int playerType,
                     int difficulty, IntPredicate hasSprite, IntPredicate known, int limit, String achievements) {
        if (progress >= 3 || noItemForm(form)) return Result.NONE;
        final List<int[]> found = new ArrayList<>();   // id, score, reach, poolCount
        for (Map.Entry<String, Object> e : unlocks.get("items").map().entrySet()) {
            int id;
            try { id = Integer.parseInt(e.getKey()); } catch (NumberFormatException x) { continue; }
            Json.J u = new Json.J(e.getValue());
            if (!hasForm(u.get("f"), form) || held.contains(id) || !pools.has(String.valueOf(id))) continue;
            if (!hasSprite.test(id) || !known.test(id)) continue;
            if (hasTag(u, "quest")) continue;
            int ach = u.get("a").integer(0);
            if (achievements != null && ach != 0 && !NextGoal.unlocked(achievements, ach)) continue;
            if (playerType == TAINTED_LOST && !hasTag(u, "offensive")) continue;
            if ((playerType == KEEPER || playerType == TAINTED_KEEPER) && hasTag(u, "nokeeper")) continue;
            if (difficulty >= 2 && hasTag(u, "nogreed")) continue;
            int reach = 0, count = 0;
            for (Json.J n : pools.get(String.valueOf(id)).items()) {
                int w = weight(n.str(""));
                reach = Math.max(reach, w);
                if (w >= 1) count++;
            }
            found.add(new int[]{id, u.get("q").integer() + reach, reach, count});
        }
        Collections.sort(found, new Comparator<int[]>() {
            @Override public int compare(int[] a, int[] b) {
                if (a[1] != b[1]) return b[1] - a[1];
                if (a[2] != b[2]) return b[2] - a[2];
                if (a[3] != b[3]) return b[3] - a[3];
                return a[0] - b[0];
            }
        });
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < found.size() && i < limit; i++) ids.add(found.get(i)[0]);
        return new Result(ids, found.size() > limit);
    }

    private static boolean hasForm(Json.J f, int form) {
        for (Json.J x : f.items()) if (x.integer(-1) == form) return true;
        return false;
    }

    private static boolean hasTag(Json.J u, String tag) {
        for (Json.J x : u.get("t").items()) if (tag.equals(x.str(""))) return true;
        return false;
    }
}
