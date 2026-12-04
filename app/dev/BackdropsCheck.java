package io.github.seandettmann.schoolbag.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

/**
 * Checks the room backdrops (T19c) off the device: the room type to look table, when the look is the
 * default, the cross-fade's maths and snap cases, and, through Render, that room type 1 draws today's
 * floor, every special type draws a different one, the floor's looks (T24b: the backdrop id and the stage row, Greed, the mirror,
 * the curse room's wash, the fades between floors), the Backgrounds setting off draws today's floor
 * everywhere, and a bundle without the bd_* regions draws today's floor (the curse room still tinted).
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.BackdropsCheck <art bundle> <state.json>
 */
public final class BackdropsCheck {
    static int bad = 0;

    static void check(boolean ok, String what) {
        if (!ok) { bad++; System.out.println("FAIL " + what); }
    }

    static final int[] SPECIAL = {2, 3, 7, 8, 9, 10, 12, 13, 14, 15, 18, 19, 21, 24};
    static final int[] PLAIN = {1, 4, 5, 6, 11, 16, 17, 20, 22, 29};

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        table();
        looks();
        fadeMaths();
        floorTables();
        floorFades();
        Path tmp = Files.createTempDirectory("backdropscheck");
        renders(art, a[1], tmp);
        System.out.println(bad == 0 ? "BackdropsCheck ok" : "BackdropsCheck: " + bad + " failed");
        if (bad != 0) System.exit(1);
    }

    static void table() {
        String[][] want = {{"2", "shop"}, {"3", "error"}, {"7", "secret"}, {"8", "secret"}, {"9", "arcade"}, {"10", "curse"},
                {"12", "library"}, {"13", "sacrifice"}, {"14", "devil"}, {"15", "angel"}, {"18", "isaac"}, {"19", "barren"},
                {"21", "dice"}, {"24", "planetarium"}};
        for (String[] w : want) check(Backdrops.lookOfType(Integer.parseInt(w[0])).equals(w[1]), "type " + w[0] + " is " + w[1]);
        for (int t : PLAIN) check(Backdrops.lookOfType(t).equals("default"), "type " + t + " is default");
        check(Backdrops.lookOfType(-1).equals("default") && Backdrops.lookOfType(99).equals("default"), "unknown types are default");
    }

    static void looks() {
        Ui ui = new Ui();
        Json.J s = Json.parse("{\"inRun\":true,\"players\":[{}],\"room\":{\"type\":14}}");
        check(Backdrops.look(s, ui).equals("devil"), "in a run: the room's look");
        ui.roomBackdrops = false;
        check(Backdrops.look(s, ui).equals("default"), "setting off: default");
        ui.roomBackdrops = true;
        ui.outdated = "mod";
        check(Backdrops.look(s, ui).equals("default"), "outdated mod or app: default");
        ui.outdated = null;
        check(Backdrops.look(null, ui).equals("default"), "no state: default");
        check(Backdrops.look(Json.parse("{\"inRun\":false,\"players\":[{}],\"room\":{\"type\":14}}"), ui).equals("default"), "not in a run: default");
        check(Backdrops.look(Json.parse("{\"inRun\":true,\"players\":[],\"room\":{\"type\":14}}"), ui).equals("default"), "no players: default");
        check(Backdrops.look(Json.parse("{\"inRun\":true,\"players\":[{}]}"), ui).equals("default"), "no room: default");
        check(Backdrops.look(Json.parse("{\"inRun\":true,\"players\":[{}],\"room\":{\"index\":3}}"), ui).equals("default"), "no room type: default");
    }

    static void fadeMaths() {
        check(Backdrops.fadeAlpha(0) == 0f, "alpha at 0 ms is 0");
        check(Math.abs(Backdrops.fadeAlpha(250) - 0.5f) < 1e-6, "alpha at 250 ms is 0.5");
        check(Backdrops.fadeAlpha(500) == 1f && Backdrops.fadeAlpha(900) == 1f, "alpha at 500 ms and after is 1");
        check(Backdrops.fadeAlpha(-5) == 0f, "alpha before the change is 0");
        float last = 0;
        boolean up = true;
        for (long t = 0; t <= 500; t += 10) { float v = Backdrops.fadeAlpha(t); if (v < last) up = false; last = v; }
        check(up, "alpha never goes back");
        check(Backdrops.fadeAlpha(100) < 0.2f && Backdrops.fadeAlpha(400) > 0.8f, "smoothstep: slow at the ends");

        Backdrops.Fade f = new Backdrops.Fade();
        check(f.current().equals("default") && !f.fading(0), "a new fade shows the default");
        f.set("devil", 1000, false); // the app's start: the first look is there at once
        check(f.current().equals("devil") && f.previous(1000) == null && f.alpha(1000) == 1f && !f.fading(1000), "first look snaps");
        f.set("devil", 2000, false);
        check(!f.fading(2000), "the same look does not fade");
        f.set("angel", 3000, false);
        check(f.current().equals("angel") && "devil".equals(f.previous(3000)) && f.alpha(3000) == 0f && f.fading(3000), "a change starts a fade, from the old look");
        check(Math.abs(f.alpha(3250) - 0.5f) < 1e-6, "halfway at 250 ms");
        check(f.alpha(3500) == 1f && !f.fading(3500) && f.previous(3500) == null, "done at 500 ms");
        f.set("angel", 4000, false);
        f.set("shop", 5000, true); // a new run, a rejoin or a continue: at once
        check(f.current().equals("shop") && f.previous(5000) == null && !f.fading(5000) && f.alpha(5000) == 1f, "snap shows the look at once");
        f.set("secret", 6000, false);
        f.set("secret", 6100, false); // two rooms with the same look: nothing new
        check(f.fading(6100) && Math.abs(f.alpha(6250) - Backdrops.fadeAlpha(250)) < 1e-6, "a repeated look does not restart the fade");
        f.set("default", 6200, true);
        check(f.current().equals("default") && !f.fading(6200), "snap during a fade drops it");
    }

    // ---- the floor's looks (T24b) ----

    static String lookOf(String json) {
        return Backdrops.look(Json.parse(json), new Ui());
    }

    static String run(int stage, int type, boolean greed, boolean mirrored, String backdrop, int roomType) {
        return "{\"inRun\":true,\"players\":[{}],\"run\":{\"difficulty\":" + (greed ? 2 : 0) + "},\"floor\":{\"stage\":" + stage
                + ",\"stageType\":" + type + "},\"map\":{\"mirrored\":" + mirrored + "},\"room\":{\"type\":" + roomType
                + (backdrop == null ? "" : ",\"backdrop\":" + backdrop) + "}}";
    }

    /** Every look of the 24, with the floor that gives it (stage, type, mirrored). */
    static final Object[][] FLOORS = {
            {"default", 1, 0, false}, {"cellar", 1, 1, false}, {"burning", 1, 2, false}, {"downpour", 1, 4, false}, {"dross", 1, 5, false},
            {"mirror_downpour", 1, 4, true}, {"mirror_dross", 1, 5, true},
            {"caves", 3, 0, false}, {"catacombs", 3, 1, false}, {"flooded", 3, 2, false}, {"mines", 3, 4, false}, {"ashpit", 3, 5, false},
            {"depths", 5, 0, false}, {"necropolis", 5, 1, false}, {"dank", 5, 2, false}, {"mausoleum", 5, 4, false}, {"gehenna", 5, 5, false},
            {"womb", 7, 0, false}, {"utero", 7, 1, false}, {"scarred", 7, 2, false}, {"corpse", 7, 4, false},
            {"bluewomb", 9, 0, false}, {"devil", 10, 0, false}, {"angel", 10, 1, false}, {"darkroom", 11, 0, false}, {"chest", 11, 1, false},
            {"default", 12, 0, false}, {"home", 13, 0, false}};

    static void floorTables() {
        // the stage row, with the stage the other way round too: stage 2 is stage 1's pair
        for (Object[] f : FLOORS) {
            String want = (String) f[0];
            int stage = (Integer) f[1], type = (Integer) f[2];
            boolean mir = (Boolean) f[3];
            check(lookOf(run(stage, type, false, mir, null, 1)).equals(want), "stage " + stage + "/" + type + (mir ? " mirrored" : "") + " is " + want);
            if (stage <= 8 && stage % 2 == 1)
                check(lookOf(run(stage + 1, type, false, mir, null, 1)).equals(want), "stage " + (stage + 1) + "/" + type + (mir ? " mirrored" : "") + " is " + want);
        }
        check(lookOf(run(1, 3, false, false, null, 1)).equals("default") && lookOf(run(3, 3, false, false, null, 1)).equals("caves")
                && lookOf(run(1, 9, false, false, null, 1)).equals("default") && lookOf(run(5, -1, false, false, null, 1)).equals("depths"), "type 3 and out-of-range fall back to type 0");
        check(lookOf(run(14, 0, false, false, null, 1)).equals("default") && lookOf(run(0, 0, false, false, null, 1)).equals("default"), "unknown stages are default");
        check(lookOf("{\"inRun\":true,\"players\":[{}],\"room\":{\"type\":1}}").equals("default"), "no floor, no backdrop: default");
        check(lookOf(run(7, 4, false, false, null, 1)).equals("corpse") && lookOf(run(7, 5, false, false, null, 1)).equals("corpse"), "Corpse for 4 and 5");
        // Greed: stages 1-4 the families, 5 devil, 6 and 7 shop
        String[] greedWant = {"default", "caves", "depths", "womb"};
        for (int st = 1; st <= 4; st++) check(lookOf(run(st, 0, true, false, null, 1)).equals(greedWant[st - 1]), "Greed stage " + st + " is " + greedWant[st - 1]);
        check(lookOf(run(2, 1, true, false, null, 1)).equals("catacombs") && lookOf(run(4, 4, true, false, null, 1)).equals("corpse")
                && lookOf(run(1, 4, true, false, null, 1)).equals("downpour"), "Greed floors follow the type too");
        check(lookOf(run(1, 4, true, true, null, 1)).equals("mirror_downpour"), "Greed mirrored Downpour");
        check(lookOf(run(5, 0, true, false, null, 1)).equals("devil") && lookOf(run(6, 0, true, false, null, 1)).equals("shop")
                && lookOf(run(7, 0, true, false, null, 1)).equals("shop") && lookOf(run(8, 0, true, false, null, 1)).equals("default"), "Greed 5 devil, 6 and 7 shop, 8 default");
        // the mirror changes only downpour and dross
        check(lookOf(run(3, 0, false, true, null, 1)).equals("caves") && lookOf(run(1, 0, false, true, null, 1)).equals("default")
                && lookOf(run(5, 4, false, true, null, 1)).equals("mausoleum") && lookOf(run(3, 4, false, true, null, 1)).equals("mines"), "mirrored changes only downpour and dross");
        // the backdrop id first; Void: follows it, else the stage row
        int[][] ids = {{1, 0}, {2, 1}, {3, 2}, {4, 3}, {5, 4}, {6, 5}, {7, 6}, {8, 7}, {9, 8}, {10, 9}, {11, 10}, {12, 11}, {13, 12}, {14, 13}, {15, 14}, {16, 15}, {17, 16},
                {20, 17}, {28, 17}, {31, 18}, {32, 19}, {58, 19}, {33, 20}, {40, 20}, {41, 20}, {42, 20}, {34, 21}, {43, 21}, {44, 21}, {48, 21}, {45, 22}, {46, 23}, {59, 23}, {47, 24}, {49, 25}, {50, 25}, {51, 25}, {52, 25}, {53, 25}, {54, 25}};
        String[] byId = {"default", "cellar", "burning", "caves", "catacombs", "flooded", "depths", "necropolis", "dank", "womb", "utero", "scarred", "bluewomb",
                "devil", "angel", "darkroom", "chest", "shop", "downpour", "mines", "mausoleum", "corpse", "dross", "ashpit", "gehenna", "home"};
        for (int[] e : ids) {
            check(Backdrops.lookOfBackdrop(e[0]).equals(byId[e[1]]), "backdrop " + e[0] + " is " + byId[e[1]]);
            check(lookOf(run(12, 0, false, false, String.valueOf(e[0]), 1)).equals(byId[e[1]]), "the Void: backdrop " + e[0] + " gives " + byId[e[1]]);
        }
        for (int id : new int[]{0, 18, 19, 21, 22, 23, 24, 25, 26, 27, 29, 30, 35, 36, 37, 38, 39, 55, 56, 57, 60, 61, 62, 99, -1})
            check(Backdrops.lookOfBackdrop(id) == null, "backdrop " + id + " is not a floor id");
        check(lookOf(run(12, 0, false, false, null, 1)).equals("default"), "the Void without a backdrop: the stage row (default)");
        check(lookOf(run(12, 0, false, false, "99", 1)).equals("default") && lookOf(run(3, 0, false, false, "99", 1)).equals("caves")
                && lookOf(run(3, 0, false, false, "36", 1)).equals("caves"), "an unknown backdrop falls back to the stage row (alt-path entrances keep the floor)");
        check(lookOf(run(3, 0, false, false, "31", 1)).equals("downpour"), "the backdrop wins over the stage");
        check(lookOf(run(12, 0, false, true, "31", 1)).equals("mirror_downpour") && lookOf(run(12, 0, false, true, "45", 1)).equals("mirror_dross")
                && lookOf(run(12, 0, false, true, "4", 1)).equals("caves"), "mirrored with a backdrop");
        // room looks win; the default-look types get the floor's
        check(lookOf(run(3, 0, false, false, null, 2)).equals("shop") && lookOf(run(3, 0, false, false, null, 14)).equals("devil")
                && lookOf(run(3, 0, false, false, null, 12)).equals("library") && lookOf(run(3, 0, false, false, "4", 24)).equals("planetarium"), "room looks win over the floor's");
        for (int t : new int[]{1, 4, 5, 6, 11, 16, 17, 20, 22, 29})
            check(lookOf(run(3, 0, false, false, null, t)).equals("caves"), "type " + t + " gets the floor's look");
        check(lookOf(run(3, 0, false, false, null, 10)).equals("caves/curse") && lookOf(run(1, 0, false, false, null, 10)).equals("curse")
                && lookOf(run(1, 4, false, true, null, 10)).equals("mirror_downpour/curse"), "the curse room is the floor's look and the wash");
        Ui off = new Ui();
        off.roomBackdrops = false;
        check(Backdrops.look(Json.parse(run(3, 0, false, false, "4", 1)), off).equals("default") && Backdrops.look(Json.parse(run(3, 0, false, false, "4", 10)), off).equals("default"), "setting off: every floor is default");
        Ui old = new Ui();
        old.outdated = "app";
        check(Backdrops.look(Json.parse(run(3, 0, false, false, "4", 1)), old).equals("default"), "outdated: default");
        check(Backdrops.FLOOR_LOOKS.length == 24, "24 floor looks");
        for (String n : Backdrops.FLOOR_LOOKS) {
            boolean found = false;
            for (Object[] f : FLOORS) if (f[0].equals(n)) found = true;
            check(found, "floor look " + n + " is reachable by a stage row");
        }
    }

    static void floorFades() {
        Ui ui = new Ui();
        Backdrops.Fade f = new Backdrops.Fade();
        f.set(Backdrops.look(Json.parse(run(3, 0, false, false, "4", 1)), ui), 0, true); // joining mid-floor: snaps
        check(f.current().equals("caves") && !f.fading(0) && f.previous(0) == null, "joining mid-floor snaps");
        f.set(Backdrops.look(Json.parse(run(3, 0, false, false, "4", 5)), ui), 1000, false); // another room, same floor
        f.set(Backdrops.look(Json.parse(run(3, 0, false, false, "4", 4)), ui), 1100, false);
        check(!f.fading(1100) && f.alpha(1100) == 1f, "two rooms on the same floor do not fade");
        f.set(Backdrops.look(Json.parse(run(4, 2, false, false, "6", 1)), ui), 2000, false);
        check(f.current().equals("flooded") && "caves".equals(f.previous(2000)) && f.fading(2000) && f.alpha(2000) == 0f
                && Math.abs(f.alpha(2250) - 0.5f) < 1e-6 && !f.fading(2500), "caves to flooded fades over 500 ms");
        f.set(Backdrops.look(Json.parse(run(4, 2, false, false, "6", 9)), ui), 3000, false);
        check(f.current().equals("arcade") && f.fading(3000), "a special room still fades from the floor");
        f.set(Backdrops.look(Json.parse(run(12, 0, false, false, "6", 1)), ui), 4000, false);
        f.set(Backdrops.look(Json.parse(run(12, 0, false, false, "31", 1)), ui), 5000, false);
        check(f.current().equals("downpour") && "flooded".equals(f.previous(5000)), "the Void fades on each room's backdrop change");
        f.set(Backdrops.look(Json.parse(run(1, 4, false, true, "31", 1)), ui), 6000, false);
        check(f.current().equals("mirror_downpour") && "downpour".equals(f.previous(6000)), "entering the mirror world fades");
    }

    // ---- renders, through Render (the default package) ----

    static Method render;

    static byte[] render(File art, String state, Path tmp, String name, String... opts) throws Exception {
        if (render == null) render = Class.forName("Render").getMethod("main", String[].class);
        File out = new File(tmp.toFile(), name + ".png");
        // pinned to the basement (stage 1, type 0, no backdrop) unless a later option says otherwise
        String[] pin = {"stage=1", "stagetype=0", "roombackdrop=none"};
        String[] args = new String[4 + pin.length + opts.length];
        args[0] = art.getPath(); args[1] = state; args[2] = out.getPath(); args[3] = "map";
        System.arraycopy(pin, 0, args, 4, pin.length);
        System.arraycopy(opts, 0, args, 4 + pin.length, opts.length);
        render.invoke(null, (Object) args);
        return Files.readAllBytes(out.toPath());
    }

    /** True when the floor right of the page (x 1222 to 1239, y 560 to 640, away from everything drawn) differs. */
    static boolean floorDiffers(byte[] x, byte[] y) throws Exception {
        BufferedImage p = ImageIO.read(new java.io.ByteArrayInputStream(x)), q = ImageIO.read(new java.io.ByteArrayInputStream(y));
        for (int yy = 560; yy < 640; yy++)
            for (int xx = 1222; xx < 1240; xx++) if (p.getRGB(xx, yy) != q.getRGB(xx, yy)) return true;
        return false;
    }

    /** The floor is the same (the header's floor name differs by stage, so the whole page does not compare). */
    static boolean same(byte[] x, byte[] y) throws Exception { return !floorDiffers(x, y); }

    static String[] floorOpts(Object[] f) {
        java.util.List<String> o = new java.util.ArrayList<>();
        o.add("roomtype=1");
        o.add("stage=" + f[1]);
        o.add("stagetype=" + f[2]);
        if ((Boolean) f[3]) o.add("mirrored=1");
        return o.toArray(new String[0]);
    }

    /** The floor renders: each look differs from the default and from every other; fallbacks. */
    static void floorRenders(File art, String state, Path tmp, byte[] base) throws Exception {
        java.util.LinkedHashMap<String, byte[]> by = new java.util.LinkedHashMap<>();
        for (String n : Backdrops.FLOOR_LOOKS) {
            for (Object[] f : FLOORS) {
                if (!f[0].equals(n)) continue;
                byte[] r = render(art, state, tmp, "fl_" + n, floorOpts(f));
                by.put(n, r);
                check(floorDiffers(base, r), n + " differs from the default floor");
                break;
            }
        }
        String[] names = by.keySet().toArray(new String[0]);
        int pairs = 0;
        for (int i = 0; i < names.length; i++)
            for (int j = i + 1; j < names.length; j++) { pairs++; check(floorDiffers(by.get(names[i]), by.get(names[j])), names[i] + " differs from " + names[j]); }
        System.out.println("floor looks: " + names.length + " rendered, " + pairs + " pairs differ");
        // the backdrop id path renders the same as the stage path
        check(same(by.get("cellar"), render(art, state, tmp, "bd2", "roomtype=1", "roombackdrop=2")), "backdrop 2 renders as the Cellar's stage row");
        check(same(by.get("flooded"), render(art, state, tmp, "bd6", "roomtype=1", "roombackdrop=6", "stage=1")), "the backdrop beats the stage");
        check(same(by.get("caves"), render(art, state, tmp, "bd99", "roomtype=1", "roombackdrop=99", "stage=3")), "backdrop 99 falls back to the stage row");
        check(same(base, render(art, state, tmp, "void", "roomtype=1", "stage=12")), "the Void without a backdrop is the default floor");
        check(same(by.get("downpour"), render(art, state, tmp, "voidbd", "roomtype=1", "stage=12", "roombackdrop=31")), "the Void follows the backdrop");
        // greed
        check(same(by.get("caves"), render(art, state, tmp, "greed2", "roomtype=1", "stage=2", "greed=1")), "Greed stage 2 renders as Caves");
        // the curse room
        byte[] curse = render(art, state, tmp, "curse1", "roomtype=10");
        byte[] cavesCurse = render(art, state, tmp, "curse3", "roomtype=10", "stage=3");
        check(floorDiffers(curse, cavesCurse) && floorDiffers(by.get("caves"), cavesCurse) && floorDiffers(base, curse), "a curse room on Caves differs from Caves and from the Basement's curse room");
        // the setting off: today's floor on every stage
        for (Object[] f : FLOORS) {
            String[] fo = Arrays.copyOf(floorOpts(f), floorOpts(f).length + 1);
            fo[fo.length - 1] = "backdrop=0";
            check(same(base, render(art, state, tmp, "offf" + f[0] + f[1], fo)), "setting off: " + f[0] + " renders as today's floor");
        }
        // the welcome page stays default whatever the floor
        byte[] w1 = render(art, state, tmp, "w1", "welcome=mod_old");
        check(same(w1, render(art, state, tmp, "w3", "welcome=mod_old", "stage=3")), "the welcome page stays default on any floor");
    }

    static void renders(File art, String state, Path tmp) throws Exception {
        byte[] base = render(art, state, tmp, "t1", "roomtype=1");
        for (int t : PLAIN) check(Arrays.equals(base, render(art, state, tmp, "plain" + t, "roomtype=" + t)), "type " + t + " renders as type 1");
        for (int t : SPECIAL) {
            byte[] r = render(art, state, tmp, "t" + t, "roomtype=" + t);
            check(floorDiffers(base, r), "type " + t + " has its own floor");
            check(Arrays.equals(base, render(art, state, tmp, "off" + t, "roomtype=" + t, "backdrop=0")), "type " + t + " with the setting off renders as type 1");
        }
        floorRenders(art, state, tmp, base);
        // a bundle without the bd_* regions: the old one
        Path old = tmp.resolve("oldart");
        Files.createDirectory(old);
        for (File f : art.listFiles()) {
            if (f.getName().equals("regions.json")) continue;
            Files.createSymbolicLink(old.resolve(f.getName()), f.toPath().toAbsolutePath());
        }
        Json.J regions = Json.parse(new String(Files.readAllBytes(new File(art, "regions.json").toPath()), "UTF-8"));
        StringBuilder sb = new StringBuilder("{");
        int kept = 0;
        for (Map.Entry<String, Object> e : regions.map().entrySet()) {
            if (e.getKey().startsWith("bd_")) continue;
            Json.J v = new Json.J(e.getValue());
            sb.append(kept++ == 0 ? "" : ",").append(Json.quote(e.getKey())).append(":[").append(Json.quote(v.at(0).str())).append(',')
                    .append(v.at(1).integer()).append(',').append(v.at(2).integer()).append(',').append(v.at(3).integer()).append(',').append(v.at(4).integer()).append(']');
        }
        Files.write(old.resolve("regions.json"), sb.append('}').toString().getBytes("UTF-8"));
        File oldArt = old.toFile();
        byte[] oldBase = render(oldArt, state, tmp, "old1", "roomtype=1");
        check(Arrays.equals(base, oldBase), "an old bundle draws type 1 as before");
        byte[] oldCurse = render(oldArt, state, tmp, "oldcurse", "roomtype=10");
        for (Object[] f : FLOORS) {
            String[] fo = floorOpts(f);
            check(same(oldBase, render(oldArt, state, tmp, "oldf" + f[0] + f[1], fo)), "an old bundle draws the " + f[0] + " floor as today's");
        }
        check(same(oldCurse, render(oldArt, state, tmp, "oldcurse3", "roomtype=10", "stage=3")), "an old bundle draws a curse room on Caves as the curse room");
        for (int t : SPECIAL) {
            byte[] r = render(oldArt, state, tmp, "old" + t, "roomtype=" + t);
            if (t == 10) check(floorDiffers(oldBase, r), "an old bundle still tints the curse room");
            else check(Arrays.equals(oldBase, r), "an old bundle draws type " + t + " like type 1");
        }
    }
}
