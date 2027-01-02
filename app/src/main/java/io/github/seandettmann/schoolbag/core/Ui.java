package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What the person has chosen on the bottom screen (tab, selection, settings
 * page), plus the little memory the HUD needs between reads: when the mod
 * last answered, the last stats (for the green and red differences), and the
 * welcome page's line and picture.
 */
public final class Ui {
    /** The tab showing. Every run starts on the Map tab. */
    public String tab = "map";
    /** "run", "trinket" or "card": what the item card shows. -1 = the newest item. */
    public String selKind = "run";
    public int sel = -1;
    /** The item card swapped for the item's full description. */
    public boolean detail = false;
    /** The challenge's name and goal are showing in the strip (a tap on the header's challenge icon). */
    public boolean challengeInfo = false;
    /** When the open info's clock started (first frame drawn; -1 before it), and the tab it opened on. */
    public long challengeInfoSince = -1;
    public String challengeInfoTab = "";

    /** The floor's curse (its index 0-7, bit i of floor.curses) showing in the strip instead, or -1; one info at a time. */
    public int curseInfo = -1;
    /** The floor the curse info opened on (stage:type), so a new floor closes it. */
    public String curseInfoFloor = "";

    public void openChallengeInfo() { challengeInfo = true; curseInfo = -1; challengeInfoSince = -1; }
    public void openCurseInfo(int index) { curseInfo = index; challengeInfo = false; challengeInfoSince = -1; }
    public void closeInfo() { challengeInfo = false; curseInfo = -1; }
    /** Either info is up (or about to be, on the next frame). */
    public boolean infoOpen() { return challengeInfo || curseInfo >= 0; }
    public int itemCountSeen = -1;
    /** Jacob & Esau's My Stuff!: whose item the card shows (0 Jacob, 1 Esau; `sel` indexes his list), and Esau's count. */
    public int selTwin = 0;
    public int itemCountSeenEsau = -1;
    /** The Items tab's tapped transformation (its form), or -1, and whose it is (0; 1 Esau). Its panel and an item's are never both up. */
    public int formOpen = -1, formTwin = 0;
    /** The first transformation on each brother's shelf (one player's: 0); the "+" (the brothers' side arrow) moves it on and wraps. */
    public final int[] shelfFirst = new int[2];
    /** T176: the order this run's transformations first appeared in, per character (ItemForms.ordered), and the last
     *  one used by a lone character (Jacob and Esau neither read nor set it). */
    final Map<Integer, List<Integer>> formOrder = new HashMap<>();
    List<Integer> formOrderLast = new ArrayList<>();

    /**
     * The welcome page's page open: "none" (the page itself), "main" (Settings),
     * "stats", "help", "setup", "controls", "problems", "about", "credits", "perf" or "details". A run
     * starting closes them.
     */
    public String settings = "none";

    /** The welcome page's entry opened last ("main", "help" or "about"): the pencil line goes under it. */
    public String lastOpened = null;
    /** T169: the page Set up was opened from ("help" or "problems"), where its lit icon steps up to. */
    String setupFrom = "help";

    // ---- T128: the live readings view (the Android layer's), opened by a long-press on the time line ----

    /** The time line's long-press area from the last frame drawn (x, y, w, h in HUD points), or null when none is on screen. */
    public float[] timeArea = null;

    /** Whether a touch at x, y (HUD points) is on the time line's long-press area. */
    public boolean onTimeLine(float x, float y) {
        float[] a = timeArea;
        return a != null && x >= a[0] && x < a[0] + a[2] && y >= a[1] && y < a[1] + a[3];
    }

    public boolean hideHud = true;

    // ---- T217: the stats in the left column ----

    public static final int MOST_STATS = 5;
    /** The keys (Chances.STATS) of the stats that are on. */
    private final Set<String> statsOn = new LinkedHashSet<>();
    /** In a paused run: the Settings tab is on its Stats page. */
    boolean statsPage;

    /** The saved list: null (never saved) and "" are none, the default; unknown keys are ignored, and any past five. */
    public void loadStats(String saved) {
        statsOn.clear();
        if (saved == null) return;
        for (String key : saved.split(","))
            for (String[] s : Chances.STATS)
                if (s[1].equals(key) && statsOn.size() < MOST_STATS) statsOn.add(key);
    }

    /** The keys that are on, to keep across restarts. */
    public String saveStats() { return String.join(",", statsOn); }

    boolean statOn(String key) { return statsOn.contains(key); }

