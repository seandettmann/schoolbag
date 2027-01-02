package io.github.seandettmann.schoolbag.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * T217: the stats switched on in Settings, in the left column under the pickups and above the trinkets, drawn as the
 * game's Found HUD does (LuaMini, white, half opacity). Rows rest on the bottom of the room and shrink to fit it. A
 * change shows beside its value in green or red for 2 s and a half-second fade. Jacob and Esau's own stats show
 * Jacob's value over Esau's.
 */
final class StatColumn {
    private StatColumn() {}

    /** Bethany, Tainted Bethany and Tainted ???, whose pickups leave less room: fewer rows beside trinkets. */
    private static final int BETHANY = 18, BETHANY_B = 36, BLUE_B = 25;
    static final float X = 14, ALPHA = 0.5f;
    /** Duality's icon fills its 16 x 16, so at the row's zoom it runs into its neighbours; this much of it keeps clear. */
    static final float DUALITY_ZOOM = 0.625f;
    /** Below the highest trinket (less without one). */
    static final float TRINKET_GAP = 14, EMPTY_GAP = 10;
    /** A row's pitch in zoom units: one value, or Jacob's over Esau's, each that far from the middle. */
    static final int ONE_LINE = 12, TWO_LINES = 18, TWIN_DY = 4, SMALLEST = 2, BIGGEST = 4;
    private static final long SHOW_MS = 2000, FADE_MS = 500;

    /** One row: its icon, the id its changes are kept under, and its one or two values (null: the state has none). */
    static final class Row {
        String icon, id;
        boolean chance;
        Long[] values;
        int units() { return values.length > 1 ? TWO_LINES : ONE_LINE; }
    }

    /** How many rows the character has room for beside this many trinkets. */
    static int limit(int type, int trinkets) {
        if (type != BETHANY && type != BETHANY_B && type != BLUE_B) return Ui.MOST_STATS;
        return Ui.MOST_STATS - Math.min(2, trinkets);
    }

    static float iconZoom(String icon, int z) { return icon.equals("stat_duality") ? z * DUALITY_ZOOM : z; }

    private static boolean chance(String key) { return key.equals("devil") || key.equals("angel") || key.equals("planetarium"); }

    private static boolean shared(String key) { return chance(key) || key.equals("speed"); }

    /** A value in hundredths, a chance in tenths of a percent, each rounded as it is shown; null when there is none. */
    private static Long value(Json.J s, Json.J player, String key) {
        if (key.equals(Chances.DEAL)) {
            Json.J d = s.get("chances").get("devil"), a = s.get("chances").get("angel");
            return d.exists() || a.exists() ? rounded((d.exists() ? d.num() : 0) + (a.exists() ? a.num() : 0), true) : null;
        }
        Json.J v = chance(key) ? s.get("chances").get(key) : player.get("stats").get(key);
        return v.exists() ? rounded(v.num(), chance(key)) : null;
    }

    private static long rounded(double v, boolean chance) {
        String t = String.format(Locale.ROOT, chance ? "%.1f" : "%.2f", chance ? v * 100 : v);
        return Math.round(Double.parseDouble(t) * (chance ? 10 : 100));
    }

    static String text(Row r, Long v) {
        if (v == null) return "-";
        return r.chance ? String.format(Locale.ROOT, "%.1f%%", v / 10.0) : String.format(Locale.ROOT, "%.2f", v / 100.0);
    }

    static String changeText(Row r, double d) {
        return r.chance ? String.format(Locale.ROOT, "%+.1f%%", d / 10) : String.format(Locale.ROOT, "%+.2f", d / 100);
    }

    /** Every stat that is on, in the game's order, before the character's limit. Duality's one deal chance is one row. */
    static List<Row> rows(Ui ui, Json.J s, Json.J[] twins) {
        boolean one = Chances.duality(s);
        List<Row> out = new ArrayList<>();
        for (String[] st : Chances.STATS) {
            String key = st[1], icon = st[0];
            if (one && key.equals("angel")) continue;
            if (one && key.equals("devil")) {
                if (!ui.statOn("devil") && !ui.statOn("angel")) continue;
                key = Chances.DEAL;
                icon = "stat_duality";
            } else if (!ui.statOn(key)) continue;
            Row r = new Row();
            r.icon = icon;
            r.id = key;
            r.chance = chance(key) || key.equals(Chances.DEAL);
            boolean own = twins != null && !r.chance && !shared(key);
            Json.J first = s.get("players").at(0);
            r.values = new Long[own ? 2 : 1];
            for (int k = 0; k < r.values.length; k++) r.values[k] = value(s, k == 0 ? first : twins[k], key);
            out.add(r);
        }
        return out;
    }

