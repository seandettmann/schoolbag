package io.github.seandettmann.schoolbag.core;

/**
 * The wall behind the page: the quiet wall (the welcome page's pale wall, flat, with no doodles) for
 * every floor and ordinary room, or, in a special room, that room's own floor tinted onto the same
 * tones (T19c; Dec 4 2026: the dark basement tile and the per-floor looks are gone). It comes only
 * from the room the player is in, so it never shows what the game hides. Pure and Painter-only, so the app and the off-device checks share it.
 */
public final class Backdrops {
    private Backdrops() {}

    public static final String DEFAULT = "default";
    public static final int FLOOR = 0xFFC4B4AA;   // the wall's mean colour: what shows if the bundle has no bd_wall
    /** The curse room has no art of its own: the wall under a pale rose wash. */
    static final int CURSE_WASH = 0x509A3A55;
    /** The planetarium's art is one piece, drawn once and scaled to cover the page. */
    static final String COVER = "planetarium";
    static final int COVER_W = 370, COVER_H = 326;
    /** How long a change of look takes to fade, in ms. */
    public static final long FADE_MS = 500;

    /** The looks, in room.type order of their first type. */
    public static final String[] LOOKS = {"shop", "error", "secret", "arcade", "curse", "library", "sacrifice",
            "devil", "angel", "isaac", "barren", "dice", "planetarium"};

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
        return lookOfType(room.get("type").integer());
    }

    /** Fills the box with the wall, then the look's art over it (the wall alone when the look has none or the bundle lacks it). */
    public static void draw(Painter p, String look, float x, float y, float w, float h) {
        p.rect(x, y, w, h, FLOOR);
        String region = "bd_" + look;
        int[] size = DEFAULT.equals(look) || "curse".equals(look) ? null : p.size(region);
        if (size == null) {
            if (p.size("bd_wall") != null) p.sprite("bd_wall", x, y, 4, 1f);   // 316 x 276 game pixels at 4x: the box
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
