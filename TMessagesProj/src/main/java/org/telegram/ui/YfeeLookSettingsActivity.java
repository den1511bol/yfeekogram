/*
 * Внешний вид: цвета каждого элемента, готовые наборы, скругления, время с секундами. Разработчик: @yfeeeee
 */
package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.YfeeLook;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

public class YfeeLookSettingsActivity extends BaseFragment {
    private static final int T_HEADER = 0, T_CHECK = 1, T_VALUE = 2, T_INFO = 3;
    private static final int[] RADII = {0, 6, 10, 14, 17, 22, 28};

    // строки: 0 заголовок «Наборы», 1 набор, 2 сброс цветов, 3 заголовок «Цвета», [ITEMS], затем заголовок «Прочее»,
    // секунды, полная дата правки, скругление, инфо
    private int rowPreset, rowReset, rowColorsHeader, rowFirstColor, rowMiscHeader, rowSeconds, rowEditFull, rowRadius, rowPatHeader, rowPatType, rowPatScale, rowPatAlpha, rowPatColor, rowPatChat, rowPatAnim, rowInfo, count;

    private RecyclerListView listView;
    private ListAdapter adapter;

    private void buildRows() {
        int r = 0;
        r++; // заголовок наборов
        rowPreset = r++;
        rowReset = r++;
        rowColorsHeader = r++;
        rowFirstColor = r;
        r += YfeeLook.ITEMS.length;
        rowMiscHeader = r++;
        rowSeconds = r++;
        rowEditFull = r++;
        rowRadius = r++;
        rowPatHeader = r++;
        rowPatType = r++;
        rowPatScale = r++;
        rowPatAlpha = r++;
        rowPatColor = r++;
        rowPatChat = r++;
        rowPatAnim = r++;
        rowInfo = r++;
        count = r;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        buildRows();
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle("Внешний вид");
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

    private void onRowClicked(int row) {
        if (getParentActivity() == null) {
            return;
        }
        if (row == rowPreset) {
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Готовый набор цветов");
            b.setItems(YfeeLook.PRESET_NAMES, (d, which) -> {
                YfeeLook.applyPreset(which);
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
        } else if (row == rowReset) {
            YfeeLook.resetColors();
            adapter.notifyDataSetChanged();
        } else if (row >= rowFirstColor && row < rowFirstColor + YfeeLook.ITEMS.length) {
            final YfeeLook.Item it = YfeeLook.ITEMS[row - rowFirstColor];
            YfeeGhostSettingsActivity.askText(this, it.title + " (HEX, пусто = по умолчанию)", YfeeLook.getColor(it.id), "#e0192b", value -> {
                String v = value == null ? "" : value.trim();
                if (!v.isEmpty() && YfeeLook.parse(v, 0) == 0) {
                    return;
                }
                YfeeLook.setColor(it.id, v);
                YfeeLook.refresh();
                adapter.notifyDataSetChanged();
            });
        } else if (row == rowSeconds) {
            YfeeLook.setBool("time_seconds", !YfeeLook.getBool("time_seconds", false));
            adapter.notifyDataSetChanged();
        } else if (row == rowEditFull) {
            YfeeLook.setBool("edit_full", !YfeeLook.getBool("edit_full", false));
            adapter.notifyDataSetChanged();
        } else if (row == rowPatType) {
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Узор фона");
            b.setItems(org.telegram.ui.Components.YfeePattern.NAMES, (d, which) -> {
                YfeeLook.setInt("pat_type", which);
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
        } else if (row == rowPatScale) {
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Размер узора");
            b.setItems(org.telegram.ui.Components.YfeePattern.SCALES, (d, which) -> {
                YfeeLook.setInt("pat_scale", which);
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
        } else if (row == rowPatAlpha) {
            String[] names = {"3%", "6%", "9%", "14%", "20%", "30%", "45%"};
            final int[] vals = {3, 6, 9, 14, 20, 30, 45};
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Яркость узора");
            b.setItems(names, (d, which) -> {
                YfeeLook.setInt("pat_alpha", vals[which]);
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
        } else if (row == rowPatColor) {
            YfeeGhostSettingsActivity.askText(this, "Цвет узора (HEX, пусто = цвет акцента)", YfeeLook.patternColorHex(), "#e0192b", value -> {
                YfeeLook.setPatternColor(value);
                adapter.notifyDataSetChanged();
            });
        } else if (row == rowPatAnim) {
            YfeeLook.setBool("pat_anim", !YfeeLook.getBool("pat_anim", false));
            adapter.notifyDataSetChanged();
        } else if (row == rowPatChat) {
            YfeeLook.setBool("pat_chat", !YfeeLook.getBool("pat_chat", false));
            adapter.notifyDataSetChanged();
        } else if (row == rowRadius) {
            String[] names = new String[RADII.length];
            for (int i = 0; i < RADII.length; i++) {
                names[i] = RADII[i] + (RADII[i] == 17 ? " (по умолчанию)" : "");
            }
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Скругление сообщений");
            b.setItems(names, (d, which) -> {
                SharedConfig.bubbleRadius = RADII[which];
                SharedPreferences.Editor e = MessagesController.getGlobalMainSettings().edit();
                e.putInt("bubbleRadius", RADII[which]);
                e.apply();
                YfeeLook.refresh();
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        private ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return count;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int t = holder.getItemViewType();
            return t == T_CHECK || t == T_VALUE;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == T_HEADER) {
                view = new HeaderCell(context);
            } else if (viewType == T_CHECK) {
                view = new TextCheckCell(context);
            } else if (viewType == T_VALUE) {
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
            if (type == T_HEADER) {
                ((HeaderCell) holder.itemView).setText(position == 0 ? "Наборы" : position == rowColorsHeader ? "Цвета элементов" : position == rowPatHeader ? "Узоры" : "Прочее");
            } else if (type == T_CHECK) {
                TextCheckCell c = (TextCheckCell) holder.itemView;
                if (position == rowPatAnim) {
                    c.setTextAndCheck("Плывущий узор (анимация, чуть больше батареи)", YfeeLook.getBool("pat_anim", false), true);
                } else if (position == rowPatChat) {
                    c.setTextAndCheck("Узор и в переписке (поверх сообщений)", YfeeLook.getBool("pat_chat", false), true);
                } else if (position == rowSeconds) {
                    c.setTextAndCheck("Секунды во времени сообщений", YfeeLook.getBool("time_seconds", false), true);
                } else {
                    c.setTextAndCheck("Полная дата и время правки", YfeeLook.getBool("edit_full", false), true);
                }
            } else if (type == T_VALUE) {
                TextSettingsCell c = (TextSettingsCell) holder.itemView;
                if (position == rowPreset) {
                    c.setTextAndValue("Применить готовый набор", "", true);
                } else if (position == rowReset) {
                    c.setTextAndValue("Сбросить все цвета", "", true);
                } else if (position == rowPatType) {
                    c.setTextAndValue("Узор", org.telegram.ui.Components.YfeePattern.NAMES[Math.floorMod(YfeeLook.patternType(), org.telegram.ui.Components.YfeePattern.NAMES.length)], true);
                } else if (position == rowPatScale) {
                    c.setTextAndValue("Размер узора", org.telegram.ui.Components.YfeePattern.SCALES[YfeeLook.patternScale()], true);
                } else if (position == rowPatAlpha) {
                    c.setTextAndValue("Яркость узора", YfeeLook.patternAlpha() + "%", true);
                } else if (position == rowPatColor) {
                    String pc = YfeeLook.patternColorHex();
                    c.setTextAndValue("Цвет узора", pc.isEmpty() ? "как акцент" : pc, true);
                } else if (position == rowRadius) {
                    c.setTextAndValue("Скругление сообщений", String.valueOf(SharedConfig.bubbleRadius), false);
                } else {
                    YfeeLook.Item it = YfeeLook.ITEMS[position - rowFirstColor];
                    String v = YfeeLook.getColor(it.id);
                    c.setTextAndValue(it.title, v.isEmpty() ? "по умолчанию" : v, true);
                }
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText("Каждый элемент можно перекрасить своим HEX-цветом. Цвета применяются поверх любой темы и сохраняются. Сервер отдаёт время сообщений с точностью до секунды, поэтому миллисекунды доступны только для событий, записанных на этом телефоне (архив удалённых и изменённых). Разработчик: @yfeeeee");
            }
        }

        @Override
        public int getItemViewType(int p) {
            if (p == 0 || p == rowColorsHeader || p == rowMiscHeader || p == rowPatHeader) return T_HEADER;
            if (p == rowSeconds || p == rowEditFull || p == rowPatChat || p == rowPatAnim) return T_CHECK;
            if (p == rowInfo) return T_INFO;
            return T_VALUE;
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
