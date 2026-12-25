package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks the marks on the Map tab's rooms (MapMarks, docs/leftovers.md section 2.4) off the
 * device, with no art bundle: where place() puts one to eight marks in every room shape (mirrored
 * or not), the zooms, the order, the badge of a room with a type icon, that nothing is drawn past a
 * room's inside, and the black ring round the floor. It also draws a whole Map tab with marks through
 * Hud.draw, to see that rooms() calls it and breaks nothing.
 *
 * It can't show how the marks look: that is Render's job, with the art bundle.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.MapMarksCheck [art bundle]
 *
 * Given the art bundle, it also checks the insides and the marks against the real room pictures' pixels.
 */
public final class MapMarksCheck {
    static int failures = 0, checks = 0;

    static void expect(String what, Object got, Object want) {
        checks++;
        boolean ok = want.equals(got);
        if (!ok) { failures++; System.out.printf("FAIL %-60s %s (wanted %s)%n", what, got, want); }
    }

    static String str(float[][] s) {
        StringBuilder b = new StringBuilder();
        for (float[] r : s) b.append(Arrays.toString(r));
        return b.toString();
    }

    /** A painter that records what is drawn, with the pickup icons there or not. */
    static class Rec implements Painter {
        final boolean haveIcons;
        final List<float[]> boxes = new ArrayList<>();   // {x, y, w, h} of everything the marks draw
        final List<String> calls = new ArrayList<>();
        final Set<String> pickupIcons = new HashSet<>(Arrays.asList(
                "ic-heart-1", "ic-trinket-0", "ic-chest-4", "ic-rune-0", "ic-card-0", "ic-pill-0", "ic-key-0", "ic-bomb-0", "ic-poop-0",
                "ic-coin-0", "ic-battery-0", "ic-beggar-0", "ic-slot-2", "ic-ladder-0", "ic-portal-0"));

        int[] typeBounds; // bounds of the room-type icons i-boss, i-shop and i-treasureroom, when set

        Rec(boolean haveIcons) { this.haveIcons = haveIcons; }

        @Override public int[] regionBounds(String r) {
            if (typeBounds != null && (r.equals("i-boss") || r.equals("i-shop") || r.equals("i-treasureroom"))) return typeBounds;
            if (r.equals("c_question")) return new int[]{3, 0, 10, 16};
            if (r.startsWith("ic-")) return haveIcons && pickupIcons.contains(r) ? new int[]{1, 1, 7, 8} : null;
            if (r.startsWith("i-")) return new int[]{1, 1, 8, 8}; // a room type's icon, or i-rune
            return null;
        }
        @Override public int[] size(String r) { return regionBounds(r) == null ? null : new int[]{16, 16}; }
        @Override public int[] pictureBounds(String kind, int id) { return id == 9999 ? null : new int[]{2, 3, 26, 22}; }
        @Override public boolean picture(String kind, int id, float x, float y, float zoom, float a, boolean trim) {
            int[] b = pictureBounds(kind, id);
            if (b == null) return false;
            boxes.add(new float[]{x, y, b[2] * zoom, b[3] * zoom});
            calls.add("picture " + kind + "/" + id);
            flip("picture " + kind + "/" + id, x, b[2] * zoom);
            return true;
        }
        @Override public void spritePart(String r, int sx, int sy, int sw, int sh, float x, float y, float z, float a) {
            boxes.add(new float[]{x, y, sw * z, sh * z});
            calls.add("part " + r);
            flip(r, x, sw * z);
        }
        @Override public void sprite(String r, float x, float y, float z, float a) { calls.add("sprite " + r); }
        @Override public void rect(float x, float y, float w, float h, int argb) {
            if (argb == Style.INK_1) { boxes.add(new float[]{x, y, w, h}); calls.add("ink"); }
            if (argb == Style.MAP_BADGE) { boxes.add(new float[]{x, y, w, h}); calls.add("badge"); }
            if (argb == Style.BLACK || argb == Style.HUD_TEXT) { boxes.add(new float[]{x, y, w, h}); calls.add("plus"); }
        }
        @Override public void tile(String r, float x, float y, float w, float h, float z) {}
        @Override public String data(String path) { return null; }
        @Override public void text(Face f, float size, String s, float x, float b, int argb) {}
        @Override public float width(Face f, float size, String s) { return s.length() * size * 0.5f; }
        // T130: the flip in force, and for each sprite or picture drawn its name and whether it was flipped in place
        final List<String> flips = new ArrayList<>();
        private Float flipAt;
        @Override public void save() { flipAt = null; }
        @Override public void restore() { flipAt = null; }
        @Override public void flipX(float cx) { flipAt = cx; }
        private void flip(String what, float x, float w) {
            flips.add(what + (flipAt == null ? "" : Math.abs(flipAt - (x + w / 2)) < 0.01 ? " flipped" : " flipped out of place"));
        }
        @Override public void translate(float dx, float dy) {}
        @Override public void rotate(float d, float cx, float cy) {}
        @Override public void clip(float x, float y, float w, float h) {}
        @Override public void brightness(float f) {}
    }

    /**
     * The ring of a group of rooms ({index, shape} on a floor 13 wide), drawn at 1x: the pixels TabMap.ring paints against
     * the ticket's own words, a pixel not in a room with a room pixel within |dx| <= 3, |dy| <= 3 and (|dx| <= 1 or |dy| <= 1).
     * Returns how many pixels differ.
     */
    static int ringWrong(String rooms, int cols, int rows, boolean mirrored) {
        Set<Long> painted = new HashSet<>(), room = new HashSet<>(), want = new HashSet<>();
        Rec p = new Rec(true) {
            @Override public void rect(float x, float y, float w, float h, int argb) {
                if (argb == Style.MAP_OUTLINE)
                    for (int i = 0; i < Math.round(w); i++) painted.add(key(Math.round(x) + i, Math.round(y)));
            }
        };
        TabMap.ring(p, Json.parse(rooms).items(), 13, 0, 0, cols, rows, mirrored, 0, 0, 1);
        for (Json.J r : Json.parse(rooms).items()) {
            int shape = r.get("shape").integer(), at = TabMap.origin(r.get("index").integer(), shape);
            int x = at % 13, y = at / 13, drawn = shape;
            if (mirrored) { x = cols - x - MapMarks.cellsW(shape); drawn = MapMarks.mirrorShape(shape); }
            for (int[] c : TabMap.CELLS[drawn])
                for (int py = 0; py < 16; py++)
                    for (int px = 0; px < 18; px++) room.add(key((x + c[0]) * 17 + px, (y + c[1]) * 15 + py));
        }
        for (long k : room)
            for (int dx = -3; dx <= 3; dx++)
                for (int dy = -3; dy <= 3; dy++)
                    if (Math.abs(dx) <= 1 || Math.abs(dy) <= 1) {
                        long n = key((int) (k >> 32) + dx, (int) k + dy);
                        if (!room.contains(n)) want.add(n);
                    }
        Set<Long> diff = new HashSet<>(want);
        diff.removeAll(painted);
        Set<Long> extra = new HashSet<>(painted);
        extra.removeAll(want);
        return diff.size() + extra.size() + (want.isEmpty() ? 1 : 0);
    }

    static long key(int x, int y) { return ((long) x << 32) | (y & 0xFFFFFFFFL); }

