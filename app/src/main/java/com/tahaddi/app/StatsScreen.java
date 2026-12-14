package com.tahaddi.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

class StatsScreen extends Screen {
    StatsScreen(MainActivity a) { super(a); }

    @Override View build() {
        GameState st = a.state;
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(topBar("الإحصائيات", () -> a.show(new HomeScreen(a))));

        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(6), dp(18), dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(sv, UI.lpWeight(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        int acc = st.answered == 0 ? 0 : Math.round(100f * st.correct / st.answered);
        col.addView(stat("نسبة الدقة", UI.num(acc) + "٪", "من كل إجاباتك"));
        col.addView(stat("عدد الأسئلة", UI.num(st.answered), "أُجيب عنها (" + UI.num(st.correct) + " صحيحة)"));
        col.addView(stat("الأيام المتتالية", UI.num(st.streak), "سلسلة أيام اللعب"));
        col.addView(stat("النجوم", UI.num(st.totalStars()), "إجمالي النجوم المكتسبة"));
        col.addView(stat("المستوى", UI.num(st.playerLevel()), UI.num(st.totalEarned) + " نقطة مكتسبة"));

        LinearLayout weak = glassCard(16);
        weak.addView(UI.text(a, "المواضيع التي تحتاج مراجعة", 17, UI.GOLD, true));
        List<Map.Entry<String, int[]>> list = new ArrayList<>();
        for (Map.Entry<String, int[]> e : st.topics.entrySet()) if (e.getValue()[0] >= 2) list.add(e);
        Collections.sort(list, new Comparator<Map.Entry<String, int[]>>() {
            @Override public int compare(Map.Entry<String, int[]> x, Map.Entry<String, int[]> y) {
                float ax = x.getValue()[1] / (float) x.getValue()[0];
                float ay = y.getValue()[1] / (float) y.getValue()[0];
                return Float.compare(ax, ay);
            }
        });
        if (list.isEmpty()) {
            TextView t = UI.text(a, "لا توجد بيانات كافية بعد. العب بعض المراحل أولًا.", 14, UI.DIM, false);
            t.setPadding(0, dp(10), 0, 0);
            weak.addView(t);
        } else {
            int shown = 0;
            for (Map.Entry<String, int[]> e : list) {
                if (shown++ >= 4) break;
                int[] v = e.getValue();
                int pct = Math.round(100f * v[1] / v[0]);
                World w = a.repo.world(e.getKey());
                String name = w != null ? w.name : e.getKey();
                LinearLayout line = new LinearLayout(a);
                line.setOrientation(LinearLayout.HORIZONTAL);
                line.setPadding(0, dp(12), 0, 0);
                TextView n = UI.text(a, name, 15, UI.WHITE, false);
                line.addView(n, UI.lpWeight(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                line.addView(UI.text(a, UI.num(pct) + "٪", 15, pct < 60 ? UI.CORAL : UI.MINT, true));
                weak.addView(line);
                ProgressBarView pb = new ProgressBarView(a);
                pb.setProgress(pct / 100f);
                pb.setBarColor(pct < 60 ? UI.CORAL : UI.MINT);
                weak.addView(pb, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT, dp(7), 0, 6, 0, 0));
            }
        }
        col.addView(weak, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));
        return page;
    }

    private View stat(String label, String value, String sub) {
        LinearLayout card = glassCard(16);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout txt = new LinearLayout(a);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(UI.text(a, label, 16, UI.WHITE, true));
        TextView s = UI.text(a, sub, 13, UI.DIM, false);
        s.setPadding(0, dp(4), 0, 0);
        txt.addView(s);
        row.addView(txt, UI.lpWeight(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UI.text(a, value, 26, UI.GOLD, true));
        card.addView(row);
        card.setLayoutParams(UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        return card;
    }
}
