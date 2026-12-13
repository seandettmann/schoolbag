package io.github.seandettmann.schoolbag.core;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The pages outside a run, on the 3DS paper (T73, Dec 12 2026): the game's pale menu wall with its doodles up
 * behind, and on it the same parchment the tabs use (Hud.sheet). On the paper, the welcome page: SCHOOLBAG as
 * the game's artist lettered it, a line from Isaac for what's going on (Lines), Settings, Help and About in
 * the game's HUD font (the pickup font, 10x, no icons; Sean, Dec 11 2026) and one of the loading screen's little
 * pictures, always moving. Settings, Help, About and Language open on the same paper, each with its
 * hand-lettered title and a Back in the HUD font. (A bundle without the font keeps the hand lettering.)
 *
 * Positions are in sheet pixels, a quarter of a screen point, from the screen's top-left (the 3DS mock-ups'
 * 1240 x 1080 points), and drawn at 4x like the rest of the game's art. Lines drop a pixel every 33 across,
 * the slope the hand lettering has always had.
 */
final class Pages {
    private Pages() {}

    static final int Z = 4;
    // Isaac's line is drawn at 3x, a size down from the rest (Sean, Nov 28 2026), so
    // more of the lines fit on one line: 58 of the 101, against 23 at 4x
    static final int LINE_Z = 3;
    static final float SLOPE = 0.03f;
    static final float TILT = (float) Math.toDegrees(Math.atan(SLOPE));
    /** The page's centre across, in sheet pixels (620 points: the 3DS paper's). */
    static final int CX = 155;
    /** The width Isaac's line can have, in sheet pixels (the old sheet's, 660 points). */
    static final int LINE_W = 165;
    /** The paper's inside edges for the pictures, in sheet pixels: the right one clear of the curl. */
    static final int PAPER_LEFT = 45, PAPER_RIGHT = 256;
    // the entries' ink centres (points), left edge (sheet pixels), and the back entry's centre (points)
    static final int[] ENTRY_Y = {538, 699, 860};
    static final int ENTRY_X = 80, BACK_X = 74, BACK_Y = 912;
    // the entries and Back in the pickup font (T73b), at 10x: the pen's left (points) and each line's top (points); the
    // white fill's left lands on x 320 (160 in from the parchment's edge) for the entries, x 300 for Back
    static final int PF_ZOOM = 10;
    static final int PF_X = 320, PF_BACK_X = 300;
    static final int[] PF_Y = {480, 640, 800};
    static final int PF_BACK_Y = 840;
    // the picture's right edge and bottom (sheet pixels) and the lowest its bottom goes
    // the welcome title's top and Isaac's line's first row (sheet pixels)
    static final int TITLE_TOP = 56, LINE_TOP = 91;
    static final int PICTURE_RIGHT = 230, PICTURE_BOTTOM = 233, PICTURE_FLOOR = 237;
    // the rule under Isaac's line, in points: its left, width and thickness, and the top of one under a line of one row
    static final int RULE_X = 454, RULE_W = 332, RULE_H = 3, RULE_Y = 442, RULE_ROW = 44;
    // the text pages' left edge and width (points) and the pages' title tops (sheet pixels: the paper's top edge slopes)
    // each page's text top (sheet pixels)
    static final int SETTINGS_TOP = 89, HELP_TOP = 84, ABOUT_TOP = 88, LANGUAGE_TOP = 88;
    static final int BODY_X = 304, BODY_W = 656;
    static final int[] TITLE_Y = {49, 47, 48, 49}; // Settings, Help, About, Language
    // the picture swaps between its two frames every 167 ms, steadily, like the
    // title screen's Press Start drawing (5 of the game's 30 frames a second)
    static final long PICTURE_MS = 167;
    // after this long with no word from the mod, Isaac asks about the mod
    static final long HINT_MS = 3 * 60_000;
    // another mod answering on the port counts for this long
    static final long PORT_MS = 10_000;
    // the drawings (dr<N>, from the loading screens) are drawn at the biggest whole zoom up to this
    // that fits beside the entries; the four little pictures at the page's own 4x
    static final int DRAWING_ZOOM = 4;
    /** The hand lettering's dice (Render's seed=N fixes them so two renders of a page match). */
    static Random RNG = new Random();
    /** Isaac's line: the game's font at 3 of its 16-pixel grid, one row every 12 sheet pixels. */
    static final int SUB = 48, ROW = 12;
    /** Points the line's box is raised, so a row's capitals start about at its row's top. */
    static final int SUB_RAISE = 6;
    static final String[][] ENTRIES = {{"main", "SETTINGS", "Settings"}, {"help", "HELP", "Help"}, {"about", "ABOUT", "About"}};
    // the ink of the game's main menu words (gamemenu.png, statsmenu.png: 55, 43, 45), which the pictures and
    // most hand letters are cut from; the unlock papers' ink (Style.INK_1, 54, 47, 45) is a hair different