    int statCount() { return statsOn.size(); }

    /** Switches a stat off or on; false when it is off and five are already on. */
    boolean toggleStat(String key) {
        if (statsOn.remove(key)) return true;
        if (statsOn.size() >= MOST_STATS) return false;
        statsOn.add(key);
        return true;
    }

    // the column's last values of the stats that are on, and when each changed
    final Map<String, Long> columnLast = new HashMap<>();
    final Map<String, double[]> columnChanges = new HashMap<>(); // id -> {difference, at ms}
    String columnOf;
    /** The stats' font, LuaMini (read once from the bundle; null if there is none). */
    BitmapFont statFont;
    boolean statFontTried;
    /** F1: the Map tab's floor-change fade (and the curse block's crossfade). */
    public final FloorFade floorFade = new FloorFade();
    /** T103: whether this floor's ground has decals, and their seed. */
    public final Decals decals = new Decals(new java.util.Random());
    /** W2: the player's strokes and the draw and erase modes (memory only). */
    public final Ink ink = new Ink();
    /** F2: the run start and run end transition between the welcome pages and the HUD. */
    public final RunFade runFade = new RunFade();
    /** T141: the launch fade (black and the parchment until Isaac is nearly at its title screen). */
    public final LaunchFade launch = new LaunchFade();

    /**
     * T141: the mod's loading message has come (the game has just started). Outside a run the screen goes back to black
     * and fades in again; in a run, or with one loading, it is ignored. True if it was taken.
     */
    public boolean isaacLoaded(Json.J state, long now) {
        if (runFade.loading || state != null && state.get("inRun").bool()) return false;
        launch.heard(now);
        runFade.reset();
        return true;
    }
    // Settings > Backgrounds (docs/backgrounds-settings.md): one setting, three values
    /** The wall behind the page: "pale" (the menu wall, flat), "dirt" (flat dark brown) or "dynamic" (the dark per-floor and special-room looks; the default). */
    public String bgMode = Backdrops.DYNAMIC;
    public String appVersion = "";
    public String modVersion = "";

    /** When the app opened, and when the mod last answered (System time, ms). 0 = never. */
    public long openedAt = System.currentTimeMillis();
    public long lastAnswer = 0;
    public boolean everAnswered = false;
    /** A different protocol version: "mod" or "app" is the one to update, or null. */
    public String outdated = null;
    /** When something that isn't the Schoolbag mod last answered on its port (another mod there), or 0. */
    public long foreignAt = 0;

    // ---- the welcome page (Pages) ----

    /** The welcome page is appearing: the next frame deals a new line and a new picture. */
    public boolean welcomeFresh = true;
    /**
     * How the last run ended, for the welcome page's next line: "win", "loss"
     * or "saved" (a save and quit, or the game closed mid-run); null for no news.
     * It holds while the page shows, and gives way to "between runs" lines the
     * next time the page appears.
     */
    public String runEnd = null;
    boolean runEndShown = false;

    /** A run has ended ("win", "loss" or "saved"): the welcome page appears with a line for it. */
    public void runEnded(String how) { runEnded(how, Json.J.NONE); }

    /** The same, with what killed Isaac (the mod's death.killer) when the run was lost. */
    public void runEnded(String how, Json.J killedBy) {
        runEnd = how;
        runEndShown = false;
        welcomeFresh = true;
        this.killedBy = "loss".equals(how) && killedBy != null ? killedBy : Json.J.NONE;
        killer = null;
    }
    /** What killed Isaac in the last run: the mod's death.killer (type, variant, subtype), or NONE. */
    public Json.J killedBy = Json.J.NONE;
    /** Its name, when the app knows one (data/killers.json); null otherwise. Worked out by the welcome page. */
    public String killer = null;
    /** The first time ever: no answer from the mod yet, and Help not opened. Kept across restarts. */
    public boolean firstDone = false;
    // the state, line and picture showing, and the decks of lines
    String welcomeState = null;
    Lines.Line welcomeLine = null;
    String picture = null;
    private Lines.Decks decks;

    Lines.Decks decks() {
        if (decks == null) decks = new Lines.Decks(new Random());
        return decks;
    }

    /**
     * For checking off the device: the welcome page shows line i (from 0) of a
     * state's lines, with a picture. The state's own conditions still have to
     * hold, or the page deals a line of its own.
     */
    public void pinLine(String state, int i, String picture) {
        java.util.List<Lines.Line> ls = Lines.of(state);
        welcomeState = state;
        welcomeLine = ls.get(Math.floorMod(i, ls.size()));
        this.picture = welcomeLine.picture != null ? welcomeLine.picture : picture;
        welcomeFresh = false;
    }

