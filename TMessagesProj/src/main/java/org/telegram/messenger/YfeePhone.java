/*
 * Скрытие номера телефона на экране: в шапке настроек и в профилях. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

public class YfeePhone {
    public static boolean isEnabled() {
        try {
            return YfeeLook.getBool("hide_phone", true);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Заменяет цифры в середине номера на точки: остаются код страны и две последние цифры. */
    public static String mask(String formatted) {
        try {
            if (formatted == null || !isEnabled()) {
                return formatted;
            }
            int total = 0;
            for (int i = 0; i < formatted.length(); i++) {
                if (Character.isDigit(formatted.charAt(i))) {
                    total++;
                }
            }
            if (total <= 4) {
                return formatted;
            }
            StringBuilder sb = new StringBuilder();
            int seen = 0;
            for (int i = 0; i < formatted.length(); i++) {
                char c = formatted.charAt(i);
                if (Character.isDigit(c)) {
                    seen++;
                    sb.append(seen <= 1 || seen > total - 2 ? c : '\u2022');
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        } catch (Throwable t) {
            return formatted;
        }
    }
}
