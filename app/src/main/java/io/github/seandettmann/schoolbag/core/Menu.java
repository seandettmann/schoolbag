package io.github.seandettmann.schoolbag.core;

/**
 * What the Settings, Help, About and Performance pages share (T168; the stills are in the art repo,
 * tools/mockups/3dsplus/menus-final-2026-12-25). Positions are in the screen's 1240 x 1080 points. Names are
 * pictures of the game's menu words (mw_ regions) at 4x, sentences are Tempesta at BIG or SMALL, and marks sit
 * on the 4-point grid. A page covers the parchment's doodles first, then draws on it. Nothing here takes taps.
 */
final class Menu {
    /** Headers centre on HEAD_CX, everything else on CX; text keeps between LEFT and RIGHT. */
    static final float HEAD_CX = 600, CX = 606, LEFT = 230, RIGHT = 982;
    static final int Z = 4;
    static final float TITLE_SIZE = 140, TITLE_TRACK = TITLE_SIZE / 32f, TITLE_TOP = 128;
    /** The two sentence sizes, and their usual line pitches. */
    static final float BIG = 52, SMALL = 39, BIG_LEAD = 58, SMALL_LEAD = 46;
    /** How a line sits on its x: from it, centred on it, or ending at it. */
    static final int FROM = 0, MIDDLE = 1, ENDING = 2;
    /** How far the pointer's left edge is left of a choice, a named link and a sentence link. */
    static final float POINT_CHOICE = 60, POINT_NAME = 72, POINT_SENTENCE = 66;

    private final Hud h;
    private final Painter p;

    Menu(Hud h) {
        this.h = h;
        this.p = h.p();
    }

    // ---- pictures and words ----

    /** A region's drawn size in points at 4x, or 0, 0 when the bundle hasn't got it. */
    float width(String region) { int[] b = p.regionBounds(region); return b == null ? 0 : b[2] * Z; }

    float height(String region) { int[] b = p.regionBounds(region); return b == null ? 0 : b[3] * Z; }

    /** A region's drawn pixels centred on cx, cy, at zoom z. */
    void picture(String region, float cx, float cy, float z) {
        int[] b = p.regionBounds(region);
        if (b == null) return;
        p.spritePart(region, b[0], b[1], b[2], b[3], Math.round(cx - b[2] * z / 2f), Math.round(cy - b[3] * z / 2f), z, 1f);
    }

    /** A word standing on a base line, from x; returns its width. */
    float stand(String region, float x, float base, float alpha) {
        p.sprite(region, Math.round(x), base - height(region), Z, alpha);
        return width(region);
    }

    /** A word from x, centred up and down on my; returns its width. */
    float middle(String region, float x, float my, float alpha) {
        return stand(region, x, Math.round(my + height(region) / 2f), alpha);
    }

    /** The pointer beside what starts at x, on its middle my; before is one of the POINT_ distances. */
    void pointer(float x, float my, float before) {
        middle("mw_cur", x - before, my, 1f);
    }

    /** A page's title with a doodle gap points out from each end of it, at y; null doodles leave the title alone. */
    void header(String title, String left, String right, float gap, float y) {
        header(title, left, right, gap, y, y);
    }

    /** The same with the right doodle at its own height. */
    void header(String title, String left, String right, float gap, float leftY, float rightY) {
        float w = titleWidth(title);
        TabItems.spaced(h, Face.TITLE, TITLE_SIZE, TITLE_TRACK, TITLE_SIZE, title, Math.round(HEAD_CX - w / 2f), TITLE_TOP, Style.INK_1);
        if (left != null) picture(left, HEAD_CX - w / 2f - gap, leftY, Z);
        if (right != null) picture(right, HEAD_CX + w / 2f + gap, rightY, Z);
    }

    float titleWidth(String title) {
        return TabItems.spacedWidth(p, Face.TITLE, TITLE_SIZE, TITLE_TRACK, title);
    }

    // ---- sentences ----

    float sentenceWidth(String s, float size) {
        return TabItems.spacedWidth(p, Face.NUMBER, size, 0, s);
    }

