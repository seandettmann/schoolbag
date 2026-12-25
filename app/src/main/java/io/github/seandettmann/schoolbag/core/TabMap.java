package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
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

    // a room's icon with its subtype: a challenge room (11) of subtype 1 is the boss challenge (T117)
    static String icon(int type, int subtype) {
        return type == 11 && subtype == 1 ? "bossambushroom" : icon(type);
    }

    // and with its floor: on Downpour or Dross (stage 1 or 2, stageType 4 or 5) a normal room of subtype 34 holds
    // the mirror (T116). The stage is checked too: stageType 4 and 5 are also the later alternate floors.
    static String icon(int type, int subtype, Json.J floor) {
        int stage = floor.get("stage").integer(), stageType = floor.get("stageType").integer();
        boolean mirrorFloor = (stage == 1 || stage == 2) && (stageType == 4 || stageType == 5);
        return mirrorFloor && type == 1 && subtype == 34 ? "mirrorroom" : icon(type, subtype);
    }

    // and with what only the room itself can say: its crown (Devil's Crown, Greed's silver one), and Mines II's
    // minecart room (stage 4, or 3 under the Labyrinth, on the alternate path; a normal room of subtype 10)
    static String icon(Json.J room, int type, int subtype, Json.J floor) {
        String crown = room.get("crown").str();
        if (type == 4 && "red".equals(crown)) return "treasureroomred";
        if (type == 4 && "silver".equals(crown)) return "treasureroomgreed";
        int stage = floor.get("stage").integer(), stageType = floor.get("stageType").integer();
        boolean mines = (stageType == 4 || stageType == 5) && (stage == 4 || stage == 3 && (floor.get("curses").integer() & 2) != 0);
        return mines && type == 1 && subtype == 10 ? "minecartroom" : icon(type, subtype, floor);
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

    // The map area (T60), in screen coordinates: x 205 to 1035, y 170 to 910 on the 3DS parchment. Jacob & Esau's
    // Map has the same area (their trinkets and pockets are in the header's rows).
    static final float MAP_CX = 620, MAP_CY = 540, MAP_W = 830, MAP_H = 740;
    static final float TWIN_CY = MAP_CY, TWIN_H = MAP_H;
    // the rooms are the game's expanded-map art (mr-*): a cell is 18 x 16 game pixels and cells are 17 x 15 apart
    // (neighbours share one outline pixel)
    static final int CELL_W = 18, CELL_H = 16, PITCH_X = 17, PITCH_Y = 15;
    // the biggest zoom for the rooms: small floors fill the sheet
    static final int MAP_ZOOM = 7;
    static void page(Painter p) {
        Hud.sheet(p);
    }

    static void draw(Hud h, Json.J s, Json.J player) {
        Painter p = h.p();
        boolean tw = h.twins() != null;
        page(p);   // no scratches: the 3DS parchment carries its own faint doodles
        Json.J map = s.get("map");
        // between floors the map stays as it was until the next floor's arrives
        // F1: on a floor change the old map fades out, then the new one in; the curse's block crossfades in place
        FloorFade ff = h.ui().floorFade;
        long now = h.now();
        if (ff.fading(now)) h.ui().wake(now + 16);
        float ao = ff.oldAlpha(now), an = ff.newAlpha(now);
        h.ui().ink.mapView(view(h, map, tw));   // T154: the strokes on this page follow the rooms as they are now
        if (ao > 0 && ff.oldMap() != null) body(h, ff.oldMap(), ff.oldFloor(), tw, ao);
        if (an > 0) body(h, map, s.get("floor"), tw, an);
        // T60: the strip under the map is gone; its trinkets and pocket items come back in T63 and T64 (strip() is kept for them)
    }

    /** The rooms, or the curse's block, at one opacity (a group, so overlapping parts don't show through each other). */
    static void body(Hud h, Json.J map, Json.J floor, boolean tw, float alpha) {
        Painter p = h.p();
        if (alpha < 1f) p.group(alpha);
        if (map.get("hidden").bool()) hiddenBlock(h, map); else rooms(h, map, floor, tw);
        if (alpha < 1f) p.endGroup();
    }

    // T65: the hidden-map picture. The question mark at 12x, a gap, then the line at 72 wrapped to two lines (line
    // boxes of size + 4), the whole block centred on the map area and nudged up. 72 is Sean's pick (off Team Meat's 16 grid).
    static final int HIDDEN_ZOOM = 12;
    static final float HIDDEN_TEXT = 72, HIDDEN_LINE = HIDDEN_TEXT + 4, HIDDEN_GAP = 30, HIDDEN_W = 740, HIDDEN_UP = 10;

    static void hiddenBlock(Hud h, Json.J map) {
        Painter p = h.p();
        int[] q = p.size("map_question");
        float qw = q == null ? 0 : q[0] * HIDDEN_ZOOM, qh = q == null ? 0 : q[1] * HIDDEN_ZOOM;
        String why = map.get("hiddenReason").str().equals("lost")
                ? "Curse of the Lost: the map returns next floor" : "The map is hidden for now";
        List<String> lines = h.wrap(Face.SMALL, HIDDEN_TEXT, why, HIDDEN_W);
        float total = qh + HIDDEN_GAP + lines.size() * HIDDEN_LINE;
        float top = MAP_CY - total / 2f - HIDDEN_UP;
        p.sprite("map_question", MAP_CX - qw / 2f, top, HIDDEN_ZOOM, 1f);
        for (int i = 0; i < lines.size(); i++)
            h.centered(Face.SMALL, HIDDEN_TEXT, HIDDEN_LINE, lines.get(i), MAP_CX - HIDDEN_W / 2f, top + qh + HIDDEN_GAP + i * HIDDEN_LINE, HIDDEN_W, Style.INK_1);
    }

    // the map area full view fits into, across (down it is centreY +- areaH / 2, which depends on the page)
    static final float AX0 = MAP_CX - MAP_W / 2, AX1 = MAP_CX + MAP_W / 2;
    // the zoom of the follow view (the Map's default; Select toggles the whole floor; docs/map-zoom.md)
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
     * cols x rows cells. Whole floor: the largest whole zoom at which the floor fits the map area, centred.
     * Follow: always FOLLOW_ZOOM, with `centre` (cells from the box's top-left, as drawn; null: the box's
     * middle) at the exact middle of the map area on both axes; nothing is clamped (the clip hides what is
     * past the area, empty paper shows past the floor's edge).
     */
    static float[] layout(int cols, int rows, boolean twins, boolean follow, float[] centre) {
        float cy = twins ? TWIN_CY : MAP_CY;
        if (follow) {
            int ms = FOLLOW_ZOOM;
            float mx = centre == null ? cols / 2f : centre[0], my = centre == null ? rows / 2f : centre[1];
            return new float[]{ms, (float) Math.floor(MAP_CX - (mx * PITCH_X + 0.5f) * ms), (float) Math.floor(cy - (my * PITCH_Y + 0.5f) * ms)};
        }
        return whole(cols, rows, twins);
    }

    /** The whole floor: the largest whole zoom at which it fits the map area, centred in it. */
    static float[] whole(int cols, int rows, boolean twins) {
        float areaH = twins ? TWIN_H : MAP_H, cy = twins ? TWIN_CY : MAP_CY;
        int ms = 3;
        for (int c = MAP_ZOOM; c >= 3; c--) {
            if ((cols * PITCH_X + 1) * c <= MAP_W && (rows * PITCH_Y + 1) * c <= areaH) { ms = c; break; }
        }
        float mapW = (cols * PITCH_X + 1) * ms, mapH = (rows * PITCH_Y + 1) * ms;
        return new float[]{ms, (float) Math.floor(MAP_CX - mapW / 2), (float) Math.floor(cy - mapH / 2)};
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
     * Where this map's rooms go: {ms, ox, oy, minX, minY, cols, rows}: the zoom, the floor box's top-left on screen, and the box in
     * grid cells. Follow view centres the current room, or the last one on the map the player stood in.
     */
    private static float[] place(Hud h, Json.J map, boolean twins) {
        int width = Math.max(1, map.get("width").integer(13));
        boolean mirrored = map.get("mirrored").bool();
        List<Json.J> rooms = map.get("rooms").items();
        int[] box = box(rooms, width);
        Ui ui = h.ui();
        float[] centre = null;
        if (ui.mapFollow) {
            Json.J followed = roomOf(rooms, width, map.get("current").integer(-1));
            if (followed == null) followed = roomOf(rooms, width, ui.followRoom);
            if (followed != null) centre = centreOf(followed, width, box[0], box[1], box[2], mirrored);
        }
        float[] lay = layout(box[2], box[3], twins, ui.mapFollow, centre);
        return new float[]{lay[0], lay[1], lay[2], box[0], box[1], box[2], box[3]};
    }

    /** T154: the view the Map's strokes are drawn in, or null when no rooms show. */
    private static Ink.View view(Hud h, Json.J map, boolean twins) {
        if (map.get("hidden").bool() || map.get("rooms").items().isEmpty()) return null;
        float[] at = place(h, map, twins);
        return Ink.View.of(at[1], at[2], (int) at[0], (int) at[3], (int) at[4], (int) at[5], map.get("mirrored").bool(), PITCH_X, PITCH_Y);
    }

    /**
     * T83: the rooms (and T154, the strokes on them) are cut at the parchment's own edge (its inside, up to the black outline:
     * ParchmentMask) and at the area's bottom (above the Time line), in the follow view and the whole floor alike; no rectangle on
     * the other three sides. A bundle without the parchment art gets the old area rectangle. Call inside save and restore.
     */
    static void clip(Painter p) {
        float[] inner = ParchmentMask.interior(p);
        if (inner == null) p.clip(AX0, MAP_CY - MAP_H / 2, MAP_W, MAP_H);
        else p.clip(0, 0, Hud.W, MAP_CY + MAP_H / 2);
        p.clipRects(inner);
    }

    /** Draws the rooms; returns the map's box {x, y, w, h}. */
    private static float[] rooms(Hud h, Json.J map, Json.J floor, boolean twins) {
        Painter p = h.p();
        int width = Math.max(1, map.get("width").integer(13));
        int current = map.get("current").integer(-1);
        boolean mirrored = map.get("mirrored").bool();
        List<Json.J> rooms = map.get("rooms").items();
        if (rooms.isEmpty()) return null;
        float[] at = place(h, map, twins);
        int ms = (int) at[0], minX = (int) at[3], minY = (int) at[4], cols = (int) at[5], rows = (int) at[6];
        // the game's rooms have their outline included and neighbours share one outline pixel (a 2x2 room's
        // picture is 35 x 31), so the group has one thin seam and no block is needed under the rooms
        float mapW = (cols * PITCH_X + 1) * ms, mapH = (rows * PITCH_Y + 1) * ms;
        float ox = at[1], oy = at[2];
        p.save();
        clip(p);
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
            boolean visited = r.get("visited").bool();
            // cleared, not merely entered, is what the game's map shows as done; a mod without `clear` sends visited only
            boolean cleared = r.get("clear").exists() ? r.get("clear").bool() : visited;
            String look = isCurrent ? "c" : cleared ? "v" : "u";
            float rx = ox + x * PITCH_X * ms, ry = oy + y * PITCH_Y * ms;
            int fill = isCurrent ? Style.MAP_CURRENT : cleared ? Style.MAP_VISITED : Style.MAP_UNSEEN;
            if (r.get("red").bool()) fill = red(fill);
            int display = r.get("display").integer();
            // known only from the Compass or Blue Map (not "shown"): a solid dark square under its icon
            if ((display & 1) == 0 && !isCurrent)
                p.spriteTinted("mr-u" + drawShape, rx, ry, ms, 1f, Style.MAP_DARK_EDGE, Style.MAP_DARK, Style.MAP_DARK);
            else p.spriteTinted("mr-" + look + drawShape, rx, ry, ms, 1f, Style.MAP_OUTLINE, fill, Style.scale(fill, Style.MAP_SHADE));
            String icon = icon(r, r.get("type").integer(), r.get("subtype").exists() ? r.get("subtype").integer() : 0, floor);
            // the game can flag an icon on a room only seen from next door: the mirror stays unknown until entered (T142)
            boolean found = !"mirrorroom".equals(icon) && !"minecartroom".equals(icon) || isCurrent || visited;
            boolean showIcon = found && icon != null && (display & 4) != 0;
            // a locked door seen from next door: the game's keyhole, one picture for every locked kind
            if (!isCurrent && !visited && (display & 2) != 0 && (display & 4) == 0 && lockable(r.get("type").integer())) {
                int[] b = p.regionBounds("i-lockedroom");
                if (b != null) MapMarks.icon(p, "i-lockedroom", b, MapMarks.iconRect(b, rx, ry, ms, shape), mirrored);
                continue;
            }
            // what's still lying in the room (the mod's `left`): marks inside the room, or, when the room
            // shows a type icon, the icon as ever plus one small badge
            if (r.get("left").exists() && MapMarks.draw(p, r.get("left"), showIcon ? "i-" + icon : null, rx, ry, ms, shape, mirrored)) continue;
            if (showIcon) {
                // the icon's own pixels (the game's frames leave space round them),
                // as big as fits well inside one cell, centred in the whole room
                int[] b = p.regionBounds("i-" + icon);
                if (b != null) {
                    float[] ir = MapMarks.iconRect(b, rx, ry, ms, shape);
                    MapMarks.icon(p, "i-" + icon, b, ir, mirrored);
                }
            }
        }
        p.restore();
        return new float[]{ox, oy, mapW, mapH};
    }

    /** The room types whose door is locked: shop, library, bedrooms (18, 19), vault, dice. Never the secret rooms. */
    private static boolean lockable(int type) {
        return type == 2 || type == 12 || type >= 18 && type <= 21;
    }

    /** A Red Key room's fill: the colour times (1, 0.25, 0.25), as MinimapAPI draws it. */
    static int red(int c) {
        return (c >>> 16) << 16 | (((c >> 8) & 255) / 4) << 8 | (c & 255) / 4;
    }

    /** How far the ring reaches past the rooms' own outline, in game pixels. */
    static final int RING = 3;

    /**
     * The black border round the outside of the whole group: RING game pixels past the rooms' own outline, its
     * outside corners stepped by two. A pixel is ring if it isn't a room pixel and a room pixel lies within
     * dx, dy of it with |dx| <= 3, |dy| <= 3 and (|dx| <= 1 or |dy| <= 1). Drawn under the rooms; the group's
     * covered pixels are the union of its cells' boxes (18 x 16, a cell apart 17 x 15), which is exactly what
     * the room pictures cover.
     */
    static void ring(Painter p, List<Json.J> rooms, int width, int minX, int minY, int cols, int rows, boolean mirrored,
                     float ox, float oy, int ms) {
        int w = cols * PITCH_X + 1 + 2 * RING, h = rows * PITCH_Y + 1 + 2 * RING; // with the ring's room on each side
        boolean[][] on = new boolean[h][w], ring = new boolean[h][w];
        List<int[]> boxes = new ArrayList<>(); // each cell's top-left in `on`
        for (Json.J r : rooms) {
            int shape = shape(r), idx = origin(r.get("index").integer(), shape);
            int sw = (shape >= 6 ? 2 : 1);
            int x = idx % width - minX, y = idx / width - minY;
            int drawShape = shape;
            if (mirrored) { x = cols - x - sw; drawShape = MapMarks.mirrorShape(shape); }
            for (int[] c : CELLS[drawShape]) boxes.add(new int[]{(x + c[0]) * PITCH_X + RING, (y + c[1]) * PITCH_Y + RING});
        }
        for (int[] b : boxes) { // the box grown 3 across and 1 down, and 1 across and 3 down
            fill(ring, b[0] - RING, b[1] - 1, CELL_W + 2 * RING, CELL_H + 2);
            fill(ring, b[0] - 1, b[1] - RING, CELL_W + 2, CELL_H + 2 * RING);
        }
        for (int[] b : boxes) fill(on, b[0], b[1], CELL_W, CELL_H);
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; ) {
                if (!ring[py][px] || on[py][px]) { px++; continue; }
                int e = px;
                while (e < w && ring[py][e] && !on[py][e]) e++;
                p.rect(ox + (px - RING) * ms, oy + (py - RING) * ms, (e - px) * ms, ms, Style.MAP_OUTLINE);
                px = e;
            }
        }
    }

    private static void fill(boolean[][] on, int x, int y, int w, int h) {
        for (int py = y; py < y + h; py++)
            for (int px = x; px < x + w; px++) on[py][px] = true;
    }

    private static int shape(Json.J r) {
        int s = r.get("shape").integer(1);
        return s >= 1 && s <= 12 ? s : 1;
    }

    // The strip under the map, between its torn edges, and the middle of its height.
    // Each half holds at most half the strip: trinkets from the left, the pocket from the right.
    static final float STRIP_X0 = Hud.PX0 + 5, STRIP_X1 = Hud.PX1 - 5, STRIP_MID = 980;   // T60: on the sheet's bottom, where the challenge and curse info shows (the strip itself is gone)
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

    static final long SWAP_MS = Switch.MS;   // how long two pocket items take to switch places
    static final float DIM = 0.45f;     // the next pocket item, waiting its turn

    static String pocketKey(Json.J it) {
        return it.get("kind").str() + ":" + it.get("id").integer() + ":" + it.get("color").integer();
    }

    /**
     * Every frame, on any tab: notices the pocket's first item becoming what was
     * second (the drop button switching them, or the first used up), so the pocket
     * column can show them switching places (T66; on every tab, as the column is).
     */
    static void trackPocket(Hud h, Json.J player) {
        Ui ui = h.ui();
        List<Json.J> pk = player.get("pockets").items();
        String a = pk.size() > 0 ? pocketKey(pk.get(0)) : "", b = pk.size() > 1 ? pocketKey(pk.get(1)) : "";
        if (!a.isEmpty() && a.equals(ui.pocket1) && !a.equals(ui.pocket0)) {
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
