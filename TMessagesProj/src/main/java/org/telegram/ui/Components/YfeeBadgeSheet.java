/*
 * Окно значка Yfeekogram: крупный значок с искрами и список возможностей. Разработчик: @yfeeeee
 */
package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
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
    private static class Big extends View {
        private final int number;
        private final float[][] sp = new float[46][4];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Big(Context c, int number) {
            super(c);
            this.number = number;
            Random r = new Random(7);
            for (float[] s : sp) {
                s[0] = r.nextFloat();
                s[1] = r.nextFloat();
                s[2] = 0.4f + r.nextFloat();
                s[3] = r.nextFloat() * 6.28f;
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            double t = SystemClock.uptimeMillis() / 1000.0;
            for (float[] s : sp) {
                float a = (float) (0.5 + 0.5 * Math.sin(t * 2.0 * s[2] + s[3]));
                p.setColor((((int) (200 * a)) << 24) | (number < 0 ? 0xFFD060 : 0xFF5A66));
                float x = s[0] * w, y = s[1] * h, r = AndroidUtilities.dp(1.5f + 2.5f * s[2] * a);
                p.setStrokeWidth(AndroidUtilities.dp(1));
                canvas.drawLine(x - r, y, x + r, y, p);
                canvas.drawLine(x, y - r, x, y + r, p);
            }
            float size = AndroidUtilities.dp(130);
            float pulse = (float) (0.6 + 0.4 * Math.sin(t * 2.2));
            float bob = (float) Math.sin(t * 1.4) * AndroidUtilities.dp(4);
            canvas.save();
            canvas.rotate((float) Math.sin(t * 0.9) * 4f, w / 2, h / 2);
            YfeeBadges.drawGem(canvas, (w - size) / 2, (h - size) / 2 + bob, size, pulse, number < 0);
            p.setColor(0xFFFFFFFF);
            p.setAlpha(220);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            p.setTextSize(size * 0.13f);
            canvas.drawText(YfeeBadges.label(number), w / 2, (h + size) / 2 + bob - size * 0.07f, p);
            p.setFakeBoldText(false);
            canvas.restore();
            postInvalidateOnAnimation();
        }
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
        d.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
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
        root.addView(new Big(c, number), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 230));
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
        sub.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        root.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        if (number < 0) {
            if (channel) {
                row(c, root, "Официальный канал", "Золотой значок подтверждает: это настоящий канал Yfeekogram. Скачивай обновления только отсюда.");
                row(c, root, "Обновления", "Новые версии клиента, список изменений и новости.");
            } else {
                row(c, root, "Разработчик", "Золотой значок есть только у создателя Yfeekogram, подделать его нельзя.");
                row(c, root, "Выдача значков", "Номерные значки другим людям выдаёт только он.");
            }
            final BottomSheet[] hd = new BottomSheet[1];
            TextView cl = new TextView(c);
            cl.setText("Закрыть");
            cl.setTextColor(0xFFFFFFFF);
            cl.setTextSize(16);
            cl.setGravity(Gravity.CENTER);
            cl.setBackground(Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(24), Theme.getColor(Theme.key_chats_actionBackground), Theme.getColor(Theme.key_chats_actionPressedBackground)));
            cl.setOnClickListener(v -> {
                if (hd[0] != null) {
                    hd[0].dismiss();
                }
            });
            root.addView(cl, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 12, 16, 16));
            BottomSheet devSheet = new BottomSheet(c, false);
            devSheet.setCustomView(root);
            hd[0] = devSheet;
            fragment.showDialog(devSheet);
            return;
        }
        row(c, root, "Номерной значок", "Значок приложения с вашим номером рядом с именем, её видят все в Yfeekogram.");
        row(c, root, "Призрак и архив", "Скрытие прочтения и набора, сохранение удалённых и изменённых сообщений.");
        row(c, root, "Свой внешний вид", "Цвета, узоры, обои и скругления на ваш вкус.");
        row(c, root, "Плагины", "«Кирпичный набор» и свои настройки клиента.");
        final BottomSheet[] holder = new BottomSheet[1];
        TextView close = new TextView(c);
        close.setText("Закрыть");
        close.setTextColor(0xFFFFFFFF);
        close.setTextSize(16);
        close.setGravity(Gravity.CENTER);
        close.setBackground(Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(24), Theme.getColor(Theme.key_chats_actionBackground), Theme.getColor(Theme.key_chats_actionPressedBackground)));
        close.setOnClickListener(v -> {
            if (holder[0] != null) {
                holder[0].dismiss();
            }
        });
        root.addView(close, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 12, 16, 16));
        BottomSheet sheet = new BottomSheet(c, false);
        sheet.setCustomView(root);
        holder[0] = sheet;
        fragment.showDialog(sheet);
    }
}
