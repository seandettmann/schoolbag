package io.github.seandettmann.schoolbag.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;

/**
 * T103: the ground decals' roll and drawing, off the device: the roll is made once per floor and kept across room changes
 * (a shop and back) and a trip into the mirror world; a new floor rolls again; chance 0 and 1; Pale, Dirt and special
 * rooms never carry one; the seed is in the key (also under the curse's wash); another floor's held state gets none; the
 * same key draws the same pixels, two seeds different ones; and a bundle without dc_ regions draws as the plain key.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.DecalsCheck <art bundle>   (with DesktopPainter, BackdropsCheck)
 */
public final class DecalsCheck {
    static int bad;

    static void check(boolean ok, String what) {
        if (!ok) { bad++; System.out.println("FAIL " + what); }
    }

    /** A Ui whose roll is made from Random(1), the check's fixed dice, after tracking these states. */
    static Ui rolled(float chance, String mode, Json.J... track) {
        Ui u = new Ui();
        u.bgMode = mode;
        Decals d = new Decals(new Random(1));
        d.chance = chance;
        try {
            java.lang.reflect.Field f = Ui.class.getDeclaredField("decals");
            f.setAccessible(true);
            f.set(u, d);
        } catch (Exception e) { throw new RuntimeException(e); }
        for (Json.J s : track) d.track(s);
        return u;
    }

