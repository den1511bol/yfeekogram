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
            if (s == null || kind < 0 || kind >= KEYS.length || !YfeePlugins.master()) {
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
            // правило группы, в которую входит чат
            String gid = dialogId != 0 ? s.getString("gm_" + dialogId, null) : null;
            if (gid != null) {
                int r = s.getInt("gr_" + gid + "_" + KEYS[kind], DEFAULT);
                if (r == HIDE) {
                    return true;
                }
                if (r == SHOW) {
                    return false;
                }
            }
            return s.getBoolean("master", false) && s.getBoolean("g_" + KEYS[kind], false);
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        }
    }

    // ---- Группы чатов: названия задаёт пользователь, правила как у исключений чата ----

    public static class Group {
        public final String id;
        public final String name;

        Group(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    public static java.util.List<Group> getGroups() {
        java.util.ArrayList<Group> list = new java.util.ArrayList<>();
        SharedPreferences s = p();
        if (s == null) {
            return list;
        }
        String ids = s.getString("gids", "");
        for (String id : ids.split(",")) {
            if (!id.isEmpty()) {
                list.add(new Group(id, s.getString("gn_" + id, "Группа")));
            }
        }
        return list;
    }

    public static String createGroup(String name) {
        SharedPreferences s = p();
        if (s == null) {
            return null;
        }
        String id = "g" + System.currentTimeMillis();
        String ids = s.getString("gids", "");
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) {
            n = "Группа " + (getGroups().size() + 1);
        }
        s.edit().putString("gids", ids.isEmpty() ? id : ids + "," + id).putString("gn_" + id, n).apply();
        return id;
    }

    public static void renameGroup(String id, String name) {
        SharedPreferences s = p();
        if (s != null && name != null && !name.trim().isEmpty()) {
            s.edit().putString("gn_" + id, name.trim()).apply();
        }
    }

    public static void deleteGroup(String id) {
        SharedPreferences s = p();
        if (s == null || id == null) {
            return;
        }
        SharedPreferences.Editor e = s.edit();
        StringBuilder ids = new StringBuilder();
        for (Group g : getGroups()) {
            if (!g.id.equals(id)) {
                if (ids.length() > 0) {
                    ids.append(',');
                }
                ids.append(g.id);
            }
        }
        for (java.util.Map.Entry<String, ?> en : s.getAll().entrySet()) {
            String k = en.getKey();
            if (k.startsWith("gm_") && id.equals(en.getValue())) {
                e.remove(k);
            }
        }
        for (String key : KEYS) {
            e.remove("gr_" + id + "_" + key);
        }
        e.remove("gn_" + id).putString("gids", ids.toString()).apply();
    }

    public static int getGroupRule(String id, int kind) {
        SharedPreferences s = p();
        return s == null || kind < 0 || kind >= KEYS.length ? DEFAULT : s.getInt("gr_" + id + "_" + KEYS[kind], DEFAULT);
    }

    public static void setGroupRule(String id, int kind, int mode) {
        SharedPreferences s = p();
        if (s == null || kind < 0 || kind >= KEYS.length) {
            return;
        }
        String k = "gr_" + id + "_" + KEYS[kind];
        if (mode == DEFAULT) {
            s.edit().remove(k).apply();
        } else {
            s.edit().putInt(k, mode).apply();
        }
    }

    /** Id группы чата или null. */
    public static String getGroupOf(long dialogId) {
        SharedPreferences s = p();
        return s == null ? null : s.getString("gm_" + dialogId, null);
    }

    public static void setGroupOf(long dialogId, String groupId) {
        SharedPreferences s = p();
        if (s == null) {
            return;
        }
        if (groupId == null) {
            s.edit().remove("gm_" + dialogId).apply();
        } else {
            s.edit().putString("gm_" + dialogId, groupId).apply();
        }
    }

    public static int membersCount(String id) {
        SharedPreferences s = p();
        int n = 0;
        if (s != null && id != null) {
            for (java.util.Map.Entry<String, ?> en : s.getAll().entrySet()) {
                if (en.getKey().startsWith("gm_") && id.equals(en.getValue())) {
                    n++;
                }
            }
        }
        return n;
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
