import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Painter;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * T149: Jacob and Esau's header rows are gone while the mod draws their things on the top screen (mod.twinItemsOnTop true),
 * and stay as they were when the flag is false or missing (an older mod), on every tab, playing and paused.
 *
 *   java -cp <classes> TwinRowsCheck <art bundle> <state.json (mod.heartsOnTop true)>
 */
public final class TwinRowsCheck {
    static int bad = 0;

    static void ok(boolean c, String what) {
        if (!c) { bad++; System.out.println("FAIL " + what); }
    }

    /** One frame: what was drawn in the header's left part (the rows' place), and the tap targets there. */
    static List<String> header(File art, Json.J state, String tab, Json.J items) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Painter real = new DesktopPainter(art, g);
        List<String> seen = new ArrayList<>();
        InvocationHandler h = (proxy, m, args) -> {
            if (m.getName().equals("sprite") && ((String) args[0]).startsWith("head_") && (Float) args[2] < 170) seen.add("head " + args[0]);
            if (m.getName().equals("picture") && "trinkets".equals(args[0]) && (Float) args[3] < 170) seen.add("trinket " + args[1]);
            return m.invoke(real, args);
        };
        Painter p = (Painter) Proxy.newProxyInstance(Painter.class.getClassLoader(), new Class<?>[]{Painter.class}, h);
        Ui ui = new Ui();
        ui.tab = tab;
        Hud.seed(1);
        Hud.draw(p, state, ui, new Words(new HashMap<>(), items), 1000);
        g.dispose();
        for (Ui.Hit hit : ui.hits) if (hit.x < 640 && hit.y + hit.h / 2f < 170) seen.add("tap " + hit.x + "," + hit.y);
        return seen;
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J state = Json.parse(new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8"));
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        // make the run Jacob and Esau's: the first player twice, with a trinket and two cards each
        List<Object> players = (List<Object>) state.get("players").raw();
        Map<String, Object> jacob = (Map<String, Object>) players.get(0);
        jacob.put("type", 19.0);
        jacob.put("trinkets", Json.parse("[{\"slot\":0,\"id\":1}]").raw());
        jacob.put("pockets", Json.parse("[{\"slot\":0,\"kind\":\"card\",\"id\":6,\"name\":\"A\"},{\"slot\":1,\"kind\":\"card\",\"id\":1,\"name\":\"B\"}]").raw());
        Map<String, Object> esau = new HashMap<>(jacob);
        esau.put("type", 20.0);
        jacob.put("twin", Json.parse("{\"index\":1,\"main\":true}").raw());
        esau.put("twin", Json.parse("{\"index\":0,\"main\":false}").raw());
        players.clear();
        players.add(jacob);
        players.add(esau);
        Map<String, Object> mod = (Map<String, Object>) state.get("mod").raw();
        for (Object flag : Arrays.asList(Boolean.TRUE, Boolean.FALSE, null)) {
            if (flag == null) mod.remove("twinItemsOnTop"); else mod.put("twinItemsOnTop", flag);
            for (boolean paused : new boolean[]{false, true}) {
                ((Map<String, Object>) state.raw()).put("pauseMenu", paused);
                for (String tab : new String[]{"map", "items", "notes", "settings"}) {
                    List<String> seen = header(art, state, tab, items);
                    String where = "flag " + flag + ", " + tab + (paused ? ", paused: " : ": ");
                    if (Boolean.TRUE.equals(flag)) ok(seen.isEmpty(), where + "still in the header " + seen);
                    else ok(seen.contains("head head_jacob") && seen.contains("head head_esau") && seen.contains("trinket 1"), where + "the rows are missing " + seen);
                }
            }
        }
        System.out.println(bad == 0 ? "TwinRowsCheck ok" : "TwinRowsCheck " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}
