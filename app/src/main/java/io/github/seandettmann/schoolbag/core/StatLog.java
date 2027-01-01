package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The stat log (T216), opened by tapping the six stats on the Notes tab: "My Stats!", a list of the run's changes, newest
 * first, and one stat's receipt (start, its changes oldest first, and the total). The rows are the mod's players[].statLog
 * (docs/protocol.md, "The stat log"); an older mod sends none, and then the stats aren't tappable. Jacob and Esau are shown
 * one at a time. Both pages scroll by whole rows and keep their place by the top row's seq.
 */
final class StatLog {
    private StatLog() {}

    static final int STATS = Chances.MARKED;
    static final String TITLE = "My Stats!", NOTHING = "Nothing yet!", UNKNOWN = "No idea", REROLLED = "Rerolled";
    private static final String[] NOW = {"Speed now", "Tears now", "Damage now", "Range now", "Shot speed now", "Luck now"};
    private static final int D4 = 284;
    private static final String PENNY = "penny_lucky", OLD_PENNY = "cr-11";   // an older art bundle: the Bag of Crafting's

    // the picked stills' places (stat-log-2026-12-29), in screen points
    static final float CX = 612, LEFT = 232, RIGHT = 962;
    static final float TITLE_TOP = 172, TITLE_SIZE = 76, TITLE_TRACK = 4.1f;
    static final float PICK_Y = 306, PICK_STEP = 112;
    static final float HEAD_Y = 208, HEAD_JACOB = 384, HEAD_ESAU = 840, HEAD_FAINT = 0.35f, UNLIT = 0.4f;
    // the list
    static final float LIST_TOP = 365, LIST_BOTTOM = 900, ROW = 106, TALL = 146, NAME_X = 342, ICON_X = 280;
    static final float LINE = 38, NAME_PAD = 8;   // a wrapped name's lines; a third or later line makes the row taller still
    // the receipt
    static final float START_Y = 402, STEP = 62, LINE_GAP = 42, WORD_X = 320, RECEIPT_ICON_X = 272;
    static final int RECEIPT_ROWS = 6;
    // a challenge's or curse's name takes the bottom of the page
    static final int INFO_ROWS = 3;
    static final float INFO_BOTTOM = 700;
    static final float BAR_X = 980, BAR_W = 9;

    /** One change in the list: the mod's row, laid out. */
    static final class Entry {
        Json.J row;
        String[] name;            // one line, or more when it is too long
        float size;               // their lettering
        String where;
        List<int[]> changes;      // {stat, hundredths}, in the stats' order
        boolean over, tall;
        float height() { return tall ? TALL + Math.max(0, name.length - 2) * LINE : ROW; }
    }

    /** The log to show: the shown brother's, or the player's; NONE from a mod without one. */
    static Json.J log(Hud h, Json.J player) {
        Json.J[] tw = h.twins();
        Json.J log = player.get("statLog");
        if (tw != null && h.ui().logTwin == 1 && tw[1].get("statLog").exists()) return tw[1].get("statLog");
        return log;
    }

    /** On the Notes page: a tap anywhere on the six stats' block opens the list (only with a log). */
    static void wayIn(Hud h, Json.J player) {
        if (!player.get("statLog").exists()) return;
        Ui ui = h.ui();
        ui.hit(Chances.LINE_L, Chances.LINE_1, Chances.LINE_R - Chances.LINE_L, Chances.LINE_2 + 4 - Chances.LINE_1, ui::openLog);
    }

