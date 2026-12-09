/* Статичные градиенты фирменных панелей. Разработчик: @yfeeeee. */
package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import androidx.core.graphics.ColorUtils;

import static org.telegram.messenger.AndroidUtilities.dp;

/** Reusable instance per surface. No bitmap allocations or perpetual invalidations. */
public final class YfeeSurface {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private LinearGradient fillShader, rimShader;
    private int lastBase;
    private boolean lastAccent;

    public void draw(Canvas canvas, RectF bounds, float radius, int alpha, int base, boolean accent) {
        if (bounds.isEmpty() || alpha <= 0) return;
        base |= 0xff000000;
        if (fillShader == null || lastBase != base || lastAccent != accent) {
            lastBase = base;
            lastAccent = accent;
            final int[] colors = accent
                    ? new int[] {ColorUtils.blendARGB(0xffa51b42, base, .22f),
                                 ColorUtils.blendARGB(0xff7c2451, base, .22f),
                                 ColorUtils.blendARGB(0xff50316e, base, .22f)}
                    : new int[] {ColorUtils.blendARGB(0xff351227, base, .22f),
                                 ColorUtils.blendARGB(0xff251329, base, .22f),
                                 ColorUtils.blendARGB(0xff18152d, base, .22f)};
            fillShader = new LinearGradient(0, 0, 1, .7f, colors, new float[] {0, .52f, 1}, Shader.TileMode.CLAMP);
            rimShader = new LinearGradient(0, 0, 1, 1,
                    new int[] {0xffad547a, 0xff55344c, 0xff765394}, null, Shader.TileMode.CLAMP);
            fill.setShader(fillShader);
            rim.setShader(rimShader);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(dp(1));
        }
        matrix.setScale(bounds.width(), bounds.height());
        matrix.postTranslate(bounds.left, bounds.top);
        fillShader.setLocalMatrix(matrix);
        rimShader.setLocalMatrix(matrix);
        fill.setAlpha(alpha);
        rim.setAlpha(Math.round(alpha * .8f));
        final float r = Math.min(radius, Math.min(bounds.width(), bounds.height()) / 2f);
        canvas.drawRoundRect(bounds, r, r, fill);
        canvas.drawRoundRect(bounds, r, r, rim);
    }
}
