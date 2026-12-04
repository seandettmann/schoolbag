package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Checks the challenge pop-up (T12) off the device: for every challenge in the bundle in all eight
 * languages, that the name and the goal's boss fit the paper as laid out (no cut-short text, the
 * name on at most two lines, all inside the inked width), that the goal's words exist, and that
 * the header icon opens the pop-up, any tap closes it, and a run with no challenge has no icon to tap.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.ChallengeCheck <art bundle> [state.json]
 */
public final class ChallengeCheck {
    @SuppressWarnings("unchecked")
    static int bad = 0, n = 0;

    static void fail(String s) { bad++; System.out.println("FAIL " + s); }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Painter p = new CardCheck.Measured(art);
        Json.J items = parse(new File(art, "data/items.json"));
        Json.J challenges = parse(new File(art, "data/challenges.json"));
        String[] langs = {"en", "de", "es", "fr", "ja", "ko", "ru", "zh"};
        for (String lang : langs) {
            Map<String, String> w = new HashMap<>();
            for (Map.Entry<String, Object> e : parse(new File(art, "strings/" + lang + ".json")).map().entrySet())
                w.put(e.getKey(), (String) e.getValue());
            Hud h = new Hud(p, new Ui(), new Words(w, items), 1000);
            float widest = 0;
            for (String id : challenges.map().keySet()) {
                ChallengeInfo.Layout l = ChallengeInfo.layout(h, Integer.parseInt(id));
                n++;
                if (l == null) { fail(lang + " " + id + ": no layout"); continue; }
                if (l.boss.isEmpty()) fail(lang + " " + id + ": no words for " + l.goal);
                if (l.cut) fail(lang + " " + id + " " + l.name + " / " + l.boss + ": text cut short");
                if (l.name.size() > 2) fail(lang + " " + id + ": name on " + l.name.size() + " lines");
                for (String line : l.name) {
                    float lw = p.width(Face.TITLE, l.nameSize, line);
                    widest = Math.max(widest, lw);
                    if (lw > ChallengeInfo.TEXT_W) fail(lang + " " + id + " " + line + ": " + lw + " wide");
                }
                int[] icon = p.size(l.goal);
                float row = icon[0] * 3 + 20 + p.width(l.bossFace, l.bossSize, l.boss);
                widest = Math.max(widest, row);
                if (row > ChallengeInfo.TEXT_W) fail(lang + " " + id + " " + l.boss + ": goal row " + row + " wide");
            }
            System.out.printf("ok   %s: %d challenges, widest line %.0f of %.0f%n", lang, challenges.map().size(), widest, ChallengeInfo.TEXT_W);
        }
        if (a.length > 1) taps(a[1], p, items); else System.out.println("skip taps (give a mock state.json as the second argument)");
        System.out.println(n + " layouts, " + bad + " problems");
        if (bad > 0) System.exit(1);
    }

    /** The tap path: the icon opens it, anywhere closes it, no challenge or no icon means nothing to tap. */
    static void taps(String state, Painter p, Json.J items) throws Exception {
        String base = new String(Files.readAllBytes(new File(state).toPath()), "UTF-8");
        for (int challenge : new int[]{1, 0}) {
            Json.J s = Json.parse(base);
            ((Map<String, Object>) s.get("run").raw()).put("challenge", (double) challenge);
            Ui ui = new Ui();
            ui.firstDone = true;
            Words w = new Words(new HashMap<String, String>(), items);
            Hud.draw(p, s, ui, w, 1000);
            // the icon's tap: the header's right end, top row, left of the floor's name
            Ui.Hit icon = null;
            for (Ui.Hit t : ui.hits) if (t.y < 10 && t.h < 80 && t.w < 100) icon = t;
            if (challenge == 0) {
                if (icon != null) fail("a run with no challenge has a tappable header icon");
                continue;
            }
            if (icon == null) { fail("no tappable challenge icon"); continue; }
            if (icon.x < 400 || icon.x + icon.w > 1240) fail("icon hit out of the header's right end: " + icon.x);
            ui.tap(icon.x + icon.w / 2, icon.y + icon.h / 2);
            if (!ui.challengeInfo) fail("tap on the icon did not open the pop-up");
            Hud.draw(p, s, ui, w, 1000);
            if (!ui.challengeInfo) fail("pop-up closed itself on redraw");
            ui.tap(10, 10);
            if (ui.challengeInfo) fail("a tap in the corner did not close the pop-up");
            ui.challengeInfo = true;
            Hud.draw(p, s, ui, w, 1000);
            ui.tap(620, 540);
            if (ui.challengeInfo) fail("a tap on the paper did not close the pop-up");
            // the run ends: it closes by itself
            ui.challengeInfo = true;
            ((Map<String, Object>) s.get("run").raw()).put("challenge", 0.0);
            Hud.draw(p, s, ui, w, 1000);
            if (ui.challengeInfo) fail("the pop-up stayed open without a challenge");
            System.out.println("ok   taps: icon opens, any tap closes, no challenge no pop-up");
        }
    }

    static Json.J parse(File f) throws Exception { return Json.parse(new String(Files.readAllBytes(f.toPath()), "UTF-8")); }
}
