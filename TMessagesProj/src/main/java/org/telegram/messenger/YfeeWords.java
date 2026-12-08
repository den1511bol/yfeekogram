/*
 * Подсказки слов для клавиатуры Yfeekogram: встроенный словарь плюс слова, которые человек пишет сам.
 * Словарь живёт только на устройстве. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class YfeeWords {
    private static final String RU = "привет пока здравствуй здравствуйте спасибо пожалуйста извини извините хорошо отлично ладно нормально конечно "
            + "наверное возможно сейчас сегодня завтра вчера потом позже уже ещё очень тоже также всегда никогда иногда часто редко быстро медленно "
            + "почему зачем когда где куда откуда как что кто какой какая какое какие сколько чей который которая которые потому поэтому чтобы если "
            + "тогда пока пускай хочу хочешь хотел хотела хотим хотят могу можешь может можем можно нельзя надо нужно должен должна буду будешь будет "
            + "будем будут было были была был есть нет да не ни или либо но однако только лишь даже вообще совсем просто прямо почти около через после "
            + "перед между среди без для про при над под вокруг рядом далеко близко здесь тут там везде нигде всё все всех всем всеми всего вся "
            + "я ты он она оно мы вы они меня тебя его её нас вас их мне тебе ему ей нам вам им мной тобой нами вами ими мой моя моё мои твой твоя "
            + "твоё твои наш наша наше наши ваш ваша ваше ваши свой своя своё свои сам сама само сами этот эта это эти тот та то те такой такая такое "
            + "такие один одна одно одни два две три четыре пять шесть семь восемь девять десять сто тысяча человек люди друг подруга друзья семья мама "
            + "папа брат сестра дом работа учёба школа университет институт магазин улица город страна мир время день ночь утро вечер неделя месяц год "
            + "жизнь любовь дело вопрос ответ проблема решение идея мысль слово текст сообщение чат канал группа бот сообщения написать написал написала "
            + "напиши напишу ответить ответил ответила отвечай скажи сказать сказал сказала говорить говорю говоришь говорит смотреть смотри смотрю "
            + "посмотри слушать слушай слушаю делать делаю делаешь делает сделал сделала сделай идти иду идёшь идёт пойдём пошёл пошла приходи приду "
            + "придёшь прийти пришёл пришла жду ждать подожди подождите знаю знаешь знает знать понимаю понял поняла понятно думаю думаешь думает "
            + "думать помню помнить помоги помочь помощь нравится нравишься любить люблю любишь скучаю скучать спать спишь сплю проснулся встал "
            + "ехать еду едешь приехал приехала дойти дошёл дошла вернуться вернусь вернёшься купить купил купила взять возьму дать дай даю "
            + "отправить отправил отправила отправь получить получил получила открыть открой закрыть включить выключить звонить позвони позвоню "
            + "созвонимся встретиться встретимся увидимся увидимся скоро сразу снова опять ещё раз раза много мало больше меньше лучше хуже самый "
            + "красиво красивый красивая круто классно супер прикольно смешно грустно весело страшно обидно жаль наконец кстати например значит "
            + "поэтому однако впрочем зато хотя пока ладно окей ок давай давайте поехали пойдём пошли погнали спокойной ночи доброе утро добрый день "
            + "добрый вечер удачи счастья здоровья поздравляю праздник подарок телефон приложение клиент телеграм фото видео музыка песня игра фильм "
            + "деньги цена платить оплата карта банк вода еда обед ужин завтрак кофе чай погода дождь снег солнце холодно жарко тепло";
    private static final String EN = "the be to of and a in that have it for not on with he as you do at this but his by from they we say her she or an will my one all would "
            + "there their what so up out if about who get which go me when make can like time no just him know take people into year your good some could "
            + "them see other than then now look only come its over think also back after use two how our work first well way even new want because any "
            + "these give day most us hello hi hey thanks thank please sorry okay yes yeah nope maybe sure right really very much more less where why "
            + "today tomorrow yesterday tonight morning night love friend friends message messages write wrote send sent call phone later soon always "
            + "never sometimes again still already should would might must need needs wanted going gonna wanna let lets great nice cool awesome";
    private static volatile SharedPreferences prefs;
    private static volatile String[] ruList, enList;
    private static final Map<String, Integer> learned = new HashMap<>();
    private static boolean loaded;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_words", Context.MODE_PRIVATE);
        }
        return r;
    }

    private static synchronized void ensure() {
        if (loaded) {
            return;
        }
        loaded = true;
        ruList = RU.split(" ");
        enList = EN.split(" ");
        SharedPreferences s = p();
        if (s != null) {
            for (Map.Entry<String, ?> e : s.getAll().entrySet()) {
                if (e.getValue() instanceof Integer) {
                    learned.put(e.getKey(), (Integer) e.getValue());
                }
            }
        }
    }

    public static synchronized void learn(String word) {
        try {
            ensure();
            if (word == null) {
                return;
            }
            String w = word.toLowerCase(Locale.ROOT);
            if (w.length() < 3 || w.length() > 24) {
                return;
            }
            Integer c = learned.get(w);
            int n = c == null ? 1 : c + 1;
            learned.put(w, n);
            SharedPreferences s = p();
            if (s != null) {
                s.edit().putInt(w, n).apply();
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    public static synchronized void clearLearned() {
        learned.clear();
        SharedPreferences s = p();
        if (s != null) {
            s.edit().clear().apply();
        }
    }

    /** До трёх слов, начинающихся с prefix. Сначала свои частые, потом встроенные. */
    public static synchronized ArrayList<String> suggest(String prefix, boolean ru) {
        ArrayList<String> out = new ArrayList<>();
        try {
            ensure();
            if (prefix == null || prefix.isEmpty()) {
                return out;
            }
            String pre = prefix.toLowerCase(Locale.ROOT);
            boolean cap = Character.isUpperCase(prefix.charAt(0));
            boolean all = prefix.length() > 1 && prefix.equals(prefix.toUpperCase(Locale.ROOT));
            ArrayList<Map.Entry<String, Integer>> mine = new ArrayList<>();
            for (Map.Entry<String, Integer> e : learned.entrySet()) {
                if (e.getKey().startsWith(pre) && !e.getKey().equals(pre)) {
                    mine.add(e);
                }
            }
            java.util.Collections.sort(mine, (a, b) -> b.getValue() - a.getValue());
            for (Map.Entry<String, Integer> e : mine) {
                if (out.size() >= 3) {
                    break;
                }
                add(out, e.getKey(), cap, all);
            }
            String[] first = ru ? ruList : enList;
            String[] second = ru ? enList : ruList;
            for (String w : first) {
                if (out.size() >= 3) {
                    break;
                }
                if (w.startsWith(pre) && !w.equals(pre)) {
                    add(out, w, cap, all);
                }
            }
            for (String w : second) {
                if (out.size() >= 3) {
                    break;
                }
                if (w.startsWith(pre) && !w.equals(pre)) {
                    add(out, w, cap, all);
                }
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        return out;
    }

    private static void add(ArrayList<String> out, String w, boolean cap, boolean all) {
        String r = all ? w.toUpperCase(Locale.ROOT) : cap ? Character.toUpperCase(w.charAt(0)) + w.substring(1) : w;
        if (!out.contains(r)) {
            out.add(r);
        }
    }
}
