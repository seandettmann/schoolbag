package io.github.seandettmann.schoolbag;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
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
import io.github.seandettmann.schoolbag.core.FloorFade;
import io.github.seandettmann.schoolbag.core.Gamma;
import io.github.seandettmann.schoolbag.core.Hud;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.LongPress;
import io.github.seandettmann.schoolbag.core.RestartKey;
import io.github.seandettmann.schoolbag.core.RunFade;
import io.github.seandettmann.schoolbag.core.Ui;
import io.github.seandettmann.schoolbag.core.Words;
import io.github.seandettmann.schoolbag.core.Language;

/**
 * The whole bottom screen: the HUD drawn at the mock-ups' 1240 x 1080 points,
 * scaled to fit the screen.
 *
 * It draws only when something changes (a new state, a tap, the run clock's
 * second) or when the frame just drawn asked to be drawn again for an
 * animation, and shows the Map tab when the game's Map button is pressed
 * (the only tab change it makes by itself). It also looks
 * after the OLED: the picture creeps a point at a time around a loop up to 8
 * points from the middle. (Brightness and sleep are the player's, on the Thor.)
 */
final class HudView extends View implements Poller.Listener {
    interface OnChange { void onSettingsChanged(); }

    static final long GRACE = RunFade.GRACE;    // silence kept as the same run (a floor loading): the HUD stays up, no run-end fade (F2)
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
    Language language;
    String wordsLanguage;   // what words are in
    OnChange onChange;
    Runnable onLive, onRunOver;   // T128: open the live readings view; the run it belongs to is over
    volatile Poller poller;

    // the mod's last answer and what it changed (all on the main thread)
    private Json.J state;
    private long lastAnswer;
    private long loadingAt;
    private static final long LOADING_MAX = 20_000;
    private String signature = "";
    private long clockSecond = -1;
    private String lastSeed = null;

    // the game's Map button, and its pause (the app reads the state less often then)
    private long lastMapAt = -1;
    private boolean paused = false;

    // the game's gamma setting (state.options.gamma): when not 1.0 the finished frame goes through the curve as
    // a GPU RenderEffect on this view (T26, T26b); API 33+ only, below that the frame draws as at gamma 1.0
    private final Gamma gamma = new Gamma();

    // drawing
    private float scale = 1, ox, oy;
    private int[] shift = SHIFT[0];
    // the floor behind the page, one bitmap per look (only the showing one, the one fading out and the default are kept)
    private final Map<String, Bitmap> floors = new HashMap<>();
    private float floorScale = -1;
    private final Backdrops.Fade fade = new Backdrops.Fade();
    private final Paint fadePaint = new Paint();
    private boolean snapBackdrop = true;   // the next frame shows its look at once (start, a run joined or begun)
    private String bgKey = "";            // the Backgrounds settings the floor was last drawn for: a change shows at once
    private boolean awake = false;
    private long awakeUntil = 0;
    private final Runnable tick = this::onTick;
    private final long[] frameAt = new long[4096], frameNs = new long[4096];
    private int frameHead = 0, frameCount = 0;
    private long frameNsSum = 0;

    // the touch in progress
    private float downX, downY;
    private long downAt;
    private boolean stroking;   // W2: it is a stroke (draw mode), not a tap or swipe
    // T128: the long-press on the time line that opens the live readings view (LongPress is the rule)
    private final LongPress press = new LongPress();
    private final Runnable longTick = this::onLongTick;
    private final Runnable keyTick = this::onKeyTick;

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
        post(() -> apply(s, sig, raw, transport, readMs));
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

