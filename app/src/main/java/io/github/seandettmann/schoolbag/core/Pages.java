package io.github.seandettmann.schoolbag.core;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The pages outside a run, on the 3DS paper (T73, Dec 12 2026): the game's pale menu wall with its doodles up
 * behind, and on it the same parchment the tabs use (Hud.sheet). On the paper, the waiting page (W1, Dec 18 2026): one
 * big drawing from the loading screens, always moving, and nothing else; Settings, Help and About are the Gamekid,
 * Magic 8 Ball and Polaroid icons in the tab column, with the draw and erase icons under them. Settings,
 * About open on the same paper (no Back: the lit icon steps up a level, or back to the waiting page). Settings (T172)
 * is in SettingsPages, Help and its pages (Set up, Controls, Problems; T169) in HelpPages and About and Credits (T170)
 * in AboutPages, all drawn with Menu. The Performance page lights Help's slot. What Isaac's line, the entries and
 * the hand-lettered titles were is kept below, unused.
 *
 * Positions are in sheet pixels, a quarter of a screen point, from the screen's top-left (the 3DS mock-ups'
 * 1240 x 1080 points), and drawn at 4x like the rest of the game's art. Lines drop a pixel every 33 across,
 * the slope the hand lettering has always had.
 */
final class Pages {
    private Pages() {}

