package io.github.seandettmann.schoolbag.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/**
 * T96: the passive run icon area (PassiveIcons, Hud.passiveTop). With the real art and the two pocket cases (two cards; a card and a
 * pill): the area starts within 3 points of the mock-up's y 320 under two cards; 2, 3 and 4 icons draw at 4x playing and 3x, 3x, 2x
 * paused; 10 fit the band at 2x and an 11th is hidden; no icon rect meets the Gamekid (paused), the pocket items' drawn pixels or the
 * Map tab; the re-flow's first and last frames are the two static layouts; names() reads run.difficulty, passives and floor.curses.
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.PassiveCheck <art bundle>
 */
public final class PassiveCheck {
    static int bad = 0;

    static void ok(boolean c, String what) {
        if (!c) { bad++; System.out.println("FAIL " + what); } else System.out.println("ok   " + what);
    }

    static Json.J card(int id) { return Json.parse("{\"kind\":\"card\",\"id\":" + id + "}"); }
    static Json.J pill(int color) { return Json.parse("{\"kind\":\"pill\",\"color\":" + color + "}"); }

    /** Whether the rect (x, y, w, h) holds a drawn pixel of the art (z points a pixel, corner (ox, oy)). */
    static boolean hits(Painter p, Switch.Art a, float ox, float oy, float x, float y, float w, float h) {
        for (int j = 0; j < a.sh; j++)
            for (int i = 0; i < a.sw; i++) {
                if (!p.regionOpaque(a.region, a.sx + i, a.sy + j)) continue;
                float px = ox + i * a.z, py = oy + j * a.z;
                if (px < x + w && px + a.z > x && py < y + h && py + a.z > y) return true;
            }
        return false;
    }

    static boolean hitsTilted(Painter p, Switch.Art a, Switch.Pose pose, float x, float y, float w, float h) {
        Switch.Tilted t = Switch.tilted(p, a, Hud.POCKET2_TILT);
        float x0 = pose.cx - t.w * a.z / 2f, y0 = pose.cy - t.h * a.z / 2f;
        for (int v = 0; v < t.h; v++)
            for (int u = 0; u < t.w; u++) {
                if (t.cols[v * t.w + u] < 0) continue;
                float px = x0 + u * a.z, py = y0 + v * a.z;
                if (px < x + w && px + a.z > x && py < y + h && py + a.z > y) return true;
            }
        return false;
    }

