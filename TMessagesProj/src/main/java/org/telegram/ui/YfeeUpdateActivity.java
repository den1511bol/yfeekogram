/*
 * Обновление из приложения: смотрит последний релиз на GitHub и открывает загрузку APK. Разработчик: @yfeeeee
 */
package org.telegram.ui;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class YfeeUpdateActivity extends BaseFragment {
    private static final String API = "https://api.github.com/repos/den1511bol/yfeekogram/releases/latest";

    private TextView status, button;
    private String apkUrl;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle("Обновление");
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        FrameLayout root = new FrameLayout(context);
        fragmentView = root;
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        status = new TextView(context);
        status.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(AndroidUtilities.dp(24), 0, AndroidUtilities.dp(24), AndroidUtilities.dp(16));
        box.addView(status, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        button = new TextView(context);
        button.setText("Скачать и установить");
        button.setTextColor(0xFFFFFFFF);
        button.setTextSize(15);
        button.setGravity(Gravity.CENTER);
        button.setBackground(Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(22), Theme.getColor(Theme.key_chats_actionBackground), Theme.getColor(Theme.key_chats_actionPressedBackground)));
        button.setVisibility(View.GONE);
        button.setOnClickListener(v -> {
            if (apkUrl != null && getParentActivity() != null) {
                getParentActivity().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)));
            }
        });
        box.addView(button, LayoutHelper.createLinear(220, 44, Gravity.CENTER_HORIZONTAL));
        root.addView(box, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        status.setText("Проверяю…");
        check();
        return fragmentView;
    }

    private void check() {
        Utilities.globalQueue.postRunnable(() -> {
            String msg;
            String url = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(API).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                if (c.getResponseCode() != 200) {
                    msg = "Не удалось проверить (код " + c.getResponseCode() + "). Релизов может ещё не быть.";
                } else {
                    InputStream in = c.getInputStream();
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        bo.write(buf, 0, n);
                    }
                    JSONObject j = new JSONObject(bo.toString("UTF-8"));
                    String tag = j.optString("tag_name", "");
                    int latest = 0;
                    try {
                        latest = Integer.parseInt(tag.replaceAll("[^0-9]", ""));
                    } catch (Throwable ignore) {
                    }
                    JSONArray assets = j.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            String u = assets.getJSONObject(i).optString("browser_download_url", "");
                            if (u.endsWith(".apk")) {
                                url = u;
                                break;
                            }
                        }
                    }
                    if (latest > BuildConfig.YFEE_BUILD && url != null) {
                        msg = "Доступна новая сборка " + latest + " (у вас " + BuildConfig.YFEE_BUILD + ")";
                    } else {
                        msg = "У вас последняя версия (сборка " + BuildConfig.YFEE_BUILD + ")";
                        url = null;
                    }
                }
            } catch (Throwable t) {
                msg = "Нет связи с GitHub";
            }
            final String m = msg;
            final String u = url;
            AndroidUtilities.runOnUIThread(() -> {
                status.setText(m);
                apkUrl = u;
                button.setVisibility(u != null ? View.VISIBLE : View.GONE);
            });
        });
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }
}
