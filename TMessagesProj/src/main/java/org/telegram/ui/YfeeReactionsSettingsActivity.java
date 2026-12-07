/*
 * Избранные реакции. Разработчик: @yfeeeee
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
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.YfeeReactions;

public class YfeeReactionsSettingsActivity extends BaseFragment {
    private static final int TYPE_HEADER = 0, TYPE_CHECK = 1, TYPE_VALUE = 2, TYPE_INFO = 3;
    private static final int R_HEADER = 0, R_ENABLED = 1, R_LIST = 2, R_INFO = 3, R_COUNT = 4;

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
        simpleActionBar.setTitle("Избранные реакции");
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
        listView.setOnItemClickListener((view, position) -> {
            if (position == R_ENABLED) {
                YfeeReactions.setEnabled(!YfeeReactions.isEnabled());
                adapter.notifyDataSetChanged();
            } else if (position == R_LIST) {
                YfeeGhostSettingsActivity.askText(this, "Избранные эмодзи", YfeeReactions.favoritesText(), "👍 ❤️ 🔥 или animated_123", value -> {
                    YfeeReactions.setFavoritesFromText(value);
                    adapter.notifyDataSetChanged();
                });
            }
        });
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView;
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
                ((HeaderCell) holder.itemView).setText("Избранные реакции");
            } else if (type == TYPE_CHECK) {
                ((TextCheckCell) holder.itemView).setTextAndCheck("Закрепить избранные в списке реакций", YfeeReactions.isEnabled(), true);
            } else if (type == TYPE_VALUE) {
                String v = YfeeReactions.favoritesText();
                ((TextSettingsCell) holder.itemView).setTextAndValue("Мои эмодзи", v.isEmpty() ? "не выбраны" : v, false);
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText("Эти эмодзи всегда идут первыми в списке реакций там, где разрешены любые реакции (личные чаты и группы со всеми реакциями). Вставь обычные эмодзи или премиум по id в виде animated_123456. Для премиум-реакций нужен Telegram Premium. Разработчик: @yfeeeee");
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == R_HEADER) return TYPE_HEADER;
            if (position == R_ENABLED) return TYPE_CHECK;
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
