package io.github.seandettmann.schoolbag.core;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.Arrays;

/**
 * The game's words, from the art bundle: its string table (one file per
 * language) and its item data (string keys for names and pickup lines, and
 * the info lines from info_display.xml).
 *
 * The game gives names as keys such as "#THE_SAD_ONION_NAME". Modded content
 * has plain names, which pass through. A key with no words yet becomes words
 * made from the key ("Moms Knife"), as the mod does.
 */
public final class Words {
    private final Map<String, String> words;
    private final Json.J items;

    private static final Set<String> SMALL = new HashSet<>(Arrays.asList(
            "of", "the", "a", "an", "and", "in", "on", "to", "for", "at", "with", "or"));

    public Words(Map<String, String> words, Json.J items) {
        this.words = words != null ? words : new HashMap<String, String>();
        this.items = items != null ? items : Json.J.NONE;
    }

    public static Words empty() { return new Words(null, null); }

    /** T181: the reskinned collectibles' normal keys -> the Christmas ones; null while the Christmas seed is off. */
    private Map<String, String> swapped;
    private Map<String, String> christmasKeys;

    /** T181: while on, those names and pickup lines come out as the Christmas ones, where the words have them. */
    public void christmas(boolean on) {
        if (on && christmasKeys == null) {
            christmasKeys = new HashMap<>();
            for (int id : Christmas.IDS) {
                Json.J e = entry("collectibles", id);
                swap(e.get("name").str(""), Christmas.key(id) + "_NAME");
                swap(e.get("desc").str(""), Christmas.key(id) + "_DESCRIPTION");
            }
        }
        swapped = on ? christmasKeys : null;
    }

    private void swap(String code, String other) {
        if (code.startsWith("#") && words.containsKey(other)) christmasKeys.put(code.substring(1), other);
    }

    /** All the words, for sending to the mod with POST /strings. */
    public Map<String, String> all() { return words; }

    /** The words for a key or name as the game gives it; "" for nothing. */
    public String text(String code) {
        if (code == null || code.isEmpty()) return "";
        if (code.charAt(0) != '#') return code;
        String key = code.substring(1);
        if (swapped != null && swapped.containsKey(key)) key = swapped.get(key);
        String w = words.get(key);
        if (w != null) return w;
        return fromKey(key);
    }

    /** "MOMS_KNIFE_NAME" -> "Moms Knife". Descriptions get nothing. */
    static String fromKey(String key) {
        // a transformation's key has no _NAME: "TRANSFORMATION_FUN_GUY" -> "Fun Guy", as the mod writes it
        boolean form = key.startsWith("TRANSFORMATION_");
        if (!form && !key.endsWith("_NAME")) return "";
        String base = (form ? key.substring(15) : key.substring(0, key.length() - 5)).toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder();
        boolean first = true;
        for (String w : base.split("_")) {
            if (w.isEmpty()) continue;
            if (b.length() > 0) b.append(' ');
            if (form || first || !SMALL.contains(w)) b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            else b.append(w);
            first = false;
        }
        return b.toString();
    }

    public boolean hasKey(String key) { return words.containsKey(key); }

    // ---- item data ----

    private Json.J entry(String kind, int id) { return items.get(kind).get(String.valueOf(id)); }

    /** A collectible's name in the game's words, or "". */
    public String itemName(int id) { return text(entry("collectibles", id).get("name").str()); }

    /** The pickup line ("Tears up") for a collectible or trinket. */
    public String quote(String kind, int id) { return text(entry(kind, id).get("desc").str()); }

    /** The first of the game's own info lines for a collectible, or "". */

    public java.util.List<Json.J> lines(int id) { return entry("collectibles", id).get("lines").items(); }

    /** A trinket's or card's name in the game's words ("trinkets", "cards"), or "". */
    public String name(String kind, int id) { return text(entry(kind, id).get("name").str("")); }

    public String cardQuote(int id) { return text(entry("cards", id).get("desc").str()); }
}
