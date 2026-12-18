import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;

/**
 * T93: after a death (death.gameOver true) the Map, Items and Notes tabs draw exactly what they draw in a live
 * run: the same state with gameOver true and false gives the same pixels on each, and Select still toggles
 * the map between following the room and the whole floor.
 *   java -cp <classes> GameOverCheck <art bundle> <state.json (gameOver false)>
 */
public final class GameOverCheck {
    static int bad = 0;

    @SuppressWarnings("unchecked")
    static void over(Json.J state, boolean on) {
        java.util.Map<String, Object> death = (java.util.Map<String, Object>) ((java.util.Map<String, Object>) state.raw()).get("death");
        death.put("gameOver", on);
    }

    static int[] draw(File art, Json.J state, Json.J items, Ui ui) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Hud.draw(new DesktopPainter(art, g), state, ui, new Words(new HashMap<>(), items), 1000);
        g.dispose();
        return img.getRGB(0, 0, 1240, 1080, null, 0, 1240);
    }

    static void expect(String what, boolean ok) {
        if (!ok) { System.out.println("FAIL " + what); bad++; }
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J state = Json.parse(new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8"));
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        for (String tab : new String[]{"map", "items", "notes"}) {
            for (boolean detail : new boolean[]{false, true}) {
                if (detail && !tab.equals("items")) continue;
                Ui live = new Ui(), dead = new Ui();
                live.tab = tab; dead.tab = tab;
                live.detail = detail; dead.detail = detail;
                over(state, false);
                int[] before = draw(art, state, items, live);
                over(state, true);
                int[] after = draw(art, state, items, dead);
                expect(tab + (detail ? " (item detail)" : "") + ": gameOver true draws the same as false", Arrays.equals(before, after));
                expect(tab + ": the page is not blank", Arrays.stream(after).distinct().count() > 50);
            }
        }
        // Select still toggles follow / whole floor after a death
        over(state, true);
        Ui ui = new Ui();
        draw(art, state, items, ui);
        boolean was = ui.mapFollow;
        ui.mapButton(state);
        expect("Select on the Map toggles follow / whole floor after a death", ui.mapFollow != was);
        System.out.println(bad == 0 ? "GameOverCheck ok" : "GameOverCheck FAILED");
        if (bad > 0) System.exit(1);
    }
}