    // ---- shared ----

    /** A sheet x in points on the screen. */
    static float sx(Hand.Kit k, float x) { return x * Z; }
    static float sy(Hand.Kit k, float y) { return y * Z; }

    /** The paper's inside edges over rows y0 to y1 (sheet pixels), for what must stay on it. */
    static int leftAt(int y0, int y1) { return PAPER_LEFT; }
    static int rightAt(int y0, int y1) { return PAPER_RIGHT; }

    // the entries' and pages' titles, lettered once and the same every time
    static final String[] WORDS = {"SETTINGS", "HELP", "ABOUT", "BACK", "LANGUAGE"};
    private static Map<String, Hand.Line> words;
    private static Hand.Kit wordsKit;

    static Hand.Line word(Hand.Kit k, String text) {
        if (wordsKit != k) {
            wordsKit = k;
            words = new HashMap<>();
            Hand.Writer w = new Hand.Writer(k, 11);
            for (String s : WORDS) words.put(s, w.line(s, Hand.BIG, SLOPE));
        }
        return words.get(text);
    }

    /** Whatever page is open outside a run, on the wall and the sheet. */
    static void draw(Hud h) {
        Painter p = h.p();
        Hand.Kit k = Hand.kit(p);
        if (k == null) { plain(h, true); return; }
        wall(h, k, 1f);
        Hud.sheet(p);
        contents(h, k);
    }

    /**
     * The wall behind the page (F2: at an opacity, over the floor's own backdrop, while a run starts or ends): the
     * wall reaches 3 game pixels (12 points) past every edge: more than the pixel shift's 8, so the floor never shows
     * (Sean, Nov 27 2026)
     */
    static void wall(Hud h, Hand.Kit k, float alpha) {
        h.p().sprite("wel_bg", -k.margin * Z, -k.margin * Z, Z, alpha);
    }

    /** F2: the page's contents (what is on the paper) at an opacity, as one piece. The wall and the sheet are not part of it. */
    static void contents(Hud h, float alpha) {
        Painter p = h.p();
        Hand.Kit k = Hand.kit(p);
        if (alpha < 1f) p.group(alpha);
        if (k == null) plain(h, false); else contents(h, k);
        if (alpha < 1f) p.endGroup();
    }

    /** F2: the wall alone, at an opacity (a bundle without the art: the wall's colour). */
    static void wall(Hud h, float alpha) {
        Hand.Kit k = Hand.kit(h.p());
        if (k != null) { wall(h, k, alpha); return; }
        h.p().rect(-12, -12, Hud.W + 24, Hud.H + 24, (Style.WALL & 0xFFFFFF) | (Math.round(255 * alpha) << 24));
    }

    private static void contents(Hud h, Hand.Kit k) {
        Ui ui = h.ui();
        switch (ui.settings) {
            case "main": settings(h, k); break;
            case "language": language(h, k); break;
            case "help": help(h, k); break;
            case "about": about(h, k); break;
            default: home(h, k);
        }
    }

