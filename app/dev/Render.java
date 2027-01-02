import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Painter;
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
 * With no run (state "-"), the welcome page; key=value pairs choose what it shows:
 *   welcome=<state>   starting, first, no_answer, port, mod_old, app_old, controller,
 *                     between, death, win or saved
 *   line=<n>          that state's line n (from 0); otherwise the first
 *   pic=<picture>     run, star, face, poop or dr<N> (a loading-screen drawing, N from docs/loading-drawings.md)
 *   under=<entry>     the pencil line under main (Settings), help or about
 *   transport=<name>  the app has read the mod that way (ui.transport, say Wi-Fi): Help's steps 1 and 2 are done
 *   appversion=<v>, modversion=<v>  the versions About shows
 *   With no run, the 5th argument may also be setup, controls, problems, perf or details; the tab icons are drawn at rest.
 *   perf=calm|noticeable|busy|slowpart   the mod's timing for Performance and Details (left out: "Measuring..."); slowpart adds Details'
 *                     Slowest part row. Those two pages get the stills' app numbers, which these change:
 *   framems=<ms>, battery=<percent>,<tenths of a degree C>|none, controller=<line> (Details' Controller row)
 *   seed=<n>          fixes the hand lettering's dice, so renders of one line match
 *   t=<ms>            the clock, for the picture's frame (167 to 333: its second frame)
 *   shift=<x>,<y>     the pixel shift, as HudView draws it (the frame is cut to the screen)
 *   killer=<type>.<variant>[.<subtype>]   what killed Isaac (the mod's death.killer), for the
 *                     death lines that name it
 * And for any page:
 *   challenge=<id>    a run on that challenge (the state's run.challenge)
 *   curses=<bits>     the floor's curses (floor.curses: 1 Darkness, 2 Labyrinth, 4 Lost, 8 Unknown, 16 Cursed, 32 Maze, 64 Blind, 128 Giant)
 *   info=challenge    the challenge's name and goal showing in the strip (tap on the header's challenge icon)
 *   info=curse<n>     the strip showing that curse's name (n from 0: Darkness; tap on its header icon)
 *   item=<id>         the Items tab with that collectible picked up (added to the run's items if missing) and selected
 *   formtap=<form>[/1]  the Items tab with that transformation tapped (its number: 0 Guppy ... 13 Stompy); /1 is Esau's
 *   moved=<n>         T154: the player's room becomes <n> after the strokes are drawn (they stay with their rooms)
 *   shelf=<n>[/1]     the first transformation on the Items tab's shelf (the "+" steps by 4, a twin's side arrow by 2); /1 is Esau's
 *   twin=<0|1>        Jacob & Esau: whose item sel= and "open" mean (0 Jacob)
 *   progress=<file>   a JSON file's object as the state's `progress` (character, marks, achievements), for the Notes tab's Next goal (N2)
 *   goaltap=<0|1>     the Next goal's tapped unlock (the left or the right icon)
 *   sel=<n>           the Items tab's selected item (its place among the cells, from 0; the default is the newest)
 *   page=<n>          the Items tab's page (from 0; the default is the selected item's); with the 4th argument "open" the panel is up
 *   detailscroll=<px> how far the open panel's description is scrolled
 *   roomtype=<n>      the room's type (room.type), for the backdrop: 2 shop, 3 error, 7 and 8 secret, 9 arcade, 10 curse,
 *                     12 library, 13 sacrifice, 14 devil, 15 angel, 18 isaac, 19 barren, 21 dice, 24 planetarium; others the default
 *   stats=<keys>      T217: the stats on in the left column, comma separated (speed,tears,damage,range,shotSpeed,luck,devil,angel,
 *                     planetarium; empty or left out: none, the default)
 *                     The Stats page: out of a run, the 5th argument "stats"; in a run, pause=1 tab settings and a tap= on STATS.
 *                     change= shows a change beside a stat that is on
 *   hidehud=0|1       Settings' "Hide the game's HUD" (ui.hideHud; default 1, On)
 *   bg=pale|dirt|dynamic   Settings > Backgrounds (default dynamic); backdrop=0 is the old name for pale
 *   stage=<n>         the floor (floor.stage), for the floor's look (1 Basement ... 12 Void, 13 Home)
 *   stagetype=<n>     floor.stageType (0 normal, 1 and 2 alternates, 4 and 5 the Repentance path)
 *   ascent=<i>        T102: the Ascent floor's climb step, 0 to 6 (floor.ascent), for the dawn light
 *   greed=1           a Greed Mode run (run.difficulty 2)
 *   mirrored=1        the mirror world (map.mirrored)
 *   mapzoom=follow|full   the Map tab's view (Select toggles): follow (the default) keeps the current room centred at zoom 7, full is the whole floor (ui.mapFollow)
 *   current=<n>       the room the player is in (map.current, a grid index; -1: off the map, as in a devil room)
 *   followroom=<n>    the last room on the map the player stood in (ui.followRoom), which follow view stays on when current is off the map
 *   roombackdrop=<id>|none   the room's backdrop id (room.backdrop); none leaves it out (a mod before 0.4.0)
 *   gamma=<value>     the game's Options.Gamma (0.5 to 1.5; state.options.gamma): the finished frame goes through
 *                     out = in ^ (1 / gamma) on each channel, as the app does (T26); 1.0 or none changes nothing
 *   gkms=<ms>         T97: with pause=1, how long ago the pause menu came up (default 300: fully faded in; 100 is mid-fade)
 *   easefrom=<n>,<ms> T97: the pocket items were only the first n of them until <ms> ago (the passive icon area's top is mid-ease)
 *   launch=<ms>       T141: the launch fade <ms> after it began (negative: the black hold); use with no run (-)
 *   pause=1           T88: the game's pause menu up (state.pauseMenu), the Settings icon shown above Map (tab "settings" is the Settings tab)
 *   key=1             T173: the mod can restart (state.mod.canRestart), so the paused Settings tab has the R Key
 *   keyheld=<ms>      with key=1 and a paused run on tab settings: the key touched that long ago;
 *   keyup=<ms>        ...and let go that long ago (after keyheld)
 *   change=<key>:<n>,...  T135: those stats just went up by n (down if negative), so their change shows: speed:0.1, planetarium:0.03
 *                     (Esau's own: tears/1:0.5)
 *   age=<ms>          T213: with change=, how old the change is (0: the notice's first, lifted frame; 4400 fading; 5000 the next two)
 *   decals=<hex>[~]|off  T103: the floor's ground decals on, with that seed (the roll Ui.decals would make), or off (the default)
 *   color=RRGGBB      T187: the chosen colour (with draw=1), picked (T212: the icon is the crayon); strokes drawn by these arguments take it
 *   popup=1           T187: the colour picker open (with draw=1; color= is left as it says)
 *   popupms=<ms>      T209: with popup=1, how long ago it was opened (default 1000: faded in; 100 is the page going, 200 the picker coming)
 *   strokes=ay        T187: the draw-colour mock-up's marks (red, one black; color= then applies to nothing else);
 *                     strokes=ayz adds its orange zigzag
 *   tap=<x>,<y>[;...]  taps, a frame before each (the stat log: tap=600,560 opens it, then a stat or a head)
 *   swipe=<n>[/<x>]   n swipes up (down if negative) after the taps, as on the Items tab and the stat log
 *   lang=<code>       the game's words in that language (strings/<code>.json); English otherwise
 */
public final class Render {
    /** The item=<id> mock: see the class comment. */
    @SuppressWarnings("unchecked")
    static void pickItem(File art, Json.J state, int id, Map<String, String> opt, java.util.List<String> pos) throws Exception {
        Map<String, Object> it = new java.util.LinkedHashMap<>();
        it.put("id", Double.valueOf(id));
        Json.J data = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        it.put("name", data.get("collectibles").get(String.valueOf(id)).get("name").str());
        java.util.List<Object> items = (java.util.List<Object>) state.get("players").at(0).get("items").raw();
        items.removeIf(o -> ((Number) ((Map<String, Object>) o).get("id")).intValue() == id);
        items.add(it); // the newest is the one selected
        if (pos.isEmpty()) pos.add("items");
    }

    /** One pencil stroke through the points, smoothed as the mock-ups' scribble() does (Chaikin, 3 rounds), drawn through Ink's touches. */
    static void stroke(io.github.seandettmann.schoolbag.core.Ink ink, float[][] pts) {
        java.util.List<float[]> l = new java.util.ArrayList<>(java.util.Arrays.asList(pts));
        for (int round = 0; round < 3; round++) {
            java.util.List<float[]> o = new java.util.ArrayList<>();
            o.add(l.get(0));
            for (int i = 0; i + 1 < l.size(); i++) {
                float[] p = l.get(i), q = l.get(i + 1);
                o.add(new float[]{0.75f * p[0] + 0.25f * q[0], 0.75f * p[1] + 0.25f * q[1]});
                o.add(new float[]{0.25f * p[0] + 0.75f * q[0], 0.25f * p[1] + 0.75f * q[1]});
            }
            o.add(l.get(l.size() - 1));
            l = o;
        }
        int tool = ink.tool;
        ink.tool = io.github.seandettmann.schoolbag.core.Ink.PENCIL;
        ink.begin(l.get(0)[0], l.get(0)[1]);
        for (float[] p : l) ink.move(p[0], p[1]);
        ink.end();
        ink.tool = tool;
    }

    /** strokes=ay: the T187 mock-up's marks on the Map; zigzag adds its custom-colour one. */
    static void ay(io.github.seandettmann.schoolbag.core.Ink ink, boolean zigzag) {
        int pen = ink.pen, color = ink.color;
        ink.pen = io.github.seandettmann.schoolbag.core.Ink.FINE;
        ink.color = 0xFFC4262E;
        float[][] heart = new float[61][];
        for (int i = 0; i <= 60; i++) {
            double t = i / 60.0 * 2 * Math.PI;
            heart[i] = new float[]{(float) (880 + 5.4 * 16 * Math.pow(Math.sin(t), 3)),
                    (float) (250 - 5.4 * (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)))};
        }
        line(ink, heart);
        float[][] ring = new float[51][];
        for (int i = 0; i <= 50; i++) {
            double a = i / 48.0 * 2 * Math.PI + 0.4;
            ring[i] = new float[]{(float) (385 + 108 * Math.cos(a)), (float) (542 + 100 * Math.sin(a))};
        }
        line(ink, ring);
        float[][][] red = {{{250, 760}, {300, 700}, {318, 640}}, {{280, 655}, {318, 640}, {322, 682}}, {{230, 700}, {228, 760}}, {{228, 790}, {229, 792}}};
        for (float[][] m : red) line(ink, m);
        ink.color = 0xFF372B2D;
        line(ink, new float[][]{{760, 600}, {810, 640}, {880, 625}, {930, 665}});
        ink.color = 0xFFC4262E;
        ink.pen = io.github.seandettmann.schoolbag.core.Ink.BOLD;
        line(ink, new float[][]{{770, 745}, {850, 825}});
        line(ink, new float[][]{{850, 745}, {770, 825}});
        line(ink, new float[][]{{420, 800}, {500, 785}, {590, 802}, {690, 788}});
        if (zigzag) {
            ink.pen = io.github.seandettmann.schoolbag.core.Ink.FINE;
            ink.color = 0xFFE06A1E;
            line(ink, new float[][]{{470, 905}, {530, 865}, {590, 915}, {650, 868}, {720, 905}});
        }
        ink.pen = pen;
        ink.color = color;
    }

    /** strokes=modes: the T153 mock-up's bomb (Bold outline, Shade inside) and note (Fine), on the Map's right and left. */
    static void modes(io.github.seandettmann.schoolbag.core.Ink ink) {
        int pen = ink.pen;
        ink.pen = io.github.seandettmann.schoolbag.core.Ink.SHADE;
        line(ink, arc(850, 560, 85, 80, -20, 110));
        ink.pen = io.github.seandettmann.schoolbag.core.Ink.BOLD;
        line(ink, arc(850, 560, 125, 120, 0, 360));
        line(ink, new float[][]{{893, 450}, {920, 395}, {965, 385}});
        ink.pen = io.github.seandettmann.schoolbag.core.Ink.FINE;
        float[][][] fine = {{{975, 350}, {985, 320}}, {{995, 385}, {1018, 378}}, {{995, 355}, {1012, 335}}, {{780, 520}, {800, 495}, {825, 482}},
                {{760, 745}, {940, 745}}, {{915, 720}, {945, 745}, {915, 770}}, arc(263, 435, 85, 75, -30, 335), {{250, 565}, {263, 520}},
                {{248, 540}, {263, 518}, {282, 538}}};
        for (float[][] f : fine) line(ink, f);
        ink.pen = pen;
    }

    static float[][] arc(float cx, float cy, float rx, float ry, double from, double to) {
        float[][] o = new float[61][];
        for (int i = 0; i <= 60; i++) {
            double a = Math.toRadians(from + (to - from) * i / 60);
            o[i] = new float[]{(float) (cx + rx * Math.cos(a)), (float) (cy + ry * Math.sin(a))};
        }
        return o;
    }

    /** One pencil stroke straight through the points. */
    static void line(io.github.seandettmann.schoolbag.core.Ink ink, float[][] pts) {
        ink.tool = io.github.seandettmann.schoolbag.core.Ink.PENCIL;
        ink.begin(pts[0][0], pts[0][1]);
        for (float[] p : pts) ink.move(p[0], p[1]);
        ink.end();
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
        if (state != null && opt.containsKey("challenge")) ((Map<String, Object>) state.get("run").raw()).put("challenge", Double.valueOf(opt.get("challenge")));
        if (state != null && opt.containsKey("curses")) ((Map<String, Object>) state.get("floor").raw()).put("curses", Double.valueOf(opt.get("curses")));
        if (state != null && opt.containsKey("roomtype")) ((Map<String, Object>) state.get("room").raw()).put("type", Double.valueOf(opt.get("roomtype")));
        if (state != null && opt.containsKey("stage")) ((Map<String, Object>) state.get("floor").raw()).put("stage", Double.valueOf(opt.get("stage")));
        if (state != null && opt.containsKey("stagetype")) ((Map<String, Object>) state.get("floor").raw()).put("stageType", Double.valueOf(opt.get("stagetype")));
        if (state != null && opt.containsKey("ascent")) ((Map<String, Object>) state.get("floor").raw()).put("ascent", Double.valueOf(opt.get("ascent")));
        if (state != null && opt.containsKey("greed")) ((Map<String, Object>) state.get("run").raw()).put("difficulty", Double.valueOf(2));
        if (state != null && opt.containsKey("mirrored")) ((Map<String, Object>) state.get("map").raw()).put("mirrored", Boolean.TRUE);
        if (state != null && opt.containsKey("current")) ((Map<String, Object>) state.get("map").raw()).put("current", Double.valueOf(opt.get("current")));
        if (state != null && opt.containsKey("roombackdrop")) {
            Map<String, Object> room = (Map<String, Object>) state.get("room").raw();
            if ("none".equals(opt.get("roombackdrop"))) room.remove("backdrop"); else room.put("backdrop", Double.valueOf(opt.get("roombackdrop")));
        }
        if (state != null && opt.containsKey("item")) pickItem(art, state, Integer.parseInt(opt.get("item")), opt, pos);
        long now = Long.parseLong(opt.getOrDefault("t", "1000"));
        Ui ui = new Ui();
        ui.appVersion = "0.1.0";
        ui.openedAt = now;
        ui.firstDone = true;
        if (opt.containsKey("launch")) {
            long ms = Long.parseLong(opt.get("launch"));
            ui.launch.start(now);
            if (ms >= 0) ui.launch.tap(now - ms);
        }
        // Settings > Backgrounds: bg=pale|dirt|dynamic (the default); backdrop=0 is the old name for pale
        if (opt.containsKey("stats")) ui.loadStats(opt.get("stats"));
        if (opt.containsKey("hidehud")) ui.hideHud = !"0".equals(opt.get("hidehud"));
        ui.bgMode = "0".equals(opt.get("backdrop")) ? "pale" : opt.getOrDefault("bg", "dynamic");
        if (opt.containsKey("decals") && !"off".equals(opt.get("decals"))) {
            String d = opt.get("decals");   // hex seed; a trailing "~" is very sparse
            boolean very = d.endsWith("~");
            ui.decals.force(true, (int) Long.parseLong(very ? d.substring(0, d.length() - 1) : d, 16), very ? io.github.seandettmann.schoolbag.core.Decals.VERY_SPARSE : io.github.seandettmann.schoolbag.core.Decals.SPARSE);
        }
        ui.mapFollow = !"full".equals(opt.get("mapzoom"));
        if (opt.containsKey("followroom")) ui.followRoom = Integer.parseInt(opt.get("followroom"));
        if (pos.size() > 0) ui.tab = pos.get(0);
        if (pos.size() > 1 && !pos.get(1).equals("-")) ui.settings = pos.get(1);
        if (opt.containsKey("formtap")) {
            String[] k = opt.get("formtap").split("/");
            ui.formOpen = Integer.parseInt(k[0]);
            ui.formTwin = k.length > 1 ? Integer.parseInt(k[1]) : 0;
        }
        if (opt.containsKey("shelf")) {
            String[] k = opt.get("shelf").split("/");
            ui.shelfFirst[k.length > 1 ? Integer.parseInt(k[1]) : 0] = Integer.parseInt(k[0]);
        }
        if (opt.containsKey("twin")) ui.selTwin = Integer.parseInt(opt.get("twin"));
        if (state != null && opt.containsKey("progress"))
            ((Map<String, Object>) state.raw()).put("progress", Json.parse(new String(Files.readAllBytes(new File(opt.get("progress")).toPath()), "UTF-8")).raw());
        if (opt.containsKey("goaltap")) ui.goalTap = Integer.parseInt(opt.get("goaltap"));
        if (opt.containsKey("sel")) ui.sel = Integer.parseInt(opt.get("sel"));
        if (opt.containsKey("page")) ui.itemsPage = Integer.parseInt(opt.get("page"));
        if (opt.containsKey("detailscroll")) ui.detailScroll = Integer.parseInt(opt.get("detailscroll"));
        if (pos.size() > 3 && pos.get(3).equals("open")) { ui.detail = true; } // the item card opened
        if (pos.size() > 2 && pos.get(2).equals("speed")) { // the About page with the longest speed lines likely
            ui.viewW = 1240; ui.viewH = 1080; ui.viewScale = 1; ui.framesLastMinute = 3600; ui.frameMs = 12.4f;
            ui.transport = "Wi-Fi"; ui.readMs = 11f; ui.modVersion = "0.7.2";
            ui.controller = "Handed back on try 1";
            ui.batteryPct = 78; ui.batteryTenthsC = 310;
        }
        // T171: Performance and its Details, with the stills' numbers
        if ("perf".equals(ui.settings) || "details".equals(ui.settings)) {
            ui.viewW = 1240; ui.viewH = 1080; ui.viewScale = 1; ui.framesLastMinute = 42; ui.readMs = 0.4f;
            ui.frameMs = Float.parseFloat(opt.getOrDefault("framems", "3.1"));
            String bat = opt.getOrDefault("battery", "78,310");
            if (!"none".equals(bat)) { ui.batteryPct = Integer.parseInt(bat.split(",")[0]); ui.batteryTenthsC = Integer.parseInt(bat.split(",")[1]); }
            ui.controller = opt.getOrDefault("controller", "");
        }
        if (opt.containsKey("perf")) {
            String k = opt.get("perf");
            double render = k.equals("busy") ? 4.6 : k.equals("noticeable") ? 2.0 : 0.4, update = k.equals("busy") ? 1.4 : k.equals("noticeable") ? 1.4 : 0.2;
            ui.perf = Json.parse("{\"avgMs\":0.4,\"maxMs\":1.1,\"frameMaxMs\":1.3,\"renderAvgMs\":" + render + ",\"updateAvgMs\":" + update
                    + ",\"drawAvgMs\":0.3,\"drawMaxMs\":1.2,\"updateMaxMs\":0.9,\"scanMaxMs\":" + (k.equals("slowpart") ? 6.8 : 0.2)
                    + ",\"leftoversMaxMs\":0.1,\"saveMaxMs\":0.4,\"bossBarsMaxMs\":0.3,\"luaKb\":6349}");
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
        if (opt.containsKey("transport")) ui.transport = opt.get("transport");
        if (opt.containsKey("appversion")) ui.appVersion = opt.get("appversion");
        if (opt.containsKey("modversion")) ui.modVersion = opt.get("modversion");
        if (opt.containsKey("under")) ui.lastOpened = opt.get("under");
        if (opt.containsKey("killer")) {
            String[] k = opt.get("killer").split("\\.");
            ui.killedBy = Json.parse("{\"type\":" + k[0] + ",\"variant\":" + (k.length > 1 ? k[1] : "0")
                    + ",\"subtype\":" + (k.length > 2 ? k[2] : "0") + "}");
        }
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
        if (state != null && "1".equals(opt.get("key"))) ((Map<String, Object>) state.get("mod").raw()).put("canRestart", Boolean.TRUE);
        if (state != null && opt.containsKey("easefrom")) {   // T97: a frame drawn with fewer pocket items, then the real ones `ms` ago
            String[] k = opt.get("easefrom").split(",");
            java.util.List<Object> pk = (java.util.List<Object>) state.get("players").at(0).get("pockets").raw();
            java.util.List<Object> all = new java.util.ArrayList<>(pk);
            while (pk.size() > Integer.parseInt(k[0])) pk.remove(pk.size() - 1);
            Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), state, ui, new Words(w, items), now - Long.parseLong(k[1]) - 16);
            pk.clear(); pk.addAll(all);
            Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), state, ui, new Words(w, items), now - Long.parseLong(k[1]));
        }
        if (state != null && opt.containsKey("change")) {   // T124: a frame with the old values first
            Json.J before = Json.parse(new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8"));
            for (String c : opt.get("change").split(",")) {
                String[] k = c.split(":");
                String key = k[0].replace("/1", "");
                Map<String, Object> m = (Map<String, Object>) (before.get("chances").has(key) ? before.get("chances")
                        : before.get("players").at(k[0].endsWith("/1") ? 1 : 0).get("stats")).raw();
                m.put(key, ((Number) m.get(key)).doubleValue() - Double.parseDouble(k[1]));
            }
            Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), before, ui, new Words(w, items), now - Long.parseLong(opt.getOrDefault("age", "0")) - 400);
            if (opt.containsKey("age"))   // T213: the change noticed that long before the frame saved
                Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), state, ui, new Words(w, items), now - Long.parseLong(opt.get("age")));
        }
        if (state != null && "1".equals(opt.get("pause"))) {   // T88: the game's pause menu up, the Gamekid icon already faded in (a frame 300 ms before)
            ((Map<String, Object>) state.raw()).put("pauseMenu", Boolean.TRUE);
            Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), state, ui, new Words(w, items), now - Long.parseLong(opt.getOrDefault("gkms", "300")));
        }
        // W2: draw mode (draw=1; out of a run on the waiting page, in a run on the tab), the pencil's mode (pen=fine|bold|shade), the
        // tool (tool=eraser, eraser=1|2|3), the mock-ups' strokes (strokes=mock; strokes=modes is T153's picture, all three looks) and
        // the eraser's ring (ring=x,y), all through Ink as the touches would be
        if (opt.containsKey("draw") || opt.containsKey("strokes") || opt.containsKey("tool") || opt.containsKey("ring")) {
            io.github.seandettmann.schoolbag.core.Ink ink = ui.ink;
            boolean inRun = state != null && state.get("inRun").bool();
            if (inRun) Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), state, ui, new Words(w, items), now - 16);   // T154: the map is where a touch finds it
            ink.inRun = inRun; ink.page = ui.tab;
            if ("1".equals(opt.get("draw"))) { if (inRun) ink.drawIn = true; else ink.drawOut = true; }
            if (opt.containsKey("pen")) ink.pen = java.util.Arrays.asList("fine", "bold", "shade").indexOf(opt.get("pen"));
            if (opt.containsKey("color")) { ink.color = 0xFF000000 | Integer.parseInt(opt.get("color"), 16); ink.picked = true; }
            if (opt.containsKey("strokes") && opt.get("strokes").startsWith("ay")) {
                if (inRun) ink.drawIn = true; else ink.drawOut = true;
                ay(ink, "ayz".equals(opt.get("strokes")));
            } else if ("modes".equals(opt.get("strokes"))) {
                if (inRun) ink.drawIn = true; else ink.drawOut = true;
                modes(ink);
            } else if (opt.containsKey("strokes")) {
                if (inRun) { ink.drawIn = true; stroke(ink, new float[][]{{430, 500}, {470, 470}, {540, 470}, {580, 520}, {550, 590}, {470, 600}, {430, 560}, {440, 510}}); stroke(ink, new float[][]{{600, 700}, {680, 760}, {760, 820}}); }
                else { ink.drawOut = true; stroke(ink, new float[][]{{300, 420}, {360, 380}, {440, 400}, {470, 470}, {420, 520}, {340, 500}, {330, 440}, {390, 430}}); stroke(ink, new float[][]{{520, 600}, {620, 560}, {700, 610}, {790, 570}, {860, 620}}); stroke(ink, new float[][]{{380, 700}, {450, 760}, {560, 740}, {640, 800}, {760, 780}}); }
                if (!"1".equals(opt.get("draw"))) { if (inRun) ink.drawIn = false; else ink.drawOut = false; }
            }
            if ("eraser".equals(opt.get("tool"))) ink.tool = io.github.seandettmann.schoolbag.core.Ink.ERASER;
            if (opt.containsKey("eraser")) ink.size = Integer.parseInt(opt.get("eraser")) - 1;
            if ("1".equals(opt.get("popup"))) {
                int c = ink.color;
                ink.tapBaby();
                if (opt.containsKey("color")) ink.color = c;
                // T209: a frame as the fade starts, popupms before the one saved (300 and up: all in)
                Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), state, ui, new Words(w, items), now - Long.parseLong(opt.getOrDefault("popupms", "1000")));
            }
            if (opt.containsKey("ring")) { String[] c = opt.get("ring").split(","); ink.previewRing(Float.parseFloat(c[0]), Float.parseFloat(c[1])); }
        }
        if (state != null && opt.containsKey("moved")) ((Map<String, Object>) state.get("map").raw()).put("current", Double.valueOf(opt.get("moved")));
        // a page open outside a run: a frame a second before, so the tab icons' Pop is over
        if (state == null && !"none".equals(ui.settings))
            Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), state, ui, new Words(w, items), now - 1000);
        if (state != null && opt.containsKey("keyheld")) {   // T173: a frame to find the key, then a touch on it
            Hud.draw(new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics()), state, ui, new Words(w, items), now);
            long up = Long.parseLong(opt.getOrDefault("keyup", "-1")), held = Long.parseLong(opt.get("keyheld"));
            long downAt = now - held - Math.max(0, up);
            if (!ui.restart.down(400, 800, 0, downAt)) throw new IllegalStateException("no R Key to hold");
            if (up >= 0) ui.restart.up(now - up);
        }
        if (opt.containsKey("tap") || opt.containsKey("swipe")) {
            Painter off = new DesktopPainter(art, new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB).createGraphics());
            Hud.draw(off, state, ui, new Words(w, items), now - 2000);
            for (String t : opt.getOrDefault("tap", "").split(";")) {
                if (t.isEmpty()) continue;
                String[] c = t.split(",");
                if (!ui.tap(Float.parseFloat(c[0]), Float.parseFloat(c[1]))) throw new IllegalStateException("nothing to tap at " + t);
                Hud.draw(off, state, ui, new Words(w, items), now - 1500);
            }
            if (opt.containsKey("swipe")) {
                String[] k = opt.get("swipe").split("/");
                int n = Integer.parseInt(k[0]);
                for (int i = 0; i < Math.abs(n); i++) {
                    ui.scroll(Integer.signum(n), k.length > 1 ? Float.parseFloat(k[1]) : 600);
                    Hud.draw(off, state, ui, new Words(w, items), now - 1000);
                }
            }
        }
        Hud.draw(p, state, ui, new Words(w, items), now);
        g.dispose();
        DesktopPainter.applyGamma(img, opt.containsKey("gamma") ? Double.parseDouble(opt.get("gamma")) : 1);
        ImageIO.write(img, "png", new File(a[2]));
    }
}
