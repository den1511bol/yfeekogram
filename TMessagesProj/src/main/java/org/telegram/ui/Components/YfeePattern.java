/*
 * Узоры фона интерфейса: рисуются позади содержимого экранов. Разработчик: @yfeeeee
 */
package org.telegram.ui.Components;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.YfeeLook;

public class YfeePattern extends Drawable {
    public static final String[] NAMES = {"Без узора", "Ромбы", "Точки", "Сетка", "Соты", "Кресты", "Волны", "Зигзаг", "Звёзды", "Чешуя", "Молнии", "Значок приложения", "Своя картинка", "Полутон (точки в углах)", "Космос · туманность"};
    public static final String[] SCALES = {"Мелкий", "Средний", "Крупный"};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int drawableAlpha = 255;
    private int builtVersion = -1;
    private boolean on;
    private BitmapShader shader;
    private int tile;
    private final android.graphics.Matrix matrix = new android.graphics.Matrix();

    private int baseColor;
    private boolean listBackground, otherBackground, chatLayer;
    private int otherBackgroundColorKey;
    private boolean shaderDrifting;
    // @yfeeeee: render screen wallpapers into an isolated software bitmap, then composite once.
    private Bitmap screenBitmap;
    private final Paint screenPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private int screenVersion = -1, screenColor, screenType = -1;
    private boolean screenEnabled, screenWasMoving;
    private long lastRenderMs;
    private final android.graphics.Rect screenBounds = new android.graphics.Rect();
    private static Bitmap cosmicTexture;
    private static boolean textureAttempted;
    private int artTintColor;
    private android.graphics.ColorMatrixColorFilter artTint;
    private final android.graphics.RectF artBounds = new android.graphics.RectF();
    private static final YfeePattern WALL = new YfeePattern();
    static { WALL.chatLayer = true; }