    static boolean inside(float[] b, float[] s) {
        float e = 0.001f;
        return b[0] >= s[0] - e && b[1] >= s[1] - e && b[0] + b[2] <= s[0] + s[2] + e && b[1] + b[3] <= s[1] + s[3] + e;
    }

    /** The counts a mod without `left.icons` sends, in the marks' order. */
    static final String[] KINDS = {"hearts", "trinkets", "chests", "cards", "pills", "keys", "bombs", "coins", "batteries", "machines"};

    static Json.J left(int items, int kinds, boolean blindFirst) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < items; i++) sb.append(i > 0 ? "," : "").append(blindFirst && i == 0 ? "{\"blind\":true}" : "{\"id\":" + (100 + i) + "}");
        sb.append("]");
        for (int k = 0; k < kinds; k++) sb.append(",\"").append(KINDS[k]).append("\":").append(k + 1);
        return Json.parse(sb.append("}").toString());
    }

    /** The art bundle's real pixels behind Rec: the bounds of regions and item pictures, read from the sheets. */
    static final class Art extends Rec {
        final java.io.File dir;
        final Json.J regions;
        final java.util.Map<String, java.awt.image.BufferedImage> images = new HashMap<>();

        Art(java.io.File dir) throws Exception {
            super(true);
            this.dir = dir;
            regions = Json.parse(new String(java.nio.file.Files.readAllBytes(new java.io.File(dir, "regions.json").toPath()), "UTF-8"));
        }

        java.awt.image.BufferedImage image(String path) throws Exception {
            java.awt.image.BufferedImage i = images.get(path);
            if (i == null && !images.containsKey(path)) {
                java.io.File f = new java.io.File(dir, path);
                i = f.exists() ? javax.imageio.ImageIO.read(f) : null;
                images.put(path, i);
            }
            return i;
        }

        /** The visible pixels {x, y, w, h} inside the w x h window at ox, oy (what the painters call a mark's bounds). */
        static int[] visible(java.awt.image.BufferedImage img, int ox, int oy, int w, int h) {
            int x0 = w, y0 = h, x1 = -1, y1 = -1;
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++)
                    if ((img.getRGB(ox + x, oy + y) >>> 24) > 0) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y); }
            return x1 < 0 ? new int[]{0, 0, w, h} : new int[]{x0, y0, x1 - x0 + 1, y1 - y0 + 1};
        }

        @Override public int[] regionBounds(String r) {
            try {
                Json.J j = regions.get(r);
                if (!j.exists()) return null;
                return visible(image("sheets/" + j.at(0).str()), j.at(1).integer(), j.at(2).integer(), j.at(3).integer(), j.at(4).integer());
            } catch (Exception e) { throw new RuntimeException(e); }
        }

        @Override public int[] pictureBounds(String kind, int id) {
            try {
                java.awt.image.BufferedImage i = image(kind + "/" + id + ".png");
                return i == null ? null : visible(i, 0, 0, Math.min(32, i.getWidth()), Math.min(32, i.getHeight()));
            } catch (Exception e) { throw new RuntimeException(e); }
        }

        /** The visible pixels' bounds inside a mark's drawn part, measured again on the real image, relative to the part's top-left. */
        int[] drawnVisible(MapMarks.Mark m) throws Exception {
            if (m.region != null) {
                Json.J j = regions.get(m.region);
                return visible(image("sheets/" + j.at(0).str()), j.at(1).integer() + m.b[0], j.at(2).integer() + m.b[1], m.b[2], m.b[3]);
            }
            return visible(image("items/" + m.item + ".png"), m.b[0], m.b[1], m.b[2], m.b[3]);
        }
    }

    /** The room picture mr-<look><drawn> on its sheet: {image, x, y, w, h}. */
    static Object[] picture(Art art, String look, int drawn) throws Exception {
        Json.J r = art.regions.get("mr-" + look + drawn);
        if (!r.exists()) return null;
        return new Object[]{art.image("sheets/" + r.at(0).str()), r.at(1).integer(), r.at(2).integer(), r.at(3).integer(), r.at(4).integer()};
    }

    /** Whether the picture's pixel x, y is neither see-through nor the black outline: the space inside the outlines. */
    static boolean lit(Object[] pic, int x, int y) {
        if (x < 0 || y < 0 || x >= (Integer) pic[3] || y >= (Integer) pic[4]) return false;
        int px = ((java.awt.image.BufferedImage) pic[0]).getRGB((Integer) pic[1] + x, (Integer) pic[2] + y);
        return (px >>> 24) != 0 && (px & 0xFFFFFF) != 0;
    }

    /** The box {x from, x to, y from, y to} (ends exclusive) of the lit pixels inside the given window of a picture. */
    static String litBox(Object[] pic, int wx0, int wx1, int wy0, int wy1) {
        int x0 = 99, y0 = 99, x1 = -1, y1 = -1;
        for (int y = wy0; y < wy1; y++)
            for (int x = wx0; x < wx1; x++)
                if (lit(pic, x, y)) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x + 1); y1 = Math.max(y1, y + 1); }
        return Arrays.toString(new int[]{x0, x1, y0, y1});
    }

    static boolean[] pictures(List<MapMarks.Mark> marks) {
        boolean[] out = new boolean[marks.size()];
        for (int i = 0; i < out.length; i++) out[i] = marks.get(i).isPicture();
        return out;
    }

    /** The smallest distance, in screen points, from a placed mark to the edges of the inside {x, y, w, h}. */
    static float gap(MapMarks.Put u, int[] b, float[] in) {
        return Math.min(Math.min(u.x - in[0], u.y - in[1]), Math.min(in[0] + in[2] - u.x - b[2] * u.z, in[1] + in[3] - u.y - b[3] * u.z));
    }

    /**
     * With the art bundle: the insides the layout uses are the room pictures' own; every mark of one to six (icons
     * and item pictures, every shape, mirrored or not, at the map's zooms) lies on the pictures' lit pixels; a lone
     * item or icon's visible pixels are centred in the inside; and a 1x1 room's badge is on lit pixels.
     */
    static void art(java.io.File dir) throws Exception {
        Art art = new Art(dir);
        int pictures = 0;
        for (String look : new String[]{"v", "u", "c"})
            for (int shape = 1; shape <= 12; shape++) {
                Object[] pic = picture(art, look, shape);
                if (pic == null) { expect("room picture mr-" + look + shape, "missing", "there"); continue; }
                pictures++;
                if (shape <= 8) {
                    int[] in = MapMarks.INSIDE[shape];
                    expect("mr-" + look + shape + ": the inside is the picture's lit box", litBox(pic, 0, (Integer) pic[3], 0, (Integer) pic[4]), Arrays.toString(in));
                } else {
                    for (int[] c : TabMap.CELLS[shape]) {
                        int[] in = MapMarks.cellInside(c[0], c[1]);
                        boolean all = true;
                        for (int y = in[2]; y < in[3]; y++)
                            for (int x = in[0]; x < in[1]; x++) {
                                boolean corner = (x == in[0] || x == in[1] - 1) && (y == in[2] || y == in[3] - 1);
                                all &= corner || lit(pic, x, y);
                            }
                        expect("mr-" + look + shape + ": the cell " + c[0] + "," + c[1] + " is lit inside", all, true);
                    }
                }
            }
        expect("room pictures measured", pictures, 36);

        List<Json.J> lefts = new ArrayList<>();
        for (String g : MapMarks.GROUPS)
            for (int f = 0; art.regions.get("ic-" + anim(g) + "-" + f).exists(); f++) lefts.add(Json.parse("{\"icons\":{\"" + g + "\":" + f + "}}"));
        lefts.add(Json.parse("{\"items\":[{\"id\":9999}]}"));
        lefts.add(Json.parse("{\"items\":[{\"blind\":true}]}"));
        for (int id : new int[]{4, 105, 118, 169, 245}) lefts.add(Json.parse("{\"items\":[{\"id\":" + id + "}]}"));
        List<MapMarks.Mark> pool = new ArrayList<>();
        for (Json.J l : lefts) pool.addAll(MapMarks.marks(art, l));
        int marksOn = 0;
        for (int shape = 1; shape <= 12; shape++)
            for (boolean mirrored : new boolean[]{false, true}) {
                Object[] pic = picture(art, "v", mirrored ? MapMarks.mirrorShape(shape) : shape);
                for (int count = 1; count <= 6; count++)
                    for (int ms : new int[]{3, 4, 5, 6, 7})
                        for (int from = 0; from < pool.size(); from++) {
                            List<MapMarks.Mark> marks = new ArrayList<>();
                            for (int i = 0; i < count; i++) marks.add(pool.get((from + i) % pool.size()));
                            for (MapMarks.Put u : MapMarks.place(MapMarks.boundsOf(marks), pictures(marks), 0, 0, ms, shape, mirrored)) {
                                int[] b = marks.get(u.mark).b;
                                int x0 = (int) Math.floor(u.x / ms), x1 = (int) Math.ceil((u.x + b[2] * u.z) / ms) - 1;
                                int y0 = (int) Math.floor(u.y / ms), y1 = (int) Math.ceil((u.y + b[3] * u.z) / ms) - 1;
                                int bad = 0;
                                for (int y = y0; y <= y1; y++)
                                    for (int x = x0; x <= x1; x++) if (!lit(pic, x, y)) bad++;
                                marksOn++;
                                if (bad != 0) expect(String.format("shape %d%s, %d marks, ms %d, mark %d of set %d: on lit pixels", shape, mirrored ? " mirrored" : "", count, ms, u.mark, from), bad, 0);
                                if (count == 1) {
                                    int[] in = shape >= 9 ? MapMarks.cellInside(MapMarks.lCells(mirrored ? MapMarks.mirrorShape(shape) : shape).get(0)[0],
                                            MapMarks.lCells(mirrored ? MapMarks.mirrorShape(shape) : shape).get(0)[1]) : MapMarks.INSIDE[shape];
                                    int[] v = art.drawnVisible(marks.get(u.mark));
                                    double cx = u.x + (v[0] + v[2] / 2.0) * u.z, cy = u.y + (v[1] + v[3] / 2.0) * u.z;
                                    boolean centred = Math.abs(cx - (in[0] + in[1]) / 2.0 * ms) <= ms / 2.0 && Math.abs(cy - (in[2] + in[3]) / 2.0 * ms) <= ms / 2.0;
                                    if (!centred) expect("shape " + shape + " ms " + ms + " lone mark " + from + ": centred in the inside", false, true);
                                }
                            }
                        }
            }
        expect("marks measured on the room pictures", marksOn > 5000, true);
        // the Dec 24 complaint: nothing near the outline. Every icon the map draws, one to four to a 1x1 room, at zoom 7
        float least = 999;
        float[] in = MapMarks.box(0, 0, 7, MapMarks.INSIDE[1]);
        List<MapMarks.Mark> icons = new ArrayList<>();
        for (MapMarks.Mark m : pool) if (!m.isPicture()) icons.add(m);
        for (int count = 1; count <= 4; count++)
            for (int from = 0; from < icons.size(); from++) {
                List<MapMarks.Mark> marks = new ArrayList<>();
                for (int i = 0; i < count; i++) marks.add(icons.get((from + i) % icons.size()));
                for (MapMarks.Put u : MapMarks.place(MapMarks.boundsOf(marks), pictures(marks), 0, 0, 7, 1, false))
                    least = Math.min(least, gap(u, marks.get(u.mark).b, in));
            }
        expect("1x1 room, zoom 7, 1 to 4 of the bundle's icons: none nearer than 6 points to the outline (nearest " + least + ")", least >= 6, true);
        for (String look : new String[]{"v", "u", "c"}) {
            Object[] pic = picture(art, look, 1);
            for (int ms = 3; ms <= 7; ms++)
                for (int[] ib : new int[][]{{2, 2, 9, 8}, {3, 2, 7, 8}, {3, 3, 7, 6}, {2, 2, 9, 9}}) {
                    float[] bd = MapMarks.badge(0, 0, ms, 1, false, MapMarks.iconRect(ib, 0, 0, ms, 1));
                    int bad = 0;
                    for (int y = (int) (bd[1] / ms); y < (bd[1] + bd[3]) / ms; y++)
                        for (int x = (int) (bd[0] / ms); x < (bd[0] + bd[2]) / ms; x++) if (!lit(pic, x, y)) bad++;
                    expect("badge of a 1x1 room (mr-" + look + "1, ms " + ms + ") on lit pixels", bad, 0);
                }
        }
    }


    /**
     * Basement II as the Thor sent it (Dec 5 2026): the L missing its top-left (index 59, shape 9)
     * and the L missing its bottom-right (47, shape 12) share a cell if the index is taken as the box's
     * top-left for both. No two rooms may cover one cell, and the L must sit over rooms 84 and 85.
     */
    /** T159 and the HUD gaps: each room's look and fill, the keyhole and the Compass-only square. */
    static void looks() {
        // index, type, visited, clear ("-": not sent), display, red
        Object[][] cases = {
            {46, 1, true, "true", 5, false}, {47, 1, true, "false", 5, false}, {48, 1, true, "-", 5, false},
            {49, 2, false, "false", 3, false}, {50, 12, false, "false", 3, false}, {51, 7, false, "false", 3, false},
            {52, 5, false, "false", 4, false}, {53, 5, false, "false", 6, false}, {54, 1, false, "false", 1, true},
            {55, 2, false, "false", 7, false}, {56, 2, true, "true", 3, false}};
        List<String> got = new ArrayList<>();
        Rec p = new Rec(true) {
            @Override public void spriteTinted(String region, float x, float y, float z, float a, int outline, int fill, int shade) {
                calls.add(region + " " + Integer.toHexString(fill));
            }
        };
        StringBuilder rooms = new StringBuilder("[");
        for (Object[] c : cases)
            rooms.append(rooms.length() > 1 ? "," : "").append("{\"index\":" + c[0] + ",\"shape\":1,\"type\":" + c[1] + ",\"visited\":" + c[2]
                    + (c[3].equals("-") ? "" : ",\"clear\":" + c[3]) + ",\"display\":" + c[4] + ",\"red\":" + c[5] + "}");
        String st = "{\"inRun\":true,\"players\":[{\"type\":0,\"name\":\"Isaac\",\"health\":{\"hidden\":true},\"trinkets\":[],\"pockets\":[],\"actives\":[],\"items\":[]}],"
                + "\"run\":{},\"floor\":{},\"death\":{\"gameOver\":false},\"room\":{\"pedestals\":[]},"
                + "\"map\":{\"hidden\":false,\"mirrored\":false,\"width\":13,\"current\":45,\"rooms\":" + rooms + "]}}";
        Ui ui = new Ui();
        ui.tab = "map";
        ui.firstDone = true;
        Hud.draw(p, Json.parse(st), ui, new Words(new HashMap<>(), Json.J.NONE), 1000);
        for (String c : p.calls) {
            if (c.startsWith("mr-")) got.add(c);
            if (c.startsWith("part i-")) got.add(got.remove(got.size() - 1) + " " + c.substring(5));
        }
        expect("room looks", got, Arrays.asList(
                "mr-v1 ffa8a8a8", "mr-u1 ff666666", "mr-v1 ffa8a8a8",
                "mr-u1 ff666666 i-lockedroom", "mr-u1 ff666666 i-lockedroom", "mr-u1 ff666666",
                "mr-u1 ff201d1d i-boss", "mr-u1 ff201d1d i-boss", "mr-u1 ff661919",
                "mr-u1 ff666666 i-shop", "mr-v1 ffa8a8a8"));
    }

    static void overlaps() {
        int[][] rooms = {{82, 2}, {86, 1}, {96, 1}, {84, 1}, {83, 1}, {85, 1}, {98, 1}, {59, 9}, {47, 12}};
        Set<Integer> seen = new HashSet<>();
        boolean clash = false;
        for (int[] r : rooms) {
            int idx = TabMap.origin(r[0], r[1]);
            for (int[] c : TabMap.CELLS[r[1]]) clash |= !seen.add(idx % 13 + c[0] + (idx / 13 + c[1]) * 13);
        }
        expect("Basement II: no two rooms cover the same cell", clash, false);
        expect("  the L missing its top-left covers the cells over rooms 84 and 85",
                seen.containsAll(Arrays.asList(5 + 5 * 13 + 1, 5 + 5 * 13 + 2)), true);
    }

    static String anim(String group) { return MapMarks.ANIMS[Arrays.asList(MapMarks.GROUPS).indexOf(group)]; }

    /** The 55 icons' highest frame, by group (docs/protocol.md). */
    static final int[] TOP = {9, 0, 9, 0, 0, 1, 2, 1, 0, 3, 1, 5, 8, 0, 0};

    /** Every icon the mod can name (T146): left.icons over the counts, the item without a picture, the shop's badge. */
    static void newIcons() {
        Rec all = new Rec(true) {
            @Override public int[] regionBounds(String r) { return r.startsWith("ic-") ? new int[]{1, 1, 7, 8} : super.regionBounds(r); }
        };
        int reached = 0;
        for (int g = 0; g < MapMarks.GROUPS.length; g++)
            for (int f = 0; f <= TOP[g]; f++) {
                List<MapMarks.Mark> m = MapMarks.marks(all, Json.parse("{\"icons\":{\"" + MapMarks.GROUPS[g] + "\":" + f + "}}"));
                expect(MapMarks.GROUPS[g] + " frame " + f, m.size() == 1 ? m.get(0).region : String.valueOf(m.size()), "ic-" + MapMarks.ANIMS[g] + "-" + f);
                reached++;
            }
        expect("icons of the groups, and the star makes 55", reached, 54);
        expect("an item without a picture is the game's star", MapMarks.marks(all, Json.parse("{\"items\":[{\"id\":9999}]}")).get(0).region, "ic-item-0");
        expect("  a blind one keeps the question mark", MapMarks.marks(all, Json.parse("{\"items\":[{\"blind\":true}]}")).get(0).region, "c_question");
        List<String> names = new ArrayList<>();
        for (MapMarks.Mark m : MapMarks.marks(all, Json.parse("{\"hearts\":1,\"machines\":3,\"coins\":1,\"items\":[{\"id\":118}],\"icons\":{\"portal\":0,\"ladder\":0,"
                + "\"slots\":7,\"beggars\":4,\"poops\":0,\"runes\":0,\"hearts\":9}}"))) names.add(m.region != null ? m.region : "item");
        expect("left.icons is drawn, not the counts, in the game's order", names.toString(),
                "[ic-heart-9, item, ic-rune-0, ic-poop-0, ic-beggar-4, ic-slot-7, ic-ladder-0, ic-portal-0]");
        expect("a frame the bundle lacks falls back to the group's usual one", MapMarks.marks(new Rec(true), Json.parse("{\"icons\":{\"hearts\":9}}")).get(0).region, "ic-heart-1");

        for (int f = 0; f <= 8; f++) {
            Rec r = new Rec(true);
            MapMarks.draw(r, Json.parse("{\"icons\":{\"slots\":" + f + "}}"), "i-shop", 0, 0, 7, 1, false);
            boolean never = f == 0 || f == 1 || f == 6;
            expect("shop with only the machine of frame " + f + ": badge", r.calls.toString(), never ? "[part i-shop]" : "[part i-shop, badge]");
        }
        for (String more : new String[]{",\"items\":[{\"id\":118}]", ",\"coins\":1", ",\"machines\":1"}) {
            Rec r = new Rec(true);
            MapMarks.draw(r, Json.parse("{\"icons\":{\"slots\":6}" + more + "}"), "i-shop", 0, 0, 7, 1, false);
            expect("a restock machine beside " + more + ": badge", r.calls.contains("badge"), true);
        }
        Rec r = new Rec(true);
        MapMarks.draw(r, Json.parse("{\"icons\":{\"slots\":1,\"ladder\":0}}"), "i-shop", 0, 0, 7, 1, false);
        expect("a donation machine beside a ladder: badge", r.calls.contains("badge"), true);
        Rec plain = new Rec(true) {
            @Override public int[] regionBounds(String n) { return n.startsWith("ic-") ? new int[]{1, 1, 7, 8} : super.regionBounds(n); }
        };
        MapMarks.draw(plain, Json.parse("{\"icons\":{\"slots\":1}}"), null, 0, 0, 7, 1, false);
        expect("a plain room shows a donation machine", plain.calls.toString(), "[part ic-slot-1]");
    }

    /**
     * With the art bundle: all 55 regions are there and, where the game's extracted files are beside the bundle,
     * hold the very pixels of minimap_icons.anm2's frames.
     */
    static void icons55(java.io.File dir) throws Exception {
        Art art = new Art(dir);
        java.io.File ui = new java.io.File(dir.getAbsoluteFile().getParentFile(), "extraction/gfx/ui");
        java.awt.image.BufferedImage src = null;
        String anm = null;
        if (new java.io.File(ui, "minimap_icons.anm2").exists()) {
            src = javax.imageio.ImageIO.read(new java.io.File(ui, "minimap_icons.png"));
            anm = new String(java.nio.file.Files.readAllBytes(new java.io.File(ui, "minimap_icons.anm2").toPath()), "UTF-8");
        } else System.out.println("skipped: the icons against the game's own frames (no extraction beside the bundle)");
        List<String> anims = new ArrayList<>(Arrays.asList(MapMarks.ANIMS));
        anims.add("item");
        int seen = 0, compared = 0;
        for (String a : anims) {
            int n = 0;
            while (art.regions.get("ic-" + a + "-" + n).exists()) n++;
            int want = a.equals("item") ? 1 : TOP[Arrays.asList(MapMarks.ANIMS).indexOf(a)] + 1;
            expect("frames of ic-" + a, n, want);
            seen += n;
            if (src == null) continue;
            java.util.regex.Matcher block = java.util.regex.Pattern.compile("<Animation Name=\"Icon" + Character.toUpperCase(a.charAt(0)) + a.substring(1)
                    + "\"[\\s\\S]*?</Animation>").matcher(anm);
            if (!block.find()) { expect("the game's animation for ic-" + a, "missing", "there"); continue; }
            java.util.regex.Matcher f = java.util.regex.Pattern.compile("XCrop=\"(\\d+)\" YCrop=\"(\\d+)\" Width=\"(\\d+)\" Height=\"(\\d+)\"").matcher(block.group());
            for (int i = 0; i < n && f.find(); i++) {
                Json.J r = art.regions.get("ic-" + a + "-" + i);
                java.awt.image.BufferedImage sheet = art.image("sheets/" + r.at(0).str());
                int w = Integer.parseInt(f.group(3)), h = Integer.parseInt(f.group(4));
                boolean same = r.at(3).integer() == w && r.at(4).integer() == h;
                for (int y = 0; same && y < h; y++)
                    for (int x = 0; x < w; x++) {
                        int p = sheet.getRGB(r.at(1).integer() + x, r.at(2).integer() + y), q = src.getRGB(Integer.parseInt(f.group(1)) + x, Integer.parseInt(f.group(2)) + y);
                        same &= (p >>> 24) == (q >>> 24) && ((p >>> 24) == 0 || p == q);
                    }
                expect("ic-" + a + "-" + i + ": the game's pixels", same, true);
                compared++;
            }
        }
        expect("icons in the bundle", seen, 55);
        if (src != null) expect("icons compared with the game's", compared, 55);
    }

    /** Leftovers never shrink or move a type icon: icon and badge, for every shape, zoom and mirror. */
    static void specialRooms() {
        String[] names = {"boss", "shop", "treasure"};
        String[] icons = {"i-boss", "i-shop", "i-treasureroom"};
        int[][] iconBounds = {{2, 2, 9, 8}, {3, 2, 7, 8}, {3, 3, 7, 6}};
        for (int n = 0; n < 3; n++)
            for (int shape = 1; shape <= 12; shape++)
                for (int ms = 3; ms <= 7; ms++)
                    for (boolean mirrored : new boolean[]{false, true}) {
                        final int[] ib = iconBounds[n];
                        Rec plain = new Rec(true), with = new Rec(true);
                        plain.typeBounds = ib; with.typeBounds = ib;
                        float rx = 40, ry = 30;
                        float[] ir = MapMarks.iconRect(ib, rx, ry, ms, shape);
                        // the same drawing TabMap does for a room with no leftovers
                        plain.spritePart(icons[n], ib[0], ib[1], ib[2], ib[3], ir[0], ir[1], ir[4], 1f);
                        Json.J l = left(2, 3, false);
                        String what = String.format("%s shape %d ms %d mirror %b", names[n], shape, ms, mirrored);
                        expect(what + ": drawn", MapMarks.draw(with, l, icons[n], rx, ry, ms, shape, mirrored), true);
                        expect(what + ": icon identical to the room without leftovers", Arrays.toString(with.boxes.get(0)), Arrays.toString(plain.boxes.get(0)));
                        expect(what + ": icon then exactly one badge", with.calls.toString(), "[part " + icons[n] + ", badge]");
                        float[] bd = with.boxes.get(1);
                        expect(what + ": badge inside the room's outline", inRoom(bd, rx, ry, ms, shape, mirrored), true);
                        expect(what + ": badge 1 or 2 game pixels", bd[2] == bd[3] && (bd[2] == ms || bd[2] == 2 * ms), true);
                        boolean hit = bd[0] < ir[0] + ir[2] && bd[0] + bd[2] > ir[0] && bd[1] < ir[1] + ir[3] && bd[1] + bd[3] > ir[1];
                        expect(what + ": badge clear of the icon", hit, false);
                    }
        // a room with leftovers and no icon keeps the marks layout (a type icon that isn't showing is none)
        Rec ord = new Rec(true);
        MapMarks.draw(ord, Json.parse("{\"chests\":1,\"coins\":3}"), null, 100, 100, 14, 1, false);
        expect("no icon, two marks: both drawn", ord.calls.toString(), "[part ic-chest-4, part ic-coin-0]");
        expect("  the first on the left", ord.boxes.get(0)[0] < ord.boxes.get(1)[0], true);
    }

    /** Whether box b (screen points) lies inside the room's black outline: the inside, or an L's cells. */
    static boolean inRoom(float[] b, float rx, float ry, int ms, int shape, boolean mirrored) {
        if (shape <= 8) return inside(b, MapMarks.box(rx, ry, ms, MapMarks.INSIDE[shape]));
        for (int[] c : TabMap.CELLS[mirrored ? MapMarks.mirrorShape(shape) : shape])
            if (inside(b, MapMarks.box(rx, ry, ms, MapMarks.cellInside(c[0], c[1])))) return true;
        return false;
    }

    static List<MapMarks.Put> icons(int count, int ms, int shape, boolean mirrored) {
        int[][] b = new int[count][];
        Arrays.fill(b, new int[]{1, 1, 7, 8});
        return MapMarks.place(b, new boolean[count], 0, 0, ms, shape, mirrored);
    }

    /** The numbers Sean's pick names (A1, T145), with plain 7 x 8 icons at zoom 7. */
    static void placements() {
        int ms = 7;
        expect("one mark, 1x1: the middle of the inside", icons(1, ms, 1, false).get(0).cx == 9 * ms && icons(1, ms, 1, false).get(0).cy == 8 * ms, true);
        expect("  8x", icons(1, ms, 1, false).get(0).z, 8f);
        float[][] middles = {{2, 9, 8}, {3, 9, 8}, {4, 9, 15.5f}, {5, 9, 15.5f}, {6, 17.5f, 8}, {7, 17.5f, 8}};
        for (float[] m : middles) {
            MapMarks.Put u = icons(1, ms, (int) m[0], false).get(0);
            expect("one mark, shape " + (int) m[0] + ": the middle of its inside", u.cx == m[1] * ms && u.cy == m[2] * ms, true);
        }
        MapMarks.Put big = icons(1, ms, 8, false).get(0);
        expect("one mark, 2x2: 62% of the inside (29 px high: 15x for 8)", big.z == 15 && big.cx == 17.5f * ms && big.cy == 15.5f * ms, true);
        int[][] corner = {{9, 1, 1}, {10, 0, 1}, {11, 1, 0}, {12, 0, 0}};
        for (int[] c : corner) {
            List<MapMarks.Put> one = icons(1, ms, c[0], false), three = icons(3, ms, c[0], false), five = icons(5, ms, c[0], false);
            float cx = (17 * c[1] + 9) * ms, cy = (15 * c[2] + 8) * ms;
            expect("L " + c[0] + ": one mark in the corner cell's inside", one.get(0).cx == cx && one.get(0).cy == cy, true);
            expect("  three: the corner cell first", three.get(0).cx == cx && three.get(0).cy == cy, true);
            expect("  then the legs in reading order", three.get(1).cy < three.get(2).cy || (three.get(1).cy == three.get(2).cy && three.get(1).cx < three.get(2).cx), true);
            expect("  0.8 of the cell (14 px high: 9x for 8)", three.get(0).z, 9f);
            expect("  five marks draw three", five.size(), 3);
            MapMarks.Put mirrored = icons(1, ms, c[0], true).get(0), other = icons(1, ms, MapMarks.mirrorShape(c[0]), false).get(0);
            expect("  mirrored: as the shape it is drawn as", mirrored.cx == other.cx && mirrored.cy == other.cy, true);
        }
        List<MapMarks.Put> two = icons(2, ms, 1, false);
        expect("two in a 1x1: side by side at 6x", two.get(0).z == 6 && two.get(1).z == 6 && two.get(0).cy == two.get(1).cy && two.get(0).cx < two.get(1).cx, true);
        expect("  centred in the room", Math.abs((two.get(0).cx + two.get(1).cx) / 2 - 9 * ms) < 0.01, true);
        float air = 1.2f * ms;
        expect("  air between their cells", Math.abs(two.get(1).slot[0] - (two.get(0).slot[0] + two.get(0).slot[2]) - air) < 0.01, true);
        expect("  air from the outline", Math.abs(two.get(0).slot[0] - (ms + air)) < 0.01, true);
        List<MapMarks.Put> tall = icons(3, ms, 4, false), wide = icons(3, ms, 6, false), square = icons(3, ms, 8, false);
        expect("three in a tall room: a column", tall.get(0).cx == tall.get(1).cx && tall.get(1).cx == tall.get(2).cx && tall.get(0).z == 7, true);
        expect("three in a wide room: a row", wide.get(0).cy == wide.get(1).cy && wide.get(1).cy == wide.get(2).cy && wide.get(0).z == 8, true);
        expect("three in a 2x2: two over one, the third centred", square.get(0).cy == square.get(1).cy && square.get(2).cy > square.get(0).cy
                && Math.abs(square.get(2).cx - (square.get(0).cx + square.get(1).cx) / 2) < 0.01 && square.get(0).z == 8, true);
        for (int shape = 1; shape <= 3; shape++) {
            List<MapMarks.Put> three = icons(3, ms, shape, false);
            expect("three in a small room " + shape + ": two over one, the third centred", three.get(0).cy == three.get(1).cy && three.get(2).cy > three.get(0).cy
                    && Math.abs(three.get(2).cx - (three.get(0).cx + three.get(1).cx) / 2) < 0.01, true);
        }
        List<MapMarks.Put> four = icons(4, ms, 1, false);
        expect("four in a 1x1: the quarters of the inside", four.get(0).cx == 5 * ms && four.get(0).cy == 4.5f * ms && four.get(3).cx == 13 * ms && four.get(3).cy == 11.5f * ms, true);
        expect("  0.8 of a quarter (7 px high: 4x for 8)", four.get(0).z, 4f);
        expect("four in a 2x2 room: its quarters too", icons(4, ms, 8, false).get(0).cx == (1 + 33 / 4f) * ms, true);

        // a coin beside an item: the coin at the icon zoom, the picture fitted to its own cell
        List<MapMarks.Put> pair = MapMarks.place(new int[][]{{0, 0, 26, 22}, {1, 1, 5, 6}}, new boolean[]{true, false}, 0, 0, ms, 1, false);
        expect("a coin beside an item is at the icon zoom", pair.get(1).z, two.get(0).z);
        expect("  the picture fits its cell", pair.get(0).z == 1 && 26 * pair.get(0).z <= pair.get(0).slot[2], true);

        // nothing within 6 points of the outline in a 1x1 at zoom 7
        for (int count = 1; count <= 4; count++) {
            float least = 999;
            for (MapMarks.Put u : icons(count, 7, 1, false)) least = Math.min(least, gap(u, new int[]{1, 1, 7, 8}, MapMarks.box(0, 0, 7, MapMarks.INSIDE[1])));
            expect(count + " icons in a 1x1 at zoom 7: at least 6 points from the outline (" + least + ")", least >= 6, true);
        }
    }

    static Json.J floor(int stage, int stageType) {
        return Json.parse("{\"stage\": " + stage + ", \"stageType\": " + stageType + "}");
    }

    /** T130: in the mirror world every icon on a room is flipped left for right where it stands; a fading old map keeps its own state. */
    static void mirroredIcons() {
        for (boolean mirrored : new boolean[]{false, true}) {
            String f = mirrored ? " flipped" : "";
            Rec icon = new Rec(true);
            MapMarks.draw(icon, Json.parse("{\"coins\":3}"), "i-treasureroom", 100, 100, 14, 1, mirrored);
            expect("type icon with something left, mirrored " + mirrored, icon.flips.toString(), "[i-treasureroom" + f + "]");
            Rec marks = new Rec(true);
            MapMarks.draw(marks, Json.parse("{\"items\":[{\"id\":118},{\"blind\":true}],\"coins\":3}"), null, 100, 100, 14, 8, mirrored);
            expect("item picture, blind item and pickup marks, mirrored " + mirrored, marks.flips.toString(),
                    "[picture items/118" + f + ", c_question" + f + ", ic-coin-0" + f + "]");
        }
        // T142: the mirror room's icon waits until the room has been entered
        for (boolean visited : new boolean[]{false, true}) {
            Ui u = new Ui();
            u.tab = "map";
            u.firstDone = true;
            Json.J s = Json.parse("{\"inRun\":true,\"players\":[{\"type\":0,\"name\":\"Isaac\",\"health\":{\"hidden\":true},\"trinkets\":[],\"pockets\":[],\"actives\":[],\"items\":[]}],"
                    + "\"run\":{},\"floor\":{\"stage\":2,\"stageType\":4},\"death\":{\"gameOver\":false},\"room\":{\"pedestals\":[]},"
                    + "\"map\":{\"hidden\":false,\"mirrored\":false,\"width\":13,\"current\":45,\"rooms\":["
                    + "{\"index\":45,\"shape\":1,\"type\":1,\"visited\":true,\"clear\":true,\"display\":5},"
                    + "{\"index\":46,\"shape\":1,\"type\":1,\"subtype\":34,\"visited\":" + visited + ",\"clear\":false,\"display\":5}]}}");
            Rec rec = new Rec(true);
            Hud.draw(rec, s, u, new Words(new HashMap<>(), Json.J.NONE), 1000);
            expect("mirror icon on the Map, room entered " + visited, rec.flips.contains("i-mirrorroom"), visited);
        }
        // the whole tab, and a floor change from the mirror world: the old map stays flipped, the new one isn't
        Ui ui = new Ui();
        ui.tab = "map";
        ui.firstDone = true;
        Words words = new Words(new HashMap<>(), Json.J.NONE);
        Rec before = new Rec(true);
        Hud.draw(before, mapState(2, true, 2), ui, words, 1000);
        expect("Map tab, mirrored: the room's icon is flipped", before.flips.contains("i-shop flipped") && !before.flips.contains("i-shop"), true);
        Rec fade = new Rec(true);
        Hud.draw(fade, mapState(3, false, 4), ui, words, 2000);
        fade = new Rec(true);
        Hud.draw(fade, mapState(3, false, 4), ui, words, 2100);
        expect("fading old mirrored map keeps its icons flipped", fade.flips.contains("i-shop flipped"), true);
        Rec after = new Rec(true);
        Hud.draw(after, mapState(3, false, 4), ui, words, 4000);
        expect("new map, not mirrored: not flipped", after.flips.contains("i-treasureroom") && !after.flips.contains("i-treasureroom flipped")
                && !after.flips.contains("i-shop flipped"), true);
    }

    static Json.J mapState(int stage, boolean mirrored, int type) {
        return Json.parse("{\"inRun\":true,\"players\":[{\"type\":0,\"name\":\"Isaac\",\"health\":{\"hidden\":true},\"trinkets\":[],\"pockets\":[],\"actives\":[],\"items\":[]}],"
                + "\"run\":{},\"floor\":{\"stage\":" + stage + ",\"stageType\":4},\"death\":{\"gameOver\":false},\"room\":{\"pedestals\":[]},"
                + "\"map\":{\"hidden\":false,\"mirrored\":" + mirrored + ",\"width\":13,\"current\":45,\"rooms\":"
                + "[{\"index\":45,\"shape\":1,\"type\":" + type + ",\"visited\":true,\"clear\":true,\"display\":5}]}}");
    }

    public static void main(String[] a) throws Exception {
        // ---- T117: a boss challenge room (type 11, subtype 1) has the bloody sword
        expect("type 11 with subtype 1 is the boss challenge icon", TabMap.icon(11, 1), "bossambushroom");
        expect("type 11 alone is the plain challenge icon", TabMap.icon(11, 0), "ambushroom");
        expect("type 17 is unchanged", TabMap.icon(17, 0), "bossambushroom");
        expect("a subtype on another type changes nothing", TabMap.icon(5, 1), "boss");
        // ---- T116: on Downpour and Dross the normal room of subtype 34 holds the mirror
        for (int stage = 1; stage <= 2; stage++)
            for (int type = 4; type <= 5; type++)
                expect("type 1 sub 34, stage " + stage + " type " + type + ": the mirror icon",
                        TabMap.icon(1, 34, floor(stage, type)), "mirrorroom");
        expect("type 4 sub 34 there keeps the treasure icon", TabMap.icon(4, 34, floor(2, 4)), "treasureroom");
        expect("another subtype there has no icon", String.valueOf(TabMap.icon(1, 0, floor(2, 4))), "null");
        for (int[] f : new int[][]{{2, 0}, {2, 1}, {3, 4}, {4, 5}, {6, 4}, {8, 5}})
            expect("type 1 sub 34, stage " + f[0] + " type " + f[1] + ": no icon",
                    String.valueOf(TabMap.icon(1, 34, floor(f[0], f[1]))), "null");
        // ---- zoom
        expect("fits at 3x when 80% of the slot allows", MapMarks.fitZoom(56, 63, 7, 6, 0.8f), 6f);
        expect("a whole number from 1 up", MapMarks.fitZoom(12, 12, 7, 6, 0.8f), 1f);
        expect("a fraction below 1", Math.abs(MapMarks.fitZoom(12, 12, 26, 22, 0.8f) - 9.6f / 26) < 1e-5, true);

        // ---- drawing: where every mark goes, for every shape, zoom, count and bundle
        int drawn = 0;
        for (boolean icons : new boolean[]{true, false})
            for (int shape = 1; shape <= 12; shape++)
                for (int ms : new int[]{3, 4, 5, 6, 7})
                    for (boolean mirrored : new boolean[]{false, true})
                        for (boolean typeIcon : new boolean[]{false, true})
                            for (int items = 0; items <= 8; items += (items < 3 ? 1 : 5))
                                for (int kinds = 0; kinds <= 10; kinds += (kinds < 5 ? 1 : 5)) {
                                    Rec p = new Rec(icons);
                                    Json.J l = left(items, kinds, items > 1);
                                    float rx = 40, ry = 30;
                                    boolean did = MapMarks.draw(p, l, typeIcon ? "i-treasureroom" : null, rx, ry, ms, shape, mirrored);
                                    int n = items + kinds;
                                    if (n == 0) { expect("nothing left: not drawn and nothing drawn", did || !p.boxes.isEmpty(), false); continue; }
                                    drawn++;
                                    String what = String.format("shape %d ms %d mirror %b icons %b items %d kinds %d", shape, ms, mirrored, icons, items, kinds);
                                    if (typeIcon) { // the icon as drawn with nothing left, plus one badge
                                        float[] ir = MapMarks.iconRect(new int[]{1, 1, 8, 8}, rx, ry, ms, shape);
                                        expect(what + ": icon and one badge", p.calls.toString(), "[part i-treasureroom, badge]");
                                        expect("  icon unmoved", Arrays.toString(p.boxes.get(0)), Arrays.toString(new float[]{ir[0], ir[1], ir[2], ir[3]}));
                                        continue;
                                    }
                                    List<MapMarks.Mark> marks = MapMarks.marks(p, l);
                                    List<MapMarks.Put> puts = MapMarks.place(MapMarks.boundsOf(marks), pictures(marks), rx, ry, ms, shape, mirrored);
                                    expect(what + ": marks shown", puts.size(), Math.min(marks.size(), shape >= 9 ? 3 : 4));
                                    expect(what + ": no plus", p.calls.contains("plus"), false);
                                    Set<String> used = new HashSet<>();
                                    int at = 0;
                                    for (int i = 0; i < puts.size(); i++) {
                                        MapMarks.Put u = puts.get(i);
                                        expect(what + ": marks in their order", u.mark, i);
                                        used.add(Arrays.toString(u.slot));
                                        if (!icons) continue; // plain marks drawn in code are many boxes: checked with the bundle's icons
                                        float[] b = p.boxes.get(at++);
                                        expect(what + ": mark " + u.mark + " centred where place() says", Math.abs(b[0] + b[2] / 2 - u.cx) <= 1 && Math.abs(b[1] + b[3] / 2 - u.cy) <= 1, true);
                                        expect(what + ": mark " + u.mark + " inside the room's outline", inRoom(b, rx, ry, ms, shape, mirrored), true);
                                    }
                                    expect(what + ": one mark to a space", used.size(), puts.size());
                                }
        expect("drawn rooms checked", drawn > 1000, true);

        placements();

        Rec one = new Rec(true);
        MapMarks.draw(one, Json.parse("{\"coins\":3}"), null, 100, 100, 7, 1, false);
        expect("one mark, no icon, 1x1 room at zoom 7: centred, 7 x 8 at 8x",
                Arrays.toString(one.boxes.get(0)), Arrays.toString(new float[]{100 + 63 - 28, 100 + 56 - 32, 56, 64}));
        Rec withIcon = new Rec(true);
        MapMarks.draw(withIcon, Json.parse("{\"items\":[{\"id\":118}]}"), "i-treasureroom", 100, 100, 7, 1, false);
        expect("treasure icon and an item: the icon and one badge, no item picture", withIcon.calls.toString(), "[part i-treasureroom, badge]");
        Json.J many = Json.parse("{\"chests\":1,\"coins\":3,\"keys\":1,\"hearts\":2,\"bombs\":1}");
        Rec five = new Rec(true);
        MapMarks.draw(five, many, null, 100, 100, 7, 1, false);
        expect("five kinds in a 1x1: the first four in the game's order, no plus", five.calls.toString(), "[part ic-heart-1, part ic-chest-4, part ic-key-0, part ic-bomb-0]");
        Rec fiveL = new Rec(true);
        MapMarks.draw(fiveL, many, null, 100, 100, 7, 9, false);
        expect("five kinds in an L: three", fiveL.calls.toString(), "[part ic-heart-1, part ic-chest-4, part ic-key-0]");
        Rec order = new Rec(true);
        List<MapMarks.Mark> all = MapMarks.marks(order, Json.parse("{\"machines\":2,\"beggars\":1,\"batteries\":1,\"coins\":1,\"bombs\":1,\"keys\":1,"
                + "\"pills\":1,\"cards\":1,\"chests\":1,\"trinkets\":1,\"items\":[{\"id\":118}],\"hearts\":1}"));
        List<String> names = new ArrayList<>();
        for (MapMarks.Mark m : all) names.add(m.region != null ? m.region : "item");
        expect("the game's order", names.toString(), "[ic-heart-1, item, ic-trinket-0, ic-chest-4, ic-card-0, ic-pill-0, ic-key-0, ic-bomb-0, ic-coin-0, ic-battery-0, ic-beggar-0, ic-slot-2]");
        Rec noArt = new Rec(false);
        MapMarks.draw(noArt, Json.parse("{\"machines\":1}"), null, 100, 100, 7, 1, false);
        expect("a kind the bundle has no icon for: a plain mark drawn in code, no sprite", noArt.calls.stream().allMatch(c -> c.equals("ink")) && !noArt.calls.isEmpty(), true);
        Rec slotArt = new Rec(true);
        MapMarks.draw(slotArt, Json.parse("{\"machines\":1}"), null, 100, 100, 7, 1, false);
        expect("machines are the minimap's slot machine", slotArt.calls.toString(), "[part ic-slot-2]");
        Rec beggar = new Rec(true);
        MapMarks.draw(beggar, Json.parse("{\"machines\":1,\"beggars\":1}"), null, 100, 100, 7, 1, false);
        expect("a beggar alone is the beggar face, no slot machine", beggar.calls.toString(), "[part ic-beggar-0]");
        Rec both = new Rec(true);
        MapMarks.draw(both, Json.parse("{\"machines\":2,\"beggars\":1}"), null, 100, 100, 7, 1, false);
        expect("a machine and a beggar show both, the beggar first", both.calls.toString(), "[part ic-beggar-0, part ic-slot-2]");
        Rec blind = new Rec(true);
        MapMarks.draw(blind, Json.parse("{\"items\":[{\"blind\":true}]}"), null, 100, 100, 7, 1, false);
        expect("a blind item is the question mark", blind.calls.toString(), "[part c_question]");
        Rec unknown = new Rec(true);
        MapMarks.draw(unknown, Json.parse("{\"items\":[{\"id\":33,\"known\":false}]}"), null, 100, 100, 7, 1, false);
        expect("an item the save doesn't know still shows its picture", unknown.calls.toString(), "[picture items/33]");
        Rec noPicture = new Rec(true);
        MapMarks.draw(noPicture, Json.parse("{\"items\":[{\"id\":9999}]}"), null, 100, 100, 7, 1, false);
        expect("an item without a picture is the question mark", noPicture.calls.toString(), "[part c_question]");
        expect("an empty left draws nothing", MapMarks.draw(new Rec(true), Json.parse("{}"), "i-shop", 0, 0, 3, 1, false), false);

        specialRooms();
        newIcons();

        // ---- the ring round the whole group (T42, T145): 3 pixels past the rooms' own outline, outside corners stepped by two
        expect("ring: a 1x1 room", ringWrong("[{\"index\":0,\"shape\":1}]", 1, 1, false), 0);
        expect("ring: two rooms side by side", ringWrong("[{\"index\":0,\"shape\":1},{\"index\":1,\"shape\":1}]", 2, 1, false), 0);
        for (int shape = 1; shape <= 12; shape++)
            for (boolean mirrored : new boolean[]{false, true}) {
                int idx = shape == 9 ? 1 : 0;
                expect("ring: shape " + shape + " mirrored " + mirrored,
                        ringWrong("[{\"index\":" + idx + ",\"shape\":" + shape + "}]", MapMarks.cellsW(shape), MapMarks.cellsH(shape), mirrored), 0);
            }

        // ---- Tint: a room picture's black, light and shade tones become the outline, fill and shade (T42)
        int[] sprite = {0xFF000000, 0xFF404040, 0xFF646464, 0, 0xFF1D1D1C, 0xFF2A2923};
        int[] tinted = Tint.map(sprite, 0xFF3C3634, 0xFFC3B6DA, 0xFF7C748B);
        expect("Tint: black becomes the outline", tinted[0], 0xFF3C3634);
        expect("Tint: the darker tone becomes the shade", tinted[1], 0xFF7C748B);
        expect("Tint: the lighter tone becomes the fill", tinted[2], 0xFFC3B6DA);
        expect("Tint: see-through stays see-through", tinted[3], 0);
        int[] dark = Tint.map(new int[]{0xFF1D1D1C, 0xFF2A2923}, 0xFF3C3634, 0xFFC3B6DA, 0xFF7C748B);
        expect("Tint: a sprite of two near-black tones (an unvisited room) is told apart too", dark[0] == 0xFF7C748B && dark[1] == 0xFFC3B6DA, true);
        expect("Tint: one tone is all fill", Tint.map(new int[]{0xFF646464, 0xFF646464}, 1, 0xFFC3B6DA, 2)[1], 0xFFC3B6DA);
        expect("Style.scale keeps alpha and scales rgb", Style.scale(0xFFC3B6DA, 0.63f), 0xFF7B7389);

        // ---- the whole Map tab through Hud.draw
        String rooms = "[{\"index\":45,\"shape\":1,\"type\":4,\"visited\":true,\"clear\":true,\"display\":5,\"left\":{\"items\":[{\"id\":118}],\"coins\":3}},"
                + "{\"index\":46,\"shape\":1,\"type\":1,\"visited\":true,\"clear\":true,\"display\":1},"
                + "{\"index\":32,\"shape\":9,\"type\":1,\"visited\":true,\"clear\":true,\"display\":1,\"left\":{\"keys\":1,\"machines\":1,\"hearts\":1}}]";
        for (boolean mirrored : new boolean[]{false, true}) {
            String st = "{\"inRun\":true,\"players\":[{\"type\":0,\"name\":\"Isaac\",\"health\":{\"hidden\":true},\"trinkets\":[],\"pockets\":[],\"actives\":[],\"items\":[]}],"
                    + "\"run\":{},\"floor\":{},\"death\":{\"gameOver\":false},\"room\":{\"pedestals\":[]},"
                    + "\"map\":{\"hidden\":false,\"mirrored\":" + mirrored + ",\"width\":13,\"current\":45,\"rooms\":" + rooms + "}}";
            Rec p = new Rec(true);
            Ui ui = new Ui();
            ui.tab = "map";
            ui.firstDone = true;
            try {
                Hud.draw(p, Json.parse(st), ui, new Words(new HashMap<>(), Json.J.NONE), 1000);
                expect("Map tab with marks draws (mirrored " + mirrored + ")", p.calls.contains("part i-treasureroom") && !p.calls.contains("picture items/118"), true);
                expect("  the machine is the slot machine icon", p.calls.contains("part ic-slot-2"), true);
            } catch (RuntimeException e) {
                e.printStackTrace();
                expect("Map tab with marks draws (mirrored " + mirrored + ")", e.toString(), "no exception");
            }
        }

        looks();
        overlaps();
        mirroredIcons();

        if (a.length > 0) { art(new java.io.File(a[0])); icons55(new java.io.File(a[0])); }
        System.out.println(checks + " checks, " + failures + " failed");
        if (failures > 0) System.exit(1);
    }
}
