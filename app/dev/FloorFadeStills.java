import io.github.seandettmann.schoolbag.core.Backdrops;
import io.github.seandettmann.schoolbag.core.FloorFade;
import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * F1: mid-fade stills of a floor change, off the device (the app crossfades the floor in HudView; here the two floors are
 * blended the same way, by Backdrops.fadeAlpha over FloorFade.MS):
 *   java -cp <classes> FloorFadeStills <art bundle> <state.json (mod.heartsOnTop true)> <out dir>
 * Writes basement_to_caves_<ms>.png and mirror_<ms>.png at 125, 300 and 450 ms.
 */
public final class FloorFadeStills {
    @SuppressWarnings("unchecked")
    static Json.J floor(String base, int stage, int type, boolean mirrored, int backdrop, int keepRooms) {
        Json.J s = Json.parse(base);
        Map<String, Object> f = (Map<String, Object>) s.get("floor").raw();
        f.put("stage", (double) stage); f.put("stageType", (double) type);
        ((Map<String, Object>) s.get("map").raw()).put("mirrored", mirrored);
        ((Map<String, Object>) s.get("room").raw()).put("backdrop", (double) backdrop);
        List<Object> rooms = (List<Object>) s.get("map").get("rooms").raw();
        while (rooms.size() > keepRooms) rooms.remove(rooms.size() - 1);
        ((Map<String, Object>) s.get("map").raw()).put("current", ((Map<String, Object>) rooms.get(Math.min(2, rooms.size() - 1))).get("index"));
        return s;
    }

    static BufferedImage floorImage(File art, Json.J s, Ui ui) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Backdrops.draw(new DesktopPainter(art, g), Backdrops.key(s, ui), 0, 0, 1240, 1080);
        g.dispose();
        return img;
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]), out = new File(a[2]);
        String base = new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8");
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Json.J words = Json.parse(new String(Files.readAllBytes(new File(art, "strings/en.json").toPath()), "UTF-8"));
        Map<String, String> m = new HashMap<>();
        for (Map.Entry<String, Object> e : words.map().entrySet()) m.put(e.getKey(), (String) e.getValue());
        Words w = new Words(m, items);
        out.mkdirs();
        stillPair(art, w, base, out);
    }

    static void stillPair(File art, Words w, String base, File out) throws Exception {
        still2(art, w, floor(base, 2, 0, false, 1, 10), floor(base, 3, 0, false, 4, 5), "basement_to_caves", out);
        still2(art, w, floor(base, 2, 4, false, 31, 10), floor(base, 2, 4, true, 31, 10), "mirror", out);
    }

    /** The first frame of the new state starts the fade, so each still draws the old state first at the shared Ui. */
    static void still2(File art, Words w, Json.J from, Json.J to, String name, File out) throws Exception {
        for (long ms : new long[]{125, 300, 450}) {
            Ui ui = new Ui();
            ui.firstDone = true;
            ui.tab = "map";
            ui.mapFollow = false;
            ui.appVersion = "0.1.0";
            BufferedImage frame = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = frame.createGraphics();
            BufferedImage under = floorImage(art, from, ui), over = floorImage(art, to, ui);
            g.drawImage(under, 0, 0, null);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Backdrops.fadeAlpha(ms, FloorFade.MS)));
            g.drawImage(over, 0, 0, null);
            g.setComposite(AlphaComposite.SrcOver);
            // the state before the change goes through an off-screen frame, so the fade's clock starts with the new one
            BufferedImage scrap = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = scrap.createGraphics();
            Hud.draw(new DesktopPainter(art, sg), from, ui, w, 1000, false);
            Hud.draw(new DesktopPainter(art, sg), to, ui, w, 2000, false);   // the fade starts here
            sg.dispose();
            Hud.draw(new DesktopPainter(art, g), to, ui, w, 2000 + ms, false);
            g.dispose();
            ImageIO.write(frame, "png", new File(out, name + "_" + ms + ".png"));
        }
    }
}
