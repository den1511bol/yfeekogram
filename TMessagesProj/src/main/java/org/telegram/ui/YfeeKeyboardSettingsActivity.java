/*
 * Настройки клавиатуры Yfeekogram. Разработчик: @yfeeeee
 */
package org.telegram.ui;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.R;
import org.telegram.messenger.YfeeKeyboardService;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

public class YfeeKeyboardSettingsActivity extends BaseFragment {
    private static final int TYPE_HEADER = 0, TYPE_CHECK = 1, TYPE_VALUE = 2, TYPE_INFO = 3;

    private static final int R_HEADER = 0, R_STATUS = 1, R_ENABLE = 2, R_PICK = 3, R_INFO = 4, R_HEADER2 = 5,
            R_THEME = 6, R_HEIGHT = 7, R_LANG = 8, R_NUMROW = 9, R_VIBRATE = 10, R_AUTOCAPS = 11, R_SUGGEST = 12, R_RESET = 13, R_COUNT = 14;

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
        simpleActionBar.setTitle("Клавиатура Yfeekogram");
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

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.notifyDataSetChanged(); // статус включения мог измениться в системных настройках
        }
    }

    private boolean isEnabledInSystem() {
        try {
            Context ctx = getParentActivity();
            if (ctx == null) {
                return false;
            }
            String list = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ENABLED_INPUT_METHODS);
            return list != null && list.contains(ctx.getPackageName() + "/");
        } catch (Throwable t) {
            return false;
        }
    }

    private void choose(String title, String[] names, String key) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(title);
        builder.setItems(names, (dialog, which) -> {
            YfeeKeyboardService.setInt(key, which);
            adapter.notifyDataSetChanged();
        });
        showDialog(builder.create());
    }

    private void onRowClicked(int row) {
        Context ctx = getParentActivity();
        if (ctx == null) {
            return;
        }
        switch (row) {
            case R_ENABLE:
                try {
                    Intent i = new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(i);
                } catch (Throwable t) {
                    // нет такого экрана настроек на устройстве
                }
                break;
            case R_PICK:
                try {
                    InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.showInputMethodPicker();
                    }
                } catch (Throwable t) {
                    // ignore
                }
                break;
            case R_THEME:
                choose("Оформление", YfeeKeyboardService.THEME_NAMES, "theme");
                break;
            case R_HEIGHT:
                choose("Высота клавиш", YfeeKeyboardService.HEIGHT_NAMES, "height");
                break;
            case R_LANG:
                choose("Язык по умолчанию", YfeeKeyboardService.LANG_NAMES, "lang");
                break;
            case R_NUMROW:
                YfeeKeyboardService.setBool("numrow", !YfeeKeyboardService.getBool("numrow", false));
                adapter.notifyDataSetChanged();
                break;
            case R_VIBRATE:
                YfeeKeyboardService.setBool("vibrate", !YfeeKeyboardService.getBool("vibrate", true));
                adapter.notifyDataSetChanged();
                break;
            case R_SUGGEST:
                YfeeKeyboardService.setBool("suggest", !YfeeKeyboardService.getBool("suggest", true));
                adapter.notifyDataSetChanged();
                break;
            case R_AUTOCAPS:
                YfeeKeyboardService.setBool("autocaps", !YfeeKeyboardService.getBool("autocaps", true));
                adapter.notifyDataSetChanged();
                break;
            case R_RESET:
                YfeeKeyboardService.resetDefaults();
                adapter.notifyDataSetChanged();
                break;
            default:
                break;
        }
    }

    private static String pick(String[] a, int i) {
        return a[Math.floorMod(i, a.length)];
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
            return p != R_HEADER && p != R_INFO && p != R_HEADER2 && p != R_STATUS;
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
                ((HeaderCell) holder.itemView).setText(position == R_HEADER ? "Клавиатура приложения" : "Настройки клавиатуры");
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == R_NUMROW) {
                    cell.setTextAndCheck("Ряд цифр сверху", YfeeKeyboardService.getBool("numrow", false), true);
                } else if (position == R_SUGGEST) {
                    cell.setTextAndCheck("Подсказки слов над клавишами", YfeeKeyboardService.getBool("suggest", true), true);
                } else if (position == R_VIBRATE) {
                    cell.setTextAndCheck("Вибрация при нажатии", YfeeKeyboardService.getBool("vibrate", true), true);
                } else {
                    cell.setTextAndCheck("Заглавная в начале предложения", YfeeKeyboardService.getBool("autocaps", true), true);
                }
            } else if (type == TYPE_VALUE) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                switch (position) {
                    case R_STATUS:
                        cell.setTextAndValue("Состояние", isEnabledInSystem() ? "включена в системе" : "выключена", true);
                        break;
                    case R_ENABLE:
                        cell.setTextAndValue("Включить в системных настройках", "", true);
                        break;
                    case R_PICK:
                        cell.setTextAndValue("Выбрать клавиатуру сейчас", "", false);
                        break;
                    case R_THEME:
                        cell.setTextAndValue("Оформление", pick(YfeeKeyboardService.THEME_NAMES, YfeeKeyboardService.getInt("theme", 0)), true);
                        break;
                    case R_HEIGHT:
                        cell.setTextAndValue("Высота клавиш", pick(YfeeKeyboardService.HEIGHT_NAMES, YfeeKeyboardService.getInt("height", 1)), true);
                        break;
                    case R_LANG:
                        cell.setTextAndValue("Язык по умолчанию", pick(YfeeKeyboardService.LANG_NAMES, YfeeKeyboardService.getInt("lang", 0)), true);
                        break;
                    default:
                        cell.setTextAndValue("Сбросить настройки", "", false);
                        break;
                }
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText("По умолчанию клавиатура выключена и ничем не мешает. Чтобы пользоваться: нажми «Включить в системных настройках», включи Yfeekogram и вернись, затем «Выбрать клавиатуру сейчас». Вернуть обычную клавиатуру можно там же. Клавиатура ничего не отправляет. Слова для подсказок над клавишами запоминаются только на этом телефоне. Разработчик: @yfeeeee");
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == R_HEADER || position == R_HEADER2) return TYPE_HEADER;
            if (position == R_INFO) return TYPE_INFO;
            if (position == R_NUMROW || position == R_VIBRATE || position == R_AUTOCAPS || position == R_SUGGEST) return TYPE_CHECK;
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
