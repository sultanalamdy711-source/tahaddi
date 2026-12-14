package com.tahaddi.app;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * يقرأ assets/questions/worlds.json وكل ملف عالم.
 * أي ملف ناقص أو سؤال خاطئ يُتجاهل مع تحذير في Logcat ولا يتعطل التطبيق.
 */
public final class QuestionRepository {
    private static final String TAG = "Tahaddi";
    private static final String DIR = "questions";

    public final List<World> worlds = new ArrayList<>();
    private final Map<String, Question> byUid = new HashMap<>();

    public static QuestionRepository load(Context ctx) {
        QuestionRepository repo = new QuestionRepository();
        try {
            repo.doLoad(ctx.getAssets());
        } catch (Throwable t) {
            Log.w(TAG, "فشل تحميل الأسئلة: " + t);
        }
        return repo;
    }

    public World world(String id) {
        for (World w : worlds) if (w.id.equals(id)) return w;
        return null;
    }

    public Question byUid(String uid) { return byUid.get(uid); }

    public int totalQuestions() {
        int n = 0;
        for (World w : worlds) n += w.questions.size();
        return n;
    }

    /** كل الأسئلة غير الجدلية. */
    public List<Question> all() {
        List<Question> out = new ArrayList<>();
        for (World w : worlds) out.addAll(w.questions);
        return out;
    }

