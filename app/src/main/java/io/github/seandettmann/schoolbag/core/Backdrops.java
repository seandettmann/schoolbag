package io.github.seandettmann.schoolbag.core;

/**
 * The ground behind the page, from Settings > Backgrounds (docs/backgrounds-settings.md), one setting of three
 * values: Pale (the welcome page's pale wall, flat), Dirt (a flat dark brown) and Dynamic (the default: the
 * 24 dark per-floor looks and the 12 dark special-room looks over the brown). Over each, the wall doodle layer.
 * A look comes only from the room the player is in, so it never shows what the game hides. On the Ascent's
 * floors (T102) a dawn light grows from the top, floor by floor. Pure and
 * Painter-only, so the app and the off-device checks share it.
 */
public final class Backdrops {
    private Backdrops() {}

    public static final String DEFAULT = "default";
    /** The three values of Ui.bgMode, in the order a tap cycles them; also the first part of a key. */
    public static final String PALE = "pale", DIRT = "dirt", DYNAMIC = "dynamic";
    public static final String[] MODES = {PALE, DIRT, DYNAMIC};
    /** The planetarium's art is one piece, drawn once and scaled to cover the page. */
    static final String COVER = "planetarium";
    static final int COVER_W = 370, COVER_H = 326;
    /** How long a change of look takes to fade, in ms. */
    public static final long FADE_MS = 500;

    /**
     * The wall doodle layer every mode draws (art region wd_scatter) until the per-run variants come (T48);
     * a bundle without it draws none.
     */
    public static final String WALL_DOODLE = "scatter";
    /** T60: off. The 3DS parchment has doodles of its own; the keys and the art stay for the per-run variants (T48). */
    public static boolean WALL_DOODLES = false;

    /** The looks, in room.type order of their first type. */
    public static final String[] LOOKS = {"shop", "error", "secret", "arcade", "curse", "library", "sacrifice",
            "devil", "angel", "isaac", "barren", "dice", "planetarium"};

    /** The ordinary floor's looks (T24b), in the art's table order; the mirror world's two are invented. */
    public static final String[] FLOOR_LOOKS = {"basement", "cellar", "burning", "downpour", "dross", "mirror_downpour", "mirror_dross",
            "caves", "catacombs", "flooded", "mines", "ashpit", "depths", "necropolis", "dank", "mausoleum", "gehenna",
            "womb", "utero", "scarred", "corpse", "bluewomb", "darkroom", "chest", "home"};
    /** T103: the looks whose ground may carry decals (every floor look; Pale and Dirt never do). */
    static final java.util.Set<String> DECAL_LOOKS = new java.util.HashSet<>(java.util.Arrays.asList(FLOOR_LOOKS));
    /** T103: stamps per full screen, and the art screen they are placed on (the parchment's area is kept clear). */
    static final int DECAL_W = 414, DECAL_H = 360;

    /** Ends a look that is a floor's look under the curse room's wash. */
    static final String CURSED = "/curse";
    /** T102: ends a key whose ground has the Ascent's dawn, followed by the climb step, 0 to ASCENT_TOP. */
    static final String DAWN = "+dawn";
    static final int ASCENT_TOP = 6;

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
        return DEFAULT.equals(f) ? "basement" : f;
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

    /**
     * The mode a 0.4.4 install's Backgrounds settings become: a brown or basement base with the floor looks and the room looks both off is Dirt; the pale base with the floor
     * looks and the room looks both off is Pale; anything else (the defaults included) is Dynamic.
     */
    public static String migrate(String base, boolean floorLooks, boolean roomLooks) {
        if (("brown".equals(base) || "basement".equals(base)) && !floorLooks && !roomLooks) return DIRT;
        if ("pale".equals(base) && !floorLooks && !roomLooks) return PALE;
        return DYNAMIC;
    }

    /** The mode in force: Pale with no settings, Dynamic for a value this app does not know. */
    public static String mode(Ui ui) {
        if (ui == null) return PALE;
        for (String m : MODES) if (m.equals(ui.bgMode)) return m;
        return DYNAMIC;
    }

    /** The page is dark (light text, the dark art): every mode but Pale. */
    public static boolean dark(Ui ui) { return !PALE.equals(mode(ui)); }

    /** What a mode is filled with: the pale wall's mean (its picture drawn over it), or Dirt's flat brown. Dynamic has no fill of its own. */
    public static int fill(String mode) {
        return DIRT.equals(mode) ? Style.DIRT : Style.WALL_MEAN;
    }

    /**
     * The page is dark in this frame (light text, the dark art): Dirt, and Dynamic with a look. Pale, and Dynamic with
     * no look (the pale wall is what it draws then), are not. s is the live run's state, or null when there is none
     * (what key() gets).
     */
    public static boolean dark(Json.J s, Ui ui) {
        String mode = mode(ui);
        if (PALE.equals(mode)) return false;
        return !(DYNAMIC.equals(mode) && DEFAULT.equals(s == null ? DEFAULT : look(s, ui)));
    }

