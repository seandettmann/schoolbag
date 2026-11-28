package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Isaac's lines under the welcome page's title, one for each time the page
 * appears, picked for what's going on: Isaac starting up, between runs, after
 * a death, a win or a save and quit, the first time ever, or a problem. Every
 * line is in Isaac's voice; the tone (plain, sad, scared, funny or dark) varies.
 * Approved one by one by Sean, Nov 28 2026 (the Sheet "Schoolbag: subtitle
 * lines", its Final line column).
 *
 * Each state's lines are dealt like a shuffled deck, kept across restarts, so
 * every line shows before any repeats, and never two dark ones in a row.
 */
final class Lines {
    private Lines() {}

    // the states, in the order the welcome page checks them (see Pages.state)
    static final String CONTROLLER = "controller", APP_OLD = "app_old", MOD_OLD = "mod_old", PORT = "port",
            NO_ANSWER = "no_answer", FIRST = "first", STARTING = "starting", DEATH = "death", WIN = "win",
            SAVED = "saved", BETWEEN = "between";

    static final class Line {
        final String state, text, tone, picture;

        Line(String state, String tone, String text, String picture) {
            this.state = state; this.tone = tone; this.text = text; this.picture = picture;
        }

        /** Says who killed Isaac: only when the app knows. */
        boolean killer() { return text.contains("{KILLER}"); }

        boolean dark() { return "dark".equals(tone); }
    }

    private static Line l(String state, String tone, String text) { return new Line(state, tone, text, null); }

    /** A line that only goes with one of the loading pictures (run, star, face, poop). */
    private static Line l(String state, String tone, String text, String picture) { return new Line(state, tone, text, picture); }

    static final Line[] ALL = {
            // Isaac starting up: the app is open and the mod hasn't answered yet
            l(STARTING, "funny", "WAIT, I'M PUTTING MY SHOES ON..."),
            l(STARTING, "scared", "I HEAR MOM UPSTAIRS..."),
            l(STARTING, "plain", "I'M DRAWING A MAP..."),
            l(STARTING, "plain", "I'M LOOKING FOR MY CRAYONS..."),
            l(STARTING, "funny", "I CAN'T FIND MY OTHER SOCK..."),
            l(STARTING, "scared", "MOM IS PRAYING AGAIN..."),
            l(STARTING, "plain", "I'M STILL WAKING UP..."),
            l(STARTING, "dark", "SOMETHING IS DOWN THERE..."),
            l(STARTING, "sad", "I'M PUTTING ON MY BRAVE FACE..."),
            l(STARTING, "dark", "MOM HEARD THE VOICE AGAIN..."),
            l(STARTING, "funny", "I'M RUNNING LATE...", "run"),
            l(STARTING, "funny", "I'M IN THE BATHROOM...", "poop"),
            l(STARTING, "sad", "I'M CRYING AGAIN...", "face"),
            l(STARTING, "dark", "I DREW A STAR. IT LOOKS WEIRD...", "star"),
            l(STARTING, "sad", "I'M SAYING MY PRAYERS..."),
            l(STARTING, "scared", "I'M HIDING UNDER THE BED..."),
            l(STARTING, "dark", "MOM IS SHARPENING SOMETHING..."),
            l(STARTING, "sad", "I'M TRYING NOT TO CRY..."),
            l(STARTING, "scared", "THE NIGHT LIGHT IS FLICKERING..."),
            l(STARTING, "dark", "GOD IS TALKING TO MOM AGAIN..."),
            l(STARTING, "scared", "TIPTOEING PAST MOM'S ROOM..."),
            l(STARTING, "sad", "I'M PACKING. I'M NOT COMING BACK..."),

            // between runs, with no news of how the last one went
            l(BETWEEN, "plain", "CAN WE GO AGAIN?"),
            l(BETWEEN, "scared", "I'M READY. I THINK."),
            l(BETWEEN, "scared", "I DON'T WANT TO GO BACK DOWN THERE."),
            l(BETWEEN, "scared", "MOM STOPPED YELLING."),
            l(BETWEEN, "plain", "I FOUND MORE CRAYONS."),
            l(BETWEEN, "funny", "ONE MORE. JUST ONE."),
            l(BETWEEN, "sad", "I'LL BE BRAVE THIS TIME."),
            l(BETWEEN, "plain", "I DREW YOU A PICTURE."),
            l(BETWEEN, "dark", "MOM SAYS GOD IS WATCHING."),
            l(BETWEEN, "funny", "MY TUMMY HURTS. LET'S GO ANYWAY."),
            l(BETWEEN, "dark", "THEY'RE WAITING FOR ME."),
            l(BETWEEN, "sad", "I DON'T WANT TO DIE AGAIN."),
            l(BETWEEN, "scared", "IT'S COLD DOWN THERE."),
            l(BETWEEN, "dark", "I CAN STILL HEAR THEM."),
            l(BETWEEN, "scared", "MOM IS LISTENING AT THE DOOR."),
            l(BETWEEN, "sad", "I LEFT A LIGHT ON FOR US."),
            l(BETWEEN, "sad", "WILL YOU STAY WITH ME?"),
            l(BETWEEN, "scared", "I'M SCARED, BUT I'LL GO."),
            l(BETWEEN, "sad", "HOLD MY HAND?"),
            l(BETWEEN, "scared", "I CAN HEAR SCRATCHING."),

            // after a death
            l(DEATH, "sad", "DEAR DIARY, TODAY I DIED."),
            l(DEATH, "plain", "CAN WE TRY AGAIN?"),
            l(DEATH, "sad", "I WAS SO CLOSE."),
            l(DEATH, "sad", "THAT HURT."),
            l(DEATH, "scared", "I'M OKAY. I'M OKAY."),
            l(DEATH, "funny", "I THINK I NEED MORE HEARTS."),
            l(DEATH, "sad", "I'LL DO BETTER."),
            l(DEATH, "plain", "{KILLER} GOT ME."),
            l(DEATH, "sad", "I DON'T LIKE {KILLER}."),
            l(DEATH, "funny", "{KILLER} WAS MEAN TO ME."),
            l(DEATH, "funny", "I'M TELLING ON {KILLER}."),
            l(DEATH, "dark", "I SAW A LIGHT. THEN NOTHING."),
            l(DEATH, "dark", "EVERYTHING WENT DARK."),
            l(DEATH, "funny", "I SHOULD HAVE TAKEN THE PILL."),
            l(DEATH, "funny", "I SHOULD NOT HAVE TAKEN THE PILL."),
            l(DEATH, "scared", "I HID IN THE WRONG ROOM."),
            l(DEATH, "sad", "WHY IS EVERYONE SO MEAN?"),
            l(DEATH, "plain", "AGAIN? OKAY."),
            l(DEATH, "scared", "IT WAS RIGHT BEHIND ME."),
            l(DEATH, "scared", "IT WAS SO DARK."),
            l(DEATH, "sad", "I TRIED SO HARD."),
            l(DEATH, "dark", "WHY DID GOD LET THAT HAPPEN?"),
            l(DEATH, "scared", "THAT WAS SCARY."),
            l(DEATH, "sad", "IT HAPPENED SO FAST."),
            l(DEATH, "dark", "IT DIDN'T EVEN HURT."),
            l(DEATH, "scared", "I CAN STILL FEEL IT."),

            // after a win
            l(WIN, "plain", "I DID IT! I THINK."),
            l(WIN, "plain", "DEAR DIARY, TODAY I WON."),
            l(WIN, "scared", "IS IT OVER NOW?"),
            l(WIN, "sad", "I'M NOT SCARED ANYMORE."),
            l(WIN, "funny", "I WANT A STICKER."),
            l(WIN, "dark", "MOM WON'T YELL ANYMORE."),
            l(WIN, "plain", "I WON! CAN WE GO AGAIN?"),
            l(WIN, "sad", "I WON. WHY AM I STILL SCARED?"),
            l(WIN, "sad", "I GREW UP A LITTLE."),
            l(WIN, "dark", "EVEN GOD LOOKED SURPRISED."),
            l(WIN, "funny", "I'M PUTTING THIS ON THE FRIDGE."),
            l(WIN, "plain", "I WAS BRAVE THE WHOLE TIME."),

            // after a save and quit (a run in progress, then silence)
            l(SAVED, "sad", "I'M WHERE YOU LEFT ME. CONTINUE?"),
            l(SAVED, "scared", "I'M STILL HIDING. CONTINUE?"),
            l(SAVED, "funny", "I LEFT MY STUFF. CONTINUE?"),
            l(SAVED, "scared", "DON'T LEAVE ME THERE. CONTINUE?"),
            l(SAVED, "funny", "I'M HOLDING MY BREATH. CONTINUE?"),
            l(SAVED, "plain", "WE WEREN'T DONE. CONTINUE?"),
            l(SAVED, "scared", "DON'T LEAVE ME IN THE DARK. CONTINUE?"),
            l(SAVED, "sad", "I'M ALL ALONE HERE. CONTINUE?"),
            l(SAVED, "sad", "DON'T FORGET ME. CONTINUE?"),

            // the first time ever: point to Help
            l(FIRST, "plain", "HI. I'M ISAAC. TAP HELP."),
            l(FIRST, "scared", "SHH. MOM'S ASLEEP. TAP HELP."),

            // problems; each keeps its instruction whole
            l(NO_ANSWER, "plain", "IS THE MOD ON? IS --LUADEBUG SET?"),
            l(NO_ANSWER, "scared", "I CAN'T HEAR THE GAME. IS --LUADEBUG SET?"),
            l(PORT, "plain", "ANOTHER MOD IS IN MY SPOT. TURN IT OFF."),
            l(PORT, "scared", "ANOTHER MOD HEARS ME. TURN IT OFF."),
            l(MOD_OLD, "plain", "MY MOD IS OLD. RESTART ISAAC."),
            l(MOD_OLD, "sad", "MY MOD IS TOO OLD. RESTART ISAAC, PLEASE."),
            l(APP_OLD, "sad", "I'M OLD NOW. UPDATE ME IN OBTAINIUM."),
            l(APP_OLD, "plain", "UPDATE SCHOOLBAG IN OBTAINIUM."),
            l(CONTROLLER, "plain", "TAP THE TOP SCREEN TO PLAY."),
            l(CONTROLLER, "plain", "TAP THE TOP SCREEN. I'LL LET GO."),
    };

    static List<Line> of(String state) {
        List<Line> out = new ArrayList<>();
        for (Line l : ALL) if (l.state.equals(state)) out.add(l);
        return out;
    }

    interface Usable { boolean ok(Line l); }

    /** Every state's deck: its shuffled order and how far it's been dealt. */
    static final class Decks {
        private final Map<String, int[]> order = new HashMap<>();
        private final Map<String, Integer> next = new HashMap<>();
        private final Map<String, Boolean> lastDark = new HashMap<>();
        private final Random rng;

        Decks(Random rng) { this.rng = rng; }

        /**
         * The next line from a state's deck that can be used now (a line naming
         * the killer is passed over while the app can't name them: it stays in
         * the deck, a card further on). A new shuffle once the deck is dealt.
         * Null only if the state has no usable line at all.
         */
        Line deal(String state, Usable usable) {
            List<Line> lines = of(state);
            int n = lines.size();
            if (n == 0) return null;
            for (int round = 0; round < 2; round++) {
                int[] o = order.get(state);
                int at = next.getOrDefault(state, 0);
                if (o == null || o.length != n || at >= n) {
                    o = shuffle(lines, Boolean.TRUE.equals(lastDark.get(state)));
                    order.put(state, o);
                    at = 0;
                }
                for (int i = at; i < n; i++) {
                    Line l = lines.get(o[i]);
                    if (usable != null && !usable.ok(l)) continue;
                    int t = o[i];
                    System.arraycopy(o, at, o, at + 1, i - at); // the passed-over lines move one along
                    o[at] = t;
                    next.put(state, at + 1);
                    lastDark.put(state, l.dark());
                    return l;
                }
                next.put(state, n); // nothing usable left in this shuffle: a new one
            }
            return null;
        }

        /** A shuffled order with no two dark lines next to each other (where the deck allows), and no dark first after a dark. */
        private int[] shuffle(List<Line> lines, boolean afterDark) {
            List<Integer> pool = new ArrayList<>();
            for (int i = 0; i < lines.size(); i++) pool.add(i);
            java.util.Collections.shuffle(pool, rng);
            int[] out = new int[pool.size()];
            boolean prevDark = afterDark;
            for (int k = 0; k < out.length; k++) {
                int dark = 0;
                for (int i : pool) if (lines.get(i).dark()) dark++;
                int light = pool.size() - dark;
                // after a dark line, a light one; and a dark one whenever leaving it
                // for later would leave too few light ones to go between them
                Boolean want = prevDark && light > 0 ? Boolean.FALSE : !prevDark && dark > light ? Boolean.TRUE : null;
                int pick = 0;
                if (want != null)
                    for (int j = 0; j < pool.size(); j++) if (lines.get(pool.get(j)).dark() == want) { pick = j; break; }
                out[k] = pool.remove(pick);
                prevDark = lines.get(out[k]).dark();
            }
            return out;
        }

        /** The decks as a line of text, to keep: state=count:order:next:dark;... */
        String save() {
            StringBuilder b = new StringBuilder();
            for (Map.Entry<String, int[]> e : order.entrySet()) {
                if (b.length() > 0) b.append(';');
                b.append(e.getKey()).append('=').append(e.getValue().length).append(':');
                int[] o = e.getValue();
                for (int i = 0; i < o.length; i++) b.append(i > 0 ? "," : "").append(o[i]);
                b.append(':').append(next.getOrDefault(e.getKey(), 0))
                        .append(':').append(Boolean.TRUE.equals(lastDark.get(e.getKey())) ? 1 : 0);
            }
            return b.toString();
        }

        /** Decks kept by save(); a state whose number of lines has changed since starts a new shuffle. */
        static Decks load(String s, Random rng) {
            Decks d = new Decks(rng);
            if (s == null || s.isEmpty()) return d;
            for (String part : s.split(";")) {
                try {
                    int eq = part.indexOf('=');
                    String state = part.substring(0, eq);
                    String[] f = part.substring(eq + 1).split(":");
                    int n = Integer.parseInt(f[0]);
                    if (n != of(state).size()) continue;
                    String[] idx = f[1].split(",");
                    int[] o = new int[idx.length];
                    boolean[] seen = new boolean[n];
                    for (int i = 0; i < o.length; i++) {
                        o[i] = Integer.parseInt(idx[i]);
                        if (o[i] < 0 || o[i] >= n || seen[o[i]]) throw new IllegalArgumentException();
                        seen[o[i]] = true;
                    }
                    if (o.length != n) continue;
                    d.order.put(state, o);
                    d.next.put(state, Integer.parseInt(f[2]));
                    d.lastDark.put(state, "1".equals(f[3]));
                } catch (Exception ignored) {
                    // a damaged entry: that state starts a new shuffle
                }
            }
            return d;
        }
    }
}
