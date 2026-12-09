/*
 * Центр настроек Yfeekogram. Разработчик: @yfeeeee
 */
package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.messenger.YfeeLook;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

public class YfeeClientSettingsActivity extends BaseFragment {
    private RecyclerListView list;
    private static final String[] TITLES = {
        "Внешний вид", "Космическое оформление", "Язык интерфейса", "Скины сообщений", "Значки Yfeekogram", "Избранные реакции",
        "Плагины и функции", "Управление плагинами", "Кирпичный набор", "Режим призрака", "Архив сообщений", "Клавиатура Yfeekogram",
        "О приложении", "Обновление приложения", "Связаться с поддержкой"
    };
    private static final String[] SUBTITLES = {
        "", "Фоны, цвета, свечение и классический стиль", "", "Выбор оформления пузырьков", "Фирменные значки и анимация", "Настройка быстрых реакций",
        "", "Python, включение функций и резервные копии", "Настройки плагина", "Настройки режима", "Локальный архив", "Настройки клавиатуры",
        "", "Проверка новых версий", "@yfeeeee"
    };
    private static final int[] ICONS = {
        0, R.drawable.yfee_ui_palette, R.drawable.settings_language, R.drawable.settings_chat, R.drawable.yfee_ui_badge, R.drawable.yfee_ui_heart,
        0, R.drawable.yfee_ui_key, R.drawable.yfee_ui_plugin, R.drawable.yfee_ui_ghost, R.drawable.yfee_ui_history, R.drawable.yfee_ui_keyboard,
        0, R.drawable.yfee_ui_update, R.drawable.settings_ask
    };
    @Override protected boolean useSimpleActionBar() { return true; }
    @Override public boolean isSupportEdgeToEdge() { return true; }
    @Override protected RecyclerListView getListViewForSimpleGlass() { return list; }
    @Override public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setTitle("Настройки Yfeekogram");
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        FrameLayout root = new FrameLayout(context);
        fragmentView = root;
        list = new RecyclerListView(context);
        list.setSectionsDrawBackground(true);
        list.setSections();
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setVerticalScrollBarEnabled(false);
        list.setAdapter(new RecyclerListView.SelectionAdapter() {
            @Override public int getItemCount() { return TITLES.length; }
            @Override public int getItemViewType(int position) { return ICONS[position] == 0 ? 0 : 1; }
            @Override public boolean isEnabled(RecyclerView.ViewHolder holder) { return holder.getItemViewType() == 1; }
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
                View v = type == 0 ? new HeaderCell(context) : new SettingsActivity.SettingCell(context, null);
                v.setLayoutParams(new RecyclerView.LayoutParams(-1, -2));
                return new RecyclerListView.Holder(v);
            }
            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                if (holder.getItemViewType() == 0) ((HeaderCell)holder.itemView).setText(TITLES[position]);
                else ((SettingsActivity.SettingCell)holder.itemView).set(0xFFE62B49, 0xFF72142D, ICONS[position], TITLES[position], position == 2 ? (YfeeLook.getBool("fun_status", true) ? "Матерный (18+)" : "Обычный") : SUBTITLES[position], null);
            }
        });
        list.setOnItemClickListener((view, position) -> {
            switch (position) {
                case 1: presentFragment(new YfeeLookSettingsActivity()); break;
                case 2:
                    if (getParentActivity() == null) break;
                    AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
                    b.setTitle("Язык интерфейса");
                    b.setItems(new String[]{"Обычный", "Матерный (18+)"}, (d, w) -> {
                        YfeeLook.setBool("fun_status", w == 1);
                        YfeeLook.refresh();
                        if (list.getAdapter() != null) list.getAdapter().notifyDataSetChanged();
                    });
                    showDialog(b.create());
                    break;
                case 3: presentFragment(new YfeeBubbleSkinActivity()); break;
                case 4: presentFragment(new YfeeBadgeSettingsActivity()); break;
                case 5: presentFragment(new YfeeReactionsSettingsActivity()); break;
                case 7: presentFragment(new YfeePluginsActivity()); break;
                case 8: presentFragment(new YfeeBrickSettingsActivity()); break;
                case 9: presentFragment(new YfeeGhostSettingsActivity()); break;
                case 10: presentFragment(new YfeeSavedActivity()); break;
                case 11: presentFragment(new YfeeKeyboardSettingsActivity()); break;
                case 13: presentFragment(new YfeeUpdateActivity()); break;
                case 14: if (getParentActivity() != null) Browser.openUrl(getParentActivity(), "https://t.me/yfeeeee"); break;
            }
        });
        root.addView(list, LayoutHelper.createFrame(-1,-1));
        return root;
    }
}
