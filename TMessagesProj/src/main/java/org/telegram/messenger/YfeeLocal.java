/*
 * Локальные имена контактов: видны только на этом телефоне, никуда не отправляются. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

public class YfeeLocal {
    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_local", Context.MODE_PRIVATE);
        }
        return r;
    }

    public static String name(long userId) {
        SharedPreferences s = p();
        if (s == null) {
            return null;
        }
        String v = s.getString("n" + userId, null);
        return v == null || v.isEmpty() ? null : v;
    }

    public static void setName(long userId, String v) {
        SharedPreferences s = p();
        if (s != null) {
            SharedPreferences.Editor e = s.edit();
            if (v == null || v.trim().isEmpty()) {
                e.remove("n" + userId);
            } else {
                e.putString("n" + userId, v.trim());
            }
            e.apply();
        }
    }
}
