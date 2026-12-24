package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The marks on the Map tab's rooms: what the mod's map.rooms[].left says is
 * still lying in a room (docs/leftovers.md). Pedestal items are drawn as their
 * own pictures, everything else as one small icon per group (no counts): the game's own minimap icon of the
 * group's best thing (`left.icons`, mod 0.7.16; an older mod sends counts only and gets one icon a kind).
 *
 * A room that shows a type icon never gets marks: its icon is drawn as ever, full size and
 * centred, and one small badge (badge()) in its last corner says something is left. Any other room
 * places its marks by place(), with air between them and the room's black outline: one mark centred
 * inside the room (in an L, in its corner cell); two, or three in a tall, wide or big room, in a grid
 * with every icon at one zoom; three or four otherwise in the quarters of the room; an L's marks corner
 * cell first, then its legs. What doesn't fit (past four, or past three in an L) isn't drawn.
 *
 * The layout is plain arithmetic on purpose (inside, place, fitZoom): MapMarksCheck
 * checks it off the device without the art bundle.
 */
final class MapMarks {
    private MapMarks() {}

    /**
     * The mark groups, in the order their marks are drawn: the game's own (the items come after the first,
     * hearts). Each is the key in `left.icons`; its icons are the bundle's ic-<anim>-<frame>.
     */
    static final String[] GROUPS = {"hearts", "trinkets", "chests", "runes", "cards", "pills", "keys", "bombs", "poops",
            "coins", "batteries", "beggars", "slots", "ladder", "portal"};
    static final String[] ANIMS = {"heart", "trinket", "chest", "rune", "card", "pill", "key", "bomb", "poop",
            "coin", "battery", "beggar", "slot", "ladder", "portal"};
    /** Without `left.icons` (mod 0.7.15 and older): the count each group goes by (null: none), and the frame drawn for it. */
    static final String[] COUNTS = {"hearts", "trinkets", "chests", null, "cards", "pills", "keys", "bombs", null,
            "coins", "batteries", "beggars", "machines", null, null};
    static final int[] FRAMES = {1, 0, 4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2, 0, 0};

    /** Plain marks drawn in code in the ink colour ('#' is a pixel), for a bundle without the icons. */
    private static final String[] HEART = {".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."},
            TRINKET = {"..#..", ".###.", "#####", ".###.", "..#.."},
            CHEST = {".#####.", "#######", "#.....#", "#######", "#..#..#", "#######"},
            CARD = {"#####", "#...#", "#.#.#", "#...#", "#.#.#", "#...#", "#####"},
            PILL = {".##.##.", "###.###", "###.###", ".##.##."},
            KEY = {"###....", "#.#####", "###.#.#"},
            BOMB = {"....##", "...#..", ".####.", "######", "######", "######", ".####."},
            COIN = {".###.", "#####", "#####", "#####", ".###."},
            BATTERY = {".##.", "####", "####", "####", "####", "####"},
            MACHINE = {"######", "#....#", "#.##.#", "#....#", "#....#", "#.##.#", "######"}; // a coin slot and a tray
    static final String[][] GLYPHS = {HEART, TRINKET, CHEST, CARD, CARD, PILL, KEY, BOMB, COIN, COIN, BATTERY,
            MACHINE, MACHINE, TRINKET, TRINKET};

    /** What a mark is drawn from: a bundle region, an item's picture, or a plain glyph. */
    static final class Mark {
        final String region;   // a region of the bundle, or null
        final int item;        // a collectible's ID when it's a picture, else -1
        final String[] glyph;  // rows of a plain mark, or null
        final int[] b;         // the visible pixels: {x, y, w, h}

        private Mark(String region, int item, String[] glyph, int[] b) {
            this.region = region; this.item = item; this.glyph = glyph; this.b = b;
        }

        boolean isPicture() { return item >= 0 || "c_question".equals(region); }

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

    /** The marks of a room's `left`, in drawing order: GROUPS', with the items after the hearts. */
    static List<Mark> marks(Painter p, Json.J left) {
        List<Mark> out = new ArrayList<>();
        Json.J icons = left.get("icons");
        for (int g = 0; g < GROUPS.length; g++) {
            if (g == 1) items(p, left, out);
            if (icons.exists()) {
                Json.J frame = icons.get(GROUPS[g]);
                if (frame.exists()) out.add(groupMark(p, g, frame.integer()));
            } else if (COUNTS[g] != null) {
                int n = left.get(COUNTS[g]).integer();
                if (GROUPS[g].equals("slots")) n -= left.get("beggars").integer(); // `beggars` are part of `machines`
                if (n > 0) out.add(groupMark(p, g, FRAMES[g]));
            }
        }
        return out;
    }

