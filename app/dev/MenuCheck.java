package io.github.seandettmann.schoolbag.core;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;

/**
 * Checks what the menu pages share (core/Menu), off the device: the art bundle has every region they cut from
 * (tools/artbundle/cut_menuwords.py and paper3ds_plain), every helper draws where it says, and covering the
 * parchment's doodles leaves none of them showing, the repeated rows included.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.MenuCheck <art bundle> [out.png]
 */
public final class MenuCheck {
    static final String[] WORDS = {"hud", "bg", "on", "off", "dyn", "dirt", "pale", "cur", "hold", "setup", "controls", "problems",
            "tap", "select", "pause", "twof", "redc", "offline", "stuck", "oldmod", "lag", "bag", "credits", "thegame", "inspired",
            "bossbars", "ai", "themod", "theapp", "details", "btn_select", "rkey", "rkeys"};
    static int bad;

    static void ok(boolean good, String what) {
        if (!good) bad++;
        System.out.println((good ? "ok   " : "FAIL ") + what);
    }

    static BufferedImage img;
    static Graphics2D g;

    static void clear() {
        g.setBackground(new java.awt.Color(0, 0, 0, 0));
        g.clearRect(0, 0, 1240, 1080);
    }

    /** The box of what has been drawn since clear() as {left, top, right, bottom}, or null. */
    static int[] box() {
        int l = 9999, t = 9999, r = -1, b = -1;
        for (int y = 0; y < 1080; y++)
            for (int x = 0; x < 1240; x++)
                if (img.getRGB(x, y) >>> 24 != 0) {
                    l = Math.min(l, x);
                    t = Math.min(t, y);
                    r = Math.max(r, x + 1);
                    b = Math.max(b, y + 1);
                }
        return r < 0 ? null : new int[]{l, t, r, b};
    }

    static void drew(String what, int left, int top, int right, int bottom) {
        int[] b = box();
        boolean good = b != null && b[0] >= left && b[1] >= top && b[2] <= right && b[3] <= bottom;
        ok(good, what + " draws inside " + left + "," + top + " to " + right + "," + bottom + (b == null ? ": nothing drawn" : ": " + java.util.Arrays.toString(b)));
        clear();
    }

    /** Pixels of the parchment's doodle colour (its torn edge's shading is the same one). */
    static int doodlePixels() {
        int n = 0, doodle = 0xFFB09C87;
        for (int y = 0; y < 1080; y++)
            for (int x = 0; x < 1240; x++)
                if (img.getRGB(x, y) == doodle) n++;
        return n;
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        g = img.createGraphics();
        Painter p = (Painter) Class.forName("DesktopPainter").getConstructor(File.class, Graphics2D.class).newInstance(art, g);
        Hud h = new Hud(p, new Ui(), new Words(new HashMap<>(), Json.parse("{}")), 1000);
        Menu m = new Menu(h);

        java.util.List<String> names = new java.util.ArrayList<>();
        for (String w : WORDS) names.add("mw_" + w);
        for (int i = 0; i <= 10; i++) names.add("mw_tally" + i);
        for (String r : new String[]{"paper3ds_plain", "sc_coin", "sc_xface", "sc_smile", "sc_guy", "sc_star", "sc_moon", "i-treasureroom", "i-boss"}) names.add(r);
        int found = 0;
        for (String n : names) {
            if (p.regionBounds(n) != null) found++;
            else ok(false, "no region " + n);
        }
        ok(found == names.size(), found + " of " + names.size() + " regions found");
        if (bad != 0) System.exit(1);

        float w = m.stand("mw_setup", 300, 500, 1f);
        ok(w == m.width("mw_setup") && w > 0, "stand returns the word's width");
        drew("a word on a base line", 300, 500 - (int) m.height("mw_setup"), 300 + (int) w, 500);
        m.middle("mw_dyn", 300, 500, Menu.Z);
        int half = (int) Math.ceil(m.height("mw_dyn") / 2);
        drew("a word on a middle", 300, 500 - half, 300 + (int) m.width("mw_dyn"), 500 + half);
        m.pointer(400, 500, Menu.POINT_NAME);
        int[] b = box();
        ok(b != null && b[0] == 400 - (int) Menu.POINT_NAME, "the pointer's left edge is " + (int) Menu.POINT_NAME + " left of its link");
        clear();
        m.picture("mw_rkey", 600, 500, 8);
        drew("a picture", 500, 400, 700, 600);
        m.header("Help", "sc_coin", "sc_xface", 90, 212);
        float tw = m.titleWidth("Help");
        drew("the header", (int) (Menu.HEAD_CX - tw / 2 - 170), 100, (int) (Menu.HEAD_CX + tw / 2 + 170), 300);
        m.header("Performance", null, null, 0, 0);
        drew("a header without doodles", (int) Menu.LEFT - 40, 100, (int) Menu.RIGHT + 20, 300);

        float sw = m.sentence("Done", Menu.CX, 400, Menu.BIG, Style.INK_1, Menu.MIDDLE);
        drew("a sentence", (int) (Menu.CX - sw / 2) - 4, 400, (int) (Menu.CX + sw / 2) + 4, 470);
        m.sentence("Done", Menu.RIGHT, 400, Menu.SMALL, Style.INK_1, Menu.ENDING);
        drew("a sentence ending at x", 700, 400, (int) Menu.RIGHT + 4, 460);
        float y = m.paragraph("In Manage Workshop, untick Schoolbag, save, tick it, save.", Menu.CX - 370, 400, 740, Menu.BIG, Menu.BIG_LEAD, Style.INK_2, Menu.MIDDLE);
        ok(y == 400 + 2 * Menu.BIG_LEAD, "the paragraph wraps to two lines");
        drew("a paragraph", (int) Menu.LEFT, 400, (int) Menu.RIGHT, (int) y + 8);
        m.tick(300, 400, Style.PLUS);
        drew("the tick", 300, 400, 348, 438);
        m.cross(300, 400, Style.BAD_RED);
        drew("the cross", 300, 400, 338, 436);
        m.dots(300, 400, 400, Style.INK_3);
        drew("the dotted leader", 300, 400, 404, 404);
        float right = m.chip("--luadebug", 340, 650, Menu.BIG);
        drew("the chip", 340, 646, (int) Math.ceil(right), 650 + (int) Menu.BIG + 20);
        m.mapTile("i-treasureroom", 300, 400, true);
        drew("the map room", 252, 352, 348, 448);

        Hud.sheetPart(p, "paper3ds_plain", 0, 0, 256, 240);
        int edge = doodlePixels();   // a sheet with no doodles at all: only the edge's shading
        clear();
        Hud.sheet(p);
        int before = doodlePixels();
        m.cover("sncdrlb");
        int after = doodlePixels();
        ok(before - edge > 1000 && after == edge, "covering every doodle leaves " + (after - edge) + " of " + (before - edge) + " of their pixels");
        if (a.length > 1) ImageIO.write(img, "png", new File(a[1]));

        System.out.println(bad == 0 ? "all ok" : bad + " failed");
        if (bad != 0) System.exit(1);
    }
}
