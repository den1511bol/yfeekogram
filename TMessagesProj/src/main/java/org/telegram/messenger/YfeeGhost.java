/*
 * Режим призрака Yfee Telegram. Разработчик: @yfeeeee
 * Правила: общий переключатель, значения по умолчанию по видам действий и переопределения по диалогам.
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

public class YfeeGhost {

    public static final int READ = 0;      // «прочитано»
    public static final int TYPING = 1;    // «печатает» и другие действия
    public static final int CONTENTS = 2;  // прослушано голосовое, просмотрен кружок
    public static final int ONLINE = 3;    // «в сети» (общий, не по диалогу)
    private static final String[] KEYS = {"read", "typing", "contents", "online"};

    public static final int DEFAULT = 0, HIDE = 1, SHOW = 2; // переопределение по диалогу

    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            synchronized (YfeeGhost.class) {
                r = prefs;
                if (r == null) {
                    Context c = ApplicationLoader.applicationContext;
                    if (c == null) {
                        return null;
                    }
                    prefs = r = c.getSharedPreferences("yfee_ghost", Context.MODE_PRIVATE);
                }
            }
        }
        return r;
    }

    public static boolean isEnabled() {
        SharedPreferences s = p();
        return s != null && s.getBoolean("master", false);
    }

    public static void setEnabled(boolean value) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("master", value).apply();
        }
    }

    public static boolean getDefault(int kind) {
        SharedPreferences s = p();
        return s != null && kind >= 0 && kind < KEYS.length && s.getBoolean("g_" + KEYS[kind], false);
    }

    public static void setDefault(int kind, boolean hide) {
        SharedPreferences s = p();
        if (s != null && kind >= 0 && kind < KEYS.length) {
            s.edit().putBoolean("g_" + KEYS[kind], hide).apply();
        }
    }

    public static int getOverride(int kind, long dialogId) {
        SharedPreferences s = p();
        return s == null || kind < 0 || kind >= KEYS.length ? DEFAULT : s.getInt("o_" + KEYS[kind] + "_" + dialogId, DEFAULT);
    }

    public static void setOverride(int kind, long dialogId, int mode) {
        SharedPreferences s = p();
        if (s == null || kind < 0 || kind >= KEYS.length) {
            return;
        }
        SharedPreferences.Editor e = s.edit();
        String k = "o_" + KEYS[kind] + "_" + dialogId;
        if (mode == DEFAULT) {
            e.remove(k);
        } else {
            e.putInt(k, mode);
        }
        e.apply();
    }

    /** Нужно ли скрыть действие вида kind в диалоге dialogId. Любая ошибка = не скрывать (приложение не падает). */
    public static boolean hide(int kind, long dialogId) {
        try {
            SharedPreferences s = p();
            if (s == null || kind < 0 || kind >= KEYS.length) {
                return false;
            }
            // исключения по чату работают всегда, независимо от общего переключателя
            int o = s.getInt("o_" + KEYS[kind] + "_" + dialogId, DEFAULT);
            if (o == HIDE) {
                return true;
            }
            if (o == SHOW) {
                return false;
            }
            return s.getBoolean("master", false) && s.getBoolean("g_" + KEYS[kind], false);
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        }
    }

    /** Скрывать ли статус «в сети» глобально. */
    public static boolean hideOnline() {
        return hide(ONLINE, 0);
    }

    /** Профили настроек. */
    public static void applyProfile(String name) {
        boolean night = "night".equals(name);
        SharedPreferences s = p();
        if (s == null) {
            return;
        }
        s.edit()
                .putBoolean("master", night)
                .putBoolean("g_read", night)
                .putBoolean("g_typing", night)
                .putBoolean("g_contents", night)
                .putBoolean("g_online", night)
                .apply();
    }
}
