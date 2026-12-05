package io.github.seandettmann.schoolbag.core;

/**
 * The ground behind the page, from Settings > Backgrounds (docs/backgrounds-settings.md): the quiet wall (the
 * welcome page's pale wall, flat), or a flat dark brown, or the Basement's brown; over it the 12 special-room
 * looks, and/or the 24 per-floor looks (always the dark art), and a wall doodle layer. The default is the
 * quiet wall with room looks on. A look comes only from the room the player is in, so it never shows what the
 * game hides. Pure and Painter-only, so the app and the off-device checks share it.
 */
public final class Backdrops {
    private Backdrops() {}

    public static final String DEFAULT = "default";
    /** The bases (Ui.bgBase), and the names of the grounds in a key. */
    public static final String PALE = "pale", BROWN = "brown", BASEMENT = "basement";
    /** The planetarium's art is one piece, drawn once and scaled to cover the page. */
    static final String COVER = "planetarium";
    static final int COVER_W = 370, COVER_H = 326;
    /** How long a change of look takes to fade, in ms. */
    public static final long FADE_MS = 500;

    /** The wall doodle layers (art regions wd_<name>); Ui.wallDoodles is "off" or one of these. */
    public static final String[] WALL_DOODLES = {"title", "empty", "scatter"};

    /** The looks, in room.type order of their first type. */
    public static final String[] LOOKS = {"shop", "error", "secret", "arcade", "curse", "library", "sacrifice",
            "devil", "angel", "isaac", "barren", "dice", "planetarium"};

    /** The ordinary floor's looks (T24b), in the art's table order; the mirror world's two are invented. */
    public static final String[] FLOOR_LOOKS = {"basement", "cellar", "burning", "downpour", "dross", "mirror_downpour", "mirror_dross",
            "caves", "catacombs", "flooded", "mines", "ashpit", "depths", "necropolis", "dank", "mausoleum", "gehenna",
            "womb", "utero", "scarred", "corpse", "bluewomb", "darkroom", "chest", "home"};
    /** Ends a look that is a floor's look under the curse room's wash. */
    static final String CURSED = "/curse";

