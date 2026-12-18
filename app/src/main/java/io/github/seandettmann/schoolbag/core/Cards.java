package io.github.seandettmann.schoolbag.core;

/**
 * A pocket card's picture, as the game's HUD shows it: every card by its ID
 * (card-&lt;id&gt;, from ui_cardspills.anm2), soul stones as their pickups, the Cracked Key as its
 * Bag of Crafting icon, and runes as the game's own rune icon (the minimap's), since the game's card
 * sheet has none.
 */
final class Cards {
    private Cards() {}

    /** Hagalaz to Black Rune, and the Rune Shard. */
    static boolean rune(int id) {
        return (id >= 32 && id <= 41) || id == 55;
    }

    /**
     * Draws the card's picture in a box the size of a card front at a zoom (16 x
     * 24 game pixels a zoom: 48 x 72 points at 3x), trimmed of its empty border
     * and centred, at the largest whole zoom up to that one that fits.
     */
    static void draw(Painter p, int id, float x, float y, int zoom) {
        draw(p, id, x, y, zoom, 1f);
    }

    /** The same, faded to `alpha`. */
    static void draw(Painter p, int id, float x, float y, int zoom, float alpha) {
        Layout l = layout(p, id, zoom);
        if (l == null) return;
        p.spritePart(l.region, l.sx, l.sy, l.sw, l.sh, x + l.dx, y + l.dy, l.z, alpha);
    }

    /** Where draw() puts the picture: the region's drawn part, its zoom, and its offset and size inside the box. */
    static final class Layout {
        String region;
        int sx, sy, sw, sh, z;
        float dx, dy, w, h;
    }

    static Layout layout(Painter p, int id, int zoom) {
        String region = "card-" + id;
        int max = zoom;
        float boxW = 16 * zoom, boxH = 24 * zoom, shift = 0;
        if (rune(id)) { region = "i-rune"; max = zoom * 2; }
        else if (id == 78) max = zoom * 2; // Cracked Key: its Bag of Crafting icon (16 x 16), drawn larger
        else if (id >= 81 && id <= 97) { boxW = 22 * zoom; shift = -3 * zoom; } // soul stones: pickups, a little wider than a card
        else if (p.size(region) == null) region = "cardfront-Outline";
        int[] b = p.regionBounds(region);
        if (b == null) return null;
        int z = max;
        while (z > 1 && (b[2] * z > boxW || b[3] * z > boxH)) z--;
        Layout l = new Layout();
        l.region = region; l.sx = b[0]; l.sy = b[1]; l.sw = b[2]; l.sh = b[3]; l.z = z;
        l.w = b[2] * z; l.h = b[3] * z;
        l.dx = shift + (float) Math.floor((boxW - l.w) / 2);
        l.dy = (float) Math.floor((boxH - l.h) / 2);
        return l;
    }
}
