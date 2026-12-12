package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * The Notes tab's "Next goal" (docs/notes-data.md, ticket N2): the completion mark worth going for next, from the
 * mod's `progress` (marks and unlocked achievements) and data/unlocks.json (`marks` rows, and what each achievement
 * unlocks). Pure: no drawing, like LookFor. Goal only: nothing from earlier bosses on the route. The "All Marks"
 * rows (every one of the 12 marks needed) are never goals.
 */
final class NextGoal {
    private NextGoal() {}

    /** The 12 marks in the order the tie-break uses (docs/notes-data.md), as `progress.marks` names them. */
    static final String[] MARKS = {"momsHeart", "isaac", "satan", "blueBaby", "lamb", "bossRush", "hush", "megaSatan",
            "delirium", "mother", "beast", "greed"};
    /** The boss's name for each mark: never the mode (a Hard goal says "Mom's Heart", a Greedier goal says "Greed"). */
    static final String[] BOSS = {"Mom's Heart", "Isaac", "Satan", "Blue Baby", "The Lamb", "Boss Rush", "Hush", "Mega Satan",
            "Delirium", "Mother", "The Beast", "Greed"};
    static final int GREED = 11;

    /**
     * Where each mark's 16 x 16 picture starts (x) in the game's completion_widget.png, in MARKS order. Eleven come from
     * the layers of completion_widget.anm2 (Heart 64, Cross 32, UpsideDownCross 48, Polaroid 0, Negative 16, Star 80, Hush 128,
     * MegaSatan 112, Knife 160, DadsNote 176, Greed 144). The anm2 has no layer for Delirium: Sean picked column 192 (Dec 12).
     */
    static final int[] CROP_X = {64, 32, 48, 0, 16, 80, 128, 112, 192, 160, 176, 144};
    /** The rows of that sheet: the black mark (a Normal goal) and the red-outlined one (a Hard or Greedier goal). */
    static final int CROP_BLACK = 112, CROP_RED = 96, CROP_SIZE = 16;
    /** The sheet's name in the bundle's regions.json (the whole 384 x 384 picture as one region). */
    static final String SHEET = "completion_widget";

    /** Two icons at most are shown; a goal with more reports it in Goal.total. */
    static final int SHOWN = 2;

    /** What a goal unlocks: kind 'i' collectible, 't' trinket, 'c' card, 'o' anything else (an achievement id). */
    static final class Unlock {
        final char kind;
        final int id, ach, q;
        Unlock(char kind, int id, int ach, int q) { this.kind = kind; this.id = id; this.ach = ach; this.q = q; }
        @Override public String toString() { return kind + ":" + id; }
    }

    static final class Goal {
        final int mark, d;
        /** The marks the goal still needs, in the row's order (one for a plain goal; two or four for a Tainted group). */
        List<Integer> marks = new ArrayList<>();
        final List<Unlock> unlocks;   // best first, at most SHOWN
        final int total;              // all of them
        Goal(int mark, int d, List<Unlock> unlocks, int total) { this.mark = mark; this.d = d; this.unlocks = unlocks; this.total = total; }
        String boss() { return BOSS[mark]; }
        /** Line 1: the boss names of the missing marks, "A + B" for two, "A, B, C" for more. */
        String title() {
            StringBuilder b = new StringBuilder();
            for (int m : marks) b.append(b.length() == 0 ? "" : marks.size() == 2 ? " + " : ", ").append(BOSS[m]);
            return b.toString();
        }
    }

    /** One answer: a goal, or a special case's text (line 1 and, for "Marks left", line 2). */
    static final class Result {
        final Goal goal;
        final String text, line2;
        Result(Goal goal, String text, String line2) { this.goal = goal; this.text = text; this.line2 = line2; }
    }

    static final String CHALLENGE = "No marks in challenges", UNREADABLE = "Can't read your save's marks",
            DONE = "Every unlock done", COMPLETE = "All marks complete";

    static int markIndex(String name) {
        for (int i = 0; i < MARKS.length; i++) if (MARKS[i].equals(name)) return i;
        return -1;
    }

    /** The mark's picture start (x, y) in the sheet. */
    static int[] crop(int mark, int d) { return new int[]{CROP_X[mark], d >= 2 ? CROP_RED : CROP_BLACK}; }

