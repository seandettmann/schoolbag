import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.RestartKey;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;

/**
 * T64: a tap on a tab icon in the right column (Map, Items, Notes has its own page since T74) selects that tab,
 * and a tap beside the icons selects nothing. T67: a tap on a tab that isn't open starts its Pop and counts as acted on
 * (the app buzzes for it), a tap on the open tab changes nothing and doesn't (no buzz); the Pop's scale stays
 * at 5x; Select (the game's Map button) returns to the Map from Items and Notes, in the map mode last used, with a Pop.
 * T88: the Settings tab and its Gamekid icon (settingsTab below).
 *   java -cp <classes> TabsCheck <art bundle> <state.json>
 */
public final class TabsCheck {
    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Json.J state = Json.parse(new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8"));
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Ui ui = new Ui();
        int bad = 0;
        float[][] taps = {{1160, 600, 0}, {1160, 740, 1}, {1160, 880, 2}, {1160, 600, 0}};
        String[] tabs = {"map", "items", "notes"};
        for (float[] t : taps) {
            draw(art, state, ui, items);
            String was = ui.tab;
            boolean hit = ui.tap(t[0], t[1]);
            String want = tabs[(int) t[2]];
            // acted on (the buzz) only when the tab changed; the open tab's icon again is quiet
            if (hit != !was.equals(want) || !ui.tab.equals(want)) { System.out.println("FAIL tap " + t[1] + ": hit " + hit + ", tab " + ui.tab + ", want " + want); bad++; }
        }
        draw(art, state, ui, items);
        ui.tab = "items";
        draw(art, state, ui, items);
        if (ui.tap(1160, 500) && !ui.tab.equals("items")) { System.out.println("FAIL a tap above the icons changed the tab to " + ui.tab); bad++; }
        bad += pop(art, state, items);
        bad += settingsTab(art, state, items);
        bad += pauseScreenCheck(art, state, items);
        bad += restartKey(art, state, items);
        System.out.println(bad == 0 ? "TabsCheck ok" : "TabsCheck FAILED");
        if (bad > 0) System.exit(1);
    }

    @SuppressWarnings("unchecked")
    private static void pause(Json.J state, boolean on) { ((java.util.Map<String, Object>) state.raw()).put("pauseMenu", on); }

    @SuppressWarnings("unchecked")
    private static void canRestart(Json.J state, boolean on) {
        java.util.Map<String, Object> mod = (java.util.Map<String, Object>) state.get("mod").raw();
        if (on) mod.put("canRestart", true); else mod.remove("canRestart");
    }

    /** T173: the R Key is there only paused and with a mod that can restart, and a hold ends with the pause. */
    private static int restartKey(File art, Json.J state, Json.J items) throws Exception {
        int bad = 0;
        final float GX = 1160, GY = 448, KX = 400, KY = 800;
        for (boolean can : new boolean[]{false, true}) {
            Ui ui = new Ui();
            canRestart(state, can);
            pause(state, false); draw(art, state, ui, items, 1000);
            pause(state, true); draw(art, state, ui, items, 2000); draw(art, state, ui, items, 2200);
            ui.tap(GX, GY);
            draw(art, state, ui, items, 2300);
            boolean took = ui.restart.down(KX, KY, 0, 2300);
            if (took != can) bad += fail((can ? "no R Key with a mod that can restart" : "an R Key with an older mod"));
            if (!can) continue;
            if (ui.restart.due(999, 3299, RestartKey.available(state, ui)) != 0) bad += fail("the R Key fired at 0.99 s");
            pause(state, false);
            if (ui.restart.due(1000, 3300, RestartKey.available(state, ui)) != 0) bad += fail("the R Key fired after the pause ended");
            draw(art, state, ui, items, 3300);
            ui.restart.up(3300);
            pause(state, true); draw(art, state, ui, items, 4000); draw(art, state, ui, items, 4200);
            ui.tap(GX, GY);
            draw(art, state, ui, items, 4300);
            if (!ui.restart.down(KX, KY, 5000, 4300) || ui.restart.due(6000, 5300, RestartKey.available(state, ui)) == 0) bad += fail("the R Key did not fire after 1.00 s");
            ui.restart.up(5300);
        }
        canRestart(state, false);
        pause(state, false);
        return bad;
    }

    @SuppressWarnings("unchecked")
    private static void screen(Json.J state, Object on) {
        java.util.Map<String, Object> m = (java.util.Map<String, Object>) state.raw();
        if (on == null) m.remove("pauseScreen"); else m.put("pauseScreen", on);
    }

    @SuppressWarnings("unchecked")
    private static void transition(Json.J state, Object t) {
        java.util.Map<String, Object> m = (java.util.Map<String, Object>) state.raw();
        if (t == null) m.remove("transition"); else m.put("transition", t);
    }

