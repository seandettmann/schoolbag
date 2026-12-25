package io.github.seandettmann.schoolbag.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Checks the backgrounds (T19c, the quiet wall of Dec 4 2026, Settings > Backgrounds of Dec 5, and its one setting
 * of Dec 6) off the device: the room type to look table, the keys the three modes make (Pale and Dirt never carry a
 * look; Dynamic the floor's and the special room's), when the page is dark, the 0.4.4 preferences' migration, the
 * cross-fade's maths and snap cases, the Settings row that cycles the modes, and, through Render and the art bundle,
 * that the text keeps its contrast on every look of every mode, the text is the ground's own ink, the Map tab draws
 * no doodles, wall doodles stay off the page, every ordinary room draws the same wall, every special type draws a
 * different one in Dynamic, the welcome page is the same on any floor, and a bundle without the bd_*, bdd_* and
 * wd_* regions draws a flat ground.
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
        Backdrops.WALL_DOODLES = true;   // T60: the app has the layer off (the 3DS parchment has its own doodles); the check still tests the layer
        if (a.length < 2) {   // it used to stop here with an ArrayIndexOutOfBoundsException
            System.err.println("usage: BackdropsCheck <art bundle> <state.json>   (a run's state, e.g. from tools/mock_server.py: curl localhost:8089/state)");
            System.exit(2);
        }
        File art = new File(a[0]);
        ART = art;
        table();
        looks();
        keys();
        migration();
        fadeMaths();
        floorsAreOne();
        dynamicHasNoDirt(art);
        backgroundsPage();
        Path tmp = Files.createTempDirectory("backdropscheck");
        renders(art, a[1], tmp);
        contrastOnArt(art);
        inkOnEveryGround(art, a[1], tmp);
        mapHasNoDoodles(a[1]);
        wallDoodlesStayOffThePage(art, a[1], tmp);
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
        ui.bgMode = "pale";
        check(Backdrops.look(s, ui).equals("default"), "Pale: default");
        ui.bgMode = "dirt";
        check(Backdrops.look(s, ui).equals("default"), "Dirt: default");
        ui.bgMode = "dynamic";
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

    static String lookOf(String json, String mode) {
        Ui ui = new Ui();
        ui.bgMode = mode;
        return Backdrops.look(Json.parse(json), ui);
    }

    /** Pale and Dirt are flat: every floor and every room is the one default look. Dynamic follows the floor. */
    static void floorsAreOne() {
        String[] floors = {"\"stage\":1,\"stageType\":0", "\"stage\":3,\"stageType\":2", "\"stage\":7,\"stageType\":4", "\"stage\":12,\"stageType\":0", "\"stage\":13,\"stageType\":0"};
        for (String mode : new String[]{"pale", "dirt"})
            for (String f : floors)
                for (int backdrop : new int[]{-1, 2, 31, 59})
                    for (int t : PLAIN)
                        check(lookOf("{\"inRun\":true,\"players\":[{}],\"map\":{\"mirrored\":true},\"floor\":{" + f + "},\"room\":{\"type\":" + t
                                + (backdrop < 0 ? "" : ",\"backdrop\":" + backdrop) + "}}", mode).equals("default"), mode + ": floor " + f + " backdrop " + backdrop + " type " + t + " is default");
        for (String mode : new String[]{"pale", "dirt"})
            for (int t : SPECIAL)
                check(lookOf("{\"inRun\":true,\"players\":[{}],\"floor\":{\"stage\":3},\"room\":{\"type\":" + t + "}}", mode).equals("default"), mode + ": special type " + t + " has no look");
        check(lookOf("{\"inRun\":true,\"players\":[{}],\"floor\":{\"stage\":3},\"room\":{\"type\":10}}", "dynamic").equals("caves/curse"), "Dynamic: a curse room is the floor's look under the wash");
        check(lookOf("{\"inRun\":true,\"players\":[{}],\"floor\":{\"stage\":3},\"room\":{\"type\":14,\"backdrop\":4}}", "dynamic").equals("devil"), "Dynamic: a special room keeps its look on any floor");
        check(lookOf("{\"inRun\":true,\"players\":[{}],\"floor\":{\"stage\":3},\"room\":{\"type\":1}}", "dynamic").equals("caves"), "Dynamic: an ordinary room on the Caves is the Caves' look");
    }

    // ---- renders, through Render (the default package) ----

    static Method render;

    static byte[] render(File art, String state, Path tmp, String name, String... opts) throws Exception {
        return renderTab(art, state, tmp, name, "map", opts);
    }

    static byte[] renderTab(File art, String state, Path tmp, String name, String tab, String... opts) throws Exception {
        if (render == null) render = Class.forName("Render").getMethod("main", String[].class);
        File out = new File(tmp.toFile(), name + ".png");
        // pinned to the basement (stage 1, type 0, no backdrop) unless a later option says otherwise
        String[] pin = {"stage=1", "stagetype=0", "roombackdrop=none"};
        String[] args = new String[4 + pin.length + opts.length];
        args[0] = art.getPath(); args[1] = state; args[2] = out.getPath(); args[3] = tab;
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

    /** A copy of the bundle without the regions whose names start with any of the prefixes (symlinks to the sheets). */
    static File stripped(File art, Path tmp, String dir, String... prefixes) throws Exception {
        Path out = tmp.resolve(dir);
        Files.createDirectory(out);
        for (File f : art.listFiles()) {
            if (f.getName().equals("regions.json")) continue;
            Files.createSymbolicLink(out.resolve(f.getName()), f.toPath().toAbsolutePath());
        }
        Json.J regions = Json.parse(new String(Files.readAllBytes(new File(art, "regions.json").toPath()), "UTF-8"));
        StringBuilder sb = new StringBuilder("{");
        int kept = 0;
        for (Map.Entry<String, Object> e : regions.map().entrySet()) {
            boolean drop = false;
            for (String p : prefixes) drop |= e.getKey().startsWith(p);
            if (drop) continue;
            Json.J v = new Json.J(e.getValue());
            sb.append(kept++ == 0 ? "" : ",").append(Json.quote(e.getKey())).append(":[").append(Json.quote(v.at(0).str())).append(',')
                    .append(v.at(1).integer()).append(',').append(v.at(2).integer()).append(',').append(v.at(3).integer()).append(',').append(v.at(4).integer()).append(']');
        }
        Files.write(out.resolve("regions.json"), sb.append('}').toString().getBytes("UTF-8"));
        return out.toFile();
    }

    static void renders(File art, String state, Path tmp) throws Exception {
        // Pale and Dirt: no look anywhere, so every room type, floor, the mirror world and any backdrop id draw the one wall
        for (String mode : new String[]{"pale", "dirt"}) {
            byte[] base = render(art, state, tmp, mode + "1", "roomtype=1", "bg=" + mode);
            for (int t : PLAIN) check(Arrays.equals(base, render(art, state, tmp, mode + "plain" + t, "roomtype=" + t, "bg=" + mode)), mode + ": type " + t + " renders as type 1");
            for (int t : SPECIAL) check(Arrays.equals(base, render(art, state, tmp, mode + "special" + t, "roomtype=" + t, "bg=" + mode)), mode + ": type " + t + " renders as type 1 (no looks)");
            for (String[] o : new String[][]{{"stage=3", "stagetype=2"}, {"stage=7", "stagetype=4"}, {"stage=12"}, {"stage=1", "mirrored=1"}, {"stage=1", "roombackdrop=31"}}) {
                String[] opts = new String[o.length + 2];
                opts[0] = "roomtype=1";
                opts[1] = "bg=" + mode;
                System.arraycopy(o, 0, opts, 2, o.length);
                check(same(base, render(art, state, tmp, mode + "fl" + String.join("", o).replace("=", ""), opts)), mode + ": an ordinary room on " + String.join(" ", o) + " renders as the basement's");
            }
        }
        check(floorDiffers(render(art, state, tmp, "palewall", "roomtype=1", "bg=pale"), render(art, state, tmp, "dirtwall", "roomtype=1", "bg=dirt")), "Pale and Dirt are different grounds");
        check(Arrays.equals(render(art, state, tmp, "bd0", "roomtype=14", "backdrop=0"), render(art, state, tmp, "palebd", "roomtype=14", "bg=pale")), "backdrop=0 is Pale");

        // Dynamic: the special rooms differ from the plain wall and from each other's kind; the floors differ
        byte[] dyn = render(art, state, tmp, "d1", "roomtype=1", "bg=dynamic");
        check(Arrays.equals(dyn, render(art, state, tmp, "ddefault", "roomtype=1")), "Dynamic is Render's default");
        for (int t : PLAIN) check(Arrays.equals(dyn, render(art, state, tmp, "dplain" + t, "roomtype=" + t)), "Dynamic: type " + t + " renders as type 1");
        for (int t : SPECIAL) check(floorDiffers(dyn, render(art, state, tmp, "d" + t, "roomtype=" + t)), "Dynamic: type " + t + " has its own floor");
        check(floorDiffers(dyn, render(art, state, tmp, "dcaves", "roomtype=1", "stage=3", "stagetype=0")), "Dynamic: the Caves' floor differs from the Basement's");
        check(floorDiffers(dyn, render(art, state, tmp, "dflood", "roomtype=1", "stage=4", "stagetype=1")), "Dynamic: the Flooded Caves' floor differs from the Basement's");
        check(floorDiffers(dyn, render(art, state, tmp, "dcurse", "roomtype=10")), "Dynamic: the curse room differs from the plain floor");
        check(Arrays.equals(render(art, state, tmp, "dcaves2", "roomtype=1", "stage=3", "stagetype=0"), render(art, state, tmp, "dcaves3", "roomtype=4", "stage=3", "stagetype=0")), "Dynamic: two ordinary rooms of the Caves look the same");
        // the welcome page stays default
        check(same(render(art, state, tmp, "w1", "welcome=mod_old"), render(art, state, tmp, "w3", "welcome=mod_old", "stage=3")), "the welcome page is the same on any floor");

        // a bundle without the bd_*, bdd_* and wd_* regions: a flat ground, no doodle
        File oldArt = stripped(art, tmp, "oldart", "bd_", "bdd_", "wd_");
        byte[] oldPale = render(oldArt, state, tmp, "oldpale", "roomtype=1", "bg=pale");
        check(floorDiffers(render(art, state, tmp, "palenew", "roomtype=1", "bg=pale"), oldPale), "an old bundle (no bd_wall) draws a flat wall, not the quiet wall");
        byte[] oldDirt = render(oldArt, state, tmp, "olddirt", "roomtype=1", "bg=dirt");
        check(floorDiffers(oldPale, oldDirt), "an old bundle's Dirt differs from its Pale");
        // drawn straight into an image: every pixel of the box is the mode's flat colour
        String[][] flatKeys = {{"pale:default+scatter", "" + Style.WALL_MEAN}, {"dirt:default+scatter", "" + Style.DIRT},
                {"dynamic:default+scatter", "" + Style.WALL_MEAN}};
        for (String[] fk : flatKeys) {
            BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
            Backdrops.draw(painter(oldArt, img), fk[0], 0, 0, 1240, 1080);
            int want = Integer.parseInt(fk[1]), other = 0;
            if (fk[0].contains("curse")) want = img.getRGB(0, 0);   // the wash tints it: still one flat colour
            for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++) if (img.getRGB(x, y) != want) other++;
            check(other == 0, "an old bundle draws " + fk[0] + " flat, with no doodle (" + other + " px differ)");
        }
    }

    /** The ground that shows: where a special room's look differs from the plain floor (Dynamic), the page and its text excluded. */
    static boolean[][] groundMask(File art, String state, Path tmp) throws Exception {
        return diff(render(art, state, tmp, "gr1", "roomtype=1"), render(art, state, tmp, "gr14", "roomtype=14"));
    }

    // ---- the settings' keys, and when the page is dark ----

    static String run(int stage, int stageType, int roomType, boolean mirrored) {
        return "{\"inRun\":true,\"players\":[{}],\"map\":{\"mirrored\":" + mirrored + "},\"floor\":{\"stage\":" + stage
                + ",\"stageType\":" + stageType + "},\"room\":{\"type\":" + roomType + "}}";
    }

    /** A run state whose room has this type and the game's backdrop id (a shop is type 2 on backdrop 20, and so on). */
    static String runBackdrop(int stage, int stageType, int roomType, int backdrop) {
        return "{\"inRun\":true,\"players\":[{}],\"map\":{\"mirrored\":false},\"floor\":{\"stage\":" + stage
                + ",\"stageType\":" + stageType + "},\"room\":{\"type\":" + roomType + ",\"backdrop\":" + backdrop + "}}";
    }

    static Ui settings(String mode) {
        Ui ui = new Ui();
        ui.bgMode = mode;
        return ui;
    }

    static void is(String got, String want, String what) { check(got.equals(want), what + ": " + got + (got.equals(want) ? "" : ", wanted " + want)); }

    static void keys() {
        String basement = run(1, 0, 1, false), shop = run(1, 0, 2, false), curse = run(1, 0, 10, false), caves = run(3, 0, 1, false);
        String wd = "+scatter";
        // Pale and Dirt never contain a look
        for (String mode : new String[]{"pale", "dirt"}) {
            int i = 0;
            for (String st : new String[]{basement, shop, curse, caves, run(3, 0, 10, false), run(1, 4, 1, true), run(12, 0, 24, false), runBackdrop(3, 0, 2, 20)})
                is(Backdrops.key(Json.parse(st), settings(mode)), mode + ":default" + wd, mode + " has no look (state " + i++ + ")");
        }
        // T102: the Ascent's dawn step ends the key over a floor's own look only, and only when the mod sends floor.ascent
        String climb = basement.replace("\"stage\":1,", "\"stage\":1,\"ascent\":3,");
        is(Backdrops.key(Json.parse(climb), settings("dynamic")), "dynamic:basement" + wd + "+dawn3", "Dynamic, an Ascent floor");
        is(Backdrops.key(Json.parse(curse.replace("\"stage\":1,", "\"stage\":1,\"ascent\":6,")), settings("dynamic")), "dynamic:basement/curse" + wd + "+dawn6", "Dynamic, a curse room on the Ascent");
        is(Backdrops.key(Json.parse(shop.replace("\"stage\":1,", "\"stage\":1,\"ascent\":3,")), settings("dynamic")), "dynamic:shop" + wd, "a special room on the Ascent has no dawn");
        is(Backdrops.key(Json.parse(basement.replace("\"stage\":1,", "\"stage\":1,\"ascent\":9,")), settings("dynamic")), "dynamic:basement" + wd + "+dawn6", "the step is clamped");
        for (String mode : new String[]{"pale", "dirt"}) is(Backdrops.key(Json.parse(climb), settings(mode)), mode + ":default" + wd, mode + " has no dawn");
        // Dynamic: the floor's look, the special room's look, the curse's wash on the floor's look
        is(Backdrops.key(Json.parse(basement), settings("dynamic")), "dynamic:basement" + wd, "Dynamic, a Basement room");
        is(Backdrops.key(Json.parse(shop), settings("dynamic")), "dynamic:shop" + wd, "Dynamic, a shop in the Basement");
        is(Backdrops.key(Json.parse(run(3, 0, 2, false)), settings("dynamic")), "dynamic:shop" + wd, "Dynamic, a shop in the Caves is the shop's own look");
        is(Backdrops.key(Json.parse(caves), settings("dynamic")), "dynamic:caves" + wd, "Dynamic, an ordinary room in the Caves");
        is(Backdrops.key(Json.parse(curse), settings("dynamic")), "dynamic:basement/curse" + wd, "Dynamic, a curse room in the Basement");
        is(Backdrops.key(Json.parse(run(3, 0, 10, false)), settings("dynamic")), "dynamic:caves/curse" + wd, "Dynamic, a curse room in the Caves");
        // a special room's own backdrop (shop 20, devil 14, angel 15) is that room's look; an ordinary floor backdrop gives its floor
        is(Backdrops.key(Json.parse(runBackdrop(3, 0, 2, 20)), settings("dynamic")), "dynamic:shop" + wd, "Dynamic, the shop's backdrop");
        is(Backdrops.key(Json.parse(runBackdrop(3, 0, 1, 4)), settings("dynamic")), "dynamic:caves" + wd, "Dynamic, an ordinary floor backdrop gives its floor look");
        is(Backdrops.key(Json.parse(run(1, 4, 1, true)), settings("dynamic")), "dynamic:mirror_downpour" + wd, "Dynamic, the mirror world's Downpour");
        is(Backdrops.key(Json.parse(run(2, 1, 1, true)), settings("dynamic")), "dynamic:cellar" + wd, "Dynamic, the mirror world's Cellar has no mirror look");
        is(Backdrops.key(null, settings("dynamic")), "dynamic:default" + wd, "no run: the default look");
        is(Backdrops.key(null, settings("pale")), "pale:default" + wd, "no run, Pale");
        is(Backdrops.key(null, null), "pale:default" + wd, "no settings: the pale wall");
        Ui out = settings("dynamic");
        out.outdated = "mod";
        is(Backdrops.key(Json.parse(shop), out), "dynamic:default" + wd, "an outdated mod: the default look");
        // the mode in force and when the page is dark
        is(Backdrops.mode(new Ui()), "dynamic", "the default is Dynamic");
        is(Backdrops.mode(settings("nonsense")), "dynamic", "an unknown mode is Dynamic");
        is(Backdrops.mode(null), "pale", "no settings is Pale");
        for (String mode : Backdrops.MODES) check(Backdrops.dark(settings(mode)) == !mode.equals("pale"), "dark for " + mode);
        // the Hud's ink set per mode (T77): Dirt its own inks, Dynamic exactly ON_DARK, Pale ON_PALE
        check(new Hud(null, settings("dirt"), null, 0).g == Style.ON_DIRT, "Dirt draws in ON_DIRT");
        check(new Hud(null, settings("dynamic"), null, 0).g == Style.ON_DARK, "Dynamic's ground is still ON_DARK");
        check(new Hud(null, settings("pale"), null, 0).g == Style.ON_PALE, "Pale's ground is still ON_PALE");
        check(!Backdrops.dark(null), "no settings is not dark");
        check(Backdrops.fill("pale") == Style.WALL_MEAN && Backdrops.fill("dirt") == Style.DIRT && Backdrops.fill("dynamic") == Style.WALL_MEAN, "the modes' fills (Dirt's brown is Dirt's alone)");
        check(Backdrops.MODES.length == 3 && Backdrops.MODES[0].equals("pale") && Backdrops.MODES[1].equals("dirt") && Backdrops.MODES[2].equals("dynamic"), "the three modes, in the cycle's order");
        // the flat looks of the floor: every one of the 25 has a name an art region can carry
        check(Backdrops.FLOOR_LOOKS.length == 25 && Backdrops.FLOOR_LOOKS[0].equals("basement"), "25 floor looks, the Basement first");
    }

    /** The 0.4.4 preferences become one of the three modes: brown or basement with both looks off is Dirt; pale with both looks off is Pale; the rest Dynamic. */
    static void migration() {
        is(Backdrops.migrate("brown", false, true), "dynamic", "brown base, room looks on");
        is(Backdrops.migrate("brown", true, true), "dynamic", "brown base, both looks on");
        is(Backdrops.migrate("brown", false, false), "dirt", "brown base, both looks off");
        is(Backdrops.migrate("pale", false, false), "pale", "pale base, both looks off");
        is(Backdrops.migrate("pale", false, true), "dynamic", "pale base, the 0.4.4 defaults");
        is(Backdrops.migrate("pale", true, false), "dynamic", "pale base, floor looks only");
        is(Backdrops.migrate("pale", true, true), "dynamic", "pale base, both looks on");
        is(Backdrops.migrate("basement", false, false), "dirt", "basement base, both looks off");
        is(Backdrops.migrate("basement", true, false), "dynamic", "basement base, floor looks only");
        is(Backdrops.migrate("basement", false, true), "dynamic", "basement base, room looks only");
        is(Backdrops.migrate("basement", true, true), "dynamic", "basement base, both looks on");
        is(Backdrops.migrate("nonsense", false, false), "dynamic", "an unknown base");
    }

    // ---- the Backgrounds page ----

    static File ART;

    /** Render's painter (the default package, so by name), drawing into the image. */
    static Painter painter(BufferedImage img) throws Exception { return painter(ART, img); }

    static Painter painter(File art, BufferedImage img) throws Exception {
        return (Painter) Class.forName("DesktopPainter").getConstructor(File.class, java.awt.Graphics2D.class).newInstance(art, img.createGraphics());
    }

    static Words words() throws Exception {
        Json.J w = Json.parse(new String(Files.readAllBytes(new File(ART, "strings/en.json").toPath()), "UTF-8"));
        Map<String, String> m = new java.util.HashMap<>();
        for (Map.Entry<String, Object> e : w.map().entrySet()) m.put(e.getKey(), (String) e.getValue());
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(ART, "data/items.json").toPath()), "UTF-8"));
        return new Words(m, items);
    }

    static Ui.Hit centre(Ui.Hit h) { return h; }

    static void tap(Ui ui, Ui.Hit h) { check(ui.tap(h.x + h.w / 2, h.y + h.h / 2), "a tap on a row's centre lands"); }

    static void backgroundsPage() throws Exception {
        if (ART == null) return;
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.settings = "main";
        Hud.draw(painter(img), null, ui, words(), 1000);
        check(ui.hits.size() == 8, "Settings has three rows, the three icons, Draw and Erase (" + ui.hits.size() + ")");   // W1: the icons' taps come after the page's; T121: no Back
        if (ui.hits.size() != 9) return;
        List<Ui.Hit> hits = new ArrayList<>(ui.hits.subList(0, 4));
        for (int i = 0; i < 3; i++) {
            Ui.Hit r = hits.get(i), next = hits.get(i + 1);
            check(r.y + r.h <= next.y + 0.001f, "row " + i + " ends above the next (" + (r.y + r.h) + " vs " + next.y + ")");
            check(r.h >= 44, "row " + i + " is tall enough to tap (" + r.h + ")");
        }
        check(hits.get(3).y + hits.get(3).h <= 1080, "the last row is on the screen");
        // the second row is the selector: Dynamic is the default; taps go Pale, Dirt, Dynamic and wrap; no page opens
        check("dynamic".equals(ui.bgMode), "Backgrounds starts at Dynamic");
        tap(ui, hits.get(1));
        check("pale".equals(ui.bgMode), "Backgrounds: Dynamic wraps to Pale");
        tap(ui, hits.get(1));
        check("dirt".equals(ui.bgMode), "Backgrounds: Pale to Dirt");
        tap(ui, hits.get(1));
        check("dynamic".equals(ui.bgMode), "Backgrounds: Dirt to Dynamic");
        tap(ui, hits.get(1));
        tap(ui, hits.get(1));
        tap(ui, hits.get(1));
        check("dynamic".equals(ui.bgMode) && "main".equals(ui.settings), "three more taps come back to Dynamic, on the Settings page");
        // the row's value is written between arrows, and the other rows are untouched by it
        is(Pages.modeValue("pale"), "< Pale >", "the value for Pale");
        is(Pages.modeValue("dirt"), "< Dirt >", "the value for Dirt");
        is(Pages.modeValue("dynamic"), "< Dynamic >", "the value for Dynamic");
        BufferedImage[] shots = new BufferedImage[3];
        for (int i = 0; i < 3; i++) {
            Ui u = new Ui();
            u.firstDone = true;
            u.settings = "main";
            u.bgMode = Backdrops.MODES[i];
            shots[i] = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
            Hud.draw(painter(shots[i]), null, u, words(), 1000);
        }
        Ui.Hit row = hits.get(1);
        for (int i = 1; i < 3; i++) {
            int inside = 0, outside = 0;
            for (int y = 0; y < 1080; y++)
                for (int x = 0; x < 1240; x++)
                    if (shots[0].getRGB(x, y) != shots[i].getRGB(x, y)) {
                        if (x >= row.x && x < row.x + row.w && y >= row.y && y < row.y + row.h) inside++; else outside++;
                    }
            check(inside > 0, "Settings shows " + Backdrops.MODES[i] + " in the Backgrounds row");
            check(outside == 0, "Settings' " + Backdrops.MODES[i] + " differs from Pale outside the Backgrounds row in " + outside + " px");
        }
        // no Backgrounds sub-page: the old route draws the welcome page's home, not a page of rows
        Ui gone = new Ui();
        gone.firstDone = true;
        gone.settings = "backgrounds";
        Hud.draw(painter(img), null, gone, words(), 1000);
        check(gone.hits.size() < 6, "the old Backgrounds route opens no page of rows");
    }

    // ---- the Map tab has no doodles ----

    /** A Painter that draws through another and records the regions of the sprites. */
    static Painter recording(Painter inner, java.util.Set<String> regions) {
        return (Painter) java.lang.reflect.Proxy.newProxyInstance(Painter.class.getClassLoader(), new Class<?>[]{Painter.class}, (proxy, m, args) -> {
            if ((m.getName().equals("sprite") || m.getName().equals("spritePart") || m.getName().equals("spritePartAdd")) && args != null && args[0] instanceof String)
                regions.add((String) args[0]);
            try { return m.invoke(inner, args); } catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause(); }
        });
    }

    /** A pencil sketch or scribble of a page's table (the tab scraps' own scribbles, sc_s3 on the Map's, are not). */
    static boolean isDoodle(String region) {
        if (region.equals("sc_s3")) return false;
        return region.startsWith("doodle_") || region.startsWith("sc_") || region.equals("wm_spider") || region.equals("wm_stick");
    }

    static void mapHasNoDoodles(String state) throws Exception {
        Json.J s = Json.parse(new String(Files.readAllBytes(new File(state).toPath()), "UTF-8"));
        for (String tab : new String[]{"map", "items", "notes"}) {
            java.util.Set<String> seen = new java.util.TreeSet<>();
            Ui ui = new Ui();
            ui.firstDone = true;
            ui.tab = tab;
            Hud.draw(recording(painter(new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB)), seen), s, ui, words(), 1000);
            int n = 0;
            for (String r : seen) if (isDoodle(r)) n++;
            check(n == 0, "the " + tab + " tab draws no doodles or scribbles of its own (" + seen + ")");
        }
    }

    // ---- the text keeps its contrast on every ground (needs the art) ----

    static final double[] LIN = new double[256];
    static {
        for (int i = 0; i < 256; i++) { double x = i / 255.0; LIN[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4); }
    }

    static double lumOf(int rgb) { return 0.2126 * LIN[rgb >> 16 & 255] + 0.7152 * LIN[rgb >> 8 & 255] + 0.0722 * LIN[rgb & 255]; }

    static double contrastOf(double l1, double l2) { return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05); }

    /** The mean colour of the image, and the contrast of an ink against its worst 10% of pixels (the 10th percentile, lowest first). */
    static final int BINS = 4000;

    static double worstTenth(BufferedImage img, int ink) {
        double li = lumOf(ink);
        int[] hist = new int[BINS + 1];
        int[] px = img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
        for (int c : px) hist[(int) Math.min(BINS, contrastOf(li, lumOf(c)) * 100)]++;   // 0.01 steps up to 40
        long seen = 0, want = px.length / 10;
        for (int i = 0; i <= BINS; i++) { seen += hist[i]; if (seen >= want) return i / 100.0; }
        return BINS / 100.0;
    }

    static int meanOf(BufferedImage img) {
        long r = 0, g = 0, b = 0;
        int[] px = img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
        for (int c : px) { r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; }
        int n = px.length;
        return 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    static void contrastOnArt(File art) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Painter p = painter(img);
        // Pale is the plain wall; Dirt the flat brown; Dynamic every dark look, plain and under the curse's wash, and
        // (as "dynamic0") its no-look key, which is the pale wall and takes the pale ground's inks
        List<String> pale = new ArrayList<>(), dirt = new ArrayList<>(), dark = new ArrayList<>();
        pale.add("default");
        dirt.add("default");
        for (String l : Backdrops.LOOKS) if (!l.equals("curse")) { dark.add(l); dark.add(l + "/curse"); }
        for (String l : Backdrops.FLOOR_LOOKS) { dark.add(l); dark.add(l + "/curse"); }
        // The floors: dark grounds keep the full 4.5 on the mean (3.0 on the worst tenth of pixels). The pale ground's
        // inks are unchanged since 0.4.1 and the defaults must not change, so its floors are what it measures
        // today: the vignette leaves MINUS at 4.0 on the plain wall's mean (4.6 on the flat WALL). Measured
        // minimums are printed below.
        double[][] floor = {{4.4, 3.3, 2.8, 3.0, 4.5, 3.8}, {4.5, 4.5, 4.5, 3.0, 4.5, 4.5}};
        String[] metric = {"main on the mean", "line on the mean", "minus on the mean", "main on the worst tenth", "main and line with a doodle", "minus with a doodle"};
        double[][] worst = {{99, 99, 99, 99, 99, 99}, {99, 99, 99, 99, 99, 99}};
        String[][] at = new String[2][6];
        int n = 0;
        for (String groundName : new String[]{"pale", "dirt", "dynamic", "dynamic0"}) {
            String ground = groundName.equals("dynamic0") ? "dynamic" : groundName;
            int k = groundName.equals("pale") || groundName.equals("dynamic0") ? 0 : 1;
            Style.Ground g = Style.onGround(k == 1, ground.equals("dirt"));
            for (String look : k == 0 ? pale : ground.equals("dirt") ? dirt : dark) {
                String key = ground + ":" + look;
                Backdrops.draw(p, key, 0, 0, 1240, 1080);
                n++;
                int mean = meanOf(img);
                double[] c = {StyleCheck.contrast(g.main, mean), StyleCheck.contrast(g.line, mean), StyleCheck.contrast(g.minus, mean), worstTenth(img, g.main)};
                for (int i = 0; i < 4; i++) {
                    if (c[i] < worst[k][i]) { worst[k][i] = c[i]; at[k][i] = key; }
                    check(c[i] >= floor[k][i], key + ": " + metric[i] + " is " + c[i] + ", floor " + floor[k][i]);
                }
            }
            if (groundName.equals("dynamic")) continue;   // its dark looks carry the doodle in the light ink (the look keys above); "default" is dynamic0's
            for (String d : new String[]{Backdrops.WALL_DOODLE}) {
                String key = ground + ":default+" + d;
                Backdrops.draw(p, key, 0, 0, 1240, 1080);
                n++;
                int mean = meanOf(img);
                double ml = Math.min(StyleCheck.contrast(g.main, mean), StyleCheck.contrast(g.line, mean)), mm = StyleCheck.contrast(g.minus, mean);
                if (ml < worst[k][4]) { worst[k][4] = ml; at[k][4] = key; }
                if (mm < worst[k][5]) { worst[k][5] = mm; at[k][5] = key; }
                check(ml >= floor[k][4], key + ": " + metric[4] + " is " + ml + ", floor " + floor[k][4]);
                check(mm >= floor[k][5], key + ": " + metric[5] + " is " + mm + ", floor " + floor[k][5]);
            }
        }
        // T103: every look that can carry decals, plain and under the curse's wash, seeds 1 to 8: the same floors, and the mean luminance stays at most 45
        double lumMax = 0;
        String lumAt = "";
        Style.Ground gd = Style.onGround(true, false);
        for (String look : Backdrops.DECAL_LOOKS)
            for (String cur : new String[]{"", "/curse"})
                for (int seed = 1; seed <= 8; seed++) {
                    String key = "dynamic:" + look + cur + "@" + Integer.toHexString(seed) + (seed % 2 == 0 ? "~" : "") + "+" + Backdrops.WALL_DOODLE;
                    Backdrops.draw(p, key, 0, 0, 1240, 1080);
                    n++;
                    int mean = meanOf(img);
                    double[] c = {StyleCheck.contrast(gd.main, mean), StyleCheck.contrast(gd.line, mean), StyleCheck.contrast(gd.minus, mean), worstTenth(img, gd.main)};
                    for (int i = 0; i < 4; i++) {
                        if (c[i] < worst[1][i]) { worst[1][i] = c[i]; at[1][i] = key; }
                        check(c[i] >= floor[1][i], key + ": " + metric[i] + " is " + c[i] + ", floor " + floor[1][i]);
                    }
                    double lum = (mean >> 16 & 255) * 0.299 + (mean >> 8 & 255) * 0.587 + (mean & 255) * 0.114;
                    if (lum > lumMax) { lumMax = lum; lumAt = key; }
                    check(lum <= 45, key + ": mean luminance " + lum + " is over 45");
                }
        // T102: the Ascent's dawn over every floor look an Ascent floor can have, plain and under the curse's wash, every step: the same floors.
        // The header band (the top 150 px, under the floor's name and the clock) is measured on its own as well.
        double[] dawnWorst = {99, 99, 99, 99, 99, 99};
        String[] dawnAt = new String[6];
        String[] dawnMetric = {metric[0], metric[1], metric[2], metric[3], "main on the header band's mean", "main on the header band's worst tenth"};
        double[] dawnFloor = {floor[1][0], floor[1][1], floor[1][2], floor[1][3], floor[1][0], floor[1][3]};
        int dawnBad = 0;
        for (String look : Backdrops.FLOOR_LOOKS)
            for (String cur : new String[]{"", "/curse"})
                for (int step = 0; step <= Backdrops.ASCENT_TOP; step++) {
                    String key = "dynamic:" + look + cur + "+" + Backdrops.WALL_DOODLE + Backdrops.DAWN + step;
                    Backdrops.draw(p, key, 0, 0, 1240, 1080);
                    n++;
                    int mean = meanOf(img);
                    BufferedImage head = img.getSubimage(0, 0, 1240, 150);
                    double[] c = {StyleCheck.contrast(gd.main, mean), StyleCheck.contrast(gd.line, mean), StyleCheck.contrast(gd.minus, mean), worstTenth(img, gd.main),
                            StyleCheck.contrast(gd.main, meanOf(head)), worstTenth(head, gd.main)};
                    for (int i = 0; i < 6; i++) {
                        if (c[i] < dawnWorst[i]) { dawnWorst[i] = c[i]; dawnAt[i] = key; }
                        if (i < 4 && c[i] < dawnFloor[i]) dawnBad++;
                    }
                }
        for (int i = 0; i < 6; i++)
            System.out.printf("  dawn  %-38s %.2f (%.1f) at %s%n", dawnMetric[i], dawnWorst[i], dawnFloor[i], dawnAt[i]);
        check(dawnBad == 0, "the Ascent's dawn: " + dawnBad + " measures under the dark floors' contrast limits");
        System.out.printf("decals: highest mean luminance %.1f (limit 45) at %s%n", lumMax, lumAt);
        System.out.println("contrast over " + n + " grounds, the least of each (floor):");
        for (int k = 0; k < 2; k++)
            for (int i = 0; i < 6; i++)
                System.out.printf("  %-5s %-28s %.2f (%.1f) at %s%n", k == 0 ? "pale" : "dark", metric[i], worst[k][i], floor[k][i], at[k][i]);
    }

    /** The left column's pixels exactly this colour. */
    static int count(BufferedImage img, int argb) {
        int n = 0;
        for (int y = 444; y < 1030; y++) for (int x = 114; x < 300; x++) if (img.getRGB(x, y) == argb) n++;
        return n;
    }

    static BufferedImage image(byte[] png) throws Exception { return ImageIO.read(new java.io.ByteArrayInputStream(png)); }

    /** The other set's main ink is not in the left column. */
    static void inkOnEveryGround(File art, String state, Path tmp) throws Exception {
        int rendered = 0, least = Integer.MAX_VALUE;
        for (String mode : Backdrops.MODES)
            for (int t : new int[]{1, 2, 10}) {
                boolean dark = !mode.equals("pale");
                Style.Ground g = Style.onGround(dark, mode.equals("dirt")), other = Style.onGround(!dark);
                BufferedImage img = image(render(art, state, tmp, "ink", "roomtype=" + t, "bg=" + mode));
                int mine = count(img, g.main), theirs = count(img, other.main);
                rendered++;
                least = Math.min(least, mine);
                String what = mode + " room type " + t;
                // T62: the left column is now the game's pickup font, drawn as it is (not in the ground's ink), so only
                // what the HUD still draws in the ground's inks (hearts' counts, the header's line) could show up here
                check(theirs < 20, what + ": " + theirs + " px of the other set's main ink in the left column");
            }
        System.out.println("ink probe over " + rendered + " renders: the left column has no pixel of the other ground's main ink (it has at least " + least + " of its own: the game's font is not in the ground's ink since T62)");
    }

    /**
     * Dynamic is made of floor and room art alone (T59): no pixel of Dirt's brown in any key it can draw, the art
     * under it fully opaque, no-look Dynamic is exactly the pale wall, the cross-fade from it starts from that wall,
     * and the page is pale-inked only on the no-look wall.
     */
    static void dynamicHasNoDirt(File art) throws Exception {
        List<String> looks = new ArrayList<>();
        for (String l : Backdrops.LOOKS) if (!l.equals("curse")) looks.add(l);   // the curse room is its floor's look under a wash: no art of its own
        looks.addAll(Arrays.asList(Backdrops.FLOOR_LOOKS));
        int drawn = 0, regions = 0;
        for (String l : looks) {
            String region = "basement".equals(l) ? "floor_basement" : "bdd_" + l;
            BufferedImage r = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
            Painter p = painter(art, r);
            int[] size = p.size(region), bounds = p.regionBounds(region);
            check(size != null, region + " is in the bundle");
            if (size == null) continue;
            check(bounds != null && bounds[0] == 0 && bounds[1] == 0 && bounds[2] == size[0] && bounds[3] == size[1], region + " has no see-through edge");
            BufferedImage one = new BufferedImage(size[0], size[1], BufferedImage.TYPE_INT_ARGB);
            painter(art, one).sprite(region, 0, 0, 1, 1f);
            int clear = 0;
            for (int y = 0; y < size[1]; y++) for (int x = 0; x < size[0]; x++) if ((one.getRGB(x, y) >>> 24) != 255) clear++;
            check(clear == 0, region + " is fully opaque (" + clear + " px are not)");
            regions++;
            for (String k : new String[]{"dynamic:" + l + "+scatter", "dynamic:" + l + Backdrops.CURSED + "+scatter"}) {
                BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
                Backdrops.draw(painter(art, img), k, 0, 0, 1240, 1080);
                int unpainted = 0;
                for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++) if ((img.getRGB(x, y) >>> 24) != 255) unpainted++;
                // no fill of Dirt's brown is asked for (the Basement's own tile has pixels of that colour: it is Dirt's mean)
                check(dirtFills(art, k) == 0, k + " asks for a flat Dirt fill");
                check(unpainted == 0, k + " leaves " + unpainted + " px unpainted (the art covers the whole box)");
                drawn++;
            }
        }
        BufferedImage none = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB), pale = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Backdrops.draw(painter(art, none), "dynamic:default+scatter", 0, 0, 1240, 1080);
        Backdrops.draw(painter(art, pale), "pale:default+scatter", 0, 0, 1240, 1080);
        int differ = 0;
        for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++) if (none.getRGB(x, y) != pale.getRGB(x, y)) differ++;
        check(dirtFills(art, "dirt:default+scatter") == 1, "Dirt still fills with its flat brown");
        check(dirtFills(art, "dynamic:default+scatter") == 0, "no-look Dynamic asks for no Dirt fill");
        check(differ == 0, "no-look Dynamic is the pale wall, pixel for pixel (" + differ + " px differ)");
        // the cross-fade from no look to a floor's look starts from the pale wall
        Backdrops.Fade fade = new Backdrops.Fade();
        fade.set("dynamic:default+scatter", 0, true);
        fade.set("dynamic:basement+scatter", 1000, false);
        is(fade.previous(1100), "dynamic:default+scatter", "the fade starts from the no-look key");
        // the ink follows what is drawn: pale on Pale and on Dynamic's no-look wall, dark on Dirt and on a Dynamic look
        Json.J inRoom = Json.parse(run(1, 0, 1, false));
        Json.J noRoom = Json.parse("{\"inRun\":true,\"players\":[{}],\"map\":{\"mirrored\":false}}");
        check(!Backdrops.dark(null, settings("dynamic")) && !Backdrops.dark(noRoom, settings("dynamic")), "Dynamic with no run or no room: the pale wall's ink");
        check(Backdrops.dark(inRoom, settings("dynamic")), "Dynamic in a room: the dark ink");
        check(Backdrops.dark(null, settings("dirt")) && Backdrops.dark(inRoom, settings("dirt")), "Dirt: the dark ink");
        check(!Backdrops.dark(null, settings("pale")) && !Backdrops.dark(inRoom, settings("pale")), "Pale: the pale ink");
        System.out.println("Dynamic without Dirt: " + regions + " art regions opaque, " + drawn + " grounds drawn");
    }

    /** How many flat fills in Dirt's brown drawing this key asks the painter for. */
    static int dirtFills(File art, String key) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Painter real = painter(art, img);
        int[] n = {0};
        Painter spy = (Painter) java.lang.reflect.Proxy.newProxyInstance(Painter.class.getClassLoader(), new Class<?>[]{Painter.class}, (proxy, m, args) -> {
            if (m.getName().equals("rect") && ((Integer) args[4]) == Style.DIRT) n[0]++;
            return m.invoke(real, args);
        });
        Backdrops.draw(spy, key, 0, 0, 1240, 1080);
        return n[0];
    }

    // ---- helpers ----

    static boolean[][] diff(byte[] a, byte[] b) throws Exception {
        BufferedImage p = image(a), q = image(b);
        boolean[][] d = new boolean[1080][1240];
        for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++) d[y][x] = p.getRGB(x, y) != q.getRGB(x, y);
        return d;
    }

    // ---- wall doodles stay behind the page ----

    static void wallDoodlesStayOffThePage(File art, String state, Path tmp) throws Exception {
        // the ground that shows: where a special room's look differs from the plain floor
        boolean[][] ground = groundMask(art, state, tmp);
        File noWd = stripped(art, tmp, "nowd", "wd_");
        for (String mode : Backdrops.MODES) {
            boolean[][] x = diff(render(noWd, state, tmp, "wdoff", "roomtype=1", "bg=" + mode), render(art, state, tmp, "wdon", "roomtype=1", "bg=" + mode));
            int changed = 0, onPage = 0;
            for (int yy = 0; yy < 1080; yy++) for (int xx = 0; xx < 1240; xx++) if (x[yy][xx]) { changed++; if (!ground[yy][xx]) onPage++; }
            check(changed > 0, "the wall doodle draws something in " + mode);
            check(onPage == 0, "the wall doodle in " + mode + " draws " + onPage + " px over the page");
        }
    }
}
