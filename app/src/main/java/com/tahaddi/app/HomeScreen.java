package com.tahaddi.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

class HomeScreen extends Screen {
    HomeScreen(MainActivity a) { super(a); }

    @Override View build() {
        final GameState st = a.state;
        st.refreshLives();
        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(18), dp(18), dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- الرأس ----
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        String initial = st.name.isEmpty() ? "؟" : st.name.substring(0, st.name.offsetByCodePoints(0, 1));
        TextView avatar = UI.text(a, initial, 24, UI.DARK, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(UI.circle(UI.GOLD));
        head.addView(avatar, UI.lp(dp(56), dp(56)));

        LinearLayout info = new LinearLayout(a);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), 0, dp(12), 0);
        info.addView(UI.text(a, st.name, 18, UI.WHITE, true));
        TextView lvl = UI.text(a, "المستوى " + UI.num(st.playerLevel()), 14, UI.DIM, false);
        lvl.setPadding(0, dp(4), 0, 0);
        info.addView(lvl);
        head.addView(info, UI.lpWeight(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.VERTICAL);
        chips.addView(chip("النقاط  " + UI.num(st.points), UI.GOLD));
        TextView lives = chip("الفرص  " + UI.num(st.lives) + "/" + UI.num(GameState.MAX_LIVES), UI.WHITE);
        chips.addView(lives, UI.lpMargins(a, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 0));
        head.addView(chips);
        col.addView(head);

        // ---- زر العب ----
        TextView play = UI.button(a, "العب", true);
        play.setTextSize(28);
        play.setPadding(dp(16), dp(22), dp(16), dp(22));
        play.setOnClickListener(v -> { a.sfx.tap(); a.playCurrent(); });
        col.addView(play, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 22, 0, 0));

        // ---- شريط العوالم ----
        TextView wt = UI.text(a, "العوالم", 18, UI.WHITE, true);
        col.addView(wt, UI.lpMargins(a, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 24, 0, 10));
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(row);
        if (a.repo.worlds.isEmpty()) {
            row.addView(UI.text(a, "لا توجد عوالم محمّلة. أضف ملفات الأسئلة إلى assets/questions", 14, UI.DIM, false));
        }
        for (final World w : a.repo.worlds) {
            int levels = GameEngine.levelCount(w);
            int done = st.levelsCompleted(w.id, levels);
            LinearLayout card = glassCard(14);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.addView(UI.text(a, w.icon, 30, UI.WHITE, false));
            TextView nm = UI.text(a, w.name, 17, UI.WHITE, true);
            nm.setPadding(0, dp(8), 0, dp(8));
            card.addView(nm);
            ProgressBarView pb = new ProgressBarView(a);
            pb.setProgress(levels == 0 ? 0 : done / (float) levels);
            card.addView(pb, UI.lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)));
            int pct = levels == 0 ? 0 : Math.round(100f * done / levels);
            TextView pt = UI.text(a, UI.num(pct) + "٪", 13, UI.DIM, false);
            pt.setPadding(0, dp(6), 0, 0);
            card.addView(pt);
            card.setOnClickListener(v -> { a.sfx.tap(); a.openMap(w); });
            row.addView(card, UI.lpMargins(a, dp(140), ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        }
        col.addView(hs);

        // ---- ورد اليوم ----
        LinearLayout daily = glassCard(16);
        TextView dt = UI.text(a, "ورد اليوم", 18, UI.GOLD, true);
        daily.addView(dt);
        boolean done = st.dailyDoneDay == GameState.today();
        TextView ds = UI.text(a, done ? "أنجزت ورد اليوم، عُد غدًا بإذن الله." : "سؤال واحد كل يوم يثبّت ما تعلمته.",
                14, UI.DIM, false);
        ds.setPadding(0, dp(6), 0, dp(12));
        daily.addView(ds);
        TextView db = UI.button(a, done ? "تم ✓" : "ابدأ", !done);
        db.setEnabled(!done);
        db.setOnClickListener(v -> { a.sfx.tap(); a.startDaily(); });
        daily.addView(db);
        col.addView(daily, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 20, 0, 0));

        // ---- أزرار سفلية ----
        LinearLayout actions = new LinearLayout(a);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView b1 = UI.button(a, "الإحصائيات", false);
        TextView b2 = UI.button(a, "مراجعة (" + UI.num(st.wrong.size()) + ")", false);
        TextView b3 = UI.button(a, "الإعدادات", false);
        b1.setTextSize(14); b2.setTextSize(14); b3.setTextSize(14);
        b1.setOnClickListener(v -> { a.sfx.tap(); a.show(new StatsScreen(a)); });
        b2.setOnClickListener(v -> { a.sfx.tap(); a.startReview(); });
        b3.setOnClickListener(v -> { a.sfx.tap(); a.show(new SettingsScreen(a)); });
        actions.addView(b1, UI.lpMargins(a, 0, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0));
        actions.addView(b2, UI.lpMargins(a, 0, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0));
        actions.addView(b3, UI.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT));
        ((LinearLayout.LayoutParams) b1.getLayoutParams()).weight = 1;
        ((LinearLayout.LayoutParams) b2.getLayoutParams()).weight = 1;
        ((LinearLayout.LayoutParams) b3.getLayoutParams()).weight = 1;
        col.addView(actions, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 20, 0, 0));
        return sv;
    }

    @Override boolean onBack() { return false; }
}