    private void apply(Json.J s, String sig, String raw, String transport, float readMs) {
        long now = System.currentTimeMillis();
        if (s.get("loading").bool()) {   // a run is being set up: to black, and wait for it
            if (!live() && !ui.runFade.loading) {
                ui.runFade.loading = true;
                loadingAt = now;
                invalidate();
            }
            return;
        }
        ui.runFade.loading = false;
        int protocol = s.get("protocol").integer(0);
        String outdated = protocol > Poller.PROTOCOL ? "app" : protocol < Poller.PROTOCOL ? "mod" : null;
        boolean redraw = !ui.everAnswered || !Objects.equals(outdated, ui.outdated);
        ui.outdated = outdated;
        ui.modVersion = s.get("mod").get("version").str();
        ui.transport = transport;
        ui.readMs = readMs;
        if (s.get("perf").exists()) ui.perf = s.get("perf");   // kept until the next one: it is missing for the first 5 seconds
        if (!sig.equals(signature)) { signature = sig; redraw = true; }
        // T172: the game's language (read by the poller) may have changed
        if (!language.app().equals(wordsLanguage)) {
            wordsLanguage = language.app();
            words = App.words(getContext().getAssets(), wordsLanguage);
            redraw = true;
        }
        // an older mod sends no options: no curve, as before
        if (gamma.set(s.get("options").get("gamma").num(1))) { redraw = true; applyCurve(); }

        boolean inRun = s.get("inRun").bool();
        boolean wasInRun = state != null && state.get("inRun").bool();
        if (wasInRun && !inRun) runEnded(state);
        // W2: the player's strokes: a run's go when it ends or a new one begins; the waiting page's when the mod's session id changes
        ui.ink.track(s.get("session").exists() ? s.get("session").str(null) : null, inRun, inRun ? s.get("run").get("seed").str(null) : null);
        long second = inRun ? s.get("run").get("timeFrames").lng() / 30 : -1;
        if (second != clockSecond) { clockSecond = second; redraw = true; }

        String seed = inRun ? s.get("run").get("seed").str() : null;
        boolean newRun = seed != null && (!wasInRun || !seed.equals(lastSeed));
        long mapAt = s.get("input").get("mapAt").lng();
        boolean pausedNow = inRun && s.get("pauseMenu").bool();
        String tabBefore = ui.tab;

        if (newRun || !wasInRun) { snapBackdrop = true; ui.floorFade.reset(); ui.decals.reset(); }   // a run starting is no floor change (F2 owns it)
        if (newRun) {
            // every run starts on the Map tab, with Settings, Help or About closed
            ui.tab = "map";
            ui.mapFollow = true;
            ui.followRoom = -1;
            ui.restItems();
            ui.settings = "none";
            if (onRunOver != null) onRunOver.run();   // T128
            ui.restNotes();   // the Notes page's taps (N2b)
        } else if (inRun && wasInRun && lastMapAt >= 0 && mapAt != lastMapAt) {
            // the game's Map button (Select): the Map tab. Otherwise the tabs stay
            // where you put them (Sean, Nov 27 2026: no following the game). With the Map already
            // showing, it toggles between following the player and the whole floor
            ui.mapButton(s);
        }
        if (!ui.tab.equals(tabBefore)) redraw = true;

        lastMapAt = inRun ? mapAt : -1;
        paused = pausedNow;
        if (seed != null) lastSeed = seed;
        state = s;
        if (!RestartKey.offered(s)) ui.restart.cancel(now);
        lastAnswer = now;
        if (!ui.everAnswered) ui.welcomeFresh = true; // the next time the welcome page shows, a line for it
        ui.everAnswered = true;
        ui.firstDone = true;
        ui.lastAnswer = now;
        if (inRun) {
            awakeUntil = now + AWAKE_AFTER;
            if (!awake) { awake = true; setKeepScreenOn(true); }
        }
        if (redraw && !(ui.launch.holding() && !inRun)) invalidate();   // T141: the black hold shows nothing of the state
    }

    /** T141: the mod's loading message: the game has just started. */
    void isaacLoaded() {
        if (ui.isaacLoaded(state, System.currentTimeMillis())) invalidate();
    }

