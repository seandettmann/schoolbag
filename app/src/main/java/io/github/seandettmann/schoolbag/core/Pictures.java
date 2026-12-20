package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The pictures of the welcome page and the death page: which there are, and
 * which comes next. Both pages draw from a pool, dealt like a shuffled deck and
 * kept across restarts (as Isaac's lines are), so every picture shows before any
 * repeats.
 *
 * The welcome pool is the drawings Sean sorted into welcome or both (data/drawings.json); a bundle
 * with no drawings falls back to the loading screen's four little pictures (run, star, face, poop).
 * The death pool is the ghost and the drawings sorted into death or both. A
 * drawing is named dr<N>; its two frames are the regions dr<N>_a and dr<N>_b.
 */
final class Pictures {
    private Pictures() {}

    static final String WELCOME = "welcome", DEATH = "death", GHOST = "ghost";
    static final String[] LITTLE = {"run", "star", "face", "poop"};

    /** A drawing (dr12), as against one of the four little pictures or the ghost. */
    static boolean drawing(String pic) { return pic != null && pic.startsWith("dr"); }

    /**
     * W1: the waiting page's big cut of a drawing (drb<N>_a/_b, on the source-pixel grid: 4 screen px per source pixel
     * keeps the 2.6 px line), or null if the bundle has none (an older art bundle: the small cut, 8x, is used then).
     */
    static String big(Painter p, String pic, String frame) {
        if (!drawing(pic)) return null;
        String name = "drb" + pic.substring(2) + frame;
        return p.size(name) != null ? name : null;
    }

    /** T120: the region of the tan silhouette under a drawing's big cut (drp<N>); it may be missing from an older bundle. */
    static String patch(String pic) { return "drp" + pic.substring(2); }

    /** The region of a picture's frame ("_a" or "_b"). */
    static String region(String pic, String frame) {
        return (drawing(pic) ? pic : GHOST.equals(pic) ? GHOST : "wel_" + pic) + frame;
    }

    private static Painter poolFor;
    private static Map<String, List<String>> pools;

    /** A page's pool (WELCOME or DEATH), in a fixed order; never empty. */
    static List<String> pool(Painter p, String page) {
        if (poolFor != p) {
            poolFor = p;
            pools = new HashMap<>();
            List<String> w = new ArrayList<>(), d = new ArrayList<>();
            Collections.addAll(w, LITTLE);
            d.add(GHOST);
            String raw = p.data("data/drawings.json");
            if (raw != null) {
                try {
                    Map<String, Object> use = Json.parse(raw).get("use").map();
                    List<Integer> nums = new ArrayList<>();
                    for (String k : use.keySet()) nums.add(Integer.parseInt(k));
                    Collections.sort(nums);
                    for (int n : nums) {
                        String name = "dr" + n, u = String.valueOf(use.get(String.valueOf(n)));
                        if (p.size(name + "_a") == null || p.size(name + "_b") == null) continue;
                        if (u.equals("welcome") || u.equals("both")) w.add(name);
                        if (u.equals("death") || u.equals("both")) d.add(name);
                    }
                } catch (Exception ignored) {
                    // a damaged list: the four and the ghost
                }
            }
            // W1: the waiting page shows one big drawing, never the four little pictures (unless the bundle has no drawings)
            if (w.size() > LITTLE.length) w.removeAll(Arrays.asList(LITTLE));
            pools.put(WELCOME, w);
            pools.put(DEATH, d);
        }
        return pools.get(page);
    }

    /** Every page's deck: its shuffled order and how far it's been dealt. */
    static final class Decks {
        private final Map<String, List<String>> order = new HashMap<>();
        private final Map<String, Integer> next = new HashMap<>();
        private final Random rng;

        Decks(Random rng) { this.rng = rng; }

        /**
         * The next picture of a pool, a new shuffle once it has all been dealt (and when the
         * pool is no longer the deck's). With want, that picture: taken out of the cards still
         * to come, or, if it was dealt already in this shuffle, shown again without moving the deck.
         */
        String deal(String page, List<String> pool, String want) {
            List<String> o = order.get(page);
            int at = next.getOrDefault(page, 0);
            if (o == null || at >= o.size() || o.size() != pool.size() || !new HashSet<>(o).equals(new HashSet<>(pool))) {
                o = new ArrayList<>(pool);
                Collections.shuffle(o, rng);
                // a new shuffle doesn't open with the picture just shown
                String last = lastShown.get(page);
                if (o.size() > 1 && o.get(0).equals(last) && want == null) Collections.swap(o, 0, 1 + rng.nextInt(o.size() - 1));
                order.put(page, o);
                at = 0;
            }
            int i = want == null ? at : o.indexOf(want);
            if (i < 0) return want; // not in the pool at all: shown, the deck untouched
            if (i < at) return want;
            String pic = o.remove(i);
            o.add(at, pic);
            next.put(page, at + 1);
            lastShown.put(page, pic);
            return pic;
        }

        private final Map<String, String> lastShown = new HashMap<>();

        /** The decks as a line of text, to keep: page=pic,pic,...:next;... */
        String save() {
            StringBuilder b = new StringBuilder();
            for (Map.Entry<String, List<String>> e : order.entrySet()) {
                if (b.length() > 0) b.append(';');
                b.append(e.getKey()).append('=');
                for (int i = 0; i < e.getValue().size(); i++) b.append(i > 0 ? "," : "").append(e.getValue().get(i));
                b.append(':').append(next.getOrDefault(e.getKey(), 0));
            }
            return b.toString();
        }

        /** Decks kept by save(); a damaged one starts a new shuffle (and one whose pool has changed does when it's next dealt). */
        static Decks load(String s, Random rng) {
            Decks d = new Decks(rng);
            if (s == null || s.isEmpty()) return d;
            for (String part : s.split(";")) {
                try {
                    int eq = part.indexOf('='), colon = part.lastIndexOf(':');
                    String page = part.substring(0, eq);
                    List<String> o = new ArrayList<>();
                    Set<String> seen = new HashSet<>();
                    for (String n : part.substring(eq + 1, colon).split(",")) {
                        if (n.isEmpty() || !seen.add(n)) throw new IllegalArgumentException();
                        o.add(n);
                    }
                    int at = Integer.parseInt(part.substring(colon + 1));
                    if (at < 0 || at > o.size()) throw new IllegalArgumentException();
                    d.order.put(page, o);
                    d.next.put(page, at);
                    if (at > 0) d.lastShown.put(page, o.get(at - 1));
                } catch (Exception ignored) {
                    // that page starts a new shuffle
                }
            }
            return d;
        }
    }
}
