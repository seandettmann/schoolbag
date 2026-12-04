package io.github.seandettmann.schoolbag;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import io.github.seandettmann.schoolbag.core.Backdrops;
import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;

/**
 * The whole bottom screen: the HUD drawn at the mock-ups' 1240 x 1080 points,
 * scaled to fit the screen.
 *
 * It draws only when something changes (a new state, a tap, the run clock's
 * second) or when the frame just drawn asked to be drawn again for an
 * animation, and shows the Map tab when the game's Map button is pressed
 * (the only tab change it makes by itself). It also looks
 * after the OLED: the picture creeps a point at a time around a loop up to 8
 * points from the middle, everything can be drawn darker, and the screen
 * fades down when nothing changes for a while.
 */
final class HudView extends View implements Poller.Listener {
    interface OnChange { void onSettingsChanged(); }

    static final long GRACE = 5_000;            // silence kept as the same run (a floor loading)
    static final long DIM_AFTER = 120_000;      // a run with nothing changing for 2 minutes: dim
    static final long DIM_PAUSED = 30_000;      // the game's pause menu, untouched for 30 seconds: dim
    static final long FADE = 1_000;
    static final float DIM = 0.7f;              // how much darker, dimmed
    static final long SHIFT_EVERY = 30_000;     // pixel shift: a point every 30 seconds
    static final int SHIFT_REACH = 8;
    static final int[][] SHIFT = loop(SHIFT_REACH);
    static final int MARGIN = 12;               // the floor reaches past the edges, so the shift never shows a gap
    static final long AWAKE_AFTER = 300_000;    // the screen kept on until 5 minutes after a run
    static final float TAP_SLOP = 30, SWIPE = 120; // view pixels
    static final long TAP_TIME = 500, SWIPE_TIME = 600;

    // parts of the state that change without anything happening: the run clock, the mod's timing
    private static final Pattern NOISE = Pattern.compile("\"timeFrames\":[0-9.]+|\"perf\":\\{[^}]*\\}");

    final Ui ui = new Ui();
    final CanvasPainter painter;
    Words words;
    OnChange onChange;
    volatile Poller poller;

    // the mod's last answer and what it changed (all on the main thread)
    private Json.J state;
    private long lastAnswer;
    private String signature = "";
    private long lastChange = System.currentTimeMillis();
    private long clockSecond = -1;
    private String lastSeed = null;

    // the game's Map button, and its pause (for dimming)
    private long lastMapAt = -1;
    private boolean paused = false;

    // drawing
    private float scale = 1, ox, oy;
    private int[] shift = SHIFT[0];
    // the floor behind the page, one bitmap per look (only the showing one, the one fading out and the default are kept)
    private final Map<String, Bitmap> floors = new HashMap<>();
    private float floorScale = -1;
    private final Backdrops.Fade fade = new Backdrops.Fade();
    private final Paint fadePaint = new Paint();
    private boolean snapBackdrop = true;   // the next frame shows its look at once (start, a run joined or begun)
    private boolean backdropsOn = true;
    private boolean awake = false;
    private long awakeUntil = 0;
    private final Runnable tick = this::onTick;
    private final long[] frameAt = new long[4096], frameNs = new long[4096];
    private int frameHead = 0, frameCount = 0;
    private long frameNsSum = 0;

    // the touch in progress
    private float downX, downY;
    private long downAt;

    HudView(Context c) {
        super(c);
        painter = new CanvasPainter(c.getAssets());
        // the art decoded while the welcome page shows, not on a run's first frame
        Thread t = new Thread(painter::preload, "schoolbag-art");
        t.setPriority(Thread.MIN_PRIORITY);
        t.setDaemon(true);
        t.start();
    }

    // ---- from the poller thread ----

    @Override public void onState(Json.J s, String raw, String transport, float readMs) {
        String sig = NOISE.matcher(raw).replaceAll("");
        post(() -> apply(s, sig, transport, readMs));
    }

    @Override public void onSilence() {
        post(this::silence);
    }

    @Override public void onForeign() {
        post(() -> {
            boolean was = ui.foreignAt > ui.lastAnswer;
            ui.foreignAt = System.currentTimeMillis();
            silence();
            if (!was) invalidate(); // Isaac's line changes to say so
        });
    }

