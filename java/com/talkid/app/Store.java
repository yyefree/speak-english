package com.talkid.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * 学习进度持久化。
 * 主存 SharedPreferences（读快），每次写同时落一份 JSON 快照到 files/progress.json（防丢/可导出）。
 * 启动时若 SP 为空而快照存在，自动回灌。
 */
public class Store {

    private static final String SNAP = "progress.json";

    /** 落盘放后台线程，避免在 UI 线程做 fsync（评分时会卡住动画） */
    private static final java.util.concurrent.ExecutorService IO =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private final java.util.concurrent.atomic.AtomicBoolean pending =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    private final Context ctx;
    private final SharedPreferences sp;
    private final File snap;

    public Store(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        sp = this.ctx.getSharedPreferences("progress", Context.MODE_PRIVATE);
        snap = new File(this.ctx.getFilesDir(), SNAP);
        restoreIfNeeded();
    }

    // ---------- 星级 ----------
    public int stars(int unit, int index) {
        return sp.getInt(key(unit, index), 0);
    }

    public void putStars(int unit, int index, int stars) {
        if (stars <= stars(unit, index)) return;
        sp.edit().putInt(key(unit, index), stars).apply();
        snapshotAsync();
    }

    /** 每句练习次数（用于「累计练习」统计） */
    public void addPractice(int unit, int index) {
        String k = "n_" + unit + "_" + index;
        sp.edit().putInt(k, sp.getInt(k, 0) + 1).apply();
        snapshotAsync();
    }

