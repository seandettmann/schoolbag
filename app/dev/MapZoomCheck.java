package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks the Map tab's follow view (the default) and whole-floor view (T38, T68, docs/map-zoom.md), off the device and without the art bundle: the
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

    /** The whole-floor layout, worked out again: cells 17 x 15 apart (18 x 16 each), zooms 7 down to 3. */
    static float[] oldFull(int cols, int rows, boolean tw) {
        float areaH = tw ? TabMap.TWIN_H : TabMap.MAP_H, cy = tw ? TabMap.TWIN_CY : TabMap.MAP_CY;
        int ms = 3;
        for (int c = TabMap.MAP_ZOOM; c >= 3; c--) {
            if ((cols * 17 + 1) * c <= TabMap.MAP_W && (rows * 15 + 1) * c <= areaH) { ms = c; break; }
        }
        float mapW = (cols * 17 + 1) * ms, mapH = (rows * 15 + 1) * ms;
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
    static float midX(float[] l, int x) { return l[1] + (x * 17 + 9) * l[0]; }

    static float midY(float[] l, int y) { return l[2] + (y * 15 + 8) * l[0]; }

    public static void main(String[] args) {
        // (1) full view is today's layout, every size, both areas
        boolean allSame = true;
        for (int c = 1; c <= 13; c++)
            for (int r = 1; r <= 13; r++)
                for (int t = 0; t < 2; t++)
                    if (!same(TabMap.layout(c, r, t == 1, false, null), oldFull(c, r, t == 1))) allSame = false;
        ok(allSame, "full view is the fitting layout for 1..13 columns and rows, both areas");
        ok(same(TabMap.layout(13, 13, false, false, new float[]{3, 3}), oldFull(13, 13, false)), "full view ignores the centre");

        // (2) follow: zoom 7 always, the current room's box centre exactly at (MAP_CX, area centre), every size, both areas
        int sizes[][] = {{1, 1}, {3, 3}, {6, 5}, {13, 5}, {5, 13}, {13, 13}, {7, 9}};
        boolean centred = true, fixed = true;
        for (int[] sz : sizes)
            for (int t = 0; t < 2; t++)
                for (int x : new int[]{0, sz[0] / 2, sz[0] - 1})
                    for (int y : new int[]{0, sz[1] / 2, sz[1] - 1}) {
                        float[] l = at(sz[0], sz[1], t == 1, x, y);
                        if (l[0] != 7) fixed = false;
                        if (midX(l, x) != TabMap.MAP_CX || midY(l, y) != (t == 1 ? TabMap.TWIN_CY : TabMap.MAP_CY)) centred = false;
                    }
        ok(fixed, "follow is zoom 7 on every floor size");
        ok(centred, "follow: the room's middle is exactly (MAP_CX, area centre) on small, wide, tall and XL floors, both areas, at the edges and middle");
        ok(TabMap.MAP_CX == 620 && TabMap.MAP_CY == 540 && TabMap.MAP_W == 830 && TabMap.MAP_H == 740, "the T60 map area constants");
        ok(same(at(13, 5, false, 6, 4), 7, -157, 64), "wide floor, column 6, bottom row: " + str(at(13, 5, false, 6, 4)));
        ok(at(13, 5, false, 0, 4)[1] == 557 && at(13, 5, false, 12, 4)[1] == -871, "wide floor: columns 0 and 12 give ox=557 and -871, no clamp");
        ok(same(at(1, 1, false, 0, 0), 7, 620 - 9 * 7, 540 - 8 * 7), "a one-room floor: its room is centred (" + str(at(1, 1, false, 0, 0)) + ")");
        ok(same(TabMap.layout(13, 5, false, true, null), TabMap.layout(13, 5, false, true, new float[]{6.5f, 2.5f})), "centre null: the box's middle");
        // leftovers_big at column 6: how many of its 21 rooms show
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
            float x0 = lay[1] + (idx % 13 - bx[0]) * 17 * 7, y0 = lay[2] + (idx / 13 - bx[1]) * 15 * 7;
            float x1 = x0 + (sw * 17 + 1) * 7, y1 = y0 + (sh * 15 + 1) * 7;
            if (x1 > TabMap.AX0 && x0 < TabMap.AX1 && y1 > ay0 && y0 < ay1) partly++;
            if (x0 >= TabMap.AX0 && x1 <= TabMap.AX1 && y0 >= ay0 && y1 <= ay1) whole++;
        }
        System.out.println("info leftovers_big at column 6: " + partly + " of 21 rooms at least partly visible, " + whole + " whole");
        ok(partly > 0 && whole > 0, "some rooms show");

        // (3) mirrored: the floor's left room is drawn at the right and centred
        {
            Json.J m = state(13, 5 * 13 + 0, true, "", big());
            List<Json.J> rs = m.get("map").get("rooms").items();
            int[] b = TabMap.box(rs, 13);
            float[] c = TabMap.centreOf(TabMap.roomOf(rs, 13, 5 * 13), 13, b[0], b[1], b[2], true);
            ok(c[0] == 12.5f, "mirrored: the room at the floor's left is centred at cell 12.5 (" + c[0] + ")");
            float[] ml = TabMap.layout(b[2], b[3], false, true, c);
            ok(ml[1] + (12 * 17 + 9) * ml[0] == TabMap.MAP_CX, "mirrored: it is at the middle of the area (ox=" + ml[1] + ")");
        }

        // (4) whole floor: the largest whole zoom that fits (also the largest per floor size, reported)
        boolean largest = true;
        for (int c = 1; c <= 13; c++)
            for (int r = 1; r <= 13; r++) {
                float[] w = TabMap.layout(c, r, false, false, null);
                int ms = (int) w[0];
                boolean fits = (c * 17 + 1) * ms <= TabMap.MAP_W && (r * 15 + 1) * ms <= TabMap.MAP_H;
                boolean bigger = ms < 7 && (c * 17 + 1) * (ms + 1) <= TabMap.MAP_W && (r * 15 + 1) * (ms + 1) <= TabMap.MAP_H;
                if (ms > 3 && !fits || bigger) largest = false;
            }
        ok(largest, "whole floor: the zoom is the largest whole one that fits, for 1..13 columns and rows");
        ok(same(TabMap.layout(6, 6, false, false, null), oldFull(6, 6, false)) && (int) TabMap.layout(6, 6, false, false, null)[0] == 7, "a 6 x 6 floor fits at 7");
        ok((int) TabMap.layout(13, 5, false, false, null)[0] == 3 && (13 * 17 + 1) * 4 > TabMap.MAP_W, "a 13-wide floor fits at zoom 3; zoom 4 would be wider than the area");
        StringBuilder tbl = new StringBuilder("info whole-floor zoom by size (columns x rows: zoom), normal area:");
        for (int[] sz : new int[][]{{1, 1}, {3, 3}, {5, 4}, {6, 5}, {7, 7}, {9, 9}, {13, 5}, {13, 7}, {13, 9}, {5, 13}, {13, 13}})
            tbl.append(' ').append(sz[0]).append('x').append(sz[1]).append(':').append((int) TabMap.layout(sz[0], sz[1], false, false, null)[0]);
        System.out.println(tbl);

        // (5) Select toggles, always (also on a one-room floor); the default is follow
        ok(new Ui().mapFollow, "follow is the default");
        Json.J s = state(13, 5 * 13 + 6, false, "", big());
        Ui ui = new Ui();
        ui.tab = "items";
        ui.mapButton(s);
        ok("map".equals(ui.tab) && ui.mapFollow, "from Items: the Map opens, the view is as it was (follow)");
        ui.tab = "notes"; ui.mapFollow = false;
        ui.mapButton(s);
        ok("map".equals(ui.tab) && !ui.mapFollow, "from Notes: the Map opens, the view is as it was (whole)");
        ui.mapButton(s);
        ok(ui.mapFollow, "on the Map: whole floor to follow");
        ui.mapButton(s);
        ok(!ui.mapFollow, "and back to the whole floor");
        ui.mapButton(s);
        ok(ui.mapFollow, "and follow again");
        Json.J one = state(13, 0, false, "", new int[]{0, 0, 1});
        ui.mapButton(one);
        ok(!ui.mapFollow, "on a one-room floor it toggles too");
        ui.mapButton(one);
        ok(ui.mapFollow, "and back");
        ui.settings = "main";
        ui.mapButton(s);
        ok(ui.mapFollow && "map".equals(ui.tab), "no toggle over a Settings page");
        ui.settings = "none";
        ui.mapButton(state(13, 0, false, ",\"death\":{\"gameOver\":true}", big()));
        ok(!ui.mapFollow, "T93: it toggles after a death too (the Map keeps showing the run)");
        ui.mapButton(state(13, 0, false, ",\"death\":{\"gameOver\":true}", big()));
        ok(ui.mapFollow, "and back after a death");
        ui.mapButton(Json.parse("{\"inRun\":true,\"map\":{\"hidden\":true,\"width\":13,\"current\":-1,\"rooms\":[]}}"));
        ok(ui.mapFollow, "no toggle with a hidden map");
        ui.mapButton(Json.parse("{\"inRun\":true,\"map\":{\"hidden\":false,\"width\":13,\"current\":-1,\"rooms\":[]}}"));
        ok(ui.mapFollow, "no toggle with no rooms");

        // (6) trackRoom: off-map rooms keep the last room stood in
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
