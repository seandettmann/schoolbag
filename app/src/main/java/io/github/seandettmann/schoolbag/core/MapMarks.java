package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The marks on the Map tab's rooms: what the mod's map.rooms[].left says is
 * still lying in a room (docs/leftovers.md). Pedestal items are drawn as their
 * own pictures, everything else as one small icon per kind (no counts).
 *
 * A room that shows a type icon never gets a grid: its icon is drawn as ever, full size and
 * centred, and one small badge (badge()) in its last corner says something is left. Any other room
 * places its marks by place(): one mark centred between the room's black outlines (in an L, midway between its
 * corners); 2 or 3 in a grid centred the same way, as big as a whole-number zoom allows with a game
 * pixel between marks (3 in a 1x1 room: two over one at the slot size); an L's marks corner cell first,
 * then its legs; otherwise the box is split into 2x2 slots (top-left, top-right, bottom-left, bottom-right;
 * an L-shaped room has no slot in the cell it lacks), the marks fill them in order, and when they don't
 * all fit the last slot shows a "+".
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

        /** Draws the mark with its visible pixels' top-left at x, y; in the mirror world flipped left for right in that same place. */
        void draw(Painter p, float x, float y, float z, boolean mirrored) {
            if (mirrored) {
                p.save();
                p.flipX(x + b[2] * z / 2);
                draw(p, x, y, z);
                p.restore();
            } else draw(p, x, y, z);
        }

        void draw(Painter p, float x, float y, float z) {
            if (glyph != null) {
                for (int r = 0; r < glyph.length; r++) {
                    String row = glyph[r];
                    for (int c = 0; c < row.length(); ) {
                        if (row.charAt(c) != '#') { c++; continue; }
                        int e = c;
                        while (e < row.length() && row.charAt(e) == '#') e++;
                        p.rect(x + c * z, y + r * z, (e - c) * z, z, Style.INK_1);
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

    /** A room's type icon (a bundle region, visible pixels b) at iconRect's place: the game mirrors its icons in the mirror world. */
    static void icon(Painter p, String region, int[] b, float[] ir, boolean mirrored) {
        new Mark(region, -1, null, b).draw(p, ir[0], ir[1], ir[4], mirrored);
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
            int n = left.get(KINDS[k]).integer();
            if (n <= 0) continue;
            if (k == 0) {
                // `beggars` is the part of `machines` that are beggars: the game's beggar face for those,
                // the slot machine for the rest. A bundle without the face keeps the slot machine for both.
                int beggars = left.get("beggars").integer();
                int[] bb = beggars > 0 ? p.regionBounds("i-beggar") : null;
                if (bb != null) {
                    if (n > beggars) out.add(kind(p, k));
                    out.add(new Mark("i-beggar", -1, null, bb));
                    continue;
                }
            }
            out.add(kind(p, k));
        }
        return out;
    }

    /** The mark of kind k: its first region the bundle has, else the plain glyph. */
    private static Mark kind(Painter p, int k) {
        for (String r : REGIONS[k]) {
            int[] rb = p.regionBounds(r);
            if (rb != null) return new Mark(r, -1, null, rb);
        }
        return new Mark(null, -1, GLYPHS[k], new int[]{0, 0, GLYPHS[k][0].length(), GLYPHS[k].length});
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
     * The slots lie inside the room's interior, away from its black outline: measured on
     * the game's room pictures (m-v1 and the rest; MapMarksCheck checks them pixel by pixel).
     * INTERIOR holds the box between the black outlines of each plain shape (and of a 2x2 room, shape 8), in
     * game pixels from the room's top-left, split in halves each way: {x from, x to, y from, y to}, the ends
     * exclusive. Everything between the outline pixels counts, the grey shade band along the left and top
     * edge as much as the bright fill (a 1x1 room: columns 1 to 7, rows 1 to 6), so the box's centre is the
     * middle of the room as the player sees it between its outlines, and every mark is centred on it. A 2x2
     * room's slots and the L shapes' (8 to 12) are one to each cell, 7 x 6 game pixels (a 1x1 room's
     * interior), since the outline cuts into every cell's corner.
     */
    static final int[][] INTERIOR = {null, {1, 8, 1, 7}, {1, 8, 2, 6}, {2, 7, 1, 7}, {1, 8, 1, 14}, {2, 7, 1, 14},
            {1, 16, 1, 7}, {1, 16, 2, 6}, {1, 16, 1, 14}};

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
                    x0 = 8 * cx + 1; x1 = 8 * cx + 8; y0 = 7 * cy + 1; y1 = 7 * cy + 7;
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
        if (ib != null) {
            // a type icon is never shrunk or moved by what is left: it is drawn as with nothing left,
            // and one small badge in the room's last corner says there is something
            float[] ir = iconRect(ib, rx, ry, ms, shape);
            icon(p, icon, ib, ir, mirrored);
            float[] bd = badge(rx, ry, ms, shape, mirrored, ir);
            p.rect(bd[0], bd[1], bd[2], bd[3], Style.MAP_BADGE); // red: white vanishes on the light fills, and a dark one runs into the outline beside it
            return true;
        }
        for (Put u : place(boundsOf(marks), rx, ry, ms, shape, mirrored)) {
            if (u.mark < 0) plus(p, u.slot, ms);
            else marks.get(u.mark).draw(p, u.x, u.y, u.z, mirrored);
        }
        return true;
    }

    /** One thing the room's marks draw: mark number `mark` (or, at -1, the "+" in `slot`) at x, y, zoom z; cx, cy is where its centre is meant to be. */
    static final class Put {
        final int mark;
        final float x, y, z, cx, cy;
        final float[] slot; // {x, y, w, h}: the slot or box it is placed in

        Put(int mark, float x, float y, float z, float cx, float cy, float[] slot) {
            this.mark = mark; this.x = x; this.y = y; this.z = z; this.cx = cx; this.cy = cy; this.slot = slot;
        }
    }

    static int[][] boundsOf(List<Mark> marks) {
        int[][] out = new int[marks.size()][];
        for (int i = 0; i < out.length; i++) out[i] = marks.get(i).b;
        return out;
    }

    /**
     * Where a room with no type icon puts its marks (their visible pixels b = {x, y, w, h}, in the room's
     * order); rx, ry is the room's top-left on the page. Sean's picks (T43), by the shape the room is drawn in:
     *  - one mark: centred between the room's outlines at the size a type icon has (62% of a cell; in a 2x2 room
     *    62% of that space); in an L midway between its outer and its inner corner;
     *  - 2 or 3 marks in a 1x2, 2x1 or 2x2 room, or 2 in a 1x1 room: the grid with the biggest whole-number
     *    zoom that leaves one game pixel between marks, centred the same way;
     *  - 3 in a 1x1 room: two over one, the third centred under them, at the slot size;
     *  - 2 or more in an L: the corner cell first, then the legs in reading order, each in its cell's slot;
     *  - anything else: the slots in reading order, a "+" in the last when they don't all fit.
     */
    static List<Put> place(int[][] b, float rx, float ry, int ms, int shape, boolean mirrored) {
        List<Put> out = new ArrayList<>();
        int n = b.length, drawn = mirrored ? mirrorShape(shape) : shape;
        boolean l = shape >= 9, wide = shape >= 4 && shape <= 8;
        if (n == 1) {
            int[] lit = l ? null : INTERIOR[shape];
            float z = shape == 8 ? fitZoom((lit[1] - lit[0]) * ms, (lit[3] - lit[2]) * ms, b[0][2], b[0][3], 0.62f)
                    : fitZoom(9 * ms, 8 * ms, b[0][2], b[0][3], 0.62f);
            // the narrow rooms (2, 3, 5, 7) have a lit box under 5 pixels across one way: never over their outline
            if (!l && shape != 8) {
                float cap = Math.min((lit[1] - lit[0]) * ms / (float) b[0][2], (lit[3] - lit[2]) * ms / (float) b[0][3]);
                if (z > cap) z = cap >= 1 ? (float) Math.floor(cap) : cap;
            }
            float[] c = l ? elbowMid(drawn) : new float[]{(lit[0] + lit[1]) / 2f, (lit[2] + lit[3]) / 2f};
            out.add(centred(0, b[0], rx + c[0] * ms, ry + c[1] * ms, z, null));
        } else if (!l && n <= 3 && (wide || n == 2)) {
            int[] lit = INTERIOR[shape];
            // three in a 2x2 room are always two over one, whatever the marks' sizes; elsewhere the biggest zoom picks the columns
            grid(out, b, new float[]{rx + lit[0] * ms, ry + lit[2] * ms, (lit[1] - lit[0]) * ms, (lit[3] - lit[2]) * ms}, ms, n == 3 && shape == 8 ? 2 : 0);
        } else {
            float[][] slots = slots(rx, ry, ms, shape, mirrored);
            if (l) slots = cornerFirst(slots, drawn);
            int[] put = fill(slots.length, false, n);
            for (int i = 0; i < slots.length; i++) {
                float[] s = slots[i];
                if (shape <= 3 && n == 3 && i == 2) { // two over one: the third in the middle of the lit box, below
                    int[] lit = INTERIOR[shape];
                    s = new float[]{rx + (lit[0] + lit[1]) / 2f * ms - s[2] / 2, s[1], s[2], s[3]};
                }
                if (put[i] == PLUS) out.add(new Put(-1, 0, 0, 0, s[0] + s[2] / 2, s[1] + s[3] / 2, s));
                else if (put[i] >= 0) {
                    int[] m = b[put[i]];
                    float z = fitZoom(s[2], s[3], m[2], m[3], 0.8f);
                    out.add(new Put(put[i], s[0] + (float) Math.floor((s[2] - m[2] * z) / 2), s[1] + (float) Math.floor((s[3] - m[3] * z) / 2), z,
                            s[0] + s[2] / 2, s[1] + s[3] / 2, s));
                }
            }
        }
        return out;
    }

    // mark i (visible pixels m) with its centre at cx, cy, whole pixels
    private static Put centred(int i, int[] m, float cx, float cy, float z, float[] slot) {
        return new Put(i, (float) Math.floor(cx - m[2] * z / 2), (float) Math.floor(cy - m[3] * z / 2), z, cx, cy, slot);
    }

    /**
     * The point of an L room (drawn as `drawn`, 9 to 12) midway between the corners of the space between its
     * outlines (the far corner of the room and the inner corner by its notch), in game pixels from the
     * room's top-left: 12.5, 11 for the L with its notch top-left.
     */
    static float[] elbowMid(int drawn) {
        boolean left = drawn == 9 || drawn == 11, top = drawn == 9 || drawn == 10; // the notch's side
        // x: the room's interior runs 1 to 16, the notch's edge is 9 (notch on the left) or 8; y: 1 to 14, the notch's edge 8 (top) or 7
        return new float[]{left ? (16 + 9) / 2f : (1 + 8) / 2f, top ? (14 + 8) / 2f : (1 + 7) / 2f};
    }

    /** An L's slots (in reading order, as slots() gives them) with the corner cell, the one that has both legs beside it, first. */
    static float[][] cornerFirst(float[][] slots, int drawn) {
        // the cell opposite the missing one: 9 lacks top-left, 10 top-right, 11 bottom-left, 12 bottom-right
        int ex = drawn == 9 || drawn == 11 ? 1 : 0, ey = drawn == 9 || drawn == 10 ? 1 : 0, at = 0, i = 0;
        for (int[] c : cellsInReadingOrder(drawn)) { if (c[0] == ex && c[1] == ey) at = i; i++; }
        float[][] out = new float[slots.length][];
        out[0] = slots[at];
        for (int k = 0, j = 1; k < slots.length; k++) if (k != at) out[j++] = slots[k];
        return out;
    }

    private static List<int[]> cellsInReadingOrder(int drawn) {
        List<int[]> cells = new ArrayList<>();
        for (int qy = 0; qy < 2; qy++)
            for (int qx = 0; qx < 2; qx++)
                for (int[] c : TabMap.CELLS[drawn]) if (c[0] == qx && c[1] == qy) cells.add(c);
        return cells;
    }

    /**
     * Marks in a grid centred in `box` ({x, y, w, h}): the number of columns and the whole-number zoom (or,
     * if none fits, the fraction) that make the marks biggest with one game pixel (ms) between them; a short
     * last row is centred. `forcedCols` (when above 0) fixes the number of columns. Every cell is as big as the biggest mark, and each mark is centred in its cell.
     */
    static void grid(List<Put> out, int[][] b, float[] box, int ms, int forcedCols) {
        int n = b.length, mw = 1, mh = 1;
        for (int[] m : b) { mw = Math.max(mw, m[2]); mh = Math.max(mh, m[3]); }
        int cols = 1;
        float z = 0, best = 0;
        for (int c = forcedCols > 0 ? forcedCols : 1; c <= (forcedCols > 0 ? forcedCols : n); c++) {
            int r = (n + c - 1) / c;
            float f = Math.min((box[2] - (c - 1) * ms) / (c * mw), (box[3] - (r - 1) * ms) / (r * mh));
            float zz = f >= 1 ? (float) Math.floor(f) : f;
            int cells = c * r, have = cols * ((n + cols - 1) / cols);
            // the biggest zoom; of equal ones the grid with fewer cells, then the one with more room to spare
            boolean better = c == (forcedCols > 0 ? forcedCols : 1) || zz > z + 1e-6f || (Math.abs(zz - z) <= 1e-6f && (cells < have || (cells == have && f > best)));
            if (better) { z = zz; best = f; cols = c; }
        }
        int rows = (n + cols - 1) / cols;
        z = Math.max(z, 0.1f);
        float cw = mw * z, ch = mh * z, gw = cols * cw + (cols - 1) * ms, gh = rows * ch + (rows - 1) * ms;
        float x0 = box[0] + (box[2] - gw) / 2, y0 = box[1] + (box[3] - gh) / 2;
        for (int i = 0; i < n; i++) {
            int rr = i / cols, cc = i % cols, inRow = Math.min(cols, n - rr * cols);
            float cx = x0 + (cols - inRow) * (cw + ms) / 2 + cc * (cw + ms) + cw / 2, cy = y0 + rr * (ch + ms) + ch / 2;
            out.add(centred(i, b[i], cx, cy, z, box));
        }
    }

    /**
     * Where a room's type icon (visible pixels b) is drawn: {x, y, w, h, zoom}, as big as fits well
     * inside one cell, centred in the whole room. TabMap draws every icon through this, with
     * leftovers or without.
     */
    static float[] iconRect(int[] b, float rx, float ry, int ms, int shape) {
        int iz = Math.max(1, (int) Math.floor(Math.min(9 * ms, 8 * ms) * 0.62f / Math.max(b[2], b[3])));
        float bw = (cellsW(shape) * 8 + 1) * ms, bh = (cellsH(shape) * 7 + 1) * ms;
        return new float[]{rx + (float) Math.floor((bw - b[2] * iz) / 2), ry + (float) Math.floor((bh - b[3] * iz) / 2),
                b[2] * iz, b[3] * iz, iz};
    }

    /**
     * The "something is left" badge of a room whose type icon (at `icon`, from iconRect) shows: a
     * plain square {x, y, w, h} in the bottom-right of the room's last slot (so in the lit interior,
     * and for an L shape in its last existing cell). Up to 2 game pixels wide, never over a third of
     * a cell; it shrinks to 1 game pixel to keep clear of the icon (a 1x1 room then also tries the lit pixel
     * one right and one up), and stays at that size if it still touches it.
     */
    static float[] badge(float rx, float ry, int ms, int shape, boolean mirrored, float[] icon) {
        float[][] s = slots(rx, ry, ms, shape, mirrored);
        float[] last = s[s.length - 1].clone();
        last[2] -= ms; // the badge keeps a pixel in from the slot's right end: the room picture's last lit column there is cut at its corner
        float r = last[0] + last[2], b = last[1] + last[3];
        float[] out = null;
        for (int d = 2 * ms; d >= ms; d -= ms) {
            if (d > ms && d > Math.min(last[2], last[3])) continue; // wider than the slot
            out = new float[]{r - d, b - d, d, d};
            boolean hit = out[0] < icon[0] + icon[2] && out[0] + d > icon[0] && out[1] < icon[1] + icon[3] && out[1] + d > icon[1];
            if (!hit) return out;
        }
        if (shape == 1) {
            // a small plain room's last lit pixel is one further right and one higher (its corner is cut): room for a pixel the icon can't reach
            float[] alt = {r, b - 2 * ms, ms, ms};
            boolean hit = alt[0] < icon[0] + icon[2] && alt[0] + ms > icon[0] && alt[1] < icon[1] + icon[3] && alt[1] + ms > icon[1];
            if (!hit) return alt;
        }
        return out;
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
        p.rect(x0, y0 + off - e, w, t + 2 * e, Style.BLACK);
        p.rect(x0 + off - e, y0, t + 2 * e, w, Style.BLACK);
        p.rect(x0 + e, y0 + off, arm, t, Style.HUD_TEXT);
        p.rect(x0 + off, y0 + e, t, arm, Style.HUD_TEXT);
    }

}
