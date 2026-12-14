package com.tahaddi.app;

import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** انتهاء الأرواح: عدّاد 30 دقيقة للحياة الواحدة أو الانتظار. */
class LivesScreen extends Screen {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView timeTv, msgTv, heart, action;
    private Runnable tick;

    LivesScreen(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(dp(28), dp(28), dp(28), dp(28));

        heart = UI.text(a, "♥", 84, UI.CORAL, true);
        col.addView(heart);
        TextView t = UI.text(a, "انتهت فرصك", 26, UI.WHITE, true);
        t.setPadding(0, dp(12), 0, dp(8));
        col.addView(t);
        msgTv = UI.text(a, "تتجدد فرصة واحدة كل ٣٠ دقيقة. خذ استراحة، أو راجع ما تعلمته ثم عُد.", 15, UI.DIM, false);
        msgTv.setGravity(Gravity.CENTER);
        col.addView(msgTv);
        timeTv = UI.text(a, "", 44, UI.GOLD, true);
        timeTv.setPadding(0, dp(26), 0, dp(6));
        col.addView(timeTv);
        TextView sub = UI.text(a, "حتى الفرصة التالية", 14, UI.DIM, false);
        col.addView(sub);

        action = UI.button(a, "الرئيسية", false);
        action.setOnClickListener(v -> { a.sfx.tap(); a.show(new HomeScreen(a)); });
        col.addView(action, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 40, 0, 0));
        return col;
    }

    @Override void onShow() {
        tick = new Runnable() {
            @Override public void run() {
                a.state.refreshLives();
                if (a.state.lives > 0) {
                    heart.setTextColor(UI.MINT);
                    timeTv.setText("♥ " + UI.num(a.state.lives));
                    msgTv.setText("عادت إليك فرصة. يمكنك المتابعة.");
                    action.setText("العب");
                    action.setBackground(UI.fill(a, UI.GOLD, 22));
                    action.setTextColor(UI.DARK);
                    action.setOnClickListener(v -> { a.sfx.tap(); a.playCurrent(); });
                    return;
                }
                timeTv.setText(UI.mmss(a.state.millisToNextLife()));
                handler.postDelayed(this, 1000);
            }
        };
        tick.run();
    }

    @Override void onHide() { if (tick != null) handler.removeCallbacks(tick); }

    @Override boolean onBack() { a.show(new HomeScreen(a)); return true; }
}
