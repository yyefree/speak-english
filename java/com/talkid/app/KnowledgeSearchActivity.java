package com.talkid.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 跨全部学段搜索：英文单词 / 中文释义都是本地内存检索，不联网 */
public class KnowledgeSearchActivity extends Activity {

    private KnowledgeStore ks;
    private LinearLayout list;
    private TextView hint;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        ks = new KnowledgeStore(this);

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
        title.setText("搜索知识库");
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFF16233A);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(bar);

        EditText input = new EditText(this);
        input.setHint("输入英文或中文，例如 apple / 苹果 / ability");
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        input.setBackground(Ui.round(0xFFFFFFFF, 14, this, 0x14000000));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.leftMargin = Ui.dp(this, 16);
        ip.rightMargin = Ui.dp(this, 16);
        ip.topMargin = Ui.dp(this, 6);
        root.addView(input, ip);

        hint = new TextView(this);
        hint.setTextSize(12);
        hint.setTextColor(0xFF97A3B4);
        hint.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 6));
        root.addView(hint);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 24));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(root);

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                search(s.toString());
            }
        });
        hint.setText("全部学段共 " + Knowledge.totalCount(this) + " 条，边打边搜");
    }

    private void search(String kw) {
        list.removeAllViews();
        String k = kw == null ? "" : kw.trim();
        if (k.isEmpty()) {
            hint.setText("全部学段共 " + Knowledge.totalCount(this) + " 条，边打边搜");
            return;
        }
        List<Knowledge.Item> res = Knowledge.search(this, k);
        hint.setText("找到 " + res.size() + " 条（最多显示 60 条）");
        int shown = 0;
        for (final Knowledge.Item it : res) {
            if (shown++ >= 60) break;
            LinearLayout row = Cards.row(this, it, ks, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(KnowledgeSearchActivity.this, KnowledgeDetailActivity.class);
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
}
