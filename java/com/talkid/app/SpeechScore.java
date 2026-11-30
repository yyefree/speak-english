package com.talkid.app;

import java.util.ArrayList;
import java.util.List;

/** 跟读评分：把识别结果与目标句做词级对齐，给出得分与逐词命中 */
public class SpeechScore {

    public static class Result {
        public int stars;          // 0~3
        public int percent;        // 0~100
        public String feedback;    // 给小朋友看的评语
        public String recognized;  // 识别原文
        public boolean[] hit;      // 目标句每个词是否读到
        public boolean[] hitRaw;   // 按句子原文分词是否读到（高亮用，缩写算一个词）
        public String[] rawTokens; // 句子原文分词
        public List<String> missed = new ArrayList<>();
    }

    /**
     * 判定「读到了这个词」。Vosk 小模型常给出同音词（two→to、four→for、see→sea）
     * 或差一个字母的转写，严格 equals 会把这些算成「漏读」，所以放一点容忍。
     * 容忍边界：同音表命中，或长度 ≥5 且编辑距离 = 1。
     */
    static boolean same(String a, String b) {
        if (a == null || b == null) return false;
        if (a.equals(b)) return true;
        String x = HOMO.get(a), y = HOMO.get(b);
        String na = x == null ? a : x, nb = y == null ? b : y;
        if (na.equals(nb)) return true;
        if (na.length() >= 5 && nb.length() >= 5 && Math.abs(na.length() - nb.length()) <= 1
                && editDistance(na, nb) <= 1) return true;
        // 单复数 / 三单只差一个词尾 s
        if ((na + "s").equals(nb) || (nb + "s").equals(na)
                || (na + "es").equals(nb) || (nb + "es").equals(na)) return true;
        // 短词（3~4 字母）只容忍元音听偏：big/beg、pen/pan 放过；cat/car 这种辅音差异仍算错
        if (na.length() == nb.length() && na.length() >= 3 && vowelOnlyDiff(na, nb)) return true;
        return false;
    }

    private static boolean vowelOnlyDiff(String a, String b) {
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            if (a.charAt(i) == b.charAt(i)) continue;
            diff++;
            if (diff > 1) return false;
            if (!isVowel(a.charAt(i)) || !isVowel(b.charAt(i))) return false;
        }
        return diff == 1;
    }

    private static boolean isVowel(char c) {
        return c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u' || c == 'y';
    }

    /** 常见同音/近音（左边是识别可能给出的写法，统一映射到一个键） */
    private static final java.util.Map<String, String> HOMO = new java.util.HashMap<>();
    static {
        String[][] g = {
                {"two", "to", "too"}, {"four", "for", "fore"}, {"eight", "ate"},
                {"one", "won"}, {"no", "know"}, {"see", "sea"}, {"read", "red"},
                {"buy", "by", "bye"}, {"hear", "here"}, {"write", "right", "rite"},
                {"week", "weak"}, {"where", "wear", "ware"}, {"there", "their"},
                {"its", "it's"}, {"your", "you're"}, {"flower", "flour"},
                {"sun", "son"}, {"hair", "hare"}, {"whole", "hole"}, {"dear", "deer"},
                {"weather", "whether"}, {"meet", "meat"}, {"know", "no"},
                {"fine", "fined"}, {"and", "end"}, {"or", "oar"}, {"of", "off"}
        };
        for (String[] grp : g) {
            for (String w : grp) if (!HOMO.containsKey(w)) HOMO.put(w, grp[0]);
        }
    }

    private static int editDistance(String a, String b) {
        int n = a.length(), m = b.length();
        int[] prev = new int[m + 1], cur = new int[m + 1];
        for (int j = 0; j <= m; j++) prev[j] = j;
        for (int i = 1; i <= n; i++) {
            cur[0] = i;
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev; prev = cur; cur = tmp;
        }
        return prev[m];
    }

    public static Result score(String target, String heard) {
        Result r = new Result();
        List<String> t = Content.words(target);
        String h0 = heard == null ? "" : heard;
        List<String> h = Content.words(h0);
        r.recognized = h0.trim();
        r.hit = new boolean[t.size()];

        // 最长公共子序列对齐，容忍顺序小偏差
        int n = t.size(), m = h.size();
        int[][] dp = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                if (same(t.get(i), h.get(j))) dp[i][j] = dp[i + 1][j + 1] + 1;
                else dp[i][j] = Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }
        int i = 0, j = 0;
        while (i < n && j < m) {
            if (same(t.get(i), h.get(j))) { r.hit[i] = true; i++; j++; }
            else if (dp[i + 1][j] >= dp[i][j + 1]) i++;
            else j++;
        }

        // 原文分词：缩写展开后会比 r.hit 长，需要映射回原文，避免高亮错位
        String[] raw = target.trim().split("\\s+");
        r.rawTokens = raw;
        r.hitRaw = new boolean[raw.length];
        int ti = 0;
        for (int k = 0; k < raw.length && ti < n; k++) {
            int c = Math.max(1, Content.words(raw[k]).size());
            boolean any = false;
            for (int q = 0; q < c && ti < n; q++) {
                if (r.hit[ti]) any = true;
                ti++;
            }
            r.hitRaw[k] = any;
        }

        int matched = 0;
        for (boolean b : r.hit) if (b) matched++;
        for (int k = 0; k < n; k++) if (!r.hit[k]) r.missed.add(t.get(k));

        r.percent = n == 0 ? 0 : (int) Math.round(matched * 100.0 / n);
        if (r.percent >= 85) {
            r.stars = 3; r.feedback = "太棒了！发音很清楚 🌟";
        } else if (r.percent >= 60) {
            r.stars = 2; r.feedback = "很不错！再大声一点点 💪";
        } else if (r.percent >= 30) {
            r.stars = 1; r.feedback = "加油，跟着示范再读一遍 🙂";
        } else {
            r.stars = 0; r.feedback = "没听清，点「听一听」再试一次 🎧";
        }
        return r;
    }
}