    public int practices() {
        int sum = 0;
        Map<String, ?> all = sp.getAll();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            if (e.getKey().startsWith("n_") && e.getValue() instanceof Integer) {
                sum += (Integer) e.getValue();
            }
        }
        return sum;
    }

    public int unitDone(int unit) {
        int done = 0;
        for (int i = 0; i < Content.units().get(unit).sentences.size(); i++) {
            if (stars(unit, i) > 0) done++;
        }
        return done;
    }

    public int totalStars() {
        int sum = 0;
        for (int u = 0; u < Content.units().size(); u++) {
            for (int i = 0; i < Content.units().get(u).sentences.size(); i++) sum += stars(u, i);
        }
        return sum;
    }

    public int allSentences() {
        int c = 0;
        for (Content.Unit u : Content.units()) c += u.sentences.size();
        return c;
    }

    public int doneSentences() {
        int c = 0;
        for (int u = 0; u < Content.units().size(); u++) c += unitDone(u);
        return c;
    }

    // ---------- 连续天数 ----------
    public void markToday() {
        String today = today();
        String last = sp.getString("lastDay", "");
        if (today.equals(last)) return;
        String yesterday = dayOffset(-1);
        int streak = last.equals(yesterday) ? sp.getInt("streak", 0) + 1 : 1;
        sp.edit().putString("lastDay", today).putInt("streak", streak).apply();
        snapshotAsync();
    }

    public int streak() {
        String last = sp.getString("lastDay", "");
        if (last.isEmpty()) return 0;
        if (last.equals(today()) || last.equals(dayOffset(-1))) return sp.getInt("streak", 0);
        return 0;
    }

    public int todayCount() {
        String d = sp.getString("countDay", "");
        return d.equals(today()) ? sp.getInt("countToday", 0) : 0;
    }

    public void addTodaySentence() {
        String today = today();
        String d = sp.getString("countDay", "");
        int c = d.equals(today) ? sp.getInt("countToday", 0) : 0;
        sp.edit().putString("countDay", today).putInt("countToday", c + 1).apply();
        snapshotAsync();
    }

    // ---------- 上次位置 ----------
    public void setLast(int unit, int index) {
        int u = clampUnit(unit);
        int i = clampIndex(u, index);
        sp.edit().putInt("lastUnit", u).putInt("lastIndex", i).apply();
        snapshotAsync();
    }

    public int lastUnit() {
        int u = sp.getInt("lastUnit", -1);
        return (u < 0 || u >= Content.units().size()) ? -1 : u;
    }

    public int lastIndex() {
        int u = lastUnit();
        if (u < 0) return 0;
        return clampIndex(u, sp.getInt("lastIndex", 0));
    }

    private static int clampUnit(int unit) {
        int n = Content.units().size();
        return Math.max(0, Math.min(unit, n - 1));
    }

    private static int clampIndex(int unit, int index) {
        if (unit < 0 || unit >= Content.units().size()) return 0;
        int size = Content.units().get(unit).sentences.size();
        return Math.max(0, Math.min(index, Math.max(0, size - 1)));
    }

    public boolean hasLast() {
        int u = lastUnit();
        return u >= 0 && u < Content.units().size();
    }

    public String lastLabel() {
        int u = lastUnit();
        if (!hasLast()) return "";
        Content.Unit unit = Content.units().get(u);
        int i = Math.min(lastIndex(), unit.sentences.size() - 1);
        return unit.emoji + " " + unit.title + " · 第 " + (i + 1) + " 句";
    }

    // ---------- 快照 / 导出 / 导入 ----------
    /** 把当前所有键值写一份 JSON 到 files/progress.json（先写临时文件再改名，避免写坏） */
    private void snapshotAsync() {
        if (!pending.compareAndSet(false, true)) return;   // 已有一次在排队就合并
        IO.execute(() -> {
            pending.set(false);
            snapshot();
        });
    }

    private synchronized void snapshot() {
        try {
            JSONObject root = new JSONObject();
            JSONObject data = new JSONObject();
            for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
                Object v = e.getValue();
                if (v instanceof Integer || v instanceof String || v instanceof Boolean) {
                    data.put(e.getKey(), v);
                }
            }
            root.put("version", 2);
            root.put("updated", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()));
            root.put("sp", data);
            String text = root.toString();

            File tmp = new File(snap.getParentFile(), SNAP + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(text.getBytes("UTF-8"));
            out.flush();
            out.getFD().sync();
            out.close();
            if (!tmp.renameTo(snap)) {
                // rename 失败就退回直接写
                FileOutputStream out2 = new FileOutputStream(snap);
                out2.write(text.getBytes("UTF-8"));
                out2.close();
                tmp.delete();
            }
        } catch (Throwable ignored) {
        }
    }

    /** SP 丢失（清数据、部分 ROM 异常）时，从 JSON 快照回灌 */
    private void restoreIfNeeded() {
        try {
            Map<String, ?> all = sp.getAll();
            boolean hasStars = false;
            for (String k : all.keySet()) {
                if (k.startsWith("s_")) { hasStars = true; break; }
            }
            if (hasStars || !snap.exists()) return;
            JSONObject root = new JSONObject(readText(snap));
            JSONObject data = root.optJSONObject("sp");
            if (data == null) return;
            SharedPreferences.Editor ed = sp.edit();
            Iterator<String> it = data.keys();
            while (it.hasNext()) {
                String k = it.next();
                Object v = data.opt(k);
                if (v instanceof Integer) ed.putInt(k, (Integer) v);
                else if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
                else if (v != null) ed.putString(k, String.valueOf(v));
            }
            ed.apply();
        } catch (Throwable ignored) {
        }
    }

    /** 导出为可直接分享的 JSON 文本 */
    public String exportText() {
        try {
            JSONObject root = new JSONObject();
            JSONObject data = new JSONObject();
            for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
                Object v = e.getValue();
                if (v instanceof Integer || v instanceof String || v instanceof Boolean) {
                    data.put(e.getKey(), v);
                }
            }
            root.put("app", "开口说英语");
            root.put("schema", "progress");
            root.put("version", 2);
            root.put("exported", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()));
            root.put("summary", summaryObj());
            root.put("sp", data);
            return root.toString(2);
        } catch (Throwable e) {
            return "{}";
        }
    }

    /**
     * 导入：星级取最大值（不会把已有的好成绩冲掉），其余元信息以文件为准。
     * @return 恢复的句子数
     */
    public int importText(String text) {
        int restored = 0;
        try {
            JSONObject root = new JSONObject(text);
            if (!"progress".equals(root.optString("schema")) || !"开口说英语".equals(root.optString("app"))) {
                throw new IllegalArgumentException("不是本 App 的进度文件");
            }
            if (root.optInt("version", 0) > 2) {
                throw new IllegalArgumentException("文件版本较新（" + root.optInt("version") + "），请更新 App");
            }
            JSONObject data = root.optJSONObject("sp");
            if (data == null) throw new IllegalArgumentException("文件里没有进度数据");

            SharedPreferences.Editor ed = sp.edit();
            int lastU = -1, lastI = 0;
            Iterator<String> it = data.keys();
            while (it.hasNext()) {
                String k = it.next();
                Object v = data.opt(k);
                if (!isAllowedKey(k) || v == null) continue;      // 白名单，外来键一律不写

                if (k.startsWith("s_") && v instanceof Integer) {
                    int in = Math.max(0, Math.min(3, (Integer) v));
                    if (in > sp.getInt(k, 0)) { ed.putInt(k, in); restored++; }
                } else if (k.equals("lastUnit")) {
                    lastU = (v instanceof Integer) ? (Integer) v : lastU;
                } else if (k.equals("lastIndex")) {
                    lastI = (v instanceof Integer) ? (Integer) v : lastI;
                } else if (v instanceof Integer) {
                    ed.putInt(k, (Integer) v);
                } else if (v instanceof Boolean) {
                    ed.putBoolean(k, (Boolean) v);
                } else {
                    ed.putString(k, String.valueOf(v));
                }
            }
            ed.apply();
            if (lastU >= 0) setLast(lastU, lastI);              // 位置统一裁剪
            snapshot();                                        // 导入后同步落一次盘
        } catch (IllegalArgumentException e) {
            throw e;                                          // 校验失败要能传到 UI，别静默成功
        } catch (Throwable ignored) { }
        return restored;
    }

    /** 导入白名单：只接受自己写过的键，防止外来 JSON 污染或写入超长键 */
    private static boolean isAllowedKey(String k) {
        if (k.matches("s_\\d{1,2}_\\d{1,2}") || k.matches("n_\\d{1,2}_\\d{1,2}")) return true;
        switch (k) {
            case "lastUnit": case "lastIndex": case "streak": case "lastDay":
            case "countToday": case "countDay":
                return true;
            default:
                return false;
        }
    }

    public JSONObject summaryObj() {
        JSONObject o = new JSONObject();
        try {
            o.put("总星星", totalStars());
            o.put("已完成句子", doneSentences() + "/" + allSentences());
            o.put("连续天数", streak());
            o.put("累计练习", practices());
        } catch (Exception ignored) { }
        return o;
    }

    public String summary() {
        return "⭐" + totalStars() + " · " + doneSentences() + "/" + allSentences()
                + " 句 · 🔥" + streak() + " 天";
    }

    private static String key(int unit, int index) { return "s_" + unit + "_" + index; }

    private static String readText(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        byte[] b = new byte[(int) f.length()];
        int off = 0, n;
        while (off < b.length && (n = in.read(b, off, b.length - off)) > 0) off += n;
        in.close();
        return new String(b, 0, Math.max(0, off), "UTF-8");
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static String dayOffset(int d) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date(System.currentTimeMillis() + d * 86400000L));
    }
}
