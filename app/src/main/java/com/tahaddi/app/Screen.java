package com.tahaddi.app;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** قاعدة الشاشات: كل شاشة تبني واجهتها برمجيًا. */
abstract class Screen {
    protected final MainActivity a;
    protected View root;

    Screen(MainActivity a) { this.a = a; }

    abstract View build();
    void onShow() { }
    void onHide() { }
    /** true إذا عالجت الشاشة زر الرجوع بنفسها. */
    boolean onBack() { return false; }

    protected Context ctx() { return a; }

    protected int dp(float v) { return UI.dp(a, v); }

    /** شريط علوي: سهم رجوع + عنوان. */
    protected View topBar(String title, final Runnable onBack) {
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(8), dp(16), dp(8));
        TextView back = UI.text(a, "→", 24, UI.WHITE, true);
        back.setPadding(dp(12), dp(6), dp(12), dp(6));
        back.setOnClickListener(v -> { a.sfx.tap(); onBack.run(); });
        bar.addView(back);
        TextView t = UI.text(a, title, 20, UI.WHITE, true);
        bar.addView(t, UI.lpWeight(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return bar;
    }

    protected LinearLayout glassCard(int padDp) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(UI.glass(a, 22));
        l.setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp));
        return l;
    }

    protected TextView chip(String s, int color) {
        TextView t = UI.text(a, s, 13, color, true);
        t.setPadding(dp(12), dp(6), dp(12), dp(6));
        t.setBackground(UI.glass(a, 14));
        return t;
    }
}
