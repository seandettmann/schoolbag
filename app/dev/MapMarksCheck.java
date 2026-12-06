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
                "i-slot", "i-chest", "i-trinket", "i-card", "i-pill", "i-heart", "i-battery", "i-key", "i-bomb", "i-coin"));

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
            return true;
        }
        @Override public void spritePart(String r, int sx, int sy, int sw, int sh, float x, float y, float z, float a) {
            boxes.add(new float[]{x, y, sw * z, sh * z});
            calls.add("part " + r);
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
        @Override public void save() {}
        @Override public void restore() {}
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
        // one mark: centred on the bright fill, at a type icon's size (4x at map zoom 6), a 2x2 room's 62% of its lit area (6x)
        float[][] one = {{1, 5f, 4.5f, 4}, {4, 5f, 8f, 4}, {6, 9f, 4.5f, 4}, {8, 9f, 8f, 6}};
        for (float[] o : one) {
            MapMarks.Put u = MapMarks.place(icon, 0, 0, ms, (int) o[0], false).get(0);
            expect("one mark, shape " + (int) o[0] + ": centre at game pixel " + o[1] + ", " + o[2], u.cx == o[1] * ms && u.cy == o[2] * ms, true);
            expect("  zoom " + (int) o[3], u.z, o[3]);
            expect("  drawn within a pixel of that centre", Math.abs(u.x + 7 * u.z / 2 - u.cx) <= 1 && Math.abs(u.y + 6 * u.z / 2 - u.cy) <= 1, true);
        }
        // the L's lone mark: midway between the outer and the inner corner (12, 10.5 for the notch top-left), turned and mirrored
        float[][] lone = {{9, 12, 10.5f}, {10, 4, 10.5f}, {11, 12, 3.5f}, {12, 4, 3.5f}};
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
        expect("  centred in the lit area (game pixels 2 to 8)", (two.get(0).x + two.get(1).x + 14) / 2 == 5 * ms, true);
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
                && Math.abs(three.get(2).cx - (three.get(0).cx + three.get(1).cx) / 2) < 0.01 && three.get(2).cx == 5 * ms, true);
        // three marks of different sizes in a 2x2 room are still two over one, the third centred under them, at any zoom, mirrored or not
        int[][] unequal = {{0, 0, 12, 9}, {0, 0, 7, 8}, {0, 0, 9, 12}};
        for (int z : new int[]{3, 6, 14})
            for (boolean mir : new boolean[]{false, true}) {
                List<MapMarks.Put> u3 = MapMarks.place(unequal, 0, 0, z, 8, mir);
                String w = "unequal marks in a 2x2 room, ms " + z + (mir ? " mirrored" : "");
                expect(w + ": two over one", u3.size() == 3 && u3.get(0).cy == u3.get(1).cy && u3.get(2).cy > u3.get(0).cy && u3.get(0).cx < u3.get(1).cx, true);
                expect(w + ": the third centred under the pair", Math.abs(u3.get(2).cx - (u3.get(0).cx + u3.get(1).cx) / 2) < 0.01, true);
                expect(w + ": centred in the lit box", Math.abs((u3.get(0).cx + u3.get(1).cx) / 2 - 9 * z) < 0.01, true);
            }
        // an L with two or more: the corner cell first, then the legs, top leg first
        int[][] elbow = {{9, 1, 1}, {10, 0, 1}, {11, 1, 0}, {12, 0, 0}}; // drawn shape, the corner cell
        for (int[] e : elbow) {
            List<MapMarks.Put> l3 = MapMarks.place(new int[][]{icon[0], icon[0], icon[0]}, 0, 0, ms, e[0], false);
            expect("L " + e[0] + ": the first mark in the corner cell", l3.get(0).cx == (8 * e[1] + 5) * ms && l3.get(0).cy == (7 * e[2] + 4.5f) * ms, true);
            expect("  then the leg above or beside first in reading order", l3.get(1).cy < l3.get(2).cy || (l3.get(1).cy == l3.get(2).cy && l3.get(1).cx < l3.get(2).cx), true);
            List<MapMarks.Put> l4 = MapMarks.place(new int[][]{icon[0], icon[0], icon[0], icon[0]}, 0, 0, ms, e[0], false);
            expect("  with four: corner, a leg, then the plus", l4.size() == 3 && l4.get(0).mark == 0 && l4.get(1).mark == 1 && l4.get(2).mark == -1, true);
        }
    }

    public static void main(String[] a) throws Exception {
        // ---- slots: where a room's marks can go (inside the lit interior: x 2 to 7, y 2 to 6 of a 1x1 room; the box ends at column 8 (16), exclusive, so its centre is the bright fill's)
        expect("1x1 room, ms 14: four slots inside the interior", str(MapMarks.slots(100, 200, 14, 1, false)),
                str(new float[][]{{128, 228, 42, 35}, {170, 228, 42, 35}, {128, 263, 42, 35}, {170, 263, 42, 35}}));
        expect("1x1 room, mirrored: the same", str(MapMarks.slots(100, 200, 14, 1, true)), str(MapMarks.slots(100, 200, 14, 1, false)));
        expect("2x2 room, ms 6: each in its own cell's lit part", str(MapMarks.slots(0, 0, 6, 8, false)),
                str(new float[][]{{12, 12, 36, 30}, {60, 12, 36, 30}, {12, 54, 36, 30}, {60, 54, 36, 30}}));
        expect("1x2 (tall) room: four slots of its box", MapMarks.slots(0, 0, 4, 4, false).length, 4);
        expect("2x1 (wide) room: four slots", MapMarks.slots(0, 0, 4, 6, false).length, 4);
        // L shapes lack a quadrant: 9 no top-left, 10 no top-right, 11 no bottom-left, 12 no bottom-right
        expect("shape 9 has no top-left slot", str(MapMarks.slots(0, 0, 4, 9, false)),
                str(new float[][]{{40, 8, 24, 20}, {8, 36, 24, 20}, {40, 36, 24, 20}}));
        expect("shape 10 has no top-right slot", str(MapMarks.slots(0, 0, 4, 10, false)),
                str(new float[][]{{8, 8, 24, 20}, {8, 36, 24, 20}, {40, 36, 24, 20}}));
        expect("shape 11 has no bottom-left slot", str(MapMarks.slots(0, 0, 4, 11, false)),
                str(new float[][]{{8, 8, 24, 20}, {40, 8, 24, 20}, {40, 36, 24, 20}}));
        expect("shape 12 has no bottom-right slot", str(MapMarks.slots(0, 0, 4, 12, false)),
                str(new float[][]{{8, 8, 24, 20}, {40, 8, 24, 20}, {8, 36, 24, 20}}));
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

        // ---- the lit box ends at column 8 (16): its centre is the bright fill's centre
        for (int sh = 1; sh <= 8; sh++) {
            int[] lit = MapMarks.INTERIOR[sh];
            expect("shape " + sh + ": the lit box ends one column past the bright fill's last (7 or 15)", lit[1], MapMarks.cellsW(sh) == 2 ? 16 : sh == 3 || sh == 5 ? 7 : 8);
        }
        for (int sh = 9; sh <= 12; sh++) {
            float[][] sl = MapMarks.slots(0, 0, 1, sh, false);
            for (float[] r : sl) expect("shape " + sh + ": each cell's slot ends at column 8 or 16, rows 2 to 7 of the cell",
                    (r[0] + r[2] == 8 || r[0] + r[2] == 16) && (r[1] == 2 || r[1] == 9) && r[3] == 5 && r[2] == 6, true);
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
        expect("one mark, no icon, 1x1 room: centred on the bright fill (game pixel 5, 4.5) at 62% of the room (7 px wide -> 9x)",
                Arrays.toString(one.boxes.get(0)), Arrays.toString(new float[]{100 + (float) Math.floor(70 - 63 / 2f), 100 + (float) Math.floor(63 - 54 / 2f), 63, 54}));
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

        if (a.length > 0) interiors(new java.io.File(a[0]));
        System.out.println(checks + " checks, " + failures + " failed");
        if (failures > 0) System.exit(1);
    }
}
