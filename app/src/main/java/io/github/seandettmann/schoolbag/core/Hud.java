package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Draws the bottom screen from the mod's state in the New 3DS layout: the three
 * tabs' pages (Map, Items, Notes) on the parchment, the actives and their charge
 * bars, the pickups column, trinkets and chances, the pocket items and tab icons
 * and the clock on
 * the parchment; outside a run, the welcome page (Pages). Positions come from the
 * picked mock-ups (1240 x 1080 points).
 */
public final class Hud {
    static final int W = 1240, H = 1080;
    // colours and stroke weights live in Style (the look, in one place)
    // the tabs draw in screen coordinates (T60: the 3DS parchment is placed on the screen, not a box of its own)
    static final int MX = 0, MY = 0;
    // The New 3DS parchment (T60): the game's bottom-screen paper (256 x 240) at 4x, its art origin at SHEET_X, SHEET_Y.
    // Stretched down by repeating the plain art rows STRETCH_FROM..+STRETCH_ROWS (the sheet's bottom edge then sits
    // 25 points above the screen's), and slimmed by leaving out the plain art columns SLIM_FROM..+SLIM_COLS.
    // Its opaque part is x 160 to 1080, y 107 to 1055 on the screen; the Map area is centred on it across.
    static final int SHEET_X = 112, SHEET_Y = 15, SHEET_ZOOM = 4;
    static final int STRETCH_FROM = 100, STRETCH_ROWS = 20, SLIM_FROM = 100, SLIM_COLS = 8;
    static final float SHEET_LEFT = SHEET_X + 12 * SHEET_ZOOM, SHEET_RIGHT = SHEET_X + (250 - SLIM_COLS) * SHEET_ZOOM;
    static final float SHEET_TOP = SHEET_Y + 23 * SHEET_ZOOM, SHEET_BOTTOM = SHEET_Y + (240 + STRETCH_ROWS) * SHEET_ZOOM;
    // where the Items and Notes tabs' content goes on it (the active item's corner, x < 345 and y < 305, is kept clear)
    static final float PX0 = 230, PX1 = 960, PY0 = 280, PY1 = 880;
    // text sizes, a step up from the mock-ups after the first look on the Thor
    static final float LINE = 54;      // the header's line
    static final float NAME = 72;      // an item's name on its card
    static final float BODY = 64;      // the small hand lettering on cards and strips
    static final float DETAIL = 48;    // an item's full description
    // parts that are the same every run (tab scraps, stat and pickup icons):
    // full strength since Nov 27 2026 (Sean), for legibility; they were at 85% so
    // they'd wear the OLED no faster than what changes, and the pixel shift still
    // moves them
    static final float STATIC = 1f;

    private final Painter p;
    private final Ui ui;
    private final Words w;
    private final long now;

    /** The inks on this frame's ground: the dark ones on Dirt and on a Dynamic look, the pale ground's on Pale and on Dynamic's no-look wall. */
    Style.Ground g;

    Hud(Painter p, Ui ui, Words w, long now) {
        this.p = p; this.ui = ui; this.w = w; this.now = now;
        this.g = Style.onGround(Backdrops.dark(ui), Backdrops.DIRT.equals(Backdrops.mode(ui)));
    }

    /** Draws one frame. state is the last answer from the mod, or null if there's none. */
    public static void draw(Painter p, Json.J state, Ui ui, Words words, long nowMs) {
        draw(p, state, ui, words, nowMs, true);
    }

    /**
     * Draws one frame; background false leaves out the floor, for a caller that
     * keeps it drawn already (the app caches it: it never changes).
     */
    public static void draw(Painter p, Json.J state, Ui ui, Words words, long nowMs, boolean background) {
        ui.hits.clear();
        ui.gridRows = 0;
        ui.timeArea = null;   // T122: set again by a frame that draws the time line
        ui.wakeAt = Long.MAX_VALUE;
        Hud h = new Hud(p, ui, words, nowMs);
        h.background = background;
        h.frame(state);
        if (ui.focusNoteUntil > nowMs) h.focusNote();
        ui.ink.paintRing(p);   // W2: the eraser's ring follows the finger, over everything
    }

    private boolean background = true;
    // Jacob and Esau (twins(s)) when this run is theirs: the header, stats, My Stuff! and Map change
    private Json.J[] twins;
    // the challenge's name and goal, or a curse's name, are showing in the strip: the tabs leave what they put there out
    private boolean infoUp;
    boolean infoUp() { return infoUp; }

    /** Jacob and Esau: {Jacob, Esau} when this run is theirs (player types 19 and 20, sent as twins), else null. */
    static Json.J[] twins(Json.J s) {
        Json.J players = s.get("players");
        Json.J jacob = players.at(0);
        Json.J tw = jacob.get("twin");
        if (jacob.get("type").integer() != JACOB || !tw.get("main").bool()) return null;
        Json.J esau = players.at(tw.get("index").integer(-1));
        if (!esau.exists() || esau.get("type").integer() != ESAU) return null;
        return new Json.J[]{jacob, esau};
    }

    static final int JACOB = 19, ESAU = 20;

    /** The twins of this frame, or null (for the tabs). */
    Json.J[] twins() { return twins; }

    /** A run is live in this state (the HUD's, not a page's). HudView uses it too, to tell what the floor behind shows. */
    public static boolean live(Json.J s, Ui ui) {
        return s != null && s.get("inRun").bool() && ui.outdated == null && s.get("players").size() > 0;
    }

    private void frame(Json.J s) {
        boolean live = live(s, ui);
        RunFade rf = ui.runFade;
        rf.track(live ? s : null, now);   // F2: before the floor, which the transition keeps (the held run's) while the HUD fades out
        ui.ink.inRun = live; ui.ink.page = ui.tab; ui.ink.settled = rf.settled();   // W2: which layer a touch draws on, and whether it may
        Json.J show = live ? s : rf.held();   // the run on screen: the live one, or the one fading out
        g = Style.onGround(Backdrops.dark(show, ui), Backdrops.DIRT.equals(Backdrops.mode(ui))); // what Backdrops.key draws behind it
        if (background) Backdrops.draw(p, Backdrops.key(show, ui), 0, 0, W, H);
        if (!live) ui.statsOf = null;   // T124: the next run's first read flashes no change
        if (live) ui.floorFade.track(s, now); else ui.floorFade.reset();   // F1 (the app has done this before the floor; the checks come through here)
        if (!rf.settled()) { transition(show, live); return; }
        if (!live) {
            ui.closeInfo();
            ui.dataOpen = false;   // T122: the testing page does not outlive the run
            if ("settings".equals(ui.tab)) { ui.tab = "map"; ui.runLang = ui.runStats = false; }   // T88: the run's Settings tab does not outlive it
            // no run: the welcome page, or Settings, Help or About on its sheet
            Pages.draw(this);
            return;
        }
        hud(s);
    }

    private static boolean sheetDone;   // F2: the transition has drawn the parchment; the tabs and pages leave theirs out

    /**
     * F2 and W3: a run starting or ending (RunFade). Back to front: the black over the run's own floor (the app and the
     * checks draw that floor first), the welcome wall over the black, the parchment once and never faded, the page's
     * contents and tab icons, the HUD. Each at its own opacity, so at the hold only the parchment shows, on pure black.
     * Taps are not taken while it runs.
     */
    private void transition(Json.J show, boolean live) {
        RunFade rf = ui.runFade;
        if (!live) {
            ui.closeInfo();
            ui.dataOpen = false;   // T122
        }
        float black = rf.blackAlpha();
        if (black > 0f) p.rect(-12, -12, W + 24, H + 24, Style.fade(Style.BLACK, Math.round(255 * black)));   // as far out as the wall: the pixel shift never bares the floor
        if (rf.wallAlpha() > 0f) Pages.wall(this, rf.wallAlpha());
        sheet(p);
        sheetDone = true;
        try {
            if (rf.pageAlpha() > 0f) Pages.contents(this, rf.pageAlpha());
            // a live run's trackers (actives, pocket, room) keep running from the first frame, through the hold; one leaving is not drawn before its HUD shows
            if (show != null && (live || rf.hudAlpha() > 0f)) {
                p.group(rf.hudAlpha());
                hud(show);
                p.endGroup();
            }
        } finally {
            sheetDone = false;
        }
        ui.hits.clear();
        ui.timeArea = null;
        ui.wake(rf.wakeAt(now));
    }

    /** The HUD of a live run (or of the run fading out). */
    private void hud(Json.J s) {
        Json.J player = s.get("players").at(0);
        twins = twins(s);
        trackSettingsTab(pauseScreen(s));
        int challenge = s.get("run").get("challenge").integer();
        if (ui.dataOpen) ui.closeInfo();   // T122: the testing page has the strip to itself
        infoUp = ChallengeInfo.update(this, s, challenge);
        TabMap.trackPocket(this, player);
        trackActives(player);
        TabMap.trackRoom(ui, s);
        // the parchment first: the header, pickups and tabs overlap its edge and draw over it (T60)
        p.save();
        p.translate(MX, MY);
        if (ui.dataOpen) { sheet(p); ui.gridRows = 0; TabData.draw(this, s); }   // T122: over the current tab
        else switch (ui.tab) {
            case "map": TabMap.draw(this, s, player); break;
            case "notes": TabNotes.draw(this, s, player); break;
            case "settings": sheet(p); ui.gridRows = 0; Pages.tabSettings(this); break;
            default: TabItems.draw(this, s, player);
        }
        p.restore();
        activeBars.clear();
        if (twins != null) headerTwins(s); else header(s, player);
        float statsTop = pickups(player);
        trinketsAndChances(s, player, statsTop);
        passiveIcons(s, player);
        for (BarJob j : activeBars) charge(j.active, 0, 0, j.zoom, j.inkX, j.inkY, j.zoom, j.alpha); // T79: the actives' bars, fading when the actives move
        if (!ui.dataOpen) ui.ink.paint(p, ui.tab);   // W2: this page's strokes, over everything but the icon column
        rightColumn(player);
        p.save();
        p.translate(MX, MY);
        clockOnSheet(s);
        if (infoUp) ChallengeInfo.draw(this, s, challenge); // in the page's coordinates, over the strip
        p.restore();
        if (ui.dataOpen) { ui.hits.clear(); TabData.hits(this, s); }   // T122: only Close and Copy state take taps
    }

    /** "Tap the top screen to play", over the page, when a tap here took the controller. */
    private void focusNote() {
        String t = "Tap the top screen to play";
        float tw = p.width(Face.TITLE, 60, t);
        float x = (W - tw) / 2f - 40, y = 470;
        p.rect(x, y, tw + 80, 120, Style.HUD_BOX);
        outlined(Face.TITLE, 60, 64, t, x + 40, y + 28, Style.HUD_TEXT, 4);
        ui.wake(ui.focusNoteUntil);
    }

    // ---- shared helpers ----

    Painter p() { return p; }
    Ui ui() { return ui; }
    Words words() { return w; }
    long now() { return now; }

    /** Text in a line box: top-left x, top, as CSS lays out a line of the given height. */
    void text(Face f, float size, float lineHeight, String s, float x, float top, int color) {
        p.text(f, size, s, x, f.baseline(top, size, lineHeight), color);
    }