    /** Draws the open page over the parchment; false when it isn't open, or there is no log to show. */
    static boolean draw(Hud h, Json.J s, Json.J player) {
        Ui ui = h.ui();
        ui.logSeqs = null;
        if (!ui.logOpen || !player.get("statLog").exists()) return false;
        Painter p = h.p();
        int type = player.get("type").integer();
        if (type != ui.logType) { ui.logType = type; ui.logAnchor = ui.receiptAnchor = -1; }   // Tainted Lazarus's other log
        Json.J log = log(h, player);
        for (char c : "sncdrlb".toCharArray()) {   // the parchment's doodles would cross the words
            int[] b = Menu.doodle(c);
            Hud.sheetPart(p, "paper3ds_plain", b[0], b[1], b[2], b[3]);
        }
        // the paper: back from the receipt to the list, from the list to the Notes page (the taps below lie over it)
        ui.hit(Hud.SHEET_LEFT, Hud.SHEET_TOP, Hud.SHEET_RIGHT - Hud.SHEET_LEFT, Hud.SHEET_BOTTOM - Hud.SHEET_TOP,
                ui.logStat >= 0 ? () -> ui.logStat = -1 : (Runnable) ui::closeLog);
        float tw = TabItems.spacedWidth(p, Face.TITLE, TITLE_SIZE, TITLE_TRACK, TITLE);
        TabItems.spaced(h, Face.TITLE, TITLE_SIZE, TITLE_TRACK, TITLE_SIZE, TITLE, Math.round(CX - tw / 2), TITLE_TOP);
        heads(h, player);
        picker(h);
        if (ui.logStat < 0) list(h, s, log);
        else receipt(h, log);
        return true;
    }

    private static void heads(Hud h, Json.J player) {
        Json.J[] tw = h.twins();
        if (tw == null || !tw[1].get("statLog").exists()) return;
        Painter p = h.p();
        Ui ui = h.ui();
        for (int k = 0; k < 2; k++) {
            String region = k == 0 ? "head_jacob" : "head_esau";
            int[] sz = p.size(region);
            if (sz == null) continue;
            float cx = k == 0 ? HEAD_JACOB : HEAD_ESAU;
            p.sprite(region, Math.round(cx - sz[0] * 1.5f), Math.round(HEAD_Y - sz[1] * 1.5f), 3, k == ui.logTwin ? 1f : HEAD_FAINT);
            if (k == ui.logTwin) p.rect(cx - 30, HEAD_Y + sz[1] * 1.5f + 6, 60, 4, Style.INK_1);
            final int who = k;
            ui.hit(cx - 56, HEAD_Y - 44, 112, 100, () -> {
                if (ui.logTwin != who) { ui.logTwin = who; ui.logAnchor = ui.receiptAnchor = -1; }
            });
        }
    }

    static float pickX(int stat) { return CX + (stat - 2.5f) * PICK_STEP; }

    /** The six stats' icons: all lit on the list; on a receipt its own, underlined, the others faded. */
    private static void picker(Hud h) {
        Painter p = h.p();
        Ui ui = h.ui();
        int on = ui.logStat;
        if (on >= 0) {
            p.group(UNLIT);
            for (int i = 0; i < STATS; i++) if (i != on) statIcon(p, i, pickX(i) - 32, PICK_Y, 4);
            p.endGroup();
        }
        for (int i = 0; i < STATS; i++) {
            float x = pickX(i);
            if (on < 0 || i == on) statIcon(p, i, x - 32, PICK_Y, 4);
            if (i == on) { p.rect(x - 34, PICK_Y + 44, 68, 4, Style.INK_1); p.rect(x - 30, PICK_Y + 48, 60, 2, Style.INK_1); }
            final int stat = i;
            ui.hit(x - PICK_STEP / 2, PICK_Y - 44, PICK_STEP, 104, () -> {
                ui.logStat = ui.logStat == stat ? -1 : stat;
                ui.receiptAnchor = -1;
            });
        }
    }

    private static void statIcon(Painter p, int stat, float x, float cy, int zoom) {
        Chances.icon(p, Chances.STATS[stat][0], Math.round(x), Math.round(cy), zoom);
    }

    // ---- the list ----

