/*
 * Настройки режима призрака. Разработчик: @yfeeeee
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
import org.telegram.messenger.YfeeGhost;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

public class YfeeGhostSettingsActivity extends BaseFragment {
    private static final int TYPE_HEADER = 0, TYPE_CHECK = 1, TYPE_VALUE = 2, TYPE_INFO = 3;

    private static final int ROW_HEADER = 0;
    private static final int ROW_MASTER = 1;
    private static final int ROW_READ = 2;
    private static final int ROW_TYPING = 3;
    private static final int ROW_CONTENTS = 4;
    private static final int ROW_ONLINE = 5;
    private static final int ROW_PROFILE = 6;
    private static final int ROW_INFO = 7;
    private static final int ROW_COUNT = 8;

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
        simpleActionBar.setTitle("Режим призрака");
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

    private static int kindOf(int row) {
        switch (row) {
            case ROW_READ: return YfeeGhost.READ;
            case ROW_TYPING: return YfeeGhost.TYPING;
            case ROW_CONTENTS: return YfeeGhost.CONTENTS;
            case ROW_ONLINE: return YfeeGhost.ONLINE;
            default: return -1;
        }
    }

    private void onRowClicked(int position) {
        if (position == ROW_MASTER) {
            YfeeGhost.setEnabled(!YfeeGhost.isEnabled());
            adapter.notifyDataSetChanged();
        } else if (kindOf(position) >= 0) {
            int k = kindOf(position);
            YfeeGhost.setDefault(k, !YfeeGhost.getDefault(k));
            adapter.notifyItemChanged(position);
        } else if (position == ROW_PROFILE) {
            if (getParentActivity() == null) {
                return;
            }
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle("Профиль");
            builder.setItems(new CharSequence[]{"Ночь (скрыть всё)", "Обычный (ничего не скрывать)"}, (dialog, index) -> {
                YfeeGhost.applyProfile(index == 0 ? "night" : "normal");
                adapter.notifyDataSetChanged();
            });
            showDialog(builder.create());
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        private ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return ROW_COUNT;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int p = holder.getAdapterPosition();
            return p != ROW_HEADER && p != ROW_INFO;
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
                ((HeaderCell) holder.itemView).setText("Призрак");
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == ROW_MASTER) {
                    cell.setTextAndCheck("Режим призрака", YfeeGhost.isEnabled(), true);
                } else {
                    String[] names = {"Не отмечать «прочитано»", "Не показывать «печатает»", "Не отмечать голосовые и кружки", "Скрывать «в сети»"};
                    int k = kindOf(position);
                    cell.setTextAndCheck(names[k], YfeeGhost.getDefault(k), position != ROW_ONLINE);
                }
            } else if (type == TYPE_VALUE) {
                ((TextSettingsCell) holder.itemView).setTextAndValue("Профиль настроек", YfeeGhost.isEnabled() ? "включён" : "выключен", false);
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText("Общие правила работают при включённом режиме. Исключения для конкретного чата: меню чата (три точки) → «Призрак в этом чате». Они действуют всегда. «Был в сети» собеседник видит только когда вы пишете ему, это ограничение сервера.");
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == ROW_HEADER) return TYPE_HEADER;
            if (position == ROW_PROFILE) return TYPE_VALUE;
            if (position == ROW_INFO) return TYPE_INFO;
            return TYPE_CHECK;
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
