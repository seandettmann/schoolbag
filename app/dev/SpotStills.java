import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;

/**
 * T80: stills of a pick-up and a swap with a pair whose spot is not (120, 76), part way through (the first active is the
 * primary; state.json should have mod.heartsOnTop true):
 *   java -cp <classes> SpotStills <art bundle> <state.json> <out dir> [primary id] [second id]
 * Writes pickup_<ms>ms.png and swap_<ms>ms.png, the same two items, at 0, 125, 250, 375 and 499 ms.
 */
public final class SpotStills {
    @SuppressWarnings("unchecked")
    static Json.J withActives(String base, int... ids) {
        Json.J st = Json.parse(base);
        java.util.List<Object> l = (java.util.List<Object>) st.get("players").at(0).get("actives").raw();
        l.clear();
        for (int i = 0; i < ids.length; i++) {
            java.util.Map<String, Object> m = new HashMap<>();
            m.put("slot", (double) i); m.put("id", (double) ids[i]); m.put("name", ""); m.put("charge", 6.0); m.put("maxCharge", 6.0);
            m.put("chargeType", 0.0); m.put("battery", 0.0);
            l.add(m);
        }
        return st;
    }

    public static void main(String[] a) throws Exception {
        File art = new File(a[0]), dir = new File(a[2]);
        dir.mkdirs();
        int p = a.length > 3 ? Integer.parseInt(a[3]) : 105, s = a.length > 4 ? Integer.parseInt(a[4]) : 45;
        String base = new String(Files.readAllBytes(new File(a[1]).toPath()), "UTF-8");
        Json.J items = Json.parse(new String(Files.readAllBytes(new File(art, "data/items.json").toPath()), "UTF-8"));
        Words w = new Words(new HashMap<String, String>(), items);
        int[] at = {0, 125, 250, 375, 499};
        for (String kind : new String[]{"pickup", "swap"}) {
            Ui ui = new Ui();
            ui.firstDone = true;
            Json.J before = kind.equals("pickup") ? withActives(base, p) : withActives(base, p, s);
            Json.J after = kind.equals("pickup") ? withActives(base, p, s) : withActives(base, s, p);
            SwitchStills.frame(art, w, ui, before, 1000, new File(dir, "_before.png"));
            for (int t : at) SwitchStills.frame(art, w, ui, after, 2000 + t, new File(dir, kind + "_" + t + "ms.png"));
        }
        new File(dir, "_before.png").delete();
    }
}
