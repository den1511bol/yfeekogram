/*
 * «Сейчас играет»: берём трек из активной медиасессии телефона (Spotify, YouTube Music, любой плеер)
 * и показываем в своём профиле. Ничего никуда не отправляется. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.provider.Settings;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class YfeeNowPlaying {
    private static volatile String text;
    private static final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static final ArrayList<MediaController> controllers = new ArrayList<>();
    private static final ArrayList<MediaController.Callback> callbacks = new ArrayList<>();
    private static MediaSessionManager manager;
    private static MediaSessionManager.OnActiveSessionsChangedListener sessionsListener;
    private static ComponentName component;
    private static SharedPreferences prefs;

    private static SharedPreferences p() {
        if (prefs == null && ApplicationLoader.applicationContext != null) {
            prefs = ApplicationLoader.applicationContext.getSharedPreferences("yfee_music", Context.MODE_PRIVATE);
        }
        return prefs;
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
        notifyChanged();
    }

    public static boolean hasAccess() {
        try {
            Context c = ApplicationLoader.applicationContext;
            String flat = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
            return flat != null && flat.contains(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    public static android.content.Intent accessIntent() {
        return new android.content.Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    /** Строка «Исполнитель — Трек», если что-то играет сейчас, иначе null. */
    public static String current() {
        return isEnabled() ? text : null;
    }

    /** Для строки статуса в своём профиле: «♫ трек» вместо «в сети», если играет музыка. */
    public static String statusOr(String fallback) {
        String t = current();
        return TextUtils.isEmpty(t) ? fallback : "♫ " + t;
    }

    public static void addListener(Runnable r) {
        listeners.addIfAbsent(r);
    }

    public static void removeListener(Runnable r) {
        listeners.remove(r);
    }

    private static void notifyChanged() {
        for (Runnable r : listeners) {
            AndroidUtilities.runOnUIThread(r);
        }
    }

    private static android.os.HandlerThread worker;
    private static android.os.Handler workerHandler;

    private static synchronized android.os.Handler handler() {
        if (workerHandler == null) {
            worker = new android.os.HandlerThread("yfee-nowplaying");
            worker.start();
            workerHandler = new android.os.Handler(worker.getLooper());
        }
        return workerHandler;
    }

    /** Всё общение с системными медиасессиями идёт в своём потоке: главный поток запуска не блокируется. */
    static void attach(final Context ctx) {
        final Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        handler().postDelayed(() -> attachNow(app), 4000);
    }

    private static synchronized void attachNow(Context ctx) {
        try {
            manager = (MediaSessionManager) ctx.getSystemService(Context.MEDIA_SESSION_SERVICE);
            component = new ComponentName(ctx, YfeeNowPlayingService.class);
            if (sessionsListener != null) {
                try {
                    manager.removeOnActiveSessionsChangedListener(sessionsListener);
                } catch (Throwable ignore) {
                }
            }
            sessionsListener = list -> rebuild(list);
            manager.addOnActiveSessionsChangedListener(sessionsListener, component, handler());
            rebuild(manager.getActiveSessions(component));
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    static void detach() {
        handler().post(YfeeNowPlaying::detachNow);
    }

    private static synchronized void detachNow() {
        try {
            if (manager != null && sessionsListener != null) {
                manager.removeOnActiveSessionsChangedListener(sessionsListener);
            }
            clearControllers();
            text = null;
            notifyChanged();
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    private static void clearControllers() {
        for (int i = 0; i < controllers.size(); i++) {
            try {
                controllers.get(i).unregisterCallback(callbacks.get(i));
            } catch (Throwable ignore) {
            }
        }
        controllers.clear();
        callbacks.clear();
    }

    private static synchronized void rebuild(List<MediaController> list) {
        clearControllers();
        if (list != null) {
            for (MediaController c : list) {
                MediaController.Callback cb = new MediaController.Callback() {
                    @Override
                    public void onMetadataChanged(MediaMetadata metadata) {
                        recompute();
                    }

                    @Override
                    public void onPlaybackStateChanged(PlaybackState state) {
                        recompute();
                    }
                };
                try {
                    c.registerCallback(cb, handler());
                    controllers.add(c);
                    callbacks.add(cb);
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            }
        }
        recompute();
    }

    private static volatile String npTitle = "", npArtist = "";
    private static volatile android.graphics.Bitmap npCover;

    public static String lastTitle() {
        return npTitle;
    }

    public static String lastArtist() {
        return npArtist;
    }

    public static boolean lastPlaying() {
        return text != null;
    }

    public static String title() {
        return isEnabled() && text != null ? npTitle : null;
    }

    public static String artist() {
        return isEnabled() && text != null ? npArtist : null;
    }

    public static android.graphics.Bitmap cover() {
        return isEnabled() && text != null ? npCover : null;
    }

    private static android.graphics.Bitmap smallArt(MediaMetadata md) {
        try {
            String[] keys = {MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_DISPLAY_ICON};
            for (String k : keys) {
                android.graphics.Bitmap b = md.getBitmap(k);
                if (b != null) {
                    int side = Math.min(b.getWidth(), b.getHeight());
                    if (side <= 0) {
                        continue;
                    }
                    android.graphics.Bitmap sq = android.graphics.Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
                    return android.graphics.Bitmap.createScaledBitmap(sq, 160, 160, true);
                }
            }
        } catch (Throwable ignore) {
        }
        return null;
    }

    private static void workerHandlerRemove() {
        handler().removeCallbacks(HEARTBEAT);
    }

    private static final Runnable HEARTBEAT = new Runnable() {
        @Override
        public void run() {
            if (text != null) {
                YfeeNowPlayingNet.publish(npTitle, npArtist, true);
                handler().postDelayed(this, 3 * 60 * 1000L);
            }
        }
    };

    private static boolean internalStarted;

    /** Свой плеер Telegram (музыка из чатов) тоже считается: подписываемся на его события. */
    public static void startInternal() {
        if (internalStarted) {
            return;
        }
        internalStarted = true;
        // доступ выдан, но служба могла не подключиться (после обновления или вылета): просим систему переподключить
        // и читаем медиасессии напрямую, не дожидаясь службы
        try {
            if (hasAccess()) {
                Context c = ApplicationLoader.applicationContext;
                android.service.notification.NotificationListenerService.requestRebind(new ComponentName(c, YfeeNowPlayingService.class));
                attach(c);
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        AndroidUtilities.runOnUIThread(() -> {
            try {
                NotificationCenter.NotificationCenterDelegate d = (id, account, args) -> handler().post(YfeeNowPlaying::recompute);
                NotificationCenter.getGlobalInstance().addObserver(d, NotificationCenter.messagePlayingDidStart);
                NotificationCenter.getGlobalInstance().addObserver(d, NotificationCenter.messagePlayingPlayStateChanged);
                NotificationCenter.getGlobalInstance().addObserver(d, NotificationCenter.messagePlayingDidReset);
                internalDelegate = d;
                handler().post(YfeeNowPlaying::recompute);
            } catch (Throwable t) {
                FileLog.e(t);
            }
        });
    }

    private static NotificationCenter.NotificationCenterDelegate internalDelegate;

    private static synchronized void recompute() {
        String found = null;
        String fTitle = "", fArtist = "";
        android.graphics.Bitmap fArt = null;
        try {
            MessageObject mo = org.telegram.messenger.MediaController.getInstance().getPlayingMessageObject();
            if (mo != null && !org.telegram.messenger.MediaController.getInstance().isMessagePaused() && mo.isMusic()) {
                String t = mo.getMusicTitle(false), a = mo.getMusicAuthor(false);
                if (!TextUtils.isEmpty(t)) {
                    found = TextUtils.isEmpty(a) ? t : a + " — " + t;
                    fTitle = t;
                    fArtist = a == null ? "" : a;
                }
            }
        } catch (Throwable ignore) {
        }
        if (found != null) {
            if (!TextUtils.equals(found, text)) {
                text = found;
                npTitle = fTitle;
                npArtist = fArtist;
                npCover = null;
                notifyChanged();
                workerHandlerRemove();
                YfeeNowPlayingNet.publish(fTitle, fArtist, true);
                handler().postDelayed(HEARTBEAT, 3 * 60 * 1000L);
            }
            return;
        }
        for (MediaController c : controllers) {
            try {
                PlaybackState st = c.getPlaybackState();
                if (st == null || st.getState() != PlaybackState.STATE_PLAYING) {
                    continue;
                }
                MediaMetadata md = c.getMetadata();
                if (md == null) {
                    continue;
                }
                String title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
                String artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
                if (TextUtils.isEmpty(title)) {
                    continue;
                }
                found = TextUtils.isEmpty(artist) ? title : artist + " — " + title;
                fTitle = title;
                fArtist = artist == null ? "" : artist;
                fArt = smallArt(md);
                break;
            } catch (Throwable ignore) {
            }
        }
        if (!TextUtils.equals(found, text)) {
            text = found;
            npTitle = fTitle;
            npArtist = fArtist;
            npCover = fArt;
            notifyChanged();
            workerHandlerRemove();
            YfeeNowPlayingNet.publish(fTitle, fArtist, found != null);
            if (found != null) {
                handler().postDelayed(HEARTBEAT, 3 * 60 * 1000L);
            }
        }
    }
}
