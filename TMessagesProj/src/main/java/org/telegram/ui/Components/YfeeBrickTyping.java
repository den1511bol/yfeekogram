/*
 * Встроенный плагин «Кирпичный набор» (порт одноимённого плагина AyuGram/exteraGram).
 * Буквы при наборе слетаются кирпичиками с клавиатуры, при стирании рассыпаются.
 * Разработчик: @yfeeeee
 */
package org.telegram.ui.Components;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.SystemClock;
import android.text.Editable;
import android.text.Layout;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

public class YfeeBrickTyping {

    // ---- настройки ----
    public static final String[] FLY_MODES = {"Рой (кирпичики)", "Сканер (кирпичики)", "Целые буквы летят с клавиатуры"};
    public static final String[] SPEED_NAMES = {"Медленно", "Нормально", "Быстро"};
    public static final String[] SIZE_NAMES = {"Мелкие (красивее)", "Средние", "Крупные (легче для телефона)"};
    public static final String[] ERASE_NAMES = {"Осыпать", "Вверх", "Взрыв"};

    private static final float[] SPEEDS = {0.7f, 1.0f, 1.5f};
    private static final float[] CELL_DP = {1.6f, 2.0f, 2.6f};
    private static final int MAX_NEW = 10;
    private static final int MAX_BRICKS = 1000;
    private static final float SETTLE_T = 1.45f;
    private static final float ERASE_T = 0.7f;

    private static class Theme {
        final String name;
        final double h0, h1, s, l0, l1;
        final int settle;
        final int[] erase;

        Theme(String name, double h0, double h1, double s, double l0, double l1, int settle, int[] erase) {
            this.name = name;
            this.h0 = h0;
            this.h1 = h1;
            this.s = s;
            this.l0 = l0;
            this.l1 = l1;
            this.settle = settle;
            this.erase = erase;
        }
    }

    private static final Theme[] THEMES = {
            new Theme("Yfeekogram (красная)", 345, 8, 100, 38, 58, Color.rgb(255, 200, 204), new int[]{Color.rgb(255, 190, 196), Color.rgb(220, 24, 40), Color.rgb(110, 10, 18)}),
            new Theme("Матрица", 105, 150, 100, 42, 62, Color.rgb(200, 255, 216), new int[]{Color.rgb(185, 255, 203), Color.rgb(0, 196, 58), Color.rgb(10, 122, 40)}),
            new Theme("Кровь", -8, 14, 100, 40, 58, Color.rgb(255, 208, 208), new int[]{Color.rgb(255, 201, 201), Color.rgb(224, 18, 18), Color.rgb(122, 10, 10)}),
            new Theme("Неон-фиолет", 265, 320, 100, 52, 68, Color.rgb(236, 208, 255), new int[]{Color.rgb(240, 208, 255), Color.rgb(160, 32, 240), Color.rgb(86, 16, 128)}),
            new Theme("Янтарь", 28, 46, 100, 45, 62, Color.rgb(255, 225, 160), new int[]{Color.rgb(255, 232, 176), Color.rgb(224, 138, 0), Color.rgb(122, 74, 0)}),
            new Theme("Лёд", 185, 215, 100, 52, 70, Color.rgb(207, 239, 255), new int[]{Color.rgb(208, 244, 255), Color.rgb(26, 168, 216), Color.rgb(11, 88, 120)}),
            new Theme("Радуга", 0, 360, 100, 55, 65, Color.rgb(255, 255, 255), new int[]{Color.rgb(255, 255, 255), Color.rgb(124, 200, 255), Color.rgb(160, 112, 255)}),
    };

    public static String[] themeNames() {
        String[] n = new String[THEMES.length + 1];
        for (int i = 0; i < THEMES.length; i++) {
            n[i] = THEMES[i].name;
        }
        n[THEMES.length] = "Свой цвет";
        return n;
    }

    private static final String[] KROWS = {"йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю", "qwertyuiop", "asdfghjkl", "zxcvbnm"};

    private static volatile SharedPreferences prefs;

