/*
 * Карточка «Сейчас играет»: обложка, бегущая строка и анимированный эквалайзер. Разработчик: @yfeeeee
 */
package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

public class YfeeNowPlayingCard extends View {
    private String title = "", artist = "";
    private Bitmap cover;
    private boolean playing = true;
    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tag = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint img = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final Path clip = new Path();
    private long startedAt = SystemClock.uptimeMillis();

    public YfeeNowPlayingCard(Context c) {
        super(c);
        text.setColor(0xFFFFFFFF);
        text.setTextSize(AndroidUtilities.dp(16));
        text.setTypeface(AndroidUtilities.bold());
        sub.setColor(0xFFC9B4B7);
        sub.setTextSize(AndroidUtilities.dp(13));
        tag.setColor(0xFFFF5A66);
        tag.setTextSize(AndroidUtilities.dp(10.5f));
        tag.setTypeface(AndroidUtilities.bold());
        bar.setColor(0xFFFF3B4A);
        setWillNotDraw(false);
    }

    public void set(String title, String artist, Bitmap cover, boolean playing) {
        boolean changed = !(title == null ? "" : title).equals(this.title);
        this.title = title == null ? "" : title;
        this.artist = artist == null ? "" : artist;
        this.cover = cover;
        this.playing = playing;
        if (changed) {
            startedAt = SystemClock.uptimeMillis();
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        super.onMeasure(w, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(88), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float m = AndroidUtilities.dp(12);
        r.set(m, AndroidUtilities.dp(6), w - m, h - AndroidUtilities.dp(6));
        bg.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, 0xFF2B0B10, 0xFF0E0607, Shader.TileMode.CLAMP));
        float rad = AndroidUtilities.dp(18);
        canvas.drawRoundRect(r, rad, rad, bg);
        // обложка
        float cs = r.height() - AndroidUtilities.dp(20);
        float cx = r.left + AndroidUtilities.dp(10), cy = r.top + AndroidUtilities.dp(10);
        RectF cr = new RectF(cx, cy, cx + cs, cy + cs);
        if (cover != null) {
            clip.reset();
            clip.addRoundRect(cr, AndroidUtilities.dp(10), AndroidUtilities.dp(10), Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            canvas.drawBitmap(cover, null, cr, img);
            canvas.restore();
        } else {
            bar.setAlpha(60);
            canvas.drawRoundRect(cr, AndroidUtilities.dp(10), AndroidUtilities.dp(10), bar);
            bar.setAlpha(255);
            sub.setTextAlign(Paint.Align.CENTER);
            sub.setTextSize(AndroidUtilities.dp(26));
            canvas.drawText("♫", cr.centerX(), cr.centerY() + AndroidUtilities.dp(9), sub);
            sub.setTextAlign(Paint.Align.LEFT);
            sub.setTextSize(AndroidUtilities.dp(13));
        }
        float tx = cr.right + AndroidUtilities.dp(12);
        float eqW = AndroidUtilities.dp(34);
        float avail = r.right - AndroidUtilities.dp(10) - eqW - tx;
        canvas.drawText(playing ? "СЕЙЧАС ИГРАЕТ" : "ПАУЗА", tx, r.top + AndroidUtilities.dp(22), tag);
        canvas.save();
        canvas.clipRect(tx, r.top, tx + avail, r.bottom);
        drawMarquee(canvas, title, text, tx, r.top + AndroidUtilities.dp(43), avail, 0);
        drawMarquee(canvas, artist, sub, tx, r.top + AndroidUtilities.dp(62), avail, 600);
        canvas.restore();
        // эквалайзер
        double t = (SystemClock.uptimeMillis() - startedAt) / 1000.0;
        float bx = r.right - AndroidUtilities.dp(14) - eqW + AndroidUtilities.dp(3);
        float bw = AndroidUtilities.dp(4), gap = AndroidUtilities.dp(3), base = r.centerY() + AndroidUtilities.dp(14), maxH = AndroidUtilities.dp(28);
        for (int i = 0; i < 4; i++) {
            float k = playing ? (float) (0.35 + 0.65 * Math.abs(Math.sin(t * (2.1 + i * 0.7) + i * 1.3))) : 0.18f;
            eqRect.set(bx + i * (bw + gap), base - maxH * k, bx + i * (bw + gap) + bw, base);
            canvas.drawRoundRect(eqRect, bw / 2, bw / 2, bar);
        }
        if (isAttachedToWindow()) {
            // @yfeeeee: не 60 кадров/с вечно, а ~30 при игре и ~10 на паузе (нагрузка)
            postInvalidateDelayed(playing ? 33 : 100);
        }
    }

    private final RectF eqRect = new RectF();

    private void drawMarquee(Canvas canvas, String s, Paint p, float x, float y, float avail, long delay) {
        float tw = p.measureText(s);
        if (tw <= avail) {
            canvas.drawText(s, x, y, p);
            return;
        }
        float gapW = AndroidUtilities.dp(40);
        float cycle = tw + gapW;
        long el = Math.max(0, SystemClock.uptimeMillis() - startedAt - 1200 - delay);
        float off = (el * AndroidUtilities.dp(0.04f)) % cycle;
        canvas.drawText(s, x - off, y, p);
        canvas.drawText(s, x - off + cycle, y, p);
    }
}
