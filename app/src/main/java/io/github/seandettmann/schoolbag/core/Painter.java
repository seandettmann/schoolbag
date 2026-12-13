package io.github.seandettmann.schoolbag.core;

/**
 * What the HUD needs to draw, in the 1240 x 1080 points of the Thor's bottom
 * screen. The app draws onto Android's Canvas; the tests draw the same calls
 * into an image off the device.
 *
 * Sprites are the game's pixel art: drawn at whole-number zooms with no
 * smoothing. Regions are the names in the art bundle's regions.json.
 */
public interface Painter {
    /** A named region, top-left at x, y, at a zoom. */
    void sprite(String region, float x, float y, float zoom, float alpha);

    /** Part of a named region (in the region's own pixels), at a zoom. */
    void spritePart(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha);

    /**
     * Part of a named region with a colour added to every drawn pixel (rgb of addRgb, clamped), keeping
     * its shading: the second, golden fill of The Battery's charge bar. Plain spritePart by default.
     */
    default void spritePartAdd(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha, int addRgb) {
        spritePart(region, sx, sy, sw, sh, x, y, zoom, alpha);
    }

    /**
     * Part of a named region with every drawn pixel multiplied by rgb (a white glyph becomes that colour, its
     * soft edges keep their see-through): the Time line's bitmap font (T76). Plain spritePart by default.
     */
    default void spritePartTint(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha, int rgb) {
        spritePart(region, sx, sy, sw, sh, x, y, zoom, alpha);
    }

    /**
     * A named region of three grey tones recoloured (Tint.map): its black in `outline`, its lighter
     * tone in `fill`, its darker tone in `shade`. The map's rooms. Plain sprite by default.
     */
    default void spriteTinted(String region, float x, float y, float zoom, float alpha, int outline, int fill, int shade) {
        sprite(region, x, y, zoom, alpha);
    }

    /** A region repeated over a box, at a zoom (the floor behind everything). */
    void tile(String region, float x, float y, float w, float h, float zoom);

    /** Width and height of a region in its own pixels, or null if the bundle doesn't have it. */
    int[] size(String region);

    /** The drawn (not see-through) part of a region: {x, y, w, h} in its own pixels, or null. */
    int[] regionBounds(String region);

    /**
     * An item picture from the bundle ("items" or "trinkets", by ID): its whole
     * 32 x 32 frame, or (trim) just its drawn pixels, top-left at x, y, at a
     * zoom. False if there's none.
     */
    boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim);

    /** The drawn part of an item picture: {x, y, w, h} in its own pixels, or null. */
    int[] pictureBounds(String kind, int id);

    /** Whether the item picture has a drawn (not see-through) pixel at x, y of its 32 x 32 frame. True by default. */
    default boolean pictureOpaque(String kind, int id, int x, int y) { return true; }

    /**
     * An item picture's drawn pixels in one solid colour, placed as picture() would place
     * it: for the game's white outline round a fully charged active. Does nothing by default.
     */
    default void silhouette(String kind, int id, float x, float y, float zoom, int argb, boolean trim) {}

    /** A text file from the art bundle ("data/welcome.json"), or null if the bundle doesn't have it. */
    String data(String path);

    /** Whether the named region has a drawn (not see-through) pixel at x, y of its own pixels. True by default. */
    default boolean regionOpaque(String region, int x, int y) { return true; }

    /** A file from the art bundle as it is (a binary one, like the pickup font's .fnt), or null. */
    default byte[] bytes(String path) { return null; }

    void rect(float x, float y, float w, float h, int argb);

    /** Text with its baseline at y. */
    void text(Face face, float size, String s, float x, float baseline, int argb);

    float width(Face face, float size, String s);

    void save();
    void restore();
    void translate(float dx, float dy);
    /** Rotates about cx, cy. */
    void rotate(float degrees, float cx, float cy);
    void clip(float x, float y, float w, float h);
    /** Darkens everything drawn until the matching restore (CSS brightness()). */
    void brightness(float factor);

    /**
     * Pencil sketches stay on their paper: layer() starts a group, what is drawn in it is kept only where
     * the paper is, which is drawn between mask(true) and mask(false) (its pixels are not shown, only their
     * opacity is used), and endLayer() puts the result on the page. A painter that cannot do this draws the
     * sketches unclipped.
     */
    default void layer() {}
    default void mask(boolean on) {}
    default void endLayer() {}

    /** F1: what is drawn until endGroup() is put on the page at this opacity as one piece (a painter that cannot draws it at full strength). */
    default void group(float alpha) {}
    default void endGroup() {}
}
