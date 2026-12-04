package io.github.seandettmann.schoolbag.core;

/**
 * The floor behind the page: today's basement tile, or, in a special room, that room's own floor
 * (T19c), or the floor's look (T24b, from room.backdrop, else floor.stage/stageType). It comes only
 * from the room the player is in, so it never shows what the game hides. Pure and Painter-only, so the app and the off-device checks share it.
 */
public final class Backdrops {
    private Backdrops() {}

    public static final String DEFAULT = "default";
    public static final int FLOOR = 0xFF1D1410;
    /** The curse room has no art of its own: today's floor under a dark red wash. */
    static final int CURSE_WASH = 0x59180010;
    /** The planetarium's art is one piece, drawn once and scaled to cover the page. */
    static final String COVER = "planetarium";
    static final int COVER_W = 370, COVER_H = 326;
    /** How long a change of look takes to fade, in ms. */
    public static final long FADE_MS = 500;

    /** The looks, in room.type order of their first type. */
    public static final String[] LOOKS = {"shop", "error", "secret", "arcade", "curse", "library", "sacrifice",
            "devil", "angel", "isaac", "barren", "dice", "planetarium"};

    /** The ordinary floor's looks (T24b), in the art's table order; the mirror world's two are invented. */
    public static final String[] FLOOR_LOOKS = {"cellar", "burning", "downpour", "dross", "mirror_downpour", "mirror_dross",
            "caves", "catacombs", "flooded", "mines", "ashpit", "depths", "necropolis", "dank", "mausoleum", "gehenna",
            "womb", "utero", "scarred", "corpse", "bluewomb", "darkroom", "chest", "home"};
    /** Ends a look that is a floor's look under the curse room's wash. */
    static final String CURSED = "/curse";

    /** Floor looks by stage pair (basement, caves, depths, womb families), indexed by stageType 0..5. */
    private static final String[][] ROWS = {
            {DEFAULT, "cellar", "burning", null, "downpour", "dross"},
            {"caves", "catacombs", "flooded", null, "mines", "ashpit"},
            {"depths", "necropolis", "dank", null, "mausoleum", "gehenna"},
            {"womb", "utero", "scarred", null, "corpse", "corpse"}};

    private static String row(int index, int type) {
        String[] r = ROWS[index];
        return type >= 0 && type < r.length && r[type] != null ? r[type] : r[0];
    }

    /** The floor look of a backdrop id (the game's BackdropType), or null when the id is not an ordinary floor's. */
    public static String lookOfBackdrop(int id) {
        switch (id) {
            case 1: return DEFAULT;
            case 2: return "cellar";
            case 3: return "burning";
            case 4: return "caves";
            case 5: return "catacombs";
            case 6: return "flooded";
            case 7: return "depths";
            case 8: return "necropolis";
            case 9: return "dank";
            case 10: return "womb";
            case 11: return "utero";
            case 12: return "scarred";
            case 13: return "bluewomb";
            case 14: return "devil";
            case 15: return "angel";
            case 16: return "darkroom";
            case 17: return "chest";
            case 20: case 28: return "shop";
            case 31: return "downpour";
            case 32: case 58: return "mines";
            case 33: case 40: case 41: case 42: return "mausoleum";
            case 34: case 43: case 44: case 48: return "corpse";
            case 45: return "dross";
            case 46: case 59: return "ashpit";
            case 47: return "gehenna";
            case 49: case 50: case 51: case 52: case 53: case 54: return "home";
            default: return null;
        }
    }

    /** The floor look of floor.stage and floor.stageType (the way Floors names them); DEFAULT for anything unknown. */
    public static String lookOfStage(int stage, int type, boolean greed) {
        if (greed) {
            if (stage >= 1 && stage <= 4) return row(stage - 1, type);
            return stage == 5 ? "devil" : stage == 6 || stage == 7 ? "shop" : DEFAULT;
        }
        if (stage >= 1 && stage <= 8) return row((stage - 1) / 2, type);
        switch (stage) {
            case 9: return "bluewomb";
            case 10: return type == 1 ? "angel" : "devil";
            case 11: return type == 1 ? "chest" : "darkroom";
            case 13: return "home";
            default: return DEFAULT;
        }
    }

