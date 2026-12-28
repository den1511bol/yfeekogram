/*
 * Удалённые и изменённые сообщения (локальный архив). Разработчик: @yfeeeee
 */
package org.telegram.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.YfeeLook;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.YfeeSaved;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.List;

public class YfeeSavedActivity extends BaseFragment {
    private static final int TYPE_HEADER = 0, TYPE_CHECK = 1, TYPE_VALUE = 2, TYPE_INFO = 3, TYPE_ITEM = 4;

    private static final int R_HEADER = 0, R_ENABLED = 1, R_MEDIA = 2, R_LIMIT = 3, R_DEL_ALL = 4, R_DEL_SAVE = 5,
            R_FILTER = 6, R_SEARCH = 7, R_EXPORT = 8, R_IMPORT = 9, R_CLEAR = 10, R_INFO = 11, R_KEEP = 12,
            R_LIST_HEADER = 13, R_FIXED = 14;

    private static final int REQ_EXPORT = 4811, REQ_IMPORT = 4812;

    private static final String[] FILTERS = {"Удалённые и изменённые", "Только удалённые", "Только изменённые"};
    private static final int[] LIMITS = {10, 50, 200, 1000};

    private final long dialogId; // 0 = все чаты
    private int mode = 0;
    private String search = "";
    private List<YfeeSaved.Item> items = new ArrayList<>();
    private RecyclerListView listView;
    private ListAdapter adapter;

    public YfeeSavedActivity() {
        this(0);
    }

    public YfeeSavedActivity(long dialogId) {
        this.dialogId = dialogId;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(dialogId != 0 ? "Удалённые в этом чате" : "Удалённые и изменённые");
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
        reload();
        return fragmentView;
    }

    private void reload() {
        final int acc = currentAccount;
        final String q = search;
        final int m = mode;
        Utilities.globalQueue.postRunnable(() -> {
            List<YfeeSaved.Item> res = YfeeSaved.query(acc, q, dialogId, m, 300);
            AndroidUtilities.runOnUIThread(() -> {
                items = res;
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            });
        });
    }

    private String nameOf(long id) {
        try {
            MessagesController mc = MessagesController.getInstance(currentAccount);
            if (id > 0) {
                TLRPC.User u = mc.getUser(id);
                if (u != null) {
                    return UserObject.getUserName(u);
                }
            } else {
                TLRPC.Chat c = mc.getChat(-id);
                if (c != null) {
                    return c.title;
                }
            }
        } catch (Throwable ignore) {
        }
        return "id " + id;
    }

    private String date(int ts) {
        return YfeeLook.full(ts * 1000L, false);
    }