    // ---- on the main thread ----

    private void apply(Json.J s, String sig, String transport, float readMs) {
        long now = System.currentTimeMillis();
        int protocol = s.get("protocol").integer(0);
        String outdated = protocol > Poller.PROTOCOL ? "app" : protocol < Poller.PROTOCOL ? "mod" : null;
        boolean redraw = !ui.everAnswered || !Objects.equals(outdated, ui.outdated);
        ui.outdated = outdated;
        ui.modVersion = s.get("mod").get("version").str();
        ui.transport = transport;
        ui.readMs = readMs;
        Json.J perf = s.get("perf");
        if (perf.exists()) {
            ui.modPerf = String.format(java.util.Locale.ROOT, "%.2f ms a state, worst %.1f, worst frame %.1f",
                    perf.get("avgMs").num(), perf.get("maxMs").num(), perf.get("frameMaxMs").num());
        }
        if (!sig.equals(signature)) { signature = sig; lastChange = now; redraw = true; }

        boolean inRun = s.get("inRun").bool();
        boolean wasInRun = state != null && state.get("inRun").bool();
        if (wasInRun && !inRun) runEnded(state);
        long second = inRun ? s.get("run").get("timeFrames").lng() / 30 : -1;
        if (second != clockSecond) { clockSecond = second; redraw = true; }

        String seed = inRun ? s.get("run").get("seed").str() : null;
        boolean newRun = seed != null && (!wasInRun || !seed.equals(lastSeed));
        long mapAt = s.get("input").get("mapAt").lng();
        boolean pausedNow = inRun && s.get("pauseMenu").bool();
        String tabBefore = ui.tab;

        if (newRun || !wasInRun) snapBackdrop = true;
        if (newRun) {
            // every run starts on the Map tab, with Settings, Help or About closed
            ui.tab = "map";
            ui.detail = false;
            ui.roomDetail = false;
            ui.settings = "none";
        } else if (inRun && wasInRun && lastMapAt >= 0 && mapAt != lastMapAt) {
            // the game's Map button (Select): the Map tab. Otherwise the tabs stay
            // where you put them (Sean, Nov 27 2026: no following the game)
            ui.tab = "map";
        }
        if (!ui.tab.equals(tabBefore)) redraw = true;

        lastMapAt = inRun ? mapAt : -1;
        paused = pausedNow;
        if (seed != null) lastSeed = seed;
        state = s;
        lastAnswer = now;
        if (!ui.everAnswered) ui.welcomeFresh = true; // the next time the welcome page shows, a line for it
        ui.everAnswered = true;
        ui.firstDone = true;
        ui.lastAnswer = now;
        if (inRun) {
            awakeUntil = now + AWAKE_AFTER;
            if (!awake) { awake = true; setKeepScreenOn(true); }
        }
        if (redraw) invalidate();
    }

    private void silence() {
        long now = System.currentTimeMillis();
        if (state != null && now - lastAnswer > GRACE) {
            if (state.get("inRun").bool()) runEnded(state);
            state = null;
            signature = "";
            clockSecond = -1;
            lastChange = now;
            paused = false;
            invalidate();
        }
    }

    /**
     * A run is over, from the last state seen in it: won, lost, or left in
     * progress (a save and quit, or the game closed). The welcome page shows
     * again, with a line for how it ended.
     */
    private void runEnded(Json.J last) {
        String ended = last.get("run").get("ended").str();
        ui.runEnded("win".equals(ended) ? "win"
                : "loss".equals(ended) || last.get("death").get("gameOver").bool() ? "loss" : "saved",
                last.get("death").get("killer"));
    }

    /** The app has come back into view: the welcome page appears afresh. */
    void appeared() {
        ui.welcomeFresh = true;
        snapBackdrop = true;
        invalidate();
    }

    /**
     * Called when this screen has the controller and couldn't hand it back to
     * the game: "Tap the top screen to play" for 4 seconds in a run, and on the
     * welcome page's line until the game has it again.
     */
    void focusTaken() {
        ui.tapForController = true;
        if (live()) ui.focusNoteUntil = System.currentTimeMillis() + 4_000;
        invalidate();
    }