    /** How many lines a state has (for checking them all off the device). */
    public static int lineCount(String state) { return Lines.of(state).size(); }

    /** A state's line i, as written (for checking them all off the device). */
    public static String lineText(String state, int i) { return Lines.of(state).get(i).text; }

    /** The decks of lines as text, to keep across restarts. */
    public String saveDecks() { return decks().save(); }

    /** The decks kept by saveDecks(). */
    public void loadDecks(String s) { decks = Lines.Decks.load(s, new Random()); }

    // the pictures' decks (the welcome page's and the death page's), and which picture the death page shows
    private Pictures.Decks pictureDecks;

    Pictures.Decks pictureDecks() {
        if (pictureDecks == null) pictureDecks = new Pictures.Decks(new Random());
        return pictureDecks;
    }

    /** The pictures' decks as text, to keep across restarts. */
    public String savePictures() { return pictureDecks().save(); }

    /** The decks kept by savePictures(). */
    public void loadPictures(String s) { pictureDecks = Pictures.Decks.load(s, new Random()); }

    // the last stats seen, and when each changed (for the differences)
    final Map<String, Double> lastStats = new HashMap<>();
    final Map<String, double[]> changes = new HashMap<>(); // key -> {difference, at ms}
    String statsOf = null;
    final TimeNotice notice = new TimeNotice();   // T208: the time line's stat changes
    /** The game's pickup font (read once from the bundle; null if there is none). */
    BitmapFont pickupFont;
    boolean pickupFontTried;
    /** The Time line's font, Team Meat 12 (T76; read once from the bundle; null if there is none). */
    BitmapFont clockFont;
    boolean clockFontTried;

    /** Until when (System time, ms) to show "Tap the top screen to play". */
    public long focusNoteUntil = 0;
    /** How the controller went back to the game after opening, for About ("" before it's tried). */
    public String controller = "";
    /** The controller is still here (the hand-back didn't work): the welcome page asks for a tap. */
    public boolean tapForController = false;

    /**
     * When the frame just drawn next needs drawing again for an animation
     * (System time, ms), or Long.MAX_VALUE if nothing on it moves. Drawing
     * code asks with wake(); the view redraws then, or sooner on a change.
     */
    public long wakeAt = Long.MAX_VALUE;

    public void wake(long at) { if (at < wakeAt) wakeAt = at; }

    // what the About page shows about speed, filled in by the app
    public int viewW, viewH;
    public float viewScale;
    public int framesLastMinute;
    public float frameMs;
    public float readMs = -1;
    public String transport = "";
    /** The mod's own timing: the `perf` object of its last state (NONE before its first, or from a mod without it). */
    public Json.J perf = Json.J.NONE;
    /** The phone's battery, read only while Performance or its Details is open (-1: unknown): percent, tenths of a degree C. */
    public int batteryPct = -1, batteryTenthsC = -1;

    /**
     * The pocket items as last drawn ("kind:id:color", in Pockets.list order), as they were before the drop button last
     * switched them, and when that was, for the switch animation.
     */
    public String[] pocketKeys = {}, swapFrom = {};
    /** The pocket as last drawn, and as it was before the last switch (Pockets.list, T207). */
    java.util.List<Json.J> pocketList = java.util.Collections.emptyList(), pocketWas = java.util.Collections.emptyList();
    public long pocketSwapAt = Long.MIN_VALUE;
    /** The same for the primary and the Schoolbag's second active (their item ids), for T66's switch animation. */
    public String active0 = "", active1 = "", activeFrom0 = "", activeFrom1 = "";
    public long activeSwapAt = Long.MIN_VALUE;
    /** T79: the actives as last drawn, and as they were before the last move (null before any), to fade the old bars from. */
    public Json.J activeSeen0, activeSeen1, activeOld0, activeOld1;

    /**
     * The Map tab's follow view (the default: zoomed on the room you're in, which stays centred; docs/map-zoom.md),
     * and the grid index of the last room on the map the player stood in (-1: none yet). Both start over with a run (follow on).
     */
    public boolean mapFollow = true;
    public int followRoom = -1;

