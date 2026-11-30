package com.talkid.app;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 离线英语识别（Vosk / Kaldi）。模型打包在 assets/vosk-model.zip，首次启动解包到私有目录。
 * 参考开源项目 alphacep/vosk-android-demo 的用法：Model + Recognizer + AudioRecord 流式喂数据。
 */
public class VoskASR {

    public interface Listener {
        void onReady();
        void onLoadFail(String msg);
        void onPartial(String text);
        void onFinal(String text);
        void onError(String msg);
        void onLevel(float level);   // 0~1 音量，用来做麦克风呼吸动画
    }

    private static final int SAMPLE_RATE = 16000;

    private final Context ctx;
    private final Listener listener;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private Model model;
    private Recognizer recognizer;
    private AudioRecord recorder;
    private Thread thread;
    private final AtomicBoolean recording = new AtomicBoolean(false);
    private final AtomicBoolean loading = new AtomicBoolean(false);
    private volatile String lastText = "";
    /** 一句话经常被 Vosk 切成好几段 final，必须累加，否则后面的段会覆盖前面的词 */
    private final StringBuilder acc = new StringBuilder();
    private int recRate = SAMPLE_RATE;
    private String lastOpenErr = "";
    private long lastLevelAt = 0;

    public VoskASR(Context ctx, Listener l) {
        this.ctx = ctx.getApplicationContext();
        this.listener = l;
    }

    public boolean isReady() { return model != null; }
    public String openInfo() { return lastOpenErr; }
    public boolean isLoading() { return loading.get(); }

