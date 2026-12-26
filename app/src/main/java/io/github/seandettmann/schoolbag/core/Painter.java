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

    /**
     * T181: while on, the item picture calls answer with a reskinned collectible's Christmas picture (Christmas),
     * where the bundle has it, and the normal one where it doesn't. Nothing by default.
     */
    default void christmas(boolean on) {}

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

    /** The named region's pixel at x, y of its own pixels as 0xAARRGGBB (0 outside it, or when the painter can't tell). */
    default int regionArgb(String region, int x, int y) { return 0; }

    /** A file from the art bundle as it is (a binary one, like the pickup font's .fnt), or null. */
    default byte[] bytes(String path) { return null; }

    void rect(float x, float y, float w, float h, int argb);

    /** Text with its baseline at y. */
    void text(Face face, float size, String s, float x, float baseline, int argb);

    float width(Face face, float size, String s);

    void save();
    void restore();
    /** Mirrors what is drawn until the matching restore, left for right, about the line x = cx (T130: the mirror world's icons). */
    default void flipX(float cx) {}
    void translate(float dx, float dy);
    /** Rotates about cx, cy. */
    void rotate(float degrees, float cx, float cy);
    void clip(float x, float y, float w, float h);
    /**
     * Clips to the union of rectangles, given as x, y, w, h four at a time (T83: the parchment's interior as bands
     * of rows), inside the current clip. A painter that cannot clips to their bounding box.
     */
    default void clipRects(float[] rects) {
        if (rects == null || rects.length < 4) return;
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (int i = 0; i + 3 < rects.length; i += 4) {
            x0 = Math.min(x0, rects[i]); y0 = Math.min(y0, rects[i + 1]);
            x1 = Math.max(x1, rects[i] + rects[i + 2]); y1 = Math.max(y1, rects[i + 1] + rects[i + 3]);
        }
        clip(x0, y0, x1 - x0, y1 - y0);
    }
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

    /**
     * W2: a page's strokes (Ink.Layer: a byte a point, 1 line, 2 its pale edge, 3 shade, 4 the shade's grain), 1240 x 1080 points,
     * each in its colour. A painter keeps a copy of the layer (it changes only when the layer's version does) and blits it. Nothing by default.
     */
    default void ink(Ink.Layer layer, int lineArgb, int edgeArgb, int shadeArgb, int grainArgb) {}

    /** F1: what is drawn until endGroup() is put on the page at this opacity as one piece (a painter that cannot draws it at full strength). */
    default void group(float alpha) {}
    default void endGroup() {}
}
