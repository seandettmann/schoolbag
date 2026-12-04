package io.github.seandettmann.schoolbag.core;

/**
 * Checks where the two pocket items slide from after the drop button (TabMap.swapSources),
 * off the device, with different items and with two of the same:
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.SwapCheck
 */
public final class SwapCheck {
    private static int bad;

    public static void main(String[] a) {
        // a swap of two different cards: each comes from the other's place
        check("different", new String[]{"card:1:0", "card:2:0"}, new String[]{"card:2:0", "card:1:0"}, 1, 0);
        // two of the same card: each stays where it is, none claims the same place twice
        check("identical", new String[]{"card:1:0", "card:1:0"}, new String[]{"card:1:0", "card:1:0"}, 0, 1);
        // the first used up, a new second arrives: the old second moves to the front, the new one fades in
        check("used up", new String[]{"card:1:0", "card:2:0"}, new String[]{"card:2:0", "card:3:0"}, 1, -1);
        // two of the same, then one used and a different one is next
        check("identical then different", new String[]{"card:1:0", "card:1:0"}, new String[]{"card:1:0", "card:2:0"}, 0, -1);
        // nothing before (no swap yet)
        check("none before", new String[]{"", ""}, new String[]{"card:1:0", "card:2:0"}, -1, -1);
        System.out.println(bad == 0 ? "SwapCheck: all passed" : "SwapCheck: " + bad + " FAILED");
        if (bad != 0) System.exit(1);
    }

    private static void check(String what, String[] before, String[] now, int want0, int want1) {
        int[] got = TabMap.swapSources(before, now);
        boolean ok = got[0] == want0 && got[1] == want1;
        if (!ok) bad++;
        System.out.println((ok ? "  ok   " : "  FAIL ") + what + ": from " + got[0] + ", " + got[1]);
    }
}
