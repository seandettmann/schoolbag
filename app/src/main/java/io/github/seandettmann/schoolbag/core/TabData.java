package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * T122: the testing data page, opened over the current tab by a long-press on the time line (layout A, read-only).
 * "To test now" lists the mod's own `tests` (those that apply this moment first, "Capture now"; the rest "Waiting");
 * "Mod and app" shows what the mod reports about itself; the bar at the bottom has the time, Copy state and Close.
 * Text only, no game art. The report Copy state puts on the clipboard is built here too, so it can be checked off the device.
 */
final class TabData {
    private TabData() {}

    static final float HEAD_X = 350, HEAD_TOP = 200, HEAD_SIZE = 72;
    static final float X0 = Hud.PX0, X1 = Hud.PX1, PAD = 14;
    static final float BODY = 38, BODY_MID = 34, BODY_MIN = 30;   // never below the Notes tab's small lettering where it fits (38); the long lines shrink to 30 then wrap
    static final float LABEL_SIZE = 40, LABEL_STEP = 44;
    static final float ROW_STEP = 38;
    static final float TOP = 284;
    static final float BAR_TOP = 944, BAR_H = 64, BTN_GAP = 16, BTN_PAD = 22;
    static final String NO_LIST = "No test list from this mod", NONE_NOW = "Nothing to test in this build";

    /** One entry of the mod's `tests`. */
    static final class Entry {
        String id, title, hint, value;
        boolean now;
    }

    /** The entries in the mod's order, those with `now` first; empty without the field (null: an older mod sent none). */
    static List<Entry> entries(Json.J s) {
        Json.J t = s.get("tests");
        if (!t.exists()) return null;
        List<Entry> first = new ArrayList<>(), rest = new ArrayList<>();
        for (Json.J j : t.items()) {
            Entry e = new Entry();
            e.id = j.get("id").str("");
            e.title = j.get("title").str("");
            e.hint = j.get("hint").str("");
            e.value = j.get("value").str("");
            e.now = j.get("now").bool();
            (e.now ? first : rest).add(e);
        }
        first.addAll(rest);
        return first;
    }

    static String status(Entry e) { return e.now ? "Capture now" : "Waiting"; }

    /** A row of "Mod and app": the label, the value, and the ink (0 plain, 1 good, 2 a problem). */
    static final class Row {
        final String label, value;
        final int kind;
        Row(String label, String value, int kind) { this.label = label; this.value = value; this.kind = kind; }
    }

    private static String ms(double v) { return String.format(Locale.ROOT, "%.1f ms", v); }

    /** The rows from fields the app already receives; a missing field reads "n/a". The Ghost row only when the mod sends its signals. */
    static List<Row> rows(Json.J s) {
        List<Row> r = new ArrayList<>();
        Json.J perf = s.get("perf");
        String version = s.get("mod").get("version").exists() ? s.get("mod").get("version").str("n/a") : "n/a";
        String transport = perf.get("transport").exists() ? perf.get("transport").str("n/a").toUpperCase(Locale.ROOT) : "n/a";
        r.add(new Row("Mod", version + " · " + transport, 0));
        r.add(new Row("Per state", perf.has("avgMs") && perf.has("maxMs") ? ms(perf.get("avgMs").num()) + " · worst " + ms(perf.get("maxMs").num()) : "n/a", 0));
        r.add(listRow("Problems", s.get("problems"), false));
        r.add(listRow("Calls unanswered", s.get("misses"), true));
        Json.J c = s.get("collection");
        String save = c.get("status").exists() ? c.get("status").str("n/a") : "n/a";
        if (c.get("path").exists() && "read".equals(save)) save += " · " + c.get("path").str("");
        r.add(new Row("Save", save, 0));
        Json.J g = s.get("players").at(0).get("ghostWatch");
        if (g.exists()) r.add(new Row("Ghost signals", "effect " + yesNo(g.get("lostCurseEffect")) + " · curse " + yesNo(g.get("levelCurseLost"))
                + " · type " + (g.get("type").exists() ? String.valueOf(g.get("type").integer()) : "n/a"), 0));
        return r;
    }

    private static String yesNo(Json.J v) { return !v.exists() ? "n/a" : v.bool() ? "yes" : "no"; }

    private static Row listRow(String label, Json.J list, boolean calls) {
        if (!list.exists()) return new Row(label, "n/a", 0);
        List<Json.J> items = list.items();
        if (items.isEmpty()) return new Row(label, "None", 1);
        return new Row(label, items.size() + " · " + items.get(0).str(""), 2);
    }