    /**
     * The look of this frame: DEFAULT unless in a run, with a player and a room, and the mode is Dynamic. Then a
     * special room's own look wins; otherwise the floor's, and the curse room is the floor's look under a wash.
     */
    public static String look(Json.J s, Ui ui) {
        if (ui != null && ui.outdated != null) return DEFAULT;
        if (s == null || !s.get("inRun").bool() || s.get("players").size() <= 0) return DEFAULT;
        Json.J room = s.get("room");
        if (!room.exists() || !room.get("type").exists()) return DEFAULT;
        if (!DYNAMIC.equals(mode(ui))) return DEFAULT;
        String t = lookOfType(room.get("type").integer());
        if (!DEFAULT.equals(t) && !"curse".equals(t)) return t;
        String f = floorLook(s);
        return "curse".equals(t) ? f + CURSED : f;
    }

    /**
     * What the ground looks like this frame, as one string: mode, look and wall doodle ("pale:default+scatter",
     * "dynamic:caves/curse+scatter"), and on an Ascent floor the dawn's step ("...+scatter+dawn3"). The cache and the
     * cross-fade are keyed by it, and draw() reads it.
     * s is null when there is no live run (the welcome page): the look is then the default.
     */
    public static String key(Json.J s, Ui ui) {
        String look = s == null ? DEFAULT : look(s, ui);
        if (s != null && ui != null && DYNAMIC.equals(mode(ui))) {
            String base = look.endsWith(CURSED) ? look.substring(0, look.length() - CURSED.length()) : look;
            int seed = ui.decals.seedFor(s);
            if (seed != 0 && DECAL_LOOKS.contains(base) && base.equals(floorLook(s)))
                look = look + "@" + Integer.toHexString(seed) + (ui.decals.count() == Decals.VERY_SPARSE ? "~" : "");
        }
        return mode(ui) + ":" + look + "+" + WALL_DOODLE + dawn(s, look);
    }

    /**
     * T102: the key's dawn part. Only over a floor's own look (an ordinary or a curse room, never a special room's),
     * only in a look (so never Pale or Dirt), and only when the mod sends floor.ascent: not on the Dad's Note floor
     * or at Home.
     */
    private static String dawn(Json.J s, String look) {
        if (DEFAULT.equals(look) || !s.get("floor").get("ascent").exists()) return "";
        String t = lookOfType(s.get("room").get("type").integer());
        if (!DEFAULT.equals(t) && !"curse".equals(t)) return "";
        return DAWN + Math.max(0, Math.min(ASCENT_TOP, s.get("floor").get("ascent").integer()));
    }

    /**
     * Draws the key's ground, then the wall doodle. Pale, and Dynamic with no look: the wall picture over the
     * wall's mean colour. Dirt: the flat brown, then the doodle added in light ink. Dynamic with a look: no fill at
     * all, the look's dark art covers the box (it is fully opaque), then the curse's wash and the light doodle. Dirt's
     * brown is Dirt's alone.
     */
    public static void draw(Painter p, String key, float x, float y, float w, float h) {
        int c = key.indexOf(':');
        String mode = c < 0 ? PALE : key.substring(0, c);
        String rest = c < 0 ? key : key.substring(c + 1);
        int step = -1, dawnAt = rest.indexOf(DAWN);
        if (dawnAt >= 0) {
            step = Integer.parseInt(rest.substring(dawnAt + DAWN.length()));
            rest = rest.substring(0, dawnAt);
        }
        int plus = rest.indexOf('+');
        String look = plus < 0 ? rest : rest.substring(0, plus);
        int seed = 0, count = Decals.SPARSE;
        int at = look.indexOf('@');
        if (at >= 0) {   // T103: the roll's seed ends the look ("caves/curse@1f3a"); "~": very sparse
            String hex = look.substring(at + 1);
            if (hex.endsWith("~")) { count = Decals.VERY_SPARSE; hex = hex.substring(0, hex.length() - 1); }
            seed = Integer.parseUnsignedInt(hex, 16);
            look = look.substring(0, at);
        }
        boolean dark = !PALE.equals(mode) && !(DYNAMIC.equals(mode) && DEFAULT.equals(look));
        if (!dark) {
            p.rect(x, y, w, h, Style.WALL_MEAN);
            if (p.size("bd_wall") != null) p.sprite("bd_wall", x, y, 4, 1f);   // 316 x 276 game pixels at 4x: the box
        } else {
            if (DIRT.equals(mode)) p.rect(x, y, w, h, Style.DIRT);
            boolean cursed = "curse".equals(look) || look.endsWith(CURSED);
            String base = look.endsWith(CURSED) ? look.substring(0, look.length() - CURSED.length()) : cursed ? DEFAULT : look;
            String region = "basement".equals(base) ? "floor_basement" : "bdd_" + base;
            int[] size = DEFAULT.equals(base) ? null : p.size(region);
            if (size != null && COVER.equals(base)) {
                float zoom = Math.max(w / size[0], h / size[1]);
                p.sprite(region, x + (w - size[0] * zoom) / 2f, y + (h - size[1] * zoom) / 2f, zoom, 1f);
            } else if (size != null) {
                p.tile(region, x, y, w, h, 3);
                if (seed != 0) stamp(p, base, seed, count, x, y, w, h);
            }
            if (step >= 0) dawnLight(p, step, x, y, w, h);
            if (cursed) p.rect(x, y, w, h, Style.CURSE_WASH_DARK);
        }
        if (plus >= 0 && WALL_DOODLES) {
            String region = "wd_" + rest.substring(plus + 1);
            int[] size = p.size(region);
            if (size == null) return;
            if (dark) p.spritePartAdd(region, 0, 0, size[0], size[1], x, y, 4, Style.WALL_DOODLE_DARK, Style.DOODLE_LIGHT_ADD);
            else p.sprite(region, x, y, 4, Style.WALL_DOODLE_PALE);
        }
    }

