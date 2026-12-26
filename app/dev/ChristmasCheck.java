package io.github.seandettmann.schoolbag.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * T181: under the Christmas seed (run.christmas) the six reskinned collectibles get the Christmas picture, name and
 * pickup line; off, and for anything else, nothing changes. Needs the art bundle and a mock state.json.
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.ChristmasCheck <art bundle> <state.json>
 */
public final class ChristmasCheck {
    private static int bad;
    private static BufferedImage canvas;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    private static String read(File f) throws Exception { return new String(Files.readAllBytes(f.toPath()), "UTF-8"); }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J items = Json.parse(read(new File(art, "data/items.json")));
        Map<String, String> en = new HashMap<>();
        for (Map.Entry<String, Object> e : Json.parse(read(new File(art, "strings/en.json"))).map().entrySet()) en.put(e.getKey(), String.valueOf(e.getValue()));
        Words w = new Words(en, items);
        String[] names = {"Christmas Love", "Stocking", "Eggnog", "Naughty List", "Candy Cane", "North Pole"};
        String[] normal = new String[names.length];
        for (int i = 0; i < names.length; i++) normal[i] = w.itemName(Christmas.IDS[i]);
        canvas = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Class<?> cls = Class.forName("DesktopPainter");
        java.lang.reflect.Constructor<?> make = cls.getConstructor(File.class, java.awt.Graphics2D.class);
        Painter p = (Painter) make.newInstance(art, canvas.createGraphics());
        int[][] plain = new int[names.length][];
        for (int i = 0; i < names.length; i++) plain[i] = pixels(p, Christmas.IDS[i]);
        String info = lines(w, 150);

        w.christmas(true);
        p.christmas(true);
        for (int i = 0; i < names.length; i++) {
            int id = Christmas.IDS[i];
            ok(w.itemName(id).equals(names[i]), id + " is " + names[i] + " (got " + w.itemName(id) + ")");
            ok(!w.quote("collectibles", id).isEmpty() && w.quote("collectibles", id).equals(en.get(Christmas.key(id) + "_DESCRIPTION")), id + " has the Christmas line");
            ok(new File(art, "items/" + (Christmas.ART + id) + ".png").exists() && !Arrays.equals(plain[i], pixels(p, id)), id + " has the Christmas picture");
        }
        ok(w.text("#TOUGH_LOVE_NAME").equals("Christmas Love"), "a name the mod sends by its code follows too");
        ok(!info.isEmpty() && info.equals(lines(w, 150)), "the info lines stay the normal item's");
        ok(Christmas.picture(true, "trinkets", 150) == 150 && Christmas.picture(true, "items", 151) == 151, "trinkets and other items are left alone");

        w.christmas(false);
        p.christmas(false);
        for (int i = 0; i < names.length; i++)
            ok(w.itemName(Christmas.IDS[i]).equals(normal[i]) && Arrays.equals(plain[i], pixels(p, Christmas.IDS[i])), Christmas.IDS[i] + " is normal again with the seed off");

        Map<String, String> none = new HashMap<>(en);
        none.keySet().removeIf(k -> k.startsWith("CHRISTMAS_LOVE"));
        Words older = new Words(none, items);
        older.christmas(true);
        ok(older.itemName(150).equals(normal[0]), "a string the bundle doesn't have keeps the normal one");

        // the drawn page sets both from the state
        Json.J state = Json.parse(read(new File(a[1])));
        @SuppressWarnings("unchecked") Map<String, Object> run = (Map<String, Object>) state.get("run").raw();
        run.put("christmas", Boolean.TRUE);
        Hud.draw(p, state, new Ui(), w, 1000);
        ok(w.itemName(150).equals("Christmas Love"), "a state with run.christmas turns it on");
        ok(PassiveIcons.names(state).contains("pa_noach") == state.get("passives").get("achievementsOff").bool(), "the trophy follows passives.achievementsOff");
        run.remove("christmas");
        Hud.draw(p, state, new Ui(), w, 1000);
        ok(w.itemName(150).equals(normal[0]), "a state without it turns it off");

        System.out.println(bad == 0 ? "ChristmasCheck: all passed" : "ChristmasCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static String lines(Words w, int id) {
        StringBuilder b = new StringBuilder();
        for (Json.J l : w.lines(id)) b.append(l.str()).append('\n');
        return b.toString();
    }

    /** The picture as drawn, with its drawn part's box. */
    private static int[] pixels(Painter p, int id) {
        java.awt.Graphics2D g = canvas.createGraphics();
        g.setComposite(java.awt.AlphaComposite.Clear);
        g.fillRect(0, 0, 32, 32);
        g.dispose();
        p.picture("items", id, 0, 0, 1, 1f, false);
        int[] out = new int[32 * 32 + 4];
        canvas.getRGB(0, 0, 32, 32, out, 0, 32);
        System.arraycopy(p.pictureBounds("items", id), 0, out, 32 * 32, 4);
        return out;
    }
}
