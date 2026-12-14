package com.tahaddi.app;

import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    public GameState state;
    public QuestionRepository repo;
    public Sfx sfx;

    private FrameLayout host;
    private Screen current;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        state = new GameState(this);
        repo = QuestionRepository.load(this);
        sfx = new Sfx(state);

        FrameLayout rootView = new FrameLayout(this);
        rootView.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        rootView.addView(new BgView(this), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        host = new FrameLayout(this);
        rootView.addView(host, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(rootView);
        show(new HomeScreen(this));
    }

    // ---------------- التنقل ----------------
    public void show(Screen s) {
        if (current != null) current.onHide();
        current = s;
        View v = s.build();
        s.root = v;
        host.removeAllViews();
        host.addView(v, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(180).start();
        s.onShow();
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (current != null && current.onBack()) return;
        if (!(current instanceof HomeScreen)) { show(new HomeScreen(this)); return; }
        super.onBackPressed();
    }

    @Override protected void onPause() {
        super.onPause();
        if (state != null) state.save();
    }

    @Override protected void onDestroy() {
        if (sfx != null) sfx.release();
        super.onDestroy();
    }

    public void showAlert(AlertDialog.Builder b) {
        AlertDialog d = b.create();
        d.show();
        if (d.getWindow() != null)
            d.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    // ---------------- مسارات اللعب ----------------
    public void openMap(World w) {
        state.currentWorld = w.id;
        state.save();
        show(new MapScreen(this, w));
    }

    /** زر "العب": يفتح خريطة آخر عالم لُعب فيه أو أول عالم. */
    public void playCurrent() {
        if (repo.worlds.isEmpty()) { toast("لا توجد أسئلة محمّلة"); return; }
        World w = repo.world(state.currentWorld);
        if (w == null) w = repo.worlds.get(0);
        openMap(w);
    }

    public void startLevel(final World w, final int level) {
        state.refreshLives();
        if (state.lives <= 0) { show(new LivesScreen(this)); return; }
        List<Question> qs = GameEngine.buildLevel(w, level, new Random());
        if (qs.isEmpty()) { toast("لا توجد أسئلة في هذا العالم"); return; }
        state.currentWorld = w.id;
        state.save();
        String title = w.name + " · المرحلة " + UI.num(level);
        show(new QuestionScreen(this, title, qs, new QuestionScreen.Listener() {
            @Override public void onFinished(QuestionScreen.Result r) { finishLevel(w, level, r); }
            @Override public void onExit() { openMap(w); }
        }));
    }

    private void finishLevel(final World w, final int level, QuestionScreen.Result r) {
        state.touchStreak();
        if (r.outOfLives) { state.save(); show(new LivesScreen(this)); return; }
        int stars = GameEngine.starsFor(r.correct, r.total);
        int bonus = stars * 10;
        state.addPoints(bonus);
        state.setStars(w.id, level, stars);
        state.save();
        Runnable next = null;
        if (stars > 0 && level < GameEngine.levelCount(w)) next = () -> startLevel(w, level + 1);
        show(new ResultScreen(this, w.name + " · المرحلة " + UI.num(level), r.correct, r.total, stars,
                r.points + bonus, next, () -> startLevel(w, level), () -> openMap(w)));
    }

    public void startDaily() {
        if (state.dailyDoneDay == GameState.today()) { toast("أنجزت ورد اليوم"); return; }
        state.refreshLives();
        if (state.lives <= 0) { show(new LivesScreen(this)); return; }
        Question q = GameEngine.dailyQuestion(repo, GameState.today());
        if (q == null) { toast("لا توجد أسئلة محمّلة"); return; }
        List<Question> one = new ArrayList<>();
        one.add(q);
        show(new QuestionScreen(this, "ورد اليوم", one, new QuestionScreen.Listener() {
            @Override public void onFinished(QuestionScreen.Result r) {
                state.touchStreak();
                state.dailyDoneDay = GameState.today();
                if (r.outOfLives) { state.save(); show(new LivesScreen(MainActivity.this)); return; }
                int bonus = r.correct > 0 ? 20 : 0;
                state.addPoints(bonus);
                state.save();
                show(new ResultScreen(MainActivity.this, "ورد اليوم", r.correct, r.total, -1,
                        r.points + bonus, null, null, () -> show(new HomeScreen(MainActivity.this))));
            }
            @Override public void onExit() { show(new HomeScreen(MainActivity.this)); }
        }));
    }

    public void startReview() {
        state.refreshLives();
        List<Question> list = GameEngine.reviewList(repo, state, new Random());
        if (list.isEmpty()) { toast("لا توجد أسئلة أخطأت فيها، أحسنت"); return; }
        if (state.lives <= 0) { show(new LivesScreen(this)); return; }
        show(new QuestionScreen(this, "مراجعة الأخطاء", list, new QuestionScreen.Listener() {
            @Override public void onFinished(QuestionScreen.Result r) {
                state.touchStreak();
                state.save();
                if (r.outOfLives) { show(new LivesScreen(MainActivity.this)); return; }
                show(new ResultScreen(MainActivity.this, "مراجعة الأخطاء", r.correct, r.total, -1,
                        r.points, null, () -> startReview(), () -> show(new HomeScreen(MainActivity.this))));
            }
            @Override public void onExit() { show(new HomeScreen(MainActivity.this)); }
        }));
    }
}
