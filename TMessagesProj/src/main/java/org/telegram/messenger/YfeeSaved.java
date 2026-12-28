/*
 * Локальный архив сообщений Yfeekogram: копия каждого полученного сообщения, пометка удалённых,
 * история правок, копии медиа удалённых сообщений. Данные только на устройстве.
 * Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.text.TextUtils;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.SparseArray;

import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class YfeeSaved {

    public static class Item {
        public long uid;
        public int mid;
        public long fromId;
        public int date;
        public boolean out;
        public boolean deleted;
        public int deletedAt;
        public int editDate;
        public int editsCount;
        public String text;
        public String kind;
        public String mediaPath;
    }

    public static class Edit {
        public int date;
        public String oldText;
    }

    private static final SparseArray<SQLiteDatabase> DBS = new SparseArray<>();
    // @yfeeeee: владелец открытой базы слота (userId; 0 = старая база по слоту до логина).
    // Архив ключуется userId, а не слотом: перелогин в другой слот архив не «теряет»,
    // а другой аккаунт в том же слоте не видит чужие удалёнки.
    private static final SparseArray<Long> DB_OWNER = new SparseArray<>();
    // один аккаунт может сидеть в двух слотах: соединение на файл общее, иначе SQLITE_BUSY
    private static final java.util.Map<Long, SQLiteDatabase> DB_BY_OWNER = new java.util.HashMap<>();

    private static long ownerId(int account) {
        try {
            return UserConfig.getInstance(account).getClientUserId();
        } catch (Throwable t) {
            return 0;
        }
    }
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_saved", Context.MODE_PRIVATE);
        }
        return r;
    }

    // ---- настройки ----
    public static boolean isEnabled() {
        SharedPreferences s = p();
        return s == null || (s.getBoolean("enabled", true) && YfeePlugins.master());
    }

    public static void setEnabled(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("enabled", v).apply();
        }
    }

    public static boolean keepMedia() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("keep_media", true);
    }

    public static void setKeepMedia(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("keep_media", v).apply();
        }
    }

    public static int mediaLimitMb() {
        SharedPreferences s = p();
        return s == null ? 50 : s.getInt("media_limit_mb", 50);
    }

    public static void setMediaLimitMb(int v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putInt("media_limit_mb", v).apply();
        }
    }

    public static boolean deleteForAllDefault() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("def_delete_all", true);
    }

    public static void setDeleteForAllDefault(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("def_delete_all", v).apply();
        }
    }

    public static boolean defaultSaveOnDelete() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("def_save", true);
    }

    public static void setDefaultSaveOnDelete(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("def_save", v).apply();
        }
    }

    // сообщения, которые пользователь удалил со снятой галочкой «сохранить у себя»
    private static final java.util.Set<String> DONT_KEEP = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    private static String key(int account, long uid, int mid) {
        // владелец в ключе: призраки/кэш одного аккаунта не протекают в другой в том же слоте
        return account + ":" + ownerId(account) + ":" + uid + ":" + mid;
    }

    private static final java.util.Set<String> KEEP_SELF = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    /** Галочка «Сохранить у себя» стояла: сообщение остаётся в переписке и после своего удаления. */
    public static void keepOnDelete(int account, long uid, List<Integer> mids) {
        if (mids == null) {
            return;
        }
        for (Integer mid : mids) {
            String k = key(account, uid, mid);
            DONT_KEEP.remove(k);
            KEEP_SELF.add(k);
        }
        // @yfeeeee: флаг в базу, иначе после перезапуска своё удалённое с галочкой
        // не отличить от удалённого собеседником при ре-инжекте в чат
        final ArrayList<Integer> copy = new ArrayList<>(mids);
        EXECUTOR.execute(() -> {
            try {
                SQLiteDatabase d = db(account);
                if (d == null) {
                    return;
                }
                for (Integer mid : copy) {
                    d.execSQL("UPDATE saved SET self_deleted=0 WHERE uid=? AND mid=?", new Object[]{uid, mid});
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
        });
    }

    public static void dontKeep(int account, long uid, List<Integer> mids) {
        if (mids == null) {
            return;
        }
        for (Integer mid : mids) {
            DONT_KEEP.add(key(account, uid, mid));
        }
    }

    // ---- удалённые остаются в переписке полупрозрачными ----
    private static final java.util.Set<String> GHOSTS = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    private static final java.util.Set<String> SELF_DELETED = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    // слот -> userId, для которого список призраков уже загружен (смена аккаунта в слоте = перезагрузка)
    private static final java.util.Map<Integer, Long> GHOSTS_LOADED = new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean keepInChat() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("keep_chat", true);
    }

    public static void setKeepInChat(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("keep_chat", v).apply();
        }
    }

    /** Пользователь сам удалил эти сообщения: из переписки они исчезают как обычно (в архиве остаются). */
    public static void noteSelfDelete(int account, long uid, List<Integer> mids) {
        if (mids == null) {
            return;
        }
        for (Integer mid : mids) {
            SELF_DELETED.add(key(account, uid, mid));
        }
        // @yfeeeee: персистентно, иначе ре-инжект после перезапуска воскресит в чате
        // сообщения, которые удалил сам пользователь без галочки «сохранить у себя».
        // Галочка (KEEP_SELF) ставится из диалога удаления раньше этого вызова и имеет приоритет.
        final ArrayList<Integer> copy = new ArrayList<>(mids);
        EXECUTOR.execute(() -> {
            try {
                SQLiteDatabase d = db(account);
                if (d == null) {
                    return;
                }
                for (Integer mid : copy) {
                    if (!KEEP_SELF.contains(key(account, uid, mid))) {
                        d.execSQL("UPDATE saved SET self_deleted=1 WHERE uid=? AND mid=?", new Object[]{uid, mid});
                    }
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
        });
    }

    /** Удалил собеседник (или чат): оставляем сообщение в переписке полупрозрачным. */
    public static boolean shouldKeepInChat(int account, long uid, int mid) {
        if (!isEnabled() || !keepInChat() || mid <= 0) {
            return false;
        }
        // удаления в личке/обычных группах приходят с uid=0: настоящий диалог ищем по mid
        long realUid = uid != 0 ? uid : resolveUid(account, mid);
        if (realUid == 0) {
            return false;
        }
        String k = key(account, realUid, mid);
        if (DONT_KEEP.contains(k)) {
            return false;
        }
        if (KEEP_SELF.contains(k)) {
            return hasContent(account, realUid, mid);
        }
        if (SELF_DELETED.contains(k) || isSelfDeletedInDb(account, realUid, mid)) {
            return false;
        }
        return hasContent(account, realUid, mid);
    }

    private static boolean isSelfDeletedInDb(int account, long uid, int mid) {
        try {
            SQLiteDatabase d = db(account);
            if (d == null) {
                return false;
            }
            Cursor c = d.rawQuery("SELECT self_deleted FROM saved WHERE uid=? AND mid=?",
                    new String[]{String.valueOf(uid), String.valueOf(mid)});
            try {
                return c.moveToFirst() && c.getInt(0) != 0;
            } finally {
                c.close();
            }
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        }
    }

    // @yfeeeee: резолв mid->диалог, сделанный синхронно до удаления строки из основной БД;
    // асинхронный onDeleted потом берёт отсюда, когда строки в основной БД уже может не быть
    private static final java.util.Map<String, Long> RESOLVED = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Настоящий uid по mid для удалений без диалога (updateDeleteMessages: личка и обычные группы,
     * там mid глобальный на аккаунт). Канальные сообщения с тем же mid не подходят — своя нумерация.
     * Порядок: кэш синхронного резолва -> основная БД (строка ещё цела в момент удаления,
     * она авторитетна: несколько кандидатов в архиве — обычно следы миграции группы в супергруппу)
     * -> архив. Раньше при нескольких кандидатах в архиве сдавались (return 0) и удалённое терялось.
     */
    private static long resolveUid(int account, int mid) {
        if (mid <= 0) {
            return 0;
        }
        String cacheKey = account + ":" + ownerId(account) + ":" + mid;
        Long cached = RESOLVED.get(cacheKey);
        if (cached != null && cached != 0) {
            return cached;
        }
        long found = 0;
        try {
            // 1) основная БД: неканальный mid глобален, строка там ровно одна
            ArrayList<TLRPC.Message> inMain = MessagesStorage.getInstance(account).yfeeMessagesByMid(mid);
            java.util.HashSet<Long> mainUids = new java.util.HashSet<>();
            for (TLRPC.Message m : inMain) {
                if (m.dialog_id != 0) {
                    mainUids.add(m.dialog_id);
                }
            }
            if (mainUids.size() == 1) {
                found = mainUids.iterator().next();
            } else {
                // 2) архив: единственный кандидат, либо пересечение с основной БД,
                // либо (строки в основной уже нет) самый свежий не удалённый кандидат
                SQLiteDatabase d = db(account);
                if (d != null) {
                    Cursor c = d.rawQuery("SELECT uid, deleted, date FROM saved WHERE mid=? AND (is_channel IS NULL OR is_channel=0) AND uid!=0 ORDER BY deleted ASC, date DESC",
                            new String[]{String.valueOf(mid)});
                    try {
                        ArrayList<Long> candidates = new ArrayList<>();
                        while (c.moveToNext()) {
                            long u = c.getLong(0);
                            if (!candidates.contains(u)) {
                                candidates.add(u);
                            }
                        }
                        if (candidates.size() == 1) {
                            found = candidates.get(0);
                        } else if (candidates.size() > 1) {
                            ArrayList<Long> both = new ArrayList<>();
                            for (Long u : candidates) {
                                if (mainUids.contains(u)) {
                                    both.add(u);
                                }
                            }
                            // пересечение одно — точно оно; пересечения нет (основная строка уже снесена) —
                            // берём первого по сортировке (не удалённый, самый свежий): лучше призрак
                            // в вероятно верном чате, чем потерянное удалённое. Эвристика, честно.
                            found = both.size() == 1 ? both.get(0) : candidates.get(0);
                        }
                    } finally {
                        c.close();
                    }
                }
                if (found == 0 && mainUids.size() > 1) {
                    found = mainUids.iterator().next();
                }
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        if (found != 0) {
            if (RESOLVED.size() > 10000) {
                RESOLVED.clear(); // кэш только для гонки синхронный/асинхронный путь, не архив
            }
            RESOLVED.put(cacheKey, found);
        }
        return found;
    }

    /**
     * @yfeeeee: перед удалением строки из основной БД добираем в архив то, чего там ещё нет
     * (история грузилась до включения архива, архив не успел, blob у старой строки пустой).
     * Вызывается синхронно из markMessagesAsDeleted до удаления; upsert встанет в очередь
     * EXECUTOR раньше onDeleted, порядок сохраняется.
     */
    public static void captureBeforeDelete(int account, long uid, List<Integer> mids) {
        try {
            if (!isEnabled() || mids == null || mids.isEmpty()) {
                return;
            }
            SQLiteDatabase d = db(account);
            if (d == null) {
                return;
            }
            // что уже в архиве с blob — одним запросом на батч (массовое удаление не должно тормозить)
            java.util.HashSet<Integer> haveBlob = new java.util.HashSet<>();
            if (uid != 0) {
                StringBuilder in = new StringBuilder();
                for (Integer mid : mids) {
                    if (mid != null && mid > 0) {
                        if (in.length() > 0) {
                            in.append(',');
                        }
                        in.append(mid.intValue());
                    }
                }
                if (in.length() > 0) {
                    Cursor c = d.rawQuery("SELECT mid FROM saved WHERE uid=? AND blob IS NOT NULL AND mid IN (" + in + ")",
                            new String[]{String.valueOf(uid)});
                    try {
                        while (c.moveToNext()) {
                            haveBlob.add(c.getInt(0));
                        }
                    } finally {
                        c.close();
                    }
                }
            }
            ArrayList<TLRPC.Message> toSave = new ArrayList<>();
            for (Integer mid : mids) {
                if (mid == null || mid <= 0 || haveBlob.contains(mid)) {
                    continue;
                }
                long realUid = uid != 0 ? uid : resolveUid(account, mid);
                if (realUid == 0 || DONT_KEEP.contains(key(account, realUid, mid))) {
                    continue;
                }
                if (uid == 0) {
                    Cursor c = d.rawQuery("SELECT blob IS NULL FROM saved WHERE uid=? AND mid=?",
                            new String[]{String.valueOf(realUid), String.valueOf(mid)});
                    try {
                        if (c.moveToFirst() && c.getInt(0) == 0) {
                            continue;
                        }
                    } finally {
                        c.close();
                    }
                }
                TLRPC.Message m = MessagesStorage.getInstance(account).yfeeMessage(realUid, mid);
                if (m != null) {
                    toSave.add(m);
                }
            }
            if (!toSave.isEmpty()) {
                onMessages(account, toSave);
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    /** Текст для цитаты при ответе на удалённое сообщение: не длиннее 200 символов, дальше «…». */
    public static String quoteText(MessageObject m) {
        if (m == null) {
            return null;
        }
        String t = m.messageOwner != null ? m.messageOwner.message : null;
        if (TextUtils.isEmpty(t) && m.messageText != null) {
            t = m.messageText.toString();
        }
        if (TextUtils.isEmpty(t)) {
            return null;
        }
        t = t.trim().replace('\n', ' ');
        final int max = 200;
        if (t.length() > max) {
            t = t.substring(0, max).trim() + "…";
        }
        return t;
    }

    private static final java.util.concurrent.ConcurrentHashMap<String, Boolean> CONTENT = new java.util.concurrent.ConcurrentHashMap<>();

    /** В архиве есть текст или медиа этого сообщения (пустые заглушки в переписке не оставляем). */
    private static boolean hasContent(int account, long uid, int mid) {
        String k = key(account, uid, mid);
        Boolean c = CONTENT.get(k);
        if (c != null) {
            return c;
        }
        try {
            SQLiteDatabase d = db(account);
            if (d == null) {
                return true; // при любой ошибке оставляем, как раньше, но в кэш не кладём
            }
            Cursor cur = d.rawQuery("SELECT text, kind FROM saved WHERE uid=? AND mid=?", new String[]{String.valueOf(uid), String.valueOf(mid)});
            try {
                if (!cur.moveToFirst()) {
                    // строки ещё нет (архив мог не успеть/история ещё не грузилась): не кэшируем,
                    // иначе появившееся позже содержимое навсегда останется «пустым»
                    return true;
                }
                String t = cur.getString(0), kind = cur.getString(1);
                boolean has = !TextUtils.isEmpty(t) || !TextUtils.isEmpty(kind);
                CONTENT.put(k, has);
                return has;
            } finally {
                cur.close();
            }
        } catch (Throwable t) {
            FileLog.e(t);
            return true;
        }
    }

    public static void markGhost(int account, long uid, List<Integer> mids) {
        if (mids == null) {
            return;
        }
        for (Integer mid : mids) {
            // uid=0 (удаление в личке/обычной группе): призрака вешаем на настоящий диалог,
            // иначе isGhost с реальным dialog_id его никогда не найдёт
            long realUid = uid != 0 ? uid : resolveUid(account, mid);
            if (realUid != 0) {
                GHOSTS.add(key(account, realUid, mid));
            }
        }
    }

    public static boolean isGhost(int account, long uid, int mid) {
        loadGhosts(account);
        return GHOSTS.contains(key(account, uid, mid));
    }

    /** Читаем список удалённых заранее, в фоне, чтобы переписка не ждала базу. */
    public static void preloadAll() {
        try {
            EXECUTOR.execute(() -> {
                for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                    if (UserConfig.getInstance(a).isClientActivated()) {
                        loadGhosts(a);
                    }
                }
            });
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    private static final Object GHOSTS_LOCK = new Object();

    private static void loadGhosts(final int account) {
        long owner = ownerId(account);
        Long loaded = GHOSTS_LOADED.get(account);
        if (loaded != null && loaded == owner) {
            return;
        }
        synchronized (GHOSTS_LOCK) {
            loaded = GHOSTS_LOADED.get(account);
            if (loaded != null && loaded == owner) {
                return;
            }
            try {
                SQLiteDatabase d = db(account);
                if (d == null) {
                    return; // не помечаем загруженным: попробуем ещё раз позже
                }
                // свои удалённые без галочки призраками не становятся
                Cursor c = d.rawQuery("SELECT uid, mid FROM saved WHERE deleted=1 AND (self_deleted IS NULL OR self_deleted=0)", null);
                try {
                    while (c.moveToNext()) {
                        GHOSTS.add(key(account, c.getLong(0), c.getInt(1)));
                    }
                } finally {
                    c.close();
                }
                // помечаем только после успешной загрузки, иначе сбой/гонка с preload
                // навсегда оставляли список призраков пустым или неполным
                GHOSTS_LOADED.put(account, owner);
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }
    }

    // ---- база ----
    /**
     * @yfeeeee: файл архива по userId аккаунта (yfee_saved_u<userId>.db), а не по слоту:
     * перелогин в другой слот находит тот же архив, другой аккаунт в том же слоте — свой.
     * Старый файл по слоту (yfee_saved_<slot>.db) не теряем: если файла по userId ещё нет —
     * переименовываем старый в него (владелец старого архива при этом считается текущим
     * аккаунтом слота — точнее восстановить нельзя, раньше архив и так жил по слоту);
     * если оба есть — один раз сливаем старый в новый (INSERT OR IGNORE + флаги удалённости),
     * старый файл не удаляем. До логина (userId=0) работаем со старым файлом по слоту.
     */
    private static SQLiteDatabase db(int account) {
        synchronized (DBS) {
            long owner = ownerId(account);
            SQLiteDatabase d = DBS.get(account);
            Long openOwner = DB_OWNER.get(account);
            if (d != null && d.isOpen() && openOwner != null && openOwner == owner) {
                return d;
            }
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            if (owner != 0) {
                SQLiteDatabase shared = DB_BY_OWNER.get(owner);
                if (shared != null && shared.isOpen()) {
                    DBS.put(account, shared);
                    DB_OWNER.put(account, owner);
                    return shared;
                }
            }
            // аккаунт в слоте сменился: старое соединение не закрываем (его может держать
            // другой слот того же аккаунта / фоновый исполнитель), просто переключаемся
            String legacyName = "yfee_saved_" + account + ".db";
            String name = owner != 0 ? "yfee_saved_u" + owner + ".db" : legacyName;
            boolean mergeLegacy = false;
            if (owner != 0) {
                File userFile = c.getDatabasePath(name);
                File legacyFile = c.getDatabasePath(legacyName);
                if (!userFile.exists() && legacyFile.exists()) {
                    File parent = userFile.getParentFile();
                    if (parent != null && !parent.exists()) {
                        parent.mkdirs();
                    }
                    if (!legacyFile.renameTo(userFile)) {
                        mergeLegacy = true; // переименовать не вышло — сольём после открытия
                    } else {
                        // журналы рядом с базой, если были
                        new File(legacyFile.getPath() + "-journal").renameTo(new File(userFile.getPath() + "-journal"));
                        new File(legacyFile.getPath() + "-wal").renameTo(new File(userFile.getPath() + "-wal"));
                        new File(legacyFile.getPath() + "-shm").renameTo(new File(userFile.getPath() + "-shm"));
                    }
                } else if (userFile.exists() && legacyFile.exists()) {
                    SharedPreferences s = p();
                    String flag = "merged_" + account + "_" + owner;
                    if (s == null || !s.getBoolean(flag, false)) {
                        mergeLegacy = true;
                    }
                }
            }
            d = c.openOrCreateDatabase(name, Context.MODE_PRIVATE, null);
            ensureSchema(d);
            if (mergeLegacy) {
                File legacyFile = c.getDatabasePath(legacyName);
                if (mergeFromFile(d, legacyFile)) {
                    SharedPreferences s = p();
                    if (s != null) {
                        s.edit().putBoolean("merged_" + account + "_" + owner, true).apply();
                    }
                }
            }
            DBS.put(account, d);
            DB_OWNER.put(account, owner);
            if (owner != 0) {
                DB_BY_OWNER.put(owner, d);
            }
            return d;
        }
    }

    private static void ensureSchema(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE IF NOT EXISTS saved (uid INTEGER, mid INTEGER, from_id INTEGER, date INTEGER, out INTEGER, "
                + "deleted INTEGER DEFAULT 0, deleted_at INTEGER DEFAULT 0, edit_date INTEGER DEFAULT 0, "
                + "text TEXT, kind TEXT, media_path TEXT, is_channel INTEGER DEFAULT 0, "
                + "blob BLOB, self_deleted INTEGER DEFAULT 0, PRIMARY KEY (uid, mid))");
        // миграции старых баз: колонок может не быть, старые строки не трогаем
        try {
            d.execSQL("ALTER TABLE saved ADD COLUMN is_channel INTEGER DEFAULT 0");
        } catch (Throwable ignore) {
        }
        try {
            // полная сериализация TLRPC.Message: entities, медиа-мета, reply/forward —
            // без неё призрак после сноса основной БД восстановить было не из чего
            d.execSQL("ALTER TABLE saved ADD COLUMN blob BLOB");
        } catch (Throwable ignore) {
        }
        try {
            d.execSQL("ALTER TABLE saved ADD COLUMN self_deleted INTEGER DEFAULT 0");
        } catch (Throwable ignore) {
        }
        d.execSQL("CREATE TABLE IF NOT EXISTS edits (uid INTEGER, mid INTEGER, edit_date INTEGER, old_text TEXT)");
        d.execSQL("CREATE INDEX IF NOT EXISTS edits_idx ON edits (uid, mid)");
        d.execSQL("CREATE INDEX IF NOT EXISTS saved_del ON saved (deleted, deleted_at)");
        d.execSQL("CREATE INDEX IF NOT EXISTS saved_mid ON saved (mid)");
        // ре-инжект призраков в батч истории: удалённые одного диалога в диапазоне mid
        d.execSQL("CREATE INDEX IF NOT EXISTS saved_uid_del_mid ON saved (uid, deleted, mid)");
    }

    private static java.util.HashSet<String> tableColumns(SQLiteDatabase d, String schema, String table) {
        java.util.HashSet<String> cols = new java.util.HashSet<>();
        Cursor c = d.rawQuery("PRAGMA " + schema + ".table_info(" + table + ")", null);
        try {
            while (c.moveToNext()) {
                cols.add(c.getString(1));
            }
        } finally {
            c.close();
        }
        return cols;
    }

    /**
     * Слияние архива из файла (старый файл по слоту / импорт) в открытую базу.
     * Существующие строки не затираем: добавляем недостающие, удалённость объединяем (OR),
     * пустой blob/media_path добираем из источника. Источник может быть старой схемы
     * без blob/self_deleted — тогда подставляем NULL/0.
     */
    private static boolean mergeFromFile(SQLiteDatabase d, File src) {
        if (src == null || !src.exists() || src.length() == 0) {
            return false;
        }
        boolean attached = false;
        try {
            d.execSQL("ATTACH DATABASE ? AS yfee_src", new Object[]{src.getAbsolutePath()});
            attached = true;
            java.util.HashSet<String> cols = tableColumns(d, "yfee_src", "saved");
            if (cols.isEmpty() || !cols.contains("uid") || !cols.contains("mid")) {
                return false;
            }
            String blob = cols.contains("blob") ? "blob" : "NULL";
            String selfDel = cols.contains("self_deleted") ? "self_deleted" : "0";
            String isChannel = cols.contains("is_channel") ? "is_channel" : "0";
            d.beginTransaction();
            try {
                d.execSQL("INSERT OR IGNORE INTO saved (uid, mid, from_id, date, out, deleted, deleted_at, edit_date, text, kind, media_path, is_channel, blob, self_deleted) "
                        + "SELECT uid, mid, from_id, date, out, deleted, deleted_at, edit_date, text, kind, media_path, " + isChannel + ", " + blob + ", " + selfDel + " FROM yfee_src.saved WHERE uid!=0 AND mid>0");
                d.execSQL("UPDATE saved SET deleted=1, deleted_at=CASE WHEN deleted_at=0 THEN (SELECT s.deleted_at FROM yfee_src.saved s WHERE s.uid=saved.uid AND s.mid=saved.mid) ELSE deleted_at END "
                        + "WHERE EXISTS (SELECT 1 FROM yfee_src.saved s WHERE s.uid=saved.uid AND s.mid=saved.mid AND s.deleted=1)");
                if (cols.contains("blob")) {
                    d.execSQL("UPDATE saved SET blob=(SELECT s.blob FROM yfee_src.saved s WHERE s.uid=saved.uid AND s.mid=saved.mid) "
                            + "WHERE blob IS NULL AND EXISTS (SELECT 1 FROM yfee_src.saved s WHERE s.uid=saved.uid AND s.mid=saved.mid AND s.blob IS NOT NULL)");
                }
                d.execSQL("UPDATE saved SET media_path=(SELECT s.media_path FROM yfee_src.saved s WHERE s.uid=saved.uid AND s.mid=saved.mid) "
                        + "WHERE (media_path IS NULL OR media_path='') AND EXISTS (SELECT 1 FROM yfee_src.saved s WHERE s.uid=saved.uid AND s.mid=saved.mid AND s.media_path IS NOT NULL AND s.media_path!='')");
                if (!tableColumns(d, "yfee_src", "edits").isEmpty()) {
                    d.execSQL("INSERT INTO edits (uid, mid, edit_date, old_text) SELECT uid, mid, edit_date, old_text FROM yfee_src.edits e "
                            + "WHERE NOT EXISTS (SELECT 1 FROM edits x WHERE x.uid=e.uid AND x.mid=e.mid AND x.edit_date=e.edit_date AND x.old_text IS e.old_text)");
                }
                d.setTransactionSuccessful();
            } finally {
                d.endTransaction();
            }
            return true;
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        } finally {
            if (attached) {
                try {
                    d.execSQL("DETACH DATABASE yfee_src");
                } catch (Throwable ignore) {
                }
            }
        }
    }

    private static String mediaKind(TLRPC.Message m) {
        if (m.media == null || m.media instanceof TLRPC.TL_messageMediaEmpty) {
            return null;
        }
        try {
            if (MessageObject.isVoiceMessage(m)) {
                return "голосовое";
            }
            if (MessageObject.isRoundVideoMessage(m)) {
                return "кружок";
            }
            if (MessageObject.isVideoMessage(m)) {
                return "видео";
            }
            if (MessageObject.isStickerMessage(m)) {
                return "стикер";
            }
            if (MessageObject.getPhoto(m) != null) {
                return "фото";
            }
            if (MessageObject.getDocument(m) != null) {
                return "файл";
            }
        } catch (Throwable ignore) {
        }
        return "медиа";
    }

    private static class Rec {
        long uid, from;
        int mid, date, editDate;
        boolean out, channel;
        String text, kind;
        byte[] blob;
    }

    /** Полная сериализация сообщения, как в основной БД (включая attachPath в хвосте). */
    private static byte[] serialize(TLRPC.Message m) {
        try {
            SerializedData data = new SerializedData(m.getObjectSize());
            m.serializeToStream(data);
            return data.toByteArray();
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    private static TLRPC.Message deserialize(byte[] blob, long owner) {
        if (blob == null || blob.length == 0) {
            return null;
        }
        try {
            SerializedData data = new SerializedData(blob);
            TLRPC.Message m = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
            if (m != null) {
                m.readAttachPath(data, owner);
            }
            return m;
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    /** Вызывается при каждом сохранении сообщений: копия новых, история правок изменённых. */
    public static void onMessages(int account, List<TLRPC.Message> messages) {
        try {
            if (!isEnabled() || messages == null || messages.isEmpty()) {
                return;
            }
            final ArrayList<Rec> recs = new ArrayList<>();
            for (TLRPC.Message m : messages) {
                if (m == null || m instanceof TLRPC.TL_messageEmpty || m.id <= 0) {
                    continue;
                }
                String kind = mediaKind(m);
                if ((m.message == null || m.message.isEmpty()) && kind == null) {
                    continue;
                }
                Rec r = new Rec();
                r.uid = MessageObject.getDialogId(m);
                if (r.uid == 0) {
                    continue; // без диалога строка потом только мешает резолву удалений по mid
                }
                r.channel = m.peer_id != null && m.peer_id.channel_id != 0;
                r.from = MessageObject.getFromChatId(m);
                r.mid = m.id;
                r.date = m.date;
                r.editDate = m.edit_date;
                r.out = m.out;
                r.text = m.message == null ? "" : m.message;
                r.kind = kind;
                // @yfeeeee: полная копия сообщения в архив со всех путей putMessages/истории,
                // иначе после сноса основной БД призрак не из чего восстановить
                r.blob = serialize(m);
                recs.add(r);
            }
            if (recs.isEmpty()) {
                return;
            }
            EXECUTOR.execute(() -> upsert(account, recs));
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    private static void upsert(int account, ArrayList<Rec> recs) {
        try {
            SQLiteDatabase d = db(account);
            if (d == null) {
                return;
            }
            d.beginTransaction();
            try {
                for (Rec r : recs) {
                    String oldText = null;
                    String oldKind = null;
                    int oldEdit = 0;
                    boolean oldChannel = false;
                    boolean exists = false;
                    boolean oldDeleted = false;
                    boolean oldBlobNull = true;
                    long oldFrom = 0;
                    int oldDate = 0;
                    boolean oldOut = false;
                    Cursor c = d.rawQuery("SELECT text, edit_date, kind, is_channel, deleted, blob IS NULL, from_id, date, out FROM saved WHERE uid=? AND mid=?", new String[]{String.valueOf(r.uid), String.valueOf(r.mid)});
                    try {
                        if (c.moveToFirst()) {
                            exists = true;
                            oldText = c.getString(0);
                            oldEdit = c.getInt(1);
                            oldKind = c.getString(2);
                            oldChannel = c.getInt(3) != 0;
                            oldDeleted = c.getInt(4) != 0;
                            oldBlobNull = c.getInt(5) != 0;
                            oldFrom = c.getLong(6);
                            oldDate = c.getInt(7);
                            oldOut = c.getInt(8) != 0;
                        }
                    } finally {
                        c.close();
                    }
                    if (!exists) {
                        ContentValues v = new ContentValues();
                        v.put("uid", r.uid);
                        v.put("mid", r.mid);
                        v.put("from_id", r.from);
                        v.put("date", r.date);
                        v.put("out", r.out ? 1 : 0);
                        v.put("edit_date", r.editDate);
                        v.put("text", r.text);
                        v.put("kind", r.kind);
                        v.put("is_channel", r.channel ? 1 : 0);
                        if (r.blob != null) {
                            v.put("blob", r.blob);
                        }
                        d.insertWithOnConflict("saved", null, v, SQLiteDatabase.CONFLICT_IGNORE);
                    } else {
                        boolean textChanged = oldText != null && !oldText.equals(r.text) && r.editDate >= oldEdit;
                        if (textChanged) {
                            ContentValues h = new ContentValues();
                            h.put("uid", r.uid);
                            h.put("mid", r.mid);
                            h.put("edit_date", oldEdit != 0 ? oldEdit : r.date);
                            h.put("old_text", oldText);
                            d.insert("edits", null, h);
                        }
                        ContentValues u = new ContentValues();
                        if (textChanged) {
                            u.put("text", r.text);
                            u.put("edit_date", r.editDate);
                        }
                        if (!TextUtils.equals(oldKind, r.kind)) {
                            u.put("kind", r.kind);
                        }
                        if (oldChannel != r.channel) {
                            // старые строки без флага чиним при повторной встрече сообщения (история/апдейт)
                            u.put("is_channel", r.channel ? 1 : 0);
                        }
                        if (r.blob != null && (oldBlobNull || (!oldDeleted && (textChanged || r.editDate > oldEdit)))) {
                            // добираем blob старым строкам и обновляем при правке; копию уже
                            // удалённого сообщения живой версией не затираем
                            u.put("blob", r.blob);
                        }
                        if (!oldDeleted && (oldFrom != r.from || oldDate != r.date || oldOut != r.out)) {
                            u.put("from_id", r.from);
                            u.put("date", r.date);
                            u.put("out", r.out ? 1 : 0);
                        }
                        if (u.size() > 0) {
                            d.update("saved", u, "uid=? AND mid=?", new String[]{String.valueOf(r.uid), String.valueOf(r.mid)});
                        }
                    }
                    // содержимое могло появиться/измениться — кэш hasContent больше не актуален
                    CONTENT.remove(key(account, r.uid, r.mid));
                }
                d.setTransactionSuccessful();
            } finally {
                d.endTransaction();
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    /** Сообщения удалены: помечаем (из базы не убираем). */
    public static void onDeleted(int account, long uid, List<Integer> mids) {
        try {
            if (!isEnabled() || mids == null || mids.isEmpty()) {
                return;
            }
            final ArrayList<Integer> copy = new ArrayList<>(mids);
            final int now = (int) (System.currentTimeMillis() / 1000);
            EXECUTOR.execute(() -> {
                try {
                    SQLiteDatabase d = db(account);
                    if (d == null) {
                        return;
                    }
                    d.beginTransaction();
                    try {
                        for (Integer mid : copy) {
                            // uid=0 — удаление в личке/обычной группе: настоящий диалог резолвим по mid,
                            // иначе UPDATE ... WHERE uid=0 бил в пустоту и удалённое не помечалось
                            long realUid = uid != 0 ? uid : resolveUid(account, mid);
                            if (realUid == 0) {
                                continue;
                            }
                            String k = key(account, realUid, mid);
                            if (DONT_KEEP.contains(k)) {
                                d.execSQL("DELETE FROM saved WHERE uid=? AND mid=?", new Object[]{realUid, mid});
                                d.execSQL("DELETE FROM edits WHERE uid=? AND mid=?", new Object[]{realUid, mid});
                                GHOSTS.remove(k);
                            } else {
                                boolean self = SELF_DELETED.contains(k) && !KEEP_SELF.contains(k);
                                d.execSQL("UPDATE saved SET deleted=1, deleted_at=CASE WHEN deleted=0 THEN ? ELSE deleted_at END, self_deleted=? WHERE uid=? AND mid=?",
                                        new Object[]{now, self ? 1 : 0, realUid, mid});
                                if (!self) {
                                    GHOSTS.add(k); // призрак сразу в памяти, без ожидания перезагрузки списка
                                } else {
                                    GHOSTS.remove(k);
                                }
                            }
                            CONTENT.remove(k);
                        }
                        d.setTransactionSuccessful();
                    } finally {
                        d.endTransaction();
                    }
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            });
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    /** Перед удалением файла сообщения копируем его в архив (если он скачан и небольшой). */
    public static void archiveFile(int account, TLRPC.Message message, File file) {
        try {
            if (!isEnabled() || !keepMedia() || message == null || file == null || !file.exists() || !file.isFile()) {
                return;
            }
            if (file.length() > mediaLimitMb() * 1024L * 1024L || file.length() == 0) {
                return;
            }
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return;
            }
            final long uid = MessageObject.getDialogId(message);
            if (DONT_KEEP.contains(key(account, uid, message.id))) {
                return;
            }
            long owner = ownerId(account);
            File dir = new File(c.getFilesDir(), "yfee_saved/" + (owner != 0 ? "u" + owner : String.valueOf(account)));
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            final File dest = new File(dir, uid + "_" + message.id + "_" + file.getName());
            if (!dest.exists()) {
                try (InputStream in = new FileInputStream(file); OutputStream out = new FileOutputStream(dest)) {
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                    }
                } catch (Throwable t) {
                    FileLog.e(t);
                    dest.delete();
                    return;
                }
            }
            ArrayList<TLRPC.Message> one = new ArrayList<>();
            one.add(message);
            onMessages(account, one);
            final int mid = message.id;
            EXECUTOR.execute(() -> {
                try {
                    SQLiteDatabase d = db(account);
                    if (d != null) {
                        d.execSQL("UPDATE saved SET media_path=? WHERE uid=? AND mid=? AND (media_path IS NULL OR media_path='')", new Object[]{dest.getAbsolutePath(), uid, mid});
                    }
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            });
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    /**
     * @yfeeeee: ре-инжект удалённых из архива в батч истории чата (как AyuGram): призрак
     * больше не зависит от строки основной БД — перезаход в чат, чистка кэша и перелогин
     * (архив по userId) его не сносят. Берём удалённые не-свои сообщения диалога с mid
     * в [minMid, maxMid], которых нет в батче. limit>0 — порционно (пустой чат: новейшие),
     * limit<=0 — все в диапазоне (индекс uid+deleted+mid, лишнего не читаем).
     * displayDialogId — диалог, в котором показываем (merge-диалог): призрак помечаем и на него.
     */
    public static ArrayList<TLRPC.Message> deletedInRange(int account, long uid, long displayDialogId, int minMid, int maxMid, java.util.Set<Integer> presentIds, int limit) {
        ArrayList<TLRPC.Message> out = new ArrayList<>();
        try {
            if (!isEnabled() || !keepInChat() || uid == 0 || minMid > maxMid) {
                return out;
            }
            SQLiteDatabase d = db(account);
            if (d == null) {
                return out;
            }
            long owner = ownerId(account);
            String sql = "SELECT mid, from_id, date, out, edit_date, text, kind, media_path, is_channel, blob FROM saved "
                    + "WHERE uid=? AND deleted=1 AND (self_deleted IS NULL OR self_deleted=0) AND mid>=? AND mid<=? "
                    + "AND ((text IS NOT NULL AND text!='') OR (kind IS NOT NULL AND kind!='') OR blob IS NOT NULL) "
                    + "ORDER BY mid DESC" + (limit > 0 ? " LIMIT " + limit : "");
            Cursor c = d.rawQuery(sql, new String[]{String.valueOf(uid), String.valueOf(minMid), String.valueOf(maxMid)});
            try {
                while (c.moveToNext()) {
                    int mid = c.getInt(0);
                    String k = key(account, uid, mid);
                    if (DONT_KEEP.contains(k)) {
                        continue;
                    }
                    // призрак помечаем и если сообщение ещё в батче (строка основной БД цела,
                    // в т.ч. merge-диалог, где loadGhosts знает только архивный uid)
                    GHOSTS.add(k);
                    if (displayDialogId != 0 && displayDialogId != uid) {
                        GHOSTS.add(key(account, displayDialogId, mid));
                    }
                    if (presentIds != null && presentIds.contains(mid)) {
                        continue;
                    }
                    TLRPC.Message m = deserialize(c.getBlob(9), owner);
                    if (m == null) {
                        // старая строка без blob: синтезируем текстового призрака из полей архива,
                        // медиа/entities у таких не восстановить, но текст в чате виден
                        m = synthMessage(uid, mid, c.getLong(1), c.getInt(2), c.getInt(3) != 0,
                                c.getInt(4), c.getString(5), c.getString(6), c.getInt(8) != 0);
                    }
                    if (m == null || m.id != mid) {
                        continue;
                    }
                    String mediaPath = c.getString(7);
                    if (mediaPath != null && !mediaPath.isEmpty() && new File(mediaPath).exists()) {
                        // копия файла из архива: оригинал после удаления могли снести из кэша
                        m.attachPath = mediaPath;
                    }
                    m.dialog_id = displayDialogId != 0 ? displayDialogId : uid;
                    m.unread = false;
                    m.mentioned = false;
                    m.media_unread = false;
                    m.pinned = false;
                    m.reply_markup = null; // кнопки удалённого сообщения мертвы
                    m.reactions = null;
                    m.send_state = 0;
                    out.add(m);
                }
            } finally {
                c.close();
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        return out;
    }

    private static TLRPC.Peer peerOf(long dialogId, boolean channel) {
        if (dialogId > 0) {
            TLRPC.TL_peerUser p = new TLRPC.TL_peerUser();
            p.user_id = dialogId;
            return p;
        }
        if (channel) {
            TLRPC.TL_peerChannel p = new TLRPC.TL_peerChannel();
            p.channel_id = -dialogId;
            return p;
        }
        TLRPC.TL_peerChat p = new TLRPC.TL_peerChat();
        p.chat_id = -dialogId;
        return p;
    }

    private static TLRPC.Message synthMessage(long uid, int mid, long fromId, int date, boolean out, int editDate, String text, String kind, boolean channel) {
        try {
            TLRPC.TL_message m = new TLRPC.TL_message();
            m.id = mid;
            m.peer_id = peerOf(uid, channel);
            m.from_id = fromId != 0 ? peerOf(fromId, false) : m.peer_id;
            m.date = date;
            m.out = out;
            m.edit_date = editDate;
            // медиа старой строки не восстановить: подпись вместо пустоты, иначе чат прячет пустых призраков
            m.message = text != null && !text.isEmpty() ? text : (kind != null && !kind.isEmpty() ? "[" + kind + "]" : "");
            m.dialog_id = uid;
            return m;
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    // ---- экспорт/импорт архива файлом (перелогин/переустановка) ----
    /** Копия базы архива в поток. Медиа-файлы в экспорт не входят, только база (текст, blob, правки). */
    public static boolean exportTo(int account, OutputStream outStream) {
        File tmp = null;
        try {
            SQLiteDatabase d = db(account);
            Context c = ApplicationLoader.applicationContext;
            if (d == null || c == null || outStream == null) {
                return false;
            }
            tmp = new File(c.getCacheDir(), "yfee_saved_export.db");
            if (tmp.exists()) {
                tmp.delete();
            }
            boolean attached = false;
            try {
                d.execSQL("ATTACH DATABASE ? AS yfee_exp", new Object[]{tmp.getAbsolutePath()});
                attached = true;
                d.execSQL("CREATE TABLE yfee_exp.saved AS SELECT uid, mid, from_id, date, out, deleted, deleted_at, edit_date, text, kind, media_path, is_channel, blob, self_deleted FROM saved");
                d.execSQL("CREATE TABLE yfee_exp.edits AS SELECT uid, mid, edit_date, old_text FROM edits");
            } finally {
                if (attached) {
                    try {
                        d.execSQL("DETACH DATABASE yfee_exp");
                    } catch (Throwable ignore) {
                    }
                }
            }
            try (InputStream in = new FileInputStream(tmp)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    outStream.write(buf, 0, n);
                }
            }
            outStream.flush();
            return true;
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        } finally {
            if (tmp != null) {
                tmp.delete();
            }
        }
    }

    /** Импорт: слияние файла архива в текущий (существующее не затираем). Возвращает число строк после импорта или -1. */
    public static int importFrom(int account, InputStream inStream) {
        File tmp = null;
        try {
            SQLiteDatabase d = db(account);
            Context c = ApplicationLoader.applicationContext;
            if (d == null || c == null || inStream == null) {
                return -1;
            }
            tmp = new File(c.getCacheDir(), "yfee_saved_import.db");
            try (OutputStream out = new FileOutputStream(tmp)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = inStream.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
            if (!mergeFromFile(d, tmp)) {
                return -1;
            }
            GHOSTS_LOADED.remove(account);
            loadGhosts(account);
            return count(account);
        } catch (Throwable t) {
            FileLog.e(t);
            return -1;
        } finally {
            if (tmp != null) {
                tmp.delete();
            }
        }
    }

    // ---- чтение для экрана ----
    public static List<Item> query(int account, String search, long uid, int mode, int limit) {
        ArrayList<Item> out = new ArrayList<>();
        try {
            SQLiteDatabase d = db(account);
            if (d == null) {
                return out;
            }
            StringBuilder sql = new StringBuilder("SELECT uid, mid, from_id, date, out, deleted, deleted_at, edit_date, text, kind, media_path, "
                    + "(SELECT COUNT(*) FROM edits e WHERE e.uid=saved.uid AND e.mid=saved.mid) AS ec FROM saved WHERE 1=1");
            ArrayList<String> args = new ArrayList<>();
            if (uid != 0) {
                sql.append(" AND uid=?");
                args.add(String.valueOf(uid));
            }
            if (mode == 1) {
                sql.append(" AND deleted=1");
            } else if (mode == 2) {
                sql.append(" AND ec>0");
            } else {
                sql.append(" AND (deleted=1 OR ec>0)");
            }
            if (search != null && !search.trim().isEmpty()) {
                sql.append(" AND (text LIKE ? OR EXISTS (SELECT 1 FROM edits e2 WHERE e2.uid=saved.uid AND e2.mid=saved.mid AND e2.old_text LIKE ?))");
                String q = "%" + search.trim() + "%";
                args.add(q);
                args.add(q);
            }
            sql.append(" ORDER BY CASE WHEN deleted=1 THEN deleted_at ELSE edit_date END DESC LIMIT ").append(Math.max(1, limit));
            Cursor c = d.rawQuery(sql.toString(), args.toArray(new String[0]));
            try {
                while (c.moveToNext()) {
                    Item it = new Item();
                    it.uid = c.getLong(0);
                    it.mid = c.getInt(1);
                    it.fromId = c.getLong(2);
                    it.date = c.getInt(3);
                    it.out = c.getInt(4) != 0;
                    it.deleted = c.getInt(5) != 0;
                    it.deletedAt = c.getInt(6);
                    it.editDate = c.getInt(7);
                    it.text = c.getString(8);
                    it.kind = c.getString(9);
                    it.mediaPath = c.getString(10);
                    it.editsCount = c.getInt(11);
                    out.add(it);
                }
            } finally {
                c.close();
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        return out;
    }

    /** Умный поиск по всему локальному архиву, включая удалённые и старые версии. */
    public static List<Item> search(int account, String text, int limit) {
        ArrayList<Item> out = new ArrayList<>();
        try {
            SQLiteDatabase d = db(account);
            if (d == null || text == null || text.trim().isEmpty()) {
                return out;
            }
            Cursor c = d.rawQuery("SELECT uid, mid, from_id, date, out, deleted, deleted_at, edit_date, text, kind, media_path FROM saved WHERE text LIKE ? ORDER BY date DESC LIMIT " + Math.max(1, limit),
                    new String[]{"%" + text.trim() + "%"});
            try {
                while (c.moveToNext()) {
                    Item it = new Item();
                    it.uid = c.getLong(0);
                    it.mid = c.getInt(1);
                    it.fromId = c.getLong(2);
                    it.date = c.getInt(3);
                    it.out = c.getInt(4) != 0;
                    it.deleted = c.getInt(5) != 0;
                    it.deletedAt = c.getInt(6);
                    it.editDate = c.getInt(7);
                    it.text = c.getString(8);
                    it.kind = c.getString(9);
                    it.mediaPath = c.getString(10);
                    out.add(it);
                }
            } finally {
                c.close();
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        return out;
    }

    public static List<Edit> edits(int account, long uid, int mid) {
        ArrayList<Edit> out = new ArrayList<>();
        try {
            SQLiteDatabase d = db(account);
            if (d == null) {
                return out;
            }
            Cursor c = d.rawQuery("SELECT edit_date, old_text FROM edits WHERE uid=? AND mid=? ORDER BY edit_date DESC", new String[]{String.valueOf(uid), String.valueOf(mid)});
            try {
                while (c.moveToNext()) {
                    Edit e = new Edit();
                    e.date = c.getInt(0);
                    e.oldText = c.getString(1);
                    out.add(e);
                }
            } finally {
                c.close();
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        return out;
    }

    /** Полностью очистить архив аккаунта (включая копии файлов). */
    public static void clear(int account) {
        EXECUTOR.execute(() -> {
            try {
                SQLiteDatabase d = db(account);
                if (d != null) {
                    d.execSQL("DELETE FROM saved");
                    d.execSQL("DELETE FROM edits");
                }
                // иначе призраки и кэш контента переживали очистку архива до перезапуска
                String prefix = account + ":";
                for (String k : new ArrayList<>(GHOSTS)) {
                    if (k.startsWith(prefix)) {
                        GHOSTS.remove(k);
                    }
                }
                for (String k : new ArrayList<>(CONTENT.keySet())) {
                    if (k.startsWith(prefix)) {
                        CONTENT.remove(k);
                    }
                }
                GHOSTS_LOADED.remove(account);
                Context c = ApplicationLoader.applicationContext;
                if (c != null) {
                    // новая папка по userId и старая по слоту
                    long owner = ownerId(account);
                    String[] dirs = owner != 0
                            ? new String[]{"yfee_saved/u" + owner, "yfee_saved/" + account}
                            : new String[]{"yfee_saved/" + account};
                    for (String name : dirs) {
                        File[] files = new File(c.getFilesDir(), name).listFiles();
                        if (files != null) {
                            for (File f : files) {
                                f.delete();
                            }
                        }
                    }
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
        });
    }

    public static int count(int account) {
        try {
            SQLiteDatabase d = db(account);
            if (d == null) {
                return 0;
            }
            Cursor c = d.rawQuery("SELECT COUNT(*) FROM saved", null);
            try {
                return c.moveToFirst() ? c.getInt(0) : 0;
            } finally {
                c.close();
            }
        } catch (Throwable t) {
            FileLog.e(t);
            return 0;
        }
    }
}
