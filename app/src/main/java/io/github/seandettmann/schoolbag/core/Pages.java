package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The pages outside a run, as a natural extension of the game's title screen
 * up top (Sean, Nov 27-28 2026): the game's pale menu wall with doodles from
 * its spare sketch sheets and its dark-cornered vignette, and on it the
 * Bestiary's left sheet exactly as the game draws it. On the sheet, the
 * welcome page: SCHOOLBAG as the game's artist lettered it, a line from Isaac
 * for what's going on (Lines), Settings, Help and About in the game's hand
 * lettering (Hand), and one of the loading screen's little pictures, always
 * moving. Settings, Help and About open on the same sheet.
 *
 * Positions are in the sheet's own pixels (from its top-left in the bundle's
 * wel_bg) and drawn at 4x, like the rest of the game's art. Lines follow the
 * sheet's top edge, which drops about a pixel every 30 to the right, and keep
 * the game's own margins on its menu sheet: 30 from the left edge, 20 from the
 * right, the title 12 below the top edge.
 */
final class Pages {
    private Pages() {}

    static final int Z = 4;
    // Isaac's line is drawn at 3x, a size down from the rest (Sean, Nov 28 2026), so
    // more of the lines fit on one line: 58 of the 101, against 23 at 4x
    static final int LINE_Z = 3;
    static final float SLOPE = 0.03f;
    static final float TILT = (float) Math.toDegrees(Math.atan(SLOPE));
    static final int LEFT = 30, RIGHT = 20, TOP = 12;
    // the entries: their first baseline no higher than this, one every 36 pixels
    // (closer if the last would come below LAST_ENTRY); the back entry's baseline
    // on the other pages; the lowest the picture's bottom goes
    static final int ENTRIES_FROM = 100, ENTRY_STEP = 36, LAST_ENTRY = 186, BACK_AT = 196, PICTURE_FLOOR = 200;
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
    /**
     * MOCK (Sean to pick): what separates the title and Isaac's line from the entries.
     * 0 today's layout; 1 a short pencil line under the line, a little more room; 2 a row of
     * little pencil doodles (DOODLE 0 tears, 1 a heart between dashes); 3 more room and a faint
     * fold crease across the paper (CREASE 8, the default: the crease under the subtitle's width, no nicks). Render's divider=0..3 and doodle=0|1 set them (Hud.divider).
     */
    static int DIVIDER = 3, DOODLE = 0, CREASE = 8;
    /** MOCK: the wobbly line boils: 0 still, 1 swaps its two phases every 2 picture frames (334 ms), 2 every 3 (501 ms). */
    static int CREASE_ANIM = 0;
    /** The hand lettering's dice (Render's seed=N fixes them so two renders of a page match). */
    static Random RNG = new Random();
    /** MOCK: under a line in two, the pencil line is as wide as the last row (not the widest). */
    static boolean UNDER_LAST = false;
    private static int phase; // which of the two wobbles the frame draws
    /** The extra room under Isaac's line, in sheet pixels, for each DIVIDER. */
    private static final int[] DIVIDER_GAP = {0, 10, 12, 12};
    static final String[][] ENTRIES = {{"main", "SETTINGS"}, {"help", "HELP"}, {"about", "ABOUT"}};
    static final int WALL = 0xFFCCBEBB;
    // the ink of the game's main menu words (gamemenu.png, statsmenu.png: 55, 43, 45), which the pictures and
    // most hand letters are cut from; the unlock papers' ink (Hud.INK, 54, 47, 45) is a hair different
    static final int MENU_INK = 0xFF372B2D;

    // ---- shared ----

    /** A sheet x in points on the screen. */
    static float sx(Hand.Kit k, float x) { return (k.sheetX - k.margin + x) * Z; }
    static float sy(Hand.Kit k, float y) { return (k.sheetY - k.margin + y) * Z; }

