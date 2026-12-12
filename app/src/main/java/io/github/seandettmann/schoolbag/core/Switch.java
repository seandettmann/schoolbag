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
    static final long MS = 280;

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
     * TabMap#swapSources}: 0 or 1 its old place, -1 one that wasn't showing). A card flips when it moves and the other
     * item that moved is a card too, or the card is the one now at the front; a non-card always slides.
     * A card moving to the back with a non-card coming to the front slides: the non-card leads.
     */
    static boolean[] flips(boolean[] card, int[] from) {
        boolean[] f = new boolean[2];
        for (int i = 0; i < 2; i++) {
            int o = 1 - i;
            boolean otherMovedCard = card[o] && from[o] >= 0 && from[o] != o;
            f[i] = card[i] && from[i] >= 0 && from[i] != i && (i == 0 || otherMovedCard);
        }
        return f;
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