    /** T89: the icon follows pauseScreen; an older mod (no pauseScreen) falls back to pauseMenu and no transition. */
    private static int pauseScreenCheck(File art, Json.J state, Json.J items) throws Exception {
        int bad = 0;
        Object[][] cases = {
            // pauseMenu, pauseScreen (null: absent), transition (null: none), shown
            {true, false, null, false}, {true, true, null, true}, {true, null, "trapdoor", false}, {true, null, null, true}, {false, true, null, true},
        };
        for (Object[] c : cases) {
            Ui ui = new Ui();
            pause(state, false); screen(state, null); transition(state, null);
            draw(art, state, ui, items, 1000);
            pause(state, (Boolean) c[0]); screen(state, c[1]); transition(state, c[2]);
            draw(art, state, ui, items, 2000); draw(art, state, ui, items, 2200);
            boolean shown = ui.gkAlpha(2200) == 1f;
            if (shown != (Boolean) c[3]) bad += fail("pauseMenu " + c[0] + " pauseScreen " + c[1] + " transition " + c[2] + ": icon " + (shown ? "shown" : "hidden"));
        }
        // with Settings open, pauseScreen going false returns to the previous tab
        Ui ui = new Ui();
        ui.tab = "notes";
        pause(state, true); screen(state, true); transition(state, null);
        draw(art, state, ui, items, 1000); draw(art, state, ui, items, 1300);
        if (!ui.tap(1160, 448) || !ui.tab.equals("settings")) bad += fail("the icon did not open Settings on pauseScreen");
        draw(art, state, ui, items, 1400);
        screen(state, false);
        draw(art, state, ui, items, 1600);
        if (!ui.tab.equals("notes")) bad += fail("pauseScreen false left tab " + ui.tab + ", want notes");
        pause(state, false); screen(state, null); transition(state, null);
        return bad;
    }

    private static int fail(String what) { System.out.println("FAIL " + what); return 1; }

    /** T88: the Gamekid icon shows while pauseMenu is true (200 ms fade), opens the Settings tab, and the tab goes back when the game resumes. */
    private static int settingsTab(File art, Json.J state, Json.J items) throws Exception {
        int bad = 0;
        final float GX = 1160, GY = 448;
        Ui ui = new Ui();
        pause(state, false);
        draw(art, state, ui, items, 1000);
        if (ui.gkAlpha(1000) != 0 || ui.tap(GX, GY)) bad += fail("the Settings icon is there with the game not paused");
        pause(state, true);
        draw(art, state, ui, items, 2000);
        if (ui.gkAlpha(2000) != 0) bad += fail("the icon starts visible, alpha " + ui.gkAlpha(2000));
        draw(art, state, ui, items, 2100);
        float mid = ui.gkAlpha(2100);
        if (mid < 0.45f || mid > 0.55f) bad += fail("the icon is not half shown 100 ms in: " + mid);
        draw(art, state, ui, items, 2200);
        if (ui.gkAlpha(2200) != 1f || ui.gkAlpha(5000) != 1f) bad += fail("the icon is not fully shown 200 ms after pauseMenu: " + ui.gkAlpha(2200));
        // the icon sits in its own slot: x 1110 to 1210, y 385.5 to 515.5 once drawn (100 x 130, 5x); a tap beside it is not the icon's
        if (ui.tap(GX, 540) && ui.tab.equals("settings")) bad += fail("a tap under the icon opened Settings");
        ui = new Ui();
        for (String from : new String[]{"map", "items", "notes"}) {
            ui = new Ui();
            ui.tab = from;
            pause(state, false); draw(art, state, ui, items, 1000);
            pause(state, true); draw(art, state, ui, items, 2000); draw(art, state, ui, items, 2200);
            if (!ui.tap(GX, GY) || !ui.tab.equals("settings") || !ui.settingsFrom.equals(from)) { bad += fail("a tap on the icon from " + from + ": tab " + ui.tab); continue; }
            draw(art, state, ui, items, 2300);
            if (ui.tap(GX, GY)) bad += fail("a tap on the open Settings icon was acted on");
            // the game resumes: the tab it was opened from, the icon faded out
            pause(state, false);
            draw(art, state, ui, items, 3000);
            if (!ui.tab.equals(from)) bad += fail("resume from Settings left tab " + ui.tab + ", want " + from);
            if (ui.gkAlpha(3200) != 0f) bad += fail("the icon did not fade out");
            draw(art, state, ui, items, 3200);
            if (ui.tap(GX, GY)) bad += fail("the icon was tappable after resume");
        }
        // the choices: five taps and no back button; each sets its value, at both sets of places (without and with the R Key)
        for (boolean key : new boolean[]{false, true}) {
            ui = new Ui();
            canRestart(state, key);
            pause(state, true);
            draw(art, state, ui, items, 1000); draw(art, state, ui, items, 1300);
            ui.tap(GX, GY);
            draw(art, state, ui, items, 1400);
            int left = 0;
            for (Ui.Hit h : ui.hits) if (h.x < 1060) { left++; if (h.x < 230 || h.x + h.w > 982 || h.y < 280 || h.h < (key ? 100 : 80) || h.w < 100) bad += fail("a tap target out of place: " + h.x + "," + h.y + " " + h.w + "x" + h.h); }
            if (left != 5) bad += fail("Settings has " + left + " tap targets on the page, want its 5 choices (no Back)");
            // with the R Key the choices are side by side; without it (T179) Background's are stacked
            float hud = key ? 406 : 437;
            ui.tap(key ? 490 : 459, hud);
            if (ui.hideHud) bad += fail("On did not show the game's HUD");
            ui.tap(key ? 700 : 751, hud);
            if (!ui.hideHud) bad += fail("Off did not hide the game's HUD");
            float[] xs = key ? new float[]{680, 895, 385} : new float[]{606, 606, 606};
            float[] ys = key ? new float[]{612, 612, 612} : new float[]{780, 869, 694};
            String[] modes = {"dirt", "pale", "dynamic"};
            for (int i = 0; i < 3; i++) {
                ui.tap(xs[i], ys[i]);
                if (!ui.bgMode.equals(modes[i])) bad += fail("tapping " + modes[i] + " left Background at " + ui.bgMode);
                draw(art, state, ui, items, 1500 + i);
            }
        }
        // a swipe does not step off Settings, and Select returns to the Map
        draw(art, state, ui, items, 1600);
        ui.stepTab(1); ui.stepTab(-1);
        if (!ui.tab.equals("settings")) bad += fail("a swipe left Settings: " + ui.tab);
        ui.mapButton(state);
        if (!ui.tab.equals("map")) bad += fail("Select did not return to the Map from Settings");
        pause(state, false);
        return bad;
    }

