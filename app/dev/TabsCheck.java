import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;

/**
 * T64: a tap on a tab icon in the right column (Map, Items, Notes = the Room page) selects that tab,
 * and a tap beside the icons selects nothing.
 *   java -cp <classes> TabsCheck <art bundle> <state.json>
 */
public final class TabsCheck {
    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J state = Json.parse(new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8"));
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Ui ui = new Ui();
        int bad = 0;
        float[][] taps = {{1160, 600, 0}, {1160, 740, 1}, {1160, 880, 2}, {1160, 600, 0}};
        String[] tabs = {"map", "items", "room"};
        for (float[] t : taps) {
            draw(art, state, ui, items);
            boolean hit = ui.tap(t[0], t[1]);
            String want = tabs[(int) t[2]];
            if (!hit || !ui.tab.equals(want)) { System.out.println("FAIL tap " + t[1] + ": hit " + hit + ", tab " + ui.tab + ", want " + want); bad++; }
        }
        draw(art, state, ui, items);
        ui.tab = "items";
        draw(art, state, ui, items);
        if (ui.tap(1160, 500) && !ui.tab.equals("items")) { System.out.println("FAIL a tap above the icons changed the tab to " + ui.tab); bad++; }
        System.out.println(bad == 0 ? "TabsCheck ok" : "TabsCheck FAILED");
        if (bad > 0) System.exit(1);
    }

    private static void draw(File art, Json.J state, Ui ui, Json.J items) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Hud.draw(new DesktopPainter(art, g), state, ui, new Words(new HashMap<>(), items), 1000);
        g.dispose();
    }
}
