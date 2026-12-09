/*
 * Окно значка Yfeekogram: крупный значок с искрами и список возможностей. Разработчик: @yfeeeee
 */
package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.widget.ScrollView;
import org.telegram.messenger.LiteMode;
import androidx.core.graphics.ColorUtils;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.YfeeBadges;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

import java.util.Locale;
import java.util.Random;

public class YfeeBadgeSheet {
    private static int dp(float v) { return AndroidUtilities.dp(v); }

    private static int accent(int number) {
        return number < 0 ? 0xFFEAC565 : Theme.getColor(Theme.key_chats_actionBackground);
    }

    private static boolean motion() {
        return YfeeBadges.animate() && LiteMode.isEnabled(LiteMode.FLAG_PARTICLES)
                && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled());
    }

    // Shared silhouette: broad crescent crown with rounded shoulders.
    private static class Crescent extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape = new Path(), rim = new Path();
        private final int tone, base;
        Crescent(int tone) {
            this.tone = tone;
            base = Theme.getColor(Theme.key_dialogBackground);
        }
        @Override protected void onBoundsChange(android.graphics.Rect b) {
            float l = b.left, t = b.top, r = b.right, bottom = b.bottom;
            float w = b.width(), rise = Math.min(dp(52), w * .17f);
            float shoulder = Math.min(dp(28), w * .10f);
            rim.reset();
            rim.moveTo(l, t + rise + shoulder);
            rim.cubicTo(l, t + rise * .28f, l + w * .24f, t + dp(1), l + w * .5f, t + dp(1));
            rim.cubicTo(r - w * .24f, t + dp(1), r, t + rise * .28f, r, t + rise + shoulder);
            shape.set(rim);
            shape.lineTo(r, bottom); shape.lineTo(l, bottom); shape.close();
        }
        @Override public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            if (b.isEmpty()) return;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom,
                    ColorUtils.blendARGB(base, tone, .13f), base, Shader.TileMode.CLAMP));
            c.drawPath(shape, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(.8f)));
            p.setColor(ColorUtils.setAlphaComponent(tone, 105));
            c.drawPath(rim, p);
            p.setStyle(Paint.Style.FILL);
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private static class BadgeBottomSheet extends BottomSheet {
        BadgeBottomSheet(Context c, int number) {
            super(c, false);
            shadowDrawable = new Crescent(accent(number));
            backgroundPaddingLeft = 0;
            backgroundPaddingTop = dp(38);
            setApplyTopPadding(false);
        }
    }

    private static class Big extends View {
        private final int number;
        private final float[][] stars = new float[26][4];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF orbit = new RectF();
        private final long start = SystemClock.uptimeMillis();

        Big(Context c, int number) {
            super(c);
            this.number = number;
            Random r = new Random(7);
            for (float[] s : stars) {
                s[0] = r.nextFloat();
                s[1] = r.nextFloat();
                s[2] = .45f + r.nextFloat();
                s[3] = r.nextFloat() * 6.28f;
            }
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            boolean moving = motion() && isShown() && getWindowVisibility() == VISIBLE && isAttachedToWindow();
            double t = moving ? (SystemClock.uptimeMillis() - start) / 1000.0 : 0;
            int color = accent(number);
            float cx = w / 2f, cy = h / 2f;
            float size = Math.min(dp(130), w * .48f);
            float pulse = (float) (.62 + .18 * Math.sin(t * 1.65));
            p.setStyle(Paint.Style.FILL);
            for (float[] s : stars) {
                float a = (float) (.35 + .25 * Math.sin(t * s[2] + s[3]));
                p.setColor(ColorUtils.setAlphaComponent(color, (int) (135 * a)));
                canvas.drawCircle(s[0] * w, s[1] * h, Math.max(1f, dp(1) * s[2]), p);
            }

            // The orbit rotates independently; the original emblem never rotates.
            float rx = Math.min(w * .43f, size * .96f), ry = size * .31f;
            orbit.set(cx - rx, cy - ry, cx + rx, cy + ry);
            float angle = -23f + (float)(t * 6 % 360);
            canvas.save();
            canvas.rotate(angle, cx, cy);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(AndroidUtilities.dpf2(1));
            p.setColor(ColorUtils.setAlphaComponent(color, 82));
            canvas.drawOval(orbit, p);
            p.setColor(ColorUtils.setAlphaComponent(color, 210));
            p.setStrokeWidth(AndroidUtilities.dpf2(1.7f));
            canvas.drawArc(orbit, (float)(t * 31 % 360), 62f, false, p);
            canvas.restore();
            p.setStyle(Paint.Style.FILL);
            YfeeBadges.drawGem(canvas, cx - size / 2, cy - size / 2, size, pulse, number < 0);

            canvas.save();
            canvas.rotate(angle, cx, cy);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(AndroidUtilities.dpf2(1.2f));
            p.setColor(ColorUtils.setAlphaComponent(color, 145));
            canvas.drawArc(orbit, 16, 148, false, p);
            double a = t * .8;
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            canvas.drawCircle(cx + rx * (float)Math.cos(a), cy + ry * (float)Math.sin(a), dp(2), p);
            canvas.restore();
            p.setColor(0xFFFFFFFF);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            p.setTextSize(size * .13f);
            canvas.drawText(YfeeBadges.label(number), cx, cy + size * .42f, p);
            p.setFakeBoldText(false);
            if (moving) postInvalidateDelayed(33);
        }
    }

    private static Drawable closeBackground(int number) {
        int tone = accent(number);
        GradientDrawable fill = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{ColorUtils.blendARGB(tone, 0xFFFFFFFF, .13f),
                        ColorUtils.blendARGB(tone, 0xFF16060B, .29f)});
        fill.setCornerRadius(dp(26));
        fill.setStroke(Math.max(1, dp(1)), ColorUtils.setAlphaComponent(0xFFFFFFFF, 58));
        return new RippleDrawable(ColorStateList.valueOf(0x25FFFFFF), fill, null);
    }

    private static void row(Context c, LinearLayout root, String title, String desc) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(AndroidUtilities.dp(22), AndroidUtilities.dp(10), AndroidUtilities.dp(22), AndroidUtilities.dp(10));
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(16);
        t.setTypeface(AndroidUtilities.bold());
        t.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        TextView d = new TextView(c);
        d.setText(desc);
        d.setTextSize(14);
        d.setTextColor(ColorUtils.blendARGB(Theme.getColor(Theme.key_dialogTextGray2), Theme.getColor(Theme.key_dialogTextBlack), .23f));
        l.addView(t);
        l.addView(d);
        root.addView(l, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    public static void show(BaseFragment fragment, int number, boolean mine) {
        show(fragment, number, mine, false);
    }

    public static void show(BaseFragment fragment, int number, boolean mine, boolean channel) {
        if (fragment == null || fragment.getParentActivity() == null) {
            return;
        }
        Context c = fragment.getParentActivity();
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(new Big(c, number), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 190));
        TextView title = new TextView(c);
        title.setText(number < 0 ? (channel ? "Официальный источник Yfeekogram" : "Разработчик Yfeekogram") : mine ? "Ваши возможности" : "Значок Yfeekogram");
        title.setTextSize(22);
        title.setTypeface(AndroidUtilities.bold());
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        root.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));
        TextView sub = new TextView(c);
        sub.setText(number < 0 ? (channel ? "Только здесь выходят настоящие обновления и новости Yfeekogram." : "@yfeeeee — создатель и разработчик клиента Yfeekogram.") : mine ? String.format(Locale.US, "Значок #%03d — вот что вам доступно:", number) : String.format(Locale.US, "Номерной значок #%03d. Его выдаёт только создатель клиента.", number));
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(AndroidUtilities.dp(20), 0, AndroidUtilities.dp(20), AndroidUtilities.dp(8));
        sub.setTextColor(ColorUtils.blendARGB(Theme.getColor(Theme.key_dialogTextGray2), Theme.getColor(Theme.key_dialogTextBlack), .23f));
        root.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        if (number < 0) {
            if (channel) {
                row(c, root, "Официальный канал", "Золотой значок подтверждает: это настоящий канал Yfeekogram. Скачивай обновления только отсюда.");
                row(c, root, "Обновления", "Новые версии клиента, список изменений и новости.");
            } else {
                row(c, root, "Разработчик", "Золотой значок есть только у создателя Yfeekogram, подделать его нельзя.");
                row(c, root, "Выдача значков", "Номерные значки другим людям выдаёт только он.");
            }
        } else {
            row(c, root, "Номерной значок", "Значок приложения с вашим номером рядом с именем, её видят все в Yfeekogram.");
            row(c, root, "Призрак и архив", "Скрытие прочтения и набора, сохранение удалённых и изменённых сообщений.");
            row(c, root, "Свой внешний вид", "Цвета, узоры, обои и скругления на ваш вкус.");
            row(c, root, "Плагины", "«Кирпичный набор» и свои настройки клиента.");
        }
        final BottomSheet[] holder = new BottomSheet[1];
        TextView close = new TextView(c);
        close.setText("Закрыть");
        close.setTextColor(number < 0 ? 0xFF211605 : 0xFFFFFFFF);
        close.setTextSize(16);
        close.setGravity(Gravity.CENTER);
        close.setBackground(closeBackground(number));
        close.setOnClickListener(v -> {
            if (holder[0] != null) {
                holder[0].dismiss();
            }
        });
        root.addView(close, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 12, 16, 16));
        BottomSheet sheet = new BadgeBottomSheet(c, number);
        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        sheet.setCustomView(scroll);
        holder[0] = sheet;
        fragment.showDialog(sheet);
    }
}
