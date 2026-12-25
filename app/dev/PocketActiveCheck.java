package io.github.seandettmann.schoolbag.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * T160: every item picture in the bundle, as a pocket active (any item can be put in that slot), fits the left column between
 * the pickups and the trinkets, with its bar on its left: with three pickup rows, four (the Bethanys) and Tainted ???'s poop
 * queue, under the highest trinkets a pair can reach.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.PocketActiveCheck <art bundle>
 */
public final class PocketActiveCheck {
    static int bad = 0;

    static void ok(boolean c, String what) {
        if (!c) { bad++; System.out.println("FAIL " + what); }
    }

    public static void main(String[] args) throws Exception {
        File art = new File(args[0]);
        // DesktopPainter is outside the package (the default one), so it is made by name
        Painter p = (Painter) Class.forName("DesktopPainter").getConstructor(File.class, java.awt.Graphics2D.class)
                .newInstance(art, new BufferedImage(Hud.W, Hud.H, BufferedImage.TYPE_INT_ARGB).createGraphics());

        // the highest the trinkets reach: every trinket in either place beside the one with the tallest drawing
        List<Integer> trinkets = new ArrayList<>();
        int tallest = 0, tall = 0;
        for (int id = 1; id < 250; id++) {
            int[] b = p.pictureBounds("trinkets", id);
            if (b == null) continue;
            trinkets.add(id);
            if (b[2] <= 32 && b[3] > tall) { tall = b[3]; tallest = id; }
        }
        float trinketsTop = Hud.H;
        for (int id : trinkets)
            for (List<Integer> pair : Arrays.asList(Arrays.asList(id, tallest), Arrays.asList(tallest, id)))
                trinketsTop = Math.min(trinketsTop, Trinkets.layout(p, pair).top);

        String[] players = {"{\"type\":0}", "{\"type\":18}", "{\"type\":25,\"poops\":{\"max\":9,\"queue\":[1]}}"};
        int items = 0, smallest = PocketActive.ZOOM;
        for (int id = 1; id < 1000; id++) {
            int[] b = p.pictureBounds("items", id);
            if (b == null) continue;
            items++;
            for (String player : players)
                for (boolean bar : new boolean[]{true, false}) {
                    float top = PocketActive.pickupsBottom(p, Json.parse(player)) + PocketActive.GAP, bottom = trinketsTop - PocketActive.GAP;
                    PocketActive.Layout l = PocketActive.layout(p, b, bar, top, bottom);
                    float edge = Trinkets.parchmentEdge(p, l.y, l.y + l.h);
                    String what = "item " + id + " player " + player + (bar ? " with bar" : "") + " (" + l.barX + "," + l.y + " " + l.w + "x" + l.h + " at " + l.zoom + "x)";
                    ok(l.barX >= PocketActive.MARGIN && l.x + l.w <= edge, "inside the column: " + what + ", edge " + edge);
                    ok(l.y >= top && l.y + l.h <= bottom, "between pickups " + top + " and trinkets " + bottom + ": " + what);
                    ok(!bar || l.barX + Hud.BAR_INK_W * l.barZoom < l.x - l.zoom, "bar left of the item and its outline: " + what);
                    smallest = Math.min(smallest, l.zoom);
                }
        }
        ok(items > 700, "item pictures found: " + items);

        Json.J both = Json.parse("{\"actives\":[{\"slot\":0,\"id\":105},{\"slot\":3,\"id\":476},{\"slot\":2,\"id\":45}]}");
        ok(PocketActive.of(both).get("id").integer() == 45, "slot 2 before slot 3");
        ok(PocketActive.of(Json.parse("{\"actives\":[{\"slot\":3,\"id\":476}]}")).get("id").integer() == 476, "slot 3 when 2 is empty");
        ok(!PocketActive.of(Json.parse("{\"actives\":[{\"slot\":0,\"id\":105},{\"slot\":1,\"id\":45}]}")).exists(), "the held actives are not pocket actives");

        System.out.println(items + " pictures, trinkets reach y " + trinketsTop + ", smallest zoom " + smallest + ", " + bad + " failures");
        if (bad > 0) System.exit(1);
    }
}