    /** Узор на простых экранах: только в фоне, позади содержимого. @yfeeeee */
    public static void decorate(android.view.View view, boolean chat) {
        try {
            if (!chat && YfeeLook.otherPatterns() && view instanceof android.widget.FrameLayout && (view.getBackground() == null || view.getBackground() instanceof android.graphics.drawable.ColorDrawable && (((android.graphics.drawable.ColorDrawable)view.getBackground()).getColor() == org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundGray) || ((android.graphics.drawable.ColorDrawable)view.getBackground()).getColor() == org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhite)))) {
                YfeePattern background = new YfeePattern();
                background.otherBackground = true;
                // @yfeeeee: keep the original theme surface when adding or disabling a pattern.
                background.otherBackgroundColorKey = view.getBackground() instanceof android.graphics.drawable.ColorDrawable
                        && ((android.graphics.drawable.ColorDrawable) view.getBackground()).getColor() == org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhite)
                        ? org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhite : org.telegram.ui.ActionBar.Theme.key_windowBackgroundGray;
                view.setBackground(background);
            }
        } catch (Throwable ignore) {
        }
    }

    /** Узор позади сообщений: рисуется на обоях переписки. */
    public static void drawWallpaper(Canvas canvas, int w, int h) {
        try {
            if (YfeeLook.patternType() != 0 && YfeeLook.getBool("pat_chat", true)) {
                WALL.setBounds(0, 0, w, h);
                WALL.draw(canvas);
            }
        } catch (Throwable ignore) {
        }
    }

    /** Фон списка чатов: однотонный цвет и узор под строками. */
    public static Drawable asBackground(int base) {
        YfeePattern d = new YfeePattern();
        d.baseColor = base;
        d.listBackground = true;
        return d;
    }

    private void rebuild() {
        builtVersion = YfeeLook.patternVersion();
        shaderDrifting = false;
        int type = YfeeLook.patternType();
        on = type != 0;
        if (!on) {
            return;
        }
        if (type == 13 || type == 14) {
            shader = null;
            halfBmp = null;
            return;
        }
        float scale = new float[]{0.8f, 1.2f, 1.8f}[YfeeLook.patternScale()];
        int size = Math.max(16, AndroidUtilities.dp(36 * scale));
        int color = YfeeLook.patternColor();
        float a = YfeeLook.patternAlpha() / 100f;
        if (type == 11 || type == 12) {
            size = Math.max(40, AndroidUtilities.dp(120 * scale));
        }
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(0.8f)));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        float s = size, h = s / 2f;
        Path path = new Path();
        if (type == 12) {
            try {
                Bitmap img = android.graphics.BitmapFactory.decodeFile(new java.io.File(org.telegram.messenger.ApplicationLoader.applicationContext.getFilesDir(), "yfee_pattern_custom.png").getAbsolutePath());
                if (img != null) {
                    int m = size / 10;
                    c.drawBitmap(img, null, new android.graphics.Rect(m, m, size - m, size - m), new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
                }
            } catch (Throwable ignore) {
            }
            tile = size;
            shader = new BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            paint.setShader(shader);
            paint.setAlpha((int) (a * 255));
            return;
        }
        if (type == 11) {
            try {
                android.content.Context ctx = org.telegram.messenger.ApplicationLoader.applicationContext;
                Bitmap body = android.graphics.BitmapFactory.decodeResource(ctx.getResources(), org.telegram.messenger.R.drawable.yfee_pat_a);
                Bitmap streak = android.graphics.BitmapFactory.decodeResource(ctx.getResources(), org.telegram.messenger.R.drawable.yfee_pat_r);
                int ls = (int) (size * 0.34f);
                Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                bp.setColorFilter(new android.graphics.PorterDuffColorFilter(YfeeLook.patternBodyColor(), android.graphics.PorterDuff.Mode.SRC_IN));
                rp.setColorFilter(new android.graphics.PorterDuffColorFilter(YfeeLook.patternStreakColor(), android.graphics.PorterDuff.Mode.SRC_IN));
                float[][] pos = {{0.25f, 0.25f, -12f}, {0.75f, 0.75f, 12f}};
                for (float[] q : pos) {
                    c.save();
                    c.translate(size * q[0], size * q[1]);
                    c.rotate(q[2]);
                    android.graphics.Rect dst = new android.graphics.Rect(-ls / 2, -ls / 2, ls / 2, ls / 2);
                    c.drawBitmap(body, null, dst, bp);
                    c.drawBitmap(streak, null, dst, rp);
                    c.restore();
                }
            } catch (Throwable ignore) {
            }
            tile = size;
            shader = new BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            paint.setShader(shader);
            paint.setAlpha((int) (a * 255));
            return;
        }
        switch (type) {
            case 1:
                path.moveTo(h, 0); path.lineTo(s, h); path.lineTo(h, s); path.lineTo(0, h); path.close();
                c.drawPath(path, p);
                break;
            case 2:
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(h, h, s * 0.045f, p);
                break;
            case 3:
                c.drawLine(0, 0, s, 0, p);
                c.drawLine(0, 0, 0, s, p);
                break;
            case 4: {
                float r = s * 0.28f;
                for (int i = 0; i < 6; i++) {
                    double an = Math.PI / 3 * i + Math.PI / 6;
                    float x = h + (float) Math.cos(an) * r, y = h + (float) Math.sin(an) * r;
                    if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                path.close();
                c.drawPath(path, p);
                break;
            }
            case 5: {
                float r = s * 0.12f;
                c.drawLine(h - r, h, h + r, h, p);
                c.drawLine(h, h - r, h, h + r, p);
                break;
            }
            case 6:
                path.moveTo(0, h);
                path.cubicTo(s * 0.25f, h - s * 0.25f, s * 0.25f, h - s * 0.25f, h, h);
                path.cubicTo(s * 0.75f, h + s * 0.25f, s * 0.75f, h + s * 0.25f, s, h);
                c.drawPath(path, p);
                break;
            case 7:
                path.moveTo(0, s * 0.6f); path.lineTo(s * 0.25f, s * 0.4f); path.lineTo(h, s * 0.6f); path.lineTo(s * 0.75f, s * 0.4f); path.lineTo(s, s * 0.6f);
                c.drawPath(path, p);
                break;
            case 8: {
                float r = s * 0.16f;
                for (int i = 0; i < 8; i++) {
                    double an = Math.PI / 4 * i;
                    float rr = (i % 2 == 0) ? r : r * 0.4f;
                    float x = h + (float) Math.cos(an) * rr, y = h + (float) Math.sin(an) * rr;
                    if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                path.close();
                p.setStyle(Paint.Style.FILL);
                c.drawPath(path, p);
                break;
            }
            case 9: {
                android.graphics.RectF rf = new android.graphics.RectF(0, 0, s, s);
                c.drawArc(rf, 180, 180, false, p);
                rf.offset(-h, h);
                c.drawArc(rf, 180, 180, false, p);
                rf.offset(s, 0);
                c.drawArc(rf, 180, 180, false, p);
                break;
            }
            default: {
                path.moveTo(h + s * 0.08f, h - s * 0.25f); path.lineTo(h - s * 0.08f, h + s * 0.02f); path.lineTo(h + s * 0.04f, h + s * 0.02f); path.lineTo(h - s * 0.08f, h + s * 0.25f);
                c.drawPath(path, p);
                break;
            }
        }
        tile = size;
        shader = new BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        paint.setShader(shader);
        paint.setAlpha((int) (a * 255));
    }

    private Bitmap halfBmp;
    private int halfW, halfH, halfVer = -1;
    private final Paint halfPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

    /** @yfeeeee: красный полутон, точки растут к левому верхнему и правому нижнему углам. */
    private void drawHalftone(Canvas canvas) {
        android.graphics.Rect b = getBounds();
        int w = b.width() / 2, h = b.height() / 2;
        if (w < 8 || h < 8) {
            return;
        }
        if (halfBmp == null || halfW != w || halfH != h || halfVer != YfeeLook.patternVersion()) {
            halfVer = YfeeLook.patternVersion();
            halfW = w;
            halfH = h;
            try {
                halfBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            } catch (Throwable e) {
                halfBmp = null;
                return;
            }
            Canvas c = new Canvas(halfBmp);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(YfeeLook.patternStreakColor());
            float k = new float[]{0.8f, 1.2f, 1.8f}[YfeeLook.patternScale()];
            float g = Math.max(4f, AndroidUtilities.dp(8 * k) / 2f);
            float diag = (float) Math.hypot(w, h);
            float reach = diag * 0.62f;
            int row = 0;
            for (float y = 0; y < h + g; y += g * 0.866f, row++) {
                float off = (row % 2 == 0) ? 0 : g / 2f;
                for (float x = -g + off; x < w + g; x += g) {
                    float wave = (float) Math.sin(y / h * 6.0) * diag * 0.04f;
                    float d1 = (float) Math.hypot(x, y) + wave;
                    float d2 = (float) Math.hypot(w - x, h - y) - wave;
                    float t = Math.max(1f - d1 / reach, 1f - d2 / reach);
                    if (t <= 0.04f) {
                        continue;
                    }
                    float rad = g * 0.5f * (float) Math.pow(Math.min(1f, t), 0.9f);
                    if (rad > 0.5f) {
                        c.drawCircle(x, y, rad, p);
                    }
                }
            }
        }
        if (halfBmp != null) {
            halfPaint.setAlpha(Math.min(255, (int) (YfeeLook.patternAlpha() / 100f * 255 * 3.5f)));
            canvas.drawBitmap(halfBmp, null, b, halfPaint);
        }
    }

    private final Paint cosmicPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF planetRim = new android.graphics.RectF();
    private final android.graphics.RectF planetOrbit = new android.graphics.RectF();
    private final android.graphics.Matrix cosmicMatrix = new android.graphics.Matrix();
    private android.graphics.RadialGradient nebula;
    private int nebulaColor, nebulaAlpha;
    private float nebulaRadius;
    /** @yfeeeee: движение фона отключено полностью (нагрузка); анимации переходов не затронуты. */
    private static final boolean BG_MOTION = false;

    public static boolean animatedCosmos() {
        return BG_MOTION && YfeeLook.patternType() == 14 && YfeeLook.patternAlpha() > 0 && YfeeLook.effect("cosmic_motion", 50) > 0 && YfeeLook.getBool("pat_anim", false)
                && org.telegram.messenger.LiteMode.isEnabled(org.telegram.messenger.LiteMode.FLAG_CHAT_BACKGROUND)
                && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled());
    }
    private void drawCosmos(Canvas c) {
        android.graphics.Rect b = getBounds();
        float w = b.width(), h = b.height();
        if (w <= 0 || h <= 0) return;
        int color = YfeeLook.patternColor();
        int strength = Math.max(0, Math.min(100, YfeeLook.patternAlpha()));
        if (strength == 0) return;
        float radius = Math.max(w, h) * .68f;
        boolean moving = animatedCosmos();
        double t = moving ? android.os.SystemClock.uptimeMillis() / 12000.0 * YfeeLook.effect("cosmic_motion", 50) * 2 : 0;
        if (nebula == null || nebulaColor != color || nebulaAlpha != strength || nebulaRadius != radius) {
            nebulaColor = color; nebulaAlpha = strength; nebulaRadius = radius;
            nebula = new android.graphics.RadialGradient(0, 0, radius,
                    new int[]{(Math.min(110, strength * 4) << 24) | (color & 0xFFFFFF), color & 0xFFFFFF},
                    null, Shader.TileMode.CLAMP);
        }
        if (!textureAttempted) {
            textureAttempted = true;
            try (java.io.InputStream in = org.telegram.messenger.ApplicationLoader.applicationContext.getAssets().open("yfee_wallpapers/crimson.png")) {
                cosmicTexture = android.graphics.BitmapFactory.decodeStream(in);
            } catch (java.io.IOException ignored) {}
        }
        if (cosmicTexture != null && !cosmicTexture.isRecycled()) {
            float scale = Math.max(w / cosmicTexture.getWidth(), h / cosmicTexture.getHeight());
            float aw = cosmicTexture.getWidth() * scale, ah = cosmicTexture.getHeight() * scale;
            artBounds.set(b.centerX()-aw/2, b.centerY()-ah/2, b.centerX()+aw/2, b.centerY()+ah/2);
            cosmicPaint.setShader(null);
            cosmicPaint.setFilterBitmap(true);
            cosmicPaint.setAlpha(Math.min(255, strength * 12));
            if (artTint == null || artTintColor != color) {
                artTintColor = color;
                float r = android.graphics.Color.red(color), g = android.graphics.Color.green(color), bl = android.graphics.Color.blue(color);
                float m = Math.max(1f, Math.max(r, Math.max(g, bl)));
                artTint = new android.graphics.ColorMatrixColorFilter(new float[]{
                    .18f+.82f*r/m,0,0,0,0,
                    .18f+.82f*g/m,0,0,0,0,
                    .18f+.82f*bl/m,0,0,0,0,
                    0,0,0,1,0
                });
            }
            cosmicPaint.setColorFilter(artTint);
            c.save(); c.clipRect(b);
            c.drawBitmap(cosmicTexture, null, artBounds, cosmicPaint);
            cosmicPaint.setColorFilter(null);
            c.restore();
        }
        cosmicPaint.setShader(nebula);
        cosmicPaint.setAlpha(255);
        cosmicMatrix.setTranslate(b.left + w * (.12f + .07f * (float)Math.sin(t)), b.top + h * .22f);
        nebula.setLocalMatrix(cosmicMatrix);
        c.drawRect(b, cosmicPaint);
        cosmicMatrix.setTranslate(b.left + w * (.83f + .06f * (float)Math.cos(t)), b.top + h * .86f);
        nebula.setLocalMatrix(cosmicMatrix);
        c.drawRect(b, cosmicPaint);
        cosmicPaint.setShader(null);
        for (int i = 0; i < 38; i++) {
            float x = b.left + w * (((i * 73 + 19) % 101) / 101f);
            float y = b.top + h * (((i * 47 + 11) % 103) / 103f);
            float pulse = .7f + .3f * (float)Math.sin(t * 2 + i * 1.73);
            cosmicPaint.setColor(((int)(Math.min(75, strength * 3) * pulse) << 24) | 0xFFE8ED);
            c.drawCircle(x, y, AndroidUtilities.dpf2(i % 7 == 0 ? 1f : .45f), cosmicPaint);
        }
        // A quiet planetary horizon: decorative only, and always follows the chosen pattern colour and strength.
        float px = b.left + w * .91f, py = b.top + h * .79f;
        float pr = Math.min(w * .29f, h * .18f);
        if (pr > 0 && strength > 0) {
            int rimColor = androidx.core.graphics.ColorUtils.blendARGB(color, 0xFFFFDFE5, .28f);
            planetRim.set(px-pr, py-pr, px+pr, py+pr);
            cosmicPaint.setStyle(Paint.Style.STROKE);
            cosmicPaint.setStrokeWidth(AndroidUtilities.dpf2(3.2f));
            cosmicPaint.setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(rimColor, Math.min(42, strength * 2)));
            c.drawArc(planetRim, 182, 170, false, cosmicPaint);
            cosmicPaint.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(.8f)));
            cosmicPaint.setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(rimColor, Math.min(85, strength * 4)));
            c.drawArc(planetRim, 186, 152, false, cosmicPaint);
            planetOrbit.set(px-pr*1.72f, py-pr*.36f, px+pr*1.72f, py+pr*.36f);
            c.save();
            c.rotate(-24f + (moving ? (float)Math.sin(t)*3f : 0f), px, py);
            cosmicPaint.setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(rimColor, Math.min(66, strength * 3)));
            c.drawArc(planetOrbit, 0, 180, false, cosmicPaint);
            c.drawArc(planetOrbit, 208, 54, false, cosmicPaint);
            c.restore();
            cosmicPaint.setStyle(Paint.Style.FILL);
        }
        if (moving && getCallback() != null && isVisible()) {
            scheduleSelf(cosmicTick, android.os.SystemClock.uptimeMillis() + 50);
        }
    }
    private final Runnable cosmicTick = this::invalidateSelf;

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (drawableAlpha == 0 || getBounds().isEmpty()) return;
        if (listBackground || otherBackground || chatLayer) {
            drawScreenBackground(canvas);
            return;
        }
        final int save = canvas.save();
        try {
            canvas.clipRect(getBounds());
            if (drawableAlpha < 255) {
                canvas.saveLayerAlpha(getBounds().left, getBounds().top, getBounds().right, getBounds().bottom, drawableAlpha);
            }
            drawPattern(canvas);
        } finally {
            canvas.restoreToCount(save);
        }
    }

    // Only the native View background receives the final bitmap. No render-node capture or
    // mutable gradient/clip state from the wallpaper renderer leaks into the UI canvas.
    private void drawScreenBackground(Canvas canvas) {
        final android.graphics.Rect bounds = getBounds();
        final int type = YfeeLook.patternType();
        final boolean enabled = chatLayer ? YfeeLook.getBool("pat_chat", true) : listBackground ? YfeeLook.getBool("pat_list", true) : YfeeLook.otherPatterns();
        final int color = chatLayer ? 0 : org.telegram.ui.ActionBar.Theme.getColor(otherBackground
                ? otherBackgroundColorKey : org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhite);
        final boolean moving = enabled && type != 0 && (type == 14 ? animatedCosmos() :
                BG_MOTION && type != 13 && YfeeLook.effect("cosmic_motion", 50) > 0
                && YfeeLook.getBool("pat_anim", false)
                && org.telegram.messenger.LiteMode.isEnabled(org.telegram.messenger.LiteMode.FLAG_CHAT_BACKGROUND)
                && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled()));
        final int version = YfeeLook.patternVersion();
        screenPaint.setShader(null);
        if (!enabled || type == 0) {
            unscheduleSelf(cosmicTick);
            if (!chatLayer) {
                screenPaint.setColor(color);
                screenPaint.setAlpha(drawableAlpha);
                canvas.drawRect(bounds, screenPaint);
            }
            screenVersion = -1;
            return;
        }
        final float scale = Math.min(1f, (moving ? 640f : 1600f) / Math.max(bounds.width(), bounds.height()));
        final int w = Math.max(1, Math.round(bounds.width() * scale));
        final int h = Math.max(1, Math.round(bounds.height() * scale));
        if (screenBitmap == null || screenBitmap.getWidth() != w || screenBitmap.getHeight() != h) {
            try {
                screenBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            } catch (OutOfMemoryError error) {
                screenBitmap = null;
                screenPaint.setColor(color);
                screenPaint.setAlpha(drawableAlpha);
                canvas.drawRect(bounds, screenPaint);
                return;
            }
            screenVersion = -1;
        }
        final long nowMs = android.os.SystemClock.uptimeMillis();
        final boolean throttled = moving && screenWasMoving && version == screenVersion && color == screenColor
                && type == screenType && enabled == screenEnabled && screenBounds.equals(bounds) && nowMs - lastRenderMs < 66;
        if (!throttled && (moving || screenWasMoving || version != screenVersion || color != screenColor
                || type != screenType || enabled != screenEnabled || !screenBounds.equals(bounds))) {
            lastRenderMs = nowMs;
            screenBitmap.eraseColor(color);
            final Canvas isolated = new Canvas(screenBitmap);
            isolated.scale((float) w / bounds.width(), (float) h / bounds.height());
            isolated.translate(-bounds.left, -bounds.top);
            isolated.clipRect(bounds);
            try {
                drawPattern(isolated);
            } catch (Throwable e) {
                // @yfeeeee: a failed wallpaper frame must never abort the owner's draw pass (children would vanish).
                screenBitmap.eraseColor(color);
            }
            screenVersion = YfeeLook.patternVersion();
            screenColor = color;
            screenType = type;
            screenEnabled = enabled;
            screenWasMoving = moving;
            screenBounds.set(bounds);
        }
        if (!moving) unscheduleSelf(cosmicTick);
        screenPaint.setAlpha(drawableAlpha);
        canvas.drawBitmap(screenBitmap, null, bounds, screenPaint);
    }

    private void drawPattern(Canvas canvas) {
        if (builtVersion != YfeeLook.patternVersion() || on != (YfeeLook.patternType() != 0)) {
            rebuild();
        }
        if (baseColor != 0 || otherBackground) {
            int color = otherBackground ? org.telegram.ui.ActionBar.Theme.getColor(otherBackgroundColorKey) : org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhite);
            cosmicPaint.setShader(null);
            cosmicPaint.setColor(color);
            cosmicPaint.setStyle(Paint.Style.FILL);
            canvas.drawRect(getBounds(), cosmicPaint);
        }
        if (listBackground && !YfeeLook.getBool("pat_list", true) || otherBackground && !YfeeLook.otherPatterns()) return;
        if (on && YfeeLook.patternType() == 14) {
            drawCosmos(canvas);
            return;
        }
        if (on && YfeeLook.patternType() == 13) {
            drawHalftone(canvas);
            return;
        }
        if (on) {
            boolean drift = BG_MOTION && YfeeLook.effect("cosmic_motion", 50) > 0 && YfeeLook.getBool("pat_anim", false) && org.telegram.messenger.LiteMode.isEnabled(org.telegram.messenger.LiteMode.FLAG_CHAT_BACKGROUND) && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled());
            if (drift && shader != null) {
                float t = (float)((android.os.SystemClock.uptimeMillis() * (double)YfeeLook.effect("cosmic_motion", 50) * 2 % 24000) / 24000f * tile);
                matrix.setTranslate(t, t * 0.6f);
                shader.setLocalMatrix(matrix);
                shaderDrifting = true;
            } else if (shaderDrifting && shader != null) {
                // @yfeeeee: disabling motion must return the tiled pattern to its static position.
                shader.setLocalMatrix(null);
                shaderDrifting = false;
            }
            canvas.drawRect(getBounds(), paint);
            if (drift && getCallback() != null && isVisible()) {
                scheduleSelf(cosmicTick, android.os.SystemClock.uptimeMillis() + 66);
            } else {
                unscheduleSelf(cosmicTick);
            }
        }
    }

    @Override
    public void setAlpha(int alpha) {
        final int next = Math.max(0, Math.min(255, alpha));
        if (drawableAlpha != next) {
            drawableAlpha = next;
            invalidateSelf();
        }
    }

    @Override
    public int getAlpha() {
        return drawableAlpha;
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