    /**
     * The game's Map button (Select) was pressed. On another tab it opens the Map in the view last used; with
     * the Map already showing its rooms, it switches between follow and the whole floor, always (also on a
     * small floor, where they may look alike). Over Backgrounds, it only
     * makes the Map the tab.
     */
    public void mapButton(Json.J s) {
        boolean onMap = "map".equals(tab) && "none".equals(settings);
        Json.J map = s.get("map");
        boolean roomsShow = !map.get("hidden").bool() && map.get("rooms").items().size() > 0;
        if (onMap && roomsShow) mapFollow = !mapFollow;
        selectTab("map");
    }

    /** The Next goal's tapped unlock (0 left, 1 right; only with two), or -1 for the block at rest (ticket N2). */
    public int goalTap = -1;

    /** The Next goal's tap is kept across tab changes (Sean, Dec 12, N2b) and cleared when a new run starts: HudView, where it sees a new seed. */
    public void restNotes() {
        goalTap = -1;
        closeLog();
        logTwin = 0;
        logType = -1;
    }

    /**
     * T216: the stat log on the Notes tab. Open or not (kept across tab changes), the stat whose receipt shows (-1: the
     * list), whose log (1: Esau), and the seq of each page's top row (-1: at the top).
     */
    boolean logOpen;
    int logStat = -1, logTwin, logType = -1, logAnchor = -1, receiptAnchor = -1;
    // the page the last frame drew, for swipes: its rows' seqs (null: none), the top row, the furthest, a swipe's rows
    int[] logSeqs;
    int logTop, logMax, logStep;

    void openLog() { closeLog(); logOpen = true; goalTap = -1; }

    void closeLog() {
        logOpen = false;
        logStat = -1;
        logAnchor = receiptAnchor = -1;
        logSeqs = null;
    }

    /** A new run: the Items tab's panels close, its pages and shelves start over, and the transformations' order is forgotten. */
    public void restItems() {
        detail = false;
        detailScroll = 0;
        itemsPage = -1;
        twinPage[0] = twinPage[1] = -1;
        formOpen = -1;
        formTwin = 0;
        shelfFirst[0] = shelfFirst[1] = 0;
        formOrder.clear();
        formOrderLast = new ArrayList<>();
    }

    /**
     * A swipe up or down on the Items tab, or its arrows: turns a page. False if there's nothing to turn that way.
     */
    public boolean scroll(int dir) { return scroll(dir, 0); }

    /**
     * The same for a swipe that began at x (HUD points). Over an item's panel (right of TabItems.PANEL_DIVIDER_X) it
     * scrolls the description; with Jacob and Esau side by side it turns the page of the brother whose side it began on.
     */
    public boolean scroll(int dir, float x) {
        if (tab.equals("notes")) return StatLog.scroll(this, dir);
        if (!tab.equals("items")) return false;
        if (x >= TabItems.PANEL_DIVIDER_X && formOpen >= 0) return false;
        if (x >= TabItems.PANEL_DIVIDER_X && detail) return scrollDetail(dir);
        if (!itemsTwins) return page(dir);
        return pageTwin(formOpen >= 0 ? formTwin : detail ? selTwin : x >= TabItems.MID_CX ? 1 : 0, dir);
    }

    /**
     * The Items tab (T69): the page showing (-1: the page of the selected item, which is what every change of layout
     * goes back to), how many pages and which one the last frame drew, and how far the open description is scrolled
     * (px) of how far it can. Jacob and Esau each have their own page.
     */
    public int itemsPage = -1;
    int itemsPages = 1, itemsPageShown = 0;
    final int[] twinPage = {-1, -1}, twinPages = {1, 1}, twinShown = {0, 0};
    boolean itemsTwins = false;
    public int detailScroll = 0;
    int detailScrollMax = 0;

    /** Turns to the page before (-1) or after (+1) the one shown; false at either end. */
    boolean page(int dir) {
        int to = itemsPageShown + dir;
        if (to < 0 || to >= itemsPages) return false;
        itemsPage = to;
        itemsPageShown = to;
        return true;
    }

    /** The same for one of the twins' grids. */
    boolean pageTwin(int k, int dir) {
        int to = twinShown[k] + dir;
        if (to < 0 || to >= twinPages[k]) return false;
        twinPage[k] = to;
        twinShown[k] = to;
        return true;
    }

    /** Moves the open description two lines up or down; false at either end. */
    boolean scrollDetail(int dir) {
        int to = Math.max(0, Math.min(detailScrollMax, detailScroll + dir * TabItems.SCROLL_STEP));
        if (to == detailScroll) return false;
        detailScroll = to;
        return true;
    }

