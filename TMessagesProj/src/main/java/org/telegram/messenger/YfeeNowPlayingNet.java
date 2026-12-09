/*
 * Обмен «сейчас играет» с друзьями Yfeekogram через свой сервер. Подпись ECDSA P-256: ключ создаётся на телефоне
 * и закрепляется за вашим Telegram ID. Трек видят только те, кого вы добавили. Выключено по умолчанию.
 * Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class YfeeNowPlayingNet {
    // адрес сервера: можно переопределить в настройках (pref "server")
    private static final String DEFAULT_SERVER = "https://np-server-production.up.railway.app";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    public interface Callback {
        void done(String title, String artist);
    }

    private static SharedPreferences p() {
        Context c = ApplicationLoader.applicationContext;
        return c == null ? null : c.getSharedPreferences("yfee_music", Context.MODE_PRIVATE);
    }

    public static boolean share() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("share", true);
    }

    public static void setShare(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("share", v).apply();
        }
        if (v) {
            publish("", "", false); // регистрируем ключ на сервере
        }
    }

    private static volatile boolean registered;

    /** Один раз за запуск регистрирует ключ на сервере, чтобы друзья могли видеть трек, а мы их. */
    public static void ensureRegistered() {
        if (registered || !share()) {
            return;
        }
        registered = true;
        publish("", "", false);
    }

    public static Set<Long> friends() {
        LinkedHashSet<Long> out = new LinkedHashSet<>();
        SharedPreferences s = p();
        if (s != null) {
            for (String t : s.getString("allow", "").split("[,\\s]+")) {
                try {
                    if (!t.isEmpty()) {
                        out.add(Long.parseLong(t));
                    }
                } catch (Throwable ignore) {
                }
            }
        }
        return out;
    }

    public static void setFriends(String raw) {
        SharedPreferences s = p();
        if (s == null) {
            return;
        }
        StringBuilder b = new StringBuilder();
        for (String t : (raw == null ? "" : raw).split("[,\\s]+")) {
            if (t.matches("\\d{1,15}")) {
                if (b.length() > 0) {
                    b.append(',');
                }
                b.append(t);
            }
        }
        s.edit().putString("allow", b.toString()).apply();
        publish(YfeeNowPlaying.lastTitle(), YfeeNowPlaying.lastArtist(), YfeeNowPlaying.lastPlaying());
    }

    private static volatile String lastGood;

    /** Пробует основной адрес и запасные; возвращает код ответа и тело ({code, body}) или null, если не достучались. */
    private static Object[] request(String suffix, boolean post, byte[] body) {
        java.util.ArrayList<String> bases = new java.util.ArrayList<>();
        if (lastGood != null) {
            bases.add(lastGood);
        }
        String main = server();
        if (!bases.contains(main)) {
            bases.add(main);
        }
        for (String r : YfeeRemoteConfig.servers()) {
            if (!bases.contains(r)) {
                bases.add(r);
            }
        }
        for (String base : bases) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(base + suffix).openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(8000);
                if (post) {
                    c.setRequestMethod("POST");
                    c.setDoOutput(true);
                    c.setRequestProperty("content-type", "application/json");
                    OutputStream os = c.getOutputStream();
                    os.write(body);
                    os.close();
                }
                int code = c.getResponseCode();
                byte[] data = new byte[0];
                if (code == 200) {
                    java.io.InputStream in = c.getInputStream();
                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[1024];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        bo.write(buf, 0, n);
                    }
                    data = bo.toByteArray();
                }
                c.disconnect();
                if (code < 500) {
                    lastGood = base;
                    return new Object[]{code, data};
                }
            } catch (Throwable t) {
                // следующий адрес
            }
        }
        return null;
    }

    /** Выдача значка через сервер (только разработчик): токен GitHub лежит на сервере, не в приложении. */
    public static void badge(final long target, final YfeeBadges.IssueCallback cb) {
        IO.execute(() -> {
            boolean ok = false;
            String msg;
            try {
                long ts = System.currentTimeMillis();
                KeyPairHolder k = keys();
                JSONObject o = new JSONObject();
                o.put("target", String.valueOf(target));
                o.put("ts", ts);
                o.put("sig", k.sign("badge:v1:" + ts + ":" + target));
                Object[] r = request("/v1/badge", true, o.toString().getBytes("UTF-8"));
                if (r == null) {
                    msg = "Нет связи с сервером";
                } else if ((Integer) r[0] == 200) {
                    ok = true;
                    msg = "Значок выдаётся, появится через 1–2 минуты";
                } else {
                    int code = (Integer) r[0];
                    msg = code == 503 ? "На сервере не задан GH_TOKEN"
                            : code == 403 ? "Сервер не знает ваш ключ: включите показ трека и проиграйте музыку, потом повторите"
                            : "Сервер ответил " + code;
                }
            } catch (Throwable t) {
                msg = "Ошибка: " + t.getClass().getSimpleName();
            }
            final boolean fo = ok;
            final String fm = msg;
            AndroidUtilities.runOnUIThread(() -> {
                if (cb != null) {
                    cb.done(fo, fm);
                }
            });
        });
    }

    private static String server() {
        SharedPreferences s = p();
        String v = s == null ? "" : s.getString("server", "");
        return v == null || v.isEmpty() ? DEFAULT_SERVER : v;
    }

    private static long myId() {
        try {
            return UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
        } catch (Throwable t) {
            return 0;
        }
    }

    private static KeyPairHolder keys() throws Exception {
        SharedPreferences s = p();
        String pub = s.getString("pk_pub", null), priv = s.getString("pk_priv", null);
        if (pub == null || priv == null) {
            KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
            g.initialize(256);
            KeyPair kp = g.generateKeyPair();
            pub = Base64.encodeToString(kp.getPublic().getEncoded(), Base64.NO_WRAP);
            priv = Base64.encodeToString(kp.getPrivate().getEncoded(), Base64.NO_WRAP);
            s.edit().putString("pk_pub", pub).putString("pk_priv", priv).apply();
        }
        PrivateKey pk = KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(Base64.decode(priv, Base64.NO_WRAP)));
        return new KeyPairHolder(pub, pk);
    }

    private static class KeyPairHolder {
        final String pub;
        final PrivateKey priv;

        KeyPairHolder(String pub, PrivateKey priv) {
            this.pub = pub;
            this.priv = priv;
        }

        String sign(String msg) throws Exception {
            Signature sg = Signature.getInstance("SHA256withECDSA");
            sg.initSign(priv);
            sg.update(msg.getBytes("UTF-8"));
            return Base64.encodeToString(sg.sign(), Base64.NO_WRAP);
        }
    }

    private static String clip(String s, int n) {
        s = s == null ? "" : s;
        return s.length() > n ? s.substring(0, n) : s;
    }

    /** Отправляет текущий трек (в фоне). Если делиться выключено, ничего не уходит. */
    public static void publish(final String title, final String artist, final boolean playing) {
        if (!share()) {
            return;
        }
        final long uid = myId();
        if (uid <= 0) {
            return;
        }
        final Set<Long> allow = friends();
        IO.execute(() -> {
            try {
                KeyPairHolder k = keys();
                long ts = System.currentTimeMillis();
                String t = clip(title, 200), a = clip(artist, 200);
                StringBuilder al = new StringBuilder();
                for (Long f : allow) {
                    if (al.length() > 0) {
                        al.append(',');
                    }
                    al.append(f);
                }
                String msg = "np:v1:" + uid + ":" + ts + ":" + t + "|" + a + "|" + (playing ? 1 : 0) + "|" + al;
                JSONObject o = new JSONObject();
                o.put("uid", uid);
                o.put("pk", k.pub);
                o.put("ts", ts);
                o.put("title", t);
                o.put("artist", a);
                o.put("playing", playing ? 1 : 0);
                JSONArray arr = new JSONArray();
                for (Long f : allow) {
                    arr.put(String.valueOf(f));
                }
                o.put("allow", arr);
                o.put("sig", k.sign(msg));
                request("/v1/np", true, o.toString().getBytes("UTF-8"));
            } catch (Throwable t) {
                FileLog.e(t);
            }
        });
    }

    private static final HashMap<Long, Object[]> CACHE = new HashMap<>();

    /** Что сейчас слушает друг. Колбэк вызывается в главном потоке: (title, artist) или (null, null). */
    public static void fetch(final long uid, final Callback cb) {
        if (!share() || cb == null) {
            return;
        }
        final long me = myId();
        if (me <= 0) {
            return;
        }
        synchronized (CACHE) {
            Object[] c = CACHE.get(uid);
            if (c != null && System.currentTimeMillis() - (Long) c[0] < 20000) {
                final String t = (String) c[1], a = (String) c[2];
                AndroidUtilities.runOnUIThread(() -> cb.done(t, a));
                return;
            }
        }
        IO.execute(() -> {
            String title = null, artist = null;
            try {
                KeyPairHolder k = keys();
                long ts = System.currentTimeMillis();
                String sig = k.sign("get:v1:" + me + ":" + uid + ":" + ts);
                String u = "/v1/np/" + uid + "?viewer=" + me + "&ts=" + ts + "&sig=" + URLEncoder.encode(sig, "UTF-8") + "&pk=" + URLEncoder.encode(k.pub, "UTF-8");
                Object[] res = request(u, false, null);
                if (res != null && (Integer) res[0] == 200) {
                    JSONObject r = new JSONObject(new String((byte[]) res[1], "UTF-8"));
                    if (r.optInt("playing", 0) == 1) {
                        title = r.optString("title", "");
                        artist = r.optString("artist", "");
                    }
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
            final String ft = title, fa = artist;
            synchronized (CACHE) {
                CACHE.put(uid, new Object[]{System.currentTimeMillis(), ft, fa});
            }
            AndroidUtilities.runOnUIThread(() -> cb.done(ft, fa));
        });
    }
}
