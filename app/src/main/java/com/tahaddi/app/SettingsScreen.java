package com.tahaddi.app;

import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;

class SettingsScreen extends Screen {
    private EditText nameEt;

    SettingsScreen(MainActivity a) { super(a); }

    @Override View build() {
        final GameState st = a.state;
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(topBar("الإعدادات", () -> a.show(new HomeScreen(a))));

        ScrollView sv = new ScrollView(a);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(6), dp(18), dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(sv, UI.lpWeight(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout nameCard = glassCard(16);
        nameCard.addView(UI.text(a, "اسم اللاعب", 16, UI.WHITE, true));
        nameEt = new EditText(a);
        nameEt.setText(st.name);
        nameEt.setTextColor(UI.WHITE);
        nameEt.setTypeface(UI.font(a, false));
        nameEt.setTextSize(17);
        nameEt.setSingleLine(true);
        nameEt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
        nameEt.setBackground(UI.glass(a, 14));
        nameEt.setPadding(dp(14), dp(10), dp(14), dp(10));
        nameEt.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        nameCard.addView(nameEt, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));
        col.addView(nameCard);

        LinearLayout sw = glassCard(16);
        sw.addView(toggle("الأصوات", st.sound, on -> { st.sound = on; st.save(); }));
        sw.addView(toggle("مؤقت الأسئلة (٣٠ ثانية)", st.timer, on -> { st.timer = on; st.save(); }),
                UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
        col.addView(sw, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));

        LinearLayout info = glassCard(16);
        info.addView(UI.text(a, "الأسئلة المحمّلة", 16, UI.WHITE, true));
        TextView it = UI.text(a, UI.num(a.repo.totalQuestions()) + " سؤالًا في " + UI.num(a.repo.worlds.size())
                + " عوالم. لإضافة عالم جديد ضع ملف JSON في assets/questions وأضفه إلى worlds.json.", 14, UI.DIM, false);
        it.setPadding(0, dp(8), 0, 0);
        info.addView(it);
        col.addView(info, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));

        TextView reset = UI.button(a, "إعادة ضبط التقدم", false);
        reset.setTextColor(UI.CORAL);
        reset.setOnClickListener(v -> {
            AlertDialog.Builder b = new AlertDialog.Builder(a)
                    .setMessage("سيُحذف كل تقدمك ونقاطك وإحصائياتك. هل أنت متأكد؟")
                    .setPositiveButton("حذف", (d, w) -> {
                        st.reset();
                        Toast.makeText(a, "تمت إعادة الضبط", Toast.LENGTH_SHORT).show();
                        a.show(new HomeScreen(a));
                    })
                    .setNegativeButton("إلغاء", null);
            a.showAlert(b);
        });
        col.addView(reset, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 20, 0, 0));
        return page;
    }

    private interface OnToggle { void on(boolean checked); }

    private View toggle(String label, boolean checked, final OnToggle cb) {
        SwitchCompat s = new SwitchCompat(a);
        s.setText(label);
        s.setTextColor(UI.WHITE);
        s.setTextSize(16);
        s.setTypeface(UI.font(a, true));
        s.setChecked(checked);
        s.setOnCheckedChangeListener((b, isOn) -> cb.on(isOn));
        s.setPadding(0, dp(6), 0, dp(6));
        return s;
    }

    @Override void onHide() {
        if (nameEt != null) {
            String n = nameEt.getText().toString().trim();
            a.state.name = n.isEmpty() ? "لاعب" : n;
            a.state.save();
        }
    }
}
