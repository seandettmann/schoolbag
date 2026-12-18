package io.github.seandettmann.schoolbag.core;

/**
 * The switch animation (T66): two pocket items, or the primary and the Schoolbag's second active, changing places.
 * The pure part (poses, easing, which items flip) is here so it can be checked off the device; Hud draws with it.
 *
 * A pose is where an item's drawn art sits: its centre, the zoom of its art pixels and its tilt. Items slide from the
 * pose of the place they were in to the pose of the place they are in, the size and tilt changing on the way. A card
 * flips instead: it narrows to nothing at its old place, then opens at its new one. At the end (t = 1) the pose is
 * exactly the static layout's, and Hud draws the static layout from then on.
 */
final class Switch {
    private Switch() {}

    /** How long a switch takes (the pocket strip's old swap time). */
    static final long MS = 500;

    /** Where an item's drawn art is: its centre, its art pixels' zoom and its tilt in degrees (0 upright, -30 tilted left). */
    static final class Pose {
        final float cx, cy, z, tilt;
        Pose(float cx, float cy, float z, float tilt) { this.cx = cx; this.cy = cy; this.z = z; this.tilt = tilt; }
    }

    /** Whether a pocket item is a card that turns over: a card, not a rune or a soul stone (those and pills slide). */
    static boolean isCard(String kind, int id) {
        return kind.equals("card") && !Cards.rune(id) && !(id >= 81 && id <= 97);
    }

    /**
     * Which of the two items now showing flip, given whether each is a card and where it came from ({@link
     * TabMap#swapSources}: 0 or 1 its old place, -1 one that wasn't showing). Both flip only when two cards change
     * places (both are cards, both showing and both moved); every other combination slides.
     */
    static boolean[] flips(boolean[] card, int[] from) {
        boolean both = card[0] && card[1] && from[0] == 1 && from[1] == 0;
        return new boolean[]{both, both};
    }

    /** 0 to 1 over the switch, easing out; 1 once it is over (or before it began: the static layout). */
    static float progress(long now, long startedAt) {
        long since = now - startedAt;
        return since >= 0 && since < MS ? since / (float) MS : 1f;
    }