    public static void main(String[] a) throws Exception {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        Painter p = (Painter) Class.forName("DesktopPainter").getConstructor(File.class, java.awt.Graphics2D.class).newInstance(new File(a[0]), img.createGraphics());
        float gkTop = Hud.gamekidTop(p);
        int[] gb = Hud.gamekidSize(p), mb = p.regionBounds("map_treasure3ds");
        float gkL = Hud.COL_CX - gb[0] * Hud.GK_ZOOM / 2f, gkR = gkL + gb[0] * Hud.GK_ZOOM, gkB = Hud.GK_CY + gb[1] * Hud.GK_ZOOM / 2f;
        float mapTop = Hud.TAB_Y0 - mb[3] * Hud.TAB_ZOOM / 2f, mapL = Hud.COL_CX - mb[2] * Hud.TAB_ZOOM / 2f, mapR = mapL + mb[2] * Hud.TAB_ZOOM;
        System.out.println("Gamekid top " + gkTop + ", bottom " + gkB + ", x " + gkL + " to " + gkR + "; Map tab top " + mapTop + ", x " + mapL + " to " + mapR);
        ok(PassiveIcons.RIGHT == 1228 && PassiveIcons.LEFT == 1066, "area x 1066 to 1228");
        ok(gkB <= mapTop, "Gamekid ends above the Map tab");

        Json.J[][] cases = {{card(1), card(2)}, {card(1), pill(3)}};
        String[] caseNames = {"two cards (1 + 2)", "card 1 + pill 3"};
        for (int c = 0; c < cases.length; c++) {
            List<Json.J> pk = java.util.Arrays.asList(cases[c]);
            float top = Hud.passiveTop(p, pk, false);
            System.out.println(caseNames[c] + ": area top " + top + ", paused band " + (gkTop - top) + " high");
            if (c == 0) ok(Math.abs(top - 320) <= 3, "two cards: the area's top " + top + " is within 3 of the mock-up's 320");
            Switch.Art pa = Switch.art(p, pk.get(0), Hud.POCKET_ZOOM), sa = Switch.art(p, pk.get(1), Hud.POCKET2_ZOOM);
            Switch.Pose pose = Hud.pocketPose(p, sa, 1, pa);
            float pl = Hud.COL_RIGHT - pa.w;
            int[] counts = {1, 2, 3, 4, 6, 10, 11};
            int[] play = {4, 4, 4, 4, 4, 3, 3}, band = {4, 4, 3, 2, 2, 2, 2}, bandShown = {1, 2, 3, 4, 6, 10, 10};
            for (int k = 0; k < counts.length; k++) {
                int n = counts[k];
                PassiveIcons.Layout lp = PassiveIcons.layout(n, top, Hud.PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT);
                PassiveIcons.Layout lz = PassiveIcons.layout(n, top, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, Hud.PASSIVE_PAUSED_MAX_ZOOM);
                if (c == 0 && k > 0 && k < 4) ok(lp.zoom == 4 && lz.zoom == band[k], n + " icons: 4x playing (" + lp.zoom + "x), " + band[k] + "x paused (" + lz.zoom + "x)");
                if (c == 0 && k == 0) ok(lp.zoom == 4 && lz.zoom == 4, "1 icon: 4x playing and paused");
                if (c == 0 && k >= 4) ok(lp.zoom == play[k] && lz.zoom == band[k] && lz.shown == bandShown[k] && lp.shown == n,
                        n + " icons: " + lp.zoom + "x playing, " + lz.zoom + "x and " + lz.shown + " shown paused");
                ok(lp.shown == n, n + " icons all shown playing");
                // rectangles: playing against pockets and the Map tab, paused against those and the Gamekid
                for (int phase = 0; phase < 2; phase++) {
                    PassiveIcons.Layout l = phase == 0 ? lp : lz;
                    boolean clear = true;
                    for (int i = 0; i < l.shown; i++) {
                        float x = l.x[i], y = l.y[i], s = 16 * l.zoom;
                        boolean bad1 = x < PassiveIcons.LEFT - 0.01f || x + s > PassiveIcons.RIGHT + 0.01f
                                || y + s > mapTop + 0.01f
                                || (x < mapR && x + s > mapL && y + s > mapTop)
                                || (phase == 1 && x < gkR && x + s > gkL && y + s > gkTop)
                                || hits(p, pa, pl, Hud.POCKET_TOP, x, y, s, s) || hitsTilted(p, sa, pose, x, y, s, s);
                        if (bad1) clear = false;
                    }
                    ok(clear, caseNames[c] + ", " + n + " icons " + (phase == 0 ? "playing" : "paused") + ": clear of the pockets, the Map tab" + (phase == 1 ? " and the Gamekid" : ""));
                }
                // the re-flow's ends are the static layouts
                boolean same = true;
                for (int i = 0; i < n; i++) {
                    float[] f0 = PassiveIcons.frame(lp, lz, i, 0f), f1 = PassiveIcons.frame(lp, lz, i, 1f);
                    if (i < lp.shown) same &= f0[0] == lp.x[i] && f0[1] == lp.y[i] && f0[2] == lp.zoom && f0[3] == 1f;
                    if (i < lz.shown) same &= f1[0] == lz.x[i] && f1[1] == lz.y[i] && f1[2] == lz.zoom && f1[3] == 1f;
                    else same &= f1[3] == 0f;
                }
                ok(same, caseNames[c] + ", " + n + " icons: the re-flow's first and last frames equal the static layouts");
            }
        }
        // T118: no pocket item keeps the one-card top; two cards and the twins keep 320
        {
            float none = Hud.passiveTop(p, java.util.Collections.<Json.J>emptyList(), false), one = Hud.passiveTop(p, java.util.Arrays.asList(card(1)), false),
                    two = Hud.passiveTop(p, java.util.Arrays.asList(card(1), card(2)), false), tw = Hud.passiveTop(p, java.util.Collections.<Json.J>emptyList(), true);
            float pillOnly = Hud.passiveTop(p, java.util.Arrays.asList(pill(3)), false);
            System.out.println("T118 passive top: none " + none + ", one card " + one + ", pill only " + pillOnly + ", two cards " + two + ", twins " + tw);
            ok(none == one, "no pocket item: the top (" + none + ") equals one card's (" + one + ")");
            ok(pillOnly == one, "a pill as the only item: the same top (" + pillOnly + ")");
            ok(Math.abs(two - 320) <= 3 && two > none, "two cards: still " + two + ", below the one-card top");
            ok(tw == 320f, "the twins: 320");
        }
        // T97: the overlap rule, 10 sampled frames of the 4-to-11 icon re-flow, both directions and a reversed fade
        float[] box = Hud.gamekidBox(p);
        float top2 = Hud.passiveTop(p, java.util.Arrays.asList(card(1), card(2)), false);
        int capped = 0;
        for (int n = 4; n <= 11; n++) {
            PassiveIcons.Layout lp = PassiveIcons.layout(n, top2, Hud.PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT);
            PassiveIcons.Layout lz = PassiveIcons.layout(n, top2, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, Hud.PASSIVE_PAUSED_MAX_ZOOM);
            String[] runs = {"fading in", "fading out", "fade reversed half way"};
            for (int r = 0; r < 3; r++) {
                boolean good = true, droppedGood = true;
                for (int k = 0; k < 10; k++) {
                    Ui ui = new Ui();
                    long now;
                    if (r == 0) { ui.gkShown = true; ui.gkFrom = 0; ui.gkAt = 0; now = k * 200L / 9; }
                    else if (r == 1) { ui.gkShown = false; ui.gkFrom = 1; ui.gkAt = 0; now = k * 200L / 9; }
                    else { ui.gkShown = true; ui.gkFrom = 0; ui.gkAt = 0; ui.gkFrom = ui.gkAlpha(100); ui.gkShown = false; ui.gkAt = 100; now = 100 + k * 200L / 9; }
                    float t = ui.gkAlpha(now);
                    for (int i = 0; i < n; i++) {
                        float[] f = PassiveIcons.frame(lp, lz, i, t, box), raw = PassiveIcons.frame(lp, lz, i, t);
                        float sz = 16 * f[2];
                        boolean meets = f[0] < box[2] && f[0] + sz > box[0] && f[1] < box[3] && f[1] + sz > box[1];
                        if (meets && f[3] * t > 0.1f + 1e-4f) good = false;
                        if (f[3] < raw[3] - 1e-6f) capped++;
                        if (i >= lz.shown && i < lp.shown) {   // dropped: stays put, fades on its own (no cap needed)
                            if (raw[0] != lp.x[i] || raw[1] != lp.y[i] || raw[2] != lp.zoom || raw[3] * t > 0.1f + 1e-4f) droppedGood = false;
                        }
                    }
                }
                ok(good, n + " icons, " + runs[r] + ": icon alpha x Gamekid alpha <= 0.1 over the Gamekid, 10 frames");
                ok(droppedGood, n + " icons, " + runs[r] + ": dropped icons stay put and clear the rule on their own");
            }
        }
        System.out.println("kept icons the safety cap had to dim across all samples: " + capped);
        // T97: the eased top
        {
            Ui ui = new Ui();
            float first = ui.passiveTop(320f, 1000);
            ok(first == 320f && ui.wakeAt == Long.MAX_VALUE, "the first top is taken as is (320), no wake");
            ok(ui.passiveTop(320f, 5000) == 320f && ui.wakeAt == Long.MAX_VALUE, "at rest: exactly 320.0, no redraw requested");
            float f0 = ui.passiveTop(288f, 6000);
            ok(f0 == 320f && ui.wakeAt == 6016, "a change: the first frame is still 320.0 and a redraw is requested");
            ui.wakeAt = Long.MAX_VALUE;
            float mid = ui.passiveTop(288f, 6100);
            ok(mid > 288f && mid < 320f && Math.abs(mid - 304f) < 0.01f, "mid-ease (100 ms) is " + mid);
            float prev = 320f; boolean mono = true;
            for (long t = 6000; t <= 6200; t += 20) { float v = ui.passiveTop(288f, t); mono &= v <= prev + 1e-4f; prev = v; }
            ok(mono, "the ease only moves toward the target");
            ui.wakeAt = Long.MAX_VALUE;
            float last = ui.passiveTop(288f, 6200);
            ok(last == 288f && ui.wakeAt == Long.MAX_VALUE, "the last frame (200 ms) is exactly 288.0, no wake");
            ui.passiveTop(320f, 7000);
            float part = ui.passiveTop(320f, 7050);
            float back = ui.passiveTop(300f, 7050);
            ok(back == part, "a change mid-ease starts from where it is (" + part + "), no jump");
            ui.passiveTopReset();
            ok(ui.passiveTop(288f, 9000) == 288f, "after no icons were drawn the next top is taken as is");
        }
        // names(): order and absent fields
        Json.J s = Json.parse("{\"run\":{\"difficulty\":1},\"floor\":{\"curses\":65},\"passives\":{\"achievementsOff\":true,\"maps\":{\"treasure\":true,\"blue\":false,\"compass\":true,\"mind\":false}}}");
        ok(PassiveIcons.names(s).toString().equals("[pa_hard, pa_noach, pa_treasuremap, pa_compass, pa_darkness, pa_blind]"), "names in order: " + PassiveIcons.names(s));
        ok(PassiveIcons.names(Json.parse("{\"run\":{\"difficulty\":0},\"floor\":{}}")).isEmpty(), "no passives, no curses: nothing");
        ok(PassiveIcons.names(Json.parse("{\"run\":{\"difficulty\":3},\"floor\":{\"curses\":0}}")).toString().equals("[pa_greedier]"), "an older mod (no passives): the difficulty alone");
        for (String n : PassiveIcons.names(Json.parse("{\"run\":{\"difficulty\":1},\"floor\":{\"curses\":255},\"passives\":{\"achievementsOff\":true,\"maps\":{\"treasure\":true,\"blue\":true,\"compass\":true,\"mind\":true}}}")))
            ok(p.size(n) != null && p.size(n)[0] == 16 && p.size(n)[1] == 16, n + " is a 16 x 16 region");
        // T143: the mirror world's icon comes last of all, after the curses and a challenge's destination
        String mir = "{\"run\":{\"difficulty\":1},\"floor\":{\"curses\":65},\"passives\":{\"maps\":{\"restock\":true}},\"map\":{\"mirrored\":";
        ok(PassiveIcons.names(Json.parse(mir + "true}}"), "goal_mom").toString().equals("[pa_hard, pa_restock, pa_darkness, pa_blind, pa_mom, pa_mirror]"), "mirrored: pa_mirror last, after curses and destination");
        ok(PassiveIcons.names(Json.parse(mir + "false}}"), "goal_mom").toString().equals("[pa_hard, pa_restock, pa_darkness, pa_blind, pa_mom]"), "not mirrored: no pa_mirror");
        ok(p.size("pa_mirror") != null && p.size("pa_mirror")[0] == 16 && p.size("pa_mirror")[1] == 16, "pa_mirror is a 16 x 16 region");
        // The Mind's icon replaces treasure, blue and compass; Restock draws alongside, after the map group
        String H = "{\"run\":{\"difficulty\":0},\"floor\":{\"curses\":0},\"passives\":{\"maps\":";
        ok(PassiveIcons.names(Json.parse(H + "{\"mind\":true}}}")).toString().equals("[pa_mind]"), "The Mind alone: pa_mind");
        ok(PassiveIcons.names(Json.parse(H + "{\"treasure\":true,\"blue\":true,\"compass\":true,\"mind\":true}}}")).toString().equals("[pa_mind]"), "The Mind with the other three: only pa_mind");
        ok(PassiveIcons.names(Json.parse(H + "{\"treasure\":true,\"compass\":true,\"restock\":true,\"mind\":true}}}")).toString().equals("[pa_mind, pa_restock]"), "The Mind with Restock: pa_mind, pa_restock");
        ok(PassiveIcons.names(Json.parse(H + "{\"treasure\":true,\"blue\":true,\"compass\":true,\"restock\":true,\"mind\":false}}}")).toString().equals("[pa_treasuremap, pa_bluemap, pa_compass, pa_restock]"), "no Mind: the three maps, then Restock");
        ok(PassiveIcons.names(Json.parse(H + "{\"treasure\":true}}}")).toString().equals("[pa_treasuremap]"), "no Mind, no mind field: unchanged");
        ok(PassiveIcons.names(Json.parse("{\"run\":{\"difficulty\":1},\"floor\":{\"curses\":0},\"passives\":{}}")).toString().equals("[pa_hard]"), "absent maps field: nothing");
        {   // the counts feed the layout: Mind + 3 others is one icon; 2, 3 and 4 icons keep their zooms
            float tp = Hud.passiveTop(p, java.util.Arrays.asList(card(1), card(2)), false);
            Json.J mm = Json.parse("{\"run\":{\"difficulty\":1},\"floor\":{\"curses\":1},\"passives\":{\"achievementsOff\":true,\"maps\":{\"treasure\":true,\"blue\":true,\"compass\":true,\"restock\":true,\"mind\":true}}}");
            int n = PassiveIcons.names(mm).size();
            PassiveIcons.Layout lp = PassiveIcons.layout(n, tp, Hud.PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT);
            PassiveIcons.Layout lz = PassiveIcons.layout(n, tp, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, Hud.PASSIVE_PAUSED_MAX_ZOOM);
            ok(n == 5 && PassiveIcons.names(mm).toString().equals("[pa_hard, pa_noach, pa_mind, pa_restock, pa_darkness]") && lp.zoom == 4 && lz.zoom == 2 && lz.shown == 5,
                    "hard, noach, Mind (+3 hidden), Restock, darkness: " + n + " icons, " + lp.zoom + "x playing, " + lz.zoom + "x paused");
        }
        {   // no pocket item: pausing neither shrinks nor moves up to four icons
            float top0 = Hud.passiveTop(p, new java.util.ArrayList<Json.J>(), false);
            for (int n = 1; n <= 4; n++) {
                PassiveIcons.Layout lp = PassiveIcons.layout(n, top0, Hud.PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT);
                PassiveIcons.Layout lz = PassiveIcons.layout(n, top0, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, Hud.PASSIVE_PAUSED_MAX_ZOOM);
                ok(lz.zoom == 4 && lz.shown == n && java.util.Arrays.equals(lp.x, lz.x) && java.util.Arrays.equals(lp.y, lz.y),
                        "no pocket item, " + n + " icons: paused is the same as playing (" + lz.zoom + "x)");
            }
        }
        ok(PassiveIcons.names(Json.parse("{\"run\":{\"difficulty\":1,\"victoryLap\":2},\"floor\":{}}")).toString().equals("[pa_hard, pa_victorylap]")
                && p.size("pa_victorylap") != null && p.size("pa_victorylap")[0] == 16, "a victory lap: its flag after the run's mode");
        // T99: Restock between Compass and The Mind; the destination last; the goal-to-icon mapping
        Json.J rs = Json.parse("{\"run\":{\"difficulty\":0},\"floor\":{\"curses\":4},\"passives\":{\"maps\":{\"treasure\":false,\"blue\":false,\"compass\":true,\"restock\":true,\"mind\":true}}}");
        ok(PassiveIcons.names(rs).toString().equals("[pa_mind, pa_restock, pa_lost]"), "Mind alone, then Restock, then curses: " + PassiveIcons.names(rs));
        ok(PassiveIcons.names(Json.parse("{\"run\":{\"difficulty\":0},\"floor\":{},\"passives\":{\"maps\":{\"compass\":true}}}")).toString().equals("[pa_compass]"), "an older mod (no restock field): nothing for Restock");
        ok(PassiveIcons.names(s, null).equals(PassiveIcons.names(s)) && !PassiveIcons.names(s).toString().contains("pa_mom"), "a normal run (no goal) draws no destination");
        ok(PassiveIcons.names(s, "goal_megasatan").toString().equals("[pa_hard, pa_noach, pa_treasuremap, pa_compass, pa_darkness, pa_blind, pa_megasatan]"), "the destination is last: " + PassiveIcons.names(s, "goal_megasatan"));
        String[] goals = {"mom", "heart", "satan", "isaac", "lamb", "bluebaby", "megasatan", "hush", "delirium", "mother", "beast"};
        String[] icons = {"mom", "momsheart", "satan", "isaac", "lamb", "bluebaby", "megasatan", "hush", "delirium", "mother", "beast"};
        for (int g = 0; g < goals.length; g++) {
            String pa = PassiveIcons.destination("goal_" + goals[g]);
            ok(("pa_" + icons[g]).equals(pa) && p.size(pa) != null && java.util.Arrays.equals(p.size(pa), p.size("goal_" + goals[g])), "goal_" + goals[g] + " draws " + pa + " (same size as the goal region)");
        }
        ok(PassiveIcons.destination(null) == null && PassiveIcons.destination("goal_") == null, "no goal, no destination");
        ok(p.size("pa_restock") != null && p.size("pa_restock")[0] == 16, "pa_restock is a 16 x 16 region");
        ok("goal_megasatan".equals(GameData.challengeGoal(p, 26)) && GameData.challengeGoal(p, 0) == null, "challenge 26 has the Mega Satan goal, a normal run none");
        ok(p.size("pa_lamb")[0] == 24 && p.size("pa_megasatan")[0] == 24, "the Lamb and Mega Satan icons are 24 wide");
        // T99: variable-width cells: sizes by region width, whole zoom, right to left then top to bottom
        {
            float top3 = Hud.passiveTop(p, java.util.Arrays.asList(card(1), card(2)), false);
            int[] w3 = {16, 16, 24};   // e.g. hard, compass, a wide destination
            PassiveIcons.Layout lp = PassiveIcons.layout(w3, top3, Hud.PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT, 4);
            PassiveIcons.Layout lz = PassiveIcons.layout(w3, top3, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, Hud.PASSIVE_PAUSED_MAX_ZOOM);
            ok(lp.zoom == 4 && lp.shown == 3 && lp.x[0] == PassiveIcons.RIGHT - 64 && lp.x[1] == PassiveIcons.RIGHT - 128 && lp.y[1] == top3
                    && lp.x[2] == PassiveIcons.RIGHT - 96 && lp.y[2] == top3 + 64,
                    "wide icon at 4x: cells 64, 64 wide on row 1; the 96-wide cell does not fit beside them and starts row 2 (x " + lp.x[2] + ", y " + lp.y[2] + ")");
            ok(lz.zoom == 2 && lz.shown == 3 && lz.x[2] == PassiveIcons.RIGHT - 32 - 32 - 48 && lz.y[2] == top3,
                    "wide icon in the band: 3x would need 168 > 162 wide, so 2x on one row (x " + lz.x[2] + ", zoom " + lz.zoom + ")");
            PassiveIcons.Layout b3 = PassiveIcons.layout(new int[]{24, 16}, top3, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, Hud.PASSIVE_PAUSED_MAX_ZOOM);
            ok(b3.zoom == 4 && b3.shown == 2 && b3.x[0] == PassiveIcons.RIGHT - 96 && b3.x[1] == PassiveIcons.RIGHT - 96 - 64 && b3.y[1] == top3,
                    "a wide and a normal icon in the band: 4x on one row (96 + 64 = 160 wide)");
            int[] ww = {24, 24, 24, 16};
            PassiveIcons.Layout a4 = PassiveIcons.layout(ww, top3, Hud.PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT, 4);
            ok(a4.zoom == 4 && a4.shown == 4 && a4.y[1] == top3 + 64 && a4.y[2] == top3 + 128 && a4.x[3] == PassiveIcons.RIGHT - 96 - 64 && a4.y[3] == top3 + 128,
                    "three wide + one at 4x: one wide per row, the normal one beside the third (zoom " + a4.zoom + ", shown " + a4.shown + ")");
            PassiveIcons.Layout a3 = PassiveIcons.layout(new int[]{24, 24, 24, 24}, top3, Hud.PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT, 4);
            ok(a3.zoom == 3 && a3.shown == 4 && a3.y[2] == top3 + 48 && a3.x[1] == PassiveIcons.RIGHT - 144,
                    "four wide icons: 4x needs 4 rows (256 > 205), so 3x with two per row (zoom " + a3.zoom + ")");
            boolean fits = true;
            {
                for (int[] set : new int[][]{{24}, {16, 24}, {24, 24}, {16, 16, 16, 24}, {24, 16, 16, 16, 16, 24}, {16, 16, 16, 16, 16, 16, 16, 24}}) {
                    for (int phase = 0; phase < 2; phase++) {
                        PassiveIcons.Layout l = PassiveIcons.layout(set, top3, phase == 0 ? Hud.PASSIVE_BOTTOM : gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, phase == 0 ? 4 : Hud.PASSIVE_PAUSED_MAX_ZOOM);
                        for (int i = 0; i < l.shown; i++) {
                            fits &= l.x[i] >= PassiveIcons.LEFT - 0.01f && l.x[i] + l.width(i) <= PassiveIcons.RIGHT + 0.01f
                                    && l.y[i] + 16 * l.zoom <= (phase == 0 ? Hud.PASSIVE_BOTTOM : gkTop) + 0.01f;
                            for (int j = 0; j < i; j++)   // no two cells overlap
                                fits &= !(l.x[i] < l.x[j] + l.width(j) - 0.01f && l.x[j] < l.x[i] + l.width(i) - 0.01f
                                        && l.y[i] < l.y[j] + 16 * l.zoom - 0.01f && l.y[j] < l.y[i] + 16 * l.zoom - 0.01f);
                        }
                        fits &= l.shown == set.length || l.zoom == 2;
                    }
                }
            }
            ok(fits, "wide-icon sets: every cell inside the area and the band, none overlapping, hidden ones only at 2x");
            // zoom by width: 16, 16, 16, 16 + one wide (5 icons, 4x holds 2 per row = 3 rows of 64 high needs room); compare with uniform
            PassiveIcons.Layout u = PassiveIcons.layout(5, top3, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, 3);
            PassiveIcons.Layout wd = PassiveIcons.layout(new int[]{16, 16, 16, 16, 24}, top3, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, 3);
            ok(wd.zoom <= u.zoom && wd.shown == 5, "a wide icon never makes the zoom bigger than all-16 (" + wd.zoom + "x vs " + u.zoom + "x)");
            // the reflow with a wide icon: ends equal the static layouts; the overlap rule counts its full width
            int[] wr = {16, 16, 16, 16, 24, 16, 16};
            PassiveIcons.Layout rp = PassiveIcons.layout(wr, top3, Hud.PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT, 4);
            PassiveIcons.Layout rz = PassiveIcons.layout(wr, top3, gkTop, PassiveIcons.LEFT, PassiveIcons.RIGHT, Hud.PASSIVE_PAUSED_MAX_ZOOM);
            boolean ends = true, capOk = true;
            float[] gbox = Hud.gamekidBox(p);
            for (int i = 0; i < wr.length; i++) {
                float[] f0 = PassiveIcons.frame(rp, rz, i, 0f), f1 = PassiveIcons.frame(rp, rz, i, 1f);
                if (i < rp.shown) ends &= f0[0] == rp.x[i] && f0[1] == rp.y[i] && f0[2] == rp.zoom && f0[3] == 1f;
                if (i < rz.shown) ends &= f1[0] == rz.x[i] && f1[1] == rz.y[i] && f1[2] == rz.zoom && f1[3] == 1f; else ends &= f1[3] == 0f;
                for (int k = 0; k <= 10; k++) {
                    float t = k / 10f;
                    float[] f = PassiveIcons.frame(rp, rz, i, t, gbox);
                    float sw = wr[i] * f[2];
                    boolean meets = f[0] < gbox[2] && f[0] + sw > gbox[0] && f[1] < gbox[3] && f[1] + 16 * f[2] > gbox[1];
                    if (meets && f[3] * t > 0.1f + 1e-4f) capOk = false;
                }
            }
            ok(ends, "wide icon in the re-flow: first and last frames equal the static layouts (playing " + rp.zoom + "x, paused " + rz.zoom + "x, " + rz.shown + " shown)");
            ok(capOk, "wide icon in the re-flow: alpha x Gamekid alpha <= 0.1 over the Gamekid with the icon's full width");
        }
        System.out.println(bad == 0 ? "PassiveCheck: all passed" : "PassiveCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }
}
