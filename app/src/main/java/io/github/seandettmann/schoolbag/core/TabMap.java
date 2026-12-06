package io.github.seandettmann.schoolbag.core;

import java.util.List;

/** The Map tab: the floor's map in the game's own minimap art, and trinkets and pocket below. */
final class TabMap {
    private TabMap() {}

    // the cells each RoomShape covers, from its top-left
    static final int[][][] CELLS = {
            {}, {{0, 0}}, {{0, 0}}, {{0, 0}}, {{0, 0}, {0, 1}}, {{0, 0}, {0, 1}}, {{0, 0}, {1, 0}}, {{0, 0}, {1, 0}},
            {{0, 0}, {1, 0}, {0, 1}, {1, 1}}, {{1, 0}, {0, 1}, {1, 1}}, {{0, 0}, {0, 1}, {1, 1}},
            {{0, 0}, {1, 0}, {1, 1}}, {{0, 0}, {1, 0}, {0, 1}}};

    /**
     * The grid index of a room's 2x2 box's top-left cell, from the index the mod sends. The game
     * gives a room its first existing cell, which is the box's top-left for every shape but
     * the L missing its top-left (9): that one's index is the top-right cell, a step right.
     */
    static int origin(int idx, int shape) {
        return shape == 9 ? idx - 1 : idx;
    }

    // RoomType -> the game's minimap icon
    static String icon(int type) {
        switch (type) {
            case 2: return "shop";
            case 4: return "treasureroom";
            case 5: return "boss";
            case 6: return "miniboss";
            case 7: return "secretroom";
            case 8: return "supersecretroom";
            case 9: return "arcade";
            case 10: return "curseroom";
            case 11: return "ambushroom";
            case 12: return "library";
            case 13: return "sacrificeroom";
            case 14: return "devilroom";
            case 15: return "angelroom";
            case 16: return "ladder";
            case 17: return "bossambushroom";
            case 18: return "isaacsroom";
            case 19: return "barrenroom";
            case 20: return "chestroom";
            case 21: return "diceroom";
            case 24: return "planetarium";
            case 25: return "teleporterroom";
            case 29: return "ultrasecretroom";
            default: return null;
        }
    }

    // The Map tab's page gives the map more room than the other tabs: its big
    // sheet is GROW game pixels taller, and the strip under it only needs two
    // lines, so it gives back the difference (every page is Hud.EXTRA taller).
    static final int GROW = 40;
    static final float SHEET_BOTTOM = (178 + GROW) * 3;        // where the strip starts
    static final float MAP_CX = 475, MAP_CY = 268 + GROW * 1.5f, MAP_W = 780, MAP_H = 432 + GROW * 3;
    // Jacob & Esau's Map (Sean, Nov 28): the trinkets and pockets are in the header's rows, so there's
    // no strip: the sheet grows into its space (and every size that follows the sheet follows it)
    static final int TWIN_GROW = 101;
    static final float TWIN_CY = 268 + TWIN_GROW * 1.5f, TWIN_H = 432 + TWIN_GROW * 3;
    // the biggest zoom for the rooms (8 x 7 game pixels a cell, plus the outline's last pixel): small floors fill the sheet
    static final int MAP_ZOOM = 14;
    // how far the sheet's centre moved down since the first layout, for the hidden-map picture
    static final float DOWN = (GROW - 22) * 1.5f + 34;   // + 34: centred on the sheet (Dec 4 2026)
    // the death picture and its line, centred on the sheet by what shows of them: across the sheet's
    // inked edges (art pixels 10 to 303 of paper_blank, at 3x), and down the Items and Room tabs' sheet
    // (their outline 27 to 572), at the same spot on the Map's so nothing moves when you switch tabs.
    // DEATH_GAP: from the picture's last drawn row to the line's ink; DEATH_INK_TOP/H: where the line's
    // ink sits in its 64-point line box, and how tall it is
    static final float DEATH_CX = 471, DEATH_CY = 300, DEATH_GAP = 39, DEATH_INK_TOP = 8, DEATH_INK_H = 40;
    // Dec 4 2026: the Map's sheet is taller than the Items and Room tabs' (the hidden-map picture and
    // the death picture sat 35 points above its middle), so on the Map they are centred on its own middle
    static final float DEATH_CY_MAP = 334;
    static final float DEATH_LINE_DX = 4; // the line ends in dots, whose empty space on the right shifts its ink left
    static final float DEATH_HALF_W = 190, DEATH_HALF_H = 200; // what the sketches keep clear of, round the centre

    static void page(Painter p) {
        Hud.page(p, "paper_blank", GROW, GROW - Hud.EXTRA);
    }

    /** The sheet alone, TWIN_GROW game pixels taller, with no strip under it. */
    static void pageTwins(Painter p) {
        p.spritePart("paper_blank", 0, 0, 320, 100, 0, 0, 3, 1f);
        for (int done = 0; done < TWIN_GROW; done += 40)
            p.spritePart("paper_blank", 0, 60, 320, Math.min(40, TWIN_GROW - done), 0, (100 + done) * 3, 3, 1f);
        p.spritePart("paper_blank", 0, 100, 320, 78, 0, (100 + TWIN_GROW) * 3, 3, 1f);
        // the sheet's torn bottom edge and its shadow, and no further: art rows 178 on are the strip's top
        p.spritePart("paper_blank", 0, 178, 320, 4, 0, (178 + TWIN_GROW) * 3, 3, 1f);
    }

