package com.talkid.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;
import android.speech.tts.TextToSpeech;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

/** 跟读页：听示范 → 点麦克风说 → 评分 → 下一句 */
public class PracticeActivity extends Activity {

    private int unit, index;
    private Store store;
    private Content.Sentence sentence;

    private TextView cnText, enText, tipText, heardText, feedbackText, progressText, engineHint;
    private LinearLayout starsRow;
    private ProgressBar pbTop;
    private TextView micBtn;
    private FrameLayout micWrap;
    private Button listenBtn, slowBtn, keyboardBtn, nextBtn;

    private TextToSpeech tts;
    private MediaPlayer localPlayer;
    private WavPlayer wavPlayer;
    private String audioDiag = "未播放";
    private String lastHeard = "";
    private WaveView wave;
    private AssetFileDescriptor localAfd;
    private boolean ttsReady = false;
    private boolean slowMode = false;
    private VoskASR asr;
    private boolean listening = false;
    private boolean asrReady = false;
    private CountDownTimer autoStop;
    private android.media.ToneGenerator tone;

    private static final int REQ_MIC = 8;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        unit = Math.max(0, Math.min(getIntent().getIntExtra("unit", 0), Content.units().size() - 1));
        Content.Unit safeUnit = Content.units().get(unit);
        index = Math.max(0, Math.min(getIntent().getIntExtra("sentence", 0), safeUnit.sentences.size() - 1));
        store = new Store(this);
        CrashLog.install(this);
        store.setLast(unit, index);
        sentence = Content.sentence(unit, index);
        buildUi();
        wavPlayer = new WavPlayer(this);
        initTts();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            initAsr();
        } else {
            engineHint.setText("第一次用需要允许麦克风哦 👆");
            engineHint.setOnClickListener(v -> requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC));
        }
    }

    private void buildUi() {
        getWindow().setStatusBarColor(0xFFFFFFFF);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        FrameLayout shell = new FrameLayout(this);
        shell.setBackgroundColor(0xFFF6F8FC);

        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 18), Ui.dp(this, 12), Ui.dp(this, 18), Ui.dp(this, 20));

        // 顶栏
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(30);
        back.setTextColor(0xFF16233A);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        Content.Unit u = Content.units().get(unit);
        TextView uTitle = new TextView(this);
        uTitle.setText(u.emoji + " " + u.title + " · " + u.grade);
        uTitle.setTextSize(18);
        uTitle.setTypeface(Typeface.DEFAULT_BOLD);
        uTitle.setTextColor(0xFF16233A);
        bar.addView(uTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        progressText = new TextView(this);
        progressText.setText((index + 1) + "/" + u.sentences.size());
        progressText.setTextSize(13);
        progressText.setTextColor(0xFF7C8AA0);
        bar.addView(progressText);

        TextView diag = new TextView(this);
        diag.setText("自检");
        diag.setTextSize(13);
        diag.setTextColor(0xFF3D7BF7);
        diag.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        diag.setOnClickListener(v -> showDiag());
        bar.addView(diag);
        root.addView(bar);

        // 进度条
        pbTop = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        ProgressBar pb = pbTop;
        pb.setMax(u.sentences.size());
        pb.setProgress(index + 1);
        pb.setProgressTintList(android.content.res.ColorStateList.valueOf(u.color));
        pb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFE8EDF5));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 5));
        plp.topMargin = Ui.dp(this, 10);
        root.addView(pb, plp);

        // 句子卡
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 18));
        card.setBackground(Ui.round(0xFFFFFFFF, 24, this, 0x14000000));
        card.setElevation(Ui.dp(this, 2));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = Ui.dp(this, 16);
        root.addView(card, clp);

        cnText = new TextView(this);
        cnText.setText(sentence.cn);
        cnText.setTextSize(14);
        cnText.setTextColor(0xFF8A97AA);
        card.addView(cnText);

        enText = new TextView(this);
        enText.setText(sentence.en);
        enText.setTextSize(27);
        enText.setTypeface(Typeface.DEFAULT_BOLD);
        enText.setTextColor(0xFF16233A);
        enText.setLineSpacing(Ui.dp(this, 4), 1f);
        enText.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 10));
        card.addView(enText);

        tipText = new TextView(this);
        tipText.setText("💡 " + sentence.tip);
        tipText.setTextSize(13);
        tipText.setTextColor(0xFF7C8AA0);
        card.addView(tipText);

        heardText = new TextView(this);
        heardText.setText(" ");
        heardText.setTextSize(13);
        heardText.setTextColor(0xFF4C8DFF);
        heardText.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(heardText);

        // 星星
        starsRow = new LinearLayout(this);
        starsRow.setOrientation(LinearLayout.HORIZONTAL);
        starsRow.setGravity(Gravity.CENTER);
        starsRow.setPadding(0, Ui.dp(this, 16), 0, 0);
        for (int i = 0; i < 3; i++) {
            TextView s = new TextView(this);
            s.setText("☆");
            s.setTextSize(26);
            s.setTextColor(0xFFD7DEE9);
            s.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
            starsRow.addView(s);
        }
        root.addView(starsRow);

        feedbackText = new TextView(this);
        feedbackText.setText(" ");
        feedbackText.setTextSize(14);
        feedbackText.setTextColor(0xFF16233A);
        feedbackText.setGravity(Gravity.CENTER);
        feedbackText.setPadding(0, Ui.dp(this, 6), 0, 0);
        root.addView(feedbackText);

        // 麦克风
        micWrap = new FrameLayout(this);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(Ui.dp(this, 132), Ui.dp(this, 132));
        mlp.gravity = Gravity.CENTER_HORIZONTAL;
        mlp.topMargin = Ui.dp(this, 14);
        root.addView(micWrap, mlp);

        View ring = new View(this);
        ring.setBackground(ringDrawable(0x2E4C8DFF));
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(Ui.dp(this, 132), Ui.dp(this, 132));
        rlp.gravity = Gravity.CENTER;
        micWrap.addView(ring, rlp);

        micBtn = new TextView(this);
        micBtn.setText("🎤");
        micBtn.setTextSize(34);
        micBtn.setGravity(Gravity.CENTER);
        micBtn.setBackground(circleDrawable(0xFF4C8DFF));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(this, 96), Ui.dp(this, 96));
        blp.gravity = Gravity.CENTER;
        micWrap.addView(micBtn, blp);
        micBtn.setOnClickListener(v -> toggleListen());
        micBtn.setOnLongClickListener(v -> { openKeyboard(); return true; });

        engineHint = new TextView(this);
        engineHint.setText("正在准备离线语音模型…");
        engineHint.setTextSize(12);
        engineHint.setTextColor(0xFF97A3B4);
        engineHint.setGravity(Gravity.CENTER);
        engineHint.setPadding(0, Ui.dp(this, 8), 0, 0);
        root.addView(engineHint);

        // 波形（录音/播放时实时跳动）
        wave = new WaveView(this);
        wave.setColor(0xFF4C8DFF);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 54));
        wlp.topMargin = Ui.dp(this, 12);
        root.addView(wave, wlp);

        // 功能按钮
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.topMargin = Ui.dp(this, 14);
        root.addView(tools, tlp);

        listenBtn = tool("🔊 听一听");
        listenBtn.setOnClickListener(v -> speak(false));
        tools.addView(listenBtn, toolLp());
        slowBtn = tool("🐢 慢速");
        slowBtn.setOnClickListener(v -> {
            slowMode = !slowMode;
            slowBtn.setText(slowMode ? "🐢 正常语速" : "🐢 慢速");
            speak(slowMode);
        });
        tools.addView(slowBtn, toolLp());
        keyboardBtn = tool("⌨️ 打字");
        keyboardBtn.setOnClickListener(v -> openKeyboard());
        tools.addView(keyboardBtn, toolLp());

        nextBtn = tool("下一句 →");
        nextBtn.setTextColor(Color.WHITE);
        nextBtn.setBackground(Ui.round(0xFF16233A, 16, this, 0));
        nextBtn.setOnClickListener(v -> goNext());
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 50));
        nlp.topMargin = Ui.dp(this, 12);
        root.addView(nextBtn, nlp);

        TextView foot = new TextView(this);
        foot.setText("点麦克风开始说，说完再点一次。识别和评分都在手机本地完成，录音不上传。");
        foot.setTextSize(11);
        foot.setTextColor(0xFFA9B4C4);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Ui.dp(this, 10), 0, 0);
        root.addView(foot);

        sv.addView(root);
        shell.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        setContentView(shell);
        updateStars(store.stars(unit, index));
    }

    private Button tool(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setTextColor(0xFF16233A);
        b.setBackground(Ui.round(0xFFFFFFFF, 14, this, 0x1A000000));
        b.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        return b;
    }

    private LinearLayout.LayoutParams toolLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 44));
        lp.weight = 1;
        lp.rightMargin = Ui.dp(this, 8);
        return lp;
    }

    private android.graphics.drawable.GradientDrawable circleDrawable(int color) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    private android.graphics.drawable.GradientDrawable ringDrawable(int color) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    // ---------- TTS ----------
    private void initTts() {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) return;
                int r = tts.setLanguage(Locale.US);
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED;
                if (!ttsReady) engineHint.setText("本机没有英文语音包，示范朗读可能没声音");
            }
        });
    }

    private void speak(boolean slow) {
        boolean wantSlow = slow || slowMode;
        ensureMediaVolume();
        if (playWav(wantSlow)) return;
        if (playLocal(wantSlow)) { audioDiag = "MediaPlayer ✓"; return; }
        if (!ttsReady) {
            audioDiag = "全部失败：无内置音频且无系统语音包";
            Toast.makeText(this, "本机缺少英文语音包，且内置音频没找到，先看句子自己读吧", Toast.LENGTH_SHORT).show();
            return;
        }
        tts.setSpeechRate(wantSlow ? 0.72f : 0.95f);
        tts.speak(sentence.en, TextToSpeech.QUEUE_FLUSH, null, "s");
        wave.setColor(0xFF4C8DFF);
        wave.setActive(true);
        wave.push(0.6f);
        wave.postDelayed(new Runnable() { @Override public void run() { if (!listening) wave.setActive(false); } }, 1800);
    }

    /** 方案零：AudioTrack 直出 PCM（不经过任何解码器，兼容性最高） */
    private boolean playWav(boolean slow) {
        stopLocal();
        if (ttsReady) tts.stop();
        if (wavPlayer == null) return false;
        String name = "wav/u" + unit + "_" + index + (slow ? "_slow" : "") + ".wav";
        wave.setColor(0xFF4C8DFF);
        wave.setActive(true);
        boolean ok = wavPlayer.play(name, new WavPlayer.Listener() {
            @Override public void onLevel(float level) {
                wave.push(level);
            }
            @Override public void onDone() {
                markPlaying(false);
                if (!listening) wave.setActive(false);
            }
            @Override public void onError(String msg) {
                markPlaying(false);
                if (!listening) wave.setActive(false);
            }
        });
        if (!ok) {
            wave.setActive(false);
            return false;
        }
        markPlaying(true);
        audioDiag = "AudioTrack(PCM) ✓";
        return true;
    }

    /** 播放随包内置的语音：先走缓存文件（最稳），再走 assets fd，最后退回系统 TTS */
    private boolean playLocal(boolean slow) {
        stopLocal();
        if (ttsReady) tts.stop();
        String name = "audio/u" + unit + "_" + index + (slow ? "_slow" : "") + ".mp3";
        if (playFromCache(slow, name)) return true;
        if (playFromFd(slow, name)) return true;
        return false;
    }

    /** 方案一：把 assets 里的 mp3 拷到缓存目录，再按绝对路径播放（绕过 fd/offset 的兼容性问题） */
    private boolean playFromCache(boolean slow, String name) {
        try {
            java.io.File f = new java.io.File(getCacheDir(), "u" + unit + "_" + index + (slow ? "_slow" : "") + ".mp3");
            if (!f.exists() || f.length() <= 0) {
                java.io.InputStream in = getAssets().open(name);
                java.io.FileOutputStream out = new java.io.FileOutputStream(f);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                out.close();
                in.close();
            }
            if (f.length() <= 0) return false;
            MediaPlayer mp = basePlayer();
            mp.setDataSource(f.getAbsolutePath());
            hookPlayer(mp, slow);
            mp.prepare();
            mp.start();
            markPlaying(true);
            return true;
        } catch (Exception e) {
            stopLocal();
            return false;
        }
    }

    /** 方案二：直接读 assets 的 fd（mp3 在包里是 Stored，不需要解压） */
    private boolean playFromFd(boolean slow, String name) {
        try {
            AssetFileDescriptor afd = getAssets().openFd(name);
            MediaPlayer mp = basePlayer();
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            localAfd = afd;   // 关键：fd 保持打开到播放结束，提前 close 会让部分机型 prepare 失败
            hookPlayer(mp, slow);
            mp.prepare();
            mp.start();
            markPlaying(true);
            return true;
        } catch (Exception e) {
            stopLocal();
            return false;
        }
    }

    private MediaPlayer basePlayer() {
        MediaPlayer mp = new MediaPlayer();
        mp.setAudioAttributes(new android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
        localPlayer = mp;
        return mp;
    }

    private void hookPlayer(MediaPlayer mp, boolean slow) {
        mp.setVolume(1f, 1f);
        mp.setOnCompletionListener(p -> stopLocal());
        mp.setOnErrorListener((p, what, extra) -> {
            stopLocal();
            fallbackSpeak(slow);
            return true;
        });
    }

    /** 有些机器媒体音量为 0，播放会「没声音」，先提示并把音量抬到能听见 */
    private void ensureMediaVolume() {
        try {
            android.media.AudioManager am = (android.media.AudioManager) getSystemService(AUDIO_SERVICE);
            if (am == null) return;
            int cur = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC);
            if (cur == 0) {
                int target = Math.max(1, am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) / 3);
                am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, target, 0);
                Toast.makeText(this, "媒体音量原来是 0，已帮你调大一点", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception ignored) { }
    }

    private void fallbackSpeak(boolean slow) {
        if (!ttsReady) {
            Toast.makeText(this, "本机播放器解码失败，也没有英文语音包", Toast.LENGTH_SHORT).show();
            return;
        }
        tts.setSpeechRate(slow ? 0.72f : 0.95f);
        tts.speak(sentence.en, TextToSpeech.QUEUE_FLUSH, null, "s");
    }

    private void markPlaying(boolean playing) {
        if (listenBtn != null) listenBtn.setText(playing ? "🔊 播放中" : "🔊 听一听");
    }

    private void stopLocal() {
        try { if (wavPlayer != null) wavPlayer.stop(); } catch (Exception ignored) { }
        try {
            if (localPlayer != null) {
                try { localPlayer.stop(); } catch (Exception ignored) { }
                localPlayer.release();
            }
        } catch (Exception ignored) { }
        localPlayer = null;
        try {
            if (localAfd != null) localAfd.close();
        } catch (Exception ignored) { }
        localAfd = null;
        markPlaying(false);
    }

    // ---------- ASR ----------
    private void initAsr() {
        if (asr != null) return;
        asr = new VoskASR(this, new VoskASR.Listener() {
            @Override public void onReady() {
                asrReady = true;
                engineHint.setText("离线识别已就绪 · 点麦克风开始说");
            }
            @Override public void onLoadFail(String msg) {
                asrReady = false;
                engineHint.setText("语音模型加载失败（" + msg + "），可用「打字」模式练习");
            }
            @Override public void onPartial(String text) {
                lastHeard = text;
                heardText.setText("听到：" + text);
            }
            @Override public void onFinal(String text) {
                lastHeard = text;
                heardText.setText("听到：" + text);
            }
            @Override public void onError(String msg) {
                listening = false;
                stopUi();
                engineHint.setText("麦克风不可用（" + msg + "），可用「打字」模式");
            }
            @Override public void onLevel(float level) {
                float k = 1f + level * 0.16f;
                micWrap.setScaleX(k);
                micWrap.setScaleY(k);
                if (wave != null) wave.push(level);
            }
        });
        asr.init();
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (code == REQ_MIC && r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) {
            engineHint.setText("正在准备离线语音模型…");
            initAsr();
        } else if (code == REQ_MIC) {
            engineHint.setText("没有麦克风权限，可用「打字」模式 🙂");
        }
    }

    private void toggleListen() {
        if (listening) { finishListen(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            engineHint.setText("需要麦克风权限才能练口语 👆");
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (!asrReady) {
            if (asr == null) initAsr();
            Toast.makeText(this, "语音模型还在准备，先「听一听」或稍等一下", Toast.LENGTH_SHORT).show();
            return;
        }
        // 先停掉正在播的示范音频，否则麦克风会把外放录进去
        stopLocal();
        if (ttsReady) tts.stop();

        listening = true;
        wave.setColor(0xFFE0567A);
        wave.setActive(true);
        micBtn.setText("⏹");
        micBtn.setBackground(circleDrawable(0xFFE0567A));
        heardText.setText("我在听…大声读出来吧");
        feedbackText.setText(" ");
        try {
            asr.start(sentence.en);
        } catch (Throwable e) {
            listening = false;
            stopUi();
            if (wave != null) wave.setActive(false);
            engineHint.setText("识别启动失败：" + e.getClass().getSimpleName() + "，可用「打字」模式");
            Toast.makeText(this, "识别启动失败，可先用「打字」模式", Toast.LENGTH_SHORT).show();
            return;
        }
        autoStop = new CountDownTimer(10000, 1000) {
            @Override public void onTick(long l) { }
            @Override public void onFinish() { if (listening) finishListen(); }
        }.start();
    }

    private void finishListen() {
        listening = false;
        if (wave != null) wave.setActive(false);
        stopUi();
        String text = asr == null ? "" : asr.stopAndGetText();
        if (text == null || text.trim().isEmpty()) {
            heardText.setText("没有听到声音，再试一次吧 🙂");
            return;
        }
        applyResult(text);
    }

    private void stopUi() {
        if (autoStop != null) autoStop.cancel();
        micBtn.setText("🎤");
        micBtn.setBackground(circleDrawable(0xFF4C8DFF));
        micWrap.setScaleX(1f);
        micWrap.setScaleY(1f);
    }

    // ---------- 评分 UI ----------
    private void applyResult(String heard) {
        SpeechScore.Result r = SpeechScore.score(sentence.en, heard);
        heardText.setText("听到：" + r.recognized);
        highlight(r);
        updateStars(r.stars);
        store.putStars(unit, index, r.stars);
        store.addPractice(unit, index);
        if (r.stars > 0) {
            store.markToday();
            store.addTodaySentence();
        }
        feedbackText.setText(r.feedback + (r.stars < 3 && !r.missed.isEmpty()
                ? "（没听出来：" + joinFirst(r.missed, 3) + "）" : ""));
    }

    private void highlight(SpeechScore.Result r) {
        String[] tokens = r.rawTokens != null ? r.rawTokens : sentence.en.split(" ");
        SpannableString span = new SpannableString(sentence.en);
        int pos = 0;
        for (int i = 0; i < tokens.length; i++) {
            int start = pos, end = Math.min(sentence.en.length(), pos + tokens[i].length());
            boolean ok = r.hitRaw != null && i < r.hitRaw.length && r.hitRaw[i];
            span.setSpan(new ForegroundColorSpan(ok ? 0xFF27AE60 : 0xFFC0392B), start, end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            pos = end + 1;
        }
        enText.setText(span);
    }

    private void updateStars(int n) {
        for (int i = 0; i < starsRow.getChildCount(); i++) {
            TextView s = (TextView) starsRow.getChildAt(i);
            s.setText(i < n ? "★" : "☆");
            s.setTextColor(i < n ? 0xFFFFB020 : 0xFFD7DEE9);
        }
        if (n >= 2) {
            try {
                if (tone != null) { tone.release(); tone = null; }
                tone = new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 55);
                tone.startTone(android.media.ToneGenerator.TONE_PROP_ACK, 200);
            } catch (Exception ignored) { }
            starsRow.animate().scaleX(1.08f).scaleY(1.08f).setDuration(280)
                    .setInterpolator(new OvershootInterpolator()).withEndAction(() ->
                            starsRow.animate().scaleX(1f).scaleY(1f).setDuration(180).start()).start();
        }
    }

    private static String joinFirst(List<String> list, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size() && i < n; i++) {
            if (i > 0) sb.append("、");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    // ---------- 打字 / 导航 ----------
    private void openKeyboard() {
        EditText et = new EditText(this);
        et.setHint("你刚才说的是（英文）");
        new AlertDialog.Builder(this)
                .setTitle("打字模式")
                .setMessage("没有麦克风也能练：输入你读的句子，照样会评分。")
                .setView(et)
                .setPositiveButton("评分", (d, w) -> {
                    String t = et.getText().toString().trim();
                    if (!t.isEmpty()) applyResult(t);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void goNext() {
        Content.Unit u = Content.units().get(unit);
        if (index + 1 < u.sentences.size()) {
            index++;
            sentence = Content.sentence(unit, index);
            refresh();
        } else {
            Toast.makeText(this, "这个单元读完了，太棒了 🎉", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void refresh() {
        sentence = Content.sentence(unit, index);
        cnText.setText(sentence.cn);
        enText.setText(sentence.en);
        enText.setTextColor(0xFF16233A);
        tipText.setText("💡 " + sentence.tip);
        heardText.setText(" ");
        feedbackText.setText(" ");
        Content.Unit u = Content.units().get(unit);
        progressText.setText((index + 1) + "/" + u.sentences.size());
        store.setLast(unit, index);
        if (pbTop != null) pbTop.setProgress(index + 1);
        updateStars(store.stars(unit, index));
        micWrap.setScaleX(1f);
        micWrap.setScaleY(1f);
        if (!asrReady && asr != null && asr.isLoading()) engineHint.setText("语音模型准备中…");
        speak(false);
    }

    private void showDiag() {
        StringBuilder sb = new StringBuilder();
        sb.append("机型 ABI：").append(android.os.Build.SUPPORTED_ABIS[0]).append("\n");
        sb.append("麦克风权限：").append(checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED ? "已授权" : "未授权").append("\n");
        sb.append("系统英文语音包：").append(ttsReady ? "有" : "没有（不影响内置音频）").append("\n");
        sb.append("内置音频(WAV)：");
        try {
            String[] list = getAssets().list("wav");
            sb.append(list == null ? 0 : list.length).append(" 段");
        } catch (Exception e) { sb.append("读取失败"); }
        sb.append("\n上次播放：").append(audioDiag).append("\n");

        java.io.File model = new java.io.File(getFilesDir(), "model");
        sb.append("识别模型目录：").append(model.exists() ? "已解包" : "不存在");
        java.io.File[] kids = model.listFiles();
        if (kids != null) {
            for (java.io.File k : kids) {
                if (k.isDirectory()) sb.append("（").append(k.getName()).append("）");
            }
        }
        if (asr != null && !asr.openInfo().isEmpty()) sb.append("\n麦克风打开：").append(asr.openInfo());
        sb.append("\n模型就绪：").append(asrReady ? "是" : "否").append("\n");
        sb.append("最近识别结果：").append(lastHeard.isEmpty() ? "（空）" : lastHeard);
        String crash = CrashLog.read(this);
        if (!crash.isEmpty()) {
            String[] lines = crash.split("\n");
            sb.append("\n\n上次崩溃：");
            for (int i = 0; i < Math.min(5, lines.length); i++) sb.append("\n").append(lines[i]);
        }

        new android.app.AlertDialog.Builder(this)
                .setTitle("运行自检")
                .setMessage(sb.toString())
                .setPositiveButton("知道了", null)
                .setNeutralButton("重试加载模型", (d, w) -> {
                    asrReady = false;
                    if (asr != null) { asr.cancel(); asr.close(); asr = null; }
                    engineHint.setText("正在重新加载语音模型…");
                    initAsr();
                })
                .show();
    }

    @Override protected void onPause() {
        if (asr != null) asr.cancel();
        listening = false;
        stopUi();
        if (tts != null) tts.stop();
        stopLocal();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (tone != null) { try { tone.release(); } catch (Exception ignored) { } tone = null; }
        if (tts != null) tts.shutdown();
        stopLocal();
        super.onDestroy();
    }
}
