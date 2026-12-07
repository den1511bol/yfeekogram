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
        String link = org.telegram.messenger.YfeeLook.getStr("update_channel");
        status.setText("Сборка " + BuildConfig.YFEE_BUILD + "\n\nОбновления выкладываются в Telegram-канале Yfeekogram. "
                + (link.isEmpty() ? "Ссылка на канал ещё не задана." : "Открой канал и скачай свежий APK, установи поверх."));
        button.setText(link.isEmpty() ? "Указать ссылку на канал" : "Открыть канал обновлений");
        button.setVisibility(View.VISIBLE);
        button.setOnClickListener(v -> {
            String cur = org.telegram.messenger.YfeeLook.getStr("update_channel");
            if (cur.isEmpty()) {
                YfeeGhostSettingsActivity.askText(this, "Ссылка на канал (https://t.me/...)", "", "https://t.me/", value -> {
                    org.telegram.messenger.YfeeLook.setStr("update_channel", value);
                    check();
                });
            } else {
                org.telegram.messenger.browser.Browser.openUrl(getParentActivity(), cur);
            }
        });
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }
}