    private static void items(Painter p, Json.J left, List<Mark> out) {
        for (Json.J it : left.get("items").items()) {
            int id = it.get("id").integer(-1);
            boolean blind = it.get("blind").bool();
            int[] pb = blind || id < 0 ? null : p.pictureBounds("items", id);
            if (pb != null) {
                out.add(new Mark(null, id, null, pb));
                continue;
            }
            // a blind item is the game's question mark; one the app has no picture for (a modded one) its minimap star
            String r = blind || p.regionBounds("ic-item-0") == null ? "c_question" : "ic-item-0";
            int[] rb = p.regionBounds(r);
            if (rb != null) out.add(new Mark(r, -1, null, rb));
        }
    }

    /** The mark of group g at `frame`: the bundle's icon (the group's usual frame for one it hasn't), else the plain glyph. */
    private static Mark groupMark(Painter p, int g, int frame) {
        for (int f : new int[]{frame, FRAMES[g]}) {
            String r = "ic-" + ANIMS[g] + "-" + f;
            int[] rb = p.regionBounds(r);
            if (rb != null) return new Mark(r, -1, null, rb);
        }
        return new Mark(null, -1, GLYPHS[g], new int[]{0, 0, GLYPHS[g][0].length(), GLYPHS[g].length});
    }

    /**
     * Whether all a room holds is a donation, restock or dressing-table machine (`slots` 1, 6 or 0): every shop
     * has one, so it gets no badge on a room with a type icon.
     */
    static boolean quiet(Json.J left) {
        Json.J icons = left.get("icons"), slots = icons.get("slots");
        if (!slots.exists() || icons.map().size() != 1 || !left.get("items").items().isEmpty()) return false;
        for (String count : COUNTS) if (count != null && left.get(count).integer() > 0) return false;
        int f = slots.integer();
        return f == 0 || f == 1 || f == 6;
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
     * The inside of each plain shape (and of a 2x2 room, shape 8), between the black outline of its picture
     * (mr-v1 and the rest; MapMarksCheck checks them pixel by pixel): {x from, x to, y from, y to} in game
     * pixels from the room's top-left, the ends exclusive.
     */
    static final int[][] INSIDE = {null, {1, 17, 1, 15}, {1, 17, 3, 13}, {3, 15, 1, 15}, {1, 17, 1, 30}, {3, 15, 1, 30},
            {1, 34, 1, 15}, {1, 34, 3, 13}, {1, 34, 1, 30}};

    /** The inside of the cell (cx, cy) of an L, {x from, x to, y from, y to}. */
    static int[] cellInside(int cx, int cy) {
        return new int[]{TabMap.PITCH_X * cx + 1, TabMap.PITCH_X * cx + 17, TabMap.PITCH_Y * cy + 1, TabMap.PITCH_Y * cy + 15};
    }

    /** An L's cells (drawn as `drawn`, 9 to 12): the corner cell, the one with both legs beside it, first, then the legs in reading order. */
    static List<int[]> lCells(int drawn) {
        // the cell opposite the missing one: 9 lacks top-left, 10 top-right, 11 bottom-left, 12 bottom-right
        int ex = drawn == 9 || drawn == 11 ? 1 : 0, ey = drawn == 9 || drawn == 10 ? 1 : 0;
        List<int[]> out = new ArrayList<>();
        for (int qy = 0; qy < 2; qy++)
            for (int qx = 0; qx < 2; qx++)
                for (int[] c : TabMap.CELLS[drawn]) if (c[0] == qx && c[1] == qy) out.add(c[0] == ex && c[1] == ey ? 0 : out.size(), c);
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
            if (quiet(left)) return true;
            float[] bd = badge(rx, ry, ms, shape, mirrored, ir);
            p.rect(bd[0], bd[1], bd[2], bd[3], Style.MAP_BADGE); // red: white vanishes on the light fills, and a dark one runs into the outline beside it
            return true;
        }
        boolean[] picture = new boolean[marks.size()];
        for (int i = 0; i < picture.length; i++) picture[i] = marks.get(i).isPicture();
        for (Put u : place(boundsOf(marks), picture, rx, ry, ms, shape, mirrored)) marks.get(u.mark).draw(p, u.x, u.y, u.z, mirrored);
        return true;
    }

