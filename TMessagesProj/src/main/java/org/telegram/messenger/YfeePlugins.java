/*
 * Реестр встроенных плагинов Yfeekogram: общий режим плагинов, включение каждого, резервная копия настроек.
 * Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Map;

public class YfeePlugins {

    public static final String BRICK = "brick";
    public static final String GHOST = "ghost";
    public static final String SAVED = "saved";

    private static final String[] BACKUP_FILES = {"yfee_ghost", "yfee_brick", "yfee_kb", "yfee_saved", "yfee_plugins"};

    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_plugins", Context.MODE_PRIVATE);
        }
        return r;
    }

    /** Общий переключатель режима плагинов. */
    public static boolean master() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("master", true);
    }

    public static void setMaster(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("master", v).apply();
        }
    }

    // ---- резервная копия всех настроек Yfee одной строкой (JSON) ----
    public static String exportBackup() {
        try {
            Context c = ApplicationLoader.applicationContext;
            JSONObject root = new JSONObject();
            root.put("app", "yfeekogram");
            root.put("version", 1);
            JSONObject files = new JSONObject();
            for (String name : BACKUP_FILES) {
                SharedPreferences sp = c.getSharedPreferences(name, Context.MODE_PRIVATE);
                JSONArray arr = new JSONArray();
                for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
                    Object v = e.getValue();
                    JSONObject o = new JSONObject();
                    o.put("k", e.getKey());
                    if (v instanceof Boolean) {
                        o.put("t", "b");
                    } else if (v instanceof Integer) {
                        o.put("t", "i");
                    } else if (v instanceof Long) {
                        o.put("t", "l");
                    } else if (v instanceof Float) {
                        o.put("t", "f");
                    } else {
                        o.put("t", "s");
                    }
                    o.put("v", v);
                    arr.put(o);
                }
                files.put(name, arr);
            }
            root.put("files", files);
            return root.toString();
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    /** Возвращает число восстановленных значений или -1 при ошибке. Чужие файлы настроек не трогаем. */
    public static int importBackup(String json) {
        try {
            Context c = ApplicationLoader.applicationContext;
            JSONObject root = new JSONObject(json == null ? "" : json.trim());
            if (!"yfeekogram".equals(root.optString("app"))) {
                return -1;
            }
            JSONObject files = root.getJSONObject("files");
            int count = 0;
            for (String name : BACKUP_FILES) {
                JSONArray arr = files.optJSONArray(name);
                if (arr == null) {
                    continue;
                }
                SharedPreferences.Editor ed = c.getSharedPreferences(name, Context.MODE_PRIVATE).edit();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    String k = o.getString("k");
                    switch (o.getString("t")) {
                        case "b":
                            ed.putBoolean(k, o.getBoolean("v"));
                            break;
                        case "i":
                            ed.putInt(k, o.getInt("v"));
                            break;
                        case "l":
                            ed.putLong(k, o.getLong("v"));
                            break;
                        case "f":
                            ed.putFloat(k, (float) o.getDouble("v"));
                            break;
                        default:
                            ed.putString(k, o.getString("v"));
                            break;
                    }
                    count++;
                }
                ed.apply();
            }
            return count;
        } catch (Throwable t) {
            FileLog.e(t);
            return -1;
        }
    }
}