    static float ease(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    /** A card's width as a share of its full width: 1 for something that slides, else 1 to 0 and back to 1, 0 at the midpoint. */
    static float widthScale(boolean flip, float t) {
        return flip ? (float) Math.abs(Math.cos(Math.PI * t)) : 1f;
    }

    /** The pose at t: a slide is the two poses blended; a flip stays at the old place up to the midpoint, then is at the new one. */
    static Pose at(Pose from, Pose to, boolean flip, float t) {
        if (t >= 1) return to;
        if (flip) return t < 0.5f ? from : to;
        float e = ease(t);
        return new Pose(from.cx + (to.cx - from.cx) * e, from.cy + (to.cy - from.cy) * e,
                from.z + (to.z - from.z) * e, from.tilt + (to.tilt - from.tilt) * e);
    }

    /** How much of an item that wasn't showing is: it fades in. */
    static float alpha(boolean wasShowing, float t) {
        return wasShowing || t >= 1 ? 1f : ease(t);
    }

    /**
     * Draws a sprite part (the region's pixels sx, sy, sw x sh) with its centre at the pose, rotated by the tilt, at
     * a share of its width. Narrowed, each column of art is drawn at the full zoom and cut to its narrower share.
     */
    static void draw(Painter p, String region, int sx, int sy, int sw, int sh, Pose pose, float widthScale, float alpha) {
        float w = sw * pose.z, h = sh * pose.z, top = pose.cy - h / 2f;
        p.save();
        if (pose.tilt != 0) p.rotate(pose.tilt, pose.cx, pose.cy);
        if (widthScale >= 0.999f) {
            p.spritePart(region, sx, sy, sw, sh, pose.cx - w / 2f, top, pose.z, alpha);
        } else if (widthScale > 0.01f) {
            float cw = pose.z * widthScale, left = pose.cx - cw * sw / 2f;
            for (int i = 0; i < sw; i++) {
                p.save();
                p.clip(left + i * cw, top, cw, h);
                p.spritePart(region, sx + i, sy, 1, sh, left + i * cw, top, pose.z, alpha);
                p.restore();
            }
        }
        p.restore();
    }

    private static final java.util.Map<String, float[]> TUCKS = new java.util.HashMap<>();

    /**
     * T78: a pocket item's art turned as the mock-up does it: the 1x art rotated by the tilt with nearest-neighbour into an
     * expanded box (PIL's rotate(expand=True)), to be drawn at a whole zoom. cols and rows give, for each pixel of that box
     * (row-major), the art pixel it shows, or -1 for none.
     */
    static final class Tilted {
        int w, h;
        int[] cols, rows;
    }

    private static final java.util.Map<String, Tilted> TILTS = new java.util.HashMap<>();

    /** The art's 1x pixels rotated by -tilt degrees (tilt as p.rotate takes it; negative turns counterclockwise), nearest-neighbour, box expanded. */
    static Tilted tilted(Painter p, Art b, float tilt) {
        String key = b.region + "|" + b.sx + "," + b.sy + "," + b.sw + "," + b.sh + "," + tilt;
        Tilted t = TILTS.get(key);
        if (t != null) return t;
        double th = Math.toRadians(-tilt), cs = Math.cos(th), sn = Math.sin(th);
        t = new Tilted();
        t.w = 2 * (int) Math.ceil((b.sw * cs + b.sh * sn) / 2 - 1e-9);
        t.h = 2 * (int) Math.ceil((b.sw * sn + b.sh * cs) / 2 - 1e-9);
        t.cols = new int[t.w * t.h];
        t.rows = new int[t.w * t.h];
        for (int v = 0; v < t.h; v++)
            for (int u = 0; u < t.w; u++) {
                double du = u + 0.5 - t.w / 2.0, dv = v + 0.5 - t.h / 2.0;
                int sx = (int) Math.floor(du * cs - dv * sn + b.sw / 2.0), sy = (int) Math.floor(du * sn + dv * cs + b.sh / 2.0);
                boolean on = sx >= 0 && sy >= 0 && sx < b.sw && sy < b.sh && p.regionOpaque(b.region, b.sx + sx, b.sy + sy);
                t.cols[v * t.w + u] = on ? sx : -1;
                t.rows[v * t.w + u] = on ? sy : -1;
            }
        TILTS.put(key, t);
        return t;
    }

    /** Draws the tilted art (see tilted) at its art zoom, the box centred on (cx, cy): every rotated pixel a z x z block, so corners clip and edges step as in the mock-up. */
    static void drawTilted(Painter p, Art b, float tilt, float cx, float cy, float alpha) {
        Tilted t = tilted(p, b, tilt);
        float z = b.z, x0 = cx - t.w * z / 2f, y0 = cy - t.h * z / 2f;
        for (int v = 0; v < t.h; v++)
            for (int u = 0; u < t.w; u++) {
                int c = t.cols[v * t.w + u];
                if (c >= 0) p.spritePart(b.region, b.sx + c, b.sy + t.rows[v * t.w + u], 1, 1, x0 + u * z, y0 + v * z, z, alpha);
            }
    }

    /**
     * T78/T91: the tilted secondary's centre {x, y}. It starts as the mock-up's _tuck() did: right-aligned (its tilted box's
     * right edge at right, then dx) under the primary (upright, its drawn top-left at right - w, top), as high as it can sit with
     * `gap` px of clear space between the two drawn pixel masks (the secondary's, as drawTilted draws it, grown by gap); then,
     * from there, the T80 rule (secondarySpot): it ends nearest the primary with no drawn pixel within `clear` points of one of
     * the primary's.
     */
    static float[] tuck(Painter p, Art a, Art b, float right, float top, float tilt, int gap, float dx, float clear) {
        String key = a.region + a.sx + "," + a.sy + "," + a.z + "|" + b.region + b.sx + "," + b.sy + "," + b.z + "|" + right + "," + top + "," + tilt + "," + gap + "," + dx + "," + clear;
        float[] hit = TUCKS.get(key);
        if (hit != null) return hit;
        long t0 = Timing.start();
        Tilted t = tilted(p, b, tilt);
        int z = Math.round(b.z), bw = t.w * z, bh = t.h * z;
        boolean[][] g = new boolean[bh][bw];
        for (int v = 0; v < bh; v++)
            for (int u = 0; u < bw; u++) {
                if (t.cols[(v / z) * t.w + u / z] < 0) continue;
                for (int y = Math.max(0, v - gap); y <= Math.min(bh - 1, v + gap); y++)
                    for (int x = Math.max(0, u - gap); x <= Math.min(bw - 1, u + gap); x++) g[y][x] = true;
            }
        int aw = Math.round(a.w), ah = Math.round(a.h);
        boolean[][] m = new boolean[ah][aw];
        // the primary's drawn pixels, a hollow one (the outline a card with no picture draws) filled so the secondary cannot sit inside it (T91)
        boolean[][] pri = new boolean[a.sh][a.sw];
        for (int y = 0; y < a.sh; y++) for (int x = 0; x < a.sw; x++) pri[y][x] = p.regionOpaque(a.region, a.sx + x, a.sy + y);
        fillHoles(pri);
        for (int y = 0; y < ah; y++)
            for (int x = 0; x < aw; x++) m[y][x] = pri[Math.min(a.sh - 1, (int) (y / a.z))][Math.min(a.sw - 1, (int) (x / a.z))];
        int left = Math.round(right - aw);                     // the primary's drawn left
        int x2 = Math.round(right - bw + dx);                  // the secondary box's left
        int y2 = Math.round(top + ah - bh);
        for (int guard = 0; guard < 2000 && touches(g, m, x2 - left, y2 - Math.round(top)); guard++) y2++;
        // T91: from that start, the T80 rule over the two drawn masks at their art pixels
        boolean[][] sec = new boolean[t.h][t.w];
        for (int y = 0; y < t.h; y++) for (int x = 0; x < t.w; x++) sec[y][x] = t.cols[y * t.w + x] >= 0;
        float[] c = secondarySpot(pri, a.z, left, Math.round(top), sec, b.z, x2, y2, clear);
        // the ink's right edge must stay on the screen's strip: if it ends further right than the column (4 points of slack), keep the start spot
        int maxU = -1;
        for (int y = 0; y < t.h; y++) for (int x = t.w - 1; x > maxU; x--) if (sec[y][x]) { maxU = x; break; }
        if (c[0] + (maxU + 1) * z > right + 4) c = new float[]{x2, y2};
        float[] r = {c[0] + bw / 2f, c[1] + bh / 2f};
        TUCKS.put(key, r);
        Timing.done(t0, "Switch.tuck", a.region + a.sx + "," + a.sy + "|" + b.region + b.sx + "," + b.sy);
        return r;
    }

    /** T91: sets every false cell of the mask that the outside cannot reach (4-connected, from the mask's border) to true: the holes of a hollow shape. */
    static void fillHoles(boolean[][] m) {
        int h = m.length, w = h == 0 ? 0 : m[0].length;
        boolean[][] out = new boolean[h][w];
        int[] stack = new int[w * h + 1];
        int n = 0;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
            if ((y == 0 || x == 0 || y == h - 1 || x == w - 1) && !m[y][x] && !out[y][x]) { out[y][x] = true; stack[n++] = y * w + x; }
        while (n > 0) {
            int c = stack[--n], y = c / w, x = c % w;
            int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] k : d) {
                int yy = y + k[1], xx = x + k[0];
                if (yy >= 0 && xx >= 0 && yy < h && xx < w && !m[yy][xx] && !out[yy][xx]) { out[yy][xx] = true; stack[n++] = yy * w + xx; }
            }
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (!out[y][x]) m[y][x] = true;
    }

