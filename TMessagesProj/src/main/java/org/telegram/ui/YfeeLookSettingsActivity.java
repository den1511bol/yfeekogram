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
    private int rowPreset, rowReset, rowColorsHeader, rowFirstColor, rowMiscHeader, rowSeconds, rowEditFull, rowRadius, rowPatHeader, rowWallPreset, rowPatType, rowPatScale, rowPatAlpha, rowPatColor, rowPatChat, rowPlain, rowFun, rowSeen, rowPhone, rowOnce, rowProtect, rowMusic, rowMusicAccess, rowShare, rowFriends, rowBadgeIssue, rowBadgeToken, rowHideArchive, rowAvatarShape, rowBubbleSkin, rowTilt, rowAiBtn, rowPatList, rowPatOther, rowBlocks, rowPatBody, rowPatStreak, rowPatImage, rowPatAnim, rowInfo, count;

    private int rowCosmicHeader, rowCosmicMaster, rowCosmicPanels, rowCosmicPeer, rowCosmicStyle, rowCosmicIcons, rowFirstEffect;
    private static final String[] EFFECT_KEYS = {"cosmic_contrast", "cosmic_texture", "cosmic_glow", "cosmic_border", "cosmic_quote", "cosmic_depth", "cosmic_motion", "pat_alpha", "cosmic_in_dark", "cosmic_out_texture", "cosmic_in_texture"};
    private static final String[] EFFECT_NAMES = {"Контраст второстепенного текста", "Текстуры пузырьков", "Свечение пузырьков и значков", "Яркость контуров", "Чистота цитат", "Объём карточек и глянец", "Скорость декоративных анимаций", "Интенсивность космического фона", "Затемнение входящих пузырьков", "Текстура моих сообщений", "Текстура сообщений собеседника"};
    private static final int[] EFFECT_DEFAULTS = {60, 85, 70, 75, 85, 65, 50, 14, 35, 100, 100};
    private RecyclerListView listView;
    private ListAdapter adapter;

    private void buildRows() {
        int r = 0;
        r++; // заголовок наборов
        rowPreset = r++;
        rowReset = r++;
        rowCosmicHeader = r++;
        rowCosmicMaster = r++;
        rowCosmicStyle = r++;
        rowCosmicPanels = r++;
        rowCosmicIcons = r++;
        rowCosmicPeer = r++;
        rowFirstEffect = r;
        r += EFFECT_KEYS.length;
        rowColorsHeader = r++;
        rowFirstColor = r;
        r += YfeeLook.ITEMS.length;
        rowMiscHeader = r++;
        rowSeconds = r++;
        rowEditFull = r++;
        rowRadius = r++;
        rowPatHeader = r++;
        rowWallPreset = r++;
        rowPatType = r++;
        rowPatScale = r++;
        rowPatAlpha = r++;
        rowPatColor = r++;
        rowPatChat = r++;
        rowPlain = r++;
        rowFun = r++;
        rowSeen = r++;
        rowPhone = r++;
        rowOnce = r++;
        rowProtect = r++;
        rowMusic = r++;
        rowMusicAccess = r++;
        rowHideArchive = r++;
        rowAvatarShape = r++;
        rowBubbleSkin = r++;
        rowTilt = r++;
        rowAiBtn = r++;
        rowShare = r++;
        rowFriends = -1;
        rowBadgeIssue = -1;
        rowBadgeToken = -1;
        if (org.telegram.messenger.YfeeBadges.isOwnerSelf()) {
            rowBadgeIssue = r++;
            rowBadgeToken = r++;
        }
        rowPatList = r++;
        rowPatOther = r++;
        rowBlocks = r++;
        rowPatBody = r++;
        rowPatStreak = r++;
        rowPatImage = r++;
        rowPatAnim = -1; // @yfeeeee: анимация фона удалена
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
        simpleActionBar.setTitle("Оформление Yfeekogram");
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
        if (row == rowCosmicStyle) {
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Базовый стиль");
            b.setItems(new String[]{"Yfeekogram · космос", "Telegram · тёмный", "Telegram · светлый"}, (d, w) -> {
                YfeeLook.applyInterfaceStyle(w);
                adapter.notifyDataSetChanged();
                listView.invalidate();
            });
            showDialog(b.create());
        } else if (row == rowCosmicIcons) {
            YfeeLook.setBool("cosmic_icons", !YfeeLook.getBool("cosmic_icons", true));
            YfeeLook.refresh();
            adapter.notifyDataSetChanged();
        } else if (row == rowCosmicMaster || row == rowCosmicPanels || row == rowCosmicPeer) {
            String key = row == rowCosmicMaster ? "cosmic_enabled" : row == rowCosmicPanels ? "cosmic_panels" : "cosmic_peer_profile";
            YfeeLook.setBool(key, !YfeeLook.getBool(key, true));
            YfeeLook.refresh();
            listView.invalidate();
            adapter.notifyDataSetChanged();
        } else if (row >= rowFirstEffect && row < rowFirstEffect + EFFECT_KEYS.length) {
            int index = row - rowFirstEffect;
            android.widget.LinearLayout content = new android.widget.LinearLayout(getParentActivity());
            content.setOrientation(android.widget.LinearLayout.VERTICAL);
            int pad = org.telegram.messenger.AndroidUtilities.dp(24);
            content.setPadding(pad, pad, pad, pad);
            android.widget.TextView value = new android.widget.TextView(getParentActivity());
            value.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
            value.setTextSize(17);
            android.widget.SeekBar seek = new android.widget.SeekBar(getParentActivity());
            seek.setMax(100);
            seek.setProgress((int)(YfeeLook.effect(EFFECT_KEYS[index], EFFECT_DEFAULTS[index]) * 100 + .5f));
            value.setText(seek.getProgress() + "%");
            content.addView(value);
            content.addView(seek, new android.widget.LinearLayout.LayoutParams(-1, -2));
            seek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) { value.setText(progress + "%"); }
                public void onStartTrackingTouch(android.widget.SeekBar bar) {}
                public void onStopTrackingTouch(android.widget.SeekBar bar) {}
            });
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle(EFFECT_NAMES[index]);
            b.setView(content);
            b.setPositiveButton("Применить", (d, w) -> {
                YfeeLook.setInt(EFFECT_KEYS[index], seek.getProgress());
                YfeeLook.refresh();
                listView.invalidate();
                adapter.notifyDataSetChanged();
            });
            b.setNeutralButton("По умолчанию", (d, w) -> {
                YfeeLook.setInt(EFFECT_KEYS[index], EFFECT_DEFAULTS[index]);
                YfeeLook.refresh();
                adapter.notifyDataSetChanged();
            });
            b.setNegativeButton("Отмена", null);
            showDialog(b.create());
        } else if (row == rowPreset) {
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
        } else if (row == rowWallPreset) {
            YfeeLook.applyWallpaperPreset();
            adapter.notifyDataSetChanged();
            android.widget.Toast.makeText(getParentActivity(), "Обои Yfeekogram применены", android.widget.Toast.LENGTH_SHORT).show();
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
        } else if (row == rowPhone) {
            YfeeLook.setBool("hide_phone", !YfeeLook.getBool("hide_phone", true));
            adapter.notifyDataSetChanged();
        } else if (row == rowMusic) {
            org.telegram.messenger.YfeeNowPlaying.setEnabled(!org.telegram.messenger.YfeeNowPlaying.isEnabled());
            adapter.notifyDataSetChanged();
        } else if (row == rowBadgeIssue) {
            YfeeGhostSettingsActivity.askText(this, "Выдать значок: Telegram ID", "", "ID человека (число)", v -> {
                long id;
                try {
                    id = Long.parseLong(v.trim());
                } catch (Throwable t) {
                    android.widget.Toast.makeText(getParentActivity(), "ID должен быть числом", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                org.telegram.messenger.YfeeBadges.issue(id, (ok, m) -> {
                    if (getParentActivity() != null) {
                        android.widget.Toast.makeText(getParentActivity(), m, android.widget.Toast.LENGTH_LONG).show();
                    }
                });
            });
        } else if (row == rowBadgeToken) {
            YfeeGhostSettingsActivity.askText(this, "Токен GitHub для выдачи значков", "", "Токен (права Actions: write)", v -> {
                org.telegram.messenger.YfeeBadges.setGhToken(v);
                adapter.notifyDataSetChanged();
            });
        } else if (row == rowHideArchive) {
            YfeeLook.setBool("hide_archive", !YfeeLook.hideArchive());
            org.telegram.messenger.NotificationCenter.getGlobalInstance().postNotificationName(org.telegram.messenger.NotificationCenter.dialogsNeedReload);
            adapter.notifyDataSetChanged();
        } else if (row == rowAiBtn) {
            YfeeLook.setBool("ai_always", !YfeeLook.getBool("ai_always", false));
            adapter.notifyDataSetChanged();
        } else if (row == rowBubbleSkin) {
            presentFragment(new YfeeBubbleSkinActivity());
        } else if (row == rowAvatarShape) {
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Форма аватарок в списке чатов");
            b.setItems(new CharSequence[]{"Круг", "Мягкий квадрат", "Почти квадрат"}, (d, which) -> {
                YfeeLook.setInt("avatar_shape", which);
                org.telegram.messenger.NotificationCenter.getGlobalInstance().postNotificationName(org.telegram.messenger.NotificationCenter.dialogsNeedReload);
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
        } else if (row == rowTilt) {
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Наклон сообщений");
            b.setItems(new CharSequence[]{"Нет", "Едва заметный", "Лёгкий", "Заметный", "Сильный", "Очень сильный", "Максимум"}, (d, which) -> {
                YfeeLook.setInt("msg_tilt", which);
                adapter.notifyDataSetChanged();
            });
            showDialog(b.create());
        } else if (row == rowShare) {
            org.telegram.messenger.YfeeNowPlayingNet.setShare(!org.telegram.messenger.YfeeNowPlayingNet.share());
            adapter.notifyDataSetChanged();
        } else if (row == rowFriends) {
            StringBuilder cur = new StringBuilder();
            for (Long f : org.telegram.messenger.YfeeNowPlayingNet.friends()) {
                if (cur.length() > 0) {
                    cur.append(", ");
                }
                cur.append(f);
            }
            YfeeGhostSettingsActivity.askText(this, "ID друзей, которые видят ваш трек", cur.toString(), "ID через запятую", v -> {
                org.telegram.messenger.YfeeNowPlayingNet.setFriends(v);
                adapter.notifyDataSetChanged();
            });
        } else if (row == rowMusicAccess) {
            try {
                getParentActivity().startActivity(org.telegram.messenger.YfeeNowPlaying.accessIntent());
            } catch (Throwable t) {
                android.widget.Toast.makeText(getParentActivity(), "Откройте: Настройки → Уведомления → Доступ к уведомлениям → Yfeekogram", android.widget.Toast.LENGTH_LONG).show();
            }
        } else if (row == rowProtect) {
            org.telegram.messenger.YfeeMedia.setIgnoreProtect(!org.telegram.messenger.YfeeMedia.ignoreProtect());
            adapter.notifyDataSetChanged();
        } else if (row == rowOnce) {
            org.telegram.messenger.YfeeMedia.setFreeOnce(!org.telegram.messenger.YfeeMedia.freeOnce());
            adapter.notifyDataSetChanged();
        } else if (row == rowSeen) {
            org.telegram.messenger.YfeeSeen.setEnabled(!org.telegram.messenger.YfeeSeen.isEnabled());
            adapter.notifyDataSetChanged();
        } else if (row == rowFun) {
            YfeeLook.setBool("fun_status", !YfeeLook.getBool("fun_status", true));
            YfeeLook.refresh();
            adapter.notifyDataSetChanged();
        } else if (row == rowPlain) {
            YfeeLook.setBool("wall_plain", !YfeeLook.getBool("wall_plain", true));
            adapter.notifyDataSetChanged();
            YfeeLook.refresh();
        } else if (row == rowPatChat) {
            YfeeLook.setBool("pat_chat", !YfeeLook.getBool("pat_chat", true));
            adapter.notifyDataSetChanged();
        } else if (row == rowPatList) {
            YfeeLook.setBool("pat_list", !YfeeLook.getBool("pat_list", true));
            adapter.notifyDataSetChanged();
        } else if (row == rowPatOther) {
            YfeeLook.setBool("pat_other", !YfeeLook.getBool("pat_other", true));
            adapter.notifyDataSetChanged();
        } else if (row == rowBlocks) {
            YfeeLook.setBool("list_blocks", !YfeeLook.getBool("list_blocks", true));
            adapter.notifyDataSetChanged();
        } else if (row == rowPatBody) {
            YfeeGhostSettingsActivity.askText(this, "Цвет буквы в узоре (HEX)", YfeeLook.getStr("pat_c1"), "#d8d8d8", value -> {
                YfeeLook.setStr("pat_c1", value);
                adapter.notifyDataSetChanged();
            });
        } else if (row == rowPatStreak) {
            YfeeGhostSettingsActivity.askText(this, "Цвет росчерка в узоре (HEX)", YfeeLook.getStr("pat_c2"), "#e0192b", value -> {
                YfeeLook.setStr("pat_c2", value);
                adapter.notifyDataSetChanged();
            });
        } else if (row == rowPatImage) {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(android.content.Intent.createChooser(i, "Картинка для узора"), 4711);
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

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, android.content.Intent data) {
        if (requestCode != 4711 || resultCode != android.app.Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        try {
            android.content.Context c = getParentActivity();
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            java.io.InputStream in = c.getContentResolver().openInputStream(data.getData());
            android.graphics.BitmapFactory.decodeStream(in, null, o);
            in.close();
            int sample = 1;
            while (o.outWidth / sample > 512 || o.outHeight / sample > 512) {
                sample *= 2;
            }
            o = new android.graphics.BitmapFactory.Options();
            o.inSampleSize = sample;
            in = c.getContentResolver().openInputStream(data.getData());
            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(in, null, o);
            in.close();
            if (bmp == null) {
                return;
            }
            java.io.FileOutputStream fo = new java.io.FileOutputStream(new java.io.File(c.getFilesDir(), "yfee_pattern_custom.png"));
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fo);
            fo.close();
            YfeeLook.setInt("pat_type", 12);
            adapter.notifyDataSetChanged();
            android.widget.Toast.makeText(c, "Узор из картинки включён", android.widget.Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e(t);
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
                ((HeaderCell) holder.itemView).setText(position == 0 ? "Наборы" : position == rowColorsHeader ? "Цвета элементов" : position == rowPatHeader ? "Узоры" : position == rowCosmicHeader ? "Космическое оформление" : "Прочее");
            } else if (type == T_CHECK) {
                TextCheckCell c = (TextCheckCell) holder.itemView;
                if (position == rowCosmicMaster) {
                    c.setTextAndCheck("Космическое оформление", YfeeLook.getBool("cosmic_enabled", true), true);
                } else if (position == rowCosmicIcons) {
                    c.setTextAndCheck("Плавные фирменные иконки", YfeeLook.getBool("cosmic_icons", true), true);
                } else if (position == rowCosmicPanels) {
                    c.setTextAndCheck("Глянцевые карточки интерфейса", YfeeLook.getBool("cosmic_panels", true), true);
                } else if (position == rowCosmicPeer) {
                    c.setTextAndCheck("Цвет и узор профиля от владельца / NFT", YfeeLook.getBool("cosmic_peer_profile", true), true);
                } else if (position == rowPatList) {
                    c.setTextAndCheck("Узор под списком чатов", YfeeLook.getBool("pat_list", true), true);
                } else if (position == rowPatOther) {
                    c.setTextAndCheck("Узор на остальных экранах (профиль, настройки)", YfeeLook.getBool("pat_other", true), true);
                } else if (position == rowBlocks) {
                    c.setTextAndCheck("Чаты блоками (карточки)", YfeeLook.listBlocks(), true);
                } else if (position == rowPatAnim) {
                    c.setTextAndCheck("Мягкая анимация фона", YfeeLook.getBool("pat_anim", false), true);
                } else if (position == rowPhone) {
                    c.setTextAndCheck("Скрывать номер телефона", YfeeLook.getBool("hide_phone", true), true);
                } else if (position == rowMusic) {
                    c.setTextAndCheck("Показывать играющую музыку в своём профиле", org.telegram.messenger.YfeeNowPlaying.isEnabled(), true);
                } else if (position == rowHideArchive) {
                    c.setTextAndCheck("Скрыть «Архив» из списка чатов", YfeeLook.hideArchive(), true);
                } else if (position == rowAiBtn) {
                    c.setTextAndCheck("Кнопка ИИ-редактора при любом тексте", YfeeLook.getBool("ai_always", false), true);
                } else if (position == rowShare) {
                    c.setTextAndCheck("Показывать мой трек всем пользователям Yfeekogram", org.telegram.messenger.YfeeNowPlayingNet.share(), true);
                } else if (position == rowProtect) {
                    c.setTextAndCheck("Игнорировать запрет копирования и пересылки", org.telegram.messenger.YfeeMedia.ignoreProtect(), true);
                } else if (position == rowOnce) {
                    c.setTextAndCheck("Одноразовые фото и видео не сгорают", org.telegram.messenger.YfeeMedia.freeOnce(), true);
                } else if (position == rowSeen) {
                    c.setTextAndCheck("Примерное время захода при скрытом статусе", org.telegram.messenger.YfeeSeen.isEnabled(), true);
                } else if (position == rowFun) {
                    c.setTextAndCheck("Матерный язык интерфейса и статусов (18+)", YfeeLook.getBool("fun_status", true), true);
                } else if (position == rowPlain) {
                    c.setTextAndCheck("Однотонный фон вместо обоев Telegram (только мой узор)", YfeeLook.getBool("wall_plain", true), true);
                } else if (position == rowPatChat) {
                    c.setTextAndCheck("Узор на обоях переписки (под сообщениями)", YfeeLook.getBool("pat_chat", true), true);
                } else if (position == rowSeconds) {
                    c.setTextAndCheck("Секунды во времени сообщений", YfeeLook.getBool("time_seconds", false), true);
                } else {
                    c.setTextAndCheck("Полная дата и время правки", YfeeLook.getBool("edit_full", false), true);
                }
            } else if (type == T_VALUE) {
                TextSettingsCell c = (TextSettingsCell) holder.itemView;
                if (position >= rowFirstEffect && position < rowFirstEffect + EFFECT_KEYS.length) {
                    int i = position - rowFirstEffect;
                    c.setTextAndValue(EFFECT_NAMES[i], Math.round(YfeeLook.effect(EFFECT_KEYS[i], EFFECT_DEFAULTS[i]) * 100) + "%", true);
                } else if (position == rowCosmicStyle) {
                    c.setTextAndValue("Базовый стиль", YfeeLook.cosmicEnabled() ? "Космос" : "Стандартный", true);
                } else if (position == rowPreset) {
                    c.setTextAndValue("Применить готовый набор", "", true);
                } else if (position == rowReset) {
                    c.setTextAndValue("Сбросить все цвета", "", true);
                } else if (position == rowFriends) {
                    c.setTextAndValue("Друзья, которые видят трек", org.telegram.messenger.YfeeNowPlayingNet.friends().size() + " чел. (по ID)", true);
                } else if (position == rowBubbleSkin) {
                    String sk = org.telegram.messenger.YfeeBubbleSkin.selectedId();
                    c.setTextAndValue("Скины пузырьков", sk.isEmpty() ? "выкл" : sk, true);
                } else if (position == rowAvatarShape) {
                    c.setTextAndValue("Форма аватарок в списке", new String[]{"круг", "мягкий квадрат", "почти квадрат"}[YfeeLook.avatarShape()], true);
                } else if (position == rowTilt) {
                    c.setTextAndValue("Наклон сообщений", YfeeLook.tilt() == 0 ? "нет" : YfeeLook.tilt() + " из 6", true);
                } else if (position == rowBadgeIssue) {
                    c.setTextAndValue("Выдать значок по ID (только вы)", "", true);
                } else if (position == rowBadgeToken) {
                    c.setTextAndValue("Токен GitHub для выдачи значков", org.telegram.messenger.YfeeBadges.ghToken().isEmpty() ? "не задан" : "задан", true);
                } else if (position == rowMusicAccess) {
                    c.setTextAndValue("Доступ для «сейчас играет»", org.telegram.messenger.YfeeNowPlaying.hasAccess() ? "выдан" : "не выдан, нажми", true);
                } else if (position == rowWallPreset) {
                    c.setTextAndValue("Обои Yfeekogram (одно нажатие)", "космическая туманность", true);
                } else if (position == rowPatType) {
                    c.setTextAndValue("Узор", org.telegram.ui.Components.YfeePattern.NAMES[Math.floorMod(YfeeLook.patternType(), org.telegram.ui.Components.YfeePattern.NAMES.length)], true);
                } else if (position == rowPatScale) {
                    c.setTextAndValue("Размер узора", org.telegram.ui.Components.YfeePattern.SCALES[YfeeLook.patternScale()], true);
                } else if (position == rowPatAlpha) {
                    c.setTextAndValue("Яркость узора", YfeeLook.patternAlpha() + "%", true);
                } else if (position == rowPatBody) {
                    String v = YfeeLook.getStr("pat_c1");
                    c.setTextAndValue("Цвет буквы в узоре-значке", v.isEmpty() ? "как в значке" : v, true);
                } else if (position == rowPatStreak) {
                    String v = YfeeLook.getStr("pat_c2");
                    c.setTextAndValue("Цвет росчерка в узоре-значке", v.isEmpty() ? "как в значке" : v, true);
                } else if (position == rowPatImage) {
                    c.setTextAndValue("Свой узор: выбрать картинку", "из галереи", true);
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
            if (p == rowCosmicHeader || p == 0 || p == rowColorsHeader || p == rowMiscHeader || p == rowPatHeader) return T_HEADER;
            if (p == rowCosmicIcons || p == rowCosmicMaster || p == rowCosmicPanels || p == rowCosmicPeer || p == rowSeconds || p == rowEditFull || p == rowPatChat || p == rowPlain || p == rowFun || p == rowSeen || p == rowPhone || p == rowOnce || p == rowProtect || p == rowMusic || p == rowShare || p == rowHideArchive || p == rowAiBtn || p == rowPatAnim || p == rowPatList || p == rowPatOther || p == rowBlocks) return T_CHECK;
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
