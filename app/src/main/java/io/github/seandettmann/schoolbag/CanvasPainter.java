package io.github.seandettmann.schoolbag;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import io.github.seandettmann.schoolbag.core.Christmas;
import io.github.seandettmann.schoolbag.core.Face;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Ink;
import io.github.seandettmann.schoolbag.core.Painter;
import io.github.seandettmann.schoolbag.core.Tint;

/** Draws the HUD onto Android's Canvas from the art bundle in the app's assets. */
final class CanvasPainter implements Painter {
    private final AssetManager assets;
    private final Map<String, Bitmap> bitmaps = new HashMap<>();
    private final Map<String, int[]> regions = new HashMap<>();
    private final Map<String, String> regionSheet = new HashMap<>();
    private final Map<Face, Typeface> faces = new HashMap<>();
    private final Map<String, int[]> bounds = new HashMap<>();
    private final Paint sprite = new Paint();
    private final Paint fill = new Paint();
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Deque<Float> brightStack = new ArrayDeque<>();
    private float bright = 1f;
    private Canvas canvas;

    CanvasPainter(AssetManager assets) {
        this.assets = assets;
        sprite.setFilterBitmap(false);
        sprite.setAntiAlias(false);
        try {
            Json.J r = Json.parse(App.read(assets, "art/regions.json"));
            for (Map.Entry<String, Object> e : r.map().entrySet()) {
                Json.J v = new Json.J(e.getValue());
                regionSheet.put(e.getKey(), v.at(0).str());
                regions.put(e.getKey(), new int[]{v.at(1).integer(), v.at(2).integer(), v.at(3).integer(), v.at(4).integer()});
            }
        } catch (Exception e) {
            // no art bundle: the HUD draws its text and nothing else
        }
        for (Face f : Face.values()) {
            Typeface t = Typeface.DEFAULT;
            if (f.file != null) {
                try { t = Typeface.createFromAsset(assets, "art/" + f.file); } catch (Exception ignored) { }
            }
            faces.put(f, t);
        }
    }

    void begin(Canvas c) {
        canvas = c;
        bright = 1f;
        layerStack.clear();
        sprite.setXfermode(null);
        brightStack.clear();
        sprite.setColorFilter(null);
    }

