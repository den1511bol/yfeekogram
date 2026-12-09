/*
 * Движок скинов пузырьков сообщений Yfeekogram: заливка (цвет/градиент), картинка (cover / stretch / nine),
 * рамка, свечение, свои радиусы. Скин — папка со skin.json и картинками. Формат: bubbles/SPEC.md в репозитории.
 * Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class YfeeBubbleSkin {

    public static final String CUSTOM = "custom";
    private static volatile Skin current;
    private static volatile boolean loaded;
    private static volatile boolean followsTheme;
    private static volatile org.telegram.ui.ActionBar.Theme.ThemeInfo loadedTheme;

    // ------------------------------------------------------------------ модель
    static class Layer {
        // заливка
        int[] fill;            // null — нет
        float fillAngle;
        // картинка
        Bitmap image;
        String imageMode = "cover"; // cover | stretch | nine
        float insL, insT, insR, insB; // dp, для nine
        float imageAlpha = 1f;
        Integer tint;
        // рамка
        float borderWidth;     // dp
        int[] borderColors;
        float borderAngle;
        // свечение
        float glowWidth;       // dp
        int glowColor;
        // радиусы (dp), -1 — как в настройках
        float radius = -1, nearRadius = -1;
        // поверх при выделении
        int selectedOverlay = 0x33FFFFFF;
        // кэш
        Shader fillShader, borderShader;
        int shaderW, shaderH;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Rect srcRect = new Rect();
        final RectF dstRect = new RectF();
        final Rect dstRectI = new Rect();
    }

    static class Skin {
        String id, name = "", author = "";
        Layer out, in;
    }

    // ------------------------------------------------------------------ хранилище
    private static SharedPreferences p() {
        Context c = ApplicationLoader.applicationContext;
        return c == null ? null : c.getSharedPreferences("yfee_bubbles", Context.MODE_PRIVATE);
    }

    public static File root() {
        File d = new File(ApplicationLoader.applicationContext.getFilesDir(), "yfee_bubbles");
        d.mkdirs();
        return d;
    }

    public static String selectedId() {
        SharedPreferences s = p();
        if (s == null) return "";
        // Explicit choices (including the empty/off value) always win.
        if (s.contains("skin")) return s.getString("skin", "");
        org.telegram.ui.ActionBar.Theme.ThemeInfo theme = org.telegram.ui.ActionBar.Theme.getActiveTheme();
        return theme != null && "Yfeekogram".equals(theme.name) && theme.isDark() ? "kosmos" : "";
    }

    /** "" — скин выключен. */
    public static void select(String id) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putString("skin", id == null ? "" : id).apply();
        }
        reload();
    }

    public static boolean active() {
        if (!YfeeLook.cosmicEnabled()) return false;
        if (!loaded || (followsTheme && loadedTheme != org.telegram.ui.ActionBar.Theme.getActiveTheme())) {
            reload();
        }
        return current != null;
    }

    public static synchronized void reload() {
        loaded = true;
        SharedPreferences prefs = p();
        followsTheme = prefs != null && !prefs.contains("skin");
        loadedTheme = org.telegram.ui.ActionBar.Theme.getActiveTheme();
        String id = selectedId();
        Skin sk = null;
        if (!id.isEmpty()) {
            try {
                sk = parse(id, readJson(id));
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }
        current = sk;
        AndroidUtilities.runOnUIThread(() -> NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, false));
    }

    /** Список доступных скинов: {id, название}. */
    public static ArrayList<String[]> list() {
        ArrayList<String[]> out = new ArrayList<>();
        try {
            String[] a = ApplicationLoader.applicationContext.getAssets().list("yfee_bubbles");
            if (a != null) {
                for (String id : a) {
                    out.add(new String[]{id, nameOf(id)});
                }
            }
        } catch (Throwable ignore) {
        }
        File[] f = root().listFiles();
        if (f != null) {
            for (File d : f) {
                if (d.isDirectory() && new File(d, "skin.json").exists()) {
                    boolean dup = false;
                    for (String[] e : out) {
                        dup |= e[0].equals(d.getName());
                    }
                    if (!dup) {
                        out.add(new String[]{d.getName(), nameOf(d.getName())});
                    }
                }
            }
        }
        return out;
    }

    private static String nameOf(String id) {
        try {
            String n = readJson(id).optString("name", "");
            return n.isEmpty() ? id : n;
        } catch (Throwable t) {
            return id;
        }
    }

    private static boolean isAsset(String id) {
        try {
            String[] a = ApplicationLoader.applicationContext.getAssets().list("yfee_bubbles/" + id);
            return a != null && a.length > 0 && !new File(root(), id + "/skin.json").exists();
        } catch (Throwable t) {
            return false;
        }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bo.write(buf, 0, n);
        }
        in.close();
        return bo.toByteArray();
    }

    private static JSONObject readJson(String id) throws Exception {
        InputStream in;
        if (isAsset(id)) {
            in = ApplicationLoader.applicationContext.getAssets().open("yfee_bubbles/" + id + "/skin.json");
        } else {
            in = new java.io.FileInputStream(new File(root(), id + "/skin.json"));
        }
        return new JSONObject(new String(readAll(in), "UTF-8"));
    }

    private static Bitmap readBitmap(String id, String file) {
        try {
            if (file == null || file.isEmpty() || file.contains("..")) {
                return null;
            }
            byte[] data = readAll(isAsset(id)
                    ? ApplicationLoader.applicationContext.getAssets().open("yfee_bubbles/" + id + "/" + file)
                    : new java.io.FileInputStream(new File(root(), id + "/" + file)));
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            int sample = 1;
            while (o.outWidth / sample > 1600 || o.outHeight / sample > 1600) {
                sample *= 2;
            }
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o);
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    // ------------------------------------------------------------------ разбор
    private static int color(String s, int def) {
        try {
            if (s == null || s.isEmpty()) {
                return def;
            }
            if (s.startsWith("#") && s.length() == 9) { // #RRGGBBAA -> ARGB
                long v = Long.parseLong(s.substring(1), 16);
                return (int) (((v & 0xFF) << 24) | (v >> 8));
            }
            return Color.parseColor(s);
        } catch (Throwable t) {
            return def;
        }
    }

    private static int[] colors(JSONArray a) {
        if (a == null || a.length() == 0) {
            return null;
        }
        int[] c = new int[Math.max(2, a.length())];
        for (int i = 0; i < a.length(); i++) {
            c[i] = color(a.optString(i), 0);
        }
        if (a.length() == 1) {
            c[1] = c[0];
        }
        return c;
    }

    private static Layer layer(String id, JSONObject o) {
        if (o == null) {
            return null;
        }
        Layer l = new Layer();
        JSONObject f = o.optJSONObject("fill");
        if (f != null) {
            l.fill = colors(f.optJSONArray("colors"));
            l.fillAngle = (float) f.optDouble("angle", 90);
        }
        JSONObject im = o.optJSONObject("image");
        if (im != null) {
            l.image = readBitmap(id, im.optString("file", ""));
            l.imageMode = im.optString("mode", "cover");
            JSONObject ins = im.optJSONObject("insets");
            if (ins != null) {
                l.insL = (float) ins.optDouble("l", 0);
                l.insT = (float) ins.optDouble("t", 0);
                l.insR = (float) ins.optDouble("r", 0);
                l.insB = (float) ins.optDouble("b", 0);
            }
            l.imageAlpha = (float) im.optDouble("alpha", 1);
            if (im.has("tint") && !im.isNull("tint")) {
                l.tint = color(im.optString("tint"), 0);
            }
        }
        JSONObject b = o.optJSONObject("border");
        if (b != null) {
            l.borderWidth = (float) b.optDouble("width", 0);
            l.borderColors = colors(b.optJSONArray("colors"));
            l.borderAngle = (float) b.optDouble("angle", 45);
        }
        JSONObject g = o.optJSONObject("glow");
        if (g != null) {
            l.glowWidth = (float) g.optDouble("width", 0);
            l.glowColor = color(g.optString("color"), 0);
        }
        JSONObject r = o.optJSONObject("radius");
        if (r != null) {
            l.radius = (float) r.optDouble("big", -1);
            l.nearRadius = (float) r.optDouble("near", -1);
        }
        l.selectedOverlay = color(o.optString("selectedOverlay"), 0x33FFFFFF);
        return l;
    }

    private static Skin parse(String id, JSONObject j) {
        Skin s = new Skin();
        s.id = id;
        s.name = j.optString("name", id);
        s.author = j.optString("author", "");
        s.out = layer(id, j.optJSONObject("out"));
        s.in = layer(id, j.optJSONObject("in"));
        return s;
    }

    // ------------------------------------------------------------------ радиусы
    /** Радиус скругления (px) или -1, если скин его не задаёт. near — для «ближнего» угла. */
    public static int radius(boolean out, boolean near) {
        Skin s = current;
        Layer l = s == null ? null : (out ? s.out : s.in);
        if (l == null) {
            return -1;
        }
        float v = near ? l.nearRadius : l.radius;
        return v < 0 ? -1 : AndroidUtilities.dp(v);
    }

    // ------------------------------------------------------------------ рисование
    private static float[] gradPoints(float angleDeg, int w, int h) {
        double a = Math.toRadians(angleDeg);
        float cx = w / 2f, cy = h / 2f;
        float dx = (float) Math.cos(a) * w / 2f, dy = (float) Math.sin(a) * h / 2f;
        return new float[]{cx - dx, cy - dy, cx + dx, cy + dy};
    }

    private static void ensureShaders(Layer l, int w, int h) {
        if (l.shaderW == w && l.shaderH == h) {
            return;
        }
        l.shaderW = w;
        l.shaderH = h;
        l.fillShader = null;
        l.borderShader = null;
        if (l.fill != null && l.fill.length > 1) {
            float[] p = gradPoints(l.fillAngle, w, h);
            l.fillShader = new LinearGradient(p[0], p[1], p[2], p[3], l.fill, null, Shader.TileMode.CLAMP);
        }
        if (l.borderColors != null && l.borderColors.length > 1) {
            float[] p = gradPoints(l.borderAngle, w, h);
            l.borderShader = new LinearGradient(p[0], p[1], p[2], p[3], l.borderColors, null, Shader.TileMode.CLAMP);
        }
    }

    /**
     * Рисует пузырь скином. path — готовый контур пузыря (в координатах canvas), bounds — его рамка.
     * Возвращает false, если для этой стороны скина нет (тогда рисуется обычный пузырь).
     */
    public static boolean draw(Canvas canvas, Path path, Rect bounds, boolean out, boolean selected, int alpha255) {
        Skin s = current;
        Layer l = s == null ? null : (out ? s.out : s.in);
        if (l == null || bounds.width() <= 0 || bounds.height() <= 0) {
            return false;
        }
        int w = bounds.width(), h = bounds.height();
        ensureShaders(l, w, h);
        int a = Math.max(0, Math.min(255, alpha255));
        float glow = YfeeLook.effect("cosmic_glow", 70), border = YfeeLook.effect("cosmic_border", 75);

        // свечение под пузырём
        if (glow > 0 && l.glowWidth > 0 && (l.glowColor >>> 24) > 0) {
            l.stroke.setStyle(Paint.Style.STROKE);
            l.stroke.setShader(null);
            for (int i = 3; i >= 1; i--) {
                int ga = (int) ((l.glowColor >>> 24) * a / 255f * glow / (i * 1.6f));
                l.stroke.setColor((l.glowColor & 0xFFFFFF) | (Math.max(0, Math.min(255, ga)) << 24));
                l.stroke.setStrokeWidth(AndroidUtilities.dp(l.glowWidth) * i / 3f * 2f);
                canvas.drawPath(path, l.stroke);
            }
        }

        canvas.save();
        canvas.clipPath(path);
        canvas.translate(bounds.left, bounds.top);

        // заливка
        if (l.fill != null) {
            l.paint.setStyle(Paint.Style.FILL);
            l.paint.setColorFilter(null);
            l.paint.setAlpha(255);
            if (l.fillShader != null) {
                l.paint.setShader(l.fillShader);
                l.paint.setAlpha(a);
            } else {
                l.paint.setShader(null);
                int c = l.fill[0];
                l.paint.setColor((c & 0xFFFFFF) | (((c >>> 24) * a / 255) << 24));
            }
            canvas.drawRect(0, 0, w, h, l.paint);
            l.paint.setShader(null);
        }

        // картинка
        if (l.image != null && !l.image.isRecycled()) {
            l.paint.setShader(null);
            l.paint.setFilterBitmap(true);
            l.paint.setAlpha((int) (a * l.imageAlpha * YfeeLook.effect("cosmic_texture", 85) * YfeeLook.effect(out ? "cosmic_out_texture" : "cosmic_in_texture", 100)));
            l.paint.setColorFilter(l.tint == null ? null : new PorterDuffColorFilter(l.tint, PorterDuff.Mode.SRC_ATOP));
            int bw = l.image.getWidth(), bh = l.image.getHeight();
            if ("nine".equals(l.imageMode)) {
                float il = AndroidUtilities.dp(l.insL), it = AndroidUtilities.dp(l.insT), ir = AndroidUtilities.dp(l.insR), ib = AndroidUtilities.dp(l.insB);
                // инсеты в dp пересчитываем в px картинки пропорционально ее размеру: считаем, что картинка нарисована для density 1x при 1 dp = 1 px
                int sl = (int) l.insL, st = (int) l.insT, sr = (int) l.insR, sb = (int) l.insB;
                int[] sx = {0, sl, bw - sr, bw};
                int[] sy = {0, st, bh - sb, bh};
                float[] dx = {0, il, w - ir, w};
                float[] dy = {0, it, h - ib, h};
                for (int yy = 0; yy < 3; yy++) {
                    for (int xx = 0; xx < 3; xx++) {
                        if (sx[xx + 1] <= sx[xx] || sy[yy + 1] <= sy[yy] || dx[xx + 1] <= dx[xx] || dy[yy + 1] <= dy[yy]) {
                            continue;
                        }
                        l.srcRect.set(sx[xx], sy[yy], sx[xx + 1], sy[yy + 1]);
                        l.dstRect.set(dx[xx], dy[yy], dx[xx + 1], dy[yy + 1]);
                        canvas.drawBitmap(l.image, l.srcRect, l.dstRect, l.paint);
                    }
                }
            } else if ("stretch".equals(l.imageMode)) {
                l.srcRect.set(0, 0, bw, bh);
                l.dstRect.set(0, 0, w, h);
                canvas.drawBitmap(l.image, l.srcRect, l.dstRect, l.paint);
            } else { // cover: масштаб по большей стороне, обрезка по центру
                float sc = Math.max(w / (float) bw, h / (float) bh);
                float cw = w / sc, ch = h / sc;
                int left = (int) ((bw - cw) / 2f), top = (int) ((bh - ch) / 2f);
                l.srcRect.set(left, top, (int) (left + cw), (int) (top + ch));
                l.dstRect.set(0, 0, w, h);
                canvas.drawBitmap(l.image, l.srcRect, l.dstRect, l.paint);
            }
            l.paint.setColorFilter(null);
        }

        // A darker incoming surface keeps text readable. @yfeeeee
        if (!out && l.fill != null) {
            l.paint.setShader(null);
            l.paint.setColor((Math.round(a * .60f * YfeeLook.effect("cosmic_in_dark", 35)) << 24) | 0x08070b);
            canvas.drawRect(0, 0, w, h, l.paint);
        }
        // выделение
        if (selected && (l.selectedOverlay >>> 24) > 0) {
            l.paint.setShader(null);
            l.paint.setColor(l.selectedOverlay);
            canvas.drawRect(0, 0, w, h, l.paint);
        }
        canvas.restore();

        // рамка
        if (border > 0 && l.borderWidth > 0 && l.borderColors != null) {
            canvas.save();
            canvas.translate(bounds.left, bounds.top);
            l.stroke.setStyle(Paint.Style.STROKE);
            l.stroke.setStrokeWidth(AndroidUtilities.dp(l.borderWidth));
            if (l.borderShader != null) {
                l.stroke.setShader(l.borderShader);
                l.stroke.setAlpha(Math.round(a * border));
            } else {
                l.stroke.setShader(null);
                int c = l.borderColors[0];
                l.stroke.setColor((c & 0xFFFFFF) | (Math.round((c >>> 24) * a / 255f * border) << 24));
            }
            android.graphics.Matrix m = new android.graphics.Matrix();
            Path moved = new Path();
            m.setTranslate(-bounds.left, -bounds.top);
            path.transform(m, moved);
            canvas.drawPath(moved, l.stroke);
            l.stroke.setShader(null);
            canvas.restore();
        }
        return true;
    }

    // ------------------------------------------------------------------ свои картинки и установка
    /** Кладёт выбранную картинку в пузырь стороны side ("out"/"in") скина "custom". */
    public static String setCustomImage(String side, InputStream in) {
        try {
            File dir = new File(root(), CUSTOM);
            dir.mkdirs();
            byte[] data = readAll(in);
            if (data.length > 8 * 1024 * 1024) {
                return "Картинка больше 8 МБ";
            }
            if (BitmapFactory.decodeByteArray(data, 0, data.length) == null) {
                return "Это не картинка";
            }
            try (FileOutputStream os = new FileOutputStream(new File(dir, side + ".img"))) {
                os.write(data);
            }
            writeCustomJson();
            select(CUSTOM);
            return "";
        } catch (Throwable t) {
            return String.valueOf(t);
        }
    }

    public static void clearCustom() {
        File dir = new File(root(), CUSTOM);
        File[] f = dir.listFiles();
        if (f != null) {
            for (File x : f) {
                x.delete();
            }
        }
        dir.delete();
        if (CUSTOM.equals(selectedId())) {
            select("");
        }
    }

    public static float customAlpha() {
        SharedPreferences s = p();
        return s == null ? 1f : s.getFloat("custom_alpha", 0.9f);
    }

    public static void setCustomAlpha(float a) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putFloat("custom_alpha", a).apply();
        }
        try {
            writeCustomJson();
        } catch (Throwable ignore) {
        }
        if (CUSTOM.equals(selectedId())) {
            reload();
        }
    }

    private static void writeCustomJson() throws Exception {
        File dir = new File(root(), CUSTOM);
        JSONObject j = new JSONObject();
        j.put("name", "Свои картинки");
        j.put("author", "@yfeeeee");
        for (String side : new String[]{"out", "in"}) {
            if (new File(dir, side + ".img").exists()) {
                JSONObject l = new JSONObject();
                JSONObject im = new JSONObject();
                im.put("file", side + ".img");
                im.put("mode", "cover");
                im.put("alpha", customAlpha());
                l.put("image", im);
                JSONObject f = new JSONObject();
                f.put("colors", new JSONArray().put(side.equals("out") ? "#3d1250" : "#1c1c24"));
                l.put("fill", f);
                j.put(side, l);
            }
        }
        try (FileOutputStream os = new FileOutputStream(new File(dir, "skin.json"))) {
            os.write(j.toString().getBytes("UTF-8"));
        }
    }

    /** Установка пакета .yskin (zip со skin.json и картинками). Возвращает "" или текст ошибки. */
    public static String installPack(InputStream in, String fileName) {
        try {
            String base = fileName == null ? "skin" : fileName.replaceAll("(?i)\\.yskin$|\\.zip$", "").replaceAll("[^A-Za-z0-9_-]", "_");
            if (base.isEmpty() || base.equals(CUSTOM)) {
                base = "skin_" + System.currentTimeMillis() % 100000;
            }
            File dir = new File(root(), base);
            dir.mkdirs();
            long total = 0;
            boolean hasJson = false;
            try (ZipInputStream z = new ZipInputStream(in)) {
                ZipEntry e;
                while ((e = z.getNextEntry()) != null) {
                    String n = e.getName();
                    if (e.isDirectory() || n.contains("..") || n.contains("/") || n.contains("\\")) {
                        continue;
                    }
                    File out = new File(dir, n);
                    try (FileOutputStream os = new FileOutputStream(out)) {
                        byte[] buf = new byte[8192];
                        int r;
                        while ((r = z.read(buf)) > 0) {
                            total += r;
                            if (total > 24 * 1024 * 1024) {
                                throw new RuntimeException("Пакет больше 24 МБ");
                            }
                            os.write(buf, 0, r);
                        }
                    }
                    hasJson |= n.equals("skin.json");
                }
            }
            if (!hasJson) {
                File[] f = dir.listFiles();
                if (f != null) {
                    for (File x : f) {
                        x.delete();
                    }
                }
                dir.delete();
                return "В пакете нет skin.json";
            }
            select(base);
            return "";
        } catch (Throwable t) {
            return String.valueOf(t.getMessage() != null ? t.getMessage() : t);
        }
    }

    public static void deletePack(String id) {
        File dir = new File(root(), id);
        File[] f = dir.listFiles();
        if (f != null) {
            for (File x : f) {
                x.delete();
            }
        }
        dir.delete();
        if (id.equals(selectedId())) {
            select("");
        }
    }
}