    public void init() {
        if (model != null || loading.get()) return;
        // 32 位 x86 版 libvosk 处理无声音频时会 native 崩溃，直接降级，避免整机闪退
        String abi0 = android.os.Build.SUPPORTED_ABIS.length > 0
                ? android.os.Build.SUPPORTED_ABIS[0] : "";
        if (abi0.equals("x86")) {
            listener.onLoadFail("32 位 x86 模拟器不支持离线识别，改用打字模式");
            return;
        }
        loading.set(true);
        new Thread(new Runnable() {
            @Override public void run() {
                String err = null;
                try {
                    File dir = ensureModel();
                    model = new Model(dir.getAbsolutePath());
                } catch (Throwable e) {
                    err = e.getClass().getSimpleName() + ": " + e.getMessage();
                }
                loading.set(false);
                final String ferr = err;
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (ferr == null) listener.onReady();
                        else listener.onLoadFail(ferr);
                    }
                });
            }
        }, "vosk-init").start();
    }

    /** 解压 assets/vosk-model.zip 到 files/model，返回模型根目录 */
    private File ensureModel() throws Exception {
        File root = new File(ctx.getFilesDir(), "model");
        File marker = new File(root, ".ok");
        if (marker.exists()) {
            File[] kids = root.listFiles();
            if (kids != null) for (File k : kids) if (k.isDirectory()) return k;
        }
        File tmpZip = copyAsset();
        root.mkdirs();
        ZipFile zip = new ZipFile(tmpZip);
        Enumeration<? extends ZipEntry> en = zip.entries();
        while (en.hasMoreElements()) {
            ZipEntry e = en.nextElement();
            File out = new File(root, e.getName());
            // 防 zip-slip：条目路径必须落在模型目录内
            if (!out.getCanonicalPath().startsWith(root.getCanonicalPath() + File.separator)) {
                throw new IllegalArgumentException("非法压缩条目：" + e.getName());
            }
            if (e.isDirectory()) { out.mkdirs(); continue; }
            out.getParentFile().mkdirs();
            InputStream in = zip.getInputStream(e);
            FileOutputStream fo = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
            fo.close();
            in.close();
        }
        zip.close();
        tmpZip.delete();
        new File(root, ".ok").createNewFile();
        for (File k : root.listFiles()) if (k.isDirectory()) return k;
        throw new IllegalStateException("模型解包后找不到目录");
    }

    private File copyAsset() throws Exception {
        File tmp = new File(ctx.getFilesDir(), "vosk-model.zip");
        if (tmp.exists() && tmp.length() > 1024 * 1024) return tmp;
        InputStream in = ctx.getAssets().open("vosk-model.zip");
        FileOutputStream out = new FileOutputStream(tmp);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.close();
        in.close();
        return tmp;
    }

    public void start() { start(null); }

    /** target 预留参数（不使用 grammar，small 模型不支持 dynamic graph，会 native 崩溃） */
    public void start(String target) {
        if (model == null || recording.get()) return;
        try {
            recognizer = new Recognizer(model, SAMPLE_RATE);
            acc.setLength(0);
            lastText = "";
            if (recognizer == null) {
                listener.onError("识别器创建失败");
                return;
            }
            recorder = openRecorder();
            if (recorder == null) {
                // 九种组合已经在 openRecorder 里逐个试过；这里不再 sleep 重试（会卡 UI 线程）
                safeRelease();
                listener.onError("麦克风打不开：" + lastOpenErr);
                return;
            }
            recording.set(true);
            recorder.startRecording();
            thread = new Thread(new Runnable() {
                @Override public void run() { loop(); }
            }, "vosk-record");
            thread.start();
        } catch (Throwable e) {
            safeRelease();
            listener.onError(e.getClass().getSimpleName() + "：" + e.getMessage());
        }
    }

    /**
     * 多组合尝试打开麦克风：不同机型支持的采样率/录音源差别很大，
     * 16k 打不开就退 48k/44.1k，识别前再重采样回 16k。
     */
    private AudioRecord openRecorder() {
        lastOpenErr = "";
        int[] rates = {16000, 48000, 44100};
        int[] sources = {
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                MediaRecorder.AudioSource.MIC,
                MediaRecorder.AudioSource.DEFAULT
        };
        for (int rate : rates) {
            for (int srcVal : sources) {
                int min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT);
                if (min <= 0) {
                    lastOpenErr += rate + "/" + srcName(srcVal) + " 不支持该采样率；";
                    continue;
                }
                int buf = min * 2;
                AudioRecord r = null;
                try {
                    r = new AudioRecord(srcVal, rate, AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT, buf);
                    if (r.getState() == AudioRecord.STATE_INITIALIZED) {
                        recRate = rate;
                        lastOpenErr += "已用 " + rate + "/" + srcName(srcVal);
                        return r;
                    }
                } catch (Throwable e) {
                    lastOpenErr += rate + "/" + srcName(srcVal) + " 异常(" + e.getClass().getSimpleName() + ")；";
                } finally {
                    if (r != null && r.getState() != AudioRecord.STATE_INITIALIZED) {
                        try { r.release(); } catch (Exception ignored) { }
                        r = null;
                    }
                }
            }
        }
        return null;
    }

    private static String srcName(int s) {
        if (s == MediaRecorder.AudioSource.VOICE_RECOGNITION) return "识别源";
        if (s == MediaRecorder.AudioSource.MIC) return "麦克风";
        return "默认";
    }

    private void loop() {
        final short[] raw = new short[Math.max(160, recRate / 50)];  // 20ms
        String lastPartial = "";
        while (recording.get() && recorder != null) {
            int n;
            try {
                n = recorder.read(raw, 0, raw.length);
            } catch (Throwable e) {
                break;
            }
            if (n <= 0) continue;

            short[] pcm = recRate == SAMPLE_RATE ? copy(raw, n) : resample(raw, n, recRate);

            // 音量（给波形用）
            double sum = 0;
            for (short v : pcm) sum += (double) v * v;
            final float lvl = (float) Math.min(1.0, Math.sqrt(sum / Math.max(1, pcm.length)) / 3000.0);
            long now = System.currentTimeMillis();
            if (now - lastLevelAt >= 50) {          // 20ms 一帧太密，节流到 20fps 左右
                lastLevelAt = now;
                ui.post(new Runnable() { @Override public void run() { listener.onLevel(lvl); } });
            }

            if (recognizer == null) break;
            // 自动增益：声小（孩子离得远）时放大 3 倍
            int peak = 0;
            for (short v : pcm) { int a = Math.abs(v); if (a > peak) peak = a; }
            if (peak > 0 && peak < 6000) {
                for (int i = 0; i < pcm.length; i++) {
                    int g = pcm[i] * 3;
                    pcm[i] = (short) Math.max(-32000, Math.min(32000, g));
                }
            }
            try {
                if (recognizer.acceptWaveForm(pcm, pcm.length)) {
                    String text = textOf(recognizer.getResult());
                    if (!text.isEmpty()) {
                        appendSegment(text);
                        lastPartial = "";
                        final String t = lastText;
                        ui.post(new Runnable() { @Override public void run() { listener.onFinal(t); } });
                    }
                } else {
                    String p = textOfPartial(recognizer.getPartialResult());
                    if (!p.isEmpty() && !p.equals(lastPartial)) {
                        lastPartial = p;
                        lastText = acc.toString() + p;   // 已定稿的段 + 正在说的这段
                        final String t = lastText;
                        ui.post(new Runnable() { @Override public void run() { listener.onPartial(t); } });
                    }
                }
            } catch (Throwable e) {
                break;
            }
        }
    }

    /** 把一段 final 追加进累积文本（去重头尾，避免同一段被重复算两次） */
    private void appendSegment(String seg) {
        String t = seg.trim();
        if (t.isEmpty()) return;
        String cur = acc.toString().trim();
        if (cur.isEmpty()) acc.append(t);
        else if (!cur.equals(t)) acc.append(' ').append(t);
        lastText = acc.toString().trim();
    }

    private static short[] copy(short[] src, int n) {
        short[] out = new short[n];
        System.arraycopy(src, 0, out, 0, n);
        return out;
    }

    /** 线性插值重采样到 16k */
    private static short[] resample(short[] src, int n, int fromRate) {
        int outLen = (int) ((long) n * SAMPLE_RATE / fromRate);
        if (outLen < 1) outLen = 1;
        short[] out = new short[outLen];
        double step = (double) fromRate / SAMPLE_RATE;
        for (int i = 0; i < outLen; i++) {
            double pos = i * step;
            int i0 = (int) pos;
            int i1 = Math.min(n - 1, i0 + 1);
            double frac = pos - i0;
            out[i] = (short) (src[i0] * (1 - frac) + src[i1] * frac);
        }
        return out;
    }

    public String stopAndGetText() {
        if (!recording.get()) return "";
        recording.set(false);
        Thread t = thread;
        if (t != null) {
            try { t.join(2500); } catch (InterruptedException ignored) { }
        }
        // 线程还没退出说明 native 层仍在 acceptWaveForm，此时 close 会 use-after-free
        if (t != null && t.isAlive()) return lastText;   // 还在 native 里，用已累积的
        String text = lastText;
        // x86 版 libvosk 在 getFinalResult 上有 native 断言崩溃（模拟器），该架构直接用最后一次 partial
        boolean skipFinal = false;
        for (String abi : android.os.Build.SUPPORTED_ABIS) {
            if (abi.startsWith("x86")) { skipFinal = true; break; }
        }
        if (!skipFinal && recognizer != null) {
            try {
                String f = textOf(recognizer.getFinalResult());
                if (f != null && !f.isEmpty()) { appendSegment(f); text = lastText; }
            } catch (Exception ignored) { }
        }
        safeRelease();
        lastText = "";
        return text;
    }

    public void cancel() {
        recording.set(false);
        Thread t = thread;
        if (t != null) {
            try { t.join(2500); } catch (InterruptedException ignored) { }
        }
        if (t != null && t.isAlive()) return;   // 线程仍活着时不碰 native 对象
        safeRelease();
        lastText = "";
    }

    /** 退出/重试时彻底释放（含 Model，约 40MB） */
    public void close() {
        cancel();
        Thread t = thread;
        thread = null;
        if (t != null && t.isAlive()) return;
        try { if (model != null) model.close(); } catch (Throwable ignored) { }
        model = null;
    }

    private void safeRelease() {
        try { if (recorder != null) { recorder.stop(); recorder.release(); } } catch (Exception ignored) { }
        recorder = null;
        try { if (recognizer != null) recognizer.close(); } catch (Exception ignored) { }
        recognizer = null;
    }

    private static String textOf(String json) {
        try { return new JSONObject(json).optString("text", "").trim(); } catch (Exception e) { return ""; }
    }

    private static String textOfPartial(String json) {
        try { return new JSONObject(json).optString("partial", "").trim(); } catch (Exception e) { return ""; }
    }
}
