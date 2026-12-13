import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.ParchmentMask;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks that the Map tab is clipped to the parchment's inside (T83, docs/map-zoom.md), on the real art bundle:
 * every state in a directory (tools/map_clip_states.py writes them) is drawn in the follow and the whole-floor
 * view on every Backgrounds mode, three ways: as the app draws it (A), with the shape clip switched off (B), and
 * with the floor's rooms left out (E). The pixels the map changes are those where A and E differ. Then:
 *   (1) no map pixel is outside the inside of the parchment (which the check finds again from the PNG itself),
 *       and none of the map is lost inside it: A equals B on the inside and E outside it;
 *   (2) where a room reaches the parchment's left, right or top edge, its nearest pixel to the outline is 1 point from it.
 *
 *   java -cp <classes> MapClipCheck <art bundle> <states dir>
 */
public final class MapClipCheck {
    static int bad, checks;

    static void ok(boolean good, String what) {
        checks++;
        if (!good) { bad++; System.out.println("FAIL " + what); }
    }

    /** The inside of paper3ds by its own PNG, in art pixels: not outline (black, opaque) and not reachable from the border without crossing it. */
    static boolean[][] inside(File art) throws Exception {
        BufferedImage im = ImageIO.read(new File(art, "sheets/paper3ds.png"));
        int w = im.getWidth(), h = im.getHeight();
        boolean[][] seen = new boolean[h][w];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                if ((x == 0 || y == 0 || x == w - 1 || y == h - 1) && !black(im, x, y)) { seen[y][x] = true; q.add(new int[]{x, y}); }
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0], y = c[1] + d[1];
                if (x >= 0 && y >= 0 && x < w && y < h && !seen[y][x] && !black(im, x, y)) { seen[y][x] = true; q.add(new int[]{x, y}); }
            }
        }
        boolean[][] in = new boolean[h][w];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) in[y][x] = !seen[y][x] && !black(im, x, y);
        return in;
    }

    static boolean black(BufferedImage im, int x, int y) { return im.getRGB(x, y) == 0xFF000000; }

    /** The mask as the screen has it: Hud.sheet's slimming and stretching, at SHEET_ZOOM from SHEET_X, SHEET_Y. */
    static final int SHEET_X = 112, SHEET_Y = 15, ZOOM = 4, STRETCH_FROM = 100, STRETCH_ROWS = 20, SLIM_FROM = 100, SLIM_COLS = 8;

    static boolean[][] screen(boolean[][] art) {
        boolean[][] m = new boolean[1080][1240];
        for (int y = 0; y < 1080; y++) {
            int r = Math.floorDiv(y - SHEET_Y, ZOOM);
            if (r < 0 || r >= 240 + STRETCH_ROWS) continue;
            int src = r < STRETCH_FROM + STRETCH_ROWS ? r : r - STRETCH_ROWS;   // the plain rows repeat, so the rows after them are 20 earlier in the art
            for (int x = 0; x < 1240; x++) {
                int c = Math.floorDiv(x - SHEET_X, ZOOM);
                if (c < 0 || c >= 256 - SLIM_COLS) continue;
                m[y][x] = art[src][c < SLIM_FROM ? c : c + SLIM_COLS];
            }
        }
        return m;
    }

    static BufferedImage draw(File art, String json, String bg, boolean follow, boolean shapeClip, boolean noRooms, Words words) throws Exception {
        Json.J state = Json.parse(json);
        if (noRooms) ((List<?>) state.get("map").get("rooms").raw()).clear();
        Ui ui = new Ui();
        ui.appVersion = "0.1.0";
        ui.openedAt = 1000;
        ui.firstDone = true;
        ui.bgMode = bg;
        ui.mapFollow = follow;
        ui.tab = "map";
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        DesktopPainter p = new DesktopPainter(art, g);
        p.ignoreClipRects = !shapeClip;
        Hud.draw(p, state, ui, words, 1000);
        g.dispose();
        return img;
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]), dir = new File(a[1]);
        boolean[][] mask = screen(inside(art));
        int inCount = 0;
        for (boolean[] row : mask) for (boolean b : row) if (b) inCount++;
        System.out.println("parchment inside: " + inCount + " px on the screen");
        // the core's own mask must agree with the check's, pixel for pixel
        DesktopPainter probe = new DesktopPainter(art, new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics());
        float[] rects = ParchmentMask.interior(probe);
        ok(rects != null, "ParchmentMask finds the interior in the bundle");
        boolean[][] fromRects = new boolean[1080][1240];
        for (int i = 0; rects != null && i + 3 < rects.length; i += 4)
            for (int y = (int) rects[i + 1]; y < (int) (rects[i + 1] + rects[i + 3]); y++)
                for (int x = (int) rects[i]; x < (int) (rects[i] + rects[i + 2]); x++) fromRects[y][x] = true;
        int diff = 0;
        for (int y = 0; y < 1080; y++) for (int x = 0; x < 1240; x++) if (fromRects[y][x] != mask[y][x]) diff++;
        ok(diff == 0, "the clip rectangles are the inside: " + diff + " pixels differ");
        System.out.println("clip rectangles: " + (rects == null ? 0 : rects.length / 4));
        // the shaded rim: inside pixels touching the outline are in the mask (no paper-coloured gap)
        Json.J wj = Json.parse(new String(Files.readAllBytes(new File(art, "strings/en.json").toPath()), "UTF-8"));
        Map<String, String> w = new HashMap<>();
        for (Map.Entry<String, Object> e : wj.map().entrySet()) w.put(e.getKey(), (String) e.getValue());
        Words words = new Words(w, Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8")));
        File[] files = dir.listFiles((d, n) -> n.endsWith(".json"));
        java.util.Arrays.sort(files);
        int tests = 0;
        long outside = 0, lost = 0, mapPx = 0;
        int topCols = 0, topMin = 99, topMax = 0, leftRows = 0, rightRows = 0, leftMin = 99, leftMax = 0, rightMin = 99, rightMax = 0;
        for (File f : files) {
            String json = new String(Files.readAllBytes(f.toPath()), "UTF-8");
            for (String bg : new String[]{"pale", "dirt", "dynamic"})
                for (boolean follow : new boolean[]{true, false}) {
                    BufferedImage A = draw(art, json, bg, follow, true, false, words), B = draw(art, json, bg, follow, false, false, words),
                            E = draw(art, json, bg, follow, true, true, words);
                    tests++;
                    long out = 0, lst = 0, px = 0;
                    for (int y = 0; y < 1080; y++)
                        for (int x = 0; x < 1240; x++) {
                            boolean mapA = A.getRGB(x, y) != E.getRGB(x, y);
                            if (mapA) px++;
                            if (mapA && !mask[y][x]) out++;
                            if (mask[y][x] && A.getRGB(x, y) != B.getRGB(x, y)) lst++;
                            if (!mask[y][x] && A.getRGB(x, y) != E.getRGB(x, y)) { /* counted as out above */ }
                        }
                    outside += out; lost += lst; mapPx += px;
                    ok(out == 0, f.getName() + " " + bg + (follow ? " follow" : " full") + ": map pixels outside the inside: " + out);
                    ok(lst == 0, f.getName() + " " + bg + (follow ? " follow" : " full") + ": map pixels lost inside it: " + lst);
                    // (2) rows 0 to 909 where the unclipped map reaches the first (last) inside pixel of the row
                    for (int y = 0; y < 910; y++) {
                        int xl = -1, xr = -1;
                        for (int x = 0; x < 1240; x++) if (mask[y][x]) { if (xl < 0) xl = x; xr = x; }
                        if (xl < 0) continue;
                        if (B.getRGB(xl, y) != E.getRGB(xl, y)) {
                            int near = -1;
                            for (int x = xl; x < 1240; x++) if (A.getRGB(x, y) != E.getRGB(x, y)) { near = x; break; }
                            int d = near - (xl - 1);   // the outline's pixel is the one before the first inside pixel
                            leftRows++; leftMin = Math.min(leftMin, d); leftMax = Math.max(leftMax, d);
                        }
                        if (B.getRGB(xr, y) != E.getRGB(xr, y)) {
                            int near = -1;
                            for (int x = xr; x >= 0; x--) if (A.getRGB(x, y) != E.getRGB(x, y)) { near = x; break; }
                            int d = (xr + 1) - near;
                            rightRows++; rightMin = Math.min(rightMin, d); rightMax = Math.max(rightMax, d);
                        }
                    }
                    // (2) the top edge: columns where the unclipped map reaches the first inside pixel of the column
                    for (int x = 0; x < 1240; x++) {
                        int yt = -1;
                        for (int y = 0; y < 910; y++) if (mask[y][x]) { yt = y; break; }
                        if (yt < 0 || B.getRGB(x, yt) == E.getRGB(x, yt)) continue;
                        int near = -1;
                        for (int y = yt; y < 1080; y++) if (A.getRGB(x, y) != E.getRGB(x, y)) { near = y; break; }
                        int d = near - (yt - 1);
                        topCols++; topMin = Math.min(topMin, d); topMax = Math.max(topMax, d);
                    }
                }
        }
        System.out.println("drawn: " + tests + " states x views x backgrounds, map pixels in all: " + mapPx);
        System.out.println("map pixels outside the inside: " + outside + "; lost inside it: " + lost);
        System.out.println("left tear: " + leftRows + " rows where a room reaches it, distance to the outline " + leftMin + " to " + leftMax + " points");
        System.out.println("right edge: " + rightRows + " rows where a room reaches it, distance to the outline " + rightMin + " to " + rightMax + " points");
        System.out.println("top edge: " + topCols + " columns where a room reaches it, distance to the outline " + topMin + " to " + topMax + " points");
        ok(topCols > 100, "rooms reach the top edge in the sample (" + topCols + " columns)");
        ok(topMin == 1 && topMax == 1, "top: nearest room pixel is 1 point from the outline");
        ok(leftRows > 50 && rightRows > 50, "rooms reach both edges in the sample (" + leftRows + ", " + rightRows + " rows)");
        ok(leftMin == 1 && leftMax == 1, "left: nearest room pixel is 1 point from the outline");
        ok(rightMin == 1 && rightMax == 1, "right: nearest room pixel is 1 point from the outline");
        System.out.println(bad == 0 ? "MapClipCheck: all " + checks + " checks pass" : "MapClipCheck: " + bad + " of " + checks + " FAILED");
        if (bad > 0) System.exit(1);
    }
}
