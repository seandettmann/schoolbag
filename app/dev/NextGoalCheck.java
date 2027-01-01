package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Ticket N2: the Notes tab's Next goal (NextGoal, TabNotes), off the device, on the real art bundle's unlocks.json and
 * strings: the goal for a given save (Isaac's Mega Satan with two icons, Hard Mom's Heart's red mark and Lost Baby), no
 * "All Marks" goal ever, the ranking (Normal against Hard against Greed runs, then each tie-break), every special case's text,
 * every goal's names fitting their room, and the drawn block's places against the picked mock-ups, the tap states (tap, tap
 * again, tap elsewhere), and that the page opens at rest.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.NextGoalCheck <art bundle> [<state.json>]
 *
 * Without a state.json (from tools/mock_server.py) the drawn block is skipped. The art bundle must hold data/unlocks.json, strings/en.json and data/items.json. A bundle without the completion-widget
 * region (the sheet the marks are cut from) skips the mark's drawn position, and says so.
 */
public final class NextGoalCheck {
    private static int bad;
    private static String STATE = "";   // a mock state.json (tools/mock_server.py), for the drawn block

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    private static Json.J load(File art, String path) throws Exception {
        return Json.parse(new String(Files.readAllBytes(new File(art, path).toPath()), "UTF-8"));
    }

    static final String[] K = NextGoal.MARKS;

    /** A `progress` for a character: every achievement unlocked but those of the rows still pending (or only of the rows named, as "need/d"). */
    private static Json.J progress(Json.J unlocks, int character, Map<String, Integer> marks, String... lockOnly) {
        StringBuilder a = new StringBuilder("0");
        for (int i = 1; i < 700; i++) a.append('1');
        char[] ach = a.toString().toCharArray();
        for (Json.J r : unlocks.get("marks").items()) {
            if (r.get("c").integer() != character || r.get("n").items().size() >= 12) continue;
            boolean pending = false;
            StringBuilder need = new StringBuilder();
            for (Json.J n : r.get("n").items()) {
                if (marks.getOrDefault(n.str(), 0) < r.get("d").integer()) pending = true;
                need.append(need.length() > 0 ? "+" : "").append(n.str());
            }
            boolean lock = lockOnly.length == 0 ? pending : java.util.Arrays.asList(lockOnly).contains(need + "/" + r.get("d").integer());
            if (lock) for (Json.J x : r.get("a").items()) ach[x.integer()] = '0';
        }
        StringBuilder m = new StringBuilder();
        for (String k : K) m.append(m.length() > 0 ? "," : "").append('"').append(k).append("\":").append(marks.getOrDefault(k, 0));
        return Json.parse("{\"character\":" + character + ",\"marks\":{" + m + "},\"achievements\":\"" + new String(ach) + "\"}");
    }

    private static Map<String, Integer> marks(Object... kv) {
        Map<String, Integer> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], (Integer) kv[i + 1]);
        return m;
    }

    private static Map<String, Integer> all(int v) {
        Map<String, Integer> m = new HashMap<>();
        for (String k : K) m.put(k, v);
        return m;
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        if (a.length > 1) STATE = a[1];
        Json.J unlocks = load(art, "data/unlocks.json"), items = load(art, "data/items.json");
        Map<String, String> words = new HashMap<>();
        for (Map.Entry<String, Object> e : load(art, "strings/en.json").map().entrySet()) words.put(e.getKey(), (String) e.getValue());
        Words w = new Words(words, items);
        logic(unlocks, w);
        synthetic();
        rooms(art, unlocks, items);
        drawn(art, unlocks, w);
        System.out.println(bad == 0 ? "NextGoalCheck: all passed" : "NextGoalCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    // ------------------------------------------------------------------ the real table

    private static void logic(Json.J unlocks, Words w) {
        // the ticket's first still: Isaac with Mom's Heart and Isaac done on Normal and Satan Normal: Mega Satan, Mega Blast and Cry Baby
        NextGoal.Result r = NextGoal.of(unlocks, progress(unlocks, 0, marks("momsHeart", 1, "isaac", 1, "satan", 1)), 0, 0);
        ok(r.goal != null && r.goal.boss().equals("Mega Satan") && r.goal.d == 1 && r.goal.unlocks.size() == 2, "Isaac, Mom's Heart, Isaac and Satan done: Mega Satan with two unlocks: " + (r.goal == null ? r.text : r.goal.unlocks));
        if (r.goal != null && r.goal.unlocks.size() == 2) {
            ok(r.goal.unlocks.get(0).kind == 'i' && r.goal.unlocks.get(0).id == 441 && NextGoal.name(w, unlocks, r.goal.unlocks.get(0)).equals("Mega Blast"), "best first: Mega Blast");
            ok(r.goal.unlocks.get(1).kind == 'o' && NextGoal.name(w, unlocks, r.goal.unlocks.get(1)).equals("Cry Baby"), "then Cry Baby (not a collectible)");
        }
        // Hard Mom's Heart: the red mark, the boss's name alone, the Lost Baby icon
        r = NextGoal.of(unlocks, progress(unlocks, 0, marks("momsHeart", 1), "momsHeart/2"), 0, 0);
        ok(r.goal != null && r.goal.mark == 0 && r.goal.d == 2 && r.goal.boss().equals("Mom's Heart") && NextGoal.crop(0, 2)[1] == 96 && NextGoal.crop(0, 1)[1] == 112, "Hard Mom's Heart: label Mom's Heart, the red row (y 96) of the sheet, the black row (y 112) for Normal");
        ok(r.goal != null && r.goal.unlocks.size() == 1 && NextGoal.name(w, unlocks, r.goal.unlocks.get(0)).equals("Lost Baby"), "Hard Mom's Heart unlocks Lost Baby");
        // one unlock: Isaac's Tears
        r = NextGoal.of(unlocks, progress(unlocks, 0, marks("momsHeart", 1), "isaac/1"), 0, 0);
        ok(r.goal != null && r.goal.boss().equals("Isaac") && r.goal.unlocks.size() == 1 && NextGoal.name(w, unlocks, r.goal.unlocks.get(0)).equals("Isaac's Tears"), "Isaac: Isaac's Tears alone");
        // a fresh Isaac: a goal, never an "All Marks" one
        r = NextGoal.of(unlocks, progress(unlocks, 0, marks()), 0, 0);
        ok(r.goal != null && r.goal.d == 1 && r.goal.mark != NextGoal.GREED, "fresh Isaac on a Normal run: a Normal, non-Greed goal: " + (r.goal == null ? r.text : r.goal.boss()));

        // every character, from nothing to every mark: a goal or a special case, at most two icons, never more than the table gives
        int most = 0, goals = 0, one = 0, two = 0;
        boolean never12 = true, names = true;
        for (int c = 0; c <= 40; c++) {
            boolean has = false;
            for (Json.J row : unlocks.get("marks").items()) has |= row.get("c").integer() == c;
            if (!has) continue;
            for (int run = 0; run < 4; run++) {
                r = NextGoal.of(unlocks, progress(unlocks, c, marks()), run, 0);
                if (r.goal == null) { ok(false, "character " + c + " fresh has no goal: " + r.text); continue; }
                goals++;
                most = Math.max(most, r.goal.total);
                if (run == 0) { if (r.goal.unlocks.size() == 1) one++; else two++; }
                for (NextGoal.Unlock u : r.goal.unlocks) names &= !NextGoal.name(w, unlocks, u).isEmpty();
            }
        }
        ok(goals > 0 && most <= NextGoal.SHOWN, "every character: a goal with at most " + NextGoal.SHOWN + " unlocks (the most is " + most + "; one " + one + ", two " + two + " on Normal fresh saves)");
        ok(names, "every shown unlock has a name");
        // "All Marks" rows: none is ever the goal. Count how many rows the table has, and check the shape of what is chosen
        int allRows = 0;
        for (Json.J row : unlocks.get("marks").items()) if (row.get("n").items().size() >= 12) allRows++;
        ok(allRows > 0, "the table does have All Marks rows (" + allRows + "), which are dropped");
        for (int c = 0; c <= 40; c++) {
            for (Json.J row : unlocks.get("marks").items()) {
                if (row.get("c").integer() != c || row.get("n").items().size() < 12) continue;
                // only the All Marks row pending: no goal
                Json.J p = progress(unlocks, c, all(1));
                NextGoal.Result x = NextGoal.of(unlocks, p, 0, 0);
                if (x.goal != null && x.goal.d == 2 && x.goal.mark >= 0 && x.goal.unlocks.size() > 0) {
                    for (NextGoal.Unlock u : x.goal.unlocks) never12 &= !(u.ach == 636 || u.ach == 547);
                }
            }
        }
        ok(never12, "Mega Mush's and Death Certificate's achievements (All Marks, Hard) are never a goal's unlock");
        // every special case
        ok(NextGoal.of(unlocks, progress(unlocks, 0, marks()), 0, 5).text.equals("No marks in challenges"), "a challenge: No marks in challenges (first, even with progress)");
        ok(NextGoal.of(unlocks, Json.J.NONE, 0, 5).text.equals("No marks in challenges"), "a challenge without progress says the challenge's line");
        ok(NextGoal.of(unlocks, Json.J.NONE, 0, 0).text.equals("Can't read your save's marks"), "no progress: Can't read your save's marks");
        ok(NextGoal.of(unlocks, progress(unlocks, 99, marks()), 0, 0).text.equals("Can't read your save's marks"), "no goals for the character (modded): Can't read your save's marks");
        Map<String, Integer> left = all(2);
        left.put("momsHeart", 1);
        r = NextGoal.of(unlocks, progress(unlocks, 0, left, "none/0"), 0, 0);
        ok(r.goal == null && r.text.equals("Every unlock done") && "Marks left: 1".equals(r.line2), "nothing pending: Every unlock done, Marks left: 1");
        r = NextGoal.of(unlocks, progress(unlocks, 0, all(2), "none/0"), 0, 0);
        ok(r.goal == null && r.text.equals("All marks complete") && r.line2 == null, "all 12 marks at 2: All marks complete");
        Map<String, Integer> hardOnly = all(2);
        hardOnly.put("greed", 1);
        hardOnly.put("beast", 0);
        r = NextGoal.of(unlocks, progress(unlocks, 0, hardOnly, "none/0"), 0, 0);
        ok(r.goal == null && "Marks left: 2".equals(r.line2), "Marks left counts every mark below 2: " + r.line2);
    }

    // ------------------------------------------------------------------ a small table that pins the rules

    private static void synthetic() {
        // items 1..4: qualities 1, 4, 3, 4; achievements 11..18; marks rows for character 0
        Json.J t = Json.parse("{\"items\":{"
                + "\"1\":{\"q\":1,\"a\":11},\"2\":{\"q\":4,\"a\":12},\"3\":{\"q\":3,\"a\":13},\"4\":{\"q\":4,\"a\":14},\"5\":{\"q\":2,\"a\":15},\"6\":{\"q\":2,\"a\":16},\"7\":{\"q\":2,\"a\":17},\"8\":{\"q\":2,\"a\":18},"
                + "\"9\":{\"q\":2,\"a\":18}},\"trinkets\":{},\"cards\":{},\"characters\":{},\"others\":{},\"marks\":["
                + "{\"c\":0,\"n\":[\"isaac\"],\"d\":1,\"a\":[11]},"                       // Normal, q1
                + "{\"c\":0,\"n\":[\"satan\"],\"d\":2,\"a\":[12]},"                        // Hard, q4
                + "{\"c\":0,\"n\":[\"greed\"],\"d\":1,\"a\":[13]},"                        // Greed, q3
                + "{\"c\":0,\"n\":[\"greed\"],\"d\":2,\"a\":[14]}]}");
        Json.J p = Json.parse("{\"character\":0,\"marks\":{},\"achievements\":\"0\"}");
        String[] want = {"Isaac", "Satan", "Greed", "Greed"};
        int[] wantD = {1, 2, 1, 2};
        for (int run = 0; run < 4; run++) {
            NextGoal.Result r = NextGoal.of(t, p, run, 0);
            ok(r.goal != null && r.goal.boss().equals(want[run]) && r.goal.d == wantD[run], "run difficulty " + run + " ranks " + want[run] + " (d " + wantD[run] + ") first: " + (r.goal == null ? r.text : r.goal.boss() + " d" + r.goal.d));
        }
        // a Hard goal on a Normal run falls back behind a reachable one, whatever it unlocks
        Json.J q = Json.parse("{\"character\":0,\"marks\":{\"isaac\":1},\"achievements\":\"0\"}");
        NextGoal.Result r = NextGoal.of(t, q, 0, 0);
        ok(r.goal != null && r.goal.boss().equals("Satan") && r.goal.d == 2, "with the Normal goal done, the Hard one (red mark) is still offered on a Normal run");
        // tie-breaks: quality, count, fewest marks, d low, mark order, lowest achievement id
        Json.J tie = Json.parse("{\"items\":{\"1\":{\"q\":2,\"a\":21},\"2\":{\"q\":2,\"a\":22},\"3\":{\"q\":2,\"a\":22},\"4\":{\"q\":2,\"a\":23},\"5\":{\"q\":2,\"a\":24},\"6\":{\"q\":2,\"a\":25},\"7\":{\"q\":2,\"a\":26}},"
                + "\"trinkets\":{},\"cards\":{},\"characters\":{},\"others\":{},\"marks\":["
                + "{\"c\":0,\"n\":[\"lamb\"],\"d\":1,\"a\":[21]},{\"c\":0,\"n\":[\"satan\"],\"d\":1,\"a\":[22]}]}");
        r = NextGoal.of(tie, p, 0, 0);
        ok(r.goal != null && r.goal.boss().equals("Satan") && r.goal.total == 2, "equal quality: the goal that unlocks more");
        Json.J t2 = Json.parse("{\"items\":{\"1\":{\"q\":2,\"a\":21},\"2\":{\"q\":2,\"a\":22},\"3\":{\"q\":2,\"a\":23},\"4\":{\"q\":2,\"a\":24}},\"trinkets\":{},\"cards\":{},\"characters\":{},\"others\":{},\"marks\":["
                + "{\"c\":0,\"n\":[\"lamb\",\"isaac\"],\"d\":1,\"a\":[21]},{\"c\":0,\"n\":[\"satan\"],\"d\":1,\"a\":[22]},{\"c\":0,\"n\":[\"hush\"],\"d\":1,\"a\":[23]},{\"c\":0,\"n\":[\"blueBaby\"],\"d\":1,\"a\":[24]}]}");
        r = NextGoal.of(t2, p, 0, 0);
        ok(r.goal != null && r.goal.boss().equals("Satan"), "then fewer marks needed, then the mark order (Satan before Blue Baby, Hush): " + (r.goal == null ? r.text : r.goal.boss()));
        Json.J t3 = Json.parse("{\"items\":{\"1\":{\"q\":2,\"a\":30},\"2\":{\"q\":2,\"a\":31}},\"trinkets\":{},\"cards\":{},\"characters\":{},\"others\":{},\"marks\":["
                + "{\"c\":0,\"n\":[\"satan\"],\"d\":1,\"a\":[31]},{\"c\":0,\"n\":[\"satan\"],\"d\":2,\"a\":[30]}]}");
        r = NextGoal.of(t3, p, 1, 0);
        ok(r.goal != null && r.goal.d == 1, "then d low first (a Hard run ranks Normal and Hard together)");
        Json.J t4 = Json.parse("{\"items\":{\"1\":{\"q\":2,\"a\":41},\"2\":{\"q\":2,\"a\":40}},\"trinkets\":{},\"cards\":{},\"characters\":{},\"others\":{},\"marks\":["
                + "{\"c\":0,\"n\":[\"satan\"],\"d\":1,\"a\":[41]},{\"c\":0,\"n\":[\"satan\"],\"d\":1,\"a\":[40]}]}");
        r = NextGoal.of(t4, p, 0, 0);
        ok(r.goal != null && r.goal.unlocks.get(0).ach == 40, "last, the lowest achievement id");
        // a row whose achievements are all unlocked is not pending; a satisfied row neither; a multi-mark row shows its first missing mark
        Json.J t5 = Json.parse("{\"items\":{\"1\":{\"q\":3,\"a\":1}},\"trinkets\":{},\"cards\":{},\"characters\":{},\"others\":{},\"marks\":["
                + "{\"c\":0,\"n\":[\"isaac\",\"lamb\"],\"d\":1,\"a\":[1]}]}");
        r = NextGoal.of(t5, Json.parse("{\"character\":0,\"marks\":{\"isaac\":1},\"achievements\":\"00\"}"), 0, 0);
        ok(r.goal != null && r.goal.boss().equals("The Lamb"), "a multi-mark row shows its first mark still missing");
        r = NextGoal.of(t5, Json.parse("{\"character\":0,\"marks\":{},\"achievements\":\"01\"}"), 0, 0);
        ok(r.goal == null && r.text.equals("Every unlock done"), "a row whose achievements are all unlocked is not pending");
        // more than two unlocks: the best two, and the total
        Json.J t6 = Json.parse("{\"items\":{\"1\":{\"q\":1,\"a\":5},\"2\":{\"q\":4,\"a\":5},\"3\":{\"q\":3,\"a\":5}},\"trinkets\":{\"9\":5},\"cards\":{},\"characters\":{},\"others\":{},\"marks\":[{\"c\":0,\"n\":[\"isaac\"],\"d\":1,\"a\":[5]}]}");
        r = NextGoal.of(t6, Json.parse("{\"character\":0,\"marks\":{},\"achievements\":\"0\"}"), 0, 0);
        ok(r.goal != null && r.goal.total == 4 && r.goal.unlocks.size() == 2 && r.goal.unlocks.get(0).id == 2 && r.goal.unlocks.get(1).id == 3, "more than two: the best two (items by quality), total 4 reported");
    }

    // ------------------------------------------------------------------ names that fit

    static final String[] LANGS = {"en", "en christmas", "de", "es", "fr", "ru", "ja", "ko", "zh"};

    /** Whether a name can be cut at a space into two lines that both fit at the smaller size. */
    private static boolean splits(Painter p, String s, float room) {
        for (int i = s.indexOf(' '); i >= 0; i = s.indexOf(' ', i + 1))
            if (TabNotes.fitsSmall(p, s.substring(0, i), room) && TabNotes.fitsSmall(p, s.substring(i + 1), room)) return true;
        return false;
    }

    /** T186: every goal title and unlock name in every language, drawn and measured, at rest and tapped. */
    private static void rooms(File art, Json.J unlocks, Json.J items) throws Exception {
        if (!new File(STATE).isFile()) return;
        Rec p = new Rec(art);
        Json.J state = Json.parse(new String(Files.readAllBytes(new File(STATE).toPath()), "UTF-8"));
        Set<String> over = new TreeSet<>(), titles = new TreeSet<>(), wrapped = new TreeSet<>(), omitted = new TreeSet<>();
        int cases = 0, pairs = 0, pairsFull = 0;
        Set<String> noFit = new TreeSet<>();   // tapped Japanese and Chinese names no cut at a space can fit (T186 reports them)
        for (String lang : LANGS) {
            Map<String, String> words = new HashMap<>();
            for (Map.Entry<String, Object> e : load(art, "strings/" + lang.split(" ")[0] + ".json").map().entrySet()) words.put(e.getKey(), (String) e.getValue());
            Words w = new Words(words, items);
            w.christmas(lang.endsWith("christmas"));
            for (Json.J row : unlocks.get("marks").items()) {
                List<String> need = new ArrayList<>();
                for (Json.J n : row.get("n").items()) need.add(n.str(""));
                if (need.size() >= 12) continue;
                int d = row.get("d").integer(), c = row.get("c").integer(), achs = row.get("a").items().size();
                // the row's achievements all locked, and each alone (the others already unlocked)
                for (int only = achs > 1 ? 0 : -1; only < achs; only++) for (int subset = 1; subset < 1 << need.size(); subset++) {
                    Map<String, Integer> mk = all(2);
                    List<String> missing = new ArrayList<>();
                    for (int i = 0; i < need.size(); i++) if ((subset & 1 << i) != 0) { mk.put(need.get(i), 0); missing.add(need.get(i)); }
                    char[] ach = new char[700];
                    Arrays.fill(ach, '1');
                    for (int i = 0; i < achs; i++) if (only < 0 || i == only) ach[row.get("a").items().get(i).integer()] = '0';
                    Json.J pr = progress(unlocks, c, mk);
                    ((Map<String, Object>) pr.raw()).put("achievements", new String(ach));
                    NextGoal.Result r = NextGoal.of(unlocks, pr, 1, 0);
                    if (r.goal == null || r.goal.marks.size() != missing.size() || r.goal.d != d) continue;
                    ((Map<String, Object>) state.raw()).put("progress", pr.raw());
                    int n = r.goal.unlocks.size();
                    float end = n == 2 ? TabNotes.G_END_TWO : TabNotes.G_END_ONE;
                    String title = r.goal.title();
                    boolean omit = false;
                    for (int tap = -1; tap < n; tap++) {
                        if (tap >= 0 && n == 1 && !omit) break;
                        Ui ui = new Ui(); ui.firstDone = true; ui.tab = "notes"; ui.goalTap = tap;
                        p.clear();
                        Hud.draw(p, state, ui, w, 1000);
                        cases++;
                        float nameX = p.nameX();
                        String line2 = p.line(nameX, 856, 54) + p.line(nameX, 862, 38), line3 = p.line(nameX, 900, 38);
                        float right = p.right();
                        String what = lang + " " + title + " / " + (tap < 0 ? line2 : line2 + " " + line3);
                        if (right > end + 0.5f) {
                            if (tap >= 0 && (lang.equals("ja") || lang.equals("zh")) && !splits(p, NextGoal.name(w, unlocks, r.goal.unlocks.get(tap)), end - nameX))
                                noFit.add(lang + " " + title + " / " + NextGoal.name(w, unlocks, r.goal.unlocks.get(tap)) + " (" + Math.round(right - end) + " over)");
                            else over.add(what + " (" + Math.round(right - end) + " over)");
                        }
                        if (tap < 0 && !line3.isEmpty()) over.add("third line at rest: " + what);
                        if (tap < 0 && n == 1) { omit = line2.equals("Unlocks:"); if (omit) omitted.add(lang + " " + NextGoal.name(w, unlocks, r.goal.unlocks.get(0))); }
                        if (tap >= 0) {
                            String name = NextGoal.name(w, unlocks, r.goal.unlocks.get(tap));
                            if (!(line3.isEmpty() ? line2.equals(name) : (line2 + " " + line3).equals(name))) over.add("tapped name wrong: " + what);
                            if (!line3.isEmpty()) wrapped.add(lang + " " + name);
                        }
                    }
                    if (missing.size() > 2 && (title.contains("Blue Baby") || title.contains("The Lamb"))) titles.add(title);
                    if (missing.size() == 2) { pairs++; if (title.equals(NextGoal.BOSS[r.goal.marks.get(0)] + " + " + NextGoal.BOSS[r.goal.marks.get(1)])) pairsFull++; }
                }
            }
        }
        System.out.println("    " + cases + " drawings; one-unlock names left out at rest: " + omitted.size() + "; tapped names on two lines: " + wrapped);
        for (String o : over) System.out.println("    OVER " + o);
        System.out.println("    cannot fit at a space (" + noFit.size() + "): " + noFit);
        ok(cases > 0 && over.isEmpty(), "every goal title and unlock name, in all eight languages, stays inside its room in the state it is shown in (" + over.size() + " do not)");
        ok(titles.isEmpty(), "titles with three or more bosses say ??? and Lamb: " + titles);
        ok(pairs > 0 && pairs == pairsFull, "pairs keep the full names (" + pairsFull + " of " + pairs + ")");
    }

    // ------------------------------------------------------------------ the drawn block

    private static final class Rec extends LineCheck.Sizes {
        final List<float[]> pics = new ArrayList<>();      // id, x, y, zoom, alpha (items), kind in picKinds
        final List<String> picKinds = new ArrayList<>();
        final List<Object[]> parts = new ArrayList<>();    // region, sx, sy, sw, sh, x, y, zoom, alpha
        final List<Object[]> sprites = new ArrayList<>();  // region, x, y, zoom, alpha
        final List<Object[]> texts = new ArrayList<>();    // string, x, baseline, size

        Rec(File art) throws Exception { super(art); small = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, new File(art, Face.SMALL.file)); }

        private final java.awt.Font small;
        /** A letter the game's font lacks (Japanese, Korean, Chinese) is drawn by the device's own font: count it a full em wide. */
        @Override public float width(Face face, float size, String s) {
            if (face == Face.SMALL && s.length() == 1 && !small.canDisplay(s.charAt(0))) return size;
            return super.width(face, size, s);
        }

        void clear() { pics.clear(); picKinds.clear(); parts.clear(); sprites.clear(); texts.clear(); }

        /** Whether a text is one of the goal block's title or line letters. */
        private boolean goalText(Object[] t) {
            for (float[] l : new float[][]{{812, 54}, {812, 38}, {856, 54}, {862, 38}, {900, 38}})
                if (Math.abs((Float) t[2] - Face.SMALL.baseline(l[0], l[1], l[1])) < 0.5f && Math.abs((Float) t[3] - l[1]) < 0.01f) return true;
            return false;
        }
        /** Where the goal's title and lines start, and where they end. */
        float nameX() {
            float x = Float.MAX_VALUE;
            for (Object[] t : texts) if (goalText(t)) x = Math.min(x, (Float) t[1]);
            return x;
        }
        float right() {
            float r = 0;
            for (Object[] t : texts) if (goalText(t)) r = Math.max(r, (Float) t[1] + width(Face.SMALL, (Float) t[3], (String) t[0]));
            return r;
        }

        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
            pics.add(new float[]{id, x, y, zoom, alpha}); picKinds.add(kind); return true;
        }
        @Override public int[] pictureBounds(String kind, int id) { return new int[]{0, 0, 32, 32}; }
        @Override public void spritePart(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {
            parts.add(new Object[]{region, sx, sy, sw, sh, x, y, zoom, alpha});
        }
        @Override public void sprite(String region, float x, float y, float zoom, float alpha) { sprites.add(new Object[]{region, x, y, zoom, alpha}); }
        @Override public int[] regionBounds(String region) { int[] s = size(region); return s == null ? null : new int[]{0, 0, s[0], s[1]}; }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) { texts.add(new Object[]{s, x, baseline, size}); }

        /** The last part drawn from the completion sheet, or null. */
        Object[] mark() {
            Object[] m = null;
            for (Object[] q : parts) if (NextGoal.SHEET.equals(q[0])) m = q;
            return m;
        }

        /** The text drawn at (x, top) in a line box of `size` at the font size, or null. */
        String at(float x, float top, float size) {
            for (Object[] t : texts) {
                if (Math.abs((Float) t[1] - x) > 0.5f) continue;
                float base = Face.SMALL.baseline(top, size, size);
                if (Math.abs((Float) t[2] - base) < 0.5f && Math.abs((Float) t[3] - size) < 0.01f) return (String) t[0];
            }
            return null;
        }
        /** Everything drawn at one top: the letters of a spaced string are separate calls, so join them. */
        String line(float x0, float top, float size) {
            StringBuilder b = new StringBuilder();
            float base = Face.SMALL.baseline(top, size, size);
            for (Object[] t : texts) if (Math.abs((Float) t[2] - base) < 0.5f && Math.abs((Float) t[3] - size) < 0.01f && (Float) t[1] >= x0 - 0.5f) b.append((String) t[0]);
            return b.toString();
        }
    }

    @SuppressWarnings("unchecked")
    private static Json.J stateWith(File art, Json.J progress, int challenge, int difficulty) throws Exception {
        Json.J state = Json.parse(new String(Files.readAllBytes(new File(STATE).toPath()), "UTF-8"));
        Map<String, Object> top = (Map<String, Object>) state.raw();
        if (progress != null) top.put("progress", progress.raw());
        ((Map<String, Object>) state.get("run").raw()).put("challenge", Double.valueOf(challenge));
        ((Map<String, Object>) state.get("run").raw()).put("difficulty", Double.valueOf(difficulty));
        return state;
    }

    private static Rec draw(File art, Json.J state, Ui ui, Words w) throws Exception {
        Rec p = new Rec(art);
        ui.tab = "notes";
        ui.hits.clear();
        Hud.draw(p, state, ui, w, 1000);
        return p;
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) <= 3; }   // the ticket's tolerance (3 px)

    private static float[] icon(Rec p, String kind, int id) {
        for (int i = 0; i < p.pics.size(); i++) if (p.picKinds.get(i).equals(kind) && (int) p.pics.get(i)[0] == id && p.pics.get(i)[2] == TabNotes.G_ICON_Y) return p.pics.get(i);
        return null;
    }

    private static void drawn(File art, Json.J unlocks, Words w) throws Exception {
        if (!new File(STATE).isFile()) { System.out.println("skip the drawn block (no ../nextgoal_state.json beside the bundle: a mock state with a notes tab)"); return; }
        boolean widget = new LineCheck.Sizes(art).size(NextGoal.SHEET) != null;
        if (!widget) System.out.println("    the bundle has no region " + NextGoal.SHEET + ": the mark's drawn place is not checked");
        // Mega Satan: two icons, at rest
        Json.J mega = progress(unlocks, 0, marks("momsHeart", 1, "isaac", 1, "satan", 1));
        Json.J state = stateWith(art, mega, 0, 0);
        Ui ui = new Ui(); ui.firstDone = true;
        Rec p = draw(art, state, ui, w);
        ok("Next goal".equals(p.line(348, 764, 54).substring(0, Math.min(9, p.line(348, 764, 54).length()))) || p.line(348, 764, 54).startsWith("Next goal"), "label \"Next goal\" at (348, 764), 3x: " + p.line(348, 764, 54));
        ok(p.line(438, 812, 54).equals("Mega Satan"), "the boss name at (438, 812), 3x: " + p.line(438, 812, 54));
        ok(p.line(438, 856, 54).equals("Unlocks:"), "line 2 with two unlocks reads \"Unlocks:\" at (438, 856): " + p.line(438, 856, 54));
        if (widget) {
            Object[] m = p.mark();
            ok(m != null && ((String) m[0]).equals(NextGoal.SHEET) && near((Float) m[5], 348) && near((Float) m[6], 820) && (Float) m[7] == 4f && (Integer) m[1] == 112 && (Integer) m[2] == 112, "the Mega Satan mark (sheet x 112, black row y 112) at (348, 820), 4x");
        }
        float[] left = icon(p, "items", 441), right = icon(p, "unlocks", 205);
        ok(left != null && near(left[1], 726) && left[3] == 3 && left[4] == 1f, "best unlock (Mega Blast) in the left slot, x 726, y 798, 3x");
        ok(right != null && near(right[1], 834) && right[3] == 3 && right[4] == 1f, "Cry Baby (unlocks/205.png) in the right slot, x 834, y 798, 3x");
        // the tap: the right icon, the left icon, again, elsewhere
        ok(ui.tap(834 + 40, 798 + 40) && ui.goalTap == 1, "tapping the right icon taps it");
        p = draw(art, state, ui, w);
        left = icon(p, "items", 441); right = icon(p, "unlocks", 205);
        ok(left != null && left[4] == 0.4f && right[4] == 1f && near(left[1], 726) && near(right[1], 834) && left[3] == 3 && right[3] == 3, "the other fades to 40%, no icon moves or shrinks");
        ok(p.line(438, 856, 54).equals("Cry Baby") && p.line(438, 856, 54).length() == 8, "line 2 is the tapped unlock's name, no pools: " + p.line(438, 856, 54));
        ok(ui.tap(726 + 40, 798 + 40) && ui.goalTap == 0, "tapping the other icon moves the tap");
        p = draw(art, state, ui, w);
        ok(p.line(438, 856, 54).equals("Mega Blast"), "its name: " + p.line(438, 856, 54));
        ok(ui.tap(726 + 40, 798 + 40) && ui.goalTap == -1, "tapping the same icon again returns to rest");
        p = draw(art, state, ui, w);
        ui.tap(834 + 40, 798 + 40);
        p = draw(art, state, ui, w);
        ok(ui.tap(400, 300) && ui.goalTap == -1, "a tap anywhere else returns to rest");
        // N2b: the taps stay as the player left them across a tab change (icon or swipe), and clear when a new run starts (HudView calls restNotes)
        ui.goalTap = 1;
        ui.tab = "notes";
        ui.selectTab("items");
        ui.selectTab("notes");
        ok(ui.goalTap == 1, "switching to another tab and back (icon) keeps the tap");
        ui.stepTab(-1);
        ui.stepTab(1);
        ok(ui.tab.equals("notes") && ui.goalTap == 1, "switching away and back (swipe) keeps the tap");
        ui.selectTab("items");
        p = draw(art, state, ui, w);   // drawn on another tab: nothing here to validate against
        ui.selectTab("notes");
        p = draw(art, state, ui, w);
        ok(ui.goalTap == 1 && p.line(438, 856, 54).equals("Cry Baby"), "back on Notes the tapped unlock is still tapped and named");
        ui.restNotes();
        ok(ui.goalTap == -1, "a new run (HudView's new seed) clears the tap via Ui.restNotes");
        // a tap whose unlock is gone (another goal with one unlock) is dropped
        ui.goalTap = 1;
        draw(art, stateWith(art, progress(unlocks, 0, marks("momsHeart", 1), "isaac/1"), 0, 0), ui, w);
        ok(ui.goalTap == -1, "a tapped unlock that the goal no longer has rests the block");

        // N2c: no separate Black Judas: achievement 108 is Judas' Shadow's, and no "108" unlock exists anywhere
        boolean any108 = false;
        for (NextGoal.Unlock u : NextGoal.things(unlocks, 108)) any108 |= u.kind == 'o';
        ok(!any108 && !unlocks.get("others").get("108").exists() && !new File(art, "unlocks/108.png").exists(), "no Black Judas entry: nothing in others, no unlocks/108.png");
        NextGoal.Result jr = NextGoal.of(unlocks, progress(unlocks, 3, marks(), "bossRush/1"), 0, 0);
        ok(jr.goal != null && jr.goal.unlocks.size() == 1 && jr.goal.unlocks.get(0).kind == 'i' && jr.goal.unlocks.get(0).id == 311, "Judas' Boss Rush goal shows Judas' Shadow only: " + (jr.goal == null ? jr.text : jr.goal.unlocks));
        // the two goals that unlock a character: icon (unlocks/<achievement>.png) and name, no question tile
        Object[][] chars = {{7, "greed/1", 199, "Lilith", "Azazel"}, {8, "momsHeart/2", 404, "Bethany", "Lazarus"}};
        for (Object[] c : chars) {
            Map<String, Integer> mk = marks();
            if (((String) c[1]).startsWith("momsHeart")) mk.put("momsHeart", 1);
            Json.J pr = progress(unlocks, (Integer) c[0], mk, (String) c[1]);
            NextGoal.Result r = NextGoal.of(unlocks, pr, ((String) c[1]).startsWith("greed") ? 2 : 0, 0);
            boolean has = false;
            if (r.goal != null) for (NextGoal.Unlock u : r.goal.unlocks) has |= u.kind == 'o' && u.ach == (Integer) c[2] && NextGoal.name(w, unlocks, u).equals(c[3]);
            ok(has, c[4] + "'s goal lists " + c[3] + " (achievement " + c[2] + ") as an unlock with its name: " + (r.goal == null ? r.text : r.goal.unlocks));
            Rec rp = draw(art, stateWith(art, pr, 0, ((String) c[1]).startsWith("greed") ? 2 : 0), new Ui(), w);
            ok(icon(rp, "unlocks", (Integer) c[2]) != null && rp.sprites.stream().noneMatch(q -> "c_question".equals(q[0])), c[3] + " is drawn from unlocks/" + c[2] + ".png, no c_question tile");
            ok(new File(art, "unlocks/" + c[2] + ".png").isFile(), "unlocks/" + c[2] + ".png is in the bundle");
        }

        // N2c: grouped goals (Tainted Isaac, character 21): two marks at 3x, four at 2x, 6 apart, centred on the 64 px slot; names joined, one icon
        Json.J two = progress(unlocks, 21, marks(), "bossRush+hush/1");
        NextGoal.Result gr = NextGoal.of(unlocks, two, 0, 0);
        ok(gr.goal != null && gr.goal.marks.size() == 2 && gr.goal.title().equals("Boss Rush + Hush") && gr.goal.unlocks.size() == 1 && gr.goal.unlocks.get(0).kind == 'c', "two-mark group: Boss Rush + Hush, one unlock (a card): " + (gr.goal == null ? gr.text : gr.goal.title()));
        p = draw(art, stateWith(art, two, 0, 0), new Ui(), w);
        if (widget) {
            List<Object[]> ms = new ArrayList<>();
            for (Object[] q : p.parts) if (NextGoal.SHEET.equals(q[0])) ms.add(q);
            ok(ms.size() == 2 && near((Float) ms.get(0)[5], 348) && near((Float) ms.get(0)[6], 828) && (Float) ms.get(0)[7] == 3f && near((Float) ms.get(1)[5], 402) && (Integer) ms.get(0)[1] == 80 && (Integer) ms.get(1)[1] == 128,
                    "two marks (Star x 80, Hush x 128) at 3x, x 348 and 402 (6 apart), y 828 (centred on 820 to 884)");
        }
        ok(p.line(470, 812, 38).equals("Boss Rush + Hush") && (p.line(470, 856, 54) + p.line(470, 862, 38)).startsWith("Unlocks: "), "the names start at x 470, line 2 (one unlock: its name) with them: " + p.line(470, 812, 38) + " / " + p.line(470, 856, 54) + p.line(470, 862, 38));
        ok(icon(p, "cards", 81) != null || p.parts.stream().anyMatch(q -> ((String) q[0]).length() > 0 && (Float) q[6] >= 798 && (Float) q[6] < 824 && (Float) q[5] >= 834), "its one icon sits in the right slot");
        Json.J four = progress(unlocks, 21, marks(), "isaac+blueBaby+satan+lamb/1");
        gr = NextGoal.of(unlocks, four, 0, 0);
        ok(gr.goal != null && gr.goal.marks.size() == 4 && gr.goal.title().equals("Isaac, ???, Satan, Lamb"), "four-mark group: Isaac, ???, Satan, Lamb: " + (gr.goal == null ? gr.text : gr.goal.title()));
        p = draw(art, stateWith(art, four, 0, 0), new Ui(), w);
        if (widget) {
            List<Object[]> ms = new ArrayList<>();
            for (Object[] q : p.parts) if (NextGoal.SHEET.equals(q[0])) ms.add(q);
            ok(ms.size() == 4 && (Float) ms.get(0)[7] == 2f && near((Float) ms.get(0)[5], 348) && near((Float) ms.get(0)[6], 817) && near((Float) ms.get(1)[5], 386) && near((Float) ms.get(1)[6], 817)
                    && near((Float) ms.get(2)[5], 348) && near((Float) ms.get(2)[6], 855) && near((Float) ms.get(3)[5], 386) && near((Float) ms.get(3)[6], 855),
                    "four marks as a 2 x 2 grid at 2x (32 px, 6 apart, 70 x 70, left 348, top 817), reading order");
            ok((Integer) ms.get(0)[1] == 0 + 32 && (Integer) ms.get(1)[1] == 0 && (Integer) ms.get(2)[1] == 48 && (Integer) ms.get(3)[1] == 16, "in the group's order: Isaac (x 32), Blue Baby (x 0), Satan (x 48), The Lamb (x 16)");
        }
        ok(p.line(438, 856, 54).startsWith("Unlocks:") || p.line(438, 862, 38).startsWith("Unlocks:"), "names and line 2 start at x 438 (20 after the grid), as for a single goal");
        String four4 = "Isaac, ???, Satan, Lamb";
        ok(p.line(438, 812, 38).equals(four4), "the four names, ??? and Lamb, at the smaller size at (438, 812): " + p.line(438, 812, 38));
        // a group with one mark left is a plain goal
        Json.J rest = progress(unlocks, 21, marks("isaac", 1, "blueBaby", 1, "satan", 1), "isaac+blueBaby+satan+lamb/1");
        gr = NextGoal.of(unlocks, rest, 0, 0);
        ok(gr.goal != null && gr.goal.marks.size() == 1 && gr.goal.title().equals("The Lamb"), "one mark left of the group: a plain goal, The Lamb");
        p = draw(art, stateWith(art, rest, 0, 0), new Ui(), w);
        if (widget) {
            Object[] m = p.mark();
            ok(m != null && near((Float) m[5], 348) && near((Float) m[6], 820) && (Float) m[7] == 4f, "and its one mark at the usual (348, 820), 4x");
        }
        ok(p.line(438, 812, 54).equals("The Lamb"), "its name at the usual (438, 812)");
        // Delirium: sheet column 192, black row (Normal) y 112, red row (Hard) y 96
        ok(NextGoal.crop(8, 1)[0] == 192 && NextGoal.crop(8, 1)[1] == 112 && NextGoal.crop(8, 2)[0] == 192 && NextGoal.crop(8, 2)[1] == 96 && NextGoal.MARKS[8].equals("delirium"), "Delirium's mark: column 192, row 112 Normal and row 96 Hard");
        Json.J del = progress(unlocks, 0, marks("momsHeart", 1), "delirium/1");
        p = draw(art, stateWith(art, del, 0, 0), new Ui(), w);
        if (widget) { Object[] m = p.mark(); ok(m != null && (Integer) m[1] == 192 && (Integer) m[2] == 112, "a Delirium goal draws x 192, y 112"); }
        ok(p.line(438, 812, 54).equals("Delirium"), "named Delirium");

        // one unlock: its name on line 2, no tap
        Json.J tears = progress(unlocks, 0, marks("momsHeart", 1), "isaac/1");
        state = stateWith(art, tears, 0, 0);
        ui = new Ui(); ui.firstDone = true;
        p = draw(art, state, ui, w);
        float[] one = icon(p, "items", 323);
        ok(one != null && near(one[1], 834) && near(one[2], 798) && one[3] == 3, "one unlock takes the right slot (x 834 to 930), y 798, 3x");
        ok(p.line(438, 862, 38).equals("Unlocks: Isaac's Tears") && p.line(438, 856, 54).isEmpty(), "line 2: Unlocks: Isaac's Tears, too wide for 372 at the large size, at the smaller: " + p.line(438, 862, 38));
        ok(p.line(438, 812, 54).equals("Isaac"), "its boss name Isaac at the large size");
        boolean hit = ui.tap(834 + 40, 798 + 40);
        ok(ui.goalTap == -1, "a single icon is not tappable");
        // a long name shrinks to the smaller size, drawn 6 px lower
        Json.J lilith = progress(unlocks, 13, marks(), "bossRush/1");
        state = stateWith(art, lilith, 0, 0);
        p = draw(art, state, ui, w);
        String shrunk = p.line(438, 862, 38);
        boolean fits = TabNotes.fitsSmall(p, "Unlocks: Immaculate Conception", TabNotes.G_END_ONE - 438);
        ok(shrunk.equals(fits ? "Unlocks: Immaculate Conception" : "") && p.line(438, 856, 54).equals(fits ? "" : "Unlocks:"), "Immaculate Conception: the whole line at the smaller size, or left out: " + shrunk + p.line(438, 856, 54));
        // T186: a single unlock too wide for "Unlocks: <name>": left out at rest, named on a tap of its icon, back on a second tap or one elsewhere
        Json.J nickel = null;
        NextGoal.Unlock long1 = null;
        for (Json.J row : unlocks.get("marks").items()) {
            if (long1 != null || row.get("n").items().size() >= 12) continue;
            Map<String, Integer> mk = all(2);
            for (Json.J n : row.get("n").items()) mk.put(n.str(), 0);
            Json.J pr = progress(unlocks, row.get("c").integer(), mk);
            NextGoal.Result r = NextGoal.of(unlocks, pr, 1, 0);
            if (r.goal == null || r.goal.unlocks.size() != 1 || r.goal.marks.size() != 1) continue;
            if (!TabNotes.fitsSmall(p, "Unlocks: " + NextGoal.name(w, unlocks, r.goal.unlocks.get(0)), TabNotes.G_END_ONE - 438)) { nickel = pr; long1 = r.goal.unlocks.get(0); }
        }
        ok(long1 != null, "some goal's single unlock is too long to name beside Unlocks:");
        if (long1 != null) {
            String name = NextGoal.name(w, unlocks, long1);
            state = stateWith(art, nickel, 0, 1);
            ui = new Ui(); ui.firstDone = true;
            p = draw(art, state, ui, w);
            ok(p.line(438, 856, 54).equals("Unlocks:") && p.line(438, 862, 38).isEmpty() && p.line(438, 900, 38).isEmpty(), "at rest line 2 is just \"Unlocks:\" (" + name + ")");
            ok(ui.tap(834 + 40, 798 + 40) && ui.goalTap == 0, "its icon is tappable");
            p = draw(art, state, ui, w);
            ok((p.line(438, 856, 54) + p.line(438, 862, 38)).equals(name), "tapped, line 2 is the name alone: " + p.line(438, 856, 54) + p.line(438, 862, 38));
            boolean whole = true;
            for (float[] q : p.pics) if (q[2] == TabNotes.G_ICON_Y) whole &= q[4] == 1f;
            ok(whole, "the icon does not fade");
            ok(ui.tap(834 + 40, 798 + 40) && ui.goalTap == -1, "a second tap goes back");
            p = draw(art, state, ui, w);
            ui.tap(834 + 40, 798 + 40);
            p = draw(art, state, ui, w);
            ok(ui.tap(400, 300) && ui.goalTap == -1, "and so does a tap elsewhere");
        }
        // the Hard Mom's Heart still
        Json.J hmh = progress(unlocks, 0, marks("momsHeart", 1), "momsHeart/2");
        state = stateWith(art, hmh, 0, 0);
        p = draw(art, state, ui, w);
        ok(p.line(438, 812, 54).equals("Mom's Heart") && icon(p, "unlocks", 167) != null && near(icon(p, "unlocks", 167)[1], 834), "Hard Mom's Heart: label Mom's Heart, Lost Baby in the right slot");
        if (widget) {
            Object[] m = p.mark();
            ok((Integer) m[1] == 64 && (Integer) m[2] == 96, "Hard Mom's Heart: the heart, red row (x 64, y 96)");
        }
        NextGoal.Result mh = null;
        Json.J mhp = null;
        for (int c = 0; c <= 40 && mh == null; c++) {
            NextGoal.Result r = NextGoal.of(unlocks, progress(unlocks, c, marks(), "momsHeart/2"), 1, 0);
            if (r.goal != null && r.goal.unlocks.size() == 2) { mh = r; mhp = progress(unlocks, c, marks(), "momsHeart/2"); }
        }
        if (mh != null) {
            p = draw(art, stateWith(art, mhp, 0, 1), new Ui(), w);
            ok(p.line(438, 812, 38).equals("Mom's Heart"), "Mom's Heart with two unlocks: too wide at the large size for 264, at the smaller");
        }
        // special cases: label line, text on the goal line, no icons
        for (Object[] c : new Object[][]{
                {null, 5, "No marks in challenges"}, {null, 0, "Can't read your save's marks"},
                {progress(unlocks, 0, marks("momsHeart", 1, "isaac", 2), "none/0"), 0, "Every unlock done"}}) {
            state = stateWith(art, (Json.J) c[0], (Integer) c[1], 0);
            p = draw(art, state, ui, w);
            boolean icons = false;
            for (int i = 0; i < p.pics.size(); i++) icons |= p.pics.get(i)[2] == TabNotes.G_ICON_Y;
            ok(p.line(348, 812, 54).equals(c[2]) && !icons && p.line(348, 764, 54).startsWith("Next goal"), "special case drawn: " + c[2]);
        }
        // the block stays inside y 754 to 904
        state = stateWith(art, mega, 0, 0);
        ui = new Ui(); ui.firstDone = true;
        p = draw(art, state, ui, w);
        boolean inside = true;
        for (float[] q : p.pics) if (q[2] == TabNotes.G_ICON_Y) inside &= q[2] >= 754 && q[2] + 96 <= 904;
        ok(inside, "icons inside y 754 to 904");
    }
}