    /** Floor looks by stage pair (basement, caves, depths, womb families), indexed by stageType 0..5. */
    private static final String[][] ROWS = {
            {"basement", "cellar", "burning", null, "downpour", "dross"},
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
            case 1: return "basement";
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
    public static String floorLook(Json.J s) { return floorLook(s, false); }

    /**
     * The same; with plainFloor a special room's own backdrop (the shop's, the devil's, the angel's) is not read as
     * the floor's: the floor look is then the stage's, so the floor looks alone never show a room's art.
     */
    static String floorLook(Json.J s, boolean plainFloor) {
        String f = null;
        Json.J room = s.get("room");
        if (room.exists() && room.get("backdrop").exists()) f = lookOfBackdrop(room.get("backdrop").integer());
        if (plainFloor && isRoomLook(f)) f = null;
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
        return DEFAULT.equals(f) ? "basement" : f;
    }

    private static boolean isRoomLook(String look) {
        if (look == null) return false;
        for (String l : LOOKS) if (l.equals(look)) return true;
        return false;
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

    /** The ground's name: the base, except that the floor looks (always dark art) turn the pale base to brown. */
    public static String ground(Ui ui) {
        String base = ui == null ? PALE : ui.bgBase;
        if (!BROWN.equals(base) && !BASEMENT.equals(base)) base = PALE;
        return PALE.equals(base) && ui != null && ui.floorLooks ? BROWN : base;
    }

    /** The page is dark (light text, the dark art): a dark base, or the floor looks on. */
    public static boolean dark(Ui ui) { return !PALE.equals(ground(ui)); }

    /** What a ground is filled with: the pale wall's mean (its picture drawn over it), or a flat brown. */
    public static int fill(String ground) {
        return BROWN.equals(ground) ? Style.BROWN : BASEMENT.equals(ground) ? Style.BROWN_BASEMENT : Style.WALL_MEAN;
    }

    /** The look of this frame: DEFAULT unless in a run, with a player and a room, and a look is on. */
    public static String look(Json.J s, Ui ui) {
        if (ui != null && ui.outdated != null) return DEFAULT;
        if (s == null || !s.get("inRun").bool() || s.get("players").size() <= 0) return DEFAULT;
        Json.J room = s.get("room");
        if (!room.exists() || !room.get("type").exists()) return DEFAULT;
        boolean roomLooks = ui == null || ui.roomLooks, floorLooks = ui != null && ui.floorLooks;
        String t = lookOfType(room.get("type").integer());
        if (roomLooks && !DEFAULT.equals(t) && !"curse".equals(t)) return t;
        String f = floorLooks ? floorLook(s, !roomLooks) : DEFAULT;
        if (roomLooks && "curse".equals(t)) return DEFAULT.equals(f) ? "curse" : f + CURSED;
        return f;
    }

    /**
     * What the ground looks like this frame, as one string: ground, look and wall doodle ("pale:shop",
     * "brown:caves/curse+scatter"). The cache and the cross-fade are keyed by it, and draw() reads it.
     * s is null when there is no live run (the welcome page): the look is then the default.
     */
    public static String key(Json.J s, Ui ui) {
        String d = ui == null ? "off" : ui.wallDoodles;
        return ground(ui) + ":" + (s == null ? DEFAULT : look(s, ui)) + ("off".equals(d) ? "" : "+" + d);
    }

    /**
     * Fills the box with the key's ground, then its look's art over it, then its wall doodle. On the pale
     * ground, the wall picture and the room's tint (the wall alone when the look has none or the bundle lacks
     * it). On a dark one, the dark art (a flat brown where there is none), the curse's wash, and the doodle
     * added in light ink.
     */
    public static void draw(Painter p, String key, float x, float y, float w, float h) {
        int c = key.indexOf(':');
        String ground = c < 0 ? PALE : key.substring(0, c);
        String rest = c < 0 ? key : key.substring(c + 1);
        int plus = rest.indexOf('+');
        String look = plus < 0 ? rest : rest.substring(0, plus);
        p.rect(x, y, w, h, fill(ground));
        boolean dark = !PALE.equals(ground);
        if (!dark) {
            String region = "bd_" + look;
            int[] size = DEFAULT.equals(look) || "curse".equals(look) ? null : p.size(region);
            if (size == null) {
                if (p.size("bd_wall") != null) p.sprite("bd_wall", x, y, 4, 1f);   // 316 x 276 game pixels at 4x: the box
                if ("curse".equals(look)) p.rect(x, y, w, h, Style.CURSE_WASH);
            } else if (COVER.equals(look)) {
                float zoom = Math.max(w / size[0], h / size[1]);
                p.sprite(region, x + (w - size[0] * zoom) / 2f, y + (h - size[1] * zoom) / 2f, zoom, 1f);
            } else {
                p.tile(region, x, y, w, h, 3);
            }
        } else {
            boolean cursed = "curse".equals(look) || look.endsWith(CURSED);
            String base = look.endsWith(CURSED) ? look.substring(0, look.length() - CURSED.length()) : cursed ? DEFAULT : look;
            String region = "basement".equals(base) ? "floor_basement" : "bdd_" + base;
            int[] size = DEFAULT.equals(base) ? null : p.size(region);
            if (size != null && COVER.equals(base)) {
                float zoom = Math.max(w / size[0], h / size[1]);
                p.sprite(region, x + (w - size[0] * zoom) / 2f, y + (h - size[1] * zoom) / 2f, zoom, 1f);
            } else if (size != null) {
                p.tile(region, x, y, w, h, 3);
            }
            if (cursed) p.rect(x, y, w, h, Style.CURSE_WASH_DARK);
        }
        if (plus >= 0) {
            String region = "wd_" + rest.substring(plus + 1);
            int[] size = p.size(region);
            if (size == null) return;
            if (dark) p.spritePartAdd(region, 0, 0, size[0], size[1], x, y, 4, Style.WALL_DOODLE_DARK, Style.DOODLE_LIGHT_ADD);
            else p.sprite(region, x, y, 4, Style.WALL_DOODLE_PALE);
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