    static void draw(Hud h, Json.J s, Json.J player) {
        Painter p = h.p();
        boolean tw = h.twins() != null;
        if (tw) pageTwins(p); else page(p);
        h.sketches("map", SKETCHES, dead(s), tw ? () -> pageTwins(p) : () -> page(p));
        Json.J map = s.get("map");
        // between floors the map stays as it was until the next floor's arrives
        if (dead(s)) {
            ghost(h, player);
        } else if (map.get("hidden").bool()) {
            float down = tw ? (TWIN_GROW - 22) * 1.5f + 34 : DOWN;
            p.sprite("map_question", 336, 36 + down, 9, 1f);
            String why = map.get("hiddenReason").str().equals("lost")
                    ? "Curse of the Lost: the map returns next floor" : "The map is hidden for now";
            // wrapped: at today's text size the Curse of the Lost line is wider than the page
            List<String> lines = h.wrap(Face.SMALL, Hud.BODY, why, 740);
            for (int i = 0; i < lines.size() && i < 2; i++)
                h.centered(Face.SMALL, Hud.BODY, Hud.BODY, lines.get(i), 64, 352 + down + i * 64, 832, Style.INK_1);
        } else {
            rooms(h, map, tw);
        }
        if (!dead(s) && !tw && !h.infoUp()) strip(h, player); // after a death the strip is left blank; Jacob & Esau's trinkets and pockets are in the header
    }

    // the map area full view fits into, across (down it is centreY +- areaH / 2, which depends on the page)
    static final float AX0 = MAP_CX - MAP_W / 2, AX1 = MAP_CX + MAP_W / 2;
    // the zoom of the follow view (Select on the Map tab): 4x for a 1x1 room's slot, whole pictures at 1x (docs/map-zoom.md)
    static final int FOLLOW_ZOOM = MAP_ZOOM;