    /** One thing the room's marks draw: mark number `mark` at x, y, zoom z; cx, cy is where its centre is meant to be, in the space `slot`. */
    static final class Put {
        final int mark;
        final float x, y, z, cx, cy;
        final float[] slot; // {x, y, w, h}

        Put(int mark, float x, float y, float z, float cx, float cy, float[] slot) {
            this.mark = mark; this.x = x; this.y = y; this.z = z; this.cx = cx; this.cy = cy; this.slot = slot;
        }
    }

    static int[][] boundsOf(List<Mark> marks) {
        int[][] out = new int[marks.size()][];
        for (int i = 0; i < out.length; i++) out[i] = marks.get(i).b;
        return out;
    }

    /** The air between marks, and between a grid and the outline, in game pixels. */
    static final float AIR = 1.2f;
    /** A grid's icons share one zoom: the biggest whole one for a 7 x 8 icon in a cell, at most this. */
    static final int ICON_W = 7, ICON_H = 8, ICON_ZOOM_MAX = 8;

    /**
     * Where a room with no type icon puts its marks (their visible pixels b = {x, y, w, h}, in the room's
     * order; picture[i]: an item's picture, not an icon); rx, ry is the room's top-left on the page. Sean's
     * pick A1 (T145), by the shape the room is drawn in:
     *  - one mark: centred inside the room (an L: inside its corner cell), sized for 62% of a cell (in a 2x2 room
     *    of the inside), never over a narrow room's outline;
     *  - two, or three in a 1x2, 2x1 or 2x2 room: a grid inside the room less AIR on every side, AIR between
     *    marks, with the columns that make the marks biggest (three in a 2x2 room: two over one). Icons share
     *    one zoom; an item's picture is fitted to its own cell;
     *  - three or four otherwise: the quarters of the inside, each mark in 80% of its quarter (three: two over one);
     *  - two or more in an L: the corner cell first, then the legs in reading order, one a cell, in 80% of it.
     * Past four marks (three in an L) the rest aren't drawn.
     */
    static List<Put> place(int[][] b, boolean[] picture, float rx, float ry, int ms, int shape, boolean mirrored) {
        List<Put> out = new ArrayList<>();
        int drawn = mirrored ? mirrorShape(shape) : shape;
        boolean l = shape >= 9;
        int n = Math.min(b.length, l ? 3 : 4);
        if (n == 1) {
            int[] c = l ? lCells(drawn).get(0) : null;
            float[] box = box(rx, ry, ms, l ? cellInside(c[0], c[1]) : INSIDE[shape]);
            float z = shape == 8 ? fitZoom(box[2], box[3], b[0][2], b[0][3], 0.62f)
                    : fitZoom(TabMap.CELL_W * ms, TabMap.CELL_H * ms, b[0][2], b[0][3], 0.62f);
            // the narrow rooms have little space one way: never over their outline
            float cap = Math.min(box[2] / b[0][2], box[3] / b[0][3]);
            if (z > cap) z = cap >= 1 ? (float) Math.floor(cap) : cap;
            out.add(centred(0, b[0], box[0] + box[2] / 2, box[1] + box[3] / 2, z, box));
        } else if (l) {
            List<int[]> cells = lCells(drawn);
            for (int i = 0; i < n; i++) {
                float[] s = box(rx, ry, ms, cellInside(cells.get(i)[0], cells.get(i)[1]));
                out.add(centred(i, b[i], s[0] + s[2] / 2, s[1] + s[3] / 2, fitZoom(s[2], s[3], b[i][2], b[i][3], 0.8f), s));
            }
        } else if (n == 2 || (n == 3 && shape >= 4)) {
            grid(out, b, picture, n, box(rx, ry, ms, INSIDE[shape]), AIR * ms, n == 3 && shape == 8 ? 2 : 0);
        } else {
            float[] in = box(rx, ry, ms, INSIDE[shape]);
            float qw = in[2] / 2, qh = in[3] / 2;
            for (int i = 0; i < n; i++) {
                float x = n == 3 && i == 2 ? in[0] + qw / 2 : in[0] + (i % 2) * qw;
                float[] s = {x, in[1] + (i / 2) * qh, qw, qh};
                out.add(centred(i, b[i], s[0] + qw / 2, s[1] + qh / 2, fitZoom(qw, qh, b[i][2], b[i][3], 0.8f), s));
            }
        }
        return out;
    }

