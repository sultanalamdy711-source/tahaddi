package com.tahaddi.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

/** أدوات مشتركة للألوان والخطوط وبناء العناصر. */
public final class UI {
    public static final int BG_TOP = 0xFF052E2B;
    public static final int BG_BOTTOM = 0xFF0F766E;
    public static final int GOLD = 0xFFE8C468;
    public static final int MINT = 0xFF34D399;
    public static final int MINT_DARK = 0xFF1E9E6F;
    public static final int CORAL = 0xFFFF6F61;
    public static final int CORAL_DARK = 0xFFD9483C;
    public static final int GLASS = 0x26FFFFFF;
    public static final int GLASS_STROKE = 0x66FFFFFF;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int DIM = 0xB3FFFFFF;
    public static final int DARK = 0xFF052E2B;

    private static Typeface regular, bold;

    private UI() {}

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static float dpf(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    /** يحمّل cairo أو tajawal من res/font إن وُجد، وإلا خط النظام. */
    public static Typeface font(Context c, boolean isBold) {
        if (regular == null) {
            Typeface base = null;
            String[] names = {"cairo", "tajawal"};
            for (String n : names) {
                int id = c.getResources().getIdentifier(n, "font", c.getPackageName());
                if (id != 0) {
                    try { base = ResourcesCompat.getFont(c, id); } catch (Exception ignored) { }
                    if (base != null) break;
                }
            }
            if (base == null) base = Typeface.DEFAULT;
            regular = base;
            bold = Typeface.create(base, Typeface.BOLD);
        }
        return isBold ? bold : regular;
    }

    public static final String[] AR_DIGITS = {"٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩"};

    /** أرقام عربية للعرض. */
    public static String num(long n) { return num(String.valueOf(n)); }

    public static String num(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') sb.append(AR_DIGITS[ch - '0']); else sb.append(ch);
        }
        return sb.toString();
    }

    public static TextView text(Context c, String s, float sp, int color, boolean isBold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(font(c, isBold));
        t.setIncludeFontPadding(false);
        t.setLineSpacing(0, 1.25f);
        return t;
    }

    public static GradientDrawable fill(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dpf(c, radiusDp));
        return g;
    }

    public static GradientDrawable glass(Context c, float radiusDp) {
        GradientDrawable g = fill(c, GLASS, radiusDp);
        g.setStroke(Math.max(1, dp(c, 1)), GLASS_STROKE);
        return g;
    }

    public static GradientDrawable stroked(Context c, int fillColor, int strokeColor, float radiusDp) {
        GradientDrawable g = fill(c, fillColor, radiusDp);
        g.setStroke(Math.max(1, dp(c, 1.5f)), strokeColor);
        return g;
    }

    /** زر: أساسي (ذهبي) أو زجاجي. */
    public static TextView button(Context c, String label, boolean primary) {
        TextView t = text(c, label, primary ? 18 : 15, primary ? DARK : WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        t.setBackground(primary ? fill(c, GOLD, 22) : glass(c, 22));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpWeight(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static LinearLayout.LayoutParams lpMargins(Context c, int w, int h,
                                                      int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return v;
    }

    public static GradientDrawable circle(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    /** مسار نجمة خماسية. */
    public static Path starPath(float cx, float cy, float outer) {
        Path p = new Path();
        float inner = outer * 0.5f;
        for (int i = 0; i < 10; i++) {
            double ang = Math.PI / 5 * i - Math.PI / 2;
            float r = (i % 2 == 0) ? outer : inner;
            float x = cx + (float) (Math.cos(ang) * r);
            float y = cy + (float) (Math.sin(ang) * r);
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    public static String mmss(long ms) {
        long s = (ms + 999) / 1000;
        return num(String.format(java.util.Locale.US, "%02d:%02d", s / 60, s % 60));
    }

    public static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }
}
