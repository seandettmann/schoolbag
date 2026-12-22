package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Checks the item pool data (T17), off the device: every pool name in data/pools.json has an icon region in the
 * bundle, and every item's pools are in the fixed order. (Where the icons are drawn: ItemsCheck.)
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
        System.out.println(items + " items with pools");
        int[] pic = p.size("pool_treasure");
        if (pic == null) { bad++; System.out.println("BAD no pool_treasure region"); }
        System.out.println(bad == 0 ? "ok" : bad + " problems");
        if (bad > 0) System.exit(1);
    }

    private static List<String> poolRegions(Json.J names) {
        List<String> out = new ArrayList<>();
        for (Json.J n : names.items()) out.add("pool_" + n.str(""));
        return out;
    }
}