    /** An inside {x from, x to, y from, y to} of the room at rx, ry as page points {x, y, w, h}. */
    static float[] box(float rx, float ry, int ms, int[] in) {
        return new float[]{rx + in[0] * ms, ry + in[2] * ms, (in[1] - in[0]) * ms, (in[3] - in[2]) * ms};
    }

    // mark i (visible pixels m) with its centre at cx, cy, whole pixels
    private static Put centred(int i, int[] m, float cx, float cy, float z, float[] slot) {
        return new Put(i, (float) Math.floor(cx - m[2] * z / 2), (float) Math.floor(cy - m[3] * z / 2), z, cx, cy, slot);
    }

    /**
     * The first n marks in a grid inside `room` ({x, y, w, h}) less `air` on every side, `air` between cells;
     * a short last row is centred. The columns are those that give a 7 x 8 icon the biggest cell (`forcedCols`,
     * when above 0, fixes them). Every icon is drawn at the same zoom; a picture is fitted to its cell.
     */
    static void grid(List<Put> out, int[][] b, boolean[] picture, int n, float[] room, float air, int forcedCols) {
        float x = room[0] + air, y = room[1] + air, w = room[2] - 2 * air, h = room[3] - 2 * air;
        int cols = 1;
        float best = -1;
        for (int c = forcedCols > 0 ? forcedCols : 1; c <= (forcedCols > 0 ? forcedCols : n); c++) {
            int r = (n + c - 1) / c;
            float z = Math.min((w - (c - 1) * air) / c / ICON_W, (h - (r - 1) * air) / r / ICON_H);
            if (z > best) { best = z; cols = c; }
        }
        int rows = (n + cols - 1) / cols;
        float cw = (w - (cols - 1) * air) / cols, ch = (h - (rows - 1) * air) / rows;
        float icon = Math.max(1, Math.min(ICON_ZOOM_MAX, (float) Math.floor(best + 1e-4f)));
        for (int i = 0; i < n; i++) {
            int rr = i / cols, cc = i % cols, inRow = Math.min(cols, n - rr * cols);
            float cx = x + (cols - inRow) * (cw + air) / 2 + cc * (cw + air) + cw / 2, cy = y + rr * (ch + air) + ch / 2;
            float z = picture[i] ? fitZoom(cw, ch, b[i][2], b[i][3], 1f) : icon;
            out.add(centred(i, b[i], cx, cy, z, new float[]{cx - cw / 2, cy - ch / 2, cw, ch}));
        }
    }

    /**
     * Where a room's type icon (visible pixels b) is drawn: {x, y, w, h, zoom}, as big as fits well
     * inside one cell, centred in the whole room. TabMap draws every icon through this, with
     * leftovers or without.
     */
    static float[] iconRect(int[] b, float rx, float ry, int ms, int shape) {
        int iz = Math.max(1, (int) Math.floor(Math.min(TabMap.CELL_W * ms, TabMap.CELL_H * ms) * 0.62f / Math.max(b[2], b[3])));
        float bw = (cellsW(shape) * TabMap.PITCH_X + 1) * ms, bh = (cellsH(shape) * TabMap.PITCH_Y + 1) * ms;
        return new float[]{rx + (float) Math.floor((bw - b[2] * iz) / 2), ry + (float) Math.floor((bh - b[3] * iz) / 2),
                b[2] * iz, b[3] * iz, iz};
    }

    /**
     * The "something is left" badge of a room whose type icon (at `icon`, from iconRect) shows: a plain square
     * {x, y, w, h}, 2 game pixels, one pixel in from the right and bottom of the room's inside (an L: of its last
     * cell in reading order). It is 1 game pixel where 2 would touch the icon.
     */
    static float[] badge(float rx, float ry, int ms, int shape, boolean mirrored, float[] icon) {
        int[] in;
        if (shape >= 9) {
            int[] last = {0, 0};
            for (int[] c : TabMap.CELLS[mirrored ? mirrorShape(shape) : shape])
                if (c[1] > last[1] || (c[1] == last[1] && c[0] > last[0])) last = c;
            in = cellInside(last[0], last[1]);
        } else in = INSIDE[shape];
        float r = rx + (in[1] - 1) * ms, b = ry + (in[3] - 1) * ms, d = 2 * ms;
        if (r - d < icon[0] + icon[2] && r > icon[0] && b - d < icon[1] + icon[3] && b > icon[1]) d = ms;
        return new float[]{r - d, b - d, d, d};
    }

}
