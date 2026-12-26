package io.github.seandettmann.schoolbag.core;

/**
 * T173: the R Key's hold: 0.99 s and 1.00 s, one post per hold, lifting early, sliding off, a second finger,
 * the pause ending, a refused restart, no key with an older mod, and the key's steps down and up.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.RestartKeyCheck
 */
public final class RestartKeyCheck {
    static int failures = 0;

    static void is(String what, Object got, Object want) {
        if (want.equals(got)) return;
        failures++;
        System.out.println("FAIL " + what + ": " + got + " (wanted " + want + ")");
    }

    static RestartKey key() {
        RestartKey k = new RestartKey();
        k.area = new float[]{200, 726, 700, 180};
        return k;
    }

    static RestartKey pressed() {
        RestartKey k = key();
        k.down(300, 800, 0, 0);
        return k;
    }

    static Json.J state(boolean paused, String mod) throws Exception {
        return Json.parse("{\"inRun\":true,\"pauseMenu\":" + paused + ",\"mod\":{" + mod + "}}");
    }

    public static void main(String[] a) throws Exception {
        RestartKey k = pressed();
        is("0.99 s", k.due(999, 999, true), 0);
        is("1.00 s", k.due(1000, 1000, true) > 0, true);
        is("one post per hold", k.due(1500, 1500, true), 0);
        is("...the key stays down", k.depth(5000), 3);
        is("...and the lift is no tap", k.up(5000), true);

        k = pressed();
        is("lifted early: the touch was the key's", k.up(500), true);
        is("...nothing sent", k.due(1000, 1000, true), 0);

        k = pressed();
        k.move(890, 800, 100);
        is("moving on the words keeps it", k.due(1000, 1000, true) > 0, true);
        k = pressed();
        k.move(300, 700, 100);
        k.move(300, 800, 200);   // back on: still off
        is("slid off", k.due(1000, 1000, true), 0);
        is("...the key comes up", k.depth(1000), 0);

        k = pressed();
        k.cancel(500);
        is("a second finger", k.due(1000, 1000, true), 0);

        k = pressed();
        is("the pause ends mid-hold", k.due(1000, 1000, false), 0);
        is("...and stays off if it comes back", k.due(1100, 1100, true), 0);

        k = key();
        is("a touch beside the key isn't its", k.down(300, 600, 0, 0), false);
        is("...nothing sent", k.due(1000, 1000, true), 0);

        k = pressed();
        int send = k.due(1000, 1000, true);
        k.failed(send, 1200);
        is("refused: the key comes up", k.depth(2000), 0);
        k = pressed();
        int old = k.due(1000, 1000, true);
        k.up(1100);
        k.down(300, 800, 2000, 2000);
        k.failed(old, 2100);
        is("an old refusal leaves a new hold alone", k.depth(2500), 3);

        is("paused, a mod that can", RestartKey.offered(state(true, "\"canRestart\":true")), true);
        is("an older mod", RestartKey.offered(state(true, "")), false);
        is("not paused", RestartKey.offered(state(false, "\"canRestart\":true")), false);

        k = pressed();
        is("down: the steps", k.depth(0) + "," + k.depth(39) + "," + k.depth(40) + "," + k.depth(80) + "," + k.depth(900), "1,1,2,3,3");
        k.up(1000);
        is("up: the steps", k.depth(1000) + "," + k.depth(1040) + "," + k.depth(1080), "2,1,0");

        System.out.println(failures == 0 ? "RestartKeyCheck ok" : failures + " failures");
        if (failures > 0) System.exit(1);
    }
}
