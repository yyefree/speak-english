package com.talkid.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * 播示范音（assets 里的 mp3，32kbps 单声道 16k）：拷到 cacheDir 后用 MediaPlayer 播。
 * 换 mp3 之前是 AudioTrack 直出 16k PCM，体积大 16 倍；mp3 里没有 PCM 可算 RMS，波形用节拍电平示意。
 */
public class WavPlayer {

    public interface Listener {
        void onLevel(float level);   // 0~1，用于波形
        void onDone();
        void onError(String msg);
    }

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private MediaPlayer mp;
    private Runnable ticker;
    private volatile boolean running = false;

    public WavPlayer(Context c) { this.ctx = c.getApplicationContext(); }

    public boolean play(String assetName, final Listener l) {
        stop();
        try {
            final File f = ensureFile(assetName);
            if (f == null || f.length() < 200) return false;
            final MediaPlayer p = new MediaPlayer();
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            p.setDataSource(f.getAbsolutePath());
            p.setOnCompletionListener(x -> {
                if (!running) return;
                stop();
                l.onDone();
            });
            p.setOnErrorListener((x, what, extra) -> {
                stop();
                l.onError("播放失败（" + what + "/" + extra + "）");
                return true;
            });
            p.setOnPreparedListener(x -> {
                if (!running) { try { x.release(); } catch (Exception ignored) { } return; }
                x.start();
                startTicker(l);
            });
            mp = p;
            running = true;
            p.prepareAsync();
            return true;
        } catch (Throwable e) {
            stop();
            l.onError(e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }

    private void startTicker(final Listener l) {
        ticker = new Runnable() {
            final long t0 = System.currentTimeMillis();

            @Override public void run() {
                if (!running) return;
                double t = (System.currentTimeMillis() - t0) / 1000.0;
                float lvl = (float) (0.35 + 0.35 * Math.abs(Math.sin(t * 2.2)) + 0.15 * Math.abs(Math.sin(t * 9.0)));
                l.onLevel(Math.min(1.0f, lvl));
                ui.postDelayed(this, 60);
            }
        };
        ui.post(ticker);
    }

    public boolean isPlaying() { return running; }

    public void stop() {
        running = false;
        if (ticker != null) { ui.removeCallbacks(ticker); ticker = null; }
        MediaPlayer p = mp;
        mp = null;
        if (p != null) {
            try { if (p.isPlaying()) p.stop(); } catch (Exception ignored) { }
            try { p.release(); } catch (Exception ignored) { }
        }
    }

    /** assets/knowledge/xxx.mp3 → cacheDir/xxx.mp3 */
    private File ensureFile(String assetName) throws Exception {
        File f = new File(ctx.getCacheDir(), assetName.replace('/', '_'));
        if (f.exists() && f.length() > 200) return f;
        InputStream in = ctx.getAssets().open(assetName);
        FileOutputStream out = new FileOutputStream(f);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.close();
        in.close();
        return f;
    }
}