    // ---- Copy state's text ----

    /** The plain-text report: the page's lines, then problems, misses, collection and tests, then the raw state as last received. */
    static String report(Json.J s, Ui ui, long now) {
        StringBuilder b = new StringBuilder("Schoolbag testing data\n");
        b.append("App ").append(ui.appVersion.isEmpty() ? "n/a" : ui.appVersion).append("\n\n");
        b.append("To test now\n");
        List<Entry> es = entries(s);
        if (es == null) b.append("  ").append(NO_LIST).append('\n');
        else if (es.isEmpty()) b.append("  ").append(NONE_NOW).append('\n');
        else for (Entry e : es) {
            b.append("  ").append(e.title).append(" - ").append(status(e)).append('\n');
            b.append("    ").append(e.value).append('\n');
            b.append("    ").append(e.hint).append('\n');
        }
        b.append("\nMod and app\n");
        for (Row r : rows(s)) b.append("  ").append(r.label).append(": ").append(r.value).append('\n');
        b.append("\nProblems\n").append(lines(s.get("problems")));
        b.append("\nMisses\n").append(lines(s.get("misses")));
        b.append("\nCollection\n  ").append(s.get("collection").exists() ? Json.write(s.get("collection")) : "n/a").append('\n');
        b.append("\nTests\n  ").append(s.get("tests").exists() ? Json.write(s.get("tests")) : "n/a").append('\n');
        b.append("\nRaw state");
        if (ui.rawState == null) b.append(": n/a\n");
        else b.append(" (received ").append(Math.max(0, (now - ui.rawAt) / 1000)).append(" s ago)\n").append(ui.rawState).append('\n');
        return b.toString();
    }

    private static String lines(Json.J list) {
        if (!list.exists()) return "  n/a\n";
        if (list.items().isEmpty()) return "  none\n";
        StringBuilder b = new StringBuilder();
        for (Json.J j : list.items()) b.append("  ").append(j.str("")).append('\n');
        return b.toString();
    }

    // ---- the page ----

    /** A text fitted to a width: its size (38, 34 or 30) and its lines (wrapped only at the smallest). */
    static final class Fit {
        float size;
        List<String> lines;
    }

    static Fit fit(Painter p, String text, float width) {
        Fit f = new Fit();
        for (float sz : new float[]{BODY, BODY_MID, BODY_MIN}) {
            f.size = sz;
            if (TabItems.spacedWidth(p, Face.SMALL, sz, 0, text) <= width) { f.lines = new ArrayList<>(); f.lines.add(text); return f; }
        }
        f.lines = TabItems.wrapSpaced(p, Face.SMALL, BODY_MIN, 0, text, width);
        if (f.lines.size() > 2) {
            f.lines = new ArrayList<>(f.lines.subList(0, 2));
            f.lines.set(1, cut(p, f.lines.get(1) + "...", width));
        }
        return f;
    }

    /** The text cut from the right, with "..." kept, until it fits. */
    static String cut(Painter p, String text, float width) {
        String t = text;
        while (t.length() > 4 && TabItems.spacedWidth(p, Face.SMALL, BODY_MIN, 0, t) > width) t = t.substring(0, t.length() - 4) + "...";
        return t;
    }

    private static void border(Painter p, float x, float y, float w, float h, int ink) {
        p.rect(x, y, w, 2, ink); p.rect(x, y + h - 2, w, 2, ink);
        p.rect(x, y, 2, h, ink); p.rect(x + w - 2, y, 2, h, ink);
    }

    private static void line(Hud h, String s, float size, float x, float top, int ink) {
        TabItems.spaced(h, Face.SMALL, size, 0, size, s, x, top, ink);
    }

