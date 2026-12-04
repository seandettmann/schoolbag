package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The marks on the Map tab's rooms: what the mod's map.rooms[].left says is
 * still lying in a room (docs/leftovers.md). Pedestal items are drawn as their
 * own pictures, everything else as one small icon per kind (no counts).
 *
 * A room's box is split into 2x2 slots (top-left, top-right, bottom-left,
 * bottom-right; an L-shaped room has no slot in the cell it lacks). The room's
 * type icon takes the first slot, the marks fill the rest, and when they don't
 * all fit the last slot shows a "+". A small room with a single mark and no type
 * icon draws it centred, at the size a type icon has always had.
 *
 * The layout is plain arithmetic on purpose (slots, fill, fitZoom): MapMarksCheck
 * checks it off the device without the art bundle.
 */
final class MapMarks {
    private MapMarks() {}

    /** The counted kinds, in the order their marks follow the items. */
    static final String[] KINDS = {"machines", "chests", "trinkets", "cards", "pills", "hearts", "batteries", "keys", "bombs", "coins"};

    /**
     * The art bundle's regions to try for each kind (first one it has), from the
     * game's minimap icons. The names are the spec's; they weren't checked against
     * regions.json when this was written (the bundle is private). A kind with none of
     * them in the bundle gets a plain mark drawn in code (GLYPHS). Checked against the art
     * bundle's regions.json (Dec 4): every name here is in it; machines are the minimap's
     * slot machine, i-slot.
     */
    static final String[][] REGIONS = {
            {"i-slot"}, {"i-chest"}, {"i-trinket"}, {"i-card", "i-rune"}, {"i-pill"},
            {"i-heart"}, {"i-battery"}, {"i-key"}, {"i-bomb"}, {"i-coin"}};

    /** Plain marks drawn in code in the ink colour ('#' is a pixel), for kinds the bundle has no icon for. */
    static final String[][] GLYPHS = {
            {"######", "#....#", "#.##.#", "#....#", "#....#", "#.##.#", "######"},           // machine: a coin slot and a tray
            {".#####.", "#######", "#.....#", "#######", "#..#..#", "#######"},               // chest
            {"..#..", ".###.", "#####", ".###.", "..#.."},                                      // trinket
            {"#####", "#...#", "#.#.#", "#...#", "#.#.#", "#...#", "#####"},                  // card
            {".##.##.", "###.###", "###.###", ".##.##."},                                      // pill
            {".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."},               // heart
            {".##.", "####", "####", "####", "####", "####"},                                 // battery
            {"###....", "#.#####", "###.#.#"},                                                // key
            {"....##", "...#..", ".####.", "######", "######", "######", ".####."},          // bomb
            {".###.", "#####", "#####", "#####", ".###."}};                                   // coin

    /** What fill() puts in a slot besides a mark's index (0 or more). */
    static final int EMPTY = -1, ICON = -2, PLUS = -3;

    /** What a mark is drawn from: a bundle region, an item's picture, or a plain glyph. */
    static final class Mark {
        final String region;   // a region of the bundle, or null
        final int item;        // a collectible's ID when it's a picture, else -1
        final String[] glyph;  // rows of a plain mark, or null
        final int[] b;         // the visible pixels: {x, y, w, h}

        private Mark(String region, int item, String[] glyph, int[] b) {
            this.region = region; this.item = item; this.glyph = glyph; this.b = b;
        }

        void draw(Painter p, float x, float y, float z) {
            if (glyph != null) {
                for (int r = 0; r < glyph.length; r++) {
                    String row = glyph[r];
                    for (int c = 0; c < row.length(); ) {
                        if (row.charAt(c) != '#') { c++; continue; }
                        int e = c;
                        while (e < row.length() && row.charAt(e) == '#') e++;
                        p.rect(x + c * z, y + r * z, (e - c) * z, z, Hud.INK);
                        c = e;
                    }
                }
            } else if (region != null) {
                p.spritePart(region, b[0], b[1], b[2], b[3], x, y, z, 1f);
            } else {
                p.picture("items", item, x, y, z, 1f, true);
            }
        }
    }

