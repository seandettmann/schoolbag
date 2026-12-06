import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Renders one HUD frame to a PNG, off the device:
 *   java -cp <classes> Render <art bundle> <state.json or -> <out.png> [tab] [settings page] [speed] [open] [key=value...]
 *
 * The hidden test card's "Top screen card" switch follows the state (T32): with no run (state "-") it is greyed;
 * with a run's state it is off, or on with testcard=on (the state's testCard); the page then draws over the run.
 * The hidden test card needs no art: ... - testcard (state "-", tab, then the page "testcard").
 * With no run (state "-"), the welcome page; key=value pairs choose what it shows:
 *   welcome=<state>   starting, first, no_answer, port, mod_old, app_old, controller,
 *                     between, death, win or saved
 *   line=<n>          that state's line n (from 0); otherwise the first
 *   pic=<picture>     run, star, face, poop or dr<N> (a loading-screen drawing, N from docs/loading-drawings.md)
 *   under=<entry>     the pencil line under main (Settings), help or about
 *   seed=<n>          fixes the hand lettering's dice, so renders of one line match
 *   t=<ms>            the clock, for the picture's frame (167 to 333: its second frame)
 *   shift=<x>,<y>     the pixel shift, as HudView draws it (the frame is cut to the screen)
 *   killer=<type>.<variant>[.<subtype>]   what killed Isaac (the mod's death.killer), for the
 *                     death lines that name it
 * With a state whose run is over (death.gameOver), pic=ghost or pic=dr<N> chooses the death page's
 * picture (otherwise the deck's next), and t=<ms> its frame (167 to 333: a drawing's second frame; the
 * ghost swaps every 350).
 * And for any page:
 *   sketches=0|A|B    the pencil sketches' density (T16 mock): 0 the current layout, A half as many and bigger, B a third
 *   challenge=<id>    a run on that challenge (the state's run.challenge)
 *   curses=<bits>     the floor's curses (floor.curses: 1 Darkness, 2 Labyrinth, 4 Lost, 8 Unknown, 16 Cursed, 32 Maze, 64 Blind, 128 Giant)
 *   info=challenge    the challenge's name and goal showing in the strip (tap on the header's challenge icon)
 *   info=curse<n>     the strip showing that curse's name (n from 0: Darkness; tap on its header icon)
 *   item=<id>         the Items tab with that collectible picked up (added to the run's items if missing) and selected;
 *                     with blind=1 the Room tab with that item on a pedestal, hidden by Curse of the Blind, or
 *                     with unknown=1 not in the collection yet
 *   roomtype=<n>      the room's type (room.type), for the backdrop: 2 shop, 3 error, 7 and 8 secret, 9 arcade, 10 curse,
 *                     12 library, 13 sacrifice, 14 devil, 15 angel, 18 isaac, 19 barren, 21 dice, 24 planetarium; others the default
 *   base=pale|brown|basement   Settings > Backgrounds' base colour (default pale)
 *   floorlooks=0|1    the 24 dark floor looks on every room (default 0; makes the page dark)
 *   roomlooks=0|1     the 12 special-room looks (default 1); backdrop=0 is the old name for both looks off
 *   walldoodles=off|title|empty|scatter   the wall doodle layer (default off)
 *   mapdoodles=0|1  itemsdoodles=0|1  roomdoodles=0|1   each tab's pencil sketches and scribbles (default 1)
 *   overlay=1         the Backgrounds page open over the run (the long press on the floor name)
 *   stage=<n>         the floor (floor.stage), for the floor's look (1 Basement ... 12 Void, 13 Home)
 *   stagetype=<n>     floor.stageType (0 normal, 1 and 2 alternates, 4 and 5 the Repentance path)
 *   greed=1           a Greed Mode run (run.difficulty 2)
 *   mirrored=1        the mirror world (map.mirrored)
 *   mapzoom=follow|full   the Map tab's view (Select): follow is zoomed on the current room (ui.mapFollow); default full
 *   current=<n>       the room the player is in (map.current, a grid index; -1: off the map, as in a devil room)
 *   followroom=<n>    the last room on the map the player stood in (ui.followRoom), which follow view stays on when current is off the map
 *   roombackdrop=<id>|none   the room's backdrop id (room.backdrop); none leaves it out (a mod before 0.4.0)
 *   gamma=<value>     the game's Options.Gamma (0.5 to 1.5; state.options.gamma): the finished frame goes through
 *                     out = in ^ (1 / gamma) on each channel, as the app does (T26); 1.0 or none changes nothing
 *   lang=<code>       the game's words in that language (strings/<code>.json); English otherwise
 */
public final class Render {
    /** The item=<id> mock: see the class comment. */
    @SuppressWarnings("unchecked")
    static void pickItem(File art, Json.J state, int id, Map<String, String> opt, java.util.List<String> pos) throws Exception {
        boolean hide = opt.containsKey("blind") || opt.containsKey("unknown");
        Map<String, Object> it = new java.util.LinkedHashMap<>();
        it.put("id", Double.valueOf(id));
        Json.J data = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        it.put("name", data.get("collectibles").get(String.valueOf(id)).get("name").str());
        if (hide) {
            Map<String, Object> room = (Map<String, Object>) state.get("room").raw();
            if (opt.containsKey("blind")) it.put("blind", Boolean.TRUE); else it.put("known", Boolean.FALSE);
            it.put("group", Double.valueOf(0));
            room.put("pedestals", new java.util.ArrayList<Object>(java.util.Collections.singletonList(it)));
            if (pos.isEmpty()) pos.add("room");
            return;
        }
        java.util.List<Object> items = (java.util.List<Object>) state.get("players").at(0).get("items").raw();
        items.removeIf(o -> ((Number) ((Map<String, Object>) o).get("id")).intValue() == id);
        items.add(it); // the newest is the one selected
        if (pos.isEmpty()) pos.add("items");
    }

    /** A 0/1 option. */
    static boolean flag(Map<String, String> opt, String key, boolean dflt) {
        String v = opt.get(key);
        return v == null ? dflt : !"0".equals(v);
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J state = a[1].equals("-") ? null : Json.parse(new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8"));
        Map<String, String> opt = new HashMap<>();
        java.util.List<String> pos = new java.util.ArrayList<>();
        for (int i = 3; i < a.length; i++) {
            int eq = a[i].indexOf('=');
            if (eq > 0) opt.put(a[i].substring(0, eq), a[i].substring(eq + 1));
            else pos.add(a[i]);
        }
        if (opt.containsKey("seed")) Hud.seed(Long.parseLong(opt.get("seed")));
        if (opt.containsKey("sketches")) Hud.SKETCH_DENSITY = opt.get("sketches").charAt(0); // 0 (current), A or B
        if (state != null && opt.containsKey("challenge")) ((Map<String, Object>) state.get("run").raw()).put("challenge", Double.valueOf(opt.get("challenge")));
        if (state != null && opt.containsKey("curses")) ((Map<String, Object>) state.get("floor").raw()).put("curses", Double.valueOf(opt.get("curses")));
        if (state != null && opt.containsKey("roomtype")) ((Map<String, Object>) state.get("room").raw()).put("type", Double.valueOf(opt.get("roomtype")));
        if (state != null && opt.containsKey("stage")) ((Map<String, Object>) state.get("floor").raw()).put("stage", Double.valueOf(opt.get("stage")));
        if (state != null && opt.containsKey("stagetype")) ((Map<String, Object>) state.get("floor").raw()).put("stageType", Double.valueOf(opt.get("stagetype")));
        if (state != null && opt.containsKey("greed")) ((Map<String, Object>) state.get("run").raw()).put("difficulty", Double.valueOf(2));
        if (state != null && opt.containsKey("mirrored")) ((Map<String, Object>) state.get("map").raw()).put("mirrored", Boolean.TRUE);
        if (state != null && opt.containsKey("current")) ((Map<String, Object>) state.get("map").raw()).put("current", Double.valueOf(opt.get("current")));
        if (state != null && opt.containsKey("roombackdrop")) {
            Map<String, Object> room = (Map<String, Object>) state.get("room").raw();
            if ("none".equals(opt.get("roombackdrop"))) room.remove("backdrop"); else room.put("backdrop", Double.valueOf(opt.get("roombackdrop")));
        }
        if (state != null && "on".equals(opt.get("testcard"))) ((Map<String, Object>) state.raw()).put("testCard", Boolean.TRUE); // the mod's test card showing (T32)
        if (state != null && opt.containsKey("item")) pickItem(art, state, Integer.parseInt(opt.get("item")), opt, pos);
        long now = Long.parseLong(opt.getOrDefault("t", "1000"));
        Ui ui = new Ui();
        ui.appVersion = "0.1.0";
        ui.openedAt = now;
        ui.firstDone = true;
        // Settings > Backgrounds; backdrop=0 is the old name for both looks off
        boolean looksOff = "0".equals(opt.get("backdrop"));
        ui.bgBase = opt.getOrDefault("base", "pale");
        ui.floorLooks = flag(opt, "floorlooks", false);
        ui.roomLooks = !looksOff && flag(opt, "roomlooks", true);
        ui.wallDoodles = opt.getOrDefault("walldoodles", "off");
        ui.mapDoodles = flag(opt, "mapdoodles", true);
        ui.itemsDoodles = flag(opt, "itemsdoodles", true);
        ui.roomDoodles = flag(opt, "roomdoodles", true);
        ui.bgOverlay = flag(opt, "overlay", false);
        ui.mapFollow = "follow".equals(opt.get("mapzoom"));
        if (opt.containsKey("followroom")) ui.followRoom = Integer.parseInt(opt.get("followroom"));
        if (pos.size() > 0) ui.tab = pos.get(0);
        if (pos.size() > 1 && !pos.get(1).equals("-")) ui.settings = pos.get(1);
        if (pos.size() > 3 && pos.get(3).equals("open")) { ui.detail = true; ui.roomDetail = true; } // the item card opened
        if (pos.size() > 2 && pos.get(2).equals("speed")) { // the About page with the longest speed lines likely
            ui.viewW = 1240; ui.viewH = 1080; ui.viewScale = 1; ui.framesLastMinute = 3600; ui.frameMs = 12.4f;
            ui.transport = "UDP (sent on changes)"; ui.modVersion = "0.3.0";
            ui.modPerf = "0.85 ms a state, worst 12.5, worst frame 14.2";
            ui.controller = "Handed back in 0.4 s (first try, focusTopTask)";
        }
        String welcome = opt.get("welcome");
        if (welcome != null) {
            switch (welcome) {
                case "first": ui.firstDone = false; break;
                case "no_answer": ui.openedAt = now - 4 * 60_000; break;
                case "port": ui.foreignAt = now; break;
                case "mod_old": ui.outdated = "mod"; ui.everAnswered = true; break;
                case "app_old": ui.outdated = "app"; ui.everAnswered = true; break;
                case "controller": ui.tapForController = true; break;
                case "between": ui.everAnswered = true; break;
                case "death": ui.everAnswered = true; ui.runEnd = "loss"; break;
                case "win": ui.everAnswered = true; ui.runEnd = "win"; break;
                case "saved": ui.everAnswered = true; ui.runEnd = "saved"; break;
                default: break; // starting
            }
            ui.pinLine(welcome, Integer.parseInt(opt.getOrDefault("line", "0")), opt.getOrDefault("pic", "run"));
        }
        String info = opt.get("info");
        if ("challenge".equals(info)) ui.openChallengeInfo();
        else if (info != null && info.startsWith("curse")) ui.openCurseInfo(Integer.parseInt(info.substring(5)));
        if (opt.containsKey("under")) ui.lastOpened = opt.get("under");
        if (opt.containsKey("killer")) {
            String[] k = opt.get("killer").split("\\.");
            ui.killedBy = Json.parse("{\"type\":" + k[0] + ",\"variant\":" + (k.length > 1 ? k[1] : "0")
                    + ",\"subtype\":" + (k.length > 2 ? k[2] : "0") + "}");
        }
        if (state != null && opt.containsKey("pic")) ui.deathPic = opt.get("pic");
        String lang = opt.getOrDefault("lang", "en");
        Json.J words = Json.parse(new String(Files.readAllBytes(new File(art, "strings/" + lang + ".json").toPath()), "UTF-8"));
        Map<String, String> w = new HashMap<>();
        for (Map.Entry<String, Object> e : words.map().entrySet()) w.put(e.getKey(), (String) e.getValue());
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        int sx = 0, sy = 0;
        if (opt.containsKey("shift")) {
            String[] s = opt.get("shift").split(",");
            sx = Integer.parseInt(s[0]);
            sy = Integer.parseInt(s[1]);
        }
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        if (sx != 0 || sy != 0) {
            // as HudView: the floor under everything, reaching past the edges, and the frame moved
            g.setColor(new java.awt.Color(0x1D, 0x14, 0x10));
            g.fillRect(0, 0, 1240, 1080);
            g.translate(sx, sy);
        }
        DesktopPainter p = new DesktopPainter(art, g);
        Hud.draw(p, state, ui, new Words(w, items), now);
        g.dispose();
        DesktopPainter.applyGamma(img, opt.containsKey("gamma") ? Double.parseDouble(opt.get("gamma")) : 1);
        ImageIO.write(img, "png", new File(a[2]));
    }
}