    private static void list(Hud h, Json.J s, Json.J log) {
        Painter p = h.p();
        Ui ui = h.ui();
        List<Entry> all = entries(h, s, log);
        if (all.isEmpty()) {
            float w = TabItems.spacedWidth(p, Face.TITLE, TabItems.NOTE_SIZE, TabItems.NOTE_TRACK, NOTHING);
            TabItems.spaced(h, Face.TITLE, TabItems.NOTE_SIZE, TabItems.NOTE_TRACK, TabItems.NOTE_SIZE, NOTHING, Math.round(CX - w / 2), TabItems.NOTE_TOP);
            return;
        }
        float bottom = h.infoUp() ? INFO_BOTTOM : LIST_BOTTOM;
        int n = all.size(), max = n - 1;
        float sum = all.get(max).height();
        while (max > 0 && sum + all.get(max - 1).height() <= bottom - LIST_TOP) sum += all.get(--max).height();
        int[] seqs = new int[n];
        for (int i = 0; i < n; i++) seqs[i] = all.get(i).row.get("seq").integer();
        int top = Math.min(max, indexOf(seqs, ui.logAnchor, true));
        int shown = 0;
        float y = LIST_TOP;
        for (int i = top; i < n && (i == top || y + all.get(i).height() <= bottom); i++, shown++) {   // the top row always shows
            entry(h, all.get(i), y);
            y += all.get(i).height();
        }
        scrolls(ui, seqs, top, max, Math.max(1, shown - 1));
        if (max > 0) bar(p, 376, h.infoUp() ? INFO_BOTTOM : 902, top, max, shown, n);
    }

    /** The log's rows as the list shows them, newest first. */
    static List<Entry> entries(Hud h, Json.J s, Json.J log) {
        List<Json.J> rows = log.get("rows").items();
        boolean greed = s.get("run").get("difficulty").integer() >= 2;
        List<Entry> out = new ArrayList<>();
        for (int i = rows.size() - 1; i >= 0; i--) out.add(entry(h.p(), h.words(), rows.get(i), greed));
        return out;
    }

    static Entry entry(Painter p, Words w, Json.J row, boolean greed) {
        Entry e = new Entry();
        e.row = row;
        e.over = row.get("over").exists();
        e.changes = new ArrayList<>();
        for (int i = 0; i < STATS; i++) {
            Json.J c = row.get("changes").get(Chances.STATS[i][1]);
            if (c.exists()) e.changes.add(new int[]{i, c.integer()});
        }
        fitName(p, e, name(w, row), nameRoom(p, e.changes));
        e.tall = e.changes.size() > 4 || e.name.length > 1;
        e.where = where(w, row, greed);
        return e;
    }

    /** From the name's left edge to the numbers. */
    static float nameRoom(Painter p, List<int[]> changes) {
        float left = changes.size() > 2 ? 640 : 760;
        if (changes.size() == 1) left = RIGHT - changeWidth(p, changes.get(0)[1], 3, 52);
        return left - NAME_X - 16;
    }

    private static float changeWidth(Painter p, int v, int iconZoom, float size) {
        return 16 * iconZoom + 10 + p.width(Face.NUMBER, size, signed(v));
    }

    /**
     * One line at 54 or 38 where it fits; else two at 38, or as many as its words need (causes that came together). Only a
     * word wider than the room shrinks the lettering.
     */
    private static void fitName(Painter p, Entry e, String name, float room) {
        e.name = new String[]{name};
        e.size = 54;
        if (width(p, name, e.size) <= room) return;
        e.size = 38;
        if (width(p, name, e.size) <= room) return;
        float widest = 0;
        for (String word : name.split(" ")) widest = Math.max(widest, width(p, word, 38));
        e.size = 38 * Math.min(1, room / widest);
        String[] two = split(p, name);
        if (two != null && Math.max(width(p, two[0], e.size), width(p, two[1], e.size)) <= room) e.name = two;
        else e.name = TabItems.wrapSpaced(p, Face.SMALL, e.size, track(e.size), name, room).toArray(new String[0]);
    }

    /** The space that makes two lines most alike, or null without one. */
    private static String[] split(Painter p, String s) {
        String[] best = null;
        float least = Float.MAX_VALUE;
        for (int i = s.indexOf(' '); i >= 0; i = s.indexOf(' ', i + 1)) {
            String a = s.substring(0, i), b = s.substring(i + 1);
            float w = Math.max(width(p, a, 38), width(p, b, 38));
            if (w < least) { least = w; best = new String[]{a, b}; }
        }
        return best;
    }

    /** What the row's cause is called; causes that came together are joined, the first first. */
    static String name(Words w, Json.J row) {
        StringBuilder b = new StringBuilder(cause(w, row));
        for (Json.J a : row.get("also").items()) b.append(" + ").append(cause(w, a));
        return b.toString();
    }

