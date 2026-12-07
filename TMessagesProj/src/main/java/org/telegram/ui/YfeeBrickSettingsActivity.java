/*
 * Настройки встроенного плагина «Кирпичный набор». Разработчик: @yfeeeee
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
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.YfeeBrickTyping;

public class YfeeBrickSettingsActivity extends BaseFragment {
    private static final int TYPE_HEADER = 0, TYPE_CHECK = 1, TYPE_VALUE = 2, TYPE_INFO = 3;

    private static final int R_HEADER = 0, R_ENABLED = 1, R_FLY = 2, R_THEME = 3, R_COLOR = 4, R_SPEED = 5,
            R_SIZE = 6, R_ERASE = 7, R_HIDE = 8, R_RESET = 9, R_INFO = 10, R_COUNT = 11;

    private RecyclerListView listView;
    private ListAdapter adapter;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle("Кирпичный набор");
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        FrameLayout frameLayout = new FrameLayout(context);
        fragmentView = frameLayout;
        listView = new RecyclerListView(context);
        listView.setSectionsDrawBackground(true);
        listView.setSections();
        listView.setLayoutManager(new LinearLayoutManager(context));
        listView.setVerticalScrollBarEnabled(false);
        listView.setAdapter(adapter = new ListAdapter(context));
        listView.setOnItemClickListener((view, position) -> onRowClicked(position));
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView;
    }

    private void choose(String title, String[] names, String key, int def) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(title);
        builder.setItems(names, (dialog, which) -> {
            YfeeBrickTyping.setInt(key, which);
            adapter.notifyDataSetChanged();
        });
        showDialog(builder.create());
    }

    private void onRowClicked(int row) {
        switch (row) {
            case R_ENABLED:
                YfeeBrickTyping.setEnabled(!YfeeBrickTyping.isEnabled());
                adapter.notifyDataSetChanged();
                break;
            case R_FLY:
                choose("Вид полёта", YfeeBrickTyping.FLY_MODES, "fly_mode", 0);
                break;
            case R_THEME:
                choose("Цветовая тема", YfeeBrickTyping.themeNames(), "theme", 0);
                break;
            case R_COLOR:
                YfeeGhostSettingsActivity.askText(this, "Свой цвет (HEX)", YfeeBrickTyping.getCustomColor(), "#ff2030", value -> {
                    YfeeBrickTyping.setCustomColor(value);
                    adapter.notifyDataSetChanged();
                });
                break;
            case R_SPEED:
                choose("Скорость", YfeeBrickTyping.SPEED_NAMES, "speed", 1);
                break;
            case R_SIZE:
                choose("Размер кирпичей", YfeeBrickTyping.SIZE_NAMES, "size", 1);
                break;
            case R_ERASE:
                choose("Стирание (Backspace)", YfeeBrickTyping.ERASE_NAMES, "erase", 0);
                break;
            case R_HIDE:
                YfeeBrickTyping.setHideReal(!YfeeBrickTyping.getHideReal());
                adapter.notifyDataSetChanged();
                break;
            case R_RESET:
                YfeeBrickTyping.resetDefaults();
                adapter.notifyDataSetChanged();
                break;
            default:
                break;
        }
    }

    private static String pick(String[] arr, int i) {
        return arr[Math.floorMod(i, arr.length)];
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        private ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return R_COUNT;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int p = holder.getAdapterPosition();
            return p != R_HEADER && p != R_INFO;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == TYPE_HEADER) {
                view = new HeaderCell(context);
            } else if (viewType == TYPE_CHECK) {
                view = new TextCheckCell(context);
            } else if (viewType == TYPE_VALUE) {
                view = new TextSettingsCell(context);
            } else {
                view = new TextInfoPrivacyCell(context);
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int type = holder.getItemViewType();
            if (type == TYPE_HEADER) {
                ((HeaderCell) holder.itemView).setText("Плагин «Кирпичный набор»");
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == R_ENABLED) {
                    cell.setTextAndCheck("Включить плагин", YfeeBrickTyping.isEnabled(), true);
                } else {
                    cell.setTextAndCheck("Прятать букву до посадки", YfeeBrickTyping.getHideReal(), true);
                }
            } else if (type == TYPE_VALUE) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                switch (position) {
                    case R_FLY:
                        cell.setTextAndValue("Вид полёта", pick(YfeeBrickTyping.FLY_MODES, YfeeBrickTyping.getInt("fly_mode", 0)), true);
                        break;
                    case R_THEME:
                        cell.setTextAndValue("Цветовая тема", pick(YfeeBrickTyping.themeNames(), YfeeBrickTyping.getInt("theme", 0)), true);
                        break;
                    case R_COLOR:
                        cell.setTextAndValue("Свой цвет (HEX)", YfeeBrickTyping.getCustomColor(), true);
                        break;
                    case R_SPEED:
                        cell.setTextAndValue("Скорость", pick(YfeeBrickTyping.SPEED_NAMES, YfeeBrickTyping.getInt("speed", 1)), true);
                        break;
                    case R_SIZE:
                        cell.setTextAndValue("Размер кирпичей", pick(YfeeBrickTyping.SIZE_NAMES, YfeeBrickTyping.getInt("size", 1)), true);
                        break;
                    case R_ERASE:
                        cell.setTextAndValue("Стирание (Backspace)", pick(YfeeBrickTyping.ERASE_NAMES, YfeeBrickTyping.getInt("erase", 0)), true);
                        break;
                    default:
                        cell.setTextAndValue("Сбросить настройки", "", false);
                        break;
                }
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText("Буквы в поле ввода слетаются кирпичиками с клавиатуры, при стирании рассыпаются. «Свой цвет» работает при теме «Свой цвет». При повторных ошибках плагин сам выключается. Разработчик: @yfeeeee");
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == R_HEADER) return TYPE_HEADER;
            if (position == R_ENABLED || position == R_HIDE) return TYPE_CHECK;
            if (position == R_INFO) return TYPE_INFO;
            return TYPE_VALUE;
        }
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }
}
