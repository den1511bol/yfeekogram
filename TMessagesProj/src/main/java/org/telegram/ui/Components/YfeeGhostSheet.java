/*
 * Окно «Призрак в этом чате»: быстрые режимы, правила по видам действий и группа чатов.
 * Всё действует только на этот чат, общий переключатель здесь не трогаем. Разработчик: @yfeeeee
 */
package org.telegram.ui.Components;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.YfeeGhost;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

public class YfeeGhostSheet {
    private static final int RED = 0xFFE0192B;

    private static final String[] NAMES = {"Прочитано", "Печатает", "Голосовые и кружки"};
    private static final String[] INFO = {
            "Собеседник не увидит, что вы прочитали",
            "Не видно «печатает», «записывает» и другие действия",
            "Не видно, что вы прослушали голосовое или смотрели кружок"
    };
    private static final int[] KINDS = {YfeeGhost.READ, YfeeGhost.TYPING, YfeeGhost.CONTENTS};

    public static void show(BaseFragment fragment, long did, Runnable chooseGroup) {
        if (fragment == null || fragment.getParentActivity() == null) {
            return;
        }
        final Context c = fragment.getParentActivity();
        final BottomSheet[] holder = new BottomSheet[1];
        build(fragment, c, did, chooseGroup, holder);
    }

    private static void build(BaseFragment fragment, Context c, long did, Runnable chooseGroup, BottomSheet[] holder) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(18), AndroidUtilities.dp(16), AndroidUtilities.dp(8));

        TextView title = text(c, "Призрак в этом чате", 22, Theme.key_dialogTextBlack, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));
        TextView sub = text(c, "Правила только для этого чата. Общий призрак: " + (YfeeGhost.isEnabled() ? "включён" : "выключен") + " (меняется в настройках).", 13, Theme.key_dialogTextGray2, false);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        // быстрые режимы
        int mode = quickMode(did);
        LinearLayout quick = new LinearLayout(c);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        String[] qn = {"Как везде", "Призрак здесь", "Не прятать"};
        int[] qm = {YfeeGhost.DEFAULT, YfeeGhost.HIDE, YfeeGhost.SHOW};
        for (int i = 0; i < 3; i++) {
            final int m = qm[i];
            TextView b = chip(c, qn[i], mode == m, i == 0 ? 0 : 6);
            b.setOnClickListener(v -> {
                for (int k : KINDS) {
                    YfeeGhost.setOverride(k, did, m);
                }
                rebuild(fragment, c, did, chooseGroup, holder);
            });
            quick.addView(b, LayoutHelper.createLinear(0, 44, 1f, i == 0 ? 0 : 6, 0, 0, 0));
        }
        root.addView(quick, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        // правила по видам действий
        for (int i = 0; i < KINDS.length; i++) {
            final int kind = KINDS[i];
            LinearLayout card = new LinearLayout(c);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
            card.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(14), Theme.getColor(Theme.key_dialogBackgroundGray)));
            card.addView(text(c, NAMES[i], 16, Theme.key_dialogTextBlack, true));
            TextView d = text(c, INFO[i], 12.5f, Theme.key_dialogTextGray2, false);
            card.addView(d, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 10));
            LinearLayout seg = new LinearLayout(c);
            int cur = YfeeGhost.getOverride(kind, did);
            String[] sn = {"Как везде", "Прячу", "Показываю"};
            int[] sm = {YfeeGhost.DEFAULT, YfeeGhost.HIDE, YfeeGhost.SHOW};
            for (int j = 0; j < 3; j++) {
                final int m = sm[j];
                TextView b = chip(c, sn[j], cur == m, j == 0 ? 0 : 6);
                b.setOnClickListener(v -> {
                    YfeeGhost.setOverride(kind, did, m);
                    rebuild(fragment, c, did, chooseGroup, holder);
                });
                seg.addView(b, LayoutHelper.createLinear(0, 38, 1f, j == 0 ? 0 : 6, 0, 0, 0));
            }
            card.addView(seg);
            root.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));
        }

        // группа
        String gid = YfeeGhost.getGroupOf(did);
        String gname = "нет";
        for (YfeeGhost.Group g : YfeeGhost.getGroups()) {
            if (g.id.equals(gid)) {
                gname = g.name;
            }
        }
        LinearLayout grp = new LinearLayout(c);
        grp.setOrientation(LinearLayout.VERTICAL);
        grp.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        grp.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(14), Theme.getColor(Theme.key_dialogBackgroundGray)));
        grp.addView(text(c, "Группа чатов: " + gname, 16, Theme.key_dialogTextBlack, true));
        grp.addView(text(c, "Правила группы действуют на все её чаты сразу. Правила этого чата выше важнее.", 12.5f, Theme.key_dialogTextGray2, false),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
        grp.setOnClickListener(v -> {
            if (holder[0] != null) {
                holder[0].dismiss();
            }
            if (chooseGroup != null) {
                chooseGroup.run();
            }
        });
        root.addView(grp, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        TextView close = chip(c, "Готово", true, 0);
        close.setOnClickListener(v -> {
            if (holder[0] != null) {
                holder[0].dismiss();
            }
        });
        root.addView(close, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 0, 0, 0, 8));

        ScrollView sv = new ScrollView(c);
        sv.addView(root);
        BottomSheet sheet = new BottomSheet(c, false);
        sheet.setCustomView(sv);
        holder[0] = sheet;
        fragment.showDialog(sheet);
    }

    private static void rebuild(BaseFragment fragment, Context c, long did, Runnable chooseGroup, BottomSheet[] holder) {
        if (holder[0] != null) {
            holder[0].dismiss();
        }
        AndroidUtilities.runOnUIThread(() -> build(fragment, c, did, chooseGroup, holder), 120);
    }

    /** Если у всех трёх видов одинаковое переопределение — это быстрый режим, иначе -1. */
    private static int quickMode(long did) {
        int first = YfeeGhost.getOverride(KINDS[0], did);
        for (int k : KINDS) {
            if (YfeeGhost.getOverride(k, did) != first) {
                return -1;
            }
        }
        return first;
    }

    private static TextView text(Context c, String s, float size, int colorKey, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Theme.getColor(colorKey));
        if (bold) {
            t.setTypeface(AndroidUtilities.bold());
        }
        return t;
    }

    private static TextView chip(Context c, String s, boolean on, int unused) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(13.5f);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(AndroidUtilities.bold());
        t.setSingleLine(true);
        t.setTextColor(on ? 0xFFFFFFFF : Theme.getColor(Theme.key_dialogTextBlack));
        t.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(12), on ? RED : Theme.getColor(Theme.key_dialogBackground)));
        ((View) t).setPadding(AndroidUtilities.dp(6), 0, AndroidUtilities.dp(6), 0);
        return t;
    }
}