    /** Without the welcome art in the bundle: the wall's colour and Isaac's line. */
    private static void plain(Hud h, boolean wall) {
        Painter p = h.p();
        if (wall) p.rect(-12, -12, Hud.W + 24, Hud.H + 24, Style.WALL);
        h.centered(Face.TITLE, 100, 100, "Schoolbag", 0, 380, Hud.W, Style.INK_1);
        Lines.Line l = deal(h);
        if (l != null) h.centered(Face.SMALL, 48, 56, l.text, 0, 500, Hud.W, Style.INK_1);
    }

    // ---- the welcome page ----

    /** What's going on, for Isaac's line: the first that applies, problems first. */
    static String state(Hud h) {
        Ui ui = h.ui();
        long now = h.now();
        if (ui.tapForController) return Lines.CONTROLLER;
        if ("app".equals(ui.outdated)) return Lines.APP_OLD;
        if ("mod".equals(ui.outdated)) return Lines.MOD_OLD;
        if (ui.foreignAt > ui.lastAnswer && now - ui.foreignAt < PORT_MS) return Lines.PORT;
        if (!ui.everAnswered) {
            if (now - ui.openedAt > HINT_MS) return Lines.NO_ANSWER;
            return ui.firstDone ? Lines.STARTING : Lines.FIRST;
        }
        if ("win".equals(ui.runEnd)) return Lines.WIN;
        if ("loss".equals(ui.runEnd)) return Lines.DEATH;
        if ("saved".equals(ui.runEnd)) return Lines.SAVED;
        return Lines.BETWEEN;
    }

    /**
     * Isaac's line: a new one (and a new picture) each time the page appears,
     * and a new line whenever what's going on changes while it shows. After a
     * run, its ending's line shows once; the next time the page appears it's a
     * between-runs line.
     */
    static Lines.Line deal(Hud h) {
        Ui ui = h.ui();
        if (ui.welcomeFresh && ui.runEndShown) { ui.runEnd = null; ui.runEndShown = false; }
        String state = state(h);
        boolean fresh = ui.welcomeFresh || ui.welcomeState == null;
        if (fresh || !state.equals(ui.welcomeState)) {
            ui.killer = Lines.DEATH.equals(state) ? GameData.killer(h.p(), ui.killedBy) : null;
            Lines.Line l = ui.decks().deal(state, line -> !line.killer() || ui.killer != null);
            ui.welcomeLine = l;
            ui.welcomeState = state;
            // a line tied to a picture shows that picture; any other line, the deck's next
            if (l != null && l.picture != null) ui.picture = ui.pictureDecks().deal(Pictures.WELCOME, Pictures.pool(h.p(), Pictures.WELCOME), l.picture);
            else if (fresh || ui.picture == null) ui.picture = ui.pictureDecks().deal(Pictures.WELCOME, Pictures.pool(h.p(), Pictures.WELCOME), null);
            if (state.equals(Lines.DEATH) || state.equals(Lines.WIN) || state.equals(Lines.SAVED)) ui.runEndShown = true;
            ui.welcomeFresh = false;
        }
        return ui.welcomeLine;
    }

    /** The title's place: centred across the paper, {x, y, w, h} in sheet pixels. */
    static int[] titleBox(Painter p, Hand.Kit k) {
        int[] ts = p.size("wel_title");
        int tw = ts == null ? 0 : ts[0], th = ts == null ? 0 : ts[1];
        return new int[]{CX - tw / 2, TITLE_TOP, tw, th};
    }

    /** Where Isaac's line starts (sheet pixels down) and how wide it can be (sheet pixels). */
    static int[] lineBox(Painter p, Hand.Kit k) {
        return new int[]{LINE_TOP, LINE_W};
    }

