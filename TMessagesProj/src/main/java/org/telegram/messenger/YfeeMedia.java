/*
 * Управление автозагрузкой медиа по чатам. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

public class YfeeMedia {
    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_media", Context.MODE_PRIVATE);
        }
        return r;
    }

    /** @yfeeeee: всегда отправлять фото и видео в максимальном качестве (по умолчанию включено). */
    public static boolean maxQuality() {
        try {
            SharedPreferences s = p();
            return s == null || s.getBoolean("max_quality", true);
        } catch (Throwable t) {
            return true;
        }
    }

    public static void setMaxQuality(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("max_quality", v).apply();
        }
    }

    public static boolean hq(boolean requested) {
        return requested || maxQuality();
    }

    /** В этом чате автозагрузка медиа отключена. */
    public static boolean noAuto(long dialogId) {
        try {
            SharedPreferences s = p();
            return s != null && dialogId != 0 && s.getBoolean("no_" + dialogId, false);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void setNoAuto(long dialogId, boolean value) {
        SharedPreferences s = p();
        if (s == null) {
            return;
        }
        if (value) {
            s.edit().putBoolean("no_" + dialogId, true).apply();
        } else {
            s.edit().remove("no_" + dialogId).apply();
        }
    }
}
