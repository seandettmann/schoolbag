package io.github.seandettmann.schoolbag.core;

import java.util.HashMap;
import java.util.Map;

/**
 * A minimal BMFont reader and drawer (the binary .fnt format, version 3): the game's pickup font
 * (T62), whose glyph cells carry the white fill, black outline and grey shadow already, so its text
 * is drawn as it is, and the Time line's Team Meat 12 (T76), whose white glyphs are tinted to one
 * colour with the draw overload that takes a tint. The glyphs are cut out of the font's page, a
 * region in the art bundle, with Painter.spritePart (or spritePartTint) at a whole-number zoom.
 *
 * Positions are in the font's own pixels times the zoom. y is the top of the line (the line's
 * height is lineHeight); a fixed advance puts every glyph in a cell of that many font pixels, the
 * glyph centred in it (the digits of the game's counters).
 */
public final class BitmapFont {
    static final class Glyph {
        final int x, y, w, h, xoff, yoff, xadv;
        Glyph(int x, int y, int w, int h, int xoff, int yoff, int xadv) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.xoff = xoff; this.yoff = yoff; this.xadv = xadv;
        }
    }

    final String region;                 // the page, as a region of the art bundle
    final Map<Integer, Glyph> glyphs = new HashMap<>();
    int lineHeight, base, pageW, pageH;

    private BitmapFont(String region) { this.region = region; }

    private static int u16(byte[] d, int p) { return (d[p] & 255) | (d[p + 1] & 255) << 8; }
    private static int s16(byte[] d, int p) { return (short) u16(d, p); }
    private static int u32(byte[] d, int p) { return u16(d, p) | u16(d, p + 2) << 16; }

    /** Reads a binary .fnt (info, common, pages and chars blocks; kerning is left out). Null if it is not one. */
    public static BitmapFont parse(byte[] d, String pageRegion) {
        if (d == null || d.length < 5 || d[0] != 'B' || d[1] != 'M' || d[2] != 'F' || d[3] != 3) return null;
        BitmapFont f = new BitmapFont(pageRegion);
        int p = 4;
        while (p + 5 <= d.length) {
            int type = d[p] & 255, size = u32(d, p + 1), b = p + 5;
            if (size < 0 || b + size > d.length) return null;
            if (type == 2 && size >= 15) {
                f.lineHeight = u16(d, b);
                f.base = u16(d, b + 2);
                f.pageW = u16(d, b + 4);
                f.pageH = u16(d, b + 6);
            } else if (type == 4) {
                for (int i = 0; i + 20 <= size; i += 20) {
                    int q = b + i;
                    f.glyphs.put(u32(d, q), new Glyph(u16(d, q + 4), u16(d, q + 6), u16(d, q + 8), u16(d, q + 10),
                            s16(d, q + 12), s16(d, q + 14), s16(d, q + 16)));
                }
            }
            p = b + size;
        }
        return f.glyphs.isEmpty() ? null : f;
    }

    /** Whether the font has a glyph for every character of s (the pickup font has Latin and Cyrillic, no CJK). */
    public boolean has(String s) {
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            if (!glyphs.containsKey(c)) return false;
        }
        return true;
    }

    private int advance(int c, int fixed) {
        Glyph g = glyphs.get(c);
        return fixed > 0 ? fixed : g == null ? 0 : g.xadv;
    }

    /** The text's width in points: the sum of the advances (or fixed for each character) times the zoom. */
    public float width(String s, int zoom, int fixed) {
        int w = 0;
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            w += advance(c, fixed);
        }
        return w * zoom;
    }

    /** The width of what is drawn: the advances, less what the last glyph's advance leaves empty after its ink. */
    public float inkWidth(String s, int zoom) {
        if (s.isEmpty()) return 0;
        Glyph g = glyphs.get(s.codePointBefore(s.length()));
        float w = width(s, zoom, 0);
        return g == null ? w : w - Math.max(0, g.xadv - g.xoff - g.w) * zoom;
    }

    /** s cut to fit max points of ink, with an ellipsis if the font has one. */
    public String fit(String s, int zoom, float max) {
        if (inkWidth(s, zoom) <= max) return s;
        String dots = glyphs.containsKey(0x2026) ? "\u2026" : "...";
        int lo = 0, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (inkWidth(s.substring(0, mid) + dots, zoom) <= max) lo = mid; else hi = mid - 1;
        }
        return s.substring(0, lo).trim() + dots;
    }

    /** Where a digit's drawn middle is below the line's top, in points: what rows of counters line up on. */
    public float digitMidY(int zoom) {
        Glyph g = glyphs.get((int) '0');
        return g == null ? 0 : (g.yoff + g.h / 2f) * zoom;
    }

    /** Draws s with the line's top-left at x, y; fixed > 0 makes every glyph's cell that many font pixels wide. Glyphs the font lacks are skipped. */
    public void draw(Painter p, String s, float x, float y, int zoom, int fixed, float alpha) {
        draw(p, s, x, y, zoom, fixed, alpha, -1);
    }

    /** As draw, with every glyph multiplied by tintRgb (T76: the clock font's glyphs are plain white); a negative tintRgb draws them as they are. */
    public void draw(Painter p, String s, float x, float y, int zoom, int fixed, float alpha, int tintRgb) {
        int pen = 0;
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            Glyph g = glyphs.get(c);
            if (g == null) continue;
            int adv = fixed > 0 ? fixed : g.xadv;
            // fixed cells: the glyph centred in its cell (a narrow 1 sits in the middle of the 6)
            float gx = x + (pen + g.xoff + (fixed > 0 ? (fixed - g.xadv) / 2f : 0)) * zoom;
            if (g.w > 0 && g.h > 0) {
                if (tintRgb < 0) p.spritePart(region, g.x, g.y, g.w, g.h, gx, y + g.yoff * zoom, zoom, alpha);
                else p.spritePartTint(region, g.x, g.y, g.w, g.h, gx, y + g.yoff * zoom, zoom, alpha, tintRgb);
            }
            pen += adv;
        }
    }
}
