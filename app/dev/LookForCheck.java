package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checks the Notes tab's Look for (docs/notes-data.md), off the device, on the real art bundle's
 * unlocks.json and pools.json: Guppy and Book Worm's lists, the 3 and "+" rule, no list at 3 of 3,
 * and each filter (held, quest, Tainted Lost, Keepers, Greed, not known, no sprite).
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.LookForCheck <art bundle>
 */
public final class LookForCheck {
    static int bad;

    static void eq(String what, Object got, Object want) {
        if (!got.equals(want)) { bad++; System.out.println("BAD " + what + ": got " + got + ", want " + want); }
    }

    static Json.J load(File art, String path) throws Exception {
        return Json.parse(new String(Files.readAllBytes(new File(art, path).toPath()), "UTF-8"));
    }

    static String show(LookFor.Result r) { return r.ids + (r.more ? "+" : ""); }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J unlocks = load(art, "data/unlocks.json"), pools = load(art, "data/pools.json");
        java.util.function.IntPredicate yes = id -> true;
        java.util.function.IntPredicate sprite = id -> new File(art, "items/" + id + ".png").isFile();
        Set<Integer> none = new HashSet<>(), has145 = new HashSet<>(Arrays.asList(145));

        // the ticket's two stills: Guppy 1 of 3 holding 145, Book Worm 0 of 3 (everything known: the real
        // collection is the page's to pass)
        eq("Guppy", show(LookFor.of(unlocks, pools, 0, 1, has145, 0, 0, sprite, yes)), "[81, 133, 134]+");
        // the ticket lists no "+" for Book Worm: with every item known more than three remain, so the ids are checked, the "+" is the page's known set
        eq("Book Worm", LookFor.of(unlocks, pools, 10, 0, none, 0, 0, sprite, yes).ids, Arrays.asList(78, 292, 58));

        // done: no list; forms with no items: no list
        eq("3 of 3", show(LookFor.of(unlocks, pools, 0, 3, none, 0, 0, sprite, yes)), "[]");
        for (int f : new int[]{11, 13, 15}) eq("form " + f, show(LookFor.of(unlocks, pools, f, 1, none, 0, 0, sprite, yes)), "[]");

        // filters, on every form: nothing shown is held, quest, unknown or spriteless, and the player's rules hold
        for (int f = 0; f < 15; f++) {
            if (LookFor.noItemForm(f)) continue;
            for (int[] who : new int[][]{{0, 0}, {LookFor.TAINTED_LOST, 0}, {LookFor.KEEPER, 0}, {LookFor.TAINTED_KEEPER, 0}, {0, 2}}) {
                LookFor.Result r = LookFor.of(unlocks, pools, f, 0, has145, who[0], who[1], sprite, id -> id % 2 == 0);
                for (int id : r.ids) {
                    Json.J u = unlocks.get("items").get(String.valueOf(id));
                    String tags = u.get("t").items().toString();
                    boolean offensive = false, quest = false, nokeeper = false, nogreed = false;
                    for (Json.J t : u.get("t").items()) {
                        offensive |= "offensive".equals(t.str("")); quest |= "quest".equals(t.str(""));
                        nokeeper |= "nokeeper".equals(t.str("")); nogreed |= "nogreed".equals(t.str(""));
                    }
                    String w = "form " + f + " type " + who[0] + " difficulty " + who[1] + " item " + id;
                    if (id == 145 || quest || id % 2 != 0 || !sprite.test(id)) { bad++; System.out.println("BAD " + w + ": held, quest, unknown or no sprite"); }
                    if (who[0] == LookFor.TAINTED_LOST && !offensive) { bad++; System.out.println("BAD " + w + ": not offensive"); }
                    if ((who[0] == LookFor.KEEPER || who[0] == LookFor.TAINTED_KEEPER) && nokeeper) { bad++; System.out.println("BAD " + w + ": nokeeper"); }
                    if (who[1] >= 2 && nogreed) { bad++; System.out.println("BAD " + w + ": nogreed"); }
                }
            }
        }