    /** Notes when each stat that is on changed. A new run or character, and a stat just switched on, start afresh. */
    static void track(Hud h, Json.J s) {
        Ui ui = h.ui();
        String who = s.get("run").get("seed").str() + "/" + s.get("players").at(0).get("type").integer();
        if (!who.equals(ui.columnOf)) { ui.columnLast.clear(); ui.columnChanges.clear(); }
        ui.columnOf = who;
        Set<String> kept = new HashSet<>();
        for (Row r : rows(ui, s, h.twins()))
            for (int k = 0; k < r.values.length; k++) {
                String id = k == 0 ? r.id : r.id + Chances.TWIN;
                kept.add(id);
                Long v = r.values[k];
                if (v == null) continue;
                Long was = ui.columnLast.put(id, v);
                if (was != null && !was.equals(v)) ui.columnChanges.put(id, new double[]{v - was, h.now()});
            }
        ui.columnLast.keySet().retainAll(kept);
        ui.columnChanges.keySet().retainAll(kept);
    }

    /** Where the rows go: their zoom, and each row's middle and pitch, resting on bottom with room above it. */
    static final class Places {
        int zoom;
        float[] mid, pitch;
    }

    static Places places(List<Row> rows, float room, float bottom) {
        Places out = new Places();
        int units = 0;
        for (Row r : rows) units += r.units();
        int z = BIGGEST;
        while (z > SMALLEST && units * z > room) z--;
        out.zoom = z;
        float squeeze = Math.min(1, room / (units * z));
        out.mid = new float[rows.size()];
        out.pitch = new float[rows.size()];
        float y = bottom;
        for (int i = rows.size() - 1; i >= 0; i--) {
            out.pitch[i] = rows.get(i).units() * z * squeeze;
            out.mid[i] = Math.round(y - out.pitch[i] / 2f);
            y -= out.pitch[i];
        }
        return out;
    }

    /** top: under the pickups' last row; trinketTop: the highest trinket's top (the empty margin without one). */
    static void draw(Hud h, Json.J s, Json.J player, float top, float trinketTop, int trinkets) {
        Ui ui = h.ui();
        BitmapFont f = h.statFont();
        if (f == null) return;
        List<Row> rows = rows(ui, s, h.twins());
        int most = limit(player.get("type").integer(), trinkets);
        if (rows.size() > most) rows = rows.subList(0, most);
        if (rows.isEmpty()) return;
        float bottom = trinketTop - (trinkets == 0 ? EMPTY_GAP : TRINKET_GAP);
        Places at = places(rows, bottom - top, bottom);
        int z = at.zoom;
        Painter p = h.p();
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            float cy = at.mid[i];
            float iz = iconZoom(r.icon, z);   // centred in the icon column and on the row
            if (p.size(r.icon) != null) p.sprite(r.icon, X + 8 * (z - iz), cy - 8 * iz, iz, ALPHA);
            for (int k = 0; k < r.values.length; k++) {
                float mid = r.values.length > 1 ? cy + (k == 0 ? -TWIN_DY : TWIN_DY) * z : cy;
                float x = X + 16 * z, y = mid - f.digitMidY(z);
                String v = text(r, r.values[k]);
                f.draw(p, v, x, y, z, 0, ALPHA);
                change(h, f, r, k == 0 ? r.id : r.id + Chances.TWIN, x + f.width(v, z, 0) + 2 * z, y, z);
            }
        }
    }

    private static void change(Hud h, BitmapFont f, Row r, String id, float x, float y, int z) {
        double[] c = h.ui().columnChanges.get(id);
        if (c == null) return;
        long since = h.now() - (long) c[1];
        if (since >= SHOW_MS + FADE_MS) return;
        h.ui().wake(since < SHOW_MS ? (long) c[1] + SHOW_MS : h.now() + 50);
        float a = ALPHA * Math.min(1, (SHOW_MS + FADE_MS - since) / (float) FADE_MS);
        f.draw(h.p(), changeText(r, c[0]), x, y, z, 0, a, c[0] > 0 ? Style.STAT_UP : Style.STAT_DOWN);
    }
}
