package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * T216: the stat log (StatLog). Without the art: the rows' words, the totals and the scroll's anchor. With the art bundle
 * and a mock state.json (which carries a statLog): the taps in and out, the Notes icon, a tab change, a new run, an older
 * mod, scrolling with a growing log, six changes in a row, Jacob and Esau, and every item, trinket, card and pill name
 * in every language inside its room.
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.StatLogCheck [<art bundle> <state.json>]
 */
public final class StatLogCheck {
    private static int bad;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    public static void main(String[] a) throws Exception {
        logic();
        if (a.length > 1) {
            File art = new File(a[0]);
            drawn(art, a[1]);
            names(art);
        } else System.out.println("skip the drawn pages (give the art bundle and a mock state.json)");
        System.out.println(bad == 0 ? "StatLogCheck: all passed" : "StatLogCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static void logic() {
        Words w = Words.empty();
        ok(w.text("#TRANSFORMATION_FUN_GUY").equals("Fun Guy") && w.text("#TRANSFORMATION_YES_MOTHER").equals("Yes Mother")
                && w.text("#TRANSFORMATION_SPUN").equals("Spun"), "a transformation's key without words reads as its name");
        Map<String, String> said = new HashMap<>();
        said.put("TRANSFORMATION_SPUN", "Spun!");
        Words game = new Words(said, Json.J.NONE);
        Json.J form = Json.parse("{\"kind\":\"form\",\"id\":5,\"name\":\"#TRANSFORMATION_SPUN\"}");
        ok(StatLog.name(game, form).equals("Spun") && StatLog.name(w, form).equals("Spun"), "a transformation row: the game's word without its shout");
        Json.J two = Json.parse("{\"kind\":\"item\",\"id\":1,\"name\":\"Roid Rage\",\"also\":[{\"kind\":\"form\",\"id\":5,\"name\":\"#TRANSFORMATION_SPUN\"}]}");
        ok(StatLog.name(w, two).equals("Roid Rage + Spun"), "causes that came together are joined");
        ok(StatLog.name(w, Json.parse("{\"kind\":\"none\"}")).equals("No idea") && StatLog.name(w, Json.parse("{\"kind\":\"reroll\"}")).equals("Rerolled"), "no known cause, and a reroll");
        ok(StatLog.where(w, row("\"kind\":\"item\",\"times\":3,\"over\":\"room\""), false).equals("Basement II x3, one room"), "repeats and one room");
        ok(StatLog.where(w, row("\"kind\":\"active\",\"over\":\"time\""), false).equals("Basement II, wore off"), "wore off");
        ok(StatLog.where(w, row("\"kind\":\"item\",\"lost\":true"), false).endsWith(", lost")
                && StatLog.where(w, row("\"kind\":\"trinket\",\"lost\":true"), false).endsWith(", dropped"), "an item lost, a trinket dropped");
        ok(StatLog.where(w, row("\"kind\":\"item\",\"xl\":true"), false).equals("Basement XL")
                && StatLog.where(w, row("\"kind\":\"item\""), true).equals("Caves"), "an XL floor, and Greed mode's floors without numbers");
        Json.J log = Json.parse("{\"start\":{\"damage\":350},\"rows\":[{\"changes\":{\"damage\":314}},{\"changes\":{\"damage\":319},\"over\":\"room\"},{\"changes\":{\"damage\":-1}},{\"changes\":{\"luck\":100}}]}");
        ok(StatLog.total(log, 2) == 663 && StatLog.value(663).equals("6.63") && StatLog.signed(-5).equals("-0.05"), "the total is the start and the counted changes");
        int[] newest = {9, 7, 4};
        ok(StatLog.indexOf(newest, -1, true) == 0 && StatLog.indexOf(newest, 7, true) == 1 && StatLog.indexOf(newest, 8, true) == 1
                && StatLog.indexOf(newest, 2, true) == 2, "the list's place: its row, or the next older one");
        int[] oldest = {4, 7, 9};
        ok(StatLog.indexOf(oldest, 7, false) == 1 && StatLog.indexOf(oldest, 5, false) == 1 && StatLog.indexOf(oldest, 12, false) == 2, "the receipt's place");
    }

    private static Json.J row(String extra) {
        return Json.parse("{\"stage\":2,\"stageType\":0,\"changes\":{}," + extra + "}");
    }

    private static final class Rec extends LineCheck.Sizes {
        final StringBuilder all = new StringBuilder();
        final Map<String, float[]> pictures = new HashMap<>();   // kind + id -> x, y, zoom
        Rec(File art) throws Exception { super(art); }
        @Override public int[] pictureBounds(String kind, int id) {
            try {
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new File(art, kind + "/" + id + ".png"));
                int l = 99, t = 99, r = -1, b = -1;
                for (int y = 0; y < img.getHeight(); y++)
                    for (int x = 0; x < img.getWidth(); x++)
                        if (img.getRGB(x, y) >>> 24 != 0) { l = Math.min(l, x); t = Math.min(t, y); r = Math.max(r, x); b = Math.max(b, y); }
                return new int[]{l, t, r - l + 1, b - t + 1};
            } catch (Exception e) { return null; }
        }
        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
            pictures.put(kind + id, new float[]{x, y, zoom});
            return true;
        }
        @Override public void text(Face face, float size, String s, float x, float baseline, int argb) { all.append(s); }
    }

    private static Json.J read(File f) throws Exception { return Json.parse(new String(Files.readAllBytes(f.toPath()), "UTF-8")); }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) { return (Map<String, Object>) o; }

    private static Words words(File art, String lang) throws Exception {
        Map<String, String> m = new HashMap<>();
        for (Map.Entry<String, Object> e : read(new File(art, "strings/" + lang + ".json")).map().entrySet()) m.put(e.getKey(), (String) e.getValue());
        return new Words(m, read(new File(art, "data/items.json")));
    }

    private static Map<String, Object> change(int seq, int damage) {
        return map(Json.parse("{\"seq\":" + seq + ",\"kind\":\"item\",\"id\":1,\"name\":\"Row " + seq + "\",\"stage\":1,\"stageType\":0,\"changes\":{\"damage\":" + damage + "}}").raw());
    }

    private static final class Screen {
        final File art;
        final Words w;
        final Ui ui = new Ui();
        final Json.J state;
        long now = 100_000;
        String text;
        Rec last;

        Screen(File art, Words w, Json.J state) throws Exception {
            this.art = art;
            this.w = w;
            this.state = state;
            ui.tab = "notes";
            draw();
        }

        String draw() throws Exception {
            Rec p = last = new Rec(art);
            Hud.draw(p, state, ui, w, now += 1000);
            return text = p.all.toString();
        }

        boolean tap(float x, float y) throws Exception {
            boolean hit = ui.tap(x, y);
            draw();
            return hit;
        }

        /** T219: the PHD at 6x centred in the Notes slot, the Necronomicon not drawn. */
        boolean phd() {
            float[] at = last.pictures.get("items75");
            if (at == null || at[2] != 6 || last.pictures.containsKey("items35")) return false;
            int[] b = last.pictureBounds("items", 75);
            return Math.abs(at[0] + b[2] * 3f - Hud.COL_CX) < 0.01f && Math.abs(at[1] + b[3] * 3f - (Hud.TAB_Y0 + 2 * Hud.TAB_STEP)) < 0.01f;
        }

        boolean necronomicon() { return last.pictures.containsKey("items35") && !last.pictures.containsKey("items75"); }

        boolean open() { return text.contains(StatLog.TITLE); }

        boolean swipe(int dir) throws Exception {
            boolean moved = ui.scroll(dir, 600);
            draw();
            return moved;
        }

        @SuppressWarnings("unchecked")
        List<Object> rows(int player) { return (List<Object>) state.get("players").at(player).get("statLog").get("rows").raw(); }
    }

    // taps: the stats' block, a stat's icon, the paper, the Notes icon, the Map icon
    private static final float BLOCK_X = 600, BLOCK_Y = 560, PAPER_X = 600, PAPER_Y = 600, ICON_X = 1160;

    private static void drawn(File art, String stateFile) throws Exception {
        Words w = words(art, "en");
        Screen s = new Screen(art, w, read(new File(stateFile)));
        float damage = StatLog.pickX(2), luck = StatLog.pickX(5);

        ok(!s.open() && s.necronomicon(), "the Notes page first, with the Necronomicon");
        s.tap(StatLog.CX, 300);
        ok(!s.open(), "a tap on the chances opens nothing");
        ok(s.tap(BLOCK_X, BLOCK_Y) && s.open() && s.ui.logStat == -1, "a tap on the stats opens the list");
        ok(s.phd(), "the list: the PHD at 6x has the Necronomicon's place");
        ok(s.tap(damage, StatLog.PICK_Y) && s.ui.logStat == 2 && s.text.contains("Damage now"), "a stat's icon opens its receipt");
        ok(s.phd(), "a receipt keeps the PHD");
        ok(s.tap(luck, StatLog.PICK_Y) && s.ui.logStat == 5 && s.text.contains("Luck now"), "another stat switches to it");
        ok(s.tap(luck, StatLog.PICK_Y) && s.ui.logStat == -1 && s.open(), "the lit stat goes back to the list");
        s.tap(damage, StatLog.PICK_Y);
        ok(s.tap(PAPER_X, PAPER_Y) && s.ui.logStat == -1 && s.open(), "the paper: receipt to list");
        ok(s.tap(PAPER_X, PAPER_Y) && !s.open() && s.text.contains("Next goal"), "the paper: list to the Notes page");
        ok(s.necronomicon(), "and the Necronomicon is back");
        s.tap(BLOCK_X, BLOCK_Y);
        s.tap(damage, StatLog.PICK_Y);
        s.tap(ICON_X, Hud.TAB_Y0);
        ok(s.ui.tab.equals("map") && s.necronomicon(), "the Map icon leaves, Necronomicon back");
        s.tap(ICON_X, Hud.TAB_Y0 + 2 * Hud.TAB_STEP);
        ok(s.ui.tab.equals("notes") && s.open() && s.ui.logStat == 2, "coming back keeps it as it was");
        ok(s.phd(), "with the PHD again");
        ok(s.tap(ICON_X, Hud.TAB_Y0 + 2 * Hud.TAB_STEP) && !s.open(), "the Notes icon again closes it");
        ok(s.necronomicon(), "and the Necronomicon is back");
        ok(!s.tap(ICON_X, Hud.TAB_Y0 + 2 * Hud.TAB_STEP), "and then does nothing");
        s.tap(BLOCK_X, BLOCK_Y);
        s.ui.restNotes();
        s.draw();
        ok(!s.open() && s.necronomicon(), "a new run closes it, Necronomicon back");

        // an older mod, and an empty log
        Screen old = new Screen(art, w, read(new File(stateFile)));
        map(old.state.get("players").at(0).raw()).remove("statLog");
        old.draw();
        old.tap(BLOCK_X, BLOCK_Y);
        ok(!old.open() && !old.ui.logOpen, "without a statLog the stats aren't tappable");
        Screen none = new Screen(art, w, read(new File(stateFile)));
        none.rows(0).clear();
        none.draw();
        none.tap(BLOCK_X, BLOCK_Y);
        ok(none.open() && none.text.contains(StatLog.NOTHING), "no changes yet: Nothing yet!");
        ok(none.tap(damage, StatLog.PICK_Y) && none.text.contains("Start") && none.text.contains("Damage now"), "a stat with no changes still opens");

        // scrolling, and a log that grows while it is read
        Screen l = new Screen(art, w, read(new File(stateFile)));
        l.rows(0).clear();
        for (int i = 1; i <= 12; i++) l.rows(0).add(change(i, i));
        l.draw();
        l.tap(BLOCK_X, BLOCK_Y);
        ok(l.text.contains("Row 12") && l.text.contains("Row 8") && !l.text.contains("Row 7"), "five rows, newest first");
        ok(!l.swipe(-1), "nothing above the newest");
        l.rows(0).add(change(13, 13));
        l.draw();
        ok(l.text.contains("Row 13"), "at the top, a new change shows");
        ok(l.swipe(1) && l.text.contains("Row 9") && !l.text.contains("Row 13"), "a swipe up scrolls");
        String before = l.text;
        l.rows(0).add(change(14, 14));
        l.draw();
        ok(l.text.equals(before), "below the top, a new change moves nothing");
        l.rows(0).removeIf(r -> ((Number) map(r).get("seq")).intValue() == 9);
        l.draw();
        ok(l.text.contains("Row 8") && !l.text.contains("Row 9"), "a top row that goes: the next one takes its place");
        for (int i = 0; i < 9; i++) l.swipe(1);
        ok(l.text.contains("Row 1") && !l.swipe(1), "down to the oldest and no further");
        for (int i = 0; i < 9; i++) l.swipe(-1);
        ok(l.text.contains("Row 14") && l.ui.logAnchor == -1, "back at the top it follows the newest again");

        // a long receipt: Start and the total stay
        l.tap(damage, StatLog.PICK_Y);
        ok(l.text.contains("Row 1") && l.text.contains("Row 6") && !l.text.contains("Row 7"), "the receipt: oldest first, six rows");
        ok(l.swipe(1) && l.text.contains("Row 11") && !l.text.contains("Row 5") && l.text.contains("Start") && l.text.contains("Damage now"),
                "its rows scroll, Start and the total stay");
        Json.J log = l.state.get("players").at(0).get("statLog");
        long sum = log.get("start").get("damage").lng();
        for (Json.J r : log.get("rows").items()) sum += r.get("changes").get("damage").lng();
        ok(l.text.contains(StatLog.value(sum)), "and the total adds up: " + StatLog.value(sum));

        // the mock run's receipts end at the player's stats
        Screen m = new Screen(art, w, read(new File(stateFile)));
        for (int i = 0; i < 6; i++) {
            String key = Chances.STATS[i][1];
            long stat = Math.round(m.state.get("players").at(0).get("stats").get(key).num() * 100);
            ok(StatLog.total(m.state.get("players").at(0).get("statLog"), i) == stat, "the " + key + " receipt adds up to the stat");
        }
        // six changes in one row: three lines of two, in a taller row
        StatLog.Entry six = StatLog.entry(new Rec(art), w, Json.parse("{\"kind\":\"item\",\"id\":240,\"name\":\"#EXPERIMENTAL_TREATMENT_NAME\",\"stage\":5,\"stageType\":0,"
                + "\"changes\":{\"speed\":20,\"tears\":-31,\"damage\":98,\"range\":150,\"shotSpeed\":-20,\"luck\":100}}"), false);
        ok(six.tall && six.changes.size() == 6 && six.name.length == 2, "six changes: a tall row, the long name on two lines");

        // three long causes in one row: more lines and a taller row, not smaller lettering
        StatLog.Entry three = StatLog.entry(new Rec(art), w, Json.parse("{\"kind\":\"item\",\"name\":\"Experimental Treatment\",\"stage\":5,\"stageType\":0,\"changes\":{\"damage\":1,\"tears\":1,\"luck\":1},"
                + "\"also\":[{\"kind\":\"item\",\"name\":\"Divine Intervention\"},{\"kind\":\"item\",\"name\":\"Book of Revelations\"}]}"), false);
        ok(three.name.length > 2 && three.size == 38 && three.height() > StatLog.TALL, "three joined names wrap at full size: " + three.name.length + " lines");

        // Jacob and Esau, one at a time
        Json.J both = read(new File(stateFile));
        List<Object> players = new ArrayList<>((List<?>) both.get("players").raw());
        Map<String, Object> jacob = map(players.get(0));
        Map<String, Object> esau = new LinkedHashMap<>(jacob);
        jacob.put("type", 19.0);
        jacob.put("twin", Json.parse("{\"index\":1,\"main\":true}").raw());
        esau.put("type", 20.0);
        esau.put("twin", Json.parse("{\"index\":0,\"main\":false}").raw());
        esau.put("statLog", Json.parse("{\"start\":{\"damage\":375},\"rows\":[{\"seq\":1,\"kind\":\"item\",\"id\":1,\"name\":\"Only Esau\",\"stage\":1,\"stageType\":0,\"changes\":{\"damage\":25}}]}").raw());
        map(both.raw()).put("players", new ArrayList<>(Arrays.asList(jacob, esau)));
        Screen j = new Screen(art, w, both);
        j.tap(BLOCK_X, BLOCK_Y);
        ok(j.open() && !j.text.contains("Only Esau"), "Jacob's log first");
        ok(j.phd(), "Jacob and Esau: the PHD too");
        j.tap(damage, StatLog.PICK_Y);
        ok(j.tap(StatLog.HEAD_ESAU, StatLog.HEAD_Y) && j.ui.logTwin == 1 && j.ui.logStat == 2 && j.text.contains("Only Esau") && j.text.contains("4.00"),
                "Esau's head switches and keeps the stat");
        ok(j.phd(), "and with Esau's log");
        ok(j.tap(StatLog.HEAD_JACOB, StatLog.HEAD_Y) && !j.text.contains("Only Esau"), "and back");
    }

    /** Every name the game has, in every language, drawn into a row and a receipt: inside its room, and how small it gets. */
    private static void names(File art) throws Exception {
        Rec p = new Rec(art);
        Json.J data = read(new File(art, "data/items.json"));
        String[][] kinds = {{"collectibles", "item"}, {"trinkets", "trinket"}, {"cards", "card"}, {"pills", "pill"}};
        for (File f : new File(art, "strings").listFiles()) {
            String lang = f.getName().replace(".json", "");
            Words w = words(art, lang);
            List<String> over = new ArrayList<>();
            float least = 99, leastReceipt = 99;
            for (String[] k : kinds)
                for (Map.Entry<String, Object> e : data.get(k[0]).map().entrySet()) {
                    String code = new Json.J(e.getValue()).get("name").str("");
                    if (!code.startsWith("#")) continue;
                    // the widest numbers a row is likely to have, with one change, two and four
                    for (String ch : new String[]{"\"damage\":-1234", "\"damage\":-1234,\"tears\":50", "\"damage\":-1234,\"tears\":50,\"range\":150,\"luck\":100"}) {
                        Json.J row = Json.parse("{\"kind\":\"" + k[1] + "\",\"name\":" + Json.quote(code) + ",\"stage\":6,\"stageType\":2,\"over\":\"room\",\"changes\":{" + ch + "}}");
                        StatLog.Entry en = StatLog.entry(p, w, row, false);
                        float room = StatLog.nameRoom(p, en.changes);
                        for (String line : en.name) if (StatLog.width(p, line, en.size) > room + 1) over.add(line);
                        least = Math.min(least, en.size);
                        if (en.height() > StatLog.LIST_BOTTOM - StatLog.LIST_TOP) over.add("too tall: " + code);
                        float rr = StatLog.receiptRoom(p, row, "damage");
                        leastReceipt = Math.min(leastReceipt, Math.min(38, 38 * rr / StatLog.width(p, en.name.length > 1 ? en.name[0] + " " + en.name[1] : en.name[0], 38)));
                    }
                }
            ok(over.isEmpty(), lang + ": every name inside its row (smallest lettering " + Math.round(least) + ", in a receipt on one line " + Math.round(leastReceipt) + ")"
                    + (over.isEmpty() ? "" : " " + over));
        }
    }
}