    private static SharedPreferences p() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_brick", Context.MODE_PRIVATE);
        }
        return r;
    }

    public static boolean isEnabled() {
        SharedPreferences s = p();
        return s == null || (s.getBoolean("enabled", true) && org.telegram.messenger.YfeePlugins.master());
    }

    public static void setEnabled(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("enabled", v).apply();
        }
    }

    public static int getInt(String key, int def) {
        SharedPreferences s = p();
        return s == null ? def : s.getInt(key, def);
    }

    public static void setInt(String key, int v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putInt(key, v).apply();
        }
    }

    public static boolean getHideReal() {
        SharedPreferences s = p();
        return s == null || s.getBoolean("hide_real", true);
    }

    public static void setHideReal(boolean v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putBoolean("hide_real", v).apply();
        }
    }

    public static String getCustomColor() {
        SharedPreferences s = p();
        return s == null ? "#ff2030" : s.getString("custom_color", "#ff2030");
    }

    public static void setCustomColor(String v) {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().putString("custom_color", v).apply();
        }
    }

    public static void resetDefaults() {
        SharedPreferences s = p();
        if (s != null) {
            s.edit().clear().apply();
        }
    }

    // ---- цвет ----
    private static double clamp(double v, double a, double b) {
        return v < a ? a : v > b ? b : v;
    }

    private static double hueToRgb(double m1, double m2, double h) {
        h = h - Math.floor(h);
        if (h < 1.0 / 6) {
            return m1 + (m2 - m1) * h * 6;
        }
        if (h < 0.5) {
            return m2;
        }
        if (h < 2.0 / 3) {
            return m1 + (m2 - m1) * (2.0 / 3 - h) * 6;
        }
        return m1;
    }

    private static int hls(double hDeg, double s, double l) {
        double h = (((hDeg % 360) + 360) % 360) / 360.0;
        s = clamp(s / 100.0, 0, 1);
        l = clamp(l / 100.0, 0, 1);
        double m2 = l <= 0.5 ? l * (1 + s) : l + s - l * s;
        double m1 = 2 * l - m2;
        if (s == 0) {
            int g = (int) Math.round(l * 255);
            return Color.rgb(g, g, g);
        }
        return Color.rgb((int) Math.round(hueToRgb(m1, m2, h + 1.0 / 3) * 255),
                (int) Math.round(hueToRgb(m1, m2, h) * 255),
                (int) Math.round(hueToRgb(m1, m2, h - 1.0 / 3) * 255));
    }

    private static Theme customTheme(String hex) {
        int rgb;
        try {
            String t = hex == null ? "" : hex.trim();
            if (!t.startsWith("#")) {
                t = "#" + t;
            }
            rgb = Color.parseColor(t);
        } catch (Exception e) {
            rgb = Color.rgb(255, 32, 48);
        }
        double r = Color.red(rgb) / 255.0, g = Color.green(rgb) / 255.0, b = Color.blue(rgb) / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        double l = (max + min) / 2, h = 0, s = 0;
        if (max != min) {
            double d = max - min;
            s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
            if (max == r) {
                h = ((g - b) / d + (g < b ? 6 : 0));
            } else if (max == g) {
                h = (b - r) / d + 2;
            } else {
                h = (r - g) / d + 4;
            }
            h *= 60;
        }
        double L = l * 100, S = Math.max(70, s * 100);
        return new Theme("custom", h - 14, h + 14, S, Math.max(35, L - 12), Math.min(78, L + 10), hls(h, 100, 88),
                new int[]{hls(h, 100, 86), hls(h, 100, 50), hls(h, 100, 28)});
    }

    private static Theme currentTheme() {
        int idx = getInt("theme", 0); // по умолчанию красная тема в стиле приложения
        if (idx >= 0 && idx < THEMES.length) {
            return THEMES[idx];
        }
        return customTheme(getCustomColor());
    }

    // ---- модель ----
    private static class Brick {
        float x, y, delay, a0, R, turn, jit, kx, ky, ang;
        int col, r, c;
        boolean settled;
        View view;
    }

    private static class Flyer {
        EditText view;
        Editable text;
        ForegroundColorSpan span;
        android.widget.TextView tv;
        double t0;
        float dur, sx, sy, ex, ey, dir, baseline, w;
        int offset;
        boolean fall;
    }

    private static class Letter {
        EditText view;
        Editable text;
        int offset;
        ArrayList<Brick> bricks = new ArrayList<>();
        double t0;
        float speed;
        boolean erase;
        float lastOx = Float.NaN, lastOy = Float.NaN;
        int mode;
        float ox;
        float kx, ky;
        int maxc;
        View beam;
        int settleCol;
        int[] eraseCols;
        int eraseMode;
        ForegroundColorSpan span;
    }

    // ---- движок ----
    private static final Engine ENGINE = new Engine();

    public static void attach(final EditText view) {
        if (view == null) {
            return;
        }
        view.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                try {
                    if (isEnabled()) {
                        ENGINE.onText(view, s);
                    }
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            }
        });
    }

    private static class Engine {
        private final ArrayList<Letter> letters = new ArrayList<>();
        private final ArrayList<View> pool = new ArrayList<>();
        private final HashMap<String, Object[]> glyphs = new HashMap<>();
        private final HashMap<Integer, String> lastText = new HashMap<>();
        private final Random random = new Random();
        private FrameLayout overlay;
        private ViewGroup root;
        private boolean ticking;
        private int errors;
        private float density = 3f;

        private final Runnable tickRunnable = this::tick;
        private final ArrayList<Flyer> flyers = new ArrayList<>();

        private float[] pointAt(EditText v, int off) {
            Layout lay = v.getLayout();
            if (lay == null) {
                return null;
            }
            off = Math.max(0, Math.min(off, v.length()));
            int line = lay.getLineForOffset(off);
            float x = lay.getPrimaryHorizontal(off) + v.getCompoundPaddingLeft() - v.getScrollX();
            float y = lay.getLineBaseline(line) + v.getExtendedPaddingTop() - v.getScrollY();
            int[] a = new int[2], b = new int[2];
            v.getLocationOnScreen(a);
            overlay.getLocationOnScreen(b);
            return new float[]{a[0] - b[0] + x, a[1] - b[1] + y};
        }

        private void spawnFlyer(EditText view, Editable text, int offset, String ch, float xAdv, boolean fall) {
            try {
                Flyer f = new Flyer();
                f.view = view;
                f.text = text;
                f.offset = offset;
                f.fall = fall;
                f.dir = random.nextBoolean() ? 1f : -1f;
                float speed = SPEEDS[Math.floorMod(getInt("speed", 1), 3)];
                f.dur = (fall ? 0.7f : 0.32f) / speed;
                f.t0 = SystemClock.uptimeMillis() / 1000.0;
                android.widget.TextView tv = new android.widget.TextView(view.getContext());
                tv.setText(ch);
                tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, view.getTextSize());
                tv.setTypeface(view.getTypeface());
                tv.setTextColor(view.getCurrentTextColor());
                tv.setIncludeFontPadding(false);
                tv.setAlpha(0f);
                overlay.addView(tv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                tv.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
                tv.setPivotX(tv.getMeasuredWidth() / 2f);
                tv.setPivotY(tv.getMeasuredHeight() / 2f);
                f.tv = tv;
                f.baseline = tv.getBaseline();
                f.w = tv.getMeasuredWidth();
                if (fall) {
                    float[] o = pointAt(view, offset);
                    if (o == null) {
                        overlay.removeView(tv);
                        return;
                    }
                    f.ex = o[0] + xAdv;
                    f.ey = o[1];
                } else {
                    float[] kp = keyboardPoint(ch);
                    f.sx = kp[0] - f.w / 2f;
                    f.sy = kp[1];
                    if (getHideReal()) {
                        f.span = new ForegroundColorSpan(0);
                        text.setSpan(f.span, offset, offset + 1, 33);
                    }
                }
                flyers.add(f);
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }

        private void removeFlyer(Flyer f) {
            try {
                if (f.tv != null && f.tv.getParent() instanceof ViewGroup) {
                    ((ViewGroup) f.tv.getParent()).removeView(f.tv);
                }
                if (f.span != null && f.text != null) {
                    f.text.removeSpan(f.span);
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }

        private boolean stepFlyer(Flyer f, double now) {
            float t = (float) ((now - f.t0) / f.dur);
            if (t < 0) {
                return true;
            }
            if (t >= 1f) {
                removeFlyer(f);
                return false;
            }
            if (f.fall) {
                float p = t;
                f.tv.setTranslationX(f.ex + f.dir * dp(18) * p);
                f.tv.setTranslationY(f.ey - f.baseline + dp(54) * p * p);
                f.tv.setRotation(f.dir * 60f * p);
                f.tv.setAlpha(1f - p);
                f.tv.setScaleX(1f - 0.3f * p);
                f.tv.setScaleY(1f - 0.3f * p);
                return true;
            }
            int off = f.offset;
            if (f.span != null && f.text != null) {
                int s = f.text.getSpanStart(f.span);
                if (s >= 0) {
                    off = s;
                }
            }
            float[] o = pointAt(f.view, off);
            if (o == null) {
                removeFlyer(f);
                return false;
            }
            float e = easeOut(t);
            float x = f.sx + (o[0] - f.sx) * e;
            float y = f.sy + (o[1] - f.sy) * e - (float) Math.sin(Math.PI * t) * dp(34);
            f.tv.setTranslationX(x);
            f.tv.setTranslationY(y - f.baseline);
            float sc = 1.5f - 0.5f * e;
            f.tv.setScaleX(sc);
            f.tv.setScaleY(sc);
            f.tv.setRotation((1f - e) * f.dir * 24f);
            f.tv.setAlpha(Math.min(1f, 0.25f + t * 1.6f));
            return true;
        }

        private float dp(float v) {
            return v * density;
        }

        private int activeBricks() {
            int n = 0;
            for (Letter l : letters) {
                n += l.bricks.size();
            }
            return n;
        }

        private void ensureOverlay(View view) {
            ViewGroup r = (ViewGroup) view.getRootView();
            if (overlay != null && root == r && overlay.getParent() != null) {
                return;
            }
            dropOverlay();
            density = view.getContext().getResources().getDisplayMetrics().density;
            FrameLayout ov = new FrameLayout(view.getContext());
            ov.setClickable(false);
            ov.setFocusable(false);
            r.addView(ov, new FrameLayout.LayoutParams(-1, -1));
            overlay = ov;
            root = r;
        }

        private void dropOverlay() {
            try {
                if (overlay != null && overlay.getParent() instanceof ViewGroup) {
                    ((ViewGroup) overlay.getParent()).removeView(overlay);
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
            overlay = null;
            root = null;
            pool.clear();
        }

        private View newView(int color, int w, int h) {
            View v = pool.isEmpty() ? null : pool.remove(pool.size() - 1);
            if (v == null) {
                v = new View(overlay.getContext());
                overlay.addView(v, new FrameLayout.LayoutParams(w, h));
            } else {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                lp.width = w;
                lp.height = h;
                v.setLayoutParams(lp);
            }
            v.setBackgroundColor(color);
            v.setAlpha(1f);
            v.setVisibility(View.VISIBLE);
            return v;
        }

        private void freeView(View v) {
            try {
                v.setVisibility(View.GONE);
                pool.add(v);
            } catch (Throwable ignore) {
            }
        }

        // глиф -> набор клеток: {x, y, r, c}
        private Object[] glyph(EditText view, String ch, float cell) {
            float size = view.getTextSize();
            String key = ch + "|" + Math.round(size) + "|" + Math.round(cell * 10) + "|" + System.identityHashCode(view.getTypeface());
            Object[] cached = glyphs.get(key);
            if (cached != null) {
                return cached;
            }
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextSize(size);
            paint.setTypeface(view.getTypeface());
            paint.setColor(-1);
            Paint.FontMetrics fm = paint.getFontMetrics();
            float asc = -fm.ascent, desc = fm.descent;
            int w = Math.max(1, (int) Math.ceil(paint.measureText(ch)) + 2);
            int h = Math.max(1, (int) Math.ceil(asc + desc) + 2);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            new Canvas(bmp).drawText(ch, 1f, asc, paint);
            ArrayList<float[]> cells = new ArrayList<>();
            int rows = (int) Math.ceil(h / cell);
            for (int r = 0; r < rows; r++) {
                float shift = (r % 2) * cell / 2f;
                int c = 0;
                while (c * cell + shift < w) {
                    int px = (int) (c * cell + shift + cell / 2f);
                    int py = (int) (r * cell + cell / 2f);
                    if (px < w && py < h) {
                        int a = (bmp.getPixel(px, py) >> 24) & 255;
                        if (a > 90) {
                            cells.add(new float[]{c * cell + shift, r * cell - asc, r, c});
                        }
                    }
                    c++;
                }
            }
            bmp.recycle();
            Object[] res = {cells, paint.measureText(ch)};
            if (glyphs.size() > 400) {
                glyphs.clear();
            }
            glyphs.put(key, res);
            return res;
        }

        private float[] keyboardPoint(String ch) {
            Rect rect = new Rect();
            root.getWindowVisibleDisplayFrame(rect);
            int H = root.getHeight(), W = root.getWidth();
            float kbh = H - rect.bottom;
            float fx = 0.5f;
            int row = 1;
            String lc = ch.toLowerCase();
            for (int i = 0; i < KROWS.length; i++) {
                int k = KROWS[i].indexOf(lc);
                if (k >= 0) {
                    int r = i % 3;
                    fx = (float) (0.04 + 0.92 * ((k + 0.5 + r * 0.3 * 0.6) / 12.2));
                    row = r;
                    break;
                }
            }
            float y = kbh > dp(120) ? rect.bottom + kbh * (0.22f + row * 0.2f) : H + dp(30);
            return new float[]{W * fx, y};
        }

        void onText(EditText view, Editable text) {
            int key = System.identityHashCode(view);
            String cur = text.toString();
            String prev = lastText.get(key);
            if (prev == null) {
                prev = "";
            }
            if (lastText.size() > 64) {
                lastText.clear();
            }
            lastText.put(key, cur);
            // общий префикс и суффикс
            int pfx = 0, n = Math.min(prev.length(), cur.length());
            while (pfx < n && prev.charAt(pfx) == cur.charAt(pfx)) {
                pfx++;
            }
            int sfx = 0;
            while (sfx < n - pfx && prev.charAt(prev.length() - 1 - sfx) == cur.charAt(cur.length() - 1 - sfx)) {
                sfx++;
            }
            String removed = prev.substring(pfx, prev.length() - sfx);
            String inserted = cur.substring(pfx, cur.length() - sfx);
            if (inserted.length() > MAX_NEW || removed.length() > MAX_NEW || (inserted.isEmpty() && removed.isEmpty())) {
                return;
            }
            // замена текста подсказкой/автоисправлением и вставки: буквы уже стоят, кирпичи на них не ставим
            if (!removed.isEmpty() && !inserted.isEmpty() || inserted.length() > 3) {
                return;
            }
            ensureOverlay(view);
            if (Math.floorMod(getInt("fly_mode", 2), 3) == 2) { // @yfeeeee: целые буквы летят с клавиатуры
                if (!removed.isEmpty() && inserted.isEmpty()) {
                    float xAdv = 0;
                    for (int k = 0; k < removed.length() && flyers.size() < 24; k++) {
                        String ch = String.valueOf(removed.charAt(k));
                        float w = view.getPaint().measureText(ch);
                        if (!ch.trim().isEmpty()) {
                            spawnFlyer(view, text, pfx, ch, xAdv, true);
                        }
                        xAdv += w;
                    }
                }
                for (int k = 0; k < inserted.length() && flyers.size() < 40; k++) {
                    String ch = String.valueOf(inserted.charAt(k));
                    if (!ch.trim().isEmpty()) {
                        spawnFlyer(view, text, pfx + k, ch, 0, false);
                    }
                }
                if (!flyers.isEmpty() && !ticking) {
                    ticking = true;
                    AndroidUtilities.runOnUIThread(tickRunnable, 16);
                }
                return;
            }
            Theme theme = currentTheme();
            float speed = SPEEDS[Math.floorMod(getInt("speed", 1), 3)];
            float cell = dp(CELL_DP[Math.floorMod(getInt("size", 1), 3)]);
            double now = SystemClock.uptimeMillis() / 1000.0;
            if (!removed.isEmpty() && inserted.isEmpty()) {
                spawnErase(view, pfx, removed, theme, speed, cell, now);
            }
            for (int k = 0; k < inserted.length(); k++) {
                String ch = String.valueOf(inserted.charAt(k));
                if (ch.trim().isEmpty()) {
                    continue;
                }
                int load = activeBricks();
                if (load > MAX_BRICKS) {
                    break;
                }
                boolean dup = false;
                for (Letter ex : letters) {
                    if (!ex.erase && ex.view == view && ex.offset == pfx + k) {
                        dup = true;
                        break;
                    }
                }
                if (dup) {
                    continue;
                }
                // при быстром наборе кирпичи крупнее (их меньше), а не пропуск анимации
                float c = cell * (load < MAX_BRICKS * 0.25 ? 1f : load < MAX_BRICKS * 0.5 ? 1.5f : load < MAX_BRICKS * 0.8 ? 2.2f : 3.2f);
                spawnLetter(view, text, pfx + k, ch, theme, speed, c, now + k * 0.03);
            }
            if (!letters.isEmpty() && !ticking) {
                ticking = true;
                AndroidUtilities.runOnUIThread(tickRunnable, 16);
            }
        }

        @SuppressWarnings("unchecked")
        private void spawnLetter(EditText view, Editable text, int offset, String ch, Theme theme, float speed, float cell, double t0) {
            Object[] g = glyph(view, ch, cell);
            ArrayList<float[]> cells = (ArrayList<float[]>) g[0];
            Letter L = new Letter();
            L.view = view;
            L.text = text;
            L.offset = offset;
            L.t0 = t0;
            L.speed = speed;
            L.mode = Math.floorMod(getInt("fly_mode", 2), 3) % 2;
            L.settleCol = theme.settle;
            float[] kp = keyboardPoint(ch);
            L.kx = kp[0];
            L.ky = kp[1];
            int maxc = 0;
            for (float[] c : cells) {
                maxc = Math.max(maxc, (int) c[3]);
            }
            L.maxc = maxc;
            int size = Math.max(1, Math.round(cell - 0.4f * density));
            float d3 = density / 3f;
            for (float[] c : cells) {
                Brick b = new Brick();
                b.x = c[0];
                b.y = c[1];
                b.r = (int) c[2];
                b.c = (int) c[3];
                b.kx = L.kx + (random.nextFloat() * 28 - 14) * d3;
                b.ky = L.ky + (random.nextFloat() * 16 - 8) * d3;
                b.delay = random.nextFloat() * 0.16f + b.c * 0.002f;
                b.a0 = random.nextFloat() * (float) (Math.PI * 2);
                b.R = (18 + random.nextFloat() * 52) * d3;
                b.turn = (3 + random.nextFloat() * 3) * (random.nextBoolean() ? 1 : -1);
                b.jit = (random.nextFloat() * 8 - 4) * d3;
                double hue = theme.h0 + random.nextDouble() * (theme.h1 - theme.h0);
                double lig = theme.l0 + random.nextDouble() * (theme.l1 - theme.l0);
                b.col = hls(hue, theme.s, lig);
                b.view = newView(b.col, size, size);
                b.view.setTranslationX(L.kx);
                b.view.setTranslationY(L.ky);
                L.bricks.add(b);
            }
            if (L.mode == 1) {
                L.beam = newView(L.settleCol, Math.max(2, Math.round(density * 1.2f)), Math.round(view.getTextSize() * 1.15f));
                L.beam.setVisibility(View.GONE);
            }
            if (getHideReal()) {
                try {
                    L.span = new ForegroundColorSpan(0);
                    text.setSpan(L.span, offset, offset + 1, 33);
                } catch (Throwable t) {
                    FileLog.e(t);
                    L.span = null;
                }
            }
            letters.add(L);
        }

        @SuppressWarnings("unchecked")
        private void spawnErase(EditText view, int start, String removed, Theme theme, float speed, float cell, double now) {
            float xAdv = 0;
            for (int k = 0; k < removed.length(); k++) {
                if (activeBricks() > MAX_BRICKS) {
                    break;
                }
                String ch = String.valueOf(removed.charAt(k));
                ArrayList<float[]> cells;
                float width;
                if (ch.trim().isEmpty()) {
                    cells = new ArrayList<>();
                    width = view.getTextSize() * 0.3f;
                } else {
                    Object[] g = glyph(view, ch, cell);
                    cells = (ArrayList<float[]>) g[0];
                    width = (Float) g[1];
                }
                Letter L = new Letter();
                L.view = view;
                L.offset = start;
                L.t0 = now;
                L.speed = speed;
                L.erase = true;
                L.eraseMode = Math.floorMod(getInt("erase", 0), 3);
                L.eraseCols = theme.erase;
                L.settleCol = theme.settle;
                L.ox = xAdv;
                xAdv += width;
                int size = Math.max(1, Math.round(cell - 0.4f * density));
                for (float[] c : cells) {
                    Brick b = new Brick();
                    b.x = c[0];
                    b.y = c[1];
                    b.r = (int) c[2];
                    b.c = (int) c[3];
                    b.delay = (b.c % 5) * 0.02f;
                    b.ang = b.c * 2.399f + b.r * 1.7f;
                    b.jit = ((b.c * 7 + b.r * 3) % 9) - 4;
                    b.view = newView(L.settleCol, size, size);
                    L.bricks.add(b);
                }
                letters.add(L);
            }
        }

        private float[] origin(Letter L) {
            EditText v = L.view;
            Layout lay = v.getLayout();
            if (lay == null) {
                return null;
            }
            int off = L.offset;
            if (L.span != null && L.text != null) {
                int s = L.text.getSpanStart(L.span);
                if (s >= 0) {
                    off = s;
                }
            }
            off = Math.max(0, Math.min(off, v.length()));
            int line = lay.getLineForOffset(off);
            float x = lay.getPrimaryHorizontal(off) + v.getCompoundPaddingLeft() - v.getScrollX();
            float y = lay.getLineBaseline(line) + v.getExtendedPaddingTop() - v.getScrollY();
            int[] a = new int[2], b = new int[2];
            v.getLocationOnScreen(a);
            overlay.getLocationOnScreen(b);
            return new float[]{a[0] - b[0] + x + (L.erase ? L.ox : 0), a[1] - b[1] + y};
        }

        private void tick() {
            try {
                double now = SystemClock.uptimeMillis() / 1000.0;
                ArrayList<Letter> alive = new ArrayList<>();
                for (Letter L : letters) {
                    if (step(L, now)) {
                        alive.add(L);
                    } else {
                        finish(L);
                    }
                }
                letters.clear();
                letters.addAll(alive);
                if (!flyers.isEmpty()) {
                    ArrayList<Flyer> keep = new ArrayList<>();
                    for (Flyer f : flyers) {
                        if (stepFlyer(f, now)) {
                            keep.add(f);
                        }
                    }
                    flyers.clear();
                    flyers.addAll(keep);
                }
                errors = 0;
            } catch (Throwable t) {
                errors++;
                FileLog.e(t);
                if (errors >= 3) {
                    reset();
                    return;
                }
            }
            if (!letters.isEmpty() || !flyers.isEmpty()) {
                AndroidUtilities.runOnUIThread(tickRunnable, 16);
            } else {
                ticking = false;
                dropOverlay();
            }
        }

        private float clamp01(float v) {
            return v < 0 ? 0 : v > 1 ? 1 : v;
        }

        private float easeOut(float p) {
            return 1 - (float) Math.pow(1 - p, 3);
        }

        private float easeBack(float p) {
            float c = 1.9f;
            return 1 + (c + 1) * (float) Math.pow(p - 1, 3) + c * (float) Math.pow(p - 1, 2);
        }

        private boolean step(Letter L, double now) {
            float t = (float) ((now - L.t0) * L.speed);
            if (t < 0) {
                return true;
            }
            float[] o;
            try {
                o = origin(L);
            } catch (Throwable e) {
                return false;
            }
            if (o == null) {
                return false;
            }
            float ox = o[0], oy = o[1];
            if (L.erase) {
                if (t > ERASE_T) {
                    return false;
                }
                stepErase(L, t, ox, oy);
                return true;
            }
            if (t > SETTLE_T) {
                return false;
            }
            float fade = t < SETTLE_T - 0.4f ? 1f : Math.max(0f, (SETTLE_T - t) / 0.4f);
            boolean same = L.lastOx == ox && L.lastOy == oy;
            L.lastOx = ox;
            L.lastOy = oy;
            for (Brick b : L.bricks) {
                if (same && b.settled && fade >= 1f) {
                    continue; // осевший кирпич на месте
                }
                float x, y;
                boolean done;
                if (L.mode == 1) {
                    float p = clamp01((t - 0.08f - b.c * 0.03f) / 0.5f);
                    float e = easeOut(p);
                    x = ox + b.x + (b.kx - ox - b.x) * (1 - e) + b.jit * (1 - p) * 0.6f;
                    y = oy + b.y + (b.ky - oy - b.y) * (1 - e);
                    done = p >= .92f;
                } else {
                    float p = clamp01((t - b.delay) / 0.85f);
                    float e = easeBack(p);
                    float orb = b.R * (1 - easeOut(p));
                    x = ox + b.x + (b.kx - ox - b.x) * (1 - e) + orb * (float) Math.cos(b.a0 + b.turn * p);
                    y = oy + b.y + (b.ky - oy - b.y) * (1 - e) + orb * (float) Math.sin(b.a0 + b.turn * p) * 0.7f;
                    done = p >= .9f;
                }
                b.view.setTranslationX(x);
                b.view.setTranslationY(y);
                if (done && !b.settled) {
                    b.settled = true;
                    b.view.setBackgroundColor(L.settleCol);
                }
                if (fade < 1f) {
                    b.view.setAlpha(fade);
                }
            }
            if (L.mode == 1 && L.beam != null) {
                float front = (t - 0.08f) / 0.03f + 6;
                if (front > 0 && front < L.maxc + 12) {
                    L.beam.setVisibility(View.VISIBLE);
                    float cell = dp(CELL_DP[Math.floorMod(getInt("size", 1), 3)]);
                    L.beam.setTranslationX(ox + front * cell * 0.99f);
                    L.beam.setTranslationY(oy - L.view.getTextSize() * 0.95f);
                } else {
                    L.beam.setVisibility(View.GONE);
                }
            }
            return true;
        }

        private void stepErase(Letter L, float t, float ox, float oy) {
            int mode = L.eraseMode;
            float d = density / 3f;
            for (Brick b : L.bricks) {
                float q = t - b.delay;
                if (q <= 0) {
                    b.view.setTranslationX(ox + b.x);
                    b.view.setTranslationY(oy + b.y);
                    continue;
                }
                float dx, dy;
                if (mode == 1) {
                    dx = b.jit * q * 6 * d;
                    dy = -(90 * q * q + 30 * q) * d;
                } else if (mode == 2) {
                    float sp = (70 + (b.r % 4) * 14) * d;
                    dx = (float) Math.cos(b.ang) * q * sp;
                    dy = (float) Math.sin(b.ang) * q * sp + 60 * q * q * d;
                } else {
                    dx = b.jit * q * 14 * d;
                    dy = (120 * q * q + 20 * q) * d;
                }
                b.view.setTranslationX(ox + b.x + dx);
                b.view.setTranslationY(oy + b.y + dy);
                int col = q < .25f ? L.eraseCols[0] : ((b.c + b.r) % 3 != 0 ? L.eraseCols[1] : L.eraseCols[2]);
                b.view.setBackgroundColor(col);
                b.view.setAlpha(Math.max(0f, 1 - q / .55f));
            }
        }

        private void finish(Letter L) {
            for (Brick b : L.bricks) {
                freeView(b.view);
            }
            if (L.beam != null) {
                freeView(L.beam);
            }
            if (L.span != null && L.text != null) {
                try {
                    L.text.removeSpan(L.span);
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            }
        }

        /** Аварийный выход после повторных ошибок: показать весь текст и выключить анимацию. */
        private void reset() {
            for (Letter L : letters) {
                finish(L);
            }
            letters.clear();
            for (Flyer f : flyers) {
                removeFlyer(f);
            }
            flyers.clear();
            ticking = false;
            dropOverlay();
            setEnabled(false);
            FileLog.e("Кирпичный набор отключён после повторных ошибок");
        }
    }
}
