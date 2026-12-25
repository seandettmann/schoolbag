package io.github.seandettmann.schoolbag.core;

/**
 * T160: the pocket active (actives[] slot 2, else 3) in the left column, between the pickups and the trinkets, its charge bar
 * on its left. Each picture is placed by its own drawn pixels, at the largest whole zoom up to ZOOM at which it fits the column
 * and the room left between the pickups and the trinkets. Every part is a whole box, so PocketActiveCheck can test them all.
 *
 * <p>T165: slot 3 is the single-use slot (the Dice Bag's die). It never has a bar. Beside an item in slot 2 it is stacked
 * under that item; only where the two don't fit does the item step down (and then, if it must, the die).
 */
final class PocketActive {
    private PocketActive() {}

    static final int ZOOM = 5, MIN_ZOOM = 3, DIE_ZOOM = 3, DIE_MIN_ZOOM = 2, SINGLE_USE = 3;
    /** Where the item's middle sits when there is room (the picked mock-up). */
    static final float MID_Y = 690;
    /** Clear space to the pickups above and the trinkets below, to the screen's left edge and the parchment's, and between bar and item. */
    static final float GAP = 8, MARGIN = 4, BAR_GAP = 8;

    static final class Layout {
        int zoom;
        /** The item's drawn box; the bar's ink corner and zoom (barZoom 0: no bar). */
        float x, y, w, h, barX, barZoom;
        /** The die stacked under the item: its drawn box and zoom (dieZoom 0: no die). */
        int dieZoom;
        float dieX, dieY, dieW, dieH;
    }

    /** The pocket active to show, or NONE. */
    static Json.J of(Json.J player) {
        Json.J two = Json.J.NONE, three = Json.J.NONE;
        for (Json.J a : player.get("actives").items()) {
            if (a.get("id").integer() <= 0) continue;
            if (a.get("slot").integer() == 2) two = a;
            if (a.get("slot").integer() == 3) three = a;
        }
        return two.exists() ? two : three;
    }

    /** The die to stack under the item: slot 3 when slot 2 holds the item, else NONE. */
    static Json.J die(Json.J player) {
        Json.J shown = of(player);
        for (Json.J a : player.get("actives").items())
            if (a.get("slot").integer() == SINGLE_USE && a.get("id").integer() > 0 && shown.get("slot").integer() != SINGLE_USE) return a;
        return Json.J.NONE;
    }

    /** Where the pickups column ends for this player (Hud.pickups): its rows, and Tainted ???'s poop queue. */
    static float pickupsBottom(Painter p, Json.J player) {
        int type = player.get("type").integer();
        float last = Hud.PK_Y0 + (type == 18 || type == 36 ? 3 : 2) * Hud.PK_STEP;
        if (type != 25 || !player.has("poops")) return last + 32;
        int[] frame = p.size("pb-frame-ink");
        return last + 56 + (frame == null ? 64 : frame[1] * 2);
    }

    /** Places drawn bounds b (art pixels) between top and bottom. */
    static Layout layout(Painter p, int[] b, boolean bar, float top, float bottom) {
        return layout(p, b, bar, null, top, bottom);
    }

    /** The same, with a die's drawn bounds d (or null) stacked under the item. */
    static Layout layout(Painter p, int[] b, boolean bar, int[] d, float top, float bottom) {
        Layout l = new Layout();
        float edge = Trinkets.parchmentEdge(p, top, bottom), barW = 0;
        for (l.zoom = ZOOM; ; l.zoom--) {
            barW = size(l, b, bar);
            if (l.zoom == MIN_ZOOM || barW + l.w <= edge - 2 * MARGIN && l.h <= bottom - top) break;
        }
        float over = l.h;   // what the item and its bar take in height
        if (d != null) {
            l.dieZoom = DIE_ZOOM;
            while (true) {
                over = Math.max(l.h, Hud.BAR_INK_H * l.barZoom);
                if (over + GAP + d[3] * l.dieZoom <= bottom - top) break;
                if (l.zoom > MIN_ZOOM) { l.zoom--; barW = size(l, b, bar); }
                else if (l.dieZoom > DIE_MIN_ZOOM) l.dieZoom--;
                else break;
            }
            l.dieW = d[2] * l.dieZoom;
            l.dieH = d[3] * l.dieZoom;
        }
        float total = d == null ? l.h : over + GAP + l.dieH;
        l.barX = Math.round(Math.max(MARGIN, (edge - barW - l.w) / 2f));
        l.x = l.barX + barW;
        l.y = Math.round(Math.max(top, Math.min(MID_Y - total / 2f, bottom - total)));
        if (d != null) {
            l.dieX = Math.round(Math.max(MARGIN, l.x + (l.w - l.dieW) / 2f));
            // under the item; under the very highest trinkets there is no room for both even at the smallest
            // sizes, and there the die laps over the item's foot rather than cover the trinkets
            l.dieY = Math.min(l.y + over + GAP, bottom - l.dieH);
        }
        return l;
    }

    /** Sizes the item and its bar at l.zoom; returns the width the bar and its gap take. */
    private static float size(Layout l, int[] b, boolean bar) {
        l.w = b[2] * l.zoom;
        l.h = b[3] * l.zoom;
        l.barZoom = bar ? Math.max(1f, l.h / Hud.BAR_INK_H) : 0;
        return bar ? Hud.BAR_INK_W * l.barZoom + BAR_GAP : 0;
    }
}