    static void draw(Hud h, Json.J s) {
        Painter p = h.p();
        Ui ui = h.ui();
        ui.wake(h.now() + 1000);   // the numbers move about once a second
        TabItems.spaced(h, Face.TITLE, HEAD_SIZE, TabNotes.HEAD_TRACK, HEAD_SIZE, "Testing data", HEAD_X, HEAD_TOP);
        float y = TOP;
        TabItems.spaced(h, Face.TITLE, LABEL_SIZE, 2, LABEL_SIZE, "To test now", X0, y, Style.INK_1);
        y += LABEL_STEP;
        List<Entry> es = entries(s);
        float inner = X1 - X0 - 2 * PAD;
        if (es == null || es.isEmpty()) {
            line(h, es == null ? NO_LIST : NONE_NOW, BODY, X0 + PAD, y + 4, Style.INK_2);
            y += 56;
        } else {
            for (Entry e : es) {
                Fit v = fit(p, e.value, inner), t = fit(p, e.hint, inner);
                float bh = 6 + 44 + v.lines.size() * v.size + t.lines.size() * (t.size + 2) + 6;
                border(p, X0, y, X1 - X0, bh, e.now ? Style.PLUS : Style.INK_3);
                float yy = y + 6;
                TabItems.spaced(h, Face.TITLE, 40, 1, 44, e.title, X0 + PAD, yy, Style.INK_1);
                String st = status(e);
                float sw = TabItems.spacedWidth(p, Face.SMALL, BODY, 0, st);
                line(h, st, BODY, X1 - PAD - sw, yy + 2, e.now ? Style.PLUS : Style.INK_2);
                yy += 44;
                for (String l : v.lines) { line(h, l, v.size, X0 + PAD, yy, Style.INK_2); yy += v.size; }
                for (String l : t.lines) { line(h, l, t.size, X0 + PAD, yy, Style.INK_1); yy += t.size + 2; }
                y += bh + 8;
            }
        }
        TabItems.spaced(h, Face.TITLE, LABEL_SIZE, 2, LABEL_SIZE, "Mod and app", X0, y, Style.INK_1);
        y += LABEL_STEP;
        for (Row r : rows(s)) {
            line(h, r.label, BODY, X0 + PAD, y, Style.INK_2);
            float room = X1 - PAD - (X0 + PAD + TabItems.spacedWidth(p, Face.SMALL, BODY, 0, r.label)) - 20;
            Fit f = fit(p, r.value, room);
            String v = f.lines.size() == 1 && TabItems.spacedWidth(p, Face.SMALL, f.size, 0, f.lines.get(0)) <= room ? f.lines.get(0) : cut(p, r.value, room);
            float size = f.lines.size() == 1 && v.equals(f.lines.get(0)) ? f.size : BODY_MIN;
            float vw = TabItems.spacedWidth(p, Face.SMALL, size, 0, v);
            line(h, v, size, X1 - PAD - vw, y + (BODY - size) / 2f, r.kind == 1 ? Style.PLUS : r.kind == 2 ? Style.MINUS : Style.INK_1);
            y += ROW_STEP;
        }
        // the bar: Copy state and Close on the right (the time is drawn at the left by Hud.clockOnSheet)
        boolean copied = h.now() < ui.copiedUntil;
        if (copied) ui.wake(ui.copiedUntil);
        float[] c = copyBox(p), x = closeBox(p);
        button(h, c, copied ? "Copied" : "Copy state", copied ? Style.PLUS : Style.INK_1);
        button(h, x, "Close", Style.INK_1);
    }

    private static void button(Hud h, float[] b, String label, int ink) {
        Painter p = h.p();
        border(p, b[0], b[1], b[2], b[3], ink);
        float w = TabItems.spacedWidth(p, Face.SMALL, BODY, 0, label);
        line(h, label, BODY, b[0] + (b[2] - w) / 2f, b[1] + (b[3] - BODY) / 2f, ink);
    }

    /** The Close button's box {x, y, w, h}, right-aligned to the page's edge. */
    static float[] closeBox(Painter p) {
        float w = TabItems.spacedWidth(p, Face.SMALL, BODY, 0, "Close") + 2 * BTN_PAD;
        return new float[]{X1 - w, BAR_TOP, w, BAR_H};
    }

    /** Copy state's box, left of Close (wide enough for "Copy state" and "Copied"). */
    static float[] copyBox(Painter p) {
        float w = TabItems.spacedWidth(p, Face.SMALL, BODY, 0, "Copy state") + 2 * BTN_PAD;
        float[] c = closeBox(p);
        return new float[]{c[0] - BTN_GAP - w, BAR_TOP, w, BAR_H};
    }

    /** The only taps the open page takes: Copy state and Close (registered after everything else is cleared). */
    static void hits(Hud h, Json.J s) {
        Ui ui = h.ui();
        float[] c = copyBox(h.p()), x = closeBox(h.p());
        ui.hit(c[0], c[1], c[2], c[3], () -> ui.copyState(s, System.currentTimeMillis()));
        ui.hit(x[0], x[1], x[2], x[3], () -> ui.dataOpen = false);
        // the time at the left of the bar is the long-press area that closes the page again
        ui.timeArea = new float[]{X0, BAR_TOP - 8, c[0] - BTN_GAP - X0, BAR_H + 16};
    }
}
