package io.github.seandettmann.schoolbag.core;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks every card's name on the Map strip, in every language in the art
 * bundle, off the device: at the size the strip picks (TabMap.fit) it takes at
 * most two lines, no line is wider than the strip's half, and a tarot card's
 * number never ends a line or loses its dash ("X - Wheel of" / "Fortune?").
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.CardCheck <art bundle>
 */
public final class CardCheck {
    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Painter p = new Measured(art);
        float width = (TabMap.STRIP_X1 - TabMap.POCKET_W - 16) - (TabMap.STRIP_HALF + 12); // as TabMap's single pocket item
        Json.J cards = Json.parse(read(new File(art, "data/items.json"))).get("cards");
        int bad = 0, checked = 0, numbered = 0;
        File[] langs = new File(art, "strings").listFiles((d, n) -> n.endsWith(".json"));
        java.util.Arrays.sort(langs);
        for (File lf : langs) {
            Json.J words = Json.parse(read(lf));
            for (Map.Entry<String, Object> e : cards.map().entrySet()) {
                String key = new Json.J(e.getValue()).get("name").str();
                if (!key.startsWith("#")) continue;
                String name = words.get(key.substring(1)).str(null);
                if (name == null) continue;
                checked++;
                boolean num = name.matches("^[0IVXLC]+ - .*");
                if (num) numbered++;
                TabMap.Fit f = TabMap.fit(p, name, false, width);
                String why = null;
                if (f.lines.size() > 2) why = f.lines.size() + " lines";
                else if (TabMap.tooWide(p, f.size, f.lines, width)) why = "too wide";
                else if (num && !f.lines.get(0).matches("^[0IVXLC]+ -( .*)?$")) why = "the number lost its dash";
                else if (num && f.lines.size() > 1 && f.lines.get(1).startsWith("-")) why = "a line starts with the dash";
                if (why != null) {
                    bad++;
                    System.out.printf("BAD %s card %s at %.0f: %s  %s%n", lf.getName(), e.getKey(), f.size, why, f.lines);
                }
            }
        }
        System.out.println(checked + " card names in " + langs.length + " languages (" + numbered
                + " with a tarot number), " + bad + " that don't fit");
        if (bad > 0) System.exit(1);
    }

    static String read(File f) throws Exception { return new String(Files.readAllBytes(f.toPath()), "UTF-8"); }

    /** The bundle's sizes, and text measured in the game's fonts as the desktop renderer does. */
    static final class Measured extends LineCheck.Sizes {
        private final Map<Face, Font> fonts = new HashMap<>();
        private final FontRenderContext frc = new FontRenderContext(null, true, true);

        Measured(File art) throws Exception {
            super(art);
            for (Face f : Face.values())
                fonts.put(f, f.file == null ? new Font("SansSerif", Font.PLAIN, 10)
                        : Font.createFont(Font.TRUETYPE_FONT, new File(art, f.file)));
        }

        @Override public float width(Face face, float size, String s) {
            return (float) fonts.get(face).deriveFont(size).getStringBounds(s, frc).getWidth();
        }
    }
}
