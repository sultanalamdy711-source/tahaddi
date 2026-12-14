package com.tahaddi.app;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** جلسة أسئلة: مرحلة، ورد يومي، أو مراجعة. */
class QuestionScreen extends Screen {

    static class Result {
        int correct, total, points;
        boolean outOfLives;
    }

    interface Listener {
        void onFinished(Result r);
        void onExit();
    }

    private static final long TIME_PER_Q = 30000L;
    private static final long EXTRA_TIME = 15000L;

    private final String title;
    private final List<Question> qs;
    private final Listener listener;
    private final boolean timerOn;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();

    private int idx = 0, correct = 0, pts = 0;
    private boolean answered, retryUsed, outOfLives, removeTwoUsed;
    private int hintCount;
    private Question q;
    private List<String> opts;
    private int correctIdx;
    private List<String> orderItems;

    private FrameLayout rootFrame;
    private ProgressBarView bar;
    private TextView livesTv, counterTv, topicTv, qText, hintTv, msgTv;
    private CircleTimerView timerView;
    private LinearLayout area, helps, orderBox, sheet;
    private TextView sheetTitle, sheetBody, sheetNext, checkBtn;
    private EditText input;
    private TextView[] choiceBtns;

    private long timeLeft, timeTotal;
    private Runnable tick;

    QuestionScreen(MainActivity a, String title, List<Question> qs, Listener l) {
        super(a);
        this.title = title;
        this.qs = qs;
        this.listener = l;
        this.timerOn = a.state.timer;
    }

    // ================= البناء =================
    @Override View build() {
        Context c = a;
        rootFrame = new FrameLayout(c);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(12), dp(16), dp(12));

        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView close = UI.text(c, "✕", 22, UI.WHITE, true);
        close.setPadding(dp(8), dp(6), dp(12), dp(6));
        close.setOnClickListener(v -> confirmExit());
        top.addView(close);
        bar = new ProgressBarView(c);
        top.addView(bar, UI.lpMargins(c, 0, dp(10), 4, 0, 12, 0));
        ((LinearLayout.LayoutParams) bar.getLayoutParams()).weight = 1;
        livesTv = UI.text(c, "", 16, UI.CORAL, true);
        top.addView(livesTv);
        timerView = new CircleTimerView(c);
        top.addView(timerView, UI.lpMargins(c, dp(44), dp(44), 10, 0, 0, 0));
        timerView.setVisibility(timerOn ? View.VISIBLE : View.GONE);
        col.addView(top);

