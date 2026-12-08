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

    /** @yfeeeee: одноразовые медиа не сгорают и не удаляются (по умолчанию включено). */
    public static boolean freeOnce() {
        try {
            SharedPreferences s = p();
            return s == null || s.getBoolean("free_once", true);
        } catch (Throwable t) {
            return true;
        }
    }

    public static void setFreeOnce(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("free_once", v).apply();
        }
    }

    /** @yfeeeee: игнорировать запрет копирования и пересылки (защита контента) в чужих чатах. */
    private static volatile int protectCache = -1;

    public static boolean ignoreProtect() {
        int c = protectCache;
        if (c >= 0) {
            return c == 1;
        }
        try {
            SharedPreferences s = p();
            boolean v = s == null || s.getBoolean("ignore_protect", true);
            if (s != null) {
                protectCache = v ? 1 : 0;
            }
            return v;
        } catch (Throwable t) {
            return true;
        }
    }

    public static void setIgnoreProtect(boolean v) {
        protectCache = v ? 1 : 0;
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("ignore_protect", v).apply();
        }
    }

    /** Входящее одноразовое медиа в обычном (не секретном) чате. */
    public static boolean isFreeOnce(MessageObject m) {
        try {
            if (m == null || m.messageOwner == null || !freeOnce() || m.isOutOwner()) {
                return false;
            }
            if (!(m.messageOwner instanceof org.telegram.tgnet.TLRPC.TL_message)) {
                return false;
            }
            org.telegram.tgnet.TLRPC.MessageMedia media = MessageObject.getMedia(m.messageOwner);
            return media != null && media.ttl_seconds != 0;
        } catch (Throwable t) {
            return false;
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
