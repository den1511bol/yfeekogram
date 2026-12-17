/*
 * Значки Yfeekogram: красная молния с порядковым номером рядом с ником. Выдаёт только разработчик:
 * каждая запись реестра подписана закрытым ключом (ECDSA P-256), клиент проверяет подпись.
 * Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.text.style.ReplacementSpan;
import android.util.Base64;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Locale;

public class YfeeBadges {

    // открытый ключ разработчика (X.509, base64). Закрытый ключ только в секретах GitHub.
    private static final String PUBLIC_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE16565VWW7O8Ewrci6l9cU2M3tMKIMySz04JdKQrjVmen6G/QkryfKGLKJxP/NSHXcfxcFX2bDbBSeoCV3bfUwQ==";

    private static volatile HashMap<Long, Integer> registry;
    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_badges", Context.MODE_PRIVATE);
        }
        return r;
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
    }

    public static boolean animate() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("animate", true);
    }

    public static void setAnimate(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("animate", v).apply();
        }
    }

    public static boolean showNumber() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("show_number", true);
    }

    public static void setShowNumber(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("show_number", v).apply();
        }
    }

    // ---- реестр ----
    private static final String REMOTE = "https://raw.githubusercontent.com/den1511bol/yfeekogram/ccr-51f3a556-92ho6k/TMessagesProj/src/main/assets/yfee_badges.json";
    private static volatile boolean syncStarted;

    private static void parseInto(String json, HashMap<Long, Integer> map) throws Exception {
        JSONArray arr = new JSONObject(json).getJSONArray("badges");
        PublicKey key = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.decode(PUBLIC_KEY, Base64.DEFAULT)));
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            long id = o.getLong("id");
            int n = o.getInt("n");
            try {
                Signature sig = Signature.getInstance("SHA256withECDSA");
                sig.initVerify(key);
                sig.update(("yfee-badge:v1:" + id + ":" + n).getBytes("UTF-8"));
                if (sig.verify(Base64.decode(o.getString("sig"), Base64.DEFAULT))) {
                    map.put(id, n);
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }
    }

    private static String readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bo.write(buf, 0, n);
        }
        in.close();
        return bo.toString("UTF-8");
    }

    /** Раз за запуск подтягивает свежий список значков (подписи всё равно проверяются). */
    private static void sync(final Context c) {
        if (syncStarted) {
            return;
        }
        syncStarted = true;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                java.net.HttpURLConnection h = (java.net.HttpURLConnection) new java.net.URL(REMOTE).openConnection();
                h.setConnectTimeout(8000);
                h.setReadTimeout(8000);
                if (h.getResponseCode() != 200) {
                    return;
                }
                String json = readAll(h.getInputStream());
                HashMap<Long, Integer> m = new HashMap<>();
                parseInto(json, m);
                java.io.FileOutputStream fo = new java.io.FileOutputStream(new java.io.File(c.getFilesDir(), "yfee_badges_remote.json"));
                fo.write(json.getBytes("UTF-8"));
                fo.close();
                synchronized (YfeeBadges.class) {
                    HashMap<Long, Integer> cur = registry == null ? new HashMap<>() : new HashMap<>(registry);
                    cur.putAll(m);
                    registry = cur;
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
        });
    }

    private static HashMap<Long, Integer> load() {
        HashMap<Long, Integer> map = registry;
        if (map != null) {
            return map;
        }
        synchronized (YfeeBadges.class) {
            if (registry != null) {
                return registry;
            }
            map = new HashMap<>();
            try {
                Context c = ApplicationLoader.applicationContext;
                if (c == null) {
                    return map;
                }
                parseInto(readAll(c.getAssets().open("yfee_badges.json")), map);
                java.io.File cache = new java.io.File(c.getFilesDir(), "yfee_badges_remote.json");
                if (cache.exists()) {
                    try {
                        parseInto(readAll(new java.io.FileInputStream(cache)), map);
                    } catch (Throwable t) {
                        FileLog.e(t);
                    }
                }
                sync(c);
            } catch (Throwable t) {
                FileLog.e(t);
            }
            registry = map;
            return map;
        }
    }

    /** Номер значка пользователя или 0, если значка нет (или подпись не сошлась). */
    public static final long OWNER_ID = 993958415L;
    public static final long CHANNEL_ID = 5793121730L;
    /** Особый номер: значок разработчика / официального источника. */
    /** Выдача значков самим разработчиком: токен GitHub хранится только на его телефоне. */
    public static boolean isOwnerSelf() {
        try {
            return UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId() == OWNER_ID;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String ghToken() {
        SharedPreferences s = p();
        return s == null ? "" : s.getString("gh_token", "");
    }

    public static void setGhToken(String v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putString("gh_token", v == null ? "" : v.replaceAll("[^A-Za-z0-9_]", "")).apply();
        }
    }

    public interface IssueCallback {
        void done(boolean ok, String message);
    }

    /** Запускает workflow issue-badge: он подписывает и выдаёт значок. Значок появится у человека через пару минут. */
    public static void issue(final long userId, final IssueCallback cb) {
        final String token = ghToken();
        if (isOwnerSelf()) {
            YfeeNowPlayingNet.badge(userId, (ok, m) -> {
                if (ok || token.isEmpty()) {
                    if (cb != null) {
                        cb.done(ok, m);
                    }
                } else {
                    issueDirect(userId, token, cb);
                }
            });
            return;
        }
        issueDirect(userId, token, cb);
    }

    private static void issueDirect(final long userId, final String token, final IssueCallback cb) {
        if (!isOwnerSelf() || token.isEmpty()) {
            if (cb != null) {
                cb.done(false, "Нужен токен GitHub (только на аккаунте разработчика)");
            }
            return;
        }
        new Thread(() -> {
            boolean ok = false;
            String msg;
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL("https://api.github.com/repos/den1511bol/yfeekogram/actions/workflows/issue-badge.yml/dispatches").openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Authorization", "Bearer " + token);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                String body = "{\"ref\":\"ccr-51f3a556-92ho6k\",\"inputs\":{\"user_id\":\"" + userId + "\"}}";
                java.io.OutputStream os = c.getOutputStream();
                os.write(body.getBytes("UTF-8"));
                os.close();
                int code = c.getResponseCode();
                ok = code == 204;
                String detail = "";
                if (!ok) {
                    try {
                        java.io.InputStream es = c.getErrorStream();
                        if (es != null) {
                            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                            byte[] buf = new byte[512];
                            int n;
                            while ((n = es.read(buf)) > 0 && bo.size() < 2048) {
                                bo.write(buf, 0, n);
                            }
                            detail = new org.json.JSONObject(bo.toString("UTF-8")).optString("message", "");
                        }
                    } catch (Throwable ignore) {
                    }
                }
                msg = ok ? "Значок выдаётся, появится через 1–2 минуты" : "GitHub " + code + (detail.isEmpty() ? "" : ": " + detail);
                c.disconnect();
            } catch (Throwable t) {
                msg = "Нет связи с GitHub";
            }
            final boolean fo = ok;
            final String fm = msg;
            AndroidUtilities.runOnUIThread(() -> {
                if (cb != null) {
                    cb.done(fo, fm);
                }
            });
        }).start();
    }

    public static final int DEV = -1;

    public static boolean isDev(int n) {
        return n < 0;
    }

    public static String label(int n) {
        return n < 0 ? "DEV" : String.format(Locale.US, "#%03d", n);
    }

    /** Значок официального канала Yfeekogram (id без -100). */
    public static int numberOfChat(long chatId) {
        return Math.abs(chatId) == CHANNEL_ID ? DEV : 0;
    }

    public static int numberOf(long userId) {
        if (userId == OWNER_ID) {
            return DEV;
        }
        Integer n = load().get(userId);
        return n == null ? 0 : n;
    }

    /** Имя со значком рядом, если он есть и включён в настройках. animateView перерисовывается для анимации. */
    public static CharSequence decorate(CharSequence name, long userId, View animateView) {
        try {
            if (name == null || userId <= 0 || !isEnabled()) {
                return name;
            }
            return decorateN(name, numberOf(userId), animateView);
        } catch (Throwable t) {
            FileLog.e(t);
            return name;
        }
    }

    public static CharSequence decorateChat(CharSequence name, long chatId) {
        return decorateChat(name, chatId, null);
    }

    public static CharSequence decorateChat(CharSequence name, long chatId, View animateView) {
        try {
            if (name == null || !isEnabled()) {
                return name;
            }
            return decorateN(name, numberOfChat(chatId), animateView);
        } catch (Throwable t) {
            FileLog.e(t);
            return name;
        }
    }

    private static CharSequence decorateN(CharSequence name, int n, View animateView) {
        try {
            if (n == 0) {
                return name;
            }
            SpannableStringBuilder sb = new SpannableStringBuilder(name);
            sb.append(' ');
            int start = sb.length();
            sb.append(showNumber() ? label(n) : "#"); // без эмодзи, иначе Telegram подменит его своим
            sb.setSpan(new BadgeSpan(n, animateView), start, sb.length(), 33);
            return sb;
        } catch (Throwable t) {
            FileLog.e(t);
            return name;
        }
    }

    public static CharSequence decorate(CharSequence name, long userId) {
        return decorate(name, userId, null);
    }

    /** Ширина значка в тексте при данном размере шрифта — та же, что занимает BadgeSpan (для зоны нажатия только по значку). */
    public static int badgeWidthPx(Paint paint, int number) {
        if (paint == null || number == 0) {
            return 0;
        }
        float h = paint.getTextSize() * 0.95f;
        float w = h + h * 0.15f;
        if (showNumber()) {
            Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
            text.setTextSize(paint.getTextSize() * 0.7f);
            text.setFakeBoldText(true);
            w += text.measureText(label(number)) + h * 0.1f;
        }
        return (int) Math.ceil(w + h * 0.1f);
    }

    // ---- отрисовка: молния с мягким пульсирующим свечением и номер ----
    /** Глянцевый «камень» с белой молнией: общий вид значка в списках, профиле и в окне значка. */
    private static Bitmap appIconBmp;

    private static Bitmap appIcon() {
        if (appIconBmp == null) {
            try {
                appIconBmp = android.graphics.BitmapFactory.decodeResource(ApplicationLoader.applicationContext.getResources(), org.telegram.messenger.R.drawable.yfee_icon_fg);
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }
        return appIconBmp;
    }

    public static void drawGem(Canvas canvas, float left, float top, float size, float pulse) {
        drawGem(canvas, left, top, size, pulse, false);
    }

    /** dev = золотой значок разработчика / официального источника. */
    public static void drawGem(Canvas canvas, float left, float top, float size, float pulse, boolean dev) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        android.graphics.RectF r = new android.graphics.RectF(left, top, left + size, top + size);
        float rad = size * 0.32f;
        float intensity = YfeeLook.cosmicEnabled() ? YfeeLook.effect("cosmic_glow", 70) : 0f;
        p.setShader(new RadialGradient(r.centerX(), r.centerY(), size * (0.85f + 0.1f * pulse), new int[]{(((int) (120 * pulse * intensity)) << 24) | (dev ? 0xFFC83C : 0xFF2030), dev ? 0x00FFC83C : 0x00FF2030}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(r.centerX(), r.centerY(), size * (0.85f + 0.1f * pulse), p);
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, dev ? 0xFF5A430F : 0xFF3A0E14, dev ? 0xFF140E03 : 0xFF0C0607, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(r, rad, rad, p);
        // глянец: светлая дуга сверху
        p.setShader(new LinearGradient(r.left, r.top, r.left, r.top + size * 0.55f, 0x88FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        android.graphics.RectF g = new android.graphics.RectF(r.left + size * 0.07f, r.top + size * 0.05f, r.right - size * 0.07f, r.top + size * 0.58f);
        canvas.drawRoundRect(g, rad * 0.8f, rad * 0.8f, p);
        // значок приложения вместо молнии
        Bitmap ic = appIcon();
        if (ic != null) {
            float k = size * 1.5f;
            android.graphics.RectF dst = new android.graphics.RectF(r.centerX() - k / 2, r.centerY() - k / 2, r.centerX() + k / 2, r.centerY() + k / 2);
            p.setShader(null);
            p.setFilterBitmap(true);
            canvas.drawBitmap(ic, null, dst, p);
        }
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, size * 0.03f));
        p.setColor(dev ? 0xE6FFD76B : 0xE6FF465D);
        p.setStrokeWidth(Math.max(1f, size * 0.035f));
        canvas.drawRoundRect(r, rad, rad, p);
    }

    private static Shader glowRed, glowGold;

    private static Shader glowShader(int rgb) {
        boolean gold = rgb == 0xFFC83C;
        Shader sh = gold ? glowGold : glowRed;
        if (sh == null) {
            sh = new RadialGradient(0, 0, 1f, new int[]{0xFF000000 | rgb, rgb & 0xFFFFFF}, null, Shader.TileMode.CLAMP);
            if (gold) { glowGold = sh; } else { glowRed = sh; }
        }
        return sh;
    }

    private static class BadgeSpan extends ReplacementSpan {
        private final int number;
        private final WeakReference<View> view;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path bolt = new Path();

        BadgeSpan(int number, View v) {
            this.number = number;
            this.view = new WeakReference<>(v);
        }

        private float boltW(float h) {
            return h * 0.62f;
        }

        @Override
        public int getSize(Paint paint, CharSequence t, int start, int end, Paint.FontMetricsInt fm) {
            return badgeWidthPx(paint, number);
        }

        @Override
        public void draw(Canvas canvas, CharSequence t, int start, int end, float x, int top, int y, int bottom, Paint paint) {
            float h = paint.getTextSize() * 0.95f;
            float w = h;
            float baseTop = y - h * 0.86f;
            float left = x + h * 0.05f;
            boolean anim = YfeeLook.cosmicEnabled() && YfeeLook.effect("cosmic_motion", 50) > 0 && animate() && LiteMode.isEnabled(LiteMode.FLAG_PARTICLES)
                    && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled());
            double phase = anim ? (SystemClock.uptimeMillis() * (double)YfeeLook.effect("cosmic_motion", 50) * 2 % 1800) / 1800.0 * Math.PI * 2 : 0;
            float pulse = anim ? (float) (0.55 + 0.45 * Math.sin(phase)) : 0.7f;
            // свечение
            float cx = left + w * 0.5f, cy = baseTop + h * 0.5f, r = h * (0.75f + 0.12f * pulse);
            // @yfeeeee: градиент единичный и кэшируется (раньше создавался заново на каждый кадр -> GC и лаги)
            int glowAlpha = Math.max(0, Math.min(255, (int) (110 * pulse * (YfeeLook.cosmicEnabled() ? YfeeLook.effect("cosmic_glow", 70) : 0) / 100f)));
            glow.setShader(number < 0 ? glowShader(0xFFC83C) : glowShader(0xFF2030));
            glow.setAlpha(glowAlpha);
            int gs = canvas.save();
            canvas.translate(cx, cy);
            canvas.scale(r, r);
            canvas.drawCircle(0, 0, 1f, glow);
            canvas.restoreToCount(gs);
            drawGem(canvas, left, baseTop, h, pulse, number < 0);
            // номер
            if (showNumber()) {
                text.setTextSize(paint.getTextSize() * 0.7f);
                text.setFakeBoldText(true);
                text.setColor(number < 0 ? 0xFFFFC94A : 0xFFFF4A55);
                canvas.drawText(label(number), left + w + h * 0.15f, y - h * 0.08f, text);
            }
            View v = view.get();
            if (anim && v != null && v.isShown() && v.isAttachedToWindow() && v.getWindowVisibility() == View.VISIBLE) {
                v.postInvalidateDelayed(100); // @yfeeeee: 10 к/с вместо 20 — пульс медленный
            }
        }
    }
}