    private static void home(Hud h, Hand.Kit k) {
        Painter p = h.p();
        Ui ui = h.ui();
        Lines.Line line = deal(h);

        int[] t = titleBox(p, k);
        p.sprite("wel_title", sx(k, t[0]), sy(k, t[1]), Z, 1f);

        // Isaac's line under it, in the game's font, centred across the paper and stepping down with the slope;
        // two rows at most (LineCheck)
        int[] lb = lineBox(p, k);
        int y = lb[0], avail = lb[1];
        String killer = ui.killer != null ? ui.killer : GameData.killer(p, ui.killedBy);
        String text = line == null ? "" : line.text.replace("{KILLER}",
                killer == null ? "" : killer.toUpperCase(Locale.ROOT));
        int rows = 0;
        if (!text.isEmpty()) {
            for (String part : h.wrap(Face.SMALL, SUB, text, avail * Z)) {
                float pw = p.width(Face.SMALL, SUB, part);
                float x = Math.round(CX * Z - pw / 2f);
                stepped(h, Face.SMALL, SUB, SUB, part, x, sy(k, y) - SUB_RAISE, Style.INK_1);
                y += ROW;
                rows++;
            }
        }
        // the rule under it: flat, a little lower under a second row
        p.rect(RULE_X, RULE_Y + Math.max(0, rows - 1) * RULE_ROW, RULE_W, RULE_H, Style.RULE);

        // the entries in the game's HUD font at 10x, no icons, at the mock-up's rows
        int[][] words = new int[ENTRIES.length][]; // each entry's ink, in sheet pixels: left, top, right, bottom
        BitmapFont pf = h.pickupFont();
        for (int i = 0; i < ENTRIES.length; i++) {
            final String page = ENTRIES[i][0];
            String label = ENTRIES[i][2];
            if (pf != null && pf.has(label)) {
                int[] box = pfBox(pf, label, PF_X, PF_Y[i]);
                pf.draw(p, label, PF_X, PF_Y[i], PF_ZOOM, 0, 1f);
                ui.hit(box[0] - 24, box[1] - 24, box[2] - box[0] + 48, box[3] - box[1] + 48, () -> open(ui, page));
                words[i] = new int[]{box[0] / Z, box[1] / Z, (box[2] + Z - 1) / Z, (box[3] + Z - 1) / Z};
                continue;
            }
            // a bundle without the font: the hand lettering
            Hand.Line w = word(k, ENTRIES[i][1]);
            int by = Math.round(ENTRY_Y[i] / (float) Z - (w.top + w.bottom) / 2f);
            Hand.draw(p, w, sx(k, ENTRY_X), sy(k, by), Z);
            ui.hit(sx(k, ENTRY_X - 12), sy(k, by - 26), (w.width + 36) * Z, 34 * Z, () -> open(ui, page));
            words[i] = new int[]{ENTRY_X, by + w.top, ENTRY_X + w.width, by + w.bottom};
        }
        int lineBottom = y;

        // the picture: bottom right, clear of the entries, inside the paper and above its torn bottom edge
        String frame = (h.now() / PICTURE_MS) % 2 == 0 ? "_a" : "_b";
        String pic = ui.picture == null ? "run" : ui.picture;
        int[] ps = p.size(Pictures.region(pic, "_a"));
        if (ps != null && !Pictures.drawing(pic)) {
            int py = PICTURE_BOTTOM - ps[1];
            int px = PICTURE_RIGHT - ps[0];
            p.sprite(Pictures.region(pic, frame), sx(k, px), sy(k, py), Z, 1f);
        } else if (ps != null) {
            // a drawing from the loading screens (bigger than the little pictures): the biggest whole zoom
            // that has room, at the bottom right; room is whatever the line and the entries left of it
            // leave above, so a tall narrow drawing goes up beside the entries and a wide one sits lower
            for (int z = DRAWING_ZOOM; z >= 1; z--) {
                int w = (int) Math.ceil(ps[0] * z / (double) Z), hh = (int) Math.ceil(ps[1] * z / (double) Z);
                int bottom = PICTURE_BOTTOM, px = 0, clear = 0;
                boolean fits = false;
                for (int round = 0; round < 4 && !fits; round++) {
                    px = PICTURE_RIGHT - w;
                    clear = lineBottom + 5;
                    for (int[] e : words) if (e != null && e[2] + 6 > px && e[0] - 6 < px + w) clear = Math.max(clear, e[3] + 5);
                    int want = Math.max(PICTURE_BOTTOM, clear + hh);
                    if (want > PICTURE_FLOOR) break;
                    fits = want == bottom;
                    bottom = want;
                }
                if (!fits) continue;
                int top = bottom - hh;
                // the box is the drawn part of both frames (the bundle cuts them to one), so what shows is what's placed
                p.sprite(Pictures.region(pic, frame), Math.round(sx(k, px) + (w * Z - ps[0] * z) / 2f),
                        Math.round(sy(k, top) + (hh * Z - ps[1] * z) / 2f), z, 1f);
                break;
            }
        }
        ui.wake((h.now() / PICTURE_MS + 1) * PICTURE_MS);
    }

