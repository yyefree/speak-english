package com.talkid.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 分层知识库：小学三年级~六年级、初一到高三、CET4/CET6。
 * 数据全部在 assets/knowledge/&lt;grade&gt;/{words,sentences,texts}.json，
 * 新增学段只需要加文件夹和 json，不用改代码。
 */
public class Knowledge {

    public static class Item {
        public String id, grade, type, en, cn, tip, audioSlow, audioNormal;
        public boolean isWord() { return "word".equals(type); }
        public boolean isText() { return "text".equals(type); }
        public String typeLabel() {
            if (isWord()) return "词";
            if (isText()) return "文";
            return "句";
        }
    }

    public static class Group {
        public final String key;
        public final String name;
        public final List<Item> words = new ArrayList<>();
        public final List<Item> sentences = new ArrayList<>();
        public final List<Item> texts = new ArrayList<>();

        Group(String key, String name) { this.key = key; this.name = name; }

        public int total() { return words.size() + sentences.size() + texts.size(); }

        public List<Item> byType(String type) {
            if ("word".equals(type)) return words;
            if ("sentence".equals(type)) return sentences;
            if ("text".equals(type)) return texts;
            List<Item> all = new ArrayList<>();
            all.addAll(words);
            all.addAll(sentences);
            all.addAll(texts);
            return all;
        }

        public List<Item> all() { return byType("all"); }
    }

    private static final String[][] GRADES = {
            {"grade3", "小学三年级"}, {"grade4", "小学四年级"},
            {"grade5", "小学五年级"}, {"grade6", "小学六年级"},
            {"junior1", "初一"}, {"junior2", "初二"}, {"junior3", "初三"},
            {"senior1", "高一"}, {"senior2", "高二"}, {"senior3", "高三"},
            {"cet4", "大学四级"}, {"cet6", "大学六级"},
    };

    private static List<Group> cache;

    public static synchronized List<Group> groups(Context ctx) {
        if (cache != null) return cache;
        List<Group> out = new ArrayList<>();
        Context app = ctx.getApplicationContext();
        for (String[] g : GRADES) {
            Group group = new Group(g[0], g[1]);
            group.words.addAll(load(app, g[0], "words"));
            group.sentences.addAll(load(app, g[0], "sentences"));
            group.texts.addAll(load(app, g[0], "texts"));
            out.add(group);
        }
        cache = out;
        return cache;
    }

    private static List<Item> load(Context app, String grade, String file) {
        List<Item> items = new ArrayList<>();
        String path = "knowledge/" + grade + "/" + file + ".json";
        try (InputStream in = app.getAssets().open(path)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            JSONArray arr = new JSONArray(new String(bo.toByteArray(), "UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.id = o.optString("id");
                it.grade = o.optString("grade", grade);
                it.type = o.optString("type", file.equals("words") ? "word" : (file.equals("texts") ? "text" : "sentence"));
                it.en = o.optString("en");
                it.cn = o.optString("cn");
                it.tip = o.optString("tip");
                it.audioSlow = o.optString("audio_slow");
                it.audioNormal = o.optString("audio_normal");
                if (!it.en.isEmpty() && !it.id.isEmpty()) items.add(it);
            }
        } catch (Exception e) {
            // 缺文件或格式坏掉：这一组为空，界面会显示「暂无内容」，不崩
            android.util.Log.w("Knowledge", "load fail " + path + " : " + e);
        }
        return items;
    }

    public static Group group(Context ctx, String key) {
        for (Group g : groups(ctx)) if (g.key.equals(key)) return g;
        return null;
    }

    public static Item find(Context ctx, String id) {
        for (Group g : groups(ctx)) {
            for (Item it : g.all()) if (it.id.equals(id)) return it;
        }
        return null;
    }

    public static String gradeName(String key) {
        for (String[] g : GRADES) if (g[0].equals(key)) return g[1];
        return key;
    }

    public static List<Item> search(Context ctx, String kw) {
        List<Item> out = new ArrayList<>();
        String low = kw == null ? "" : kw.trim().toLowerCase();
        if (low.isEmpty()) return out;
        for (Group g : groups(ctx)) {
            for (Item it : g.all()) {
                if (it.en.toLowerCase().contains(low) || it.cn.contains(kw.trim())) out.add(it);
            }
        }
        return out;
    }

    /** 整个知识库条目总数，首页展示用 */
    public static int totalCount(Context ctx) {
        int n = 0;
        for (Group g : groups(ctx)) n += g.total();
        return n;
    }
}