    static BufferedImage draw(File art, String key) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        BackdropsCheck.ART = art;
        Backdrops.draw(BackdropsCheck.painter(art, img), key, 0, 0, 1240, 1080);
        return img;
    }

    static boolean same(BufferedImage a, BufferedImage b) {
        return Arrays.equals(a.getRGB(0, 0, 1240, 1080, null, 0, 1240), b.getRGB(0, 0, 1240, 1080, null, 0, 1240));
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J caves = Json.parse(BackdropsCheck.run(3, 0, 1, false)), caves2 = Json.parse(BackdropsCheck.run(3, 0, 5, false));
        Json.J caveBd = Json.parse(BackdropsCheck.runBackdrop(3, 0, 1, 4));
        Json.J shop = Json.parse(BackdropsCheck.run(3, 0, 2, false)), curse = Json.parse(BackdropsCheck.run(3, 0, 10, false));
        Json.J depths = Json.parse(BackdropsCheck.run(5, 0, 1, false)), basement = Json.parse(BackdropsCheck.run(1, 0, 1, false));
        Json.J down = Json.parse(BackdropsCheck.run(1, 4, 1, false)), mirror = Json.parse(BackdropsCheck.run(1, 4, 1, true));

        // chance 1: one seed per floor
        Ui u = rolled(1f, "dynamic", caves);
        int seed = u.decals.seedFor(caves);
        check(seed != 0, "chance 1 rolls a seed");
        check(u.decals.seedFor(caves2) == seed && u.decals.seedFor(caveBd) == seed, "another room type or backdrop on the floor: the same seed");
        String key = Backdrops.key(caves, u);
        String very = u.decals.count() == Decals.VERY_SPARSE ? "~" : "";
        check(key.equals("dynamic:caves@" + Integer.toHexString(seed) + very + "+scatter"), "the key carries the seed: " + key);
        String before = key;
        u.decals.track(shop);
        check(!Backdrops.key(shop, u).contains("@"), "a shop room on a floor has no decals");
        u.decals.track(caves);
        check(Backdrops.key(caves, u).equals(before), "leaving and returning from a shop: the same key");
        u.decals.track(curse);
        check(Backdrops.key(curse, u).equals("dynamic:caves/curse@" + Integer.toHexString(seed) + very + "+scatter"), "a curse room: /curse@hex, " + Backdrops.key(curse, u));
        check(u.decals.seedFor(depths) == 0, "another floor's held state: no seed");
        check(Backdrops.key(depths, u).equals("dynamic:depths+scatter"), "another floor's key is plain");
        u.decals.track(depths);
        int seed2 = u.decals.seedFor(depths);
        check(seed2 != 0 && seed2 != seed, "a new floor rolls a new seed");
        check(u.decals.seedFor(caves) == 0, "the old floor's state no longer matches");
        u.decals.track(caves);
        check(u.decals.seedFor(caves) != seed2 && u.decals.seedFor(caves) != 0, "a genuinely new floor rolls again, even one seen before");
        check(Backdrops.key(basement, rolled(1f, "dynamic", basement)).startsWith("dynamic:basement@"), "the Basement can have decals");

        // the mirror world is the same floor: the trip changes the look, not the roll
        Ui m = rolled(1f, "dynamic", down);
        String downKey = Backdrops.key(down, m);
        int dseed = m.decals.seedFor(down);
        String dvery = m.decals.count() == Decals.VERY_SPARSE ? "~" : "";
        check(downKey.equals("dynamic:downpour@" + Integer.toHexString(dseed) + dvery + "+scatter"), "Downpour carries its seed: " + downKey);
        m.decals.track(mirror);
        check(m.decals.seedFor(mirror) == dseed, "entering the mirror world keeps the seed");
        check(Backdrops.key(mirror, m).equals("dynamic:mirror_downpour@" + Integer.toHexString(dseed) + dvery + "+scatter"), "the mirror look has the same seed: " + Backdrops.key(mirror, m));
        m.decals.track(down);
        check(m.decals.seedFor(down) == dseed && Backdrops.key(down, m).equals(downKey), "returning from the mirror world: the same seed and key as before the trip");
        check(!FloorFade.identity(down).equals(FloorFade.identity(mirror)), "FloorFade.identity still tells the mirror floor apart");

        u.decals.reset();
        check(u.decals.seedFor(caves) == 0, "reset forgets the roll");
        u.decals.force(true, 0x1f3a);
        check(u.decals.seedFor(depths) == (0x1f3a | 1), "force: any state, the seed (odd)");

        // chance 0, Pale, Dirt
        check(!Backdrops.key(caves, rolled(0f, "dynamic", caves)).contains("@"), "chance 0: no decals");
        for (String mode : new String[]{"pale", "dirt"})
            for (Json.J s : new Json.J[]{caves, basement, curse})
                check(!Backdrops.key(s, rolled(1f, mode, s)).contains("@"), mode + " never has decals");
        check(Backdrops.key(null, rolled(1f, "dynamic", caves)).equals("dynamic:default+scatter"), "no run: no decals");

        // the default odds: plain, very sparse and sparse in thirds
        Decals odds = new Decals(new Random(7));
        int[] got = new int[3];
        for (int i = 0; i < 3000; i++) {
            odds.reset();
            odds.track(caves);
            got[odds.seedFor(caves) == 0 ? 0 : odds.count() == Decals.VERY_SPARSE ? 1 : 2]++;
        }
        for (int g : got) check(g > 900 && g < 1100, "thirds: " + Arrays.toString(got));

        // pixels
        String k1 = "dynamic:caves@1f3b+scatter", k2 = "dynamic:caves@2c07+scatter", plain = "dynamic:caves+scatter";
        BufferedImage i1 = draw(art, k1);
        check(same(i1, draw(art, k1)), "the same key draws the same pixels");
        check(!same(i1, draw(art, k2)), "two seeds draw different pixels");
        check(!same(i1, draw(art, plain)), "decals change the plain ground");
        check(!same(draw(art, "dynamic:caves/curse@1f3b+scatter"), draw(art, "dynamic:caves/curse+scatter")), "decals show under the curse's wash");
        check(!same(i1, draw(art, "dynamic:caves@1f3b~+scatter")), "very sparse differs from sparse");
        check(!same(draw(art, plain), draw(art, "dynamic:caves@1f3b~+scatter")), "very sparse still shows decals");
        Path tmp = Files.createTempDirectory("decalscheck");
        File bare = BackdropsCheck.stripped(art, tmp, "bare", "dc_");
        check(same(draw(bare, k1), draw(bare, plain)), "a bundle without dc_ regions draws as the plain key");
        System.out.println(bad == 0 ? "DecalsCheck ok" : "DecalsCheck: " + bad + " failed");
        if (bad != 0) System.exit(1);
    }
}
