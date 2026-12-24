package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks the marks on the Map tab's rooms (MapMarks, docs/leftovers.md section 2.4) off the
 * device, with no art bundle: the slot rectangles for every room shape (mirrored or not), what
 * fill() puts in them, the zoom, and that drawing a room's marks for every shape, zoom,
 * number of marks and look of the bundle puts every pixel inside one of the room's slots
 * (inside the room's box, and never in the cell an L shape lacks). It also draws a whole
 * Map tab with marks through Hud.draw, to see that rooms() calls it and breaks nothing.
 *
 * It can't show how the marks look: that is Render's job, with the art bundle.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.MapMarksCheck [art bundle]
 *
 * Given the art bundle, it also checks every slot against the real room pictures' pixels.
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
                "i-slot", "i-beggar", "i-chest", "i-trinket", "i-card", "i-pill", "i-heart", "i-battery", "i-key", "i-bomb", "i-coin"));

        int[] typeBounds; // bounds of the room-type icons i-boss, i-shop and i-treasureroom, when set

        Rec(boolean haveIcons) { this.haveIcons = haveIcons; }

        @Override public int[] regionBounds(String r) {
            if (typeBounds != null && (r.equals("i-boss") || r.equals("i-shop") || r.equals("i-treasureroom"))) return typeBounds;
            if (r.equals("c_question")) return new int[]{3, 0, 10, 16};
            if (r.startsWith("i-") && pickupIcons.contains(r)) return haveIcons ? new int[]{1, 1, 7, 6} : null;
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

    /** How many game pixels TabMap.ring draws for a group of rooms (a JSON list of {index, shape}) on a floor 13 wide. */
    static int ringPixels(String rooms, int cols, int rows, boolean mirrored) {
        int[] total = {0};
        Rec p = new Rec(true) {
            @Override public void rect(float x, float y, float w, float h, int argb) {
                if (argb == Style.MAP_OUTLINE) total[0] += Math.round(w) * Math.round(h);
            }
        };
        TabMap.ring(p, Json.parse(rooms).items(), 13, 0, 0, cols, rows, mirrored, 0, 0, 1);
        return total[0];
    }

    static boolean inside(float[] b, float[] s) {
        float e = 0.001f;
        return b[0] >= s[0] - e && b[1] >= s[1] - e && b[0] + b[2] <= s[0] + s[2] + e && b[1] + b[3] <= s[1] + s[3] + e;
    }

    static Json.J left(int items, int kinds, boolean blindFirst) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        for (int i = 0; i < items; i++) sb.append(i > 0 ? "," : "").append(blindFirst && i == 0 ? "{\"blind\":true}" : "{\"id\":" + (100 + i) + "}");
        sb.append("]");
        for (int k = 0; k < kinds; k++) sb.append(",\"").append(MapMarks.KINDS[k]).append("\":").append(k + 1);
        return Json.parse(sb.append("}").toString());
    }

    /** With the art bundle: every slot of every shape lies on the room picture's lit pixels, not on its black outline. */
    static void interiors(java.io.File art) throws Exception {
        Json.J regions = Json.parse(new String(java.nio.file.Files.readAllBytes(new java.io.File(art, "regions.json").toPath()), "UTF-8"));
        java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.File(art, "sheets/map.png"));
        int rooms = 0;
        for (String look : new String[]{"v", "u", "c"})
            for (int shape = 1; shape <= 12; shape++)
                for (boolean mirrored : new boolean[]{false, true}) {
                    int drawn = mirrored ? MapMarks.mirrorShape(shape) : shape;
                    Json.J r = regions.get("m-" + look + drawn);
                    if (!r.exists()) { expect("room picture m-" + look + drawn, "missing", "there"); continue; }
                    int ox = r.at(1).integer(), oy = r.at(2).integer(), w = r.at(3).integer(), h = r.at(4).integer();
                    rooms++;
                    for (float[] s : MapMarks.slots(0, 0, 1, shape, mirrored)) {
                        int bad = 0;
                        for (int y = (int) Math.floor(s[1]); y < Math.ceil(s[1] + s[3]); y++)
                            for (int x = (int) Math.floor(s[0]); x < Math.ceil(s[0] + s[2]); x++) {
                                // the lit fill's last pixel in a corner is cut (the picture's chamfer): a slot may end on it
                                boolean corner = (x == (int) Math.floor(s[0]) || x == (int) Math.ceil(s[0] + s[2]) - 1) && (y == (int) Math.floor(s[1]) || y == (int) Math.ceil(s[1] + s[3]) - 1);
                                int px = x < w && y < h ? img.getRGB(ox + x, oy + y) : 0;
                                if (!corner && ((px >>> 24) == 0 || (px & 0xFF) == 0)) bad++; // see-through or the black outline
                            }
                        expect(String.format("m-%s%d (shape %d%s): slot %s on lit pixels", look, drawn, shape, mirrored ? " mirrored" : "", Arrays.toString(s)), bad, 0);
                    }
                }
        expect("room pictures measured", rooms, 72);
        // the marks themselves (a plain 7 x 6 icon and a big item picture), alone and in twos and threes, never lie on a room's black
        // outline or its see-through corners (the four corner pixels of a mark's box may: the art there is mostly empty)
        int marksOn = 0;
        for (int shape = 1; shape <= 12; shape++)
            for (boolean mirrored : new boolean[]{false, true}) {
                int drawn = mirrored ? MapMarks.mirrorShape(shape) : shape;
                Json.J r = regions.get("m-v" + drawn);
                int ox = r.at(1).integer(), oy = r.at(2).integer(), w = r.at(3).integer(), h = r.at(4).integer();
                for (int[] size : new int[][]{{1, 1, 7, 6}, {2, 3, 26, 22}})
                    for (int count = 1; count <= 6; count++)
                        for (int ms : new int[]{3, 4, 6, 9, 14}) {
                            int[][] b = new int[count][];
                            Arrays.fill(b, size);
                            for (MapMarks.Put u : MapMarks.place(b, 0, 0, ms, shape, mirrored)) {
                                if (u.mark < 0) continue;
                                float bw = size[2] * u.z, bh = size[3] * u.z;
                                int x0 = (int) Math.floor(u.x / ms), x1 = (int) Math.ceil((u.x + bw) / ms) - 1, y0 = (int) Math.floor(u.y / ms), y1 = (int) Math.ceil((u.y + bh) / ms) - 1;
                                int bad = 0;
                                for (int y = y0; y <= y1; y++)
                                    for (int x = x0; x <= x1; x++) {
                                        if ((x == x0 || x == x1) && (y == y0 || y == y1)) continue;
                                        int px = x >= 0 && y >= 0 && x < w && y < h ? img.getRGB(ox + x, oy + y) : 0;
                                        if ((px >>> 24) == 0 || (px & 0xFFFFFF) == 0) bad++;
                                    }
                                marksOn++;
                                expect(String.format("shape %d%s, %d x %d marks, %d, ms %d: mark %d on lit pixels", shape, mirrored ? " mirrored" : "", size[2], size[3], count, ms, u.mark), bad, 0);
                            }
                        }
            }
        expect("marks measured on the room pictures", marksOn > 1000, true);
        // a 1x1 room's badge, at any zoom, lies on lit pixels of the room (game pixels: ms 1)
        for (String look : new String[]{"v", "u", "c"}) {
            Json.J r = regions.get("m-" + look + "1");
            int ox = r.at(1).integer(), oy = r.at(2).integer();
            for (int ms = 3; ms <= 14; ms++)
                for (int[] ib : new int[][]{{2, 2, 9, 8}, {3, 2, 7, 8}, {3, 3, 7, 6}, {2, 2, 9, 9}}) {
                    float[] bd = MapMarks.badge(0, 0, ms, 1, false, MapMarks.iconRect(ib, 0, 0, ms, 1));
                    int bad = 0;
                    for (int y = (int) (bd[1] / ms); y < (bd[1] + bd[3]) / ms; y++)
                        for (int x = (int) (bd[0] / ms); x < (bd[0] + bd[2]) / ms; x++) {
                            int px = img.getRGB(ox + x, oy + y);
                            if ((px >>> 24) == 0 || (px & 0xFFFFFF) == 0) bad++;
                        }
                    expect("badge of a 1x1 room (m-" + look + "1, ms " + ms + ") on lit pixels", bad, 0);
                }
        }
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

    /** The pixels of a room picture (m-v<drawn>) that are neither see-through nor the black outline: the space between the outlines. */
    static boolean between(java.awt.image.BufferedImage img, int ox, int oy, int w, int h, int x, int y) {
        if (x < 0 || y < 0 || x >= w || y >= h) return false;
        int px = img.getRGB(ox + x, oy + y);
        return (px >>> 24) != 0 && (px & 0xFFFFFF) != 0;
    }

    /**
     * The point the marks of a room drawn as `drawn` are meant to be centred on, measured on the real room picture: the
     * middle of the space between its black outlines (the grey shade band counts, as does the bright fill), in game pixels
     * from the room's top-left. A plain room (1 to 8): the middle of the box those pixels span. An L (9 to 12): midway
     * between the far corner of that space and its inner corner by the notch. Also {x0, x1, y0, y1} of the space (ends exclusive).
     */
    static float[] interiorCentre(Art art, int drawn) throws Exception {
        Json.J rj = art.regions.get("m-v" + drawn);
        java.awt.image.BufferedImage img = art.image("sheets/" + rj.at(0).str());
        int ox = rj.at(1).integer(), oy = rj.at(2).integer(), w = rj.at(3).integer(), h = rj.at(4).integer();
        int x0 = w, y0 = h, x1 = -1, y1 = -1;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                if (between(img, ox, oy, w, h, x, y)) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x + 1); y1 = Math.max(y1, y + 1); }
        if (drawn <= 8) return new float[]{(x0 + x1) / 2f, (y0 + y1) / 2f, x0, x1, y0, y1};
        int nx = drawn == 10 || drawn == 12 ? 1 : 0, ny = drawn == 11 || drawn == 12 ? 1 : 0; // the notch's cell
        int sx = 8 * nx + 3, sy = 7 * ny + 3; // a column and a row through the notch's cell
        int ix = nx == 0 ? w : 0, iy = ny == 0 ? h : 0;
        for (int x = 0; x < w; x++) if (between(img, ox, oy, w, h, x, sy)) { if (nx == 0) ix = Math.min(ix, x); else ix = Math.max(ix, x + 1); }
        for (int y = 0; y < h; y++) if (between(img, ox, oy, w, h, sx, y)) { if (ny == 0) iy = Math.min(iy, y); else iy = Math.max(iy, y + 1); }
        float ex = nx == 0 ? x1 : x0, ey = ny == 0 ? y1 : y0;
        return new float[]{(ex + ix) / 2f, (ey + iy) / 2f, x0, x1, y0, y1};
    }

    /** The space between the outlines of one cell of a room drawn as `drawn` (cell cx, cy), measured: {x from, x to, y from, y to}, ends exclusive. */
    static int[] cellInterior(Art art, int drawn, int cx, int cy) throws Exception {
        Json.J rj = art.regions.get("m-v" + drawn);
        java.awt.image.BufferedImage img = art.image("sheets/" + rj.at(0).str());
        int ox = rj.at(1).integer(), oy = rj.at(2).integer(), w = rj.at(3).integer(), h = rj.at(4).integer();
        int x0 = w, y0 = h, x1 = -1, y1 = -1;
        for (int y = 7 * cy; y < 7 * cy + 7; y++)
            for (int x = 8 * cx; x < 8 * cx + 8; x++)
                if (between(img, ox, oy, w, h, x, y)) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x + 1); y1 = Math.max(y1, y + 1); }
        return new int[]{x0, x1, y0, y1};
    }

    /**
     * With the art bundle: where each mark's visible pixels really lie (measured on the real sheets, every item
     * picture and every kind of minimap icon, every room shape mirrored or not, at the map's zoom steps) against
     * the point the rules give it (Put.cx, cy: the space between the outlines' centre, a grid cell's, a slot's, an L's elbow),
     * never more than half a game pixel off; and a lone mark's visible centre against the middle of the space between the room
     * picture's black outlines, measured on that picture (shade band included), also within half a game pixel. And the slots
     * themselves against that picture: a plain or 2x2 room's slots are centred on it, each cell's slot of an L on its cell's
     * space between the outlines, and an L's lone-mark point on its measured elbow.
     */
    static void centres(java.io.File dir) throws Exception {
        Art art = new Art(dir);
        List<Json.J> lefts = new ArrayList<>();
        for (int id = 1; id <= 732; id++)
            if (art.pictureBounds("items", id) != null) lefts.add(Json.parse("{\"items\":[{\"id\":" + id + "}]}"));
        for (String k : MapMarks.KINDS) lefts.add(Json.parse("{\"" + k + "\":1}"));
        lefts.add(Json.parse("{\"items\":[{\"blind\":true}]}"));
        int measured = 0, lone = 0;
        double worst = 0, worstLone = 0;
        for (int shape = 1; shape <= 12; shape++)
            for (boolean mirrored : new boolean[]{false, true}) {
                float[] target = interiorCentre(art, mirrored ? MapMarks.mirrorShape(shape) : shape);
                for (int ms : new int[]{3, 4, 6, 7, 9, 10, 14})
                    for (Json.J l : lefts) {
                        List<MapMarks.Mark> marks = MapMarks.marks(art, l);
                        // alone, and with a neighbour or two of other sizes (a grid, two over one, an L's slots)
                        for (int extra = 0; extra < 3; extra++) {
                            if (extra > 0 && lefts.indexOf(l) % 25 != 0) continue;
                            List<MapMarks.Mark> all = new ArrayList<>(marks);
                            for (int e = 0; e < extra; e++) all.addAll(MapMarks.marks(art, Json.parse(e == 0 ? "{\"chests\":1}" : "{\"items\":[{\"id\":118}]}")));
                            for (MapMarks.Put u : MapMarks.place(MapMarks.boundsOf(all), 40, 30, ms, shape, mirrored)) {
                                if (u.mark < 0) continue;
                                MapMarks.Mark m = all.get(u.mark);
                                Rec r = new Rec(true);
                                m.draw(r, u.x, u.y, u.z);
                                float[] box = r.boxes.get(0);
                                int[] v = art.drawnVisible(m);
                                double cx = box[0] + (v[0] + v[2] / 2.0) * u.z, cy = box[1] + (v[1] + v[3] / 2.0) * u.z;
                                double off = Math.max(Math.abs(cx - u.cx), Math.abs(cy - u.cy)) / ms;
                                worst = Math.max(worst, off);
                                measured++;
                                if (off > 0.5)
                                    expect(String.format("shape %d%s ms %d, %d marks, mark %d (%s): visible pixels %.2f game pixels off the rule's point", shape, mirrored ? " mirrored" : "", ms, all.size(), u.mark,
                                            m.region != null ? m.region : "item " + m.item, off), true, false);
                                if (all.size() == 1) { // a lone mark: against the middle between the room picture's outlines
                                    double o2 = Math.max(Math.abs(cx - (40 + target[0] * ms)), Math.abs(cy - (30 + target[1] * ms))) / ms;
                                    worstLone = Math.max(worstLone, o2);
                                    lone++;
                                    if (o2 > 0.5)
                                        expect(String.format("shape %d%s ms %d, lone mark (%s): visible centre %.2f game pixels off the middle between the outlines", shape, mirrored ? " mirrored" : "", ms,
                                                m.region != null ? m.region : "item " + m.item, o2), true, false);
                                }
                            }
                        }
                    }
            }
        expect("marks measured on the real art", measured > 50000, true);
        expect("lone marks measured against the room pictures", lone > 20000, true);
        expect("worst visible-pixel offset from the rule's point is under half a game pixel", worst <= 0.5, true);
        expect("worst lone mark's offset from the middle between the outlines is under half a game pixel", worstLone <= 0.5, true);
        System.out.printf("worst offsets: %.3f game pixels from the rule's point (%d marks), %.3f from the middle between the outlines (%d lone marks)%n", worst, measured, worstLone, lone);
        // the layout's own points against the room pictures
        for (int shape = 1; shape <= 12; shape++)
            for (boolean mirrored : new boolean[]{false, true}) {
                int drawn = mirrored ? MapMarks.mirrorShape(shape) : shape;
                String what = "shape " + shape + (mirrored ? " mirrored" : "");
                float[] t = interiorCentre(art, drawn);
                MapMarks.Put u = MapMarks.place(new int[][]{{1, 1, 7, 6}}, 0, 0, 1, shape, mirrored).get(0);
                expect(String.format("%s: the lone mark's point (%.2f, %.2f) at the middle between the outlines (%.2f, %.2f)", what, u.cx, u.cy, t[0], t[1]),
                        Math.abs(u.cx - t[0]) < 0.001 && Math.abs(u.cy - t[1]) < 0.001, true);
                if (shape <= 8) {
                    int[] lit = MapMarks.INTERIOR[shape];
                    expect(what + ": the interior box is the space between the outlines", Arrays.toString(new float[]{lit[0], lit[1], lit[2], lit[3]}), Arrays.toString(new float[]{t[2], t[3], t[4], t[5]}));
                    float[][] sl = MapMarks.slots(0, 0, 1, shape, mirrored);
                    float lx = 99, hx = -1, ly = 99, hy = -1;
                    for (float[] q : sl) { lx = Math.min(lx, q[0]); hx = Math.max(hx, q[0] + q[2]); ly = Math.min(ly, q[1]); hy = Math.max(hy, q[1] + q[3]); }
                    expect(what + ": the slots' middle is the middle between the outlines", Math.abs((lx + hx) / 2 - t[0]) < 0.001 && Math.abs((ly + hy) / 2 - t[1]) < 0.001, true);
                }
                if (shape >= 8) { // each cell's slot is flush to the outline on every side that has one: the pixel beyond it is black, or lies in a neighbouring cell
                    Json.J rj = art.regions.get("m-v" + drawn);
                    java.awt.image.BufferedImage img = art.image("sheets/" + rj.at(0).str());
                    int ox = rj.at(1).integer(), oy = rj.at(2).integer(), w = rj.at(3).integer(), h = rj.at(4).integer();
                    for (float[] q : MapMarks.slots(0, 0, 1, shape, mirrored)) {
                        int cx = q[0] >= 8 ? 1 : 0, cy = q[1] >= 7 ? 1 : 0, x0 = (int) q[0], x1 = (int) (q[0] + q[2]), y0 = (int) q[1], y1 = (int) (q[1] + q[3]);
                        int[][] sides = {{x0 - 1, (y0 + y1) / 2, -1, 0}, {x1, (y0 + y1) / 2, 1, 0}, {(x0 + x1) / 2, y0 - 1, 0, -1}, {(x0 + x1) / 2, y1, 0, 1}};
                        for (int[] sd : sides) {
                            boolean black = !between(img, ox, oy, w, h, sd[0], sd[1]), neighbour = false;
                            for (int[] c : TabMap.CELLS[drawn]) if (c[0] == cx + sd[2] && c[1] == cy + sd[3]) neighbour = true;
                            expect(what + ": slot " + Arrays.toString(q) + " is flush to the outline on its side " + Arrays.toString(sd), black || neighbour, true);
                            expect(what + ": slot " + Arrays.toString(q) + " side " + Arrays.toString(sd) + " starts on pixels between the outlines", between(img, ox, oy, w, h, sd[0] - sd[2], sd[1] - sd[3]), true);
                        }
                    }
                }
            }
    }

    /**
     * Basement II as the Thor sent it (Dec 5 2026): the L missing its top-left (index 59, shape 9)
     * and the L missing its bottom-right (47, shape 12) share a cell if the index is taken as the box's
     * top-left for both. No two rooms may cover one cell, and the L must sit over rooms 84 and 85.
     */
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

    /** Leftovers never shrink or move a type icon: icon and badge, for every shape, zoom and mirror. */
    static void specialRooms() {
        String[] names = {"boss", "shop", "treasure"};
        String[] icons = {"i-boss", "i-shop", "i-treasureroom"};
        int[][] iconBounds = {{2, 2, 9, 8}, {3, 2, 7, 8}, {3, 3, 7, 6}};
        for (int n = 0; n < 3; n++)
            for (int shape = 1; shape <= 12; shape++)
                for (int ms = 3; ms <= 14; ms++)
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
                        float[] lit = null;
                        for (float[] s : MapMarks.slots(rx, ry, ms, shape, mirrored)) if (inside(bd, s)) lit = s;
                        if (lit == null && shape == 1) lit = new float[0]; // the lit pixel past the slot, checked on the art below
                        expect(what + ": badge inside a lit slot of the room", lit != null, true);
                        expect(what + ": badge 1 or 2 game pixels, under a third of a cell", bd[2] == bd[3] && (bd[2] == ms || bd[2] == 2 * ms) && bd[2] <= 3 * ms, true);
                        boolean hit = bd[0] < ir[0] + ir[2] && bd[0] + bd[2] > ir[0] && bd[1] < ir[1] + ir[3] && bd[1] + bd[3] > ir[1];
                        if (shape != 2 && shape != 3) expect(what + ": badge clear of the icon", hit, false); // thin rooms: the icon itself fills the lit part
                    }
        // a room with leftovers and no icon keeps the marks layout (a type icon that isn't showing is none)
        Rec ord = new Rec(true);
        MapMarks.draw(ord, Json.parse("{\"chests\":1,\"coins\":3}"), null, 100, 100, 14, 1, false);
        expect("no icon, two marks: two slots as before", ord.calls.toString(), "[part i-chest, part i-coin]");
        expect("  the first in the top-left slot", ord.boxes.get(0)[0] < 100 + 63 && ord.boxes.get(0)[1] < 100 + 63, true);
    }

    /** Whether box b (screen) lies in the lit area of a room drawn as `shape` (mirrored when the map is): the lit box, or an L's lit cells and the corner between them. */
    static boolean litArea(float[] b, float rx, float ry, int ms, int shape, boolean mirrored, int n) {
        if (shape <= 8) {
            int[] lit = MapMarks.INTERIOR[shape];
            return inside(b, new float[]{rx + lit[0] * ms, ry + lit[2] * ms, (lit[1] - lit[0]) * ms, (lit[3] - lit[2]) * ms});
        }
        for (float[] s : MapMarks.slots(rx, ry, ms, shape, mirrored)) if (inside(b, s)) return true;
        if (n != 1) return false;
        // a lone mark sits between the cells, midway between the corners: inside the L's box (outline excluded) and clear of its notch
        int d = mirrored ? MapMarks.mirrorShape(shape) : shape;
        float nx = d == 10 || d == 12 ? 8 : 0, ny = d == 11 || d == 12 ? 7 : 0; // the notch cell's top-left
        float[] notch = {rx + nx * ms, ry + ny * ms, 9 * ms, 8 * ms};
        boolean clear = b[0] + b[2] <= notch[0] + 0.001f || b[0] >= notch[0] + notch[2] - 0.001f || b[1] + b[3] <= notch[1] + 0.001f || b[1] >= notch[1] + notch[3] - 0.001f;
        return clear && inside(b, new float[]{rx + ms, ry + ms, 15 * ms, 13 * ms}); // the shade band along the edges is lit too
    }

    /** The numbers Sean's picks name (T43), with the marks of a plain pickup icon (7 x 6 pixels), at map zoom 6. */
    static void placements() {
        int ms = 6;
        int[][] icon = {{1, 1, 7, 6}};
        // one mark: centred between the outlines, at a type icon's size (4x at map zoom 6), a 2x2 room's 62% of its lit area (6x)
        float[][] one = {{1, 4.5f, 4f, 4}, {4, 4.5f, 7.5f, 4}, {6, 8.5f, 4f, 4}, {8, 8.5f, 7.5f, 6}};
        for (float[] o : one) {
            MapMarks.Put u = MapMarks.place(icon, 0, 0, ms, (int) o[0], false).get(0);
            expect("one mark, shape " + (int) o[0] + ": centre at game pixel " + o[1] + ", " + o[2], u.cx == o[1] * ms && u.cy == o[2] * ms, true);
            expect("  zoom " + (int) o[3], u.z, o[3]);
            expect("  drawn within a pixel of that centre", Math.abs(u.x + 7 * u.z / 2 - u.cx) <= 1 && Math.abs(u.y + 6 * u.z / 2 - u.cy) <= 1, true);
        }
        // the L's lone mark: midway between the outer and the inner corner of the space between the outlines (12.5, 11 for the notch top-left), turned and mirrored
        float[][] lone = {{9, 12.5f, 11f}, {10, 4.5f, 11f}, {11, 12.5f, 4f}, {12, 4.5f, 4f}};
        for (float[] o : lone) {
            float[] m = MapMarks.elbowMid((int) o[0]);
            expect("L " + (int) o[0] + ": the lone mark at game pixel " + o[1] + ", " + o[2], m[0] == o[1] && m[1] == o[2], true);
            MapMarks.Put u = MapMarks.place(icon, 0, 0, ms, (int) o[0], false).get(0);
            expect("  placed there at 4x", u.cx == o[1] * ms && u.cy == o[2] * ms && u.z == 4, true);
            MapMarks.Put mirror = MapMarks.place(icon, 0, 0, ms, (int) o[0], true).get(0);
            float[] mm = MapMarks.elbowMid(MapMarks.mirrorShape((int) o[0]));
            expect("  mirrored: the point of the shape it is drawn as", mirror.cx == mm[0] * ms && mirror.cy == mm[1] * ms, true);
        }
        // 2 or 3 in a grid: the biggest whole-number zoom with a game pixel between, centred in the lit area
        expect("two in a 1x1 room: side by side at 2x", MapMarks.place(new int[][]{icon[0], icon[0]}, 0, 0, ms, 1, false).get(0).z, 2f);
        List<MapMarks.Put> two = MapMarks.place(new int[][]{icon[0], icon[0]}, 0, 0, ms, 1, false);
        expect("  side by side: the same row, a game pixel between", two.get(0).y == two.get(1).y && two.get(1).x - (two.get(0).x + 14) == ms, true);
        expect("  centred between the outlines (game pixels 1 to 8)", (two.get(0).x + two.get(1).x + 14) / 2 == 4.5f * ms, true);
        List<MapMarks.Put> tall = MapMarks.place(new int[][]{icon[0], icon[0], icon[0]}, 0, 0, ms, 4, false);
        expect("three in a tall room: a column", tall.get(0).x == tall.get(1).x && tall.get(1).x == tall.get(2).x, true);
        expect("  a game pixel between", tall.get(1).y - (tall.get(0).y + 6 * tall.get(0).z) == ms, true);
        List<MapMarks.Put> wide = MapMarks.place(new int[][]{icon[0], icon[0], icon[0]}, 0, 0, ms, 6, false);
        expect("three in a wide room: a row", wide.get(0).y == wide.get(1).y && wide.get(1).y == wide.get(2).y, true);
        expect("  a game pixel between", wide.get(1).x - (wide.get(0).x + 7 * wide.get(0).z) == ms, true);
        List<MapMarks.Put> big = MapMarks.place(new int[][]{icon[0], icon[0], icon[0]}, 0, 0, ms, 8, false);
        expect("three in a 2x2 room: two over one", big.get(0).y == big.get(1).y && big.get(2).y > big.get(0).y, true);
        expect("  the third centred under the pair", Math.abs(big.get(2).cx - (big.get(0).cx + big.get(1).cx) / 2) < 0.01, true);
        List<MapMarks.Put> three = MapMarks.place(new int[][]{icon[0], icon[0], icon[0]}, 0, 0, ms, 1, false);
        expect("three in a 1x1 room: two over one, centred", three.get(0).y == three.get(1).y && three.get(2).y > three.get(0).y
                && Math.abs(three.get(2).cx - (three.get(0).cx + three.get(1).cx) / 2) < 0.01 && three.get(2).cx == 4.5f * ms, true);
        // three marks of different sizes in a 2x2 room are still two over one, the third centred under them, at any zoom, mirrored or not
        int[][] unequal = {{0, 0, 12, 9}, {0, 0, 7, 8}, {0, 0, 9, 12}};
        for (int z : new int[]{3, 6, 14})
            for (boolean mir : new boolean[]{false, true}) {
                List<MapMarks.Put> u3 = MapMarks.place(unequal, 0, 0, z, 8, mir);
                String w = "unequal marks in a 2x2 room, ms " + z + (mir ? " mirrored" : "");
                expect(w + ": two over one", u3.size() == 3 && u3.get(0).cy == u3.get(1).cy && u3.get(2).cy > u3.get(0).cy && u3.get(0).cx < u3.get(1).cx, true);
                expect(w + ": the third centred under the pair", Math.abs(u3.get(2).cx - (u3.get(0).cx + u3.get(1).cx) / 2) < 0.01, true);
                expect(w + ": centred in the lit box", Math.abs((u3.get(0).cx + u3.get(1).cx) / 2 - 8.5f * z) < 0.01, true);
            }
        // an L with two or more: the corner cell first, then the legs, top leg first
        int[][] elbow = {{9, 1, 1}, {10, 0, 1}, {11, 1, 0}, {12, 0, 0}}; // drawn shape, the corner cell
        for (int[] e : elbow) {
            List<MapMarks.Put> l3 = MapMarks.place(new int[][]{icon[0], icon[0], icon[0]}, 0, 0, ms, e[0], false);
            expect("L " + e[0] + ": the first mark in the corner cell", l3.get(0).cx == (8 * e[1] + 4.5f) * ms && l3.get(0).cy == (7 * e[2] + 4) * ms, true);
            expect("  then the leg above or beside first in reading order", l3.get(1).cy < l3.get(2).cy || (l3.get(1).cy == l3.get(2).cy && l3.get(1).cx < l3.get(2).cx), true);
            List<MapMarks.Put> l4 = MapMarks.place(new int[][]{icon[0], icon[0], icon[0], icon[0]}, 0, 0, ms, e[0], false);
            expect("  with four: corner, a leg, then the plus", l4.size() == 3 && l4.get(0).mark == 0 && l4.get(1).mark == 1 && l4.get(2).mark == -1, true);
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
                    "[picture items/118" + f + ", c_question" + f + ", i-coin" + f + "]");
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
        // ---- slots: where a room's marks can go (between the outlines: x 1 to 7, y 1 to 6 of a 1x1 room, shade band included, so the box's centre is the middle between the outlines)
        expect("1x1 room, ms 14: four slots inside the interior", str(MapMarks.slots(100, 200, 14, 1, false)),
                str(new float[][]{{114, 214, 49, 42}, {163, 214, 49, 42}, {114, 256, 49, 42}, {163, 256, 49, 42}}));
        expect("1x1 room, mirrored: the same", str(MapMarks.slots(100, 200, 14, 1, true)), str(MapMarks.slots(100, 200, 14, 1, false)));
        expect("2x2 room, ms 6: each in its own cell's lit part", str(MapMarks.slots(0, 0, 6, 8, false)),
                str(new float[][]{{6, 6, 42, 36}, {54, 6, 42, 36}, {6, 48, 42, 36}, {54, 48, 42, 36}}));
        expect("1x2 (tall) room: four slots of its box", MapMarks.slots(0, 0, 4, 4, false).length, 4);
        expect("2x1 (wide) room: four slots", MapMarks.slots(0, 0, 4, 6, false).length, 4);
        // L shapes lack a quadrant: 9 no top-left, 10 no top-right, 11 no bottom-left, 12 no bottom-right
        expect("shape 9 has no top-left slot", str(MapMarks.slots(0, 0, 4, 9, false)),
                str(new float[][]{{36, 4, 28, 24}, {4, 32, 28, 24}, {36, 32, 28, 24}}));
        expect("shape 10 has no top-right slot", str(MapMarks.slots(0, 0, 4, 10, false)),
                str(new float[][]{{4, 4, 28, 24}, {4, 32, 28, 24}, {36, 32, 28, 24}}));
        expect("shape 11 has no bottom-left slot", str(MapMarks.slots(0, 0, 4, 11, false)),
                str(new float[][]{{4, 4, 28, 24}, {36, 4, 28, 24}, {36, 32, 28, 24}}));
        expect("shape 12 has no bottom-right slot", str(MapMarks.slots(0, 0, 4, 12, false)),
                str(new float[][]{{4, 4, 28, 24}, {36, 4, 28, 24}, {4, 32, 28, 24}}));
        expect("mirrored shape 9 draws as 10: its empty quadrant moves to the top-right",
                str(MapMarks.slots(0, 0, 4, 9, true)), str(MapMarks.slots(0, 0, 4, 10, false)));
        expect("mirrored shape 12 draws as 11", str(MapMarks.slots(0, 0, 4, 12, true)), str(MapMarks.slots(0, 0, 4, 11, false)));
        for (int s = 1; s <= 12; s++) {
            int cells = TabMap.CELLS[s].length;
            expect("shape " + s + ": a slot for every cell of an L, else four", MapMarks.slots(0, 0, 3, s, false).length, s >= 9 ? cells : 4);
        }

        // ---- fill: what goes in the slots
        expect("icon and one mark: icon first", Arrays.toString(MapMarks.fill(4, true, 1)), "[-2, 0, -1, -1]");
        expect("no icon, five marks: three and a plus", Arrays.toString(MapMarks.fill(4, false, 5)), "[0, 1, 2, -3]");
        expect("no icon, four marks: all four", Arrays.toString(MapMarks.fill(4, false, 4)), "[0, 1, 2, 3]");
        expect("icon and three marks: all four", Arrays.toString(MapMarks.fill(4, true, 3)), "[-2, 0, 1, 2]");
        expect("icon and four marks: icon, two, a plus", Arrays.toString(MapMarks.fill(4, true, 4)), "[-2, 0, 1, -3]");
        expect("L shape, icon and two marks", Arrays.toString(MapMarks.fill(3, true, 2)), "[-2, 0, 1]");
        expect("L shape, icon and three marks", Arrays.toString(MapMarks.fill(3, true, 3)), "[-2, 0, -3]");
        expect("L shape, no icon, one mark", Arrays.toString(MapMarks.fill(3, false, 1)), "[0, -1, -1]");

        // ---- zoom
        expect("fits at 3x when 80% of the slot allows", MapMarks.fitZoom(56, 63, 7, 6, 0.8f), 6f);
        expect("a whole number from 1 up", MapMarks.fitZoom(12, 12, 7, 6, 0.8f), 1f);
        expect("a fraction below 1", Math.abs(MapMarks.fitZoom(12, 12, 26, 22, 0.8f) - 9.6f / 26) < 1e-5, true);

        // ---- the box between the outlines ends at column 8 (16, or 7 in the narrow rooms): its centre is the middle between the outlines
        for (int sh = 1; sh <= 8; sh++) {
            int[] lit = MapMarks.INTERIOR[sh];
            expect("shape " + sh + ": the box ends one column past the last lit one (7 or 15)", lit[1], MapMarks.cellsW(sh) == 2 ? 16 : sh == 3 || sh == 5 ? 7 : 8);
        }
        for (int sh = 9; sh <= 12; sh++) {
            float[][] sl = MapMarks.slots(0, 0, 1, sh, false);
            for (float[] r : sl) expect("shape " + sh + ": each cell's slot ends at column 8 or 16, rows 1 to 6 of the cell, 7 x 6",
                    (r[0] + r[2] == 8 || r[0] + r[2] == 16) && (r[1] == 1 || r[1] == 8) && r[3] == 6 && r[2] == 7, true);
        }

        // ---- drawing: where every mark goes, for every shape, zoom, count and bundle
        int drawn = 0;
        for (boolean icons : new boolean[]{true, false})
            for (int shape = 1; shape <= 12; shape++)
                for (int ms : new int[]{3, 4, 6, 9, 14})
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
                                    if (typeIcon) { // the icon as drawn with nothing left, plus one badge
                                        float[] ir = MapMarks.iconRect(new int[]{1, 1, 8, 8}, rx, ry, ms, shape);
                                        expect(String.format("shape %d ms %d mirror %b n %d: icon and one badge", shape, ms, mirrored, n),
                                                p.calls.toString(), "[part i-treasureroom, badge]");
                                        expect("  icon unmoved", Arrays.toString(p.boxes.get(0)), Arrays.toString(new float[]{ir[0], ir[1], ir[2], ir[3]}));
                                        continue;
                                    }
                                    String what = String.format("shape %d ms %d mirror %b icons %b items %d kinds %d", shape, ms, mirrored, icons, items, kinds);
                                    List<MapMarks.Put> puts = MapMarks.place(MapMarks.boundsOf(MapMarks.marks(p, l)), rx, ry, ms, shape, mirrored);
                                    float[][] slots = MapMarks.slots(rx, ry, ms, shape, mirrored);
                                    int at = 0, shown = 0;
                                    for (MapMarks.Put u : puts) {
                                        if (!icons) { shown += u.mark < 0 ? 0 : 1; continue; } // plain marks drawn in code are many boxes: checked with the bundle's icons
                                        if (u.mark < 0) { at += 4; continue; } // the "+" draws four boxes
                                        float[] b = p.boxes.get(at++);
                                        shown++;
                                        // the mark is drawn where place() says, its centre within one screen pixel of the slot's
                                        expect(what + ": mark " + u.mark + " centred in its slot (box " + Arrays.toString(b) + ")",
                                                Math.abs(b[0] + b[2] / 2 - u.cx) <= 1 && Math.abs(b[1] + b[3] / 2 - u.cy) <= 1, true);
                                        expect(what + ": mark " + u.mark + " inside the room's lit area", litArea(b, rx, ry, ms, shape, mirrored, n), true);
                                    }
                                    boolean single = n == 1, grid = !single && shape <= 8 && (n == 2 || (n == 3 && shape >= 4));
                                    int cap = slots.length, want = single || grid ? n : n <= cap ? n : cap - 1;
                                    expect(what + ": marks shown", shown, want);
                                    expect(what + ": a plus exactly when the slots run out", puts.size() - shown, !single && !grid && n > cap ? 1 : 0);
                                    if (!single && !grid) {
                                        // slot layouts: each mark in a slot of its own (the third mark of a 1x1 room is centred under the first two)
                                        Set<String> used = new HashSet<>();
                                        for (MapMarks.Put u : puts) used.add(Arrays.toString(u.slot));
                                        expect(what + ": one mark to a slot", used.size(), puts.size());
                                    }
                                }
        expect("drawn rooms checked", drawn > 1000, true);

        placements();

        // the single mark takes today's icon size, centred; a type icon forces the grid
        Rec one = new Rec(true);
        MapMarks.draw(one, Json.parse("{\"coins\":3}"), null, 100, 100, 14, 1, false);
        expect("one mark, no icon, 1x1 room: centred between the outlines (game pixel 4.5, 4) at 62% of the room (7 px wide -> 9x)",
                Arrays.toString(one.boxes.get(0)), Arrays.toString(new float[]{100 + (float) Math.floor(63 - 63 / 2f), 100 + (float) Math.floor(56 - 54 / 2f), 63, 54}));
        Rec withIcon = new Rec(true);
        MapMarks.draw(withIcon, Json.parse("{\"items\":[{\"id\":118}]}"), "i-treasureroom", 100, 100, 14, 1, false);
        expect("treasure icon and an item: the icon and one badge, no item picture", withIcon.calls.toString(), "[part i-treasureroom, badge]");
        Rec five = new Rec(true);
        MapMarks.draw(five, Json.parse("{\"chests\":1,\"coins\":3,\"keys\":1,\"hearts\":2,\"bombs\":1}"), null, 100, 100, 14, 1, false);
        expect("five kinds: three marks and a plus (two ink bars)", five.calls.toString(), "[part i-chest, part i-heart, part i-key, plus, plus, plus, plus]");
        Rec noArt = new Rec(false);
        MapMarks.draw(noArt, Json.parse("{\"machines\":1}"), null, 100, 100, 14, 1, false);
        expect("a kind the bundle has no icon for: a plain mark drawn in code, no sprite", noArt.calls.stream().allMatch(c -> c.equals("ink")) && !noArt.calls.isEmpty(), true);
        Rec slotArt = new Rec(true);
        MapMarks.draw(slotArt, Json.parse("{\"machines\":1}"), null, 100, 100, 14, 1, false);
        expect("machines are the minimap's slot machine", slotArt.calls.toString(), "[part i-slot]");
        Rec beggar = new Rec(true);
        MapMarks.draw(beggar, Json.parse("{\"machines\":1,\"beggars\":1}"), null, 100, 100, 14, 1, false);
        expect("a beggar alone is the beggar face, no slot machine", beggar.calls.toString(), "[part i-beggar]");
        Rec both = new Rec(true);
        MapMarks.draw(both, Json.parse("{\"machines\":2,\"beggars\":1}"), null, 100, 100, 14, 1, false);
        expect("a machine and a beggar show both", both.calls.toString(), "[part i-slot, part i-beggar]");
        Rec blind = new Rec(true);
        MapMarks.draw(blind, Json.parse("{\"items\":[{\"blind\":true}]}"), null, 100, 100, 14, 1, false);
        expect("a blind item is the question mark", blind.calls.toString(), "[part c_question]");
        Rec unknown = new Rec(true);
        MapMarks.draw(unknown, Json.parse("{\"items\":[{\"id\":33,\"known\":false}]}"), null, 100, 100, 14, 1, false);
        expect("an item the save doesn't know still shows its picture", unknown.calls.toString(), "[picture items/33]");
        Rec noPicture = new Rec(true);
        MapMarks.draw(noPicture, Json.parse("{\"items\":[{\"id\":9999}]}"), null, 100, 100, 14, 1, false);
        expect("an item without a picture is the question mark", noPicture.calls.toString(), "[part c_question]");
        expect("an empty left draws nothing", MapMarks.draw(new Rec(true), Json.parse("{}"), "i-shop", 0, 0, 3, 1, false), false);

        specialRooms();

        // ---- the ring round the whole group (T42): one game pixel round everything drawn, outside corners stepped
        expect("ring: a 1x1 room has 2 x (9 + 8) pixels round it (no corners)", ringPixels("[{\"index\":0,\"shape\":1}]", 1, 1, false), 34);
        expect("ring: a 2x1 room, 2 x (17 + 8)", ringPixels("[{\"index\":0,\"shape\":6}]", 2, 1, false), 50);
        expect("ring: two rooms side by side share the seam: 2 x (17 + 8)", ringPixels("[{\"index\":0,\"shape\":1},{\"index\":1,\"shape\":1}]", 2, 1, false), 50);
        // an L is as long round as its 2 x 2 box (2 x (17 + 15) = 64), and its inside corner's pixel is one pixel for two edges
        expect("ring: an L with its notch top-left: 64 less the inside corner's shared pixel", ringPixels("[{\"index\":1,\"shape\":9}]", 2, 2, false), 63);
        expect("ring: the same L mirrored", ringPixels("[{\"index\":0,\"shape\":10}]", 2, 2, true), 63);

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
                expect("  the machine is the slot machine icon", p.calls.contains("part i-slot"), true);
            } catch (RuntimeException e) {
                e.printStackTrace();
                expect("Map tab with marks draws (mirrored " + mirrored + ")", e.toString(), "no exception");
            }
        }

        overlaps();
        mirroredIcons();

        if (a.length > 0) { interiors(new java.io.File(a[0])); centres(new java.io.File(a[0])); }
        System.out.println(checks + " checks, " + failures + " failed");
        if (failures > 0) System.exit(1);
    }
}