    /** The HUD's white-on-black lettering: the text with a black outline of o points. */
    void outlined(Face f, float size, float lineHeight, String s, float x, float top, int color, float o) {
        float b = f.baseline(top, size, lineHeight);
        float[][] offs = {{o, o}, {-o, 0}, {o, 0}, {0, -o}, {0, o}};
        boolean light = ((color >> 16 & 255) + (color >> 8 & 255) + (color & 255)) > 384;
        if (light) for (float[] d : offs) p.text(f, size, s, x + d[0], b + d[1], Style.BLACK);
        p.text(f, size, s, x, b, color);
    }

    /** Cuts text to fit a width, with "…" (CSS text-overflow: ellipsis). */
    String fit(Face f, float size, String s, float maxW) {
        if (p.width(f, size, s) <= maxW) return s;
        String dots = "…";
        int lo = 0, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (p.width(f, size, s.substring(0, mid) + dots) <= maxW) lo = mid; else hi = mid - 1;
        }
        return s.substring(0, lo).trim() + dots;
    }

    /** Breaks text into lines no wider than maxW, at spaces. */
    List<String> wrap(Face f, float size, String s, float maxW) {
        return wrap(p, f, size, java.util.Arrays.asList(s.split(" ")), maxW);
    }

    /** The same, for words already split (a word may hold spaces it must never be broken at). */
    static List<String> wrap(Painter p, Face f, float size, List<String> words, float maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && p.width(f, size, next) > maxW) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(next);
            }
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    /** Text in a box with text-align: center. */
    void centered(Face f, float size, float lineHeight, String s, float x, float top, float width, int color) {
        text(f, size, lineHeight, s, x + (width - p.width(f, size, s)) / 2f, top, color);
    }

    /** Draws an item picture trimmed of its empty border, at the largest whole zoom (up to max) that fits a box. */
    boolean item(String kind, int id, float x, float y, float boxW, float boxH, int maxZoom, float alpha, boolean center) {
        int[] b = p.pictureBounds(kind, id);
        if (b == null) {
            p.sprite("c_question", x, y, Math.max(1, Math.min(maxZoom, (int) (boxW / 32))), alpha);
            return false;
        }
        int z = maxZoom;
        while (z > 1 && (b[2] * z > boxW || b[3] * z > boxH)) z--;
        float dx = center ? (boxW - b[2] * z) / 2f : 0, dy = center ? (boxH - b[3] * z) / 2f : 0;
        return p.picture(kind, id, x + dx, y + dy, z, alpha, true);
    }

    /**
     * A pencil line, a little uneven like the game's doodles: what marks the open
     * tab, the pocket item in use, the selected item and a "Take one" group. Short
     * ones are three strokes; longer ones more, about 48 wide each.
     */
    static void pencil(Painter p, float x, float y, float w) {
        pencil(p, x, y, w, 0);
    }

    /** The same, each stroke slope points lower for every point across (the welcome page's lines slope). */
    static void pencil(Painter p, float x, float y, float w, float slope) {
        pencil(p, x, y, w, slope, Style.INK_1);
    }

    /** The same, in another ink (the welcome pages' menu ink). */
    static void pencil(Painter p, float x, float y, float w, float slope, int ink) {
        if (w <= 96) {
            p.rect(x, y + 1, w * 0.35f, Style.UNIT, ink);
            p.rect(x + w * 0.35f, y + slope * w * 0.35f, w * 0.4f, Style.UNIT, ink);
            p.rect(x + w * 0.75f, y + 2 + slope * w * 0.75f, w * 0.25f, Style.UNIT, ink);
            return;
        }
        float[] len = {1.1f, 0.85f, 1.05f, 0.9f, 1.15f, 0.95f}, dy = {1, 0, 2, 1, 0, 2};
        int n = Math.max(3, Math.round(w / 48));
        float sum = 0;
        for (int i = 0; i < n; i++) sum += len[i % len.length];
        float sx = x;
        for (int i = 0; i < n; i++) {
            float sw = w * len[i % len.length] / sum;
            p.rect(sx, y + dy[i % dy.length] + slope * (sx - x), sw, Style.UNIT, ink);
            sx += sw;
        }
    }

    /** A pencil line running down, a little uneven like the others: the divider between Jacob's items and Esau's. */
    static void pencilDown(Painter p, float x, float y, float h) {
        float[] len = {1.1f, 0.85f, 1.05f, 0.9f, 1.15f, 0.95f}, dx = {1, 0, 2, 1, 0, 2};
        int n = Math.max(3, Math.round(h / 48));
        float sum = 0;
        for (int i = 0; i < n; i++) sum += len[i % len.length];
        float sy = y;
        for (int i = 0; i < n; i++) {
            float sh = h * len[i % len.length] / sum;
            p.rect(x + dx[i % dx.length], sy, Style.UNIT, sh, Style.INK_1);
            sy += sh;
        }
    }

    /**
     * The pencil line under a selected item in a grid at 3x (its picture's top
     * left at x, y): just under what's drawn, centred on it, and clear of the
     * number under the cell.
     */
    void underItem(String kind, int id, boolean blind, float x, float y) { underItem(kind, id, blind, x, y, 3); }

    /** The same for a grid at another zoom (the Items tab's 4x, T69): the line's length and its clearance scale with it. */
    void underItem(String kind, int id, boolean blind, float x, float y, int zoom) {
        int[] b = blind ? null : p.pictureBounds(kind, id);
        if (b == null) b = new int[]{4, 4, 24, 24};
        float w = Math.max(16 * zoom, Math.min(28 * zoom, b[2] * zoom + 4)), cx = x + (b[0] + b[2] / 2f) * zoom;
        pencil(p, cx - w / 2f, Math.min(y + (b[1] + b[3]) * zoom + 6, y + 92 * zoom / 3f), w);
    }

    /** An item's full 32 x 32 picture (untrimmed), as in the item grids. */
    void itemCell(String kind, int id, float x, float y, int zoom, float alpha) {
        if (!p.picture(kind, id, x, y, zoom, alpha, false))
            p.sprite("c_question", x, y, zoom, alpha);
    }

    // The card in the strip at the bottom of the Items tab: its left
    // and right ends (the strip's torn edges) and the middle of its height.
    static final float CARD_X0 = PX0 + 5, CARD_X1 = PX1 - 5, CARD_MID = 816;

    /**
     * The card at the bottom of the Items tab: the item's picture at 4x,
     * its name and pickup line beside it, in ink. Tapping it opens (or closes)
     * the item's full description above; while that's open, the full text is
     * already there, so a line saying how to close it takes the pickup line's
     * place (Nov 27 2026: bigger lettering, and both lines no longer fit).
     * head is a twin's head (head_jacob or head_esau) drawn after the name, to show
     * whose item it is on a Jacob & Esau run, or null.
     */
    void itemCard(int id, String nameCode, boolean open, String back, Runnable toggle, String head) {
        float x0 = CARD_X0, cy = CARD_MID;
        // the pools the item is in, as a block of the game's room icons at the strip's right end
        List<String> pools = GameData.itemPools(p, id);
        float[] block = poolBlockSize(p, pools);
        float bx = poolBlockX(block[0]);
        itemCell("items", id, x0, cy - 64, 4, 1f);
        String name = w.text(nameCode);
        String quote = w.quote("collectibles", id);
        float tx = x0 + 128 + 32, tw = (pools.isEmpty() ? CARD_X1 : bx - POOL_GAP_LEFT) - tx;
        float top = cy - (70 + 64) / 2f;
        int[] hs = head == null ? null : p.size(head);
        float headRoom = hs == null ? 0 : hs[0] * HEAD_ZOOM + 16;
        // the name is never cut short (Dec 4 2026) and stays on the font's grid: 60 if it fits beside the
        // pool icons, else 40, else (a handful of German, Spanish and Russian names) two lines at 40
        float room = tw - headRoom, ns = p.width(Face.TITLE, 60, name) <= room ? 60 : 40;
        List<String> nameLines = p.width(Face.TITLE, ns, name) <= room ? java.util.Collections.singletonList(name)
                : wrap(Face.TITLE, 40, name, room);
        float nameH = nameLines.size() > 1 ? NAME_LEAD * nameLines.size() + 4 : 70;
        top = cy - (nameH + 64) / 2f;
        for (int i = 0; i < nameLines.size() && i < 2; i++)
            text(Face.TITLE, ns, NAME_LEAD, nameLines.get(i), tx, top + i * NAME_LEAD + (nameLines.size() > 1 ? 0 : (64 - ns) / 2f), Style.INK_1);
        String shown = nameLines.get(Math.min(nameLines.size(), 2) - 1);
        float shownY = top + (nameLines.size() > 1 ? NAME_LEAD : 0);
        if (hs != null) p.sprite(head, tx + p.width(Face.TITLE, ns, shown) + 16, shownY + 35 - hs[1] * HEAD_ZOOM / 2f, HEAD_ZOOM, 1f);
        if (open) text(Face.SMALL, 48, 64, fit(Face.SMALL, 48, back, tw), tx, top + nameH, Style.INK_1);
        else {
            // three of the font's pixels, or two for a long one (cut short past that)
            float qs = p.width(Face.SMALL, 48, quote) <= tw ? 48 : 32;
            text(Face.SMALL, qs, 64, fit(Face.SMALL, qs, quote, tw), tx, top + nameH + (58 - qs) / 2f, Style.INK_1);
        }
        float[][] spots = poolSpots(p, pools, cy);
        for (int i = 0; i < spots.length; i++) p.sprite(pools.get(i), spots[i][0], spots[i][1], POOL_ZOOM, 1f);
        ui.hit(MX + x0 - 6, MY + cy - 112, CARD_X1 - x0 + 12, 224, toggle);
    }

    // The pool icons at the right end of the card's strip (T17; moved from under the text in 0.4.2): the
    // game's room icons at 4x like the card's item picture, 8 apart, centred on the strip's height. One or
    // two stand in a column; three are a triangle (two over one, the third centred); four are 2 x 2. The
    // text keeps the room to the block's left.
    /** The sizes the card's name steps down through when it doesn't fit (PoolsCheck keeps the last one enough). */
    static final float NAME_LEAD = 44;   // a two-line name at 40
    static final int POOL_ZOOM = 4;
    static final float POOL_GAP = 8, POOL_GAP_LEFT = 16, POOL_INSET = 28;

    /** Icons across: one or two pools stand in a column, three or four take two across. */
    static int poolCols(int n) { return n >= 3 ? 2 : 1; }

    /** The block's {width, height, cell width, cell height}: all zero for none. */
    static float[] poolBlockSize(Painter p, List<String> regions) {
        float cw = 0, ch = 0;
        for (String r : regions) {
            int[] s = p.size(r);
            cw = Math.max(cw, s[0] * POOL_ZOOM);
            ch = Math.max(ch, s[1] * POOL_ZOOM);
        }
        int n = regions.size();
        if (n == 0) return new float[]{0, 0, 0, 0};
        int cols = poolCols(n), rows = (n + cols - 1) / cols;
        return new float[]{cols * cw + (cols - 1) * POOL_GAP, rows * ch + (rows - 1) * POOL_GAP, cw, ch};
    }

    /** Where the block's left edge is: its right edge POOL_INSET inside the strip's right end. */
    static float poolBlockX(float blockWidth) {
        return CARD_X1 - POOL_INSET - blockWidth;
    }

    /** Each icon's top-left {x, y} for a strip centred at cy, each icon centred in its cell. */
    static float[][] poolSpots(Painter p, List<String> pools, float cy) {
        float[] block = poolBlockSize(p, pools);
        float bx = poolBlockX(block[0]), by = cy - block[1] / 2f;
        int cols = poolCols(pools.size());
        float[][] out = new float[pools.size()][];
        for (int i = 0; i < out.length; i++) {
            int[] s = p.size(pools.get(i));
            float cx = bx + (i % cols) * (block[2] + POOL_GAP), cyy = by + (i / cols) * (block[3] + POOL_GAP);
            // the last of three is alone on its row: centred under the two
            if (pools.size() == 3 && i == 2) cx = bx + (block[0] - block[2]) / 2f;
            out[i] = new float[]{cx + (block[2] - s[0] * POOL_ZOOM) / 2f, cyy + (block[3] - s[1] * POOL_ZOOM) / 2f};
        }
        return out;
    }

    // the Items grids on a Jacob & Esau run: 6 items a row at 3x, 120 apart, three rows in view,
    // centred across the content area (PX0 to PX1), from GRID_LEFT, GRID_TOP down
    static final int GRID_COLS = 6, GRID_ROWS = 3;
    static final float GRID_LEFT = 247, GRID_STEP_X = 120, GRID_STEP_Y = 126, GRID_TOP = 336;
    // the scroll arrow's frame top, under the grid and above the card
    static final float ARROW_TOP = 726 - 15;

    /**
     * Scrolling for a grid with more than three rows: one of the game's arrows,
     * centred under the grid near the bottom of the sheet. It points down while
     * there are rows further down (a tap moves a row), and up once at the end (a
     * tap goes back to the top). A swipe up or down on the page moves a row
     * either way (Ui.scroll).
     */
    void gridScroll(int rows, int first) {
        ui.gridRows = rows;
        ui.gridFirst = first;
        if (rows <= GRID_ROWS) return;
        boolean more = first < rows - GRID_ROWS;
        float cx = GRID_LEFT + ((GRID_COLS - 1) * GRID_STEP_X + 96) / 2f;
        float ty = ARROW_TOP + 15; // the triangle's top
        p.sprite(more ? "arrow_down" : "arrow_up", cx - 48, ty - 15, 3, 1f);
        final int back = -first;
        ui.hit(MX + cx - 100, MY + ty - 24, 200, 60, () -> ui.scroll(more ? 1 : back));
    }

    /** Fixes the welcome page's hand lettering dice (Render's seed=N). */
    public static void seed(long seed) { Pages.RNG = new java.util.Random(seed); }
    /** An item's full description, in the space above the card: the game's info lines, or its pickup line. */
    void itemDetail(int id, float top) {
        List<String> lines = new ArrayList<>();
        for (Json.J l : w.lines(id)) lines.add(l.str());
        if (lines.isEmpty()) lines.add(w.quote("collectibles", id));
        p.save();
        p.clip(PX0, top - 12, PX1 - PX0, CARD_MID - 64 - 8 - (top - 12)); // down to the card
        float y = top;
        for (String line : lines) {
            for (String l : wrap(Face.SMALL, DETAIL, line, PX1 - PX0 - 20)) {
                text(Face.SMALL, DETAIL, 54, l, PX0 + 5, y, Style.INK_1);
                y += 54;
            }
            y += 10;
        }
        p.restore();
    }

    /**
     * The 3DS parchment: art columns and rows are cut into pieces (the plain band of rows repeated, the plain band
     * of columns left out) and drawn at SHEET_ZOOM from SHEET_X, SHEET_Y. A bundle without it draws nothing.
     */
    static void sheet(Painter p) {
        if (sheetDone) return;   // F2: a transition has drawn it
        int[][] cols = {{0, SLIM_FROM, 0}, {SLIM_FROM + SLIM_COLS, 256 - SLIM_FROM - SLIM_COLS, SLIM_FROM}};   // source x, width, art x drawn at
        int[][] rows = {{0, STRETCH_FROM + STRETCH_ROWS, 0}, {STRETCH_FROM, STRETCH_ROWS, STRETCH_FROM + STRETCH_ROWS},
                {STRETCH_FROM + STRETCH_ROWS, 240 - STRETCH_FROM - STRETCH_ROWS, STRETCH_FROM + 2 * STRETCH_ROWS}};
        for (int[] r : rows)
            for (int[] c : cols)
                p.spritePart("paper3ds", c[0], r[0], c[1], r[1], SHEET_X + c[2] * SHEET_ZOOM, SHEET_Y + r[2] * SHEET_ZOOM, SHEET_ZOOM, 1f);
    }

    float spriteW(String region, float zoom) { int[] s = p.size(region); return s == null ? 0 : s[0] * zoom; }
    float spriteH(String region, float zoom) { int[] s = p.size(region); return s == null ? 0 : s[1] * zoom; }

    static String two(int n) { return n < 10 && n >= 0 ? "0" + n : String.valueOf(n); }

    // ---- header: actives, hearts, lives, floor, clock, curse ----

    private void header(Json.J s, Json.J player) {
        Json.J primary = Json.J.NONE, bag = Json.J.NONE;
        for (Json.J a : player.get("actives").items()) {
            if (a.get("slot").integer() == 0) primary = a;
            if (a.get("slot").integer() == 1) bag = a;
        }
        boolean hasBag = bag.exists() && bag.get("id").integer() > 0;
        boolean hasActive = primary.exists() && primary.get("id").integer() > 0;
        actives(primary, bag, hasActive, hasBag);
        // H3: the app draws no hearts, shields or extra lives of its own. The mod draws them on the top screen; with an
        // older mod (no mod.heartsOnTop) the bottom screen simply shows none. The active's space stays reserved (T6).
        float left = HEARTS_X;
        headerRight(s, left + 24);
    }

    /**
     * Notices the actives moving (T66, T79): the primary and the second active exchanging places, or a second one being
     * picked up or dropped (one held becomes two, or two become one). Remembers what was held before, to animate from.
     */
    private void trackActives(Json.J player) {
        String a = "", b = "";
        Json.J ja = Json.J.NONE, jb = Json.J.NONE;
        for (Json.J it : player.get("actives").items()) {
            String id = it.get("id").integer() > 0 ? String.valueOf(it.get("id").integer()) : "";
            if (it.get("slot").integer() == 0) { a = id; ja = it; }
            if (it.get("slot").integer() == 1) { b = id; jb = it; }
        }
        int before = (ui.active0.isEmpty() ? 0 : 1) + (ui.active1.isEmpty() ? 0 : 1), nowN = (a.isEmpty() ? 0 : 1) + (b.isEmpty() ? 0 : 1);
        boolean swap = !a.isEmpty() && !b.isEmpty() && a.equals(ui.active1) && b.equals(ui.active0) && !a.equals(b);
        boolean count = before > 0 && nowN > 0 && before != nowN;
        if (swap || count) {
            ui.activeFrom0 = ui.active0;
            ui.activeFrom1 = ui.active1;
            ui.activeOld0 = ui.activeSeen0;
            ui.activeOld1 = ui.activeSeen1;
            ui.activeSwapAt = now;
        }
        ui.active0 = a;
        ui.active1 = b;
        ui.activeSeen0 = ja;
        ui.activeSeen1 = jb;
    }

    // T79, the 3DS+ layout's two active templates, in screen points on the 1240 x 1080 bottom screen. With one active held it is
    // the primary at 10x, its drawn pixels' top-left corner at x 86 and (T82) y = 143 - 5 * h, h its drawn height in game pixels:
    // the drawn pixels centred on the charge bar (ink y 18 to 268, middle 143), never above y 18. SPOT_Y[0] is only the fallback
    // without bounds. With two, the primary (slot 0) is at 8x with its
    // corner at (120, 76) and the Schoolbag's second active at 4x with its corner at (38, 10); the primary is drawn over the
    // second where they meet. Each spot is 0 (single), 1 (primary of two) or 2 (second of two).
    static final float[] SPOT_X = {86, 120, 38}, SPOT_Y = {60, 76, 10}, SPOT_Z = {10, 8, 4};
    // T71: the 3DS charge bar (bar3-*, a 32 x 64 cell whose empty bar's ink is x 12 to 21, y 4 to 55; the fill and overlays' ink
    // is x 12 to 19, y 4 to 53), placed by its ink's top-left corner. The single template's bar is at 5x, ink at (12, 18).
    // In the two template the bar's zoom follows its item's drawn height (the ink is 50 cells tall), its top level with the
    // item's drawn top: the primary's 10 points right of the item, the second's 15 points left of it (never left of x 4).
    // A bundle without bar3 keeps the PC bar (ui_chargebar, ink x 4 to 12, y 1 to 31 of a 16 x 32 frame).
    static final float BAR3_INK_X = 12, BAR3_INK_Y = 18, BAR_ZOOM = 5;
    // T80: in the two template the primary's corner is no longer (120, 76) but where its drawn pixels are TWO_CLEAR points clear of
    // the second's (Switch.primarySpot), worked out once for each pair of items.
    static final float TWO_CLEAR = 6;   // T81: measured between the charged outlines (one game pixel each: SPOT_Z[1] + SPOT_Z[2] points), charged or not
    private static final java.util.Map<String, float[]> PAIR_SPOTS = new java.util.HashMap<>();
    static final float BAR_GAP_RIGHT = 10, BAR_GAP_LEFT = 15, BAR_MIN_X = 4, BAR_INK_W = 9, BAR_INK_H = 50;
    static final int BAR3_CELL_INK_X = 12, BAR3_CELL_INK_Y = 4, BAR3_FILL_TOP = 4, BAR3_FILL_BOTTOM = 54;
    // the hearts are still the old header's (until the top-screen hearts ticket): where the old active and bar left them
    static final float HEARTS_X = 204, HEARTS_Y = 24;

    /** The bar's ink corner and zoom {inkX, inkY, zoom} for an active with drawn bounds b at the spot. */
    static float[] barAt(int[] b, int spot, float[] at) {
        if (spot == 0) return new float[]{BAR3_INK_X, BAR3_INK_Y, BAR_ZOOM};
        float z = SPOT_Z[spot], zoom = Math.max(1f, b[3] * z / BAR_INK_H);
        float x = spot == 1 ? at[0] + b[2] * z + BAR_GAP_RIGHT : Math.max(BAR_MIN_X, at[0] - BAR_GAP_LEFT - BAR_INK_W * zoom);
        return new float[]{x, at[1], zoom};
    }

    /**
     * The drawn corner {x, y} of a spot: for the primary of two (spot 1) the pair's (pairSpot); for the single (spot 0) the item's
     * drawn pixels (bounds b) centred on the charge bar, never above the bar's top; else the fixed one.
     */
    static float[] cornerAt(int spot, float[] pair, int[] b) {
        if (spot < 0) return null;
        if (spot == 1 && pair != null) return pair;
        if (spot == 0 && b != null) return new float[]{SPOT_X[0], Math.max(BAR3_INK_Y, BAR3_INK_Y + BAR_INK_H * BAR_ZOOM / 2 - b[3] * SPOT_Z[0] / 2)};
        return new float[]{SPOT_X[spot], SPOT_Y[spot]};
    }

    /** The drawn pixels of an active's picture (the "?" for a modded item) over its drawn bounds b, true where there is ink. */
    private static boolean[][] drawnMask(Painter p, int id, int[] b) {
        boolean pic = p.pictureBounds("items", id) != null;
        boolean[][] m = new boolean[b[3]][b[2]];
        for (int y = 0; y < b[3]; y++)
            for (int x = 0; x < b[2]; x++) m[y][x] = pic ? p.pictureOpaque("items", id, b[0] + x, b[1] + y) : p.regionOpaque("c_question", b[0] + x, b[1] + y);
        return m;
    }

    /** T80: the primary's corner when it is the first of the two held actives (ids) and the second the other: Switch.primarySpot, cached per pair. */
    public static float[] pairSpot(Painter p, int idPrimary, int idSecond) {
        String key = System.identityHashCode(p) + ":" + idPrimary + ":" + idSecond;
        float[] hit = PAIR_SPOTS.get(key);
        if (hit != null) return hit;
        long t0 = Timing.start();
        int[] bp = activeBounds(p, idPrimary), bs = activeBounds(p, idSecond);
        float[] r = Switch.primarySpot(drawnMask(p, idPrimary, bp), SPOT_Z[1], drawnMask(p, idSecond, bs), SPOT_Z[2], SPOT_X[2], SPOT_Y[2], SPOT_X[1], SPOT_Y[1], TWO_CLEAR, SPOT_Z[1] + SPOT_Z[2]);
        PAIR_SPOTS.put(key, r);
        Timing.done(t0, "Hud.pairSpot", idPrimary + "," + idSecond);
        return r;
    }

    /** The pose of an active's drawn art (bounds b) at the spot (or, with outside, the same height and size off the left edge). */
    static Switch.Pose spotPose(int[] b, int spot, float[] at, boolean outside) {
        float z = SPOT_Z[spot], x = outside ? -b[2] * z : at[0];
        return new Switch.Pose(x + b[2] * z / 2f, at[1] + b[3] * z / 2f, z, 0);
    }

    /** The 32 x 32 frame's top-left for an active drawn at the pose. */
    static float[] frame(Switch.Pose pose, int[] b) {
        return new float[]{pose.cx - (b[0] + b[2] / 2f) * pose.z, pose.cy - (b[1] + b[3] / 2f) * pose.z};
    }

    /** A charge bar to draw after the pickups: the active, its ink corner, zoom and opacity (T79: the bars fade). */
    private static final class BarJob {
        final Json.J active; final float inkX, inkY, zoom, alpha;
        BarJob(Json.J active, float[] at, float alpha) { this.active = active; inkX = at[0]; inkY = at[1]; zoom = at[2]; this.alpha = alpha; }
    }
    private final List<BarJob> activeBars = new ArrayList<>();

    /** The drawn bounds of an active's picture, or of the "?" for a modded item (its id has no picture). */
    private static int[] activeBounds(Painter p, int id) {
        int[] b = p.pictureBounds("items", id);
        if (b != null) return b;
        b = p.regionBounds("c_question");
        return b != null ? b : new int[]{0, 0, 32, 32};
    }

    /** An active's picture at the pose, white-outlined when it is fully charged; a modded item shows the "?". */
    private void activePicture(Json.J active, int[] b, Switch.Pose pose) {
        int id = active.get("id").integer();
        float[] f = frame(pose, b);
        if (p.pictureBounds("items", id) == null) { p.sprite("c_question", f[0], f[1], pose.z, 1f); return; }
        if (charged(active)) chargedOutline("items", id, f[0], f[1], pose.z, false);
        p.picture("items", id, f[0], f[1], pose.z, 1f, false);
    }

    /**
     * T79: the held actives, by how many are held: one is the primary of the single template, two the primary and the
     * second of the two template. When the count changes (or they swap), items slide and resize from their old spot to the
     * new: a new one in from the left edge, a dropped one out to it. Their bars fade out over the first half and in over the
     * second (queued for after the pickups, with the bar jobs).
     */
    private void actives(Json.J primary, Json.J bag, boolean hasActive, boolean hasBag) {
        Json.J[] cur = {hasActive ? primary : Json.J.NONE, hasBag ? bag : Json.J.NONE};
        int n = (hasActive ? 1 : 0) + (hasBag ? 1 : 0);
        float t = Switch.progress(now, ui.activeSwapAt);
        boolean moving = t < 1 && ui.activeSwapAt != Long.MIN_VALUE;
        String[] from = {ui.activeFrom0, ui.activeFrom1};
        Json.J[] old = {ui.activeOld0, ui.activeOld1};
        int nBefore = (from[0].isEmpty() ? 0 : 1) + (from[1].isEmpty() ? 0 : 1);
        if (moving && (nBefore == 0 || old[0] == null || old[1] == null)) moving = false;
        String[] keys = {hasActive ? String.valueOf(primary.get("id").integer()) : "", hasBag ? String.valueOf(bag.get("id").integer()) : ""};
        int[] src = moving ? TabMap.swapSources(from, keys) : new int[]{-1, -1};
        boolean[] claimed = new boolean[2];
        for (int i = 0; i < 2; i++) if (src[i] >= 0) claimed[src[i]] = true;
        // T80: the primary's corner for the pair held now and, while moving, for the pair held before
        float[] pairNow = n == 2 ? pairSpot(p, primary.get("id").integer(), bag.get("id").integer()) : null;
        float[] pairOld = moving && nBefore == 2 && old[0].exists() && old[1].exists() ? pairSpot(p, old[0].get("id").integer(), old[1].get("id").integer()) : null;
        // one entry per item drawn: the active, its bounds, from spot (-1 coming in), to spot (-1 leaving), the active as it was, and the corners it moves from and to
        java.util.ArrayList<Object[]> items = new java.util.ArrayList<>();
        for (int i = 0; i < 2; i++) {
            if (cur[i] == Json.J.NONE || !cur[i].exists()) continue;
            int to = n == 1 ? 0 : 1 + i;
            int fromSpot = !moving ? to : src[i] < 0 ? -1 : (nBefore == 1 ? 0 : 1 + src[i]);
            items.add(new Object[]{cur[i], activeBounds(p, cur[i].get("id").integer()), fromSpot, to, moving && src[i] >= 0 ? old[src[i]] : cur[i], cornerAt(fromSpot, pairOld != null && moving ? pairOld : pairNow, moving && src[i] >= 0 ? activeBounds(p, old[src[i]].get("id").integer()) : activeBounds(p, cur[i].get("id").integer())), cornerAt(to, pairNow, activeBounds(p, cur[i].get("id").integer()))});
        }
        if (moving)
            for (int j = 0; j < 2; j++) {
                if (claimed[j] || from[j].isEmpty() || old[j] == null || !old[j].exists()) continue;
                items.add(new Object[]{old[j], activeBounds(p, old[j].get("id").integer()), nBefore == 1 ? 0 : 1 + j, -1, old[j], cornerAt(nBefore == 1 ? 0 : 1 + j, pairOld, activeBounds(p, old[j].get("id").integer())), cornerAt(nBefore == 1 ? 0 : 1 + j, pairOld, activeBounds(p, old[j].get("id").integer()))});
            }
        // the smaller is drawn first, so the bigger covers it where they meet
        java.util.List<Object[]> drawn = new java.util.ArrayList<>();
        for (Object[] it : items) {
            int[] b = (int[]) it[1];
            int fs = (Integer) it[2], ts = (Integer) it[3];
            float[] fromAt = (float[]) it[5], toAt = (float[]) it[6];
            Switch.Pose to = spotPose(b, ts < 0 ? fs : ts, ts < 0 ? fromAt : toAt, ts < 0), fromPose = fs < 0 ? spotPose(b, ts, toAt, true) : spotPose(b, fs, fromAt, false);
            Switch.Pose pose = moving ? Switch.at(fromPose, to, false, t) : to;
            drawn.add(new Object[]{it[0], b, pose, fs, ts, it[4], fromAt, toAt});
        }
        drawn.sort((x, y) -> Float.compare(((Switch.Pose) x[2]).z, ((Switch.Pose) y[2]).z));
        for (Object[] it : drawn) activePicture((Json.J) it[0], (int[]) it[1], (Switch.Pose) it[2]);
        for (Object[] it : drawn) {
            int[] b = (int[]) it[1];
            int fs = (Integer) it[3], ts = (Integer) it[4];
            float[] fromAt = (float[]) it[6], toAt = (float[]) it[7];
            if (!moving) { if (ts >= 0) activeBars.add(new BarJob((Json.J) it[0], barAt(b, ts, toAt), 1f)); continue; }
            if (fs == ts && java.util.Arrays.equals(fromAt, toAt)) { if (ts >= 0) activeBars.add(new BarJob((Json.J) it[0], barAt(b, ts, toAt), 1f)); continue; }
            if (fs >= 0 && t < 0.5f) activeBars.add(new BarJob((Json.J) it[5], barAt(b, fs, fromAt), 1 - 2 * t));
            if (ts >= 0 && t > 0.5f) activeBars.add(new BarJob((Json.J) it[0], barAt(b, ts, toAt), 2 * t - 1));
        }
        if (moving) ui.wake(now + 16);
    }

    /** An active that takes charges and has them all: the game outlines it in white. */
    static boolean charged(Json.J active) {
        int max = active.get("maxCharge").integer();
        return max > 0 && active.get("charge").integer() >= max;
    }

    /**
     * The game's white outline round a fully charged active: the picture in white a game
     * pixel out in every direction, under the picture itself (drawn next).
     */
    private void chargedOutline(String kind, int id, float x, float y, float zoom, boolean trim) {
        for (int dy = -1; dy <= 1; dy++)
            for (int dx = -1; dx <= 1; dx++)
                if (dx != 0 || dy != 0) p.silhouette(kind, id, x + dx * zoom, y + dy * zoom, zoom, Style.WHITE, trim);
    }

    /** Added to the green fill to make The Battery's gold: red on top of the shading. */

    /**
     * The charge bar filled to charge / maxCharge, with its notches: the 3DS bar (bar3-*) with its ink's top-left corner at
     * (inkX, inkY) when the bundle has it, otherwise the PC bar (ui_chargebar) with its 16 x 32 frame at (x, y).
     */
    void charge(Json.J active, float x, float y, float zoom, float inkX, float inkY, float zoomInk, float alpha) {
        int max = active.get("maxCharge").integer();
        if (max <= 0) return;
        int cur = Math.min(max, active.get("charge").integer());
        boolean bar3 = p.size("bar3-Empty") != null;
        String pre = bar3 ? "bar3-" : "bar-Bar";
        int fw = bar3 ? 32 : 16, fh = bar3 ? 64 : 32;
        int top = bar3 ? BAR3_FILL_TOP : 3, bot = bar3 ? BAR3_FILL_BOTTOM : 29;
        if (bar3) { x = inkX - BAR3_CELL_INK_X * zoomInk; y = inkY - BAR3_CELL_INK_Y * zoomInk; zoom = zoomInk; }
        else { x = inkX - 4 * zoomInk; y = inkY - zoomInk; zoom = zoomInk; }
        p.sprite(pre + "Empty", x, y, zoom, alpha);
        int cut = bot - Math.round((bot - top) * (float) cur / max);
        if (cur > 0) p.spritePart(pre + "Full", 0, cut, fw, fh - cut, x, y + cut * zoom, zoom, alpha);
        // The Battery's extra charge: a second fill over the first, from the bottom up, in gold
        int extra = Math.min(max, active.get("battery").integer());
        if (extra > 0 && cur >= max) {
            int cutB = bot - Math.round((bot - top) * (float) extra / max);
            p.spritePartAdd(pre + "Full", 0, cutB, fw, fh - cutB, x, y + cutB * zoom, zoom, alpha, Style.BATTERY_ADD);
        }
        if (p.size(pre + "Overlay" + max) != null) p.sprite(pre + "Overlay" + max, x, y, zoom, alpha);
    }

    /**
     * The header's one line, right-aligned: the curses (the game's icons) and the
     * mirror world, then the floor's name (or Greed's mode in its place), then
     * the clock (or Greed's wave). The name is cut short before it reaches left.
     */
    private void headerRight(Json.J s, float left) {
        Json.J run = s.get("run"), floor = s.get("floor");
        int difficulty = run.get("difficulty").integer();
        boolean greed = difficulty >= 2;
        List<Object[]> items = new ArrayList<>();
        // on a challenge, its goal first: the icon the game shows for it (Mom's heel, Mom's Heart, Satan...)
        String goal = GameData.challengeGoal(p, run.get("challenge").integer());
        if (goal != null) items.add(new Object[]{"icon", goal, "tap"}); // tap: the challenge's name and goal, in the strip
        int curses = floor.get("curses").integer();
        for (int i = 0; i < 8; i++)
            if ((curses & (1 << i)) != 0 && p.size("curse_" + (i + 1)) != null) items.add(new Object[]{"icon", "curse_" + (i + 1), i}); // tap: the curse's name, in the strip
        if (s.get("map").get("mirrored").bool()) items.add(new Object[]{"icon3", "i-mirrorroom"});
        if (greed) {
            int wave = floor.get("greedWave").integer(), waves = floor.get("greedWaves").integer();
            items.add(new Object[]{"text", difficulty == 3 ? "Greedier!" : "Greed Mode", g.greed});
            items.add(new Object[]{"sprite", "lvl_greed", 4f, -12f});
            items.add(new Object[]{"num", "Wave " + wave + "/" + waves});
        } else {
            // T60: no floor title, and the clock is on the sheet (clockOnSheet)
        }
        flexRight(W - 24, 18, left, items.toArray(new Object[0][]), 14);
    }

    /**
     * A right-aligned row of the header's pieces, vertically centred in the line,
     * like the mock-up's flex rows. Kinds: text (hand lettering), num (numbers),
     * sprite (with left and right margins), icon (2x), icon3 (3x). If the row
     * would reach past left, its text is cut short to fit.
     */
    private void flexRight(float right, float top, float left, Object[][] items, float gap) {
        float[] widths = new float[items.length];
        float total = 0;
        for (int i = 0; i < items.length; i++) {
            Object[] it = items[i];
            switch ((String) it[0]) {
                case "text": widths[i] = p.width(Face.SMALL, LINE, (String) it[1]); break;
                case "num": widths[i] = p.width(Face.NUMBER, 39, (String) it[1]); break;
                case "sprite": widths[i] = spriteW((String) it[1], 2) + (Float) it[2] + (Float) it[3]; break;
                case "icon": widths[i] = spriteW((String) it[1], 2); break;
                case "icon3": widths[i] = spriteW((String) it[1], 3) - 14; break;
            }
            total += widths[i] + (i > 0 ? gap : 0);
        }
        for (int i = 0; i < items.length && total > right - left; i++) {
            if (!"text".equals(items[i][0])) continue;
            float room = widths[i] - (total - (right - left));
            String cut = room > 40 ? fit(Face.SMALL, LINE, (String) items[i][1], room) : "";
            items[i] = items[i].clone();
            items[i][1] = cut;
            total -= widths[i] - p.width(Face.SMALL, LINE, cut);
            widths[i] = p.width(Face.SMALL, LINE, cut);
        }
        float x = right - total;
        for (int i = 0; i < items.length; i++) {
            Object[] it = items[i];
            switch ((String) it[0]) {
                case "text":
                    outlined(Face.SMALL, LINE, LINE, (String) it[1], x, top, it.length > 2 ? (Integer) it[2] : g.line, 3);
                    break;
                case "num":
                    outlined(Face.NUMBER, 39, 39, (String) it[1], x, top + (LINE - 39) / 2f, g.line, 3);
                    break;
                case "sprite":
                    p.sprite((String) it[1], x + (Float) it[2], top + (LINE - spriteH((String) it[1], 2)) / 2f, 2, 1f);
                    break;
                case "icon":
                    p.sprite((String) it[1], x, top + (LINE - spriteH((String) it[1], 2)) / 2f, 2, 1f);
                    // the challenge's icon: tap for its name and goal (a thumb's height, up to the gap each side)
                    if (it.length > 2) {
                        float hx = x - gap / 2f, hw = widths[i] + gap;
                        final Object what = it[2];
                        if (what instanceof Integer) {   // a curse's icon
                            final int curse = (Integer) what;
                            ui.hit(hx, 4, hw, 74, () -> { if (ui.curseInfo == curse) ui.closeInfo(); else ui.openCurseInfo(curse); });
                        } else {
                            ui.hit(hx, 4, hw, 74, () -> { if (ui.challengeInfo) ui.closeInfo(); else ui.openChallengeInfo(); });
                        }
                    }
                    break;
                case "icon3":
                    p.sprite((String) it[1], x - 8, top + (LINE - spriteH((String) it[1], 3)) / 2f, 3, 1f);
                    break;
            }
            x += widths[i] + gap;
        }
    }

    /** The run's time, centred across the sheet at its bottom (T60). Greed Mode shows its wave in the header instead. */
    private void clockOnSheet(Json.J s) {
        // T122: the time line's long-press area (the whole width of the sheet), also where the clock is not drawn; with the testing page open TabData sets its own
        if (!ui.dataOpen) ui.timeArea = TIME_AREA;
        if (s.get("run").get("difficulty").integer() >= 2 || infoUp && "map".equals(ui.tab)) return;   // the info line takes the clock's place on the Map
        String t = "Time: " + clock(s.get("run").get("timeFrames").lng());
        // T76: "Time: HH:MM:SS" in the game's Team Meat 12 bitmap font at 4x, white glyphs tinted to the clock's ink, centred on the sheet by its advances (as the mock-up)
        BitmapFont cf = clockFont();
        if (cf != null && cf.has(t)) {
            int z = ui.dataOpen ? 3 : CLOCK_ZOOM;   // T122: smaller, at the left of the testing page's bar
            float cx = ui.dataOpen ? TabData.X0 : (SHEET_LEFT + SHEET_RIGHT) / 2f - cf.width(t, z, 0) / 2f;
            cf.draw(p, t, cx, ui.dataOpen ? TabData.BAR_TOP + 14 : CLOCK_BM_TOP, z, 0, 1f, Style.CLOCK_INK & 0xFFFFFF);
            return;
        }
        // a bundle without clockfont (an old one): the Team Meat 16 face, which comes within 3 points of the bitmap font's ink box (T71)
        float tw = p.width(Face.SMALL, CLOCK_SIZE, t);
        text(Face.SMALL, CLOCK_SIZE, CLOCK_SIZE, t, ui.dataOpen ? TabData.X0 : (SHEET_LEFT + SHEET_RIGHT) / 2f - tw / 2f, ui.dataOpen ? TabData.BAR_TOP : CLOCK_TOP, Style.CLOCK_INK);
    }

    // the clock's top: on the sheet's bare paper under the map area (which ends at 910)
    static final float CLOCK_TOP = 942, CLOCK_SIZE = 77;
    // the bitmap clock: its line's top (the mock-up's parchment bottom less 112) and zoom
    static final float CLOCK_BM_TOP = 942;
    static final int CLOCK_ZOOM = 4;
    static final float[] TIME_AREA = {SHEET_LEFT, CLOCK_BM_TOP - 16, SHEET_RIGHT - SHEET_LEFT, 80};   // T122: the long-press area, x y w h

    /** The game's Team Meat 12 font from the bundle, read once; null if the bundle has none (an old one). */
    BitmapFont clockFont() {
        if (!ui.clockFontTried) {
            ui.clockFontTried = true;
            ui.clockFont = BitmapFont.parse(p.bytes("data/clockfont.fnt"), "clockfont");
        }
        return ui.clockFont;
    }

    static String clock(long frames) {
        long secs = frames / 30;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", secs / 3600, (secs / 60) % 60, secs % 60);
    }

    // ---- Jacob & Esau: the header's two rows and the stats in two columns ----

    // A row per twin in the header's left part, where anyone else's active and hearts go (the mod
    // draws those up top for the twins): his head, his trinkets at 3x, his pocket items (the next
    // dimmed, to the left of the one in use, as on the Map strip) and the first one's name.
    static final float ROW_Y = 47, ROW_STEP = 85, ROW_HEAD_X = 22, ROW_TRINKET_X = 94;
    // how far a row's name may reach: the second row stops short of the tabs, the first of the floor's line
    static final float ROW_END_1 = 640, ROW_END_2 = 600;
    static final float HEAD_ZOOM = 2;

    private void headerTwins(Json.J s) {
        float left = 0;
        for (int k = 0; k < 2; k++) {
            float end = twinRow(twins[k], k == 0 ? "head_jacob" : "head_esau", ROW_Y + k * ROW_STEP, k == 0 ? ROW_END_1 : ROW_END_2);
            if (k == 0) left = end;
        }
        // the floor's line stops short of the first row
        headerRight(s, left + 24);
    }

    /** One twin's row, centred on cy, its name reaching no further than reach; returns where it ends. */
    private float twinRow(Json.J player, String head, float cy, float reach) {
        int[] hs = p.size(head);
        float hw = hs == null ? 0 : hs[0] * HEAD_ZOOM, hh = hs == null ? 0 : hs[1] * HEAD_ZOOM;
        if (hs != null) p.sprite(head, ROW_HEAD_X, cy - hh / 2f, HEAD_ZOOM, 1f);
        float x = ROW_TRINKET_X, end = ROW_HEAD_X + hw;
        for (Json.J t : player.get("trinkets").items()) {
            int id = t.get("id").integer();
            int[] b = p.pictureBounds("trinkets", id);
            float pw = b == null ? 96 : Math.min(96, b[2] * 3), ph = b == null ? 96 : Math.min(78, b[3] * 3);
            item("trinkets", id, x, cy - ph / 2f, pw, ph, 3, 1f, false);
            x += pw + 16;
            end = x - 16;
        }
        List<Json.J> pockets = player.get("pockets").items();
        if (!pockets.isEmpty()) {
            if (!pockets.isEmpty() && (!player.get("trinkets").items().isEmpty())) x += 8;
            // the next one dimmed on the left, the one in use beside it
            if (pockets.size() > 1) {
                TabMap.pocket(this, pockets.get(1), x, cy, TabMap.DIM);
                x += 48 + 8;
            }
            TabMap.pocket(this, pockets.get(0), x, cy, 1f);
            x += 48 + 16;
            end = x - 16;
            String name = TabMap.pocketName(this, player, pockets.get(0));
            float room = reach - x, size = 64;
            // as big as fits (64, or 48 or 32 for a long name: the font's grid, T39), cut short past that
            for (float sz : new float[]{64, 48, 32}) {
                size = sz;
                if (p.width(Face.SMALL, sz, name) <= room) break;
            }
            if (!name.isEmpty() && room > 40) {
                String cut = fit(Face.SMALL, size, name, room);
                outlined(Face.SMALL, size, size, cut, x, cy - size / 2f, g.main, 3);
                end = x + p.width(Face.SMALL, size, cut);
            }
        }
        return end;
    }

    // ---- trinkets and the chances stack (T63) ----

    /**
     * The trinkets (the twins' are in their header rows) and, above the highest, the stats stack (T63, T124). The stack rests on
     * the room's bottom and its rows close up to fit under top (the pickups' end); it slides when either changes.
     */
    private void trinketsAndChances(Json.J s, Json.J player, float top) {
        java.util.List<Integer> ids = new ArrayList<>();
        if (twins == null) for (Json.J t : player.get("trinkets").items()) ids.add(t.get("id").integer());
        Trinkets.Layout l = Trinkets.layout(p, ids);
        Trinkets.draw(p, l);
        float target = Chances.target(l.top, l.primary != null);
        float bottom = ui.chanceSlide.at(target, now);
        if (ui.chanceSlide.moving(now)) ui.wake(now + 16);
        Chances.track(this, s);
        int n = ui.stats.size();
        if (n == 0) return;
        float want = Chances.pitch(top, target, n);
        float pitch = ui.pitchSlide.at(want, now);
        if (ui.pitchSlide.moving(now)) ui.wake(now + 16);
        Chances.draw(this, s, bottom, pitch, want);
    }

    // ---- pickups (T62) ----

    // The counters under the active item, in the game's pickup font at 6x with every digit in a 6-font-pixel cell, and the
    // 3DS pickup icons at 4x (T71). Rows are PK_STEP (14 art px at 4.5x) apart; a row's centre is its digits' middle. The coin and
    // key icons sit 5 points below that centre, the bomb's 6 points further left (so it has a gap before its number).
    static final float PK_X = 28, PK_Y0 = 388, PK_STEP = 63, PK_GAP = 16, PK_ICON_CX = 24;   // the icon's middle, from PK_X
    static final int PK_FONT_ZOOM = 6, PK_CELL = 6;
    static final float PK_ICON_DY = 5;
    /** Dec 18: the 3DS icons at 3x (they were 4x and the bomb touched its digits). Cells' top-left: x from the screen's left edge, y from the row's middle,
     *  so the drawn pixels sit clear of the digits (which start at 92): the coin ends 12 and the bomb 11 points before them, the key 15, and the coin and key are centred on the digits' height. */
    static final float PK3_ZOOM = 3f, PK3_GOLDBOMB_ZOOM = 3.5f, PK3_GIGA_ZOOM = 2.75f;
    static final java.util.Map<String, float[]> PK3_AT = new java.util.HashMap<>();
    static {
        PK3_AT.put("pk3_coin", new float[]{8, -55});
        PK3_AT.put("pk3_bomb", new float[]{6, -54});
        PK3_AT.put("pk3_key", new float[]{5, -52});
        PK3_AT.put("pk3_goldkey", new float[]{5, -52});
        // the PC art's poop and hearts, redrawn at the 3DS icons' size with their outline (tools/artbundle/cut_pickups3ds.py add_thin): the cell's middle at the
        // icons' middle (52 from the left, the row's middle), the poop 3 right and 4 up (Sean, Dec 18)
        PK3_AT.put("pk3_soul", new float[]{4, -48});
        PK3_AT.put("pk3_blood", new float[]{4, -48});
        PK3_AT.put("pk3_poop", new float[]{7, -52});
        // the golden bomb and giga bomb the same way (Sean, Dec 18), but their zooms are their own: the golden bomb's ink is only 16 art pixels wide (3.5x makes it the 3DS
        // bomb's size), the giga bomb's 24 (2.75x keeps it clear of its number). Their middles: golden bomb 50 from the left and 7 up, giga bomb 50 and 5 up.
        PK3_AT.put("pk3_goldbomb", new float[]{-9.5f, -63});
        PK3_AT.put("pk3_giga", new float[]{3.25f, -52});
    }

    /** The game's pickup font from the bundle, read once; null if the bundle has none (an old one). */
    BitmapFont pickupFont() {
        if (!ui.pickupFontTried) {
            ui.pickupFontTried = true;
            ui.pickupFont = BitmapFont.parse(p.bytes("data/pickupfont.fnt"), "pickupfont");
        }
        return ui.pickupFont;
    }

    /** Draws the counters and returns where the room under them begins (the stats stack's highest point). */
    private float pickups(Json.J player) {
        Json.J pk = player.get("pickups");
        int type = player.get("type").integer();
        List<Object[]> rows = new ArrayList<>(); // {sprite, text, dx, dy, zoom}
        float none = 0;
        rows.add(new Object[]{"pk3_coin", two(pk.get("coins").integer()), none, PK_ICON_DY, PK3_ZOOM});
        if (type == 25) rows.add(new Object[]{"pk3_poop", two(pk.get("poopMana").integer()), none, none, PK3_ZOOM});   // Tainted ???
        else if (pk.get("gigaBombs").integer() > 0) rows.add(new Object[]{"pk3_giga", two(pk.get("gigaBombs").integer()), none, none, PK3_GIGA_ZOOM});
        else rows.add(new Object[]{pk.get("goldenBomb").bool() ? "pk3_goldbomb" : "pk3_bomb", two(pk.get("bombs").integer()), none, none, pk.get("goldenBomb").bool() ? PK3_GOLDBOMB_ZOOM : PK3_ZOOM});
        rows.add(new Object[]{pk.get("goldenKey").bool() ? "pk3_goldkey" : "pk3_key", two(pk.get("keys").integer()), none, PK_ICON_DY, PK3_ZOOM});
        // the game sends both charges for everyone; only the Bethanys use them
        if (type == 18) rows.add(new Object[]{"pk3_soul", two(pk.get("soulCharge").integer()), none, none, PK3_ZOOM});
        if (type == 36) rows.add(new Object[]{"pk3_blood", two(pk.get("bloodCharge").integer()), none, none, PK3_ZOOM});
        BitmapFont f = pickupFont();
        float last = PK_Y0;
        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            float cy = PK_Y0 + i * PK_STEP;
            last = cy;
            // the 3DS sheet's 32 x 32 cells at PK3_ZOOM sit where PK3_AT puts them (the cell's top-left from the screen's left edge
            // and from the row's middle); the PC art's 16 x 16 at 5x is centred on its cell's middle
            int[] sz = p.size((String) r[0]);
            float z = (Float) r[4], iw = (sz == null ? 16 : sz[0]) * z, ih = (sz == null ? 16 : sz[1]) * z;
            float[] at3 = PK3_AT.get(r[0]);
            if (at3 != null) p.sprite((String) r[0], at3[0], cy + at3[1], z, 1f);
            else p.sprite((String) r[0], PK_X + PK_ICON_CX - iw / 2f + (Float) r[2], cy + (Float) r[3] - ih / 2f, z, 1f);
            float nx = PK_X + 2 * PK_ICON_CX + PK_GAP;
            if (f != null) f.draw(p, (String) r[1], nx, cy - f.digitMidY(PK_FONT_ZOOM), PK_FONT_ZOOM, PK_CELL, 1f);
            else outlined(Face.NUMBER, 52, 52, (String) r[1], nx, cy - 26, g.main, 4);   // a bundle without the font
        }
        if (type == 25 && player.has("poops")) {
            Json.J q = player.get("poops").get("queue");
            int have = pk.get("poopMana").integer();
            String[] names = {"", "poop", "corny", "burning", "stone", "stinky", "black", "holy", "liquid", "fart", "bomb", "diarrhea"};
            float qx = PK_X, qy = last + 48;
            p.sprite("pb-frame-ink", qx, qy, 2, 1f);
            int first = q.at(0).integer();
            if (first > 0 && first < names.length) p.sprite("pb-" + names[first], qx, qy, 2, have >= 1 ? 1f : 0.4f);
            for (int i = 1; i < 3; i++) {
                int k = q.at(i).integer();
                if (k > 0 && k < names.length) p.sprite("pb-" + names[k], qx + 48 + (i - 1) * 32, qy + 8, 2, i + 1 > have ? 0.4f : 1f);
            }
            return last + Chances.UNDER_QUEUE;
        }
        return last + Chances.UNDER_PICKUPS;
    }

    // ---- the right column (T64): pocket items, tab icons, draw and erase icons ----

    // the strip right of the parchment (x 1080 to 1240, centre 1160)
    static final float COL_CX = 1160, COL_RIGHT = W - 22;
    // pocket items: the primary at 9x, 22 in from the top and right; its title 26 over the card's left edge
    static final int POCKET_ZOOM = 9, POCKET2_ZOOM = 4;
    static final float POCKET_TOP = 22, POCKET_TITLE_OVER = 26, POCKET_TITLE_LEFT = 12, POCKET_TITLE_SIZE = 44;   // the size is for the TTF fallback
    static final int POCKET_TITLE_ZOOM = 5;
    static final float TITLE_MID_Y = 63;   // T71: the line the title's digits centre on (ink y 41 to 85 with the pickup font at 5x, as the mock-up)
    // T78/T91: the secondary starts as the mock-up's _tuck(): 3 px of clear space between the two drawn pixel masks, TUCK_DX right (0: the ink right-aligned);
    // then it follows the T80 rule (Switch.secondarySpot) with POCKET_CLEAR points between the two drawn masks (E in the Dec 18 mock-ups)
    static final float POCKET2_TILT = -30, TUCK_DX = 0;
    static final int TUCK_GAP = 3;
    static final float POCKET_CLEAR = 14;
    // tab icons at 5x (the game's 32 x 32 frame is 160), 140 apart, the last ending above the draw and erase icons
    static final int TAB_ZOOM = 5;
    static final float TAB_STEP = 140, TAB_Y0 = 602, TAB_DIM = 0.62f;   // T71: the centres of the icons' drawn pixels
    // draw and erase icons (16 x 16 art) at 5x, side by side at the bottom right
    static final int DRAW_ZOOM = 5;
    static final float DRAW_Y = 986, DRAW_RIGHT_MARGIN = 12;
    /** The eraser's and the pencil's left edges (the hit boxes' too). */
    static final float ERASER_LEFT = W - DRAW_RIGHT_MARGIN - 16 * DRAW_ZOOM, PENCIL_LEFT = ERASER_LEFT - 4 - 16 * DRAW_ZOOM;

    /** What a pocket item draws as: {left offset, top offset, width, height} in its 9x or 4x box. */
    private float[] pocketBox(Json.J it, int zoom) {
        Switch.Art a = Switch.art(p, it, zoom);
        return a == null ? new float[]{0, 0, 16 * zoom, 24 * zoom} : new float[]{a.dx, a.dy, a.w, a.h};
    }

    /** The pose of a pocket item's drawn art in the primary's place (0) or the tilted secondary's (1); primary: the primary's art at 9x. */
    static Switch.Pose pocketPose(Painter p, Switch.Art art, int place, Switch.Art primary) {
        if (place == 0) return new Switch.Pose(COL_RIGHT - art.w / 2f, POCKET_TOP + art.h / 2f, art.z, 0);
        float[] c = Switch.tuck(p, primary, art, COL_RIGHT, POCKET_TOP, POCKET2_TILT, TUCK_GAP, TUCK_DX, POCKET_CLEAR);
        return new Switch.Pose(c[0], c[1], art.z, POCKET2_TILT);
    }

    /** The primary pocket item at 9x with its title, and the secondary tilted under it. Not for the twins (their rows are in the header). */
    private void pocketColumn(Json.J player) {
        List<Json.J> pk = player.get("pockets").items();
        if (pk.isEmpty()) return;   // empty: nothing drawn (T50 has not decided)
        Json.J first = pk.get(0);
        float t = Switch.progress(now, ui.pocketSwapAt);
        if (t < 1 && switchPockets(pk, t)) {
            ui.wake(now + 16);
            // T71: the title cross-fades with the switch: the old primary's name fades out over the first 45%, the new one in from 55%
            Json.J old = null;
            if (pk.size() > 1) {
                int[] src = TabMap.swapSources(new String[]{ui.swapFrom0, ui.swapFrom1}, new String[]{TabMap.pocketKey(pk.get(0)), TabMap.pocketKey(pk.get(1))});
                for (int i = 0; i < 2; i++) if (src[i] == 0) old = pk.get(i);
            }
            if (old == first) { pocketTitle(player, first, 1f); return; }
            if (old != null) pocketTitle(player, old, 1f - Math.min(1f, t * 2.2f));
            pocketTitle(player, first, Math.max(0f, (t - 0.55f) * 2.2f));
            return;
        } else {
            drawPocketsAtRest(pk);
        }
        pocketTitle(player, first, 1f);
    }

    private void drawPocketsAtRest(List<Json.J> pk) {
        Json.J first = pk.get(0);
        float[] pb = pocketBox(first, POCKET_ZOOM);
        float left = COL_RIGHT - pb[2];               // the drawn part's left edge
        if (pk.size() > 1) {
            // behind the primary: tilted 30 degrees left, tucked under it as the mock-up does (Switch.tuck)
            Json.J second = pk.get(1);
            float[] sb = pocketBox(second, POCKET2_ZOOM);
            Switch.Art pa = Switch.art(p, first, POCKET_ZOOM), sa = Switch.art(p, second, POCKET2_ZOOM);
            float[] c = pa != null && sa != null ? Switch.tuck(p, pa, sa, COL_RIGHT, POCKET_TOP, POCKET2_TILT, TUCK_GAP, TUCK_DX, POCKET_CLEAR) : new float[]{COL_RIGHT - sb[2] / 2f, POCKET_TOP + pb[3]};
            float cx = c[0], cy = c[1];
            if (pa != null && sa != null) {
                Switch.drawTilted(p, sa, POCKET2_TILT, cx, cy, 1f);   // rotated at 1x, nearest, then drawn at 4x: the mock-up's shape
            } else {
                float bx = cx - sb[2] / 2f - sb[0], by = cy - sb[3] / 2f - sb[1];   // the 4x box's top-left
                p.save();
                p.rotate(POCKET2_TILT, cx, cy);
                TabMap.pocket(this, second, bx, by + 12 * POCKET2_ZOOM, 1f, POCKET2_ZOOM);
                p.restore();
            }
        }
        TabMap.pocket(this, first, left - pb[0], POCKET_TOP - pb[1] + 12 * POCKET_ZOOM, 1f, POCKET_ZOOM);
    }

    /**
     * The two pocket items changing places (T66): each slides to the other's place, its size and tilt going between 9x
     * upright and 4x tilted; two cards changing places flip instead, everything else slides (Switch.flips); an item that wasn't showing fades in. False when a
     * picture is missing.
     */
    private boolean switchPockets(List<Json.J> pk, float t) {
        int n = Math.min(2, pk.size());
        Switch.Art[] art = new Switch.Art[2];
        String[] keys = {"", ""};
        boolean[] card = new boolean[2];
        for (int i = 0; i < n; i++) {
            art[i] = Switch.art(p, pk.get(i), i == 0 ? POCKET_ZOOM : POCKET2_ZOOM);
            if (art[i] == null) return false;
            keys[i] = TabMap.pocketKey(pk.get(i));
            card[i] = Switch.isCard(pk.get(i).get("kind").str(), pk.get(i).get("id").integer());
        }
        int[] src = TabMap.swapSources(new String[]{ui.swapFrom0, ui.swapFrom1}, keys);
        boolean[] flip = Switch.flips(card, src);
        Switch.Pose[] pose = new Switch.Pose[2];
        float[] ws = new float[2], alpha = new float[2];
        Switch.Art[] shown = new Switch.Art[2];
        for (int i = 0; i < n; i++) {
            shown[i] = art[i];
            Switch.Pose to = pocketPose(p, art[i], i, art[0]);
            Switch.Pose from = to;
            if (src[i] >= 0) {
                // where it was: its place before, the primary then being whatever now sits at the back (or this item itself)
                Switch.Art at = Switch.art(p, pk.get(i), src[i] == 0 ? POCKET_ZOOM : POCKET2_ZOOM);
                Switch.Art oldPrimary = src[1 - i] == 0 && art[1 - i] != null ? Switch.art(p, pk.get(1 - i), POCKET_ZOOM) : Switch.art(p, pk.get(i), POCKET_ZOOM);
                if (at != null && oldPrimary != null) from = pocketPose(p, at, src[i], oldPrimary);
            }
            pose[i] = Switch.at(from, to, flip[i], t);
            ws[i] = Switch.widthScale(flip[i], t);
            alpha[i] = Switch.alpha(src[i] >= 0, t);
        }
        int[] order = n == 2 && pose[1].z > pose[0].z ? new int[]{0, 1} : new int[]{1, 0}; // the bigger on top
        for (int k = 0; k < 2; k++) {
            int i = order[k];
            if (i >= n) continue;
            // the secondary at rest (4x, tilted): the stepped shape the static layout draws (within 1.5 degrees and 0.15 zoom of it), so the last frame does not jump; before that, the smooth turn
            if (Math.abs(pose[i].tilt - POCKET2_TILT) < 1.5f && Math.abs(pose[i].z - POCKET2_ZOOM) < 0.15f && ws[i] >= 0.999f) Switch.drawTilted(p, shown[i], POCKET2_TILT, pose[i].cx, pose[i].cy, alpha[i]);
            else Switch.draw(p, shown[i].region, shown[i].sx, shown[i].sy, shown[i].sw, shown[i].sh, pose[i], ws[i], alpha[i]);
        }
        return true;
    }

    private void pocketTitle(Json.J player, Json.J first, float alpha) {
        if (alpha <= 0.02f) return;
        float[] pb = pocketBox(first, POCKET_ZOOM);
        float left = COL_RIGHT - pb[2];
        // the title in the game's pickup font at 5x, right-aligned, its middle between the screen's top and the parchment's
        String name = TabMap.pocketName(this, player, first);
        float right = left + POCKET_TITLE_OVER;
        BitmapFont f = pickupFont();
        if (f != null && f.has(name)) {
            int z = POCKET_TITLE_ZOOM;
            float room = right - POCKET_TITLE_LEFT;
            name = f.fit(name, z, room);
            f.draw(p, name, right - f.inkWidth(name, z), TITLE_MID_Y - f.digitMidY(z), z, 0, alpha);
            return;
        }
        // a language the font has no letters for (Japanese, Korean, Chinese): the TTF as before
        float size = POCKET_TITLE_SIZE;
        while (size > 24 && p.width(Face.NUMBER, size, name) > right - POCKET_TITLE_LEFT) size -= 4;
        name = fit(Face.NUMBER, size, name, right - POCKET_TITLE_LEFT);
        float tx = right - p.width(Face.NUMBER, size, name);
        outlined(Face.NUMBER, size, size, name, tx, SHEET_TOP / 2f - size / 2f, Style.HUD_TEXT, 4);
    }


    // T96: the passive run icons (PassiveIcons): from the pocket items' drawn bottom plus a gap to y 525 playing, to the Gamekid's top paused
    // the gap: two cards end (ink) at y 286, and the Dec 18 mock-up (P3) starts the icons at y 320, so 34 (not a free pick: it keeps the paused band 3x for 2 or 3 icons, 2x for 4)
    static final float PASSIVE_GAP = 34, PASSIVE_GAP_MIN = 20, PASSIVE_BOTTOM = 525, PASSIVE_TOP_NONE = 320;
    static final int PASSIVE_PAUSED_MAX_ZOOM = 3;   // the paused band's icons are 3x at most (the picked mock-up: 3x for 1 to 3 icons, 2x for 4 to 10)
    // PASSIVE_TOP_NONE: the twins' header, and the fallback when a card's art is missing. T118: with no pocket item the area top is the one-card top
    // (the reserved slot; one item keeps it unless its ink is within PASSIVE_GAP_MIN of it), so the icons never move when the first item arrives or is used; only a second item moves them (the one place they ease).
    static final Json.J POCKET_REF = Json.parse("{\"slot\":0,\"kind\":\"card\",\"id\":13}");   // any ordinary card: the reserved slot's size

    /** T96: the drawn bottom of the pocket items (the secondary's tilted ink, as drawn) plus the gap: where the passive icon area starts.
     *  T118: with none (or one small item) the reserved one-card bottom is used, so one item or none sit at the same top. */
    static float passiveTop(Painter p, List<Json.J> pk, boolean twins) {
        if (twins) return PASSIVE_TOP_NONE;
        Switch.Art ref = Switch.art(p, POCKET_REF, POCKET_ZOOM);
        if (pk.isEmpty()) return ref == null ? PASSIVE_TOP_NONE : POCKET_TOP + ref.h + PASSIVE_GAP;
        Switch.Art pa = Switch.art(p, pk.get(0), POCKET_ZOOM);
        if (pa == null) return PASSIVE_TOP_NONE;
        float bottom = POCKET_TOP + pa.h;
        if (pk.size() == 1 && ref != null) return Math.max(POCKET_TOP + ref.h + PASSIVE_GAP, bottom + PASSIVE_GAP_MIN);   // a pill is 9 taller than a card: still the reserved top
        if (pk.size() > 1) {
            Switch.Art sa = Switch.art(p, pk.get(1), POCKET2_ZOOM);
            if (sa == null) return PASSIVE_TOP_NONE;
            Switch.Pose pose = pocketPose(p, sa, 1, pa);
            Switch.Tilted t = Switch.tilted(p, sa, POCKET2_TILT);
            int maxV = -1;
            for (int v = 0; v < t.h; v++) for (int u = 0; u < t.w; u++) if (t.cols[v * t.w + u] >= 0) maxV = Math.max(maxV, v);
            bottom = Math.max(bottom, pose.cy - t.h * sa.z / 2f + (maxV + 1) * sa.z);
        }
        return bottom + PASSIVE_GAP;
    }

    /** T96: the Gamekid's drawn top (from GK_CY and the picture's bounds). */
    static float gamekidTop(Painter p) {
        return GK_CY - gamekidSize(p)[1] * GK_ZOOM / 2f;
    }

    /** T97: the Gamekid's drawn box {left, top, right, bottom}. */
    static float[] gamekidBox(Painter p) {
        int[] b = gamekidSize(p);
        float w = b[0] * GK_ZOOM, h = b[1] * GK_ZOOM;
        return new float[]{COL_CX - w / 2f, GK_CY - h / 2f, COL_CX + w / 2f, GK_CY + h / 2f};
    }

    /**
     * T96: the icons, between the pocket items and the Map tab. The re-flow into the band above the Gamekid follows the Gamekid's
     * own fade (gkAlpha), so the two always agree, a reversed fade included. Not buttons: no hit boxes. Inside the run's fade group.
     */
    private void passiveIcons(Json.J s, Json.J player) {
        List<String> names = new ArrayList<>();
        List<Integer> widths = new ArrayList<>();
        // T99: a challenge run's destination comes from the challenge's goal; a normal run (challenge 0) has none
        String goal = GameData.challengeGoal(p, s.get("run").get("challenge").integer());
        for (String n : PassiveIcons.names(s, goal)) {
            int[] sz = p.size(n);
            if (sz != null) { names.add(n); widths.add(sz[0]); }
        }
        if (names.isEmpty()) { ui.passiveTopReset(); return; }
        int[] ws = new int[widths.size()];
        for (int i = 0; i < ws.length; i++) ws[i] = widths.get(i);
        float top = ui.passiveTop(passiveTop(p, player.get("pockets").items(), twins != null), now);
        PassiveIcons.Layout play = PassiveIcons.layout(ws, top, PASSIVE_BOTTOM, PassiveIcons.LEFT, PassiveIcons.RIGHT, 4);
        PassiveIcons.Layout paused = PassiveIcons.layout(ws, top, gamekidTop(p), PassiveIcons.LEFT, PassiveIcons.RIGHT, PASSIVE_PAUSED_MAX_ZOOM);
        float t = ui.gkAlpha(now);
        float[] box = gamekidBox(p);
        for (int i = 0; i < names.size(); i++) {
            float[] f = PassiveIcons.frame(play, paused, i, t, box);
            if (f[3] > 0f) p.sprite(names.get(i), f[0], f[1], f[2], f[3]);
        }
    }

    /** The Pop's icon zoom this long (ms) after a tab was selected (T67; Pop is package-private, for the checks). */
    public static float popScale(long sinceMs) { return Pop.scale(sinceMs); }

    /** The three tab icons (Map, Items, Notes), the selected one bright, and the draw and erase icons under them. */
    private void rightColumn(Json.J player) {
        if (twins == null) pocketColumn(player);
        Object[][] t = {{"map", null, 0}, {"items", "items", 198}, {"notes", "items", 35}};   // T74: Notes has its own page
        if (ui.popPending) { ui.tabPopAt = now; ui.popPending = false; }
        long since = now - ui.tabPopAt;
        if (since >= 0 && since < Pop.MS) ui.wake(now + 16);
        for (int i = 0; i < t.length; i++) {
            String key = (String) t[i][0];
            float cy = TAB_Y0 + i * TAB_STEP;
            boolean selected = key.equals(ui.tab), leaving = key.equals(ui.tabPrev) && !selected;
            // the Pop (T67): the selected icon grows about its own centre and lights; the one left dims
            float z = selected ? Pop.scale(since) : TAB_ZOOM;
            float light = selected ? Pop.lighting(TAB_DIM, since) : leaving ? Pop.dimming(TAB_DIM, since) : TAB_DIM;
            // T71: centred by the drawn pixels, not the 32 x 32 frame, as the mock-up does
            p.save();
            p.brightness(light >= 1f ? STATIC : light);
            if (t[i][1] == null) {
                int[] b = p.regionBounds("map_treasure3ds");
                if (b == null) b = new int[]{0, 0, 32, 32};
                p.spritePart("map_treasure3ds", b[0], b[1], b[2], b[3], COL_CX - b[2] * z / 2f, cy - b[3] * z / 2f, z, 1f);
            } else {
                int[] b = p.pictureBounds("items", (Integer) t[i][2]);
                if (b == null) b = new int[]{0, 0, 32, 32};
                p.picture("items", (Integer) t[i][2], COL_CX - b[2] * z / 2f, cy - b[3] * z / 2f, z, 1f, true);
            }
            p.restore();
            ui.hit(COL_CX - 75, cy - TAB_STEP / 2f, 150, TAB_STEP, () -> { if (!ui.selectTab(key)) ui.quiet = true; });
        }
        settingsIcon(since);
        drawEraseIcons(p, ui, false);
    }

    // T88, T114: the Gamekid (the art bundle's gamekid region, the waiting page's Settings icon) at 5x like the tab icons, in the column above Map, faded in while the game's pause menu is up
    static final String GK_REGION = "gamekid";
    static final int GK_ZOOM = 5;
    static final float GK_CY = 450.5f;   // T114: the 130-high box (was 126 at 448.5) keeps its top at 385.5, so the passive band above it holds what it did

    /** T89: the pause menu as the mod tells it (pauseScreen); an older mod has none, so pauseMenu unless a trapdoor or beam is playing. */
    static boolean pauseScreen(Json.J s) {
        Json.J ps = s.get("pauseScreen");
        if (ps.exists()) return ps.bool();
        return s.get("pauseMenu").bool() && s.get("transition").str().isEmpty();
    }

    /** T88: the fade follows pauseMenu; Settings open when it ends goes back to the tab it was opened from. */
    private void trackSettingsTab(boolean pauseMenu) {
        if (pauseMenu != ui.gkShown) { ui.gkFrom = ui.gkAlpha(now); ui.gkShown = pauseMenu; ui.gkAt = now; }
        if (!pauseMenu && "settings".equals(ui.tab)) {
            String back = "settings".equals(ui.settingsFrom) ? "map" : ui.settingsFrom;
            ui.runLang = ui.runStats = false;
            ui.selectTab(back);
        }
        if (now - ui.gkAt < Ui.GK_MS) ui.wake(now + 16);
    }

    /** T114: the Gamekid region's size in its own pixels (it has no see-through margin); 20 x 26 if a bundle lacks it. */
    static int[] gamekidSize(Painter p) {
        int[] s = p.size(GK_REGION);
        return s == null ? new int[]{20, 26} : s;
    }

    /** T114: the Gamekid centred on cx, cy at a zoom. */
    static void drawGamekid(Painter p, float cx, float cy, float zoom, float alpha) {
        int[] s = gamekidSize(p);
        p.sprite(GK_REGION, cx - s[0] * zoom / 2f, cy - s[1] * zoom / 2f, zoom, alpha);
    }

    private void settingsIcon(long since) {
        float alpha = ui.gkAlpha(now);
        if (alpha <= 0f) return;
        boolean selected = "settings".equals(ui.tab), leaving = "settings".equals(ui.tabPrev) && !selected;
        float light = selected ? Pop.lighting(TAB_DIM, since) : leaving ? Pop.dimming(TAB_DIM, since) : TAB_DIM;
        p.save();
        p.brightness(light >= 1f ? STATIC : light);
        drawGamekid(p, COL_CX, GK_CY, GK_ZOOM, alpha);
        p.restore();
        ui.hit(COL_CX - 75, GK_CY - TAB_STEP / 2f, 150, TAB_STEP, () -> {
            if (selected && (ui.runLang || ui.runStats)) { ui.runLang = ui.runStats = false; return; }   // the Gamekid again leaves a sub-list
            if (!ui.selectTab("settings")) ui.quiet = true;
        });
    }

    // W2: the size pips above the eraser (20 outer: a 4 black edge, a 12 fill; 4 apart), centred over it, 26 above the icons' top
    static final int PIP_OUTER = 20, PIP_EDGE = 4, PIP_GAP = 4, PIP_UP = 26;

    /**
     * The draw and erase icons (W2): the pencil and the eraser, the lit one (the game's own cell) the tool; the 4 between them and
     * the eraser's right edge 12 in from the screen's (T71b). A tap on either goes to Ink (the waiting page's draw mode when onPage,
     * else the run's); the size pips show above the eraser only while draw mode is on there. The waiting page has them too (W1).
     */
    static void drawEraseIcons(Painter p, Ui ui, boolean onPage) {
        Ink ink = ui.ink;
        float ex = ERASER_LEFT, px = PENCIL_LEFT;
        boolean pencil = ink.tool == Ink.PENCIL;
        // an art bundle from before the dark pencil: the lit one dimmed
        String dark = p.size("draw_pencil3ds_dark") != null ? "draw_pencil3ds_dark" : null;
        if (pencil || dark != null) p.sprite(pencil ? "draw_pencil3ds" : dark, px, DRAW_Y, DRAW_ZOOM, 1f);
        else { p.save(); p.brightness(TAB_DIM); p.sprite("draw_pencil3ds", px, DRAW_Y, DRAW_ZOOM, 1f); p.restore(); }
        p.sprite(pencil ? "draw_eraser3ds_dark" : "draw_eraser3ds", ex, DRAW_Y, DRAW_ZOOM, 1f);
        if (onPage ? ink.drawOut : ink.drawIn) {
            float x0 = ex + (16 * DRAW_ZOOM - (3 * PIP_OUTER + 2 * PIP_GAP)) / 2, y0 = DRAW_Y - PIP_UP;
            for (int i = 0; i < 3; i++) {
                float x = x0 + i * (PIP_OUTER + PIP_GAP);
                p.rect(x, y0, PIP_OUTER, PIP_OUTER, Style.BLACK);
                p.rect(x + PIP_EDGE, y0 + PIP_EDGE, PIP_OUTER - 2 * PIP_EDGE, PIP_OUTER - 2 * PIP_EDGE, i <= ink.size ? Style.INK_PALE : Style.PIP_DIM);
            }
        }
        ui.hit(px, DRAW_Y, 16 * DRAW_ZOOM, 16 * DRAW_ZOOM, () -> {
            if (onPage && !"none".equals(ui.settings)) { ui.settings = "none"; ui.welcomeFresh = true; }   // a page open: Draw closes it
            ink.tapDraw(onPage);
        });
        ui.hit(ex, DRAW_Y, 16 * DRAW_ZOOM, 16 * DRAW_ZOOM, () -> {
            if (onPage && !"none".equals(ui.settings)) { ui.settings = "none"; ui.welcomeFresh = true; }
            ink.tapErase(onPage);
        });
    }
}
