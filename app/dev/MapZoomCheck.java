package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks the Map tab's follow view (T38, docs/map-zoom.md), off the device and without the art bundle: the
 * layout's numbers (full view as it always was, follow view centred with no clamp, mirrored, small floors),
 * which room is the current one, the Select button's effect on the view, and what is remembered when the
 * player stands off the map.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.MapZoomCheck
 */
public final class MapZoomCheck {
    static int bad;

    static void ok(boolean good, String what) {
        if (!good) bad++;
        System.out.println((good ? "ok   " : "FAIL ") + what);
    }

    static boolean same(float[] a, float... b) {
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    static String str(float[] a) { return java.util.Arrays.toString(a); }

    /** Today's full layout, as rooms() had it before the follow view. */
    static float[] oldFull(int cols, int rows, boolean tw) {
        float areaH = tw ? TabMap.TWIN_H : TabMap.MAP_H, cy = tw ? TabMap.TWIN_CY : TabMap.MAP_CY;
        int ms = 3;
        for (int c = TabMap.MAP_ZOOM; c >= 3; c--) {
            if ((cols * 8 + 1) * c <= TabMap.MAP_W && (rows * 7 + 1) * c <= areaH) { ms = c; break; }
        }
        float mapW = (cols * 8 + 1) * ms, mapH = (rows * 7 + 1) * ms;
        return new float[]{ms, (float) Math.floor(TabMap.MAP_CX - mapW / 2), (float) Math.floor(cy - mapH / 2)};
    }

    static String room(int x, int y, int shape, int width) {
        int idx = (shape == 9 ? x + 1 : x) + y * width;
        return "{\"index\":" + idx + ",\"shape\":" + shape + ",\"type\":1,\"visited\":true,\"display\":1}";
    }

    /** A state with these rooms ("x,y,shape" each), the player in `current`, and an optional run state. */
    static Json.J state(int width, int current, boolean mirrored, String extra, int[]... rooms) {
        StringBuilder sb = new StringBuilder("{\"inRun\":true,\"players\":[{\"type\":0}],\"map\":{\"hidden\":false,\"mirrored\":" + mirrored
                + ",\"width\":" + width + ",\"current\":" + current + ",\"rooms\":[");
        for (int i = 0; i < rooms.length; i++) sb.append(i > 0 ? "," : "").append(room(rooms[i][0], rooms[i][1], rooms[i][2], width));
        sb.append("]}").append(extra).append("}");
        return Json.parse(sb.toString());
    }

    /** The mock server's leftovers_big: 13 across the bottom, a 2x2, three Ls, a boss, a shop, a wide and a tall room: 21 rooms. */
    static int[][] big() {
        List<int[]> r = new ArrayList<>();
        for (int x = 0; x < 13; x++) r.add(new int[]{x, 5, 1});
        r.add(new int[]{5, 3, 8}); r.add(new int[]{8, 3, 9}); r.add(new int[]{2, 3, 11}); r.add(new int[]{10, 3, 10});
        r.add(new int[]{6, 2, 1}); r.add(new int[]{6, 1, 1}); r.add(new int[]{4, 1, 6}); r.add(new int[]{11, 1, 4});
        return r.toArray(new int[0][]);
    }

    static int[][] column(int rows) {
        int[][] r = new int[rows][];
        for (int y = 0; y < rows; y++) r[y] = new int[]{5, y, 1};
        return r;
    }

    static int[][] block(int cols, int rows) {
        int[][] r = new int[cols * rows][];
        for (int i = 0; i < r.length; i++) r[i] = new int[]{i % cols, i / cols, 1};
        return r;
    }

    /** The follow layout round the room at cell (x, y) of a cols x rows floor of 1x1 rooms. */
    static float[] at(int cols, int rows, boolean tw, float cx, float cy) {
        return TabMap.layout(cols, rows, tw, true, new float[]{cx + 0.5f, cy + 0.5f});
    }

    /** Page x of the middle of the room at cell (x, y) (a 1x1 room) in a follow layout of a floor. */
    static float midX(float[] l, int x) { return l[1] + (x * 8 + 4.5f) * l[0]; }

    static float midY(float[] l, int y) { return l[2] + (y * 7 + 4f) * l[0]; }

    public static void main(String[] args) {
        // (1) full view is today's layout, every size, both areas
        boolean allSame = true;
        for (int c = 1; c <= 13; c++)
            for (int r = 1; r <= 13; r++)
                for (int t = 0; t < 2; t++)
                    if (!same(TabMap.layout(c, r, t == 1, false, null), oldFull(c, r, t == 1))) allSame = false;
        ok(allSame, "full view equals today's layout for 1..13 columns and rows, both areas");
        ok(same(TabMap.layout(13, 13, false, false, new float[]{3, 3}), oldFull(13, 13, false)), "full view ignores the centre");

        // (2) a wide floor (leftovers_big, 13 x 5), follow, normal area
        ok(same(at(13, 5, false, 6, 4), 14, -260, 76), "wide floor, column 6: " + str(at(13, 5, false, 6, 4)));
        float[] l6 = at(13, 5, false, 6, 4);
        float rx = l6[1] + 6 * 8 * 14, rw = 9 * 14;
        ok(rx == 412 && rw == 126 && rx + rw / 2 == 475, "current room's rect starts at x=412, 126 wide, centred on 475");
        ok(l6[2] + 4 * 7 * 14 == 468 && 8 * 14 == 112, "current room's rect y=468 (the box's bottom row), 112 tall");
        ok(at(13, 5, false, 0, 4)[1] == 412, "column 0: ox=412, no clamp");
        ok(at(13, 5, false, 12, 4)[1] == -932, "column 12: ox=-932, no clamp");
        for (int x : new int[]{0, 6, 12})
            ok(midX(at(13, 5, false, x, 4), x) == TabMap.MAP_CX, "wide floor, column " + x + ": the room's middle is at page x = MAP_CX");
        ok(at(13, 5, true, 6, 4)[2] == 167, "Jacob & Esau area: oy=167 (" + at(13, 5, true, 6, 4)[2] + ")");
        // how many of the 21 rooms show, as leftovers_big would at column 6
        Json.J big = state(13, 5 * 13 + 6, false, "", big());
        List<Json.J> rooms = big.get("map").get("rooms").items();
        ok(rooms.size() == 21, "leftovers_big has 21 rooms");
        int[] bx = TabMap.box(rooms, 13);
        float[] lay = TabMap.layout(bx[2], bx[3], false, true, TabMap.centreOf(TabMap.roomOf(rooms, 13, 5 * 13 + 6), 13, bx[0], bx[1], bx[2], false));
        float ay0 = TabMap.MAP_CY - TabMap.MAP_H / 2, ay1 = TabMap.MAP_CY + TabMap.MAP_H / 2;
        int partly = 0, whole = 0;
        for (Json.J r : rooms) {
            int shape = r.get("shape").integer(), idx = TabMap.origin(r.get("index").integer(), shape);
            int sw = shape >= 6 ? 2 : 1, sh = (shape == 4 || shape == 5 || shape >= 8) ? 2 : 1;
            float x0 = lay[1] + (idx % 13 - bx[0]) * 8 * 14, y0 = lay[2] + (idx / 13 - bx[1]) * 7 * 14;
            float x1 = x0 + (sw * 8 + 1) * 14, y1 = y0 + (sh * 7 + 1) * 14;
            if (x1 > TabMap.AX0 && x0 < TabMap.AX1 && y1 > ay0 && y0 < ay1) partly++;
            if (x0 >= TabMap.AX0 && x1 <= TabMap.AX1 && y0 >= ay0 && y1 <= ay1) whole++;
        }
        ok(partly == 16 && whole == 9, "16 of 21 rooms at least partly visible, 9 whole (got " + partly + " and " + whole + ")");

        // (3) a tall floor, 5 x 13
        ok(at(5, 13, false, 2, 6)[1] == 188, "tall floor: ox=188");
        ok(at(5, 13, false, 2, 0)[2] == 272, "tall floor, row 0: oy=272, no clamp (" + at(5, 13, false, 2, 0)[2] + ")");
        ok(at(5, 13, false, 2, 6)[2] == -316, "tall floor, row 6: oy=-316");
        ok(at(5, 13, false, 2, 12)[2] == -904, "tall floor, row 12: oy=-904, no clamp (" + at(5, 13, false, 2, 12)[2] + ")");
        for (int t = 0; t < 2; t++)
            for (int y : new int[]{0, 6, 12})
                ok(Math.abs(midY(at(5, 13, t == 1, 2, y), y) - (t == 1 ? TabMap.TWIN_CY : TabMap.MAP_CY)) < 1, // layout floors the origin
                        "tall floor" + (t == 1 ? ", Jacob & Esau" : "") + ", row " + y + ": the room's middle is at the area's middle");
        ok(at(5, 13, true, 2, 6)[2] == -225, "tall floor, Jacob & Esau, row 6: oy=-225 (" + at(5, 13, true, 2, 6)[2] + ")");
        ok(at(5, 13, true, 2, 12)[2] == -813, "tall floor, Jacob & Esau, row 12: oy=-813, no clamp (" + at(5, 13, true, 2, 12)[2] + ")");

        // (4) mirrored: the floor's top-left room is drawn at the right
        {
            Json.J m = state(13, 5 * 13 + 0, true, "", big());
            List<Json.J> rs = m.get("map").get("rooms").items();
            int[] b = TabMap.box(rs, 13);
            Json.J cur = TabMap.roomOf(rs, 13, 5 * 13);
            float[] c = TabMap.centreOf(cur, 13, b[0], b[1], b[2], true);
            ok(c[0] == 12.5f, "mirrored: the room at the floor's left is centred at cell 12.5 (" + c[0] + ")");
            float[] ml = TabMap.layout(b[2], b[3], false, true, c);
            ok(ml[1] == -932, "mirrored: following it gives ox=-932, no clamp (" + ml[1] + ")");
            ok(Math.abs(ml[1] + (12 * 8 + 4.5f) * ml[0] - TabMap.MAP_CX) < 1, "mirrored: the room at the floor's left, drawn at the right, is centred");
        }

        // (5) small floors: follow equals full
        ok(same(TabMap.layout(6, 5, false, true, new float[]{1, 1}), TabMap.layout(6, 5, false, false, null)), "6 x 5: follow equals full");
        ok(same(TabMap.layout(6, 7, true, true, new float[]{1, 1}), TabMap.layout(6, 7, true, false, null)), "6 x 7, Jacob & Esau: follow equals full");
        ok(!TabMap.followDiffers(state(13, 0, false, "", block(6, 5))), "followDiffers is false for 6 x 5");
        ok(!TabMap.followDiffers(state(13, 0, false, ",\"players\":[{\"type\":19,\"twin\":{\"index\":1,\"main\":true}},{\"type\":20,\"twin\":{\"index\":0,\"main\":false}}]", block(6, 7))),
                "followDiffers is false for 6 x 7 with Jacob & Esau");
        ok(TabMap.followDiffers(state(13, 0, false, "", block(7, 5))), "followDiffers is true for 7 x 5");
        ok(TabMap.followDiffers(state(13, 0, false, "", block(6, 6))), "followDiffers is true for 6 x 6");
        ok(TabMap.followDiffers(state(13, 0, false, "", big())), "followDiffers is true for leftovers_big");

        // (6) no centre: the floor box's middle
        ok(same(TabMap.layout(13, 5, false, true, null), TabMap.layout(13, 5, false, true, new float[]{6.5f, 2.5f})), "centre null: the box's middle");
        ok(same(TabMap.layout(5, 13, true, true, null), TabMap.layout(5, 13, true, true, new float[]{2.5f, 6.5f})), "centre null, tall: the box's middle");

        // (7) Select
        Json.J s = state(13, 5 * 13 + 6, false, "", big());
        Ui ui = new Ui();
        ui.tab = "items";
        ui.mapButton(s);
        ok("map".equals(ui.tab) && !ui.mapFollow, "from Items: the Map opens, the view is as it was (full)");
        ui.tab = "room"; ui.mapFollow = true;
        ui.mapButton(s);
        ok("map".equals(ui.tab) && ui.mapFollow, "from Room: the Map opens, the view is as it was (follow)");
        ui.mapFollow = false;
        ui.mapButton(s);
        ok(ui.mapFollow, "on the Map with a big floor: flips to follow");
        ui.mapButton(s);
        ok(!ui.mapFollow, "and flips back");
        ui.settings = "main";
        ui.mapButton(s);
        ok(!ui.mapFollow && "map".equals(ui.tab), "no flip over a Settings page");
        ui.settings = "testcard";
        ui.mapButton(s);
        ok(!ui.mapFollow, "no flip on the test card page");
        ui.settings = "none";
        ui.mapButton(state(13, 0, false, ",\"death\":{\"gameOver\":true}", big()));
        ok(!ui.mapFollow, "no flip after a death");
        ui.mapButton(Json.parse("{\"inRun\":true,\"map\":{\"hidden\":true,\"width\":13,\"current\":-1,\"rooms\":[]}}"));
        ok(!ui.mapFollow, "no flip with a hidden map");
        ui.mapButton(Json.parse("{\"inRun\":true,\"map\":{\"hidden\":false,\"width\":13,\"current\":-1,\"rooms\":[]}}"));
        ok(!ui.mapFollow, "no flip with no rooms");
        ui.mapButton(state(13, 0, false, "", block(6, 5)));
        ok(!ui.mapFollow, "no flip on a small floor");

        // (8) trackRoom
        Ui t = new Ui();
        TabMap.trackRoom(t, s);
        ok(t.followRoom == 5 * 13 + 6, "trackRoom remembers the current room");
        TabMap.trackRoom(t, state(13, -1, false, "", big()));
        ok(t.followRoom == 5 * 13 + 6, "trackRoom keeps it when current is -1");
        TabMap.trackRoom(t, state(13, 0, false, "", big()));
        ok(t.followRoom == 5 * 13 + 6, "trackRoom keeps it when current is not on the map");
        TabMap.trackRoom(t, state(13, 5 * 13 + 2, false, "", big()));
        ok(t.followRoom == 5 * 13 + 2, "trackRoom moves on to the next room");
        TabMap.trackRoom(t, state(13, 3 * 13 + 6, false, "", big())); // the 2x2 room's second cell
        ok(t.followRoom == 3 * 13 + 6, "trackRoom takes a cell of a big room");

        System.out.println(bad == 0 ? "MapZoomCheck: all ok" : "MapZoomCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }
}
