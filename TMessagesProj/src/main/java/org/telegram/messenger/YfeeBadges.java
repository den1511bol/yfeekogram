/*
 * Значки Yfeekogram: красная молния с порядковым номером рядом с ником. Выдаёт только разработчик:
 * каждая запись реестра подписана закрытым ключом (ECDSA P-256), клиент проверяет подпись.
 * Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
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
    private static final String PUBLIC_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEBV1kjbQ6Xce3bNxMperSpYa4vadvmvVxlpAcO/ZGiynUhwEf31tFtS8IYM7hqR2keJK3CnXXe554fnZropwDhw==";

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
                InputStream in = c.getAssets().open("yfee_badges.json");
                byte[] buf = new byte[in.available()];
                int read = 0;
                while (read < buf.length) {
                    int n = in.read(buf, read, buf.length - read);
                    if (n <= 0) {
                        break;
                    }
                    read += n;
                }
                in.close();
                JSONArray arr = new JSONObject(new String(buf, 0, read, "UTF-8")).getJSONArray("badges");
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
            } catch (Throwable t) {
                FileLog.e(t);
            }
            registry = map;
            return map;
        }
    }

    /** Номер значка пользователя или 0, если значка нет (или подпись не сошлась). */
    public static int numberOf(long userId) {
        Integer n = load().get(userId);
        return n == null ? 0 : n;
    }

    /** Имя со значком рядом, если он есть и включён в настройках. animateView перерисовывается для анимации. */
    public static CharSequence decorate(CharSequence name, long userId, View animateView) {
        try {
            if (name == null || userId <= 0 || !isEnabled()) {
                return name;
            }
            int n = numberOf(userId);
            if (n <= 0) {
                return name;
            }
            SpannableStringBuilder sb = new SpannableStringBuilder(name);
            sb.append(' ');
            int start = sb.length();
            sb.append(showNumber() ? "⚡#" + String.format(Locale.US, "%03d", n) : "⚡");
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

    // ---- отрисовка: молния с мягким пульсирующим свечением и номер ----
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
            float h = paint.getTextSize() * 0.95f;
            float w = boltW(h) + h * 0.15f;
            if (showNumber()) {
                text.setTextSize(paint.getTextSize() * 0.7f);
                text.setFakeBoldText(true);
                w += text.measureText(String.format(Locale.US, "#%03d", number)) + h * 0.1f;
            }
            return (int) Math.ceil(w + h * 0.1f);
        }

        @Override
        public void draw(Canvas canvas, CharSequence t, int start, int end, float x, int top, int y, int bottom, Paint paint) {
            float h = paint.getTextSize() * 0.95f;
            float w = boltW(h);
            float baseTop = y - h * 0.86f;
            float left = x + h * 0.05f;
            boolean anim = animate();
            double phase = anim ? (SystemClock.uptimeMillis() % 1800) / 1800.0 * Math.PI * 2 : 0;
            float pulse = anim ? (float) (0.55 + 0.45 * Math.sin(phase)) : 0.7f;
            // свечение
            float cx = left + w * 0.5f, cy = baseTop + h * 0.5f, r = h * (0.75f + 0.12f * pulse);
            glow.setShader(new RadialGradient(cx, cy, r, new int[]{(((int) (110 * pulse)) << 24) | 0xFF2030, 0x00FF2030}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, glow);
            // молния
            bolt.reset();
            bolt.moveTo(left + w * 0.66f, baseTop);
            bolt.lineTo(left + w * 0.08f, baseTop + h * 0.56f);
            bolt.lineTo(left + w * 0.46f, baseTop + h * 0.56f);
            bolt.lineTo(left + w * 0.30f, baseTop + h);
            bolt.lineTo(left + w * 0.94f, baseTop + h * 0.38f);
            bolt.lineTo(left + w * 0.54f, baseTop + h * 0.38f);
            bolt.close();
            fill.setShader(new LinearGradient(left, baseTop, left + w, baseTop + h, 0xFFFF4A55, 0xFFC4121F, Shader.TileMode.CLAMP));
            canvas.drawPath(bolt, fill);
            // номер
            if (showNumber()) {
                text.setTextSize(paint.getTextSize() * 0.7f);
                text.setFakeBoldText(true);
                text.setColor(0xFFFF4A55);
                canvas.drawText(String.format(Locale.US, "#%03d", number), left + w + h * 0.15f, y - h * 0.08f, text);
            }
            View v = view.get();
            if (anim && v != null) {
                v.postInvalidateOnAnimation();
            }
        }
    }
}
