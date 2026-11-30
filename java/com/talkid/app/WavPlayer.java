package com.talkid.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * 用 AudioTrack 直接播 PCM（WAV），不依赖 MediaPlayer 解码器，兼容性最好。
 * WAV 打包在 assets/wav，首次播放拷到 cacheDir。
 */
public class WavPlayer {

    public interface Listener {
        void onLevel(float level);   // 0~1，用于波形
        void onDone();
        void onError(String msg);
    }

    private static final int RATE = 16000;

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private AudioTrack track;
    private Thread thread;
    private volatile boolean running = false;

    public WavPlayer(Context c) { this.ctx = c.getApplicationContext(); }

    public boolean play(String assetName, final Listener l) {
        stop();
        try {
            File f = ensureFile(assetName);
            final byte[] pcm = readWavData(f);
            if (pcm == null || pcm.length < 100) return false;
            int bufSize = Math.max(AudioTrack.getMinBufferSize(RATE,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT), RATE / 2);
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();
            track = new AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(bufSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
            track.play();
            running = true;
            thread = new Thread(new Runnable() {
                @Override public void run() {
                    int pos = 0;
                    int chunk = 640; // 40ms
                    while (running && pos < pcm.length) {
                        int n = Math.min(chunk, pcm.length - pos);
                        byte[] piece = new byte[n];
                        System.arraycopy(pcm, pos, piece, 0, n);
                        try {
                            track.write(piece, 0, n);
                        } catch (Exception e) {
                            break;
                        }
                        // 计算 RMS 做波形
                        double sum = 0;
                        int samples = 0;
                        for (int i = 0; i + 1 < n; i += 2) {
                            short s = (short) ((piece[i] & 0xFF) | (piece[i + 1] << 8));
                            sum += s * s;
                            samples++;
                        }
                        if (samples > 0) {
                            final float lvl = (float) Math.min(1.0, Math.sqrt(sum / samples) / 6000.0);
                            ui.post(new Runnable() { @Override public void run() { if (running) l.onLevel(lvl); } });
                        }
                        pos += n;
                    }
                    if (running) {
                        ui.post(new Runnable() { @Override public void run() { if (running) { stop(); l.onDone(); } } });
                    }
                }
            }, "wav-play");
            thread.start();
            return true;
        } catch (Throwable e) {
            stop();
            l.onError(e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }

    public boolean isPlaying() { return running; }

    public void stop() {
        running = false;
        try { if (thread != null) thread.join(200); } catch (Exception ignored) { }
        thread = null;
        try {
            if (track != null) {
                track.pause();
                track.flush();
                track.release();
            }
        } catch (Exception ignored) { }
        track = null;
    }

    /** assets/wav/xxx.wav → cacheDir/xxx.wav */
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

    /** 读 WAV 里的 PCM 数据段（跳过 44 字节或按 chunk 解析） */
    private byte[] readWavData(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        byte[] head = new byte[64];
        in.read(head);
        int dataStart = -1, dataLen = -1;
        for (int i = 0; i + 8 < head.length; i++) {
            if (head[i] == 'd' && head[i + 1] == 'a' && head[i + 2] == 't' && head[i + 3] == 'a') {
                dataStart = i + 8;
                dataLen = (int) (head[i + 4] + (head[i + 5] << 8) + (head[i + 6] << 16) + ((long) head[i + 7] << 24));
                break;
            }
        }
        if (dataStart < 0) { dataStart = 44; dataLen = (int) f.length() - 44; }
        if (dataLen <= 0 || dataLen > f.length()) dataLen = (int) f.length() - dataStart;
        byte[] pcm = new byte[dataLen];
        int off = 0, got;
        byte[] buf = new byte[8192];
        while (off < dataLen && (got = in.read(buf, 0, Math.min(buf.length, dataLen - off))) > 0) {
            System.arraycopy(buf, 0, pcm, off, got);
            off += got;
        }
        in.close();
        return pcm;
    }
}