    /**
     * T91: whether the secondary (mask sec, sz points a pixel, corner (ox, oy), whole points) is free of the primary (pri, pz, corner (fx, fy)):
     * no two drawn pixels with dx*dx + dy*dy < clear*clear (cell offsets, the rule of primarySpot).
     */
    static boolean freeAt(boolean[][] pri, int pz, int fx, int fy, boolean[][] sec, int sz, int ox, int oy, int clear) {
        for (int j = 0; j < sec.length; j++)
            for (int i = 0; i < sec[j].length; i++) {
                if (!sec[j][i]) continue;
                int sx0 = ox + i * sz, sy0 = oy + j * sz;
                for (int q = 0; q < pri.length; q++) {
                    int py0 = fy + q * pz;
                    int gy = Math.max(0, Math.max(py0 - (sy0 + sz - 1), sy0 - (py0 + pz - 1)));
                    if (gy >= clear) continue;
                    for (int k = 0; k < pri[q].length; k++) {
                        if (!pri[q][k]) continue;
                        int px0 = fx + k * pz;
                        int gx = Math.max(0, Math.max(px0 - (sx0 + sz - 1), sx0 - (px0 + pz - 1)));
                        if (gx * gx + gy * gy < clear * clear) return false;
                    }
                }
            }
        return true;
    }

