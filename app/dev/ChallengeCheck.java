package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Checks the strip's challenge and curse info (T12) off the device: for every challenge in the bundle
 * and every curse in all eight languages, that the name and the goal's boss (or the curse's icon) fit
 * the strip as laid out (nothing cut short, at most two lines each, all inside the strip's width and
 * height), that the goal's words exist; and the taps: the header icons open it, the icon again, the
 * strip, another tab, the run or floor ending and the time-out close it, one info at a time, the
 * strip's own taps are not there while it shows, and a run with no challenge has no icon to tap.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.ChallengeCheck <art bundle> [state.json]
 */
public final class ChallengeCheck {
    @SuppressWarnings("unchecked")
    static int bad = 0, n = 0;

    static void fail(String s) { bad++; System.out.println("FAIL " + s); }

    static float widestName(Painter p, ChallengeInfo.Layout l) {
        float w = 0;
        for (String line : l.name) w = Math.max(w, p.width(l.nameFace, l.nameSize, line));
        return w;
    }

    static void measure(Painter p, String what, ChallengeInfo.Layout l, float[] widest) {
        n++;
        if (l == null) { fail(what + ": no layout"); return; }
        if (l.cut) fail(what + " " + l.name + " / " + l.boss + ": text cut short");
        if (l.name.size() > 2 || l.boss.size() > 2) fail(what + ": more than two lines");
        float nw = widestName(p, l);
        if (nw > l.nameW + 0.5f) fail(what + " " + l.name + ": name " + nw + " wide of " + l.nameW);
        if (l.name.size() * l.nameLead > ChallengeInfo.HEIGHT) fail(what + ": name " + l.name.size() * l.nameLead + " tall");
        if (l.boss.size() * l.bossLead > ChallengeInfo.HEIGHT) fail(what + ": boss " + l.boss.size() * l.bossLead + " tall");
        int[] icon = p.size(l.goal);
        if (icon != null && icon[1] * ChallengeInfo.ICON_ZOOM > ChallengeInfo.HEIGHT) fail(what + ": icon too tall");
        float total = nw + ChallengeInfo.GAP + l.groupW;
        if (total > ChallengeInfo.WIDTH + 0.5f) fail(what + ": " + total + " wide of " + ChallengeInfo.WIDTH);
        float left = l.nameX - ChallengeInfo.X0, right = ChallengeInfo.X1 - (l.goalX + l.groupW);
        if (left < -0.5f || right < -0.5f) fail(what + ": group sticks out of the strip (" + left + ", " + right + ")");
        if (total < ChallengeInfo.WIDTH - 1 && Math.abs(left - right) > 1) fail(what + ": group not centred, margins " + left + " and " + right);
        widest[0] = Math.max(widest[0], total);
        widest[1] = Math.min(widest[1], l.nameSize);
    }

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
            float[] wc = {0, 99}, wk = {0, 99};
            for (String id : challenges.map().keySet()) {
                ChallengeInfo.Layout l = ChallengeInfo.layout(h, Integer.parseInt(id));
                measure(p, lang + " challenge " + id, l, wc);
                if (l != null && l.boss.isEmpty()) fail(lang + " " + id + ": no words for " + l.goal);
            }
            for (int i = 0; i < 8; i++) {
                ChallengeInfo.Layout l = ChallengeInfo.curseLayout(h, i);
                measure(p, lang + " curse " + i, l, wk);
                if (l != null && l.name.get(0).isEmpty()) fail(lang + " curse " + i + ": no name");
            }
            System.out.printf("ok   %s: %d challenges widest %.0f (smallest name %.0f pt), 8 curses widest %.0f (smallest %.0f pt), of %.0f%n",
                    lang, challenges.map().size(), wc[0], wc[1], wk[0], wk[1], ChallengeInfo.WIDTH);
        }
        if (a.length > 1) taps(a[1], p, items); else System.out.println("skip taps (give a mock state.json as the second argument)");
        System.out.println(n + " layouts, " + bad + " problems");
        if (bad > 0) System.exit(1);
    }

    @SuppressWarnings("unchecked")
    static void put(Json.J s, String obj, String key, double v) { ((Map<String, Object>) s.get(obj).raw()).put(key, v); }

    /** The passive icons' buttons: the right column's, in reading order (top to bottom, right to left: curses, then the challenge's). */
    static java.util.List<Ui.Hit> passive(Ui ui) {
        java.util.List<Ui.Hit> icons = new java.util.ArrayList<>();
        for (Ui.Hit t : ui.hits) if (t.h <= 64 && t.w >= t.h && t.w <= 96 && t.x >= PassiveIcons.LEFT && t.y > 100 && t.y < Hud.PASSIVE_BOTTOM) icons.add(t);
        icons.sort((x, y) -> x.y != y.y ? Float.compare(x.y, y.y) : Float.compare(y.x, x.x));
        return icons;
    }

    /** The challenge's button (the last passive one), or null. */
    static Ui.Hit goal(Ui ui) {
        java.util.List<Ui.Hit> icons = passive(ui);
        return icons.isEmpty() ? null : icons.get(icons.size() - 1);
    }

    static boolean headerTaps(Ui ui) {
        for (Ui.Hit t : ui.hits) if (t.y < 10 && t.h < 80 && t.w < 100) return true;
        return false;
    }

    static void tapOn(Ui ui, Ui.Hit t) { ui.tap(t.x + t.w / 2, t.y + t.h / 2); }

    /** Where the info draws (T60): on the Map the sheet's bottom, on Items and Room where the item card sits. */
    static float infoMid(String tab) { return tab.equals("map") ? TabMap.STRIP_MID : Hud.CARD_MID; }

    /** A tap on the info: the middle of its line. */
    static void tapStrip(Ui ui) { ui.tap(Hud.MX + (ChallengeInfo.X0 + ChallengeInfo.X1) / 2, Hud.MY + infoMid(ui.tab) - 50); }

    static void taps(String state, Painter p, Json.J items) throws Exception {
        String base = new String(Files.readAllBytes(new File(state).toPath()), "UTF-8");
        Words w = new Words(new HashMap<String, String>(), items);
        // ---- the challenge icon
        for (String tab : new String[]{"map", "items", "notes"}) {
            Json.J s = Json.parse(base);
            put(s, "run", "challenge", 1);
            put(s, "floor", "curses", 0);
            Ui ui = new Ui();
            ui.firstDone = true;
            ui.tab = tab;
            Hud.draw(p, s, ui, w, 1000);
            if (headerTaps(ui)) fail(tab + ": a tappable icon is back in the header");
            Ui.Hit icon = goal(ui);
            if (icon == null) { fail(tab + ": no tappable challenge icon"); continue; }
            tapOn(ui, icon);
            if (!ui.challengeInfo) fail(tab + ": tap on the icon did not open it");
            Hud.draw(p, s, ui, w, 1100);
            if (!ui.challengeInfo) fail(tab + ": closed itself on redraw");
            if (ui.wakeAt != 1100 + ChallengeInfo.SHOW_MS) fail(tab + ": wake " + ui.wakeAt + " is not the time-out " + (1100 + ChallengeInfo.SHOW_MS));
            tapOn(ui, goal(ui));
            if (ui.challengeInfo) fail(tab + ": tap on the icon again did not close it");
            tapOn(ui, goal(ui));
            Hud.draw(p, s, ui, w, 1200);
            tapStrip(ui);
            if (ui.challengeInfo) fail(tab + ": tap on the strip did not close it");
            // the strip's own taps are not there while it shows (Items and Room: the card), and are back after
            ui.openChallengeInfo();
            Hud.draw(p, s, ui, w, 1300);
            int stripHits = 0;
            for (Ui.Hit t : ui.hits) if (t.y + t.h >= infoMid(tab) + 40 && t.x < Hud.MX + ChallengeInfo.X1 && t.x + t.w > Hud.MX + ChallengeInfo.X0) stripHits++;
            if (stripHits != 1) fail(tab + ": " + stripHits + " taps in the strip while the info shows (want only its own)");
            // another tab closes it
            String other = tab.equals("map") ? "items" : "map";
            ui.tab = other;
            Hud.draw(p, s, ui, w, 1400);
            if (ui.challengeInfo) fail(tab + ": a change of tab did not close it");
            ui.tab = tab;
            // the time-out
            ui.openChallengeInfo();
            Hud.draw(p, s, ui, w, 5000);
            if (!ui.challengeInfo) fail(tab + ": closed too early");
            Hud.draw(p, s, ui, w, 5000 + ChallengeInfo.SHOW_MS - 1);
            if (!ui.challengeInfo) fail(tab + ": closed before the time-out");
            Hud.draw(p, s, ui, w, 5000 + ChallengeInfo.SHOW_MS);
            if (ui.challengeInfo) fail(tab + ": did not close at the time-out");
            // the challenge ends
            ui.openChallengeInfo();
            Hud.draw(p, s, ui, w, 20000);
            put(s, "run", "challenge", 0);
            Hud.draw(p, s, ui, w, 20100);
            if (ui.challengeInfo) fail(tab + ": stayed open without a challenge");
            // the run ends
            put(s, "run", "challenge", 1);
            ui.openChallengeInfo();
            Hud.draw(p, s, ui, w, 21000);
            Hud.draw(p, null, ui, w, 21100);
            if (ui.infoOpen()) fail(tab + ": stayed open with no run");
            // no challenge, no icon
            put(s, "run", "challenge", 0);
            Ui u2 = new Ui();
            u2.firstDone = true;
            u2.tab = tab;
            Hud.draw(p, s, u2, w, 1000);
            if (goal(u2) != null) fail(tab + ": a run with no challenge has a tappable goal icon");
        }
        System.out.println("ok   challenge taps (map, items, notes): icon opens and closes, strip, tab, time-out, run end close; no challenge no icon");
        // ---- the curse icons: two curses, each its own target, one info at a time
        for (String tab : new String[]{"map", "items", "notes"}) {
            Json.J s = Json.parse(base);
            put(s, "run", "challenge", 1);
            put(s, "floor", "curses", 1 + 64);   // Darkness and Blind
            Ui ui = new Ui();
            ui.firstDone = true;
            ui.tab = tab;
            Hud.draw(p, s, ui, w, 1000);
            if (headerTaps(ui)) fail(tab + ": a tappable icon is back in the header");
            java.util.List<Ui.Hit> icons = passive(ui);
            if (icons.size() == 3) icons.add(0, icons.remove(2));   // the challenge's first, then the two curses
            if (icons.size() != 3) { fail(tab + ": " + icons.size() + " tappable icons, want 3 (challenge and two curses)"); continue; }
            tapOn(ui, icons.get(1));
            if (ui.curseInfo != 0) fail(tab + ": the first curse icon opened " + ui.curseInfo);
            Hud.draw(p, s, ui, w, 1100);
            if (ui.curseInfo != 0 || ui.challengeInfo) fail(tab + ": curse info not up after a redraw");
            tapOn(ui, icons.get(2));
            if (ui.curseInfo != 6 || ui.challengeInfo) fail(tab + ": the second curse icon did not replace it: " + ui.curseInfo);
            Hud.draw(p, s, ui, w, 1200);
            tapOn(ui, icons.get(0));
            if (!ui.challengeInfo || ui.curseInfo >= 0) fail(tab + ": the challenge icon did not replace the curse");
            tapOn(ui, icons.get(2));
            Hud.draw(p, s, ui, w, 1300);
            tapOn(ui, icons.get(2));
            if (ui.infoOpen()) fail(tab + ": the same curse icon again did not close it");
            tapOn(ui, icons.get(2));
            Hud.draw(p, s, ui, w, 1400);
            tapStrip(ui);
            if (ui.infoOpen()) fail(tab + ": a tap on the strip did not close the curse");
            ui.openCurseInfo(0);
            Hud.draw(p, s, ui, w, 2000);
            ui.tab = tab.equals("map") ? "items" : "map";
            Hud.draw(p, s, ui, w, 2100);
            if (ui.infoOpen()) fail(tab + ": a change of tab did not close the curse");
            ui.tab = tab;
            ui.openCurseInfo(0);
            Hud.draw(p, s, ui, w, 3000);
            Hud.draw(p, s, ui, w, 3000 + ChallengeInfo.SHOW_MS - 1);
            if (!ui.infoOpen()) fail(tab + ": curse closed before the time-out");
            Hud.draw(p, s, ui, w, 3000 + ChallengeInfo.SHOW_MS);
            if (ui.infoOpen()) fail(tab + ": curse did not close at the time-out");
            // the floor ends: a new floor (stage) or the curse gone
            ui.openCurseInfo(0);
            Hud.draw(p, s, ui, w, 20000);
            put(s, "floor", "stage", s.get("floor").get("stage").integer() + 1);
            Hud.draw(p, s, ui, w, 20100);
            if (ui.infoOpen()) fail(tab + ": a new floor did not close the curse");
            ui.openCurseInfo(6);
            put(s, "floor", "curses", 1);
            Hud.draw(p, s, ui, w, 20200);
            if (ui.infoOpen()) fail(tab + ": a curse that is gone stayed open");
            ui.openCurseInfo(0);
            Hud.draw(p, s, ui, w, 20300);
            Hud.draw(p, null, ui, w, 20400);
            if (ui.infoOpen()) fail(tab + ": the curse stayed open with no run");
        }
        System.out.println("ok   curse taps (map, items, notes): each icon its own target, one info at a time, icon again, strip, tab, floor, time-out, run end close");
    }

    static Json.J parse(File f) throws Exception { return Json.parse(new String(Files.readAllBytes(f.toPath()), "UTF-8")); }
}
