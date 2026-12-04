package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Checks the item pool icons (T17), off the device: every pool name in data/pools.json has an icon
 * region in the bundle, every item's pools are in the fixed order, and the widest row (all ten
 * icons) on the item strip stays inside the strip's text column and the screen at the pixel
 * shift's extremes (+-8 each way), with the text block above it too.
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
        // the widest row: all ten icons
        List<String> all = new ArrayList<>();
        for (String n : ORDER) all.add("pool_" + n);
        float[] row = Hud.poolRowSize(p, all);
        float tx = Hud.CARD_X0 + 128 + 32, tw = Hud.CARD_X1 - tx;
        float block = 70 + 64 + Hud.POOL_GAP_ABOVE + row[1];
        float top = Hud.CARD_MID - block / 2f;
        float y0 = top + 70 + 64 + Hud.POOL_GAP_ABOVE, y1 = y0 + row[1];
        System.out.printf("%d items with pools; ten icons %.0f x %.0f in a column %.0f wide; row at x %.0f..%.0f, y %.0f..%.0f; text block from y %.0f%n",
                items, row[0], row[1], tw, tx, tx + row[0], y0, y1, top);
        if (row[0] > tw) { bad++; System.out.println("BAD the row is wider than the text column"); }
        int[] pic = p.size("pool_treasure");
        if (pic == null) { bad++; System.out.println("BAD no pool_treasure region"); }
        // every position that would be drawn, on the screen, at each shift extreme
        for (int sx : new int[]{-8, 0, 8})
            for (int sy : new int[]{-8, 0, 8}) {
                float l = Hud.MX + tx + sx, r = Hud.MX + tx + row[0] + sx, t = Hud.MY + top + sy, b = Hud.MY + y1 + sy;
                if (l < 0 || r > Hud.W || t < 0 || b > Hud.H) {
                    bad++;
                    System.out.printf("BAD clipped at shift %d,%d: x %.0f..%.0f, y %.0f..%.0f of %d x %d%n", sx, sy, l, r, t, b, Hud.W, Hud.H);
                }
            }
        // and inside the strip: its torn bottom edge is at least ~20 above the page's bottom (page y 870)
        if (y1 > 870 - 20) { bad++; System.out.printf("BAD row reaches the strip's torn edge: bottom %.0f%n", y1); }
        // an old bundle (no pools region) draws no row and no extra gap
        float[] none = Hud.poolRowSize(p, new ArrayList<String>());
        if (none[0] != 0 || none[1] != 0) { bad++; System.out.println("BAD an empty row has a size"); }
        System.out.println(bad == 0 ? "ok" : bad + " problems");
        if (bad > 0) System.exit(1);
    }

    private static List<String> poolRegions(Json.J names) {
        List<String> out = new ArrayList<>();
        for (Json.J n : names.items()) out.add("pool_" + n.str(""));
        return out;
    }
}