    /**
     * T91: the secondary's drawn corner {x, y} (whole points) for a pair whose primary stays put: the primary's drawn mask (pri,
     * pz points a pixel, corner (fx, fy)); the secondary's (sec, sz points a pixel) starts with its corner at (ox, oy), then moves
     * along the line between the two drawn centres, both ways, in 0.5-point steps, and ends nearest the primary with no drawn pixel
     * of either within `clear` points of one of the other (the disc test of Switch.primarySpot, which does the search with the
     * roles swapped: the distance between two pixels is the same either way).
     */
    static float[] secondarySpot(boolean[][] pri, float pz, float fx, float fy, boolean[][] sec, float sz, float ox, float oy, float clear) {
        return primarySpot(sec, sz, pri, pz, fx, fy, ox, oy, clear, 0);
    }

    /**
     * T80: the primary's drawn corner {x, y} in the two template, in whole points. The secondary (mask sec, drawn pixels, at
     * sz points a pixel with its corner at (sx, sy)) stays put. The primary (mask pri, pz points a pixel) is moved along the
     * line from its drawn centre at the old spot (ox, oy) to the secondary's drawn centre, in 0.5-point steps, and ends where it
     * is nearest the secondary with no drawn pixel of either within `outlines` (a square, the two charged outlines) then `clear` points (a disc) of one of the other
     * (T81: ex*ex + ey*ey < clear*clear, with ex, ey the offsets less `outlines`, at half-point cells): coming from far away, the last free step before they come that close.
     * If they are already that close at (ox, oy), the primary lands further out along the same line. Cheap: the secondary's
     * mask is grown once into a grid and summed, then each step costs one lookup per drawn primary pixel.
     */
    static float[] primarySpot(boolean[][] pri, float pz, boolean[][] sec, float sz, float sx, float sy, float ox, float oy, float clear, float outlines) {
        final int r = Math.round(clear * 2), r2 = r * r;                 // the disc's radius, in half-point cells
        final int m = Math.round(outlines * 2);                          // T81: the two charged outlines' width (a square), in half-point cells
        int sh = sec.length, sw = sh == 0 ? 0 : sec[0].length, ph = pri.length, pw = ph == 0 ? 0 : pri[0].length;
        int cs = Math.round(sz * 2), cp = Math.round(pz * 2);            // cells a pixel spans
        int gx0 = Math.round(sx * 2) - r - m, gy0 = Math.round(sy * 2) - r - m, gw = sw * cs + 2 * (r + m), gh = sh * cs + 2 * (r + m);
        final int pad = r + m;
        // the secondary's occupied cells
        boolean[][] occ = new boolean[gh][gw];
        for (int y = pad; y < gh - pad; y++) {
            int j = (y - pad) / cs;
            for (int x = pad; x < gw - pad; x++) occ[y][x] = sec[j][(x - pad) / cs];
        }
        // grown by the square of m cells (the two outlines): along each row, then down each column
        boolean[][] sq = occ;
        if (m > 0) {
            boolean[][] row = new boolean[gh][gw];
            for (int y = 0; y < gh; y++) {
                int last = -1000000;
                for (int x = 0; x < gw; x++) { if (occ[y][x]) last = x; row[y][x] = x - last <= m; }
                last = 1000000;
                for (int x = gw - 1; x >= 0; x--) { if (occ[y][x]) last = x; if (last - x <= m) row[y][x] = true; }
            }
            sq = new boolean[gh][gw];
            for (int x = 0; x < gw; x++) {
                int last = -1000000;
                for (int y = 0; y < gh; y++) { if (row[y][x]) last = y; sq[y][x] = y - last <= m; }
                last = 1000000;
                for (int y = gh - 1; y >= 0; y--) { if (row[y][x]) last = y; if (last - y <= m) sq[y][x] = true; }
            }
        }
        // then each cell's horizontal distance to the nearest grown one in its row (capped)
        int[][] near = new int[gh][gw];
        for (int y = 0; y < gh; y++) {
            int last = -1000000;
            for (int x = 0; x < gw; x++) { if (sq[y][x]) last = x; near[y][x] = Math.min(x - last, 1000); }
            last = 1000000;
            for (int x = gw - 1; x >= 0; x--) { if (sq[y][x]) last = x; near[y][x] = Math.min(near[y][x], Math.min(last - x, 1000)); }
        }
        // the grown mask, as a summed-area table (sum[y][x] counts the grown cells above and left of (x, y))
        int[][] sum = new int[gh + 1][gw + 1];
        for (int y = 0; y < gh; y++)
            for (int x = 0; x < gw; x++) {
                boolean on = false;
                for (int dy = -r + 1; dy < r && !on; dy++) {
                    int yy = y + dy;
                    if (yy < 0 || yy >= gh) continue;
                    int d = near[yy][x];
                    on = d < r + 1 && d * d + dy * dy < r2;
                }
                sum[y + 1][x + 1] = sum[y][x + 1] + sum[y + 1][x] - sum[y][x] + (on ? 1 : 0);
            }
        int[] px = new int[pw * ph], py = new int[pw * ph];
        int n = 0;
        for (int j = 0; j < ph; j++) for (int i = 0; i < pw; i++) if (pri[j][i]) { px[n] = i * cp; py[n] = j * cp; n++; }
        double pcx = ox + pw * pz / 2.0, pcy = oy + ph * pz / 2.0, tx = sx + sw * sz / 2.0 - pcx, ty = sy + sh * sz / 2.0 - pcy;
        double len = Math.sqrt(tx * tx + ty * ty);
        if (len < 1e-6) return new float[]{Math.round(ox), Math.round(oy)};
        double ux = tx / len, uy = ty / len;
        int lastX = Math.round(ox * 2), lastY = Math.round(oy * 2);
        boolean found = false;
        final double far = 300;                                            // points back along the line to start from
        for (double s = -far; s <= far; s += 0.5) {
            int cx = (int) Math.round((ox + s * ux) * 2), cy = (int) Math.round((oy + s * uy) * 2);
            boolean hit = false;
            // T91: a primary whose whole mask is outside the grid cannot hit (the same answer, without a lookup per pixel)
            boolean outside = cx + pw * cp <= gx0 || cx >= gx0 + gw || cy + ph * cp <= gy0 || cy >= gy0 + gh;
            for (int k = 0; k < n && !hit && !outside; k++) {
                int x0 = Math.max(0, cx + px[k] - gx0), y0 = Math.max(0, cy + py[k] - gy0);
                int x1 = Math.min(gw, cx + px[k] + cp - gx0), y1 = Math.min(gh, cy + py[k] + cp - gy0);
                hit = x0 < x1 && y0 < y1 && sum[y1][x1] - sum[y0][x1] - sum[y1][x0] + sum[y0][x0] > 0;
            }
            if (hit) { if (found) break; continue; }
            found = true; lastX = cx; lastY = cy;
        }
        return new float[]{Math.round(lastX / 2f), Math.round(lastY / 2f)};
    }

