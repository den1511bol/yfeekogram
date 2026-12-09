/*
 * Экран «Скины пузырьков»: выбор готового скина, свои картинки в пузыри, установка пакета .yskin.
 * Разработчик: @yfeeeee
 */
package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.YfeeBubbleSkin;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.io.InputStream;
import java.util.ArrayList;

public class YfeeBubbleSkinActivity extends BaseFragment {
    private static final int T_HEADER = 0, T_VALUE = 1, T_INFO = 2;
    private static final int REQ_OUT = 7711, REQ_IN = 7712, REQ_PACK = 7713;

    private RecyclerListView listView;
    private ListAdapter adapter;
    private ArrayList<String[]> skins = new ArrayList<>();

    // строки: 0 заголовок «Скин», 1 «Выключен», 2.. скины, затем «Свои картинки»: заголовок, мой пузырь, чужой пузырь, прозрачность, сбросить; затем пакет и инфо
    private int rowOff() {
        return 1;
    }

    private int rowFirstSkin() {
        return 2;
    }

    private int rowCustomHeader() {
        return 2 + skins.size();
    }

    private int rowOutImg() {
        return rowCustomHeader() + 1;
    }

    private int rowInImg() {
        return rowCustomHeader() + 2;
    }

    private int rowAlpha() {
        return rowCustomHeader() + 3;
    }

    private int rowClear() {
        return rowCustomHeader() + 4;
    }

    private int rowPackHeader() {
        return rowCustomHeader() + 5;
    }

    private int rowPack() {
        return rowCustomHeader() + 6;
    }

    private int rowInfo() {
        return rowCustomHeader() + 7;
    }

    private void refresh() {
        skins = YfeeBubbleSkin.list();
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        refresh();
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle("Скины пузырьков");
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

    private void pickImage(int req) {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType(req == REQ_PACK ? "*/*" : "image/*");
            startActivityForResult(i, req);
        } catch (Throwable t) {
            Toast.makeText(getParentActivity(), "Не удалось открыть выбор файла", Toast.LENGTH_SHORT).show();
        }
    }

    private void onRowClicked(int row) {
        Context ctx = getParentActivity();
        if (ctx == null) {
            return;
        }
        if (row == rowOff()) {
            YfeeBubbleSkin.select("");
        } else if (row >= rowFirstSkin() && row < rowCustomHeader()) {
            final String id = skins.get(row - rowFirstSkin())[0];
            if (YfeeBubbleSkin.selectedId().equals(id)) {
                YfeeBubbleSkin.reload();
            } else {
                YfeeBubbleSkin.select(id);
            }
        } else if (row == rowOutImg()) {
            pickImage(REQ_OUT);
            return;
        } else if (row == rowInImg()) {
            pickImage(REQ_IN);
            return;
        } else if (row == rowAlpha()) {
            final String[] names = {"100%", "90%", "75%", "60%", "40%"};
            final float[] vals = {1f, 0.9f, 0.75f, 0.6f, 0.4f};
            AlertDialog.Builder b = new AlertDialog.Builder(ctx);
            b.setTitle("Прозрачность картинки");
            b.setItems(names, (d, w) -> {
                YfeeBubbleSkin.setCustomAlpha(vals[w]);
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
            return;
        } else if (row == rowClear()) {
            YfeeBubbleSkin.clearCustom();
        } else if (row == rowPack()) {
            pickImage(REQ_PACK);
            return;
        }
        refresh();
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null || getParentActivity() == null
                || (requestCode != REQ_OUT && requestCode != REQ_IN && requestCode != REQ_PACK)) {
            return;
        }
        final Context ctx = getParentActivity();
        final Uri uri = data.getData();
        final int req = requestCode;
        new Thread(() -> {
            String err;
            try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
                if (req == REQ_PACK) {
                    String name = "skin";
                    try (android.database.Cursor c = ctx.getContentResolver().query(uri, null, null, null, null)) {
                        if (c != null && c.moveToFirst()) {
                            int i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                            if (i >= 0) {
                                name = c.getString(i);
                            }
                        }
                    } catch (Throwable ignore) {
                    }
                    err = YfeeBubbleSkin.installPack(in, name);
                } else {
                    err = YfeeBubbleSkin.setCustomImage(req == REQ_OUT ? "out" : "in", in);
                }
            } catch (Throwable t) {
                err = String.valueOf(t);
            }
            final String fe = err == null ? "" : err;
            AndroidUtilities.runOnUIThread(() -> {
                refresh();
                adapter.notifyDataSetChanged();
                Toast.makeText(ctx, fe.isEmpty() ? "Готово" : "Ошибка: " + fe, Toast.LENGTH_LONG).show();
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
            return rowInfo() + 1;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int p = holder.getAdapterPosition();
            return p != 0 && p != rowCustomHeader() && p != rowPackHeader() && p != rowInfo();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = viewType == T_HEADER ? new HeaderCell(context) : viewType == T_VALUE ? new TextSettingsCell(context) : new TextInfoPrivacyCell(context);
            view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int p) {
            int type = holder.getItemViewType();
            if (type == T_HEADER) {
                ((HeaderCell) holder.itemView).setText(p == 0 ? "Скин" : p == rowCustomHeader() ? "Свои картинки в пузырях" : "Пакет скина");
            } else if (type == T_VALUE) {
                TextSettingsCell c = (TextSettingsCell) holder.itemView;
                String sel = YfeeBubbleSkin.selectedId();
                if (p == rowOff()) {
                    c.setTextAndValue("Обычные пузыри", sel.isEmpty() ? "выбрано" : "", true);
                } else if (p >= rowFirstSkin() && p < rowCustomHeader()) {
                    String[] s = skins.get(p - rowFirstSkin());
                    c.setTextAndValue(s[1], s[0].equals(sel) ? "выбрано" : "", true);
                } else if (p == rowOutImg()) {
                    c.setTextAndValue("Картинка в моём пузыре", "выбрать", true);
                } else if (p == rowInImg()) {
                    c.setTextAndValue("Картинка в пузыре собеседника", "выбрать", true);
                } else if (p == rowAlpha()) {
                    c.setTextAndValue("Прозрачность картинки", Math.round(YfeeBubbleSkin.customAlpha() * 100) + "%", true);
                } else if (p == rowClear()) {
                    c.setTextAndValue("Убрать свои картинки", "", false);
                } else {
                    c.setTextAndValue("Установить пакет скина (.yskin)", "выбрать файл", false);
                }
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText("Скин меняет только внешний вид пузырей: заливку, картинку, рамку, свечение и скругление. Пакет .yskin — zip с skin.json и картинками, формат описан в репозитории: bubbles/SPEC.md. Разработчик: @yfeeeee");
            }
        }

        @Override
        public int getItemViewType(int p) {
            if (p == 0 || p == rowCustomHeader() || p == rowPackHeader()) {
                return T_HEADER;
            }
            if (p == rowInfo()) {
                return T_INFO;
            }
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
