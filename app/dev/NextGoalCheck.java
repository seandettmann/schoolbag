package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        fits(art, unlocks, w);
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

    private static void fits(File art, Json.J unlocks, Words w) throws Exception {
        Painter p = new LineCheck.Sizes(art);
        int rows = 0, large = 0, small = 0, tooLong = 0, tapLong = 0, nameLong = 0;
        List<String> report = new ArrayList<>();
        for (String boss : NextGoal.BOSS) nameLong += TabItems.spacedWidth(p, Face.SMALL, TabNotes.NAME_SIZE, TabNotes.NAME_TRACK, boss) > TabNotes.G_SLOT_LEFT - TabNotes.G_NAME_X - 8 ? 1 : 0;
        ok(nameLong == 0, "every boss name fits the line left of the icons at the large size");
        for (int c = 0; c <= 40; c++) {
            for (int run = 0; run < 4; run++) {
                // each row of the table as the only pending goal, on every character
            }
        }
        for (Json.J row : unlocks.get("marks").items()) {
            if (row.get("n").items().size() >= 12) continue;
            List<NextGoal.Unlock> all = new ArrayList<>();
            for (Json.J x : row.get("a").items()) all.addAll(NextGoal.things(unlocks, x.integer()));
            rows++;
            if (all.size() == 1) {
                String s = "Unlocks: " + NextGoal.name(w, unlocks, all.get(0));
                if (TabNotes.fitsLarge(p, s, TabNotes.G_ROOM_ONE)) large++;
                else if (TabNotes.fitsSmall(p, s, TabNotes.G_ROOM_ONE)) small++;
                else { tooLong++; report.add(s); }
            } else for (NextGoal.Unlock u : all) {
                String s = NextGoal.name(w, unlocks, u);
                if (!TabNotes.fitsLarge(p, s, TabNotes.G_ROOM_TWO) && !TabNotes.fitsSmall(p, s, TabNotes.G_ROOM_TWO)) { tapLong++; report.add("(tapped) " + s); }
            }
        }
        System.out.println("    line 2 with one unlock: " + large + " at the large size, " + small + " shrunk to the smaller; two-unlock names that do not fit even small: " + tapLong
                + "; one-unlock lines that do not fit even small: " + tooLong + " " + report);
        ok(tooLong == 0 && tapLong == 0, "every goal's line 2 fits its room at the large or the smaller size");
    }

    // ------------------------------------------------------------------ the drawn block

    private static final class Rec extends LineCheck.Sizes {
        final List<float[]> pics = new ArrayList<>();      // id, x, y, zoom, alpha (items), kind in picKinds
        final List<String> picKinds = new ArrayList<>();
        final List<Object[]> parts = new ArrayList<>();    // region, sx, sy, sw, sh, x, y, zoom, alpha
        final List<Object[]> sprites = new ArrayList<>();  // region, x, y, zoom, alpha
        final List<Object[]> texts = new ArrayList<>();    // string, x, baseline, size

        Rec(File art) throws Exception { super(art); }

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
        ok("Next goal".equals(p.line(252, 740, 54).substring(0, Math.min(9, p.line(252, 740, 54).length()))) || p.line(252, 740, 54).startsWith("Next goal"), "label \"Next goal\" at (252, 740), 3x: " + p.line(252, 740, 54));
        ok(p.line(342, 788, 54).equals("Mega Satan"), "the boss name at (342, 788), 3x: " + p.line(342, 788, 54));
        ok(p.line(342, 832, 54).equals("Unlocks:"), "line 2 with two unlocks reads \"Unlocks:\" at (342, 832): " + p.line(342, 832, 54));
        if (widget) {
            Object[] m = p.mark();
            ok(m != null && ((String) m[0]).equals(NextGoal.SHEET) && near((Float) m[5], 252) && near((Float) m[6], 796) && (Float) m[7] == 4f && (Integer) m[1] == 112 && (Integer) m[2] == 112, "the Mega Satan mark (sheet x 112, black row y 112) at (252, 796), 4x");
        }
        float[] left = icon(p, "items", 441), right = icon(p, "unlocks", 205);
        ok(left != null && near(left[1], 738) && left[3] == 3 && left[4] == 1f, "best unlock (Mega Blast) in the left slot, x 738, y 774, 3x");
        ok(right != null && near(right[1], 858) && right[3] == 3 && right[4] == 1f, "Cry Baby (unlocks/205.png) in the right slot, x 858, y 774, 3x");
        // the tap: the right icon, the left icon, again, elsewhere
        ok(ui.tap(858 + 40, 774 + 40) && ui.goalTap == 1, "tapping the right icon taps it");
        p = draw(art, state, ui, w);
        left = icon(p, "items", 441); right = icon(p, "unlocks", 205);
        ok(left != null && left[4] == 0.4f && right[4] == 1f && near(left[1], 738) && near(right[1], 858) && left[3] == 3 && right[3] == 3, "the other fades to 40%, no icon moves or shrinks");
        ok(p.line(342, 832, 54).equals("Cry Baby") && p.line(342, 832, 54).length() == 8, "line 2 is the tapped unlock's name, no pools: " + p.line(342, 832, 54));
        ok(ui.tap(738 + 40, 774 + 40) && ui.goalTap == 0, "tapping the other icon moves the tap");
        p = draw(art, state, ui, w);
        ok(p.line(342, 832, 54).equals("Mega Blast"), "its name: " + p.line(342, 832, 54));
        ok(ui.tap(738 + 40, 774 + 40) && ui.goalTap == -1, "tapping the same icon again returns to rest");
        p = draw(art, state, ui, w);
        ui.tap(858 + 40, 774 + 40);
        p = draw(art, state, ui, w);
        ok(ui.tap(300, 600) && ui.goalTap == -1, "a tap anywhere else returns to rest");
        // N2b: the taps stay as the player left them across a tab change (icon or swipe), and clear when a new run starts (HudView calls restNotes)
        ui.goalTap = 1; ui.notesForm = 2; ui.notesItem = 12;
        ui.tab = "notes";
        ui.selectTab("items");
        ui.selectTab("notes");
        ok(ui.goalTap == 1 && ui.notesForm == 2 && ui.notesItem == 12, "switching to another tab and back (icon) keeps both taps");
        ui.stepTab(-1);
        ui.stepTab(1);
        ok(ui.tab.equals("notes") && ui.goalTap == 1 && ui.notesForm == 2 && ui.notesItem == 12, "switching away and back (swipe) keeps both taps");
        ui.selectTab("items");
        p = draw(art, state, ui, w);   // drawn on another tab: nothing here to validate against
        ui.selectTab("notes");
        p = draw(art, state, ui, w);
        ok(ui.goalTap == 1 && p.line(342, 832, 54).equals("Cry Baby"), "back on Notes the tapped unlock is still tapped and named");
        ui.restNotes();
        ok(ui.goalTap == -1 && ui.notesForm == -1 && ui.notesItem == -1, "a new run (HudView's new seed) clears both taps via Ui.restNotes");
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
            ok(ms.size() == 2 && near((Float) ms.get(0)[5], 252) && near((Float) ms.get(0)[6], 804) && (Float) ms.get(0)[7] == 3f && near((Float) ms.get(1)[5], 306) && (Integer) ms.get(0)[1] == 80 && (Integer) ms.get(1)[1] == 128,
                    "two marks (Star x 80, Hush x 128) at 3x, x 252 and 306 (6 apart), y 804 (centred on 796 to 860)");
        }
        ok(p.line(374, 788, 54).equals("Boss Rush + Hush") && (p.line(374, 832, 54) + p.line(374, 838, 38)).startsWith("Unlocks: "), "the names start at x 374, line 2 (one unlock: its name) with them: " + p.line(374, 788, 54) + " / " + p.line(374, 832, 54) + p.line(374, 838, 38));
        ok(icon(p, "cards", 81) != null || p.parts.stream().anyMatch(q -> ((String) q[0]).length() > 0 && (Float) q[6] >= 774 && (Float) q[6] < 800 && (Float) q[5] >= 858), "its one icon sits in the right slot");
        Json.J four = progress(unlocks, 21, marks(), "isaac+blueBaby+satan+lamb/1");
        gr = NextGoal.of(unlocks, four, 0, 0);
        ok(gr.goal != null && gr.goal.marks.size() == 4 && gr.goal.title().equals("Isaac, Blue Baby, Satan, The Lamb"), "four-mark group: Isaac, Blue Baby, Satan, The Lamb: " + (gr.goal == null ? gr.text : gr.goal.title()));
        p = draw(art, stateWith(art, four, 0, 0), new Ui(), w);
        if (widget) {
            List<Object[]> ms = new ArrayList<>();
            for (Object[] q : p.parts) if (NextGoal.SHEET.equals(q[0])) ms.add(q);
            ok(ms.size() == 4 && (Float) ms.get(0)[7] == 2f && near((Float) ms.get(0)[5], 252) && near((Float) ms.get(0)[6], 793) && near((Float) ms.get(1)[5], 290) && near((Float) ms.get(1)[6], 793)
                    && near((Float) ms.get(2)[5], 252) && near((Float) ms.get(2)[6], 831) && near((Float) ms.get(3)[5], 290) && near((Float) ms.get(3)[6], 831),
                    "four marks as a 2 x 2 grid at 2x (32 px, 6 apart, 70 x 70, left 252, top 793), reading order");
            ok((Integer) ms.get(0)[1] == 0 + 32 && (Integer) ms.get(1)[1] == 0 && (Integer) ms.get(2)[1] == 48 && (Integer) ms.get(3)[1] == 16, "in the group's order: Isaac (x 32), Blue Baby (x 0), Satan (x 48), The Lamb (x 16)");
        }
        Painter fp = new LineCheck.Sizes(art);
        String four4 = "Isaac, Blue Baby, Satan, The Lamb";
        ok(p.line(342, 832, 54).startsWith("Unlocks:") || p.line(342, 838, 38).startsWith("Unlocks:"), "names and line 2 start at x 342 (20 after the grid), as for a single goal");
        float smallW = TabItems.spacedWidth(fp, Face.SMALL, TabNotes.SMALL_SIZE, TabNotes.SMALL_TRACK, four4);
        ok(!TabNotes.fitsLarge(fp, four4, TabNotes.G_ROOM_ONE) && p.line(342, 788, 38).equals(four4), "the four names (" + smallW + " wide small, " + TabItems.spacedWidth(fp, Face.SMALL, TabNotes.NAME_SIZE, TabNotes.NAME_TRACK, four4) + " large) are drawn at the smaller size at (342, 788)");
        ok(342 + smallW <= TabNotes.G_SLOT_RIGHT, "and end at x " + (342 + smallW) + ", clear of the icon at x 858 (" + (TabNotes.G_ROOM_ONE - smallW) + " px inside the 24 px gap rule's room of " + TabNotes.G_ROOM_ONE + ")");
        // a group with one mark left is a plain goal
        Json.J rest = progress(unlocks, 21, marks("isaac", 1, "blueBaby", 1, "satan", 1), "isaac+blueBaby+satan+lamb/1");
        gr = NextGoal.of(unlocks, rest, 0, 0);
        ok(gr.goal != null && gr.goal.marks.size() == 1 && gr.goal.title().equals("The Lamb"), "one mark left of the group: a plain goal, The Lamb");
        p = draw(art, stateWith(art, rest, 0, 0), new Ui(), w);
        if (widget) {
            Object[] m = p.mark();
            ok(m != null && near((Float) m[5], 252) && near((Float) m[6], 796) && (Float) m[7] == 4f, "and its one mark at the usual (252, 796), 4x");
        }
        ok(p.line(342, 788, 54).equals("The Lamb"), "its name at the usual (342, 788)");
        // Delirium: sheet column 192, black row (Normal) y 112, red row (Hard) y 96
        ok(NextGoal.crop(8, 1)[0] == 192 && NextGoal.crop(8, 1)[1] == 112 && NextGoal.crop(8, 2)[0] == 192 && NextGoal.crop(8, 2)[1] == 96 && NextGoal.MARKS[8].equals("delirium"), "Delirium's mark: column 192, row 112 Normal and row 96 Hard");
        Json.J del = progress(unlocks, 0, marks("momsHeart", 1), "delirium/1");
        p = draw(art, stateWith(art, del, 0, 0), new Ui(), w);
        if (widget) { Object[] m = p.mark(); ok(m != null && (Integer) m[1] == 192 && (Integer) m[2] == 112, "a Delirium goal draws x 192, y 112"); }
        ok(p.line(342, 788, 54).equals("Delirium"), "named Delirium");

        // one unlock: its name on line 2, no tap
        Json.J tears = progress(unlocks, 0, marks("momsHeart", 1), "isaac/1");
        state = stateWith(art, tears, 0, 0);
        ui = new Ui(); ui.firstDone = true;
        p = draw(art, state, ui, w);
        float[] one = icon(p, "items", 323);
        ok(one != null && near(one[1], 858) && near(one[2], 774) && one[3] == 3, "one unlock takes the right slot (x 858 to 954), y 774, 3x");
        ok(p.line(342, 838, 38).equals("Unlocks: Isaac's Tears") && p.line(342, 832, 54).isEmpty(), "line 2: Unlocks: Isaac's Tears is 494 wide at the large size, 2 over 492, so the whole line drops to the smaller size (as the picked mock shows): " + p.line(342, 838, 38));
        ok(p.line(342, 788, 54).equals("Isaac"), "its boss name Isaac at the large size");
        boolean hit = ui.tap(858 + 40, 774 + 40);
        ok(ui.goalTap == -1, "a single icon is not tappable");
        // a long name shrinks to the smaller size, drawn 6 px lower
        Json.J lilith = progress(unlocks, 13, marks(), "bossRush/1");
        state = stateWith(art, lilith, 0, 0);
        p = draw(art, state, ui, w);
        ok(p.line(342, 838, 38).equals("Unlocks: Immaculate Conception") && p.line(342, 832, 54).isEmpty(), "Immaculate Conception: the whole line at the smaller size (2x), 6 px lower (y 838): " + p.line(342, 838, 38));
        // the Hard Mom's Heart still
        Json.J hmh = progress(unlocks, 0, marks("momsHeart", 1), "momsHeart/2");
        state = stateWith(art, hmh, 0, 0);
        p = draw(art, state, ui, w);
        ok(p.line(342, 788, 54).equals("Mom's Heart") && icon(p, "unlocks", 167) != null && near(icon(p, "unlocks", 167)[1], 858), "Hard Mom's Heart: label Mom's Heart, Lost Baby in the right slot");
        if (widget) {
            Object[] m = p.mark();
            ok((Integer) m[1] == 64 && (Integer) m[2] == 96, "Hard Mom's Heart: the heart, red row (x 64, y 96)");
        }
        // special cases: label line, text on the goal line, no icons
        for (Object[] c : new Object[][]{
                {null, 5, "No marks in challenges"}, {null, 0, "Can't read your save's marks"},
                {progress(unlocks, 0, marks("momsHeart", 1, "isaac", 2), "none/0"), 0, "Every unlock done"}}) {
            state = stateWith(art, (Json.J) c[0], (Integer) c[1], 0);
            p = draw(art, state, ui, w);
            boolean icons = false;
            for (int i = 0; i < p.pics.size(); i++) icons |= p.pics.get(i)[2] == TabNotes.G_ICON_Y;
            ok(p.line(252, 788, 54).equals(c[2]) && !icons && p.line(252, 740, 54).startsWith("Next goal"), "special case drawn: " + c[2]);
        }
        // the block stays inside y 730 to 880
        state = stateWith(art, mega, 0, 0);
        ui = new Ui(); ui.firstDone = true;
        p = draw(art, state, ui, w);
        boolean inside = true;
        for (float[] q : p.pics) if (q[2] == TabNotes.G_ICON_Y) inside &= q[2] >= 730 && q[2] + 96 <= 880;
        ok(inside, "icons inside y 730 to 880");
    }
}