    // the entries' and pages' titles, lettered once and the same every time
    private static final String[] WORDS = {"SETTINGS", "HELP", "ABOUT", "BACK", "LANGUAGE"};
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
        Ui ui = h.ui();
        Hand.Kit k = Hand.kit(p);
        if (k == null) { plain(h); return; }
        // the wall reaches 3 game pixels (12 points) past every edge: more than
        // the pixel shift's 8, so the floor never shows (Sean, Nov 27 2026)
        p.sprite("wel_bg", -k.margin * Z, -k.margin * Z, Z, 1f);
        switch (ui.settings) {
            case "main": settings(h, k); break;
            case "language": language(h, k); break;
            case "help": help(h, k); break;
            case "about": about(h, k); break;
            default: home(h, k);
        }
    }

    /** Without the welcome art in the bundle: the wall's colour and Isaac's line. */
    private static void plain(Hud h) {
        Painter p = h.p();
        p.rect(-12, -12, Hud.W + 24, Hud.H + 24, WALL);
        h.centered(Face.TITLE, 96, 96, "Schoolbag", 0, 380, Hud.W, MENU_INK);
        Lines.Line l = deal(h);
        if (l != null) h.centered(Face.SMALL, 48, 56, l.text, 0, 500, Hud.W, MENU_INK);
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
            ui.welcomeRows = null;
            // a line tied to a picture shows that picture; any other line, the deck's next
            if (l != null && l.picture != null) ui.picture = ui.pictureDecks().deal(Pictures.WELCOME, Pictures.pool(h.p(), Pictures.WELCOME), l.picture);
            else if (fresh || ui.picture == null) ui.picture = ui.pictureDecks().deal(Pictures.WELCOME, Pictures.pool(h.p(), Pictures.WELCOME), null);
            if (state.equals(Lines.DEATH) || state.equals(Lines.WIN) || state.equals(Lines.SAVED)) ui.runEndShown = true;
            ui.welcomeFresh = false;
        }
        return ui.welcomeLine;
    }

    /**
     * The title's place: centred between the margins, 12 below the top edge's
     * lowest point under it. {x, y, w, h} in sheet pixels.
     */
    static int[] titleBox(Painter p, Hand.Kit k) {
        int[] ts = p.size("wel_title");
        int tw = ts == null ? 0 : ts[0], th = ts == null ? 0 : ts[1];
        int tl = k.leftAt(14, 40) + LEFT, tr = k.rightAt(14, 40) - RIGHT;
        int tx = (tl + tr - tw) / 2;
        return new int[]{tx, k.topAt(tx, tx + tw) + TOP, tw, th};
    }

    /** Where Isaac's line starts (sheet pixels down) and how wide it can be. */
    static int[] lineBox(Painter p, Hand.Kit k) {
        int[] t = titleBox(p, k);
        int y = t[1] + t[3] + 6;
        return new int[]{y, k.rightAt(y, y + 14) - RIGHT - (k.leftAt(y, y + 14) + LEFT)};
    }

    private static void home(Hud h, Hand.Kit k) {
        Painter p = h.p();
        Ui ui = h.ui();
        Lines.Line line = deal(h);

        int[] t = titleBox(p, k);
        p.sprite("wel_title", sx(k, t[0]), sy(k, t[1]), Z, 1f);

        // Isaac's line under it, at 3x, centred the same way: closer letters, then two lines, to stay inside the margins
        int[] lb = lineBox(p, k);
        int y = lb[0], avail = lb[1];
        String killer = ui.killer != null ? ui.killer : GameData.killer(p, ui.killedBy);
        String text = line == null ? "" : line.text.replace("{KILLER}",
                killer == null ? "" : killer.toUpperCase(Locale.ROOT));
        if (ui.welcomeRows == null) {
            List<Hand.Line> rows = Hand.fit(k, RNG, text, Hand.SMALL, SLOPE, avail * Z / LINE_Z);
            ui.welcomeRows = rows == null ? new ArrayList<>() : rows;
        }
        if (ui.welcomeRows.isEmpty() && !text.isEmpty()) {
            // a character the hand lettering doesn't have (a killer's name with a Q, say): the game's font
            for (String part : h.wrap(Face.SMALL, 36, text, avail * Z)) {
                float pw = p.width(Face.SMALL, 36, part);
                float x = sx(k, k.leftAt(y, y + 10) + LEFT) + (avail * Z - pw) / 2f;
                tilted(h, Face.SMALL, 36, 40, part, x, sy(k, y));
                y += 10;
            }
        }
        float textW = 0, textC = 0; // the line's widest row (or the last, UNDER_LAST), sheet pixels, and its centre
        for (Hand.Line r : ui.welcomeRows) {
            int rh = (int) Math.ceil(r.height() * (float) LINE_Z / Z); // in the sheet's pixels
            int sl = k.leftAt(y, y + rh) + LEFT, sr = k.rightAt(y, y + rh) - RIGHT;
            Hand.draw(p, r, sx(k, sl) + ((sr - sl) * Z - r.width * LINE_Z) / 2f, sy(k, y) - r.top * LINE_Z, LINE_Z);
            if (UNDER_LAST || r.width * LINE_Z / (float) Z > textW) { textW = r.width * LINE_Z / (float) Z; textC = (sl + sr) / 2f; }
            y += rh + 3;
        }

        // the entries, from the left margin (which follows the sheet's edge), spread down the sheet like
        // the game's menu; a little closer together under a line in two
        int gap = DIVIDER_GAP[DIVIDER];
        int first = Math.max(y + 22, ENTRIES_FROM) + gap, aboveBottom = first, lineBottom = y;
        int[][] words = new int[ENTRIES.length][]; // each entry's ink, in sheet pixels: left, top, right, bottom
        int step = Math.min(ENTRY_STEP, (LAST_ENTRY - first) / (ENTRIES.length - 1));
        for (int i = 0; i < ENTRIES.length; i++) {
            int by = first + i * step;
            int ex = k.leftAt(by - 20, by) + LEFT;
            Hand.Line w = word(k, ENTRIES[i][1]);
            Hand.draw(p, w, sx(k, ex), sy(k, by), Z);
            final String page = ENTRIES[i][0];
            if (page.equals(ui.lastOpened)) underline(p, k, ex, by, w.width);
            ui.hit(sx(k, ex - 12), sy(k, by - 26), (w.width + 36) * Z, 34 * Z, () -> open(ui, page));
            if (i == ENTRIES.length - 2) aboveBottom = by + w.bottom;
            words[i] = new int[]{ex, by + w.top, ex + w.width, by + w.bottom};
        }

        phase = 0;
        if (DIVIDER == 3 && wobbly() && CREASE_ANIM > 0) {
            // in step with the picture's frames, so the page wakes no more often than it does already
            long per = PICTURE_MS * (CREASE_ANIM == 1 ? 2 : 3);
            phase = (int) ((h.now() / per) % 2);
            ui.wake((h.now() / per + 1) * per);
        }
        if (DIVIDER > 0) {
            // between Isaac's line (its ink ends 3 above lineBottom) and the first entry's ink
            int lineInk = lineBottom - 3, entryInk = first + word(k, ENTRIES[0][1]).top;
            divider(p, k, t, (lineInk + entryInk) / 2, textW > 0 ? textW : t[2] / 2f, textW > 0 ? textC : t[0] + t[2] / 2f);
        }

        // the picture: right of the last entry, clear of the one above it, inside the margins
        // and above the sheet's torn bottom edge
        String frame = (h.now() / PICTURE_MS) % 2 == 0 ? "_a" : "_b";
        String pic = ui.picture == null ? "run" : ui.picture;
        int[] ps = p.size(Pictures.region(pic, "_a"));
        if (ps != null && !Pictures.drawing(pic)) {
            int py = Math.min(Math.max(aboveBottom + 5, BACK_AT - ps[1]), PICTURE_FLOOR - ps[1]);
            int px = k.rightAt(py, py + ps[1]) - RIGHT - ps[0] - 2;
            p.sprite(Pictures.region(pic, frame), sx(k, px), sy(k, py), Z, 1f);
        } else if (ps != null) {
            // a drawing from the loading screens (bigger than the little pictures): the biggest whole zoom
            // that has room, at the bottom right; room is whatever the line and the entries left of it
            // leave above, so a tall narrow drawing goes up beside the entries and a wide one sits lower
            for (int z = DRAWING_ZOOM; z >= 1; z--) {
                int w = (int) Math.ceil(ps[0] * z / (double) Z), hh = (int) Math.ceil(ps[1] * z / (double) Z);
                int bottom = BACK_AT, px = 0, clear = 0;
                boolean fits = false;
                for (int round = 0; round < 4 && !fits; round++) {
                    px = k.rightAt(bottom - hh, bottom) - RIGHT - w - 2;
                    clear = lineBottom + 5;
                    for (int[] e : words) if (e != null && e[2] + 6 > px && e[0] - 6 < px + w) clear = Math.max(clear, e[3] + 5);
                    int want = Math.max(BACK_AT, clear + hh);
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


    /** MOCK: the divider at sheet row my, centred under the title (t is its box). */
    private static void divider(Painter p, Hand.Kit k, int[] t, int my, float textW, float textC) {
        int cx = t[0] + t[2] / 2;
        if (DIVIDER == 1) {
            int w = t[2] / 2;
            Hud.pencil(p, sx(k, cx - w / 2), sy(k, my - 1), w * Z, SLOPE, MENU_INK);
        } else if (DIVIDER == 2) {
            int ink = MENU_INK;
            if (DOODLE == 0) {
                // three small tears, the middle one a little lower
                String[] tear = {"...#...", "..#.#..", "..#.#..", ".#...#.", ".#...#.", "#.....#", "#.....#", "#.....#", ".#...#.", "..###.."};
                int[] dy = {0, 1, -1};
                for (int i = 0; i < 3; i++) pix(p, k, tear, cx - 3 + (i - 1) * 12, my - 5 + dy[i], ink);
            } else {
                String[] heart = {".###.###.", "#...#...#", "#.......#", "#.......#", ".#.....#.", "..#...#..", "...#.#...", "....#...."};
                pix(p, k, heart, cx - 4, my - 4, ink);
                String[] dash = {"######"};
                pix(p, k, dash, cx - 4 - 5 - 6, my, ink);
                pix(p, k, dash, cx + 5 + 5, my, ink);
            }
        } else if (DIVIDER == 3) {
            if (CREASE == 0) { oldFold(p, k, my); return; }
            if (CREASE >= 5 && CREASE <= 7) { pencilFold(p, k, my, textW, textC); return; }
            // a fold: a faint dark line with a light one under it, inset from the paper's edges, a nick at each end.
            // CREASE 1 (3a) the middle 64%; 2 (3b) the middle 44%; 3 (3c) like 3a with a hand-folded wobble and
            // deeper nicks; 4 (3d) like 3b, broken in the middle where the paper catches the light
            int l0 = k.leftAt(my - 2, my + 3), r0 = k.rightAt(my - 2, my + 3);
            float inset = CREASE == 2 || CREASE == 4 ? 0.28f : 0.18f;
            int l = l0 + Math.round((r0 - l0) * inset), r = r0 - Math.round((r0 - l0) * inset);
            // CREASE 8: the text's width (8% more each side, as W3), 4 inside the paper's edges, the 3c pair, no nicks
            if (CREASE == 8) {
                l = Math.max(l0 + 4, Math.round(textC - textW * 1.16f / 2));
                r = Math.min(r0 - 4, Math.round(textC + textW * 1.16f / 2));
            }
            int dark = (MENU_INK & 0xFFFFFF) | 0x59000000, light = 0x8CFFFFFF;
            int mid = (l + r) / 2;
            for (int x = l; x < r; x++) {
                if (CREASE == 4 && Math.abs(x - mid) < 4) continue;
                p.rect(sx(k, x), sy(k, my + creaseDy(x - l)), Z, Z, dark);
                p.rect(sx(k, x), sy(k, my + creaseDy(x - l) + 1), Z, Z, light);
            }
            if (CREASE == 8) return;
            // the nicks: a wedge at each end of the line, tallest at the end, tapering in along it
            int deep = CREASE == 3 ? 4 : 3, nick = (MENU_INK & 0xFFFFFF) | 0x80000000;
            for (int i = 0; i < deep; i++) {
                int h = deep - i;
                for (int j = 0; j < h; j++) {
                    p.rect(sx(k, l + i), sy(k, my + creaseDy(i) - h / 2 + j), Z, Z, nick);
                    p.rect(sx(k, r - 1 - i), sy(k, my + creaseDy(r - 1 - i - l) - h / 2 + j), Z, Z, nick);
                }
            }
        }
    }

    /** The crease's rise at dx across: the sheet's slope, and for the wobbly ones a step up or down every 25 pixels (half a period on at the other phase). */
    private static int creaseDy(int dx) {
        int[] wob = {0, -1, 0, 1};
        return Math.round(SLOPE * dx) + (wobbly() ? wob[((dx + 12 * phase) / 25) % 4] : 0);
    }

    private static boolean wobbly() { return CREASE == 3 || CREASE >= 5; }

    /**
     * CREASE 5 to 7 (W1 to W3): the wobbly line in the app's pencil stroke (Hud.pencil's pieces, its ink),
     * the wordmark's width (W1, W2: the text's width; W3: a little more), with the deep nicks at its ends (W2 only).
     */
    private static void pencilFold(Painter p, Hand.Kit k, int my, float textW, float textC) {
        int l0 = k.leftAt(my - 2, my + 3), r0 = k.rightAt(my - 2, my + 3);
        // the text's own width (W3: 8% more each side), inside the paper's edges
        float span = CREASE == 7 ? textW * 1.16f : textW;
        int l = Math.max(l0 + 4, Math.round(textC - span / 2)), r = Math.min(r0 - 4, Math.round(textC + span / 2));
        float w = (r - l) * Z;
        float[] len = {1.1f, 0.85f, 1.05f, 0.9f, 1.15f, 0.95f}, dy = {1, 0, 2, 1, 0, 2};
        int n = Math.max(3, Math.round(w / 48));
        float sum = 0;
        for (int i = 0; i < n; i++) sum += len[i % len.length];
        float x = sx(k, l);
        for (int i = 0; i < n; i++) {
            float sw = w * len[i % len.length] / sum;
            int d = (int) ((x - sx(k, l)) / Z);
            p.rect(x, sy(k, my - 1) + dy[(i + phase) % dy.length] + creaseDy(d) * Z - Math.round(SLOPE * d) * Z + SLOPE * (x - sx(k, l)), sw, 4, MENU_INK);
            x += sw;
        }
        if (CREASE == 6) {
            int nick = (MENU_INK & 0xFFFFFF) | 0xC0000000;
            for (int i = 0; i < 4; i++) {
                int h = 4 - i;
                for (int j = 0; j < h; j++) {
                    p.rect(sx(k, l + i), sy(k, my - 1 + creaseDy(i) - h / 2 + j) + 1, Z, Z, nick);
                    p.rect(sx(k, r - 1 - i), sy(k, my - 1 + creaseDy(r - 1 - i - l) - h / 2 + j) + 1, Z, Z, nick);
                }
            }
        }
    }

    /** The first fold mock (CREASE 0), kept for comparison: nearly edge to edge. */
    private static void oldFold(Painter p, Hand.Kit k, int my) {
        int l0 = k.leftAt(my - 2, my + 3), r0 = k.rightAt(my - 2, my + 3);
        int l = l0 + 8, r = r0 - 8, dark = (MENU_INK & 0xFFFFFF) | 0x45000000, light = 0x70FFFFFF;
        for (int x = l; x < r; x++) {
            int dy = Math.round(SLOPE * (x - l));
            p.rect(sx(k, x), sy(k, my + dy), Z, Z, dark);
            p.rect(sx(k, x), sy(k, my + dy + 1), Z, Z, light);
        }
        int ey = Math.round(SLOPE * (r0 - l));
        for (int i = 0; i < 3; i++) {
            int h = 3 - i;
            for (int j = 0; j < h; j++) {
                p.rect(sx(k, l0 + i), sy(k, my - h / 2 + j), Z, Z, dark);
                p.rect(sx(k, r0 - 1 - i), sy(k, my + ey - h / 2 + j), Z, Z, dark);
            }
        }
    }

    /** Rows of '#' as pixels of the sheet's size, the top left at sheet x, y. */
    private static void pix(Painter p, Hand.Kit k, String[] rows, int x, int y, int argb) {
        for (int j = 0; j < rows.length; j++)
            for (int i = 0; i < rows[j].length(); i++)
                if (rows[j].charAt(i) == '#') p.rect(sx(k, x + i), sy(k, y + j + Math.round(SLOPE * i)), Z, Z, argb);
    }

    private static void open(Ui ui, String page) {
        ui.settings = page;
        ui.lastOpened = page;
        if ("help".equals(page)) ui.firstDone = true;
    }

    /** The app's pencil line under an entry (baseline by, width w), a little inside its ends, sloping with it. */
    private static void underline(Painter p, Hand.Kit k, int x, int by, int w) {
        Hud.pencil(p, sx(k, x) + 4, sy(k, by + 3), w * Z - 8, SLOPE, MENU_INK);
    }

    // ---- Settings, Help and About: on the same sheet ----

    /** A page's title in the big hand lettering, where SCHOOLBAG goes; its bottom (sheet pixels). */
    private static int title(Hud h, Hand.Kit k, String text) {
        Hand.Line w = word(k, text);
        int tl = k.leftAt(14, 40) + LEFT, tr = k.rightAt(14, 40) - RIGHT;
        int tx = (tl + tr - w.width) / 2;
        int ty = k.topAt(tx, tx + w.width) + TOP;
        Hand.draw(h.p(), w, sx(k, tx), sy(k, ty - w.top), Z);
        return ty + w.height();
    }

    /** BACK, in the entries' place at the bottom left: to the welcome page, or to Settings. */
    private static void back(Hud h, Hand.Kit k, String to) {
        Ui ui = h.ui();
        int ex = k.leftAt(BACK_AT - 20, BACK_AT) + LEFT;
        Hand.Line w = word(k, "BACK");
        Hand.draw(h.p(), w, sx(k, ex), sy(k, BACK_AT), Z);
        ui.hit(sx(k, ex - 12), sy(k, BACK_AT - 26), (w.width + 36) * Z, 34 * Z, () -> {
            ui.settings = to;
            if ("none".equals(to)) ui.welcomeFresh = true;
        });
    }

    /** The text area under a page's title: {left, top, width} in points. */
    private static float[] body(Hand.Kit k, int titleBottom) {
        int top = titleBottom + 8;
        int left = k.leftAt(top, BACK_AT) + LEFT, right = k.rightAt(top, BACK_AT) - RIGHT;
        return new float[]{sx(k, left), sy(k, top), (right - left) * Z};
    }

    /** Text in the game's font in a line box at x, top, turned with the sheet's slope about its start. */
    static void tilted(Hud h, Face f, float size, float lineHeight, String s, float x, float top) {
        Painter p = h.p();
        p.save();
        p.rotate(TILT, x, top);
        h.text(f, size, lineHeight, s, x, top, MENU_INK);
        p.restore();
    }

    static final String[] LANGS = {"auto", "en", "es", "de", "fr", "ru", "ja", "ko", "zh"};
    static final String[] LANG_NAMES = {"Automatic", "English", "Español", "Deutsch", "Français",
            "Русский", "日本語", "한국어", "简体中文"};

    static String langName(String code) {
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i].equals(code)) return LANG_NAMES[i];
        return LANG_NAMES[0];
    }

    private static void settings(Hud h, Hand.Kit k) {
        Painter p = h.p();
        Ui ui = h.ui();
        float[] b = body(k, title(h, k, "SETTINGS"));
        float x = b[0], y = b[1] + 8, width = b[2], rowH = 84, ts = 50;
        Object[][] rows = {
                {"Hide the game’s HUD", ui.hideHud, (Runnable) () -> ui.hideHud = !ui.hideHud},
                {"Room backgrounds", ui.roomBackdrops, (Runnable) () -> ui.roomBackdrops = !ui.roomBackdrops},
                {"Banner language", langName(ui.language), (Runnable) () -> ui.settings = "language"}};
        for (Object[] r : rows) {
            float top = y + (rowH - ts) / 2f;
            p.save();
            p.rotate(TILT, x, top);
            h.text(Face.TITLE, ts, ts, (String) r[0], x, top, MENU_INK);
            if (r[1] instanceof Boolean) p.sprite((Boolean) r[1] ? "check_on" : "check_off", x + width - 57, y + (rowH - 51) / 2f, 3, 1f);
            else {
                String v = (String) r[1];
                Face f = Face.TITLE;
                for (char c : v.toCharArray()) if (c > 0x2FF) f = Face.SYSTEM;
                h.text(f, ts, ts, v, x + width - p.width(f, ts, v), top, MENU_INK);
            }
            p.restore();
            ui.hit(x - 12, y, width + 24, rowH, (Runnable) r[2]);
            y += rowH;
        }
        back(h, k, "none");
    }

    private static void language(Hud h, Hand.Kit k) {
        Painter p = h.p();
        Ui ui = h.ui();
        float[] b = body(k, title(h, k, "LANGUAGE"));
        float x = b[0], y = b[1], width = b[2];
        tilted(h, Face.SMALL, 40, 44, "For the banners the mod draws up top", x, y);
        y += 44 + 18;
        float colW = width / 2f, rowH = 76, ts = 52;
        for (int i = 0; i < LANGS.length; i++) {
            float cx = x + (i % 2) * colW, top = y + (i / 2) * rowH;
            float rowX = x, rowTop = top + (rowH - ts) / 2f;
            Face f = i >= 5 ? Face.SYSTEM : Face.TITLE;
            p.save();
            p.rotate(TILT, rowX, rowTop);
            h.text(f, ts, ts, LANG_NAMES[i], cx, rowTop, MENU_INK);
            if (LANGS[i].equals(ui.language)) {
                float lw = p.width(f, ts, LANG_NAMES[i]);
                Hud.pencil(p, cx + 4, rowTop + ts * f.ascent + 6, lw - 8, 0, MENU_INK);
            }
            p.restore();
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
        float[] b = body(k, title(h, k, "HELP"));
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
        float[] b = body(k, title(h, k, "ABOUT"));
        float x = b[0], y = b[1], width = b[2];
        tilted(h, Face.SMALL, 40, 44, "Schoolbag app " + ui.appVersion + " · mod "
                + (ui.modVersion.isEmpty() ? "?" : ui.modVersion) + " · GPL-3.0", x, y);
        y += 44 + 10;
        String[] lines = {"An unofficial, fan-made dual-screen companion. Game art and words © Edmund McMillen and Nicalis.",
                "Inspired by isaac-hud and the Eden Duo emulator’s companion for The Binding of Isaac.",
                "Made with AI, using Claude by Anthropic."};
        for (String l : lines) {
            for (String part : h.wrap(Face.SMALL, 35, l, width)) {
                tilted(h, Face.SMALL, 35, 38, part, x, y);
                y += 38;
            }
            y += 6;
        }
        // speed, for testing on the device: the window, drawing, reading, the mod,
        // the controller (kept up to date once a second while the page is open)
        ui.wake(h.now() + 1000);
        y += 4;
        for (String l : speedLines(ui)) {
            for (String part : h.wrap(Face.SMALL, 30, l, width)) {
                tilted(h, Face.SMALL, 30, 32, part, x, y);
                y += 32;
            }
        }
        back(h, k, "none");
    }
}
