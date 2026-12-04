package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Checks the item pool icons (T17), off the device: every pool name in data/pools.json has an icon
 * region in the bundle, every item's pools are in the fixed order, and the block of icons at the
 * strip's right end (two to a row; 0.4.2) stays on the strip and the screen at the pixel shift's
 * extremes (+-8 each way) and leaves the text a column wide enough.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.PoolsCheck <art bundle>
 */
public final class PoolsCheck {
    static final List<String> ORDER = Arrays.asList("treasure", "shop", "boss", "devil", "angel", "secret",
            "library", "curse", "planetarium", "ultraSecret");

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Painter p = new LineCheck.Sizes(art);
        int bad = 0;
        Json.J table = Json.parse(new String(Files.readAllBytes(new File(art, "data/pools.json").toPath()), "UTF-8"));
        int items = 0;
        for (Map.Entry<String, Object> e : table.map().entrySet()) {
            items++;
            int last = -1;
            for (Json.J n : new Json.J(e.getValue()).items()) {
                int at = ORDER.indexOf(n.str(""));
                if (at < 0 || p.size("pool_" + n.str("")) == null) { bad++; System.out.println("BAD item " + e.getKey() + ": no icon for " + n.str("")); }
                else if (at <= last) { bad++; System.out.println("BAD item " + e.getKey() + ": pools out of order"); }
                last = Math.max(last, at);
            }
            if (!GameData.itemPools(p, Integer.parseInt(e.getKey())).equals(poolRegions(new Json.J(e.getValue())))) {
                bad++; System.out.println("BAD item " + e.getKey() + ": GameData.itemPools differs");
            }
        }
        // the biggest block: the most pools any item has (four in the data), at the strip's right end,
        // with the text column left of it
        int most = 0;
        for (Map.Entry<String, Object> e : table.map().entrySet()) most = Math.max(most, new Json.J(e.getValue()).items().size());
        for (int n : new int[]{most}) {
            List<String> some = new ArrayList<>();
            for (int i = 0; i < n; i++) some.add("pool_" + ORDER.get(i));
            float[] blk = Hud.poolBlockSize(p, some);
            float bx = Hud.poolBlockX(blk[0]), by = Hud.CARD_MID - blk[1] / 2f;
            float tx = Hud.CARD_X0 + 128 + 32, tw = bx - Hud.POOL_GAP_LEFT - tx;
            System.out.printf("%d items with pools; %d icons make a block %.0f x %.0f at x %.0f..%.0f, y %.0f..%.0f; text column %.0f wide%n",
                    items, n, blk[0], blk[1], bx, bx + blk[0], by, by + blk[1], tw);
            if (tw < 420) { bad++; System.out.println("BAD the text column is under 420 wide"); }
            // the strip's torn bottom edge is at least ~20 above the page's bottom (page y 870), the top ~20 below the item picture's top
            if (by + blk[1] > 870 - 20) { bad++; System.out.printf("BAD block reaches the strip's torn edge: bottom %.0f%n", by + blk[1]); }
            if (blk[1] > 128) { bad++; System.out.printf("BAD block taller than the item picture: %.0f%n", blk[1]); }
            for (int sx : new int[]{-8, 0, 8})
                for (int sy : new int[]{-8, 0, 8}) {
                    float l = Hud.MX + bx + sx, r = Hud.MX + bx + blk[0] + sx, t = Hud.MY + by + sy, b2 = Hud.MY + by + blk[1] + sy;
                    if (l < 0 || r > Hud.W || t < 0 || b2 > Hud.H) {
                        bad++;
                        System.out.printf("BAD clipped at shift %d,%d: x %.0f..%.0f, y %.0f..%.0f of %d x %d%n", sx, sy, l, r, t, b2, Hud.W, Hud.H);
                    }
                }
        }
        int[] pic = p.size("pool_treasure");
        if (pic == null) { bad++; System.out.println("BAD no pool_treasure region"); }
        // an old bundle (no pools region) draws no row and no extra gap
        float[] none = Hud.poolBlockSize(p, new ArrayList<String>());
        if (none[0] != 0 || none[1] != 0) { bad++; System.out.println("BAD an empty block has a size"); }
        System.out.println(bad == 0 ? "ok" : bad + " problems");
        if (bad > 0) System.exit(1);
    }

    private static List<String> poolRegions(Json.J names) {
        List<String> out = new ArrayList<>();
        for (Json.J n : names.items()) out.add("pool_" + n.str(""));
        return out;
    }
}
