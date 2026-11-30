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
                if (t.get(i).equals(h.get(j))) dp[i][j] = dp[i + 1][j + 1] + 1;
                else dp[i][j] = Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }
        int i = 0, j = 0;
        while (i < n && j < m) {
            if (t.get(i).equals(h.get(j))) { r.hit[i] = true; i++; j++; }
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
