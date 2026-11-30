package com.talkid.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** 主页：6 个主题单元、总星星、连续练习天数 */
public class MainActivity extends Activity {

    private Store store;
    private LinearLayout list;
    private TextView starChip, streakChip, todayText, resumeBtn, updateBtn;
    private Updater updater;
    private Updater.Release pending;
    private static final int REQ_EXPORT = 1001;
    private static final int REQ_IMPORT = 1002;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        CrashLog.install(this);
        getWindow().setStatusBarColor(0xFFFFFFFF);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF6F8FC);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 20), Ui.dp(this, 24));
        sv.addView(body);

        // 标题
        TextView title = new TextView(this);
        title.setText("开口说英语");
        title.setTextSize(30);
        title.setTextColor(0xFF16233A);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        body.addView(title);

        TextView sub = new TextView(this);
        sub.setText("小学口语 三到六年级 · 22 个主题 176 句 · 点一下麦克风跟着说");
        sub.setTextSize(14);
        sub.setTextColor(0xFF6B7A90);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 16));
        body.addView(sub);

        // 知识库 / 收藏 入口
        LinearLayout entries = new LinearLayout(this);
        entries.setOrientation(LinearLayout.HORIZONTAL);
        TextView kEntry = Cards.smallBtn(this, "📖 知识库 · 小学到六级");
        kEntry.setTextSize(14);
        kEntry.setGravity(Gravity.CENTER);
        kEntry.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        kEntry.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, KnowledgeActivity.class)));
        entries.addView(kEntry, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView fEntry = Cards.smallBtn(this, "⭐ 我的收藏");
        fEntry.setTextSize(14);
        fEntry.setGravity(Gravity.CENTER);
        fEntry.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        fEntry.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, FavoritesActivity.class)));
        LinearLayout.LayoutParams fep = new LinearLayout.LayoutParams(0, -2, 1f);
        fep.leftMargin = Ui.dp(this, 10);
        entries.addView(fEntry, fep);

        LinearLayout.LayoutParams enp = new LinearLayout.LayoutParams(-1, -2);
        enp.bottomMargin = Ui.dp(this, 6);
        body.addView(entries, enp);

        // 数据条
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        starChip = chip("⭐ 0 星", 0xFFFFF4D6, 0xFFB27B00);
        streakChip = chip("🔥 0 天", 0xFFFFE9E4, 0xFFC0392B);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1f);
        cp.rightMargin = Ui.dp(this, 10);
        chips.addView(starChip, cp);
        chips.addView(streakChip, new LinearLayout.LayoutParams(0, -2, 1f));
        body.addView(chips);

        todayText = new TextView(this);
        todayText.setTextSize(13);
        todayText.setTextColor(0xFF6B7A90);
        todayText.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
        body.addView(todayText);

        resumeBtn = new TextView(this);
        resumeBtn.setTextSize(14);
        resumeBtn.setTextColor(0xFFFFFFFF);
        resumeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resumeBtn.setGravity(Gravity.CENTER);
        resumeBtn.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        resumeBtn.setBackground(Ui.round(0xFF4C8DFF, 14, this, 0));
        resumeBtn.setVisibility(View.GONE);
        resumeBtn.setOnClickListener(v -> {
            if (store.hasLast()) {
                Intent it = new Intent(MainActivity.this, PracticeActivity.class);
                it.putExtra("unit", store.lastUnit());
                it.putExtra("sentence", store.lastIndex());
                startActivity(it);
            }
        });
        LinearLayout.LayoutParams rsp = new LinearLayout.LayoutParams(-1, -2);
        rsp.topMargin = Ui.dp(this, 6);
        rsp.bottomMargin = Ui.dp(this, 4);
        body.addView(resumeBtn, rsp);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);

        LinearLayout backup = new LinearLayout(this);
        backup.setOrientation(LinearLayout.HORIZONTAL);
        backup.setGravity(Gravity.CENTER);
        backup.setPadding(0, Ui.dp(this, 14), 0, 0);
        body.addView(backup);

        TextView exportBtn = smallBtn("⬇️ 导出进度");
        exportBtn.setOnClickListener(v -> {
            Intent it = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("application/json");
            it.putExtra(Intent.EXTRA_TITLE, "开口说英语-进度.json");
            try { startActivityForResult(it, REQ_EXPORT); }
            catch (Exception e) { Toast.makeText(this, "这台设备不支持选择保存位置", Toast.LENGTH_SHORT).show(); }
        });
        backup.addView(exportBtn);

        TextView importBtn = smallBtn("⬆️ 导入进度");
        importBtn.setOnClickListener(v -> {
            Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("*/*");
            try { startActivityForResult(it, REQ_IMPORT); }
            catch (Exception e) { Toast.makeText(this, "这台设备不支持选择文件", Toast.LENGTH_SHORT).show(); }
        });
        LinearLayout.LayoutParams imp = new LinearLayout.LayoutParams(-2, -2);
        imp.leftMargin = Ui.dp(this, 12);
        backup.addView(importBtn, imp);

        LinearLayout updateRow = new LinearLayout(this);
        updateRow.setOrientation(LinearLayout.HORIZONTAL);
        updateRow.setGravity(Gravity.CENTER);
        updateRow.setPadding(0, Ui.dp(this, 16), 0, 0);
        body.addView(updateRow);

        updateBtn = smallBtn("🔄 检查更新 · v" + Updater.currentName(this));
        updateBtn.setOnClickListener(v -> {
            if (pending != null && pending.code > Updater.currentCode(this)) {
                updater.promptNewVersion(this, pending);
            } else {
                manualCheckUpdate();
            }
        });
        updateRow.addView(updateBtn);

        TextView foot = new TextView(this);
        foot.setText("建议每天 5 句，读完会亮星星 ✨\n先听示范，再点麦克风跟读，读不准也没关系，多试两次就好。");
        foot.setTextSize(12);
        foot.setTextColor(0xFF97A3B4);
        foot.setPadding(0, Ui.dp(this, 18), 0, 0);
        foot.setLineSpacing(Ui.dp(this, 3), 1f);
        body.addView(foot);

        root.addView(sv, new LinearLayout.LayoutParams(-1, -1));
        setContentView(root);
        render();

        updater = new Updater(this);
        if (updater.shouldAutoCheck()) autoCheckUpdate();
    }

    // ---------------- 在线升级 ----------------

    private void autoCheckUpdate() {
        updater.check(new Updater.CheckCb() {
            @Override public void onNewer(Updater.Release r) {
                pending = r;
                if (r.name.equals(updater.skippedTag())) return;   // 用户说过以后再说
                if (updateBtn != null) updateBtn.setText("🔔 有新版本 " + r.name + " · 点这里");
            }
            @Override public void onLatest() { }
            @Override public void onError(String msg) { }          // 自动检查失败不打扰
        });
    }

    private void manualCheckUpdate() {
        updateBtn.setText("检查中…");
        updateBtn.setEnabled(false);
        updater.check(new Updater.CheckCb() {
            @Override public void onNewer(Updater.Release r) {
                updater.markChecked();
                updateBtn.setText("🔄 检查更新 · v" + Updater.currentName(MainActivity.this));
                updateBtn.setEnabled(true);
                updater.promptNewVersion(MainActivity.this, r);
            }
            @Override public void onLatest() {
                updater.markChecked();
                updateBtn.setText("🔄 检查更新 · v" + Updater.currentName(MainActivity.this));
                updateBtn.setEnabled(true);
                Toast.makeText(MainActivity.this, "已经是最新版本 v" + Updater.currentName(MainActivity.this), Toast.LENGTH_SHORT).show();
            }
            @Override public void onError(String msg) {
                updateBtn.setText("🔄 检查更新 · v" + Updater.currentName(MainActivity.this));
                updateBtn.setEnabled(true);
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private TextView chip(String text, int bg, int fg) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(fg);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        t.setBackground(Ui.round(bg, 14, this, 0));
        return t;
    }

    private void render() {
        starChip.setText("⭐ " + store.totalStars() + " 星");
        streakChip.setText("🔥 " + store.streak() + " 天");
        todayText.setText("今天 " + store.todayCount() + " 句 · 累计 " + store.practices()
                + " 次 · 已完成 " + store.doneSentences() + "/" + store.allSentences());

        if (store.hasLast()) {
            resumeBtn.setVisibility(View.VISIBLE);
            resumeBtn.setText("▶ 继续上次：" + store.lastLabel());
        } else {
            resumeBtn.setVisibility(View.GONE);
        }

        list.removeAllViews();
        List<Content.Unit> units = Content.units();
        String curGrade = null;
        for (int i = 0; i < units.size(); i++) {
            final int idx = i;
            final Content.Unit u = units.get(i);

            if (curGrade == null || !curGrade.equals(u.grade)) {
                curGrade = u.grade;
                int cnt = 0, n = 0;
                for (Content.Unit x : units) {
                    if (x.grade.equals(curGrade)) { n++; cnt += x.sentences.size(); }
                }
                TextView gh = new TextView(this);
                gh.setText(curGrade + "   " + n + " 个主题 · " + cnt + " 句");
                gh.setTextSize(15);
                gh.setTypeface(Typeface.DEFAULT_BOLD);
                gh.setTextColor(0xFF33445C);
                gh.setPadding(Ui.dp(this, 4), Ui.dp(this, curGrade.equals(units.get(0).grade) ? 6 : 18), 0, Ui.dp(this, 8));
                list.addView(gh);
            }
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
            card.setBackground(Ui.round(0xFFFFFFFF, 20, this, 0x14000000));
            card.setElevation(Ui.dp(this, 2));

            TextView emoji = new TextView(this);
            emoji.setText(u.emoji);
            emoji.setTextSize(28);
            emoji.setGravity(Gravity.CENTER);
            emoji.setBackground(Ui.round(Ui.alpha(u.color, 36), 16, this, 0));
            LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56));
            ep.rightMargin = Ui.dp(this, 14);
            card.addView(emoji, ep);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(u.title + "  " + u.en);
            name.setTextSize(18);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextColor(0xFF16233A);
            col.addView(name);

            int done = store.unitDone(idx);
            int total = u.sentences.size();
            TextView meta = new TextView(this);
            meta.setText(done + "/" + total + " 句 · " + starsText(idx));
            meta.setTextSize(12);
            meta.setTextColor(0xFF7C8AA0);
            meta.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 8));
            col.addView(meta);

            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(total);
            pb.setProgress(done);
            pb.setProgressTintList(android.content.res.ColorStateList.valueOf(u.color));
            pb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFE8EDF5));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 6));
            col.addView(pb, pp);

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
            card.addView(col, clp);

            TextView arrow = new TextView(this);
            arrow.setText("›");
            arrow.setTextSize(26);
            arrow.setTextColor(0xFFB6C0CE);
            arrow.setPadding(Ui.dp(this, 8), 0, 0, 0);
            card.addView(arrow);

            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(MainActivity.this, PracticeActivity.class);
                    it.putExtra("unit", idx);
                    startActivity(it);
                }
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(this, 12);
            list.addView(card, lp);
        }
    }

    private TextView smallBtn(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13);
        t.setTextColor(0xFF3D7BF7);
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        t.setBackground(Ui.round(0xF0F3F8, 12, this, 0));
        return t;
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        android.net.Uri uri = data.getData();
        if (req == REQ_EXPORT) {
            try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                out.write(store.exportText().getBytes("UTF-8"));
                out.flush();
                Toast.makeText(this, "进度已导出：" + store.summary(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "导出失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } else if (req == REQ_IMPORT) {
            try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > 1024 * 1024) throw new IllegalArgumentException("文件超过 1MB，可能选错了");
                }
                int restored = store.importText(new String(bo.toByteArray(), "UTF-8"));
                render();
                Toast.makeText(this, "已导入：恢复 " + restored + " 句星级 · 累计练习 " + store.practices() + " 次", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "导入失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String starsText(int unit) {
        int got = 0, max = 0;
        for (int i = 0; i < Content.units().get(unit).sentences.size(); i++) {
            got += store.stars(unit, i);
            max += 3;
        }
        return "⭐ " + got + "/" + max;
    }
}