    private static void draw(File art, Json.J state, Ui ui, Json.J items, long now) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Hud.draw(new DesktopPainter(art, g), state, ui, new Words(new HashMap<>(), items), now);
        g.dispose();
    }

    private static void draw(File art, Json.J state, Ui ui, Json.J items) throws Exception {
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Hud.draw(new DesktopPainter(art, g), state, ui, new Words(new HashMap<>(), items), 1000);
        g.dispose();
    }

    /** T67: the Pop and Select-to-Map. */
    private static int pop(File art, Json.J state, Json.J items) throws Exception {
        int bad = 0;
        float[] want = {5, 5, 5, 5};
        for (int f = 0; f < 4; f++) {
            float got = Hud.popScale(f * 50 + 10);
            if (got != want[f]) { System.out.println("FAIL Pop frame " + f + ": " + got + ", want " + want[f]); bad++; }
        }
        if (Hud.popScale(-5) != 5 || Hud.popScale(200) != 5 || Hud.popScale(100000) != 5) { System.out.println("FAIL the Pop does not end at 5x"); bad++; }
        float max = 0;
        for (long t = 0; t < 600; t += 5) max = Math.max(max, Hud.popScale(t));
        if (max != 5) { System.out.println("FAIL the Pop's largest frame is " + max + ", want 5"); bad++; }
        // through the Hud: tapping a tab starts the Pop at the next frame; the same tab again does not
        Ui ui = new Ui();
        draw(art, state, ui, items);
        boolean first = ui.tap(1160, 740);   // Items
        if (!first || !ui.tab.equals("items") || !ui.tabPrev.equals("map")) { System.out.println("FAIL a tap on Items: " + first + " " + ui.tab); bad++; }
        long before = ui.tabPopAt;
        draw(art, state, ui, items);
        if (ui.tabPopAt == before || ui.wakeAt == Long.MAX_VALUE) { System.out.println("FAIL the Pop did not start and ask for frames"); bad++; }
        boolean again = ui.tap(1160, 740);
        if (again || !ui.tab.equals("items")) { System.out.println("FAIL a tap on the open tab was acted on: " + again); bad++; }
        // Select from Items and Notes returns to the Map, in the view last used
        for (String from : new String[]{"items", "notes"}) {
            for (boolean follow : new boolean[]{false, true}) {
                ui = new Ui();
                ui.tab = from;
                ui.mapFollow = follow;
                ui.mapButton(state);
                if (!ui.tab.equals("map") || ui.mapFollow != follow || ui.tabPrev == null || !ui.tabPrev.equals(from)) {
                    System.out.println("FAIL Select from " + from + " (follow " + follow + "): tab " + ui.tab + ", follow " + ui.mapFollow); bad++;
                }
            }
        }
        return bad;
    }
}