    // a sheet is decoded the first time it's drawn, or ahead of time by preload()
    // on another thread; the lock is never held while decoding
    private Bitmap bitmap(String path) {
        synchronized (bitmaps) {
            if (bitmaps.containsKey(path)) return bitmaps.get(path);
        }
        Bitmap b = null;
        try (InputStream in = assets.open("art/" + path)) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            b = BitmapFactory.decodeStream(in, null, o);
        } catch (Exception ignored) { }
        synchronized (bitmaps) {
            if (bitmaps.containsKey(path)) return bitmaps.get(path);
            bitmaps.put(path, b);
        }
        return b;
    }

    /** Decodes every sheet now (about 8 MB), so the first frame of a run doesn't wait for them. */
    void preload() {
        for (String sheet : new HashSet<>(regionSheet.values())) bitmap("sheets/" + sheet);
    }

    private void blit(Bitmap b, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {
        if (b == null || sw <= 0 || sh <= 0) return;
        src.set(sx, sy, sx + sw, sy + sh);
        dst.set(x, y, x + sw * zoom, y + sh * zoom);
        sprite.setAlpha(Math.round(Math.max(0, Math.min(1, alpha)) * 255));
        canvas.drawBitmap(b, src, dst, sprite);
    }

    @Override public void sprite(String region, float x, float y, float zoom, float alpha) {
        int[] q = regions.get(region);
        if (q == null) return;
        blit(bitmap("sheets/" + regionSheet.get(region)), q[0], q[1], q[2], q[3], x, y, zoom, alpha);
    }

    @Override public void spritePart(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {
        int[] q = regions.get(region);
        if (q == null) return;
        blit(bitmap("sheets/" + regionSheet.get(region)), q[0] + sx, q[1] + sy, sw, sh, x, y, zoom, alpha);
    }

    private final Paint added = new Paint();
    private int addedRgb;

    @Override public void spritePartAdd(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha, int rgb) {
        int[] q = regions.get(region);
        Bitmap b = q == null ? null : bitmap("sheets/" + regionSheet.get(region));
        if (b == null || sw <= 0 || sh <= 0) return;
        if (added.getColorFilter() == null || addedRgb != rgb) {
            added.setFilterBitmap(false);
            added.setColorFilter(new android.graphics.LightingColorFilter(0xFFFFFFFF, rgb & 0xFFFFFF));
            addedRgb = rgb;
        }
        added.setAlpha(Math.round(Math.max(0, Math.min(1, alpha)) * 255));
        src.set(q[0] + sx, q[1] + sy, q[0] + sx + sw, q[1] + sy + sh);
        dst.set(x, y, x + sw * zoom, y + sh * zoom);
        canvas.drawBitmap(b, src, dst, added);
    }

    // W2: a page's strokes, kept as one bitmap per layer (1240 x 1080, the HUD's points) that only the changed rectangle of is rewritten;
    // a layer cleared or drawn again (T155: an undo) is wiped and filled afresh. Blitted at the HUD's scale, no smoothing, like the sprites.
    private final Map<Ink.Layer, Object[]> inks = new java.util.WeakHashMap<>();
    private final Paint inkPaint = new Paint();

    @Override public void ink(Ink.Layer layer, int lineArgb, int edgeArgb, int shadeArgb, int grainArgb) {
        Object[] c = inks.get(layer);
        int[] r;
        if (c == null || (Integer) c[1] != layer.generation) {
            if (c == null) c = new Object[]{Bitmap.createBitmap(Ink.W, Ink.H, Bitmap.Config.ARGB_8888), layer.generation};
            else { ((Bitmap) c[0]).eraseColor(0); c[1] = layer.generation; }
            inks.put(layer, c);
            layer.takeDirty();
            r = layer.bounds();                // a fresh copy takes everything drawn so far
        } else {
            r = layer.takeDirty();
        }
        Bitmap b = (Bitmap) c[0];
        if (r != null) {
            int w = r[2] - r[0] + 1, h = r[3] - r[1] + 1;
            byte[] codes = new byte[w * h];
            int[] argb = new int[w * h];
            layer.copy(r[0], r[1], w, h, codes);
            int[] colours = {0, lineArgb, edgeArgb, shadeArgb, grainArgb};   // by the layer's code
            for (int i = 0; i < codes.length; i++) argb[i] = colours[codes[i]];
            b.setPixels(argb, 0, w, r[0], r[1], w, h);
        }
        inkPaint.setFilterBitmap(false);
        inkPaint.setAntiAlias(false);
        canvas.drawBitmap(b, 0, 0, inkPaint);
    }

    private final Paint tint = new Paint();
    private int tintRgb;

    @Override public void spritePartTint(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha, int rgb) {
        int[] q = regions.get(region);
        Bitmap b = q == null ? null : bitmap("sheets/" + regionSheet.get(region));
        if (b == null || sw <= 0 || sh <= 0) return;
        if (tint.getColorFilter() == null || tintRgb != rgb) {
            tint.setFilterBitmap(false);
            tint.setColorFilter(new android.graphics.LightingColorFilter(0xFF000000 | (rgb & 0xFFFFFF), 0));
            tintRgb = rgb;
        }
        tint.setAlpha(Math.round(Math.max(0, Math.min(1, alpha)) * 255));
        src.set(q[0] + sx, q[1] + sy, q[0] + sx + sw, q[1] + sy + sh);
        dst.set(x, y, x + sw * zoom, y + sh * zoom);
        canvas.drawBitmap(b, src, dst, tint);
    }

    // a region recoloured by Tint.map, made the first time it is drawn in those colours
    private final Map<String, Bitmap> tinted = new HashMap<>();

    @Override public void spriteTinted(String region, float x, float y, float zoom, float alpha, int outline, int fill, int shade) {
        int[] q = regions.get(region);
        Bitmap b = q == null ? null : bitmap("sheets/" + regionSheet.get(region));
        if (b == null) return;
        String key = region + ":" + outline + ":" + fill + ":" + shade;
        Bitmap t = tinted.get(key);
        if (t == null) {
            int[] px = new int[q[2] * q[3]];
            b.getPixels(px, 0, q[2], q[0], q[1], q[2], q[3]);
            t = Bitmap.createBitmap(Tint.map(px, outline, fill, shade), q[2], q[3], Bitmap.Config.ARGB_8888);
            tinted.put(key, t);
        }
        blit(t, 0, 0, q[2], q[3], x, y, zoom, alpha);
    }

    @Override public void tile(String region, float x, float y, float w, float h, float zoom) {
        int[] q = regions.get(region);
        if (q == null) return;
        canvas.save();
        canvas.clipRect(x, y, x + w, y + h);
        for (float ty = y; ty < y + h; ty += q[3] * zoom)
            for (float tx = x; tx < x + w; tx += q[2] * zoom) sprite(region, tx, ty, zoom, 1f);
        canvas.restore();
    }

    @Override public int[] size(String region) {
        int[] q = regions.get(region);
        return q == null ? null : new int[]{q[2], q[3]};
    }

    @Override public int[] regionBounds(String region) {
        String k = "region:" + region;
        if (bounds.containsKey(k)) return bounds.get(k);
        int[] q = regions.get(region);
        Bitmap b = q == null ? null : bitmap("sheets/" + regionSheet.get(region));
        int[] r = null;
        if (b != null) {
            int minX = q[2], minY = q[3], maxX = -1, maxY = -1;
            for (int y = 0; y < q[3]; y++)
                for (int x = 0; x < q[2]; x++)
                    if ((b.getPixel(q[0] + x, q[1] + y) >>> 24) > 0) {
                        minX = Math.min(minX, x); minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                    }
            r = maxX < 0 ? new int[]{0, 0, q[2], q[3]} : new int[]{minX, minY, maxX - minX + 1, maxY - minY + 1};
        }
        bounds.put(k, r);
        return r;
    }

    private boolean christmas;

    @Override public void christmas(boolean on) { christmas = on; }

    // T181: the ID whose file holds the picture to draw: the Christmas one while it's on and in the bundle
    private int look(String kind, int id) {
        int other = Christmas.picture(christmas, kind, id);
        return other != id && bitmap(kind + "/" + other + ".png") != null ? other : id;
    }

    private Bitmap picture(String kind, int id) { return bitmap(kind + "/" + look(kind, id) + ".png"); }

    @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
        Bitmap b = picture(kind, id);
        if (b == null) return false;
        int[] q = trim ? pictureBounds(kind, id) : new int[]{0, 0, Math.min(32, b.getWidth()), Math.min(32, b.getHeight())};
        blit(b, q[0], q[1], q[2], q[3], x, y, zoom, alpha);
        return true;
    }

    // an item picture in one colour (the game's outline round a charged active)
    private final Paint flat = new Paint();
    private int flatColour;

    @Override public void silhouette(String kind, int id, float x, float y, float zoom, int argb, boolean trim) {
        Bitmap b = picture(kind, id);
        if (b == null) return;
        int[] q = trim ? pictureBounds(kind, id) : new int[]{0, 0, Math.min(32, b.getWidth()), Math.min(32, b.getHeight())};
        if (q == null || q[2] <= 0 || q[3] <= 0) return;
        if (flat.getColorFilter() == null || flatColour != argb) {
            flat.setFilterBitmap(false);
            flat.setColorFilter(new PorterDuffColorFilter(argb, PorterDuff.Mode.SRC_IN));
            flatColour = argb;
        }
        src.set(q[0], q[1], q[0] + q[2], q[1] + q[3]);
        dst.set(x, y, x + q[2] * zoom, y + q[3] * zoom);
        canvas.drawBitmap(b, src, dst, flat);
    }

    @Override public boolean pictureOpaque(String kind, int id, int x, int y) {
        Bitmap b = picture(kind, id);
        return b != null && x >= 0 && y >= 0 && x < Math.min(32, b.getWidth()) && y < Math.min(32, b.getHeight()) && (b.getPixel(x, y) >>> 24) > 0;
    }

    @Override public int[] pictureBounds(String kind, int id) {
        String k = kind + "/" + look(kind, id);
        if (bounds.containsKey(k)) return bounds.get(k);
        Bitmap b = picture(kind, id);
        int[] r = null;
        if (b != null) {
            int fw = Math.min(32, b.getWidth()), fh = Math.min(32, b.getHeight());
            int minX = fw, minY = fh, maxX = -1, maxY = -1;
            for (int y = 0; y < fh; y++)
                for (int x = 0; x < fw; x++)
                    if ((b.getPixel(x, y) >>> 24) > 0) {
                        minX = Math.min(minX, x); minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                    }
            r = maxX < 0 ? new int[]{0, 0, fw, fh} : new int[]{minX, minY, maxX - minX + 1, maxY - minY + 1};
        }
        bounds.put(k, r);
        return r;
    }

    @Override public String data(String path) {
        try { return App.read(assets, "art/" + path); } catch (Exception e) { return null; }
    }

    @Override public boolean regionOpaque(String region, int x, int y) {
        int[] q = regions.get(region);
        Bitmap b = q == null ? null : bitmap("sheets/" + regionSheet.get(region));
        return b != null && x >= 0 && y >= 0 && x < q[2] && y < q[3] && (b.getPixel(q[0] + x, q[1] + y) >>> 24) > 0;
    }

    @Override public int regionArgb(String region, int x, int y) {
        int[] q = regions.get(region);
        Bitmap b = q == null ? null : bitmap("sheets/" + regionSheet.get(region));
        return b != null && x >= 0 && y >= 0 && x < q[2] && y < q[3] ? b.getPixel(q[0] + x, q[1] + y) : 0;
    }

    @Override public byte[] bytes(String path) {
        try (InputStream in = assets.open("art/" + path)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } catch (Exception e) { return null; }
    }

    private int shade(int argb) {
        if (bright >= 1f) return argb;
        int a = argb >>> 24;
        int r = (int) (((argb >> 16) & 255) * bright), g = (int) (((argb >> 8) & 255) * bright), b = (int) ((argb & 255) * bright);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    @Override public void rect(float x, float y, float w, float h, int argb) {
        fill.setColor(shade(argb));
        canvas.drawRect(x, y, x + w, y + h, fill);
    }

    @Override public void text(Face face, float size, String s, float x, float baseline, int argb) {
        if (s == null || s.isEmpty()) return;
        text.setTypeface(faces.get(face));
        text.setTextSize(size);
        text.setColor(shade(argb));
        canvas.drawText(s, x, baseline, text);
    }

    @Override public float width(Face face, float size, String s) {
        text.setTypeface(faces.get(face));
        text.setTextSize(size);
        return text.measureText(s);
    }

    // a group kept only where the paper drawn in mask mode is (see Painter.layer)
    private final Deque<Integer> layerStack = new ArrayDeque<>();

    @Override public void layer() {
        layerStack.push(canvas.saveLayer(null, null));
    }

    @Override public void mask(boolean on) {
        sprite.setXfermode(on ? new android.graphics.PorterDuffXfermode(PorterDuff.Mode.DST_IN) : null);
    }

    @Override public void endLayer() {
        if (!layerStack.isEmpty()) canvas.restoreToCount(layerStack.pop());
    }

    // F1: a group at one opacity
    @Override public void group(float alpha) {
        layerStack.push(canvas.saveLayerAlpha(null, Math.round(255 * Math.max(0f, Math.min(1f, alpha)))));
    }

    @Override public void endGroup() { endLayer(); }

    @Override public void save() {
        canvas.save();
        brightStack.push(bright);
    }

    @Override public void restore() {
        canvas.restore();
        bright = brightStack.isEmpty() ? 1f : brightStack.pop();
        applyBright();
    }

    @Override public void translate(float dx, float dy) { canvas.translate(dx, dy); }
    @Override public void flipX(float cx) { canvas.scale(-1f, 1f, cx, 0f); }
    @Override public void rotate(float degrees, float cx, float cy) { canvas.rotate(degrees, cx, cy); }
    @Override public void clip(float x, float y, float w, float h) { canvas.clipRect(x, y, x + w, y + h); }

    // T83: the union of rectangles, built once per array (the parchment's interior is cached by the core)
    private float[] clipKey;
    private android.graphics.Path clipShape;
    @Override public void clipRects(float[] r) {
        if (r == null || r.length < 4) return;
        if (r != clipKey) {
            android.graphics.Path path = new android.graphics.Path();
            for (int i = 0; i + 3 < r.length; i += 4) path.addRect(r[i], r[i + 1], r[i] + r[i + 2], r[i + 1] + r[i + 3], android.graphics.Path.Direction.CW);
            clipShape = path;
            clipKey = r;
        }
        canvas.clipPath(clipShape);
    }

    @Override public void brightness(float factor) {
        bright *= factor;
        applyBright();
    }

    private void applyBright() {
        if (bright >= 1f) { sprite.setColorFilter(null); return; }
        ColorMatrix m = new ColorMatrix();
        m.setScale(bright, bright, bright, 1f);
        sprite.setColorFilter(new ColorMatrixColorFilter(m));
    }
}
