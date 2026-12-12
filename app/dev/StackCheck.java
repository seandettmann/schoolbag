package io.github.seandettmann.schoolbag.core;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Checks the trinkets and the chances stack (T63) with a stub painter (a made-up parchment edge and trinket sizes):
 * the primary is centred between the screen's edge and the parchment's edge measured over its rows, the two trinkets
 * have 3 points between them, the stack's target moves up as trinkets are held and back down when they are dropped,
 * and the slide reaches it in 0.3 s and then stops asking for frames. The same through Hud.draw with a mock state.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.StackCheck <art bundle> <state.json>
 */
public final class StackCheck {
    static int bad = 0;

    static void ok(boolean c, String what) {
        if (!c) { bad++; System.out.println("FAIL " + what); } else System.out.println("ok   " + what);
    }

    /** A painter with trinkets 14 x 15 and 10 x 9 art pixels, and a parchment whose edge wanders from art column 20 down the rows. */
    static final class Stub extends LineCheck.Sizes {
        Stub(File art) throws Exception { super(art); }
        @Override public int[] pictureBounds(String kind, int id) { return kind.equals("trinkets") ? (id == 1 ? new int[]{9, 9, 14, 15} : new int[]{11, 12, 10, 9}) : null; }
        @Override public boolean regionOpaque(String region, int x, int y) { return x >= 20 + (y % 4); }
    }