    private void onRowClicked(int position) {
        if (position == R_ENABLED) {
            YfeeSaved.setEnabled(!YfeeSaved.isEnabled());
            adapter.notifyDataSetChanged();
        } else if (position == R_KEEP) {
            YfeeSaved.setKeepInChat(!YfeeSaved.keepInChat());
            adapter.notifyDataSetChanged();
        } else if (position == R_MEDIA) {
            YfeeSaved.setKeepMedia(!YfeeSaved.keepMedia());
            adapter.notifyDataSetChanged();
        } else if (position == R_DEL_ALL) {
            YfeeSaved.setDeleteForAllDefault(!YfeeSaved.deleteForAllDefault());
            adapter.notifyDataSetChanged();
        } else if (position == R_DEL_SAVE) {
            YfeeSaved.setDefaultSaveOnDelete(!YfeeSaved.defaultSaveOnDelete());
            adapter.notifyDataSetChanged();
        } else if (position == R_LIMIT) {
            if (getParentActivity() == null) {
                return;
            }
            String[] names = new String[LIMITS.length];
            for (int i = 0; i < LIMITS.length; i++) {
                names[i] = LIMITS[i] + " МБ";
            }
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Размер файла для сохранения");
            b.setItems(names, (d, which) -> {
                YfeeSaved.setMediaLimitMb(LIMITS[which]);
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
        } else if (position == R_FILTER) {
            mode = (mode + 1) % 3;
            adapter.notifyDataSetChanged();
            reload();
        } else if (position == R_SEARCH) {
            YfeeGhostSettingsActivity.askText(this, "Поиск в архиве", search, "Слово или фраза", value -> {
                search = value == null ? "" : value;
                adapter.notifyDataSetChanged();
                reload();
            });
        } else if (position == R_EXPORT) {
            // @yfeeeee: архив файлом — перелогин/переустановка его не стирают
            try {
                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                i.setType("application/octet-stream");
                i.putExtra(android.content.Intent.EXTRA_TITLE, "yfeekogram-deleted-archive.db");
                startActivityForResult(i, REQ_EXPORT);
            } catch (Throwable t) {
                android.widget.Toast.makeText(getParentActivity(), "Не удалось открыть сохранение файла", android.widget.Toast.LENGTH_SHORT).show();
            }
        } else if (position == R_IMPORT) {
            try {
                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                startActivityForResult(i, REQ_IMPORT);
            } catch (Throwable t) {
                android.widget.Toast.makeText(getParentActivity(), "Не удалось открыть выбор файла", android.widget.Toast.LENGTH_SHORT).show();
            }
        } else if (position == R_CLEAR) {
            if (getParentActivity() == null) {
                return;
            }
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Очистить архив?");
            b.setMessage("Все сохранённые копии сообщений и файлов этого аккаунта будут удалены с телефона.");
            b.setPositiveButton("Очистить", (d, w) -> {
                YfeeSaved.clear(currentAccount);
                items = new ArrayList<>();
                adapter.notifyDataSetChanged();
            });
            b.setNegativeButton("Отмена", null);
            showDialog(b.create());
        } else if (position >= R_FIXED) {
            int i = position - R_FIXED;
            if (i >= 0 && i < items.size()) {
                showItem(items.get(i));
            }
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, android.content.Intent data) {
        if ((requestCode != REQ_EXPORT && requestCode != REQ_IMPORT)
                || resultCode != android.app.Activity.RESULT_OK || data == null || data.getData() == null
                || getParentActivity() == null) {
            return;
        }
        final Context ctx = getParentActivity();
        final android.net.Uri uri = data.getData();
        final int acc = currentAccount;
        Utilities.globalQueue.postRunnable(() -> {
            String msg;
            try {
                if (requestCode == REQ_EXPORT) {
                    boolean ok;
                    try (java.io.OutputStream out = ctx.getContentResolver().openOutputStream(uri, "wt")) {
                        ok = out != null && YfeeSaved.exportTo(acc, out);
                    }
                    msg = ok ? "Архив удалёнок сохранён в файл (без медиа-файлов)" : "Не удалось сохранить архив";
                } else {
                    int n;
                    try (java.io.InputStream in = ctx.getContentResolver().openInputStream(uri)) {
                        n = in == null ? -1 : YfeeSaved.importFrom(acc, in);
                    }
                    msg = n >= 0 ? "Архив импортирован, всего сообщений: " + n : "Не удалось импортировать: файл не похож на архив";
                }
            } catch (Throwable t) {
                msg = "Ошибка: " + t.getMessage();
            }
            final String text = msg;
            AndroidUtilities.runOnUIThread(() -> {
                android.widget.Toast.makeText(ctx, text, android.widget.Toast.LENGTH_LONG).show();
                reload();
            });
        });
    }

    private void showItem(YfeeSaved.Item it) {
        if (getParentActivity() == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(it.out ? "Вы" : nameOf(it.fromId != 0 ? it.fromId : it.uid)).append(" · ").append(date(it.date)).append('\n');
        if (it.deleted) {
            sb.append("Удалено: ").append(date(it.deletedAt)).append('\n');
        }
        sb.append('\n');
        if (it.kind != null) {
            sb.append('[').append(it.kind).append("]\n");
        }
        sb.append(it.text == null || it.text.isEmpty() ? "(без текста)" : it.text);
        List<YfeeSaved.Edit> edits = YfeeSaved.edits(currentAccount, it.uid, it.mid);
        if (!edits.isEmpty()) {
            sb.append("\n\nИстория правок:");
            for (YfeeSaved.Edit e : edits) {
                sb.append("\n— ").append(date(e.date)).append(":\n").append(e.oldText);
            }
        }
        if (it.mediaPath != null && !it.mediaPath.isEmpty()) {
            sb.append("\n\nФайл сохранён:\n").append(it.mediaPath);
        }
        final String full = sb.toString();
        final String text = it.text == null ? "" : it.text;
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(nameOf(it.uid));
        b.setMessage(full);
        b.setPositiveButton("Копировать текст", (d, w) -> {
            try {
                ClipboardManager cm = (ClipboardManager) getParentActivity().getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("text", text));
                }
            } catch (Throwable ignore) {
            }
        });
        b.setNegativeButton("Закрыть", null);
        showDialog(b.create());
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        private ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return R_FIXED + items.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int p = holder.getAdapterPosition();
            return p != R_HEADER && p != R_INFO && p != R_LIST_HEADER;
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
            } else if (viewType == TYPE_ITEM) {
                TextDetailSettingsCell c = new TextDetailSettingsCell(context);
                c.setMultilineDetail(true);
                view = c;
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
                ((HeaderCell) holder.itemView).setText(position == R_LIST_HEADER ? "Найдено: " + items.size() : "Архив сообщений");
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == R_ENABLED) {
                    cell.setTextAndCheck("Сохранять сообщения", YfeeSaved.isEnabled(), true);
                } else if (position == R_KEEP) {
                    cell.setTextAndCheck("Удалённые остаются в чате (полупрозрачные)", YfeeSaved.keepInChat(), true);
                } else if (position == R_DEL_ALL) {
                    cell.setTextAndCheck("При удалении: «удалить у собеседника» включено", YfeeSaved.deleteForAllDefault(), true);
                } else if (position == R_DEL_SAVE) {
                    cell.setTextAndCheck("При удалении: «сохранить у себя» включено", YfeeSaved.defaultSaveOnDelete(), true);
                } else {
                    cell.setTextAndCheck("Сохранять файлы удалённых", YfeeSaved.keepMedia(), true);
                }
            } else if (type == TYPE_VALUE) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                if (position == R_LIMIT) {
                    cell.setTextAndValue("Файлы до", YfeeSaved.mediaLimitMb() + " МБ", true);
                } else if (position == R_FILTER) {
                    cell.setTextAndValue("Показывать", FILTERS[mode], true);
                } else if (position == R_SEARCH) {
                    cell.setTextAndValue("Поиск", search.isEmpty() ? "нет" : search, true);
                } else if (position == R_EXPORT) {
                    cell.setTextAndValue("Экспорт архива в файл", YfeeSaved.count(currentAccount) + " сообщ.", true);
                } else if (position == R_IMPORT) {
                    cell.setTextAndValue("Импорт архива из файла", "слияние, без затирания", true);
                } else {
                    cell.setTextAndValue("Очистить архив", YfeeSaved.count(currentAccount) + " сообщ.", false);
                }
            } else if (type == TYPE_ITEM) {
                int i = position - R_FIXED;
                if (i < 0 || i >= items.size()) {
                    return;
                }
                YfeeSaved.Item it = items.get(i);
                String title = (it.deleted ? "🗑 " : "✎ ") + nameOf(it.uid);
                String body = (it.kind != null ? "[" + it.kind + "] " : "") + (it.text == null ? "" : it.text);
                if (it.editsCount > 0) {
                    body += "\n(правок: " + it.editsCount + ")";
                }
                ((TextDetailSettingsCell) holder.itemView).setTextAndValue(title, body, true);
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText("Копия каждого сообщения хранится только на этом телефоне. Удалённые собеседником сообщения не пропадают из архива, правки сохраняются со старым текстом. Файлы сохраняются, если они были скачаны до удаления. Разработчик: @yfeeeee");
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == R_HEADER || position == R_LIST_HEADER) return TYPE_HEADER;
            if (position == R_ENABLED || position == R_KEEP || position == R_MEDIA || position == R_DEL_ALL || position == R_DEL_SAVE) return TYPE_CHECK;
            if (position == R_INFO) return TYPE_INFO;
            if (position >= R_FIXED) return TYPE_ITEM;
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
