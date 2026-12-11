package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

/**
 * Удалённый список запасных адресов сервера трека/значков и прокси для Telegram (для регионов, где что-то блокируют).
 * Файл server/servers.json в репозитории: его можно менять без выпуска новой сборки.
 * Разработчик: @yfeeeee
 */
public class YfeeRemoteConfig {
    private static final String[] SOURCES = {
            "https://raw.githubusercontent.com/den1511bol/yfeekogram/ccr-51f3a556-92ho6k/server/servers.json",
            "https://cdn.jsdelivr.net/gh/den1511bol/yfeekogram@ccr-51f3a556-92ho6k/server/servers.json",
    };
    private static final long REFRESH_MS = 6L * 3600 * 1000;
    private static volatile boolean running;

    private static SharedPreferences p() {
        Context c = ApplicationLoader.applicationContext;
        return c == null ? null : c.getSharedPreferences("yfee_remote", Context.MODE_PRIVATE);
    }

    /** Запасные адреса сервера трека (без завершающего слэша). */
    public static ArrayList<String> servers() {
        ArrayList<String> out = new ArrayList<>();
        SharedPreferences s = p();
        if (s == null) {
            return out;
        }
        try {
            JSONArray a = new JSONArray(s.getString("servers", "[]"));
            for (int i = 0; i < a.length(); i++) {
                String u = a.optString(i, "").trim();
                if (u.startsWith("https://")) {
                    out.add(u.endsWith("/") ? u.substring(0, u.length() - 1) : u);
                }
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    /** Раз в несколько часов обновляет конфиг (без добавления прокси). Вызывать в любом потоке. */
    public static void refresh() {
        final SharedPreferences s = p();
        if (s == null || running || System.currentTimeMillis() - s.getLong("t", 0) < REFRESH_MS) {
            return;
        }
        running = true;
        new Thread(() -> {
            try {
                for (String src : SOURCES) {
                    try {
                        HttpURLConnection c = (HttpURLConnection) new URL(src).openConnection();
                        c.setConnectTimeout(8000);
                        c.setReadTimeout(8000);
                        if (c.getResponseCode() != 200) {
                            c.disconnect();
                            continue;
                        }
                        InputStream in = c.getInputStream();
                        ByteArrayOutputStream bo = new ByteArrayOutputStream();
                        byte[] buf = new byte[1024];
                        int n;
                        while ((n = in.read(buf)) > 0 && bo.size() < 65536) {
                            bo.write(buf, 0, n);
                        }
                        c.disconnect();
                        JSONObject j = new JSONObject(bo.toString("UTF-8"));
                        s.edit().putString("servers", j.optJSONArray("servers") == null ? "[]" : j.optJSONArray("servers").toString())
                                .putLong("t", System.currentTimeMillis()).apply();
                        // @yfeeeee: авто-добавление прокси убрано
                        return;
                    } catch (Throwable t) {
                        FileLog.e(t);
                    }
                }
            } finally {
                running = false;
            }
        }, "yfee-remote").start();
    }
}
