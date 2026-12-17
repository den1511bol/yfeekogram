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
        return account + ":" + uid + ":" + mid;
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
    private static final java.util.Set<Integer> GHOSTS_LOADED = java.util.Collections.synchronizedSet(new java.util.HashSet<Integer>());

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
    }

    /** Удалил собеседник (или чат): оставляем сообщение в переписке полупрозрачным. */
    public static boolean shouldKeepInChat(int account, long uid, int mid) {
        if (!isEnabled() || !keepInChat() || mid <= 0) {
            return false;
        }
        // удаления в личке/обычных группах приходят с uid=0: настоящий диалог ищем в архиве по mid
        long realUid = uid != 0 ? uid : resolveUid(account, mid);
        String k = key(account, realUid, mid);
        return !DONT_KEEP.contains(k) && (!SELF_DELETED.contains(k) || KEEP_SELF.contains(k)) && hasContent(account, realUid, mid);
    }

    /**
     * Настоящий uid по mid для удалений без диалога (updateDeleteMessages: личка и обычные группы,
     * там mid глобальный). Канальные сообщения с тем же mid не подходят — у них своя нумерация.
     * 0 — в архиве такого нет или кандидатов несколько (не угадываем).
     */
    private static long resolveUid(int account, int mid) {
        if (mid <= 0) {
            return 0;
        }
        try {
            SQLiteDatabase d = db(account);
            if (d == null) {
                return 0;
            }
            Cursor c = d.rawQuery("SELECT uid FROM saved WHERE mid=? AND (is_channel IS NULL OR is_channel=0)",
                    new String[]{String.valueOf(mid)});
            try {
                long found = 0;
                while (c.moveToNext()) {
                    long u = c.getLong(0);
                    if (u == 0) {
                        continue;
                    }
                    if (found != 0 && found != u) {
                        return 0;
                    }
                    found = u;
                }
                return found;
            } finally {
                c.close();
            }
        } catch (Throwable t) {
            FileLog.e(t);
            return 0;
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
        if (GHOSTS_LOADED.contains(account)) {
            return;
        }
        synchronized (GHOSTS_LOCK) {
            if (GHOSTS_LOADED.contains(account)) {
                return;
            }
            try {
                SQLiteDatabase d = db(account);
                if (d == null) {
                    return; // не помечаем загруженным: попробуем ещё раз позже
                }
                Cursor c = d.rawQuery("SELECT uid, mid FROM saved WHERE deleted=1", null);
                try {
                    while (c.moveToNext()) {
                        GHOSTS.add(key(account, c.getLong(0), c.getInt(1)));
                    }
                } finally {
                    c.close();
                }
                // помечаем только после успешной загрузки, иначе сбой/гонка с preload
                // навсегда оставляли список призраков пустым или неполным
                GHOSTS_LOADED.add(account);
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }
    }

    // ---- база ----
    private static SQLiteDatabase db(int account) {
        synchronized (DBS) {
            SQLiteDatabase d = DBS.get(account);
            if (d != null && d.isOpen()) {
                return d;
            }
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            d = c.openOrCreateDatabase("yfee_saved_" + account + ".db", Context.MODE_PRIVATE, null);
            d.execSQL("CREATE TABLE IF NOT EXISTS saved (uid INTEGER, mid INTEGER, from_id INTEGER, date INTEGER, out INTEGER, "
                    + "deleted INTEGER DEFAULT 0, deleted_at INTEGER DEFAULT 0, edit_date INTEGER DEFAULT 0, "
                    + "text TEXT, kind TEXT, media_path TEXT, is_channel INTEGER DEFAULT 0, PRIMARY KEY (uid, mid))");
            try {
                // у старых баз колонки нет; нужна, чтобы резолв uid по mid не путал канал с личкой
                d.execSQL("ALTER TABLE saved ADD COLUMN is_channel INTEGER DEFAULT 0");
            } catch (Throwable ignore) {
            }
            d.execSQL("CREATE TABLE IF NOT EXISTS edits (uid INTEGER, mid INTEGER, edit_date INTEGER, old_text TEXT)");
            d.execSQL("CREATE INDEX IF NOT EXISTS edits_idx ON edits (uid, mid)");
            d.execSQL("CREATE INDEX IF NOT EXISTS saved_del ON saved (deleted, deleted_at)");
            d.execSQL("CREATE INDEX IF NOT EXISTS saved_mid ON saved (mid)");
            DBS.put(account, d);
            return d;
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
                    Cursor c = d.rawQuery("SELECT text, edit_date, kind, is_channel FROM saved WHERE uid=? AND mid=?", new String[]{String.valueOf(r.uid), String.valueOf(r.mid)});
                    try {
                        if (c.moveToFirst()) {
                            exists = true;
                            oldText = c.getString(0);
                            oldEdit = c.getInt(1);
                            oldKind = c.getString(2);
                            oldChannel = c.getInt(3) != 0;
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
                                d.execSQL("UPDATE saved SET deleted=1, deleted_at=? WHERE uid=? AND mid=? AND deleted=0", new Object[]{now, realUid, mid});
                                GHOSTS.add(k); // призрак сразу в памяти, без ожидания перезагрузки списка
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
            File dir = new File(c.getFilesDir(), "yfee_saved/" + account);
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
                    File dir = new File(c.getFilesDir(), "yfee_saved/" + account);
                    File[] files = dir.listFiles();
                    if (files != null) {
                        for (File f : files) {
                            f.delete();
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
