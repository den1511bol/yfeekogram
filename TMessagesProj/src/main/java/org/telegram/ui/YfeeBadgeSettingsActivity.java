/*
 * Настройки значков Yfeekogram. Разработчик: @yfeeeee
 */
package org.telegram.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.YfeeBadges;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

public class YfeeBadgeSettingsActivity extends BaseFragment {
    private static final int TYPE_HEADER = 0, TYPE_CHECK = 1, TYPE_VALUE = 2, TYPE_INFO = 3;
    private static final int R_HEADER = 0, R_ENABLED = 1, R_ANIM = 2, R_NUMBER = 3, R_MY = 4, R_SHOW = 5, R_INFO = 6, R_COUNT = 7;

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
        simpleActionBar.setTitle("Значки Yfeekogram");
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

    private long myId() {
        return UserConfig.getInstance(currentAccount).getClientUserId();
    }

    private void onRowClicked(int row) {
        Context ctx = getParentActivity();
        if (ctx == null) {
            return;
        }
        if (row == R_ENABLED) {
            YfeeBadges.setEnabled(!YfeeBadges.isEnabled());
        } else if (row == R_ANIM) {
            YfeeBadges.setAnimate(!YfeeBadges.animate());
        } else if (row == R_NUMBER) {
            YfeeBadges.setShowNumber(!YfeeBadges.showNumber());
        } else if (row == R_SHOW) {
            int n = YfeeBadges.numberOf(myId());
            if (n > 0) {
                org.telegram.ui.Components.YfeeBadgeSheet.show(this, n, true);
            } else {
                Toast.makeText(ctx, "У вас пока нет значка", Toast.LENGTH_SHORT).show();
            }
        } else if (row == R_MY) {
            try {
                ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("id", String.valueOf(myId())));
                    Toast.makeText(ctx, "Id скопирован", Toast.LENGTH_SHORT).show();
                }
            } catch (Throwable ignore) {
            }
        }
        adapter.notifyDataSetChanged();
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
                ((HeaderCell) holder.itemView).setText("Значки");
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == R_ENABLED) {
                    cell.setTextAndCheck("Показывать значки рядом с ником", YfeeBadges.isEnabled(), true);
                } else if (position == R_ANIM) {
                    cell.setTextAndCheck("Анимация молнии и свечения", YfeeBadges.animate(), true);
                } else {
                    cell.setTextAndCheck("Показывать порядковый номер", YfeeBadges.showNumber(), true);
                }
            } else if (type == TYPE_VALUE && position == R_SHOW) {
                ((TextSettingsCell) holder.itemView).setTextAndValue("Показать мой значок", "окно значка", true);
            } else if (type == TYPE_VALUE) {
                int n = YfeeBadges.numberOf(myId());
                ((TextSettingsCell) holder.itemView).setTextAndValue("Мой id (нажми, чтобы скопировать)", myId() + (n > 0 ? "  ·  мой значок #" + String.format("%03d", n) : ""), false);
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText("Значок выдаёт только разработчик @yfeeeee: каждая запись подписана его ключом, подделать номер нельзя. Чтобы получить значок, отправь ему свой id.");
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == R_HEADER) return TYPE_HEADER;
            if (position == R_INFO) return TYPE_INFO;
            if (position == R_MY || position == R_SHOW) return TYPE_VALUE;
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
