package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * Хост Python-плагинов (Chaquopy). Сам Chaquopy подключён только в модуле приложения, поэтому тут рефлексия.
 * Плагины лежат в files/yfee_plugins/*.py. Разработчик: @yfeeeee
 */
public class YfeePyHost implements NotificationCenter.NotificationCenterDelegate {
    private static final YfeePyHost I = new YfeePyHost();
    private static volatile Object host; // модуль yfee_host
    private static volatile boolean tried;
    private static volatile String initError = "";

    private static SharedPreferences p() {
        return ApplicationLoader.applicationContext.getSharedPreferences("yfee_pyplugins", Context.MODE_PRIVATE);
    }

    public static File dir() {
        File d = new File(ApplicationLoader.applicationContext.getFilesDir(), "yfee_plugins");
        d.mkdirs();
        return d;
    }

    public static boolean available() {
        try {
            Class.forName("com.chaquo.python.Python");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String initError() {
        return initError;
    }

    private static synchronized Object module() {
        if (host != null || tried) {
            return host;
        }
        tried = true;
        try {
            Class<?> py = Class.forName("com.chaquo.python.Python");
            if (!(Boolean) py.getMethod("isStarted").invoke(null)) {
                Class<?> plat = Class.forName("com.chaquo.python.android.AndroidPlatform");
                Object platform = plat.getConstructor(Context.class).newInstance(ApplicationLoader.applicationContext);
                py.getMethod("start", Class.forName("com.chaquo.python.Python$Platform")).invoke(null, platform);
            }
            Object inst = py.getMethod("getInstance").invoke(null);
            host = py.getMethod("getModule", String.class).invoke(inst, "yfee_host");
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                NotificationCenter.getInstance(a).addObserver(I, NotificationCenter.didReceiveNewMessages);
            }
        } catch (Throwable t) {
            initError = String.valueOf(t);
            FileLog.e(t);
        }
        return host;
    }

    private static Object call(String fn, Object... args) throws Throwable {
        Object m = module();
        if (m == null) {
            return null;
        }
        return m.getClass().getMethod("callAttr", String.class, Object[].class).invoke(m, fn, args);
    }

    private static String str(Object pyObj) {
        if (pyObj == null) {
            return null;
        }
        try {
            Object s = pyObj.getClass().getMethod("toJava", Class.class).invoke(pyObj, String.class);
            return (String) s;
        } catch (Throwable t) {
            return null;
        }
    }

    // ---- список плагинов ----
    public static ArrayList<File> files() {
        File[] f = dir().listFiles((d, n) -> n.endsWith(".py"));
        ArrayList<File> out = new ArrayList<>();
        if (f != null) {
            Arrays.sort(f);
            out.addAll(Arrays.asList(f));
        }
        return out;
    }

    public static boolean isEnabled(File f) {
        return p().getBoolean("on_" + f.getName(), true);
    }

    public static void setEnabled(File f, boolean on) {
        p().edit().putBoolean("on_" + f.getName(), on).apply();
        if (on) {
            load(f);
        } else {
            unload(f);
        }
    }

    /** Загрузка в фоне при старте приложения. */
    public static void startAll() {
        if (!available() || !YfeePlugins.master()) {
            return;
        }
        new Thread(() -> {
            for (File f : files()) {
                if (isEnabled(f)) {
                    load(f);
                }
            }
        }, "yfee-py-start").start();
    }

    /** "" при успехе или текст ошибки. */
    public static String load(File f) {
        try {
            return str(call("load", f.getAbsolutePath()));
        } catch (Throwable t) {
            return String.valueOf(t);
        }
    }

    public static void unload(File f) {
        try {
            if (host != null) {
                call("unload", f.getAbsolutePath());
            }
        } catch (Throwable ignore) {
        }
    }

    public static String title(File f) {
        try {
            if (host != null) {
                String s = str(call("info", f.getAbsolutePath()));
                if (s != null && !s.isEmpty()) {
                    return s;
                }
            }
        } catch (Throwable ignore) {
        }
        return f.getName() + "|";
    }

    public static String lastError(File f) {
        try {
            if (host != null) {
                return str(call("error", f.getAbsolutePath()));
            }
        } catch (Throwable ignore) {
        }
        return "";
    }

    /** Копирует выбранный пользователем .py в папку плагинов и загружает. Возвращает "" или ошибку. */
    public static String install(InputStream in, String name) {
        try {
            String safe = name == null ? "plugin.py" : name.replaceAll("[^A-Za-z0-9._-]", "_");
            if (safe.toLowerCase().endsWith(".yplug")) {
                safe = safe.substring(0, safe.length() - 6) + ".py";
            }
            if (!safe.endsWith(".py")) {
                safe += ".py";
            }
            File out = new File(dir(), safe);
            try (FileOutputStream os = new FileOutputStream(out)) {
                byte[] buf = new byte[8192];
                int n;
                long total = 0;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > 512 * 1024) {
                        out.delete();
                        return "Файл больше 512 КБ";
                    }
                    os.write(buf, 0, n);
                }
            }
            p().edit().putBoolean("on_" + out.getName(), true).apply();
            return load(out);
        } catch (Throwable t) {
            return String.valueOf(t);
        }
    }

    public static void remove(File f) {
        unload(f);
        f.delete();
        p().edit().remove("on_" + f.getName()).apply();
    }

    // ---- хуки ----
    /** null — не менять; иначе итоговый текст ("" — не отправлять). */
    public static String onOutgoing(long chatId, String text) {
        if (host == null || !YfeePlugins.master()) {
            return null;
        }
        try {
            return str(call("outgoing", chatId, text));
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id != NotificationCenter.didReceiveNewMessages || host == null || !YfeePlugins.master()) {
            return;
        }
        try {
            long dialogId = (Long) args[0];
            ArrayList<MessageObject> list = (ArrayList<MessageObject>) args[1];
            final long me = UserConfig.getInstance(account).getClientUserId();
            for (MessageObject m : list) {
                if (m == null || m.isOutOwner() || m.messageOwner == null || TextUtils_isEmpty(m.messageText)) {
                    continue;
                }
                call("incoming", dialogId, m.messageOwner.from_id != null ? DialogObject.getPeerDialogId(m.messageOwner.from_id) : 0L, m.messageText.toString());
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    private static boolean TextUtils_isEmpty(CharSequence c) {
        return c == null || c.length() == 0;
    }

    /** Нужно вызвать до первого использования, чтобы поднять Python и хуки в фоне. */
    public static void warmUp() {
        if (available()) {
            new Thread(YfeePyHost::module, "yfee-py-init").start();
        }
    }
}
