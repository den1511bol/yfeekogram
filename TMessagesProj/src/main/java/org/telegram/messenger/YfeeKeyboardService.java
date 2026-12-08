/*
 * Клавиатура Yfeekogram: своя экранная клавиатура приложения. По умолчанию выключена,
 * человек включает её сам в системных настройках. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

import java.util.ArrayList;

public class YfeeKeyboardService extends InputMethodService {

    static final int SHIFT = -1, DEL = -2, ENTER = -3, SYMS = -4, LANG = -5, SPACE = -6, SPACER = -7;

    public static final String[] THEME_NAMES = {"Красная ночь", "Чёрная", "Светлая"};
    public static final String[] HEIGHT_NAMES = {"Компактная", "Обычная", "Высокая"};
    public static final String[] LANG_NAMES = {"Русский", "English"};
    private static final float[] HEIGHT_DP = {48f, 54f, 62f};
    // фон, клавиша, нажатая, служебная, текст, акцент
    private static final int[][] COLORS = {
            {0xFF150507, 0xFF2D0B0E, 0xFF4A1218, 0xFF220809, 0xFFDBABAF, 0xFFD92B3A},
            {0xFF0A0A0A, 0xFF1C1C1C, 0xFF333333, 0xFF141414, 0xFFE6E6E6, 0xFFD92B3A},
            {0xFFECECEC, 0xFFFFFFFF, 0xFFD0D0D0, 0xFFDADADA, 0xFF202020, 0xFFD92B3A},
    };

    private static volatile SharedPreferences prefs;

    public static SharedPreferences prefs() {
        SharedPreferences r = prefs;
        if (r == null) {
            Context c = ApplicationLoader.applicationContext;
            if (c == null) {
                return null;
            }
            prefs = r = c.getSharedPreferences("yfee_kb", Context.MODE_PRIVATE);
        }
        return r;
    }

    public static int getInt(String k, int d) {
        SharedPreferences s = prefs();
        return s == null ? d : s.getInt(k, d);
    }

    public static void setInt(String k, int v) {
        SharedPreferences s = prefs();
        if (s != null) {
            s.edit().putInt(k, v).apply();
        }
    }

    public static boolean getBool(String k, boolean d) {
        SharedPreferences s = prefs();
        return s == null ? d : s.getBoolean(k, d);
    }

    public static void setBool(String k, boolean v) {
        SharedPreferences s = prefs();
        if (s != null) {
            s.edit().putBoolean(k, v).apply();
        }
    }

    public static void resetDefaults() {
        SharedPreferences s = prefs();
        if (s != null) {
            s.edit().clear().apply();
        }
    }

    private KbView view;

    @Override
    public View onCreateInputView() {
        view = new KbView(this);
        sug = new SugView(this);
        android.widget.LinearLayout root = new android.widget.LinearLayout(this);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        root.addView(sug, new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * getResources().getDisplayMetrics().density)));
        root.addView(view, new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        return root;
    }

    private SugView sug;
    private boolean sugAllowed = true;

    /** Слово слева от курсора (буквы и апостроф). */
    String wordBeforeCursor() {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) {
                return "";
            }
            CharSequence t = ic.getTextBeforeCursor(32, 0);
            if (t == null) {
                return "";
            }
            int i = t.length();
            while (i > 0 && (Character.isLetter(t.charAt(i - 1)) || t.charAt(i - 1) == '\'' || t.charAt(i - 1) == '-')) {
                i--;
            }
            return t.subSequence(i, t.length()).toString();
        } catch (Throwable e) {
            return "";
        }
    }

    void updateSuggestions() {
        if (sug == null) {
            return;
        }
        if (!sugAllowed || !getBool("suggest", true)) {
            sug.setWords(new ArrayList<>(), "");
            return;
        }
        String w = wordBeforeCursor();
        boolean ru = view == null || view.isRu();
        sug.setWords(w.isEmpty() ? new ArrayList<>() : YfeeWords.suggest(w, ru), w);
    }

    void pickSuggestion(String word, String prefix) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || word == null) {
            return;
        }
        ic.beginBatchEdit();
        ic.deleteSurroundingText(prefix.length(), 0);
        ic.commitText(word + " ", 1);
        ic.endBatchEdit();
        YfeeWords.learn(word);
        updateSuggestions();
        if (view != null) {
            view.autoShift();
        }
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        if (view == null) {
            return;
        }
        int cls = info == null ? 0 : info.inputType & InputType.TYPE_MASK_CLASS;
        int var = info == null ? 0 : info.inputType & InputType.TYPE_MASK_VARIATION;
        sugAllowed = cls == InputType.TYPE_CLASS_TEXT && var != InputType.TYPE_TEXT_VARIATION_PASSWORD
                && var != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD && var != InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                && var != InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS && var != InputType.TYPE_TEXT_VARIATION_URI;
        view.reload(cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE || cls == InputType.TYPE_CLASS_DATETIME);
        view.autoShift();
        updateSuggestions();
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd, int candStart, int candEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candStart, candEnd);
        if (view != null) {
            view.autoShift();
        }
        updateSuggestions();
    }

    // ---------------------------------------------------------------------------------
    private static class Key {
        final String label;
        final int code;
        final float weight;
        final RectF rect = new RectF();

        Key(String label, int code, float weight) {
            this.label = label;
            this.code = code;
            this.weight = weight;
        }
    }

    /** Строка подсказок над клавишами. */
    private static class SugView extends View {
        private final YfeeKeyboardService ime;
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG), sep = new Paint();
        private ArrayList<String> words = new ArrayList<>();
        private String prefix = "";

        SugView(YfeeKeyboardService ime) {
            super(ime);
            this.ime = ime;
            text.setTextAlign(Paint.Align.CENTER);
        }

        void setWords(ArrayList<String> w, String pre) {
            words = w;
            prefix = pre;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int[] c = COLORS[Math.floorMod(getInt("theme", 0), COLORS.length)];
            canvas.drawColor(c[3]);
            text.setTextSize(getHeight() * 0.42f);
            text.setColor(c[4]);
            sep.setColor(c[2]);
            int n = 3;
            float cw = getWidth() / (float) n;
            for (int i = 0; i < words.size() && i < n; i++) {
                float cx = cw * i + cw / 2;
                String t = words.get(i);
                float max = cw - 16;
                while (text.measureText(t) > max && t.length() > 2) {
                    t = t.substring(0, t.length() - 1);
                }
                canvas.drawText(t, cx, getHeight() / 2f + text.getTextSize() * 0.35f, text);
                if (i > 0) {
                    canvas.drawRect(cw * i - 1, getHeight() * 0.2f, cw * i, getHeight() * 0.8f, sep);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP && !words.isEmpty()) {
                int i = (int) (e.getX() / (getWidth() / 3f));
                if (i >= 0 && i < words.size()) {
                    try {
                        ime.pickSuggestion(words.get(i), prefix);
                    } catch (Throwable t) {
                        FileLog.e(t);
                    }
                }
            }
            return true;
        }
    }

    private static class KbView extends View {
        private final YfeeKeyboardService ime;
        private final ArrayList<ArrayList<Key>> rows = new ArrayList<>();
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private Key pressed;
        private boolean shift, caps, syms, forceSyms;
        private long lastShiftTap;
        private int lang;
        private float gap, keyH, pad;
        private int[] c = COLORS[0];

        private final Runnable repeat = new Runnable() {
            @Override
            public void run() {
                if (pressed != null && pressed.code == DEL) {
                    ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
                    ime.updateSuggestions();
                    handler.postDelayed(this, 45);
                }
            }
        };

        private float lift;
        private int bottomInset;
        private boolean lpFired;

        /** Долгое нажатие: ё на «е», ъ на «ь». */
        private String altFor(Key k) {
            if (k == null || syms || lang != 0 || k.code <= 0) {
                return null;
            }
            if (k.label.equals("е")) {
                return "ё";
            }
            if (k.label.equals("ь")) {
                return "ъ";
            }
            return null;
        }

        private final Runnable longPress = new Runnable() {
            @Override
            public void run() {
                String alt = altFor(pressed);
                InputConnection ic = ime.getCurrentInputConnection();
                if (alt == null || ic == null) {
                    return;
                }
                lpFired = true;
                if ((shift || caps) && !syms) {
                    alt = alt.toUpperCase();
                }
                ic.commitText(alt, 1);
                if (shift && !caps) {
                    shift = false;
                }
                if (getBool("vibrate", true)) {
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                }
                invalidate();
                ime.updateSuggestions();
            }
        };

        KbView(YfeeKeyboardService ime) {
            super(ime);
            this.ime = ime;
            float d = getResources().getDisplayMetrics().density;
            gap = 4 * d;
            pad = 3 * d;
            lift = 6 * d;
            // @yfeeeee: клавиатура не должна уходить под кнопки навигации
            try {
                int id = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
                if (android.os.Build.VERSION.SDK_INT >= 35 && id > 0) {
                    bottomInset = getResources().getDimensionPixelSize(id);
                }
            } catch (Throwable ignore) {
            }
            setOnApplyWindowInsetsListener((v, insets) -> {
                int b = insets.getSystemWindowInsetBottom();
                if (b != bottomInset && (b > 0 || android.os.Build.VERSION.SDK_INT < 35)) {
                    bottomInset = b;
                    requestLayout();
                }
                return insets;
            });
            text.setTextAlign(Paint.Align.CENTER);
            reload(false);
        }

        boolean isRu() {
            return lang == 0 && !syms;
        }

        void reload(boolean numeric) {
            c = COLORS[Math.floorMod(getInt("theme", 0), COLORS.length)];
            lang = Math.floorMod(getInt("lang", 0), 2);
            forceSyms = numeric;
            syms = numeric;
            keyH = HEIGHT_DP[Math.floorMod(getInt("height", 1), HEIGHT_DP.length)] * getResources().getDisplayMetrics().density;
            build();
            requestLayout();
            invalidate();
        }

        private void addChars(ArrayList<Key> row, String chars) {
            for (int i = 0; i < chars.length(); i++) {
                row.add(new Key(String.valueOf(chars.charAt(i)), chars.charAt(i), 1f));
            }
        }

        private void build() {
            rows.clear();
            if (getBool("numrow", false) && !syms) {
                ArrayList<Key> r = new ArrayList<>();
                addChars(r, "1234567890");
                rows.add(r);
            }
            ArrayList<Key> r1 = new ArrayList<>(), r2 = new ArrayList<>(), r3 = new ArrayList<>(), r4 = new ArrayList<>();
            if (syms) {
                addChars(r1, "1234567890");
                addChars(r2, "-/:;()₽&@\"");
                addChars(r3, ".,?!'");
                r3.add(new Key("⌫", DEL, 1.5f));
            } else if (lang == 0) {
                addChars(r1, "йцукенгшщзх");
                addChars(r2, "фывапролджэ");
                r3.add(new Key("⇧", SHIFT, 1.4f));
                addChars(r3, "ячсмитьбю");
                r3.add(new Key("⌫", DEL, 1.4f));
            } else {
                addChars(r1, "qwertyuiop");
                r2.add(new Key("", SPACER, 0.5f));
                addChars(r2, "asdfghjkl");
                r2.add(new Key("", SPACER, 0.5f));
                r3.add(new Key("⇧", SHIFT, 1.5f));
                addChars(r3, "zxcvbnm");
                r3.add(new Key("⌫", DEL, 1.5f));
            }
            r4.add(new Key(syms ? (lang == 0 ? "АБВ" : "ABC") : "?123", SYMS, 1.7f));
            r4.add(new Key(lang == 0 ? "RU" : "EN", LANG, 1.4f));
            r4.add(new Key(",", ',', 1.2f));
            r4.add(new Key("", SPACE, 3.6f));
            r4.add(new Key(".", '.', 1.2f));
            r4.add(new Key("↵", ENTER, 1.8f));
            rows.add(r1);
            rows.add(r2);
            rows.add(r3);
            rows.add(r4);
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            int h = (int) (rows.size() * (keyH + gap) + pad * 2 + lift + bottomInset);
            setMeasuredDimension(w, h);
        }

        private void layoutKeys() {
            float w = getWidth();
            float y = pad;
            for (ArrayList<Key> row : rows) {
                float total = 0;
                for (Key k : row) {
                    total += k.weight;
                }
                float avail = w - pad * 2 - gap * (row.size() - 1);
                float x = pad;
                for (Key k : row) {
                    float kw = avail * k.weight / total;
                    k.rect.set(x, y, x + kw, y + keyH);
                    x += kw + gap;
                }
                y += keyH + gap;
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            layoutKeys();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            layoutKeys();
            canvas.drawColor(c[0]);
            float radius = keyH * 0.22f;
            text.setTextSize(keyH * 0.40f);
            for (ArrayList<Key> row : rows) {
                for (Key k : row) {
                    if (k.code == SPACER) {
                        continue;
                    }
                    boolean special = k.code == SHIFT || k.code == DEL || k.code == SYMS || k.code == LANG || k.code == ENTER;
                    int col = k == pressed ? c[2] : (special ? c[3] : c[1]);
                    if (k.code == ENTER) {
                        col = k == pressed ? c[2] : c[5];
                    } else if (k.code == SHIFT && (shift || caps)) {
                        col = caps ? c[5] : c[2];
                    }
                    bg.setColor(col);
                    canvas.drawRoundRect(k.rect, radius, radius, bg);
                    String label = k.label;
                    if (k.code > 0 && (shift || caps) && !syms) {
                        label = label.toUpperCase();
                    }
                    text.setColor(k.code == ENTER ? 0xFFFFFFFF : c[4]);
                    float ty = k.rect.centerY() - (text.descent() + text.ascent()) / 2f;
                    canvas.drawText(label, k.rect.centerX(), ty, text);
                    String alt = altFor(k);
                    if (alt != null) {
                        float sz = text.getTextSize();
                        text.setTextSize(sz * 0.5f);
                        text.setAlpha(150);
                        canvas.drawText(alt, k.rect.right - k.rect.width() * 0.2f, k.rect.top + sz * 0.5f, text);
                        text.setTextSize(sz);
                        text.setAlpha(255);
                    }
                }
            }
        }

        private Key keyAt(float x, float y) {
            for (ArrayList<Key> row : rows) {
                for (Key k : row) {
                    if (k.code != SPACER && k.rect.contains(x, y)) {
                        return k;
                    }
                }
            }
            return null;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    pressed = keyAt(e.getX(), e.getY());
                    if (pressed != null) {
                        if (getBool("vibrate", true)) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        }
                        if (pressed.code == DEL) {
                            ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
                            ime.updateSuggestions();
                            handler.postDelayed(repeat, 380);
                        }
                        lpFired = false;
                        if (altFor(pressed) != null) {
                            handler.postDelayed(longPress, 380);
                        }
                    }
                    invalidate();
                    return true;
                }
                case MotionEvent.ACTION_MOVE: {
                    if (pressed != null && !pressed.rect.contains(e.getX(), e.getY())) {
                        handler.removeCallbacks(repeat);
                        handler.removeCallbacks(longPress);
                        pressed = null;
                        invalidate();
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    handler.removeCallbacks(repeat);
                    handler.removeCallbacks(longPress);
                    Key k = pressed;
                    pressed = null;
                    invalidate();
                    if (k != null && k.code != DEL && !lpFired) {
                        try {
                            handle(k);
                        } catch (Throwable t) {
                            FileLog.e(t);
                        }
                        ime.updateSuggestions();
                    }
                    return true;
                }
                case MotionEvent.ACTION_CANCEL: {
                    handler.removeCallbacks(repeat);
                    handler.removeCallbacks(longPress);
                    pressed = null;
                    invalidate();
                    return true;
                }
                default:
                    return true;
            }
        }

        private void handle(Key k) {
            InputConnection ic = ime.getCurrentInputConnection();
            switch (k.code) {
                case SHIFT: {
                    long now = System.currentTimeMillis();
                    if (now - lastShiftTap < 350) {
                        caps = true;
                        shift = true;
                    } else if (caps) {
                        caps = false;
                        shift = false;
                    } else {
                        shift = !shift;
                    }
                    lastShiftTap = now;
                    invalidate();
                    break;
                }
                case SYMS:
                    syms = !syms;
                    build();
                    requestLayout();
                    invalidate();
                    break;
                case LANG:
                    lang = 1 - lang;
                    setInt("lang", lang);
                    syms = forceSyms && syms;
                    build();
                    requestLayout();
                    invalidate();
                    break;
                case SPACE:
                    if (ic != null) {
                        YfeeWords.learn(ime.wordBeforeCursor());
                        ic.commitText(" ", 1);
                    }
                    break;
                case ENTER: {
                    if (ic == null) {
                        break;
                    }
                    EditorInfo ei = ime.getCurrentInputEditorInfo();
                    int act = ei == null ? EditorInfo.IME_ACTION_NONE : ei.imeOptions & EditorInfo.IME_MASK_ACTION;
                    if (ei != null && (ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
                            && act != EditorInfo.IME_ACTION_NONE && act != EditorInfo.IME_ACTION_UNSPECIFIED) {
                        ic.performEditorAction(act);
                    } else {
                        ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
                    }
                    break;
                }
                default:
                    if (k.code > 0 && ic != null) {
                        String s = k.label;
                        if ((shift || caps) && !syms) {
                            s = s.toUpperCase();
                        }
                        if (!Character.isLetter(s.charAt(0))) {
                            YfeeWords.learn(ime.wordBeforeCursor());
                        }
                        ic.commitText(s, 1);
                        if (shift && !caps) {
                            shift = false;
                            invalidate();
                        }
                    }
                    break;
            }
        }

        /** Автоматическая заглавная в начале предложения. */
        void autoShift() {
            if (!getBool("autocaps", true) || caps || syms) {
                return;
            }
            InputConnection ic = ime.getCurrentInputConnection();
            EditorInfo ei = ime.getCurrentInputEditorInfo();
            if (ic == null || ei == null || ei.inputType == InputType.TYPE_NULL) {
                return;
            }
            boolean want = ic.getCursorCapsMode(ei.inputType) != 0;
            if (want != shift) {
                shift = want;
                invalidate();
            }
        }
    }
}
