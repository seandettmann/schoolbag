package io.github.seandettmann.schoolbag.core;

/**
 * Two tables from the art bundle's data folder (made by
 * tools/artbundle/cut_goals.py from the game's own files), read once:
 * data/challenges.json, each challenge's goal icon (the game's Destination
 * icons), and data/killers.json, English names for monsters and bosses by
 * type and variant, for Isaac's lines that say what killed him; and
 * data/pools.json (tools/artbundle/cut_pools.py), which of ten item pools an item is in;
 * data/unlocks.json (tools/artbundle/cut_unlocks.py), each item's quality, unlock, transformations and tags.
 */
final class GameData {
    private GameData() {}

    private static Painter loadedFor;
    private static Json.J challenges = Json.J.NONE, killers = Json.J.NONE, pools = Json.J.NONE, unlocks = Json.J.NONE;

    private static void load(Painter p) {
        if (loadedFor == p) return;
        loadedFor = p;
        challenges = parse(p.data("data/challenges.json"));
        killers = parse(p.data("data/killers.json"));
        pools = parse(p.data("data/pools.json"));
        unlocks = parse(p.data("data/unlocks.json"));
    }

    private static Json.J parse(String raw) {
        if (raw == null) return Json.J.NONE;
        try { return Json.parse(raw); } catch (Exception e) { return Json.J.NONE; }
    }

    /** A challenge's goal icon (goal_mom, goal_heart...), or null: no challenge, or one the bundle doesn't know. */
    static String challengeGoal(Painter p, int challenge) {
        if (challenge <= 0) return null;
        load(p);
        String g = challenges.get(String.valueOf(challenge)).get("goal").str(null);
        return g != null && p.size(g) != null ? g : null;
    }

    /** A challenge's name as the game's challenges.xml gives it (English only: the game has no translations), or null. */
    static String challengeName(Painter p, int challenge) {
        if (challenge <= 0) return null;
        load(p);
        String n = challenges.get(String.valueOf(challenge)).get("name").str(null);
        return n == null || n.trim().isEmpty() ? null : n.trim();
    }

    /**
     * The game's string key for a goal icon's boss (the words the game uses for it in every language).
     * The Blue Baby goal's key says "???": the game doesn't name her either.
     */
    static String goalKey(String goal) {
        switch (goal == null ? "" : goal) {
            case "goal_mom": return "MOM";
            case "goal_heart": return "MOMS_HEART";
            case "goal_satan": return "SATAN";
            case "goal_isaac": return "ISAAC_NAME";
            case "goal_lamb": return "THE_LAMB";
            case "goal_bluebaby": return "BLUEBABY";
            case "goal_megasatan": return "MEGA_SATAN";
            case "goal_hush": return "HUSH";
            case "goal_delirium": return "DELIRIUM";
            case "goal_mother": return "MOTHER";
            case "goal_beast": return "THE_BEAST";
            default: return null;
        }
    }

    /**
     * What killed Isaac as a name ("Monstro", "Mom's Heart"), from the mod's
     * death.killer: its type, variant and subtype, then its type and variant,
     * then the type alone (variant 0), so a boss's parts (Mom's foot, Death's
     * scythe) take the boss's name. Null when the table has no name for it
     * (tears, fires, the player, a mod's monster...).
     */
    static String killer(Painter p, Json.J k) {
        if (!k.exists()) return null;
        int type = k.get("type").integer(), variant = k.get("variant").integer(), sub = k.get("subtype").integer();
        if (type <= 0) return null;
        load(p);
        String[] keys = {type + "." + variant + "." + sub, type + "." + variant, type + ".0"};
        for (String key : keys) {
            String n = killers.get(key).str(null);
            if (n != null && !n.trim().isEmpty()) return n.trim();
        }
        return null;
    }

    /**
     * The icons (pool_treasure, pool_shop...) of the pools an item is in, in the bundle's fixed order,
     * for the ten pools that are also a room (T17); empty for an item in none of them, and for a bundle
     * without data/pools.json or without the icon art. Only icons the bundle has are listed.
     */
    static java.util.List<String> itemPools(Painter p, int id) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (id <= 0) return out;
        load(p);
        for (Json.J name : pools.get(String.valueOf(id)).items()) {
            String region = "pool_" + name.str("");
            if (p.size(region) != null) out.add(region);
        }
        return out;
    }

    /** data/unlocks.json ({"items": {id: {q, a, f, t}}}), or NONE for a bundle without it. */
    static Json.J unlocks(Painter p) { load(p); return unlocks; }

    /** data/pools.json (item id to pool names), or NONE for a bundle without it. */
    static Json.J pools(Painter p) { load(p); return pools; }
}
