package com.talkid.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 知识库的收藏与星级，独立于 22 个课程单元的进度（互不干扰）。
 * 收藏只存 itemId，题库更新不会把收藏冲掉；条目被删时自动跳过。
 */
public class KnowledgeStore {

    private final SharedPreferences sp;

    public KnowledgeStore(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences("knowledge", Context.MODE_PRIVATE);
    }

    // ---------- 收藏 ----------
    public Set<String> favIds() {
        try {
            return new HashSet<>(sp.getStringSet("fav", new HashSet<String>()));
        } catch (Exception e) {
            return new HashSet<>();
        }
    }

    public boolean isFav(String id) { return favIds().contains(id); }

    public int favCount() { return favIds().size(); }

    /** 返回切换后的状态：true=已收藏 */
    public boolean toggleFav(String id) {
        Set<String> set = favIds();
        boolean added;
        if (set.contains(id)) { set.remove(id); added = false; }
        else { set.add(id); added = true; }
        sp.edit().putStringSet("fav", set).apply();
        return added;
    }

    public void clearFav() { sp.edit().remove("fav").apply(); }

    public String exportFav() {
        StringBuilder sb = new StringBuilder();
        sb.append("# 开口说英语 · 知识库收藏清单\n");
        for (String id : sortedFav()) sb.append(id).append('\n');
        return sb.toString();
    }

    public List<String> sortedFav() {
        List<String> l = new ArrayList<>(favIds());
        java.util.Collections.sort(l);
        return l;
    }

    /** 覆盖式导入，返回导入条数 */
    public int importFav(String text) {
        Set<String> set = new HashSet<>();
        for (String line : text.split("\\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            set.add(t);
        }
        sp.edit().putStringSet("fav", set).apply();
        return set.size();
    }

    // ---------- 星级 ----------
    public int stars(String id) { return sp.getInt("s_" + id, 0); }

    public void putStars(String id, int stars) {
        if (stars <= stars(id)) return;
        sp.edit().putInt("s_" + id, stars).apply();
    }

    /** 全库累计星星（扫描 s_ 前缀，条目被删也不会算错） */
    public int totalStars() {
        int sum = 0;
        for (java.util.Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            if (!e.getKey().startsWith("s_")) continue;
            Object v = e.getValue();
            if (v instanceof Integer) sum += (Integer) v;
        }
        return sum;
    }

    /** 练过（≥1 星）的条目数 */
    public int learnedCount() {
        int n = 0;
        for (java.util.Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            if (!e.getKey().startsWith("s_")) continue;
            Object v = e.getValue();
            if (v instanceof Integer && (Integer) v > 0) n++;
        }
        return n;
    }
}