    private static String cause(Words w, Json.J c) {
        String kind = c.get("kind").str(""), name = w.text(c.get("name").str(""));
        if (kind.equals("reroll")) return REROLLED;
        if (kind.equals("penny")) return w.text("#LUCKY_PENNY_NAME");
        if (kind.equals("form")) while (name.endsWith("!") || name.endsWith("\uFF01")) name = name.substring(0, name.length() - 1);   // the banner's shout
        return name.isEmpty() || kind.equals("none") ? UNKNOWN : name;
    }

    /** "Depths I", then "x3" for repeats, then how it ended or that it was lost. */
    static String where(Words w, Json.J row, boolean greed) {
        StringBuilder b = new StringBuilder(Floors.rowName(w, row.get("stage").integer(), row.get("stageType").integer(), row.get("xl").bool(), greed));
        int times = row.get("times").integer();
        if (times > 1) b.append(" x").append(times);
        String over = ended(row);
        if (over != null) b.append(", ").append(over);
        if (row.get("lost").bool()) b.append(", ").append(row.get("kind").str("").equals("trinket") ? "dropped" : "lost");
        return b.toString();
    }

    private static String ended(Json.J row) {
        String over = row.get("over").str("");
        return over.equals("room") ? "one room" : over.equals("time") ? "wore off" : null;
    }

    private static void entry(Hud h, Entry e, float y) {
        Painter p = h.p();
        float cy = y + (e.tall ? e.height() / 2 - 3 : 53);
        picture(h, e.row, ICON_X, cy, 3, 1f);
        float room = nameRoom(p, e.changes);
        float whereTop;
        if (e.name.length > 1) {
            for (int i = 0; i < e.name.length; i++) word(h, e.name[i], NAME_X, y + NAME_PAD + i * LINE, e.size, Style.INK_1);
            whereTop = y + NAME_PAD + e.name.length * LINE + 4;
        } else {
            word(h, e.name[0], NAME_X, cy - (e.tall ? 30 : 18) - e.size / 2, e.size, Style.INK_1);
            whereTop = cy + (e.tall ? 4 : 11);
        }
        word(h, e.where, NAME_X, whereTop, shrunk(p, e.where, 38, room), Style.INK_3);
        int n = e.changes.size();
        if (n == 1) {
            int[] c = e.changes.get(0);
            change(h, c, RIGHT - changeWidth(p, c[1], 3, 52), cy, 3, 52, colour(c[1], e.over));
            return;
        }
        int cols = n > 2 ? 2 : 1;
        for (int k = 0; k < n; k++) {
            int[] c = e.changes.get(k);
            float x = RIGHT - (cols - k % cols) * 152 + 6;
            float dy = n > 4 ? (k / cols - 1) * 44 : k / cols == 0 ? -23 : 23;
            change(h, c, x, cy + dy, 2, 39, colour(c[1], e.over));
        }
    }

    private static int colour(int v, boolean over) { return over ? Style.INK_3 : v > 0 ? Style.PLUS : Style.MINUS; }

    private static void change(Hud h, int[] c, float x, float cy, int iconZoom, float size, int color) {
        statIcon(h.p(), c[0], x, cy, iconZoom);
        number(h, signed(c[1]), x + 16 * iconZoom + 10, cy, size, color);
    }

    // ---- the receipt ----

    /** What the stat adds up to: the start and every counted change, in hundredths. */
    static long total(Json.J log, int stat) {
        String key = Chances.STATS[stat][1];
        long sum = log.get("start").get(key).lng();
        for (Json.J r : log.get("rows").items()) if (!r.get("over").exists()) sum += r.get("changes").get(key).lng();
        return sum;
    }

