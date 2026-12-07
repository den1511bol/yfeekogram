/*
 * Настройки режима призрака. Разработчик: @yfeeeee
 */
package org.telegram.ui;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.util.ArrayList;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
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

    private static final int R_HEADER = 0, R_MASTER = 1, R_READ = 2, R_TYPING = 3, R_CONTENTS = 4, R_ONLINE = 5,
            R_PROFILE = 6, R_INFO = 7, R_GROUPS_HEADER = 8, R_GROUP = 9, R_ADD_GROUP = 10, R_GROUPS_INFO = 11;

    private static final String[] KIND_NAMES = {"Прочитано", "Печатает", "Голосовые и кружки"};
    private static final int[] KINDS = {YfeeGhost.READ, YfeeGhost.TYPING, YfeeGhost.CONTENTS};

    private final ArrayList<int[]> rows = new ArrayList<>(); // {тип строки, индекс группы}
    private java.util.List<YfeeGhost.Group> groups = new ArrayList<>();
    private RecyclerListView listView;
    private ListAdapter adapter;

    private void rebuild() {
        groups = YfeeGhost.getGroups();
        rows.clear();
        for (int r : new int[]{R_HEADER, R_MASTER, R_READ, R_TYPING, R_CONTENTS, R_ONLINE, R_PROFILE, R_INFO, R_GROUPS_HEADER}) {
            rows.add(new int[]{r, -1});
        }
        for (int i = 0; i < groups.size(); i++) {
            rows.add(new int[]{R_GROUP, i});
        }
        rows.add(new int[]{R_ADD_GROUP, -1});
        rows.add(new int[]{R_GROUPS_INFO, -1});
    }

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
        rebuild();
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

    private void refresh() {
        rebuild();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private static int kindOf(int row) {
        switch (row) {
            case R_READ: return YfeeGhost.READ;
            case R_TYPING: return YfeeGhost.TYPING;
            case R_CONTENTS: return YfeeGhost.CONTENTS;
            case R_ONLINE: return YfeeGhost.ONLINE;
            default: return -1;
        }
    }

    private void onRowClicked(int position) {
        if (position < 0 || position >= rows.size()) {
            return;
        }
        int type = rows.get(position)[0];
        int gi = rows.get(position)[1];
        if (type == R_MASTER) {
            YfeeGhost.setEnabled(!YfeeGhost.isEnabled());
            refresh();
        } else if (kindOf(type) >= 0) {
            int k = kindOf(type);
            YfeeGhost.setDefault(k, !YfeeGhost.getDefault(k));
            adapter.notifyItemChanged(position);
        } else if (type == R_PROFILE) {
            if (getParentActivity() == null) {
                return;
            }
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle("Профиль");
            builder.setItems(new CharSequence[]{"Ночь (скрыть всё)", "Обычный (ничего не скрывать)"}, (dialog, index) -> {
                YfeeGhost.applyProfile(index == 0 ? "night" : "normal");
                refresh();
            });
            showDialog(builder.create());
        } else if (type == R_ADD_GROUP) {
            askName("Новая группа", "", name -> {
                YfeeGhost.createGroup(name);
                refresh();
            });
        } else if (type == R_GROUP && gi >= 0 && gi < groups.size()) {
            showGroupDialog(groups.get(gi).id);
        }
    }

    private void showGroupDialog(String gid) {
        if (getParentActivity() == null) {
            return;
        }
        String title = "Группа";
        for (YfeeGhost.Group g : YfeeGhost.getGroups()) {
            if (g.id.equals(gid)) {
                title = g.name;
            }
        }
        final CharSequence[] items = new CharSequence[KINDS.length + 2];
        items[0] = "Переименовать";
        for (int i = 0; i < KINDS.length; i++) {
            items[i + 1] = KIND_NAMES[i] + ": " + stateName(YfeeGhost.getGroupRule(gid, KINDS[i]));
        }
        items[KINDS.length + 1] = "Удалить группу";
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(title);
        final String fTitle = title;
        builder.setItems(items, (dialog, which) -> {
            if (which == 0) {
                askName("Название группы", fTitle, name -> {
                    YfeeGhost.renameGroup(gid, name);
                    refresh();
                    showGroupDialog(gid);
                });
            } else if (which == KINDS.length + 1) {
                YfeeGhost.deleteGroup(gid);
                refresh();
            } else {
                int k = KINDS[which - 1];
                YfeeGhost.setGroupRule(gid, k, (YfeeGhost.getGroupRule(gid, k) + 1) % 3);
                refresh();
                showGroupDialog(gid);
            }
        });
        builder.setNegativeButton("Готово", null);
        showDialog(builder.create());
    }

    static String stateName(int mode) {
        return mode == YfeeGhost.HIDE ? "скрывать" : mode == YfeeGhost.SHOW ? "показывать" : "как в общих";
    }

    /** Окно ввода названия. Разработчик: @yfeeeee */
    public static void askName(BaseFragment fragment, String title, String initial, Utilities.Callback<String> callback) {
        askText(fragment, title, initial, "Название", callback);
    }

    public static void askText(BaseFragment fragment, String title, String initial, String hint, Utilities.Callback<String> callback) {
        if (fragment == null || fragment.getParentActivity() == null) {
            return;
        }
        Context ctx = fragment.getParentActivity();
        EditText edit = new EditText(ctx);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        edit.setSingleLine(true);
        edit.setText(initial);
        edit.setSelection(edit.getText().length());
        edit.setHint(hint);
        FrameLayout box = new FrameLayout(ctx);
        box.setPadding(AndroidUtilities.dp(22), AndroidUtilities.dp(8), AndroidUtilities.dp(22), 0);
        box.addView(edit, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle(title);
        builder.setView(box);
        builder.setPositiveButton("Готово", (d, w) -> {
            String name = edit.getText().toString().trim();
            callback.run(name.length() > 40 ? name.substring(0, 40) : name);
        });
        builder.setNegativeButton("Отмена", null);
        fragment.showDialog(builder.create());
    }

    private void askName(String title, String initial, Utilities.Callback<String> callback) {
        askName(this, title, initial, callback);
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        private ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int p = holder.getAdapterPosition();
            if (p < 0 || p >= rows.size()) {
                return false;
            }
            int t = rows.get(p)[0];
            return t != R_HEADER && t != R_INFO && t != R_GROUPS_HEADER && t != R_GROUPS_INFO;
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
            if (position < 0 || position >= rows.size()) {
                return;
            }
            int row = rows.get(position)[0];
            int gi = rows.get(position)[1];
            int type = holder.getItemViewType();
            if (type == TYPE_HEADER) {
                ((HeaderCell) holder.itemView).setText(row == R_GROUPS_HEADER ? "Мои группы" : "Призрак");
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (row == R_MASTER) {
                    cell.setTextAndCheck("Режим призрака", YfeeGhost.isEnabled(), true);
                } else {
                    String[] names = {"Не отмечать «прочитано»", "Не показывать «печатает»", "Не отмечать голосовые и кружки", "Скрывать «в сети»"};
                    int k = kindOf(row);
                    cell.setTextAndCheck(names[k], YfeeGhost.getDefault(k), row != R_ONLINE);
                }
            } else if (type == TYPE_VALUE) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                if (row == R_PROFILE) {
                    cell.setTextAndValue("Профиль настроек", YfeeGhost.isEnabled() ? "включён" : "выключен", true);
                } else if (row == R_GROUP && gi >= 0 && gi < groups.size()) {
                    YfeeGhost.Group g = groups.get(gi);
                    cell.setTextAndValue(g.name, YfeeGhost.membersCount(g.id) + " чат.", true);
                } else {
                    cell.setTextAndValue("＋ Создать группу", "", false);
                }
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText(row == R_GROUPS_INFO
                        ? "Название группы задаёшь ты. Чат добавляется в группу в меню чата (три точки) → «Призрак в этом чате». Порядок правил: исключение чата, затем правило группы, затем общие."
                        : "Общие правила работают при включённом режиме. Исключения чата и правила групп действуют всегда. «Был в сети» собеседник видит только когда вы пишете ему, это ограничение сервера.");
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position < 0 || position >= rows.size()) {
                return TYPE_INFO;
            }
            int r = rows.get(position)[0];
            if (r == R_HEADER || r == R_GROUPS_HEADER) return TYPE_HEADER;
            if (r == R_PROFILE || r == R_GROUP || r == R_ADD_GROUP) return TYPE_VALUE;
            if (r == R_INFO || r == R_GROUPS_INFO) return TYPE_INFO;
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
