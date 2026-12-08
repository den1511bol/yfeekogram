/*
 * Весёлые статусы набора вместо стандартных «печатает…», «отправляет фото…» и т. д.
 * Включается и выключается в настройках внешнего вида. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import java.util.HashMap;

public class YfeeFun {
    private static final HashMap<String, String> MAP = new HashMap<>();

    static {
        MAP.put("Typing", "яростно пинает хуи");
        MAP.put("IsTyping", "%1$s яростно пинает хуи");
        MAP.put("SendingPhoto", "смотрит жёсткую порнуху");
        MAP.put("IsSendingPhoto", "%1$s смотрит жёсткую порнуху");
        MAP.put("SendingVideoStatus", "дрочит как не в себя");
        MAP.put("IsSendingVideo", "%1$s дрочит как не в себя");
        MAP.put("RecordingVideoStatus", "снимает порево на камеру");
        MAP.put("IsRecordingVideo", "%1$s снимает порево на камеру");
        MAP.put("RecordingRound", "корчит ебало в кружок");
        MAP.put("IsRecordingRound", "%1$s корчит ебало в кружок");
        MAP.put("RecordingAudio", "стонет в микрофон как шлюха");
        MAP.put("IsRecordingAudio", "%1$s стонет в микрофон как шлюха");
        MAP.put("SendingAudio", "орёт как резаный");
        MAP.put("IsSendingAudio", "%1$s орёт как резаный");
        MAP.put("SendingFile", "тащит свою хуйню");
        MAP.put("IsSendingFile", "%1$s тащит свою хуйню");
        MAP.put("SendingGame", "дрочит в игрушки вместо жизни");
        MAP.put("IsSendingGame", "%1$s дрочит в игрушки вместо жизни");
        MAP.put("SelectingContact", "ищет, кого нахуй послать");
        MAP.put("IsSelectingContact", "%1$s ищет, кого нахуй послать");
        MAP.put("SelectingLocation", "ищет, где проебаться");
        MAP.put("IsSelectingLocation", "%1$s ищет, где проебаться");
        MAP.put("ChoosingSticker", "выбирает стикер, чтоб выебнуться");
        MAP.put("IsChoosingSticker", "%1$s выбирает стикер, чтоб выебнуться");
        MAP.put("IsTyping", "яростно пинает хуи");
        MAP.put("IsTypingGroup", "%1$s яростно пинает хуи");
        // несколько человек, реакции и анимации
        MAP.put("AreTyping", "пинают хуи");
        MAP.put("AreTypingGroup", "%1$s пинают хуи вместе");
        MAP.put("AndMoreTyping_one", "и ещё %1$d дрочат хором");
        MAP.put("AndMoreTyping_other", "и ещё %1$d дрочат хором");
        MAP.put("AndMoreTypingGroup_one", "%1$s и ещё %2$d дрочат хором");
        MAP.put("AndMoreTypingGroup_other", "%1$s и ещё %2$d дрочат хором");
        MAP.put("EnjoyngAnimations", "кончает на %1$s");
        MAP.put("IsEnjoyngAnimations", "%1$s кончает на %2$s");
    }

    public static boolean isEnabled() {
        try {
            return YfeeLook.getBool("fun_status", true);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Подмена строки по её имени, либо null, если подменять нечего. */
    public static String override(String key, int res) {
        if (!isEnabled()) {
            return null;
        }
        if (key == null && res != 0) {
            key = nameOf(res);
        }
        return key == null ? null : MAP.get(key);
    }

    private static final java.util.HashMap<Integer, String> NAMES = new java.util.HashMap<>();

    private static String nameOf(int res) {
        try {
            String n = NAMES.get(res);
            if (n == null) {
                n = ApplicationLoader.applicationContext.getResources().getResourceEntryName(res);
                NAMES.put(res, n);
            }
            return n;
        } catch (Throwable t) {
            return null;
        }
    }
}
