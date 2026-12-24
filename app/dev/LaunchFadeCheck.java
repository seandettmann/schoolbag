package io.github.seandettmann.schoolbag.core;

import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * T141: the launch fade through Hud.draw, off the device: the black hold (parchment alone, no taps, one wake at the
 * deadline), 8 s after the mod's loading message, the wall then the contents, the two minute fallback, a tap, a run or a
 * loading run arriving in the hold, a restart's message, and a run ignoring it.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.LaunchFadeCheck <art bundle> <state.json (mod.heartsOnTop true)>
 */
public final class LaunchFadeCheck {
    private static int bad;
    private static RunFadeCheck.Rec p;
    private static Words w;

    private static void ok(boolean c, String what) {
        if (!c) bad++;
        System.out.println((c ? "  ok   " : "  FAIL ") + what);
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) < 0.01f; }

    private static float sm(double x) { x = Math.max(0, Math.min(1, x)); return (float) (x * x * (3 - 2 * x)); }

    private static Ui ui(long launched) {
        Ui ui = new Ui();
        ui.firstDone = true;
        ui.everAnswered = true;
        ui.tab = "map";
        ui.launch.start(launched);
        return ui;
    }

    private static void draw(Ui ui, Json.J s, long now) {
        p.reset();
        Hud.draw(p, s, ui, w, now);
    }

    /** The parchment alone on black, nothing to tap. */
    private static boolean blank(Ui ui) {
        return p.black() == 1f && p.parchmentAlone() && p.count("paper3ds") == 6 && ui.hits.isEmpty();
    }

    /** The wall and the page's contents at these opacities (0: not drawn). */
    private static boolean shows(float wall, float page) {
        return (wall == 0f ? p.of("wel_bg") < 0 : near(p.of("wel_bg"), wall)) && (page == 0f ? p.page() < 0 : near(p.page(), page));
    }

    /** From the hold's end at t: wall over 1500 ms, then contents over 600 ms, then the page as ever with its taps. */
    private static boolean fades(Ui ui, long t) {
        boolean good = true;
        draw(ui, null, t);
        good &= blank(ui);
        draw(ui, null, t + 750);
        good &= shows(sm(0.5), 0) && ui.hits.isEmpty() && ui.wakeAt == t + 750 + 33;
        draw(ui, null, t + 1500);
        good &= shows(1, 0);
        draw(ui, null, t + 1800);
        good &= shows(1, sm(0.5)) && ui.hits.isEmpty();
        draw(ui, null, t + 2100);
        good &= shows(1, 1) && p.black() == 0f && !ui.hits.isEmpty() && !ui.launch.active();
        return good;
    }

    public static void main(String[] a) throws Exception {
        java.io.File art = new java.io.File(a[0]);
        Json.J run = Json.parse(new String(Files.readAllBytes(new java.io.File(a[1]).toPath()), "UTF-8"));
        Json.J items = Json.parse(new String(Files.readAllBytes(new java.io.File(art, "data/items.json").toPath()), "UTF-8"));
        Json.J en = Json.parse(new String(Files.readAllBytes(new java.io.File(art, "strings/en.json").toPath()), "UTF-8"));
        Map<String, String> m = new HashMap<>();
        for (Map.Entry<String, Object> e : en.map().entrySet()) m.put(e.getKey(), (String) e.getValue());
        w = new Words(m, items);
        p = new RunFadeCheck.Rec(art);
        Json.J menu = Json.parse("{\"protocol\":1,\"inRun\":false}");

        Ui ui = ui(1000);
        draw(ui, null, 1000);
        ok(blank(ui), "launch: the parchment alone on black, no taps");
        ok(ui.wakeAt == 1000 + LaunchFade.FALLBACK, "the hold asks for one redraw, at the deadline");
        ok(!ui.tap(1180, 540), "no icon under a tap");
        draw(ui, menu, 60_000);
        ok(blank(ui), "a state from the menu changes nothing");

        ui.isaacLoaded(menu, 70_000);
        draw(ui, menu, 70_000);
        draw(ui, null, 70_800);
        ok(blank(ui) && ui.wakeAt == 78_000, "the message: still black, waking 8 s after it");
        draw(ui, null, 77_999);
        ok(blank(ui), "black until the 8 s are up");
        ok(fades(ui, 78_000), "then the wall over 1500 ms and the contents over 600 ms");

        ui = ui(1000);
        draw(ui, null, 1000 + 119_999);
        ok(blank(ui), "no message: black just short of two minutes");
        ok(fades(ui, 121_000), "no message: the same fade at two minutes");

        ui = ui(1000);
        draw(ui, null, 1000);
        ui.launch.tap(5000);
        ok(fades(ui, 5000), "a tap in the hold starts the fade at once");

        ui = ui(1000);
        draw(ui, null, 1000);
        draw(ui, run, 5000);
        ok(!ui.launch.active() && p.black() == 1f && p.page() < 0 && ui.runFade.running(), "a run in the hold: the run's own way in, from black, no page");
        draw(ui, run, 5000 + RunFade.IN_MS);
        ok(ui.runFade.settled() && p.hud() == 1f && p.black() == 0f, "...to the HUD in 1000 ms");

        ui = ui(1000);
        draw(ui, null, 1000);
        ui.runFade.loading = true;
        draw(ui, null, 5000);
        ok(!ui.launch.active() && blank(ui), "a loading run in the hold: black, no page");
        ui.runFade.loading = false;
        draw(ui, run, 6000);
        draw(ui, run, 6000 + RunFade.IN_MS);
        ok(ui.runFade.settled() && p.hud() == 1f, "...and its HUD when it arrives");

        ui = ui(1000);
        ui.launch.tap(1000);
        draw(ui, null, 10_000);
        draw(ui, menu, 20_000);
        ok(!ui.launch.active() && shows(1, 1), "settled on the page");
        ok(ui.isaacLoaded(menu, 30_000), "a later message outside a run is taken");
        draw(ui, menu, 30_000);
        ok(shows(1, 1) && ui.hits.isEmpty(), "restart: from the page as it was, no taps");
        draw(ui, menu, 30_150);
        ok(shows(1, 1 - sm(0.5)), "restart: the contents go over 300 ms");
        draw(ui, menu, 30_500);
        ok(shows(1 - sm(0.5), 0), "restart: the wall goes by 800 ms");
        draw(ui, menu, 30_800);
        ok(blank(ui) && ui.wakeAt == 38_000, "restart: black again until 8 s after the message");
        ok(fades(ui, 38_000), "restart: then the same fade");

        ui = ui(1000);
        ui.launch.tap(1000);
        draw(ui, run, 10_000);
        draw(ui, run, 20_000);
        ok(!ui.isaacLoaded(run, 30_000), "a message in a run is ignored");
        draw(ui, run, 30_100);
        ok(!ui.launch.active() && p.hud() == 1f && p.black() == 0f, "...and the HUD stays");
        ui.runFade.loading = true;
        ok(!ui.isaacLoaded(null, 40_000), "a message while a run loads is ignored");

        System.out.println(bad == 0 ? "all ok" : bad + " failed");
        if (bad != 0) System.exit(1);
    }
}
