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
 * T64: a tap on a tab icon in the right column (Map, Items, Notes has its own page since T74) selects that tab,
 * and a tap beside the icons selects nothing. T67: a tap on a tab that isn't open starts its Pop and counts as acted on
 * (the app buzzes for it), a tap on the open tab changes nothing and doesn't (no buzz); the Pop's scale sequence ends
 * at 5x; Select (the game's Map button) returns to the Map from Items and Notes, in the map mode last used, with a Pop.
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
        String[] tabs = {"map", "items", "notes"};
        for (float[] t : taps) {
            draw(art, state, ui, items);
            String was = ui.tab;
            boolean hit = ui.tap(t[0], t[1]);
            String want = tabs[(int) t[2]];
            // acted on (the buzz) only when the tab changed; the open tab's icon again is quiet
            if (hit != !was.equals(want) || !ui.tab.equals(want)) { System.out.println("FAIL tap " + t[1] + ": hit " + hit + ", tab " + ui.tab + ", want " + want); bad++; }
        }
        draw(art, state, ui, items);
        ui.tab = "items";
        draw(art, state, ui, items);
        if (ui.tap(1160, 500) && !ui.tab.equals("items")) { System.out.println("FAIL a tap above the icons changed the tab to " + ui.tab); bad++; }
        bad += pop(art, state, items);
        System.out.println(bad == 0 ? "TabsCheck ok" : "TabsCheck FAILED");
        if (bad > 0) System.exit(1);
    }

    private static void draw(File art, Json.J state, Ui ui, Json.J items) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Hud.draw(new DesktopPainter(art, g), state, ui, new Words(new HashMap<>(), items), 1000);
        g.dispose();
    }

    /** T67: the Pop and Select-to-Map. */
    private static int pop(File art, Json.J state, Json.J items) throws Exception {
        int bad = 0;
        float[] want = {5, 5, 6, 6, 7, 7, 7, 6, 6, 6, 6, 5};
        for (int f = 0; f < 12; f++) {
            float got = Hud.popScale(f * 45 + 10);
            if (got != want[f]) { System.out.println("FAIL Pop frame " + f + ": " + got + ", want " + want[f]); bad++; }
        }
        if (Hud.popScale(-5) != 5 || Hud.popScale(540) != 5 || Hud.popScale(100000) != 5) { System.out.println("FAIL the Pop does not end at 5x"); bad++; }
        float max = 0;
        for (long t = 0; t < 600; t += 5) max = Math.max(max, Hud.popScale(t));
        if (max != 7) { System.out.println("FAIL the Pop's largest frame is " + max + ", want 7"); bad++; }
        // through the Hud: tapping a tab starts the Pop at the next frame; the same tab again does not
        Ui ui = new Ui();
        draw(art, state, ui, items);
        boolean first = ui.tap(1160, 740);   // Items
        if (!first || !ui.tab.equals("items") || !ui.tabPrev.equals("map")) { System.out.println("FAIL a tap on Items: " + first + " " + ui.tab); bad++; }
        long before = ui.tabPopAt;
        draw(art, state, ui, items);
        if (ui.tabPopAt == before || ui.wakeAt == Long.MAX_VALUE) { System.out.println("FAIL the Pop did not start and ask for frames"); bad++; }
        boolean again = ui.tap(1160, 740);
        if (again || !ui.tab.equals("items")) { System.out.println("FAIL a tap on the open tab was acted on: " + again); bad++; }
        // Select from Items and Notes returns to the Map, in the view last used
        for (String from : new String[]{"items", "notes"}) {
            for (boolean follow : new boolean[]{false, true}) {
                ui = new Ui();
                ui.tab = from;
                ui.mapFollow = follow;
                ui.mapButton(state);
                if (!ui.tab.equals("map") || ui.mapFollow != follow || ui.tabPrev == null || !ui.tabPrev.equals(from)) {
                    System.out.println("FAIL Select from " + from + " (follow " + follow + "): tab " + ui.tab + ", follow " + ui.mapFollow); bad++;
                }
            }
        }
        return bad;
    }
}
