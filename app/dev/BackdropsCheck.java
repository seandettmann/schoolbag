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
 * Checks the backgrounds (T19c, the quiet wall of Dec 4 2026, and Settings > Backgrounds of Dec 5) off the device:
 * the room type to look table, the keys the settings make (docs/backgrounds-settings.md), when the page is dark,
 * the cross-fade's maths and snap cases, the Backgrounds page's rows and the in-run long press, and, through
 * Render and the art bundle, that the text keeps its contrast on every look of every ground, the text is the
 * ground's own ink, each tab's doodles switch alone, wall doodles stay off the page, every ordinary room draws
 * the same wall, every special type draws a different one, the looks off draw the plain wall everywhere, the
 * welcome page is the same on any floor, and a bundle without the bd_*, bdd_* and wd_* regions draws a flat ground.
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
        ART = art;
        table();
        looks();
        keys();
        fadeMaths();
        floorsAreOne();
        backgroundsPage();
        Path tmp = Files.createTempDirectory("backdropscheck");
        renders(art, a[1], tmp);
        contrastOnArt(art);
        inkOnEveryGround(art, a[1], tmp);
        tabsAreIndependent(art, a[1], tmp);
        wallDoodlesStayOffThePage(art, a[1], tmp);
        runOverlay(art, a[1], tmp);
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
        ui.roomLooks = false;
        check(Backdrops.look(s, ui).equals("default"), "setting off: default");
        ui.roomLooks = true;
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

    static String lookOf(String json) {
        return Backdrops.look(Json.parse(json), new Ui());
    }

    /** Every floor and every ordinary room is the one default look now (Dec 4 2026): the stage, the backdrop id and the mirror don't matter. */
    static void floorsAreOne() {
        String[] floors = {"\"stage\":1,\"stageType\":0", "\"stage\":3,\"stageType\":2", "\"stage\":7,\"stageType\":4", "\"stage\":12,\"stageType\":0", "\"stage\":13,\"stageType\":0"};
        for (String f : floors)
            for (int backdrop : new int[]{-1, 2, 31, 59})
                for (int t : PLAIN)
                    check(lookOf("{\"inRun\":true,\"players\":[{}],\"map\":{\"mirrored\":true},\"floor\":{" + f + "},\"room\":{\"type\":" + t
                            + (backdrop < 0 ? "" : ",\"backdrop\":" + backdrop) + "}}").equals("default"), "floor " + f + " backdrop " + backdrop + " type " + t + " is default");
        check(lookOf("{\"inRun\":true,\"players\":[{}],\"floor\":{\"stage\":3},\"room\":{\"type\":10}}").equals("curse"), "a curse room is the curse look on any floor");
        check(lookOf("{\"inRun\":true,\"players\":[{}],\"floor\":{\"stage\":3},\"room\":{\"type\":14,\"backdrop\":4}}").equals("devil"), "a special room keeps its look on any floor");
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

    static void renders(File art, String state, Path tmp) throws Exception {
        byte[] base = render(art, state, tmp, "t1", "roomtype=1");
        for (int t : PLAIN) check(Arrays.equals(base, render(art, state, tmp, "plain" + t, "roomtype=" + t)), "type " + t + " renders as type 1");
        for (int t : SPECIAL) {
            byte[] r = render(art, state, tmp, "t" + t, "roomtype=" + t);
            check(floorDiffers(base, r), "type " + t + " has its own floor");
            check(Arrays.equals(base, render(art, state, tmp, "off" + t, "roomtype=" + t, "backdrop=0")), "type " + t + " with the setting off renders as type 1");
        }
        // ordinary rooms look the same on every floor, in the mirror world and with any backdrop id
        for (String[] o : new String[][]{{"stage=3", "stagetype=2"}, {"stage=7", "stagetype=4"}, {"stage=12"}, {"stage=1", "mirrored=1"}, {"stage=1", "roombackdrop=31"}}) {
            String[] opts = new String[o.length + 1];
            opts[0] = "roomtype=1";
            System.arraycopy(o, 0, opts, 1, o.length);
            check(same(base, render(art, state, tmp, "fl" + String.join("", o).replace("=", ""), opts)), "an ordinary room on " + String.join(" ", o) + " renders as the basement's");
        }
        // the curse room is the wall under a wash, and is not the plain wall
        check(floorDiffers(base, render(art, state, tmp, "curse1", "roomtype=10")), "the curse room differs from the plain wall");
        // the welcome page stays default
        check(same(render(art, state, tmp, "w1", "welcome=mod_old"), render(art, state, tmp, "w3", "welcome=mod_old", "stage=3")), "the welcome page is the same on any floor");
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
            if (e.getKey().startsWith("bd_") || e.getKey().startsWith("bdd_") || e.getKey().startsWith("wd_")) continue;
            Json.J v = new Json.J(e.getValue());
            sb.append(kept++ == 0 ? "" : ",").append(Json.quote(e.getKey())).append(":[").append(Json.quote(v.at(0).str())).append(',')
                    .append(v.at(1).integer()).append(',').append(v.at(2).integer()).append(',').append(v.at(3).integer()).append(',').append(v.at(4).integer()).append(']');
        }
        Files.write(old.resolve("regions.json"), sb.append('}').toString().getBytes("UTF-8"));
        File oldArt = old.toFile();
        byte[] oldBase = render(oldArt, state, tmp, "old1", "roomtype=1");
        check(floorDiffers(base, oldBase), "an old bundle (no bd_wall) draws a flat wall, not the quiet wall");
        for (int t : SPECIAL) {
            byte[] r = render(oldArt, state, tmp, "old" + t, "roomtype=" + t);
            if (t == 10) check(floorDiffers(oldBase, r), "an old bundle still washes the curse room");
            else check(Arrays.equals(oldBase, r), "an old bundle draws type " + t + " like type 1");
        }
        // a dark ground without the bdd_* regions is flat: every special room, floor and wall doodle draws as the plain brown
        for (String ground : new String[]{"brown", "basement"}) {
            byte[] flat = render(oldArt, state, tmp, "oldflat" + ground, "roomtype=1", "base=" + ground);
            check(floorDiffers(oldBase, flat), "an old bundle's " + ground + " ground differs from the pale wall");
            for (int t : new int[]{2, 14, 24}) check(Arrays.equals(flat, render(oldArt, state, tmp, "oldflat" + ground + t, "roomtype=" + t, "base=" + ground)), "an old bundle draws " + ground + " type " + t + " flat");
            check(Arrays.equals(flat, render(oldArt, state, tmp, "oldflatwd" + ground, "roomtype=1", "base=" + ground, "walldoodles=scatter")), "an old bundle draws no wall doodle on " + ground);
        }
        check(Arrays.equals(oldBase, render(oldArt, state, tmp, "oldwdpale", "roomtype=1", "walldoodles=scatter")), "an old bundle draws no wall doodle on the pale wall");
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

    static Ui settings(String base, boolean floorLooks, boolean roomLooks, String doodles) {
        Ui ui = new Ui();
        ui.bgBase = base; ui.floorLooks = floorLooks; ui.roomLooks = roomLooks; ui.wallDoodles = doodles;
        return ui;
    }

    static void is(String got, String want, String what) { check(got.equals(want), what + ": " + got + (got.equals(want) ? "" : ", wanted " + want)); }

    static void keys() {
        String basement = run(1, 0, 1, false), shop = run(1, 0, 2, false), curse = run(1, 0, 10, false);
        is(Backdrops.key(Json.parse(basement), settings("pale", false, true, "off")), "pale:default", "pale, floor looks off, room looks on, a Basement room");
        is(Backdrops.key(Json.parse(shop), settings("pale", false, true, "off")), "pale:shop", "the same, a shop");
        is(Backdrops.key(Json.parse(curse), settings("pale", false, true, "off")), "pale:curse", "the same, a curse room");
        is(Backdrops.key(Json.parse(shop), settings("pale", false, false, "off")), "pale:default", "room looks off, a shop");
        is(Backdrops.key(Json.parse(shop), settings("brown", false, true, "off")), "brown:shop", "brown, a shop");
        is(Backdrops.key(Json.parse(basement), settings("pale", true, true, "off")), "brown:basement", "floor looks on turn the pale base to brown: a Basement room");
        is(Backdrops.key(Json.parse(run(3, 0, 10, false)), settings("pale", true, true, "off")), "brown:caves/curse", "floor looks, a curse room on the Caves");
        is(Backdrops.key(Json.parse(run(3, 0, 2, false)), settings("basement", true, false, "off")), "basement:caves", "basement base, floor looks only, a shop on the Caves");
        // floor looks on, room looks off: a special room's own backdrop (shop 20, devil 14, angel 15) never shows; the floor's does
        int[][] special = {{2, 20}, {14, 14}, {15, 15}};
        for (int[] sp : special) {
            String st = runBackdrop(3, 0, sp[0], sp[1]);
            is(Backdrops.key(Json.parse(st), settings("pale", true, false, "off")), "brown:caves", "floor on, room off, type " + sp[0] + " on backdrop " + sp[1] + " on the Caves");
            is(Backdrops.key(Json.parse(st), settings("basement", true, false, "off")), "basement:caves", "the same on the basement base, type " + sp[0]);
            check(!Backdrops.key(Json.parse(st), settings("brown", true, false, "off")).matches(".*:(shop|devil|angel)"), "no room look in the key, type " + sp[0]);
        }
        is(Backdrops.key(Json.parse(runBackdrop(3, 0, 2, 20)), settings("pale", true, true, "off")), "brown:shop", "room looks on: the shop's own look, as before");
        is(Backdrops.key(Json.parse(runBackdrop(3, 0, 1, 4)), settings("pale", true, false, "off")), "brown:caves", "an ordinary floor backdrop still gives its floor look");
        is(Backdrops.key(Json.parse(run(1, 4, 1, true)), settings("brown", true, true, "off")), "brown:mirror_downpour", "the mirror world's Downpour");
        is(Backdrops.key(Json.parse(run(2, 1, 1, true)), settings("brown", true, true, "off")), "brown:cellar", "the mirror world's Cellar has no mirror look");
        is(Backdrops.key(Json.parse(basement), settings("pale", false, true, "scatter")), "pale:default+scatter", "a wall doodle adds its name");
        is(Backdrops.key(Json.parse(shop), settings("basement", false, true, "title")), "basement:shop+title", "a wall doodle on the basement base");
        is(Backdrops.key(null, settings("pale", true, true, "off")), "brown:default", "no run: the default look on the floor looks' ground");
        is(Backdrops.key(null, null), "pale:default", "no settings: the pale wall");
        Ui out = settings("brown", true, true, "off");
        out.outdated = "mod";
        is(Backdrops.key(Json.parse(shop), out), "brown:default", "an outdated mod: the default look");
        // every base x floor looks: dark exactly when the base is not pale or the floor looks are on
        for (String base : new String[]{"pale", "brown", "basement"})
            for (boolean f : new boolean[]{false, true}) {
                Ui ui = settings(base, f, true, "off");
                check(Backdrops.dark(ui) == (!base.equals("pale") || f), "dark for " + base + " with floor looks " + f);
            }
        check(!Backdrops.dark(null), "no settings is not dark");
        is(Backdrops.ground(settings("nonsense", false, true, "off")), "pale", "an unknown base is pale");
        check(Backdrops.fill("pale") == Style.WALL_MEAN && Backdrops.fill("brown") == Style.BROWN && Backdrops.fill("basement") == Style.BROWN_BASEMENT, "the grounds' fills");
        // the flat looks of the floor: every one of the 25 has a name an art region can carry
        check(Backdrops.FLOOR_LOOKS.length == 25 && Backdrops.FLOOR_LOOKS[0].equals("basement"), "25 floor looks, the Basement first");
        // Ui's doodles and key
        Ui ui = new Ui();
        ui.mapDoodles = false;
        check(!ui.doodles("map") && ui.doodles("items") && ui.doodles("room") && ui.doodles("anything"), "doodles(tab) follows each tab's setting, anything else is on");
        String k0 = new Ui().backgroundsKey();
        for (int i = 0; i < 7; i++) {
            Ui u = new Ui();
            switch (i) {
                case 0: u.bgBase = "brown"; break;
                case 1: u.floorLooks = true; break;
                case 2: u.roomLooks = false; break;
                case 3: u.wallDoodles = "title"; break;
                case 4: u.mapDoodles = false; break;
                case 5: u.itemsDoodles = false; break;
                default: u.roomDoodles = false;
            }
            check(!u.backgroundsKey().equals(k0), "setting " + i + " changes the backgrounds key");
        }
    }

    // ---- the Backgrounds page ----

    static File ART;

    /** Render's painter (the default package, so by name), drawing into the image. */
    static Painter painter(BufferedImage img) throws Exception {
        return (Painter) Class.forName("DesktopPainter").getConstructor(File.class, java.awt.Graphics2D.class).newInstance(ART, img.createGraphics());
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
        check(ui.hits.size() == 4, "Settings has three rows and BACK (" + ui.hits.size() + ")");
        if (ui.hits.size() == 4) {
            ui.tap(ui.hits.get(1).x + 10, ui.hits.get(1).y + 10);
            check("backgrounds".equals(ui.settings), "Settings' second row opens the Backgrounds page");
        }
        Hud.draw(painter(img), null, ui, words(), 1000);
        check(ui.hits.size() == 8, "the Backgrounds page has seven rows and BACK (" + ui.hits.size() + ")");
        if (ui.hits.size() != 8) return;
        List<Ui.Hit> hits = new ArrayList<>(ui.hits);
        for (int i = 0; i < 7; i++) {
            Ui.Hit r = hits.get(i), next = hits.get(i + 1);
            check(r.y + r.h <= next.y + 0.001f, "row " + i + " ends above the next (" + (r.y + r.h) + " vs " + next.y + ")");
            check(r.h >= 44, "row " + i + " is tall enough to tap (" + r.h + ")");
        }
        check(hits.get(6).y + hits.get(6).h <= hits.get(7).y, "the last row ends above BACK");
        check(hits.get(7).y + hits.get(7).h <= 1080, "BACK is on the screen");
        // tapping each row's centre flips its field; the base colour is pale again after three
        tap(ui, hits.get(0));
        check("brown".equals(ui.bgBase), "Base colour: Pale to Brown");
        tap(ui, hits.get(0));
        check("basement".equals(ui.bgBase), "Base colour: Brown to Basement");
        tap(ui, hits.get(0));
        check("pale".equals(ui.bgBase), "Base colour is pale after three taps");
        tap(ui, hits.get(1));
        check(ui.floorLooks, "Floor looks: on");
        tap(ui, hits.get(2));
        check(!ui.roomLooks, "Room looks: off");
        tap(ui, hits.get(3));
        check("title".equals(ui.wallDoodles), "Wall doodles: Off to Title");
        tap(ui, hits.get(3));
        check("empty".equals(ui.wallDoodles), "Wall doodles: Title to Empty");
        tap(ui, hits.get(3));
        check("scatter".equals(ui.wallDoodles), "Wall doodles: Empty to Scatter");
        tap(ui, hits.get(3));
        check("off".equals(ui.wallDoodles), "Wall doodles: Scatter to Off");
        tap(ui, hits.get(4));
        tap(ui, hits.get(5));
        tap(ui, hits.get(6));
        check(!ui.mapDoodles && !ui.itemsDoodles && !ui.roomDoodles, "the three doodle rows flip their fields");
        tap(ui, hits.get(7));
        check("main".equals(ui.settings), "BACK goes to Settings");
        // the page differs when its values do (the check boxes draw, the base's name changes)
        BufferedImage on = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB), off = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Ui a = new Ui(), b = new Ui();
        a.firstDone = b.firstDone = true;
        a.settings = b.settings = "backgrounds";
        b.floorLooks = true;
        Hud.draw(painter(on), null, a, words(), 1000);
        Hud.draw(painter(off), null, b, words(), 1000);
        boolean differs = false;
        for (int y = 0; y < 1080 && !differs; y++) for (int x = 0; x < 1240; x++) if (on.getRGB(x, y) != off.getRGB(x, y)) { differs = true; break; }
        check(differs, "the Backgrounds page shows a changed value");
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
        List<String> pale = new ArrayList<>(), dark = new ArrayList<>();
        pale.add("default");
        for (String l : Backdrops.LOOKS) pale.add(l);
        dark.add("default"); dark.add("curse");
        for (String l : Backdrops.LOOKS) if (!l.equals("curse")) { dark.add(l); dark.add(l + "/curse"); }
        for (String l : Backdrops.FLOOR_LOOKS) { dark.add(l); dark.add(l + "/curse"); }
        // The floors: dark grounds keep the full 4.5 on the mean (3.0 on the worst tenth of pixels). The pale ground's
        // inks are unchanged since 0.4.1 and the defaults must not change, so its floors are what it measures
        // today: the curse room's rose wash and the vignette leave INK_2 and MINUS under 4.5 there, and MINUS
        // is 4.0 on the plain wall's mean (4.6 on the flat WALL). Measured minimums are printed below.
        double[][] floor = {{4.4, 3.3, 2.8, 3.0, 4.5, 3.8}, {4.5, 4.5, 4.5, 3.0, 4.5, 4.5}};
        String[] metric = {"main on the mean", "line on the mean", "minus on the mean", "main on the worst tenth", "main and line with a doodle", "minus with a doodle"};
        double[][] worst = {{99, 99, 99, 99, 99, 99}, {99, 99, 99, 99, 99, 99}};
        String[][] at = new String[2][6];
        int n = 0;
        for (String ground : new String[]{"pale", "brown", "basement"}) {
            int k = ground.equals("pale") ? 0 : 1;
            Style.Ground g = Style.onGround(k == 1);
            for (String look : k == 0 ? pale : dark) {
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
            for (String d : Backdrops.WALL_DOODLES) {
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
        System.out.println("contrast over " + n + " grounds, the least of each (floor):");
        for (int k = 0; k < 2; k++)
            for (int i = 0; i < 6; i++)
                System.out.printf("  %-5s %-28s %.2f (%.1f) at %s%n", k == 0 ? "pale" : "dark", metric[i], worst[k][i], floor[k][i], at[k][i]);
    }

    /** The stats box's pixels exactly this colour. */
    static int count(BufferedImage img, int argb) {
        int n = 0;
        for (int y = 444; y < 1030; y++) for (int x = 114; x < 300; x++) if (img.getRGB(x, y) == argb) n++;
        return n;
    }

    static BufferedImage image(byte[] png) throws Exception { return ImageIO.read(new java.io.ByteArrayInputStream(png)); }

    /** The stats and the header's text are the ground's own ink and the other set's is not there. */
    static void inkOnEveryGround(File art, String state, Path tmp) throws Exception {
        int rendered = 0, least = Integer.MAX_VALUE;
        for (String base : new String[]{"pale", "brown", "basement"})
            for (int f = 0; f < 2; f++)
                for (int r = 0; r < 2; r++)
                    for (int t : new int[]{1, 2, 10}) {
                        boolean dark = !base.equals("pale") || f == 1;
                        Style.Ground g = Style.onGround(dark), other = Style.onGround(!dark);
                        BufferedImage img = image(render(art, state, tmp, "ink", "roomtype=" + t, "base=" + base, "floorlooks=" + f, "roomlooks=" + r));
                        int mine = count(img, g.main), theirs = count(img, other.main);
                        rendered++;
                        least = Math.min(least, mine);
                        String what = base + " F" + f + " R" + r + " room type " + t;
                        check(mine >= 300, what + ": " + mine + " px of the ground's own main ink in the stats box");
                        check(theirs < 20, what + ": " + theirs + " px of the other set's main ink in the stats box");
                    }
        System.out.println("ink probe over " + rendered + " renders: the stats box has at least " + least + " px of its ground's main ink");
    }

    // ---- each tab's doodles switch alone ----

    static boolean[][] diff(byte[] a, byte[] b) throws Exception {
        BufferedImage p = image(a), q = image(b);
        boolean[][] d = new boolean[1080][1240];
        for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++) d[y][x] = p.getRGB(x, y) != q.getRGB(x, y);
        return d;
    }

    static void tabsAreIndependent(File art, String state, Path tmp) throws Exception {
        String[] tabs = {"map", "items", "room"};
        byte[][] base = new byte[3][];
        for (int i = 0; i < 3; i++) base[i] = renderTab(art, state, tmp, "tabbase" + i, tabs[i], "roomtype=1");
        for (int off = 0; off < 3; off++)
            for (int i = 0; i < 3; i++) {
                byte[] r = renderTab(art, state, tmp, "taboff" + off + i, tabs[i], "roomtype=1", tabs[off] + "doodles=0");
                if (off != i) { check(Arrays.equals(base[i], r), tabs[off] + " doodles off leave the " + tabs[i] + " tab as it was"); continue; }
                boolean[][] d = diff(base[i], r);
                int changed = 0, outside = 0;
                for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++) if (d[y][x]) { changed++; if (x < 272 || y < 190) outside++; }
                check(changed > 0, tabs[i] + " doodles off change the " + tabs[i] + " tab");
                check(outside == 0, tabs[i] + " doodles off change " + outside + " px outside the page box");
            }
    }

    // ---- wall doodles stay behind the page ----

    static void wallDoodlesStayOffThePage(File art, String state, Path tmp) throws Exception {
        // the ground that shows: where a special room's look differs from the plain wall
        boolean[][] ground = diff(render(art, state, tmp, "gr1", "roomtype=1"), render(art, state, tmp, "gr14", "roomtype=14"));
        for (String base : new String[]{"pale", "brown"})
            for (String d : Backdrops.WALL_DOODLES) {
                boolean[][] x = diff(render(art, state, tmp, "wdoff", "roomtype=1", "base=" + base), render(art, state, tmp, "wd" + d, "roomtype=1", "base=" + base, "walldoodles=" + d));
                int changed = 0, onPage = 0;
                for (int yy = 0; yy < 1080; yy++) for (int xx = 0; xx < 1240; xx++) if (x[yy][xx]) { changed++; if (!ground[yy][xx]) onPage++; }
                check(changed > 0, d + " on " + base + " draws something");
                check(onPage == 0, d + " on " + base + " draws " + onPage + " px over the page");
            }
    }

    // ---- the Backgrounds page over a run ----

    static void runOverlay(File art, String state, Path tmp) throws Exception {
        Json.J s = Json.parse(new String(Files.readAllBytes(new File(state).toPath()), "UTF-8"));
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Ui ui = new Ui();
        ui.firstDone = true;
        Hud.draw(painter(img), s, ui, words(), 1000);
        check(ui.holds.size() == 1, "a live frame has one long-press target, the floor name (" + ui.holds.size() + ")");
        if (ui.holds.size() != 1) return;
        Ui.Hit name = ui.holds.get(0);
        float cx = name.x + name.w / 2, cy = name.y + name.h / 2;
        check(name.y < 100 && name.x > 400, "the target is in the header's line, right of the hearts (" + name.x + ", " + name.y + ")");
        ui.tap(cx, cy);
        check(!ui.bgOverlay, "a normal tap on the floor name does not open the page");
        check(!ui.longPress(600, 600) && !ui.bgOverlay, "a long press elsewhere does nothing");
        check(ui.longPress(cx, cy) && ui.bgOverlay, "a long press on the floor name opens the page");
        // the run behind it stays on screen: only the sheet's box changes
        BufferedImage over = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Hud.draw(painter(over), s, ui, words(), 1000);
        Ui plain = new Ui();
        plain.firstDone = true;
        BufferedImage under = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Hud.draw(painter(under), s, plain, words(), 1000);
        int inside = 0, outside = 0;
        for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++)
            if (over.getRGB(x, y) != under.getRGB(x, y)) { if (x >= 144 && x < 1104 && y >= 100 && y < 988) inside++; else outside++; }
        check(inside > 100000 && outside == 0, "the page covers only the sheet's box (" + inside + " px changed inside it, " + outside + " outside)");
        check(ui.hits.size() > 8, "the run's own taps stay under the page's (" + ui.hits.size() + " hits)");
        Ui.Hit back = ui.hits.get(ui.hits.size() - 1);
        // a tap on the sheet's blank part (between the title and the rows) does not reach the run's own targets
        String tab = ui.tab;
        ui.tap(back.x + back.w + 300, back.y - 20);
        check(tab.equals(ui.tab) && ui.bgOverlay, "a tap on the blank sheet changes nothing");
        // a tap outside the sheet's box (the run's tabs, the header) never reaches the run behind it
        String stepTab = ui.tab;
        int hitsBefore = ui.hits.size();
        float[] away = {20, 20, 620, 1050, 1200, 560, 1200, 1050, 1150, 200, 1120, 120, 710, 30}; // the last three: the third tab, its top edge, the header icon
        for (int i = 0; i < away.length; i += 2) {
            ui.tap(away[i], away[i + 1]);
            check(stepTab.equals(ui.tab) && ui.bgOverlay && ui.hits.size() == hitsBefore, "a tap outside the sheet at " + away[i] + "," + away[i + 1] + " does nothing to the run");
        }
        for (Ui.Hit t : ui.hits.subList(0, ui.hits.size() - 10)) {
            float tx = t.x + t.w / 2, ty = t.y + t.h / 2;
            if (tx >= 144 && tx < 1104 && ty >= 100 && ty < 988) continue; // under the sheet
            String before = ui.tab;
            ui.tap(tx, ty);
            check(before.equals(ui.tab) && ui.bgOverlay, "a run target outside the sheet (" + tx + "," + ty + ") is swallowed");
        }
        // and a row changes the ground the run draws on
        ui.tap(ui.hits.get(ui.hits.size() - 8).x + 20, ui.hits.get(ui.hits.size() - 8).y + 20);
        check(!"pale".equals(ui.bgBase), "a row tapped over the run changes its field");
        ui.tap(back.x + back.w / 2, back.y + back.h / 2);
        check(!ui.bgOverlay, "BACK closes the page");
        // outside a live run it never shows
        Ui idle = new Ui();
        idle.bgOverlay = true;
        Hud.draw(painter(img), null, idle, words(), 1000);
        check(!idle.bgOverlay && idle.holds.isEmpty(), "no run: no overlay and no long-press target");
        Ui old = new Ui();
        old.outdated = "mod";
        old.bgOverlay = true;
        Hud.draw(painter(img), s, old, words(), 1000);
        check(!old.bgOverlay && old.holds.isEmpty(), "an outdated mod is not a live frame: no overlay, no target");
    }
}
