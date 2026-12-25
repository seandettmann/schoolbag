package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Performance and its Details (T171; the stills are performance*.png in the art repo,
 * tools/mockups/3dsplus/menus-final-2026-12-25). Positions are in the screen's 1240 x 1080 points. Drawn with
 * Menu; a link's whole row is its tap target. Pages routes to these, steps up from them, and has the verdict's
 * limits (modCostMs, verdictLevel, slowestPart).
 */
final class PerfPages {
    private PerfPages() {}

    /** The link to Details: its middle, and its row's height. */
    static final float LINK_MID = 906, LINK_H = 100;
    /** The game's frame at 60 a second, and the frame time from which the app says it is slow, in ms. */
    static final double FRAME_MS = 16.7, SLOW_MS = 16;
    /** Details' row pitch, and the tighter one when a Slowest part or Controller row is there. */
    static final float ROW_STEP = 51, ROW_STEP_TIGHT = 44;

    /** How many of the volume bar's ten marks a cost lights: its share of a frame in tenths, 1 to 10; none before the first. */
    static int marks(double cost) {
        return cost < 0 ? 0 : (int) Math.max(1, Math.min(10, Math.round(cost / FRAME_MS * 10)));
    }

    static void perf(Hud h) {
        Ui ui = h.ui();
        ui.wake(h.now() + 1000);   // the numbers move about once a second
        Menu m = new Menu(h);
        m.cover("sncdrlb");
        m.header("Performance", null, null, 0, 0);
        double cost = Pages.modCostMs(ui.perf);
        name(m, "mw_themod", 344);
        m.picture("mw_tally" + marks(cost), Menu.CX, 420, 6);
        if (cost < 0) {
            m.sentence("Measuring...", Menu.CX, 482, Menu.BIG, Style.INK_2, Menu.MIDDLE);
        } else {
            int lv = Pages.verdictLevel(cost);
            if (lv == 1) m.sentence(Pages.VERDICTS[lv], Menu.CX, 482, Menu.BIG, Style.INK_1, Menu.MIDDLE);
            else verdict(m, lv == 0, Pages.VERDICTS[lv], 482);
            m.sentence(Math.max(1, Math.round(cost)) + " ms of each 16.7 ms frame", Menu.CX, 544, Menu.BIG, Style.INK_2, Menu.MIDDLE);
        }
        name(m, "mw_theapp", 698);
        boolean smooth = ui.frameMs < SLOW_MS;
        verdict(m, smooth, smooth ? "Drawing smoothly" : "Drawing slowly", 712);
        if (ui.batteryPct >= 0) m.sentence("Battery " + Pages.batteryText(ui), Menu.CX, 774, Menu.BIG, Style.INK_2, Menu.MIDDLE);
        float x = Menu.CX - (m.width("mw_details") + Menu.POINT_NAME) / 2f + Menu.POINT_NAME;
        m.pointer(x, LINK_MID, Menu.POINT_NAME);
        m.middle("mw_details", x, LINK_MID, 1f);
        ui.hit(Menu.LEFT, LINK_MID - LINK_H / 2f, Menu.RIGHT - Menu.LEFT, LINK_H, () -> Pages.open(ui, "details"));
    }

    private static void name(Menu m, String region, float base) {
        m.stand(region, Menu.CX - m.width(region) / 2f, base, 1f);
    }

    /** A tick and green words, or a cross and red ones, centred together. */
    private static void verdict(Menu m, boolean good, String s, float y) {
        float x = Menu.CX - (m.sentenceWidth(s, Menu.BIG) + 58) / 2f;
        if (good) m.tick(x, y + 10, Style.PLUS); else m.cross(x, y + 12, Style.BAD_RED);
        m.sentence(s, x + 58, y, Menu.BIG, good ? Style.PLUS : Style.BAD_RED, Menu.FROM);
    }

    private static String ms1(double v) { return String.format(Locale.ROOT, "%.1f ms", v); }

    private static String pair(Json.J perf, String avg, String max) {
        return String.format(Locale.ROOT, "%.1f ms, worst %.1f", perf.get(avg).num(), perf.get(max).num());
    }