    /** Called when the game has the controller again. */
    void focusGiven() {
        if (ui.focusNoteUntil != 0 || ui.tapForController) {
            ui.focusNoteUntil = 0;
            ui.tapForController = false;
            invalidate();
        }
    }

    private boolean live() { return state != null && state.get("inRun").bool(); }

    // ---- drawing ----

    @Override protected void onDraw(Canvas canvas) {
        long t0 = System.nanoTime();
        long now = System.currentTimeMillis();
        int w = getWidth(), h = getHeight();
        scale = Math.min(w / 1240f, h / 1080f);
        ox = (w - 1240 * scale) / 2f;
        oy = (h - 1080 * scale) / 2f;
        shift = SHIFT[(int) ((now / SHIFT_EVERY) % SHIFT.length)];
        float x = ox + shift[0] * scale, y = oy + shift[1] * scale;
        canvas.drawColor(0xFF1D1410);
        drawFloor(canvas, x - MARGIN * scale, y - MARGIN * scale, now);
        painter.begin(canvas);
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(scale, scale);
        Hud.draw(painter, state, ui, words, now, false);
        canvas.restore();
        // the brightness setting and dimming, as one layer of black
        float dim = dimLevel(now);
        float light = ui.paperBrightness / 100f * (1 - dim);
        int shade = Math.round((1 - light) * 255);
        if (shade > 0) canvas.drawColor(Math.min(255, shade) << 24);
        Poller pl = poller;
        if (pl != null) pl.slow = dim > 0 || paused;
        ui.viewW = w;
        ui.viewH = h;
        ui.viewScale = scale;
        countFrame(now, System.nanoTime() - t0);
        schedule(now);
    }

    /**
     * The floor: the room's look, fading from the last one over half a second when the look changes
     * (both layers at the same origin, never through black). No fade at the app's start, a run joined
     * or begun, or when the setting changes; with the setting off it is always the default floor.
     */
    private void drawFloor(Canvas canvas, float fx, float fy, long now) {
        boolean on = ui.roomBackdrops;
        String look = live() ? Backdrops.look(state, ui) : Backdrops.DEFAULT;
        fade.set(look, now, snapBackdrop || on != backdropsOn || !live());
        snapBackdrop = false;
        backdropsOn = on;
        String under = fade.previous(now);
        if (under != null) {
            canvas.drawBitmap(floor(under), fx, fy, null);
            fadePaint.setAlpha(Math.round(255 * fade.alpha(now)));
            canvas.drawBitmap(floor(fade.current()), fx, fy, fadePaint);
        } else {
            canvas.drawBitmap(floor(fade.current()), fx, fy, null);
        }
        // let go of the looks no longer showing
        floors.keySet().removeIf(k -> !k.equals(fade.current()) && !k.equals(under) && !k.equals(Backdrops.DEFAULT));
    }

