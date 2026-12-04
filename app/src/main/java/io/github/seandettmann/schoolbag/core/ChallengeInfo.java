package io.github.seandettmann.schoolbag.core;

import java.util.List;

/**
 * The challenge pop-up (T12, Sean's decision Dec 4 2026): tap the challenge icon in the header and a
 * small paper opens in the middle of the screen with the challenge's name and its goal, the boss
 * whose icon the game shows under the pickups, named in the game's own words (the Blue Baby goal's
 * name is the game's "???"). Tap anywhere closes it. The paper is the game's, at 2x, cut short, turned upside down and tilted so it reads as its own scrap:
 * well inside the screen's margins and the pixel shift.
 */
final class ChallengeInfo {
    private ChallengeInfo() {}

    static final float PAPER_W = 640, PAPER_H = 364;           // the sheet's top 182 art rows at 2x
    static final float TEXT_W = 480;                           // the lettering's widest line, inside the inked edges
    static final float[] NAME_SIZES = {64, 56, 48};            // the name's sizes, tried in turn on one line
    static final float GOAL_SIZE = 56, GOAL_MIN = 40;
    static final float TILT = -2f;                             // degrees, the scrap lying askew on the page
    static final float LABEL = 40, HINT = 34;

    /** What the pop-up says and how it's laid out, so the checks measure exactly what's drawn. */
    static final class Layout {
        String goal, boss;         // goal icon region, the boss's name
        List<String> name;         // the challenge's name, one or two lines
        float nameSize, bossSize;
        Face bossFace;
        boolean cut;               // something had to be cut short with "…"
    }

    static Layout layout(Hud h, int challenge) {
        Painter p = h.p();
        Layout l = new Layout();
        l.goal = GameData.challengeGoal(p, challenge);
        String name = GameData.challengeName(p, challenge);
        if (l.goal == null) return null;
        if (name == null) name = "";
        l.nameSize = NAME_SIZES[0];
        for (float s : NAME_SIZES) {
            l.nameSize = s;
            if (p.width(Face.TITLE, s, name) <= TEXT_W) break;
        }
        if (p.width(Face.TITLE, l.nameSize, name) <= TEXT_W) l.name = java.util.Arrays.asList(name);
        else {
            l.name = Hud.wrap(p, Face.TITLE, l.nameSize, java.util.Arrays.asList(name.split(" ")), TEXT_W);
            if (l.name.size() > 2) {
                l.cut = true;
                l.name = java.util.Arrays.asList(l.name.get(0), h.fit(Face.TITLE, l.nameSize,
                        String.join(" ", l.name.subList(1, l.name.size())), TEXT_W));
            }
        }
        String key = GameData.goalKey(l.goal);
        l.boss = key == null ? "" : h.words().text("#" + key);
        l.bossFace = face(l.boss);
        int[] icon = p.size(l.goal);
        float room = TEXT_W - (icon == null ? 0 : icon[0] * 3) - 20;
        l.bossSize = GOAL_SIZE;
        while (l.bossSize > GOAL_MIN && p.width(l.bossFace, l.bossSize, l.boss) > room) l.bossSize -= 4;
        if (p.width(l.bossFace, l.bossSize, l.boss) > room) {
            l.cut = true;
            l.boss = h.fit(l.bossFace, l.bossSize, l.boss, room);
        }
        return l;
    }

    /** The game's lettering has Latin and Cyrillic; Japanese, Korean and Chinese take the system's font. */
    static Face face(String s) {
        for (char c : s.toCharArray()) if (c > 0x2FF && !(c >= 0x400 && c <= 0x4FF)) return Face.SYSTEM;
        return Face.TITLE;
    }

    static void draw(Hud h, int challenge) {
        Painter p = h.p();
        Ui ui = h.ui();
        Layout l = layout(h, challenge);
        if (l == null) { ui.challengeInfo = false; return; }
        float px = (Hud.W - PAPER_W) / 2f, py = (Hud.H - PAPER_H) / 2f;
        p.save();
        p.brightness(Hud.STATIC);
        p.rect(-24, -24, Hud.W + 48, Hud.H + 48, 0xA0000000);
        // its own scrap: the sheet's cut turned upside down (the nick on top, the folded corner at the
        // bottom left) and laid a little askew, so its edges are not the page's behind it
        p.rotate(TILT, Hud.W / 2f, Hud.H / 2f);
        p.save();
        p.rotate(180, Hud.W / 2f, Hud.H / 2f);
        p.spritePart("paper_blank", 0, 0, 320, 100, px, py, 2, 1f);
        p.spritePart("paper_blank", 0, 100, 320, 82, px, py + 200, 2, 1f);
        p.restore();
        int[] icon = p.size(l.goal);
        float nameH = l.nameSize + 8, goalH = 64;
        float total = l.name.size() * nameH + 22 + LABEL + 8 + goalH + 22 + HINT;
        float y = py + 30 + (PAPER_H - 30 - 34 - total) / 2f;   // upside down: the nick's margin is on top now
        for (String line : l.name) {
            h.centered(Face.TITLE, l.nameSize, nameH, line, px, y, PAPER_W, Hud.INK);
            y += nameH;
        }
        y += 22;
        h.centered(Face.SMALL, LABEL, LABEL, "Goal", px, y, PAPER_W, Hud.INK);
        y += LABEL + 8;
        float iw = icon[0] * 3, bw = p.width(l.bossFace, l.bossSize, l.boss);
        float x = px + (PAPER_W - (iw + 20 + bw)) / 2f;
        p.sprite(l.goal, x, y + (goalH - icon[1] * 3) / 2f, 3, 1f);
        h.text(l.bossFace, l.bossSize, goalH, l.boss, x + iw + 20, y, Hud.INK);
        y += goalH + 22;
        h.centered(Face.SMALL, HINT, HINT, "Tap to close", px, y, PAPER_W, Hud.INK);
        p.restore();
        // anywhere closes it; this hit is the last added, so it is found first
        ui.hit(-24, -24, Hud.W + 48, Hud.H + 48, () -> ui.challengeInfo = false);
    }
}
