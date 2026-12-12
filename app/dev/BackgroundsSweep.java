import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;

/**
 * Contact sheets of Settings > Backgrounds (docs/backgrounds-settings.md, "Sweep"), through Render:
 *   java -cp <classes> BackgroundsSweep <art bundle> <state.json> <outdir>
 * One sheet per scene: the three modes (Pale, Dirt, Dynamic) side by side, half scale. Plus tabs.png: the Map,
 * Items and Notes tabs (rows) in each mode (columns). The state is a mock_server "normal" state; each scene sets
 * its floor and room through Render's options. The output is the game's art: keep it out of the repo (use /tmp).
 */
public final class BackgroundsSweep {
    static final String[] MODES = {"pale", "dirt", "dynamic"};
    static final int CW = 620, CH = 540, LEFT = 110, TOP = 70;

    /** name, tab, Render options. */
    static final String[][] SCENES = {
        {"basement_ordinary_map", "map", "stage=1", "roomtype=1"},
        {"caves_shop_items", "items", "stage=3", "roomtype=2"},
        {"depths_curse_room", "notes", "stage=5", "roomtype=10"},
        {"mirror_downpour_map", "map", "stage=4", "stagetype=1", "mirrored=1", "roomtype=1"},
        {"planetarium_map", "map", "stage=2", "roomtype=24"},
    };

    static Method render;
    static File art, state, out;
    static int n = 0;

    static BufferedImage shot(String tab, String... opts) throws Exception {
        if (render == null) render = Class.forName("Render").getMethod("main", String[].class);
        File f = new File(out, ".cell.png");
        String[] args = new String[4 + opts.length + 1];
        args[0] = art.getPath(); args[1] = state.getPath(); args[2] = f.getPath(); args[3] = tab;
        System.arraycopy(opts, 0, args, 4, opts.length);
        args[args.length - 1] = "seed=1";
        render.invoke(null, (Object) args);
        BufferedImage full = ImageIO.read(f), half = new BufferedImage(CW, CH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = half.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(full, 0, 0, CW, CH, null);
        g.dispose();
        n++;
        return half;
    }

    static String[] join(String[] a, String... b) {
        String[] r = new String[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    static BufferedImage sheet(String title, int rows, int cols) {
        BufferedImage s = new BufferedImage(LEFT + cols * CW, TOP + rows * CH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = s.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, s.getWidth(), s.getHeight());
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        g.drawString(title, 8, 28);
        g.dispose();
        return s;
    }

    static void label(BufferedImage s, String text, int x, int y) {
        Graphics2D g = s.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        g.drawString(text, x, y);
        g.dispose();
    }

    static void put(BufferedImage s, BufferedImage cell, int row, int col) {
        Graphics2D g = s.createGraphics();
        g.drawImage(cell, LEFT + col * CW, TOP + row * CH, null);
        g.dispose();
    }

    static void save(BufferedImage s, String name) throws Exception {
        File f = new File(out, name);
        ImageIO.write(s, "png", f);
        System.out.println(f.getPath() + " " + f.length() + " bytes " + s.getWidth() + "x" + s.getHeight());
    }

    public static void main(String[] a) throws Exception {
        art = new File(a[0]); state = new File(a[1]); out = new File(a[2]);
        out.mkdirs();
        for (String[] sc : SCENES) {
            String[] base = java.util.Arrays.copyOfRange(sc, 2, sc.length);
            BufferedImage s = sheet(sc[0], 1, MODES.length);
            for (int c = 0; c < MODES.length; c++) {
                label(s, MODES[c], LEFT + c * CW + 8, TOP - 10);
                put(s, shot(sc[1], join(base, "bg=" + MODES[c])), 0, c);
            }
            save(s, sc[0] + ".png");
        }
        // the tabs in each mode: Basement ordinary
        String[] tabs = {"map", "items", "notes"};
        BufferedImage s = sheet("tabs in each mode (Basement)", tabs.length, MODES.length);
        for (int c = 0; c < MODES.length; c++) label(s, MODES[c], LEFT + c * CW + 8, TOP - 10);
        for (int r = 0; r < tabs.length; r++) {
            label(s, tabs[r], 8, TOP + r * CH + 24);
            for (int c = 0; c < MODES.length; c++) put(s, shot(tabs[r], "stage=1", "roomtype=1", "bg=" + MODES[c]), r, c);
        }
        save(s, "tabs.png");
        new File(out, ".cell.png").delete();
        System.out.println(n + " renders");
    }
}
