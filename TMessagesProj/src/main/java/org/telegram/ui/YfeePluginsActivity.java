/*
 * Дополнительные настройки клиента: режим плагинов, включение каждого плагина, резервная копия.
 * Разработчик: @yfeeeee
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
import org.telegram.messenger.YfeeGhost;
import org.telegram.messenger.YfeePlugins;
import org.telegram.messenger.YfeeSaved;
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

public class YfeePluginsActivity extends BaseFragment {
    private static final int TYPE_HEADER = 0, TYPE_CHECK = 1, TYPE_VALUE = 2, TYPE_INFO = 3;

    private static final int R_HEADER = 0, R_MASTER = 1, R_INFO = 2, R_LIST_HEADER = 3, R_BRICK = 4, R_GHOST = 5,
            R_SAVED = 6, R_BACKUP_HEADER = 7, R_EXPORT = 8, R_IMPORT = 9, R_BACKUP_INFO = 10, R_PY_HEADER = 11, R_PY_INSTALL = 12, R_PY_FIRST = 13;

    private java.util.ArrayList<java.io.File> pyFiles = new java.util.ArrayList<>();

    private int pyInfoRow() {
        return R_PY_FIRST + pyFiles.size();
    }

    private void refreshPy() {
        pyFiles = org.telegram.messenger.YfeePyHost.files();
    }

    private static final int REQ_PICK_PY = 7701;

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
        simpleActionBar.setTitle("Дополнительные настройки клиента");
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
        refreshPy();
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
        refreshPy();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void pluginDialog(String title, boolean enabled, Runnable toggle, BaseFragment settings) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(title);
        b.setItems(new CharSequence[]{enabled ? "Выключить" : "Включить", "Настройки"}, (d, which) -> {
            if (which == 0) {
                toggle.run();
                adapter.notifyDataSetChanged();
            } else {
                presentFragment(settings);
            }
        });
        showDialog(b.create());
    }

    private void onRowClicked(int row) {
        Context ctx = getParentActivity();
        if (ctx == null) {
            return;
        }
        switch (row) {
            case R_MASTER:
                YfeePlugins.setMaster(!YfeePlugins.master());
                adapter.notifyDataSetChanged();
                break;
            case R_BRICK:
                pluginDialog("Кирпичный набор", YfeeBrickTyping.isEnabled(), () -> YfeeBrickTyping.setEnabled(!YfeeBrickTyping.isEnabled()), new YfeeBrickSettingsActivity());
                break;
            case R_GHOST:
                pluginDialog("Режим призрака", YfeeGhost.isEnabled(), () -> YfeeGhost.setEnabled(!YfeeGhost.isEnabled()), new YfeeGhostSettingsActivity());
                break;
            case R_SAVED:
                pluginDialog("Архив сообщений", YfeeSaved.isEnabled(), () -> YfeeSaved.setEnabled(!YfeeSaved.isEnabled()), new YfeeSavedActivity());
                break;
            case R_EXPORT: {
                String json = YfeePlugins.exportBackup();
                if (json == null) {
                    Toast.makeText(ctx, "Не удалось создать копию", Toast.LENGTH_SHORT).show();
                    break;
                }
                try {
                    ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("yfeekogram-backup", json));
                    }
                    Toast.makeText(ctx, "Копия скопирована в буфер обмена. Вставь её в заметки или Избранное.", Toast.LENGTH_LONG).show();
                } catch (Throwable t) {
                    Toast.makeText(ctx, "Не удалось скопировать", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            case R_IMPORT: {
                String text = "";
                try {
                    ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                        CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(ctx);
                        text = cs == null ? "" : cs.toString();
                    }
                } catch (Throwable ignore) {
                }
                int n = YfeePlugins.importBackup(text);
                Toast.makeText(ctx, n < 0 ? "В буфере нет резервной копии Yfeekogram" : "Восстановлено значений: " + n + ". Перезапусти приложение.", Toast.LENGTH_LONG).show();
                adapter.notifyDataSetChanged();
                break;
            }
            case R_PY_INSTALL: {
                if (!org.telegram.messenger.YfeePyHost.available()) {
                    Toast.makeText(ctx, "В этой сборке нет Python", Toast.LENGTH_LONG).show();
                    break;
                }
                try {
                    android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    startActivityForResult(i, REQ_PICK_PY);
                } catch (Throwable t) {
                    Toast.makeText(ctx, "Не удалось открыть выбор файла", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            default:
                if (row >= R_PY_FIRST && row < pyInfoRow()) {
                    pyPluginDialog(pyFiles.get(row - R_PY_FIRST));
                }
                break;
        }
    }

    private void pyPluginDialog(java.io.File f) {
        if (getParentActivity() == null) {
            return;
        }
        boolean on = org.telegram.messenger.YfeePyHost.isEnabled(f);
        String err = org.telegram.messenger.YfeePyHost.lastError(f);
        java.util.ArrayList<CharSequence> items = new java.util.ArrayList<>();
        items.add(on ? "Выключить" : "Включить");
        items.add("Удалить");
        if (err != null && !err.isEmpty()) {
            items.add("Показать ошибку");
        }
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(f.getName());
        b.setItems(items.toArray(new CharSequence[0]), (d, which) -> {
            if (which == 0) {
                org.telegram.messenger.YfeePyHost.setEnabled(f, !on);
            } else if (which == 1) {
                org.telegram.messenger.YfeePyHost.remove(f);
            } else {
                AlertDialog.Builder e = new AlertDialog.Builder(getParentActivity());
                e.setTitle("Ошибка плагина");
                e.setMessage(err);
                e.setPositiveButton("OK", null);
                showDialog(e.create());
                return;
            }
            refreshPy();
            adapter.notifyDataSetChanged();
        });
        showDialog(b.create());
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, android.content.Intent data) {
        if (requestCode != REQ_PICK_PY || resultCode != android.app.Activity.RESULT_OK || data == null || data.getData() == null || getParentActivity() == null) {
            return;
        }
        final Context ctx = getParentActivity();
        final android.net.Uri uri = data.getData();
        new Thread(() -> {
            String name = "plugin.py", err;
            try (android.database.Cursor c = ctx.getContentResolver().query(uri, null, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (i >= 0) {
                        name = c.getString(i);
                    }
                }
            } catch (Throwable ignore) {
            }
            try (java.io.InputStream in = ctx.getContentResolver().openInputStream(uri)) {
                err = org.telegram.messenger.YfeePyHost.install(in, name);
            } catch (Throwable t) {
                err = String.valueOf(t);
            }
            final String fe = err == null ? "" : err;
            org.telegram.messenger.AndroidUtilities.runOnUIThread(() -> {
                refreshPy();
                adapter.notifyDataSetChanged();
                Toast.makeText(ctx, fe.isEmpty() ? "Плагин установлен" : "Ошибка: " + fe, Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        private ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return pyInfoRow() + 1;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int p = holder.getAdapterPosition();
            return p != R_HEADER && p != R_INFO && p != R_LIST_HEADER && p != R_BACKUP_HEADER && p != R_BACKUP_INFO && p != R_PY_HEADER && p != pyInfoRow();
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

        private String state(boolean on) {
            return YfeePlugins.master() ? (on ? "включён" : "выключен") : "выключен (общий режим выкл.)";
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int type = holder.getItemViewType();
            if (type == TYPE_HEADER) {
                ((HeaderCell) holder.itemView).setText(position == R_HEADER ? "Режим плагинов" : position == R_LIST_HEADER ? "Плагины" : position == R_PY_HEADER ? "Свои плагины (Python)" : "Резервная копия");
            } else if (type == TYPE_CHECK) {
                ((TextCheckCell) holder.itemView).setTextAndCheck("Плагины включены", YfeePlugins.master(), true);
            } else if (type == TYPE_VALUE) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                switch (position) {
                    case R_BRICK:
                        cell.setTextAndValue("Кирпичный набор", state(YfeeBrickTyping.isEnabled()), true);
                        break;
                    case R_GHOST:
                        cell.setTextAndValue("Режим призрака", state(YfeeGhost.isEnabled()), true);
                        break;
                    case R_SAVED:
                        cell.setTextAndValue("Архив сообщений", state(YfeeSaved.isEnabled()), true);
                        break;
                    case R_EXPORT:
                        cell.setTextAndValue("Скопировать резервную копию настроек", "", true);
                        break;
                    case R_IMPORT:
                        cell.setTextAndValue("Восстановить из буфера обмена", "", false);
                        break;
                    case R_PY_INSTALL:
                        cell.setTextAndValue("Установить плагин из файла .py", "", pyFiles.size() > 0);
                        break;
                    default: {
                        java.io.File f = pyFiles.get(position - R_PY_FIRST);
                        String[] t = org.telegram.messenger.YfeePyHost.title(f).split("\\|", -1);
                        cell.setTextAndValue(t[0], org.telegram.messenger.YfeePyHost.isEnabled(f) ? "включён" : "выключен", position < pyInfoRow() - 1);
                        break;
                    }
                }
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText(position == pyInfoRow()
                        ? "Плагин — файл .py с классом на основе yfee_host.Plugin и строкой PLUGIN = Класс. Команды: точка и имя в чате (.hello). Устанавливай только плагины, которым доверяешь: они выполняются с доступом приложения. Пример и API: https://github.com/den1511bol/yfeekogram/tree/ccr-51f3a556-92ho6k/plugins"
                        : position == R_INFO
                        ? "Общий переключатель выключает все плагины разом. У каждого плагина свои настройки: нажми на него. Скрипты и сторонние плагины появятся позже."
                        : "Копия содержит настройки призрака, групп, плагинов и клавиатуры одной строкой. Сообщения архива в неё не входят. Разработчик: @yfeeeee");
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == R_HEADER || position == R_LIST_HEADER || position == R_BACKUP_HEADER || position == R_PY_HEADER) return TYPE_HEADER;
            if (position == R_MASTER) return TYPE_CHECK;
            if (position == R_INFO || position == R_BACKUP_INFO || position == pyInfoRow()) return TYPE_INFO;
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