    /** The mod's rows as {label, value}; a row whose number the mod doesn't send is left out. */
    static List<String[]> modRows(Json.J perf) {
        List<String[]> r = new ArrayList<>();
        if (Pages.modCostMs(perf) < 0) {
            for (String l : new String[]{"Drawing the HUD", "Game updates", "Answering the app", "Worst frame", "Lua memory"}) r.add(new String[]{l, "Measuring..."});
            return r;
        }
        if (perf.has("drawAvgMs")) r.add(new String[]{"Drawing the HUD", pair(perf, "drawAvgMs", "drawMaxMs")});
        if (perf.has("updateAvgMs")) r.add(new String[]{"Game updates", pair(perf, "updateAvgMs", "updateMaxMs")});
        if (perf.has("avgMs")) r.add(new String[]{"Answering the app", pair(perf, "avgMs", "maxMs")});
        if (perf.has("frameMaxMs")) r.add(new String[]{"Worst frame", ms1(perf.get("frameMaxMs").num())});
        if (perf.has("luaKb")) r.add(new String[]{"Lua memory", String.format(Locale.ROOT, "%.1f MB", perf.get("luaKb").num() / 1024)});
        Object[] slow = Pages.slowestPart(perf);
        if (slow != null) r.add(new String[]{"Slowest part: " + slow[0], ms1((Double) slow[1])});
        return r;
    }

    /** The app's rows as {label, value}: the Controller row is left out before the hand-back has said anything. */
    static List<String[]> appRows(Ui ui) {
        List<String[]> r = new ArrayList<>();
        r.add(new String[]{"Drawing", ms1(ui.frameMs) + ", " + ui.framesLastMinute + " a minute"});
        int cut = ui.transport.indexOf(" (");   // "UDP (sent on changes)"
        r.add(new String[]{"Reading the mod", ui.transport.isEmpty() ? "Not reading the mod yet"
                : (cut < 0 ? ui.transport : ui.transport.substring(0, cut)) + (ui.readMs >= 0 ? ", " + ms1(ui.readMs) : "")});
        r.add(new String[]{"Screen", ui.viewW + " x " + ui.viewH + (ui.viewW == 1240 && ui.viewH == 1080 ? ""
                : " at " + String.format(Locale.ROOT, "%.2fx", ui.viewScale))});
        r.add(new String[]{"Battery", Pages.batteryText(ui)});
        if (!ui.controller.isEmpty()) r.add(new String[]{"Controller", ui.controller});
        return r;
    }

    static void details(Hud h) {
        Ui ui = h.ui();
        ui.wake(h.now() + 1000);
        Menu m = new Menu(h);
        m.cover("sncdrlb");
        m.header("Details", "sc_coin", "sc_xface", 90, 212);
        List<String[]> mod = modRows(ui.perf), app = appRows(ui);
        float step = Pages.slowestPart(ui.perf) != null || !ui.controller.isEmpty() ? ROW_STEP_TIGHT : ROW_STEP;
        name(m, "mw_themod", 348);
        float y = rows(m, mod, 364, step) + 40;
        name(m, "mw_theapp", y + 60);
        rows(m, app, y + 76, step);
    }

    /** A value cut short with "..." when it would run into its label (a hand-back error's text can be long). */
    static String fit(Menu m, String s, float width) {
        if (m.sentenceWidth(s, Menu.SMALL) <= width) return s;
        while (!s.isEmpty() && m.sentenceWidth(s + "...", Menu.SMALL) > width) s = s.substring(0, s.length() - 1);
        return s.trim() + "...";
    }

    /** Label, dotted leader and value on each row; returns the y after the last. */
    private static float rows(Menu m, List<String[]> rows, float y, float step) {
        for (String[] r : rows) {
            float a = m.sentence(r[0], Menu.LEFT, y, Menu.SMALL, Style.INK_1, Menu.FROM);
            String value = fit(m, r[1], Menu.RIGHT - Menu.LEFT - a - 16);
            float b = m.sentenceWidth(value, Menu.SMALL);
            m.sentence(value, Menu.RIGHT, y, Menu.SMALL, Style.INK_2, Menu.ENDING);
            m.dots(Menu.LEFT + a + 16, Menu.RIGHT - b - 12, y + 30, Style.INK_3);
            y += step;
        }
        return y;
    }
}
