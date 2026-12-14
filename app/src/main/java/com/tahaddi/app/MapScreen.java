package com.tahaddi.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

class MapScreen extends Screen {
    private final World world;
    private ScrollView sv;
    private MapView map;

    MapScreen(MainActivity a, World world) { super(a); this.world = world; }

    @Override View build() {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(topBar(world.icon + "  " + world.name, () -> a.show(new HomeScreen(a))));

        int n = GameEngine.levelCount(world);
        int[] stars = new int[n];
        int total = 0;
        for (int i = 0; i < n; i++) { stars[i] = a.state.starsFor(world.id, i + 1); total += stars[i]; }
        android.widget.TextView sub = UI.text(a, "النجوم  " + UI.num(total) + " / " + UI.num(n * 3)
                + "   ·   " + UI.num(world.questions.size()) + " سؤالًا", 14, UI.DIM, false);
        sub.setPadding(dp(20), 0, dp(20), dp(6));
        col.addView(sub);

        sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        map = new MapView(a, n, stars, (level, unlocked) -> {
            if (!unlocked) {
                Toast.makeText(a, "أكمل المرحلة السابقة بنجمة واحدة على الأقل", Toast.LENGTH_SHORT).show();
                return;
            }
            a.sfx.tap();
            a.startLevel(world, level);
        });
        sv.addView(map, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sv, UI.lpWeight(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        return col;
    }

    @Override void onShow() {
        // نمرّر إلى المرحلة الحالية
        sv.post(() -> {
            int y = (int) (map.nodeY(map.currentLevel()) - sv.getHeight() / 2f);
            sv.scrollTo(0, Math.max(0, y));
        });
    }
}