    private static void receipt(Hud h, Json.J log) {
        Painter p = h.p();
        Ui ui = h.ui();
        int stat = ui.logStat;
        String key = Chances.STATS[stat][1];
        List<Json.J> rows = new ArrayList<>();
        for (Json.J r : log.get("rows").items()) if (r.get("changes").has(key)) rows.add(r);
        int n = rows.size(), fits = h.infoUp() ? INFO_ROWS : RECEIPT_ROWS, max = Math.max(0, n - fits);
        int[] seqs = new int[n];
        for (int i = 0; i < n; i++) seqs[i] = rows.get(i).get("seq").integer();
        int top = Math.min(max, indexOf(seqs, ui.receiptAnchor, false));
        scrolls(ui, seqs, top, max, Math.max(1, fits - 1));

        word(h, log.get("late").bool() ? "Earlier" : "Start", WORD_X, START_Y - 19, 38, Style.INK_3);
        numberEnd(h, value(log.get("start").get(key).lng()), RIGHT - 20, START_Y, 52, Style.INK_1);
        float y = START_Y;
        for (int i = top; i < n && i < top + fits; i++) {
            y += STEP;
            receiptRow(h, rows.get(i), key, y);
        }
        if (max > 0) bar(p, START_Y + STEP / 2, y + STEP / 2, top, max, fits, n);
        y += LINE_GAP;
        for (float a = LEFT; a < RIGHT; a += 16) p.rect(a, y + (((int) (a / 16)) % 3 == 0 ? 2 : 0), Math.min(16, RIGHT - a), 4, Style.PENCIL);
        String total = value(total(log, stat));
        float room = RIGHT - 20 - p.width(Face.NUMBER, 78, total) - 24 - WORD_X;
        word(h, NOW[stat], WORD_X, y + 26, shrunk(p, NOW[stat], 54, room), Style.INK_1);
        numberEnd(h, total, RIGHT - 20, y + 54, 78, Style.INK_1);
    }

    /** The room a receipt's name has: up to its change, or to "one room" / "wore off" before it. */
    static float receiptRoom(Painter p, Json.J row, String key) {
        float change = p.width(Face.NUMBER, 52, signed(row.get("changes").get(key).integer()));
        String over = ended(row);
        float end = over == null ? RIGHT - 20 - change : tagEnd(p, change) - width(p, over, 38);
        return end - 20 - WORD_X;
    }

    private static float tagEnd(Painter p, float change) { return RIGHT - 20 - Math.max(change, p.width(Face.NUMBER, 52, "+9.99")) - 24; }

    private static void receiptRow(Hud h, Json.J row, String key, float y) {
        Painter p = h.p();
        int v = row.get("changes").get(key).integer();
        String over = ended(row);
        picture(h, row, RECEIPT_ICON_X, y, 2, over != null ? 0.5f : 1f);
        String name = name(h.words(), row);
        float room = receiptRoom(p, row, key);
        int ink = over != null ? Style.INK_3 : Style.INK_1;
        float size = shrunk(p, name, 38, room);
        String[] two = size < 30 ? split(p, name) : null;
        if (two != null) {
            float two30 = Math.min(30, 38 * room / Math.max(width(p, two[0], 38), width(p, two[1], 38)));
            word(h, two[0], WORD_X, y - 29, two30, ink);
            word(h, two[1], WORD_X, y - 1, two30, ink);
        } else word(h, name, WORD_X, y - size / 2, size, ink);
        if (over != null) word(h, over, tagEnd(p, p.width(Face.NUMBER, 52, signed(v))) - width(p, over, 38), y - 19, 38, Style.INK_3);
        numberEnd(h, signed(v), RIGHT - 20, y, 52, colour(v, over != null));
    }

    // ---- scrolling ----

    /** The top row's place: the anchor's, or the next one on if that row has gone; 0 with no anchor. */
    static int indexOf(int[] seqs, int anchor, boolean newestFirst) {
        if (anchor < 0) return 0;
        for (int i = 0; i < seqs.length; i++) if (seqs[i] == anchor) return i;
        for (int i = 0; i < seqs.length; i++) if (newestFirst ? seqs[i] < anchor : seqs[i] > anchor) return i;
        return Math.max(0, seqs.length - 1);
    }

    private static void scrolls(Ui ui, int[] seqs, int top, int max, int step) {
        ui.logSeqs = seqs;
        ui.logTop = top;
        ui.logMax = max;
        ui.logStep = step;
    }