    /** The marks of a room's `left`, in drawing order: its items, then one for each kind there is. */
    static List<Mark> marks(Painter p, Json.J left) {
        List<Mark> out = new ArrayList<>();
        for (Json.J it : left.get("items").items()) {
            int id = it.get("id").integer(-1);
            int[] pb = it.get("blind").bool() || id < 0 ? null : p.pictureBounds("items", id);
            if (pb != null) {
                out.add(new Mark(null, id, null, pb));
            } else { // blind (or a picture the bundle lacks): the game's question mark
                int[] qb = p.regionBounds("c_question");
                if (qb != null) out.add(new Mark("c_question", -1, null, qb));
            }
        }
        for (int k = 0; k < KINDS.length; k++) {
            if (left.get(KINDS[k]).integer() <= 0) continue;
            Mark m = null;
            for (String r : REGIONS[k]) {
                int[] rb = m == null ? p.regionBounds(r) : null;
                if (rb != null) m = new Mark(r, -1, null, rb);
            }
            if (m == null) m = new Mark(null, -1, GLYPHS[k], new int[]{0, 0, GLYPHS[k][0].length(), GLYPHS[k].length});
            out.add(m);
        }
        return out;
    }

    /** A room's width and height in cells (RoomShape 1 to 12). */
    static int cellsW(int shape) { return shape >= 6 ? 2 : 1; }
    static int cellsH(int shape) { return (shape == 4 || shape == 5 || shape >= 8) ? 2 : 1; }

    /** The shape the app draws when the map is mirrored: the L shapes turn over. */
    static int mirrorShape(int shape) {
        switch (shape) {
            case 9: return 10;
            case 10: return 9;
            case 11: return 12;
            case 12: return 11;
            default: return shape;
        }
    }

    /**
     * The slots {x, y, w, h} of a room whose box has its top-left at rx, ry (a cell is 9 x 8 ms
     * points), in drawing order: top-left, top-right, bottom-left, bottom-right, as seen on
     * the page. `shape` is the room's RoomShape as the mod sends it; when the map is
     * mirrored the L shapes are turned over first, as the app draws them. An L shape has
     * no slot where its missing cell is.
     *
     * The slots lie inside the room's lit interior, away from its black outline: measured on
     * the game's room pictures (m-v1 and the rest; MapMarksCheck checks them pixel by pixel).
     * INTERIOR holds the lit box of each plain shape, in game pixels from the room's top-left,
     * split in halves each way. A 2x2 room and the L shapes (8 to 12) have a lit box of 5 x 5
     * to each cell instead, since their outline cuts into every cell's corner.
     */
    static final int[][] INTERIOR = {null, {2, 7, 2, 7}, {2, 7, 2, 6}, {3, 6, 2, 7}, {2, 7, 2, 14}, {3, 6, 2, 14},
            {2, 15, 2, 7}, {2, 15, 2, 6}};

    static float[][] slots(float rx, float ry, int ms, int shape, boolean mirrored) {
        int sw = cellsW(shape), sh = cellsH(shape);
        int[][] cells = TabMap.CELLS[mirrored ? mirrorShape(shape) : shape];
        List<float[]> out = new ArrayList<>();
        for (int qy = 0; qy < 2; qy++) {
            for (int qx = 0; qx < 2; qx++) {
                int cx = qx * sw / 2, cy = qy * sh / 2; // the cell this quarter of the box lies in
                boolean there = false;
                for (int[] c : cells) if (c[0] == cx && c[1] == cy) there = true;
                if (!there) continue;
                float x0, x1, y0, y1;
                if (shape >= 8) {
                    x0 = 8 * cx + 2; x1 = 8 * cx + 7; y0 = 7 * cy + 2; y1 = 7 * cy + 7;
                } else {
                    int[] b = INTERIOR[shape];
                    float mx = (b[0] + b[1]) / 2f, my = (b[2] + b[3]) / 2f;
                    x0 = qx == 0 ? b[0] : mx; x1 = qx == 0 ? mx : b[1];
                    y0 = qy == 0 ? b[2] : my; y1 = qy == 0 ? my : b[3];
                }
                out.add(new float[]{rx + x0 * ms, ry + y0 * ms, (x1 - x0) * ms, (y1 - y0) * ms});
            }
        }
        return out.toArray(new float[0][]);
    }

    /**
     * What goes in each of `slots` slots: ICON (the room's type icon, when it has one) first, then
     * marks 0, 1, ... in order, then EMPTY. If they don't all fit, the last slot is PLUS in
     * place of whatever would have gone there.
     */
    static int[] fill(int slots, boolean icon, int marks) {
        int[] out = new int[slots];
        int need = (icon ? 1 : 0) + marks, shown = need <= slots ? need : slots - 1;
        for (int i = 0; i < slots; i++) {
            if (i < shown) out[i] = icon ? (i == 0 ? ICON : i - 1) : i;
            else out[i] = need > slots && i == slots - 1 ? PLUS : EMPTY;
        }
        return out;
    }