    /** A look's floor, drawn once at the screen's scale. */
    private Bitmap floor(String look) {
        if (floorScale != scale) { floors.clear(); floorScale = scale; }
        Bitmap b = floors.get(look);
        if (b == null) {
            int fw = Math.max(1, Math.round((1240 + 2 * MARGIN) * scale));
            int fh = Math.max(1, Math.round((1080 + 2 * MARGIN) * scale));
            b = Bitmap.createBitmap(fw, fh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.scale(scale, scale);
            painter.begin(c);
            Backdrops.draw(painter, look, 0, 0, 1240 + 2 * MARGIN, 1080 + 2 * MARGIN);
            floors.put(look, b);
        }
        return b;
    }

    /** 0 (not dimmed) to DIM (fully dimmed). */
    private float dimLevel(long now) {
        long start = dimStart();
        if (now < start) return 0;
        return Math.min(1f, (now - start) / (float) FADE) * DIM;
    }

    // only during a run: the welcome page relies on the pixel shift and its moving picture
    private long dimStart() {
        if (!ui.dim || !live()) return Long.MAX_VALUE;
        return lastChange + (paused ? DIM_PAUSED : DIM_AFTER);
    }

    /** The next time anything on screen needs drawing again, asked for once. */
    private void schedule(long now) {
        long next = ui.wakeAt;                                        // an animation
        long dimAt = dimStart();
        if (now < dimAt) next = Math.min(next, dimAt);                // dimming starts
        else if (now < dimAt + FADE) next = Math.min(next, now + 33); // dimming
        if (fade.fading(now)) next = Math.min(next, now + 33);        // one room's floor fading into another's
        next = Math.min(next, (now / SHIFT_EVERY + 1) * SHIFT_EVERY); // the next pixel shift
        if (awake) next = Math.min(next, awakeUntil);                 // the screen allowed to sleep
        removeCallbacks(tick);
        postDelayed(tick, Math.max(1, next - now));
    }

    private void onTick() {
        long now = System.currentTimeMillis();
        if (awake && now >= awakeUntil) {
            awake = false;
            setKeepScreenOn(false);
        }
        invalidate();
    }

    private void countFrame(long now, long ns) {
        int n = frameAt.length;
        if (frameCount == n) { // full: drop the oldest
            int oldest = (frameHead - frameCount + n) % n;
            frameNsSum -= frameNs[oldest];
            frameCount--;
        }
        frameAt[frameHead] = now;
        frameNs[frameHead] = ns;
        frameNsSum += ns;
        frameHead = (frameHead + 1) % n;
        frameCount++;
        while (frameCount > 0) {
            int oldest = (frameHead - frameCount + n) % n;
            if (frameAt[oldest] >= now - 60_000) break;
            frameNsSum -= frameNs[oldest];
            frameCount--;
        }
        ui.framesLastMinute = frameCount;
        ui.frameMs = frameCount == 0 ? 0 : frameNsSum / (float) frameCount / 1e6f;
    }

    // ---- touch ----

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                downAt = e.getEventTime();
                return true;
            case MotionEvent.ACTION_UP:
                break;
            default:
                return true;
        }
        long now = System.currentTimeMillis();
        boolean wasDim = dimLevel(now) > 0;
        lastChange = now;
        if (wasDim) { // the first touch only wakes the screen
            invalidate();
            return true;
        }
        float dx = e.getX() - downX, dy = e.getY() - downY;
        long held = e.getEventTime() - downAt;
        String before = settingsKey();
        String tabBefore = ui.tab;
        boolean acted = false;
        if (Math.abs(dx) > SWIPE && Math.abs(dx) > 2 * Math.abs(dy) && held < SWIPE_TIME
                && live() && "none".equals(ui.settings) && ui.outdated == null) {
            ui.stepTab(dx < 0 ? 1 : -1); // a swipe left: the next tab
            acted = !ui.tab.equals(tabBefore);
        } else if (Math.abs(dy) > SWIPE && Math.abs(dy) > 2 * Math.abs(dx) && held < SWIPE_TIME
                && live() && "none".equals(ui.settings) && ui.outdated == null) {
            acted = ui.scroll(dy < 0 ? 1 : -1); // a swipe up: the rows further down
        } else if (Math.hypot(dx, dy) < TAP_SLOP && held < TAP_TIME) {
            float hx = (downX - ox) / scale - shift[0], hy = (downY - oy) / scale - shift[1];
            acted = ui.tap(hx, hy);
        }
        if (acted) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            performClick();
        }
        if (!before.equals(settingsKey()) && onChange != null) onChange.onSettingsChanged();
        invalidate();
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    String settingsKey() {
        return ui.hideHud + "," + ui.dim + "," + ui.roomBackdrops + "," + ui.paperBrightness + "," + ui.language;
    }

    /**
     * The pixel shift's loop: a square spiral out from the middle to reach
     * points away, then back in along the same path, one point a step, so
     * the picture never jumps and spends as long at each place.
     */
    static int[][] loop(int reach) {
        List<int[]> out = new ArrayList<>();
        int cells = (2 * reach + 1) * (2 * reach + 1);
        int px = 0, py = 0, dir = 0, len = 1;
        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        out.add(new int[]{0, 0});
        while (out.size() < cells) {
            for (int leg = 0; leg < 2 && out.size() < cells; leg++) {
                for (int i = 0; i < len && out.size() < cells; i++) {
                    px += dirs[dir][0];
                    py += dirs[dir][1];
                    out.add(new int[]{px, py});
                }
                dir = (dir + 1) % 4;
            }
            len++;
        }
        List<int[]> all = new ArrayList<>(out);
        for (int i = out.size() - 2; i >= 1; i--) all.add(out.get(i));
        return all.toArray(new int[0][]);
    }
}
