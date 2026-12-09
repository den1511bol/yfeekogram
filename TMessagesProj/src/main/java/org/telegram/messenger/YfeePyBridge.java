package org.telegram.messenger;

import android.widget.Toast;

/** Мост для Python-плагинов: вызывается из yfee_host.py. Разработчик: @yfeeeee */
public class YfeePyBridge {
    public static void toast(String text) {
        AndroidUtilities.runOnUIThread(() -> {
            try {
                Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_SHORT).show();
            } catch (Throwable ignore) {
            }
        });
    }

    public static void send(long chatId, String text) {
        AndroidUtilities.runOnUIThread(() -> SendMessagesHelper.getInstance(UserConfig.selectedAccount)
                .sendMessage(SendMessagesHelper.SendMessageParams.of(text, chatId)));
    }

    public static long myId() {
        return UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
    }

    public static void log(String text) {
        FileLog.e("yfee-plugin: " + text);
    }
}
