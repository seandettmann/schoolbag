import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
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
 * Stills of the switch animation (T66) and the tab Pop (T67), off the device:
 *   java -cp <classes> SwitchStills <art bundle> <state.json> <out dir>
 * Pockets are "kind:id:color" lists; each still is named for what it shows.
 */
public final class SwitchStills {
    @SuppressWarnings("unchecked")
    static void pockets(Json.J st, String list) {
        List<Object> pk = (List<Object>) st.get("players").at(0).get("pockets").raw();
        pk.clear();
        String[] items = list.split(",");
        for (int i = 0; i < items.length; i++) {
            String[] k = items[i].split(":");
            Map<String, Object> m = new HashMap<>();
            m.put("slot", (double) i); m.put("kind", k[0]); m.put("id", Double.valueOf(k[1])); m.put("color", Double.valueOf(k[2]));
            m.put("identified", Boolean.FALSE); m.put("name", k[0].equals("card") ? "#X" : "");
            pk.add(m);
        }
    }

    @SuppressWarnings("unchecked")
    static void swapActives(Json.J st) {
        List<Object> acts = (List<Object>) st.get("players").at(0).get("actives").raw();
        Map<String, Object> a0 = (Map<String, Object>) acts.get(0), a1 = (Map<String, Object>) acts.get(1);
        Object id = a0.get("id"); a0.put("id", a1.get("id")); a1.put("id", id);
    }

    static void frame(File art, Words w, Ui ui, Json.J st, long now, File out) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        DesktopPainter p = new DesktopPainter(art, g);
        Hud.draw(p, st, ui, w, now);
        g.dispose();
        ImageIO.write(img, "png", out);
    }

    /** before -> after switch, a still at each of the given times (ms into the 280). */
    static void run(File art, Words w, String base, String name, String before, String after, boolean actives, File dir, int... at) throws Exception {
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.bgMode = "pale";
        Json.J b = Json.parse(base), a = Json.parse(base);
        if (before != null) { pockets(b, before); pockets(a, after); }
        if (actives) swapActives(a);
        frame(art, w, ui, b, 1000, new File(dir, "_before.png"));
        frame(art, w, ui, a, 2000, new File(dir, "_t0.png"));
        for (int t : at) frame(art, w, ui, a, 2000 + t, new File(dir, name + "_" + t + "ms.png"));
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]), dir = new File(a[2]);
        dir.mkdirs();
        String base = new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8");
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Map<String, String> none = new HashMap<>();
        Words w = new Words(none, items);
        run(art, w, base, "swap_pills", "pill:0:3,pill:0:5", "pill:0:5,pill:0:3", false, dir, 0, 70, 140, 210);
        run(art, w, base, "flip_cards", "card:1:0,card:2:0", "card:2:0,card:1:0", false, dir, 40, 70, 110, 140, 170, 210);
        run(art, w, base, "swap_pill_rune", "pill:0:3,card:32:0", "card:32:0,pill:0:3", false, dir, 140);
        run(art, w, base, "flip_card_front_pill_back", "pill:0:3,card:1:0", "card:1:0,pill:0:3", false, dir, 70, 110);
        run(art, w, base, "actives", null, null, true, dir, 0, 70, 140, 210);
        // T67: the Pop (a 200 ms light and dim, no zoom) near its end on each tab, and a rest frame beside it
        String[][] tabs = {{"map", "items"}, {"items", "map"}, {"notes", "items"}};
        String[] names = {"map", "items", "notes"};
        for (int i = 0; i < 3; i++) {
            Ui ui = new Ui();
            ui.firstDone = true;
            ui.bgMode = "pale";
            ui.tab = tabs[i][1];
            Json.J st = Json.parse(base);
            frame(art, w, ui, st, 1000, new File(dir, "_x.png"));
            ui.selectTab(tabs[i][0]);
            frame(art, w, ui, st, 2000, new File(dir, "_x.png"));
            frame(art, w, ui, st, 2000 + 4 * 45 + 5, new File(dir, "pop_" + names[i] + ".png"));
            frame(art, w, ui, st, 2000 + 1000, new File(dir, "_rest_" + names[i] + ".png"));
        }
        new File(dir, "_x.png").delete();
        new File(dir, "_before.png").delete();
        new File(dir, "_t0.png").delete();
    }
}
