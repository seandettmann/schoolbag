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
 * floor, every special type draws a different one, the Room backgrounds setting off draws today's floor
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

    // ---- renders, through Render (the default package) ----

    static Method render;

    static byte[] render(File art, String state, Path tmp, String name, String... opts) throws Exception {
        if (render == null) render = Class.forName("Render").getMethod("main", String[].class);
        File out = new File(tmp.toFile(), name + ".png");
        String[] args = new String[4 + opts.length];
        args[0] = art.getPath(); args[1] = state; args[2] = out.getPath(); args[3] = "map";
        System.arraycopy(opts, 0, args, 4, opts.length);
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

    static void renders(File art, String state, Path tmp) throws Exception {
        byte[] base = render(art, state, tmp, "t1", "roomtype=1");
        for (int t : PLAIN) check(Arrays.equals(base, render(art, state, tmp, "plain" + t, "roomtype=" + t)), "type " + t + " renders as type 1");
        for (int t : SPECIAL) {
            byte[] r = render(art, state, tmp, "t" + t, "roomtype=" + t);
            check(floorDiffers(base, r), "type " + t + " has its own floor");
            check(Arrays.equals(base, render(art, state, tmp, "off" + t, "roomtype=" + t, "backdrop=0")), "type " + t + " with the setting off renders as type 1");
        }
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
        for (int t : SPECIAL) {
            byte[] r = render(oldArt, state, tmp, "old" + t, "roomtype=" + t);
            if (t == 10) check(floorDiffers(oldBase, r), "an old bundle still tints the curse room");
            else check(Arrays.equals(oldBase, r), "an old bundle draws type " + t + " like type 1");
        }
    }
}