    /**
     * The zoom that fits w x h pixels inside `frac` of a box: a whole number when it's 1 or more,
     * otherwise the fraction (a picture bigger than its slot is drawn smaller than 1x).
     */
    static float fitZoom(float boxW, float boxH, int w, int h, float frac) {
        float f = frac * Math.min(boxW, boxH) / Math.max(1, Math.max(w, h));
        return f >= 1 ? (float) Math.floor(f) : f;
    }

    /**
     * Draws a room's marks and, with them, its type icon (a region name, or null when the room
     * shows none). Returns false, having drawn nothing, when the room has no marks, so the
     * caller draws the room as it always did. rx, ry is the room's top-left on the page, ms the
     * map's zoom and `shape` the room's RoomShape as sent.
     */
    static boolean draw(Painter p, Json.J left, String icon, float rx, float ry, int ms, int shape, boolean mirrored) {
        List<Mark> marks = marks(p, left);
        if (marks.isEmpty()) return false;
        int[] ib = icon == null ? null : p.regionBounds(icon);
        int sw = cellsW(shape), sh = cellsH(shape);
        float bw = sw * 9 * ms, bh = sh * 8 * ms;
        if (sw == 1 && sh == 1 && ib == null && marks.size() == 1) {
            // one mark in a small room with no icon: centred, at the size a type icon is drawn
            Mark m = marks.get(0);
            float z = fitZoom(9 * ms, 8 * ms, m.b[2], m.b[3], 0.62f);
            // centred in the lit interior (x 2 to 7, y 2 to 7), so it never touches the outline
            m.draw(p, rx + (float) Math.floor((9 * ms - m.b[2] * z) / 2), ry + (float) Math.floor((9 * ms - m.b[3] * z) / 2), z);
            return true;
        }
        float[][] slots = slots(rx, ry, ms, shape, mirrored);
        int[] put = fill(slots.length, ib != null, marks.size());
        for (int i = 0; i < slots.length; i++) {
            float[] s = slots[i];
            if (put[i] == PLUS) {
                plus(p, s, ms);
            } else if (put[i] == ICON) {
                inSlot(p, s, ib, icon, null);
            } else if (put[i] >= 0) {
                Mark m = marks.get(put[i]);
                inSlot(p, s, m.b, null, m);
            }
        }
        return true;
    }

    // a picture's visible pixels (b), as big as fits well inside the slot, centred in it
    private static void inSlot(Painter p, float[] s, int[] b, String region, Mark m) {
        float z = fitZoom(s[2], s[3], b[2], b[3], 0.8f);
        float x = s[0] + (float) Math.floor((s[2] - b[2] * z) / 2), y = s[1] + (float) Math.floor((s[3] - b[3] * z) / 2);
        if (m != null) m.draw(p, x, y, z);
        else p.spritePart(region, b[0], b[1], b[2], b[3], x, y, z, 1f);
    }

    // two bars, about half the slot, centred in it: light with a dark edge, so they read on the
    // dark, grey and light rooms alike
    private static void plus(Painter p, float[] s, int ms) {
        float t = Math.max(2, Math.round(ms / 2f)), e = Math.max(1, (float) Math.floor(ms / 4f));
        float arm = Math.max(t, (float) Math.floor(Math.min(s[2], s[3]) / 2)), w = arm + 2 * e;
        // the whole sign (its dark edge too) inside the slot
        float x0 = Math.max(s[0], Math.min((float) Math.floor(s[0] + s[2] / 2f - w / 2), s[0] + s[2] - w));
        float y0 = Math.max(s[1], Math.min((float) Math.floor(s[1] + s[3] / 2f - w / 2), s[1] + s[3] - w));
        float off = e + (float) Math.floor((arm - t) / 2);
        p.rect(x0, y0 + off - e, w, t + 2 * e, EDGE);
        p.rect(x0 + off - e, y0, t + 2 * e, w, EDGE);
        p.rect(x0 + e, y0 + off, arm, t, Hud.HUDTEXT);
        p.rect(x0 + off, y0 + e, t, arm, Hud.HUDTEXT);
    }

    static final int EDGE = 0xFF050504;
}
