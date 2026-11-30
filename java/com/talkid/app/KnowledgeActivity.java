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

/** 知识库首页：12 个学段 + 全局搜索 + 我的收藏 */
public class KnowledgeActivity extends Activity {

    private LinearLayout list;
    private TextView sub;
    private boolean built = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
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
        body.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 24));
        sv.addView(body);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(30);
        back.setTextColor(0xFF16233A);
        back.setGravity(Gravity.CENTER);
        back.setPadding(0, 0, Ui.dp(this, 10), 0);
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText("知识库");
        title.setTextSize(24);
        title.setTextColor(0xFF16233A);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        body.addView(bar);

        sub = new TextView(this);
        sub.setTextSize(13);
        sub.setTextColor(0xFF6B7A90);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 14));
        body.addView(sub);

        LinearLayout fav = Cards.card(this, "⭐ 我的收藏", "收藏的单词 / 句子 / 短文，可导出备份", "›");
        fav.setOnClickListener(v -> startActivity(new Intent(this, FavoritesActivity.class)));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.bottomMargin = Ui.dp(this, 10);
        body.addView(fav, fp);

        TextView search = new TextView(this);
        search.setText("🔍 搜索英文或中文释义（全部学段）");
        search.setTextSize(14);
        search.setTextColor(0xFF97A3B4);
        search.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        search.setBackground(Ui.round(0xFFFFFFFF, 16, this, 0x14000000));
        search.setOnClickListener(v -> startActivity(new Intent(this, KnowledgeSearchActivity.class)));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.bottomMargin = Ui.dp(this, 18);
        body.addView(search, sp);

        TextView head = new TextView(this);
        head.setText("选择学段");
        head.setTextSize(15);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(0xFF33445C);
        head.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 8));
        body.addView(head);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);

        root.addView(sv, new LinearLayout.LayoutParams(-1, -1));
        setContentView(root);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        KnowledgeStore ks = new KnowledgeStore(this);
        sub.setText("小学三到六年级 → 初中 → 高中 → 四六级 · 共 "
                + Knowledge.totalCount(this) + " 条 · 收藏 " + ks.favCount()
                + " 条 · 累计 " + ks.totalStars() + " 星");

        if (built) return;
        built = true;
        List<Knowledge.Group> groups = Knowledge.groups(this);
        for (final Knowledge.Group g : groups) {
            LinearLayout card = Cards.card(this, g.name,
                    g.words.size() + " 词 · " + g.sentences.size() + " 句 · " + g.texts.size() + " 文", "›");
            card.setOnClickListener(v -> {
                Intent it = new Intent(this, KnowledgeListActivity.class);
                it.putExtra("grade", g.key);
                startActivity(it);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(this, 10);
            list.addView(card, lp);
        }
    }
}
