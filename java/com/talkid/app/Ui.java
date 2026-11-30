package com.talkid.app;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

/** 小工具：dp、圆角背景 */
public class Ui {
    public static int dp(android.content.Context c, int v) {
        return (int) (c.getResources().getDisplayMetrics().density * v);
    }

    public static GradientDrawable round(int color, int radiusDp, android.content.Context c, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        if (strokeColor != 0) g.setStroke(dp(c, 1), strokeColor);
        return g;
    }

    public static int alpha(int color, int a) {
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }
}
