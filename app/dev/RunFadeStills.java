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
import java.util.Map;

/**
 * F2: mid-fade stills of a run starting and a run ending, off the device, through Hud.draw (it draws the floor, the wall,
 * the parchment, the page and the HUD itself, as the app's layers do):
 *   java -cp <classes> RunFadeStills <art bundle> <state.json (mod.heartsOnTop true)> <out dir> [bg=pale|dirt|dynamic]
 * Writes start_<ms>.png and end_<ms>.png at 0, 150, 300, 450, 600, 825 and 1050 ms, and grace_*.png: the HUD 9.9 s into silence
 * (still the HUD) and the fade of the run's end begun just after the grace (10.0 s and the 600 ms into it).
 */
public final class RunFadeStills {
    static Ui ui(String bg) {
        Ui ui = new Ui();
        ui.appVersion = "0.1.0";
        ui.firstDone = true;
        ui.everAnswered = true;
        ui.tab = "map";
        ui.mapFollow = false;
        ui.bgMode = bg;
        return ui;
    }

    static void frame(File art, Words w, Json.J s, Ui ui, long now, File out) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Hud.draw(new DesktopPainter(art, g), s, ui, w, now);
        g.dispose();
        ImageIO.write(img, "png", out);
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]), out = new File(a[2]);
        String bg = a.length > 3 ? a[3].replace("bg=", "") : "dynamic";
        Json.J run = Json.parse(new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8"));
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Json.J words = Json.parse(new String(Files.readAllBytes(new File(art, "strings/en.json").toPath()), "UTF-8"));
        Map<String, String> m = new HashMap<>();
        for (Map.Entry<String, Object> e : words.map().entrySet()) m.put(e.getKey(), (String) e.getValue());
        Words w = new Words(m, items);
        out.mkdirs();
        Hud.seed(1);
        long[] ts = {0, 150, 300, 450, 600, 825, 1050};
        for (long ms : ts) {
            // the page first (the fade's clock starts with the first frame that has the run), then the run, ms later
            Ui u = ui(bg);
            frame(art, w, null, u, 1000, new File(out, "scrap.png"));
            frame(art, w, run, u, 2000, new File(out, "scrap.png"));   // the first frame with the run: the fade's 0
            frame(art, w, run, u, 2000 + ms, new File(out, "start_" + ms + ".png"));
        }
        for (long ms : ts) {
            Ui u = ui(bg);
            frame(art, w, run, u, 1000, new File(out, "scrap.png"));
            frame(art, w, run, u, 5000, new File(out, "scrap.png"));   // 4 s on, the HUD settled
            frame(art, w, null, u, 9000, new File(out, "scrap.png"));          // the run's end begins here
            frame(art, w, null, u, 9000 + ms, new File(out, "end_" + ms + ".png"));
        }
        // the grace: the mod goes quiet (a floor loading); HudView keeps the state for 10 s, so Hud.draw still gets the run
        Ui u = ui(bg);
        frame(art, w, run, u, 1000, new File(out, "scrap.png"));
        frame(art, w, run, u, 10_900, new File(out, "grace_9900ms_still_the_hud.png"));
        frame(art, w, null, u, 11_001, new File(out, "grace_over_0ms.png"));     // 10.001 s of silence: the run has ended
        frame(art, w, null, u, 11_001 + 600, new File(out, "grace_over_600ms.png"));
        new File(out, "scrap.png").delete();
    }
}