    /** One line, its line box's top at y, sitting on x as align says; returns its width. */
    float sentence(String s, float x, float y, float size, int ink, int align) {
        float w = sentenceWidth(s, size);
        float x0 = Math.round(align == MIDDLE ? x - w / 2f : align == ENDING ? x - w : x);
        TabItems.spaced(h, Face.NUMBER, size, 0, size, s, x0, y, ink);
        return w;
    }

    /** A paragraph wrapped to width, its box from x, each line set in it as align says; returns the y after it. */
    float paragraph(String s, float x, float y, float width, float size, float lead, int ink, int align) {
        for (String line : TabItems.wrapSpaced(p, Face.NUMBER, size, 0, s, width)) {
            sentence(line, align == MIDDLE ? x + width / 2f : align == ENDING ? x + width : x, y, size, ink, align);
            y += lead;
        }
        return y;
    }

    // ---- marks ----

    void tick(float x, float y, int ink) {
        int[][] q = {{0, 16}, {4, 20}, {8, 24}, {12, 28}, {16, 24}, {20, 20}, {24, 16}, {28, 12}, {32, 8}, {36, 4}, {40, 0}};
        for (int[] a : q) p.rect(x + a[0], y + a[1], 8, 10, ink);
    }

    void cross(float x, float y, int ink) {
        for (int i = 0; i <= 28; i += 4) {
            p.rect(x + i, y + i, 10, 8, ink);
            p.rect(x + 28 - i, y + i, 10, 8, ink);
        }
    }

    /** The dotted leader from x0 to x1. */
    void dots(float x0, float x1, float y, int ink) {
        for (float x = x0; x < x1; x += 16) p.rect(x, y, 4, 4, ink);
    }

    /** What has to be typed, pale on a dark block with a slightly uneven edge; returns its right edge. */
    float chip(String s, float x, float y, float size) {
        float w = sentenceWidth(s, size) + 28, ht = size + 16;
        p.rect(x, y, w, ht, Style.CHIP);
        int[] j = {0, 4, 4, 0, 4, 0, 0, 4};
        for (int i = 0; i * 48 < w; i++) {
            float x1 = x + i * 48, sw = Math.min(48, x + w - x1);
            if (j[i % 8] > 0) p.rect(x1, y - 4, sw, 4, Style.CHIP);
            if (j[(i + 3) % 8] > 0) p.rect(x1, y + ht, sw, 4, Style.CHIP);
        }
        sentence(s, x + 14, y + 6, size, Style.HUD_TEXT, FROM);
        return x + w;
    }

    /** A visited room of the map, 96 across, with its type's icon and, if asked, the "something is left" mark. */
    void mapTile(String icon, float cx, float cy, boolean badge) {
        p.rect(cx - 48, cy - 48, 96, 96, Style.MAP_OUTLINE);
        p.rect(cx - 40, cy - 40, 80, 80, Style.MAP_VISITED);
        picture(icon, cx, cy, 6);
        if (badge) p.rect(cx + 20, cy + 20, 16, 16, Style.MAP_BADGE);
    }

    // ---- the paper ----

    /**
     * Paints out the parchment's printed doodles named in which, where a page's words would cross them: s star,
     * n nub, c scratches, d drips, r crystal, l hanged man, b strongman.
     */
    void cover(String which) {
        for (char c : which.toCharArray()) {
            int[] b = doodle(c);
            Hud.sheetPart(p, "paper3ds_plain", b[0], b[1], b[2], b[3]);
        }
    }

    /** A doodle's box on the parchment, in its own pixels. */
    static int[] doodle(char c) {
        switch (c) {
            case 's': return new int[]{28, 34, 52, 54};
            case 'n': return new int[]{18, 60, 29, 70};
            case 'c': return new int[]{29, 78, 56, 98};
            case 'd': return new int[]{164, 29, 211, 64};
            case 'r': return new int[]{213, 44, 232, 109};
            case 'l': return new int[]{18, 154, 56, 214};
            case 'b': return new int[]{167, 176, 237, 212};
            default: throw new IllegalArgumentException("no doodle " + c);
        }
    }
}
