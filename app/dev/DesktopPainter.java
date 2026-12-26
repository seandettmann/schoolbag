import io.github.seandettmann.schoolbag.core.Christmas;
import io.github.seandettmann.schoolbag.core.Face;
import io.github.seandettmann.schoolbag.core.Json;
import io.github.seandettmann.schoolbag.core.Painter;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws the HUD into an image off the device (Java2D), from the same art
 * bundle the app uses. For checking screens against the mock-ups.
 */
public final class DesktopPainter implements Painter {
    private final File art;
    private Graphics2D g;
    private boolean masking;
    private final Deque<Object[]> layers = new ArrayDeque<>();
    private final Map<String, BufferedImage> sheets = new HashMap<>();
    private final Map<String, int[]> regions = new HashMap<>();
    private final Map<String, String> regionSheet = new HashMap<>();
    private final Map<Face, Font> fonts = new HashMap<>();
    private final Map<String, int[]> bounds = new HashMap<>();
    private final Deque<Object[]> stack = new ArrayDeque<>();
    private float bright = 1f;

    public DesktopPainter(File art, Graphics2D g) throws Exception {
        this.art = art;
        this.g = g;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        Json.J r = Json.parse(new String(Files.readAllBytes(new File(art, "regions.json").toPath()), "UTF-8"));
        for (Map.Entry<String, Object> e : r.map().entrySet()) {
            Json.J v = new Json.J(e.getValue());
            regionSheet.put(e.getKey(), v.at(0).str());
            regions.put(e.getKey(), new int[]{v.at(1).integer(), v.at(2).integer(), v.at(3).integer(), v.at(4).integer()});
        }
        for (Face f : Face.values()) {
            Font font = f.file == null ? new Font("SansSerif", Font.PLAIN, 10)
                    : Font.createFont(Font.TRUETYPE_FONT, new File(art, f.file));
            fonts.put(f, font);
        }
    }

    /** The game's gamma curve over a finished frame, as the app does on the device (core/Gamma); none at 1.0. */
    public static void applyGamma(BufferedImage img, double gamma) {
        io.github.seandettmann.schoolbag.core.Gamma curve = new io.github.seandettmann.schoolbag.core.Gamma();
        curve.set(gamma);
        if (!curve.active()) return;
        int w = img.getWidth(), h = img.getHeight();
        int[] px = img.getRGB(0, 0, w, h, null, 0, w);
        curve.apply(px, px.length);
        img.setRGB(0, 0, w, h, px, 0, w);
    }

    private BufferedImage sheet(String name) {
        return sheets.computeIfAbsent(name, n -> {
            try { return ImageIO.read(new File(art, n.contains("/") ? n : "sheets/" + n)); }
            catch (Exception e) { return null; }
        });
    }

    private void blit(BufferedImage img, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {
        if (img == null) return;
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(masking ? AlphaComposite.DST_IN : AlphaComposite.SRC_OVER, Math.max(0, Math.min(1, alpha))));
        BufferedImage src = img;
        if (bright < 1f) src = darken(img.getSubimage(sx, sy, sw, sh));
        else src = img.getSubimage(sx, sy, sw, sh);
        if (addRgb != 0) src = lighten(src);
        if (tintRgb != 0) src = multiply(src);
        AffineTransform t = g.getTransform();
        g.translate(x, y);
        g.scale(zoom, zoom);
        g.drawImage(src, 0, 0, null);
        g.setTransform(t);
        g.setComposite(old);
    }

    private int addRgb, tintRgb;

    @Override public void spritePartTint(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha, int rgb) {
        tintRgb = rgb & 0xFFFFFF;
        try { spritePart(region, sx, sy, sw, sh, x, y, zoom, alpha); } finally { tintRgb = 0; }
    }

