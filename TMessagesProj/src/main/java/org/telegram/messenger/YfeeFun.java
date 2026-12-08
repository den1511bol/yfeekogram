/*
 * Весёлые статусы набора вместо стандартных «печатает…», «отправляет фото…» и т. д.
 * У каждого статуса несколько вариантов, они меняются сами раз в ~20 секунд.
 * Включается и выключается в настройках внешнего вида. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import java.util.HashMap;

public class YfeeFun {
    private static final HashMap<String, String[]> MAP = new HashMap<>();

    private static void put(String key, String... variants) {
        MAP.put(key, variants);
    }

    static {
        put("Typing", "яростно пинает хуи", "долбит клаву хуем", "строчит хуйню с пеной у рта", "насилует клавиатуру");
        put("IsTyping", "%1$s яростно пинает хуи", "%1$s долбит клаву хуем", "%1$s строчит хуйню с пеной у рта", "%1$s насилует клавиатуру");
        put("SendingPhoto", "смотрит жёсткую порнуху", "разглядывает чужие сиськи", "дрочит глазами на фото", "рассматривает порево в 4K");
        put("IsSendingPhoto", "%1$s смотрит жёсткую порнуху", "%1$s разглядывает чужие сиськи", "%1$s дрочит глазами на фото", "%1$s рассматривает порево в 4K");
        put("SendingVideoStatus", "дрочит как не в себя", "трёт до мозолей", "дрочит под одеялом", "кончает на видео");
        put("IsSendingVideo", "%1$s дрочит как не в себя", "%1$s трёт до мозолей", "%1$s дрочит под одеялом", "%1$s кончает на видео");
        put("RecordingVideoStatus", "снимает порево на камеру", "светит хуем в объектив", "записывает домашнее порно", "снимает себя голым");
        put("IsRecordingVideo", "%1$s снимает порево на камеру", "%1$s светит хуем в объектив", "%1$s записывает домашнее порно", "%1$s снимает себя голым");
        put("RecordingRound", "корчит ебало в кружок", "показывает ебало крупным планом", "корчит рожи как дебил", "пялится в камеру как маньяк");
        put("IsRecordingRound", "%1$s корчит ебало в кружок", "%1$s показывает ебало крупным планом", "%1$s корчит рожи как дебил", "%1$s пялится в камеру как маньяк");
        put("RecordingAudio", "стонет в микрофон как шлюха", "хрипит от дрочки в микрофон", "орёт в микрофон с членом в руке", "сопит как бык");
        put("IsRecordingAudio", "%1$s стонет в микрофон как шлюха", "%1$s хрипит от дрочки в микрофон", "%1$s орёт в микрофон с членом в руке", "%1$s сопит как бык");
        put("SendingAudio", "орёт как резаный", "воет как больной ублюдок", "стонет на весь дом", "хрюкает в аудио");
        put("IsSendingAudio", "%1$s орёт как резаный", "%1$s воет как больной ублюдок", "%1$s стонет на весь дом", "%1$s хрюкает в аудио");
        put("SendingFile", "тащит свою хуйню", "пихает файл в жопу", "заливает кучу дерьма", "сливает порнуху");
        put("IsSendingFile", "%1$s тащит свою хуйню", "%1$s пихает файл в жопу", "%1$s заливает кучу дерьма", "%1$s сливает порнуху");
        put("SendingGame", "дрочит в игрушки вместо жизни", "рубится вместо ебли", "задрачивает катку до одури", "страдает хуйнёй в игре");
        put("IsSendingGame", "%1$s дрочит в игрушки вместо жизни", "%1$s рубится вместо ебли", "%1$s задрачивает катку до одури", "%1$s страдает хуйнёй в игре");
        put("SelectingContact", "ищет, кого нахуй послать", "выбирает, кому подкинуть хуйню", "перебирает шлюх в контактах", "ищет жертву для спама");
        put("IsSelectingContact", "%1$s ищет, кого нахуй послать", "%1$s выбирает, кому подкинуть хуйню", "%1$s перебирает шлюх в контактах", "%1$s ищет жертву для спама");
        put("SelectingLocation", "ищет, где проебаться", "выбирает, где спрятать труп", "ищет, куда съебаться", "ищет бордель поближе");
        put("IsSelectingLocation", "%1$s ищет, где проебаться", "%1$s выбирает, где спрятать труп", "%1$s ищет, куда съебаться", "%1$s ищет бордель поближе");
        put("ChoosingSticker", "выбирает стикер, чтоб выебнуться", "ищет, чем бы себя опозорить", "перебирает говно-стикеры", "ищет стикер пожирнее");
        put("IsChoosingSticker", "%1$s выбирает стикер, чтоб выебнуться", "%1$s ищет, чем бы себя опозорить", "%1$s перебирает говно-стикеры", "%1$s ищет стикер пожирнее");
        put("IsTyping", "яростно пинает хуи", "долбит клаву хуем", "строчит хуйню с пеной у рта", "насилует клавиатуру");
        put("IsTypingGroup", "%1$s яростно пинает хуи", "%1$s долбит клаву хуем", "%1$s строчит хуйню с пеной у рта", "%1$s насилует клавиатуру");
        put("AreTyping", "пинают хуи", "дрочат друг на друга", "долбят клаву хором");
        put("AreTypingGroup", "%1$s пинают хуи вместе", "%1$s дрочат хором", "%1$s устроили оргию в чате");
        put("AndMoreTyping_one", "и ещё %1$d дрочат хором", "и ещё %1$d присоединились к оргии");
        put("AndMoreTyping_other", "и ещё %1$d дрочат хором", "и ещё %1$d присоединились к оргии");
        put("AndMoreTypingGroup_one", "%1$s и ещё %2$d дрочат хором", "%1$s и ещё %2$d устроили оргию");
        put("AndMoreTypingGroup_other", "%1$s и ещё %2$d дрочат хором", "%1$s и ещё %2$d устроили оргию");
        put("EnjoyngAnimations", "кончает на %1$s", "дрочит на %1$s", "течёт от %1$s");
        put("IsEnjoyngAnimations", "%1$s кончает на %2$s", "%1$s дрочит на %2$s", "%1$s течёт от %2$s");
        // кнопки и надписи интерфейса (в настройках внешнего вида можно вернуть обычный язык)
        put("TypeMessage", "пиши, блядь", "ну пиши уже, сука", "говори, не мнись, блядь", "чё молчишь, пиши, ебать");
        put("Message", "Писать, блядь");
        put("SendMessage", "Послать сообщением");
        put("Send", "Отправить нахуй");
        put("VoipEndCall", "Послать нахуй и сбросить");
        put("Call", "Дозвониться, сука");
        put("VideoCall", "Показать ебало");
        put("VoipAnswerCall", "Ответить, блядь");
        put("Calling", "Какая-то мразь звонит...");
        put("VoipBusy", "Занято, подожди, сука");
        put("BlockUser", "Кинуть в чёрный список нахуй");
        put("BlockContact", "Кинуть в чёрный список нахуй");
        put("Block", "НА ХУЙ");
        put("Unblock", "Простить, так и быть");
        put("BlockedUsers", "Заблокированные уроды");
        put("AddToContacts", "Взять в контакты, блядь");
        put("AddContact", "Взять в контакты, блядь");
        put("ShareContact", "Слить контакт");
        put("DeleteChatUser", "Снести чат нахуй");
        put("DeleteAndExit", "Съебаться из группы и снести");
        put("ClearHistory", "Затереть всю хуйню");
        put("ClearHistoryCache", "Выкинуть из кэша");
        put("ReportChat", "Настучать на ублюдка");
        put("LeaveChannel", "Съебаться из канала");
        put("AddMember", "Затащить ещё одного");
        put("Delete", "Снести нахуй");
        put("Reply", "Ответить, блядь");
        put("Forward", "Переслать хуйню");
        put("ForwardTo", "Переслать этому...");
        put("Copy", "Содрать");
        put("Edit", "Переделать");
        put("Mute", "Заткнуть");
        put("Unmute", "Дать пиздеть");
        put("MuteNotifications", "Заткнуть навсегда");
        put("NotificationsMuted", "Заткнут");
        put("Archive", "Спрятать нахуй");
        put("ChatArchived", "Чат спрятан нахуй.");
        put("ArchivedChats", "Спрятанные чаты");
        put("SavedMessages", "Мои заначки");
        put("InviteFriends", "Позвать дружков");
        put("NewGroup", "Новая помойка");
        put("NewChannel", "Новый канал для пиздежа");
        put("NewSecretChat", "Тайный пиздёж");
        put("Calls", "Звонки, блядь");
        put("Contacts", "Мои знакомые");
        put("SearchFriends", "Найти нужную сволочь");
        put("Search", "Искать, блядь");
        put("Cancel", "Отъебись");
        put("Save", "Сохранить, сука");
        put("Done", "Готово, блядь");
        put("FloodWait", "Дохуя попыток, подожди, мудила");
        // статусы «в сети» и подключения
        put("Online", "в сети, дрочит в телеге", "онлайн и пинает хуи", "в сети, сидит голый", "онлайн, смотрит порнуху");
        put("Lately", "недавно дрочил", "недавно дёргал хуй", "был недавно, наверняка дрочил");
        put("WithinAWeek", "на неделе сливал порнуху", "на этой неделе дрочил как заведённый");
        put("WithinAMonth", "в этом месяце дрочил, потом сдох", "месяц назад кончал в телегу");
        put("ALongTimeAgo", "давно сдох", "сдох и не воскрес", "давно не дрочил, умер");
        put("Invisible", "прячется, дрочит втихаря", "скрылся, чтобы подрочить");
        put("LastSeenFormatted", "дрочил %1$s", "кончал %1$s");
        put("LastSeenDateFormatted", "дрочил %1$s", "кончал %1$s");
        put("LastSeenNow", "кончил только что", "дрочит прямо сейчас");
        put("Connecting", "ищет, куда воткнуть сеть...", "лезет в сеть без смазки...");
        put("WaitingForNetwork", "ждёт, пока интернет встанет...", "ждёт, пока сеть возбудится...");
        put("ConnectingToProxy", "лезет через прокси без смазки");
        put("Updating", "обновляется, как хуй по утрам...", "накачивается данными...");
    }

    private static volatile long enabledAt;
    private static volatile boolean enabledCached = true;

    public static boolean isEnabled() {
        try {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - enabledAt > 2000) {
                enabledCached = YfeeLook.getBool("fun_status", true);
                enabledAt = now;
            }
            return enabledCached;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Подмена строки по её имени (или номеру ресурса), либо null, если подменять нечего. */
    public static String override(String key, int res) {
        if (key == null && res != 0) {
            key = nameOf(res);
        }
        if (key == null) {
            return null;
        }
        String[] v = MAP.get(key);
        if (v == null || v.length == 0 || !isEnabled()) {
            return null;
        }
        int i = (int) (((System.currentTimeMillis() / 20000L) + (key.replace("Is", "").hashCode() & 0x7fffffff)) % v.length);
        return v[i];
    }

    private static final java.util.concurrent.ConcurrentHashMap<Integer, String> NAMES = new java.util.concurrent.ConcurrentHashMap<>();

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
