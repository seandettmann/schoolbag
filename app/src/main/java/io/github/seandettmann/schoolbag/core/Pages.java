package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The pages outside a run, on the 3DS paper (T73, Dec 12 2026): the game's pale menu wall with its doodles up
 * behind, and on it the same parchment the tabs use (Hud.sheet). On the paper, the waiting page (W1, Dec 18 2026): one
 * big drawing from the loading screens, always moving, and nothing else; Settings, Help and About are the Gamekid,
 * Magic 8 Ball and Polaroid icons in the tab column, with the draw and erase icons under them. Settings, Help,
 * About and Language open on the same paper in the in-run Settings tab's grammar (T121: a centred heading, larger text,
 * no Back: the lit icon steps up a level, or back to the waiting page). About's "Measure performance" opens the
 * Performance page, which lights About's slot and swaps its icon for the Stop Watch. What Isaac's line, the entries and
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
    static final String[] WORDS = {"SETTINGS", "HELP", "ABOUT", "LANGUAGE"};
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
            case "main": settings(h); break;
            case "language": tabLanguage(h, true); break;
            case "help": help(h); break;
            case "about": about(h); break;
            case "perf": perf(h); break;
            default: home(h, k);
        }
        icons(h);   // after the page, so its own taps come first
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

    /** Which icon a page lights (Settings' Language page too), or -1 for the waiting page. */
    static int iconOf(String page) {
        if ("language".equals(page)) page = "main";
        if ("perf".equals(page)) page = "about";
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
            if (ICON_ITEMS[i] < 0) Hud.drawGamekid(p, Hud.COL_CX, cy, z, 1f);
            else {
                int item = iconItem(i, ui.settings);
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

    /** T121: the item drawn in icon slot i while page is open: the Stop Watch in About's slot on the Performance page, else the slot's own. */
    static int iconItem(int i, String page) {
        return i == 2 && "perf".equals(page) ? STOP_WATCH : ICON_ITEMS[i];
    }

    /** The Stop Watch (item 232), About's icon while the Performance page is open. */
    static final int STOP_WATCH = 232;

    /** T121: where the lit icon's tap goes from a page: up one level from a sub-page, to the waiting page from a top-level one. */
    static String parentOf(String page) {
        if ("perf".equals(page)) return "about";
        if ("language".equals(page)) return "main";
        return "none";
    }

    /** The lit icon's tap (no Back anywhere): a sub-page steps up, a top-level page returns to the waiting page. */
    private static void up(Ui ui) {
        String to = parentOf(ui.settings);
        ui.settings = to;
        ui.lastOpened = "none".equals(to) ? ui.lastOpened : to;
        if ("none".equals(to)) ui.welcomeFresh = true;
    }

    private static void open(Ui ui, String page) {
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


    // T88: the in-run Settings tab (Notes' grammar, text centred on the content, x 230 to 960)
    static final float TAB_CX = 595, TAB_LEFT = 230, TAB_W = 730;
    static final float TAB_LABEL = 72, TAB_LABEL_TRACK = 1.6f, TAB_VALUE = 64, TAB_VALUE_TRACK = 1.3f;
    static final float TAB_TOP = 300, TAB_STEP = 158, TAB_VALUE_DY = 72;   // the four rows' tops, the pitch, and the value under its label
    static final float TAB_LANG_TOP = 350, TAB_LANG_STEP = 84, TAB_LANG_DX = 190, TAB_LANG_SIZE = 54;

    /** The x a line of letter-spaced text starts at to be centred on cx. */
    static float centredX(Painter p, Face f, float size, float track, String s, float cx) {
        return cx - TabItems.spacedWidth(p, f, size, track, s) / 2f;
    }

    private static Face valueFace(String v) {
        for (char c : v.toCharArray()) if (c > 0x2FF) return Face.SYSTEM;
        return Face.SMALL;
    }

    /** T88: Settings as a tab of the run: a heading and the four settings as rows, centred; its language list inside (no Back). */
    static void tabSettings(Hud h) {
        Painter p = h.p();
        Ui ui = h.ui();
        if (ui.runLang) { tabLanguage(h, false); return; }
        String head = "Settings";
        TabItems.spaced(h, Face.TITLE, TabNotes.HEAD_SIZE, TabNotes.HEAD_TRACK, TabNotes.HEAD_SIZE, head,
                centredX(p, Face.TITLE, TabNotes.HEAD_SIZE, TabNotes.HEAD_TRACK, head, TAB_CX), TabNotes.HEAD_TOP);
        Object[][] rows = {
                {"Hide the game’s HUD", ui.hideHud ? "On" : "Off", (Runnable) () -> ui.hideHud = !ui.hideHud},
                {"Backgrounds", modeName(Backdrops.mode(ui)), (Runnable) () -> ui.bgMode = next(Backdrops.MODES, Backdrops.mode(ui)), Boolean.TRUE},
                {"Banner language", langName(ui.language), (Runnable) () -> ui.runLang = true}};
        for (int r = 0; r < rows.length; r++) {
            float y = TAB_TOP + r * TAB_STEP;
            String label = (String) rows[r][0], v = (String) rows[r][1];
            TabItems.spaced(h, Face.SMALL, TAB_LABEL, TAB_LABEL_TRACK, TAB_LABEL, label, centredX(p, Face.SMALL, TAB_LABEL, TAB_LABEL_TRACK, label, TAB_CX), y);
            Face vf = valueFace(v);
            float vy = y + TAB_VALUE_DY, tw = TabItems.spacedWidth(p, vf, TAB_VALUE, TAB_VALUE_TRACK, v);
            int[] bnd = rows[r].length > 3 ? p.regionBounds("arrow_up") : null;
            if (bnd != null) {
                // the value's word centred, an arrow ARROW_GAP clear on each side
                float aw = bnd[3] * ARROW_ZOOM, ah = bnd[2] * ARROW_ZOOM, mid = vy + TAB_VALUE / 2f + 4, vx = TAB_CX - tw / 2f;
                arrow(p, bnd, -90, vx - ARROW_GAP - aw / 2f, mid, ah);
                TabItems.spaced(h, vf, TAB_VALUE, TAB_VALUE_TRACK, TAB_VALUE, v, vx, vy, Style.INK_3);
                arrow(p, bnd, 90, vx + tw + ARROW_GAP + aw / 2f, mid, ah);
            } else {
                TabItems.spaced(h, vf, TAB_VALUE, TAB_VALUE_TRACK, TAB_VALUE, v, TAB_CX - tw / 2f, vy, Style.INK_3);
            }
            ui.hit(Hud.MX + TAB_LEFT, Hud.MY + y - 20, TAB_W, TAB_STEP, (Runnable) rows[r][2]);
        }
    }

    /** The language list inside the Settings tab: two columns, the chosen one underlined; the Gamekid or another tab leaves it. */
    private static void tabLanguage(Hud h, boolean page) {
        Painter p = h.p();
        Ui ui = h.ui();
        String head = "Language", sub = "For the banners the mod draws up top";
        TabItems.spaced(h, Face.TITLE, TabNotes.HEAD_SIZE, TabNotes.HEAD_TRACK, TabNotes.HEAD_SIZE, head,
                centredX(p, Face.TITLE, TabNotes.HEAD_SIZE, TabNotes.HEAD_TRACK, head, TAB_CX), TabNotes.HEAD_TOP);
        TabItems.spaced(h, Face.SMALL, TabNotes.SMALL_SIZE, TabNotes.SMALL_TRACK, TabNotes.SMALL_SIZE, sub,
                centredX(p, Face.SMALL, TabNotes.SMALL_SIZE, TabNotes.SMALL_TRACK, sub, TAB_CX), TabNotes.HEAD_TOP + TabNotes.HEAD_SIZE + 8, page ? Style.INK_2 : Style.INK_3);
        for (int i = 0; i < LANGS.length; i++) {
            float cx = TAB_CX + (i % 2 == 0 ? -TAB_LANG_DX : TAB_LANG_DX), top = TAB_LANG_TOP + (i / 2) * TAB_LANG_STEP;
            Face f = valueFace(LANG_NAMES[i]);
            float x = centredX(p, f, TAB_LANG_SIZE, TabNotes.NAME_TRACK, LANG_NAMES[i], cx), w = TabItems.spacedWidth(p, f, TAB_LANG_SIZE, TabNotes.NAME_TRACK, LANG_NAMES[i]);
            TabItems.spaced(h, f, TAB_LANG_SIZE, TabNotes.NAME_TRACK, TAB_LANG_SIZE, LANG_NAMES[i], x, top);
            if (LANGS[i].equals(ui.language)) Hud.pencil(p, x + 4, top + TAB_LANG_SIZE * f.ascent + 8, w - 8, 0, Style.INK_1);
            final String code = LANGS[i];
            ui.hit(Hud.MX + cx - TAB_LANG_DX + 20, Hud.MY + top - 12, 2 * TAB_LANG_DX - 40, TAB_LANG_STEP, () -> { ui.language = code; ui.languageChanged = true; if (page) ui.settings = "main"; });   // T121: on the page, choosing returns to Settings
        }
    }

    /** Space between a list value's word and each of its arrows, in points. */
    static final int ARROW_GAP = 14;
    /** The arrows' zoom: 2x, 14 x 40 points once turned. */
    static final int ARROW_ZOOM = 2;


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






    // ---- T121: Settings, Help, About and Performance in the in-run Settings tab's grammar (centred on TAB_CX, no Back) ----

    /** The content's left edge and width on these pages, in points. */
    static final float PAGE_LEFT = 250, PAGE_W = 690;

    private static void heading(Hud h, String text) {
        Painter p = h.p();
        TabItems.spaced(h, Face.TITLE, TabNotes.HEAD_SIZE, TabNotes.HEAD_TRACK, TabNotes.HEAD_SIZE, text,
                centredX(p, Face.TITLE, TabNotes.HEAD_SIZE, TabNotes.HEAD_TRACK, text, TAB_CX), TabNotes.HEAD_TOP);
    }

    /** A line centred on TAB_CX at top y; returns its bottom. */
    private static float centred(Hud h, Face f, float size, float track, String text, float y, int ink) {
        TabItems.spaced(h, f, size, track, size, text, centredX(h.p(), f, size, track, text, TAB_CX), y, ink);
        return y + size;
    }

    /** A wrapped paragraph centred on TAB_CX; returns the next free y. */
    private static float paragraph(Hud h, Face f, float size, float track, String text, float y, float width, float lead, int ink) {
        for (String line : TabItems.wrapSpaced(h.p(), f, size, track, text, width)) {
            centred(h, f, size, track, line, y, ink);
            y += lead;
        }
        return y;
    }

    private static void settings(Hud h) {
        Ui ui = h.ui();
        heading(h, "Settings");
        String[][] rows = {
                {"Hide the game’s HUD", ui.hideHud ? "On" : "Off", "Schoolbag draws these instead"},
                {"Backgrounds", modeName(Backdrops.mode(ui)), "Follows your floor and room"},
                {"Banner language", langName(ui.language), "For the names shown up top"}};
        Runnable[] taps = {() -> ui.hideHud = !ui.hideHud, () -> ui.bgMode = next(Backdrops.MODES, Backdrops.mode(ui)), () -> ui.settings = "language"};
        for (int r = 0; r < rows.length; r++) {
            float y = 280 + r * 180;
            centred(h, Face.SMALL, TAB_LABEL, TAB_LABEL_TRACK, rows[r][0], y, Style.INK_1);
            String v = rows[r][1];
            centred(h, valueFace(v), TAB_VALUE, TAB_VALUE_TRACK, v, y + 70, Style.INK_1);
            centred(h, Face.SMALL, TabNotes.SMALL_SIZE, TabNotes.SMALL_TRACK, rows[r][2], y + 130, Style.INK_2);
            ui.hit(Hud.MX + TAB_LEFT, Hud.MY + y - 20, TAB_W, 180, taps[r]);
        }
    }

    /** Help's three steps; the first two are done once the app has read the mod, the third is the player's own. */
    static boolean[] stepsDone(Ui ui) {
        boolean read = !ui.transport.isEmpty();
        return new boolean[]{read, read, true};
    }

    private static void help(Hud h) {
        Painter p = h.p();
        heading(h, "Help");
        String[] steps = {
                "Subscribe to the Schoolbag mod on the Steam Workshop.",
                "In GameNative, add --luadebug to Isaac’s Exec Arguments.",
                "In Cocoon, make Schoolbag Isaac’s companion app."};
        boolean[] done = stepsDone(h.ui());
        float y = 320, nx = PAGE_LEFT + 20, tx = 360, tw = 590;
        for (int i = 0; i < steps.length; i++) {
            float y0 = y;
            String n = String.valueOf(i + 1);
            TabItems.spaced(h, Face.TITLE, TabNotes.HEAD_SIZE, 2, TabNotes.HEAD_SIZE, n, nx, y0 - 8, Style.INK_1);
            String st = done[i] ? "Done" : "Not yet";
            float sx = nx + TabItems.spacedWidth(p, Face.TITLE, TabNotes.HEAD_SIZE, 2, n) / 2f - TabItems.spacedWidth(p, Face.SMALL, 32, 0, st) / 2f;
            TabItems.spaced(h, Face.SMALL, 32, 0, 32, st, sx, y0 + 68, done[i] ? Style.PLUS : Style.MINUS);
            for (String line : TabItems.wrapSpaced(p, Face.SMALL, 48, 1, steps[i], tw)) {
                TabItems.spaced(h, Face.SMALL, 48, 1, 48, line, tx, y, Style.INK_1);
                y += 56;
            }
            y = Math.max(y, y0 + 110) + 52;
        }
    }

    /** The "Measure performance" row on About: its text top, and the Stop Watch's size, gap and box (points). */
    static final float LINK_TOP = 828, LINK_ZOOM = 3, LINK_ICON_W = 96, LINK_GAP = 18;
    static final String LINK_TEXT = "Measure performance";

    private static void about(Hud h) {
        Ui ui = h.ui();
        Painter p = h.p();
        heading(h, "About");
        float y = 300;
        centred(h, Face.SMALL, 64, 1.2f, "Schoolbag " + ui.appVersion, y, Style.INK_1);
        y += 70;
        centred(h, Face.SMALL, TabNotes.SMALL_SIZE, TabNotes.SMALL_TRACK, "Mod " + (ui.modVersion.isEmpty() ? "?" : ui.modVersion) + " · GPL-3.0", y, Style.INK_2);
        y += 64;
        boolean connected = !ui.transport.isEmpty();
        centred(h, Face.SMALL, 48, 1, connected ? "Connected to the mod" : "Not connected to the mod", y, connected ? Style.PLUS : Style.MINUS);
        y += 54;
        centred(h, Face.SMALL, 32, 0, connected ? (ui.frameMs >= 16 ? "Mod answering · drawing slowly" : "Mod answering · drawing smoothly") : "See Help", y, Style.INK_2);
        y += 40;
        String[] credits = {
                "An unofficial, fan-made dual-screen companion. Game art and words © Edmund McMillen and Nicalis.",
                "Inspired by isaac-hud and the Eden Duo emulator’s Isaac companion.",
                "Boss bars: Enhanced Boss Bars by wofsauge (MIT), sprites by Blind and Ferry.",
                "Made with AI, using Claude by Anthropic."};
        for (String c : credits) y = paragraph(h, Face.SMALL, 32, 0, c, y, PAGE_W, 36, Style.INK_1) + 2;
        // the link row: the Stop Watch at 3x, then the words, the pair centred on TAB_CX
        float tw = TabItems.spacedWidth(p, Face.SMALL, 48, 1, LINK_TEXT);
        float x0 = TAB_CX - (LINK_ICON_W + LINK_GAP + tw) / 2f;
        int[] b = p.pictureBounds("items", STOP_WATCH);
        if (b == null) b = new int[]{0, 0, 32, 32};
        p.picture("items", STOP_WATCH, x0 + LINK_ICON_W / 2f - b[2] * LINK_ZOOM / 2f, LINK_TOP + 24 - b[3] * LINK_ZOOM / 2f, LINK_ZOOM, 1f, true);
        TabItems.spaced(h, Face.SMALL, 48, 1, 48, LINK_TEXT, x0 + LINK_ICON_W + LINK_GAP, LINK_TOP, Style.INK_1);
        float rw = Math.max(150, LINK_ICON_W + LINK_GAP + tw + 40);
        ui.hit(TAB_CX - rw / 2f, LINK_TOP + 24 - 50, rw, 100, () -> open(ui, "perf"));
        // T138, temporary test line: the seconds since the mod's message tick while About shows
        centred(h, Face.SMALL, 32, 0, loadLine(ui, h.now()), LOAD_TOP, Style.INK_2);
        // T139, temporary: under it, what the mod said about its own load, once a state has said it
        float ly = LOAD_TOP;
        for (String line : modLoadLines(p, ui)) centred(h, Face.SMALL, 32, 0, line, ly += LOAD_LEAD, Style.INK_2);
        if (ui.loadedAfterMs >= 0) ui.wake(ui.loadedAt + (Math.max(0, h.now() - ui.loadedAt) / 1000 + 1) * 1000);
    }

    static final float LOAD_TOP = 902, LOAD_LEAD = 30, LOAD_W = 680;

    static String loadLine(Ui ui, long now) {
        if (ui.loadedAfterMs < 0) return "Isaac loading: not heard yet";
        return "Isaac loaded " + ui.loadedAfterMs / 1000 + " s after opening · " + Math.max(0, now - ui.loadedAt) / 1000 + " s ago";
    }

    /** T139, temporary: "Mod loaded N s after opening" and "Early send: <result>", each only once known; fitted to LOAD_W. */
    static List<String> modLoadLines(Painter p, Ui ui) {
        List<String> out = new ArrayList<>();
        if (ui.modLoadedAt > 0) {
            long s = ui.modLoadedAt - ui.appStartedAt / 1000;   // whole seconds, as the mod's clock gives them
            out.add("Mod loaded " + Math.abs(s) + " s " + (s < 0 ? "before" : "after") + " opening");
        }
        if (ui.modLoadSend != null) {
            String line = "Early send: " + ui.modLoadSend, cut = line;
            for (int n = line.length() - 1; n > 0 && TabItems.spacedWidth(p, Face.SMALL, 32, 0, cut) > LOAD_W; n--)
                cut = line.substring(0, n) + "...";
            out.add(cut);
        }
        return out;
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

    private static String ms1(double v) { return String.format(Locale.ROOT, "%.1f ms", v); }

    private static String pair(Json.J perf, String avg, String max) {
        return String.format(Locale.ROOT, "%.1f ms · worst %.1f", perf.get(avg).num(), perf.get(max).num());
    }

    private static void row(Hud h, float y, String label, String value, int ink) {
        TabItems.spaced(h, Face.SMALL, 32, 0, 32, label, PAGE_LEFT, y, Style.INK_2);
        float w = TabItems.spacedWidth(h.p(), valueFace(value), 32, 0, value);
        TabItems.spaced(h, valueFace(value), 32, 0, 32, value, PAGE_LEFT + PAGE_W - w, y, ink);
    }

    private static float group(Hud h, float y, String text) {
        TabItems.spaced(h, Face.TITLE, 40, 2, 40, text, PAGE_LEFT, y, Style.INK_1);
        return y + 52;
    }

    /** The app's rows as {label, value}: the Controller row is left out when empty. */
    static java.util.List<String[]> appRows(Ui ui) {
        java.util.List<String[]> r = new java.util.ArrayList<>();
        r.add(new String[]{"Drawing", ui.framesLastMinute + " a minute · " + String.format(Locale.ROOT, "%.1f ms each", ui.frameMs)});
        r.add(new String[]{"Reading the mod", ui.transport.isEmpty() ? "Not reading the mod yet"
                : ui.transport + (ui.readMs >= 0 ? " · " + ms1(ui.readMs) : "")});
        r.add(new String[]{"Screen", ui.viewW + " x " + ui.viewH + (ui.viewW == 1240 && ui.viewH == 1080 ? " · pixel for pixel"
                : " at " + String.format(Locale.ROOT, "%.2fx", ui.viewScale))});
        r.add(new String[]{"Battery", batteryText(ui)});
        if (!ui.controller.isEmpty()) r.add(new String[]{"Controller", ui.controller});
        return r;
    }

    static String batteryText(Ui ui) {
        if (ui.batteryPct < 0) return "Not available";
        String s = ui.batteryPct + "%";
        if (ui.batteryTenthsC >= 0) s += " · " + String.format(Locale.ROOT, "%.0f", ui.batteryTenthsC / 10f) + " °C";
        if (ui.batteryCharging >= 0) s += " · " + (ui.batteryCharging == 1 ? "charging" : "not charging");
        return s;
    }

    private static void perf(Hud h) {
        Ui ui = h.ui();
        Json.J perf = ui.perf;
        ui.wake(h.now() + 1000);   // the numbers move about once a second
        heading(h, "Performance");
        float y = 286;
        double cost = modCostMs(perf);
        if (cost < 0) {
            centred(h, Face.SMALL, 48, 1, "Measuring...", y, Style.INK_2);
            y += 112;   // the rows start where they do under a verdict and its sentence
        } else {
            int lv = verdictLevel(cost);
            centred(h, Face.SMALL, 48, 1, VERDICTS[lv], y, lv == 0 ? Style.PLUS : lv == 1 ? Style.INK_1 : Style.MINUS);
            y += 48;
            centred(h, Face.SMALL, 32, 0, "The mod uses about " + Math.max(1, Math.round(cost)) + " ms of Isaac’s 16.7 ms frame", y, Style.INK_2);
            y += 64;
        }
        y = group(h, y, "The mod, in the game");
        String m = "Measuring...";
        if (cost < 0) {
            for (String l : new String[]{"Drawing the HUD", "Game updates", "Answering the app", "Worst single frame", "Lua memory"}) { row(h, y, l, m, Style.INK_1); y += 40; }
        } else {
            if (perf.has("drawAvgMs")) { row(h, y, "Drawing the HUD", pair(perf, "drawAvgMs", "drawMaxMs"), Style.INK_1); y += 40; }
            if (perf.has("updateAvgMs")) { row(h, y, "Game updates", pair(perf, "updateAvgMs", "updateMaxMs"), Style.INK_1); y += 40; }
            if (perf.has("avgMs")) { row(h, y, "Answering the app", pair(perf, "avgMs", "maxMs"), Style.INK_1); y += 40; }
            if (perf.has("frameMaxMs")) { row(h, y, "Worst single frame", ms1(perf.get("frameMaxMs").num()), Style.INK_1); y += 40; }
            if (perf.has("luaKb")) { row(h, y, "Lua memory", String.format(Locale.ROOT, "%.1f MB", perf.get("luaKb").num() / 1024), Style.INK_1); y += 40; }
            Object[] slow = slowestPart(perf);
            if (slow != null) { row(h, y, "Slowest part: " + slow[0], ms1((Double) slow[1]), Style.MINUS); y += 40; }
        }
        y += 20;
        y = group(h, y, "The app, down here");
        for (String[] r : appRows(ui)) { row(h, y, r[0], r[1], Style.INK_1); y += 40; }
    }
}