    private BufferedImage multiply(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++)
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y), a = c >>> 24;
                if (a == 0) continue;
                int r = ((c >> 16) & 255) * ((tintRgb >> 16) & 255) / 255, gg = ((c >> 8) & 255) * ((tintRgb >> 8) & 255) / 255,
                        b = (c & 255) * (tintRgb & 255) / 255;
                out.setRGB(x, y, (a << 24) | (r << 16) | (gg << 8) | b);
            }
        return out;
    }

    @Override public void spritePartAdd(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha, int rgb) {
        addRgb = rgb;
        try { spritePart(region, sx, sy, sw, sh, x, y, zoom, alpha); } finally { addRgb = 0; }
    }

    private BufferedImage lighten(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++)
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y), a = c >>> 24;
                if (a == 0) continue;
                int r = Math.min(255, ((c >> 16) & 255) + ((addRgb >> 16) & 255)), gg = Math.min(255, ((c >> 8) & 255) + ((addRgb >> 8) & 255)),
                        b = Math.min(255, (c & 255) + (addRgb & 255));
                out.setRGB(x, y, (a << 24) | (r << 16) | (gg << 8) | b);
            }
        return out;
    }

    private BufferedImage darken(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++)
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y);
                int a = c >>> 24, r = (int) (((c >> 16) & 255) * bright), gg = (int) (((c >> 8) & 255) * bright), b = (int) ((c & 255) * bright);
                out.setRGB(x, y, (a << 24) | (r << 16) | (gg << 8) | b);
            }
        return out;
    }

    @Override public void sprite(String region, float x, float y, float zoom, float alpha) {
        int[] q = regions.get(region);
        if (q == null) { System.err.println("missing region " + region); return; }
        blit(sheet(regionSheet.get(region)), q[0], q[1], q[2], q[3], x, y, zoom, alpha);
    }

    @Override public void spritePart(String region, int sx, int sy, int sw, int sh, float x, float y, float zoom, float alpha) {
        int[] q = regions.get(region);
        if (q == null || sw <= 0 || sh <= 0) return;
        blit(sheet(regionSheet.get(region)), q[0] + sx, q[1] + sy, sw, sh, x, y, zoom, alpha);
    }

    private final Map<String, BufferedImage> tinted = new HashMap<>();

    @Override public void spriteTinted(String region, float x, float y, float zoom, float alpha, int outline, int fill, int shade) {
        int[] q = regions.get(region);
        if (q == null) { System.err.println("missing region " + region); return; }
        BufferedImage img = sheet(regionSheet.get(region));
        if (img == null) return;
        String key = region + ":" + outline + ":" + fill + ":" + shade;
        BufferedImage t = tinted.get(key);
        if (t == null) {
            int[] px = img.getRGB(q[0], q[1], q[2], q[3], null, 0, q[2]);
            t = new BufferedImage(q[2], q[3], BufferedImage.TYPE_INT_ARGB);
            t.setRGB(0, 0, q[2], q[3], io.github.seandettmann.schoolbag.core.Tint.map(px, outline, fill, shade), 0, q[2]);
            tinted.put(key, t);
        }
        blit(t, 0, 0, q[2], q[3], x, y, zoom, alpha);
    }

    @Override public void tile(String region, float x, float y, float w, float h, float zoom) {
        int[] q = regions.get(region);
        if (q == null) return;
        Shape clip = g.getClip();
        g.clipRect((int) x, (int) y, (int) w, (int) h);
        for (float ty = y; ty < y + h; ty += q[3] * zoom)
            for (float tx = x; tx < x + w; tx += q[2] * zoom) sprite(region, tx, ty, zoom, 1f);
        g.setClip(clip);
    }

    @Override public int[] size(String region) {
        int[] q = regions.get(region);
        return q == null ? null : new int[]{q[2], q[3]};
    }

    @Override public int[] regionBounds(String region) {
        String k = "region:" + region;
        if (bounds.containsKey(k)) return bounds.get(k);
        int[] q = regions.get(region);
        BufferedImage img = q == null ? null : sheet(regionSheet.get(region));
        int[] r = null;
        if (img != null) {
            int minX = q[2], minY = q[3], maxX = -1, maxY = -1;
            for (int y = 0; y < q[3]; y++)
                for (int x = 0; x < q[2]; x++)
                    if ((img.getRGB(q[0] + x, q[1] + y) >>> 24) > 0) {
                        minX = Math.min(minX, x); minY = Math.min(minY, y); maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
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
        return other != id && sheet(kind + "/" + other + ".png") != null ? other : id;
    }

    private BufferedImage picture(String kind, int id) { return sheet(kind + "/" + look(kind, id) + ".png"); }

    @Override public boolean picture(String kind, int id, float x, float y, float zoom, float alpha, boolean trim) {
        BufferedImage img = picture(kind, id);
        if (img == null) return false;
        int[] b = trim ? pictureBounds(kind, id) : new int[]{0, 0, Math.min(32, img.getWidth()), Math.min(32, img.getHeight())};
        blit(img, b[0], b[1], b[2], b[3], x, y, zoom, alpha);
        return true;
    }

    private final Map<String, BufferedImage> flats = new HashMap<>();

    @Override public void silhouette(String kind, int id, float x, float y, float zoom, int argb, boolean trim) {
        BufferedImage img = picture(kind, id);
        if (img == null) return;
        BufferedImage f = flats.computeIfAbsent(kind + "/" + look(kind, id) + "/" + argb, k -> {
            BufferedImage o = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int yy = 0; yy < img.getHeight(); yy++)
                for (int xx = 0; xx < img.getWidth(); xx++) {
                    int a = img.getRGB(xx, yy) >>> 24;
                    if (a > 0) o.setRGB(xx, yy, (Math.min(a, argb >>> 24) << 24) | (argb & 0xFFFFFF));
                }
            return o;
        });
        int[] b = trim ? pictureBounds(kind, id) : new int[]{0, 0, Math.min(32, img.getWidth()), Math.min(32, img.getHeight())};
        if (b != null) blit(f, b[0], b[1], b[2], b[3], x, y, zoom, 1f);
    }

    @Override public boolean pictureOpaque(String kind, int id, int x, int y) {
        BufferedImage img = picture(kind, id);
        return img != null && x >= 0 && y >= 0 && x < Math.min(32, img.getWidth()) && y < Math.min(32, img.getHeight()) && (img.getRGB(x, y) >>> 24) > 0;
    }

    @Override public int[] pictureBounds(String kind, int id) {
        String k = kind + "/" + look(kind, id);
        if (bounds.containsKey(k)) return bounds.get(k);
        BufferedImage img = picture(kind, id);
        int[] b = null;
        if (img != null) {
            int minX = img.getWidth(), minY = img.getHeight(), maxX = -1, maxY = -1;
            // the item's own 32 x 32 frame (some sheets hold more than one)
            int fw = Math.min(32, img.getWidth()), fh = Math.min(32, img.getHeight());
            for (int y = 0; y < fh; y++)
                for (int x = 0; x < fw; x++)
                    if ((img.getRGB(x, y) >>> 24) > 0) {
                        minX = Math.min(minX, x); minY = Math.min(minY, y); maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                    }
            b = maxX < 0 ? new int[]{0, 0, fw, fh} : new int[]{minX, minY, maxX - minX + 1, maxY - minY + 1};
        }
        bounds.put(k, b);
        return b;
    }

    @Override public String data(String path) {
        try { return new String(Files.readAllBytes(new File(art, path).toPath()), "UTF-8"); } catch (Exception e) { return null; }
    }

    @Override public boolean regionOpaque(String region, int x, int y) {
        int[] q = regions.get(region);
        BufferedImage img = q == null ? null : sheet(regionSheet.get(region));
        return img != null && x >= 0 && y >= 0 && x < q[2] && y < q[3] && (img.getRGB(q[0] + x, q[1] + y) >>> 24) > 0;
    }

    @Override public int regionArgb(String region, int x, int y) {
        int[] q = regions.get(region);
        BufferedImage img = q == null ? null : sheet(regionSheet.get(region));
        return img != null && x >= 0 && y >= 0 && x < q[2] && y < q[3] ? img.getRGB(q[0] + x, q[1] + y) : 0;
    }

    @Override public byte[] bytes(String path) {
        try { return Files.readAllBytes(new File(art, path).toPath()); } catch (Exception e) { return null; }
    }

    @Override public void rect(float x, float y, float w, float h, int argb) {
        g.setColor(color(argb));
        g.fill(new java.awt.geom.Rectangle2D.Float(x, y, w, h));
    }

    private Color color(int argb) {
        int a = argb >>> 24, r = (int) (((argb >> 16) & 255) * bright), gg = (int) (((argb >> 8) & 255) * bright), b = (int) ((argb & 255) * bright);
        return new Color(r, gg, b, a);
    }

    private Font font(Face f, float size) { return fonts.get(f).deriveFont(size); }

    @Override public void text(Face face, float size, String s, float x, float baseline, int argb) {
        if (s == null || s.isEmpty()) return;
        g.setFont(font(face, size));
        g.setColor(color(argb));
        g.drawString(s, x, baseline);
    }

    @Override public float width(Face face, float size, String s) {
        return (float) font(face, size).getStringBounds(s, g.getFontRenderContext()).getWidth();
    }

    @Override public void save() { stack.push(new Object[]{g.getTransform(), g.getClip(), bright}); }

    @Override public void restore() {
        Object[] o = stack.pop();
        g.setTransform((AffineTransform) o[0]);
        g.setClip((Shape) o[1]);
        bright = (Float) o[2];
    }

    @Override public void translate(float dx, float dy) { g.translate(dx, dy); }
    @Override public void flipX(float cx) { g.translate(2 * cx, 0); g.scale(-1, 1); }
    @Override public void rotate(float degrees, float cx, float cy) { g.rotate(Math.toRadians(degrees), cx, cy); }
    @Override public void clip(float x, float y, float w, float h) { g.clip(new java.awt.geom.Rectangle2D.Float(x, y, w, h)); }
    /** Dev only (MapClipCheck): true makes clipRects do nothing, to see what the shape clip removes. */
    public boolean ignoreClipRects;
    @Override public void clipRects(float[] r) {
        if (ignoreClipRects || r == null || r.length < 4) return;
        java.awt.geom.Path2D.Float path = new java.awt.geom.Path2D.Float();
        for (int i = 0; i + 3 < r.length; i += 4) path.append(new java.awt.geom.Rectangle2D.Float(r[i], r[i + 1], r[i + 2], r[i + 3]), false);
        g.clip(path);
    }
    @Override public void brightness(float factor) { bright *= factor; }

    // W2: a page's strokes, one image per layer, rebuilt when the layer's version changes
    private final Map<io.github.seandettmann.schoolbag.core.Ink.Layer, Object[]> inks = new java.util.IdentityHashMap<>();

    @Override public void ink(io.github.seandettmann.schoolbag.core.Ink.Layer layer, int lineArgb, int edgeArgb, int shadeArgb, int grainArgb) {
        int[] b = layer.bounds();
        if (b == null) return;
        Object[] c = inks.get(layer);
        if (c == null || (Integer) c[0] != layer.version) {
            int w = b[2] - b[0] + 1, h = b[3] - b[1] + 1;
            byte[] codes = new byte[w * h];
            layer.copy(b[0], b[1], w, h, codes);
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            int[] colours = {0, lineArgb, edgeArgb, shadeArgb, grainArgb};   // by the layer's code
            for (int i = 0; i < codes.length; i++) if (codes[i] != 0) img.setRGB(i % w, i / w, colours[codes[i]]);
            c = new Object[]{layer.version, img};
            inks.put(layer, c);
        }
        g.drawImage((BufferedImage) c[1], b[0], b[1], null);
    }

    // a group kept only where the paper drawn in mask mode is (see Painter.layer)
    @Override public void layer() {
        // the page's size on screen (Render draws into 1240 x 1080; the checks use the same)
        BufferedImage img = new BufferedImage(1240, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D lg = img.createGraphics();
        lg.setRenderingHints(g.getRenderingHints());
        lg.setTransform(g.getTransform());
        lg.setClip(g.getClip());
        layers.push(new Object[]{g, img});
        g = lg;
    }

    @Override public void mask(boolean on) {
        masking = on;
    }

    @Override public void endLayer() { endLayer(1f); }

    private void endLayer(float alpha) {
        Object[] top = layers.pop();
        g.dispose();
        g = (Graphics2D) top[0];
        AffineTransform t = g.getTransform();
        java.awt.Composite c = g.getComposite();
        g.setTransform(new AffineTransform());
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.drawImage((BufferedImage) top[1], 0, 0, null);
        g.setComposite(c);
        g.setTransform(t);
    }

    // F1: a group at one opacity
    private final Deque<Float> groupAlpha = new ArrayDeque<>();
    @Override public void group(float alpha) { groupAlpha.push(Math.max(0f, Math.min(1f, alpha))); layer(); }
    @Override public void endGroup() { endLayer(groupAlpha.pop()); }
}
