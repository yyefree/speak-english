package com.talkid.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

/** 知识库条目详情：听示范（有 wav 优先，没有走系统 TTS）→ 跟读评分 → 上一条/下一条 */
public class KnowledgeDetailActivity extends Activity {

    private Knowledge.Item item;
    private Knowledge.Group group;
    private KnowledgeStore ks;
    private List<Knowledge.Item> siblings;
    private int index;

    private TextView enView, cnView, tipView, heardView, feedbackView, starView, diagView, micBtn;
    private Button listenBtn, slowBtn, prevBtn, nextBtn;
    private TextView favBtn;

    private WavPlayer wav;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private VoskASR asr;
    private boolean asrReady = false;
    private boolean listening = false;

    private static final int REQ_MIC = 21;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);

        String id = getIntent().getStringExtra("id");
        String grade = getIntent().getStringExtra("grade");
        item = Knowledge.find(this, id);
        if (item == null) { Toast.makeText(this, "条目不存在", Toast.LENGTH_SHORT).show(); finish(); return; }
        group = Knowledge.group(this, item.grade == null ? grade : item.grade);
        if (group == null) group = Knowledge.group(this, grade);
        ks = new KnowledgeStore(this);
        siblings = group == null ? null : group.byType(item.type);
        if (siblings != null) {
            for (int i = 0; i < siblings.size(); i++) if (siblings.get(i).id.equals(item.id)) index = i;
        }

        getWindow().setStatusBarColor(0xFFFFFFFF);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        buildUi();

        wav = new WavPlayer(this);
        initTts();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) initAsr();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF6F8FC);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 6));
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(30);
        back.setTextColor(0xFF16233A);
        back.setPadding(0, 0, Ui.dp(this, 8), 0);
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText((group == null ? "" : group.name) + " · " + item.typeLabel()
                + (siblings == null || siblings.isEmpty() ? "" : "  " + (index + 1) + "/" + siblings.size()));
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFF16233A);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        favBtn = new TextView(this);
        favBtn.setText(ks.isFav(item.id) ? "★" : "☆");
        favBtn.setTextSize(22);
        favBtn.setTextColor(ks.isFav(item.id) ? 0xFFFFB300 : 0xFFB6C0CE);
        favBtn.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        favBtn.setOnClickListener(v -> {
            boolean on = ks.toggleFav(item.id);
            favBtn.setText(on ? "★" : "☆");
            favBtn.setTextColor(on ? 0xFFFFB300 : 0xFFB6C0CE);
            Toast.makeText(this, on ? "已收藏，可在「我的收藏」里复习" : "已取消收藏", Toast.LENGTH_SHORT).show();
        });
        bar.addView(favBtn);
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 20));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        card.setBackground(Ui.round(0xFFFFFFFF, 20, this, 0x14000000));
        card.setElevation(Ui.dp(this, 2));

        enView = new TextView(this);
        enView.setText(item.en);
        enView.setTextSize(item.isText() ? 20 : 26);
        enView.setTypeface(Typeface.DEFAULT_BOLD);
        enView.setTextColor(0xFF16233A);
        enView.setLineSpacing(Ui.dp(this, 4), 1f);
        card.addView(enView);

        cnView = new TextView(this);
        cnView.setText(item.cn);
        cnView.setTextSize(14);
        cnView.setTextColor(0xFF5C6B80);
        cnView.setPadding(0, Ui.dp(this, 10), 0, 0);
        cnView.setLineSpacing(Ui.dp(this, 3), 1f);
        card.addView(cnView);

        tipView = new TextView(this);
        tipView.setText(item.tip);
        tipView.setTextSize(12);
        tipView.setTextColor(0xFF97A3B4);
        tipView.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(tipView);

        starView = new TextView(this);
        starView.setTextSize(16);
        starView.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(starView);
        body.addView(card, new LinearLayout.LayoutParams(-1, -2));

        // 播放按钮
        LinearLayout playRow = new LinearLayout(this);
        playRow.setOrientation(LinearLayout.HORIZONTAL);
        playRow.setPadding(0, Ui.dp(this, 16), 0, 0);

        listenBtn = new Button(this);
        listenBtn.setText("🔊 听一听");
        listenBtn.setAllCaps(false);
        listenBtn.setOnClickListener(v -> play(false));
        playRow.addView(listenBtn, new LinearLayout.LayoutParams(0, -2, 1f));

        slowBtn = new Button(this);
        slowBtn.setText("🐢 慢速");
        slowBtn.setAllCaps(false);
        slowBtn.setOnClickListener(v -> play(true));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, -2, 1f);
        sp.leftMargin = Ui.dp(this, 10);
        playRow.addView(slowBtn, sp);
        body.addView(playRow);

        // 麦克风
        micBtn = new TextView(this);
        micBtn.setText("🎤 点我，跟着读一遍");
        micBtn.setTextSize(16);
        micBtn.setTypeface(Typeface.DEFAULT_BOLD);
        micBtn.setTextColor(0xFFFFFFFF);
        micBtn.setGravity(Gravity.CENTER);
        micBtn.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 16));
        micBtn.setBackground(Ui.round(0xFF4C8DFF, 18, this, 0));
        micBtn.setClickable(true);
        micBtn.setOnClickListener(v -> toggleMic());
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = Ui.dp(this, 16);
        body.addView(micBtn, mp);

        heardView = new TextView(this);
        heardView.setTextSize(13);
        heardView.setTextColor(0xFF7C8AA0);
        heardView.setPadding(0, Ui.dp(this, 14), 0, 0);
        body.addView(heardView);

        feedbackView = new TextView(this);
        feedbackView.setTextSize(15);
        feedbackView.setTypeface(Typeface.DEFAULT_BOLD);
        feedbackView.setPadding(0, Ui.dp(this, 8), 0, 0);
        body.addView(feedbackView);

        diagView = new TextView(this);
        diagView.setTextSize(11);
        diagView.setTextColor(0xFFB6C0CE);
        diagView.setPadding(0, Ui.dp(this, 10), 0, 0);
        body.addView(diagView);

        // 上一条 / 下一条
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(0, Ui.dp(this, 18), 0, 0);
        prevBtn = new Button(this);
        prevBtn.setText("‹ 上一条");
        prevBtn.setAllCaps(false);
        prevBtn.setOnClickListener(v -> go(-1));
        nav.addView(prevBtn, new LinearLayout.LayoutParams(0, -2, 1f));
        nextBtn = new Button(this);
        nextBtn.setText("下一条 ›");
        nextBtn.setAllCaps(false);
        nextBtn.setOnClickListener(v -> go(1));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1f);
        np.leftMargin = Ui.dp(this, 10);
        nav.addView(nextBtn, np);
        body.addView(nav);

        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        refreshStars();
    }

    private void refreshStars() {
        int s = ks.stars(item.id);
        starView.setText(s > 0 ? "我的成绩：" + Cards.starText(s) : "还没练过，点下面的麦克风试试");
        prevBtn.setEnabled(index > 0);
        prevBtn.setAlpha(index > 0 ? 1f : 0.4f);
        nextBtn.setEnabled(siblings != null && index < siblings.size() - 1);
        nextBtn.setAlpha(siblings != null && index < siblings.size() - 1 ? 1f : 0.4f);
    }

    private void go(int delta) {
        if (siblings == null) return;
        int target = index + delta;
        if (target < 0 || target >= siblings.size()) return;
        Intent it = new Intent(this, KnowledgeDetailActivity.class);
        it.putExtra("grade", item.grade);
        it.putExtra("type", item.type);
        it.putExtra("id", siblings.get(target).id);
        stopAll();
        startActivity(it);
        finish();
    }

    // ---------- 音频 ----------
    private void play(boolean slow) {
        String name = "knowledge/" + item.grade + "/audio/"
                + (slow ? item.audioSlow : item.audioNormal);
        boolean ok = false;
        try {
            ok = wav.play(name, new WavPlayer.Listener() {
                @Override public void onLevel(float level) { }
                @Override public void onDone() { diagView.setText("播放结束"); }
                @Override public void onError(String msg) { /* 落到 TTS */ }
            });
        } catch (Exception ignored) { }

        if (ok) {
            diagView.setText("AudioTrack · assets/" + name + (slow ? "（慢速）" : ""));
            return;
        }
        // 没有预生成 wav：用系统英文 TTS 兜底（离线，取决于手机语音包）
        speak(item.en, slow ? 0.75f : 1.0f);
        diagView.setText("这条还没预生成 wav，用系统 TTS 朗读（可在设置里装英文语音包）");
    }

    private void speak(String text, float rate) {
        if (!ttsReady || tts == null) {
            Toast.makeText(this, "系统语音还没准备好，稍等一秒再点", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            tts.setSpeechRate(rate);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "k");
        } catch (Exception e) {
            Toast.makeText(this, "这台设备没有英文语音包", Toast.LENGTH_SHORT).show();
        }
    }

    private void initTts() {
        try {
            tts = new TextToSpeech(this, status -> {
                ttsReady = status == TextToSpeech.SUCCESS;
                if (ttsReady) {
                    int r = tts.setLanguage(Locale.US);
                    ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED;
                }
            });
        } catch (Exception ignored) { }
    }

    // ---------- 跟读评分 ----------
    private void initAsr() {
        if (asr != null) return;
        asr = new VoskASR(this, new VoskASR.Listener() {
            @Override public void onReady() {
                asrReady = true;
                micBtn.setText("🎤 点我，跟着读一遍");
            }
            @Override public void onLoadFail(String msg) {
                asrReady = false;
                micBtn.setText("⌨️ 用打字模式（语音模型没起来）");
            }
            @Override public void onPartial(String text) { }
            @Override public void onFinal(String text) { }
            @Override public void onError(String msg) { }
            @Override public void onLevel(float level) { }
        });
        asr.init();
    }

    private void toggleMic() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (asr == null) initAsr();
        if (asr == null || asr.isLoading()) {
            Toast.makeText(this, "语音模型准备中，稍等一下", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!asrReady) {
            typeMode();
            return;
        }

        if (!listening) {
            listening = true;
            micBtn.setText("⏹ 说完点这里结束");
            micBtn.setBackground(Ui.round(0xFFE0567A, 18, this, 0));
            if (tts != null) tts.stop();
            wav.stop();
            asr.start(item.en);
        } else {
            listening = false;
            micBtn.setText("🎤 点我，跟着读一遍");
            micBtn.setBackground(Ui.round(0xFF4C8DFF, 18, this, 0));
            String heard = asr == null ? "" : asr.stopAndGetText();
            score(heard);
        }
    }

    private void score(String heard) {
        SpeechScore.Result r = SpeechScore.score(item.en, heard);
        heardView.setText("听到：" + (heard == null || heard.isEmpty() ? "（没听到声音，靠近点麦克风再试）" : heard));
        feedbackView.setText(r.feedback + (r.missed.isEmpty() ? ""
                : "\n没听出来的：" + String.join(" / ", r.missed)
                  + "\n（如果确实读了，读慢一点，词与词之间留半拍再试）"));
        feedbackView.setTextColor(r.stars >= 3 ? 0xFF28B487 : (r.stars >= 2 ? 0xFFB27B00 : 0xFFE0567A));
        ks.putStars(item.id, r.stars);
        refreshStars();
    }

    /** 语音模型起不来时的打字兜底：直接对着键盘抄一遍也算练过 */
    private void typeMode() {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("把这句话打一遍：" + item.en);
        input.setTextSize(14);
        new android.app.AlertDialog.Builder(this)
                .setTitle("语音模型没起来，先用打字练")
                .setView(input)
                .setPositiveButton("核对", (d, w) -> score(input.getText().toString()))
                .setNegativeButton("算了", null)
                .show();
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (code == REQ_MIC) {
            if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) initAsr();
            else Toast.makeText(this, "没有麦克风权限就只能打字练习了", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopAll() {
        try { if (wav != null) wav.stop(); } catch (Exception ignored) { }
        try { if (asr != null) { asr.cancel(); } } catch (Exception ignored) { }
        try { if (tts != null) tts.stop(); } catch (Exception ignored) { }
    }

    @Override protected void onPause() {
        super.onPause();
        listening = false;
        try { if (asr != null) asr.cancel(); } catch (Exception ignored) { }
        try { if (wav != null) wav.stop(); } catch (Exception ignored) { }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        try { if (asr != null) asr.close(); } catch (Exception ignored) { }
        try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Exception ignored) { }
    }
}