    /** Whether the secondary's drawn pixels, moved dy points down and grown by Trinkets.CLEAR each way, touch a drawn pixel of the primary. */
    static boolean gapTouches(Painter p, Trinkets.Layout l, int dy) {
        Trinkets.Spot a = l.primary, b = l.secondary;
        int[] ab = p.pictureBounds("trinkets", a.id), bb = p.pictureBounds("trinkets", b.id);
        for (int sy = 0; sy < (int) b.h; sy++)
            for (int sx = 0; sx < (int) b.w; sx++) {
                if (!p.pictureOpaque("trinkets", b.id, bb[0] + sx / b.zoom, bb[1] + sy / b.zoom)) continue;
                for (int ddy = -Trinkets.CLEAR; ddy <= Trinkets.CLEAR; ddy++)
                    for (int ddx = -Trinkets.CLEAR; ddx <= Trinkets.CLEAR; ddx++) {
                        int px = Math.round(b.x) + sx + ddx - Math.round(a.x), py = Math.round(b.y) + sy + dy + ddy - Math.round(a.y);
                        if (px < 0 || py < 0 || px >= (int) a.w || py >= (int) a.h) continue;
                        if (p.pictureOpaque("trinkets", a.id, ab[0] + px / a.zoom, ab[1] + py / a.zoom)) return true;
                    }
            }
        return false;
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]);
        Painter p = new Stub(art);
        // the edge: rows 200 to 203 of the art repeat the same 4-step wander, the average 20 + 1.5 art columns
        float edge = Trinkets.parchmentEdge(p, 800, 899);
        ok(Math.abs(edge - (Hud.SHEET_X + 21.5f * Hud.SHEET_ZOOM)) < 2, "the parchment edge is averaged over the rows (" + edge + ")");
        // layouts
        Trinkets.Layout none = Trinkets.layout(p, Arrays.<Integer>asList());
        Trinkets.Layout one = Trinkets.layout(p, Arrays.asList(1));
        Trinkets.Layout two = Trinkets.layout(p, Arrays.asList(1, 2));
        ok(none.primary == null && none.top == Hud.H - Trinkets.EMPTY_MARGIN, "no trinket: nothing drawn, the stack rests on its own margin");
        ok(one.primary != null && one.secondary == null && one.top < none.top, "one trinket lifts the stack's anchor");
        ok(two.secondary != null && two.top < one.top, "two trinkets lift it further");
        ok(Math.abs(one.primary.w - 14 * 6) < 0.01 && Math.abs(two.secondary.w - 10 * 4) < 0.01, "primary at 6x, secondary at 4x");
        ok(Math.abs(two.primary.y + two.primary.h - (Hud.H - Trinkets.BOTTOM_MARGIN)) < 0.01, "the primary ends at the bottom margin");
        float pe = Trinkets.parchmentEdge(p, two.primary.y, two.primary.y + two.primary.h);
        ok(Math.abs(two.primary.x + two.primary.w / 2f - pe / 2f) < 0.01, "the primary is centred between the screen's edge and the parchment's");
        // T71: pixel-tight: with the secondary's drawn pixels grown by 3 points each way none touches the primary's, and one point lower one would
        ok(gapTouches(p, two, 0) == false && gapTouches(p, two, 1), "3 points of clear space between the two's nearest pixels, measured on the drawn pixels");
        ok(two.secondary.x + two.secondary.w / 2f < two.primary.x + two.primary.w / 2f, "the secondary sits a little left of the primary");
        // the slide
        Chances.Slide s = new Chances.Slide();
        float t0 = Chances.target(none.top), t1 = Chances.target(one.top), t2 = Chances.target(two.top);
        ok(s.at(t0, 1000) == t0 && !s.moving(1000), "first frame: at its target, no slide");
        ok(t1 < t0 && t2 < t1, "the target moves up with each trinket held");
        float f = s.at(t1, 2000);
        ok(s.moving(2000) && f == t0, "a trinket picked up: starts to slide from where it was");
        float mid = s.at(t1, 2150);
        ok(mid < t0 && mid > t1 && s.moving(2150), "halfway through it is between the two");
        ok(s.at(t1, 2000 + Chances.SLIDE_MS) == t1 && !s.moving(2000 + Chances.SLIDE_MS), "after 0.36 s it has settled and asks for no more frames");
        s.at(t0, 5000);
        float back = s.at(t0, 5100);
        ok(back < t0 && back > t1, "a trinket dropped: slides back down");
        float interrupted = s.at(t2, 5150);
        ok(interrupted == s.current(5150) && s.target() == t2, "a change mid-slide starts from where it is");
        ok(s.at(t2, 6000) == t2, "and settles");
        // through the Hud: the same state with 0, 1, 2, 1 trinkets on every tab
        if (a.length > 1) {
            String base = new String(java.nio.file.Files.readAllBytes(new File(a[1]).toPath()), "UTF-8");
            Json.J items = Json.parse(new String(java.nio.file.Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
            Words w = new Words(new java.util.HashMap<String, String>(), items);
            for (String tab : new String[]{"map", "items", "room", "notes"}) {
                Ui ui = new Ui();
                ui.firstDone = true;
                ui.tab = tab;
                long now = 1000;
                float[] seen = new float[4];
                int[] counts = {0, 1, 2, 1};
                for (int k = 0; k < counts.length; k++) {
                    Json.J st = Json.parse(base);
                    List<Object> tr = ((List<Object>) st.get("players").at(0).get("trinkets").raw());
                    tr.clear();
                    for (int i = 0; i < counts[k]; i++) { Map<String, Object> m = new java.util.HashMap<>(); m.put("slot", (double) i); m.put("id", (double) (i + 1)); tr.add(m); }
                    now += 1000;
                    ui.wakeAt = Long.MAX_VALUE;
                    Hud.draw(p, st, ui, w, now);
                    boolean first = k == 0;
                    ok(first ? ui.chanceSlide.target() > 0 : ui.wakeAt != Long.MAX_VALUE, tab + ": " + counts[k] + " trinkets: " + (first ? "first frame, no slide" : "the slide asks for the next frame"));
                    seen[k] = ui.chanceSlide.target();
                    now += 400;
                    ui.wakeAt = Long.MAX_VALUE;
                    Hud.draw(p, st, ui, w, now);
                    ok(ui.chanceSlide.current(now) == seen[k], tab + ": settled after 0.3 s");
                }
                ok(seen[1] < seen[0] && seen[2] < seen[1] && seen[3] == seen[1], tab + ": the target followed the held count (" + Arrays.toString(seen) + ")");
            }
        } else System.out.println("skip Hud (give a mock state.json as the second argument)");
        System.out.println(bad == 0 ? "StackCheck ok" : "StackCheck " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}