    /** Whether the grown secondary mask g, placed at (ox, oy) in the primary mask m's pixels, has a pixel on one of m's. */
    private static boolean touches(boolean[][] g, boolean[][] m, int ox, int oy) {
        for (int v = 0; v < g.length; v++) {
            int y = oy + v;
            if (y < 0 || y >= m.length) continue;
            for (int u = 0; u < g[v].length; u++) {
                int x = ox + u;
                if (x >= 0 && x < m[y].length && g[v][u] && m[y][x]) return true;
            }
        }
        return false;
    }

    /** A pocket item's drawn art at a nominal zoom (9 or 4): its region's part, the art pixels' zoom, and its place in the 16 x 24 box. */
    static final class Art {
        String region;
        int sx, sy, sw, sh;
        float z, dx, dy, w, h;
    }

    /** What a pocket card or pill draws as at a zoom (as TabMap.pocket draws it); null when its picture is missing. */
    static Art art(Painter p, Json.J it, int zoom) {
        Art a = new Art();
        if (it.get("kind").str().equals("pill")) {
            String r = "pill-" + (it.get("color").integer() & 2047);
            int[] s = p.size(r);
            if (s == null) return null;
            a.region = r; a.sx = 0; a.sy = 0; a.sw = s[0]; a.sh = s[1]; a.z = zoom;
            a.w = s[0] * zoom; a.h = s[1] * zoom;
            a.dx = (16 * zoom - a.w) / 2f; a.dy = (24 * zoom - a.h) / 2f;
            return a;
        }
        Cards.Layout l = Cards.layout(p, it.get("id").integer(), zoom);
        if (l == null) return null;
        a.region = l.region; a.sx = l.sx; a.sy = l.sy; a.sw = l.sw; a.sh = l.sh; a.z = l.z;
        a.w = l.w; a.h = l.h; a.dx = l.dx; a.dy = l.dy;
        return a;
    }
}