    /**
     * T102: the dawn at the end of the Ascent, rows of one art pixel from the top of the box. Each step is brighter
     * and reaches further down: from the top third's third to past the whole box.
     */
    static void dawnLight(Painter p, int step, float x, float y, float w, float h) {
        float rows = h / 3f, climb = step / (float) ASCENT_TOP;
        float peak = 0.06f + 0.82f * climb, reach = (0.35f + 0.8f * climb) * rows;
        for (int r = 0; r < rows; r++) {
            float t = (float) Math.pow(Math.max(0, Math.min(1, 1 - (r + 0.5f) / reach)), 0.9);
            int alpha = Math.round(peak * t * 255);
            if (alpha > 0) p.rect(x, y + r * 3, w, Math.min(3, h - r * 3), (alpha << 24) | Style.DAWN);
        }
    }

    /**
     * T103: the floor's own bones, plants and rubble (art regions dc_<look>_<i>) stamped sparsely on the ground:
     * count places at random on the 414 x 360 art screen, none under the parchment, the same places for the
     * same seed. A bundle without the regions draws none.
     */
    static void stamp(Painter p, String base, int seed, int count, float x, float y, float w, float h) {
        int n = 0;
        while (p.size("dc_" + base + "_" + n) != null) n++;
        if (n == 0) return;
        java.util.Random r = new java.util.Random(seed);
        float ox = x + (w - DECAL_W * 3) / 2f, oy = y + (h - DECAL_H * 3) / 2f;
        int[][] at = new int[count][];
        for (int i = 0; i < count; ) {
            int ax = r.nextInt(DECAL_W), ay = r.nextInt(DECAL_H);
            if (ax > 70 && ax < DECAL_W - 100 && ay > 80 && ay < DECAL_H - 75) continue;
            at[i++] = new int[]{ax, ay};
        }
        for (int[] a : at) p.sprite("dc_" + base + "_" + r.nextInt(n), ox + a[0] * 3, oy + a[1] * 3, 3, 1f);
    }

    /**
     * F1: whether a change of look shows at once. At the app's start, a run joined or begun (snapFlag), and with no run
     * (the run ending, the welcome page) unless the Backgrounds setting itself changed: that crossfades, in a run or not.
     */
    public static boolean snap(boolean snapFlag, boolean live, boolean settingChanged) {
        return snapFlag || (!live && !settingChanged);
    }

    /** F1: the length of the fade a change starts: 600 ms for a setting change or a floor change, else a room change's 500. */
    public static long fadeMs(boolean settingChanged, boolean floorFading) {
        return settingChanged || floorFading ? FloorFade.MS : FADE_MS;
    }

    /** Smoothstep 0 to 1 over FADE_MS: the new look's opacity this long after the change. */
    public static float fadeAlpha(long elapsedMs) { return fadeAlpha(elapsedMs, FADE_MS); }

    /** The same over a given length (F1: 600 ms on a floor change and when the Backgrounds setting changes). */
    public static float fadeAlpha(long elapsedMs, long ms) {
        if (elapsedMs <= 0) return 0f;
        if (elapsedMs >= ms) return 1f;
        float t = elapsedMs / (float) ms;
        return t * t * (3 - 2 * t);
    }

    /**
     * Which look is showing and which is fading out under it. A change of look fades over FADE_MS,
     * unless snap (app start, continue, rejoin, a new run, the setting changed, the run ending):
     * then it is there at once. A change to the look already showing does nothing.
     */
    public static final class Fade {
        private String cur, prev;
        private long since, ms = FADE_MS;

        /** The look to show now; snap skips the fade. */
        public void set(String look, long now, boolean snap) { set(look, now, snap, FADE_MS); }

        /** The same, with the length of the fade a change starts now. */
        public void set(String look, long now, boolean snap, long fadeMs) {
            if (cur == null || snap) { cur = look; prev = null; return; }
            if (look.equals(cur)) return;
            prev = cur;
            cur = look;
            since = now;
            ms = fadeMs;
        }

        public String current() { return cur == null ? DEFAULT : cur; }

        /** The look fading out under current(), or null when not fading. */
        public String previous(long now) { return fading(now) ? prev : null; }

        public boolean fading(long now) { return prev != null && now - since < ms; }

        /** Opacity of current() over previous(). */
        public float alpha(long now) { return prev == null ? 1f : fadeAlpha(now - since, ms); }
    }
}