    /**
     * A tab icon was tapped, or the game's Map button asked for the Map (T67): selects it and starts its Pop
     * (Hud stamps the time at the next frame). False for the tab already open: nothing changes, and no buzz.
     */
    public boolean selectTab(String key) {
        if (key.equals(tab)) return false;
        if ("settings".equals(key)) settingsFrom = tab;
        tabPrev = tab;
        tab = key;
        popPending = true;
        return true;
    }

    /** T88: the Settings tab (a run's, shown while the game is paused): the tab it was opened from. */
    public String settingsFrom = "map";
    /** T173: the paused Settings tab's R Key. */
    public final RestartKey restart = new RestartKey();

    /** T88: the Gamekid icon's fade: where it was heading (shown), the opacity it left from, and when it turned. */
    boolean gkShown = false;
    float gkFrom = 0;
    long gkAt = Long.MIN_VALUE / 2;
    public static final long GK_MS = 200;

    /** The Gamekid's opacity at now (0 to 1): 200 ms from where it was to where it is heading. */
    public float gkAlpha(long now) {
        float to = gkShown ? 1f : 0f, t = Math.max(0f, Math.min(1f, (now - gkAt) / (float) GK_MS));
        return gkFrom + (to - gkFrom) * t;
    }

    /**
     * T97: the passive icon area's top, eased. It moves to a new target over PT_MS (smoothstep) from wherever it was, so a pocket item
     * appearing or a swap finishing does not make the icons jump. The first target after a reset (no icons drawn) is taken as is.
     */
    public static final long PT_MS = 200;
    float ptFrom = Float.NaN, ptTo = Float.NaN;
    long ptAt = Long.MIN_VALUE / 2;

    /** The area's top at now for this target; wakes the redraw while it is moving (none at rest). */
    public float passiveTop(float target, long now) {
        if (Float.isNaN(ptTo)) { ptFrom = ptTo = target; return target; }
        if (target != ptTo) { ptFrom = passiveTopNow(now); ptTo = target; ptAt = now; }
        if (now - ptAt < PT_MS) wake(now + 16);
        return passiveTopNow(now);
    }

    private float passiveTopNow(long now) {
        float t = Math.max(0f, Math.min(1f, (now - ptAt) / (float) PT_MS));
        if (t >= 1f) return ptTo;
        return ptFrom + (ptTo - ptFrom) * (t * t * (3f - 2f * t));
    }

    /** No passive icons are drawn: the next target is taken as is (nothing to ease from). */
    public void passiveTopReset() { ptFrom = ptTo = Float.NaN; }

    /** The tab left by selectTab, the Pop waiting for its frame and when the last one began (T67). */
    public String tabPrev = "map";
    boolean popPending = false;
    public long tabPopAt = Long.MIN_VALUE;

    /** W1: the waiting page's icons: the one lit now (-1: all), the one before, and when it changed (for the Pop). */
    int iconOpen = -1, iconPrev = -1;
    long iconAt = Long.MIN_VALUE / 2;

    /** Switches to the next tab (+1) or the previous one (-1), as a swipe does. */
    public void stepTab(int dir) {
        closeInfo();
        if ("settings".equals(tab)) return;   // T88: Settings is not in the row of tabs
        String[] order = {"map", "items", "notes"};
        int i = 0;
        for (int k = 0; k < order.length; k++) if (order[k].equals(tab)) i = k;
        i = Math.max(0, Math.min(order.length - 1, i + dir));
        tab = order[i];
    }

    /** Tap targets from the last frame drawn. */
    public final List<Hit> hits = new ArrayList<>();

    public static final class Hit {
        public final float x, y, w, h;
        public final Runnable action;

        Hit(float x, float y, float w, float h, Runnable action) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.action = action;
        }
    }

    void hit(float x, float y, float w, float h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    /** Runs whatever is under a tap (in HUD points). True if something was there. */
    public boolean tap(float x, float y) {
        quiet = false;
        boolean hit = run(hits, x, y);
        return hit && !quiet;
    }

    /** Set by a tap's action that changed nothing (the open tab's icon again): the tap is not acted on, so no buzz. */
    boolean quiet = false;

    private static boolean run(List<Hit> list, float x, float y) {
        for (int i = list.size() - 1; i >= 0; i--) {
            Hit t = list.get(i);
            if (x >= t.x && x < t.x + t.w && y >= t.y && y < t.y + t.h) {
                t.action.run();
                return true;
            }
        }
        return false;
    }
}