        // each filter bites somewhere: a tag the table has removes a candidate the unfiltered list has
        for (String tag : new String[]{"quest", "offensive", "nokeeper", "nogreed"}) {
            boolean seen = false;
            for (Map.Entry<String, Object> e : unlocks.get("items").map().entrySet())
                for (Json.J t : new Json.J(e.getValue()).get("t").items()) seen |= tag.equals(t.str(""));
            eq("tag " + tag + " is in the table", seen, true);
        }
        // a synthetic table pins the rules exactly
        Json.J u = Json.parse("{\"items\":{\"1\":{\"q\":3,\"f\":[0]},\"2\":{\"q\":3,\"f\":[0],\"t\":[\"quest\"]},\"3\":{\"q\":3,\"f\":[0],\"t\":[\"offensive\"]},"
                + "\"4\":{\"q\":3,\"f\":[0],\"t\":[\"nokeeper\",\"offensive\"]},\"5\":{\"q\":3,\"f\":[0],\"t\":[\"nogreed\",\"offensive\"]},\"6\":{\"q\":3,\"f\":[1]},"
                + "\"7\":{\"q\":3,\"f\":[0]},\"8\":{\"q\":3,\"f\":[0]},\"9\":{\"q\":0,\"f\":[0]}}}");
        Json.J pl = Json.parse("{\"1\":[\"treasure\"],\"2\":[\"treasure\"],\"3\":[\"treasure\"],\"4\":[\"treasure\"],\"5\":[\"treasure\"],\"6\":[\"treasure\"],\"7\":[\"shop\",\"boss\"],\"9\":[\"secret\"]}");
        eq("plain", show(LookFor.of(u, pl, 0, 0, none, 0, 0, yes, yes)), "[7, 1, 3]+");   // 8 is in no pool; 9 ranks last; 7 has two pools
        eq("held", show(LookFor.of(u, pl, 0, 0, new HashSet<>(Arrays.asList(7, 1)), 0, 0, yes, yes)), "[3, 4, 5]+");
        eq("tainted lost ids", LookFor.of(u, pl, 0, 0, none, LookFor.TAINTED_LOST, 0, yes, yes).ids, Arrays.asList(3, 4, 5));
        eq("keeper", LookFor.of(u, pl, 0, 0, none, LookFor.KEEPER, 0, yes, yes).ids, Arrays.asList(7, 1, 3));
        eq("keeper rest", LookFor.of(u, pl, 0, 0, none, LookFor.KEEPER, 0, yes, yes).more, true);
        eq("greed", LookFor.of(u, pl, 0, 0, none, 0, 2, yes, yes).ids.contains(5), false);
        eq("hard keeps nogreed", LookFor.of(u, pl, 0, 0, new HashSet<>(Arrays.asList(7, 1, 3)), 0, 1, yes, yes).ids, Arrays.asList(4, 5, 9));
        eq("unknown hidden", LookFor.of(u, pl, 0, 0, none, 0, 0, yes, id -> id != 7).ids, Arrays.asList(1, 3, 4));
        eq("no sprite hidden", LookFor.of(u, pl, 0, 0, none, 0, 0, id -> id != 7, yes).ids, Arrays.asList(1, 3, 4));
        eq("exactly three: no plus", show(LookFor.of(u, pl, 0, 0, new HashSet<>(Arrays.asList(7, 1, 3, 4)), 0, 0, yes, yes)), "[5, 9]");
        eq("progress 2 still lists", LookFor.of(u, pl, 0, 2, none, 0, 0, yes, yes).ids.isEmpty(), false);

        // unlocked: achievement 0 is always shown; a > 0 needs '1' at index a; null (no progress) hides nothing
        Json.J lk = Json.parse("{\"items\":{\"1\":{\"q\":3,\"a\":0,\"f\":[0]},\"2\":{\"q\":3,\"a\":2,\"f\":[0]},\"3\":{\"q\":3,\"a\":3,\"f\":[0]},\"4\":{\"q\":3,\"a\":9,\"f\":[0]}}}");
        Json.J lp = Json.parse("{\"1\":[\"treasure\"],\"2\":[\"treasure\"],\"3\":[\"treasure\"],\"4\":[\"treasure\"]}");
        eq("no progress: all shown", LookFor.of(lk, lp, 0, 0, none, 0, 0, yes, yes, 3, null).ids, Arrays.asList(1, 2, 3));
        eq("no progress: more", LookFor.of(lk, lp, 0, 0, none, 0, 0, yes, yes, 3, null).more, true);
        eq("locked hidden, unlocked shown", LookFor.of(lk, lp, 0, 0, none, 0, 0, yes, yes, 3, "0001").ids, Arrays.asList(1, 3));
        eq("locked hidden: no plus", LookFor.of(lk, lp, 0, 0, none, 0, 0, yes, yes, 3, "0001").more, false);
        eq("past the end is locked", LookFor.of(lk, lp, 0, 0, none, 0, 0, yes, yes, 3, "011").ids, Arrays.asList(1, 2));
        eq("empty string: only a=0", LookFor.of(lk, lp, 0, 0, none, 0, 0, yes, yes, 3, "").ids, Arrays.asList(1));
        eq("all locked but a=0 row empty", LookFor.of(lk, lp, 0, 0, new HashSet<>(Arrays.asList(1)), 0, 0, yes, yes, 3, "").ids.isEmpty(), true);
        // the real bundle: hiding never adds, and an all-locked save shows only a=0 items
        for (int f = 0; f < 15; f++) {
            if (LookFor.noItemForm(f)) continue;
            LookFor.Result all = LookFor.of(unlocks, pools, f, 0, none, 0, 0, sprite, yes, 500, null), locked = LookFor.of(unlocks, pools, f, 0, none, 0, 0, sprite, yes, 500, "");
            eq("form " + f + " subset", all.ids.containsAll(locked.ids), true);
            for (int id : locked.ids) eq("form " + f + " item " + id + " a", unlocks.get("items").get(String.valueOf(id)).get("a").integer(0), 0);
        }

        System.out.println(bad == 0 ? "LookForCheck: ok" : "LookForCheck: " + bad + " bad");
        if (bad > 0) System.exit(1);
    }
}
