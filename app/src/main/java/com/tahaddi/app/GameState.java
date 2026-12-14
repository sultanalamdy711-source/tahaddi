package com.tahaddi.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.TimeZone;

/** حالة اللاعب كلها، تُحفظ في SharedPreferences بصيغة JSON. */
public final class GameState {
    public static final int MAX_LIVES = 5;
    public static final long REGEN_MS = 30L * 60L * 1000L;
    private static final String PREF = "tahaddi";
    private static final String KEY = "state";

    private final SharedPreferences sp;

    public String name = "لاعب";
    public int points = 100;
    public int totalEarned = 0;
    public int lives = MAX_LIVES;
    public long lastLifeTime;
    public boolean sound = true;
    public boolean timer = false;
    public int streak = 0;
    public int lastDay = -1;
    public int dailyDoneDay = -1;
    public int answered = 0;
    public int correct = 0;
    public String currentWorld = "";
    public final Map<String, Integer> stars = new HashMap<>();
    public final Map<String, int[]> topics = new HashMap<>();
    public final LinkedHashSet<String> wrong = new LinkedHashSet<>();

    public GameState(Context ctx) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        lastLifeTime = System.currentTimeMillis();
        load();
        refreshLives();
    }

    private void load() {
        String s = sp.getString(KEY, null);
        if (s == null) return;
        try {
            JSONObject o = new JSONObject(s);
            name = o.optString("name", name);
            points = o.optInt("points", points);
            totalEarned = o.optInt("totalEarned", totalEarned);
            lives = Math.max(0, Math.min(MAX_LIVES, o.optInt("lives", lives)));
            lastLifeTime = o.optLong("lastLifeTime", lastLifeTime);
            sound = o.optBoolean("sound", true);
            timer = o.optBoolean("timer", false);
            streak = o.optInt("streak", 0);
            lastDay = o.optInt("lastDay", -1);
            dailyDoneDay = o.optInt("dailyDoneDay", -1);
            answered = o.optInt("answered", 0);
            correct = o.optInt("correct", 0);
            currentWorld = o.optString("currentWorld", "");
            JSONObject st = o.optJSONObject("stars");
            if (st != null) {
                Iterator<String> it = st.keys();
                while (it.hasNext()) { String k = it.next(); stars.put(k, st.optInt(k, 0)); }
            }
            JSONObject tp = o.optJSONObject("topics");
            if (tp != null) {
                Iterator<String> it = tp.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    JSONArray a = tp.optJSONArray(k);
                    if (a != null && a.length() == 2) topics.put(k, new int[]{a.optInt(0), a.optInt(1)});
                }
            }
            JSONArray w = o.optJSONArray("wrong");
            if (w != null) for (int i = 0; i < w.length(); i++) wrong.add(w.optString(i));
        } catch (Exception ignored) {
            // حالة تالفة: نبدأ بالقيم الافتراضية
        }
    }

    public void save() {
        try {
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("points", points);
            o.put("totalEarned", totalEarned);
            o.put("lives", lives);
            o.put("lastLifeTime", lastLifeTime);
            o.put("sound", sound);
            o.put("timer", timer);
            o.put("streak", streak);
            o.put("lastDay", lastDay);
            o.put("dailyDoneDay", dailyDoneDay);
            o.put("answered", answered);
            o.put("correct", correct);
            o.put("currentWorld", currentWorld);
            JSONObject st = new JSONObject();
            for (Map.Entry<String, Integer> e : stars.entrySet()) st.put(e.getKey(), e.getValue());
            o.put("stars", st);
            JSONObject tp = new JSONObject();
            for (Map.Entry<String, int[]> e : topics.entrySet())
                tp.put(e.getKey(), new JSONArray().put(e.getValue()[0]).put(e.getValue()[1]));
            o.put("topics", tp);
            o.put("wrong", new JSONArray(wrong));
            sp.edit().putString(KEY, o.toString()).apply();
        } catch (Exception ignored) { }
    }

    public void reset() {
        name = "لاعب"; points = 100; totalEarned = 0; lives = MAX_LIVES;
        lastLifeTime = System.currentTimeMillis(); streak = 0; lastDay = -1; dailyDoneDay = -1;
        answered = 0; correct = 0; currentWorld = "";
        stars.clear(); topics.clear(); wrong.clear();
        save();
    }

    // ---------- الأرواح ----------
    public void refreshLives() { refreshLives(System.currentTimeMillis()); }

    public void refreshLives(long now) {
        if (lives >= MAX_LIVES) { lives = MAX_LIVES; lastLifeTime = now; return; }
        if (now < lastLifeTime) { lastLifeTime = now; return; }
        int gained = (int) ((now - lastLifeTime) / REGEN_MS);
        if (gained > 0) {
            lives = Math.min(MAX_LIVES, lives + gained);
            lastLifeTime += gained * REGEN_MS;
            if (lives >= MAX_LIVES) lastLifeTime = now;
            save();
        }
    }

    public void loseLife() {
        long now = System.currentTimeMillis();
        refreshLives(now);
        if (lives <= 0) return;
        if (lives == MAX_LIVES) lastLifeTime = now;
        lives--;
        save();
    }

    public long millisToNextLife() {
        if (lives >= MAX_LIVES) return 0;
        long left = REGEN_MS - (System.currentTimeMillis() - lastLifeTime);
        return Math.max(0, left);
    }

    // ---------- النقاط ----------
    public void addPoints(int n) {
        if (n <= 0) return;
        points += n;
        totalEarned += n;
    }

    public boolean spend(int n) {
        if (points < n) return false;
        points -= n;
        return true;
    }

    public int playerLevel() { return 1 + totalEarned / 150; }

    // ---------- النجوم ----------
    private static String key(String world, int level) { return world + "#" + level; }

    public int starsFor(String world, int level) {
        Integer v = stars.get(key(world, level));
        return v == null ? 0 : v;
    }

    public void setStars(String world, int level, int s) {
        if (s > starsFor(world, level)) stars.put(key(world, level), s);
    }

    public int levelsCompleted(String world, int levelCount) {
        int n = 0;
        for (int i = 1; i <= levelCount; i++) if (starsFor(world, i) > 0) n++;
        return n;
    }

    public int totalStars() {
        int n = 0;
        for (int v : stars.values()) n += v;
        return n;
    }

    // ---------- الإحصائيات ----------
    public static int today() {
        long now = System.currentTimeMillis();
        return (int) ((now + TimeZone.getDefault().getOffset(now)) / 86400000L);
    }

    /** يُستدعى عند إنهاء أي جلسة لتحديث سلسلة الأيام. */
    public void touchStreak() {
        int t = today();
        if (lastDay == t) return;
        streak = (lastDay == t - 1) ? streak + 1 : 1;
        lastDay = t;
    }

    public void recordAnswer(Question q, boolean ok) {
        answered++;
        if (ok) { correct++; wrong.remove(q.uid); } else { wrong.add(q.uid); }
        String tk = (q.topic == null || q.topic.isEmpty()) ? q.worldId : q.topic;
        int[] t = topics.get(tk);
        if (t == null) { t = new int[2]; topics.put(tk, t); }
        t[0]++;
        if (ok) t[1]++;
    }
}
