package io.github.seandettmann.schoolbag.core;

import java.util.Locale;

/**
 * The hidden test card (About's version line, tapped three times): the same swatches in the same order
 * as the mod's, and the same 16-step grey ramp (docs/test-card.md), so the two screens' colours can be
 * compared by eye. It draws the raw values: no brightness factor, no scrap dimming. It needs no art; the
 * pixel shift is the view's, so it shifts like every page.
 */
final class TestCard {
    private TestCard() {}

    /** The swatches, left to right: the names and colours of docs/test-card.md. */
    static final String[] NAMES = {"menu wall", "paper tan", "paper shadow", "paper mid", "paper light", "ink", "grey", "black", "white"};
    static final int[] COLOURS = {Style.WALL, Style.PAPER, Style.PAPER_SHADOW, Style.PAPER_MID, Style.PAPER_LIGHT,
            Style.INK_1, Style.INK_3, Style.BLACK, Style.WHITE};
    static final int STEPS = 16;

    /** Ramp step i (0 to 15): round(255 * i / 15) on each of red, green and blue. */
    static int ramp(int i) {
        int v = Math.round(255f * i / (STEPS - 1));
        return Style.BLACK | v << 16 | v << 8 | v;
    }

    /** A colour as the card labels it: six hex digits. */
    static String hex(int argb) {
        return String.format(Locale.ROOT, "%06X", argb & 0xFFFFFF);
    }

    static void draw(Hud h) {
        Painter p = h.p();
        Ui ui = h.ui();
        p.rect(-12, -12, Hud.W + 24, Hud.H + 24, Style.BROWN); // past the edges, so the pixel shift shows no gap
        float left = 52, gap = 8, w = (Hud.W - 2 * left - gap * (NAMES.length - 1)) / NAMES.length;
        h.text(Face.TITLE, 40, 44, "TEST CARD", left, 40, Style.HUD_TEXT);

        float top = 140, height = 300;
        for (int i = 0; i < NAMES.length; i++) {
            float x = left + i * (w + gap);
            p.rect(x, top, w, height, COLOURS[i]);
            h.centered(Face.SMALL, 16, 20, NAMES[i], x, top + height + 12, w, Style.HUD_DIM);
            h.centered(Face.SMALL, 32, 36, hex(COLOURS[i]), x, top + height + 36, w, Style.HUD_TEXT);
        }

        float rampTop = 620, rampH = 200, step = (Hud.W - 2 * left) / STEPS;
        h.text(Face.SMALL, 32, 36, "Grey ramp, 16 steps", left, rampTop - 56, Style.HUD_DIM);
        for (int i = 0; i < STEPS; i++) {
            float x = left + i * step;
            p.rect(x, rampTop, step, rampH, ramp(i));
            h.centered(Face.SMALL, 32, 36, hex(ramp(i)).substring(0, 2), x, rampTop + rampH + 12, step, Style.HUD_TEXT);
        }

        // BACK, to About: the game's own tag is hand lettering on the paper sheet, which this page has none of
        float bx = left, by = 940;
        h.text(Face.TITLE, 60, 64, "BACK", bx, by, Style.HUD_TEXT);
        ui.hit(bx - 12, by - 12, 280, 96, () -> ui.settings = ui.testCard >= 0 ? "none" : "about"); // over a live run, About would hide the HUD page state
        topScreenSwitch(h, 400, by);
    }

    /**
     * "Top screen card": a switch that shows this same card on the game's screen (the mod's /testcard, T32). It
     * shows the state's testCard (ui.testCard: 1 on, 0 off); with no run (-1) it is greyed, the mod isn't
     * listening, and says so. A tap asks for the opposite; the state answers a moment later and the switch follows.
     */
    static void topScreenSwitch(Hud h, float x, float y) {
        Painter p = h.p();
        Ui ui = h.ui();
        boolean live = ui.testCard >= 0, on = ui.testCard == 1;
        h.text(Face.TITLE, 40, 64, "Top screen card", x, y + 6, live ? Style.HUD_TEXT : Style.HUD_DIM);
        float sx = x + 420, sw = 140, sh = 64, knob = 48;
        p.rect(sx, y + 2, sw, sh, !live ? Style.INK_2 : on ? Style.PLUS_DARK : Style.INK_3);
        p.rect(on ? sx + sw - knob - 8 : sx + 8, y + 10, knob, knob, live ? Style.HUD_TEXT : Style.INK_3);
        h.text(Face.SMALL, 32, 36, !live ? "Start a run first" : on ? "on" : "off", sx + sw + 28, y + 16,
                live ? Style.HUD_TEXT : Style.HUD_DIM);
        if (live) ui.hit(sx - 12, y - 10, sw + 24, sh + 24, () -> {
            Ui.TestCardSwitch s = ui.testCardSwitch;
            if (s != null) s.set(!(ui.testCard == 1));
        });
    }
}
