/*
 * Весёлые статусы набора вместо стандартных «печатает…», «отправляет фото…» и т. д.
 * Включается и выключается в настройках внешнего вида. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import java.util.HashMap;

public class YfeeFun {
    private static final HashMap<String, String> MAP = new HashMap<>();

    static {
        MAP.put("Typing", "пинает хуи");
        MAP.put("IsTyping", "пинает хуи");
        MAP.put("IsTypingGroup", "%1$s пинает хуи");
        MAP.put("SendingPhoto", "смотрит порнуху");
        MAP.put("IsSendingPhoto", "%1$s смотрит порнуху");
        MAP.put("SendingVideoStatus", "дрочит");
        MAP.put("IsSendingVideo", "%1$s дрочит");
        MAP.put("RecordingVideoStatus", "красуется на камеру");
        MAP.put("IsRecordingVideo", "%1$s красуется на камеру");
        MAP.put("RecordingRound", "корчит рожи в кружок");
        MAP.put("IsRecordingRound", "%1$s корчит рожи в кружок");
        MAP.put("RecordingAudio", "хрипит в микрофон");
        MAP.put("IsRecordingAudio", "%1$s хрипит в микрофон");
        MAP.put("SendingAudio", "орёт на весь дом");
        MAP.put("IsSendingAudio", "%1$s орёт на весь дом");
        MAP.put("SendingFile", "тащит гору хлама");
        MAP.put("IsSendingFile", "%1$s тащит гору хлама");
        MAP.put("SendingGame", "рубится вместо дел");
        MAP.put("IsSendingGame", "%1$s рубится вместо дел");
        MAP.put("SelectingContact", "ищет, кого послать");
        MAP.put("IsSelectingContact", "%1$s ищет, кого послать");
        MAP.put("SelectingLocation", "ищет, где спрятаться");
        MAP.put("IsSelectingLocation", "%1$s ищет, где спрятаться");
        MAP.put("ChoosingSticker", "выбирает, чем выпендриться");
        MAP.put("IsChoosingSticker", "%1$s выбирает, чем выпендриться");
    }

    public static boolean isEnabled() {
        try {
            return YfeeLook.getBool("fun_status", true);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Подмена строки по её имени, либо null, если подменять нечего. */
    public static String override(String key) {
        if (key == null || !isEnabled()) {
            return null;
        }
        return MAP.get(key);
    }
}
