package com.talkid.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 某个学段的条目列表：全部 / 词 / 句 / 文 四个筛子 */
public class KnowledgeListActivity extends Activity {

    private String grade, type = "all";
    private KnowledgeStore ks;
    private LinearLayout list;
    private TextView counter;
    private TextView[] chips = new TextView[4];
    private static final String[] TYPES = {"all", "word", "sentence", "text"};
    private static final String[] LABELS = {"全部", "单词", "句子", "短文"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        grade = getIntent().getStringExtra("grade");
        if (grade == null) grade = "grade3";
        type = getIntent().getStringExtra("type");
        if (type == null) type = "all";
        ks = new KnowledgeStore(this);

        getWindow().setStatusBarColor(0xFFFFFFFF);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF6F8FC);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 4));
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(30);
        back.setTextColor(0xFF16233A);
        back.setPadding(0, 0, Ui.dp(this, 8), 0);
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText(Knowledge.gradeName(grade));
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFF16233A);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        counter = new TextView(this);
        counter.setTextSize(12);
        counter.setTextColor(0xFF7C8AA0);
        bar.addView(counter);
        root.addView(bar);

        // 筛选条
        LinearLayout filter = new LinearLayout(this);
        filter.setOrientation(LinearLayout.HORIZONTAL);
        filter.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        for (int i = 0; i < TYPES.length; i++) {
            final String t = TYPES[i];
            TextView chip = new TextView(this);
            chip.setText(LABELS[i]);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
            chip.setClickable(true);
            chip.setOnClickListener(v -> { type = t; render(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.rightMargin = Ui.dp(this, i == TYPES.length - 1 ? 0 : 8);
            filter.addView(chip, lp);
            chips[i] = chip;
        }
        root.addView(filter);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 24));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(root);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        render();   // 从详情页收藏/取消收藏返回后，列表与顶部计数要跟着变
    }

    private void render() {
        for (int i = 0; i < chips.length; i++) {
            boolean on = TYPES[i].equals(type);
            chips[i].setTextColor(on ? 0xFFFFFFFF : 0xFF3D7BF7);
            chips[i].setBackground(Ui.round(on ? 0xFF4C8DFF : 0xF0F3F8, 12, this, 0));
            chips[i].setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }

        Knowledge.Group g = Knowledge.group(this, grade);
        List<Knowledge.Item> items = g == null ? null : g.byType(type);
        int favN = 0;
        if (items != null) {
            for (Knowledge.Item it : items) if (ks.isFav(it.id)) favN++;
            counter.setText(items.size() + " 条 · 收藏 " + favN);
        }

        list.removeAllViews();
        if (items == null || items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("这一栏还没有内容\n（在 assets/knowledge/" + grade + "/ 里补对应的 json 就会自动出现）");
            empty.setTextSize(13);
            empty.setTextColor(0xFF97A3B4);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 40), 0, 0);
            list.addView(empty);
            return;
        }

        for (final Knowledge.Item it : items) {
            LinearLayout row = Cards.row(this, it, ks, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(KnowledgeListActivity.this, KnowledgeDetailActivity.class);
                    i.putExtra("grade", grade);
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
}
