/*
 * Примерное время захода: когда Telegram скрывает точное «был(а) в сети», показываем,
 * когда человека видели онлайн или когда он последний раз писал нам. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;

public class YfeeSeen {
    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_seen", Context.MODE_PRIVATE);
        }
        return r;
    }

    public static boolean isEnabled() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("enabled", true);
    }

    public static void setEnabled(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("enabled", v).apply();
        }
    }

    /** Запомнить момент, когда человека видели в сети (секунды). */
    public static void record(long userId, int time) {
        try {
            SharedPreferences s = p();
            if (s == null || userId <= 0 || time <= 0) {
                return;
            }
            if (time > s.getInt("u" + userId, 0)) {
                s.edit().putInt("u" + userId, time).apply();
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    private static int lastIncoming(int account, long userId) {
        try {
            ArrayList<MessageObject> list = MessagesController.getInstance(account).dialogMessage.get(userId);
            if (list != null) {
                for (MessageObject m : list) {
                    if (m != null && m.messageOwner != null && !m.isOutOwner() && m.messageOwner.date > 0) {
                        return m.messageOwner.date;
                    }
                }
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        return 0;
    }

    /** Дописывает к скрытому статусу «примерно в 14:20», если есть данные. */
    public static String decorate(int account, TLRPC.User user, String base) {
        try {
            if (!isEnabled() || user == null || user.id <= 0 || user.bot) {
                return base;
            }
            SharedPreferences s = p();
            int seen = s == null ? 0 : s.getInt("u" + user.id, 0);
            seen = Math.max(seen, lastIncoming(account, user.id));
            if (seen <= 0) {
                return base;
            }
            long ms = seen * 1000L;
            Calendar now = Calendar.getInstance();
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(ms);
            String when;
            String time = LocaleController.getInstance().getFormatterDay().format(new Date(ms));
            if (now.get(Calendar.YEAR) == c.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)) {
                when = "сегодня в " + time;
            } else if (now.get(Calendar.YEAR) == c.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) - 1 == c.get(Calendar.DAY_OF_YEAR)) {
                when = "вчера в " + time;
            } else {
                when = LocaleController.getInstance().getFormatterDayMonth().format(new Date(ms)) + " в " + time;
            }
            return base + " · примерно " + when;
        } catch (Throwable t) {
            FileLog.e(t);
            return base;
        }
    }
}
