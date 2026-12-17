/*
 * Внешний вид Yfeekogram: свои цвета элементов и мелкие настройки. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.util.SparseIntArray;

import org.telegram.ui.ActionBar.Theme;

import java.util.Locale;

public class YfeeLook {
    /** Элемент оформления: ключ настройки, название, цвета темы, на которые он влияет. */
    public static class Item {
        public final String id, title;
        final int[] keys;

        Item(String id, String title, int... keys) {
            this.id = id;
            this.title = title;
            this.keys = keys;
        }
    }

    public static final Item[] ITEMS = {
            new Item("accent", "Акцент (кнопки, переключатели, заголовки)", Theme.key_chats_actionBackground, Theme.key_featuredStickers_addButton,
                    Theme.key_windowBackgroundWhiteBlueHeader, Theme.key_switch2TrackChecked, Theme.key_chats_unreadCounter,
                    Theme.key_chat_messagePanelSend, Theme.key_dialogTextBlue, Theme.key_windowBackgroundWhiteValueText, Theme.key_chat_replyPanelLine),
            new Item("press", "Акцент: нажатие", Theme.key_chats_actionPressedBackground),
            new Item("bar", "Верхняя панель", Theme.key_actionBarDefault),
            new Item("bar_text", "Текст верхней панели", Theme.key_actionBarDefaultTitle),
            new Item("bg", "Фон списков и экранов", Theme.key_windowBackgroundWhite),
            new Item("gray", "Фон между блоками", Theme.key_windowBackgroundGray),
            new Item("text", "Основной текст", Theme.key_windowBackgroundWhiteBlackText, Theme.key_chats_name),
            new Item("sub", "Второстепенный текст", Theme.key_chats_message),
            new Item("out", "Мои сообщения", Theme.key_chat_outBubble, Theme.key_chat_outBubbleGradient1),
            new Item("out2", "Мои сообщения: второй цвет (градиент)", Theme.key_chat_outBubbleGradient2, Theme.key_chat_outBubbleGradient3),
            new Item("in", "Чужие сообщения", Theme.key_chat_inBubble),
            new Item("out_text", "Текст моих сообщений", Theme.key_chat_messageTextOut),
            new Item("in_text", "Текст чужих сообщений", Theme.key_chat_messageTextIn),
            new Item("out_link", "Ссылки в моих", Theme.key_chat_messageLinkOut),
            new Item("in_link", "Ссылки в чужих", Theme.key_chat_messageLinkIn),
            new Item("panel", "Панель ввода", Theme.key_chat_messagePanelBackground),
            new Item("panel_text", "Текст в панели ввода", Theme.key_chat_messagePanelText),
            new Item("wall", "Обои переписки (цвет)", Theme.key_chat_wallpaper),
    };

    /** Готовые наборы: порядок значений как в ITEMS (пусто = не менять). */
    public static final String[] PRESET_NAMES = {"Yfee красный", "Тёмный кармин", "Закат", "Неон-фиолет", "Изумруд", "Лёд"};
    private static final String[][] PRESETS = {
            {"#e72b43", "#ae182d", "#180a0e", "#ffe4e8", "#10080b", "#090508", "#f7e9ed", "#bca4ad", "#852239", "#46111f", "#28191f", "#fff4f6", "#f3e5e9", "#ffd9e0", "#ff8397", "#1c1016", "#f7e9ed", "#0b0609"},
            {"#c2102a", "#8e0c1f", "#14070a", "#f5d4d8", "#0e0607", "#070303", "#ecd0d3", "#8c6e72", "#6e0e1c", "#440811", "#1c1012", "#ffffff", "#e0cacc", "#ffd9dc", "#ff5a6c", "#150a0c", "#ecd0d3", ""},
            {"#ff6a2b", "#d94f17", "#1c0d08", "#ffe3d2", "#150a06", "#0d0604", "#f6e1d6", "#a58472", "#a8431a", "#682910", "#2a1710", "#ffffff", "#ecd9cd", "#ffe3d2", "#ffa070", "#1c0f0a", "#f6e1d6", ""},
            {"#a020f0", "#7d14c0", "#10081a", "#ecd0ff", "#0c0612", "#07030c", "#e8d6f6", "#8a76a0", "#60109a", "#3b095f", "#1a1026", "#ffffff", "#e0cdf0", "#ecd0ff", "#c88aff", "#120a1c", "#e8d6f6", ""},
            {"#12b866", "#0b8c4d", "#06130c", "#d0ffe2", "#050f09", "#030906", "#d6f0e0", "#76a088", "#0a7040", "#064527", "#102618", "#ffffff", "#cdeedb", "#d0ffe2", "#6bf0a4", "#08160e", "#d6f0e0", ""},
            {"#1aa8d8", "#1088b0", "#061218", "#d0f4ff", "#050d12", "#03090c", "#d6eef6", "#7699a8", "#0a6a8a", "#064155", "#102228", "#ffffff", "#cde6f0", "#d0f4ff", "#6bd0f0", "#08141a", "#d6eef6", ""},
    };

    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_look", Context.MODE_PRIVATE);
        }
        return r;
    }

    public static String getColor(String id) {
        SharedPreferences s = p();
        return s == null ? "" : s.getString("c_" + id, "");
    }

    public static void setColor(String id, String hex) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putString("c_" + id, hex == null ? "" : hex.trim()).apply();
            patVersion++;
        }
    }

    public static boolean getBool(String key, boolean def) {
        SharedPreferences s = p();
        return s == null ? def : s.getBoolean(key, def);
    }

    public static void setBool(String key, boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean(key, v).apply();
            patVersion++;
        }
    }

    public static void applyPreset(int index) {
        String[] row = PRESETS[Math.floorMod(index, PRESETS.length)];
        for (int i = 0; i < ITEMS.length; i++) {
            setColor(ITEMS[i].id, row[i]);
        }
        refresh();
    }

    /** Обои Yfeekogram: тёмный фон и узор из значка в его родных цветах. */
    public static void applyWallpaperPreset() {
        setColor("wall", "#0c0607");
        setStr("pat_c1", "#f2f2f2");
        setStr("pat_c2", "#e0192b");
        setInt("pat_type", 14);
        setInt("pat_alpha", 14);
        // Respect explicit animation preference; new installations are static by default. @yfeeeee
        setBool("pat_chat", true);
        setBool("pat_list", true);
        setBool("pat_other", true);
        refresh();
    }

    private static android.graphics.drawable.ColorDrawable plainDrawable;

    /** Обои Telegram по умолчанию заменяем однотонным фоном: узор рисуем сами. null — не трогать. */
    public static android.graphics.drawable.Drawable plainWallpaper() {
        try {
            String slug = Theme.getSelectedBackgroundSlug();
            // «d» — обои Telegram по умолчанию, «t» — обои, вшитые в тему (у Yfeekogram они есть): оба заменяем
            if (!cosmicEnabled() || !getBool("wall_plain", true) || !(Theme.DEFAULT_BACKGROUND_SLUG.equals(slug) || Theme.THEME_BACKGROUND_SLUG.equals(slug))) {
                return null;
            }
            int c = Theme.getColor(Theme.key_chat_wallpaper);
            if (plainDrawable == null || plainDrawable.getColor() != c) {
                plainDrawable = new android.graphics.drawable.ColorDrawable(c);
            }
            return plainDrawable;
        } catch (Throwable t) {
            return null;
        }
    }

    // ---- расположение и формы ----
    public static boolean hideArchive() {
        return getBool("hide_archive", false);
    }

    /** 0 — круг, 1 — мягкий квадрат, 2 — почти квадрат. */
    public static int avatarShape() {
        return Math.max(0, Math.min(2, getInt("avatar_shape", 0)));
    }

    public static int shapedRadius(int round) {
        switch (avatarShape()) {
            case 1:
                return round * 55 / 100;
            case 2:
                return round * 22 / 100;
            default:
                return round;
        }
    }

    /** Наклон сообщений в градусах (0..6): свои вправо, чужие влево. */
    public static int tilt() {
        return Math.max(0, Math.min(6, getInt("msg_tilt", 0)));
    }

    public static void resetColors() {
        for (Item it : ITEMS) {
            setColor(it.id, "");
        }
        refresh();
    }

    public static void refresh() {
        try {
            Theme.refreshThemeColors();
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    public static int parse(String hex, int def) {
        if (hex == null) {
            return def;
        }
        String t = hex.trim();
        if (t.isEmpty()) {
            return def;
        }
        if (!t.startsWith("#")) {
            t = "#" + t;
        }
        try {
            return Color.parseColor(t);
        } catch (Throwable e) {
            return def;
        }
    }

    private static volatile float[] accentHsv;
    private static volatile String accentSrc = "";

    private static void ensureInit(SharedPreferences s) {
        if (!s.contains("init")) { // первый запуск: красный набор по умолчанию
            SharedPreferences.Editor e = s.edit();
            for (int i = 0; i < ITEMS.length; i++) {
                e.putString("c_" + ITEMS[i].id, PRESETS[0][i]);
            }
            e.putBoolean("init", true).apply();
        }
        // @yfeeeee: мягкая палитра своих сообщений (винный → сливовый градиент); меняем только если цвета не трогали
        if (!s.contains("pal2")) {
            SharedPreferences.Editor e = s.edit();
            if ("#8a1220".equalsIgnoreCase(s.getString("c_out", "")) && "#550b13".equalsIgnoreCase(s.getString("c_out2", ""))) {
                e.putString("c_out", "#8a1c45").putString("c_out2", "#3d1250");
            }
            e.putBoolean("pal2", true).apply();
        }
        // Refresh only the exact old stock pair; never overwrite custom colours.
        if (!s.contains("crimson_pal1")) {
            SharedPreferences.Editor e = s.edit();
            if ("#8a1c45".equalsIgnoreCase(s.getString("c_out", "")) && "#3d1250".equalsIgnoreCase(s.getString("c_out2", ""))) {
                e.putString("c_out", PRESETS[0][8]).putString("c_out2", PRESETS[0][9]);
            }
            e.putBoolean("crimson_pal1", true).apply();
        }
    }

    private static float[] accent() {
        SharedPreferences s = p();
        if (s != null) {
            ensureInit(s);
        }
        String hex = s == null ? "" : s.getString("c_accent", "");
        if (hex.isEmpty()) {
            return null;
        }
        if (!hex.equals(accentSrc)) {
            int c = parse(hex, 0);
            if (c == 0) {
                accentHsv = null;
            } else {
                float[] h = new float[3];
                Color.colorToHSV(c, h);
                accentHsv = h;
            }
            accentSrc = hex;
        }
        return accentHsv;
    }

    // Cosmetic controls only; explicit preferences are retained when classic mode is enabled. @yfeeeee
    public static boolean cosmicEnabled() { return getBool("cosmic_enabled", true); }
    public static boolean panelsEnabled() { return cosmicEnabled() && getBool("cosmic_panels", true); }
    public static boolean showPeerProfile() { return getBool("cosmic_peer_profile", true); }
    /** Switch appearance without deleting custom cosmetic preferences. @yfeeeee */
    public static void applyInterfaceStyle(int mode) {
        Theme.ThemeInfo target = Theme.getTheme(mode == 0 ? "Yfeekogram" : mode == 1 ? "Night" : "Blue");
        if (target == null) return;
        setBool("cosmic_enabled", mode == 0);
        Theme.applyTheme(target);
    }
    public static float effect(String key, int fallback) {
        return Math.max(0, Math.min(100, getInt(key, fallback))) / 100f;
    }
    public static boolean otherPatterns() { return cosmicEnabled() && getBool("pat_other", true); }
    public static int readableSecondary(int color, int foreground) {
        if (!cosmicEnabled()) return color;
        return androidx.core.graphics.ColorUtils.blendARGB(color, foreground, effect("cosmic_contrast", 60) * .55f);
    }

    public static boolean hasAccent() {
        return cosmicEnabled() && accent() != null;
    }

    /** Синие цвета интерфейса перекрашиваются в тон акцента (яркость и насыщенность сохраняются). */
    public static int shiftBlue(int color) {
        if (!cosmicEnabled()) return color;
        float[] a = accent();
        if (a == null) {
            return color;
        }
        float[] h = new float[3];
        Color.colorToHSV(color, h);
        if (h[0] >= 195f && h[0] <= 255f && h[1] > 0.25f) {
            h[0] = a[0];
            h[1] = Math.min(1f, Math.max(h[1], a[1] * 0.85f));
            return Color.HSVToColor(Color.alpha(color), h);
        }
        return color;
    }

    /** Накладывает свои цвета на готовую таблицу темы (вызывается из Theme.refreshThemeColors). */
    public static void overrideColors(SparseIntArray colors) {
        SharedPreferences s = p();
        if (s == null || colors == null) {
            return;
        }
        ensureInit(s);
        if (!cosmicEnabled()) return;
        for (Item it : ITEMS) {
            String hex = s.getString("c_" + it.id, "");
            if (hex.isEmpty()) {
                continue;
            }
            int c = parse(hex, 0);
            if (c == 0) {
                continue;
            }
            c |= 0xff000000;
            for (int k : it.keys) {
                colors.put(k, c);
            }
        }
        // Composer contrast is independent of secondary-label tuning. @yfeeeee
        if (panelsEnabled()) {
            colors.put(Theme.key_chat_messagePanelText, 0xffffffff);
            colors.put(Theme.key_chat_messagePanelHint, 0xffd5bfd3);
            colors.put(Theme.key_chat_messagePanelCursor, 0xffffffff);
            colors.put(Theme.key_chat_messagePanelIcons, 0xffefe0ed);
            // Common sheets, menus and navigation share the same restrained cosmic palette.
            colors.put(Theme.key_chat_emojiPanelBackground, 0xff1b1120);
            colors.put(Theme.key_chat_emojiPanelIcon, 0xffc7b3c9);
            colors.put(Theme.key_chat_emojiPanelIconSelected, 0xfff17b9a);
            colors.put(Theme.key_chat_emojiPanelEmptyText, 0xffc7b3c9);
            colors.put(Theme.key_actionBarDefaultSubmenuBackground, 0xff251421);
            colors.put(Theme.key_actionBarDefaultSubmenuItem, 0xfff8edf7);
            colors.put(Theme.key_actionBarDefaultSubmenuItemIcon, 0xffe6cce3);
            colors.put(Theme.key_actionBarDefaultSubmenuSeparator, 0xff48283e);
            colors.put(Theme.key_glass_tabUnselected, 0xffc7b3c9);
            colors.put(Theme.key_glass_tabSelected, 0xfff17b9a);
            colors.put(Theme.key_glass_tabSelectedText, 0xffffe7f2);
        }
        // Keep semantic colors intact; increase the readability of secondary labels.
        int fg = colors.get(Theme.key_windowBackgroundWhiteBlackText, Theme.getDefaultColor(Theme.key_windowBackgroundWhiteBlackText));
        int[] labels = {Theme.key_windowBackgroundWhiteGrayText, Theme.key_windowBackgroundWhiteGrayText2,
                Theme.key_windowBackgroundWhiteGrayText3, Theme.key_windowBackgroundWhiteGrayText4,
                Theme.key_dialogTextGray2, Theme.key_chats_date, Theme.key_chats_message,
                Theme.key_actionBarDefaultSubtitle};
        for (int key : labels) {
            colors.put(key, readableSecondary(colors.get(key, Theme.getDefaultColor(key)), fg));
        }
        // Синяя подсветка только у inline-кнопок ботов под сообщениями: primary и
        // default-inline возвращаем синий Telegram после yfeeShift, который
        // перекрашивал его в красный акцент и подсветки не было видно.
        // Обычные UI-кнопки, микрофон и кружок отправки/записи остаются красными.
        colors.put(Theme.key_chat_msgIvButtonPrimaryIn, 0xff229af0);
        colors.put(Theme.key_chat_msgIvButtonPrimaryInPressed, 0xff1e88d3);
        colors.put(Theme.key_chat_msgIvButtonPrimaryInText, 0xffffffff);
        colors.put(Theme.key_chat_msgIvButtonPrimaryOut, 0xff229af0);
        colors.put(Theme.key_chat_msgIvButtonPrimaryOutPressed, 0xff1e88d3);
        colors.put(Theme.key_chat_msgIvButtonPrimaryOutText, 0xffffffff);
        colors.put(Theme.key_chat_msgIvButtonDefaultInlineIn, 0x19298acf);
        colors.put(Theme.key_chat_msgIvButtonDefaultInlineInPressed, 0x28298acf);
        colors.put(Theme.key_chat_msgIvButtonDefaultInlineInText, 0xff298acf);
        colors.put(Theme.key_chat_msgIvButtonDefaultInlineOut, 0x19298acf);
        colors.put(Theme.key_chat_msgIvButtonDefaultInlineOutPressed, 0x28298acf);
        colors.put(Theme.key_chat_msgIvButtonDefaultInlineOutText, 0xff298acf);

    }

    // ---------- узоры
    private static volatile int patVersion = 0;

    public static int patternVersion() {
        return patVersion;
    }

    public static int getInt(String key, int def) {
        SharedPreferences s = p();
        return s == null ? def : s.getInt(key, def);
    }

    public static void setInt(String key, int v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putInt(key, v).apply();
            patVersion++;
        }
    }

    public static void setPatternColor(String hex) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putString("pat_color", hex == null ? "" : hex.trim()).apply();
            patVersion++;
        }
    }

    public static String patternColorHex() {
        SharedPreferences s = p();
        return s == null ? "" : s.getString("pat_color", "");
    }

    public static int patternType() {
        if (!cosmicEnabled()) return 0;
        SharedPreferences s = p();
        if (s != null && !s.getBoolean("cosmic_pattern_migrated", false)) {
            SharedPreferences.Editor e = s.edit();
            // The previous stock halftone survived app updates. Keep other selected patterns.
            if (s.getInt("pat_type", 14) == 13) {
                e.putInt("pat_type", 14).putBoolean("pat_other", true);
            }
            e.putBoolean("cosmic_pattern_migrated", true).apply();
            patVersion++;
        }
        if (s != null && !s.getBoolean("pat_anim_off_v2", false)) {
            // @yfeeeee: older builds enabled background motion by default; it is heavy, so reset it once (opt-in now).
            s.edit().putBoolean("pat_anim", false).putBoolean("pat_anim_off_v2", true).apply();
            patVersion++;
        }
        return Math.max(0, Math.min(14, getInt("pat_type", 14)));
    }

    public static int patternScale() {
        return Math.floorMod(getInt("pat_scale", 1), 3);
    }

    public static int patternAlpha() {
        return getInt("pat_alpha", 14);
    }

    public static String getStr(String key) {
        SharedPreferences s = p();
        return s == null ? "" : s.getString(key, "");
    }

    public static void setStr(String key, String v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putString(key, v == null ? "" : v.trim()).apply();
            patVersion++;
        }
    }

    /** Цвет «тела» буквы в узоре-значке и цвет росчерка: по умолчанию как в значке приложения. */
    public static int patternBodyColor() {
        return parse(getStr("pat_c1"), 0xffd8d8d8) | 0xff000000;
    }

    public static int patternStreakColor() {
        return parse(getStr("pat_c2"), 0xffe0192b) | 0xff000000;
    }

    public static boolean listBlocks() {
        return cosmicEnabled() && getBool("list_blocks", true);
    }

    public static int patternColor() {
        int a = parse(getColor("accent"), 0xffe0192b);
        // по умолчанию — приглушённый тёмный оттенок акцента, чтобы узор не бил по глазам
        int def = Color.rgb((int) (Color.red(a) * 0.55f), (int) (Color.green(a) * 0.55f), (int) (Color.blue(a) * 0.55f));
        return parse(patternColorHex(), def) | 0xff000000;
    }

    // ---------- время сообщений
    private static final java.text.SimpleDateFormat SEC24 = new java.text.SimpleDateFormat("HH:mm:ss", Locale.US);
    private static final java.text.SimpleDateFormat SEC12 = new java.text.SimpleDateFormat("h:mm:ss a", Locale.US);

    /** Время сообщения: с секундами, если включено. Сервер отдаёт даты с точностью до секунды. */
    public static String time(long millis, String normal) {
        if (!getBool("time_seconds", false)) {
            return normal;
        }
        java.text.SimpleDateFormat f = android.text.format.DateFormat.is24HourFormat(ApplicationLoader.applicationContext) ? SEC24 : SEC12;
        synchronized (f) {
            return f.format(new java.util.Date(millis));
        }
    }

    private static final java.text.SimpleDateFormat FULL = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.US);
    private static final java.text.SimpleDateFormat FULL_MS = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss.SSS", Locale.US);

    /** Полная дата с секундами; миллисекунды — только для того, что записано на этом телефоне. */
    public static String full(long millis, boolean withMs) {
        java.text.SimpleDateFormat f = withMs ? FULL_MS : FULL;
        synchronized (f) {
            return f.format(new java.util.Date(millis));
        }
    }
}
