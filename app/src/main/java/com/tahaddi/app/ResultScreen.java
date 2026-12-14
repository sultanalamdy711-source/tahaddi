package com.tahaddi.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** نتيجة المرحلة: نجوم 1-3 ونقاط وأزرار. stars = -1 يعني بلا نجوم (ورد/مراجعة). */
class ResultScreen extends Screen {
    private final String title;
    private final int correct, total, stars, points;
    private final Runnable onNext, onRetry, onClose;
    private final StarView[] starViews = new StarView[3];

    ResultScreen(MainActivity a, String title, int correct, int total, int stars, int points,
                 Runnable onNext, Runnable onRetry, Runnable onClose) {
        super(a);
        this.title = title;
        this.correct = correct;
        this.total = total;
        this.stars = stars;
        this.points = points;
        this.onNext = onNext;
        this.onRetry = onRetry;
        this.onClose = onClose;
    }

    @Override View build() {
        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(24), dp(40), dp(24), dp(28));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        col.addView(UI.text(a, title, 18, UI.DIM, true));

        String head;
        if (stars < 0) head = "انتهت الجولة";
        else if (stars == 3) head = "ممتاز، أجبت عن الكل بصواب";
        else if (stars == 2) head = "أحسنت";
        else if (stars == 1) head = "نجحت في المرحلة";
        else head = "لم تحصل على نجمة هذه المرة";
        TextView h = UI.text(a, head, 26, UI.WHITE, true);
        h.setGravity(Gravity.CENTER);
        h.setPadding(0, dp(14), 0, dp(24));
        col.addView(h);

        if (stars >= 0) {
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            for (int i = 0; i < 3; i++) {
                starViews[i] = new StarView(a, i < stars);
                starViews[i].setScaleX(0f);
                starViews[i].setScaleY(0f);
                int size = dp(i == 1 ? 84 : 68);
                row.addView(starViews[i], UI.lpMargins(a, size, size, 6, i == 1 ? 0 : 14, 6, 0));
            }
            col.addView(row);
        }

        TextView score = UI.text(a, "أجبت صوابًا عن " + UI.num(correct) + " من " + UI.num(total), 18, UI.WHITE, false);
        score.setPadding(0, dp(26), 0, dp(10));
        col.addView(score);
        TextView pts = chip("+ " + UI.num(points) + " نقطة", UI.GOLD);
        col.addView(pts);

        View flex = new View(a);
        col.addView(flex, UI.lpWeight(0, 0, 1));

        if (onNext != null) {
            TextView n = UI.button(a, "المرحلة التالية", true);
            n.setOnClickListener(v -> { a.sfx.tap(); onNext.run(); });
            col.addView(n, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 24, 0, 0));
        }
        if (onRetry != null) {
            TextView r = UI.button(a, "إعادة", onNext == null);
            r.setOnClickListener(v -> { a.sfx.tap(); onRetry.run(); });
            col.addView(r, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));
        }
        TextView c = UI.button(a, stars < 0 ? "العودة" : "الخريطة", onNext == null && onRetry == null);
        c.setOnClickListener(v -> { a.sfx.tap(); onClose.run(); });
        col.addView(c, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));
        return sv;
    }

    @Override void onShow() {
        for (int i = 0; i < 3; i++) {
            final StarView sbv = starViews[i];
            if (sbv == null) continue;
            final boolean earned = i < stars;
            sbv.animate().scaleX(1f).scaleY(1f).setStartDelay(250L + i * 280L).setDuration(380)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f))
                    .withStartAction(() -> { if (earned) a.sfx.star(); })
                    .start();
        }
    }

    @Override boolean onBack() { onClose.run(); return true; }
}
