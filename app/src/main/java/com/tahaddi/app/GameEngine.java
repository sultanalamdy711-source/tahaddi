package com.tahaddi.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** اختيار أسئلة المراحل والورد اليومي والمراجعة. */
public final class GameEngine {
    public static final int LEVEL_SIZE = 10;

    // تكلفة المساعدات بالنقاط
    public static final int COST_REMOVE_TWO = 15;
    public static final int COST_HINT = 10;
    public static final int COST_SKIP = 20;
    public static final int COST_TIME = 10;

    private GameEngine() {}

    public static int levelCount(World w) {
        int n = w.questions.size();
        if (n == 0) return 0;
        return Math.max(3, Math.min(40, (n + 5) / 6));
    }

    public static int pointsFor(Question q) { return 10 + (q.difficulty - 1) * 2; }

    public static int starsFor(int correct, int total) {
        if (total <= 0) return 0;
        float p = correct / (float) total;
        if (p >= 0.999f) return 3;
        if (p >= 0.8f) return 2;
        if (p >= 0.6f) return 1;
        return 0;
    }

    /** يسحب 10 أسئلة، والصعوبة المستهدفة ترتفع مع رقم المرحلة. */
    public static List<Question> buildLevel(World w, int level, Random rnd) {
        List<Question> pool = new ArrayList<>(w.questions);
        int count = levelCount(w);
        int minD = 5, maxD = 1;
        for (Question q : pool) { minD = Math.min(minD, q.difficulty); maxD = Math.max(maxD, q.difficulty); }
        if (pool.isEmpty()) return pool;
        double progress = count <= 1 ? 0 : (level - 1) / (double) (count - 1);
        double target = minD + (maxD - minD) * progress;

        List<Question> picked = new ArrayList<>();
        int want = Math.min(LEVEL_SIZE, pool.size());
        while (picked.size() < want && !pool.isEmpty()) {
            double total = 0;
            double[] wt = new double[pool.size()];
            for (int i = 0; i < pool.size(); i++) {
                double d = pool.get(i).difficulty - target;
                wt[i] = Math.exp(-(d * d) / 1.2) + 0.02;
                total += wt[i];
            }
            double r = rnd.nextDouble() * total;
            int idx = 0;
            for (; idx < wt.length - 1; idx++) { r -= wt[idx]; if (r <= 0) break; }
            picked.add(pool.remove(idx));
        }
        Collections.shuffle(picked, rnd);
        return picked;
    }

    public static Question dailyQuestion(QuestionRepository repo, int day) {
        List<Question> all = repo.all();
        if (all.isEmpty()) return null;
        return all.get(new Random(day * 7919L).nextInt(all.size()));
    }

    public static List<Question> reviewList(QuestionRepository repo, GameState st, Random rnd) {
        List<Question> out = new ArrayList<>();
        for (String uid : st.wrong) {
            Question q = repo.byUid(uid);
            if (q != null) out.add(q);
        }
        Collections.shuffle(out, rnd);
        if (out.size() > LEVEL_SIZE) out = new ArrayList<>(out.subList(0, LEVEL_SIZE));
        return out;
    }
}