    static final int Z = 4;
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
    static final int ENTRY_X = 80;
    // the entries and Back in the pickup font (T73b), at 10x: the pen's left (points) and each line's top (points); the
    // white fill's left lands on x 320 (160 in from the parchment's edge) for the entries, x 300 for Back
    static final int PF_ZOOM = 10;
    static final int PF_X = 320;
    static final int[] PF_Y = {480, 640, 800};
    // the picture's right edge and bottom (sheet pixels) and the lowest its bottom goes
    // Isaac's line's first row (sheet pixels)
    static final int LINE_TOP = 91;
    static final int PICTURE_RIGHT = 230, PICTURE_BOTTOM = 233, PICTURE_FLOOR = 237;
    // the text pages' left edge and width (points) and the pages' title tops (sheet pixels: the paper's top edge slopes)
    // each page's text top (sheet pixels)
    static final int SETTINGS_TOP = 89, HELP_TOP = 84, ABOUT_TOP = 88;
    static final int BODY_X = 304, BODY_W = 656;
    static final int[] TITLE_Y = {49, 47, 48}; // Settings, Help, About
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
    // W1: the waiting page's drawing: 4 screen px per source pixel (the line stays about 10 px), centred across the
    // parchment and 10 above its middle (the parchment's opaque part is x 160 to 1080, y 107 to 1055)
    static final int BIG_ZOOM = 4, DRAWING_UP = 10;
    static final float PAGE_CX = (Hud.SHEET_LEFT + Hud.SHEET_RIGHT) / 2f, PAGE_CY = (float) Math.floor((Hud.SHEET_TOP + Hud.SHEET_BOTTOM - 1) / 2f);   // the middle of its opaque rows, as the mock-up's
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
    static final String[] WORDS = {"SETTINGS", "HELP", "ABOUT"};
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
        if (k != null) {
            wall(h, k, 1f);
            Hud.sheet(p);
        }
        float onPage = h.pickerStep(false);   // T209: the icons stay as they are
        if (onPage < 1f) p.group(onPage);
        if (k == null) plain(h, true); else contents(h, k);
        if (onPage < 1f) p.endGroup();
        if (k != null) icons(h);   // after the page, so its own taps come first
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
        if (k != null) icons(h);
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
            case "main": SettingsPages.between(h); break;
            case "stats": StatsPage.draw(h); break;
            case "help": HelpPages.help(h); break;
            case "setup": HelpPages.setup(h); break;
            case "controls": HelpPages.controls(h); break;
            case "problems": HelpPages.problems(h); break;
            case "about": AboutPages.about(h); break;
            case "credits": AboutPages.credits(h); break;
            case "perf": PerfPages.perf(h); break;
            case "details": PerfPages.details(h); break;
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
            // a new drawing each time the page appears (the lines are not drawn any more, so none is tied to a picture)
            if (fresh || ui.picture == null) ui.picture = ui.pictureDecks().deal(Pictures.WELCOME, Pictures.pool(h.p(), Pictures.WELCOME), null);
            if (state.equals(Lines.DEATH) || state.equals(Lines.WIN) || state.equals(Lines.SAVED)) ui.runEndShown = true;
            ui.welcomeFresh = false;
        }
        return ui.welcomeLine;
    }

    /** Where Isaac's line starts (sheet pixels down) and how wide it can be (sheet pixels). */
    static int[] lineBox(Painter p, Hand.Kit k) {
        return new int[]{LINE_TOP, LINE_W};
    }

    private static void home(Hud h, Hand.Kit k) {
        Painter p = h.p();
        Ui ui = h.ui();
        deal(h); // keeps what is going on and the drawing dealt (W1: no logo, line, rule or entries on the paper)
        if (ui.ink.drawOut) { ui.ink.paint(p, Ink.OUT); return; }   // W2: Draw tapped: the parchment's contents are cleared, the player's strokes on it
        // one big drawing, centred across the parchment and DRAWING_UP above its middle, its two frames swapping steadily
        String frame = (h.now() / PICTURE_MS) % 2 == 0 ? "_a" : "_b";
        String pic = ui.picture == null ? "" : ui.picture;
        String region = Pictures.big(p, pic, frame);
        float z = BIG_ZOOM;
        if (region == null && Pictures.drawing(pic)) { region = Pictures.region(pic, frame); z = BIG_ZOOM * 2; } // an old bundle: the 2-pixel cut
        int[] ps = region == null ? null : p.size(region);
        if (ps != null) {
            int x = Math.round(PAGE_CX - ps[0] * z / 2f), y = Math.round(PAGE_CY - DRAWING_UP - ps[1] * z / 2f);
            // T120: parchment tan under the drawing's silhouette (both frames, closed, grown 3 source px), so the paper's
            // baked-in doodles never show through or beside it; the patch is in the same box, a few source px bigger all round
            int[] pp = Pictures.big(p, pic, frame) == null ? null : p.size(Pictures.patch(pic));
            if (pp != null) p.sprite(Pictures.patch(pic), x - Math.round((pp[0] - ps[0]) * z / 2f), y - Math.round((pp[1] - ps[1]) * z / 2f), z, 1f);
            p.sprite(region, x, y, z, 1f);
        }
        ui.wake((h.now() / PICTURE_MS + 1) * PICTURE_MS);
    }

    // ---- W1: the three icons (Settings, Help, About) in the tab stack's column, and the draw and erase icons under them ----

    /** The items whose sprites are the icons, top to bottom, and the page each opens. */
    static final int[] ICON_ITEMS = {-1, 194, 327};          // The Gamekid (T114: the gamekid region, not an item), Magic 8 Ball, The Polaroid
    static final String[] ICON_PAGES = {"main", "help", "about"};

    /** Which icon a page lights, or -1 for the waiting page. */
    static int iconOf(String page) {
        if ("setup".equals(page) || "controls".equals(page) || "problems".equals(page) || "perf".equals(page) || "details".equals(page)) page = "help";
        if ("credits".equals(page)) page = "about";
        if ("stats".equals(page)) page = "main";
        for (int i = 0; i < ICON_PAGES.length; i++) if (ICON_PAGES[i].equals(page)) return i;
        return -1;
    }

    private static float lit(int icon, int open) { return open < 0 || open == icon ? 1f : Hud.TAB_DIM; }

    /**
     * The icons, as the in-run tabs: 5x, 140 apart in the tab column. All lit on the waiting page; an open page lights
     * its icon and dims the other two, and the tap on the lit one goes back to the waiting page. The Pop and the buzz
     * are the tabs' (Pop, Ui.tap).
     */
    static void icons(Hud h) {
        Painter p = h.p();
        Ui ui = h.ui();
        long now = h.now();
        int open = iconOf(ui.settings);
        if (open != ui.iconOpen) { ui.iconPrev = ui.iconOpen; ui.iconOpen = open; ui.iconAt = now; }
        long since = now - ui.iconAt;
        if (since >= 0 && since < Pop.MS) ui.wake(now + 16);
        for (int i = 0; i < ICON_ITEMS.length; i++) {
            float cy = Hud.TAB_Y0 + i * Hud.TAB_STEP;
            boolean pops = open >= 0 ? i == open : i == ui.iconPrev;   // the icon just opened, or the one just closed
            float z = pops ? Pop.scale(since) : Hud.TAB_ZOOM;
            float from = lit(i, ui.iconPrev), to = lit(i, open);
            float light = from + (to - from) * Pop.progress(since);
            p.save();
            p.brightness(light >= 1f ? Hud.STATIC : light);
            if (i == 0 && "stats".equals(ui.settings) && Hud.drawPhd(p, Hud.COL_CX, cy, 1f)) {
                // T219: the Stats page's PHD stands where the Gamekid did
            } else if (ICON_ITEMS[i] < 0) Hud.drawGamekid(p, Hud.COL_CX, cy, z, 1f);
            else {
                int item = ICON_ITEMS[i];
                int[] b = p.pictureBounds("items", item);
                if (b == null) b = new int[]{0, 0, 32, 32};
                p.picture("items", item, Hud.COL_CX - b[2] * z / 2f, cy - b[3] * z / 2f, z, 1f, true);
            }
            p.restore();
            final String page = ICON_PAGES[i];
            final boolean isOpen = i == open;
            ui.hit(Hud.COL_CX - 75, cy - Hud.TAB_STEP / 2f, 150, Hud.TAB_STEP, () -> {
                if (isOpen) up(ui); else open(ui, page);
            });
        }
        Hud.drawEraseIcons(p, ui, true);
    }

    /** T121: where the lit icon's tap goes from a page: up one level from a sub-page, to the waiting page from a top-level one. */
    static String parentOf(String page, String setupFrom) {
        if ("stats".equals(page)) return "main";
        if ("details".equals(page)) return "perf";
        if ("perf".equals(page)) return "problems";
        if ("controls".equals(page) || "problems".equals(page)) return "help";
        if ("setup".equals(page)) return setupFrom;
        if ("credits".equals(page)) return "about";
        return "none";
    }

    /** The lit icon's tap (no Back anywhere): a sub-page steps up, a top-level page returns to the waiting page. */
    private static void up(Ui ui) {
        String to = parentOf(ui.settings, ui.setupFrom);
        ui.settings = to;
        ui.lastOpened = "none".equals(to) ? ui.lastOpened : to;
        if ("none".equals(to)) ui.welcomeFresh = true;
    }

    static void open(Ui ui, String page) {
        ui.settings = page;
        ui.lastOpened = page;
        ui.ink.leavePage();   // W2: a page over the waiting page ends its draw mode
        if ("help".equals(page)) ui.firstDone = true;
    }

    // ---- Settings, Help and About: on the same sheet ----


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

    /** Help's three steps; the first two are done once the app has read the mod, the third is the player's own. */
    static boolean[] stepsDone(Ui ui) {
        boolean read = !ui.transport.isEmpty();
        return new boolean[]{read, read, true};
    }

    // ---- the Performance page ----

    /** The mod's cost per frame in ms (render plus update; a mod without those fields: its answering time), or -1 before its first perf. */
    static double modCostMs(Json.J perf) {
        if (perf == null || !perf.exists()) return -1;
        if (perf.has("renderAvgMs")) return perf.get("renderAvgMs").num() + perf.get("updateAvgMs").num();
        return perf.get("avgMs").num();
    }

    /** 0 Light on the game (under 2 ms), 1 Noticeable (2 to 5), 2 Busy right now (over 5). */
    static int verdictLevel(double ms) { return ms < 2 ? 0 : ms <= 5 ? 1 : 2; }

    static final String[] VERDICTS = {"Light on the game", "Noticeable", "Busy right now"};

    /** The slowest of the mod's occasional jobs: {name, ms} when the worst is over 2 ms, else null. */
    static Object[] slowestPart(Json.J perf) {
        String[] names = {"Item scan", "Room scan", "Run save", "Boss bars"};
        String[] keys = {"scanMaxMs", "leftoversMaxMs", "saveMaxMs", "bossBarsMaxMs"};
        int best = -1;
        double ms = 2;
        for (int i = 0; i < keys.length; i++) {
            double v = perf.get(keys[i]).num();
            if (v > ms) { ms = v; best = i; }
        }
        return best < 0 ? null : new Object[]{names[best], ms};
    }

    /** The phone's battery, as the Performance pages give it. */
    static String batteryText(Ui ui) {
        if (ui.batteryPct < 0) return "Not available";
        String s = ui.batteryPct + "%";
        if (ui.batteryTenthsC >= 0) s += ", " + String.format(Locale.ROOT, "%.0f", ui.batteryTenthsC / 10f) + " °C";
        return s;
    }
}
