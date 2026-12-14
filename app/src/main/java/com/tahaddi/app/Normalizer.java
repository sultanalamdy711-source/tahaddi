package com.tahaddi.app;

import java.util.List;

/**
 * مطابقة الإجابات الكتابية العربية. لا تعتمد على Android إطلاقًا حتى تُختبر كوحدة.
 */
public final class Normalizer {

    public enum Result { CORRECT, CLOSE, WRONG }

    private Normalizer() {}

    /** توحيد النص قبل المقارنة. */
    public static String normalize(String input) {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            // التشكيل والعلامات القرآنية الصغيرة
            if ((c >= '\u064B' && c <= '\u065F') || c == '\u0670'
                    || (c >= '\u06D6' && c <= '\u06ED')) continue;
            // التطويل
            if (c == '\u0640') continue;
            // الأرقام الهندية (٠-٩) والفارسية (۰-۹) إلى 0-9
            if (c >= '\u0660' && c <= '\u0669') { sb.append((char) ('0' + (c - '\u0660'))); continue; }
            if (c >= '\u06F0' && c <= '\u06F9') { sb.append((char) ('0' + (c - '\u06F0'))); continue; }
            switch (c) {
                case '\u0623': case '\u0625': case '\u0622': case '\u0671': c = '\u0627'; break; // أ إ آ ٱ -> ا
                case '\u0649': c = '\u064A'; break; // ى -> ي
                case '\u0629': c = '\u0647'; break; // ة -> ه
                default: break;
            }
            if (Character.isLetterOrDigit(c)) sb.append(Character.toLowerCase(c));
            else sb.append(' '); // علامات الترقيم والفواصل تصبح مسافة
        }
        String[] words = sb.toString().trim().split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            // حذف "ال" التعريف من بداية الكلمة
            if (w.length() > 3 && w.startsWith("\u0627\u0644")) w = w.substring(2);
            if (out.length() > 0) out.append(' ');
            out.append(w);
        }
        return out.toString();
    }

    /** حذف التشكيل فقط (للعرض، مثل كشف الحروف). */
    public static String stripMarks(String input) {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if ((c >= '\u064B' && c <= '\u065F') || c == '\u0670' || c == '\u0640'
                    || (c >= '\u06D6' && c <= '\u06ED')) continue;
            sb.append(c);
        }
        return sb.toString();
    }

    /** مسافة Levenshtein. */
    public static int levenshtein(String a, String b) {
        int n = a.length(), m = b.length();
        if (n == 0) return m;
        if (m == 0) return n;
        int[] prev = new int[m + 1];
        int[] cur = new int[m + 1];
        for (int j = 0; j <= m; j++) prev[j] = j;
        for (int i = 1; i <= n; i++) {
            cur[0] = i;
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[m];
    }

    /**
     * يقارن إجابة المستخدم بعنصر مقبول واحد.
     * تطابق تام بعد التوحيد = CORRECT.
     * وإلا: إذا اختلفت كلمة واحدة فقط، وكانت أطول من 5 حروف، بمسافة 1 = CLOSE.
     */
    public static Result compare(String user, String accepted) {
        String u = normalize(user);
        String a = normalize(accepted);
        if (u.isEmpty() || a.isEmpty()) return Result.WRONG;
        if (u.equals(a)) return Result.CORRECT;
        String[] uw = u.split(" ");
        String[] aw = a.split(" ");
        if (uw.length != aw.length) return Result.WRONG;
        int mismatches = 0;
        for (int i = 0; i < uw.length; i++) {
            if (uw[i].equals(aw[i])) continue;
            if (aw[i].length() > 5 && uw[i].length() > 5 && levenshtein(uw[i], aw[i]) <= 1) {
                mismatches++;
            } else {
                return Result.WRONG;
            }
        }
        return mismatches == 1 ? Result.CLOSE : Result.WRONG;
    }

    /** يقارن مع كل الإجابات المقبولة ويعيد أفضل نتيجة. */
    public static Result check(String user, List<String> acceptedList) {
        Result best = Result.WRONG;
        if (acceptedList == null) return best;
        for (String acc : acceptedList) {
            Result r = compare(user, acc);
            if (r == Result.CORRECT) return r;
            if (r == Result.CLOSE) best = Result.CLOSE;
        }
        return best;
    }
}