    /**
     * @param unlocks    data/unlocks.json
     * @param progress   the state's `progress` (may not exist)
     * @param difficulty run.difficulty (0 normal, 1 hard, 2 Greed, 3 Greedier)
     * @param challenge  run.challenge (0 for none)
     */
    static Result of(Json.J unlocks, Json.J progress, int difficulty, int challenge) {
        if (challenge != 0) return new Result(null, CHALLENGE, null);
        if (!progress.exists() || !unlocks.get("marks").exists()) return new Result(null, UNREADABLE, null);
        int character = progress.get("character").integer(-1);
        Json.J marks = progress.get("marks");
        String ach = progress.get("achievements").str("");
        boolean any = false;
        final List<Object[]> found = new ArrayList<>();   // row, first mark, reachable, best, count, marks missing, lowest achievement, unlocks, d, need[0], missing marks
        for (Json.J row : unlocks.get("marks").items()) {
            if (row.get("c").integer(-1) != character) continue;
            any = true;
            List<String> need = new ArrayList<>();
            for (Json.J n : row.get("n").items()) need.add(n.str(""));
            if (need.size() >= MARKS.length) continue;                    // "All Marks": never a goal
            int d = row.get("d").integer(1), first = -1;
            List<Integer> missing = new ArrayList<>();                    // the marks of the group still short, in the row's order
            for (String n : need) if (marks.get(n).integer() < d) { if (first < 0) first = markIndex(n); missing.add(markIndex(n)); }
            if (first < 0) continue;                                      // satisfied
            int best = -1, count = 0, low = Integer.MAX_VALUE;
            List<Unlock> list = new ArrayList<>();
            for (Json.J a : row.get("a").items()) {
                int id = a.integer(-1);
                if (id <= 0 || unlocked(ach, id)) continue;
                list.addAll(things(unlocks, id));
                low = Math.min(low, id);
            }
            if (low == Integer.MAX_VALUE) continue;                       // nothing locked: not pending
            for (Unlock u : list) { count++; if (u.kind == 'i') best = Math.max(best, u.q); }
            boolean greed = need.contains("greed");
            found.add(new Object[]{row, first, reachable(difficulty, greed, d), best, count, missing.size(), low, list, d, markIndex(need.get(0)), missing});
        }
        if (!any) return new Result(null, UNREADABLE, null);
        if (found.isEmpty()) {
            int left = 0;
            for (String n : MARKS) if (marks.get(n).integer() < 2) left++;
            return left == 0 ? new Result(null, COMPLETE, null) : new Result(null, DONE, "Marks left: " + left);
        }
        Collections.sort(found, new Comparator<Object[]>() {
            @Override public int compare(Object[] a, Object[] b) {
                int c = Boolean.compare((Boolean) b[2], (Boolean) a[2]);        // reachable this run first
                if (c != 0) return c;
                for (int k : new int[]{3, 4}) if (n(a, k) != n(b, k)) return n(b, k) - n(a, k);   // best unlock quality, then count: high first
                for (int k : new int[]{5, 8, 9, 6}) if (n(a, k) != n(b, k)) return n(a, k) - n(b, k);   // fewest marks, d low, mark order, lowest achievement id
                return 0;
            }
            private int n(Object[] o, int k) { return (Integer) o[k]; }
        });
        Object[] top = found.get(0);
        @SuppressWarnings("unchecked") List<Unlock> list = (List<Unlock>) top[7];
        Collections.sort(list, new Comparator<Unlock>() {
            @Override public int compare(Unlock a, Unlock b) {
                int ra = a.kind == 'i' ? a.q : -1, rb = b.kind == 'i' ? b.q : -1;
                if (ra != rb) return rb - ra;
                int ka = "itco".indexOf(a.kind), kb = "itco".indexOf(b.kind);
                if (ka != kb) return ka - kb;
                return a.id - b.id;
            }
        });
        int total = list.size();
        Goal g = new Goal((Integer) top[1], (Integer) top[8], new ArrayList<>(list.subList(0, Math.min(SHOWN, total))), total);
        @SuppressWarnings("unchecked") List<Integer> miss = (List<Integer>) top[10];
        g.marks = miss;
        return new Result(g, null, null);
    }

    /** Whether a mark's goal can be finished on this run: Normal runs reach non-Greed Normal marks, Hard runs every non-Greed mark, Greed runs the Greed ones likewise. */
    static boolean reachable(int difficulty, boolean greed, int d) {
        switch (difficulty) {
            case 0: return !greed && d == 1;
            case 1: return !greed;
            case 2: return greed && d == 1;
            default: return greed;
        }
    }

    static boolean unlocked(String achievements, int id) { return id < achievements.length() && achievements.charAt(id) == '1'; }

    /** Everything one achievement unlocks, in no particular order. */
    static List<Unlock> things(Json.J unlocks, int ach) {
        List<Unlock> out = new ArrayList<>();
        for (Map.Entry<String, Object> e : unlocks.get("items").map().entrySet()) {
            Json.J u = new Json.J(e.getValue());
            if (u.get("a").integer() == ach) out.add(new Unlock('i', num(e.getKey()), ach, u.get("q").integer()));
        }
        add(out, 't', unlocks.get("trinkets"), ach);
        add(out, 'c', unlocks.get("cards"), ach);
        if (unlocks.get("others").get(String.valueOf(ach)).exists()) out.add(new Unlock('o', ach, ach, -1));
        return out;
    }

    private static void add(List<Unlock> out, char kind, Json.J table, int ach) {
        for (Map.Entry<String, Object> e : table.map().entrySet())
            if (new Json.J(e.getValue()).integer() == ach) out.add(new Unlock(kind, num(e.getKey()), ach, -1));
    }

    private static int num(String s) { try { return Integer.parseInt(s); } catch (NumberFormatException x) { return -1; } }

    /** An unlock's name in the game's words (marks' "others" are English only, as the table gives them). */
    static String name(Words w, Json.J unlocks, Unlock u) {
        switch (u.kind) {
            case 'i': return w.itemName(u.id);
            case 't': return w.name("trinkets", u.id);
            case 'c': return w.name("cards", u.id);
            default: return unlocks.get("others").get(String.valueOf(u.ach)).str("");
        }
    }
}