    /** A swipe: moves the page last drawn by most of what it shows; false at either end. */
    static boolean scroll(Ui ui, int dir) {
        if (!ui.logOpen || ui.logSeqs == null) return false;
        int to = Math.max(0, Math.min(ui.logMax, ui.logTop + dir * ui.logStep));
        if (to == ui.logTop) return false;
        ui.logTop = to;
        int anchor = to == 0 ? -1 : ui.logSeqs[to];   // at the top it stays with the top
        if (ui.logStat < 0) ui.logAnchor = anchor; else ui.receiptAnchor = anchor;
        return true;
    }

    /** My Stuff!'s scroll bar. */
    private static void bar(Painter p, float from, float to, int top, int max, int shown, int n) {
        float track = to - from, thumb = Math.max(40, track * shown / n);
        TabItems.roundBar(p, BAR_X, from, BAR_W, track, Style.fade(Style.INK_1, 0x18));
        TabItems.roundBar(p, BAR_X, from + (track - thumb) * top / max, BAR_W, thumb, Style.INK_3);
    }

    // ---- pictures and lettering ----

    /** What caused a change, its drawn pixels centred on cx, cy. */
    private static void picture(Hud h, Json.J row, float cx, float cy, int z, float a) {
        Painter p = h.p();
        int id = row.get("id").integer();
        switch (row.get("kind").str("")) {
            case "item": case "active": if (item(p, "items", id, cx, cy, z, a)) return; break;
            case "trinket": if (item(p, "trinkets", id, cx, cy, z, a)) return; break;
            case "reroll": if (item(p, "items", D4, cx, cy, z, a)) return; break;
            case "card":
                if (id > 0) { Cards.draw(p, id, Math.round(cx - 8 * z), Math.round(cy - 12 * z), z, a); return; }
                break;
            case "pill": {
                String r = "pill-" + (row.get("color").integer() & 2047);
                if (row.get("color").integer() > 0 && region(p, r, cx, cy, z, a)) return;
                break;
            }
            case "form": if (region(p, "form_" + id, cx, cy, Math.min(z, 2), a)) return; break;
            case "penny": if (region(p, PENNY, cx, cy, z, a) || region(p, OLD_PENNY, cx, cy, z, a)) return; break;
            default: break;   // a character change, or no known cause
        }
        region(p, "c_question", cx, cy, z, a);
    }

    private static boolean item(Painter p, String kind, int id, float cx, float cy, int z, float a) {
        int[] b = p.pictureBounds(kind, id);
        return b != null && p.picture(kind, id, Math.round(cx - b[2] * z / 2f), Math.round(cy - b[3] * z / 2f), z, a, true);
    }

    private static boolean region(Painter p, String r, float cx, float cy, int z, float a) {
        int[] b = p.regionBounds(r);
        if (b == null) return false;
        p.spritePart(r, b[0], b[1], b[2], b[3], Math.round(cx - b[2] * z / 2f), Math.round(cy - b[3] * z / 2f), z, a);
        return true;
    }

    private static float track(float size) { return size >= 54 ? 1.2f : 0; }

    static float width(Painter p, String s, float size) { return TabItems.spacedWidth(p, Face.SMALL, size, track(size), s); }

    private static float shrunk(Painter p, String s, float size, float room) {
        float w = width(p, s, size);
        return w <= room ? size : size * room / w;
    }

    private static void word(Hud h, String s, float x, float top, float size, int color) {
        TabItems.spaced(h, Face.SMALL, size, track(size), size, s, Math.round(x), top, color);
    }

    private static void number(Hud h, String t, float x, float cy, float size, int color) {
        h.p().text(Face.NUMBER, size, t, Math.round(x), Face.NUMBER.baseline(cy - size / 2f - Math.round(size / 13), size, size), color);
    }

    private static void numberEnd(Hud h, String t, float end, float cy, float size, int color) {
        number(h, t, end - h.p().width(Face.NUMBER, size, t), cy, size, color);
    }

    static String value(long hundredths) { return String.format(Locale.ROOT, "%.2f", hundredths / 100.0); }

    static String signed(int hundredths) { return String.format(Locale.ROOT, "%+.2f", hundredths / 100.0); }
}
