package io.github.seandettmann.schoolbag.core;

/**
 * HUD gaps 9: the actives whose HUD picture changes with the game's state. Their frames are in the bundle as
 * items/&lt;100000 + id * 100 + frame&gt; (tools/artbundle/cut_hudactives.py); without one, the item's own picture draws.
 */
final class ActiveLook {
    static final int EVERYTHING_JAR = 720, FLIP = 711, MAMA_MEGA = 483, NECRONOMICON = 35;
    private static final int TAINTED_LAZARUS_DEAD = 38, JAR_CHARGES = 12;

    private ActiveLook() {}

    /** The frame of its HUD sheet an active shows, or -1 for its own picture. */
    static int frame(Json.J active, Json.J player) {
        switch (active.get("id").integer()) {
            case EVERYTHING_JAR: return 1 + Math.max(0, Math.min(JAR_CHARGES, active.get("charge").integer()));
            case FLIP: return player.get("type").integer() == TAINTED_LAZARUS_DEAD ? 1 : -1;
            case MAMA_MEGA: return player.get("pickups").get("goldenBomb").bool() ? 1 : -1;
            case NECRONOMICON: return active.get("powered").bool() ? 1 : -1;
            default: return -1;
        }
    }

    /** The picture to draw: the frame's when the bundle has it, else the item's own id. */
    static int picture(Painter p, Json.J active, Json.J player) {
        int id = active.get("id").integer(), f = frame(active, player);
        if (f < 0) return id;
        int look = 100000 + id * 100 + f;
        return p.pictureBounds("items", look) != null ? look : id;
    }
}