    private static void open(Ui ui, String page) {
        ui.settings = page;
        ui.lastOpened = page;
        if ("help".equals(page)) ui.firstDone = true;
    }

    // ---- Settings, Help and About: on the same sheet ----

    /** A page's title in the big hand lettering, centred across the paper, its ink top at TITLE_Y[page]; its bottom (sheet pixels). */
    private static int title(Hud h, Hand.Kit k, String text, int page) {
        Hand.Line w = word(k, text);
        int tx = CX - w.width / 2, ty = TITLE_Y[page];
        Hand.draw(h.p(), w, sx(k, tx), sy(k, ty - w.top), Z);
        return ty + w.height();
    }

    /**
     * A line of pickup-font text's ink (the white fill, the glyph cells' padding left out: 3 font pixels on the left and
     * top, 5 on the right and bottom) at pen x, line top y: left, top, right, bottom, in points.
     */
    static int[] pfBox(BitmapFont f, String s, int x, int y) {
        int l = Integer.MAX_VALUE, t = Integer.MAX_VALUE, r = Integer.MIN_VALUE, b = Integer.MIN_VALUE, pen = 0;
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            BitmapFont.Glyph g = f.glyphs.get(c);
            if (g == null) continue;
            if (g.w > 0 && g.h > 0) {
                l = Math.min(l, x + (pen + g.xoff) * PF_ZOOM);
                r = Math.max(r, x + (pen + g.xoff + g.w) * PF_ZOOM);
                t = Math.min(t, y + g.yoff * PF_ZOOM);
                b = Math.max(b, y + (g.yoff + g.h) * PF_ZOOM);
            }
            pen += g.xadv;
        }
        return l == Integer.MAX_VALUE ? new int[]{x, y, x, y}
                : new int[]{l + 3 * PF_ZOOM, t + 3 * PF_ZOOM, r - 5 * PF_ZOOM, b - 5 * PF_ZOOM};
    }

    /** Back, in the HUD font at the bottom left (hand-lettered without the font): to the welcome page, or to Settings. */
    private static void back(Hud h, Hand.Kit k, String to) {
        Ui ui = h.ui();
        Runnable go = () -> {
            ui.settings = to;
            if ("none".equals(to)) ui.welcomeFresh = true;
        };
        BitmapFont pf = h.pickupFont();
        if (pf != null) {
            int[] box = pfBox(pf, "Back", PF_BACK_X, PF_BACK_Y);
            pf.draw(h.p(), "Back", PF_BACK_X, PF_BACK_Y, PF_ZOOM, 0, 1f);
            ui.hit(box[0] - 24, box[1] - 24, box[2] - box[0] + 48, box[3] - box[1] + 48, go);
            return;
        }
        Hand.Line w = word(k, "BACK");
        int by = Math.round(BACK_Y / (float) Z - (w.top + w.bottom) / 2f);
        Hand.draw(h.p(), w, sx(k, BACK_X), sy(k, by), Z);
        ui.hit(sx(k, BACK_X - 12), sy(k, by - 26), (w.width + 36) * Z, 34 * Z, go);
    }

    /** The text area on a page: {left, top, width} in points, its top a sheet pixel row. */
    private static float[] body(int top) {
        return new float[]{BODY_X, top * Z, BODY_W};
    }

    /**
     * Text in the game's font in a line box at x, top, stepping down a sheet pixel (Z points) every 1/SLOPE
     * pixels across, like the sheet's own pixels: no rotation, so no blur and no half-pixel edges.
     */
    static void stepped(Hud h, Face f, float size, float lineHeight, String s, float x, float top, int color) {
        Painter p = h.p();
        float w = p.width(f, size, s);
        int n = Math.round(w / Z * SLOPE) + 1;
        float pad = size;
        for (int i = 0; i < n; i++) {
            int from = Math.round(x + (i == 0 ? 0 : (i - 0.5f) / SLOPE * Z));
            int to = Math.round(x + (i == n - 1 ? w + size : (i + 0.5f) / SLOPE * Z));
            p.save();
            p.translate(0, i * Z);
            p.clip(from, top - pad, to - from, lineHeight + 2 * pad);
            h.text(f, size, lineHeight, s, x, top, color);
            p.restore();
        }
    }

    /** How far the sheet's slope has dropped by dx points across, in whole sheet pixels, in points. */
    static float drop(float dx) {
        return Z * Math.round(SLOPE * dx / Z);
    }

    static void tilted(Hud h, Face f, float size, float lineHeight, String s, float x, float top) {
        stepped(h, f, size, lineHeight, s, x, top, Style.INK_1);
    }

    static final String[] LANGS = {"auto", "en", "es", "de", "fr", "ru", "ja", "ko", "zh"};
    static final String[] LANG_NAMES = {"Automatic", "English", "Español", "Deutsch", "Français",
            "Русский", "日本語", "한국어", "简体中文"};

    static String langName(String code) {
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i].equals(code)) return LANG_NAMES[i];
        return LANG_NAMES[0];
    }

    static final String[] MODE_NAMES = {"Pale", "Dirt", "Dynamic"};

    /** The Backgrounds row's value as text between text arrows ("< Dynamic >"): the fallback when the art has no arrow. */
    static String modeValue(String mode) {
        String[] modes = Backdrops.MODES;
        for (int i = 0; i < modes.length; i++) if (modes[i].equals(mode)) return "< " + MODE_NAMES[i] + " >";
        return "< " + MODE_NAMES[modes.length - 1] + " >";
    }

    /** The Backgrounds row's value without arrows ("Dynamic"). */
    static String modeName(String mode) {
        String[] modes = Backdrops.MODES;
        for (int i = 0; i < modes.length; i++) if (modes[i].equals(mode)) return MODE_NAMES[i];
        return MODE_NAMES[modes.length - 1];
    }

    private static void settings(Hud h, Hand.Kit k) {
        Ui ui = h.ui();
        title(h, k, "SETTINGS", 0);
        float[] b = body(SETTINGS_TOP);
        Object[][] rows = {
                {"Hide the game’s HUD", ui.hideHud ? "On" : "Off", (Runnable) () -> ui.hideHud = !ui.hideHud},
                {"Backgrounds", modeName(Backdrops.mode(ui)), (Runnable) () -> ui.bgMode = next(Backdrops.MODES, Backdrops.mode(ui)), Boolean.TRUE},
                {"Banner language", langName(ui.language), (Runnable) () -> ui.settings = "language"}};
        rows(h, rows, b[0], b[1] + 8, b[2], 84, 50);
        back(h, k, "none");
    }

    /** Space between a list value's word and each of its arrows, in points. */
    static final int ARROW_GAP = 14;
    /** The arrows' zoom: 2x, 14 x 40 points once turned. */
    static final int ARROW_ZOOM = 2;

    /**
     * Settings' rows on the sheet: {label, value, tap[, arrows]}, the value words at the right (a list's value,
     * when arrows is TRUE, between the pause screen's arrow turned to left and right), each rowH tall from y,
     * the text ts big, on the sheet's slope.
     */
    private static void rows(Hud h, Object[][] rows, float x, float y, float width, float rowH, float ts) {
        Painter p = h.p();
        Ui ui = h.ui();
        for (Object[] r : rows) {
            float top = y + (rowH - ts) / 2f;
            stepped(h, Face.TITLE, ts, ts, (String) r[0], x, top, Style.INK_1);
            String v = (String) r[1];
            Face f = Face.TITLE;
            for (char c : v.toCharArray()) if (c > 0x2FF) f = Face.SYSTEM;
            int[] bounds = r.length > 3 ? p.regionBounds("arrow_up") : null;
            float right = x + width;
            if (bounds != null) {
                // The word sits ARROW_GAP clear of each arrow; the right arrow's far edge is the row's right edge.
                float aw = bounds[3] * ARROW_ZOOM, ah = bounds[2] * ARROW_ZOOM;
                float vx = right - aw - ARROW_GAP - p.width(f, ts, v);
                float lineMid = top + ts / 2f;
                stepped(h, f, ts, ts, v, vx, top + drop(vx - x), Style.INK_1);
                // both arrows level, at the left one's drop (the mock-up's: the right one no lower for the slope)
                float arrowY = lineMid + drop(vx - ARROW_GAP - aw - x);
                arrow(p, bounds, -90, vx - ARROW_GAP - aw / 2f, arrowY, ah);
                arrow(p, bounds, 90, right - aw / 2f, arrowY, ah);
            } else {
                if (r.length > 3) v = "< " + v + " >"; // no arrow in the art: the text arrows
                float vx = right - p.width(f, ts, v);
                stepped(h, f, ts, ts, v, vx, top + drop(vx - x), Style.INK_1);
            }
            ui.hit(x - 12, y, width + 24, rowH, (Runnable) r[2]);
            y += rowH;
        }
    }

    /** The pause screen's up arrow turned by degrees about its drawn part, which ends up centred on cx, cy (ah tall). */
    private static void arrow(Painter p, int[] b, float degrees, float cx, float cy, float ah) {
        cy = Math.round(cy - ah / 2f) + ah / 2f; // keep the turned pixels on the sheet's pixel grid
        float mx = (b[0] + b[2] / 2f) * ARROW_ZOOM, my = (b[1] + b[3] / 2f) * ARROW_ZOOM;
        p.save();
        p.rotate(degrees, cx, cy);
        p.sprite("arrow_up", cx - mx, cy - my, ARROW_ZOOM, 1f);
        p.restore();
    }

    /** The next of a list after the current one (the first for anything not in it). */
    private static String next(String[] list, String cur) {
        for (int i = 0; i < list.length; i++) if (list[i].equals(cur)) return list[(i + 1) % list.length];
        return list[0];
    }

    private static void language(Hud h, Hand.Kit k) {
        Painter p = h.p();
        Ui ui = h.ui();
        title(h, k, "LANGUAGE", 3);
        float[] b = body(LANGUAGE_TOP);
        float x = b[0], y = b[1], width = b[2];
        tilted(h, Face.SMALL, 32, 36, "For the banners the mod draws up top", x, y);
        y += 44 + 18;
        float colW = width / 2f, rowH = 76, ts = 52;
        for (int i = 0; i < LANGS.length; i++) {
            float cx = x + (i % 2) * colW, top = y + (i / 2) * rowH;
            float rowX = x, rowTop = top + (rowH - ts) / 2f;
            Face f = i >= 5 ? Face.SYSTEM : Face.TITLE;
            float down = drop(cx - rowX);
            stepped(h, f, ts, ts, LANG_NAMES[i], cx, rowTop + down, Style.INK_1);
            if (LANGS[i].equals(ui.language)) {
                float lw = p.width(f, ts, LANG_NAMES[i]);
                Hud.pencil(p, cx + 4, rowTop + down + ts * f.ascent + 6, lw - 8, SLOPE, Style.INK_1);
            }
            final String code = LANGS[i];
            ui.hit(cx - 12, top, colW, rowH, () -> { ui.language = code; ui.languageChanged = true; });
        }
        back(h, k, "main");
    }

    // the three things Schoolbag needs, as in the README
    static final String[] STEPS = {
            "Subscribe to the Schoolbag mod on the Steam Workshop. GameNative syncs it.",
            "In GameNative, add --luadebug to Isaac’s Exec Arguments.",
            "In Cocoon, make Schoolbag Isaac’s companion app, so it opens down here with the game."};

    private static void help(Hud h, Hand.Kit k) {
        title(h, k, "HELP", 1);
        float[] b = body(HELP_TOP);
        float x = b[0], y = b[1] + 4, width = b[2], ts = 44, lead = 50, indent = 44;
        for (int i = 0; i < STEPS.length; i++) {
            tilted(h, Face.TITLE, ts, lead, (i + 1) + ".", x, y);
            for (String part : h.wrap(Face.SMALL, ts, STEPS[i], width - indent)) {
                tilted(h, Face.SMALL, ts, lead, part, x + indent, y);
                y += lead;
            }
            y += 16;
        }
        back(h, k, "none");
    }

    /** What the About page says about speed. */
    static String[] speedLines(Ui ui) {
        String win = ui.viewW + " x " + ui.viewH + " at " + String.format(Locale.ROOT, "%.2f", ui.viewScale) + "x"
                + (ui.viewW == 1240 && ui.viewH == 1080 ? " (pixel for pixel)" : "");
        String draw = ui.framesLastMinute + " frames in the last minute, " + String.format(Locale.ROOT, "%.1f", ui.frameMs) + " ms each";
        String read = ui.transport.isEmpty() ? "Not reading the mod yet"
                : "Reading the mod over " + ui.transport + (ui.readMs >= 0 ? String.format(Locale.ROOT, ", %.1f ms a read", ui.readMs) : "");
        String mod = ui.modPerf.isEmpty() ? "Mod: measuring" : "Mod: " + ui.modPerf;
        if (ui.controller.isEmpty()) return new String[]{"Screen: " + win, "Drawing: " + draw, read, mod};
        return new String[]{"Screen: " + win, "Drawing: " + draw, read, mod, "Controller: " + ui.controller};
    }

    private static void about(Hud h, Hand.Kit k) {
        Ui ui = h.ui();
        title(h, k, "ABOUT", 2);
        float[] b = body(ABOUT_TOP);
        float x = b[0], y = b[1], width = b[2];
        tilted(h, Face.SMALL, 32, 36, "Schoolbag app " + ui.appVersion + " · mod "
                + (ui.modVersion.isEmpty() ? "?" : ui.modVersion) + " · GPL-3.0", x, y);
        y += 44 + 10;
        String[] lines = {"An unofficial, fan-made dual-screen companion. Game art and words © Edmund McMillen and Nicalis.",
                "Inspired by isaac-hud and the Eden Duo emulator’s companion for The Binding of Isaac.",
                "Made with AI, using Claude by Anthropic."};
        for (String l : lines) {
            for (String part : h.wrap(Face.SMALL, 32, l, width)) {
                tilted(h, Face.SMALL, 32, 36, part, x, y);
                y += 38;
            }
            y += 6;
        }
        // speed, for testing on the device: the window, drawing, reading, the mod,
        // the controller (kept up to date once a second while the page is open)
        ui.wake(h.now() + 1000);
        y += 4;
        for (String l : speedLines(ui)) {
            for (String part : h.wrap(Face.SMALL, 32, l, width)) {
                tilted(h, Face.SMALL, 32, 36, part, x, y);
                y += 32;
            }
        }
        back(h, k, "none");
    }
}
