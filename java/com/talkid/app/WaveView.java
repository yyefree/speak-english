package com.talkid.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/** 简单波形视图：把最近的音量值画成对称竖条，录音/播放时滚动 */
public class WaveView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] hist = new float[48];
    private int head = 0;
    private int color = 0xFF4C8DFF;
    private boolean active = false;
    private float idlePhase = 0f;

    public WaveView(Context c) {
        super(c);
        paint.setColor(color);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setColor(int c) { color = c; paint.setColor(c); invalidate(); }

    public void setActive(boolean a) {
        active = a;
        if (!a) {
            for (int i = 0; i < hist.length; i++) hist[i] = 0f;
        }
        invalidate();
    }

    /** 推入一个新音量值（0~1） */
    public void push(float level) {
        hist[head] = Math.max(0.02f, Math.min(1f, level));
        head = (head + 1) % hist.length;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        if (!active) {
            paint.setColor(0xFFDCE4F0);
            canvas.drawRect(0, h / 2f - 1.5f, w, h / 2f + 1.5f, paint);
            return;
        }
        int n = hist.length;
        float gap = w / (float) n;
        float barW = Math.max(2f, gap * 0.45f);
        float mid = h / 2f;
        for (int i = 0; i < n; i++) {
            float v = hist[(head + i) % n];
            if (v < 0.05f) v = 0.05f;
            float len = Math.max(2f, v * (h - 6));
            float x = i * gap + gap / 2f;
            paint.setColor(color);
            canvas.drawRoundRect(x - barW / 2f, mid - len / 2f, x + barW / 2f, mid + len / 2f,
                    barW / 2f, barW / 2f, paint);
        }
    }
}
