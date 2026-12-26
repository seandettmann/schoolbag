package io.github.seandettmann.schoolbag.core;

/**
 * T181: the game's Christmas seed (H0H0 H0H0) gives six collectibles another picture, name and pickup line
 * (the same items: their info lines don't change). The mod flags it as run.christmas; Painter and Words then
 * answer for these IDs with the Christmas ones, so every place that draws a collectible follows. Never trinkets.
 */
public final class Christmas {
    private Christmas() {}

    /** The bundle keeps a Christmas picture as items/&lt;ART + id&gt; (tools/artbundle/build_bundle.py). */
    public static final int ART = 900000;

    public static final int[] IDS = {150, 362, 436, 530, 544, 658};
    private static final String[] KEYS = {"CHRISTMAS_LOVE", "STOCKING", "EGGNOG", "NAUGHTY_LIST", "CANDY_CANE", "NORTH_POLE"};

    /** The game's string key for a reskinned collectible, without _NAME or _DESCRIPTION; null for any other. */
    public static String key(int id) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i] == id) return KEYS[i];
        return null;
    }

    /** The bundle ID of an item picture's Christmas version, or the ID itself where there is none to use. */
    public static int picture(boolean on, String kind, int id) {
        return on && "items".equals(kind) && key(id) != null ? ART + id : id;
    }
}