    /** The look of the floor the player is on: the room's backdrop first, else the stage row; the mirror world's downpour and dross. */
    public static String floorLook(Json.J s) {
        String f = null;
        Json.J room = s.get("room");
        if (room.exists() && room.get("backdrop").exists()) f = lookOfBackdrop(room.get("backdrop").integer());
        if (f == null) {
            Json.J floor = s.get("floor");
            boolean greed = s.get("run").get("difficulty").integer() >= 2;
            f = floor.exists() && floor.get("stage").exists()
                    ? lookOfStage(floor.get("stage").integer(), floor.get("stageType").integer(), greed) : DEFAULT;
        }
        if (s.get("map").get("mirrored").bool()) {
            if ("downpour".equals(f)) f = "mirror_downpour";
            else if ("dross".equals(f)) f = "mirror_dross";
        }
        return f;
    }

    /** The look for a room type: DEFAULT for every type without one (black market, ultra secret, ordinary rooms). */
    public static String lookOfType(int type) {
        switch (type) {
            case 2: return "shop";
            case 3: return "error";
            case 7: case 8: return "secret";
            case 9: return "arcade";
            case 10: return "curse";
            case 12: return "library";
            case 13: return "sacrifice";
            case 14: return "devil";
            case 15: return "angel";
            case 18: return "isaac";
            case 19: return "barren";
            case 21: return "dice";
            case 24: return "planetarium";
            default: return DEFAULT;
        }
    }

    /** The look of this frame: DEFAULT unless in a run, with a player and a room, and the setting is on. */
    public static String look(Json.J s, Ui ui) {
        if (ui != null && (!ui.roomBackdrops || ui.outdated != null)) return DEFAULT;
        if (s == null || !s.get("inRun").bool() || s.get("players").size() <= 0) return DEFAULT;
        Json.J room = s.get("room");
        if (!room.exists() || !room.get("type").exists()) return DEFAULT;
        String t = lookOfType(room.get("type").integer());
        if (DEFAULT.equals(t)) return floorLook(s);
        if ("curse".equals(t)) {
            String f = floorLook(s);
            return DEFAULT.equals(f) ? "curse" : f + CURSED;
        }
        return t;
    }

    /** Fills the box with the floor, then the look's art over it (today's tile when the look has none or the bundle lacks it). */
    public static void draw(Painter p, String look, float x, float y, float w, float h) {
        p.rect(x, y, w, h, FLOOR);
        if (look.endsWith(CURSED)) { // a floor's look under the curse room's wash
            draw(p, look.substring(0, look.length() - CURSED.length()), x, y, w, h);
            p.rect(x, y, w, h, CURSE_WASH);
            return;
        }
        String region = "bd_" + look;
        int[] size = DEFAULT.equals(look) || "curse".equals(look) ? null : p.size(region);
        if (size == null) {
            p.tile("floor_basement", x, y, w, h, 3);
            if ("curse".equals(look)) p.rect(x, y, w, h, CURSE_WASH);
        } else if (COVER.equals(look)) {
            float zoom = Math.max(w / size[0], h / size[1]);
            p.sprite(region, x + (w - size[0] * zoom) / 2f, y + (h - size[1] * zoom) / 2f, zoom, 1f);
        } else {
            p.tile(region, x, y, w, h, 3);
        }
    }

    /** Smoothstep 0 to 1 over FADE_MS: the new look's opacity this long after the change. */
    public static float fadeAlpha(long elapsedMs) {
        if (elapsedMs <= 0) return 0f;
        if (elapsedMs >= FADE_MS) return 1f;
        float t = elapsedMs / (float) FADE_MS;
        return t * t * (3 - 2 * t);
    }

    /**
     * Which look is showing and which is fading out under it. A change of look fades over FADE_MS,
     * unless snap (app start, continue, rejoin, a new run, the setting changed, the run ending):
     * then it is there at once. A change to the look already showing does nothing.
     */
    public static final class Fade {
        private String cur, prev;
        private long since;

        /** The look to show now; snap skips the fade. */
        public void set(String look, long now, boolean snap) {
            if (cur == null || snap) { cur = look; prev = null; return; }
            if (look.equals(cur)) return;
            prev = cur;
            cur = look;
            since = now;
        }

        public String current() { return cur == null ? DEFAULT : cur; }

        /** The look fading out under current(), or null when not fading. */
        public String previous(long now) { return fading(now) ? prev : null; }

        public boolean fading(long now) { return prev != null && now - since < FADE_MS; }

        /** Opacity of current() over previous(). */
        public float alpha(long now) { return prev == null ? 1f : fadeAlpha(now - since); }
    }
}
