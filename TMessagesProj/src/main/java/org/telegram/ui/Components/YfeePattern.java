/*
 * Узоры фона интерфейса: рисуются поверх экранов тонкой текстурой. Разработчик: @yfeeeee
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
    public static final String[] NAMES = {"Без узора", "Ромбы", "Точки", "Сетка", "Соты", "Кресты", "Волны", "Зигзаг", "Звёзды", "Чешуя", "Молнии"};
    public static final String[] SCALES = {"Мелкий", "Средний", "Крупный"};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int builtVersion = -1;
    private boolean on;
    private BitmapShader shader;
    private int tile;
    private final android.graphics.Matrix matrix = new android.graphics.Matrix();

    /** Включает узор на экране (если он FrameLayout). */
    public static void decorate(android.view.View view, boolean chat) {
        try {
            if (view instanceof android.widget.FrameLayout && YfeeLook.patternType() != 0 && (!chat || YfeeLook.getBool("pat_chat", false))) {
                view.setWillNotDraw(false);
                ((android.widget.FrameLayout) view).setForeground(new YfeePattern());
            }
        } catch (Throwable ignore) {
        }
    }

    private void rebuild() {
        builtVersion = YfeeLook.patternVersion();
        int type = YfeeLook.patternType();
        on = type != 0;
        if (!on) {
            return;
        }
        float scale = new float[]{0.8f, 1.2f, 1.8f}[YfeeLook.patternScale()];
        int size = Math.max(16, AndroidUtilities.dp(36 * scale));
        int color = YfeeLook.patternColor();
        float a = YfeeLook.patternAlpha() / 100f;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(0.8f)));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        float s = size, h = s / 2f;
        Path path = new Path();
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

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (builtVersion != YfeeLook.patternVersion()) {
            rebuild();
        }
        if (on) {
            boolean drift = YfeeLook.getBool("pat_anim", false);
            if (drift && shader != null) {
                float t = (android.os.SystemClock.uptimeMillis() % 24000) / 24000f * tile;
                matrix.setTranslate(t, t * 0.6f);
                shader.setLocalMatrix(matrix);
            }
            canvas.drawRect(getBounds(), paint);
            if (drift) {
                invalidateSelf();
            }
        }
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