    private void doLoad(AssetManager am) throws Exception {
        String[] files = am.list(DIR);
        if (files == null) files = new String[0];
        Set<String> fileSet = new HashSet<>(Arrays.asList(files));
        Set<String> used = new HashSet<>();

        // 1) worlds.json
        if (fileSet.contains("worlds.json")) {
            try {
                JSONArray arr = new JSONArray(readAsset(am, DIR + "/worlds.json"));
                for (int i = 0; i < arr.length(); i++) {
                    try {
                        JSONObject o = arr.getJSONObject(i);
                        String id = o.getString("id").trim();
                        if (id.isEmpty()) continue;
                        String file = id + ".json";
                        if (!fileSet.contains(file)) {
                            Log.w(TAG, "ملف العالم غير موجود: " + file);
                            continue;
                        }
                        World w = new World();
                        w.id = id;
                        w.name = o.optString("name", id);
                        w.icon = o.optString("icon", "📘");
                        w.desc = o.optString("desc", o.optString("description", ""));
                        loadWorldFile(am, w, file);
                        used.add(file);
                        if (!w.questions.isEmpty()) worlds.add(w);
                        else Log.w(TAG, "عالم بلا أسئلة صالحة: " + id);
                    } catch (Exception e) {
                        Log.w(TAG, "عنصر خاطئ في worlds.json: " + e);
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "worlds.json غير صالح: " + e);
            }
        }

        // 2) ملفات عوالم غير مذكورة في worlds.json: تُضاف تلقائيًا باسم الملف
        List<String> sorted = new ArrayList<>(Arrays.asList(files));
        java.util.Collections.sort(sorted);
        for (String f : sorted) {
            if (!f.endsWith(".json") || f.equals("worlds.json") || used.contains(f)) continue;
            World w = new World();
            w.id = f.substring(0, f.length() - 5);
            w.name = w.id;
            try {
                loadWorldFile(am, w, f);
                if (!w.questions.isEmpty()) {
                    Log.w(TAG, "العالم " + w.id + " غير مذكور في worlds.json، أُضيف تلقائيًا");
                    worlds.add(w);
                }
            } catch (Exception e) {
                Log.w(TAG, "تعذر قراءة " + f + ": " + e);
            }
        }
    }

    private void loadWorldFile(AssetManager am, World w, String file) throws Exception {
        String text = readAsset(am, DIR + "/" + file);
        JSONArray arr;
        text = text.trim();
        if (text.startsWith("{")) arr = new JSONObject(text).getJSONArray("questions");
        else arr = new JSONArray(text);
        for (int i = 0; i < arr.length(); i++) {
            try {
                Question q = parse(arr.getJSONObject(i), w.id, i);
                if (q.disputed) continue; // الأسئلة الخلافية لا تظهر في المراحل العادية
                if (byUid.containsKey(q.uid)) {
                    Log.w(TAG, file + ": معرّف مكرر " + q.uid);
                    q.uid = q.uid + "_" + i;
                }
                w.questions.add(q);
                byUid.put(q.uid, q);
            } catch (Exception e) {
                Log.w(TAG, file + ": تجاهل السؤال رقم " + i + " (" + e.getMessage() + ")");
            }
        }
    }

    static Question parse(JSONObject o, String worldId, int index) throws Exception {
        Question q = new Question();
        q.worldId = worldId;
        Object idObj = o.opt("id");
        q.uid = worldId + ":" + (idObj == null ? "i" + index : String.valueOf(idObj));
        q.question = o.optString("question", "").trim();
        if (q.question.isEmpty()) throw new IllegalArgumentException("نص السؤال فارغ");
        q.topic = o.optString("topic", "").trim();
        q.explanation = o.optString("explanation", "").trim();
        q.reference = o.optString("reference", "").trim();
        q.disputed = o.optBoolean("disputed", false);
        q.difficulty = parseDifficulty(o);

        String type = o.optString("type", "").trim().toLowerCase();
        switch (type) {
            case "choice": {
                q.type = Question.CHOICE;
                JSONArray opts = o.getJSONArray("options");
                for (int i = 0; i < opts.length(); i++) {
                    String s = opts.optString(i, "").trim();
                    if (!s.isEmpty()) q.options.add(s);
                }
                if (q.options.size() < 2 || q.options.size() > 6)
                    throw new IllegalArgumentException("عدد الخيارات غير صالح");
                Object a = o.get("answer");
                if (a instanceof Number) {
                    q.answerIndex = ((Number) a).intValue();
                } else {
                    String as = String.valueOf(a).trim();
                    int found = -1;
                    for (int i = 0; i < q.options.size(); i++)
                        if (q.options.get(i).equals(as)) { found = i; break; }
                    if (found < 0) {
                        String na = Normalizer.normalize(as);
                        for (int i = 0; i < q.options.size(); i++)
                            if (Normalizer.normalize(q.options.get(i)).equals(na)) { found = i; break; }
                    }
                    if (found < 0) throw new IllegalArgumentException("الإجابة ليست ضمن الخيارات");
                    q.answerIndex = found;
                }
                if (q.answerIndex < 0 || q.answerIndex >= q.options.size())
                    throw new IllegalArgumentException("فهرس الإجابة خارج النطاق");
                break;
            }
            case "truefalse": {
                q.type = Question.TRUEFALSE;
                Object a = o.get("answer");
                if (a instanceof Boolean) q.answerBool = (Boolean) a;
                else {
                    String s = String.valueOf(a).trim().toLowerCase();
                    if (s.equals("true") || s.equals("صح")) q.answerBool = true;
                    else if (s.equals("false") || s.equals("خطأ")) q.answerBool = false;
                    else throw new IllegalArgumentException("إجابة صح/خطأ غير صالحة");
                }
                break;
            }
            case "fill":
            case "text": {
                q.type = type.equals("fill") ? Question.FILL : Question.TEXT;
                addStrings(q.accepted, o.optJSONArray("accepted"));
                addStrings(q.accepted, o.optJSONArray("accepted_answers"));
                Object a = o.opt("answer");
                if (a instanceof String && !((String) a).trim().isEmpty()) {
                    String s = ((String) a).trim();
                    if (!q.accepted.contains(s)) q.accepted.add(0, s);
                }
                if (q.accepted.isEmpty()) throw new IllegalArgumentException("لا توجد إجابة مقبولة");
                break;
            }
            case "order": {
                q.type = Question.ORDER;
                addStrings(q.items, o.getJSONArray("items"));
                if (q.items.size() < 2 || q.items.size() > 5)
                    throw new IllegalArgumentException("عدد عناصر الترتيب يجب أن يكون بين 2 و5");
                break;
            }
            default:
                throw new IllegalArgumentException("نوع غير معروف: " + type);
        }
        return q;
    }

    private static void addStrings(List<String> out, JSONArray arr) {
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) {
            String s = arr.optString(i, "").trim();
            if (!s.isEmpty()) out.add(s);
        }
    }

    /** يقبل رقمًا 1..5 أو الأسماء very_easy..advanced. */
    private static int parseDifficulty(JSONObject o) {
        Object d = o.opt("difficulty");
        if (d == null) d = o.opt("level");
        if (d instanceof Number) return Math.max(1, Math.min(5, ((Number) d).intValue()));
        if (d instanceof String) {
            String s = ((String) d).trim().toLowerCase();
            switch (s) {
                case "very_easy": return 1;
                case "easy": return 2;
                case "medium": return 3;
                case "hard": return 4;
                case "advanced": return 5;
                default:
                    try { return Math.max(1, Math.min(5, Integer.parseInt(s))); }
                    catch (Exception ignored) { }
            }
        }
        return 3;
    }

    private static String readAsset(AssetManager am, String path) throws Exception {
        try (InputStream in = am.open(path);
             ByteArrayOutputStream bo = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            String s = bo.toString("UTF-8");
            if (s.startsWith("\uFEFF")) s = s.substring(1);
            return s;
        }
    }
}