    private void silence() {
        long now = System.currentTimeMillis();
        if (ui.runFade.loading && now - loadingAt > LOADING_MAX) {   // the run never came: back to the page
            ui.runFade.loading = false;
            invalidate();
        }
        if (state != null && RunFade.graceOver(now, lastAnswer)
                && !RunFade.waitsForExit(state, Poller.UDP.equals(ui.transport))) {
            if (state.get("inRun").bool()) runEnded(state);
            ui.ink.silence(now, lastAnswer);   // W2: the same grace: a run's strokes go with it
            state = null;
            ui.restart.cancel(now);
            signature = "";
            clockSecond = -1;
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
        if (onRunOver != null) onRunOver.run();   // T128: the live view does not outlive the run
        String ended = last.get("run").get("ended").str();
        ui.runEnded("win".equals(ended) ? "win"
                : "loss".equals(ended) || last.get("death").get("gameOver").bool() ? "loss" : "saved",
                last.get("death").get("killer"));
    }

    /** The app has come back into view: the welcome page appears afresh. */
    void appeared() {
        ui.welcomeFresh = true;
        snapBackdrop = true;
        ui.floorFade.reset();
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

    /** Puts the game's gamma curve on this view as a GPU effect; below API 33 there is none. */
    private void applyCurve() {
        if (Build.VERSION.SDK_INT < 33) return;
        Curve33.set(this, gamma.active() ? 1f / gamma.value() : 0f);
    }

    /** Every API 33 type lives here, so HudView itself loads on API 29. */
    @android.annotation.TargetApi(33)
    private static final class Curve33 {
        private static android.graphics.RuntimeShader shader;

        static void set(View v, float invG) {
            if (invG <= 0f) {
                v.setRenderEffect(null);
                return;
            }
            if (shader == null) {
                shader = new android.graphics.RuntimeShader(
                        "uniform shader content;\n"
                        + "uniform float invG;\n"
                        + "half4 main(float2 xy) {\n"
                        + "    float4 c = float4(content.eval(xy));\n"
                        + "    if (c.a <= 0.0) return half4(c);\n"
                        + "    float3 rgb = pow(clamp(c.rgb / c.a, 0.0, 1.0), float3(invG));\n"
                        + "    return half4(float4(rgb * c.a, c.a));\n"
                        + "}\n");
            }
            shader.setFloatUniform("invG", invG);
            v.setRenderEffect(android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content"));
        }
    }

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
        canvas.drawColor(Backdrops.fill(Backdrops.mode(ui)));
        if (live()) { ui.floorFade.track(state, now); ui.decals.track(state); } else ui.floorFade.reset();   // F1: before the floor, which fades with it
        ui.runFade.track(Hud.live(state, ui) ? state : null, now);   // F2: before the floor, which stays the run's while the HUD fades out
        drawFloor(canvas, x - MARGIN * scale, y - MARGIN * scale, now);
        readBattery(now);
        painter.begin(canvas);
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(scale, scale);
        Hud.draw(painter, state, ui, words, now, false);
        canvas.restore();
        Poller pl = poller;
        if (pl != null) pl.slow = paused;
        ui.viewW = w;
        ui.viewH = h;
        ui.viewScale = scale;
        countFrame(now, System.nanoTime() - t0);
        schedule(now);
    }

    /**
     * The floor: the ground, look and wall doodle of Backdrops.key, fading from the last one over half a second
     * when it changes (600 ms with a floor change or a Backgrounds setting change; both layers at the same origin, never
     * through black). No fade at the app's start, a run joined or begun.
     */
    private void drawFloor(Canvas canvas, float fx, float fy, long now) {
        String settings = ui.bgMode;
        // F2: while a run's HUD fades out (the run ended), the floor under the returning welcome wall is still the run's
        Json.J floorOf = Hud.live(state, ui) ? state : ui.runFade.held();
        String look = Backdrops.key(live() ? state : floorOf, ui);
        // F1: a floor change fades the floor over 600 ms with the map; so does the Backgrounds setting changing, in a run or between runs (it used to cut)
        boolean settingChanged = !bgKey.isEmpty() && !settings.equals(bgKey);
        fade.set(look, now, Backdrops.snap(snapBackdrop, live() || floorOf != null, settingChanged), Backdrops.fadeMs(settingChanged, ui.floorFade.floorFading(now)));
        snapBackdrop = false;
        bgKey = settings;
        String under = fade.previous(now);
        if (under != null) {
            canvas.drawBitmap(floor(under), fx, fy, null);
            fadePaint.setAlpha(Math.round(255 * fade.alpha(now)));
            canvas.drawBitmap(floor(fade.current()), fx, fy, fadePaint);
        } else {
            canvas.drawBitmap(floor(fade.current()), fx, fy, null);
        }
        // let go of the floors no longer showing
        floors.keySet().removeIf(k -> !k.equals(fade.current()) && !k.equals(under));
    }

    /** A key's floor (Backdrops.key), drawn once at the screen's scale. */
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

    private long batteryAt = -1;

    /**
     * T121: the battery on Performance and its Details. The sticky ACTION_BATTERY_CHANGED broadcast (no permission needed) is read
     * when either page opens and about every 10 s while it stays open; nothing is read while both are closed.
     */
    private void readBattery(long now) {
        if (!"perf".equals(ui.settings) && !"details".equals(ui.settings)) { batteryAt = -1; return; }
        if (batteryAt >= 0 && now - batteryAt < 10_000) return;
        batteryAt = now;
        android.content.Intent i = getContext().registerReceiver(null, new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return;
        int level = i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1), scale = i.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1);
        ui.batteryPct = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) : -1;
        ui.batteryTenthsC = i.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, -1);
    }

    /** The next time anything on screen needs drawing again, asked for once. */
    private void schedule(long now) {
        long next = ui.wakeAt;                                        // an animation
        if (fade.fading(now)) next = Math.min(next, now + 33);        // one room's floor fading into another's
        if (!ui.launch.holding()) next = Math.min(next, (now / SHIFT_EVERY + 1) * SHIFT_EVERY); // the next pixel shift (T141: none while holding, two minutes at most)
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

    private int strokeFinger = -1, otherFinger = -1;   // T155: the pointer drawing, and the second one of a two-finger tap

    /** A view pixel in the HUD's points. */
    private float hudX(float x) { return (x - ox) / scale - shift[0]; }
    private float hudY(float y) { return (y - oy) / scale - shift[1]; }

    private boolean swipeTouch;   // T187: the touch began off Rainbow Baby, so it may swipe or scroll
    private boolean launchTouch;   // T141: the touch began during the launch fade: it does nothing but end the black hold

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) launchTouch = ui.launch.active();
        if (launchTouch) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                downX = e.getX();
                downY = e.getY();
                downAt = e.getEventTime();
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP
                    && Math.hypot(e.getX() - downX, e.getY() - downY) < TAP_SLOP && e.getEventTime() - downAt < TAP_TIME) {
                ui.launch.tap(System.currentTimeMillis());
                invalidate();
            }
            return true;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                downAt = e.getEventTime();
                strokeFinger = e.getPointerId(0);
                otherFinger = -1;
                swipeTouch = ui.ink.swipes(hudX(downX), hudY(downY));
                // W2: in draw mode a touch off the icon column draws or erases (Ink decides); the icons keep their taps
                stroking = ui.ink.begin(hudX(downX), hudY(downY));
                if (stroking) { press.cancel(); invalidate(); }
                else {
                    boolean eligible = live() && "none".equals(ui.settings) && ui.outdated == null
                            && ui.onTimeLine((downX - ox) / scale - shift[0], (downY - oy) / scale - shift[1]);
                    press.down(downX, downY, e.getEventTime(), eligible);
                    removeCallbacks(longTick);
                    if (eligible) postDelayed(longTick, LongPress.HOLD_MS);
                    // T173: the R Key, held
                    removeCallbacks(keyTick);
                    if (RestartKey.available(state, ui) && ui.restart.down(hudX(downX), hudY(downY), e.getEventTime(), System.currentTimeMillis())) {
                        postDelayed(keyTick, RestartKey.HOLD_MS);
                        invalidate();
                    }
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                press.move(e.getX(), e.getY());
                ui.restart.move(hudX(e.getX()), hudY(e.getY()), System.currentTimeMillis());
                if (stroking) {
                    int f = e.findPointerIndex(strokeFinger), o = e.findPointerIndex(otherFinger);   // T155: by finger, not by place in the event
                    if (f >= 0) {
                        for (int i = 0; i < e.getHistorySize(); i++) ui.ink.move(hudX(e.getHistoricalX(f, i)), hudY(e.getHistoricalY(f, i)));
                        ui.ink.move(hudX(e.getX(f)), hudY(e.getY(f)));
                    }
                    if (o >= 0) ui.ink.secondMove(hudX(e.getX(o)), hudY(e.getY(o)));
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                ui.restart.cancel(System.currentTimeMillis());   // T173: a second finger
                invalidate();
                if (stroking) {
                    int i = e.getActionIndex();
                    if (e.getPointerCount() == 2 && otherFinger < 0) {
                        otherFinger = e.getPointerId(i);
                        ui.ink.second(hudX(e.getX(i)), hudY(e.getY(i)), e.getEventTime() - downAt);
                    } else ui.ink.noTap();
                }
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (stroking) {
                    int i = e.getActionIndex(), id = e.getPointerId(i);
                    if (id == strokeFinger) {
                        ui.ink.move(hudX(e.getX(i)), hudY(e.getY(i)));
                        ui.ink.end();
                        strokeFinger = -1;
                        invalidate();
                    } else if (id == otherFinger) {
                        ui.ink.secondMove(hudX(e.getX(i)), hudY(e.getY(i)));
                        otherFinger = -1;
                    }
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                press.cancel();
                removeCallbacks(keyTick);
                ui.restart.up(System.currentTimeMillis());
                invalidate();
                removeCallbacks(longTick);
                if (stroking) { stroking = false; ui.ink.noTap(); ui.ink.cancel(); invalidate(); }
                return true;
            case MotionEvent.ACTION_UP:
                if (stroking) {
                    if (e.getPointerId(e.getActionIndex()) == strokeFinger) ui.ink.move(hudX(e.getX()), hudY(e.getY()));
                    else if (e.getPointerId(e.getActionIndex()) == otherFinger) ui.ink.secondMove(hudX(e.getX()), hudY(e.getY()));
                    stroking = false;
                    ui.ink.end();
                    ui.ink.release(e.getEventTime() - downAt);   // T155: a two-finger tap undoes
                    invalidate();
                    return true;
                }
                break;
            default:
                return true;
        }
        removeCallbacks(longTick);
        if (press.up()) { invalidate(); return true; }   // T128: the long-press already did its work: the lift is not a tap
        removeCallbacks(keyTick);
        if (ui.restart.up(System.currentTimeMillis())) { invalidate(); return true; }   // T173: the R Key's touch is no tap
        float dx = e.getX() - downX, dy = e.getY() - downY;
        long held = e.getEventTime() - downAt;
        String before = settingsKey();
        String tabBefore = ui.tab;
        boolean acted = false;
        boolean run = swipeTouch && live() && "none".equals(ui.settings) && ui.outdated == null;
        if (Math.abs(dx) > SWIPE && Math.abs(dx) > 2 * Math.abs(dy) && held < SWIPE_TIME && run) {
            ui.stepTab(dx < 0 ? 1 : -1); // a swipe left: the next tab
            acted = !ui.tab.equals(tabBefore);
        } else if (Math.abs(dy) > SWIPE && Math.abs(dy) > 2 * Math.abs(dx) && held < SWIPE_TIME && run) {
            acted = ui.scroll(dy < 0 ? 1 : -1, (downX - ox) / scale - shift[0]); // a swipe up: the rows further down (T69: where it began)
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

    /** T122: the finger has stayed on the time line for 600 ms: the testing page opens, or closes. */
    private void onLongTick() {
        if (!press.due(android.os.SystemClock.uptimeMillis())) return;
        if (onLive != null) onLive.run();
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }

    /** T173: the R Key has been down for a second: one POST /restart, off this thread, and a buzz. */
    private void onKeyTick() {
        int send = ui.restart.due(android.os.SystemClock.uptimeMillis(), System.currentTimeMillis(), RestartKey.available(state, ui));
        invalidate();
        if (send == 0) return;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        new Thread(() -> {
            if (!Poller.postRestart()) post(() -> {
                ui.restart.failed(send, System.currentTimeMillis());
                invalidate();
            });
        }, "schoolbag-restart").start();
    }

    @Override public boolean performClick() { return super.performClick(); }

    String settingsKey() {
        return ui.hideHud + "," + ui.bgMode + "," + ui.saveStats();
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
