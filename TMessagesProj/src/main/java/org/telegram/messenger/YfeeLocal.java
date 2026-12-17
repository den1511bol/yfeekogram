/*
 * Локальные имена контактов: видны только на этом телефоне, никуда не отправляются. Разработчик: @yfeeeee
 * Имена разделены по аккаунтам: ключ содержит id владельца аккаунта, поэтому
 * переименования одного аккаунта не видны другому (в т.ч. после выхода и входа
 * другого пользователя в тот же слот). Старые записи без ключа аккаунта
 * ("n" + userId) намеренно не читаются.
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

    // Ключ только для текущего аккаунта; 0 (не вошли / конфиг не загружен) — fail-closed.
    private static String key(long userId) {
        long ownerId = UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
        if (ownerId == 0) {
            return null;
        }
        return "n" + ownerId + "_" + userId;
    }

    public static String name(long userId) {
        SharedPreferences s = p();
        String k = key(userId);
        if (s == null || k == null) {
            return null;
        }
        String v = s.getString(k, null);
        return v == null || v.isEmpty() ? null : v;
    }

    public static void setName(long userId, String v) {
        SharedPreferences s = p();
        String k = key(userId);
        if (s != null && k != null) {
            SharedPreferences.Editor e = s.edit();
            // Чистим старую запись без ключа аккаунта, чтобы она не воскресла.
            e.remove("n" + userId);
            if (v == null || v.trim().isEmpty()) {
                e.remove(k);
            } else {
                e.putString(k, v.trim());
            }
            e.apply();
        }
    }
}