        counterTv = UI.text(c, "", 13, UI.DIM, false);
        counterTv.setPadding(dp(4), dp(10), dp(4), dp(4));
        col.addView(counterTv);

        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout inner = new LinearLayout(c);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(0, dp(6), 0, dp(24));
        sv.addView(inner, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout card = glassCard(20);
        topicTv = UI.text(c, "", 13, UI.GOLD, true);
        card.addView(topicTv);
        qText = UI.text(c, "", 20, UI.WHITE, true);
        qText.setPadding(0, dp(8), 0, 0);
        card.addView(qText);
        inner.addView(card);

        area = new LinearLayout(c);
        area.setOrientation(LinearLayout.VERTICAL);
        area.setPadding(0, dp(18), 0, 0);
        inner.addView(area);
        col.addView(sv, UI.lpWeight(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        helps = new LinearLayout(c);
        helps.setOrientation(LinearLayout.HORIZONTAL);
        helps.setPadding(0, dp(8), 0, dp(4));
        col.addView(helps);

        rootFrame.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        buildSheet();
        return rootFrame;
    }

    private void buildSheet() {
        Context c = a;
        sheet = new LinearLayout(c);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(22), dp(20), dp(22), dp(24));
        sheetTitle = UI.text(c, "", 21, UI.WHITE, true);
        sheet.addView(sheetTitle);
        sheetBody = UI.text(c, "", 15, UI.WHITE, false);
        sheetBody.setPadding(0, dp(8), 0, dp(14));
        sheet.addView(sheetBody);
        sheetNext = UI.text(c, "التالي", 18, UI.DARK, true);
        sheetNext.setGravity(Gravity.CENTER);
        sheetNext.setPadding(dp(16), dp(14), dp(16), dp(14));
        sheetNext.setBackground(UI.fill(c, UI.WHITE, 22));
        sheetNext.setOnClickListener(v -> { a.sfx.tap(); nextQuestion(); });
        sheet.addView(sheetNext);
        sheet.setClickable(true); // يمنع النقر على ما تحته
        sheet.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        rootFrame.addView(sheet, lp);
    }

    @Override void onShow() { showQuestion(); }

    @Override void onHide() { stopTimer(); hideKeyboard(); }

    @Override boolean onBack() { confirmExit(); return true; }

    private void confirmExit() {
        AlertDialog.Builder b = new AlertDialog.Builder(a)
                .setMessage("إنهاء هذه الجولة؟ ما أجبت عنه محفوظ، لكن المرحلة لن تُحتسب.")
                .setPositiveButton("إنهاء", (d, w) -> { stopTimer(); listener.onExit(); })
                .setNegativeButton("متابعة", null);
        a.showAlert(b);
    }

    // ================= عرض السؤال =================
    private void showQuestion() {
        q = qs.get(idx);
        answered = false;
        retryUsed = false;
        removeTwoUsed = false;
        hintCount = 0;
        hideSheet();
        bar.setProgress(idx / (float) qs.size());
        counterTv.setText(title + "   ·   السؤال " + UI.num(idx + 1) + " من " + UI.num(qs.size()));
        topicTv.setText(q.topic);
        topicTv.setVisibility(q.topic.isEmpty() ? View.GONE : View.VISIBLE);
        qText.setText(q.question);
        area.removeAllViews();
        input = null; hintTv = null; msgTv = null; checkBtn = null; orderBox = null; choiceBtns = null;
        switch (q.type) {
            case Question.CHOICE: buildChoice(); break;
            case Question.TRUEFALSE: buildTrueFalse(); break;
            case Question.FILL:
            case Question.TEXT: buildInput(); break;
            default: buildOrder(); break;
        }
        buildHelps();
        updateLives();
        if (timerOn) startTimer(TIME_PER_Q);
    }

    private void updateLives() {
        livesTv.setText("♥ " + UI.num(a.state.lives));
    }

    // ---- اختيار من متعدد ----
    private void buildChoice() {
        String correctText = q.options.get(q.answerIndex);
        opts = new ArrayList<>(q.options);
        Collections.shuffle(opts, rnd);
        correctIdx = opts.indexOf(correctText);
        choiceBtns = new TextView[opts.size()];
        for (int i = 0; i < opts.size(); i++) {
            final int pos = i;
            TextView b = UI.button(a, opts.get(i), false);
            b.setTextSize(16);
            b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            b.setPadding(dp(18), dp(16), dp(18), dp(16));
            b.setOnClickListener(v -> submitChoice(pos));
            choiceBtns[i] = b;
            area.addView(b, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        }
    }

    private void submitChoice(int pos) {
        if (answered) return;
        boolean ok = pos == correctIdx;
        paintChoices(pos, ok);
        resolve(ok, false);
    }

    private void paintChoices(int picked, boolean ok) {
        if (choiceBtns == null) return;
        for (int j = 0; j < choiceBtns.length; j++) {
            choiceBtns[j].setEnabled(false);
            if (j == correctIdx) choiceBtns[j].setBackground(UI.fill(a, UI.MINT_DARK, 22));
            else if (j == picked && !ok) choiceBtns[j].setBackground(UI.fill(a, UI.CORAL_DARK, 22));
        }
    }

    // ---- صح / خطأ ----
    private void buildTrueFalse() {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final TextView yes = UI.button(a, "✓  صح", false);
        final TextView no = UI.button(a, "✗  خطأ", false);
        yes.setTextSize(20); no.setTextSize(20);
        yes.setPadding(dp(10), dp(26), dp(10), dp(26));
        no.setPadding(dp(10), dp(26), dp(10), dp(26));
        yes.setOnClickListener(v -> submitTF(true, yes, no));
        no.setOnClickListener(v -> submitTF(false, yes, no));
        row.addView(yes, UI.lpMargins(a, 0, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0));
        row.addView(no, UI.lpMargins(a, 0, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        ((LinearLayout.LayoutParams) yes.getLayoutParams()).weight = 1;
        ((LinearLayout.LayoutParams) no.getLayoutParams()).weight = 1;
        area.addView(row);
    }

    private void submitTF(boolean value, TextView yes, TextView no) {
        if (answered) return;
        boolean ok = value == q.answerBool;
        yes.setEnabled(false); no.setEnabled(false);
        TextView correctBtn = q.answerBool ? yes : no;
        TextView pickedBtn = value ? yes : no;
        correctBtn.setBackground(UI.fill(a, UI.MINT_DARK, 22));
        if (!ok) pickedBtn.setBackground(UI.fill(a, UI.CORAL_DARK, 22));
        resolve(ok, false);
    }

    // ---- كتابة (fill / text) ----
    private void buildInput() {
        hintTv = UI.text(a, "", 16, UI.GOLD, true);
        hintTv.setVisibility(View.GONE);
        hintTv.setPadding(dp(4), 0, dp(4), dp(10));
        area.addView(hintTv);

        input = new EditText(a);
        input.setTextColor(UI.WHITE);
        input.setHintTextColor(UI.DIM);
        input.setHint("اكتب إجابتك هنا");
        input.setTypeface(UI.font(a, false));
        input.setTextSize(18);
        input.setBackground(UI.glass(a, 18));
        input.setPadding(dp(16), dp(14), dp(16), dp(14));
        input.setSingleLine(true);
        input.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setOnEditorActionListener((v, actionId, ev) -> { submitText(); return true; });
        area.addView(input, UI.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        msgTv = UI.text(a, "", 14, UI.GOLD, true);
        msgTv.setPadding(dp(4), dp(10), dp(4), 0);
        msgTv.setVisibility(View.GONE);
        area.addView(msgTv);

        checkBtn = UI.button(a, "تحقق", true);
        checkBtn.setOnClickListener(v -> submitText());
        area.addView(checkBtn, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));
    }

    private void submitText() {
        if (answered || input == null) return;
        String s = input.getText().toString();
        if (s.trim().isEmpty()) {
            Toast.makeText(a, "اكتب إجابتك أولًا", Toast.LENGTH_SHORT).show();
            return;
        }
        Normalizer.Result r = Normalizer.check(s, q.accepted);
        if (r == Normalizer.Result.CORRECT) {
            input.setEnabled(false);
            resolve(true, false);
        } else if (r == Normalizer.Result.CLOSE && !retryUsed) {
            retryUsed = true;
            msgTv.setText("قريب جدًا، راجع الإملاء — لك محاولة ثانية دون خصم");
            msgTv.setVisibility(View.VISIBLE);
        } else {
            input.setEnabled(false);
            resolve(false, false);
        }
    }

    // ---- ترتيب ----
    private void buildOrder() {
        orderItems = new ArrayList<>(q.items);
        for (int t = 0; t < 12 && orderItems.equals(q.items); t++) Collections.shuffle(orderItems, rnd);
        orderBox = new LinearLayout(a);
        orderBox.setOrientation(LinearLayout.VERTICAL);
        area.addView(orderBox);
        renderOrder();
        checkBtn = UI.button(a, "تحقق", true);
        checkBtn.setOnClickListener(v -> submitOrder());
        area.addView(checkBtn, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
    }

    private void renderOrder() {
        orderBox.removeAllViews();
        for (int i = 0; i < orderItems.size(); i++) {
            final int pos = i;
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(UI.glass(a, 18));
            row.setPadding(dp(14), dp(8), dp(8), dp(8));
            TextView n = UI.text(a, UI.num(i + 1), 15, UI.GOLD, true);
            n.setPadding(0, 0, dp(12), 0);
            row.addView(n);
            TextView t = UI.text(a, orderItems.get(i), 17, UI.WHITE, true);
            row.addView(t, UI.lpWeight(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView up = arrow("▲", pos > 0);
            TextView down = arrow("▼", pos < orderItems.size() - 1);
            up.setOnClickListener(v -> moveItem(pos, pos - 1));
            down.setOnClickListener(v -> moveItem(pos, pos + 1));
            row.addView(up);
            row.addView(down);
            orderBox.addView(row, UI.lpMargins(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        }
    }

    private TextView arrow(String s, boolean enabled) {
        TextView t = UI.text(a, s, 18, enabled ? UI.WHITE : 0x33FFFFFF, true);
        t.setPadding(dp(14), dp(10), dp(14), dp(10));
        t.setEnabled(enabled);
        return t;
    }

    private void moveItem(int from, int to) {
        if (answered || to < 0 || to >= orderItems.size()) return;
        Collections.swap(orderItems, from, to);
        a.sfx.tap();
        renderOrder();
    }

    private void submitOrder() {
        if (answered) return;
        boolean ok = orderItems.equals(q.items);
        checkBtn.setEnabled(false);
        resolve(ok, false);
    }

    // ================= المساعدات =================
    private void buildHelps() {
        helps.removeAllViews();
        if (q.type == Question.CHOICE) addHelp("حذف خيارين", GameEngine.COST_REMOVE_TWO, this::helpRemoveTwo);
        if (q.type == Question.FILL || q.type == Question.TEXT) addHelp("كشف حرف", GameEngine.COST_HINT, this::helpHint);
        addHelp("تخطي", GameEngine.COST_SKIP, this::helpSkip);
        if (timerOn) addHelp("وقت إضافي", GameEngine.COST_TIME, this::helpTime);
    }

    private void addHelp(String label, int cost, final Runnable action) {
        TextView b = UI.text(a, label + " · " + UI.num(cost), 12, UI.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(6), dp(10), dp(6), dp(10));
        b.setBackground(UI.glass(a, 16));
        b.setOnClickListener(v -> { if (!answered) action.run(); });
        LinearLayout.LayoutParams lp = UI.lpMargins(a, 0, ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0, 3, 0);
        lp.weight = 1;
        helps.addView(b, lp);
    }

    private boolean pay(int cost) {
        if (!a.state.spend(cost)) {
            Toast.makeText(a, "النقاط لا تكفي", Toast.LENGTH_SHORT).show();
            return false;
        }
        a.state.save();
        return true;
    }

    private void helpRemoveTwo() {
        if (removeTwoUsed || choiceBtns == null) return;
        if (!pay(GameEngine.COST_REMOVE_TWO)) return;
        removeTwoUsed = true;
        List<Integer> wrong = new ArrayList<>();
        for (int i = 0; i < choiceBtns.length; i++) if (i != correctIdx) wrong.add(i);
        Collections.shuffle(wrong, rnd);
        for (int k = 0; k < 2 && k < wrong.size() - 1; k++) {
            TextView b = choiceBtns[wrong.get(k)];
            b.setAlpha(0.25f);
            b.setEnabled(false);
        }
    }

    private void helpHint() {
        if (hintTv == null) return;
        String ans = Normalizer.stripMarks(q.accepted.get(0));
        int letters = 0;
        for (int i = 0; i < ans.length(); i++) if (ans.charAt(i) != ' ') letters++;
        if (hintCount >= letters - 1) {
            Toast.makeText(a, "لا مزيد من الحروف للكشف", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!pay(GameEngine.COST_HINT)) return;
        hintCount++;
        StringBuilder sb = new StringBuilder("تلميح:  ");
        int shown = 0;
        for (int i = 0; i < ans.length(); i++) {
            char ch = ans.charAt(i);
            if (ch == ' ') { sb.append("   "); continue; }
            if (shown < hintCount) { sb.append(ch); shown++; } else sb.append('_');
            sb.append(' ');
        }
        hintTv.setText(sb.toString());
        hintTv.setVisibility(View.VISIBLE);
    }

    private void helpSkip() {
        if (!pay(GameEngine.COST_SKIP)) return;
        answered = true;
        stopTimer();
        hideKeyboard();
        nextQuestion();
    }

    private void helpTime() {
        if (!timerOn || tick == null) return;
        if (!pay(GameEngine.COST_TIME)) return;
        timeLeft += EXTRA_TIME;
        timeTotal = Math.max(timeTotal, timeLeft);
        timerView.set(timeLeft, timeTotal);
    }

    // ================= المؤقت =================
    private void startTimer(long ms) {
        stopTimer();
        timeTotal = ms;
        timeLeft = ms;
        timerView.set(timeLeft, timeTotal);
        tick = new Runnable() {
            @Override public void run() {
                timeLeft -= 100;
                timerView.set(timeLeft, timeTotal);
                if (timeLeft <= 0) {
                    tick = null;
                    if (!answered) {
                        paintChoices(-1, false);
                        resolve(false, true);
                    }
                } else {
                    handler.postDelayed(this, 100);
                }
            }
        };
        handler.postDelayed(tick, 100);
    }

    private void stopTimer() {
        if (tick != null) handler.removeCallbacks(tick);
        tick = null;
    }

    // ================= النتيجة =================
    private String correctText() {
        switch (q.type) {
            case Question.CHOICE: return q.options.get(q.answerIndex);
            case Question.TRUEFALSE: return q.answerBool ? "صح" : "خطأ";
            case Question.ORDER: return join(q.items, "  ←  ");
            default: return q.accepted.get(0);
        }
    }

    private static String join(List<String> l, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) { if (i > 0) sb.append(sep); sb.append(l.get(i)); }
        return sb.toString();
    }

    private void resolve(boolean ok, boolean timeout) {
        answered = true;
        stopTimer();
        hideKeyboard();
        int gain = 0;
        if (ok) {
            correct++;
            gain = GameEngine.pointsFor(q);
            a.state.addPoints(gain);
            pts += gain;
            a.sfx.correct();
        } else {
            a.state.loseLife();
            a.sfx.wrong();
            if (a.state.lives <= 0) outOfLives = true;
        }
        a.state.recordAnswer(q, ok);
        a.state.save();
        updateLives();
        showSheet(ok, timeout, gain);
    }

    private void showSheet(boolean ok, boolean timeout, int gain) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(ok ? UI.MINT_DARK : UI.CORAL_DARK);
        float r = UI.dpf(a, 28);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(g);
        sheetTitle.setText(ok ? "إجابة صحيحة  +" + UI.num(gain) + " نقطة"
                : (timeout ? "انتهى الوقت" : "إجابة خاطئة"));
        StringBuilder body = new StringBuilder();
        if (!ok) body.append("الإجابة الصحيحة: ").append(correctText());
        if (!q.explanation.isEmpty()) {
            if (body.length() > 0) body.append("\n\n");
            body.append(q.explanation);
        }
        if (!q.reference.isEmpty()) {
            if (body.length() > 0) body.append("\n");
            body.append("المرجع: ").append(q.reference);
        }
        sheetBody.setText(body.toString());
        sheetBody.setVisibility(body.length() == 0 ? View.GONE : View.VISIBLE);
        sheetNext.setTextColor(ok ? UI.MINT_DARK : UI.CORAL_DARK);
        boolean last = idx >= qs.size() - 1 || outOfLives;
        sheetNext.setText(last ? "متابعة" : "التالي");
        sheet.setVisibility(View.VISIBLE);
        sheet.setTranslationY(dp(320));
        sheet.animate().translationY(0).setDuration(220).start();
    }

    private void hideSheet() {
        if (sheet != null) { sheet.animate().cancel(); sheet.setVisibility(View.GONE); }
    }

    private void nextQuestion() {
        hideSheet();
        if (outOfLives) { finish(); return; }
        idx++;
        if (idx >= qs.size()) { finish(); return; }
        showQuestion();
    }

    private void finish() {
        stopTimer();
        Result r = new Result();
        r.correct = correct;
        r.total = qs.size();
        r.points = pts;
        r.outOfLives = outOfLives;
        listener.onFinished(r);
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && rootFrame != null) imm.hideSoftInputFromWindow(rootFrame.getWindowToken(), 0);
        } catch (Exception ignored) { }
    }
}
