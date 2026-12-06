package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.HashMap;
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
    public int roomSel = 0;
    /** The item card swapped for the item's full description. */
    public boolean detail = false;
    public boolean roomDetail = false;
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
    public int roomIndexSeen = -1;
    public int itemCountSeen = -1;
    /** Jacob & Esau's My Stuff!: whose item the card shows (0 Jacob, 1 Esau; `sel` indexes his list), and Esau's count. */
    public int selTwin = 0;
    public int itemCountSeenEsau = -1;

    /**
     * The welcome page's page open: "none" (the page itself), "main" (Settings),
     * "language" (Settings' banner language), "help", "about" or "testcard" (hidden, from About). A run
     * starting closes them, except "testcard", which stays so its switch can be used in a run.
     */
    public String settings = "none";
    /** The hidden test page's "Top screen card" switch (T32): -1 no run, 0 off, 1 on. Set every frame from the state's testCard. */
    public int testCard = -1;
    /** Asks the mod to switch the top screen's test card; set by the app (null off-device). */
    public interface TestCardSwitch { void set(boolean on); }
    public TestCardSwitch testCardSwitch;
    /** About's version line tapped this many times in a row (the third opens the hidden test card), and when last. */
    public int aboutTaps;
    public long aboutTapAt;

    /** The welcome page's entry opened last ("main", "help" or "about"): the pencil line goes under it. */
    public String lastOpened = null;

    public boolean hideHud = true;
    // Settings > Backgrounds (docs/backgrounds-settings.md); the defaults are the 0.4.4 look: the pale wall, room looks on
    /** The wall's base colour: "pale" (the menu wall), "brown" or "basement" (flat). */
    public String bgBase = "pale";
    /** The 24 dark per-floor looks (and the Basement's tile) on every room; on makes the page dark whatever the base. */
    public boolean floorLooks = false;
    /** The 12 special-room looks. */
    public boolean roomLooks = true;
    /** The wall doodle layer: "off" or one of Backdrops.WALL_DOODLES. */
    public String wallDoodles = "off";
    /** The pencil sketches and scribbles on the Map, Items and Room tabs' pages. */
    public boolean mapDoodles = true, itemsDoodles = true, roomDoodles = true;
    /** The Backgrounds page is open over the run (a long press on the header's floor name); not kept. */
    public boolean bgOverlay = false;

    /** The tab's sketches are on (anything but map, items and room: always). */
    public boolean doodles(String tab) {
        switch (tab) {
            case "map": return mapDoodles;
            case "items": return itemsDoodles;
            case "room": return roomDoodles;
            default: return true;
        }
    }

    /** All seven Backgrounds settings as one string: when it changes, the floor snaps to its new look. */
    public String backgroundsKey() {
        return bgBase + "," + floorLooks + "," + roomLooks + "," + wallDoodles + "," + mapDoodles + "," + itemsDoodles + "," + roomDoodles;
    }
    public String language = "auto";
    /** Set when the language changes, so the app sends the mod the new words. */
    public boolean languageChanged = false;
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
    /** The death page's picture ("ghost" or dr<N>), chosen when the death screen comes up; null while the run goes on. */
    public String deathPic = null;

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
    /** The mod's own timing, from its last report. */
    public String modPerf = "";

    /**
     * The first two pocket items as last drawn ("kind:id:color"), and when they
     * last switched places (the drop button), for the Map strip's animation.
     */
    public String pocket0 = "", pocket1 = "", swapFrom0 = "", swapFrom1 = "";
    public long pocketSwapAt = Long.MIN_VALUE;

    /**
     * The Map tab's follow view (Select while the Map is open: zoomed on the room you're in; docs/map-zoom.md),
     * and the grid index of the last room on the map the player stood in (-1: none yet). Both start over with a run.
     */
    public boolean mapFollow = false;
    public int followRoom = -1;

    /**
     * The game's Map button (Select) was pressed. On another tab it opens the Map in the view last used; with
     * the Map already showing its rooms, it switches between the whole floor and the close-up on the room
     * you're in, unless they look the same (a small floor). Over Backgrounds or the test card page, it only
     * makes the Map the tab.
     */
    public void mapButton(Json.J s) {
        boolean onMap = "map".equals(tab) && !bgOverlay && "none".equals(settings);
        Json.J map = s.get("map");
        boolean roomsShow = !TabMap.dead(s) && !map.get("hidden").bool() && map.get("rooms").items().size() > 0;
        if (onMap && roomsShow && TabMap.followDiffers(s)) mapFollow = !mapFollow;
        tab = "map";
    }

    /** The first row of 7 in view on the Items tab (-1: the newest rows) and on the Room tab. */
    public int itemsRow = -1, roomRow = 0;
    // the grid on the tab last drawn: how many rows it has, and the first in view
    int gridRows, gridFirst;

    /**
     * Moves the open tab's grid a row down (+1) or up (-1), as a swipe up or
     * down or its arrows do. False if there's nothing to scroll that way.
     */
    public boolean scroll(int dir) {
        if (gridRows <= Hud.GRID_ROWS) return false;
        int first = Math.max(0, Math.min(gridRows - Hud.GRID_ROWS, gridFirst + dir));
        if (first == gridFirst) return false;
        if (tab.equals("items")) itemsRow = first;
        else if (tab.equals("room")) roomRow = first;
        else return false;
        gridFirst = first;
        return true;
    }

    /** Switches to the next tab (+1) or the previous one (-1), as a swipe does. */
    public void stepTab(int dir) {
        closeInfo();
        String[] order = {"map", "items", "room"};
        int i = 0;
        for (int k = 0; k < order.length; k++) if (order[k].equals(tab)) i = k;
        i = Math.max(0, Math.min(order.length - 1, i + dir));
        tab = order[i];
    }

    /** Tap targets from the last frame drawn. */
    public final List<Hit> hits = new ArrayList<>();
    /** Long-press targets from the last frame drawn (a press held on the header's floor name opens Backgrounds). */
    public final List<Hit> holds = new ArrayList<>();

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

    void hold(float x, float y, float w, float h, Runnable action) {
        holds.add(new Hit(x, y, w, h, action));
    }

    /** Runs whatever is under a tap (in HUD points). True if something was there. */
    public boolean tap(float x, float y) { return run(hits, x, y); }

    /** Runs whatever is under a long press (in HUD points). True if something was there. */
    public boolean longPress(float x, float y) { return run(holds, x, y); }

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
