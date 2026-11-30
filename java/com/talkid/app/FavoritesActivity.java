package com.talkid.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 我的收藏：只看收藏过的条目，支持清空 / 导出 / 导入（纯本地） */
public class FavoritesActivity extends Activity {

    private KnowledgeStore ks;
    private LinearLayout list;
    private TextView header;
    private static final int REQ_EXPORT = 3001;
    private static final int REQ_IMPORT = 3002;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        ks = new KnowledgeStore(this);
        getWindow().setStatusBarColor(0xFFFFFFFF);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF6F8FC);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 6));
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(30);
        back.setTextColor(0xFF16233A);
        back.setPadding(0, 0, Ui.dp(this, 8), 0);
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText("我的收藏");
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFF16233A);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(bar);

        header = new TextView(this);
        header.setTextSize(12);
        header.setTextColor(0xFF7C8AA0);
        header.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 8));
        root.addView(header);

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 10));

        TextView clear = Cards.smallBtn(this, "🗑 清空");
        clear.setOnClickListener(v -> confirmClear());
        tools.addView(clear);

        TextView export = Cards.smallBtn(this, "⬇️ 导出清单");
        export.setOnClickListener(v -> exportFav());
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-2, -2);
        ep.leftMargin = Ui.dp(this, 10);
        tools.addView(export, ep);

        TextView imp = Cards.smallBtn(this, "⬆️ 导入清单");
        imp.setOnClickListener(v -> importFav());
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-2, -2);
        ip.leftMargin = Ui.dp(this, 10);
        tools.addView(imp, ip);
        root.addView(tools);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 24));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(root);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        Set<String> ids = ks.favIds();
        List<Knowledge.Item> items = new ArrayList<>();
        for (String id : ids) {
            Knowledge.Item it = Knowledge.find(this, id);
            if (it != null) items.add(it);   // 题库里删掉的条目自动跳过
        }
        header.setText("收藏 " + items.size() + " 条"
                + (ids.size() > items.size() ? "（有 " + (ids.size() - items.size()) + " 条已不在题库里，已跳过）" : "")
                + " · 累计 " + ks.totalStars() + " 星");

        list.removeAllViews();
        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("还没有收藏\n去知识库里点右边的 ☆ 就会出现在这里");
            empty.setTextSize(13);
            empty.setTextColor(0xFF97A3B4);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 50), 0, 0);
            empty.setLineSpacing(Ui.dp(this, 4), 1f);
            list.addView(empty);
            return;
        }
        for (final Knowledge.Item it : items) {
            LinearLayout row = Cards.row(this, it, ks, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(FavoritesActivity.this, KnowledgeDetailActivity.class);
                    i.putExtra("grade", it.grade);
                    i.putExtra("type", it.type);
                    i.putExtra("id", it.id);
                    startActivity(i);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(this, 8);
            list.addView(row, lp);
        }
    }

    private void confirmClear() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("清空收藏？")
                .setMessage("只会清掉收藏标记，已经练到的星级会保留。")
                .setPositiveButton("清空", (d, w) -> { ks.clearFav(); render(); })
                .setNegativeButton("取消", null)
                .show();
    }

    private void exportFav() {
        Intent it = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("text/plain");
        it.putExtra(Intent.EXTRA_TITLE, "知识库收藏清单.txt");
        try { startActivityForResult(it, REQ_EXPORT); }
        catch (Exception e) { Toast.makeText(this, "这台设备不支持选择保存位置", Toast.LENGTH_SHORT).show(); }
    }

    private void importFav() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("*/*");
        try { startActivityForResult(it, REQ_IMPORT); }
        catch (Exception e) { Toast.makeText(this, "这台设备不支持选择文件", Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (req == REQ_EXPORT) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                out.write(ks.exportFav().getBytes("UTF-8"));
                Toast.makeText(this, "已导出 " + ks.favCount() + " 条收藏", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "导出失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } else if (req == REQ_IMPORT) {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > 512 * 1024) throw new IllegalArgumentException("文件超过 512KB，可能选错了");
                }
                int count = ks.importFav(new String(bo.toByteArray(), "UTF-8"));
                render();
                Toast.makeText(this, "导入完成：现有 " + count + " 条收藏", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "导入失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }
}
