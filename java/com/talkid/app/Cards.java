package com.talkid.app;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 各页面共用的卡片 / 列表行外观（程序化 UI，无 layout xml） */
public class Cards {

    private static final int[] TYPE_COLORS = {0xFF4C8DFF, 0xFFFF9F43, 0xFF28B487};

    /** 标题 + 副标题 + 右侧箭头，返回可点击的整块卡片 */
    public static LinearLayout card(Context c, String title, String meta, String arrow) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(Ui.dp(c, 16), Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14));
        box.setBackground(Ui.round(0xFFFFFFFF, 18, c, 0x14000000));
        box.setElevation(Ui.dp(c, 2));
        box.setClickable(true);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(0xFF16233A);
        col.addView(t);

        if (meta != null && !meta.isEmpty()) {
            TextView m = new TextView(c);
            m.setText(meta);
            m.setTextSize(12);
            m.setTextColor(0xFF7C8AA0);
            m.setPadding(0, Ui.dp(c, 5), 0, 0);
            col.addView(m);
        }
        box.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        if (arrow != null) {
            TextView a = new TextView(c);
            a.setText(arrow);
            a.setTextSize(24);
            a.setTextColor(0xFFB6C0CE);
            box.addView(a);
        }
        return box;
    }

    /** 知识库条目行：类型徽标 + 英文/中文/提示 + 右侧星星收藏 */
    public static LinearLayout row(Context c, final Knowledge.Item item, final KnowledgeStore ks,
                                   final View.OnClickListener onOpen) {
        int color = "word".equals(item.type) ? TYPE_COLORS[0]
                : ("text".equals(item.type) ? TYPE_COLORS[2] : TYPE_COLORS[1]);

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 12), Ui.dp(c, 12));
        box.setBackground(Ui.round(0xFFFFFFFF, 16, c, 0x14000000));

        TextView badge = new TextView(c);
        badge.setText(item.typeLabel());
        badge.setTextSize(12);
        badge.setTextColor(color);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(Ui.alpha(color, 28), 10, c, 0));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Ui.dp(c, 28), Ui.dp(c, 28));
        bp.rightMargin = Ui.dp(c, 10);
        box.addView(badge, bp);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView en = new TextView(c);
        en.setText(item.en);
        en.setTextSize(16);
        en.setTypeface(Typeface.DEFAULT_BOLD);
        en.setTextColor(0xFF16233A);
        col.addView(en);

        TextView cn = new TextView(c);
        String stars = ks.stars(item.id) > 0 ? "   " + starText(ks.stars(item.id)) : "";
        cn.setText(item.cn + stars);
        cn.setTextSize(12);
        cn.setTextColor(0xFF7C8AA0);
        cn.setPadding(0, Ui.dp(c, 4), 0, 0);
        col.addView(cn);

        box.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView fav = new TextView(c);
        fav.setText(ks.isFav(item.id) ? "★" : "☆");
        fav.setTextSize(20);
        fav.setTextColor(ks.isFav(item.id) ? 0xFFFFB300 : 0xFFB6C0CE);
        fav.setPadding(Ui.dp(c, 8), Ui.dp(c, 6), Ui.dp(c, 4), Ui.dp(c, 6));
        fav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean on = ks.toggleFav(item.id);
                fav.setText(on ? "★" : "☆");
                fav.setTextColor(on ? 0xFFFFB300 : 0xFFB6C0CE);
            }
        });
        box.addView(fav);

        box.setOnClickListener(onOpen);
        return box;
    }

    public static String starText(int stars) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) sb.append(i < stars ? "⭐" : "·");
        return sb.toString();
    }

    /** 一行小工具按钮 */
    public static TextView smallBtn(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(13);
        t.setTextColor(0xFF3D7BF7);
        t.setPadding(Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8));
        t.setBackground(Ui.round(0xF0F3F8, 12, c, 0));
        t.setClickable(true);
        return t;
    }
}
