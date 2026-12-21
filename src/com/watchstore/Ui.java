package com.watchstore;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** 统一的小屏视觉：深色玻璃卡片 + 紫青渐变强调色。 */
public final class Ui {

    public static final int BG = 0xFF070910;
    public static final int BG_SOFT = 0xFF0C0F17;
    public static final int CARD = 0xF2141924;
    public static final int CARD2 = 0xF21C2231;
    public static final int LINE = 0x24FFFFFF;
    public static final int TEXT = 0xFFF3F6FB;
    public static final int DIM = 0xFF9AA5B6;
    public static final int FAINT = 0xFF66707F;
    /** 强调色：跟随设置里的主题，运行时可变。 */
    public static int ACCENT = 0xFF7C6BFF;
    public static int ACCENT2 = 0xFF37D6FF;

    /** 主题名与配色（下标即设置里的主题序号）。 */
    public static final String[] THEME_NAMES = {"紫青", "海蓝", "薄荷", "日落", "玫瑰"};
    public static final int[] THEME_ACCENT = {0xFF7C6BFF, 0xFF3B82F6, 0xFF10B981, 0xFFF97316, 0xFFEC4899};
    public static final int[] THEME_ACCENT2 = {0xFF37D6FF, 0xFF38BDF8, 0xFF34D399, 0xFFFBBF24, 0xFFF472B6};

    /** 界面缩放：手表屏普遍只有 240×320，默认就放大一档，设置里可再调。 */
    public static float SCALE = 1f;
    public static final String[] SCALE_NAMES = {"紧凑", "标准", "大", "特大"};
    public static final float[] SCALE_VALUES = {0.9f, 1f, 1.18f, 1.36f};

    /** 建界面之前调用：主题色 + 缩放一起生效。 */
    public static void applyUi(Context c) {
        applyTheme(c);
        int pref = Prefs.scale(c);
        int idx = pref;
        if (idx < 0) {
            // 自动：小屏手表默认「大」，手机/平板用标准
            boolean small = c.getResources().getConfiguration().smallestScreenWidthDp <= 240;
            idx = small ? 2 : 1;
        }
        if (idx < 0 || idx >= SCALE_VALUES.length) idx = 1;
        SCALE = SCALE_VALUES[idx];
    }

    /** 当前实际生效的缩放档位（0..3），供设置页高亮。 */
    public static int scaleIndex(Context c) {
        int pref = Prefs.scale(c);
        if (pref >= 0 && pref < SCALE_VALUES.length) return pref;
        return c.getResources().getConfiguration().smallestScreenWidthDp <= 240 ? 2 : 1;
    }

    /** 按设置应用主题色，Activity 建界面之前调用。 */
    public static void applyTheme(Context c) {
        int t = Prefs.theme(c);
        if (t < 0 || t >= THEME_ACCENT.length) t = 0;
        ACCENT = THEME_ACCENT[t];
        ACCENT2 = THEME_ACCENT2[t];
    }
    public static final int OK = 0xFF3FD69B;
    public static final int WARN = 0xFFFFB454;
    public static final int DANGER = 0xFFFF6B6B;

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density * SCALE + 0.5f);
    }

    public static GradientDrawable round(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable round(Context c, int color, float radiusDp, int stroke, float strokeDp) {
        GradientDrawable d = round(c, color, radiusDp);
        d.setStroke(Math.max(1, dp(c, strokeDp)), stroke);
        return d;
    }

    public static GradientDrawable gradient(Context c, float radiusDp, int c1, int c2) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{c1, c2});
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static TextView text(Context c, CharSequence s, float sizeSp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp * SCALE);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    public static TextView pill(Context c, String s, int color) {
        TextView t = text(c, s, 9f, color, true);
        t.setPadding(dp(c, 6), dp(c, 2), dp(c, 6), dp(c, 2));
        t.setGravity(Gravity.CENTER);
        GradientDrawable bg = round(c, withAlpha(color, 0.16f), 20f, withAlpha(color, 0.35f), 0.6f);
        t.setBackground(bg);
        return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static View hSpacer(Context c, float dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, dp), 1));
        return v;
    }

    public static View vSpacer(Context c, float dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, dp)));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.6f)));
        v.setLayoutParams(lp);
        return v;
    }

    public static int withAlpha(int color, float alpha) {
        int a = Math.round(255 * Math.max(0f, Math.min(1f, alpha)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int mix(int c1, int c2, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int r = (int) (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * k);
        int g = (int) (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * k);
        int b = (int) (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static String sizeText(long bytes) {
        if (bytes <= 0) return "未知大小";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    public static String shortDate(String iso) {
        if (iso == null) return "";
        String s = iso.trim();
        if (s.length() >= 10) return s.substring(5, 10);
        return s;
    }
}
