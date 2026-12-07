/*
 * Избранные реакции: выбранные эмодзи всегда в начале списка реакций. Разработчик: @yfeeeee
 */
package org.telegram.ui.Components;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.Reactions.ReactionsLayoutInBubble;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

public class YfeeReactions {
    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_react", Context.MODE_PRIVATE);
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

    public static List<String> favorites() {
        ArrayList<String> list = new ArrayList<>();
        SharedPreferences s = p();
        if (s == null) {
            return list;
        }
        String raw = s.getString("fav", "");
        for (String t : raw.split("\n")) {
            if (!t.isEmpty()) {
                list.add(t);
            }
        }
        return list;
    }

    public static String favoritesText() {
        StringBuilder sb = new StringBuilder();
        for (String f : favorites()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(f);
        }
        return sb.toString();
    }

    /** Разбор строки: обычные эмодзи подряд или через пробел, премиум по id: animated_123456. */
    public static void setFavoritesFromText(String text) {
        SharedPreferences s = p();
        if (s == null) {
            return;
        }
        ArrayList<String> out = new ArrayList<>();
        try {
            String src = text == null ? "" : text.trim();
            for (String part : src.split("\\s+")) {
                if (part.isEmpty()) {
                    continue;
                }
                if (part.startsWith("animated_")) {
                    try {
                        Long.parseLong(part.substring(9));
                        if (!out.contains(part)) {
                            out.add(part);
                        }
                    } catch (NumberFormatException ignore) {
                    }
                    continue;
                }
                BreakIterator it = BreakIterator.getCharacterInstance();
                it.setText(part);
                int start = it.first();
                for (int end = it.next(); end != BreakIterator.DONE; start = end, end = it.next()) {
                    String g = part.substring(start, end);
                    int cp = g.codePointAt(0);
                    if (!Character.isLetterOrDigit(cp) && !Character.isWhitespace(cp) && !out.contains(g) && out.size() < 20) {
                        out.add(g);
                    }
                }
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        s.edit().putString("fav", String.join("\n", out)).apply();
    }

    /** Список реакций с избранными в начале (только там, где разрешены любые реакции). */
    public static List<ReactionsLayoutInBubble.VisibleReaction> apply(int account, MessageObject msg, List<ReactionsLayoutInBubble.VisibleReaction> list) {
        try {
            if (!isEnabled() || msg == null || list == null) {
                return list;
            }
            List<String> fav = favorites();
            if (fav.isEmpty()) {
                return list;
            }
            long did = msg.getDialogId();
            if (did < 0) {
                TLRPC.ChatFull full = MessagesController.getInstance(account).getChatFull(-did);
                if (full == null || !(full.available_reactions instanceof TLRPC.TL_chatReactionsAll)) {
                    return list;
                }
            }
            ArrayList<ReactionsLayoutInBubble.VisibleReaction> out = new ArrayList<>();
            ArrayList<String> seen = new ArrayList<>();
            for (String f : fav) {
                out.add(ReactionsLayoutInBubble.VisibleReaction.fromEmojicon(f));
                seen.add(f);
            }
            for (ReactionsLayoutInBubble.VisibleReaction r : list) {
                String key = r.emojicon != null ? r.emojicon : "animated_" + r.documentId;
                if (!seen.contains(key)) {
                    out.add(r);
                }
            }
            return out;
        } catch (Throwable t) {
            FileLog.e(t);
            return list;
        }
    }
}
