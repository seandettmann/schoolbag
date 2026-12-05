package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The challenge's name and goal, or a curse's name (T12, Sean's decision Dec 4 2026, second version): tap the challenge
 * icon in the header and the strip under the page, where the pockets and trinkets (Map) or the item's
 * card (Items, Room) are, shows the challenge's name on the left and its goal on the right, the game's
 * own goal icon and the boss's name in the game's words (the Blue Baby goal's name is the game's "???").
 * While it shows, it takes the strip over: what the strip held is not drawn (and so not tappable).
 * It closes on a tap on the icon or on the strip, on a change of tab, when the run or the challenge
 * ends, and by itself after SHOW_MS. No overlay, no dimming: the page is left as it is.
 */
final class ChallengeInfo {
    private ChallengeInfo() {}

    /** How long the strip keeps showing it when nobody taps (ms). */
    static final long SHOW_MS = 6000;

    static final float X0 = TabMap.STRIP_X0, X1 = TabMap.STRIP_X1;   // the strip between its torn edges
    static final float WIDTH = X1 - X0;
    static final float HEIGHT = 136;                                  // the strip's paper, with margins (as the pocket names)
    static final float GAP = 40;                                      // between the name and the goal
    static final float ICON_GAP = 16;                                 // between the goal icon and the boss's name
    static final float ICON_ZOOM = 3;
    static final float[] NAME_SIZES = {60, 40};                       // on the title font's grid; 40 only if all else fails
    static final float[] BOSS_SIZES = {48, 32};                       // on the small font's grid

    /** What it says and how it's laid out, so the checks measure exactly what's drawn. */
    static final class Layout {
        String goal;               // the goal icon's region
        List<String> name;         // the challenge's name, one or two lines
        List<String> boss;         // the boss's name, one or two lines
        float nameSize, nameLead, bossSize, bossLead;
        Face bossFace, nameFace;
        float nameW, groupW;       // the room the name has; the goal's icon and name together
        boolean cut;               // something had to be cut short with "…" (never wanted)
        float nameWidest, bossWidest;
        float nameX, goalX;        // where the name and the goal start: one group centred in the strip, or the strip's ends if too wide
    }

    /** The challenge's name, and its goal's icon and boss. */
    static Layout layout(Hud h, int challenge) {
        Painter p = h.p();
        String goal = GameData.challengeGoal(p, challenge);
        if (goal == null) return null;
        String name = GameData.challengeName(p, challenge);
        String key = GameData.goalKey(goal);
        return layout(h, name == null ? "" : name, goal, key == null ? "" : h.words().text("#" + key));
    }

    /** A curse's name (the game's own string, "!" and all) and its icon; no description: the game's strings have none. */
    static Layout curseLayout(Hud h, int index) {
        String icon = "curse_" + (index + 1);
        if (h.p().size(icon) == null) return null;
        return layout(h, h.words().text("#CURSE_OF_" + Floors.CURSES[index] + "_NAME"), icon, null);
    }

    /** boss null: the icon alone on the right. */
    static Layout layout(Hud h, String name, String icon, String boss) {
        Painter p = h.p();
        Layout l = new Layout();
        l.goal = icon;
        l.nameFace = face(name) == Face.SYSTEM ? Face.SYSTEM : Face.TITLE;
        boolean noBoss = boss == null;
        if (noBoss) boss = "";
        l.bossFace = face(boss);
        int[] sz = p.size(l.goal);
        float iw = sz == null ? 0 : sz[0] * ICON_ZOOM;

        // the goal first, on the right: the biggest size at which the boss's name takes one line within
        // 40% of the strip, else two lines (the name then gets what is left)
        float maxGroup = WIDTH * 0.4f, room = maxGroup - iw - ICON_GAP;
        l.bossSize = BOSS_SIZES[BOSS_SIZES.length - 1];
        l.boss = Arrays.asList(boss);
        for (float s : BOSS_SIZES) {
            if (p.width(l.bossFace, s, boss) <= room) { l.bossSize = s; break; }
        }
        if (p.width(l.bossFace, l.bossSize, boss) > room) {
            for (float s : BOSS_SIZES) {
                List<String> lines = Hud.wrap(p, l.bossFace, s, Arrays.asList(boss.split(" ")), room);
                l.bossSize = s;
                l.boss = lines;
                if (lines.size() <= 2 && widest(p, l.bossFace, s, lines) <= room) break;
            }
        }
        l.bossLead = Math.round(l.bossSize * 1.1f);
        l.bossWidest = widest(p, l.bossFace, l.bossSize, l.boss);
        if (noBoss) { l.boss = new ArrayList<>(); l.bossWidest = 0; }
        l.groupW = noBoss ? iw : iw + ICON_GAP + l.bossWidest;
        l.nameW = WIDTH - GAP - l.groupW;

        // then the name: one line at 60, else two lines at the biggest size that fits the height
        l.name = Arrays.asList(name);
        l.nameSize = NAME_SIZES[NAME_SIZES.length - 1];
        boolean done = false;
        for (float s : NAME_SIZES) {
            if (s == NAME_SIZES[NAME_SIZES.length - 1]) break;
            if (p.width(l.nameFace, s, name) <= l.nameW) { l.nameSize = s; done = true; break; }
        }
        if (!done) {
            for (float s : NAME_SIZES) {
                List<String> lines = Hud.wrap(p, l.nameFace, s, Arrays.asList(name.split(" ")), l.nameW);
                l.nameSize = s;
                l.name = lines;
                if (lines.size() <= 2 && widest(p, l.nameFace, s, lines) <= l.nameW && lines.size() * (s + 4) <= HEIGHT) break;
            }
        }
        if (l.name.size() > 2) {   // never wanted: the check fails on it
            l.cut = true;
            l.name = Arrays.asList(l.name.get(0), h.fit(l.nameFace, l.nameSize,
                    String.join(" ", l.name.subList(1, l.name.size())), l.nameW));
        }
        l.nameLead = l.nameSize + 4;
        l.nameWidest = widest(p, l.nameFace, l.nameSize, l.name);
        float group = l.nameWidest + GAP + l.groupW;
        if (group < WIDTH) { l.nameX = X0 + (WIDTH - group) / 2f; l.goalX = l.nameX + l.nameWidest + GAP; }
        else { l.nameX = X0; l.goalX = X1 - l.groupW; }   // as wide as the strip: the name left, the goal right
        return l;
    }

    private static float widest(Painter p, Face f, float size, List<String> lines) {
        float w = 0;
        for (String s : lines) w = Math.max(w, p.width(f, size, s));
        return w;
    }

    /** The game's lettering has Latin and Cyrillic; Japanese, Korean and Chinese take the system's font. */
    static Face face(String s) {
        for (char c : s.toCharArray()) if (c > 0x2FF && !(c >= 0x400 && c <= 0x4FF)) return Face.SYSTEM;
        return Face.SMALL;
    }

    /**
     * Called every frame before the tab is drawn: closes the info when it must (nothing to show, the
     * run is over, the tab changed, the floor changed, the time is up), starts its clock on its first
     * frame, and asks to be drawn again when the time is up. True while it shows.
     */
    static boolean update(Hud h, Json.J s, int challenge, boolean dead) {
        Ui ui = h.ui();
        if (!ui.infoOpen()) return false;
        Json.J floor = s.get("floor");
        String where = floor.get("stage").integer() + ":" + floor.get("stageType").integer();
        boolean gone = dead;
        if (ui.challengeInfo) gone |= GameData.challengeGoal(h.p(), challenge) == null;
        else gone |= (floor.get("curses").integer() & (1 << ui.curseInfo)) == 0;
        if (gone) { ui.closeInfo(); return false; }
        if (ui.challengeInfoSince < 0) {          // its first frame: the clock starts, on this tab and floor
            ui.challengeInfoSince = h.now();
            ui.challengeInfoTab = ui.tab;
            ui.curseInfoFloor = where;
        } else if (!ui.tab.equals(ui.challengeInfoTab) || !where.equals(ui.curseInfoFloor)
                || h.now() - ui.challengeInfoSince >= SHOW_MS) {
            ui.closeInfo();
            return false;
        }
        ui.wake(ui.challengeInfoSince + SHOW_MS);
        return true;
    }

    /** Draws it in the strip (the caller has the page's offset applied) and takes the strip's taps. */
    static void draw(Hud h, Json.J s, int challenge) {
        Painter p = h.p();
        Ui ui = h.ui();
        Layout l = ui.challengeInfo ? layout(h, challenge) : curseLayout(h, ui.curseInfo);
        if (l == null) { ui.closeInfo(); return; }
        boolean map = ui.tab.equals("map");
        float cy = map ? TabMap.STRIP_MID : Hud.CARD_MID;   // the item card sits a little higher on Items and Room
        // the name, on the left
        float top = cy - l.name.size() * l.nameLead / 2f;
        for (String line : l.name) {
            h.text(l.nameFace, l.nameSize, l.nameLead, line, l.nameX, top, Style.INK_1);
            top += l.nameLead;
        }
        // on the right: the icon (a challenge's goal, or the curse's own), then the boss's name
        int[] icon = p.size(l.goal);
        float ix = l.goalX;
        if (icon != null) p.sprite(l.goal, ix, cy - icon[1] * ICON_ZOOM / 2f, (int) ICON_ZOOM, 1f);
        float tx = ix + (icon == null ? 0 : icon[0] * ICON_ZOOM) + ICON_GAP;
        float by = cy - l.boss.size() * l.bossLead / 2f + TabMap.STRIP_TEXT_DY;
        for (String line : l.boss) {
            h.text(l.bossFace, l.bossSize, l.bossLead, line, tx, by, Style.INK_1);
            by += l.bossLead;
        }
        // a tap on the strip closes it (the strip's own taps are not drawn while this shows)
        if (map) ui.hit(Hud.MX + X0 - 30, Hud.MY + TabMap.SHEET_BOTTOM + 4, WIDTH + 60, 190, ui::closeInfo);
        else ui.hit(Hud.MX + X0 - 30, Hud.MY + cy - 112, WIDTH + 60, 224, ui::closeInfo);   // where the card's tap is
    }
}
