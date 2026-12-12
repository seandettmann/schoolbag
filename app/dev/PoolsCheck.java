package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Checks the item pool icons (T17), off the device: every pool name in data/pools.json has an icon
 * region in the bundle, every item's pools are in the fixed order, and for every item the block of
 * icons at the strip's right end (a column for one or two, a triangle for three, 2 x 2 for four; 0.4.2)
 * stays on the strip and the screen at the pixel shift's extremes (+-8 each way), keeps its icons
 * apart and centred, and leaves the text a column wide enough.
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
        // every item with pools, as the card draws it (Hud.poolSpots): the icons sit inside the strip and
        // the screen at the pixel shift's extremes, none touches another, the text keeps a column wide
        // enough, and three make a triangle with the third centred under the other two
        int[] byCount = new int[6];
        float narrowest = 1e9f;
        for (Map.Entry<String, Object> e : table.map().entrySet()) {
            List<String> pools = GameData.itemPools(p, Integer.parseInt(e.getKey()));
            int n = pools.size();
            byCount[Math.min(n, 5)]++;
            float[] blk = Hud.poolBlockSize(p, pools);
            float[][] at = Hud.poolSpots(p, pools, Hud.CARD_MID);
            float tx = Hud.CARD_X0 + 128 + 32, tw = Hud.poolBlockX(blk[0]) - Hud.POOL_GAP_LEFT - tx;
            narrowest = Math.min(narrowest, tw);
            String who = "item " + e.getKey() + " (" + n + " pools)";
            if (n < 1 || n > 4) { bad++; System.out.println("BAD " + who + ": not 1 to 4 pools"); continue; }
            if (tw < 400) { bad++; System.out.printf("BAD %s: the text column is %.0f wide%n", who, tw); }
            float minX = 1e9f, maxX = -1e9f, minY = 1e9f, maxY = -1e9f;
            for (int i = 0; i < n; i++) {
                int[] sz = p.size(pools.get(i));
                float x0 = at[i][0], y0 = at[i][1], x1 = x0 + sz[0] * Hud.POOL_ZOOM, y1 = y0 + sz[1] * Hud.POOL_ZOOM;
                minX = Math.min(minX, x0); maxX = Math.max(maxX, x1); minY = Math.min(minY, y0); maxY = Math.max(maxY, y1);
                for (int j = 0; j < i; j++) {
                    int[] sj = p.size(pools.get(j));
                    float gx = Math.max(at[j][0] - x1, x0 - (at[j][0] + sj[0] * Hud.POOL_ZOOM));
                    float gy = Math.max(at[j][1] - y1, y0 - (at[j][1] + sj[1] * Hud.POOL_ZOOM));
                    if (Math.max(gx, gy) < 4) { bad++; System.out.printf("BAD %s: icons %d and %d are %.0f apart%n", who, j, i, Math.max(gx, gy)); }
                }
            }
            // the strip: from the card's text end to its right end, and its torn edges (the card's 128 points round CARD_MID)
            if (minX < tx + tw + Hud.POOL_GAP_LEFT - 0.5f || maxX > Hud.CARD_X1 - Hud.POOL_INSET + 0.5f) { bad++; System.out.printf("BAD %s: icons at x %.0f..%.0f leave their place%n", who, minX, maxX); }
            if (minY < Hud.CARD_MID - 64 || maxY > Hud.CARD_MID + 64) { bad++; System.out.printf("BAD %s: icons at y %.0f..%.0f leave the strip%n", who, minY, maxY); }
            // centred on the strip's height (within the rounding of odd icon sizes)
            if (Math.abs((minY + maxY) / 2f - Hud.CARD_MID) > 2) { bad++; System.out.printf("BAD %s: block centre %.1f, not %.0f%n", who, (minY + maxY) / 2f, Hud.CARD_MID); }
            // the triangle: the third icon's middle is the block's middle
            if (n == 3 && Math.abs(at[2][0] + p.size(pools.get(2))[0] * Hud.POOL_ZOOM / 2f - (minX + maxX) / 2f) > 4) { bad++; System.out.println("BAD " + who + ": the third icon is not centred"); }
            // a column: all one icon wide, in order down the strip
            if (n <= 2) for (int i = 1; i < n; i++) if (at[i][1] <= at[i - 1][1]) { bad++; System.out.println("BAD " + who + ": the column is out of order"); }
            for (int sx : new int[]{-8, 0, 8})
                for (int sy : new int[]{-8, 0, 8})
                    if (Hud.MX + minX + sx < 0 || Hud.MX + maxX + sx > Hud.W || Hud.MY + minY + sy < 0 || Hud.MY + maxY + sy > Hud.H) {
                        bad++; System.out.printf("BAD %s clipped at shift %d,%d%n", who, sx, sy);
                    }
        }
        System.out.printf("%d items with pools: %d with one, %d with two, %d with three, %d with four; the narrowest text column is %.0f wide%n",
                items, byCount[1], byCount[2], byCount[3], byCount[4], narrowest);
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