    /** The floor's box in grid cells: {minX, minY, cols, rows}. */
    static int[] box(List<Json.J> rooms, int width) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (Json.J r : rooms) {
            int shape = shape(r), idx = origin(r.get("index").integer(), shape);
            for (int[] c : CELLS[shape]) {
                int x = idx % width + c[0], y = idx / width + c[1];
                minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            }
        }
        return new int[]{minX, minY, maxX - minX + 1, maxY - minY + 1};
    }

    /**
     * Where the rooms go: {ms, ox, oy}, the zoom and the top-left of the floor's box, for a floor of
     * cols x rows cells. Full view fits the whole floor to the sheet. Follow view is at least FOLLOW_ZOOM,
     * centred on `centre` (cells from the box's top-left, as drawn; null: the box's middle), each axis kept
     * inside the map area; an axis that fits is centred as full view centres it.
     */
    static float[] layout(int cols, int rows, boolean twins, boolean follow, float[] centre) {
        float areaH = twins ? TWIN_H : MAP_H, cy = twins ? TWIN_CY : MAP_CY;
        int ms = 3;
        for (int c = MAP_ZOOM; c >= 3; c--) {
            if ((cols * 8 + 1) * c <= MAP_W && (rows * 7 + 1) * c <= areaH) { ms = c; break; }
        }
        if (follow) ms = Math.max(FOLLOW_ZOOM, ms);
        float mapW = (cols * 8 + 1) * ms, mapH = (rows * 7 + 1) * ms;
        float ox, oy;
        if (!follow || mapW <= MAP_W) {
            ox = (float) Math.floor(MAP_CX - mapW / 2);
        } else {
            float mid = centre == null ? cols / 2f : centre[0];
            ox = (float) Math.floor(Math.max(AX1 - mapW, Math.min(AX0, MAP_CX - (mid * 8 + 0.5f) * ms)));
        }
        if (!follow || mapH <= areaH) {
            oy = (float) Math.floor(cy - mapH / 2);
        } else {
            float mid = centre == null ? rows / 2f : centre[1];
            oy = (float) Math.floor(Math.max(cy + areaH / 2 - mapH, Math.min(cy - areaH / 2, cy - (mid * 7 + 0.5f) * ms)));
        }
        return new float[]{ms, ox, oy};
    }

    /** The room whose cells cover a grid cell (the test isCurrent uses), or null. */
    static Json.J roomOf(List<Json.J> rooms, int width, int cell) {
        for (Json.J r : rooms) {
            int shape = shape(r), idx = origin(r.get("index").integer(), shape);
            for (int[] c : CELLS[shape]) if (idx + c[0] + c[1] * width == cell) return r;
        }
        return null;
    }

    /** The middle of a room's whole box as drawn, in cells from the floor box's top-left. */
    static float[] centreOf(Json.J r, int width, int minX, int minY, int cols, boolean mirrored) {
        int shape = shape(r), idx = origin(r.get("index").integer(), shape);
        int sw = (shape >= 6 ? 2 : 1), sh = (shape == 4 || shape == 5 || shape >= 8) ? 2 : 1;
        int x = idx % width - minX, y = idx / width - minY;
        if (mirrored) x = cols - x - sw;
        return new float[]{x + sw / 2f, y + sh / 2f};
    }

    /**
     * Every frame: remembers the last room on the map the player stood in, so the follow view stays on
     * it while the current room is off the map (devil, angel, crawlspace, Black Market).
     */
    static void trackRoom(Ui ui, Json.J s) {
        Json.J map = s.get("map");
        int current = map.get("current").integer(-1);
        if (current < 0) return;
        if (roomOf(map.get("rooms").items(), Math.max(1, map.get("width").integer(13)), current) != null) ui.followRoom = current;
    }

    /**
     * Whether follow view looks different from full view on this floor: not when the whole floor already
     * fits at the follow zoom (6 x 5 cells, 6 x 7 for Jacob & Esau). The centre makes no difference to that.
     */
    static boolean followDiffers(Json.J s) {
        Json.J map = s.get("map");
        List<Json.J> rooms = map.get("rooms").items();
        if (rooms.isEmpty()) return false;
        int[] b = box(rooms, Math.max(1, map.get("width").integer(13)));
        boolean tw = Hud.twins(s) != null;
        return !java.util.Arrays.equals(layout(b[2], b[3], tw, false, null), layout(b[2], b[3], tw, true, null));
    }

    /** Draws the rooms; returns the map's box {x, y, w, h}. */
    private static float[] rooms(Hud h, Json.J map, boolean twins) {
        Painter p = h.p();
        int width = Math.max(1, map.get("width").integer(13));
        int current = map.get("current").integer(-1);
        boolean mirrored = map.get("mirrored").bool();
        List<Json.J> rooms = map.get("rooms").items();
        if (rooms.isEmpty()) return null;
        int[] box = box(rooms, width);
        int minX = box[0], minY = box[1], cols = box[2], rows = box[3];
        float areaH = twins ? TWIN_H : MAP_H, centreY = twins ? TWIN_CY : MAP_CY;
        Ui ui = h.ui();
        float[] centre = null;
        if (ui.mapFollow) {
            Json.J followed = roomOf(rooms, width, current);
            if (followed == null) followed = roomOf(rooms, width, ui.followRoom);
            if (followed != null) centre = centreOf(followed, width, minX, minY, cols, mirrored);
        }
        float[] lay = layout(cols, rows, twins, ui.mapFollow, centre);
        int ms = (int) lay[0];
        // the game's rooms are 9 x 8 pixels with their outline included, a cell apart 8 x 7: neighbours
        // share one outline pixel (a 2x2 room's picture is 17 x 15), so the group has one thin seam
        // and no block is needed under the rooms
        float mapW = (cols * 8 + 1) * ms, mapH = (rows * 7 + 1) * ms;
        float ox = lay[1], oy = lay[2];
        // follow view: the rooms are cut at the edges of the map area (the full view already fits in it)
        if (ui.mapFollow) { p.save(); p.clip(AX0, centreY - areaH / 2, MAP_W, areaH); }
        ring(p, rooms, width, minX, minY, cols, rows, mirrored, ox, oy, ms);
        for (Json.J r : rooms) {
            int shape = shape(r), idx = origin(r.get("index").integer(), shape);
            int sw = (shape >= 6 ? 2 : 1), sh = (shape == 4 || shape == 5 || shape >= 8) ? 2 : 1;
            boolean isCurrent = false;
            for (int[] c : CELLS[shape]) if (idx + c[0] + c[1] * width == current) isCurrent = true;
            int x = idx % width - minX, y = idx / width - minY;
            int drawShape = shape;
            if (mirrored) {
                x = cols - x - sw;
                drawShape = MapMarks.mirrorShape(shape);
            }
            String look = isCurrent ? "c" : r.get("visited").bool() ? "v" : "u";
            float rx = ox + x * 8 * ms, ry = oy + y * 7 * ms;
            int fill = isCurrent ? Style.MAP_CURRENT : r.get("visited").bool() ? Style.MAP_VISITED : Style.MAP_UNSEEN;
            p.spriteTinted("m-" + look + drawShape, rx, ry, ms, 1f, Style.MAP_OUTLINE, fill, Style.scale(fill, Style.MAP_SHADE));
            String icon = icon(r.get("type").integer());
            boolean showIcon = icon != null && (r.get("display").integer() & 4) != 0;
            // what's still lying in the room (the mod's `left`): marks on a 2x2 grid, or, when the room
            // shows a type icon, the icon as ever plus one small badge
            if (r.get("left").exists() && MapMarks.draw(p, r.get("left"), showIcon ? "i-" + icon : null, rx, ry, ms, shape, mirrored)) continue;
            if (showIcon) {
                // the icon's own pixels (the game's frames leave space round them),
                // as big as fits well inside one cell, centred in the whole room
                int[] b = p.regionBounds("i-" + icon);
                if (b != null) {
                    float[] ir = MapMarks.iconRect(b, rx, ry, ms, shape);
                    p.spritePart("i-" + icon, b[0], b[1], b[2], b[3], ir[0], ir[1], ir[4], 1f);
                }
            }
        }
        if (ui.mapFollow) p.restore();
        return new float[]{ox, oy, mapW, mapH};
    }

    /**
     * The game's outline is two pixels wide round the outside of the whole group (one of them the rooms' own
     * outline) and one between rooms. The pictures bring one: this adds the outer one, a ring a game pixel wide
     * round everything drawn, grown by a plus-shaped step so outside corners step in and L shapes' inside
     * corners stay square. Drawn under the rooms; the group's covered pixels are the union of its cells' boxes
     * (9 x 8, a cell apart 8 x 7), which is exactly what the room pictures cover.
     */
    static void ring(Painter p, List<Json.J> rooms, int width, int minX, int minY, int cols, int rows, boolean mirrored,
                     float ox, float oy, int ms) {
        int w = cols * 8 + 1, h = rows * 7 + 1;
        boolean[][] on = new boolean[h][w];
        for (Json.J r : rooms) {
            int shape = shape(r), idx = origin(r.get("index").integer(), shape);
            int sw = (shape >= 6 ? 2 : 1);
            int x = idx % width - minX, y = idx / width - minY;
            int drawShape = shape;
            if (mirrored) { x = cols - x - sw; drawShape = MapMarks.mirrorShape(shape); }
            for (int[] c : CELLS[drawShape])
                for (int py = (y + c[1]) * 7; py < (y + c[1]) * 7 + 8; py++)
                    for (int px = (x + c[0]) * 8; px < (x + c[0]) * 8 + 9; px++) on[py][px] = true;
        }
        for (int py = -1; py <= h; py++) {
            for (int px = -1; px <= w; ) {
                if (!ringAt(on, px, py, w, h)) { px++; continue; }
                int e = px;
                while (e <= w && ringAt(on, e, py, w, h)) e++;
                p.rect(ox + px * ms, oy + py * ms, (e - px) * ms, ms, Style.MAP_OUTLINE);
                px = e;
            }
        }
    }

    private static boolean ringAt(boolean[][] on, int x, int y, int w, int h) {
        if (cell(on, x, y, w, h)) return false;
        return cell(on, x - 1, y, w, h) || cell(on, x + 1, y, w, h) || cell(on, x, y - 1, w, h) || cell(on, x, y + 1, w, h);
    }

    private static boolean cell(boolean[][] on, int x, int y, int w, int h) { return x >= 0 && y >= 0 && x < w && y < h && on[y][x]; }

    private static int shape(Json.J r) {
        int s = r.get("shape").integer(1);
        return s >= 1 && s <= 12 ? s : 1;
    }

    // the Map's own pencil sketches (see Hud.sketches): {region, x, y, zoom, tilt}
    private static final Object[][] SKETCHES = {
            {"doodle_026", 96, 52, 1, -10}, {"doodle_023", 400, 34, 1, 4}, {"wm_spider", 770, 96, 2, 12},
            {"doodle_031", 236, 236, 1, -7}, {"wm_stick", 690, 286, 2, 8}, {"doodle_038", 120, 452, 1, 3},
            {"doodle_045", 520, 520, 1, -6}, {"doodle_019", 800, 450, 1, -4},
            // scribbles: a drip off the top edge, scratches, and on the strip
            {"sc_drip1", 300, 28, 3, 0}, {"sc_s1", 40, 566, 3, 0}, {"sc_s12", 866, 300, 3, 0}, {"sc_moon", 690, 590, 3, 0},
            {"sc_s3", 30, 700, 3, 0}, {"sc_s7", 440, 806, 3, 0}, {"sc_blot", 624, 694, 3, 0}};

    // the drawings from the loading screens (cut at half size, in 2-pixel blocks) are drawn at the biggest
    // of 6, 4 and 2 that keeps them within DEATH_MAX_W x DEATH_MAX_H points; the ghost keeps its 3
    static final int DEATH_ZOOM = 6;
    static final float DEATH_MAX_W = 520, DEATH_MAX_H = 310;

    /** The picture the death screen shows: the ghost or a drawing, from the deck, chosen when the screen came up. */
    static String deathPic(Hud h) {
        Ui ui = h.ui();
        if (ui.deathPic == null) ui.deathPic = ui.pictureDecks().deal(Pictures.DEATH, Pictures.pool(h.p(), Pictures.DEATH), null);
        return ui.deathPic;
    }

    /** The zoom a death picture is drawn at, given its drawn part's size. */
    static int deathZoom(String pic, int[] bounds) {
        if (!Pictures.drawing(pic)) return bounds[2] <= 40 ? DEATH_ZOOM : 3; // the ghost, cut at half size like the drawings, or the old full-size one
        int z = DEATH_ZOOM;
        while (z > 2 && (bounds[2] * z > DEATH_MAX_W || bounds[3] * z > DEATH_MAX_H)) z -= 2;
        return z;
    }

    /** The death picture's frames' drawn part ({x, y, w, h}), as deathBounds, or the ghost's box if the bundle has no art. */
    static int[] deathBox(Painter p, String pic) {
        int[] b = deathBounds(p, Pictures.region(pic, "_a"), Pictures.region(pic, "_b"));
        return b == null ? new int[]{0, 0, 59, 96} : b;
    }

    /**
     * Whether a box on a sheet would sit under the death picture (the ghost or a drawing) or its line:
     * the room they take, and a little more, or at least the box the ghost always had.
     */
    /** The line the death picture is centred on: the middle of this tab's sheet. */
    static float deathCy(Hud h) {
        if (!"map".equals(h.ui().tab)) return DEATH_CY;
        return h.twins() != null ? DEATH_CY_MAP + (TWIN_GROW - GROW) * 1.5f : DEATH_CY_MAP;
    }

    static boolean underGhost(Hud h, float x, float y, float w, float hh) {
        float cy = deathCy(h);
        int[] b = deathBox(h.p(), deathPic(h));
        int z = deathZoom(deathPic(h), b);
        float halfW = Math.max(DEATH_HALF_W, b[2] * z / 2f + 17);
        float halfH = Math.max(DEATH_HALF_H, (b[3] * z + DEATH_GAP + DEATH_INK_H) / 2f + 17);
        return x < DEATH_CX + halfW && x + w > DEATH_CX - halfW
                && y < cy + halfH && y + hh > cy - halfH;
    }

    /**
     * Where the death picture and its line go so that what shows of them is centred on the sheet,
     * whatever the picture's size: the picture's drawn part (bounds: {x, y, w, h} in its own pixels,
     * the union over its frames so none of them jumps) at a zoom, then the gap, then the line's ink,
     * the whole group centred across DEATH_CX and down DEATH_CY.
     * Returns {x, y of the picture's top-left, y of the line's box top}.
     */
    static float[] deathLayout(int[] bounds, float zoom) { return deathLayout(bounds, zoom, DEATH_CY); }

    static float[] deathLayout(int[] bounds, float zoom, float cy) {
        float picH = bounds[3] * zoom;
        float top = cy - (picH + DEATH_GAP + DEATH_INK_H) / 2f;
        return new float[]{DEATH_CX - (bounds[0] + bounds[2] / 2f) * zoom, top - bounds[1] * zoom,
                top + picH + DEATH_GAP - DEATH_INK_TOP};
    }

    /** The drawn part of all the frames of a picture together ({x, y, w, h}), or its whole box. */
    static int[] deathBounds(Painter p, String... frames) {
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
        for (String f : frames) {
            int[] b = p.regionBounds(f);
            if (b == null) { int[] sz = p.size(f); b = sz == null ? null : new int[]{0, 0, sz[0], sz[1]}; }
            if (b == null) continue;
            x0 = Math.min(x0, b[0]); y0 = Math.min(y0, b[1]);
            x1 = Math.max(x1, b[0] + b[2]); y1 = Math.max(y1, b[1] + b[3]);
        }
        return x1 < x0 ? null : new int[]{x0, y0, x1 - x0, y1 - y0};
    }

    /** The run is over: the game's death screen is up. */
    static boolean dead(Json.J s) {
        return s.get("death").get("gameOver").bool();
    }

    /**
     * The death picture, on every tab's sheet while the game's death screen is
     * up, at the same spot on each, and who died. The picture is the ghost,
     * bobbing, or one of the loading screens' drawings, which swap their two
     * frames every 167 ms like the welcome page's and don't bob.
     */
    static void ghost(Hud h, Json.J player) {
        Painter p = h.p();
        String pic = deathPic(h);
        boolean drawing = Pictures.drawing(pic);
        float bob = 0;
        boolean a;
        if (drawing) {
            a = (h.now() / Pages.PICTURE_MS) % 2 == 0;
            h.ui().wake((h.now() / Pages.PICTURE_MS + 1) * Pages.PICTURE_MS);
        } else {
            double t = (h.now() % 2400) / 2400.0;
            bob = (float) (-12 * (0.5 - 0.5 * Math.cos(2 * Math.PI * t)));
            a = (h.now() / 350) % 2 == 0;
            h.ui().wake(h.now() + 66); // the ghost bobs
        }
        int[] b = deathBox(p, pic);
        int z = deathZoom(pic, b);
        float[] at = deathLayout(b, z, deathCy(h));
        p.sprite(Pictures.region(pic, a ? "_a" : "_b"), at[0], at[1] + bob, z, 1f);
        String who = h.words().text(player.get("name").str());
        if (who.isEmpty()) who = "Isaac";
        h.centered(Face.TITLE, 60, 64, who + " died...", DEATH_CX - 480 + DEATH_LINE_DX, at[2], 960, Style.INK_1);
    }

    // The strip under the map, between its torn edges, and the middle of its height.
    // Each half holds at most half the strip: trinkets from the left, the pocket from the right.
    static final float STRIP_X0 = 66, STRIP_X1 = 855, STRIP_MID = (SHEET_BOTTOM + 826) / 2f + 10;
    // the strip's paper runs about 864 to 1024 on the screen (T8): its middle sat 12 above, so the
    // pictures and words were centred 10 points higher than the paper; and the hand lettering's
    // ink sits about 3 points above its line box's middle, so words go down by this much to line up
    // with the pictures beside them
    static final float STRIP_TEXT_DY = 3;
    static final float STRIP_HALF = (STRIP_X0 + STRIP_X1) / 2f;

    /**
     * The strip under the map, where the game's HUD has these: the trinkets from
     * the left, the pocket mirrored from the right. One thing on a side shows at
     * 3x with its name beside it (towards the middle); two show side by side at
     * 3x with no names; on the pocket's side the one you'll use next stays on
     * the very right with a pencil line under it, and the next one is dimmed to
     * its left. When they switch (the drop button) they slide past each other
     * into their new places. A horse pill says so under its name.
     * Tainted Cain's bag sits on the right, in two rows. No headings: the
     * pictures say which is which.
     */
    private static void strip(Hud h, Json.J player) {
        Painter p = h.p();
        Words w = h.words();
        float cy = STRIP_MID, gap = 24;
        float half = STRIP_HALF - 12 - STRIP_X0;   // what the trinkets' side holds

        // the trinkets, from the left
        List<Json.J> trinkets = player.get("trinkets").items();
        if (trinkets.isEmpty()) {
            float sz = h.p().width(Face.SMALL, 64, "No trinkets") <= half ? 64 : 48;
            h.text(Face.SMALL, sz, sz * 9 / 8, "No trinkets", STRIP_X0, cy - sz / 2f + STRIP_TEXT_DY, Style.INK_1);
        } else if (trinkets.size() == 1) {
            Json.J t = trinkets.get(0);
            float pw = trinket(h, t.get("id").integer(), STRIP_X0, cy, false);
            String name = w.text(t.get("name").str()) + (t.get("golden").bool() ? " (gold)" : "");
            float tx = STRIP_X0 + pw + 16;
            nameLines(h, name, null, Style.INK_1, tx, STRIP_HALF - 12 - tx, cy, false);
        } else {
            float pw = trinket(h, trinkets.get(0).get("id").integer(), STRIP_X0, cy, false);
            trinket(h, trinkets.get(1).get("id").integer(), STRIP_X0 + pw + gap, cy, false);
        }

        // the pocket (or Tainted Cain's bag), from the right
        Json.J bag = player.get("bag");
        List<Json.J> pockets = player.get("pockets").items();
        if (bag.exists()) {
            List<Json.J> its = bag.get("items").items();
            float step = 18 * STRIP_ZOOM, top = cy - (2 * step - 8) / 2f, left = STRIP_X1 - (4 * step - 8);
            for (int i = 0; i < 8; i++) {
                String r = i < its.size() ? "cr-" + its.get(i).integer() : "cr-empty";
                p.sprite(r, left + (i % 4) * step, top + (i / 4) * step, STRIP_ZOOM, 1f);
            }
        } else if (pockets.isEmpty()) {
            String t = "Empty pocket";
            float sz = p.width(Face.SMALL, 64, t) <= half ? 64 : 48;
            h.text(Face.SMALL, sz, sz * 9 / 8, t, STRIP_X1 - p.width(Face.SMALL, sz, t), cy - sz / 2f + STRIP_TEXT_DY, Style.INK_1);
        } else if (pockets.size() == 1) {
            Json.J it = pockets.get(0);
            pocket(h, it, STRIP_X1 - POCKET_W, cy, 1f, STRIP_ZOOM);
            float tr = STRIP_X1 - POCKET_W - 16;
            nameLines(h, pocketName(h, player, it), pocketNote(h, it), Style.INK_1, tr, tr - (STRIP_HALF + 12), cy, true); // every word in ink (Sean, Nov 27 2026)
        } else {
            twoPockets(h, player, pockets, cy, gap);
        }
    }

    /** A pill's note under its name: "Horse pill" for a horse pill, otherwise "" (no good/bad). */
    private static String pocketNote(Hud h, Json.J it) {
        boolean horse = it.get("kind").str().equals("pill") && it.get("horse").bool(); // the mod sends the colour without the horse flag
        return horse ? "Horse pill" : "";
    }

    /**
     * Where each pocket item in {a, b} slides from after the drop button, given the two before
     * ({old0, old1}): its index then (0 in use, 1 waiting) or -1 for one that wasn't showing (it
     * fades in). Each old place is claimed once, so two identical items can't both come from the
     * same place; an item prefers its own place, so identical ones stay put.
     */
    static int[] swapSources(String[] before, String[] now) {
        int[] from = {-1, -1};
        boolean[] taken = new boolean[2];
        for (int pass = 0; pass < 2; pass++) // first the ones that kept their place, then the ones that moved
            for (int i = 0; i < 2; i++) {
                if (from[i] >= 0 || now[i].isEmpty()) continue;
                for (int j = 0; j < 2; j++) {
                    if (taken[j] || (pass == 0 && j != i) || !now[i].equals(before[j])) continue;
                    from[i] = j; taken[j] = true;
                    break;
                }
            }
        return from;
    }

    static final long SWAP_MS = 280;   // how long two pocket items take to switch places
    static final float DIM = 0.45f;     // the next pocket item, waiting its turn

    private static String pocketKey(Json.J it) {
        return it.get("kind").str() + ":" + it.get("id").integer() + ":" + it.get("color").integer();
    }

    /**
     * Every frame, on any tab: notices the pocket's first item becoming what was
     * second (the drop button switching them, or the first used up), so the Map
     * strip can show them switching places. Only starts it while the Map tab is
     * open, so coming back to the tab later doesn't replay it.
     */
    static void trackPocket(Hud h, Json.J player) {
        Ui ui = h.ui();
        List<Json.J> pk = player.get("pockets").items();
        String a = pk.size() > 0 ? pocketKey(pk.get(0)) : "", b = pk.size() > 1 ? pocketKey(pk.get(1)) : "";
        if (!a.isEmpty() && !b.isEmpty() && a.equals(ui.pocket1) && !a.equals(ui.pocket0) && ui.tab.equals("map")) {
            ui.swapFrom0 = ui.pocket0;
            ui.swapFrom1 = ui.pocket1;
            ui.pocketSwapAt = h.now();
        }
        ui.pocket0 = a;
        ui.pocket1 = b;
    }

    /**
     * Two pocket items: the one in use on the very right with a pencil line under
     * it, the next dimmed to its left. Just after they switch, each slides from
     * where it was to where it is now (passing the other a little above or
     * below), brightening or dimming on the way; one that wasn't showing fades in.
     */
    private static void twoPockets(Hud h, Json.J player, List<Json.J> pockets, float cy, float gap) {
        Painter p = h.p();
        Ui ui = h.ui();
        float right = STRIP_X1 - POCKET_W, left = right - gap - POCKET_W;
        long since = h.now() - ui.pocketSwapAt;
        float t = since >= 0 && since < SWAP_MS ? since / (float) SWAP_MS : 1f;
        float e = 1 - (1 - t) * (1 - t) * (1 - t); // eases out
        if (t < 1) ui.wake(h.now() + 16);
        int[] sources = swapSources(new String[]{ui.swapFrom0, ui.swapFrom1}, new String[]{pocketKey(pockets.get(0)), pocketKey(pockets.get(1))});
        for (int i = 1; i >= 0; i--) { // the one in use drawn last, on top
            Json.J it = pockets.get(i);
            float toX = i == 0 ? right : left, toA = i == 0 ? 1f : DIM;
            int src = sources[i]; // by place, not by what the item is: two of the same card are two items
            float fromX = src == 0 ? right : left;
            float fromA = src == 0 ? 1f : src == 1 ? DIM : 0f;
            if (t >= 1) { fromX = toX; fromA = toA; }
            float x = fromX + (toX - fromX) * e, a = fromA + (toA - fromA) * e;
            float arc = (float) Math.sin(Math.PI * e) * 14 * (toX > fromX ? -1 : 1); // moving right goes over
            pocket(h, it, x, cy + arc, a, STRIP_ZOOM);
        }
        // the pencil line under the one in use, like the open tab's: it stays put
        float ly = cy + POCKET_H / 2f + 10, lx = right - 2;
        Hud.pencil(p, lx, ly, POCKET_W + 4);
        // the name of the one in use, to the left of the dimmed one (T8); the next one keeps just its picture
        float tr = left - 16;
        nameLines(h, pocketName(h, player, pockets.get(0)), pocketNote(h, pockets.get(0)), Style.INK_1, tr, tr - (STRIP_HALF + 12), cy, true);
    }

    /** The strip's pictures are drawn at 4x (T39; 3x before): a trinket 128 high at most, a pocket item in 64 x 96. */
    static final int STRIP_ZOOM = 4;
    static final float POCKET_W = 16 * STRIP_ZOOM, POCKET_H = 24 * STRIP_ZOOM;

    /** A trinket at 4x (trimmed), its left at x (or its right, mirrored), centred on cy; returns its width. */
    private static float trinket(Hud h, int id, float x, float cy, boolean fromRight) {
        int[] b = h.p().pictureBounds("trinkets", id);
        float pw = b == null ? 128 : Math.min(128, b[2] * 4), ph = b == null ? 128 : Math.min(128, b[3] * 4);
        h.item("trinkets", id, fromRight ? x - pw : x, cy - ph / 2f, pw, ph, 4, 1f, false);
        return pw;
    }

    /**
     * A pocket item's name: a pill's effect (or "???" while unidentified), or a card's name
     * as the game writes it, a tarot card's number and all: "0 - The Fool" (Sean, Nov 28).
     */
    static String pocketName(Hud h, Json.J player, Json.J it) {
        Words w = h.words();
        if (it.get("kind").str().equals("pill")) {
            if (!it.get("identified").bool()) return "???";
            return w.text(pillName(h, player, it.get("effect").integer()));
        }
        return w.text(it.get("name").str());
    }

    /** A pocket card or pill at 3x, in a card front's box (48 x 72) with its left at x, centred on cy (the header's rows). */
    static void pocket(Hud h, Json.J it, float x, float cy, float alpha) {
        pocket(h, it, x, cy, alpha, 3);
    }

    /** The same at any whole zoom, in a box 16 x 24 of them (the Map strip's is 4x). */
    static void pocket(Hud h, Json.J it, float x, float cy, float alpha, int zoom) {
        Painter p = h.p();
        float bw = 16 * zoom, bh = 24 * zoom, py = cy - bh / 2f;
        if (it.get("kind").str().equals("pill")) {
            String r = "pill-" + (it.get("color").integer() & 2047);
            int[] s = p.size(r);
            if (s != null) p.sprite(r, x + (bw - s[0] * zoom) / 2f, py + (bh - s[1] * zoom) / 2f, zoom, alpha);
        } else {
            Cards.draw(p, it.get("id").integer(), x, py, zoom, alpha);
        }
    }

    /**
     * A name beside a picture on the strip, on up to two lines, with an optional
     * note under it, centred on cy, all in ink. As big as fits: 64 (with its note
     * at 48), or 48 or 32 for a long name (the note at 32), so it stays inside the
     * strip's paper (136 of its 172 points). Left-aligned from x, or right-aligned to x
     * when mirrored (the pocket's side).
     */
    private static void nameLines(Hud h, String name, String note, int color, float x, float width, float cy, boolean mirrored) {
        boolean hasNote = note != null && !note.isEmpty();
        Fit f = fit(h.p(), name, hasNote, width);
        float size = f.size, lead = Math.round(size * 1.1f), noteSize = f.note;
        List<String> lines = f.lines;
        int n = Math.min(lines.size(), 2);
        float total = n * lead + (hasNote ? noteSize + 4 : 0);
        if (lines.size() > 2) lines.set(1, h.fit(Face.SMALL, size, lines.get(1) + " " + lines.get(2), width));
        float y = cy - total / 2f + STRIP_TEXT_DY;
        for (int i = 0; i < n; i++) {
            String l = lines.get(i);
            h.text(Face.SMALL, size, lead, l, mirrored ? x - h.p().width(Face.SMALL, size, l) : x, y, color);
            y += lead;
        }
        if (hasNote) {
            String l = h.fit(Face.SMALL, noteSize, note, width);
            h.text(Face.SMALL, noteSize, noteSize + 4, l, mirrored ? x - h.p().width(Face.SMALL, noteSize, l) : x, y, Style.INK_1);
        }
    }

    /** The note under a name: two of the font's pixels, three under a name at 64. */
    static final float NOTE = 32, NOTE_BIG = 48;

    /** A name's size on the strip (64, stepping down to 32), its note's size and its lines at that size. */
    static final class Fit {
        final float size, note;
        final List<String> lines;
        Fit(float size, float note, List<String> lines) { this.size = size; this.note = note; this.lines = lines; }
    }

    /**
     * The biggest size (64, 48, 32) at which a name takes at most two lines, none
     * wider than the room it has, and, with a pill's note under it, at most 136
     * points; at 32 whatever comes out.
     */
    static Fit fit(Painter p, String name, boolean hasNote, float width) {
        float size = 48, note = NOTE;
        List<String> lines = null;
        for (float s : new float[] {64, 48, 32}) {
            size = s;
            float lead = Math.round(s * 1.1f), noteSize = s >= 64 ? NOTE_BIG : NOTE;
            note = noteSize;
            lines = Hud.wrap(p, Face.SMALL, s, words(name, true), width);
            // a card's number and dash with a word too long for them (VIII - Справедливость?): break after the dash
            if (tooWide(p, s, lines, width)) lines = Hud.wrap(p, Face.SMALL, s, words(name, false), width);
            float total = Math.min(lines.size(), 2) * lead + (hasNote ? noteSize + 4 : 0);
            if (lines.size() <= 2 && total <= 136 && !tooWide(p, s, lines, width)) break;
        }
        return new Fit(size, note, lines);
    }

    /**
     * A name's words for wrapping. A tarot card's number and dash stay
     * together, so a line never ends on the number or starts with the dash;
     * with glue they also stay on the word after them ("X - Wheel" / "of
     * Fortune?"), the way to try first.
     */
    static List<String> words(String name, boolean glue) {
        List<String> out = new java.util.ArrayList<>(java.util.Arrays.asList(name.split(" ")));
        if (out.size() >= 3 && out.get(0).matches("[0IVXLC]+") && out.get(1).equals("-")) {
            String number = out.remove(0) + " " + out.remove(0);
            out.add(0, glue ? number + " " + out.remove(0) : number);
        }
        return out;
    }

    static boolean tooWide(Painter p, float size, List<String> lines, float width) {
        for (String l : lines) if (p.width(Face.SMALL, size, l) > width) return true;
        return false;
    }

    private static String pillName(Hud h, Json.J player, int effect) {
        for (Json.J pl : player.get("pills").items())
            if (pl.get("effect").integer() == effect) return pl.get("name").str();
        return "";
    }
}
